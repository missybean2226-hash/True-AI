# Ghostline

A private, Android-first cellular dialer prototype with a restrained cyberpunk interface.

## Project status

**Planning / foundation stage.** This repository is being initialized for Ghostline. It is not yet an installable dialer and does not currently place or transfer real calls.

## Product goals

- Native Android cellular calling, not VoIP.
- Dial pad, incoming-call UI, active-call controls, recents, and settings.
- Four owner-configurable transfer destinations; no contact-book requirement for those slots.
- A hooded-figure transfer control in place of an Add Call button.
- Matte black and smoked-glass surfaces with burnt-orange and crimson neon accents.
- Accessible contrast, readable controls, reduced-motion support, and battery-conscious effects.
- Private test build; no public accounts, ads, or unnecessary analytics.

## Critical telephony constraint

An Android app cannot guarantee carrier-level call transfer or preservation of the original caller ID by itself. The intended transfer flow depends on Android Telecom capabilities, device/OEM behavior, and carrier/network support for a suitable transfer service (for example, Explicit Call Transfer where available). Conference calling is not equivalent to a true transfer. Ghostline must clearly distinguish a real network transfer from a simulated or unsupported action.

No transfer feature will be described as working until it has been tested on the target device and carrier with consent from all participants.

## Development approach

1. Verify Android version, device capabilities, default-dialer requirements, and carrier transfer support.
2. Build a native Kotlin Android shell and visual prototype.
3. Implement standard dialer flows using Android Telecom APIs and required permissions.
4. Investigate supported transfer mechanisms; expose the transfer control only when the network/device supports the operation.
5. Test incoming, outgoing, hold, mute, speaker, keypad, Bluetooth routing, and transfer behavior on-device.
6. Produce a signed test APK only after build and device tests pass.

## Design direction

- Background: matte black / charcoal.
- Accent: burnt orange `#FF5E00` and `#FF6B1A`.
- Secondary accent: deep crimson `#D90429`.
- Controls: circular smoked-glass surfaces with restrained neon rings.
- Transfer control: supplied hooded-figure artwork when available; do not substitute unrelated stock imagery.
- Slogan: “WE DO NOT FORGIVE. WE DO NOT FORGET. EXPECT US.”

## Repository structure

The Android application and technical notes will live here. Keep secrets, signing keys, credentials, and private phone numbers out of Git. Use placeholders in examples.

## License

No license has been selected yet. Do not assume this repository or its contents are open for reuse until a license is added.
