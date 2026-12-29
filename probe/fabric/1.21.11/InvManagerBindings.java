package nocturne;

import net.minecraft.*;

/** Fabric 1.21.11 host bindings for the shared InvManager presenter. */
final class InvManagerBindings implements InvManagerCapabilities.Context,
        InvManagerCapabilities.SettingsView, InvManagerCapabilities.PlayerView,
        InvManagerCapabilities.InventoryView, InvManagerCapabilities.ScreenView,
        InvManagerCapabilities.WorldView, InvManagerCapabilities.RuntimeReporter,
        InvManagerCapabilities.Log {
    private final class_310 game;
    private final Settings settings;
    private final InventoryRuntime runtime;
    private final MenuBinding menuBinding;

    InvManagerBindings(class_310 game, Settings settings, InventoryRuntime runtime) {
        this.game = game;
        this.settings = settings;
        this.runtime = runtime;
        this.menuBinding = new MenuBinding(runtime);
    }

    @Override
    public InvManagerCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public InvManagerCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public InvManagerCapabilities.InventoryView inventory() {
        return this;
    }

    @Override
    public InvManagerCapabilities.ScreenView screen() {
        return this;
    }

    @Override
    public InvManagerCapabilities.WorldView world() {
        return this;
    }

    @Override
    public InvManagerCapabilities.RuntimeReporter runtime() {
        return this;
    }

    @Override
    public InvManagerCapabilities.Log log() {
        return this;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public int number(String id, int fallback) {
        return settings.number(id, fallback);
    }

    @Override
    public boolean present() {
        return runtime.playerPresent();
    }

    @Override
    public int count() {
        return runtime.observedPlayerCount();
    }

    @Override
    public boolean inventoryScreen() {
        InventoryRuntime.WindowView window = runtime.window();
        return window != null
                && window.kind() == InventoryCapabilities.WindowKind.INVENTORY;
    }

    @Override
    public boolean controllerAvailable() {
        return game.field_1761 != null;
    }

    @Override
    public Object screenObject() {
        InventoryRuntime.WindowView window = runtime.window();
        return window == null ? null : window.identity();
    }

    @Override
    public InvManagerCapabilities.MenuView menu() {
        InventoryRuntime.WindowView window = runtime.window();
        if (window == null
                || window.kind() != InventoryCapabilities.WindowKind.INVENTORY) {
            return null;
        }
        return menuBinding;
    }

    @Override
    public boolean singleplayer() {
        return runtime.singleplayer();
    }

    @Override
    public void runtime(String id, String token) {
        if ("invManager".equals(id)) {
            runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, token);
        } else {
            settings.runtime(id, token);
        }
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    private static final class MenuBinding implements InvManagerCapabilities.MenuView {
        private final InventoryRuntime runtime;

        MenuBinding(InventoryRuntime runtime) {
            this.runtime = runtime;
        }

        @Override
        public int windowId() {
            InventoryRuntime.WindowView window = runtime.window();
            return window == null ? -1 : window.windowId();
        }

        @Override
        public InvManagerCapabilities.SlotView slot(int menuSlot) {
            int logical = menuSlot >= 36 && menuSlot <= 44 ? menuSlot - 36 : menuSlot;
            InventoryCapabilities.Item item = runtime.observedPlayerSlot(logical);
            if (item == null || item.empty || item.count <= 0) {
                return new InvManagerCapabilities.SlotView(true, 0, 1, "", 0, false,
                        false, false, "other");
            }
            // 与 Stealer 相同：名称回退，explicitFlags 保持 false。
            // Same as Stealer: name fallback with explicitFlags kept false.
            return new InvManagerCapabilities.SlotView(false, item.count, item.maxStack,
                    item.name, item.damage, item.blockItem, item.foodItem, item.potionItem,
                    item.gearKind);
        }

        @Override
        public void click(int slot, int button, int mode) {
            int logical = slot >= 36 && slot <= 44 ? slot - 36 : slot;
            runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                    InventoryRuntime.WriteAction.CLICK, logical, button, mode);
        }
    }
}
