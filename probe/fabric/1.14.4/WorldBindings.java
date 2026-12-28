package nocturne;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.*;
import nocturne.world.NameTagStyle;
import nocturne.world.Trajectory;

/** Fabric 1.14.4 host bindings for the shared world presenter. */
final class WorldBindings implements WorldCapabilities.Context,
        WorldCapabilities.ScanOrigin, WorldCapabilities.Camera, WorldCapabilities.Entities,
        WorldCapabilities.BlockRay, WorldCapabilities.Render, WorldCapabilities.Player,
        WorldCapabilities.World, WorldCapabilities.SettingsView, WorldCapabilities.RuntimeReporter {
    private final Host host;
    private final class_310 game;

    WorldBindings(Host host, class_310 game) {
        this.host = host;
        this.game = game;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return host.settings.flag(id, fallback);
    }

    @Override
    public void runtime(String id, String token) {
        host.settings.runtime(id, token);
    }

    @Override
    public WorldCapabilities.Camera camera() {
        return this;
    }

    @Override
    public WorldCapabilities.Entities entities() {
        return this;
    }

    @Override
    public WorldCapabilities.BlockRay blocks() {
        return this;
    }

    @Override
    public WorldCapabilities.Render render() {
        return this;
    }

    @Override
    public WorldCapabilities.Player player() {
        return this;
    }

    @Override
    public WorldCapabilities.World world() {
        return this;
    }

    @Override
    public WorldCapabilities.ScanOrigin scanOrigin() {
        return this;
    }

    @Override
    public double scanX() {
        return eyeX();
    }

    @Override
    public double scanY() {
        return eyeY();
    }

    @Override
    public double scanZ() {
        return eyeZ();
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
    public float fov() {
        return host.currentFov();
    }

    @Override
    public int thirdPersonView() {
        // 1.14.4 尚无 Perspective 枚举，GameOptions.perspective 为 int。
        // 1.14.4 has no Perspective enum; GameOptions.perspective is an int.
        int perspective = game.field_1690.field_1850;
        return perspective == 0 ? 0 : perspective == 1 ? 1 : perspective == 2 ? 2 : -1;
    }

    @Override
    public List<WorldCapabilities.EntityView> entities(float partial) {
        List<WorldCapabilities.EntityView> result = new ArrayList<>();
        class_638 world = game.field_1687;
        class_746 player = game.field_1724;
        if (world == null) {
            return result;
        }
        for (class_1297 entity : world.method_18112()) {
            if (entity == player) {
                continue;
            }
            String rawName = entity.method_5797() == null ? "" : entity.method_5797().getString();
            boolean living = entity instanceof class_1309;
            boolean fixture = entity instanceof class_1531
                    && (Markers.fixture(rawName) || NameTagStyle.isFixture(rawName));
            if (!living && !fixture) {
                continue;
            }
            boolean visible = player != null && player.method_6057(entity);
            class_243 p = lerpPos(entity, partial);
            result.add(new WorldCapabilities.EntityView(entity.method_5628(), rawName,
                    living, fixture, false, p.field_1352, p.field_1351, p.field_1350,
                    entity.method_17681(), entity.method_17682(), visible));
        }
        return result;
    }

    @Override
    public WorldCapabilities.RayHit raycast(Object worldObj, double x0, double y0, double z0,
            double x1, double y1, double z1) {
        class_1937 world = level(worldObj);
        class_1297 entity = game.field_1724;
        if (world == null || entity == null) {
            return null;
        }
        class_3965 hit = world.method_17742(new class_3959(
                new class_243(x0, y0, z0), new class_243(x1, y1, z1),
                class_3959.class_3960.field_17558,
                class_3959.class_242.field_1348,
                entity));
        if (hit == null || hit.method_17783() == class_239.class_240.field_1333) {
            return null;
        }
        class_2338 pos = hit.method_17777();
        class_243 p = hit.method_17784();
        if (pos == null || p == null) {
            return null;
        }
        class_2350 side = hit.method_17780();
        String axis = side == null ? "NONE" : side.method_10166().toString();
        return new WorldCapabilities.RayHit(pos.method_10263(), pos.method_10264(),
                pos.method_10260(), p.field_1352, p.field_1351, p.field_1350, axis);
    }

    @Override
    public int blockId(Object worldObj, int x, int y, int z) {
        class_1937 world = level(worldObj);
        if (world == null) {
            return 0;
        }
        return class_2248.method_9507(world.method_8320(new class_2338(x, y, z)));
    }

    @Override
    public boolean isAir(Object worldObj, int x, int y, int z) {
        class_1937 world = level(worldObj);
        return world == null || world.method_8320(new class_2338(x, y, z)).method_11588();
    }

    @Override
    public boolean solid(Object worldObj, int x, int y, int z) {
        class_1937 world = level(worldObj);
        if (world == null) {
            return true;
        }
        class_2338 pos = new class_2338(x, y, z);
        class_2680 state = world.method_8320(pos);
        if (state.method_11588()) {
            return false;
        }
        return !state.method_11628(world, pos).method_1110();
    }

    @Override
    public String blockName(Object worldObj, int x, int y, int z) {
        class_1937 world = level(worldObj);
        if (world == null) {
            return "";
        }
        // 1.15.2 尚无 deepslate 矿石（1.17 加入）；仅基础矿石。
        // 1.15.2 has no deepslate ores (added in 1.17); base ores only.
        class_2248 block = world.method_8320(new class_2338(x, y, z)).method_11614();
        if (block == class_2246.field_10418) {
            return "coal_ore";
        }
        if (block == class_2246.field_10212) {
            return "iron_ore";
        }
        if (block == class_2246.field_10571) {
            return "gold_ore";
        }
        if (block == class_2246.field_10442) {
            return "diamond_ore";
        }
        if (block == class_2246.field_10080) {
            return "redstone_ore";
        }
        if (block == class_2246.field_10090) {
            return "lapis_ore";
        }
        if (block == class_2246.field_10013) {
            return "emerald_ore";
        }
        if (block == class_2246.field_10213) {
            return "nether_quartz_ore";
        }
        return "";
    }

    private static class_1937 level(Object worldObj) {
        return worldObj instanceof class_1937 ? (class_1937) worldObj : null;
    }

    @Override
    public void project(double x, double y, double z) {
        host.project(x, y, z);
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        host.outline(x, y, w, h, color);
    }

    @Override
    public void centered(String text, int x, int y, int color) {
        host.centered(text, x, y, color);
    }

    @Override
    public void fill(int x, int y, int w, int h, int color) {
        host.fill(x, y, w, h, color);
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
        return host.fontHeight();
    }

    @Override
    public double eyeX(float partial) {
        class_1657 p = game.field_1724;
        return p == null ? 0.0 : p.method_5836(partial).field_1352;
    }

    @Override
    public double eyeY(float partial) {
        class_1657 p = game.field_1724;
        return p == null ? 0.0 : p.method_5836(partial).field_1351;
    }

    @Override
    public double eyeZ(float partial) {
        class_1657 p = game.field_1724;
        return p == null ? 0.0 : p.method_5836(partial).field_1350;
    }

    @Override
    public double x() {
        class_1657 p = game.field_1724;
        if (p == null) {
            return 0.0;
        }
        // 1.14.4 无 method_23317/23318/23321，使用 method_19538() 当前位置。
        // 1.14.4 has no method_23317/23318/23321; use method_19538() current position.
        return p.method_19538().field_1352;
    }

    @Override
    public double y() {
        class_1657 p = game.field_1724;
        return p == null ? 0.0 : p.method_19538().field_1351;
    }

    @Override
    public double z() {
        class_1657 p = game.field_1724;
        return p == null ? 0.0 : p.method_19538().field_1350;
    }

    @Override
    public float yaw(float partial) {
        class_1657 p = game.field_1724;
        return p == null ? 0.0f : p.method_5705(partial);
    }

    @Override
    public float pitch(float partial) {
        class_1657 p = game.field_1724;
        return p == null ? 0.0f : p.method_5695(partial);
    }

    @Override
    public Trajectory.Kind mainHandKind() {
        class_1657 player = game.field_1724;
        if (player == null) {
            return null;
        }
        class_1799 stack = player.method_6047();
        if (stack == null || stack.method_7960()) {
            return null;
        }
        class_1792 item = stack.method_7909();
        if (item == class_1802.field_8102) {
            return Trajectory.Kind.ARROW;
        }
        if (item == class_1802.field_8543) {
            return Trajectory.Kind.SNOWBALL;
        }
        if (item == class_1802.field_8803) {
            return Trajectory.Kind.EGG;
        }
        if (item == class_1802.field_8634) {
            return Trajectory.Kind.ENDER_PEARL;
        }
        return null;
    }

    @Override
    public Object worldObject() {
        return game.field_1687;
    }

    @Override
    public long generation() {
        return host.generation();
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
}
