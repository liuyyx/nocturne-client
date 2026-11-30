package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 搜索规则允许多 token，但空白规则不能命中任何方块。 */
class SearchMatchTest {
    @Test void matchesAnyTokenCaseInsensitively() {
        assertTrue(SearchModule.matches("minecraft:spawner", "spawner, diamond_ore"));
        assertTrue(SearchModule.matches("minecraft:diamond_ore", "SPAWNER DIAMOND_ORE"));
        assertTrue(SearchModule.matches("minecraft:chest", "chest; barrel"));
    }

    @Test void blankOrUnrelatedRulesDoNotMatch() {
        assertFalse(SearchModule.matches("minecraft:stone", ""));
        assertFalse(SearchModule.matches("minecraft:stone", " , ;  "));
        assertFalse(SearchModule.matches("minecraft:stone", "diamond, spawner"));
    }
}
