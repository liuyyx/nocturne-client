package dev.nocturne.client.module.modules.render;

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
import dev.nocturne.client.value.NumberValue;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 掉落物透视：只标记铁/金/钻石/绿宝石，数量变化时才重建文本。 */
public final class ItemEspModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    /** 单帧最多绘制的掉落物数量，防止大范围刷物品时覆盖整个屏幕。 */
    private static final int MAX_ITEMS = 256;
    private final BooleanValue iron = add(new BooleanValue("Iron", true));
    private final BooleanValue gold = add(new BooleanValue("Gold", true));
    private final BooleanValue diamond = add(new BooleanValue("Diamond", true));
    private final BooleanValue emerald = add(new BooleanValue("Emerald", true));
    private final NumberValue range = add(new NumberValue("Range", 128, 8, 256, 1));
    private final Map<Object, Entry> cache = new IdentityHashMap<Object, Entry>();
    private final List<Entry> visible = new ArrayList<Entry>();
    private final double[] position = new double[3];
    private final double[] previousPosition = new double[3];
    private final double[] bounds = new double[6];
    private final double[] origin = new double[3];
    private final float[] screen = new float[4];
    private GameBridge tickBridge;
    private int epoch;

    public ItemEspModule() { super("Item ESP", Category.RENDER); }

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
        java.util.Iterator<Entry> iterator = cache.values().iterator();
        while (iterator.hasNext()) if (iterator.next().seen != epoch) iterator.remove();
    }

    @Override public void visit(Object entity) {
        GameBridge bridge = tickBridge;
        if (bridge == null || !bridge.isInstance(entity, ClassType.ITEM_ENTITY)
                || visible.size() >= MAX_ITEMS) return;
        Number age = number(bridge.readField(entity, ClassType.ENTITY, "tickCount"));
        if (age != null && age.intValue() < 3) return;
        Object stack = bridge.droppedItem(entity);
        if (stack == null || bridge.isEmptyStack(stack)) return;
        Kind kind = classify(bridge.itemDescription(stack));
        if (kind == null || !enabled(kind)) return;
        int count = bridge.itemCount(stack);
        if (count <= 0) return;
        if (!bridge.entityPosition(entity, position)) return;
        double dx = position[0] - origin[0], dy = position[1] - origin[1], dz = position[2] - origin[2];
        if (dx * dx + dy * dy + dz * dz > range.get() * range.get()) return;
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
        entry.kind = kind;
        entry.x = position[0]; entry.y = position[1]; entry.z = position[2];
        entry.previousX = previousPosition[0];
        entry.previousY = previousPosition[1];
        entry.previousZ = previousPosition[2];
        if (entry.count != count) {
            entry.count = count;
            entry.text = Integer.toString(count);
        }
        if (bridge.entityBounds(entity, bounds)) {
            entry.minX = bounds[0] - position[0]; entry.minY = bounds[1] - position[1];
            entry.minZ = bounds[2] - position[2]; entry.maxX = bounds[3] - position[0];
            entry.maxY = bounds[4] - position[1]; entry.maxZ = bounds[5] - position[2];
        } else {
            entry.minX = entry.minZ = -.18;
            entry.maxX = entry.maxZ = .18;
            entry.minY = 0;
            entry.maxY = .35;
        }
        entry.seen = epoch;
        visible.add(entry);
    }

    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        float partial = projection.partialTicks();
        for (int i = 0; i < visible.size(); i++) {
            Entry entry = visible.get(i);
            double x = entry.previousX + (entry.x - entry.previousX) * partial;
            double y = entry.previousY + (entry.y - entry.previousY) * partial;
            double z = entry.previousZ + (entry.z - entry.previousZ) * partial;
            if (!projection.projectBounds(x + entry.minX, y + entry.minY, z + entry.minZ,
                    x + entry.maxX, y + entry.maxY, z + entry.maxZ, screen)) {
                continue;
            }
            float left = screen[0], top = screen[1], right = screen[2], bottom = screen[3];
            float width = right - left, height = bottom - top;
            float cx = (left + right) * .5f, cy = (top + bottom) * .5f;
            float min = 6f;
            if (width < min) { left = cx - min * .5f; width = min; }
            if (height < min) { top = cy - min * .5f; height = min; }
            int color = color(entry.kind);
            draw.outline(left, top, width, height, 1.5f, color);
            draw.text(entry.text, cx - draw.textWidth(entry.text, 9f) * .5f,
                    top - draw.textHeight(9f) - 1f, 9f, color);
        }
    }

    private boolean enabled(Kind kind) {
        switch (kind) {
            case IRON: return iron.get();
            case GOLD: return gold.get();
            case DIAMOND: return diamond.get();
            case EMERALD: return emerald.get();
            default: return false;
        }
    }

    private static int color(Kind kind) {
        switch (kind) {
            case IRON: return 0xFFE8E8E8;
            case GOLD: return 0xFFFFC83D;
            case DIAMOND: return 0xFF3FE8E3;
            case EMERALD: return 0xFF37F06A;
            default: return 0xFFFFFFFF;
        }
    }

    /** 只接受精确物品 id 后缀，避免把钻石块/绿宝石块误判成掉落宝石。 */
    static Kind classify(String description) {
        if (description == null) return null;
        String value = description.toLowerCase(Locale.ROOT);
        if (matches(value, "iron_ingot")) return Kind.IRON;
        if (matches(value, "gold_ingot")) return Kind.GOLD;
        if (matches(value, "diamond")) return Kind.DIAMOND;
        if (matches(value, "emerald")) return Kind.EMERALD;
        return null;
    }

    private static boolean matches(String description, String id) {
        return description.equals(id) || description.endsWith(":" + id)
                || description.endsWith("." + id);
    }

    private static Number number(Object value) {
        return value instanceof Number ? (Number) value : null;
    }

    enum Kind { IRON, GOLD, DIAMOND, EMERALD }

    private static final class Entry {
        private Kind kind;
        private double x, y, z, previousX, previousY, previousZ;
        private double minX, minY, minZ, maxX, maxY, maxZ;
        private int count;
        private String text = "";
        private int seen;
    }
}
