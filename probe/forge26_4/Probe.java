package nocturne;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

// Forge 26.4 P00 短测适配器；纯模型与评分协议复用公共探针。
// 26.4 / EventBus 7.0.6 移除了 MinecraftForge.EVENT_BUS，改为各事件类型自带的静态 BUS（addListener）。
// 26.3 使用 SDL 键盘与 LWJGL 3.4.3，输入改走 InputConstants.isKeyDown，帧缓冲从 Window.getWidth/getHeight 读取。
// 核心 OpenGL 上下文，旧固定管线绘制不可用；本短测只做投影与帧日志。
@Mod("nocturneprobe")
public final class Probe extends Markers {
    private boolean ready;
    private Object game;
    private Field world;
    private Field player;
    private Method connection;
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
    private Method fixtureCommand;
    private Class<?> stand;
    private Method thirdPersonView;
    private Method fovSetting;
    private Method optionGet;
    private Object options;
    private Object windowObject;
    private Method windowWidth;
    private Method windowHeight;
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
    private Method yaw;
    private Field previousYaw;
    private Method pitch;
    private Field previousPitch;
    private FrameLog frameLog;
    private Object previousWorld;
    private long worldGeneration;
    private long frameNumber;
    private final double[] reference = new double[6];

    public Probe() {
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            try {
                tick(event);
            } catch (ReflectiveOperationException failure) {
                throw new RuntimeException(failure);
            }
        });
        TickEvent.RenderTickEvent.Post.BUS.addListener(event -> {
            try {
                render(event);
            } catch (ReflectiveOperationException failure) {
                throw new RuntimeException(failure);
            }
        });
    }

    private synchronized boolean ensureInit() {
        if (ready) {
            return true;
        }
        try {
            Class<?> mc = Class.forName("net.minecraft.client.Minecraft");
            Class<?> entity = Class.forName("net.minecraft.world.entity.Entity");
            Class<?> living = Class.forName("net.minecraft.world.entity.LivingEntity");
            stand = Class.forName("net.minecraft.world.entity.decoration.ArmorStand");
            game = mc.getMethod("getInstance").invoke(null);
            local = mc.getMethod("getSingleplayerServer");
            view = mc.getMethod("getCameraEntity");
            world = field(mc, "level");
            player = field(mc, "player");
            options = field(mc, "options").get(game);
            thirdPersonView = options.getClass().getMethod("getCameraType");
            fovSetting = options.getClass().getMethod("fov");
            optionGet = Class.forName("net.minecraft.client.OptionInstance").getMethod("get");
            Object window = mc.getMethod("getWindow").invoke(game);
            windowObject = window;
            windowWidth = window.getClass().getMethod("getWidth");
            windowHeight = window.getClass().getMethod("getHeight");
            worldEntities = world.getType().getMethod("entitiesForRendering");
            visible = living.getMethod("hasLineOfSight", entity);
            connection = mc.getMethod("getConnection");
            fixtureCommand = Class.forName("net.minecraft.client.multiplayer.ClientPacketListener").getMethod("sendCommand", String.class);
            name = entity.getMethod("getName");
            nameText = Class.forName("net.minecraft.network.chat.Component").getMethod("getString");
            width = entity.getMethod("getBbWidth");
            height = entity.getMethod("getBbHeight");
            String[] last = {"xo", "yo", "zo"};
            String[] now = {"getX", "getY", "getZ"};
            for (int i = 0; i < 3; i++) {
                previous[i] = field(entity, last[i]);
                current[i] = entity.getMethod(now[i]);
            }
            yaw = entity.getMethod("getYRot");
            previousYaw = field(entity, "yRotO");
            pitch = entity.getMethod("getXRot");
            previousPitch = field(entity, "xRotO");
            id = entity.getMethod("getUUID");
            eyeHeight = entity.getMethod("getEyeHeight");
            frameLog = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
            ready = true;
            System.out.println("[Nocturne] Forge 26.4 probe ready");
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
        return InputConstants.isKeyDown(key);
    }

    public void tick(TickEvent.ClientTickEvent.Post event) throws ReflectiveOperationException {
        if (!ensureInit()) {
            return;
        }
        boolean fixtureDown = keyDown(InputConstants.KEY_F8)
                && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
        if (fixtureDown && !fixtureHeld && world.get(game) != null) {
            fixtureCommand.invoke(connection.invoke(game), "tp @p 0.5 4 0.5 0 0");
            System.out.println("[Nocturne] Fixture reset requested");
        }
        fixtureHeld = fixtureDown;
    }

    public void render(TickEvent.RenderTickEvent.Post frame) throws ReflectiveOperationException {
        if (!ensureInit()) {
            return;
        }
        Object level = world.get(game);
        Object camera = player.get(game);
        if (level == null || camera == null || view.invoke(game) != camera
                || local.invoke(game) == null) {
            return;
        }
        boolean down = keyDown(InputConstants.KEY_N);
        if (down && !held) {
            toggleNames();
        }
        held = down;
        int w = (Integer) windowWidth.invoke(windowObject);
        int h = (Integer) windowHeight.invoke(windowObject);
        if (w <= 0 || h <= 0) {
            return;
        }
        begin(w, h);
        float t = frame.timer().getGameTimeDeltaPartialTick(false);
        double cx = position(camera, 0, t);
        double baseY = position(camera, 1, t);
        double cz = position(camera, 2, t);
        double cy = baseY + (Float) eyeHeight.invoke(camera);
        float y = previousYaw.getFloat(camera)
                + (((Float) yaw.invoke(camera)) - previousYaw.getFloat(camera)) * t;
        float p = previousPitch.getFloat(camera)
                + (((Float) pitch.invoke(camera)) - previousPitch.getFloat(camera)) * t;
        if (level != previousWorld) {
            previousWorld = level;
            worldGeneration++;
        }
        float actualFov = ((Number) optionGet.invoke(fovSetting.invoke(options))).floatValue();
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
        // 1.20 核心上下文不支持固定管线；P00 短测只记录投影坐标。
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
    }
}
