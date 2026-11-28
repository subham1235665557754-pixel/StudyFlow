package com.studyxpanda.admin;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.InputStream;

// Key gate settings. The whole config lives in Firebase at /gate (the store app reads it from there, no Pastebin).
public class GateActivity extends Activity {

    A.Scr scr;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        scr = A.screen(this, "Key Gate", null, null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    void load() {
        scr.busy(true);
        Api.async(this, "GET", "/gate", null, new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                scr.busy(false);
                if (e != null) {
                    A.fail(GateActivity.this, e);
                    return;
                }
                boolean exists = r != null && r.trim().length() > 2 && !r.trim().equals("null");
                JSONObject o = null;
                if (exists) {
                    try {
                        o = new JSONObject(r);
                    } catch (Exception ex) {
                        o = null;
                    }
                }
                render(o);
            }
        });
    }

    String defaultJson() throws Exception {
        InputStream is = getAssets().open("gate_default.json");
        return Api.readAll(is);
    }

    void createDefault() {
        scr.busy(true);
        Api.run(new Api.Job() {
            public String go() throws Exception {
                String d = defaultJson();
                new JSONObject(d); // must be valid
                return Api.req(GateActivity.this, "PUT", "/gate", d);
            }
        }, new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                scr.busy(false);
                if (e != null) {
                    A.fail(GateActivity.this, e);
                    return;
                }
                A.toast(GateActivity.this, "Default gate config saved to Firebase");
                load();
            }
        });
    }

    void group(LinearLayout list, String name, String sub, int col, final String spec) {
        list.addView(A.menuCard(this, name, sub, col, new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(GateActivity.this, EditActivity.class);
                i.putExtra("path", "/gate");
                i.putExtra("spec", spec);
                i.putExtra("title", "Gate: " + spec.substring(5));
                startActivity(i);
            }
        }), A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
    }

    void render(JSONObject o) {
        LinearLayout list = scr.list;
        list.removeAllViews();
        if (o == null) {
            TextView t = A.text(this, "The key gate config is not in Firebase yet.\n\nTap the button to create it with the default settings. After that you can edit every text, server and colour here (or as JSON).", 14, A.SUB, false);
            t.setLineSpacing(0, 1.15f);
            list.addView(t, A.lp(this, A.MATCH, A.WRAP, 2, 14, 2, 0));
            TextView mk = A.btn(this, "Create default gate config", A.OK);
            mk.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    createDefault();
                }
            });
            list.addView(mk, A.lp(this, A.MATCH, A.WRAP, 0, 20, 0, 0));
            return;
        }

        // quick switch: key gate on / off
        boolean on = o.optBoolean("gate_enabled", true);
        final TextView tg = A.text(this, on ? "ON" : "OFF", 13, 0xFFFFFFFF, true);
        tg.setTag(Boolean.valueOf(on));
        tg.setGravity(Gravity.CENTER);
        tg.setPadding(A.dp(this, 16), A.dp(this, 6), A.dp(this, 16), A.dp(this, 6));
        tg.setBackground(A.box(this, on ? A.OK : 0xFF4A5278, 0, 14));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(A.dp(this, 14), A.dp(this, 14), A.dp(this, 14), A.dp(this, 14));
        row.setBackground(A.box(this, A.CARD, A.STROKE, 20));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(A.text(this, "Key gate", 16, A.TXT, true));
        tx.addView(A.text(this, "OFF = everyone opens the app without a key", 12, A.SUB, false), A.lp(this, A.WRAP, A.WRAP, 0, 2, 0, 0));
        row.addView(tx, new LinearLayout.LayoutParams(0, A.WRAP, 1f));
        row.addView(tg);
        tg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final boolean now = !((Boolean) tg.getTag()).booleanValue();
                scr.busy(true);
                Api.async(GateActivity.this, "PUT", "/gate/gate_enabled", now ? "true" : "false", new Api.CB() {
                    public void done(String r, String e) {
                        if (isFinishing()) return;
                        scr.busy(false);
                        if (e != null) {
                            A.fail(GateActivity.this, e);
                            return;
                        }
                        tg.setTag(Boolean.valueOf(now));
                        tg.setText(now ? "ON" : "OFF");
                        tg.setBackground(A.box(GateActivity.this, now ? A.OK : 0xFF4A5278, 0, 14));
                    }
                });
            }
        });
        A.press(tg);
        list.addView(row, A.lp(this, A.MATCH, A.WRAP, 0, 8, 0, 0));

        list.addView(A.section(this, "Settings"), A.lp(this, A.WRAP, A.WRAP, 2, 22, 0, 0));
        group(list, "General", "Validity, wait time, key prefix, links", 0xFF22C55E, "gate_general");
        group(list, "Servers", "Link shortener API + token", 0xFFFF6FB5, "gate_servers");
        group(list, "Page texts", "Titles, buttons, how-to steps, footer", 0xFF29B6F6, "gate_texts");
        group(list, "Messages", "Toasts and error messages", 0xFFF59E0B, "gate_msgs");
        group(list, "Colours", "Button and icon colours", 0xFF7C4DFF, "gate_colors");
        group(list, "Social links", "Telegram, YouTube, WhatsApp, Instagram", 0xFF1DB8A6, "gate_social");
        group(list, "Update date", "Force-update date and message", 0xFFEF4444, "gate_update");

        list.addView(A.section(this, "Advanced"), A.lp(this, A.WRAP, A.WRAP, 2, 22, 0, 0));
        list.addView(A.menuCard(this, "Edit everything as JSON", "The full config as text, saved to Firebase", A.ACC, new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(GateActivity.this, RawJsonActivity.class);
                i.putExtra("path", "/gate");
                i.putExtra("title", "Gate");
                startActivity(i);
            }
        }), A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
        list.addView(A.menuCard(this, "Reset to default", "Replace the config with the built-in default", A.ERR, new View.OnClickListener() {
            public void onClick(View v) {
                A.confirm(GateActivity.this, "Reset the key gate?", "All gate settings in Firebase will be replaced by the default config.", "Reset", new Runnable() {
                    public void run() {
                        createDefault();
                    }
                });
            }
        }), A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
    }
}
