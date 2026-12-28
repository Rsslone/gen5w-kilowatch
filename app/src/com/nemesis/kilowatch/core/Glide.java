package com.nemesis.kilowatch.core;

/**
 * Figures that glide to where a new reading puts them (the Energy page's ribbons and chart; Nick, 2026-12-28): slow, fast, slow,
 * never past it, and there before the next reading a second later. A target set again as it was doesn't start over.
 * Only for what's drawn: the numbers on the screen are the car's, at once.
 */
public final class Glide {
    public static final int MS = 700;

    private final float[] from, to, at;
    private final long[] since;
    private boolean any;

    public Glide(int n) { from = new float[n]; to = new float[n]; at = new float[n]; since = new long[n]; }

    /** where they're going; now: at once (the first reading, the page just opened) */
    public void set(float[] v, long t, boolean now) {
        now |= !any;
        any = true;
        for (int i = 0; i < to.length; i++) {
            if (now) { from[i] = to[i] = at[i] = v[i]; continue; }
            if (v[i] == to[i]) continue;
            from[i] = at[i]; to[i] = v[i]; since[i] = t;
        }
    }

    /** moves them to the time t; true if anything moved, so what's made from them has to be made again */
    public boolean step(long t) {
        boolean moved = false;
        for (int i = 0; i < to.length; i++) {
            if (at[i] == to[i]) continue;
            float k = Math.max(0, (t - since[i]) / (float) MS);
            at[i] = k >= 1 ? to[i] : from[i] + (to[i] - from[i]) * (k < 0.5f ? 2 * k * k : 1 - 2 * (1 - k) * (1 - k));
            moved = true;
        }
        return moved;
    }

    public float get(int i) { return at[i]; }

    /** below nothing, or on the way there from nothing */
    public boolean minus(int i) { return at[i] < 0 || at[i] == 0 && to[i] < 0; }
}
