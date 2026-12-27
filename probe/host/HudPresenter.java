package nocturne;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import nocturne.hud.ArrayListHud;
import nocturne.hud.HudLayout;
import nocturne.hud.InventoryHud;
import nocturne.hud.KeybindHud;
import nocturne.hud.KeystrokesHud;
import nocturne.hud.NotificationHud;
import nocturne.hud.PotionHud;
import nocturne.hud.TargetHud;

/** Shared HUD presenter; depends only on HudCapabilities and pure hud models. */
public final class HudPresenter {
    private static final int BG = 0xD9111216;
    private static final int ACCENT = 0xFF26C69C;
    private static final int TEXT = 0xFFE6E8EC;
    private static final int MUTED = 0xFF9AA0A8;
    private static final int DANGER = 0xFFFF5A5A;
    private static final int WARN = 0xFFFFB45A;

    private static final String[] RUNTIME_IDS = {
        "hudTarget", "hudArrayList", "hudKeybinds", "hudKeystrokes",
        "hudPotions", "hudNotifications", "hudInventory"
    };
    private static final String[] MODULE_IDS = {
        "killaura", "scaffold", "stealer", "invmanager",
        "names", "esp", "traj", "ore"
    };
    private static final String[] MODULE_SETTINGS = {
        "killAura", "scaffold", "stealer", "invManager",
        "names", "worldEsp", "worldTraj", "worldOre"
    };
    private static final String[] MODULE_EN = {
        "Kill Aura", "Scaffold", "Chest Stealer", "Inventory Manager",
        "Name Tags", "ESP", "Trajectories", "Ore ESP"
    };
    private static final String[] MODULE_ZH = {
        "杀戮光环", "自动搭路", "自动取物", "背包整理",
        "名称标签", "可见框", "投掷物预览", "可见矿物"
    };

    private final HudCapabilities.Context context;
    private final HudCapabilities.SettingsView settings;
    private final Path stateDir;
    private final HudCapabilities.WorldView world;
    private final HudCapabilities.ScreenView screen;
    private final HudCapabilities.PlayerView playerView;
    private final HudCapabilities.InventoryView inventoryView;
    private final HudCapabilities.KeyState keyState;
    private final HudCapabilities.Render render;
    private final HudCapabilities.RuntimeReporter runtime;
    private final HudCapabilities.InventoryGuard inventoryGuard;
    private final HudLayout layout = new HudLayout(640, 360);
    private final TargetHud targetHud = new TargetHud();
    private final ArrayListHud arrayHud = new ArrayListHud();
    private final KeybindHud keybinds = new KeybindHud();
    private final KeystrokesHud keys = new KeystrokesHud();
    private final PotionHud potions = new PotionHud();
    private final NotificationHud notices = new NotificationHud();
    private final InventoryHud inventory = new InventoryHud();
    private final ArrayListHud.Width widthCallback = new ArrayListHud.Width() {
        @Override
        public int width(String text) {
            return textWidth(text);
        }
    };

    private HudCapabilities.FontView font;
    private boolean layoutLoaded;
    private boolean chinese;
    private boolean modulesInitialized;
    private final boolean[] moduleState = new boolean[MODULE_SETTINGS.length];
    private String lastMenuKey = "";
    private String lastWorldId = "";
    private String lastTargetId = "";
    private String lastTargetName = "";
    private float lastTargetHealth = -1f;
    private float lastTargetMax = -1f;
    private int playerArmor;
    private int playerFood;
    private long lastNanos;

    public HudPresenter(HudCapabilities.Context context) {
        this(context, null);
    }

    public HudPresenter(HudCapabilities.Context context,
            HudCapabilities.InventoryGuard inventoryGuard) {
        this.context = context;
        this.settings = context.settings();
        this.stateDir = context.stateDir();
        this.world = context.world();
        this.screen = context.screen();
        this.playerView = context.player();
        this.inventoryView = context.inventory();
        this.keyState = context.keys();
        this.render = context.render();
        this.runtime = context.runtime();
        this.inventoryGuard = inventoryGuard;
        this.chinese = settings != null && settings.chinese();
        this.arrayHud.setChinese(chinese);
        loadKeybinds();
        ensureDefaultKeybinds();
        notices.push("hud-ready", "Nocturne HUD ready", "info", false, 3.5f);
    }

