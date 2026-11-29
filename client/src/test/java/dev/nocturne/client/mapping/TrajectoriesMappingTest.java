package dev.nocturne.client.mapping;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 弩装填内容物与已发射弹射物分类必须在新旧数据世代都可读取。 */
class TrajectoriesMappingTest {
    @Test
    void componentCrossbowSurfaceResolves() {
        for (String version : new String[]{"1.20.5", "1.21.1", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/item/CrossbowItem", "methods", "isCharged");
            resolved(version, table, "net/minecraft/world/item/ItemStack", "methods", "getOrDefault");
            resolved(version, table, "net/minecraft/world/item/component/ChargedProjectiles", "methods", "contains");
            resolved(version, table, "net/minecraft/world/item/component/ChargedProjectiles", "fields", "EMPTY");
            resolved(version, table, "net/minecraft/core/component/DataComponents", "fields", "CHARGED_PROJECTILES");
            resolved(version, table, "net/minecraft/world/item/Items", "fields", "FIREWORK_ROCKET");
        }
    }

    @Test
    void legacyNbtCrossbowSurfaceResolves() {
        for (String version : new String[]{"1.14.4", "1.20.4"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/item/CrossbowItem", "methods", "isCharged");
            resolved(version, table, "net/minecraft/world/item/ItemStack", "methods", "getTag");
            resolved(version, table, "net/minecraft/world/item/ItemStack", "methods", "of");
            resolved(version, table, "net/minecraft/nbt/CompoundTag", "methods", "getList");
            resolved(version, table, "net/minecraft/nbt/ListTag", "methods", "getCompound");
            resolved(version, table, "net/minecraft/nbt/ListTag", "methods", "size");
        }
    }

    @Test
    void firedProjectileClassificationSurfaceResolves() {
        String[] types = {
                "net/minecraft/world/entity/projectile/hurtingprojectile/AbstractHurtingProjectile",
                "net/minecraft/world/entity/projectile/throwableitemprojectile/Snowball",
                "net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownEgg",
                "net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownEnderpearl",
                "net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownExperienceBottle",
                "net/minecraft/world/entity/projectile/arrow/AbstractArrow",
                "net/minecraft/world/entity/projectile/arrow/ThrownTrident",
                "net/minecraft/world/entity/projectile/hurtingprojectile/WitherSkull",
                "net/minecraft/world/entity/projectile/hurtingprojectile/windcharge/AbstractWindCharge",
                "net/minecraft/world/entity/projectile/FishingHook",
                "net/minecraft/world/entity/projectile/LlamaSpit",
                "net/minecraft/world/entity/projectile/ThrowableProjectile",
        };
        for (String version : new String[]{"1.21.1", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/entity/projectile/Projectile", "methods", "getOwner");
            for (String type : types) {
                resolved(version, table, type, "class", null);
            }
        }
        resolved("1.21.1", load("1.21.1"), "net/minecraft/world/entity/projectile/ThrownPotion", "class", null);
        JsonObject latest = load("26.3");
        resolved("26.3", latest, "net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownSplashPotion", "class", null);
        resolved("26.3", latest, "net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownLingeringPotion", "class", null);
    }

    @Test
    void entityPickabilitySurfaceResolves() {
        for (String version : new String[]{"1.8.9", "1.14.4", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/entity/Entity", "methods", "isAlive");
            resolved(version, table, "net/minecraft/world/entity/Entity", "methods", "isPickable");
        }
    }

    @Test
    void nativeBlockClipSurfaceResolves() {
        for (String version : new String[]{"1.14.4", "1.21.1", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/level/Level", "methods", "clip");
            resolved(version, table, "net/minecraft/world/level/ClipContext", "class", null);
            resolved(version, table, "net/minecraft/world/level/ClipContext$Block", "fields", "COLLIDER");
            resolved(version, table, "net/minecraft/world/level/ClipContext$Fluid", "fields", "NONE");
            resolved(version, table, "net/minecraft/world/level/ClipContext$Fluid", "fields", "ANY");
        }
    }

    private static JsonObject load(String version) {
        InputStream stream = TrajectoriesMappingTest.class.getResourceAsStream("/mappings-" + version + ".json");
        assertNotNull(stream, version + " 映射表不在 classpath");
        return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void resolved(String version, JsonObject table, String owner, String kind, String member) {
        JsonElement classElement = table.getAsJsonObject("classes").get(owner);
        assertNotNull(classElement, version + ": 缺少类 " + owner);
        JsonObject classEntry = classElement.getAsJsonObject();
        assertFalse(classEntry.has("absent") && classEntry.get("absent").getAsBoolean(),
                version + ": 类被标成 absent " + owner);
        if (member == null) {
            return;
        }
        JsonElement entry = classEntry.getAsJsonObject(kind).get(member);
        assertNotNull(entry, version + ": 缺少 " + owner + "#" + member);
        assertFalse(entry.getAsJsonObject().has("absent"),
                version + ": 成员被标成 absent " + owner + "#" + member);
    }
}
