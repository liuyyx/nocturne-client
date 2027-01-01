package nocturne;

import com.mojang.blaze3d.platform.GlStateManager;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;
import org.lwjgl.glfw.GLFW;
import probe.config.CameraView;

// Fabric intermediary, Yarn 1.14.4+build.18.
public final class Host extends Markers implements ClientModInitializer,
        ModuleCatalog.HostHooks {
    private static Host instance;
    private final class_310 game = class_310.method_1551();
    private final double[] reference = new double[6];
    private class_243 origin;
    private double tanHalfFov;
    private double aspect;
    private double rightX;
    private double rightZ;
    private double forwardX;
    private double forwardY;
    private double forwardZ;
    private double upX;
    private double upY;
    private double upZ;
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
    private Object inventoryObservedWorld;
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

    public Host() {
        super(Settings.fromEnvironment());
    }

    public void onInitializeClient() {
        if (settings != null) {
            settings.start();
        }
        try {
            fovMethod = class_757.class.getDeclaredMethod("method_3196", class_4184.class,
                    float.class, boolean.class);
            fovMethod.setAccessible(true);
            log = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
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
        } catch (ReflectiveOperationException | IOException error) {
            throw new IllegalStateException(error);
        }
        // 1.14.4 Fabric API 0.28.5 尚无 HudRenderCallback,由 HudMixin 注入 InGameHud 渲染末尾。
        // 1.14.4 Fabric API 0.28.5 has no HudRenderCallback; Mixin injects at the end of InGameHud render.
        if (settings != null) {
            ClientTickEvents.START_CLIENT_TICK.register(client -> {
                if (ready()) {
                    settings.apply();
                }
                Object observedWorld = game.field_1687;
                tickRunner.tick(inventoryBindings, tickTasks, this::tickOverlay);
                inventoryObservedWorld = observedWorld;
            });
        }
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!ready()) {
                if (client.field_1687 == null || client.field_1724 == null) {
                    leaveModuleWorld();
                }
                if (inventoryRuntime != null) {
                    inventoryRuntime.invalidateAll("not-ready");
                }
                world = null;
                inventoryObservedWorld = null;
                fixtureHeld = false;
                if (settings != null) {
                    settings.leaveWorld(client.field_1687 == null || client.field_1724 == null
                            ? Settings.WorldState.NOT_READY : Settings.WorldState.UNSUPPORTED);
                }
            }
        });
        instance = this;
    }

    public static void onHud(float partial) {
        if (instance != null) {
            instance.render(partial);
            if (instance.settings != null) {
                instance.settings.logLatency(System.currentTimeMillis());
            }
        }
    }

    private void tickOverlay() {
        if (overlayController == null) {
            return;
        }
        long window = game.field_1704.method_4490();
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

    @Override
    public boolean inWorld() {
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

    @Override
    public void guarded(String name, Runnable action) {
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
        return ModuleCatalog.create(this, runtime, worldPresenter, nameTagPresenter,
                killAura, hud, scaffold, stealer, invManager);
    }

    // 1.14.4 HudMixin 回调只传 float;绘制通过当前 RenderSystem 矩阵。
    // 1.14.4 HudMixin supplies only float; drawing uses the current RenderSystem matrix.
    private void render(float partial) {
        if (!ready()) {
            if (nameTagPresenter != null) {
                nameTagPresenter.tick();
            }
            return;
        }
        class_1041 window = game.field_1704;
        int width = window.method_4486();
        int height = window.method_4502();
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean down = GLFW.glfwGetKey(window.method_4490(), GLFW.GLFW_KEY_F8) == GLFW.GLFW_PRESS
                && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
        if (down && !fixtureHeld) {
            game.field_1724.method_3142("/tp @p 0.5 4 0.5 0 0");
        }
        fixtureHeld = down;
        syncModuleWorld();
        if (world != game.field_1687) {
            world = game.field_1687;
            generation++;
            if (inventoryRuntime != null && game.field_1687 != inventoryObservedWorld) {
                inventoryRuntime.invalidateAll("world-changed");
            }
        }
        class_4184 camera = game.field_1773.method_19418();
        float fov;
        try {
            fov = ((Double) fovMethod.invoke(game.field_1773, camera, partial, true)).floatValue();
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
        // 使用宿主矩阵投影，独立 CPU 参考只用于记录。
        // Project with the host matrix; the CPU reference is only for evidence.
        origin = camera.method_19326();
        float yaw = camera.method_19330();
        float pitch = camera.method_19329();
        renderFov = fov;
        renderYaw = yaw;
        renderPitch = pitch;
        renderWidth = width;
        renderHeight = height;
        renderPartial = partial;
        double yr = Math.toRadians(yaw);
        double pr = Math.toRadians(pitch);
        double sy = Math.sin(yr);
        double cyaw = Math.cos(yr);
        double sp = Math.sin(pr);
        double cp = Math.cos(pr);
        rightX = -cyaw;
        rightZ = -sy;
        forwardX = -sy * cp;
        forwardY = -sp;
        forwardZ = cyaw * cp;
        upX = -rightZ * forwardY;
        upY = rightZ * forwardX - rightX * forwardZ;
        upZ = rightX * forwardY;
        tanHalfFov = Math.tan(Math.toRadians(fov) / 2);
        aspect = (double) width / height;
        // 1.14.4 尚无 Perspective 枚举,GameOptions.perspective 为 int。
        // 1.14.4 has no Perspective enum; GameOptions.perspective is an int.
        int perspective = game.field_1690.field_1850;
        CameraView view = perspective == 0 ? CameraView.FIRST_PERSON
                : perspective == 1 ? CameraView.THIRD_PERSON_BACK
                : perspective == 2 ? CameraView.THIRD_PERSON_FRONT
                : CameraView.UNAVAILABLE;
        begin(width, height);
        int scale = settings == null ? 100 : settings.nameScale();
        if (scale != reportedScale) {
            reportedScale = scale;
            System.out.println("[Nocturne] nameScale " + scale + " fontHeight " + fontHeight());
        }
        log.begin(generation, ++frame, width, height, fov, partial,
                origin.field_1352, origin.field_1351, origin.field_1350, yaw, pitch, view);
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
                    // 1.14.4 无 getLerpedPos,按上一 tick 位置与当前坐标线性插值。
                    // 1.14.4 has no getLerpedPos; linearly interpolate previous-tick and current positions.
                    class_243 current = entity.method_19538();
                    class_243 p = new class_243(
                            entity.field_6014 + (current.field_1352 - entity.field_6014) * partial,
                            entity.field_6036 + (current.field_1351 - entity.field_6036) * partial,
                            entity.field_5969 + (current.field_1350 - entity.field_5969) * partial);
                    double radius = entity.method_17681() / 2;
                    double size = entity.method_17682();
                    double[] measured = visible
                            ? draw(name, p.field_1352, p.field_1351, p.field_1350, radius, size) : null;
                    double[] truth = ReferenceProjection.bounds(width, height, fov,
                            origin.field_1352, origin.field_1351, origin.field_1350, yaw, pitch,
                            p.field_1352, p.field_1351, p.field_1350, radius, size,
                            fontHeight(), reference);
                    log.target(first, entity.method_5667().toString(), name, visible, measured,
                            truth);
                    first = false;
                }
            }
        log.commit();
        if (modules != null) {
            modules.render(partial);
        }
    }

    void project(double x, double y, double z) {
        double dx = x - origin.field_1352;
        double dy = y - origin.field_1351;
        double dz = z - origin.field_1350;
        double forward = dx * forwardX + dy * forwardY + dz * forwardZ;
        if (forward <= 1e-6) {
            projected(0, 0, 2);
            return;
        }
        double sx = dx * rightX + dz * rightZ;
        double sy = dx * upX + dy * upY + dz * upZ;
        projected(sx / (forward * tanHalfFov * aspect), sy / (forward * tanHalfFov), 0);
    }

    void outline(int x, int y, int w, int h, int color) {
        // 1.14.4 旧世界层以不透明 alpha 绘制框;共享 Presenter 传 0xRRGGBB,这里补 0xFF。
        // 1.14.4 legacy world layer drew opaque boxes; shared presenter passes 0xRRGGBB, so force 0xFF alpha.
        int argb = (color & 0xffffff) | 0xFF000000;
        class_332.fill(x, y, x + w, y + 1, argb);
        class_332.fill(x, y + h - 1, x + w, y + h, argb);
        class_332.fill(x, y, x + 1, y + h, argb);
        class_332.fill(x + w - 1, y, x + w, y + h, argb);
    }

    void fill(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        class_332.fill(x, y, x + w, y + h, color);
    }

    private float nameScaleFactor() {
        return (settings == null ? 100 : settings.nameScale()) / 100f;
    }

    int fontHeight() {
        return Math.max(1, Math.round(game.field_1772.field_2000 * nameScaleFactor()));
    }

    void text(String value, int x, int y, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        game.field_1772.method_1720(value, x, y, color | 0xFF000000);
    }

    void centered(String text, int x, int y, int color) {
        float factor = nameScaleFactor();
        GlStateManager.pushMatrix();
        GlStateManager.translatef(x, y - fontHeight(), 0);
        GlStateManager.scalef(factor, factor, 1);
        // 产品颜色常量 alpha=0 时文字会透明,强制不透明以匹配旧世界层。
        // Product color constants with alpha=0 render transparent; force opaque to match legacy world layer.
        game.field_1772.method_1720(text, -game.field_1772.method_1727(text) / 2f, 0,
                (color & 0xffffff) | 0xFF000000);
        GlStateManager.popMatrix();
    }

    void centeredScaled(String text, int x, int baseline, int color, float scale) {
        GlStateManager.pushMatrix();
        int fontHeight = Math.max(1, Math.round(game.field_1772.field_2000 * scale));
        GlStateManager.translatef(x, baseline - fontHeight, 0);
        GlStateManager.scalef(scale, scale, 1);
        game.field_1772.method_1720(text, -game.field_1772.method_1727(text) / 2f, 0,
                (color & 0xffffff) | 0xFF000000);
        GlStateManager.popMatrix();
    }

    double originX() {
        return origin == null ? 0.0 : origin.field_1352;
    }

    double originY() {
        return origin == null ? 0.0 : origin.field_1351;
    }

    double originZ() {
        return origin == null ? 0.0 : origin.field_1350;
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

    @Override
    public int renderWidth() {
        return renderWidth;
    }

    @Override
    public int renderHeight() {
        return renderHeight;
    }

    @Override
    public long generation() {
        return generation;
    }
}
