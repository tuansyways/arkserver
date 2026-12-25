package com.arkrecode.launcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HttpCore {
    private final String bindHost;
    private final int port;
    private final Handler handler;
    private ServerSocket ss;
    private volatile boolean running = false;
    private final ExecutorService pool = Executors.newFixedThreadPool(32, r -> {
        Thread t = new Thread(r, "http-conn");
        t.setDaemon(true);
        return t;
    });

    public interface Handler {
        Resp handle(String method, String path, Map<String, String> headers, byte[] body) throws Exception;
    }

    public static class Resp {
        public final byte[] body;
        public final String contentType;
        public final int status;
        public InputStream stream;
        public long streamLen;

        public Resp(int status, byte[] body, String contentType) {
            this.status = status;
            this.body = body;
            this.contentType = contentType;
        }

        public static Resp json(String str) {
            return new Resp(200, str.getBytes(StandardCharsets.UTF_8), "application/json; charset=utf-8");
        }

        public static Resp html(String str) {
            return new Resp(200, str.getBytes(StandardCharsets.UTF_8), "text/html; charset=utf-8");
        }
    }

    public HttpCore(int port, Handler handler) {
        this("127.0.0.1", port, handler);
    }

    public HttpCore(String bindHost, int port, Handler handler) {
        this.bindHost = bindHost;
        this.port = port;
        this.handler = handler;
    }

    public synchronized void start() throws IOException {
        if (this.running) return;
        ServerSocket serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(InetAddress.getByName(this.bindHost), this.port), 128);
        this.ss = serverSocket;
        this.running = true;
        Thread acceptThread = new Thread(this::acceptLoop, "http-accept-" + this.port);
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptLoop() {
        while (this.running) {
            try {
                Socket sock = this.ss.accept();
                this.pool.execute(() -> serve(sock));
            } catch (Exception e) {
                if (this.running) {
                    ServerService.log("accept err port=" + this.port + ": " + e);
                    try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                }
            }
        }
    }

    private void serve(Socket sock) {
        try {
            sock.setTcpNoDelay(true);
            sock.setSoTimeout(30000);
            InputStream in = sock.getInputStream();
            OutputStream out = sock.getOutputStream();

            String head = readUntil(in, "\r\n\r\n");
            if (head == null) return;

            String[] lines = head.split("\r\n");
            if (lines.length == 0) return;
            String[] reqLine = lines[0].split(" ");
            if (reqLine.length < 2) return;

            String method = reqLine[0];
            String path = reqLine[1];
            Map<String, String> headers = new HashMap<>();
            for (int i = 1; i < lines.length; i++) {
                int colon = lines[i].indexOf(':');
                if (colon > 0) {
                    headers.put(
                            lines[i].substring(0, colon).trim().toLowerCase(Locale.US),
                            lines[i].substring(colon + 1).trim()
                    );
                }
            }

            byte[] body;
            String te = headers.get("transfer-encoding");
            if (te != null && te.toLowerCase(Locale.US).contains("chunked")) {
                body = readChunked(in);
            } else {
                int contentLen = 0;
                String cl = headers.get("content-length");
                if (cl != null) {
                    try { contentLen = Integer.parseInt(cl.trim()); } catch (Exception ignored) {}
                }
                body = new byte[Math.max(0, contentLen)];
                int pos = 0;
                while (pos < contentLen) {
                    int r = in.read(body, pos, contentLen - pos);
                    if (r < 0) return;
                    pos += r;
                }
            }

            Resp resp;
            try {
                resp = this.handler.handle(method, path, headers, body);
                if (resp == null) {
                    resp = new Resp(404, "{}".getBytes(StandardCharsets.UTF_8), "application/json; charset=utf-8");
                }
            } catch (Exception ex) {
                resp = Resp.json("{\"ok\":false,\"err\":" + jstr(String.valueOf(ex)) + "}");
            }
            FcFix264.writeResponse(out, resp);
        } catch (Throwable t) {
            FcFix264.logServeError(t);
        } finally {
            try { sock.close(); } catch (Exception ignored) {}
        }
    }

    private static byte[] readChunked(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        while (true) {
            String sizeLine = readUntil(in, "\r\n");
            if (sizeLine == null) break;
            sizeLine = sizeLine.trim();
            int semi = sizeLine.indexOf(';');
            if (semi >= 0) sizeLine = sizeLine.substring(0, semi).trim();
            if (sizeLine.isEmpty()) continue;
            int chunkSize = Integer.parseInt(sizeLine, 16);
            if (chunkSize <= 0) {
                readUntil(in, "\r\n");
                break;
            }
            byte[] buf = new byte[chunkSize];
            int pos = 0;
            while (pos < chunkSize) {
                int r = in.read(buf, pos, chunkSize - pos);
                if (r < 0) return bos.toByteArray();
                pos += r;
            }
            bos.write(buf);
            readUntil(in, "\r\n");
        }
        return bos.toByteArray();
    }

    public synchronized void stop() {
        this.running = false;
        try {
            if (this.ss != null) this.ss.close();
        } catch (Exception ignored) {}
        this.pool.shutdownNow();
    }

    public boolean isRunning() {
        return this.running;
    }

    private static String readUntil(InputStream inputStream, String delim) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] bytes = delim.getBytes(StandardCharsets.ISO_8859_1);
        int matched = 0;
        do {
            int read = inputStream.read();
            if (read < 0) return null;
            bos.write(read);
            byte b = (byte) read;
            if (b == bytes[matched]) {
                matched++;
                if (matched == bytes.length) {
                    return new String(bos.toByteArray(), StandardCharsets.ISO_8859_1);
                }
            } else {
                matched = (b == bytes[0]) ? 1 : 0;
            }
        } while (bos.size() <= 262144);
        return null;
    }

    public static boolean portOpen(int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress("127.0.0.1", port), 300);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static String jstr(String str) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : str.toCharArray()) {
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c < ' ') {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
