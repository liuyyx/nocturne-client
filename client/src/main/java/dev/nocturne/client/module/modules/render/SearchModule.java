package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.event.WorldChangeEvent;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.WorldGeometry;
import dev.nocturne.client.render.WorldOverlay;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.BooleanValue;
import dev.nocturne.client.value.ColorValue;
import dev.nocturne.client.value.NumberValue;
import dev.nocturne.client.value.TextValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 方块搜索：按描述片段匹配已加载方块，扫描按 1ms/tick 时间分片。
 *
 * <p>结果在世界切换、规则/范围变化或玩家离开扫描中心后作废，避免旧世界/旧配置的幽灵框。
 */
public final class SearchModule extends GameModule implements WorldOverlay {
    private static final long SCAN_BUDGET_NANOS = 1_000_000L;
    private static final int MAX_RESULTS = 4096;
    private final TextValue blocks = add(new TextValue("Blocks", "spawner, diamond_ore", 256));
    private final NumberValue range = add(new NumberValue("Range", 32, 8, 128, 1));
    private final NumberValue up = add(new NumberValue("Up", 16, 0, 64, 1));
    private final NumberValue down = add(new NumberValue("Down", 16, 0, 64, 1));
    private final NumberValue delay = add(new NumberValue("Delay", 2, 1, 60, 1));
    private final BooleanValue fill = add(new BooleanValue("Fill", true));
    private final ColorValue outlineColor = add(new ColorValue("Outline Color", 0xFF00E5FF));
    private final ColorValue fillColor = add(new ColorValue("Fill Color", 0x2800E5FF));
    private volatile int[][] found = new int[0][];
    private final List<int[]> scanning = new ArrayList<int[]>();
    private XrayModule.ScanVolume scan;
    private Object scanWorld;
    private int originX, originY, originZ;
    private long nextScanNs;
    private String lastRules = "";
    private int lastRange = -1, lastUp = -1, lastDown = -1;

    public SearchModule() { super("Search", Category.RENDER); }

    @Override protected void onStart() { listen(WorldChangeEvent.class, event -> reset()); }
    @Override protected void onStop() { reset(); }

    private void reset() {
        scan = null;
        scanWorld = null;
        scanning.clear();
        found = new int[0][];
        nextScanNs = 0L;
        lastRules = "";
        lastRange = lastUp = lastDown = -1;
    }

    @Override public void onTick() {
        String rules = blocks.get() == null ? "" : blocks.get().trim().toLowerCase(Locale.ROOT);
        int horizontal = range.asInt(), upward = up.asInt(), downward = down.asInt();
        if (!rules.equals(lastRules) || horizontal != lastRange
                || upward != lastUp || downward != lastDown) {
            reset();
            lastRules = rules;
            lastRange = horizontal;
            lastUp = upward;
            lastDown = downward;
        }
        if (rules.isEmpty()) {
            reset();
            lastRules = rules;
            lastRange = horizontal;
            lastUp = upward;
            lastDown = downward;
            return;
        }
        GameBridge bridge = bridge();
        Object world = bridge == null ? null : bridge.world();
        if (bridge == null || world == null || state() == null || !state().present()) {
            reset();
            lastRules = rules;
            lastRange = horizontal;
            lastUp = upward;
            lastDown = downward;
            return;
        }
        int centerX = (int) Math.floor(state().x());
        int centerY = (int) Math.floor(state().y());
        int centerZ = (int) Math.floor(state().z());
        if (scan != null && (world != scanWorld
                || Math.abs(centerX - originX) > horizontal / 2
                || Math.abs(centerZ - originZ) > horizontal / 2)) {
            scan = null;
            scanning.clear();
            nextScanNs = 0L;
        }
        long now = System.nanoTime();
        if (scan == null) {
            if (now < nextScanNs) return;
            scanWorld = world;
            originX = centerX;
            originY = centerY;
            originZ = centerZ;
            scan = new XrayModule.ScanVolume(centerX, centerY, centerZ, horizontal, upward, downward);
            scanning.clear();
        }
        long deadline = System.nanoTime() + SCAN_BUDGET_NANOS;
        int processed = 0;
        while (scan != null && !scan.finished()) {
            int x = scan.x(), y = scan.y(), z = scan.z();
            Object state = bridge.blockStateAt(world, x, y, z);
            if (state != null && !bridge.isAir(state)
                    && matches(bridge.blockDescription(state), rules)) {
                scanning.add(new int[]{x, y, z});
                if (scanning.size() >= MAX_RESULTS) {
                    finishScan();
                    return;
                }
            }
            scan.advance();
            processed++;
            if (scan != null && !scan.finished() && (processed & 63) == 0
                    && System.nanoTime() >= deadline) {
                return;
            }
        }
        finishScan();
    }

    private void finishScan() {
        found = scanning.isEmpty() ? new int[0][] : scanning.toArray(new int[scanning.size()][]);
        scan = null;
        scanWorld = null;
        nextScanNs = System.nanoTime() + delay.asInt() * 1_000_000L;
    }

    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        int[][] snapshot = found;
        int outline = outlineColor.argb();
        int fillTint = fillColor.argb();
        float width = 1.2f;
        for (int i = 0; i < snapshot.length; i++) {
            int[] pos = snapshot[i];
            WorldGeometry.box(draw, projection, pos[0], pos[1], pos[2],
                    pos[0] + 1.0, pos[1] + 1.0, pos[2] + 1.0, width, outline);
            if (fill.get()) {
                WorldGeometry.silhouette(draw, projection, pos[0], pos[1], pos[2],
                        pos[0] + 1.0, pos[1] + 1.0, pos[2] + 1.0, fillTint);
            }
        }
    }

    /** 逗号/分号/空白分隔，任一 token 命中描述即可；空白规则返回 false。 */
    static boolean matches(String description, String rules) {
        if (description == null || rules == null) return false;
        String value = description.toLowerCase(Locale.ROOT);
        if (value.isEmpty()) return false;
        for (String token : rules.toLowerCase(Locale.ROOT).split("[,;\\s]+")) {
            if (!token.isEmpty() && value.contains(token)) return true;
        }
        return false;
    }
}
