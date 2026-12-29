package nocturne;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import nocturne.player.Stealer;

/** Shared Stealer presenter; depends only on StealerCapabilities and the pure Stealer model. */
public final class StealerPresenter {
    private final StealerCapabilities.SettingsView settings;
    private final StealerCapabilities.PlayerView player;
    private final StealerCapabilities.InventoryView inventory;
    private final StealerCapabilities.ScreenView screen;
    private final StealerCapabilities.WorldView world;
    private final StealerCapabilities.RuntimeReporter runtime;
    private final StealerCapabilities.Log log;
    private final StealerCapabilities.RuntimeBridge bridge;
    private final Stealer model = new Stealer(new Stealer.Config());
    private boolean enabled;
    private boolean wasOpen;
    private String runtimeState;
    private int lastMenuKey = -1;
    private long lastGeneration = Long.MIN_VALUE;
    private StealerCapabilities.ContainerView lastContainer;
    private int lastSize;
    private List<StealerCapabilities.ItemView> tickInventory;

    public StealerPresenter(StealerCapabilities.Context context) {
        this(context, null);
    }

    public StealerPresenter(StealerCapabilities.Context context,
            StealerCapabilities.RuntimeBridge bridge) {
        this.settings = context.settings();
        this.player = context.player();
        this.inventory = context.inventory();
        this.screen = context.screen();
        this.world = context.world();
        this.runtime = context.runtime();
        this.log = context.log();
        this.bridge = bridge;
        this.enabled = settings.flag("stealer", false);
        syncConfig();
    }

    private void syncConfig() {
        model.config().pickEnderChest =
                settings.flag("stealerEnderChest", model.config().pickEnderChest);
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
        runtime.runtime("stealer", token);
    }

    /** Clears retained model/plan state after a runtime fault or denial. */
    public void resetAfterFault() {
        model.reset();
        lastContainer = null;
        lastSize = 0;
        lastMenuKey = -1;
        wasOpen = false;
        tickInventory = null;
    }

