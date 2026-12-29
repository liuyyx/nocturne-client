package nocturne;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.*;
import org.lwjgl.glfw.GLFW;
import probe.config.CameraView;

// Fabric runtime intermediary names, Yarn 1.21.11+build.6.
public final class Host extends Markers implements ClientModInitializer {
    private final class_310 game = class_310.method_1551();
    private final double[] reference = new double[6];
    private class_332 gui;
    private Method fovMethod;
    private FrameLog frameLog;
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
    private Object previousWorld;
    private Object inventoryObservedWorld;
    private long worldGeneration;
    private long frameNumber;
    private boolean fixtureHeld;
    private double renderEyeX;
    private double renderEyeY;
    private double renderEyeZ;
    private float renderFov;
    private float renderYaw;
    private float renderPitch;
    private int renderWidth;
    private int renderHeight;
    private float renderPartial;

    public void onInitializeClient() {
        try {
            // FOV 访问器为私有方法，仅在初始化时解析并开放一次。
            // Resolve and open the private FOV accessor once during initialization.
            fovMethod = class_757.class.getDeclaredMethod("method_3196",
                    class_4184.class, float.class, boolean.class);
            fovMethod.setAccessible(true);
            frameLog = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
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
                worldPresenter = new WorldPresenter(worldBindings, worldBindings, worldBindings,
                        false);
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
                                        expectedGeneration,
                                        InventoryRuntime.WriteAction.CLICK,
                                        slot, button, mode)
                                        == InventoryRuntime.WriteResult.ACCEPTED;
                            }

