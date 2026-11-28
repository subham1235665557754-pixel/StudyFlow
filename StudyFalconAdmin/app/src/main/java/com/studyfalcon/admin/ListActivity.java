package com.studyfalcon.admin;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

// A list of items under one Firebase node (apps, slides, notices, menu, tiles, resources) with add / edit / delete
public class ListActivity extends Activity {

    static class Row {
        String id;
        JSONObject o;
        long sort;
    }

    String path, specName, titleKey, subKeys, prefix, title, sortKey;
    boolean newestFirst;
    A.Scr scr;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        path = in.getStringExtra("path");
        specName = in.getStringExtra("spec");
        titleKey = in.getStringExtra("titleKey");
        subKeys = in.getStringExtra("subKeys");
        prefix = in.getStringExtra("prefix");
        title = in.getStringExtra("title");
        sortKey = in.getStringExtra("sortKey");
        newestFirst = in.getBooleanExtra("newestFirst", false);
        scr = A.screen(this, title, "+ Add", new View.OnClickListener() {
            public void onClick(View v) {
                addNew();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    long maxSort = 0;

    void load() {
        scr.busy(true);
        Api.async(this, "GET", path, null, new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                scr.busy(false);
                if (e != null) {
                    A.fail(ListActivity.this, e);
                    return;
                }
                render(r);
            }
        });
    }

    void render(String json) {
        List<Row> rows = new ArrayList<Row>();
        try {
            Object v = new org.json.JSONTokener(json == null ? "" : json).nextValue();
            if (v instanceof JSONObject) {
                JSONObject o = (JSONObject) v;
                Iterator<String> it = o.keys();
                while (it.hasNext()) {
                    String id = it.next();
                    JSONObject x = o.optJSONObject(id);
                    if (x == null) continue;
                    Row r = new Row();
                    r.id = id;
                    r.o = x;
                    rows.add(r);
                }
            } else if (v instanceof JSONArray) {
                JSONArray a = (JSONArray) v;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject x = a.optJSONObject(i);
                    if (x == null) continue;
                    Row r = new Row();
                    r.id = String.valueOf(i);
                    r.o = x;
                    rows.add(r);
                }
            }
        } catch (Exception ignore) {
        }
        maxSort = 0;
        for (Row r : rows) {
            r.sort = r.o.optLong(sortKey, 999);
            if (!newestFirst && r.sort < 900 && r.sort > maxSort) maxSort = r.sort;
        }
        final boolean desc = newestFirst;
        Collections.sort(rows, new Comparator<Row>() {
            public int compare(Row a, Row b) {
                if (a.sort == b.sort) return 0;
                if (desc) return a.sort < b.sort ? 1 : -1;
                return a.sort < b.sort ? -1 : 1;
            }
        });

        LinearLayout list = scr.list;
        list.removeAllViews();
        if (rows.isEmpty()) {
            TextView t = A.text(this, "Nothing here yet.\nTap \"+ Add\" to create the first one.", 15, A.SUB, false);
            t.setGravity(Gravity.CENTER);
            list.addView(t, A.lp(this, A.MATCH, A.WRAP, 20, 60, 20, 0));
            return;
        }
        for (final Row r : rows) {
            String t = r.o.optString(titleKey, "");
            if (t.length() == 0) t = r.id;
            int col = A.ACC;
            try {
                String c = r.o.optString("color", "");
                if (c.length() > 0) col = android.graphics.Color.parseColor(c.startsWith("#") ? c : "#" + c);
            } catch (Exception e) {
                col = A.ACC;
            }
            String sub = "";
            if (subKeys != null) {
                for (String k : subKeys.split(",")) {
                    String s = r.o.optString(k.trim(), "").trim();
                    if (s.length() == 0) continue;
                    if (k.trim().equals("link") || k.trim().equals("url")) continue;
                    sub += (sub.length() > 0 ? "  \u2022  " : "") + s;
                }
            }
            if (r.o.has("show") && !r.o.optBoolean("show", true)) sub = "HIDDEN" + (sub.length() > 0 ? "  \u2022  " + sub : "");
            if (r.o.optBoolean("featured", false)) sub = "\u2605 HOT" + (sub.length() > 0 ? "  \u2022  " + sub : "");

            LinearLayout card = A.menuCard(this, t, sub, col, new View.OnClickListener() {
                public void onClick(View v) {
                    edit(r.id);
                }
            });
            // menuCard shows the first letter in a coloured tile; keep long titles on one line
            list.addView(card, A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
        }
    }

    void edit(String id) {
        Intent i = new Intent(this, EditActivity.class);
        i.putExtra("path", path + "/" + id);
        i.putExtra("spec", specName);
        i.putExtra("title", title);
        i.putExtra("deletable", true);
        startActivity(i);
    }

    void addNew() {
        Intent i = new Intent(this, EditActivity.class);
        i.putExtra("path", path + "/" + prefix + Long.toString(System.currentTimeMillis(), 36));
        i.putExtra("spec", specName);
        i.putExtra("title", "New " + title);
        i.putExtra("isNew", true);
        i.putExtra("defaults", Spec.defaults(specName, maxSort + 1));
        startActivity(i);
    }
}