    /** Clears the cached inventory display after a runtime fault. */
    public void clearInventory() {
        inventory.clear();
    }

    private void loadKeybinds() {
        Path bindPath = stateDir.resolve("hud-keybinds.conf");
        if (!Files.exists(bindPath)) {
            return;
        }
        try {
            KeybindHud loaded = KeybindHud.load(bindPath);
            for (KeybindHud.Binding old : keybinds.bindings()) {
                keybinds.unbind(old.action);
            }
            for (KeybindHud.Binding binding : loaded.bindings()) {
                if ("editor".equals(binding.action) || "language".equals(binding.action)) {
                    continue;
                }
                keybinds.add(binding.action, binding.label, binding.key);
            }
        } catch (Exception error) {
            System.out.println("[Nocturne] fabric hud keybinds load failed: " + error);
        }
    }

    private boolean hasBinding(String action) {
        for (KeybindHud.Binding binding : keybinds.bindings()) {
            if (action.equals(binding.action)) {
                return true;
            }
        }
        return false;
    }

    private void ensureDefaultKeybinds() {
        String menu = settings.overlayKey();
        if (menu == null || menu.isEmpty()) {
            menu = "RSHIFT";
        }
        if (!hasBinding("menu")) {
            keybinds.add("menu", "Menu", menu);
            lastMenuKey = menu;
        }
        // Fabric 尚未实现 HUD 编辑器/语言切换，不广告这些键位。
        // Fabric does not implement the HUD editor or language switch yet; do not advertise them.
    }

    public void render(int width, int height) {
        if (settings == null || !screen.ready() || !world.inWorld()) {
            return;
        }
        boolean hudTarget = settings.flag("hudTarget", true);
        boolean hudArrayList = settings.flag("hudArrayList", true);
        boolean hudKeybinds = settings.flag("hudKeybinds", true);
        boolean hudKeystrokes = settings.flag("hudKeystrokes", true);
        boolean hudPotions = settings.flag("hudPotions", true);
        boolean hudNotifications = settings.flag("hudNotifications", true);
        boolean hudInventory = settings.flag("hudInventory", true);
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0f : Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        if (!hudTarget && !hudArrayList && !hudKeybinds && !hudKeystrokes
                && !hudPotions && !hudNotifications && !hudInventory) {
            // 全部 HUD 关闭时仍需清理模块通知/运行状态，但跳过玩家数据与绘制分配。
            // All HUD off still cleans module notices/runtime, skipping player data and draw allocations.
            updateModules();
            notices.tick(dt);
            applyToggles(hudTarget, hudArrayList, hudKeybinds, hudKeystrokes,
                    hudPotions, hudNotifications, hudInventory);
            return;
        }
        this.font = context.font();
        updateModules();
        updatePlayer();
        updateKeystrokes();
        targetHud.update(dt);
        notices.tick(dt);
        ensureLayout(width, height);
        applyToggles(hudTarget, hudArrayList, hudKeybinds, hudKeystrokes,
                hudPotions, hudNotifications, hudInventory);
        draw();
    }

