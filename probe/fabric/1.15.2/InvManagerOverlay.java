package nocturne;

import java.util.Locale;
import net.minecraft.*;
import nocturne.player.InvManager;

// Fabric 1.15.2 InvManager 宿主适配；纯逻辑在 nocturne.player.InvManager。
// Fabric 1.15.2 InvManager host adapter; pure logic lives in nocturne.player.InvManager.
final class InvManagerOverlay {
    private final Settings settings;
    private final InvManager model = new InvManager(new InvManager.Config());
    private InvManager.Plan plan;
    private int moveIndex;
    private long nextActionAt;
    private long nextCheckAt;
    private class_437 lastScreen;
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

    void tick(class_310 game) {
        class_437 screen = game.field_1755;
        class_746 currentPlayer = game.field_1724;
        boolean single = currentPlayer != null && game.method_1542();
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
        class_746 player = game.field_1724;
        class_636 controller = game.field_1761;
        if (!(screen instanceof class_490) || player == null || controller == null) {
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
        class_1723 menu = (class_1723) ((class_490) screen).method_17577();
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
                controller.method_2906(menu.field_7763, click.slot, click.button,
                        clickType(click.mode), player);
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

    private static class_1713 clickType(int mode) {
        // 1.15.2 SlotActionType: PICKUP=0, QUICK_MOVE=1, SWAP=2, CLONE=3, THROW=4,
        // QUICK_CRAFT=5, PICKUP_ALL=6（class_1713 字段，javap 核对）。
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

    private InvManager.Stack[] snapshot(class_1723 menu) {
        InvManager.Stack[] slots = new InvManager.Stack[36];
        for (int p = 0; p < 36; p++) {
            // 1.15.2 InventoryMenu: 9..35 主背包，36..44 热键栏，45 副手；纯模型按 0..8 热键栏、9..35 主背包排列。
            // 1.15.2 InventoryMenu: 9..35 main inventory, 36..44 hotbar, 45 offhand; model uses 0..8 hotbar, 9..35 main.
            int menuSlot = p < 9 ? p + 36 : p;
            class_1735 slot = menu.method_7611(menuSlot);
            class_1799 stack = slot == null ? null : slot.method_7677();
            if (stack == null || stack.method_7960() || stack.method_7947() <= 0) {
                slots[p] = InvManager.Stack.empty();
                continue;
            }
            class_1792 item = stack.method_7909();
            String name = normalize(item.method_7876());
            int damage = stack.method_7919();
            slots[p] = new InvManager.Stack(name + ":" + damage, stack.method_7947(),
                    stack.method_7914(), category(item, name));
        }
        return slots;
    }

    private void logSnapshot(String prefix, class_1723 menu) {
        InvManager.Stack[] slots = snapshot(menu);
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i].isEmpty()) {
                log(prefix + " slot=" + i + " item=" + slots[i].key
                        + " count=" + slots[i].count);
            }
        }
    }

    private int inventoryCount(class_746 player) {
        class_1661 inventory = player.field_7514;
        int total = 0;
        for (int i = 0; i < 36; i++) {
            class_1799 stack = inventory.method_5438(i);
            if (stack != null && !stack.method_7960()) {
                total += stack.method_7947();
            }
        }
        return total;
    }

    private static int category(class_1792 item, String name) {
        if (name.endsWith("helmet") || name.endsWith("chestplate")
                || name.endsWith("leggings") || name.endsWith("boots")
                || name.endsWith("sword") || name.endsWith("pickaxe")
                || name.endsWith("axe") || name.endsWith("shovel")
                || "bow".equals(name)) {
            return 0;
        }
        if (food(name)) {
            return 1;
        }
        if (item instanceof class_1747) {
            return 2;
        }
        if (name.contains("potion")) {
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
