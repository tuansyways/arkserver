package com.arkrecode.launcher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

public class Fix334 {
    private static final long DEDUPE_MS = 15000L;
    private static String lastFinishHash;
    private static long lastFinishAt;
    private static HttpCore.Resp lastFinishResp;

    public static void boost(String str) {}
    public static void heartbeatTick() {}

    static String finishHash(byte[] bArr) {
        if (bArr == null) return null;
        try {
            if (!new String(bArr, StandardCharsets.UTF_8).contains("SceneHandler.FinishScene")) {
                return null;
            }
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bArr);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 255));
            }
            return sb.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    static synchronized HttpCore.Resp dedupeLookup(String hash, long now) {
        if (hash == null || lastFinishHash == null) return null;
        if (!hash.equals(lastFinishHash)) return null;
        if (now - lastFinishAt > DEDUPE_MS) return null;
        if (lastFinishResp != null && lastFinishResp.body != null) {
            return new HttpCore.Resp(lastFinishResp.status, Arrays.copyOf(lastFinishResp.body, lastFinishResp.body.length), lastFinishResp.contentType);
        }
        return null;
    }

    static synchronized void dedupeStore(String hash, long now, HttpCore.Resp resp) {
        if (hash != null && resp != null && resp.status == 200 && resp.body != null) {
            lastFinishHash = hash;
            lastFinishAt = now;
            lastFinishResp = new HttpCore.Resp(resp.status, Arrays.copyOf(resp.body, resp.body.length), resp.contentType);
        }
    }

    public static HttpCore.Resp handle(String method, String path, byte[] body) {
        String hash = finishHash(body);
        if (hash != null) {
            HttpCore.Resp cached = dedupeLookup(hash, System.currentTimeMillis());
            if (cached != null) {
                ServerService.log("fix334 FinishScene duplicate retry deduped hash=" + hash.substring(0, 12));
                return cached;
            }
        }
        HttpCore.Resp resp = MockApi.handleInner(method, path, body);
        if (hash != null) {
            dedupeStore(hash, System.currentTimeMillis(), resp);
        }
        return resp;
    }
}
