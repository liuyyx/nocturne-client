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
import dev.nocturne.client.value.ColorValue;
import dev.nocturne.client.value.MultiBoolValue;
import dev.nocturne.client.value.NumberValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** 容器透视：按方块描述分类，绘制整格描边与可选填充。 */
public final class StorageEspModule extends GameModule implements WorldOverlay {
    private static final long SCAN_INTERVAL_NANOS = 1_000_000_000L;
    private static final int MAX_BOXES = 4096;
    private final MultiBoolValue categories = add(new MultiBoolValue("Containers",
            Arrays.asList("Chest", "Ender Chest", "Shulker", "Barrel", "Furnace", "Hopper",
                    "Dropper", "Dispenser", "Brewing", "Spawner", "Beacon"),
            Arrays.asList("Chest", "Ender Chest", "Shulker", "Barrel", "Furnace", "Hopper",
                    "Dropper", "Dispenser", "Brewing")));
    private final NumberValue range = add(new NumberValue("Range", 64, 1, 128, 1));
    private final ColorValue lineColor = add(new ColorValue("Line Color", 0xC8A0D2FF));
    private final ColorValue fillColor = add(new ColorValue("Fill Color", 0x22A0D2FF));
    private volatile List<Box> boxes = Collections.emptyList();
    private final double[] position = new double[3];
    private long lastScanNanos;
    private Object scannedWorld;
    private double playerX, playerY, playerZ;

    public StorageEspModule() { super("Storage ESP", Category.RENDER); }

    @Override protected void onStart() { clear(); listen(WorldChangeEvent.class, event -> clear()); }
    @Override protected void onStop() { clear(); }

    private void clear() {
        boxes = Collections.emptyList();
        lastScanNanos = 0L;
        scannedWorld = null;
        BlockEntityScan.clear();
    }

    @Override public void onTick() {
        GameBridge bridge = bridge();
        if (bridge == null || bridge.world() == null || bridge.player() == null
                || !bridge.entityPosition(bridge.player(), position)) {
            boxes = Collections.emptyList();
            return;
        }
        Object world = bridge.world();
        if (world != scannedWorld) {
            boxes = Collections.emptyList();
            scannedWorld = world;
            lastScanNanos = 0L;
            BlockEntityScan.clear();
        }
        long now = System.nanoTime();
        if (lastScanNanos != 0L && now - lastScanNanos < SCAN_INTERVAL_NANOS) {
            return;
        }
        lastScanNanos = now;
        playerX = position[0];
        playerY = position[1];
        playerZ = position[2];
        scan(bridge, world);
    }

    private void scan(GameBridge bridge, Object world) {
        double maximum = range.get();
        double maximumSq = maximum * maximum;
        List<Box> found = new ArrayList<Box>();
        List<Object> blockEntities = BlockEntityScan.loadedBlockEntities(bridge);
        for (int i = 0; i < blockEntities.size() && found.size() < MAX_BOXES; i++) {
            Object blockEntity = blockEntities.get(i);
            Object pos = bridge.callMapped(blockEntity, ClassType.BLOCK_ENTITY, "getBlockPos");
            int[] xyz = bridge.blockCoordinates(pos);
            if (xyz == null) continue;
            Object state = bridge.blockStateAt(world, xyz[0], xyz[1], xyz[2]);
            if (state == null) continue;
            Kind kind = kind(bridge.blockDescription(state));
            if (kind == null || !categories.selected(kind.label)) continue;
            double dx = xyz[0] + .5 - playerX, dy = xyz[1] + .5 - playerY, dz = xyz[2] + .5 - playerZ;
            if (dx * dx + dy * dy + dz * dz > maximumSq) continue;
            found.add(new Box(xyz[0], xyz[1], xyz[2], kind.color));
        }
        boxes = found;
    }

    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        int fill = fillColor.argb();
        int tint = lineColor.argb();
        for (int i = 0; i < boxes.size(); i++) {
            Box box = boxes.get(i);
            int line = RenderSupport.blend(box.color, tint, .35f);
            WorldGeometry.box(draw, projection, box.x, box.y, box.z,
                    box.x + 1.0, box.y + 1.0, box.z + 1.0, 1.2f, line);
            if ((fill >>> 24) != 0) {
                WorldGeometry.silhouette(draw, projection, box.x, box.y, box.z,
                        box.x + 1.0, box.y + 1.0, box.z + 1.0, fill);
            }
        }
    }

    /** 方块描述到容器类别；只按精确后缀匹配，避免木板/箱子矿车误报。 */
    static Kind kind(String description) {
        if (description == null) return null;
        String value = description.toLowerCase(Locale.ROOT);
        if (matches(value, "ender_chest")) return Kind.ENDER_CHEST;
        if (matches(value, "copper_chest")) return Kind.CHEST;
        if (matches(value, "trapped_chest") || matches(value, "chest")) return Kind.CHEST;
        if (value.contains("shulker_box")) return Kind.SHULKER;
        if (matches(value, "barrel")) return Kind.BARREL;
        if (matches(value, "blast_furnace") || matches(value, "furnace") || matches(value, "smoker"))
            return Kind.FURNACE;
        if (matches(value, "hopper")) return Kind.HOPPER;
        if (matches(value, "dropper")) return Kind.DROPPER;
        if (matches(value, "dispenser")) return Kind.DISPENSER;
        if (matches(value, "brewing_stand")) return Kind.BREWING;
        if (matches(value, "spawner") || matches(value, "mob_spawner")) return Kind.SPAWNER;
        if (matches(value, "beacon")) return Kind.BEACON;
        return null;
    }

    private static boolean matches(String description, String id) {
        return description.equals(id) || description.endsWith(":" + id)
                || description.endsWith("." + id);
    }

    enum Kind {
        CHEST("Chest", 0xFFD8A23A),
        ENDER_CHEST("Ender Chest", 0xFF9B6BFF),
        SHULKER("Shulker", 0xFFFF7BCB),
        BARREL("Barrel", 0xFFB8834A),
        FURNACE("Furnace", 0xFFA7A7A7),
        HOPPER("Hopper", 0xFF7C8794),
        DROPPER("Dropper", 0xFFB85C5C),
        DISPENSER("Dispenser", 0xFFD06A6A),
        BREWING("Brewing", 0xFF5C9BD8),
        SPAWNER("Spawner", 0xFF49D27A),
        BEACON("Beacon", 0xFF56E0E0);

        final String label;
        final int color;

        Kind(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    private static final class Box {
        final double x, y, z;
        final int color;

        Box(double x, double y, double z, int color) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.color = color;
        }
    }
}
