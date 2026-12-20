# Ghostline screen specification

## Dialer

- Large readable number display.
- Standard 3-by-4 numeric keypad.
- Call action and access to recents / settings.
- Dark matte background, restrained orange highlights.

## Active call

- Contact or number and call duration.
- Mute, hold/resume, speaker, keypad, Bluetooth audio route, hang up.
- The owner may mute the microphone while remaining connected and able to hear. Keep this state visually discreet: do not display HOST, LISTEN MODE, or a persistent muted-status banner/indicator in Ghostline UI. The mute control should retain an ordinary, neutral label. Muting is not a transfer and must not disconnect or place the owner on hold.
- If the owner invites another participant, the ability for the other participants to continue talking depends on carrier/network conference-call support. Ghostline must not promise independent continuation after the owner leaves unless a supported transfer/conference handoff is confirmed.
- No Add Call control.
- Hooded-figure transfer control opens the four configured destination slots.

## Transfer destination panel

- Four editable destination slots, manually entered; contact-book access is not required.
- Confirm the selected destination before any network action.
- Show clear states: unavailable, preparing, connecting, transferred, or failed.
- Never claim transfer success until Android Telecom / carrier confirms it.
- If transfer is unsupported, explain that the carrier/device does not expose a real transfer operation.

## Incoming call

- Caller identity supplied by Android Telecom.
- Answer and decline actions.
- High contrast and large touch targets.

## Visual language

- Matte black / charcoal surfaces.
- Burnt-orange neon (#FF5E00, #FF6B1A), deep crimson (#D90429).
- Circular smoked-glass controls and subtle underglow.
- Use the user's supplied hooded-figure artwork when available; do not replace it with generic stock imagery.
- Slogan typography is decorative only; functional labels remain highly legible.
- Reduced-motion mode and static-glow fallback.