    private void updateModules() {
        boolean changed = !modulesInitialized;
        for (int i = 0; i < MODULE_SETTINGS.length; i++) {
            if (modulesInitialized && moduleState[i] != settings.flag(MODULE_SETTINGS[i], false)) {
                changed = true;
            }
        }
        if (changed) {
            boolean[] next = new boolean[MODULE_SETTINGS.length];
            List<ArrayListHud.Entry> entries = new ArrayList<ArrayListHud.Entry>();
            for (int i = 0; i < MODULE_SETTINGS.length; i++) {
                next[i] = settings.flag(MODULE_SETTINGS[i], false);
                entries.add(new ArrayListHud.Entry(MODULE_IDS[i], MODULE_EN[i], MODULE_ZH[i], next[i]));
                if (modulesInitialized && next[i] != moduleState[i]) {
                    notices.push("module-" + MODULE_IDS[i],
                            MODULE_EN[i] + (next[i] ? " enabled" : " disabled"),
                            next[i] ? "success" : "info", false, 3.5f);
                }
            }
            arrayHud.setEntries(entries);
            System.arraycopy(next, 0, moduleState, 0, next.length);
            modulesInitialized = true;
        }
        String menu = settings.overlayKey();
        if (menu != null && !menu.isEmpty() && !menu.equals(lastMenuKey)) {
            keybinds.add("menu", "Menu", menu);
            lastMenuKey = menu;
        }
    }

    private void updatePlayer() {
        String worldId = "w" + world.id();
        if (!worldId.equals(lastWorldId)) {
            lastWorldId = worldId;
            targetHud.setWorld(worldId);
            lastTargetId = "";
            lastTargetName = "";
            lastTargetHealth = -1f;
            lastTargetMax = -1f;
            inventory.clear();
            potions.clear();
        }
        playerArmor = playerView.armor();
        playerFood = playerView.food();

        HudCapabilities.Target target = playerView.target();
        if (target != null) {
            String name = target.name;
            float health = target.health;
            float max = target.maxHealth;
            if (!target.id.equals(lastTargetId) || !name.equals(lastTargetName)
                    || health != lastTargetHealth || max != lastTargetMax) {
                targetHud.setTarget(new TargetHud.Target(target.id, name, name, health, max));
                lastTargetId = target.id;
                lastTargetName = name;
                lastTargetHealth = health;
                lastTargetMax = max;
            }
        }

        potions.clear();
        for (HudCapabilities.PotionEffect effect : context.potions()) {
            potions.add(effect.id, effect.name, effect.amplifier, effect.durationTicks,
                    effect.infinite);
        }

        updateInventory();
    }

    private void updateInventory() {
        if (inventoryGuard != null && inventoryGuard.inventoryFaulted()) {
            return;
        }
        try {
            List<HudCapabilities.Slot> source = inventoryView.slots();
            List<InventoryHud.Slot> slots = new ArrayList<InventoryHud.Slot>(InventoryHud.SLOTS);
            for (int i = 0; i < InventoryHud.SLOTS; i++) {
                if (source == null || i >= source.size() || source.get(i) == null) {
                    slots.add(new InventoryHud.Slot("", 0));
                } else {
                    HudCapabilities.Slot slot = source.get(i);
                    slots.add(new InventoryHud.Slot(slot.item, slot.count));
                }
            }
            inventory.setInventory(slots);
        } catch (RuntimeException error) {
            if (inventoryGuard == null) {
                throw error;
            }
            inventory.clear();
            inventoryGuard.inventoryFault(error);
        }
    }

    private void updateKeystrokes() {
        boolean focused = keyState.focused();
        keys.setFocused(focused);
        if (!focused) {
            return;
        }
        setKey("W", keyState.keyDown(HudCapabilities.KeyState.KEY_W));
        setKey("A", keyState.keyDown(HudCapabilities.KeyState.KEY_A));
        setKey("S", keyState.keyDown(HudCapabilities.KeyState.KEY_S));
        setKey("D", keyState.keyDown(HudCapabilities.KeyState.KEY_D));
        setKey("Space", keyState.keyDown(HudCapabilities.KeyState.KEY_SPACE));
        setKey("Shift", keyState.keyDown(HudCapabilities.KeyState.KEY_LEFT_SHIFT)
                || keyState.keyDown(HudCapabilities.KeyState.KEY_RIGHT_SHIFT));
        setKey("LMB", keyState.mouseDown(HudCapabilities.KeyState.MOUSE_LEFT));
        setKey("RMB", keyState.mouseDown(HudCapabilities.KeyState.MOUSE_RIGHT));
    }

