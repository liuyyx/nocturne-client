package nocturne;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Fabric 26.3 adapter for the shared inventory runtime. */
final class InventoryBindings implements InventoryCapabilities.Source {
    private static final InventoryCapabilities.Item[] NO_SLOTS =
            new InventoryCapabilities.Item[0];
    private final Minecraft game;

    InventoryBindings(Minecraft game) {
        this.game = game;
    }

    @Override
    public InventoryCapabilities.Observation observe() {
        LocalPlayer player = game.player;
        var world = game.level;
        boolean playerPresent = player != null;
        boolean inWorld = playerPresent && world != null;
        boolean singleplayer = inWorld && game.hasSingleplayerServer();
        boolean focused = game.isWindowActive();
        long worldToken = world == null ? 0L : System.identityHashCode(world);
        String worldId = world == null ? "" : "w" + worldToken;
        InventoryCapabilities.Item[] playerSlots = player == null
                ? InventoryCapabilities.emptyPlayerSlots() : playerSlots(player);
        InventoryCapabilities.Window window = window(game.gui.screen(), playerSlots);
        return new InventoryCapabilities.Observation(playerPresent, inWorld, singleplayer,
                focused, worldToken, worldId, window, playerSlots);
    }

    private static InventoryCapabilities.Item[] playerSlots(LocalPlayer player) {
        InventoryCapabilities.Item[] slots =
                new InventoryCapabilities.Item[InventoryCapabilities.Observation.PLAYER_SLOTS];
        var inventory = player.getInventory();
        for (int i = 0; i < slots.length; i++) {
            slots[i] = item(inventory == null ? null : inventory.getItem(i));
        }
        return slots;
    }

    private static InventoryCapabilities.Window window(Screen screen,
            InventoryCapabilities.Item[] playerSlots) {
        if (screen == null) {
            return null;
        }
        if (screen instanceof ContainerScreen) {
            ChestMenu menu = ((ContainerScreen) screen).getMenu();
            if (menu != null) {
                Container container = menu.getContainer();
                if (container != null) {
                    int size = container.getContainerSize();
                    int rows = menu.getRowCount();
                    int windowId = menu.containerId;
                    Component component = screen.getTitle();
                    String title = component.getString();
                    Object contents = component.getContents();
                    String titleKey = contents instanceof TranslatableContents
                            ? ((TranslatableContents) contents).getKey() : null;
                    InventoryCapabilities.Item[] slots =
                            new InventoryCapabilities.Item[size];
                    for (int i = 0; i < size; i++) {
                        slots[i] = item(container.getItem(i));
                    }
                    String identity = chestIdentity(container, windowId);
                    return new InventoryCapabilities.Window(
                            InventoryCapabilities.WindowKind.CHEST, identity, windowId,
                            rows, size, title, titleKey, slots);
                }
            }
        }
        if (screen instanceof InventoryScreen) {
            InventoryMenu menu = ((InventoryScreen) screen).getMenu();
            if (menu != null) {
                int windowId = menu.containerId;
                String identity = inventoryIdentity(screen, windowId);
                return new InventoryCapabilities.Window(
                        InventoryCapabilities.WindowKind.INVENTORY, identity, windowId,
                        4, playerSlots.length, "", null, playerSlots);
            }
        }
        return new InventoryCapabilities.Window(InventoryCapabilities.WindowKind.OTHER,
                "screen:" + System.identityHashCode(screen), -1, 0, 0, "", null, NO_SLOTS);
    }

    @Override
    public void execute(InventoryCapabilities.Write write) {
        LocalPlayer player = game.player;
        MultiPlayerGameMode controller = game.gameMode;
        if (player == null || controller == null || write == null) {
            return;
        }
        if (InventoryCapabilities.Write.TAKE.equals(write.action)) {
            Screen screen = game.gui.screen();
            if (!(screen instanceof ContainerScreen)) {
                return;
            }
            ChestMenu menu = ((ContainerScreen) screen).getMenu();
            if (menu == null || menu.getContainer() == null) {
                return;
            }
            if (menu.containerId != write.windowId
                    || !chestIdentity(menu.getContainer(), menu.containerId)
                    .equals(write.identity)) {
                return;
            }
            controller.handleContainerInput(menu.containerId, write.slot, 0,
                    ContainerInput.QUICK_MOVE, player);
        } else if (InventoryCapabilities.Write.CLICK.equals(write.action)) {
            Screen screen = game.gui.screen();
            if (!(screen instanceof InventoryScreen)) {
                return;
            }
            InventoryMenu menu = ((InventoryScreen) screen).getMenu();
            if (menu == null || menu.containerId != write.windowId
                    || !inventoryIdentity(screen, menu.containerId).equals(write.identity)) {
                return;
            }
            int menuSlot = write.slot >= 0 && write.slot < 9 ? write.slot + 36 : write.slot;
            controller.handleContainerInput(menu.containerId, menuSlot, write.button,
                    clickType(write.mode), player);
        } else if (InventoryCapabilities.Write.CLOSE.equals(write.action)) {
            if (!matchesWindow(write)) {
                return;
            }
            player.closeContainer();
        }
    }

    private boolean matchesWindow(InventoryCapabilities.Write write) {
        Screen screen = game.gui.screen();
        if (screen instanceof ContainerScreen) {
            ChestMenu menu = ((ContainerScreen) screen).getMenu();
            return menu != null && menu.getContainer() != null
                    && menu.containerId == write.windowId
                    && chestIdentity(menu.getContainer(), menu.containerId)
                    .equals(write.identity);
        }
        if (screen instanceof InventoryScreen) {
            InventoryMenu menu = ((InventoryScreen) screen).getMenu();
            return menu != null && menu.containerId == write.windowId
                    && inventoryIdentity(screen, menu.containerId).equals(write.identity);
        }
        return false;
    }

    private static String chestIdentity(Container container, int windowId) {
        return "chest:" + System.identityHashCode(container) + ":" + windowId;
    }

    private static String inventoryIdentity(Screen screen, int windowId) {
        return "inventory:" + System.identityHashCode(screen) + ":" + windowId;
    }

    private static InventoryCapabilities.Item item(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return InventoryCapabilities.Item.EMPTY;
        }
        int count = stack.getCount();
        if (count <= 0) {
            return InventoryCapabilities.Item.EMPTY;
        }
        Item item = stack.getItem();
        String rawName = InventoryCapabilities.normalizeItemName(item.getDescriptionId());
        int maxStack = stack.getOrDefault(DataComponents.MAX_STACK_SIZE,
                item.getDefaultMaxStackSize());
        int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
        boolean blockItem = item instanceof BlockItem;
        String display = stack.getHoverName().getString();
        return new InventoryCapabilities.Item(false, count, maxStack, damage, rawName,
                rawName, display, blockItem);
    }

    private static ContainerInput clickType(int mode) {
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
}
