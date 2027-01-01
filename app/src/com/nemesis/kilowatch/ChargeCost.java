package com.nemesis.kilowatch;

import android.content.Context;
import android.content.SharedPreferences;
import com.nemesis.kilowatch.core.ChargePlan;
import com.nemesis.kilowatch.core.Chargers;
import com.nemesis.kilowatch.core.CostAsk;
import com.nemesis.kilowatch.core.Geofence;
import com.nemesis.kilowatch.core.Sessions;
import com.nemesis.kilowatch.core.Snapshot;
import com.nemesis.kilowatch.core.TimeOfUse;

/**
 * "What does it cost here?" (Nick, 2026-12-29): asked once for a charge away from the owner's places, and a price per kWh is
 * remembered for that charger (core/Chargers, core/CostAsk). Main thread only, as the readings and the screen are.
 */
final class ChargeCost {
    private ChargeCost() {}

    static final String ON = "costAsk", CHARGERS = "chargers", STATE = "costState";
    private static CostAsk ask;
    private static Chargers known;
    /** a charge found afterwards (the head unit was off), until the position says where the car is; and the odometer then */
    private static Sessions.Session late;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("settings", Context.MODE_PRIVATE); }
    static boolean on(Context c) { return prefs(c).getBoolean(ON, true); }
    static boolean dc(Context c) { return prefs(c).getBoolean("dcCostAsk", on(c)); }
    private static boolean enabled(Context c, Sessions.Session x) { return x != null && x.fast() ? dc(c) : on(c); }
    static CostAsk ask(Context c) { if (ask == null) ask = CostAsk.decode(prefs(c).getString(STATE, "")); return ask; }
    static Chargers known(Context c) { if (known == null) known = Chargers.decode(prefs(c).getString(CHARGERS, "")); return known; }
    /** the settings were replaced (a restored backup), or a test starts over */
    static void reload() { ask = null; known = null; late = null; }

    /** every reading, once the place is known. missed: a charge just found that ran while the head unit was off, or null */
    static void step(Context c, Snapshot s, Sessions.Session missed, boolean fix, double lat, double lon, float accuracy, ChargePlan[] places) {
        if (Monitor.sessions == null) return;
        if (missed != null) late = missed;
        Sessions.Session x = Monitor.sessions.current();
        if (x != null) late = null;
        else if (late != null) {
            if (s.carOn && !s.plugged && Math.abs(s.odoKm - late.odoKm) > 0.3f) late = null;   // driven off: no telling where it was
            x = late;
        }
        CostAsk a = ask(c);
        String was = a.encode();
        // Home needs a spot: without it a charge there would look like one away
        boolean away = Geofence.hasSpot(places[0]) && fix && accuracy <= 100 && Monitor.place.isEmpty() && Geofence.awayFrom(lat, lon, accuracy, places);
        int r = a.step(x, away, lat, lon, known(c), enabled(c, x), s.time);
        if (!a.encode().equals(was)) save(c);
        if (r == CostAsk.KNOWN) {
            boolean hour = !Float.isNaN(a.hourly);
            price(c, x.start, a.rate, Float.NaN, a.hourly);
            known(c).set(a.lat, a.lon, x.fast(), hour ? a.hourly : a.rate, hour, s.time);
            prefs(c).edit().putString(CHARGERS, known(c).encode()).apply();
        } else if (r == CostAsk.ASK && x == Monitor.sessions.current()) {   // just plugged in: the owner may still be there. Else it's asked when Kilowatch is next open
            try { if (Monitor.screenOn(c)) StarKey.open(c, true); } catch (Throwable t) { CarWriter.log(c, "charge cost: " + HevSource.root(t)); }
        }
    }

    /** the charge to ask about now, or null */
    static Sessions.Session open(Context c) {
        CostAsk a = ask(c);
        if (a.asking == 0 || Monitor.sessions == null) return null;
        Sessions.Session x = Monitor.sessions.find(a.asking);
        if (x == null) {        // too short to be logged
            a.asking = 0; save(c);
        }
        return enabled(c, x) ? x : null;
    }

    /** the charge under way at a charger away from the owner's places, whose price the Charging page shows and changes; or null */
    static Sessions.Session here(Context c) {
        Sessions.Session x = Monitor.sessions == null ? null : Monitor.sessions.current();
        return x != null && remembers(c, x) && (x.priced() || enabled(c, x)) ? x : null;
    }

    /** its price in a few words: saved for next time, a bill for this one, or not given yet */
    static String says(Context c, Sessions.Session x) {
        if (!Float.isNaN(x.total)) return "Paid " + Format.money(x.total);
        boolean hour = !Float.isNaN(x.hourly);
        if (!hour && Float.isNaN(x.rate)) return "Add the price here";
        double la = ask(c).lat, lo = ask(c).lon;
        boolean kept = Math.abs(hour ? known(c).hourly(la, lo, x.fast()) - x.hourly : known(c).rate(la, lo, x.fast()) - x.rate) < 0.001f;
        return (kept ? "Price saved" : "Price") + " \u00b7 " + (hour ? Format.money(x.hourly) + "/hour" : TimeOfUse.rateText(x.rate));
    }

    /** can a price per kWh for this charge be remembered for next time */
    static boolean remembers(Context c, Sessions.Session x) { return ask(c).here(x.start) && x.where.isEmpty(); }

    static void perKwh(Context c, Sessions.Session x, float rate) { keep(c, x, rate, false); }
    static void perHour(Context c, Sessions.Session x, float rate) { keep(c, x, rate, true); }

    private static void keep(Context c, Sessions.Session x, float rate, boolean hour) {
        if (remembers(c, x)) {
            known(c).set(ask(c).lat, ask(c).lon, x.fast(), rate, hour, System.currentTimeMillis());
            prefs(c).edit().putString(CHARGERS, known(c).encode()).apply();
        }
        price(c, x.start, hour ? Float.NaN : rate, Float.NaN, hour ? rate : Float.NaN);
        done(c, x);
    }

    /** the bill for this one: it has fees and time in it, so nothing is remembered from it */
    static void total(Context c, Sessions.Session x, float paid) { price(c, x.start, Float.NaN, paid, Float.NaN); done(c, x); }

    static void done(Context c, Sessions.Session x) {
        CostAsk a = ask(c);
        if (a.asking == x.start) { a.asking = 0; save(c); }
    }

    static void never(Context c, Sessions.Session x) { prefs(c).edit().putBoolean(ON, false).apply(); done(c, x); }

    static void forget(Context c) { known = new Chargers(); prefs(c).edit().remove(CHARGERS).apply(); }

    private static void price(Context c, long start, float rate, float total, float hourly) {
        Sessions.Session x = Monitor.sessions.price(start, rate, total, hourly);
        if (x == null) return;
        // the server takes a charge again when it's sent again
        long up = prefs(c).getLong("cloudSessionsUpTo", 0);
        if (up >= x.end) prefs(c).edit().putLong("cloudSessionsUpTo", x.end - 1).apply();
    }

    private static void save(Context c) { prefs(c).edit().putString(STATE, ask.encode()).apply(); }

    /** a price a step up or down: to the next whole step (10.61 goes to 11.00 or 10.50), never outside its bounds */
    static float step(float v, float by, int way, float least, float most) {
        double n = v / (double) by, near = Math.rint(n);
        double to = Math.abs(n - near) < 0.01 ? near + way : way > 0 ? Math.ceil(n) : Math.floor(n);
        return (float) (Math.round(Math.max(least, Math.min(most, to * by)) * 1000) / 1000.0);
    }

    /** what was typed as a total: dollars, never cents; NaN when it isn't one */
    static float typedTotal(String v) {
        try {
            float f = Float.parseFloat(v.trim().replace("$", "").replace(',', '.'));
            return f >= 0 && f < 1000 ? f : Float.NaN;
        } catch (NumberFormatException e) { return Float.NaN; }
    }
}
