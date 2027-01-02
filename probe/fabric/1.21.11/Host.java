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
import org.lwjgl.glfw.GLFWCursorPosCallbackI;
import org.lwjgl.glfw.GLFWKeyCallbackI;
import org.lwjgl.glfw.GLFWMouseButtonCallbackI;
import probe.config.CameraView;

// Fabric runtime intermediary names, Yarn 1.21.11+build.6.
public final class Host extends Markers implements ClientModInitializer,
        ModuleCatalog.HostHooks {
    private final class_310 game = class_310.method_1551();
    private final double[] reference = new double[6];
    private class_332 gui;
    private Method fovMethod;
    private FrameLog frameLog;
    private HudPresenter hud;
    private HudBindings hudBindings;
    private HudEditorInput hudEditor;
    private OverlayFocusGuard editorFocusGuard;
    private GLFWCursorPosCallbackI previousCursorCallback;
    private GLFWMouseButtonCallbackI previousMouseCallback;
    private GLFWKeyCallbackI previousKeyCallback;
    private boolean editorMouseButtonDown;
    private boolean editorCallbacksInstalled;
    private boolean editorHeld;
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
    private ModuleHostLoop moduleLoop = new ModuleHostLoop(null, null);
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

    public Host() {
        super(Settings.fromEnvironment());
    }

    public void onInitializeClient() {
        if (settings != null) {
            settings.start();
        }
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
                        HostInventoryWiring.sink(settings));
                inventoryRuntime = runtime;
                hudBindings = new HudBindings(this, game, settings, runtime);
                hud = new HudPresenter(hudBindings, HostInventoryWiring.hudGuard(runtime));
                overlayController = new OverlayController(settings, new OverlayFocusGuard(
                        () -> game.field_1690.field_1837,
                        value -> {
                            game.field_1690.field_1837 = value;
                        },
                        () -> game.field_1729.method_1610(),
                        () -> game.field_1729.method_1612()));
                editorFocusGuard = new OverlayFocusGuard(
                        () -> game.field_1690.field_1837,
                        value -> {
                            game.field_1690.field_1837 = value;
                        },
                        () -> game.field_1729.method_1610(),
                        () -> game.field_1729.method_1612());
                hudEditor = new HudEditorInput(hud, hudBindings, hudBindings::toggleChinese);
                WorldBindings worldBindings = new WorldBindings(this, game);
                worldPresenter = new WorldPresenter(worldBindings, worldBindings, worldBindings,
                        false);
                nameTagPresenter = new NameTagPresenter(
                        new NameTagBindings(this, game, worldBindings, settings));
                killAura = new KillAuraPresenter(new KillAuraBindings(this, game, settings));
                scaffold = new ScaffoldPresenter(new ScaffoldBindings(game, settings));
                stealer = new StealerPresenter(new StealerBindings(game, settings, runtime),
                        HostInventoryWiring.stealerBridge(runtime));
                invManager = new InvManagerPresenter(
                        new InvManagerBindings(game, settings, runtime),
                        HostInventoryWiring.invManagerBridge(runtime));
                HostInventoryWiring.registerResets(runtime, stealer::resetAfterFault,
                        invManager::resetAfterFault, hud::clearInventory);
                modules = createModules(runtime);
                moduleLoop = new ModuleHostLoop(modules, runtime);
                tickRunner = new InventoryTickRunner(runtime);
                List<InventoryTickRunner.Task> tasks =
                        new ArrayList<InventoryTickRunner.Task>();
                tasks.add(InventoryTickRunner.Task.guarded("modules",
                        () -> moduleLoop.tick(game.field_1687, inWorld())));
                tickTasks = tasks;
            }
        } catch (ReflectiveOperationException | IOException e) {
            throw new RuntimeException(e);
        }
        if (settings != null) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!ready()) {
                    if (client.field_1687 == null || client.field_1724 == null) {
                        moduleLoop.leave();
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
            moduleLoop.sync(game.field_1687, inWorld());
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
        if (!editorCallbacksInstalled && hudEditor != null) {
            installEditorInputCallbacks();
            editorCallbacksInstalled = true;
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
        tickHudEditor(focused);
    }

    private void installEditorInputCallbacks() {
        long window = game.method_22683().method_4490();
        previousCursorCallback = GLFW.glfwSetCursorPosCallback(window,
                (handle, x, y) -> {
                    if (previousCursorCallback != null) {
                        previousCursorCallback.invoke(handle, x, y);
                    }
                    onEditorCursor(x, y);
                });
        previousMouseCallback = GLFW.glfwSetMouseButtonCallback(window,
                (handle, button, action, mods) -> {
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                        editorMouseButtonDown = action != GLFW.GLFW_RELEASE;
                    }
                    if (hud != null && hud.editing() && game.field_1755 == null) {
                        // 编辑态自行处理鼠标按键，避免转发后原版重新抓取鼠标。
                        // Editing owns mouse buttons; forwarding would make vanilla re-grab the cursor.
                        onEditorMouseButton(handle, button, action);
                        return;
                    }
                    if (previousMouseCallback != null) {
                        previousMouseCallback.invoke(handle, button, action, mods);
                    }
                });
        previousKeyCallback = GLFW.glfwSetKeyCallback(window,
                (handle, key, scancode, action, mods) -> {
                    if (key == HudEditorInput.KEY_ESCAPE && action == GLFW.GLFW_PRESS
                            && hud != null && hud.editing() && game.field_1755 == null
                            && hudEditor != null && hudEditor.cancel()) {
                        return;
                    }
                    if (previousKeyCallback != null) {
                        previousKeyCallback.invoke(handle, key, scancode, action, mods);
                    }
                });
    }

    private void onEditorCursor(double rawX, double rawY) {
        if (hud == null || hudEditor == null || !hud.editing() || !ready()
                || game.field_1755 != null) {
            return;
        }
        long window = game.method_22683().method_4490();
        if (GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) != GLFW.GLFW_TRUE) {
            return;
        }
        // GLFW 光标为窗口原始坐标；窗口尺寸 4480/4507，HUD 逻辑尺寸 4486/4502。
        // GLFW cursor is raw window coordinates; 4480/4507 are window size, 4486/4502 scaled size.
        class_1041 metrics = game.method_22683();
        int[] cursor = HudEditorInput.windowCursor(rawX, rawY,
                metrics.method_4480(), metrics.method_4507(),
                metrics.method_4486(), metrics.method_4502());
        hudEditor.mouse(editorMouseButtonDown, cursor[0], cursor[1]);
    }

    private void onEditorMouseButton(long window, int button, int action) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return;
        }
        if (hud == null || hudEditor == null || !hud.editing() || !ready()
                || game.field_1755 != null) {
            return;
        }
        if (GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) != GLFW.GLFW_TRUE) {
            return;
        }
        double[] x = new double[1];
        double[] y = new double[1];
        GLFW.glfwGetCursorPos(window, x, y);
        onEditorCursor(x[0], y[0]);
    }

    private void tickHudEditor(boolean focused) {
        if (hud == null || hudEditor == null || hudBindings == null) {
            return;
        }
        class_1041 window = game.method_22683();
        // GLFW 光标为窗口原始坐标，按窗口尺寸换算为 HUD 逻辑坐标。
        // GLFW cursor is raw window coordinates; convert with window size to HUD logical size.
        double[] rawX = new double[1];
        double[] rawY = new double[1];
        GLFW.glfwGetCursorPos(window.method_4490(), rawX, rawY);
        int[] cursor = HudEditorInput.windowCursor(rawX[0], rawY[0],
                window.method_4480(), window.method_4507(),
                window.method_4486(), window.method_4502());
        int mouseX = cursor[0];
        int mouseY = cursor[1];
        boolean eligible = ready() && game.field_1755 == null;
        hudEditor.tick(eligible, mouseX, mouseY);
        boolean editing = hud.editing();
        if (editing && !editorHeld) {
            editorFocusGuard.beforeOpen();
            editorHeld = true;
        } else if (editing && editorHeld && game.field_1729.method_1613()) {
            // overlay 关闭可能重新抓取鼠标，编辑期间保持释放。
            // Overlay close may re-grab the cursor; keep it released while editing.
            game.field_1729.method_1610();
        } else if (!editing && editorHeld) {
            editorFocusGuard.afterClose(eligible && focused);
            editorHeld = false;
        }
    }

    private boolean ready() {
        return game.method_1542() && game.field_1687 != null && game.field_1724 != null;
    }

    @Override
    public boolean inWorld() {
        return game.field_1687 != null && game.field_1724 != null;
    }

    @Override
    public void moduleFault(String id, String reason, boolean retryNextTick) {
        HostInventoryWiring.logFault(inventoryRuntime, id, reason, retryNextTick);
    }

    private ModuleRuntime createModules(final InventoryRuntime runtime) {
        return ModuleCatalog.create(this, runtime, worldPresenter, nameTagPresenter,
                killAura, hud, scaffold, stealer, invManager);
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
        return worldGeneration;
    }
}
