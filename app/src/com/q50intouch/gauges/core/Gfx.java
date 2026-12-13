package com.q50intouch.gauges.core;

/**
 * The drawing surface the whole UI is written against. Coordinates are in design pixels
 * (800 x 480). Implemented by AndroidGfx on the head unit and by Java2DGfx in the desktop
 * preview tool, so every screen can be rendered and checked without the car.
 *
 * Colours are 0xAARRGGBB ints. Angles are degrees, clockwise from 3 o'clock.
 */
public interface Gfx {
    int LIGHT = 0, MEDIUM = 1, SEMIBOLD = 2, BOLD = 3, XBOLD = 4, MONO = 5, MONO_BOLD = 6;
    int LEFT = 0, CENTER = 1, RIGHT = 2;

    void save();
    void restore();
    void translate(float dx, float dy);
    void clip(float l, float t, float r, float b);

    void rect(float l, float t, float r, float b, int color);
    void roundRect(float l, float t, float r, float b, float radius, int color);
    void strokeRoundRect(float l, float t, float r, float b, float radius, float width, int color);
    void circle(float cx, float cy, float radius, int color);
    void strokeCircle(float cx, float cy, float radius, float width, int color);
    void arc(float cx, float cy, float radius, float startDeg, float sweepDeg, float width, int color, boolean roundCap);
    void line(float x1, float y1, float x2, float y2, float width, int color, boolean roundCap);
    /** Open polyline through n points (x0,y0,x1,y1...). */
    void polyline(float[] xy, int n, float width, int color, boolean closed);
    void polygon(float[] xy, int n, int color);

    /** Text with its baseline at y. */
    void text(String s, float x, float y, int font, float size, int color, int align);
    float textWidth(String s, int font, float size);

    /** Vertical (top to bottom) or horizontal (left to right) gradient. */
    void gradientRect(float l, float t, float r, float b, int c1, int c2, boolean vertical);
    /** Radial gradient from c1 at the centre to c2 at the radius, clipped to the rect. */
    void radialRect(float l, float t, float r, float b, float cx, float cy, float radius, int c1, int c2);
    /** Fills the rect with a repeating tile. The tile array never changes for a given key. */
    void tile(String key, int[] argb, int tw, int th, float l, float t, float r, float b);

    /**
     * Draws a cached layer of w x h design pixels at (0,0). The first time a key is seen,
     * painter runs against an offscreen surface; later calls just blit the result. Used for
     * the static background so it costs one bitmap copy per frame on the head unit.
     */
    void layer(String key, int w, int h, Painter painter);

    interface Painter { void paint(Gfx g); }
}
