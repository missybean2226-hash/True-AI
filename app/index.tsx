import React, { useEffect, useMemo, useState } from "react";
import {
  Alert,
  PermissionsAndroid,
  KeyboardAvoidingView,
  Linking,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View
} from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { EMPTY_SLOTS, loadTransferSlots, saveTransferSlots, TransferSlot } from "../src/storage/transferSlots";
import { theme } from "../src/theme";
import { isGhostlineDefaultDialer, placeNativeCall, requestGhostlineDefaultDialer, setNativeMicrophoneMuted } from "../modules/ghostline-telecom/src";

type Tab = "dialer" | "recents" | "settings";
type Screen = Tab | "active" | "incoming";

const KEYS = [
  ["1", ""], ["2", "ABC"], ["3", "DEF"],
  ["4", "GHI"], ["5", "JKL"], ["6", "MNO"],
  ["7", "PQRS"], ["8", "TUV"], ["9", "WXYZ"],
  ["*", ""], ["0", "+"], ["#", ""]
];

function NeonButton({ label, onPress, danger = false, compact = false, accessibilityLabel }: {
  label: string;
  onPress: () => void;
  danger?: boolean;
  compact?: boolean;
  accessibilityLabel?: string;
}) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel || label}
      onPress={onPress}
      style={({ pressed }) => [
        styles.neonButton,
        compact && styles.neonButtonCompact,
        danger && styles.neonButtonDanger,
        pressed && styles.pressed
      ]}
    >
      <Text style={[styles.neonButtonText, danger && { color: theme.text }]}>{label}</Text>
    </Pressable>
  );
}

function Header({ subtitle }: { subtitle: string }) {
  return (
    <View style={styles.header}>
      <View>
        <Text style={styles.brand}>GHOSTLINE</Text>
        <Text style={styles.subtitle}>{subtitle}</Text>
      </View>
      <View style={styles.statusDot} />
    </View>
  );
}

function SimulationBanner() {
  return (
    <View style={styles.simulationBanner} accessibilityRole="alert">
      <Text style={styles.simulationText}>/// SIMULATION MODE — NO LIVE CALL CONTROL ///</Text>
    </View>
  );
}

function GhostTransferButton({ onPress }: { onPress: () => void }) {
  return (
    <Pressable
      onPress={onPress}
      accessibilityRole="button"
      accessibilityLabel="Open transfer destinations"
      style={({ pressed }) => [styles.ghostButton, pressed && styles.pressed]}
    >
      <View style={styles.hoodShape}>
        <View style={styles.faceShape}>
          <View style={styles.eyeRow}>
            <View style={styles.eye} />
            <View style={styles.eye} />
          </View>
        </View>
      </View>
      <Text style={styles.ghostButtonLabel}>TRANSFER</Text>
    </Pressable>
  );
}

