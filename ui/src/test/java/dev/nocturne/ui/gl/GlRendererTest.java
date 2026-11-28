package dev.nocturne.ui.gl;

import dev.nocturne.ui.render.Color;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 {@link GlRenderer} 的图元构造契约：矩形/圆角矩形/描边的立即模式调用次数与图元模式，
 * 退化输入的短路行为，文本绘制是否正确走 {@link TextRenderer} 接缝，以及矩阵接管/裁剪开关的
 * <b>有序</b>序列（仅计数会漏掉「glOrtho 跑错矩阵模式」「popClip 不关裁剪」这类缺陷）。
 */
class GlRendererTest {

    /** 测试替身：捕获文本绘制调用，使接缝可在没有真实字体的情况下被断言 */
    static final class RecordingText implements TextRenderer {
        /** 已绘制的文本内容列表，按调用顺序累积 */
        final List<String> drawn = new ArrayList<String>();

        @Override
        public void draw(String text, float x, float y, float size, Color color) {
            drawn.add(text);
        }

        @Override
        public float width(String text, float size) {
            return text.length() * size;
        }

        @Override
        public float height(float size) {
            return size;
        }
    }

    /**
     * 缺少矩阵控制句柄的 GL 替身：其余调用转发给 {@link FakeGl} 以便观察。
     *
     * <p>用于验证「beginFrame 因缺少 glMatrixMode/glOrtho 提前返回」时，
     * {@code endFrame} 仍必须清理已打开的裁剪（C-05：裁剪泄漏与矩阵泄漏是两条独立路径）。
     */
    public static final class FakeGlNoMatrix {
        public static void glColor4f(float r, float g, float b, float a) {
            FakeGl.glColor4f(r, g, b, a);
        }

        public static void glBegin(int mode) {
            FakeGl.glBegin(mode);
        }

        public static void glEnd() {
            FakeGl.glEnd();
        }

        public static void glVertex2f(float x, float y) {
            FakeGl.glVertex2f(x, y);
        }

        public static void glLineWidth(float width) {
            FakeGl.glLineWidth(width);
        }

        public static void glEnable(int cap) {
            FakeGl.glEnable(cap);
        }

        public static void glDisable(int cap) {
            FakeGl.glDisable(cap);
        }

        public static void glGetIntegerv(int target, int[] out) {
            FakeGl.glGetIntegerv(target, out);
        }

        public static void glScissor(int x, int y, int width, int height) {
            FakeGl.glScissor(x, y, width, height);
        }
    }

    /** 每个用例新建的被测渲染器 */
    private GlRenderer renderer;
    /** 与 {@code renderer} 共享的文本接缝替身 */
    private RecordingText text;

    /** 每个用例前重置 {@link FakeGl} 计数并重建渲染器，避免用例间状态泄漏 */
    @BeforeEach
    void setUp() {
        FakeGl.reset();
        text = new RecordingText();
        renderer = new GlRenderer(GlApi.bind(FakeGl.class), text);
    }

    /** 游戏把活动单元留在 1 时，本帧切到 0 后必须在帧末还原，避免游戏缓存与真实状态脱钩。 */
    @Test
    void endFrameRestoresGameActiveTextureUnit() {
        GL11.reset();
        GL11.activeTexture = GlApi.GL_TEXTURE0 + 1;

        renderer.beginFrame();
        assertEquals(GlApi.GL_TEXTURE0, GL11.activeTexture, "绘制统一在 0 号单元上传图集");

        renderer.endFrame();
        assertEquals(GlApi.GL_TEXTURE0 + 1, GL11.activeTexture,
                "帧末必须还原游戏进入前的活动单元");
    }

    /** 实心矩形发出四个顶点并留在批次里；连续矩形共用同一个批次（合批） */
    @Test
    void rectDrawsOneQuad() {
        renderer.rect(0f, 0f, 10f, 10f, Color.WHITE);
        assertEquals(1, FakeGl.beginCalls);
        assertEquals(4, FakeGl.vertexCalls);
        assertEquals(0, FakeGl.endCalls, "the batch stays open until a state change or endFrame");

        renderer.rect(20f, 0f, 10f, 10f, Color.WHITE);
        assertEquals(1, FakeGl.beginCalls, "consecutive quads share one batch");
        assertEquals(8, FakeGl.vertexCalls);

        renderer.endFrame();
    }

    /** 宽或高为 0、以及颜色为 null 的退化矩形都应被跳过，不产生任何图元 */
    @Test
    void degenerateRectsAreSkipped() {
        renderer.rect(0f, 0f, 0f, 10f, Color.WHITE);
        renderer.rect(0f, 0f, 10f, 0f, Color.WHITE);
        renderer.rect(0f, 0f, 10f, 10f, null);
        assertEquals(0, FakeGl.beginCalls);
    }

