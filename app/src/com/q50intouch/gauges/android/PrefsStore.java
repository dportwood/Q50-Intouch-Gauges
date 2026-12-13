package com.q50intouch.gauges.android;

import android.content.Context;
import android.content.SharedPreferences;

import com.q50intouch.gauges.core.Store;

/** Store backed by SharedPreferences. */
public final class PrefsStore implements Store {
    private final SharedPreferences p;

    public PrefsStore(Context ctx) { p = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE); }

    public int getInt(String key, int def) {
        try { return p.getInt(key, def); } catch (ClassCastException e) { return def; }
    }

    public void putInt(String key, int value) { p.edit().putInt(key, value).commit(); }

    public String getString(String key, String def) {
        try { return p.getString(key, def); } catch (ClassCastException e) { return def; }
    }

    public void putString(String key, String value) { p.edit().putString(key, value).commit(); }
}
