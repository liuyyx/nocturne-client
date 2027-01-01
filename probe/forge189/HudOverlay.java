package nocturne;

import nocturne.hud.ArrayListHud;
import nocturne.hud.HudLayout;
import nocturne.hud.InventoryHud;
import nocturne.hud.KeybindHud;
import nocturne.hud.KeystrokesHud;
import nocturne.hud.NotificationHud;
import nocturne.hud.PotionHud;
import nocturne.hud.TargetHud;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.GL_ALL_ATTRIB_BITS;
import static org.lwjgl.opengl.GL11.GL_ALPHA_TEST;
import static org.lwjgl.opengl.GL11.GL_GREATER;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_LIGHTING;
import static org.lwjgl.opengl.GL11.GL_LINE_LOOP;
import static org.lwjgl.opengl.GL11.GL_MODELVIEW;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_PROJECTION;
import static org.lwjgl.opengl.GL11.GL_QUADS;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.glAlphaFunc;
import static org.lwjgl.opengl.GL11.glBegin;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glColor4f;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glEnd;
import static org.lwjgl.opengl.GL11.glLineWidth;
import static org.lwjgl.opengl.GL11.glLoadIdentity;
import static org.lwjgl.opengl.GL11.glMatrixMode;
import static org.lwjgl.opengl.GL11.glOrtho;
import static org.lwjgl.opengl.GL11.glPopAttrib;
import static org.lwjgl.opengl.GL11.glPopMatrix;
import static org.lwjgl.opengl.GL11.glPushAttrib;
import static org.lwjgl.opengl.GL11.glPushMatrix;
import static org.lwjgl.opengl.GL11.glVertex2f;
import static org.lwjgl.opengl.GL11.glVertex2i;

// Forge 1.8.9 HUD 渲染与编辑器适配层；纯逻辑在 nocturne.hud 中。
// Forge 1.8.9 HUD renderer/editor adapter; pure logic lives in nocturne.hud.
public final class HudOverlay {
    private static final int BG = 0x111216;
    private static final int ACCENT = 0x26C69C;
    private static final int TEXT = 0xE6E8EC;
    private static final int MUTED = 0x9AA0A8;
    private static final String[] RUNTIME_IDS = {
            "hudTarget", "hudArrayList", "hudKeybinds", "hudKeystrokes",
            "hudPotions", "hudNotifications", "hudInventory"
    };

    private final Object game;
    private final Object font;
    private final Method drawString;
    private final Method textWidth;
    private final Method resetColor;
    private final Field playerField;
    private final Field worldField;
    private final Method local;
    private final Field screenOpen;
    private final Settings settings;
    private final InventoryRuntime runtime;
    private final Method setUnicodeFlag;
    private final Path stateDir;
    private final boolean productMode;
    private HudBindings productBindings;
    private HudPresenter productPresenter;

    private final HudLayout layout = new HudLayout(640, 360);
    private final TargetHud targetHud = new TargetHud();
    private final ArrayListHud arrayHud = new ArrayListHud();
    private final KeybindHud keybinds = new KeybindHud();
    private final KeystrokesHud keys = new KeystrokesHud();
    private final PotionHud potions = new PotionHud();
    private final NotificationHud notices = new NotificationHud();
    private final InventoryHud inventory = new InventoryHud();

    private final Map<Integer, Boolean> keyPrev = new HashMap<>();
    private boolean layoutLoaded;
    private int scaledW = 640;
    private int scaledH = 360;
    private Object worldRef;
    private boolean hadWorld;
    private String scenario = "normal";
    private boolean chinese;
    private String fixtureTarget = "A";
    private boolean editing;
    private String selected = "target_hud";
    private int dragMode;
    private int dragStartMx;
    private int dragStartMy;
    private int dragStartX;
    private int dragStartY;
    private int dragStartW;
    private int dragStartH;
    private boolean mouseWasDown;
    private boolean loggedLoad;
    private boolean loggedInventoryBound;
    private int lastPotionCount = -1;
    private int lastInventoryOccupied = -1;
    private int lastInventoryTotal = -1;
    private final Map<String, Boolean> moduleStates = new HashMap<>();
    private long lastKeyRead;
    private String cachedOverlayKey = "RSHIFT";
    private Method potionListMethod;
    private Method effectIdMethod;
    private Method effectDurationMethod;
    private Method effectAmplifierMethod;
    private Method effectNameMethod;
    private Method translateMethod;
    private boolean potionReflectionTried;
    private boolean potionReflectionOk;
    private boolean lastFocused;
    private boolean unicodeApplied;
    private boolean unicodeWarned;
    private final String[] runtimeTokens = new String[RUNTIME_IDS.length];
    private boolean keybindsLoaded;
    private String lastMenuKey;
    private int editorKeyCode = Keyboard.KEY_F7;
    private String editorKeyLabel = "F7";
    private String editorKeyToken = "F7";
    private boolean targetReflectionTried;
    private boolean targetReflectionOk;
    private Field mouseOverField;
    private Field entityHitField;
    private Class<?> targetEntityClass;
    private Method targetNameMethod;
    private Method targetNameFallbackMethod;
    private Method targetHealthMethod;
    private Method targetMaxMethod;
    private boolean targetLogWarned;
    private Object lastTargetEntity;
    private String lastTargetId = "";
    private String lastTargetName = "";
    private float lastTargetHealth = -1f;
    private float lastTargetMax = -1f;

