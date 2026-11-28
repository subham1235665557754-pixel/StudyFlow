package com.studyxpanda.store;

import android.content.Context;

import java.util.HashSet;
import java.util.Set;

// Apps the user marked as favourite (stored on this phone)
public class Fav {

    static final String K = "fav_ids";

    static Set<String> all(Context c) {
        return new HashSet<String>(Store.sp(c).getStringSet(K, new HashSet<String>()));
    }

    public static boolean is(Context c, String id) {
        return all(c).contains(id);
    }

    // returns the new state (true = now favourite)
    public static boolean toggle(Context c, String id) {
        Set<String> cur = all(c);
        boolean now;
        if (cur.contains(id)) {
            cur.remove(id);
            now = false;
        } else {
            cur.add(id);
            now = true;
        }
        Store.sp(c).edit().putStringSet(K, cur).apply();
        return now;
    }

    // only counts favourites that still exist in the store
    public static int count(Context c) {
        Set<String> cur = all(c);
        int n = 0;
        for (Store.AppItem a : Store.apps) if (cur.contains(a.id)) n++;
        return n;
    }
}
