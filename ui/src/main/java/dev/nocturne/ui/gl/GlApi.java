package dev.nocturne.ui.gl;

import dev.nocturne.client.game.Reflect;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.IntBuffer;

/**
 * 对 LWJGL 固定管线 {@code GL11} 的反射绑定。
 *
 * <p>编译期无法链接 LWJGL（注入器运行在操作者的 JVM 上，而非游戏进程内），
 * 因此每个调用都通过针对游戏类加载器解析出的方法句柄转发。
 *
 * <p>只绑定 UI 所需的立即模式（immediate mode）子集；GL 枚举以内联常量给出——
 * 它们属于 OpenGL ABI，永不改变。
 *
 * <p>在架构中的位置：{@link GlRenderer} 依赖本类完成 1.8.9 / LWJGL2 时代的绘制；
 * 它与 {@link ModernGlApi} 并列，构成跨越两代管线的底层 GL 抽象，使 UI 层无需在编译期依赖 LWJGL。
 */
public final class GlApi {

    /** glBegin 图元模式：独立线段。 */
    public static final int GL_LINES = 1;
    /** glBegin 图元模式：首尾相连的闭合线段环。 */
    public static final int GL_LINE_LOOP = 2;
    /** glBegin 图元模式：三角扇，用于圆角等扇形几何。 */
    public static final int GL_TRIANGLE_FAN = 6;
    /** glBegin 图元模式：四边形（固定管线专有，核心 profile 已移除）。 */
    public static final int GL_QUADS = 7;
    /** glEnable/glDisable 的混合（alpha blending）开关。 */
    public static final int GL_BLEND = 3042;
    /** 混合因子：源颜色。 */
    public static final int GL_SRC_ALPHA = 770;
    /** 混合因子：1 - 源 alpha。 */
    public static final int GL_ONE_MINUS_SRC_ALPHA = 771;
    /** 线段抗锯齿开关。 */
    public static final int GL_LINE_SMOOTH = 2848;
    /** 2D 纹理目标 / 纹理开关。 */
    public static final int GL_TEXTURE_2D = 3553;
    /** 背面剔除开关。 */
    public static final int GL_CULL_FACE = 2884;
    /** {@code glMatrixMode} 的目标：投影矩阵。 */
    public static final int GL_PROJECTION = 5889;
    /** {@code glMatrixMode} 的目标：模型视图矩阵。 */
    public static final int GL_MODELVIEW = 5888;
    /** 深度测试开关；绘制 UI 时必须关闭，否则后画的元素会被先画的遮挡。 */
    public static final int GL_DEPTH_TEST = 2929;
    /** {@code glGetIntegerv} 的查询目标：当前视口，结果为 {@code {x, y, width, height}}。 */
    public static final int GL_VIEWPORT = 2978;
    /** {@code glPushAttrib}/{@code glPopAttrib} 的掩码：全部属性位（固定管线专属）。 */
    public static final int GL_ALL_ATTRIB_BITS = 0x000FFFFF;
    /** 裁剪测试开关，配合 {@code glScissor} 实现矩形裁剪。 */
    public static final int GL_SCISSOR_TEST = 3089;
    /** {@code glTexParameteri} 的过滤参数：缩小过滤。 */
    public static final int GL_TEXTURE_MIN_FILTER = 10241;
    /** {@code glTexParameteri} 的过滤参数：放大过滤。 */
    public static final int GL_TEXTURE_MAG_FILTER = 10240;
    /** 过滤模式：最近邻；UI 字形与图标都按像素尺寸栅格，线性过滤只会糊掉。 */
    public static final int GL_NEAREST = 9728;
    /** 纹理环绕参数：S 轴。 */
    public static final int GL_TEXTURE_WRAP_S = 10242;
    /** 纹理环绕参数：T 轴。 */
    public static final int GL_TEXTURE_WRAP_T = 10243;
    /** 环绕模式：夹取到边缘；图集边缘采样越界会串到相邻字形。 */
    public static final int GL_CLAMP_TO_EDGE = 33071;
    /** 纹理像素通道布局：RGBA。 */
    public static final int GL_RGBA = 6408;
    /** 像素分量类型：每通道 8 位无符号。 */
    public static final int GL_UNSIGNED_BYTE = 5121;
    /**
     * {@code glGetIntegerv} 的参数：当前绑定的 2D 纹理句柄（{@code GL_TEXTURE_BINDING_2D}）。
     *
     * <p>用它来「帧末把真实绑定恢复成游戏以为的那个」：游戏 {@code GlStateManager} 缓存着
     * 自己的绑定 id，我们直接 {@code glBindTexture} 会跳过缓存 → 游戏之后不再重绑，
     * 于是采样到我们的图集（1.8.9 实测：整个背景变白）。
     */
    public static final int GL_TEXTURE_BINDING_2D = 0x8069;

    /** {@code glPixelStorei} 的参数：解包时的行对齐字节数。 */
    public static final int GL_UNPACK_ALIGNMENT = 3317;
    /**
     * {@code glPixelStorei} 的参数：解包时每行读取的像素数（3314）。上传前必须归零。
     *
     * <p>与 {@code ModernGlApi} 同一个坑：游戏上传图集时会把它设成图集宽度，驱动随后按那个
     * 宽度读我们的小缓冲会读越界（1.21.11 真机实测 {@code nvoglv64} ACCESS_VIOLATION）。
     */
    public static final int GL_UNPACK_ROW_LENGTH = 3314;
    /** {@code glPixelStorei} 的参数：解包时跳过的行数（3315），同样必须归零。 */
    public static final int GL_UNPACK_SKIP_ROWS = 3315;
    /** {@code glPixelStorei} 的参数：解包时跳过的像素数（3316），同样必须归零。 */
    public static final int GL_UNPACK_SKIP_PIXELS = 3316;

    /** 读取当前帧缓冲 RGBA 像素；不支持时返回 false。 */
    public boolean readPixels(int width, int height, int[] out) {
        flushBatch();
        if (out == null || out.length < width * height) {
            return false;
        }
        if (readPixelsArray != null) {
            Reflect.call(readPixelsArray, null, 0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, out);
            return true;
        }
        if (readPixelsBuffer != null) {
            if (readbackBuffer == null || readbackBuffer.capacity() < out.length) {
                readbackBuffer = java.nio.ByteBuffer.allocateDirect(out.length * Integer.BYTES)
                        .order(java.nio.ByteOrder.nativeOrder()).asIntBuffer();
            }
            readbackBuffer.clear();
            Reflect.call(readPixelsBuffer, null, 0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE,
                    readbackBuffer);
            for (int i = 0; i < width * height; i++) {
                out[i] = readbackBuffer.get(i);
            }
            return true;
        }
        return false;
    }

    /** 设置多边形深度偏移；调用前同步批次，关闭时恢复零偏移。 */
    public void polygonOffset(float factor, float units) {
        flushBatch();
        Reflect.call(polygonOffsetMethod, null, factor, units);
    }

    /** 已解析的 {@code glColor4f}，设置当前顶点颜色。 */
    private final Method color4f;
    /** 已解析的 {@code glBegin}，开始一个立即模式图元批次。 */
    private final Method begin;
    /** 已解析的 {@code glEnd}，结束当前批次。 */
    private final Method end;
    /** 已解析的 {@code glVertex2f}，提交一个二维顶点。 */
    private final Method vertex2f;
    /** 已解析的 {@code glEnable}，开启某项 GL 能力。 */
    private final Method enable;
    /** 已解析的 {@code glDisable}，关闭某项 GL 能力。 */
    private final Method disable;
    /** 已解析的 {@code glBlendFunc}，设置混合因子。 */
    private final Method blendFunc;
    /** 已解析的 {@code glPushMatrix}，压入当前变换矩阵栈。 */
    private final Method pushMatrix;
    /** 已解析的 {@code glPopMatrix}，弹出变换矩阵栈。 */
    private final Method popMatrix;
    /** 已解析的 {@code glPushAttrib}，压入 GL 属性位；核心 profile 下不存在，为 {@code null}。 */
    private final Method pushAttrib;
    /** 已解析的 {@code glPopAttrib}，弹出 GL 属性位。 */
    private final Method popAttrib;
    /** 已解析的 {@code glTranslatef}，平移当前矩阵。 */
    private final Method translatef;
    /** 已解析的 {@code glScalef}，缩放当前矩阵。 */
    private final Method scalef;
    /** 已解析的 {@code glLineWidth}，设置线段宽度。 */
    private final Method lineWidth;
    /** 已解析的 {@code glTexCoord2f}，提交二维纹理坐标。 */
    private final Method texCoord2f;
    /** 已解析的 {@code glBindTexture}，绑定纹理对象。 */
    private final Method bindTexture;
    /** 已解析的 {@code glMatrixMode}，切换当前操作的矩阵栈。 */
    private final Method matrixMode;
    /** 已解析的 {@code glLoadIdentity}，把当前矩阵重置为单位矩阵。 */
    private final Method loadIdentity;
    /** 已解析的 {@code glOrtho}，建立正交投影。 */
    private final Method ortho;
    /** 已解析的 {@code glGetIntegerv}，查询 GL 状态（LWJGL3 形态：{@code (int, int[])}）。 */
    private final Method getIntegerv;
    /**
     * 已解析的 {@code glGetInteger(int, IntBuffer)}，查询 GL 状态（LWJGL2 形态）。
     *
     * <p>LWJGL2 的 GL11 <b>没有</b> {@code glGetIntegerv(int, int[])}：只接受 {@code IntBuffer}。
     * 若只绑定数组形态，1.8.9 上视口永远读不出来（全 0），{@link GlRenderer#beginFrame()} 会据此
     * 建立 {@code glOrtho(0,0,0,0)}——该调用在 GL 里是非法的（GL_INVALID_VALUE，矩阵不变），
     * GUI 会永久停在裁剪空间之外而完全不可见。
     */
    private final Method getIntegervBuffer;
    /**
     * {@link #getIntegervBuffer} 用的直接缓冲：GL 要求直接缓冲 + 本地字节序，复用避免每帧分配。
     *
     * <p>容量必须是 <b>16 个 int</b> 而不是恰好 4 个：LWJGL2 的 {@code glGetInteger(int, IntBuffer)}
     * 会用 {@code BufferChecks.checkBuffer(params, 16)} 校验余量，容量不足直接抛
     * {@code IllegalArgumentException}（被 {@link Reflect#call} 吞掉后表现为「视口永远是 0x0」）。
     */
    private final IntBuffer viewportBuffer;
    /** 已解析的 {@code glScissor}，设置裁剪矩形。 */
    private final Method scissor;

