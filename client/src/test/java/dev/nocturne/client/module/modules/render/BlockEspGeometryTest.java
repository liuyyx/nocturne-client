package dev.nocturne.client.module.modules.render;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlockEspGeometryTest {
    @Test
    void namespacedUndyedShulkerIsNotDyed() {
        assertFalse(BlockEspModule.isDyedShulker("minecraft:shulker_box"));
        assertFalse(BlockEspModule.isDyedShulker("tile.shulker_box"));
        assertTrue(BlockEspModule.isDyedShulker("minecraft:red_shulker_box"));
        assertTrue(BlockEspModule.isDyedShulker("block.minecraft.white_shulker_box"));
    }

    @Test
    void connectedChestBoundsFormOneOuterBox() {
        double[] left = {0.0625, 0.0, 0.0, 1.0, 0.875, 1.0};
        double[] right = {1.0, 0.0, 0.0625, 1.9375, 0.875, 1.0};
        BlockEspModule.mergeBounds(left, right);
        assertArrayEquals(new double[]{0.0625, 0.0, 0.0, 1.9375, 0.875, 1.0}, left, 1.0E-9);
    }

    @Test
    void packedPositionsRemainDistinctForNegativeCoordinates() {
        assertEquals(BlockEspModule.positionKey(new int[]{-4, 64, 9}),
                BlockEspModule.positionKey(new int[]{-4, 64, 9}));
        assertNotEquals(BlockEspModule.positionKey(new int[]{-1, 64, 0}),
                BlockEspModule.positionKey(new int[]{0, 64, 0}));
        assertNotEquals(BlockEspModule.positionKey(new int[]{0, 64, 0}),
                BlockEspModule.positionKey(new int[]{0, 64, 1}));
    }
}
