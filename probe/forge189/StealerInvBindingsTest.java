package nocturne;

import nocturne.player.InvManager;
import nocturne.player.Stealer;

/** Pure Java 8 checks for Forge Stealer/InvManager binding mapping and classification. */
public final class StealerInvBindingsTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void eq(String expected, String raw) {
        String actual = StealerBindings.normalizeItemName(raw);
        check(expected.equals(actual), raw + " -> " + actual + " expected " + expected);
    }

    public static void main(String[] args) {
        eq("ender_pearl", "item.enderPearl");
        eq("ender_pearl", "item.ender_pearl");
        eq("ender_pearl", "enderpearl");
        eq("water_bucket", "item.bucketWater");
        eq("water_bucket", "item.bucketwater");
        eq("water_bucket", "item.water_bucket");
        eq("lava_bucket", "item.lavaBucket");
        eq("fishing_rod", "item.fishingRod");
        eq("diamond_sword", "item.diamond_sword");
        eq("diamond_sword", "minecraft:diamondSword");
        eq("golden_apple", "item.goldenApple");
        eq("golden_apple", "minecraft:golden_apple");
        eq("stone", "tile.stone");
        eq("baked_potato", "item.bakedPotato");
        eq("", null);
        eq("", "   ");

        InventoryCapabilities.Item bucket = new InventoryCapabilities.Item(false, 3, 16, 0,
                "item.bucketWater", "bucket_water", "label", false, true, true, "sword");
        StealerCapabilities.ItemView view = StealerBindings.itemView(bucket);
        check(!view.empty && view.count == 3 && view.maxStack == 16, "stealer item count/max");
        check("water_bucket".equals(view.rawName), "stealer canonical rawName");
        check("water_bucket:0".equals(view.itemKey), "stealer item key includes damage");
        check(view.foodItem && view.potionItem, "stealer explicit food/potion flags");
        check("sword".equals(view.gearKind), "stealer explicit gear kind");
        check(view.explicitFlags, "stealer explicit flags marker");
        check(!view.blockItem, "stealer block flag");

        InventoryCapabilities.Item damaged = new InventoryCapabilities.Item(false, 1, 1, 7,
                "item.custom_tool", "custom_tool", "label", false, false, false, "pickaxe");
        StealerCapabilities.ItemView damagedView = StealerBindings.itemView(damaged);
        check("custom_tool".equals(damagedView.rawName), "canonical item name preserved");
        check("custom_tool:7".equals(damagedView.itemKey), "damage separates room keys");
        check("pickaxe".equals(damagedView.gearKind), "explicit modded gear kind");
        check(damagedView.explicitFlags, "modded item explicit flags marker");

        InventoryCapabilities.Item realSword = new InventoryCapabilities.Item(false, 1, 1, 0,
                "item.swordDiamond", "sword_diamond", "label", false, false, false, "sword");
        StealerCapabilities.ItemView realSwordView = StealerBindings.itemView(realSword);
        check(realSwordView.explicitFlags, "real item explicit flags");
        check("sword".equals(realSwordView.gearKind), "real item gearKind=sword preserved");
        check(realSwordView.rawName.equals(StealerBindings.normalizeItemName(realSword.name)),
                "real normalized item name used");
        check(StealerPresenter.kindOf(realSwordView, realSwordView.rawName)
                == Stealer.Kind.SWORD, "real explicit sword classified by gearKind");
        InventoryCapabilities.Item customSword = new InventoryCapabilities.Item(false, 1, 1, 0,
                "item.customTool", "custom_tool", "label", false, false, false, "sword");
        StealerCapabilities.ItemView customSwordView = StealerBindings.itemView(customSword);
        check(StealerPresenter.kindOf(customSwordView, customSwordView.rawName)
                == Stealer.Kind.SWORD, "custom name explicit gearKind=sword");
        check(InvManagerPresenter.category(InvManagerBindings.slotView(customSword),
                customSword.name) == 0, "custom name explicit gear category=0");

        StealerCapabilities.ItemView empty = StealerBindings.itemView(
                InventoryCapabilities.Item.EMPTY);
        check(empty.empty && empty.count == 0 && "".equals(empty.rawName), "stealer empty view");
        check(!empty.foodItem && !empty.potionItem && "other".equals(empty.gearKind),
                "stealer empty flags");
        check(empty.explicitFlags, "stealer empty explicit flags marker");

        InventoryCapabilities.Item sword = new InventoryCapabilities.Item(false, 1, 1, 0,
                "item.diamond_sword", "diamond_sword", "label", false, true, true, "sword");
        InvManagerCapabilities.SlotView slot = InvManagerBindings.slotView(sword);
        check(!slot.empty && slot.count == 1 && slot.maxStack == 1 && slot.damage == 0,
                "invmanager slot values");
        check("diamond_sword".equals(slot.rawName), "invmanager runtime rawName preserved");
        check(slot.foodItem && slot.potionItem && "sword".equals(slot.gearKind),
                "invmanager explicit flags");
        check(slot.explicitFlags, "invmanager explicit flags marker");
        check(InvManagerBindings.slotView(InventoryCapabilities.Item.EMPTY).empty,
                "invmanager empty slot");
        check(InvManagerBindings.slotView(InventoryCapabilities.Item.EMPTY).explicitFlags,
                "invmanager empty explicit flags marker");

        check(InvManagerBindings.logicalSlot(0) == 0, "click slot 0 logical unchanged");
        check(InvManagerBindings.logicalSlot(8) == 8, "click slot 8 logical unchanged");
        check(InvManagerBindings.logicalSlot(36) == 0, "menu hotbar slot 36 -> logical 0");
        check(InvManagerBindings.logicalSlot(44) == 8, "menu hotbar slot 44 -> logical 8");
        check(InvManagerBindings.logicalSlot(9) == 9, "menu main slot 9 unchanged");
        check(InvManagerBindings.logicalSlot(35) == 35, "menu main slot 35 unchanged");

        check(StealerPresenter.kindOf(new StealerCapabilities.ItemView(false, 1, 1,
                "custom", false, "k", false, false, "sword", true), "custom")
                == Stealer.Kind.SWORD, "stealer explicit gear kind");
        check(StealerPresenter.kindOf(new StealerCapabilities.ItemView(false, 1, 1,
                "diamond_axe", false, "k"), "diamond_axe")
                == Stealer.Kind.AXE, "stealer name fallback kind");
        check(StealerPresenter.kindOf(new StealerCapabilities.ItemView(false, 1, 1,
                "diamond_sword", false, "k", false, false, "other", true), "diamond_sword")
                == Stealer.Kind.OTHER, "explicit other gear does not name fallback");

        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "potato", 0, false, true, false, "other", true), "potato") == 1,
                "invmanager explicit food category");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "weird_drink", 0, false, false, true, "other", true), "weird_drink") == 3,
                "invmanager explicit potion category");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 1,
                "custom", 0, false, false, false, "sword", true), "custom") == 0,
                "invmanager explicit gear category");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "stone", 0, true, false, false, "other", true), "stone") == 2,
                "invmanager block category");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "diamond_sword", 0, false, false, false, "other", true), "diamond_sword") == 4,
                "explicit other gear does not name fallback");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "apple", 0, false, false, false, "other", true), "apple") == 4,
                "explicit false food does not name fallback");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "diamond_sword", 0, false), "diamond_sword") == 0,
                "invmanager name fallback gear");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "apple", 0, false), "apple") == 1,
                "invmanager name fallback food");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "potion", 0, false), "potion") == 3,
                "invmanager name fallback potion");
        check(InvManagerPresenter.category(new InvManagerCapabilities.SlotView(false, 1, 64,
                "stick", 0, false), "stick") == 4,
                "invmanager other category");

        check(("[Nocturne] stealer menu open rows=3 title=Chest key=container.chest"
                + " chestCount=1 invCount=0").equals(StealerBindings.formatLog(
                        "[Nocturne] stealer menu open rows=3 title=Chest chestCount=1 invCount=0",
                        "container.chest")), "Forge menu open key log");
        check(("[Nocturne] stealer menu open rows=3 title=Chest key=?"
                + " chestCount=0 invCount=0").equals(StealerBindings.formatLog(
                        "[Nocturne] stealer menu open rows=3 title=Chest chestCount=0 invCount=0",
                        null)), "Forge missing key fallback");
        check(InvManager.Stack.empty().isEmpty(), "pure model sanity");
        System.out.println("StealerInvBindingsTest passed: " + checks + " checks");
    }
}