    private void setKey(String name, boolean down) {
        if (down) {
            keys.press(name);
        } else {
            keys.release(name);
        }
    }

    private void ensureLayout(int width, int height) {
        if (!layoutLoaded) {
            layoutLoaded = true;
            Path path = stateDir.resolve("hud.conf");
            try {
                replaceLayout(HudLayout.load(path, width, height));
            } catch (Exception error) {
                layout.ensure(width, height);
                System.out.println("[Nocturne] fabric hud layout load failed: " + error);
            }
        } else {
            layout.ensure(width, height);
        }
    }

    private void replaceLayout(HudLayout source) {
        layout.resetDefaults();
        for (HudLayout.Item item : source.ordered()) {
            HudLayout.Item dst = layout.item(item.id);
            if (dst == null) {
                continue;
            }
            dst.x = item.x;
            dst.y = item.y;
            dst.w = item.w;
            dst.h = item.h;
            dst.enabled = item.enabled;
            dst.z = item.z;
        }
    }

    private void applyToggles(boolean hudTarget, boolean hudArrayList, boolean hudKeybinds,
            boolean hudKeystrokes, boolean hudPotions, boolean hudNotifications,
            boolean hudInventory) {
        applyToggle(0, hudTarget, targetHud.current() != null);
        applyToggle(1, hudArrayList, arrayHud.activeCount() > 0);
        applyToggle(2, hudKeybinds, hudKeybinds && !keybinds.bindings().isEmpty());
        applyToggle(3, hudKeystrokes, true);
        applyToggle(4, hudPotions, potions.size() > 0);
        applyToggle(5, hudNotifications, notices.active() > 0);
        applyToggle(6, hudInventory, true);
    }

    private void applyToggle(int index, boolean enabled, boolean hasContent) {
        HudLayout.Item item = layout.item(HudLayout.IDS[index]);
        if (item != null) {
            item.enabled = enabled;
        }
        runtime.runtime(RUNTIME_IDS[index], HudLayout.runtimeState(enabled, hasContent));
    }

    private void draw() {
        for (HudLayout.Item item : layout.ordered()) {
            if (!item.enabled) {
                continue;
            }
            if ("target_hud".equals(item.id) && targetHud.current() == null) {
                continue;
            }
            if ("notifications".equals(item.id) && notices.active() == 0) {
                continue;
            }
            panel(item);
            if ("target_hud".equals(item.id)) {
                drawTarget(item);
            } else if ("array_list".equals(item.id)) {
                drawArrayList(item);
            } else if ("keybinds".equals(item.id)) {
                drawKeybinds(item);
            } else if ("keystrokes".equals(item.id)) {
                drawKeystrokes(item);
            } else if ("potion_hud".equals(item.id)) {
                drawPotions(item);
            } else if ("notifications".equals(item.id)) {
                drawNotifications(item);
            } else if ("inventory_hud".equals(item.id)) {
                drawInventory(item);
            }
        }
    }

    private void panel(HudLayout.Item item) {
        fill(item.x, item.y, item.w, item.h, BG);
        fill(item.x, item.y, 2, item.h, ACCENT);
    }

    private void drawTarget(HudLayout.Item item) {
        TargetHud.Target target = targetHud.current();
        if (target == null) {
            return;
        }
        int avatarColor = (target.avatar.hashCode() & 0x7F7F7F) | 0x303030;
        fill(item.x + 6, item.y + 5, 20, 20, 0xFF000000 | avatarColor);
        String initial = target.avatar.isEmpty() ? "?" : target.avatar.substring(0, 1);
        text(initial, item.x + 12, item.y + 10, 0xFFFFFFFF);
        text(trim(target.name, item.w - 34), item.x + 30, item.y + 4, TEXT);
        float ratio = target.shownHealth() / target.maxHealth;
        fill(item.x + 30, item.y + 15, item.w - 36, 4, 0xFF2E3036);
        int bar = (int) ((item.w - 36) * Math.max(0f, Math.min(1f, ratio)));
        fill(item.x + 30, item.y + 15, bar, 4, ACCENT);
        String status = "HP " + (int) Math.ceil(target.shownHealth()) + "/" + (int) target.maxHealth
                + " ARM " + playerArmor + " FOOD " + playerFood;
        text(trim(status, item.w - 36), item.x + 30, item.y + 20, MUTED);
    }

