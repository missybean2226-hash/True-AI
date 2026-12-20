# Ghostline technical plan

## Application architecture

The supplied Emergent excerpts identify the existing project as Expo / React Native. The repository now uses Expo SDK 58, Expo Router, TypeScript, and Expo SecureStore. Continue with this architecture for the interface. Native Android telephony work belongs in a custom Expo native module or a carefully maintained Android project generated through Expo prebuild.

## Implemented foundation

- Dialer keypad and editable number field.
- Hand-off to Android's system dialer using a tel: URL.
- Four owner-managed transfer destinations, stored locally through Expo SecureStore.
- Active-call and incoming-call preview screens, visibly marked as simulation.
- Transfer selection UI that never claims success or changes a real call.
- Android debug-build workflow.

## Native default dialer work still required

Android's official InCallService reference says a default phone app must handle ACTION_DIAL and fully implement InCallService, including incoming-call and ongoing-call UI. The app must request the default dialer role through RoleManager. The current Expo UI does not yet meet those requirements.

Implement and test:
- Default dialer role request and graceful fallback if declined.
- InCallService registration and lifecycle.
- Call state from Android Telecom, not local simulated state.
- Answer, reject, disconnect, mute, hold, DTMF, speaker and Bluetooth route through supported platform APIs.
- Native bridge events to keep the React Native interface synchronized with real call state.
- Permission, background execution, audio focus, and OEM behavior.

## Transfer investigation

The requested flow is a real network transfer: the owner is on a cellular call with person A, chooses one of four destinations, the network connects the destination, and the owner can leave while A and the destination remain connected.

Android's current Call API documents:
- transfer(Uri targetNumber, boolean isConfirmationRequired) for transfer to a number.
- transfer(Call toCall) for consultative transfer to another ongoing call.
- Call.Details.CAPABILITY_TRANSFER and CAPABILITY_TRANSFER_CONSULTATIVE to indicate support.

These transfer APIs are documented as added in API level 37. The application must check both runtime API level and the active call's advertised capability before showing an enabled transfer action. If the device is below API 37, or the call does not advertise transfer support, the operation must remain unavailable. A carrier may also impose service or plan requirements. Caller-ID preservation must be tested with the carrier and destination; it must never be promised in advance.

A conference call, call waiting, or a locally initiated second call is not equivalent to a completed transfer. Never disconnect the original call unless the platform confirms the transfer has succeeded.

## Privacy and security

- Store destination numbers locally using platform-protected storage.
- Never commit real phone numbers, credentials, signing keys, or API tokens.
- No analytics, public accounts, or remote backend in the private prototype.
- Provide edit and clear actions for every destination.
- Request no contacts permission; destination numbers are entered manually.

## Accessibility and performance

- Support small Android screens and one-handed use.
- Keep functional labels legible; decorative graffiti typography must not replace control labels.
- Respect system font scaling and accessibility services.
- Keep glows static or subtle; avoid continuous GPU-heavy effects.
- Honor reduced-motion settings when animation is added.

## Official references

- Android InCallService: https://developer.android.com/reference/android/telecom/InCallService
- Android Call: https://developer.android.com/reference/android/telecom/Call
- Android Call.Details: https://developer.android.com/reference/android/telecom/Call.Details
- Expo SDK reference: https://docs.expo.dev/versions/v58.0.0/
