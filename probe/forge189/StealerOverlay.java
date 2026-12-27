package nocturne;

import nocturne.player.Stealer;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// P11.4 Stealer Forge 1.8.9 宿主:经共享物品栏运行时读取窗口/背包并在明确执行点写入。
// P11.4 Stealer Forge 1.8.9 host: reads window/inventory via shared runtime and queues writes.
public final class StealerOverlay {
    private final InventoryRuntime runtime;
    private final Settings settings;
    private final Stealer model = new Stealer(new Stealer.Config());
    private boolean enabled;
    private boolean keyHeld;
    private boolean wasOpen;
    private int lastMenuKey = -1;
    private long lastGeneration = Long.MIN_VALUE;
    private InventoryCapabilities.Window lastWindow;
    private int lastSize;

    public StealerOverlay(InventoryRuntime runtime, Settings settings) {
        this.runtime = runtime;
        this.settings = settings;
        this.enabled = settings == null ? true : settings.flag("stealer", false);
        syncConfig();
    }

    private void syncConfig() {
        if (settings == null) {
            return;
        }
        model.config().pickEnderChest =
                settings.flag("stealerEnderChest", model.config().pickEnderChest);
    }

    private void log(String message) {
        System.out.println("[Nocturne] " + message);
    }

    private void reportRuntime(String token) {
        runtime.reportModuleToken(InventoryRuntime.Module.STEALER, token);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        runtime.runIsolated(InventoryRuntime.Module.STEALER, this::tickRuntime,
                this::resetAfterFault);
    }