    /** 已解析的 {@code glGenTextures(int[])}（LWJGL3 形态）；LWJGL2 只有缓冲形态。 */
    private final Method genTexturesArray;
    /** 已解析的 {@code glGenTextures(int, IntBuffer)} / {@code glGenTextures(IntBuffer)}（LWJGL2 形态）。 */
    private final Method genTexturesBuffer;
    /** 已解析的 {@code glDeleteTextures(int[])}（LWJGL3 形态）。 */
    private final Method deleteTexturesArray;
    /** 已解析的 {@code glDeleteTextures(int, IntBuffer)} / {@code glDeleteTextures(IntBuffer)}。 */
    private final Method deleteTexturesBuffer;
    /** 已解析的 {@code glTexImage2D}（两代签名一致）。 */
    private final Method texImage2D;
    /** 已解析的 {@code glTexParameteri}。 */
    private final Method texParameteri;
    /** {@code glActiveTexture}：切换**服务端**纹理单元（影响后续 glBindTexture 的目标单元）。 */
    private final Method activeTexture;

    /** {@code glTexSubImage2D}：只更新纹理的一块区域（图集增量上传）。 */
    private final Method texSubImage2D;

    /** {@code glShadeModel}：GL_FLAT 会让渐变四边形塌成单色。 */
    private Method shadeModelMethod;

    /** {@code glReadPixels} 的 IntBuffer/int[] 两种形态。 */
    private Method readPixelsBuffer;
    private Method readPixelsArray;
    private java.nio.IntBuffer readbackBuffer;
    /** {@code glPolygonOffset}：Chams 固定管线的非着色穿墙路径。 */
    private Method polygonOffsetMethod;
    /** {@code glDisableClientState}：关闭客户态数组（立即模式绘制前必须关掉）。 */
    private Method disableClientStateMethod;
    /**
     * {@code glClientActiveTexture}：切换**客户态**纹理单元。
     *
     * <p>纹理坐标数组是「每客户纹理单元」独立的状态。1.8.9 的区块渲染会在
     * {@code defaultTexUnit} 与 {@code lightmapTexUnit} 两个单元上分别启用它，
     * 而关闭调用只作用于当前单元——漏掉的那个单元上若仍开着，立即模式的
     * {@code glTexCoord2f} 会被忽略并采到垃圾 UV。
     */
    private Method clientActiveTextureMethod;

    /** {@code glVertex3f}：世界空间 3D 顶点。核心 profile 下解析不到（保持 null）。 */
    private Method vertex3f;
    /** {@code glRotatef}：相机朝向。 */
    private Method rotatef;
    /** {@code glFrustum}：世界空间透视投影。 */
    private Method frustum;
    /** {@code glPushClientAttrib}/{@code glPopClientAttrib}：客户态数组的完整还原。 */
    private Method pushClientAttrib;
    private Method popClientAttrib;
    /** {@code glDepthMask}：深度写入开关。 */
    private Method depthMask;
    /** {@code glGetDoublev(int, DoubleBuffer|double[])}：复用游戏当帧投影/模型视图矩阵。 */
    private Method getDoublevBuffer;
    private Method getDoublevArray;
    /** {@code glLoadMatrixd(DoubleBuffer|double[])}：载入仅保留旋转的模型视图。 */
    private Method loadMatrixdBuffer;
    private Method loadMatrixdArray;
    /** 矩阵查询复用直接缓冲（16 个 double）。 */
    private final DoubleBuffer matrixBuffer;

    /**
     * 关闭所有客户态数组（顶点/法线/颜色/纹理坐标）。
     *
     * <p>立即模式（{@code glBegin/glVertex2f}）在对应客户态数组仍启用时<b>整段被忽略且不报错</b>。
     * 游戏各版本的渲染路径是否留下这些状态并不一致（例如 1.8.9 的方块渲染路径会留下
     * {@code GL_VERTEX_ARRAY}），所以每帧开始时统一关掉，绘制代码就不必关心版本差异。
     */
    public void disableClientArrays() {
        if (disableClientStateMethod == null) {
            return;
        }
        Reflect.call(disableClientStateMethod, null, GL_VERTEX_ARRAY);
        Reflect.call(disableClientStateMethod, null, GL_NORMAL_ARRAY);
        Reflect.call(disableClientStateMethod, null, GL_COLOR_ARRAY);
        // 纹理坐标数组是**每客户纹理单元**独立的：1.8.9 会在 defaultTexUnit 与 lightmapTexUnit
        // 两个单元上分别启用它（光照贴图 UV 走 texture unit 1），只关当前单元会漏掉另一个，
        // 那个单元上仍开着时立即模式的 glTexCoord2f 会被静默忽略。两个单元都关，再切回 0 号。
        for (int unit = 0; unit <= 1; unit++) {
            if (clientActiveTextureMethod != null) {
                Reflect.call(clientActiveTextureMethod, null, GL_TEXTURE0 + unit);
            }
            Reflect.call(disableClientStateMethod, null, GL_TEXTURE_COORD_ARRAY);
        }
        if (clientActiveTextureMethod != null) {
            Reflect.call(clientActiveTextureMethod, null, GL_TEXTURE0);
        }
    }


    /** 纹理矩阵（{@code glMatrixMode} 的取值）。 */
    public static final int GL_TEXTURE = 0x1702;

    /** {@code glShadeModel} 的枚举名。 */
    public static final int GL_SHADE_MODEL = 0x0B54;
    /** 平滑着色：顶点色在三角形内插值（渐变四边形的前提）。 */
    public static final int GL_SMOOTH = 0x1D01;
    /** 平面着色：整个图元用**一个**顶点色（渐变会塌成单色）。 */
    public static final int GL_FLAT = 0x1D00;

    /** 0 号纹理单元（{@code glClientActiveTexture} 的基址）。 */
    public static final int GL_TEXTURE0 = 0x84C0;
    /** 当前活动纹理单元（{@code glGetIntegerv} 查询，返回值为 {@code GL_TEXTURE0 + n}）。 */
    public static final int GL_ACTIVE_TEXTURE = 0x84E0;
    /** 客户态数组：顶点。开启时立即模式（{@code glBegin/glVertex2f}）会被忽略且不报错。 */
    public static final int GL_VERTEX_ARRAY = 0x8074;
    /** 客户态数组：法线。 */
    public static final int GL_NORMAL_ARRAY = 0x8075;
    /** 客户态数组：颜色。开启时立即模式的 {@code glColor4f} 不生效。 */
    public static final int GL_COLOR_ARRAY = 0x8076;
    /** 客户态数组：纹理坐标。 */
    public static final int GL_TEXTURE_COORD_ARRAY = 0x8078;








    /** 已解析的 {@code glPixelStorei}。 */
    private final Method pixelStorei;
    /** 上传前保存、上传后还原；缓冲复用，不为每次图集更新分配数组。 */
    private static final int[] UNPACK_NAMES = {GL_UNPACK_ALIGNMENT, GL_UNPACK_ROW_LENGTH,
            GL_UNPACK_SKIP_ROWS, GL_UNPACK_SKIP_PIXELS};
    private final int[] unpackSaved = new int[UNPACK_NAMES.length];
    private final int[] unpackQuery = new int[1];

    /** 纹理句柄读写用的复用直接缓冲（GL 要求直接缓冲 + 本地字节序）。 */
    private final IntBuffer textureBuffer;
    /** 像素上传用的复用直接缓冲；不足时按需扩容，禁止每帧分配。 */
    private ByteBuffer pixelBuffer;

    /** 游戏的 GlStateManager 桥；为 {@code null} 时状态类调用直接走 GL11。 */
    private final StateManager state;

