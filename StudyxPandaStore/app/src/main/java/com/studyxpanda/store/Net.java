package com.studyxpanda.store;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Net {

    public interface Callback {
        void done(String result, String error);
    }

    public static final Handler MAIN = new Handler(Looper.getMainLooper());
    public static final ExecutorService EX = Executors.newFixedThreadPool(4);

    public static boolean configured() {
        String u = Config.FIREBASE_URL;
        return u != null && u.startsWith("http") && !u.contains("YOUR-PROJECT");
    }

    static String url(String path, String token) {
        String u = Config.FIREBASE_URL;
        if (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        if (path == null || path.length() == 0) {
            u += "/.json";
        } else {
            u += path + ".json";
        }
        if (token != null) u += "?auth=" + token;
        return u;
    }

    public static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
        is.close();
        return bo.toString("UTF-8");
    }

    // Firebase Realtime Database call (blocking). GET public hai, baaki sab ke liye admin login chahiye.
    public static String request(String method, String path, String body) throws Exception {
        String token = null;
        if (!"GET".equals(method) && !("PUT".equals(method) && path != null && path.startsWith("/users/"))) throw new Exception("Not allowed");
        HttpURLConnection c = (HttpURLConnection) new URL(url(path, token)).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            OutputStream os = c.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
        }
        int code = c.getResponseCode();
        String s = readAll(code >= 400 ? c.getErrorStream() : c.getInputStream());
        if (code == 401) throw new Exception("Permission denied");
        if (code >= 400) throw new Exception("HTTP " + code + " " + s);
        return s;
    }

    // Generic POST (Firebase Auth ke liye)
    public static String post(String url, String type, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", type);
        OutputStream os = c.getOutputStream();
        os.write(body.getBytes("UTF-8"));
        os.close();
        int code = c.getResponseCode();
        String s = readAll(code >= 400 ? c.getErrorStream() : c.getInputStream());
        if (code >= 400) {
            String m = s;
            try {
                m = new JSONObject(s).getJSONObject("error").getString("message");
            } catch (Exception e) {
                // raw body
            }
            throw new Exception(m);
        }
        return s;
    }

    // Reads several top-level nodes in parallel (keeps /users out of the normal data load)
    static final ExecutorService NODES = Executors.newCachedThreadPool();

    public static String requestNodes(final String... nodes) throws Exception {
        List<Future<String>> fs = new ArrayList<Future<String>>();
        for (final String n : nodes) {
            fs.add(NODES.submit(new Callable<String>() {
                public String call() throws Exception {
                    return request("GET", "/" + n, null);
                }
            }));
        }
        JSONObject out = new JSONObject();
        for (int i = 0; i < nodes.length; i++) {
            String r = fs.get(i).get();
            if (r != null && r.trim().length() > 2 && !r.trim().equals("null")) {
                out.put(nodes[i], new JSONTokener(r).nextValue());
            }
        }
        return out.toString();
    }

    public static void asyncNodes(final String[] nodes, final Callback cb) {
        EX.execute(new Runnable() {
            public void run() {
                String r = null;
                String e = null;
                try {
                    r = requestNodes(nodes);
                } catch (Exception ex) {
                    e = String.valueOf(ex.getMessage());
                }
                final String fr = r;
                final String fe = e;
                MAIN.post(new Runnable() {
                    public void run() {
                        cb.done(fr, fe);
                    }
                });
            }
        });
    }

    public static void async(final String method, final String path, final String body, final Callback cb) {
        EX.execute(new Runnable() {
            public void run() {
                String r = null;
                String e = null;
                try {
                    r = request(method, path, body);
                } catch (Exception ex) {
                    e = String.valueOf(ex.getMessage());
                }
                final String fr = r;
                final String fe = e;
                MAIN.post(new Runnable() {
                    public void run() {
                        cb.done(fr, fe);
                    }
                });
            }
        });
    }
}
