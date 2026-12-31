package com.nemesis.kilowatch.core;

/**
 * Places by position: which saved spot the car is at, and when a place's charge settings
 * should be sent (the owner chose "send automatically").
 *
 * A place is entered when the car is within its radius (with a fix better than the radius)
 * and left again only past the radius plus 75 m, so GPS jitter at the edge doesn't flap.
 * Each arrival sends once; plugging in sends again only if nothing was sent since arriving.
 * "Anywhere else" (the last place, no spot) is sent on plug-in away from every saved spot, and
 * only once at least one other place has a spot (with none saved there is no "away", and the
 * untouched default would overwrite the car's limits on every plug-in, home included), and only
 * when the fix puts the car clearly outside each spot (distance less accuracy past radius + 75 m).
 * The position stays on the car: it's never logged, exported or sent anywhere.
 */
public final class Geofence {
    public static final int EXIT_MARGIN = 75;

    /** metres between two points (haversine) */
    public static double meters(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371008.8, p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
        double dp = p2 - p1, dl = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dp / 2) * Math.sin(dp / 2) + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * r * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    public static boolean hasSpot(ChargePlan p) {
        return p != null && !Double.isNaN(p.lat) && !Double.isNaN(p.lon) && p.radius > 0;
    }

    /** whether "Anywhere else" applies: some other place has a spot, and the car is clearly outside each */
    public static boolean awayArmed(ChargePlan[] places) {
        if (places.length == 0 || hasSpot(places[places.length - 1])) return false;
        for (int i = 0; i < places.length - 1; i++) if (hasSpot(places[i])) return true;
        return false;
    }

    public static boolean awayFrom(double lat, double lon, float accuracy, ChargePlan[] places) {
        if (!awayArmed(places) || Float.isNaN(accuracy)) return false;
        for (int i = 0; i < places.length - 1; i++) {
            ChargePlan p = places[i];
            if (hasSpot(p) && meters(lat, lon, p.lat, p.lon) - accuracy <= p.radius + EXIT_MARGIN) return false;
        }
        return true;
    }

    /** the place index the car is at now (-1: none), kept between calls */
    public int at = -1;
    /** the odometer (km) when the position last said so; NaN: not known */
    public float atKm = Float.NaN;
    private float odo = Float.NaN;
    private double lastLat = Double.NaN, lastLon = Double.NaN;   // the last position seen
    private boolean old;                                         // it was from before the car drove off: not used again
    private boolean sentHere, wasPlugged, sentAway;
    private long lastDriving, parkedAt;
    private int awaitingPark = -1;

    /** Called after update on every reading. GPS can report the arrival just before or after Park. */
    public boolean parkedOnArrival(int arrival, ChargePlan[] places, long now, Integer gearP, long fixAge, float accuracy) {
        if (lastDriving > now || now - lastDriving > 60000) lastDriving = 0;
        if (parkedAt > now || now - parkedAt > 30000) parkedAt = 0;
        if (Integer.valueOf(0).equals(gearP)) {
            lastDriving = now;
            parkedAt = 0;
        } else if (Integer.valueOf(1).equals(gearP) && lastDriving != 0) {
            parkedAt = now;
            lastDriving = 0;
        }
        if (at != awaitingPark || (lastDriving == 0 && parkedAt == 0)) awaitingPark = -1;
        if (at < 0 || at >= places.length - 1) return false;
        if (arrival == at && (lastDriving != 0 || parkedAt != 0)) awaitingPark = at;
        if (awaitingPark != at || parkedAt == 0 || !Integer.valueOf(1).equals(gearP)) return false;
        ChargePlan p = places[at];
        // The exit margin keeps the place stable, but opening needs a fresh fix inside its radius.
        if (old || fixAge < 0 || fixAge > 30000 || !hasSpot(p) || !(accuracy >= 0 && accuracy <= p.radius)
                || !(meters(lastLat, lastLon, p.lat, p.lon) <= p.radius)) return false;
        awaitingPark = -1;
        parkedAt = 0;
        return true;
    }

    public Geofence() {}

    /**
     * Resumes where the app left off (the app saves {@link #at}): starting the car where it
     * was parked isn't an arrival, so settings changed by hand there aren't sent over again.
     */
    public Geofence(int at, boolean plugged) {
        this.at = at;
        this.sentHere = at >= 0;
        this.wasPlugged = plugged;
        this.sentAway = plugged;
    }

    /**
     * The odometer with every reading, before update(). Driven further than out of the place since
     * the position last put the car there: it has left, position or not. Without this a drive home
     * with no GPS still counted as Work, with Work's price (an owner's report, 2026-12-24).
     */
    public void odometer(float km, ChargePlan[] places) {
        if (Float.isNaN(km)) return;
        odo = km;
        if (at < 0 || at >= places.length) return;
        if (Float.isNaN(atKm)) { atKm = km; return; }   // from before this was kept: counts from here
        if (Math.abs(km - atKm) > (places[at].radius + EXIT_MARGIN) / 1000f + 0.3f) { at = -1; sentHere = false; atKm = Float.NaN; old = true; }
    }

    /**
     * One position (accuracy in metres; NaN position = no fix) and the plug state.
     * Returns the index of the place whose settings should be sent now, or -1.
     */
    public int update(double lat, double lon, float accuracy, boolean plugged, ChargePlan[] places) {
        boolean fix = !Double.isNaN(lat) && !Double.isNaN(lon);
        if (fix) {   // the same position is handed in until the next one comes, up to two minutes
            if (lat != lastLat || lon != lastLon) old = false;
            lastLat = lat; lastLon = lon;
            if (old) fix = false;
        }
        int send = -1;
        if (fix) {
            if (at >= 0) {
                ChargePlan p = places[at];
                if (!hasSpot(p) || meters(lat, lon, p.lat, p.lon) > p.radius + EXIT_MARGIN) { at = -1; sentHere = false; }
            }
            if (at < 0) {
                double best = Double.MAX_VALUE;
                for (int i = 0; i < places.length; i++) {
                    ChargePlan p = places[i];
                    if (!hasSpot(p) || accuracy > p.radius) continue;
                    double d = meters(lat, lon, p.lat, p.lon);
                    if (d <= p.radius && d < best) { best = d; at = i; }
                }
                if (at >= 0) { sentHere = true; sentAway = false; send = at; }
            }
            atKm = at >= 0 ? odo : Float.NaN;
        }
        boolean plugIn = plugged && !wasPlugged;
        wasPlugged = plugged;
        if (!plugged) sentAway = false;
        if (plugIn && send < 0) {
            if (at >= 0 && !sentHere) { sentHere = true; send = at; }
            else if (at < 0 && fix && !sentAway && awayFrom(lat, lon, accuracy, places)) {
                sentAway = true; send = places.length - 1;
            }
        }
        return send;
    }
}
