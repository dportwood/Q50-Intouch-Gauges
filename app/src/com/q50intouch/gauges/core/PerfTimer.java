package com.q50intouch.gauges.core;

/**
 * Performance timer driven by vehicle speed: 0–60, 60–130, quarter mile and 60–0 braking
 * (0–100, 100–200, 400 m and 100–0 in metric). Distance is integrated from speed.
 * For a closed course only.
 */
public final class PerfTimer {
    public static final int ZERO_SIXTY = 0, SIXTY_130 = 1, QUARTER = 2, BRAKING = 3;
    public static final String[] MODES_IMPERIAL = {"0–60", "60–130", "¼ mile", "60–0"};
    public static final String[] MODES_METRIC = {"0–100", "100–200", "400 m", "100–0"};

    public static final int NOT_READY = 0, ARMED = 1, RUNNING = 2, DONE = 3;

    public int mode;
    public int state;
    public float elapsed;            // s
    public float distance;           // m
    public float lastResult = Float.NaN;
    public float lastTrapKmh = Float.NaN;
    public float lastDistance = Float.NaN;
    /** Highest estimated wheel slip (percent) during the current / last run. */
    public float runPeakSlip, lastPeakSlip = Float.NaN;
    /** Speed (km/h) vs time samples of the current or last run, 20 Hz. */
    public final float[] curve = new float[600];
    public int curveN;
    private float sampleClock;
    private float prevKmh = Float.NaN;

    private final Store store;
    private boolean metric;

    public PerfTimer(Store store) {
        this.store = store;
        mode = store.getInt("timerMode", 0);
        if (mode < 0 || mode > 3) mode = 0;
    }

    public void setMode(int m) {
        mode = m;
        state = NOT_READY;
        curveN = 0;
        lastResult = Float.NaN;
        store.putInt("timerMode", m);
    }

    public void setMetric(boolean m) { metric = m; }

    /** Feed the estimated wheel slip each frame; the peak is kept per run. */
    public void noteSlip(float pct) {
        if (state == RUNNING && !Float.isNaN(pct) && pct > runPeakSlip) runPeakSlip = pct;
    }

    public float startKmh() {
        switch (mode) {
            case SIXTY_130: return metric ? 100 : 96.5604f;
            case BRAKING: return metric ? 100 : 96.5604f;
            default: return 0;
        }
    }

    public float endKmh() {
        switch (mode) {
            case ZERO_SIXTY: return metric ? 100 : 96.5604f;
            case SIXTY_130: return metric ? 200 : 209.215f;
            default: return 0;
        }
    }

    public float quarterMeters() { return metric ? 400f : 402.336f; }

    public String modeName(int m) { return (metric ? MODES_METRIC : MODES_IMPERIAL)[m]; }

    /** Feed speed every frame. */
    public void update(float kmh, float dt) {
        if (Float.isNaN(kmh)) { state = NOT_READY; prevKmh = kmh; return; }
        float prev = Float.isNaN(prevKmh) ? kmh : prevKmh;
        prevKmh = kmh;
        switch (state) {
            case NOT_READY:
            case DONE:
                if (armCondition(kmh)) state = ARMED;
                break;
            case ARMED:
                if (!stayArmed(kmh) && !startCondition(prev, kmh)) { state = NOT_READY; break; }
                if (startCondition(prev, kmh)) {
                    state = RUNNING;
                    elapsed = 0;
                    distance = 0;
                    runPeakSlip = 0;
                    curveN = 0;
                    sampleClock = 0;
                    // interpolate the start crossing inside this frame
                    float s = startKmh() + (mode == ZERO_SIXTY || mode == QUARTER ? 0.8f : 0);
                    if (kmh != prev && dt > 0) {
                        float f = (kmh - s) / (kmh - prev);
                        f = f < 0 ? 0 : (f > 1 ? 1 : f);
                        elapsed = f * dt;
                    }
                    addSample(kmh);
                }
                break;
            case RUNNING:
                elapsed += dt;
                distance += (prev + kmh) / 2f / 3.6f * dt;
                sampleClock += dt;
                while (sampleClock >= 0.05f) { addSample(kmh); sampleClock -= 0.05f; }
                if (finished(prev, kmh, dt)) {
                    state = DONE;
                    lastPeakSlip = runPeakSlip;
                    save();
                } else if (elapsed > 40 || aborted(kmh)) {
                    state = NOT_READY;
                }
                break;
        }
    }

