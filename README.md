# Screen Timeout+

Screen Timeout+ has two modes: turn the screen off after inactivity or lock the phone on a fixed timer.

[**Download the APK**](https://github.com/Jefferderp/screen-timeout-plus/releases/latest) · Android 6.0 or later · No root, account, or internet access required

## Mode 1: Inactivity timeout (default)

Android turns off the screen after you stop using your phone. **Each touch restarts the timer.** Apps like video players can keep the screen awake.

**10-minute example:** You wake the screen at 9:00 and scroll at 9:08. If you stop there, the screen turns off at **9:18**.

1. Leave the **Enforce screen-off** switch off.
2. Use the slider or enter a whole number of minutes, from 1 minute to 7 days.
3. Tap **Set timeout**. Allow **Modify system settings** if prompted.

Android saves the setting. You can close the app.

## Mode 2: Enforce screen-off (optional)

Screen Timeout+ starts a countdown each time the screen wakes. When time runs out, the app locks your phone, even during a video or call. **Touches don’t restart the timer.**

**10-minute example:** You wake the screen at 9:00 and scroll at 9:08. The phone still locks at **9:10**.

1. Check **System timeout** for the current countdown length.
2. To change it, choose a duration and tap **Set timeout**. Allow **Modify system settings** if prompted.
3. Turn on **Enforce screen-off** and grant Device Admin access to **Lock the screen**.

To stop the countdown, switch off **Enforce screen-off** or tap **Turn off** in the notification.

<details>
<summary>Timer resets, unlocking, and uninstalling</summary>

- The countdown resets when you enable enforcement, when the system timeout changes, or when the service restarts. Android can turn the screen off sooner.
- If Android stops the foreground service, reopen the app to resume enforcement. Notification permission is optional.
- After a forced lock, Android may require your PIN, pattern, or password instead of biometrics.
- Turning off enforcement leaves Device Admin access in place. Before uninstalling, search Android Settings for **Device admin apps**, select **Screen Timeout+**, and deactivate it.

</details>

## Screenshot

<img src="docs/screen-timeout.png" alt="Screen Timeout+ showing the duration slider, custom minutes field and optional screen-off switch" width="300">

## Installation and verification

The package is `moe.derp.longtimeout`, formerly **Long Screen Timeout**. Version 1.2.1 is a non-debuggable release build signed with the original Android debug certificate to preserve in-place upgrades. A build signed with a different key cannot update an existing installation.

Download the APK and `SHA256SUMS` from the same release. From the download directory, run `sha256sum -c SHA256SUMS`. To check the signing certificate, use Android SDK Build Tools:

```sh
apksigner verify --print-certs screen-timeout-plus-1.2.1.apk
```

Certificate SHA-256: `736dd67f5809df8af946100f300cf1cc8eaa8c3c394dd0175f90046d926e36e2`

## Build from source

With JDK 17 or 21 and Android SDK Platform 35 installed, set `ANDROID_HOME` to the SDK directory and run:

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

The unsigned APK is in `app/build/outputs/apk/release/`. For a local debug build, use `./gradlew assembleDebug`. Signing keys are not included.

[GitHub Actions](https://github.com/Jefferderp/screen-timeout-plus/actions/workflows/maintenance.yml) checks release availability daily. Every 30 days it downloads the APK and verifies the checksum and signing certificate. It does not build or publish releases.
