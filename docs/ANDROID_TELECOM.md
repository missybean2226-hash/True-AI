# Android Telecom integration

## Native call interface
- `GhostlineInCallService` is registered with Android Telecom and advertises that Ghostline supplies its own in-call UI.
- `GhostlineCallActivity` supplies native incoming and ongoing call screens, launched from a high-priority call notification/full-screen intent where Android permits it.
- Incoming calls expose Answer and Decline.
- Active calls expose Mute, Hold/Resume, Speaker, Bluetooth only when the route is advertised, DTMF keypad, and End Call.
- Caller identity and call state come from Android's live `Call` object.
- The native module can request Android's `ROLE_DIALER`; the user must approve it in Android's system UI.
- The app manifest includes the `ACTION_DIAL` tel intent filter and native call activity.
- The React Native dialer uses `TelecomManager.placeCall` only after Ghostline is default and phone-call permission is granted.

## Device verification still required
The native call interface must pass an Android build and be tested on the target phone and carrier. Verify default-dialer role acceptance, incoming presentation, answer/decline, outgoing calls, hold/resume, mute audibility, speaker, Bluetooth route availability, DTMF, and hang-up. Android notification permission and full-screen-intent policy may affect lock-screen presentation.

## Transfer
Number transfer remains disabled. Device OS, live call capabilities and carrier/network support must be confirmed before enabling it. Never emulate transfer by starting a second call or disconnect the original on an unconfirmed operation.

## References
- https://developer.android.com/reference/android/telecom/InCallService
- https://developer.android.com/reference/android/telecom/Call
- https://developer.android.com/reference/android/app/role/RoleManager
- https://developer.android.com/develop/ui/views/notifications/call-style
- https://docs.expo.dev/modules/get-started/
