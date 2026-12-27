package nocturne;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Fabric 26.3 host bindings for the shared Stealer presenter. */
final class StealerBindings implements StealerCapabilities.Context,
        StealerCapabilities.SettingsView, StealerCapabilities.PlayerView,
        StealerCapabilities.InventoryView, StealerCapabilities.ScreenView,
        StealerCapabilities.WorldView, StealerCapabilities.RuntimeReporter,
        StealerCapabilities.Log {
    private final Minecraft game;
    private final Settings settings;

    StealerBindings(Minecraft game, Settings settings) {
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
        return game.player != null;
    }

    @Override
    public StealerCapabilities.ItemView slot(int index) {
        LocalPlayer player = game.player;
        if (player == null) {
            return new StealerCapabilities.ItemView(true, 0, 0, "", false, null);
        }
        return itemView(player.getInventory().getItem(index));
    }

    private static StealerCapabilities.ItemView itemView(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new StealerCapabilities.ItemView(true, 0, 0, "", false, null);
        }
        Item item = stack.getItem();
        int maxStack = stack.getOrDefault(DataComponents.MAX_STACK_SIZE,
                item.getDefaultMaxStackSize());
        return new StealerCapabilities.ItemView(false, stack.getCount(), maxStack,
                item.getDescriptionId(), item instanceof BlockItem, item);
    }

    @Override
    public boolean singleplayer() {
        return game.hasSingleplayerServer();
    }

    @Override
    public boolean chestScreen() {
        return game.gui.screen() instanceof ContainerScreen;
    }

    @Override
    public boolean controllerAvailable() {
        return game.gameMode != null;
    }

    @Override
    public StealerCapabilities.ContainerView container() {
        Screen screen = game.gui.screen();
        if (!(screen instanceof ContainerScreen)) {
            return null;
        }
        ChestMenu menu = (ChestMenu) ((ContainerScreen) screen).getMenu();
        if (menu == null) {
            return null;
        }
        Container container = menu.getContainer();
        if (container == null) {
            return null;
        }
        LocalPlayer player = game.player;
        MultiPlayerGameMode controller = game.gameMode;
        if (player == null || controller == null) {
            return null;
        }
        return new ContainerBinding(container, menu, screen, controller, player);
    }

    @Override
    public void close() {
        LocalPlayer player = game.player;
        if (player != null) {
            player.closeContainer();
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
        private final Container container;
        private final ChestMenu menu;
        private final Screen screen;
        private final MultiPlayerGameMode controller;
        private final LocalPlayer player;
        private final int size;
        private final int rows;
        private final String title;
        private final String titleKey;

        ContainerBinding(Container container, ChestMenu menu, Screen screen,
                MultiPlayerGameMode controller, LocalPlayer player) {
            this.container = container;
            this.menu = menu;
            this.screen = screen;
            this.controller = controller;
            this.player = player;
            this.size = container.getContainerSize();
            this.rows = menu.getRowCount();
            Component component = screen.getTitle();
            this.title = component.getString();
            Object contents = component.getContents();
            this.titleKey = contents instanceof TranslatableContents
                    ? ((TranslatableContents) contents).getKey() : null;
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
            return menu.containerId;
        }

        @Override
        public StealerCapabilities.ItemView slot(int index) {
            return itemView(container.getItem(index));
        }

        @Override
        public void take(int slot) {
            controller.handleContainerInput(menu.containerId, slot, 0,
                    ContainerInput.QUICK_MOVE, player);
        }
    }
}
