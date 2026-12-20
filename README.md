# Ghostline

A private Android-first cellular dialer prototype reconstructed from source excerpts supplied in chat.

## Implemented
- Expo SDK 58 / React Native dialer with dark Ghostline styling.
- Four manually configured destination slots stored with Expo SecureStore.
- Android Telecom service and local Expo native module.
- Native incoming call screen with Answer and Decline.
- Native active-call screen with Mute, Hold/Resume, Speaker, Bluetooth when available, DTMF keypad, and End Call.
- Live call identity and state read from Android Telecom.
- User-approved Android default-phone-app role request and ACTION_DIAL tel intent filter.
- Native microphone mute refuses to report success unless Telecom has a live call.
- GitHub Actions Android debug APK workflow.

## Not yet verified
The native interface must compile and be tested on the target phone and carrier. The user must approve Ghostline as the default phone app and grant permissions requested by Android. Incoming full-screen presentation depends on Android notification and full-screen-intent policy.

## Transfer
Transfer remains disabled until Android and the carrier expose a real supported transfer capability. Caller-ID behavior must be tested rather than assumed.

## Source reconstruction
Only three Emergent files were supplied in chat; the complete original project and assets were not available. This is a reconstruction, not a byte-for-byte import.

## Privacy
No signup, analytics, ads, backend account, or contacts permission. Destination numbers are stored locally using Expo SecureStore.
