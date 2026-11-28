package com.studyfalcon.store;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;

import org.json.JSONObject;

import java.util.List;

public class Notifier {

    static final String CH = "rays_announcements";

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(CH, "Announcements", NotificationManager.IMPORTANCE_HIGH));
        }
    }

    // Background thread se hi call karo (image download hota hai)
    public static void show(Context c, int id, Store.Notice n) {
        ensureChannel(c);
        Img.init(c);
        Store.loadCache(c);

        Intent i = Router.intent(c, n.link, n.title);
        if (i == null) i = new Intent(c, AnnouncementsActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(c, CH);
        } else {
            b = new Notification.Builder(c);
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_ALL);
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle(n.title);
        b.setContentText(n.message);
        b.setContentIntent(pi);
        b.setAutoCancel(true);

        Bitmap pic = null;
        if (n.image != null && n.image.length() > 0) {
            try {
                pic = Img.fetch(n.image);
            } catch (Exception e) {
                // image nahi mili: text notification
            }
        }
        if (pic != null) {
            b.setLargeIcon(pic);
            b.setStyle(new Notification.BigPictureStyle().bigPicture(pic).setSummaryText(n.message));
        } else {
            b.setStyle(new Notification.BigTextStyle().bigText(n.message));
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.notify(id, b.build());
    }

    // JobService (background thread) se
    public static void check(Context c) throws Exception {
        if (!Net.configured()) return;
        String r = Net.request("GET", "/announcements", null);
        JSONObject o = (r == null || r.equals("null") || r.length() < 3) ? null : new JSONObject(r);
        processNow(c.getApplicationContext(), Store.parseNotices(o));
    }

    // Main thread se safe: andar background mein chalta hai
    public static void process(Context c, final List<Store.Notice> list) {
        final Context app = c.getApplicationContext();
        Net.EX.execute(new Runnable() {
            public void run() {
                processNow(app, list);
            }
        });
    }

    // list = newest first. Sirf naye announcements ka notification dikhata hai.
    public static synchronized void processNow(Context c, List<Store.Notice> list) {
        android.content.SharedPreferences sp = Store.sp(c);
        long last = sp.getLong("notified", -1);
        long max = 0;
        for (Store.Notice n : list) max = Math.max(max, n.time);
        if (last < 0) {
            sp.edit().putLong("notified", max).apply(); // pehli baar: purane ka notification nahi
            return;
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            Store.Notice n = list.get(i);
            if (n.time > last) {
                try {
                    show(c, (int) (n.time % 1000000), n);
                } catch (Exception e) {
                    // ignore
                }
            }
        }
        if (max > last) sp.edit().putLong("notified", max).apply();
    }
}
