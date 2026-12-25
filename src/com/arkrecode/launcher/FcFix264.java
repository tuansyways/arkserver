package com.arkrecode.launcher;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

public class FcFix264 {
    public static void logServeError(Object obj) {
        if (obj != null) {
            String msg = String.valueOf(obj);
            if (!msg.contains("SocketTimeoutException") && !msg.contains("Broken pipe")) {
                ServerService.log("serve err: " + msg);
            }
        }
    }

    public static void setContext(Object obj) {}
    public static void installWithContext(Object obj) {}
    public static void install() {}
    public static void dumpExitReasonsFresh() {}
    public static void dumpExitReasons() {}
    public static Object watchdogHandler() { return null; }
    public static void logLifecycleError(String str, Throwable th) {}
    public static void logForegroundError(Throwable th) {}
    public static void announce() {}
    public static void startHeartbeat() {}
    public static void stopHeartbeat() {}
    public static String stateLine() { return "standalone-jvm"; }

    public static String memoryLine() {
        Runtime r = Runtime.getRuntime();
        return "mem usedMB=" + ((r.totalMemory() - r.freeMemory()) / 1048576) + " maxMB=" + (r.maxMemory() / 1048576);
    }

    public static void logMemory() {
        ServerService.log("memory " + memoryLine());
    }

    public static HttpCore.Resp catalogResp() throws Exception {
        ConnDiag306.onCatalog();
        LogFix319.onCatalog();
        GZIPInputStream gz = new GZIPInputStream(ServerService.am.open("id_patch/catalog_117150.json.gz"), 65536);
        HttpCore.Resp resp = new HttpCore.Resp(200, new byte[0], "application/json");
        resp.stream = gz;
        resp.streamLen = 28197687L;
        return resp;
    }

    public static HttpCore.Resp textResp() throws Exception {
        InputStream in = ServerService.am.open("id_patch/text.bundle");
        HttpCore.Resp resp = new HttpCore.Resp(200, new byte[0], "application/octet-stream");
        resp.stream = in;
        resp.streamLen = 35862457L;
        return resp;
    }

    public static void writeResponse(OutputStream out, HttpCore.Resp resp) throws Exception {
        long len = (resp.stream != null) ? resp.streamLen : (resp.body != null ? resp.body.length : 0);
        String header = "HTTP/1.1 " + resp.status + " OK\r\n"
                + "Content-Type: " + resp.contentType + "\r\n"
                + "Content-Length: " + len + "\r\n"
                + "Connection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.ISO_8859_1));
        if (resp.stream != null) {
            try (InputStream s = resp.stream) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = s.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
        } else if (resp.body != null) {
            out.write(resp.body);
        }
        out.flush();
    }
}
