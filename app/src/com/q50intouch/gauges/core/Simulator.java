package com.q50intouch.gauges.core;

/**
 * Scripted demo drive in the shape of the real sensor feed (same types, same raw units),
 * used when the car sends no data and by the desktop preview. A 70-second loop: idle,
 * full-throttle launch through the gears, hard braking, a set of corners, a cruise and a stop.
 */
public final class Simulator {
    private static final float[] RATIO = {0, 118, 71, 48, 37, 30, 24, 20};   // rpm per km/h by gear
    private float t;                // seconds since start
    private float speed;            // km/h
    private int gear = 1;
    private float rpm = 700;
    private float coolant = 24, oil = 21;
    private float range = 412;      // km
    private float odo = 39931;
    private float prevSpeed;
    private float steer, lat;
    private int engine;

    /** Shapes the demo engine: Settings.ENGINE_VQ37 (default), ENGINE_VR30 or ENGINE_20T. */
    public void setEngine(int e) { engine = e; }

    public void declareAll(Vehicle v) {
        for (int ty = 12; ty <= 52; ty++) v.declare(ty, "VS_ID_" + Sig.name(ty));
    }

    /** Jump the script to an absolute time (used by the preview to pick a moment). */
    public void runTo(Vehicle v, float seconds, long baseMs) {
        float step = 0.05f;
        while (t < seconds) { step(v, step, baseMs + (long) (t * 1000)); }
    }

