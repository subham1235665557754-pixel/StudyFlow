package com.studyxpanda.admin;

import java.util.ArrayList;
import java.util.List;

// Describes the fields of every editable item. EditActivity builds its form from these lists.
final class Spec {

    static final int TEXT = 0, MULTI = 1, NUM = 2, BOOL = 3, COLOR = 4, LINK = 5, SELECT = 6,
            SERVERS = 7, LINES = 8, GSERVERS = 9, SECTION = 10;

    static final String[] ICONS = {"web", "info", "check", "clock", "key", "paste", "heart", "shield", "bell", "send", "search", "share", "telegram", "youtube", "whatsapp", "instagram"};

    static class F {
        String key, label, hint = "", def = "";
        int type;
        String[] opts = new String[0];
        boolean required = false;
        boolean defBool = false;

        F(int type, String key, String label) {
            this.type = type;
            this.key = key;
            this.label = label;
        }

        F hint(String h) {
            hint = h;
            return this;
        }

        F req() {
            required = true;
            return this;
        }

        F on() {
            defBool = true;
            return this;
        }

        F opts(String... o) {
            opts = o;
            return this;
        }
    }

    static F text(String k, String l) {
        return new F(TEXT, k, l);
    }

    static F multi(String k, String l) {
        return new F(MULTI, k, l);
    }

    static F num(String k, String l) {
        return new F(NUM, k, l);
    }

    static F bool(String k, String l) {
        return new F(BOOL, k, l);
    }

    static F color(String k, String l) {
        return new F(COLOR, k, l).hint("#RRGGBB (empty = default)");
    }

    // a link: stored scrambled in Firebase (same as the store app expects)
    static F link(String k, String l) {
        return new F(LINK, k, l);
    }

    static F select(String k, String l, String... o) {
        return new F(SELECT, k, l).opts(o);
    }

    static F sec(String title) {
        return new F(SECTION, "", title);
    }