                            @Override
                            public boolean click(int slot, int button, int mode,
                                    long expectedGeneration,
                                    nocturne.player.InvManager.Stack[] expectedPlayer) {
                                return runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                                        expectedGeneration,
                                        InventoryRuntime.WriteAction.CLICK,
                                        slot, button, mode, expectedPlayer)
                                        == InventoryRuntime.WriteResult.ACCEPTED;
                            }

                            @Override
                            public void state(String token) {
                                runtime.reportModuleToken(
                                        InventoryRuntime.Module.INV_MANAGER, token);
                            }
                        });
                runtime.registerReset(InventoryRuntime.Module.STEALER,
                        stealer::resetAfterFault);
                runtime.registerReset(InventoryRuntime.Module.INV_MANAGER,
                        invManager::resetAfterFault);
                runtime.registerReset(InventoryRuntime.Module.HUD_INVENTORY,
                        hud::clearInventory);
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
            }
        } catch (ReflectiveOperationException | IOException e) {
            throw new RuntimeException(e);
        }
        if (settings != null) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!ready()) {
                    if (client.field_1687 == null || client.field_1724 == null) {
                        leaveModuleWorld();
                    }
                    inventoryRuntime.invalidateAll("not-ready");
                    previousWorld = null;
                    inventoryObservedWorld = null;
                    fixtureHeld = false;
                    settings.leaveWorld(client.field_1687 == null || client.field_1724 == null
                            ? Settings.WorldState.NOT_READY : Settings.WorldState.UNSUPPORTED);
                }
            });
            ClientTickEvents.START_CLIENT_TICK.register(client -> {
                if (ready()) {
                    // Apply queued intents before the shared inventory/overlay tick; also
                    // idempotent with Markers.begin fallback when render is skipped.
                    settings.apply();
                }
                Object observedWorld = game.field_1687;
                tickRunner.tick(inventoryBindings, tickTasks, this::tickOverlay);
                inventoryObservedWorld = observedWorld;
            });
        }
        HudElementRegistry.addLast(class_2960.method_60655("nocturne", "markers"), (context, tick) -> {
            if (!ready()) {
                if (nameTagPresenter != null) {
                    nameTagPresenter.tick();
                }
                return;
            }
            pollFixture();
            syncModuleWorld();
            int width = context.method_51421();
            int height = context.method_51443();
            begin(width, height);
            float t = tick.method_60637(false);
            class_4184 camera = game.field_1773.method_19418();
            class_243 position = camera.method_71156();
            float yaw = camera.method_19330();
            float pitch = camera.method_19329();
            float fov = fov(camera, t);
            renderEyeX = position.field_1352;
            renderEyeY = position.field_1351;
            renderEyeZ = position.field_1350;
            renderFov = fov;
            renderYaw = yaw;
            renderPitch = pitch;
            renderWidth = width;
            renderHeight = height;
            renderPartial = t;
            if (game.field_1687 != previousWorld) {
                // 世界对象变化时递增身份，避免跨世界复用同一代帧。
                // Increment the identity when the world object changes so frames never cross worlds.
                previousWorld = game.field_1687;
                worldGeneration++;
                if (inventoryRuntime != null
                        && game.field_1687 != inventoryObservedWorld) {
                    inventoryRuntime.invalidateAll("world-changed");
                }
            }
            class_5498 perspective = game.field_1690.method_31044();
            CameraView view = perspective == class_5498.field_26664 ? CameraView.FIRST_PERSON
                    : perspective == class_5498.field_26665 ? CameraView.THIRD_PERSON_BACK
                    : perspective == class_5498.field_26666 ? CameraView.THIRD_PERSON_FRONT
                    : CameraView.UNAVAILABLE;
            frameLog.begin(worldGeneration, ++frameNumber, width, height, fov, t,
                    position.field_1352, position.field_1351, position.field_1350, yaw, pitch, view);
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
                        class_243 p = entity.method_30950(t);
                        float radius = entity.method_17681() / 2;
                        float size = entity.method_17682();
                        double[] measured = visible
                                ? draw(name, p.field_1352, p.field_1351, p.field_1350, radius, size)
                                : null;
                        double[] truth = ReferenceProjection.bounds(width, height, fov,
                                position.field_1352, position.field_1351, position.field_1350, yaw,
                                pitch, p.field_1352, p.field_1351, p.field_1350, radius, size,
                                fontHeight(), reference);
                        frameLog.target(first, entity.method_5667().toString(), name, visible,
                                measured, truth);
                        first = false;
                    }
                }
                frameLog.commit();
                if (modules != null) {
                    modules.render(t);
                }
                if (settings != null) {
                    settings.logLatency(System.currentTimeMillis());
                }
            } finally {
                gui = null;
            }
        });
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

    private float fov(class_4184 camera, float partial) {
        try {
            return (Float) fovMethod.invoke(game.field_1773, camera, partial, true);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private void pollFixture() {
        boolean down = GLFW.glfwGetKey(game.method_22683().method_4490(), GLFW.GLFW_KEY_F8)
                == GLFW.GLFW_PRESS
                && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
        if (down && !fixtureHeld) {
            game.field_1724.field_3944.method_45730("tp @p 0.5 4 0.5 0 0");
        }
        fixtureHeld = down;
    }

    void project(double x, double y, double z) {
        class_243 p = game.field_1773.method_70778(new class_243(x, y, z));
        projected(p.field_1352, p.field_1351, p.field_1350);
    }

    void outline(int x, int y, int w, int h, int color) {
        gui.method_73198(x, y, w, h, (color & 0xffffff) | 0x4c000000);
    }

    private float nameScaleFactor() {
        return (settings == null ? 100 : settings.nameScale()) / 100f;
    }

    int fontHeight() {
        return Math.max(1, Math.round(9 * nameScaleFactor()));
    }

    void centered(String text, int x, int y, int color) {
        float factor = nameScaleFactor();
        var pose = gui.method_51448();
        pose.pushMatrix();
        pose.translate(x, y - fontHeight());
        pose.scale(factor, factor);
        gui.method_25303(game.field_1772, text,
                -game.field_1772.method_1727(text) / 2, 0, color | 0xff000000);
        pose.popMatrix();
    }

    void centeredScaled(String text, int x, int baseline, int color, float scale) {
        var pose = gui.method_51448();
        pose.pushMatrix();
        int fontHeight = Math.max(1, Math.round(game.field_1772.field_2000 * scale));
        pose.translate(x, baseline - fontHeight);
        pose.scale(scale, scale);
        gui.method_25303(game.field_1772, text,
                -game.field_1772.method_1727(text) / 2, 0, (color & 0xffffff) | 0xff000000);
        pose.popMatrix();
    }

    void fill(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        gui.method_73198(x, y, w, h, color);
    }

    void text(String value, int x, int y, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        gui.method_25303(game.field_1772, value, x, y, color | 0xff000000);
    }

    double originX() {
        return renderEyeX;
    }

    double originY() {
        return renderEyeY;
    }

    double originZ() {
        return renderEyeZ;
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
        return worldGeneration;
    }
}
