# Build and test checklist

This is a checklist, not evidence that a build or test has already succeeded.

## Repository foundation

- [x] Reconstruct an Expo / React Native project from the supplied Emergent excerpts.
- [x] Add Expo Router entry, TypeScript configuration, and app metadata.
- [x] Add Ghostline theme tokens and a dialer UI prototype.
- [x] Add four manually configured destination slots.
- [x] Store destination numbers using Expo SecureStore.
- [x] Label preview-only incoming and active-call screens as simulation.
- [x] Add Android debug-build GitHub Actions workflow.
- [ ] Run the workflow and confirm an APK artifact is produced.
- [ ] Install the APK on the target phone and inspect layout / runtime behavior.

## Native Android dialer

- [ ] Confirm target phone Android version / API level and OEM Telecom behavior.
- [ ] Implement and register Android InCallService.
- [ ] Implement ACTION_DIAL handling and default dialer role request.
- [ ] Wire live call state to the UI.
- [ ] Implement answer, reject, disconnect, mute, hold, DTMF, speaker and Bluetooth routing.
- [ ] Test permission denial and default-dialer role rejection.
- [ ] Test incoming and outgoing cellular calls on the actual phone.

## Transfer

- [ ] Confirm Android API level 37 or later for the documented Call.transfer API.
- [ ] Confirm the active call exposes CAPABILITY_TRANSFER.
- [ ] Confirm carrier / plan support for network transfer.
- [ ] Implement a native capability-gated transfer bridge.
- [ ] Test confirmed transfer with consenting test participants.
- [ ] Verify person A and destination remain connected after the owner exits.
- [ ] Verify caller-ID behavior with the carrier.
- [ ] Confirm failed transfer leaves the original call intact.

## Release checks

- [ ] Clean Android build succeeds.
- [ ] Install and launch on target Android phone.
- [ ] Accessibility and reduced-motion checks.
- [ ] No secrets or real phone numbers in repository history.
- [ ] Signed test APK produced and verified.
