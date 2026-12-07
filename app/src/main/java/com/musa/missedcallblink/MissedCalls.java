package com.musa.missedcallblink;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.CallLog;

final class MissedCalls {
    private MissedCalls() {
    }

    /** Missed calls since the user last unlocked the phone, or -1 if no permission. */
    static int count(Context ctx) {
        if (!hasPermission(ctx)) {
            return -1;
        }
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(
                    CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls._ID},
                    CallLog.Calls.TYPE + "=? AND " + CallLog.Calls.DATE + ">?",
                    new String[]{
                            String.valueOf(CallLog.Calls.MISSED_TYPE),
                            String.valueOf(Seen.get(ctx) - Seen.MARGIN_MS)},
                    null);
            return c == null ? 0 : c.getCount();
        } catch (Exception e) {
            return 0;
        } finally {
            if (c != null) {
                c.close();
            }
        }
    }

    /** Works on every Android version (no API 23 checkSelfPermission needed). */
    static boolean hasPermission(Context ctx) {
        return ctx.getPackageManager().checkPermission(
                Manifest.permission.READ_CALL_LOG, ctx.getPackageName())
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean hasUnseen(Context ctx) {
        return count(ctx) > 0;
    }
}
