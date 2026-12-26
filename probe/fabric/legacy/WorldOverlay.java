package nocturne;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.*;
import nocturne.world.Esp2D;
import nocturne.world.NameTagStyle;
import nocturne.world.OreCatalog;
import nocturne.world.Trajectory;
import nocturne.world.VisibleOres;

// Fabric 1.15.2 产品世界层适配：names / worldEsp / worldTraj / worldOre；复用纯模型与 Host 绘制。
final class WorldOverlay {
    private static final int TRAJ_COLOR = 0xFF60D8FF;
    private static final int TRAJ_STEPS = 160;
    private static final int ORE_COLOR = 0xFFC857;
    private static final int ORE_LABEL_COLOR = 0xFFFFE0A0;
    private static final int ORE_RADIUS = 8;
    private static final Set<OreCatalog.Ore> ORE_FILTER = EnumSet.allOf(OreCatalog.Ore.class);

    private final Settings settings;
    private final Host host;
    private final double[] bounds = new double[6];
    private final Trajectory.Preview preview = new Trajectory.Preview();
    private final VisibleOres visibleOres = new VisibleOres();
    private final List<VisibleOres.Mark> lastMarks = new ArrayList<>();
    private class_1937 lastWorld;
    private class_1937 rayWorld;
    private class_1297 rayEntity;
    private class_1937 oreWorld;
    private class_1297 oreEntity;
    private double oreEyeX;
    private double oreEyeY;
    private double oreEyeZ;
    private final VisibleOres.View oreView = new VisibleOres.View() {
        @Override
        public int blockId(int x, int y, int z) {
            return oreBlockId(oreWorld, x, y, z);
        }

        @Override
        public boolean exposed(int x, int y, int z) {
            return oreExposed(oreWorld, x, y, z);
        }

        @Override
        public boolean rayVisible(int x, int y, int z) {
            return oreRayVisible(x, y, z);
        }
    };
    private int oreTicks;
    private String lastOreLog = "";
    private boolean wasOreOn;
    private boolean oreRayAvailable = true;
    private boolean oreRayUnavailableLogged;
    private final Trajectory.Collision collision = (x0, y0, z0, x1, y1, z1) ->
            castRay(rayWorld, x0, y0, z0, x1, y1, z1);
    private Trajectory.Kind loggedKind;
    private Trajectory.Kind aimKind;
    private double aimX;
    private double aimY;
    private double aimZ;
    private float aimYaw;
    private float aimPitch;
    private boolean clearedLogged;
    private boolean wasTrajOn;
    private boolean rayAvailable = true;
    private boolean rayFailed;
    private boolean rayUnavailableLogged;

    WorldOverlay(Settings settings, Host host) {
        this.settings = settings;
        this.host = host;
    }

