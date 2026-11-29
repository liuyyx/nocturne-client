package dev.nocturne.client.module.modules.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 分片扫描游标必须逐格覆盖，Fast 不得重新引入隔格漏矿。 */
class XrayScanVolumeTest {
    @Test
    void visitsEveryCoordinateExactlyOnce() {
        XrayModule.ScanVolume volume = new XrayModule.ScanVolume(10, 64, -3, 1, 1, 1);
        int visited = 0;
        for (int x = 9; x <= 11; x++) {
            for (int y = 63; y <= 65; y++) {
                for (int z = -4; z <= -2; z++) {
                    assertFalse(volume.finished());
                    assertEquals(x, volume.x(), "x at visit " + visited);
                    assertEquals(y, volume.y(), "y at visit " + visited);
                    assertEquals(z, volume.z(), "z at visit " + visited);
                    volume.advance();
                    visited++;
                }
            }
        }
        assertEquals(27, visited);
        assertTrue(volume.finished());
    }

    @Test
    void pauseAndResumeDoesNotSkipTheNextCoordinate() {
        XrayModule.ScanVolume volume = new XrayModule.ScanVolume(0, 0, 0, 1, 0, 0);
        volume.advance();
        assertEquals(-1, volume.x());
        assertEquals(0, volume.z());
        volume.advance();
        assertEquals(-1, volume.x());
        assertEquals(1, volume.z());
        volume.advance();
        assertEquals(0, volume.x());
        assertEquals(-1, volume.z());
        volume.advance();
        assertEquals(0, volume.x());
        assertEquals(0, volume.z());
    }

    @Test
    void movementIsDetectedBeforeAPartialSnapshotCanBePublished() {
        XrayModule.ScanVolume volume = new XrayModule.ScanVolume(4, 70, 8, 5, 5, 5);
        assertTrue(volume.centeredAt(4, 70, 8));
        assertFalse(volume.centeredAt(5, 70, 8));
        assertFalse(volume.centeredAt(4, 71, 8));
        assertFalse(volume.centeredAt(4, 70, 9));
    }
}
