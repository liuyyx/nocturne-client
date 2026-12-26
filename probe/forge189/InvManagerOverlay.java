package nocturne;

import nocturne.player.InvManager;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

// P11.5 InvManager Forge 1.8.9 宿主:只在玩家背包界面按模型计划逐击整理主背包。
// P11.5 InvManager Forge 1.8.9 host: only sorts the main inventory while GuiInventory is open.
public final class InvManagerOverlay {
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
    private final Field inventorySlotsField;
    private final Field windowIdField;
    private final Method getItem;
    private final Method getMaxStackSize;
    private final Method getUnlocalizedName;
    private final Method windowClick;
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
    private final InvManager model = new InvManager(new InvManager.Config());
    private InvManager.Plan plan;
    private int moveIndex;
    private long nextActionAt;
    private long nextCheckAt;
    private Object lastScreen;
    private boolean wasOpen;
    private boolean cleanLogged;
    private boolean enabled = true;
    private boolean keyHeld;
    private String runtimeState;

    public InvManagerOverlay(Object game, Field playerField, Field screenField, Settings settings, Method local)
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
        this.guiInventoryClass = Class.forName("net.minecraft.client.gui.inventory.GuiInventory");
        Class<?> guiContainerClass = Class.forName("net.minecraft.client.gui.inventory.GuiContainer");
        this.inventorySlotsField = field(guiContainerClass, "field_147002_h");
        Class<?> containerClass = Class.forName("net.minecraft.inventory.Container");
        this.windowIdField = field(containerClass, "field_75152_c");
        Class<?> controllerClass = Class.forName("net.minecraft.client.multiplayer.PlayerControllerMP");
        this.windowClick = controllerClass.getMethod("func_78753_a", int.class, int.class,
                int.class, int.class, playerClass);
        this.itemArmorClass = Class.forName("net.minecraft.item.ItemArmor");
        this.itemSwordClass = Class.forName("net.minecraft.item.ItemSword");
        this.itemPickaxeClass = Class.forName("net.minecraft.item.ItemPickaxe");
        this.itemAxeClass = Class.forName("net.minecraft.item.ItemAxe");
        this.itemSpadeClass = Class.forName("net.minecraft.item.ItemSpade");
        this.itemBowClass = Class.forName("net.minecraft.item.ItemBow");
        this.itemFoodClass = Class.forName("net.minecraft.item.ItemFood");
        this.itemPotionClass = Class.forName("net.minecraft.item.ItemPotion");
        this.itemBlockClass = Class.forName("net.minecraft.item.ItemBlock");
        this.enabled = settings == null ? true : settings.flag("invManager", false);
        syncConfig();
    }

    private void syncConfig() {
        if (settings == null) {
            return;
        }
        int delay = settings.number("invManagerDelay", model.config().minDelayMs);
        model.config().minDelayMs = delay;
        model.config().maxDelayMs = delay;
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
        settings.runtime("invManager", token);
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
            plan = null;
            wasOpen = false;
            lastScreen = null;
            reportRuntime(null);
            return;
        }
        if (settings != null) {
            boolean next = settings.flag("invManager", false);
            if (next != enabled) {
                enabled = next;
                plan = null;
                log("invmanager enabled=" + enabled);
            }
            syncConfig();
        } else {
            boolean down = Keyboard.isKeyDown(Keyboard.KEY_M);
            if (screen == null && down && !keyHeld) {
                enabled = !enabled;
                plan = null;
                log("invmanager enabled=" + enabled);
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
        if (!guiInventoryClass.isInstance(screen) || player == null || controller == null) {
            if (wasOpen) {
                log("invmanager stop reason=screen_closed moves=" + moveIndex);
                wasOpen = false;
                plan = null;
            }
            lastScreen = null;
            return;
        }
        if (!enabled) {
            if (wasOpen) {
                log("invmanager stop reason=disabled");
                wasOpen = false;
                plan = null;
            }
            lastScreen = null;
            return;
        }
        reportRuntime("active");

        long now = System.currentTimeMillis();
        if (screen != lastScreen) {
            lastScreen = screen;
            wasOpen = true;
            cleanLogged = false;
            plan = null;
            moveIndex = 0;
            nextActionAt = now + InvManager.delayFor(model.config(), 0);
            nextCheckAt = nextActionAt;
            log("invmanager menu open invCount=" + inventoryCount(player));
            logSnapshot("invmanager before", player);
        }

        Object container = inventorySlotsField.get(screen);
        int windowId = windowIdField.getInt(container);
        if (plan != null) {
            if (now < nextActionAt) {
                return;
            }
            if (moveIndex >= plan.moves.size()) {
                plan = null;
                nextCheckAt = now + InvManager.delayFor(model.config(), 0);
                return;
            }
            InvManager.Move move = plan.moves.get(moveIndex);
            StringBuilder slots = new StringBuilder();
            for (InvManager.Click click : move.clicks) {
                windowClick.invoke(controller, windowId, click.slot, click.button, click.mode, player);
                if (slots.length() > 0) {
                    slots.append(",");
                }
                slots.append(click.slot);
            }
            moveIndex++;
            log("invmanager move index=" + moveIndex + "/" + plan.moves.size()
                    + " clicks=" + move.clicks.size() + " slots=" + slots);
            nextActionAt = now + InvManager.delayFor(model.config(), 0);
            if (moveIndex >= plan.moves.size()) {
                log("invmanager sorted moves=" + moveIndex + " clicks=" + plan.clicks.size()
                        + " invCount=" + inventoryCount(player));
                plan = null;
                nextCheckAt = now + InvManager.delayFor(model.config(), 0);
            }
            return;
        }
        if (now < nextCheckAt) {
            return;
        }
        InvManager.Plan candidate = model.plan(snapshot(player));
        if (candidate.clicks.isEmpty()) {
            if (!cleanLogged) {
                cleanLogged = true;
                log("invmanager clean invCount=" + inventoryCount(player));
                logSnapshot("invmanager after", player);
            }
            nextCheckAt = now + 500;
            return;
        }
        plan = candidate;
        moveIndex = 0;
        nextActionAt = now + InvManager.delayFor(model.config(), 0);
        nextCheckAt = nextActionAt;
        log("invmanager plan moves=" + plan.moves.size() + " clicks=" + plan.clicks.size()
                + " invCount=" + inventoryCount(player));
    }

    private InvManager.Stack[] snapshot(Object player) throws ReflectiveOperationException {
        Object inventory = inventoryField.get(player);
        Object[] main = (Object[]) mainInventoryField.get(inventory);
        InvManager.Stack[] slots = new InvManager.Stack[36];
        for (int i = 0; i < 36; i++) {
            Object stack = main[i];
            if (stack == null || stackSizeField.getInt(stack) <= 0) {
                slots[i] = InvManager.Stack.empty();
                continue;
            }
            Object item = getItem.invoke(stack);
            String name = normalize((String) getUnlocalizedName.invoke(item));
            int damage = itemDamageField.getInt(stack);
            int maxStack = (Integer) getMaxStackSize.invoke(stack);
            slots[i] = new InvManager.Stack(name + ":" + damage, stackSizeField.getInt(stack),
                    maxStack, category(item));
        }
        return slots;
    }

    private void logSnapshot(String prefix, Object player) throws ReflectiveOperationException {
        InvManager.Stack[] slots = snapshot(player);
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i].isEmpty()) {
                log(prefix + " slot=" + i + " item=" + slots[i].key + " count=" + slots[i].count);
            }
        }
    }

    private int inventoryCount(Object player) throws ReflectiveOperationException {
        Object inventory = inventoryField.get(player);
        Object[] main = (Object[]) mainInventoryField.get(inventory);
        int total = 0;
        for (Object stack : main) {
            if (stack != null) {
                total += stackSizeField.getInt(stack);
            }
        }
        return total;
    }

    private int category(Object item) {
        if (itemArmorClass.isInstance(item) || itemSwordClass.isInstance(item)
                || itemPickaxeClass.isInstance(item) || itemAxeClass.isInstance(item)
                || itemSpadeClass.isInstance(item) || itemBowClass.isInstance(item)) {
            return 0;
        }
        if (itemFoodClass.isInstance(item)) {
            return 1;
        }
        if (itemBlockClass.isInstance(item)) {
            return 2;
        }
        if (itemPotionClass.isInstance(item)) {
            return 3;
        }
        return 4;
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
