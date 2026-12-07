package com.musa.missedcallblink;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

public class BlinkReceiver extends BroadcastReceiver {
    static final String EXTRA_TEST = "test";

    @SuppressWarnings("deprecation")
    private static boolean screenIsOn(PowerManager pm) {
        if (android.os.Build.VERSION.SDK_INT >= 20) {
            return pm.isInteractive();
        }
        return pm.isScreenOn();
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);

        if (!test) {
            // Chain the next 2-minute check first so it always keeps going.
            Scheduler.scheduleNext(app);
        }

        PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
        if (screenIsOn(pm)) {
            return; // screen already on, nothing to blink
        }
        if (!test && !MissedCalls.hasUnseen(app)) {
            return;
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
