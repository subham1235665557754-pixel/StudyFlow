package com.studyxpanda.store;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

// AI doubt solver with Google Gemini. No API key: the doubt is sent to the Gemini app,
// or to Google AI Mode inside the app when Gemini is not installed.
public class DoubtActivity extends Activity {

    static final String[] SUBJECTS = {"General", "Maths", "Physics", "Chemistry", "Biology", "English", "History", "Computer"};
    static final String[] MODES = {"Step-by-step", "Simple", "Short answer", "Hinglish"};
    static final String[] MODE_TEXT = {
            "Explain step by step.",
            "Explain in very simple words with one example.",
            "Give a short and exact answer.",
            "Answer in Hinglish (Hindi + English mix)."};

    int subject = 0, mode = 0;
    EditText q;
    LinearLayout hist;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout list = SH.screen(this, "AI Doubt Solver");

        LinearLayout info = SH.card(this, SH.C_AI);
        info.addView(UI.text(this, "Powered by Google Gemini", 16, UI.WHITE, true));
        info.addView(UI.text(this, "No API key needed. Your doubt opens in Gemini with the question ready. Gemini can also read a photo of your question.", 12, UI.SUB, false),
                UI.lp(this, SH.WRAP, SH.WRAP, 0, 4, 0, 0));
        SH.add(list, info, 4);

        SH.add(list, SH.chips(this, SUBJECTS, 0, SH.C_AI, new SH.Pick() {
            public void pick(int i) {
                subject = i;
            }
        }), 14);
        SH.add(list, SH.chips(this, MODES, 0, SH.C_FOCUS, new SH.Pick() {
            public void pick(int i) {
                mode = i;
            }
        }), 10);

        q = SH.field(this, "Type your doubt here...", true);
        q.setMinLines(5);
        SH.add(list, q, 12);

        LinearLayout row = new LinearLayout(this);
        TextView ask = SH.btn(this, "Ask Gemini", SH.C_AI);
        ask.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ask(false);
            }
        });
        TextView mode2 = SH.btn(this, "AI Mode", SH.C_RES);
        mode2.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ask(true);
            }
        });
        row.addView(ask, UI.lp(this, 0, SH.WRAP, 0, 0, 5, 0));
        row.addView(mode2, UI.lp(this, 0, SH.WRAP, 5, 0, 0, 0));
        ((LinearLayout.LayoutParams) ask.getLayoutParams()).weight = 1f;
        ((LinearLayout.LayoutParams) mode2.getLayoutParams()).weight = 1f;
        SH.add(list, row, 12);

        hist = new LinearLayout(this);
        hist.setOrientation(LinearLayout.VERTICAL);
        SH.add(list, hist, 18);
        renderHistory();
    }

    private String prompt(String d) {
        String sub = subject == 0 ? "" : "Subject: " + SUBJECTS[subject] + ". ";
        return sub + MODE_TEXT[mode] + "\n\nQuestion: " + d;
    }

    private void ask(boolean inApp) {
        String d = q.getText().toString().trim();
        if (d.length() == 0) {
            Toaster.show(this, "Type your doubt first", Toaster.ERR);
            return;
        }
        String p = prompt(d);
        remember(d);
        try {
            ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("doubt", p));
        } catch (Exception ignore) {
        }
        if (!inApp) {
            try {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, p);
                i.setPackage("com.google.android.apps.bard");
                startActivity(i);
                return;
            } catch (Exception e) {
                Toaster.show(this, "Gemini app not found, opening Google AI Mode", Toaster.INFO);
            }
        }
        Intent w = new Intent(this, WebAppActivity.class);
        w.putExtra("url", "https://www.google.com/search?udm=50&q=" + Uri.encode(p));
        w.putExtra("title", "Google AI Mode");
        startActivity(w);
    }

    private void remember(String d) {
        JSONArray old = SH.load(this, "st_doubts");
        JSONArray n = new JSONArray();
        n.put(d);
        for (int i = 0; i < old.length() && n.length() < 15; i++) {
            if (!d.equals(old.optString(i))) n.put(old.optString(i));
        }
        SH.save(this, "st_doubts", n);
        SH.mark(this);
        renderHistory();
    }

    private void renderHistory() {
        hist.removeAllViews();
        JSONArray h = SH.load(this, "st_doubts");
        if (h.length() == 0) return;
        LinearLayout head = SH.head(this, "Recent doubts", "Clear", SH.C_FOCUS, new View.OnClickListener() {
            public void onClick(View v) {
                SH.save(DoubtActivity.this, "st_doubts", new JSONArray());
                renderHistory();
            }
        });
        hist.addView(head);
        for (int i = 0; i < h.length(); i++) {
            final String s = h.optString(i);
            LinearLayout c = SH.card(this, SH.C_AI);
            TextView t = UI.text(this, s, 13, UI.WHITE, false);
            t.setMaxLines(2);
            t.setEllipsize(TextUtils.TruncateAt.END);
            c.addView(t);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    q.setText(s);
                    q.setSelection(s.length());
                }
            });
            UI.press(c);
            SH.add(hist, c, 8);
        }
    }
}
