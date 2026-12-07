package com.musa.missedcallblink;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TextView status;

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

        addButton(root, "2. Turn off battery optimization", new View.OnClickListener() {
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

        addButton(root, "3. Allow screen lock (makes OFF exact)", new View.OnClickListener() {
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

        addButton(root, "4. Allow exact alarms (only if asked)", new View.OnClickListener() {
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

        addButton(root, "Test blink (lock your phone, wait 10 s)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Scheduler.scheduleTest(MainActivity.this, 10_000L);
                Toast.makeText(MainActivity.this,
                        "Lock the phone now. It will blink in 10 seconds.", Toast.LENGTH_LONG).show();
            }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void addButton(LinearLayout parent, String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        parent.addView(b);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Scheduler.scheduleNext(this); // makes sure the 2-minute checks are running
        refreshStatus();       // shows the count first...
        Seen.ackNow(this);     // ...then opening the app counts as seeing the calls
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        refreshStatus();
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

        status.setText(
                "Checks every 2 minutes. If a missed call is unseen and the screen is off, "
                        + "it blinks ON-OFF-ON-OFF (1 s each).\n\n"
                        + "Call log access: " + (perm ? "OK" : "NOT SET") + "\n"
                        + "Battery optimization off: " + (battery ? "OK" : "NOT SET") + "\n"
                        + "Screen lock permission: " + (admin ? "OK" : "NOT SET (optional)") + "\n"
                        + "Exact alarms: " + (exact ? "OK" : "NOT SET") + "\n"
                        + "Missed calls since you last unlocked: " + (missed < 0 ? "?" : String.valueOf(missed))
                        + "\n");
    }
}
