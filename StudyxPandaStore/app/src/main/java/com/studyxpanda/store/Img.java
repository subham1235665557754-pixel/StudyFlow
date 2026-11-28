package com.studyxpanda.store;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

// Image loader: memory cache + disk cache (offline / splash ke liye)
public class Img {

    static File dir;

    static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(20 * 1024 * 1024) {
        protected int sizeOf(String k, Bitmap b) {
            return b.getByteCount();
        }
    };

    public static void init(Context c) {
        if (dir == null) {
            dir = new File(c.getApplicationContext().getCacheDir(), "imgs");
            dir.mkdirs();
        }
    }

    static File file(String url) {
        return new File(dir, Integer.toHexString(url.hashCode()) + "_" + url.length());
    }

    // Blocking - background thread se hi call karo
    public static Bitmap fetch(String url) throws Exception {
        Bitmap b = cache.get(url);
        if (b != null) return b;
        byte[] data = null;
        File f = dir != null ? file(url) : null;
        if (f != null && f.exists()) {
            FileInputStream fi = new FileInputStream(f);
            data = readAll(fi);
        }
        if (data == null || data.length == 0) {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0");
            data = readAll(c.getInputStream());
            if (f != null) {
                try {
                    FileOutputStream fo = new FileOutputStream(f);
                    fo.write(data);
                    fo.close();
                } catch (Exception e) {
                    // disk cache optional
                }
            }
        }
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        int s = 1;
        while (o.outWidth / (s * 2) >= 720) s *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = s;
        Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length, o2);
        if (bmp == null) {
            if (f != null) f.delete();
            return null;
        }
        cache.put(url, bmp);
        return bmp;
    }

    static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
        is.close();
        return bo.toByteArray();
    }

    public static void prefetch(final String url) {
        if (url == null || url.length() == 0 || cache.get(url) != null) return;
        Net.EX.execute(new Runnable() {
            public void run() {
                try {
                    fetch(url);
                } catch (Exception e) {
                    // ignore
                }
            }
        });
    }

    // Pehle image khali karta hai, phir load
    public static void load(String url, ImageView iv) {
        iv.setTag(url);
        iv.setImageDrawable(null);
        if (url == null || url.length() == 0) return;
        start(url, iv, 0);
    }

    // url khali / fail ho to fallback resource. Current image pehle se clear nahi hoti.
    public static void loadOrFallback(String url, ImageView iv, int fallbackRes) {
        iv.setTag(url);
        if (url == null || url.length() == 0) {
            iv.setImageResource(fallbackRes);
            return;
        }
        start(url, iv, fallbackRes);
    }

    private static void start(final String url, final ImageView iv, final int fb) {
        Bitmap hit = cache.get(url);
        if (hit != null) {
            iv.setImageBitmap(hit);
            return;
        }
        Net.EX.execute(new Runnable() {
            public void run() {
                Bitmap b = null;
                try {
                    b = fetch(url);
                } catch (Exception e) {
                    // fail
                }
                final Bitmap fbmp = b;
                Net.MAIN.post(new Runnable() {
                    public void run() {
                        if (!url.equals(iv.getTag())) return;
                        if (fbmp != null) iv.setImageBitmap(fbmp);
                        else if (fb != 0) iv.setImageResource(fb);
                    }
                });
            }
        });
    }
}
