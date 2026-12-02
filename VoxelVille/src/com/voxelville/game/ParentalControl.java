package com.voxelville.game;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * Stores the parent PIN (salted, iterated SHA-256 hash) and the play-time rules,
 * and tracks how long the game has been played today.
 */
final class ParentalControl {
    enum Status { OK, TIME_UP, OUTSIDE_HOURS }

    static final int MAX_ATTEMPTS = 5;
    static final long LOCKOUT_MS = 60_000;
    private static final int HASH_ROUNDS = 20_000;

    private final SharedPreferences p;

    ParentalControl(Context c) {
        p = c.getApplicationContext().getSharedPreferences("parental", Context.MODE_PRIVATE);
        pruneOldDays();
    }

    // ---- PIN ---------------------------------------------------------------------------------

    boolean isSetUp() {
        return p.contains("pin_hash");
    }

    void setUp(String pin, String question, String answer) {
        String salt = newSalt();
        p.edit()
                .putString("pin_salt", salt)
                .putString("pin_hash", hash(salt, pin))
                .putString("rq", question.trim())
                .putString("ra_salt", salt)
                .putString("ra_hash", hash(salt, normalize(answer)))
                .putBoolean("limit_on", true)
                .putInt("limit_weekday", 60)
                .putInt("limit_weekend", 90)
                .putBoolean("hours_on", false)
                .putInt("hours_start", 7 * 60)
                .putInt("hours_end", 20 * 60)
                .putInt("break_every", 30)
                .apply();
    }

    void changePin(String pin) {
        String salt = newSalt();
        p.edit().putString("pin_salt", salt).putString("pin_hash", hash(salt, pin)).apply();
        resetAttempts();
    }

    static boolean isValidPin(String pin) {
        return pin != null && pin.matches("\\d{4,8}");
    }

    /** Milliseconds until another PIN attempt is allowed, or 0. */
    long lockoutRemainingMs() {
        long until = p.getLong("lock_until", 0);
        long now = System.currentTimeMillis();
        // If the clock was moved backwards, never lock for longer than the lockout period.
        if (until - now > LOCKOUT_MS) {
            until = now + LOCKOUT_MS;
            p.edit().putLong("lock_until", until).apply();
        }
        return Math.max(0, until - now);
    }

    boolean checkPin(String pin) {
        if (lockoutRemainingMs() > 0 || pin == null) return false;
        boolean ok = hash(p.getString("pin_salt", ""), pin).equals(p.getString("pin_hash", "-"));
        recordAttempt(ok);
        return ok;
    }

    String recoveryQuestion() {
        return p.getString("rq", "");
    }

    boolean checkRecoveryAnswer(String answer) {
        if (lockoutRemainingMs() > 0 || answer == null) return false;
        boolean ok = hash(p.getString("ra_salt", ""), normalize(answer)).equals(p.getString("ra_hash", "-"));
        recordAttempt(ok);
        return ok;
    }

    private void recordAttempt(boolean ok) {
        if (ok) {
            resetAttempts();
            return;
        }
        int fails = p.getInt("fails", 0) + 1;
        SharedPreferences.Editor e = p.edit().putInt("fails", fails);
        if (fails >= MAX_ATTEMPTS) e.putInt("fails", 0).putLong("lock_until", System.currentTimeMillis() + LOCKOUT_MS);
        e.apply();
    }

    private void resetAttempts() {
        p.edit().putInt("fails", 0).putLong("lock_until", 0).apply();
    }

    private static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static String newSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return hex(b);
    }

    private static String hash(String salt, String secret) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = (salt + ":" + secret).getBytes("UTF-8");
            for (int i = 0; i < HASH_ROUNDS; i++) {
                md.update(salt.getBytes("UTF-8"));
                h = md.digest(h);
            }
            return hex(h);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format(Locale.US, "%02x", x & 0xff));
        return sb.toString();
    }

    // ---- Settings ----------------------------------------------------------------------------

    boolean limitOn() { return p.getBoolean("limit_on", true); }
    int weekdayLimit() { return p.getInt("limit_weekday", 60); }
    int weekendLimit() { return p.getInt("limit_weekend", 90); }
    boolean hoursOn() { return p.getBoolean("hours_on", false); }
    int hoursStart() { return p.getInt("hours_start", 7 * 60); }
    int hoursEnd() { return p.getInt("hours_end", 20 * 60); }
    /** Minutes of continuous play between break reminders; 0 = off. */
    int breakEvery() { return p.getInt("break_every", 30); }

    void saveSettings(boolean limitOn, int weekday, int weekend, boolean hoursOn, int start, int end, int breakEvery) {
        p.edit()
                .putBoolean("limit_on", limitOn)
                .putInt("limit_weekday", weekday)
                .putInt("limit_weekend", weekend)
                .putBoolean("hours_on", hoursOn)
                .putInt("hours_start", start)
                .putInt("hours_end", end)
                .putInt("break_every", breakEvery)
                .apply();
    }

    // ---- Usage tracking ----------------------------------------------------------------------

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    private void pruneOldDays() {
        String t = today();
        SharedPreferences.Editor e = p.edit();
        for (Map.Entry<String, ?> en : p.getAll().entrySet()) {
            String k = en.getKey();
            if ((k.startsWith("used_") || k.startsWith("bonus_")) && !k.endsWith(t)) e.remove(k);
        }
        e.apply();
    }

    long usedTodayMs() { return p.getLong("used_" + today(), 0); }
    int bonusTodayMin() { return p.getInt("bonus_" + today(), 0); }

    void addUsedMs(long ms) {
        if (ms <= 0) return;
        // Ignore huge jumps (e.g. device asleep while the activity was technically resumed).
        ms = Math.min(ms, 5000);
        String k = "used_" + today();
        p.edit().putLong(k, p.getLong(k, 0) + ms).apply();
    }

    void resetToday() {
        p.edit().remove("used_" + today()).remove("bonus_" + today()).apply();
    }

    void addBonusMinutes(int min) {
        String k = "bonus_" + today();
        p.edit().putInt(k, p.getInt(k, 0) + min).apply();
    }

    /** Lets the child play outside the allowed hours for a while. */
    void allowOutsideHours(int min) {
        long base = Math.max(System.currentTimeMillis(), p.getLong("override_until", 0));
        p.edit().putLong("override_until", base + min * 60000L).apply();
    }

    int todaysLimit() {
        int dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        boolean weekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY;
        return weekend ? weekendLimit() : weekdayLimit();
    }

    private static long msOfDay() {
        Calendar c = Calendar.getInstance();
        return ((c.get(Calendar.HOUR_OF_DAY) * 60L + c.get(Calendar.MINUTE)) * 60 + c.get(Calendar.SECOND)) * 1000
                + c.get(Calendar.MILLISECOND);
    }

    long limitRemainingMs() {
        if (!limitOn()) return TimeRules.UNLIMITED;
        return TimeRules.limitRemaining(todaysLimit(), bonusTodayMin(), usedTodayMs());
    }

    long hoursRemainingMs() {
        if (!hoursOn()) return TimeRules.UNLIMITED;
        long r = TimeRules.windowRemaining(msOfDay(), hoursStart(), hoursEnd());
        long override = p.getLong("override_until", 0) - System.currentTimeMillis();
        return Math.max(r, Math.max(0, override));
    }

    long remainingMs() {
        return Math.min(limitRemainingMs(), hoursRemainingMs());
    }

    Status status() {
        if (hoursRemainingMs() <= 0) return Status.OUTSIDE_HOURS;
        if (limitRemainingMs() <= 0) return Status.TIME_UP;
        return Status.OK;
    }
}
