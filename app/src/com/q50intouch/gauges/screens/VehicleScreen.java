package com.q50intouch.gauges.screens;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Screen;
import com.q50intouch.gauges.core.Sig;
import com.q50intouch.gauges.core.Units;
import com.q50intouch.gauges.core.Vehicle;

/** Vehicle: tire pressures on a top-down car, and a list of body and trip status. */
public final class VehicleScreen extends Screen {
    public String title() { return "Vehicle"; }
    public int icon() { return Draw.IC_TIRE; }

    public void draw(App a, Gfx g) {
        Vehicle v = a.v;
        Units u = a.u;
        float top = header(g, "Vehicle");
        float target = a.s.tireTargetPsi();

        int lows = 0;
        boolean[] low = new boolean[4];
        for (int i = 0; i < 4; i++) {
            float p = v.tirePsi(i);
            low[i] = !Float.isNaN(p) && p < target - 3;
            if (low[i]) lows++;
        }
        boolean fuelLow = v.has(Sig.FUEL_LOW) && v.get(Sig.FUEL_LOW) > 0;
        int alerts = lows + (fuelLow ? 1 : 0);
        if (alerts > 0) Draw.pill(g, alerts + (alerts == 1 ? " alert" : " alerts"), App.R, App.T + 2, Draw.ORANGE_TEXT, 0x29FF9F0A, false, Gfx.RIGHT);
        else if (v.tiresWaiting()) Draw.pill(g, "Tire sensors wake once you drive", App.R, App.T + 2, Draw.LABEL, 0x14FFFFFF, true, Gfx.RIGHT);
        else Draw.pill(g, "All good", App.R, App.T + 2, Draw.GREEN_TEXT, 0x2630D158, true, Gfx.RIGHT);

        // tire card
        float l = App.L, r = l + 300, b = App.B;
        Draw.card(g, l, top, r, b);
        Draw.label(g, "Tire pressure", l + 16, top + 27, Draw.LABEL, Gfx.LEFT);
        Draw.label(g, "Target " + Units.fmt(u.tire(target), u.metric ? 1 : 0) + " " + u.tireUnit(), r - 16, top + 27, Draw.LABEL, Gfx.RIGHT);
        float cx = (l + r) / 2, ct = top + 44;
        car(g, cx, ct, low);
        String[] names = {"FL", "FR", "RL", "RR"};
        for (int i = 0; i < 4; i++) {
            float p = v.tirePsi(i);
            boolean left = i % 2 == 0;
            float x = left ? l + 16 : r - 16;
            float y = i < 2 ? ct + 64 : ct + 266;
            int col = low[i] ? Draw.ORANGE : Draw.WHITE;
            Draw.num(g, Units.fmt(u.tire(p), u.metric ? 2 : 0), x, y, Gfx.BOLD, 30, col, left ? Gfx.LEFT : Gfx.RIGHT);
            Draw.label(g, names[i] + (low[i] ? " low" : " " + u.tireUnit()), x, y + 18, low[i] ? Draw.ORANGE_TEXT : Draw.LABEL,
                    left ? Gfx.LEFT : Gfx.RIGHT);
        }

        // status list
        float lx = r + 12;
        Draw.card(g, lx, top, App.R, b);
        float rowH = 44, y = top + 4;
        String odo = v.has(Sig.ODOMETER) ? Units.group(u.dist(v.get(Sig.ODOMETER))) + " " + u.distUnit() : "–";
        String range = v.has(Sig.RANGE) ? Units.fmt(u.dist(v.get(Sig.RANGE)), 0) + " " + u.distUnit() : "–";
        String gear = v.has(Sig.GEAR) ? Sig.gearLabel(v.get(Sig.GEAR)) + (Sig.isManual(v.get(Sig.GEAR)) ? " · manual" : "") : "–";
        boolean hb = v.has(Sig.HAND_BRAKE) && v.get(Sig.HAND_BRAKE) > 0;
        String lights = v.has(Sig.ILLUMI) ? (v.get(Sig.ILLUMI) > 0 ? "Night" : "Day") : "–";
        int live = v.liveCount(a.now());
        row(g, lx, y, Draw.IC_ROAD, 0xFF8E8E93, "Odometer", odo, Draw.WHITE, true); y += rowH;
        row(g, lx, y, Draw.IC_FUEL, fuelLow ? Draw.ORANGE : Draw.GREEN, "Range", range, Draw.WHITE, true); y += rowH;
        row(g, lx, y, Draw.IC_FUEL, fuelLow ? Draw.ORANGE : Draw.GREEN, "Fuel level", v.has(Sig.FUEL_LOW) ? (fuelLow ? "Low" : "OK") : "–",
                fuelLow ? Draw.ORANGE_TEXT : Draw.GREEN_TEXT, true); y += rowH;
        row(g, lx, y, Draw.IC_BRAKE, hb ? Draw.ORANGE : Draw.RED, "Parking brake", v.has(Sig.HAND_BRAKE) ? (hb ? "On" : "Off") : "–",
                hb ? Draw.ORANGE_TEXT : Draw.LABEL, true); y += rowH;
        int doors = v.has(Sig.DOOR_SW) ? Math.round(v.get(Sig.DOOR_SW)) : -1;
        row(g, lx, y, Draw.IC_DOOR, doors > 0 ? Draw.ORANGE : Draw.GREEN, "Doors & trunk", doors < 0 ? "–" : (doors == 0 ? "All closed" : "Open · code " + doors),
                doors > 0 ? Draw.ORANGE_TEXT : (doors == 0 ? Draw.GREEN_TEXT : Draw.LABEL), true); y += rowH;
        int flash = v.has(Sig.FLASH_INDICATOR) ? Math.round(v.get(Sig.FLASH_INDICATOR)) : -1;
        row(g, lx, y, Draw.IC_SIGNAL, flash > 0 ? Draw.GREEN : 0xFF8E8E93, "Turn signals", flash < 0 ? "–" : (flash == 0 ? "Off" : "On · code " + flash),
                flash > 0 ? Draw.GREEN_TEXT : Draw.LABEL, true); y += rowH;
        row(g, lx, y, Draw.IC_GEAR, Draw.PURPLE, "Gear selector", gear, Draw.LABEL, true); y += rowH;
        if (v.has(Sig.ILLUMI)) { row(g, lx, y, Draw.IC_LIGHT, Draw.YELLOW, "Dash lighting", lights, Draw.LABEL, true); y += rowH; }
        row(g, lx, y, Draw.IC_PULSE, Draw.CYAN, "Signals live", live + " of " + v.declaredCount(), Draw.LABEL, false);
    }