    public HudOverlay(Object game, Object font, Method drawString, Method textWidth, Method resetColor,
                      Field playerField, Field worldField, Method local, Field screenOpen,
                      Settings settings, InventoryRuntime runtime) {
        this.game = game;
        this.font = font;
        this.drawString = drawString;
        this.textWidth = textWidth;
        this.resetColor = resetColor;
        this.playerField = playerField;
        this.worldField = worldField;
        this.local = local;
        this.screenOpen = screenOpen;
        this.settings = settings;
        this.runtime = runtime;
        Method unicode = null;
        try {
            unicode = font.getClass().getMethod("func_78264_a", boolean.class);
        } catch (NoSuchMethodException e) {
            try {
                unicode = font.getClass().getMethod("setUnicodeFlag", boolean.class);
            } catch (NoSuchMethodException ignored) {
            }
        }
        this.setUnicodeFlag = unicode;
        String dir = System.getenv("NOCTURNE_STATE");
        this.stateDir = Paths.get(dir == null || dir.isEmpty() ? "hud-state" : dir);
        String sc = System.getenv("NOCTURNE_HUD_SCENARIO");
        if (sc != null && !sc.isEmpty()) {
            scenario = sc;
        }
        chinese = "zh".equalsIgnoreCase(System.getenv("NOCTURNE_HUD_LANG"));
        this.productMode = settings != null
                && System.getenv("NOCTURNE_HUD_SCENARIO") == null
                && System.getenv("NOCTURNE_HUD_TARGET") == null;
        if (!productMode) {
            loadKeybinds();
        }
        setupScenario();
        if (productMode) {
            productBindings = new HudBindings(game, font, drawString, textWidth, resetColor,
                    screenOpen, settings, runtime, stateDir);
            final HudOverlay self = this;
            productPresenter = new HudPresenter(productBindings,
                    new HudCapabilities.InventoryGuard() {
                        @Override
                        public boolean inventoryFaulted() {
                            return runtime != null
                                    && runtime.isFaulted(InventoryRuntime.Module.HUD_INVENTORY);
                        }

                        @Override
                        public void inventoryFault(RuntimeException error) {
                            if (runtime != null) {
                                runtime.fault(InventoryRuntime.Module.HUD_INVENTORY, error, () -> {
                                    if (self.productPresenter != null) {
                                        self.productPresenter.clearInventory();
                                    }
                                    if (self.productBindings != null) {
                                        self.productBindings.resetInventoryLog();
                                    }
                                });
                            }
                        }
                    });
        } else if (settings != null) {
            ensureDefaultKeybinds();
        }
        refreshEditorKey();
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
            for (KeybindHud.Binding b : loaded.bindings()) {
                keybinds.add(b.action, b.label, b.key);
            }
            keybindsLoaded = true;
        } catch (Exception e) {
            System.out.println("[Nocturne] hud keybinds load failed: " + e);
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
        String menu = overlayKeyLabel();
        if (!hasBinding("menu")) {
            keybinds.add("menu", "Menu", menu);
            lastMenuKey = menu;
        }
        if (!hasBinding("editor")) {
            keybinds.add("editor", "HUD editor", "F7");
        }
        if (!hasBinding("language")) {
            keybinds.add("language", "Language", "F9");
        }
    }

    private void refreshEditorKey() {
        String key = productPresenter != null
                ? productPresenter.keyFor("editor", "F7")
                : keybinds.keyFor("editor", "F7");
        if (key.equals(editorKeyToken)) {
            return;
        }
        editorKeyToken = key;
        int code = Keyboard.getKeyIndex(KeybindHud.lwjglKeyName(key));
        if (code == Keyboard.KEY_NONE) {
            editorKeyCode = Keyboard.KEY_F7;
            editorKeyLabel = "F7";
            if (productPresenter != null) {
                productPresenter.setEditorKeyLabel(editorKeyLabel);
            }
            System.out.println("[Nocturne] hud editor key invalid=" + key + " fallback=F7");
            return;
        }
        editorKeyCode = code;
        editorKeyLabel = key;
        if (productPresenter != null) {
            productPresenter.setEditorKeyLabel(editorKeyLabel);
        }
        System.out.println("[Nocturne] hud editor key=" + key + " code=" + code);
    }

