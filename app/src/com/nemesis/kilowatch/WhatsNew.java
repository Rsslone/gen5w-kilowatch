package com.nemesis.kilowatch;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * A card with what's new, shown once after an update (DashView, over the Charging page), and
 * again from Settings > About. ID changes whenever LINES do, so each set is shown once. Not
 * shown on a fresh install: nothing there is "new" to its owner.
 */
final class WhatsNew {
    private WhatsNew() { }

    static final String ID = "0.2.2";
    static final String[] LINES = {
        "The Energy page has a new layout, and moves smoothly.",
        "Tap its chart for this drive, or for mi/kWh along the way.",
        "Its range turns amber if you're using more than the car expects.",
        "Your car in its own color: Settings > Changing settings.",
        "A star key can open the Energy page, and a long press can do more.",
        "Fixed: star keys were reset by a restart or a long press.",
        "If yours were reset, set them again: Settings > Keys and pop-ups.",
    };

    /** true once after an update that brought new LINES */
    static boolean due(Context c) {
        SharedPreferences sp = c.getSharedPreferences("settings", Context.MODE_PRIVATE);
        String seen = sp.getString("seenNews", null);
        if (ID.equals(seen)) return false;
        boolean used = seen != null || new java.io.File(c.getFilesDir(), "sessions.csv").exists();
        if (!used) seen(c);   // a fresh install: nothing to show, and not next time either
        return used;
    }

    static void seen(Context c) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("seenNews", ID).apply();
    }
}
