package dev.nocturne.ui.gl;

import dev.nocturne.ui.render.Color;
import dev.nocturne.ui.render.Renderer;

/**
 * OpenGL 3.2 核心 profile（Minecraft 1.13+ / 26.x）下的 {@link Renderer} 实现。
 *
 * <p>固定管线的 {@link GlRenderer} 在这里行不通：核心 profile 已经移除立即模式。
 * 所有图形都在 CPU 侧展开成三角形，上传到同一个可复用的 VBO，
 * 再用一个只有两个 uniform（投影矩阵 + 纯色）的着色器绘制。
 * 颜色走 uniform 而非逐顶点，是因为 UI 画的都是平涂——在这个规模上，
 * 为渐变去做批处理的成本大于收益。
 *
 * <p>它是三个可互换后端之一（另见 {@link GlRenderer} 与 {@link ExtractorRenderer}，
 * 由 {@code OverlayBootstrap} 按运行环境选择）。
 *
 * <p><b>适用版本（P4-D 之后）</b>：
 * <ul>
 *   <li><b>1.13–1.19</b>：主力后端。1.13–1.15 没有 {@code PoseStack}，游戏绘制入口
 *       {@code ExtractorRenderer.bindLegacy} 装配不上，只能自写 GL 管线；1.16–1.19 虽然有
 *       {@code gui-stack} 可用，但那条路的 {@code fill} 是整数像素矩形、文字是位图字体矩阵缩放，
 *       圆角呈 1px 阶梯、字呈方块状（真机对比后确认），因此**也默认走这里**。</li>
 *   <li><b>1.20+ 与 26.x</b>：**默认不再使用**，改为游戏自己的绘制 API（{@code GuiGraphics} /
 *       {@code GuiGraphicsExtractor}）。唯一例外是诊断开关
 *       {@code -Dnocturne.ui.backend=gl}（用于对比两条路的差异），见 {@code OverlayBootstrap.tryInstall}。</li>
 * </ul>
 *
 * <p>结论：本类服务 <b>1.13–1.19</b>（1.13–1.15 装配不进 {@code gui-stack}；1.16–1.19 的
 * {@code gui-stack} 观感明显更差，已降为 gl-core 绑不上核心 profile 时的兜底）与诊断开关。
 */
public final class ModernRenderer implements UiBackend, PlayerModelPreview {

    /** 顶点着色器：把二维屏幕坐标乘以正交投影矩阵后输出裁剪空间坐标，纹理坐标直接透传。 */
    private static final String VERTEX_SHADER =
            "#version 150 core\n"
                    + "in vec2 aPos;\n"
                    + "in vec2 aUV;\n"
                    + "uniform mat4 uProjection;\n"
                    + "out vec2 vUV;\n"
                    + "void main() {\n"
                    + "    vUV = aUV;\n"
                    + "    gl_Position = uProjection * vec4(aPos, 0.0, 1.0);\n"
                    + "}\n";

    /**
     * 片元着色器：平涂颜色，或按纹理采样后再乘以颜色（字形图集、阴影、渐变块都走后者）。
     *
     * <p>{@code uTexture} 是 uniform 分支而非两个程序：UI 的绘制调用里两种模式交替出现，
     * 每次切换 program 都会让驱动重新验证状态；用一个分支把开销留在片元里更划算。
     *
     * <p><b>纯色路径也必须绑定一张纹理</b>（1×1 白色）：有些驱动对「采样器未绑定」的着色器
     * 采样结果未定义，而 uniform 分支在 spec 上并不保证跳过采样。
     */
    private static final String FRAGMENT_SHADER =
            "#version 150 core\n"
                    + "uniform vec4 uColor;\n"
                    + "uniform sampler2D uSampler;\n"
                    + "uniform bool uTexture;\n"
                    + "in vec2 vUV;\n"
                    + "out vec4 fragColor;\n"
                    + "void main() {\n"
                    + "    fragColor = uTexture ? texture(uSampler, vUV) * uColor : uColor;\n"
                    + "}\n";

    /** 顶点属性 {@code aPos} 在着色器中的固定位置；链接前用 glBindAttribLocation 绑定。 */
    private static final int ATTRIB_POSITION = 0;
    /** 顶点属性 {@code aUV} 的位置。 */
    private static final int ATTRIB_UV = 1;
    /** 每个顶点占用的 float 数（x, y, u, v）。 */
    private static final int FLOATS_PER_VERTEX = 4;

    /** 每个 90° 圆角细分的段数；与固定管线后端保持一致，保证两条路径观感相同。 */
    private static final int CORNER_SEGMENTS = 6;

    /** 裁剪栈的最大嵌套层数；超出后更深的裁剪被忽略，但深度仍记账以保证 push/pop 配对。 */
    private static final int MAX_CLIP_DEPTH = 8;

    /** 核心 profile 绑定；不得为 {@code null}。 */
    private final ModernGlApi gl;
    /** 文本渲染器；构造时 {@code null} 会被替换为 {@link TextRenderer#NONE}。 */
    private final TextRenderer text;
    /** 游戏桥（取 Window 帧缓冲尺寸用）；{@code null} 时只用 GL 视口。 */
    private final dev.nocturne.client.game.GameBridge bridge;

    /** 着色器程序 id。 */
    private int program;
    /** 顶点数组对象（VAO）id。 */
    private int vertexArray;
    /** 顶点缓冲对象（VBO）id，所有绘制复用它。 */
    private int vertexBuffer;
    /** {@code uProjection} uniform 的位置。 */
    private int projectionLocation;
    /** {@code uColor} uniform 的位置。 */
    private int colorLocation;
    /** {@code uSampler} uniform 的位置。 */
    private int samplerLocation;
    /** {@code uTexture} uniform 的位置。 */
    private int textureFlagLocation;
    /** 1×1 白色纹理：纯色绘制时也绑着它，避免"采样器未绑定"的未定义采样。 */
    private int whiteTexture;
    /** 白纹理创建失败后不再重试（上传路径不可用是永久性的）。 */
    private boolean whiteTextureFailed;
    /** 着色器与缓冲是否已创建成功；未就绪时所有绘制调用都会被跳过。 */
    private boolean ready;
    /** 成功初始化次数；上下文重建后变化，跨帧资源据此作废。 */
    private long contextGeneration;
    /** 初始化失败计数；达到上限后停止重试（避免无限重试的产生与清理泄漏）。 */
    private int initFailures;
    /** 初始化重试上限：超过即视为环境不支持，永久放弃（真实驱动失败不会短暂恢复）。 */
    private static final int MAX_INIT_FAILURES = 5;
    private long nextRetryNanos;

    /** 当前正交投影矩阵（16 个元素，列主序）。 */
    private float[] projection = new float[16];
    /** 状态探针是否已打印（一次即可区分"查询通道可用"与"只能设回已知值"）。 */
    private boolean stateProbeLogged;

