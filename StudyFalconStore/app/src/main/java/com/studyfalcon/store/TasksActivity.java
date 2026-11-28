package com.studyfalcon.store;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.DatePicker;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

// To-do list + exam countdown (saved on this phone)
public class TasksActivity extends Activity {

    LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        list = SH.screen(this, "Tasks & Exams");
        render();
    }

    private long midnight(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private void render() {
        list.removeAllViews();

        // ---- exams ----
        SH.add(list, SH.head(this, "Exam countdown", "+ Add", SH.C_FOCUS, new View.OnClickListener() {
            public void onClick(View v) {
                addExam();
            }
        }), 4);
        final JSONArray ex = SH.load(this, "st_exams");
        if (ex.length() == 0) SH.empty(list, "No exam added yet");
        long today = midnight(System.currentTimeMillis());
        for (int i = 0; i < ex.length(); i++) {
            final int idx = i;
            JSONObject o = ex.optJSONObject(i);
            int days = (int) Math.round((o.optLong("ts") - today) / 86400000.0);
            int col = days < 0 ? 0xFF8A8FA3 : (days <= 7 ? SH.C_FOCUS : SH.C_CARD);
            LinearLayout c = SH.card(this, col);
            c.setOrientation(LinearLayout.HORIZONTAL);
            c.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout txt = new LinearLayout(this);
            txt.setOrientation(LinearLayout.VERTICAL);
            txt.addView(UI.text(this, o.optString("n"), 16, UI.WHITE, true));
            txt.addView(UI.text(this, days < 0 ? "Finished" : (days == 0 ? "Today!" : days + (days == 1 ? " day left" : " days left")), 13, col, true));
            c.addView(txt, new LinearLayout.LayoutParams(0, SH.WRAP, 1f));
            c.addView(delete(new View.OnClickListener() {
                public void onClick(View v) {
                    removeAt("st_exams", idx);
                }
            }));
            SH.add(list, c, 8);
        }

        // ---- tasks ----
        SH.add(list, SH.head(this, "To-do", "+ Add", SH.C_TASK, new View.OnClickListener() {
            public void onClick(View v) {
                SH.prompt(TasksActivity.this, "New task", "What do you need to study?", null, "", null, new SH.Ok() {
                    public void ok(String a, String b) {
                        JSONArray t = SH.load(TasksActivity.this, "st_tasks");
                        try {
                            t.put(new JSONObject().put("t", a).put("d", false));
                        } catch (Exception ignore) {
                        }
                        SH.save(TasksActivity.this, "st_tasks", t);
                        render();
                    }
                });
            }
        }), 22);
        final JSONArray t = SH.load(this, "st_tasks");
        if (t.length() == 0) SH.empty(list, "Your to-do list is empty");
        for (int i = 0; i < t.length(); i++) {
            final int idx = i;
            final JSONObject o = t.optJSONObject(i);
            final boolean done = o.optBoolean("d");
            LinearLayout c = SH.card(this, done ? 0xFF8A8FA3 : SH.C_TASK);
            c.setOrientation(LinearLayout.HORIZONTAL);
            c.setGravity(Gravity.CENTER_VERTICAL);
            FrameLayout box = new FrameLayout(this);
            box.setBackground(done ? UI.gradient(this, SH.C_TASK, UI.mix(SH.C_TASK, 0xFF000000, 72), 10) : UI.box(this, UI.CARD, UI.STROKE, 10));
            if (done) {
                Glyph g = new Glyph(this, Glyph.CHECK);
                g.setTint(0xFFFFFFFF);
                box.addView(g, new FrameLayout.LayoutParams(UI.dp(this, 18), UI.dp(this, 18), Gravity.CENTER));
            }
            c.addView(box, new LinearLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26)));
            TextView tv = UI.text(this, o.optString("t"), 15, done ? UI.SUB : UI.WHITE, false);
            if (done) tv.setPaintFlags(tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            c.addView(tv, UI.lp(this, 0, SH.WRAP, 12, 0, 8, 0));
            ((LinearLayout.LayoutParams) tv.getLayoutParams()).weight = 1f;
            c.addView(delete(new View.OnClickListener() {
                public void onClick(View v) {
                    removeAt("st_tasks", idx);
                }
            }));
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        o.put("d", !done);
                    } catch (Exception ignore) {
                    }
                    SH.save(TasksActivity.this, "st_tasks", t);
                    if (!done) SH.mark(TasksActivity.this);
                    render();
                }
            });
            SH.add(list, c, 8);
        }
    }

    private View delete(View.OnClickListener l) {
        TextView x = UI.text(this, "\u2715", 16, UI.SUB, true);
        x.setPadding(UI.dp(this, 12), UI.dp(this, 6), UI.dp(this, 4), UI.dp(this, 6));
        x.setOnClickListener(l);
        return x;
    }

    private void removeAt(String key, int idx) {
        JSONArray a = SH.load(this, key);
        JSONArray n = new JSONArray();
        for (int i = 0; i < a.length(); i++) if (i != idx) n.put(a.opt(i));
        SH.save(this, key, n);
        render();
    }

    private void addExam() {
        SH.prompt(this, "New exam", "Exam name (e.g. Maths Unit Test)", null, "", null, new SH.Ok() {
            public void ok(final String name, String ignore) {
                Calendar c = Calendar.getInstance();
                new DatePickerDialog(TasksActivity.this, UI.dialogTheme(), new DatePickerDialog.OnDateSetListener() {
                    public void onDateSet(DatePicker p, int y, int m, int d) {
                        Calendar sel = Calendar.getInstance();
                        sel.set(y, m, d, 0, 0, 0);
                        JSONArray ex = SH.load(TasksActivity.this, "st_exams");
                        try {
                            ex.put(new JSONObject().put("n", name).put("ts", midnight(sel.getTimeInMillis())));
                        } catch (Exception e2) {
                        }
                        SH.save(TasksActivity.this, "st_exams", sortByDate(ex));
                        render();
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
    }

    private JSONArray sortByDate(JSONArray a) {
        java.util.ArrayList<JSONObject> l = new java.util.ArrayList<JSONObject>();
        for (int i = 0; i < a.length(); i++) l.add(a.optJSONObject(i));
        java.util.Collections.sort(l, new java.util.Comparator<JSONObject>() {
            public int compare(JSONObject x, JSONObject y) {
                return Long.valueOf(x.optLong("ts")).compareTo(Long.valueOf(y.optLong("ts")));
            }
        });
        JSONArray n = new JSONArray();
        for (JSONObject o : l) n.put(o);
        return n;
    }
}
