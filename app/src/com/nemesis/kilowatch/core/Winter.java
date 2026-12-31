package com.nemesis.kilowatch.core;

import java.util.Calendar;

/**
 * A place's prices in winter, where the utility has others then (#93): a usual rate and time-of-use hours of its own. The place's
 * own rate and hours are summer's. The dates are the utility's: the day each begins, every year. Local time, from midnight.
 */
public final class Winter {
    public boolean on;
    public int summer = 601, winter = 1001;     // the first day of each, month x 100 + day (June 1, October 1: PG&E, ConEd and many others)
    public float rate = Float.NaN;              // $/kWh; NaN: the owner's AC/DC rates
    public TimeOfUse tou = new TimeOfUse();

    public Winter copy() {
        Winter w = new Winter();
        w.on = on; w.summer = summer; w.winter = winter; w.rate = rate; w.tou = tou.copy();
        return w;
    }

    /** are winter's prices the ones at this time (ms) */
    public boolean at(long time) {
        if (!on || summer == winter) return false;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(time);
        int d = (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH);
        // winter usually runs over New Year; south of the equator summer does
        return winter > summer ? d >= winter || d < summer : d >= winter && d < summer;
    }

    /** a first day a step on or back: the 1st and the 16th of each month, where utilities change */
    public static int step(int day, int by) {
        int n = (day / 100 - 1) * 2 + (day % 100 >= 16 ? 1 : 0);
        if (by < 0 && day % 100 != 1 && day % 100 != 16) n++;   // one in between: back to the step before it
        n = ((n + by) % 24 + 24) % 24;
        return (n / 2 + 1) * 100 + (n % 2 == 0 ? 1 : 16);
    }

    private static final String[] MONTHS = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec" };
    private static final int[] LONG = { 31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };

    /** "Jun 1" */
    public static String text(int day) { return MONTHS[day / 100 - 1] + " " + day % 100; }

    /** "Jun 1 to Sep 30": from a first day to the one before the next */
    public static String span(int from, int next) {
        int m = next / 100, d = next % 100 - 1;
        if (d == 0) { m = m == 1 ? 12 : m - 1; d = LONG[m - 1]; }
        return text(from) + " to " + (m == 2 && d == 29 ? "end of Feb" : text(m * 100 + d));
    }

    /** one field of a saved place, "" when it was never set */
    public String encode() {
        return !on ? "" : summer + "," + winter + "," + (Float.isNaN(rate) ? "" : String.valueOf(rate)) + ":" + tou.encode();
    }

    public static Winter decode(String t) {
        Winter w = new Winter();
        int k = t == null ? -1 : t.indexOf(':');
        if (k < 0) return w;
        try {
            String[] p = t.substring(0, k).split(",", -1);
            int a = Integer.parseInt(p[0]), b = Integer.parseInt(p[1]);
            if (!day(a) || !day(b) || a == b) return w;
            float r = p[2].isEmpty() ? Float.NaN : Float.parseFloat(p[2]);
            w.summer = a; w.winter = b; w.rate = r >= 0 && r < 100 ? r : Float.NaN;
            w.tou = TimeOfUse.decode(t.substring(k + 1));
            w.on = true;
        } catch (RuntimeException e) { return new Winter(); }
        return w;
    }

    private static boolean day(int d) { return d / 100 >= 1 && d / 100 <= 12 && d % 100 >= 1 && d % 100 <= LONG[d / 100 - 1]; }
}
