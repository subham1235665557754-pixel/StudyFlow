package com.studyxpanda.store;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.view.View;

// Icons: native Android VectorDrawables (res/drawable/ic_glyph_*.xml - real vector paths, crisp at any
// size) instead of hand-drawn Canvas shapes. Brand logos (Telegram/YouTube/WhatsApp/Instagram) still use
// the real PNG files when present (set by ic_telegram.png etc. in drawable-nodpi).
public class Glyph extends View {

    public static final int SHARE = 0, TELEGRAM = 1, YOUTUBE = 2, BELL = 3, REFRESH = 4, CLOSE = 5, BACK = 6, WEB = 7, WHATSAPP = 8, INSTAGRAM = 9, THEME = 10, SEARCH = 11, NOWIFI = 12, SEND = 13, KEY = 14, INFO = 15, PASTE = 16, CHECK = 17, SHIELD = 18, CLOCK = 19, HEART = 20, COPY = 21;

    // icon name (from the Admin app) -> glyph id
    public static int byName(String n, int def) {
        if (n == null) return def;
        n = n.trim().toLowerCase();
        String[] names = {"share", "telegram", "youtube", "bell", "refresh", "close", "back", "web", "whatsapp", "instagram", "theme", "search", "nowifi", "send", "key", "info", "paste", "check", "shield", "clock", "heart", "copy"};
        for (int i = 0; i < names.length; i++) if (names[i].equals(n)) return i;
        return def;
    }

    // type -> drawable resource name (vector). Types not listed here (brand logos, NOWIFI, THEME, HEART)
    // are handled specially in onDraw().
    private static String vectorName(int type) {
        switch (type) {
            case SHARE: return "ic_glyph_share";
            case BELL: return "ic_glyph_bell";
            case REFRESH: return "ic_glyph_refresh";
            case CLOSE: return "ic_glyph_close";
            case BACK: return "ic_glyph_back";
            case WEB: return "ic_glyph_web";
            case SEARCH: return "ic_glyph_search";
            case SEND: return "ic_glyph_send";
            case KEY: return "ic_glyph_key";
            case INFO: return "ic_glyph_info";
            case PASTE: return "ic_glyph_paste";
            case CHECK: return "ic_glyph_check";
            case SHIELD: return "ic_glyph_shield";
            case CLOCK: return "ic_glyph_clock";
            case COPY: return "ic_glyph_copy";
            default: return null;
        }
    }

    // these icons keep their own fixed colour baked into the vector (matches the old hand-drawn look)
    // instead of being recoloured by setTint(); everything else is tinted dynamically.
    private static boolean fixedColor(int type) {
        return type == SHARE || type == BELL || type == REFRESH || type == CLOSE || type == BACK || type == WEB || type == SEARCH;
    }

    private final int type;
    private boolean dot;
    private boolean filled;
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int tint = 0xFFFFFFFF;
    private boolean tintSet = false;
    // theme colours as they were when this icon was created (same moment the screen's text colour is
    // read) - so the icon can never end up white-on-white after a theme change
    private final int fgNow = UI.WHITE;
    private final boolean lightNow = UI.light;
    private Drawable logo;       // brand PNG (telegram/youtube/whatsapp/instagram), when present
    private Drawable vector;     // native vector icon for this type (null for brand/nowifi types)
    private Drawable sun, moon;  // THEME only
    private Drawable heartOn, heartOff; // HEART only

    public Glyph(Context c, int type) {
        super(c);
        this.type = type;
        Resources r = c.getResources();
        String pkg = c.getPackageName();

        String brand = null;
        if (type == TELEGRAM) brand = "ic_telegram";
        else if (type == YOUTUBE) brand = "ic_youtube";
        else if (type == WHATSAPP) brand = "ic_whatsapp";
        else if (type == INSTAGRAM) brand = "ic_instagram";
        if (brand != null) {
            int res = r.getIdentifier(brand, "drawable", pkg);
            if (res != 0) logo = r.getDrawable(res);
        }

        if (type == THEME) {
            sun = load(r, pkg, "ic_glyph_theme_sun");
            moon = load(r, pkg, "ic_glyph_theme_moon");
        } else if (type == HEART) {
            heartOn = load(r, pkg, "ic_glyph_heart_filled");
            heartOff = load(r, pkg, "ic_glyph_heart_outline");
        } else {
            String name = vectorName(type);
            if (name != null) vector = load(r, pkg, name);
        }
    }

