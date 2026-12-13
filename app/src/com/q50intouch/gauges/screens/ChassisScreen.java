package com.q50intouch.gauges.screens;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Units;
import com.q50intouch.gauges.core.Vehicle;

/** Chassis: G-force friction circle with a trail, steering angle, pedals and session peaks. */
public final class ChassisScreen extends Screen {
    private static final int ID_RESET = 300;
    private static final int TRAIL = 30;
    private final float[] trail = new float[TRAIL * 2];
    private int trailN, trailPos;
    private long nextTrail;
    private float peakLeft, peakRight, peakBrake, peakAccel;

    public String title() { return "Chassis"; }
    public int icon() { return Draw.IC_CHASSIS; }

    public void draw(App a, Gfx g) {
        Vehicle v = a.v;
        float top = header(g, "Chassis");
        float bw = g.textWidth("Reset peaks", Gfx.SEMIBOLD, 12) + 28;
        g.roundRect(App.R - bw, App.T, App.R, App.T + 30, 15, 0x1AFFFFFF);
        g.strokeRoundRect(App.R - bw, App.T, App.R, App.T + 30, 15, 1, 0x1FFFFFFF);
        g.text("Reset peaks", App.R - bw / 2, App.T + 19.5f, Gfx.SEMIBOLD, 12, Draw.WHITE, Gfx.CENTER);
        a.hit(ID_RESET, App.R - bw - 6, App.T - 8, App.R, App.T + 40);

        float lat = v.latG(), lon = v.longG();
        if (!Float.isNaN(lat)) {
            peakLeft = Math.max(peakLeft, -lat);
            peakRight = Math.max(peakRight, lat);
        }
        if (!Float.isNaN(lon)) {
            peakBrake = Math.max(peakBrake, -lon);
            peakAccel = Math.max(peakAccel, lon);
        }

        // friction circle
        float l = App.L, r = l + 330, b = App.B;
        Draw.card(g, l, top, r, b);
        Draw.label(g, "G-force", l + 16, top + 27, Draw.LABEL, Gfx.LEFT);
        float peak = Math.max(Math.max(peakLeft, peakRight), Math.max(peakBrake, peakAccel));
        Draw.label(g, "Peak " + Units.fmt(peak, 2) + " g", r - 16, top + 27, Draw.LABEL, Gfx.RIGHT);
        float cx = (l + r) / 2, cy = top + 182, R1 = 80;   // 80 px per g
        g.strokeCircle(cx, cy, R1 * 1.5f, 1.5f, 0x1FFFFFFF);
        g.strokeCircle(cx, cy, R1, 1.5f, 0x29FFFFFF);
        g.strokeCircle(cx, cy, R1 * 0.5f, 1.5f, 0x1FFFFFFF);
        g.line(cx, cy - R1 * 1.5f, cx, cy + R1 * 1.5f, 1.5f, 0x1AFFFFFF, false);
        g.line(cx - R1 * 1.5f, cy, cx + R1 * 1.5f, cy, 1.5f, 0x1AFFFFFF, false);
        g.text("1.0", cx + 6, cy - R1 + 14, Gfx.MEDIUM, 10, Draw.DIM, Gfx.LEFT);
        g.text("0.5", cx + 6, cy - R1 * 0.5f + 14, Gfx.MEDIUM, 10, Draw.DIM, Gfx.LEFT);
        Draw.tracked(g, "BRAKE", cx, cy - R1 * 1.5f - 6, Gfx.SEMIBOLD, 10, Draw.LABEL, Gfx.CENTER, 0.6f);
        Draw.tracked(g, "ACCEL", cx, cy + R1 * 1.5f + 15, Gfx.SEMIBOLD, 10, Draw.LABEL, Gfx.CENTER, 0.6f);

        float sl = a.smooth("ch.lat", Float.isNaN(lat) ? 0 : lat), so = a.smooth("ch.lon", Float.isNaN(lon) ? 0 : lon);
        float dx = cx + clampG(sl) * R1, dy = cy - clampG(-so) * R1;   // braking (negative long G) moves the dot up
        if (a.now() >= nextTrail) {
            trail[trailPos * 2] = dx;
            trail[trailPos * 2 + 1] = dy;
            trailPos = (trailPos + 1) % TRAIL;
            trailN = Math.min(TRAIL, trailN + 1);
            nextTrail = a.now() + 50;
        }
        if (trailN > 1) {
            float[] xy = new float[trailN * 2];
            for (int i = 0; i < trailN; i++) {
                int k = (trailPos - trailN + i + TRAIL) % TRAIL;
                xy[i * 2] = trail[k * 2];
                xy[i * 2 + 1] = trail[k * 2 + 1];
            }
            g.polyline(xy, trailN, 3, Draw.alpha(a.accent(), 0.45f), false);
        }
        g.circle(dx, dy, 11, a.accent());
        g.strokeCircle(dx, dy, 11, 2.5f, Draw.WHITE);

        float row = b - 24;
        Draw.num(g, Units.fmt(Math.abs(sl), 2), cx - 70, row - 14, Gfx.BOLD, 24, Draw.WHITE, Gfx.CENTER);
        Draw.label(g, sl < 0 ? "Lateral g · L" : "Lateral g · R", cx - 70, row + 4, Draw.LABEL, Gfx.CENTER);
        Draw.num(g, Units.fmt(Math.abs(so), 2), cx + 70, row - 14, Gfx.BOLD, 24, Draw.WHITE, Gfx.CENTER);
        Draw.label(g, so < 0 ? "Braking g" : "Accel g", cx + 70, row + 4, Draw.LABEL, Gfx.CENTER);

        // right column
        float x = r + 12, h = (b - top - 24) / 3;
        float t1 = top, t2 = top + h + 12, t3 = top + 2 * h + 24;

        Draw.card(g, x, t1, App.R, t1 + h);
        float st = a.smooth("ch.steer", v.steeringDeg());
        wheel(g, x + 56, t1 + h / 2, Float.isNaN(st) ? 0 : st, a.accent());
        Draw.label(g, "Steering angle", x + 112, t1 + h / 2 - 22, Draw.LABEL, Gfx.LEFT);
        String deg = Float.isNaN(st) ? "–" : Units.fmt(Math.abs(st), 0) + "°";
        float dw = Draw.num(g, deg, x + 112, t1 + h / 2 + 14, Gfx.BOLD, 34, Draw.WHITE, Gfx.LEFT);
        if (!Float.isNaN(st) && Math.abs(st) >= 1)
            g.text(st < 0 ? "left" : "right", x + 120 + dw, t1 + h / 2 + 14, Gfx.SEMIBOLD, 15, Draw.LABEL, Gfx.LEFT);
        g.text("Full lock is about 390°", x + 112, t1 + h / 2 + 34, Gfx.MEDIUM, 12, Draw.LABEL, Gfx.LEFT);

        Draw.card(g, x, t2, App.R, t2 + h);
        float by = t2 + h / 2 - 22;
        pedal(g, x, by, "Brake", a.smooth("ch.brk", v.brakePct()), a.accent());
        pedal(g, x, by + 26, "Throttle", a.smooth("ch.thr", v.throttlePct()), Draw.GREEN);
        float spd = a.u.speed(v.speedKmh());
        g.text("Speed", x + 16, by + 52 + 5, Gfx.SEMIBOLD, 11, Draw.LABEL, Gfx.LEFT);
        g.text(Units.fmt(spd, 0) + " " + a.u.speedUnit(), App.R - 16, by + 52 + 5, Gfx.SEMIBOLD, 14, Draw.WHITE, Gfx.RIGHT);

        Draw.card(g, x, t3, App.R, b);
        float cw = (App.R - x - 32) / 4;
        String[] names = {"Left", "Right", "Brake", "Accel"};
        float[] vals = {peakLeft, peakRight, peakBrake, peakAccel};
        for (int i = 0; i < 4; i++) {
            float px = x + 16 + i * cw;
            Draw.label(g, names[i] + " g", px, t3 + h / 2 - 8, Draw.LABEL, Gfx.LEFT);
            Draw.num(g, Units.fmt(vals[i], 2), px, t3 + h / 2 + 20, Gfx.BOLD, 22, Draw.WHITE, Gfx.LEFT);
        }
    }

