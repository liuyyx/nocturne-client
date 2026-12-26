package nocturne;

import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.*;

// Forge 1.16.2 P00 短测适配器；纯模型与评分协议复用公共探针。
// Forge 1.16.2 P00 short-test adapter; pure models and scoring protocol are shared.
@Mod("nocturneprobe")
public final class Probe extends Markers {
    private boolean ready;
    private Object game;
    private Field world;
    private Field player;
    private Field font;
    private Method worldEntities;
    private Method width;
    private Method height;
    private final Field[] previous = new Field[3];
    private final Method[] current = new Method[3];
    private Method local;
    private Method view;
    private Method visible;
    private Method name;
    private Method nameText;
    private Method draw;
    private Class<?> stackType;
    private Method stackPush;
    private Method stackPop;
    private Method stackTranslate;
    private Method stackScale;
    private Method textWidth;
    private Method fixtureCommand;
    private Class<?> stand;
    private Method thirdPersonView;
    private Field fovSetting;
    private Object options;
    private long windowHandle;
    private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
    private int frameWidth;
    private int frameHeight;
    private float frameFov;
    private float frameYaw;
    private float framePitch;
    private double camX;
    private double camY;
    private double camZ;
    private boolean held;
    private boolean failNextLabel = "1".equals(System.getenv("NOCTURNE_FAIL_LABEL_ONCE"));
    private boolean fixtureHeld;
    private Method id;
    private Method eyeHeight;
    private Field yaw;
    private Field previousYaw;
    private Field pitch;
    private Field previousPitch;
    private FrameLog frameLog;
    private Object previousWorld;
    private long worldGeneration;
    private long frameNumber;
    private final double[] reference = new double[6];

    public Probe() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    private synchronized boolean ensureInit() {
        if (ready) {
            return true;
        }
        try {
            Class<?> mc = Class.forName("net.minecraft.client.Minecraft");
            Class<?> entity = Class.forName("net.minecraft.entity.Entity");
            stand = Class.forName("net.minecraft.entity.item.ArmorStandEntity");
            game = mc.getMethod("func_71410_x").invoke(null);
            local = mc.getMethod("func_71356_B");
            view = mc.getMethod("func_175606_aa");
            world = field(mc, "field_71441_e");
            player = field(mc, "field_71439_g");
            font = field(mc, "field_71466_p");
            options = field(mc, "field_71474_y").get(game);
            thirdPersonView = options.getClass().getMethod("func_243230_g");
            fovSetting = field(options.getClass(), "field_74334_X");
            Object window = field(mc, "field_195558_d").get(game);
            windowHandle = (Long) window.getClass().getMethod("func_198092_i").invoke(window);
            worldEntities = world.getType().getMethod("func_217416_b");
            visible = player.getType().getMethod("func_70685_l", entity);
            fixtureCommand = player.getType().getMethod("func_71165_d", String.class);
            name = entity.getMethod("func_145748_c_");
            nameText = Class.forName("net.minecraft.util.text.ITextComponent").getMethod("getString");
            width = entity.getMethod("func_213311_cf");
            height = entity.getMethod("func_213302_cg");
            String[] last = {"field_70169_q", "field_70167_r", "field_70166_s"};
            String[] now = {"func_226277_ct_", "func_226278_cu_", "func_226281_cx_"};
            for (int i = 0; i < 3; i++) {
                previous[i] = field(entity, last[i]);
                current[i] = entity.getMethod(now[i]);
            }
            stackType = Class.forName("com.mojang.blaze3d.matrix.MatrixStack");
            stackPush = stackType.getMethod("func_227860_a_");
            stackPop = stackType.getMethod("func_227865_b_");
            stackTranslate = stackType.getMethod("func_227861_a_", double.class, double.class, double.class);
            stackScale = stackType.getMethod("func_227862_a_", float.class, float.class, float.class);
            draw = font.getType().getMethod("func_238405_a_", stackType, String.class, float.class, float.class, int.class);
            textWidth = font.getType().getMethod("func_78256_a", String.class);
            yaw = field(entity, "field_70177_z");
            previousYaw = field(entity, "field_70126_B");
            pitch = field(entity, "field_70125_A");
            previousPitch = field(entity, "field_70127_C");
            id = entity.getMethod("func_110124_au");
            eyeHeight = entity.getMethod("func_70047_e");
            frameLog = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
            ready = true;
            System.out.println("[Nocturne] Forge 1.16.2 probe ready");
            return true;
        } catch (ReflectiveOperationException | IOException unavailable) {
            System.err.println("[Nocturne] init unavailable: " + unavailable);
            unavailable.printStackTrace(System.err);
            return false;
        }
    }

