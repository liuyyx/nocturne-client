package nocturne;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.*;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;
import probe.config.CameraView;

// Fabric runtime intermediary names, Yarn 1.21.1+build.3.
public final class Host extends Markers implements ClientModInitializer {
    private final class_310 game = class_310.method_1551();
    private final double[] reference = new double[6];
    private class_332 gui;
    private Matrix4f projection;
    private class_243 origin;
    private Method fovMethod;
    private FrameLog log;
    private HudPresenter hud;
    private OverlayController overlayController;
    private WorldPresenter worldPresenter;
    private NameTagPresenter nameTagPresenter;
    private KillAuraPresenter killAura;
    private ScaffoldPresenter scaffold;
    private StealerPresenter stealer;
    private InvManagerPresenter invManager;
    private InventoryBindings inventoryBindings;
    private InventoryRuntime inventoryRuntime;
    private InventoryTickRunner tickRunner;
    private List<InventoryTickRunner.Task> tickTasks;
    private ModuleRuntime modules;
    private Object moduleWorld;
    private String lastGuardedFault;
    private Object world;
    private long generation;
    private long frame;
    private boolean fixtureHeld;
    private int reportedScale = -1;
    private float renderFov;
    private float renderYaw;
    private float renderPitch;
    private int renderWidth;
    private int renderHeight;
    private float renderPartial;