    /** 同色几何的合并缓冲：一次 drawSolid 一个 glBufferData 时，一个 outline 就是 4 次上传。 */
    private float[] batchBuffer = new float[16 * 1024];
    /** batchBuffer 中已累积的 float 数。 */
    private int batchCount;
    /** 当前批次颜色（ARGB）；{@code 0} 表示批次为空。 */
    private int batchColor;
    /** 是否已把 program/VAO 让给游戏字体渲染器（连续文字之间不必反复切换）。 */
    private boolean yieldedToText;

    /** 自上次取走以来真正下发的 draw 次数（诊断用，合并批次后应远小于图元数）。 */
    private int drawCalls;
    /** 自上次取走以来下发的顶点数。 */
    private int drawnVertices;

    /**
     * 取走并清零绘制计数器（诊断用）。
     *
     * @return {@code {draw 次数, 顶点数}}
     */
    public int[] takeDrawCounts() {
        int[] counts = new int[]{drawCalls, drawnVertices};
        drawCalls = 0;
        drawnVertices = 0;
        return counts;
    }
    /** 进入前绑定的着色器程序；{@code -1} 表示查询不可用。 */
    private int programBefore = -1;
    /** 进入前绑定的顶点数组对象。 */
    private int vaoBefore = -1;
    /** 进入前绑定的 {@code GL_ARRAY_BUFFER}。 */
    private int arrayBufferBefore = -1;
    /** 进入前当前纹理单元上的二维纹理绑定。 */
    private int textureBefore = -1;
    /** 进入前的活动纹理单元（返回值是 {@code GL_TEXTURE0 + n}）。 */
    private int activeTextureBefore = -1;
    /** 是否成功保存了各能力开关；查询通道不可用时为 {@code false}，此时不能盲目还原。 */
    private boolean capsSaved;

    /** 缓存的视口原点 x（像素）。 */
    private int screenX;
    /** 缓存的视口原点 y（像素）。 */
    private int screenY;
    /** 缓存的视口宽度，用于检测视口变化。 */
    private int screenWidth;
    /** 帧缓冲（物理）宽：绘制坐标是 GUI 逻辑坐标，scissor 仍要按物理像素下发。 */
    private int physicalWidth;
    /** 帧缓冲（物理）高。 */
    private int physicalHeight;
    /** 缓存的视口高度，用于检测视口变化。 */
    private int screenHeight;

    /** 嵌套裁剪的矩形栈，元素为 {@code {x, y, width, height}}（GL 坐标系，原点左下）。 */
    private final int[][] clipStack = new int[MAX_CLIP_DEPTH][];
    /** 当前裁剪嵌套深度（含因栈满被忽略的层）；为 0 表示未启用裁剪。 */
    private int clipDepth;
    /** 纹理诊断：上传/绘制各打印前几次（-Dnocturne.ui.debug）。 */
    private int uploadDiag;
    private int quadDiag;
    /** 裁剪栈溢出是否已提示过。 */
    private boolean clipOverflowWarned;

    /** 是否已保存 {@link #beginFrame()} 之前的开关状态；保存后由 {@link #endFrame()} 还原。 */
    private boolean stateSaved;
    /** beginFrame 之前的混合因子（GL_BLEND_SRC/DST_RGB/ALPHA 四项）。 */
    private int[] blendBefore;
    /** beginFrame 之前的深度测试状态。 */
    private boolean depthWasEnabled;
    /** beginFrame 之前的混合开关状态。 */
    private boolean blendWasEnabled;
    private boolean cullWasEnabled;

    /** 当前帧的 GuiGraphics / PoseStack；clearDrawContext 后绝不保留到下一帧。 */
    private Object drawContext;
    /** 1.20+ 入口按上下文实际类型缓存方法，不缓存上下文本身。 */
    private InventoryPlayerPreview inventoryPlayerPreview;
    private Class<?> inventoryPlayerPreviewType;
    /** 1.15–1.19.3 的 PoseStack 入口。 */
    private LegacyInventoryPlayerPreview legacyPlayerPreview;
    private boolean legacyPreviewAttempted;
    /** 1.13–1.14.4 无上下文时的固定管线入口。 */
    private NativeInventoryPlayerPreview nativePlayerPreview;
    private boolean nativePreviewAttempted;

    /** 供每次绘制复用的暂存顶点缓冲，使整个渲染过程不产生逐帧分配。 */
    private float[] scratch = new float[256];

    /**
     * 构造渲染器。
     *
     * @param gl   核心 profile 绑定
     * @param text 文本渲染器，传 {@code null} 时退化为空实现
     */
    public ModernRenderer(ModernGlApi gl, TextRenderer text) {
        this(gl, text, null);
    }

    /**
     * 构造渲染器。
     *
     * @param gl     核心 profile 绑定
     * @param text   文本渲染器，传 {@code null} 时退化为空实现
     * @param bridge 游戏桥（取 Window 帧缓冲尺寸用，可为 {@code null}）
     */
    public ModernRenderer(ModernGlApi gl, TextRenderer text,
                          dev.nocturne.client.game.GameBridge bridge) {
        this.gl = gl;
        this.text = text == null ? TextRenderer.NONE : text;
        this.bridge = bridge;
    }

    /** 当前物理帧缓冲尺寸，按视口形式返回 {@code {0, 0, width, height}}（FrameEffects 取 [2]/[3]）。 */
    public int[] physicalSize() {
        return new int[]{0, 0, physicalWidth, physicalHeight};
    }

    /** @return 底层 GL 绑定，供调用方做低层设置或诊断 */
    public ModernGlApi gl() {
        return gl;
    }

    /**
     * 设置本帧的游戏绘制上下文：1.13–1.19 为 PoseStack，1.20+（仅诊断/降级路径）为 GuiGraphics。
     *
     * <p>UI 本身只用 GL 管线，这个上下文仅供 {@link PlayerModelPreview} 在游戏自己的绘制栈上
     * 提交原生人物模型。
     */
    public void setDrawContext(Object context) {
        this.drawContext = context;
    }

    /** 帧结束立即释放游戏上下文，后续绘制不得继续使用上一帧对象。 */
    public void clearDrawContext() {
        this.drawContext = null;
    }

