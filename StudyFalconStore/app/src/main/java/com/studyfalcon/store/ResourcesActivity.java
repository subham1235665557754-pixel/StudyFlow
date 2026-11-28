package com.studyfalcon.store;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

// Study resources (notes, PDFs, videos) added by the admin (Admin app > Study Hub > Resources).
// Firebase: /resources/<id> = {title, url, subject, desc, order, show}
public class ResourcesActivity extends Activity {

    LinearLayout list;
    List<JSONObject> items = new ArrayList<JSONObject>();
    String subject = ""; // "" = all

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        list = SH.screen(this, "Resources");
        load(Store.sp(this).getString("st_res_cache", ""));
        render();
        if (Net.configured()) {
            Net.async("GET", "/resources", null, new Net.Callback() {
                public void done(String r, String e) {
                    if (isFinishing()) return;
                    if (e == null && r != null) {
                        Store.sp(ResourcesActivity.this).edit().putString("st_res_cache", r).apply();
                        load(r);
                        render();
                    }
                }
            });
        }
    }

    private void load(String json) {
        items = new ArrayList<JSONObject>();
        try {
            Object v = new org.json.JSONTokener(json == null ? "" : json).nextValue();
            if (v instanceof JSONObject) {
                JSONObject o = (JSONObject) v;
                Iterator<String> it = o.keys();
                while (it.hasNext()) {
                    JSONObject r = o.optJSONObject(it.next());
                    if (r != null) items.add(r);
                }
            } else if (v instanceof JSONArray) {
                JSONArray a = (JSONArray) v;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject r = a.optJSONObject(i);
                    if (r != null) items.add(r);
                }
            }
        } catch (Exception ignore) {
        }
        // hidden ones out, then sort by "order"
        for (int i = items.size() - 1; i >= 0; i--) {
            JSONObject r = items.get(i);
            if (!r.optBoolean("show", true) || r.optString("url").length() == 0) items.remove(i);
        }
        Collections.sort(items, new Comparator<JSONObject>() {
            public int compare(JSONObject a, JSONObject b) {
                long x = a.optLong("order", 999), y = b.optLong("order", 999);
                return x == y ? 0 : (x < y ? -1 : 1);
            }
        });
    }

    private TextView chip(final String label, final String value) {
        boolean on = subject.equals(value);
        TextView c = UI.text(this, label, 13, on ? UI.onColor(SH.C_RES) : UI.WHITE, true);
        c.setGravity(Gravity.CENTER);
        c.setBackground(UI.box(this, on ? SH.C_RES : UI.CARD, on ? 0 : UI.STROKE, 16));
        c.setPadding(UI.dp(this, 14), UI.dp(this, 7), UI.dp(this, 14), UI.dp(this, 7));
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                subject = value;
                render();
            }
        });
        UI.press(c);
        return c;
    }

    private void render() {
        list.removeAllViews();
        if (items.isEmpty()) {
            SH.empty(list, "No resources yet.\nCheck back soon.");
            return;
        }

        // subject filter chips (only when there is more than one subject)
        List<String> subs = new ArrayList<String>();
        for (JSONObject o : items) {
            String s = o.optString("subject").trim();
            if (s.length() > 0 && !subs.contains(s)) subs.add(s);
        }
        if (subs.size() > 1) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(this);
            row.addView(chip("All", ""), UI.lp(this, SH.WRAP, SH.WRAP, 0, 0, 8, 0));
            for (String s : subs) row.addView(chip(s, s), UI.lp(this, SH.WRAP, SH.WRAP, 0, 0, 8, 0));
            hs.addView(row);
            SH.add(list, hs, 4);
        } else {
            subject = "";
        }

        int n = 0;
        for (int i = 0; i < items.size(); i++) {
            final JSONObject o = items.get(i);
            if (subject.length() > 0 && !subject.equals(o.optString("subject").trim())) continue;
            LinearLayout c = SH.card(this, SH.C_RES);
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(UI.text(this, o.optString("title", "Untitled"), 16, UI.WHITE, true), new LinearLayout.LayoutParams(0, SH.WRAP, 1f));
            String sub = o.optString("subject");
            if (sub.length() > 0) {
                TextView s = UI.text(this, sub, 11, SH.C_RES, true);
                s.setBackground(UI.box(this, UI.mix(SH.C_RES, UI.CARD, 16), 0, 8));
                s.setPadding(UI.dp(this, 8), UI.dp(this, 2), UI.dp(this, 8), UI.dp(this, 2));
                top.addView(s);
            }
            c.addView(top);
            String d = o.optString("desc");
            if (d.length() > 0) {
                TextView dt = UI.text(this, d, 13, UI.SUB, false);
                dt.setMaxLines(3);
                dt.setEllipsize(TextUtils.TruncateAt.END);
                c.addView(dt, UI.lp(this, SH.WRAP, SH.WRAP, 0, 5, 0, 0));
            }
            final String link = Store.dec(o.optString("url"));
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Intent w = Router.intent(ResourcesActivity.this, link, o.optString("title", "Resource"));
                    if (w != null) startActivity(w);
                }
            });
            UI.press(c);
            SH.add(list, c, n == 0 ? 12 : 10);
            n++;
        }
        if (n == 0) SH.empty(list, "Nothing in this subject yet.");
    }
}
