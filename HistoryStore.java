package com.numberlookup.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Keeps lookups on the phone only (SharedPreferences, newest last). */
public class HistoryStore {

    public static class Entry {
        public final String number;
        public final String name;
        public final String network;
        public final String raw;
        public final long time;

        public Entry(String number, String name, String network, String raw, long time) {
            this.number = number;
            this.name = name == null ? "" : name;
            this.network = network;
            this.raw = raw == null ? "" : raw;
            this.time = time;
        }
    }

    private static final String KEY = "history";
    private static final int MAX = 300;
    private final SharedPreferences sp;

    public HistoryStore(Context c) {
        sp = c.getSharedPreferences("lookup_history", Context.MODE_PRIVATE);
    }

    private JSONArray load() {
        try {
            return new JSONArray(sp.getString(KEY, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** Newest first. */
    public synchronized List<Entry> all() {
        List<Entry> out = new ArrayList<>();
        JSONArray a = load();
        for (int i = a.length() - 1; i >= 0; i--) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            out.add(new Entry(o.optString("number"), o.optString("name"), o.optString("network"),
                    o.optString("raw"), o.optLong("time")));
        }
        return out;
    }

    public synchronized void add(Entry e) {
        JSONArray a = load();
        try {
            JSONObject o = new JSONObject();
            o.put("number", e.number);
            o.put("name", e.name);
            o.put("network", e.network);
            o.put("raw", e.raw);
            o.put("time", e.time);
            a.put(o);
        } catch (JSONException ignored) {
            return;
        }
        while (a.length() > MAX) a.remove(0);
        sp.edit().putString(KEY, a.toString()).apply();
    }

    /** Latest lookup of this number that actually found a name, or null. */
    public synchronized Entry latestFor(String number) {
        for (Entry e : all()) {
            if (e.number.equals(number) && !e.name.isEmpty()) return e;
        }
        return null;
    }

    public synchronized void delete(Entry target) {
        JSONArray a = load();
        JSONArray out = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            boolean same = o.optLong("time") == target.time && o.optString("number").equals(target.number);
            if (!same) out.put(o);
        }
        sp.edit().putString(KEY, out.toString()).apply();
    }

    public synchronized void clear() {
        sp.edit().remove(KEY).apply();
    }
}
