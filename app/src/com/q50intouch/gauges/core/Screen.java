package com.q50intouch.gauges.core;

/**
 * One page of the app. Screens draw in immediate mode into the content area
 * (App.L..App.R, App.T..App.B) and register tap targets with App.hit while drawing.
 */
public abstract class Screen {
    public abstract String title();
    public abstract int icon();
    public abstract void draw(App a, Gfx g);
    /** A registered target was tapped. */
    public void tap(App a, int id) { }
    /** Vertical drag inside the content area, in design pixels. */
    public void drag(App a, float dy) { }

    /** Standard page header: title on the left. Returns the y where content starts. */
    protected static float header(Gfx g, String title) {
        g.text(title, App.L, App.T + 22, Gfx.BOLD, 22, Draw.WHITE, Gfx.LEFT);
        return App.T + 40;
    }
}
