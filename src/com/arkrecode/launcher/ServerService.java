package com.arkrecode.launcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

public class ServerService {
    public static final String CHANNEL = "arkserver2";
    public static final String GAME_PKG = "com.nerversoft.ark.recode";
    public static volatile boolean GAME_CONNECTED = false;
    public static volatile boolean RUNNING = true;
    public static volatile long WAITING_SINCE = System.currentTimeMillis();

    public static File assetsDir = new File("assets");
    public static File dataDir = new File("data");
    public static AssetBridge am = new AssetBridge();

    private static final Pattern SECRET_PAT = Pattern.compile(
            "(?i)\\b([A-Za-z0-9_]*(?:token|session)[A-Za-z0-9_]*|aid)(\\s*[:=]\\s*)[^\\s,;}\\]&\\\"]+"
    );
    private static final SimpleDateFormat TS_FMT = new SimpleDateFormat("HH:mm:ss", Locale.US);

    public static class AssetBridge {
        public InputStream open(String name) throws IOException {
            File f = new File(assetsDir, name);
            if (!f.exists()) {
                throw new IOException("Asset not found: " + f.getAbsolutePath());
            }
            return new FileInputStream(f);
        }
    }

    public static void configure(File assets, File data) {
        assetsDir = assets;
        dataDir = data;
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
        File saves = new File(dataDir, "saves");
        if (!saves.exists()) {
            saves.mkdirs();
        }
    }

    public static File filesDir() {
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
        return dataDir;
    }

    public static File logFile() {
        return new File(filesDir(), "server.log");
    }

    public static String redactLog(String str) {
        if (str == null) return "";
        return SECRET_PAT.matcher(str).replaceAll("$1$2***");
    }

    public static synchronized void log(String str) {
        String ts;
        synchronized (TS_FMT) {
            ts = TS_FMT.format(new Date());
        }
        String line = "[" + ts + "] " + str;
        System.out.println(line);
        try (FileOutputStream fos = new FileOutputStream(logFile(), true)) {
            fos.write((line + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) {
        }
    }

    public static String readAsset(String name) throws Exception {
        try (InputStream in = am.open(name)) {
            return new String(readAll(in), StandardCharsets.UTF_8);
        }
    }

    public static byte[] readBytes(File file) throws Exception {
        try (InputStream in = new FileInputStream(file)) {
            return readAll(in);
        }
    }

    public static String readString(File file) throws Exception {
        return new String(readBytes(file), StandardCharsets.UTF_8);
    }

    public static void writeString(File file, String str) throws Exception {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        File tmp = new File(file.getAbsolutePath() + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(tmp)) {
            fos.write(str.getBytes(StandardCharsets.UTF_8));
            fos.flush();
        }
        if (file.exists() && !tmp.renameTo(file)) {
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(str.getBytes(StandardCharsets.UTF_8));
                fos.flush();
            }
            tmp.delete();
        } else if (!file.exists()) {
            tmp.renameTo(file);
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }
}
