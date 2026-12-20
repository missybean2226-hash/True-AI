# Ghostline technical plan

## Android application

Use native Kotlin and AndroidX. Evaluate the platform's default-dialer role and Telecom APIs before implementation. The app must request only permissions required for actual dialer functionality and must handle permission denial gracefully.

## Call handling

- Use Android Telecom / InCallService and the platform-supported outgoing-call flow.
- Keep call state sourced from the Telecom framework rather than inventing local call state.
- Standard controls (answer, reject, disconnect, mute, hold, DTMF, and audio route) must call the corresponding platform APIs where available.
- Do not attempt to bypass carrier restrictions or spoof caller identity.

## Transfer investigation

The requested transfer experience is: the owner is on a cellular call with person A, chooses one of four configured destinations, the network connects the destination, and the original owner can leave the call while A and the destination remain connected.

This requires a real supported network transfer operation. Investigate:
- Android Telecom APIs and device/OEM implementation.
- Carrier support for Explicit Call Transfer or equivalent supplementary services.
- Whether the device exposes the needed operation to third-party default dialers.
- Whether the original caller identity is preserved by the carrier.

A conference call, call waiting, or a second locally initiated call must not be presented as a completed transfer. If unsupported, show a clear unavailable state and retain the user's existing call safely.

## Privacy and security

- Store transfer slots locally using platform-protected storage where appropriate.
- Never commit real phone numbers, credentials, signing keys, or API tokens.
- No analytics or remote account requirement in the private prototype.
- Provide a clear way to edit and erase configured destination slots.

## Quality requirements

- Support small Android screens and one-handed use.
- Respect system font scaling and accessibility services.
- Provide reduced-motion behavior and avoid continuous GPU-heavy glow effects.
- Test on the actual target phone and carrier before claiming telephony support.
