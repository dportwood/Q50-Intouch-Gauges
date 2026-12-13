package com.q50intouch.gauges.screens;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Settings;
import com.q50intouch.gauges.core.Textures;
import com.q50intouch.gauges.core.Units;

/** Settings: background, accent colour, units, shift light, tire target and behaviour toggles. */
public final class SettingsScreen extends Screen {
    private static final int ID_BG = 900, ID_ACCENT = 910, ID_UNITS = 920, ID_SHIFT_DOWN = 921, ID_SHIFT_UP = 922,
            ID_TIRE_DOWN = 923, ID_TIRE_UP = 924, ID_SWEEP = 925, ID_DIM = 926, ID_DEMO = 927, ID_ENGINE = 930;

    public String title() { return "Settings"; }
    public int icon() { return Draw.IC_SETTINGS; }

    public void draw(App a, Gfx g) {
        Settings s = a.s;
        float top = header(g, "Settings");
        g.text("v" + com.q50intouch.gauges.core.Version.NAME, App.R, App.T + 22, Gfx.MEDIUM, 12, Draw.DIM, Gfx.RIGHT);
        float split = App.L + (App.R - App.L - 12) * 1.08f / 2.08f;

        // backgrounds
        Draw.card(g, App.L, top, split, App.B);
        Draw.label(g, "Background", App.L + 16, top + 27, Draw.LABEL, Gfx.LEFT);
        float gw = (split - App.L - 32 - 12) / 2, gh = 112;
        for (int i = 0; i < 4; i++) {
            float l = App.L + 16 + (i % 2) * (gw + 12), t = top + 42 + (i / 2) * (gh + 12);
            boolean on = s.background == i;
            g.roundRect(l, t, l + gw, t + gh, 14, 0x0AFFFFFF);
            swatch(g, i, l + 7, t + 7, l + gw - 7, t + gh - 34);
            g.text(Settings.BG_NAMES[i], l + 10, t + gh - 12, Gfx.SEMIBOLD, 13, Draw.WHITE, Gfx.LEFT);
            g.strokeRoundRect(l + 1, t + 1, l + gw - 1, t + gh - 1, 14, 2, on ? a.accent() : 0x14FFFFFF);
            a.hit(ID_BG + i, l, t, l + gw, t + gh);
        }
        g.text("Accent colour", App.L + 16, App.B - 106, Gfx.SEMIBOLD, 11, Draw.LABEL, Gfx.LEFT);
        g.text(Settings.ACCENT_NAMES[s.accent], split - 16, App.B - 106, Gfx.SEMIBOLD, 11, a.accent(), Gfx.RIGHT);
        for (int k = 0; k < Settings.ACCENT_ORDER.length; k++) {
            int i = Settings.ACCENT_ORDER[k];
            float cx = App.L + 16 + 18 + (k % 5) * 50, cy = App.B - 80 + (k / 5) * 44;
            g.circle(cx, cy, 17, Settings.ACCENTS[i]);
            if (s.accent == i) {
                g.strokeCircle(cx, cy, 17, 3, Draw.WHITE);
                g.strokeCircle(cx, cy, 14.5f, 2, 0xFF111113);
            }
            a.hit(ID_ACCENT + i, cx - 25, cy - 22, cx + 25, cy + 22);
        }

        // options list
        float l = split + 12, r = App.R;
        Draw.card(g, l, top, r, App.B);
        float y = top, rowH = 55;
        // engine: sets gauge ranges and the default shift point
        rowLabel(g, l, y, "Engine", Settings.ENGINE_LONG[s.engine]);
        engineSeg(a, g, r - 16, y + 13, s.engine);
        y += rowH; divider(g, l, r, y);
        // units
        rowLabel(g, l, y, "Units", s.metric ? "Metric" : "Imperial");
        seg(a, g, r - 16, y + 13, s.metric);
        y += rowH; divider(g, l, r, y);
        rowLabel(g, l, y, "Shift light", Units.group(s.shiftRpm) + " rpm");
        stepper(a, g, r - 16, y + 12, ID_SHIFT_DOWN, ID_SHIFT_UP);
        y += rowH; divider(g, l, r, y);
        rowLabel(g, l, y, "Tire target", Units.fmt(a.u.tire(s.tireTargetPsi()), s.metric ? 2 : 1) + " " + a.u.tireUnit());
        stepper(a, g, r - 16, y + 12, ID_TIRE_DOWN, ID_TIRE_UP);
        y += rowH; divider(g, l, r, y);
        toggleRow(a, g, l, r, y, "Needle sweep on open", s.sweep, ID_SWEEP);
        y += rowH; divider(g, l, r, y);
        toggleRow(a, g, l, r, y, "Dim with dash lighting", s.dimAtNight, ID_DIM);
        y += rowH; divider(g, l, r, y);
        toggleRow(a, g, l, r, y, "Demo when no car data", s.demoWhenNoData, ID_DEMO);
    }

