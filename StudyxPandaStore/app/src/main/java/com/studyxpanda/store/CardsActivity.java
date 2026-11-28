package com.studyxpanda.store;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

// Flashcards: tap the card to see the answer, then mark it as known or study again.
public class CardsActivity extends Activity {

    LinearLayout list;
    boolean flipped = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        list = SH.screen(this, "Flashcards");
        render();
    }

    private void render() {
        list.removeAllViews();
        final JSONArray all = SH.load(this, "st_cards");
        int known = 0, firstOpen = -1;
        for (int i = 0; i < all.length(); i++) {
            if (all.optJSONObject(i).optInt("k") == 1) known++;
            else if (firstOpen < 0) firstOpen = i;
        }
        SH.add(list, SH.head(this, known + " / " + all.length() + " known", "+ Add card", SH.C_CARD, new View.OnClickListener() {
            public void onClick(View v) {
                SH.prompt(CardsActivity.this, "New flashcard", "Question", "Answer", "", "", new SH.Ok() {
                    public void ok(String q, String a) {
                        JSONArray n = SH.load(CardsActivity.this, "st_cards");
                        try {
                            n.put(new JSONObject().put("q", q).put("a", a).put("k", 0));
                        } catch (Exception ignore) {
                        }
                        SH.save(CardsActivity.this, "st_cards", n);
                        render();
                    }
                });
            }
        }), 4);

        if (all.length() == 0) {
            SH.empty(list, "Add your first flashcard");
            return;
        }
        if (firstOpen < 0) {
            LinearLayout done = SH.card(this, SH.C_TASK);
            done.setGravity(Gravity.CENTER);
            done.addView(UI.text(this, "All cards known!", 20, UI.WHITE, true));
            TextView r = SH.btn(this, "Study again", SH.C_TASK);
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    for (int i = 0; i < all.length(); i++) {
                        try {
                            all.optJSONObject(i).put("k", 0);
                        } catch (Exception ignore) {
                        }
                    }
                    SH.save(CardsActivity.this, "st_cards", all);
                    render();
                }
            });
            done.addView(r, UI.lp(this, SH.WRAP, SH.WRAP, 0, 14, 0, 0));
            SH.add(list, done, 14);
        } else {
            final int cur = firstOpen;
            JSONObject o = all.optJSONObject(cur);
            LinearLayout c = SH.card(this, flipped ? SH.C_TASK : SH.C_CARD);
            c.setGravity(Gravity.CENTER);
            c.setPadding(UI.dp(this, 18), UI.dp(this, 34), UI.dp(this, 18), UI.dp(this, 34));
            TextView tag = UI.text(this, flipped ? "ANSWER" : "QUESTION", 11, flipped ? SH.C_TASK : SH.C_CARD, true);
            tag.setGravity(Gravity.CENTER);
            c.addView(tag);
            TextView t = UI.text(this, flipped ? o.optString("a") : o.optString("q"), 20, UI.WHITE, true);
            t.setGravity(Gravity.CENTER);
            c.addView(t, UI.lp(this, SH.MATCH, SH.WRAP, 0, 10, 0, 0));
            if (!flipped) {
                TextView hint = UI.text(this, "Tap to see the answer", 12, UI.SUB, false);
                hint.setGravity(Gravity.CENTER);
                c.addView(hint, UI.lp(this, SH.MATCH, SH.WRAP, 0, 14, 0, 0));
            }
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    flipped = !flipped;
                    render();
                }
            });
            SH.add(list, c, 14);
            if (flipped) {
                LinearLayout row = new LinearLayout(this);
                TextView again = SH.btn(this, "Again", SH.C_FOCUS);
                again.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        // send it to the end of the deck
                        JSONArray n = new JSONArray();
                        for (int i = 0; i < all.length(); i++) if (i != cur) n.put(all.opt(i));
                        n.put(all.opt(cur));
                        SH.save(CardsActivity.this, "st_cards", n);
                        flipped = false;
                        render();
                    }
                });
                TextView know = SH.btn(this, "I know it", SH.C_TASK);
                know.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            all.optJSONObject(cur).put("k", 1);
                        } catch (Exception ignore) {
                        }
                        SH.save(CardsActivity.this, "st_cards", all);
                        SH.mark(CardsActivity.this);
                        flipped = false;
                        render();
                    }
                });
                row.addView(again, UI.lp(this, 0, SH.WRAP, 0, 0, 5, 0));
                row.addView(know, UI.lp(this, 0, SH.WRAP, 5, 0, 0, 0));
                ((LinearLayout.LayoutParams) again.getLayoutParams()).weight = 1f;
                ((LinearLayout.LayoutParams) know.getLayoutParams()).weight = 1f;
                SH.add(list, row, 12);
            }
        }

        // all cards: tap to edit or delete
        SH.add(list, UI.text(this, "All cards", 16, UI.WHITE, true), 24);
        for (int i = 0; i < all.length(); i++) {
            final int idx = i;
            JSONObject o = all.optJSONObject(i);
            LinearLayout c = SH.card(this, o.optInt("k") == 1 ? SH.C_TASK : SH.C_CARD);
            c.addView(UI.text(this, o.optString("q"), 14, UI.WHITE, true));
            c.addView(UI.text(this, o.optString("a"), 12, UI.SUB, false), UI.lp(this, SH.WRAP, SH.WRAP, 0, 3, 0, 0));
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    JSONObject cc = all.optJSONObject(idx);
                    SH.prompt(CardsActivity.this, "Edit card", "Question", "Answer", cc.optString("q"), cc.optString("a"), new SH.Ok() {
                        public void ok(String q, String a) {
                            try {
                                all.optJSONObject(idx).put("q", q).put("a", a);
                            } catch (Exception ignore) {
                            }
                            SH.save(CardsActivity.this, "st_cards", all);
                            render();
                        }
                    }, new Runnable() {
                        public void run() {
                            JSONArray n = new JSONArray();
                            for (int j = 0; j < all.length(); j++) if (j != idx) n.put(all.opt(j));
                            SH.save(CardsActivity.this, "st_cards", n);
                            render();
                        }
                    });
                }
            });
            UI.press(c);
            SH.add(list, c, 8);
        }
    }
}
