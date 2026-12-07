package com.musa.missedcallblink;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

final class Scheduler {
    static final long INTERVAL_MS = 2 * 60 * 1000L;
    private static final int CODE_PERIODIC = 0;
    private static final int CODE_TEST = 1;

    private Scheduler() {
    }

    /** Schedules the next regular check in 2 minutes (replaces any earlier one). */
    static void scheduleNext(Context ctx) {
        schedule(ctx, INTERVAL_MS, CODE_PERIODIC, false);
    }

    /** Schedules a one-off test blink (ignores the missed-call check). */
    static void scheduleTest(Context ctx, long delayMs) {
        schedule(ctx, delayMs, CODE_TEST, true);
    }

    private static void schedule(Context ctx, long delayMs, int code, boolean test) {
        Context app = ctx.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(app, BlinkReceiver.class);
        intent.putExtra(BlinkReceiver.EXTRA_TEST, test);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getBroadcast(app, code, intent, flags);
        long at = SystemClock.elapsedRealtime() + delayMs;
        boolean exactOk = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        try {
            if (!exactOk) {
                inexact(am, at, pi);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi);
            } else if (Build.VERSION.SDK_INT >= 19) {
                am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi);
            } else {
                am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi); // exact before API 19
            }
        } catch (SecurityException e) {
            inexact(am, at, pi);
        }
    }

    private static void inexact(AlarmManager am, long at, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= 23) {
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi);
        } else {
            am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi);
        }
    }
}
