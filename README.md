# PHANTOM SPACE

PHANTOM SPACE is a companion dashboard for Samsung Secure Folder and Android's supported private-app workflows.

## What it does

- Detects whether Samsung Secure Folder can be launched from the device.
- Opens Secure Folder when available, or directs the user to Samsung security settings.
- Provides a guided APK workflow for placing an APK inside Secure Folder.
- Explains the difference between normal app installs and protected-space installs.
- Uses a dark, responsive native Android interface.

## Important platform boundary

PHANTOM SPACE is **not** a virtualization engine and does not create a second Android operating system. Ordinary third-party apps cannot silently install APKs into Samsung Secure Folder, administer its security settings, or bypass its authentication. App installation inside Secure Folder must be completed using Samsung's supported UI, such as its own Play Store or Add files / My Files flow.

Secure Folder availability depends on the exact Galaxy model, firmware, region, and Samsung account configuration. The app's launch check is best-effort; a missing launch intent does not conclusively prove the feature is unsupported.

## Build

- JDK 17
- Gradle 8.13
- Android SDK platform 35
- Minimum Android API 24
- Java 17 source compatibility

Run:

```bash
gradle :app:assembleDebug
```

GitHub Actions builds the debug APK on pushes to `main` and on manual dispatch. Download the `Phantom-Space-debug` artifact from the successful workflow run.

## Package

`com.phantomspace.app`

## Safety

Only install APKs from sources you trust. Secure Folder provides Samsung-managed separation, but no app should promise absolute protection from every threat.
