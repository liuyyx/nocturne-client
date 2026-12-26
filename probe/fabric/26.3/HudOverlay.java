package nocturne;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import nocturne.hud.ArrayListHud;
import nocturne.hud.HudLayout;
import nocturne.hud.InventoryHud;
import nocturne.hud.KeybindHud;
import nocturne.hud.KeystrokesHud;
import nocturne.hud.NotificationHud;
import nocturne.hud.PotionHud;
import nocturne.hud.TargetHud;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLScancode;

// Fabric 26.3 产品 HUD 适配层；纯逻辑复用 nocturne.hud。
final class HudOverlay {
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

    private final Settings settings;
    private final Path stateDir;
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

    private Font font;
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

    HudOverlay(Settings settings) {
        this.settings = settings;
        String dir = System.getenv("NOCTURNE_STATE");
        this.stateDir = Paths.get(dir == null || dir.isEmpty() ? "hud-state" : dir);
        this.chinese = "zh".equalsIgnoreCase(System.getenv("NOCTURNE_HUD_LANG"));
        this.arrayHud.setChinese(chinese);
        loadKeybinds();
        ensureDefaultKeybinds();
        notices.push("hud-ready", "Nocturne HUD ready", "info", false, 3.5f);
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
            System.out.println("[Nocturne] fabric 26.3 hud keybinds load failed: " + error);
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

    void render(GuiGraphicsExtractor context, Minecraft game, int width, int height) {
        if (settings == null || game.player == null || game.level == null) {
            return;
        }
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0f : Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        this.font = game.font;
        updateModules();
        updatePlayer(game);
        updateKeystrokes(game);
        targetHud.update(dt);
        notices.tick(dt);
        ensureLayout(width, height);
        applyToggles();
        draw(context, game);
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

    private void updatePlayer(Minecraft game) {
        Player player = game.player;
        String worldId = "w" + System.identityHashCode(game.level);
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
        playerArmor = player.getArmorValue();
        playerFood = player.getFoodData().getFoodLevel();

        LivingEntity target = player;
        if (game.hitResult instanceof EntityHitResult) {
            Entity hit = ((EntityHitResult) game.hitResult).getEntity();
            if (hit instanceof LivingEntity && hit != player) {
                target = (LivingEntity) hit;
            }
        }
        String name = target.getName() == null ? "Player" : target.getName().getString();
        float health = target.getHealth();
        float max = target.getMaxHealth();
        String id = target == player ? "player" : "target-" + System.identityHashCode(target);
        if (!id.equals(lastTargetId) || !name.equals(lastTargetName)
                || health != lastTargetHealth || max != lastTargetMax) {
            targetHud.setTarget(new TargetHud.Target(id, name, name, health, max));
            lastTargetId = id;
            lastTargetName = name;
            lastTargetHealth = health;
            lastTargetMax = max;
        }

        potions.clear();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            Holder<MobEffect> holder = effect.getEffect();
            String effectId = holder.getRegisteredName();
            String effectName = holder.value().getDisplayName().getString();
            potions.add(effectId, effectName, effect.getAmplifier(), effect.getDuration(),
                    effect.isInfiniteDuration());
        }

        List<ItemStack> main = player.getInventory().getNonEquipmentItems();
        List<InventoryHud.Slot> slots = new ArrayList<InventoryHud.Slot>(InventoryHud.SLOTS);
        for (int i = 0; i < InventoryHud.SLOTS; i++) {
            ItemStack stack = i < main.size() ? main.get(i) : null;
            if (stack == null || stack.isEmpty()) {
                slots.add(new InventoryHud.Slot("", 0));
            } else {
                slots.add(new InventoryHud.Slot(stack.getHoverName().getString(), stack.getCount()));
            }
        }
        inventory.setInventory(slots);
    }

    private void updateKeystrokes(Minecraft game) {
        boolean focused = game.isWindowActive() && game.mouseHandler.isMouseGrabbed();
        keys.setFocused(focused);
        if (!focused) {
            return;
        }
        ByteBuffer keyboard = SDLKeyboard.SDL_GetKeyboardState();
        setKey("W", keyboard.get(SDLScancode.SDL_SCANCODE_W) != 0);
        setKey("A", keyboard.get(SDLScancode.SDL_SCANCODE_A) != 0);
        setKey("S", keyboard.get(SDLScancode.SDL_SCANCODE_S) != 0);
        setKey("D", keyboard.get(SDLScancode.SDL_SCANCODE_D) != 0);
        setKey("Space", keyboard.get(SDLScancode.SDL_SCANCODE_SPACE) != 0);
        setKey("Shift", keyboard.get(SDLScancode.SDL_SCANCODE_LSHIFT) != 0
                || keyboard.get(SDLScancode.SDL_SCANCODE_RSHIFT) != 0);
        int buttons = SDLMouse.SDL_GetMouseState(null, null);
        setKey("LMB", (buttons & SDLMouse.SDL_BUTTON_LMASK) != 0);
        setKey("RMB", (buttons & SDLMouse.SDL_BUTTON_RMASK) != 0);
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
                System.out.println("[Nocturne] fabric 26.3 hud layout load failed: " + error);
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

    private void applyToggles() {
        boolean[] enabled = {
            settings.flag("hudTarget", true),
            settings.flag("hudArrayList", true),
            settings.flag("hudKeybinds", true),
            settings.flag("hudKeystrokes", true),
            settings.flag("hudPotions", true),
            settings.flag("hudNotifications", true),
            settings.flag("hudInventory", true)
        };
        boolean[] hasContent = {
            targetHud.current() != null,
            arrayHud.activeCount() > 0,
            !keybinds.bindings().isEmpty(),
            true,
            potions.size() > 0,
            notices.active() > 0,
            true
        };
        String[] layoutIds = {
            "target_hud", "array_list", "keybinds", "keystrokes",
            "potion_hud", "notifications", "inventory_hud"
        };
        for (int i = 0; i < enabled.length; i++) {
            HudLayout.Item item = layout.item(layoutIds[i]);
            if (item != null) {
                item.enabled = enabled[i];
            }
            settings.runtime(RUNTIME_IDS[i], HudLayout.runtimeState(enabled[i], hasContent[i]));
        }
    }

    private void draw(GuiGraphicsExtractor context, Minecraft game) {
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
            panel(context, item);
            if ("target_hud".equals(item.id)) {
                drawTarget(context, game, item);
            } else if ("array_list".equals(item.id)) {
                drawArrayList(context, game, item);
            } else if ("keybinds".equals(item.id)) {
                drawKeybinds(context, game, item);
            } else if ("keystrokes".equals(item.id)) {
                drawKeystrokes(context, game, item);
            } else if ("potion_hud".equals(item.id)) {
                drawPotions(context, game, item);
            } else if ("notifications".equals(item.id)) {
                drawNotifications(context, game, item);
            } else if ("inventory_hud".equals(item.id)) {
                drawInventory(context, game, item);
            }
        }
    }

    private void panel(GuiGraphicsExtractor context, HudLayout.Item item) {
        fill(context, item.x, item.y, item.w, item.h, BG);
        fill(context, item.x, item.y, 2, item.h, ACCENT);
    }

    private void drawTarget(GuiGraphicsExtractor context, Minecraft game, HudLayout.Item item) {
        TargetHud.Target target = targetHud.current();
        if (target == null) {
            return;
        }
        int avatarColor = (target.avatar.hashCode() & 0x7F7F7F) | 0x303030;
        fill(context, item.x + 6, item.y + 5, 20, 20, 0xFF000000 | avatarColor);
        String initial = target.avatar.isEmpty() ? "?" : target.avatar.substring(0, 1);
        text(context, game, initial, item.x + 12, item.y + 10, 0xFFFFFFFF);
        text(context, game, trim(target.name, item.w - 34), item.x + 30, item.y + 4, TEXT);
        float ratio = target.shownHealth() / target.maxHealth;
        fill(context, item.x + 30, item.y + 15, item.w - 36, 4, 0xFF2E3036);
        int bar = (int) ((item.w - 36) * Math.max(0f, Math.min(1f, ratio)));
        fill(context, item.x + 30, item.y + 15, bar, 4, ACCENT);
        String status = "HP " + (int) Math.ceil(target.shownHealth()) + "/" + (int) target.maxHealth
                + " ARM " + playerArmor + " FOOD " + playerFood;
        text(context, game, trim(status, item.w - 36), item.x + 30, item.y + 20, MUTED);
    }

    private void drawArrayList(GuiGraphicsExtractor context, Minecraft game, HudLayout.Item item) {
        List<String> lines = arrayHud.ordered(widthCallback);
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        int lineHeight = lineHeight();
        for (String line : lines) {
            if (y + fontHeight() > maxY) {
                break;
            }
            fill(context, item.x + 2, y - 1, item.w - 4, lineHeight, 0xB80A0B0D);
            text(context, game, trim(line, item.w - 10), item.x + 6, y, TEXT);
            fill(context, item.x + item.w - 3, y - 1, 2, lineHeight, ACCENT);
            y += lineHeight;
        }
    }

    private void drawKeybinds(GuiGraphicsExtractor context, Minecraft game, HudLayout.Item item) {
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
                text(context, game, trim(binding.label, labelMax), item.x + 5, y, TEXT);
            }
            text(context, game, key, item.x + item.w - 5 - kw, y, ACCENT);
            y += lineHeight;
        }
        List<String> conflicts = keybinds.conflictLabels();
        if (!conflicts.isEmpty() && y + fontHeight() <= maxY) {
            text(context, game, "! conflict", item.x + 5, y, DANGER);
        }
    }

    private void drawKeystrokes(GuiGraphicsExtractor context, Minecraft game, HudLayout.Item item) {
        int x = item.x + 4;
        int y = item.y + 3;
        int cellW = (item.w - 10) / 3;
        int cellH = (item.h - 8) / 5;
        drawKey(context, game, x + cellW, y, cellW - 2, cellH - 1, "W", keys.isPressed("W"));
        y += cellH;
        drawKey(context, game, x, y, cellW - 2, cellH - 1, "A", keys.isPressed("A"));
        drawKey(context, game, x + cellW, y, cellW - 2, cellH - 1, "S", keys.isPressed("S"));
        drawKey(context, game, x + cellW * 2, y, cellW - 2, cellH - 1, "D", keys.isPressed("D"));
        y += cellH;
        drawKey(context, game, x, y, cellW * 2 - 2, cellH - 1, "LMB", keys.isPressed("LMB"));
        drawKey(context, game, x + cellW * 2, y, cellW - 2, cellH - 1, "RMB", keys.isPressed("RMB"));
        y += cellH;
        drawKey(context, game, x, y, cellW * 2 - 2, cellH - 1, "Shift", keys.isPressed("Shift"));
        drawKey(context, game, x + cellW * 2, y, cellW - 2, cellH - 1, "SPC", keys.isPressed("Space"));
    }

    private void drawKey(GuiGraphicsExtractor context, Minecraft game, int x, int y, int w, int h,
                         String label, boolean down) {
        if (w <= 0 || h <= 0) {
            return;
        }
        fill(context, x, y, w, h, down ? ACCENT : 0xFF292B30);
        int tx = x + (w - textWidth(label)) / 2;
        int ty = y + Math.max(0, (h - fontHeight()) / 2);
        text(context, game, label, tx, ty, down ? 0xFF081012 : TEXT);
    }

    private void drawPotions(GuiGraphicsExtractor context, Minecraft game, HudLayout.Item item) {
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
                text(context, game, trim(duration, item.w - 10), item.x + 5, y,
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
                text(context, game, name + level, item.x + 5, y, TEXT);
                text(context, game, duration, right - dw, y, effect.infinite ? ACCENT : MUTED);
            }
            y += lineHeight;
        }
        if (potions.size() == 0) {
            text(context, game, "No effects", item.x + 5, item.y + 8, MUTED);
        }
    }

    private void drawNotifications(GuiGraphicsExtractor context, Minecraft game, HudLayout.Item item) {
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
            text(context, game, message, item.x + 5, y, color);
            y += lineHeight;
        }
        if (notices.pending() > 0) {
            int py = Math.min(y, maxY - fontHeight());
            if (py + fontHeight() <= maxY) {
                text(context, game, "+" + notices.pending() + " queued", item.x + 5, py, MUTED);
            }
        }
    }

    private void drawInventory(GuiGraphicsExtractor context, Minecraft game, HudLayout.Item item) {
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
            fill(context, x, y, cell - 1, cell - 1, 0xFF212329);
            InventoryHud.Slot slot = slots.get(i);
            if (!slot.empty()) {
                int hash = slot.item.hashCode();
                int color = 0xFF000000 | ((0x60 + ((hash >> 16) & 0x5F)) << 16)
                        | ((0x60 + ((hash >> 8) & 0x5F)) << 8)
                        | (0x60 + (hash & 0x5F));
                fill(context, x + 1, y + 1, cell - 3, cell - 3, color);
                if (slot.count > 1 && cell >= 8) {
                    text(context, game, String.valueOf(slot.count), x + 1,
                            y + Math.max(0, cell - fontHeight() - 1), 0xFFFFFFFF);
                }
            }
        }
    }

    private void fill(GuiGraphicsExtractor context, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        // 26.3 fill 参数为 x1,y1,x2,y2（1.21.11 为 x,y,w,h），需转换为右下角。
        // 26.3 fill takes x1,y1,x2,y2 (unlike 1.21.11 x,y,w,h); convert to right/bottom.
        context.fill(x, y, x + w, y + h, color);
    }

    private void text(GuiGraphicsExtractor context, Minecraft game, String value, int x, int y, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        context.text(game.font, value, x, y, color | 0xFF000000);
    }

    private int textWidth(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        return font == null ? value.length() * 6 : font.width(value);
    }

    private int fontHeight() {
        return font == null ? 9 : Math.max(1, font.lineHeight);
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
