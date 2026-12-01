package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.RenderSupport;
import dev.nocturne.client.render.WorldGeometry;
import dev.nocturne.client.render.WorldOverlay;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.BooleanValue;
import dev.nocturne.client.value.ColorValue;
import dev.nocturne.client.value.ModeValue;
import dev.nocturne.client.value.NumberValue;

/**
 * 玩家锥帽的圆环与母线近似；不提交三角面。
 * Only Third Person 按上游只限制本地玩家，其他玩家的帽子不受本地第一人称视角影响。
 */
public final class HatModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    private static final int[] ASTOLFO = {0xFFFFB7D5, 0xFFFFA9FA, 0xFFC8B8FF,
            0xFF9EE9FF, 0xFFB5FFF1, 0xFFFFD4E5};
    private final ModeValue mode = add(new ModeValue("Mode", "Astolfo", "Astolfo", "Sexy", "Fade"));
    private final NumberValue points = add(new NumberValue("Points", 30, 3, 180, 1));
    private final NumberValue size = add(new NumberValue("Size", .5, .1, 3, .1));
    private final NumberValue offset = add(new NumberValue("Offset", 2000, 0, 5000, 100));
    private final ColorValue color = add(new ColorValue("Color", 0xFFFFFFFF));
    private final ColorValue secondColor = add(new ColorValue("Second Color", 0xFF000000));
    private final BooleanValue thirdPerson = add(new BooleanValue("Only Third Person", true));
    private final double[] ringX = new double[181];
    private final double[] ringZ = new double[181];
    private final double[] position = new double[3];
    private final double[] previousPosition = new double[3];
    private final double[] tipPoint = new double[3];
    private final double[] ringPoint = new double[3];
    private final double[] nextPoint = new double[3];
    private int cachedPoints;
    private double cachedRadius = -1;
    private long ticks;
    private GameBridge frameBridge;
    private OverlayDraw frameDraw;
    private WorldProjection frameProjection;

    public HatModule() { super("Hat", Category.RENDER); }

    @Override
    public void onTick() { ticks++; }

    private void updateRing() {
        int count = points.asInt();
        double radius = size.get();
        if (count == cachedPoints && radius == cachedRadius) return;
        cachedPoints = count; cachedRadius = radius;
        for (int i = 0; i <= count; i++) {
            double angle = i * Math.PI * 2 / count;
            ringX[i] = Math.cos(angle) * radius;
            ringZ[i] = Math.sin(angle) * radius;
        }
    }

    @Override
    public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        frameBridge = bridge();
        if (frameBridge == null) return;
        updateRing();
        frameDraw = draw; frameProjection = projection;
        RenderSupport.forEachEntity(frameBridge, this);
    }

    @Override
    public void visit(Object entity) {
        GameBridge bridge = frameBridge;
        if (!bridge.isInstance(entity, ClassType.PLAYER)
                || skipSelf(thirdPerson.get(), RenderSupport.isSelf(bridge, entity), bridge.perspective())
                || Boolean.FALSE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isAlive"))
                || Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isInvisible"))
                || Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isSpectator"))
                || !bridge.entityPosition(entity, position)) return;
        double px = position[0];
        double py = position[1];
        double pz = position[2];
        float partialTicks = frameProjection.partialTicks();
        if (bridge.entityPreviousPosition(entity, previousPosition)) {
            px = previousPosition[0] + (px - previousPosition[0]) * partialTicks;
            py = previousPosition[1] + (py - previousPosition[1]) * partialTicks;
            pz = previousPosition[2] + (pz - previousPosition[2]) * partialTicks;
        }
        double yaw = number(bridge.readField(entity, ClassType.LIVING_ENTITY, "yHeadRot"));
        double oldYaw = number(bridge.readField(entity, ClassType.LIVING_ENTITY, "yHeadRotO"));
        double pitch = number(bridge.readField(entity, ClassType.ENTITY, "xRot"));
        double oldPitch = number(bridge.readField(entity, ClassType.ENTITY, "xRotO"));
        yaw = interpolateAngle(oldYaw, yaw, partialTicks);
        pitch = oldPitch + (pitch - oldPitch) * partialTicks;
        double pitchRadians = Math.toRadians(pitch) / 3.0;
        double yawRadians = Math.toRadians(yaw);
        double cosPitch = Math.cos(pitchRadians);
        double sinPitch = Math.sin(pitchRadians);
        double cosYaw = Math.cos(yawRadians);
        double sinYaw = Math.sin(yawRadians);
        double pitchOffset = pitch / 270.0;
        double baseY = py + 1.9;
        if (Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isCrouching"))) baseY -= .2;
        transformPoint(0, cachedRadius * .5, 0, cosPitch, sinPitch, cosYaw, sinYaw,
                pitchOffset, px, baseY, pz, tipPoint);
        double phase = ticks * .01 + offset.get() / 1000.0;
        for (int i = 0; i < cachedPoints; i++) {
            transformPoint(ringX[i], 0, ringZ[i], cosPitch, sinPitch, cosYaw, sinYaw,
                    pitchOffset, px, baseY, pz, ringPoint);
            transformPoint(ringX[i + 1], 0, ringZ[i + 1], cosPitch, sinPitch, cosYaw, sinYaw,
                    pitchOffset, px, baseY, pz, nextPoint);
            int tint;
            if (mode.is("Astolfo")) {
                double hue = (phase + (double) i / cachedPoints) * ASTOLFO.length;
                int index = Math.floorMod((int) Math.floor(hue), ASTOLFO.length);
                tint = RenderSupport.blend(ASTOLFO[index], ASTOLFO[(index + 1) % ASTOLFO.length],
                        (float) (hue - Math.floor(hue)));
            } else if (mode.is("Sexy")) {
                tint = ((i + (int) (phase * cachedPoints)) & 1) == 0 ? color.argb() : secondColor.argb();
            } else {
                tint = RenderSupport.blend(color.argb(), secondColor.argb(),
                        (float) ((Math.sin(phase * Math.PI * 2 + i * Math.PI * 2 / cachedPoints) + 1) * .5));
            }
            WorldGeometry.line(frameDraw, frameProjection,
                    ringPoint[0], ringPoint[1], ringPoint[2], nextPoint[0], nextPoint[1], nextPoint[2], 1f, tint);
            WorldGeometry.line(frameDraw, frameProjection,
                    tipPoint[0], tipPoint[1], tipPoint[2], ringPoint[0], ringPoint[1], ringPoint[2], 1f, tint);
        }
    }

    /**
     * “仅第三人称”时是否跳过本地玩家：人称未知（-1）也必须跳过。
     *
     * <p>26.3 的人称字段是 {@code CameraType} 枚举；修复前读到 -1，旧条件
     * {@code perspective() == 0} 为 false，第一人称下会把帽环画在镜头里，表现为横跨屏幕的线。
     */
    static boolean skipSelf(boolean onlyThirdPerson, boolean self, int perspective) {
        return onlyThirdPerson && self && perspective != 1;
    }

    /** 局部头部坐标依次应用 pitch 位移、pitch/3 旋转与头部 yaw。 */
    static void transformPoint(double x, double y, double z,
                               double cosPitch, double sinPitch, double cosYaw, double sinYaw,
                               double pitchOffset, double baseX, double baseY, double baseZ, double[] out) {
        double localZ = z + pitchOffset;
        double rotatedY = y * cosPitch - localZ * sinPitch;
        double rotatedZ = y * sinPitch + localZ * cosPitch;
        out[0] = baseX + x * cosYaw + rotatedZ * sinYaw;
        out[1] = baseY + rotatedY;
        out[2] = baseZ - x * sinYaw + rotatedZ * cosYaw;
    }

    static double interpolateAngle(double previous, double current, double partialTicks) {
        double delta = (current - previous) % 360.0;
        if (delta >= 180.0) {
            delta -= 360.0;
        } else if (delta < -180.0) {
            delta += 360.0;
        }
        return previous + delta * partialTicks;
    }

    private static double number(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
    }
}