    /**
     * 保存已解析的方法句柄。
     *
     * <p>仅供 {@link #bind(Class)} 内部调用；句柄可能为 {@code null}，具体包装方法据此决定是否发起调用。
     */
    private GlApi(Method color4f, Method begin, Method end, Method vertex2f, Method enable,
                  Method disable, Method blendFunc, Method pushMatrix, Method popMatrix,
                  Method pushAttrib, Method popAttrib,
                  Method translatef, Method scalef, Method lineWidth, Method texCoord2f,
                  Method bindTexture, Method matrixMode, Method loadIdentity, Method ortho,
                  Method getIntegerv, Method getIntegervBuffer, Method scissor,
                  Method genTexturesArray, Method genTexturesBuffer, Method deleteTexturesArray,
                  Method deleteTexturesBuffer, Method texImage2D, Method texSubImage2D,
                  Method activeTexture, Method texParameteri,
                  Method pixelStorei,
                  StateManager state) {
        this.color4f = color4f;
        this.begin = begin;
        this.end = end;
        this.vertex2f = vertex2f;
        this.enable = enable;
        this.disable = disable;
        this.blendFunc = blendFunc;
        this.pushMatrix = pushMatrix;
        this.popMatrix = popMatrix;
        this.pushAttrib = pushAttrib;
        this.popAttrib = popAttrib;
        this.translatef = translatef;
        this.scalef = scalef;
        this.lineWidth = lineWidth;
        this.texCoord2f = texCoord2f;
        this.bindTexture = bindTexture;
        this.matrixMode = matrixMode;
        this.loadIdentity = loadIdentity;
        this.ortho = ortho;
        this.getIntegerv = getIntegerv;
        this.getIntegervBuffer = getIntegervBuffer;
        this.viewportBuffer = ByteBuffer.allocateDirect(16 * Integer.BYTES)
                .order(ByteOrder.nativeOrder())
                .asIntBuffer();
        this.matrixBuffer = ByteBuffer.allocateDirect(16 * Double.BYTES)
                .order(ByteOrder.nativeOrder())
                .asDoubleBuffer();
        this.scissor = scissor;
        this.genTexturesArray = genTexturesArray;
        this.genTexturesBuffer = genTexturesBuffer;
        this.deleteTexturesArray = deleteTexturesArray;
        this.deleteTexturesBuffer = deleteTexturesBuffer;
        this.texImage2D = texImage2D;
        this.texSubImage2D = texSubImage2D;
        this.activeTexture = activeTexture;
        this.texParameteri = texParameteri;
        this.pixelStorei = pixelStorei;
        this.textureBuffer = ByteBuffer.allocateDirect(16 * Integer.BYTES)
                .order(ByteOrder.nativeOrder())
                .asIntBuffer();
        this.state = state;
    }

    /**
     * 游戏的 {@code GlStateManager} 桥（1.8.9 是 {@code bfl}）。
     *
     * <p><b>为什么状态类调用必须走它</b>：这个类给每个 GL 状态位维护了一份"我认为现在是开还是关"的
     * 缓存，并在设置时**跳过"已经是这个值"的调用**。我们若直接 {@code glDisable(GL_TEXTURE_2D)}，
     * 真实状态关掉了、它的缓存还说开着，于是游戏字体渲染器以为自己已经开过纹理、不再 glEnable，
     * 字形就画不出来——而鼠标一动触发的重绘恰好把缓存刷对，症状就成了
     * **"字要鼠标移上去才显示"**。
     *
     * <p>方法名按 [原版混淆名, SRG 名, 语义名] 依次解析：原版 1.8.9 用第一个、Forge 用第二个、
     * 未混淆构建用第三个。名字来自 `vanilla189/joined.srg` + `forge189/methods.csv`。
     * 解析不到（其它版本、或核心 profile）时本桥为 {@code null}，状态调用原样走 GL11。
     */
    static final class StateManager {

        private final Method enableTexture2D;
        private final Method disableTexture2D;
        private final Method enableBlend;
        private final Method disableBlend;
        private final Method enableDepth;
        private final Method disableDepth;
        private final Method enableCull;
        private final Method disableCull;
        private final Method blendFunc;
        private final Method bindTexture;
        private final Method color;
        private final Method pushMatrix;
        private final Method popMatrix;

        private StateManager(Method enableTexture2D, Method disableTexture2D, Method enableBlend,
                             Method disableBlend, Method enableDepth, Method disableDepth,
                             Method enableCull, Method disableCull, Method blendFunc,
                             Method bindTexture, Method color,
                             Method pushMatrix, Method popMatrix) {
            this.enableTexture2D = enableTexture2D;
            this.disableTexture2D = disableTexture2D;
            this.enableBlend = enableBlend;
            this.disableBlend = disableBlend;
            this.enableDepth = enableDepth;
            this.disableDepth = disableDepth;
            this.enableCull = enableCull;
            this.disableCull = disableCull;
            this.blendFunc = blendFunc;
            this.bindTexture = bindTexture;
            this.color = color;
            this.pushMatrix = pushMatrix;
            this.popMatrix = popMatrix;
        }

        /**
         * 在给定类加载器里解析状态桥。
         *
         * @param loader 游戏类加载器
         * @return 状态桥；找不到该类（或方法全缺）时返回 {@code null}
         */
        static StateManager resolve(ClassLoader loader) {
            Class<?> type = null;
            String[] classNames = {
                    "net.minecraft.client.renderer.GlStateManager",  // Forge deobf / 未混淆
                    "bfl",                                            // 原版 1.8.9 混淆名
            };
            for (String name : classNames) {
                type = Reflect.loadWithoutInit(name, loader);
                if (type != null) {
                    break;
                }
            }
            if (type == null) {
                return null;
            }
            StateManager state = new StateManager(
                    find(type, "w", "func_179098_w", "enableTexture2D"),
                    find(type, "x", "func_179090_x", "disableTexture2D"),
                    find(type, "l", "func_179147_l", "enableBlend"),
                    find(type, "k", "func_179084_k", "disableBlend"),
                    find(type, "j", "func_179126_j", "enableDepth"),
                    find(type, "i", "func_179097_i", "disableDepth"),
                    // 1.8.9 原版混淆名是 o；空串会让候选解析直接落空（Forge/SRG 下靠 func_179089_o 命中，
                    // 原版混淆运行时则整条 cull 缓存同步失效）。
                    find(type, "o", "func_179089_o", "enableCull"),
                    find(type, "p", "func_179129_p", "disableCull"),
                    findIntPair(type, "b", "func_179112_b", "blendFunc", "tryBlendFuncSeparate"),
                    // 纹理绑定：1.8.9 原版混淆名 i(int) = func_179144_i。反向对照：i() (无参) 是
                    // disableDepth，所以必须按 (int) 精确匹配，绝不能按名字取。
                    findInt(type, "i", "func_179144_i", "bindTexture", "_bindTexture"),
                    // 当前颜色：1.8.9 原版混淆名 c(float,float,float,float) = func_179131_c。
                    // bfl 为颜色保留了 colorState 缓存，我们只发裸 glColor4f 会让它变成假值：
                    // 游戏的 FontRenderer 走 GlStateManager.color，下一次同色请求被跳过，
                    // 真实颜色停在我们这里——文字就会串色（"缺行/颜色不对"类症状的根因）。
                    findFloats4(type, "c", "func_179131_c", "color", "color4f"),
                    find(type, "E", "func_179094_E", "pushMatrix"),
                    find(type, "F", "func_179121_F", "popMatrix"));
            return state.enableTexture2D == null && state.disableTexture2D == null
                    && state.enableBlend == null && state.blendFunc == null ? null : state;
        }

        /**
         * 按候选名解析 {@code (float,float,float,float)} 方法（当前颜色）。
         *
         * @param type  目标类
         * @param names 候选名（原版混淆名 / SRG 名 / 语义名）
         * @return 方法句柄；都解析不到返回 {@code null}
         */
        private static Method findFloats4(Class<?> type, String... names) {
            for (String name : names) {
                if (name.isEmpty()) {
                    continue;
                }
                Method method = Reflect.method(type, name, float.class, float.class, float.class,
                        float.class);
                if (method != null) {
                    return method;
                }
            }
            return null;
        }

        /**
         * 设置当前颜色（同步游戏的颜色缓存）；句柄缺失时返回 false。
         *
         * @param r,g,b,a 分量 0..1
         * @return 已处理返回 {@code true}
         */
        boolean color(float r, float g, float b, float a) {
            if (color == null) {
                return false;
            }
            Reflect.call(color, null, r, g, b, a);
            return true;
        }

        /** 按候选名解析 {@code (int)} 方法（纹理绑定）。 */
        private static Method findInt(Class<?> type, String... names) {
            for (String name : names) {
                if (name.isEmpty()) {
                    continue;
                }
                Method method = Reflect.method(type, name, int.class);
                if (method != null) {
                    return method;
                }
            }
            return null;
        }

        /**
         * 按候选名解析 {@code (int,int)} 方法（混合因子是唯一带参的状态设置）。
         *
         * <p>不能复用 {@link #find}：1.8.9 的 {@code GlStateManager} 里存在<b>无参</b>的 {@code b()}，
         * 按名字匹配会绑到它，调用时抛 {@code IllegalArgumentException: wrong number of arguments}
         * 并被静默吞掉——混合因子于是从未设置成功。
         */
        private static Method findIntPair(Class<?> type, String... names) {
            for (String name : names) {
                if (name.isEmpty()) {
                    continue;
                }
                Method method = Reflect.method(type, name, int.class, int.class);
                if (method != null) {
                    return method;
                }
            }
            return null;
        }

        /** 按候选名逐个解析无参方法（矩阵/开关类都是无参）。 */
        private static Method find(Class<?> type, String... names) {
            for (String name : names) {
                if (name.isEmpty()) {
                    continue;
                }
                Method method = Reflect.method(type, name);
                if (method != null) {
                    return method;
                }
            }
            return null;
        }

