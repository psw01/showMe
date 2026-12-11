package dev.psw.showme;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

// History in SharedPreferences as JSON arrays, newest first.
// shortcut: whole list rewritten per add, fine for hundreds of entries; move to SQLite if it grows past that.
final class Store {
    static final String RECENT = "recent", SAVED = "saved";
    static final int[] LIMITS = {5, 10, 20, 50, 100, 250};

    static SharedPreferences p(Context c) { return c.getSharedPreferences("history", Context.MODE_PRIVATE); }

    static JSONArray get(Context c, String key) {
        try { return new JSONArray(p(c).getString(key, "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }

    static void put(Context c, String key, JSONArray a) { p(c).edit().putString(key, a.toString()).apply(); }

    static JSONObject entry(String title, String report, String intentUri) {
        JSONObject o = new JSONObject();
        try {
            o.put("t", System.currentTimeMillis());
            o.put("title", title);
            o.put("report", report);
            o.put("intent", intentUri);
        } catch (JSONException ignored) { }
        return o;
    }

    /** Prepend; keep at most max entries (0 = no cap). */
    static void add(Context c, String key, JSONObject e, int max) {
        JSONArray old = get(c, key), out = new JSONArray();
        out.put(e);
        for (int i = 0; i < old.length() && (max == 0 || out.length() < max); i++) out.put(old.opt(i));
        put(c, key, out);
    }

    static void remove(Context c, String key, int index) {
        JSONArray a = get(c, key);
        a.remove(index);
        put(c, key, a);
    }

    static int limit(Context c) { return p(c).getInt("limit", 10); }

    static void setLimit(Context c, int n) {
        p(c).edit().putInt("limit", n).apply();
        JSONArray a = get(c, RECENT);
        while (a.length() > n) a.remove(a.length() - 1);
        put(c, RECENT, a);
    }
}
