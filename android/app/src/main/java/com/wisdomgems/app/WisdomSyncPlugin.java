package com.wisdomgems.app;

import android.content.Context;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.view.WindowManager;
import android.webkit.WebView;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Wisdom Gems local Wi-Fi sync.
 * The phone runs a tiny web server on the local network only while the user has
 * "Start Wi-Fi sync" switched on. The computer's Wisdom Gems page connects to it
 * with the 4-digit code shown on the phone. Nothing ever leaves the local network.
 */
@CapacitorPlugin(name = "WisdomSync")
public class WisdomSyncPlugin extends Plugin {

    private static final int MAX_BODY = 60 * 1024 * 1024;

    private volatile ServerSocket server;
    private volatile String data = "{}";
    private volatile String code = "";
    private volatile String device = "Phone";

    @PluginMethod
    public void start(PluginCall call) {
        stopServer();
        data = call.getString("data", "{}");
        code = call.getString("code", "");
        device = call.getString("device", "Phone");
        int port = call.getInt("port", 8765);
        try {
            ServerSocket s = new ServerSocket();
            s.setReuseAddress(true);
            s.bind(new InetSocketAddress(port));
            server = s;
        } catch (IOException e) {
            call.reject("Could not open the sync connection: " + e.getMessage());
            return;
        }
        Thread t = new Thread(this::acceptLoop, "wisdomgems-sync");
        t.setDaemon(true);
        t.start();
        keepScreenOn(true);
        JSObject r = new JSObject();
        r.put("ip", localIp());
        r.put("port", port);
        call.resolve(r);
    }

    @PluginMethod
    public void update(PluginCall call) {
        data = call.getString("data", data);
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        stopServer();
        call.resolve();
    }