    public void onInitializeClient() {
        try {
            fovMethod = class_757.class.getDeclaredMethod("method_3196", class_4184.class,
                    float.class, boolean.class);
            fovMethod.setAccessible(true);
            log = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
        } catch (ReflectiveOperationException | IOException error) {
            throw new IllegalStateException(error);
        }
        if (settings != null) {
            inventoryBindings = new InventoryBindings(game);
            final InventoryRuntime runtime = new InventoryRuntime(inventoryBindings,
                    new InventoryCapabilities.Sink() {
                        @Override
                        public void runtime(String id, String token) {
                            settings.runtime(id, token);
                        }

                        @Override
                        public void log(String message) {
                            System.out.println(message);
                        }
                    });
            inventoryRuntime = runtime;
            hud = new HudPresenter(new HudBindings(this, game, settings, runtime),
                    new HudCapabilities.InventoryGuard() {
                        @Override
                        public boolean inventoryFaulted() {
                            return runtime.isFaulted(
                                    InventoryRuntime.Module.HUD_INVENTORY);
                        }

                        @Override
                        public void inventoryFault(RuntimeException error) {
                            runtime.fault(InventoryRuntime.Module.HUD_INVENTORY,
                                    error, null);
                        }
                    });
            overlayController = new OverlayController(settings, new OverlayFocusGuard(
                    () -> game.field_1690.field_1837,
                    value -> {
                        game.field_1690.field_1837 = value;
                    },
                    () -> game.field_1729.method_1610(),
                    () -> game.field_1729.method_1612()));
            WorldBindings worldBindings = new WorldBindings(this, game);
            worldPresenter = new WorldPresenter(worldBindings, worldBindings, worldBindings, false);
            nameTagPresenter = new NameTagPresenter(
                    new NameTagBindings(this, game, worldBindings, settings));
            killAura = new KillAuraPresenter(new KillAuraBindings(this, game, settings));
            scaffold = new ScaffoldPresenter(new ScaffoldBindings(game, settings));
            stealer = new StealerPresenter(new StealerBindings(game, settings, runtime),
                    new StealerCapabilities.RuntimeBridge() {
                        @Override
                        public long generation() {
                            return runtime.generation();
                        }

                        @Override
                        public boolean pendingConfirmation() {
                            return runtime.pendingConfirmation();
                        }

                        @Override
                        public boolean take(int slot, long expectedGeneration) {
                            return runtime.submit(InventoryRuntime.Owner.STEALER,
                                    expectedGeneration, InventoryRuntime.WriteAction.TAKE,
                                    slot, 0, 0) == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public boolean close(long expectedGeneration) {
                            return runtime.submit(InventoryRuntime.Owner.STEALER,
                                    expectedGeneration, InventoryRuntime.WriteAction.CLOSE,
                                    -1, 0, 0) == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public void state(String token) {
                            runtime.reportModuleToken(
                                    InventoryRuntime.Module.STEALER, token);
                        }
                    });
            invManager = new InvManagerPresenter(
                    new InvManagerBindings(game, settings, runtime),
                    new InvManagerCapabilities.RuntimeBridge() {
                        @Override
                        public long generation() {
                            return runtime.generation();
                        }

                        @Override
                        public boolean pendingConfirmation() {
                            return runtime.pendingConfirmation();
                        }

                        @Override
                        public boolean click(int slot, int button, int mode,
                                long expectedGeneration) {
                            return runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                                    expectedGeneration, InventoryRuntime.WriteAction.CLICK,
                                    slot, button, mode)
                                    == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public boolean click(int slot, int button, int mode,
                                long expectedGeneration,
                                nocturne.player.InvManager.Stack[] expectedPlayer) {
                            return runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                                    expectedGeneration, InventoryRuntime.WriteAction.CLICK,
                                    slot, button, mode, expectedPlayer)
                                    == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public void state(String token) {
                            runtime.reportModuleToken(
                                    InventoryRuntime.Module.INV_MANAGER, token);
                        }
                    });
            runtime.registerReset(InventoryRuntime.Module.STEALER, stealer::resetAfterFault);
            runtime.registerReset(InventoryRuntime.Module.INV_MANAGER, invManager::resetAfterFault);
            runtime.registerReset(InventoryRuntime.Module.HUD_INVENTORY, hud::clearInventory);
            modules = createModules(runtime);
            tickRunner = new InventoryTickRunner(runtime);
            List<InventoryTickRunner.Task> tasks =
                    new ArrayList<InventoryTickRunner.Task>();
            tasks.add(InventoryTickRunner.Task.guarded("modules",
                    () -> {
                        syncModuleWorld();
                        if (modules != null) {
                            modules.tick();
                        }
                    }));
            tickTasks = tasks;
            ClientTickEvents.START_CLIENT_TICK.register(client -> {
                if (ready()) {
                    // Apply queued intents before the shared inventory/overlay tick; also
                    // idempotent with Markers.begin fallback when render is skipped.
                    settings.apply();
                }
                tickRunner.tick(inventoryBindings, tickTasks, this::tickOverlay);
            });
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!ready()) {
                    if (client.field_1687 == null || client.field_1724 == null) {
                        leaveModuleWorld();
                    }
                    runtime.invalidateAll("not-ready");
                    world = null;
                    fixtureHeld = false;
                    settings.leaveWorld(client.field_1687 == null || client.field_1724 == null
                            ? Settings.WorldState.NOT_READY : Settings.WorldState.UNSUPPORTED);
                }
            });
        }
        HudRenderCallback.EVENT.register(this::render);
    }

    private void tickOverlay() {
        if (overlayController == null) {
            return;
        }
        long window = game.method_22683().method_4490();
        int code = OverlayKeyCodes.glfwKey(overlayController.key());
        boolean keyDown = GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS;
        boolean ctrl = GLFW.glfwGetKey(window, OverlayKeyCodes.GLFW_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, OverlayKeyCodes.GLFW_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        boolean shift = GLFW.glfwGetKey(window, OverlayKeyCodes.GLFW_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, OverlayKeyCodes.GLFW_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        boolean alt = GLFW.glfwGetKey(window, OverlayKeyCodes.GLFW_LEFT_ALT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, OverlayKeyCodes.GLFW_RIGHT_ALT) == GLFW.GLFW_PRESS;
        boolean focused = GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
        overlayController.tick(game.method_1542(), game.field_1755 != null, focused,
                keyDown, ctrl, shift, alt);
    }

    private boolean ready() {
        return game.method_1542() && game.field_1687 != null && game.field_1724 != null;
    }

    private boolean inWorld() {
        return game.field_1687 != null && game.field_1724 != null;
    }

    private void syncModuleWorld() {
        if (modules == null) {
            return;
        }
        if (!inWorld()) {
            leaveModuleWorld();
            return;
        }
        Object next = game.field_1687;
        if (!modules.worldActive() || next != moduleWorld) {
            modules.enterWorld();
            moduleWorld = next;
        }
    }

    private void leaveModuleWorld() {
        if (modules != null && modules.worldActive()) {
            modules.leaveWorld();
        }
        moduleWorld = null;
    }

    private void guarded(String name, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException error) {
            String reason = name + ": " + error;
            if (!reason.equals(lastGuardedFault)) {
                lastGuardedFault = reason;
                if (inventoryRuntime != null) {
                    inventoryRuntime.logLine("[Nocturne] " + reason);
                } else {
                    System.out.println("[Nocturne] " + reason);
                }
            }
        }
    }

    private ModuleRuntime createModules(final InventoryRuntime runtime) {
        ModuleRuntime.Capabilities capabilities = new ModuleRuntime.Capabilities();
        capabilities.register("host", this);
        capabilities.register("inventory", runtime);
        capabilities.register("hud", hud);
        capabilities.register("world", worldPresenter);
        capabilities.register("names", nameTagPresenter);
        capabilities.register("killAura", killAura);
        capabilities.register("scaffold", scaffold);
        capabilities.register("stealer", stealer);
        capabilities.register("invManager", invManager);
        ModuleRuntime scheduler = new ModuleRuntime(capabilities);
        scheduler.register(ModuleRuntime.ModuleSpec.builder("world")
                .requires("world", "host")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(view -> {
                    final WorldPresenter presenter =
                            (WorldPresenter) view.get("world");
                    final Host host = (Host) view.get("host");
                    return new ModuleHooks(presenter::tick,
                            context -> presenter.render(host.renderWidth,
                                    host.renderHeight, context.partialTicks),
                            presenter::leaveWorld, presenter::leaveWorld);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder("names")
                .requires("names", "host")
                .phase(ModuleRuntime.Phase.RENDER)
                .factory(view -> {
                    final NameTagPresenter presenter =
                            (NameTagPresenter) view.get("names");
                    final Host host = (Host) view.get("host");
                    final Runnable clear = () -> presenter.update(false,
                            host.generation());
                    return new ModuleHooks(null,
                            context -> presenter.render(context.partialTicks),
                            clear, clear);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder("killAura")
                .requires("killAura", "host")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(view -> {
                    final KillAuraPresenter presenter =
                            (KillAuraPresenter) view.get("killAura");
                    final Host host = (Host) view.get("host");
                    final Runnable cleanup = () -> {
                        if (!host.inWorld()) {
                            host.guarded("killAura", presenter::tick);
                        }
                    };
                    return new ModuleHooks(
                            () -> host.guarded("killAura", presenter::tick),
                            context -> presenter.renderEsp(),
                            cleanup, cleanup);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder("hud")
                .requires("hud", "host")
                .phase(ModuleRuntime.Phase.RENDER)
                .factory(view -> {
                    final HudPresenter presenter = (HudPresenter) view.get("hud");
                    final Host host = (Host) view.get("host");
                    return new ModuleHooks(null,
                            context -> presenter.render(host.renderWidth,
                                    host.renderHeight),
                            presenter::leaveWorld, presenter::leaveWorld);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder("scaffold")
                .requires("scaffold", "host")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(view -> {
                    final ScaffoldPresenter presenter =
                            (ScaffoldPresenter) view.get("scaffold");
                    final Host host = (Host) view.get("host");
                    final Runnable cleanup = () -> {
                        if (!host.inWorld()) {
                            host.guarded("scaffold", presenter::tick);
                        }
                    };
                    return new ModuleHooks(
                            () -> host.guarded("scaffold", presenter::tick),
                            null, cleanup, cleanup);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder("stealer")
                .requires("stealer", "inventory", "host")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(view -> {
                    final StealerPresenter presenter =
                            (StealerPresenter) view.get("stealer");
                    final InventoryRuntime inventory =
                            (InventoryRuntime) view.get("inventory");
                    final Host host = (Host) view.get("host");
                    return new ModuleHooks(
                            () -> inventory.runIsolated(
                                    InventoryRuntime.Module.STEALER,
                                    presenter::tick, presenter::resetAfterFault),
                            null,
                            () -> {
                                if (!host.inWorld()) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.STEALER,
                                            presenter::tick,
                                            presenter::resetAfterFault);
                                } else {
                                    presenter.resetAfterFault();
                                }
                            },
                            presenter::resetAfterFault);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder("invManager")
                .requires("invManager", "inventory", "host")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(view -> {
                    final InvManagerPresenter presenter =
                            (InvManagerPresenter) view.get("invManager");
                    final InventoryRuntime inventory =
                            (InventoryRuntime) view.get("inventory");
                    final Host host = (Host) view.get("host");
                    return new ModuleHooks(
                            () -> inventory.runIsolated(
                                    InventoryRuntime.Module.INV_MANAGER,
                                    presenter::tick, presenter::resetAfterFault),
                            null,
                            () -> {
                                if (!host.inWorld()) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.INV_MANAGER,
                                            presenter::tick,
                                            presenter::resetAfterFault);
                                } else {
                                    presenter.resetAfterFault();
                                }
                            },
                            presenter::resetAfterFault);
                }).build());
        scheduler.start();
        return scheduler;
    }

    private interface RenderHook {
        void render(ModuleRuntime.RenderContext context);
    }

    private static final class ModuleHooks implements ModuleRuntime.Module {
        private final Runnable tick;
        private final RenderHook render;
        private final Runnable leave;
        private final Runnable reset;

        ModuleHooks(Runnable tick, RenderHook render, Runnable leave, Runnable reset) {
            this.tick = tick;
            this.render = render;
            this.leave = leave;
            this.reset = reset;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (tick != null) {
                tick.run();
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            if (render != null) {
                render.render(context);
            }
        }

        @Override
        public void leaveWorld() {
            if (leave != null) {
                leave.run();
            }
        }

        @Override
        public void reset() {
            if (reset != null) {
                reset.run();
            }
        }
    }

    private void render(class_332 context, class_9779 tick) {
        float partial = tick.method_60637(false);
        if (!ready()) {
            if (nameTagPresenter != null) {
                nameTagPresenter.tick();
            }
            return;
        }
        int width = context.method_51421();
        int height = context.method_51443();
        if (width <= 0 || height <= 0) {
            return;
        }
        class_1041 window = game.method_22683();
        boolean down = GLFW.glfwGetKey(window.method_4490(), GLFW.GLFW_KEY_F8) == GLFW.GLFW_PRESS
                && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
        if (down && !fixtureHeld) {
            game.field_1724.field_3944.method_45730("tp @p 0.5 4 0.5 0 0");
        }
        fixtureHeld = down;
        syncModuleWorld();
        if (world != game.field_1687) {
            world = game.field_1687;
            generation++;
        }
        class_4184 camera = game.field_1773.method_19418();
        float fov;
        try {
            // 1.21.1 返回 Double，1.21.2 返回 Float；统一通过 Number 取值。
            // 1.21.1 returns Double while 1.21.2 returns Float; normalize through Number.
            fov = ((Number) fovMethod.invoke(game.field_1773, camera, partial, true)).floatValue();
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
        origin = camera.method_19326();
        Quaternionf inverse = new Quaternionf(camera.method_23767());
        inverse.conjugate();
        projection = new Matrix4f(game.field_1773.method_22973(fov));
        // 1.21.1 相机四元数已包含朝向翻转,直接乘逆旋转即可。
        // The 1.21.1 camera quaternion already includes the facing flip; apply its inverse only.
        projection.rotate(inverse);
        float yaw = camera.method_19330();
        float pitch = camera.method_19329();
        renderFov = fov;
        renderYaw = yaw;
        renderPitch = pitch;
        renderWidth = width;
        renderHeight = height;
        renderPartial = partial;
        class_5498 perspective = game.field_1690.method_31044();
        CameraView view = perspective == class_5498.field_26664 ? CameraView.FIRST_PERSON
                : perspective == class_5498.field_26665 ? CameraView.THIRD_PERSON_BACK
                : perspective == class_5498.field_26666 ? CameraView.THIRD_PERSON_FRONT
                : CameraView.UNAVAILABLE;
        begin(width, height);
        int scale = settings == null ? 100 : settings.nameScale();
        if (scale != reportedScale) {
            reportedScale = scale;
            System.out.println("[Nocturne] nameScale " + scale + " fontHeight " + fontHeight());
        }
        log.begin(generation, ++frame, width, height, fov, partial,
                origin.field_1352, origin.field_1351, origin.field_1350, yaw, pitch, view);
        gui = context;
        try {
            if (settings == null) {
                boolean first = true;
                for (class_1297 entity : game.field_1687.method_18112()) {
                    if (!(entity instanceof class_1531) || entity.method_5797() == null) {
                        continue;
                    }
                    String name = entity.method_5797().getString();
                    if (!fixture(name)) {
                        continue;
                    }
                    boolean visible = game.field_1724.method_6057(entity);
                    class_243 p = entity.method_30950(partial);
                    double radius = entity.method_17681() / 2;
                    double size = entity.method_17682();
                    double[] measured = visible
                            ? draw(name, p.field_1352, p.field_1351, p.field_1350, radius, size) : null;
                    double[] truth = ReferenceProjection.bounds(width, height, fov,
                            origin.field_1352, origin.field_1351, origin.field_1350, yaw, pitch,
                            p.field_1352, p.field_1351, p.field_1350, radius, size, fontHeight(), reference);
                    log.target(first, entity.method_5667().toString(), name, visible, measured, truth);
                    first = false;
                }
            }
            log.commit();
            if (modules != null) {
                modules.render(partial);
            }
            if (settings != null) {
                settings.logLatency(System.currentTimeMillis());
            }
        } finally {
            gui = null;
        }
    }

    void project(double x, double y, double z) {
        Vector4f point = new Vector4f((float) (x - origin.field_1352),
                (float) (y - origin.field_1351), (float) (z - origin.field_1350), 1);
        point.mul(projection);
        double w = point.w;
        if (w <= 0) {
            projected(0, 0, 2);
            return;
        }
        projected(point.x / w, point.y / w, point.z / w);
    }

    void outline(int x, int y, int w, int h, int color) {
        // 1.21.1 DrawContext.fill 使用 ARGB；产品颜色常量多为 0xRRGGBB（alpha=0），需补 0x4c alpha。
        // 1.21.1 DrawContext.fill uses ARGB; product color constants are 0xRRGGBB (alpha=0), so add 0x4c alpha.
        int argb = (color & 0xffffff) | 0x4c000000;
        gui.method_25294(x, y, x + w, y + 1, argb);
        gui.method_25294(x, y + h - 1, x + w, y + h, argb);
        gui.method_25294(x, y, x + 1, y + h, argb);
        gui.method_25294(x + w - 1, y, x + w, y + h, argb);
    }

    private float nameScaleFactor() {
        return (settings == null ? 100 : settings.nameScale()) / 100f;
    }

    int fontHeight() {
        return Math.max(1, Math.round(game.field_1772.field_2000 * nameScaleFactor()));
    }

    void centered(String text, int x, int y, int color) {
        float factor = nameScaleFactor();
        class_4587 matrices = gui.method_51448();
        matrices.method_22903();
        matrices.method_22904(x, y - fontHeight(), 0);
        matrices.method_22905(factor, factor, 1);
        // 产品颜色常量 alpha=0 时文字绘制会透明，需补不透明 alpha。
        // Product color constants with alpha=0 render transparent in text drawing, so force opaque alpha.
        gui.method_25303(game.field_1772, text,
                -game.field_1772.method_1727(text) / 2, 0, (color & 0xffffff) | 0xFF000000);
        matrices.method_22909();
    }

    void centeredScaled(String text, int x, int baseline, int color, float scale) {
        class_4587 matrices = gui.method_51448();
        matrices.method_22903();
        int fontHeight = Math.max(1, Math.round(game.field_1772.field_2000 * scale));
        matrices.method_22904(x, baseline - fontHeight, 0);
        matrices.method_22905(scale, scale, 1);
        gui.method_25303(game.field_1772, text,
                -game.field_1772.method_1727(text) / 2, 0, (color & 0xffffff) | 0xFF000000);
        matrices.method_22909();
    }

    void fill(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        gui.method_25294(x, y, x + w, y + h, color);
    }

    void text(String value, int x, int y, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        gui.method_25303(game.field_1772, value, x, y, color | 0xFF000000);
    }

    double originX() {
        return origin.field_1352;
    }

    double originY() {
        return origin.field_1351;
    }

    double originZ() {
        return origin.field_1350;
    }

    float currentFov() {
        return renderFov;
    }

    float currentYaw() {
        return renderYaw;
    }

    float currentPitch() {
        return renderPitch;
    }

    int currentWidth() {
        return renderWidth;
    }

    int currentHeight() {
        return renderHeight;
    }

    float currentPartial() {
        return renderPartial;
    }

    long generation() {
        return generation;
    }
}
