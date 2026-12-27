package nocturne;

import nocturne.player.InvManager;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

// P11.5 InvManager Forge 1.8.9 宿主:经共享物品栏运行时按模型计划逐击整理主背包。
// P11.5 InvManager Forge 1.8.9 host: sorts main inventory via shared runtime window generation.
public final class InvManagerOverlay {
    private final InventoryRuntime runtime;
    private final Settings settings;
    private final InvManager model = new InvManager(new InvManager.Config());
    private InvManager.Plan plan;
    private int moveIndex;
    private long nextActionAt;
    private long nextCheckAt;
    private long openedGeneration = Long.MIN_VALUE;
    private long planGeneration;
    private boolean wasOpen;
    private boolean cleanLogged;
    private boolean enabled;
    private boolean keyHeld;

    public InvManagerOverlay(InventoryRuntime runtime, Settings settings) {
        this.runtime = runtime;
        this.settings = settings;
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

    private void log(String message) {
        System.out.println("[Nocturne] " + message);
    }

    private void reportRuntime(String token) {
        runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, token);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        runtime.runIsolated(InventoryRuntime.Module.INV_MANAGER, this::tickRuntime,
                this::resetAfterFault);
    }

    void tickRuntime() {
        boolean playerPresent = runtime.playerPresent();
        boolean single = playerPresent && runtime.singleplayer();
        if (playerPresent && !single) {
            plan = null;
            wasOpen = false;
            openedGeneration = Long.MIN_VALUE;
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
            if (!runtime.hasWindow() && down && !keyHeld) {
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

        InventoryRuntime.WindowView window = runtime.window();
        boolean inventoryOpen = window != null
                && window.kind() == InventoryCapabilities.WindowKind.INVENTORY;
        if (!inventoryOpen || !playerPresent) {
            if (wasOpen) {
                log("invmanager stop reason=screen_closed moves=" + moveIndex);
                wasOpen = false;
                plan = null;
            }
            openedGeneration = Long.MIN_VALUE;
            return;
        }
        if (!enabled) {
            if (wasOpen) {
                log("invmanager stop reason=disabled");
                wasOpen = false;
                plan = null;
            }
            openedGeneration = Long.MIN_VALUE;
            return;
        }
        syncConfig();
        reportRuntime("active");

        long generation = runtime.generation();
        long now = System.currentTimeMillis();
        boolean opened = generation != openedGeneration;
        if (opened) {
            openedGeneration = generation;
            wasOpen = true;
            cleanLogged = false;
            plan = null;
            moveIndex = 0;
            planGeneration = generation;
            nextActionAt = now + InvManager.delayFor(model.config(), 0);
            nextCheckAt = nextActionAt;
            log("invmanager menu open invCount=" + inventoryCount());
            logSnapshot("invmanager before", snapshot(window));
        }
        if (runtime.pendingConfirmation()) {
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
                InventoryRuntime.WriteResult result = runtime.submit(
                        InventoryRuntime.Owner.INV_MANAGER, planGeneration,
                        InventoryRuntime.WriteAction.CLICK, click.slot, click.button,
                        click.mode, move.expected);
                if (result != InventoryRuntime.WriteResult.ACCEPTED) {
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
                        + " invCount=" + inventoryCount());
                plan = null;
                nextCheckAt = now + InvManager.delayFor(model.config(), 0);
            }
            return;
        }
        if (now < nextCheckAt) {
            return;
        }
        InvManager.Stack[] current = snapshot(window);
        InvManager.Plan candidate = model.plan(current);
        if (candidate.clicks.isEmpty()) {
            if (!cleanLogged) {
                cleanLogged = true;
                log("invmanager clean invCount=" + inventoryCount());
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
                + " invCount=" + inventoryCount());
    }

    /** Runtime fault/denial cleanup: clears plan and menu epoch. */
    void resetAfterFault() {
        plan = null;
        moveIndex = 0;
        openedGeneration = Long.MIN_VALUE;
        planGeneration = 0L;
        wasOpen = false;
        cleanLogged = false;
    }

    private InvManager.Stack[] snapshot(InventoryRuntime.WindowView window) {
        InvManager.Stack[] slots = new InvManager.Stack[36];
        for (int p = 0; p < 36; p++) {
            InventoryCapabilities.Item stack = window.slot(p);
            if (stack == null || stack.empty || stack.count <= 0) {
                slots[p] = InvManager.Stack.empty();
                continue;
            }
            String name = normalize(stack.name);
            slots[p] = new InvManager.Stack(name + ":" + stack.damage, stack.count,
                    stack.maxStack, category(stack));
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

    private int inventoryCount() {
        int total = 0;
        for (int i = 0; i < InventoryCapabilities.Observation.PLAYER_SLOTS; i++) {
            InventoryCapabilities.Item stack = runtime.observedPlayerSlot(i);
            if (stack != null && !stack.empty) {
                total += stack.count;
            }
        }
        return total;
    }

    private static int category(InventoryCapabilities.Item stack) {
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
