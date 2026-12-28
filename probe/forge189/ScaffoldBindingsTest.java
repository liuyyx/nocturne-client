package nocturne;

import nocturne.movement.Scaffold;

/** Pure Java 8 checks for Forge 1.8.9 block-name normalization (no Minecraft). */
public final class ScaffoldBindingsTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void eq(String expected, String raw) {
        String actual = ScaffoldBindings.normalizeBlockName(raw);
        check(expected.equals(actual), raw + " -> " + actual + " expected " + expected);
    }

    public static void main(String[] args) {
        eq("glass_pane", "tile.glassPane");
        eq("glass_pane", "tile.glassPane.name");
        eq("coal_ore", "tile.oreCoal.name");
        eq("snow_layer", "tile.snow.name");
        eq("stone", "tile.stone.name");
        eq("glass_pane", "minecraft:glass_pane.name");
        eq("glass_pane", "minecraft:glassPane.name");
        eq("glass_pane", "tile.glassPane.name.name");
        eq("", ".name");
        eq("", "tile..name");
        eq("iron_bars", "tile.ironBars");
        eq("enchanting_table", "tile.enchantmentTable");
        eq("snow_layer", "tile.snow");
        eq("coal_ore", "tile.oreCoal");
        eq("diamond_ore", "tile.oreDiamond");
        eq("emerald_ore", "tile.oreEmerald");
        eq("gold_ore", "tile.oreGold");
        eq("iron_ore", "tile.oreIron");
        eq("lapis_ore", "tile.oreLapis");
        eq("chest", "tile.chest");
        eq("trapped_chest", "tile.chestTrap");
        eq("note_block", "tile.noteblock");
        eq("jukebox", "tile.jukebox");
        eq("stone_pressure_plate", "tile.stonePressurePlate");
        eq("light_weighted_pressure_plate", "tile.weightedPlate_light");
        eq("heavy_weighted_pressure_plate", "tile.weightedPlate_heavy");
        eq("stone_button", "tile.stoneButton");
        eq("tallgrass", "tile.tallgrass");
        eq("tripwire", "tile.tripWire");
        eq("tripwire_hook", "tile.tripWireSource");
        eq("sunflower", "tile.doublePlant");
        eq("red_mushroom", "tile.red_mushroom");
        eq("brown_mushroom", "tile.brown_mushroom");
        eq("web", "tile.web");
        eq("cactus", "tile.cactus");
        eq("dispenser", "tile.dispenser");
        eq("dropper", "tile.dropper");
        eq("crafting_table", "tile.crafting_table");
        eq("ladder", "tile.ladder");
        eq("rail", "tile.rail");
        eq("lever", "tile.lever");
        eq("pumpkin", "tile.pumpkin");
        eq("melon", "tile.melon");
        eq("tnt", "tile.tnt");
        eq("stone", "tile.stone");
        eq("glass_pane", "minecraft:glass_pane");
        eq("glass_pane", "tile.glass_pane");
        eq("glass_pane", "glass_pane");
        eq("diamond_sword", "minecraft:diamondSword");
        eq("some_block", "tile.someBlock");
        eq("unknown_thing", "unknownThing");
        eq("mod:some_block", "mod:someBlock");
        eq("tnt", "tile.TNT");
        eq("", null);
        eq("", "  ");
        eq("", "tile.");

        Scaffold scaffold = new Scaffold(new Scaffold.Config());
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.glassPane")),
                "glass_pane blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.ironBars")),
                "iron_bars blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.enchantmentTable")),
                "enchanting_table blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.snow")),
                "snow_layer blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.oreCoal")),
                "coal_ore blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.chest")),
                "chest blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.chestTrap")),
                "trapped_chest blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.tnt")),
                "tnt blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.noteblock")),
                "note_block blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.weightedPlate_light")),
                "light weighted pressure plate blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.tripWireSource")),
                "tripwire hook blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.doublePlant")),
                "sunflower blacklisted");
        check(scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.red_mushroom")),
                "red mushroom blacklisted");
        check(!scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.stone")),
                "stone allowed");
        check(!scaffold.blacklisted(ScaffoldBindings.normalizeBlockName("tile.someBlock")),
                "unknown block allowed");
        System.out.println("ScaffoldBindingsTest passed: " + checks + " checks");
    }
}
