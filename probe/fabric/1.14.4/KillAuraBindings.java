package nocturne;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.*;
import nocturne.combat.KillAura;
import org.lwjgl.glfw.GLFW;

/** Fabric 1.14.4 host bindings for the shared Kill Aura presenter. */
final class KillAuraBindings implements KillAuraCapabilities.Context,
        KillAuraCapabilities.SettingsView, KillAuraCapabilities.PlayerView,
        KillAuraCapabilities.Entities, KillAuraCapabilities.Attack,
        KillAuraCapabilities.Render, KillAuraCapabilities.Camera,
        KillAuraCapabilities.RuntimeReporter, KillAuraCapabilities.Log,
        KillAuraCapabilities.WorldView, KillAuraCapabilities.ScreenView,
        KillAuraCapabilities.WindowView {
    private final Host host;
    private final class_310 game;
    private final Settings settings;
    private final Map<Long, class_1297> handles = new HashMap<>();

    KillAuraBindings(Host host, class_310 game, Settings settings) {
        this.host = host;
        this.game = game;
        this.settings = settings;
    }

    @Override
    public KillAuraCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public KillAuraCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Entities entities() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Attack attack() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Render render() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Camera camera() {
        return this;
    }

    @Override
    public KillAuraCapabilities.RuntimeReporter runtime() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Log log() {
        return this;
    }

    @Override
    public KillAuraCapabilities.WorldView world() {
        return this;
    }

    @Override
    public KillAuraCapabilities.ScreenView screen() {
        return this;
    }

    @Override
    public KillAuraCapabilities.WindowView window() {
        return this;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public int number(String id, int fallback) {
        return settings.number(id, fallback);
    }

    @Override
    public boolean present() {
        return game.field_1724 != null;
    }

    @Override
    public double[] eye() {
        class_1657 player = game.field_1724;
        if (player == null) {
            return new double[] {0.0, 0.0, 0.0};
        }
        class_243 eye = player.method_5836(1.0f);
        return new double[] {eye.field_1352, eye.field_1351, eye.field_1350};
    }

    @Override
    public float playerYaw() {
        class_1657 player = game.field_1724;
        return player == null ? 0.0f : player.field_6031;
    }

    @Override
    public float playerPitch() {
        class_1657 player = game.field_1724;
        return player == null ? 0.0f : player.field_5965;
    }

    @Override
    public void setRotation(float yaw, float pitch) {
        class_1657 player = game.field_1724;
        if (player != null) {
            // 1.14.4 公开字段: field_6031=yaw, field_5965=pitch (javap verified).
            player.field_6031 = yaw;
            player.field_5965 = pitch;
        }
    }

    @Override
    public boolean usingItem() {
        class_1657 player = game.field_1724;
        return player != null && player.method_6115();
    }

    @Override
    public boolean spectator() {
        class_1657 player = game.field_1724;
        return player != null && player.method_7325();
    }

    @Override
    public boolean inVehicle() {
        class_1657 player = game.field_1724;
        return player != null && player.method_5854() != null;
    }

    @Override
    public boolean dead() {
        class_1657 player = game.field_1724;
        return player == null || player.method_6032() <= 0.0f;
    }

    @Override
    public float health() {
        class_1657 player = game.field_1724;
        return player == null ? 0.0f : player.method_6032();
    }

    @Override
    public int hitSelectTicks() {
        class_1657 player = game.field_1724;
        return player == null ? 0 : player.field_6008;
    }

    @Override
    public void swingMainHand() {
        class_1657 player = game.field_1724;
        if (player != null) {
            player.method_6104(class_1268.field_5808);
        }
    }

    @Override
    public List<KillAuraCapabilities.EntityView> entities(float partial) {
        handles.clear();
        List<KillAuraCapabilities.EntityView> result = new ArrayList<>();
        class_638 level = game.field_1687;
        class_1657 player = game.field_1724;
        if (level == null || player == null) {
            return result;
        }
        for (class_1297 entity : level.method_18112()) {
            if (!(entity instanceof class_1309) || entity instanceof class_1531
                    || entity == player) {
                continue;
            }
            class_1309 living = (class_1309) entity;
            long id = entity.method_5628();
            class_243 p = lerpPos(entity, partial);
            float hp = living.method_6032();
            result.add(new KillAuraCapabilities.EntityView(id, category(entity),
                    true, false, false, entity instanceof class_1657,
                    p.field_1352, p.field_1351, p.field_1350,
                    entity.method_17681(), entity.method_17682(), hp,
                    entity.method_5681(), hp > 0.0f, entity.field_6008));
            handles.put(id, entity);
        }
        return result;
    }

    @Override
    public void clear() {
        handles.clear();
    }

    @Override
    public boolean visible(long entityId) {
        class_1297 entity = handles.get(entityId);
        class_1657 player = game.field_1724;
        return entity != null && player != null && player.method_6057(entity);
    }

    @Override
    public double[] position(long entityId, float partial) {
        class_1297 entity = handles.get(entityId);
        if (entity == null) {
            return null;
        }
        class_243 p = lerpPos(entity, partial);
        return new double[] {p.field_1352, p.field_1351, p.field_1350};
    }

    // 1.14.4 无 method_30950(float)，按上一 tick 位置与当前坐标线性插值。
    // 1.14.4 has no method_30950(float); linearly interpolate previous-tick and current positions.
    private static class_243 lerpPos(class_1297 entity, float partial) {
        class_243 current = entity.method_19538();
        return new class_243(
                entity.field_6014 + (current.field_1352 - entity.field_6014) * partial,
                entity.field_6036 + (current.field_1351 - entity.field_6036) * partial,
                entity.field_5969 + (current.field_1350 - entity.field_5969) * partial);
    }

    @Override
    public boolean available() {
        return game.field_1761 != null;
    }

    @Override
    public float health(long entityId) {
        class_1297 entity = handles.get(entityId);
        return entity instanceof class_1309 ? ((class_1309) entity).method_6032() : 0.0f;
    }

    @Override
    public void attack(long entityId) {
        class_1297 entity = handles.get(entityId);
        class_1657 player = game.field_1724;
        class_636 controller = game.field_1761;
        if (entity == null || player == null || controller == null) {
            return;
        }
        controller.method_2918(player, entity);
    }

    @Override
    public boolean hitSelectReady(long entityId) {
        class_1297 entity = handles.get(entityId);
        if (!(entity instanceof class_1657)) {
            return true;
        }
        class_1657 player = game.field_1724;
        return player != null && (entity.field_6008 <= 1 || player.field_6008 >= 6);
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        host.outline(x, y, w, h, color);
    }

    @Override
    public int fontHeight() {
        return host.fontHeight();
    }

    @Override
    public int width() {
        return host.currentWidth();
    }

    @Override
    public int height() {
        return host.currentHeight();
    }

    @Override
    public float partial() {
        return host.currentPartial();
    }

    @Override
    public float fov() {
        return host.currentFov();
    }

    @Override
    public double eyeX() {
        return host.originX();
    }

    @Override
    public double eyeY() {
        return host.originY();
    }

    @Override
    public double eyeZ() {
        return host.originZ();
    }

    @Override
    public float yaw() {
        return host.currentYaw();
    }

    @Override
    public float pitch() {
        return host.currentPitch();
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    @Override
    public Object worldObject() {
        return game.field_1687;
    }

    @Override
    public boolean singleplayer() {
        return game.method_1542();
    }

    @Override
    public boolean screenOpen() {
        return game.field_1755 != null;
    }

    @Override
    public boolean focused() {
        // 1.14.4 窗口字段为 field_1704（无 method_22683，javap 核对）。
        // 1.14.4 window is field_1704 (no method_22683, javap verified).
        long window = game.field_1704.method_4490();
        return GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
    }

    private static KillAura.Category category(class_1297 entity) {
        if (entity instanceof class_1657) {
            return KillAura.Category.PLAYER;
        }
        if (entity instanceof class_1646) {
            return KillAura.Category.VILLAGER;
        }
        if (entity instanceof class_1429) {
            return KillAura.Category.ANIMAL;
        }
        if (entity instanceof class_1569) {
            return KillAura.Category.MONSTER;
        }
        return KillAura.Category.OTHER;
    }
}
