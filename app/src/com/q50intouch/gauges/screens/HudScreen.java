package com.q50intouch.gauges.screens;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Sig;
import com.q50intouch.gauges.core.Traction;
import com.q50intouch.gauges.core.Units;
import com.q50intouch.gauges.core.Vehicle;

/** Race HUD: shift lights, a huge gear number, speed and RPM. */
public final class HudScreen extends Screen {
    public String title() { return "Race HUD"; }
    public int icon() { return Draw.IC_HUD; }

    public void draw(App a, Gfx g) {
        Vehicle v = a.v;
        Units u = a.u;
        float rpm = v.rpm();
        float shift = a.s.shiftRpm;

        // shift lights: 15 segments from 60% of the shift point; all flash at the shift point
        int segs = 15;
        float lit = Float.isNaN(rpm) ? 0 : (rpm - shift * 0.6f) / (shift * 0.4f) * segs;
        boolean flash = !Float.isNaN(rpm) && rpm >= shift && (a.now() / 90) % 2 == 0;
        float gap = 5, sw = (App.R - App.L - gap * (segs - 1)) / segs;
        for (int i = 0; i < segs; i++) {
            float l = App.L + i * (sw + gap);
            int c;
            if (rpm >= shift) c = flash ? a.accent() : 0x14FFFFFF;
            else if (i < lit) c = i < 6 ? Draw.GREEN : (i < 9 ? Draw.YELLOW : (i < 10 ? Draw.ORANGE : Draw.RED));
            else c = 0x14FFFFFF;
            g.roundRect(l, App.T, l + sw, App.T + 20, 6, c);
        }

        float ct = App.T + 32, cb = App.B - 88;
        Draw.card(g, App.L, ct, App.R, cb);
        float w = App.R - App.L - 40, c1 = w / 3.1f, c2 = w * 1.1f / 3.1f;
        float x1 = App.L + 20 + c1 / 2, x2 = App.L + 20 + c1 + c2 / 2, x3 = App.L + 20 + c1 + c2 + c1 / 2;
        float mid = (ct + cb) / 2;

        Draw.label(g, "Speed", x1, mid - 58, Draw.LABEL, Gfx.CENTER);
        Draw.num(g, Units.fmt(a.smooth("hud.spd", u.speed(v.speedKmh())), 0), x1, mid + 30, Gfx.BOLD, 84, Draw.WHITE, Gfx.CENTER);
        Draw.label(g, u.speedUnit(), x1, mid + 58, Draw.LABEL, Gfx.CENTER);

        float gearRaw = v.get(Sig.GEAR);
        String gear = Float.isNaN(gearRaw) ? "–" : Sig.gearLabel(gearRaw);
        String mode = Float.isNaN(gearRaw) ? null : (Sig.isManual(gearRaw) ? "MANUAL" : "AUTO");
        if (mode != null) Draw.pill(g, mode, x2, mid - 112, Draw.onColor(a.accent()), a.accent(), false, Gfx.CENTER);
        Draw.num(g, gear, x2, mid + 76, Gfx.XBOLD, 210, Draw.WHITE, Gfx.CENTER);

        float shownRpm = a.smooth("hud.rpm", rpm);
        Draw.label(g, "RPM", x3, mid - 58, Draw.LABEL, Gfx.CENTER);
        int rc = !Float.isNaN(rpm) && rpm >= shift * 0.9f ? Draw.RED : Draw.ORANGE;
        Draw.num(g, Units.fmt(shownRpm, 0), x3, mid + 30, Gfx.BOLD, 84, rc, Gfx.CENTER);
        Draw.label(g, "Shift at " + Units.group(shift), x3, mid + 58, Draw.LABEL, Gfx.CENTER);

        float tg = 12, tw = (App.R - App.L - 3 * tg) / 4, tt = App.B - 76;
        float x = App.L;
        small(g, x, tt, x + tw, "Power", Units.fmt(a.smooth("hud.pw", u.power(v.powerKw())), 0), u.powerUnit());
        x += tw + tg;
        small(g, x, tt, x + tw, "Oil", Units.fmt(u.temp(v.oilC()), 0), u.tempUnit());
        x += tw + tg;
        small(g, x, tt, x + tw, "Coolant", Units.fmt(u.temp(v.coolantC()), 0), u.tempUnit());
        x += tw + tg;
        // traction: estimated wheel slip, coloured by Grip / Slip / Wheelspin
        Traction tr = a.traction;
        int tc = Traction.statusColor(tr.status);
        float slip = a.smooth("hud.slip", tr.slipPct);
        Draw.card(g, x, tt, App.R, App.B);
        Draw.label(g, "Traction", x + 14, tt + 25, Draw.LABEL, Gfx.LEFT);
        if (tr.status != Traction.UNKNOWN) Draw.label(g, Traction.shortName(tr.status), App.R - 14, tt + 25, tc, Gfx.RIGHT);
        Draw.valueUnit(g, Float.isNaN(slip) ? "–" : Units.fmt(slip, 0), "%", x + 14, App.B - 22, 24,
                tr.status == Traction.SPIN ? Draw.RED_TEXT : Draw.WHITE, Gfx.LEFT);
        Draw.bar(g, x + 70, App.B - 30, App.R - 14, App.B - 24, Float.isNaN(slip) ? Float.NaN : slip / 25f, tc);
    }

    private static void small(Gfx g, float l, float t, float r, String name, String value, String unit) {
        Draw.card(g, l, t, r, App.B);
        Draw.label(g, name, l + 14, t + 25, Draw.LABEL, Gfx.LEFT);
        Draw.valueUnit(g, value, unit, l + 14, App.B - 16, 24, Draw.WHITE, Gfx.LEFT);
    }
}
