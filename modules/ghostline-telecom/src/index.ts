import { Platform } from "react-native";
import { requireNativeModule } from "expo-modules-core";
type CallSnapshot = { serviceBound:boolean; callCount:number; hasLiveCall:boolean; state:number; incoming:boolean; muted:boolean; speaker:boolean; bluetooth:boolean; caller:string; };
type GhostlineTelecomNative = { isDefaultDialer():boolean; requestDefaultDialer():boolean; placeCall(number:string):boolean; setMuted(muted:boolean):boolean; getCallSnapshot():CallSnapshot; };
function nativeModule():GhostlineTelecomNative|null {
  if (Platform.OS !== "android") return null;
  try { return requireNativeModule<GhostlineTelecomNative>("GhostlineTelecom"); } catch { return null; }
}
export function setNativeMicrophoneMuted(muted:boolean):boolean { return nativeModule()?.setMuted(muted) ?? false; }
export function isGhostlineDefaultDialer():boolean { return nativeModule()?.isDefaultDialer() ?? false; }
export function requestGhostlineDefaultDialer():boolean { return nativeModule()?.requestDefaultDialer() ?? false; }
export function placeNativeCall(number:string):boolean { return nativeModule()?.placeCall(number) ?? false; }
export function getGhostlineCallSnapshot():CallSnapshot {
  return nativeModule()?.getCallSnapshot() ?? {serviceBound:false,callCount:0,hasLiveCall:false,state:7,incoming:false,muted:false,speaker:false,bluetooth:false,caller:""};
}
