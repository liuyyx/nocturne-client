package nocturne;

import java.lang.reflect.Field;

/**
 * Forge 1.8.9 adapter for the shared InvManagerPresenter. Logical inventory slots
 * come from InventoryRuntime; menu 36..44 maps back to hotbar 0..8 like Fabric.
 */
final class InvManagerBindings implements InvManagerCapabilities.Context,
        InvManagerCapabilities.SettingsView, InvManagerCapabilities.PlayerView,
        InvManagerCapabilities.InventoryView, InvManagerCapabilities.ScreenView,
        InvManagerCapabilities.WorldView, InvManagerCapabilities.RuntimeReporter,
        InvManagerCapabilities.Log {
    private final Object game;
    private final Settings settings;
    private final InventoryRuntime runtime;
    private final Field controllerField;
    private final MenuBinding menuBinding;

    InvManagerBindings(Object game, Settings settings, InventoryRuntime runtime)
            throws ReflectiveOperationException {
        this.game = game;
        this.settings = settings;
        this.runtime = runtime;
        Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
        this.controllerField = minecraft.getField("field_71442_b");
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
        try {
            return controllerField.get(game) != null;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("invmanager controller unavailable", error);
        }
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
        } else if (settings != null) {
            settings.runtime(id, token);
        }
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    static int logicalSlot(int menuSlot) {
        return menuSlot >= 36 && menuSlot <= 44 ? menuSlot - 36 : menuSlot;
    }

    static InvManagerCapabilities.SlotView slotView(InventoryCapabilities.Item item) {
        if (item == null || item.empty || item.count <= 0) {
            return new InvManagerCapabilities.SlotView(true, 0, 1, "", 0, false,
                    false, false, "other", true);
        }
        String name = item.name;
        return new InvManagerCapabilities.SlotView(false, item.count, item.maxStack, name,
                item.damage, item.blockItem, item.foodItem, item.potionItem, item.gearKind,
                true);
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
            return slotView(runtime.observedPlayerSlot(logicalSlot(menuSlot)));
        }

        @Override
        public void click(int slot, int button, int mode) {
            runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                    InventoryRuntime.WriteAction.CLICK, logicalSlot(slot), button, mode);
        }
    }
}
