package com.studyfalcon.admin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

// One form for every kind of item. The fields come from Spec.of(spec); values are read from / written to Firebase.
public class EditActivity extends Activity {

    String path, specName, title;
    boolean isNew, deletable;
    JSONObject obj = new JSONObject();
    Spec.F[] fields;
    EditText[] ets;
    boolean[] bools;
    String[] sels;
    TextView[] toggles;
    A.Scr scr;
    boolean built = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        path = in.getStringExtra("path");
        specName = in.getStringExtra("spec");
        title = in.getStringExtra("title");
        isNew = in.getBooleanExtra("isNew", false);
        deletable = in.getBooleanExtra("deletable", false);
        fields = Spec.of(specName);
        scr = A.screen(this, title == null ? "Edit" : title, isNew ? null : "JSON", new View.OnClickListener() {
            public void onClick(View v) {
                Intent r = new Intent(EditActivity.this, RawJsonActivity.class);
                r.putExtra("path", path);
                r.putExtra("title", title);
                startActivity(r);
            }
        });
        if (isNew) {
            try {
                obj = new JSONObject(in.hasExtra("defaults") ? in.getStringExtra("defaults") : "{}");
            } catch (Exception e) {
                obj = new JSONObject();
            }
            build();
        } else {
            load();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // coming back from the raw JSON editor: reload so the form shows the newest data
        if (built && !isNew) {
            built = false;
            load();
        }
    }

