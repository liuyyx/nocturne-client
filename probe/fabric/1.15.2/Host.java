package nocturne;

import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.lang.reflect.Method;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.*;
import org.lwjgl.glfw.GLFW;
import probe.config.CameraView;

// Fabric intermediary, Yarn 1.15.2+build.14.
public final class Host extends Markers implements ClientModInitializer {
    private final class_310 game = class_310.method_1551();
    private final class_1162 point = new class_1162();
    private final double[] reference = new double[6];
    private class_1159 projection;
    private final class_1158 flip = new class_1158(0, 1, 0, 0);
    private class_243 origin;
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
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!ready()) {
                world = null;
                fixtureHeld = false;
                if (settings != null) {
                    settings.leaveWorld(client.field_1687 == null || client.field_1724 == null
                            ? Settings.WorldState.NOT_READY : Settings.WorldState.UNSUPPORTED);
                }
            }
        });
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
        HudRenderCallback.EVENT.register(this::render);
    }

    private boolean ready() {
        return game.method_1542() && game.field_1687 != null && game.field_1724 != null;
    }

    // 1.15.2 HudRenderCallback 只传 float;绘制通过当前 RenderSystem 矩阵。
    // 1.15.2 HudRenderCallback supplies only float; drawing uses the current RenderSystem matrix.
    private void render(float partial) {
        if (!ready()) {
            return;
        }
        class_1041 window = game.method_22683();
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
        class_1158 inverse = camera.method_23767().method_23695();
        inverse.method_4926();
        projection = game.field_1773.method_22973(camera, partial, true);
        // 相机朝 +Z，投影朝 -Z；每帧合成一次，避免逐角旋转。
        // Camera forward is +Z, clip forward is -Z. Compose once per frame.
        projection.method_22670(flip);
        projection.method_22670(inverse);
        float yaw = camera.method_19330();
        float pitch = camera.method_19329();
        // 1.16.1 尚无 Perspective 枚举,GameOptions.perspective 为 int。
        // 1.16.1 has no Perspective enum; GameOptions.perspective is an int.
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
                // 1.16.1 无 getLerpedPos,按上一 tick 位置与当前坐标线性插值。
                // 1.16.1 has no getLerpedPos; linearly interpolate previous-tick and current positions.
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
        point.method_23851((float) (x - origin.field_1352), (float) (y - origin.field_1351),
                (float) (z - origin.field_1350), 1);
        point.method_22674(projection);
        double w = point.method_23853();
        if (w <= 0) {
            projected(0, 0, 2);
            return;
        }
        projected(point.method_4953() / w, point.method_4956() / w, point.method_4957() / w);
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
        RenderSystem.pushMatrix();
        RenderSystem.translatef(x, y - fontHeight(), 0);
        RenderSystem.scalef(factor, factor, 1);
        game.field_1772.method_1720(text, -game.field_1772.method_1727(text) / 2f, 0, color);
        RenderSystem.popMatrix();
    }
}
