package com.q50intouch.gauges.core;

/**
 * Latest raw value of every vehicle signal, plus what the explorer needs: event counts,
 * update rate, session min/max and a 12-second history sampled at 10 Hz.
 *
 * Signals arrive on change, so a temperature that sits still may not send for minutes:
 * "has" means the signal has delivered at least once, not that it is fresh.
 */
public final class Vehicle {
    public static final int N = 64;
    public static final int HIST = 120;          // 12 s at 10 Hz

    public final float[] value = new float[N];
    public final float[] min = new float[N];
    public final float[] max = new float[N];
    public final int[] count = new int[N];
    public final long[] lastMs = new long[N];
    public final long[] changedMs = new long[N];
    public final boolean[] declared = new boolean[N];
    public final String[] name = new String[N];
    public final float[] rateHz = new float[N];
    private final int[] rateCount = new int[N];
    private long rateStart;

    public final float[][] hist = new float[N][HIST];
    public int histPos;                          // next write index
    private long nextSample;

    /** Events that came from the car (not the simulator). */
    public int liveEvents;
    public long lastLiveMs;

    public Vehicle() { reset(); }

    public void reset() {
        peakPowerKw = 0;
        peakTorqueNm = 0;
        for (int i = 0; i < N; i++) {
            value[i] = Float.NaN;
            min[i] = Float.NaN;
            max[i] = Float.NaN;
            count[i] = 0;
            lastMs[i] = 0;
            changedMs[i] = 0;
            rateHz[i] = 0;
            rateCount[i] = 0;
            for (int j = 0; j < HIST; j++) hist[i][j] = Float.NaN;
        }
    }

    public void declare(int type, String sensorName) {
        if (type < 0 || type >= N) return;
        declared[type] = true;
        name[type] = sensorName;
    }

    public void set(int type, float v, long ms) {
        if (type < 0 || type >= N || Float.isNaN(v) || Float.isInfinite(v)) return;
        if (!declared[type]) declare(type, Sig.name(type));
        if (value[type] != v) changedMs[type] = ms;
        value[type] = v;
        if (count[type] == 0 || v < min[type]) min[type] = v;
        if (count[type] == 0 || v > max[type]) max[type] = v;
        count[type]++;
        rateCount[type]++;
        lastMs[type] = ms;
    }

    /** A value from the car's own sensors. */
    public void setLive(int type, float v, long ms) {
        set(type, v, ms);
        liveEvents++;
        lastLiveMs = ms;
    }

    public boolean has(int type) { return type >= 0 && type < N && count[type] > 0; }

    public float get(int type) { return type >= 0 && type < N ? value[type] : Float.NaN; }

    public void resetPeaks() {
        peakPowerKw = 0;
        peakTorqueNm = 0;
        for (int i = 0; i < N; i++) { min[i] = value[i]; max[i] = value[i]; }
    }

    /** Call once per frame: updates rates and the 10 Hz history. */
    public void tick(long ms) {
        if (rateStart == 0) { rateStart = ms; for (int i = 0; i < N; i++) rateCount[i] = 0; }
        if (ms - rateStart >= 2000) {
            float secs = (ms - rateStart) / 1000f;
            for (int i = 0; i < N; i++) { rateHz[i] = rateCount[i] / secs; rateCount[i] = 0; }
            rateStart = ms;
        }
        if (nextSample == 0) nextSample = ms;
        int guard = 0;
        while (ms >= nextSample && guard++ < 20) {
            for (int i = 0; i < N; i++) hist[i][histPos] = value[i];
            histPos = (histPos + 1) % HIST;
            nextSample += 100;
        }
        if (ms - nextSample > 2000) nextSample = ms + 100;
    }

    /** History sample k steps back (0 = newest). */
    public float histAt(int type, int k) {
        int i = histPos - 1 - k;
        while (i < 0) i += HIST;
        return hist[type][i % HIST];
    }

    public int declaredCount() {
        int n = 0;
        for (int i = 0; i < N; i++) if (declared[i]) n++;
        return n;
    }

