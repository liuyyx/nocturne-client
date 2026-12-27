package nocturne;

import java.util.Locale;

/**
 * Host-independent inventory and window views for the shared runtime.
 * Pure Java 8; no Minecraft/Forge/Fabric types and no Settings import.
 */
public final class InventoryCapabilities {
    private InventoryCapabilities() {
    }

    /**
     * Canonical item path token consumed by shared module models and equality.
     * Strips translation-key type/namespace prefixes (`item.`, `tile.`, `block.`,
     * `minecraft.`, `namespace:`) and lowercases so Forge `item.apple` and
     * Fabric `item.minecraft.apple` both map to `apple`.
     */
    public static String normalizeItemName(String raw) {
        if (raw == null) {
            return "";
        }
        String name = raw.trim().toLowerCase(Locale.ROOT);
        if (name.isEmpty()) {
            return "";
        }
        boolean translated = false;
        while (true) {
            if (name.startsWith("item.")) {
                name = name.substring(5);
                translated = true;
            } else if (name.startsWith("block.")) {
                name = name.substring(6);
                translated = true;
            } else if (name.startsWith("tile.")) {
                name = name.substring(5);
                translated = true;
            } else {
                break;
            }
        }
        int colon = name.indexOf(':');
        if (colon >= 0) {
            name = name.substring(colon + 1);
            translated = true;
        }
        if (name.startsWith("minecraft.")) {
            name = name.substring(10);
        } else if (translated) {
            int dot = name.indexOf('.');
            if (dot > 0) {
                name = name.substring(dot + 1);
            }
        }
        return name;
    }

    public enum WindowKind {
        NONE, CHEST, INVENTORY, OTHER
    }

    /** Read-only logical item view. Adapters build new instances only when observing. */
    public static final class Item {
        public static final Item EMPTY = new Item(true, 0, 1, 0, "", "", "", false,
                false, false, "other");
        public final boolean empty;
        public final int count;
        public final int maxStack;
        public final int damage;
        /** Raw/display name token consumed by the pure module models. */
        public final String name;
        /** Stable identity token used for grouping/equality across views. */
        public final String key;
        /** HUD display token/label (adapter preserves its existing HUD semantics). */
        public final String display;
        public final boolean blockItem;
        public final boolean foodItem;
        public final boolean potionItem;
        /** One of armor/sword/pickaxe/axe/shovel/bow/other, or adapter-specific kind. */
        public final String gearKind;

        public Item(boolean empty, int count, int maxStack, int damage, String name,
                String key, String display, boolean blockItem) {
            this(empty, count, maxStack, damage, name, key, display, blockItem,
                    false, false, "other");
        }

        public Item(boolean empty, int count, int maxStack, int damage, String name,
                String key, String display, boolean blockItem, boolean foodItem,
                boolean potionItem, String gearKind) {
            this.empty = empty || count <= 0;
            this.count = this.empty ? 0 : count;
            this.maxStack = Math.max(1, maxStack);
            this.damage = damage;
            this.name = normalizeItemName(name);
            String identity = key == null || key.isEmpty()
                    ? this.name : normalizeItemName(key);
            this.key = identity;
            String label = display == null || display.isEmpty() ? identity : display;
            this.display = label;
            this.blockItem = blockItem;
            this.foodItem = foodItem;
            this.potionItem = potionItem;
            this.gearKind = gearKind == null || gearKind.isEmpty() ? "other" : gearKind;
        }

        public static Item empty() {
            return EMPTY;
        }

        public Item withCount(int newCount) {
            if (newCount <= 0) {
                return EMPTY;
            }
            return new Item(false, newCount, maxStack, damage, name, key, display,
                    blockItem, foodItem, potionItem, gearKind);
        }

        /** Semantic equivalence used for manual-change/confirmation detection. */
        public boolean sameContent(Item other) {
            if (other == null) {
                return false;
            }
            return empty == other.empty
                    && count == other.count
                    && maxStack == other.maxStack
                    && damage == other.damage
                    && name.equals(other.name)
                    && key.equals(other.key)
                    && blockItem == other.blockItem
                    && foodItem == other.foodItem
                    && potionItem == other.potionItem
                    && gearKind.equals(other.gearKind);
        }
    }

