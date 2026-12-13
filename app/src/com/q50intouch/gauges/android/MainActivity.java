package com.q50intouch.gauges.android;

import java.util.List;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Window;
import android.view.WindowManager;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.Sig;
import com.q50intouch.gauges.core.Vehicle;

/**
 * Entry point on the head unit. The InTouch unit exposes the car's CAN signals as Android
 * sensors (vendor Ygomi, types 12–50); this subscribes to all of them and feeds the app.
 * Reading them needs com.ygomi.permission.IVI_CAN_READ, which Android 2.3 grants at install.
 */
public final class MainActivity extends Activity implements SensorEventListener {
    private static final int SLOW_US = 200000;
    private SensorManager sm;
    private App app;
    private GaugeView view;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        app = new App(new PrefsStore(this));
        view = new GaugeView(this, app);
        setContentView(view);
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        subscribe();
        view.setRunning(true);
    }

    @Override
    protected void onPause() {
        super.onPause();
        view.setRunning(false);
        try { if (sm != null) sm.unregisterListener(this); } catch (RuntimeException ignored) { }
    }

    private void subscribe() {
        if (sm == null) return;
        try { sm.unregisterListener(this); } catch (RuntimeException ignored) { }
        try {
            List<Sensor> all = sm.getSensorList(Sensor.TYPE_ALL);
            if (all == null) return;
            for (Sensor s : all) {
                int type = s.getType();
                if (type < 0 || type >= Vehicle.N) continue;
                app.v.declare(type, s.getName());
                if (type >= 12) app.carSensorsPresent = true;
                int rate = Sig.isFast(type) ? SensorManager.SENSOR_DELAY_GAME : SLOW_US;
                try { sm.registerListener(this, s, rate); } catch (RuntimeException ignored) { }
            }
        } catch (RuntimeException ignored) {
            // no sensor service: the app falls back to demo data
        }
    }

    public void onSensorChanged(SensorEvent e) {
        if (e == null || e.sensor == null || e.values == null || e.values.length == 0) return;
        app.v.setLive(e.sensor.getType(), e.values[0], SystemClock.uptimeMillis());
    }

    public void onAccuracyChanged(Sensor s, int accuracy) { }
}
