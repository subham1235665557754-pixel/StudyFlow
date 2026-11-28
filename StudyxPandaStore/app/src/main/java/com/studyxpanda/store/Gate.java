package com.studyxpanda.store;

import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

// Key gate: config Firebase ke /gate node se aata hai (Admin app se edit hota hai), cache hota hai, offline me cache chalta hai
public class Gate {

    // ===== Sirf ye do cheezein code me (config ab Firebase /gate se aata hai, Pastebin nahi) =====
    static final String SECRET = "RAJNISHPRIME-gate-secret"; // badal lo
    static final String PREFIX = "SP-";
    // ==============================================================================

    static final String FONT_FILE = "poppins.ttf"; // assets/poppins.ttf (optional)
    static final String P_EXPIRY = "gate_expiry", P_OFFSET = "gate_offset", P_USED = "gate_used", P_CFG = "gate_cfg", P_GEN = "generated_key", P_GEN_EL = "gen_elapsed", P_GEN_WALL = "gen_wall", P_BURNED = "burned_keys";
    public static final int OK = 0, INVALID = 1, USED = 2, EXPIRED = 3, NO_NET = 4, NO_KEY = 5, BYPASS = 6;

    public static class Server {
        public String name = "", api = "", token = "", jsonKey = "shortenedUrl";
        public boolean direct = false; // true = api is used straight as the destination, no link-shortener call
    }

    public static class Cfg {
        public boolean enabled = true;
        public String title = "STUDYxPANDA";
        public String enterTitle = "Enter Key";
        public String hint = "Paste activation key here";
        public String btnPaste = "Paste";
        public String btnActivate = "Activate Key";
        public String getTitle = "Get Free Keys";
        public String getLabel = "Get free key";
        public String btnHow = "How to get key";
        public String subtitle = "Device Verification";
        public String btnAdmin = "Join";
        public String howUrl = "https://youtu.be/Hfdmd-yPvyA";
        public String adminUrl = "";
        public String howTitle = "How to Get Your Key";
        public String[] steps = {"Click \"Get free key\" above", "Complete the simple task", "Copy your activation key", "Paste it above and activate"};
        public double validityHours = 24;
        public int minWaitSec = 120; // key entered sooner than this after "Get key" = bypass (0 = off)
        public String destination = "https://translate.google.com/?sl=auto&tl=en&op=translate&text=";
        public boolean uniqueLink = true;
        public String keyPrefix = "TEAMxROHIT-";
        public String socialTitle = "Follow us";
        public String telegramUrl = "", youtubeUrl = "", whatsappUrl = "", instagramUrl = "";
        public String timeApi = "http://worldtimeapi.org/api/timezone/";
        public String timezone = "Asia/Kolkata";
        public int cActivate = 0xFF00C853, cServer = 0, cPaste = 0, cHow = 0xFFE53935, cKeyIcon = 0xFFFFC107;
        public String updDate = "01/01/2029"; // dd/MM/yyyy
        public String updUrl = "";
        public String updTitle = "Update Required";
        public String updMsg = "A new version is available. Please update.";
        public String updBtn = "Update Now";
        // ---- every other text on the verification page (all set from the JSON) ----
        public String heroText = "";
        public String pillText = "";
        public String tagEnter = "", tagGet = "";
        public String taskHint = "Quick task \u2022 about 1 minute";
        public String footer = "Made with \u2665 by STUDYxPANDA";
        public String updFooter = "by STUDYxPANDA";
        public String themeToast = "Theme: ";
        public String msgChecking = "Checking...";
        public String msgActivated = "Activated! Enjoy {time} of access";
        public String msgBypass = "Bypass detected! This key is now invalid. Tap a server to get a new key";
        public String msgNoKey = "Tap a server and get a key first";
        public String msgUsed = "This key is already used. Get a fresh one";
        public String msgExpired = "Key expired. Get a new one from a server";
        public String msgNoNet = "No internet. Check your connection and retry";
        public String msgWrong = "Wrong key. Copy it again and retry";
        public String msgPasteFirst = "Paste your key first";
        public String msgClipEmpty = "Clipboard is empty. Copy your key first";
        public String msgLinkError = "Couldn't create the link. Check internet or try the other server";
        public String msgLinkOk = "Finish the task, then copy your key";
        public String msgNoApp = "No app found to open this link";
        public ArrayList<Server> servers = new ArrayList<Server>();

