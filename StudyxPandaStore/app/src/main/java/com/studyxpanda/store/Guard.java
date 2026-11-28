package com.studyxpanda.store;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.util.Locale;

// Web-app ke andar ke saare social media links block karke TUMHARE social links kholta hai
public class Guard {

    static final String[] TG = {"t.me", "telegram.me", "telegram.dog", "telegram.org"};
    static final String[] WA = {"wa.me", "whatsapp.com", "whatsapp.net"};
    static final String[] YT = {"youtube.com", "youtu.be", "youtube-nocookie.com"};
    static final String[] IG = {"instagram.com", "instagr.am", "ig.me"};
    // baaki sab social -> tumhara Telegram
    static final String[] OTHER = {"facebook.com", "fb.com", "fb.me", "fb.watch", "twitter.com", "x.com", "snapchat.com",
            "linkedin.com", "discord.gg", "discord.com", "pinterest.com", "reddit.com", "threads.net", "tiktok.com", "t.co"};

    // returned by redirect() when the link must simply be blocked (nothing opens)
    public static final String BLOCK = "#blocked";

    static String yt() {
        String m = Store.cfg.ytMode;
        if (m.equals("block") || m.equals("blockall")) return BLOCK;
        if (m.equals("allow")) return null;
        return Store.cfg.youtube;
    }

    public static boolean isYoutubeHost(String url) {
        try {
            String h = Uri.parse(url).getHost();
            return h != null && match(h.toLowerCase(Locale.US), YT);
        } catch (Exception e) {
            return false;
        }
    }

    static boolean match(String host, String[] list) {
        for (String d : list) {
            if (host.equals(d) || host.endsWith("." + d)) return true;
        }
        return false;
    }

    // Social link hai to tumhara official link return karta hai, warna null
    public static String redirect(String url) {
        if (url == null) return null;
        String u = url.trim();
        String low = u.toLowerCase(Locale.US);
        Store.Cfg c = Store.cfg;

        if (low.startsWith("tg:")) return c.telegram;
        if (low.startsWith("whatsapp:")) return c.whatsapp;
        if (low.startsWith("vnd.youtube:")) return yt();
        if (low.startsWith("instagram:")) return c.instagram;
        if (low.startsWith("fb:") || low.startsWith("twitter:") || low.startsWith("snapchat:")) return c.telegram;

        if (low.startsWith("intent:")) {
            if (low.contains("org.telegram") || low.contains("scheme=tg")) return c.telegram;
            if (low.contains("com.whatsapp")) return c.whatsapp;
            if (low.contains("com.google.android.youtube")) return yt();
            if (low.contains("com.instagram")) return c.instagram;
            if (low.contains("com.facebook") || low.contains("com.twitter") || low.contains("com.snapchat")) return c.telegram;
            return null;
        }

        String host = null;
        try {
            host = Uri.parse(u).getHost();
        } catch (Exception e) {
            // ignore
        }
        if (host == null) return null;
        host = host.toLowerCase(Locale.US);
        if (match(host, TG)) return c.telegram;
        if (match(host, WA)) return c.whatsapp;
        if (match(host, YT)) return yt();
        if (match(host, IG)) return c.instagram;
        if (match(host, OTHER)) return c.telegram;
        return null;
    }

    public static void openOfficial(Activity a, String link) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
            Toaster.show(a, "Opening official link", Toaster.INFO);
        } catch (Exception e) {
            // koi app nahi
        }
    }
}
