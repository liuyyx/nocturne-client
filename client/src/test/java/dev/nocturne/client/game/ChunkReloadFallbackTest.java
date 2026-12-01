package dev.nocturne.client.game;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 26.2+ 没有 LevelRenderer#allChanged 时，区块重建必须走 invalidateCompiledGeometry。 */
class ChunkReloadFallbackTest {

    @BeforeEach
    void setUp() {
        FakeMinecraft.reset();
    }

    @AfterEach
    void tearDown() {
        FakeMinecraft.reset();
    }

    @Test
    void fallsBackToInvalidateCompiledGeometryWhenAllChangedIsAbsent() {
        FakeMinecraft minecraft = FakeMinecraft.instance;
        minecraft.level = new Object();
        minecraft.options = new Object();
        minecraft.blockColors = new Object();
        FakeCamera camera = new FakeCamera();
        FakeLevelRenderer renderer = new FakeLevelRenderer();
        minecraft.levelRenderer = renderer;
        minecraft.gameRenderer = new FakeGameRenderer(camera);

        GameBridge bridge = new GameBridge(null, new TestMapping(FakeMinecraft.class));

        assertTrue(bridge.reloadChunks(), "the modern invalidation entry must report success");
        assertTrue(renderer.invalidated, "allChanged is absent, so the fallback must have run");
        assertSame(camera, renderer.camera);
        assertSame(minecraft.level, renderer.level);
        assertSame(minecraft.options, renderer.options);
        assertSame(minecraft.blockColors, renderer.blockColors);
    }

    public static final class FakeLevelRenderer {
        private boolean invalidated;
        private Object level;
        private Object options;
        private Object camera;
        private Object blockColors;

        public void invalidateCompiledGeometry(Object level, Object options,
                                               Object camera, Object blockColors) {
            this.invalidated = true;
            this.level = level;
            this.options = options;
            this.camera = camera;
            this.blockColors = blockColors;
        }
    }

    public static final class FakeGameRenderer {
        private final Object camera;

        FakeGameRenderer(Object camera) {
            this.camera = camera;
        }

        public Object mainCamera() {
            return camera;
        }
    }

    public static final class FakeCamera {
    }
}