export default function GhostlineHome() {
  const [screen, setScreen] = useState<Screen>("dialer");
  const [number, setNumber] = useState("");
  const [slots, setSlots] = useState<TransferSlot[]>(EMPTY_SLOTS);
  const [slotModal, setSlotModal] = useState<number | null>(null);
  const [slotDraft, setSlotDraft] = useState("");
  const [transferOpen, setTransferOpen] = useState(false);
  const [selectedSlot, setSelectedSlot] = useState<number | null>(null);
  const [muted, setMuted] = useState(false);
  const [held, setHeld] = useState(false);
  const [speaker, setSpeaker] = useState(false);
  const [keypadOpen, setKeypadOpen] = useState(false);
  const [isDefaultDialer, setIsDefaultDialer] = useState(isGhostlineDefaultDialer());

  useEffect(() => {
    loadTransferSlots().then(setSlots);
    const refreshRole = () => setIsDefaultDialer(isGhostlineDefaultDialer());
    const subscription = Linking.addEventListener("url", event => {
      const incoming = event.url.startsWith("tel:") ? decodeURIComponent(event.url.slice(4)) : "";
      if (incoming) { setNumber(incoming); setScreen("dialer"); }
    });
    Linking.getInitialURL().then(url => {
      const incoming = url?.startsWith("tel:") ? decodeURIComponent(url.slice(4)) : "";
      if (incoming) setNumber(incoming);
    });
    const appState = require("react-native").AppState.addEventListener("change", (state: import("react-native").AppStateStatus) => {
      if (state === "active") refreshRole();
    });
    return () => { subscription.remove(); appState.remove(); };
  }, []);

  const activeTab: Tab = screen === "active" || screen === "incoming" ? "dialer" : screen;
  const digits = useMemo(() => number.replace(/[^0-9+*#]/g, ""), [number]);

  const updateSlots = async (next: TransferSlot[]) => {
    setSlots(next);
    const saved = await saveTransferSlots(next);
    if (!saved) Alert.alert("Storage unavailable", "Ghostline could not save these destination numbers securely on this device.");
  };

  const openSlotEditor = (index: number) => {
    setSlotDraft(slots[index]?.number || "");
    setSlotModal(index);
  };

  const commitSlot = async () => {
    if (slotModal === null) return;
    const next = slots.map((slot, index) => index === slotModal ? { ...slot, number: slotDraft.trim() } : slot);
    await updateSlots(next);
    setSlotModal(null);
  };

  const startSystemDial = async () => {
    if (!digits) {
      Alert.alert("Enter a number", "Type a phone number first.");
      return;
    }
    try {
      if (isGhostlineDefaultDialer()) {
        const permission = await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.CALL_PHONE);
        if (permission !== PermissionsAndroid.RESULTS.GRANTED) {
          Alert.alert("Permission needed", "Allow phone-call permission to place a cellular call from Ghostline.");
          return;
        }
        if (!placeNativeCall(digits)) Alert.alert("Call not placed", "Android Telecom could not start this call. Your number was not dialed.");
        return;
      }
      await Linking.openURL("tel:" + digits);
    } catch {
      Alert.alert("Phone app unavailable", "This device did not open the phone dialer.");
    }
  };

  const confirmTransfer = () => {
    if (selectedSlot === null || !slots[selectedSlot]?.number) {
      Alert.alert("Choose a destination", "Select one of the configured phone-number slots first.");
      return;
    }
    setTransferOpen(false);
    setSelectedSlot(null);
    Alert.alert(
      "Transfer not connected",
      "This build is a visual prototype. It has not connected to Android Telecom or your carrier, so no transfer was attempted and your call was not changed."
    );
  };

  const renderDialer = () => (
    <ScrollView contentContainerStyle={styles.scrollContent} keyboardShouldPersistTaps="handled">
      <Header subtitle="PRIVATE CELLULAR INTERFACE" />
      <SimulationBanner />
      <View style={styles.sloganWrap}>
        <Text style={styles.slogan}>WE DO NOT FORGIVE.</Text>
        <Text style={styles.slogan}>WE DO NOT FORGET.</Text>
        <Text style={styles.sloganAccent}>EXPECT US.</Text>
      </View>
      <View style={styles.numberPanel}>
        <TextInput
          accessibilityLabel="Phone number"
          value={number}
          onChangeText={setNumber}
          placeholder="ENTER NUMBER"
          placeholderTextColor={theme.muted}
          keyboardType="phone-pad"
          style={styles.numberInput}
          selectionColor={theme.orange}
          returnKeyType="done"
        />
        <Pressable accessibilityRole="button" accessibilityLabel="Delete last digit" onPress={() => setNumber(value => value.slice(0, -1))} style={styles.deleteButton}>
          <Text style={styles.deleteText}>⌫</Text>
        </Pressable>
      </View>
      <View style={styles.keypad}>
        {KEYS.map(([key, letters]) => (
          <Pressable
            key={key}
            accessibilityRole="button"
            accessibilityLabel={"Dial " + key}
            onPress={() => setNumber(value => value + key)}
            style={({ pressed }) => [styles.key, pressed && styles.keyPressed]}
          >
            <Text style={styles.keyText}>{key}</Text>
            <Text style={styles.keyLetters}>{letters}</Text>
          </Pressable>
        ))}
      </View>
      <View style={styles.callActions}>
        <NeonButton label="OPEN PHONE DIALER" onPress={startSystemDial} />
        <Text style={styles.helperText}>{isDefaultDialer ? "Calls are placed through Android Telecom." : "Opens the current Android phone app. Set Ghostline as default to use its native call screen."}</Text>
      </View>
      <View style={styles.previewRow}>
        <NeonButton label="PREVIEW ACTIVE CALL" compact onPress={() => setScreen("active")} />
        <NeonButton label="PREVIEW INCOMING" compact onPress={() => setScreen("incoming")} />
      </View>
    </ScrollView>
  );

  const renderActive = () => (
    <ScrollView contentContainerStyle={styles.scrollContent}>
      <Header subtitle="ACTIVE CALL INTERFACE PREVIEW" />
      <SimulationBanner />
      <View style={styles.callIdentity}>
        <View style={styles.avatar}><Text style={styles.avatarGlyph}>G</Text></View>
        <Text style={styles.callName}>DEMO CALL</Text>
        <Text style={styles.callNumber}>+1 (555) 010-0000</Text>
        <Text style={styles.callTimer}>00:42</Text>
      </View>
      <View style={styles.callControls}>
        <NeonButton compact label="MUTE" accessibilityLabel="Toggle microphone mute" onPress={() => {
          const next = !muted;
          const applied = setNativeMicrophoneMuted(next);
          if (!applied) {
            Alert.alert("No managed live call", "Ghostline is still in preview mode and does not own a live cellular call. No microphone setting was changed.");
            return;
          }
          setMuted(next);
        }} />
        <NeonButton compact label={held ? "RESUME" : "HOLD"} onPress={() => setHeld(value => !value)} />
        <NeonButton compact label={speaker ? "EARPIECE" : "SPEAKER"} onPress={() => setSpeaker(value => !value)} />
        <NeonButton compact label="KEYPAD" onPress={() => setKeypadOpen(value => !value)} />
        <NeonButton compact label="BLUETOOTH" onPress={() => Alert.alert("Not connected", "Bluetooth call routing will be wired to Android Telecom in the native dialer phase.")} />
      </View>
      {keypadOpen && (
        <View style={styles.inlineKeypad}>
          {["1","2","3","4","5","6","7","8","9","*","0","#"].map(key => (
            <Pressable key={key} onPress={() => Alert.alert("DTMF preview", "DTMF tones are not connected in simulation mode.")} style={styles.inlineKey}>
              <Text style={styles.inlineKeyText}>{key}</Text>
            </Pressable>
          ))}
        </View>
      )}
      <View style={styles.transferArea}>
        <GhostTransferButton onPress={() => setTransferOpen(true)} />
        <Text style={styles.helperText}>Choose one of your four saved destinations.</Text>
      </View>
      <NeonButton label="END PREVIEW" danger onPress={() => { setScreen("dialer"); setKeypadOpen(false); }} />
    </ScrollView>
  );

  const renderIncoming = () => (
    <View style={styles.screenPad}>
      <Header subtitle="INCOMING CALL PREVIEW" />
      <SimulationBanner />
      <View style={styles.incomingCenter}>
        <View style={styles.avatarLarge}><Text style={styles.avatarGlyph}>G</Text></View>
        <Text style={styles.incomingTitle}>INCOMING DEMO</Text>
        <Text style={styles.callNumber}>+1 (555) 010-0000</Text>
        <Text style={styles.helperText}>Preview only. No real call is ringing.</Text>
      </View>
      <View style={styles.previewRow}>
        <NeonButton label="DECLINE" danger onPress={() => setScreen("dialer")} />
        <NeonButton label="ANSWER PREVIEW" onPress={() => setScreen("active")} />
      </View>
    </View>
  );

  const renderRecents = () => (
    <View style={styles.screenPad}>
      <Header subtitle="RECENT ACTIVITY" />
      <SimulationBanner />
      <View style={styles.emptyState}>
        <Text style={styles.emptyMark}>◌</Text>
        <Text style={styles.emptyTitle}>NO CALL HISTORY</Text>
        <Text style={styles.helperText}>Real call history will appear here after native Android Telecom integration.</Text>
      </View>
    </View>
  );

  const renderSettings = () => (
    <ScrollView contentContainerStyle={styles.scrollContent}>
      <Header subtitle="PRIVATE CONFIGURATION" />
      <SimulationBanner />
      <Text style={styles.sectionTitle}>TRANSFER DESTINATIONS</Text>
      <Text style={styles.helperText}>Four private slots. Numbers are stored in Android Keystore-backed secure storage. No contacts permission is requested.</Text>
      {slots.map((slot, index) => (
        <Pressable key={index} onPress={() => openSlotEditor(index)} style={styles.slotCard}>
          <View style={styles.slotIndex}><Text style={styles.slotIndexText}>0{index + 1}</Text></View>
          <View style={styles.slotInfo}>
            <Text style={styles.slotLabel}>{slot.label}</Text>
            <Text style={styles.slotNumber}>{slot.number || "TAP TO ADD NUMBER"}</Text>
          </View>
          <Text style={styles.editMark}>EDIT</Text>
        </Pressable>
      ))}
      <Text style={styles.sectionTitle}>PHONE APP</Text>
      <View style={styles.aboutCard}>
        <Text style={styles.aboutTitle}>{isDefaultDialer ? "GHOSTLINE IS DEFAULT" : "DEFAULT PHONE APP NOT SET"}</Text>
        <Text style={styles.aboutText}>Android must approve Ghostline as the default phone app before it can receive and present real cellular calls. Incoming and ongoing call screens are provided by the native Android Telecom interface.</Text>
        {!isDefaultDialer && <View style={{ marginTop: 12 }}><NeonButton label="SET AS DEFAULT PHONE APP" onPress={() => {
          const launched = requestGhostlineDefaultDialer();
          if (!launched) Alert.alert("Unavailable", "Android could not open the default phone app request on this device.");
          else Alert.alert("Confirm in Android", "Choose Ghostline in the Android system prompt. You can change the default phone app in Android Settings at any time.");
        }} /></View>}
      </View>
      <Text style={styles.sectionTitle}>PREVIEW TOOLS</Text>
      <NeonButton label="PREVIEW INCOMING CALL" onPress={() => setScreen("incoming")} />
      <View style={styles.aboutCard}>
        <Text style={styles.aboutTitle}>TELECOM STATUS</Text>
        <Text style={styles.aboutText}>Native incoming and ongoing call screens are handled by Android Telecom after Ghostline is approved as the default phone app. Carrier transfer remains separately capability-gated and is not enabled in this build.</Text>
      </View>
      <Text style={styles.versionText}>GHOSTLINE • PRIVATE BUILD 0.1.0</Text>
    </ScrollView>
  );

  return (
    <SafeAreaView style={styles.safeArea}>
      <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === "ios" ? "padding" : undefined}>
        <View style={styles.flex}>
          {screen === "dialer" && renderDialer()}
          {screen === "active" && renderActive()}
          {screen === "incoming" && renderIncoming()}
          {screen === "recents" && renderRecents()}
          {screen === "settings" && renderSettings()}
          {(screen === "dialer" || screen === "recents" || screen === "settings") && (
            <View style={styles.tabBar}>
              {(["dialer", "recents", "settings"] as Tab[]).map(tab => (
                <Pressable key={tab} onPress={() => setScreen(tab)} style={styles.tabItem} accessibilityRole="button" accessibilityState={{ selected: activeTab === tab }}>
                  <Text style={[styles.tabIcon, activeTab === tab && styles.tabActive]}>{tab === "dialer" ? "⌗" : tab === "recents" ? "◷" : "⚙"}</Text>
                  <Text style={[styles.tabText, activeTab === tab && styles.tabActive]}>{tab.toUpperCase()}</Text>
                </Pressable>
              ))}
            </View>
          )}
        </View>
      </KeyboardAvoidingView>

      <Modal visible={slotModal !== null} transparent animationType="fade" onRequestClose={() => setSlotModal(null)}>
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>EDIT DESTINATION {slotModal === null ? "" : "0" + (slotModal + 1)}</Text>
            <Text style={styles.helperText}>Enter a phone number. It stays on this device.</Text>
            <TextInput
              value={slotDraft}
              onChangeText={setSlotDraft}
              placeholder="+1 555 010 0000"
              placeholderTextColor={theme.muted}
              keyboardType="phone-pad"
              style={styles.modalInput}
              selectionColor={theme.orange}
              autoFocus
            />
            <View style={styles.modalActions}>
              <NeonButton compact label="CANCEL" onPress={() => setSlotModal(null)} />
              <NeonButton compact label="SAVE" onPress={commitSlot} />
            </View>
            {slotDraft.length > 0 && <NeonButton compact danger label="CLEAR SLOT" onPress={() => setSlotDraft("")} />}
          </View>
        </View>
      </Modal>

      <Modal visible={transferOpen} transparent animationType="slide" onRequestClose={() => setTransferOpen(false)}>
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>SELECT DESTINATION</Text>
            <Text style={styles.helperText}>Transfer is disabled until native Telecom reports support for this call.</Text>
            {slots.map((slot, index) => (
              <Pressable key={index} onPress={() => slot.number && setSelectedSlot(index)} style={[styles.slotCard, selectedSlot === index && styles.slotSelected, !slot.number && styles.slotDisabled]}>
                <View style={styles.slotIndex}><Text style={styles.slotIndexText}>0{index + 1}</Text></View>
                <View style={styles.slotInfo}>
                  <Text style={styles.slotLabel}>{slot.label}</Text>
                  <Text style={styles.slotNumber}>{slot.number || "NOT CONFIGURED"}</Text>
                </View>
                <Text style={styles.editMark}>{selectedSlot === index ? "✓" : "○"}</Text>
              </Pressable>
            ))}
            <View style={styles.modalActions}>
              <NeonButton compact label="CLOSE" onPress={() => setTransferOpen(false)} />
              <NeonButton compact label="CONTINUE" onPress={confirmTransfer} />
            </View>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  safeArea: { flex: 1, backgroundColor: theme.background },
  scrollContent: { paddingHorizontal: 20, paddingTop: 10, paddingBottom: 28 },
  screenPad: { flex: 1, paddingHorizontal: 20, paddingTop: 10 },
  header: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", marginBottom: 18 },
  brand: { color: theme.orangeBright, fontSize: 28, fontWeight: "900", letterSpacing: 5 },
  subtitle: { color: theme.textSecondary, fontSize: 10, letterSpacing: 2, marginTop: 2 },
  statusDot: { width: 9, height: 9, borderRadius: 5, backgroundColor: theme.orange, shadowColor: theme.orange, shadowOpacity: 0.9, shadowRadius: 8 },
  simulationBanner: { borderWidth: 1, borderColor: theme.crimson, backgroundColor: "#210A10", paddingVertical: 8, paddingHorizontal: 10, marginBottom: 18, alignItems: "center" },
  simulationText: { color: "#FF7A8E", fontSize: 9, fontWeight: "800", letterSpacing: 1.1, textAlign: "center" },
  sloganWrap: { alignItems: "center", marginVertical: 12 },
  slogan: { color: "#77717A", fontSize: 15, fontWeight: "900", letterSpacing: 2.2 },
  sloganAccent: { color: theme.orange, fontSize: 17, fontWeight: "900", letterSpacing: 4, marginTop: 2 },
  numberPanel: { flexDirection: "row", alignItems: "center", borderBottomWidth: 1, borderColor: theme.orange, marginTop: 14, marginBottom: 18, paddingBottom: 7 },
  numberInput: { flex: 1, color: theme.text, fontSize: 27, letterSpacing: 2, textAlign: "center", paddingVertical: 8 },
  deleteButton: { padding: 8 },
  deleteText: { color: theme.orange, fontSize: 24 },
  keypad: { flexDirection: "row", flexWrap: "wrap", justifyContent: "center", gap: 12, maxWidth: 330, alignSelf: "center" },
  key: { width: "29%", aspectRatio: 1, maxWidth: 92, borderRadius: 60, borderWidth: 1, borderColor: theme.orange, backgroundColor: theme.surface, justifyContent: "center", alignItems: "center", shadowColor: theme.crimson, shadowOpacity: 0.18, shadowRadius: 8, elevation: 2 },
  keyPressed: { backgroundColor: theme.orangeDim, borderColor: theme.orangeBright },
  keyText: { color: theme.text, fontSize: 28, fontWeight: "600" },
  keyLetters: { color: theme.muted, fontSize: 9, letterSpacing: 2, marginTop: 1 },
  callActions: { alignItems: "center", marginTop: 22 },
  neonButton: { borderWidth: 1, borderColor: theme.orange, backgroundColor: theme.orangeDim, paddingVertical: 13, paddingHorizontal: 18, borderRadius: 24, alignItems: "center", justifyContent: "center", minHeight: 46 },
  neonButtonCompact: { paddingVertical: 10, paddingHorizontal: 13, minHeight: 40, flex: 1 },
  neonButtonDanger: { borderColor: theme.crimson, backgroundColor: "#260A11" },
  neonButtonText: { color: theme.orangeBright, fontSize: 11, fontWeight: "900", letterSpacing: 1.2 },
  pressed: { opacity: 0.72, transform: [{ scale: 0.98 }] },
  helperText: { color: theme.muted, fontSize: 11, lineHeight: 17, textAlign: "center", marginTop: 9 },
  previewRow: { flexDirection: "row", gap: 10, marginTop: 16 },
  tabBar: { flexDirection: "row", borderTopWidth: 1, borderColor: theme.border, backgroundColor: theme.surface, paddingTop: 10, paddingBottom: 7 },
  tabItem: { flex: 1, alignItems: "center", gap: 3 },
  tabIcon: { color: theme.muted, fontSize: 20 },
  tabText: { color: theme.muted, fontSize: 9, fontWeight: "800", letterSpacing: 1.4 },
  tabActive: { color: theme.orangeBright },
  callIdentity: { alignItems: "center", paddingVertical: 18 },
  avatar: { width: 92, height: 92, borderRadius: 46, borderWidth: 2, borderColor: theme.orange, backgroundColor: theme.surfaceRaised, alignItems: "center", justifyContent: "center", marginBottom: 16 },
  avatarLarge: { width: 124, height: 124, borderRadius: 62, borderWidth: 2, borderColor: theme.orange, backgroundColor: theme.surfaceRaised, alignItems: "center", justifyContent: "center", marginBottom: 22 },
  avatarGlyph: { color: theme.orangeBright, fontSize: 48, fontWeight: "900" },
  callName: { color: theme.text, fontSize: 20, fontWeight: "900", letterSpacing: 3 },
  callNumber: { color: theme.textSecondary, fontSize: 14, marginTop: 7, letterSpacing: 1 },
  callTimer: { color: theme.orange, fontSize: 16, marginTop: 12, letterSpacing: 3 },
  callControls: { flexDirection: "row", flexWrap: "wrap", gap: 9, marginTop: 12 },
  inlineKeypad: { flexDirection: "row", flexWrap: "wrap", justifyContent: "center", gap: 8, marginVertical: 12 },
  inlineKey: { width: "28%", padding: 10, borderWidth: 1, borderColor: theme.border, borderRadius: 14, alignItems: "center", backgroundColor: theme.surface },
  inlineKeyText: { color: theme.text, fontSize: 19 },
  transferArea: { alignItems: "center", marginVertical: 18 },
  ghostButton: { alignItems: "center", padding: 8 },
  hoodShape: { width: 94, height: 94, borderRadius: 47, backgroundColor: "#171317", borderWidth: 2, borderColor: theme.orange, alignItems: "center", justifyContent: "center", shadowColor: theme.crimson, shadowOpacity: 0.75, shadowRadius: 15, elevation: 7 },
  faceShape: { width: 48, height: 58, borderTopLeftRadius: 25, borderTopRightRadius: 25, borderBottomLeftRadius: 18, borderBottomRightRadius: 18, backgroundColor: "#050506", borderWidth: 1, borderColor: "#4B251A", justifyContent: "center", alignItems: "center" },
  eyeRow: { flexDirection: "row", gap: 13 },
  eye: { width: 7, height: 4, borderRadius: 5, backgroundColor: theme.crimson, shadowColor: theme.crimson, shadowOpacity: 1, shadowRadius: 6 },
  ghostButtonLabel: { color: theme.orangeBright, fontSize: 10, fontWeight: "900", letterSpacing: 3, marginTop: 9 },
  incomingCenter: { flex: 1, alignItems: "center", justifyContent: "center" },
  incomingTitle: { color: theme.text, fontSize: 23, fontWeight: "900", letterSpacing: 3 },
  emptyState: { flex: 1, alignItems: "center", justifyContent: "center", paddingHorizontal: 25 },
  emptyMark: { color: theme.orange, fontSize: 58, marginBottom: 10 },
  emptyTitle: { color: theme.text, fontSize: 18, fontWeight: "900", letterSpacing: 3 },
  sectionTitle: { color: theme.orangeBright, fontSize: 13, fontWeight: "900", letterSpacing: 2, marginTop: 10, marginBottom: 10 },
  slotCard: { flexDirection: "row", alignItems: "center", borderWidth: 1, borderColor: theme.border, backgroundColor: theme.surface, borderRadius: 14, padding: 13, marginBottom: 9 },
  slotSelected: { borderColor: theme.orange, backgroundColor: theme.orangeDim },
  slotDisabled: { opacity: 0.55 },
  slotIndex: { width: 36, height: 36, borderRadius: 18, borderWidth: 1, borderColor: theme.orange, alignItems: "center", justifyContent: "center", marginRight: 12 },
  slotIndexText: { color: theme.orange, fontWeight: "900", fontSize: 12 },
  slotInfo: { flex: 1 },
  slotLabel: { color: theme.textSecondary, fontSize: 9, letterSpacing: 1.5, fontWeight: "800" },
  slotNumber: { color: theme.text, fontSize: 14, marginTop: 4 },
  editMark: { color: theme.orange, fontSize: 10, fontWeight: "900", letterSpacing: 1 },
  aboutCard: { borderWidth: 1, borderColor: theme.border, borderRadius: 14, backgroundColor: theme.surface, padding: 15, marginTop: 18 },
  aboutTitle: { color: theme.orange, fontSize: 11, fontWeight: "900", letterSpacing: 2, marginBottom: 7 },
  aboutText: { color: theme.textSecondary, fontSize: 12, lineHeight: 19 },
  versionText: { color: theme.muted, textAlign: "center", fontSize: 9, letterSpacing: 2, marginTop: 25 },
  modalBackdrop: { flex: 1, backgroundColor: "rgba(0,0,0,0.82)", justifyContent: "center", padding: 20 },
  modalCard: { backgroundColor: theme.surface, borderRadius: 20, borderWidth: 1, borderColor: theme.orange, padding: 18, gap: 12 },
  modalTitle: { color: theme.orangeBright, fontSize: 17, fontWeight: "900", letterSpacing: 2 },
  modalInput: { borderWidth: 1, borderColor: theme.border, borderRadius: 12, padding: 13, color: theme.text, fontSize: 18, backgroundColor: theme.background },
  modalActions: { flexDirection: "row", gap: 10, marginTop: 5 }
});