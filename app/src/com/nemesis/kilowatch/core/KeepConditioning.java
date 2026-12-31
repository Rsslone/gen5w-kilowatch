package com.nemesis.kilowatch.core;

/**
 * The car's battery conditioning setting found off (Nick, 2026-12-30): changing the preconditioning preference in Bluelink can
 * leave it off, which nobody notices until a slow fast charge. Turned off while someone was there (here, in the car's EV
 * settings, in another app), it's the owner's choice and stays off until it's on again. Else, with "Keep battery conditioning on"
 * (Settings > Changing settings) it goes back on at the next drive; without it the owner is asked once, in Park.
 */
public final class KeepConditioning {
    /** what to do now: nothing, turn it on, ask the owner (in Park), or only say it's off (driving, not asked yet) */
    public static final int NOTHING = 0, SEND = 1, ASK = 2, TELL = 3;
    /** ms: two readings no further apart than this show a change as it happens */
    static final long CLOSE = 15000;
    /** ms it has to read off before anything is done (the first readings can be old), and between tries */
    static final long SETTLE = 10000, GAP = 20000;
    /** sent at most this often a drive, whatever comes back */
    static final int TRIES = 3;

    /** whether it's meant to be on: it was, and nobody turned it off. Kept over restarts by whoever drives this */
    public boolean wanted;
    /** off without the owner, as far as we know, and they haven't answered */
    public boolean open;
    private int last = -1, tries;
    private boolean lastThere, asked, told;
    private long lastAt, stepAt, readyAt = -1, offAt = -1, sentAt;

    public KeepConditioning(boolean wanted) { this.wanted = wanted; }

    /**
     * One reading. setting: 1 on, 0 off, -1 not read; ready: the car is on; there: the car or the screen is on; park: in Park;
     * keep: the owner's switch; now: ms that only ever go up.
     */
    public int step(int setting, boolean ready, boolean there, boolean park, boolean keep, long now) {
        boolean gap = now - stepAt > 60000;   // the head unit slept
        stepAt = now;
        if (!ready || gap) { readyAt = -1; tries = 0; }
        if (!there || gap) { offAt = -1; asked = told = false; }
        if (ready && readyAt < 0) readyAt = now;
        if (setting < 0) return NOTHING;
        if (setting == 1) wanted = true;
        else if (last == 1 && there && lastThere && now - lastAt <= CLOSE) wanted = false;
        last = setting; lastThere = there; lastAt = now;
        if (setting == 1 || !there) offAt = -1;
        else if (offAt < 0) offAt = now;
        boolean off = wanted && offAt >= 0 && now - offAt >= SETTLE;
        open = off && !keep;
        if (!off) return NOTHING;
        if (keep) {
            if (!ready || now - readyAt < SETTLE || tries >= TRIES || tries > 0 && now - sentAt < GAP) return NOTHING;
            tries++; sentAt = now;
            return SEND;
        }
        if (park) { if (asked) return NOTHING; asked = true; return ASK; }
        if (!ready || asked || told) return NOTHING;
        told = true;
        return TELL;
    }

    /** the owner meant it (or doesn't want to be asked about this one again) */
    public void leaveOff() { wanted = open = false; }
}
