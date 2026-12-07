package com.musa.missedcallblink;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

import java.util.List;

public class BlinkReceiver extends BroadcastReceiver {
    static final String EXTRA_TEST = "test";

    @SuppressWarnings("deprecation")
    private static boolean screenIsOn(PowerManager pm) {
        if (android.os.Build.VERSION.SDK_INT >= 20) {
            return pm.isInteractive();
        }
        return pm.isScreenOn();
    }

    @SuppressWarnings("deprecation")
    private static boolean isLocked(Context ctx) {
        android.app.KeyguardManager km =
                (android.app.KeyguardManager) ctx.getSystemService(Context.KEYGUARD_SERVICE);
        if (android.os.Build.VERSION.SDK_INT >= 16) {
            return km.isKeyguardLocked();
        }
        return km.inKeyguardRestrictedInputMode();
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);

        if (!test) {
            // Chain the next check first so it always keeps going.
            Scheduler.scheduleNext(app);
        }

        PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
        boolean screenOn = screenIsOn(pm);
        if (screenOn && !isLocked(app)) {
            // Screen on and phone unlocked: the user is looking at it, so calls are seen.
            Seen.ackNow(app);
            Notifier.cancel(app);
            return;
        }

        List<MissedCalls.Group> groups = MissedCalls.unseen(app);
        if (test) {
            Notifier.showSample(app);
        } else if (groups.isEmpty()) {
            Notifier.cancel(app);
        } else {
            Notifier.show(app, groups); // also refreshes the "5 min ago" text
        }

        if (screenOn) {
            return; // screen already on (locked): nothing to blink
        }
        if (!test) {
            if (groups.isEmpty()) {
                return;
            }
            int stopMin = Config.stopMin(app);
            long newest = groups.get(0).last;
            if (stopMin > 0 && System.currentTimeMillis() - newest > stopMin * 60000L) {
                return; // alert window over for this missed call
            }
        }

        final PendingResult pending = goAsync();
        Blinker.run(app, new Runnable() {
            @Override
            public void run() {
                pending.finish();
            }
        });
    }
}
