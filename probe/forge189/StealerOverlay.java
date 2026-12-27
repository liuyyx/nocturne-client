package nocturne;

import nocturne.player.Stealer;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// P11.4 Stealer Forge 1.8.9 宿主:只在打开的箱子界面内按模型节流取物并自动关闭。
// P11.4 Stealer Forge 1.8.9 host: only takes from an open chest screen, paced by the pure model.
public final class StealerOverlay {
    private final Object game;
    private final Field playerField;
    private final Field screenField;
    private final Settings settings;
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
    private final Class<?> translationChatClass;
    private final Method getTranslationKey;
    private final Method translateToLocal;
    private final Method windowClick;
    private final Method closeScreen;
    private final Class<?> guiChestClass;
    private final Class<?> itemArmorClass;
    private final Class<?> itemSwordClass;
    private final Class<?> itemPickaxeClass;
    private final Class<?> itemAxeClass;
    private final Class<?> itemSpadeClass;
    private final Class<?> itemBowClass;
    private final Class<?> itemFoodClass;
    private final Class<?> itemPotionClass;
    private final Class<?> itemBlockClass;
    private final Stealer model = new Stealer(new Stealer.Config());
    private boolean enabled = true;
    private boolean keyHeld;
    private boolean wasOpen;
    private String runtimeState;
    private int lastMenuKey = -1;
    private Object lastLower;
    private int lastSize;

    public StealerOverlay(Object game, Field playerField, Field screenField, Settings settings, Method local)
            throws ReflectiveOperationException {
        this.game = game;
        this.playerField = playerField;
        this.screenField = screenField;
        this.settings = settings;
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
        this.lowerField = field(guiChestClass, "field_147015_w");
        Class<?> guiContainerClass = Class.forName("net.minecraft.client.gui.inventory.GuiContainer");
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
        this.translationChatClass = Class.forName("net.minecraft.util.ChatComponentTranslation");
        this.getTranslationKey = translationChatClass.getMethod("func_150268_i");
        this.translateToLocal = findTranslateToLocal();
        Class<?> controllerClass = Class.forName("net.minecraft.client.multiplayer.PlayerControllerMP");
        this.windowClick = controllerClass.getMethod("func_78753_a", int.class, int.class,
                int.class, int.class, playerClass);
        Class<?> playerSpClass = Class.forName("net.minecraft.client.entity.EntityPlayerSP");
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
        this.enabled = settings == null ? true : settings.flag("stealer", false);
        syncConfig();
    }

    private void syncConfig() {
        if (settings == null) {
            return;
        }
        model.config().pickEnderChest = settings.flag("stealerEnderChest", model.config().pickEnderChest);
    }

