package dev.nocturne.client.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 近平面裁剪与视口 clamp 的回归测试。
 *
 * <p>贴住箱子时 AABB 的某个角会落在近平面内侧；旧实现直接丢弃该角，结果框要么消失、要么被
 * 剩下几个极远的角撑满屏幕。现在把点沿视线插值到近平面再投影，并把屏幕坐标 clamp 到视口。
 */
class WorldProjectionNearPlaneTest {

    private static WorldProjection projection() {
        WorldProjection projection = new WorldProjection();
        // 眼位原点、朝 +Z、视场 70°、视口 800×600。
        projection.update(0d, 0d, 0d, 0f, 0f, 70f, 800, 600);
        return projection;
    }

    @Test
    void pointInsideTheNearPlaneStaysOnScreen() {
        WorldProjection projection = projection();
        WorldProjection.ScreenPoint point = projection.project(0.01, 0d, 0.05d);
        assertTrue(point.visible, "a point just in front of the camera must not be dropped");
        assertTrue(point.x >= 0f && point.x <= 800f, "x must be clamped into the viewport: " + point.x);
        assertTrue(point.y >= 0f && point.y <= 600f, "y must be clamped into the viewport: " + point.y);
        // 近平面插值是比例不变的：屏幕位置必须与"未裁剪的直接透视"一致（容差 1px）。
        // (0.01, 0, 0.05)：side/forward = 0.2，focal = 1/tan(35°)，aspect = 800/600
        //   → 相对中心偏移 = 0.2 * 1.4281 / 1.3333 * 400 ≈ 85.7px
        float offset = Math.abs(point.x - 400f);
        assertEquals(85.7f, offset, 1.0f,
                "screen position must match the unclipped perspective projection");
    }

    @Test
    void pointBehindTheCameraIsStillRejected() {
        WorldProjection projection = projection();
        assertFalse(projection.project(0d, 0d, -1d).visible,
                "points behind the camera would flip to the other side");
    }

    @Test
    void nearCornersNeverExceedTheViewport() {
        WorldProjection projection = projection();
        for (double x = -0.4; x <= 0.4; x += 0.1) {
            for (double y = -0.4; y <= 0.4; y += 0.1) {
                WorldProjection.ScreenPoint point = projection.project(x, y, 0.02d);
                if (!point.visible) {
                    continue;
                }
                assertTrue(point.x >= 0f && point.x <= 800f, "x out of viewport: " + point.x);
                assertTrue(point.y >= 0f && point.y <= 600f, "y out of viewport: " + point.y);
            }
        }
    }

    @Test
    void boxCrossingTheCameraIncludesClippedEdgeIntersections() {
        WorldProjection projection = projection();
        float[] bounds = new float[4];
        assertTrue(projection.projectBounds(-0.25, -0.25, -0.5,
                0.25, 0.25, 2.0, bounds));
        assertEquals(0f, bounds[0], 0.001f);
        assertEquals(0f, bounds[1], 0.001f);
        assertEquals(800f, bounds[2], 0.001f);
        assertEquals(600f, bounds[3], 0.001f);
    }

    @Test
    void boxBehindOrOutsideTheViewportIsRejected() {
        WorldProjection projection = projection();
        float[] bounds = new float[4];
        assertFalse(projection.projectBounds(-1, -1, -3, 1, 1, -1, bounds));
        assertFalse(projection.projectBounds(100, 100, 4, 101, 101, 5, bounds));
    }
}