    private void drawArrayList(HudLayout.Item item) {
        List<String> lines = arrayHud.ordered(widthCallback);
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        int lineHeight = lineHeight();
        for (String line : lines) {
            if (y + fontHeight() > maxY) {
                break;
            }
            fill(item.x + 2, y - 1, item.w - 4, lineHeight, 0xB80A0B0D);
            text(trim(line, item.w - 10), item.x + 6, y, TEXT);
            fill(item.x + item.w - 3, y - 1, 2, lineHeight, ACCENT);
            y += lineHeight;
        }
    }

    private void drawKeybinds(HudLayout.Item item) {
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        int lineHeight = lineHeight();
        for (KeybindHud.Binding binding : keybinds.bindings()) {
            if (y + fontHeight() > maxY) {
                break;
            }
            String key = binding.key.isEmpty() ? "-" : binding.key;
            int kw = textWidth(key);
            if (kw > item.w - 10) {
                key = trim(key, item.w - 10);
                kw = textWidth(key);
            }
            int labelMax = item.w - 15 - kw;
            if (labelMax >= 8) {
                text(trim(binding.label, labelMax), item.x + 5, y, TEXT);
            }
            text(key, item.x + item.w - 5 - kw, y, ACCENT);
            y += lineHeight;
        }
        List<String> conflicts = keybinds.conflictLabels();
        if (!conflicts.isEmpty() && y + fontHeight() <= maxY) {
            text("! conflict", item.x + 5, y, DANGER);
        }
    }

    private void drawKeystrokes(HudLayout.Item item) {
        int x = item.x + 4;
        int y = item.y + 3;
        int cellW = (item.w - 10) / 3;
        int cellH = (item.h - 8) / 5;
        drawKey(x + cellW, y, cellW - 2, cellH - 1, "W", keys.isPressed("W"));
        y += cellH;
        drawKey(x, y, cellW - 2, cellH - 1, "A", keys.isPressed("A"));
        drawKey(x + cellW, y, cellW - 2, cellH - 1, "S", keys.isPressed("S"));
        drawKey(x + cellW * 2, y, cellW - 2, cellH - 1, "D", keys.isPressed("D"));
        y += cellH;
        drawKey(x, y, cellW * 2 - 2, cellH - 1, "LMB", keys.isPressed("LMB"));
        drawKey(x + cellW * 2, y, cellW - 2, cellH - 1, "RMB", keys.isPressed("RMB"));
        y += cellH;
        drawKey(x, y, cellW * 2 - 2, cellH - 1, "Shift", keys.isPressed("Shift"));
        drawKey(x + cellW * 2, y, cellW - 2, cellH - 1, "SPC", keys.isPressed("Space"));
    }

    private void drawKey(int x, int y, int w, int h, String label, boolean down) {
        if (w <= 0 || h <= 0) {
            return;
        }
        fill(x, y, w, h, down ? ACCENT : 0xFF292B30);
        int tx = x + (w - textWidth(label)) / 2;
        int ty = y + Math.max(0, (h - fontHeight()) / 2);
        text(label, tx, ty, down ? 0xFF081012 : TEXT);
    }

