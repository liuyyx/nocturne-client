package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.control.Friends;
import dev.nocturne.client.event.WorldChangeEvent;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.RenderSupport;
import dev.nocturne.client.render.WorldOverlay;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.BooleanValue;
import dev.nocturne.client.value.ColorValue;
import dev.nocturne.client.value.NumberValue;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** 玩家追踪线：从屏幕中心指向玩家眼睛，位置按 tick 快照插值。 */
public final class TracersModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    private final BooleanValue players = add(new BooleanValue("Players", true));
    private final BooleanValue friends = add(new BooleanValue("Friends", true));
    private final BooleanValue invisible = add(new BooleanValue("Show Invisible", false));
    private final BooleanValue rainbow = add(new BooleanValue("Rainbow", false));
    private final NumberValue range = add(new NumberValue("Range", 256, 8, 512, 1));
    private final NumberValue lineWidth = add(new NumberValue("Line Width", 1.5, .5, 5, .5));
    private final ColorValue color = add(new ColorValue("Color", 0xF5FFFFFF));
    private final ColorValue friendColor = add(new ColorValue("Friend Color", 0xF530FF00));
    private final Map<Object, Line> cache = new IdentityHashMap<Object, Line>();
    private final List<Line> visible = new ArrayList<Line>();
    private final double[] position = new double[3];
    private final double[] previousPosition = new double[3];
    private final double[] origin = new double[3];
    private final WorldProjection.ScreenPoint point = new WorldProjection.ScreenPoint();
    private GameBridge tickBridge;
    private int epoch;

    public TracersModule() { super("Tracers", Category.RENDER); }

    @Override protected void onStart() { listen(WorldChangeEvent.class, event -> clear()); }
    @Override protected void onStop() { clear(); }

    private void clear() {
        cache.clear();
        visible.clear();
        tickBridge = null;
    }

    @Override public void onTick() {
        visible.clear();
        tickBridge = bridge();
        if (tickBridge == null || tickBridge.world() == null || tickBridge.player() == null
                || !tickBridge.entityPosition(tickBridge.player(), origin)) {
            return;
        }
        epoch++;
        RenderSupport.forEachEntity(tickBridge, this);
        java.util.Iterator<Line> iterator = cache.values().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().seen != epoch) iterator.remove();
        }
    }

    @Override public void visit(Object entity) {
        GameBridge bridge = tickBridge;
        if (bridge == null || RenderSupport.isSelf(bridge, entity)
                || !bridge.isInstance(entity, ClassType.PLAYER)
                || Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isSpectator"))
                || (!invisible.get()
                && Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isInvisible")))) {
            return;
        }
        float maximum = bridge.maxHealth(entity);
        if (maximum > 0f && bridge.health(entity) <= 0f) return;
        boolean friend = Friends.isFriend(bridge, entity);
        if (friend && !friends.get()) return;
        if (!friend && !players.get()) return;
        if (!bridge.entityPosition(entity, position)) return;
        double dx = position[0] - origin[0];
        double dy = position[1] - origin[1];
        double dz = position[2] - origin[2];
        if (dx * dx + dy * dy + dz * dz > range.get() * range.get()) return;
        if (!bridge.entityPreviousPosition(entity, previousPosition)) {
            previousPosition[0] = position[0];
            previousPosition[1] = position[1];
            previousPosition[2] = position[2];
        }
        Line line = cache.get(entity);
        if (line == null) {
            line = new Line();
            cache.put(entity, line);
        }
        line.x = position[0];
        line.y = position[1];
        line.z = position[2];
        line.previousX = previousPosition[0];
        line.previousY = previousPosition[1];
        line.previousZ = previousPosition[2];
        line.eye = bridge.entityEyeHeight(entity);
        line.friend = friend;
        line.seen = epoch;
        visible.add(line);
    }

    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        if (visible.isEmpty()) return;
        float partial = projection.partialTicks();
        float startX = draw.width() * .5f, startY = draw.height() * .5f;
        float width = lineWidth.asFloat();
        float hue = (System.nanoTime() / 1_000_000_000f * .35f) % 1f;
        for (int i = 0; i < visible.size(); i++) {
            Line line = visible.get(i);
            double x = line.previousX + (line.x - line.previousX) * partial;
            double y = line.previousY + (line.y - line.previousY) * partial + line.eye - .4;
            double z = line.previousZ + (line.z - line.previousZ) * partial;
            projection.project(x, y, z, point);
            if (!point.visible || !Float.isFinite(point.x) || !Float.isFinite(point.y)
                    || point.x < 0f || point.y < 0f
                    || point.x > draw.width() || point.y > draw.height()) {
                continue;
            }
            int tint = rainbow.get()
                    ? RenderSupport.hsv((color.argb() >>> 24) & 255, hue, .8f, 1f)
                    : line.friend ? friendColor.argb() : color.argb();
            draw.line(startX, startY, point.x, point.y, width, tint);
        }
    }

    private static final class Line {
        private double x, y, z, previousX, previousY, previousZ, eye;
        private boolean friend;
        private int seen;
    }
}
