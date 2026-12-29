package nocturne;

import net.minecraft.*;

/** 1.21.1 intermediary class/method checks for explicit inventory classification. */
public final class InventoryBindingsTest {
    private static int checks;

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            throw new AssertionError(label);
        }
    }

    public static void main(String[] args) throws Exception {
        check("armor".equals(InventoryBindings.gearKind(class_1738.class)), "armor");
        check("sword".equals(InventoryBindings.gearKind(class_1829.class)), "sword");
        check("pickaxe".equals(InventoryBindings.gearKind(class_1810.class)), "pickaxe");
        check("axe".equals(InventoryBindings.gearKind(class_1743.class)), "axe");
        check("shovel".equals(InventoryBindings.gearKind(class_1821.class)), "shovel");
        check("bow".equals(InventoryBindings.gearKind(class_1753.class)), "bow");
        check("other".equals(InventoryBindings.gearKind(class_1792.class)), "other");
        check(InventoryBindings.potionItem(class_1812.class), "potion item");
        check(!InventoryBindings.potionItem(class_1792.class), "non-potion item");
        check(class_9334.class.getField("field_50075").getGenericType()
                .getTypeName().contains("class_4174"), "food component type");
        check(class_1799.class.getMethod("method_57826", class_9331.class) != null,
                "stack component contains");
        check(class_1799.class.getMethod("method_57824", class_9331.class) != null,
                "stack component getter");
        System.out.println("InventoryBindingsTest passed: " + checks + " checks");
    }
}
