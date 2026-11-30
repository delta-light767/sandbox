# PHANTOM SPACE

PHANTOM SPACE is a standalone Android app with an embedded BlackBox-based virtual app runtime. It has its own app library and installs imported APKs into the container's virtual package manager rather than Android's normal package installer. It does not integrate with Samsung Secure Folder.

## Virtual app workflow

1. Select a standard APK in PHANTOM SPACE.
2. PHANTOM SPACE copies it into its private import storage.
3. The embedded runtime installs the APK into virtual user 0.
4. The app appears in MY APPS with its virtual install status.
5. OPEN INSIDE routes the launch through the virtual package manager and proxy activities.

The same package may also be installed normally on Android; the virtual copy is maintained by the container with separate container-managed app data.

## Architecture

- Standalone Java Android interface and private APK library.
- Embedded BlackBox runtime source pinned to commit 89b59836c66f173756a4ae258cf379a957649820.
- Virtual package installation, package listing, app launch routing and virtual uninstall through BlackBoxCore.
- Android profile fallback remains a separate OS-managed option; this app does not silently create or administer Android profiles.

## Compatibility and limitations

This is app virtualization, not a complete second Android operating system. The container relies on Android framework hooks, proxy components and native libraries. Some apps may fail because of Play Integrity, DRM, Google Play services, hardware-backed keys, anti-tamper checks, split APK delivery, native ABI requirements, or newer Android/Samsung firmware behaviour. A successful build does not prove that every app runs on a particular device; the virtual install and launch paths must be tested on the target phone.

The runtime source is built into the APK; it is not installed as a separate user-facing app. Imported packages should appear in PHANTOM SPACE's own MY APPS screen after virtual installation. The app's own package installer is not used for guest APKs.

## Build

- JDK 21
- Gradle 8.13
- Android SDK platform 35
- NDK 29.0.13846066
- Minimum Android API 24

GitHub Actions fetches the pinned BlackBox source into third_party/NewBlackbox, builds the runtime modules and creates the debug APK artifact named Phantom-Space-virtual-runtime-debug.

## Package

com.phantomspace.app

Only import APKs from sources you trust. PHANTOM SPACE's container is not a guarantee of complete isolation or compatibility.
