package com.nemesis.kilowatch;

/** No system windows or mode service in the off-car renderer. */
final class Popups {
    static final int NOTICE = 1, FULL = 2, REMINDER = 3;
    static boolean camera() { return false; }
    static void show(android.content.Context c, int kind) { }
    static void close() { }
}
