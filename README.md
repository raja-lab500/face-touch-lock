# FaceTouch Lock

Android app (package `com.arpit.facetouchlock`, app name "FaceTouch Lock").

Current release: **8.1.0-b19** (version code 19). See [CHANGELOG.md](CHANGELOG.md).

## Status

- This repository currently hosts **APK-only releases**. The source code is not included here.
- Downloads are attached to the GitHub Releases page as assets.

## What the app declares

Taken from the app's manifest and resources (not from running it):

- A custom lock screen activity, and a foreground service described in the manifest as: "Pre-mounts custom visual lock screen and protects selected apps with face unlock."
- Face detection using the front camera (the app requires a front camera and bundles ML Kit face detection libraries and models).
- A Quick Settings tile labelled "FaceTouch Lock".
- A notification listener service labelled "FaceTouch Lock Notifications".
- A device administrator receiver with the "force-lock" policy.
- A boot receiver, so the app can start again after the phone restarts.
- Firebase and Google Play services components (for example the ML Kit and transport libraries).

Minimum Android version: **Android 8.0 (API 26)**. Target: Android 14 (API 34).

## Permissions declared

| Permission | What it allows |
| --- | --- |
| `CAMERA` | Use the camera (front camera for face detection) |
| `INTERNET` | Access the internet |
| `ACCESS_NETWORK_STATE` | Check whether the device is online |
| `VIBRATE` | Vibrate the phone |
| `ACTIVITY_RECOGNITION` | Detect physical activity |
| `FOREGROUND_SERVICE` | Run a service in the foreground |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Run a foreground service of the "special use" type |
| `POST_NOTIFICATIONS` | Show notifications |
| `RECEIVE_BOOT_COMPLETED` | Start after the phone restarts |
| `SYSTEM_ALERT_WINDOW` | Draw on top of other apps |
| `USE_FULL_SCREEN_INTENT` | Show full-screen notifications or screens |
| `PACKAGE_USAGE_STATS` | Read app usage statistics (special access, granted in settings) |
| `com.arpit.facetouchlock.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | App-internal permission for its own broadcast receiver |

Some of these, and the device admin and notification access, are only active after you grant them inside Android's settings.

## Install (sideloading)

This app is not installed from the Play Store, so Android needs your permission first.

1. On the phone, open the **Releases** page of this repository and download `face-touch-lock-8.1.0-b19.apk`.
2. Open the downloaded file. If Android blocks it, allow installs from that source: go to **Settings**, then **Apps** or **Install unknown apps**, and allow your browser or file manager. The exact menu names vary by phone and Android version.
3. Tap **Install** and wait for it to finish.
4. Optionally, turn "install unknown apps" back off afterwards.
5. Open **FaceTouch Lock** and grant the permissions and special access it asks for.

Verify the download (optional): the SHA-256 of `face-touch-lock-8.1.0-b19.apk` is

`ec8bd76c70d68048208fa8ebdf5a071cc25dc5ba61b827909ab9d131a8a792f7`

## Versioning

Release tags follow the app version name, for example `v8.1.0-b19`.

## License

No license has been chosen for this repository yet.
