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

export default function GhostlineHome() {

  const [number, setNumber] = useState("");
  const [slots, setSlots] = useState<TransferSlot[]>(EMPTY_SLOTS);
  const [slotModal, setSlotModal] = useState<number | null>(null);
  const [slotDraft, setSlotDraft] = useState("");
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

  const activeTab: Tab = screen;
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

  const renderDialer = () => (
    <ScrollView contentContainerStyle={styles.scrollContent} keyboardShouldPersistTaps="handled">
      <Header subtitle="PRIVATE CELLULAR INTERFACE" />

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
    </ScrollView>
  );


    <View style={styles.screenPad}>
      <Header subtitle="RECENT ACTIVITY" />

      <View style={styles.emptyState}>
        <Text style={styles.emptyMark}>◌</Text>
        <Text style={styles.emptyTitle}>NO RECENT CALLS</Text>
        <Text style={styles.helperText}>Your recent calls will appear here when call-log access is enabled.</Text>
      </View>
    </View>
  );

  const renderSettings = () => (
    <ScrollView contentContainerStyle={styles.scrollContent}>
      <Header subtitle="PRIVATE CONFIGURATION" />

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
      <View style={styles.aboutCard}>
        <Text style={styles.aboutTitle}>TELECOM STATUS</Text>
        <Text style={styles.aboutText}>Android Telecom handles incoming and ongoing calls while Ghostline is the default phone app. Transfer controls will appear here only after native call-transfer support is implemented and verified.</Text>
      </View>
      <Text style={styles.versionText}>GHOSTLINE • PRIVATE BUILD 0.1.0</Text>
    </ScrollView>
  );

  return (
    <SafeAreaView style={styles.safeArea}>
      <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === "ios" ? "padding" : undefined}>
        <View style={styles.flex}>
          {screen === "dialer" && renderDialer()}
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
 color: theme.muted, textAlign: "center", fontSize: 9, letterSpacing: 2, marginTop: 25 },
  modalBackdrop: { flex: 1, backgroundColor: "rgba(0,0,0,0.82)", justifyContent: "center", padding: 20 },
  modalCard: { backgroundColor: theme.surface, borderRadius: 20, borderWidth: 1, borderColor: theme.orange, padding: 18, gap: 12 },
  modalTitle: { color: theme.orangeBright, fontSize: 17, fontWeight: "900", letterSpacing: 2 },
  modalInput: { borderWidth: 1, borderColor: theme.border, borderRadius: 12, padding: 13, color: theme.text, fontSize: 18, backgroundColor: theme.background },
  modalActions: { flexDirection: "row", gap: 10, marginTop: 5 }
});