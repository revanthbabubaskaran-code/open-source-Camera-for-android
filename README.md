# Stillframe for Android

An independent Android camera/editor prototype. Android 15 or newer.

## Included

- Camera2 preview and JPEG capture, framing ratios, exposure controls, flash, autofocus mode, crop guide, film presets including Superia, editing, poses and subject/face tracking.
- Optional document scanner. It opens only after tapping **Document scanner** and confirming **Open scanner**. Uses Google ML Kit Document Scanner through Google Play services and can export JPEG/PDF.
- Custom launcher icon.

## Build

Open this folder in Android Studio with Android SDK 35, JDK 17 and Gradle 8.9 or compatible Android Gradle Plugin 8.7.3. Build with `gradle assembleDebug`. The scanner requires Google Play services and may download its UI/model components at first use.

## APK

`Stillframe-Android15.apk` is a signed installable Android 15+ build. It was built before the latest camera-preview transform source edit, so rebuild from source to include that edit. Camera behavior and orientation still need testing on target physical devices.

## License

Source is published for review and development. Third-party libraries remain under their own licenses, including ML Kit Document Scanner.