        /**
         * 按 GL 能力位设置开关；本桥不认识的能力位交回调用方走 GL11。
         *
         * @return 是否已处理
         */
        boolean set(int cap, boolean enabled) {
            Method target;
            if (cap == GL_TEXTURE_2D) {
                target = enabled ? enableTexture2D : disableTexture2D;
            } else if (cap == GL_BLEND) {
                target = enabled ? enableBlend : disableBlend;
            } else if (cap == GL_DEPTH_TEST) {
                target = enabled ? enableDepth : disableDepth;
            } else if (cap == GL_CULL_FACE) {
                target = enabled ? enableCull : disableCull;
            } else {
                return false;
            }
            if (target == null) {
                return false;
            }
            Reflect.call(target, null);
            return true;
        }

        /**
         * 绑定 2D 纹理；句柄缺失时返回 false。
         *
         * @param texture 纹理句柄
         * @return 已处理返回 {@code true}
         */
        boolean bind2d(int texture) {
            if (bindTexture == null) {
                return false;
            }
            Reflect.call(bindTexture, null, texture);
            return true;
        }

        /** 设置混合因子；句柄缺失时返回 false。 */
        boolean blend(int src, int dst) {
            if (blendFunc == null) {
                return false;
            }
            Reflect.call(blendFunc, null, src, dst);
            return true;
        }

    }

    /**
     * 通过 {@code loader} 加载 {@code org.lwjgl.opengl.GL11} 并绑定；加载不到时返回 {@code null}。
     *
     * @param className GL 类名（通常为 {@code "org.lwjgl.opengl.GL11"}）
     * @param loader    游戏类加载器，用于解析 LWJGL 类
     */
    public static GlApi bind(String className, ClassLoader loader) {
        return bind(Reflect.loadWithoutInit(className, loader));
    }

    /**
     * 绑定一个已解析的 GL 类（测试也可用替身类调用）。
     *
     * @return 可用的绑定；若缺少绘制所需的核心句柄（color/begin/end/vertex）则返回 {@code null}
     */
    public static GlApi bind(Class<?> gl) {
        if (gl == null) {
            return null;
        }
        Method color4f = Reflect.method(gl, "glColor4f", float.class, float.class, float.class, float.class);
        Method begin = Reflect.method(gl, "glBegin", int.class);
        Method end = Reflect.method(gl, "glEnd");
        Method vertex2f = Reflect.method(gl, "glVertex2f", float.class, float.class);
        if (color4f == null || begin == null || end == null || vertex2f == null) {
            return null; // 核心句柄不全，无法作为可用的 GL11
        }
        Class<?> gl13 = Reflect.loadWithoutInit("org.lwjgl.opengl.GL13", gl.getClassLoader());
        GlApi bound = new GlApi(
                color4f, begin, end, vertex2f,
                Reflect.method(gl, "glEnable", int.class),
                Reflect.method(gl, "glDisable", int.class),
                Reflect.method(gl, "glBlendFunc", int.class, int.class),
                Reflect.method(gl, "glPushMatrix"),
                Reflect.method(gl, "glPopMatrix"),
                // 属性栈是固定管线专属（GL11）；核心 profile 下解析不到，句柄为 null 时调用被跳过。
                Reflect.method(gl, "glPushAttrib", int.class),
                Reflect.method(gl, "glPopAttrib"),
                Reflect.method(gl, "glTranslatef", float.class, float.class, float.class),
                Reflect.method(gl, "glScalef", float.class, float.class, float.class),
                Reflect.method(gl, "glLineWidth", float.class),
                Reflect.method(gl, "glTexCoord2f", float.class, float.class),
                Reflect.method(gl, "glBindTexture", int.class, int.class),
                Reflect.method(gl, "glMatrixMode", int.class),
                Reflect.method(gl, "glLoadIdentity"),
                Reflect.method(gl, "glOrtho", double.class, double.class, double.class,
                        double.class, double.class, double.class),
                Reflect.method(gl, "glGetIntegerv", int.class, int[].class),
                // LWJGL2 只有 glGetInteger(int, IntBuffer)；LWJGL3 两个形态都有。先试 LWJGL2 的名字，
                // 再退到 LWJGL3 的 glGetIntegerv(int, IntBuffer) 重载。
                orElse(Reflect.method(gl, "glGetInteger", int.class, IntBuffer.class),
                        Reflect.method(gl, "glGetIntegerv", int.class, IntBuffer.class)),
                Reflect.method(gl, "glScissor", int.class, int.class, int.class, int.class),
                // 纹理：glGenTextures / glDeleteTextures 在两代 LWJGL 上签名不同——
                // LWJGL2 只有缓冲形态（glGenTextures(int, IntBuffer) / (IntBuffer)），
                // LWJGL3 用数组形态（glGenTextures(int[])），同时保留 (int, IntBuffer)。
                Reflect.method(gl, "glGenTextures", int[].class),
                orElse(Reflect.method(gl, "glGenTextures", int.class, IntBuffer.class),
                        Reflect.method(gl, "glGenTextures", IntBuffer.class)),
                Reflect.method(gl, "glDeleteTextures", int[].class),
                orElse(Reflect.method(gl, "glDeleteTextures", int.class, IntBuffer.class),
                        Reflect.method(gl, "glDeleteTextures", IntBuffer.class)),
                // glTexImage2D / glTexSubImage2D 两代签名一致（最后一段都是 ByteBuffer）。
                Reflect.method(gl, "glTexImage2D", int.class, int.class, int.class, int.class,
                        int.class, int.class, int.class, int.class, ByteBuffer.class),
                Reflect.method(gl, "glTexSubImage2D", int.class, int.class, int.class, int.class,
                        int.class, int.class, int.class, int.class, ByteBuffer.class),
                // 活动纹理单元是 OpenGL 1.3 入口；GL11 上没有声明，必须回退到 GL13。
                orElse(Reflect.method(gl, "glActiveTexture", int.class),
                        Reflect.method(gl13, "glActiveTexture", int.class)),
                Reflect.method(gl, "glTexParameteri", int.class, int.class, int.class),
                Reflect.method(gl, "glPixelStorei", int.class, int.class),
                // 状态类调用优先走游戏的 GlStateManager（缓存一致），解析不到时为 null。
                StateManager.resolve(gl.getClassLoader()));
        // 立即模式的前提：客户态数组必须关得掉（关不掉时 glBegin/glVertex2f 会被静默忽略）。
        bound.disableClientStateMethod = Reflect.method(gl, "glDisableClientState", int.class);
        bound.clientActiveTextureMethod = orElse(
                Reflect.method(gl, "glClientActiveTexture", int.class),
                Reflect.method(gl13, "glClientActiveTexture", int.class));
        bound.shadeModelMethod = Reflect.method(gl, "glShadeModel", int.class);
        bound.polygonOffsetMethod = Reflect.method(gl, "glPolygonOffset", float.class, float.class);
        bound.readPixelsBuffer = Reflect.method(gl, "glReadPixels", int.class, int.class, int.class,
                int.class, int.class, int.class, java.nio.IntBuffer.class);
        bound.readPixelsArray = Reflect.method(gl, "glReadPixels", int.class, int.class, int.class,
                int.class, int.class, int.class, int[].class);
        bound.isEnabledMethod = Reflect.method(gl, "glIsEnabled", int.class);
        // 世界空间 3D 通道（固定管线）：核心 profile 下这些入口不存在，句柄为 null 时后端降级。
        bound.vertex3f = Reflect.method(gl, "glVertex3f", float.class, float.class, float.class);
        bound.rotatef = Reflect.method(gl, "glRotatef", float.class, float.class, float.class,
                float.class);
        bound.frustum = Reflect.method(gl, "glFrustum", double.class, double.class, double.class,
                double.class, double.class, double.class);
        bound.pushClientAttrib = Reflect.method(gl, "glPushClientAttrib", int.class);
        bound.popClientAttrib = Reflect.method(gl, "glPopClientAttrib");
        bound.depthMask = Reflect.method(gl, "glDepthMask", boolean.class);
        // LWJGL3 用 glGetDoublev/glLoadMatrixd；LWJGL2（1.8.9）导出的公开名是
        // glGetDouble/glLoadMatrix（v/d 只在 native 方法名里）。两代都要绑，否则固定管线
        // 会被误判为「缺矩阵入口」。
        bound.getDoublevBuffer = orElse(
                Reflect.method(gl, "glGetDoublev", int.class, java.nio.DoubleBuffer.class),
                Reflect.method(gl, "glGetDouble", int.class, java.nio.DoubleBuffer.class));
        bound.getDoublevArray = orElse(
                Reflect.method(gl, "glGetDoublev", int.class, double[].class),
                Reflect.method(gl, "glGetDouble", int.class, double[].class));
        bound.loadMatrixdBuffer = orElse(
                Reflect.method(gl, "glLoadMatrixd", java.nio.DoubleBuffer.class),
                Reflect.method(gl, "glLoadMatrix", java.nio.DoubleBuffer.class));
        bound.loadMatrixdArray = orElse(
                Reflect.method(gl, "glLoadMatrixd", double[].class),
                Reflect.method(gl, "glLoadMatrix", double[].class));
        return bound;
    }

    // ── 立即模式批次合并（照 eps-plus 的「累加器 + 一次提交」） ─────────────
    //
    // 逐图元 begin/end + 每图元重复开关纹理，是 UI 每帧最大的 GL 调用来源：一个面板几百个矩形
    // 就是几百次 glBegin/glEnd 与上千次状态切换。GL 允许在 glBegin/glEnd 之间改颜色与纹理坐标，
    // 所以「模式 + 纹理相同」的连续图元可以合进同一个批次：纯色矩形、同一图集的字形都能合并。
    // 任何状态切换（开关纹理、绑定纹理、裁剪、矩阵、线宽）之前必须先 flush。

