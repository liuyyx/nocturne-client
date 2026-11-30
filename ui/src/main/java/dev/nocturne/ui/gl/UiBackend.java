package dev.nocturne.ui.gl;

import dev.nocturne.ui.render.Renderer;

/**
 * 可绘制后端：在 {@link Renderer} 绘制表面之上补上每帧的准备与收尾。
 *
 * <p>目前有三个实现，按运行环境二选一：
 * <ul>
 *   <li>{@link GlRenderer}（{@code gl-fixed}）——固定管线 + LWJGL2，覆盖 1.8.9–1.12.2；</li>
 *   <li>{@link ModernRenderer}（{@code gl-core}）——OpenGL 3.2 核心 profile + LWJGL3，
 *       覆盖 1.13–1.21.11；</li>
 *   <li>{@link ExtractorRenderer}（{@code gui-extractor}）——不碰 LWJGL 的 GL 绑定，
 *       把绘制提交给游戏自己的 {@code GuiGraphicsExtractor}，覆盖 26.1–26.3
 *       （26.2 起游戏可跑 GL 或 Vulkan，具体由游戏决定，我们只提交绘制）。</li>
 * </ul>
 * 这也是覆盖层面向本类型而非某个具体渲染器的原因。
 */
public interface UiBackend extends Renderer {

    /**
     * 上传纹理并指定放大过滤。
     *
     * <p>默认忽略 {@code smooth}，保持各后端原有过滤；核心 profile 后端显式实现，
     * 供整帧后处理使用线性采样，同时不改变字形图集的最近邻。
     */
    default int uploadTexture(int id, int width, int height, int[] argb, boolean smooth) {
        return uploadTexture(id, width, height, argb);
    }

    /** 应用每帧的 GL 状态；在绘制组件树之前调用一次。 */
    void beginFrame();

    /** 释放 {@link #beginFrame()} 设置的状态；绘制完成后调用一次。 */
    void endFrame();

    /** 用于日志与诊断的短名称：{@code "gl-fixed"} / {@code "gl-core"} / {@code "gui-extractor"}。 */
    String backendName();

    /**
     * 当前绘制区域的宽度（像素）。
     *
     * <p>GUI 用它把窗口坐标映射到绘制坐标：两者在高 DPI 或缩放窗口下并不相等。
     * 尚未完成首帧、尺寸未知时返回 0。
     */
    int width();

    /** 当前绘制区域的高度（像素）；未知时返回 0。 */
    int height();

    /**
     * 本后端当前是否真能绘制。
     *
     * <p>叠加层用它把「后端初始化失败」与「输入没反应」区分开，并在失败时给出提示：
     * 只打印「GUI 已打开」会让两种故障看起来完全一样，无法定位。
     *
     * @return 可绘制返回 {@code true}
     */
    default boolean ready() {
        return true;
    }

    /**
     * UI 缩放系数（1 = 逐像素绘制）。
     *
     * <p>界面元素都是按固定像素尺寸写的，在 2K/4K 屏上不缩放就会显得"十分小"。
     * 会自己按屏幕高度放大的后端（目前是固定管线的 {@link GlRenderer}）返回大于 1 的整数，
     * 且 {@link #width()}/{@link #height()} 返回的是**逻辑**尺寸（物理 ÷ 缩放）——
     * 这样依赖 {@code width()} 推导鼠标坐标换算的输入层会自动跟随，不需要各自处理缩放。
     */
    default int scale() {
        return 1;
    }

    /**
     * 字形、圆角和阴影的栅格密度；默认与逻辑缩放一致。
     *
     * <p>只在后端能把高密度纹理正确缩回逻辑尺寸时覆盖为更高值。布局、鼠标和玩家预览仍使用
     * {@link #scale()}，因此提高该值不会改变窗口尺寸或控件位置。
     */
    default int rasterScale() {
        return scale();
    }

    /**
     * 本后端的 alpha 混合是否可靠到可以画**整帧遮罩**（雾色/后期滤镜）。
     *
     * <p>默认 {@code false}：只有明确知道自己状态干净的现代后端才该承诺。固定管线
     * （{@link GlRenderer}，1.8.9–1.12.2）实测同一帧内遮罩被应用多次（25% 落成 ~44%），
     * 雾色接近黑时整帧就是一幕黑屏，因此它必须留在 {@code false}。
     *
     * <p>契约方向是 fail-closed：新的后端实现要显式 {@code return true} 才会被允许画整帧遮罩，
     * "忘了实现"不会把世界涂黑。
     *
     * @return true 表示可以安全地画半透明整帧遮罩
     */
    default boolean reliableAlphaBlend() {
        return false;
    }

    /**
     * 覆盖 UI 缩放系数；{@code 0} 或负数表示恢复"按屏幕高度自动"。
     *
     * <p>给"用 {@code =} / {@code -} 手动调整界面大小"用：自动值只能按屏幕高度取整，用户在高 DPI
     * 屏上未必满意（想要更小或更大）。它只改逻辑尺寸（{@link #width()}/{@link #height()}）与绘制
     * 坐标的换算，输入层的鼠标映射走 {@code surface/window} 会自动跟随。
     *
     * <p>不做缩放的后端（{@link #scale()} 恒为 1）忽略本调用——组件树本来就按物理像素布局。
     *
     * <p><b>实现要求</b>：调用后当前帧的绘制不许半途改尺寸（布局已按旧尺寸排好），
     * 新值从下一帧生效即可。
     *
     * @param scale 目标缩放；≤0 表示回到自动
     */
    default void setScaleOverride(int scale) {
    }
}
