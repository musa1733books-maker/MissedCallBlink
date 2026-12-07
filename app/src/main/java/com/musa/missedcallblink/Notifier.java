package com.musa.missedcallblink;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.CallLog;

import java.util.ArrayList;
import java.util.List;

/** Shows the missed-call message in the notification shade and on the lock screen. */
final class Notifier {
    private static final String CHANNEL = "missed_calls";
    private static final int ID = 1;

    private Notifier() {
    }

    /** Posts / refreshes the notification for the unseen calls (newest group first). */
    static void show(Context ctx, List<MissedCalls.Group> groups) {
        if (!Config.notifOn(ctx) || groups.isEmpty()) {
            return;
        }
        // The user swiped it away: stay quiet until a newer missed call arrives.
        if (groups.get(0).last <= Config.dismissedAt(ctx)) {
            return;
        }
        post(ctx, groups, System.currentTimeMillis());
    }

    /** Test button: shows an example so you can check the look and the lock screen. */
    static void showSample(Context ctx) {
        long now = System.currentTimeMillis();
        List<MissedCalls.Group> g = new ArrayList<MissedCalls.Group>();
        MissedCalls.Group a = new MissedCalls.Group();
        a.number = "0300 1234567";
        a.count = 2;
        a.last = now - 5 * 60000L;
        g.add(a);
        MissedCalls.Group b = new MissedCalls.Group();
        b.number = "0321 7654321";
        b.count = 1;
        b.last = now - 6 * 60000L;
        g.add(b);
        post(ctx, g, now);
    }

    static void cancel(Context ctx) {
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(ID);
        }
    }

    static String ago(long then, long now) {
        long m = Math.max(0L, (now - then) / 60000L);
        if (m < 1) {
            return "just now";
        }
        if (m < 60) {
            return m + " min ago";
        }
        long h = m / 60;
        long r = m % 60;
        if (h >= 24) {
            long d = h / 24;
            return d + (d == 1 ? " day ago" : " days ago");
        }
        return r == 0 ? h + " h ago" : h + " h " + r + " min ago";
    }

    private static String callsFrom(int count) {
        return count + (count == 1 ? " missed call from" : " missed calls from");
    }

    private static void post(Context ctx, List<MissedCalls.Group> groups, long now) {
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        int total = MissedCalls.total(groups);

        // Full text:
        //   2 missed calls from
        //   0300 1234567 (5 min ago)
        //
        //   1 missed call from
        //   0321 7654321 (6 min ago)
        StringBuilder full = new StringBuilder();
        for (int i = 0; i < groups.size(); i++) {
            MissedCalls.Group g = groups.get(i);
            if (i > 0) {
                full.append("\n\n");
            }
            full.append(callsFrom(g.count)).append('\n')
                    .append(g.number).append(" (").append(ago(g.last, now)).append(')');
        }

        // One-line version (shown when the notification is collapsed).
        MissedCalls.Group first = groups.get(0);
        String summary = callsFrom(first.count) + " " + first.number
                + " (" + ago(first.last, now) + ")";
        if (groups.size() > 1) {
            summary += "  +" + (groups.size() - 1) + " more";
        }
        String title = total + (total == 1 ? " missed call" : " missed calls");

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL, "Missed calls", NotificationManager.IMPORTANCE_HIGH);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            ch.setSound(null, null);       // the screen blink is the alert
            ch.enableVibration(false);
            nm.createNotificationChannel(ch);
        }

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
        b.setSmallIcon(android.R.drawable.sym_call_missed)
                .setContentTitle(title)
                .setContentText(summary)
                .setWhen(first.last)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_HIGH);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            b.setVisibility(Notification.VISIBILITY_PUBLIC); // show full text on lock screen
        }
        if (Build.VERSION.SDK_INT >= 16) {
            b.setStyle(new Notification.BigTextStyle().bigText(full.toString()));
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        Intent open = new Intent(Intent.ACTION_VIEW);
        open.setType(CallLog.Calls.CONTENT_TYPE);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        b.setContentIntent(PendingIntent.getActivity(ctx, 2, open, flags));
        b.setDeleteIntent(PendingIntent.getBroadcast(
                ctx, 3, new Intent(ctx, NotifDismissReceiver.class), flags));

        Notification n = Build.VERSION.SDK_INT >= 16 ? b.build() : b.getNotification();
        try {
            nm.notify(ID, n);
        } catch (Exception ignored) {
        }
    }
}
