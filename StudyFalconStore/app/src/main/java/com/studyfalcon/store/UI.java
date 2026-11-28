package com.studyfalcon.store;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

public class UI {

    public static boolean light = false;

    // WHITE = main text color (dark theme mein white, light theme mein dark)
    public static int BG, CARD, STROKE, SUB, ACCENT, WHITE, SHEET, CARD2, HANDLE, TILE, DOT;

    static {
        apply();
    }

    static void apply() {
        if (light) {
            BG = 0xFFF4F6FC;
            CARD = 0xFFFFFFFF;
            STROKE = 0xFFDDE2F0;
            SUB = 0xFF5F6885;
            ACCENT = 0xFF5B63F0;
            WHITE = 0xFF12162B;
            SHEET = 0xFFFFFFFF;
            CARD2 = 0xFFF0F2FA;
            HANDLE = 0xFFC5CAD9;
            TILE = 0xFFE8EBF6;
            DOT = 0xFFCDD2E4;
        } else {
            BG = 0xFF0B0D17;
            CARD = 0xFF141A2B;
            STROKE = 0xFF252C48;
            SUB = 0xFF8E97B4;
            ACCENT = 0xFF8C93FF;
            WHITE = 0xFFFFFFFF;
            SHEET = 0xFF11162A;
            CARD2 = 0xFF161C33;
            HANDLE = 0xFF3A4060;
            TILE = 0xFF1E2540;
            DOT = 0xFF2C3354;
        }
    }

    public static int mode = 0; // 0 = system default, 1 = light, 2 = dark

    public static String modeName() {
        return mode == 1 ? "Light" : (mode == 2 ? "Dark" : "System default");
    }

    // System default -> Light -> Dark -> System default
    public static String cycleMode(Context c) {
        mode = (Store.sp(c).getInt("themeMode", 0) + 1) % 3;
        Store.sp(c).edit().putInt("themeMode", mode).apply();
        return modeName();
    }

    static boolean resolveLight(Context c) {
        if (mode == 1) return true;
        if (mode == 2) return false;
        int n = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return n != Configuration.UI_MODE_NIGHT_YES;
    }

    // Har Activity ke onCreate mein sabse pehle call karo
    public static void theme(Activity a) {
        mode = Store.sp(a).getInt("themeMode", 0);
        light = resolveLight(a);
        apply();
        Window w = a.getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        w.setBackgroundDrawable(new ColorDrawable(BG));
        View d = w.getDecorView();
        int f = d.getSystemUiVisibility();
        int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        if (light) f |= flags;
        else f &= ~flags;
        d.setSystemUiVisibility(f);
    }

    public static int dialogTheme() {
        return light ? AlertDialog.THEME_DEVICE_DEFAULT_LIGHT : AlertDialog.THEME_DEVICE_DEFAULT_DARK;
    }

    // Whole-app size: every dp and sp goes through these two multipliers
    public static final float SCALE_DP = 0.95f;
    public static final float SCALE_SP = 0.97f;

