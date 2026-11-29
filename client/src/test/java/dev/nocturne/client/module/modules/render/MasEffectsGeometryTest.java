package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MasEffectsGeometryTest {
    @Test void holdsFullOpacityUntilFadeDistance() {
        assertEquals(1f, MasEffectsModule.distanceFade(0, 15), 1e-6);
        assertEquals(1f, MasEffectsModule.distanceFade(15, 15), 1e-6);
    }

    @Test void fadesOverTwentyBlocksThenDisappears() {
        assertEquals(.5f, MasEffectsModule.distanceFade(25, 15), 1e-6);
        assertEquals(0f, MasEffectsModule.distanceFade(35, 15), 1e-6);
    }

    @Test void zeroDistanceFadesFromThePlayer() {
        assertEquals(.5f, MasEffectsModule.distanceFade(10, 0), 1e-6);
        assertEquals(0f, MasEffectsModule.distanceFade(20, 0), 1e-6);
    }
}
