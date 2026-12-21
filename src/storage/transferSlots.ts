import * as SecureStore from "expo-secure-store";

const STORAGE_KEY = "ghostline_transfer_slots_v1";

export type TransferSlot = {
  label: string;
  number: string;
};

export const EMPTY_SLOTS: TransferSlot[] = Array.from({ length: 4 }, (_, index) => ({
  label: ["Alpha", "Bravo", "Charlie", "Delta"][index],
  number: ""
}));

export async function loadTransferSlots(): Promise<TransferSlot[]> {
  try {
    const stored = await SecureStore.getItemAsync(STORAGE_KEY);
    if (!stored) return EMPTY_SLOTS;
    const parsed: unknown = JSON.parse(stored);
    if (!Array.isArray(parsed) || parsed.length !== 4) return EMPTY_SLOTS;
    return parsed.map((item, index) => {
      const value = item as Partial<TransferSlot>;
      return {
        label: typeof value.label === "string" ? value.label.slice(0, 24) : EMPTY_SLOTS[index].label,
        number: typeof value.number === "string" ? value.number.slice(0, 32) : ""
      };
    });
  } catch {
    return EMPTY_SLOTS;
  }
}

export async function saveTransferSlots(slots: TransferSlot[]): Promise<boolean> {
  try {
    await SecureStore.setItemAsync(STORAGE_KEY, JSON.stringify(slots));
    return true;
  } catch {
    return false;
  }
}