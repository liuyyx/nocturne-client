package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.BooleanValue;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JumpCircleTest {
    @Test
    void jumpUsesLastGroundPositionAndOnlyOneEdge() {
        JumpTracker tracker = new JumpTracker();
        UUID id = UUID.randomUUID();
        assertNull(tracker.observe(id, true, true, 10.0, 64.0, 20.0, 1),
                "首次站立采样不能触发");

        JumpTracker.GroundState jump = tracker.observe(id, false, true, 10.0, 65.0, 20.0, 2);
        assertNotNull(jump, "true→false 离地沿必须触发一次");
        assertEquals(10.0, jump.x(), 1.0E-9);
        assertEquals(64.001, jump.y(), 1.0E-9);
        assertEquals(20.0, jump.z(), 1.0E-9);
        assertNull(tracker.observe(id, false, true, 10.0, 66.0, 20.0, 3),
                "持续 airborne 不能重复触发");
        assertNull(tracker.observe(id, true, true, 10.0, 64.0, 20.0, 4),
                "重新落地不能触发 JumpCircle");
    }

    @Test
    void firstAirborneSampleDoesNotSpawn() {
        JumpTracker tracker = new JumpTracker();
        assertNull(tracker.observe(UUID.randomUUID(), false, true, 10.0, 65.0, 20.0, 1));
    }

    @Test
    void easeOutUsesFiveSecondsAndNormalModeUsesSix() throws Exception {
        JumpCircleModule module = new JumpCircleModule();
        Object ring = ring(module, 0);
        setLong(ring, "born", System.nanoTime() - 5_100_000_000L);
        module.drawWorldOverlay(emptyDraw(), projection());
        assertEquals(0L, longField(ring, "born"));

        Field easeOut = JumpCircleModule.class.getDeclaredField("easeOut");
        easeOut.setAccessible(true);
        ((BooleanValue) easeOut.get(module)).set(false);
        setLong(ring, "born", System.nanoTime() - 5_100_000_000L);
        module.drawWorldOverlay(emptyDraw(), projection());
        assertTrue(longField(ring, "born") != 0L, "普通模式 5 秒后仍应存活");
        setLong(ring, "born", System.nanoTime() - 6_100_000_000L);
        module.drawWorldOverlay(emptyDraw(), projection());
        assertEquals(0L, longField(ring, "born"));
    }

    private static Object ring(JumpCircleModule module, int index) throws Exception {
        Field field = JumpCircleModule.class.getDeclaredField("rings");
        field.setAccessible(true);
        return ((Object[]) field.get(module))[index];
    }

    private static long longField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.getLong(target);
    }

    private static void setLong(Object target, String name, long value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.setLong(target, value);
    }

    private static OverlayDraw emptyDraw() {
        return (OverlayDraw) Proxy.newProxyInstance(OverlayDraw.class.getClassLoader(),
                new Class<?>[]{OverlayDraw.class}, (proxy, method, arguments) -> {
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == float.class) return 0f;
                    if (method.getReturnType() == boolean.class) return false;
                    return null;
                });
    }

    private static WorldProjection projection() {
        WorldProjection projection = new WorldProjection();
        projection.update(0, 0, 0, 0, 0, 70, 800, 600);
        return projection;
    }
}
