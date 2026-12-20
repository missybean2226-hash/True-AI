# Ghostline

A private Android-first cellular dialer prototype reconstructed from the user's supplied Emergent / Expo source excerpts.

## Current status

Ghostline has an Expo / React Native interface, secure local storage for four destination numbers, and an Android build workflow. A first native Telecom bridge is now included, but the app is **not yet a replacement default dialer** and does not yet own real calls.

## Implemented

- Expo SDK 58 / React Native project structure and Expo Router entry.
- Dark-first Ghostline styling based on the supplied design guidelines.
- Numeric keypad and handoff to Android's phone app.
- Four manually configured destination slots stored with Expo SecureStore.
- Preview-only active and incoming call screens.
- Local Android Expo module and manifest registration for `GhostlineInCallService`.
- Native microphone-mute bridge that refuses to report success unless Telecom has bound the service and a live call exists.
- CI workflow for Android debug APK builds.

## Not yet enabled

The app does not request Android's default-dialer role. The native service is registered with its in-call-UI metadata disabled because the complete live incoming/ongoing call UI is not yet implemented. The current preview controls do not control real cellular calls. This is an intentional safety gate, not a completed feature.

The next implementation stage is a complete native in-call UI and lifecycle integration, followed by the default-dialer role request and device testing.

## Transfer and carrier limitations

Android's documented number-transfer APIs begin at API level 37; this repository currently targets API 36. Transfer remains disabled. Even where an API exists, the live call must expose the transfer capability and the carrier/network must support it. Caller-ID behavior must be tested rather than assumed.

## Build

GitHub Actions installs dependencies, runs TypeScript checks, runs Expo prebuild, builds `assembleDebug`, and uploads a debug APK only if the workflow succeeds.

For local development:

1. Install Node.js 22.13 or newer and Android Studio / Android SDK.
2. Run `npm install`.
3. Run `npx expo prebuild --platform android --clean`.
4. Run `npx expo run:android`.

## Source reconstruction note

Only three Emergent files were supplied in chat: `design_guidelines.json`, `src/utils/storage/index.ts`, and `app/index.tsx`. The complete Emergent project and original assets were not available, so this repository is a reconstruction rather than a byte-for-byte import.

## Privacy

No sign-up, analytics, ads, backend account, or contacts permission is included. Real phone numbers must never be committed to Git. Destination numbers are stored locally using Expo SecureStore.

## License

No license has been selected.
