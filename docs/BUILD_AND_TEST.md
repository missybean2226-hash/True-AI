# Build and test checklist

This is a checklist, not evidence that a build or test has already succeeded.

## Before implementation

- [ ] Confirm Android SDK / Gradle versions and target SDK.
- [ ] Confirm device Android version and OEM Telecom behavior.
- [ ] Confirm whether the app can become the default phone app on the target device.
- [ ] Ask the carrier whether the line and network support Explicit Call Transfer or an equivalent service.

## Functional tests

- [ ] Outgoing cellular call.
- [ ] Incoming cellular call: answer and decline.
- [ ] Disconnect.
- [ ] Mute and unmute.
- [ ] Hold and resume.
- [ ] Speaker and Bluetooth audio routing.
- [ ] DTMF keypad during a call.
- [ ] Four destination slots: save, edit, clear, and validate.
- [ ] Real network transfer with test participants' consent, only if supported.
- [ ] Verify whether the original caller ID is preserved after transfer.

## Release checks

- [ ] Build succeeds from a clean checkout.
- [ ] Install and launch on the target Android phone.
- [ ] Permission denial and revoked-permission behavior.
- [ ] Accessibility and reduced-motion checks.
- [ ] No secrets or real phone numbers in repository history.
- [ ] Signed test APK produced and verified.
