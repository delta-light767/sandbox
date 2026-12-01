# PHANTOM SPACE — Work Profile Edition

This branch replaces the AVF diagnostic screen with a Device Policy Controller (DPC) prototype for creating a standard Android managed/work profile.

## What this build does

- Checks whether Android advertises managed-user/work-profile support.
- Checks whether Android currently allows managed-profile provisioning.
- Starts Android's official `ACTION_PROVISION_MANAGED_PROFILE` flow with PHANTOM SPACE's `DeviceAdminReceiver`.
- Lets Android create and own the separate profile after the user reviews and approves the system setup screens.
- Detects when PHANTOM SPACE is running as the profile owner inside the work profile.
- Offers a Play Store launch action only from the PHANTOM SPACE copy running inside the managed profile. It never falls back to the personal Play Store.

## Important limitations

- This is a DPC/work-profile prototype, not a complete Android VM.
- The work profile is managed by Android and appears in the device launcher/settings; arbitrary apps cannot be embedded inside the PHANTOM SPACE activity.
- Creating a work profile does not itself provision a Managed Google Play account or bind an EMM to an enterprise. Managed Google Play availability depends on valid Android Enterprise enrollment and enterprise binding.
- On a personally-owned device, Google's Android Enterprise requirements describe enterprise binding and Managed Google Play as EMM capabilities. A standalone DPC APK cannot create that enterprise relationship.
- The app does not create accounts, bypass enterprise enrollment, silently install apps, or modify the personal profile.
- The app does not automatically remove an existing profile. Users manage or remove the work profile through Android Settings.
- Samsung firmware may impose additional restrictions. The APK must be tested on the target SM-A156E before claiming successful provisioning.

## Build

GitHub Actions workflow: **PHANTOM SPACE Work Profile Build**.
Artifact: `PHANTOM-SPACE-Work-Profile-debug`.

## Source safety

This work is isolated on branch `work-profile-companion`. The existing `main` branch and the previous diagnostic branch are not modified.