    public static float sp(float v) {
        return v * SCALE_SP;
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density * SCALE_DP + 0.5f);
    }

    // Soft "press" feedback: card shrinks slightly while touched (clicks still work)
    public static void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                }
                return false;
            }
        });
    }

    // true = glass / liquid look, false = the normal solid look (default)
    public static final boolean GLASS = false;

    // Featured card background
    public static GradientDrawable featuredBg(Context c, int col) {
        if (GLASS) return glassTint(c, col, 28);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{mix(col, CARD, 24), mix(col, CARD, 6)});
        bg.setCornerRadius(dp(c, 30));
        bg.setStroke(dp(c, 1), mix(col, CARD, 45));
        return bg;
    }

    // Glass: translucent gradient surface + soft light edge (over the GlassBg colours)
    public static GradientDrawable glass(Context c, float radiusDp, boolean strong, int stroke) {
        int a1, a2;
        int rgb1 = 0xFFFFFF, rgb2 = 0xFFFFFF;
        if (strong) {
            a1 = 0xF2;
            a2 = 0xEC;
            rgb1 = light ? 0xFFFFFF : 0x222B4C;
            rgb2 = light ? 0xF4F6FF : 0x141A33;
        } else if (light) {
            a1 = 0xB8;
            a2 = 0x7A;
        } else {
            a1 = 0x2E;
            a2 = 0x12;
        }
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{(a1 << 24) | rgb1, (a2 << 24) | rgb2});
        g.setCornerRadius(dp(c, radiusDp));
        int edge = (stroke != 0 && stroke != STROKE) ? stroke : (light ? 0x66FFFFFF : 0x3DFFFFFF);
        g.setStroke(dp(c, 1), edge);
        return g;
    }

    // Glass tinted with a colour (featured cards)
    public static GradientDrawable glassTint(Context c, int color, float radiusDp) {
        int rgb = color & 0xFFFFFF;
        int hi = light ? 0x66 : 0x58, lo = light ? 0x30 : 0x1A;
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{(hi << 24) | rgb, (lo << 24) | rgb});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(dp(c, 1), ((light ? 0x66 : 0x70) << 24) | rgb);
        return g;
    }

    public static GradientDrawable box(Context c, int fill, int stroke, float radiusDp) {
        if (GLASS && (fill == CARD || fill == CARD2)) return glass(c, radiusDp, false, stroke);
        if (GLASS && fill == SHEET) return glass(c, radiusDp, true, stroke);
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    // Card tinted with a colour: soft colour fading into the card colour (same look on every screen)
    public static GradientDrawable tinted(Context c, int col, float radiusDp) {
        if (GLASS) return box(c, CARD, STROKE, radiusDp);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{mix(col, CARD, 16), CARD});
        bg.setCornerRadius(dp(c, radiusDp));
        bg.setStroke(dp(c, 1), mix(col, STROKE, 32));
        return bg;
    }

    public static GradientDrawable topSheet(Context c, int fill, float radiusDp) {
        if (GLASS && fill == SHEET) {
            GradientDrawable s = glass(c, radiusDp, true, 0);
            float rr = dp(c, radiusDp);
            s.setCornerRadii(new float[]{rr, rr, rr, rr, 0, 0, 0, 0});
            return s;
        }
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        float r = dp(c, radiusDp);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return g;
    }

    public static GradientDrawable gradient(Context c, int c1, int c2, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp * SCALE_SP);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    public static void clip(View v, final float radiusPx) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View view, Outline o) {
                o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radiusPx);
            }
        });
    }

    public static int color(String s, int def) {
        try {
            return Color.parseColor(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    public static int onColor(int bg) {
        double l = 0.299 * Color.red(bg) + 0.587 * Color.green(bg) + 0.114 * Color.blue(bg);
        return l > 140 ? 0xFF000000 : 0xFFFFFFFF;
    }

    // c1 ka pct% + c2 ka (100-pct)%
    public static int mix(int c1, int c2, int pct) {
        int r = (Color.red(c1) * pct + Color.red(c2) * (100 - pct)) / 100;
        int g = (Color.green(c1) * pct + Color.green(c2) * (100 - pct)) / 100;
        int b = (Color.blue(c1) * pct + Color.blue(c2) * (100 - pct)) / 100;
        return Color.rgb(r, g, b);
    }

    public static TextView pill(Context c, String label, int color, float sp) {
        TextView t = text(c, label, sp, onColor(color), true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(gradient(c, color, mix(color, 0xFF000000, 72), 28));
        t.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        return t;
    }

    // "v3.1  •  0.1 MB"; agar version number nahi (jaise FREE) to "v" nahi lagta
    public static String subLine(String ver, String size) {
        String v = ver == null ? "" : ver.trim();
        String s = size == null ? "" : size.trim();
        if (v.length() > 0 && Character.isDigit(v.charAt(0))) v = "v" + v;
        return v + (v.length() > 0 && s.length() > 0 ? "  \u2022  " : "") + s;
    }

    // Compact "> OPEN NOW" button (arrow + text), naam ko jagah milti hai
    public static LinearLayout openBtn(Context c, String label, int color, float sp, int padH, int padV) {
        LinearLayout b = new LinearLayout(c);
        b.setGravity(Gravity.CENTER);
        b.setBackground(gradient(c, color, mix(color, 0xFF000000, 72), 28));
        b.setPadding(dp(c, padH), dp(c, padV), dp(c, padH), dp(c, padV));
        Glyph g = new Glyph(c, Glyph.SEND);
        g.setTint(onColor(color));
        b.addView(g, new LinearLayout.LayoutParams(dp(c, sp + 2), dp(c, sp + 2)));
        TextView t = text(c, label, sp, onColor(color), true);
        t.setSingleLine(true);
        b.addView(t, lp(c, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        return b;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    // margins dp mein
    public static LinearLayout.LayoutParams lp(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }
}
