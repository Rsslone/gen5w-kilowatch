package com.nemesis.kilowatch.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The battery's size, measured from the owner's own drives: what the car says left the battery (Snapshot.batteryWh, losses
 * included, net of regen) for each percent the level went down. Shown beside the size in use, not used for anything yet (Nick, 2026-12-28).
 *
 * The car's total moves in whole kWh, so a stretch runs from one step of it to a later one, with the level read at both. Only between
 * 80 and 20 %: near the top each percent holds more, near the bottom less (owners' logs, 2026-12-28: 84-86 kWh by the drives from 98 and
 * 90 % down to 77 and 80, 73-76 from 77 to 50, 70 from 44 to 34).
 *
 * Kept without a time, a place or a distance: where from and to, the kWh, the battery's temperature (99: not known) and the health.
 */
public final class PackMeasure {
    public static final String LOG = "pack.csv";
    public static final float TOP = 80, BOTTOM = 20;
    /** a stretch shorter than this says little: the level comes in half percents */
    static final float SHORTEST = 4;
    /** % driven in all before there's a figure, and how far back it looks */
    public static final float NEEDED = 30, WINDOW = 150;
    static final int KEEP = 60;
    /** a longer pause between two readings: the step of the total could have come at any level in between */
    static final long GAP_MS = 30000;

    private final Sessions.Store store;
    private final List<float[]> done = new ArrayList<float[]>();   // from %, to %, kWh; oldest first
    private final List<String> lines = new ArrayList<String>();
    private float lastWh = Float.NaN, from = Float.NaN, fromWh, to, toWh;
    private long lastAt;
    private int temp;

    public PackMeasure(Sessions.Store store) {
        this.store = store;
        String t = store.read(LOG);
        if (t != null) for (String l : t.split("\n")) {
            try {
                String[] x = l.split(",");
                float a = Float.parseFloat(x[0]), b = Float.parseFloat(x[1]), k = Float.parseFloat(x[2]);
                if (fits(a, b, k)) { done.add(new float[] { a, b, k }); lines.add(l); }
            } catch (RuntimeException e) { }   // a line cut off by the power going
        }
    }

    private static boolean fits(float a, float b, float kwh) {
        return a <= TOP && b >= BOTTOM && a - b >= SHORTEST && PackSize.valid(kwh / (a - b) * 100);
    }

    /** every reading */
    public synchronized void update(Snapshot s) {
        boolean driving = s.carOn && !s.plugged && !s.charging && !Float.isNaN(s.batteryWh) && s.soc > 0;
        if (!driving) { end(); lastWh = Float.NaN; return; }
        float step = s.batteryWh - lastWh;   // NaN on the first reading
        boolean broken = s.time - lastAt > GAP_MS || s.time < lastAt || step < 0 || step > 1000;
        lastAt = s.time;
        boolean known = !Float.isNaN(lastWh);
        lastWh = s.batteryWh;
        if (!known || broken) { end(); return; }
        if (step == 0) return;
        if (s.soc < BOTTOM) { end(); return; }
        if (s.soc > TOP) return;
        if (Float.isNaN(from)) { from = s.soc; fromWh = s.batteryWh; temp = s.battTempC == Integer.MIN_VALUE ? 99 : s.battTempC; }
        to = s.soc; toWh = s.batteryWh;
    }

    private void end() {
        if (Float.isNaN(from)) return;
        float a = from, kwh = (toWh - fromWh) / 1000f;
        from = Float.NaN;
        if (!fits(a, to, kwh)) return;
        done.add(new float[] { a, to, kwh });
        lines.add(String.format(Locale.US, "%.1f,%.1f,%.0f,%d,%d", a, to, kwh, temp, PackSize.health));
        while (done.size() > KEEP) { done.remove(0); lines.remove(0); }
        StringBuilder b = new StringBuilder();
        for (String l : lines) b.append(l).append('\n');
        store.write(LOG, b.toString());
    }

    /** how much was driven, in % of the battery, up to WINDOW */
    public synchronized float driven() { return sum()[0]; }

    /** the size in kWh, from the last WINDOW percent driven; NaN before there's enough */
    public synchronized float kwh() {
        float[] x = sum();
        return x[0] < NEEDED ? Float.NaN : x[1] / x[0] * 100;
    }

    private float[] sum() {
        float pct = 0, kwh = 0;
        for (int i = done.size() - 1; i >= 0 && pct < WINDOW; i--) { float[] d = done.get(i); pct += d[0] - d[1]; kwh += d[2]; }
        return new float[] { pct, kwh };
    }
}
