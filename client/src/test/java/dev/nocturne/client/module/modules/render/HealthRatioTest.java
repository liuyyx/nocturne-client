package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 血条必须计入吸收值，并且拒绝 NaN/负最大值污染绘制坐标。 */
class HealthRatioTest {
    @Test void absorptionExtendsBothFillAndMaximum() {
        assertEquals(12f / 22f, HealthModule.healthRatio(10f, 20f, 2f), 1e-6f);
    }

    @Test void plainHealthIsClamped() {
        assertEquals(0.5f, HealthModule.healthRatio(10f, 20f, 0f), 1e-6f);
        assertEquals(0f, HealthModule.healthRatio(-4f, 20f, 0f), 1e-6f);
        assertEquals(1f, HealthModule.healthRatio(40f, 20f, 0f), 1e-6f);
    }

    @Test void nonFiniteInputFallsBackToZero() {
        assertEquals(0f, HealthModule.healthRatio(Float.NaN, 20f, 0f), 1e-6f);
        assertEquals(0f, HealthModule.healthRatio(10f, Float.POSITIVE_INFINITY, 0f), 1e-6f);
        assertEquals(0f, HealthModule.healthRatio(10f, 20f, Float.NaN), 1e-6f);
        assertEquals(0f, HealthModule.healthRatio(10f, -1f, 2f), 1e-6f);
    }
}