    void tickRuntime() {
        long generation = runtime.generation();
        if (generation != lastGeneration) {
            lastGeneration = generation;
            model.reset();
            lastMenuKey = -1;
        }
        boolean playerPresent = runtime.playerPresent();
        boolean single = playerPresent && runtime.singleplayer();
        if (playerPresent && !single) {
            model.reset();
            reportRuntime(null);
            lastWindow = null;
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
            if (!runtime.hasWindow() && down && !keyHeld) {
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

        InventoryRuntime.WindowView window = runtime.window();
        boolean chestOpen = window != null
                && window.kind() == InventoryCapabilities.WindowKind.CHEST;
        if (!chestOpen || !playerPresent) {
            if (wasOpen && playerPresent) {
                logStop("screen_closed");
            }
            lastWindow = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        if (!enabled) {
            if (wasOpen) {
                logStop("disabled");
            }
            lastWindow = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }

        int size = window.size();
        int rows = window.rows();
        String title = window.title();
        String titleKey = window.titleKey();
        if (size % 9 != 0 || !Stealer.acceptsTitle(titleKey, title, rows,
                model.config().pickEnderChest)) {
            if (wasOpen) {
                logStop("not_chest");
            }
            lastWindow = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        reportRuntime("active");
        if (runtime.pendingConfirmation()) {
            return;
        }
        int menuKey = window.identity().hashCode() & 0x7fffffff;
        if (menuKey != lastMenuKey) {
            lastMenuKey = menuKey;
            lastWindow = runtime.observedWindow();
            lastSize = size;
            wasOpen = true;
            log("stealer menu open rows=" + rows + " title=" + title
                    + " key=" + (titleKey == null ? "?" : titleKey)
                    + " chestCount=" + chestCount(window, size)
                    + " invCount=" + inventoryCount());
            logChest(window, size, "stealer chest");
        }

        List<Stealer.Candidate> candidates = new ArrayList<Stealer.Candidate>();
        for (int i = 0; i < size; i++) {
            InventoryCapabilities.Item stack = window.slot(i);
            if (stack == null || stack.empty || stack.count <= 0) {
                continue;
            }
            String name = normalize(stack.name);
            Stealer.Kind kind = kind(stack);
            double score = kind == Stealer.Kind.OTHER ? 0.0 : gearScore(name);
            boolean useful = kind != Stealer.Kind.OTHER
                    || stack.blockItem || stack.foodItem || stack.potionItem
                    || specialUseful(name);
            boolean room = hasRoom(stack);
            candidates.add(new Stealer.Candidate(i, name, stack.count, stack.maxStack,
                    useful, kind, score, room));
        }
        long now = System.currentTimeMillis();
        Stealer.Decision decision = model.step(now, true, menuKey, true, candidates,
                inventoryBest(), 0L);
        if (decision.action == Stealer.Action.TAKE) {
            InventoryCapabilities.Item stack = window.slot(decision.slot);
            String name = stack == null || stack.empty ? "?" : normalize(stack.name);
            int count = stack == null || stack.empty ? 0 : stack.count;
            InventoryRuntime.WriteResult result = runtime.submit(
                    InventoryRuntime.Owner.STEALER, generation,
                    InventoryRuntime.WriteAction.TAKE, decision.slot, 0, 0);
            if (result != InventoryRuntime.WriteResult.ACCEPTED) {
                log("stealer stop reason=write_rejected slot=" + decision.slot);
                model.reset();
                return;
            }
            log("stealer take slot=" + decision.slot + " item=" + name
                    + " name=" + name + " count=" + count + " window=" + window.windowId());
        } else if (decision.action == Stealer.Action.CLOSE) {
            InventoryRuntime.WriteResult result = runtime.submit(
                    InventoryRuntime.Owner.STEALER, generation,
                    InventoryRuntime.WriteAction.CLOSE, -1, 0, 0);
            if (result != InventoryRuntime.WriteResult.ACCEPTED) {
                log("stealer stop reason=write_rejected close");
                model.reset();
                return;
            }
            log("stealer close reason=" + decision.reason
                    + " chestCount=" + chestCount(window, size)
                    + " invCount=" + inventoryCount());
            logChest(window, size, "stealer chest-after");
            model.reset();
            wasOpen = false;
            lastWindow = null;
            lastMenuKey = -1;
        }
    }

    /** Runtime fault/denial cleanup: clears model and retained window snapshot. */
    void resetAfterFault() {
        model.reset();
        lastWindow = null;
        lastSize = 0;
        lastMenuKey = -1;
        wasOpen = false;
    }

    private void logStop(String reason) {
        log("stealer stop reason=" + reason
                + " chestCount=" + (lastWindow == null ? -1
                : chestCount(lastWindow, lastSize))
                + " invCount=" + inventoryCount());
        if (lastWindow != null) {
            logChest(lastWindow, lastSize, "stealer chest-after");
        }
        wasOpen = false;
        lastWindow = null;
        lastMenuKey = -1;
    }

    private void logChest(InventoryRuntime.WindowView window, int size, String prefix) {
        for (int i = 0; i < size; i++) {
            InventoryCapabilities.Item stack = window.slot(i);
            if (stack == null || stack.empty || stack.count <= 0) {
                continue;
            }
            log(prefix + " slot=" + i + " item=" + normalize(stack.name)
                    + " count=" + stack.count);
        }
    }

    private void logChest(InventoryCapabilities.Window window, int size, String prefix) {
        if (window == null) {
            return;
        }
        for (int i = 0; i < size; i++) {
            InventoryCapabilities.Item stack = window.slot(i);
            if (stack == null || stack.empty || stack.count <= 0) {
                continue;
            }
            log(prefix + " slot=" + i + " item=" + normalize(stack.name)
                    + " count=" + stack.count);
        }
    }

    private int chestCount(InventoryRuntime.WindowView window, int size) {
        int total = 0;
        for (int i = 0; i < size; i++) {
            InventoryCapabilities.Item stack = window.slot(i);
            if (stack != null && !stack.empty) {
                total += stack.count;
            }
        }
        return total;
    }

    private int chestCount(InventoryCapabilities.Window window, int size) {
        int total = 0;
        if (window == null) {
            return total;
        }
        for (int i = 0; i < size; i++) {
            InventoryCapabilities.Item stack = window.slot(i);
            if (stack != null && !stack.empty) {
                total += stack.count;
            }
        }
        return total;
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

    private boolean hasRoom(InventoryCapabilities.Item target) {
        for (int i = 0; i < InventoryCapabilities.Observation.PLAYER_SLOTS; i++) {
            InventoryCapabilities.Item slot = runtime.observedPlayerSlot(i);
            if (slot == null || slot.empty || slot.count <= 0) {
                return true;
            }
            if (slot.key.equals(target.key) && slot.damage == target.damage
                    && slot.count < slot.maxStack) {
                return true;
            }
        }
        return false;
    }

    private Map<Stealer.Kind, Double> inventoryBest() {
        Map<Stealer.Kind, Double> best = new EnumMap<Stealer.Kind, Double>(Stealer.Kind.class);
        for (int i = 0; i < InventoryCapabilities.Observation.PLAYER_SLOTS; i++) {
            InventoryCapabilities.Item stack = runtime.observedPlayerSlot(i);
            if (stack == null || stack.empty || stack.count <= 0) {
                continue;
            }
            Stealer.Kind kind = kind(stack);
            if (kind == Stealer.Kind.OTHER) {
                continue;
            }
            double score = gearScore(normalize(stack.name));
            Double previous = best.get(kind);
            if (previous == null || score > previous) {
                best.put(kind, score);
            }
        }
        return best;
    }

    private static Stealer.Kind kind(InventoryCapabilities.Item stack) {
        String gear = stack.gearKind;
        if ("armor".equals(gear)) {
            return Stealer.Kind.ARMOR;
        }
        if ("sword".equals(gear)) {
            return Stealer.Kind.SWORD;
        }
        if ("pickaxe".equals(gear)) {
            return Stealer.Kind.PICKAXE;
        }
        if ("axe".equals(gear)) {
            return Stealer.Kind.AXE;
        }
        if ("shovel".equals(gear)) {
            return Stealer.Kind.SHOVEL;
        }
        if ("bow".equals(gear)) {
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
                || "bucket".equals(name) || "bucketwater".equals(name)
                || "bucketlava".equals(name) || "snowball".equals(name)
                || "egg".equals(name) || "fishingrod".equals(name);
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
