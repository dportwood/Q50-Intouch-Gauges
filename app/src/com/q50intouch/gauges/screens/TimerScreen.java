package com.q50intouch.gauges.screens;

import java.util.Calendar;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.PerfTimer;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Units;

/** Performance timer: 0–60, 60–130, quarter mile and 60–0, with a speed curve and recent runs. */
public final class TimerScreen extends Screen {
    private static final int ID_MODE = 400;

    public String title() { return "Timer"; }
    public int icon() { return Draw.IC_TIMER; }

    public void draw(App a, Gfx g) {
        PerfTimer t = a.timer;
        float top = header(g, "Timer");

        // mode segmented control
        float[] w = new float[4];
        float total = 6;
        for (int i = 0; i < 4; i++) { w[i] = g.textWidth(t.modeName(i), Gfx.SEMIBOLD, 12) + 26; total += w[i]; }
        float x = App.R - total, st = App.T, sb = App.T + 30;
        g.roundRect(x, st, App.R, sb, 10, 0x14FFFFFF);
        x += 3;
        for (int i = 0; i < 4; i++) {
            if (i == t.mode) g.roundRect(x, st + 3, x + w[i], sb - 3, 8, 0x2EFFFFFF);
            g.text(t.modeName(i), x + w[i] / 2, st + 19.5f, Gfx.SEMIBOLD, 12, i == t.mode ? Draw.WHITE : Draw.LABEL, Gfx.CENTER);
            a.hit(ID_MODE + i, x, st - 8, x + w[i], sb + 8);
            x += w[i];
        }

        float split = App.L + (App.R - App.L - 12) * 1.45f / 2.45f;
        Draw.card(g, App.L, top, split, App.B);
        String status;
        int fg, bg;
        switch (t.state) {
            case PerfTimer.ARMED: status = armedText(t, a); fg = Draw.GREEN_TEXT; bg = 0x2630D158; break;
            case PerfTimer.RUNNING: status = "Running"; fg = Draw.RED_TEXT; bg = 0x2EFF453A; break;
            case PerfTimer.DONE: status = "Done · ready again when you stop"; fg = Draw.WHITE; bg = 0x1FFFFFFF; break;
            default: status = notReadyText(t, a); fg = Draw.LABEL; bg = 0x14FFFFFF;
        }
        if (t.state == PerfTimer.DONE && (t.mode == PerfTimer.SIXTY_130 || t.mode == PerfTimer.BRAKING)) status = "Done";
        Draw.pill(g, status, App.L + 18, top + 16, fg, bg, true, Gfx.LEFT);
        g.text(Units.fmt(a.u.speed(a.v.speedKmh()), 0) + " " + a.u.speedUnit(), split - 18, top + 33, Gfx.SEMIBOLD, 11, Draw.LABEL, Gfx.RIGHT);

        float shown = t.state == PerfTimer.RUNNING ? t.elapsed : t.lastResult;
        float cx = (App.L + split) / 2;
        String big = Float.isNaN(shown) ? "0.00" : Units.fmt(shown, 2);
        float bw = Draw.numWidth(g, big, Gfx.LIGHT, 112);
        Draw.num(g, big, cx - 12, top + 158, Gfx.LIGHT, 112, Float.isNaN(shown) ? 0x66FFFFFF : Draw.WHITE, Gfx.CENTER);
        g.text("s", cx - 12 + bw / 2 + 10, top + 158, Gfx.MEDIUM, 24, Draw.LABEL, Gfx.LEFT);
        String sub = t.modeName(t.mode);
        if (t.state != PerfTimer.RUNNING && !Float.isNaN(t.lastResult)) {
            if (t.mode == PerfTimer.QUARTER && !Float.isNaN(t.lastTrapKmh))
                sub += " · trap " + Units.fmt(a.u.speed(t.lastTrapKmh), 1) + " " + a.u.speedUnit();
            else if (t.mode == PerfTimer.BRAKING)
                sub += " · " + Units.fmt(a.u.metric ? t.lastDistance : t.lastDistance * 3.28084f, 0) + (a.u.metric ? " m" : " ft");
            else sub += " · last run";
            if (!Float.isNaN(t.lastPeakSlip)) sub += " · peak slip " + Units.fmt(t.lastPeakSlip, 0) + "%";
        } else if (t.state == PerfTimer.RUNNING) {
            sub += " · " + Units.fmt(a.u.metric ? t.distance : t.distance * 3.28084f, 0) + (a.u.metric ? " m" : " ft");
        }
        g.text(sub, cx, top + 186, Gfx.MEDIUM, 13, Draw.LABEL, Gfx.CENTER);
        curve(a, g, App.L + 18, App.B - 112, split - 18, App.B - 18);

        // recent runs
        Draw.card(g, split + 12, top, App.R, App.B);
        double[][] h = t.history();
        double best = Double.NaN;
        for (double[] r : h) if (Double.isNaN(best) || (t.mode == PerfTimer.BRAKING ? r[1] < best : r[1] < best)) best = r[1];
        float rl = split + 12, rr = App.R;
        Draw.label(g, "Recent runs", rl + 16, top + 29, Draw.LABEL, Gfx.LEFT);
        if (!Double.isNaN(best)) Draw.label(g, "Best " + Units.fmt((float) best, 2), rr - 16, top + 29, a.accent(), Gfx.RIGHT);
        float y = top + 44;
        if (h.length == 0) {
            g.text("No runs yet", rl + 16, y + 28, Gfx.MEDIUM, 14, Draw.LABEL, Gfx.LEFT);
        }
        for (int i = 0; i < h.length && i < 5; i++) {
            g.rect(rl + 16, y, rr - 16, y + 1, 0x12FFFFFF);
            g.text(when((long) h[i][0]), rl + 16, y + 28, Gfx.MEDIUM, 14, Draw.LABEL, Gfx.LEFT);
            boolean isBest = h[i][1] == best;
            Draw.num(g, Units.fmt((float) h[i][1], 2) + " s", rr - 16, y + 28, Gfx.SEMIBOLD, 17, isBest ? a.accent() : Draw.WHITE, Gfx.RIGHT);
            y += 44;
        }
        g.text("Timed runs are for a closed course only.", rl + 16, App.B - 32, Gfx.MEDIUM, 11, Draw.DIM, Gfx.LEFT);
        g.text("Times use the car's speed signal.", rl + 16, App.B - 16, Gfx.MEDIUM, 11, Draw.DIM, Gfx.LEFT);
    }

