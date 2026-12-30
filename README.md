# Airplay — Native Android Music Player

Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 ExoPlayer**, **Coil**, and **Palette**.

## Build APK with GitHub Actions
1. Push to `main`, or run the **Build APK** workflow manually from the Actions tab.
2. Open the finished run and download the `airplay-debug-apk` artifact.
3. Unzip it to get `app-debug.apk` and install it on an Android 8.0+ device.

## Build from Source
1. Open the project folder in **Android Studio**.
2. Sync Gradle and run on an Android 8.0+ (`API 26+`) device or emulator.
3. Or build via CLI: `gradle assembleDebug`
