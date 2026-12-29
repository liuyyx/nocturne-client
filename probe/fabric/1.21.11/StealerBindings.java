package nocturne;

import net.minecraft.*;

/** Fabric 1.21.11 host bindings for the shared Stealer presenter. */
final class StealerBindings implements StealerCapabilities.Context,
        StealerCapabilities.SettingsView, StealerCapabilities.PlayerView,
        StealerCapabilities.InventoryView, StealerCapabilities.ScreenView,
        StealerCapabilities.WorldView, StealerCapabilities.RuntimeReporter,
        StealerCapabilities.Log {
    private final class_310 game;
    private final Settings settings;
    private final InventoryRuntime runtime;

    StealerBindings(class_310 game, Settings settings, InventoryRuntime runtime) {
        this.game = game;
        this.settings = settings;
        this.runtime = runtime;
    }

    @Override
    public StealerCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public StealerCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public StealerCapabilities.InventoryView inventory() {
        return this;
    }

    @Override
    public StealerCapabilities.ScreenView screen() {
        return this;
    }

    @Override
    public StealerCapabilities.WorldView world() {
        return this;
    }

    @Override
    public StealerCapabilities.RuntimeReporter runtime() {
        return this;
    }

    @Override
    public StealerCapabilities.Log log() {
        return this;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public boolean present() {
        return runtime.playerPresent();
    }

    @Override
    public StealerCapabilities.ItemView slot(int index) {
        return itemView(runtime.observedPlayerSlot(index));
    }

    private static StealerCapabilities.ItemView itemView(InventoryCapabilities.Item item) {
        if (item == null || item.empty) {
            return new StealerCapabilities.ItemView(true, 0, 0, "", false, null,
                    false, false, "other");
        }
        // 1.21.11 物品分类由名称回退覆盖，不使用显式 flags 以保留旧语义。
        // Item classification falls back to names on 1.21.11; explicit flags stay off.
        return new StealerCapabilities.ItemView(false, item.count, item.maxStack,
                item.name, item.blockItem, item.key, item.foodItem, item.potionItem,
                item.gearKind);
    }

    @Override
    public boolean singleplayer() {
        return runtime.singleplayer();
    }

    @Override
    public boolean chestScreen() {
        InventoryRuntime.WindowView window = runtime.window();
        return window != null
                && window.kind() == InventoryCapabilities.WindowKind.CHEST;
    }

    @Override
    public boolean controllerAvailable() {
        return game.field_1761 != null;
    }

    @Override
    public StealerCapabilities.ContainerView container() {
        InventoryRuntime.WindowView window = runtime.window();
        InventoryCapabilities.Window snapshot = runtime.observedWindow();
        if (window == null || snapshot == null
                || snapshot.kind != InventoryCapabilities.WindowKind.CHEST) {
            return null;
        }
        return new ContainerBinding(runtime, window.windowId(), window.identity(),
                window.rows(), window.size(), window.title(), window.titleKey(), snapshot);
    }

    @Override
    public void close() {
        runtime.submit(InventoryRuntime.Owner.STEALER,
                InventoryRuntime.WriteAction.CLOSE, -1, 0, 0);
    }

    @Override
    public void runtime(String id, String token) {
        if ("stealer".equals(id)) {
            runtime.reportModuleToken(InventoryRuntime.Module.STEALER, token);
        } else {
            settings.runtime(id, token);
        }
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    private static final class ContainerBinding
            implements StealerCapabilities.ContainerView {
        private final InventoryRuntime runtime;
        private final int windowId;
        private final String identity;
        private final int rows;
        private final int size;
        private final String title;
        private final String titleKey;
        private final InventoryCapabilities.Item[] slots;

        ContainerBinding(InventoryRuntime runtime, int windowId, String identity, int rows,
                int size, String title, String titleKey,
                InventoryCapabilities.Window snapshot) {
            this.runtime = runtime;
            this.windowId = windowId;
            this.identity = identity;
            this.rows = rows;
            this.size = size;
            this.title = title;
            this.titleKey = titleKey;
            this.slots = snapshot.slots;
        }

        @Override
        public int size() {
            return size;
        }

        @Override
        public int rows() {
            return rows;
        }

        @Override
        public String title() {
            return title;
        }

        @Override
        public String titleKey() {
            return titleKey;
        }

        @Override
        public int identity() {
            return identity.hashCode() & 0x7fffffff;
        }

        @Override
        public int windowId() {
            return windowId;
        }

        @Override
        public StealerCapabilities.ItemView slot(int index) {
            if (index < 0 || index >= slots.length) {
                return new StealerCapabilities.ItemView(true, 0, 0, "", false, null,
                        false, false, "other");
            }
            return itemView(slots[index]);
        }

        @Override
        public void take(int slot) {
            runtime.submit(InventoryRuntime.Owner.STEALER,
                    InventoryRuntime.WriteAction.TAKE, slot, 0, 0);
        }
    }
}
