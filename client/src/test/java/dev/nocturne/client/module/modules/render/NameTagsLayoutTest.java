package dev.nocturne.client.module.modules.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 名牌贴边时整块夹进视口，不能只露出半行文字。 */
class NameTagsLayoutTest {

    @Test
    void clampsNegativeAndOverflowingOrigins() {
        assertEquals(0f, NameTagsModule.clampToViewport(-5f, 20f, 100f), 0.001f);
        assertEquals(80f, NameTagsModule.clampToViewport(95f, 20f, 100f), 0.001f);
        assertEquals(40f, NameTagsModule.clampToViewport(40f, 20f, 100f), 0.001f);
        assertEquals(0f, NameTagsModule.clampToViewport(10f, 120f, 100f), 0.001f);
    }
}
