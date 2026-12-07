package com.musa.missedcallblink;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TextView status;
    private EditText fEvery, fBlinks, fOn, fOff, fStop;
    private CheckBox fNotif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        status = new TextView(this);
        status.setTextSize(16);
        root.addView(status);

        // ---------- settings ----------
        addHeader(root, "Settings: after a missed call, alert me");
        fEvery = addField(root, "every (seconds, min 10)", Config.everySec(this));
        fBlinks = addField(root, "blink screen (times, 1-20)", Config.blinks(this));
        fOn = addField(root, "screen on for (ms, 100-10000)", Config.onMs(this));
        fOff = addField(root, "screen off for (ms, 100-10000)", Config.offMs(this));
        fStop = addField(root, "stop after (minutes, 0 = until I unlock)", Config.stopMin(this));
        fNotif = new CheckBox(this);
        fNotif.setText("Show missed-call message (lock screen + notifications)");
        fNotif.setChecked(Config.notifOn(this));
        root.addView(fNotif);

        addButton(root, "Save settings", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveSettings();
            }
        });

        // ---------- permissions ----------
        addHeader(root, "Permissions");
        addButton(root, "1. Allow call log access", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 23) {
                    requestPermissions(new String[]{Manifest.permission.READ_CALL_LOG}, 1);
                } else {
                    Toast.makeText(MainActivity.this,
                            "Granted automatically at install on this Android version",
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        addButton(root, "2. Allow notifications (for the message)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
                } else {
                    Toast.makeText(MainActivity.this,
                            "Not needed on this Android version", Toast.LENGTH_SHORT).show();
                }
            }
        });

        addButton(root, "3. Turn off battery optimization", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 23) {
                    startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + getPackageName())));
                } else {
                    Toast.makeText(MainActivity.this,
                            "Not needed on this Android version", Toast.LENGTH_SHORT).show();
                }
            }
        });

        addButton(root, "4. Allow screen lock (makes OFF exact)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                        new ComponentName(MainActivity.this, AdminReceiver.class));
                i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Only used to turn the screen off between blinks.");
                startActivity(i);
            }
        });

        addButton(root, "5. Allow exact alarms (only if asked)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName())));
                } else {
                    Toast.makeText(MainActivity.this, "Already allowed", Toast.LENGTH_SHORT).show();
                }
            }
        });

        addHeader(root, "Test");
        addButton(root, "Test blink + message (lock your phone, wait 10 s)",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Scheduler.scheduleTest(MainActivity.this, 10_000L);
                        Toast.makeText(MainActivity.this,
                                "Lock the phone now. It will blink in 10 seconds.",
                                Toast.LENGTH_LONG).show();
                    }
                });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void addHeader(LinearLayout parent, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(18);
        t.setPadding(0, (int) (20 * getResources().getDisplayMetrics().density), 0, 0);
        parent.addView(t);
    }

    private EditText addField(LinearLayout parent, String label, int value) {
        TextView t = new TextView(this);
        t.setText(label);
        parent.addView(t);
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setSingleLine(true);
        e.setText(String.valueOf(value));
        parent.addView(e);
        return e;
    }

    private void addButton(LinearLayout parent, String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        parent.addView(b);
    }

    private static int num(EditText e, int fallback) {
        try {
            return Integer.parseInt(e.getText().toString().trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private void saveSettings() {
        Config.save(this,
                num(fEvery, Config.DEF_EVERY_SEC),
                num(fBlinks, Config.DEF_BLINKS),
                num(fOn, Config.DEF_ON_MS),
                num(fOff, Config.DEF_OFF_MS),
                num(fStop, Config.DEF_STOP_MIN),
                fNotif.isChecked());
        // Show the values that are really used (out-of-range numbers are corrected).
        fEvery.setText(String.valueOf(Config.everySec(this)));
        fBlinks.setText(String.valueOf(Config.blinks(this)));
        fOn.setText(String.valueOf(Config.onMs(this)));
        fOff.setText(String.valueOf(Config.offMs(this)));
        fStop.setText(String.valueOf(Config.stopMin(this)));
        Scheduler.scheduleNext(this); // apply the new interval now
        if (!fNotif.isChecked()) {
            Notifier.cancel(this);
        }
        refreshStatus();
        long real = Config.intervalMs(this) / 1000L;
        String msg = "Saved.";
        if (real > Config.everySec(this)) {
            msg += " Alert interval raised to " + real + " s so one blink pattern fits.";
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Scheduler.scheduleNext(this); // makes sure the checks are running
        refreshStatus();       // shows the count first...
        Seen.ackNow(this);     // ...then opening the app counts as seeing the calls
        Notifier.cancel(this);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        refreshStatus();
    }

    private boolean notificationsAllowed() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= 24) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            return nm.areNotificationsEnabled();
        }
        return true;
    }

    private void refreshStatus() {
        boolean perm = MissedCalls.hasPermission(this);
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean battery = Build.VERSION.SDK_INT < 23
                || pm.isIgnoringBatteryOptimizations(getPackageName());
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        boolean admin = dpm.isAdminActive(new ComponentName(this, AdminReceiver.class));
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        int missed = perm ? MissedCalls.count(this) : -1;
        int stop = Config.stopMin(this);

        status.setText(
                "Every " + (Config.intervalMs(this) / 1000L) + " s: blink "
                        + Config.blinks(this) + "x (on " + Config.onMs(this) + " ms, off "
                        + Config.offMs(this) + " ms), "
                        + (stop == 0 ? "until you unlock." : "stops " + stop + " min after the call.")
                        + "\n\n"
                        + "Call log access: " + (perm ? "OK" : "NOT SET") + "\n"
                        + "Notifications: " + (notificationsAllowed() ? "OK" : "NOT SET") + "\n"
                        + "Battery optimization off: " + (battery ? "OK" : "NOT SET") + "\n"
                        + "Screen lock permission: " + (admin ? "OK" : "NOT SET (optional)") + "\n"
                        + "Exact alarms: " + (exact ? "OK" : "NOT SET") + "\n"
                        + "Missed calls since you last unlocked: " + (missed < 0 ? "?" : String.valueOf(missed))
                        + "\n");
    }
}
