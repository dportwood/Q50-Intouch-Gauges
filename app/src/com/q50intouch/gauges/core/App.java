package com.q50intouch.gauges.core;

import java.util.ArrayList;
import java.util.HashMap;

import com.q50intouch.gauges.screens.ChassisScreen;
import com.q50intouch.gauges.screens.EngineScreen;
import com.q50intouch.gauges.screens.ExplorerScreen;
import com.q50intouch.gauges.screens.HomeScreen;
import com.q50intouch.gauges.screens.HudScreen;
import com.q50intouch.gauges.screens.SettingsScreen;
import com.q50intouch.gauges.screens.TimerScreen;
import com.q50intouch.gauges.screens.VehicleScreen;

/**
 * The whole app, independent of Android: owns the vehicle state, settings, screens and the
 * navigation rail, runs the demo simulator when the car sends nothing, and turns touches
 * into taps and drags. The platform calls frame() about 30 times a second.
 */
public final class App {
    public static final int W = 800, H = 480;
    public static final float RAIL = 76;
    public static final float L = RAIL + 16, R = W - 16, T = 16, B = H - 16;
    private static final int RAIL_ID = 9000;

    public final Vehicle v = new Vehicle();
    public final Settings s;
    public final Units u = new Units();
    public final PerfTimer timer;
    public final Traction traction;
    public final Screen[] screens;
    public int current;

    private final Simulator sim = new Simulator();
    /** Set by the platform when the head unit offers vehicle sensors (even if they are quiet). */
    public boolean carSensorsPresent;
    private boolean demo;
    private long startMs, lastMs, nowMs;
    private float dt;
    private final HashMap<String, Spring> springs = new HashMap<String, Spring>();
    private final ArrayList<float[]> hits = new ArrayList<float[]>();
    private float downX, downY, lastY;
    private boolean dragging, down;
    private int pressedId = -1;

    public App(Store store) {
        s = new Settings(store);
        u.metric = s.metric;
        timer = new PerfTimer(store);
        traction = new Traction(store);
        timer.setMetric(s.metric);
        screens = new Screen[] {new HomeScreen(), new EngineScreen(), new HudScreen(), new ChassisScreen(),
                new VehicleScreen(), new TimerScreen(), new ExplorerScreen(), new SettingsScreen()};
        current = s.screen >= 0 && s.screen < screens.length ? s.screen : 0;
    }

    public long now() { return nowMs; }
    public float dt() { return dt; }
    public boolean demo() { return demo; }
    public int accent() { return s.accentColor(); }

    /** Seconds since the app opened. */
    public float uptime() { return (nowMs - startMs) / 1000f; }

    /** Turns demo data off and clears it, e.g. when the car starts sending. */
    private void setDemo(boolean on) {
        if (demo == on) return;
        demo = on;
        if (!on) { v.reset(); }
    }

    /** Draws one frame at design size; the platform scales it to the screen. */
    public void frame(Gfx g, long ms) {
        if (startMs == 0) { startMs = ms; lastMs = ms; }
        nowMs = ms;
        dt = Math.min(0.2f, (ms - lastMs) / 1000f);
        lastMs = ms;

        boolean live = v.liveEvents > 0;
        if (live) setDemo(false);
        else setDemo(s.demoWhenNoData && !carSensorsPresent && ms - startMs > 1500);
        if (demo) {
            if (v.declaredCount() == 0) sim.declareAll(v);
            sim.setEngine(s.engine);
            sim.step(v, dt, ms);
        }
        v.tick(ms);
        v.trackPeaks();
        u.metric = s.metric;
        timer.setMetric(s.metric);
        traction.update(v, dt);
        timer.update(v.speedKmh(), dt);
        timer.noteSlip(traction.slipPct);

        hits.clear();

        Draw.background(g, s.background, W, H);
        drawRail(g);
        g.save();
        screens[current].draw(this, g);
        g.restore();
        if (demo) railBadge(g, "DEMO", Draw.ORANGE_TEXT, 0xFF2A1D05);
        else if (!live && ms - startMs > 1500) railBadge(g, "NO DATA", Draw.RED_TEXT, 0xFF2A0B09);
        if (s.dimAtNight && v.has(Sig.ILLUMI) && v.get(Sig.ILLUMI) > 0) g.rect(0, 0, W, H, 0x55000000);
    }

