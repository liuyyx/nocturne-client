package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.ModeValue;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlockHighlightTest {
    @Test
    void sideFillUsesRealShapeQuadInsteadOfScreenRectangle() throws Exception {
        BlockHighlightModule module = new BlockHighlightModule();
        setBoolean(module, "hit", true);
        setInt(module, "normalY", 1);
        Field modeField = BlockHighlightModule.class.getDeclaredField("mode");
        modeField.setAccessible(true);
        ((ModeValue) modeField.get(module)).set("FilledSide");
        double[] shape = {0.0625, 0.0, 3.9375, 0.9375, 0.875, 4.9375};
        Field boundsField = BlockHighlightModule.class.getDeclaredField("bounds");
        boundsField.setAccessible(true);
        System.arraycopy(shape, 0, boundsField.get(module), 0, shape.length);

        final float[][] quad = new float[1][];
        final int[] rectangles = new int[1];
        OverlayDraw draw = (OverlayDraw) Proxy.newProxyInstance(OverlayDraw.class.getClassLoader(),
                new Class<?>[]{OverlayDraw.class}, (proxy, method, arguments) -> {
                    if (method.getName().equals("quad")) {
                        quad[0] = new float[8];
                        for (int i = 0; i < 8; i++) quad[0][i] = ((Number) arguments[i]).floatValue();
                    }
                    if (method.getName().equals("rect")) rectangles[0]++;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == float.class) return 0f;
                    if (method.getReturnType() == boolean.class) return false;
                    return null;
                });
        WorldProjection projection = new WorldProjection();
        projection.update(2, 2, 0, 26.565f, 24.095f, 70, 800, 600);
        module.drawWorldOverlay(draw, projection);

        assertNotNull(quad[0], "命中面必须用四边形填充");
        assertEquals(0, rectangles[0], "命中面不能退化成屏幕包围矩形");
        WorldProjection.ScreenPoint expected = new WorldProjection.ScreenPoint();
        projection.project(shape[0], shape[4], shape[2], expected);
        assertTrue(expected.visible);
        assertEquals(expected.x, quad[0][0], 0.001f);
        assertEquals(expected.y, quad[0][1], 0.001f);
    }

    private static void setBoolean(BlockHighlightModule module, String name, boolean value) throws Exception {
        Field field = BlockHighlightModule.class.getDeclaredField(name);
        field.setAccessible(true);
        field.setBoolean(module, value);
    }

    private static void setInt(BlockHighlightModule module, String name, int value) throws Exception {
        Field field = BlockHighlightModule.class.getDeclaredField(name);
        field.setAccessible(true);
        field.setInt(module, value);
    }
}