    private boolean armCondition(float kmh) {
        switch (mode) {
            case SIXTY_130: return kmh < startKmh() - 3 && kmh > 20;
            case BRAKING: return kmh > startKmh() + 3;
            default: return kmh < 0.5f;
        }
    }

    /** Once armed, stay armed until the run starts or the car leaves the start zone. */
    private boolean stayArmed(float kmh) {
        switch (mode) {
            case SIXTY_130: return kmh < startKmh() && kmh > 15;
            case BRAKING: return kmh > startKmh();
            default: return kmh < 0.8f;
        }
    }

    private boolean startCondition(float prev, float kmh) {
        switch (mode) {
            case SIXTY_130: return prev < startKmh() && kmh >= startKmh();
            case BRAKING: return prev > startKmh() && kmh <= startKmh();
            default: return kmh >= 0.8f;    // roll-out: starts once the car moves
        }
    }

    private boolean aborted(float kmh) {
        switch (mode) {
            case SIXTY_130: return kmh < startKmh() - 10;
            case BRAKING: return kmh > startKmh() + 5;
            default: return kmh < 0.5f;
        }
    }

    private boolean finished(float prev, float kmh, float dt) {
        switch (mode) {
            case ZERO_SIXTY:
            case SIXTY_130:
                if (kmh >= endKmh()) {
                    float f = kmh == prev ? 0 : (kmh - endKmh()) / (kmh - prev);
                    elapsed -= f * dt;
                    lastResult = elapsed;
                    lastTrapKmh = Float.NaN;
                    lastDistance = distance;
                    return true;
                }
                return false;
            case QUARTER:
                if (distance >= quarterMeters()) {
                    lastResult = elapsed;
                    lastTrapKmh = kmh;
                    lastDistance = distance;
                    return true;
                }
                return false;
            default:
                if (kmh < 1f) {
                    lastResult = elapsed;
                    lastTrapKmh = Float.NaN;
                    lastDistance = distance;
                    return true;
                }
                return false;
        }
    }

    private void addSample(float kmh) {
        if (curveN < curve.length) curve[curveN++] = kmh;
    }

    // ---- history: "epochMs:seconds" pairs, newest first, five per mode ----

    private String key() { return "runs" + mode + (metric ? "m" : "i"); }

    private void save() {
        String old = store.getString(key(), "");
        String entry = System.currentTimeMillis() + ":" + Units.fmt(lastResult, 2);
        String all = old.length() == 0 ? entry : entry + ";" + old;
        String[] parts = all.split(";");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < parts.length && i < 5; i++) { if (i > 0) b.append(';'); b.append(parts[i]); }
        store.putString(key(), b.toString());
    }

    /** Recent runs: [i][0] = epoch ms, [i][1] = seconds. */
    public double[][] history() {
        String s = store.getString(key(), "");
        if (s.length() == 0) return new double[0][];
        String[] parts = s.split(";");
        double[][] out = new double[parts.length][];
        int n = 0;
        for (String p : parts) {
            int c = p.indexOf(':');
            if (c < 0) continue;
            try {
                out[n++] = new double[] {Double.parseDouble(p.substring(0, c)), Double.parseDouble(p.substring(c + 1))};
            } catch (NumberFormatException e) {
                // skip a damaged entry
            }
        }
        double[][] r = new double[n][];
        System.arraycopy(out, 0, r, 0, n);
        return r;
    }

    public void addHistoryForPreview(long when, float secs) {
        String old = store.getString(key(), "");
        String e = when + ":" + Units.fmt(secs, 2);
        store.putString(key(), old.length() == 0 ? e : old + ";" + e);
    }
}
