package com.voxelville.game;

/** Pure play-time arithmetic, kept free of Android classes so it can be unit tested. */
final class TimeRules {
    static final long UNLIMITED = Long.MAX_VALUE;
    static final long DAY_MS = 24L * 60 * 60 * 1000;

    private TimeRules() {}

    /** Is a time of day (ms since midnight) inside the [startMin, endMin) window? Windows may cross midnight. */
    static boolean withinWindow(long msOfDay, int startMin, int endMin) {
        if (startMin == endMin) return true;
        long s = startMin * 60000L, e = endMin * 60000L;
        if (s < e) return msOfDay >= s && msOfDay < e;
        return msOfDay >= s || msOfDay < e;
    }

    /** Milliseconds left in the allowed window, or 0 if currently outside it. */
    static long windowRemaining(long msOfDay, int startMin, int endMin) {
        if (startMin == endMin) return UNLIMITED;
        if (!withinWindow(msOfDay, startMin, endMin)) return 0;
        long d = endMin * 60000L - msOfDay;
        if (d <= 0) d += DAY_MS;
        return d;
    }

    /** Milliseconds of the daily allowance left. */
    static long limitRemaining(int limitMin, int bonusMin, long usedMs) {
        return Math.max(0, (limitMin + (long) bonusMin) * 60000L - usedMs);
    }

    /** Formats a duration as H:MM:SS or M:SS. */
    static String format(long ms) {
        if (ms >= UNLIMITED / 2) return "Unlimited";
        long s = Math.max(0, ms) / 1000;
        long h = s / 3600, m = (s / 60) % 60, sec = s % 60;
        if (h > 0) return h + ":" + two(m) + ":" + two(sec);
        return m + ":" + two(sec);
    }

    /** Formats minutes since midnight as HH:MM. */
    static String clock(int minutes) {
        return two(minutes / 60) + ":" + two(minutes % 60);
    }

    private static String two(long v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }
}