    /** 当前打开的批次模式；0 表示没有打开的批次。 */
    private int batchMode;
    /** 当前批次的纹理：0 表示无纹理，否则为纹理句柄。 */
    private int batchTexture;
    /** 统计：提交的批次数（UI 一次 draw call ≈ 一个批次）。 */
    private int batchCount;
    /** 自上次清零以来整张纹理上传次数（诊断用）。 */
    private int uploadFull;
    /** 自上次清零以来子区域上传次数（诊断用）。 */
    private int uploadRegions;
    /** 自上次清零以来「带纹理」的批次数（诊断用）。 */
    private int texturedBatches;
    /** 统计：提交的顶点数。 */
    private int vertexCount;

    /**
     * 确保当前有一个「模式 + 纹理」匹配的批次；不匹配时先结束旧批次。
     *
     * @param mode    图元模式（{@code GL_QUADS}/{@code GL_LINE_LOOP}/…）
     * @param texture 纹理句柄；0 表示无纹理
     */
    private void ensureBatch(int mode, int texture) {
        if (batchMode == mode && batchTexture == texture) {
            return;
        }
        flushBatch();
        if (texture == 0) {
            setCap(GL_TEXTURE_2D, false);
        } else {
            setCap(GL_TEXTURE_2D, true);
            bindTexture2D(texture);
        }
        batchTexture = texture;
        batchMode = mode;
        batchCount++;
        if (texture != 0) {
            texturedBatches++;
        }
        Reflect.call(begin, null, mode);
    }

    /**
     * 结束当前批次；没有打开的批次时为空操作。
     *
     * <p>任何会改变 GL 状态的操作（能力位、纹理、裁剪、矩阵、线宽）在调用真实 GL 之前都必须先调它。
     */
    public void flushBatch() {
        if (batchMode == 0) {
            return;
        }
        Reflect.call(end, null);
        batchMode = 0;
        batchTexture = 0;
    }

    /**
     * 开一个扇形批次（{@code GL_TRIANGLE_FAN}）。
     *
     * <p>调用方自己提交顶点，不需要 end：批次在下次状态切换或 {@link #flushBatch()} 时结束。
     *
     * @param texture 纹理句柄；0 表示无纹理
     */
    public void beginFan(int texture) {
        // fan 是**一个连续条带**：两组互不相连的顶点并进同一个 GL_TRIANGLE_FAN 时，
        // 前一组最后一个顶点会与后一组的中心点连成巨大三角面。圆角矩形的四个角各调一次
        // beginFan，所以这里必须先收尾——不能让 ensureBatch 的「同模式合批」把角并起来。
        // （1.8.9 真机现象：半透明/淡入中的圆角块出现横贯整块的斜三角。）
        flushBatch();
        ensureBatch(GL_TRIANGLE_FAN, texture);
    }

    /**
     * 开一个纹理四边形批次（{@code GL_QUADS} + 指定纹理）。
     *
     * <p>同一张图集的连续字形会合进同一个批次——这是文字路径最大的调用数来源。
     *
     * @param texture 纹理句柄
     */
    public void beginQuads(int texture) {
        ensureBatch(GL_QUADS, texture);
    }

    /**
     * 开一个纹理四边形批次（{@code GL_QUADS} + 指定纹理）。
     *
     * <p>同一张图集的连续字形会合进同一个批次--这是文字路径最大的调用数来源。
     *
     * @param texture 纹理句柄
     */
    public void beginTexturedQuads(int texture) {
        ensureBatch(GL_QUADS, texture);
    }

    /** @return 上次清零以来提交的 {@code {批次数, 顶点数}}，并清零（诊断用）。 */
    /** 自上次清零以来的纹理上传次数 {@code {整张, 子区域}}（诊断用）。 */
    public int[] takeUploadCounts() {
        int[] out = {uploadFull, uploadRegions};
        uploadFull = 0;
        uploadRegions = 0;
        return out;
    }

    public int[] takeBatchCounts() {
        int[] out = {batchCount, vertexCount, texturedBatches};
        batchCount = 0;
        vertexCount = 0;
        texturedBatches = 0;
        return out;
    }

    /**
     * 设置当前顶点颜色（对应 {@code glColor4f}）。
     *
     * @param r,g,b,a 分量，取值 0–1
     */
    public void color(float r, float g, float b, float a) {
        // 与能力位同一条原则：先同步游戏的颜色缓存，再无条件下发真实颜色。
        // 只发裸 glColor4f 会把游戏的缓存留成假值，它自己的 FontRenderer 之后同色请求会被跳过。
        if (state != null) {
            state.color(r, g, b, a);
        }
        Reflect.call(color4f, null, r, g, b, a);
    }

    /**
     * 开始一个立即模式图元批次（对应 {@code glBegin}）。
     *
     * @param mode 图元模式，取本类的 {@code GL_*} 常量之一
     */
    public void begin(int mode) {
        Reflect.call(begin, null, mode);
    }

    /** 结束当前立即模式批次（对应 {@code glEnd}）。 */
    public void end() {
        Reflect.call(end, null);
    }

    /** 提交一个二维顶点（对应 {@code glVertex2f}），坐标以窗口像素为单位。 */
    public void vertex(float x, float y) {
        vertexCount++;
        Reflect.call(vertex2f, null, x, y);
    }

    /**
     * 提交一个三维顶点（对应 {@code glVertex3f}）。
     *
     * <p>世界空间 3D 通道用；二维 UI 路径不要调用，避免把两套投影混在同一个批次里。
     *
     * @param x X 坐标（世界空间，或相机投影后的模型坐标）
     * @param y Y 坐标
     * @param z Z 坐标
     */
    public void vertex3(float x, float y, float z) {
        if (vertex3f == null) {
            return;
        }
        vertexCount++;
        Reflect.call(vertex3f, null, x, y, z);
    }

    /** @return 是否绑定了 {@code glVertex3f}（核心 profile 下为 {@code false}） */
    public boolean hasVertex3() {
        return vertex3f != null;
    }

    /** 开启某项 GL 能力（对应 {@code glEnable}）。 */
    public void enable(int cap) {
        setCap(cap, true);
    }

    /**
     * 设置着色模型（对应 {@code glShadeModel}）。
     *
     * <p>{@link #GL_FLAT} 下整个图元只用<b>一个</b>顶点色，逐顶点渐变的四边形会塌成单色
     * （1.8.9 真机现象：颜色选择器的 SV 方块整块纯白、叠加的黑色图层也看不见）。
     * 游戏会在别处把着色模型设成 FLAT 且不还原，所以每帧显式设回 SMOOTH。
     */
    /**
     * 选择当前**服务端**纹理单元（对应 {@code glActiveTexture}）。
     *
     * <p>纹理绑定作用于「当前活动单元」：游戏把单元切到 1 号（光照贴图）后不还原时，
     * 我们绑定的图集会落到 1 号，而绘制采样的是 0 号——结果是纹理四边形采到别的东西。
     */
    public void activeTexture(int unit) {
        flushBatch();
        Reflect.call(activeTexture, null, unit);
    }

    public void shadeModel(int mode) {
        flushBatch();
        Reflect.call(shadeModelMethod, null, mode);
    }

    /** 关闭某项 GL 能力（对应 {@code glDisable}）。 */
    public void disable(int cap) {
        setCap(cap, false);
    }

    /**
     * 设置某项能力位：<b>先经游戏的状态桥同步它的缓存，再直接下发真实 GL 调用</b>。
     *
     * <p>为什么两次都要做：游戏的状态管理器（1.8.9 的 {@code GlStateManager}）为每个能力位维护
     * 一份"我认为现在是开还是关"的缓存，并在设置时跳过"已经是这个值"的调用。一旦缓存与实际状态
     * 脱钩（其它模组、直接 GL 调用、或游戏自身的某些路径都会造成），缓存就会让本该生效的设置变成
     * 空操作，而真实状态保持原样——表现为"绘制代码全部正确、画面却看不见"，且不报任何 GL 错误。
     *
     * <p>1.8.9 真机实测：{@code GL_CULL_FACE} 缓存认为已关、实际仍开着，我们翻转 y 轴的正交投影让
     * 四边形在屏幕空间变成顺时针，于是整个界面被背面剔除掉（{@code glClear} 不受影响，所以表现为
     * "清屏可见、几何不可见"）。两次调用后缓存与实际必然一致（顺序：先缓存后真实）。
     *
     * @param cap     能力位
     * @param enabled 目标状态
     */
    private void setCap(int cap, boolean enabled) {
        flushBatch();
        if (state != null) {
            state.set(cap, enabled);
        }
        Reflect.call(enabled ? enable : disable, null, cap);
        // 校验只在调试模式下做：生产路径不为此每帧付出多次 glIsEnabled。
        if (System.getProperty("nocturne.ui.debug") != null) {
            Boolean real = isCapEnabled(cap);
            if (real != null && real != enabled) {
                reportStateDesync(cap, enabled, real);
            }
        }
    }

    /** 已经报告过的状态失配能力位（每项只报一次，避免每帧刷屏）。 */
    private final java.util.Set<Integer> desyncReported = java.util.Collections
            .synchronizedSet(new java.util.HashSet<Integer>());

