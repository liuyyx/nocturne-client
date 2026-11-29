package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.event.WorldChangeEvent;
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
import dev.nocturne.client.value.ModeValue;
import dev.nocturne.client.value.NumberValue;

import java.util.UUID;

/**
 * 玩家离地后扩散的 5/6 秒圆环；上游贴图四边形降级成两层 48 段圆环与四段双色弧。
 * 动画使用构造期建立的 256 个槽，拥挤场景覆盖最旧槽，不逐帧创建粒子对象。
 */
public final class JumpCircleModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    private final ModeValue mode = add(new ModeValue("Mode", "Default", "Default", "Portal"));
    private final BooleanValue easeOut = add(new BooleanValue("Ease Out", true));
    private final NumberValue rotateSpeed = add(new NumberValue("Rotate Speed", 2, .5, 5, .1));
    private final NumberValue circleScale = add(new NumberValue("Circle Scale", 1, .5, 5, .1));
    private final BooleanValue onlySelf = add(new BooleanValue("Only Self", false));
    private final JumpTracker tracker = new JumpTracker();
    private final Ring[] rings = new Ring[256];
    private final double[] position = new double[3];
    private GameBridge tickBridge;
    private int nextRing;
    private int tick;

    public JumpCircleModule() {
        super("Jump Circle", Category.RENDER);
        for (int i = 0; i < rings.length; i++) rings[i] = new Ring();
    }

    @Override
    protected void onStart() { listen(WorldChangeEvent.class, event -> clear()); }

    @Override
    protected void onStop() { clear(); }

    private void clear() {
        tracker.clear();
        for (int i = 0; i < rings.length; i++) rings[i].born = 0L;
        nextRing = 0;
        tick = 0;
    }

    @Override
    public void onTick() {
        tickBridge = bridge();
        if (tickBridge == null) return;
        tick++;
        RenderSupport.forEachEntity(tickBridge, this);
        tracker.prune(tick);
    }

    @Override
    public void visit(Object entity) {
        GameBridge bridge = tickBridge;
        if (!bridge.isInstance(entity, ClassType.PLAYER)
                || (onlySelf.get() && !RenderSupport.isSelf(bridge, entity))
                || Boolean.FALSE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isAlive"))) return;
        UUID uuid = bridge.entityUuid(entity);
        Object value = bridge.readField(entity, ClassType.ENTITY, "onGround");
        if (uuid == null || !(value instanceof Boolean)) return;
        boolean current = (Boolean) value;
        boolean positionAvailable = bridge.entityPosition(entity, position);
        JumpTracker.GroundState jump = tracker.observe(uuid, current, positionAvailable,
                position[0], position[1], position[2], tick);
        if (jump == null) return;
        Ring ring = rings[nextRing];
        nextRing = (nextRing + 1) % rings.length;
        ring.x = jump.x();
        ring.y = jump.y();
        ring.z = jump.z();
        ring.born = System.nanoTime();
        ring.phase = (uuid.hashCode() & 255) / 255.0;
    }

    @Override
    public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        long now = System.nanoTime();
        boolean easing = easeOut.get();
        double lifetime = easing ? 5.0 : 6.0;
        double scale = circleScale.get();
        double rotation = rotateSpeed.get();
        int first = mode.is("Portal") ? 0xFF9D55FF : 0xFF56E8FF;
        int second = mode.is("Portal") ? 0xFFFF7ED7 : 0xFFF2FFFF;
        for (int i = 0; i < rings.length; i++) {
            Ring ring = rings[i];
            if (ring.born == 0L) continue;
            double seconds = (now - ring.born) / 1_000_000_000.0;
            double progress = seconds / lifetime;
            if (progress >= 1) { ring.born = 0L; continue; }
            double sizeProgress = Math.min(1.0, seconds * (easing ? 2.0 : 1.0) / 5.0);
            double expansion = 1 - Math.pow(1 - sizeProgress, 4);
            double radius = scale * (.15 + expansion * 1.85);
            double opacity = Math.max(0.0, 1.0 - seconds / 6.0);
            for (int layer = 0; layer < 2; layer++) {
                double phase = (seconds * rotation + ring.phase) * (layer == 0 ? 1 : -1);
                double layerRadius = radius * (layer == 0 ? 1 : .82);
                for (int segment = 0; segment < 48; segment++) {
                    double angle = segment * Math.PI * 2 / 48 + phase;
                    double next = (segment + 1) * Math.PI * 2 / 48 + phase;
                    float mix = (float) ((Math.sin((segment / 12) * Math.PI * .5 + phase) + 1) * .5);
                    int color = RenderSupport.withAlpha(RenderSupport.blend(first, second, mix),
                            (float) (opacity * (layer == 0 ? 1 : .65)));
                    WorldGeometry.line(draw, projection,
                            ring.x + Math.cos(angle) * layerRadius, ring.y, ring.z + Math.sin(angle) * layerRadius,
                            ring.x + Math.cos(next) * layerRadius, ring.y, ring.z + Math.sin(next) * layerRadius,
                            2f, color);
                }
            }
        }
    }

    private static final class Ring {
        private double x, y, z, phase;
        private long born;
    }
}