    void load() {
        scr.busy(true);
        Api.async(this, "GET", path, null, new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                scr.busy(false);
                if (e != null) {
                    A.fail(EditActivity.this, e);
                    return;
                }
                try {
                    obj = (r == null || r.trim().length() < 3 || r.trim().equals("null")) ? new JSONObject() : new JSONObject(r);
                } catch (Exception ex) {
                    obj = new JSONObject();
                }
                build();
            }
        });
    }

    // text shown in the box for a field
    String initial(Spec.F f) {
        Object v = Json.get(obj, f.key);
        if (v == null) return "";
        try {
            switch (f.type) {
                case Spec.LINK:
                    return Api.dec(String.valueOf(v));
                case Spec.NUM:
                    if (v instanceof Double) {
                        double d = ((Double) v).doubleValue();
                        if (d == Math.floor(d)) return String.valueOf((long) d);
                    }
                    return String.valueOf(v);
                case Spec.LINES: {
                    StringBuilder sb = new StringBuilder();
                    if (v instanceof JSONArray) {
                        JSONArray a = (JSONArray) v;
                        for (int i = 0; i < a.length(); i++) sb.append(i > 0 ? "\n" : "").append(a.optString(i));
                    }
                    return sb.toString();
                }
                case Spec.SERVERS: {
                    StringBuilder sb = new StringBuilder();
                    if (v instanceof JSONArray) {
                        JSONArray a = (JSONArray) v;
                        for (int i = 0; i < a.length(); i++) {
                            JSONObject o = a.optJSONObject(i);
                            if (o == null) continue;
                            if (sb.length() > 0) sb.append("\n");
                            sb.append(o.optString("name")).append(" | ").append(Api.dec(o.optString("url")));
                        }
                    }
                    return sb.toString();
                }
                case Spec.GSERVERS: {
                    StringBuilder sb = new StringBuilder();
                    if (v instanceof JSONArray) {
                        JSONArray a = (JSONArray) v;
                        for (int i = 0; i < a.length(); i++) {
                            JSONObject o = a.optJSONObject(i);
                            if (o == null) continue;
                            if (sb.length() > 0) sb.append("\n");
                            String tokOut = o.optBoolean("direct", false) ? "DIRECT" : o.optString("token");
                            sb.append(o.optString("name")).append(" | ").append(o.optString("api")).append(" | ")
                                    .append(tokOut).append(" | ").append(o.optString("json_key", "shortenedUrl"));
                        }
                    }
                    return sb.toString();
                }
                default:
                    return String.valueOf(v);
            }
        } catch (Exception e) {
            return "";
        }
    }

    void build() {
        built = true;
        LinearLayout list = scr.list;
        list.removeAllViews();
        int n = fields.length;
        ets = new EditText[n];
        bools = new boolean[n];
        sels = new String[n];
        toggles = new TextView[n];

        for (int i = 0; i < n; i++) {
            final int idx = i;
            final Spec.F f = fields[i];
            if (f.type == Spec.SECTION) {
                list.addView(A.section(this, f.label), A.lp(this, A.WRAP, A.WRAP, 2, 20, 0, 0));
                continue;
            }
            if (f.type == Spec.BOOL) {
                Object v = Json.get(obj, f.key);
                bools[i] = v instanceof Boolean ? ((Boolean) v).booleanValue() : f.defBool;
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(A.dp(this, 14), A.dp(this, 12), A.dp(this, 14), A.dp(this, 12));
                row.setBackground(A.box(this, A.CARD2, A.STROKE, 14));
                TextView lb = A.text(this, f.label, 14, A.TXT, true);
                row.addView(lb, new LinearLayout.LayoutParams(0, A.WRAP, 1f));
                final TextView tg = A.text(this, "", 13, 0xFFFFFFFF, true);
                tg.setGravity(Gravity.CENTER);
                tg.setPadding(A.dp(this, 16), A.dp(this, 6), A.dp(this, 16), A.dp(this, 6));
                toggles[i] = tg;
                paintToggle(i);
                tg.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        bools[idx] = !bools[idx];
                        paintToggle(idx);
                    }
                });
                row.addView(tg);
                list.addView(row, A.lp(this, A.MATCH, A.WRAP, 0, 14, 0, 0));
                continue;
            }
            list.addView(A.label(this, f.label + (f.required ? " *" : "")), A.lp(this, A.WRAP, A.WRAP, 2, 14, 0, 5));
            if (f.type == Spec.SELECT) {
                String cur = initial(f);
                sels[i] = cur.length() > 0 ? cur : (f.opts.length > 0 ? f.opts[0] : "");
                final TextView sv = A.text(this, sels[i] + "   \u25BE", 15, A.TXT, false);
                sv.setBackground(A.box(this, A.CARD2, A.STROKE, 14));
                sv.setPadding(A.dp(this, 14), A.dp(this, 13), A.dp(this, 14), A.dp(this, 13));
                sv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        new AlertDialog.Builder(EditActivity.this).setTitle(f.label).setItems(f.opts, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int which) {
                                sels[idx] = f.opts[which];
                                sv.setText(sels[idx] + "   \u25BE");
                            }
                        }).show();
                    }
                });
                list.addView(sv, A.lp(this, A.MATCH, A.WRAP, 0, 0, 0, 0));
            } else {
                boolean multi = f.type == Spec.MULTI || f.type == Spec.LINES || f.type == Spec.SERVERS || f.type == Spec.GSERVERS;
                EditText et = A.field(this, f.hint.length() > 0 ? f.hint : f.label, multi);
                if (f.type == Spec.SERVERS || f.type == Spec.GSERVERS) et.setMinLines(4);
                if (f.type == Spec.NUM) et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                et.setText(initial(f));
                ets[i] = et;
                list.addView(et, A.lp(this, A.MATCH, A.WRAP, 0, 0, 0, 0));
            }
        }

        TextView save = A.btn(this, isNew ? "Add" : "Save changes", A.OK);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                save();
            }
        });
        list.addView(save, A.lp(this, A.MATCH, A.WRAP, 0, 26, 0, 0));
        if (deletable && !isNew) {
            TextView del = A.btn(this, "Delete", A.ERR);
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    A.confirm(EditActivity.this, "Delete?", "This cannot be undone.", "Delete", new Runnable() {
                        public void run() {
                            delete();
                        }
                    });
                }
            });
            list.addView(del, A.lp(this, A.MATCH, A.WRAP, 0, 12, 0, 0));
        }
    }

    void paintToggle(int i) {
        TextView t = toggles[i];
        t.setText(bools[i] ? "ON" : "OFF");
        t.setBackground(A.box(this, bools[i] ? A.OK : 0xFF4A5278, 0, 14));
    }

    // reads the form back into a copy of the existing object (fields we do not show stay untouched)
    JSONObject collect() throws Exception {
        JSONObject out = new JSONObject(obj.toString());
        boolean resend = false;
        for (int i = 0; i < fields.length; i++) {
            Spec.F f = fields[i];
            if (f.type == Spec.SECTION) continue;
            if (f.type == Spec.BOOL) {
                if (f.key.equals("_resend")) resend = bools[i];
                else Json.set(out, f.key, bools[i]);
                continue;
            }
            if (f.type == Spec.SELECT) {
                Json.set(out, f.key, sels[i]);
                continue;
            }
            String t = ets[i].getText().toString().trim();
            if (f.required && t.length() == 0) throw new Exception(f.label + " is required");
            boolean existed = Json.has(obj, f.key);
            switch (f.type) {
                case Spec.NUM: {
                    if (t.length() == 0) {
                        Json.remove(out, f.key);
                        break;
                    }
                    double d;
                    try {
                        d = Double.parseDouble(t);
                    } catch (Exception e) {
                        throw new Exception(f.label + ": enter a number");
                    }
                    if (d == Math.floor(d) && Math.abs(d) < 1e12) Json.set(out, f.key, Long.valueOf((long) d));
                    else Json.set(out, f.key, Double.valueOf(d));
                    break;
                }
                case Spec.LINK:
                    if (t.length() > 0 || existed) Json.set(out, f.key, Api.enc(t));
                    break;
                case Spec.LINES: {
                    JSONArray a = new JSONArray();
                    for (String ln : t.split("\n")) if (ln.trim().length() > 0) a.put(ln.trim());
                    if (a.length() > 0) Json.set(out, f.key, a);
                    else Json.remove(out, f.key);
                    break;
                }
                case Spec.SERVERS: {
                    JSONArray a = new JSONArray();
                    for (String ln : t.split("\n")) {
                        ln = ln.trim();
                        if (ln.length() == 0) continue;
                        String[] p = ln.split("\\|", 2);
                        JSONObject s = new JSONObject();
                        String nm = p.length > 1 ? p[0].trim() : "";
                        String u = (p.length > 1 ? p[1] : p[0]).trim();
                        if (u.length() == 0) continue;
                        s.put("name", nm.length() > 0 ? nm : "Server " + (a.length() + 1));
                        s.put("url", Api.enc(u));
                        a.put(s);
                    }
                    if (a.length() > 0) Json.set(out, f.key, a);
                    else Json.remove(out, f.key);
                    break;
                }
                case Spec.GSERVERS: {
                    JSONArray a = new JSONArray();
                    for (String ln : t.split("\n")) {
                        ln = ln.trim();
                        if (ln.length() == 0) continue;
                        String[] p = ln.split("\\|");
                        if (p.length < 3) throw new Exception("Server line needs:  Name | API url | API token  (or  Name | Link | DIRECT )");
                        JSONObject s = new JSONObject();
                        boolean direct = p[2].trim().equalsIgnoreCase("DIRECT");
                        s.put("name", p[0].trim());
                        s.put("api", p[1].trim());
                        s.put("token", direct ? "" : p[2].trim());
                        s.put("direct", direct);
                        s.put("json_key", p.length > 3 && p[3].trim().length() > 0 ? p[3].trim() : "shortenedUrl");
                        a.put(s);
                    }
                    if (a.length() > 0) Json.set(out, f.key, a);
                    else Json.remove(out, f.key);
                    break;
                }
                default:
                    if (t.length() > 0 || existed) Json.set(out, f.key, t);
            }
        }
        // app: when extra servers are filled in, the first one is the main link
        if (specName.equals("app")) {
            JSONArray sv = out.optJSONArray("servers");
            if (sv != null && sv.length() > 0) out.put("url", sv.getJSONObject(0).optString("url"));
        }
        // notices: the time decides "new" for notifications
        if (specName.equals("notice") && (isNew || resend || !out.has("time"))) out.put("time", System.currentTimeMillis());
        return out;
    }

    void save() {
        final JSONObject out;
        try {
            out = collect();
        } catch (Exception e) {
            A.toast(this, String.valueOf(e.getMessage()));
            return;
        }
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (getCurrentFocus() != null) im.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        scr.busy(true);
        Api.async(this, "PUT", path, out.toString(), new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                scr.busy(false);
                if (e != null) {
                    A.fail(EditActivity.this, e);
                    return;
                }
                A.toast(EditActivity.this, "Saved");
                finish();
            }
        });
    }

    void delete() {
        scr.busy(true);
        Api.async(this, "DELETE", path, null, new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                scr.busy(false);
                if (e != null) {
                    A.fail(EditActivity.this, e);
                    return;
                }
                A.toast(EditActivity.this, "Deleted");
                finish();
            }
        });
    }
}
