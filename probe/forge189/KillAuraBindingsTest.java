package nocturne;

import java.util.HashMap;
import java.util.Map;
import nocturne.combat.KillAura;

/** Pure Java 8 checks for Forge 1.8.9 KillAuraBindings helpers (no Minecraft). */
public final class KillAuraBindingsTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void category(boolean player, boolean villager, boolean water,
            boolean animal, boolean ambient, boolean monster, KillAura.Category expected) {
        KillAura.Category actual = KillAuraBindings.categoryOf(player, villager, water,
                animal, ambient, monster);
        check(actual == expected, "category expected " + expected + " got " + actual);
    }

    public static void main(String[] args) {
        category(false, false, false, false, false, false, KillAura.Category.OTHER);
        category(false, false, false, false, false, true, KillAura.Category.MONSTER);
        category(false, false, false, false, true, true, KillAura.Category.AMBIENT);
        category(false, false, false, true, true, true, KillAura.Category.ANIMAL);
        category(false, false, true, true, true, true, KillAura.Category.WATER);
        category(false, true, true, true, true, true, KillAura.Category.VILLAGER);
        category(true, true, true, true, true, true, KillAura.Category.PLAYER);

        Map<String, String> empty = new HashMap<String, String>();
        check(KillAuraBindings.productMode(true, empty), "product with settings and no env");
        check(!KillAuraBindings.productMode(false, empty), "legacy without settings");
        check(!KillAuraBindings.legacyEnvMode(empty), "empty env is product");
        Map<String, String> legacy = new HashMap<String, String>();
        legacy.put("NOCTURNE_KILLAURA", "1");
        check(KillAuraBindings.legacyEnvMode(legacy), "NOCTURNE_KILLAURA forces legacy");
        check(!KillAuraBindings.productMode(true, legacy), "env forces legacy over settings");
        legacy.clear();
        legacy.put("NOCTURNE_FIXTURE", "1");
        check(KillAuraBindings.legacyEnvMode(legacy), "fixture forces legacy");
        legacy.clear();
        legacy.put("NOCTURNE_KA_DEBUG", "1");
        check(KillAuraBindings.legacyEnvMode(legacy), "KA debug forces legacy");
        check(!KillAuraBindings.productMode(true, legacy), "KA debug legacy gating");
        legacy.clear();
        legacy.put("NOCTURNE_KA_ESP_MODE", "deobf");
        check(KillAuraBindings.legacyEnvMode(legacy), "KA env ESP mode forces legacy");
        legacy.put("NOCTURNE_KA_DEBUG", "");
        legacy.remove("NOCTURNE_KA_ESP_MODE");
        check(!KillAuraBindings.legacyEnvMode(legacy), "empty KA env ignored");
        check(KillAuraBindings.productMode(true, legacy), "empty KA env stays product");

        check(KillAuraBindings.clamp(-1.0f) == 0.0f, "clamp low");
        check(KillAuraBindings.clamp(2.0f) == 1.0f, "clamp high");
        check(KillAuraBindings.clamp(0.25f) == 0.25f, "clamp mid");
        check(KillAuraBindings.blend(0xFF000000, 0xFF000000, 0.5f) == 0xFF000000,
                "blend black");
        check(KillAuraBindings.blend(0xFFFF0000, 0xFF0000FF, 0.0f) == 0xFFFF0000,
                "blend first");
        check(KillAuraBindings.blend(0xFFFF0000, 0xFF0000FF, 1.0f) == 0xFF0000FF,
                "blend second");
        check(KillAuraBindings.blend(0xFFFF0000, 0xFF0000FF, 0.5f) == 0xFF800080,
                "blend midpoint");
        System.out.println("KillAuraBindingsTest passed: " + checks + " checks");
    }
}
