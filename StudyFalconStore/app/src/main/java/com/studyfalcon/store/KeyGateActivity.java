package com.studyfalcon.store;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

// Key screen: app ke UI jaisa (cards, pills, Glyph icons), dark/light, config raw link se
public class KeyGateActivity extends Activity {

    private EditText input;
    private TextView status;
    private boolean firstRender = true;
    private int animIdx = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        UI.theme(this);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        Img.init(this);
        Gate.load(this);
        render();
        Gate.refresh(this, new Runnable() {
            public void run() {
                if (isFinishing()) return;
                if (Gate.valid(KeyGateActivity.this)) {
                    startActivity(new Intent(KeyGateActivity.this, SplashActivity.class));
                    finish();
                } else {
                    render();
                }
            }
        });
    }

    // ---------- helpers ----------
    private int col(int c, int def) {
        return c == 0 ? def : c;
    }

    // Press feedback (halka dabna)
    private void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                }
                return false;
            }
        });
    }

    // Splash jaisi entrance: fade + upar aana (overshoot), ek ek karke
    private void add(LinearLayout parent, View v, LinearLayout.LayoutParams lp) {
        parent.addView(v, lp);
        if (firstRender) {
            v.setAlpha(0f);
            v.setTranslationY(UI.dp(this, 14));
            v.animate().alpha(1f).translationY(0f).setStartDelay(70L * animIdx).setDuration(520)
                    .setInterpolator(new OvershootInterpolator(1.1f)).start();
            animIdx++;
        }
    }

    private void shake(View v) {
        ObjectAnimator.ofFloat(v, "translationX", 0f, -14f, 14f, -9f, 9f, 0f).setDuration(380).start();
    }

    private void say(int type, String m) {
        if (status != null) status.setText("");
        Toaster.show(this, m, type);
        if (type == Toaster.ERR && input != null) shake(input);
    }

    private FrameLayout circle(Glyph g, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(UI.box(this, UI.CARD, UI.STROKE, 18));
        f.addView(g, new FrameLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22), Gravity.CENTER));
        f.setOnClickListener(l);
        press(f);
        return f;
    }

    // Glyph + text pill (UI.openBtn jaisa, par apna icon)
    private LinearLayout iconBtn(String label, int color, int glyph, float sp, int padH, int padV) {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(UI.box(this, color, 0, 28));
        b.setPadding(UI.dp(this, padH), UI.dp(this, padV), UI.dp(this, padH), UI.dp(this, padV));
        Glyph g = new Glyph(this, glyph);
        g.setTint(UI.onColor(color));
        b.addView(g, new LinearLayout.LayoutParams(UI.dp(this, sp + 3), UI.dp(this, sp + 3)));
        TextView t = UI.text(this, label, sp, UI.onColor(color), true);
        t.setSingleLine(true);
        b.addView(t, UI.lp(this, -2, -2, 6, 0, 0, 0));
        return b;
    }

    private String pick(String a, String b) {
        return a != null && a.length() > 0 ? a : b;
    }

    private void socialTile(LinearLayout row, int glyph, int stroke, String url) {
        if (url == null || url.length() == 0) return;
        FrameLayout f = new FrameLayout(this);
        f.setBackground(UI.box(this, UI.CARD, stroke, 16));
        f.addView(new Glyph(this, glyph), new FrameLayout.LayoutParams(UI.dp(this, 28), UI.dp(this, 28), Gravity.CENTER));
        f.setOnClickListener(open(url));
        press(f);
        row.addView(f, UI.lp(this, UI.dp(this, 46), UI.dp(this, 46), 6, 0, 6, 0));
    }

    private LinearLayout.LayoutParams match(int l, int t, int r, int b) {
        return UI.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, l, t, r, b);
    }

    // card background: colour tint fading across the card + coloured edge
    private android.graphics.drawable.GradientDrawable cardBg(int col, float r) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{UI.mix(col, UI.CARD, 24), UI.mix(col, UI.CARD, 6)});
        g.setCornerRadius(UI.dp(this, r));
        g.setStroke(UI.dp(this, 1), UI.mix(col, UI.STROKE, 42));
        return g;
    }

    // plain heading (+ optional small tag from JSON, + optional view on the right)
    private LinearLayout heading(String title, String tag, View right) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(UI.text(this, title, 18, UI.WHITE, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (tag != null && tag.length() > 0) {
            TextView t = UI.text(this, tag, 11, UI.ACCENT, true);
            t.setBackground(UI.box(this, UI.mix(UI.ACCENT, UI.CARD, 16), 0, 10));
            t.setPadding(UI.dp(this, 9), UI.dp(this, 3), UI.dp(this, 9), UI.dp(this, 3));
            h.addView(t, UI.lp(this, -2, -2, 0, 0, right != null ? 8 : 0, 0));
        }
        if (right != null) h.addView(right, UI.lp(UI.dp(this, 36), UI.dp(this, 36)));
        return h;
    }

    // small section title: coloured icon + text (+ optional right side hint)
    private LinearLayout sectionHead(int glyph, int tint, String title, String hint) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        Glyph g = new Glyph(this, glyph);
        g.setTint(tint);
        h.addView(g, new LinearLayout.LayoutParams(UI.dp(this, 20), UI.dp(this, 20)));
        h.addView(UI.text(this, title, 17, UI.WHITE, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ((LinearLayout.LayoutParams) h.getChildAt(1).getLayoutParams()).leftMargin = UI.dp(this, 8);
        if (hint != null && hint.length() > 0) {
            TextView t = UI.text(this, hint, 11, tint, true);
            t.setBackground(UI.box(this, UI.mix(tint, UI.CARD, 16), 0, 10));
            t.setPadding(UI.dp(this, 9), UI.dp(this, 3), UI.dp(this, 9), UI.dp(this, 3));
            h.addView(t);
        }
        return h;
    }

    // ---------- main screen ----------
    private void render() {
        String keep = input != null ? input.getText().toString() : "";
        input = null;
        animIdx = 0;
        if (Gate.updateRequired(this)) {
            buildUpdate();
            firstRender = false;
            return;
        }
        final Gate.Cfg c = Gate.cfg;
        int pad = UI.dp(this, 16);
        int accent = UI.ACCENT;
        final int pink = 0xFFFF6FB5;

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        root.setPadding(pad, UI.dp(this, 10), pad, UI.dp(this, 18));
        sv.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- top bar: logo + title + theme + Join ----
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setImageResource(R.mipmap.ic_launcher);
        UI.clip(logo, UI.dp(this, 22));
        header.addView(logo, UI.lp(UI.dp(this, 44), UI.dp(this, 44)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView title = UI.text(this, c.title, 19, UI.WHITE, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setLetterSpacing(0.04f);
        titles.addView(title);
        final boolean showHero = c.heroText.length() > 0;
        if (!showHero) {
            TextView sub = UI.text(this, c.subtitle, 12, UI.SUB, false);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout subRow = new LinearLayout(this);
            subRow.setGravity(Gravity.CENTER_VERTICAL);
            Glyph sh = new Glyph(this, Glyph.SHIELD);
            sh.setTint(UI.ACCENT);
            subRow.addView(sh, new LinearLayout.LayoutParams(UI.dp(this, 16), UI.dp(this, 16)));
            subRow.addView(sub, UI.lp(this, -2, -2, 3, 0, 0, 0));
            titles.addView(subRow);
        }
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = UI.dp(this, 10);
        tp.rightMargin = UI.dp(this, 8);
        header.addView(titles, tp);

        LinearLayout join = new LinearLayout(this);
        join.setGravity(Gravity.CENTER);
        join.setBackground(UI.box(this, UI.CARD, 0xFF1B5E85, 20));
        join.setPadding(UI.dp(this, 8), UI.dp(this, 6), UI.dp(this, 12), UI.dp(this, 6));
        join.addView(new Glyph(this, Glyph.TELEGRAM), new LinearLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22)));
        TextView jt = UI.text(this, c.btnAdmin, 13, UI.WHITE, true);
        join.addView(jt, UI.lp(this, -2, -2, 4, 0, 0, 0));
        join.setOnClickListener(open(c.adminUrl));
        press(join);
        header.addView(join);
        add(root, header, match(0, 0, 0, 0));

        // ---- hero (only when hero_text is set in the JSON) ----
        View breathe = logo;
        if (showHero) {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(UI.dp(this, 18), UI.dp(this, 20), UI.dp(this, 18), UI.dp(this, 18));
        android.graphics.drawable.GradientDrawable hbg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{UI.mix(accent, UI.CARD, 30), UI.mix(pink, UI.CARD, 14)});
        hbg.setCornerRadius(UI.dp(this, 26));
        hbg.setStroke(UI.dp(this, 1), UI.mix(accent, UI.CARD, 45));
        hero.setBackground(hbg);

        final FrameLayout shw = new FrameLayout(this);
        shw.setBackground(UI.box(this, UI.mix(accent, UI.CARD, 26), UI.mix(accent, UI.CARD, 65), 32));
        Glyph shd = new Glyph(this, Glyph.SHIELD);
        shd.setTint(accent);
        shw.addView(shd, new FrameLayout.LayoutParams(UI.dp(this, 32), UI.dp(this, 32), Gravity.CENTER));
        hero.addView(shw, UI.lp(UI.dp(this, 66), UI.dp(this, 66)));
        breathe = shw;

        TextView ht = UI.text(this, c.subtitle, 22, UI.WHITE, true);
        ht.setGravity(Gravity.CENTER);
        hero.addView(ht, UI.lp(this, -2, -2, 0, 12, 0, 0));
        TextView hs = UI.text(this, c.heroText, 13, UI.SUB, false);
        hs.setGravity(Gravity.CENTER);
        hs.setLineSpacing(0, 1.15f);
        hero.addView(hs, UI.lp(this, -2, -2, 0, 6, 0, 0));
        if (c.pillText.length() > 0) {
            TextView pill = UI.text(this, c.pillText, 12, 0xFFFF6B6B, true);
            pill.setBackground(UI.box(this, UI.mix(0xFFFF6B6B, UI.CARD, 16), 0, 14));
            pill.setPadding(UI.dp(this, 12), UI.dp(this, 4), UI.dp(this, 12), UI.dp(this, 4));
            hero.addView(pill, UI.lp(this, -2, -2, 0, 12, 0, 0));
        }
        add(root, hero, match(0, 14, 0, 0));
        }

        // ---- enter key ----
        add(root, heading(c.enterTitle, c.tagEnter, circle(new Glyph(this, Glyph.THEME), new View.OnClickListener() {
            public void onClick(View v) {
                Toaster.show(KeyGateActivity.this, Gate.cfg.themeToast + UI.cycleMode(KeyGateActivity.this), Toaster.INFO);
                recreate();
            }
        })), match(2, 16, 0, 8));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg(col(c.cActivate, accent), 24));
        card.setPadding(UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        input = new EditText(this);
        input.setHint(c.hint);
        input.setHintTextColor(UI.SUB);
        input.setTextColor(UI.WHITE);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        input.setTextSize(UI.sp(14));
        input.setBackground(UI.box(this, UI.CARD2, UI.mix(accent, UI.STROKE, 40), 16));
        input.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 12));
        input.setText(keep);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout paste = iconBtn(c.btnPaste, col(c.cPaste, accent), Glyph.PASTE, 13, 14, 12);
        paste.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pasteKey();
            }
        });
        press(paste);
        row.addView(paste, UI.lp(this, -2, -2, 8, 0, 0, 0));
        card.addView(row);

        status = UI.text(this, "", 12, 0xFFFF6B6B, false);
        status.setGravity(Gravity.CENTER);
        status.setMinHeight(UI.dp(this, 18));
        card.addView(status, UI.lp(this, -1, -2, 0, 4, 0, 0));

        LinearLayout act = iconBtn(c.btnActivate, c.cActivate, Glyph.CHECK, 15, 16, 13);
        act.setBackground(UI.gradient(this, c.cActivate, UI.mix(c.cActivate, 0xFF000000, 72), 28));
        act.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                activate();
            }
        });
        press(act);
        card.addView(act, UI.lp(this, -1, -2, 0, 2, 0, 0));
        add(root, card, match(0, 0, 0, 0));

        // ---- get free keys ----
        add(root, heading(c.getTitle, c.tagGet, null), match(2, 22, 0, 8));
        for (int i = 0; i < c.servers.size(); i++) {
            final int idx = i;
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(UI.dp(this, 12), UI.dp(this, 10), UI.dp(this, 12), UI.dp(this, 10));
            final int rowCol = c.cServer != 0 ? c.cServer : (i % 2 == 0 ? accent : pink);
            r.setBackground(cardBg(rowCol, 24));

            FrameLayout tile = new FrameLayout(this);
            tile.setBackground(UI.box(this, UI.mix(c.cKeyIcon, UI.CARD, 20), UI.mix(c.cKeyIcon, UI.STROKE, 50), 16));
            Glyph kg = new Glyph(this, Glyph.KEY);
            kg.setTint(c.cKeyIcon);
            tile.addView(kg, new FrameLayout.LayoutParams(UI.dp(this, 24), UI.dp(this, 24), Gravity.CENTER));
            r.addView(tile, UI.lp(UI.dp(this, 46), UI.dp(this, 46)));

            LinearLayout lc = new LinearLayout(this);
            lc.setOrientation(LinearLayout.VERTICAL);
            TextView lbl = UI.text(this, c.getLabel, 14, UI.WHITE, true);
            lbl.setMaxLines(2);
            lc.addView(lbl);
            lc.addView(UI.text(this, c.taskHint, 11, UI.SUB, false), UI.lp(this, -2, -2, 0, 2, 0, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(UI.dp(this, 10), 0, UI.dp(this, 6), 0);
            r.addView(lc, lp);

            final LinearLayout btn = UI.openBtn(this, c.servers.get(i).name, rowCol, 12, 12, 9);
            btn.setBackground(UI.gradient(this, rowCol, UI.mix(rowCol, 0xFF000000, 72), 28));
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    getLink(idx, btn);
                }
            });
            press(btn);
            r.addView(btn);
            add(root, r, match(0, 0, 0, 8));
        }

        // YouTube: How to get key
        LinearLayout yt = new LinearLayout(this);
        yt.setGravity(Gravity.CENTER_VERTICAL);
        yt.setBackground(UI.box(this, UI.mix(c.cHow, UI.CARD, 12), UI.mix(c.cHow, UI.STROKE, 30), 18));
        yt.setPadding(UI.dp(this, 12), UI.dp(this, 9), UI.dp(this, 14), UI.dp(this, 9));
        yt.addView(new Glyph(this, Glyph.YOUTUBE), new LinearLayout.LayoutParams(UI.dp(this, 30), UI.dp(this, 30)));
        TextView yl = UI.text(this, c.btnHow, 14, UI.WHITE, true);
        LinearLayout.LayoutParams yp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        yp.leftMargin = UI.dp(this, 10);
        yt.addView(yl, yp);
        Glyph go = new Glyph(this, Glyph.SEND);
        go.setTint(UI.SUB);
        yt.addView(go, new LinearLayout.LayoutParams(UI.dp(this, 14), UI.dp(this, 14)));
        yt.setOnClickListener(open(c.howUrl));
        press(yt);
        add(root, yt, match(0, 2, 0, 0));

        // ---- steps timeline ----
        LinearLayout hc = new LinearLayout(this);
        hc.setOrientation(LinearLayout.VERTICAL);
        hc.setBackground(cardBg(0xFF1DB8A6, 24));
        hc.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 14));
        LinearLayout hh = new LinearLayout(this);
        hh.setGravity(Gravity.CENTER_VERTICAL);
        Glyph ig = new Glyph(this, Glyph.INFO);
        ig.setTint(0xFF1DB8A6);
        hh.addView(ig, new LinearLayout.LayoutParams(UI.dp(this, 20), UI.dp(this, 20)));
        hh.addView(UI.text(this, c.howTitle, 15, UI.WHITE, true), UI.lp(this, -2, -2, 8, 0, 0, 0));
        hc.addView(hh);
        for (int i = 0; i < c.steps.length; i++) {
            boolean lastStep = i == c.steps.length - 1;
            LinearLayout sr = new LinearLayout(this);
            sr.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView num = UI.text(this, String.valueOf(i + 1), 11, UI.onColor(accent), true);
            num.setGravity(Gravity.CENTER);
            num.setBackground(UI.box(this, accent, 0, 11));
            left.addView(num, UI.lp(UI.dp(this, 22), UI.dp(this, 22)));
            if (!lastStep) {
                View ln = new View(this);
                ln.setBackgroundColor(UI.mix(accent, UI.CARD, 35));
                left.addView(ln, UI.lp(UI.dp(this, 2), UI.dp(this, 16)));
            }
            sr.addView(left, new LinearLayout.LayoutParams(UI.dp(this, 22), ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView st = UI.text(this, c.steps[i], 13, UI.SUB, false);
            LinearLayout.LayoutParams sp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            sp2.leftMargin = UI.dp(this, 12);
            sp2.topMargin = UI.dp(this, 2);
            sr.addView(st, sp2);
            hc.addView(sr, UI.lp(this, -1, -2, 0, i == 0 ? 12 : 0, 0, 0));
        }
        add(root, hc, match(0, 16, 0, 0));

        // empty space: social links stay at the bottom on tall screens
        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));
        TextView socT = UI.text(this, c.socialTitle, 12, UI.SUB, false);
        socT.setGravity(Gravity.CENTER);
        add(root, socT, match(0, 18, 0, 8));
        LinearLayout soc = new LinearLayout(this);
        soc.setGravity(Gravity.CENTER);
        socialTile(soc, Glyph.TELEGRAM, 0xFF1B5E85, pick(c.telegramUrl, Store.cfg.telegram));
        socialTile(soc, Glyph.YOUTUBE, 0xFF7A1F25, pick(c.youtubeUrl, Store.cfg.youtube));
        socialTile(soc, Glyph.WHATSAPP, 0xFF1B6B3E, pick(c.whatsappUrl, Store.cfg.whatsapp));
        socialTile(soc, Glyph.INSTAGRAM, 0xFF8A2A55, pick(c.instagramUrl, Store.cfg.instagram));
        add(root, soc, match(0, 0, 0, 0));

        TextView by = UI.text(this, c.footer, 12, UI.SUB, false);
        by.setGravity(Gravity.CENTER);
        add(root, by, match(0, 12, 0, 0));

        // shield breathes softly
        ObjectAnimator br = ObjectAnimator.ofPropertyValuesHolder(breathe,
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.08f), PropertyValuesHolder.ofFloat("scaleY", 1f, 1.08f));
        br.setDuration(1700);
        br.setRepeatCount(ObjectAnimator.INFINITE);
        br.setRepeatMode(ObjectAnimator.REVERSE);
        br.start();

        font(sv);
        android.widget.FrameLayout gw = new android.widget.FrameLayout(this);
        gw.addView(new GlassBg(this), new android.widget.FrameLayout.LayoutParams(-1, -1));
        gw.addView(sv, new android.widget.FrameLayout.LayoutParams(-1, -1));
        setContentView(gw);
        root.requestFocus();
        firstRender = false;
    }

    private void buildUpdate() {
        Gate.Cfg c = Gate.cfg;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(UI.dp(this, 28), 0, UI.dp(this, 28), 0);
        root.setBackgroundColor(UI.BG);
        ImageView logo = new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setImageResource(R.mipmap.ic_launcher);
        UI.clip(logo, UI.dp(this, 48));
        root.addView(logo, new LinearLayout.LayoutParams(UI.dp(this, 96), UI.dp(this, 96)));
        TextView t = UI.text(this, c.updTitle, 24, UI.WHITE, true);
        t.setGravity(Gravity.CENTER);
        root.addView(t, UI.lp(this, -2, -2, 0, 20, 0, 0));
        TextView m = UI.text(this, c.updMsg, 15, UI.SUB, false);
        m.setGravity(Gravity.CENTER);
        root.addView(m, UI.lp(this, -2, -2, 0, 10, 0, 0));
        LinearLayout b = UI.openBtn(this, c.updBtn, UI.ACCENT, 17, 18, 15);
        b.setOnClickListener(open(c.updUrl));
        press(b);
        root.addView(b, UI.lp(this, -1, -2, 0, 28, 0, 0));
        root.addView(UI.text(this, c.updFooter, 13, UI.SUB, false), UI.lp(this, -2, -2, 0, 32, 0, 0));
        font(root);
        setContentView(root);
    }

    // ---------- actions ----------
    private View.OnClickListener open(final String url) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                go(url);
            }
        };
    }

    private void go(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toaster.show(this, Gate.cfg.msgNoApp, Toaster.ERR);
        }
    }

    private void pasteKey() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData d = cm.getPrimaryClip();
            if (d != null && d.getItemCount() > 0 && input != null) {
                input.setText(d.getItemAt(0).coerceToText(this).toString().trim());
                input.setSelection(input.getText().length());
                status.setText("");
            } else {
                say(Toaster.INFO, Gate.cfg.msgClipEmpty);
            }
        } catch (Exception e) {
            // clipboard khali
        }
    }

    private void getLink(final int idx, final LinearLayout btn) {
        final TextView label = (TextView) btn.getChildAt(1);
        final CharSequence old = label.getText();
        btn.setEnabled(false);
        btn.setAlpha(0.6f);
        label.setText("...");
        Net.EX.execute(new Runnable() {
            public void run() {
                String link = null;
                try {
                    link = Gate.buildLink(KeyGateActivity.this, idx);
                } catch (Exception e) {
                    link = null;
                }
                final String fl = link;
                Net.MAIN.post(new Runnable() {
                    public void run() {
                        btn.setEnabled(true);
                        btn.setAlpha(1f);
                        label.setText(old);
                        if (fl == null) {
                            say(Toaster.ERR, Gate.cfg.msgLinkError);
                        } else {
                            say(Toaster.INFO, Gate.cfg.msgLinkOk);
                            go(fl);
                        }
                    }
                });
            }
        });
    }

    private void activate() {
        if (input == null) return;
        final String k = input.getText().toString().trim();
        if (k.length() == 0) {
            say(Toaster.INFO, Gate.cfg.msgPasteFirst);
            return;
        }
        status.setText(Gate.cfg.msgChecking);
        Net.EX.execute(new Runnable() {
            public void run() {
                if (NetWatch.online(KeyGateActivity.this)) Gate.fetchNow(KeyGateActivity.this); // newest config
                final int r = Gate.verify(KeyGateActivity.this, k);
                Net.MAIN.post(new Runnable() {
                    public void run() {
                        if (r == Gate.OK) {
                            Toaster.show(KeyGateActivity.this, Gate.cfg.msgActivated.replace("{time}", Gate.grantText(KeyGateActivity.this)).replace("{hours}", Gate.hoursText()), Toaster.OK);
                            startActivity(new Intent(KeyGateActivity.this, SplashActivity.class));
                            finish();
                        } else if (r == Gate.BYPASS) {
                            say(Toaster.ERR, Gate.cfg.msgBypass);
                            input.setText("");
                        } else if (r == Gate.NO_KEY) {
                            say(Toaster.INFO, Gate.cfg.msgNoKey);
                        } else if (r == Gate.USED) {
                            say(Toaster.ERR, Gate.cfg.msgUsed);
                        } else if (r == Gate.EXPIRED) {
                            say(Toaster.ERR, Gate.cfg.msgExpired);
                        } else if (r == Gate.NO_NET) {
                            say(Toaster.ERR, Gate.cfg.msgNoNet);
                        } else {
                            say(Toaster.ERR, Gate.cfg.msgWrong);
                        }
                    }
                });
            }
        });
    }

    // ---------- font (assets/poppins.ttf ho to) ----------
    private void font(View v) {
        Typeface tf;
        try {
            tf = Typeface.createFromAsset(getAssets(), Gate.FONT_FILE);
        } catch (Exception e) {
            return;
        }
        applyFont(v, tf);
    }

    private void applyFont(View v, Typeface tf) {
        if (v instanceof TextView) {
            Typeface cur = ((TextView) v).getTypeface();
            boolean bold = cur != null && cur.isBold();
            ((TextView) v).setTypeface(tf, bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) applyFont(g.getChildAt(i), tf);
        }
    }

    @Override
    public void onBackPressed() {
        finishAffinity();
    }
}
