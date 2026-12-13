package com.q50intouch.gauges.core;

/** User settings, saved through a Store. */
public final class Settings {
    public static final int BG_TWILL = 0, BG_FORGED = 1, BG_BRUSHED = 2, BG_BLACK = 3;
    public static final String[] BG_NAMES = {"Carbon twill", "Forged carbon", "Brushed graphite", "Pure black"};
    /** Accent colours. New ones are appended so saved choices keep their meaning. */
    public static final int[] ACCENTS = {0xFFFF453A, 0xFFFF9F0A, 0xFF0A84FF, 0xFFBF5AF2, 0xFFF2F2F7,
            0xFFFFD60A, 0xFF30D158, 0xFF40C8E0, 0xFF5E5CE6, 0xFFFF375F};
    public static final String[] ACCENT_NAMES = {"Red", "Orange", "Blue", "Purple", "White",
            "Yellow", "Green", "Teal", "Indigo", "Pink"};
    /** Order shown in Settings: a rainbow, then white. */
    public static final int[] ACCENT_ORDER = {0, 1, 5, 6, 7, 2, 8, 3, 9, 4};

    /** Engines: gauge full-scale power (kW) and torque (Nm), redline, default shift point. */
    public static final int ENGINE_VQ37 = 0, ENGINE_VR30 = 1, ENGINE_20T = 2;
    public static final String[] ENGINE_NAMES = {"VQ37", "VR30", "2.0t"};
    public static final String[] ENGINE_LONG = {"VQ37VHR 3.7", "VR30DDTT 3.0t", "274A 2.0t"};
    private static final float[] ENGINE_KW = {260f, 335f, 225f};
    private static final float[] ENGINE_NM = {410f, 540f, 410f};
    private static final int[] ENGINE_REDLINE = {7500, 7000, 6500};
    private static final int[] ENGINE_SHIFT = {7000, 6400, 6000};

    private final Store store;
    public int background;
    public int accent;
    public boolean metric;
    public int shiftRpm;
    public boolean sweep;
    public boolean dimAtNight;
    public boolean demoWhenNoData;
    public int tireTargetQuarterPsi;     // target tire pressure, in 0.25 psi steps
    public int screen;                   // last open screen
    public int engine;
    /** Home hero gauge: -1 = engine power, otherwise a sensor type mapped in Data Explorer. */
    public int heroType;
    public int heroScaleIdx;

    public static final float[] SCALES = {1f, 0.1f, 0.01f, 10f, 145.038f};
    public static final String[] SCALE_NAMES = {"× 1", "× 0.1", "× 0.01", "× 10", "MPa→psi"};

    public Settings(Store store) {
        this.store = store;
        background = store.getInt("bg", BG_TWILL);
        accent = store.getInt("accent", 0);
        metric = store.getInt("metric", 0) == 1;
        engine = store.getInt("engine", ENGINE_VQ37);
        if (engine < 0 || engine > 2) engine = ENGINE_VQ37;
        shiftRpm = store.getInt("shiftRpm", ENGINE_SHIFT[engine]);
        sweep = store.getInt("sweep", 1) == 1;
        dimAtNight = store.getInt("dim", 0) == 1;
        demoWhenNoData = store.getInt("demo", 1) == 1;
        tireTargetQuarterPsi = store.getInt("tireTarget", 36 * 4);
        screen = store.getInt("screen", 0);
        heroType = store.getInt("heroType", -1);
        heroScaleIdx = store.getInt("heroScale", 0);
        if (accent < 0 || accent >= ACCENTS.length) accent = 0;
        if (background < 0 || background > 3) background = 0;
        if (heroScaleIdx < 0 || heroScaleIdx >= SCALES.length) heroScaleIdx = 0;
    }

    public int accentColor() { return ACCENTS[accent]; }
    public float maxKw() { return ENGINE_KW[engine]; }
    public float maxNm() { return ENGINE_NM[engine]; }
    public int redline() { return ENGINE_REDLINE[engine]; }

    /** Switches engine and resets the shift light to that engine's default. */
    public void setEngine(int e) {
        engine = e;
        shiftRpm = ENGINE_SHIFT[e];
    }
    public float tireTargetPsi() { return tireTargetQuarterPsi / 4f; }

    public void save() {
        store.putInt("bg", background);
        store.putInt("accent", accent);
        store.putInt("metric", metric ? 1 : 0);
        store.putInt("shiftRpm", shiftRpm);
        store.putInt("engine", engine);
        store.putInt("sweep", sweep ? 1 : 0);
        store.putInt("dim", dimAtNight ? 1 : 0);
        store.putInt("demo", demoWhenNoData ? 1 : 0);
        store.putInt("tireTarget", tireTargetQuarterPsi);
        store.putInt("screen", screen);
        store.putInt("heroType", heroType);
        store.putInt("heroScale", heroScaleIdx);
    }

    public Store store() { return store; }
}