    public void step(Vehicle v, float dt, long ms) {
        if (dt <= 0) return;
        if (dt > 0.2f) dt = 0.2f;
        t += dt;
        float loop = t % 70f;
        float throttle, brake = 0, targetSteer = 0;
        boolean manual = true;

        if (loop < 6) {                              // idle
            throttle = 0; speed = Math.max(0, speed - 20 * dt);
        } else if (loop < 17) {                      // launch
            throttle = 100;
            float k = engine == Settings.ENGINE_VQ37 ? 0.86f : (engine == Settings.ENGINE_20T ? 0.72f : 1f);
            float a = 31f * k / (1f + speed / 85f);  // km/h per s: VR30 0-100 in ~4.3 s, VQ37 ~5 s
            speed += a * dt;
        } else if (loop < 22) {                      // hard braking
            throttle = 0; brake = 62;
            speed = Math.max(55, speed - 34 * dt);
        } else if (loop < 40) {                      // corners
            float c = (loop - 22) / 18f;
            throttle = 25 + 20 * (float) Math.sin(c * 6 * Math.PI);
            targetSteer = 95f * (float) Math.sin(c * 4 * Math.PI);
            speed += ((68 + 10 * (float) Math.sin(c * 2 * Math.PI)) - speed) * 1.2f * dt;
        } else if (loop < 58) {                      // cruise in D
            manual = false; throttle = 17;
            speed += (108 - speed) * 0.6f * dt;
        } else {                                     // slow to a stop
            manual = false; throttle = 0; brake = 22;
            speed = Math.max(0, speed - 12 * dt);
        }

        // gears and revs
        if (speed < 3) gear = 1;
        int limit = manual ? 7 : 7;
        float shiftAt = engine == Settings.ENGINE_VQ37 ? 7000 : (engine == Settings.ENGINE_20T ? 6000 : 6400);
        while (gear < limit && speed * RATIO[gear] > (manual ? shiftAt : 2100)) gear++;
        while (gear > 1 && speed * RATIO[gear] < (manual ? 2600 : 1150)) gear--;
        float target = Math.max(speed < 3 ? 700 + throttle * 25 : 0, speed * RATIO[gear]);
        if (loop >= 6 && loop < 7 && speed < 8) target = Math.max(target, 2800);  // launch revs
        rpm += (target - rpm) * Math.min(1, 14 * dt);
        rpm += (float) Math.sin(t * 37) * 6;

        // load-dependent torque curve per engine; power raw = rpm x Nm
        float curve;
        if (engine == Settings.ENGINE_VQ37) {          // naturally aspirated: builds to 363 Nm at 5,200 rpm
            curve = rpm < 5200 ? 250 + (rpm - 700) * 0.025f : 363 - (rpm - 5200) * 0.03f;
        } else if (engine == Settings.ENGINE_20T) {
            curve = rpm < 1500 ? 200 + (rpm - 700) * 0.2f : (rpm < 3500 ? 350 : 350 - (rpm - 3500) * 0.04f);
        } else {
            curve = rpm < 1600 ? 260 + (rpm - 700) * 0.2f : (rpm < 5200 ? 475 : 475 - (rpm - 5200) * 0.07f);
        }
        float torque = 35 + (curve - 35) * throttle / 100f;

        float dv = (speed - prevSpeed) / dt;
        prevSpeed = speed;
        float longG = dv / 35.3f;
        steer += (targetSteer - steer) * Math.min(1, 4 * dt);
        float targetLat = speed > 5 ? -steer / 95f * 0.92f * Math.min(1, speed / 60f) : 0;
        lat += (targetLat - lat) * Math.min(1, 6 * dt);

        float warm = 1 - (float) Math.exp(-t / 70f);
        coolant = 24 + (91 - 24) * warm + throttle * 0.02f;
        oil = 21 + (104 - 21) * (1 - (float) Math.exp(-t / 120f)) + throttle * 0.03f;
        range = Math.max(0, range - speed * dt / 3600f * 1.2f);
        odo += speed * dt / 3600f;
        float oilMpa = (0.12f + rpm * 0.000062f) * (1.15f - 0.15f * warm);

        // launch wheelspin: the wheels (and so the speed signal) run ahead of the car for about a second
        float spin = 0;
        if (loop >= 6 && loop < 8.5f) {
            float s = loop - 6;
            spin = s < 0.35f ? 0.18f * s / 0.35f : 0.18f * (float) Math.exp(-(s - 0.35f) / 0.45f);
        }
        v.set(Sig.SPEED, round(speed * (1 + spin) + (spin > 0 ? 1.5f * spin / 0.18f : 0), 1), ms);
        v.set(Sig.RPM, Math.round(rpm), ms);
        v.set(Sig.GEAR, speed < 0.2f && loop < 6.5f ? (loop < 3 ? 1 : 4) : (manual ? 15 + gear : 4), ms);
        v.set(Sig.ACCEL_PEDAL, round(throttle, 1), ms);
        v.set(Sig.BRAKE_PEDAL, Math.round(brake), ms);
        v.set(Sig.TORQUE, Math.round(torque), ms);
        v.set(Sig.POWER, Math.round(rpm * torque), ms);
        v.set(Sig.LAT_G, round(lat, 2), ms);
        v.set(Sig.LONG_G, round(Math.max(-1.2f, Math.min(0.8f, longG)), 2), ms);
        v.set(Sig.STEERING, round(steer, 1), ms);
        v.set(Sig.COOLANT, Math.round(coolant), ms);
        v.set(Sig.OIL_TEMP, Math.round(oil), ms);
        if (engine != Settings.ENGINE_VQ37) v.set(Sig.OIL_PRESSURE, round(oilMpa, 3), ms);   // the VQ37 has no oil pressure sender
        v.set(Sig.RANGE, Math.round(range), ms);
        v.set(Sig.ODOMETER, Math.round(odo), ms);
        v.set(Sig.TIRE_FR, 36.0f, ms);
        v.set(Sig.TIRE_FL, 35.75f, ms);
        v.set(Sig.TIRE_RR, 31.0f, ms);
        v.set(Sig.TIRE_RL, 35.5f, ms);
        v.set(Sig.LOW_TIRE, 2, ms);
        v.set(Sig.FUEL_LOW, 0, ms);
        v.set(Sig.HAND_BRAKE, loop < 3 ? 1 : 0, ms);
        v.set(Sig.DOOR_SW, 0, ms);
        v.set(Sig.FLASH_INDICATOR, loop > 22 && loop < 24 ? 1 : 0, ms);
        v.set(Sig.FUEL_MOMENT, Math.round(throttle * 9 + 40), ms);
        v.set(Sig.FUEL_AVERAGE, 112, ms);
    }

    private static float round(float v, int d) {
        float m = d == 1 ? 10 : (d == 2 ? 100 : 1000);
        return Math.round(v * m) / m;
    }
}
