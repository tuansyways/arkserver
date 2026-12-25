package com.arkrecode.launcher;

public class Relay337 {
    public static HttpCore.Resp sendLog(byte[] body) {
        return HttpCore.Resp.json("{\"ok\":false,\"endpoint\":\"disabled\",\"attempt\":0,\"http\":0,\"error\":\"External log relay is disabled in standalone server mode.\"}");
    }
}
