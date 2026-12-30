# Contributing to FaceTouch Lock

Thanks for taking the time to help. This is a small app, so small, focused changes are the easiest to review.

## Before you start

- For a bug, open an issue first so we can agree on what is wrong.
- For a new feature, open an issue first. Features that are not already in the app are discussed before any code is written.

## Development setup

- JDK 17
- Android SDK with platform 34
- Android Studio, or the command line with Gradle 8.7

```
gradle assembleDebug
```

## Guidelines

- Follow the existing Kotlin style and the Jetpack Compose and Material 3 patterns already in the project.
- Keep the face matching code in `face/` and the lock screen code in `lock/` separate, as they are now.
- Keep one topic per pull request, and describe what you changed and how you tested it.
- Do not commit build outputs, APKs, keystores, `local.properties` or any file with a password, token or key.

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Make your change and check that `gradle assembleDebug` builds.
3. Open a pull request and describe the change and how you tested it.

By contributing, you agree that your contributions are licensed under the MIT License (see [LICENSE](LICENSE)).
