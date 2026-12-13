package com.q50intouch.gauges.core;

/** Design tokens and the widget kit: cards, rings, bars, sparklines, pills, toggles, icons. */
public final class Draw {
    private Draw() { }

    // ---- colours (docs/DESIGN.md) ----
    public static final int WHITE = 0xFFFFFFFF;
    public static final int LABEL = 0xFF98989F;
    public static final int DIM = 0xFF8E8E93;
    public static final int SUBTLE = 0xFFAEAEB2;
    public static final int CARD = 0xC4161619;
    public static final int CARD_BORDER = 0x17FFFFFF;
    public static final int TRACK = 0x1CFFFFFF;
    public static final int RED = 0xFFFF453A;
    public static final int RED_TEXT = 0xFFFF7A70;
    public static final int ORANGE = 0xFFFF9F0A;
    public static final int ORANGE_TEXT = 0xFFFFB340;
    public static final int YELLOW = 0xFFFFD60A;
    public static final int GREEN = 0xFF30D158;
    public static final int GREEN_TEXT = 0xFF4ADE80;
    public static final int CYAN = 0xFF64D2FF;
    public static final int BLUE = 0xFF0A84FF;
    public static final int PURPLE = 0xFFBF5AF2;

    public static int alpha(int color, float a) {
        int al = Math.round(((color >>> 24) & 0xFF) * a);
        return (al << 24) | (color & 0xFFFFFF);
    }

    /** Text colour for use on top of a filled colour: near-black on light colours, white on dark. */
    public static int onColor(int bg) {
        float lum = 0.2126f * ((bg >> 16) & 255) + 0.7152f * ((bg >> 8) & 255) + 0.0722f * (bg & 255);
        return lum > 150 ? 0xFF111113 : WHITE;
    }

    public static int mix(int c1, int c2, float t) {
        int a = lerp(c1 >>> 24, c2 >>> 24, t), r = lerp((c1 >> 16) & 255, (c2 >> 16) & 255, t);
        int g = lerp((c1 >> 8) & 255, (c2 >> 8) & 255, t), b = lerp(c1 & 255, c2 & 255, t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int lerp(int a, int b, float t) { return Math.round(a + (b - a) * t); }

    // ---- surfaces ----

    public static void card(Gfx g, float l, float t, float r, float b) {
        g.roundRect(l, t, r, b, 20, CARD);
        g.strokeRoundRect(l + 0.5f, t + 0.5f, r - 0.5f, b - 0.5f, 20, 1, CARD_BORDER);
        g.line(l + 20, t + 1.5f, r - 20, t + 1.5f, 1, 0x0FFFFFFF, false);
    }

    /** Background: texture, soft top-left sheen and bottom vignette. */
    public static void background(Gfx g, final int kind, final int w, final int h) {
        g.layer("bg" + kind + "_" + w + "x" + h, w, h, new Gfx.Painter() {
            public void paint(Gfx p) {
                switch (kind) {
                    case Settings.BG_FORGED:
                        p.tile("forged", Textures.forged(), Textures.FORGED, Textures.FORGED, 0, 0, w, h);
                        break;
                    case Settings.BG_BRUSHED:
                        p.tile("brushed", Textures.brushed(), Textures.BRUSH_W, Textures.BRUSH_H, 0, 0, w, h);
                        p.gradientRect(0, 0, w, h, 0x1AFFFFFF, 0x66000000, true);
                        break;
                    case Settings.BG_BLACK:
                        p.rect(0, 0, w, h, 0xFF000000);
                        break;
                    default:
                        p.tile("twill", Textures.twill(), Textures.TWILL, Textures.TWILL, 0, 0, w, h);
                }
                if (kind != Settings.BG_BLACK) {
                    p.radialRect(0, 0, w, h, w * 0.25f, -h * 0.1f, w * 0.8f, 0x17FFFFFF, 0x00FFFFFF);
                    p.radialRect(0, 0, w, h, w * 0.5f, h * 1.25f, w * 0.75f, 0xB0000000, 0x00000000);
                }
            }
        });
    }

    // ---- text ----

    /** Uppercase label with tracking, 11 px semibold. */
    public static float label(Gfx g, String s, float x, float y, int color, int align) {
        return tracked(g, s.toUpperCase(), x, y, Gfx.SEMIBOLD, 11, color, align, 0.8f);
    }

    public static float tracked(Gfx g, String s, float x, float y, int font, float size, int color, int align, float track) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += g.textWidth(s.substring(i, i + 1), font, size) + (i < s.length() - 1 ? track : 0);
        float cx = align == Gfx.LEFT ? x : (align == Gfx.CENTER ? x - w / 2 : x - w);
        for (int i = 0; i < s.length(); i++) {
            String c = s.substring(i, i + 1);
            g.text(c, cx, y, font, size, color, Gfx.LEFT);
            cx += g.textWidth(c, font, size) + track;
        }
        return w;
    }

    /** Number with fixed-width digits, so changing values don't jitter. Returns its width. */
    public static float num(Gfx g, String s, float x, float y, int font, float size, int color, int align) {
        float cell = g.textWidth("0", font, size);
        float w = numWidth(g, s, font, size, cell);
        float cx = align == Gfx.LEFT ? x : (align == Gfx.CENTER ? x - w / 2 : x - w);
        float track = -size * 0.02f;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            String c = String.valueOf(ch);
            if (ch >= '0' && ch <= '9') {
                g.text(c, cx + cell / 2, y, font, size, color, Gfx.CENTER);
                cx += cell + track;
            } else {
                g.text(c, cx, y, font, size, color, Gfx.LEFT);
                cx += g.textWidth(c, font, size) + track;
            }
        }
        return w;
    }

