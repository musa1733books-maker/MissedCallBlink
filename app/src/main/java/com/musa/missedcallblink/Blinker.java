package com.musa.missedcallblink;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;

/**
 * Screen pattern: ON 1s, OFF 1s, ON 1s, OFF.
 * "ON" = wake the screen with a wake lock. "OFF" = release it and lock the device
 * (lock needs the device-admin permission; without it the screen turns off by the
 * system timeout instead).
 */
final class Blinker {
    private static final long STEP_MS = 1000L;

    private Blinker() {
    }

    @SuppressWarnings("deprecation")
    static void run(final Context ctx, final Runnable done) {
        final PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        final PowerManager.WakeLock keepCpu =
                pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "missedcallblink:cpu");
        keepCpu.acquire(10_000L);

        final PowerManager.WakeLock screen = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "missedcallblink:screen");
        final Handler h = new Handler(Looper.getMainLooper());

        final Runnable on = new Runnable() {
            @Override
            public void run() {
                if (!screen.isHeld()) {
                    screen.acquire(STEP_MS + 500);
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
                if (keepCpu.isHeld()) {
                    keepCpu.release();
                }
                if (done != null) {
                    done.run();
                }
            }
        };

        h.post(on);                          // t=0  ON
        h.postDelayed(off, STEP_MS);         // t=1s OFF
        h.postDelayed(on, 2 * STEP_MS);      // t=2s ON
        h.postDelayed(off, 3 * STEP_MS);     // t=3s OFF
        h.postDelayed(finish, 3 * STEP_MS + 300);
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
