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
    private final InvManagerCapabilities.RuntimeBridge bridge;
    private final InvManager model = new InvManager(new InvManager.Config());
    private InvManager.Plan plan;
    private int moveIndex;
    private long nextActionAt;
    private long nextCheckAt;
    private Object lastScreen;
    private long openedGeneration = Long.MIN_VALUE;
    private long planGeneration;
    private boolean wasOpen;
    private boolean cleanLogged;
    private boolean enabled;
    private String runtimeState;

    public InvManagerPresenter(InvManagerCapabilities.Context context) {
        this(context, null);
    }

    public InvManagerPresenter(InvManagerCapabilities.Context context,
            InvManagerCapabilities.RuntimeBridge bridge) {
        this.settings = context.settings();
        this.player = context.player();
        this.inventory = context.inventory();
        this.screen = context.screen();
        this.world = context.world();
        this.runtime = context.runtime();
        this.log = context.log();
        this.bridge = bridge;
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
        if (bridge != null) {
            runtimeState = token;
            bridge.state(token);
            return;
        }
        if (token == null ? runtimeState == null : token.equals(runtimeState)) {
            return;
        }
        runtimeState = token;
        runtime.runtime("invManager", token);
    }

    /** Clears retained plan/screen state after a runtime fault or denial. */
    public void resetAfterFault() {
        plan = null;
        moveIndex = 0;
        lastScreen = null;
        openedGeneration = Long.MIN_VALUE;
        wasOpen = false;
        cleanLogged = false;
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
            openedGeneration = Long.MIN_VALUE;
            return;
        }
        if (!enabled) {
            if (wasOpen) {
                log("invmanager stop reason=disabled");
                wasOpen = false;
                plan = null;
            }
            lastScreen = null;
            openedGeneration = Long.MIN_VALUE;
            return;
        }
        syncConfig();
        reportRuntime("active");
        InvManagerCapabilities.MenuView menu = screen.menu();
        if (menu == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long generation = bridge != null ? bridge.generation() : 0L;
        boolean opened;
        if (bridge != null) {
            opened = generation != openedGeneration;
            if (opened) {
                openedGeneration = generation;
            }
        } else {
            Object screenObject = screen.screenObject();
            opened = screenObject != lastScreen;
            if (opened) {
                lastScreen = screenObject;
            }
        }
        if (opened) {
            wasOpen = true;
            cleanLogged = false;
            plan = null;
            moveIndex = 0;
            planGeneration = generation;
            nextActionAt = now + InvManager.delayFor(model.config(), 0);
            nextCheckAt = nextActionAt;
            log("invmanager menu open invCount=" + inventory.count());
            logSnapshot("invmanager before", snapshot(menu));
        }
        if (bridge != null && bridge.pendingConfirmation()) {
            return;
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
                boolean accepted = bridge != null
                        ? bridge.click(click.slot, click.button, click.mode, planGeneration,
                                move.expected)
                        : true;
                if (bridge == null) {
                    menu.click(click.slot, click.button, click.mode);
                }
                if (!accepted) {
                    plan = null;
                    moveIndex = 0;
                    log("invmanager stop reason=write_rejected");
                    return;
                }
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
        InvManager.Stack[] current = snapshot(menu);
        InvManager.Plan candidate = model.plan(current);
        if (candidate.clicks.isEmpty()) {
            if (!cleanLogged) {
                cleanLogged = true;
                log("invmanager clean invCount=" + inventory.count());
                logSnapshot("invmanager after", current);
            }
            nextCheckAt = now + 500;
            return;
        }
        plan = candidate;
        moveIndex = 0;
        planGeneration = generation;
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
                    stack.maxStack, category(stack, name));
        }
        return slots;
    }

    private void logSnapshot(String prefix, InvManager.Stack[] slots) {
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i].isEmpty()) {
                log(prefix + " slot=" + i + " item=" + slots[i].key
                        + " count=" + slots[i].count);
            }
        }
    }

    static int category(InvManagerCapabilities.SlotView stack, String name) {
        if (stack.explicitFlags) {
            if (!"other".equals(stack.gearKind)) {
                return 0;
            }
            if (stack.foodItem) {
                return 1;
            }
            if (stack.blockItem) {
                return 2;
            }
            if (stack.potionItem) {
                return 3;
            }
            return 4;
        }
        if (!"other".equals(stack.gearKind) || isGearName(name)) {
            return 0;
        }
        if (stack.foodItem || food(name)) {
            return 1;
        }
        if (stack.blockItem) {
            return 2;
        }
        if (stack.potionItem || name.contains("potion")) {
            return 3;
        }
        return 4;
    }

    static boolean isGearName(String name) {
        return name.endsWith("helmet") || name.endsWith("chestplate")
                || name.endsWith("leggings") || name.endsWith("boots")
                || name.endsWith("sword") || name.endsWith("pickaxe")
                || name.endsWith("axe") || name.endsWith("shovel")
                || "bow".equals(name);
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
                || "honey_bottle".equals(name) || "golden_apple".equals(name)
                || name.contains("potato") || name.contains("beetroot")
                || name.contains("pumpkin_pie") || name.contains("dried_kelp")
                || "cake".equals(name);
    }

    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String name = raw.trim().toLowerCase(Locale.ROOT);
        boolean translated = false;
        while (true) {
            if (name.startsWith("item.")) {
                name = name.substring(5);
                translated = true;
            } else if (name.startsWith("block.")) {
                name = name.substring(6);
                translated = true;
            } else if (name.startsWith("tile.")) {
                name = name.substring(5);
                translated = true;
            } else {
                break;
            }
        }
        int colon = name.indexOf(':');
        if (colon >= 0) {
            name = name.substring(colon + 1);
            translated = true;
        }
        if (name.startsWith("minecraft.")) {
            name = name.substring(10);
        } else if (translated) {
            int dot = name.indexOf('.');
            if (dot > 0) {
                name = name.substring(dot + 1);
            }
        }
        return name;
    }
}
