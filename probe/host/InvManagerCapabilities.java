package nocturne;

import nocturne.player.InvManager;

/** Host-independent InvManager capabilities and pure data transfer objects. */
public final class InvManagerCapabilities {
    private InvManagerCapabilities() {
    }

    public interface Context {
        SettingsView settings();

        PlayerView player();

        InventoryView inventory();

        ScreenView screen();

        WorldView world();

        RuntimeReporter runtime();

        Log log();
    }

    public interface SettingsView {
        boolean flag(String id, boolean fallback);

        int number(String id, int fallback);
    }

    public interface PlayerView {
        boolean present();
    }

    public interface InventoryView {
        int count();
    }

    public interface ScreenView {
        boolean inventoryScreen();

        boolean controllerAvailable();

        Object screenObject();

        MenuView menu();
    }

    public interface MenuView {
        int windowId();

        SlotView slot(int menuSlot);

        void click(int slot, int button, int mode);
    }

    public static final class SlotView {
        public final boolean empty;
        public final int count;
        public final int maxStack;
        public final String rawName;
        public final int damage;
        public final boolean blockItem;
        public final boolean foodItem;
        public final boolean potionItem;
        public final String gearKind;
        public final boolean explicitFlags;

        public SlotView(boolean empty, int count, int maxStack, String rawName, int damage,
                boolean blockItem) {
            this(empty, count, maxStack, rawName, damage, blockItem,
                    false, false, "other", false);
        }

        public SlotView(boolean empty, int count, int maxStack, String rawName, int damage,
                boolean blockItem, boolean foodItem, boolean potionItem, String gearKind) {
            this(empty, count, maxStack, rawName, damage, blockItem,
                    foodItem, potionItem, gearKind, false);
        }

        public SlotView(boolean empty, int count, int maxStack, String rawName, int damage,
                boolean blockItem, boolean foodItem, boolean potionItem, String gearKind,
                boolean explicitFlags) {
            this.empty = empty;
            this.count = count;
            this.maxStack = maxStack;
            this.rawName = rawName == null ? "" : rawName;
            this.damage = damage;
            this.blockItem = blockItem;
            this.foodItem = foodItem;
            this.potionItem = potionItem;
            this.gearKind = gearKind == null || gearKind.isEmpty() ? "other" : gearKind;
            this.explicitFlags = explicitFlags;
        }
    }

    public interface WorldView {
        boolean singleplayer();
    }

    public interface RuntimeReporter {
        void runtime(String id, String token);
    }

    /**
     * Optional shared inventory runtime integration used by hosts that adopt R2.
     * Implementations are supplied only by the injected runtime host adapters.
     */
    public interface RuntimeBridge {
        long generation();

        boolean pendingConfirmation();

        boolean click(int slot, int button, int mode, long expectedGeneration);

        default boolean click(int slot, int button, int mode, long expectedGeneration,
                InvManager.Stack[] expectedPlayer) {
            return click(slot, button, mode, expectedGeneration);
        }

        void state(String token);
    }

    public interface Log {
        void info(String message);
    }
}
