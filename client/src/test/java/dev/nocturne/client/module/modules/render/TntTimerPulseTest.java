package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TntTimerPulseTest {
    @Test void pulseIsFlatUntilThreshold() {
        assertEquals(1.0, TntTimerModule.pulseScale(80, 2, .12, 2, .125), 1e-9);
        assertEquals(1.0, TntTimerModule.pulseScale(40, 2, .12, 2, .125), 1e-9);
    }

    @Test void amplitudeRisesAsFuseFalls() {
        assertEquals(1.0 + .12 * .5, TntTimerModule.pulseScale(20, 2, .12, 2, .125), 1e-9);
        assertEquals(1.12, TntTimerModule.pulseScale(0, 2, .12, 2, .125), 1e-9);
    }

    @Test void negativeFuseDoesNotReversePulse() {
        assertEquals(1.12, TntTimerModule.pulseScale(-5, 2, .12, 2, .125), 1e-9);
    }
}
