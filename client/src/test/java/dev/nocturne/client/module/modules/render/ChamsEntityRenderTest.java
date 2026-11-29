package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.NocturneClient;
import dev.nocturne.client.TestSupport;
import dev.nocturne.client.event.EntityRenderEvent;
import dev.nocturne.client.game.FakeMinecraft;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.game.TestMapping;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.render.RenderCapabilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chams 的真实实体入口必须成对关闭/恢复深度，停用也不能遗留穿透状态。 */
class ChamsEntityRenderTest {
    static final class Player {
    }

    private static final class Capabilities implements RenderCapabilities {
        boolean depth = true;

        @Override
        public void depthTest(boolean enabled) {
            depth = enabled;
        }

        @Override
        public Boolean depthTestEnabled() {
            return Boolean.valueOf(depth);
        }

        @Override
        public void texture2d(boolean enabled) {
        }

        @Override
        public void color(int argb) {
        }

        @Override
        public void polygonOffset(boolean enabled) {
        }

        @Override
        public int[] frameSize() {
            return new int[]{800, 600};
        }

        @Override
        public boolean readPixels(int width, int height, int[] out) {
            return false;
        }
    }

    private NocturneClient client;
    private ChamsModule module;
    private Player player;
    private Capabilities capabilities;

    @BeforeEach
    void setUp() {
        TestSupport.resetClient();
        FakeMinecraft.reset();
        client = NocturneClient.boot(null);
        player = new Player();
        FakeMinecraft.instance.player = player;
        GameBridge bridge = new GameBridge(null, new TestMapping(FakeMinecraft.class)
                .classOverride(ClassType.PLAYER, Player.class));
        client.setGameBridge(bridge);
        capabilities = new Capabilities();
        client.setRenderCapabilities(capabilities);
        module = (ChamsModule) client.modules().get("Chams");
        client.modules().setActive(true);
        module.setEnabled(true);
    }

    @AfterEach
    void tearDown() {
        module.setEnabled(false);
        TestSupport.resetClient();
        FakeMinecraft.reset();
    }

    @Test
    void preAndPostRestoreTheOriginalDepthState() {
        client.events().post(new EntityRenderEvent(player, false));
        assertFalse(capabilities.depth, "实体 pre 应关闭深度以显示被遮挡模型");
        client.events().post(new EntityRenderEvent(player, true));
        assertTrue(capabilities.depth, "实体 post 必须恢复进入前的开启状态");

        capabilities.depth = false;
        client.events().post(new EntityRenderEvent(player, false));
        client.events().post(new EntityRenderEvent(player, true));
        assertFalse(capabilities.depth, "原本关闭时不能擅自重新开启");
    }

    @Test
    void disablingInsideTheEntityPassStillRestoresDepth() {
        client.events().post(new EntityRenderEvent(player, false));
        assertFalse(capabilities.depth);
        module.setEnabled(false);
        assertTrue(capabilities.depth, "停用后即使收不到 post 也不能遗留深度关闭");
    }
}
