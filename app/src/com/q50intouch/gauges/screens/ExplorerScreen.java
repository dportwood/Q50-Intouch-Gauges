package com.q50intouch.gauges.screens;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Settings;
import com.q50intouch.gauges.core.Sig;
import com.q50intouch.gauges.core.Units;
import com.q50intouch.gauges.core.Vehicle;

/**
 * Data Explorer: every vehicle signal the head unit offers, its live value, update rate and
 * range. Pick one, choose a scale, and show it as the Home screen's big gauge.
 */
public final class ExplorerScreen extends Screen {
    private static final int ID_CHANGED = 500, ID_RESET = 501, ID_ROW = 600, ID_SCALE = 700, ID_HOME = 800;
    private static final String[] SCALE_SHORT = {"×1", "×0.1", "×0.01", "×10", "psi"};
    private static final float ROW = 33;

    private boolean changedOnly;
    private int selected = -1;
    private int scaleIdx;
    private float scroll;
    private float maxScroll;

    public String title() { return "Data Explorer"; }
    public int icon() { return Draw.IC_EXPLORER; }

    public void draw(App a, Gfx g) {
        Vehicle v = a.v;
        long now = a.now();
        float top = header(g, "Data Explorer");

        // header controls, right to left
        float x = App.R;
        x -= button(a, g, x, "Reset peaks", false, ID_RESET) + 8;
        x -= button(a, g, x, "Changed only", changedOnly, ID_CHANGED) + 8;
        int live = v.liveCount(now);
        Draw.pill(g, v.declaredCount() + " signals · " + live + " live", x, App.T + 3, live > 0 ? Draw.GREEN_TEXT : Draw.LABEL,
                live > 0 ? 0x2630D158 : 0x14FFFFFF, live > 0, Gfx.RIGHT);

        int[] rows = new int[Vehicle.N];
        int n = 0;
        for (int t = 0; t < Vehicle.N; t++) {
            if (!v.declared[t]) continue;
            if (changedOnly && now - v.changedMs[t] > 5000) continue;
            rows[n++] = t;
        }
        if (selected < 0 || !v.declared[selected]) selected = n > 0 ? rows[0] : -1;

        float dl = App.R - 262, tr = dl - 12;
        Draw.card(g, App.L, top, tr, App.B);
        float hx = App.L + 16, cType = hx, cName = hx + 46, cVal = tr - 64, cHz = tr - 16;
        float hy = top + 26;
        Draw.label(g, "Type", cType, hy, Draw.LABEL, Gfx.LEFT);
        Draw.label(g, "Signal", cName, hy, Draw.LABEL, Gfx.LEFT);
        Draw.label(g, "Value", cVal, hy, Draw.LABEL, Gfx.RIGHT);
        Draw.label(g, "Hz", cHz, hy, Draw.LABEL, Gfx.RIGHT);
        g.rect(App.L + 8, top + 38, tr - 8, top + 39, 0x1AFFFFFF);

        float listT = top + 40, listB = App.B - 6;
        maxScroll = Math.max(0, n * ROW - (listB - listT));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        g.save();
        g.clip(App.L, listT, tr, listB);
        float nameW = cVal - 70 - cName;
        for (int i = 0; i < n; i++) {
            int t = rows[i];
            float y = listT + i * ROW - scroll;
            if (y + ROW < listT || y > listB) continue;
            if (t == selected) g.roundRect(App.L + 6, y + 1, tr - 6, y + ROW - 1, 8, 0x1FFFFFFF);
            boolean fresh = now - v.changedMs[t] < 1000 && v.count[t] > 1;
            g.text(String.valueOf(t), cType, y + 21, Gfx.MONO_BOLD, 13, Draw.WHITE, Gfx.LEFT);
            g.text(fit(g, Sig.pretty(v.name[t]), Gfx.MEDIUM, 13, nameW), cName, y + 21, Gfx.MEDIUM, 13,
                    v.count[t] > 0 ? Draw.WHITE : Draw.DIM, Gfx.LEFT);
            String val = v.count[t] > 0 ? compact(v.value[t]) : "no data";
            g.text(val, cVal, y + 21, Gfx.MONO, 13, v.count[t] == 0 ? Draw.DIM : (fresh ? Draw.ORANGE : Draw.WHITE), Gfx.RIGHT);
            g.text(v.count[t] > 0 ? Units.fmt(v.rateHz[t], 0) : "–", cHz, y + 21, Gfx.MONO, 13, Draw.LABEL, Gfx.RIGHT);
            if (i < n - 1) g.rect(App.L + 16, y + ROW - 0.5f, tr - 16, y + ROW, 0x0FFFFFFF);
            if (y >= listT - ROW / 2 && y + ROW <= listB + ROW / 2) a.hit(ID_ROW + t, App.L, Math.max(listT, y), tr, Math.min(listB, y + ROW));
        }
        g.restore();
        if (n == 0) g.text(changedOnly ? "Nothing changed in the last 5 seconds" : "No signals found",
                (App.L + tr) / 2, (listT + listB) / 2, Gfx.MEDIUM, 14, Draw.LABEL, Gfx.CENTER);
        if (maxScroll > 0) {
            float trackH = listB - listT, thumb = Math.max(30, trackH * trackH / (n * ROW));
            float ty = listT + (trackH - thumb) * (scroll / maxScroll);
            g.roundRect(tr - 5, ty, tr - 2, ty + thumb, 1.5f, 0x40FFFFFF);
        }

        detail(a, g, dl, top);
    }