    public void tick() {
        tickInventory = null;
        if (bridge != null) {
            long generation = bridge.generation();
            if (generation != lastGeneration) {
                lastGeneration = generation;
                model.reset();
                lastMenuKey = -1;
                tickInventory = null;
            }
        }
        boolean playerPresent = player.present();
        boolean single = playerPresent && world.singleplayer();
        if (playerPresent && !single) {
            model.reset();
            reportRuntime(null);
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            return;
        }
        boolean next = settings.flag("stealer", false);
        if (next != enabled) {
            enabled = next;
            model.reset();
            log("stealer enabled=" + enabled);
        }
        if (!enabled || !single) {
            reportRuntime(null);
        } else {
            reportRuntime("idle");
        }
        if (!screen.chestScreen() || !playerPresent || !screen.controllerAvailable()) {
            if (wasOpen && playerPresent) {
                logStop("screen_closed");
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        if (!enabled) {
            if (wasOpen) {
                logStop("disabled");
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        syncConfig();
        StealerCapabilities.ContainerView container = screen.container();
        if (container == null) {
            if (wasOpen) {
                logStop("not_chest");
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        int size = container.size();
        int rows = container.rows();
        String title = container.title();
        String titleKey = container.titleKey();
        if (size % 9 != 0 || !Stealer.acceptsTitle(titleKey, title, rows,
                model.config().pickEnderChest)) {
            if (wasOpen) {
                logStop("not_chest");
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        reportRuntime("active");
        if (bridge != null && bridge.pendingConfirmation()) {
            return;
        }
        int menuKey = container.identity();
        if (menuKey != lastMenuKey) {
            lastMenuKey = menuKey;
            lastContainer = container;
            lastSize = size;
            wasOpen = true;
            log("stealer menu open rows=" + rows + " title=" + title
                    + " chestCount=" + chestCount(container, size)
                    + " invCount=" + inventoryCount());
            logChest(container, size, "stealer chest");
        }
        List<Stealer.Candidate> candidates = new ArrayList<Stealer.Candidate>();
        for (int i = 0; i < size; i++) {
            StealerCapabilities.ItemView stack = container.slot(i);
            if (stack == null || stack.empty) {
                continue;
            }
            int count = stack.count;
            if (count <= 0) {
                continue;
            }
            String name = normalize(stack.rawName);
            Stealer.Kind kind = kindOf(stack, name);
            double score = kind == Stealer.Kind.OTHER ? 0.0 : gearScore(name);
            boolean useful;
            if (stack.explicitFlags) {
                useful = kind != Stealer.Kind.OTHER || stack.blockItem
                        || stack.foodItem || stack.potionItem || specialUseful(name);
            } else {
                useful = kind != Stealer.Kind.OTHER || stack.blockItem
                        || specialUseful(name) || foodOrPotion(name);
            }
            int maxStack = stack.maxStack;
            boolean room = hasRoom(stack);
            candidates.add(new Stealer.Candidate(i, name, count, maxStack, useful, kind,
                    score, room));
        }
        long now = System.currentTimeMillis();
        Stealer.Decision decision = model.step(now, true, menuKey, true, candidates,
                inventoryBest(), 0L);
        if (decision.action == Stealer.Action.TAKE) {
            StealerCapabilities.ItemView stack = container.slot(decision.slot);
            String name = stack == null || stack.empty
                    ? "?" : normalize(stack.rawName);
            int count = stack == null || stack.empty ? 0 : stack.count;
            if (bridge != null) {
                if (!bridge.take(decision.slot, lastGeneration)) {
                    log("stealer stop reason=write_rejected slot=" + decision.slot);
                    model.reset();
                    return;
                }
            } else {
                container.take(decision.slot);
            }
            log("stealer take slot=" + decision.slot + " item=" + name
                    + " name=" + name + " count=" + count + " window=" + container.windowId());
        } else if (decision.action == Stealer.Action.CLOSE) {
            if (bridge != null && !bridge.close(lastGeneration)) {
                log("stealer stop reason=write_rejected close");
                model.reset();
                return;
            }
            log("stealer close reason=" + decision.reason
                    + " chestCount=" + chestCount(container, size)
                    + " invCount=" + inventoryCount());
            logChest(container, size, "stealer chest-after");
            if (bridge == null) {
                screen.close();
            }
            model.reset();
            wasOpen = false;
            lastContainer = null;
            lastMenuKey = -1;
        }
    }

    private void logStop(String reason) {
        log("stealer stop reason=" + reason
                + " chestCount=" + (lastContainer == null ? -1
                : chestCount(lastContainer, lastSize))
                + " invCount=" + inventoryCount());
        if (lastContainer != null) {
            logChest(lastContainer, lastSize, "stealer chest-after");
        }
        wasOpen = false;
        lastContainer = null;
        lastMenuKey = -1;
    }

    private void logChest(StealerCapabilities.ContainerView container, int size, String prefix) {
        for (int i = 0; i < size; i++) {
            StealerCapabilities.ItemView stack = container.slot(i);
            if (stack == null || stack.empty) {
                continue;
            }
            int count = stack.count;
            if (count <= 0) {
                continue;
            }
            String name = normalize(stack.rawName);
            log(prefix + " slot=" + i + " item=" + name + " count=" + count);
        }
    }

    private int chestCount(StealerCapabilities.ContainerView container, int size) {
        int total = 0;
        for (int i = 0; i < size; i++) {
            StealerCapabilities.ItemView stack = container.slot(i);
            if (stack != null && !stack.empty) {
                total += stack.count;
            }
        }
        return total;
    }

    private StealerCapabilities.ItemView inventorySlot(int index) {
        if (tickInventory == null) {
            List<StealerCapabilities.ItemView> slots =
                    new ArrayList<StealerCapabilities.ItemView>(StealerCapabilities.InventoryView.SLOTS);
            for (int i = 0; i < StealerCapabilities.InventoryView.SLOTS; i++) {
                slots.add(inventory.slot(i));
            }
            tickInventory = slots;
        }
        return tickInventory.get(index);
    }

    private int inventoryCount() {
        int total = 0;
        for (int i = 0; i < StealerCapabilities.InventoryView.SLOTS; i++) {
            StealerCapabilities.ItemView stack = inventorySlot(i);
            if (stack != null && !stack.empty) {
                total += stack.count;
            }
        }
        return total;
    }

    private boolean hasRoom(StealerCapabilities.ItemView stack) {
        Object item = stack.itemKey;
        for (int i = 0; i < StealerCapabilities.InventoryView.SLOTS; i++) {
            StealerCapabilities.ItemView slot = inventorySlot(i);
            if (slot == null || slot.empty) {
                return true;
            }
            if (slot.itemKey == item
                    || slot.itemKey != null && slot.itemKey.equals(item)) {
                if (slot.count < slot.maxStack) {
                    return true;
                }
            }
        }
        return false;
    }

    private Map<Stealer.Kind, Double> inventoryBest() {
        Map<Stealer.Kind, Double> best = new EnumMap<Stealer.Kind, Double>(Stealer.Kind.class);
        for (int i = 0; i < StealerCapabilities.InventoryView.SLOTS; i++) {
            StealerCapabilities.ItemView stack = inventorySlot(i);
            if (stack == null || stack.empty || stack.count <= 0) {
                continue;
            }
            String name = normalize(stack.rawName);
            Stealer.Kind kind = kindOf(stack, name);
            if (kind == Stealer.Kind.OTHER) {
                continue;
            }
            double score = gearScore(name);
            Double previous = best.get(kind);
            if (previous == null || score > previous) {
                best.put(kind, score);
            }
        }
        return best;
    }

    static Stealer.Kind kindOf(StealerCapabilities.ItemView stack, String name) {
        if (stack != null && stack.explicitFlags) {
            return gearKindOf(stack.gearKind);
        }
        return kindOf(name);
    }

    private static Stealer.Kind gearKindOf(String gearKind) {
        if (gearKind != null) {
            if ("armor".equals(gearKind)) {
                return Stealer.Kind.ARMOR;
            }
            if ("sword".equals(gearKind)) {
                return Stealer.Kind.SWORD;
            }
            if ("pickaxe".equals(gearKind)) {
                return Stealer.Kind.PICKAXE;
            }
            if ("axe".equals(gearKind)) {
                return Stealer.Kind.AXE;
            }
            if ("shovel".equals(gearKind)) {
                return Stealer.Kind.SHOVEL;
            }
            if ("bow".equals(gearKind)) {
                return Stealer.Kind.BOW;
            }
        }
        return Stealer.Kind.OTHER;
    }

    static Stealer.Kind kindOf(String name) {
        if (name.endsWith("helmet") || name.endsWith("chestplate")
                || name.endsWith("leggings") || name.endsWith("boots")) {
            return Stealer.Kind.ARMOR;
        }
        if (name.endsWith("sword")) {
            return Stealer.Kind.SWORD;
        }
        if (name.endsWith("pickaxe")) {
            return Stealer.Kind.PICKAXE;
        }
        if (name.endsWith("axe")) {
            return Stealer.Kind.AXE;
        }
        if (name.endsWith("shovel")) {
            return Stealer.Kind.SHOVEL;
        }
        if ("bow".equals(name)) {
            return Stealer.Kind.BOW;
        }
        return Stealer.Kind.OTHER;
    }

    private static double gearScore(String name) {
        if (name.contains("netherite")) {
            return 5.0;
        }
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
        return "arrow".equals(name) || "ender_pearl".equals(name)
                || "compass".equals(name) || "bucket".equals(name)
                || "water_bucket".equals(name) || "lava_bucket".equals(name)
                || "snowball".equals(name) || "egg".equals(name)
                || "fishing_rod".equals(name);
    }

    static boolean foodOrPotion(String name) {
        return name.contains("potion") || name.endsWith("_apple") || "apple".equals(name)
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
