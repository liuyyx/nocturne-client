package nocturne;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.*;
import nocturne.hud.InventoryHud;
import org.lwjgl.glfw.GLFW;

/** Fabric 1.21.11 host bindings for the shared HUD presenter. */
final class HudBindings implements HudCapabilities.Context,
        HudCapabilities.SettingsView, HudCapabilities.WorldView, HudCapabilities.ScreenView,
        HudCapabilities.PlayerView, HudCapabilities.InventoryView, HudCapabilities.KeyState,
        HudCapabilities.FontView, HudCapabilities.Render, HudCapabilities.RuntimeReporter {
    private final Host host;
    private final class_310 game;
    private final Settings settings;
    private final InventoryRuntime runtime;
    private final Path stateDir;
    private boolean chinese;

    HudBindings(Host host, class_310 game, Settings settings, InventoryRuntime runtime) {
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
        class_746 player = game.field_1724;
        if (player == null) {
            return result;
        }
        for (class_1293 effect : player.method_6026()) {
            class_6880<class_1291> type = effect.method_5579();
            String effectId = type.method_55840();
            String effectName = type.comp_349().method_5560().getString();
            result.add(new HudCapabilities.PotionEffect(effectId, effectName,
                    effect.method_5578(), effect.method_5584(), effect.method_48559()));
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

    void toggleChinese() {
        chinese = !chinese;
        System.out.println("[Nocturne] hud language " + (chinese ? "zh" : "en"));
    }

    @Override
    public boolean supportsEditor() {
        // 仅产品路径（settings != null）开启共享 HUD 编辑器；fixture/legacy 不创建 HudBindings。
        // Editor capability is product-only (settings != null); fixture/legacy never creates HudBindings.
        return settings != null;
    }

    @Override
    public boolean inWorld() {
        return game.field_1724 != null && game.field_1687 != null;
    }

    @Override
    public long id() {
        return game.field_1687 == null ? 0L : System.identityHashCode(game.field_1687);
    }

    @Override
    public boolean ready() {
        return game.method_1542() && game.field_1687 != null && game.field_1724 != null;
    }

    @Override
    public boolean open() {
        return game.field_1755 != null;
    }

    @Override
    public HudCapabilities.Target target() {
        class_746 player = game.field_1724;
        if (player == null) {
            return null;
        }
        class_1309 target = player;
        if (game.field_1765 instanceof class_3966) {
            class_1297 hit = ((class_3966) game.field_1765).method_17782();
            if (hit instanceof class_1309 && hit != player) {
                target = (class_1309) hit;
            }
        }
        String name = target.method_5797() == null ? "Player" : target.method_5797().getString();
        boolean self = target == player;
        String targetId = self ? "player" : "target-" + System.identityHashCode(target);
        return new HudCapabilities.Target(targetId, name,
                target.method_6032(), target.method_6063(), self);
    }

    @Override
    public int armor() {
        class_746 player = game.field_1724;
        return player == null ? 0 : player.method_6096();
    }

    @Override
    public int food() {
        class_746 player = game.field_1724;
        return player == null ? 0 : player.method_7344().method_7586();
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
        class_746 player = game.field_1724;
        return player == null ? -1 : player.method_31548().method_67532();
    }

    @Override
    public boolean focused() {
        long window = game.method_22683().method_4490();
        return GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
    }

    @Override
    public boolean keyDown(int glfwKey) {
        long window = game.method_22683().method_4490();
        return GLFW.glfwGetKey(window, glfwKey) == GLFW.GLFW_PRESS;
    }

    @Override
    public boolean mouseDown(int glfwButton) {
        long window = game.method_22683().method_4490();
        return GLFW.glfwGetMouseButton(window, glfwButton) == GLFW.GLFW_PRESS;
    }

    @Override
    public int textWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return game.field_1772 == null ? text.length() * 6 : game.field_1772.method_1727(text);
    }

    @Override
    public int fontHeight() {
        return game.field_1772 == null ? 9 : Math.max(1, game.field_1772.field_2000);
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
