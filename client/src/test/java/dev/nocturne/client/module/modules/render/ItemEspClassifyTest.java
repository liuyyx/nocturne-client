package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 掉落物筛选必须只命中目标物品，不能把矿石块/工具算进去。 */
class ItemEspClassifyTest {
    @Test void recognizesVanillaAndLegacyDescriptions() {
        assertEquals(ItemEspModule.Kind.DIAMOND, ItemEspModule.classify("minecraft:diamond"));
        assertEquals(ItemEspModule.Kind.DIAMOND, ItemEspModule.classify("item.diamond"));
        assertEquals(ItemEspModule.Kind.EMERALD, ItemEspModule.classify("minecraft:emerald"));
        assertEquals(ItemEspModule.Kind.GOLD, ItemEspModule.classify("minecraft:gold_ingot"));
        assertEquals(ItemEspModule.Kind.IRON, ItemEspModule.classify("item.iron_ingot"));
    }

    @Test void rejectsBlocksToolsAndUnknownItems() {
        assertNull(ItemEspModule.classify("minecraft:diamond_block"));
        assertNull(ItemEspModule.classify("minecraft:diamond_sword"));
        assertNull(ItemEspModule.classify("minecraft:gold_block"));
        assertNull(ItemEspModule.classify("minecraft:stone"));
    }
}
