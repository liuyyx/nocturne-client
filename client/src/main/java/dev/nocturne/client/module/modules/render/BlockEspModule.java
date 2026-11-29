package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.action.PlayerState;
import dev.nocturne.client.event.WorldChangeEvent;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.WorldGeometry;
import dev.nocturne.client.render.WorldOverlay;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.ColorValue;
import dev.nocturne.client.value.MultiBoolValue;
import dev.nocturne.client.value.NumberValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;

/**
 * Epsilon Block ESP：主 tick 扫描已加载区块中的容器方块实体，绘制低透明填充与十二边描边。
 *
 * <p>上游降级：{@code Illegals} 删除，因为本模块只扫描方块实体，无法用该数据源发现命令方块、
 * 屏障等没有方块实体的目标；{@code Blur} 与 {@code Blur Strength} 删除，因为覆盖层没有模糊通道，
 * 保留它们只会形成无效设置。
 */
public final class BlockEspModule extends GameModule implements WorldOverlay {
    private static final String CHEST = "Chest";
    private static final String TRAPPED_CHEST = "Trapped Chest";
    private static final String COPPER_CHEST = "Copper Chest";
    private static final String ENDER_CHEST = "Ender Chest";
    private static final String BARREL = "Barrel";
    private static final String SHULKER_BOX = "Shulker Box";
    private static final String DYED_SHULKER_BOX = "Dyed Shulker Box";
    private static final long SCAN_INTERVAL_NANOS = 1_000_000_000L;
    private static final int MAX_BOXES = 4096;

    private final MultiBoolValue blockList = add(new MultiBoolValue("Block List",
            Arrays.asList(CHEST, TRAPPED_CHEST, COPPER_CHEST, ENDER_CHEST, BARREL,
                    SHULKER_BOX, DYED_SHULKER_BOX),
            Arrays.asList(CHEST, TRAPPED_CHEST, ENDER_CHEST, BARREL,
                    SHULKER_BOX, DYED_SHULKER_BOX)));
    private final NumberValue range = add(new NumberValue("Range", 64, 1, 128, 1));
    private final ColorValue sideColor = add(new ColorValue("Side Color", 0x1EA0D2FF));
    private final ColorValue lineColor = add(new ColorValue("Line Color", 0xB4A0D2FF));

    /** 不可变世界坐标边界快照；绘制线程只读，不在绘制期访问游戏对象。 */
    private volatile List<double[]> boxes = Collections.emptyList();
    private long lastScanNanos;
    private boolean limitLogged;
    private volatile double playerX;
    private volatile double playerY;
    private volatile double playerZ;
    private volatile boolean playerPresent;

    public BlockEspModule() {
        super("Block ESP", Category.RENDER);
    }

    @Override
    protected void onStart() {
        clear();
        listen(WorldChangeEvent.class, event -> clear());
    }

    @Override
    protected void onStop() {
        clear();
    }

    private void clear() {
        boxes = Collections.emptyList();
        lastScanNanos = 0L;
        playerPresent = false;
        limitLogged = false;
        BlockEntityScan.clear();
    }