    public int liveCount(long ms) {
        int n = 0;
        for (int i = 0; i < N; i++) if (count[i] > 0 && ms - lastMs[i] < 5000) n++;
        return n;
    }

    // ---- calibrated values in base units (VR30 calibration) ----------------

    public float rpm() { return get(Sig.RPM); }
    public float speedKmh() { return get(Sig.SPEED); }
    public float coolantC() { return get(Sig.COOLANT); }
    public float oilC() { return get(Sig.OIL_TEMP); }
    /** Engine torque in Nm: the car's signal, or power / rpm when only power is sent. */
    public float torqueNm() {
        float t = get(Sig.TORQUE);
        if (!Float.isNaN(t)) return t;
        float p = get(Sig.POWER), r = rpm();
        return Float.isNaN(p) || Float.isNaN(r) || r < 400 ? Float.NaN : p / r;
    }

    /** True when power or torque is worked out from the other signal rather than sent by the car. */
    public boolean powerCalculated() { return has(Sig.POWER) != has(Sig.TORQUE); }

    /** Oil pressure in kPa. Raw is MPa; a negative reading means a wrong-engine signal. */
    public float oilKpa() {
        float r = get(Sig.OIL_PRESSURE);
        return Float.isNaN(r) || r < 0 ? Float.NaN : r * 1000f;
    }

    /** Engine power in kW. The car's signal is rpm x Nm; without it, torque x rpm is used. */
    public float powerKw() {
        float r = get(Sig.POWER);
        if (Float.isNaN(r)) {
            float t = get(Sig.TORQUE), n = rpm();
            if (Float.isNaN(t) || Float.isNaN(n)) return Float.NaN;
            r = t * n;
        }
        return Math.max(0f, r * 1.0472e-4f);
    }

    /** Session peak power in kW, from the power signal or the best torque x rpm seen. */
    public float peakPowerKw;
    /** Session peak torque in Nm. */
    public float peakTorqueNm;

    /** Updates the power and torque peaks; call once per frame. */
    public void trackPeaks() {
        float p = powerKw(), t = torqueNm();
        if (!Float.isNaN(p) && p > peakPowerKw) peakPowerKw = p;
        if (!Float.isNaN(t) && t > peakTorqueNm) peakTorqueNm = t;
    }

    /** True once the car has sent a plausible (non-negative) oil pressure. */
    public boolean hasOilPressure() { return has(Sig.OIL_PRESSURE) && max[Sig.OIL_PRESSURE] > 0; }

    public float throttlePct() { return clampPct(get(Sig.ACCEL_PEDAL)); }

    public float brakePct() {
        float r = get(Sig.BRAKE_PEDAL);
        return Float.isNaN(r) ? Float.NaN : clampPct(r / 90f * 100f);
    }

    public float latG() { return get(Sig.LAT_G); }
    public float longG() { return get(Sig.LONG_G); }
    public float steeringDeg() { return get(Sig.STEERING); }

    /**
     * Tire pressure in psi; index 0 FL, 1 FR, 2 RL, 3 RR. NaN until the tire sensors report:
     * they sleep while parked and send 0 until the car has moved.
     */
    public float tirePsi(int i) {
        int[] t = {Sig.TIRE_FL, Sig.TIRE_FR, Sig.TIRE_RL, Sig.TIRE_RR};
        float p = get(t[i]);
        return Float.isNaN(p) || p <= 0 ? Float.NaN : p;
    }

    /** True when the tire signals exist but no sensor has reported a pressure yet. */
    public boolean tiresWaiting() {
        if (!has(Sig.TIRE_FL) && !has(Sig.TIRE_FR)) return false;
        for (int i = 0; i < 4; i++) if (!Float.isNaN(tirePsi(i))) return false;
        return true;
    }

    private static float clampPct(float v) {
        if (Float.isNaN(v)) return v;
        return v < 0 ? 0 : (v > 100 ? 100 : v);
    }
}
