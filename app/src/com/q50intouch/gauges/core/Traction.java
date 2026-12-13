package com.q50intouch.gauges.core;

/**
 * Estimated wheel slip. The head unit sends no individual wheel speeds and no AWD data, so
 * slip is inferred two ways, each covering a different case:
 *
 * 1. G-sensor: the speed signal comes from the wheels, while the longitudinal G signal measures
 *    how fast the car really accelerates. A true-speed estimate integrates the G-sensor and is
 *    pulled back to the wheel speed whenever they agree. When the wheels spin, the speed signal
 *    runs ahead of that estimate, and the gap is the slip. Works when the speed signal comes
 *    from driven wheels.
 *
 * 2. Gear ratio (manual gears 3–7): engine rpm per km/h is learned per gear while cruising.
 *    During a pull, rpm running ahead of the speed signal means the driven wheels turn faster
 *    than the wheels that feed the speed signal. Works when the speed signal comes from
 *    undriven wheels. Low gears are skipped because the torque converter slips there.
 *
 * The larger of the two is shown. Both are estimates to be checked against a real launch.
 */
public final class Traction {
    public static final int UNKNOWN = 0, GRIP = 1, SLIP = 2, SPIN = 3;
    public static final float SLIP_AT = 4f, SPIN_AT = 12f;   // percent
    private static final float KMH_PER_G = 35.304f;          // 9.80665 m/s^2 in km/h per second

    /** Shown slip, percent of road speed (0 when not driving). NaN when signals are missing. */
    public float slipPct = Float.NaN;
    /** Each method on its own, NaN when it can't run. */
    public float gSlipPct = Float.NaN, gearSlipPct = Float.NaN;
    public float peakPct;
    public int status = UNKNOWN;
    /** Which method gave the shown value: 1 G-sensor, 2 gear ratio. */
    public int source;
    /** Estimated true road speed, km/h. */
    public float trueKmh = Float.NaN;

    private float prevWheel = Float.NaN;
    private float aWheel, gFilt;
    private float bias;                       // G-sensor offset (slope, mounting), in g
    private float hardSecs;
    private final float[] ratio = new float[8];
    private final float[] learnedSecs = new float[8];
    private final Store store;
    private float saveClock;

    public Traction(Store store) {
        this.store = store;
        for (int g = 3; g <= 7; g++) {
            String s = store == null ? "" : store.getString("ratio" + g, "");
            if (s.length() > 0) {
                try { ratio[g] = Float.parseFloat(s); learnedSecs[g] = 10; } catch (NumberFormatException ignored) { }
            }
        }
    }

    public boolean ratioLearned(int gear) { return gear >= 0 && gear < 8 && learnedSecs[gear] >= 3; }

    public void resetPeak() { peakPct = 0; }

