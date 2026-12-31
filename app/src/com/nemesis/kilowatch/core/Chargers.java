package com.nemesis.kilowatch.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Chargers away from the owner's places whose price they typed (Nick, 2026-12-29): where they are, and what a kWh, or an
 * hour, cost there on AC and on DC. A position is only kept once a price is given, only on the head unit: never in a log, an export, a backup or on a server.
 */
public final class Chargers {
    /** this close is the same charger: the far end of a large site, with the GPS a little off */
    public static final float NEAR_M = 150;
    static final int MOST = 200;

    static final class One { double lat, lon; float ac = Float.NaN, dc = Float.NaN, acHour = Float.NaN, dcHour = Float.NaN; long used; }
    private final List<One> all = new ArrayList<One>();

    /** "lat,lon,ac,dc,last used,ac an hour,dc an hour" a line; one that can't be read is left out */
    public static Chargers decode(String t) {
        Chargers c = new Chargers();
        if (t != null) for (String l : t.split("\n")) {
            String[] p = l.trim().split(",", -1);
            if (p.length < 5) continue;
            try {
                One o = new One();
                o.lat = Double.parseDouble(p[0]); o.lon = Double.parseDouble(p[1]);
                if (!p[2].isEmpty()) o.ac = Float.parseFloat(p[2]);
                if (!p[3].isEmpty()) o.dc = Float.parseFloat(p[3]);
                o.used = Long.parseLong(p[4]);
                if (p.length > 5 && !p[5].isEmpty()) o.acHour = Float.parseFloat(p[5]);
                if (p.length > 6 && !p[6].isEmpty()) o.dcHour = Float.parseFloat(p[6]);
                if (Math.abs(o.lat) <= 90 && Math.abs(o.lon) <= 180) c.all.add(o);
            } catch (NumberFormatException ignored) { }
        }
        return c;
    }

    public String encode() {
        StringBuilder b = new StringBuilder();
        for (One o : all) b.append(String.format(Locale.US, "%.5f,%.5f,%s,%s,%d,%s,%s\n", o.lat, o.lon, rate(o.ac), rate(o.dc), o.used, rate(o.acHour), rate(o.dcHour)));
        return b.toString();
    }
    private static String rate(float r) { return Float.isNaN(r) ? "" : String.format(Locale.US, "%.3f", r); }

    public int size() { return all.size(); }

    private One near(double lat, double lon) {
        One best = null;
        double d = NEAR_M;
        for (One o : all) { double m = Geofence.meters(lat, lon, o.lat, o.lon); if (m <= d) { d = m; best = o; } }
        return best;
    }

    /** what a kWh cost here last time on this kind of charging; NaN: not known */
    public float rate(double lat, double lon, boolean dc) {
        One o = near(lat, lon);
        return o == null ? Float.NaN : dc ? o.dc : o.ac;
    }

    /** what an hour of charging cost here last time, where it's billed by time; NaN: not known */
    public float hourly(double lat, double lon, boolean dc) {
        One o = near(lat, lon);
        return o == null ? Float.NaN : dc ? o.dcHour : o.acHour;
    }

    /** the price here from now on, per kWh or an hour (each takes the other's place); the one used longest ago goes when there are too many */
    public void set(double lat, double lon, boolean dc, float rate, long now) { set(lat, lon, dc, rate, false, now); }
    public void set(double lat, double lon, boolean dc, float rate, boolean hour, long now) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || !(rate >= 0)) return;
        One o = near(lat, lon);
        if (o == null) { o = new One(); o.lat = lat; o.lon = lon; all.add(o); }
        if (dc) { o.dc = hour ? Float.NaN : rate; o.dcHour = hour ? rate : Float.NaN; } else { o.ac = hour ? Float.NaN : rate; o.acHour = hour ? rate : Float.NaN; }
        o.used = now;
        while (all.size() > MOST) { One old = all.get(0); for (One x : all) if (x.used < old.used) old = x; all.remove(old); }
    }
}