    public void tap(App a, int id) {
        if (id >= ID_MODE && id < ID_MODE + 4) a.timer.setMode(id - ID_MODE);
    }

    private static String armedText(PerfTimer t, App a) {
        switch (t.mode) {
            case PerfTimer.SIXTY_130: return "Armed · starts at " + Units.fmt(a.u.speed(t.startKmh()), 0);
            case PerfTimer.BRAKING: return "Armed · starts below " + Units.fmt(a.u.speed(t.startKmh()), 0);
            default: return "Armed · starts on roll-out";
        }
    }

    private static String notReadyText(PerfTimer t, App a) {
        switch (t.mode) {
            case PerfTimer.SIXTY_130: return "Get below " + Units.fmt(a.u.speed(t.startKmh()) - 2, 0) + " " + a.u.speedUnit() + " to arm";
            case PerfTimer.BRAKING: return "Get above " + Units.fmt(a.u.speed(t.startKmh()) + 2, 0) + " " + a.u.speedUnit() + " to arm";
            default: return "Come to a stop to arm";
        }
    }

    /** Speed against time for the current or last run. */
    private static void curve(App a, Gfx g, float l, float t, float r, float b) {
        PerfTimer p = a.timer;
        g.rect(l, b - 1, r, b, 0x1AFFFFFF);
        int n = p.curveN;
        if (n < 2) {
            g.text("The speed curve of your run appears here", (l + r) / 2, (t + b) / 2 + 5, Gfx.MEDIUM, 12, Draw.DIM, Gfx.CENTER);
            return;
        }
        float hi = 1;
        for (int i = 0; i < n; i++) hi = Math.max(hi, p.curve[i]);
        float[] xy = new float[(n + 2) * 2];
        for (int i = 0; i < n; i++) {
            xy[i * 2] = l + (r - l) * i / (n - 1f);
            xy[i * 2 + 1] = b - (b - t) * p.curve[i] / hi;
        }
        g.polyline(xy, n, 2.5f, a.accent(), false);
        xy[n * 2] = r; xy[n * 2 + 1] = b;
        xy[n * 2 + 2] = l; xy[n * 2 + 3] = b;
        g.polygon(xy, n + 2, Draw.alpha(a.accent(), 0.14f));
    }

    private static String when(long ms) {
        Calendar now = Calendar.getInstance(), c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        int h = c.get(Calendar.HOUR);
        if (h == 0) h = 12;
        String time = h + ":" + (c.get(Calendar.MINUTE) < 10 ? "0" : "") + c.get(Calendar.MINUTE) + (c.get(Calendar.AM_PM) == Calendar.AM ? " AM" : " PM");
        if (now.get(Calendar.YEAR) == c.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)) return "Today " + time;
        String[] mon = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        return mon[c.get(Calendar.MONTH)] + " " + c.get(Calendar.DAY_OF_MONTH) + " · " + time;
    }
}
