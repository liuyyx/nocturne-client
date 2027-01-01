package nocturne;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import nocturne.world.Esp2D;
import nocturne.world.NameTagStyle;
import nocturne.world.OreCatalog;
import nocturne.world.Trajectory;
import nocturne.world.VisibleOres;

/** Shared world presenter for names/worldEsp/worldTraj/worldOre; depends only on capabilities. */
public final class WorldPresenter {
    private static final int TRAJ_COLOR = 0x60D8FF;
    private static final int TRAJ_STEPS = 160;
    private static final int ORE_COLOR = 0xFFC857;
    private static final int ORE_LABEL_COLOR = 0xFFFFE0A0;
    private static final int ORE_RADIUS = 8;
    private static final Set<OreCatalog.Ore> ORE_FILTER = EnumSet.allOf(OreCatalog.Ore.class);

    private final WorldCapabilities.SettingsView settings;
    private final WorldCapabilities.RuntimeReporter runtime;
    private final WorldCapabilities.Camera camera;
    private final WorldCapabilities.Entities entities;
    private final WorldCapabilities.BlockRay blocks;
    private final WorldCapabilities.Render render;
    private final WorldCapabilities.Player player;
    private final WorldCapabilities.World world;
    private final WorldCapabilities.ScanOrigin scanOrigin;
    private final boolean oreOnTick;
    private final String trajDisabledMessage;
    private final boolean legacyNames;
    private final WorldCapabilities.Projectiles projectiles;
    private final double[] bounds = new double[6];
    private final Trajectory.Preview preview = new Trajectory.Preview();
    private final VisibleOres visibleOres = new VisibleOres();
    private final List<VisibleOres.Mark> lastMarks = new ArrayList<>();
    private Object lastWorld;
    private Object rayWorld;
    private Object oreWorld;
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
    private Trajectory.Kind projectileClearedKind;
    private boolean rayAvailable = true;
    private boolean rayFailed;
    private boolean rayUnavailableLogged;

    public WorldPresenter(WorldCapabilities.SettingsView settings,
            WorldCapabilities.RuntimeReporter runtime, WorldCapabilities.Context context) {
        this(settings, runtime, context, true);
    }

    public WorldPresenter(WorldCapabilities.SettingsView settings,
            WorldCapabilities.RuntimeReporter runtime, WorldCapabilities.Context context,
            boolean legacyNames) {
        this.settings = settings;
        this.runtime = runtime;
        this.camera = context.camera();
        this.entities = context.entities();
        this.blocks = context.blocks();
        this.render = context.render();
        this.player = context.player();
        this.world = context.world();
        this.scanOrigin = context.scanOrigin();
        WorldCapabilities.TickDriver tickDriver = context.tickDriver();
        this.oreOnTick = tickDriver != null && tickDriver.oreScanOnTick();
        this.trajDisabledMessage = context.trajDisabledMessage();
        this.projectiles = context.projectiles();
        this.legacyNames = legacyNames;
    }

    /** Clears world-local state and runtime tokens on world leave/switch. */
    public void leaveWorld() {
        preview.cancel();
        resetPreview();
        resetOreState(false);
        wasTrajOn = false;
        wasOreOn = false;
        lastWorld = null;
        clearedLogged = false;
        rayAvailable = true;
        rayFailed = false;
        rayUnavailableLogged = false;
        runtime.runtime("worldEsp", null);
        runtime.runtime("worldOre", null);
        runtime.runtime("worldTraj", null);
        if (legacyNames) {
            runtime.runtime("names", null);
        }
    }

    /** Client-tick driven ore scan cadence for hosts that opt into TickDriver. */
    public void tick() {
        if (!oreOnTick) {
            return;
        }
        Object currentWorld = world.worldObject();
        if (currentWorld != lastWorld) {
            lastWorld = currentWorld;
            resetPreview();
            resetOreState(false);
            wasOreOn = settings.flag("worldOre", false);
        }
        if (!settings.flag("worldOre", false)) {
            return;
        }
        if (!wasOreOn) {
            enableOre();
        }
        if (oreRayAvailable) {
            oreTicks++;
            if (oreTicks % 10 == 0) {
                updateOres(scanOrigin.scanX(), scanOrigin.scanY(), scanOrigin.scanZ());
            }
        }
    }

