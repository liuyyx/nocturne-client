package nocturne;

import com.mojang.blaze3d.platform.GlStateManager;
import java.io.IOException;
import java.lang.reflect.Method;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;
import org.lwjgl.glfw.GLFW;
import probe.config.CameraView;

// Fabric intermediary, Yarn 1.14.4+build.18.
public final class Host extends Markers implements ClientModInitializer {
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
    private WorldOverlay worldOverlay;
    private KillAuraOverlay killAuraOverlay;
    private ScaffoldOverlay scaffoldOverlay;
    private StealerOverlay stealerOverlay;
    private InvManagerOverlay invManagerOverlay;
    private HudOverlay hud;
    private Object world;
    private long generation;
    private long frame;
    private boolean fixtureHeld;
    private int reportedScale = -1;

    public void onInitializeClient() {
        try {
            fovMethod = class_757.class.getDeclaredMethod("method_3196", class_4184.class,
                    float.class, boolean.class);
            fovMethod.setAccessible(true);
            log = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
            if (settings != null) {
                worldOverlay = new WorldOverlay(settings, this);
                killAuraOverlay = new KillAuraOverlay(settings, this);
                scaffoldOverlay = new ScaffoldOverlay(settings);
                stealerOverlay = new StealerOverlay(settings);
                invManagerOverlay = new InvManagerOverlay(settings);
                hud = new HudOverlay(settings);
            }
        } catch (ReflectiveOperationException | IOException error) {
            throw new IllegalStateException(error);
        }
        // 1.14.4 Fabric API 0.28.5 尚无 HudRenderCallback,由 HudMixin 注入 InGameHud 渲染末尾。
        // 1.14.4 Fabric API 0.28.5 has no HudRenderCallback; Mixin injects at the end of InGameHud render.
        if (settings != null) {
            ClientTickEvents.START_CLIENT_TICK.register(client -> {
                if (killAuraOverlay != null) {
                    killAuraOverlay.tick(client);
                }
                if (scaffoldOverlay != null) {
                    scaffoldOverlay.tick(client);
                }
                if (stealerOverlay != null) {
                    stealerOverlay.tick(client);
                }
                if (invManagerOverlay != null) {
                    invManagerOverlay.tick(client);
                }
            });
        }
        instance = this;
    }

    public static void onHud(float partial) {
        if (instance != null) {
            instance.render(partial);
        }
    }

    private boolean ready() {
        return game.method_1542() && game.field_1687 != null && game.field_1724 != null;
    }

    // 1.14.4 HudMixin 回调只传 float;绘制通过当前 RenderSystem 矩阵。
    // 1.14.4 HudMixin supplies only float; drawing uses the current RenderSystem matrix.
    private void render(float partial) {
        if (!ready()) {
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
        if (world != game.field_1687) {
            world = game.field_1687;
            generation++;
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
                        p.field_1352, p.field_1351, p.field_1350, radius, size, fontHeight(), reference);
                log.target(first, entity.method_5667().toString(), name, visible, measured, truth);
                first = false;
            }
        log.commit();
        if (worldOverlay != null) {
            worldOverlay.render(game, width, height, fov,
                    origin.field_1352, origin.field_1351, origin.field_1350,
                    yaw, pitch, partial);
        }
        if (killAuraOverlay != null) {
            killAuraOverlay.renderEsp(game, width, height, fov,
                    origin.field_1352, origin.field_1351, origin.field_1350,
                    yaw, pitch, partial);
        }
        if (hud != null) {
            hud.render(game, width, height);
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
        class_332.fill(x, y, x + w, y + 1, color);
        class_332.fill(x, y + h - 1, x + w, y + h, color);
        class_332.fill(x, y, x + 1, y + h, color);
        class_332.fill(x + w - 1, y, x + w, y + h, color);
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

    void centered(String text, int x, int y, int color) {
        float factor = nameScaleFactor();
        GlStateManager.pushMatrix();
        GlStateManager.translatef(x, y - fontHeight(), 0);
        GlStateManager.scalef(factor, factor, 1);
        game.field_1772.method_1720(text, -game.field_1772.method_1727(text) / 2f, 0, color);
        GlStateManager.popMatrix();
    }
}
