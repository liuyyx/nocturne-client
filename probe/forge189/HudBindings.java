package nocturne;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_LINE_LOOP;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_QUADS;
import static org.lwjgl.opengl.GL11.GL_ALPHA_TEST;
import static org.lwjgl.opengl.GL11.GL_GREATER;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.glAlphaFunc;
import static org.lwjgl.opengl.GL11.glBegin;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glColor4f;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glEnd;
import static org.lwjgl.opengl.GL11.glLineWidth;
import static org.lwjgl.opengl.GL11.glVertex2f;
import static org.lwjgl.opengl.GL11.glVertex2i;

/**
 * Forge 1.8.9 HUD capability adapter. All Minecraft reflection/GL stays here;
 * the shared HudPresenter owns rendering, layout, notifications and runtime.
 */
final class HudBindings implements HudCapabilities.Context,
        HudCapabilities.SettingsView, HudCapabilities.WorldView, HudCapabilities.ScreenView,
        HudCapabilities.PlayerView, HudCapabilities.InventoryView, HudCapabilities.KeyState,
        HudCapabilities.FontView, HudCapabilities.Render, HudCapabilities.RuntimeReporter {
    private final Object game;
    private final Object font;
    private final Method drawString;
    private final Method textWidthMethod;
    private final Method resetColor;
    private final Field screenOpen;
    private final Settings settings;
    private final InventoryRuntime runtime;
    private final Path stateDir;

    private Object world;
    private Object player;
    private boolean inWorld;
    private boolean focused;
    private boolean chinese;
    private boolean inventoryBoundLogged;
    private int lastInventoryOccupied = -1;
    private int lastInventoryTotal = -1;
    private int lastPotionCount = -1;
    private long lastKeyRead;
    private String cachedOverlayKey = "RSHIFT";

    private boolean targetReflectionTried;
    private boolean targetReflectionOk;
    private boolean targetLogWarned;
    private Field mouseOverField;
    private Field entityHitField;
    private Class<?> targetEntityClass;
    private Method targetNameMethod;
    private Method targetNameFallbackMethod;
    private Method targetHealthMethod;
    private Method targetMaxMethod;

    private boolean potionReflectionTried;
    private boolean potionReflectionOk;
    private Method potionListMethod;
    private Method effectIdMethod;
    private Method effectDurationMethod;
    private Method effectAmplifierMethod;
    private Method effectNameMethod;
    private Method translateMethod;

    HudBindings(Object game, Object font, Method drawString, Method textWidthMethod,
            Method resetColor, Field screenOpen, Settings settings, InventoryRuntime runtime,
            Path stateDir) {
        this.game = game;
        this.font = font;
        this.drawString = drawString;
        this.textWidthMethod = textWidthMethod;
        this.resetColor = resetColor;
        this.screenOpen = screenOpen;
        this.settings = settings;
        this.runtime = runtime;
        this.stateDir = stateDir == null
                ? Paths.get(System.getenv("NOCTURNE_STATE") == null
                        || System.getenv("NOCTURNE_STATE").isEmpty()
                        ? "hud-state" : System.getenv("NOCTURNE_STATE"))
                : stateDir;
        this.chinese = "zh".equalsIgnoreCase(System.getenv("NOCTURNE_HUD_LANG"));
    }

    void updateContext(Object world, Object player, boolean inWorld) {
        this.world = world;
        this.player = player;
        this.inWorld = inWorld;
    }

    void setFocused(boolean next) {
        if (focused != next) {
            focused = next;
            System.out.println("[Nocturne] hud keystrokes focused=" + focused);
        }
    }

    void toggleChinese() {
        chinese = !chinese;
    }

    void resetInventoryLog() {
        lastInventoryOccupied = -1;
        lastInventoryTotal = -1;
    }

    @Override
    public HudCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public Path stateDir() {
        return stateDir;
    }

    @Override
    public HudCapabilities.WorldView world() {
        return this;
    }

    @Override
    public HudCapabilities.ScreenView screen() {
        return this;
    }

    @Override
    public HudCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public HudCapabilities.InventoryView inventory() {
        return this;
    }

    @Override
    public List<HudCapabilities.PotionEffect> potions() {
        return activePotions();
    }

    @Override
    public HudCapabilities.KeyState keys() {
        return this;
    }

    @Override
    public HudCapabilities.FontView font() {
        return this;
    }

    @Override
    public HudCapabilities.Render render() {
        return this;
    }

    @Override
    public HudCapabilities.RuntimeReporter runtime() {
        return this;
    }

    @Override
    public boolean supportsEditor() {
        return true;
    }

    @Override
    public boolean compactTarget() {
        return true;
    }

    @Override
    public boolean targetFade() {
        return true;
    }

    @Override
    public boolean readyNotice() {
        return false;
    }

    @Override
    public boolean runtimeRequiresContent() {
        return false;
    }

    @Override
    public int panelBackground() {
        return HudCapabilities.LEGACY_PANEL_BACKGROUND;
    }

    @Override
    public int panelAccent() {
        return HudCapabilities.LEGACY_PANEL_ACCENT;
    }

    @Override
    public int inventorySlotBackground() {
        return HudCapabilities.LEGACY_INVENTORY_SLOT;
    }

    @Override
    public int inventoryItemColor(int hash) {
        return HudCapabilities.legacyInventoryItemColor(hash);
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public String overlayKey() {
        long now = System.currentTimeMillis();
        if (now - lastKeyRead < 1000) {
            return cachedOverlayKey;
        }
        lastKeyRead = now;
        try {
            Path key = stateDir.resolve("overlay-key");
            if (Files.exists(key) && Files.size(key) <= 32) {
                String value = new String(Files.readAllBytes(key),
                        StandardCharsets.US_ASCII).trim();
                if (!value.isEmpty()) {
                    cachedOverlayKey = value;
                }
            }
        } catch (Exception ignored) {
        }
        return cachedOverlayKey;
    }

    @Override
    public int nameScale() {
        return settings.nameScale();
    }

    @Override
    public boolean chinese() {
        return chinese;
    }

    @Override
    public boolean inWorld() {
        return inWorld;
    }

    @Override
    public long id() {
        return world == null ? 0L : System.identityHashCode(world);
    }

    @Override
    public boolean ready() {
        return inWorld;
    }

    @Override
    public boolean open() {
        if (screenOpen == null || game == null) {
            return false;
        }
        try {
            return screenOpen.get(game) != null;
        } catch (Exception error) {
            return false;
        }
    }

    @Override
    public HudCapabilities.Target target() {
        if (player == null) {
            return null;
        }
        if (!discoverTargetFields()) {
            return selfTarget(player);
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
            return selfTarget(player);
        }
        if (target == null) {
            return null;
        }
        if (target.getClass() != targetEntityClass) {
            resolveTargetMethods(target.getClass());
        }
        if (targetHealthMethod == null || targetMaxMethod == null) {
            return null;
        }
        try {
            float health = ((Number) targetHealthMethod.invoke(target)).floatValue();
            float max = ((Number) targetMaxMethod.invoke(target)).floatValue();
            Method nameMethod = targetNameMethod != null ? targetNameMethod : targetNameFallbackMethod;
            String name = nameMethod == null
                    ? target.getClass().getSimpleName() : String.valueOf(nameMethod.invoke(target));
            return new HudCapabilities.Target("target-" + System.identityHashCode(target),
                    name, health, max, false);
        } catch (Exception error) {
            if (!targetLogWarned) {
                targetLogWarned = true;
                System.out.println("[Nocturne] hud target unavailable: " + error);
            }
            return null;
        }
    }

    private HudCapabilities.Target selfTarget(Object player) {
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
        return new HudCapabilities.Target("player", name, health, max, true);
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

    private void resolveTargetMethods(Class<?> type) {
        targetEntityClass = type;
        targetNameMethod = findMethod(type, "func_70005_c_");
        targetNameFallbackMethod = findMethod(type, "func_95999_t");
        targetHealthMethod = findMethod(type, "func_110143_aJ");
        targetMaxMethod = findMethod(type, "func_110138_aP");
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

    private static Method findMethod(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    @Override
    public int armor() {
        return 0;
    }

    @Override
    public int food() {
        return 0;
    }

    private List<HudCapabilities.PotionEffect> activePotions() {
        List<HudCapabilities.PotionEffect> result = new ArrayList<>();
        if (player == null) {
            return result;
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
            return result;
        }
        try {
            Object value = potionListMethod.invoke(player);
            if (value instanceof Collection<?>) {
                for (Object effect : (Collection<?>) value) {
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
                        result.add(new HudCapabilities.PotionEffect(String.valueOf(id),
                                name, amplifier, duration, false));
                    }
                }
            }
            int active = result.size();
            if (active != lastPotionCount) {
                lastPotionCount = active;
                System.out.println("[Nocturne] hud potions active=" + active);
            }
        } catch (Exception error) {
            potionReflectionOk = false;
            System.out.println("[Nocturne] hud potions unavailable: " + error);
        }
        return result;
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

    @Override
    public List<HudCapabilities.Slot> slots() {
        List<HudCapabilities.Slot> slots = new ArrayList<>(36);
        if (runtime == null) {
            for (int i = 0; i < 36; i++) {
                slots.add(new HudCapabilities.Slot("", 0));
            }
            return slots;
        }
        if (!inventoryBoundLogged) {
            inventoryBoundLogged = true;
            System.out.println("[Nocturne] hud inventory bound");
        }
        InventoryRuntime.ConfirmedView confirmed = runtime.confirmed();
        boolean available = confirmed.available();
        int occupied = 0;
        int total = 0;
        for (int i = 0; i < 36; i++) {
            InventoryCapabilities.Item item = available ? confirmed.slot(i) : null;
            if (item == null || item.empty || item.count <= 0) {
                slots.add(new HudCapabilities.Slot("", 0));
            } else {
                slots.add(new HudCapabilities.Slot(item.display, item.count));
                occupied++;
                total += Math.min(64, item.count);
            }
        }
        if (occupied != lastInventoryOccupied || total != lastInventoryTotal) {
            lastInventoryOccupied = occupied;
            lastInventoryTotal = total;
            System.out.println("[Nocturne] hud inventory occupied=" + occupied + " total=" + total);
        }
        return slots;
    }

    @Override
    public int selectedSlot() {
        return -1;
    }

    @Override
    public boolean focused() {
        return focused;
    }

    @Override
    public boolean keyDown(int glfwKey) {
        if (glfwKey == HudCapabilities.KeyState.KEY_W) {
            return Keyboard.isKeyDown(Keyboard.KEY_W);
        }
        if (glfwKey == HudCapabilities.KeyState.KEY_A) {
            return Keyboard.isKeyDown(Keyboard.KEY_A);
        }
        if (glfwKey == HudCapabilities.KeyState.KEY_S) {
            return Keyboard.isKeyDown(Keyboard.KEY_S);
        }
        if (glfwKey == HudCapabilities.KeyState.KEY_D) {
            return Keyboard.isKeyDown(Keyboard.KEY_D);
        }
        if (glfwKey == HudCapabilities.KeyState.KEY_SPACE) {
            return Keyboard.isKeyDown(Keyboard.KEY_SPACE);
        }
        if (glfwKey == HudCapabilities.KeyState.KEY_LEFT_SHIFT) {
            return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT);
        }
        if (glfwKey == HudCapabilities.KeyState.KEY_RIGHT_SHIFT) {
            return Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        }
        return false;
    }

    @Override
    public boolean mouseDown(int glfwButton) {
        if (glfwButton == HudCapabilities.KeyState.MOUSE_LEFT) {
            return Mouse.isButtonDown(0);
        }
        if (glfwButton == HudCapabilities.KeyState.MOUSE_RIGHT) {
            return Mouse.isButtonDown(1);
        }
        return false;
    }

    @Override
    public int textWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        try {
            return (Integer) textWidthMethod.invoke(font, text);
        } catch (ReflectiveOperationException error) {
            return text.length() * 6;
        }
    }

    @Override
    public int fontHeight() {
        return 8;
    }

    @Override
    public int lineHeight() {
        return 10;
    }

    @Override
    public void fill(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f,
                (color & 255) / 255f, ((color >>> 24) & 255) / 255f);
        glBegin(GL_QUADS);
        glVertex2f(x, y);
        glVertex2f(x + w, y);
        glVertex2f(x + w, y + h);
        glVertex2f(x, y + h);
        glEnd();
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        outline(x, y, w, h, color, 1);
    }

    @Override
    public void outline(int x, int y, int w, int h, int color, int width) {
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

    @Override
    public void text(String text, int x, int y, int color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int alpha = (color >>> 24) & 255;
        int rgb = color & 0xFFFFFF;
        if (alpha < 255) {
            int r = ((rgb >> 16) & 255) * alpha / 255;
            int g = ((rgb >> 8) & 255) * alpha / 255;
            int b = (rgb & 255) * alpha / 255;
            rgb = (r << 16) | (g << 8) | b;
        }
        glEnable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glEnable(GL_ALPHA_TEST);
        glAlphaFunc(GL_GREATER, 0.01f);
        try {
            resetColor.invoke(null);
            drawString.invoke(font, text, x, y, rgb);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot draw HUD text", error);
        } finally {
            glDisable(GL_ALPHA_TEST);
            glColor4f(1f, 1f, 1f, 1f);
        }
    }

    @Override
    public void centered(String text, int x, int y, int color) {
        text(text, x - textWidth(text) / 2, y, color);
    }

    @Override
    public void runtime(String id, String token) {
        if ("hudInventory".equals(id) && runtime != null) {
            runtime.reportModuleToken(InventoryRuntime.Module.HUD_INVENTORY, token);
            return;
        }
        if (settings != null) {
            settings.runtime(id, token);
        }
    }
}