    private static void row(Gfx g, float l, float y, int icon, int tint, String name, String value, int valueColor, boolean divider) {
        g.roundRect(l + 14, y + 8, l + 42, y + 36, 8, tint);
        Draw.icon(g, icon, l + 28, y + 22, 17, 0xFF000000);
        g.text(name, l + 54, y + 27.5f, Gfx.MEDIUM, 15, Draw.WHITE, Gfx.LEFT);
        Draw.num(g, value, App.R - 14, y + 27.5f, Gfx.SEMIBOLD, 15, valueColor, Gfx.RIGHT);
        if (divider) g.rect(l + 14, y + 43, App.R - 14, y + 44, 0x12FFFFFF);
    }

    /** Top-down car, 68 x 296, tires highlighted when low. Order FL, FR, RL, RR. */
    private static void car(Gfx g, float cx, float t, boolean[] low) {
        int tire = 0xFF3A3A3C;
        g.roundRect(cx - 30, t + 22, cx - 14, t + 66, 6, low[0] ? Draw.ORANGE : tire);
        g.roundRect(cx + 14, t + 22, cx + 30, t + 66, 6, low[1] ? Draw.ORANGE : tire);
        g.roundRect(cx - 30, t + 224, cx - 14, t + 268, 6, low[2] ? Draw.ORANGE : tire);
        g.roundRect(cx + 14, t + 224, cx + 30, t + 268, 6, low[3] ? Draw.ORANGE : tire);
        g.roundRect(cx - 34, t, cx + 34, t + 294, 32, 0xFF2C2C2E);
        g.strokeRoundRect(cx - 34, t, cx + 34, t + 294, 32, 1.5f, 0x40FFFFFF);
        float[] ws = {cx - 26, t + 96, cx + 26, t + 96, cx + 20, t + 132, cx - 20, t + 132};
        g.polygon(ws, 4, 0xFF0F0F10);
        float[] rw = {cx - 22, t + 214, cx + 22, t + 214, cx + 18, t + 188, cx - 18, t + 188};
        g.polygon(rw, 4, 0xFF0F0F10);
        g.roundRect(cx - 20, t + 138, cx + 20, t + 182, 8, 0xFF38383A);
    }
}
