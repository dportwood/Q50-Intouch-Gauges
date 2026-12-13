package com.q50intouch.gauges.core;

/** Procedural background tiles. Generated once, seamless, no image files needed. */
public final class Textures {
    private Textures() { }

    public static final int TWILL = 20;
    public static final int FORGED = 256;
    public static final int BRUSH_W = 256, BRUSH_H = 32;

    private static int[] twill, forged, brushed;

    /**
     * 2x2 twill carbon weave: 6 px tows in a 4-step diagonal, each tow shaded like a
     * cylinder across its width so the weave catches light the way real carbon does.
     */
    public static synchronized int[] twill() {
        if (twill != null) return twill;
        int c = 5, n = TWILL;
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int i = x / c, j = y / c;
                boolean warp = ((i + j) & 3) < 2;
                float u = warp ? (x % c + 0.5f) / c : (y % c + 0.5f) / c;   // across the tow
                float w = warp ? (y % c + 0.5f) / c : (x % c + 0.5f) / c;   // along the tow
                float shade = (float) Math.sin(Math.PI * u) * (0.75f + 0.25f * (float) Math.sin(Math.PI * w));
                float base = warp ? 13f : 24f;                              // the two tow directions catch light differently
                float hi = warp ? 9f : 17f;
                float edge = (u < 0.15f || u > 0.85f) ? -5f : 0f;
                float along = (w < 0.1f || w > 0.9f) ? -3f : 0f;
                int v = clamp(Math.round(base + hi * shade + edge + along));
                px[y * n + x] = 0xFF000000 | (v << 16) | (v << 8) | Math.min(255, v + 2);
            }
        }
        twill = px;
        return px;
    }

    /**
     * Forged carbon: chopped-fibre flakes. Each cell of a tileable grid holds one flake with its
     * own angle and reflectance; pixels belong to the nearest flake under a stretched distance,
     * so flakes come out elongated and overlapping, with fine fibre streaks and dark seams.
     */
    public static synchronized int[] forged() {
        if (forged != null) return forged;
        int n = FORGED, cells = 14;
        float cs = n / (float) cells;
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int cx = (int) (x / cs), cy = (int) (y / cs);
                float best = Float.MAX_VALUE, second = Float.MAX_VALUE;
                int bi = 0, bj = 0;
                float bdx = 0, bdy = 0;
                for (int j = -2; j <= 2; j++) {
                    for (int i = -2; i <= 2; i++) {
                        int gi = mod(cx + i, cells), gj = mod(cy + j, cells);
                        float px0 = (cx + i + hash(gi, gj, 3)) * cs, py0 = (cy + j + hash(gi, gj, 7)) * cs;
                        float ang = (float) (hash(gi, gj, 19) * Math.PI);
                        float dx = x - px0, dy = y - py0;
                        float c = (float) Math.cos(ang), s = (float) Math.sin(ang);
                        float u = dx * c + dy * s, w = -dx * s + dy * c;
                        float d = u * u * 0.35f + w * w * 2.4f;
                        if (d < best) { second = best; best = d; bi = gi; bj = gj; bdx = u; bdy = w; }
                        else if (d < second) second = d;
                    }
                }
                float refl = hash(bi, bj, 41);
                float v = 11f + 30f * refl * refl;
                v += (float) Math.sin(bdy * 2.1f + hash(bi, bj, 53) * 6) * 1.6f * (0.4f + refl);   // fibres
                float seam = (float) Math.sqrt(second) - (float) Math.sqrt(best);
                if (seam < 1.6f) v *= 0.45f + 0.55f * seam / 1.6f;
                v += (hash(x * 3 + 7, y * 5 + 3, 91) - 0.5f) * 2f;
                int g = clamp(Math.round(v));
                px[y * n + x] = 0xFF000000 | (g << 16) | (g << 8) | Math.min(255, g + 2);
            }
        }
        forged = px;
        return px;
    }

    /** Brushed graphite: fine vertical hairlines. A gradient is drawn over it. */
    public static synchronized int[] brushed() {
        if (brushed != null) return brushed;
        int[] px = new int[BRUSH_W * BRUSH_H];
        for (int x = 0; x < BRUSH_W; x++) {
            float col = (hash(x, 0, 5) - 0.5f) * 10f + (hash(x / 3, 1, 9) - 0.5f) * 6f;
            for (int y = 0; y < BRUSH_H; y++) {
                int g = clamp(Math.round(26f + col + (hash(x, y, 13) - 0.5f) * 2f));
                px[y * BRUSH_W + x] = 0xFF000000 | (g << 16) | (g << 8) | Math.min(255, g + 3);
            }
        }
        brushed = px;
        return px;
    }

    // ---- tileable value noise ---------------------------------------------------

    private static float fbm(int x, int y, int cells, int seed) {
        float sum = 0, amp = 0.6f, norm = 0;
        for (int o = 0; o < 3; o++) {
            int period = cells << o;
            sum += amp * noise(x * period / (float) FORGED, y * period / (float) FORGED, period, seed + o * 17);
            norm += amp;
            amp *= 0.5f;
        }
        return sum / norm;
    }

    private static float noise(float x, float y, int period, int seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        float fx = x - x0, fy = y - y0;
        float sx = fx * fx * (3 - 2 * fx), sy = fy * fy * (3 - 2 * fy);
        float a = hash(mod(x0, period), mod(y0, period), seed);
        float b = hash(mod(x0 + 1, period), mod(y0, period), seed);
        float c = hash(mod(x0, period), mod(y0 + 1, period), seed);
        float d = hash(mod(x0 + 1, period), mod(y0 + 1, period), seed);
        return (a + (b - a) * sx) + ((c + (d - c) * sx) - (a + (b - a) * sx)) * sy;
    }

    private static int mod(int a, int m) { int r = a % m; return r < 0 ? r + m : r; }

    private static float hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0xFFFFFF;
    }

    private static float smooth(float e0, float e1, float x) {
        float t = (x - e0) / (e1 - e0);
        t = t < 0 ? 0 : (t > 1 ? 1 : t);
        return t * t * (3 - 2 * t);
    }

    private static int clamp(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }
}