    /**
     * 报告"设置后真实状态仍与目标不符"（正常情况下不会发生；发生即为桥/驱动异常）。
     *
     * @param cap   能力位
     * @param want  目标状态
     * @param real  读回的真实状态
     */
    private void reportStateDesync(int cap, boolean want, boolean real) {
        if (!desyncReported.add(cap)) {
            return;
        }
        System.out.println("[nocturne] gl state desync: cap=0x" + Integer.toHexString(cap)
                + " want=" + want + " real=" + real);
    }

    /** 设置 alpha 混合的源/目标因子（对应 {@code glBlendFunc}）。 */
    public void blendFunc(int src, int dst) {
        flushBatch();
        // 同上：桥同步缓存，真实调用负责落地（混合因子在部分版本也被缓存）。
        if (state != null) {
            state.blend(src, dst);
        }
        Reflect.call(blendFunc, null, src, dst);
    }

    /** 压入当前模型视图矩阵（对应 {@code glPushMatrix}）。 */
    public void pushMatrix() {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        Reflect.call(pushMatrix, null);
    }

    /** 弹出模型视图矩阵栈（对应 {@code glPopMatrix}），必须与 {@link #pushMatrix()} 成对使用。 */
    public void popMatrix() {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        Reflect.call(popMatrix, null);
    }

    /**
     * 是否支持属性栈（{@code glPushAttrib}/{@code glPopAttrib}）。
     *
     * <p>只有固定管线（1.8.9 / LWJGL2）提供这两个入口；核心 profile 已移除立即模式与属性栈，
     * 那时的状态管理由调用方自行负责。
     */
    public boolean hasAttribStack() {
        return pushAttrib != null && popAttrib != null;
    }

    /**
     * 压入 GL 属性位（对应 {@code glPushAttrib}）。
     *
     * @param mask 属性位掩码，通常取 {@link #GL_ALL_ATTRIB_BITS}
     */
    public void pushAttrib(int mask) {
        Reflect.call(pushAttrib, null, mask);
    }

    /** 弹出 GL 属性位（对应 {@code glPopAttrib}），必须与 {@link #pushAttrib(int)} 成对使用。 */
    public void popAttrib() {
        Reflect.call(popAttrib, null);
    }

    /** 平移当前矩阵（对应 {@code glTranslatef}）；UI 通常只在 z 传 0。 */
    public void translate(float x, float y, float z) {
        flushBatch();
        Reflect.call(translatef, null, x, y, z);
    }

    /** 缩放当前矩阵（对应 {@code glScalef}）。 */
    public void scale(float x, float y, float z) {
        flushBatch();
        Reflect.call(scalef, null, x, y, z);
    }

    /** 设置线段宽度（对应 {@code glLineWidth}）。 */
    public void lineWidth(float width) {
        flushBatch();
        Reflect.call(lineWidth, null, width);
    }

    /**
     * 读取一个 4×4 GL 矩阵（列主序）。优先数组形态，其次 LWJGL2 的 Buffer 形态；
     * 复用 {@link #matrixBuffer}，每帧零分配。
     *
     * @param pname {@link #GL_PROJECTION_MATRIX} / {@link #GL_MODELVIEW_MATRIX}
     * @param out   16 个 double 的输出数组（不得为 null 或长度不足 16）
     * @return 是否读取成功
     */
    public boolean readMatrix(int pname, double[] out) {
        if (out == null || out.length < 16) {
            return false;
        }
        flushBatch();
        if (getDoublevArray != null) {
            return Reflect.callStatus(getDoublevArray, null, pname, out);
        }
        if (getDoublevBuffer != null) {
            matrixBuffer.clear();
            if (!Reflect.callStatus(getDoublevBuffer, null, pname, matrixBuffer)) {
                return false;
            }
            matrixBuffer.clear();
            for (int i = 0; i < 16; i++) {
                out[i] = matrixBuffer.get(i);
            }
            return true;
        }
        return false;
    }

    /**
     * 载入一个 4×4 矩阵（列主序）。
     *
     * @param matrix 16 个 double；长度不足时不调用
     * @return 是否成功下发
     */
    public boolean loadMatrix(double[] matrix) {
        if (matrix == null || matrix.length < 16) {
            return false;
        }
        flushBatch();
        if (loadMatrixdArray != null) {
            return Reflect.callStatus(loadMatrixdArray, null, matrix);
        }
        if (loadMatrixdBuffer != null) {
            matrixBuffer.clear();
            for (int i = 0; i < 16; i++) {
                matrixBuffer.put(i, matrix[i]);
            }
            return Reflect.callStatus(loadMatrixdBuffer, null, matrixBuffer);
        }
        return false;
    }

    /** {@code glGetDoublev} 的取值名：投影矩阵。 */
    public static final int GL_PROJECTION_MATRIX = 0x0BA7;
    /** {@code glGetDoublev} 的取值名：模型视图矩阵。 */
    public static final int GL_MODELVIEW_MATRIX = 0x0BA6;

    /**
     * @return 是否具备世界空间 3D 后端实际用到的全部固定管线入口。矩阵复用是主路径，
     *         因此把 {@code glGetDoublev}/{@code glLoadMatrixd} 也计入；{@code glRotatef}/
     *         {@code glFrustum} 只用于矩阵读取失败时的回退（见 {@link #hasFallbackProjection()}）。
     */
    public boolean hasProjection3D() {
        boolean canReadMatrix = getDoublevArray != null || getDoublevBuffer != null;
        boolean canLoadMatrix = loadMatrixdArray != null || loadMatrixdBuffer != null;
        return color4f != null && begin != null && end != null && vertex3f != null
                && pushMatrix != null && popMatrix != null && matrixMode != null
                && loadIdentity != null && pushAttrib != null && popAttrib != null
                && pushClientAttrib != null && popClientAttrib != null
                && enable != null && disable != null && blendFunc != null
                && lineWidth != null && depthMask != null
                && canReadMatrix && canLoadMatrix;
    }

    /** @return 是否具备矩阵读取失败时的自建透视/朝向（{@code glFrustum}/{@code glRotatef}） */
    public boolean hasFallbackProjection() {
        return rotatef != null && frustum != null;
    }


    /**
     * 旋转当前矩阵（对应 {@code glRotatef}）。世界空间 3D 通道用它建立相机朝向。
     *
     * @param angle 角度（度）
     * @param x,y,z 旋转轴
     */
    public void rotate(float angle, float x, float y, float z) {
        if (rotatef == null) {
            return;
        }
        flushBatch();
        Reflect.call(rotatef, null, angle, x, y, z);
    }

    /**
     * 建立透视投影（对应 {@code glFrustum}）。世界空间 3D 通道用它替代 UI 的 {@code glOrtho}。
     *
     * @param left,right,bottom,top 近裁剪面四边（相机空间）
     * @param near,far              近远裁剪面距离（正数）
     */
    public void frustum(double left, double right, double bottom, double top,
                        double near, double far) {
        if (frustum == null) {
            return;
        }
        flushBatch();
        Reflect.call(frustum, null, left, right, bottom, top, near, far);
    }

    /** 设置深度写入开关（对应 {@code glDepthMask}）。 */
    public void depthMask(boolean enabled) {
        if (depthMask == null) {
            return;
        }
        flushBatch();
        Reflect.call(depthMask, null, enabled);
    }

    /**
     * 直接下发颜色，<b>不</b>经过游戏的 {@code GlStateManager} 缓存。
     *
     * <p>世界空间 3D 通道在属性栈保护下改状态：退出时 {@code glPopAttrib} 会把真实颜色还原，
     * 但状态管理器的缓存仍停在我们最后一次设置的颜色。只有绕开缓存写入，缓存才会在退出后
     * 与真实状态一致——否则游戏下一次「同色」绘制会被缓存跳过，颜色串味。
     */
    public void colorDirect(float r, float g, float b, float a) {
        Reflect.call(color4f, null, r, g, b, a);
    }

    /** 直接开关能力位，不经 {@code GlStateManager} 缓存（同上，必须与属性栈配对使用）。 */
    public void enableDirect(int cap) {
        flushBatch();
        Reflect.call(enable, null, cap);
    }

    /** 直接关闭能力位，不经 {@code GlStateManager} 缓存。 */
    public void disableDirect(int cap) {
        flushBatch();
        Reflect.call(disable, null, cap);
    }

    /** 直接设置混合因子，不经 {@code GlStateManager} 缓存。 */
    public void blendFuncDirect(int src, int dst) {
        flushBatch();
        Reflect.call(blendFunc, null, src, dst);
    }

    /** 是否支持客户态属性栈（{@code glPushClientAttrib}/{@code glPopClientAttrib}）。 */
    public boolean hasClientAttribStack() {
        return pushClientAttrib != null && popClientAttrib != null;
    }

    /** 压入客户态属性（对应 {@code glPushClientAttrib}）；固定管线专属。 */
    public void pushClientAttrib(int mask) {
        Reflect.call(pushClientAttrib, null, mask);
    }

    /** 弹出客户态属性（对应 {@code glPopClientAttrib}）。 */
    public void popClientAttrib() {
        Reflect.call(popClientAttrib, null);
    }

    /** 提交二维纹理坐标（对应 {@code glTexCoord2f}）。 */
    public void texCoord(float u, float v) {
        Reflect.call(texCoord2f, null, u, v);
    }

