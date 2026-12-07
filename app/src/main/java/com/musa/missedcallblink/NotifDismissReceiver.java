package com.musa.missedcallblink;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The user swiped the notification away: do not re-post it until a newer missed call. */
public class NotifDismissReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Config.setDismissedAt(context.getApplicationContext(), System.currentTimeMillis());
    }
}
