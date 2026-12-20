# Android Telecom integration

## Implemented native foundation

- A local Expo Android module named `GhostlineTelecom` is registered through Expo autolinking.
- The generated Android manifest registers `GhostlineInCallService` with the protected `BIND_INCALL_SERVICE` permission.
- The service tracks Telecom call objects only while Android has actually bound it.
- The native mute bridge calls `InCallService.setMuted(boolean)` only when a live Telecom call exists. It returns `false` when Ghostline does not own a live call; it never reports preview state as a successful mute.
- The JS bridge exposes the default-dialer status and a privacy-minimal call snapshot (no caller phone number).

## Deliberate safety gate — default dialer role is not requested yet

The service is registered with `IN_CALL_SERVICE_UI=false`. Ghostline does **not** request `RoleManager.ROLE_DIALER` yet, and the app must not be selected as the default phone app until complete incoming and ongoing call screens, answer/decline/hang-up controls, and lifecycle handling are implemented and tested. The existing React Native active/incoming screens remain previews.

This gate prevents the app from claiming to be a complete phone app while it cannot yet reliably present or control every live call.

## Next native work

1. Implement the native call UI/activity and reliable foreground presentation for incoming and ongoing calls.
2. Add the Android `ACTION_DIAL` intent filter and user-approved default-dialer role request only after those UI paths are complete.
3. Connect answer, reject, disconnect, hold, DTMF, speaker/Bluetooth endpoints, and call-state events to the same active-call model.
4. Keep the mute control visually ordinary; do not display a host label or a persistent mute-status banner.
5. Verify all call actions on the actual device and carrier before treating them as complete.

## Transfer

Android documents `Call.transfer(Uri, boolean)` and the corresponding transfer capabilities beginning at API level 37. The current build targets API 36, so the transfer feature remains disabled. Even on a newer OS, Ghostline must check the live call capability and wait for Telecom confirmation. It must never emulate transfer by placing a second call or disconnect the original call on an unconfirmed operation.

## Device test still required

Remote CI cannot make cellular calls. The owner must verify on the target phone: Android version/API level, carrier build and plan, incoming/outgoing call presentation, mute/unmute audibility from a second phone, audio routing, and carrier conference/transfer behavior. Do not store phone numbers or call audio in logs.

## References

- https://developer.android.com/reference/android/telecom/InCallService
- https://developer.android.com/reference/android/telecom/Call
- https://developer.android.com/reference/android/telecom/Call.Details
- https://docs.expo.dev/modules/get-started/
- https://docs.expo.dev/modules/module-config/
