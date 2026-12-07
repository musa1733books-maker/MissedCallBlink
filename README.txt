MISSED CALL BLINK - how to get the APK (no Android Studio needed)

1. Go to github.com and create a free account (skip if you have one).
2. Click "+" (top right) > New repository. Name it MissedCallBlink. Create it.
3. On the empty repo page click "uploading an existing file".
4. Unzip this zip on your PC. Open the unzipped MissedCallBlink folder, select
   EVERYTHING inside it (including the .github folder, app folder and the .gradle
   files) and drag it into the GitHub upload page. Click "Commit changes".
5. Click the "Actions" tab. A run called "Build APK" starts by itself (about 3-5 min).
   Wait for the green tick.
6. Open that run, scroll to "Artifacts", download MissedCallBlink-apk (a zip),
   unzip it to get app-debug.apk.
7. Copy app-debug.apk to your phone and install it (allow "install unknown apps"
   if Android asks).

VERSION: V004. The APK is named MissedCallBlink_V004-debug.apk and the download from
GitHub is named MissedCallBlink-build-<number>.zip (the number goes up every build).

HOW "SEEN" WORKS: a missed call keeps blinking (every 2 min, screen off) until you
next unlock the phone. This works with any dialer app (Drupe, etc.).

COMPATIBILITY: works on Android 4.0 (API 14) and every newer version. Steps that
do not exist on your Android version (e.g. battery optimization before Android 6)
are skipped automatically.

FIRST RUN ON THE PHONE
Open "Missed Call Blink" and tap the buttons in order:
 1. Allow call log access
 2. Turn off battery optimization (Allow)
 3. Allow screen lock (Activate) - makes the OFF steps exact
 4. Exact alarms - only if the status line shows NOT SET
Then press "Test blink", lock the phone, and watch it blink after 10 seconds.

If the Actions run fails, send me the red error text and I will fix the code.
