package com.musa.missedcallblink;

import android.content.Context;
import android.content.SharedPreferences;

/** User settings (saved from the app screen). All getters clamp to safe ranges. */
final class Config {
    private static final String PREFS = "missedcallblink_settings";

    static final int DEF_EVERY_SEC = 120;
    static final int DEF_BLINKS = 2;
    static final int DEF_ON_MS = 1000;
    static final int DEF_OFF_MS = 1000;
    static final int DEF_STOP_MIN = 30;

    private Config() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    static int everySec(Context c) {
        return clamp(sp(c).getInt("every", DEF_EVERY_SEC), 10, 86400);
    }

    static int blinks(Context c) {
        return clamp(sp(c).getInt("blinks", DEF_BLINKS), 1, 20);
    }

    static int onMs(Context c) {
        return clamp(sp(c).getInt("on", DEF_ON_MS), 100, 10000);
    }

    static int offMs(Context c) {
        return clamp(sp(c).getInt("off", DEF_OFF_MS), 100, 10000);
    }

    /** 0 = never stop (keep alerting until you unlock the phone). */
    static int stopMin(Context c) {
        return clamp(sp(c).getInt("stop", DEF_STOP_MIN), 0, 10080);
    }

    static boolean notifOn(Context c) {
        return sp(c).getBoolean("notif", true);
    }

    static long dismissedAt(Context c) {
        return sp(c).getLong("dismissedAt", 0L);
    }

    static void setDismissedAt(Context c, long t) {
        sp(c).edit().putLong("dismissedAt", t).commit();
    }

    static void save(Context c, int every, int blinks, int on, int off, int stop, boolean notif) {
        sp(c).edit()
                .putInt("every", every)
                .putInt("blinks", blinks)
                .putInt("on", on)
                .putInt("off", off)
                .putInt("stop", stop)
                .putBoolean("notif", notif)
                .commit();
    }

    /** Time from the first ON to the last OFF of one alert. */
    static long patternMs(Context c) {
        int n = blinks(c);
        return (long) n * onMs(c) + (long) (n - 1) * offMs(c);
    }

    /** Alert interval, never shorter than one blink pattern + 5 s. */
    static long intervalMs(Context c) {
        return Math.max(everySec(c) * 1000L, patternMs(c) + 5000L);
    }
}
