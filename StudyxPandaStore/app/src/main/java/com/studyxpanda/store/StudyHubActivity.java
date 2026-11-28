package com.studyxpanda.store;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

// Study Hub: stats + study tools. The admin can hide built-in tools, change the tip,
// and add any number of extra tiles (Admin app > Study Hub).
public class StudyHubActivity extends Activity {

    LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        list = SH.screen(this, Store.hub.title);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        refresh();
    }

    // Newest hub settings + tiles from Firebase
    private void refresh() {
        if (!Net.configured()) return;
        Net.asyncNodes(new String[]{"studyhub", "hubtiles"}, new Net.Callback() {
            public void done(String r, String e) {
                if (isFinishing() || e != null || r == null) return;
                try {
                    JSONObject o = new JSONObject(r);
                    String h = o.has("studyhub") ? o.get("studyhub").toString() : null;
                    String t = o.has("hubtiles") ? o.get("hubtiles").toString() : null;
                    Store.parseHubNodes(h, t);
                    render();
                } catch (Exception ex) {
                    // keep what is shown
                }
            }
        });
    }

    private int pending() {
        JSONArray t = SH.load(this, "st_tasks");
        int n = 0;
        for (int i = 0; i < t.length(); i++) if (!t.optJSONObject(i).optBoolean("d")) n++;
        return n;
    }

    private View stat(String value, String label, int col) {
        LinearLayout l = SH.card(this, col);
        l.setGravity(Gravity.CENTER);
        l.setPadding(UI.dp(this, 6), UI.dp(this, 12), UI.dp(this, 6), UI.dp(this, 12));
        TextView v = UI.text(this, value, 22, col, true);
        v.setGravity(Gravity.CENTER);
        TextView t = UI.text(this, label, 11, UI.SUB, false);
        t.setGravity(Gravity.CENTER);
        l.addView(v);
        l.addView(t);
        return l;
    }

    private View tile(String title, String sub, int glyph, int col, View.OnClickListener click) {
        LinearLayout c = SH.card(this, col);
        FrameLayout ic = new FrameLayout(this);
        ic.setBackground(UI.box(this, UI.mix(col, UI.CARD, 24), UI.mix(col, UI.STROKE, 50), 16));
        Glyph g = new Glyph(this, glyph);
        g.setTint(col);
        ic.addView(g, new FrameLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26), Gravity.CENTER));
        c.addView(ic, new LinearLayout.LayoutParams(UI.dp(this, 46), UI.dp(this, 46)));
        c.addView(UI.text(this, title, 16, UI.WHITE, true), UI.lp(this, SH.WRAP, SH.WRAP, 0, 10, 0, 0));
        TextView s = UI.text(this, sub, 12, UI.SUB, false);
        s.setMinLines(2);
        s.setMaxLines(2);
        s.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(s, UI.lp(this, SH.WRAP, SH.WRAP, 0, 2, 0, 0));
        c.setOnClickListener(click);
        UI.press(c);
        return c;
    }

    private View.OnClickListener open(final Class<?> target) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(StudyHubActivity.this, target));
            }
        };
    }

    private View.OnClickListener openLink(final String link, final String title) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = Router.intent(StudyHubActivity.this, link, title);
                if (i == null) {
                    Toaster.show(StudyHubActivity.this, "This link is not available", Toaster.INFO);
                    return;
                }
                try {
                    startActivity(i);
                } catch (Exception ex) {
                    Toaster.show(StudyHubActivity.this, "Unable to open this link", Toaster.ERR);
                }
            }
        };
    }

    private void rows(List<View> tiles) {
        for (int i = 0; i < tiles.size(); i += 2) {
            View a = tiles.get(i);
            View b = i + 1 < tiles.size() ? tiles.get(i + 1) : new View(this);
            LinearLayout r = new LinearLayout(this);
            r.addView(a, UI.lp(this, 0, SH.WRAP, 0, 0, 6, 0));
            r.addView(b, UI.lp(this, 0, SH.WRAP, 6, 0, 0, 0));
            ((LinearLayout.LayoutParams) a.getLayoutParams()).weight = 1f;
            ((LinearLayout.LayoutParams) b.getLayoutParams()).weight = 1f;
            SH.add(list, r, 12);
        }
    }

    private void render() {
        list.removeAllViews();
        Store.Hub h = Store.hub;

        LinearLayout st = new LinearLayout(this);
        View a = stat(SH.focusToday(this) + "m", "Focus today", SH.C_FOCUS);
        View b = stat(SH.streak(this) + "", "Day streak", SH.C_NOTE);
        View c = stat(pending() + "", "Tasks left", SH.C_TASK);
        st.addView(a, UI.lp(this, 0, SH.WRAP, 0, 0, 4, 0));
        st.addView(b, UI.lp(this, 0, SH.WRAP, 4, 0, 4, 0));
        st.addView(c, UI.lp(this, 0, SH.WRAP, 4, 0, 0, 0));
        ((LinearLayout.LayoutParams) a.getLayoutParams()).weight = 1f;
        ((LinearLayout.LayoutParams) b.getLayoutParams()).weight = 1f;
        ((LinearLayout.LayoutParams) c.getLayoutParams()).weight = 1f;
        SH.add(list, st, 4);

        // tip / message from the admin (optional)
        if (h.tip.trim().length() > 0) {
            LinearLayout tc = SH.card(this, SH.C_AI);
            TextView tt = UI.text(this, h.tip.trim(), 14, UI.WHITE, false);
            tt.setLineSpacing(0, 1.15f);
            tc.addView(tt);
            if (h.tipLink.length() > 0) {
                tc.setOnClickListener(openLink(h.tipLink, h.title));
                UI.press(tc);
            }
            SH.add(list, tc, 12);
        }

        List<View> tiles = new ArrayList<View>();
        if (!h.hideDoubt) tiles.add(tile("AI Doubt", "Ask Google Gemini, no API key", Glyph.INFO, SH.C_AI, open(DoubtActivity.class)));
        if (!h.hideFocus) tiles.add(tile("Focus Timer", "Pomodoro with daily total", Glyph.CLOCK, SH.C_FOCUS, open(FocusActivity.class)));
        if (!h.hideTasks) tiles.add(tile("Tasks & Exams", "To-do list and exam countdown", Glyph.CHECK, SH.C_TASK, open(TasksActivity.class)));
        if (!h.hideNotes) tiles.add(tile("Notes", "Quick notes, saved on phone", Glyph.PASTE, SH.C_NOTE, open(NotesActivity.class)));
        if (!h.hideCards) tiles.add(tile("Flashcards", "Revise Q and A, mark known", Glyph.KEY, SH.C_CARD, open(CardsActivity.class)));
        if (!h.hideRes) tiles.add(tile("Resources", "Notes, PDFs and links", Glyph.WEB, SH.C_RES, open(ResourcesActivity.class)));

        // extra tiles added by the admin
        int[] pal = {0xFF7C4DFF, 0xFFFF6FB5, 0xFF29B6F6, 0xFFFFA726, 0xFF26C6DA, 0xFF9CCC65};
        int k = 0;
        for (Store.Tile t : Store.tiles) {
            int col = UI.color(t.color, pal[k % pal.length]);
            k++;
            tiles.add(tile(t.title, t.sub, Glyph.byName(t.icon, Glyph.WEB), col, openLink(t.link, t.title)));
        }
        rows(tiles);
    }
}
