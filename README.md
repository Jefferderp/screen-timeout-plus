# Screen Timeout+

Set Android’s screen timeout to any whole number of minutes from **1 minute to 7 days**. The setting belongs to Android, so you can close the app after applying it.

[**Download the APK**](https://github.com/Jefferderp/screen-timeout-plus/releases/latest) · Android 6.0 or later · No root, account, or internet access required

<img src="docs/screen-timeout.png" alt="Screen Timeout+ showing the duration slider, custom minutes field and optional screen-off switch" width="300">

## Set the timeout

1. Move the slider or enter a duration in minutes. For example, enter `90` for an hour and a half.
2. Tap **Set timeout**. If prompted, allow **Modify system settings** and return to the app.
3. Check the system timeout shown in the app. Editing the value alone doesn’t change Android’s setting.

## When another app keeps the screen awake

**Enforce screen-off** is off by default. Turn it on to start a foreground service that locks the screen after the selected interval, even during video playback. Android asks for Device Admin access for one policy: **Lock the screen**.

**Touches don’t reset this timer.** A 10-minute limit can lock the phone 10 minutes into a call or game. The timer starts on wake, when you enable enforcement, when the service restarts, or when the system timeout changes. Android can still put the screen to sleep sooner. After a forced lock, Android may require a PIN, pattern, or password instead of biometrics.

- Stop enforcement with the switch or **Turn off** in the notification. Notification permission is optional.
- If Android stops the service, reopen the app to resume enforcement.
- Switching enforcement off doesn’t revoke Device Admin access. Before uninstalling, open Android Settings, search for **Device admin apps**, select **Screen Timeout+**, and deactivate it.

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
