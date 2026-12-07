package com.musa.missedcallblink;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Remembers the last time the user was looking at the phone (unlocked it).
 * A missed call is "unseen" if it happened after that moment.
 */
final class Seen {
    private static final String PREFS = "missedcallblink";
    private static final String KEY = "ack";

    /**
     * A call only counts as seen if the unlock happened more than this long after the
     * call started. This stops the screen waking up for the incoming call itself
     * (on phones with no lock screen) from marking it as seen.
     */
    static final long MARGIN_MS = 60_000L;

    private Seen() {
    }

    static long get(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long v = p.getLong(KEY, 0L);
        if (v == 0L) { // first run: ignore missed calls from before the app was installed
            v = System.currentTimeMillis();
            p.edit().putLong(KEY, v).commit();
        }
        return v;
    }

    static void ackNow(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong(KEY, System.currentTimeMillis()).commit();
    }
}
