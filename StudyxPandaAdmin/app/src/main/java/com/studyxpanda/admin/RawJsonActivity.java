package com.studyxpanda.admin;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

// Edit any node as plain JSON text and save it straight to Firebase (no Pastebin)
public class RawJsonActivity extends Activity {

    String path;
    EditText et;
    A.Scr scr;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        path = in.getStringExtra("path");
        String t = in.getStringExtra("title");
        scr = A.screen(this, (t == null ? "JSON" : t + " JSON"), "Format", new View.OnClickListener() {
            public void onClick(View v) {
                format();
            }
        });
        LinearLayout list = scr.list;
        list.addView(A.text(this, "Firebase path: " + (path.length() == 0 ? "/" : path), 12, A.SUB, false));
        et = A.field(this, "{ }", true);
        et.setTypeface(Typeface.MONOSPACE);
        et.setTextSize(13);
        et.setMinLines(14);
        et.setHorizontallyScrolling(false);
        list.addView(et, A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
        TextView save = A.btn(this, "Save to Firebase", A.OK);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                save();
            }
        });
        list.addView(save, A.lp(this, A.MATCH, A.WRAP, 0, 18, 0, 0));
        TextView copy = A.btn(this, "Copy JSON", A.ACC);
        copy.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                A.copy(RawJsonActivity.this, et.getText().toString());
            }
        });
        list.addView(copy, A.lp(this, A.MATCH, A.WRAP, 0, 10, 0, 0));
        load();
    }

    void load() {
        scr.busy(true);
        Api.async(this, "GET", path, null, new Api.CB() {
            public void done(String r, String e) {
                if (isFinishing()) return;
                scr.busy(false);
                if (e != null) {
                    A.fail(RawJsonActivity.this, e);
                    return;
                }
                try {
                    Object v = new JSONTokener(r == null ? "null" : r).nextValue();
                    if (v instanceof JSONObject) et.setText(((JSONObject) v).toString(2));
                    else if (v instanceof JSONArray) et.setText(((JSONArray) v).toString(2));
                    else et.setText("{\n}");
                } catch (Exception ex) {
                    et.setText(r == null ? "" : r);
                }
            }
        });
    }

    // returns the parsed value, or null (with a toast) if the text is not valid JSON
    Object parse() {
        String s = et.getText().toString().trim();
        try {
            Object v = new JSONTokener(s).nextValue();
            if (!(v instanceof JSONObject) && !(v instanceof JSONArray)) throw new Exception("not an object");
            return v;
        } catch (Exception e) {
            A.toast(this, "Not valid JSON: " + e.getMessage());
            return null;
        }
    }

    void format() {
        Object v = parse();
        if (v == null) return;
        try {
            et.setText(v instanceof JSONObject ? ((JSONObject) v).toString(2) : ((JSONArray) v).toString(2));
        } catch (Exception e) {
            A.toast(this, "Could not format");
        }
    }

    void save() {
        final Object v = parse();
        if (v == null) return;
        Runnable go = new Runnable() {
            public void run() {
                scr.busy(true);
                Api.async(RawJsonActivity.this, "PUT", path, v.toString(), new Api.CB() {
                    public void done(String r, String e) {
                        if (isFinishing()) return;
                        scr.busy(false);
                        if (e != null) {
                            A.fail(RawJsonActivity.this, e);
                            return;
                        }
                        A.toast(RawJsonActivity.this, "Saved to Firebase");
                        finish();
                    }
                });
            }
        };
        if (path.length() == 0 || path.equals("/")) A.confirm(this, "Replace the whole database?", "Everything in Firebase will be replaced by this JSON.", "Replace", go);
        else go.run();
    }
}
