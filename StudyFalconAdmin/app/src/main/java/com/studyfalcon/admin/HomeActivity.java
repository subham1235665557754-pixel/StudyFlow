package com.studyfalcon.admin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

// Dashboard: quick switches + every section of the store that the admin can control
public class HomeActivity extends Activity {

    A.Scr scr;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        scr = A.screen(this, "Admin", null, null);
        build();
    }

    void list(final String path, final String title, final String spec, final String titleKey, final String subKeys, final String prefix, final String sortKey, final boolean newest) {
        Intent i = new Intent(this, ListActivity.class);
        i.putExtra("path", path);
        i.putExtra("title", title);
        i.putExtra("spec", spec);
        i.putExtra("titleKey", titleKey);
        i.putExtra("subKeys", subKeys);
        i.putExtra("prefix", prefix);
        i.putExtra("sortKey", sortKey);
        i.putExtra("newestFirst", newest);
        startActivity(i);
    }

    void form(String path, String title, String spec) {
        Intent i = new Intent(this, EditActivity.class);
        i.putExtra("path", path);
        i.putExtra("title", title);
        i.putExtra("spec", spec);
        startActivity(i);
    }

    void card(LinearLayout l, String name, String sub, int col, View.OnClickListener c) {
        l.addView(A.menuCard(this, name, sub, col, c), A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
    }

    void head(LinearLayout l, String s) {
        l.addView(A.section(this, s), A.lp(this, A.WRAP, A.WRAP, 2, 24, 0, 0));
    }

    // ON/OFF row that reads and writes one value in Firebase directly
    void quick(LinearLayout l, String name, String sub, final String path, boolean def) {
        final boolean[] state = {def};
        final TextView tg = A.text(this, "...", 13, 0xFFFFFFFF, true);
        tg.setGravity(Gravity.CENTER);
        tg.setPadding(A.dp(this, 16), A.dp(this, 6), A.dp(this, 16), A.dp(this, 6));
        tg.setBackground(A.box(this, 0xFF4A5278, 0, 14));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(A.dp(this, 14), A.dp(this, 14), A.dp(this, 14), A.dp(this, 14));
        row.setBackground(A.box(this, A.CARD, A.STROKE, 20));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(A.text(this, name, 16, A.TXT, true));
        tx.addView(A.text(this, sub, 12, A.SUB, false), A.lp(this, A.WRAP, A.WRAP, 0, 2, 0, 0));
        row.addView(tx, new LinearLayout.LayoutParams(0, A.WRAP, 1f));
        row.addView(tg);
        l.addView(row, A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
        A.press(tg);

        final Runnable paint = new Runnable() {
            public void run() {
                tg.setText(state[0] ? "ON" : "OFF");
                tg.setBackground(A.box(HomeActivity.this, state[0] ? A.OK : 0xFF4A5278, 0, 14));
            }
        };
        Api.async(this, "GET", path, null, new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                if (e != null) {
                    A.fail(HomeActivity.this, e);
                    return;
                }
                if (r != null && r.trim().equals("true")) state[0] = true;
                else if (r != null && r.trim().equals("false")) state[0] = false;
                paint.run();
            }
        });
        final String p = path;
        tg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final boolean now = !state[0];
                scr.busy(true);
                Api.async(HomeActivity.this, "PUT", p, now ? "true" : "false", new Api.CB() {
                    public void done(String r, String e) {
                        if (isFinishing()) return;
                        scr.busy(false);
                        if (e != null) {
                            A.fail(HomeActivity.this, e);
                            return;
                        }
                        state[0] = now;
                        paint.run();
                    }
                });
            }
        });
    }

    void build() {
        LinearLayout l = scr.list;
        TextView who = A.text(this, "Signed in as " + Api.email, 12, A.SUB, false);
        l.addView(who, A.lp(this, A.WRAP, A.WRAP, 2, 2, 0, 0));

        head(l, "Quick switches");
        quick(l, "Maintenance mode", "Users see a maintenance screen", "/config/maintenance", false);
        quick(l, "Force update", "Users must update to continue", "/config/forceUpdate", false);

        head(l, "Store");
        card(l, "Apps", "Add, edit, hide the description, servers", 0xFF8C93FF, new View.OnClickListener() {
            public void onClick(View v) {
                list("/apps", "Apps", "app", "name", "version,size", "app", "order", false);
            }
        });
        card(l, "Slider", "Banners on the home screen", 0xFFFF6FB5, new View.OnClickListener() {
            public void onClick(View v) {
                list("/slides", "Slider", "slide", "title", "", "s", "order", false);
            }
        });
        card(l, "Notices", "Announcements and notifications", 0xFFF59E0B, new View.OnClickListener() {
            public void onClick(View v) {
                list("/announcements", "Notices", "notice", "title", "priority", "a", "time", true);
            }
        });
        card(l, "Side menu", "Extra links in the home side bar", 0xFF29B6F6, new View.OnClickListener() {
            public void onClick(View v) {
                list("/menu", "Side menu", "menu", "title", "", "m", "order", false);
            }
        });
        card(l, "Store settings", "Name, logo, social links, update screen", 0xFF22C55E, new View.OnClickListener() {
            public void onClick(View v) {
                form("/config", "Store settings", "config");
            }
        });

        head(l, "Key gate");
        card(l, "Key gate", "Full config in Firebase (no Pastebin)", 0xFFEF4444, new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, GateActivity.class));
            }
        });

        head(l, "Study Hub");
        card(l, "Hub settings", "Title, tip message, hide built-in tools", 0xFF7C4DFF, new View.OnClickListener() {
            public void onClick(View v) {
                form("/studyhub", "Hub settings", "hub");
            }
        });
        card(l, "Hub tiles", "Add your own tiles (PYQs, tests, any link)", 0xFFFF6FB5, new View.OnClickListener() {
            public void onClick(View v) {
                list("/hubtiles", "Hub tiles", "tile", "title", "sub", "t", "order", false);
            }
        });
        card(l, "Resources", "Notes, PDFs, videos by subject", 0xFF1DB8A6, new View.OnClickListener() {
            public void onClick(View v) {
                list("/resources", "Resources", "resource", "title", "subject", "r", "order", false);
            }
        });

        head(l, "Account and tools");
        card(l, "Edit any node (JSON)", "Open any Firebase path as text", A.ACC, new View.OnClickListener() {
            public void onClick(View v) {
                askPath();
            }
        });
        card(l, "Firebase rules", "Rules text with your email filled in", 0xFFFFC107, new View.OnClickListener() {
            public void onClick(View v) {
                showRules();
            }
        });
        card(l, "Sign out", Api.email, 0xFF9AA3C7, new View.OnClickListener() {
            public void onClick(View v) {
                Api.logout(HomeActivity.this);
                Intent i = new Intent(HomeActivity.this, LoginActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                finish();
            }
        });
    }

    void askPath() {
        final EditText et = A.field(this, "/config", false);
        et.setText("/config");
        et.setTextColor(0xFF000000);
        et.setBackground(null);
        new AlertDialog.Builder(this).setTitle("Firebase path").setView(et)
                .setPositiveButton("Open", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String p = et.getText().toString().trim();
                        if (p.length() > 0 && !p.startsWith("/")) p = "/" + p;
                        if (p.equals("/")) p = "";
                        Intent i = new Intent(HomeActivity.this, RawJsonActivity.class);
                        i.putExtra("path", p);
                        i.putExtra("title", p.length() == 0 ? "Database" : p);
                        startActivity(i);
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    void showRules() {
        final String rules = "{\n  \"rules\": {\n    \".read\": true,\n    \".write\": \"auth != null && auth.token.email == '" + Api.email + "'\"\n  }\n}";
        TextView t = A.text(this, rules, 12, 0xFF000000, false);
        t.setTypeface(Typeface.MONOSPACE);
        t.setPadding(A.dp(this, 20), A.dp(this, 10), A.dp(this, 20), A.dp(this, 0));
        new AlertDialog.Builder(this).setTitle("Firebase rules")
                .setMessage("Firebase console > Realtime Database > Rules > paste > Publish.\nEveryone can read, only your admin login can write.")
                .setView(t)
                .setPositiveButton("Copy", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        A.copy(HomeActivity.this, rules);
                    }
                }).setNegativeButton("Close", null).show();
    }
}