    @Override
    public void onTick() {
        PlayerState player = state();
        playerPresent = player.present();
        if (!player.present()) {
            boxes = Collections.emptyList();
            return;
        }
        playerX = player.x();
        playerY = player.y();
        playerZ = player.z();

        long now = System.nanoTime();
        long elapsed = now - lastScanNanos;
        if (lastScanNanos != 0L && elapsed >= 0L && elapsed < SCAN_INTERVAL_NANOS) {
            return;
        }
        lastScanNanos = now;

        GameBridge bridge = bridge();
        if (bridge == null) {
            boxes = Collections.emptyList();
            return;
        }
        Object world = bridge.world();
        List<Object> blockEntities = BlockEntityScan.loadedBlockEntities(bridge);
        List<double[]> found = new ArrayList<double[]>();
        Set<Long> processedChests = new HashSet<Long>();
        double maximumDistance = range.get();
        double maximumDistanceSquared = maximumDistance * maximumDistance;
        for (int i = 0; i < blockEntities.size(); i++) {
            Object blockEntity = blockEntities.get(i);
            int family = family(bridge, blockEntity);
            if (family == 0) {
                continue;
            }
            Object blockPos = bridge.callMapped(blockEntity, ClassType.BLOCK_ENTITY, "getBlockPos");
            int[] coordinates = bridge.blockCoordinates(blockPos);
            if (coordinates == null || family == 1 && processedChests.contains(positionKey(coordinates))) {
                continue;
            }
            double dx = coordinates[0] + 0.5 - player.x();
            double dy = coordinates[1] + 0.5 - player.y();
            double dz = coordinates[2] + 0.5 - player.z();
            if (dx * dx + dy * dy + dz * dz > maximumDistanceSquared) {
                continue;
            }
            Object state = bridge.blockStateAt(world, coordinates[0], coordinates[1], coordinates[2]);
            String description = bridge.blockDescription(state).toLowerCase(Locale.ROOT);
            if (!selected(family, description)) {
                continue;
            }
            double[] bounds = shapeBounds(bridge, world, blockPos, coordinates, state);
            if (family == 1) {
                mergeConnectedChest(bridge, world, blockPos, coordinates, state, bounds, processedChests);
            }
            found.add(bounds);
        }
        if (found.size() > MAX_BOXES) {
            final double px = player.x();
            final double py = player.y();
            final double pz = player.z();
            found.sort((left, right) -> Double.compare(distanceSquared(left, px, py, pz),
                    distanceSquared(right, px, py, pz)));
            found.subList(MAX_BOXES, found.size()).clear();
            if (!limitLogged) {
                limitLogged = true;
                System.out.println("[nocturne] Block ESP: result capped at " + MAX_BOXES + " nearest boxes");
            }
        }
        boxes = Collections.unmodifiableList(found);
    }

    /** 原版 outline shape 可用时使用真实高度；旧版缺失时回退整格。 */
    private static double[] shapeBounds(GameBridge bridge, Object world, Object blockPos,
                                        int[] coordinates, Object state) {
        double[] out = {coordinates[0], coordinates[1], coordinates[2],
                coordinates[0] + 1.0, coordinates[1] + 1.0, coordinates[2] + 1.0};
        bridge.blockShapeBounds(world, state, blockPos, coordinates, out);
        return out;
    }

    /** 双向校验连接关系后合并双箱，并把另一半标为已处理，避免重叠描边。 */
    private void mergeConnectedChest(GameBridge bridge, Object world, Object blockPos, int[] coordinates,
                                     Object state, double[] bounds, Set<Long> processed) {
        processed.add(positionKey(coordinates));
        Object connectedPos = connectedChestPos(bridge, blockPos, coordinates, state);
        int[] otherCoordinates = bridge.blockCoordinates(connectedPos);
        if (otherCoordinates == null || samePosition(coordinates, otherCoordinates)) {
            return;
        }
        Object otherState = bridge.blockStateAt(world, otherCoordinates);
        Object block = bridge.callMapped(state, ClassType.BLOCK_STATE, "getBlock");
        Object otherBlock = bridge.callMapped(otherState, ClassType.BLOCK_STATE, "getBlock");
        if (block == null || block != otherBlock) {
            return;
        }
        Object reciprocal = connectedChestPos(bridge, connectedPos, otherCoordinates, otherState);
        if (!samePosition(coordinates, bridge.blockCoordinates(reciprocal))) {
            return;
        }
        String otherDescription = bridge.blockDescription(otherState).toLowerCase(Locale.ROOT);
        if (!selected(1, otherDescription)) {
            return;
        }
        mergeBounds(bounds, shapeBounds(bridge, world, connectedPos, otherCoordinates, otherState));
        processed.add(positionKey(otherCoordinates));
    }

    /** 26.x 直接用 ChestBlock 工具方法；旧版从 TYPE/FACING 计算同一连接位置。 */
    private static Object connectedChestPos(GameBridge bridge, Object blockPos,
                                            int[] coordinates, Object state) {
        if (!bridge.mapping().isMemberAbsent(ClassType.CHEST_BLOCK, "getConnectedBlockPos")) {
            Object direct = bridge.callStaticMapped(ClassType.CHEST_BLOCK,
                    "getConnectedBlockPos", blockPos, state);
            if (direct != null) {
                return direct;
            }
        }
        Object typeProperty = bridge.staticField(ClassType.CHEST_BLOCK, "TYPE");
        Object facingProperty = bridge.staticField(ClassType.CHEST_BLOCK, "FACING");
        if (typeProperty == null || facingProperty == null) {
            return null;
        }
        Object type = bridge.callMapped(state, ClassType.BLOCK_STATE, "getValue", typeProperty);
        Object facing = bridge.callMapped(state, ClassType.BLOCK_STATE, "getValue", facingProperty);
        String kind = String.valueOf(type);
        if (!"LEFT".equals(kind) && !"RIGHT".equals(kind)) {
            return blockPos;
        }
        Object connectedFacing = "LEFT".equals(kind)
                ? bridge.callMapped(facing, ClassType.DIRECTION, "getClockWise")
                : bridge.callMapped(facing, ClassType.DIRECTION, "getCounterClockWise");
        Object dx = bridge.callMapped(connectedFacing, ClassType.DIRECTION, "getStepX");
        Object dz = bridge.callMapped(connectedFacing, ClassType.DIRECTION, "getStepZ");
        if (!(dx instanceof Number) || !(dz instanceof Number)) {
            return null;
        }
        return bridge.blockPos(coordinates[0] + ((Number) dx).intValue(),
                coordinates[1], coordinates[2] + ((Number) dz).intValue());
    }

