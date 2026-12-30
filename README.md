# FaceTouch Lock

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![minSdk](https://img.shields.io/badge/minSdk-26-blue)
![targetSdk](https://img.shields.io/badge/targetSdk-34-blue)
![Version](https://img.shields.io/badge/version-8.1.0-orange)
![License](https://img.shields.io/badge/license-MIT-green)

**An Android lock screen that uses face unlock from the front camera, animated optical scanner effects, and an app locker.**

> **Status:** Source code is included in this repository. The APK in `apk/` is the 8.1.0-b19 release and was built before the source was added, so it may not match the current source exactly. See [Known limitations](#known-limitations).

## Contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Permissions](#permissions)
- [Download and install](#download-and-install)
- [Build and run](#build-and-run)
- [Continuous integration](#continuous-integration)
- [Known limitations](#known-limitations)
- [Changelog](#changelog)
- [Contributing](#contributing)
- [Security](#security)
- [License](#license)

## Screenshots

| Design | Security |
|:---:|:---:|
| <img src="docs/screenshots/design.jpg" width="260" alt="Design tab"> | <img src="docs/screenshots/security.jpg" width="260" alt="Security tab"> |
| Theme presets, wallpapers and the depth effect | Permissions, lock toggles, match strictness and the backup PIN (masked) |

| Scanner | Tools |
|:---:|:---:|
| <img src="docs/screenshots/scanner.jpg" width="260" alt="Scanner tab"> | <img src="docs/screenshots/tools.jpg" width="260" alt="Tools tab"> |
| The 13 optical scanner animation styles | Quick launch dock, corner shortcuts, notifications and smart gestures |

## Features

**Face unlock**

- Unlocks with the front camera, using ML Kit face detection.
- Enrolled face data is stored on the device only.
- Match strictness is adjustable (72% by default).
- Optional anti-spoof blink check, off by default.
- Intruder selfie after two failed attempts. The latest 15 snapshots are kept on the device.
- Swipe-up 4-digit backup PIN.

**Lock screen look**

- 13 optical scanner animation styles.
- 6 fingerprint icon styles, including a Custom PNG option.
- 7 preset wallpapers plus any photo from your gallery.
- Depth effect that places the foreground subject of the photo over the clock, using ML Kit subject segmentation.
- 6 clock styles, 3 date formats, 5 theme presets and 6 colour presets.
- Unlock chime, haptic feedback, an owner signature and a sticky note.

**Lock screen information**

- Lock screen notifications (1 to 5 shown).
- Charging indicator, media card and step counter.

**Shortcuts and gestures**

- Quick launch app dock with up to 4 apps.
- Corner shortcuts for phone, camera, flashlight and messages.
- Shake to toggle the flashlight, pocket mode, and a low-light screen flash boost.
- Double-tap to sleep.

**App locker**

- Locks chosen apps by detecting the app in the foreground through usage access.

**System**

- Quick Settings tile.
- Restarts after a reboot when the lock or app lock is enabled.
- Optional cooperation with the Moto system lock (on by default).
- Reset all customizations in one step.

## Permissions

The permissions below come from `app/src/main/AndroidManifest.xml`.

| Permission | Used for |
|---|---|
| `CAMERA` | Face unlock and enrolment |
| `ACTIVITY_RECOGNITION` | Step counter on the lock screen |
| `SYSTEM_ALERT_WINDOW` | Drawing the lock screen over other apps |
| `USE_FULL_SCREEN_INTENT` | Showing the lock screen |
| `POST_NOTIFICATIONS` | Notifications from the lock service |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keeping the lock service running |
| `RECEIVE_BOOT_COMPLETED` | Restarting the lock after a reboot |
| `PACKAGE_USAGE_STATS` | App locker (usage access, granted in system settings) |
| `VIBRATE` | Haptic feedback |

The app also asks you to grant a notification listener (for lock screen notifications) and device administrator rights (for the double-tap to sleep action). Both are optional features and can be turned off.

The built APK also includes `INTERNET` and `ACCESS_NETWORK_STATE`. These are added by the libraries the app uses, not by the app's own manifest. The app's own code makes no network requests.

## Download and install

1. Open the [`apk/`](apk/) folder and download `face-touch-lock-8.1.0-b19.apk`.
2. Check the SHA-256 checksum of the file:

   ```
   ec8bd76c70d68048208fa8ebdf5a071cc25dc5ba61b827909ab9d131a8a792f7
   ```

3. On the phone, allow installs from the app you are installing from, then open the file to install.

This repository is private, so you need access to it to download the file.

## Build and run

**Requirements**

- Android Studio, or the command line
- JDK 17
- Android SDK platform 34
- Gradle 8.7 (the wrapper settings point to 8.7, but the Gradle wrapper script is not included in this repository)

**Android Studio**

Open the project folder. Android Studio can generate the Gradle wrapper and sync the project.

**Command line**

With Gradle 8.7 installed:

```
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

No signing configuration is included, so release builds are unsigned.

The app's Gradle setup uses Android Gradle Plugin 8.5.2, Kotlin 1.9.24, compile and target SDK 34, and minimum SDK 26.

## Continuous integration

The workflow in `.github/workflows/build-apk.yml` builds a debug APK on every push to `main` and can also be started by hand. It uses JDK 17 and Gradle 8.7, and uploads the APK as a workflow artifact. It uses no secrets.

## Known limitations

- The MobileFaceNet model file (`app/src/main/assets/mobilefacenet.tflite`) is not included. Without it, face matching uses the built-in Eye-Aligned HOG matcher. If the model file is added, the app uses it automatically.
- The backup PIN is stored in the app's preferences on the device, not hashed. It defaults to `1234` until you change it.
- Face unlock is a convenience feature. Keep a strong backup PIN.
- The APK in `apk/` was built before this source was added. Build from source to get the current code.

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).

## Security

To report a security problem, follow [SECURITY.md](SECURITY.md). Please do not open a public issue for it.

## License

Released under the MIT License. See [LICENSE](LICENSE).

Copyright (c) 2026 raja-lab500
