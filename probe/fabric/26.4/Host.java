package nocturne;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLScancode;

public final class Host extends Markers implements ClientModInitializer {
    private final Minecraft game = Minecraft.getInstance();
    private final double[] reference = new double[6];
    private GuiGraphicsExtractor gui;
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
                        () -> game.options.pauseOnLostFocus,
                        value -> {
                            game.options.pauseOnLostFocus = value;
                        },
                        () -> game.mouseHandler.releaseMouse(),
                        () -> game.mouseHandler.grabMouse()));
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
        } catch (IOException e) {
            throw new RuntimeException("Unable to create frame log", e);
        }
        if (settings != null) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!client.hasSingleplayerServer() || client.level == null || client.player == null) {
                    if (client.level == null || client.player == null) {
                        leaveModuleWorld();
                    }
                    inventoryRuntime.invalidateAll("not-ready");
                    previousWorld = null;
                    inventoryObservedWorld = null;
                    fixtureHeld = false;
                    settings.leaveWorld(client.level == null || client.player == null
                            ? Settings.WorldState.NOT_READY : Settings.WorldState.UNSUPPORTED);
                }
            });
            ClientTickEvents.START_CLIENT_TICK.register(client -> {
                if (ready()) {
                    // Apply queued intents before the shared inventory/overlay tick; also
                    // idempotent with Markers.begin fallback when render is skipped.
                    settings.apply();
                }
                Object observedWorld = game.level;
                tickRunner.tick(inventoryBindings, tickTasks, this::tickOverlay);
                inventoryObservedWorld = observedWorld;
            });
        }
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nocturne", "markers"), (context) -> {
            if (!ready()) {
                if (nameTagPresenter != null) {
                    nameTagPresenter.tick();
                }
                return;
            }
            int width = context.guiWidth();
            int height = context.guiHeight();
            float t = game.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Camera camera = game.gameRenderer.mainCamera();
            Vec3 cameraPosition = camera.position();
            float fov = camera.getFov();
            float yaw = camera.yRot();
            float pitch = camera.xRot();
            renderEyeX = cameraPosition.x;
            renderEyeY = cameraPosition.y;
            renderEyeZ = cameraPosition.z;
            renderFov = fov;
            renderYaw = yaw;
            renderPitch = pitch;
            renderWidth = width;
            renderHeight = height;
            renderPartial = t;
            syncModuleWorld();
            if (game.level != previousWorld) {
                // 世界对象变化时递增身份，避免跨世界复用同一代帧。
                // Increment the identity when the world object changes so frames never cross worlds.
                previousWorld = game.level;
                worldGeneration++;
                if (inventoryRuntime != null
                        && game.level != inventoryObservedWorld) {
                    inventoryRuntime.invalidateAll("world-changed");
                }
            }
            begin(width, height);
            gui = context;
            try {
                pollFixtureReset();
                frameLog.begin(worldGeneration, ++frameNumber, width, height, fov, t,
                        cameraPosition.x, cameraPosition.y, cameraPosition.z, yaw, pitch,
                        probe.config.CameraView.fromHost(game.options.getCameraType()));
                if (settings == null) {
                    boolean first = true;
                    for (Entity entity : game.level.entitiesForRendering()) {
                        if (!(entity instanceof ArmorStand) || entity.getCustomName() == null) {
                            continue;
                        }
                        String name = entity.getCustomName().getString();
                        if (!fixture(name)) {
                            continue;
                        }
                        boolean visible = game.player.hasLineOfSight(entity);
                        Vec3 p = entity.getPosition(t);
                        double radius = entity.getBbWidth() / 2;
                        double size = entity.getBbHeight();
                        double[] measured = visible
                                ? draw(name, p.x, p.y, p.z, radius, size) : null;
                        double[] truth = ReferenceProjection.bounds(width, height, fov,
                                cameraPosition.x, cameraPosition.y, cameraPosition.z, yaw, pitch,
                                p.x, p.y, p.z, radius, size, fontHeight(), reference);
                        frameLog.target(first, entity.getUUID().toString(), name, visible,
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

    private boolean ready() {
        return game.hasSingleplayerServer() && game.level != null && game.player != null;
    }

    private boolean inWorld() {
        return game.level != null && game.player != null;
    }

    private void syncModuleWorld() {
        if (modules == null) {
            return;
        }
        if (!inWorld()) {
            leaveModuleWorld();
            return;
        }
        Object next = game.level;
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

    private void tickOverlay() {
        if (overlayController == null) {
            return;
        }
        ByteBuffer keyboard = SDLKeyboard.SDL_GetKeyboardState();
        int code = OverlayKeyCodes.sdlScancode(overlayController.key());
        boolean keyDown = keyboard.get(code) != 0;
        boolean ctrl = keyboard.get(OverlayKeyCodes.SDL_LEFT_CTRL) != 0
                || keyboard.get(OverlayKeyCodes.SDL_RIGHT_CTRL) != 0;
        boolean shift = keyboard.get(OverlayKeyCodes.SDL_LEFT_SHIFT) != 0
                || keyboard.get(OverlayKeyCodes.SDL_RIGHT_SHIFT) != 0;
        boolean alt = keyboard.get(OverlayKeyCodes.SDL_LEFT_ALT) != 0
                || keyboard.get(OverlayKeyCodes.SDL_RIGHT_ALT) != 0;
        overlayController.tick(game.hasSingleplayerServer(), game.gui.screen() != null,
                game.isWindowActive(), keyDown, ctrl, shift, alt);
    }

    private void pollFixtureReset() {
        ByteBuffer keyboard = SDLKeyboard.SDL_GetKeyboardState();
        boolean down = keyboard.get(SDLScancode.SDL_SCANCODE_F8) != 0
                && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
        if (down && !fixtureHeld) {
            game.player.connection.sendCommand("tp @p 0.5 4 0.5 0 0");
            System.out.println("[Nocturne] Fixture reset requested");
        }
        fixtureHeld = down;
    }

    void project(double x, double y, double z) {
        Vec3 p = game.gameRenderer.projectPointToScreen(new Vec3(x, y, z));
        projected(p.x, p.y, p.z);
    }

    void outline(int x, int y, int w, int h, int color) {
        gui.outline(x, y, w, h, (color & 0xffffff) | 0x4c000000);
    }

    void fill(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        // 26.4 fill 参数为 x1,y1,x2,y2（1.21.11 为 x,y,w,h），需转换为右下角。
        // 26.4 fill takes x1,y1,x2,y2 (unlike 1.21.11 x,y,w,h); convert to right/bottom.
        gui.fill(x, y, x + w, y + h, color);
    }

    void text(String value, int x, int y, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        gui.text(game.font, value, x, y, color | 0xff000000);
    }

    private float nameScaleFactor() {
        return (settings == null ? 100 : settings.nameScale()) / 100f;
    }

    int fontHeight() {
        return Math.max(1, Math.round(9 * nameScaleFactor()));
    }

    void centered(String text, int x, int y, int color) {
        float factor = nameScaleFactor();
        var pose = gui.pose();
        pose.pushMatrix();
        pose.translate(x, y - fontHeight());
        pose.scale(factor, factor);
        gui.text(game.font, text, -game.font.width(text) / 2, 0, color | 0xff000000);
        pose.popMatrix();
    }

    void centeredScaled(String text, int x, int baseline, int color, float scale) {
        float factor = scale;
        var pose = gui.pose();
        pose.pushMatrix();
        int fontHeight = Math.max(1, Math.round(game.font.lineHeight * factor));
        pose.translate(x, baseline - fontHeight);
        pose.scale(factor, factor);
        gui.text(game.font, text, -game.font.width(text) / 2, 0,
                (color & 0xffffff) | 0xff000000);
        pose.popMatrix();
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
