package com.studyflow.store;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class Store {
    public static class AppItem {
        public String id = "", name = "", url = "", icon = "", version = "", size = "", desc = "", color = "", shots = "";
        public boolean featured = false;
        public boolean hideHeader = true;
        public String hideCss = "";
        public boolean showTitle = false;
        public java.util.List<String> srvNames = new java.util.ArrayList<String>();
        public java.util.List<String> srvUrls = new java.util.ArrayList<String>();
        public long order = 999;
    }
    public static class Slide {
        public String id = "", title = "", image = "", link = "";
        public long order = 999;
    }
    public static class Notice {
        public String id = "", title = "", message = "", priority = "normal", image = "", link = "";
        public long time = 0;
    }
    public static class MenuItem {
        public String id = "", title = "", link = "", icon = "web";
        public long order = 999;
    }
    public static class Tile {
        public String id = "", title = "", sub = "", link = "", icon = "web", color = "";
        public long order = 999;
    }
    public static class Hub {
        public String title = "Study Hub";
        public String sub = "AI Doubt \u2022 Focus \u2022 Tasks \u2022 Notes \u2022 Flashcards";
        public String tip = "", tipLink = "";
        public boolean hideDoubt, hideFocus, hideTasks, hideNotes, hideCards, hideRes;
    }
    public static class Cfg {
        public String storeName = Config.DEFAULT_STORE_NAME;
        public String tagline = "Discover \u2022 Download \u2022 Explore";
        public String logo = "";
        public String splashLogo = "";
        public String devName = "STUDY FLOW Team";
        public String devDesc = "Secure, premium, and lightning-fast study apps for everyone.";
        public String devLogo = "";
        public String devTelegram = "", devInstagram = "", devYoutube = "", devWhatsapp = "";
        public String telegram = "https://t.me/STIDYEAGLE";
        public String ytMode = "redirect";
        public String youtube = "";
        public String whatsapp = "https://whatsapp.com/channel/0029VbEPzf2JENxz98kvJP2L";
        public String instagram = "";
        public String shareText = "Download STUDY FLOW: ";
        public boolean maint = false;
        public String maintTitle = "Under maintenance";
        public String maintMsg = "We are improving the app. Please check back in a little while.";
        public boolean forceUpdate = false;
        public int minVersion = 0;
        public String updTitle = "Update required";
        public String updMsg = "A new version is available. Please update to continue.";
        public String updUrl = "";
        public String updBtn = "Update now";
    }
    public static int status(Context c) {
        if (cfg.maint) return 1;
        if (cfg.forceUpdate) {
            int cur = 0;
            try { cur = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; } catch (Exception e) { cur = 0; }
            if (cfg.minVersion <= 0 || cur < cfg.minVersion) return 2;
        }
        return 0;
    }
    public static List<AppItem> apps = new ArrayList<AppItem>();
    public static List<Slide> slides = new ArrayList<Slide>();
    public static List<Notice> notices = new ArrayList<Notice>();
    public static List<MenuItem> menu = new ArrayList<MenuItem>();
    public static List<Tile> tiles = new ArrayList<Tile>();
    public static Hub hub = new Hub();
    public static Cfg cfg = new Cfg();
    public static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("store", 0);
    }
    private static byte[] ADMIN_KEY() {
        try { return "TG-StudyFlow".getBytes("UTF-8"); }
        catch (Exception e) { return "TG-StudyFlow".getBytes(); }
    }
    private static byte[] xor(byte[] b) throws Exception {
        byte[] k = Native.keyBytes();
        for (int i = 0; i < b.length; i++) b[i] = (byte) (b[i] ^ k[i % k.length]);
        return b;
    }
    public static String enc(String s) {
        if (s == null || s.length() == 0) return "";
        if (s.startsWith(Crypt.PFX)) return s;
        try { return Crypt.encrypt(ADMIN_KEY(), s); } catch (Exception e) { return s; }
    }
    public static String dec(String s) {
        if (s == null) return "";
        if (s.startsWith(Crypt.PFX)) {
            try { return Crypt.decrypt(ADMIN_KEY(), s); } catch (Exception e) { return ""; }
        }
        if (!s.startsWith("enc:")) return s;
        try { return new String(xor(Base64.decode(s.substring(4), Base64.URL_SAFE | Base64.NO_WRAP)), "UTF-8"); } catch (Exception e) { return ""; }
    }
    public static AppItem appById(String id) {
        for (AppItem a : apps) if (a.id.equals(id)) return a;
        return null;
    }
    public static void loadCache(Context c) {
        String r = sp(c).getString("root", null);
        if (r != null) parse(r);
    }
    public static void save(Context c, String root) {
        sp(c).edit().putString("root", root).apply();
    }
    public static long maxNoticeTime() {
        long m = 0;
        for (Notice n : notices) m = Math.max(m, n.time);
        return m;
    }
    public static boolean hasUnread(Context c) {
        return maxNoticeTime() > sp(c).getLong("seen", 0);
    }
    public static void markSeen(Context c) {
        sp(c).edit().putLong("seen", maxNoticeTime()).apply();
    }
    private static String nz(String v, String def) {
        return (v == null || v.trim().length() == 0) ? def : v;
    }
    private static String s(JSONObject o, String k, String def) {
        if (o == null) return def;
        String v = o.optString(k, def);
        return v == null ? def : v;
    }
        public static synchronized void parse(String root) {
        List<AppItem> la = new ArrayList<AppItem>();
        List<Slide> ls = new ArrayList<Slide>();
        List<Notice> ln = new ArrayList<Notice>();
        List<MenuItem> lm = new ArrayList<MenuItem>();
        List<Tile> lt = new ArrayList<Tile>();
        Hub hb = new Hub();
        Cfg cf = new Cfg();
        try {
            if (root != null && root.length() > 4 && !root.equals("null")) {
                JSONObject o = new JSONObject(root);
                JSONObject co = o.optJSONObject("config");
                if (co != null) {
                    cf.storeName = nz(s(co, "storeName", ""), cf.storeName);
                    cf.tagline = nz(s(co, "tagline", ""), cf.tagline);
                    cf.logo = s(co, "logo", "");
                    cf.splashLogo = s(co, "splashLogo", "");
                    cf.devName = nz(s(co, "devName", ""), cf.devName);
                    cf.devDesc = nz(s(co, "devDesc", ""), cf.devDesc);
                    cf.devLogo = s(co, "devLogo", "");
                    cf.devTelegram = s(co, "devTelegram", "").trim();
                    cf.devInstagram = s(co, "devInstagram", "").trim();
                    cf.devYoutube = s(co, "devYoutube", "").trim();
                    cf.devWhatsapp = s(co, "devWhatsapp", "").trim();
                    cf.telegram = nz(s(co, "telegram", ""), cf.telegram);
                    cf.youtube = nz(s(co, "youtube", ""), cf.youtube);
                    String ym = s(co, "ytMode", "redirect").trim().toLowerCase(java.util.Locale.US);
                    cf.ytMode = (ym.equals("block") || ym.equals("allow") || ym.equals("blockall")) ? ym : "redirect";
                    cf.whatsapp = nz(s(co, "whatsapp", ""), cf.whatsapp);
                    cf.instagram = nz(s(co, "instagram", ""), cf.instagram);
                    cf.shareText = nz(s(co, "shareText", ""), cf.shareText);
                    cf.maint = co.optBoolean("maintenance", false);
                    cf.maintTitle = nz(s(co, "maintTitle", ""), cf.maintTitle);
                    cf.maintMsg = nz(s(co, "maintMsg", ""), cf.maintMsg);
                    cf.forceUpdate = co.optBoolean("forceUpdate", false);
                    cf.minVersion = co.optInt("minVersion", 0);
                    cf.updTitle = nz(s(co, "updTitle", ""), cf.updTitle);
                    cf.updMsg = nz(s(co, "updMsg", ""), cf.updMsg);
                    cf.updUrl = s(co, "updUrl", "");
                    cf.updBtn = nz(s(co, "updBtn", ""), cf.updBtn);
                }
                JSONObject ao = o.optJSONObject("apps");
                if (ao != null) {
                    Iterator<String> it = ao.keys();
                    while (it.hasNext()) {
                        String id = it.next();
                        JSONObject a = ao.optJSONObject(id);
                        if (a == null) continue;
                        AppItem x = new AppItem();
                        x.id = id;
                        x.name = s(a, "name", "");
                        x.url = dec(s(a, "url", ""));
                        x.icon = s(a, "icon", "");
                        x.version = s(a, "version", "");
                        x.size = s(a, "size", "");
                        x.desc = s(a, "desc", "");
                        x.color = s(a, "color", "");
                        x.shots = s(a, "shots", "");
                        x.featured = a.optBoolean("featured", false);
                        x.hideHeader = a.optBoolean("hideHeader", true);
                        x.hideCss = s(a, "hideCss", "");
                        x.showTitle = a.optBoolean("showTitle", false);
                        JSONArray sa = a.optJSONArray("servers");
                        if (sa != null) {
                            for (int k = 0; k < sa.length(); k++) {
                                Object rawObj = sa.opt(k);
                                if (rawObj instanceof String) {
                                    String su = dec(((String) rawObj).trim());
                                    if (su.length() > 0) {
                                        x.srvNames.add("Server " + (x.srvNames.size() + 1));
                                        x.srvUrls.add(su);
                                    }
                                    continue;
                                }
                                JSONObject so = sa.optJSONObject(k);
                                if (so == null) continue;
                                String su = dec(s(so, "url", ""));
                                if (su.length() == 0) su = dec(s(so, "link", ""));
                                if (su.length() == 0) su = dec(s(so, "website", ""));
                                if (su.length() == 0) su = dec(s(so, "value", ""));
                                if (su.length() == 0) continue;
                                String sn = s(so, "name", "");
                                if (sn.length() == 0) sn = s(so, "title", "");
                                x.srvNames.add(sn.length() > 0 ? sn : "Server " + (x.srvNames.size() + 1));
                                x.srvUrls.add(su);
                            }
                        }
                        JSONObject sm = a.optJSONObject("servers");
                        if (sm != null) {
                            ArrayList<String> mKeys = new ArrayList<String>();
                            Iterator<String> mIt = sm.keys();
                            while (mIt.hasNext()) mKeys.add(mIt.next());
                            Collections.sort(mKeys);
                            for (String key : mKeys) {
                                Object rawObj = sm.opt(key);
                                if (rawObj instanceof String) {
                                    String su = dec(((String) rawObj).trim());
                                    if (su.length() > 0) {
                                        x.srvNames.add("Server " + (x.srvNames.size() + 1));
                                        x.srvUrls.add(su);
                                    }
                                    continue;
                                }
                                JSONObject so = sm.optJSONObject(key);
                                if (so == null) continue;
                                String su = dec(s(so, "url", ""));
                                if (su.length() == 0) su = dec(s(so, "link", ""));
                                if (su.length() == 0) su = dec(s(so, "website", ""));
                                if (su.length() == 0) su = dec(s(so, "value", ""));
                                if (su.length() == 0) continue;
                                String sn = s(so, "name", "");
                                if (sn.length() == 0) sn = s(so, "title", "");
                                x.srvNames.add(sn.length() > 0 ? sn : "Server " + (x.srvNames.size() + 1));
                                x.srvUrls.add(su);
                            }
                        }
                        if (x.srvUrls.isEmpty() && x.url.length() == 0) {
                            String[] keys2 = {"link", "website", "websiteUrl", "webUrl", "appUrl", "serverUrl", "server1", "server1Url"};
                            for (String kk : keys2) {
                                String v = dec(s(a, kk, "")).trim();
                                if (v.length() > 0) { x.url = v; break; }
                            }
                        }
                        if (x.srvUrls.isEmpty() && x.url.length() > 0) {
                            x.srvNames.add("Server 1");
                            x.srvUrls.add(x.url);
                        } else if (!x.srvUrls.isEmpty()) {
                            x.url = x.srvUrls.get(0);
                        }
                        x.order = a.optLong("order", 999);
                        la.add(x);
                    }
                    Collections.sort(la, new Comparator<AppItem>() {
                        public int compare(AppItem a, AppItem b) {
                            if (a.order != b.order) return a.order < b.order ? -1 : 1;
                            return a.name.compareToIgnoreCase(b.name);
                        }
                    });
                }
                JSONObject so = o.optJSONObject("slides");
                if (so != null) {
                    Iterator<String> it = so.keys();
                    while (it.hasNext()) {
                        String id = it.next();
                        JSONObject a = so.optJSONObject(id);
                        if (a == null) continue;
                        Slide x = new Slide();
                        x.id = id;
                        x.title = s(a, "title", "");
                        x.image = s(a, "image", "");
                        x.link = dec(s(a, "link", ""));
                        x.order = a.optLong("order", 999);
                        ls.add(x);
                    }
                    Collections.sort(ls, new Comparator<Slide>() {
                        public int compare(Slide a, Slide b) {
                            return a.order == b.order ? 0 : (a.order < b.order ? -1 : 1);
                        }
                    });
                }
                ln = parseNotices(o.optJSONObject("announcements"));
                lm = parseMenu(o.optJSONObject("menu"));
                lt = parseTiles(o.optJSONObject("hubtiles"));
                hb = parseHub(o.optJSONObject("studyhub"));
            }
        } catch (Exception e) {
            return;
        }
        apps = la;
        slides = ls;
        notices = ln;
        menu = lm;
        tiles = lt;
        hub = hb;
        cfg = cf;
        }
        public static synchronized void parseHubNodes(String hubJson, String tilesJson) {
        try {
            JSONObject h = (hubJson == null || hubJson.trim().length() < 3 || hubJson.trim().equals("null")) ? null : new JSONObject(hubJson);
            JSONObject t = (tilesJson == null || tilesJson.trim().length() < 3 || tilesJson.trim().equals("null")) ? null : new JSONObject(tilesJson);
            hub = parseHub(h);
            tiles = parseTiles(t);
        } catch (Exception e) {}
    }
    static boolean shown(JSONObject o) {
        return o.optBoolean("show", true);
    }
    public static List<MenuItem> parseMenu(JSONObject mo) {
        List<MenuItem> l = new ArrayList<MenuItem>();
        if (mo == null) return l;
        Iterator<String> it = mo.keys();
        while (it.hasNext()) {
            String id = it.next();
            JSONObject a = mo.optJSONObject(id);
            if (a == null || !shown(a)) continue;
            MenuItem m = new MenuItem();
            m.id = id;
            m.title = s(a, "title", "");
            m.link = dec(s(a, "link", ""));
            m.icon = nz(s(a, "icon", ""), "web");
            m.order = a.optLong("order", 999);
            if (m.title.trim().length() > 0) l.add(m);
        }
        Collections.sort(l, new Comparator<MenuItem>() {
            public int compare(MenuItem a, MenuItem b) {
                return a.order == b.order ? 0 : (a.order < b.order ? -1 : 1);
            }
        });
        return l;
    }
    public static List<Tile> parseTiles(JSONObject to) {
        List<Tile> l = new ArrayList<Tile>();
        if (to == null) return l;
        Iterator<String> it = to.keys();
        while (it.hasNext()) {
            String id = it.next();
            JSONObject a = to.optJSONObject(id);
            if (a == null || !shown(a)) continue;
            Tile t = new Tile();
            t.id = id;
            t.title = s(a, "title", "");
            t.sub = s(a, "sub", "");
            t.link = dec(s(a, "link", ""));
            t.icon = nz(s(a, "icon", ""), "web");
            t.color = s(a, "color", "");
            t.order = a.optLong("order", 999);
            if (t.title.trim().length() > 0) l.add(t);
        }
        Collections.sort(l, new Comparator<Tile>() {
            public int compare(Tile a, Tile b) {
                return a.order == b.order ? 0 : (a.order < b.order ? -1 : 1);
            }
        });
        return l;
    }
    public static Hub parseHub(JSONObject o) {
        Hub h = new Hub();
        if (o == null) return h;
        h.title = nz(s(o, "title", ""), h.title);
        h.sub = nz(s(o, "sub", ""), h.sub);
        h.tip = s(o, "tip", "");
        h.tipLink = dec(s(o, "tipLink", ""));
        h.hideDoubt = o.optBoolean("hideDoubt", false);
        h.hideFocus = o.optBoolean("hideFocus", false);
        h.hideTasks = o.optBoolean("hideTasks", false);
        h.hideNotes = o.optBoolean("hideNotes", false);
        h.hideCards = o.optBoolean("hideCards", false);
        h.hideRes = o.optBoolean("hideResources", false);
        return h;
    }
    public static List<Notice> parseNotices(JSONObject no) {
        List<Notice> ln = new ArrayList<Notice>();
        if (no != null) {
            Iterator<String> it = no.keys();
            while (it.hasNext()) {
                String id = it.next();
                JSONObject n = no.optJSONObject(id);
                if (n == null) continue;
                Notice x = new Notice();
                x.id = id;
                x.title = s(n, "title", "");
                x.message = s(n, "message", "");
                x.priority = s(n, "priority", "normal");
                x.image = s(n, "image", "");
                x.link = dec(s(n, "link", ""));
                x.time = n.optLong("time", 0);
                ln.add(x);
            }
            Collections.sort(ln, new Comparator<Notice>() {
                public int compare(Notice a, Notice b) {
                    return a.time == b.time ? 0 : (a.time < b.time ? 1 : -1);
                }
            });
        }
        return ln;
    }
}
