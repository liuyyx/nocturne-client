package nocturne;

import net.minecraft.*;
import org.lwjgl.glfw.GLFW;

/** Fabric 1.21.1 adapter for the shared inventory runtime. */
final class InventoryBindings implements InventoryCapabilities.Source {
    private static final InventoryCapabilities.Item[] NO_SLOTS =
            new InventoryCapabilities.Item[0];
    private final class_310 game;

    InventoryBindings(class_310 game) {
        this.game = game;
    }

    @Override
    public InventoryCapabilities.Observation observe() {
        class_746 player = game.field_1724;
        class_638 world = game.field_1687;
        boolean playerPresent = player != null;
        boolean inWorld = playerPresent && world != null;
        boolean singleplayer = inWorld && game.method_1542();
        long windowHandle = game.method_22683().method_4490();
        boolean focused = GLFW.glfwGetWindowAttrib(windowHandle, GLFW.GLFW_FOCUSED)
                == GLFW.GLFW_TRUE;
        long worldToken = world == null ? 0L : System.identityHashCode(world);
        String worldId = world == null ? "" : "w" + worldToken;
        InventoryCapabilities.Item[] playerSlots = player == null
                ? InventoryCapabilities.emptyPlayerSlots() : playerSlots(player);
        InventoryCapabilities.Window window = window(game.field_1755, playerSlots);
        return new InventoryCapabilities.Observation(playerPresent, inWorld, singleplayer,
                focused, worldToken, worldId, window, playerSlots);
    }

    private static InventoryCapabilities.Item[] playerSlots(class_746 player) {
        class_1661 inventory = player.method_31548();
        InventoryCapabilities.Item[] slots =
                new InventoryCapabilities.Item[InventoryCapabilities.Observation.PLAYER_SLOTS];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = item(inventory == null ? null : inventory.method_5438(i));
        }
        return slots;
    }

    private static InventoryCapabilities.Window window(class_437 screen,
            InventoryCapabilities.Item[] playerSlots) {
        if (screen == null) {
            return null;
        }
        if (screen instanceof class_476) {
            class_1707 menu = ((class_476) screen).method_17577() instanceof class_1707
                    ? (class_1707) ((class_476) screen).method_17577() : null;
            if (menu != null) {
                class_1263 container = menu.method_7629();
                if (container != null) {
                    int size = container.method_5439();
                    int rows = menu.method_17388();
                    int windowId = menu.field_7763;
                    class_2561 component = screen.method_25440();
                    String title = component.getString();
                    Object contents = component.method_10851();
                    String titleKey = contents instanceof class_2588
                            ? ((class_2588) contents).method_11022() : null;
                    InventoryCapabilities.Item[] slots = new InventoryCapabilities.Item[size];
                    for (int i = 0; i < size; i++) {
                        slots[i] = item(container.method_5438(i));
                    }
                    String identity = chestIdentity(container, windowId);
                    return new InventoryCapabilities.Window(
                            InventoryCapabilities.WindowKind.CHEST, identity, windowId,
                            rows, size, title, titleKey, slots);
                }
            }
        }
        if (screen instanceof class_490) {
            class_1723 menu = (class_1723) ((class_490) screen).method_17577();
            if (menu != null) {
                int windowId = menu.field_7763;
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
        class_746 player = game.field_1724;
        class_636 controller = game.field_1761;
        if (player == null || controller == null || write == null) {
            return;
        }
        if (InventoryCapabilities.Write.TAKE.equals(write.action)) {
            class_437 screen = game.field_1755;
            if (!(screen instanceof class_476)) {
                return;
            }
            class_1707 menu = ((class_476) screen).method_17577() instanceof class_1707
                    ? (class_1707) ((class_476) screen).method_17577() : null;
            if (menu == null || menu.method_7629() == null) {
                return;
            }
            if (menu.field_7763 != write.windowId
                    || !chestIdentity(menu.method_7629(), menu.field_7763)
                    .equals(write.identity)) {
                return;
            }
            controller.method_2906(menu.field_7763, write.slot, 0,
                    class_1713.field_7794, player);
        } else if (InventoryCapabilities.Write.CLICK.equals(write.action)) {
            class_437 screen = game.field_1755;
            if (!(screen instanceof class_490)) {
                return;
            }
            class_1723 menu = (class_1723) ((class_490) screen).method_17577();
            if (menu == null || menu.field_7763 != write.windowId
                    || !inventoryIdentity(screen, menu.field_7763).equals(write.identity)) {
                return;
            }
            int menuSlot = write.slot >= 0 && write.slot < 9 ? write.slot + 36 : write.slot;
            controller.method_2906(menu.field_7763, menuSlot, write.button,
                    clickType(write.mode), player);
        } else if (InventoryCapabilities.Write.CLOSE.equals(write.action)) {
            if (!matchesWindow(write)) {
                return;
            }
            player.method_7346();
        }
    }

    private boolean matchesWindow(InventoryCapabilities.Write write) {
        class_437 screen = game.field_1755;
        if (screen instanceof class_476) {
            class_1707 menu = ((class_476) screen).method_17577() instanceof class_1707
                    ? (class_1707) ((class_476) screen).method_17577() : null;
            return menu != null && menu.method_7629() != null
                    && menu.field_7763 == write.windowId
                    && chestIdentity(menu.method_7629(), menu.field_7763)
                    .equals(write.identity);
        }
        if (screen instanceof class_490) {
            class_1723 menu = (class_1723) ((class_490) screen).method_17577();
            return menu != null && menu.field_7763 == write.windowId
                    && inventoryIdentity(screen, menu.field_7763).equals(write.identity);
        }
        return false;
    }

    private static String chestIdentity(class_1263 container, int windowId) {
        return "chest:" + System.identityHashCode(container) + ":" + windowId;
    }

    private static String inventoryIdentity(class_437 screen, int windowId) {
        return "inventory:" + System.identityHashCode(screen) + ":" + windowId;
    }

    private static InventoryCapabilities.Item item(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return InventoryCapabilities.Item.EMPTY;
        }
        int count = stack.method_7947();
        if (count <= 0) {
            return InventoryCapabilities.Item.EMPTY;
        }
        class_1792 item = stack.method_7909();
        String rawName = InventoryCapabilities.normalizeItemName(item.method_7876());
        int maxStack = stack.method_7914();
        int damage = stack.method_7919();
        boolean blockItem = item instanceof class_1747;
        boolean foodItem = stack.method_57826(class_9334.field_50075);
        boolean potionItem = potionItem(item.getClass());
        String display = stack.method_7964().getString();
        return new InventoryCapabilities.Item(false, count, maxStack, damage, rawName,
                rawName, display, blockItem, foodItem, potionItem,
                gearKind(item.getClass()));
    }

    static boolean potionItem(Class<?> itemType) {
        return class_1812.class.isAssignableFrom(itemType);
    }

    static String gearKind(Class<?> itemType) {
        if (class_1738.class.isAssignableFrom(itemType)) {
            return "armor";
        }
        if (class_1829.class.isAssignableFrom(itemType)) {
            return "sword";
        }
        if (class_1810.class.isAssignableFrom(itemType)) {
            return "pickaxe";
        }
        if (class_1743.class.isAssignableFrom(itemType)) {
            return "axe";
        }
        if (class_1821.class.isAssignableFrom(itemType)) {
            return "shovel";
        }
        if (class_1753.class.isAssignableFrom(itemType)) {
            return "bow";
        }
        return "other";
    }

    private static class_1713 clickType(int mode) {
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
}
