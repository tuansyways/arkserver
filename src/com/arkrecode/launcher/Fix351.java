package com.arkrecode.launcher;

import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public class Fix351 {
    public static final int FALLBACK_SMALL_ICON = 17301628;

    public static HttpCore.Resp tryFast(String method, String path, byte[] body) {
        if (path != null) {
            try {
                if (path.startsWith("/GamePatch/")) {
                    return TlPoc.patch(method, path);
                }
            } catch (Throwable th) {
                ServerService.log("fix355 fastpath error: " + th);
            }
        }
        if (body != null && body.length > 0 && body.length < 65536) {
            try {
                String text = new String(body, StandardCharsets.UTF_8);
                if (text.contains("QueryBulletinInfoResult")) {
                    String route = new JSONObject(text).optString("route", "?");
                    if (Fix330.isBulletinRoute(route)) {
                        HttpCore.Resp resp = Fix330.bulletinResp(route);
                        if (resp != null) {
                            onBulletin();
                            return resp;
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }

    public static synchronized void onBulletin() {}
    public static void beforeLock(String route) {}
    public static void afterLock(String route, long waitMs) {}
    public static void lockReleased(String route, long holdMs) {}
    public static String phase() { return "standalone"; }
    public static void syncFromLogFix319() {}
    public static long effectiveRx() { return -1L; }
    public static String diag(long a, long b) { return ""; }
    public static void notifyStuck() {}
}