    private void enableOre() {
        wasOreOn = true;
        oreTicks = 0;
        lastOreLog = "";
        oreRayAvailable = true;
        oreRayUnavailableLogged = false;
        System.out.println("[Nocturne] world feature ore=true");
    }

    public void render(int width, int height, float partial) {
        boolean namesOn = legacyNames && settings.flag("names", false);
        boolean espOn = settings.flag("worldEsp", false);
        boolean trajOn = settings.flag("worldTraj", false);
        boolean oreOn = settings.flag("worldOre", false);
        if (legacyNames) {
            runtime.runtime("names", namesOn ? "active" : null);
        }
        runtime.runtime("worldEsp", espOn ? "active" : null);
        runtime.runtime("worldOre", oreOn ? "active" : null);
        if (!namesOn && !espOn && !trajOn && !oreOn) {
            if (!wasTrajOn && !wasOreOn && !preview.active() && lastMarks.isEmpty()
                    && loggedKind == null && aimKind == null && !clearedLogged
                    && rayAvailable && !rayFailed && !rayUnavailableLogged) {
                runtime.runtime("worldTraj", null);
                return;
            }
            Object currentWorld = world.worldObject();
            if (currentWorld != lastWorld) {
                lastWorld = currentWorld;
                resetPreview();
                resetOreState(true);
            }
            if (preview.active()) {
                preview.cancel();
            }
            if (wasTrajOn) {
                System.out.println(trajDisabledMessage);
            }
            wasTrajOn = false;
            loggedKind = null;
            aimKind = null;
            clearedLogged = false;
            projectileClearedKind = null;
            rayAvailable = true;
            rayFailed = false;
            rayUnavailableLogged = false;
            runtime.runtime("worldTraj", null);
            if (wasOreOn || !lastMarks.isEmpty()) {
                resetOreState(true);
                wasOreOn = false;
            }
            return;
        }
        Object currentWorld = world.worldObject();
        if (currentWorld != lastWorld) {
            lastWorld = currentWorld;
            resetPreview();
            if (oreOnTick) {
                resetOreState(false);
                wasOreOn = oreOn;
            } else {
                resetOreState(true);
            }
        }
        int fontHeight = render.fontHeight();
        double cx = camera.eyeX();
        double cy = camera.eyeY();
        double cz = camera.eyeZ();
        float fov = camera.fov();
        float yaw = camera.yaw();
        float pitch = camera.pitch();
        if (!trajOn) {
            if (wasTrajOn) {
                if (preview.active()) {
                    preview.cancel();
                }
                System.out.println(trajDisabledMessage);
            }
            wasTrajOn = false;
            loggedKind = null;
            aimKind = null;
            clearedLogged = false;
            projectileClearedKind = null;
            rayAvailable = true;
            rayFailed = false;
            rayUnavailableLogged = false;
            runtime.runtime("worldTraj", null);
        } else {
            wasTrajOn = true;
            updateTrajectory(partial);
            runtime.runtime("worldTraj", preview.active() ? "active" : "idle");
        }
        if (!oreOn) {
            if (wasOreOn) {
                resetOreState(true);
                wasOreOn = false;
            }
        } else {
            if (!wasOreOn) {
                enableOre();
            }
            if (!oreOnTick && oreRayAvailable) {
                oreTicks++;
                if (oreTicks % 10 == 0) {
                    updateOres(scanOrigin.scanX(), scanOrigin.scanY(), scanOrigin.scanZ());
                }
            }
        }
        if (oreOn && !lastMarks.isEmpty()) {
            drawOres(width, height, fov, cx, cy, cz, yaw, pitch);
        }
        if (namesOn || espOn) {
            for (WorldCapabilities.EntityView entity : entities.entities(partial)) {
                if (entity.self) {
                    continue;
                }
                String rawName = entity.name == null ? "" : entity.name;
                if (!entity.living && !entity.fixture) {
                    continue;
                }
                double[] projected = ReferenceProjection.bounds(width, height, fov,
                        cx, cy, cz, yaw, pitch, entity.x, entity.y, entity.z,
                        entity.width / 2.0, entity.height, fontHeight, bounds);
                if (projected == null) {
                    continue;
                }
                int[] clip = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                        width, height);
                if (clip == null) {
                    continue;
                }
                Esp2D.Visibility visibility = entity.visible
                        ? Esp2D.Visibility.VISIBLE : Esp2D.Visibility.OCCLUDED;
                if (espOn && Esp2D.renderable(visibility, true)) {
                    render.outline(clip[0], clip[1], clip[2] - clip[0], clip[3] - clip[1],
                            NameTagStyle.DEFAULT_COLOR);
                }
                if (namesOn && visibility == Esp2D.Visibility.VISIBLE) {
                    String label = rawName.isEmpty() ? "Entity" : NameTagStyle.display(rawName);
                    int x = (int) Math.round(projected[4]);
                    int baseline = (int) Math.round(projected[5] + fontHeight);
                    render.centered(label, x, baseline, NameTagStyle.DEFAULT_COLOR);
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
        projectileClearedKind = null;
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

    private void updateOres(double ex, double ey, double ez) {
        Object currentWorld = world.worldObject();
        if (currentWorld == null || !oreRayAvailable) {
            return;
        }
        oreWorld = currentWorld;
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

    private int oreBlockId(Object world, int x, int y, int z) {
        if (world == null) {
            return 0;
        }
        String name = blocks.blockName(world, x, y, z);
        if ("coal_ore".equals(name) || "deepslate_coal_ore".equals(name)) {
            return OreCatalog.BLOCK_COAL;
        }
        if ("iron_ore".equals(name) || "deepslate_iron_ore".equals(name)) {
            return OreCatalog.BLOCK_IRON;
        }
        if ("gold_ore".equals(name) || "deepslate_gold_ore".equals(name)) {
            return OreCatalog.BLOCK_GOLD;
        }
        if ("diamond_ore".equals(name) || "deepslate_diamond_ore".equals(name)) {
            return OreCatalog.BLOCK_DIAMOND;
        }
        if ("redstone_ore".equals(name) || "deepslate_redstone_ore".equals(name)) {
            return OreCatalog.BLOCK_REDSTONE;
        }
        if ("lapis_ore".equals(name) || "deepslate_lapis_ore".equals(name)) {
            return OreCatalog.BLOCK_LAPIS;
        }
        if ("emerald_ore".equals(name) || "deepslate_emerald_ore".equals(name)) {
            return OreCatalog.BLOCK_EMERALD;
        }
        if ("nether_quartz_ore".equals(name)) {
            return OreCatalog.BLOCK_QUARTZ;
        }
        return 0;
    }

    private boolean oreExposed(Object world, int x, int y, int z) {
        return !oreOpaque(world, x + 1, y, z) || !oreOpaque(world, x - 1, y, z)
                || !oreOpaque(world, x, y + 1, z) || !oreOpaque(world, x, y - 1, z)
                || !oreOpaque(world, x, y, z + 1) || !oreOpaque(world, x, y, z - 1);
    }

    private boolean oreOpaque(Object world, int x, int y, int z) {
        if (world == null) {
            return true;
        }
        return blocks.solid(world, x, y, z);
    }

    private boolean oreRayVisible(int x, int y, int z) {
        if (!oreRayAvailable || oreWorld == null) {
            return false;
        }
        try {
            WorldCapabilities.RayHit hit = blocks.raycast(oreWorld, oreEyeX, oreEyeY, oreEyeZ,
                    x + 0.5, y + 0.5, z + 0.5);
            if (hit == null) {
                return false;
            }
            return hit.blockX == x && hit.blockY == y && hit.blockZ == z;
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
            render.outline(box[0], box[1], box[2] - box[0], box[3] - box[1], ORE_COLOR);
            render.centered(mark.ore.label, (box[0] + box[2]) / 2, box[1] - 2, ORE_LABEL_COLOR);
        }
    }

    private void updateTrajectory(float partial) {
        Trajectory.Kind held = player.mainHandKind();
        if (held == null) {
            if (projectiles != null) {
                projectiles.inactive();
            }
            loggedKind = null;
            aimKind = null;
            projectileClearedKind = null;
            if (preview.active()) {
                preview.cancel();
                if (!clearedLogged) {
                    clearedLogged = true;
                    System.out.println("[Nocturne] traj preview cleared (no throwable held)");
                }
            }
            return;
        }
        if (projectileClearedKind != null && projectileClearedKind != held) {
            projectileClearedKind = null;
        }
        if (projectiles != null && projectiles.ended(held)) {
            if (preview.active()) {
                preview.cancel();
            }
            loggedKind = null;
            aimKind = null;
            projectileClearedKind = held;
            if (!clearedLogged) {
                clearedLogged = true;
                System.out.println("[Nocturne] traj preview cleared (projectile ended)");
            }
            return;
        }
        if (projectileClearedKind == held) {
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
        double ox = player.eyeX(partial);
        double oy = player.eyeY(partial) - 0.1;
        double oz = player.eyeZ(partial);
        float aimYawNow = player.yaw(partial);
        float aimPitchNow = player.pitch(partial);
        boolean changed = held != aimKind
                || Math.abs(ox - aimX) > 1e-4
                || Math.abs(oy - aimY) > 1e-4
                || Math.abs(oz - aimZ) > 1e-4
                || Math.abs(aimYawNow - aimYaw) > 0.01f
                || Math.abs(aimPitchNow - aimPitch) > 0.01f;
        if (changed) {
            // 投掷初速度：箭 3.0，其余 1.5；产品路径 160 步。
            // Throw speed: arrow 3.0, others 1.5; product path uses 160 steps.
            double speed = held == Trajectory.Kind.ARROW ? 3.0 : 1.5;
            double yawRad = Math.toRadians(aimYawNow);
            double pitchRad = Math.toRadians(aimPitchNow);
            double mx = -Math.sin(yawRad) * Math.cos(pitchRad) * speed;
            double my = -Math.sin(pitchRad) * speed;
            double mz = Math.cos(yawRad) * Math.cos(pitchRad) * speed;
            rayWorld = world.worldObject();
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

    private Trajectory.Hit castRay(Object world, double x0, double y0, double z0,
                                   double x1, double y1, double z1) {
        if (world == null || !rayAvailable) {
            rayFailed = true;
            return null;
        }
        try {
            WorldCapabilities.RayHit hit = blocks.raycast(world, x0, y0, z0, x1, y1, z1);
            if (hit == null) {
                return null;
            }
            return new Trajectory.Hit(hit.x, hit.y, hit.z, hit.axis);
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
        int lastX = 0;
        int lastY = 0;
        boolean have = false;
        for (double[] point : result.path) {
            double[] projected = ReferenceProjection.bounds(width, height, fov,
                    cx, cy, cz, yaw, pitch, point[0], point[1], point[2], 0, 0,
                    fontHeight, bounds);
            if (projected == null) {
                have = false;
                continue;
            }
            int x = (int) Math.round(projected[4]);
            int y = (int) Math.round(projected[5] + 12 + fontHeight);
            if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) {
                have = false;
                continue;
            }
            if (have && (x != lastX || y != lastY)) {
                render.line(lastX, lastY, x, y, TRAJ_COLOR, 2);
            }
            lastX = x;
            lastY = y;
            have = true;
        }
        double[] end = ReferenceProjection.bounds(width, height, fov,
                cx, cy, cz, yaw, pitch, result.x, result.y, result.z, 0.15, 0.15,
                fontHeight, bounds);
        if (end != null) {
            int[] clip = Esp2D.clip(end[0], end[1], end[2], end[3], width, height);
            if (clip != null) {
                render.outline(clip[0], clip[1], Math.max(2, clip[2] - clip[0]),
                        Math.max(2, clip[3] - clip[1]), TRAJ_COLOR, 1);
            }
        }
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }
}
