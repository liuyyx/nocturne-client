package dev.nocturne.client.game;

import dev.nocturne.client.mapping.ClassType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 26.x 全局雾开关：只在状态不同时 toggle，重复调用不得闪烁。 */
class FogToggleTest {

    public static final class FakeFogRenderer {
        static boolean fogEnabled = true;

        public static boolean toggleFog() {
            fogEnabled = !fogEnabled;
            return fogEnabled;
        }
    }

    @Test
    void togglesOnlyWhenTheRequestedStateDiffers() {
        FakeFogRenderer.fogEnabled = true;
        TestMapping mapping = new TestMapping(FakeMinecraft.class)
                .classOverride(ClassType.FOG_RENDERER, FakeFogRenderer.class);
        GameBridge bridge = new GameBridge(null, mapping);

        assertTrue(bridge.setFogEnabled(false));
        assertFalse(FakeFogRenderer.fogEnabled);

        assertTrue(bridge.setFogEnabled(false), "already disabled: must not toggle again");
        assertFalse(FakeFogRenderer.fogEnabled);

        assertTrue(bridge.setFogEnabled(true));
        assertTrue(FakeFogRenderer.fogEnabled);

        assertTrue(bridge.setFogEnabled(true), "already enabled: must not toggle again");
        assertTrue(FakeFogRenderer.fogEnabled);
    }
}
