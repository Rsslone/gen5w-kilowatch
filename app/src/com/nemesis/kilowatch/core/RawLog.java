package com.nemesis.kilowatch.core;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The lines of signals.csv, every change in the raw signals. All of them are some 2 KB and one or two change each second, so a
 * whole line is only written now and then: at each start, in a new file, and every WHOLE_MS. In between a line has
 * a + and only what changed: "time,state,+ ODOMETER=1106983 MCU_MG1PWRAVNKWVAL=12", and "-NAME" for one no longer read.
 * tools/expand_signals.py makes whole lines of them again.
 */
public final class RawLog {
    /** so a file cut off or read from the middle isn't lost for long */
    public static final long WHOLE_MS = 30 * 60000L;

    private Map<String, String> was;
    private long wholeAt;

    /** the next line, or null: nothing changed */
    public String line(long time, String state, Map<String, String> now, boolean newFile) {
        if (!newFile && was != null && now.equals(was)) return null;   // as before: another state alone isn't logged
        boolean whole = newFile || was == null || time < wholeAt || time - wholeAt >= WHOLE_MS;
        StringBuilder b = new StringBuilder().append(time).append(',').append(state).append(',');
        int start = b.length();
        if (!whole) b.append('+');
        for (Map.Entry<String, String> e : now.entrySet()) {
            if (!whole && e.getValue().equals(was.get(e.getKey()))) continue;
            if (b.length() > start) b.append(' ');
            b.append(e.getKey()).append('=').append(e.getValue());
        }
        if (whole) wholeAt = time;
        else for (Iterator<String> i = was.keySet().iterator(); i.hasNext();) { String k = i.next(); if (!now.containsKey(k)) b.append(" -").append(k); }
        was = new LinkedHashMap<String, String>(now);
        return b.toString();
    }
}