    private void drawPotions(HudLayout.Item item) {
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        int lineHeight = lineHeight();
        for (PotionHud.Effect effect : potions.effects()) {
            if (y + fontHeight() > maxY) {
                break;
            }
            String duration = effect.durationText();
            int dw = textWidth(duration);
            int right = item.x + item.w - 5;
            int leftMax = item.w - 10 - dw - 4;
            if (leftMax <= 0) {
                text(trim(duration, item.w - 10), item.x + 5, y,
                        effect.infinite ? ACCENT : MUTED);
            } else {
                String level = effect.level();
                int lw = textWidth(level);
                if (lw > leftMax) {
                    level = "";
                    lw = 0;
                }
                int nameMax = leftMax - lw;
                String name = effect.name;
                if (nameMax <= 0) {
                    name = "";
                } else if (textWidth(name) > nameMax) {
                    name = nameMax >= textWidth("...") ? trim(name, nameMax) : "";
                }
                text(name + level, item.x + 5, y, TEXT);
                text(duration, right - dw, y, effect.infinite ? ACCENT : MUTED);
            }
            y += lineHeight;
        }
        if (potions.size() == 0) {
            text("No effects", item.x + 5, item.y + 8, MUTED);
        }
    }

    private void drawNotifications(HudLayout.Item item) {
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        int lineHeight = lineHeight();
        for (NotificationHud.Notice notice : notices.visible()) {
            if (y + fontHeight() > maxY) {
                break;
            }
            int color = notice.failure ? DANGER : "warn".equals(notice.kind) ? WARN : TEXT;
            String suffix = notice.count > 1 ? " x" + notice.count : "";
            String message = trim(notice.message, item.w - 12 - textWidth(suffix)) + suffix;
            text(message, item.x + 5, y, color);
            y += lineHeight;
        }
        if (notices.pending() > 0) {
            int py = Math.min(y, maxY - fontHeight());
            if (py + fontHeight() <= maxY) {
                text("+" + notices.pending() + " queued", item.x + 5, py, MUTED);
            }
        }
    }

    private void drawInventory(HudLayout.Item item) {
        if (inventoryGuard != null && inventoryGuard.inventoryFaulted()) {
            return;
        }
        try {
            drawInventoryComponent(item);
        } catch (RuntimeException error) {
            if (inventoryGuard == null) {
                throw error;
            }
            inventory.clear();
            inventoryGuard.inventoryFault(error);
        }
    }

    private void drawInventoryComponent(HudLayout.Item item) {
        int cell = Math.min((item.w - 8) / 9, (item.h - 8) / 4);
        if (cell < 4) {
            return;
        }
        int ox = item.x + 4;
        int oy = item.y + 4;
        List<InventoryHud.Slot> slots = inventory.slots();
        for (int i = 0; i < InventoryHud.SLOTS; i++) {
            int col = i % 9;
            int row = i / 9;
            int x = ox + col * cell;
            int y = oy + row * cell;
            fill(x, y, cell - 1, cell - 1, 0xFF212329);
            InventoryHud.Slot slot = slots.get(i);
            if (!slot.empty()) {
                int hash = slot.item.hashCode();
                int color = 0xFF000000 | ((0x60 + ((hash >> 16) & 0x5F)) << 16)
                        | ((0x60 + ((hash >> 8) & 0x5F)) << 8)
                        | (0x60 + (hash & 0x5F));
                fill(x + 1, y + 1, cell - 3, cell - 3, color);
                if (slot.count > 1 && cell >= 8) {
                    text(String.valueOf(slot.count), x + 1,
                            y + Math.max(0, cell - fontHeight() - 1), 0xFFFFFFFF);
                }
            }
        }
    }

    private void fill(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        render.fill(x, y, w, h, color);
    }

    private void text(String value, int x, int y, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        render.text(value, x, y, color | 0xFF000000);
    }

    private int textWidth(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        return font == null ? value.length() * 6 : font.textWidth(value);
    }

    private int fontHeight() {
        return font == null ? 9 : Math.max(1, font.fontHeight());
    }

    private int lineHeight() {
        return fontHeight() + 1;
    }

    private String trim(String value, int maxWidth) {
        if (value == null) {
            return "";
        }
        if (textWidth(value) <= maxWidth) {
            return value;
        }
        String ellipsis = "...";
        int limit = Math.max(0, maxWidth - textWidth(ellipsis));
        int end = value.length();
        while (end > 0 && textWidth(value.substring(0, end)) > limit) {
            end--;
        }
        return value.substring(0, end) + ellipsis;
    }
}
