package com.q50intouch.gauges.core;

/** User settings, saved through a Store. */
public final class Settings {
    public static final int BG_TWILL = 0, BG_FORGED = 1, BG_BRUSHED = 2, BG_BLACK = 3;
    public static final String[] BG_NAMES = {"Carbon twill", "Forged carbon", "Brushed graphite", "Pure black"};
    public static final int[] ACCENTS = {0xFFFF453A, 0xFFFF9F0A, 0xFF0A84FF, 0xFFBF5AF2, 0xFFF2F2F7};
    public static final String[] ACCENT_NAMES = {"Red", "Orange", "Blue", "Purple", "White"};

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
        shiftRpm = store.getInt("shiftRpm", 6400);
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
    public float tireTargetPsi() { return tireTargetQuarterPsi / 4f; }

    public void save() {
        store.putInt("bg", background);
        store.putInt("accent", accent);
        store.putInt("metric", metric ? 1 : 0);
        store.putInt("shiftRpm", shiftRpm);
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
