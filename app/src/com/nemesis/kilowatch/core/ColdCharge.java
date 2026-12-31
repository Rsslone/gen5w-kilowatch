package com.nemesis.kilowatch.core;

/**
 * Fast charging begun on a cold battery (Nick, 2026-12-31): said once, while it charges, so the owner knows why it's slow and what
 * helps next time. An owner's log: 6 °C at the start, 66 kW early on and 108 at most. Not if the battery was preconditioned on the
 * way, or the owner tried to, not on a battery that's nearly full (that's slow anyway), and at most every two weeks. Read-only.
 */
public final class ColdCharge {
    static final long FIRST = 5 * 60000, WARMED = 3600000, AGAIN = 14 * 86400000L;
    static final float FULL = 70;

    private long since, warmedAt;
    private boolean done;

    /** the owner asked for it on the way, whether the car did it or not: nothing to tell them */
    public void tried(long now) { warmedAt = now; }

    /** with every reading; last: when it was last said, 0 never. What to say, or null. temp: the battery's, as shown */
    public String step(Snapshot s, long last, String temp) {
        if (!s.charging && s.condActive == 1) warmedAt = s.time;
        if (!s.charging || !s.fast) { since = 0; done = false; return null; }
        if (since == 0) since = s.time;
        if (done || s.battTempC == Integer.MIN_VALUE) return null;   // the temperature is asked for, and comes a little later
        done = true;   // the first one decides: it warms as it charges
        if (s.time - since > FIRST || s.battTempC >= Precondition.COLD_C || s.soc > FULL) return null;
        if (warmedAt > 0 && s.time - warmedAt < WARMED) return null;
        if (last > 0 && s.time >= last && s.time - last < AGAIN) return null;
        Integer set = s.raw.get("EV_BATTERYCONDITIONING");
        return "Cold battery (" + temp + "): this charge may be slow. Next time, " + (set != null && set == 1
            ? "turn on the Battery Conditioning setting and precondition first." : "start preconditioning about 45 minutes before.");
    }
}