    /** 圆角半径为 0 时退化为普通四边形，只发一次图元而非分带绘制 */
    @Test
    void roundedRectFallsBackToAPlainRectWhenRadiusIsTiny() {
        renderer.roundedRect(0f, 0f, 20f, 20f, 0f, Color.WHITE);
        assertEquals(1, FakeGl.beginCalls, "a square corner is just a quad");
        assertEquals(4, FakeGl.vertexCalls);
    }

    /** 圆角矩形由 3 条带状四边形 + 4 个角的扇形组成；合批后是「四边形批次 + 扇形批次」两次 */
    @Test
    void roundedRectBuildsBandsAndFans() {
        FakeGl.viewport = new int[]{0, 0, 800, 600};
        renderer.beginFrame();
        renderer.roundedRect(0f, 0f, 40f, 20f, 4f, Color.WHITE);
        // 3 条带合进一个 QUADS 批次；4 个角各自一个 TRIANGLE_FAN（fan 不能跨角合批）
        assertEquals(5, FakeGl.beginCalls);
        assertTrue(FakeGl.vertexCalls > 12, "corners add fan vertices");
        renderer.endFrame();
        assertEquals(5, FakeGl.endCalls);
    }

    /** 描边使用 {@code GL_LINE_LOOP} 图元并发出四个顶点 */
    @Test
    void outlineUsesLineLoop() {
        renderer.outline(0f, 0f, 10f, 10f, 1f, Color.WHITE);
        assertEquals(GlApi.GL_LINE_LOOP, FakeGl.lastBeginMode);
        assertEquals(4, FakeGl.vertexCalls);
    }

    /** 任意线使用 GL_LINES，两个顶点，并恢复默认线宽避免污染游戏。 */
    @Test
    void lineUsesLinesAndRestoresWidth() {
        assertTrue(renderer.line(0f, 0f, 10f, 10f, 2.5f, Color.WHITE));
        assertEquals(GlApi.GL_LINES, FakeGl.lastBeginMode);
        assertEquals(2, FakeGl.vertexCalls);
        assertEquals(1f, FakeGl.lastLineWidth, 1.0e-3);
        assertEquals(2, FakeGl.lineWidthCalls);
    }

    @Test
    void lineWithoutMatrixControlReturnsFalse() {
        GlRenderer bare = new GlRenderer(GlApi.bind(FakeGlNoMatrix.class), null);
        assertFalse(bare.line(0f, 0f, 10f, 10f, 1f, Color.WHITE));
        assertEquals(0, FakeGl.lineWidthCalls);
    }

    @Test
    void nullColorLineReturnsFalse() {
        assertFalse(renderer.line(0f, 0f, 10f, 10f, 1f, null));
        assertEquals(0, FakeGl.beginCalls);
    }

    /** 文本经接缝转发且宽度可计算；空字符串被跳过，不新增绘制记录 */
    @Test
    void textGoesThroughTheSeam() {
        renderer.text("hello", 1f, 2f, 14f, Color.WHITE);
        assertEquals(1, text.drawn.size());
        assertEquals("hello", text.drawn.get(0));
        assertEquals(70f, renderer.textWidth("hello", 14f), 1e-3);

        renderer.text("", 0f, 0f, 14f, Color.WHITE);
        assertEquals(1, text.drawn.size(), "empty text is skipped");
    }

    /** 游戏字体改变纹理状态前必须结束几何批次，否则固定管线直接报 GL_INVALID_OPERATION。 */
    @Test
    void textClosesPendingGeometryBatch() {
        renderer.rect(0f, 0f, 10f, 10f, Color.WHITE);
        assertEquals(0, FakeGl.endCalls);

        renderer.text("10.0", 1f, 2f, 10f, Color.WHITE);

        assertEquals(1, FakeGl.endCalls);
        assertEquals(1, text.drawn.size());
        renderer.endFrame();
    }

    /** 接缝为 null 时不抛异常，文本宽度回退到按字号推算的估算值 */
    @Test
    void nullTextRendererIsTolerated() {
        GlRenderer bare = new GlRenderer(GlApi.bind(FakeGl.class), null);
        bare.text("ignored", 0f, 0f, 12f, Color.WHITE);
        assertEquals(24f, bare.textWidth("abcd", 12f), 1e-3);
    }