        public Cfg() {
            for (int i = 1; i <= 2; i++) {
                Server s = new Server();
                s.name = "(Server " + i + ")";
                s.api = "https://arolinks.com/api";
                s.token = "90f2dbd00070729964ec45a3a9186917388568f7";
                servers.add(s);
            }
        }
    }

    public static Cfg cfg = new Cfg();
    static boolean loaded = false;

    // ---------- config ----------
    static Cfg parse(String text) throws Exception {
        JSONObject o = new JSONObject(text);
        Cfg c = new Cfg();
        c.enabled = o.optBoolean("gate_enabled", c.enabled);
        c.title = o.optString("app_title", c.title);
        c.enterTitle = o.optString("enter_key_title", c.enterTitle);
        c.hint = o.optString("key_hint", c.hint);
        c.btnPaste = o.optString("btn_paste", c.btnPaste);
        c.btnActivate = o.optString("btn_activate", c.btnActivate);
        c.getTitle = o.optString("get_keys_title", c.getTitle);
        c.getLabel = o.optString("get_key_label", c.getLabel);
        c.btnHow = o.optString("btn_how", c.btnHow);
        c.subtitle = o.optString("subtitle", c.subtitle);
        c.btnAdmin = o.optString("btn_admin", c.btnAdmin);
        c.howUrl = o.optString("how_url", c.howUrl);
        c.adminUrl = o.optString("admin_url", c.adminUrl);
        c.howTitle = o.optString("how_title", c.howTitle);
        c.validityHours = o.optDouble("validity_hours", c.validityHours);
        c.minWaitSec = o.optInt("min_wait_seconds", c.minWaitSec);
        c.destination = o.optString("destination", c.destination);
        c.uniqueLink = o.optBoolean("unique_link", c.uniqueLink);
        c.keyPrefix = o.optString("key_prefix", c.keyPrefix);
        c.socialTitle = o.optString("social_title", c.socialTitle);
        c.telegramUrl = o.optString("telegram_url", c.telegramUrl);
        c.youtubeUrl = o.optString("youtube_url", c.youtubeUrl);
        c.whatsappUrl = o.optString("whatsapp_url", c.whatsappUrl);
        c.instagramUrl = o.optString("instagram_url", c.instagramUrl);
        c.timeApi = o.optString("time_api", c.timeApi);
        c.timezone = o.optString("timezone", c.timezone);
        c.heroText = o.optString("hero_text", c.heroText);
        c.pillText = o.optString("pill_text", c.pillText);
        c.tagEnter = o.optString("tag_enter", c.tagEnter);
        c.tagGet = o.optString("tag_get", c.tagGet);
        c.taskHint = o.optString("task_hint", c.taskHint);
        c.footer = o.optString("footer_text", c.footer);
        c.updFooter = o.optString("update_footer_text", c.updFooter);
        c.themeToast = o.optString("theme_toast", c.themeToast);
        c.msgChecking = o.optString("msg_checking", c.msgChecking);
        c.msgActivated = o.optString("msg_activated", c.msgActivated);
        c.msgBypass = o.optString("msg_bypass", c.msgBypass);
        c.msgNoKey = o.optString("msg_no_key", c.msgNoKey);
        c.msgUsed = o.optString("msg_used", c.msgUsed);
        c.msgExpired = o.optString("msg_expired", c.msgExpired);
        c.msgNoNet = o.optString("msg_no_net", c.msgNoNet);
        c.msgWrong = o.optString("msg_wrong", c.msgWrong);
        c.msgPasteFirst = o.optString("msg_paste_first", c.msgPasteFirst);
        c.msgClipEmpty = o.optString("msg_clipboard_empty", c.msgClipEmpty);
        c.msgLinkError = o.optString("msg_link_error", c.msgLinkError);
        c.msgLinkOk = o.optString("msg_link_ok", c.msgLinkOk);
        c.msgNoApp = o.optString("msg_no_app", c.msgNoApp);
        JSONArray st = o.optJSONArray("how_steps");
        if (st != null && st.length() > 0) {
            c.steps = new String[st.length()];
            for (int i = 0; i < st.length(); i++) c.steps[i] = st.optString(i);
        }
        JSONArray sv = o.optJSONArray("servers");
        if (sv != null && sv.length() > 0) {
            c.servers.clear();
            for (int i = 0; i < sv.length(); i++) {
                JSONObject j = sv.getJSONObject(i);
                Server s = new Server();
                s.name = j.optString("name", "(Server " + (i + 1) + ")");
                s.api = j.optString("api", "");
                s.token = j.optString("token", "");
                s.jsonKey = j.optString("json_key", "shortenedUrl");
                s.direct = j.optBoolean("direct", false);
                c.servers.add(s);
            }
        }
        JSONObject t = o.optJSONObject("theme");
        if (t != null) {
            c.cActivate = UI.color(t.optString("activate_btn", ""), c.cActivate);
            c.cServer = UI.color(t.optString("server_btn", ""), c.cServer);
            c.cPaste = UI.color(t.optString("paste_btn", ""), c.cPaste);
            c.cHow = UI.color(t.optString("how_btn", ""), c.cHow);
            c.cKeyIcon = UI.color(t.optString("key_icon", ""), c.cKeyIcon);
        }
        JSONObject u = o.optJSONObject("update");
        if (u != null) {
            c.updDate = u.optString("force_update_date", c.updDate);
            c.updUrl = u.optString("url", c.updUrl);
            c.updTitle = u.optString("title", c.updTitle);
            c.updMsg = u.optString("msg", c.updMsg);
            c.updBtn = u.optString("btn", c.updBtn);
        }
        return c;
    }