    private double position(Object e, int axis, float t) throws ReflectiveOperationException {
        double start = previous[axis].getDouble(e);
        double end = ((Number) current[axis].invoke(e)).doubleValue();
        return start + (end - start) * t;
    }

    private boolean keyDown(int key) {
        return windowHandle != 0 && GLFW.glfwGetKey(windowHandle, key) == GLFW.GLFW_PRESS;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) throws ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.END || !ensureInit()) {
            return;
        }
        boolean fixtureDown = keyDown(GLFW.GLFW_KEY_F8)
                && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
        if (fixtureDown && !fixtureHeld && world.get(game) != null) {
            fixtureCommand.invoke(player.get(game), "/tp @p 0.5 4 0.5 0 0");
            System.out.println("[Nocturne] Fixture reset requested");
        }
        fixtureHeld = fixtureDown;
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent frame) throws ReflectiveOperationException {
        if (!ensureInit()) {
            return;
        }
        Object level = world.get(game);
        Object camera = player.get(game);
        if (level == null || camera == null || view.invoke(game) != camera
                || !(Boolean) local.invoke(game)) {
            return;
        }
        boolean down = keyDown(GLFW.GLFW_KEY_N);
        if (down && !held) {
            toggleNames();
        }
        held = down;
        glGetIntegerv(GL_VIEWPORT, viewport);
        int w = viewport.get(2);
        int h = viewport.get(3);
        if (w <= 0 || h <= 0) {
            return;
        }
        begin(w, h);
        int texture = glGetInteger(GL_TEXTURE_BINDING_2D);
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glMatrixMode(GL_PROJECTION);
        glPushMatrix();
        glLoadIdentity();
        glOrtho(0, w, h, 0, -1, 1);
        glMatrixMode(GL_MODELVIEW);
        glPushMatrix();
        glLoadIdentity();
        try {
            glDisable(GL_LIGHTING);
            glDisable(GL_DEPTH_TEST);
            glDepthMask(false);
            glDisable(GL_CULL_FACE);
            float t = frame.getPartialTicks();
            double cx = position(camera, 0, t);
            double baseY = position(camera, 1, t);
            double cz = position(camera, 2, t);
            double cy = baseY + (Float) eyeHeight.invoke(camera);
            float y = previousYaw.getFloat(camera)
                    + (yaw.getFloat(camera) - previousYaw.getFloat(camera)) * t;
            float p = previousPitch.getFloat(camera)
                    + (pitch.getFloat(camera) - previousPitch.getFloat(camera)) * t;
            if (level != previousWorld) {
                previousWorld = level;
                worldGeneration++;
            }
            float actualFov = (float) fovSetting.getDouble(options);
            frameWidth = w;
            frameHeight = h;
            frameFov = actualFov;
            camX = cx;
            camY = cy;
            camZ = cz;
            frameYaw = y;
            framePitch = p;
            frameLog.begin(worldGeneration, ++frameNumber, w, h, actualFov, t, cx, cy, cz, y, p,
                    probe.config.CameraView.fromHost(thirdPersonView.invoke(options)));
            boolean first = true;
            for (Object target : (Iterable<?>) worldEntities.invoke(level)) {
                if (!stand.isInstance(target)) {
                    continue;
                }
                Object component = name.invoke(target);
                String label = component == null ? "" : (String) nameText.invoke(component);
                if (!fixture(label)) {
                    continue;
                }
                boolean canSee = (Boolean) visible.invoke(camera, target);
                double tx = position(target, 0, t);
                double ty = position(target, 1, t);
                double tz = position(target, 2, t);
                double radius = ((Float) width.invoke(target)) / 2.0;
                double size = (Float) height.invoke(target);
                double[] measured = canSee
                        ? draw(label, tx, ty, tz, radius, size) : null;
                double[] truth = ReferenceProjection.bounds(w, h, actualFov, cx, cy, cz, y, p,
                        tx, ty, tz, radius, size, fontHeight(), reference);
                frameLog.target(first, id.invoke(target).toString(), label, canSee, measured, truth);
                first = false;
            }
            frameLog.commit();
        } finally {
            glPopMatrix();
            glMatrixMode(GL_PROJECTION);
            glPopMatrix();
            glPopAttrib();
            glBindTexture(GL_TEXTURE_2D, texture);
            glColor4f(1f, 1f, 1f, 1f);
        }
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field found = current.getDeclaredField(name);
                found.setAccessible(true);
                return found;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    void project(double x, double y, double z) {
        double yr = Math.toRadians(frameYaw);
        double pr = Math.toRadians(framePitch);
        double sy = Math.sin(yr);
        double cyaw = Math.cos(yr);
        double sp = Math.sin(pr);
        double cp = Math.cos(pr);
        double rx = -cyaw;
        double rz = -sy;
        double fx = -sy * cp;
        double fy = -sp;
        double fz = cyaw * cp;
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        double dx = x - camX;
        double dy = y - camY;
        double dz = z - camZ;
        double forward = dx * fx + dy * fy + dz * fz;
        if (forward <= 1e-6) {
            projected(0, 0, Double.NaN);
            return;
        }
        double tan = Math.tan(Math.toRadians(frameFov) / 2);
        double aspect = (double) frameWidth / frameHeight;
        double sx = dx * rx + dz * rz;
        double syScreen = dx * ux + dy * uy + dz * uz;
        projected(sx / (forward * tan * aspect), syScreen / (forward * tan), 0);
    }

    void outline(int x, int y, int w, int h, int color) {
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) 76);
        glLineWidth(2);
        glBegin(GL_LINE_LOOP);
        glVertex2i(x, y);
        glVertex2i(x + w, y);
        glVertex2i(x + w, y + h);
        glVertex2i(x, y + h);
        glEnd();
    }

    private float nameScaleFactor() {
        return (settings == null ? 100 : settings.nameScale()) / 100f;
    }

    int fontHeight() {
        return Math.max(1, Math.round(16 * nameScaleFactor()));
    }

    void centered(String label, int x, int y, int color) {
        if (failNextLabel) {
            failNextLabel = false;
            throw new IllegalStateException("Injected label fault (offline probe)");
        }
        glEnable(GL_TEXTURE_2D);
        glDisable(GL_BLEND);
        float factor = nameScaleFactor();
        Object stack = null;
        try {
            stack = stackType.getConstructor().newInstance();
            stackPush.invoke(stack);
            stackTranslate.invoke(stack, (double) x, (double) (y - 16 * factor), 0.0);
            stackScale.invoke(stack, 2 * factor, 2 * factor, 1f);
            Object renderer = font.get(game);
            int textWidthValue = (Integer) textWidth.invoke(renderer, label);
            draw.invoke(renderer, stack, label, -textWidthValue / 2f, 0f, color);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot draw label", e);
        } finally {
            if (stack != null) {
                try {
                    stackPop.invoke(stack);
                } catch (ReflectiveOperationException ignored) {
                }
            }
        }
    }
}
