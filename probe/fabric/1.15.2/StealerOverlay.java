package nocturne;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.*;
import nocturne.player.Stealer;

// Fabric 1.15.2 Stealer 宿主适配；纯逻辑在 nocturne.player.Stealer。
// Fabric 1.15.2 Stealer host adapter; pure logic lives in nocturne.player.Stealer.
final class StealerOverlay {
    private final Settings settings;
    private final Stealer model = new Stealer(new Stealer.Config());
    private boolean enabled;
    private boolean wasOpen;
    private String runtimeState;
    private int lastMenuKey = -1;
    private class_1263 lastContainer;
    private int lastSize;

    StealerOverlay(Settings settings) {
        this.settings = settings;
        this.enabled = settings.flag("stealer", false);
        syncConfig();
    }

    private void syncConfig() {
        model.config().pickEnderChest =
                settings.flag("stealerEnderChest", model.config().pickEnderChest);
    }

    private void log(String message) {
        System.out.println("[Nocturne] " + message);
    }

    private void reportRuntime(String token) {
        if (token == null ? runtimeState == null : token.equals(runtimeState)) {
            return;
        }
        runtimeState = token;
        settings.runtime("stealer", token);
    }

    void tick(class_310 game) {
        class_437 screen = game.field_1755;
        class_746 currentPlayer = game.field_1724;
        boolean single = currentPlayer != null && game.method_1542();
        if (currentPlayer != null && !single) {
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
        syncConfig();
        if (!enabled || !single) {
            reportRuntime(null);
        } else {
            reportRuntime("idle");
        }
        class_746 player = game.field_1724;
        class_636 controller = game.field_1761;
        if (screen == null || !(screen instanceof class_476) || player == null
                || controller == null) {
            if (wasOpen && player != null) {
                logStop("screen_closed", player);
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        if (!enabled) {
            if (wasOpen) {
                logStop("disabled", player);
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        class_1707 menu = (class_1707) ((class_476) screen).method_17577();
        if (menu == null) {
            if (wasOpen) {
                logStop("not_chest", player);
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        class_1263 container = menu.method_7629();
        int rows = menu.method_17388();
        int size = container.method_5439();
        // 1.15.2 Screen.getTitle()（javap 核对；1.16.5 为 method_25440）。
        // 1.15.2 Screen.getTitle() (javap verified; 1.16.5 uses method_25440).
        String title = screen.getTitle().getString();
        if (size % 9 != 0 || !Stealer.acceptsTitle(title, rows,
                model.config().pickEnderChest)) {
            if (wasOpen) {
                logStop("not_chest", player);
            }
            lastContainer = null;
            lastMenuKey = -1;
            wasOpen = false;
            model.reset();
            return;
        }
        reportRuntime("active");
        int menuKey = System.identityHashCode(container);
        if (menuKey != lastMenuKey) {
            lastMenuKey = menuKey;
            lastContainer = container;
            lastSize = size;
            wasOpen = true;
            log("stealer menu open rows=" + rows + " title=" + title
                    + " chestCount=" + chestCount(container, size)
                    + " invCount=" + inventoryCount(player));
            logChest(container, size, "stealer chest");
        }
        List<Stealer.Candidate> candidates = new ArrayList<Stealer.Candidate>();
        for (int i = 0; i < size; i++) {
            class_1799 stack = container.method_5438(i);
            if (stack == null || stack.method_7960()) {
                continue;
            }
            int count = stack.method_7947();
            if (count <= 0) {
                continue;
            }
            class_1792 item = stack.method_7909();
            String name = normalize(item.method_7876());
            Stealer.Kind kind = kindOf(name);
            double score = kind == Stealer.Kind.OTHER ? 0.0 : gearScore(name);
            boolean useful = kind != Stealer.Kind.OTHER
                    || item instanceof class_1747 || specialUseful(name) || foodOrPotion(name);
            int maxStack = stack.method_7914();
            boolean room = hasRoom(player, stack);
            candidates.add(new Stealer.Candidate(i, name, count, maxStack, useful, kind,
                    score, room));
        }
        long now = System.currentTimeMillis();
        Stealer.Decision decision = model.step(now, true, menuKey, true, candidates,
                inventoryBest(player), 0L);
        if (decision.action == Stealer.Action.TAKE) {
            class_1799 stack = container.method_5438(decision.slot);
            String name = stack == null || stack.method_7960()
                    ? "?" : normalize(stack.method_7909().method_7876());
            int count = stack == null || stack.method_7960() ? 0 : stack.method_7947();
            controller.method_2906(menu.field_7763, decision.slot, 0,
                    class_1713.field_7794, player);
            log("stealer take slot=" + decision.slot + " item=" + name
                    + " name=" + name + " count=" + count + " window=" + menu.field_7763);
        } else if (decision.action == Stealer.Action.CLOSE) {
            log("stealer close reason=" + decision.reason
                    + " chestCount=" + chestCount(container, size)
                    + " invCount=" + inventoryCount(player));
            logChest(container, size, "stealer chest-after");
            player.method_7346();
            model.reset();
            wasOpen = false;
            lastContainer = null;
            lastMenuKey = -1;
        }
    }

    private void logStop(String reason, class_746 player) {
        log("stealer stop reason=" + reason
                + " chestCount=" + (lastContainer == null ? -1
                : chestCount(lastContainer, lastSize))
                + " invCount=" + inventoryCount(player));
        if (lastContainer != null) {
            logChest(lastContainer, lastSize, "stealer chest-after");
        }
        wasOpen = false;
        lastContainer = null;
        lastMenuKey = -1;
    }

    private void logChest(class_1263 container, int size, String prefix) {
        for (int i = 0; i < size; i++) {
            class_1799 stack = container.method_5438(i);
            if (stack == null || stack.method_7960()) {
                continue;
            }
            int count = stack.method_7947();
            if (count <= 0) {
                continue;
            }
            String name = normalize(stack.method_7909().method_7876());
            log(prefix + " slot=" + i + " item=" + name + " count=" + count);
        }
    }

    private int chestCount(class_1263 container, int size) {
        int total = 0;
        for (int i = 0; i < size; i++) {
            class_1799 stack = container.method_5438(i);
            if (stack != null && !stack.method_7960()) {
                total += stack.method_7947();
            }
        }
        return total;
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

    private boolean hasRoom(class_746 player, class_1799 stack) {
        class_1661 inventory = player.field_7514;
        class_1792 item = stack.method_7909();
        for (int i = 0; i < 36; i++) {
            class_1799 slot = inventory.method_5438(i);
            if (slot == null || slot.method_7960()) {
                return true;
            }
            if (slot.method_7909() == item) {
                int max = slot.method_7914();
                if (slot.method_7947() < max) {
                    return true;
                }
            }
        }
        return false;
    }

    private Map<Stealer.Kind, Double> inventoryBest(class_746 player) {
        Map<Stealer.Kind, Double> best = new EnumMap<Stealer.Kind, Double>(Stealer.Kind.class);
        class_1661 inventory = player.field_7514;
        for (int i = 0; i < 36; i++) {
            class_1799 stack = inventory.method_5438(i);
            if (stack == null || stack.method_7960() || stack.method_7947() <= 0) {
                continue;
            }
            String name = normalize(stack.method_7909().method_7876());
            Stealer.Kind kind = kindOf(name);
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

    private static Stealer.Kind kindOf(String name) {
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

    private static boolean foodOrPotion(String name) {
        return name.contains("potion") || name.endsWith("_apple") || "apple".equals(name)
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