    public static synchronized void load(Context c) {
        if (loaded) return;
        loaded = true;
        String s = Store.sp(c).getString(P_CFG, null);
        if (s != null) {
            try {
                cfg = parse(s);
            } catch (Exception e) {
                // default config
            }
        }
    }

    static String get(String url) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10000);
        h.setReadTimeout(10000);
        h.setRequestProperty("User-Agent", "Mozilla/5.0");
        return Net.readAll(h.getInputStream());
    }

    // Gate JSON Firebase se: /gate (public read). Missing node = error, purana config chalta rahega.
    static String fromFirebase() throws Exception {
        String s = Net.request("GET", "/gate", null);
        if (s == null) throw new Exception("empty");
        s = s.trim();
        if (s.startsWith("\uFEFF")) s = s.substring(1);
        if (s.length() < 3 || s.equals("null")) throw new Exception("no gate config");
        return s;
    }

    // Background me Firebase se naya config laata hai; kuch badla ho to `changed` UI thread pe chalta hai
    public static void refresh(Context c, final Runnable changed) {
        final Context app = c.getApplicationContext();
        Net.EX.execute(new Runnable() {
            public void run() {
                try {
                    String s = fromFirebase();
                    Cfg n = parse(s);
                    String old = Store.sp(app).getString(P_CFG, "");
                    Store.sp(app).edit().putString(P_CFG, s).apply();
                    cfg = n;
                    loaded = true;
                    if (changed != null && !s.equals(old)) Net.MAIN.post(changed);
                } catch (Exception e) {
                    // offline / bad json: purana config chalta rahega
                }
            }
        });
    }

    // Blocking: fetches the newest config right now (used before checking a key, so a change you just
    // changed in the Admin app works immediately). Returns false if offline / bad JSON (old config stays).
    public static boolean fetchNow(Context c) {
        try {
            Context app = c.getApplicationContext();
            String s = fromFirebase();
            Cfg n = parse(s);
            Store.sp(app).edit().putString(P_CFG, s).apply();
            cfg = n;
            loaded = true;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- time + key ----------

    static String sha(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02X", b));
            return sb.toString();
        } catch (Exception e) {
            return "0000000000";
        }
    }

    static long now(Context c) {
        return System.currentTimeMillis() + Store.sp(c).getLong(P_OFFSET, 0);
    }

    // Server ke "Date" header se asli time (HTTPS, tez aur bharosemand)
    static long dateHeader(String url) {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
            h.setRequestMethod("HEAD");
            h.setConnectTimeout(5000);
            h.setReadTimeout(5000);
            h.setRequestProperty("User-Agent", "Mozilla/5.0");
            h.connect();
            long d = h.getDate();
            h.disconnect();
            return d;
        } catch (Exception e) {
            return 0;
        }
    }

    // Asli time (ms) kai jagah se try karta hai; kuch na mila to -1
    static long fetchTime() {
        String[] hosts = {"https://www.google.com", "https://www.cloudflare.com", "https://www.microsoft.com"};
        for (int i = 0; i < hosts.length; i++) {
            long d = dateHeader(hosts[i]);
            if (d > 0) return d;
        }
        try { // worldtimeapi (HTTPS) last backup
            String r = get(cfg.timeApi.replace("http://", "https://") + cfg.timezone);
            return new JSONObject(r).getLong("unixtime") * 1000L;
        } catch (Exception e) {
            return -1;
        }
    }

    // Blocking: asli (online) time ka offset save karta hai. Time na mila to false
    static boolean syncTime(Context c) {
        long t = fetchTime();
        if (t <= 0) return false;
        Store.sp(c).edit().putLong(P_OFFSET, t - System.currentTimeMillis()).apply();
        return true;
    }

    // Random key banata hai aur sirf is phone ke prefs me rakhta hai (DP style).
    // Clear Data par ye saved key mit jati hai, isliye purani key phir nahi chalti.
    static String mint(Context c) {
        String key = cfg.keyPrefix + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.US);
        Store.sp(c).edit().putString(P_GEN, key).commit();
        return key;
    }

    public static boolean updateRequired(Context c) {
        load(c);
        try {
            SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone(cfg.timezone));
            return now(c) >= f.parse(cfg.updDate).getTime();
        } catch (Exception e) {
            return false;
        }
    }

    public static long remainingMs(Context c) {
        return Store.sp(c).getLong(P_EXPIRY, 0) - now(c);
    }

    public static boolean valid(Context c) {
        load(c);
        if (updateRequired(c)) return false;
        if (!cfg.enabled) return true;
        return Store.sp(c).getLong(P_EXPIRY, 0) > now(c);
    }

    static String shorten(String url, String jsonKey) {
        try {
            return new JSONObject(get(url)).optString(jsonKey, "");
        } catch (Exception e) {
            return "";
        }
    }

    // Blocking: server `idx` ka shortened key-link. Har click par nayi random key + unique alias
    public static String buildLink(Context c, int idx) throws Exception {
        Server s = cfg.servers.get(idx);
        String key = mint(c);
        String enc = URLEncoder.encode(key, "UTF-8");

        // Direct server: no link-shortener round trip. s.api IS the destination (e.g. a Telegram bot
        // link) - the key is appended to it ({key} placeholder supported, same as the Destination field).
        if (s.direct) {
            String out = s.api.contains("{key}") ? s.api.replace("{key}", enc) : s.api + enc;
            stamp(c);
            return out;
        }

        String dest = cfg.destination.contains("{key}") ? cfg.destination.replace("{key}", enc) : cfg.destination + enc;
        String base = s.api + (s.api.contains("?") ? "&" : "?") + "api=" + s.token + "&url=" + URLEncoder.encode(dest, "UTF-8");
        String out = shorten(base + "&alias=Key_" + System.currentTimeMillis(), s.jsonKey);
        if (out.length() == 0) out = shorten(base, s.jsonKey); // alias na chale to bina alias
        if (out.length() == 0) {
            Store.sp(c).edit().remove(P_GEN).commit();
            throw new Exception("shortener error");
        }
        stamp(c); // start the anti-bypass timer now that the link is ready
        return out;
    }

    static String norm(String s) {
        return s.toUpperCase(Locale.US).replaceAll("[^A-Z0-9]", "");
    }

    // ---------- anti-bypass ----------

    // Marks the moment the key link was created
    static void stamp(Context c) {
        Store.sp(c).edit().putLong(P_GEN_EL, SystemClock.elapsedRealtime()).putLong(P_GEN_WALL, now(c)).commit();
    }

    // Time since the key link was created. Uses the phone's monotonic clock too,
    // so changing the date / time on the phone does not help.
    static long sinceMintMs(Context c) {
        android.content.SharedPreferences sp = Store.sp(c);
        long stampEl = sp.getLong(P_GEN_EL, 0);
        long wall = now(c) - sp.getLong(P_GEN_WALL, 0);
        if (stampEl == 0) return wall;
        long el = SystemClock.elapsedRealtime() - stampEl;
        return el >= 0 ? Math.min(el, wall) : wall; // el < 0 = phone was restarted
    }

    static boolean isBurned(Context c, String input) {
        String list = Store.sp(c).getString(P_BURNED, "");
        if (list.length() == 0) return false;
        String n = norm(input);
        for (String k : list.split(",")) {
            if (k.length() > 0 && n.contains(k)) return true;
        }
        return false;
    }

    // A bypassed key is destroyed for good; the user must generate a new one
    static void burn(Context c, String gen) {
        String list = Store.sp(c).getString(P_BURNED, "");
        list = list.length() == 0 ? norm(gen) : list + "," + norm(gen);
        String[] parts = list.split(",");
        if (parts.length > 30) {
            StringBuilder sb = new StringBuilder();
            for (int i = parts.length - 30; i < parts.length; i++) {
                if (sb.length() > 0) sb.append(",");
                sb.append(parts[i]);
            }
            list = sb.toString();
        }
        Store.sp(c).edit().putString(P_BURNED, list).remove(P_GEN).remove(P_GEN_EL).remove(P_GEN_WALL).commit();
    }

    // 1 day / 30 days / 36h / 90 min
    public static String durationText(long ms) {
        long min = Math.round(ms / 60000.0);
        if (min >= 1440 && min % 1440 == 0) {
            long d = min / 1440;
            return d + (d == 1 ? " day" : " days");
        }
        if (min >= 60) {
            long m = min % 60;
            return (min / 60) + "h" + (m > 0 ? " " + m + "m" : "");
        }
        return min + " min";
    }

    public static String grantText(Context c) {
        return durationText((long) (cfg.validityHours * 3600000.0));
    }

    // Blocking: OK / INVALID / NO_KEY / NO_NET / BYPASS. Key isi phone me save hoti hai, ek baar chalti hai.
    public static int verify(Context c, String input) {
        if (input == null) return INVALID;
        if (isBurned(c, input)) return BYPASS; // an already-bypassed key never works again
        String gen = Store.sp(c).getString(P_GEN, "");
        if (gen.length() == 0) return NO_KEY; // "Get a key first!"
        if (!norm(input).contains(norm(gen))) return INVALID;
        if (cfg.minWaitSec > 0 && sinceMintMs(c) < cfg.minWaitSec * 1000L) {
            burn(c, gen); // entered too fast: the shortener task was skipped
            return BYPASS;
        }
        if (!syncTime(c)) return NO_NET; // asli time zaroori (key abhi bachi rehti hai)
        long exp = now(c) + (long) (cfg.validityHours * 3600000.0);
        Store.sp(c).edit().remove(P_GEN).remove(P_GEN_EL).remove(P_GEN_WALL).putLong(P_EXPIRY, exp).commit();
        return OK;
    }

    public static String hoursText() {
        double h = cfg.validityHours;
        return h == Math.floor(h) ? String.valueOf((long) h) : String.valueOf(h);
    }
}
