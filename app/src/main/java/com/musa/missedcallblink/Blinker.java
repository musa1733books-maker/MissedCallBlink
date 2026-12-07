package com.musa.missedcallblink;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;

/**
 * Screen pattern from the settings: (ON x ms, OFF y ms) repeated N times, ending OFF.
 * "ON" = wake the screen with a wake lock. "OFF" = release it and lock the device
 * (lock needs the device-admin permission; without it the screen turns off by the
 * system timeout instead).
 */
final class Blinker {
    /** The receiver is released after this long even if the pattern is still running. */
    private static final long RECEIVER_MAX_MS = 8000L;

    private Blinker() {
    }

    @SuppressWarnings("deprecation")
    static void run(final Context ctx, final Runnable done) {
        final int n = Config.blinks(ctx);
        final long onMs = Config.onMs(ctx);
        final long offMs = Config.offMs(ctx);
        final long end = Config.patternMs(ctx); // time of the last OFF

        final PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        final PowerManager.WakeLock keepCpu =
                pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "missedcallblink:cpu");
        keepCpu.acquire(end + 3000L);

        final PowerManager.WakeLock screen = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "missedcallblink:screen");
        final Handler h = new Handler(Looper.getMainLooper());

        final Runnable on = new Runnable() {
            @Override
            public void run() {
                if (!screen.isHeld()) {
                    screen.acquire(onMs + 500);
                }
            }
        };
        final Runnable off = new Runnable() {
            @Override
            public void run() {
                if (screen.isHeld()) {
                    screen.release();
                }
                lockScreen(ctx);
            }
        };
        final Runnable finish = new Runnable() {
            @Override
            public void run() {
                if (screen.isHeld()) {
                    screen.release();
                }
                if (keepCpu.isHeld()) {
                    keepCpu.release();
                }
            }
        };

        long t = 0;
        for (int i = 0; i < n; i++) {
            h.postDelayed(on, t);
            t += onMs;
            h.postDelayed(off, t);
            t += offMs;
        }
        h.postDelayed(finish, end + 300L);
        if (done != null) {
            h.postDelayed(done, Math.min(end + 300L, RECEIVER_MAX_MS));
        }
    }

    private static void lockScreen(Context ctx) {
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager) ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName admin = new ComponentName(ctx, AdminReceiver.class);
            if (dpm != null && dpm.isAdminActive(admin)) {
                dpm.lockNow();
            }
        } catch (Exception ignored) {
        }
    }
}
