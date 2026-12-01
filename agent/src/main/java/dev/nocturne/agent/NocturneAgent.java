package dev.nocturne.agent;

import dev.nocturne.agent.transform.EmbeddedAsmLoader;
import dev.nocturne.client.NocturneClient;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Java 代理（agent）的入口点。
 *
 * <p>本类通过 MANIFEST 的 {@code Premain-Class}/{@code Agent-Class} 被 JVM 调用，负责拉起整个
 * Nocturne 客户端并安装渲染帧钩子；它是 agent 模块与运行时之间唯一的引导入口。
 *
 * <p>{@code premain} 在 jar 以 {@code -javaagent} 方式随 JVM 启动（或由 attach 加载）时执行；
 * {@code agentmain} 在 jar 被附加到已在运行的 JVM 时执行。两者都把实际工作转交到独立线程上调用
 * {@link NocturneClient}：若在此直接做初始化，会阻塞我们正试图插桩的那个 JVM 的类加载。
 */
public final class NocturneAgent {

    /**
     * 右 Shift 的规范键码（跨模块契约 K1-b）。
     *
     * <p>取值在 AWT 数值区之外：AWT 没有右 Shift 常量，历史实现借用了 LWJGL2 的 54，
     * 而 54 正是 {@code VK_6}——于是按数字 6 会开关界面。现在用 {@code 0x1F01} 作哨兵，
     * 与 {@code dev.nocturne.client.input.KeyMap#VK_RIGHT_SHIFT} 保持一致；
     * 到 LWJGL2/GLFW/SDL 键码的翻译由 KeyMap 完成。
     */
    public static final int VK_RIGHT_SHIFT = 0x1F01;

