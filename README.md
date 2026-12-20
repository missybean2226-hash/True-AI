# Ghostline

A private Android-first cellular dialer prototype reconstructed from the user's supplied Emergent / Expo source excerpts.

## Current status

**Expo / React Native foundation committed.** This repository now contains a runnable UI prototype, secure local storage for four destination numbers, dialer handoff to Android's phone app, preview screens, and an Android build workflow.

This is not yet a replacement default dialer. It does not yet own live incoming calls, live in-call controls, or carrier transfers. The active and incoming call screens are explicitly labeled previews.

## Implemented

- Expo SDK 58 / React Native project structure and Expo Router entry.
- Dark-first Ghostline styling based on the supplied design guidelines.
- Numeric keypad and number entry.
- Open the Android system dialer with the entered number.
- Four manually configured destination slots stored with Expo SecureStore (Android Keystore-backed).
- Preview-only active and incoming call screens.
- Hooded transfer-control visual placeholder and four-slot selection panel.
- Explicit warning when a transfer is selected: no network transfer is attempted.
- GitHub Actions Android debug-build workflow.

## Critical telephony status

Android's current Telecom API documents Call.transfer(Uri, boolean) and CAPABILITY_TRANSFER beginning at API level 37. A call can only be transferred when the active call exposes the required capability. The app must also implement the default-dialer role and a real InCallService to own incoming and ongoing call UI. Device/OEM and carrier support must be verified; caller-ID behavior must be tested rather than assumed.

The current project does not yet contain that native service or a verified carrier integration. No call-transfer success is claimed.

## Build

The workflow in .github/workflows/android-build.yml installs dependencies, runs Expo prebuild, builds assembleDebug, and uploads the debug APK as a workflow artifact. A successful artifact will only exist after the workflow actually passes.

For local development:

1. Install Node.js 22.13 or newer and Android Studio / Android SDK.
2. Run npm install.
3. Run npx expo install --fix.
4. Run npx expo prebuild --platform android.
5. Run npx expo run:android.

## Source reconstruction note

Only three Emergent files were supplied in the chat: design_guidelines.json, src/utils/storage/index.ts, and app/index.tsx. Their design and architecture have informed this foundation. The complete Emergent project, assets, package manifest, and remaining source files were not available, so this repository is a clean reconstruction rather than a byte-for-byte import.

## Privacy

No sign-up, analytics, ads, backend account, or contacts permission is included. Real phone numbers should never be committed to Git. Destination numbers are stored locally using Android Keystore-backed secure storage.

## License

No license has been selected.
