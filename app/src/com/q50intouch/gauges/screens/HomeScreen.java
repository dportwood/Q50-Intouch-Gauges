package com.q50intouch.gauges.screens;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Settings;
import com.q50intouch.gauges.core.Sig;
import com.q50intouch.gauges.core.Units;
import com.q50intouch.gauges.core.Vehicle;

/** Dashboard: hero gauge (engine power, or any sensor mapped in Data Explorer), temps, gear, range. */
public final class HomeScreen extends Screen {
    public String title() { return "Dashboard"; }
    public int icon() { return Draw.IC_HOME; }

    public void draw(App a, Gfx g) {
        Vehicle v = a.v;
        Units u = a.u;
        float top = header(g, "Dashboard");
        statusPills(a, g);

        float gap = 12, total = App.R - App.L - 2 * gap;
        float c1 = total * 1.25f / 3.25f, c2 = (total - c1) / 2;
        float x1 = App.L, x2 = x1 + c1 + gap, x3 = x2 + c2 + gap;
        float rowH = (App.B - top - gap) / 2;
        float y2 = top + rowH + gap;

        hero(a, g, x1, top, x1 + c1, App.B);
        tempCard(a, g, x2, top, x2 + c2, top + rowH, "Oil temp", v.oilC(), 40, 150, 130, Draw.ORANGE, "oil");
        tempCard(a, g, x3, top, App.R, top + rowH, "Coolant", v.coolantC(), 40, 130, 110, Draw.CYAN, "coolant");

        // gear and speed
        Draw.card(g, x2, y2, x2 + c2, App.B);
        Draw.label(g, "Gear · Speed", x2 + 16, y2 + 27, Draw.LABEL, Gfx.LEFT);
        String gear = v.has(Sig.GEAR) ? Sig.gearLabel(v.get(Sig.GEAR)) : "–";
        float gw = Draw.numWidth(g, gear, Gfx.XBOLD, 80);
        Draw.num(g, gear, x2 + 16, y2 + 118, Gfx.XBOLD, 80, a.accent(), Gfx.LEFT);
        float spd = a.smooth("home.speed", u.speed(v.speedKmh()));
        Draw.num(g, Units.fmt(spd, 0), x2 + 30 + gw, y2 + 92, Gfx.BOLD, 34, Draw.WHITE, Gfx.LEFT);
        Draw.label(g, u.speedUnit(), x2 + 31 + gw, y2 + 112, Draw.LABEL, Gfx.LEFT);
        float rpm = a.smooth("home.rpm", v.rpm());
        Draw.label(g, "RPM", x2 + 16, App.B - 32, Draw.LABEL, Gfx.LEFT);
        Draw.num(g, Units.group(rpm), x2 + c2 - 16, App.B - 32, Gfx.SEMIBOLD, 13, Draw.WHITE, Gfx.RIGHT);
        Draw.bar(g, x2 + 16, App.B - 22, x2 + c2 - 16, App.B - 16, a.gauge(rpm / 7500f), Draw.WHITE);

        // range
        Draw.card(g, x3, y2, App.R, App.B);
        boolean low = v.has(Sig.FUEL_LOW) && v.get(Sig.FUEL_LOW) > 0;
        Draw.label(g, "Range", x3 + 16, y2 + 27, Draw.LABEL, Gfx.LEFT);
        if (low) Draw.label(g, "Fuel low", App.R - 16, y2 + 27, Draw.ORANGE_TEXT, Gfx.RIGHT);
        float range = v.has(Sig.RANGE) ? u.dist(v.get(Sig.RANGE)) : Float.NaN;
        float rw = Draw.num(g, Units.fmt(range, 0), x3 + 16, y2 + 84, Gfx.BOLD, 40, Draw.WHITE, Gfx.LEFT);
        Draw.label(g, u.distUnit() + " to empty", x3 + 24 + rw, y2 + 84, Draw.LABEL, Gfx.LEFT);
        Draw.bar(g, x3 + 16, y2 + 102, App.R - 16, y2 + 108,
                a.gauge(v.has(Sig.RANGE) ? v.get(Sig.RANGE) / 650f : Float.NaN), low ? Draw.ORANGE : Draw.GREEN);
        Draw.label(g, "Odometer", x3 + 16, App.B - 20, Draw.LABEL, Gfx.LEFT);
        String odo = v.has(Sig.ODOMETER) ? Units.group(u.dist(v.get(Sig.ODOMETER))) + " " + u.distUnit() : "–";
        g.text(odo, App.R - 16, App.B - 20, Gfx.SEMIBOLD, 13, Draw.WHITE, Gfx.RIGHT);
    }

