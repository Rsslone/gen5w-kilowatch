package com.nemesis.kilowatch.core;

import java.util.Calendar;

/**
 * Holidays many time-of-use plans treat like a weekend (#93: PG&E; Ontario's plans). Which ones differs by utility, so the owner ticks them:
 * a bit each, in the order of US or CA, and CANADA for the second list (saved: never change an order).
 * US: one on a Sunday counts on the Monday, when it's observed; on a Saturday it stays there. Canada, as the Ontario Energy Board has it:
 * one on a weekend counts on the next weekday that isn't a holiday itself.
 */
public final class Holidays {
    private Holidays() { }

    public static final String[] US = { "New Year's Day", "MLK Day", "Presidents' Day", "Memorial Day", "Juneteenth", "July 4th",
        "Labor Day", "Columbus Day", "Veterans Day", "Thanksgiving", "Day after Thanksgiving", "Christmas" };
    public static final String[] CA = { "New Year's Day", "Family Day", "Good Friday", "Victoria Day", "Canada Day", "Civic Holiday",
        "Labour Day", "Truth and Reconciliation", "Thanksgiving", "Remembrance Day", "Christmas", "Boxing Day" };
    public static final int CANADA = 1 << 12;
    /** ticked to start with: PG&E's eight; Ontario's ten */
    public static final int US_USUAL = 1 | 1 << 2 | 1 << 3 | 1 << 5 | 1 << 6 | 1 << 8 | 1 << 9 | 1 << 11;
    public static final int CA_USUAL = CANADA | 0xFFF & ~(1 << 7 | 1 << 9);
    /** every bit there is */
    public static final int ALL = (1 << 13) - 1;

    public static String[] names(int set) { return (set & CANADA) != 0 ? CA : US; }

    /** is the day one of those in the set, or the day one of them counts on */
    public static boolean on(int set, Calendar c) {
        if ((set & 0xFFF) == 0) return false;
        int day = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;   // Monday 0 .. Sunday 6
        if ((set & CANADA) == 0) return us(set, c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), day);
        if (ca(set, c)) return true;
        if (day > 2) return false;
        // Monday to Wednesday: is one from the weekend before left for this day, after the days before it took theirs
        Calendar d = (Calendar) c.clone();
        d.add(Calendar.DATE, -day - 2);
        int left = 0;
        for (int i = -2; i <= day; i++, d.add(Calendar.DATE, 1)) {
            boolean its = ca(set, d);
            if (i < 0) { if (its) left++; }
            else if (!its && left-- <= 0) return false;
        }
        return true;
    }

    private static boolean us(int set, int month, int date, int day) {
        int nth = (date - 1) / 7 + 1, k = -1;
        switch (month) {
            case 1: k = fixed(date, day, 1) ? 0 : day == 0 && nth == 3 ? 1 : -1; break;
            case 2: k = day == 0 && nth == 3 ? 2 : -1; break;
            case 5: k = day == 0 && date >= 25 ? 3 : -1; break;
            case 6: k = fixed(date, day, 19) ? 4 : -1; break;
            case 7: k = fixed(date, day, 4) ? 5 : -1; break;
            case 9: k = day == 0 && nth == 1 ? 6 : -1; break;
            case 10: k = day == 0 && nth == 2 ? 7 : -1; break;
            case 11: k = fixed(date, day, 11) ? 8 : day == 3 && nth == 4 ? 9 : day == 4 && date >= 23 && date <= 29 ? 10 : -1; break;
            case 12: k = fixed(date, day, 25) ? 11 : -1; break;
            default: break;
        }
        return k >= 0 && (set >> k & 1) == 1;
    }

    private static boolean fixed(int date, int day, int on) { return date == on || day == 0 && date == on + 1; }

    /** the holiday itself, wherever in the week it falls */
    private static boolean ca(int set, Calendar c) {
        int month = c.get(Calendar.MONTH) + 1, date = c.get(Calendar.DAY_OF_MONTH), day = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int nth = (date - 1) / 7 + 1, k = -1;
        boolean monday = day == 0;
        switch (month) {
            case 1: k = date == 1 ? 0 : -1; break;
            case 2: k = monday && nth == 3 ? 1 : -1; break;
            case 3: case 4: k = day == 4 && month * 100 + date == goodFriday(c.get(Calendar.YEAR)) ? 2 : -1; break;
            case 5: k = monday && date >= 18 && date <= 24 ? 3 : -1; break;
            case 7: k = date == 1 ? 4 : -1; break;
            case 8: k = monday && nth == 1 ? 5 : -1; break;
            case 9: k = monday && nth == 1 ? 6 : date == 30 ? 7 : -1; break;
            case 10: k = monday && nth == 2 ? 8 : -1; break;
            case 11: k = date == 11 ? 9 : -1; break;
            case 12: k = date == 25 ? 10 : date == 26 ? 11 : -1; break;
            default: break;
        }
        return k >= 0 && (set >> k & 1) == 1;
    }

    /** month x 100 + day, two days before Easter (the Gregorian reckoning) */
    public static int goodFriday(int year) {
        int a = year % 19, b = year / 100, c = year % 100, d = b / 4, e = b % 4, g = (8 * b + 13) / 25, h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7, m = (a + 11 * h + 22 * l) / 451;
        int n = h + l - 7 * m + 114, days = (n / 31 == 3 ? 0 : 31) + n % 31 + 1 - 2;   // days since the end of February
        return days > 31 ? 400 + days - 31 : 300 + days;
    }
}