    static void mergeBounds(double[] target, double[] other) {
        for (int i = 0; i < 3; i++) {
            target[i] = Math.min(target[i], other[i]);
            target[i + 3] = Math.max(target[i + 3], other[i + 3]);
        }
    }

    static long positionKey(int[] pos) {
        return ((long) pos[0] & 0x3FFFFFFL) << 38
                | ((long) pos[2] & 0x3FFFFFFL) << 12 | (long) pos[1] & 0xFFFL;
    }

    private static boolean samePosition(int[] first, int[] second) {
        return first != null && second != null && first[0] == second[0]
                && first[1] == second[1] && first[2] == second[2];
    }

    static double distanceSquared(double[] box, double x, double y, double z) {
        double dx = (box[0] + box[3]) * 0.5 - x;
        double dy = (box[1] + box[4]) * 0.5 - y;
        double dz = (box[2] + box[5]) * 0.5 - z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** 先用方块实体类型排除非容器；具体箱子与潜影盒变体再由描述 id 区分。 */
    private static int family(GameBridge bridge, Object blockEntity) {
        if (bridge.isInstance(blockEntity, ClassType.CHEST_BLOCK_ENTITY)) {
            return 1;
        }
        if (bridge.isInstance(blockEntity, ClassType.ENDER_CHEST_BLOCK_ENTITY)) {
            return 2;
        }
        if (bridge.isInstance(blockEntity, ClassType.BARREL_BLOCK_ENTITY)) {
            return 3;
        }
        if (bridge.isInstance(blockEntity, ClassType.SHULKER_BOX_BLOCK_ENTITY)) {
            return 4;
        }
        return 0;
    }

    private boolean selected(int family, String description) {
        switch (family) {
            case 1:
                if (description.contains("copper_chest")) {
                    return blockList.selected(COPPER_CHEST);
                }
                if (description.contains("trapped_chest")) {
                    return blockList.selected(TRAPPED_CHEST);
                }
                return blockList.selected(CHEST);
            case 2:
                return blockList.selected(ENDER_CHEST);
            case 3:
                return blockList.selected(BARREL);
            case 4:
                if (isDyedShulker(description)) {
                    return blockList.selected(DYED_SHULKER_BOX);
                }
                return blockList.selected(SHULKER_BOX);
            default:
                return false;
        }
    }

    /** 原版未染色盒名为 shulker_box，十六种染色变体均带颜色前缀。 */
    static boolean isDyedShulker(String description) {
        if (description.isEmpty()) {
            return false;
        }
        int separator = Math.max(description.lastIndexOf('.'), description.lastIndexOf(':'));
        String blockName = separator < 0 ? description : description.substring(separator + 1);
        return blockName.endsWith("shulker_box") && !"shulker_box".equals(blockName);
    }

    @Override
    public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        if (!playerPresent) {
            return;
        }
        List<double[]> snapshot = boxes;
        int side = sideColor.argb();
        int line = lineColor.argb();
        double x = playerX;
        double y = playerY;
        double z = playerZ;
        double maximumDistance = range.get();
        double maximumDistanceSquared = maximumDistance * maximumDistance;
        for (int i = 0; i < snapshot.size(); i++) {
            double[] box = snapshot.get(i);
            if (distanceSquared(box, x, y, z) > maximumDistanceSquared) {
                continue;
            }
            WorldGeometry.silhouette(draw, projection,
                    box[0], box[1], box[2], box[3], box[4], box[5], side);
            WorldGeometry.box(draw, projection,
                    box[0], box[1], box[2], box[3], box[4], box[5], 1.0f, line);
        }
    }
}
