package nocturne;

import java.util.Locale;
import nocturne.player.InvManager;

/** Shared InvManager presenter; depends only on InvManagerCapabilities and the pure model. */
public final class InvManagerPresenter {
    private final InvManagerCapabilities.SettingsView settings;
    private final InvManagerCapabilities.PlayerView player;
    private final InvManagerCapabilities.InventoryView inventory;
    private final InvManagerCapabilities.ScreenView screen;
    private final InvManagerCapabilities.WorldView world;
    private final InvManagerCapabilities.RuntimeReporter runtime;
    private final InvManagerCapabilities.Log log;
    private final InvManager model = new InvManager(new InvManager.Config());
    private InvManager.Plan plan;
    private int moveIndex;
    private long nextActionAt;
    private long nextCheckAt;
    private Object lastScreen;
    private boolean wasOpen;
    private boolean cleanLogged;
    private boolean enabled;
    private String runtimeState;

    public InvManagerPresenter(InvManagerCapabilities.Context context) {
        this.settings = context.settings();
        this.player = context.player();
        this.inventory = context.inventory();
        this.screen = context.screen();
        this.world = context.world();
        this.runtime = context.runtime();
        this.log = context.log();
        this.enabled = settings.flag("invManager", false);
        syncConfig();
    }

    private void syncConfig() {
        int delay = settings.number("invManagerDelay", model.config().minDelayMs);
        model.config().minDelayMs = delay;
        model.config().maxDelayMs = delay;
    }

    private void log(String message) {
        log.info("[Nocturne] " + message);
    }

    private void reportRuntime(String token) {
        if (token == null ? runtimeState == null : token.equals(runtimeState)) {
            return;
        }
        runtimeState = token;
        runtime.runtime("invManager", token);
    }

    public void tick() {
        boolean playerPresent = player.present();
        boolean single = playerPresent && world.singleplayer();
        if (playerPresent && !single) {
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
        if (!screen.inventoryScreen() || !playerPresent || !screen.controllerAvailable()) {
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
        InvManagerCapabilities.MenuView menu = screen.menu();
        if (menu == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Object screenObject = screen.screenObject();
        if (screenObject != lastScreen) {
            lastScreen = screenObject;
            wasOpen = true;
            cleanLogged = false;
            plan = null;
            moveIndex = 0;
            nextActionAt = now + InvManager.delayFor(model.config(), 0);
            nextCheckAt = nextActionAt;
            log("invmanager menu open invCount=" + inventory.count());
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
                menu.click(click.slot, click.button, click.mode);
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
                        + " invCount=" + inventory.count());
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
                log("invmanager clean invCount=" + inventory.count());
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
                + " invCount=" + inventory.count());
    }

    private InvManager.Stack[] snapshot(InvManagerCapabilities.MenuView menu) {
        InvManager.Stack[] slots = new InvManager.Stack[36];
        for (int p = 0; p < 36; p++) {
            int menuSlot = p < 9 ? p + 36 : p;
            InvManagerCapabilities.SlotView stack = menu.slot(menuSlot);
            if (stack == null || stack.empty || stack.count <= 0) {
                slots[p] = InvManager.Stack.empty();
                continue;
            }
            String name = normalize(stack.rawName);
            slots[p] = new InvManager.Stack(name + ":" + stack.damage, stack.count,
                    stack.maxStack, category(stack.blockItem, name));
        }
        return slots;
    }

    private void logSnapshot(String prefix, InvManagerCapabilities.MenuView menu) {
        InvManager.Stack[] slots = snapshot(menu);
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i].isEmpty()) {
                log(prefix + " slot=" + i + " item=" + slots[i].key
                        + " count=" + slots[i].count);
            }
        }
    }

    private static int category(boolean blockItem, String name) {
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
        if (blockItem) {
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
