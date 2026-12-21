# Stillframe for Android

A standalone Android camera and photo editor prototype for Android 15 or newer. The app source is original and licensed under Apache-2.0. It uses Android platform camera, graphics, media, and sensor APIs without bundling third-party camera SDKs or proprietary scanner services.

## Features

- Camera2 live preview and JPEG capture with continuous autofocus where supported
- Orientation-aware preview, aspect-ratio framing, exposure compensation, and flash/torch controls
- Optional in-app document capture mode using the same camera and crop guide
- Film-inspired presets including Superia, editing, borders, date, pose overlays, and experimental tracking
- Original vector launcher icon

Document capture mode is an in-app camera/crop workflow. It does not use OnePlus private components or Google ML Kit.

## Build

Open in Android Studio with Android SDK 35 and a compatible Android Gradle Plugin 8.7.3 / Gradle 8.9 installation. Build with `gradle assembleDebug`. The project has no app runtime dependencies outside Android platform APIs.

## Release APK

`Stillframe-Android15.apk` is a signed Android 15+ prototype. The source may include changes newer than the bundled APK. Rebuild it before distributing as a current release. Camera behavior remains subject to device-specific testing.

## License

Original Stillframe source is licensed under Apache-2.0. Android platform APIs are used as provided by the Android SDK. No Open Camera GPL code or proprietary scanner SDK is included.

Rotation handling update: Android now recreates the camera activity and session after an orientation change, so the preview stream is opened against the new screen geometry. This change still needs validation on the iQOO 15R. The control layout remains prototype-style and is not yet a full side-rail camera layout.

Version 4.4 adds a landscape side-control rail so camera preview uses nearly all horizontal screen space. Portrait retains stacked controls. Android recreates the camera activity after rotation so Camera2 opens a fresh preview session. This APK compiled and verified but has not yet been tested on the iQOO 15R.
