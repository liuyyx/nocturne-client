package nocturne;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import nocturne.world.Esp2D;
import nocturne.world.NameTagStyle;
import nocturne.world.OreCatalog;
import nocturne.world.Trajectory;
import nocturne.world.VisibleOres;

// Fabric 26.3 产品世界层适配：names / worldEsp / worldTraj / worldOre；复用纯模型与 Host 绘制。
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
    private Level lastWorld;
    private Level rayWorld;
    private Entity rayEntity;
    private Level oreWorld;
    private Entity oreEntity;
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

    void render(Minecraft game, int width, int height, float fov,
                double cx, double cy, double cz, float yaw, float pitch, float partial) {
        boolean namesOn = settings.flag("names", false);
        boolean espOn = settings.flag("worldEsp", false);
        boolean trajOn = settings.flag("worldTraj", false);
        boolean oreOn = settings.flag("worldOre", false);
        settings.runtime("names", namesOn ? "active" : null);
        settings.runtime("worldEsp", espOn ? "active" : null);
        settings.runtime("worldOre", oreOn ? "active" : null);
        if (game.level != lastWorld) {
            lastWorld = game.level;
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
            for (Entity entity : game.level.entitiesForRendering()) {
                if (entity == game.player) {
                    continue;
                }
                String rawName = entity.getName() == null ? "" : entity.getName().getString();
                boolean living = entity instanceof LivingEntity;
                boolean fixture = entity instanceof ArmorStand
                        && (Markers.fixture(rawName) || NameTagStyle.isFixture(rawName));
                if (!living && !fixture) {
                    continue;
                }
                Vec3 p = entity.getPosition(partial);
                double radius = entity.getBbWidth() / 2.0;
                double size = entity.getBbHeight();
                double[] projected = ReferenceProjection.bounds(width, height, fov,
                        cx, cy, cz, yaw, pitch, p.x, p.y, p.z, radius, size, fontHeight, bounds);
                if (projected == null) {
                    continue;
                }
                int[] clip = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                        width, height);
                if (clip == null) {
                    continue;
                }
                Esp2D.Visibility visibility = game.player.hasLineOfSight(entity)
                        ? Esp2D.Visibility.VISIBLE : Esp2D.Visibility.OCCLUDED;
                if (espOn && Esp2D.renderable(visibility, true)) {
                    host.outline(clip[0], clip[1], clip[2] - clip[0], clip[3] - clip[1],
                            NameTagStyle.DEFAULT_COLOR);
                }
                if (namesOn && visibility == Esp2D.Visibility.VISIBLE) {
                    String label = rawName.isEmpty() ? "Entity" : NameTagStyle.display(rawName);
                    int x = (int) Math.round(projected[4]);
                    int baseline = (int) Math.round(projected[5] + fontHeight);
                    host.centered(label, x, baseline, NameTagStyle.DEFAULT_COLOR);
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

    private void updateOres(Minecraft game, double ex, double ey, double ez) {
        Level world = game.level;
        if (world == null || !oreRayAvailable) {
            return;
        }
        oreWorld = world;
        oreEntity = game.player;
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

    private static int oreBlockId(Level world, int x, int y, int z) {
        if (world == null) {
            return 0;
        }
        BlockState state = world.getBlockState(new BlockPos(x, y, z));
        Block block = state.getBlock();
        if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) {
            return OreCatalog.BLOCK_COAL;
        }
        if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) {
            return OreCatalog.BLOCK_IRON;
        }
        if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE) {
            return OreCatalog.BLOCK_GOLD;
        }
        if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) {
            return OreCatalog.BLOCK_DIAMOND;
        }
        if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) {
            return OreCatalog.BLOCK_REDSTONE;
        }
        if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) {
            return OreCatalog.BLOCK_LAPIS;
        }
        if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) {
            return OreCatalog.BLOCK_EMERALD;
        }
        if (block == Blocks.NETHER_QUARTZ_ORE) {
            return OreCatalog.BLOCK_QUARTZ;
        }
        return 0;
    }

    private static boolean oreExposed(Level world, int x, int y, int z) {
        return !oreOpaque(world, x + 1, y, z) || !oreOpaque(world, x - 1, y, z)
                || !oreOpaque(world, x, y + 1, z) || !oreOpaque(world, x, y - 1, z)
                || !oreOpaque(world, x, y, z + 1) || !oreOpaque(world, x, y, z - 1);
    }

    private static boolean oreOpaque(Level world, int x, int y, int z) {
        if (world == null) {
            return true;
        }
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        return !state.getCollisionShape(world, pos).isEmpty();
    }

    private boolean oreRayVisible(int x, int y, int z) {
        if (!oreRayAvailable || oreWorld == null || oreEntity == null) {
            return false;
        }
        try {
            BlockHitResult hit = oreWorld.clip(new ClipContext(
                    new Vec3(oreEyeX, oreEyeY, oreEyeZ),
                    new Vec3(x + 0.5, y + 0.5, z + 0.5),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, oreEntity));
            if (hit == null) {
                return false;
            }
            BlockPos pos = hit.getBlockPos();
            return pos != null && pos.equals(new BlockPos(x, y, z));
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
            host.outline(box[0], box[1], box[2] - box[0], box[3] - box[1], ORE_COLOR);
            host.centered(mark.ore.label, (box[0] + box[2]) / 2, box[1] - 2, ORE_LABEL_COLOR);
        }
    }

    private void updateTrajectory(Minecraft game, float partial) {
        Player player = game.player;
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
        Vec3 eye = player.getEyePosition(partial);
        double ox = eye.x;
        double oy = eye.y - 0.1;
        double oz = eye.z;
        float aimYawNow = player.getYRot(partial);
        float aimPitchNow = player.getXRot(partial);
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
            rayWorld = game.level;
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

    private static Trajectory.Kind heldThrowable(Player player) {
        if (player == null) {
            return null;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        if (item == Items.BOW) {
            return Trajectory.Kind.ARROW;
        }
        if (item == Items.SNOWBALL) {
            return Trajectory.Kind.SNOWBALL;
        }
        if (item == Items.EGG) {
            return Trajectory.Kind.EGG;
        }
        if (item == Items.ENDER_PEARL) {
            return Trajectory.Kind.ENDER_PEARL;
        }
        return null;
    }

    private Trajectory.Hit castRay(Level world, double x0, double y0, double z0,
                                   double x1, double y1, double z1) {
        if (world == null || rayEntity == null || !rayAvailable) {
            rayFailed = true;
            return null;
        }
        try {
            BlockHitResult hit = world.clip(new ClipContext(
                    new Vec3(x0, y0, z0), new Vec3(x1, y1, z1),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, rayEntity));
            if (hit == null) {
                return null;
            }
            Vec3 p = hit.getLocation();
            String axis = hit.getDirection().getAxis().name().toLowerCase(java.util.Locale.ROOT);
            return new Trajectory.Hit(p.x, p.y, p.z, axis);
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

    private static String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.4f", value);
    }
}
