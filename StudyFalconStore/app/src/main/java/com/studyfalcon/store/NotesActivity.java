package com.studyfalcon.store;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Quick notes saved on this phone. Tap a note to edit or delete it.
public class NotesActivity extends Activity {

    LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        list = SH.screen(this, "Notes");
        render();
    }

    private void render() {
        list.removeAllViews();
        SH.add(list, SH.head(this, "My notes", "+ New", SH.C_NOTE, new View.OnClickListener() {
            public void onClick(View v) {
                edit(-1);
            }
        }), 4);
        JSONArray n = SH.load(this, "st_notes");
        if (n.length() == 0) SH.empty(list, "No notes yet. Tap + New");
        for (int i = 0; i < n.length(); i++) {
            final int idx = i;
            JSONObject o = n.optJSONObject(i);
            LinearLayout c = SH.card(this, SH.C_NOTE);
            c.addView(UI.text(this, o.optString("t"), 16, UI.WHITE, true));
            String body = o.optString("b");
            if (body.length() > 0) {
                TextView bt = UI.text(this, body, 13, UI.SUB, false);
                bt.setMaxLines(3);
                bt.setEllipsize(TextUtils.TruncateAt.END);
                c.addView(bt, UI.lp(this, SH.WRAP, SH.WRAP, 0, 4, 0, 0));
            }
            c.addView(UI.text(this, new SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(new Date(o.optLong("ts"))), 11, SH.C_NOTE, true),
                    UI.lp(this, SH.WRAP, SH.WRAP, 0, 8, 0, 0));
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    edit(idx);
                }
            });
            UI.press(c);
            SH.add(list, c, 10);
        }
    }

    private void edit(final int idx) {
        final JSONArray n = SH.load(this, "st_notes");
        JSONObject cur = idx >= 0 ? n.optJSONObject(idx) : null;
        SH.prompt(this, idx >= 0 ? "Edit note" : "New note", "Title", "Write your note...",
                cur == null ? "" : cur.optString("t"), cur == null ? "" : cur.optString("b"),
                new SH.Ok() {
                    public void ok(String t, String b) {
                        JSONArray out = new JSONArray();
                        try {
                            JSONObject o = new JSONObject().put("t", t.length() == 0 ? "Untitled" : t).put("b", b).put("ts", System.currentTimeMillis());
                            out.put(o);
                            for (int i = 0; i < n.length(); i++) if (i != idx) out.put(n.opt(i));
                        } catch (Exception ignore) {
                        }
                        SH.save(NotesActivity.this, "st_notes", out);
                        SH.mark(NotesActivity.this);
                        render();
                    }
                },
                idx < 0 ? null : new Runnable() {
                    public void run() {
                        JSONArray out = new JSONArray();
                        for (int i = 0; i < n.length(); i++) if (i != idx) out.put(n.opt(i));
                        SH.save(NotesActivity.this, "st_notes", out);
                        render();
                    }
                });
    }
}
