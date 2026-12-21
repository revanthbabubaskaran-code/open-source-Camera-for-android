# Stillframe for Android

A standalone Android camera and photo editor prototype for Android 15 or newer. The app source is original and licensed under Apache-2.0. It uses Android platform camera, graphics, media, and sensor APIs without bundling third-party camera SDKs or proprietary scanner services.

## Features

- Camera2 live preview and JPEG capture with continuous autofocus where supported
- Orientation-aware preview, aspect-ratio framing, exposure compensation, and flash/torch controls
- Film-inspired presets including Superia, editing, borders, date, pose overlays, and experimental tracking
- Original vector launcher icon

The camera opens directly in photo mode. There is no document-scanner mode.

## Build

Open in Android Studio with Android SDK 35 and a compatible Android Gradle Plugin 8.7.3 / Gradle 8.9 installation. Build with `gradle assembleDebug`. The project has no app runtime dependencies outside Android platform APIs.

## Release APK

`Stillframe-Android15.apk` is a signed Android 15+ prototype. The source may include changes newer than the bundled APK. Rebuild it before distributing as a current release. Camera behavior remains subject to device-specific testing.

## License

Original Stillframe source is licensed under Apache-2.0. Android platform APIs are used as provided by the Android SDK. No Open Camera GPL code or proprietary scanner SDK is included.

Version 4.7 removes the document-scanner and scan-suggestion controls. It applies a Camera2Basic-style TextureView display transform separately from the sensor-based JPEG orientation. Portrait retains stacked controls and landscape uses a side-control rail. The updated APK still needs verification on the iQOO 15R.