    private void statusPills(App a, Gfx g) {
        Vehicle v = a.v;
        float x = App.R;
        float oil = v.oilC();
        if (!Float.isNaN(oil)) {
            boolean warm = oil >= 70;
            x -= Draw.pill(g, warm ? "Warmed up" : "Warming up", x, App.T + 2, warm ? Draw.GREEN_TEXT : Draw.CYAN,
                    warm ? 0x2630D158 : 0x2664D2FF, true, Gfx.RIGHT) + 8;
        }
        if (v.has(Sig.HAND_BRAKE) && v.get(Sig.HAND_BRAKE) > 0) {
            x -= Draw.pill(g, "Parking brake", x, App.T + 2, Draw.ORANGE_TEXT, 0x29FF9F0A, false, Gfx.RIGHT) + 8;
        }
        if (v.has(Sig.GEAR) && Sig.isManual(v.get(Sig.GEAR))) {
            Draw.pill(g, "Manual", x, App.T + 2, Draw.RED_TEXT, 0x2EFF453A, false, Gfx.RIGHT);
        }
    }

    /**
     * HP and torque meter, Apple Activity style: outer ring horsepower, inner ring torque,
     * both scaled to the selected engine. Calculated from torque x rpm when the car does
     * not send power itself.
     */
    private void powerTorque(App a, Gfx g, float l, float t, float r, float b) {
        Vehicle v = a.v;
        Units u = a.u;
        Settings s = a.s;
        float hp = a.smooth("home.hp", u.power(v.powerKw()));
        float tq = a.smooth("home.tq", u.torque(v.torqueNm()));
        float hpMax = u.power(s.maxKw()), tqMax = u.torque(s.maxNm());
        int tqColor = Draw.ORANGE;
        float cx = (l + r) / 2, cy = t + 150;

        Draw.card(g, l, t, r, b);
        Draw.label(g, "Power · Torque", l + 18, t + 29, Draw.LABEL, Gfx.LEFT);
        if (v.powerCalculated()) Draw.label(g, "Calculated", r - 18, t + 29, Draw.DIM, Gfx.RIGHT);
        Draw.ring(g, cx, cy, 90, 13, a.gauge(hp / hpMax), a.accent(), Float.NaN);
        Draw.ring(g, cx, cy, 68, 11, a.gauge(tq / tqMax), tqColor, Float.NaN);
        Draw.num(g, Units.fmt(hp, 0), cx, cy + 8, Gfx.BOLD, 46, Draw.WHITE, Gfx.CENTER);
        Draw.label(g, u.powerUnit(), cx, cy + 28, a.accent(), Gfx.CENTER);
        Draw.num(g, Units.fmt(tq, 0), cx - 4, cy + 76, Gfx.BOLD, 18, tqColor, Gfx.RIGHT);
        Draw.label(g, u.torqueUnit(), cx + 2, cy + 76, Draw.LABEL, Gfx.LEFT);

        // peaks and throttle
        float pk = u.power(v.peakPowerKw), pt = u.torque(v.peakTorqueNm);
        float y1 = b - 112;
        Draw.label(g, "Peak power", l + 18, y1, Draw.LABEL, Gfx.LEFT);
        Draw.num(g, (v.peakPowerKw > 0 ? Units.fmt(pk, 0) : "–") + " " + u.powerUnit(), r - 18, y1, Gfx.SEMIBOLD, 13, a.accent(), Gfx.RIGHT);
        Draw.label(g, "Peak torque", l + 18, y1 + 24, Draw.LABEL, Gfx.LEFT);
        Draw.num(g, (v.peakTorqueNm > 0 ? Units.fmt(pt, 0) : "–") + " " + u.torqueUnit(), r - 18, y1 + 24, Gfx.SEMIBOLD, 13, tqColor, Gfx.RIGHT);
        float thr = a.smooth("home.thr", v.throttlePct());
        Draw.label(g, "Throttle", l + 18, b - 40, Draw.LABEL, Gfx.LEFT);
        Draw.num(g, Units.fmt(thr, 0) + "%", r - 18, b - 40, Gfx.SEMIBOLD, 13, Draw.WHITE, Gfx.RIGHT);
        Draw.bar(g, l + 18, b - 28, r - 18, b - 20, thr / 100f, Draw.WHITE);
    }

