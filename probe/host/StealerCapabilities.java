package nocturne;

/** Host-independent Stealer capabilities and pure data transfer objects. */
public final class StealerCapabilities {
    private StealerCapabilities() {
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
    }

    public interface PlayerView {
        boolean present();
    }

    public interface InventoryView {
        int SLOTS = 36;

        ItemView slot(int index);
    }

    public static final class ItemView {
        public final boolean empty;
        public final int count;
        public final int maxStack;
        public final String rawName;
        public final boolean blockItem;
        public final Object itemKey;

        public ItemView(boolean empty, int count, int maxStack, String rawName,
                boolean blockItem, Object itemKey) {
            this.empty = empty;
            this.count = count;
            this.maxStack = maxStack;
            this.rawName = rawName == null ? "" : rawName;
            this.blockItem = blockItem;
            this.itemKey = itemKey;
        }
    }

    public interface ScreenView {
        boolean chestScreen();

        boolean controllerAvailable();

        ContainerView container();

        void close();
    }

    public interface ContainerView {
        int size();

        int rows();

        String title();

        String titleKey();

        int identity();

        int windowId();

        ItemView slot(int index);

        void take(int slot);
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

        boolean take(int slot, long expectedGeneration);

        boolean close(long expectedGeneration);

        void state(String token);
    }

    public interface Log {
        void info(String message);
    }
}
