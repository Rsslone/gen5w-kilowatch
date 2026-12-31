package com.nemesis.kilowatch.core;

import java.util.List;

/**
 * The kinds of pop-up (Nick, 2026-12-30), each with its own colour and sign (DashView.sign). DONE: the car took it. INFO: worth knowing,
 * nothing to do. NOTICE: something isn't as asked, or could do with the owner. ERROR: it went wrong. ASK: needs an answer.
 * What the senders say is sorted here, by the sentence: a new one goes in the lists of CoreTest.said.
 */
public final class Say {
    private Say() { }

    public static final int INFO = 0, DONE = 1, NOTICE = 2, ERROR = 3, ASK = 4;

    /** several lines: the one that matters most */
    public static int of(List<String> lines) {
        int k = INFO;
        for (String l : lines) k = Math.max(k, of(l));
        return k;
    }

    public static int of(String l) {
        if (l.startsWith("Stopped: ") || has(l, "Couldn't send", "couldn't do that", "isn't answering", "Can't read")) return ERROR;
        if (has(l, "the car shows", "the car now shows", "The car now shows", "the car took ", "Not sent", "not sent", "nothing sent", "switched off", "settings is off", "Can't st", "can't:", "hasn't started", "didn't",
            "Left out", "in Park first", "no reading", "is starting", "goes on", "keeps waking")) return NOTICE;
        if (l.matches("(Charge limits|Charging current|Off-peak hours|Departures) set.*|Battery Conditioning setting (on|off)|Charging stopped at .*|Limit lowered .*|Limits back .*|Charging again.*"
            + "|(Charge port: )?(The charge port is |Sent\\. The car reports ).*")) return DONE;
        return INFO;
    }

    private static boolean has(String l, String... any) { for (String a : any) if (l.contains(a)) return true; return false; }

    /** "Charge port: The charge port is open." as a title and a line; "Kilowatch: ..." is all title, as the name is on the screen already */
    public static String[] parts(String say) {
        int at = say.indexOf(": ");
        String head = at > 0 && at < 24 ? say.substring(0, at) : "", rest = at > 0 && at < 24 ? say.substring(at + 2) : say;
        if (!rest.isEmpty()) rest = Character.toUpperCase(rest.charAt(0)) + rest.substring(1);
        return head.isEmpty() || head.equals("Kilowatch") ? new String[] { rest, "" } : new String[] { head, rest };
    }
}