    /** Immutable window snapshot (container slots are read-only). */
    public static final class Window {
        public static final Item[] NO_SLOTS = new Item[0];
        public final WindowKind kind;
        public final String identity;
        public final int windowId;
        public final int rows;
        public final int size;
        public final String title;
        public final String titleKey;
        public final Item[] slots;

        public Window(WindowKind kind, String identity, int windowId, int rows, int size,
                String title, String titleKey, Item[] slots) {
            this.kind = kind == null ? WindowKind.NONE : kind;
            this.identity = identity == null ? "" : identity;
            this.windowId = windowId;
            this.rows = Math.max(0, rows);
            this.size = Math.max(0, size);
            this.title = title == null ? "" : title;
            this.titleKey = titleKey;
            this.slots = slots == null ? NO_SLOTS : slots;
        }

        public boolean open() {
            return kind != WindowKind.NONE;
        }

        public boolean writable() {
            return kind == WindowKind.CHEST || kind == WindowKind.INVENTORY;
        }

        public Item slot(int index) {
            if (index < 0 || index >= slots.length) {
                return Item.EMPTY;
            }
            Item item = slots[index];
            return item == null ? Item.EMPTY : item;
        }
    }

    /** Host observation for one tick/window point. Arrays are treated as read-only. */
    public static final class Observation {
        public static final int PLAYER_SLOTS = 36;
        public final boolean playerPresent;
        public final boolean inWorld;
        public final boolean singleplayer;
        public final boolean focused;
        public final long worldToken;
        public final String worldId;
        public final Window window;
        public final Item[] playerSlots;

        public Observation(boolean playerPresent, boolean inWorld, boolean singleplayer,
                boolean focused, long worldToken, String worldId, Window window,
                Item[] playerSlots) {
            this.playerPresent = playerPresent;
            this.inWorld = inWorld;
            this.singleplayer = singleplayer;
            this.focused = focused;
            this.worldToken = worldToken;
            this.worldId = worldId == null ? "" : worldId;
            this.window = window;
            this.playerSlots = normalizePlayerSlots(playerSlots);
        }

        public Item playerSlot(int index) {
            if (index < 0 || index >= playerSlots.length) {
                return Item.EMPTY;
            }
            Item item = playerSlots[index];
            return item == null ? Item.EMPTY : item;
        }
    }

    /** Host adapter: converts live game state to pure views and executes approved writes. */
    public interface Source {
        Observation observe();

        void execute(Write write);
    }

    /** Approved write passed to the host adapter at the runtime execution point. */
    public static final class Write {
        public static final String TAKE = "take";
        public static final String CLICK = "click";
        public static final String CLOSE = "close";
        public final String owner;
        public final String action;
        public final int slot;
        public final int button;
        public final int mode;
        public final long generation;
        public final int windowId;
        public final String identity;

        public Write(String owner, String action, int slot, int button, int mode,
                long generation, int windowId, String identity) {
            this.owner = owner == null ? "" : owner;
            this.action = action == null ? "" : action;
            this.slot = slot;
            this.button = button;
            this.mode = mode;
            this.generation = generation;
            this.windowId = windowId;
            this.identity = identity == null ? "" : identity;
        }
    }

    /** Host sink for unified module token reporting and one-time fault logs. */
    public interface Sink {
        void runtime(String id, String token);

        void log(String message);
    }

    public static Item[] emptyPlayerSlots() {
        Item[] slots = new Item[Observation.PLAYER_SLOTS];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = Item.EMPTY;
        }
        return slots;
    }

    private static Item[] normalizePlayerSlots(Item[] source) {
        if (source != null && source.length == Observation.PLAYER_SLOTS) {
            return source;
        }
        Item[] result = new Item[Observation.PLAYER_SLOTS];
        for (int i = 0; i < result.length; i++) {
            result[i] = source != null && i < source.length && source[i] != null
                    ? source[i] : Item.EMPTY;
        }
        return result;
    }
}