    /**
     * beginFrame 接管坐标系：按当前视口建立 y 轴向下的正交投影，并把会遮挡 UI 的 GL 能力关掉。
     *
     * <p>这是固定管线路径能看见东西的前提——帧交换点处的矩阵仍属于游戏，
     * 不接管就会把整个 GUI 送到裁剪空间之外。
     *
     * <p>断言范围不止次数：{@code glOrtho} 与 {@code glLoadIdentity} 必须发生在
     * {@code GL_PROJECTION} 模式下（L-01：仅记录「最后目标」无法发现模式写错）。
     */
    @Test
    void beginFrameEstablishesOrthographicProjection() {
        FakeGl.viewport = new int[]{0, 0, 1280, 720};
        renderer.beginFrame();

        // 物理 1280x720 → uiScale=1（按设计高度 540 向下取整：720/540=1）→ 逻辑 1280x720。
        // width()/height() 返回的是**逻辑**尺寸：它与 ortho、与所有绘制坐标同源，
        // 输入层的鼠标换算（surface/window）也因此自动跟随，不需要各自处理缩放。
        assertEquals(1, renderer.scale());
        assertEquals(1280, renderer.width());
        assertEquals(720, renderer.height());
        // 投影矩阵被压入并重置后切回模型视图；随后复位纹理矩阵（游戏会留下非单位阵）
        // 再切回模型视图。四次切换说明矩阵栈与纹理矩阵都被接管。
        assertEquals(4, FakeGl.matrixModeCalls);
        assertEquals(GlApi.GL_MODELVIEW, FakeGl.lastMatrixMode);
        assertEquals(1, FakeGl.orthoCalls);
        // 矩阵模式的有序序列：PROJECTION → MODELVIEW → TEXTURE → MODELVIEW
        assertEquals(java.util.Arrays.asList(GlApi.GL_PROJECTION, GlApi.GL_MODELVIEW,
                        GlApi.GL_TEXTURE, GlApi.GL_MODELVIEW),
                FakeGl.matrixModeSequence);
        // glLoadIdentity 与 glOrtho 都必须发生在已切到投影矩阵之后
        for (int i : FakeGl.indicesMatchingPrefix("ortho@")) {
            assertEquals(GlApi.GL_PROJECTION, FakeGl.modeOfEvent(FakeGl.events.get(i)),
                    "glOrtho must run under GL_PROJECTION");
        }
        assertTrue(FakeGl.hasEvent("loadIdentity@" + GlApi.GL_PROJECTION),
                "projection matrix must be reset before glOrtho");
        assertTrue(FakeGl.hasEvent("loadIdentity@" + GlApi.GL_MODELVIEW),
                "model view matrix must be reset after switching back");
        // 下边界 = 逻辑高、上边界 = 0：y 轴因此向下增长，与屏幕坐标一致
        assertArrayEquals(new double[]{0d, 1280d, 720d, 0d, -1d, 1d}, FakeGl.lastOrtho, 1e-6);

        renderer.endFrame();
        // 还原同样切换两次（投影 + 模型视图）：本帧共 4 + 2 = 6 次
        assertEquals(6, FakeGl.matrixModeCalls);
        assertEquals(FakeGl.pushMatrixCalls, FakeGl.popMatrixCalls, "matrix push/pop must balance");
    }

    /**
     * UI 缩放随屏幕高度增长，且小窗保持 1 倍（不缩小）。
     *
     * <p>界面元素都是固定像素尺寸，2K/4K 屏上不缩放就会"十分小"——这条把缩放规则钉住：
     * 逻辑尺寸 = 物理 / uiScale，且 uiScale 只放大不缩小。
     */
    @Test
    void uiScaleGrowsWithResolutionAndNeverShrinks() {
        FakeGl.viewport = new int[]{0, 0, 640, 400};
        renderer.beginFrame();
        assertEquals(1, renderer.scale(), "小窗保持 1 倍");
        assertEquals(640, renderer.width());
        assertEquals(400, renderer.height());
        renderer.endFrame();

        FakeGl.viewport = new int[]{0, 0, 2560, 1440};
        renderer.beginFrame();
        assertEquals(2, renderer.scale(), "1440p 放大 2 倍（设计高度 540 向下取整）");
        assertEquals(1280, renderer.width());
        assertEquals(720, renderer.height());
        renderer.endFrame();
    }

