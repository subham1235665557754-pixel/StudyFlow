package com.studyxpanda.admin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

// Small UI toolkit shared by every screen (all screens are built in code, no layout files)
final class A {

    static final int BG = 0xFF0B0D17, CARD = 0xFF151A2E, CARD2 = 0xFF1B2140, STROKE = 0xFF2A3156,
            TXT = 0xFFFFFFFF, SUB = 0xFF9AA3C7, ACC = 0xFF8C93FF, OK = 0xFF22C55E, ERR = 0xFFEF4444, WARN = 0xFFF59E0B;
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static int mix(int c1, int c2, int pct) {
        int r = ((c1 >> 16) & 255) * pct / 100 + ((c2 >> 16) & 255) * (100 - pct) / 100;
        int g = ((c1 >> 8) & 255) * pct / 100 + ((c2 >> 8) & 255) * (100 - pct) / 100;
        int b = (c1 & 255) * pct / 100 + (c2 & 255) * (100 - pct) / 100;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static GradientDrawable box(Context c, int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    static GradientDrawable grad(Context c, int c1, int c2, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{c1, c2});
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return t;
    }

    // w / h in px (or MATCH / WRAP), margins in dp
    static LinearLayout.LayoutParams lp(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    static void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                return false;
            }
        });
    }

    static TextView btn(Context c, String label, int col) {
        TextView t = text(c, label, 15, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(grad(c, col, mix(col, 0xFF000000, 70), 16));
        t.setPadding(dp(c, 18), dp(c, 13), dp(c, 18), dp(c, 13));
        press(t);
        return t;
    }

    static EditText field(Context c, String hint, boolean multi) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(SUB);
        e.setTextColor(TXT);
        e.setTextSize(15);
        e.setBackground(box(c, CARD2, STROKE, 14));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            e.setMinLines(3);
            e.setGravity(Gravity.TOP);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT);
            e.setSingleLine(true);
        }
        return e;
    }

    static void toast(Context c, String m) {
        Toast.makeText(c, m, Toast.LENGTH_SHORT).show();
    }

    static void copy(Context c, String s) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("text", s));
        toast(c, "Copied");
    }

    static void confirm(Activity a, String title, String msg, String yes, final Runnable ok) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(msg)
                .setPositiveButton(yes, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        ok.run();
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    // Error from the network layer: sign-in problems go back to the login screen
    static void fail(Activity a, String err) {
        if (err != null && err.contains("NOT_SIGNED_IN")) {
            Api.logout(a);
            Intent i = new Intent(a, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
            a.finish();
            return;
        }
        toast(a, err == null ? "Error" : err);
    }

    // ---------- screen frame: top bar (back, title, optional action) + progress bar + scrolling list ----------

    static class Scr {
        Activity a;
        LinearLayout list;
        ProgressBar bar;
        TextView action;

        void busy(boolean on) {
            bar.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        }
    }

    static Scr screen(final Activity a, String title, String actionLabel, View.OnClickListener actionClick) {
        Scr s = new Scr();
        s.a = a;
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        FrameLayout top = new FrameLayout(a);
        top.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 10));
        TextView tt = text(a, title, 20, TXT, true);
        tt.setSingleLine(true);
        tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER);
        tp.leftMargin = dp(a, 56);
        tp.rightMargin = dp(a, 56);
        top.addView(tt, tp);
        TextView back = text(a, "\u2190", 22, TXT, true);
        back.setGravity(Gravity.CENTER);
        back.setBackground(box(a, CARD, STROKE, 22));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.finish();
            }
        });
        press(back);
        top.addView(back, new FrameLayout.LayoutParams(dp(a, 44), dp(a, 44), Gravity.CENTER_VERTICAL | Gravity.LEFT));
        if (actionLabel != null) {
            TextView ac = text(a, actionLabel, 14, 0xFFFFFFFF, true);
            ac.setGravity(Gravity.CENTER);
            ac.setBackground(grad(a, ACC, mix(ACC, 0xFF000000, 70), 16));
            ac.setPadding(dp(a, 14), dp(a, 9), dp(a, 14), dp(a, 9));
            ac.setOnClickListener(actionClick);
            press(ac);
            top.addView(ac, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER_VERTICAL | Gravity.RIGHT));
            s.action = ac;
        }
        root.addView(top);

        s.bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        s.bar.setIndeterminate(true);
        s.bar.setVisibility(View.INVISIBLE);
        root.addView(s.bar, lp(a, MATCH, dp(a, 3), 0, 0, 0, 0));

        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        sv.setFillViewport(true);
        s.list = new LinearLayout(a);
        s.list.setOrientation(LinearLayout.VERTICAL);
        s.list.setPadding(dp(a, 16), dp(a, 6), dp(a, 16), dp(a, 30));
        sv.addView(s.list, new FrameLayout.LayoutParams(MATCH, WRAP));
        root.addView(sv, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        a.setContentView(root);
        return s;
    }

    // tappable dashboard card: coloured square + title + subtitle
    static LinearLayout menuCard(Context c, String title, String sub, int col, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        r.setBackground(box(c, mix(col, CARD, 14), mix(col, STROKE, 40), 20));
        TextView ic = text(c, title.length() > 0 ? title.substring(0, 1).toUpperCase() : "?", 18, col, true);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(box(c, mix(col, CARD, 26), 0, 14));
        r.addView(ic, new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)));
        LinearLayout col2 = new LinearLayout(c);
        col2.setOrientation(LinearLayout.VERTICAL);
        col2.addView(text(c, title, 16, TXT, true));
        if (sub != null && sub.length() > 0) col2.addView(text(c, sub, 12, SUB, false), lp(c, WRAP, WRAP, 0, 2, 0, 0));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        cp.leftMargin = dp(c, 14);
        r.addView(col2, cp);
        r.addView(text(c, "\u203A", 24, SUB, true));
        r.setOnClickListener(l);
        press(r);
        return r;
    }

    static TextView label(Context c, String s) {
        TextView t = text(c, s, 12, SUB, true);
        t.setLetterSpacing(0.04f);
        return t;
    }

    static TextView section(Context c, String s) {
        TextView t = text(c, s.toUpperCase(java.util.Locale.US), 12, ACC, true);
        t.setLetterSpacing(0.12f);
        return t;
    }
}
