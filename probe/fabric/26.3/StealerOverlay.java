package nocturne;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import nocturne.player.Stealer;

// Fabric 26.3 Stealer 宿主适配；纯逻辑在 nocturne.player.Stealer。
// Fabric 26.3 Stealer host adapter; pure logic lives in nocturne.player.Stealer.
final class StealerOverlay {
    private final Settings settings;
    private final Stealer model = new Stealer(new Stealer.Config());
    private boolean enabled;
    private boolean wasOpen;
    private String runtimeState;
    private int lastMenuKey = -1;
    private Container lastContainer;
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

    void tick(Minecraft game) {
        Screen screen = game.gui.screen();
        LocalPlayer currentPlayer = game.player;
        boolean single = currentPlayer != null && game.hasSingleplayerServer();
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
        LocalPlayer player = game.player;
        if (screen == null || !(screen instanceof ContainerScreen) || player == null
                || game.gameMode == null) {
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
        ChestMenu menu = (ChestMenu) ((ContainerScreen) screen).getMenu();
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
        Container container = menu.getContainer();
        int rows = menu.getRowCount();
        int size = container.getContainerSize();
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
            ItemStack stack = container.getItem(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            int count = stack.getCount();
            if (count <= 0) {
                continue;
            }
            Item item = stack.getItem();
            String name = normalize(item.getDescriptionId());
            Stealer.Kind kind = kindOf(name, item);
            double score = kind == Stealer.Kind.OTHER ? 0.0 : gearScore(name);
            boolean useful = kind != Stealer.Kind.OTHER
                    || item instanceof BlockItem || item instanceof PotionItem
                    || specialUseful(name) || foodOrPotion(name);
            int maxStack = maxStack(stack);
            boolean room = hasRoom(player, stack);
            candidates.add(new Stealer.Candidate(i, name, count, maxStack, useful, kind,
                    score, room));
        }
        long now = System.currentTimeMillis();
        Stealer.Decision decision = model.step(now, true, menuKey, true, candidates,
                inventoryBest(player), 0L);
        if (decision.action == Stealer.Action.TAKE) {
            ItemStack stack = container.getItem(decision.slot);
            String name = stack == null || stack.isEmpty()
                    ? "?" : normalize(stack.getItem().getDescriptionId());
            int count = stack == null || stack.isEmpty() ? 0 : stack.getCount();
            game.gameMode.handleContainerInput(menu.containerId, decision.slot, 0,
                    ContainerInput.QUICK_MOVE, player);
            log("stealer take slot=" + decision.slot + " item=" + name
                    + " name=" + name + " count=" + count + " window=" + menu.containerId);
        } else if (decision.action == Stealer.Action.CLOSE) {
            log("stealer close reason=" + decision.reason
                    + " chestCount=" + chestCount(container, size)
                    + " invCount=" + inventoryCount(player));
            logChest(container, size, "stealer chest-after");
            player.closeContainer();
            model.reset();
            wasOpen = false;
            lastContainer = null;
            lastMenuKey = -1;
        }
    }

    private void logStop(String reason, LocalPlayer player) {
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

    private void logChest(Container container, int size, String prefix) {
        for (int i = 0; i < size; i++) {
            ItemStack stack = container.getItem(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            int count = stack.getCount();
            if (count <= 0) {
                continue;
            }
            String name = normalize(stack.getItem().getDescriptionId());
            log(prefix + " slot=" + i + " item=" + name + " count=" + count);
        }
    }

    private int chestCount(Container container, int size) {
        int total = 0;
        for (int i = 0; i < size; i++) {
            ItemStack stack = container.getItem(i);
            if (stack != null && !stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        return total;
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

    private boolean hasRoom(LocalPlayer player, ItemStack stack) {
        Item item = stack.getItem();
        for (int i = 0; i < 36; i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (slot == null || slot.isEmpty()) {
                return true;
            }
            if (slot.getItem() == item) {
                int max = maxStack(slot);
                if (slot.getCount() < max) {
                    return true;
                }
            }
        }
        return false;
    }

    private Map<Stealer.Kind, Double> inventoryBest(LocalPlayer player) {
        Map<Stealer.Kind, Double> best = new EnumMap<Stealer.Kind, Double>(Stealer.Kind.class);
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack == null || stack.isEmpty() || stack.getCount() <= 0) {
                continue;
            }
            Item item = stack.getItem();
            String name = normalize(item.getDescriptionId());
            Stealer.Kind kind = kindOf(name, item);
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

    private static int maxStack(ItemStack stack) {
        return stack.getOrDefault(DataComponents.MAX_STACK_SIZE,
                stack.getItem().getDefaultMaxStackSize());
    }

    private static Stealer.Kind kindOf(String name, Item item) {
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
        if (item instanceof BowItem || "bow".equals(name)) {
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
