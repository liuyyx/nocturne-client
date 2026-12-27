package nocturne;

import nocturne.player.Stealer;
import org.lwjgl.opengl.Display;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Forge 1.8.9 reflection adapter for the shared inventory runtime. */
public final class InventoryBindings implements InventoryCapabilities.Source {
    private static final InventoryCapabilities.Item[] NO_SLOTS =
            new InventoryCapabilities.Item[0];
    private final Object game;
    private final Field worldField;
    private final Field playerField;
    private final Field screenField;
    private final Method local;
    private final Field controllerField;
    private final Field inventoryField;
    private final Field mainInventoryField;
    private final Field stackSizeField;
    private final Field itemDamageField;
    private final Field lowerField;
    private final Field inventorySlotsField;
    private final Field windowIdField;
    private final Method getItem;
    private final Method getMaxStackSize;
    private final Method getUnlocalizedName;
    private final Method getStackInSlot;
    private final Method getSizeInventory;
    private final Method getInventoryName;
    private final Method getDisplayName;
    private final Method getUnformatted;
    private final Method getTranslationKey;
    private final Method translateToLocal;
    private final Method windowClick;
    private final Method closeScreen;
    private final Class<?> translationChatClass;
    private final Class<?> guiChestClass;
    private final Class<?> guiInventoryClass;
    private final Class<?> itemArmorClass;
    private final Class<?> itemSwordClass;
    private final Class<?> itemPickaxeClass;
    private final Class<?> itemAxeClass;
    private final Class<?> itemSpadeClass;
    private final Class<?> itemBowClass;
    private final Class<?> itemFoodClass;
    private final Class<?> itemPotionClass;
    private final Class<?> itemBlockClass;