    /** Small status badge in the rail, between the page icons and Settings. */
    private void railBadge(Gfx g, String text, int fg, int bg) {
        float w = Draw.tracked(g, text, -1000, -1000, Gfx.SEMIBOLD, 10, 0, Gfx.LEFT, 0.6f) + 14;
        float y = H - 92;
        g.roundRect(RAIL / 2 - w / 2, y, RAIL / 2 + w / 2, y + 20, 10, bg);
        Draw.tracked(g, text, RAIL / 2, y + 14, Gfx.SEMIBOLD, 10, fg, Gfx.CENTER, 0.6f);
    }

    private void drawRail(Gfx g) {
        g.rect(0, 0, RAIL, H, 0x8C000000);
        g.rect(RAIL - 1, 0, RAIL, H, 0x0FFFFFFF);
        int n = screens.length;
        for (int i = 0; i < n; i++) {
            float cy = i == n - 1 ? H - 12 - 24 : 12 + 24 + i * 52;
            float l = RAIL / 2 - 24, t = cy - 24;
            if (i == current) g.roundRect(l, t, l + 48, t + 48, 14, 0x21FFFFFF);
            Draw.icon(g, screens[i].icon(), RAIL / 2, cy, 24, i == current ? Draw.WHITE : Draw.DIM);
            hit(RAIL_ID + i, 0, t - 2, RAIL, t + 50);
        }
    }

    // ---- touch ----

    /** Registers a tap target for this frame. */
    public void hit(int id, float l, float t, float r, float b) {
        hits.add(new float[] {id, l, t, r, b});
    }

    private int find(float x, float y) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            float[] h = hits.get(i);
            if (x >= h[1] && x <= h[3] && y >= h[2] && y <= h[4]) return (int) h[0];
        }
        return -1;
    }

    public void touchDown(float x, float y) {
        down = true;
        dragging = false;
        downX = x; downY = y; lastY = y;
        pressedId = find(x, y);
    }

    public void touchMove(float x, float y) {
        if (!down) return;
        if (!dragging && Math.abs(y - downY) > 12 && x > RAIL) dragging = true;
        if (dragging) {
            screens[current].drag(this, y - lastY);
            lastY = y;
        }
    }

    public void touchUp(float x, float y) {
        if (!down) return;
        down = false;
        if (dragging) { dragging = false; return; }
        if (Math.abs(x - downX) > 16 || Math.abs(y - downY) > 16) return;
        int id = find(x, y);
        if (id < 0 || id != pressedId) return;
        if (id >= RAIL_ID && id < RAIL_ID + screens.length) {
            current = id - RAIL_ID;
            s.screen = current;
            s.save();
        } else {
            screens[current].tap(this, id);
        }
    }

    // ---- animation helpers ----

    /** Smoothly animated version of a value; one spring per key. */
    public float smooth(String key, float target) {
        Spring sp = springs.get(key);
        if (sp == null) { sp = new Spring(16f); springs.put(key, sp); }
        return sp.update(target, dt);
    }

    /**
     * Gauge fraction with the opening needle sweep: rings run to full scale and back
     * during the first 1.3 seconds, then follow the real value.
     */
    public float gauge(float frac) {
        if (!s.sweep) return frac;
        float t = uptime();
        if (t >= 1.3f) return frac;
        float up = t < 0.55f ? ease(t / 0.55f) : 1f;
        float back = t < 0.75f ? 0 : ease((t - 0.75f) / 0.55f);
        float sweepFrac = up * (1 - back);
        float target = Float.isNaN(frac) ? 0 : frac;
        return sweepFrac + (target - sweepFrac) * back;
    }

    private static float ease(float x) {
        x = x < 0 ? 0 : (x > 1 ? 1 : x);
        return x * x * (3 - 2 * x);
    }

    /** For the preview tool: run the demo drive up to a moment. */
    public void previewAt(float seconds, long baseMs) {
        sim.declareAll(v);
        sim.runTo(v, seconds, baseMs);
        demo = true;
        startMs = baseMs - 10000;
        lastMs = baseMs + (long) (seconds * 1000) - 33;
    }
}
