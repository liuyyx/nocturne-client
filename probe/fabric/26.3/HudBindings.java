package nocturne;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import nocturne.hud.InventoryHud;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLScancode;

/** Fabric 26.3 host bindings for the shared HUD presenter. */
final class HudBindings implements HudCapabilities.Context,
        HudCapabilities.SettingsView, HudCapabilities.WorldView, HudCapabilities.ScreenView,
        HudCapabilities.PlayerView, HudCapabilities.InventoryView, HudCapabilities.KeyState,
        HudCapabilities.FontView, HudCapabilities.Render, HudCapabilities.RuntimeReporter {
    private final Host host;
    private final Minecraft game;
    private final Settings settings;
    private final InventoryRuntime runtime;
    private final Path stateDir;
    private final boolean chinese;

    HudBindings(Host host, Minecraft game, Settings settings, InventoryRuntime runtime) {
        this.host = host;
        this.game = game;
        this.settings = settings;
        this.runtime = runtime;
        String dir = System.getenv("NOCTURNE_STATE");
        this.stateDir = Paths.get(dir == null || dir.isEmpty() ? "hud-state" : dir);
        this.chinese = "zh".equalsIgnoreCase(System.getenv("NOCTURNE_HUD_LANG"));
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
        List<HudCapabilities.PotionEffect> result = new ArrayList<>();
        Player player = game.player;
        if (player == null) {
            return result;
        }
        for (MobEffectInstance effect : player.getActiveEffects()) {
            Holder<MobEffect> holder = effect.getEffect();
            String effectId = holder.getRegisteredName();
            String effectName = holder.value().getDisplayName().getString();
            result.add(new HudCapabilities.PotionEffect(effectId, effectName,
                    effect.getAmplifier(), effect.getDuration(), effect.isInfiniteDuration()));
        }
        return result;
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
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public String overlayKey() {
        return settings.overlayKey();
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
        return game.player != null && game.level != null;
    }

    @Override
    public long id() {
        return game.level == null ? 0L : System.identityHashCode(game.level);
    }

    @Override
    public boolean ready() {
        return game.hasSingleplayerServer() && game.level != null && game.player != null;
    }

    @Override
    public boolean open() {
        return game.gui.screen() != null;
    }

    @Override
    public HudCapabilities.Target target() {
        Player player = game.player;
        if (player == null) {
            return null;
        }
        LivingEntity target = player;
        if (game.hitResult instanceof EntityHitResult) {
            Entity hit = ((EntityHitResult) game.hitResult).getEntity();
            if (hit instanceof LivingEntity && hit != player) {
                target = (LivingEntity) hit;
            }
        }
        String name = target.getName() == null ? "Player" : target.getName().getString();
        boolean self = target == player;
        String targetId = self ? "player" : "target-" + System.identityHashCode(target);
        return new HudCapabilities.Target(targetId, name,
                target.getHealth(), target.getMaxHealth(), self);
    }

    @Override
    public int armor() {
        Player player = game.player;
        return player == null ? 0 : player.getArmorValue();
    }

    @Override
    public int food() {
        Player player = game.player;
        return player == null ? 0 : player.getFoodData().getFoodLevel();
    }

    @Override
    public List<HudCapabilities.Slot> slots() {
        List<HudCapabilities.Slot> result = new ArrayList<>(InventoryHud.SLOTS);
        InventoryRuntime.ConfirmedView confirmed = runtime.confirmed();
        boolean available = confirmed.available();
        for (int i = 0; i < InventoryHud.SLOTS; i++) {
            InventoryCapabilities.Item item = available ? confirmed.slot(i) : null;
            if (item == null || item.empty || item.count <= 0) {
                result.add(new HudCapabilities.Slot("", 0));
            } else {
                result.add(new HudCapabilities.Slot(item.display, item.count));
            }
        }
        return result;
    }

    @Override
    public int selectedSlot() {
        Player player = game.player;
        return player == null ? -1 : player.getInventory().getSelectedSlot();
    }

    @Override
    public boolean focused() {
        return game.isWindowActive() && game.mouseHandler.isMouseGrabbed();
    }

    @Override
    public boolean keyDown(int glfwKey) {
        int scancode;
        switch (glfwKey) {
            case HudCapabilities.KeyState.KEY_W:
                scancode = SDLScancode.SDL_SCANCODE_W;
                break;
            case HudCapabilities.KeyState.KEY_A:
                scancode = SDLScancode.SDL_SCANCODE_A;
                break;
            case HudCapabilities.KeyState.KEY_S:
                scancode = SDLScancode.SDL_SCANCODE_S;
                break;
            case HudCapabilities.KeyState.KEY_D:
                scancode = SDLScancode.SDL_SCANCODE_D;
                break;
            case HudCapabilities.KeyState.KEY_SPACE:
                scancode = SDLScancode.SDL_SCANCODE_SPACE;
                break;
            case HudCapabilities.KeyState.KEY_LEFT_SHIFT:
                scancode = SDLScancode.SDL_SCANCODE_LSHIFT;
                break;
            case HudCapabilities.KeyState.KEY_RIGHT_SHIFT:
                scancode = SDLScancode.SDL_SCANCODE_RSHIFT;
                break;
            default:
                return false;
        }
        return SDLKeyboard.SDL_GetKeyboardState().get(scancode) != 0;
    }

    @Override
    public boolean mouseDown(int glfwButton) {
        int buttons = SDLMouse.SDL_GetMouseState(null, null);
        if (glfwButton == HudCapabilities.KeyState.MOUSE_LEFT) {
            return (buttons & SDLMouse.SDL_BUTTON_LMASK) != 0;
        }
        if (glfwButton == HudCapabilities.KeyState.MOUSE_RIGHT) {
            return (buttons & SDLMouse.SDL_BUTTON_RMASK) != 0;
        }
        return false;
    }

    @Override
    public int textWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return game.font == null ? text.length() * 6 : game.font.width(text);
    }

    @Override
    public int fontHeight() {
        return game.font == null ? 9 : Math.max(1, game.font.lineHeight);
    }

    @Override
    public void fill(int x, int y, int w, int h, int color) {
        host.fill(x, y, w, h, color);
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        host.outline(x, y, w, h, color);
    }

    @Override
    public void text(String text, int x, int y, int color) {
        host.text(text, x, y, color);
    }

    @Override
    public void centered(String text, int x, int y, int color) {
        host.centered(text, x, y, color);
    }

    @Override
    public void runtime(String id, String token) {
        if ("hudInventory".equals(id)) {
            runtime.reportModuleToken(InventoryRuntime.Module.HUD_INVENTORY, token);
        } else {
            settings.runtime(id, token);
        }
    }
}
