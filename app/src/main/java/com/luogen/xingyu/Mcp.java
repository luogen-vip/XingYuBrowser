package com.luogen.xingyu;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.List;

/**
 * 本机 MCP 风格接口：仅监听 127.0.0.1:9377，需 Bearer 令牌。
 * GET /status            当前标签与版本
 * GET /open?url=...      打开网页
 * POST /open {"url":"..."}
 */
public class Mcp {

    public static final int PORT = 9377;

    private static volatile ServerSocket server;
    private static volatile Thread worker;

    public static String newToken() {
        byte[] b = new byte[24];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    public static synchronized void start(Context c) {
        if (server != null) return;
        final Context app = c.getApplicationContext();
        worker = new Thread(() -> loop(app), "xy-mcp");
        worker.setDaemon(true);
        worker.start();
    }

    public static synchronized void stop() {
        try {
            if (server != null) server.close();
        } catch (Throwable ignore) {
        }
        server = null;
        if (worker != null) worker.interrupt();
        worker = null;
    }

    private static void loop(Context app) {
        try {
            ServerSocket ss = new ServerSocket(PORT, 8, InetAddress.getByName("127.0.0.1"));
            server = ss;
            while (!ss.isClosed()) {
                Socket s = ss.accept();
                try {
                    handle(app, s);
                } catch (Throwable ignore) {
                } finally {
                    try {
                        s.close();
                    } catch (Throwable ignore) {
                    }
                }
            }
        } catch (Throwable ignore) {
            server = null;
        }
    }

    private static void handle(Context app, Socket s) throws Exception {
        s.setSoTimeout(8000);
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        String line = in.readLine();
        if (line == null) return;
        String[] first = line.split(" ");
        String method = first.length > 0 ? first[0] : "";
        String path = first.length > 1 ? first[1] : "/";
        String auth = null;
        String lenHeader = null;
        String h;
        int guard = 0;
        while ((h = in.readLine()) != null && !h.isEmpty() && guard++ < 40) {
            int i = h.indexOf(':');
            if (i <= 0) continue;
            String k = h.substring(0, i).trim().toLowerCase();
            String v = h.substring(i + 1).trim();
            if (k.equals("authorization")) auth = v;
            if (k.equals("content-length")) lenHeader = v;
        }
        int len = 0;
        try {
            len = lenHeader == null ? 0 : Integer.parseInt(lenHeader);
        } catch (Throwable ignore) {
        }
        if (len > 4096) len = 4096;
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < len; i++) {
            int ch = in.read();
            if (ch < 0) break;
            body.append((char) ch);
        }

        String token = Prefs.mcpToken(app);
        String given = auth != null && auth.toLowerCase().startsWith("bearer ")
                ? auth.substring(7).trim() : query(path, "token");
        if (token == null || token.isEmpty() || given == null || !token.equals(given)) {
            send(s, 401, "{\"ok\":false,\"error\":\"unauthorized\"}");
            return;
        }

        String route = path.contains("?") ? path.substring(0, path.indexOf('?')) : path;
        if (route.equals("/status") && method.equals("GET")) {
            send(s, 200, status(app).toString());
            return;
        }
        if (route.equals("/open")) {
            String url = query(path, "url");
            if ((url == null || url.isEmpty()) && body.length() > 0) {
                try {
                    url = new JSONObject(body.toString()).optString("url", "");
                } catch (Throwable ignore) {
                }
            }
            if (url == null || url.isEmpty() || !(url.startsWith("http://") || url.startsWith("https://"))) {
                send(s, 400, "{\"ok\":false,\"error\":\"invalid url\"}");
                return;
            }
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.setClass(app, BrowserActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                app.startActivity(i);
                send(s, 200, "{\"ok\":true,\"opened\":\"" + esc(url) + "\"}");
            } catch (Throwable t) {
                send(s, 500, "{\"ok\":false,\"error\":\"open failed\"}");
            }
            return;
        }
        send(s, 404, "{\"ok\":false,\"error\":\"not found\"}");
    }

    private static JSONObject status(Context app) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", true);
            o.put("app", "星宇浏览器");
            o.put("version", SettingsActivity.VERSION);
            o.put("engine", "GeckoView");
            JSONArray arr = new JSONArray();
            List<Tabs.Tab> tabs = Tabs.list;
            int cur = Tabs.current;
            for (int i = 0; i < tabs.size(); i++) {
                Tabs.Tab t = tabs.get(i);
                JSONObject j = new JSONObject();
                j.put("index", i);
                j.put("title", t.title == null ? "" : t.title);
                j.put("url", t.url == null ? "" : t.url);
                j.put("incognito", t.incognito);
                j.put("current", i == cur);
                arr.put(j);
            }
            o.put("tabs", arr);
        } catch (Throwable ignore) {
        }
        return o;
    }

    private static String query(String path, String key) {
        int q = path.indexOf('?');
        if (q < 0) return null;
        String[] parts = path.substring(q + 1).split("&");
        for (String p : parts) {
            int i = p.indexOf('=');
            if (i <= 0) continue;
            if (p.substring(0, i).equals(key)) {
                try {
                    return URLDecoder.decode(p.substring(i + 1), "UTF-8");
                } catch (Throwable t) {
                    return null;
                }
            }
        }
        return null;
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void send(Socket s, int code, String json) throws Exception {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        OutputStream out = s.getOutputStream();
        String head = "HTTP/1.1 " + code + " " + (code == 200 ? "OK" : "Error") + "\r\n"
                + "Content-Type: application/json; charset=utf-8\r\n"
                + "Content-Length: " + data.length + "\r\n"
                + "Connection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.UTF_8));
        out.write(data);
        out.flush();
    }
}