    /**
     * 编译着色器并创建缓冲对象。必须已有当前 GL 上下文时调用，且只需调用一次。
     *
     * <p>任一步失败都会删除已创建的 GL 对象并累加初始化失败计数，达到上限后永久放弃——
     * 否则 beginFrame 每帧新建 1~2 个着色器且永不删除，长期挂机会累积数千个 GL 对象。
     *
     * @return 是否初始化成功
     */
    public boolean initialise() {
        if (ready) {
            return true;
        }
        if (initFailures > 0 && System.nanoTime() < nextRetryNanos) {
            return false;
        }

        int vertex = gl.createShader(ModernGlApi.GL_VERTEX_SHADER);
        gl.shaderSource(vertex, VERTEX_SHADER);
        gl.compileShader(vertex);
        if (vertex == 0 || !gl.compileOk(vertex)) {
            System.err.println("[nocturne] vertex shader failed: " + gl.shaderLog(vertex));
            gl.deleteShader(vertex);
            recordInitFailure();
            return false;
        }

        int fragment = gl.createShader(ModernGlApi.GL_FRAGMENT_SHADER);
        gl.shaderSource(fragment, FRAGMENT_SHADER);
        gl.compileShader(fragment);
        if (fragment == 0 || !gl.compileOk(fragment)) {
            System.err.println("[nocturne] fragment shader failed: " + gl.shaderLog(fragment));
            gl.deleteShader(fragment);
            gl.deleteShader(vertex);
            recordInitFailure();
            return false;
        }

        int created = gl.createProgram();
        if (created == 0) {
            System.err.println("[nocturne] glCreateProgram failed");
            gl.deleteShader(vertex);
            gl.deleteShader(fragment);
            recordInitFailure();
            return false;
        }
        program = created;
        gl.attachShader(program, vertex);
        gl.attachShader(program, fragment);
        // 顶点属性位置必须在链接前绑定：驱动默认可以把它分配到 0 以外的位置，
        // 而下面的 glVertexAttribPointer 固定按索引 0 描述布局。绑定句柄缺失
        // 即按初始化失败处理（P5），不能带着错乱的位置继续。
        if (!gl.bindAttribLocation(program, ATTRIB_POSITION, "aPos")
                || !gl.bindAttribLocation(program, ATTRIB_UV, "aUV")) {
            System.err.println("[nocturne] glBindAttribLocation unavailable; attribute layout uncertain");
            gl.deleteProgram(program);
            program = 0;
            gl.deleteShader(vertex);
            gl.deleteShader(fragment);
            recordInitFailure();
            return false;
        }
        // 链接完成后着色器对象即可删除，程序会保留各自的副本。
        gl.deleteShader(vertex);
        gl.deleteShader(fragment);
        gl.linkProgram(program);
        if (!gl.linkOk(program)) {
            System.err.println("[nocturne] program link failed: " + gl.programLog(program));
            gl.deleteProgram(program);
            program = 0;
            recordInitFailure();
            return false;
        }

        projectionLocation = gl.uniformLocation(program, "uProjection");
        colorLocation = gl.uniformLocation(program, "uColor");
        samplerLocation = gl.uniformLocation(program, "uSampler");
        textureFlagLocation = gl.uniformLocation(program, "uTexture");
        if (projectionLocation < 0 || colorLocation < 0 || samplerLocation < 0
                || textureFlagLocation < 0) {
            System.err.println("[nocturne] shader uniforms missing: uProjection=" + projectionLocation
                    + " uColor=" + colorLocation + " uSampler=" + samplerLocation
                    + " uTexture=" + textureFlagLocation);
            gl.deleteProgram(program);
            program = 0;
            recordInitFailure();
            return false;
        }

        vertexArray = gl.genVertexArray();
        vertexBuffer = gl.genBuffer();
        if (vertexArray == 0 || vertexBuffer == 0) {
            // genBuffer 曾因调用签名笔误恒返回 0，随后 glBindBuffer(0)/glBufferData 变成
            // 对空目标的操作，每帧 drawArrays 结果未定义却仍报 ready。这里直接判定未就绪。
            System.err.println("[nocturne] buffer object creation failed: vao=" + vertexArray
                    + " vbo=" + vertexBuffer);
            gl.deleteProgram(program);
            program = 0;
            gl.deleteBuffer(vertexBuffer);
            vertexBuffer = 0;
            gl.deleteVertexArray(vertexArray);
            vertexArray = 0;
            recordInitFailure();
            return false;
        }
        gl.bindVertexArray(vertexArray);
        gl.bindArrayBuffer(vertexBuffer);
        gl.enableVertexAttrib(ATTRIB_POSITION);
        gl.vertexAttribPointer(ATTRIB_POSITION, 2, FLOATS_PER_VERTEX * 4, 0);
        gl.enableVertexAttrib(ATTRIB_UV);
        gl.vertexAttribPointer(ATTRIB_UV, 2, FLOATS_PER_VERTEX * 4, 2 * 4);
        if (whiteTexture == 0 && !whiteTextureFailed) {
            whiteTexture = createWhiteTexture();
            if (whiteTexture == 0) {
                // 失败只报一次、不再重试：失败原因是上传路径本身不可用（例如缺 glPixelStorei），
                // 每次 initialise 重试只会反复写 GL 错误日志，而且永远好不了。
                whiteTextureFailed = true;
                System.err.println("[nocturne] could not create the 1x1 white texture;"
                        + " core-profile texturing unavailable (no retry)");
            }
        }

        ready = true;
        contextGeneration++;
        return true;
    }

    /** @return 成功初始化次数；上下文重建后变化。 */
    public long contextGeneration() {
        return contextGeneration;
    }