    /**
     * 手动缩放覆盖自动值——界面里的 {@code =} / {@code -} 走的就是这条路。
     *
     * <p>断言逻辑尺寸也跟着变，而不是只有 {@code scale()} 的返回值：布局、ortho、鼠标换算三者
     * 如果不同源，界面会一半按新倍率画、一半按旧倍率排（历史上"改了缩放却完全不可见"就是这么来的）。
     */
    @Test
    void scaleOverrideReplacesAutomaticValue() {
        FakeGl.viewport = new int[]{0, 0, 1280, 720};
        renderer.beginFrame();
        assertEquals(1, renderer.scale(), "自动值：1280x720 按设计高度 540 向下取整得 1");
        assertEquals(1280, renderer.width());
        renderer.endFrame();

        renderer.setScaleOverride(6);
        renderer.beginFrame();
        assertEquals(6, renderer.scale(), "手动值压过自动值");
        assertEquals(213, renderer.width(), "逻辑宽 = 物理 1280 / 6（向下取整）");
        assertEquals(120, renderer.height());
        renderer.endFrame();

        renderer.setScaleOverride(99);
        renderer.beginFrame();
        assertEquals(8, renderer.scale(), "超过上限夹到 8");
        renderer.endFrame();

        renderer.setScaleOverride(0);
        renderer.beginFrame();
        assertEquals(1, renderer.scale(), "0 = 回到自动（设计高度 540 向下取整）");
        assertEquals(1280, renderer.width());
        renderer.endFrame();
    }

    /**
     * 视口查询失败（全 0）时不抛异常，也<b>不得</b>调用 {@code glOrtho}：左右/上下相等在 GL 里合法吗？
     * 不合法——规范规定 {@code left == right} 或 {@code bottom == top} 时产生 GL_INVALID_VALUE、
     * 矩阵保持原样，GUI 因而永久画在裁剪空间之外。此时渲染器尺寸保持未知，并打印一次诊断。
     */
    @Test
    void beginFrameToleratesUnknownViewport() {
        FakeGl.viewport = new int[]{0, 0, 0, 0};
        java.io.PrintStream original = System.out;
        java.io.ByteArrayOutputStream captured = new java.io.ByteArrayOutputStream();
        try {
            System.setOut(new java.io.PrintStream(captured, true, "UTF-8"));
            renderer.beginFrame();
            renderer.endFrame();
            renderer.beginFrame();
            renderer.endFrame();
        } catch (java.io.UnsupportedEncodingException e) {
            throw new AssertionError(e);
        } finally {
            System.setOut(original);
        }

        assertEquals(0, FakeGl.orthoCalls, "0x0 视口下不得发出非法的 glOrtho");
        assertEquals(0, renderer.width());
        assertEquals(FakeGl.pushMatrixCalls, FakeGl.popMatrixCalls,
                "跳过 ortho 时矩阵压栈/弹栈仍必须配平");
        assertEquals(1, countOccurrences(captured.toString(), "cannot read GL_VIEWPORT"),
                "诊断只允许打印一次，避免每帧刷屏");
    }

    /**
     * C-05 回归：上一帧的 {@code endFrame} 未执行时，下一次 {@code beginFrame} 必须先补弹残留矩阵。
     *
     * <p>不补的话矩阵栈每帧净泄漏两层，约 16 帧后游戏的投影矩阵栈永久损坏。这里连续两次
     * beginFrame 只配一次 endFrame，末尾 push/pop 必须配平。
     */
    @Test
    void beginFrameRecoversFromAMissingEndFrame() {
        renderer.beginFrame();
        renderer.beginFrame();   // 模拟上一帧 endFrame 丢失：内部应先 endFrame 再重新压栈
        renderer.endFrame();

        assertEquals(FakeGl.pushMatrixCalls, FakeGl.popMatrixCalls,
                "a missing endFrame must not leak matrix stack entries");
        // 两次 beginFrame 各压入投影 + 模型视图两层，补漏弹 + 显式 endFrame 各弹出两层
        assertEquals(4, FakeGl.pushMatrixCalls);
        assertEquals(4, FakeGl.popMatrixCalls);
    }

    /**
     * C-05 回归：裁剪清理不得被 {@code statePushed} 门控。
     *
     * <p>{@code beginFrame} 会因缺少矩阵句柄提前返回，但 {@code pushClip} 早已打开
     * {@code GL_SCISSOR_TEST}；若 {@code endFrame} 只在压过矩阵时才清理，裁剪区域会逐帧收缩
     * 直至宽高为 0，画面整体消失。
     */
    @Test
    void endFrameClearsScissorEvenWithoutMatrixControl() {
        GlApi bare = GlApi.bind(FakeGlNoMatrix.class);
        assertFalse(bare.hasMatrixControl(), "fixture must lack matrix control");
        GlRenderer lean = new GlRenderer(bare, null);

        lean.beginFrame();                 // 提前返回，未接管矩阵
        assertEquals(0, FakeGl.pushMatrixCalls);

        lean.pushClip(0f, 0f, 10f, 10f);
        assertTrue(FakeGl.isCapEnabled(GlApi.GL_SCISSOR_TEST), "pushClip opens the scissor test");
        assertEquals(1, FakeGl.scissorCalls);

        lean.endFrame();
        assertFalse(FakeGl.isCapEnabled(GlApi.GL_SCISSOR_TEST),
                "endFrame must close a scissor left open by an early-bailing beginFrame");
        assertEquals(1, FakeGl.disableCount(GlApi.GL_SCISSOR_TEST));
    }

