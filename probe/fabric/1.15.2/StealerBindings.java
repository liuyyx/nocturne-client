package nocturne;

import net.minecraft.*;

/** Fabric 1.15.2 host bindings for the shared Stealer presenter. */
final class StealerBindings implements StealerCapabilities.Context,
        StealerCapabilities.SettingsView, StealerCapabilities.PlayerView,
        StealerCapabilities.InventoryView, StealerCapabilities.ScreenView,
        StealerCapabilities.WorldView, StealerCapabilities.RuntimeReporter,
        StealerCapabilities.Log {
    private final class_310 game;
    private final Settings settings;

    StealerBindings(class_310 game, Settings settings) {
        this.game = game;
        this.settings = settings;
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
        return game.field_1724 != null;
    }

    @Override
    public StealerCapabilities.ItemView slot(int index) {
        class_746 player = game.field_1724;
        if (player == null) {
            return new StealerCapabilities.ItemView(true, 0, 0, "", false, null);
        }
        return itemView(player.field_7514.method_5438(index));
    }

    private static StealerCapabilities.ItemView itemView(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return new StealerCapabilities.ItemView(true, 0, 0, "", false, null);
        }
        class_1792 item = stack.method_7909();
        return new StealerCapabilities.ItemView(false, stack.method_7947(), stack.method_7914(),
                item.method_7876(), item instanceof class_1747, item);
    }

    @Override
    public boolean singleplayer() {
        return game.method_1542();
    }

    @Override
    public boolean chestScreen() {
        return game.field_1755 instanceof class_476;
    }

    @Override
    public boolean controllerAvailable() {
        return game.field_1761 != null;
    }

    @Override
    public StealerCapabilities.ContainerView container() {
        class_437 screen = game.field_1755;
        if (!(screen instanceof class_476)) {
            return null;
        }
        class_1707 menu = (class_1707) ((class_476) screen).method_17577();
        if (menu == null) {
            return null;
        }
        class_1263 container = menu.method_7629();
        if (container == null) {
            return null;
        }
        class_746 player = game.field_1724;
        class_636 controller = game.field_1761;
        if (player == null || controller == null) {
            return null;
        }
        return new ContainerBinding(container, menu, screen, controller, player);
    }

    @Override
    public void close() {
        class_746 player = game.field_1724;
        if (player != null) {
            player.method_7346();
        }
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    private static final class ContainerBinding implements StealerCapabilities.ContainerView {
        private final class_1263 container;
        private final class_1707 menu;
        private final class_437 screen;
        private final class_636 controller;
        private final class_746 player;
        private final int size;
        private final int rows;
        private final String title;
        private final String titleKey;

        ContainerBinding(class_1263 container, class_1707 menu, class_437 screen,
                class_636 controller, class_746 player) {
            this.container = container;
            this.menu = menu;
            this.screen = screen;
            this.controller = controller;
            this.player = player;
            this.size = container.method_5439();
            this.rows = menu.method_17388();
            // 1.15.2 Screen.getTitle()（javap 核对；1.16.5 为 method_25440）。
            // 1.15.2 Screen.getTitle() (javap verified; 1.16.5 uses method_25440).
            class_2561 component = screen.getTitle();
            this.title = component.getString();
            this.titleKey = component instanceof class_2588
                    ? ((class_2588) component).method_11022() : null;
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
            return System.identityHashCode(container);
        }

        @Override
        public int windowId() {
            return menu.field_7763;
        }

        @Override
        public StealerCapabilities.ItemView slot(int index) {
            return itemView(container.method_5438(index));
        }

        @Override
        public void take(int slot) {
            controller.method_2906(menu.field_7763, slot, 0, class_1713.field_7794, player);
        }
    }
}
