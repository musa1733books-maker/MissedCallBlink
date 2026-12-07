package com.musa.missedcallblink;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.CallLog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class MissedCalls {
    private MissedCalls() {
    }

    /** All unseen missed calls from one number. */
    static final class Group {
        String number;
        int count;
        long last; // time of the newest call, ms
    }

    /**
     * Unseen missed calls (since the user last unlocked the phone), grouped by number,
     * newest first. Empty if there is no permission or no unseen call.
     */
    static List<Group> unseen(Context ctx) {
        List<Group> out = new ArrayList<Group>();
        if (!hasPermission(ctx)) {
            return out;
        }
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(
                    CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.NUMBER, CallLog.Calls.DATE},
                    CallLog.Calls.TYPE + "=? AND " + CallLog.Calls.DATE + ">?",
                    new String[]{
                            String.valueOf(CallLog.Calls.MISSED_TYPE),
                            String.valueOf(Seen.get(ctx) - Seen.MARGIN_MS)},
                    CallLog.Calls.DATE + " DESC");
            if (c == null) {
                return out;
            }
            Map<String, Group> map = new LinkedHashMap<String, Group>();
            while (c.moveToNext()) {
                String num = c.getString(0);
                if (num == null || num.trim().length() == 0) {
                    num = "Unknown number";
                }
                long date = c.getLong(1);
                Group g = map.get(num);
                if (g == null) {
                    g = new Group();
                    g.number = num;
                    g.last = date;
                    map.put(num, g);
                }
                g.count++;
                if (date > g.last) {
                    g.last = date;
                }
            }
            out.addAll(map.values());
            // newest group first
            java.util.Collections.sort(out, new java.util.Comparator<Group>() {
                @Override
                public int compare(Group a, Group b) {
                    return a.last == b.last ? 0 : (a.last < b.last ? 1 : -1);
                }
            });
        } catch (Exception ignored) {
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return out;
    }

    static int total(List<Group> groups) {
        int n = 0;
        for (Group g : groups) {
            n += g.count;
        }
        return n;
    }

    /** Missed calls since the user last unlocked the phone, or -1 if no permission. */
    static int count(Context ctx) {
        if (!hasPermission(ctx)) {
            return -1;
        }
        return total(unseen(ctx));
    }

    /** Works on every Android version (no API 23 checkSelfPermission needed). */
    static boolean hasPermission(Context ctx) {
        return ctx.getPackageManager().checkPermission(
                Manifest.permission.READ_CALL_LOG, ctx.getPackageName())
                == PackageManager.PERMISSION_GRANTED;
    }
}
