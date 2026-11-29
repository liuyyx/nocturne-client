package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.control.Friends;
import dev.nocturne.client.event.EntityRenderEvent;
import dev.nocturne.client.event.WorldChangeEvent;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.RenderCapabilities;
import dev.nocturne.client.render.RenderSupport;
import dev.nocturne.client.render.WorldGeometry;
import dev.nocturne.client.render.WorldOverlay;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.BooleanValue;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 实体与箱子的透视覆盖层。可查询深度原值的后端在实体入口暂时关闭深度、返回点恢复，
 * 无法查询时不改状态；包围盒剪影与描边按帧插值绘制，箱子只覆盖已加载区块中的箱子方块实体。
 */
public final class ChamsModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    private final BooleanValue players = add(new BooleanValue("Players", true));
    private final BooleanValue self = add(new BooleanValue("Self", true));
    private final BooleanValue friends = add(new BooleanValue("Friends", true));
    private final BooleanValue crystals = add(new BooleanValue("Crystals", true));
    private final BooleanValue chests = add(new BooleanValue("Chests", true));
    private final BooleanValue creatures = add(new BooleanValue("Creatures", false));
    private final BooleanValue monsters = add(new BooleanValue("Monsters", false));
    private final BooleanValue ambients = add(new BooleanValue("Ambients", false));
    private final BooleanValue others = add(new BooleanValue("Others", false));
    private final List<Box> boxes = new ArrayList<Box>();
    private final double[] position = new double[3];
    private final double[] previousPosition = new double[3];
    private final double[] entityBounds = new double[6];
    private GameBridge tickBridge;
    private int count;
    private int publishedCount;
    private final AtomicInteger generation = new AtomicInteger();
    private volatile int publishedGeneration = -1;
    private static final Object NO_DEPTH_STATE = new Object();
    private final java.util.ArrayDeque<Object> depthStates = new java.util.ArrayDeque<Object>();

    public ChamsModule() { super("Chams", Category.RENDER); }

    @Override protected void onStart() {
        listen(EntityRenderEvent.class, this::entityRender);
        listen(WorldChangeEvent.class, event -> clear());
    }

    @Override protected void onStop() { clear(); }

    private void clear() {
        restoreDepthStates();
        generation.incrementAndGet();
        count = publishedCount = 0;
        BlockEntityScan.clear();
    }

    /** 供其他模块复用实体选择规则；箱子由方块实体扫描单独处理。 */
    public boolean accept(GameBridge bridge, Object entity) {
        if (bridge == null || entity == null
                || Boolean.TRUE.equals(bridge.callMapped(entity, ClassType.ENTITY, "isSpectator"))) return false;
        if (RenderSupport.isSelf(bridge, entity)) return self.get();
        if (bridge.isInstance(entity, ClassType.END_CRYSTAL)) return crystals.get();
        switch (RenderSupport.kind(bridge, entity)) {
            case PLAYER:
                return Friends.isFriend(bridge, entity) || bridge.isAllied(bridge.player(), entity)
                        ? friends.get() : players.get();
            case ANIMAL: return creatures.get();
            case MONSTER: return monsters.get();
            case AMBIENT: return ambients.get();
            default: return others.get();
        }
    }

    @Override public void onTick() {
        int currentGeneration = generation.get();
        boolean complete = false;
        try {
            count = 0;
            tickBridge = bridge();
            if (tickBridge == null) return;
            RenderSupport.forEachEntity(tickBridge, this);
            if (chests.get()) {
                List<Object> entities = BlockEntityScan.loadedBlockEntities(tickBridge);
                for (int i = 0; i < entities.size(); i++) {
                    Object entity = entities.get(i);
                    if (!tickBridge.isInstance(entity, ClassType.CHEST_BLOCK_ENTITY)
                            && !tickBridge.isInstance(entity, ClassType.ENDER_CHEST_BLOCK_ENTITY)) continue;
                    Object pos = tickBridge.callMapped(entity, ClassType.BLOCK_ENTITY, "getBlockPos");
                    int[] xyz = tickBridge.blockCoordinates(pos);
                    if (xyz != null) addBox(xyz[0], xyz[1], xyz[2], 1, 1, 0xFF55FFFF, true);
                }
            }
            publishedCount = count;
            publishedGeneration = currentGeneration;
            complete = true;
        } finally {
            tickBridge = null;
            if (!complete && publishedGeneration == currentGeneration) publishedGeneration = -1;
        }
    }

    @Override public void visit(Object entity) {
        GameBridge bridge = tickBridge;
        // 第一人称相机位于本地实体内部；投影自身包围盒会把边线拉满屏幕。
        if (RenderSupport.isSelf(bridge, entity) && bridge.perspective() == 0) return;
        if (!accept(bridge, entity) || !bridge.entityPosition(entity, position)) return;
        if (bridge.isInstance(entity, ClassType.LIVING_ENTITY)
                && bridge.maxHealth(entity) > 0f && bridge.health(entity) <= 0f) return;
        int color = bridge.isInstance(entity, ClassType.END_CRYSTAL) ? 0xFFA078FF
                : RenderSupport.kind(bridge, entity) == RenderSupport.Kind.PLAYER ? 0xFFFFFFFF : 0xFFAAAAAA;
        Box box = addBox(position[0], position[1], position[2], bridge.entityWidth(entity),
                bridge.entityHeight(entity), color, false);
        if (!bridge.entityPreviousPosition(entity, previousPosition)) {
            previousPosition[0] = position[0];
            previousPosition[1] = position[1];
            previousPosition[2] = position[2];
        }
        box.previousX = previousPosition[0];
        box.previousY = previousPosition[1];
        box.previousZ = previousPosition[2];
        if (bridge.entityBounds(entity, entityBounds)) {
            box.minX = entityBounds[0] - position[0];
            box.minY = entityBounds[1] - position[1];
            box.minZ = entityBounds[2] - position[2];
            box.maxX = entityBounds[3] - position[0];
            box.maxY = entityBounds[4] - position[1];
            box.maxZ = entityBounds[5] - position[2];
        }
    }

    /** 实体原模型透视：只修改可读取原值的深度状态，post 与停用路径都必须恢复。 */
    void entityRender(EntityRenderEvent event) {
        if (event.post) {
            restoreDepthState(depthStates.poll());
            return;
        }
        Object state = NO_DEPTH_STATE;
        try {
            GameBridge bridge = bridge();
            if (accept(bridge, event.entity) && client() != null) {
                RenderCapabilities capabilities = client().renderCapabilities();
                Boolean enabled = capabilities == null ? null : capabilities.depthTestEnabled();
                if (enabled != null) {
                    try {
                        capabilities.depthTest(false);
                        state = enabled;
                    } catch (Throwable ignored) {
                        try {
                            capabilities.depthTest(enabled.booleanValue());
                        } catch (Throwable ignoredRestore) {
                            // 事件总线会隔离后端异常；这里不能把异常抛回游戏实体渲染。
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
            // 即使筛选失败也必须在 finally 压入哨兵，与 post 严格配对。
        } finally {
            depthStates.push(state);
        }
    }

    private void restoreDepthStates() {
        while (!depthStates.isEmpty()) {
            restoreDepthState(depthStates.pop());
        }
    }

    private void restoreDepthState(Object state) {
        if (state == null || state == NO_DEPTH_STATE || client() == null) return;
        try {
            RenderCapabilities capabilities = client().renderCapabilities();
            if (capabilities != null) capabilities.depthTest(((Boolean) state).booleanValue());
        } catch (Throwable ignored) {
            // 游戏渲染钩子不得外泄异常。
        }
    }

    private Box addBox(double x, double y, double z, double width, double height, int color, boolean corner) {
        if (count == boxes.size()) boxes.add(new Box());
        Box box = boxes.get(count++);
        box.x = box.previousX = corner ? x + width * .5 : x;
        box.y = box.previousY = y;
        box.z = box.previousZ = corner ? z + width * .5 : z;
        double radius = width * .5;
        box.minX = box.minZ = -radius;
        box.maxX = box.maxZ = radius;
        box.minY = 0;
        box.maxY = height;
        box.color = color;
        return box;
    }

    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        if (publishedGeneration != generation.get()) return;
        float partialTicks = projection.partialTicks();
        for (int i = 0; i < publishedCount; i++) {
            Box b = boxes.get(i);
            double x = b.previousX + (b.x - b.previousX) * partialTicks;
            double y = b.previousY + (b.y - b.previousY) * partialTicks;
            double z = b.previousZ + (b.z - b.previousZ) * partialTicks;
            WorldGeometry.silhouette(draw, projection, x + b.minX, y + b.minY, z + b.minZ,
                    x + b.maxX, y + b.maxY, z + b.maxZ, b.color & 0x00FFFFFF | 0x33000000);
            WorldGeometry.box(draw, projection, x + b.minX, y + b.minY, z + b.minZ,
                    x + b.maxX, y + b.maxY, z + b.maxZ, 1f, b.color);
        }
    }

    private static final class Box {
        double x, y, z, previousX, previousY, previousZ;
        double minX, minY, minZ, maxX, maxY, maxZ;
        int color;
    }
}
