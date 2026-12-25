package com.arkrecode.launcher;

import java.io.File;

public class Main {
    private static String envOr(String key, String def) {
        String v = System.getenv(key);
        return (v != null && !v.trim().isEmpty()) ? v.trim() : def;
    }

    private static int parseIntOr(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    public static void main(String[] args) throws Exception {
        String bindHost = envOr("SERVER_HOST", "0.0.0.0");
        int gamePort = parseIntOr(envOr("SERVER_PORT", "8100"), 8100);

        String gmHost = envOr("GM_HOST", "127.0.0.1");
        int gmPort = parseIntOr(envOr("GM_PORT", "8300"), 8300);
        boolean gmEnabled = !"false".equalsIgnoreCase(envOr("GM_ENABLED", "true"));

        String publicUrl = envOr("PUBLIC_URL", "");
        boolean tlpocEnabled = "true".equalsIgnoreCase(envOr("ENABLE_TLPOC", "false"));
        String assetsPath = envOr("ASSETS_DIR", "assets");
        String dataPath = envOr("DATA_DIR", "data");

        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if ("--host".equals(a) && i + 1 < args.length) {
                bindHost = args[++i];
            } else if ("--port".equals(a) && i + 1 < args.length) {
                gamePort = parseIntOr(args[++i], gamePort);
            } else if ("--gm-host".equals(a) && i + 1 < args.length) {
                gmHost = args[++i];
            } else if ("--gm-port".equals(a) && i + 1 < args.length) {
                gmPort = parseIntOr(args[++i], gmPort);
            } else if ("--no-gm".equals(a)) {
                gmEnabled = false;
            } else if ("--public-url".equals(a) && i + 1 < args.length) {
                publicUrl = args[++i];
            } else if ("--tlpoc".equals(a)) {
                tlpocEnabled = true;
            } else if ("--no-tlpoc".equals(a)) {
                tlpocEnabled = false;
            } else if ("--assets".equals(a) && i + 1 < args.length) {
                assetsPath = args[++i];
            } else if ("--data".equals(a) && i + 1 < args.length) {
                dataPath = args[++i];
            } else if ("--help".equals(a) || "-h".equals(a)) {
                System.out.println("Usage: java -Xmx512M -Dfile.encoding=UTF-8 -jar arkserver.jar [options]");
                System.out.println("  --host <ip>          Game bind host (default: 0.0.0.0, env SERVER_HOST)");
                System.out.println("  --port <port>        Game HTTP port (default: 8100, env SERVER_PORT)");
                System.out.println("  --gm-host <ip>       GM panel bind host (default: 127.0.0.1, env GM_HOST)");
                System.out.println("  --gm-port <port>     GM panel HTTP port (default: 8300, env GM_PORT)");
                System.out.println("  --no-gm              Disable GM panel (env GM_ENABLED=false)");
                System.out.println("  --public-url <url>   Public base URL for AnnouceDomain / GamePatch (env PUBLIC_URL)");
                System.out.println("  --tlpoc              Enable Android id_patch GamePatch proxy (env ENABLE_TLPOC=true)");
                System.out.println("  --assets <dir>       Assets directory (default: assets, env ASSETS_DIR)");
                System.out.println("  --data <dir>         Saves/log directory (default: data, env DATA_DIR)");
                return;
            }
        }

        if (publicUrl.isEmpty()) {
            publicUrl = "http://127.0.0.1:" + gamePort;
        }
        while (publicUrl.endsWith("/")) {
            publicUrl = publicUrl.substring(0, publicUrl.length() - 1);
        }

        File assetsDir = new File(assetsPath);
        File dataDir = new File(dataPath);
        if (!assetsDir.isDirectory() || !new File(assetsDir, "bulletin.json").exists()) {
            System.err.println("ERROR: assets directory missing bulletin.json: " + assetsDir.getAbsolutePath());
            System.exit(1);
        }

        ServerService.configure(assetsDir, dataDir);
        TlPoc.ENABLED = tlpocEnabled;
        TlPoc.PUBLIC_URL = publicUrl;

        ServerService.log("========================================");
        ServerService.log("Ark Re:Code Standalone Server (v1.5.3)");
        ServerService.log("Assets     : " + assetsDir.getAbsolutePath());
        ServerService.log("Data/Saves : " + dataDir.getAbsolutePath());
        ServerService.log("Public URL : " + publicUrl);
        ServerService.log("TlPoc Patch: " + (tlpocEnabled ? "ENABLED (Android id_patch)" : "DISABLED (Direct official CDN)"));
        ServerService.log("========================================");

        PanelApi.init();
        MockApi.init0();

        HttpCore gameServer = new HttpCore(bindHost, gamePort, (method, path, headers, body) -> MockApi.handle(method, path, body));
        gameServer.start();
        ServerService.log("Game server listening on http://" + bindHost + ":" + gamePort);

        HttpCore gmServer = null;
        if (gmEnabled) {
            gmServer = new HttpCore(gmHost, gmPort, (method, path, headers, body) -> PanelApi.handle(method, path, body));
            gmServer.start();
            ServerService.log("GM panel listening on   http://" + gmHost + ":" + gmPort + " (keep private!)");
        } else {
            ServerService.log("GM panel disabled.");
        }

        final HttpCore finalGm = gmServer;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            ServerService.log("Shutting down Ark Re:Code server...");
            gameServer.stop();
            if (finalGm != null) finalGm.stop();
        }));

        // Keep main thread alive
        Object lock = new Object();
        synchronized (lock) {
            lock.wait();
        }
    }
}
