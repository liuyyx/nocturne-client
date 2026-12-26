package nocturne;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Fabric 26.3 host bindings for the shared InvManager presenter. */
final class InvManagerBindings implements InvManagerCapabilities.Context,
        InvManagerCapabilities.SettingsView, InvManagerCapabilities.PlayerView,
        InvManagerCapabilities.InventoryView, InvManagerCapabilities.ScreenView,
        InvManagerCapabilities.WorldView, InvManagerCapabilities.RuntimeReporter,
        InvManagerCapabilities.Log {
    private final Minecraft game;
    private final Settings settings;
    private InventoryMenu lastMenu;
    private MultiPlayerGameMode lastController;
    private LocalPlayer lastPlayer;
    private MenuBinding lastBinding;

    InvManagerBindings(Minecraft game, Settings settings) {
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
        return game.player != null;
    }

    @Override
    public int count() {
        LocalPlayer player = game.player;
        if (player == null) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && !stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @Override
    public boolean inventoryScreen() {
        return game.gui.screen() instanceof InventoryScreen;
    }

    @Override
    public boolean controllerAvailable() {
        return game.gameMode != null;
    }

    @Override
    public Object screenObject() {
        return game.gui.screen();
    }

    @Override
    public InvManagerCapabilities.MenuView menu() {
        Screen screen = game.gui.screen();
        if (!(screen instanceof InventoryScreen)) {
            return null;
        }
        InventoryMenu menu = (InventoryMenu) ((InventoryScreen) screen).getMenu();
        if (menu == null) {
            return null;
        }
        LocalPlayer player = game.player;
        MultiPlayerGameMode controller = game.gameMode;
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
        return game.hasSingleplayerServer();
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    private static ContainerInput containerInput(int mode) {
        // ContainerInput: PICKUP=0, QUICK_MOVE=1, SWAP=2, CLONE=3, THROW=4,
        // QUICK_CRAFT=5, PICKUP_ALL=6（26.3 枚举顺序，javap 核对）。
        switch (mode) {
            case 1:
                return ContainerInput.QUICK_MOVE;
            case 2:
                return ContainerInput.SWAP;
            case 3:
                return ContainerInput.CLONE;
            case 4:
                return ContainerInput.THROW;
            case 5:
                return ContainerInput.QUICK_CRAFT;
            case 6:
                return ContainerInput.PICKUP_ALL;
            default:
                return ContainerInput.PICKUP;
        }
    }

    private static final class MenuBinding implements InvManagerCapabilities.MenuView {
        private final InventoryMenu menu;
        private final MultiPlayerGameMode controller;
        private final LocalPlayer player;

        MenuBinding(InventoryMenu menu, MultiPlayerGameMode controller, LocalPlayer player) {
            this.menu = menu;
            this.controller = controller;
            this.player = player;
        }

        @Override
        public int windowId() {
            return menu.containerId;
        }

        @Override
        public InvManagerCapabilities.SlotView slot(int menuSlot) {
            Slot slot = menu.getSlot(menuSlot);
            ItemStack stack = slot == null ? null : slot.getItem();
            if (stack == null || stack.isEmpty() || stack.getCount() <= 0) {
                return new InvManagerCapabilities.SlotView(true, 0, 1, "", 0, false);
            }
            Item item = stack.getItem();
            int maxStack = stack.getOrDefault(DataComponents.MAX_STACK_SIZE,
                    item.getDefaultMaxStackSize());
            int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
            return new InvManagerCapabilities.SlotView(false, stack.getCount(), maxStack,
                    item.getDescriptionId(), damage, item instanceof BlockItem);
        }

        @Override
        public void click(int slot, int button, int mode) {
            controller.handleContainerInput(menu.containerId, slot, button,
                    containerInput(mode), player);
        }
    }
}
