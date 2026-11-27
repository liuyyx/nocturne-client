package dev.nocturne.agent;

import dev.nocturne.client.runtime.FrameListener;
import dev.nocturne.client.runtime.NocturneRuntime;
import dev.nocturne.ui.gl.ModernRenderer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 原生预览必须在游戏绘制上下文仍有效时执行，且帧交换不能再补画一次。 */
class ModernPreviewFrameSourceTest {
    private Object previousBackend;
    private Object previousPending;
    private boolean previousContextDriven;

    @BeforeEach
    void setUp() throws Exception {
        NocturneRuntime.shutdown();
        previousBackend = field("modernBackend").get(null);
        previousPending = field("pendingGraphics").get(null);
        previousContextDriven = field("modernContextDriven").getBoolean(null);
        field("modernBackend").set(null, new ModernRenderer(null, null));
        field("modernContextDriven").setBoolean(null, false);
    }

    @AfterEach
    void tearDown() throws Exception {
        NocturneRuntime.shutdown();
        field("modernBackend").set(null, previousBackend);
        field("pendingGraphics").set(null, previousPending);
        field("modernContextDriven").setBoolean(null, previousContextDriven);
    }

    @Test
    void nativePreviewFramesRunInsideTheContextAndNeverAtTheSwap() {
        // 先出现过帧交换入口，重现正式游戏已有 frameHookSeen=true 的情形。
        NocturneRuntime.onFrame();
        final boolean[] contextAlive = {false};
        List<Boolean> observed = new ArrayList<Boolean>();
        NocturneRuntime.addListener(new FrameListener() {
            @Override public void onFrame() {
                observed.add(contextAlive[0]);
            }
        });

        contextAlive[0] = true;
        OverlayBootstrap.setDrawContext(new Object());
        NocturneRuntime.onDrawFrame();
        OverlayBootstrap.setDrawContext(null);
        contextAlive[0] = false;
        NocturneRuntime.onFrame();

        // 清空单帧对象后也不能重新让帧交换入口驱动；下一帧只在新上下文内绘制。
        contextAlive[0] = true;
        OverlayBootstrap.setDrawContext(new Object());
        NocturneRuntime.onDrawFrame();
        OverlayBootstrap.setDrawContext(null);
        contextAlive[0] = false;
        NocturneRuntime.onFrame();
        assertEquals(Arrays.asList(true, true), observed,
                "每帧必须且只能在原生人物预览可使用上下文的作用域内绘制一次");
    }

    @Test
    void clearingWithoutReceivingAContextKeepsTheSwapFallback() {
        List<String> observed = new ArrayList<String>();
        NocturneRuntime.addListener(new FrameListener() {
            @Override public void onFrame() {
                observed.add("swap");
            }
        });
        OverlayBootstrap.setDrawContext(null);
        NocturneRuntime.onFrame();
        NocturneRuntime.onDrawFrame();
        assertEquals(Arrays.asList("swap"), observed,
                "没有收到游戏上下文的 GL 后端仍须保留帧交换驱动");
    }

    private static Field field(String name) throws Exception {
        Field field = OverlayBootstrap.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
