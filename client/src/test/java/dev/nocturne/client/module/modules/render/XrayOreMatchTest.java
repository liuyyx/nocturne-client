package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class XrayOreMatchTest {
    private static final int ALL = 0x7FF;
    private static final int DIAMOND = 1 << 1;

    @Test void matchesDeepslateAndNetherVariants() {
        assertEquals(0xFFFFFFFF, XrayModule.selectedColor("block.minecraft.ancient_debris", ALL));
        assertEquals(0xFF00FFFF, XrayModule.selectedColor("block.minecraft.deepslate_diamond_ore", ALL));
        assertEquals(0xFFFFD700, XrayModule.selectedColor("block.minecraft.nether_gold_ore", ALL));
        assertEquals(0xFFD5D5D5, XrayModule.selectedColor("block.minecraft.deepslate_iron_ore", ALL));
        assertEquals(0xFF00FF4D, XrayModule.selectedColor("block.minecraft.deepslate_emerald_ore", ALL));
        assertEquals(0xFFFF0000, XrayModule.selectedColor("block.minecraft.deepslate_redstone_ore", ALL));
        assertEquals(0xFF26619C, XrayModule.selectedColor("block.minecraft.deepslate_lapis_ore", ALL));
        assertEquals(0xFF202020, XrayModule.selectedColor("block.minecraft.deepslate_coal_ore", ALL));
        assertEquals(0xFFAAAAAA, XrayModule.selectedColor("block.minecraft.nether_quartz_ore", ALL));
    }

    @Test void matchesFluidsBySuffix() {
        assertEquals(0xFF388CD6, XrayModule.selectedColor("block.minecraft.water", ALL));
        assertEquals(0xFFFF5A00, XrayModule.selectedColor("block.minecraft.lava", ALL));
        assertEquals(0, XrayModule.selectedColor("block.minecraft.water_cauldron", ALL));
    }

    @Test void disabledOresDoNotMatch() {
        assertEquals(0xFF00FFFF, XrayModule.selectedColor("block.minecraft.diamond_ore", DIAMOND));
        assertEquals(0, XrayModule.selectedColor("block.minecraft.gold_ore", DIAMOND));
        assertEquals(0, XrayModule.selectedColor("block.minecraft.diamond_ore", 0));
        assertEquals(0, XrayModule.selectedColor("block.minecraft.stone", ALL));
    }
}