    @PluginMethod
    public void print(PluginCall call) {
        final String name = call.getString("name", "Wisdom Gems");
        getActivity().runOnUiThread(() -> {
            try {
                WebView wv = getBridge().getWebView();
                PrintManager pm = (PrintManager) getActivity().getSystemService(Context.PRINT_SERVICE);
                PrintDocumentAdapter adapter = wv.createPrintDocumentAdapter(name);
                pm.print(name, adapter, new PrintAttributes.Builder().build());
                call.resolve();
            } catch (Exception e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @Override
    protected void handleOnDestroy() {
        stopServer();
        super.handleOnDestroy();
    }

    private void stopServer() {
        ServerSocket s = server;
        server = null;
        if (s != null) {
            try { s.close(); } catch (IOException ignored) { }
        }
        keepScreenOn(false);
    }

    private void keepScreenOn(boolean on) {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (on) getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
    }

    private void acceptLoop() {
        while (true) {
            ServerSocket s = server;
            if (s == null || s.isClosed()) return;
            try {
                final Socket c = s.accept();
                Thread h = new Thread(() -> handle(c), "wisdomgems-sync-conn");
                h.setDaemon(true);
                h.start();
            } catch (IOException e) {
                return;
            }
        }
    }

    private void handle(Socket sock) {
        try (Socket c = sock) {
            c.setSoTimeout(30000);
            InputStream in = new BufferedInputStream(c.getInputStream());
            OutputStream out = c.getOutputStream();

            // ---- read request head ----
            ByteArrayOutputStream head = new ByteArrayOutputStream();
            int state = 0, b;
            while ((b = in.read()) != -1) {
                head.write(b);
                if (head.size() > 65536) { send(out, 431, "{\"error\":\"header too large\"}"); return; }
                if (b == '\r' && (state == 0 || state == 2)) state++;
                else if (b == '\n' && (state == 1 || state == 3)) { state++; if (state == 4) break; }
                else state = 0;
            }
            String[] lines = head.toString("ISO-8859-1").split("\r\n");
            if (lines.length == 0 || lines[0].isEmpty()) return;
            String[] rl = lines[0].split(" ");
            if (rl.length < 2) return;
            String method = rl[0].toUpperCase(Locale.ROOT);
            String target = rl[1];
            Map<String, String> headers = new HashMap<>();
            for (int i = 1; i < lines.length; i++) {
                int k = lines[i].indexOf(':');
                if (k > 0) headers.put(lines[i].substring(0, k).trim().toLowerCase(Locale.ROOT), lines[i].substring(k + 1).trim());
            }
            String path = target;
            Map<String, String> q = new HashMap<>();
            int qm = target.indexOf('?');
            if (qm >= 0) {
                path = target.substring(0, qm);
                for (String kv : target.substring(qm + 1).split("&")) {
                    int e = kv.indexOf('=');
                    String key = e >= 0 ? kv.substring(0, e) : kv;
                    String val = e >= 0 ? kv.substring(e + 1) : "";
                    q.put(URLDecoder.decode(key, "UTF-8"), URLDecoder.decode(val, "UTF-8"));
                }
            }

            if (method.equals("OPTIONS")) { send(out, 204, null); return; }

            String given = q.get("code");
            if (code.isEmpty() || given == null || !given.equals(code)) {
                send(out, 401, "{\"error\":\"wrong code\"}");
                return;
            }
            String from = q.containsKey("device") ? q.get("device") : "the computer";

            if (method.equals("GET") && path.equals("/hello")) {
                JSObject ev = new JSObject();
                ev.put("device", from);
                notifyListeners("connected", ev);
                JSObject r = new JSObject();
                r.put("app", "wisdom-gems");
                r.put("device", device);
                send(out, 200, r.toString());
                return;
            }
            if (method.equals("GET") && path.equals("/data")) {
                send(out, 200, data);
                return;
            }
            if (method.equals("POST") && path.equals("/data")) {
                int len = 0;
                try { len = Integer.parseInt(headers.getOrDefault("content-length", "0")); } catch (NumberFormatException ignored) { }
                if (len <= 0 || len > MAX_BODY) { send(out, 413, "{\"error\":\"bad size\"}"); return; }
                byte[] body = new byte[len];
                int off = 0;
                while (off < len) {
                    int n = in.read(body, off, len - off);
                    if (n < 0) break;
                    off += n;
                }
                if (off < len) { send(out, 400, "{\"error\":\"incomplete\"}"); return; }
                JSObject ev = new JSObject();
                ev.put("mode", q.containsKey("mode") ? q.get("mode") : "sync");
                ev.put("device", from);
                ev.put("data", new String(body, StandardCharsets.UTF_8));
                notifyListeners("received", ev);
                send(out, 200, "{\"ok\":true}");
                return;
            }
            send(out, 404, "{\"error\":\"not found\"}");
        } catch (Exception ignored) {
        }
    }

    private void send(OutputStream out, int status, String json) throws IOException {
        byte[] body = json == null ? new byte[0] : json.getBytes(StandardCharsets.UTF_8);
        String reason = status == 200 ? "OK" : status == 204 ? "No Content" : status == 401 ? "Unauthorized" : status == 404 ? "Not Found" : "Error";
        String h = "HTTP/1.1 " + status + " " + reason + "\r\n"
                + "Content-Type: application/json; charset=utf-8\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n"
                + "Access-Control-Allow-Headers: Content-Type\r\n"
                + "Access-Control-Allow-Private-Network: true\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: close\r\n\r\n";
        out.write(h.getBytes(StandardCharsets.ISO_8859_1));
        out.write(body);
        out.flush();
    }

    private String localIp() {
        String fallback = "";
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (!(a instanceof Inet4Address) || a.isLoopbackAddress()) continue;
                    String ip = a.getHostAddress();
                    String name = ni.getName().toLowerCase(Locale.ROOT);
                    if (name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan")) return ip;
                    if (a.isSiteLocalAddress() && fallback.isEmpty()) fallback = ip;
                }
            }
        } catch (Exception ignored) { }
        return fallback;
    }
}
