package dev.nocturne.ui.gl;

import dev.nocturne.ui.render.Color;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ExtractorRenderer} 的行为测试。
 *
 * <p>钉住的是「绘制原语 → extractor 调用」的**参数口径**：坐标是左上/右下还是左上+宽高、颜色怎么
 * 打包、裁剪用哪一对方法、字号怎么处理。这些在真机上错了不会报错——只会画歪或画不出来，而真机验证
 * 一轮代价很高，所以先用替身类把口径钉死。
 *
 * <p>替身类用**真实签名**（{@code fill(IIIII)V} / {@code outline(IIIII)V} / {@code text} 首参为
 * 引用类型 / {@code enableScissor(IIII)V}），这样 {@link ExtractorRenderer#bind} 的签名解析路径
 * 也被一并覆盖：签名对不上时它必须返回 {@code null}，而不是产出一个画不出东西的后端。
 */
class ExtractorRendererTest {

    /** 假的绘制上下文：按真实签名记录每次调用。 */
    public static final class FakeExtractor {
        /** 调用记录，形如 {@code "fill 10,20,40,60 80ff0000"}。 */
        final List<String> calls = new ArrayList<>();

        public int guiWidth() {
            return 320;
        }

        public int guiHeight() {
            return 240;
        }

        public void fill(int x1, int y1, int x2, int y2, int argb) {
            calls.add("fill " + x1 + "," + y1 + "," + x2 + "," + y2 + " " + hex(argb));
        }

        public void outline(int x, int y, int width, int height, int argb) {
            calls.add("outline " + x + "," + y + "," + width + "," + height + " " + hex(argb));
        }

        public void enableScissor(int x1, int y1, int x2, int y2) {
            calls.add("enableScissor " + x1 + "," + y1 + "," + x2 + "," + y2);
        }

        public void disableScissor() {
            calls.add("disableScissor");
        }

        public void text(Object font, String value, int x, int y, int argb) {
            calls.add("text " + value + " " + x + "," + y + " " + hex(argb));
        }

        private static String hex(int argb) {
            return Integer.toHexString(argb);
        }
    }

    /** 绘制区尺寸报 0 的上下文：这一帧量不到尺寸时不得把已知尺寸改小。 */
    public static final class ZeroExtractor {
        public int guiWidth() {
            return 0;
        }

        public int guiHeight() {
            return 0;
        }

        public void fill(int x1, int y1, int x2, int y2, int argb) {
        }

        public void text(Object font, String value, int x, int y, int argb) {
        }
    }

    /** 缺 {@code fill} 的绘制上下文：签名不全时不得产出后端。 */
    public static final class IncompleteExtractor {
        public int guiWidth() {
            return 320;
        }

        public int guiHeight() {
            return 240;
        }

        public void text(Object font, String value, int x, int y, int argb) {
        }
    }

    public static final class NoSizeExtractor {
        public void fill(int x1, int y1, int x2, int y2, int argb) {
        }

        public void text(Object font, String value, int x, int y, int argb) {
        }
    }

    /**
     * 假的游戏字体：只有宽度与行高（真实 26.x 的 Font 也只有这两样与绘制无关的度量）。
     *
     * <p>宽度刻意用与"按字符数估算"（{@code length*6}）不同的公式：两者相同时，测试无法区分
     * 「真的调了 Font.width」与「走了兜底估算」——`textWidth` 曾经因为绑错重载而永远只走兜底，
     * 却一路绿灯。
     */
    public static final class FakeFont {
        /** 行高字段（真实 Font 是 public final int）。 */
        public final int lineHeight = 9;

        public int width(String text) {
            return text.length() * 7 + 3;
        }
    }

    /** 假的 Minecraft 实例：字体挂在 {@code font} 字段上。 */
    public static final class FakeMinecraft {
        /** 字体（真实 Minecraft 是 public final Font）。 */
        public final Object font = new FakeFont();
    }

    /** 绑定一个可用后端；字体来源是假实例。 */
    private static ExtractorRenderer backend() {
        ExtractorRenderer renderer = ExtractorRenderer.bind(FakeExtractor.class,
                () -> new FakeMinecraft());
        assertNotNull(renderer, "bind must succeed for a signature-complete extractor");
        return renderer;
    }

    /**
     * 绘制区尺寸来自 extractor，且**跨帧保留**。
     *
     * <p>保留是必须的：输入层在帧回调里要用它把鼠标坐标换算成逻辑坐标，而帧回调早于本帧的
     * extract 阶段——清零会让换算读到 0、整个界面的点击落空（26.3 实测踩过）。
     * {@code ready()} 仍然只在帧内为真：尺寸是窗口属性，上下文不是。
     */
    @Test
    void keepsSizeAcrossFramesButNotReadiness() {
        ExtractorRenderer renderer = backend();
        assertFalse(renderer.ready(), "no draw context yet: must not claim to be ready");
        assertEquals(0, renderer.width(), "no measurement yet");

        renderer.setFrame(new FakeExtractor());
        renderer.beginFrame();
        assertTrue(renderer.ready());
        assertEquals(320, renderer.width());
        assertEquals(240, renderer.height());

        renderer.clearFrame();
        assertFalse(renderer.ready(), "after the frame is over the context is gone");
        assertEquals(320, renderer.width(), "the measured size must survive the frame");
        assertEquals(240, renderer.height());
    }

    /** extractor 报 0 时保留上一次有效尺寸：0 是"这一帧没量到"，不是"窗口变成 0 宽"。 */
    @Test
    void keepsLastValidSizeWhenExtractorReportsZero() {
        ExtractorRenderer renderer = backend();
        renderer.setFrame(new FakeExtractor());
        renderer.beginFrame();
        assertEquals(320, renderer.width());

        renderer.setFrame(new ZeroExtractor());
        renderer.beginFrame();

        assertEquals(320, renderer.width());
        assertEquals(240, renderer.height());
    }

    /** 矩形：{@code fill} 收的是左上/右下两个角（不是左上 + 宽高），颜色按 ARGB 原样传。 */
    @Test
    void rectBecomesFillWithTwoCorners() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.rect(10f, 20f, 30f, 40f, Color.argb(0x80, 0xFF, 0x00, 0x00));

        assertEquals(Arrays.asList("fill 10,20,40,60 80ff0000"), extractor.calls);
    }

    /** 退化尺寸必须被跳过：取整后塌陷的矩形会让游戏侧收到零宽矩形。 */
    @Test
    void skipsDegenerateRects() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.rect(10f, 20f, 0f, 40f, Color.WHITE);
        renderer.rect(10f, 20f, 0.2f, 40f, Color.WHITE);
        renderer.rect(10f, 20f, 30f, 40f, null);

        assertTrue(extractor.calls.isEmpty(), "degenerate rects must not reach the extractor");
    }

    /** 描边走 extractor 自己的 {@code outline}（参数是左上 + 宽高）。 */
    @Test
    void outlineUsesExtractorOutline() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.outline(1f, 2f, 3f, 4f, 1f, Color.WHITE);

        assertEquals(Arrays.asList("outline 1,2,3,4 ffffffff"), extractor.calls);
    }

    /** 裁剪用 extractor 的 scissor 栈（参数同样是两个角），成对调用。 */
    @Test
    void clipUsesScissorStack() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.pushClip(0f, 0f, 100f, 50f);
        renderer.popClip();

        assertEquals(Arrays.asList("enableScissor 0,0,100,50", "disableScissor"), extractor.calls);
    }

    /**
     * 回归（High-29 / 26.3 真机）：裁剪必须按**栈**配平。
     *
     * <p>26.3 的 {@code disableScissor()} 直接等于 {@code scissorStack.pop()}，没有配对 push 时会
     * 抛 {@code NoSuchElementException}（真机 InvocationTargetException 的来源）。因此：
     * <ul>
     *   <li>内层 pop 只需一次 {@code disableScissor}——父矩形由游戏自己的栈自动恢复，
     *       再 {@code enableScissor} 一遍会让深度只增不减；</li>
     *   <li>没有配对的 pop 不得触碰原生栈；</li>
     *   <li>上一帧没配平的每一层都必须由下一帧开头逐一弹掉。</li>
     * </ul>
     */
    @Test
    void clipStackRestoresOuterRectAndDropsUnbalancedPushes() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.pushClip(0f, 0f, 100f, 50f);
        renderer.pushClip(10f, 10f, 20f, 20f);
        assertEquals(Arrays.asList("enableScissor 0,0,100,50", "enableScissor 10,10,30,30"),
                extractor.calls, "nested clips push once each");

        extractor.calls.clear();
        renderer.popClip();
        assertEquals(Arrays.asList("disableScissor"), extractor.calls,
                "inner pop must only pop the native stack (parent rect is restored by the game)");

        extractor.calls.clear();
        renderer.popClip();
        renderer.popClip();
        assertEquals(Arrays.asList("disableScissor"), extractor.calls,
                "unbalanced pops must not touch an empty native stack");

        extractor.calls.clear();
        renderer.pushClip(0f, 0f, 5f, 5f);
        renderer.pushClip(0f, 0f, 4f, 4f);
        extractor.calls.clear();
        renderer.beginFrame();
        assertEquals(Arrays.asList("disableScissor", "disableScissor"), extractor.calls,
                "every leftover layer must be drained at the next frame start");
    }

    /** 文字与度量：字号被忽略（26.x 的 Font 只有原生尺寸），度量必须与绘制同基准。 */
    @Test
    void textAndMetricsUseTheGameFont() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.text("hi", 5f, 6f, 9f, Color.WHITE);

        assertEquals(Arrays.asList("text hi 5,6 ffffffff"), extractor.calls);
        // 必须取自 Font.width：FakeFont 的公式与"按字符数估算"的兜底不同，两者混用会当场失败。
        assertEquals(17f, renderer.textWidth("hi", 9f), "width must come from Font.width(text)");
        assertEquals(9f, renderer.textHeight(9f), "height comes from Font.lineHeight");
    }

    /** 圆角矩形：小半径退化为普通矩形（26.x 没有圆角原语，退化必须干净）。 */
    @Test
    void roundedRectDegeneratesToPlainRectForSmallRadius() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.roundedRect(0f, 0f, 10f, 10f, 0f, Color.WHITE);

        assertEquals(Arrays.asList("fill 0,0,10,10 ffffffff"), extractor.calls);
    }

    /** 圆角矩形：半径大于 0.5 时四角要逐行内缩，画出的第一条指令是圆角行而不是整块。 */
    @Test
    void roundedRectInsetsCornersRowByRow() {
        ExtractorRenderer renderer = backend();
        FakeExtractor extractor = new FakeExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();

        renderer.roundedRect(0f, 0f, 20f, 20f, 4f, Color.WHITE);

        // 主体三段 + 四角逐行（半径 4 → 上下各 4 行）。
        assertEquals(3 + 8, extractor.calls.size(), "calls=" + extractor.calls);
        assertTrue(extractor.calls.get(0).startsWith("fill 0,4,20,16"),
                "middle band must be inset vertically by the radius; calls=" + extractor.calls);
    }

    /** 签名不全的绘制上下文不得产出后端：半个后端画不出界面，只会让人误判成"画了但看不见"。 */
    @Test
    void bindRefusesIncompleteExtractors() {
        assertNull(ExtractorRenderer.bind(IncompleteExtractor.class, () -> new FakeMinecraft()));
        assertNull(ExtractorRenderer.bind(null, () -> new FakeMinecraft()));
    }

    @Test
    void bindRefusesMissingSizeWithoutWindowFallback() {
        assertNull(ExtractorRenderer.bind(NoSizeExtractor.class, null),
                "fill/text 存在但没有尺寸来源时不得产出半后端");
    }

    /** 26.x 的矩阵栈替身；记录纹理四边形应使用的浮点变换。 */
    public static final class FakePose {
        private final List<String> calls;

        FakePose(List<String> calls) {
            this.calls = calls;
        }

        public FakePose pushMatrix() {
            calls.add("push");
            return this;
        }

        public FakePose popMatrix() {
            calls.add("pop");
            return this;
        }

        public FakePose translate(float x, float y) {
            calls.add("translate " + x + "," + y);
            return this;
        }

        public FakePose scale(float x, float y) {
            calls.add("scale " + x + "," + y);
            return this;
        }

        public FakePose rotate(float radians) {
            calls.add("rotate " + radians);
            return this;
        }
    }

    /** blit 签名匹配使用的前两个参数类型。 */
    public static final class RenderPipeline {
    }

    public static final class Identifier {
    }

    /** 带 26.x pose/blit 的绘制上下文。 */
    public static final class MatrixExtractor {
        final List<String> calls = new ArrayList<>();
        private final FakePose pose = new FakePose(calls);

        public int guiWidth() {
            return 320;
        }

        public int guiHeight() {
            return 240;
        }

        public void fill(int x1, int y1, int x2, int y2, int argb) {
            calls.add("fill " + x1 + "," + y1 + "," + x2 + "," + y2 + " "
                    + Integer.toHexString(argb));
        }

        public void text(Object font, String value, int x, int y, int argb) {
        }

        public FakePose pose() {
            return pose;
        }

        public void blit(RenderPipeline pipeline, Identifier identifier, int x, int y, float u, float v,
                         int width, int height, int regionWidth, int regionHeight,
                         int textureWidth, int textureHeight, int color) {
            calls.add("blit " + x + "," + y + " " + width + "x" + height
                    + " uv=" + u + "," + v + " region=" + regionWidth + "x" + regionHeight);
        }
    }

    /**
     * 圆角在物理像素空间绘制：GUI scale 6 时 4 逻辑像素半径应变成 24 个物理行，
     * 而不是只画 4 行、每行 6px 的台阶。
     */
    @Test
    void roundedRectUsesPhysicalPixelRowsOnHighGuiScale() throws Exception {
        ExtractorRenderer renderer = ExtractorRenderer.bind(MatrixExtractor.class,
                () -> new FakeMinecraft());
        assertNotNull(renderer);
        MatrixExtractor extractor = new MatrixExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();
        setField(renderer, "guiScale", 6);

        renderer.roundedRect(0f, 0f, 20f, 20f, 4f, Color.WHITE);

        assertEquals("push", extractor.calls.get(0));
        assertTrue(extractor.calls.get(1).startsWith("scale 0.16666667,0.16666667"),
                "expected physical scale, calls=" + extractor.calls);
        assertTrue(extractor.calls.contains("fill 0,24,120,96 ffffffff"),
                "body must be in physical coordinates, calls=" + extractor.calls);
        assertTrue(extractor.calls.contains("fill 24,0,96,24 ffffffff"),
                "corner band must be one physical row per inset, calls=" + extractor.calls);
        assertEquals("pop", extractor.calls.get(extractor.calls.size() - 1));
    }

    /** 26.x 线段走「1×1 白纹理 + rotate」，不再用几百个 fill 方块拼斜线。 */
    @Test
    void lineUsesRotatedTextureInsteadOfFillStepping() throws Exception {
        ExtractorRenderer renderer = ExtractorRenderer.bind(MatrixExtractor.class,
                () -> new FakeMinecraft());
        assertNotNull(renderer);
        MatrixExtractor extractor = new MatrixExtractor();
        renderer.setFrame(extractor);
        renderer.beginFrame();
        setField(renderer, "guiScale", 6);
        setField(renderer, "textureSupport", true);
        setField(renderer, "guiTexturedPipeline", new RenderPipeline());
        setField(renderer, "whiteTexture", 1);
        Class<?> registeredClass = Class.forName(
                "dev.nocturne.ui.gl.ExtractorRenderer$RegisteredTexture");
        java.lang.reflect.Constructor<?> constructor = registeredClass.getDeclaredConstructor(
                Object.class, Object.class, int.class, int.class);
        constructor.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<Object> textures = (List<Object>) getField(renderer, "textures");
        textures.add(constructor.newInstance(new Identifier(), new Object(), 1, 1));

        assertTrue(renderer.line(0f, 0f, 30f, 40f, 1f, Color.WHITE));

        assertEquals("push", extractor.calls.get(0));
        assertEquals("translate 0.0,0.0", extractor.calls.get(1));
        assertEquals("rotate 0.9272952", extractor.calls.get(2));
        assertEquals("scale 50.0,0.16666667", extractor.calls.get(3));
        assertEquals("blit 0,0 1x1 uv=0.0,0.0 region=1x1", extractor.calls.get(4));
        assertEquals("pop", extractor.calls.get(5));
    }

    /** 高 GUI 倍率会放大逐字形取整误差；26.x 必须用 pose 保留浮点几何。 */
    @Test
    void texturedQuadPreservesFractionalGeometryWithPose() throws Exception {
        ExtractorRenderer renderer = ExtractorRenderer.bind(MatrixExtractor.class,
                () -> new FakeMinecraft());
        assertNotNull(renderer);
        MatrixExtractor extractor = new MatrixExtractor();
        renderer.setFrame(extractor);

        setField(renderer, "textureSupport", true);
        setField(renderer, "guiTexturedPipeline", new RenderPipeline());
        Class<?> registeredClass = Class.forName(
                "dev.nocturne.ui.gl.ExtractorRenderer$RegisteredTexture");
        java.lang.reflect.Constructor<?> constructor = registeredClass.getDeclaredConstructor(
                Object.class, Object.class, int.class, int.class);
        constructor.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<Object> textures = (List<Object>) getField(renderer, "textures");
        textures.add(constructor.newInstance(new Identifier(), new Object(), 1024, 1024));

        renderer.texturedQuad(1, 10.25f, 20.5f, 6.75f, 8.25f,
                0.125f, 0.25f, 0.5f, 0.75f, 0xFFFFFFFF);

        assertEquals(Arrays.asList("push", "translate 10.25,20.5", "scale 6.75,8.25",
                "blit 0,0 1x1 uv=128.0,256.0 region=384x512", "pop"), extractor.calls);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