    /**
     * 是否已经启动过一次。
     *
     * <p>{@code premain} 与 {@code agentmain} 可能在同一个 JVM 里先后触发（{@code -javaagent}
     * 启动 + 之后再次 attach），重复执行会注册两套转换器，使 {@code onFrame()} 每帧被驱动两次、
     * 开关按键互相抵消。这里用 CAS 保证只装一次（M-89）。
     */
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);

    /** 只打印第一条 redefine 失败堆栈：根因不明时它比 132 行同样的消息有用。 */
    private static final AtomicBoolean REDEFINE_STACK_TRACED = new AtomicBoolean(false);

    /**
     * GUI 开关按键。
     *
     * <p>由 agent 参数 {@code guiKey=<键码>} 覆盖（注入器把用户录制的按键写进这里），缺省为右 Shift。
     * 声明为 volatile：写入发生在 {@code premain}/{@code agentmain} 的调用线程，读取发生在渲染线程。
     */
    private static volatile int guiToggleKey = VK_RIGHT_SHIFT;

    /**
     * 是否在叠加层装好后**直接打开界面**（agent 参数 {@code openGui=true}）。
     *
     * <p>存在的理由是真机验收：1.8.9 的 LWJGL2 走 DirectInput，合成按键（SendInput/PostMessage）
     * 到不了游戏，自动化验收永远卡在"按一下开关键"这一步上。带上这个选项注入后，界面立刻可见，
     * 文字/布局/与其它客户端的冲突都能直接看到——不需要人手按一下，也不需要录像回看。
     */
    private static volatile boolean openGuiOnInstall;

    /**
     * 目标 Minecraft 版本族（如 {@code 1.8.9}），由注入器的 {@code mcVersion=} 选项传入。
     *
     * <p>运行时据此选择映射表 {@code /mappings-<版本族>.json}，**不做版本探测**。选项格式与注入侧
     * {@code dev.nocturne.core.attach.AgentOptions} 的组装保持一致（agent 看不到 core 模块，
     * 只能本地解析这两个键）。
     */
    private static volatile String mcVersion = "unknown";


    private NocturneAgent() {
        // 纯静态工具类，禁止实例化
    }

    /**
     * 启动期代理入口（仅由 {@code -javaagent} 启动参数触发；attach 走 {@link #agentmain}）。
     *
     * @param agentArgs 代理参数字符串（{@code -javaagent:...=args} 中 {@code =} 之后的部分），可能为 null
     * @param instrumentation JVM 注入的插桩句柄，用于类转换与重转换
     */
    /**
     * Fabric mod 形态的启动入口（无 {@link Instrumentation}）。
     *
     * <p>mod 形态下不靠字节码改写注入钩子：{@code fabric.mod.json} 的 {@code mixins} 字段
     * 让 fabric loader 在初始化阶段把 {@code nocturne.mixins.json} 交给 Mixin，
     * {@code ScreenRenderMixin} 因此能在 {@code Screen} 首次定义时织入
     * {@code GuiDrawHook.onScreenDraw}。
     *
     * <p>版本由 Fabric loader 的 Minecraft 元数据传入，不通过游戏类推断。
     */
    public static void startAsMod(String version) {
        String selectedVersion = parseVersion("mcVersion=" + version);
        if ("unknown".equals(selectedVersion)) {
            throw new IllegalArgumentException("Unsupported Minecraft version: " + version);
        }
        if (!STARTED.compareAndSet(false, true)) {
            return;
        }
        mcVersion = selectedVersion;
        log("agent loaded via fabric mod; mcVersion=" + mcVersion);
        // mod 形态没有 agent 参数通道，用系统属性提供同样的验收开关。
        String openGui = System.getProperty("nocturne.openGui");
        if (openGui != null && !"false".equalsIgnoreCase(openGui) && !"0".equals(openGui)) {
            openGuiOnInstall = true;
        }
        try {
            // mod 形态下游戏类加载器就是本类的加载器。
            cachedGameLoader = NocturneAgent.class.getClassLoader();
            // 没有 Instrumentation 时不能追加 bootstrap 搜索路径；把资源桥加入 Knot 的父级
            // URL 加载器，让 Mixin、InputBlock 与客户端始终解析到同一份类。
            if (!installModBridge(cachedGameLoader)) {
                throw new IllegalStateException("Fabric mod bridge unavailable");
            }
            selectMapping();
            // mod 形态没有 installGuiDrawHook 这条带 Instrumentation 的路径，
            // 但 Mixin 织入的 GuiDrawHook 仍需要候选名做 hasScreen 去重。
            publishGuiProbe();
            NocturneClient.boot(null);
            installGameplaySinkBridge(null);
            installOverlay(null);
        } catch (Throwable error) {
            STARTED.set(false);
            log("mod initialisation failed: " + error);
            if (error instanceof Error) {
                throw (Error) error;
            }
            // 交给 NocturneModEntry 终止 mod 加载：println 后正常返回会让 Fabric 以为成功，
            // 随后首次按键才在已织入的 Mixin 调用里炸 NoClassDefFoundError。
            throw new IllegalStateException("Nocturne mod initialisation failed", error);
        }
    }

    public static void premain(String agentArgs, Instrumentation instrumentation) {
        start("premain", agentArgs, instrumentation);
    }

    /**
     * 运行期附加代理入口（jar 被 attach 到已启动的 JVM 时由 JVM 调用）。
     *
     * @param agentArgs 代理参数字符串，可能为 null
     * @param instrumentation JVM 注入的插桩句柄
     */
    public static void agentmain(String agentArgs, Instrumentation instrumentation) {
        start("agentmain", agentArgs, instrumentation);
    }

    /**
     * 两个入口共用的启动流程：打印加载来源，并在守护线程 {@code nocturne-init} 上执行
     * 客户端引导、安装帧钩子与叠加层。
     *
     * <p>之所以另起线程而非在调用线程上直接执行：{@code premain}/{@code agentmain} 由 JVM 在类
     * 加载/附加的关键路径上回调，在此阻塞会拖死待插桩 JVM 的类加载；守护线程则不会阻止 JVM 退出。
     *
     * @param via 触发来源标识（{@code "premain"} 或 {@code "agentmain"}），仅用于日志
     * @param agentArgs 代理参数，用于日志
     * @param instrumentation 插桩句柄，透传给各安装步骤
     */
    private static void start(String via, final String agentArgs, final Instrumentation instrumentation) {
        // 参数解析必须在幂等 CAS **之前**：否则后触发的入口（例如先用 CLI --pid= 注入、再用 GUI
        // 带正确 mcVersion/guiKey 注入同一进程）携带的选项会被 early-return 丢弃。M-89 的幂等
        // 保护的是「安装一次」，不是「配置一次」；配置允许后到者补齐缺失项。
        final int newGuiKey = parseToggleKey(agentArgs);
        final boolean newOpenGui = parseOpenGui(agentArgs);
        final String newMcVersion = parseVersion(agentArgs);
        log("agent loaded via " + via
                + (agentArgs == null || agentArgs.isEmpty() ? "" : " args=[" + agentArgs + "]"));
        if (!STARTED.compareAndSet(false, true)) {
            // 已装过：仅当旧值为默认且新入口带来了可用新值时才升级（覆盖默认键 / unknown 版本）。
            boolean upgraded = false;
            if (guiToggleKey == VK_RIGHT_SHIFT && newGuiKey != VK_RIGHT_SHIFT) {
                guiToggleKey = newGuiKey;
                upgraded = true;
            }
            if ("unknown".equals(mcVersion) && !"unknown".equals(newMcVersion)) {
                mcVersion = newMcVersion;
                selectMapping();   // 用新版本重选映射（selectMapping 内部已记住）
                upgraded = true;
            }
            if (newOpenGui) {
                if (!openGuiOnInstall) {
                    openGuiOnInstall = true;
                    upgraded = true;
                }
                // 即使首次选项已经是 openGui=true，也必须补发：安装时若正处
                // LevelLoadingScreen/TitleScreen，原生界面规则会把刚打开的面板关掉；
                // 世界加载完成后的第二次 attach 是唯一的自动重开入口。
                OverlayBootstrap.openNow();
            }
            if (upgraded) {
                log("agent options upgraded by " + via + ": guiKey=" + guiToggleKey
                        + ", mcVersion=" + mcVersion);
            } else {
                log("agent already started; ignoring duplicate entry via " + via);
            }
            return;
        }
        guiToggleKey = newGuiKey;
        openGuiOnInstall = newOpenGui;
        mcVersion = newMcVersion;
        log("agent options: guiKey=" + guiToggleKey + ", mcVersion=" + mcVersion);

        // 在注册任何转换器之前打开首帧存活日志：钩子一旦被重新转换激活，游戏主线程可能立刻
        // 执行到补丁点。若此时 TRACE 仍为 false，那唯一一次「frame hook is live」就被白白吞掉
        // （M-82）。放在这里可把该竞态窗口压到零。
        // 帧钩子注入的调用由**游戏的类加载器**解析，它看不到 agent jar：不先把最小类集推到
        // bootstrap 层，钩子一触发就是 NoClassDefFoundError 崩游戏（26.3 实测如此）。
        activeInstrumentation = instrumentation;
        if (!installBootstrapBridge(instrumentation)) {
            // fail-closed：没有 bootstrap 桥，注册转换器等于把必然 NoClassDefFoundError 的调用
            // 织进游戏。撤回 STARTED 让下一次（修好环境后）注入仍能重试，本次就此停手。
            STARTED.set(false);
            log("bootstrap bridge unavailable; aborting startup without registering any"
                    + " transformer (fix the cause, restart the game, re-attach)");
            return;
        }
        // Fabric 的隔离加载器会**拦截**来自未"暴露" jar 的类加载请求（直接抛 NoClassDefFoundError，
        // 而不是委托父加载器），因此还要把 agent jar 交给它——否则帧钩子一触发就崩游戏。
        // 具体暴露放在 init 线程 selectMapping() 之后：agentmain 若在这里用恒等映射找主类，
        // Fabric intermediary 名下会误判“游戏加载器未找到”而永不暴露。

        dev.nocturne.client.runtime.NocturneRuntime.trace(true);

        Thread init = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // 映射表先选再 boot：下游（boot 内部、叠加层、游戏桥、模块）不应拿到
                    // 兜底的恒等映射再被永久缓存（M-84 注释原意）。
                    selectMapping();
                    // 暴露依赖映射候选定位游戏主类，必须在 selectMapping 之后；
                    // premain 若此时加载器尚未建立，awaitGameLoader 还会再试一次。
                    exposeAgentJarToGameLoader(instrumentation);
                    // premain 阶段游戏类加载器尚未建立，而帧钩子与绘制钩子注入的调用都由**游戏的**
                    // 类加载器解析（它看不到 agent jar）。不等它就注册钩子，钩子一触发就是
                    // NoClassDefFoundError 崩游戏（实测 FrameDispatcher 加载失败）。
                    if ("premain".equals(via)) {
                        // 绘制回调必须在 Hud/Screen 首次定义前就挂上；等 awaitGameLoader 返回时
                        // 26.3 Fabric 早已加载这两个类，redefine 又会因 Mixin 追加接口而失败。
                        registerEarlyGuiDrawHooks(instrumentation);
                        registerEarlyGameplayHooks(instrumentation);
                        awaitGameLoader(instrumentation);
                    }
                    // Mixin 配置必须尽早注册：Mixin 只处理**首次加载**的类，而 NocturneClient.boot
                    // 会触达 Screen（模块注册表会解析界面相关类型）。放在 boot 之前，Screen 尚未
                    // 加载，配置才能在它定义时生效（1.21.1 实测：放在 boot 之后注册成功但不织入）。
                    installMixinChannelEarly(instrumentation, via);
                    NocturneClient.boot(instrumentation);
                    installGameplaySinkBridge(instrumentation);
                    installFrameHook(instrumentation);
                    installOverlay(instrumentation);
                } catch (Throwable t) {
                    // 允许后续重复入口重试安装：只有真正完成才算 STARTED。
                    STARTED.set(false);
                    log("client initialisation failed: " + t);
                    t.printStackTrace();
                }
            }
        }, "nocturne-init");
        init.setDaemon(true);
        init.start();
    }

    /**
     * 给渲染帧交换点打补丁，使 {@code NocturneRuntime.onFrame()} 每帧执行一次。
     *
     * <p>受支持版本范围内存在三条渲染路径，这里**三条都无条件注册**：转换器对未命中的类是无副作用的
     * no-op，注册成本近乎为零；而用系统类加载器去「探测 LWJGL 是否已被加载」在 Fabric/Forge 的隔离
     * 类加载器下必然失败，会导致钩子被完全跳过（H-01）。三条候选：
     * <ul>
     *   <li>LWJGL2 {@code Display.update()V}（Minecraft ≤ 1.12）；</li>
     *   <li>LWJGL3 GLFW {@code GLFW.glfwSwapBuffers(J)V}（1.13 – 26.2）；</li>
     *   <li>LWJGL 3.4 SDL 绑定 {@code SDLVideo.SDL_GL_SwapWindow(J)Z}（26.3：其 libraries 里没有
     *       {@code lwjgl-glfw}，只有 {@code org.lwjgl:lwjgl-sdl}，因此 GLFW 永不加载）。</li>
     * </ul>
     */
    /**
     * 把 agent jar 暴露给**游戏的隔离类加载器**。
     *
     * <p>问题：Fabric 的 {@code KnotClassLoader} 对「它认得、但没被暴露给它」的 jar 会直接抛
     * {@code NoClassDefFoundError: ... as it hasn't been exposed to the game}，而不是按
     * ClassLoader 契约委托父加载器。因此只把类推到 bootstrap 层还不够：帧钩子注入的调用
     * （{@code SDLVideo.SDL_GL_SwapWindow} 里的 {@code NocturneRuntime.onFrame()}）由游戏的
     * 类加载器解析，一触发就崩（26.3 实测）。
     *
     * <p>做法：反射调用 Knot 自己提供的 {@code addUrlFwd(URL)}——它把该 URL 加进"转发"列表，
     * Knot 遇到其中的类时交给父加载器（即上面装了最小类集的 bootstrap 层），于是插桩引用与
     * agent 自身解析到的是**同一份**类，静态状态（监听器列表）才是同一个。
     *
     * <p>非 Fabric 环境（原版 / Forge）没有这个方法，直接跳过：那些环境不需要这一步。
     */
    private static void exposeAgentJarToGameLoader(Instrumentation instrumentation) {
        try {
            java.security.CodeSource source =
                    NocturneAgent.class.getProtectionDomain().getCodeSource();
            if (source == null || source.getLocation() == null) {
                return;
            }
            java.net.URL self = source.getLocation();
            // 复用映射候选与启动期缓存，避免 Fabric intermediary 类名被另一套扫描规则漏掉。
            ClassLoader gameLoader = gameClassLoader(instrumentation);
            if (gameLoader == null) {
                log("game loader not found; skipping agent jar exposure");
                return;
            }
            if (addUrlFwd(gameLoader, self)) {
                log("agent jar exposed to game loader: " + self);
                return;
            }
            log("game loader has no addUrlFwd; assuming a non-isolated launcher");
        } catch (Throwable t) {
            log("exposeAgentJarToGameLoader failed: " + t);
        }
    }

    /** 把 URL 加入 Knot 的父级动态加载器；非 Fabric 加载器没有该入口时返回 false。 */
    private static boolean addUrlFwd(ClassLoader loader, java.net.URL url) throws Exception {
        for (java.lang.reflect.Method method : loader.getClass().getMethods()) {
            if ("addUrlFwd".equals(method.getName())
                    && method.getParameterCount() == 1
                    && method.getParameterTypes()[0] == java.net.URL.class) {
                // 声明它的类不是 public（实测会抛 IllegalAccessException），必须显式放开。
                method.setAccessible(true);
                method.invoke(loader, url);
                return true;
            }
        }
        return false;
    }

    /**
     * 让**插桩注入的调用**能被游戏的类加载器解析。
     *
     * <p>帧钩子把 {@code NocturneRuntime.onFrame()} 注入到 LWJGL 的缓冲交换函数里，而那条调用指令
     * 由**定义该函数的类加载器**解析——在 Fabric/Forge 下是隔离的 KnotClassLoader，它看不到 agent
     * jar。实测后果（26.3）：每次交换缓冲都抛 {@code NoClassDefFoundError}，游戏直接崩在启动阶段。
     *
     * <p>做法：把「无第三方依赖的最小类集」导出成临时 jar 并追加到 **bootstrap** 搜索路径。
     * 选 bootstrap 而不是 system：它是所有加载器的父层，因此插桩引用与 agent 自身解析到的是
     * **同一份**类，静态状态（监听器列表）才是同一个——否则帧回调会分发到另一个空的列表上。
     *
     * <p>只导出这两个类：它们不引用 ASM/gson 等第三方库，放进 bootstrap 不会与游戏的依赖
     * 产生版本冲突（若把整个 agent jar 推上去，游戏自己的 gson 等会被我们的版本顶掉）。
     *
     * <p><b>fail-closed</b>：桥装不上（临时目录不可写、bootstrap 追加被拒）时返回 {@code false}，
     * 调用方**不得**继续注册转换器——那样注入的调用必然 NoClassDefFoundError 崩游戏。
     *
     * <p><b>版本闸门</b>：桥 jar 内嵌 {@code nocturne-bootstrap/bridge.version}。bootstrap 层是
     * first-wins：同一进程里已有旧 nocturne 注入过时，新 jar 的类根本不会再被定义。因此安装前先
     * 读已生效桥版本，与本次 agent 的构建版本比对；不一致就硬告警并拒绝安装（提示重启游戏），
     * 绝不在「新旧类混装」的状态下继续。
     *
     * @param instrumentation 插桩句柄；{@code null} 时无事可做，按成功返回
     * @return 桥已就绪（或本来就已就绪）时为 {@code true}；失败时为 {@code false}
     */
    static boolean installBootstrapBridge(Instrumentation instrumentation) {
        if (instrumentation == null) {
            return true;
        }
        if (bootstrapBridgeInstalled) {
            log("bootstrap bridge already installed; skipping repeat");
            return true;
        }
        String version = bridgeVersion();
        String liveVersion = installedBridgeVersion();
        if (!bridgeVersionMatches(liveVersion, version)) {
            // 硬告警：这是「旧 jar 已被注入过、bootstrap 里是另一份类」的确定信号。
            log("bootstrap bridge VERSION MISMATCH: already installed="
                    + (liveVersion == null || liveVersion.isEmpty()
                            ? "<unversioned/older build>" : liveVersion)
                    + ", this agent=" + version
                    + ". Refusing to install a second, incompatible bridge jar (first-wins would"
                    + " keep the old classes and mix both builds). Restart Minecraft and attach"
                    + " again.");
            return false;
        }
        // 资源路径 → bootstrap 里的目标内部名。bootstrap 独有的类只能以资源形式随包
        // （见 dist 的 bridgeKeySink），交付 jar 里没有它们，Knot 因此拿不到第二份。
        String[][] entries = {
                {"dev/nocturne/agent/GuiDrawHook.class", "dev/nocturne/agent/GuiDrawHook.class"},
                {"nocturne-bootstrap/KeySink.class", "dev/nocturne/bootstrap/KeySink.class"},
                {"nocturne-bootstrap/GameplaySink.class", "dev/nocturne/bootstrap/GameplaySink.class"},
                {"nocturne-bootstrap/LegacyMouse.class", "dev/nocturne/bootstrap/LegacyMouse.class"},
                {"dev/nocturne/client/runtime/FrameDispatcher.class",
                        "dev/nocturne/client/runtime/FrameDispatcher.class"},
                {"dev/nocturne/client/runtime/FrameListener.class",
                        "dev/nocturne/client/runtime/FrameListener.class"},
                {"dev/nocturne/client/runtime/InputBlock.class",
                        "dev/nocturne/client/runtime/InputBlock.class"},
                {"dev/nocturne/client/runtime/ScrollState.class",
                        "dev/nocturne/client/runtime/ScrollState.class"},
                // GameplayHook 也必须只有 bootstrap 一份：Knot 从暴露的 agent jar 再定义一份时，
                // 织入代码调到的那份 sink 永远为 null（26.3 实测 sink=false，事件全丢）。
                {"nocturne-bootstrap/GameplayHook.class",
                        "dev/nocturne/client/bootstrap/GameplayHook.class"},
                {"nocturne-bootstrap/GameplayHook$Sink.class",
                        "dev/nocturne/client/bootstrap/GameplayHook$Sink.class"},
        };
        java.nio.file.Path jar;
        try {
            jar = java.nio.file.Files.createTempFile("nocturne-bridge", ".jar");
            jar.toFile().deleteOnExit();
        } catch (Throwable t) {
            // 只读/不可用的临时目录：直接 fail-closed，不往下注册任何东西。
            log("bootstrap bridge failed (" + t + "); transformers will not be registered");
            return false;
        }
        return writeBridgeJar(instrumentation, jar, entries, version);
    }

    /**
     * 把桥类集与版本资源写进 jar，并挂到 bootstrap 搜索路径。
     *
     * <p>包可见：测试可以传入只读/不存在的路径来钉住 fail-closed 行为，也可以打开生成的 jar
     * 检查 {@code nocturne-bootstrap/bridge.version} 是否与本次构建版本一致。
     *
     * @param instrumentation 插桩句柄
     * @param jar             目标 jar 路径（由调用方负责创建/清理临时文件）
     * @param entries         「资源路径 → bootstrap 内部名」对照表
     * @param version         本次构建版本，写进版本资源
     * @return 写成功且已追加到 bootstrap 搜索路径时为 {@code true}
     */
    static boolean writeBridgeJar(Instrumentation instrumentation, java.nio.file.Path jar,
                                  String[][] entries, String version) {
        try {
            java.util.List<String> missing = new java.util.ArrayList<String>();
            try (java.util.zip.ZipOutputStream out =
                         new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(jar))) {
                for (String[] entry : entries) {
                    try (java.io.InputStream in =
                                 NocturneAgent.class.getClassLoader().getResourceAsStream(entry[0])) {
                        if (in == null) {
                            missing.add(entry[0]);
                            continue;
                        }
                        String target = entry[1];
                        out.putNextEntry(new java.util.zip.ZipEntry(target));
                        byte[] buffer = new byte[8192];
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                        }
                        out.closeEntry();
                    }
                }
                if (!missing.isEmpty()) {
                    log("bootstrap bridge failed: missing entries " + missing);
                    return false;
                }
                // 版本资源：下一次注入（同进程、另一份 agent 类）靠它判断 bootstrap 里
                // 已生效的是哪个构建。没有它就只能靠 first-wins 碰运气。
                out.putNextEntry(new java.util.zip.ZipEntry(BRIDGE_VERSION_ENTRY));
                out.write((version + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                out.closeEntry();
            }
            instrumentation.appendToBootstrapClassLoaderSearch(
                    new java.util.jar.JarFile(jar.toFile()));
            // Forge 用模块化 TransformingClassLoader 加载被织入的类；它只认 system / bootstrap
            // 搜索路径。不把 agent 自身也挂上去，织进 Screen.render 的 GuiDrawHook 会
            // NoClassDefFoundError（1.20.1 Forge 实测崩溃）。
            try {
                java.security.CodeSource source = NocturneAgent.class.getProtectionDomain()
                        .getCodeSource();
                if (source != null && source.getLocation() != null) {
                    java.io.File self = new java.io.File(source.getLocation().toURI());
                    if (self.isFile() && self.getName().endsWith(".jar")) {
                        instrumentation.appendToSystemClassLoaderSearch(
                                new java.util.jar.JarFile(self));
                        log("system search path: " + self.getName());
                    }
                }
            } catch (Throwable ignored) {
                log("system search path: skipped (" + ignored + ")");
            }
            bootstrapBridgeInstalled = true;
            log("bootstrap bridge installed: " + (entries.length + 1) + " entries (version "
                    + version + ") from " + jar.getFileName());
            return true;
        } catch (Throwable t) {
            // fail-closed：桥不可用时必须让调用方停止注册转换器。
            log("bootstrap bridge failed (" + t + "); transformers will not be registered");
            return false;
        }
    }

    /**
     * Fabric mod 形态安装资源桥。没有 Instrumentation 时，Knot 的父级动态 URL 加载器
     * 是唯一能让游戏类与本客户端共享桥定义的入口；不得再把顶层副本塞进交付 jar。
     */
    private static boolean installModBridge(ClassLoader loader) {
        return installModBridge(loader, MOD_BRIDGE_ENTRIES);
    }

    /** 包可见：测试用等价的加载器验证资源写入、父级暴露与失败时不继续启动。 */
    static boolean installModBridge(ClassLoader loader, String[][] entries) {
        if (loader == null) {
            return false;
        }
        java.nio.file.Path jar = null;
        boolean exposed = false;
        try {
            if (modBridgeAvailable(loader)) {
                return true;
            }
            jar = java.nio.file.Files.createTempFile("nocturne-mod-bridge", ".jar");
            jar.toFile().deleteOnExit();
            try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(
                    java.nio.file.Files.newOutputStream(jar))) {
                for (String[] entry : entries) {
                    try (java.io.InputStream in = NocturneAgent.class.getClassLoader()
                            .getResourceAsStream(entry[0])) {
                        if (in == null) {
                            log("mod bridge: entry missing " + entry[0]);
                            return false;
                        }
                        out.putNextEntry(new java.util.zip.ZipEntry(entry[1]));
                        byte[] buffer = new byte[8192];
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                        }
                        out.closeEntry();
                    }
                }
            }
            if (!addUrlFwd(loader, jar.toUri().toURL())) {
                log("mod bridge: game loader has no addUrlFwd");
                return false;
            }
            exposed = true;
            if (!modBridgeAvailable(loader)) {
                log("mod bridge: exported classes are not visible to the game loader");
                return false;
            }
            log("mod bridge installed: " + entries.length + " shared classes");
            return true;
        } catch (Throwable failure) {
            log("mod bridge failed: " + failure);
            return false;
        } finally {
            if (!exposed && jar != null) {
                try {
                    java.nio.file.Files.deleteIfExists(jar);
                } catch (Throwable ignored) {
                    // 临时文件清理由 deleteOnExit 兜底，不影响失败结论。
                }
            }
        }
    }

    /** 五个资源专用类必须全部能由同一游戏加载器解析，不能只验证第一个。 */
    private static boolean modBridgeAvailable(ClassLoader loader) {
        try {
            for (String[] entry : MOD_BRIDGE_ENTRIES) {
                Class.forName(entry[1].substring(0, entry[1].length() - ".class".length())
                        .replace('/', '.'), true, loader);
            }
            return true;
        } catch (Throwable unavailable) {
            return false;
        }
    }

    /**
     * 本次 agent 的构建版本。
     *
     * @return 清单 {@code Implementation-Version}；没有清单（测试/classes 目录）时返回 {@code "dev"}
     */
    static String bridgeVersion() {
        String base = "dev";
        try {
            String version = NocturneAgent.class.getPackage().getImplementationVersion();
            if (version != null && !version.trim().isEmpty()) {
                base = version.trim();
            }
        } catch (Throwable ignored) {
            // 无包信息：按开发构建处理。
        }
        return base + "+" + bridgeFingerprint();
    }

    /**
     * 桥类资源的内容指纹。同版本号的不同构建（尤其 {@code 0.1.0-SNAPSHOT}）必须得到不同版本，
     * 否则同进程二次注入会接受旧桥，新织入代码调用旧桥缺失的方法直接 NoSuchMethodError。
     */
    private static String bridgeFingerprint() {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            for (String path : BRIDGE_FINGERPRINT_RESOURCES) {
                try (java.io.InputStream in = NocturneAgent.class.getClassLoader()
                        .getResourceAsStream(path)) {
                    if (in == null) {
                        digest.update((byte) 0);
                        continue;
                    }
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        digest.update(buffer, 0, read);
                    }
                }
            }
            byte[] hash = digest.digest();
            StringBuilder out = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                int value = hash[i] & 0xFF;
                if (value < 16) out.append('0');
                out.append(Integer.toHexString(value));
            }
            return out.toString();
        } catch (Throwable failure) {
            return "unknown";
        }
    }

    /**
     * 读取 bootstrap 层已生效的桥版本。
     *
     * @return 已装过桥时的版本文本（老构建没有版本资源时为空串）；从未装过返回 {@code null}
     */
    static String installedBridgeVersion() {
        Class<?> dispatcher;
        try {
            // 只从 bootstrap 取：能在这里找到 FrameDispatcher，就说明之前某次注入已经装过桥。
            dispatcher = Class.forName("dev.nocturne.client.runtime.FrameDispatcher", false, null);
        } catch (Throwable neverInstalled) {
            return null;
        }
        try (java.io.InputStream in =
                     dispatcher.getResourceAsStream("/" + BRIDGE_VERSION_ENTRY)) {
            if (in == null) {
                return "";
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(32);
            byte[] buffer = new byte[256];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8).trim();
        } catch (Throwable unreadable) {
            return "";
        }
    }

    /**
     * 已生效桥版本与本次 agent 版本是否兼容。
     *
     * @param installedVersion {@link #installedBridgeVersion()} 的结果；{@code null}=从未装过
     * @param currentVersion   本次 agent 的构建版本
     * @return 从未装过，或版本完全相同，才算兼容
     */
    static boolean bridgeVersionMatches(String installedVersion, String currentVersion) {
        return installedVersion == null || installedVersion.equals(currentVersion);
    }

    /**
     * @return 游戏类加载器（从已加载的游戏类取）；取不到返回 {@code null}
     */
    private static ClassLoader gameClassLoader(Instrumentation instrumentation) {
        ClassLoader cached = cachedGameLoader;
        if (cached != null) {
            return cached;
        }
        if (instrumentation == null) {
            return null;
        }
        // 类名按映射表候选匹配：Fabric 运行期是 net.minecraft.class_310，硬编码 Mojmap 名找不到，
        // 返回 null 会让 1.20–1.21 的 GuiGraphics 钩子整条被跳过（界面永远不画）。
        java.util.Set<String> wanted = new java.util.HashSet<String>();
        wanted.add("net.minecraft.client.Minecraft");
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        if (mapping != null) {
            for (String name : mapping.classNameCandidates(
                    dev.nocturne.client.mapping.ClassType.MINECRAFT)) {
                wanted.add(name.replace('/', '.'));
            }
        }
        for (Class<?> type : instrumentation.getAllLoadedClasses()) {
            if (wanted.contains(type.getName())) {
                return type.getClassLoader();
            }
        }
        return null;
    }

    /**
     * @return 是否 SDL 渲染栈（Minecraft 26.x 起）
     *
     * <p>SDL 栈下**不能**用帧钩子：LWJGL 的 GL 绑定在 SDL 管理的上下文里不可用，帧回调里任何一次
     * GL 调用（哪怕只读视口）都会让 LWJGL {@code FATAL ERROR} 终止 JVM，且捕获不到。所以这些版本
     * 改为把驱动点放在 GUI 绘制钩子上（那时 GL 上下文有效）。
     */
    private static boolean isSdlStack(Instrumentation instrumentation, ClassLoader gameLoader) {
        if (gameLoader != null && loadNoInit("org.lwjgl.sdl.SDLVideo", gameLoader) != null) {
            return true;
        }
        if (instrumentation != null) {
            for (Class<?> type : instrumentation.getAllLoadedClasses()) {
                if ("org.lwjgl.sdl.SDLVideo".equals(type.getName())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 等待游戏的隔离类加载器出现（仅 {@code premain} 需要）。
     *
     * <p>{@code premain} 在游戏主类加载之前执行，此时还没有 {@code KnotClassLoader}。而钩子注入的
     * 调用由游戏加载器解析，它看不到 agent jar——不等它就直接注册钩子，第一次帧交换就会抛
     * {@code NoClassDefFoundError}（实测：{@code dev.nocturne.client.runtime.FrameDispatcher}）。
     *
     * <p>就绪后立刻把 agent jar 暴露给它（{@code addUrlFwd}），这样后续注入的每个调用都能解析。
     *
     * @param instrumentation 插桩句柄
     */
    private static void awaitGameLoader(Instrumentation instrumentation) {
        long deadline = System.currentTimeMillis() + 120_000L;
        while (System.currentTimeMillis() < deadline) {
            try {
                ClassLoader loader = gameClassLoader(instrumentation);
                if (loader != null) {
                    cachedGameLoader = loader;
                    log("game loader ready: " + loader.getClass().getName());
                    exposeAgentJarToGameLoader(instrumentation);
                    return;
                }
            } catch (Throwable ignored) {
                // 类加载表在启动期会剧烈变化，单次查询失败不代表没就绪。
            }
            try {
                Thread.sleep(200L);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        log("game loader not ready within 120s; hooks registered without exposure");
    }

    /**
     * 尽早注册 Mixin 配置（在任何游戏界面类被加载之前）。
     *
     * <p>Mixin 只在类**首次定义**时介入；一旦 {@code Screen} 已加载，后续 {@code addConfiguration}
     * 注册成功但不会有任何织入（1.21.1 实测：日志显示注册成功、却没有 woven 输出）。
     *
     * <p>只对 Fabric 生效：其它加载器下游戏类可以被 {@code Instrumentation} 改写，不需要 Mixin。
     *
     * @param instrumentation 插桩句柄
     * @param via             触发来源（{@code premain}/{@code agentmain}）
     */
    private static void installMixinChannelEarly(Instrumentation instrumentation, String via) {
        ClassLoader loader = gameClassLoader(instrumentation);
        if (loader == null
                || !"net.fabricmc.loader.impl.launch.knot.KnotClassLoader"
                .equals(loader.getClass().getName())) {
            return;
        }
        installMixinChannel(instrumentation, loader,
                SCREEN_MIXIN_CLASS, SCREEN_MIXIN_METHOD, SCREEN_MIXIN_DESCRIPTOR,
                SCREEN_HOOK_METHOD);
    }

        /**
     * 把游戏事件汇装进 bootstrap 独有的 {@code GameplaySink}。
     *
     * <p>为什么不再按加载器各装一份代理：{@code GameplayHook} 会被 bootstrap 与 26.3 的
     * {@code KnotClassLoader} 各定义一份，静态字段互不可见；真机日志 {@code sink=false} 就是
     * 织入的字节码调到了另一份没有 sink 的副本。现在权威状态只在 bootstrap 的
     * {@code GameplaySink} 里，任何副本都通过它取汇——与本副本接口不同时由它生成转发代理。
     * 这里只负责把真实事件对象（系统加载器里的 {@code GameplayEvents}）放进去。
     */
    private static void installGameplaySinkBridge(Instrumentation instrumentation) {
        try {
            NocturneClient client = NocturneClient.get();
            if (client == null || client.gameplayEvents() == null) {
                log("gameplay sink bridge skipped (client unavailable)");
                return;
            }
            Object events = client.gameplayEvents();
            // attach 形态必须从 bootstrap 取唯一副本；mod 形态则从 Knot 的父级 URL 加载器取。
            Class<?> holder;
            try {
                holder = Class.forName("dev.nocturne.bootstrap.GameplaySink", true, null);
            } catch (ClassNotFoundException modForm) {
                ClassLoader loader = cachedGameLoader != null
                        ? cachedGameLoader : NocturneAgent.class.getClassLoader();
                holder = Class.forName("dev.nocturne.bootstrap.GameplaySink", true, loader);
            }
            holder.getMethod("install", Object.class).invoke(null, events);
            log("gameplay sink bridge installed (shared holder) sink="
                    + (holder.getMethod("target").invoke(null) != null));
        } catch (Throwable t) {
            log("gameplay sink bridge failed: " + t);
        }
    }

    private static void installFrameHook(Instrumentation instrumentation) {
        if (frameHookInstalled) {
            log("frame hook already installed; skipping repeat");
            return;
        }
        if (instrumentation == null) {
            log("no Instrumentation: frame hook skipped");
            frameHookInstalled = true;
            return;
        }
        // 诊断：确认插桩通道本身可用。Fabric 下出现过「addTransformer 成功、transform 从不执行」
        // 的情况（1.21.1 实测），必须先排除通道/可改性这两层，再怀疑目标类。
        log("instrumentation: retransform=" + instrumentation.isRetransformClassesSupported()
                + " redefine=" + instrumentation.isRedefineClassesSupported());
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            String name = loaded.getName();
            if ("net.minecraft.class_329".equals(name) || "org.lwjgl.glfw.GLFW".equals(name)) {
                log("instrumentation: " + name + " modifiable="
                        + instrumentation.isModifiableClass(loaded));
            }
        }
        // GUI 绘制钩子先注册（26.x 的 GUI 入口；其时机未必有有效 GL，但成本很低）。
        installGuiDrawHook(instrumentation);
        EmbeddedAsmLoader asmLoader = EmbeddedAsmLoader.create();
        if (asmLoader != null) {
            installGameplayHooks(instrumentation, asmLoader);
            registerAspectRatioHook(instrumentation, asmLoader);
            registerFilterLightmapHook(instrumentation, asmLoader);
            registerCustomSkyHook(instrumentation, asmLoader);
        }
        installInputBlocks(instrumentation);
        if (isSdlStack(instrumentation, gameClassLoader(instrumentation))) {
            // SDL 栈（26.x）：**LWJGL 的 GL 绑定在整个进程里都不可用**——实测三处时机（帧回调的缓冲
            // 交换点、GUI 绘制路径 Hud.extractRenderState、游戏自己的呈现入口 GlSurface.present）
            // 调用 GL 都会让 LWJGL FATAL ERROR 终止 JVM，且是 native abort，Java 侧捕获不到。
            // 因此这里不注册任何钩子，让游戏保持干净：注入本身仍然成立（模块框架、映射表、事件都在），
            // 只是叠加层暂不绘制——待接入不依赖 LWJGL 绑定的绘制路径（例如经 SDL 自行 make current
            // 后交给 Skia，或改用游戏自身的绘制 API）。
            log("SDL render stack detected: no frame hook registered (LWJGL GL bindings unusable"
                    + " under SDL; overlay disabled to keep the game stable)");
            // 滚轮只有 SDL 世代缺（GLFW 世代能轮询）；游戏的事件分发用 lookupswitch 按类型分流，
            // 滚轮走 SDLEventHandler.handleMouseWheelEvent，不会落到 Window.handleEvent，故挂在这里。
            installScrollHook(instrumentation);
            frameHookInstalled = true;
            return;
        }
        if (asmLoader == null) {
            // 内嵌 ASM 缺失/损坏：不打钩子，但客户端引导与叠加层照常，其余功能不受影响。
            log("embedded ASM unavailable; frame hook skipped (overlay listener will idle)");
            frameHookInstalled = true;
            return;
        }
        // 内部名一律用斜杠形式（跨任务契约 K2）；转换器构造器也做点号→斜杠归一化兜底。
        log("frame hook candidates: org/lwjgl/opengl/Display.update()V,"
                + " org/lwjgl/glfw/GLFW.glfwSwapBuffers(J)V,"
                + " org/lwjgl/sdl/SDLVideo.SDL_GL_SwapWindow(J)Z");
        registerFrameHook(instrumentation, asmLoader, "org/lwjgl/opengl/Display", "update", "()V");
        registerFrameHook(instrumentation, asmLoader, "org/lwjgl/glfw/GLFW", "glfwSwapBuffers", "(J)V");
        registerFrameHook(instrumentation, asmLoader, "org/lwjgl/sdl/SDLVideo", "SDL_GL_SwapWindow", "(J)Z");
    }

    /**
     * HUD 绘制入口：游戏内每帧一次。签名取自 26.3 实际字节码（javap 实测）：
     * {@code Hud.extractRenderState(GuiGraphicsExtractor, DeltaTracker)}。
     *
     * <p>同名方法在 {@code Gui} 上也存在，但签名不同（{@code (DeltaTracker, boolean, boolean)}）——
     * 两个类不能互换，转换器按「类名+方法名+描述符」精确匹配，写错就是静默不织入。
     */
    private static final String HUD_DRAW_CLASS = "net.minecraft.client.gui.Hud";
    /**
     * 最近一次解析到的游戏类加载器。
     *
     * <p>缓存的原因：{@code gameClassLoader} 靠「扫描已加载类找游戏主类」实现，在启动期会
     * 反复返回 null（主类可能中途被隔离加载器重新定义）。{@code awaitGameLoader} 已经确认过
     * 加载器存在，后续步骤直接复用它，避免同一进程内再次查询时又拿到 null。
     */
    private static volatile ClassLoader cachedGameLoader;

    /** Mixin 目标类：1.21.1 的 {@code Screen}（intermediary 名）。 */
    private static final String SCREEN_MIXIN_CLASS = "net/minecraft/class_437";

    /** Mixin 目标方法：{@code Screen.render(GuiGraphics, int, int, float)}。 */
    private static final String SCREEN_MIXIN_METHOD = "method_25394";

    /** Mixin 目标方法描述符。 */
    private static final String SCREEN_MIXIN_DESCRIPTOR = "(Lnet/minecraft/class_332;IIF)V";

    /** 目标方法名。 */
    private static final String HUD_DRAW_METHOD = "extractRenderState";
    /** 目标方法描述符：首个引用形参即绘制上下文。 */
    private static final String HUD_DRAW_DESCRIPTOR =
            "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V";
    /** 钩子方法名（描述符固定 {@code (Ljava/lang/Object;)V}）。 */
    private static final String HUD_HOOK_METHOD = "onHudDraw";
    /** 1.16–1.19 的开头捕获钩子（签名 {@code (Ljava/lang/Object;)V}）。 */
    private static final String HUD_CAPTURE_METHOD = "onHudDrawCapture";
    /** 1.16–1.19 的末尾消费钩子（签名 {@code ()V}）。 */
    private static final String HUD_DEFERRED_METHOD = "onHudDrawDeferred";

    /**
     * 界面绘制入口：主菜单、暂停菜单、容器界面…都走它。
     *
     * <p>它是 {@code final}（子类覆盖的是 {@code extractRenderState}），所以织基类这一个方法就覆盖
     * 所有界面。只织 HUD 那条的话，主菜单里根本没有 HUD 提取，叠加层永远画不出来。
     */
    private static final String SCREEN_DRAW_CLASS = "net.minecraft.client.gui.screens.Screen";
    /** 目标方法名。 */
    private static final String SCREEN_DRAW_METHOD = "extractRenderStateWithTooltipAndSubtitles";
    /** 目标方法描述符：首个引用形参即绘制上下文，后三个是鼠标 x/y 与部分刻。 */
    private static final String SCREEN_DRAW_DESCRIPTOR =
            "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";
    /** 钩子方法名。 */
    private static final String SCREEN_HOOK_METHOD = "onScreenDraw";
    /** 1.16–1.19 的界面开头捕获钩子。 */
    private static final String SCREEN_CAPTURE_METHOD = "onScreenDrawCapture";
    /** 1.16–1.19 的界面末尾消费钩子。 */
    private static final String SCREEN_DEFERRED_METHOD = "onScreenDrawDeferred";

    /** 钩子类内部名（斜杠形式）。 */
    private static final String GUI_HOOK_OWNER = "dev/nocturne/agent/GuiDrawHook";

    /** 绘制回调是否已注册；premain 提前注册后，后续安装不得重复挂转换器。 */
    private static volatile boolean guiDrawCallbacksRegistered;

    /**
     * 启动期（premain）提前注册绘制回调。
     *
     * <p>26.3 Fabric 的 {@code Hud}/{@code Screen} 已被 Fabric Mixin 追加接口，attach 后
     * {@code redefineClasses} 会因接口集合变化被 JVM 拒绝；唯一可靠时机是类首次定义前。
     * 此时还不知道游戏类加载器，但转换器只按字符串匹配，注入调用由已暴露的 agent jar 解析。
     */
    private static void registerEarlyGuiDrawHooks(Instrumentation instrumentation) {
        if (guiDrawCallbacksRegistered || instrumentation == null
                || mcVersion == null || !mcVersion.startsWith("26.")) {
            return;
        }
        publishGuiProbe();
        EmbeddedAsmLoader asmLoader = EmbeddedAsmLoader.create();
        if (asmLoader == null) {
            log("embedded ASM unavailable; early gui draw hooks skipped");
            return;
        }
        registerGuiDrawHook(instrumentation, asmLoader, HUD_DRAW_CLASS, HUD_DRAW_METHOD,
                HUD_DRAW_DESCRIPTOR, HUD_HOOK_METHOD);
        registerGuiDrawHook(instrumentation, asmLoader, SCREEN_DRAW_CLASS, SCREEN_DRAW_METHOD,
                SCREEN_DRAW_DESCRIPTOR, SCREEN_HOOK_METHOD);
        guiDrawCallbacksRegistered = true;
        log("early gui draw hooks registered before game classes load");
    }

    /**
     * 注册绘制钩子：把 HUD 与界面两个绘制入口的首个引用形参交给 {@link GuiDrawHook}。
     *
     * <p>为什么是这里：Minecraft 26.x 用 SDL 管理 GL 上下文，帧回调里做任何 GL 调用都会让 LWJGL
     * 直接终止 JVM（native abort，捕获不到）。因此 SDL 栈上把"输入轮询 + 绘制"整体挪到绘制入口上，
     * 由它每帧驱动 {@code NocturneRuntime.onFrame()}——那条路上不碰 GL，绘制走游戏自己的
     * {@code GuiGraphicsExtractor}。
     *
     * <p>两个入口缺一不可：HUD 那条只在游戏内（世界里的 HUD）触发，界面那条只在挂着界面时触发。
     *
     * <p>钩子描述符必须是 {@code (Ljava/lang/Object;)V}：转换器只负责把首个引用形参原样传出来，
     * 不关心它具体是什么类型（把具体类型写进描述符会让钩子在类加载顺序变化时失配）。
     */
    private static void installGuiDrawHook(Instrumentation instrumentation) {
        if (guiDrawCallbacksRegistered) {
            log("gui draw callbacks already registered early; skipping repeat");
            return;
        }
        publishGuiProbe();
        // Fabric 优先：KnotClassLoader 用 defineClass 定义游戏类，Instrumentation 的两条改写路径
        // 对它都不可靠（三条路都实测过，见 installMixinChannel 的说明）。
        ClassLoader fabricLoader = gameClassLoader(instrumentation);
        if (fabricLoader != null && "net.fabricmc.loader.impl.launch.knot.KnotClassLoader"
                .equals(fabricLoader.getClass().getName())) {
            // 1.21.x 走 Mixin（intermediary 名，且类通常尚未加载）。
            installMixinChannel(instrumentation, fabricLoader,
                    SCREEN_MIXIN_CLASS, SCREEN_MIXIN_METHOD, SCREEN_MIXIN_DESCRIPTOR,
                    SCREEN_HOOK_METHOD);
            // 26.x 是 Mojmap 名，且 attach 时 Hud/Screen 往往已加载：Mixin 只处理首次定义，
            // 不能再依赖它。这里直接对已加载类走 redefine；1.21.x 的名字不匹配时只会记日志。
            EmbeddedAsmLoader fabricAsm = EmbeddedAsmLoader.create();
            if (fabricAsm != null) {
                registerGuiDrawHook(instrumentation, fabricAsm, HUD_DRAW_CLASS, HUD_DRAW_METHOD,
                        HUD_DRAW_DESCRIPTOR, HUD_HOOK_METHOD);
                registerGuiDrawHook(instrumentation, fabricAsm, SCREEN_DRAW_CLASS,
                        SCREEN_DRAW_METHOD, SCREEN_DRAW_DESCRIPTOR, SCREEN_HOOK_METHOD);
                // 1.16–1.21 的入口不是 extractRenderState*：按映射表找到 Screen.render / Gui.render
                // 的真实描述符再织入（Fabric 运行期是 intermediary 名，上面的常量对不上）。
                if (loadNoInit("net.minecraft.client.gui.GuiGraphicsExtractor", fabricLoader) == null) {
                    installGuiGraphicsHook(instrumentation, fabricAsm, fabricLoader);
                }
            } else {
                log("embedded ASM unavailable; Fabric gui draw hook skipped");
            }
            return;
        }
        EmbeddedAsmLoader asmLoader = EmbeddedAsmLoader.create();
        if (asmLoader == null) {
            log("embedded ASM unavailable; gui draw hook skipped");
            return;
        }
        registerGuiDrawHook(instrumentation, asmLoader, HUD_DRAW_CLASS, HUD_DRAW_METHOD,
                HUD_DRAW_DESCRIPTOR, HUD_HOOK_METHOD);
        registerGuiDrawHook(instrumentation, asmLoader, SCREEN_DRAW_CLASS, SCREEN_DRAW_METHOD,
                SCREEN_DRAW_DESCRIPTOR, SCREEN_HOOK_METHOD);
        // 26.x 有 GuiGraphicsExtractor：它下面的 Screen 入口是 extractRenderState*，不是 render(GuiGraphics)。
        // 1.20–1.21 没有 extractor，改用 Screen.render(GuiGraphics,int,int,float)。
        ClassLoader gameLoader = gameClassLoader(instrumentation);
        Class<?> extractorProbe = gameLoader == null ? null
                : loadNoInit("net.minecraft.client.gui.GuiGraphicsExtractor", gameLoader);
        if (extractorProbe == null) {
            // premain 阶段拿不到游戏加载器（游戏还没启动类加载），但这时正是注册 transformer
            // 的最佳时机：目标类尚未加载，首次加载一定会回调我们。所以这里不依赖 gameLoader，
            // 类名/描述符全部走映射表（纯字符串），注册后等类加载即可。
            installGuiGraphicsHook(instrumentation, asmLoader, gameLoader);
        }
    }

    /** 首参类型是否具备 {@code fill(int×5,void)}（GuiGraphics 的特征，PoseStack 没有）。 */
    private static boolean hasFill(Class<?> type) {
        for (java.lang.reflect.Method method : type.getMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (parameters.length == 5 && parameters[0] == int.class && parameters[1] == int.class
                    && parameters[2] == int.class && parameters[3] == int.class
                    && parameters[4] == int.class && method.getReturnType() == void.class) {
                return true;
            }
        }
        return false;
    }

    /**
     * 首参是否是 1.20+ 的 {@code GuiGraphics}：优先按映射表类名，其次按 {@code fill} 特征。
     *
     * @param type    待判定的形参类型
     * @param mapping 当前映射表（可为 {@code null}）
     * @return {@code GuiGraphics} 返回 {@code true}，{@code PoseStack} 等旧栈返回 {@code false}
     */
    private static boolean isGuiGraphicsType(Class<?> type,
                                             dev.nocturne.client.mapping.Mapping mapping) {
        if (mapping != null) {
            for (String candidate : mapping.classNameCandidates(
                    dev.nocturne.client.mapping.ClassType.GUI_GRAPHICS)) {
                if (candidate.replace('/', '.').equals(type.getName())) {
                    return true;
                }
            }
        }
        return hasFill(type);
    }

    /**
     * 为 1.20–1.21 注册 {@code Screen.render(GuiGraphics, int, int, float)} 钩子。
     *
     * <p>类名/方法名按映射表候选定位（vanilla 混淆名、Fabric intermediary、Forge SRG 都不同），
     * 描述符由运行时真实方法生成——不做字符串猜测。
     *
     * @param instrumentation 插桩句柄
     * @param asmLoader       内嵌 ASM 子加载器
     * @param gameLoader      游戏类加载器
     */
    private static void installGuiGraphicsHook(Instrumentation instrumentation,
                                               EmbeddedAsmLoader asmLoader, ClassLoader gameLoader) {
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        if (mapping == null) {
            return;
        }
        // 1.20–1.21 的 HUD 入口是 Gui.render(GuiGraphics, DeltaTracker)（1.21.1 实测
        // method_1753）。它和 Screen 是两条独立的绘制路径：只挂 Screen 时，世界内界面
        // "逻辑已打开"却一帧都不画（toggle probe open=true、overlay active 不增加）。
        installHudRenderHook(instrumentation, asmLoader, gameLoader);
        if (gameLoader == null) {
            // premain 分支：不加载类，直接用映射表里的类名 + 方法名 + 描述符注册。
            installGuiGraphicsHookByMapping(instrumentation, asmLoader, mapping);
            return;
        }
        Class<?> screen = null;
        for (String name : mapping.classNameCandidates(
                dev.nocturne.client.mapping.ClassType.SCREEN)) {
            screen = loadNoInit(name.replace('/', '.'), gameLoader);
            if (screen != null) {
                break;
            }
        }
        if (screen == null) {
            log("gui-graphics hook: Screen class not found among "
                    + mapping.classNameCandidates(dev.nocturne.client.mapping.ClassType.SCREEN));
            return;
        }
        java.util.Set<String> renderNames = new java.util.HashSet<String>();
        if (mapping instanceof dev.nocturne.client.mapping.ObfuscatedMapping) {
            renderNames.addAll(((dev.nocturne.client.mapping.ObfuscatedMapping) mapping)
                    .methodNameCandidates(dev.nocturne.client.mapping.ClassType.SCREEN,
                            "render", null));
        } else {
            renderNames.add(mapping.methodName(
                    dev.nocturne.client.mapping.ClassType.SCREEN, "render", null));
        }
        for (java.lang.reflect.Method candidate : screen.getMethods()) {
            Class<?>[] parameters = candidate.getParameterTypes();
            if (!renderNames.contains(candidate.getName()) || parameters.length != 4
                    || parameters[0].isPrimitive()) {
                continue;
            }
            if (parameters[0] == Object.class) {
                // 类型擦除后的签名（某些分支把上下文声明成 Object）：织入只会把空上下文传进后端。
                continue;
            }
            String descriptor = "(L" + parameters[0].getName().replace('.', '/') + ";IIF)V";
            if (isGuiGraphicsType(parameters[0], mapping)) {
                registerGuiDrawHook(instrumentation, asmLoader, screen.getName(),
                        candidate.getName(), descriptor, SCREEN_HOOK_METHOD);
                log("screen render hook: " + screen.getName() + "." + candidate.getName()
                        + descriptor);
            } else {
                // 1.16–1.19 的 Screen.render(PoseStack,int,int,float)：末尾形参是 top，必须双端注入。
                registerDeferredHook(instrumentation, asmLoader, screen.getName(),
                        candidate.getName(), descriptor,
                        SCREEN_CAPTURE_METHOD, SCREEN_DEFERRED_METHOD);
                log("screen render hook (capture+defer): " + screen.getName() + "."
                        + candidate.getName() + descriptor);
            }
            return;
        }
        log("gui-graphics hook: no 4-arg render on " + screen.getName()
                + " for candidates " + renderNames);
    }

    /** vanilla 屏幕的点击入口（默认方法，屏幕经它把点击派发给子控件）。 */
    private static final String SCREEN_CLICK_CLASS =
            "net.minecraft.client.gui.components.events.ContainerEventHandler";
    /** 屏幕点击入口方法名。 */
    private static final String SCREEN_CLICK_METHOD = "mouseClicked";
    /** 屏幕点击入口描述符（返回 {@code boolean}：本转换器短路时返回 {@code true}＝已处理）。 */
    private static final String SCREEN_CLICK_DESCRIPTOR =
            "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z";
    /** 键盘入口（26.3 起为 {@code keyPress(long, int, KeyEvent)}）。 */
    private static final String KEY_PRESS_CLASS = "net.minecraft.client.KeyboardHandler";
    /** 键盘入口方法名。 */
    private static final String KEY_PRESS_METHOD = "keyPress";
    /** 键盘入口描述符。 */
    private static final String KEY_PRESS_DESCRIPTOR = "(JILnet/minecraft/client/input/KeyEvent;)V";

    /** 输入短路钩子类内部名（bootstrap 层，游戏类与叠加层看到的是同一份）。 */
    private static final String INPUT_BLOCK_OWNER = "dev/nocturne/client/runtime/InputBlock";
    /** 短路判定方法名。 */
    private static final String INPUT_BLOCK_METHOD = "shouldBlock";
    /** 本次会话已注册过的注入点（类#方法描述符）；premain 与 agentmain 不得重复挂转换器。 */
    private static final java.util.Set<String> INPUT_BLOCK_KEYS =
            java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** 已打印过结果的注入点：patched=false 也要留一条痕迹，否则同类回归永远静默。 */
    private static final java.util.Set<String> INPUT_BLOCK_LOGGED =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * 注册输入短路钩子：我们的界面开着时，游戏自己的鼠标/键盘入口直接返回。
     *
     * <p>为什么必须织入：叠加层不是 vanilla {@code Screen}，MC 的输入派发不知道我们吃掉了这次
     * 点击/按键，于是同一次点击会**同时**打在后面的原生界面上（点模块顺带按到「回到游戏」、
     * Esc 顺带打开暂停菜单）。26.3 真机由玩家报告。
     *
     * <p>描述符按 26.x 的签名精确匹配；其它版本签名不同就不插桩（游戏照旧，绝不因为插桩出错）。
     * 命名空间差异（Forge/NeoForge 的 SRG 名）同样表现为"不命中"，即退化到今天的现状。
     */
    private static void installInputBlocks(Instrumentation instrumentation) {
        EmbeddedAsmLoader asmLoader = EmbeddedAsmLoader.create();
        if (asmLoader == null) {
            log("embedded ASM unavailable; input block hooks skipped");
            return;
        }
        // 键盘与按键绑定：界面开着时游戏不该再响应按键（移动、攻击、使用、打字、Esc 开菜单）。
        // 映射表同时给出原版混淆名、Fabric intermediary 与 Forge SRG 名；逐个注册，
        // 运行期在哪个命名空间都能命中，避免只认第一个名字导致 patched=false。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.KEYBOARD_HANDLER, "keyPress",
                InputOptions.NONE, "(JIIII)V", KEY_PRESS_DESCRIPTOR);
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.KEY_MAPPING, "setAll",
                InputOptions.NONE, "()V");
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.KEY_MAPPING, "set",
                InputOptions.NONE, "(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V");
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.KEY_MAPPING, "click",
                InputOptions.NONE, "(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V");
        // 1.8.9/1.12.2 没有 KeyMapping.set/setAll/click：键盘绑定走 KeyBinding。
        // setKeyBindState 不能整条短路（松开事件也走这里，否则最后一次 true 永远留着），
        // 转换器会把 pressed 形参强制写成 false；onTick 只触发绑定动作，直接短路。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.KEY_MAPPING, "setKeyBindState",
                InputOptions.FORCE_FALSE, "(IZ)V");
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.KEY_MAPPING, "onTick",
                InputOptions.NONE, "(I)V");
        // 鼠标：屏蔽 vanilla 屏幕的点击入口（屏幕背后的一切都不该被点到）。
        // 为什么不屏蔽 MouseHandler#onButton：那个方法同时负责记录 activeButton/isLeftPressed，
        // 而我们的鼠标按钮正是从那里读的（MouseButtonInfo 里没有按下/抬起信息，另起事件源代价更大）。
        // 屏蔽屏幕的点击入口效果相同，且完全不碰我们自己的输入路径。
        // 1.16–1.21 是 (DDI)Z，26.x 是 (MouseButtonEvent;Z)Z；类/方法名不得再用硬编码 Mojmap 名
        //（1.20.1 的混淆名是 ffa.a，硬编码只会在 26.x 命中）。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.CONTAINER_EVENT_HANDLER, "mouseClicked",
                InputOptions.NONE, "(DDI)Z", SCREEN_CLICK_DESCRIPTOR);
        // 26.x：点击自绘界面会走 MouseHandler#onButton → grabMouse（把光标拽回中心）。
        // onButton 不能整条屏蔽，因为 activeButton 正是界面的按钮来源；改为屏蔽 grabMouse，
        // 既保留按钮记录，又阻止游戏重新捕获/居中。关闭界面后 shouldBlock=false，正常抓取。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER, "grabMouse",
                InputOptions.NONE, "()V");
        // 相机旋转入口：26.x 的 MouseHandler#turnPlayer(D)V；1.8.9/1.12.2 的 MouseHelper#mouseXYChange()V。
        // 只挡“应用增量”，不挡 onMove，界面仍然能读到 xpos/ypos。
        // 旧世代被短路后 deltaX/deltaY 停在上一帧：返回前清零，恢复时不会先吃一次旧增量。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER, "turnPlayer",
                InputOptions.NONE, "(D)V");
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MOUSE_HELPER, "mouseXYChange",
                InputOptions.ZERO_DELTAS, "()V");
        // 1.8.9/1.12.2 的滚轮最终走 InventoryPlayer#changeCurrentItem(I)V；GUI 打开时不许切快捷栏。
        // 同时把方向转发进滚轮累加器：旧世代没有可轮询的滚轮接口，界面只能靠这个入口滚动。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.INVENTORY, "changeCurrentItem",
                InputOptions.FORWARD_WHEEL, "(I)V");
        // 现代滚轮：MouseHandler#onScroll(JDD)V。类名/方法名必须遍历全部命名空间候选
        //（此前只取候选首项＝原版混淆名，Fabric/Forge 运行期永远不命中，滚轮仍然切快捷栏）。
        // 顺序有意义：先注册短路（入口判定），再挂累加钩子（后注册的插在 visitCode 更前面，
        // 先拿到增量再决定是否短路）。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER, "onScroll",
                InputOptions.NONE, MOUSE_SCROLL_DESCRIPTOR);
        installMouseWheelHook(instrumentation, asmLoader);
        // 旧世代鼠标动作：1.8.9/1.12.2 没有 MouseHandler，左/右键走 Minecraft#startAttack/startUseItem
        //（legacy 别名就是 clickMouse/rightClickMouse）。界面开着时不许打到世界。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MINECRAFT, "startAttack",
                InputOptions.NONE, "()V");
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MINECRAFT, "startUseItem",
                InputOptions.NONE, "()V");
        // 旧世代焦点：只拦 Minecraft#setIngameFocus（点击窗口时重新抓鼠标并把光标拽到中心）。
        // 绝不能拦 setIngameNotInFocus——那是游戏主动放开鼠标，拦掉会让指针一直锁着；
        // 也不能按混淆名数组猜（曾把 1.12.2 的 shutdown 当成 setIngameFocus 拦掉）。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MINECRAFT, "setIngameFocus",
                InputOptions.NONE, "()V");
        // 1.8.9/1.12.2 的 Esc 不经过 KeyBinding：runTick 直接调 displayInGameMenu()。
        // 不拦的话「按 Esc 关闭自绘 GUI」会同时打开原版暂停菜单（真机 1.8.9 实测）。
        registerMappedInputBlocks(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MINECRAFT, "displayInGameMenu",
                InputOptions.NONE, "()V");
    }

    /**
     * 按映射表把所有命名空间组合都注册成输入短路。
     *
     * <p>类名、方法名、描述符必须来自同一命名空间；这里把表里的候选逐个组合注册，
     * 未命中的组合在转换器里原样返回 {@code null}，不会产生副作用。表中显式标记
     * {@code absent} 的类/方法直接跳过：为不存在的成员注册转换器只会留下永远不命中的空转。
     *
     * @param instrumentation     插桩句柄
     * @param asmLoader           内嵌 ASM 子加载器
     * @param owner               规范类
     * @param canonicalMethod     规范方法名
     * @param options             短路行为（滚轮转发 / 强制 false / 清零增量）
     * @param fallbackDescriptors 映射表没有记录描述符时按这些签名注册
     */
    private static void registerMappedInputBlocks(Instrumentation instrumentation,
                                                   EmbeddedAsmLoader asmLoader,
                                                   dev.nocturne.client.mapping.ClassType owner,
                                                   String canonicalMethod,
                                                   InputOptions options,
                                                   String... fallbackDescriptors) {
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        if (mapping != null && (mapping.isClassAbsent(owner)
                || mapping.isMemberAbsent(owner, canonicalMethod))) {
            return;
        }
        java.util.Set<String> classNames = new java.util.LinkedHashSet<String>();
        if (mapping != null) {
            classNames.addAll(mapping.classNameCandidates(owner));
        }
        classNames.add(owner.canonicalName());

        java.util.Set<String> methodNames = new java.util.LinkedHashSet<String>();
        java.util.Set<String> descriptors = new java.util.LinkedHashSet<String>();
        if (mapping != null) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, canonicalMethod)) {
                methodNames.add(candidate.name());
                if (candidate.descriptor() != null && !candidate.descriptor().isEmpty()) {
                    descriptors.add(candidate.descriptor());
                }
            }
        }
        if (methodNames.isEmpty()) {
            methodNames.add(canonicalMethod);
        }
        for (String fallback : fallbackDescriptors) {
            descriptors.add(fallback);
        }

        for (String className : classNames) {
            for (String methodName : methodNames) {
                for (String descriptor : descriptors) {
                    registerInputBlock(instrumentation, asmLoader, className, methodName,
                            descriptor, options);
                }
            }
        }
    }

    /** 输入短路的行为开关（避免为每个注入点写一串布尔实参）。 */
    private static final class InputOptions {
        /** 只短路。 */
        static final InputOptions NONE = new InputOptions(false, false, false);
        /** 短路前把首个数值形参转发进滚轮累加器。 */
        static final InputOptions FORWARD_WHEEL = new InputOptions(true, false, false);
        /** 把首个布尔形参强制置 false 后继续执行（键盘绑定无法整条短路）。 */
        static final InputOptions FORCE_FALSE = new InputOptions(false, true, false);
        /** 短路返回前清零实例整型字段（MouseHelper 的增量缓存）。 */
        static final InputOptions ZERO_DELTAS = new InputOptions(false, false, true);

        final boolean forwardWheel;
        final boolean forceFalse;
        final boolean zeroDeltas;

        private InputOptions(boolean forwardWheel, boolean forceFalse, boolean zeroDeltas) {
            this.forwardWheel = forwardWheel;
            this.forceFalse = forceFalse;
            this.zeroDeltas = zeroDeltas;
        }
    }

    /** {@code setIngameFocus} 的运行期名字按映射表解析（见 {@code installInputBlocks}）。 */

    private static final String GAMEPLAY_HOOK_OWNER = "dev/nocturne/client/bootstrap/GameplayHook";

    /** 注册结果：失败 / 已挂转换器等类加载 / 已对当前已加载类完成改写。 */
    static final int HOOK_FAILED = 0;
    static final int HOOK_REGISTERED = 1;
    static final int HOOK_WOVEN = 2;

    /**
     * 注册结果是否算「已接线」。
     *
     * <p>premain 阶段目标类通常尚未加载，转换器只是挂在注入链上（{@link #HOOK_REGISTERED}）；
     * 这正是常态，必须算作已接线。只有 {@link #HOOK_FAILED}（已加载却改不动）才是不可用。
     */
    static boolean hookWired(int state) {
        return state >= HOOK_REGISTERED;
    }

    /** {@code EntityRenderDispatcher#shouldRender(Entity, Frustum, double, double, double)Z} 规范签名。 */
    private static final String SHOULD_RENDER_DESCRIPTOR =
            "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z";
    /** 1.21.4–1.21.8 的 entity-first render 重载；映射表只登记 state 重载时也必须注册。 */
    private static final String ENTITY_RENDER_DESCRIPTOR =
            "(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
    /** 26.x EntityRenderDispatcher#submit 的状态绘制签名。 */
    private static final String SUBMIT_RENDER_DESCRIPTOR =
            "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
                    + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;)V";
    /** {@code Camera#getMaxZoom(F)F}（1.16.5–1.21.4 是 {@code (D)D}，那些版本表里有真实签名）。 */
    private static final String CAMERA_MAX_ZOOM_DESCRIPTOR = "(F)F";
    /** {@code Camera#setup(BlockGetter,Entity,boolean,boolean,float)} 的现代规范签名。 */
    private static final String CAMERA_SETUP_DESCRIPTOR =
            "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V";
    /** DeltaTracker#getGameTimeDeltaTicks：1.20.2+ 是 {@code ()F}，26.x 改成 {@code ()D}。 */
    private static final String TIMER_DESCRIPTOR = "()F|()D";
    /** {@code ItemInHandRenderer#applyItemArmTransform(PoseStack,HumanoidArm,F)V}（1.14.4+）。 */
    private static final String APPLY_ITEM_ARM_DESCRIPTOR =
            "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V";
    /** {@code BlockRenderDispatcher#renderBatched(BlockState,BlockPos,BlockAndTintGetter,PoseStack,...)V}。 */
    private static final String RENDER_BATCHED_DESCRIPTOR =
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/BlockAndTintGetter;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLjava/util/List;)V";
    /** 26.x ModelBlockRenderer#tesselateBlock；BlockState 第 7 参、BlockPos 第 6 参。 */
    private static final String TESSELATE_BLOCK_DESCRIPTOR =
            "(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFF"
                    + "Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V";
    /**
     * {@code EntityRenderer#renderWorld(FJ)V}：1.8.9/1.12.2 世界绘制尾点。
     *
     * <p>1.14.4+ 世界绘制移到 {@code LevelRenderer#renderLevel(...)}，本钩子在那里显式不可用
     * （Phase 1 的 3D 后端也只有固定管线）。
     */
    private static final String RENDER_WORLD_DESCRIPTOR = "(FJ)V";
    /** {@code EntityRenderer#setupCameraTransform(FI)V}：世界相机矩阵的建立点/捕获点。 */
    private static final String SETUP_CAMERA_DESCRIPTOR = "(FI)V";
    /** 目标类 → 已注册转换器；重定义时必须重放完整链，避免后一个钩子覆盖前一个。 */
    private static final java.util.Map<String, java.util.List<ClassFileTransformer>> GAMEPLAY_TRANSFORMERS =
            new java.util.HashMap<String, java.util.List<ClassFileTransformer>>();
    /** 绘制钩子转换器；自销毁时解绑（解绑先于清状态）。 */
    private static final java.util.List<ClassFileTransformer> GUI_TRANSFORMERS =
            java.util.Collections.synchronizedList(new java.util.ArrayList<ClassFileTransformer>());
    /** 本会话的插桩句柄；自销毁解绑转换器时使用。 */
    private static volatile Instrumentation activeInstrumentation;
    /** bootstrap 桥是否已装成功：失败重试时不得重复导出/追加搜索路径。 */
    private static volatile boolean bootstrapBridgeInstalled;

    /** 桥 jar 内的版本资源路径；用于阻止「同进程新旧 jar 混装」（见 installBootstrapBridge）。 */
    static final String BRIDGE_VERSION_ENTRY = "nocturne-bootstrap/bridge.version";
    /** 参与桥版本指纹的类资源：任何一个变化都必须让同进程旧桥被拒绝。 */
    private static final String[] BRIDGE_FINGERPRINT_RESOURCES = {
            "dev/nocturne/agent/GuiDrawHook.class",
            "nocturne-bootstrap/KeySink.class",
            "nocturne-bootstrap/GameplaySink.class",
            "nocturne-bootstrap/LegacyMouse.class",
            "dev/nocturne/client/runtime/FrameDispatcher.class",
            "dev/nocturne/client/runtime/FrameListener.class",
            "dev/nocturne/client/runtime/InputBlock.class",
            "dev/nocturne/client/runtime/ScrollState.class",
            "nocturne-bootstrap/GameplayHook.class",
            "nocturne-bootstrap/GameplayHook$Sink.class",
    };

    /** mod 形态只导出交付 jar 中没有顶层副本的五个类，避免与现有运行时类重复定义。 */
    private static final String[][] MOD_BRIDGE_ENTRIES = {
            {"nocturne-bootstrap/KeySink.class", "dev/nocturne/bootstrap/KeySink.class"},
            {"nocturne-bootstrap/GameplaySink.class", "dev/nocturne/bootstrap/GameplaySink.class"},
            {"nocturne-bootstrap/LegacyMouse.class", "dev/nocturne/bootstrap/LegacyMouse.class"},
            {"nocturne-bootstrap/GameplayHook.class",
                    "dev/nocturne/client/bootstrap/GameplayHook.class"},
            {"nocturne-bootstrap/GameplayHook$Sink.class",
                    "dev/nocturne/client/bootstrap/GameplayHook$Sink.class"},
    };

    /** 测试用：清掉「桥已装」标记，使下一次 installBootstrapBridge 真正执行。 */
    static void resetBootstrapBridgeForTests() {
        bootstrapBridgeInstalled = false;
    }
    /** 帧钩子注册是否已完成（含"判定为 SDL 栈、不注册"的终态结论）。 */
    private static volatile boolean frameHookInstalled;
    /** 叠加层是否已完成安装（含"无 Instrumentation、已放弃"的终态结论）。 */
    private static volatile boolean overlayInstalled;
    /** 每个已加载目标类最近一次成功写入的字节；后续钩子据此链式修改，避免 redefine 后再 retransform。 */
    private static final java.util.Map<Class<?>, byte[]> GAMEPLAY_BYTES =
            new java.util.WeakHashMap<Class<?>, byte[]>();
    /** 游戏事件转换器是否已注册；premain 提前注册后不得重复挂链。 */
    private static volatile boolean gameplayCallbacksRegistered;

    /**
     * 启动期提前注册游戏事件转换器。
     *
     * <p>26.3 Fabric 的 {@code LocalPlayer}/{@code Minecraft} 在 attach 时已被 Mixin 追加接口，
     * {@code redefineClasses} 无法完成；在类首次定义前注册才是可靠时机。
     */
    private static void registerEarlyGameplayHooks(Instrumentation instrumentation) {
        if (gameplayCallbacksRegistered) {
            return;
        }
        EmbeddedAsmLoader asmLoader = EmbeddedAsmLoader.create();
        if (asmLoader == null) {
            log("embedded ASM unavailable; early gameplay hooks skipped");
            return;
        }
        installGameplayHooks(instrumentation, asmLoader);
        gameplayCallbacksRegistered = true;
        log("early gameplay hooks registered before game classes load");
    }

    /** 安装全部游戏事件入口；单个目标缺失不影响其它入口。 */
    private static void installGameplayHooks(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader) {
        if (gameplayCallbacksRegistered) {
            log("gameplay callbacks already registered early; skipping repeat");
            return;
        }
        gameplayCallbacksRegistered = true;
        // H1：本地玩家 tick 前置。传 this 供事件汇过滤，避免父类钩子把其它实体当成本地玩家。
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.LOCAL_PLAYER,
                "tick", "()V", "playerTickPre", "Z", false, true);
        // H2：位置状态提交前；pre 的修改由事件汇写回玩家。
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.LOCAL_PLAYER,
                "sendPosition", "()V", "motionPre", "V", false, true);
        // 每 tick 的物理输入已合成完毕；头部捕获 this，末尾无参消费，不读取被裁掉的形参槽。
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.KEYBOARD_INPUT,
                "tick", "()V", "inputTick", "V", true, true);
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.MINECRAFT,
                "setScreen", "(Lnet/minecraft/client/gui/screens/Screen;)V|(Lnet/minecraft/client/gui/GuiScreen;)V",
                "screenOpen", "Z", false, false);
        // 26.x 的屏幕切换走 Gui.setScreen(Screen)：Minecraft 侧没有 setScreen（映射 absent），
        // 26.x 以前 Gui 没有这个方法（absent）。两者按版本互斥，不会重复投递 ScreenEvent。
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.HUD,
                "setScreen", "(Lnet/minecraft/client/gui/screens/Screen;)V",
                "screenOpen", "Z", false, false);
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.CLIENT_LEVEL,
                "addEntity", "(Lnet/minecraft/world/entity/Entity;)V|(ILnet/minecraft/world/entity/Entity;)V",
                "entityJoin", "V", false, false);
        // H3/H4：事件返回替换包，null 取消原发送/接收。
        registerPacket(instrumentation, asmLoader, "send",
                "(Lnet/minecraft/network/protocol/Packet;)V", "packetSend", 0);
        registerPacket(instrumentation, asmLoader, "channelRead0",
                "(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
                "packetReceive", 1);
        // H5：post 在头部捕获实参、返回点消费；pre 取消时清除捕获，不产生 post。
        registerGate(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MULTI_PLAYER_GAME_MODE, "attack",
                "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
                "attackPost", "V", true, false);
        registerGate(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MULTI_PLAYER_GAME_MODE, "attack",
                "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
                "attack", "Z", false, false);
        registerGate(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MULTI_PLAYER_GAME_MODE, "startDestroyBlock",
                "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
                "destroyStart", "Z", false, false);
        registerGate(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MULTI_PLAYER_GAME_MODE, "continueDestroyBlock",
                "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
                "destroyContinue", "Z", false, false);
        registerGate(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MULTI_PLAYER_GAME_MODE, "stopDestroyBlock",
                "()V", "destroyStop", "V", false, false);
        boolean destroyBlockWired = registerGate(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.MULTI_PLAYER_GAME_MODE, "destroyBlock",
                "(Lnet/minecraft/core/BlockPos;)Z|(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
                "destroyBlock", "Z", false, false);
        publishHookState("destroyBlock", destroyBlockWired,
                destroyBlockWired ? null : "destroyBlock has no usable hook target");
        registerMoveHooks(instrumentation, asmLoader);
        registerEntityRenderHooks(instrumentation, asmLoader);
        registerXrayHooks(instrumentation, asmLoader);
        registerWorldRenderHooks(instrumentation, asmLoader);
        registerTimerHooks(instrumentation, asmLoader);
        registerCameraHooks(instrumentation, asmLoader);
        registerHandHooks(instrumentation, asmLoader);
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.GAME_RENDERER,
                "setupFog", "()V", "noFog", "Z", false, false);
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.GAME_RENDERER,
                "hurtCamera", "()V", "noHurtCamera", "Z", false, false);
        // 26.1+ 的受伤镜头位移在 GameRenderer#bobHurt(CameraRenderState,PoseStack)；旧版仍是
        // hurtCamera()。两条入口都按方法存在性注册，不写版本分支。
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.GAME_RENDERER,
                "bobHurt",
                "(Lnet/minecraft/client/renderer/state/level/CameraRenderState;"
                        + "Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                "noHurtCamera", "Z", false, false);
        // H6：26.x 的 startAttack 返回 boolean，旧版两者均返回 void。
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.MINECRAFT,
                "startAttack", "()V|()Z", "leftClick", "Z", false, false);
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.MINECRAFT,
                "startUseItem", "()V", "useItem", "Z", false, false);
        // H7/H8：旧签名直接转发基本类型，新签名把游戏事件记录擦成 Object。
        registerGate(instrumentation, asmLoader,
                dev.nocturne.client.mapping.ClassType.KEYBOARD_HANDLER, "keyPress",
                "(JIIII)V|(JILnet/minecraft/client/input/KeyEvent;)V",
                "key", "Z", false, false);
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER,
                "onPress", "(JIII)V", "mouse", "Z", false, false);
        registerGate(instrumentation, asmLoader, dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER,
                "onButton", "(JLnet/minecraft/client/input/MouseButtonInfo;I)V",
                "mouse", "Z", false, false);
        // 自销毁顺序：先解绑转换器，再由分发器清空监听器/绘制汇（见 FrameDispatcher.clear）。
        registerTransformerRelease();
    }

    /**
     * 第一人称手臂变换入口；参数原样交给 HandView。
     *
     * <p>表内可能没有描述符（26.x 恒等映射只记名字）：此时先按 {@code resolveDescriptor} 从已加载
     * 类里取真实签名，仍取不到就退回规范描述符。**绝不静默 continue**——旧实现遇到
     * {@code descriptor()==null} 直接跳过，HandView/CameraClip 在所有版本都是死路径，模块却显示 ON。
     */
    private static void registerHandHooks(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader) {
        // 26.x 把第一人称手部渲染拆到 FirstPersonHandsAndItemsRenderer，方法名与描述符与旧类一致；
        // 两个都试，映射表标记为 absent 的版本跳过。
        dev.nocturne.client.mapping.ClassType[] owners = {
                dev.nocturne.client.mapping.ClassType.FIRST_PERSON_HANDS_AND_ITEMS_RENDERER,
                dev.nocturne.client.mapping.ClassType.ITEM_IN_HAND_RENDERER,
        };
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        boolean wired = false;
        boolean tried = false;
        for (dev.nocturne.client.mapping.ClassType owner : owners) {
            if (mapping.isClassAbsent(owner)) {
                continue;
            }
            for (String className : classNameCandidates(mapping, owner)) {
                for (dev.nocturne.client.mapping.MethodCandidate candidate
                        : mapping.methodCandidates(owner, "applyItemArmTransform")) {
                    tried = true;
                    String descriptor = candidate.descriptor();
                    if (descriptor == null || descriptor.isEmpty()) {
                        descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                                APPLY_ITEM_ARM_DESCRIPTOR);
                    }
                    if (descriptor == null && mapping.isIdentity()) {
                        // 未混淆构建：规范描述符就是运行期描述符。
                        descriptor = APPLY_ITEM_ARM_DESCRIPTOR;
                    }
                    if (descriptor == null) {
                        log("hand transform hook: no descriptor for " + className + "."
                                + candidate.name() + " (mapping face missing)");
                        continue;
                    }
                    ClassFileTransformer transformer = asmLoader.createGateTransformer(className,
                            candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER,
                            "handTransform", "V", false, false);
                    int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer, className,
                            candidate.name(), descriptor, "handTransform");
                    wired |= state >= HOOK_REGISTERED;
                }
            }
        }
        if (wired) {
            publishHookState("handTransform", true, null);
        } else {
            publishHookState("handTransform", false, tried
                    ? "FirstPersonHandsAndItemsRenderer/ItemInHandRenderer#applyItemArmTransform"
                            + " has no usable descriptor"
                    : "FirstPersonHandsAndItemsRenderer/ItemInHandRenderer#applyItemArmTransform"
                            + " missing from the mapping table");
            log("hand transform hook unavailable: "
                    + "FirstPersonHandsAndItemsRenderer/ItemInHandRenderer#applyItemArmTransform");
        }
    }

    /**
     * 26.1+ 的透视投影入口。先确认目标类在当前游戏里存在，再注册；旧版本没有这个类时
     * 明确标记不可用，覆盖层保持真实宽高比，不会出现「只把 ESP 拉歪」的假效果。
     */
    private static void registerAspectRatioHook(Instrumentation instrumentation,
                                                EmbeddedAsmLoader asmLoader) {
        String className = "net.minecraft.client.renderer.Projection";
        String method = "getMatrix";
        String descriptor = "(Lorg/joml/Matrix4f;)Lorg/joml/Matrix4f;";
        boolean present = findLoadedClass(instrumentation, className) != null;
        if (!present) {
            ClassLoader loader = cachedGameLoader;
            if (loader == null) {
                loader = gameClassLoader(instrumentation);
            }
            if (loader != null) {
                present = loader.getResource("net/minecraft/client/renderer/Projection.class") != null;
            }
        }
        if (!present) {
            String reason = "Projection#getMatrix requires Minecraft 26.1+";
            publishHookState("aspectRatio", false, reason);
            log("aspect ratio hook unavailable: " + reason);
            return;
        }
        ClassFileTransformer transformer = asmLoader.createProjectionMatrixTransformer(
                className, method, descriptor, GAMEPLAY_HOOK_OWNER, "aspectProjection");
        int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer,
                className, method, descriptor, "aspectProjection");
        if (state >= HOOK_REGISTERED) {
            publishHookState("aspectRatio", true, null);
            log("aspect ratio hook " + (state == HOOK_WOVEN ? "woven: " : "registered: ")
                    + className + "." + method + descriptor);
        } else {
            String reason = "Projection#getMatrix could not be woven";
            publishHookState("aspectRatio", false, reason);
            log("aspect ratio hook unavailable: " + reason);
        }
    }

    /**
     * 26.1+ 的光照图渲染入口；Filter 的 LightMap 模式在这里清空纹理并取消原渲染。
     * 能力状态在第一次真实回调后才标记 wired，避免注册成功但描述符未命中时假成功。
     */
    private static void registerFilterLightmapHook(Instrumentation instrumentation,
                                                   EmbeddedAsmLoader asmLoader) {
        String className = "net.minecraft.client.renderer.Lightmap";
        String method = "render";
        String descriptor = "(Lnet/minecraft/client/renderer/state/LightmapRenderState;)V";
        boolean present = findLoadedClass(instrumentation, className) != null;
        if (!present) {
            ClassLoader loader = cachedGameLoader;
            if (loader == null) {
                loader = gameClassLoader(instrumentation);
            }
            if (loader != null) {
                present = loader.getResource("net/minecraft/client/renderer/Lightmap.class") != null;
            }
        }
        if (!present) {
            String reason = "Lightmap#render requires Minecraft 26.1+";
            publishHookState("filterLightmap", false, reason);
            log("filter lightmap hook unavailable: " + reason);
            return;
        }
        ClassFileTransformer transformer = asmLoader.createGateTransformer(className, method,
                descriptor, GAMEPLAY_HOOK_OWNER, "filterLightmap", "Z", false, true);
        int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer,
                className, method, descriptor, "filterLightmap");
        if (state >= HOOK_REGISTERED) {
            publishHookState("filterLightmap", false,
                    "registered; waiting for first Lightmap#render call");
            log("filter lightmap hook " + (state == HOOK_WOVEN ? "woven: " : "registered: ")
                    + className + "." + method + descriptor);
        } else {
            String reason = "Lightmap#render could not be woven";
            publishHookState("filterLightmap", false, reason);
            log("filter lightmap hook unavailable: " + reason);
        }
    }

    /**
     * 26.1+ 的天空状态入口：在 {@code extractRenderState} 返回点替换 skyColor。
     * 第一次真实回调后才标记 wired，避免类存在但签名变化时把色带降级误报成真实天空。
     */
    private static void registerCustomSkyHook(Instrumentation instrumentation,
                                              EmbeddedAsmLoader asmLoader) {
        String className = "net.minecraft.client.renderer.SkyRenderer";
        String method = "extractRenderState";
        String descriptor = "(Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/Camera;"
                + "Lnet/minecraft/client/renderer/state/level/SkyRenderState;)V";
        boolean present = findLoadedClass(instrumentation, className) != null;
        if (!present) {
            ClassLoader loader = cachedGameLoader;
            if (loader == null) {
                loader = gameClassLoader(instrumentation);
            }
            if (loader != null) {
                present = loader.getResource("net/minecraft/client/renderer/SkyRenderer.class") != null;
            }
        }
        if (!present) {
            String reason = "SkyRenderer#extractRenderState requires Minecraft 26.1+";
            publishHookState("customSky", false, reason);
            log("custom sky hook unavailable: " + reason);
            return;
        }
        ClassFileTransformer transformer = asmLoader.createSkyStateTransformer(className, method,
                descriptor, GAMEPLAY_HOOK_OWNER, "skyStateBegin", "skyStateEnd", 4);
        int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer,
                className, method, descriptor, "skyStateEnd");
        if (state >= HOOK_REGISTERED) {
            publishHookState("customSky", false,
                    "registered; waiting for first SkyRenderer#extractRenderState call");
            log("custom sky hook " + (state == HOOK_WOVEN ? "woven: " : "registered: ")
                    + className + "." + method + descriptor);
        } else {
            String reason = "SkyRenderer#extractRenderState could not be woven";
            publishHookState("customSky", false, reason);
            log("custom sky hook unavailable: " + reason);
        }
    }

    /** Camera#getMaxZoom 的返回点缩放；CameraClip 不依赖版本条件。 */
    private static void registerCameraHooks(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader) {
        dev.nocturne.client.mapping.ClassType owner = dev.nocturne.client.mapping.ClassType.CAMERA;
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        boolean wired = false;
        boolean tried = false;
        for (String className : classNameCandidates(mapping, owner)) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "getMaxZoom")) {
                tried = true;
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            CAMERA_MAX_ZOOM_DESCRIPTOR);
                }
                if (descriptor == null && mapping.isIdentity()) {
                    descriptor = CAMERA_MAX_ZOOM_DESCRIPTOR;
                }
                if (descriptor == null) {
                    log("camera zoom hook: no descriptor for " + className + "."
                            + candidate.name() + " (mapping face missing)");
                    continue;
                }
                ClassFileTransformer transformer = asmLoader.createFloatReturnTransformer(className,
                        candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER, "cameraZoom");
                int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer, className,
                        candidate.name(), descriptor, "cameraZoom");
                wired |= state >= HOOK_REGISTERED;
            }
        }
        if (wired) {
            publishHookState("cameraZoom", true, null);
        } else {
            publishHookState("cameraZoom", false, tried
                    ? "Camera#getMaxZoom has no usable descriptor"
                    : "Camera#getMaxZoom missing from the mapping table");
            log("camera zoom hook unavailable: " + owner.canonicalName() + "#getMaxZoom");
        }

        // setup 的 RETURN 处可能裁掉 this 局部槽：方法头捕获相机，末尾用无参 cameraEnd 消费。
        boolean alignedWired = false;
        boolean setupTried = false;
        for (String className : classNameCandidates(mapping, owner)) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "setup")) {
                setupTried = true;
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            CAMERA_SETUP_DESCRIPTOR);
                }
                if (descriptor == null && mapping.isIdentity()) {
                    descriptor = CAMERA_SETUP_DESCRIPTOR;
                }
                if (descriptor == null) {
                    log("camera aligned hook: no descriptor for " + className + "."
                            + candidate.name() + " (mapping face missing)");
                    continue;
                }
                ClassFileTransformer transformer = asmLoader.createInputTickTransformer(className,
                        candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER, "cameraBegin", "cameraEnd");
                int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer,
                        className, candidate.name(), descriptor, "cameraBegin");
                alignedWired |= state >= HOOK_REGISTERED;
                if (state == HOOK_WOVEN) {
                    log("camera aligned hook woven: " + className + "." + candidate.name()
                            + descriptor + " -> cameraBegin + cameraEnd");
                }
            }
        }
        publishHookState("cameraAligned", alignedWired, alignedWired ? null : setupTried
                ? "Camera#setup begin/end hook pair is incomplete"
                : "Camera#setup missing from the mapping table");
        if (!alignedWired) {
            log("camera aligned hook unavailable: " + owner.canonicalName() + "#setup");
        }
    }

    /**
     * 现代 DeltaTracker 是否是接口（1.21+）。
     *
     * <p>判据用映射表语义而不是类名：这些版本同时存在 {@code getGameTimeDeltaTicks} 与
     * {@code getGameTimeDeltaPartialTick}，而 1.16.5/1.20.1 的两个方法在表里都是 absent。
     * 接口方法没有方法体，织入只会得到「注册成功、永不生效」的假 woven。
     */
    static boolean timerHookTargetsInterface(dev.nocturne.client.mapping.Mapping mapping) {
        dev.nocturne.client.mapping.ClassType owner =
                dev.nocturne.client.mapping.ClassType.DELTA_TRACKER;
        return !mapping.isMemberAbsent(owner, "getGameTimeDeltaTicks")
                && !mapping.isMemberAbsent(owner, "getGameTimeDeltaPartialTick");
    }

    /** 现代 DeltaTracker 的 tick 增量在返回点缩放，旧版 Timer 走字段（见 GameBridge.setTimerSpeed）。 */
    private static void registerTimerHooks(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader) {
        dev.nocturne.client.mapping.ClassType owner = dev.nocturne.client.mapping.ClassType.DELTA_TRACKER;
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        // 1.21+ 的 DeltaTracker 是接口：getGameTimeDeltaTicks 在接口上没有方法体，
        // 织入它只会得到"注册成功、永不生效"的假 woven。真正可用的是实现类的 msPerTick 字段，
        // 由 GameBridge.setTimerSpeed 负责；这里显式登记 hook 不可用。
        if (timerHookTargetsInterface(mapping)) {
            publishHookState("timer", false,
                    "DeltaTracker is an interface on this version; timer speed uses Timer.msPerTick");
            log("timer delta hook unavailable: " + owner.canonicalName()
                    + " is an interface; timer speed falls back to Timer.msPerTick");
            return;
        }
        java.util.Set<String> classNames = new java.util.LinkedHashSet<String>(
                mapping.classNameCandidates(owner));
        classNames.add(owner.canonicalName());
        boolean wired = false;
        for (String className : classNames) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "getGameTimeDeltaTicks")) {
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    // 26.x 表只有名字；与其余 8 个钩子一样从已加载类反射出真实描述符，
                    // 否则 timerScale 永远注册不上（面板显示可用、实际毫无效果）。
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            TIMER_DESCRIPTOR);
                }
                if (descriptor == null && mapping.isIdentity()) {
                    descriptor = "()F";
                }
                if (descriptor == null) {
                    log("timer hook: no descriptor for " + className + "." + candidate.name()
                            + " (mapping face missing)");
                    continue;
                }
                ClassFileTransformer transformer = asmLoader.createFloatReturnTransformer(
                        className, candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER, "timerScale");
                // 类未加载时只是挂上转换器（HOOK_REGISTERED），必须算作已接线；只有
                // HOOK_FAILED（目标已加载却改不动）才是不可用。旧实现把等待织入的常态误判成失败。
                wired |= hookWired(registerGameplayTransformerState(instrumentation, asmLoader, transformer,
                        className, candidate.name(), descriptor, "timerScale"));
            }
        }
        if (!wired) {
            publishHookState("timer", false, "DeltaTracker timer hook has no usable method");
            log("timer delta hook unavailable: " + owner.canonicalName());
        } else {
            publishHookState("timer", true, null);
        }
    }

    /** XRay 在真实方块渲染入口按 BlockState 决定是否剔除；26.x 使用 ModelBlockRenderer。 */
    private static void registerXrayHooks(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader) {
        dev.nocturne.client.mapping.ClassType[] owners = {
                dev.nocturne.client.mapping.ClassType.BLOCK_RENDER_DISPATCHER,
                dev.nocturne.client.mapping.ClassType.MODEL_BLOCK_RENDERER
        };
        String[] methods = {"renderBatched", "tesselateBlock"};
        String[] fallbacks = {RENDER_BATCHED_DESCRIPTOR, TESSELATE_BLOCK_DESCRIPTOR};
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        boolean wired = false;
        boolean sawMethod = false;
        for (int ownerIndex = 0; ownerIndex < owners.length; ownerIndex++) {
            dev.nocturne.client.mapping.ClassType owner = owners[ownerIndex];
            for (String className : classNameCandidates(mapping, owner)) {
                for (dev.nocturne.client.mapping.MethodCandidate candidate
                        : mapping.methodCandidates(owner, methods[ownerIndex])) {
                    sawMethod = true;
                    String descriptor = candidate.descriptor();
                    if (descriptor == null || descriptor.isEmpty()) {
                        descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                                fallbacks[ownerIndex]);
                    }
                    if (descriptor == null && mapping.isIdentity()) {
                        descriptor = fallbacks[ownerIndex];
                    }
                    if (descriptor == null) {
                        log("xray block hook: no descriptor for " + className + "."
                                + candidate.name() + " (mapping face missing)");
                        continue;
                    }
                    // renderBatched 是前两参，tesselateBlock 是第 7/6 参；按类型定位，不写版本分支。
                    int stateIndex = descriptorArgumentIndex(descriptor,
                            typeInternalNames(dev.nocturne.client.mapping.ClassType.BLOCK_STATE));
                    int posIndex = descriptorArgumentIndex(descriptor,
                            typeInternalNames(dev.nocturne.client.mapping.ClassType.BLOCK_POS));
                    if (stateIndex < 0) {
                        log("xray block hook: no BlockState parameter in " + className + "."
                                + candidate.name() + descriptor + " (ore boxes only)");
                        continue;
                    }
                    if (posIndex < 0) {
                        posIndex = stateIndex == 0 ? 1 : 0;
                    }
                    ClassFileTransformer transformer = asmLoader.createFirstArgumentGateTransformer(
                            className, candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER, "xrayBlock",
                            stateIndex, posIndex);
                    int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer,
                            className, candidate.name(), descriptor, "xrayBlock");
                    wired |= state >= HOOK_REGISTERED;
                }
            }
        }
        if (wired) {
            publishHookState("xrayBlock", true, null);
        } else {
            String reason = sawMethod
                    ? "block tessellation entry has no usable BlockState/BlockPos descriptor"
                    : "BlockRenderDispatcher/ModelBlockRenderer tessellation entry missing";
            publishHookState("xrayBlock", false, reason);
            log("xray block culling unavailable on this version (" + reason
                    + "); Xray falls back to ore boxes only");
        }
    }

    /**
     * 世界空间 3D 渲染钩子：{@code EntityRenderer#renderWorld(FJ)V} 的每个 RETURN 之前调用
     * {@code GameplayHook.worldRender3D()}，入口先调用 {@code worldRender3DBegin(F)}。
     *
     * <p>选择返回点而不是方法头：世界几何已经画进深度缓冲，覆盖物能被地形正确遮挡，也不会被
     * 随后绘制的世界内容覆盖。{@code partialTicks} 在入口捕获，不依赖 Timer 映射或尾部局部槽。
     *
     * <p>能力登记是显式的：类/成员在表里标 {@code absent}（1.14.4+ 世界绘制在
     * {@code LevelRenderer#renderLevel}）时不注册任何转换器，直接登记 {@code world3d} 不可用并
     * 给出原因——不会出现「日志说织入、实际没有」。
     */
    private static void registerWorldRenderHooks(Instrumentation instrumentation,
                                                 EmbeddedAsmLoader asmLoader) {
        dev.nocturne.client.mapping.ClassType owner =
                dev.nocturne.client.mapping.ClassType.ENTITY_RENDERER;
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        if (mapping.isClassAbsent(owner) || mapping.isMemberAbsent(owner, "renderWorld")) {
            String reason = "EntityRenderer#renderWorld absent on this version"
                    + " (1.14.4+ renders through LevelRenderer#renderLevel;"
                    + " Phase 1 implements only the 1.8.9 GL11 3D backend)";
            publishHookState("world3d", false, reason);
            log("world 3d unavailable: " + reason);
            return;
        }
        boolean wired = false;
        boolean tried = false;
        boolean woven = false;
        boolean registeredOnly = false;
        String wovenAt = null;
        String registeredAt = null;
        for (String className : classNameCandidates(mapping, owner)) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "renderWorld")) {
                tried = true;
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            RENDER_WORLD_DESCRIPTOR);
                }
                if (descriptor == null && mapping.isIdentity()) {
                    descriptor = RENDER_WORLD_DESCRIPTOR;
                }
                if (descriptor == null) {
                    log("world 3d hook: no descriptor for " + className + "." + candidate.name()
                            + " (mapping face missing)");
                    continue;
                }
                String target = className + "." + candidate.name() + descriptor;
                ClassFileTransformer transformer = asmLoader.createWorldRenderTransformer(
                        className, candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER,
                        "worldRender3DBegin", "worldRender3D");
                int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer, className,
                        candidate.name(), descriptor, "worldRender3D");
                if (state == HOOK_WOVEN) {
                    woven = true;
                    wovenAt = target;
                } else if (state == HOOK_REGISTERED) {
                    registeredOnly = true;
                    registeredAt = target;
                }
                wired |= state >= HOOK_REGISTERED;
            }
        }
        // 世界相机矩阵由 setupCameraTransform 建立；renderWorldPass 尾部已把它重置为单位阵。
        // 在 setupCameraTransform 的返回点捕获，尾部绘制时复用；捕获本身不绘制。
        boolean captureWired = false;
        boolean captureRegistered = false;
        String captureAt = null;
        for (String className : classNameCandidates(mapping, owner)) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "setupCameraTransform")) {
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            SETUP_CAMERA_DESCRIPTOR);
                }
                if (descriptor == null && mapping.isIdentity()) {
                    descriptor = SETUP_CAMERA_DESCRIPTOR;
                }
                if (descriptor == null) {
                    continue;
                }
                ClassFileTransformer capture = asmLoader.createWorldRenderTransformer(
                        className, candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER,
                        "worldRender3DCaptureBegin", "worldRender3DCapture");
                int captureState = registerGameplayTransformerState(instrumentation, asmLoader, capture,
                        className, candidate.name(), descriptor, "worldRender3DCapture");
                if (captureState == HOOK_WOVEN) {
                    captureWired = true;
                    captureAt = className + "." + candidate.name() + descriptor;
                } else if (captureState == HOOK_REGISTERED) {
                    captureRegistered = true;
                }
            }
        }
        if (captureWired) {
            log("world 3d matrix capture woven: " + captureAt);
        } else if (captureRegistered) {
            log("world 3d matrix capture registered (target class not loaded yet)");
        } else {
            log("world 3d matrix capture unavailable; falling back to camera approximation");
        }
        if (wired) {
            publishHookState("world3d", true, null);
            if (woven) {
                log("world 3d hook woven: " + wovenAt + " -> matrixCapture+draw");
            }
            if (registeredOnly) {
                // 类尚未加载：转换器已挂链，但这一行不是「已织入」——真机日志里必须能区分。
                log("world 3d hook registered (target class not loaded yet): "
                        + registeredAt);
            }
        } else {
            String reason = tried
                    ? "EntityRenderer#renderWorld has no usable descriptor"
                    : "EntityRenderer#renderWorld missing from the mapping table";
            publishHookState("world3d", false, reason);
            log("world 3d unavailable: " + reason);
        }
    }

    /**
     * 实体渲染钩子：门控（NoRender/YSM）与 Chams 分开接线，各自做能力登记。
     *
     * <ul>
     *   <li><b>门控</b>走 {@code shouldRender(Entity,Frustum,DDD)Z}：1.21.4+ 每个映射表都有，
     *       而且首参一直是真正的 {@code Entity}；1.21.9+/26.x 连 {@code render} 都 absent，
     *       这是唯一还能拿到实体的入口。</li>
     *   <li><b>Chams</b>在旧版挂 entity-first 的 {@code render(...)}；1.21.5–1.21.8 同时存在
     *       state 与 entity 两种重载，启动期也必须注册 canonical entity 描述符，不能只看表里的 state。
     *       1.21.9+ 改为 {@code extractEntity} 建立 state→entity 身份关联，再在 {@code submit}
     *       调用普通 pre/post。任何情况下都不把 state 本身当 Entity 传给模块。</li>
     * </ul>
     */
    private static void registerEntityRenderHooks(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader) {
        dev.nocturne.client.mapping.ClassType owner =
                dev.nocturne.client.mapping.ClassType.ENTITY_RENDER_DISPATCHER;
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        boolean gateWired = false;
        boolean chamsWired = false;
        boolean stateGeneration = false;
        boolean sawRender = false;
        boolean sawRenderDescriptor = false;
        boolean renderMappingEmpty = false;
        for (String className : classNameCandidates(mapping, owner)) {
            // 1) shouldRender：每个 1.21.4+ 表都有，首参是 Entity。
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "shouldRender")) {
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            SHOULD_RENDER_DESCRIPTOR);
                }
                if (descriptor == null && mapping.isIdentity()) {
                    descriptor = SHOULD_RENDER_DESCRIPTOR;
                }
                if (descriptor == null || !firstParameterIsEntity(mapping, descriptor)) {
                    // 表里的描述符可能已过版本（26.3 的 shouldRender 是 6 参）：改用运行期真实描述符。
                    for (String real : descriptorsFor(instrumentation, className, candidate.name(),
                            null, SHOULD_RENDER_DESCRIPTOR)) {
                        if (!firstParameterIsEntity(mapping, real)) {
                            continue;
                        }
                        ClassFileTransformer gate = asmLoader.createFirstArgumentGateTransformer(
                                className, candidate.name(), real, GAMEPLAY_HOOK_OWNER,
                                "entityRenderGate");
                        gateWired |= registerGameplayTransformerState(instrumentation, asmLoader, gate, className,
                                candidate.name(), real, "entityRenderGate") >= HOOK_REGISTERED;
                    }
                    continue;
                }
                ClassFileTransformer gate = asmLoader.createFirstArgumentGateTransformer(className,
                        candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER, "entityRenderGate");
                gateWired |= registerGameplayTransformerState(instrumentation, asmLoader, gate, className,
                        candidate.name(), descriptor, "entityRenderGate") >= HOOK_REGISTERED;
                for (String real : descriptorsFor(instrumentation, className, candidate.name(),
                        null, null)) {
                    if (real.equals(descriptor) || !firstParameterIsEntity(mapping, real)) {
                        continue;
                    }
                    ClassFileTransformer extra = asmLoader.createFirstArgumentGateTransformer(
                            className, candidate.name(), real, GAMEPLAY_HOOK_OWNER, "entityRenderGate");
                    gateWired |= registerGameplayTransformerState(instrumentation, asmLoader, extra, className,
                            candidate.name(), real, "entityRenderGate") >= HOOK_REGISTERED;
                }
            }
            // 2) render：首参必须是实体才是真实绘制点。
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "render")) {
                sawRender = true;
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    renderMappingEmpty = true;
                }
                // 表里的描述符可能缺失/过版本（1.9–1.14.3 表项为空、26.x arity 变化）：
                // 用已加载类的真实方法名+描述符兜底，否则整条门控/Chams 静默无入口。
                java.util.LinkedHashSet<String> shapes = descriptorsFor(instrumentation, className,
                        candidate.name(), descriptor, ENTITY_RENDER_DESCRIPTOR);
                addEntityFirstRenderVariants(mapping, descriptor, shapes);
                for (String shape : shapes) {
                    if (!firstParameterIsEntity(mapping, shape)) {
                        // 1.21.5–1.21.8：首参是 EntityRenderState。绝不把它当实体传给任何钩子。
                        stateGeneration = true;
                        continue;
                    }
                    sawRenderDescriptor = true;
                    ClassFileTransformer gate = asmLoader.createEntityRenderGateTransformer(className,
                            candidate.name(), shape, GAMEPLAY_HOOK_OWNER);
                    gateWired |= registerGameplayTransformerState(instrumentation, asmLoader, gate, className,
                            candidate.name(), shape, "entityRenderGate") >= HOOK_REGISTERED;
                    ClassFileTransformer chams = asmLoader.createDeferredCallbackTransformer(className,
                            candidate.name(), shape, GAMEPLAY_HOOK_OWNER, "chamsPre", "chamsPost");
                    chamsWired |= registerGameplayTransformerState(instrumentation, asmLoader, chams, className,
                            candidate.name(), shape, "chamsPre") >= HOOK_REGISTERED;
                }
                if (!sawRenderDescriptor && renderMappingEmpty) {
                    // 1.9–1.14.3 的映射表没有 render 名字（absent unverified），按名字永远找不到。
                    // 目标类已加载时按「首参是 Entity、返回 void/boolean」的真实方法兜底；
                    // premain 类未加载时仍然只能记录 mapping entry empty。
                    for (dev.nocturne.client.mapping.MethodCandidate real
                            : entityFirstRenderCandidates(instrumentation, mapping, className)) {
                        sawRenderDescriptor = true;
                        String shape = real.descriptor();
                        ClassFileTransformer gate = asmLoader.createEntityRenderGateTransformer(className,
                                real.name(), shape, GAMEPLAY_HOOK_OWNER);
                        gateWired |= registerGameplayTransformerState(instrumentation, asmLoader, gate, className,
                                real.name(), shape, "entityRenderGate") >= HOOK_REGISTERED;
                        ClassFileTransformer chams = asmLoader.createDeferredCallbackTransformer(className,
                                real.name(), shape, GAMEPLAY_HOOK_OWNER, "chamsPre", "chamsPost");
                        chamsWired |= registerGameplayTransformerState(instrumentation, asmLoader, chams, className,
                                real.name(), shape, "chamsPre") >= HOOK_REGISTERED;
                    }
                }
            }
        }
        // 26.x 没有旧 render：extractEntity 负责建立 state→entity 关联，submit 消费关联。
        // 先确认 submit，避免只注册无消费端的提取钩子并虚报能力。
        if (!mapping.isMemberAbsent(owner, "extractEntity") && !mapping.isMemberAbsent(owner, "submit")) {
            boolean submitWired = false;
            boolean extractWired = false;
            for (String className : classNameCandidates(mapping, owner)) {
                for (dev.nocturne.client.mapping.MethodCandidate candidate
                        : mapping.methodCandidates(owner, "submit")) {
                    String descriptor = candidate.descriptor();
                    if (descriptor == null || descriptor.isEmpty()) {
                        descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                                SUBMIT_RENDER_DESCRIPTOR);
                    }
                    if (descriptor == null && mapping.isIdentity()) {
                        descriptor = SUBMIT_RENDER_DESCRIPTOR;
                    }
                    if (descriptor == null) {
                        continue;
                    }
                    ClassFileTransformer submit = asmLoader.createDeferredCallbackTransformer(
                            className, candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER,
                            "chamsStatePre", "chamsPost");
                    submitWired |= registerGameplayTransformerState(instrumentation, asmLoader, submit,
                            className, candidate.name(), descriptor, "chamsStatePre") >= HOOK_REGISTERED;
                }
            }
            if (submitWired) {
                for (String className : classNameCandidates(mapping, owner)) {
                    for (dev.nocturne.client.mapping.MethodCandidate candidate
                            : mapping.methodCandidates(owner, "extractEntity")) {
                        String descriptor = candidate.descriptor();
                        if (descriptor == null || descriptor.isEmpty()) {
                            continue;
                        }
                        ClassFileTransformer extract = asmLoader.createEntityExtractTransformer(
                                className, candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER, "chamsExtract");
                        extractWired |= registerGameplayTransformerState(instrumentation, asmLoader, extract,
                                className, candidate.name(), descriptor, "chamsExtract") >= HOOK_REGISTERED;
                    }
                }
            }
            chamsWired |= submitWired && extractWired;
        }
        if (gateWired) {
            publishHookState("entityRenderGate", true, null);
        } else {
            publishHookState("entityRenderGate", false,
                    "EntityRenderDispatcher#shouldRender(entity) missing from the mapping table");
            log("entity render gate unavailable: " + owner.canonicalName() + "#shouldRender");
        }
        if (chamsWired) {
            publishHookState("chams", true, null);
        } else {
            String reason = stateGeneration
                    ? "entity-first render and extract/submit state pipeline are unavailable"
                    : renderMappingEmpty
                    ? "EntityRenderDispatcher#render mapping entry empty (no name/descriptor for this version)"
                    : !sawRender
                    ? "EntityRenderDispatcher#render absent (1.21.9+): no entity-first draw hook"
                    : !sawRenderDescriptor
                    ? "EntityRenderDispatcher#render has no entity-first descriptor (target class not loaded or arity mismatch)"
                    : "EntityRenderDispatcher#render hook registration failed";
            publishHookState("chams", false, reason);
            log("chams unavailable: " + reason);
        }
    }

    /**
     * 从映射表登记的 state 重载推导同名的 entity-first 重载。
     *
     * <p>1.21.5–1.21.8 的映射源只登记 {@code render(State,DDD,PoseStack,MultiBufferSource,I)}，
     * 但运行期同一个方法名还有 {@code render(Entity,DDD,F,PoseStack,MultiBufferSource,I)}。
     * premain 阶段目标类尚未加载，{@code descriptorsFor} 看不到运行期方法；只按 state 形状注册
     * 会把 Chams 误判为不可用。这里用映射里的 Entity 运行期候选名替换首参并插入 partial tick，
     * 让转换器在类首次加载时仍有正确的 entity-first 目标。
     */
    static void addEntityFirstRenderVariants(dev.nocturne.client.mapping.Mapping mapping,
                                             String stateDescriptor,
                                             java.util.Set<String> out) {
        if (stateDescriptor == null || stateDescriptor.length() < 3
                || stateDescriptor.charAt(0) != '(' || stateDescriptor.charAt(1) != 'L') {
            return;
        }
        int firstEnd = stateDescriptor.indexOf(';');
        if (firstEnd < 0) return;
        String suffix = stateDescriptor.substring(firstEnd + 1);
        if (!suffix.startsWith("DDD")) return;
        if (suffix.length() <= 3 || suffix.charAt(3) != 'F') {
            suffix = "DDD" + "F" + suffix.substring(3);
        }
        for (String name : mapping.classNameCandidates(
                dev.nocturne.client.mapping.ClassType.ENTITY)) {
            out.add("(L" + name.replace('.', '/') + ";" + suffix);
        }
        out.add("(L" + dev.nocturne.client.mapping.ClassType.ENTITY.canonicalName()
                .replace('.', '/') + ";" + suffix);
    }

    /** 注册 Entity.move 实参改写；双倍的旧形状与 Vec3 新形状由同一转换器覆盖。 */
    private static void registerMoveHooks(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader) {
        dev.nocturne.client.mapping.ClassType owner = dev.nocturne.client.mapping.ClassType.ENTITY;
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        java.util.Set<String> classNames = new java.util.LinkedHashSet<String>(
                mapping.classNameCandidates(owner));
        classNames.add(owner.canonicalName());
        boolean patched = false;
        for (String className : classNames) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, "move")) {
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            "(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
                                    + "|(Lnet/minecraft/entity/MoverType;DDD)V|(DDD)V");
                }
                String[] descriptors = descriptor == null
                        ? new String[]{
                        "(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
                        "(Lnet/minecraft/entity/MoverType;DDD)V", "(DDD)V"}
                        : new String[]{descriptor};
                for (String shape : descriptors) {
                    ClassFileTransformer transformer = asmLoader.createMoveTransformer(className,
                            candidate.name(), shape, GAMEPLAY_HOOK_OWNER, shape.contains("DDD"));
                    patched |= registerGameplayTransformer(instrumentation, asmLoader, transformer, className,
                            candidate.name(), shape, "move");
                }
            }
        }
        if (!patched) {
            log("gameplay hook pending or unavailable: " + owner.canonicalName() + "#move");
        }
    }

    /** 按映射候选注册通知/门控转换器。 */

    /**
     * 候选描述符集合：映射表给的描述符/兜底描述符 **加上** 运行期真实方法描述符。
     *
     * <p>为什么需要运行期这一份：同一个规范方法在不同版本改了 arity（典型：
     * {@code EntityRenderDispatcher#shouldRender} 26.3 是 6 参 {@code (Entity,Frustum,DDD,F)}，
     * 映射表里的描述符仍是 5 参），照表织入会"注册成功但方法不存在"。这里用已加载类的
     * {@code getDeclaredMethods()} 取真实描述符，按名字匹配、不做版本判断。
     *
     * @param instrumentation 插桩句柄
     * @param className       目标类名
     * @param methodName      方法名
     * @param mapped          映射表描述符，可为 null
     * @param fallbacks       兜底描述符串（{@code |} 分隔），可为 null
     * @return 去重后的描述符列表（运行期描述符在后，保证表里的优先）
     */
    private static java.util.LinkedHashSet<String> descriptorsFor(Instrumentation instrumentation,
                                                                  String className, String methodName,
                                                                  String mapped, String fallbacks) {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<String>();
        if (mapped != null && !mapped.isEmpty()) {
            out.add(mapped);
        }
        if (fallbacks != null) {
            for (String fallback : fallbacks.split("\\|")) {
                if (!fallback.isEmpty()) {
                    out.add(fallback);
                }
            }
        }
        Class<?> target = null;
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (className.equals(loaded.getName())) {
                target = loaded;
                break;
            }
        }
        if (target == null) {
            return out;
        }
        try {
            for (java.lang.reflect.Method method : target.getDeclaredMethods()) {
                if (!method.getName().equals(methodName)) {
                    continue;
                }
                StringBuilder descriptor = new StringBuilder("(");
                for (Class<?> parameter : method.getParameterTypes()) {
                    descriptor.append(jniDescriptor(parameter));
                }
                descriptor.append(')').append(jniDescriptor(method.getReturnType()));
                out.add(descriptor.toString());
            }
        } catch (Throwable ignored) {
            // 反射枚举失败就退回表里的描述符
        }
        return out;
    }

    /** JNI 描述符片段。 */
    private static String jniDescriptor(Class<?> type) {
        if (type == void.class) return "V";
        if (type == int.class) return "I";
        if (type == long.class) return "J";
        if (type == float.class) return "F";
        if (type == double.class) return "D";
        if (type == boolean.class) return "Z";
        if (type == byte.class) return "B";
        if (type == short.class) return "S";
        if (type == char.class) return "C";
        if (type.isArray()) return "[" + jniDescriptor(type.getComponentType());
        return "L" + type.getName().replace('.', '/') + ";";
    }


    /**
     * 1.9–1.14.3 的映射表没有 {@code EntityRenderDispatcher#render} 名字时的兜底：
     * 在已加载类里按「实例方法、首参是 Entity、返回 void/boolean」挑真实方法。
     *
     * <p>只在该版本映射表明确为空时调用；不会用于 1.21.5+ 的 EntityRenderState 入口。
     */
    private static java.util.List<dev.nocturne.client.mapping.MethodCandidate>
    entityFirstRenderCandidates(Instrumentation instrumentation,
                                dev.nocturne.client.mapping.Mapping mapping, String className) {
        java.util.List<dev.nocturne.client.mapping.MethodCandidate> out =
                new java.util.ArrayList<dev.nocturne.client.mapping.MethodCandidate>();
        Class<?> target = null;
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (className.equals(loaded.getName())) {
                target = loaded;
                break;
            }
        }
        if (target == null) {
            return out;
        }
        Class<?> entity = null;
        for (String candidate : mapping.classNameCandidates(
                dev.nocturne.client.mapping.ClassType.ENTITY)) {
            try {
                entity = Class.forName(candidate.replace('/', '.'), false,
                        target.getClassLoader());
                break;
            } catch (Throwable ignored) {
                // try next runtime name
            }
        }
        if (entity == null) {
            return out;
        }
        for (java.lang.reflect.Method method : target.getDeclaredMethods()) {
            if (method.isSynthetic() || method.isBridge()
                    || java.lang.reflect.Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            Class<?>[] parameters = method.getParameterTypes();
            if (parameters.length == 0 || !entity.isAssignableFrom(parameters[0])) {
                continue;
            }
            Class<?> result = method.getReturnType();
            if (result != void.class && result != boolean.class) {
                continue;
            }
            StringBuilder descriptor = new StringBuilder("(");
            for (Class<?> parameter : parameters) {
                descriptor.append(jniDescriptor(parameter));
            }
            descriptor.append(')').append(jniDescriptor(result));
            out.add(new dev.nocturne.client.mapping.MethodCandidate(
                    method.getName(), descriptor.toString()));
        }
        return out;
    }


    /**
     * 在 JNI 描述符里按类型名定位形参下标。
     *
     * <p>只做字符串切分（描述符是自描述的），因此不需要 ASM，也不依赖具体版本。
     *
     * @param descriptor   JNI 方法描述符
     * @param internalNames 目标类型的内部名集合（如 {@code net/minecraft/world/level/block/state/BlockState}）
     * @return 第一个匹配的形参下标；没有匹配返回 -1
     */
    private static int descriptorArgumentIndex(String descriptor, java.util.Set<String> internalNames) {
        if (descriptor == null || internalNames == null || internalNames.isEmpty()) {
            return -1;
        }
        int at = 0;
        int index = 0;
        int argumentStart = descriptor.indexOf('(') + 1;
        while (argumentStart > 0 && at < descriptor.length()) {
            int position = argumentStart;
            int skip = 0;
            while (position + skip < descriptor.length() && descriptor.charAt(position + skip) == '[') {
                skip++;
            }
            if (position + skip >= descriptor.length()) {
                return -1;
            }
            char kind = descriptor.charAt(position + skip);
            String internal = null;
            int length;
            if (kind == 'L') {
                int end = descriptor.indexOf(';', position + skip);
                if (end < 0) {
                    return -1;
                }
                internal = descriptor.substring(position + skip + 1, end);
                length = end - position + 1;
            } else {
                // long/double 占两个局部变量槽位，其余占一个
                length = (kind == 'J' || kind == 'D') ? 2 : 1;
            }
            if (internal != null && internalNames.contains(internal)) {
                return index;
            }
            index += 1;
            argumentStart += length;
            at = argumentStart;
        }
        return -1;
    }


    /** 目标映射类的全部运行期内部名（映射候选 + 规范名）。 */
    private static java.util.Set<String> typeInternalNames(
            dev.nocturne.client.mapping.ClassType type) {
        java.util.Set<String> names = new java.util.LinkedHashSet<String>();
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        for (String name : mapping.classNameCandidates(type)) {
            names.add(name.replace('.', '/'));
        }
        names.add(type.canonicalName().replace('.', '/'));
        return names;
    }

    private static boolean registerGate(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader,
                                     dev.nocturne.client.mapping.ClassType owner, String canonicalMethod,
                                     String fallbackDescriptors, String hookMethod, String hookReturn,
                                     boolean atMethodEnd, boolean passThis) {
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        java.util.Set<String> classNames = new java.util.LinkedHashSet<String>(
                mapping.classNameCandidates(owner));
        classNames.add(owner.canonicalName());
        boolean patched = false;
        boolean available = false;
        for (String className : classNames) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, canonicalMethod)) {
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = fallbackDescriptors;
                }
                // 钩子签名固定，不能把混淆后同名的其它重载当成同一事件。
                // 缺少映射签名时也只允许调用方显式列出的形态，不按名字或参数个数猜测。
                for (String each : descriptor.split("\\|")) {
                    ClassFileTransformer transformer = createGateTransformer(asmLoader, className,
                            candidate.name(), each, hookMethod, hookReturn, atMethodEnd, passThis);
                    int state = registerGameplayTransformerState(instrumentation, asmLoader, transformer,
                            className, candidate.name(), each, hookMethod);
                    available |= state != HOOK_FAILED;
                    patched |= state == HOOK_WOVEN;
                }
            }
        }
        if (!patched) {
            log("gameplay hook pending or unavailable: " + owner.canonicalName() + "#"
                    + canonicalMethod + " -> " + hookMethod);
        }
        return available;
    }

    /** 按钩子语义选择转换器；输入 tick 必须走捕获/无参消费，不能尾读 this。 */
    private static ClassFileTransformer createGateTransformer(EmbeddedAsmLoader asmLoader,
                                                              String className, String method,
                                                              String descriptor, String hookMethod,
                                                              String hookReturn, boolean atMethodEnd,
                                                              boolean passThis) {
        if ("attackPost".equals(hookMethod)) {
            return asmLoader.createAttackPostTransformer(className, method, descriptor,
                    GAMEPLAY_HOOK_OWNER);
        }
        if ("inputTick".equals(hookMethod)) {
            return asmLoader.createInputTickTransformer(className, method, descriptor,
                    GAMEPLAY_HOOK_OWNER, "inputTickCapture", "inputTick");
        }
        return asmLoader.createGateTransformer(className, method, descriptor, GAMEPLAY_HOOK_OWNER,
                hookMethod, hookReturn, atMethodEnd, passThis);
    }

    /** 按映射候选注册包转换器。 */
    private static void registerPacket(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader,
                                       String canonicalMethod, String fallbackDescriptor,
                                       String hookMethod, int packetArgument) {
        dev.nocturne.client.mapping.ClassType owner = dev.nocturne.client.mapping.ClassType.CONNECTION;
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        java.util.Set<String> classNames = new java.util.LinkedHashSet<String>(
                mapping.classNameCandidates(owner));
        classNames.add(owner.canonicalName());
        boolean patched = false;
        for (String className : classNames) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate
                    : mapping.methodCandidates(owner, canonicalMethod)) {
                String descriptor = candidate.descriptor();
                if (descriptor == null || descriptor.isEmpty()) {
                    descriptor = resolveDescriptor(instrumentation, className, candidate.name(),
                            fallbackDescriptor);
                }
                if (descriptor == null) {
                    descriptor = fallbackDescriptor;
                }
                ClassFileTransformer transformer = asmLoader.createPacketTransformer(className,
                        candidate.name(), descriptor, GAMEPLAY_HOOK_OWNER, hookMethod, packetArgument);
                patched |= registerGameplayTransformer(instrumentation, asmLoader, transformer, className,
                        candidate.name(), descriptor, hookMethod);
            }
        }
        if (!patched) {
            log("gameplay packet hook pending or unavailable: " + canonicalMethod);
        }
    }

    /** 注册转换器并立即改写已加载目标。 */
    private static boolean registerGameplayTransformer(Instrumentation instrumentation,
                                                       EmbeddedAsmLoader asmLoader,
                                                       ClassFileTransformer transformer,
                                                       String targetClass, String method,
                                                       String descriptor, String hookMethod) {
        return registerGameplayTransformerState(instrumentation, asmLoader, transformer, targetClass, method,
                descriptor, hookMethod) == HOOK_WOVEN;
    }

    /**
     * 注册转换器并立即改写已加载目标，返回三态结果。
     *
     * <p>{@link #HOOK_REGISTERED} 表示转换器已经挂在本会话的注入链上、只等目标类首次加载
     * （premain 阶段的常态）。能力登记必须把它算作"已接线"——否则 26.x 这类启动期注册的钩子
     * 会被误报成不可用。
     */
    private static int registerGameplayTransformerState(Instrumentation instrumentation,
                                                        EmbeddedAsmLoader asmLoader,
                                                        ClassFileTransformer transformer,
                                                        String targetClass, String method,
                                                        String descriptor, String hookMethod) {
        if (transformer == null) {
            return HOOK_FAILED;
        }
        try {
            instrumentation.addTransformer(transformer, true);
        } catch (Throwable t) {
            log("could not register gameplay hook on " + targetClass + "." + method + ": " + t);
            return HOOK_FAILED;
        }
        java.util.List<ClassFileTransformer> chain = GAMEPLAY_TRANSFORMERS.get(targetClass);
        if (chain == null) {
            chain = new java.util.ArrayList<ClassFileTransformer>();
            GAMEPLAY_TRANSFORMERS.put(targetClass, chain);
        }
        chain.add(transformer);
        final java.util.List<ClassFileTransformer> registered =
                new java.util.ArrayList<ClassFileTransformer>(chain);
        ClassFileTransformer composite = new ClassFileTransformer() {
            @Override
            public byte[] transform(ClassLoader loader, String className, Class<?> beingRedefined,
                                    java.security.ProtectionDomain domain, byte[] classfileBuffer)
                    throws java.lang.instrument.IllegalClassFormatException {
                byte[] current = classfileBuffer;
                for (ClassFileTransformer item : registered) {
                    byte[] next = item.transform(loader, className, beingRedefined, domain, current);
                    if (next != null) {
                        current = next;
                    }
                }
                return current;
            }
        };
        boolean patched = false;
        boolean targetLoaded = false;
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (!targetClass.equals(loaded.getName())) {
                continue;
            }
            targetLoaded = true;
            try {
                byte[] current = GAMEPLAY_BYTES.get(loaded);
                if (current == null) {
                    current = captureCurrentBytes(instrumentation, loaded);
                }
                String internalName = loaded.getName().replace('.', '/');
                if (current != null && containsHookInMethod(asmLoader, current, targetClass, method,
                        descriptor, GAMEPLAY_HOOK_OWNER, hookMethod)) {
                    GAMEPLAY_BYTES.put(loaded, current);
                    log("gameplay hook already applied by retransform: " + targetClass
                            + "." + method + " -> " + hookMethod);
                    patched = true;
                    break;
                }
                byte[] bytes = current != null
                        ? composite.transform(loaded.getClassLoader(), internalName,
                                loaded, null, current)
                        : patchBytes(loaded, composite, targetClass, method);
                // 只有**真的织进去了**才算成功：转换器在方法名/描述符不匹配时会原样返回输入
                // （非 null），旧代码把这种情况也打成 "woven"——日志说织上了、行为却完全没有。
                if (bytes != null
                        && containsHookInMethod(asmLoader, bytes, targetClass, method, descriptor,
                        GAMEPLAY_HOOK_OWNER, hookMethod)) {
                    instrumentation.redefineClasses(new java.lang.instrument.ClassDefinition(loaded, bytes));
                    GAMEPLAY_BYTES.put(loaded, bytes);
                    patched = true;
                    log("gameplay hook woven: " + targetClass + "." + method + descriptor
                            + " -> " + hookMethod);
                } else {
                    log("gameplay hook skipped: " + targetClass + "." + method + descriptor
                            + " (no such method or descriptor mismatch)");
                }
            } catch (Throwable t) {
                log("gameplay hook redefine failed: " + targetClass + "." + method + descriptor
                        + " -> " + t);
                if (REDEFINE_STACK_TRACED.compareAndSet(false, true)) {
                    t.printStackTrace(System.out);
                }
            }
            break;
        }
        if (patched) {
            return HOOK_WOVEN;
        }
        // 目标类已加载却改不动（redefine 被拒/校验失败）：这条钩子不会生效，必须报失败。
        return targetLoaded ? HOOK_FAILED : HOOK_REGISTERED;
    }

    /**
     * 方法级钩子存在性检查。
     *
     * <p>生产路径必须把检查交给 {@link EmbeddedAsmLoader}：它定义的 {@code TransformGuard} 能看到
     * 内嵌加密 ASM；agent 类自己的加载器看不到，直接调用会抛
     * {@code NoClassDefFoundError: org/objectweb/asm/ClassVisitor}（1.8.9 真机：所有 gameplay
     * 钩子因此没有一条织入）。{@code asmLoader == null} 仅用于单测（测试 classpath 有展开的 ASM）。
     */
    private static boolean containsHookInMethod(EmbeddedAsmLoader asmLoader, byte[] bytes,
                                                String targetClass, String method, String descriptor,
                                                String hookOwner, String hookMethod) {
        if (asmLoader != null) {
            return asmLoader.containsHookInMethod(bytes, targetClass, method, descriptor,
                    hookOwner, hookMethod);
        }
        return dev.nocturne.agent.transform.TransformGuard.containsHookInMethod(bytes, targetClass,
                method, descriptor, hookOwner, hookMethod);
    }

    /** 该类的全部运行期候选名（映射候选 + 规范名），去重且保持候选顺序。 */
    private static java.util.Set<String> classNameCandidates(
            dev.nocturne.client.mapping.Mapping mapping,
            dev.nocturne.client.mapping.ClassType owner) {
        java.util.Set<String> names = new java.util.LinkedHashSet<String>(
                mapping.classNameCandidates(owner));
        names.add(owner.canonicalName());
        return names;
    }

    /**
     * 描述符的首个形参是否为 {@code Entity}。
     *
     * <p>用来把"真实绘制入口"和"状态世代入口"分开：1.21.5–1.21.8 的
     * {@code EntityRenderDispatcher#render} 首参是 {@code EntityRenderState}，把它当实体传给
     * Chams/NoRender 只会让门控与 Chams 同时失效。这里按映射表里 Entity 的全部运行期名比对，
     * 因此不需要版本分支，也不依赖类是否已加载。
     */
    private static boolean firstParameterIsEntity(dev.nocturne.client.mapping.Mapping mapping,
                                                  String descriptor) {
        if (descriptor == null || descriptor.length() < 3
                || descriptor.charAt(0) != '(' || descriptor.charAt(1) != 'L') {
            return false;
        }
        int end = descriptor.indexOf(';');
        if (end < 0) {
            return false;
        }
        String internalName = descriptor.substring(2, end);
        for (String name : mapping.classNameCandidates(dev.nocturne.client.mapping.ClassType.ENTITY)) {
            if (internalName.equals(name.replace('.', '/'))) {
                return true;
            }
        }
        return internalName.equals(dev.nocturne.client.mapping.ClassType.ENTITY
                .canonicalName().replace('.', '/'));
    }

    /** 把钩子能力状态登记到 bootstrap 层的 {@code GameplayHook}（两个加载器各一份）。 */
    private static void publishHookState(String id, boolean wired, String reason) {
        pushHookState(null, id, wired, reason);
        ClassLoader loader = cachedGameLoader;
        if (loader != null) {
            pushHookState(loader, id, wired, reason);
        }
    }

    private static void pushHookState(ClassLoader loader, String id, boolean wired, String reason) {
        try {
            Class<?> hook = Class.forName("dev.nocturne.client.bootstrap.GameplayHook", true, loader);
            if (wired) {
                hook.getMethod("markWired", String.class).invoke(null, id);
            } else {
                hook.getMethod("markUnavailable", String.class, String.class)
                        .invoke(null, id, reason == null ? "unsupported" : reason);
            }
        } catch (Throwable t) {
            log("hook capability publish failed (" + id + "): " + t);
        }
    }

    /**
     * 把界面探测用的候选类名/成员名推给 bootstrap 层的 {@code GameplaySink}。
     *
     * <p>绘制钩子会被复制进 bootstrap 桥 jar，那一层看不到 agent 类与映射实现；由这一侧 push
     * 纯字符串即可，钩子只读状态。
     */
    private static void publishGuiProbe() {
        try {
            dev.nocturne.client.mapping.Mapping mapping = currentMapping();
            String[] minecraft = toArray(mapping.classNameCandidates(
                    dev.nocturne.client.mapping.ClassType.MINECRAFT));
            String[] screen = toArray(mapping.classNameCandidates(
                    dev.nocturne.client.mapping.ClassType.SCREEN));
            String[] getInstance = toArray(mapping.methodNameCandidates(
                    dev.nocturne.client.mapping.ClassType.MINECRAFT, "getInstance", null));
            String[] screenFields = toArray(mapping.fieldNameCandidates(
                    dev.nocturne.client.mapping.ClassType.MINECRAFT, "screen"));
            pushGuiProbe(null, minecraft, screen, getInstance, screenFields);
            ClassLoader loader = cachedGameLoader;
            if (loader != null) {
                pushGuiProbe(loader, minecraft, screen, getInstance, screenFields);
            }
        } catch (Throwable t) {
            log("gui probe publish failed: " + t);
        }
    }

    private static void pushGuiProbe(ClassLoader loader, String[] minecraft, String[] screen,
                                     String[] getInstance, String[] screenFields) {
        try {
            // 状态放在 bootstrap 唯一副本 GameplaySink 里：绘制钩子的副本看不到 agent 类，
            // 但都看得到 bootstrap 那一份。
            Class<?> sink = Class.forName("dev.nocturne.bootstrap.GameplaySink", true, loader);
            sink.getMethod("configureProbe", String[].class, String[].class, String[].class,
                    String[].class).invoke(null, minecraft, screen, getInstance, screenFields);
        } catch (Throwable t) {
            log("gui probe publish failed (" + loader + "): " + t);
        }
    }

    private static String[] toArray(java.util.List<String> names) {
        if (names == null || names.isEmpty()) {
            return new String[0];
        }
        String[] out = new String[names.size()];
        int at = 0;
        for (String name : names) {
            if (name != null && !name.isEmpty()) {
                out[at++] = name;
            }
        }
        if (at == out.length) {
            return out;
        }
        String[] trimmed = new String[at];
        System.arraycopy(out, 0, trimmed, 0, at);
        return trimmed;
    }

    /** 注册自销毁动作：解绑全部转换器，必须早于分发器清状态。 */
    private static void registerTransformerRelease() {
        try {
            Class<?> dispatcher = Class.forName(
                    "dev.nocturne.client.runtime.FrameDispatcher", true, null);
            dispatcher.getMethod("addShutdown", Runnable.class).invoke(null, new Runnable() {
                @Override
                public void run() {
                    releaseTransformers();
                }
            });
            log("transformer release action registered with the bootstrap dispatcher");
        } catch (Throwable t) {
            log("transformer release action unavailable: " + t);
        }
    }

    /**
     * 解绑本会话注册的全部注入转换器。
     *
     * <p>已织入的字节码不会因此还原（JVM 不允许在没有原始字节的情况下回滚），但
     * {@code GameplayHook.isKilled()} 闸门已经让每个入口直接放行。顺序契约：本方法由分发器的
     * shutdown 动作执行，{@code FrameDispatcher.clear()} 保证它先于清空监听器/绘制汇。
     */
    private static void releaseTransformers() {
        Instrumentation instrumentation = activeInstrumentation;
        if (instrumentation == null) {
            return;
        }
        int removed = 0;
        synchronized (GAMEPLAY_TRANSFORMERS) {
            for (java.util.List<ClassFileTransformer> chain : GAMEPLAY_TRANSFORMERS.values()) {
                for (ClassFileTransformer transformer : chain) {
                    try {
                        instrumentation.removeTransformer(transformer);
                        removed++;
                    } catch (Throwable ignored) {
                        // 单个转换器解绑失败不阻断其余。
                    }
                }
            }
            GAMEPLAY_TRANSFORMERS.clear();
        }
        synchronized (GUI_TRANSFORMERS) {
            for (ClassFileTransformer transformer : GUI_TRANSFORMERS) {
                try {
                    instrumentation.removeTransformer(transformer);
                    removed++;
                } catch (Throwable ignored) {
                    // 同上。
                }
            }
            GUI_TRANSFORMERS.clear();
        }
        log("transformer unhook: " + removed + " removed before dispatcher clear");
    }

    /**
     * 读取已加载类的当前字节（包含 Fabric Mixin 追加的接口）。
     *
     * <p>直接用原始 jar 字节 redefine 会在 Fabric 目标上失败；retransform 若能回调，就拿当前字节
     * 再注入，接口集合不变。拿不到时返回 null，调用方回退原路径。
     */
    private static byte[] captureCurrentBytes(Instrumentation instrumentation, Class<?> target) {
        final String internalName = target.getName().replace('.', '/');
        final byte[][] captured = new byte[1][];
        ClassFileTransformer capture = new ClassFileTransformer() {
            @Override
            public byte[] transform(ClassLoader loader, String className, Class<?> beingRedefined,
                                    java.security.ProtectionDomain domain, byte[] classfileBuffer) {
                if (internalName.equals(className) && classfileBuffer != null) {
                    captured[0] = classfileBuffer.clone();
                }
                return null;
            }
        };
        try {
            instrumentation.addTransformer(capture, true);
            instrumentation.retransformClasses(target);
        } catch (Throwable t) {
            // retransform 被 JVM 拒绝（例如注入后校验失败）时，captured 里是**未生效**的字节。
            // 不清空会让调用方误判「钩子已应用」并跳过 redefine 回退（1.16.5 实测）。
            captured[0] = null;
            log("current-byte capture failed for " + target.getName() + ": " + t);
        } finally {
            try {
                instrumentation.removeTransformer(capture);
            } catch (Throwable ignored) {
                // 移除失败不影响后续回退。
            }
        }
        return captured[0];
    }


    private static boolean containsAscii(byte[] bytes, String text) {
        if (bytes == null || text == null || text.isEmpty()) {
            return false;
        }
        byte[] needle = text.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        outer:
        for (int i = 0; i + needle.length <= bytes.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (bytes[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }


    private static String resolveDescriptor(Instrumentation instrumentation, String className,
                                            String methodName, String fallbackDescriptors) {
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (!className.equals(loaded.getName())) {
                continue;
            }
            java.lang.reflect.Method single = null;
            for (String fallback : fallbackDescriptors.split("\\|")) {
                Class<?>[] expected = dev.nocturne.client.game.JniTypes.parameterTypes(
                        fallback, loaded.getClassLoader());
                for (java.lang.reflect.Method method : loaded.getDeclaredMethods()) {
                    if (!method.getName().equals(methodName)) {
                        continue;
                    }
                    if (expected != null && java.util.Arrays.equals(method.getParameterTypes(), expected)) {
                        return methodDescriptor(method);
                    }
                    if (expected != null && method.getParameterTypes().length == expected.length) {
                        if (single != null) {
                            single = null;
                        } else {
                            single = method;
                        }
                    }
                }
            }
            return single == null ? null : methodDescriptor(single);
        }
        return null;
    }

    private static String methodDescriptor(java.lang.reflect.Method method) {
        StringBuilder out = new StringBuilder("(");
        for (Class<?> parameter : method.getParameterTypes()) {
            out.append(typeDescriptor(parameter));
        }
        return out.append(')').append(typeDescriptor(method.getReturnType())).toString();
    }

    private static String typeDescriptor(Class<?> type) {
        if (type.isArray()) {
            return type.getName().replace('.', '/');
        }
        if (!type.isPrimitive()) {
            return "L" + type.getName().replace('.', '/') + ";";
        }
        if (type == void.class) return "V";
        if (type == boolean.class) return "Z";
        if (type == byte.class) return "B";
        if (type == char.class) return "C";
        if (type == short.class) return "S";
        if (type == int.class) return "I";
        if (type == long.class) return "J";
        if (type == float.class) return "F";
        if (type == double.class) return "D";
        throw new IllegalArgumentException("unknown primitive type: " + type);
    }

    /** @return 映射表里该方法的运行期名；映射不可用时退回规范名。 */
    private static String mappedMethodName(dev.nocturne.client.mapping.ClassType type,
                                           String canonical, String fallback) {
        try {
            dev.nocturne.client.mapping.Mapping mapping = currentMapping();
            if (mapping != null) {
                String name = mapping.methodName(type, canonical, null);
                if (name != null && !name.isEmpty() && !name.equals(canonical)) {
                    return name;
                }
            }
        } catch (Throwable ignored) {
            // 映射未就绪：退回规范名。
        }
        return fallback;
    }

    /** @return 映射表里该类的运行期名；映射不可用时退回规范名。 */
    private static String mappedClassName(dev.nocturne.client.mapping.ClassType type) {
        try {
            dev.nocturne.client.mapping.Mapping mapping = currentMapping();
            if (mapping != null) {
                String name = mapping.className(type);
                if (name != null && !name.isEmpty()) {
                    return name;
                }
            }
        } catch (Throwable ignored) {
            // 映射未就绪：退回规范名。
        }
        return type.canonicalName();
    }

    /**
     * 注册一个输入短路钩子，并在目标类已加载时立即重转换。
     *
     * @param instrumentation 插桩句柄
     * @param asmLoader       内嵌 ASM 子加载器
     * @param targetClass     目标类（点号形式）
     * @param method          目标方法名
     * @param descriptor      目标方法描述符（返回类型须为 {@code V}）
     * @param options         短路行为（滚轮转发 / 强制 false / 清零增量）
     */
    private static void registerInputBlock(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader,
                                           String targetClass, String method, String descriptor,
                                           InputOptions options) {
        String key = targetClass + "#" + method + descriptor;
        if (!INPUT_BLOCK_KEYS.add(key)) {
            // premain 与 agentmain 都会跑一遍安装：同一个注入点只注册一次转换器即可。
            return;
        }
        ClassFileTransformer transformer = asmLoader.createInputBlockTransformer(targetClass, method,
                descriptor, INPUT_BLOCK_OWNER, INPUT_BLOCK_METHOD,
                options.forwardWheel, options.forceFalse, options.zeroDeltas);
        if (transformer == null) {
            return;
        }
        try {
            instrumentation.addTransformer(transformer, true);
        } catch (Throwable t) {
            log("could not register input block on " + targetClass + ": " + t);
            return;
        }
        // 优先用游戏类加载器直接取类：Fabric/Forge 的隔离加载器下 getAllLoadedClasses 不一定
        // 返回我们期望的名字，导致「注册成功但从未 retransform」（patched=false，1.21.1 实测）。
        Class<?> target = null;
        try {
            ClassLoader gameLoader = gameClassLoader(instrumentation);
            if (gameLoader != null) {
                target = Class.forName(targetClass, false, gameLoader);
            }
        } catch (Throwable ignored) {
            // 类还没加载：交给新加载路径的 transformer。
        }
        if (target == null) {
            String wanted = targetClass.replace('.', '/');
            for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
                String name = loaded.getName();
                if (targetClass.equals(name) || name.replace('.', '/').equals(wanted)
                        || name.endsWith("." + targetClass.substring(targetClass.lastIndexOf('.') + 1))) {
                    target = loaded;
                    break;
                }
            }
        }
        if (target != null) {
            try {
                instrumentation.retransformClasses(target);
            } catch (Throwable t) {
                log("retransform " + targetClass + " for input block failed: " + t);
            }
        }
        boolean patched = false;
        try {
            java.lang.reflect.Method probe = transformer.getClass().getMethod("patched");
            patched = Boolean.TRUE.equals(probe.invoke(transformer));
        } catch (Throwable ignored) {
            // 别的 transformer 没有 patched()，不影响注册结果。
        }
        if (INPUT_BLOCK_LOGGED.add(key + "=" + patched)) {
            if (patched) {
                log("input block registered on " + targetClass + "." + method
                        + " patched=true desc=" + descriptor);
            } else {
                // 明确区分「转换器已挂、目标类/方法没命中」：这类回归此前完全静默，
                // 真机上只看到输入没被拦住却查不出原因。
                log("input block NOT applied: " + targetClass + "." + method
                        + " desc=" + descriptor);
            }
        }
    }

    /**
     * SDL 滚轮事件入口：{@code SDLEventHandler.pollEvents} 按事件类型 {@code lookupswitch} 分流，
     * 滚轮（{@code SDL_EVENT_MOUSE_WHEEL = 1027}）走这里，只有 default 分支才落到
     * {@code Window.handleEvent}——所以只能挂在这个方法上。
     */
    private static final String WHEEL_EVENT_CLASS = "com.mojang.blaze3d.platform.SDLEventHandler";
    /** 滚轮事件入口方法名。 */
    private static final String WHEEL_EVENT_METHOD = "handleMouseWheelEvent";
    /** 滚轮事件入口描述符。 */
    private static final String WHEEL_EVENT_DESCRIPTOR = "(Lorg/lwjgl/sdl/SDL_Event;)V";
    /** 滚轮钩子类内部名。 */
    private static final String SCROLL_HOOK_OWNER = "dev/nocturne/agent/ScrollHook";
    /** 滚轮钩子方法名。 */
    private static final String SCROLL_HOOK_METHOD = "onEvent";
    /** 游戏自己的滚轮入口；不屏蔽的话滚轮会顺带切快捷栏。 */
    private static final String MOUSE_SCROLL_DESCRIPTOR = "(JDD)V";

    /**
     * 注册滚轮钩子，并顺带屏蔽游戏自己的滚轮处理。
     *
     * <p>SDL 的滚轮没有轮询接口（事件驱动），界面的输入却是每帧轮询的——因此 SDL 世代一直
     * "列表滚不动"。这里在游戏处理 SDL 事件的入口上取增量，交给 bootstrap 层的
     * {@code ScrollState}，界面每帧取走。
     *
     * @param instrumentation 插桩句柄
     */
    private static void installScrollHook(Instrumentation instrumentation) {
        EmbeddedAsmLoader asmLoader = EmbeddedAsmLoader.create();
        if (asmLoader == null) {
            log("embedded ASM unavailable; scroll hook skipped");
            return;
        }
        ClassFileTransformer transformer = asmLoader.createCallbackTransformer(WHEEL_EVENT_CLASS,
                WHEEL_EVENT_METHOD, WHEEL_EVENT_DESCRIPTOR, SCROLL_HOOK_OWNER, SCROLL_HOOK_METHOD,
                false);
        if (transformer == null) {
            return;
        }
        try {
            instrumentation.addTransformer(transformer, true);
        } catch (Throwable t) {
            log("could not register scroll hook: " + t);
            return;
        }
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (WHEEL_EVENT_CLASS.equals(loaded.getName())) {
                try {
                    instrumentation.retransformClasses(loaded);
                } catch (Throwable t) {
                    log("retransform " + WHEEL_EVENT_CLASS + " for scroll hook failed: " + t);
                }
                break;
            }
        }
        boolean patched = false;
        try {
            java.lang.reflect.Method probe = transformer.getClass().getMethod("patched");
            patched = Boolean.TRUE.equals(probe.invoke(transformer));
        } catch (Throwable ignored) {
            // 探查失败按未命中处理，日志里保持 false。
        }
        if (patched) {
            log("scroll hook registered on " + WHEEL_EVENT_CLASS + "." + WHEEL_EVENT_METHOD
                    + " patched=true");
            try {
                dev.nocturne.client.runtime.ScrollState.markGameHook();
            } catch (Throwable ignored) {
                // 桥缺失：叠加层仍会走自己的轮询路径。
            }
        } else {
            log("WARNING: scroll hook NOT applied: " + WHEEL_EVENT_CLASS + "."
                    + WHEEL_EVENT_METHOD + WHEEL_EVENT_DESCRIPTOR
                    + " (wheel scrolling in the overlay may not work)");
        }
    }

    /**
     * 给 GLFW 世代的 {@code MouseHandler#onScroll(JDD)V} 挂滚轮累加钩子。
     *
     * <p>为什么需要它：{@code ReflectiveInput} 那条路要顶掉 GLFW 回调，而回调是单槽位的——顶掉之后
     * 只要有一条路径没接住（不同 LWJGL 版本的回调包装方式不一样），滚轮就彻底消失。游戏自己的
     * {@code onScroll} 是必经之路，挂在这里不受绑定版本影响。
     *
     * @param instrumentation 插桩句柄
     * @param asmLoader       内嵌 ASM 子加载器
     * @param targetClass     运行期类名（已按映射表解析，可能是混淆名）
     * @param method          运行期方法名（已按映射表解析）
     */
    private static void installMouseWheelHook(Instrumentation instrumentation,
                                              EmbeddedAsmLoader asmLoader) {
        if (isSdlStack(instrumentation, gameClassLoader(instrumentation))) {
            // SDL 世代的增量由 SDLEventHandler 钩子提供；这里再挂一次会双份累加。
            return;
        }
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        java.util.Set<String> classNames = new java.util.LinkedHashSet<String>();
        java.util.List<dev.nocturne.client.mapping.MethodCandidate> methods =
                new java.util.ArrayList<dev.nocturne.client.mapping.MethodCandidate>();
        if (mapping != null) {
            if (mapping.isClassAbsent(dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER)
                    || mapping.isMemberAbsent(dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER,
                            "onScroll")) {
                return;
            }
            classNames.addAll(mapping.classNameCandidates(
                    dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER));
            methods.addAll(mapping.methodCandidates(
                    dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER, "onScroll"));
        } else {
            classNames.add(dev.nocturne.client.mapping.ClassType.MOUSE_HANDLER.canonicalName());
        }
        if (methods.isEmpty()) {
            methods.add(new dev.nocturne.client.mapping.MethodCandidate("onScroll",
                    MOUSE_SCROLL_DESCRIPTOR));
        }
        for (String className : classNames) {
            for (dev.nocturne.client.mapping.MethodCandidate candidate : methods) {
                String descriptor = candidate.descriptor() == null || candidate.descriptor().isEmpty()
                        ? MOUSE_SCROLL_DESCRIPTOR : candidate.descriptor();
                installMouseWheelHook(instrumentation, asmLoader, className, candidate.name(),
                        descriptor);
            }
        }
    }

    private static void installMouseWheelHook(Instrumentation instrumentation,
                                              EmbeddedAsmLoader asmLoader,
                                              String targetClass, String method,
                                              String descriptor) {
        if (isSdlStack(instrumentation, gameClassLoader(instrumentation))) {
            // SDL 世代的增量由 SDLEventHandler 钩子提供；这里再挂一次会双份累加。
            return;
        }
        ClassFileTransformer transformer = asmLoader.createScrollHookTransformer(
                targetClass, method, descriptor,
                SCROLL_HOOK_OWNER, "onMouseWheel", 2);
        if (transformer == null) {
            return;
        }
        try {
            instrumentation.addTransformer(transformer, true);
        } catch (Throwable t) {
            log("could not register mouse wheel hook: " + t);
            return;
        }
        Class<?> target = null;
        try {
            ClassLoader gameLoader = gameClassLoader(instrumentation);
            if (gameLoader != null) {
                target = Class.forName(targetClass, false, gameLoader);
            }
        } catch (Throwable ignored) {
            // 类还没加载：交给新加载路径的转换器。
        }
        if (target != null) {
            try {
                instrumentation.retransformClasses(target);
            } catch (Throwable t) {
                log("retransform " + targetClass + " for wheel hook failed: " + t);
            }
        }
        boolean patched = false;
        try {
            java.lang.reflect.Method probe = transformer.getClass().getMethod("patched");
            patched = Boolean.TRUE.equals(probe.invoke(transformer));
        } catch (Throwable ignored) {
            // 探查失败不影响结论，日志里保持 false 即可。
        }
        log("mouse wheel hook registered on " + targetClass + "." + method
                + " patched=" + patched);
        if (patched) {
            // 让叠加层知道增量已经由游戏自己的入口送进来，别再顶掉 GLFW 回调——
            // 那个接口单槽位，顶掉之后 onScroll 就再也不会被调用（1.16.5 实测滚轮彻底失效）。
            try {
                dev.nocturne.client.runtime.ScrollState.markGameHook();
            } catch (Throwable ignored) {
                // 桥缺失：叠加层仍会走自己的 GLFW 回调路径，不影响启动。
            }
        }
    }

    /**
     * 注册一个绘制钩子转换器，并在目标类已加载时立即重转换。
     *
     * @param instrumentation 插桩句柄
     * @param asmLoader       内嵌 ASM 子加载器
     * @param targetClass     目标类（点号形式）
     * @param method          目标方法名
     * @param descriptor      目标方法描述符（首个形参须是引用类型）
     * @param hookMethod      {@link GuiDrawHook} 上的入口方法名
     */
    /**
     * 通过 Fabric 的 Mixin 通道注册绘制钩子。
     *
     * <p><b>为什么必须走这条路</b>：{@code KnotClassLoader} 用 {@code defineClass} 直接定义
     * 游戏类，{@code retransformClasses} 不会回调后注册的 transformer；{@code redefineClasses}
     * 又会因为 Mixin 已给 {@code Screen} 追加了三个 Fabric 接口而结构校验失败。Mixin 本身就是
     * {@code KnotClassLoader} 的合作伙伴，是唯一能在类定义前拿到字节码的通道。
     *
     * <p><b>前提</b>：必须在目标类首次加载之前注册（Mixin 不处理已加载的类）。因此这条路径只在
     * {@code -javaagent} 启动期注入时生效；attach 到已运行的游戏时目标类早已加载，会静默跳过。
     *
     * @param instrumentation 插桩句柄
     * @param gameLoader      游戏类加载器（{@code KnotClassLoader}）
     * @param targetClass     目标类内部名（斜杠形式）
     * @param targetMethod    目标方法名
     * @param descriptor      目标方法描述符
     * @param hookMethod      {@link GuiDrawHook} 上的入口方法名
     * @return 注册成功返回 {@code true}
     */
    private static boolean installMixinChannel(Instrumentation instrumentation, ClassLoader gameLoader,
                                               String targetClass, String targetMethod,
                                               String descriptor, String hookMethod) {
        if (gameLoader == null) {
            return false;
        }
        try {
            // 1. 配置插件（插件类由 KnotClassLoader 加载，与 agent 侧不是同一份，必须显式传递）。
            Class<?> plugin = Class.forName("dev.nocturne.agent.mixin.NocturneMixinPlugin",
                    true, gameLoader);
            plugin.getMethod("configure", String.class, String.class, String.class,
                    String.class, String.class)
                    .invoke(null, targetClass, targetMethod, descriptor,
                            GUI_HOOK_OWNER, hookMethod);

            // 2. 找到 Mixin 环境并注册配置。
            Class<?> environment = Class.forName("org.spongepowered.asm.mixin.MixinEnvironment",
                    true, gameLoader);
            Object env = environment.getMethod("getDefaultEnvironment").invoke(null);
            java.io.File jar = agentJar();
            if (jar == null) {
                log("mixin: agent jar not resolvable");
                return false;
            }
            // 用 Mixins.addConfiguration（MixinEnvironment 上的同名方法已废弃，8.x 会移除）。
            // 入参是**配置资源名**，不是 URL；资源由 MixinService 在当前环境的 classpath 上解析，
            // agent jar 已通过 addUrlFwd 暴露给 KnotClassLoader，所以根目录的 json 一定可解析。
            try {
                Class<?> mixins = Class.forName("org.spongepowered.asm.mixin.Mixins", true, gameLoader);
                mixins.getMethod("addConfiguration", String.class)
                        .invoke(null, "nocturne.mixins.json");
            } catch (Throwable fallback) {
                environment.getMethod("addConfiguration", String.class)
                        .invoke(env, "nocturne.mixins.json");
            }
            log("mixin channel registered: nocturne.mixins.json -> "
                    + targetClass + "." + targetMethod + descriptor);
            return true;
        } catch (Throwable t) {
            log("mixin channel failed: " + t);
            return false;
        }
    }

    /**
     * 定位 agent 自身的 jar 文件（Mixin 的配置文件就在它的根目录下）。
     *
     * @return jar 文件；无法定位时为 {@code null}
     */
    private static java.io.File agentJar() {
        try {
            java.security.CodeSource source = NocturneAgent.class.getProtectionDomain().getCodeSource();
            if (source == null || source.getLocation() == null) {
                return null;
            }
            java.io.File file = new java.io.File(source.getLocation().toURI());
            return file.isFile() ? file : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 按类内部名从映射表里取 {@code render} 的签名，转成 JVM 描述符。
     *
     * @param mapping  映射表
     * @param internal 类的内部名（斜杠形式，vanilla/fabric/forge 命名空间之一）
     * @return 描述符；该命名空间没有签名时为 {@code null}
     */
    private static String descriptorForUnused(dev.nocturne.client.mapping.Mapping mapping, String internal) {
        if (!(mapping instanceof dev.nocturne.client.mapping.ObfuscatedMapping)) {
            return mapping.methodDescriptor(dev.nocturne.client.mapping.ClassType.SCREEN, "render");
        }
        try {
            java.lang.reflect.Method method = mapping.getClass()
                    .getMethod("signatureFor", String.class, String.class);
            Object signature = method.invoke(mapping, internal, "render");
            if (signature instanceof String && !((String) signature).isEmpty()) {
                return (String) signature;
            }
        } catch (Throwable ignored) {
            // 没有该方法时退回默认命名空间。
        }
        return mapping.methodDescriptor(dev.nocturne.client.mapping.ClassType.SCREEN, "render");
    }

    /**
     * 取某命名空间下 {@code Screen} 类的内部名。
     *
     * @param mapping   映射表
     * @param namespace 目标命名空间
     * @return 内部名；该命名空间没有类名时为 {@code null}
     */
    private static String internalForClass(dev.nocturne.client.mapping.Mapping mapping,
                                           String namespace) {
        if (!(mapping instanceof dev.nocturne.client.mapping.ObfuscatedMapping)) {
            java.util.List<String> names = mapping.classNameCandidates(
                    dev.nocturne.client.mapping.ClassType.SCREEN);
            return names.isEmpty() ? null : names.get(0).replace('.', '/');
        }
        try {
            java.lang.reflect.Method method = mapping.getClass()
                    .getMethod("classNameIn", dev.nocturne.client.mapping.ClassType.class,
                            String.class);
            Object name = method.invoke(mapping,
                    dev.nocturne.client.mapping.ClassType.SCREEN, namespace);
            return name instanceof String && !((String) name).isEmpty()
                    ? ((String) name).replace('.', '/') : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 用映射表（纯字符串）注册 {@code Screen.render} 钩子，不依赖任何类已被加载。
     *
     * <p>只在 {@code premain} 阶段使用：那时游戏类加载器还没建立，但目标类也还没加载，
     * 正是注册 transformer 的最佳时机。
     *
     * @param instrumentation 插桩句柄
     * @param asmLoader       内嵌 ASM 子加载器
     * @param mapping         当前版本的映射表
     */
    private static void installGuiGraphicsHookByMapping(Instrumentation instrumentation,
                                                        EmbeddedAsmLoader asmLoader,
                                                        dev.nocturne.client.mapping.Mapping mapping) {
        java.util.List<String> screenNames = mapping.classNameCandidates(
                dev.nocturne.client.mapping.ClassType.SCREEN);
        java.util.List<String> methodNames;
        if (mapping instanceof dev.nocturne.client.mapping.ObfuscatedMapping) {
            methodNames = ((dev.nocturne.client.mapping.ObfuscatedMapping) mapping)
                    .methodNameCandidates(dev.nocturne.client.mapping.ClassType.SCREEN,
                            "render", null);
        } else {
            methodNames = java.util.Collections.singletonList(
                    mapping.methodName(dev.nocturne.client.mapping.ClassType.SCREEN,
                            "render", null));
        }
        if (screenNames.isEmpty() || methodNames.isEmpty()) {
            log("gui-graphics hook (premain): empty mapping candidates");
            return;
        }
        // 运行时用哪个命名空间取决于加载器（vanilla 混淆名 / Fabric intermediary / Forge SRG），
        // premain 阶段判断不出，索性把「所有类名 × 所有方法名」的组合全部注册一遍：
        // 对未命中的组合，转换器按原样返回 null，零副作用。
        int registered = 0;
        if (mapping instanceof dev.nocturne.client.mapping.ObfuscatedMapping) {
            dev.nocturne.client.mapping.ObfuscatedMapping table =
                    (dev.nocturne.client.mapping.ObfuscatedMapping) mapping;
            // 名字与描述符必须同命名空间配套，否则参数类型对不上、钩子永不命中。
            for (String namespace : new String[]{"vanilla", "fabric", "forge", "neoforge"}) {
                String method = table.methodNameIn(
                        dev.nocturne.client.mapping.ClassType.SCREEN, "render", namespace);
                String descriptor = table.signatureIn(
                        dev.nocturne.client.mapping.ClassType.SCREEN, "render", null, namespace);
                if (method == null || descriptor == null) {
                    continue;
                }
                String internal = internalForClass(mapping, namespace);
                if (internal == null) {
                    continue;
                }
                registerGuiDrawHook(instrumentation, asmLoader, internal, method, descriptor,
                        SCREEN_HOOK_METHOD);
                registered++;
            }
        }
        log("gui-graphics hook (premain): " + registered + " namespace combinations registered");
    }

    /**
     * 为 1.20–1.21 注册 HUD 绘制钩子 {@code Gui.render(GuiGraphics, DeltaTracker)}。
     *
     * <p>类名按「官方名 → intermediary 混淆名」依次探测；描述符由运行时真实方法生成，
     * 不做字符串猜测。首个形参用 {@code hasFill} 校验是 GuiGraphics（PoseStack 没有 fill）。
     *
     * @param instrumentation 插桩句柄
     * @param asmLoader       内嵌 ASM 子加载器
     * @param gameLoader      游戏类加载器
     */
    private static void installHudRenderHook(Instrumentation instrumentation,
                                             EmbeddedAsmLoader asmLoader, ClassLoader gameLoader) {
        Class<?> hud = null;
        dev.nocturne.client.mapping.Mapping mapping = currentMapping();
        if (mapping != null) {
            for (String name : mapping.classNameCandidates(
                    dev.nocturne.client.mapping.ClassType.HUD)) {
                hud = loadNoInit(name.replace('/', '.'), gameLoader);
                if (hud != null) {
                    break;
                }
            }
        }
        if (hud == null) {
            log("hud render hook: Gui class not found");
            return;
        }
        for (java.lang.reflect.Method method : hud.getDeclaredMethods()) {
            // 不按名字过滤：intermediary 环境里 HUD 入口叫 method_1753，官方名才是 render。
            // 判定依据只有「形如 (GuiGraphics, *)V」这一条。
            Class<?>[] parameters = method.getParameterTypes();
            if (parameters.length != 2 || parameters[0] == null
                    || parameters[0].isPrimitive()
                    || method.getReturnType() != void.class) {
                continue;
            }
            // 判定首参是绘制上下文：1.20+ 是 GuiGraphics（优先按映射表类名，其次 hasFill 特征），
            // 1.16–1.19 是 PoseStack（第二个形参为 float，即 Gui.render(PoseStack,float)）。
            // 1.21.1 的 class_332 不满足 hasFill（fill 全是带 RenderType 的重载），所以类名匹配是主路径。
            boolean isGraphics = isGuiGraphicsType(parameters[0], currentMapping());
            if (!isGraphics && parameters[1] != float.class) {
                continue;
            }
            String descriptor = "(L" + parameters[0].getName().replace('.', '/')
                    + ";" + typeDescriptor(parameters[1]) + ")V";
            if (isGraphics) {
                registerGuiDrawHook(instrumentation, asmLoader,
                        hud.getName().replace('.', '/'), method.getName(), descriptor, HUD_HOOK_METHOD);
                log("hud render hook: " + hud.getName() + "." + method.getName() + descriptor);
            } else {
                // 1.16–1.19：末尾路径上 PoseStack 形参已被 StackMapTable 标成 top，末尾 aload 会
                // 触发 VerifyError（1.16.5 实测 "Bad local variable type"）。改为开头捕获、末尾消费。
                registerDeferredHook(instrumentation, asmLoader,
                        hud.getName().replace('.', '/'), method.getName(), descriptor,
                        HUD_CAPTURE_METHOD, HUD_DEFERRED_METHOD);
                log("hud render hook (capture+defer): " + hud.getName() + "." + method.getName()
                        + descriptor);
            }
            return;
        }
        log("hud render hook: render(GuiGraphics-like, *) not found in " + hud.getName());
    }


    /**
     * 手动跑一遍转换器，得到改写后的字节码；没有变化时返回 {@code null}。
     *
     * <p>为什么不用 {@code retransformClasses}：Fabric 的 {@code KnotClassLoader} 用
     * {@code defineClass} 直接定义游戏类，JVM 的转换链不会回调后注册的 transformer
     * （1.21.1 实测：通道与可改性都正常，{@code transform} 却一次都没执行）。
     *
     * @param target      目标类（已加载）
     * @param transformer 转换器
     * @param internalName 目标类内部名（斜杠形式）
     * @param method      目标方法名（仅用于日志）
     * @return 改写后的字节码；无变化时为 {@code null}
     */
    /**
     * 从类的 code source（通常是游戏的 intermediary jar）读原始字节码。
     *
     * <p>存在的原因：Fabric 的 {@code KnotClassLoader} 用 {@code defineClass} 定义游戏类，
     * 既不暴露 {@code .class} 资源，也不让 JVM 的转换链回调后注册的 transformer。
     * 但原始字节码一直在它的 code source jar 里，可以直接读。
     *
     * @param target       目标类
     * @param internalName 内部名（斜杠形式）
     * @return 字节码；拿不到时为 {@code null}
     */
    /**
     * 从目标类的加载器自身 URL 里读原始字节码。
     *
     * <p>首选路径：Fabric 的 {@code KnotClassLoader} 继承 {@link java.net.URLClassLoader}，
     * 它的 URL 列表就是重映射后的游戏 jar。这比猜目录可靠——加载器必然知道自己的 jar 在哪。
     *
     * @param target       目标类
     * @param internalName 内部名（斜杠形式）
     * @return 字节码；拿不到时为 {@code null}
     */
    private static byte[] readClassFromLoaderUrls(Class<?> target, String internalName) {
        ClassLoader loader = target.getClassLoader();
        if (!(loader instanceof java.net.URLClassLoader)) {
            log("redefine: " + internalName + " loader is not URLClassLoader ("
                    + (loader == null ? "bootstrap" : loader.getClass().getName()) + ")");
            return null;
        }
        java.net.URL[] urls = ((java.net.URLClassLoader) loader).getURLs();
        if (urls == null || urls.length == 0) {
            log("redefine: " + internalName + " loader has no URLs");
            return null;
        }
        for (java.net.URL url : urls) {
            if (url == null || !"file".equals(url.getProtocol())) {
                continue;
            }
            try {
                java.io.File file = new java.io.File(url.toURI());
                if (!file.isFile() || !file.getName().endsWith(".jar")) {
                    continue;
                }
                byte[] bytes = readFromJar(file, internalName);
                if (bytes != null) {
                    log("redefine: bytes from loader url " + file.getAbsolutePath());
                    return bytes;
                }
            } catch (Throwable ignored) {
                // 单个 URL 解析失败不影响其它候选。
            }
        }
        log("redefine: " + internalName + " not found in " + urls.length + " loader urls");
        return null;
    }

    private static byte[] readClassFromCodeSource(Class<?> target, String internalName) {
        try {
            java.security.CodeSource source = target.getProtectionDomain().getCodeSource();
            if (source == null || source.getLocation() == null) {
                return null;
            }
            java.io.File file = new java.io.File(source.getLocation().toURI());
            if (!file.isFile()) {
                return null;
            }
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(file)) {
                java.util.zip.ZipEntry entry = zip.getEntry(internalName + ".class");
                if (entry == null) {
                    return null;
                }
                try (java.io.InputStream stream = zip.getInputStream(entry)) {
                    java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int read;
                    while ((read = stream.read(chunk)) >= 0) {
                        buffer.write(chunk, 0, read);
                    }
                    return buffer.toByteArray();
                }
            }
        } catch (Throwable t) {
            log("redefine: code source read failed for " + internalName + " -> " + t);
            return null;
        }
    }

    /**
     * 跑一遍转换器并判断结果是否有变化。
     *
     * @param target       目标类
     * @param transformer  转换器
     * @param internalName 内部名
     * @param original     原始字节码
     * @return 改写后的字节码；无变化时为 {@code null}
     */
    private static byte[] transformBytes(Class<?> target, ClassFileTransformer transformer,
                                         String internalName, byte[] original) {
        try {
            byte[] patched = transformer.transform(target.getClassLoader(), internalName, target,
                    null, original);
            if (patched == null || java.util.Arrays.equals(original, patched)) {
                return null;
            }
            return patched;
        } catch (Throwable t) {
            log("redefine: transform failed for " + internalName + " -> " + t);
            return null;
        }
    }

    /**
     * 从 Fabric 的重映射产物里读原始字节码。
     *
     * <p>Fabric 把游戏类重映射后放在
     * {@code <实例>/.fabric/remappedJars/minecraft-<版本>-<loader>/client-intermediary.jar}，
     * 而 {@code KnotClassLoader} 用 {@code defineClass} 定义这些类，不暴露 {@code .class}
     * 资源、code source 也不指向可读文件（1.21.1 实测三条路都为空）。
     *
     * @param internalName 内部名（斜杠形式）
     * @return 字节码；找不到时为 {@code null}
     */
    private static byte[] readClassFromFabricJar(String internalName) {
        // 候选根：游戏工作目录（Fabric 启动时就是实例目录）、以及向上两级（.minecraft）。
        // Fabric 自己设的系统属性：直接指向重映射后的游戏 jar。
        String gameJar = System.getProperty("fabric.gameJarPath");
        if (gameJar != null && !gameJar.isEmpty()) {
            byte[] bytes = readFromJar(new java.io.File(gameJar), internalName);
            if (bytes != null) {
                log("redefine: bytes from " + gameJar);
                return bytes;
            }
        }
        log("redefine: user.dir=" + System.getProperty("user.dir")
                + " fabric.gameJarPath=" + gameJar);
        java.util.List<java.io.File> roots = new java.util.ArrayList<java.io.File>();
        String userDir = System.getProperty("user.dir");
        if (userDir != null) {
            java.io.File dir = new java.io.File(userDir);
            roots.add(dir);
            roots.add(new java.io.File(dir, "versions"));
            roots.add(new java.io.File(dir, ".minecraft"));
        }
        for (java.io.File root : roots) {
            byte[] found = findRemappedJar(root, internalName);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * 在候选根下搜索 Fabric 的 remappedJars 目录并读目标条目。
     *
     * @param root         搜索起点
     * @param internalName 内部名
     * @return 字节码；未找到时为 {@code null}
     */
    private static byte[] findRemappedJar(java.io.File root, String internalName) {
        if (root == null || !root.isDirectory()) {
            log("redefine: root not a directory: "
                    + (root == null ? "null" : root.getAbsolutePath()));
            return null;
        }
        // 直接就是实例目录（Fabric 启动时 user.dir 即实例目录）。
        byte[] direct = scanRemappedJars(java.nio.file.Paths.get(root.getAbsolutePath(),
                ".fabric", "remappedJars").toFile(), internalName);
        if (direct != null) {
            return direct;
        }
        java.io.File versions = new java.io.File(root, "versions");
        java.io.File[] instances = versions.listFiles();
        if (instances == null) {
            return null;
        }
        for (java.io.File instance : instances) {
            byte[] bytes = scanRemappedJars(
                    new java.io.File(instance, ".fabric/remappedJars"), internalName);
            if (bytes != null) {
                return bytes;
            }
        }
        return null;
    }

    /**
     * 扫描一个 remappedJars 目录下的所有 jar，按内部名取字节码。
     *
     * @param remapped    {@code .fabric/remappedJars} 目录
     * @param internalName 内部名
     * @return 字节码；未找到时为 {@code null}
     */
    private static byte[] scanRemappedJars(java.io.File remapped, String internalName) {
        java.io.File[] mods = remapped == null ? null : remapped.listFiles();
        if (mods == null) {
            log("redefine: remapped missing: " + (remapped == null ? "null"
                    : remapped.getAbsolutePath() + " isDir=" + remapped.isDirectory()));
            return null;
        }
        for (java.io.File mod : mods) {
            java.io.File[] jars = mod.listFiles();
            if (jars == null) {
                continue;
            }
            for (java.io.File jar : jars) {
                if (!jar.getName().endsWith(".jar")) {
                    continue;
                }
                byte[] bytes = readFromJar(jar, internalName);
                if (bytes != null) {
                    log("redefine: bytes from " + jar.getAbsolutePath());
                    return bytes;
                }
            }
        }
        return null;
    }

    /**
     * 从 jar 中读一个条目。
     *
     * @param jar          目标 jar
     * @param internalName 内部名
     * @return 字节码；条目不存在时为 {@code null}
     */
    private static byte[] readFromJar(java.io.File jar, String internalName) {
        // 显式 UTF-8：中文实例名（"测试-1.21.1-Fabric"）在默认字符集下会让 ZipFile 打不开。
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar,
                java.nio.charset.StandardCharsets.UTF_8)) {
            java.util.zip.ZipEntry entry = zip.getEntry(internalName + ".class");
            if (entry == null) {
                return null;
            }
            try (java.io.InputStream stream = zip.getInputStream(entry)) {
                java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int read;
                while ((read = stream.read(chunk)) >= 0) {
                    buffer.write(chunk, 0, read);
                }
                return buffer.toByteArray();
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] patchBytes(Class<?> target, ClassFileTransformer transformer,
                                     String internalName, String method) {
        // 调用方传的是点号形式的类名（targetClass），jar 条目与资源路径都用斜杠形式。
        // 不转的话 zip.getEntry("net.minecraft.class_437.class") 永远查不到（1.21.1 实测）。
        internalName = internalName.replace('.', '/');
        byte[] original;
        // 两类来源都试：Class.getResourceAsStream 走类自身的归属加载器；ClassLoader 路径走
        // 类路径根。Fabric 的 KnotClassLoader 对游戏类往往只对后者有响应。
        java.io.InputStream in = target.getResourceAsStream("/" + internalName + ".class");
        if (in == null && target.getClassLoader() != null) {
            in = target.getClassLoader().getResourceAsStream(internalName + ".class");
        }
        if (in == null) {
            // 第三条路：Fabric 的 KnotClassLoader 不把游戏类暴露成 .class 资源，但原始字节码
            // 就在它的 code source（client-intermediary.jar）里。直接从那个 jar 读。
            byte[] fromJar = readClassFromLoaderUrls(target, internalName);
            if (fromJar == null) {
                fromJar = readClassFromCodeSource(target, internalName);
            }
            if (fromJar == null) {
                fromJar = readClassFromFabricJar(internalName);
            }
            if (fromJar == null) {
                log("redefine: class bytes unavailable for " + internalName);
                return null;
            }
            return transformBytes(target, transformer, internalName, fromJar);
        }
        try (java.io.InputStream stream = in) {
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = stream.read(chunk)) >= 0) {
                buffer.write(chunk, 0, read);
            }
            original = buffer.toByteArray();
        } catch (Throwable t) {
            log("redefine: read failed for " + internalName + " -> " + t);
            return null;
        }
        try {
            byte[] patched = transformer.transform(target.getClassLoader(), internalName, target,
                    null, original);
            if (patched == null || java.util.Arrays.equals(original, patched)) {
                return null;
            }
            return patched;
        } catch (Throwable t) {
            log("redefine: transform failed for " + internalName + " -> " + t);
            return null;
        }
    }

    private static void registerGuiDrawHook(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader,
                                            String targetClass, String method, String descriptor,
                                            String hookMethod) {
        // 单点末尾注入会 aload 已被 StackMapTable 裁成 top 的形参槽（1.16.5 实测 VerifyError）。
        // 所有绘制入口统一改为开头捕获、末尾无参消费；HUD 与 Screen 各有一套现成钩子。
        String captureMethod = HUD_HOOK_METHOD.equals(hookMethod)
                ? HUD_CAPTURE_METHOD : SCREEN_CAPTURE_METHOD;
        String deferredMethod = HUD_HOOK_METHOD.equals(hookMethod)
                ? HUD_DEFERRED_METHOD : SCREEN_DEFERRED_METHOD;
        ClassFileTransformer transformer = asmLoader.createDeferredCallbackTransformer(
                targetClass, method, descriptor, GUI_HOOK_OWNER, captureMethod, deferredMethod);
        registerGuiDrawHook(instrumentation, transformer, targetClass, method);
    }

    /**
     * 注册 1.16–1.19 的绘制入口：开头捕获 {@code PoseStack}、末尾消费。
     *
     * <p>不能用单点末尾注入：{@code Gui.render(PoseStack,float)} / {@code Screen.render(...)}
     * 末尾的 StackMapTable 已把形参槽标成 {@code top}，末尾 {@code aload} 会被判
     * {@code VerifyError}（1.16.5 实测）。
     */
    private static void registerDeferredHook(Instrumentation instrumentation,
                                             EmbeddedAsmLoader asmLoader,
                                             String targetClass, String method,
                                             String descriptor, String captureMethod,
                                             String deferredMethod) {
        ClassFileTransformer transformer = asmLoader.createDeferredCallbackTransformer(
                targetClass, method, descriptor, GUI_HOOK_OWNER, captureMethod, deferredMethod);
        registerGuiDrawHook(instrumentation, transformer, targetClass, method);
    }

    /**
     * 注册一个已构造好的绘制钩子转换器，并对已加载的目标类立即打补丁。
     *
     * @param instrumentation 插桩句柄
     * @param transformer     钩子转换器；{@code null} 时直接返回
     * @param targetClass     目标类名（点号形式）
     * @param method          目标方法名（仅用于日志）
     */
    private static void registerGuiDrawHook(Instrumentation instrumentation,
                                            final ClassFileTransformer transformer,
                                            String targetClass, String method) {
        if (transformer == null) {
            return;
        }
        // 诊断包装：确认转换器真的被调用过。Fabric 环境里 retransformClasses 会静默不生效
        // （目标类被 Mixin 改写过、或转换器被后续 transformer 覆盖），只靠 addTransformer
        // 成功无法判断钩子是否落地。
        final String targetInternalName = targetClass.replace('.', '/');
        ClassFileTransformer wrapper = new ClassFileTransformer() {
            @Override
            public byte[] transform(ClassLoader loader, String className, Class<?> beingRedefined,
                                    java.security.ProtectionDomain domain, byte[] classfileBuffer) {
                if (className == null || !className.equals(targetInternalName)) {
                    return null;
                }
                try {
                    byte[] out = transformer.transform(loader, className, beingRedefined, domain,
                            classfileBuffer);
                    log("hook transform: " + className + "." + method
                            + " -> " + (out == null ? "unchanged" : out.length + "B"));
                    return out;
                } catch (Throwable t) {
                    log("hook transform failed: " + className + "." + method + " -> " + t);
                    return null;
                }
            }
        };
        try {
            instrumentation.addTransformer(wrapper, true);
            GUI_TRANSFORMERS.add(wrapper);
        } catch (Throwable t) {
            log("could not register gui draw hook on " + targetClass + ": " + t);
            return;
        }
        // 诊断：确认转换器实例与接口由同一加载器解析。子加载器若自己定义了一份
        // ClassFileTransformer，JVM 会把它当成"不是 ClassFileTransformer"而静默跳过。
        log("transformer impl loader=" + transformer.getClass().getClassLoader()
                + " class=" + transformer.getClass().getName()
                + " ifaceLoader=" + ClassFileTransformer.class.getClassLoader());
        // 目标类可能已被加载：显式重转换一次，否则要等下一次加载（那时可能永远不重载）。
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (targetClass.equals(loaded.getName())) {
                // 走 redefineClasses 而不是 retransformClasses：Fabric 的 KnotClassLoader 用
                // defineClass 直接定义游戏类，JVM 的 retransform 链不会回调我们的 transformer
                // （1.21.1 实测：addTransformer 成功、类 modifiable、但 transform 从不执行）。
                // redefine 是独立通道：我们自己跑一遍 transformer，把结果直接交给 JVM。
                try {
                    byte[] current = captureCurrentBytes(instrumentation, loaded);
                    if (current != null && containsAscii(current, GUI_HOOK_OWNER)) {
                        log("gui draw hook already applied by retransform: " + targetClass);
                        break;
                    }
                    byte[] patched = current != null
                            ? wrapper.transform(loaded.getClassLoader(), targetInternalName,
                                    loaded, null, current)
                            : patchBytes(loaded, transformer, targetClass, method);
                    if (patched == null) {
                        log("redefine skipped (no bytecode change): " + targetClass + "." + method);
                    } else {
                        log("redefine: " + targetClass + " super=" + loaded.getSuperclass()
                                + " ifaces=" + java.util.Arrays.toString(loaded.getInterfaces()));
                        instrumentation.redefineClasses(
                                new java.lang.instrument.ClassDefinition(loaded, patched));
                        log("redefine applied: " + targetClass + "." + method + " (" + patched.length + "B)");
                    }
                } catch (Throwable t) {
                    log("redefine " + targetClass + " failed: " + t);
                }
                break;
            }
        }
        log("gui draw hook registered on " + targetClass + "." + method);
    }

    /**
     * 注册一个帧钩子转换器，并在目标类已加载时立即重转换。
     *
     * @param instrumentation 插桩句柄
     * @param asmLoader 内嵌 ASM 子加载器，用于创建转换器
     * @param targetInternalName 目标类内部名（斜杠形式）
     * @param method 目标方法名
     * @param descriptor 目标方法描述符
     */
    private static void registerFrameHook(Instrumentation instrumentation, EmbeddedAsmLoader asmLoader,
                                          String targetInternalName, String method, String descriptor) {
        ClassFileTransformer transformer =
                asmLoader.createTransformer(targetInternalName, method, descriptor);
        if (transformer == null) {
            return;
        }
        try {
            // canRetransform=true：目标类此刻可能已被加载，注册后需立即重转换才能补上钩子。
            instrumentation.addTransformer(transformer, true);
        } catch (Throwable t) {
            log("could not register transformer for " + targetInternalName + ": " + t);
            return;
        }
        // 两类情况：目标类已加载 → 显式 retransform 立刻打补丁；尚未加载 → 保持注册，
        // 待其首次加载时由 transformer 自动处理。
        // 同名类可能有多份（Fabric 下 LWJGL 常被 KnotClassLoader 与会话加载器各加载一次），
        // 只改第一份会让「钩子已注册」与「钩子从未触发」同时成立（实测）。这里全部改写。
        int patchedCount = 0;
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (!targetInternalName.replace('/', '.').equals(loaded.getName())) {
                continue;
            }
            ClassLoader owner = loaded.getClassLoader();
            // 已加载 → 必须立刻打补丁。Fabric 环境里 retransformClasses 不会回调 transformer
            // （KnotClassLoader 直接用 defineClass），只能自己跑一遍再 redefine。
            // GLFW / Display 是第三方库、不会被 Mixin 改写，所以 redefine 的结构校验能过。
            try {
                byte[] patched = patchBytes(loaded, transformer, targetInternalName, method);
                if (patched == null) {
                    log("frame hook: no bytecode change for " + targetInternalName
                            + " loader=" + owner);
                    continue;
                }
                instrumentation.redefineClasses(
                        new java.lang.instrument.ClassDefinition(loaded, patched));
                patchedCount++;
                log("frame hook registered on " + targetInternalName + " loader=" + owner
                        + "; awaiting first frame");
            } catch (Throwable t) {
                log("redefine failed for " + targetInternalName + " loader=" + owner + ": " + t);
            }
        }
        if (patchedCount > 0) {
            return;
        }
        log(targetInternalName + " not loaded yet; frame hook will apply when it loads");
    }

    /**
     * 绑定 GL 能力，并把点击式 GUI 叠加层挂到帧钩子上。
     *
     * <p>任一步骤失败（GL 未加载、无可用入口、后端不可用）都只记录日志并放弃叠加层，
     * 绝不向上抛出——绝不能因为叠加层问题影响游戏本身的运行。
     */
    private static void installOverlay(Instrumentation instrumentation) {
        if (overlayInstalled) {
            log("overlay already installed; skipping repeat");
            return;
        }
        try {
            // 用游戏实际加载的类加载器：Fabric/Forge 下游戏跑在隔离类加载器中，
            // 系统类加载器看不到 LWJGL。
            Class<?> gl11 = findLoadedClass(instrumentation, "org.lwjgl.opengl.GL11");
            ClassLoader loader = gl11 != null
                    ? gl11.getClassLoader()
                    : ClassLoader.getSystemClassLoader();
            // 交给 OverlayBootstrap：它在 GL 真正可用后才安装，模组路径复用同一套逻辑。
            // trace(true) 已在 start() 里、注册转换器之前打开（见 M-82），此处不再重复。
            // 绘制钩子不需要任何预置配置：它只把当帧绘制上下文交给 bootstrap 层的汇，
            // 而汇由这里的 install 注册（静态状态必须放 bootstrap 层，见 GuiDrawHook 的说明）。
            OverlayBootstrap.install(loader, instrumentation, guiToggleKey, openGuiOnInstall);
            // 只有真正交给 OverlayBootstrap 之后才标记完成；失败允许下一次 attach 重试，
            // 但成功路径绝不会重复注册（重复 install 会把 listener 加第二遍）。
            overlayInstalled = true;
            log("overlay bootstrap registered; toggle key=" + guiToggleKey);
        } catch (Throwable t) {
            log("overlay attach failed: " + t);
        }
    }

    /** 以不初始化方式探测类存在（K2）；失败返回 {@code null}。 */
    private static Class<?> loadNoInit(String className, ClassLoader loader) {
        try {
            return Class.forName(className, false, loader);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 在已加载类中查找指定名字的类。
     *
     * <p>必须经由游戏自己的类加载器定位 GL：Fabric/Forge 下游戏跑在隔离的类加载器中，
     * 系统类加载器看不到 LWJGL 的类文件。
     *
     * @param instrumentation 插桩句柄，为 null 时直接返回 null
     * @param className 类名（如 {@code org.lwjgl.opengl.GL11}）
     * @return 找到的 {@link Class}，未加载或句柄缺失时返回 null
     */
    private static Class<?> findLoadedClass(Instrumentation instrumentation, String className) {
        if (instrumentation == null) {
            return null;
        }
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (className.equals(loaded.getName())) {
                return loaded;
            }
        }
        return null;
    }

    /**
     * 为当前运行的构建挑选映射表，并记为本次会话唯一的映射（{@link #currentMapping()}）。
     *
     * <p>版本由注入器的 {@code mcVersion=} 参数或 Fabric 的 Minecraft 元数据传入，
     * 运行时不靠游戏类猜版本。表名就是 {@code /mappings-<版本>.json}。
     * 版本未知或表缺失时退化为恒等映射，并打印原因。
     *
     * <p>单一来源：叠加层等下游**不得**再自己猜版本——那会让 1.16.5~1.21.x 这类混淆版本误用
     * 1.8.9 的表（名字全错，界面一片空白）。
     *
     * @return Minecraft 类名/字段名映射，永不为 null
     */
    private static dev.nocturne.client.mapping.Mapping selectMapping() {
        String version = mcVersion;
        if (version == null || version.isEmpty() || "unknown".equals(version)) {
            // 注入器没给出可用版本：只能退化为恒等映射，并留日志说明后果。
            log("mcVersion unknown; using identity mapping (obfuscated builds need an explicit mcVersion)");
            return remember(new dev.nocturne.client.mapping.IdentityMapping());
        }
        // 表优先：未混淆版本（26.x）的表里成员名等于规范名，但**携带 absent 标记**——
        // 某个成员在该版本不存在时必须能明确告知模块，而不是等到反射抛异常。
        try {
            dev.nocturne.client.mapping.ObfuscatedMapping mapping =
                    dev.nocturne.client.mapping.ObfuscatedMapping.load("/mappings-" + version + ".json");
            // 文件名与内容必须一致：复制/生成写错版本时，整套映射会静默错位到另一个版本——
            // 名字全部对不上、功能全废，而日志只说"表加载成功"，比加载失败难查得多。
            String declared = mapping.version();
            if (!version.equals(declared)) {
                log("mapping table version mismatch: mappings-" + version + ".json declares '"
                        + declared + "'; using identity mapping");
                return remember(new dev.nocturne.client.mapping.IdentityMapping());
            }
            log("mapping table loaded: mappings-" + version + ".json (" + mapping.describe() + ")");
            return remember(mapping);
        } catch (Throwable missing) {
            // 只有「该版本确实没有表」时才用恒等映射；这必须是可诊断的，不能静默。
            log("no mapping table for mcVersion=" + version + " (" + missing.getMessage()
                    + "); using identity mapping");
            return remember(new dev.nocturne.client.mapping.IdentityMapping());
        }
    }

    /** 本次会话选定的映射表；由 {@link #selectMapping} 写入，下游只读复用。 */
    private static volatile dev.nocturne.client.mapping.Mapping selectedMapping;

    /** 记录本次会话唯一的映射表并返回它。 */
    private static dev.nocturne.client.mapping.Mapping remember(
            dev.nocturne.client.mapping.Mapping mapping) {
        selectedMapping = mapping;
        return mapping;
    }

    /**
     * 本次会话选定的映射表；尚未选择时返回恒等映射（并打一次日志说明）。
     *
     * <p>供叠加层等下游复用，避免它们各自猜版本。
     *
     * @return 映射表，永不为 null
     */
    static dev.nocturne.client.mapping.Mapping currentMapping() {
        dev.nocturne.client.mapping.Mapping mapping = selectedMapping;
        if (mapping == null) {
            log("mapping requested before selection; using identity mapping");
            return new dev.nocturne.client.mapping.IdentityMapping();
        }
        return mapping;
    }

    /**
     * 判断指定类此刻是否已加载。
     *
     * <p>这是探测运行版本的廉价手段：先启动的游戏必然已经加载过自己的主类。
     *
     * @param instrumentation 插桩句柄，为 null 时视为未加载
     * @param className 类名
     * @return 已加载返回 true
     */
    private static boolean isLoaded(Instrumentation instrumentation, String className) {
        if (instrumentation == null) {
            return false;
        }
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (className.equals(loaded.getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从 agent 参数中解析目标 Minecraft 版本族（{@code mcVersion=1.8.9}）。
     *
     * <p>缺失或畸形时返回 {@code "unknown"}：此时映射选择会退化为恒等映射并打日志，
     * 而不是猜一个版本——猜错会让模块静默失败。
     *
     * @param agentArgs 代理参数字符串，可为 null
     * @return 版本族字符串，未知时为 {@code "unknown"}
     */
    private static String parseVersion(String agentArgs) {
        if (agentArgs == null || agentArgs.isEmpty()) {
            return "unknown";
        }
        for (String part : agentArgs.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.startsWith("mcVersion=")) {
                continue;
            }
            String raw = trimmed.substring("mcVersion=".length()).trim();
            if (raw.isEmpty()) {
                continue;
            }
            // 只允许版本号字符，避免把别的选项内容当成版本拼进资源名。
            if (!raw.matches("[0-9][0-9.]*")) {
                log("mcVersion looks malformed: " + raw + "; treating it as unknown");
                return "unknown";
            }
            return raw;
        }
        return "unknown";
    }

    /**
     * 从 agent 参数中解析 GUI 开关按键。
     *
     * <p>参数由注入器以逗号分隔的 {@code key=value} 形式传入（JDK attach 的 options 约定），
     * 其中 {@code guiKey=<VK>} 是 AWT 虚拟键码（跨任务契约 K1）。只接受 {@code 0..0xFFFF} 这个
     * AWT VK 合法范围：越界值会被后续的键码翻译悄悄丢成「永不按下」，不如在这里就退回默认键并
     * 留下日志。任何畸形输入（非数字、缺值、越界）一律回退右 Shift——一个拼错的参数不该让整个
     * GUI 无法唤出（L-52）。
     *
     * @param agentArgs 代理参数字符串，可为 null
     * @return 解析出的 AWT VK 码，或默认的 {@link #VK_RIGHT_SHIFT}
     */
    private static int parseToggleKey(String agentArgs) {
        if (agentArgs == null || agentArgs.isEmpty()) {
            return VK_RIGHT_SHIFT;
        }
        for (String part : agentArgs.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.startsWith("guiKey=")) {
                continue;
            }
            String raw = trimmed.substring("guiKey=".length()).trim();
            try {
                int code = Integer.parseInt(raw);
                if (code < 0 || code > 0xFFFF) {
                    log("guiKey out of AWT VK range (0..65535): " + raw
                            + "; falling back to right shift (" + VK_RIGHT_SHIFT + ")");
                    return VK_RIGHT_SHIFT;
                }
                return code;
            } catch (NumberFormatException malformed) {
                log("guiKey is not a number: " + raw
                        + "; falling back to right shift (" + VK_RIGHT_SHIFT + ")");
                return VK_RIGHT_SHIFT;
            }
        }
        return VK_RIGHT_SHIFT;
    }

    /**
     * 解析 {@code openGui=true} 选项。
     *
     * @param agentArgs agent 参数字串，可为 {@code null}
     * @return 是否要在装好叠加层后直接打开界面
     */
    private static boolean parseOpenGui(String agentArgs) {
        // 系统属性通道方便真机验收：注入器 CLI 没有透传 openGui 的入口，而 LWJGL2 DirectInput
        // 让合成按键到不了游戏；加上 -Dnocturne.openGui=true 就能在注入后直接看到界面。
        String property = System.getProperty("nocturne.openGui");
        if (property != null && !"false".equalsIgnoreCase(property) && !"0".equals(property)) {
            return true;
        }
        if (agentArgs == null || agentArgs.isEmpty()) {
            return false;
        }
        for (String part : agentArgs.split(",")) {
            if ("openGui=true".equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    /** 统一的日志输出，统一加 {@code [nocturne]} 前缀，便于在游戏日志中检索。 */
    private static void log(String message) {
        // 1.8.9 的 stdout 不进 logs/latest.log：走 AgentLog（优先 Log4j2，失败回退 stdout）。
        AgentLog.info(message);
    }
}