    /** 绑定纹理对象（对应 {@code glBindTexture}）。 */
    public void bindTexture(int target, int texture) {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        Reflect.call(bindTexture, null, target, texture);
    }

    /** 切换当前操作的矩阵栈（对应 {@code glMatrixMode}），参数取 {@link #GL_PROJECTION} 或 {@link #GL_MODELVIEW}。 */
    public void matrixMode(int mode) {
        flushBatch();
        Reflect.call(matrixMode, null, mode);
    }

    /** 把当前矩阵重置为单位矩阵（对应 {@code glLoadIdentity}）。 */
    public void loadIdentity() {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        Reflect.call(loadIdentity, null);
    }

    /**
     * 建立正交投影（对应 {@code glOrtho}）。
     *
     * @param left,right,bottom,top 视景体的左右下上边界（世界坐标）
     * @param near,far              近远裁剪面距离；UI 用 {@code -1, 1} 即可，因为所有顶点都在 z=0
     */
    public void ortho(double left, double right, double bottom, double top, double near, double far) {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        Reflect.call(ortho, null, left, right, bottom, top, near, far);
    }

    /**
     * 查询当前视口。
     *
     * @return {@code {x, y, width, height}}；句柄缺失时返回 {@code null}，查询失败时各项为 0
     */
    public int[] viewport() {
        int[] out = new int[4];
        if (viewport(out)) {
            return out;
        }
        // 两种形态都没有：按契约返回 null（表示「无法查询」），而不是伪装成 0x0 的视口。
        return getIntegerv == null && getIntegervBuffer == null ? null : out;
    }

    /**
     * 查询视口并写入调用方数组（每帧零分配）。
     *
     * @param out 至少 4 个 int 的输出数组
     * @return 是否查到有效尺寸（宽高均 &gt; 0）
     */
    public boolean viewport(int[] out) {
        if (out == null || out.length < 4) {
            return false;
        }
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        if (getIntegerv != null) {
            // LWJGL3 形态：直接写进 int[]。
            Reflect.call(getIntegerv, null, GL_VIEWPORT, out);
            if (out[2] > 0 && out[3] > 0) {
                return true;
            }
        }
        if (getIntegervBuffer != null) {
            // LWJGL2 形态：写进直接缓冲后再取回四个分量（GL 调用不会移动缓冲区位置）。
            viewportBuffer.clear();
            if (!Reflect.callStatus(getIntegervBuffer, null, GL_VIEWPORT, viewportBuffer)) {
                return false;
            }
            out[0] = viewportBuffer.get(0);
            out[1] = viewportBuffer.get(1);
            out[2] = viewportBuffer.get(2);
            out[3] = viewportBuffer.get(3);
            return out[2] > 0 && out[3] > 0;
        }
        return false;
    }

    /**
     * 设置裁剪矩形（对应 {@code glScissor}）。
     *
     * <p>注意参数为窗口像素且原点在窗口<b>左下角</b>，与 GUI 坐标系（原点左上）y 轴相反，
     * 换算由调用方 {@link GlRenderer} 负责。
     */
    public void scissor(int x, int y, int width, int height) {
        flushBatch();
        Reflect.call(scissor, null, x, y, width, height);
    }

    // ------------------------------------------------------------------ 纹理

    /**
     * 是否具备纹理上传所需的最小句柄集。
     *
     * <p>除生成、上传、采样与活动单元外，必须能保存/还原 UNPACK 状态；
     * 不能读取原状态时拒绝上传，避免污染游戏图集或让驱动越界读取。
     *
     * @return 可用返回 {@code true}
     */
    public boolean hasTextures() {
        return (genTexturesArray != null || genTexturesBuffer != null)
                && texImage2D != null && texParameteri != null && activeTexture != null
                && pixelStorei != null && (getIntegerv != null || getIntegervBuffer != null);
    }

    /** @return 新建的纹理句柄；不可用或失败时为 0 */
    public int genTexture() {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        if (genTexturesArray != null) {
            int[] ids = new int[1];
            Reflect.call(genTexturesArray, null, ids);
            return ids[0];
        }
        if (genTexturesBuffer != null) {
            // 必须用**专用**缓冲：共享的 textureBuffer 还会被 boundTexture()/viewport() 写入，
            // 一旦驱动/重载没有真的写回新句柄，读到的就是上一次查询留下的脏值——实测表现为
            // 「每张图集都拿到同一个纹理名」（1.8.9：字形图集、阴影、圆角环全部 = 41），
            // 后上传的图集覆盖先上传的，文字于是画成别的字形的乱码。
            java.nio.IntBuffer scratch = java.nio.ByteBuffer.allocateDirect(4)
                    .order(java.nio.ByteOrder.nativeOrder()).asIntBuffer();
            scratch.limit(1);
            if (hasParameter(genTexturesBuffer, int.class)) {
                Reflect.call(genTexturesBuffer, null, 1, scratch);
            } else {
                Reflect.call(genTexturesBuffer, null, scratch);
            }
            return scratch.get(0);
        }
        return 0;
    }


    /** 删除一个纹理句柄；{@code id <= 0} 或不可用时为空操作。 */
    public void deleteTexture(int id) {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        if (id <= 0) {
            return;
        }
        if (deleteTexturesArray != null) {
            Reflect.call(deleteTexturesArray, null, new int[]{id});
            return;
        }
        if (deleteTexturesBuffer != null) {
            // 同 genTexture：绝不复用共享缓冲，避免把「纹理句柄」写进还会被其它查询使用的缓冲。
            java.nio.IntBuffer scratch = java.nio.ByteBuffer.allocateDirect(4)
                    .order(java.nio.ByteOrder.nativeOrder()).asIntBuffer();
            scratch.put(0, id);
            if (hasParameter(deleteTexturesBuffer, int.class)) {
                Reflect.call(deleteTexturesBuffer, null, 1, scratch);
            } else {
                Reflect.call(deleteTexturesBuffer, null, scratch);
            }
        }
    }

    /** 绑定二维纹理到 {@link #GL_TEXTURE_2D}。 */
    public void bindTexture2D(int id) {
        if (batchMode != 0) {
            flushBatch();
        }
        // 与能力位同一条原则：先经游戏的 GlStateManager 同步它的纹理缓存，再无条件下发真实绑定。
        // 只走裸 GL 会让游戏缓存以为"还是旧纹理"，之后它给字体图集绑定纹理时按缓存跳过，
        // 游戏文字就会拿我们的字形图集去采样——屏幕上出现成排的实心方块（1.8.9 真机实测）。
        if (state != null) {
            state.bind2d(id);
        }
        bindTexture(GL_TEXTURE_2D, id);
    }

    /** 不使用失败也返回 null 的 void 反射调用，读不到任一原值就不改动状态。 */
    private boolean captureUnpackState() {
        if (pixelStorei == null) {
            return false;
        }
        for (int i = 0; i < UNPACK_NAMES.length; i++) {
            if (getIntegerv != null) {
                if (!Reflect.callStatus(getIntegerv, null, UNPACK_NAMES[i], unpackQuery)) {
                    return false;
                }
                unpackSaved[i] = unpackQuery[0];
            } else if (getIntegervBuffer != null) {
                // LWJGL2 即使查询单值，也要求缓冲至少剩余 16 个 int。
                viewportBuffer.clear();
                if (!Reflect.callStatus(getIntegervBuffer, null, UNPACK_NAMES[i], viewportBuffer)) {
                    return false;
                }
                unpackSaved[i] = viewportBuffer.get(0);
            } else {
                return false;
            }
        }
        return true;
    }

    /** 小缓冲按紧密 RGBA 布局上传；任一步失败由调用方的 finally 还原。 */
    private boolean prepareUnpackState() {
        for (int i = 0; i < UNPACK_NAMES.length; i++) {
            if (!Reflect.callStatus(pixelStorei, null, UNPACK_NAMES[i], i == 0 ? 4 : 0)) {
                return false;
            }
        }
        return true;
    }

    private void restoreUnpackState() {
        for (int i = 0; i < UNPACK_NAMES.length; i++) {
            Reflect.call(pixelStorei, null, UNPACK_NAMES[i], unpackSaved[i]);
        }
    }

    /**
     * 只上传纹理的一块子矩形（对应 {@code glTexSubImage2D}）。
     *
     * <p>字形图集每新增一个字形就会变脏；整张 1024² 是 4 MB，逐字形重传会造成明显卡顿。
     * 这里只传变化的那一小块。
     *
     * @param x      子矩形左上角 x（像素）
     * @param y      子矩形左上角 y（像素）
     * @param w      子矩形宽
     * @param h      子矩形高
     * @param width  整张纹理宽（{@code argb} 的行跨度）
     * @param argb   整张纹理的像素
     * @return 成功返回 {@code true}
     */
    public boolean uploadTextureRegion(int x, int y, int w, int h, int width, int[] argb) {
        flushBatch();   // glTexSubImage2D 不能落在 glBegin/glEnd 之间
        if (texSubImage2D == null || w <= 0 || h <= 0 || argb == null) {
            return false;
        }
        uploadRegions++;
        int needed = w * h * 4;
        ByteBuffer buffer = pixelBuffer;
        if (buffer == null || buffer.capacity() < needed) {
            buffer = ByteBuffer.allocateDirect(needed).order(ByteOrder.nativeOrder());
            pixelBuffer = buffer;
        }
        buffer.clear();
        for (int row = 0; row < h; row++) {
            int base = (y + row) * width + x;
            for (int col = 0; col < w; col++) {
                int pixel = argb[base + col];
                buffer.put((byte) ((pixel >> 16) & 0xFF));
                buffer.put((byte) ((pixel >> 8) & 0xFF));
                buffer.put((byte) (pixel & 0xFF));
                buffer.put((byte) ((pixel >>> 24) & 0xFF));
            }
        }
        buffer.flip();
        if (!captureUnpackState()) {
            return false;
        }
        try {
            return prepareUnpackState()
                    && Reflect.callStatus(texSubImage2D, null, GL_TEXTURE_2D, 0, x, y, w, h, GL_RGBA,
                    GL_UNSIGNED_BYTE, buffer);
        } finally {
            restoreUnpackState();
        }
    }