    public void tap(App a, int id) {
        if (id == ID_RESET) {
            peakLeft = peakRight = peakBrake = peakAccel = 0;
            trailN = 0;
            a.v.resetPeaks();
        }
    }

    private static float clampG(float g) {
        float m = 1.45f;
        return g < -m ? -m : (g > m ? m : g);
    }

    private static void pedal(Gfx g, float x, float y, String name, float pct, int color) {
        g.text(name.toUpperCase(), x + 16, y + 5, Gfx.SEMIBOLD, 11, Draw.LABEL, Gfx.LEFT);
        Draw.bar(g, x + 88, y - 5, App.R - 70, y + 5, Float.isNaN(pct) ? Float.NaN : pct / 100f, color);
        g.text(Units.fmt(pct, 0) + "%", App.R - 16, y + 5, Gfx.SEMIBOLD, 14, Draw.WHITE, Gfx.RIGHT);
    }

    /** Steering wheel rotated by the steering angle. */
    private static void wheel(Gfx g, float cx, float cy, float deg, int accent) {
        double a = Math.toRadians(deg);
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        g.strokeCircle(cx, cy, 30, 6, Draw.WHITE);
        float[][] spokes = {{-28, 4, -10, 4}, {10, 4, 28, 4}, {0, 10, 0, 28}};
        for (float[] p : spokes) {
            g.line(cx + p[0] * c - p[1] * s, cy + p[0] * s + p[1] * c, cx + p[2] * c - p[3] * s, cy + p[2] * s + p[3] * c,
                    6, Draw.WHITE, true);
        }
        g.circle(cx - 0 * c - 4 * s, cy + 0 * s + 4 * c, 9, Draw.WHITE);
        g.arc(cx, cy, 30, -90 - 10 + deg, 20, 6, accent, false);
    }
}
