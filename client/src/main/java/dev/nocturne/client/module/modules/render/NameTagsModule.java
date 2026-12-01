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

/**
 * 玩家名牌覆盖层；名称、血量或状态变化时才更新文字，绘制期复用投影点。
 * 上游降级：删除图标字体、模糊与投影阴影；原版名牌不被隐藏，标签上移避免重叠。
 */
public final class NameTagsModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    private final NumberValue range = add(new NumberValue("Range", 128, 8, 256, 1));
    private final NumberValue scale = add(new NumberValue("Scale", .75, .4, 1.4, .05));
    private final NumberValue heightOffset = add(new NumberValue("Height Offset", .5, 0, 1.5, .05));
    private final BooleanValue showSelf = add(new BooleanValue("Show Self", false));
    private final BooleanValue friendStatus = add(new BooleanValue("Friend Status", true));
    private final BooleanValue teamStatus = add(new BooleanValue("Team Status", true));
    private final BooleanValue showHealth = add(new BooleanValue("Show Health", true));
    private final BooleanValue showPing = add(new BooleanValue("Show Ping", false));
    private final BooleanValue outline = add(new BooleanValue("Outline", true));
    private final ColorValue nameColor = add(new ColorValue("Name Color", 0xF5F7F9FC));
    private final ColorValue friendColor = add(new ColorValue("Friend Color", 0xF569E5A6));
    private final ColorValue teamColor = add(new ColorValue("Team Color", 0xF574D296));
    private final ColorValue healthColor = add(new ColorValue("Health Color", 0xF5D7DCE4));
    private final ColorValue backgroundColor = add(new ColorValue("Background Color", 0xA50D1014));
    private final ColorValue outlineColor = add(new ColorValue("Outline Color", 0x1CFFFFFF));
    private final Map<Object, Tag> cache = new IdentityHashMap<Object, Tag>();
    private final List<Tag> visible = new ArrayList<Tag>();
    /** 远的先画、近的后画，避免远处名牌盖住近处。 */
    private static final java.util.Comparator<Tag> FAR_TO_NEAR = new java.util.Comparator<Tag>() {
        @Override public int compare(Tag first, Tag second) {
            return Double.compare(second.distanceSq, first.distanceSq);
        }
    };
    private final double[] selfPosition = new double[3];
    private final double[] position = new double[3];
    private final double[] previousPosition = new double[3];
    private final WorldProjection.ScreenPoint point = new WorldProjection.ScreenPoint();
    private GameBridge tickBridge;
    private int epoch;

    public NameTagsModule() { super("Name Tags", Category.RENDER); }

    @Override
    protected void onStart() { listen(WorldChangeEvent.class, event -> clear()); }

    @Override
    protected void onStop() { clear(); }

    private void clear() { cache.clear(); visible.clear(); }

    @Override
    public void onTick() {
        visible.clear();
        tickBridge = bridge();
        if (tickBridge == null || !tickBridge.entityPosition(tickBridge.player(), selfPosition)) return;
        epoch++;
        RenderSupport.forEachEntity(tickBridge, this);
        java.util.Iterator<Tag> iterator = cache.values().iterator();
        while (iterator.hasNext()) if (iterator.next().seen != epoch) iterator.remove();
        java.util.Collections.sort(visible, FAR_TO_NEAR);
    }

    @Override
    public void visit(Object entity) {
        GameBridge bridge = tickBridge;
        boolean self = RenderSupport.isSelf(bridge, entity);
        if (!bridge.isInstance(entity, ClassType.PLAYER)
                || (self && (!showSelf.get() || bridge.perspective() == 0))
                || Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isSpectator"))
                || !bridge.entityPosition(entity, position)) return;
        float maximum = bridge.maxHealth(entity);
        float currentHealth = bridge.health(entity);
        if (!Float.isFinite(currentHealth)) currentHealth = 0f;
        if (Float.isFinite(maximum) && maximum > 0f && currentHealth <= 0f) return;
        double dx = position[0] - selfPosition[0], dy = position[1] - selfPosition[1];
        double dz = position[2] - selfPosition[2];
        double distanceSq = dx * dx + dy * dy + dz * dz;
        if (distanceSq > range.get() * range.get()) return;
        if (!bridge.entityPreviousPosition(entity, previousPosition)) {
            previousPosition[0] = position[0];
            previousPosition[1] = position[1];
            previousPosition[2] = position[2];
        }
        Tag tag = cache.get(entity);
        if (tag == null) {
            tag = new Tag();
            cache.put(entity, tag);
        }
        String name = bridge.entityName(entity);
        boolean friend = friendStatus.get() && Friends.isFriend(bridge, entity);
        boolean team = teamStatus.get() && bridge.isAllied(bridge.player(), entity);
        int flags = (friend ? 1 : 0) | (team ? 2 : 0) | (showHealth.get() ? 4 : 0);
        Object absorptionValue = bridge.callMapped(entity, ClassType.LIVING_ENTITY, "getAbsorptionAmount");
        float absorption = absorptionValue instanceof Number
                ? ((Number) absorptionValue).floatValue() : 0f;
        if (!Float.isFinite(absorption) || absorption < 0f) absorption = 0f;
        int health = Math.round((currentHealth + absorption) * 10f);
        int ping = showPing.get() ? bridge.playerPing(bridge.entityUuid(entity)) : -1;
        if (ping != tag.ping) {
            tag.ping = ping;
            tag.pingText = ping >= 0 ? " " + ping + "ms" : "";
        }
        if (!name.equals(tag.sourceName) || flags != tag.flags) {
            tag.sourceName = name;
            tag.flags = flags;
            tag.name = name + (friend ? " [F]" : "") + (team ? " [T]" : "");
            tag.health = Integer.MIN_VALUE;
        }
        if (tag.health != health) {
            tag.health = health;
            tag.healthText = showHealth.get() ? " ❤ " + (health < 0 ? "-" : "")
                    + Math.abs(health) / 10 + "." + Math.abs(health % 10) : "";
        }
        tag.x = position[0]; tag.y = position[1]; tag.z = position[2];
        tag.previousX = previousPosition[0];
        tag.previousY = previousPosition[1];
        tag.previousZ = previousPosition[2];
        tag.height = bridge.entityHeight(entity);
        tag.distanceSq = distanceSq;
        tag.seen = epoch;
        visible.add(tag);
    }

    @Override
    public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        float partialTicks = projection.partialTicks();
        for (int i = 0; i < visible.size(); i++) {
            Tag tag = visible.get(i);
            double x = tag.previousX + (tag.x - tag.previousX) * partialTicks;
            double y = tag.previousY + (tag.y - tag.previousY) * partialTicks;
            double z = tag.previousZ + (tag.z - tag.previousZ) * partialTicks;
            projection.project(x, y + tag.height + heightOffset.get() + .35, z, point);
            // project 会把近平面附近的点钳到最多两倍视口；单点名牌不能因此钉在屏幕边缘。
            if (!point.visible || point.x <= 0f || point.y <= 0f
                    || point.x >= draw.width() || point.y >= draw.height()) continue;
            float perspectiveScale = projection.perspectiveScale(point.depth);
            if (!Float.isFinite(perspectiveScale) || perspectiveScale <= 0f) continue;
            float size = Math.max(2f, Math.min(24f, 8f * scale.asFloat() * perspectiveScale));
            float nameWidth = draw.textWidth(tag.name, size);
            float pingWidth = draw.textWidth(tag.pingText, size);
            float width = nameWidth + pingWidth + draw.textWidth(tag.healthText, size) + 6f;
            float height = draw.textHeight(size) + 4f;
            float left = point.x - width * .5f, top = point.y - height;
            if (left + width < 0f || top + height < 0f
                    || left > draw.width() || top > draw.height()) continue;
            // 近距离/贴边时把整块名牌夹进视口，避免只露出半行文字。
            left = clampToViewport(left, width, draw.width());
            top = clampToViewport(top, height, draw.height());
            draw.roundedRect(left, top, width, height, 2f, backgroundColor.argb());
            if (outline.get()) draw.outline(left, top, width, height, 1f, outlineColor.argb());
            int color = (tag.flags & 1) != 0 ? friendColor.argb()
                    : (tag.flags & 2) != 0 ? teamColor.argb() : nameColor.argb();
            draw.text(tag.name, left + 3f, top + 2f, size, color);
            if (!tag.pingText.isEmpty()) {
                draw.text(tag.pingText, left + 3f + nameWidth, top + 2f, size, nameColor.argb());
            }
            draw.text(tag.healthText, left + 3f + nameWidth + pingWidth, top + 2f, size, healthColor.argb());
        }
    }

    /** 把标签起点夹进视口；标签比视口还宽/高时从 0 开始。 */
    static float clampToViewport(float value, float extent, float limit) {
        return Math.max(0f, Math.min(value, Math.max(0f, limit - extent)));
    }

    private static final class Tag {
        private String sourceName = "";
        private String name = "";
        private String healthText = "";
        private String pingText = "";
        private int ping = Integer.MIN_VALUE;
        private double x, y, z, previousX, previousY, previousZ, height, distanceSq;
        private int flags = -1;
        private int seen;
        private int health = Integer.MIN_VALUE;
    }
}
