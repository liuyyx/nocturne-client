package nocturne;

import net.minecraft.*;

/** Fabric 1.18.1 host bindings for the shared InvManager presenter. */
final class InvManagerBindings implements InvManagerCapabilities.Context,
        InvManagerCapabilities.SettingsView, InvManagerCapabilities.PlayerView,
        InvManagerCapabilities.InventoryView, InvManagerCapabilities.ScreenView,
        InvManagerCapabilities.WorldView, InvManagerCapabilities.RuntimeReporter,
        InvManagerCapabilities.Log {
    private final class_310 game;
    private final Settings settings;
    private class_1723 lastMenu;
    private class_636 lastController;
    private class_746 lastPlayer;
    private MenuBinding lastBinding;

    InvManagerBindings(class_310 game, Settings settings) {
        this.game = game;
        this.settings = settings;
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
        return game.field_1724 != null;
    }

    @Override
    public int count() {
        class_746 player = game.field_1724;
        if (player == null) {
            return 0;
        }
        class_1661 inventory = player.method_31548();
        int total = 0;
        for (int i = 0; i < 36; i++) {
            class_1799 stack = inventory.method_5438(i);
            if (stack != null && !stack.method_7960()) {
                total += stack.method_7947();
            }
        }
        return total;
    }

    @Override
    public boolean inventoryScreen() {
        return game.field_1755 instanceof class_490;
    }

    @Override
    public boolean controllerAvailable() {
        return game.field_1761 != null;
    }

    @Override
    public Object screenObject() {
        return game.field_1755;
    }

    @Override
    public InvManagerCapabilities.MenuView menu() {
        class_437 screen = game.field_1755;
        if (!(screen instanceof class_490)) {
            return null;
        }
        class_1723 menu = (class_1723) ((class_490) screen).method_17577();
        if (menu == null) {
            return null;
        }
        class_746 player = game.field_1724;
        class_636 controller = game.field_1761;
        if (player == null || controller == null) {
            return null;
        }
        if (menu == lastMenu && controller == lastController && player == lastPlayer
                && lastBinding != null) {
            return lastBinding;
        }
        lastMenu = menu;
        lastController = controller;
        lastPlayer = player;
        lastBinding = new MenuBinding(menu, controller, player);
        return lastBinding;
    }

    @Override
    public boolean singleplayer() {
        return game.method_1542();
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    private static class_1713 clickType(int mode) {
        // SlotActionType/ClickType: PICKUP=0, QUICK_MOVE=1, SWAP=2, CLONE=3,
        // THROW=4, QUICK_CRAFT=5, PICKUP_ALL=6（class_1713 字段，javap 核对）。
        switch (mode) {
            case 1:
                return class_1713.field_7794;
            case 2:
                return class_1713.field_7791;
            case 3:
                return class_1713.field_7796;
            case 4:
                return class_1713.field_7795;
            case 5:
                return class_1713.field_7789;
            case 6:
                return class_1713.field_7793;
            default:
                return class_1713.field_7790;
        }
    }

    private static final class MenuBinding implements InvManagerCapabilities.MenuView {
        private final class_1723 menu;
        private final class_636 controller;
        private final class_746 player;

        MenuBinding(class_1723 menu, class_636 controller, class_746 player) {
            this.menu = menu;
            this.controller = controller;
            this.player = player;
        }

        @Override
        public int windowId() {
            return menu.field_7763;
        }

        @Override
        public InvManagerCapabilities.SlotView slot(int menuSlot) {
            class_1735 slot = menu.method_7611(menuSlot);
            class_1799 stack = slot == null ? null : slot.method_7677();
            if (stack == null || stack.method_7960() || stack.method_7947() <= 0) {
                return new InvManagerCapabilities.SlotView(true, 0, 1, "", 0, false);
            }
            class_1792 item = stack.method_7909();
            return new InvManagerCapabilities.SlotView(false, stack.method_7947(),
                    stack.method_7914(), item.method_7876(), stack.method_7919(),
                    item instanceof class_1747);
        }

        @Override
        public void click(int slot, int button, int mode) {
            controller.method_2906(menu.field_7763, slot, button, clickType(mode), player);
        }
    }
}
