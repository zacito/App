package com.example.helloworld;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Shortcuts stored on the phone in SharedPreferences as JSON.
 * Each shortcut is a site (target = URL) or an app (target = package name).
 * First run seeds a starter set; after that the user's list is the truth.
 */
public class ShortcutStore {

    private static final String PREFS = "launcher_store";
    private static final String KEY = "shortcuts_json";

    public static class Shortcut {
        public String name;
        public String type;   // "site" or "app"
        public String target; // URL or package name

        Shortcut(String name, String type, String target) {
            this.name = name;
            this.type = type;
            this.target = target;
        }

        public boolean isSite() {
            return "site".equals(type);
        }
    }

    private final SharedPreferences prefs;
    private final List<Shortcut> shortcuts = new ArrayList<>();

    public ShortcutStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        load();
    }

    public List<Shortcut> shortcuts() {
        return shortcuts;
    }

    private void load() {
        shortcuts.clear();
        String json = prefs.getString(KEY, null);
        if (json == null) {
            seed();
            save();
            return;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                shortcuts.add(new Shortcut(
                        o.getString("name"),
                        o.getString("type"),
                        o.getString("target")));
            }
        } catch (Exception e) {
            shortcuts.clear();
            seed();
        }
    }

    private void seed() {
        shortcuts.add(new Shortcut("KSC", "site", "https://kscmn.com"));
        shortcuts.add(new Shortcut("Kato Life", "site", "https://katolife.net"));
        shortcuts.add(new Shortcut("Zacito", "site", "https://zacito.github.io"));
        shortcuts.add(new Shortcut("znet", "site", "https://nsk293.y8j3k9.workers.dev"));
        shortcuts.add(new Shortcut("GitHub", "site", "https://github.com"));
    }

    public void save() {
        try {
            JSONArray arr = new JSONArray();
            for (Shortcut s : shortcuts) {
                JSONObject o = new JSONObject();
                o.put("name", s.name);
                o.put("type", s.type);
                o.put("target", s.target);
                arr.put(o);
            }
            prefs.edit().putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }
}