    void render(class_310 game, int width, int height, float fov,
                double cx, double cy, double cz, float yaw, float pitch, float partial) {
        boolean namesOn = settings.flag("names", false);
        boolean espOn = settings.flag("worldEsp", false);
        boolean trajOn = settings.flag("worldTraj", false);
        boolean oreOn = settings.flag("worldOre", false);
        settings.runtime("names", namesOn ? "active" : null);
        settings.runtime("worldEsp", espOn ? "active" : null);
        settings.runtime("worldOre", oreOn ? "active" : null);
        if (game.field_1687 != lastWorld) {
            lastWorld = game.field_1687;
            resetPreview();
            resetOreState(true);
        }
        int fontHeight = host.fontHeight();
        if (!trajOn) {
            if (wasTrajOn) {
                if (preview.active()) {
                    preview.cancel();
                }
                System.out.println("[Nocturne] traj preview cleared (disabled)");
            }
            wasTrajOn = false;
            loggedKind = null;
            aimKind = null;
            clearedLogged = false;
            rayAvailable = true;
            rayFailed = false;
            rayUnavailableLogged = false;
            settings.runtime("worldTraj", null);
        } else {
            wasTrajOn = true;
            updateTrajectory(game, partial);
            settings.runtime("worldTraj", preview.active() ? "active" : "idle");
        }
        if (!oreOn) {
            if (wasOreOn) {
                resetOreState(true);
                wasOreOn = false;
            }
        } else {
            if (!wasOreOn) {
                wasOreOn = true;
                oreTicks = 0;
                lastOreLog = "";
                oreRayAvailable = true;
                oreRayUnavailableLogged = false;
                System.out.println("[Nocturne] world feature ore=true");
            }
            if (oreRayAvailable) {
                oreTicks++;
                if (oreTicks % 10 == 0) {
                    updateOres(game, cx, cy, cz);
                }
            }
        }
        if (oreOn && !lastMarks.isEmpty()) {
            drawOres(width, height, fov, cx, cy, cz, yaw, pitch);
        }
        if (namesOn || espOn) {
            for (class_1297 entity : game.field_1687.method_18112()) {
                if (entity == game.field_1724) {
                    continue;
                }
                String rawName = entity.method_5797() == null ? "" : entity.method_5797().getString();
                boolean living = entity instanceof class_1309;
                boolean fixture = entity instanceof class_1531
                        && (Markers.fixture(rawName) || NameTagStyle.isFixture(rawName));
                if (!living && !fixture) {
                    continue;
                }
                class_243 p = lerpPos(entity, partial);
                double radius = entity.method_17681() / 2.0;
                double size = entity.method_17682();
                double[] projected = ReferenceProjection.bounds(width, height, fov,
                        cx, cy, cz, yaw, pitch, p.field_1352, p.field_1351, p.field_1350,
                        radius, size, fontHeight, bounds);
                if (projected == null) {
                    continue;
                }
                int[] clip = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                        width, height);
                if (clip == null) {
                    continue;
                }
                Esp2D.Visibility visibility = game.field_1724.method_6057(entity)
                        ? Esp2D.Visibility.VISIBLE : Esp2D.Visibility.OCCLUDED;
                if (espOn && Esp2D.renderable(visibility, true)) {
                    host.outline(clip[0], clip[1], clip[2] - clip[0], clip[3] - clip[1],
                            0xFF000000 | NameTagStyle.DEFAULT_COLOR);
                }
                if (namesOn && visibility == Esp2D.Visibility.VISIBLE) {
                    String label = rawName.isEmpty() ? "Entity" : NameTagStyle.display(rawName);
                    int x = (int) Math.round(projected[4]);
                    int baseline = (int) Math.round(projected[5] + fontHeight);
                    host.centered(label, x, baseline, 0xFF000000 | NameTagStyle.DEFAULT_COLOR);
                }
            }
        }
        if (trajOn && preview.active() && preview.result() != null) {
            drawTrajectory(width, height, fov, cx, cy, cz, yaw, pitch, fontHeight);
        }
    }

    private void resetPreview() {
        preview.cancel();
        loggedKind = null;
        aimKind = null;
        clearedLogged = false;
        rayAvailable = true;
        rayFailed = false;
        rayUnavailableLogged = false;
    }

    private void resetOreState(boolean logCleared) {
        boolean had = wasOreOn || !lastMarks.isEmpty();
        visibleOres.clear();
        lastMarks.clear();
        lastOreLog = "";
        oreTicks = 0;
        oreRayAvailable = true;
        oreRayUnavailableLogged = false;
        if (logCleared && had) {
            System.out.println("[Nocturne] world feature ore=false cleared");
        }
    }

    private void updateOres(class_310 game, double ex, double ey, double ez) {
        class_1937 world = game.field_1687;
        if (world == null || !oreRayAvailable) {
            return;
        }
        oreWorld = world;
        oreEntity = game.field_1724;
        oreEyeX = ex;
        oreEyeY = ey;
        oreEyeZ = ez;
        int cx = (int) Math.floor(ex);
        int cy = (int) Math.floor(ey);
        int cz = (int) Math.floor(ez);
        List<VisibleOres.Mark> marks = visibleOres.update(oreView, ORE_FILTER, cx, cy, cz, ORE_RADIUS);
        if (!oreRayAvailable) {
            visibleOres.clear();
            lastMarks.clear();
            lastOreLog = "";
            return;
        }
        lastMarks.clear();
        lastMarks.addAll(marks);
        StringBuilder summary = new StringBuilder();
        for (VisibleOres.Mark mark : marks) {
            if (summary.length() > 0) {
                summary.append(", ");
            }
            summary.append(mark.x).append(',').append(mark.y).append(',').append(mark.z)
                    .append('=').append(mark.ore.id);
        }
        String log = "filter=all marks=" + marks.size()
                + (summary.length() == 0 ? "" : " [" + summary + "]");
        if (!log.equals(lastOreLog)) {
            lastOreLog = log;
            System.out.println("[Nocturne] ores " + log);
        }
    }

    private static int oreBlockId(class_1937 world, int x, int y, int z) {
        if (world == null) {
            return 0;
        }
        class_2680 state = world.method_8320(new class_2338(x, y, z));
        // 1.15.2 尚无 deepslate 矿石（1.17 加入）；仅基础矿石。
        // 1.15.2 has no deepslate ores (added in 1.17); base ores only.
        class_2248 block = state.method_11614();
        if (block == class_2246.field_10418) {
            return OreCatalog.BLOCK_COAL;
        }
        if (block == class_2246.field_10212) {
            return OreCatalog.BLOCK_IRON;
        }
        if (block == class_2246.field_10571) {
            return OreCatalog.BLOCK_GOLD;
        }
        if (block == class_2246.field_10442) {
            return OreCatalog.BLOCK_DIAMOND;
        }
        if (block == class_2246.field_10080) {
            return OreCatalog.BLOCK_REDSTONE;
        }
        if (block == class_2246.field_10090) {
            return OreCatalog.BLOCK_LAPIS;
        }
        if (block == class_2246.field_10013) {
            return OreCatalog.BLOCK_EMERALD;
        }
        if (block == class_2246.field_10213) {
            return OreCatalog.BLOCK_QUARTZ;
        }
        return 0;
    }

    private static boolean oreExposed(class_1937 world, int x, int y, int z) {
        return !oreOpaque(world, x + 1, y, z) || !oreOpaque(world, x - 1, y, z)
                || !oreOpaque(world, x, y + 1, z) || !oreOpaque(world, x, y - 1, z)
                || !oreOpaque(world, x, y, z + 1) || !oreOpaque(world, x, y, z - 1);
    }

    private static boolean oreOpaque(class_1937 world, int x, int y, int z) {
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

    private boolean oreRayVisible(int x, int y, int z) {
        if (!oreRayAvailable || oreWorld == null || oreEntity == null) {
            return false;
        }
        try {
            class_3965 hit = oreWorld.method_17742(new class_3959(
                    new class_243(oreEyeX, oreEyeY, oreEyeZ),
                    new class_243(x + 0.5, y + 0.5, z + 0.5),
                    class_3959.class_3960.field_17558,
                    class_3959.class_242.field_1348,
                    oreEntity));
            if (hit == null) {
                return false;
            }
            return new class_2338(x, y, z).equals(hit.method_17777());
        } catch (RuntimeException | LinkageError error) {
            oreRayAvailable = false;
            if (!oreRayUnavailableLogged) {
                oreRayUnavailableLogged = true;
                System.err.println("[Nocturne] world feature ore cleared (raycast unavailable): " + error);
            }
            return false;
        }
    }

    private void drawOres(int width, int height, float fov,
                          double cx, double cy, double cz, float yaw, float pitch) {
        for (VisibleOres.Mark mark : lastMarks) {
            double[] projected = ReferenceProjection.bounds(width, height, fov,
                    cx, cy, cz, yaw, pitch, mark.x + 0.5, mark.y, mark.z + 0.5,
                    0.5, 1.0, 8, bounds);
            if (projected == null) {
                continue;
            }
            int[] box = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                    width, height);
            if (box == null) {
                continue;
            }
            host.outline(box[0], box[1], box[2] - box[0], box[3] - box[1],
                    0xFF000000 | ORE_COLOR);
            host.centered(mark.ore.label, (box[0] + box[2]) / 2, box[1] - 2, ORE_LABEL_COLOR);
        }
    }

    private void updateTrajectory(class_310 game, float partial) {
        class_1657 player = game.field_1724;
        Trajectory.Kind held = heldThrowable(player);
        if (held == null) {
            loggedKind = null;
            aimKind = null;
            if (preview.active()) {
                preview.cancel();
                if (!clearedLogged) {
                    clearedLogged = true;
                    System.out.println("[Nocturne] traj preview cleared (no throwable held)");
                }
            }
            return;
        }
        if (!rayAvailable) {
            preview.cancel();
            loggedKind = null;
            aimKind = null;
            if (!clearedLogged) {
                clearedLogged = true;
                System.out.println("[Nocturne] traj preview cleared (raycast unavailable)");
            }
            return;
        }
        class_243 eye = player.method_5836(partial);
        double ox = eye.field_1352;
        double oy = eye.field_1351 - 0.1;
        double oz = eye.field_1350;
        // javap 核对：method_5705 = getYRot(partial)，method_5695 = getXRot(partial)。
        // javap verified: method_5705 = getYRot(partial), method_5695 = getXRot(partial).
        float aimYawNow = player.method_5705(partial);
        float aimPitchNow = player.method_5695(partial);
        boolean changed = held != aimKind
                || Math.abs(ox - aimX) > 1e-4
                || Math.abs(oy - aimY) > 1e-4
                || Math.abs(oz - aimZ) > 1e-4
                || Math.abs(aimYawNow - aimYaw) > 0.01f
                || Math.abs(aimPitchNow - aimPitch) > 0.01f;
        if (changed) {
            // 1.8.9 投掷初速度：箭 3.0，其余 1.5；产品路径 160 步。
            double speed = held == Trajectory.Kind.ARROW ? 3.0 : 1.5;
            double yawRad = Math.toRadians(aimYawNow);
            double pitchRad = Math.toRadians(aimPitchNow);
            double mx = -Math.sin(yawRad) * Math.cos(pitchRad) * speed;
            double my = -Math.sin(pitchRad) * speed;
            double mz = Math.cos(yawRad) * Math.cos(pitchRad) * speed;
            rayWorld = game.field_1687;
            rayEntity = player;
            rayFailed = false;
            preview.aim(held, ox, oy, oz, mx, my, mz, collision, TRAJ_STEPS);
            if (rayFailed) {
                preview.cancel();
                loggedKind = null;
                aimKind = null;
                if (!clearedLogged) {
                    clearedLogged = true;
                    System.out.println("[Nocturne] traj preview cleared (raycast unavailable)");
                }
                return;
            }
            aimKind = held;
            aimX = ox;
            aimY = oy;
            aimZ = oz;
            aimYaw = aimYawNow;
            aimPitch = aimPitchNow;
        }
        clearedLogged = false;
        if (held != loggedKind) {
            loggedKind = held;
            Trajectory.Result result = preview.result();
            if (result != null) {
                System.out.println("[Nocturne] traj preview kind=" + held
                        + " axis=" + result.axis + " ticks=" + result.ticks
                        + " x=" + fmt(result.x) + " y=" + fmt(result.y)
                        + " z=" + fmt(result.z));
            }
        }
    }

    private static Trajectory.Kind heldThrowable(class_1657 player) {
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

    private Trajectory.Hit castRay(class_1937 world, double x0, double y0, double z0,
                                   double x1, double y1, double z1) {
        if (world == null || rayEntity == null || !rayAvailable) {
            rayFailed = true;
            return null;
        }
        try {
            class_3965 hit = world.method_17742(new class_3959(
                    new class_243(x0, y0, z0), new class_243(x1, y1, z1),
                    class_3959.class_3960.field_17558,
                    class_3959.class_242.field_1348,
                    rayEntity));
            if (hit == null) {
                return null;
            }
            class_243 p = hit.method_17784();
            class_2350 side = hit.method_17780();
            String axis = side == null ? "NONE" : side.method_10166().toString();
            return new Trajectory.Hit(p.field_1352, p.field_1351, p.field_1350, axis);
        } catch (RuntimeException | LinkageError error) {
            rayAvailable = false;
            rayFailed = true;
            if (!rayUnavailableLogged) {
                rayUnavailableLogged = true;
                System.err.println("[Nocturne] traj preview unavailable: " + error);
            }
            return null;
        }
    }

    private void drawTrajectory(int width, int height, float fov,
                                double cx, double cy, double cz, float yaw, float pitch,
                                int fontHeight) {
        Trajectory.Result result = preview.result();
        if (result == null) {
            return;
        }
        for (double[] point : result.path) {
            double[] projected = ReferenceProjection.bounds(width, height, fov,
                    cx, cy, cz, yaw, pitch, point[0], point[1], point[2], 0, 0,
                    fontHeight, bounds);
            if (projected == null) {
                continue;
            }
            int x = (int) Math.round(projected[4]);
            int y = (int) Math.round(projected[5] + 12 + fontHeight);
            if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) {
                continue;
            }
            host.fill(x - 1, y - 1, 2, 2, TRAJ_COLOR);
        }
        double[] end = ReferenceProjection.bounds(width, height, fov,
                cx, cy, cz, yaw, pitch, result.x, result.y, result.z, 0.15, 0.15,
                fontHeight, bounds);
        if (end != null) {
            int[] clip = Esp2D.clip(end[0], end[1], end[2], end[3], width, height);
            if (clip != null) {
                host.outline(clip[0], clip[1], Math.max(2, clip[2] - clip[0]),
                        Math.max(2, clip[3] - clip[1]), TRAJ_COLOR);
            }
        }
    }

    private static class_243 lerpPos(class_1297 entity, float partial) {
        // 1.15.2 无 getLerpedPos，按上一 tick 与当前坐标线性插值。
        // 1.15.2 lacks getLerpedPos; linearly interpolate previous-tick and current positions.
        class_243 current = entity.method_19538();
        return new class_243(
                entity.field_6014 + (current.field_1352 - entity.field_6014) * partial,
                entity.field_6036 + (current.field_1351 - entity.field_6036) * partial,
                entity.field_5969 + (current.field_1350 - entity.field_5969) * partial);
    }

    private static String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.4f", value);
    }
}
