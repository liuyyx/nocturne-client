package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.game.FakeMinecraft;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.mapping.Mapping;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 晚 attach/晚映射发布后，退服点能力必须能从未可用恢复。 */
class LogoutSpotsAvailabilityTest {
    private static final class LateMapping implements Mapping {
        private boolean present;

        @Override
        public String describe() {
            return "late-mapping";
        }

        @Override
        public String className(ClassType type) {
            return type == ClassType.MINECRAFT ? FakeMinecraft.class.getName() : type.canonicalName();
        }

        @Override
        public String methodName(ClassType owner, String canonicalName, String descriptor) {
            return canonicalName;
        }

        @Override
        public String fieldName(ClassType owner, String canonicalName) {
            return canonicalName;
        }

        @Override
        public boolean isIdentity() {
            return false;
        }

        @Override
        public boolean isClassAbsent(ClassType type) {
            return type == ClassType.CLIENTBOUND_PLAYER_INFO_REMOVE && !present;
        }

        @Override
        public boolean isMemberAbsent(ClassType owner, String canonicalName) {
            return owner == ClassType.CLIENTBOUND_PLAYER_INFO_REMOVE
                    && "profileIds".equals(canonicalName) && !present;
        }
    }

    @Test
    void retriesUntilTheRemovalPacketBecomesAvailable() {
        LateMapping mapping = new LateMapping();
        GameBridge bridge = new GameBridge(null, mapping);
        LogoutSpotsModule module = new LogoutSpotsModule();
        assertFalse(module.available(null), "没有桥接时不能报告能力可用");
        assertFalse(module.available(bridge));
        assertFalse(module.available(bridge), "首次缺失不能错误变成可用");
        mapping.present = true;
        assertTrue(module.available(bridge), "映射发布后必须自动恢复");
        assertTrue(module.available(bridge));
        assertFalse(module.available(null));
    }
}
