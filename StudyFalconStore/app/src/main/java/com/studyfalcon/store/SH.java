package com.studyfalcon.store;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

// Shared helpers for the Study Hub screens (layout, cards, dialogs, local storage)
final class SH {
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    static final int C_AI = 0xFF7C4DFF, C_FOCUS = 0xFFFF6B6B, C_TASK = 0xFF22C55E,
            C_NOTE = 0xFFFFC107, C_CARD = 0xFF29B6F6, C_RES = 0xFF1DB8A6;

    interface Ok {
        void ok(String a, String b);
    }

    interface Pick {
        void pick(int i);
    }

    // ---------- layout ----------
    // Title bar with back button + scrolling list. Returns the list to add content to.
    static LinearLayout screen(final Activity a, String title) {
        UI.theme(a);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        FrameLayout top = new FrameLayout(a);
        top.setPadding(UI.dp(a, 12), UI.dp(a, 12), UI.dp(a, 12), UI.dp(a, 12));
        top.addView(UI.text(a, title, 22, UI.WHITE, true), new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));
        FrameLayout back = new FrameLayout(a);
        back.setBackground(UI.box(a, UI.CARD, UI.STROKE, 24));
        back.addView(new Glyph(a, Glyph.BACK), new FrameLayout.LayoutParams(UI.dp(a, 26), UI.dp(a, 26), Gravity.CENTER));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.finish();
            }
        });
        UI.press(back);
        top.addView(back, new FrameLayout.LayoutParams(UI.dp(a, 48), UI.dp(a, 48), Gravity.CENTER_VERTICAL));
        root.addView(top);
        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(UI.dp(a, 16), UI.dp(a, 4), UI.dp(a, 16), UI.dp(a, 28));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        FrameLayout gw = new FrameLayout(a);
        gw.addView(new GlassBg(a), new FrameLayout.LayoutParams(MATCH, MATCH));
        gw.addView(root, new FrameLayout.LayoutParams(MATCH, MATCH));
        a.setContentView(gw);
        return list;
    }

    static LinearLayout card(Context c, int col) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{UI.mix(col, UI.CARD, 22), UI.mix(col, UI.CARD, 6)});
        g.setCornerRadius(UI.dp(c, 22));
        g.setStroke(UI.dp(c, 1), UI.mix(col, UI.STROKE, 42));
        l.setBackground(g);
        l.setPadding(UI.dp(c, 14), UI.dp(c, 14), UI.dp(c, 14), UI.dp(c, 14));
        return l;
    }

    // add view with a top margin in dp
    static void add(LinearLayout p, View v, int topDp) {
        p.addView(v, UI.lp(p.getContext(), MATCH, WRAP, 0, topDp, 0, 0));
    }

    static TextView btn(Context c, String label, int col) {
        TextView t = UI.pill(c, label, col, 14);
        UI.press(t);
        return t;
    }

    static EditText field(Context c, String hint, boolean multi) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(UI.SUB);
        e.setTextColor(UI.WHITE);
        e.setTextSize(UI.sp(15));
        e.setBackground(UI.box(c, UI.CARD2, UI.STROKE, 16));
        e.setPadding(UI.dp(c, 14), UI.dp(c, 12), UI.dp(c, 14), UI.dp(c, 12));
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(4);
            e.setGravity(Gravity.TOP);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setSingleLine(true);
        }
        return e;
    }

    // title (left) + small action pill (right)
    static LinearLayout head(Context c, String title, String action, int col, View.OnClickListener l) {
        LinearLayout h = new LinearLayout(c);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(UI.text(c, title, 18, UI.WHITE, true), new LinearLayout.LayoutParams(0, WRAP, 1f));
        if (action != null) {
            TextView t = UI.text(c, action, 13, UI.onColor(col), true);
            t.setBackground(UI.gradient(c, col, UI.mix(col, 0xFF000000, 72), 16));
            t.setPadding(UI.dp(c, 14), UI.dp(c, 7), UI.dp(c, 14), UI.dp(c, 7));
            t.setOnClickListener(l);
            UI.press(t);
            h.addView(t);
        }
        return h;
    }

    static void empty(LinearLayout list, String msg) {
        TextView t = UI.text(list.getContext(), msg, 14, UI.SUB, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, UI.dp(list.getContext(), 22), 0, UI.dp(list.getContext(), 22));
        list.addView(t, new LinearLayout.LayoutParams(MATCH, WRAP));
    }

    // horizontal row of selectable chips
    static HorizontalScrollView chips(final Context c, final String[] opts, int sel, final int col, final Pick p) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(c);
        hs.addView(row);
        final TextView[] tv = new TextView[opts.length];
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            TextView t = UI.text(c, opts[i], 13, UI.WHITE, true);
            t.setPadding(UI.dp(c, 14), UI.dp(c, 8), UI.dp(c, 14), UI.dp(c, 8));
            tv[i] = t;
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    styleChips(tv, idx, col);
                    p.pick(idx);
                }
            });
            row.addView(t, UI.lp(c, WRAP, WRAP, 0, 0, 8, 0));
        }
        styleChips(tv, sel, col);
        return hs;
    }

    private static void styleChips(TextView[] tv, int sel, int col) {
        for (int i = 0; i < tv.length; i++) {
            Context c = tv[i].getContext();
            boolean on = i == sel;
            tv[i].setTextColor(on ? UI.onColor(col) : UI.SUB);
            tv[i].setBackground(on ? UI.gradient(c, col, UI.mix(col, 0xFF000000, 72), 14) : UI.box(c, UI.CARD, UI.STROKE, 14));
        }
    }

    // ---------- dialog: one or two text fields ----------
    static void prompt(Activity a, String title, String h1, String h2, String v1, String v2, Ok ok) {
        prompt(a, title, h1, h2, v1, v2, ok, null);
    }

    static void prompt(Activity a, String title, String h1, String h2, String v1, String v2, final Ok ok, final Runnable del) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(UI.dp(a, 20), UI.dp(a, 12), UI.dp(a, 20), 0);
        final EditText e1 = field(a, h1, false);
        e1.setText(v1 == null ? "" : v1);
        box.addView(e1, new LinearLayout.LayoutParams(MATCH, WRAP));
        final EditText e2 = h2 == null ? null : field(a, h2, true);
        if (e2 != null) {
            e2.setText(v2 == null ? "" : v2);
            box.addView(e2, UI.lp(a, MATCH, WRAP, 0, 10, 0, 0));
        }
        AlertDialog.Builder b = new AlertDialog.Builder(a, UI.dialogTheme());
        b.setTitle(title).setView(box);
        b.setPositiveButton("Save", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String x = e1.getText().toString().trim();
                String y = e2 == null ? "" : e2.getText().toString().trim();
                if (x.length() == 0 && y.length() == 0) return;
                ok.ok(x, y);
            }
        });
        b.setNegativeButton("Cancel", null);
        if (del != null) {
            b.setNeutralButton("Delete", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    del.run();
                }
            });
        }
        b.show();
    }

    // ---------- storage (JSON arrays in SharedPreferences, on this phone) ----------
    static JSONArray load(Context c, String key) {
        try {
            return new JSONArray(Store.sp(c).getString(key, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    static void save(Context c, String key, JSONArray arr) {
        Store.sp(c).edit().putString(key, arr.toString()).apply();
    }

    static String day(long ms) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(ms));
    }

    static int focusToday(Context c) {
        return Store.sp(c).getInt("st_focus_" + day(System.currentTimeMillis()), 0);
    }

    static void addFocus(Context c, int min) {
        SharedPreferences sp = Store.sp(c);
        String k = "st_focus_" + day(System.currentTimeMillis());
        sp.edit().putInt(k, sp.getInt(k, 0) + min).apply();
    }

    // remember that the student studied today (for the streak)
    static void mark(Context c) {
        SharedPreferences sp = Store.sp(c);
        Set<String> s = new HashSet<String>(sp.getStringSet("st_days", new HashSet<String>()));
        s.add(day(System.currentTimeMillis()));
        sp.edit().putStringSet("st_days", s).apply();
    }

    static int streak(Context c) {
        Set<String> s = Store.sp(c).getStringSet("st_days", new HashSet<String>());
        Calendar cal = Calendar.getInstance();
        if (!s.contains(day(cal.getTimeInMillis()))) cal.add(Calendar.DAY_OF_YEAR, -1);
        int n = 0;
        while (s.contains(day(cal.getTimeInMillis()))) {
            n++;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return n;
    }
}
