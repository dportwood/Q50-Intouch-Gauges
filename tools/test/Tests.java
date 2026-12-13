import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.PerfTimer;
import com.q50intouch.gauges.core.Settings;
import com.q50intouch.gauges.core.Sig;
import com.q50intouch.gauges.core.Spring;
import com.q50intouch.gauges.core.Store;
import com.q50intouch.gauges.core.Traction;
import com.q50intouch.gauges.core.Units;
import com.q50intouch.gauges.core.Vehicle;

/** Plain-Java test runner (no dependencies). Exit code 1 on any failure. */
public final class Tests {
    private static int run, failed;

    public static void main(String[] args) throws Exception {
        Java2DGfx.loadFonts(new File(args.length > 0 ? args[0] : "app/assets/fonts"));
        units();
        spring();
        vehicle();
        powerTorque();
        traction();
        gears();
        timerZeroSixty();
        timerQuarterAndBraking();
        timerHistory();
        appSmoke();
        System.out.println(run + " checks, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean ok) {
        run++;
        if (!ok) { failed++; System.out.println("FAIL " + name); }
    }

    private static boolean near(float a, float b, float tol) { return Math.abs(a - b) <= tol; }

    static void units() {
        check("fmt 0 decimals", Units.fmt(12.6f, 0).equals("13"));
        check("fmt negative", Units.fmt(-3.25f, 1).equals("−3.3") || Units.fmt(-3.25f, 1).equals("−3.2"));
        check("fmt NaN", Units.fmt(Float.NaN, 1).equals("–"));
        check("fmt padding", Units.fmt(4.05f, 2).equals("4.05"));
        check("group", Units.group(24812).equals("24,812"));
        check("group small", Units.group(950).equals("950"));
        Units u = new Units();
        check("temp F", near(u.temp(100), 212, 0.01f));
        check("speed mph", near(u.speed(100), 62.137f, 0.01f));
        check("oil psi", near(u.oil(400), 58.0f, 0.1f));
        u.metric = true;
        check("oil bar", near(u.oil(400), 4.0f, 0.001f));
        check("tire bar", near(u.tire(36), 2.482f, 0.01f));
    }

    static void spring() {
        Spring s = new Spring(16);
        s.update(0, 0.033f);
        float max = 0;
        for (int i = 0; i < 60; i++) max = Math.max(max, s.update(100, 0.033f));
        check("spring reaches target", near(s.value, 100, 0.5f));
        check("spring never overshoots", max <= 100.01f);
        check("spring NaN passes through", Float.isNaN(s.update(Float.NaN, 0.033f)));
    }

    static void vehicle() {
        Vehicle v = new Vehicle();
        v.set(Sig.OIL_PRESSURE, 0.4f, 1);
        check("oil kPa from MPa", near(v.oilKpa(), 400, 0.01f));
        v.set(Sig.OIL_PRESSURE, -0.1f, 2);
        check("negative oil pressure hidden", Float.isNaN(v.oilKpa()));
        v.set(Sig.POWER, 6000 * 475, 3);
        check("power kW from rpm x Nm", near(v.powerKw(), 298.4f, 0.5f));
        v.set(Sig.BRAKE_PEDAL, 45, 4);
        check("brake pct", near(v.brakePct(), 50, 0.01f));
        v.set(Sig.ACCEL_PEDAL, 140, 5);
        check("throttle clamped", near(v.throttlePct(), 100, 0.01f));
        v.set(Sig.TIRE_FL, 35.75f, 6);
        check("tire FL index", near(v.tirePsi(0), 35.75f, 0.001f));
        v.set(Sig.TIRE_FR, 0, 6);
        check("0 psi means no reading yet", Float.isNaN(v.tirePsi(1)));
        Vehicle parked = new Vehicle();
        for (int t = Sig.TIRE_FR; t <= Sig.TIRE_RL; t++) parked.set(t, 0, 1);
        check("tires waiting while parked", parked.tiresWaiting());
        check("not waiting once one reports", !v.tiresWaiting());
        check("min/max", v.max[Sig.OIL_PRESSURE] == 0.4f && v.min[Sig.OIL_PRESSURE] == -0.1f);
        for (int t = 0; t < 30; t++) { v.set(Sig.RPM, t, 1000 + t * 100); v.tick(1000 + t * 100); }
        check("history newest", v.histAt(Sig.RPM, 0) == 29f);
        check("declared via set", v.declared[Sig.RPM]);
        check("NaN ignored", !Float.isNaN(v.get(Sig.RPM)));
    }

    /** HP and torque: from the car's signals, or each calculated from the other. */
    static void powerTorque() {
        Vehicle v = new Vehicle();
        v.set(Sig.RPM, 5000, 1);
        v.set(Sig.TORQUE, 300, 1);
        check("power from torque x rpm", near(v.powerKw(), 157.1f, 0.2f) && v.powerCalculated());
        check("hp", near(new Units().power(v.powerKw()), 210.7f, 0.5f));
        v.trackPeaks();
        check("peak power tracked", near(v.peakPowerKw, 157.1f, 0.2f));
        Vehicle w = new Vehicle();
        w.set(Sig.RPM, 6000, 1);
        w.set(Sig.POWER, 6000 * 475, 1);
        check("torque from power / rpm", near(w.torqueNm(), 475, 0.01f) && w.powerCalculated());
        w.set(Sig.TORQUE, 470, 2);
        check("car torque preferred", near(w.torqueNm(), 470, 0.01f) && !w.powerCalculated());
        Vehicle idle = new Vehicle();
        idle.set(Sig.RPM, 0, 1);
        idle.set(Sig.POWER, 0, 1);
        check("no torque at 0 rpm", Float.isNaN(idle.torqueNm()));
        check("no oil pressure on VQ37-like data", !idle.hasOilPressure());
    }

    /** Wheel slip: grip under steady acceleration, a launch spin, the gear-ratio method, saved ratios. */
    static void traction() {
        float dt = 0.033f;
        // 1. 0.4 g with the wheels tracking the car: no slip
        Vehicle v = new Vehicle();
        Traction tr = new Traction(new Store.Memory());
        float truth = 0;
        float maxGrip = 0;
        for (int i = 0; i < 180; i++) {
            truth += 0.4f * 35.304f * dt;
            v.set(Sig.SPEED, truth, i); v.set(Sig.LONG_G, 0.4f, i);
            tr.update(v, dt);
            if (i > 15) maxGrip = Math.max(maxGrip, tr.slipPct);
        }
        check("grip reads under 2% (" + maxGrip + ")", maxGrip < 2f);
        check("grip status", tr.status == Traction.GRIP);

        // 2. launch with 15% wheelspin for one second, then grip
        v = new Vehicle();
        tr = new Traction(new Store.Memory());
        truth = 0;
        float peak = 0, after = 0;
        for (int i = 0; i < 120; i++) {
            truth += 0.5f * 35.304f * dt;
            boolean spinning = i < 30;
            float wheel = spinning ? truth * 1.15f + 2f : truth;
            v.set(Sig.SPEED, wheel, i); v.set(Sig.LONG_G, 0.5f, i);
            tr.update(v, dt);
            if (spinning) peak = Math.max(peak, tr.slipPct);
            if (i == 119) after = tr.slipPct;
        }
        check("launch spin detected (" + peak + "%)", peak >= 8f);
        check("spin status reached", tr.peakPct >= Traction.SLIP_AT);
        check("back to grip after spin (" + after + "%)", after < 3f);

        // 3. gear ratio: speed from undriven wheels, rear spins in M3
        Store store = new Store.Memory();
        v = new Vehicle();
        tr = new Traction(store);
        for (int i = 0; i < 400; i++) {                       // 13 s steady cruise at 80 km/h in M3
            v.set(Sig.SPEED, 80, i); v.set(Sig.RPM, 80 * 48, i); v.set(Sig.GEAR, 18, i);
            v.set(Sig.ACCEL_PEDAL, 20, i); v.set(Sig.LONG_G, 0, i);
            tr.update(v, dt);
        }
        check("ratio learned in 3rd", tr.ratioLearned(3));
        v.set(Sig.RPM, 80 * 48 * 1.15f, 401); v.set(Sig.ACCEL_PEDAL, 100, 401);
        tr.update(v, dt);
        check("gear-ratio slip about 15% (" + tr.gearSlipPct + ")", near(tr.gearSlipPct, 15f, 1f));
        check("gear-ratio source shown", tr.source == 2 && near(tr.slipPct, 15f, 1f));
        check("ratio saved", store.getString("ratio3", "").length() > 0);
        check("ratio loaded on restart", new Traction(store).ratioLearned(3));
        check("low gears skipped", !tr.ratioLearned(1) && !tr.ratioLearned(2));

        // 4. launch uphill: the sensor reads 0.03 g low; waiting at the line teaches the offset
        v = new Vehicle();
        tr = new Traction(new Store.Memory());
        truth = 0;
        float worst = 0;
        for (int i = 0; i < 60; i++) { v.set(Sig.SPEED, 0, i); v.set(Sig.LONG_G, -0.03f, i); tr.update(v, dt); }
        for (int i = 0; i < 120; i++) {
            truth += 0.4f * 35.304f * dt;
            v.set(Sig.SPEED, truth, 100 + i); v.set(Sig.LONG_G, 0.4f - 0.03f, 100 + i);
            tr.update(v, dt);
            worst = Math.max(worst, tr.slipPct);
        }
        check("no false slip on a slope (" + worst + "%)", worst < Traction.SLIP_AT);

        // 5. missing signals
        Traction none = new Traction(null);
        none.update(new Vehicle(), dt);
        check("no speed signal gives no estimate", Float.isNaN(none.slipPct) && none.status == Traction.UNKNOWN);
    }

    static void gears() {
        check("P", Sig.gearLabel(1).equals("P"));
        check("D", Sig.gearLabel(4).equals("D"));
        check("M3", Sig.gearLabel(18).equals("3") && Sig.isManual(18));
        check("pretty name", Sig.pretty("VS_ID_ENGINE_OIL_TEMPERATURE").equals("Engine oil temperature"));
    }

    /** Constant 25 km/h per second: 0.8 -> 96.56 km/h takes 3.830 s. */
    static void timerZeroSixty() {
        PerfTimer t = new PerfTimer(new Store.Memory());
        t.setMode(PerfTimer.ZERO_SIXTY);
        float dt = 0.033f, v = 0;
        for (int i = 0; i < 30; i++) t.update(0, dt);
        check("armed at rest", t.state == PerfTimer.ARMED);
        for (int i = 0; i < 400 && t.state != PerfTimer.DONE; i++) { v += 25 * dt; t.update(v, dt); }
        check("0-60 done", t.state == PerfTimer.DONE);
        check("0-60 time " + t.lastResult, near(t.lastResult, 3.830f, 0.04f));
        check("curve recorded", t.curveN > 50);
    }

    static void timerQuarterAndBraking() {
        PerfTimer t = new PerfTimer(new Store.Memory());
        t.setMode(PerfTimer.QUARTER);
        float dt = 0.02f, v = 0;
        for (int i = 0; i < 10; i++) t.update(0, dt);
        // constant 4 m/s^2: 402.336 m takes sqrt(2*402.336/4) = 14.18 s
        for (int i = 0; i < 2000 && t.state != PerfTimer.DONE; i++) { v += 4 * 3.6f * dt; t.update(v, dt); }
        check("quarter done", t.state == PerfTimer.DONE);
        check("quarter time " + t.lastResult, near(t.lastResult, 14.18f, 0.1f));

        t.setMode(PerfTimer.BRAKING);
        v = 110;
        for (int i = 0; i < 10; i++) t.update(v, dt);
        check("braking armed", t.state == PerfTimer.ARMED);
        // 9 m/s^2 from 96.56 km/h: 26.82 m/s / 9 = 2.98 s, 39.97 m
        for (int i = 0; i < 2000 && t.state != PerfTimer.DONE; i++) { v = Math.max(0, v - 9 * 3.6f * dt); t.update(v, dt); }
        check("braking done", t.state == PerfTimer.DONE);
        check("braking time " + t.lastResult, near(t.lastResult, 2.95f, 0.1f));
        check("braking distance " + t.lastDistance, near(t.lastDistance, 40f, 2f));
    }

    static void timerHistory() {
        Store s = new Store.Memory();
        PerfTimer t = new PerfTimer(s);
        t.setMode(PerfTimer.ZERO_SIXTY);
        for (int run = 0; run < 7; run++) {
            float v = 0;
            for (int i = 0; i < 10; i++) t.update(0, 0.033f);
            for (int i = 0; i < 400 && t.state != PerfTimer.DONE; i++) { v += (20 + run) * 0.033f; t.update(v, 0.033f); }
            for (int i = 0; i < 100; i++) { v = Math.max(0, v - 40 * 0.033f); t.update(v, 0.033f); }
        }
        double[][] h = t.history();
        check("history keeps five", h.length == 5);
        check("newest first", h[0][1] < h[4][1]);
    }

    /** Draws every screen with demo data and taps through the rail and some controls. */
    static void appSmoke() {
        Store store = new Store.Memory();
        App app = new App(store);
        BufferedImage img = new BufferedImage(800, 480, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Java2DGfx gfx = new Java2DGfx(g);
        long t = 1000;
        for (int i = 0; i < 120; i++) app.frame(gfx, t += 33);
        check("demo starts without car data", app.demo());
        for (int s = 0; s < app.screens.length; s++) {
            tap(app, gfx, 38, s == app.screens.length - 1 ? 444 : 36 + s * 52, t += 33);
            check("rail opens screen " + s, app.current == s);
            for (int i = 0; i < 10; i++) app.frame(gfx, t += 33);
        }
        // Explorer: select a row and show it on Home
        app.current = 6;
        app.frame(gfx, t += 33);
        tap(app, gfx, 200, 56 + 40 + 33 * 3 + 16, t += 33);      // fourth row
        tap(app, gfx, 650, 480 - 16 - 58 + 20, t += 33);          // Show on Home
        check("explorer maps hero", app.s.heroType >= 12);
        check("hero saved", store.getInt("heroType", -1) == app.s.heroType);
        // Settings: switch to metric and forged carbon
        app.current = 7;
        app.frame(gfx, t += 33);
        check("default engine VQ37", app.s.engine == Settings.ENGINE_VQ37 && app.s.shiftRpm == 7000);
        tap(app, gfx, 687, 56 + 13 + 15, t += 33);
        check("engine VR30 selected", app.s.engine == Settings.ENGINE_VR30 && app.s.shiftRpm == 6400);
        tap(app, gfx, 635, 56 + 13 + 15, t += 33);
        check("engine back to VQ37", app.s.engine == Settings.ENGINE_VQ37 && app.s.shiftRpm == 7000);
        tap(app, gfx, 700, 56 + 55 + 13 + 15, t += 33);
        check("units toggle", app.s.metric);
        tap(app, gfx, 330, 56 + 42 + 60, t += 33);
        check("background forged", app.s.background == 1);
        tap(app, gfx, 92 + 16 + 18 + 100, 480 - 16 - 80, t += 33);
        check("accent yellow from second-row picker", app.s.accent == 5);
        check("dark text on yellow", com.q50intouch.gauges.core.Draw.onColor(0xFFFFD60A) != 0xFFFFFFFF);
        check("white text on red", com.q50intouch.gauges.core.Draw.onColor(0xFFFF453A) == 0xFFFFFFFF);
        // live data turns the demo off
        app.v.setLive(Sig.RPM, 800, t);
        app.frame(gfx, t += 33);
        check("live data ends demo", !app.demo());
        g.dispose();
    }

    private static void tap(App app, Java2DGfx gfx, float x, float y, long t) {
        app.frame(gfx, t);
        app.touchDown(x, y);
        app.touchUp(x, y);
    }
}
