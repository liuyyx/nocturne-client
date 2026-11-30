package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nocturne.client.value.NumberValue;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class MotionBlurWeightTest {
    @Test void zeroStrengthDisablesHistoryBlend() throws Exception {
        MotionBlurModule module = new MotionBlurModule();
        field(module, "strength").set(0d);
        assertEquals(0f, module.historyWeight(), 1e-6);
    }

    @Test void weightScalesWithStrengthAndSamples() throws Exception {
        MotionBlurModule module = new MotionBlurModule();
        assertEquals(.13f, module.historyWeight(), 1e-6);
        field(module, "samples").set(256d);
        assertEquals(.3328f, module.historyWeight(), 1e-6);
    }

    private static NumberValue field(MotionBlurModule module, String name) throws Exception {
        Field field = MotionBlurModule.class.getDeclaredField(name);
        field.setAccessible(true);
        return (NumberValue) field.get(module);
    }
}
