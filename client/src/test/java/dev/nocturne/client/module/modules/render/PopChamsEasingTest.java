package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PopChamsEasingTest {
    @Test void easingHasExactEndpoints() {
        assertEquals(0, PopChamsModule.easeInOutExpo(0), 1e-9);
        assertEquals(.5, PopChamsModule.easeInOutExpo(.5), 1e-9);
        assertEquals(1, PopChamsModule.easeInOutExpo(1), 1e-9);
    }

    @Test void easingIsMonotonicAndSymmetric() {
        double previous = -1;
        for (int i = 0; i <= 100; i++) {
            double p = i / 100.0;
            double value = PopChamsModule.easeInOutExpo(p);
            assertTrue(value >= previous, "progress must not move backwards");
            assertEquals(1 - value, PopChamsModule.easeInOutExpo(1 - p), 1e-9);
            previous = value;
        }
    }
}