    public void tap(App a, int id) {
        Settings s = a.s;
        if (id >= ID_BG && id < ID_BG + 4) s.background = id - ID_BG;
        else if (id >= ID_ACCENT && id < ID_ACCENT + Settings.ACCENTS.length) s.accent = id - ID_ACCENT;
        else if (id == ID_UNITS) s.metric = !s.metric;
        else if (id >= ID_ENGINE && id < ID_ENGINE + 3) s.setEngine(id - ID_ENGINE);
        else if (id == ID_SHIFT_DOWN) s.shiftRpm = Math.max(4000, s.shiftRpm - 100);
        else if (id == ID_SHIFT_UP) s.shiftRpm = Math.min(7500, s.shiftRpm + 100);
        else if (id == ID_TIRE_DOWN) s.tireTargetQuarterPsi = Math.max(24 * 4, s.tireTargetQuarterPsi - 2);
        else if (id == ID_TIRE_UP) s.tireTargetQuarterPsi = Math.min(50 * 4, s.tireTargetQuarterPsi + 2);
        else if (id == ID_SWEEP) s.sweep = !s.sweep;
        else if (id == ID_DIM) s.dimAtNight = !s.dimAtNight;
        else if (id == ID_DEMO) s.demoWhenNoData = !s.demoWhenNoData;
        else return;
        s.save();
    }

    private static void swatch(Gfx g, int kind, float l, float t, float r, float b) {
        g.save();
        g.clip(l, t, r, b);
        switch (kind) {
            case Settings.BG_FORGED:
                g.tile("forged", Textures.forged(), Textures.FORGED, Textures.FORGED, l, t, r, b);
                break;
            case Settings.BG_BRUSHED:
                g.tile("brushed", Textures.brushed(), Textures.BRUSH_W, Textures.BRUSH_H, l, t, r, b);
                g.gradientRect(l, t, r, b, 0x1AFFFFFF, 0x66000000, true);
                break;
            case Settings.BG_BLACK:
                g.rect(l, t, r, b, 0xFF000000);
                break;
            default:
                g.tile("twill", Textures.twill(), Textures.TWILL, Textures.TWILL, l, t, r, b);
        }
        g.restore();
    }

    private static void rowLabel(Gfx g, float l, float y, String name, String value) {
        g.text(name, l + 16, y + 25, Gfx.MEDIUM, 15, Draw.WHITE, Gfx.LEFT);
        g.text(value, l + 16, y + 43, Gfx.MEDIUM, 12, Draw.LABEL, Gfx.LEFT);
    }

    private static void divider(Gfx g, float l, float r, float y) { g.rect(l + 16, y, r - 16, y + 1, 0x12FFFFFF); }

    private static void toggleRow(App a, Gfx g, float l, float r, float y, String name, boolean on, int id) {
        g.text(name, l + 16, y + 33, Gfx.MEDIUM, 15, Draw.WHITE, Gfx.LEFT);
        Draw.toggle(g, r - 16 - 46, y + 13, on, a.accent());
        a.hit(id, l, y, r, y + 55);
    }

    private static void seg(App a, Gfx g, float r, float t, boolean metric) {
        float w = 74, l = r - 2 * w - 6;
        g.roundRect(l, t, r, t + 30, 10, 0x14FFFFFF);
        float sx = metric ? l + 3 + w : l + 3;
        g.roundRect(sx, t + 3, sx + w, t + 27, 8, 0x2EFFFFFF);
        g.text("Imperial", l + 3 + w / 2, t + 19.5f, Gfx.SEMIBOLD, 12, metric ? Draw.LABEL : Draw.WHITE, Gfx.CENTER);
        g.text("Metric", l + 3 + w * 1.5f, t + 19.5f, Gfx.SEMIBOLD, 12, metric ? Draw.WHITE : Draw.LABEL, Gfx.CENTER);
        a.hit(ID_UNITS, l, t - 10, r, t + 40);
    }

    private static void engineSeg(App a, Gfx g, float r, float t, int engine) {
        float w = 52, l = r - 3 * w - 6;
        g.roundRect(l, t, r, t + 30, 10, 0x14FFFFFF);
        for (int i = 0; i < 3; i++) {
            float x = l + 3 + i * w;
            if (i == engine) g.roundRect(x, t + 3, x + w, t + 27, 8, 0x2EFFFFFF);
            g.text(Settings.ENGINE_NAMES[i], x + w / 2, t + 19.5f, Gfx.SEMIBOLD, 12, i == engine ? Draw.WHITE : Draw.LABEL, Gfx.CENTER);
            a.hit(ID_ENGINE + i, x, t - 10, x + w, t + 40);
        }
    }

    private static void stepper(App a, Gfx g, float r, float t, int idDown, int idUp) {
        float w = 44, l = r - 2 * w - 1;
        g.roundRect(l, t, r, t + 32, 10, 0x1AFFFFFF);
        g.rect(l + w, t + 7, l + w + 1, t + 25, 0x26FFFFFF);
        g.line(l + w / 2 - 6, t + 16, l + w / 2 + 6, t + 16, 2, Draw.WHITE, true);
        float cx = l + w + 1 + w / 2;
        g.line(cx - 6, t + 16, cx + 6, t + 16, 2, Draw.WHITE, true);
        g.line(cx, t + 10, cx, t + 22, 2, Draw.WHITE, true);
        a.hit(idDown, l, t - 8, l + w, t + 40);
        a.hit(idUp, l + w + 1, t - 8, r, t + 40);
    }
}
