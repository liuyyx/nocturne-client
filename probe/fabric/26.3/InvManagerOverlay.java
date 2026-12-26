package nocturne;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import nocturne.player.InvManager;

// Fabric 26.3 InvManager 宿主适配；纯逻辑在 nocturne.player.InvManager。
// Fabric 26.3 InvManager host adapter; pure logic lives in nocturne.player.InvManager.
final class InvManagerOverlay {
    private final Settings settings;
    private final InvManager model = new InvManager(new InvManager.Config());
    private InvManager.Plan plan;
    private int moveIndex;
    private long nextActionAt;
    private long nextCheckAt;
    private Screen lastScreen;
    private boolean wasOpen;
    private boolean cleanLogged;
    private boolean enabled;
    private String runtimeState;

    InvManagerOverlay(Settings settings) {
        this.settings = settings;
        this.enabled = settings.flag("invManager", false);
        syncConfig();
    }

    private void syncConfig() {
        int delay = settings.number("invManagerDelay", model.config().minDelayMs);
        model.config().minDelayMs = delay;
        model.config().maxDelayMs = delay;
    }

    private void log(String message) {
        System.out.println("[Nocturne] " + message);
    }

    private void reportRuntime(String token) {
        if (token == null ? runtimeState == null : token.equals(runtimeState)) {
            return;
        }
        runtimeState = token;
        settings.runtime("invManager", token);
    }

    void tick(Minecraft game) {
        Screen screen = game.gui.screen();
        LocalPlayer currentPlayer = game.player;
        boolean single = currentPlayer != null && game.hasSingleplayerServer();
        if (currentPlayer != null && !single) {
            plan = null;
            wasOpen = false;
            lastScreen = null;
            reportRuntime(null);
            return;
        }
        boolean next = settings.flag("invManager", false);
        if (next != enabled) {
            enabled = next;
            plan = null;
            log("invmanager enabled=" + enabled);
        }
        syncConfig();
        if (!enabled || !single) {
            reportRuntime(null);
        } else {
            reportRuntime("idle");
        }
        LocalPlayer player = game.player;
        if (!(screen instanceof InventoryScreen) || player == null || game.gameMode == null) {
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
        InventoryMenu menu = (InventoryMenu) ((InventoryScreen) screen).getMenu();
        if (menu == null) {
            return;
        }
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
            logSnapshot("invmanager before", menu);
        }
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
                game.gameMode.handleContainerInput(menu.containerId, click.slot, click.button,
                        containerInput(click.mode), player);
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
        InvManager.Plan candidate = model.plan(snapshot(menu));
        if (candidate.clicks.isEmpty()) {
            if (!cleanLogged) {
                cleanLogged = true;
                log("invmanager clean invCount=" + inventoryCount(player));
                logSnapshot("invmanager after", menu);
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

    private InvManager.Stack[] snapshot(InventoryMenu menu) {
        InvManager.Stack[] slots = new InvManager.Stack[36];
        for (int p = 0; p < 36; p++) {
            // InventoryMenu: 9..35 主背包，36..44 热键栏；纯模型按 0..8 热键栏、9..35 主背包排列。
            // InventoryMenu: 9..35 main inventory, 36..44 hotbar; model uses 0..8 hotbar, 9..35 main.
            int menuSlot = p < 9 ? p + 36 : p;
            Slot slot = menu.getSlot(menuSlot);
            ItemStack stack = slot == null ? null : slot.getItem();
            if (stack == null || stack.isEmpty() || stack.getCount() <= 0) {
                slots[p] = InvManager.Stack.empty();
                continue;
            }
            Item item = stack.getItem();
            String name = normalize(item.getDescriptionId());
            int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
            slots[p] = new InvManager.Stack(name + ":" + damage, stack.getCount(),
                    maxStack(stack), category(item, name));
        }
        return slots;
    }

    private void logSnapshot(String prefix, InventoryMenu menu) {
        InvManager.Stack[] slots = snapshot(menu);
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i].isEmpty()) {
                log(prefix + " slot=" + i + " item=" + slots[i].key
                        + " count=" + slots[i].count);
            }
        }
    }

    private int inventoryCount(LocalPlayer player) {
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && !stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int maxStack(ItemStack stack) {
        return stack.getOrDefault(DataComponents.MAX_STACK_SIZE,
                stack.getItem().getDefaultMaxStackSize());
    }

    private static int category(Item item, String name) {
        if (name.endsWith("helmet") || name.endsWith("chestplate")
                || name.endsWith("leggings") || name.endsWith("boots")
                || name.endsWith("sword") || name.endsWith("pickaxe")
                || name.endsWith("axe") || name.endsWith("shovel")
                || item instanceof BowItem || "bow".equals(name)) {
            return 0;
        }
        if (food(name)) {
            return 1;
        }
        if (item instanceof BlockItem) {
            return 2;
        }
        if (item instanceof PotionItem || name.contains("potion")) {
            return 3;
        }
        return 4;
    }

    private static boolean food(String name) {
        return name.endsWith("_apple") || "apple".equals(name)
                || "bread".equals(name) || name.contains("cooked_")
                || name.contains("stew") || name.contains("carrot")
                || name.contains("beef") || name.contains("pork")
                || name.contains("chicken") || name.contains("mutton")
                || name.contains("rabbit") || name.contains("fish")
                || "cookie".equals(name) || name.contains("melon")
                || name.contains("berries") || "chorus_fruit".equals(name)
                || "honey_bottle".equals(name) || "golden_apple".equals(name);
    }

    private static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String name = raw.toLowerCase(Locale.ROOT);
        if (name.startsWith("item.")) {
            name = name.substring(5);
        } else if (name.startsWith("block.")) {
            name = name.substring(6);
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
