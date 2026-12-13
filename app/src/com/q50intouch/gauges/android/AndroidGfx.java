package com.q50intouch.gauges.android;

import java.util.HashMap;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import com.q50intouch.gauges.core.Gfx;

/** Gfx on an Android Canvas. Uses only APIs available on Android 2.3 (API 10). */
public final class AndroidGfx implements Gfx {
    private static Typeface[] faces;
    private static final HashMap<String, BitmapShader> TILES = new HashMap<String, BitmapShader>();
    private static String layerKey;
    private static Bitmap layerBitmap;

    private Canvas c;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint bmp = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();

    public AndroidGfx() {
        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeJoin(Paint.Join.ROUND);
    }

    /** Loads Inter from the APK's assets; falls back to the system font if a file is missing. */
    public static synchronized void loadFonts(AssetManager assets) {
        if (faces != null) return;
        String[] f = {"Inter-Light", "Inter-Medium", "Inter-SemiBold", "Inter-Bold", "Inter-ExtraBold"};
        faces = new Typeface[7];
        for (int i = 0; i < f.length; i++) {
            try {
                faces[i] = Typeface.createFromAsset(assets, "fonts/" + f[i] + ".ttf");
            } catch (RuntimeException e) {
                faces[i] = Typeface.create(Typeface.SANS_SERIF, i >= 2 ? Typeface.BOLD : Typeface.NORMAL);
            }
        }
        faces[MONO] = Typeface.MONOSPACE;
        faces[MONO_BOLD] = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
    }

    public void setCanvas(Canvas canvas) { c = canvas; }

    public void save() { c.save(); }
    public void restore() { c.restore(); }
    public void translate(float dx, float dy) { c.translate(dx, dy); }
    public void clip(float l, float t, float rr, float b) { c.clipRect(l, t, rr, b); }

    public void rect(float l, float t, float rr, float b, int color) {
        fill.setShader(null);
        fill.setColor(color);
        c.drawRect(l, t, rr, b, fill);
    }

    public void roundRect(float l, float t, float rr, float b, float radius, int color) {
        fill.setShader(null);
        fill.setColor(color);
        r.set(l, t, rr, b);
        c.drawRoundRect(r, radius, radius, fill);
    }

    public void strokeRoundRect(float l, float t, float rr, float b, float radius, float width, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
        stroke.setStrokeCap(Paint.Cap.BUTT);
        r.set(l, t, rr, b);
        c.drawRoundRect(r, radius, radius, stroke);
    }

    public void circle(float cx, float cy, float radius, int color) {
        fill.setShader(null);
        fill.setColor(color);
        c.drawCircle(cx, cy, radius, fill);
    }

    public void strokeCircle(float cx, float cy, float radius, float width, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
        stroke.setStrokeCap(Paint.Cap.BUTT);
        c.drawCircle(cx, cy, radius, stroke);
    }

    public void arc(float cx, float cy, float radius, float startDeg, float sweepDeg, float width, int color, boolean roundCap) {
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
        stroke.setStrokeCap(roundCap ? Paint.Cap.ROUND : Paint.Cap.BUTT);
        r.set(cx - radius, cy - radius, cx + radius, cy + radius);
        c.drawArc(r, startDeg, sweepDeg, false, stroke);
    }

    public void line(float x1, float y1, float x2, float y2, float width, int color, boolean roundCap) {
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
        stroke.setStrokeCap(roundCap ? Paint.Cap.ROUND : Paint.Cap.BUTT);
        c.drawLine(x1, y1, x2, y2, stroke);
    }

    public void polyline(float[] xy, int n, float width, int color, boolean closed) {
        path.reset();
        path.moveTo(xy[0], xy[1]);
        for (int i = 1; i < n; i++) path.lineTo(xy[i * 2], xy[i * 2 + 1]);
        if (closed) path.close();
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        c.drawPath(path, stroke);
    }

    public void polygon(float[] xy, int n, int color) {
        path.reset();
        path.moveTo(xy[0], xy[1]);
        for (int i = 1; i < n; i++) path.lineTo(xy[i * 2], xy[i * 2 + 1]);
        path.close();
        fill.setShader(null);
        fill.setColor(color);
        c.drawPath(path, fill);
    }

    private void font(int f, float size) {
        text.setTypeface(faces[f]);
        text.setTextSize(size);
    }

    public void text(String s, float x, float y, int f, float size, int color, int align) {
        font(f, size);
        text.setColor(color);
        text.setTextAlign(align == LEFT ? Paint.Align.LEFT : (align == CENTER ? Paint.Align.CENTER : Paint.Align.RIGHT));
        c.drawText(s, x, y, text);
    }

    public float textWidth(String s, int f, float size) {
        font(f, size);
        return text.measureText(s);
    }

    public void gradientRect(float l, float t, float rr, float b, int c1, int c2, boolean vertical) {
        fill.setColor(0xFFFFFFFF);
        fill.setShader(vertical ? new LinearGradient(l, t, l, b, c1, c2, Shader.TileMode.CLAMP)
                : new LinearGradient(l, t, rr, t, c1, c2, Shader.TileMode.CLAMP));
        c.drawRect(l, t, rr, b, fill);
        fill.setShader(null);
    }

    public void radialRect(float l, float t, float rr, float b, float cx, float cy, float radius, int c1, int c2) {
        fill.setColor(0xFFFFFFFF);
        fill.setShader(new RadialGradient(cx, cy, Math.max(1, radius), c1, c2, Shader.TileMode.CLAMP));
        c.drawRect(l, t, rr, b, fill);
        fill.setShader(null);
    }

    public void tile(String key, int[] argb, int tw, int th, float l, float t, float rr, float b) {
        BitmapShader sh = TILES.get(key);
        if (sh == null) {
            Bitmap tileBmp = Bitmap.createBitmap(argb, tw, th, Bitmap.Config.ARGB_8888);
            sh = new BitmapShader(tileBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            TILES.put(key, sh);
        }
        fill.setColor(0xFFFFFFFF);
        fill.setShader(sh);
        c.drawRect(l, t, rr, b, fill);
        fill.setShader(null);
    }

    public void layer(String key, int w, int h, Painter painter) {
        if (!key.equals(layerKey) || layerBitmap == null) {
            if (layerBitmap != null) layerBitmap.recycle();
            layerBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            AndroidGfx off = new AndroidGfx();
            off.setCanvas(new Canvas(layerBitmap));
            painter.paint(off);
            layerKey = key;
        }
        c.drawBitmap(layerBitmap, 0, 0, bmp);
    }
}
