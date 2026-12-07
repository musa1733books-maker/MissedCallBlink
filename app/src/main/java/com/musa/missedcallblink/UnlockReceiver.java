package com.musa.missedcallblink;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The user unlocked the phone, so any missed call up to now counts as seen. */
public class UnlockReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        Seen.ackNow(app);
        Notifier.cancel(app);
    }
}
