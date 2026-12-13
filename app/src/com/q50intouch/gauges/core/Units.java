package com.q50intouch.gauges.core;

/** Unit conversions and labels. Base units: deg C, km/h, km, kPa, kW, Nm, psi (tires). */
public final class Units {
    public boolean metric;

    public float temp(float c) { return metric ? c : c * 1.8f + 32f; }
    public String tempUnit() { return metric ? "°C" : "°F"; }

    public float speed(float kmh) { return metric ? kmh : kmh * 0.621371f; }
    public String speedUnit() { return metric ? "km/h" : "mph"; }

    public float dist(float km) { return metric ? km : km * 0.621371f; }
    public String distUnit() { return metric ? "km" : "mi"; }

    public float oil(float kpa) { return metric ? kpa / 100f : kpa * 0.145038f; }
    public String oilUnit() { return metric ? "bar" : "psi"; }

    public float tire(float psi) { return metric ? psi * 0.0689476f : psi; }
    public String tireUnit() { return metric ? "bar" : "psi"; }

    public float power(float kw) { return metric ? kw : kw * 1.34102f; }
    public String powerUnit() { return metric ? "kW" : "hp"; }

    public float torque(float nm) { return metric ? nm : nm * 0.737562f; }
    public String torqueUnit() { return metric ? "Nm" : "lb-ft"; }

    /** Formats with a fixed number of decimals; NaN becomes an en dash. */
    public static String fmt(float v, int decimals) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return "–";
        if (decimals <= 0) {
            int r = Math.round(v);
            return r < 0 ? "−" + (-r) : String.valueOf(r);
        }
        float m = (float) Math.pow(10, decimals);
        long r = Math.round(Math.abs(v) * m);
        String s = String.valueOf(r / (long) m);
        String f = String.valueOf(r % (long) m);
        while (f.length() < decimals) f = "0" + f;
        return (v < 0 && r != 0 ? "−" : "") + s + "." + f;
    }

    /** Thousands separator, e.g. 24,812. */
    public static String group(float v) {
        if (Float.isNaN(v)) return "–";
        long r = Math.round(v);
        String s = String.valueOf(Math.abs(r));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) b.append(',');
            b.append(s.charAt(i));
        }
        return (r < 0 ? "−" : "") + b;
    }
}
