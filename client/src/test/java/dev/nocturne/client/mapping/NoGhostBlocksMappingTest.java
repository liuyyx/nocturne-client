package dev.nocturne.client.mapping;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** No Ghost Blocks 必须能识别本地服务器并调用原方块的破坏效果。 */
class NoGhostBlocksMappingTest {
    @Test
    void destroyGateSurfaceResolvesAcrossGenerations() {
        for (String version : new String[]{"1.8.9", "1.14.4", "1.21.1", "26.3"}) {
            JsonObject table = load(version);
            resolved(version, table, "net/minecraft/client/Minecraft", "methods", "isLocalServer");
            resolved(version, table, "net/minecraft/world/level/block/Block", "methods", "playerWillDestroy");
        }
    }

    private static JsonObject load(String version) {
        InputStream stream = NoGhostBlocksMappingTest.class.getResourceAsStream("/mappings-" + version + ".json");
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
