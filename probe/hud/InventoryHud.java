package nocturne.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class InventoryHud {
    public static final int SLOTS = 36;

    public static final class Slot {
        public final String item;
        public final int count;

        public Slot(String item, int count) {
            this.item = item == null ? "" : item;
            this.count = Math.max(0, Math.min(64, count));
        }

        public boolean empty() {
            return item.isEmpty() || count <= 0;
        }
    }

    private final List<Slot> slots = new ArrayList<>();

    public InventoryHud() {
        clear();
    }

    public void setInventory(List<Slot> source) {
        slots.clear();
        for (int i = 0; i < SLOTS; i++) {
            if (source != null && i < source.size() && source.get(i) != null) {
                Slot slot = source.get(i);
                slots.add(new Slot(slot.item, slot.count));
            } else {
                slots.add(new Slot("", 0));
            }
        }
    }

    public void setCount(int index, int count) {
        if (index < 0 || index >= SLOTS) {
            throw new IndexOutOfBoundsException("slot " + index);
        }
        Slot old = slots.get(index);
        slots.set(index, new Slot(old.item, count));
    }

    public void clear() {
        slots.clear();
        for (int i = 0; i < SLOTS; i++) {
            slots.add(new Slot("", 0));
        }
    }

    public List<Slot> slots() {
        return Collections.unmodifiableList(slots);
    }

    public int occupied() {
        int count = 0;
        for (Slot slot : slots) {
            if (!slot.empty()) {
                count++;
            }
        }
        return count;
    }

    public int totalItems() {
        int total = 0;
        for (Slot slot : slots) {
            if (!slot.empty()) {
                total += slot.count;
            }
        }
        return total;
    }

    public boolean isEmpty() {
        return occupied() == 0;
    }
}
