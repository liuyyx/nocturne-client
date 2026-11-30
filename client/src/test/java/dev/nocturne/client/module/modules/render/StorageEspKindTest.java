package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 容器分类必须覆盖常见存储方块，同时不把船/方块变体误判。 */
class StorageEspKindTest {
    @Test void classifiesContainers() {
        assertEquals(StorageEspModule.Kind.CHEST, StorageEspModule.kind("minecraft:chest"));
        assertEquals(StorageEspModule.Kind.CHEST, StorageEspModule.kind("minecraft:trapped_chest"));
        assertEquals(StorageEspModule.Kind.CHEST, StorageEspModule.kind("minecraft:copper_chest"));
        assertEquals(StorageEspModule.Kind.ENDER_CHEST, StorageEspModule.kind("minecraft:ender_chest"));
        assertEquals(StorageEspModule.Kind.SHULKER, StorageEspModule.kind("minecraft:purple_shulker_box"));
        assertEquals(StorageEspModule.Kind.BARREL, StorageEspModule.kind("minecraft:barrel"));
        assertEquals(StorageEspModule.Kind.FURNACE, StorageEspModule.kind("minecraft:blast_furnace"));
        assertEquals(StorageEspModule.Kind.HOPPER, StorageEspModule.kind("minecraft:hopper"));
        assertEquals(StorageEspModule.Kind.DROPPER, StorageEspModule.kind("minecraft:dropper"));
        assertEquals(StorageEspModule.Kind.DISPENSER, StorageEspModule.kind("minecraft:dispenser"));
        assertEquals(StorageEspModule.Kind.BREWING, StorageEspModule.kind("minecraft:brewing_stand"));
        assertEquals(StorageEspModule.Kind.SPAWNER, StorageEspModule.kind("minecraft:mob_spawner"));
        assertEquals(StorageEspModule.Kind.BEACON, StorageEspModule.kind("minecraft:beacon"));
    }

    @Test void ignoresNonContainers() {
        assertNull(StorageEspModule.kind("minecraft:chest_boat"));
        assertNull(StorageEspModule.kind("minecraft:crafting_table"));
        assertNull(StorageEspModule.kind("minecraft:stone"));
        assertNull(StorageEspModule.kind(""));
    }
}
