package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nocturne.client.value.NumberValue;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class AspectRatioProjectionTest {
    private enum Type { PERSPECTIVE, ORTHOGRAPHIC }

    private static final class Projection {
        @SuppressWarnings("unused") private Type projectionType = Type.PERSPECTIVE;
        @SuppressWarnings("unused") private float width = 1920f;
        @SuppressWarnings("unused") private float height = 1080f;
    }

    private static final class Matrix {
        @SuppressWarnings("unused") private float m00 = 1f;
    }

    @Test void scalesPerspectiveXToRequestedAspect() throws Exception {
        AspectRatioModule module = new AspectRatioModule();
        set(module, 2.0);

        Projection projection = new Projection();
        Matrix matrix = new Matrix();
        module.applyProjection(projection, matrix);

        assertEquals(1920f / 1080f / 2.0f, matrix.m00, 1e-5f);
    }

    @Test void leavesOrthographicProjectionUntouched() throws Exception {
        AspectRatioModule module = new AspectRatioModule();
        set(module, 2.4);

        Projection projection = new Projection();
        projection.projectionType = Type.ORTHOGRAPHIC;
        Matrix matrix = new Matrix();
        module.applyProjection(projection, matrix);

        assertEquals(1f, matrix.m00, 1e-6f);
    }

    @Test void ignoresDegenerateProjectionSize() throws Exception {
        AspectRatioModule module = new AspectRatioModule();
        set(module, 2.4);

        Projection projection = new Projection();
        projection.height = 0f;
        Matrix matrix = new Matrix();
        module.applyProjection(projection, matrix);

        assertEquals(1f, matrix.m00, 1e-6f);
    }

    private static void set(AspectRatioModule module, double value) throws Exception {
        Field field = AspectRatioModule.class.getDeclaredField("ratio");
        field.setAccessible(true);
        ((NumberValue) field.get(module)).set(value);
    }
}