    private static Method findTranslateToLocal() {
        try {
            Class<?> statCollector = Class.forName("net.minecraft.util.StatCollector");
            return statCollector.getMethod("func_74838_a", String.class);
        } catch (ReflectiveOperationException ignored) {
            // 缺少本地化 API 时退回组件 key / 英文显示名兜底。
            // Without the localization API, fall back to component key / English title.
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

    private void log(String message) {
        System.out.println("[Nocturne] " + message);
    }

    private void reportRuntime(String token) {
        if (settings == null) {
            return;
        }
        if (token == null ? runtimeState == null : token.equals(runtimeState)) {
            return;
        }
        runtimeState = token;
        settings.runtime("stealer", token);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) throws ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Object screen = screenField.get(game);
        Object currentPlayer = playerField.get(game);
        boolean single = currentPlayer != null && (Boolean) local.invoke(game);
        if (currentPlayer != null && !single) {
            model.reset();
            reportRuntime(null);
            lastLower = null;
            lastMenuKey = -1;
            wasOpen = false;
            return;
        }
        if (settings != null) {
            boolean next = settings.flag("stealer", false);
            if (next != enabled) {
                enabled = next;
                model.reset();
                log("stealer enabled=" + enabled);
            }
            syncConfig();
        } else {
            boolean down = Keyboard.isKeyDown(Keyboard.KEY_L);
            if (screen == null && down && !keyHeld) {
                enabled = !enabled;
                model.reset();
                log("stealer enabled=" + enabled);
            }
            keyHeld = down;
        }
        if (!enabled || !single) {
            reportRuntime(null);
        } else {
            reportRuntime("idle");
        }

        Object player = playerField.get(game);
        Object controller = controllerField.get(game);
        if (screen == null || !guiChestClass.isInstance(screen) || player == null || controller == null) {
            if (wasOpen && player != null) {
                logStop("screen_closed", player);
            }
            lastLower = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        if (!enabled) {
            if (wasOpen) {
                logStop("disabled", player);
            }
            lastLower = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }

        Object lower = lowerField.get(screen);
        Object container = inventorySlotsField.get(screen);
        int size = (Integer) getSizeInventory.invoke(lower);
        int rows = size / 9;
        Object chat = getDisplayName.invoke(lower);
        String title = (String) getUnformatted.invoke(chat);
        Object rawName = getInventoryName.invoke(lower);
        String titleKey = null;
        if (rawName instanceof String) {
            String candidate = ((String) rawName).trim();
            if (candidate.startsWith("container.") || candidate.startsWith("minecraft:container.")) {
                titleKey = candidate;
            }
        }
        if (titleKey == null && translationChatClass.isInstance(chat)) {
            titleKey = (String) getTranslationKey.invoke(chat);
        }
        String localizedChest = translate("container.chest");
        String localizedLarge = translate("container.chestDouble");
        String localizedEnder = translate("container.enderchest");
        String localizedKey = Stealer.keyForLocalizedTitle(title, rows,
                model.config().pickEnderChest, localizedChest, localizedLarge, localizedEnder);
        String resolvedKey = titleKey != null ? titleKey : localizedKey;
        if (size % 9 != 0 || !Stealer.acceptsTitle(titleKey, title, rows,
                model.config().pickEnderChest, localizedChest, localizedLarge, localizedEnder)) {
            if (wasOpen) {
                logStop("not_chest", player);
            }
            lastLower = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        reportRuntime("active");

        int menuKey = System.identityHashCode(lower);
        if (menuKey != lastMenuKey) {
            lastMenuKey = menuKey;
            lastLower = lower;
            lastSize = size;
            wasOpen = true;
            log("stealer menu open rows=" + rows + " title=" + title
                    + " key=" + (resolvedKey == null ? "?" : resolvedKey)
                    + " chestCount=" + chestCount(lower, size) + " invCount=" + inventoryCount(player));
            logChest(lower, size, "stealer chest");
        }

        List<Stealer.Candidate> candidates = new ArrayList<Stealer.Candidate>();
        for (int i = 0; i < size; i++) {
            Object stack = getStackInSlot.invoke(lower, i);
            if (stack == null) {
                continue;
            }
            int count = stackSizeField.getInt(stack);
            if (count <= 0) {
                continue;
            }
            Object item = getItem.invoke(stack);
            String name = normalize((String) getUnlocalizedName.invoke(item));
            Stealer.Kind kind = kind(item);
            double score = kind == Stealer.Kind.OTHER ? 0.0 : gearScore(name);
            boolean useful = kind != Stealer.Kind.OTHER
                    || itemBlockClass.isInstance(item) || itemFoodClass.isInstance(item)
                    || itemPotionClass.isInstance(item) || specialUseful(name);
            int maxStack = (Integer) getMaxStackSize.invoke(stack);
            boolean room = hasRoom(player, stack);
            candidates.add(new Stealer.Candidate(i, name, count, maxStack, useful, kind, score, room));
        }

        int windowId = windowIdField.getInt(container);
        long now = System.currentTimeMillis();
        Stealer.Decision decision = model.step(now, true, menuKey, true, candidates,
                inventoryBest(player), 0L);
        if (decision.action == Stealer.Action.TAKE) {
            Object stack = getStackInSlot.invoke(lower, decision.slot);
            String name = stack == null ? "?" : normalize((String) getUnlocalizedName.invoke(getItem.invoke(stack)));
            int count = stack == null ? 0 : stackSizeField.getInt(stack);
            windowClick.invoke(controller, windowId, decision.slot, 0, 1, player);
            log("stealer take slot=" + decision.slot + " item=" + name + " count=" + count
                    + " window=" + windowId);
        } else if (decision.action == Stealer.Action.CLOSE) {
            log("stealer close reason=" + decision.reason + " chestCount=" + chestCount(lower, size)
                    + " invCount=" + inventoryCount(player));
            logChest(lower, size, "stealer chest-after");
            closeScreen.invoke(player);
            model.reset();
            wasOpen = false;
            lastLower = null;
            lastMenuKey = -1;
        }
    }

    private void logStop(String reason, Object player) throws ReflectiveOperationException {
        log("stealer stop reason=" + reason
                + " chestCount=" + (lastLower == null ? -1 : chestCount(lastLower, lastSize))
                + " invCount=" + inventoryCount(player));
        if (lastLower != null) {
            logChest(lastLower, lastSize, "stealer chest-after");
        }
        wasOpen = false;
        lastLower = null;
        lastMenuKey = -1;
    }

    private void logChest(Object lower, int size, String prefix) throws ReflectiveOperationException {
        for (int i = 0; i < size; i++) {
            Object stack = getStackInSlot.invoke(lower, i);
            if (stack == null) {
                continue;
            }
            int count = stackSizeField.getInt(stack);
            if (count <= 0) {
                continue;
            }
            String name = normalize((String) getUnlocalizedName.invoke(getItem.invoke(stack)));
            log(prefix + " slot=" + i + " item=" + name + " count=" + count);
        }
    }

    private int chestCount(Object lower, int size) throws ReflectiveOperationException {
        int total = 0;
        for (int i = 0; i < size; i++) {
            Object stack = getStackInSlot.invoke(lower, i);
            if (stack != null) {
                total += stackSizeField.getInt(stack);
            }
        }
        return total;
    }

    private int inventoryCount(Object player) throws ReflectiveOperationException {
        Object inventory = inventoryField.get(player);
        Object[] slots = (Object[]) mainInventoryField.get(inventory);
        int total = 0;
        for (Object stack : slots) {
            if (stack != null) {
                total += stackSizeField.getInt(stack);
            }
        }
        return total;
    }

    private boolean hasRoom(Object player, Object stack) throws ReflectiveOperationException {
        Object inventory = inventoryField.get(player);
        Object[] slots = (Object[]) mainInventoryField.get(inventory);
        Object item = getItem.invoke(stack);
        int damage = itemDamageField.getInt(stack);
        for (Object slot : slots) {
            if (slot == null || stackSizeField.getInt(slot) <= 0) {
                return true;
            }
            if (getItem.invoke(slot) == item && itemDamageField.getInt(slot) == damage) {
                int max = (Integer) getMaxStackSize.invoke(slot);
                if (stackSizeField.getInt(slot) < max) {
                    return true;
                }
            }
        }
        return false;
    }

    private Map<Stealer.Kind, Double> inventoryBest(Object player) throws ReflectiveOperationException {
        Map<Stealer.Kind, Double> best = new EnumMap<Stealer.Kind, Double>(Stealer.Kind.class);
        Object inventory = inventoryField.get(player);
        Object[] slots = (Object[]) mainInventoryField.get(inventory);
        for (Object stack : slots) {
            if (stack == null || stackSizeField.getInt(stack) <= 0) {
                continue;
            }
            Object item = getItem.invoke(stack);
            Stealer.Kind kind = kind(item);
            if (kind == Stealer.Kind.OTHER) {
                continue;
            }
            String name = normalize((String) getUnlocalizedName.invoke(item));
            double score = gearScore(name);
            Double previous = best.get(kind);
            if (previous == null || score > previous) {
                best.put(kind, score);
            }
        }
        return best;
    }

    private Stealer.Kind kind(Object item) {
        if (itemArmorClass.isInstance(item)) {
            return Stealer.Kind.ARMOR;
        }
        if (itemSwordClass.isInstance(item)) {
            return Stealer.Kind.SWORD;
        }
        if (itemPickaxeClass.isInstance(item)) {
            return Stealer.Kind.PICKAXE;
        }
        if (itemAxeClass.isInstance(item)) {
            return Stealer.Kind.AXE;
        }
        if (itemSpadeClass.isInstance(item)) {
            return Stealer.Kind.SHOVEL;
        }
        if (itemBowClass.isInstance(item)) {
            return Stealer.Kind.BOW;
        }
        return Stealer.Kind.OTHER;
    }

    private static double gearScore(String name) {
        if (name.contains("diamond")) {
            return 4.0;
        }
        if (name.contains("iron")) {
            return 3.0;
        }
        if (name.contains("chain") || name.contains("gold") || name.contains("stone")) {
            return 2.0;
        }
        return 1.0;
    }

    private static boolean specialUseful(String name) {
        return "arrow".equals(name) || "enderpearl".equals(name) || "compass".equals(name)
                || "bucket".equals(name) || "bucketwater".equals(name) || "bucketlava".equals(name)
                || "snowball".equals(name) || "egg".equals(name) || "fishingrod".equals(name);
    }

    private static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String name = raw.toLowerCase(java.util.Locale.ROOT);
        if (name.startsWith("item.")) {
            name = name.substring(5);
        } else if (name.startsWith("tile.")) {
            name = name.substring(5);
        }
        int colon = name.indexOf(':');
        if (colon >= 0) {
            name = name.substring(colon + 1);
        }
        return name;
    }
}
