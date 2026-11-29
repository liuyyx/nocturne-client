package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.WorldGeometry;
import dev.nocturne.client.render.WorldOverlay;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.ColorValue;
import dev.nocturne.client.value.ModeValue;
import dev.nocturne.client.value.NumberValue;

import java.util.Locale;

/** 方块真实轮廓与命中面的投影高亮；法向缺失则回退整体轮廓。 */
public final class BlockHighlightModule extends GameModule implements WorldOverlay {
    private static final int[] EDGE_ORDER = {0, 1, 3, 2, 0};
    private final ModeValue mode = add(new ModeValue("Mode", "Outline",
            "Both", "BothSide", "Fill", "FilledSide", "Outline", "OutlinedSide"));
    private final ColorValue color = add(new ColorValue("Color", 0x64FFFFFF));
    private final ColorValue lineColor = add(new ColorValue("Line Color", 0xFFFFFFFF));
    private final NumberValue lineWidth = add(new NumberValue("Line Width", 2, 0, 5, .5));
    private final WorldProjection.ScreenPoint[] points = new WorldProjection.ScreenPoint[4];
    private boolean hit;
    private final double[] bounds = new double[6];
    private int normalX, normalY, normalZ;
    private Object lastDirection;

    public BlockHighlightModule() {
        super("Block Highlight", Category.RENDER);
        for (int i = 0; i < points.length; i++) points[i] = new WorldProjection.ScreenPoint();
    }

    @Override
    protected void onStop() { hit = false; lastDirection = null; normalX = normalY = normalZ = 0; }

    @Override
    public void onTick() {
        GameBridge bridge = bridge();
        hit = false;
        if (bridge == null) return;
        Object picked = bridge.readField(bridge.minecraft(), ClassType.MINECRAFT, "hitResult");
        int[] coordinates = bridge.hitBlockPosition(picked);
        if (coordinates == null) return;

        Object blockPos = bridge.blockPos(coordinates[0], coordinates[1], coordinates[2]);
        Object world = bridge.world();
        Object state = bridge.blockStateAt(world, blockPos);
        bounds[0] = coordinates[0];
        bounds[1] = coordinates[1];
        bounds[2] = coordinates[2];
        bounds[3] = coordinates[0] + 1.0;
        bounds[4] = coordinates[1] + 1.0;
        bounds[5] = coordinates[2] + 1.0;
        bridge.blockShapeBounds(world, state, blockPos, coordinates, bounds);
        hit = true;

        Object direction = bridge.hitDirection(picked);
        if (direction == lastDirection) return;
        lastDirection = direction;
        normalX = normalY = normalZ = 0;
        Object dx = bridge.callMapped(direction, ClassType.DIRECTION, "getStepX");
        Object dy = bridge.callMapped(direction, ClassType.DIRECTION, "getStepY");
        Object dz = bridge.callMapped(direction, ClassType.DIRECTION, "getStepZ");
        if (dx instanceof Number && dy instanceof Number && dz instanceof Number) {
            normalX = ((Number) dx).intValue(); normalY = ((Number) dy).intValue(); normalZ = ((Number) dz).intValue();
        } else if (direction != null) {
            String face = String.valueOf(direction).toLowerCase(Locale.ROOT);
            if ("east".equals(face)) normalX = 1; else if ("west".equals(face)) normalX = -1;
            else if ("up".equals(face)) normalY = 1; else if ("down".equals(face)) normalY = -1;
            else if ("south".equals(face)) normalZ = 1; else if ("north".equals(face)) normalZ = -1;
        }
    }

    @Override
    public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        if (!hit) return;
        boolean fill = mode.is("Both") || mode.is("BothSide") || mode.is("Fill") || mode.is("FilledSide");
        boolean outline = !mode.is("Fill") && !mode.is("FilledSide") && lineWidth.get() > 0;
        boolean side = mode.is("BothSide") || mode.is("FilledSide") || mode.is("OutlinedSide");
        if (!side || (normalX == 0 && normalY == 0 && normalZ == 0)) {
            if (fill) WorldGeometry.silhouette(draw, projection,
                    bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5], color.argb());
            if (outline) WorldGeometry.box(draw, projection,
                    bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5],
                    lineWidth.asFloat(), lineColor.argb());
            return;
        }
        boolean visible = true;
        for (int i = 0; i < 4; i++) {
            double u = i & 1;
            double v = (i >> 1) & 1;
            double px;
            double py;
            double pz;
            if (normalX != 0) {
                px = normalX > 0 ? bounds[3] : bounds[0];
                py = bounds[1] + u * (bounds[4] - bounds[1]);
                pz = bounds[2] + v * (bounds[5] - bounds[2]);
            } else if (normalY != 0) {
                px = bounds[0] + u * (bounds[3] - bounds[0]);
                py = normalY > 0 ? bounds[4] : bounds[1];
                pz = bounds[2] + v * (bounds[5] - bounds[2]);
            } else {
                px = bounds[0] + u * (bounds[3] - bounds[0]);
                py = bounds[1] + v * (bounds[4] - bounds[1]);
                pz = normalZ > 0 ? bounds[5] : bounds[2];
            }
            projection.project(px, py, pz, points[i]);
            visible &= points[i].visible;
        }
        if (fill && visible) {
            draw.quad(points[0].x, points[0].y, points[1].x, points[1].y,
                    points[3].x, points[3].y, points[2].x, points[2].y, color.argb());
        }
        if (outline) {
            for (int i = 0; i < 4; i++) {
                WorldProjection.ScreenPoint first = points[EDGE_ORDER[i]], second = points[EDGE_ORDER[i + 1]];
                if (first.visible && second.visible) draw.line(first.x, first.y, second.x, second.y,
                        lineWidth.asFloat(), lineColor.argb());
            }
        }
    }
}
