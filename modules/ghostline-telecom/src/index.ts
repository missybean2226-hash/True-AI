import { Platform } from "react-native";
import { requireNativeModule } from "expo-modules-core";

type CallSnapshot = {
  serviceBound: boolean;
  callCount: number;
  hasLiveCall: boolean;
  muted: boolean;
};

type GhostlineTelecomNative = {
  isDefaultDialer(): boolean;
  setMuted(muted: boolean): boolean;
  getCallSnapshot(): CallSnapshot;
};

function nativeModule(): GhostlineTelecomNative | null {
  if (Platform.OS !== "android") return null;
  try {
    return requireNativeModule<GhostlineTelecomNative>("GhostlineTelecom");
  } catch {
    return null;
  }
}

/** Requests a real Telecom mute. False means Ghostline does not own a live call. */
export function setNativeMicrophoneMuted(muted: boolean): boolean {
  return nativeModule()?.setMuted(muted) ?? false;
}

export function isGhostlineDefaultDialer(): boolean {
  return nativeModule()?.isDefaultDialer() ?? false;
}

export function getGhostlineCallSnapshot(): CallSnapshot {
  return nativeModule()?.getCallSnapshot() ?? {
    serviceBound: false,
    callCount: 0,
    hasLiveCall: false,
    muted: false
  };
}
