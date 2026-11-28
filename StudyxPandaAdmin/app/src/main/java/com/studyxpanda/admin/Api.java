package com.studyxpanda.admin;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Firebase Auth (email + password) and Realtime Database over plain REST. No libraries needed.
public class Api {

    public interface CB {
        void done(String result, String error);
    }

    static final Handler MAIN = new Handler(Looper.getMainLooper());
    static final ExecutorService EX = Executors.newFixedThreadPool(3);

    static String idToken = "", refresh = "", email = "";
    static long expires = 0;

    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("admin", 0);
    }

    // true if a saved login exists
    static boolean restore(Context c) {
        SharedPreferences p = sp(c);
        refresh = p.getString("refresh", "");
        email = p.getString("email", "");
        return refresh.length() > 0;
    }

    static void logout(Context c) {
        idToken = "";
        refresh = "";
        expires = 0;
        sp(c).edit().remove("refresh").apply();
    }

    static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
        is.close();
        return bo.toString("UTF-8");
    }

    static String http(String method, String url, String type, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(15000);
        c.setReadTimeout(25000);
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", type);
            OutputStream os = c.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
        }
        int code = c.getResponseCode();
        String s = readAll(code >= 400 ? c.getErrorStream() : c.getInputStream());
        if (code >= 400) {
            String m = s;
            try {
                Object err = new JSONObject(s).get("error");
                if (err instanceof JSONObject) m = ((JSONObject) err).optString("message", s);
                else m = String.valueOf(err);
            } catch (Exception e) {
                // raw body
            }
            if (code == 401 || code == 403 || "Permission denied".equals(m)) m = "Permission denied. The email you signed in with is not the admin email in your Firebase rules.";
            throw new Exception(m);
        }
        return s;
    }

    // ---------- sign in ----------

    static void login(final Context c, final String em, final String pw, final CB cb) {
        run(new Job() {
            public String go() throws Exception {
                JSONObject b = new JSONObject();
                b.put("email", em);
                b.put("password", pw);
                b.put("returnSecureToken", true);
                String r = http("POST", "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=" + Cfg.API_KEY, "application/json", b.toString());
                JSONObject o = new JSONObject(r);
                idToken = o.getString("idToken");
                refresh = o.getString("refreshToken");
                expires = System.currentTimeMillis() + (o.optLong("expiresIn", 3600L) - 120L) * 1000L;
                email = em;
                sp(c).edit().putString("refresh", refresh).putString("email", em).apply();
                return "ok";
            }
        }, cb);
    }

    // valid id token (refreshes it when it is about to expire)
    static synchronized String token(Context c) throws Exception {
        if (idToken.length() > 0 && System.currentTimeMillis() < expires) return idToken;
        if (refresh.length() == 0) throw new Exception("NOT_SIGNED_IN");
        String r;
        try {
            r = http("POST", "https://securetoken.googleapis.com/v1/token?key=" + Cfg.API_KEY, "application/x-www-form-urlencoded",
                    "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(refresh, "UTF-8"));
        } catch (Exception e) {
            String m = String.valueOf(e.getMessage());
            if (m.contains("TOKEN") || m.contains("INVALID") || m.contains("USER_")) throw new Exception("NOT_SIGNED_IN");
            throw e;
        }
        JSONObject o = new JSONObject(r);
        idToken = o.getString("id_token");
        refresh = o.optString("refresh_token", refresh);
        long ex = 3600L;
        try {
            ex = Long.parseLong(o.optString("expires_in", "3600"));
        } catch (Exception e) {
            ex = 3600L;
        }
        expires = System.currentTimeMillis() + (ex - 120L) * 1000L;
        sp(c).edit().putString("refresh", refresh).apply();
        return idToken;
    }

    // ---------- database ----------

    // path like "/apps/app1" or "/config" or "" (whole database). Blocking.
    static String req(Context c, String method, String path, String body) throws Exception {
        String u = Cfg.FIREBASE_URL;
        if (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        if (path == null || path.length() == 0 || path.equals("/")) u += "/.json";
        else u += (path.startsWith("/") ? path : "/" + path) + ".json";
        u += "?auth=" + token(c);
        return http(method, u, "application/json", body);
    }

    interface Job {
        String go() throws Exception;
    }

    static void run(final Job j, final CB cb) {
        EX.execute(new Runnable() {
            public void run() {
                String r = null;
                String e = null;
                try {
                    r = j.go();
                } catch (Exception ex) {
                    e = String.valueOf(ex.getMessage());
                }
                final String fr = r, fe = e;
                MAIN.post(new Runnable() {
                    public void run() {
                        cb.done(fr, fe);
                    }
                });
            }
        });
    }

    static void async(final Context c, final String method, final String path, final String body, CB cb) {
        run(new Job() {
            public String go() throws Exception {
                return req(c, method, path, body);
            }
        }, cb);
    }

    // ---------- links are stored scrambled (same as the store app) ----------

    private static byte[] xor(byte[] b) throws Exception {
        byte[] k = Cfg.OBF_KEY.getBytes("UTF-8");
        for (int i = 0; i < b.length; i++) b[i] = (byte) (b[i] ^ k[i % k.length]);
        return b;
    }

    static String enc(String s) {
        if (s == null || s.length() == 0) return "";
        if (s.startsWith(Crypt.PFX) || s.startsWith("enc:")) return s;
        try {
            return Crypt.encrypt(Cfg.OBF_KEY.getBytes("UTF-8"), s);
        } catch (Exception e) {
            return s;
        }
    }

    static String dec(String s) {
        if (s == null) return "";
        if (s.startsWith(Crypt.PFX)) {
            try {
                return Crypt.decrypt(Cfg.OBF_KEY.getBytes("UTF-8"), s);
            } catch (Exception e) {
                return "";
            }
        }
        if (!s.startsWith("enc:")) return s;
        try {
            return new String(xor(Base64.decode(s.substring(4), Base64.URL_SAFE | Base64.NO_WRAP)), "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