    /** 建一张 1×1 的不透明白色纹理；失败返回 0（此时纹理路径整体不可用）。 */
    private int createWhiteTexture() {
        int handle = gl.genTexture();
        if (handle == 0) {
            return 0;
        }
        gl.activeTexture(ModernGlApi.GL_TEXTURE0);
        gl.bindTexture2D(handle);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_MIN_FILTER,
                ModernGlApi.GL_NEAREST);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_MAG_FILTER,
                ModernGlApi.GL_NEAREST);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_WRAP_S,
                ModernGlApi.GL_CLAMP_TO_EDGE);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_WRAP_T,
                ModernGlApi.GL_CLAMP_TO_EDGE);
        if (!gl.uploadTexture(1, 1, new int[]{0xFFFFFFFF})) {
            gl.deleteTexture(handle);
            return 0;
        }
        gl.bindTexture2D(0);
        return handle;
    }

    /**
     * 设置用于构建投影矩阵的视口尺寸；窗口尺寸变化时调用。
     *
     * @param width  视口宽度（像素）
     * @param height 视口高度（像素）
     */
    public void setViewport(int width, int height) {
        setViewport(0, 0, width, height);
    }

    /**
     * 设置视口尺寸与原点；非全屏视口下必须传入原点，否则整个 GUI 会整体偏移。
     *
     * @param x      视口原点 x（像素）
     * @param y      视口原点 y（像素）
     * @param width  视口宽度（像素）
     * @param height 视口高度（像素）
     */
    public void setViewport(int x, int y, int width, int height) {
        this.screenX = x;
        this.screenY = y;
        this.screenWidth = width;
        this.screenHeight = height;
        this.projection = orthographic(x, y, width, height);
    }

    /** 释放本后端创建的 GL 对象；后端被替换或卸载时调用。 */
    public void dispose() {
        if (program != 0) {
            gl.deleteProgram(program);
            program = 0;
        }
        if (vertexBuffer != 0) {
            gl.deleteBuffer(vertexBuffer);
            vertexBuffer = 0;
        }
        if (vertexArray != 0) {
            gl.deleteVertexArray(vertexArray);
            vertexArray = 0;
        }
        if (whiteTexture != 0) {
            gl.deleteTexture(whiteTexture);
            whiteTexture = 0;
        }
        ready = false;
    }

    @Override
    public boolean reliableAlphaBlend() {
        // 核心 profile：每帧状态自己设置/还原，整帧遮罩不会被游戏层重复叠加。
        return true;
    }

    @Override
    public String backendName() {
        return "gl-core";
    }

    @Override
    public int scale() {
        // 物理像素 / GUI 逻辑像素：字形按这个密度栅格才不会糊。
        return screenWidth > 0 && physicalWidth > 0
                ? Math.max(1, Math.round((float) physicalWidth / screenWidth)) : 1;
    }

    @Override
    public int width() {
        return screenWidth;
    }

    @Override
    public int height() {
        return screenHeight;
    }

    /** @return 后端是否已成功初始化并处于可绘制状态 */
    @Override
    public boolean ready() {
        return ready || (canRetry() && initialise());
    }

    /**
     * 使用游戏自己的 InventoryScreen 入口绘制真实玩家模型。只有 beginFrame 已保存状态、
     * 区域可见且当帧上下文符合版本要求时才提交；任何失败都明确返回 false。
     */
    @Override
    public boolean drawPlayer(Object player, float left, float top, float right, float bottom,
                              float mouseX, float mouseY) {
        // 3D 预览自己会切 program/VAO/纹理：批里的几何先画掉。
        flushBatch();
        reclaimFromText();
        if (!ready || !stateSaved || bridge == null || player == null
                || right - left < 16.0f || bottom - top < 24.0f) {
            return false;
        }
        Object context = drawContext;
        if (context != null) {
            InventoryPlayerPreview modern = inventoryPreview(context.getClass());
            if (modern != null) {
                try {
                    return modern.draw(context, player, left, top, right, bottom, mouseX, mouseY);
                } finally {
                    restoreAfterNativePreview();
                }
            }
            LegacyInventoryPlayerPreview legacy = legacyPreview();
            if (legacy == null) {
                return false;
            }
            int center = Math.round((left + right) * 0.5f);
            int feet = Math.round(bottom - 3.0f);
            int size = Math.max(1, Math.round(Math.min((right - left) * 0.52f,
                    (bottom - top) * 0.43f)));
            try {
                return legacy.draw(bridge, context, player, center, feet, size,
                        center - mouseX, (feet - size) - mouseY);
            } finally {
                restoreAfterNativePreview();
            }
        }

        // 1.15+ 的七参 helper 会在 poseStack=null 时拒绝调用；绝不会退化成伪造模型。
        NativeInventoryPlayerPreview nativePreview = nativePreview();
        if (nativePreview == null) {
            return false;
        }
        // 固定管线 helper 不能继承 UI 的 GLSL program/VAO；否则顶点走现代属性路径，
        // 游戏写入的固定管线坐标/矩阵不会按库存界面的语义生效。
        gl.useProgram(0);
        gl.bindVertexArray(0);
        gl.bindArrayBuffer(0);
        try {
            return nativePreview.draw(bridge, player, left, top, right, bottom, mouseX, mouseY,
                    screenWidth, screenHeight);
        } finally {
            restoreAfterNativePreview();
        }
    }

    private InventoryPlayerPreview inventoryPreview(Class<?> contextType) {
        if (inventoryPlayerPreviewType != contextType) {
            inventoryPlayerPreviewType = contextType;
            inventoryPlayerPreview = InventoryPlayerPreview.bind(bridge.mapping(), bridge.gameLoader(),
                    contextType);
        }
        return inventoryPlayerPreview;
    }

    private LegacyInventoryPlayerPreview legacyPreview() {
        if (!legacyPreviewAttempted) {
            legacyPreviewAttempted = true;
            legacyPlayerPreview = LegacyInventoryPlayerPreview.bind(bridge.mapping(), bridge.gameLoader());
        }
        return legacyPlayerPreview;
    }

    private NativeInventoryPlayerPreview nativePreview() {
        if (!nativePreviewAttempted) {
            nativePreviewAttempted = true;
            nativePlayerPreview = NativeInventoryPlayerPreview.bind(bridge);
            if (nativePlayerPreview == null) {
                System.out.println("[nocturne] fixed-function native inventory player preview unavailable");
            }
        }
        return nativePlayerPreview;
    }

    /** 原生实体绘制可改 program/VAO、深度与纹理；后续 UI 必须回到本后端的帧内状态。 */
    private void restoreAfterNativePreview() {
        if (!ready) {
            return;
        }
        gl.useProgram(program);
        gl.bindVertexArray(vertexArray);
        gl.bindArrayBuffer(vertexBuffer);
        gl.activeTexture(ModernGlApi.GL_TEXTURE0);
        gl.bindTexture2D(whiteTexture);
        gl.uniform1i(samplerLocation, 0);
        gl.uniform1i(textureFlagLocation, 0);
        gl.enableBlendAndReadPrevious();
        gl.disableDepthTest();
        gl.disableCullFace();
        if (clipDepth > 0 && gl.hasScissor()) {
            int[] box = clipStack[Math.min(clipDepth, MAX_CLIP_DEPTH) - 1];
            if (box != null) {
                gl.scissor(box[0], box[1], box[2], box[3]);
            }
            gl.enableScissorTest();
        }
    }

    /** @return 尚未达到重试上限且当前已过退避时间 */
    private boolean canRetry() {
        return initFailures < MAX_INIT_FAILURES && System.nanoTime() >= nextRetryNanos;
    }

    /** 记录一次初始化失败，按指数退避推迟下一次重试（上限 {@value #MAX_INIT_FAILURES} 次）。 */
    private void recordInitFailure() {
        initFailures++;
        nextRetryNanos = System.nanoTime() + Math.min(4_000_000_000L,
                (1L << Math.min(initFailures, 10)) * 250_000_000L);
    }
    /** 应用每帧的 GL 状态；在绘制 GUI 之前调用。 */
    @Override
    public void beginFrame() {
        if (stateSaved) {
            // 上一帧的 endFrame 未执行：先还原，避免开关状态与投影逐帧累积。
            endFrame();
        }
        if (!ready && !initialise()) {
            return;
        }
        syncViewport();
        saveState();
        gl.useProgram(program);
        gl.bindVertexArray(vertexArray);
        blendBefore = gl.enableBlendAndReadPrevious();
        gl.disableDepthTest();
        // 投影含 -2/h 的 Y 翻转，所有三角形按绕序都是「背面」；不关剔除整个 GUI 会被剔光。
        gl.disableCullFace();
        // 采样器固定指向纹理单元 0，纯色绘制也绑定一张白纹理（见片元着色器的说明）。
        gl.activeTexture(ModernGlApi.GL_TEXTURE0);
        gl.uniform1i(samplerLocation, 0);
        gl.bindTexture2D(whiteTexture);
    }

    /**
     * 跟踪窗口尺寸与原点，使窗口缩放、切换全屏或使用非全屏视口后投影矩阵依然正确。
     */
    private void syncViewport() {
        int[] viewport = gl.getInteger(ModernGlApi.GL_VIEWPORT, 4);
        if (viewport == null || viewport[2] <= 0 || viewport[3] <= 0) {
            // GL 查询在该线程/上下文不可用（如 1.16.5 的 Render thread 上 glGetIntegerv
            // 调了不写值）：改走游戏自己的 Window 对象读帧缓冲尺寸（查表，无版本分支）。
            viewport = windowFramebuffer();
        }
        if (viewport == null) {
            return;
        }
        if (viewport[2] > 0 && viewport[3] > 0) {
            physicalWidth = viewport[2];
            physicalHeight = viewport[3];
        }
        // 绘制坐标统一用 GUI 逻辑尺寸（与 extractor / 固定管线一致），否则同一个 744x540 的
        // 界面在 guiScale=2 的窗口里只有一半大——1.21.1 实测就是这个问题。
        int[] gui = windowGuiScaled();
        if (gui != null && gui[2] > 0 && gui[3] > 0) {
            if (gui[2] != screenWidth || gui[3] != screenHeight || screenX != 0 || screenY != 0) {
                setViewport(0, 0, gui[2], gui[3]);
            }
            return;
        }
        if (viewport[2] > 0 && viewport[3] > 0
                && (viewport[0] != screenX || viewport[1] != screenY
                || viewport[2] != screenWidth || viewport[3] != screenHeight)) {
            setViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        }
    }

    /** @return GUI 逻辑尺寸 {@code {0,0,w,h}}；读不到时为 {@code null}（1.12 及更早没有 Window）。 */
    private int[] windowGuiScaled() {
        if (bridge == null) {
            return null;
        }
        try {
            Object minecraft = bridge.minecraft();
            if (minecraft == null) {
                return null;
            }
            Object window = bridge.callMapped(minecraft,
                    dev.nocturne.client.mapping.ClassType.MINECRAFT, "getWindow");
            if (window == null) {
                return null;
            }
            Object w = bridge.callMapped(window,
                    dev.nocturne.client.mapping.ClassType.WINDOW, "getGuiScaledWidth");
            Object h = bridge.callMapped(window,
                    dev.nocturne.client.mapping.ClassType.WINDOW, "getGuiScaledHeight");
            int width = w instanceof Number ? ((Number) w).intValue() : 0;
            int height = h instanceof Number ? ((Number) h).intValue() : 0;
            if (width > 0 && height <= 0 && physicalWidth > 0 && physicalHeight > 0) {
                // 某些版本只暴露 getGuiScaledWidth：GUI scale 是整数，用它反推高度。
                int guiScale = Math.max(1, Math.round((float) physicalWidth / width));
                height = Math.max(1, physicalHeight / guiScale);
            }
            if (width > 0 && height > 0) {
                return new int[]{0, 0, width, height};
            }
        } catch (Throwable ignored) {
            // 版本缺方法属于正常结果：回落到物理尺寸。
        }
        return null;
    }

    /**
     * 经游戏桥读 {@code Minecraft.getWindow()} 的帧缓冲宽高。
     *
     * <p>GL 视口查询不可用时的回退：1.13+ 的窗口尺寸游戏自己存了一份（每帧经
     * {@code glfwGetFramebufferSize} 刷新），走映射表读它，不写版本分支。
     * 1.8.9 等 LWJGL2 版本没有 Window 类（表里 absent），此时返回 {@code null}。
     *
     * @return {@code {0, 0, 宽, 高}}；读不到时为 {@code null}
     */
    private int[] windowFramebuffer() {
        if (bridge == null) {
            return null;
        }
        try {
            Object minecraft = bridge.minecraft();
            if (minecraft == null) {
                return null;
            }
            Object window = bridge.callMapped(minecraft,
                    dev.nocturne.client.mapping.ClassType.MINECRAFT, "getWindow");
            if (window == null) {
                return null;
            }
            Object w = bridge.callMapped(window,
                    dev.nocturne.client.mapping.ClassType.WINDOW, "getWidth");
            Object h = bridge.callMapped(window,
                    dev.nocturne.client.mapping.ClassType.WINDOW, "getHeight");
            if (w instanceof Number && h instanceof Number
                    && ((Number) w).intValue() > 0 && ((Number) h).intValue() > 0) {
                return new int[]{0, 0, ((Number) w).intValue(), ((Number) h).intValue()};
            }
            return null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 记录被本后端改写的开关与绑定状态，供 {@link #endFrame()} 精确还原。 */
    private void saveState() {
        if (stateSaved) {
            return;
        }
        if (gl.hasIsEnabled()) {
            blendWasEnabled = gl.capabilityEnabled(ModernGlApi.GL_BLEND);
            depthWasEnabled = gl.capabilityEnabled(ModernGlApi.GL_DEPTH_TEST);
            cullWasEnabled = gl.capabilityEnabled(ModernGlApi.GL_CULL_FACE);
            capsSaved = true;
        }
        // 绑定状态必须记「进入前的实际值」而不是退出时解绑成 0：1.13+ 的 GlStateManager
        // 缓存的就是这些值，解绑 0 等于把缓存与实际拆散——游戏下次设置同值会被判为
        // 「已经是它」而跳过真实调用，后续 pass 用错 program/纹理/VAO。
        programBefore = firstOf(gl.getInteger(ModernGlApi.GL_CURRENT_PROGRAM, 1));
        vaoBefore = firstOf(gl.getInteger(ModernGlApi.GL_VERTEX_ARRAY_BINDING, 1));
        arrayBufferBefore = firstOf(gl.getInteger(ModernGlApi.GL_ARRAY_BUFFER_BINDING, 1));
        activeTextureBefore = firstOf(gl.getInteger(ModernGlApi.GL_ACTIVE_TEXTURE, 1));
        textureBefore = firstOf(gl.getInteger(ModernGlApi.GL_TEXTURE_BINDING_2D, 1));
        stateSaved = true;
        if (!stateProbeLogged) {
            stateProbeLogged = true;
            // 1.16.5 上 glGetIntegerv 曾出现"调了不写值"：读出的绑定若全是 -1，
            // 说明查询通道不可用，只能退回「解绑 0」的旧行为。
            System.out.println("[nocturne] gl-core state probe: blend=" + blendWasEnabled
                    + " depth=" + depthWasEnabled + " cull=" + cullWasEnabled
                    + " program=" + programBefore + " vao=" + vaoBefore
                    + " tex=" + textureBefore + " unit=" + activeTextureBefore);
        }
    }

    /** @return 查询结果的第一个元素；不可用时返回 {@code -1} */
    private static int firstOf(int[] values) {
        return values == null || values.length == 0 ? -1 : values[0];
    }

    @Override
    public void endFrame() {
        // 帧末必须把批次画掉：漏掉就是整屏纯色消失。
        flushBatch();
        reclaimFromText();
        if (stateSaved) {
            // 只还原**我们自己改过**的开关位；查询通道不可用时什么都不做，
            // 宁可留着我们的值，也不要盲目把它们全关掉。
            if (capsSaved) {
                restore(ModernGlApi.GL_BLEND, blendWasEnabled);
                restore(ModernGlApi.GL_DEPTH_TEST, depthWasEnabled);
                restore(ModernGlApi.GL_CULL_FACE, cullWasEnabled);
                // 还原混合因子：修复前只还原开关位，glBlendFunc 的 src/dst 因子永远留在我们的
                // src-alpha 值上，同帧后续的游戏 pass 若用别的因子（发光/加色/粒子）会被静默改写。
                gl.restoreBlendFunc(blendBefore);
            }
            blendBefore = null;
            capsSaved = false;
            stateSaved = false;
        }
        if (clipDepth > 0) {
            gl.disableScissorTest();
            clipDepth = 0;
        }
        if (ready) {
            // 解绑到 0（VAO 0 是独立的默认状态，不会改写游戏 VAO 的内容）。
            // 曾经尝试「恢复到进入前的绑定」，但游戏 VAO 1 上的 glBindBuffer 会改写它自己的
            // ARRAY_BUFFER 绑定，实测直接触发 `GL_INVALID_OPERATION: Invalid VAO/VBO/pointer usage`
            // 并让服务端掉 100+ tick —— 恢复原绑定的收益远小于这个风险。
            gl.bindVertexArray(0);
            gl.bindArrayBuffer(0);
            gl.useProgram(0);
            gl.activeTexture(activeTextureBefore >= 0 ? activeTextureBefore : ModernGlApi.GL_TEXTURE0);
            gl.bindTexture2D(0);
        }
    }

    /** 还原单个开关位。 */
    private void restore(int cap, boolean enabled) {
        if (enabled) {
            gl.enableCap(cap);
        } else {
            gl.disableCap(cap);
        }
    }

    // -------------------------------------------------------------- Renderer 接口实现

    @Override
    public void rect(float x, float y, float width, float height, Color color) {
        if (width <= 0f || height <= 0f || color == null || !ready) {
            return;
        }
        ensureCapacity(6 * FLOATS_PER_VERTEX);
        int i = 0;
        // 两个三角形：(x,y) (x+w,y) (x+w,y+h) / (x,y) (x+w,y+h) (x,y+h)
        i = vertex(i, x, y);
        i = vertex(i, x + width, y);
        i = vertex(i, x + width, y + height);
        i = vertex(i, x, y);
        i = vertex(i, x + width, y + height);
        i = vertex(i, x, y + height);
        drawSolid(scratch, i, color);
    }

    @Override
    public boolean quad(float x0, float y0, float x1, float y1,
                        float x2, float y2, float x3, float y3, Color color) {
        if (!ready || color == null) return true;
        ensureCapacity(6 * FLOATS_PER_VERTEX);
        int i = vertex(0, x0, y0);
        i = vertex(i, x1, y1);
        i = vertex(i, x2, y2);
        i = vertex(i, x0, y0);
        i = vertex(i, x2, y2);
        i = vertex(i, x3, y3);
        drawSolid(scratch, i, color);
        return true;
    }

    @Override
    public void roundedRect(float x, float y, float width, float height, float radius, Color color) {
        if (width <= 0f || height <= 0f || color == null || !ready) {
            return;
        }
        float r = Math.min(radius, Math.min(width, height) / 2f);
        if (r <= 0.5f) {
            rect(x, y, width, height, color);
            return;
        }
        // 中心十字：横向一条 + 左右两条
        rect(x + r, y, width - 2f * r, height, color);
        rect(x, y + r, r, height - 2f * r, color);
        rect(x + width - r, y + r, r, height - 2f * r, color);
        // 四个角：每段的三角扇在核心 profile 下展开成三角形列表，坐标已在屏幕空间
        corner(x + r, y + r, r, 180f, 270f, color);
        corner(x + width - r, y + r, r, 270f, 360f, color);
        corner(x + width - r, y + height - r, r, 0f, 90f, color);
        corner(x + r, y + height - r, r, 90f, 180f, color);
    }

    @Override
    public void outline(float x, float y, float width, float height, float lineWidth, Color color) {
        if (width <= 0f || height <= 0f || color == null || !ready) {
            return;
        }
        // P9：线宽超过半高时上下两条在中部重叠，重叠区被画两遍（双混变实）；
        // 先夹到半高，退化成实心条而非重叠描边。
        float t = Math.max(1f, Math.min(lineWidth, Math.min(width, height) / 2f));
        rect(x, y, width, t, color);
        rect(x, y + height - t, width, t, color);
        rect(x, y + t, t, height - 2f * t, color);
        rect(x + width - t, y + t, t, height - 2f * t, color);
    }

    @Override
    public boolean line(float x1, float y1, float x2, float y2, float thickness, Color color) {
        if (color == null || !ready) {
            return false;
        }
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0e-3f) {
            return true;
        }
        float half = Math.max(1f, thickness) * 0.5f;
        float nx = -dy / length * half;
        float ny = dx / length * half;
        ensureCapacity(6 * FLOATS_PER_VERTEX);
        int i = 0;
        i = vertex(i, x1 + nx, y1 + ny);
        i = vertex(i, x1 - nx, y1 - ny);
        i = vertex(i, x2 - nx, y2 - ny);
        i = vertex(i, x1 + nx, y1 + ny);
        i = vertex(i, x2 - nx, y2 - ny);
        i = vertex(i, x2 + nx, y2 + ny);
        drawSolid(scratch, i, color);
        return true;
    }

    @Override
    public void text(String value, float x, float y, float size, Color color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        // 游戏字体立即绘制，先提交本后端背景几何，否则后提交的批次会盖住文字。
        flushBatch();
        // 交给游戏字体前必须让出本后端占用的 program 与 VAO：字体渲染器走自己的管线，
        // 留着我们的绑定会与它的状态互相覆盖。注意不要在这里改混合开关——
        // 字体绘制结束后不会替我们恢复，状态会与本后端的假设不符。
        if (ready && !yieldedToText) {
            gl.useProgram(0);
            gl.bindVertexArray(0);
            yieldedToText = true;
        }
        text.draw(value, x, y, size, color);
        // 不在这里抢回来：名字标签是成串绘制的，每条都切两次 program/VAO 在几十个实体时要
        // 上百次状态切换。下一条几何绘制（drawSolidNow）会负责恢复。
    }

    /** 从游戏字体手里夺回 program/VAO（若之前让出过）。 */
    private void reclaimFromText() {
        if (yieldedToText && ready) {
            gl.useProgram(program);
            gl.bindVertexArray(vertexArray);
            yieldedToText = false;
        }
    }

    @Override
    public float textWidth(String value, float size) {
        return text.width(value, size);
    }

    @Override
    public float textHeight(float size) {
        return text.height(size);
    }

    /**
     * 核心 profile 的纹理支路。
     *
     * <p>纯色与纹理共用同一套顶点布局（{@code x, y, u, v}）与同一个着色器：纹理绘制只是把
     * {@code uTexture} 打开并绑定目标纹理。{@code RasterTextures}/{@code GlyphAtlas} 上传的是
     * 非预乘 ARGB，与本后端的 {@code SRC_ALPHA / ONE_MINUS_SRC_ALPHA} 混合一致。
     */
    @Override
    public boolean supportsTextures() {
        return ready && whiteTexture != 0 && gl.hasTextures();
    }

    @Override
    public int uploadTexture(int id, int width, int height, int[] argb) {
        return uploadTexture(id, width, height, argb, false);
    }

    @Override
    public int uploadTexture(int id, int width, int height, int[] argb, boolean smooth) {
        // 上传纹理要改纹理绑定与解包状态，先画掉批里的几何。
        flushBatch();
        if (!gl.hasTextures() || width <= 0 || height <= 0 || argb == null) {
            return id;
        }
        int handle = id > 0 ? id : gl.genTexture();
        if (handle <= 0) {
            return id;
        }
        int filter = smooth ? ModernGlApi.GL_LINEAR : ModernGlApi.GL_NEAREST;
        gl.activeTexture(ModernGlApi.GL_TEXTURE0);
        gl.bindTexture2D(handle);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_MIN_FILTER, filter);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_MAG_FILTER, filter);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_WRAP_S,
                ModernGlApi.GL_CLAMP_TO_EDGE);
        gl.texParameteri(ModernGlApi.GL_TEXTURE_2D, ModernGlApi.GL_TEXTURE_WRAP_T,
                ModernGlApi.GL_CLAMP_TO_EDGE);
        if (!gl.uploadTexture(width, height, argb)) {
            if (handle != id) {
                gl.deleteTexture(handle);
            }
            // 失败后把绑定还原成白纹理：本后端假设「帧内总有一张纹理绑着」。
            gl.bindTexture2D(whiteTexture);
            return id;
        }
        gl.bindTexture2D(whiteTexture);
        if (uploadDiag < 4 && System.getProperty("nocturne.ui.debug") != null) {
            uploadDiag++;
            System.out.println("[nocturne] tex upload: handle=" + handle + " " + width + "x" + height
                    + " cpu0=" + Integer.toHexString(argb[0])
                    + " sample=" + Integer.toHexString(argb[Math.min(argb.length - 1, (height / 2) * width + width / 2)])
                    + " gpu=" + gl.readBackPixels(handle, width, height));
        }
        return handle;
    }

    @Override
    public void deleteTexture(int id) {
        if (id <= 0 || id == whiteTexture) {
            return;
        }
        gl.deleteTexture(id);
    }

    @Override
    public void texturedQuad(int texture, float x, float y, float width, float height,
                             float u0, float v0, float u1, float v1, int argb) {
        flushBatch();
        reclaimFromText();
        if (!ready || texture <= 0 || width <= 0f || height <= 0f || (argb >>> 24) == 0) {
            return;
        }
        ensureCapacity(6 * FLOATS_PER_VERTEX);
        int i = 0;
        i = vertex(i, x, y, u0, v0);
        i = vertex(i, x + width, y, u1, v0);
        i = vertex(i, x + width, y + height, u1, v1);
        i = vertex(i, x, y, u0, v0);
        i = vertex(i, x + width, y + height, u1, v1);
        i = vertex(i, x, y + height, u0, v1);
        if (quadDiag < 4 && System.getProperty("nocturne.ui.debug") != null) {
            quadDiag++;
            System.out.println("[nocturne] tex quad: tex=" + texture + " argb=" + Integer.toHexString(argb)
                    + " uv=" + u0 + "," + v0 + ".." + u1 + "," + v1
                    + " size=" + width + "x" + height
                    + " isTex=" + gl.isTextureHandle(texture));
        }
        gl.uniform1i(textureFlagLocation, 1);
        gl.activeTexture(ModernGlApi.GL_TEXTURE0);
        gl.bindTexture2D(texture);
        gl.bindArrayBuffer(vertexBuffer);
        gl.uploadArrayBuffer(scratch, i);
        gl.uniformMatrix4fv(projectionLocation, projection);
        gl.uniform4f(colorLocation, ((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f,
                (argb & 0xFF) / 255f, ((argb >>> 24) & 0xFF) / 255f);
        gl.drawTriangles(0, i / FLOATS_PER_VERTEX);
        // 复位：下一条纯色绘制假设绑着白纹理。
        gl.bindTexture2D(whiteTexture);
        gl.uniform1i(textureFlagLocation, 0);
    }

    @Override
    public void pushClip(float x, float y, float width, float height) {
        // 裁剪是 GL 状态切换：先画掉已累积的几何，否则它会被裁到新矩形里。
        flushBatch();
        if (!gl.hasScissor()) {
            return;
        }
        if (clipDepth >= MAX_CLIP_DEPTH) {
            // 记账以保证与 popClip 配对；更深层不再改变 GL 状态。
            if (!clipOverflowWarned) {
                clipOverflowWarned = true;
                System.err.println("[nocturne] core clip stack overflow (depth " + clipDepth
                        + " >= " + MAX_CLIP_DEPTH + "); deeper clips ignored");
            }
            clipDepth++;
            return;
        }
        int[] box = toScissorBox(x, y, width, height);
        if (clipDepth > 0) {
            box = intersection(clipStack[clipDepth - 1], box);
        }
        clipStack[clipDepth++] = box;
        gl.scissor(box[0], box[1], box[2], box[3]);
        gl.enableScissorTest();
    }

    @Override
    public void popClip() {
        flushBatch();
        if (clipDepth == 0) {
            return;
        }
        clipDepth--;
        if (clipDepth == 0) {
            gl.disableScissorTest();
            return;
        }
        if (clipDepth < MAX_CLIP_DEPTH) {
            int[] box = clipStack[clipDepth - 1];
            gl.scissor(box[0], box[1], box[2], box[3]);
        }
    }

    // -------------------------------------------------------------- 内部实现

    /**
     * 把屏幕坐标下的裁剪矩形换算成 {@code glScissor} 参数（窗口像素、原点左下）。
     *
     * <p>屏幕坐标是相对视口左上角的，需要叠加视口原点 {@link #screenX}/{@link #screenY}，
     * 再翻转 y 轴。与视口求交，越界部分不会把内容移进画面。
     */
    private int[] toScissorBox(float x, float y, float width, float height) {
        int x0 = Math.round(x);
        int y0 = Math.round(y);
        int x1 = x0 + Math.max(0, Math.round(width));
        int y1 = y0 + Math.max(0, Math.round(height));
        int vw = screenWidth > 0 ? screenWidth : Math.max(1, x1);
        int vh = screenHeight > 0 ? screenHeight : Math.max(1, y1);
        x0 = clamp(x0, 0, vw);
        x1 = clamp(x1, 0, vw);
        y0 = clamp(y0, 0, vh);
        y1 = clamp(y1, 0, vh);
        // scissor 的单位是帧缓冲像素，而绘制坐标是 GUI 逻辑像素。
        float sx = physicalWidth > 0 ? (float) physicalWidth / vw : 1f;
        float sy = physicalHeight > 0 ? (float) physicalHeight / vh : 1f;
        int px0 = Math.round(x0 * sx);
        int px1 = Math.round(x1 * sx);
        int py0 = Math.round(y0 * sy);
        int py1 = Math.round(y1 * sy);
        int pw = physicalHeight > 0 ? physicalHeight : vh;
        return new int[]{screenX + px0, screenY + pw - py1, px1 - px0, py1 - py0};
    }

    /** 把 {@code value} 夹取到 {@code [lo, hi]}。 */
    private static int clamp(int value, int lo, int hi) {
        return value < lo ? lo : (value > hi ? hi : value);
    }

    /** 计算两个裁剪矩形的交集；不相交时宽高为 0。 */
    private static int[] intersection(int[] a, int[] b) {
        int x1 = Math.max(a[0], b[0]);
        int y1 = Math.max(a[1], b[1]);
        int x2 = Math.min(a[0] + a[2], b[0] + b[2]);
        int y2 = Math.min(a[1] + a[3], b[1] + b[3]);
        return new int[]{x1, y1, Math.max(0, x2 - x1), Math.max(0, y2 - y1)};
    }

    /**
     * 绘制一个圆角扇形（核心 profile 无 {@code GL_TRIANGLE_FAN}，故展开成三角形列表）。
     *
     * @param cx,cy    圆心
     * @param radius   半径
     * @param startDeg 起始角度（度）
     * @param endDeg   结束角度（度）
     * @param color    平涂颜色
     */
    private void corner(float cx, float cy, float radius, float startDeg, float endDeg, Color color) {
        ensureCapacity((CORNER_SEGMENTS + 1) * 3 * FLOATS_PER_VERTEX);
        int i = 0;
        for (int segment = 0; segment < CORNER_SEGMENTS; segment++) {
            double a0 = Math.toRadians(startDeg + (endDeg - startDeg) * segment / (double) CORNER_SEGMENTS);
            double a1 = Math.toRadians(startDeg + (endDeg - startDeg) * (segment + 1) / (double) CORNER_SEGMENTS);
            float x0 = cx + (float) Math.cos(a0) * radius;
            float y0 = cy + (float) Math.sin(a0) * radius;
            float x1 = cx + (float) Math.cos(a1) * radius;
            float y1 = cy + (float) Math.sin(a1) * radius;
            // 三角形：圆心、p0、p1
            i = vertex(i, cx, cy);
            i = vertex(i, x0, y0);
            i = vertex(i, x1, y1);
        }
        drawSolid(scratch, i, color);
    }

    /** 按需扩容暂存顶点缓冲；容量翻倍以免频繁重分配。 */
    private void ensureCapacity(int floats) {
        if (scratch.length < floats) {
            scratch = new float[Math.max(floats, scratch.length * 2)];
        }
    }

    /** 写入一个没有纹理坐标的顶点，返回下一个写入位置。 */
    private int vertex(int index, float x, float y) {
        scratch[index] = x;
        scratch[index + 1] = y;
        scratch[index + 2] = 0f;
        scratch[index + 3] = 0f;
        return index + FLOATS_PER_VERTEX;
    }

    /** 写入一个带纹理坐标的顶点，返回下一个写入位置。 */
    private int vertex(int index, float x, float y, float u, float v) {
        scratch[index] = x;
        scratch[index + 1] = y;
        scratch[index + 2] = u;
        scratch[index + 3] = v;
        return index + FLOATS_PER_VERTEX;
    }

    /**
     * 上传暂存顶点并绘制纯色几何。
     *
     * <p>只上传恰好用到的前 {@code length} 个元素（{@code uploadArrayBuffer} 的定长重载），
     * 因此无需像旧实现那样每次绘制都 {@code new float[length]} 复制一份，避免逐帧短命数组。
     */
    private void drawSolid(float[] data, int length, Color color) {
        int vertices = length / FLOATS_PER_VERTEX;
        if (vertices == 0) {
            return;
        }
        int argb = color.argb; // Color 把打包值暴露成字段而不是方法
        // 同色几何先攒起来：一次 outline = 4 条边、一次 roundedRect = 3 条 + 4 个圆角，
        // 每条都单独 glBufferData + drawArrays 时，实体一多就是每帧上千次 GL 调用。
        if (batchColor != 0 && (batchColor != argb || batchCount + length > batchBuffer.length)) {
            flushBatch();
        }
        if (length > batchBuffer.length) {
            // 单个图元就超过整个缓冲：只能立刻画，不进批。
            drawSolidNow(data, length, color, argb);
            return;
        }
        System.arraycopy(data, 0, batchBuffer, batchCount, length);
        batchCount += length;
        batchColor = argb;
    }

    /** 把已累积的同色几何一次性上传并绘制。 */
    private void flushBatch() {
        if (batchCount == 0) {
            return;
        }
        Color color = Color.of(batchColor);
        drawSolidNow(batchBuffer, batchCount, color, batchColor);
        batchCount = 0;
        batchColor = 0;
    }

    /** 立即上传并绘制一段纯色几何（批处理与非批处理共用）。 */
    private void drawSolidNow(float[] data, int length, Color color, int argb) {
        int vertices = length / FLOATS_PER_VERTEX;
        if (vertices == 0) {
            return;
        }
        reclaimFromText();
        gl.uniform1i(textureFlagLocation, 0);
        // 纯色也绑白纹理：uniform 分支不保证跳过采样（见片元着色器）。
        gl.bindTexture2D(whiteTexture);
        gl.bindArrayBuffer(vertexBuffer);
        gl.uploadArrayBuffer(data, length);
        gl.uniformMatrix4fv(projectionLocation, projection);
        gl.uniform4f(colorLocation, color.rf(), color.gf(), color.bf(), color.af());
        gl.drawTriangles(0, vertices);
        drawCalls++;
        drawnVertices += vertices;
    }

    /**
     * 列主序正交投影矩阵，把视口左上角 (x,y) 映射到 NDC 的 (-1,1)，
     * 使 UI 可以直接使用相对视口的屏幕像素坐标。
     */
    static float[] orthographic(int width, int height) {
        return orthographic(0, 0, width, height);
    }

    /**
     * 带视口原点的列主序正交投影矩阵。
     *
     * @param x,y      视口在窗口中的原点（像素）
     * @param width,h  视口宽高（像素）
     */
    static float[] orthographic(int x, int y, int width, int height) {
        float w = width <= 0 ? 1f : width;
        float h = height <= 0 ? 1f : height;
        return new float[]{
                2f / w, 0f, 0f, 0f,
                0f, -2f / h, 0f, 0f,
                0f, 0f, -1f, 0f,
                -2f * x / w - 1f, 2f * y / h + 1f, 0f, 1f,
        };
    }
}