    public InventoryBindings(Object game, Field worldField, Field playerField,
            Field screenField, Method local) throws ReflectiveOperationException {
        this.game = game;
        this.worldField = worldField;
        this.playerField = playerField;
        this.screenField = screenField;
        this.local = local;
        Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
        this.controllerField = minecraft.getField("field_71442_b");
        Class<?> playerClass = Class.forName("net.minecraft.entity.player.EntityPlayer");
        this.inventoryField = playerClass.getField("field_71071_by");
        Class<?> inventoryClass = Class.forName("net.minecraft.entity.player.InventoryPlayer");
        this.mainInventoryField = inventoryClass.getField("field_70462_a");
        Class<?> stackClass = Class.forName("net.minecraft.item.ItemStack");
        this.stackSizeField = stackClass.getField("field_77994_a");
        this.itemDamageField = field(stackClass, "field_77991_e");
        Class<?> itemClass = Class.forName("net.minecraft.item.Item");
        this.getItem = stackClass.getMethod("func_77973_b");
        this.getMaxStackSize = stackClass.getMethod("func_77976_d");
        this.getUnlocalizedName = itemClass.getMethod("func_77658_a");
        this.guiChestClass = Class.forName("net.minecraft.client.gui.inventory.GuiChest");
        this.guiInventoryClass = Class.forName("net.minecraft.client.gui.inventory.GuiInventory");
        this.lowerField = field(guiChestClass, "field_147015_w");
        Class<?> guiContainerClass =
                Class.forName("net.minecraft.client.gui.inventory.GuiContainer");
        this.inventorySlotsField = field(guiContainerClass, "field_147002_h");
        Class<?> containerClass = Class.forName("net.minecraft.inventory.Container");
        this.windowIdField = field(containerClass, "field_75152_c");
        Class<?> inventoryInterface = Class.forName("net.minecraft.inventory.IInventory");
        this.getStackInSlot = inventoryInterface.getMethod("func_70301_a", int.class);
        this.getSizeInventory = inventoryInterface.getMethod("func_70302_i_");
        this.getInventoryName = inventoryInterface.getMethod("func_70005_c_");
        this.getDisplayName = inventoryInterface.getMethod("func_145748_c_");
        Class<?> chatClass = Class.forName("net.minecraft.util.IChatComponent");
        this.getUnformatted = chatClass.getMethod("func_150260_c");
        this.translationChatClass =
                Class.forName("net.minecraft.util.ChatComponentTranslation");
        this.getTranslationKey = translationChatClass.getMethod("func_150268_i");
        this.translateToLocal = findTranslateToLocal();
        Class<?> controllerClass =
                Class.forName("net.minecraft.client.multiplayer.PlayerControllerMP");
        this.windowClick = controllerClass.getMethod("func_78753_a", int.class, int.class,
                int.class, int.class, playerClass);
        Class<?> playerSpClass =
                Class.forName("net.minecraft.client.entity.EntityPlayerSP");
        this.closeScreen = playerSpClass.getMethod("func_71053_j");
        this.itemArmorClass = Class.forName("net.minecraft.item.ItemArmor");
        this.itemSwordClass = Class.forName("net.minecraft.item.ItemSword");
        this.itemPickaxeClass = Class.forName("net.minecraft.item.ItemPickaxe");
        this.itemAxeClass = Class.forName("net.minecraft.item.ItemAxe");
        this.itemSpadeClass = Class.forName("net.minecraft.item.ItemSpade");
        this.itemBowClass = Class.forName("net.minecraft.item.ItemBow");
        this.itemFoodClass = Class.forName("net.minecraft.item.ItemFood");
        this.itemPotionClass = Class.forName("net.minecraft.item.ItemPotion");
        this.itemBlockClass = Class.forName("net.minecraft.item.ItemBlock");
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                Field result = current.getDeclaredField(name);
                result.setAccessible(true);
                return result;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    private static Method findTranslateToLocal() {
        try {
            Class<?> statCollector = Class.forName("net.minecraft.util.StatCollector");
            return statCollector.getMethod("func_74838_a", String.class);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private String translate(String key) {
        if (translateToLocal == null) {
            return null;
        }
        try {
            return (String) translateToLocal.invoke(null, key);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    @Override
    public InventoryCapabilities.Observation observe() {
        try {
            return observeLive();
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("inventory observe failed", error);
        }
    }

    private InventoryCapabilities.Observation observeLive()
            throws ReflectiveOperationException {
        Object player = playerField.get(game);
        Object world = worldField.get(game);
        boolean playerPresent = player != null;
        boolean inWorld = playerPresent && world != null;
        boolean singleplayer = inWorld && Boolean.TRUE.equals(local.invoke(game));
        boolean focused = Display.isActive();
        long worldToken = world == null ? 0L : System.identityHashCode(world);
        String worldId = world == null ? "" : "w" + worldToken;
        InventoryCapabilities.Item[] playerSlots = player == null
                ? InventoryCapabilities.emptyPlayerSlots() : readPlayerSlots(player);
        Object screen = screenField.get(game);
        InventoryCapabilities.Window window = screen == null ? null
                : readWindow(screen, playerSlots);
        return new InventoryCapabilities.Observation(playerPresent, inWorld, singleplayer,
                focused, worldToken, worldId, window, playerSlots);
    }

    private InventoryCapabilities.Item[] readPlayerSlots(Object player)
            throws ReflectiveOperationException {
        Object inventory = inventoryField.get(player);
        Object[] main = inventory == null ? null
                : (Object[]) mainInventoryField.get(inventory);
        InventoryCapabilities.Item[] slots =
                new InventoryCapabilities.Item[InventoryCapabilities.Observation.PLAYER_SLOTS];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = item(main != null && i < main.length ? main[i] : null);
        }
        return slots;
    }

    private InventoryCapabilities.Window readWindow(Object screen,
            InventoryCapabilities.Item[] playerSlots) throws ReflectiveOperationException {
        if (guiChestClass.isInstance(screen)) {
            Object lower = lowerField.get(screen);
            Object container = inventorySlotsField.get(screen);
            if (lower == null || container == null) {
                return new InventoryCapabilities.Window(
                        InventoryCapabilities.WindowKind.OTHER,
                        "screen:" + System.identityHashCode(screen), -1, 0, 0, "", null,
                        NO_SLOTS);
            }
            int size = (Integer) getSizeInventory.invoke(lower);
            int rows = size / 9;
            int windowId = windowIdField.getInt(container);
            Object chat = getDisplayName.invoke(lower);
            String title = chat == null ? "" : String.valueOf(getUnformatted.invoke(chat));
            Object rawName = getInventoryName.invoke(lower);
            String titleKey = null;
            if (rawName instanceof String) {
                String candidate = ((String) rawName).trim();
                if (candidate.startsWith("container.")
                        || candidate.startsWith("minecraft:container.")) {
                    titleKey = candidate;
                }
            }
            if (titleKey == null && chat != null && translationChatClass.isInstance(chat)) {
                titleKey = (String) getTranslationKey.invoke(chat);
            }
            if (titleKey == null) {
                String localizedChest = translate("container.chest");
                String localizedLarge = translate("container.chestDouble");
                String localizedEnder = translate("container.enderchest");
                titleKey = Stealer.keyForLocalizedTitle(title, rows, true,
                        localizedChest, localizedLarge, localizedEnder);
            }
            InventoryCapabilities.Item[] slots = new InventoryCapabilities.Item[size];
            for (int i = 0; i < size; i++) {
                slots[i] = item(getStackInSlot.invoke(lower, i));
            }
            String identity = "chest:" + System.identityHashCode(lower) + ":" + windowId;
            return new InventoryCapabilities.Window(
                    InventoryCapabilities.WindowKind.CHEST, identity, windowId, rows,
                    size, title, titleKey, slots);
        }
        if (guiInventoryClass.isInstance(screen)) {
            Object container = inventorySlotsField.get(screen);
            if (container == null) {
                return new InventoryCapabilities.Window(
                        InventoryCapabilities.WindowKind.OTHER,
                        "screen:" + System.identityHashCode(screen), -1, 0, 0, "", null,
                        NO_SLOTS);
            }
            int windowId = windowIdField.getInt(container);
            String identity = "inventory:" + System.identityHashCode(screen) + ":" + windowId;
            return new InventoryCapabilities.Window(
                    InventoryCapabilities.WindowKind.INVENTORY, identity, windowId, 4,
                    playerSlots.length, "", null, playerSlots);
        }
        return new InventoryCapabilities.Window(InventoryCapabilities.WindowKind.OTHER,
                "screen:" + System.identityHashCode(screen), -1, 0, 0, "", null, NO_SLOTS);
    }

    private InventoryCapabilities.Item item(Object stack) throws ReflectiveOperationException {
        if (stack == null) {
            return InventoryCapabilities.Item.EMPTY;
        }
        int count = stackSizeField.getInt(stack);
        if (count <= 0) {
            return InventoryCapabilities.Item.EMPTY;
        }
        Object item = getItem.invoke(stack);
        if (item == null) {
            return InventoryCapabilities.Item.EMPTY;
        }
        String rawName = (String) getUnlocalizedName.invoke(item);
        if (rawName == null) {
            rawName = "";
        }
        rawName = InventoryCapabilities.normalizeItemName(rawName);
        int maxStack = (Integer) getMaxStackSize.invoke(stack);
        int damage = itemDamageField.getInt(stack);
        boolean blockItem = itemBlockClass.isInstance(item);
        boolean foodItem = itemFoodClass.isInstance(item);
        boolean potionItem = itemPotionClass.isInstance(item);
        String gearKind = "other";
        if (itemArmorClass.isInstance(item)) {
            gearKind = "armor";
        } else if (itemSwordClass.isInstance(item)) {
            gearKind = "sword";
        } else if (itemPickaxeClass.isInstance(item)) {
            gearKind = "pickaxe";
        } else if (itemAxeClass.isInstance(item)) {
            gearKind = "axe";
        } else if (itemSpadeClass.isInstance(item)) {
            gearKind = "shovel";
        } else if (itemBowClass.isInstance(item)) {
            gearKind = "bow";
        }
        String display = "i" + System.identityHashCode(stack);
        return new InventoryCapabilities.Item(false, count, maxStack, damage, rawName,
                rawName, display, blockItem, foodItem, potionItem, gearKind);
    }

    private String liveIdentity(Object screen) throws ReflectiveOperationException {
        if (screen == null) {
            return null;
        }
        if (guiChestClass.isInstance(screen)) {
            Object lower = lowerField.get(screen);
            Object container = inventorySlotsField.get(screen);
            if (lower == null || container == null) {
                return null;
            }
            int windowId = windowIdField.getInt(container);
            return "chest:" + System.identityHashCode(lower) + ":" + windowId;
        }
        if (guiInventoryClass.isInstance(screen)) {
            Object container = inventorySlotsField.get(screen);
            if (container == null) {
                return null;
            }
            int windowId = windowIdField.getInt(container);
            return "inventory:" + System.identityHashCode(screen) + ":" + windowId;
        }
        return null;
    }

    @Override
    public void execute(InventoryCapabilities.Write write) {
        try {
            executeLive(write);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("inventory write failed", error);
        }
    }

    private void executeLive(InventoryCapabilities.Write write)
            throws ReflectiveOperationException {
        if (write == null) {
            return;
        }
        Object player = playerField.get(game);
        Object controller = controllerField.get(game);
        Object screen = screenField.get(game);
        if (player == null || controller == null || screen == null) {
            return;
        }
        String live = liveIdentity(screen);
        if (live == null || !live.equals(write.identity)) {
            return;
        }
        Object container = inventorySlotsField.get(screen);
        if (container == null || windowIdField.getInt(container) != write.windowId) {
            return;
        }
        if (InventoryCapabilities.Write.TAKE.equals(write.action)) {
            if (!guiChestClass.isInstance(screen)) {
                return;
            }
            windowClick.invoke(controller, write.windowId, write.slot, 0, 1, player);
        } else if (InventoryCapabilities.Write.CLICK.equals(write.action)) {
            if (!guiInventoryClass.isInstance(screen)) {
                return;
            }
            int menuSlot = write.slot >= 0 && write.slot < 9
                    ? write.slot + 36 : write.slot;
            windowClick.invoke(controller, write.windowId, menuSlot, write.button,
                    write.mode, player);
        } else if (InventoryCapabilities.Write.CLOSE.equals(write.action)) {
            closeScreen.invoke(player);
        }
    }
}
