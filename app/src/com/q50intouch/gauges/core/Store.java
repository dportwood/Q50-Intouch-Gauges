package com.q50intouch.gauges.core;

import java.util.HashMap;

/** Key/value persistence: SharedPreferences on the car, a map in the preview tool. */
public interface Store {
    int getInt(String key, int def);
    void putInt(String key, int value);
    String getString(String key, String def);
    void putString(String key, String value);

    final class Memory implements Store {
        private final HashMap<String, Object> m = new HashMap<String, Object>();
        public int getInt(String k, int d) { Object o = m.get(k); return o instanceof Integer ? (Integer) o : d; }
        public void putInt(String k, int v) { m.put(k, v); }
        public String getString(String k, String d) { Object o = m.get(k); return o instanceof String ? (String) o : d; }
        public void putString(String k, String v) { m.put(k, v); }
    }
}