    private void hero(App a, Gfx g, float l, float t, float r, float b) {
        Vehicle v = a.v;
        Units u = a.u;
        Settings s = a.s;
        if (!(s.heroType >= 0 && v.declared[s.heroType])) { powerTorque(a, g, l, t, r, b); return; }
        String label, unit;
        float value, lo, hi, peak;
        int dec = 0;
        if (s.heroType >= 0 && v.declared[s.heroType]) {
            float k = Settings.SCALES[s.heroScaleIdx];
            label = Sig.pretty(v.name[s.heroType]);
            if (label.length() > 22) label = label.substring(0, 22);
            unit = Settings.SCALE_NAMES[s.heroScaleIdx].equals("MPa→psi") ? "psi" : "";
            value = v.get(s.heroType) * k;
            lo = Math.min(0, v.min[s.heroType] * k);
            hi = v.max[s.heroType] * k;
            if (!(hi > lo)) hi = lo + 1;
            hi += (hi - lo) * 0.1f;
            peak = v.max[s.heroType] * k;
            dec = Math.abs(hi - lo) < 20 ? 1 : 0;
        } else {
            label = "Power";
            unit = u.powerUnit();
            value = u.power(v.powerKw());
            lo = 0;
            hi = s.metric ? 330 : 450;
            peak = Float.isNaN(v.max[Sig.POWER]) ? Float.NaN : u.power(v.max[Sig.POWER] * 1.0472e-4f);
        }
        float shown = a.smooth("home.hero", value);
        float cx = (l + r) / 2, cy = t + 150, rad = 88;

        Draw.card(g, l, t, r, b);
        Draw.label(g, label, l + 18, t + 29, Draw.LABEL, Gfx.LEFT);
        if (!Float.isNaN(peak)) Draw.label(g, "Peak " + Units.fmt(peak, dec), r - 18, t + 29, a.accent(), Gfx.RIGHT);
        Draw.ring(g, cx, cy, rad, 14, a.gauge((shown - lo) / (hi - lo)), a.accent(), Float.NaN);
        Draw.num(g, Units.fmt(shown, dec), cx, cy + 18, Gfx.BOLD, 56, Draw.WHITE, Gfx.CENTER);
        Draw.label(g, unit, cx, cy + 44, Draw.LABEL, Gfx.CENTER);
        g.text(Units.fmt(lo, 0), cx - 62, cy + 86, Gfx.MEDIUM, 12, Draw.DIM, Gfx.CENTER);
        g.text(Units.fmt(hi, 0), cx + 62, cy + 86, Gfx.MEDIUM, 12, Draw.DIM, Gfx.CENTER);

        float thr = a.smooth("home.thr", v.throttlePct());
        Draw.label(g, "Throttle", l + 18, b - 74, Draw.LABEL, Gfx.LEFT);
        Draw.num(g, Units.fmt(thr, 0) + "%", r - 18, b - 74, Gfx.SEMIBOLD, 13, Draw.WHITE, Gfx.RIGHT);
        Draw.bar(g, l + 18, b - 62, r - 18, b - 54, thr / 100f, Draw.WHITE);
        Draw.label(g, "Torque", l + 18, b - 22, Draw.LABEL, Gfx.LEFT);
        float tq = a.smooth("home.tq", u.torque(v.torqueNm()));
        Draw.num(g, Units.fmt(tq, 0) + " " + u.torqueUnit(), r - 18, b - 22, Gfx.SEMIBOLD, 13, Draw.WHITE, Gfx.RIGHT);
    }

    static void tempCard(App a, Gfx g, float l, float t, float r, float b, String name, float celsius,
                         float lo, float hi, float hot, int color, String key) {
        Draw.card(g, l, t, r, b);
        Draw.label(g, name, l + 16, t + 27, Draw.LABEL, Gfx.LEFT);
        String st;
        int sc;
        if (Float.isNaN(celsius)) { st = "–"; sc = Draw.LABEL; }
        else if (celsius < 60) { st = "Cold"; sc = Draw.CYAN; }
        else if (celsius >= hot) { st = "Hot"; sc = Draw.RED_TEXT; }
        else { st = "OK"; sc = Draw.GREEN_TEXT; }
        Draw.label(g, st, r - 16, t + 27, sc, Gfx.RIGHT);
        float cx = (l + r) / 2, cy = t + 112;
        float shown = a.smooth(key, celsius);
        Draw.ring(g, cx, cy, 50, 10, a.gauge((shown - lo) / (hi - lo)), color, (hot - lo) / (hi - lo));
        Draw.num(g, Units.fmt(a.u.temp(shown), 0), cx, cy + 10, Gfx.BOLD, 34, Draw.WHITE, Gfx.CENTER);
        Draw.label(g, a.u.tempUnit(), cx, cy + 30, Draw.LABEL, Gfx.CENTER);
    }
}
