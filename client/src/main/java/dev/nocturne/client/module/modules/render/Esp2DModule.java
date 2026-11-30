package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.control.Friends;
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

/** Epsilon 八角投影实体框与血条；不依赖实体绘制替换或 GL，逐实体复用投影点。 */
public final class Esp2DModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    private final BooleanValue players = add(new BooleanValue("Players", true));
    private final BooleanValue friends = add(new BooleanValue("Friends", true));
    private final BooleanValue creatures = add(new BooleanValue("Creatures", false));
    private final BooleanValue monsters = add(new BooleanValue("Monsters", false));
    private final BooleanValue ambients = add(new BooleanValue("Ambients", false));
    private final BooleanValue others = add(new BooleanValue("Others", false));
    private final BooleanValue renderHealth = add(new BooleanValue("Render Health", true));
    private final NumberValue healthWidth = add(new NumberValue("Health Bar Width", 2, .5, 6, .5));
    private final BooleanValue healthOutline = add(new BooleanValue("Health Bar Outline", true));
    private final NumberValue healthOutlineWidth = add(new NumberValue("Health Bar Outline Width", 1, .5, 3, .5));
    private final BooleanValue renderBox = add(new BooleanValue("Render Box", true));
    private final BooleanValue boxOutline = add(new BooleanValue("Box Outline", true));
    private final ColorValue playersColor = add(new ColorValue("Players Color", 0xFFFF9200));
    private final ColorValue friendsColor = add(new ColorValue("Friends Color", 0xFF30FF00));
    private final ColorValue creaturesColor = add(new ColorValue("Creatures Color", 0xFFA0A4A6));
    private final ColorValue monstersColor = add(new ColorValue("Monsters Color", 0xFFFF0000));
    private final ColorValue ambientsColor = add(new ColorValue("Ambients Color", 0xFF7B00FF));
    private final ColorValue othersColor = add(new ColorValue("Others Color", 0xFFFF0062));
    private final ColorValue healthColor = add(new ColorValue("Health Color", 0xFF2FFF00));
    private final NumberValue range = add(new NumberValue("Max Distance", 128, 8, 512, 1));
    private final double[] position = new double[3];
    private final double[] previousPosition = new double[3];
    private final double[] origin = new double[3];
    private final double[] entityBounds = new double[6];
    private final float[] screenBounds = new float[4];
    private final java.util.Map<Object, Entry> cache = new java.util.IdentityHashMap<Object, Entry>();
    private final java.util.List<Entry> visible = new java.util.ArrayList<Entry>();
    private GameBridge tickBridge;
    private int epoch;

    public Esp2DModule() {
        super("ESP 2D", Category.RENDER);
    }

    @Override
    protected void onStart() {
        listen(dev.nocturne.client.event.WorldChangeEvent.class, event -> clear());
    }

    @Override
    protected void onStop() { clear(); }

    private void clear() { cache.clear(); visible.clear(); }

    @Override
    public void onTick() {
        visible.clear();
        tickBridge = bridge();
        if (tickBridge == null || tickBridge.player() == null
                || !tickBridge.entityPosition(tickBridge.player(), origin)) return;
        epoch++;
        RenderSupport.forEachEntity(tickBridge, this);
        java.util.Iterator<Entry> iterator = cache.values().iterator();
        while (iterator.hasNext()) if (iterator.next().seen != epoch) iterator.remove();
    }

    @Override
    public void visit(Object entity) {
        GameBridge bridge = tickBridge;
        if (RenderSupport.isSelf(bridge, entity)
                || !bridge.isInstance(entity, ClassType.LIVING_ENTITY)
                || Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isSpectator"))) return;
        float maximum = bridge.maxHealth(entity);
        if (!Float.isFinite(maximum) || maximum < 0f) maximum = 0f;
        float health = bridge.health(entity);
        if (!Float.isFinite(health)) health = 0f;
        if (maximum > 0f && health <= 0f) return;
        long selected = color(bridge, entity);
        if (selected < 0 || !bridge.entityPosition(entity, position)) return;
        double dx = position[0] - origin[0], dy = position[1] - origin[1], dz = position[2] - origin[2];
        double max = range.get();
        if (dx * dx + dy * dy + dz * dz > max * max) return;
        if (!bridge.entityPreviousPosition(entity, previousPosition)) {
            previousPosition[0] = position[0];
            previousPosition[1] = position[1];
            previousPosition[2] = position[2];
        }
        Entry entry = cache.get(entity);
        if (entry == null) {
            entry = new Entry();
            cache.put(entity, entry);
        }
        entry.x = position[0]; entry.y = position[1]; entry.z = position[2];
        entry.previousX = previousPosition[0];
        entry.previousY = previousPosition[1];
        entry.previousZ = previousPosition[2];
        if (bridge.entityBounds(entity, entityBounds)) {
            entry.minX = entityBounds[0] - position[0];
            entry.minY = entityBounds[1] - position[1];
            entry.minZ = entityBounds[2] - position[2];
            entry.maxX = entityBounds[3] - position[0];
            entry.maxY = entityBounds[4] - position[1];
            entry.maxZ = entityBounds[5] - position[2];
        } else {
            double radius = bridge.entityWidth(entity) * .5;
            entry.minX = -radius; entry.maxX = radius;
            entry.minY = 0; entry.maxY = bridge.entityHeight(entity);
            entry.minZ = -radius; entry.maxZ = radius;
        }
        entry.color = (int) selected;
        entry.healthRatio = -1f;
        if (renderHealth.get()) {
            Object absorptionValue = bridge.callMapped(entity, ClassType.LIVING_ENTITY, "getAbsorptionAmount");
            float absorption = absorptionValue instanceof Number
                    ? ((Number) absorptionValue).floatValue() : 0f;
            if (!Float.isFinite(absorption) || absorption < 0f) absorption = 0f;
            entry.healthRatio = HealthModule.healthRatio(health, maximum, absorption);
        }
        entry.seen = epoch;
        visible.add(entry);
    }

    @Override
    public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        float partialTicks = projection.partialTicks();
        for (int index = 0; index < visible.size(); index++) {
            Entry entry = visible.get(index);
            double x = entry.previousX + (entry.x - entry.previousX) * partialTicks;
            double y = entry.previousY + (entry.y - entry.previousY) * partialTicks;
            double z = entry.previousZ + (entry.z - entry.previousZ) * partialTicks;
            if (!projection.projectBounds(x + entry.minX, y + entry.minY, z + entry.minZ,
                    x + entry.maxX, y + entry.maxY, z + entry.maxZ, screenBounds)) continue;
            float left = screenBounds[0], top = screenBounds[1];
            float right = screenBounds[2], bottom = screenBounds[3];
            float width = right - left, screenHeight = bottom - top;
            // 远处 AABB 可能被透视压到亚像素宽；给框一个可辨认的最小尺寸，健康条仍按同一底边绘制。
            if (width < 4f) {
                float center = (left + right) * .5f;
                left = center - 2f;
                width = 4f;
            }
            if (screenHeight < 4f) {
                float center = (top + bottom) * .5f;
                top = center - 2f;
                screenHeight = 4f;
                bottom = top + screenHeight;
            }
            if (renderBox.get()) {
                if (boxOutline.get()) draw.outline(left, top, width, screenHeight, 3.2f, 0xFF000000);
                draw.outline(left, top, width, screenHeight, 1.2f, entry.color);
            }
            if (entry.healthRatio < 0f) continue;
            float distanceScale = screenHeight / 45f;
            float barWidth = healthWidth.asFloat() * distanceScale;
            float gap = 3f * distanceScale;
            float outline = healthOutline.get() ? healthOutlineWidth.asFloat() * distanceScale : 0f;
            float barX = left - gap - outline - barWidth;
            if (healthOutline.get()) {
                draw.rect(barX - outline, top - outline, barWidth + outline * 2,
                        screenHeight + outline * 2, 0xFF000000);
            } else {
                draw.rect(barX, top, barWidth, screenHeight, 0xFF000000);
            }
            float fillY = bottom - screenHeight * entry.healthRatio;
            draw.rect(barX, fillY, barWidth, bottom - fillY, healthColor.argb());
        }
    }

    /** 负值表示该类别被关闭；非负值保留完整无符号 ARGB，包括全透明颜色。 */
    private long color(GameBridge bridge, Object entity) {
        RenderSupport.Kind kind = RenderSupport.kind(bridge, entity);
        if (kind == RenderSupport.Kind.PLAYER && Friends.isFriend(bridge, entity)) {
            return friends.get() ? friendsColor.argb() & 0xFFFFFFFFL : -1L;
        }
        switch (kind) {
            case PLAYER: return players.get() ? playersColor.argb() & 0xFFFFFFFFL : -1L;
            case MONSTER: return monsters.get() ? monstersColor.argb() & 0xFFFFFFFFL : -1L;
            case ANIMAL: return creatures.get() ? creaturesColor.argb() & 0xFFFFFFFFL : -1L;
            case AMBIENT: return ambients.get() ? ambientsColor.argb() & 0xFFFFFFFFL : -1L;
            default: return others.get() ? othersColor.argb() & 0xFFFFFFFFL : -1L;
        }
    }

    private static final class Entry {
        private double x, y, z, previousX, previousY, previousZ;
        private double minX, minY, minZ, maxX, maxY, maxZ;
        private float healthRatio;
        private int color, seen;
    }
}
