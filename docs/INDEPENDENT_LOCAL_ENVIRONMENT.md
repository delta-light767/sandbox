# PHANTOM SPACE — Independent Local Environment

## Product decision

PHANTOM SPACE is an independent, local-first Android app-container project. LambdaTest is inspiration only; there is no LambdaTest integration, account, API, server, or dependency. The project must not depend on a third-party hosted simulator.

The selected behavior is **local-only with persistent guest installations and data**.

## What "independent" means in this implementation

The host Android installation remains the owner of the PHANTOM SPACE app process. Inside that app, the embedded BlackBox runtime maintains a separate virtual package/user space for supported guest apps. PHANTOM SPACE owns its launcher UI, app library, imported APK copies, and guest app management.

The implementation must:
- Install guest APKs through the virtual runtime, never through Android's normal PackageInstaller flow.
- Launch guest apps through the virtual runtime.
- Keep imported APKs and library metadata in PHANTOM SPACE private storage.
- Preserve virtual installations and guest data when PHANTOM SPACE is closed or the app is updated in place.
- Provide an in-app home/launcher, app list, and settings/navigation UI.
- Make failures visible and explain compatibility limits rather than silently claiming success.

## Non-negotiable technical boundary

BlackBox is application-level virtualization, not a complete Android operating-system VM. It does not provide a separate guest kernel, boot image, hardware abstraction layer, or guaranteed independent system services. Some apps may rely on Google Play services, Play Integrity, DRM, native ABI features, split APKs, external OBB assets, device attestation, or OS components that the runtime cannot reproduce.

A genuine full Android guest OS would require a separate emulator/VM architecture and substantial device resources. A full VM cannot be promised as a practical, reliable on-device feature for a standard Galaxy A15. Therefore, this branch must describe its isolation accurately and must not claim total OS-level independence.

## Data and persistence rules

- Keep the existing application ID and signing continuity so users can update over the installed app.
- Do not clear the runtime's private data during normal startup or app updates.
- Do not uninstall/reinstall guest packages on every launch.
- Keep guest APK copies and library metadata in app-private storage.
- Removing a guest app must be an explicit user action.
- Uninstalling PHANTOM SPACE or clearing its app data will remove its private virtual environment; Android app-private storage cannot survive that.

## Implementation phases

1. **Independent shell:** build a self-contained launcher/home screen and navigation inside PHANTOM SPACE while retaining the current virtual package manager.
2. **Persistent library:** harden APK import, package identity, restore checks, update/replacement behavior, and storage validation.
3. **Guest app lifecycle:** improve launch, back/home navigation, recent-app handling where supported by BlackBox, and explicit install/update/remove states.
4. **Virtual settings:** expose only settings that can actually be controlled by the embedded runtime; label host-device settings separately.
5. **Compatibility diagnostics:** detect APK format/ABI and show actionable errors for unsupported split packages, missing services, or runtime failures.
6. **Device validation:** build and test on the user's exact Galaxy A15 variant and Android version. A successful CI build alone is not device compatibility proof.

## Acceptance criteria

- No LambdaTest or cloud simulator integration is present.
- Importing an APK does not invoke Android's host package installer.
- Closing and reopening PHANTOM SPACE does not require importing or installing the same guest app again.
- The app library survives an in-place PHANTOM SPACE update signed with the same key.
- Guest apps are launched via BlackBox virtual package APIs.
- Unsupported apps fail with a clear explanation; compatibility is never overstated.
- The UI clearly distinguishes PHANTOM SPACE virtual settings from the physical phone's Android settings.