    private static Drawable load(Resources r, String pkg, String name) {
        int res = r.getIdentifier(name, "drawable", pkg);
        if (res == 0) return null;
        Drawable d = r.getDrawable(res);
        return d == null ? null : d.mutate();
    }

    public void setTint(int t) {
        tint = t;
        tintSet = true;
        invalidate();
    }

    public void setFilled(boolean f) {
        filled = f;
        invalidate();
    }

    public void setDot(boolean d) {
        dot = d;
        invalidate();
    }

    private void draw(Canvas c, Drawable d, float x, float y, float size, boolean tinted, int color) {
        if (d == null) return;
        int half = Math.round(size / 2f);
        d.setBounds(Math.round(x) - half, Math.round(y) - half, Math.round(x) + half, Math.round(y) + half);
        d.setColorFilter(tinted ? new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN) : null);
        d.draw(c);
    }

    // icons drawn in white inside the vector file: follow the theme text colour (dark on light theme)
    private static boolean themeColored(int type) {
        return type == BELL || type == REFRESH || type == CLOSE || type == BACK || type == WEB;
    }

    private void draw(Canvas c, Drawable d, float x, float y, float size, boolean tinted) {
        if (d == null) return;
        int half = Math.round(size / 2f);
        d.setBounds(Math.round(x) - half, Math.round(y) - half, Math.round(x) + half, Math.round(y) + half);
        d.setColorFilter(tinted ? new PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN) : null);
        d.draw(c);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float s = Math.min(w, h), x = w / 2f, y = h / 2f;
        float size = s * 0.86f; // icon fills most of the view, like a normal vector/SVG icon

        if (logo != null) {
            // Original brand logo (PNG)
            draw(c, logo, x, y, s * 0.6f, false);
            return;
        }
        if (type == THEME) {
            draw(c, lightNow ? sun : moon, x, y, size, true, lightNow ? 0xFFF59E0B : fgNow);
            return;
        }
        if (type == HEART) {
            draw(c, filled ? heartOn : heartOff, x, y, size, !filled);
            return;
        }
        if (type == NOWIFI) {
            drawNoWifi(c, x, y, s);
            return;
        }
        if (vector != null) {
            if (themeColored(type)) draw(c, vector, x, y, size, true, tintSet ? tint : fgNow);
            else draw(c, vector, x, y, size, !fixedColor(type));
            if (type == BELL && dot) {
                dotPaint.setColor(0xFFFF3B30);
                dotPaint.setStyle(Paint.Style.FILL);
                c.drawCircle(x + s * .22f, y - s * .22f, s * .08f, dotPaint);
            }
        }
    }

    // Kept hand-drawn: a clean single-colour vector for "wifi + slash" needs two tones (muted arcs,
    // red slash) which is simplest as two quick canvas strokes rather than a second vector asset.
    private void drawNoWifi(Canvas c, float x, float y, float s) {
        Paint p = dotPaint;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(UI.SUB);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s * .06f);
        float oy = y + s * .2f;
        for (int k = 1; k <= 3; k++) {
            float rr = s * .13f * k;
            c.drawArc(new android.graphics.RectF(x - rr, oy - rr, x + rr, oy + rr), 225, 90, false, p);
        }
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x, oy, s * .04f, p);
        p.setColor(0xFFEF4444);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s * .07f);
        c.drawLine(x - s * .3f, y - s * .28f, x + s * .3f, y + s * .32f, p);
    }
}
