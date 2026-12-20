# Android Telecom integration findings

## Default dialer requirements

Android's official InCallService reference states that a default phone app must:
- Handle Intent.ACTION_DIAL with a dial-pad UI.
- Implement InCallService.
- Provide both incoming-call and ongoing-call user interfaces.
- Request the RoleManager.ROLE_DIALER role.

The current Expo prototype only opens the system dialer with a tel: link. It does not register an InCallService, request the default-dialer role, or manage real calls.

## Transfer API finding

Android's current Call API reference documents:
- Call.transfer(Uri targetNumber, boolean isConfirmationRequired) — transfer a call to a number.
- Call.transfer(Call toCall) — consultative transfer to another ongoing call.

The associated Call.Details.CAPABILITY_TRANSFER and CAPABILITY_TRANSFER_CONSULTATIVE flags indicate whether the active call supports these operations. The documented methods and capabilities are added at API level 37.

Implementation rule:
1. Read the actual device API level.
2. Read the active call's capability flags.
3. Enable the hooded transfer action only when the relevant transfer capability is present.
4. Invoke the native Telecom transfer operation only after explicit user confirmation.
5. Wait for platform call-state confirmation before reporting success or ending the owner's participation.
6. On unsupported devices or calls, show unavailable and leave the call untouched.

A carrier's service configuration and the far-end network still matter. Caller-ID presentation after transfer is not guaranteed by the UI or by simply placing another call. It must be verified with the carrier.

## Current-device testing

Before native work is considered complete, record the target phone's Android version and API level, manufacturer / model and carrier build, carrier and plan, and whether the call's Telecom details expose transfer capability during a real cellular call.

Do not collect or commit private phone numbers in test logs.

## References

- https://developer.android.com/reference/android/telecom/InCallService
- https://developer.android.com/reference/android/telecom/Call
- https://developer.android.com/reference/android/telecom/Call.Details
