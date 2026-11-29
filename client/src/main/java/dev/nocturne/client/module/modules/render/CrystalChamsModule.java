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
import dev.nocturne.client.value.NumberValue;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** 水晶采用六段竖向盒与盒形剪影近似；没有渲染替换钩子，因此不会隐藏原版水晶。 */
public final class CrystalChamsModule extends GameModule implements WorldOverlay, RenderSupport.EntityVisitor {
    private final ColorValue sideColor = add(new ColorValue("Side Color", 0x46A078FF));
    private final ColorValue lineColor = add(new ColorValue("Line Color", 0xDCE6DCFF));
    private final NumberValue scale = add(new NumberValue("Scale", 1, .1, 3, .05));
    private final NumberValue lineWidth = add(new NumberValue("Line Width", 2, .5, 5, .5));
    private final List<double[]> positions = new ArrayList<double[]>();
    private final double[] position = new double[3];
    private final double[] previousPosition = new double[3];
    private GameBridge tickBridge;
    private int count;
    private int publishedCount;
    private final AtomicInteger generation = new AtomicInteger();
    private volatile int publishedGeneration = -1;

    public CrystalChamsModule() { super("Crystal Chams", Category.RENDER); }
    @Override protected void onStart() { listen(WorldChangeEvent.class, event -> clear()); }
    @Override protected void onStop() { clear(); }
    private void clear() { generation.incrementAndGet(); count = publishedCount = 0; }

    @Override public void onTick() {
        int currentGeneration = generation.get();
        boolean complete = false;
        try {
            count = 0;
            tickBridge = bridge();
            if (tickBridge == null) return;
            RenderSupport.forEachEntity(tickBridge, this);
            publishedCount = count;
            publishedGeneration = currentGeneration;
            complete = true;
        } finally {
            tickBridge = null;
            if (!complete && publishedGeneration == currentGeneration) publishedGeneration = -1;
        }
    }
    @Override public void visit(Object entity) {
        if (!tickBridge.isInstance(entity, ClassType.END_CRYSTAL)
                || !tickBridge.entityPosition(entity, position)) return;
        if (!tickBridge.entityPreviousPosition(entity, previousPosition)) {
            previousPosition[0] = position[0];
            previousPosition[1] = position[1];
            previousPosition[2] = position[2];
        }
        if (count == positions.size()) positions.add(new double[6]);
        double[] target = positions.get(count++);
        target[0] = position[0]; target[1] = position[1]; target[2] = position[2];
        target[3] = previousPosition[0]; target[4] = previousPosition[1]; target[5] = previousPosition[2];
    }
    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        if (publishedGeneration != generation.get()) return;
        double radius = .98 * scale.get();
        float partialTicks = projection.partialTicks();
        for (int i = 0; i < publishedCount; i++) {
            double[] p = positions.get(i);
            double x = p[3] + (p[0] - p[3]) * partialTicks;
            double bottom = p[4] + (p[1] - p[4]) * partialTicks;
            double z = p[5] + (p[2] - p[5]) * partialTicks;
            WorldGeometry.silhouette(draw, projection, x-radius, bottom, z-radius,
                    x+radius, bottom+2*radius, z+radius, sideColor.argb());
            WorldGeometry.verticalBox(draw, projection, x, bottom, z, radius,
                    2*radius, 6, lineWidth.asFloat(), lineColor.argb());
        }
    }
}