    /** pushClip 用 glScissor 实现，且必须翻转 y 轴：GL 的裁剪原点在窗口左下角 */
    @Test
    void clipUsesScissorWithFlippedY() {
        FakeGl.viewport = new int[]{0, 0, 800, 600};
        renderer.beginFrame();
        FakeGl.resetScissorObservations();

        renderer.pushClip(10f, 20f, 100f, 50f);
        assertEquals(1, FakeGl.scissorCalls);
        // GUI 坐标是逻辑坐标（800x600 物理 → uiScale=1 → 逻辑 800x600）：
        // scissor 用的是窗口物理像素，因此坐标不变即 (10,20,100,50)，
        // GUI 的 y=20..70 在 600 高的物理视口里对应 GL 的 y=530..580。
        assertArrayEquals(new int[]{10, 530, 100, 50}, FakeGl.lastScissor);

        renderer.popClip();
        renderer.endFrame();
    }

    /**
     * L-03 回归：裁剪必须成对地打开/关闭 {@code GL_SCISSOR_TEST}，而不是只下发一次 glScissor。
     *
     * <p>只断言 scissor 的四个参数无法发现「popClip 后裁剪仍处于开启」这一泄漏。
     */
    @Test
    void clipEnablesAndDisablesScissorAroundTheScissorBox() {
        FakeGl.viewport = new int[]{0, 0, 800, 600};
        renderer.beginFrame();
        FakeGl.resetScissorObservations();

        renderer.pushClip(10f, 20f, 100f, 50f);
        assertTrue(FakeGl.isCapEnabled(GlApi.GL_SCISSOR_TEST));
        assertEquals(1, FakeGl.enableCount(GlApi.GL_SCISSOR_TEST));
        // scissor 矩形必须先下发，再打开裁剪测试（坐标同上：逻辑 × uiScale）
        int scissor = FakeGl.indexOf("scissor:10,530,100,50", 0);
        int enable = FakeGl.indexOf("enable:" + GlApi.GL_SCISSOR_TEST, 0);
        assertTrue(scissor >= 0 && enable > scissor, "scissor box must be set before enabling the test");

        renderer.popClip();
        assertFalse(FakeGl.isCapEnabled(GlApi.GL_SCISSOR_TEST), "popClip must close the scissor test");
        assertEquals(1, FakeGl.disableCount(GlApi.GL_SCISSOR_TEST));

        renderer.endFrame();
    }

    /** 统计 {@code needle} 在 {@code haystack} 中出现的次数 */
    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int from = 0;
        while (true) {
            int at = haystack.indexOf(needle, from);
            if (at < 0) {
                return count;
            }
            count++;
            from = at + needle.length();
        }
    }

    /**
     * 渐变四边形必须**一次** glBegin 提交四个逐顶点色。
     *
     * <p>回归：颜色选择器的 SV 方块原先靠「切成 64 段平涂小矩形」近似渐变，
     * 接缝处会露出色带（1.8.9 真机水平条纹）。固定管线的 GL_SMOOTH 本来就能插值顶点色，
     * 所以这里必须是一个四边形 + 四次设色，而不是多次绘制。
     */
    @Test
    void gradientQuadEmitsOneSmoothQuad() {
        GlRenderer renderer = new GlRenderer(GlApi.bind(FakeGl.class), null);

        assertTrue(renderer.gradientQuad(0f, 0f, 10f, 10f, dev.nocturne.ui.render.Color.WHITE,
                dev.nocturne.ui.render.Color.WHITE, dev.nocturne.ui.render.Color.BLACK,
                dev.nocturne.ui.render.Color.BLACK));

        assertEquals(1, FakeGl.beginCalls, "一次 glBegin");
        assertEquals(4, FakeGl.vertexCalls, "四个顶点");
        assertEquals(4, FakeGl.colorCalls, "四个顶点各自设色，交给 GL_SMOOTH 插值");
    }
}
