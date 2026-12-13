package com.q50intouch.gauges.screens;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Sig;
import com.q50intouch.gauges.core.Units;
import com.q50intouch.gauges.core.Vehicle;

/** Engine: oil temp, coolant and oil pressure rings with min/max, plus live sparklines. */
public final class EngineScreen extends Screen {
    private static final int ID_IMPERIAL = 100, ID_METRIC = 101;

    public String title() { return "Engine"; }
    public int icon() { return Draw.IC_ENGINE; }

    public void draw(App a, Gfx g) {
        Vehicle v = a.v;
        Units u = a.u;
        float top = header(g, "Engine");
        unitsToggle(a, g, ID_IMPERIAL, ID_METRIC);

        float gap = 12, w3 = (App.R - App.L - 2 * gap) / 3, ringB = top + 250;
        float x = App.L;
        // oil temp, coolant: celsius ranges; oil pressure in kPa
        ringCard(a, g, x, top, x + w3, ringB, "Oil temp", u.tempUnit(), v.oilC(), 40, 150, 130f, Draw.ORANGE,
                v.min[Sig.OIL_TEMP], v.max[Sig.OIL_TEMP], 0, "eng.oil", 0);
        x += w3 + gap;
        ringCard(a, g, x, top, x + w3, ringB, "Coolant", u.tempUnit(), v.coolantC(), 40, 130, 110f, Draw.CYAN,
                v.min[Sig.COOLANT], v.max[Sig.COOLANT], 0, "eng.cool", 0);
        x += w3 + gap;
        boolean oilP = v.hasOilPressure();     // the VQ37 has no oil pressure sender: show torque instead
        if (oilP) {
            float mn = v.min[Sig.OIL_PRESSURE] * 1000f, mx = v.max[Sig.OIL_PRESSURE] * 1000f;
            ringCard(a, g, x, top, App.R, ringB, "Oil pressure", u.oilUnit(), v.oilKpa(), 0, 700, Float.NaN, Draw.WHITE,
                    mn, mx, 1, "eng.oilp", u.metric ? 1 : 0);
        } else {
            ringCard(a, g, x, top, App.R, ringB, "Torque", u.torqueUnit(), v.torqueNm(), 0, a.s.maxNm(), Float.NaN, Draw.ORANGE,
                    Float.NaN, v.peakTorqueNm > 0 ? v.peakTorqueNm : Float.NaN, 2, "eng.tqring", 0);
        }

        float w4 = (App.R - App.L - 3 * gap) / 4, tt = ringB + gap;
        x = App.L;
        tile(a, g, x, tt, x + w4, App.B, "RPM", Units.group(a.smooth("eng.rpm", v.rpm())), "", Sig.RPM, 1f, Draw.WHITE);
        x += w4 + gap;
        if (oilP) {
            tile(a, g, x, tt, x + w4, App.B, "Torque", Units.fmt(a.smooth("eng.tq", u.torque(v.torqueNm())), 0), u.torqueUnit(),
                    v.has(Sig.TORQUE) ? Sig.TORQUE : Sig.POWER, 1f, Draw.ORANGE);
        } else {
            tile(a, g, x, tt, x + w4, App.B, "Speed", Units.fmt(a.smooth("eng.spd", u.speed(v.speedKmh())), 0), u.speedUnit(),
                    Sig.SPEED, 1f, Draw.CYAN);
        }
        x += w4 + gap;
        tile(a, g, x, tt, x + w4, App.B, "Power", Units.fmt(a.smooth("eng.pw", u.power(v.powerKw())), 0), u.powerUnit(),
                v.has(Sig.POWER) ? Sig.POWER : Sig.TORQUE, 1f, a.accent());
        x += w4 + gap;
        tile(a, g, x, tt, App.R, App.B, "Throttle", Units.fmt(a.smooth("eng.thr", v.throttlePct()), 0), "%",
                Sig.ACCEL_PEDAL, 1f, Draw.GREEN);
    }

    public void tap(App a, int id) {
        if (id == ID_IMPERIAL || id == ID_METRIC) {
            a.s.metric = id == ID_METRIC;
            a.s.save();
        }
    }

    /** Segmented imperial/metric control at the top right. */
    static void unitsToggle(App a, Gfx g, int idImperial, int idMetric) {
        String i1 = "°F · psi", i2 = "°C · bar";
        float w1 = g.textWidth(i1, Gfx.SEMIBOLD, 12) + 24, w2 = g.textWidth(i2, Gfx.SEMIBOLD, 12) + 24;
        float r = App.R, l = r - w1 - w2 - 6, t = App.T, b = App.T + 30;
        g.roundRect(l, t, r, b, 10, 0x14FFFFFF);
        boolean m = a.s.metric;
        float sx = m ? l + 3 + w1 : l + 3;
        g.roundRect(sx, t + 3, sx + (m ? w2 : w1), b - 3, 8, 0x2EFFFFFF);
        g.text(i1, l + 3 + w1 / 2, t + 19.5f, Gfx.SEMIBOLD, 12, m ? Draw.LABEL : Draw.WHITE, Gfx.CENTER);
        g.text(i2, l + 3 + w1 + w2 / 2, t + 19.5f, Gfx.SEMIBOLD, 12, m ? Draw.WHITE : Draw.LABEL, Gfx.CENTER);
        a.hit(idImperial, l, t - 8, l + 3 + w1, b + 8);
        a.hit(idMetric, l + 3 + w1, t - 8, r, b + 8);
    }

    private static void ringCard(App a, Gfx g, float l, float t, float r, float b, String name, String unit, float base,
                                 float lo, float hi, float redFrom, int color, float min, float max, int kind, String key, int dec) {
        Units u = a.u;
        Draw.card(g, l, t, r, b);
        Draw.label(g, name, l + 16, t + 27, Draw.LABEL, Gfx.LEFT);
        Draw.label(g, unit, r - 16, t + 27, Draw.LABEL, Gfx.RIGHT);
        float cx = (l + r) / 2, cy = t + 126;
        float shown = a.smooth(key, base);
        float red = Float.isNaN(redFrom) ? Float.NaN : (redFrom - lo) / (hi - lo);
        Draw.ring(g, cx, cy, 68, 13, a.gauge((shown - lo) / (hi - lo)), color, red);
        Draw.num(g, Units.fmt(conv(u, kind, shown), dec), cx, cy + 15, Gfx.BOLD, 44, Draw.WHITE, Gfx.CENTER);
        Draw.label(g, "Min " + Units.fmt(conv(u, kind, min), dec), l + 16, b - 18, Draw.LABEL, Gfx.LEFT);
        boolean hotPeak = !Float.isNaN(redFrom) && max >= redFrom;
        Draw.label(g, "Max " + Units.fmt(conv(u, kind, max), dec), r - 16, b - 18, hotPeak ? Draw.RED_TEXT : Draw.LABEL, Gfx.RIGHT);
    }

    private static float conv(Units u, int kind, float v) { return kind == 0 ? u.temp(v) : (kind == 1 ? u.oil(v) : u.torque(v)); }

    private static void tile(App a, Gfx g, float l, float t, float r, float b, String name, String value, String unit,
                             int type, float scale, int color) {
        Draw.card(g, l, t, r, b);
        Draw.label(g, name, l + 14, t + 25, Draw.LABEL, Gfx.LEFT);
        Draw.valueUnit(g, value, unit.length() == 0 ? null : unit, l + 14, t + 60, 28, Draw.WHITE, Gfx.LEFT);
        Draw.spark(g, a.v, type, scale, l + 14, b - 44, r - 14, b - 14, color, 100);
    }
}
