package com.q50intouch.gauges.android;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import com.q50intouch.gauges.core.App;

/**
 * Hosts the app: scales the 800 x 480 design to the view, draws a frame about 30 times a
 * second while visible, and forwards touches in design coordinates.
 */
public final class GaugeView extends View {
    private static final long FRAME_MS = 33;
    private final App app;
    private final AndroidGfx gfx = new AndroidGfx();
    private float scale = 1, ox, oy;
    private boolean running;

    public GaugeView(Context ctx, App app) {
        super(ctx);
        this.app = app;
        AndroidGfx.loadFonts(ctx.getAssets());
        setFocusable(true);
    }

    public void setRunning(boolean on) {
        running = on;
        if (on) invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        scale = Math.min(w / (float) App.W, h / (float) App.H);
        ox = (w - App.W * scale) / 2;
        oy = (h - App.H * scale) / 2;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long start = SystemClock.uptimeMillis();
        canvas.drawColor(0xFF000000);
        int saved = canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(scale, scale);
        gfx.setCanvas(canvas);
        try {
            app.frame(gfx, start);
        } catch (RuntimeException e) {
            // never let one bad frame kill the app on the road
        }
        canvas.restoreToCount(saved);
        if (running) {
            long spent = SystemClock.uptimeMillis() - start;
            postInvalidateDelayed(Math.max(5, FRAME_MS - spent));
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = (e.getX() - ox) / scale, y = (e.getY() - oy) / scale;
        switch (e.getAction() & MotionEvent.ACTION_MASK) {
            case MotionEvent.ACTION_DOWN: app.touchDown(x, y); break;
            case MotionEvent.ACTION_MOVE: app.touchMove(x, y); break;
            case MotionEvent.ACTION_UP: app.touchUp(x, y); break;
            case MotionEvent.ACTION_CANCEL: app.touchUp(-1000, -1000); break;
            default: break;
        }
        return true;
    }
}
