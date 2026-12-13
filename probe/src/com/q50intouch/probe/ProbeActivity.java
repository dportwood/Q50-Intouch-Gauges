package com.q50intouch.probe;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import com.q50intouch.gauges.android.AndroidGfx;
import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Settings;

/**
 * Q50 Probe (Milestone 0): a read-only report of what this head unit offers an App Garage
 * app — Android version, screen, the CAN read permission, every vehicle sensor with its live
 * value and rate, storage and vendor services. It changes nothing and sends nothing.
 * The screen is the only way out of the car, so it is laid out to be photographed;
 * a copy is also written to the app's private folder.
 */
public final class ProbeActivity extends Activity implements SensorEventListener {
    private static final int MAX_TYPE = 128;
    private SensorManager sm;
    private final List<Sensor> sensors = new ArrayList<Sensor>();
    private final float[] value = new float[MAX_TYPE];
    private final int[] count = new int[MAX_TYPE];
    private final int[] countAtMark = new int[MAX_TYPE];
    private final float[] hz = new float[MAX_TYPE];
    private long markMs;
    private final List<String> staticLines = new ArrayList<String>();
    private ProbeView view;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        AndroidGfx.loadFonts(getAssets());
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        view = new ProbeView(this);
        setContentView(view);
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensors.clear();
        try {
            List<Sensor> all = sm == null ? null : sm.getSensorList(Sensor.TYPE_ALL);
            if (all != null) sensors.addAll(all);
        } catch (RuntimeException ignored) { }
        for (Sensor s : sensors) {
            // ask for the fastest rate the unit allows, so the Hz column shows its real ceiling
            try { sm.registerListener(this, s, SensorManager.SENSOR_DELAY_FASTEST); } catch (RuntimeException ignored) { }
        }
        markMs = SystemClock.uptimeMillis();
        buildStatic();
        view.running = true;
        view.invalidate();
    }

    @Override
    protected void onPause() {
        super.onPause();
        view.running = false;
        try { if (sm != null) sm.unregisterListener(this); } catch (RuntimeException ignored) { }
        saveReport();
    }

    public void onSensorChanged(SensorEvent e) {
        if (e == null || e.sensor == null || e.values == null || e.values.length == 0) return;
        int t = e.sensor.getType();
        if (t < 0 || t >= MAX_TYPE) return;
        value[t] = e.values[0];
        count[t]++;
    }

    public void onAccuracyChanged(Sensor s, int a) { }

    // ---- report ----------------------------------------------------------------

    private void buildStatic() {
        List<String> o = staticLines;
        o.clear();
        o.add("# System");
        o.add("Android " + Build.VERSION.RELEASE + "  API " + Build.VERSION.SDK_INT + "  ABI " + Build.CPU_ABI);
        o.add("Device " + Build.MANUFACTURER + " / " + Build.MODEL + " / " + Build.DEVICE + " / " + Build.BOARD + " / " + Build.HARDWARE);
        o.add("Build " + Build.DISPLAY);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        o.add("Screen " + dm.widthPixels + " x " + dm.heightPixels + "  density " + dm.density + "  dpi " + dm.densityDpi);
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            o.add("App memory class " + am.getMemoryClass() + " MB  max heap " + Runtime.getRuntime().maxMemory() / 1048576 + " MB");
        } catch (RuntimeException e) {
            o.add("App memory: unavailable");
        }
        o.add("# This app");
        boolean can = checkCallingOrSelfPermission("com.ygomi.permission.IVI_CAN_READ") == PackageManager.PERMISSION_GRANTED;
        o.add("IVI_CAN_READ permission: " + (can ? "GRANTED" : "NOT granted"));
        try {
            PackageInfo me = getPackageManager().getPackageInfo(getPackageName(), 0);
            o.add("Version " + me.versionName + " (" + me.versionCode + ")");
        } catch (Exception e) {
            o.add("Version unknown");
        }
        File probe = new File(getFilesDir(), "write-test");
        boolean writable;
        try {
            FileOutputStream f = new FileOutputStream(probe);
            f.write(1);
            f.close();
            writable = probe.delete();
        } catch (IOException e) {
            writable = false;
        }
        o.add("Private folder writable: " + writable + "  (" + getFilesDir() + ")");
        o.add("External storage: " + Environment.getExternalStorageState());
        bluetooth(o);
        grep(o, "/proc/mounts", new String[] {"vfat", "sdb", "usb"}, 6, "Mount ");
        o.add("# Vendor packages");
        try {
            for (PackageInfo p : getPackageManager().getInstalledPackages(0)) {
                String n = p.packageName;
                if (n.contains("ygomi") || n.contains("connexis") || n.contains("airbiquity") || n.contains("infiniti")
                        || n.contains("nissan") || n.contains(".ivi")) {
                    o.add(n + "  " + p.versionName);
                }
            }
        } catch (RuntimeException e) {
            o.add("unavailable");
        }
        o.add("# System services");
        try {
            String[] s = (String[]) Class.forName("android.os.ServiceManager").getMethod("listServices").invoke(null);
            if (s == null) { o.add("not listed by this unit"); return; }
            StringBuilder b = new StringBuilder();
            for (String x : s) {
                if (b.length() + x.length() > 86) { o.add(b.toString()); b.setLength(0); }
                b.append(x).append("  ");
            }
            if (b.length() > 0) o.add(b.toString());
        } catch (Exception e) {
            o.add("unavailable: " + e.getClass().getSimpleName());
        }
    }

    /**
     * Whether an app can use Bluetooth: the only possible route to data the head unit does not
     * expose as sensors (for example ethanol content through an OBD adapter). Read-only:
     * nothing is enabled, scanned or paired.
     */
    private void bluetooth(List<String> o) {
        boolean feature = getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH);
        String line = "Bluetooth for apps: feature " + (feature ? "yes" : "no");
        try {
            android.bluetooth.BluetoothAdapter bt = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            if (bt == null) line += ", adapter none";
            else {
                line += ", adapter yes, " + (bt.isEnabled() ? "on" : "off");
                java.util.Set<android.bluetooth.BluetoothDevice> paired = bt.getBondedDevices();
                line += ", paired devices " + (paired == null ? 0 : paired.size());
            }
        } catch (RuntimeException e) {
            line += ", adapter blocked (" + e.getClass().getSimpleName() + ")";
        }
        o.add(line);
    }

    /** Static lines plus the live sensor table. */
    List<String> lines() {
        long now = SystemClock.uptimeMillis();
        if (now - markMs >= 2000) {
            float secs = (now - markMs) / 1000f;
            for (int i = 0; i < MAX_TYPE; i++) { hz[i] = (count[i] - countAtMark[i]) / secs; countAtMark[i] = count[i]; }
            markMs = now;
        }
        List<String> o = new ArrayList<String>();
        int live = 0;
        for (Sensor s : sensors) if (s.getType() >= 0 && s.getType() < MAX_TYPE && count[s.getType()] > 0) live++;
        o.add("# Vehicle sensors: " + sensors.size() + " found, " + live + " sending (fastest rate requested)");
        o.add("type  name                          value        events    Hz    max / resolution  vendor");
        for (Sensor s : sensors) {
            int t = s.getType();
            String name = s.getName() == null ? "?" : s.getName();
            if (name.startsWith("VS_ID_")) name = name.substring(6);
            boolean in = t >= 0 && t < MAX_TYPE;
            String v = in && count[t] > 0 ? num(value[t]) : "no data";
            o.add(pad(String.valueOf(t), 6) + pad(cut(name, 29), 30) + pad(v, 13) + pad(in ? String.valueOf(count[t]) : "-", 10)
                    + pad(in ? String.valueOf(Math.round(hz[t] * 10) / 10f) : "-", 6) + pad(num(s.getMaximumRange()) + " / " + num(s.getResolution()), 18)
                    + s.getVendor());
        }
        o.addAll(staticLines);
        return o;
    }

    private void saveReport() {
        try {
            FileOutputStream f = new FileOutputStream(new File(getFilesDir(), "probe-report.txt"));
            StringBuilder b = new StringBuilder();
            for (String s : lines()) b.append(s).append('\n');
            f.write(b.toString().getBytes("UTF-8"));
            f.close();
        } catch (IOException ignored) { }
    }

    private static void grep(List<String> o, String path, String[] words, int max, String prefix) {
        BufferedReader r = null;
        int n = 0;
        try {
            r = new BufferedReader(new FileReader(path));
            String s;
            while ((s = r.readLine()) != null && n < max) {
                for (String w : words) {
                    if (s.contains(w)) { o.add(prefix + cut(s.trim(), 84)); n++; break; }
                }
            }
            if (n == 0) o.add(prefix + "none matching");
        } catch (IOException e) {
            o.add(prefix + "unavailable");
        } finally {
            if (r != null) try { r.close(); } catch (IOException ignored) { }
        }
    }

    private static String num(float f) {
        if (f == Math.round(f) && Math.abs(f) < 1e7f) return String.valueOf(Math.round(f));
        return String.valueOf(Math.round(f * 1000f) / 1000f);
    }

    private static String pad(String s, int w) {
        StringBuilder b = new StringBuilder(s);
        while (b.length() < w) b.append(' ');
        return b.toString();
    }

    private static String cut(String s, int w) { return s.length() <= w ? s : s.substring(0, w - 1) + "…"; }

    /** Draws the report in the app's style and scrolls it by drag. */
    private final class ProbeView extends View {
        private final AndroidGfx g = new AndroidGfx();
        boolean running;
        private float scroll, lastY, maxScroll;
        private float scale = 1, ox, oy;

        ProbeView(Context c) { super(c); }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            scale = Math.min(w / 800f, h / 480f);
            ox = (w - 800 * scale) / 2;
            oy = (h - 480 * scale) / 2;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawColor(0xFF000000);
            int saved = canvas.save();
            canvas.translate(ox, oy);
            canvas.scale(scale, scale);
            g.setCanvas(canvas);
            Draw.background(g, Settings.BG_TWILL, 800, 480);
            g.text("Q50 Probe", 24, 40, Gfx.BOLD, 22, Draw.WHITE, Gfx.LEFT);
            g.text("Read-only. Photograph each screen to share what your car offers. Drag to scroll.",
                    776, 38, Gfx.MEDIUM, 12, Draw.LABEL, Gfx.RIGHT);
            Draw.card(g, 16, 56, 784, 464);
            List<String> ls = lines();
            float lh = 17, top = 72;
            maxScroll = Math.max(0, ls.size() * lh - (464 - top - 12));
            scroll = Math.max(0, Math.min(scroll, maxScroll));
            g.save();
            g.clip(16, 60, 784, 460);
            for (int i = 0; i < ls.size(); i++) {
                float y = top + 12 + i * lh - scroll;
                if (y < 60 || y > 476) continue;
                String s = ls.get(i);
                if (s.startsWith("# ")) g.text(s.substring(2).toUpperCase(), 32, y, Gfx.SEMIBOLD, 12, 0xFFFF7A70, Gfx.LEFT);
                else g.text(s, 32, y, Gfx.MONO, 11.5f, s.startsWith("type ") ? Draw.LABEL : Draw.WHITE, Gfx.LEFT);
            }
            g.restore();
            if (maxScroll > 0) {
                float track = 392, thumb = Math.max(30, track * track / (ls.size() * lh));
                float ty = 64 + (track - thumb) * scroll / maxScroll;
                g.roundRect(776, ty, 779, ty + thumb, 1.5f, 0x40FFFFFF);
            }
            canvas.restoreToCount(saved);
            if (running) postInvalidateDelayed(200);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float y = (e.getY() - oy) / scale;
            int a = e.getAction() & MotionEvent.ACTION_MASK;
            if (a == MotionEvent.ACTION_DOWN) lastY = y;
            else if (a == MotionEvent.ACTION_MOVE) {
                scroll = Math.max(0, Math.min(maxScroll, scroll - (y - lastY)));
                lastY = y;
                invalidate();
            }
            return true;
        }
    }
}
