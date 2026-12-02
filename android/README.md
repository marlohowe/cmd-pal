# CMD Pal for Android

This is a separate native Android app; it does not depend on or port the desktop Python/Tkinter launcher. It includes a user-started floating launcher, installed-app search, favorites and recents, configurable web search, a safe arithmetic calculator, configurable web shortcuts, and appearance settings.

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

The **Android tests** GitHub Actions workflow bootstraps JDK 17, Gradle 8.9, and Android SDK 35, then runs the calculator unit tests on Android changes.

## Signed Android release

A release APK is signed with a persistent upload key. Generate a new PKCS#12 keystore locally with JDK 17:

```powershell
.\create-release-keystore.ps1
```

When `keytool` asks for the private-key password, press Enter to reuse the keystore password. The script writes the keystore and its Base64 value under `release-signing\`, which is git-ignored. Back up `cmd-pal-release.p12` securely. In the repository's **Settings → Secrets and variables → Actions**, add:

- `ANDROID_KEYSTORE_BASE64`: the contents of `release-signing\ANDROID_KEYSTORE_BASE64.txt`
- `ANDROID_KEYSTORE_PASSWORD`: the password used to create the keystore

Never commit or paste the keystore or password into chat. Once those secrets are configured, run **Actions → Android release → Run workflow**. The workflow tests and builds the signed release APK, then creates a GitHub Release with tag `android-v<version_name>` and attaches `app-release.apk`. Increase `version_code` for every subsequent Android update. The first release defaults to version name `1.0.0` and version code `1`.

## Using the floating launcher

Open CMD Pal and choose **Grant overlay access**. Android opens its system permission screen; enable **Display over other apps** for CMD Pal, return to the app, and tap **Start floating launcher**. The small translucent pill can be dragged by its title. Tap it to expand the app search, shortcuts, web search, and calculator. In **Settings and shortcuts**, adjust compact mode, panel size, transparency, and the Google/DuckDuckGo/Bing search provider; changes apply to a running overlay immediately. Stop it with the close button, the app's **Stop floating launcher** button, or the ongoing notification's **Stop** action.

Appearance, search provider, shortcuts, favorites, and recents are stored locally in CMD Pal's private app preferences. Android backup is disabled, so these settings remain on the device and are not included in cloud backups.

The overlay is never started on boot. It uses a foreground service and persistent notification only after the user starts it. No contacts, storage, location, or `QUERY_ALL_PACKAGES` permission is requested; app visibility is limited to activities with launcher icons.

Calculator expressions support decimal numbers, parentheses, unary `+`/`-`, and `+`, `-`, `*`, `/`, `//`, `%`, and `**`. Like the desktop calculator, expressions and exponent/base sizes are bounded. Input is parsed by a restricted arithmetic parser, never evaluated as code. Web shortcuts are restricted to `http` and `https` URLs.

## Tests

Run the calculator unit tests in Android Studio, or with Gradle:

```powershell
cd android
gradle testDebugUnitTest
```