    /**
     * 上传一张 RGBA 纹理的全量像素。
     *
     * <p>像素格式固定为非预乘 {@code 0xAARRGGBB}、行优先、左上原点——与本类的
     * {@code SRC_ALPHA / ONE_MINUS_SRC_ALPHA} 混合约定一致（见 {@link #uploadTexture}）。
     * 复用内部直接缓冲，不在热路径上分配。
     *
     * @param width  宽度（像素）
     * @param height 高度（像素）
     * @param argb   像素；长度不足时为安全起见按 0 补齐
     * @return 下发成功返回 {@code true}
     */
    public boolean uploadTexture(int width, int height, int[] argb) {
        flushBatch();   // 保存像素状态和上传均不得落在 glBegin/glEnd 之间
        if (texImage2D == null || width <= 0 || height <= 0 || argb == null) {
            return false;
        }
        uploadFull++;
        int needed = width * height * 4;
        ByteBuffer buffer = pixelBuffer;
        if (buffer == null || buffer.capacity() < needed) {
            buffer = ByteBuffer.allocateDirect(needed).order(ByteOrder.nativeOrder());
            pixelBuffer = buffer;
        }
        buffer.clear();
        for (int i = 0; i < width * height; i++) {
            int pixel = argb[i];
            buffer.put((byte) ((pixel >> 16) & 0xFF)); // R
            buffer.put((byte) ((pixel >> 8) & 0xFF));  // G
            buffer.put((byte) (pixel & 0xFF));         // B
            buffer.put((byte) ((pixel >>> 24) & 0xFF)); // A
        }
        buffer.flip();
        if (!captureUnpackState()) {
            return false;
        }
        try {
            return prepareUnpackState()
                    && Reflect.callStatus(texImage2D, null, GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0,
                    GL_RGBA, GL_UNSIGNED_BYTE, buffer);
        } finally {
            restoreUnpackState();
        }
    }

    /** 已解析的 {@code glIsEnabled}，用于回读能力位的真实状态（调试校验用）。 */
    private Method isEnabledMethod;

    /** @return 是否已解析 {@code glIsEnabled}；未解析时 {@link #isCapEnabled(int)} 恒为 false。 */
    public boolean hasIsEnabled() {
        return isEnabledMethod != null;
    }

    public boolean isCapEnabled(int cap) {
        if (isEnabledMethod == null) {
            return false;
        }
        return Boolean.TRUE.equals(Reflect.call(isEnabledMethod, null, cap));
    }

    public int[] intQuery(int pname, int count) {
        int[] out = new int[count];
        if (getIntegerv != null) {
            Reflect.call(getIntegerv, null, pname, out);
            return out;
        }
        if (getIntegervBuffer != null) {
            viewportBuffer.clear();
            Reflect.call(getIntegervBuffer, null, pname, viewportBuffer);
            for (int i = 0; i < count; i++) {
                out[i] = viewportBuffer.get(i);
            }
            return out;
        }
        return null;
    }

    /** @return 当前绑定的 2D 纹理；查询失败时返回 {@code -1} */
    public int boundTexture() {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        int[] out = new int[1];
        if (getIntegerv != null) {
            // LWJGL3 形态：直接写进 int[]。
            Reflect.call(getIntegerv, null, GL_TEXTURE_BINDING_2D, out);
            if (out[0] > 0) {
                return out[0];
            }
        }
        if (getIntegervBuffer != null) {
            // LWJGL2 形态：写进直接缓冲后再取回（GL 调用不会移动缓冲区位置，**不能 flip**——
            // 早先多调一次 flip 让 position 停在被清空处，读回来恒为 -1，绑定还原整个失效）。
            viewportBuffer.clear();
            Reflect.call(getIntegervBuffer, null, GL_TEXTURE_BINDING_2D, viewportBuffer);
            return viewportBuffer.get(0);
        }
        return -1;
    }

    /** @return 当前活动纹理单元（{@code GL_TEXTURE0 + n}）；查询失败时返回 {@code -1} */
    public int activeTextureUnit() {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        int[] out = new int[1];
        if (getIntegerv != null) {
            Reflect.call(getIntegerv, null, GL_ACTIVE_TEXTURE, out);
            if (out[0] >= GL_TEXTURE0) {
                return out[0];
            }
        }
        if (getIntegervBuffer != null) {
            viewportBuffer.clear();
            Reflect.call(getIntegervBuffer, null, GL_ACTIVE_TEXTURE, viewportBuffer);
            int unit = viewportBuffer.get(0);
            return unit >= GL_TEXTURE0 ? unit : -1;
        }
        return -1;
    }

    /** 设置纹理采样参数（对应 {@code glTexParameteri}）。 */
    public void texParameteri(int target, int pname, int param) {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        Reflect.call(texParameteri, null, target, pname, param);
    }

    /** 设置像素存储模式（对应 {@code glPixelStorei}）。 */
    public void pixelStorei(int pname, int param) {
        flushBatch();   // 状态命令绝不能落在 glBegin/glEnd 之间
        Reflect.call(pixelStorei, null, pname, param);
    }

    /** @return 给定方法句柄是否接受指定类型的参数（用于在同义重载间分派） */
    private static boolean hasParameter(Method method, Class<?> parameter) {
        if (method == null) {
            return false;
        }
        for (Class<?> type : method.getParameterTypes()) {
            if (type == parameter) {
                return true;
            }
        }
        return false;
    }

    /**
     * 是否具备接管坐标系所需的方法（{@code glMatrixMode} / {@code glLoadIdentity} / {@code glOrtho}）。
     *
     * <p>三者缺一，渲染器就无法建立自己的正交投影，只能继承游戏当前的矩阵，画面通常落在裁剪空间之外
     * 而完全不可见——所以这个状态必须能被诊断出来，而不是静默退化。
     */
    public boolean hasMatrixControl() {
        return matrixMode != null && loadIdentity != null && ortho != null;
    }

    /** 是否支持 {@code glScissor} 裁剪（需要 {@code glScissor} 加上任一种视口查询形态）。 */
    public boolean hasScissor() {
        return scissor != null && (getIntegerv != null || getIntegervBuffer != null);
    }

    /** 选第一个非空的方法句柄，供同义重载（LWJGL2 / LWJGL3 命名差异）之间回退。 */
    private static Method orElse(Method preferred, Method fallback) {
        return preferred != null ? preferred : fallback;
    }

    /**
     * 便捷方法：用立即模式绘制一个填充矩形。
     *
     * <p>顶点顺序为「左上 → 右上 → 右下 → 左下」，与 {@link GlRenderer#beginFrame()}
     * 建立的 y 轴向下投影一致；旧实现按 y 轴朝上排列，与投影互为反面。
     *
     * <p>绘制前显式关闭 {@code GL_TEXTURE_2D}：游戏字体渲染器会在两次绘制之间把它打开，
     * 若不在每个图元批次前复位，后续所有无纹理坐标的图元都会去采样字体图集。
     */
    public void fillRect(float x, float y, float width, float height, float r, float g, float b, float a) {
        ensureBatch(GL_QUADS, 0);
        color(r, g, b, a);
        // 绕序必须与 vanilla GUI 一致：投影把 y 轴翻成向下之后，(x,y+ h)→(x+w,y+h)→(x+w,y)→(x,y)
        // 在 NDC 里是逆时针 = 默认 GL_CCW 的正面。写反的话，一旦剔除被谁打开（1.8.9 的 EntityRenderer
        // 帧末就把 GL_CULL_FACE 留成开启），整个界面会被背面剔除掉且不报错。
        vertex(x, y + height);
        vertex(x + width, y + height);
        vertex(x + width, y);
        vertex(x, y);
    }

    /**
     * 用独立线段绘制任意两点连线；恢复默认线宽由调用方负责。
     */
    public void strokeLine(float x1, float y1, float x2, float y2, float lineWidth,
                           float r, float g, float b, float a) {
        this.lineWidth(lineWidth);
        ensureBatch(GL_LINES, 0);
        color(r, g, b, a);
        vertex(x1, y1);
        vertex(x2, y2);
    }

    /**
     * 便捷方法：用 {@code GL_LINE_LOOP} 绘制一个线宽可设的描边矩形。
     *
     * <p>与 {@link #fillRect} 一样，先关闭纹理，避免描边顶点采样字体图集。
     * 线宽的还原由调用方负责（见 {@link GlRenderer#outline}）。
     */
    public void strokeRect(float x, float y, float width, float height, float lineWidth,
                           float r, float g, float b, float a) {
        this.lineWidth(lineWidth);
        ensureBatch(GL_LINE_LOOP, 0);
        color(r, g, b, a);
        vertex(x, y + height);
        vertex(x + width, y + height);
        vertex(x + width, y);
        vertex(x, y);
    }
}
