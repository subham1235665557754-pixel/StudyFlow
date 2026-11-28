package com.studyfalcon.admin;

import org.json.JSONObject;

// Read / write values by dotted key: "theme.activate_btn" = o.theme.activate_btn
final class Json {

    static Object get(JSONObject o, String key) {
        String[] p = key.split("\\.");
        Object cur = o;
        for (int i = 0; i < p.length; i++) {
            if (!(cur instanceof JSONObject)) return null;
            cur = ((JSONObject) cur).opt(p[i]);
            if (cur == null) return null;
        }
        return cur == JSONObject.NULL ? null : cur;
    }

    static void set(JSONObject o, String key, Object v) throws Exception {
        String[] p = key.split("\\.");
        JSONObject cur = o;
        for (int i = 0; i < p.length - 1; i++) {
            JSONObject n = cur.optJSONObject(p[i]);
            if (n == null) {
                n = new JSONObject();
                cur.put(p[i], n);
            }
            cur = n;
        }
        cur.put(p[p.length - 1], v);
    }

    static void remove(JSONObject o, String key) {
        String[] p = key.split("\\.");
        JSONObject cur = o;
        for (int i = 0; i < p.length - 1; i++) {
            cur = cur.optJSONObject(p[i]);
            if (cur == null) return;
        }
        cur.remove(p[p.length - 1]);
    }

    static boolean has(JSONObject o, String key) {
        return get(o, key) != null;
    }
}