    private void setupScenario() {
        if (settings != null && System.getenv("NOCTURNE_HUD_SCENARIO") == null
                && System.getenv("NOCTURNE_HUD_TARGET") == null) {
            scenario = "product";
            fixtureTarget = "player";
            System.out.println("[Nocturne] hud product mode target=real-player");
            return;
        }
        List<ArrayListHud.Entry> entries = new ArrayList<>();
        entries.add(new ArrayListHud.Entry("inventory", "Inventory HUD", "背包 HUD", true));
        entries.add(new ArrayListHud.Entry("array", "ArrayList", "列表", true));
        entries.add(new ArrayListHud.Entry("aura", "Aura", "光环", true));
        entries.add(new ArrayListHud.Entry("sword", "sword", "剑", true));
        entries.add(new ArrayListHud.Entry("words", "words", "文字", true));
        if ("boundary".equals(scenario)) {
            entries.add(new ArrayListHud.Entry("long", "Long Module Name Exceeding", "超长模块名称", true));
        }
        arrayHud.setEntries(entries);
        if (!keybindsLoaded) {
            keybinds.add("sprint", "Sprint", "R");
            keybinds.add("array", "ArrayList", "Insert");
            keybinds.add("menu", "Menu", "Right Shift");
            if ("boundary".equals(scenario)) {
                keybinds.rebind("sprint", "V");
                keybinds.rebind("menu", "V");
                keybinds.unbind("array");
            }
        }
        if ("normal".equals(scenario)) {
            potions.add("speed", "Speed", 1, 1300, false);
            potions.add("night", "Night Vision", 0, 0, true);
            notices.push("ready", "Nocturne HUD ready", "info", false, 300f);
            notices.push("target", "Target A online", "success", false, 300f);
        } else if ("boundary".equals(scenario)) {
            potions.add("fatigue", "Mining Fatigue", 2, 300, false);
            potions.add("night", "Night Vision", 0, 0, true);
            for (int i = 0; i < 20; i++) {
                notices.push("n" + i, "Notification " + i + " with a long readable payload",
                    i % 2 == 0 ? "info" : "warn", i == 0 || i == 1, 8f);
            }
            notices.push("n0", "Notification 0 merged duplicate", "info", false, 8f);
        } else if ("disabled".equals(scenario)) {
            for (String id : HudLayout.IDS) {
                layout.setEnabled(id, false);
            }
        }
        String disabled = System.getenv("NOCTURNE_HUD_DISABLE");
        if (disabled != null && !disabled.isEmpty()) {
            for (String id : disabled.split(",")) {
                layout.setEnabled(id.trim(), false);
            }
        }
        String lang = System.getenv("NOCTURNE_HUD_LANG");
        if (lang != null) {
            chinese = "zh".equalsIgnoreCase(lang);
        }
        arrayHud.setChinese(chinese);
        String target = System.getenv("NOCTURNE_HUD_TARGET");
        if (target != null && !target.isEmpty()) {
            fixtureTarget = target;
        } else {
            fixtureTarget = "boundary".equals(scenario) ? "B" : "A";
        }
        if ("disabled".equals(scenario)) {
            fixtureTarget = "none";
        }
        System.out.println("[Nocturne] hud fixture scenario=" + scenario
            + " target=" + fixtureTarget + " notices=" + notices.active()
            + " pending=" + notices.pending() + " potions=" + potions.size()
            + " keybinds=" + keybinds.bindings().size()
            + " conflicts=" + keybinds.conflictLabels().size());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) throws ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Object world = worldField.get(game);
        Object player = playerField.get(game);
        boolean inWorld = world != null && player != null;
        boolean single = inWorld && (Boolean) local.invoke(game);
        if (productMode) {
            tickProduct(world, player, inWorld, single);
            return;
        }
        if (!inWorld || !single) {
            clearHudRuntime();
            keys.setFocused(false);
            if (worldRef != null) {
                targetHud.setWorld("");
                resetTargetTracking();
                inventory.clear();
                lastInventoryOccupied = -1;
                lastInventoryTotal = -1;
                worldRef = null;
                hadWorld = false;
                System.out.println("[Nocturne] hud left world: cleared target/inventory");
            }
            return;
        }
        if (world != worldRef) {
            boolean previous = hadWorld;
            worldRef = world;
            hadWorld = true;
            targetHud.setWorld("w" + System.identityHashCode(world));
            resetTargetTracking();
            inventory.clear();
            lastInventoryOccupied = -1;
            lastInventoryTotal = -1;
            if (previous) {
                if (settings == null) {
                    fixtureTarget = "none";
                }
                targetHud.setTarget(null);
                System.out.println("[Nocturne] hud world changed: cleared target/inventory");
            }
        }
        boolean focused = Display.isActive() && screenOpen.get(game) == null;
        keys.setFocused(focused);
        if (focused != lastFocused) {
            lastFocused = focused;
            System.out.println("[Nocturne] hud keystrokes focused=" + focused);
        }
        if (focused) {
            updateKeystrokes();
        }
        updateModules();
        updatePotions(player);
        updateTarget(player);
        updateInventoryIsolated(player);
        targetHud.update(0.05f);
        int noticesBefore = notices.active();
        notices.tick(0.05f);
        if (notices.active() != noticesBefore) {
            System.out.println("[Nocturne] hud notices active=" + notices.active()
                + " pending=" + notices.pending());
            if (notices.active() == 0) {
                System.out.println("[Nocturne] hud notices cleared");
            }
        }
        if (!editing && "boundary".equals(scenario)) {
            potions.tick(1);
            if (potions.size() != lastPotionCount) {
                lastPotionCount = potions.size();
                System.out.println("[Nocturne] hud potions active=" + lastPotionCount);
            }
        }
        handleKeys(single, focused);
        if (editing) {
            handleEditorMouse();
        }
    }

    private void tickProduct(Object world, Object player, boolean inWorld, boolean single)
            throws ReflectiveOperationException {
        boolean renderable = inWorld && single;
        productBindings.updateContext(world, player, renderable);
        boolean focused = renderable && Display.isActive() && screenOpen.get(game) == null;
        productBindings.setFocused(focused);
        if (!renderable) {
            productPresenter.tick();
            productPresenter.leaveWorld();
            productBindings.resetInventoryLog();
            if (worldRef != null) {
                worldRef = null;
                hadWorld = false;
                System.out.println("[Nocturne] hud left world: cleared target/inventory");
            }
            return;
        }
        if (world != worldRef) {
            boolean previous = hadWorld;
            worldRef = world;
            hadWorld = true;
            productBindings.resetInventoryLog();
            if (previous) {
                System.out.println("[Nocturne] hud world changed: cleared target/inventory");
            }
        }
        productPresenter.tick();
        handleProductKeys(single, focused);
        if (productPresenter.editing()) {
            handleEditorMouse();
        }
    }

    private void handleProductKeys(boolean single, boolean focused)
            throws ReflectiveOperationException {
        if (pressed(editorKeyCode) && single && screenOpen.get(game) == null) {
            if (!productPresenter.editing()) {
                productPresenter.beginEdit();
                selected = productPresenter.selected();
                System.out.println("[Nocturne] hud editor open");
            } else {
                productPresenter.saveLayout();
                productPresenter.commitEdit();
                System.out.println("[Nocturne] hud editor saved");
            }
        }
        if (pressed(Keyboard.KEY_F9) && single) {
            productBindings.toggleChinese();
            System.out.println("[Nocturne] hud language "
                    + (productBindings.chinese() ? "zh" : "en"));
        }
        if (pressed(Keyboard.KEY_F12) && single) {
            productPresenter.pushNotice("burst" + System.nanoTime(),
                    "Burst notification with readable payload", "info", false, 4f);
            System.out.println("[Nocturne] hud notice burst visible="
                    + productPresenter.noticesVisible() + " pending="
                    + productPresenter.noticesPending());
        }
        if (!productPresenter.editing()) {
            return;
        }
        if (pressed(Keyboard.KEY_ESCAPE)) {
            productPresenter.cancelEdit();
            dragMode = 0;
            System.out.println("[Nocturne] hud editor cancelled");
            return;
        }
        if (pressed(Keyboard.KEY_R)) {
            productPresenter.resetLayout();
            System.out.println("[Nocturne] hud layout reset");
        }
        if (pressed(Keyboard.KEY_G)) {
            productPresenter.toggleSelected();
            System.out.println("[Nocturne] hud toggle " + productPresenter.selected()
                    + "=" + productPresenter.selectedEnabled());
        }
        if (pressed(Keyboard.KEY_LBRACKET)) {
            productPresenter.lowerSelected();
        }
        if (pressed(Keyboard.KEY_RBRACKET)) {
            productPresenter.raiseSelected();
        }
        if (pressed(Keyboard.KEY_UP)) {
            productPresenter.nudgeSelected(0, -4);
        }
        if (pressed(Keyboard.KEY_DOWN)) {
            productPresenter.nudgeSelected(0, 4);
        }
        if (pressed(Keyboard.KEY_LEFT)) {
            productPresenter.nudgeSelected(-4, 0);
        }
        if (pressed(Keyboard.KEY_RIGHT)) {
            productPresenter.nudgeSelected(4, 0);
        }
        if ((Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))
                && pressed(Keyboard.KEY_S)) {
            productPresenter.saveLayout();
        }
    }

    private void updateKeystrokes() {
        boolean w = Keyboard.isKeyDown(Keyboard.KEY_W);
        boolean a = Keyboard.isKeyDown(Keyboard.KEY_A);
        boolean s = Keyboard.isKeyDown(Keyboard.KEY_S);
        boolean d = Keyboard.isKeyDown(Keyboard.KEY_D);
        boolean space = Keyboard.isKeyDown(Keyboard.KEY_SPACE);
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)
            || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        boolean lmb = Mouse.isButtonDown(0);
        boolean rmb = Mouse.isButtonDown(1);
        setKey("W", w);
        setKey("A", a);
        setKey("S", s);
        setKey("D", d);
        setKey("Space", space);
        setKey("Shift", shift);
        setKey("LMB", lmb);
        setKey("RMB", rmb);
    }

    private void setKey(String name, boolean down) {
        if (down) {
            keys.press(name);
        } else {
            keys.release(name);
        }
    }

    private void reportHudRuntime(int slot, boolean enabled) {
        String token = enabled ? "active" : null;
        if (slot == 6 && runtime != null) {
            runtime.reportModuleToken(InventoryRuntime.Module.HUD_INVENTORY, token);
            return;
        }
        if (settings == null) {
            return;
        }
        String previous = runtimeTokens[slot];
        if (token == null ? previous == null : token.equals(previous)) {
            return;
        }
        runtimeTokens[slot] = token;
        settings.runtime(RUNTIME_IDS[slot], token);
    }

    private void clearHudRuntime() {
        if (runtime != null) {
            runtime.reportModuleToken(InventoryRuntime.Module.HUD_INVENTORY, null);
        }
        for (int i = 0; i < runtimeTokens.length; i++) {
            if (runtimeTokens[i] != null) {
                runtimeTokens[i] = null;
                if (!(i == 6 && runtime != null) && settings != null) {
                    settings.runtime(RUNTIME_IDS[i], null);
                }
            }
        }
    }

    private void updateModules() {
        if (settings == null) {
            return;
        }
        List<ArrayListHud.Entry> entries = new ArrayList<>();
        addModule(entries, "killaura", "Kill Aura", "杀戮光环", "killAura", false);
        addModule(entries, "scaffold", "Scaffold", "自动搭路", "scaffold", false);
        addModule(entries, "stealer", "Chest Stealer", "自动取物", "stealer", false);
        addModule(entries, "invmanager", "Inventory Manager", "背包整理", "invManager", false);
        addModule(entries, "names", "Name Tags", "名称标签", "names", false);
        addModule(entries, "esp", "ESP", "可见框", "worldEsp", false);
        addModule(entries, "traj", "Trajectories", "投掷物预览", "worldTraj", false);
        addModule(entries, "ore", "Ore ESP", "可见矿物", "worldOre", false);
        arrayHud.setEntries(entries);
        String menuKey = overlayKeyLabel();
        if (!menuKey.equals(lastMenuKey)) {
            keybinds.add("menu", "Menu", menuKey);
            lastMenuKey = menuKey;
        }
        boolean target = settings.flag("hudTarget", true);
        boolean array = settings.flag("hudArrayList", true);
        boolean binds = settings.flag("hudKeybinds", true);
        boolean strokes = settings.flag("hudKeystrokes", true);
        boolean potion = settings.flag("hudPotions", true);
        boolean notification = settings.flag("hudNotifications", true);
        boolean inventory = settings.flag("hudInventory", true);
        setHudEnabled("target_hud", target);
        setHudEnabled("array_list", array);
        setHudEnabled("keybinds", binds);
        setHudEnabled("keystrokes", strokes);
        setHudEnabled("potion_hud", potion);
        setHudEnabled("notifications", notification);
        setHudEnabled("inventory_hud", inventory);
        reportHudRuntime(0, target);
        reportHudRuntime(1, array);
        reportHudRuntime(2, binds);
        reportHudRuntime(3, strokes);
        reportHudRuntime(4, potion);
        reportHudRuntime(5, notification);
        reportHudRuntime(6, inventory);
    }

    private void updatePotions(Object player) {
        if (settings == null) {
            return;
        }
        if (!potionReflectionTried) {
            potionReflectionTried = true;
            try {
                for (Method method : player.getClass().getMethods()) {
                    if (method.getParameterCount() == 0
                            && (method.getName().equals("func_70651_bq")
                                || method.getName().equals("getActivePotionEffects"))) {
                        potionListMethod = method;
                        break;
                    }
                }
                potionReflectionOk = potionListMethod != null;
            } catch (Exception error) {
                potionReflectionOk = false;
                System.out.println("[Nocturne] hud potions unavailable: " + error);
            }
        }
        if (!potionReflectionOk) {
            return;
        }
        try {
            Object value = potionListMethod.invoke(player);
            potions.clear();
            if (value instanceof java.util.Collection<?>) {
                for (Object effect : (java.util.Collection<?>) value) {
                    discoverPotionMethods(effect.getClass());
                    if (effectIdMethod == null || effectDurationMethod == null
                            || effectAmplifierMethod == null) {
                        continue;
                    }
                    int id = ((Number) effectIdMethod.invoke(effect)).intValue();
                    int duration = ((Number) effectDurationMethod.invoke(effect)).intValue();
                    int amplifier = ((Number) effectAmplifierMethod.invoke(effect)).intValue();
                    String name = effectNameMethod == null
                            ? "Potion #" + id : String.valueOf(effectNameMethod.invoke(effect));
                    if (translateMethod == null) {
                        try {
                            translateMethod = Class.forName("net.minecraft.util.StatCollector")
                                    .getMethod("func_74838_a", String.class);
                        } catch (ReflectiveOperationException ignored) {
                        }
                    }
                    if (translateMethod != null) {
                        try {
                            String translated = (String) translateMethod.invoke(null, name);
                            if (translated != null && !translated.isEmpty()) {
                                name = translated;
                            }
                        } catch (ReflectiveOperationException ignored) {
                        }
                    }
                    if (duration > 0) {
                        potions.add(String.valueOf(id), name, amplifier, duration, false);
                    }
                }
            }
            int active = potions.size();
            if (active != lastPotionCount) {
                lastPotionCount = active;
                System.out.println("[Nocturne] hud potions active=" + active);
            }
        } catch (Exception error) {
            potionReflectionOk = false;
            System.out.println("[Nocturne] hud potions unavailable: " + error);
        }
    }

    private void discoverPotionMethods(Class<?> type) {
        for (Method method : type.getMethods()) {
            if (method.getParameterCount() != 0) {
                continue;
            }
            String name = method.getName();
            if (method.getReturnType() == int.class
                    && (name.equals("func_76456_a") || name.equals("getPotionID"))) {
                effectIdMethod = method;
            } else if (method.getReturnType() == int.class
                    && (name.equals("func_76459_b") || name.equals("getDuration"))) {
                effectDurationMethod = method;
            } else if (method.getReturnType() == int.class
                    && (name.equals("func_76458_c") || name.equals("getAmplifier"))) {
                effectAmplifierMethod = method;
            } else if (method.getReturnType() == String.class
                    && (name.equals("func_76453_d") || name.equals("getEffectName"))) {
                effectNameMethod = method;
            }
        }
    }

    private void addModule(List<ArrayListHud.Entry> entries, String id, String en, String zh,
                           String setting, boolean fallback) {
        boolean enabled = settings.flag(setting, fallback);
        entries.add(new ArrayListHud.Entry(id, en, zh, enabled));
        Boolean previous = moduleStates.put(id, enabled);
        if (previous != null && previous != enabled) {
            notices.push("module-" + id, en + (enabled ? " enabled" : " disabled"),
                    enabled ? "success" : "info", false, 3.5f);
        }
    }

    private String overlayKeyLabel() {
        long now = System.currentTimeMillis();
        if (now - lastKeyRead < 1000) {
            return cachedOverlayKey;
        }
        lastKeyRead = now;
        try {
            Path key = stateDir.resolve("overlay-key");
            if (Files.exists(key) && Files.size(key) <= 32) {
                String value = new String(Files.readAllBytes(key),
                        java.nio.charset.StandardCharsets.US_ASCII).trim();
                if (!value.isEmpty()) {
                    cachedOverlayKey = value;
                }
            }
        } catch (Exception ignored) {
        }
        return cachedOverlayKey;
    }

    private void setHudEnabled(String id, boolean enabled) {
        HudLayout.Item item = layout.item(id);
        if (item != null && item.enabled != enabled) {
            item.enabled = enabled;
        }
    }

    private void updateTarget(Object player) throws ReflectiveOperationException {
        if ("none".equals(fixtureTarget) && settings == null) {
            targetHud.setTarget(null);
            return;
        }
        if ("B".equals(fixtureTarget)) {
            targetHud.setTarget(new TargetHud.Target("B", "BartholomewLongName", "B", 0f, 40f));
            return;
        }
        if ("A".equals(fixtureTarget)) {
            targetHud.setTarget(new TargetHud.Target("A", "Aria", "A", 14f, 20f));
            return;
        }
        if ("product".equals(scenario)) {
            updateProductTarget(player);
            return;
        }
        updateSelfTarget(player);
    }

    private void updateProductTarget(Object player) {
        if (!discoverTargetFields()) {
            updateSelfTarget(player);
            return;
        }
        Object target = null;
        try {
            Object mouseOver = mouseOverField.get(game);
            if (mouseOver != null) {
                Object hit = entityHitField.get(mouseOver);
                if (hit != null && hit != player) {
                    target = hit;
                }
            }
        } catch (Exception error) {
            targetReflectionOk = false;
            if (!targetLogWarned) {
                targetLogWarned = true;
                System.out.println("[Nocturne] hud target unavailable: " + error);
            }
            updateSelfTarget(player);
            return;
        }
        if (target == null) {
            clearTarget();
            return;
        }
        if (target.getClass() != targetEntityClass) {
            resolveTargetMethods(target.getClass());
        }
        if (targetHealthMethod == null || targetMaxMethod == null) {
            clearTarget();
            return;
        }
        try {
            float health = ((Number) targetHealthMethod.invoke(target)).floatValue();
            float max = ((Number) targetMaxMethod.invoke(target)).floatValue();
            Method nameMethod = targetNameMethod != null ? targetNameMethod : targetNameFallbackMethod;
            String name = nameMethod == null
                    ? target.getClass().getSimpleName() : String.valueOf(nameMethod.invoke(target));
            String id = "target-" + System.identityHashCode(target);
            if (target != lastTargetEntity || !id.equals(lastTargetId)
                    || !name.equals(lastTargetName) || health != lastTargetHealth
                    || max != lastTargetMax) {
                lastTargetEntity = target;
                lastTargetId = id;
                lastTargetName = name;
                lastTargetHealth = health;
                lastTargetMax = max;
                targetHud.setTarget(new TargetHud.Target(id, name, name, health, max));
            }
        } catch (Exception error) {
            if (!targetLogWarned) {
                targetLogWarned = true;
                System.out.println("[Nocturne] hud target unavailable: " + error);
            }
            clearTarget();
        }
    }

    private boolean discoverTargetFields() {
        if (targetReflectionTried) {
            return targetReflectionOk;
        }
        targetReflectionTried = true;
        try {
            mouseOverField = findField(game.getClass(), "field_71476_x");
            if (mouseOverField == null) {
                throw new NoSuchFieldException("field_71476_x");
            }
            Class<?> mop = mouseOverField.getType();
            if (!mop.getSimpleName().contains("MovingObjectPosition")) {
                mouseOverField = null;
                throw new NoSuchFieldException("field_71476_x type " + mop.getName());
            }
            mouseOverField.setAccessible(true);
            entityHitField = findField(mop, "field_72308_g");
            if (entityHitField == null) {
                throw new NoSuchFieldException("field_72308_g");
            }
            entityHitField.setAccessible(true);
            targetReflectionOk = true;
        } catch (Exception error) {
            targetReflectionOk = false;
            if (!targetLogWarned) {
                targetLogWarned = true;
                System.out.println("[Nocturne] hud target unavailable: " + error);
            }
        }
        return targetReflectionOk;
    }

    private static Field findField(Class<?> type, String name) {
        Class<?> cls = type;
        while (cls != null) {
            try {
                return cls.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private void resolveTargetMethods(Class<?> type) {
        targetEntityClass = type;
        targetNameMethod = findMethod(type, "func_70005_c_");
        targetNameFallbackMethod = findMethod(type, "func_95999_t");
        targetHealthMethod = findMethod(type, "func_110143_aJ");
        targetMaxMethod = findMethod(type, "func_110138_aP");
    }

    private static Method findMethod(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private void updateSelfTarget(Object player) {
        String name = "Player";
        float health = 20f;
        float max = 20f;
        try {
            if (player.getClass() != targetEntityClass) {
                resolveTargetMethods(player.getClass());
            }
            Method nameMethod = targetNameMethod != null ? targetNameMethod : targetNameFallbackMethod;
            if (nameMethod != null) {
                name = String.valueOf(nameMethod.invoke(player));
            }
            if (targetHealthMethod != null && targetMaxMethod != null) {
                health = ((Number) targetHealthMethod.invoke(player)).floatValue();
                max = ((Number) targetMaxMethod.invoke(player)).floatValue();
            }
        } catch (Exception ignored) {
        }
        if (player != lastTargetEntity || !"player".equals(lastTargetId)
                || !name.equals(lastTargetName) || health != lastTargetHealth
                || max != lastTargetMax) {
            lastTargetEntity = player;
            lastTargetId = "player";
            lastTargetName = name;
            lastTargetHealth = health;
            lastTargetMax = max;
            targetHud.setTarget(new TargetHud.Target("player", name, name, health, max));
        }
    }

    private void resetTargetTracking() {
        lastTargetEntity = null;
        lastTargetId = "";
        lastTargetName = "";
        lastTargetHealth = -1f;
        lastTargetMax = -1f;
    }

    private void clearTarget() {
        resetTargetTracking();
        if (targetHud.current() != null) {
            targetHud.setTarget(null);
        }
    }

    private void updateInventoryIsolated(Object player) {
        if (runtime == null || runtime.isFaulted(InventoryRuntime.Module.HUD_INVENTORY)) {
            return;
        }
        try {
            updateInventory(player);
        } catch (RuntimeException error) {
            runtime.fault(InventoryRuntime.Module.HUD_INVENTORY, error,
                    this::resetInventoryState);
        }
    }

    private void updateInventory(Object player) {
        if (runtime == null) {
            return;
        }
        if (!loggedInventoryBound) {
            loggedInventoryBound = true;
            System.out.println("[Nocturne] hud inventory bound");
        }
        InventoryRuntime.ConfirmedView confirmed = runtime.confirmed();
        boolean available = confirmed.available();
        List<InventoryHud.Slot> slots = new ArrayList<>();
        for (int i = 0; i < InventoryHud.SLOTS; i++) {
            InventoryCapabilities.Item item = available ? confirmed.slot(i) : null;
            if (item == null || item.empty || item.count <= 0) {
                slots.add(new InventoryHud.Slot("", 0));
            } else {
                slots.add(new InventoryHud.Slot(item.display, item.count));
            }
        }
        inventory.setInventory(slots);
        int occupied = inventory.occupied();
        int total = inventory.totalItems();
        if (occupied != lastInventoryOccupied || total != lastInventoryTotal) {
            lastInventoryOccupied = occupied;
            lastInventoryTotal = total;
            System.out.println("[Nocturne] hud inventory occupied=" + occupied + " total=" + total);
        }
    }

    private void resetInventoryState() {
        inventory.clear();
        lastInventoryOccupied = -1;
        lastInventoryTotal = -1;
    }

    private boolean pressed(int key) {
        boolean down = Keyboard.isKeyDown(key);
        boolean was = Boolean.TRUE.equals(keyPrev.get(key));
        keyPrev.put(key, down);
        return down && !was;
    }

    private void handleKeys(boolean single, boolean focused) throws ReflectiveOperationException {
        if (pressed(editorKeyCode) && single && screenOpen.get(game) == null) {
            if (!editing) {
                layout.beginEdit();
                editing = true;
                selected = "target_hud";
                System.out.println("[Nocturne] hud editor open");
            } else {
                saveLayout();
                layout.commitEdit();
                editing = false;
                System.out.println("[Nocturne] hud editor saved");
            }
        }
        if (settings == null && pressed(Keyboard.KEY_F10) && single) {
            if ("A".equals(fixtureTarget)) {
                fixtureTarget = "B";
            } else if ("B".equals(fixtureTarget)) {
                fixtureTarget = "none";
            } else {
                fixtureTarget = "A";
            }
            System.out.println("[Nocturne] hud target " + fixtureTarget);
        }
        if (pressed(Keyboard.KEY_F9) && single) {
            chinese = !chinese;
            arrayHud.setChinese(chinese);
            System.out.println("[Nocturne] hud language " + (chinese ? "zh" : "en"));
        }
        if (pressed(Keyboard.KEY_F12) && single) {
            notices.push("burst" + System.nanoTime(), "Burst notification with readable payload",
                "info", false, 4f);
            System.out.println("[Nocturne] hud notice burst visible="
                + notices.visible().size() + " pending=" + notices.pending());
        }
        if (!editing) {
            return;
        }
        if (pressed(Keyboard.KEY_ESCAPE)) {
            layout.cancelEdit();
            editing = false;
            dragMode = 0;
            System.out.println("[Nocturne] hud editor cancelled");
            return;
        }
        if (pressed(Keyboard.KEY_R)) {
            layout.resetDefaults();
            System.out.println("[Nocturne] hud layout reset");
        }
        if (pressed(Keyboard.KEY_G)) {
            layout.toggle(selected);
            System.out.println("[Nocturne] hud toggle " + selected + "=" + layout.item(selected).enabled);
        }
        if (pressed(Keyboard.KEY_LBRACKET)) {
            layout.lower(selected);
        }
        if (pressed(Keyboard.KEY_RBRACKET)) {
            layout.raise(selected);
        }
        if (pressed(Keyboard.KEY_UP)) {
            layout.nudge(selected, 0, -4);
        }
        if (pressed(Keyboard.KEY_DOWN)) {
            layout.nudge(selected, 0, 4);
        }
        if (pressed(Keyboard.KEY_LEFT)) {
            layout.nudge(selected, -4, 0);
        }
        if (pressed(Keyboard.KEY_RIGHT)) {
            layout.nudge(selected, 4, 0);
        }
        if ((Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))
                && pressed(Keyboard.KEY_S)) {
            saveLayout();
        }
    }

    private void handleEditorMouse() {
        if (productMode) {
            handleProductEditorMouse();
            return;
        }
        if (scaledW <= 0 || scaledH <= 0 || Display.getWidth() <= 0 || Display.getHeight() <= 0) {
            return;
        }
        int mx = Mouse.getX() * scaledW / Display.getWidth();
        int my = scaledH - 1 - Mouse.getY() * scaledH / Display.getHeight();
        boolean down = Mouse.isButtonDown(0);
        if (down && !mouseWasDown) {
            HudLayout.Item hit = layout.hit(mx, my);
            if (hit != null) {
                selected = hit.id;
                layout.raise(selected);
                dragStartMx = mx;
                dragStartMy = my;
                if (mx >= hit.x + hit.w - 8 && my >= hit.y + hit.h - 8) {
                    dragMode = 2;
                    dragStartW = hit.w;
                    dragStartH = hit.h;
                } else {
                    dragMode = 1;
                    dragStartX = hit.x;
                    dragStartY = hit.y;
                }
            } else {
                dragMode = 0;
            }
        } else if (down && dragMode != 0 && selected != null) {
            int dx = mx - dragStartMx;
            int dy = my - dragStartMy;
            if (dragMode == 1) {
                layout.moveTo(selected, dragStartX + dx, dragStartY + dy);
            } else {
                layout.resizeTo(selected, dragStartW + dx, dragStartH + dy);
            }
        } else if (!down) {
            dragMode = 0;
        }
        mouseWasDown = down;
    }

    private void handleProductEditorMouse() {
        if (scaledW <= 0 || scaledH <= 0 || Display.getWidth() <= 0 || Display.getHeight() <= 0) {
            return;
        }
        int mx = Mouse.getX() * scaledW / Display.getWidth();
        int my = scaledH - 1 - Mouse.getY() * scaledH / Display.getHeight();
        boolean down = Mouse.isButtonDown(0);
        if (down && !mouseWasDown) {
            HudLayout.Item hit = productPresenter.hit(mx, my);
            if (hit != null) {
                selected = hit.id;
                productPresenter.setSelected(selected);
                productPresenter.raiseItem(selected);
                dragStartMx = mx;
                dragStartMy = my;
                if (mx >= hit.x + hit.w - 8 && my >= hit.y + hit.h - 8) {
                    dragMode = 2;
                    dragStartW = hit.w;
                    dragStartH = hit.h;
                } else {
                    dragMode = 1;
                    dragStartX = hit.x;
                    dragStartY = hit.y;
                }
            } else {
                dragMode = 0;
            }
        } else if (down && dragMode != 0 && selected != null) {
            int dx = mx - dragStartMx;
            int dy = my - dragStartMy;
            if (dragMode == 1) {
                productPresenter.moveItem(selected, dragStartX + dx, dragStartY + dy);
            } else {
                productPresenter.resizeItem(selected, dragStartW + dx, dragStartH + dy);
            }
        } else if (!down) {
            dragMode = 0;
        }
        mouseWasDown = down;
    }

    private void saveLayout() {
        if (productMode) {
            if (productPresenter != null) {
                productPresenter.saveLayout();
            }
            return;
        }
        try {
            Files.createDirectories(stateDir);
            layout.save(stateDir.resolve("hud.conf"));
            keybinds.save(stateDir.resolve("hud-keybinds.conf"));
            System.out.println("[Nocturne] hud saved " + stateDir.resolve("hud.conf"));
        } catch (Exception e) {
            System.out.println("[Nocturne] hud save failed: " + e);
        }
    }

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        int sw = scaled(event.resolution, "func_78326_a", "a", Display.getWidth());
        int sh = scaled(event.resolution, "func_78328_b", "b", Display.getHeight());
        if (sw <= 0 || sh <= 0) {
            return;
        }
        scaledW = sw;
        scaledH = sh;
        if (productMode) {
            renderProduct();
            return;
        }
        if (!layoutLoaded) {
            layoutLoaded = true;
            Path path = stateDir.resolve("hud.conf");
            try {
                HudLayout loaded = HudLayout.load(path, sw, sh);
                replaceLayout(loaded);
                if (!loggedLoad) {
                    loggedLoad = true;
                    System.out.println("[Nocturne] hud layout loaded " + (Files.exists(path) ? path : "defaults"));
                }
            } catch (Exception e) {
                System.out.println("[Nocturne] hud layout load failed: " + e);
            }
        } else {
            layout.ensure(sw, sh);
        }
        draw();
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

    private static int scaled(Object resolution, String srg, String notch, int fallback) {
        if (resolution != null) {
            try {
                Method method = resolution.getClass().getMethod(srg);
                return ((Number) method.invoke(resolution)).intValue();
            } catch (Exception ignored) {
            }
            try {
                Method method = resolution.getClass().getMethod(notch);
                return ((Number) method.invoke(resolution)).intValue();
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private void applyUnicode(boolean value) {
        if (setUnicodeFlag == null || unicodeApplied == value) {
            return;
        }
        try {
            setUnicodeFlag.invoke(font, value);
            unicodeApplied = value;
            System.out.println("[Nocturne] hud unicode=" + value);
        } catch (ReflectiveOperationException e) {
            if (!unicodeWarned) {
                unicodeWarned = true;
                System.out.println("[Nocturne] hud unicode unavailable: " + e);
            }
        }
    }

    private void renderProduct() {
        applyUnicode(productBindings.chinese());
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glMatrixMode(GL_PROJECTION);
        glPushMatrix();
        glLoadIdentity();
        glOrtho(0, scaledW, scaledH, 0, -1, 1);
        glMatrixMode(GL_MODELVIEW);
        glPushMatrix();
        glLoadIdentity();
        try {
            glDisable(GL_LIGHTING);
            glDisable(GL_DEPTH_TEST);
            glDisable(GL_ALPHA_TEST);
            glDisable(GL_CULL_FACE);
            glDepthMask(false);
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            productPresenter.render(scaledW, scaledH);
        } finally {
            glPopMatrix();
            glMatrixMode(GL_PROJECTION);
            glPopMatrix();
            glMatrixMode(GL_MODELVIEW);
            glPopAttrib();
        }
    }

    private void draw() {
        applyUnicode(chinese);
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glMatrixMode(GL_PROJECTION);
        glPushMatrix();
        glLoadIdentity();
        glOrtho(0, scaledW, scaledH, 0, -1, 1);
        glMatrixMode(GL_MODELVIEW);
        glPushMatrix();
        glLoadIdentity();
        try {
            glDisable(GL_LIGHTING);
            glDisable(GL_DEPTH_TEST);
            glDisable(GL_ALPHA_TEST);
            glDisable(GL_CULL_FACE);
            glDepthMask(false);
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            for (HudLayout.Item item : layout.ordered()) {
                if (!item.enabled && !editing) {
                    continue;
                }
                if (!item.enabled) {
                    rect(item.x, item.y, item.w, item.h, 0.15f, 0.16f, 0.18f, 0.45f);
                } else {
                    drawComponent(item);
                }
                if (editing) {
                    boolean sel = item.id.equals(selected);
                    outline(item.x, item.y, item.w, item.h, sel ? ACCENT : 0x70757C, sel ? 2 : 1);
                    if (sel) {
                        rect(item.x + item.w - 6, item.y + item.h - 6, 6, 6, 0.15f, 0.78f, 0.61f, 0.95f);
                    }
                }
            }
            if (editing) {
                rect(4, scaledH - 18, scaledW - 8, 14, 0.04f, 0.05f, 0.06f, 0.86f);
                text(editorKeyLabel
                    + " save  Esc cancel  R reset  G toggle  [ ] layer  arrows nudge  drag/resize  selected="
                    + selected, 8, scaledH - 14, ACCENT);
            }
        } finally {
            glPopMatrix();
            glMatrixMode(GL_PROJECTION);
            glPopMatrix();
            glMatrixMode(GL_MODELVIEW);
            glPopAttrib();
        }
    }

    private void drawComponent(HudLayout.Item item) {
        if ("target_hud".equals(item.id)
                && targetHud.current() == null && !targetHud.isShowingEmpty()) {
            return;
        }
        if ("notifications".equals(item.id) && notices.active() == 0 && !editing) {
            return;
        }
        float opacity = 1f;
        if ("target_hud".equals(item.id) && !editing) {
            opacity = targetHud.current() == null ? targetHud.emptyAlpha() : targetHud.alpha();
            if (opacity <= 0.001f) {
                return;
            }
        }
        panel(item, opacity);
        if ("target_hud".equals(item.id)) {
            drawTarget(item, opacity);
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
            if (runtime == null || !runtime.isFaulted(InventoryRuntime.Module.HUD_INVENTORY)) {
                try {
                    drawInventory(item);
                } catch (RuntimeException error) {
                    runtime.fault(InventoryRuntime.Module.HUD_INVENTORY, error,
                            this::resetInventoryState);
                }
            }
        }
    }

    private void panel(HudLayout.Item item) {
        panel(item, 1f);
    }

    private void panel(HudLayout.Item item, float opacity) {
        rect(item.x, item.y, item.w, item.h, 0.07f, 0.08f, 0.09f, 0.82f * opacity);
        rect(item.x, item.y, 2, item.h, 0.15f, 0.78f, 0.61f, 0.95f * opacity);
    }

    private static int dim(int color, float opacity) {
        float a = Math.max(0f, Math.min(1f, opacity));
        int r = (int) (((color >> 16) & 255) * a);
        int g = (int) (((color >> 8) & 255) * a);
        int b = (int) ((color & 255) * a);
        return (r << 16) | (g << 8) | b;
    }

    private void drawTarget(HudLayout.Item item, float opacity) {
        if (targetHud.current() == null) {
            if (targetHud.isShowingEmpty()) {
                text("No target", item.x + 8, item.y + 11, dim(MUTED, opacity));
            }
            return;
        }
        TargetHud.Target target = targetHud.current();
        int avatarColor = (target.avatar.hashCode() & 0x7F7F7F) | 0x303030;
        rect(item.x + 6, item.y + 5, 20, 20, (avatarColor >> 16 & 255) / 255f,
            (avatarColor >> 8 & 255) / 255f, (avatarColor & 255) / 255f, 0.95f * opacity);
        String initial = target.avatar.isEmpty() ? "?" : target.avatar.substring(0, 1);
        text(initial, item.x + 12, item.y + 11, dim(0xFFFFFF, opacity));
        text(trim(target.name, item.w - 34), item.x + 30, item.y + 5, dim(TEXT, opacity));
        float ratio = target.shownHealth() / target.maxHealth;
        rect(item.x + 30, item.y + 17, item.w - 36, 4, 0.18f, 0.19f, 0.21f, 0.9f * opacity);
        rect(item.x + 30, item.y + 17, (item.w - 36) * Math.max(0f, Math.min(1f, ratio)), 4,
            0.15f, 0.78f, 0.61f, 0.95f * opacity);
        text((int) target.shownHealth() + "/" + (int) target.maxHealth,
            item.x + 30, item.y + 23, dim(MUTED, opacity));
    }

    private void drawArrayList(HudLayout.Item item) {
        List<String> lines = arrayHud.ordered(new ArrayListHud.Width() {
            @Override
            public int width(String text) {
                return textWidth(text);
            }
        });
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        for (String line : lines) {
            if (y + 8 > maxY) {
                break;
            }
            rect(item.x + 2, y - 1, item.w - 4, 9, 0.03f, 0.04f, 0.05f, 0.72f);
            text(trim(line, item.w - 10), item.x + 6, y, TEXT);
            rect(item.x + item.w - 3, y - 1, 2, 9, 0.15f, 0.78f, 0.61f, 0.95f);
            y += 10;
        }
    }

    private void drawKeybinds(HudLayout.Item item) {
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        for (KeybindHud.Binding b : keybinds.bindings()) {
            if (y + 8 > maxY) {
                break;
            }
            String key = b.key.isEmpty() ? "-" : b.key;
            int kw = textWidth(key);
            if (kw > item.w - 10) {
                key = trim(key, item.w - 10);
                kw = textWidth(key);
            }
            int labelMax = item.w - 15 - kw;
            if (labelMax >= 8) {
                text(trim(b.label, labelMax), item.x + 5, y, TEXT);
            }
            text(key, item.x + item.w - 5 - kw, y, ACCENT);
            y += 10;
        }
        List<String> conflicts = keybinds.conflictLabels();
        if (!conflicts.isEmpty() && y + 8 <= maxY) {
            text("! conflict", item.x + 5, y, 0xFF5A5A);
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
        if (down) {
            rect(x, y, w, h, 0.15f, 0.78f, 0.61f, 0.95f);
            text(label, x + (w - textWidth(label)) / 2, y + Math.max(0, (h - 8) / 2), 0x081012);
        } else {
            rect(x, y, w, h, 0.16f, 0.17f, 0.19f, 0.95f);
            text(label, x + (w - textWidth(label)) / 2, y + Math.max(0, (h - 8) / 2), TEXT);
        }
    }

    private void drawPotions(HudLayout.Item item) {
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        for (PotionHud.Effect effect : potions.effects()) {
            if (y + 8 > maxY) {
                break;
            }
            String duration = effect.durationText();
            int dw = textWidth(duration);
            int right = item.x + item.w - 5;
            int leftMax = item.w - 10 - dw - 4;
            if (leftMax <= 0) {
                text(trim(duration, item.w - 10), item.x + 5, y, effect.infinite ? ACCENT : MUTED);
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
            y += 10;
        }
        if (potions.size() == 0) {
            text("No effects", item.x + 5, item.y + 8, MUTED);
        }
    }

    private void drawNotifications(HudLayout.Item item) {
        int y = item.y + 4;
        int maxY = item.y + item.h - 3;
        for (NotificationHud.Notice notice : notices.visible()) {
            if (y + 8 > maxY) {
                break;
            }
            int color = notice.failure ? 0xFF5A5A : notice.kind.equals("warn") ? 0xFFB45A : TEXT;
            String suffix = notice.count > 1 ? " x" + notice.count : "";
            String message = trim(notice.message, item.w - 12 - textWidth(suffix)) + suffix;
            text(message, item.x + 5, y, color);
            y += 10;
        }
        if (notices.pending() > 0) {
            int py = Math.min(y, maxY - 8);
            if (py + 8 <= maxY) {
                text("+" + notices.pending() + " queued", item.x + 5, py, MUTED);
            }
        }
    }

    private void drawInventory(HudLayout.Item item) {
        int cell = Math.min((item.w - 8) / 9, (item.h - 8) / 4);
        if (cell < 4) {
            return;
        }
        int ox = item.x + 4;
        int oy = item.y + 4;
        List<InventoryHud.Slot> slots = inventory.slots();
        for (int i = 0; i < 36; i++) {
            int col = i % 9;
            int row = i / 9;
            int x = ox + col * cell;
            int y = oy + row * cell;
            rect(x, y, cell - 1, cell - 1, 0.13f, 0.14f, 0.16f, 0.92f);
            InventoryHud.Slot slot = slots.get(i);
            if (!slot.empty()) {
                int hash = slot.item.hashCode();
                float r = 0.35f + ((hash >> 16) & 0x3F) / 100f;
                float g = 0.35f + ((hash >> 8) & 0x3F) / 100f;
                float b = 0.35f + (hash & 0x3F) / 100f;
                rect(x + 1, y + 1, cell - 3, cell - 3, r, g, b, 0.95f);
                if (slot.count > 1 && cell >= 8) {
                    text(String.valueOf(slot.count), x + 1, y + Math.max(0, cell - 9), 0xFFFFFF);
                }
            }
        }
    }

    private void rect(float x, float y, float w, float h, float r, float g, float b, float a) {
        if (w <= 0 || h <= 0) {
            return;
        }
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(r, g, b, a);
        glBegin(GL_QUADS);
        glVertex2f(x, y);
        glVertex2f(x + w, y);
        glVertex2f(x + w, y + h);
        glVertex2f(x, y + h);
        glEnd();
    }

    private void outline(int x, int y, int w, int h, int color, int width) {
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f,
            (color & 255) / 255f, 0.95f);
        glLineWidth(width);
        glBegin(GL_LINE_LOOP);
        glVertex2i(x, y);
        glVertex2i(x + w, y);
        glVertex2i(x + w, y + h);
        glVertex2i(x, y + h);
        glEnd();
    }

    private void text(String value, int x, int y, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        glEnable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glEnable(GL_ALPHA_TEST);
        glAlphaFunc(GL_GREATER, 0.01f);
        try {
            resetColor.invoke(null);
            drawString.invoke(font, value, x, y, color);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot draw HUD text", e);
        } finally {
            glDisable(GL_ALPHA_TEST);
            glColor4f(1f, 1f, 1f, 1f);
        }
    }

    private int textWidth(String value) {
        try {
            return (Integer) textWidth.invoke(font, value);
        } catch (ReflectiveOperationException e) {
            return value.length() * 6;
        }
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