    private void detail(App a, Gfx g, float l, float top) {
        Vehicle v = a.v;
        Draw.card(g, l, top, App.R, App.B);
        if (selected < 0) return;
        int t = selected;
        float x = l + 14, r = App.R - 14, y = top + 30;
        g.text("Type " + t, x, y, Gfx.MONO_BOLD, 15, Draw.WHITE, Gfx.LEFT);
        Draw.label(g, Units.fmt(v.rateHz[t], 0) + " Hz", r, y, Draw.LABEL, Gfx.RIGHT);
        g.text(fit(g, Sig.pretty(v.name[t]), Gfx.SEMIBOLD, 14, r - x), x, y + 24, Gfx.SEMIBOLD, 14, Draw.SUBTLE, Gfx.LEFT);

        float k = Settings.SCALES[scaleIdx];
        float val = v.value[t] * k;
        Draw.num(g, v.count[t] > 0 ? compact(val) : "–", x, y + 70, Gfx.BOLD, 36, Draw.WHITE, Gfx.LEFT);

        float cw = (r - x - 4 * 4) / 5, cy = y + 86;
        for (int i = 0; i < 5; i++) {
            float cl = x + i * (cw + 4);
            boolean on = i == scaleIdx;
            g.roundRect(cl, cy, cl + cw, cy + 28, 8, on ? 0x33FFFFFF : 0x12FFFFFF);
            g.text(SCALE_SHORT[i], cl + cw / 2, cy + 18.5f, Gfx.SEMIBOLD, 12, on ? Draw.WHITE : Draw.LABEL, Gfx.CENTER);
            a.hit(ID_SCALE + i, cl, cy - 6, cl + cw, cy + 34);
        }

        float sy = cy + 40;
        g.roundRect(x, sy, r, sy + 60, 10, 0x0AFFFFFF);
        Draw.spark(g, v, t, k, x + 6, sy + 6, r - 6, sy + 54, Draw.ORANGE, Vehicle.HIST);

        float ry = sy + 82;
        kv(g, x, r, ry, "Min", v.count[t] > 0 ? compact(v.min[t] * k) : "–");
        kv(g, x, r, ry + 20, "Max", v.count[t] > 0 ? compact(v.max[t] * k) : "–");
        kv(g, x, r, ry + 40, "Events", Units.group(v.count[t]));

        boolean isHero = a.s.heroType == t;
        float bt = App.B - 58;
        g.roundRect(x, bt, r, bt + 44, 12, isHero ? 0x24FFFFFF : a.accent());
        g.text(isHero ? "Back to power on Home" : "Show on Home", (x + r) / 2, bt + 27, Gfx.SEMIBOLD, 14, isHero ? Draw.WHITE : Draw.onColor(a.accent()), Gfx.CENTER);
        a.hit(ID_HOME, x, bt, r, bt + 44);
    }

    public void tap(App a, int id) {
        if (id == ID_CHANGED) { changedOnly = !changedOnly; scroll = 0; }
        else if (id == ID_RESET) a.v.resetPeaks();
        else if (id >= ID_SCALE && id < ID_SCALE + 5) scaleIdx = id - ID_SCALE;
        else if (id == ID_HOME && selected >= 0) {
            if (a.s.heroType == selected) a.s.heroType = -1;
            else { a.s.heroType = selected; a.s.heroScaleIdx = scaleIdx; }
            a.s.save();
        } else if (id >= ID_ROW && id < ID_ROW + Vehicle.N) {
            selected = id - ID_ROW;
            scaleIdx = a.s.heroType == selected ? a.s.heroScaleIdx : 0;
        }
    }

    public void drag(App a, float dy) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - dy));
    }

    private static float button(App a, Gfx g, float right, String text, boolean on, int id) {
        float w = g.textWidth(text, Gfx.SEMIBOLD, 12) + 26;
        g.roundRect(right - w, App.T, right, App.T + 30, 15, on ? 0x2EFFFFFF : 0x14FFFFFF);
        g.strokeRoundRect(right - w, App.T, right, App.T + 30, 15, 1, 0x1FFFFFFF);
        g.text(text, right - w / 2, App.T + 19.5f, Gfx.SEMIBOLD, 12, Draw.WHITE, Gfx.CENTER);
        a.hit(id, right - w, App.T - 8, right, App.T + 40);
        return w;
    }

    private static void kv(Gfx g, float l, float r, float y, String k, String v) {
        g.text(k, l, y, Gfx.MEDIUM, 12, Draw.LABEL, Gfx.LEFT);
        g.text(v, r, y, Gfx.MONO, 12, Draw.WHITE, Gfx.RIGHT);
    }

    /** Short numeric text: integers stay whole, others get up to three decimals. */
    static String compact(float f) { return ascii(compactRaw(f)); }

    /** Monospace system fonts may lack the true minus and dash glyphs. */
    private static String ascii(String s) { return s.replace('−', '-').replace('–', '-'); }

    private static String compactRaw(float f) {
        if (Float.isNaN(f)) return "–";
        if (Math.abs(f - Math.round(f)) < 1e-4f && Math.abs(f) < 1e7f) return Units.fmt(f, 0);
        if (Math.abs(f) >= 1000) return Units.fmt(f, 0);
        if (Math.abs(f) >= 100) return Units.fmt(f, 1);
        if (Math.abs(f) >= 10) return Units.fmt(f, 2);
        return Units.fmt(f, 3);
    }

    /** Truncates text with an ellipsis to fit a width. */
    static String fit(Gfx g, String s, int font, float size, float w) {
        if (g.textWidth(s, font, size) <= w) return s;
        while (s.length() > 1 && g.textWidth(s + "…", font, size) > w) s = s.substring(0, s.length() - 1);
        return s.trim() + "…";
    }
}
