package dev.nocturne.client.mapping;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Block ESP 的真实轮廓和双箱连接面必须跨代表世代存在。 */
class BlockEspMappingTest {
    @Test
    void outlineShapeSurfaceResolves() {
        for (String version : new String[]{"1.14.4", "1.21.1", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/level/block/state/BlockState", "methods", "getShape");
            resolved(version, table, "net/minecraft/world/phys/shapes/VoxelShape", "methods", "bounds");
        }
    }

    @Test
    void connectedChestSurfaceResolves() {
        for (String version : new String[]{"1.14.4", "1.21.1", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/level/block/ChestBlock", "fields", "TYPE");
            resolved(version, table, "net/minecraft/world/level/block/ChestBlock", "fields", "FACING");
            resolved(version, table, "net/minecraft/world/level/block/state/BlockState", "methods", "getValue");
            resolved(version, table, "net/minecraft/core/Direction", "methods", "getClockWise");
            resolved(version, table, "net/minecraft/core/Direction", "methods", "getCounterClockWise");
            resolved(version, table, "net/minecraft/core/Direction", "methods", "getStepX");
            resolved(version, table, "net/minecraft/core/Direction", "methods", "getStepZ");
        }
        resolved("26.3", load("26.3"), "net/minecraft/world/level/block/ChestBlock", "methods", "getConnectedBlockPos");
    }

    @Test
    void worldVerticalBoundsResolve() {
        for (String version : new String[]{"1.21.1", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/world/level/LevelHeightAccessor", "methods", "getMinY");
            resolved(version, table, "net/minecraft/world/level/LevelHeightAccessor", "methods", "getMaxY");
        }
    }

    private static JsonObject load(String version) {
        InputStream stream = BlockEspMappingTest.class.getResourceAsStream("/mappings-" + version + ".json");
        assertNotNull(stream, version + " 映射表不在 classpath");
        return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void resolved(String version, JsonObject table, String owner, String kind, String member) {
        JsonElement classElement = table.getAsJsonObject("classes").get(owner);
        assertNotNull(classElement, version + ": 缺少类 " + owner);
        JsonObject classEntry = classElement.getAsJsonObject();
        assertFalse(classEntry.has("absent") && classEntry.get("absent").getAsBoolean(),
                version + ": 类被标成 absent " + owner);
        JsonElement entry = classEntry.getAsJsonObject(kind).get(member);
        assertNotNull(entry, version + ": 缺少 " + owner + "#" + member);
        assertFalse(entry.getAsJsonObject().has("absent"),
                version + ": 成员被标成 absent " + owner + "#" + member);
    }
}