    public static float numWidth(Gfx g, String s, int font, float size) {
        return numWidth(g, s, font, size, g.textWidth("0", font, size));
    }

    private static float numWidth(Gfx g, String s, int font, float size, float cell) {
        float w = 0, track = -size * 0.02f;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            w += (ch >= '0' && ch <= '9' ? cell : g.textWidth(String.valueOf(ch), font, size)) + (i < s.length() - 1 ? track : 0);
        }
        return w;
    }

    /** A value followed by a smaller grey unit on the same baseline. */
    public static void valueUnit(Gfx g, String value, String unit, float x, float y, float size, int color, int align) {
        float vw = numWidth(g, value, Gfx.BOLD, size);
        float us = Math.max(12, size * 0.42f);
        float uw = unit == null ? 0 : g.textWidth(unit, Gfx.SEMIBOLD, us) + size * 0.12f;
        float total = vw + uw;
        float left = align == Gfx.LEFT ? x : (align == Gfx.CENTER ? x - total / 2 : x - total);
        num(g, value, left, y, Gfx.BOLD, size, color, Gfx.LEFT);
        if (unit != null) g.text(unit, left + vw + size * 0.12f, y, Gfx.SEMIBOLD, us, LABEL, Gfx.LEFT);
    }

    // ---- gauges ----

    /**
     * 270-degree ring from 7:30 to 4:30. frac 0..1 (clamped); NaN draws only the track.
     * redFrom (0..1) adds a thin redline arc outside the track; pass NaN for none.
     */
    public static void ring(Gfx g, float cx, float cy, float r, float width, float frac, int color, float redFrom) {
        g.arc(cx, cy, r, 135, 270, width, TRACK, true);
        if (!Float.isNaN(redFrom) && redFrom < 1) {
            float rr = r + width / 2 + 6;
            g.arc(cx, cy, rr, 135 + 270 * redFrom, 270 * (1 - redFrom), 3, RED, false);
        }
        if (Float.isNaN(frac)) return;
        frac = frac < 0 ? 0 : (frac > 1 ? 1 : frac);
        if (frac > 0.004f) g.arc(cx, cy, r, 135, 270 * frac, width, color, true);
        else g.circle(cx + (float) Math.cos(Math.toRadians(135)) * r, cy + (float) Math.sin(Math.toRadians(135)) * r, width / 2, color);
    }

    public static void bar(Gfx g, float l, float t, float r, float b, float frac, int color) {
        float h = b - t;
        g.roundRect(l, t, r, b, h / 2, TRACK);
        if (Float.isNaN(frac)) return;
        frac = frac < 0 ? 0 : (frac > 1 ? 1 : frac);
        float w = (r - l) * frac;
        if (w > 0.5f) g.roundRect(l, t, l + Math.max(h, w), b, h / 2, color);
    }

    /** Sparkline of a signal's last seconds of history, scaled to its own range. */
    public static void spark(Gfx g, Vehicle v, int type, float scale, float l, float t, float r, float b, int color, int samples) {
        float[] xy = new float[samples * 2];
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        for (int k = 0; k < samples; k++) {
            float s = v.histAt(type, k) * scale;
            if (!Float.isNaN(s)) { lo = Math.min(lo, s); hi = Math.max(hi, s); }
        }
        if (lo > hi) return;
        if (hi - lo < 1e-3f) { hi += 0.5f; lo -= 0.5f; }
        float pad = (hi - lo) * 0.12f;
        lo -= pad;
        hi += pad;
        int n = 0;
        for (int k = samples - 1; k >= 0; k--) {
            float s = v.histAt(type, k) * scale;
            if (Float.isNaN(s)) continue;
            xy[n * 2] = l + (r - l) * (samples - 1 - k) / (samples - 1f);
            xy[n * 2 + 1] = b - (b - t) * (s - lo) / (hi - lo);
            n++;
        }
        if (n >= 2) g.polyline(xy, n, 2, color, false);
    }

    /** Pill with optional leading dot; y is the top. Returns its width. */
    public static float pill(Gfx g, String text, float x, float y, int fg, int bg, boolean dot, int align) {
        float tw = g.textWidth(text, Gfx.SEMIBOLD, 12);
        float w = tw + 22 + (dot ? 13 : 0);
        float l = align == Gfx.RIGHT ? x - w : (align == Gfx.CENTER ? x - w / 2 : x);
        g.roundRect(l, y, l + w, y + 24, 12, bg);
        if (dot) g.circle(l + 14.5f, y + 12, 3.5f, fg);
        g.text(text, l + 11 + (dot ? 13 : 0), y + 16.5f, Gfx.SEMIBOLD, 12, fg, Gfx.LEFT);
        return w;
    }

    public static void toggle(Gfx g, float x, float y, boolean on, int accent) {
        g.roundRect(x, y, x + 46, y + 28, 14, on ? accent : 0x33FFFFFF);
        g.circle(on ? x + 32 : x + 14, y + 14, 12, WHITE);
        g.strokeCircle(on ? x + 32 : x + 14, y + 14, 12, 1, 0x26000000);   // keeps the knob visible on light accents
    }

    // ---- icons (24 x 24 grid, 2 px strokes) ----

    public static final int IC_HOME = 0, IC_ENGINE = 1, IC_HUD = 2, IC_CHASSIS = 3, IC_TIRE = 4, IC_TIMER = 5,
            IC_EXPLORER = 6, IC_SETTINGS = 7, IC_BATTERY = 8, IC_ROAD = 9, IC_FUEL = 10, IC_BRAKE = 11,
            IC_GEAR = 12, IC_LIGHT = 13, IC_PULSE = 14, IC_DOOR = 15, IC_SIGNAL = 16;

    public static void icon(Gfx g, int id, float cx, float cy, float size, int color) {
        float s = size / 24f, ox = cx - 12 * s, oy = cy - 12 * s, w = 2 * s;
        switch (id) {
            case IC_HOME:
                rr(g, ox, oy, s, 3, 3, 7, 7, w, color); rr(g, ox, oy, s, 14, 3, 7, 7, w, color);
                rr(g, ox, oy, s, 3, 14, 7, 7, w, color); rr(g, ox, oy, s, 14, 14, 7, 7, w, color);
                break;
            case IC_ENGINE:
                g.arc(ox + 12 * s, oy + 17 * s, 8 * s, 180, 180, w, color, true);
                ln(g, ox, oy, s, 12, 17, 16, 12, w, color);
                break;
            case IC_HUD:
                poly(g, ox, oy, s, new float[] {13, 2, 4, 14, 11, 14, 10, 22, 19, 10, 12, 10}, w, color, true);
                break;
            case IC_CHASSIS:
                g.strokeCircle(ox + 12 * s, oy + 12 * s, 9 * s, w, color);
                g.strokeCircle(ox + 12 * s, oy + 12 * s, 4 * s, w, color);
                ln(g, ox, oy, s, 12, 3, 12, 21, w, color); ln(g, ox, oy, s, 3, 12, 21, 12, w, color);
                break;
            case IC_TIRE:
                g.strokeCircle(ox + 12 * s, oy + 12 * s, 9 * s, w, color);
                g.strokeCircle(ox + 12 * s, oy + 12 * s, 3 * s, w, color);
                ln(g, ox, oy, s, 12, 3, 12, 9, w, color); ln(g, ox, oy, s, 12, 15, 12, 21, w, color);
                ln(g, ox, oy, s, 3, 12, 9, 12, w, color); ln(g, ox, oy, s, 15, 12, 21, 12, w, color);
                break;
            case IC_TIMER:
                g.strokeCircle(ox + 12 * s, oy + 13 * s, 8 * s, w, color);
                poly(g, ox, oy, s, new float[] {12, 9, 12, 13, 15, 15}, w, color, false);
                ln(g, ox, oy, s, 9, 2, 15, 2, w, color);
                break;
            case IC_EXPLORER:
                ln(g, ox, oy, s, 4, 6, 20, 6, w, color); ln(g, ox, oy, s, 4, 12, 12, 12, w, color);
                ln(g, ox, oy, s, 4, 18, 9, 18, w, color);
                g.strokeCircle(ox + 16.5f * s, oy + 15.5f * s, 3.5f * s, w, color);
                ln(g, ox, oy, s, 19, 18, 21.5f, 20.5f, w, color);
                break;
            case IC_SETTINGS:
                ln(g, ox, oy, s, 4, 7, 13, 7, w, color); ln(g, ox, oy, s, 17, 7, 20, 7, w, color);
                ln(g, ox, oy, s, 4, 17, 7, 17, w, color); ln(g, ox, oy, s, 11, 17, 20, 17, w, color);
                g.strokeCircle(ox + 15 * s, oy + 7 * s, 2 * s, w, color);
                g.strokeCircle(ox + 9 * s, oy + 17 * s, 2 * s, w, color);
                break;
            case IC_BATTERY:
                rr(g, ox, oy, s, 3, 7, 18, 12, w, color);
                ln(g, ox, oy, s, 7, 4, 7, 7, w, color); ln(g, ox, oy, s, 17, 4, 17, 7, w, color);
                ln(g, ox, oy, s, 7, 13, 10, 13, w, color); ln(g, ox, oy, s, 14, 13, 17, 13, w, color);
                ln(g, ox, oy, s, 15.5f, 11.5f, 15.5f, 14.5f, w, color);
                break;
            case IC_ROAD:
                ln(g, ox, oy, s, 8, 3, 4, 21, w, color); ln(g, ox, oy, s, 16, 3, 20, 21, w, color);
                ln(g, ox, oy, s, 12, 5, 12, 8, w, color); ln(g, ox, oy, s, 12, 11, 12, 14, w, color);
                ln(g, ox, oy, s, 12, 17, 12, 20, w, color);
                break;
            case IC_FUEL:
                rr(g, ox, oy, s, 4, 4, 10, 17, w, color);
                ln(g, ox, oy, s, 4, 10, 14, 10, w, color);
                poly(g, ox, oy, s, new float[] {14, 8, 18, 8, 19, 10, 19, 17, 17, 18}, w, color, false);
                break;
            case IC_BRAKE:
                g.strokeCircle(ox + 12 * s, oy + 12 * s, 7 * s, w, color);
                g.arc(ox + 12 * s, oy + 12 * s, 10.5f * s, 140, 80, w, color, true);
                g.arc(ox + 12 * s, oy + 12 * s, 10.5f * s, -40, 80, w, color, true);
                ln(g, ox, oy, s, 12, 8.5f, 12, 13, w, color);
                g.circle(ox + 12 * s, oy + 15.5f * s, 1.2f * s, color);
                break;
            case IC_GEAR:
                ln(g, ox, oy, s, 6, 4, 6, 20, w, color); ln(g, ox, oy, s, 12, 4, 12, 20, w, color);
                ln(g, ox, oy, s, 18, 4, 18, 12, w, color); ln(g, ox, oy, s, 6, 12, 18, 12, w, color);
                break;
            case IC_LIGHT:
                poly(g, ox, oy, s, new float[] {14, 6, 14, 18}, w, color, false);
                g.arc(ox + 14 * s, oy + 12 * s, 6 * s, -90, 180, w, color, false);
                ln(g, ox, oy, s, 3, 8, 9, 8, w, color); ln(g, ox, oy, s, 3, 12, 9, 12, w, color);
                ln(g, ox, oy, s, 3, 16, 9, 16, w, color);
                break;
            case IC_PULSE:
                poly(g, ox, oy, s, new float[] {2, 12, 7, 12, 10, 5, 14, 19, 17, 12, 22, 12}, w, color, false);
                break;
            case IC_DOOR:
                poly(g, ox, oy, s, new float[] {5, 21, 5, 9, 11, 3, 19, 3, 19, 21}, w, color, true);
                ln(g, ox, oy, s, 5, 11, 19, 11, w, color);
                ln(g, ox, oy, s, 14, 15, 16, 15, w, color);
                break;
            case IC_SIGNAL:
                poly(g, ox, oy, s, new float[] {9, 6, 3, 12, 9, 18}, w, color, true);
                poly(g, ox, oy, s, new float[] {15, 6, 21, 12, 15, 18}, w, color, true);
                break;
            default:
                break;
        }
    }

    private static void ln(Gfx g, float ox, float oy, float s, float x1, float y1, float x2, float y2, float w, int c) {
        g.line(ox + x1 * s, oy + y1 * s, ox + x2 * s, oy + y2 * s, w, c, true);
    }

    private static void rr(Gfx g, float ox, float oy, float s, float x, float y, float w, float h, float sw, int c) {
        g.strokeRoundRect(ox + x * s, oy + y * s, ox + (x + w) * s, oy + (y + h) * s, 2 * s, sw, c);
    }

    private static void poly(Gfx g, float ox, float oy, float s, float[] p, float w, int c, boolean closed) {
        float[] xy = new float[p.length];
        for (int i = 0; i < p.length; i += 2) { xy[i] = ox + p[i] * s; xy[i + 1] = oy + p[i + 1] * s; }
        g.polyline(xy, p.length / 2, w, c, closed);
    }
}