    static F[] of(String name) {
        List<F> l = new ArrayList<F>();
        if (name.equals("app")) {
            l.add(text("name", "App name").req());
            l.add(link("url", "App link (website URL)").hint("https://..."));
            l.add(new F(SERVERS, "servers", "More servers (optional)").hint("One per line:  Name | URL\nIf you fill this, the first line is the main link and the link above is ignored."));
            l.add(text("icon", "Icon image link").hint("https://.../icon.png"));
            l.add(text("version", "Version").hint("1.1"));
            l.add(text("size", "Size").hint("0.1 MB"));
            l.add(multi("desc", "Description (shown only inside the app detail sheet)"));
            l.add(color("color", "Card colour"));
            l.add(text("shots", "Screenshot links").hint("link1, link2, link3"));
            l.add(bool("featured", "Featured (HOT badge + slider)"));
            l.add(bool("hideHeader", "Hide the website's own header").on());
            l.add(bool("showTitle", "Show app name in the top bar"));
            l.add(text("hideCss", "Extra CSS selectors to hide").hint(".navbar, #banner"));
            l.add(num("order", "Order (small number = first)"));
        } else if (name.equals("slide")) {
            l.add(text("title", "Title").req());
            l.add(text("image", "Image link").hint("https://.../banner.jpg"));
            l.add(link("link", "Opens (URL, or app:<appId>)").hint("https://... or app:app1"));
            l.add(num("order", "Order"));
        } else if (name.equals("notice")) {
            l.add(text("title", "Title").req());
            l.add(multi("message", "Message").req());
            l.add(select("priority", "Priority", "normal", "important", "urgent"));
            l.add(text("image", "Image link (optional)"));
            l.add(link("link", "Opens (optional)").hint("https://... or app:app1"));
            l.add(bool("_resend", "Send again as a new notification"));
        } else if (name.equals("config")) {
            l.add(sec("Store"));
            l.add(text("storeName", "Store name"));
            l.add(text("tagline", "Tagline"));
            l.add(text("logo", "Logo image link"));
            l.add(text("splashLogo", "Splash logo image link"));
            l.add(sec("Developer profile"));
            l.add(text("devName", "Developer name"));
            l.add(multi("devDesc", "Developer description"));
            l.add(text("devLogo", "Developer logo link"));
            l.add(sec("Developer's own social links (shown in Developer Profile)"));
            l.add(text("devTelegram", "Developer Telegram"));
            l.add(text("devInstagram", "Developer Instagram"));
            l.add(text("devYoutube", "Developer YouTube"));
            l.add(text("devWhatsapp", "Developer WhatsApp"));
            l.add(sec("Store social links"));
            l.add(text("telegram", "Telegram"));
            l.add(text("youtube", "YouTube"));
            l.add(text("whatsapp", "WhatsApp channel"));
            l.add(text("instagram", "Instagram"));
            l.add(sec("YouTube links inside websites"));
            l.add(select("ytMode", "redirect = open my channel | block = do nothing | allow = open normally | blockall = also block embedded players", "redirect", "block", "allow", "blockall"));
            l.add(multi("shareText", "Share text"));
            l.add(sec("Maintenance mode"));
            l.add(bool("maintenance", "Maintenance ON"));
            l.add(text("maintTitle", "Title"));
            l.add(multi("maintMsg", "Message"));
            l.add(sec("Force update"));
            l.add(bool("forceUpdate", "Force update ON"));
            l.add(num("minVersion", "Minimum versionCode (0 = everyone must update)"));
            l.add(text("updTitle", "Title"));
            l.add(multi("updMsg", "Message"));
            l.add(text("updUrl", "Update link"));
            l.add(text("updBtn", "Button text"));
        } else if (name.equals("menu")) {
            l.add(text("title", "Menu text").req());
            l.add(link("link", "Opens (URL, or app:<appId>)").hint("https://... or app:app1"));
            l.add(select("icon", "Icon", ICONS));
            l.add(num("order", "Order"));
            l.add(bool("show", "Show in the side menu").on());
        } else if (name.equals("hub")) {
            l.add(text("title", "Study Hub title").hint("Study Hub"));
            l.add(text("sub", "Subtitle on the home card"));
            l.add(multi("tip", "Tip / message at the top of the Study Hub (empty = none)"));
            l.add(link("tipLink", "Tip opens (optional)"));
            l.add(sec("Hide built-in tools"));
            l.add(bool("hideDoubt", "Hide AI Doubt"));
            l.add(bool("hideFocus", "Hide Focus Timer"));
            l.add(bool("hideTasks", "Hide Tasks & Exams"));
            l.add(bool("hideNotes", "Hide Notes"));
            l.add(bool("hideCards", "Hide Flashcards"));
            l.add(bool("hideResources", "Hide Resources"));
        } else if (name.equals("tile")) {
            l.add(text("title", "Tile title").req());
            l.add(text("sub", "Small text under the title"));
            l.add(link("link", "Opens (URL, or app:<appId>)").hint("https://..."));
            l.add(select("icon", "Icon", ICONS));
            l.add(color("color", "Colour"));
            l.add(num("order", "Order"));
            l.add(bool("show", "Show this tile").on());
        } else if (name.equals("resource")) {
            l.add(text("title", "Title").req());
            l.add(link("url", "Link (PDF, video, website)").hint("https://...").req());
            l.add(text("subject", "Subject").hint("Maths"));
            l.add(multi("desc", "Short description"));
            l.add(num("order", "Order"));
            l.add(bool("show", "Show this resource").on());
        } else if (name.equals("gate_general")) {
            l.add(bool("gate_enabled", "Key gate ON (users must enter a key)").on());
            l.add(text("app_title", "Title on the key page"));
            l.add(text("subtitle", "Subtitle"));
            l.add(num("validity_hours", "Key validity (hours)").hint("24"));
            l.add(num("min_wait_seconds", "Minimum wait before the key works (seconds, 0 = off)").hint("120"));
            l.add(text("key_prefix", "Key prefix").hint("TEAMxROHIT-"));
            l.add(text("destination", "Destination link (the short link opens this)"));
            l.add(text("timezone", "Timezone").hint("Asia/Kolkata"));
            l.add(bool("unique_link", "Unique link for every key").on());
            l.add(text("how_url", "\"How to get key\" video link"));
            l.add(text("admin_url", "\"Join\" button link"));
        } else if (name.equals("gate_texts")) {
            l.add(text("hero_text", "Big hero text (empty = hidden)"));
            l.add(text("pill_text", "\"Not verified\" pill text (empty = hidden)"));
            l.add(text("enter_key_title", "Enter key card title"));
            l.add(text("tag_enter", "STEP tag 1 (empty = hidden)"));
            l.add(text("key_hint", "Key box hint"));
            l.add(text("btn_paste", "Paste button"));
            l.add(text("btn_activate", "Activate button"));
            l.add(text("get_keys_title", "Get keys card title"));
            l.add(text("tag_get", "STEP tag 2 (empty = hidden)"));
            l.add(text("get_key_label", "Get key label"));
            l.add(text("task_hint", "Task hint"));
            l.add(text("btn_how", "How-to button"));
            l.add(text("how_title", "How-to title"));
            l.add(new F(LINES, "how_steps", "How-to steps").hint("One step per line"));
            l.add(text("btn_admin", "Join button text"));
            l.add(text("social_title", "Follow us title"));
            l.add(text("footer_text", "Footer text"));
            l.add(text("theme_toast", "Theme toast text"));
        } else if (name.equals("gate_msgs")) {
            l.add(text("msg_checking", "Checking"));
            l.add(text("msg_activated", "Activated").hint("{time} = granted time, {hours} = validity"));
            l.add(text("msg_bypass", "Bypass detected"));
            l.add(text("msg_no_key", "No key yet"));
            l.add(text("msg_used", "Key already used"));
            l.add(text("msg_expired", "Key expired"));
            l.add(text("msg_no_net", "No internet"));
            l.add(text("msg_wrong", "Wrong key"));
            l.add(text("msg_paste_first", "Paste key first"));
            l.add(text("msg_clipboard_empty", "Clipboard empty"));
            l.add(text("msg_link_error", "Link error"));
            l.add(text("msg_link_ok", "Link ready"));
            l.add(text("msg_no_app", "No app for link"));
        } else if (name.equals("gate_servers")) {
            l.add(new F(GSERVERS, "servers", "Servers (shortener or direct)").hint("One per line:\nName | API url | API token | json key\nShortener example:\n(Server 1) | https://arolinks.com/api | YOUR_TOKEN | shortenedUrl\nDirect (no shortener, e.g. a Telegram bot) - put DIRECT as the token:\n(Bot) | https://t.me/yourbot?start= | DIRECT\n(json key is optional, ignored for DIRECT rows)"));
        } else if (name.equals("gate_colors")) {
            l.add(color("theme.activate_btn", "Activate button"));
            l.add(color("theme.key_icon", "Key icon"));
            l.add(color("theme.how_btn", "How-to button"));
            l.add(color("theme.server_btn", "Server buttons"));
            l.add(color("theme.paste_btn", "Paste button"));
        } else if (name.equals("gate_social")) {
            l.add(text("telegram_url", "Telegram link"));
            l.add(text("youtube_url", "YouTube link"));
            l.add(text("whatsapp_url", "WhatsApp link"));
            l.add(text("instagram_url", "Instagram link"));
        } else if (name.equals("gate_update")) {
            l.add(text("update.force_update_date", "Force update date").hint("dd/MM/yyyy"));
            l.add(text("update.url", "Update link"));
            l.add(text("update.title", "Title"));
            l.add(multi("update.msg", "Message"));
            l.add(text("update.btn", "Button text"));
            l.add(text("update_footer_text", "Footer text"));
        }
        return l.toArray(new F[0]);
    }

    // starting values for a new item
    static String defaults(String name, long nextOrder) {
        if (name.equals("app")) return "{\"order\":" + nextOrder + ",\"hideHeader\":true,\"featured\":false}";
        if (name.equals("notice")) return "{\"priority\":\"normal\"}";
        if (name.equals("menu") || name.equals("tile") || name.equals("resource")) return "{\"order\":" + nextOrder + ",\"show\":true}";
        if (name.equals("slide")) return "{\"order\":" + nextOrder + "}";
        return "{}";
    }
}
