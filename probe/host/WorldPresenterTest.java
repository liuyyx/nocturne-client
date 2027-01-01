package nocturne;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import nocturne.world.Trajectory;

/** Pure capability/fake-host checks for the shared WorldPresenter. */
public final class WorldPresenterTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) throws Exception {
        disabledEarlyExit();
        legacyNamesDoesNotReportNames();
        legacyNamesRuntimeAndEsp();
        enabledRuntimeLogsAndClear();
        cameraAndScanOriginSeparated();
        tickDrivenOreCadence();
        leaveWorldClearsRuntimeAndState();
        trajectoryDrawWidths();
        projectileClearsPreviewAndSuppresses();
        worldSwitchClearsPreviewAndOre();
        tickDrivenWorldSwitchAndEntry();
        tickDrivenTenTicksBeforeFirstRender();
        trajDisabledMessagePerHost();
        capabilityOnlySignatures();
        System.out.println("WorldPresenterTest passed: " + checks + " checks");
    }

    private static final class FakeSettings implements WorldCapabilities.SettingsView {
        final List<String> queried = new ArrayList<String>();
        boolean names;
        boolean esp;
        boolean traj;
        boolean ore;

        @Override
        public boolean flag(String id, boolean fallback) {
            queried.add(id);
            if ("names".equals(id)) {
                return names;
            }
            if ("worldEsp".equals(id)) {
                return esp;
            }
            if ("worldTraj".equals(id)) {
                return traj;
            }
            if ("worldOre".equals(id)) {
                return ore;
            }
            return fallback;
        }
    }

    private static final class FakeRuntime implements WorldCapabilities.RuntimeReporter {
        final List<String> events = new ArrayList<String>();

        @Override
        public void runtime(String id, String token) {
            events.add(id + ":" + token);
        }

        boolean has(String id, String token) {
            return events.contains(id + ":" + token);
        }

        String last(String id) {
            String prefix = id + ":";
            for (int i = events.size() - 1; i >= 0; i--) {
                if (events.get(i).startsWith(prefix)) {
                    return events.get(i);
                }
            }
            return null;
        }
    }

    private static final class FakeWorld implements WorldCapabilities.World {
        Object object = new Object();
        long generation;
        int accesses;

        @Override
        public Object worldObject() {
            accesses++;
            return object;
        }

        @Override
        public long generation() {
            return generation;
        }
    }

    private static final class FakeCamera implements WorldCapabilities.Camera {
        int accesses;
        double x;
        double y;
        double z;
        float yaw;
        float pitch;
        float fov = 70f;
        int view;

        @Override
        public double eyeX() {
            accesses++;
            return x;
        }

        @Override
        public double eyeY() {
            accesses++;
            return y;
        }

        @Override
        public double eyeZ() {
            accesses++;
            return z;
        }

        @Override
        public float yaw() {
            accesses++;
            return yaw;
        }

        @Override
        public float pitch() {
            accesses++;
            return pitch;
        }

        @Override
        public float fov() {
            accesses++;
            return fov;
        }

        @Override
        public int thirdPersonView() {
            return view;
        }
    }

    private static final class FakePlayer implements WorldCapabilities.Player {
        int accesses;
        double x = 0.5;
        double y = 10.0;
        double z = 0.5;
        float yaw;
        float pitch;
        Trajectory.Kind held = Trajectory.Kind.ARROW;

        @Override
        public double eyeX(float partial) {
            accesses++;
            return x;
        }

        @Override
        public double eyeY(float partial) {
            accesses++;
            return y;
        }

        @Override
        public double eyeZ(float partial) {
            accesses++;
            return z;
        }

        @Override
        public double x() {
            return x;
        }

        @Override
        public double y() {
            return y;
        }

        @Override
        public double z() {
            return z;
        }

        @Override
        public float yaw(float partial) {
            return yaw;
        }

        @Override
        public float pitch(float partial) {
            return pitch;
        }

        @Override
        public Trajectory.Kind mainHandKind() {
            accesses++;
            return held;
        }
    }

    private static final class FakeProjectiles implements WorldCapabilities.Projectiles {
        int accesses;
        int endedCalls;
        int inactiveCalls;
        Trajectory.Kind ended;

        @Override
        public boolean ended(Trajectory.Kind kind) {
            accesses++;
            endedCalls++;
            if (kind != null && kind == ended) {
                ended = null;
                return true;
            }
            return false;
        }

        @Override
        public void inactive() {
            inactiveCalls++;
        }
    }

    private static final class FakeEntities implements WorldCapabilities.Entities {
        final List<WorldCapabilities.EntityView> list =
                new ArrayList<WorldCapabilities.EntityView>();
        int accesses;

        @Override
        public List<WorldCapabilities.EntityView> entities(float partial) {
            accesses++;
            return list;
        }
    }

    private static final class FakeBlocks implements WorldCapabilities.BlockRay {
        int accesses;
        String oreName = "";
        int oreX;
        int oreY;
        int oreZ;
        boolean rayHit;
        double lastRayX0 = Double.NaN;
        double lastRayY0 = Double.NaN;
        double lastRayZ0 = Double.NaN;

        @Override
        public WorldCapabilities.RayHit raycast(Object world, double x0, double y0, double z0,
                double x1, double y1, double z1) {
            accesses++;
            lastRayX0 = x0;
            lastRayY0 = y0;
            lastRayZ0 = z0;
            if (!rayHit) {
                return null;
            }
            if (Math.abs(x1 - (oreX + 0.5)) < 0.01 && Math.abs(y1 - (oreY + 0.5)) < 0.01
                    && Math.abs(z1 - (oreZ + 0.5)) < 0.01) {
                return new WorldCapabilities.RayHit(oreX, oreY, oreZ,
                        oreX + 0.5, oreY + 0.5, oreZ + 0.5, "Y");
            }
            return null;
        }

        @Override
        public int blockId(Object world, int x, int y, int z) {
            accesses++;
            return 0;
        }

        @Override
        public boolean isAir(Object world, int x, int y, int z) {
            accesses++;
            return true;
        }

        @Override
        public boolean solid(Object world, int x, int y, int z) {
            accesses++;
            return false;
        }

        @Override
        public String blockName(Object world, int x, int y, int z) {
            accesses++;
            return x == oreX && y == oreY && z == oreZ ? oreName : "";
        }
    }

    private static final class FakeRender implements WorldCapabilities.Render {
        int accesses;
        int outlines;
        int centered;
        int fills;
        int lines;
        int lineWidthTwo;
        int explicitWidthOne;
        int degenerateLines;

        @Override
        public void project(double x, double y, double z) {
            accesses++;
        }

        @Override
        public void outline(int x, int y, int w, int h, int color) {
            accesses++;
            outlines++;
        }

        @Override
        public void outline(int x, int y, int w, int h, int color, int width) {
            accesses++;
            outlines++;
            if (width == 1) {
                explicitWidthOne++;
            }
        }

        @Override
        public void line(int x0, int y0, int x1, int y1, int color, int width) {
            accesses++;
            lines++;
            if (x0 == x1 && y0 == y1) {
                degenerateLines++;
            }
            if (width == 2) {
                lineWidthTwo++;
            }
        }

        @Override
        public void centered(String text, int x, int y, int color) {
            accesses++;
            centered++;
        }

        @Override
        public void fill(int x, int y, int w, int h, int color) {
            accesses++;
            fills++;
        }

        @Override
        public int textWidth(String text) {
            accesses++;
            return text == null ? 0 : text.length() * 6;
        }

        @Override
        public int fontHeight() {
            accesses++;
            return 16;
        }
    }

    private static final class FakeContext implements WorldCapabilities.Context {
        final FakeCamera camera = new FakeCamera();
        final FakeScanOrigin scan = new FakeScanOrigin();
        final FakePlayer player = new FakePlayer();
        final FakeProjectiles projectiles = new FakeProjectiles();
        final FakeEntities entities = new FakeEntities();
        final FakeBlocks blocks = new FakeBlocks();
        final FakeRender render = new FakeRender();
        final FakeWorld world = new FakeWorld();
        boolean tickDriven;
        String trajDisabledMessage = "[Nocturne] traj preview cleared (disabled)";
        private final WorldCapabilities.TickDriver tickDriver =
                new WorldCapabilities.TickDriver() {
                    @Override
                    public boolean oreScanOnTick() {
                        return true;
                    }
                };

        @Override
        public WorldCapabilities.Camera camera() {
            return camera;
        }

        @Override
        public WorldCapabilities.Entities entities() {
            return entities;
        }

        @Override
        public WorldCapabilities.BlockRay blocks() {
            return blocks;
        }

        @Override
        public WorldCapabilities.Render render() {
            return render;
        }

        @Override
        public WorldCapabilities.Player player() {
            return player;
        }

        @Override
        public WorldCapabilities.World world() {
            return world;
        }

        @Override
        public WorldCapabilities.ScanOrigin scanOrigin() {
            return scan;
        }

        @Override
        public WorldCapabilities.TickDriver tickDriver() {
            return tickDriven ? tickDriver : null;
        }

        @Override
        public String trajDisabledMessage() {
            return trajDisabledMessage;
        }

        @Override
        public WorldCapabilities.Projectiles projectiles() {
            return projectiles;
        }
    }

    private static final class FakeScanOrigin implements WorldCapabilities.ScanOrigin {
        int accesses;
        double x;
        double y;
        double z;

        @Override
        public double scanX() {
            accesses++;
            return x;
        }

        @Override
        public double scanY() {
            accesses++;
            return y;
        }

        @Override
        public double scanZ() {
            accesses++;
            return z;
        }
    }

    private static String captureOut(Runnable action) {
        PrintStream previous = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream capture = new PrintStream(buffer);
        System.setOut(capture);
        try {
            action.run();
        } finally {
            System.setOut(previous);
            capture.flush();
        }
        return buffer.toString();
    }

    private static void disabledEarlyExit() {
        FakeSettings settings = new FakeSettings();
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        presenter.render(320, 180, 0.5f);
        check(context.camera.accesses == 0 && context.entities.accesses == 0
                        && context.blocks.accesses == 0 && context.render.accesses == 0
                        && context.player.accesses == 0 && context.world.accesses == 0,
                "disabled presenter does not access render capabilities");
        check(!settings.queried.contains("names"),
                "legacyNames=false does not query or report names");
        check(runtime.has("worldEsp", "null") && runtime.has("worldOre", "null")
                        && runtime.has("worldTraj", "null"),
                "disabled presenter clears runtime tokens");
        check(!runtime.events.contains("names:null"), "disabled legacyNames=false emits no names runtime");
    }

    private static void legacyNamesDoesNotReportNames() {
        FakeSettings settings = new FakeSettings();
        settings.names = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        presenter.render(320, 180, 0.0f);
        check(!settings.queried.contains("names") && !runtime.events.contains("names:active")
                        && !runtime.events.contains("names:null"),
                "names flag is ignored when legacyNames=false");
    }

    private static void legacyNamesRuntimeAndEsp() {
        FakeSettings off = new FakeSettings();
        FakeRuntime offRuntime = new FakeRuntime();
        FakeContext offContext = new FakeContext();
        final WorldPresenter offPresenter = new WorldPresenter(off, offRuntime, offContext, true);
        captureOut(() -> offPresenter.render(320, 180, 0.0f));
        check(offRuntime.has("names", "null") && offContext.entities.accesses == 0,
                "legacyNames=true disabled reports names null without entity access");

        FakeSettings settings = new FakeSettings();
        settings.names = true;
        settings.esp = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, true);
        String logs = captureOut(() -> presenter.render(320, 180, 0.0f));
        check(runtime.has("names", "active") && runtime.has("worldEsp", "active"),
                "legacyNames=true reports names and ESP active together");
        check(context.entities.accesses > 0, "legacyNames=true names/ESP read entities");
        check(!logs.contains("[Nocturne] world feature esp=true")
                        && !logs.contains("[Nocturne] world feature traj=true"),
                "first render emits no new ESP/traj toggle logs");
    }

    private static void enabledRuntimeLogsAndClear() {
        FakeSettings settings = new FakeSettings();
        settings.esp = true;
        settings.traj = true;
        settings.ore = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.y = 10.0;
        context.scan.y = 10.0;
        context.blocks.oreName = "diamond_ore";
        context.blocks.oreX = 0;
        context.blocks.oreY = 10;
        context.blocks.oreZ = 2;
        context.blocks.rayHit = true;
        context.entities.list.add(new WorldCapabilities.EntityView(1L, "Target", true, false,
                false, 0.5, 10.0, 2.5, 1.0, 2.0, true));
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        String enabled = captureOut(() -> {
            for (int i = 0; i < 10; i++) {
                presenter.render(320, 180, 0.5f);
            }
        });
        check(runtime.has("worldEsp", "active") && runtime.has("worldOre", "active")
                        && runtime.has("worldTraj", "active"),
                "enabled ESP/traj/ore report active runtime");
        check(!runtime.events.contains("names:active"), "legacyNames=false never reports names");
        check(!enabled.contains("[Nocturne] world feature esp=true")
                        && !enabled.contains("[Nocturne] world feature traj=true"),
                "first enabled render keeps Fabric baseline logs");
        check(enabled.contains("[Nocturne] world feature ore=true"),
                "ore enable logs toggle");
        check(enabled.contains("[Nocturne] traj preview kind=ARROW"),
                "trajectory preview logs kind");
        check(enabled.contains("[Nocturne] ores filter=all marks=1"),
                "ore update logs canonical format");
        check(context.render.outlines > 0 && context.render.centered > 0,
                "ESP and ore draw primitives run");
        check(context.render.lines > 0 && context.render.lineWidthTwo > 0,
                "trajectory path uses width-2 line segments");

        settings.esp = false;
        settings.traj = false;
        settings.ore = false;
        String cleared = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(runtime.last("worldEsp").equals("worldEsp:null")
                        && runtime.last("worldOre").equals("worldOre:null")
                        && runtime.last("worldTraj").equals("worldTraj:null"),
                "disabled ESP/traj/ore clear runtime");
        check(!cleared.contains("[Nocturne] world feature esp=false"),
                "Fabric baseline emits no ESP toggle log");
        check(cleared.contains("[Nocturne] traj preview cleared (disabled)"),
                "trajectory disable logs cleared");
        check(cleared.contains("[Nocturne] world feature ore=false cleared"),
                "ore disable logs cleared");
    }

    private static void cameraAndScanOriginSeparated() {
        FakeSettings settings = new FakeSettings();
        settings.ore = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.x = 0.0;
        context.camera.y = 10.0;
        context.camera.z = 0.0;
        context.scan.x = 100.0;
        context.scan.y = 10.0;
        context.scan.z = 0.0;
        context.blocks.oreName = "diamond_ore";
        context.blocks.oreX = 100;
        context.blocks.oreY = 10;
        context.blocks.oreZ = 2;
        context.blocks.rayHit = true;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        String logs = captureOut(() -> {
            for (int i = 0; i < 10; i++) {
                presenter.render(320, 180, 0.5f);
            }
        });
        check(logs.contains("[Nocturne] ores filter=all marks=1"),
                "ore scan uses scan origin instead of clipped camera eye");
        check(Math.abs(context.blocks.lastRayX0 - 100.0) < 0.01
                        && Math.abs(context.blocks.lastRayZ0) < 0.01,
                "ore ray starts at scan origin");
        check(context.scan.accesses > 0, "scan origin queried for ore");
        check(context.render.centered == 0,
                "ore projection still uses camera eye, not scan origin");
    }

    private static void tickDrivenOreCadence() {
        FakeSettings settings = new FakeSettings();
        settings.ore = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.y = 10.0;
        context.scan.y = 10.0;
        context.tickDriven = true;
        context.blocks.oreName = "diamond_ore";
        context.blocks.oreX = 0;
        context.blocks.oreY = 10;
        context.blocks.oreZ = 2;
        context.blocks.rayHit = true;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        captureOut(() -> presenter.render(320, 180, 0.5f));
        String nine = captureOut(() -> {
            for (int i = 0; i < 9; i++) {
                presenter.tick();
            }
        });
        check(!nine.contains("[Nocturne] ores filter="),
                "tick-driven ore does not scan before tenth tick");
        String tenth = captureOut(() -> presenter.tick());
        check(tenth.contains("[Nocturne] ores filter=all marks=1"),
                "tick-driven ore scans on tenth tick");
        String renders = captureOut(() -> {
            for (int i = 0; i < 20; i++) {
                presenter.render(320, 180, 0.5f);
            }
        });
        check(!renders.contains("[Nocturne] ores filter="),
                "tick-driven renders do not trigger frame-driven ore scan");
    }

    private static void leaveWorldClearsRuntimeAndState() {
        FakeSettings settings = new FakeSettings();
        settings.names = true;
        settings.esp = true;
        settings.traj = true;
        settings.ore = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.y = 10.0;
        context.scan.y = 10.0;
        context.blocks.oreName = "diamond_ore";
        context.blocks.oreX = 0;
        context.blocks.oreY = 10;
        context.blocks.oreZ = 2;
        context.blocks.rayHit = true;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, true);
        captureOut(() -> {
            for (int i = 0; i < 10; i++) {
                presenter.render(320, 180, 0.5f);
            }
        });
        check(runtime.has("names", "active") && runtime.has("worldEsp", "active")
                        && runtime.has("worldOre", "active") && runtime.has("worldTraj", "active"),
                "features active before leaveWorld");
        captureOut(presenter::leaveWorld);
        check(runtime.last("names").equals("names:null")
                        && runtime.last("worldEsp").equals("worldEsp:null")
                        && runtime.last("worldOre").equals("worldOre:null")
                        && runtime.last("worldTraj").equals("worldTraj:null"),
                "leaveWorld clears active runtime tokens");
        settings.names = false;
        settings.esp = false;
        settings.traj = false;
        settings.ore = false;
        String after = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(!after.contains("[Nocturne] world feature ore=false cleared")
                        && !after.contains("[Nocturne] traj preview cleared"),
                "leaveWorld clears preview/ore state without stale clear logs");
    }

    private static void projectileClearsPreviewAndSuppresses() {
        FakeSettings settings = new FakeSettings();
        settings.traj = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.y = 10.0;
        context.player.pitch = 0f;
        context.blocks.rayHit = false;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        String before = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(before.contains("[Nocturne] traj preview kind=ARROW"),
                "preview before projectile");
        check(context.render.lines > 0 && runtime.has("worldTraj", "active"),
                "preview draws and reports active before projectile ends");
        int lines = context.render.lines;
        context.projectiles.ended = Trajectory.Kind.ARROW;
        String ended = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(ended.contains("[Nocturne] traj preview cleared (projectile ended)"),
                "projectile end logs preview cleared");
        check(runtime.last("worldTraj").equals("worldTraj:idle"),
                "projectile end leaves trajectory idle");
        check(context.render.lines == lines, "cleared preview is not drawn");
        String again = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(context.render.lines == lines && !again.contains("traj preview cleared"),
                "cleared preview stays suppressed while same throwable remains held");
        context.player.held = null;
        captureOut(() -> presenter.render(320, 180, 0.5f));
        check(context.projectiles.inactiveCalls > 0,
                "no throwable held notifies host to reset projectile baseline");
        context.player.held = Trajectory.Kind.ARROW;
        captureOut(() -> presenter.render(320, 180, 0.5f));
        check(context.render.lines > lines && runtime.has("worldTraj", "active"),
                "slot switch away and back restores preview");
    }

    private static void trajectoryDrawWidths() {
        FakeSettings settings = new FakeSettings();
        settings.traj = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.x = 0.0;
        context.camera.y = 10.0;
        context.camera.z = 0.0;
        context.camera.pitch = 50f;
        context.player.pitch = 0f;
        context.blocks.rayHit = false;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        captureOut(() -> presenter.render(320, 180, 0.5f));
        check(context.render.lineWidthTwo > 0,
                "trajectory path uses width-2 line segments");
        check(context.render.degenerateLines == 0,
                "trajectory path never emits zero-length line segments");
        check(context.render.explicitWidthOne > 0,
                "trajectory endpoint uses width-1 outline");
    }

    private static int count(String text, String needle) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }

    private static void tickDrivenTenTicksBeforeFirstRender() {
        FakeSettings settings = new FakeSettings();
        settings.ore = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.y = 10.0;
        context.scan.y = 10.0;
        context.tickDriven = true;
        context.blocks.oreName = "diamond_ore";
        context.blocks.oreX = 0;
        context.blocks.oreY = 10;
        context.blocks.oreZ = 2;
        context.blocks.rayHit = true;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        String ticks = captureOut(() -> {
            for (int i = 0; i < 10; i++) {
                presenter.tick();
            }
        });
        check(count(ticks, "[Nocturne] ores filter=") == 1,
                "ten ticks before first render scans exactly once");
        check(!ticks.contains("[Nocturne] world feature ore=true")
                        && !ticks.contains("[Nocturne] world feature ore=false cleared"),
                "ten ticks enter world silently");
        String firstRender = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(!firstRender.contains("[Nocturne] world feature ore=false cleared")
                        && !firstRender.contains("[Nocturne] ores filter=")
                        && !firstRender.contains("[Nocturne] world feature ore=true"),
                "first render after ten ticks does not reset or rescan");

        presenter.leaveWorld();
        check(runtime.last("worldEsp").equals("worldEsp:null")
                        && runtime.last("worldOre").equals("worldOre:null")
                        && runtime.last("worldTraj").equals("worldTraj:null"),
                "leaveWorld clears runtime tokens before re-entry");
        context.world.object = new Object();
        context.world.generation++;
        String reenterTicks = captureOut(() -> {
            for (int i = 0; i < 10; i++) {
                presenter.tick();
            }
        });
        check(count(reenterTicks, "[Nocturne] ores filter=") == 1
                        && !reenterTicks.contains("[Nocturne] world feature ore=true")
                        && !reenterTicks.contains("[Nocturne] world feature ore=false cleared"),
                "re-enter ten ticks scans once without duplicate logs");
        String reenterRender = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(!reenterRender.contains("[Nocturne] world feature ore=false cleared")
                        && !reenterRender.contains("[Nocturne] ores filter="),
                "re-enter first render keeps tick scan count");
    }

    private static void tickDrivenWorldSwitchAndEntry() {
        FakeSettings settings = new FakeSettings();
        settings.ore = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.y = 10.0;
        context.scan.y = 10.0;
        context.tickDriven = true;
        context.blocks.oreName = "diamond_ore";
        context.blocks.oreX = 0;
        context.blocks.oreY = 10;
        context.blocks.oreZ = 2;
        context.blocks.rayHit = true;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        String enter = captureOut(() -> {
            presenter.tick();
            presenter.render(320, 180, 0.5f);
        });
        check(!enter.contains("[Nocturne] world feature ore=true")
                        && !enter.contains("[Nocturne] world feature ore=false cleared")
                        && !enter.contains("[Nocturne] ores filter="),
                "tick-driven entry initializes silently and render does not reset first tick");
        String nine = captureOut(() -> {
            for (int i = 0; i < 8; i++) {
                presenter.tick();
            }
        });
        check(!nine.contains("[Nocturne] ores filter="),
                "tick-driven entry scans no earlier than tenth tick");
        String tenth = captureOut(() -> presenter.tick());
        check(tenth.contains("[Nocturne] ores filter=all marks=1"),
                "tick-driven entry scans on tenth tick");

        presenter.leaveWorld();
        check(runtime.last("worldEsp").equals("worldEsp:null")
                        && runtime.last("worldOre").equals("worldOre:null")
                        && runtime.last("worldTraj").equals("worldTraj:null"),
                "leaveWorld clears runtime before world re-entry");
        context.world.object = new Object();
        context.world.generation++;
        String switched = captureOut(() -> {
            presenter.tick();
            presenter.render(320, 180, 0.5f);
        });
        check(!switched.contains("[Nocturne] world feature ore=true")
                        && !switched.contains("[Nocturne] world feature ore=false cleared")
                        && !switched.contains("[Nocturne] ores filter="),
                "tick-driven world switch keeps silent state and first tick count");
        String switchNine = captureOut(() -> {
            for (int i = 0; i < 8; i++) {
                presenter.tick();
            }
        });
        check(!switchNine.contains("[Nocturne] ores filter="),
                "tick-driven world switch scans on tenth tick, not earlier");
        String switchTenth = captureOut(() -> presenter.tick());
        check(switchTenth.contains("[Nocturne] ores filter=all marks=1"),
                "tick-driven world switch scans on tenth tick");
    }

    private static void trajDisabledMessagePerHost() {
        FakeSettings fabric = new FakeSettings();
        fabric.traj = true;
        FakeRuntime fabricRuntime = new FakeRuntime();
        FakeContext fabricContext = new FakeContext();
        final WorldPresenter fabricPresenter =
                new WorldPresenter(fabric, fabricRuntime, fabricContext, false);
        captureOut(() -> fabricPresenter.render(320, 180, 0.5f));
        fabric.traj = false;
        String fabricLog = captureOut(() -> fabricPresenter.render(320, 180, 0.5f));
        check(count(fabricLog, "[Nocturne] traj preview cleared (disabled)") == 1
                        && !fabricLog.contains("[Nocturne] world feature traj=false"),
                "Fabric traj disable logs its legacy message once");

        FakeSettings forge = new FakeSettings();
        forge.traj = true;
        FakeRuntime forgeRuntime = new FakeRuntime();
        FakeContext forgeContext = new FakeContext();
        forgeContext.trajDisabledMessage =
                "[Nocturne] world feature traj=false preview cleared";
        final WorldPresenter forgePresenter =
                new WorldPresenter(forge, forgeRuntime, forgeContext, false);
        captureOut(() -> forgePresenter.render(320, 180, 0.5f));
        forge.traj = false;
        String forgeLog = captureOut(() -> forgePresenter.render(320, 180, 0.5f));
        check(count(forgeLog, "[Nocturne] world feature traj=false preview cleared") == 1
                        && !forgeLog.contains("[Nocturne] traj preview cleared (disabled)"),
                "Forge traj disable logs its legacy message once");
        check(!forgeLog.contains("[Nocturne] world feature traj=true"),
                "WorldPresenter does not emit Forge traj enable log");
    }

    private static void worldSwitchClearsPreviewAndOre() {
        FakeSettings settings = new FakeSettings();
        settings.traj = true;
        settings.ore = true;
        FakeRuntime runtime = new FakeRuntime();
        FakeContext context = new FakeContext();
        context.camera.y = 10.0;
        context.scan.y = 10.0;
        context.blocks.oreName = "diamond_ore";
        context.blocks.oreX = 0;
        context.blocks.oreY = 10;
        context.blocks.oreZ = 2;
        context.blocks.rayHit = true;
        final WorldPresenter presenter = new WorldPresenter(settings, runtime, context, false);
        captureOut(() -> {
            for (int i = 0; i < 10; i++) {
                presenter.render(320, 180, 0.5f);
            }
        });
        int centeredBefore = context.render.centered;
        context.world.object = new Object();
        context.world.generation++;
        String logs = captureOut(() -> presenter.render(320, 180, 0.5f));
        check(logs.contains("[Nocturne] world feature ore=false cleared"),
                "world switch clears ore marks");
        check(logs.contains("[Nocturne] traj preview kind=ARROW"),
                "world switch resets preview tracking");
        check(context.render.centered == centeredBefore,
                "world switch does not draw stale ore labels");
        check(runtime.has("worldTraj", "active") && runtime.has("worldOre", "active"),
                "world switch keeps active features running");
    }

    private static void capabilityOnlySignatures() {
        Constructor<?>[] constructors = WorldPresenter.class.getConstructors();
        check(constructors.length == 2, "WorldPresenter has two public constructors");
        for (Constructor<?> constructor : constructors) {
            for (Class<?> parameter : constructor.getParameterTypes()) {
                check(parameter.isPrimitive()
                                || parameter.getName().startsWith("nocturne.WorldCapabilities$"),
                        "WorldPresenter constructor only depends on capability interfaces: "
                                + parameter.getName());
            }
        }
        for (Field field : WorldPresenter.class.getDeclaredFields()) {
            String type = field.getType().getName();
            check(!type.equals("nocturne.Settings") && !type.startsWith("net.minecraft.")
                            && !type.contains("class_"),
                    "WorldPresenter field has no Settings/Minecraft dependency: " + type);
        }
    }
}
