# PHANTOM SPACE

PHANTOM SPACE is a standalone Android app with its own private APK library and app-management interface. It does not integrate with Samsung Secure Folder.

## Hybrid architecture in this build

1. **Standalone shell and library** — PHANTOM SPACE maintains its own local imported-APK catalogue in app-private storage.
2. **Android install/launch layer** — imported APKs are handed to Android's official package installer after the user grants the required install-unknown-apps permission. Apps installed in the current Android profile can be discovered and launched from the library.
3. **Profile fallback** — Android-managed work or secondary profiles can provide OS-level separation when the device owner or administrator provisions them. PHANTOM SPACE cannot silently create or administer those profiles.
4. **Embedded container runtime** — the interface identifies this as an inactive capability in this build. No APK is claimed to be running virtually. A compatible runtime engine must be integrated and verified on the target Android firmware before in-container launch can be advertised.

## Important Android limitations

- Importing an APK does not install it or create a second app instance.
- Android normally permits one installed instance of a package per user/profile. A separate copy with independent app data requires another Android profile or a compatible container runtime.
- Ordinary third-party apps cannot create a complete second Android OS on a stock phone.
- A regular app cannot silently install packages inside another profile.
- Play Store and apps relying on Google Play Services, Play Integrity, DRM, hardware-backed keys, or special native components may not work in third-party containers.
- The app list uses QUERY_ALL_PACKAGES; distribution through Google Play would require policy review and an eligible core use case.

## Current working features

- Standalone PHANTOM SPACE dark interface.
- Local APK import and persistent library catalogue.
- APK metadata inspection before adding it.
- Safe content-URI handoff to Android's package installer.
- Discovery and launch of apps installed in the current Android profile.
- Clear status messaging for container/profile capabilities.

## Build

- JDK 17
- Gradle 8.13
- Android SDK platform 35
- Minimum Android API 24
- Java 17

Run: gradle :app:assembleDebug

GitHub Actions builds the debug APK on pushes to main and manual dispatch. Download the Phantom-Space-debug artifact from a successful workflow run.

## Package

com.phantomspace.app

Only import APKs from sources you trust. Android's package installer remains responsible for installation and confirmation.
