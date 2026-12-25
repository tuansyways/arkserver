package com.arkrecode.launcher;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

public class TlPoc {
    public static volatile boolean ENABLED = false;
    public static volatile String PUBLIC_URL = "http://127.0.0.1:8100";

    public static boolean enabled() {
        return ENABLED;
    }

    public static void applyBulletin(JSONObject json) {
        ConnDiag306.onBulletin();
        LogFix319.onBulletin();
        if (json == null) return;
        try {
            JSONObject info = json.optJSONObject("Info");
            if (info == null) return;

            String base = PUBLIC_URL;
            while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
            info.put("AnnouceDomain", base + "/ann/banner.jsp?gameId=arkrecode_");

            if (enabled()) {
                info.put("PathDomain", base + "/GamePatch");
                info.put("PathDomains", base + "/GamePatch");
                info.put("NewCatalogName", "catalog_117150");
                ServerService.log("tlpoc bulletin enabled=true PathDomain=" + base + "/GamePatch");
            } else {
                ServerService.log("tlpoc bulletin enabled=false (direct official CDN)");
            }
        } catch (Throwable th) {
            ServerService.log("tlpoc bulletin error: " + th);
        }
    }

    public static HttpCore.Resp patch(String method, String path) {
        if (path == null || !enabled()) return null;
        try {
            int q = path.indexOf('?');
            String clean = q >= 0 ? path.substring(0, q) : path;
            if (!clean.startsWith("/GamePatch/")) return null;

            String file = clean.substring(clean.lastIndexOf('/') + 1);
            if ("catalog_117150.hash".equals(file) || "catalog_117011.hash".equals(file)) {
                LogFix319.onHash();
                return new HttpCore.Resp(200, readAssetBytes("id_patch/catalog_117150.hash"), "text/plain");
            }
            if ("catalog_117150.json".equals(file) || "catalog_117011.json".equals(file)) {
                return FcFix264.catalogResp();
            }
            if (file.startsWith("text_") && file.endsWith(".bundle")) {
                return FcFix264.textResp();
            }
            return proxy(clean.substring("/GamePatch".length()));
        } catch (Throwable th) {
            ServerService.log("tlpoc patch error path=" + path + " err=" + th);
            try {
                return new HttpCore.Resp(500, ("tlpoc error: " + th).getBytes("UTF-8"), "text/plain");
            } catch (Throwable ignored) {
                return null;
            }
        }
    }

    private static HttpCore.Resp proxy(String rest) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL("https://erdpu.gzxhcjz.com/GamePatch" + rest).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(60000);
        conn.setRequestProperty("User-Agent", "UnityPlayer");
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        byte[] data = new byte[0];
        if (in != null) {
            try (InputStream s = in) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int n;
                while ((n = s.read(buf)) > 0) bos.write(buf, 0, n);
                data = bos.toByteArray();
            }
        }
        String ct = conn.getContentType();
        if (ct == null) ct = "application/octet-stream";
        return new HttpCore.Resp(code, data, ct);
    }

    private static byte[] readAssetBytes(String name) throws Exception {
        try (InputStream in = ServerService.am.open(name)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }
}
