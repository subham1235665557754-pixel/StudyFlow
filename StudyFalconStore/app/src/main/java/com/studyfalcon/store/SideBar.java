package com.studyfalcon.store;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

// Slide-in side menu for the home screen. Built-in items + extra links the admin adds (Firebase /menu).
final class SideBar {

    // Three-line "hamburger" icon
    static class MenuIcon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        MenuIcon(android.content.Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            p.setColor(UI.WHITE);
            p.setStyle(Paint.Style.FILL);
            float lineH = Math.max(1f, h * 0.09f);
            float x1 = w * 0.12f, x2 = w * 0.88f;
            float gap = (h - lineH * 3f) / 2f;
            float y = h * 0.5f - lineH * 1.5f - gap;
            for (int i = 0; i < 3; i++) {
                c.drawRoundRect(new RectF(x1, y, x2, y + lineH), lineH / 2f, lineH / 2f, p);
                y += lineH + gap;
            }
        }
    }

    final MainActivity a;
    FrameLayout overlay;
    View scrim;
    ScrollView panel;
    LinearLayout box;
    boolean open = false;
    int widthPx;

    SideBar(MainActivity act) {
        a = act;
        overlay = new FrameLayout(a);
        overlay.setVisibility(View.GONE);

        scrim = new View(a);
        scrim.setBackgroundColor(0xAA000000);
        scrim.setAlpha(0f);
        scrim.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                close();
            }
        });
        overlay.addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        int sw = a.getResources().getDisplayMetrics().widthPixels;
        widthPx = Math.min((int) (sw * 0.82f), UI.dp(a, 320));
        panel = new ScrollView(a);
        panel.setVerticalScrollBarEnabled(false);
        panel.setClickable(true);
        float r = UI.dp(a, 26);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(UI.SHEET);
        bg.setStroke(UI.dp(a, 1), UI.STROKE);
        bg.setCornerRadii(new float[]{0, 0, r, r, r, r, 0, 0});
        panel.setBackground(bg);
        box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(UI.dp(a, 14), UI.dp(a, 22), UI.dp(a, 14), UI.dp(a, 22));
        panel.addView(box);
        overlay.addView(panel, new FrameLayout.LayoutParams(widthPx, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
    }

    View view() {
        return overlay;
    }

    boolean isOpen() {
        return open;
    }

    void toggle() {
        if (open) close();
        else open();
    }

    void open() {
        fill();
        open = true;
        overlay.setVisibility(View.VISIBLE);
        panel.scrollTo(0, 0);
        panel.setTranslationX(-widthPx);
        scrim.setAlpha(0f);
        panel.animate().translationX(0f).setDuration(220).start();
        scrim.animate().alpha(1f).setDuration(220).start();
    }

    void close() {
        if (!open) return;
        open = false;
        panel.animate().translationX(-widthPx).setDuration(190).start();
        scrim.animate().alpha(0f).setDuration(190).withEndAction(new Runnable() {
            public void run() {
                if (!open) overlay.setVisibility(View.GONE);
            }
        }).start();
    }

    // ---------- content ----------

    void fill() {
        box.removeAllViews();
        final Store.Cfg c = Store.cfg;

        // header: logo + store name
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView lg = new ImageView(a);
        lg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        lg.setImageResource(R.mipmap.ic_launcher);
        UI.clip(lg, UI.dp(a, 30));
        Img.loadOrFallback(c.logo, lg, R.mipmap.ic_launcher);
        head.addView(lg, new LinearLayout.LayoutParams(UI.dp(a, 54), UI.dp(a, 54)));
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView nm = UI.text(a, c.storeName, 19, UI.WHITE, true);
        nm.setSingleLine(true);
        nm.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(nm);
        TextView tg = UI.text(a, c.tagline, 12, UI.SUB, false);
        tg.setSingleLine(true);
        tg.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(tg);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = UI.dp(a, 12);
        head.addView(tx, tp);
        box.addView(head, UI.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0, 4, 14));

        item(Glyph.WEB, "Home", UI.ACCENT, new Runnable() {
            public void run() {
                a.filterApps(false);
                a.scrollTop();
            }
        });
        item(Glyph.INFO, Store.hub.title, 0xFF7C4DFF, new Runnable() {
            public void run() {
                a.startActivity(new Intent(a, StudyHubActivity.class));
            }
        });
        item(Glyph.HEART, "Favourites", 0xFFFF6FB5, new Runnable() {
            public void run() {
                a.filterApps(true);
                a.scrollToApps();
            }
        });
        item(Glyph.BELL, "Notices", 0xFFF59E0B, new Runnable() {
            public void run() {
                a.startActivity(new Intent(a, AnnouncementsActivity.class));
            }
        });
        item(Glyph.REFRESH, "Refresh", 0xFF22C55E, new Runnable() {
            public void run() {
                a.refresh(true);
            }
        });

        // links added by the admin
        if (!Store.menu.isEmpty()) {
            label("More");
            for (final Store.MenuItem m : Store.menu) {
                item(Glyph.byName(m.icon, Glyph.WEB), m.title, UI.ACCENT, new Runnable() {
                    public void run() {
                        Intent i = Router.intent(a, m.link, m.title);
                        if (i == null) {
                            Toaster.show(a, "This link is not available", Toaster.INFO);
                            return;
                        }
                        try {
                            a.startActivity(i);
                        } catch (Exception e) {
                            Toaster.show(a, "Unable to open this link", Toaster.ERR);
                        }
                    }
                });
            }
        }

        label("Community");
        item(Glyph.TELEGRAM, "Telegram", 0xFF29B6F6, new Runnable() {
            public void run() {
                a.openLink(c.telegram);
            }
        });
        item(Glyph.YOUTUBE, "YouTube", 0xFFEF4444, new Runnable() {
            public void run() {
                a.openLink(c.youtube);
            }
        });
        item(Glyph.WHATSAPP, "WhatsApp Channel", 0xFF22C55E, new Runnable() {
            public void run() {
                a.openLink(c.whatsapp);
            }
        });
        item(Glyph.INSTAGRAM, "Instagram", 0xFFFF6FB5, new Runnable() {
            public void run() {
                a.openLink(c.instagram);
            }
        });

        label("App");
        item(Glyph.SHARE, "Share app", 0xFF8C93FF, new Runnable() {
            public void run() {
                a.shareApp();
            }
        });
        item(Glyph.THEME, "Change theme", 0xFFFFC107, new Runnable() {
            public void run() {
                Toaster.show(a, "Theme: " + UI.cycleMode(a), Toaster.INFO);
                a.recreate();
            }
        });
        item(Glyph.SHIELD, "Developer", 0xFF1DB8A6, new Runnable() {
            public void run() {
                a.showDeveloper();
            }
        });

        TextView ft = UI.text(a, "Made with \u2665 by STUDY FALCON", 12, UI.SUB, false);
        ft.setGravity(Gravity.CENTER);
        box.addView(ft, UI.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 22, 0, 0));
    }

    void label(String s) {
        TextView t = UI.text(a, s.toUpperCase(java.util.Locale.US), 11, UI.SUB, true);
        t.setLetterSpacing(0.12f);
        box.addView(t, UI.lp(a, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 16, 0, 6));
    }

    void item(int glyph, String text, int col, final Runnable action) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(UI.dp(a, 8), UI.dp(a, 8), UI.dp(a, 10), UI.dp(a, 8));
        FrameLayout ic = new FrameLayout(a);
        ic.setBackground(UI.box(a, UI.mix(col, UI.CARD, 22), UI.mix(col, UI.STROKE, 45), 14));
        Glyph g = new Glyph(a, glyph);
        g.setTint(col);
        ic.addView(g, new FrameLayout.LayoutParams(UI.dp(a, 22), UI.dp(a, 22), Gravity.CENTER));
        r.addView(ic, new LinearLayout.LayoutParams(UI.dp(a, 40), UI.dp(a, 40)));
        TextView t = UI.text(a, text, 15, UI.WHITE, true);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = UI.dp(a, 12);
        r.addView(t, tp);
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                close();
                action.run();
            }
        });
        UI.press(r);
        box.addView(r, UI.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 2));
    }
}
