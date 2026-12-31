package com.nemesis.kilowatch;

import com.nemesis.kilowatch.core.Snapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Text for the screens. A value the car didn't give is a dash, never a made-up number. */
final class Format {
    private Format() {}

    static final String DASH = "—";

    static String num(float v, int decimals) {
        if (Float.isNaN(v)) return DASH;
        return String.format(Locale.US, "%." + decimals + "f", v);
    }

    /** with a real minus sign, and never "-0.0": what rounds to nothing has no direction */
    static String signed(float v, int decimals) {
        String t = num(Math.abs(v), decimals);
        return v < 0 && !zero(v, decimals) ? "\u2212" + t : t;
    }

    static boolean zero(float v, int decimals) { return Math.round(Math.abs(v) * Math.pow(10, decimals)) == 0; }

    /** a battery level, as the car shows it */
    static String pct(float v) {
        return Float.isNaN(v) || v < 0 ? DASH : String.valueOf(com.nemesis.kilowatch.core.Level.whole(v));
    }

    static String duration(int minutes) {
        if (minutes < 0) return DASH;
        if (minutes < 60) return minutes + " min";
        return String.format(Locale.US, "%d hr %02d min", minutes / 60, minutes % 60);
    }

    static String clock(long t) {
        return new SimpleDateFormat("h:mm a", Locale.US).format(new Date(t));
    }

    /** from when to when, under the day it began: an overnight charge is that evening's, not the next morning's (an owner's report, 2026-12-28) */
    static String span(long start, long end) {
        if (end - start >= 24 * 3600000L) return day(start) + " \u2013 " + day(end);   // found later, e.g. charged while the car was off
        return day(start) + " \u00b7 " + clock(start) + " \u2013 " + clock(end);
    }

    static String day(long t) {
        return new SimpleDateFormat("MMM d", Locale.US).format(new Date(t));
    }

    static String doneAt(Snapshot s) {
        return s.minutesLeft < 0 ? DASH : clock(s.time + s.minutesLeft * 60000L);
    }

    /** distance in the unit the car shows */
    static String dist(Snapshot s, float km) {
        if (Float.isNaN(km)) return DASH;
        return String.format(Locale.US, "%.0f", s.miles ? km / 1.609344f : km);
    }

    /** driving efficiency in the car's units: mi/kWh, or kWh/100 km */
    static String efficiency(Snapshot s, float km, float kwh) {
        if (!(km > 0) || !(kwh > 0)) return DASH;
        return s.miles ? String.format(Locale.US, "%.1f mi/kWh", km / 1.609344f / kwh)
                       : String.format(Locale.US, "%.1f kWh/100 km", kwh / km * 100);
    }

    static String unit(Snapshot s) {
        return s.miles ? "mi" : "km";
    }

    /** a whole-degree C reading in the unit the car shows (Snapshot.fahrenheit) */
    static String temp(Snapshot s, int c) { return c == Integer.MIN_VALUE ? DASH : temp(s, (float) c); }

    /** half degrees C too: rounded once, in the unit shown (10.5 is 51 °F, by way of 11 it was 52) */
    static String temp(Snapshot s, float c) {
        if (Float.isNaN(c)) return DASH;
        return s.fahrenheit ? Math.round(c * 9 / 5f + 32) + "°F" : Math.round(c) + "°C";
    }

    static String money(float v) {
        return Float.isNaN(v) ? DASH : String.format(Locale.US, "$%.2f", v);
    }
}
