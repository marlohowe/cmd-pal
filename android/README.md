# CMD Pal for Android

This is a separate native Android app; it does not depend on or port the desktop Python/Tkinter launcher. It includes a user-started floating launcher, installed-app search, favorites and recents, web search, a safe arithmetic calculator, configurable web shortcuts, and a light/dark appearance setting.

## Requirements

- Android Studio with Android SDK Platform 35 and Build Tools installed
- JDK 17
- Gradle 8.9 or later and Android Gradle Plugin 8.7.3 (Android Studio/Gradle resolves the plugin from Google Maven)
- Android 8.0 (API 26) or later to install and run the app

Open this `android` directory in Android Studio and run the `app` configuration on a device or emulator. To build a debug APK from a terminal with Gradle installed, run:

```powershell
cd android
gradle assembleDebug
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`. Install it on a connected device with:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

The tested debug APK from source commit `116df22` is also checked in here as `CMD-Pal-Android-debug.apk`. Install that copy with:

```powershell
adb install -r CMD-Pal-Android-debug.apk
```

The **Android debug APK** GitHub Actions workflow bootstraps JDK 17, Gradle 8.9, and Android SDK 35, runs the unit tests, assembles the same debug APK, and uploads it as the `cmd-pal-android-debug-apk` workflow artifact for 14 days. It runs on pushes to the Android branch when Android files change, or can be started with **Actions → Android debug APK → Run workflow**. The artifact is not a GitHub Release.

## Using the floating launcher

Open CMD Pal and choose **Grant overlay access**. Android opens its system permission screen; enable **Display over other apps** for CMD Pal, return to the app, and tap **Start floating launcher**. The compact translucent pill can be dragged by its title. Tap it to expand the app search, shortcuts, web search, and calculator. Stop it with the close button, the app's **Stop floating launcher** button, or the ongoing notification's **Stop** action.

The overlay is never started on boot. It uses a foreground service and persistent notification only after the user starts it. No contacts, storage, location, or `QUERY_ALL_PACKAGES` permission is requested; app visibility is limited to activities with launcher icons.

Calculator expressions support decimal numbers, parentheses, unary `+`/`-`, and `+`, `-`, `*`, `/`, `//`, `%`, and `**`. Like the desktop calculator, expressions and exponent/base sizes are bounded. Input is parsed by a restricted arithmetic parser, never evaluated as code. Web shortcuts are restricted to `http` and `https` URLs.

## Tests

Run the calculator unit tests in Android Studio, or with Gradle:

```powershell
cd android
gradle testDebugUnitTest
```
