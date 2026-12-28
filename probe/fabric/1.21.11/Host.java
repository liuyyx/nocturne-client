package nocturne;

import java.io.IOException;
import java.lang.reflect.Method;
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
    private KillAuraPresenter killAura;
    private ScaffoldPresenter scaffold;
    private StealerPresenter stealer;
    private InvManagerPresenter invManager;
    private Object previousWorld;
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
                hud = new HudPresenter(new HudBindings(this, game, settings));
                overlayController = new OverlayController(settings, new OverlayFocusGuard(
                        () -> game.field_1690.field_1837,
                        value -> {
                            game.field_1690.field_1837 = value;
                        },
                        () -> game.field_1729.method_1610(),
                        () -> game.field_1729.method_1612()));
                WorldBindings worldBindings = new WorldBindings(this, game);
                worldPresenter = new WorldPresenter(worldBindings, worldBindings, worldBindings);
                killAura = new KillAuraPresenter(new KillAuraBindings(this, game, settings));
                scaffold = new ScaffoldPresenter(new ScaffoldBindings(game, settings));
                stealer = new StealerPresenter(new StealerBindings(game, settings));
                invManager = new InvManagerPresenter(new InvManagerBindings(game, settings));
            }
        } catch (ReflectiveOperationException | IOException e) {
            throw new RuntimeException(e);
        }
        if (settings != null) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!client.method_1542() || client.field_1687 == null || client.field_1724 == null) {
                    settings.leaveWorld(client.field_1687 == null || client.field_1724 == null
                            ? Settings.WorldState.NOT_READY : Settings.WorldState.UNSUPPORTED);
                }
            });
            ClientTickEvents.START_CLIENT_TICK.register(client -> {
                if (killAura != null) {
                    killAura.tick();
                }
                if (scaffold != null) {
                    scaffold.tick();
                }
                if (stealer != null) {
                    stealer.tick();
                }
                if (invManager != null) {
                    invManager.tick();
                }
                tickOverlay();
            });
        }
        HudElementRegistry.addLast(class_2960.method_60655("nocturne", "markers"), (context, tick) -> {
            if (!game.method_1542() || game.field_1687 == null || game.field_1724 == null) {
                return;
            }
            pollFixture();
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
                previousWorld = game.field_1687;
                worldGeneration++;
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
                            position.field_1352, position.field_1351, position.field_1350, yaw, pitch,
                            p.field_1352, p.field_1351, p.field_1350, radius, size, fontHeight(), reference);
                    frameLog.target(first, entity.method_5667().toString(), name, visible, measured, truth);
                    first = false;
                }
                frameLog.commit();
                if (worldPresenter != null) {
                    worldPresenter.render(width, height, t);
                }
                if (killAura != null) {
                    killAura.renderEsp();
                }
                if (hud != null) {
                    hud.render(width, height);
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
