package dev.nocturne.client.module.modules.render;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HatTest {
    @Test
    void positiveHeadYawUsesTheGameRotationDirection() {
        double[] out = new double[3];
        HatModule.transformPoint(1, 0, 0, 1, 0, 0, 1,
                0, 0, 1.9, 0, out);
        assertArrayEquals(new double[]{0.0, 1.9, -1.0}, out, 1.0E-9);
    }

    @Test
    void pitchRotatesConeAndAppliesForwardOffset() {
        double[] out = new double[3];
        double pitch = Math.PI / 6;
        double pitchOffset = 90.0 / 270.0;
        HatModule.transformPoint(0, 0.25, 0, Math.cos(pitch), Math.sin(pitch), 1, 0,
                pitchOffset, 0, 1.9, 0, out);
        double expectedY = 0.25 * Math.cos(pitch) - pitchOffset * Math.sin(pitch);
        double expectedZ = 0.25 * Math.sin(pitch) + pitchOffset * Math.cos(pitch);
        assertEquals(0.0, out[0], 1.0E-9);
        assertEquals(1.9 + expectedY, out[1], 1.0E-9);
        assertEquals(expectedZ, out[2], 1.0E-9);
    }

    @Test
    void headYawInterpolationWrapsAcross180Degrees() {
        assertEquals(180.0, HatModule.interpolateAngle(179.0, -179.0, 0.5), 1.0E-9);
        assertEquals(-180.0, HatModule.interpolateAngle(-179.0, 179.0, 0.5), 1.0E-9);
    }

    @Test
    void onlyThirdPersonSkipsSelfWhenPerspectiveIsUnknown() {
        assertTrue(HatModule.skipSelf(true, true, -1),
                "unknown perspective must not draw the local hat into the camera");
        assertTrue(HatModule.skipSelf(true, true, 0));
        assertFalse(HatModule.skipSelf(true, true, 1));
        assertFalse(HatModule.skipSelf(false, true, 0));
        assertFalse(HatModule.skipSelf(true, false, 0));
    }
}
