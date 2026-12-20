# Ghostline device compatibility and acceptance checklist

## What can be built independently of carrier transfer

The native default-dialer integration can provide the Android-owned call UI and supported call controls through `InCallService`. The app must handle `ACTION_DIAL`, provide complete incoming and ongoing call screens, and request `RoleManager.ROLE_DIALER`. The user must explicitly approve the system role prompt.

Controls must be driven by the active Android `Call` object and its current capabilities. Do not use the prototype's local preview state for a live call. If Telecom reports a control is unavailable, disable it and explain why.

## Number transfer is a separate capability

The Android `Call.transfer(Uri, boolean)` and consultative transfer capability are documented in the current API reference as a newer platform capability (API 37 / version 37.1 documentation). A device running Android 16 / API 36 cannot be assumed to expose it. Even on a newer OS, the active call must advertise transfer capability and the carrier/network must support the feature.

Never emulate transfer by placing a second call and disconnecting the original. That is not a network transfer and does not guarantee original caller-ID presentation. Do not disconnect the original call until Android Telecom confirms an assured transfer completed.

## Acceptance tests

- [ ] Debug APK installs on the target Motorola device.
- [ ] App opens and all screens remain legible at the device's display size.
- [ ] Four manually entered destinations persist after app restart and are stored using Android secure storage.
- [ ] App can request the default dialer role; declining leaves the existing phone app unchanged.
- [ ] If approved, Android binds the registered InCallService for incoming and outgoing cellular calls.
- [ ] Incoming calls show the real caller identity and answer / decline actions.
- [ ] Active calls show live call state and timer.
- [ ] Mute, hold, speaker, keypad / DTMF, Bluetooth route, and hang-up invoke native Telecom operations only when supported.
- [ ] Transfer button remains disabled unless the device API and active call explicitly advertise transfer support.
- [ ] If transfer is advertised, test a confirmed transfer with carrier support and verify the remote party remains connected after the app user leaves.
- [ ] Caller-ID presentation is verified with a controlled test call; never inferred from UI behavior.
- [ ] Emergency calls continue to use the preloaded system dialer.

## Test record (fill only after a real device test)

- Device model:
- Android version / API level:
- Carrier and plan:
- Default dialer role approved: yes / no
- Active-call transfer capability reported: yes / no / not available
- Confirmed transfer test result:
- Caller-ID result:
