# PHANTOM SPACE — AVF device diagnostic

## Purpose

This branch temporarily replaces the old BlackBox APK-container launch experience with a read-only diagnostic for the Samsung Galaxy A15 5G (SM-A156), Android 15.

The diagnostic checks:

- Manufacturer, model, device and product identifiers.
- Android release and API level.
- Supported CPU ABIs and whether the diagnostic process is 64-bit.
- Whether Android declares the `android.software.virtualization_framework` feature.
- Whether the AVF Java manager class and service can be accessed by an ordinary app.
- VM capability flags, if the manager is accessible.
- Available and total RAM, plus available app-filesystem storage.

## Safety and limitations

- No root, bootloader unlock, firmware flashing, system partition changes or network connection.
- Does not attempt to create or boot a VM.
- Does not claim that a feature flag or manager means a complete Android guest OS is supported.
- AVF is a privileged/platform feature. A normal APK may be unable to use it even if parts of AVF exist on the device.
- Microdroid is a minimal Android environment, not a ready-made general-purpose Android phone guest.

## Interpreting results

- **Feature absent + manager absent:** the installed system does not expose AVF to this app; stop the on-device VM plan for this stock firmware.
- **Feature present + manager absent:** AVF is not accessible to this ordinary app; this is not sufficient to proceed.
- **Manager present + non-protected capability:** a VM capability is visible, but a full Android guest and permission to launch it remain unproven.
- **Manager present + protected capability:** still requires a separate engineering assessment of guest image, launch permissions, display/input, storage and device-specific compatibility.

## Build

GitHub Actions builds `app/build/outputs/apk/debug/app-debug.apk` and publishes the artifact named `Phantom-Space-AVF-Diagnostic-debug`.

The legacy BlackBox source is no longer a build dependency in this diagnostic branch. Legacy source files are retained in Git for rollback and are not loaded by the diagnostic app.