    public void update(Vehicle v, float dt) {
        if (dt <= 0) return;
        float wheel = v.speedKmh(), g = v.longG();
        if (Float.isNaN(wheel)) { slipPct = gSlipPct = gearSlipPct = Float.NaN; status = UNKNOWN; prevWheel = wheel; return; }

        // ---- method 1: wheel acceleration against the G-sensor ----
        float aw = Float.isNaN(prevWheel) ? 0 : (wheel - prevWheel) / dt;
        prevWheel = wheel;
        float k = Math.min(1f, dt / 0.15f);
        aWheel += (aw - aWheel) * k;
        boolean haveG = !Float.isNaN(g);
        if (haveG) gFilt += (g - gFilt) * k;
        if (wheel < 0.5f || Float.isNaN(trueKmh)) trueKmh = wheel;
        if (haveG) {
            // spin detection compares the two smoothed accelerations (equal lag); the true-speed
            // estimate integrates the raw G signal, so smoothing can't make it fall behind at launch
            float excess = aWheel - (gFilt - bias) * KMH_PER_G;
            // While the car is really accelerating (or the wheels suddenly outrun it), trust the
            // G-sensor and re-sync to wheel speed only slowly; for at most 3 s, so sensor drift
            // can't build up into false slip on a long pull.
            boolean hard = (gFilt - bias > 0.12f || excess > 4f) && wheel > 1f;
            hardSecs = hard ? hardSecs + dt : 0;
            float pull = hard ? (hardSecs < 3f ? 0.08f : 0.6f) : 1.2f;  // per second
            trueKmh += (g - bias) * KMH_PER_G * dt + pull * (wheel - trueKmh) * dt;
            if (trueKmh < 0) trueKmh = 0;
            // learn the sensor offset: at a standstill (true acceleration is zero, so this also
            // captures the slope of the start line) and while driving steadily
            if (wheel < 0.3f && Math.abs(aWheel) < 0.5f) {
                bias += (gFilt - bias) * Math.min(1f, dt / 0.8f);
            } else if (Math.abs(excess) < 2f && wheel > 20f && Math.abs(aWheel) < 3f) {
                bias += ((gFilt - aWheel / KMH_PER_G) - bias) * Math.min(1f, dt / 8f);
            }
            float raw = (wheel - trueKmh) / Math.max(trueKmh, 8f) * 100f;
            gSlipPct = wheel > 2f ? Math.max(0f, raw) : 0f;
        } else {
            gSlipPct = Float.NaN;
        }

        // ---- method 2: rpm against the speed signal, manual gears 3..7 ----
        gearSlipPct = Float.NaN;
        float rpm = v.rpm(), gearRaw = v.get(Sig.GEAR);
        if (!Float.isNaN(rpm) && !Float.isNaN(gearRaw) && Sig.isManual(gearRaw)) {
            int gear = Math.round(gearRaw) - 15;
            if (gear >= 3 && gear <= 7 && wheel > 25f) {
                float now = rpm / wheel;
                float thr = v.throttlePct();
                boolean steady = (Float.isNaN(thr) || thr < 40f) && Math.abs(aWheel) < 4f
                        && (Float.isNaN(gSlipPct) || gSlipPct < 2f);
                if (steady) {
                    float w = Math.min(1f, dt / 3f);
                    ratio[gear] = ratio[gear] == 0 ? now : ratio[gear] + (now - ratio[gear]) * w;
                    learnedSecs[gear] += dt;
                }
                if (ratioLearned(gear)) {
                    float expected = rpm / ratio[gear];
                    gearSlipPct = Math.max(0f, (expected - wheel) / Math.max(wheel, 8f) * 100f);
                }
            }
        }

        // ---- combine ----
        float best = Float.NaN;
        source = 0;
        if (!Float.isNaN(gSlipPct)) { best = gSlipPct; source = 1; }
        if (!Float.isNaN(gearSlipPct) && (Float.isNaN(best) || gearSlipPct > best)) { best = gearSlipPct; source = 2; }
        if (Float.isNaN(best)) { slipPct = Float.NaN; status = UNKNOWN; }
        else {
            slipPct = Math.min(100f, best);
            status = slipPct >= SPIN_AT ? SPIN : (slipPct >= SLIP_AT ? SLIP : GRIP);
            if (slipPct > peakPct) peakPct = slipPct;
        }

        saveClock += dt;
        if (saveClock > 10f && store != null) {
            saveClock = 0;
            for (int gr = 3; gr <= 7; gr++) if (ratioLearned(gr)) store.putString("ratio" + gr, String.valueOf(ratio[gr]));
        }
    }

    public static String statusName(int s) {
        switch (s) {
            case GRIP: return "Grip";
            case SLIP: return "Slip";
            case SPIN: return "Wheelspin";
            default: return "–";
        }
    }

    /** One-word label for narrow tiles. */
    public static String shortName(int s) { return s == SPIN ? "Spin" : statusName(s); }

    public static int statusColor(int s) {
        switch (s) {
            case GRIP: return Draw.GREEN;
            case SLIP: return Draw.ORANGE;
            case SPIN: return Draw.RED;
            default: return Draw.LABEL;
        }
    }
}
