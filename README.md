# Sandbox Box

An Android application prototype for importing APK files into a separate virtual app space powered by the BlackBox engine.

## Current project status

This repository contains the Android host application and a GitHub Actions debug-build workflow. The virtualization engine integration is **not yet verified**.

The original project references:

```gradle
implementation 'com.github.ALEX5402:NewBlackbox:main-SNAPSHOT'
```

The upstream NewBlackbox project currently documents integration through its built AAR/modules rather than confirming this Maven coordinate. Therefore, a successful GitHub Actions run must not be assumed until the dependency is resolved and the app is tested on a device.

## Build

1. Open this repository in Android Studio.
2. Use JDK 17 and Android SDK 34.
3. Sync Gradle.
4. Run `gradle assembleDebug` (or build the `app` debug variant).

GitHub Actions runs the same debug build on pushes and manual dispatches. If it succeeds, download the `SandboxBox-debug` artifact from the workflow run.

## App behaviour

- Select an APK using Android's document picker.
- Copy the selected APK into the app's private cache.
- Request installation through the configured BlackBox engine.
- Display installed virtual apps.
- Tap an entry to request launch.
- Long-press an entry to request uninstall.

## Important limitations

- This is a prototype, not a security boundary equivalent to Android's OS-level application sandbox or Samsung Secure Folder.
- Virtualization engines may have compatibility issues with particular Android versions, devices, app architectures, Google services, and app integrity checks.
- Do not import APKs from untrusted sources. A virtualized app can still access data or network resources exposed by the host/engine.
- The app has not been independently security-audited.
- The current UI uses the basic Android framework widgets.

## Upstream engine

The project references [ALEX5402/NewBlackbox](https://github.com/ALEX5402/NewBlackbox). Review its source, license, release notes, and known issues before distributing a build.

## License

The original project files did not include a license. Do not assume the host application is open-source licensed until a license is selected and added. The upstream engine retains its own license and notices.
