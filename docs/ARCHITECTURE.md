# nocturne-client 架构设计

## 1. 总体目标

一个 **JVM 注入式 Minecraft 客户端**，单 jar 同时扮演两种角色：

1. **注入器**（双击 / CLI / WinUI 套壳）：扫描运行中的 Minecraft，把自身作为 agent 注入。
2. **被注入的 agent**（`-javaagent` / attach）：在目标 JVM 内安装客户端与 GUI 叠加层。

覆盖 **Minecraft 1.8.9 – 26.3**，平台 **Windows / macOS / Linux**。

> 主路径是注入（attach / `-javaagent`）；**Fabric 模组是第二条通道**，入口为
> `NocturneModEntry` + `nocturne.mixins.json`，钩子只由 `NocturneMixinPlugin#postApply`
> 手写 ASM 织入。模组路径拿不到 `Instrumentation`，因此不用它做帧钩子；
> Forge/NeoForge 入口不存在。

## 2. 硬性约束

| 约束 | 原因 |
|---|---|
| 目标 JVM 内运行的所有类 **必须编译为 Java 8 字节码（52.0）** | 客户端要注入 1.8.9（JVM 8）。更高版本字节码会被 `UnsupportedClassVersionError` 拒绝 |
| Mixin 只用于 Fabric 通道，且只在 `IMixinConfigPlugin#postApply` 手写 ASM | attach 主路径统一走 JVMTI + ASM；Knot 用 `defineClass` 定义游戏类，`@Inject` 又会绑定版本专属形参类型 |
| 只依赖 Java 8 API（目标 JVM 内代码） | 现代 API（`ProcessHandle`、`List.of`…）禁止出现在 `agent/ client/ ui/` |
| 反射优先 | 1.8.9 与 26.x 的类名/签名差异巨大，跨版本适配层必须能在运行时解析 |
| ASM 变换不得用 `COMPUTE_FRAMES` | 自定义 ClassLoader 下 `getCommonSuperClass` 会崩。改用 `ClassWriter(reader, COMPUTE_MAXS)` + `reader.accept(visitor, 0)` 保留原 StackMapTable |
| 异常绝不传播回被补丁的游戏方法 | 帧回调是插桩进去的，一个未捕获异常会让游戏崩在任意位置 |

## 3. 模块划分与依赖

```
nocturne-client/
├── core/        注入侧：进程发现、attach、载荷容器、CLI 入口
├── injector/    注入器 GUI（Swing + FlatLaf + MigLayout）
├── agent/       被注入侧：premain/agentmain 接线、帧钩子与绘制钩子、叠加层装配
├── client/      客户端核心：模块与值框架、事件总线、映射层、反射桥、bootstrap 层分发器
├── ui/          自绘 ClickGUI 与 HUD（四个绘制后端，见 3.4）
├── dist/        纯聚合模块（无源码），合并上述五者成单 jar
├── launcher/    Windows 启动器壳（WPF / .NET 8）——**不在 Gradle 构建内**，见 3.6
├── tools/mapping/  映射表生成器（Python）——**不在 Gradle 构建内**
└── vendor/      第三方源码快照（Setsuna / Vape）——只作参考与许可留存，不参与构建
```

依赖图是**森林**，不是链：

```
injector ──→ core                (注入侧：GUI 依赖注入逻辑)
agent ──→ client, ui             (被注入侧：agent 同时是 ui 的宿主)
ui ──────→ client
core, client                     (叶子)
dist ────→ 全部
launcher ──→ (无编译期依赖)        (运行期把 dist jar 当子进程驱动)
```

`core` 与 `client` 都是叶子，没有循环依赖。注入器不依赖客户端，因此能独立启动。

### 3.1 core（注入侧）

| 组件 | 职责 |
|---|---|
| `Nocturne` | `main`：工具 jar 自举 → 解析 `--pid`/`--list-json` → 扫描 → `Attacher.attach` |
| `attach.ProcessScanner` | 跨平台枚举 JVM 进程并识别 Minecraft（Windows `tasklist /V` + PowerShell CIM；Unix `ps -e -o pid=,comm=,args=`） |
| `attach.Attacher` | attach 策略链：`JdkAttachStrategy` 打头（JDK 自带 API，存在即最快），失败后按平台再试 `WindowsAttachStrategy`（Windows）或 `PosixAttachStrategy`（Linux/macOS）；`attach` 返回胜出策略名，CLI 据此打印 `attach strategy: <name>` |
| `attach.JdkAttachStrategy` | 反射 `com.sun.tools.attach.VirtualMachine`；容忍 JDK 9+ 客户端对 JDK 8 目标的响应格式误报 |
| `attach.WindowsAttachStrategy` / `attach.WindowsAttachNative` / `attach.NativeLibraryLoader` | 自实现 attach（Windows x64）：从 jar 资源解出 `native/windows-x64/nocturne-attach.dll`，用 Toolhelp 枚举目标模块、读其 `jvm.dll` 的 PE32+ 导出表解析 `JVM_EnqueueOperation`，按 Win64 ABI 用远线程桩投递 `load`，再经服务端命名管道读回结果。**已在官方 1.8.9 真机 + 裁剪 JRE 上实测通过**，全程不触碰 `jdk.attach`/`tools.jar` |
| `attach.PosixAttachStrategy` / `attach.PosixAttachNative` | 自实现 attach（Linux/macOS）：直连目标在 `<tmpdir>/.java_pid<pid>` 的 attach 监听域套接字（连接前校验该套接字属本用户），写入 `AttachProtocol` 线字节并读回结果；`native/{linux,macos}-<arch>/nocturne-attach.{so,dylib}` 由 `cc` 现地编译。**仅完成编译级校验（WSL gcc `-Werror`）与单测，尚未实机验证** |
| `attach.ToolsJarBootstrap` | JDK 8 下用带 `tools.jar` 的 classpath 重启自身 |
| `attach.AgentOptions` | 组装 `guiKey=<AWT VK>,mcVersion=<版本族>`；版本从目标命令行归一化 |
| `pack.PayloadPack` / `load.MemoryClassLoader` | AES-256-GCM + deflate 的载荷容器与内存类加载器。**已实现且有测试，但生产零调用** |

### 3.2 agent（被注入侧）

1. `premain` / `agentmain` → 同一个 `start()`，`AtomicBoolean` CAS 保证幂等。
2. 解析 agent 参数 `guiKey=`（畸形输入一律回退右 Shift 的哨兵 `0x1F01`）。
3. 在**守护线程** `nocturne-init` 上依次 `boot → installFrameHook → installOverlay`
   （在 `premain` 里同步初始化会拖死待插桩 JVM 的类加载）。
4. 两个 ASM9 转换器（未命中或解析失败一律返回 `null`，JVM 沿用原字节码——**绝不让插桩导致类加载失败**）：
   - `FrameHookTransformer`：在三个帧交换点织入**无参**调用 `NocturneRuntime.onFrame()`——
     `org/lwjgl/opengl/Display.update()V` / `org/lwjgl/glfw/GLFW.glfwSwapBuffers(J)V` /
     `org/lwjgl/sdl/SDLVideo.SDL_GL_SwapWindow(J)Z`（LWJGL2 / GLFW 两代用；SDL 栈不注册，见下）。
   - `CallbackHookTransformer`：把目标方法的**首个引用形参**交给钩子（描述符固定
     `(Ljava/lang/Object;)V`），可插在方法**开头**或**末尾**。末尾用于绘制入口——目标方法自己也要往
     同一个绘制上下文里画，插在开头的内容会被它随后画的内容盖住。26.x 用它接两个绘制入口
     （`Hud.extractRenderState`、`Screen.extractRenderStateWithTooltipAndSubtitles`）驱动 `GuiDrawHook`。
5. `EmbeddedAsmLoader` 用 child-first 子加载器从内嵌的加密载荷
   `dev/nocturne/agent/asm.pack`（`PayloadPack`：deflate + AES-256-GCM）解包出 ASM
   （同时覆盖转换器自身的类，否则它 import 的 ASM 解析不到内嵌副本）。
6. `OverlayBootstrap` 是**延迟安装器**（自身实现 `FrameListener`）：每帧重解析游戏类加载器
   里的 `GL11`，等第一帧真到来再装叠加层，成功后自摘。上限 600 次。SDL 栈（26.x）下 GL 全进程
   不可用，因此改走游戏自己的 `GuiGraphicsExtractor`（后端 `ExtractorRenderer`），由绘制钩子每帧把
   当帧绘制上下文喂进来；那个汇放在 **bootstrap 层**（见 3.5）——钩子与后端分属两个类加载器。

### 3.3 client（客户端核心）

- **模块框架**：`Module` 基类 + `ModuleRegistry`（按名唯一、分类查询、驱动闸门）
  + 值体系（`BooleanValue` / `NumberValue` / `ColorValue` / `ModeValue` / `TextValue` /
  `BoundsNumberValue` / `SlotValue` / `KeyValue` / `MultiBoolValue` / `GroupValue`）。
  每个 `Value` 都可用 `visibleWhen` 声明动态 GUI 条件；隐藏行高度归零。`GroupValue` 的展开状态与
  父组、子项自身条件共同决定子行可见性，六类扩展设置均有实际 Fatality 控件。
  分类为 `COMBAT` / `MOVEMENT` / `RENDER` / `WORLD` / `INVENTORY` / `PLAYER` / `MISC`；
  **当前注册 50 个模块**（1 个 combat、41 个 render、8 个 HUD 元素；Epsilon 视觉移植阶段 0–10），
  `TotemAnimationModule` 因无浮空图腾绘制钩子保留源码但不注册。
  模块按 `module.modules.<分类小写>` 分包、按分类连续注册。GUI 只为非空分类建立 Tab。
- **模块配置**：`ModuleConfigStore` 持久化 `{version, modules:{name:{enabled,bind,values}}}`，
  `module.name()`/`value.name()` 作键、跳过默认值；路径优先游戏实例目录
  （`user.dir/.nocturne/modules.json`，可用 `-Dnocturne.config.dir` 覆盖），不可写时回退
  `~/.nocturne/modules.json`。启用/设置/热键的成功写入触发 300ms 去抖保存；落盘用
  temp+fsync+备份+`ATOMIC_MOVE`。启动顺序为「加载配置 → 只对缺键模块套默认 → 调试开关」，
  `shutdown()/panic` 在禁用前 flush 并关闭存储（自销毁不得把全关状态写盘）；损坏文件改名
  `modules.json.corrupt[.n]` 保留现场，未知模块/项与类型不符只跳过该项。
- **战斗目标与旋转门**：`TargetManager` 内建好友过滤（永不攻击 `Friends` 名单里的玩家）与默认开启的
  视线过滤（`Options#lineOfSight`，映射缺失按可见处理）。`RotationController.request` 返回是否被更高优先级抢占，`isAimedAt(targetYaw,4°)`
  供攻击门判断是否已收敛；KillAura 每 tick 重建目标快照，未对准/请求被抢走时不发攻击。
  `GameplayHook` 记录攻击门结论，`ActionApi.attack` 只在原版攻击真正执行时返回 true，调用方据此
  才推进 `nextAttack`、扣 MultiAura 配额或重置蓄力。
- **事件总线**：`EventBus`，同步、先按优先级再按同级注册顺序、逐订阅者异常隔离。
  可取消事件默认跳过后续订阅者，`skipCancelled=true` 的订阅者仍接收；分发使用增删时重建的不可变快照。
  已有 PlayerTick / Motion / Packet / Render / Key / MouseButton / Attack / UseItem / WorldChange
  以及 MovementInput / Move / Screen / EntityJoin / Block / EntityRender 事件；PlayerTick.Pre 可取消整个本地玩家 tick，
  MoveEvent 直接改写 Entity.move 的 Vec3 或旧版 double 实参，MovementInputEvent 在每 tick 输入合成后
  修改前进/平移/跳跃/潜行/疾跑意图。26.x 的不可变 Input record 由事件层整体替换并同步 moveVector。
- **包队列**：`PacketController` 提供双向 FIFO hold/release/clear、连接身份校验和时序敏感直发。
  所有权按 owner token（模块实例）记账：多个模块同时 hold 同一方向互不拆台，`release(owner)`
  只放自己那一段，`releaseSome(owner,n)` 只做本 owner 的慢速放行；只有全部 owner 释放才开闸。
  KeepAlive / TeleportConfirm / PlayerCommand / ContainerClose 永不被压（服务端超时与回弹来源）。
  重放只用线程本地的“当前包身份”旁路这一个包，嵌套发送仍走正常事件/闸门。世界切换先
  `onWorldChange()` 递增 epoch、清 owner 与队列，再投递 `WorldChangeEvent`；在途 capture/drain
  因 epoch 不匹配丢弃，旧世界/旧连接包不会重放进新世界。RECEIVE 在 `channelRead0` 只入队并取消
  原调用，事件投递与原版 `Packet.handle` 统一由主线程 `ModuleTicker` drain 完成（cancel/setPacket
  仍先于处理）；需要同步丢弃的特例走纯判断的 `ReceiveFilter`（Netty 线程、线程安全）。
  `BlockRenderDispatcher` 的首双参门负责 XRay 的方块剔除；Timer 按版本写真实字段
  （1.8.9 `timerSpeed`、1.12.2 `tickLength=50/speed`、1.16.5+ `msPerTick=50/speed`），
  1.21+ 的 `DeltaTracker` 是接口、钩子显式标为不可用而不是假 woven，`GameRenderer` 门负责 NoFog/NoHurtCamera。
- **动作层**：`ActionApi` 提供攻击/点击、精确命中点放置、主副手使用与挥手、普通/静默换槽、
  容器点击/关闭、聊天/命令、raycast、速度/跳跃/疾跑、玩家命令包、移动包与 `readState`。
  `PlayerState` 额外携带当前槽、主副手数量、血量/吸收、攻击冷却和移动状态；单项缺失独立降级。
  `ActionBinder` 启动时读取打进 jar 的 `contract/actions.yaml`，按 `Mapping` 候选绑定真实 `Method`
  与构造器；全部未命中或调用失败时禁用该动作并只报一次。
  契约采用 YAML 1.2 的 JSON flow 语法，直接复用 Gson，不向游戏进程引入第二套 YAML 解析器。
  `place` 的 `BlockHitResult` 组装与 `InteractionHand.MAIN_HAND` 解析都在动作层，模块不直接反射游戏类。
- **跨版本适配**：
  - `Mapping` 抽象：把"规范名"翻译成运行时真实名。
  - `IdentityMapping`（26.1+，无混淆，原样返回）。
  - `ObfuscatedMapping`（查 `/mappings-<版本族>.json`，schema v2：每类/成员带
    `vanilla`/`fabric`/`forge`/`neoforge` 四套运行期名与配套 JNI 描述符，按候选顺序试；
    缺项由生成器标 `"absent": true`，运行期回退规范名并打一次性诊断日志）。
- **反射桥**：`GameBridge` 提供类解析（含限流重试）、映射字段读写、映射方法调用
  （描述符消歧 / 恒等映射下按实参推导重载）与成功缓存。**没有有类型的 wrapper 对象**——
  `player()` 返回裸 `Object`。
- **运行时**：`NocturneRuntime.onFrame()` 是帧广播器，四层防御：
  ThreadLocal 重入 → `tryLock` 非阻塞 → 逐监听器 `catch(Throwable)` → 最外层兜底。
  按 50ms 折算成 20Hz 驱动 `ModuleRegistry.tick()`。状态全在 bootstrap 层的 `FrameDispatcher`（见 3.5）。
- **HUD 接缝**：`GuiOverlay` 实现 `HudSink`（`add`/`remove`/`has`），在真实帧内绘制文本、
  多行 HUD 和 ActiveModules 列表；同时实现 `RenderCapabilities`，为实体渲染钩子提供深度、纹理、
  颜色、polygon offset 与帧缓冲读取。InventoryBlur/MotionBlur 使用真实降采样与历史帧混合。

### 3.4 ui（自绘 ClickGUI）

- 渲染抽象 `Renderer`（rect / roundedRect / outline / text / pushClip / popClip
  + **纹理原语** `uploadTexture` / `deleteTexture` / `texturedQuad` / `supportsTextures`）
  + `UiBackend`（+ beginFrame/endFrame/backendName/width/height/ready）。
- 四个后端（都挂在 `UiBackend` 下，由 `OverlayBootstrap.tryInstall` 按栈挑选；只有三个游戏绘制入口都认不出时才落到 `selectBackend` 的 GL 后端）：
  `GlRenderer`（固定管线，`glOrtho` + `glScissor` 裁剪栈，纹理走立即模式四边形；≤1.12）、
  `ModernRenderer`（核心 profile，GLSL 150 + 单 VBO/VAO，顶点布局 `x,y,u,v`，片元按 `uTexture`
  在「平涂」与「采样×调制色」之间切换，纯色也绑一张 1×1 白纹理；1.13–1.15，
  诊断开关 `-Dnocturne.ui.backend=gl` 可强制 1.20–1.21 也走它做对比）、
  `ExtractorRenderer`（26.x SDL 栈 `gui-extractor` 与 1.20–1.21 `gui-graphics`：**完全不碰 GL**，
  把原语翻译成游戏自己的 `GuiGraphicsExtractor` / `GuiGraphics` 调用——`fill` 收左上/右下两角、
  `outline` 收左上+宽高、`enableScissor`/`disableScissor` 裁剪、`text(Font,…)` 画字；圆角无原语，
  逐行内缩近似。26.x 的自定义纹理走
  `DynamicTexture` + `TextureManager.register` + `blit(RenderPipeline, Identifier, …)`，
  三个 26.x 版本的签名已用 `javap` 逐个核对；任一项解析不到就整条纹理支路关闭，
  界面退回「游戏字体 + ASCII 图标」）、
  `ExtractorRenderer` 的 `gui-stack` 形态（1.16–1.19：没有 `GuiGraphics`，原语是
  `static fill(PoseStack,int×5,int)` 与 `static drawString(PoseStack,Font,String,int,int,int)`，
  `enableScissor`/`disableScissor` 可选、1.19.1 起才存在，缺失时裁剪降级；与 `gui-graphics`/
  `gui-extractor` 共用同一个类，只在装配处按「静态方法 + 首参绘制栈」还是「实例方法 + 隐式 `this`」
  分开（`poseArg` 形状分支），`backendName()` 报 `gui-stack`。命中条件是
  `ClassType.HUD` 候选类上存在静态 6 参 `fill`（`OverlayBootstrap.resolveLegacyGui`），否则回退到
  `ModernRenderer`）。
  选栈顺序（`OverlayBootstrap.tryInstall`，:205-255）：`-Dnocturne.ui.backend=gl` 强制跳过前三层 →
  `GuiGraphicsExtractor` 存在（26.x `sdl`）→ `resolveGuiGraphics()`（1.20–1.21 `gui-graphics`）→
  1.16–1.19 先试 gl-core（`GlApi.bind` 成功就跳过 `gui-stack`）→ `resolveLegacyGui()`（仅在 gl-core
  不可用时才装配 `gui-stack`；`-Dnocturne.ui.backend=game` 可强制）→ `selectBackend` 的 GL 后端
  （`ModernRenderer` / `GlRenderer`）。
  为什么 1.16–1.19 默认不再用 `gui-stack`：`GuiComponent.fill` 是整数像素矩形（圆角逐行 1px 阶梯、
  `Math.round` 取整），文字是位图字体按 `size/9` 矩阵缩放（NEAREST 采出方块字），真机对比 gl-core 后
  明显粗糙；这一段带着 LWJGL3 核心 profile，gl-core 完全可用。
  特例：1.21.1 attach（`instrumentation != null` 且映射描述含 `1.21.1 `）强制 `forceGl = true`，
  属兼容豁免（代码注释 :217-221）。
- 字形与程序化纹理：`text/FontRegistry` 从资源加载 TTF，`text/GlyphAtlas` 按 `(fontId, 字号)`
  维护 1024² 白化字形图集（LRU 淘汰时释放纹理），`text/FontRasterizer` 把
  `FaFont.Provider` 接到图集并把度量换算回设计单位；`text/RasterTextures` 用解析解生成阴影与
  圆角描边角弧的 alpha 场。三条支路都只经 `Renderer` 的纹理原语。
- 界面实现：`fatality/FaClickGui`（顶部分类 + 模块侧栏 + 当前模块设置；搜索保留多模块浏览，
  Render 玩家预览为辅助面板，窄窗顺排；浮层栈、键盘焦点、关闭按钮、拖拽/缩放窗口，
  布局持久化到 `<user.dir>/nocturne/clickgui.properties`），
  绘制词汇是 `fatality/FaDraw` 与它的 `BackendFaDraw` 实现（变换/透明度/裁剪自持，渐变按缺少
  逐顶点色的现实分段近似）。
- 输入与界面之间只有 `OverlayGui`：`GuiOverlay` 每帧轮询输入状态并合成点击/拖拽/滚轮/按键事件，
  **字符输入由 `KeyChars` 从轮询状态合成**（三代输入栈的字符回调签名各不相同，界面又必须有文本框）。
- 输入占用：界面开着时由 `InputBlock`（bootstrap 层共享标志）让游戏侧入口短路
  （`KeyboardHandler#keyPress`、`KeyMapping#setAll/set/click`、`ContainerEventHandler#mouseClicked`），
  否则同一次点击/按键会同时打在后面的原生界面上。我们自己的输入不经过这些入口，不受影响。
- 输入四路：`ReflectiveInput` 绑 lwjgl2 / glfw（GLFW 滚轮默认走动态代理回调并转发被顶掉的旧回调；
  **但注入器在 `MouseHandler#onScroll` 上织入累加钩子成功时它会主动放弃注册**——
  `glfwSetScrollCallback` 是单槽位接口，LWJGL 3.2 上还不返回旧回调，顶掉之后游戏自己的
  `onScroll` 就再也不会被调用，滚轮会彻底失效；标记经 `KeySink.scrollHookActive` 跨加载器传递）、
  `GameInput`（SDL 世代：**鼠标取游戏自己的事件态**——`MouseHandler.xpos/ypos` + `activeButton`，
  因为 `SDL_GetMouseState` 在"无鼠标焦点"时静默给 0,0；见 VERSION-MATRIX P5-C。**滚轮**走
  `ScrollState`（bootstrap 层）：注入器在游戏自己的滚轮入口 `SDLEventHandler#handleMouseWheelEvent`
  上挂 `ScrollHook`（SDL 滚轮是事件驱动、没有轮询接口，只能从事件对象上取），`GameInput` 每帧取走；
  真正状态落在只存在于 bootstrap 的 `KeySink`，因为 26.3 的 Knot 会再加载一份 `ScrollState`；
  同时短路 `MouseHandler#onScroll`，否则滚轮会顺带切快捷栏；GLFW 世代`1.13–1.19`没有 SDL 事件入口，
  改在同一个 `MouseHandler#onScroll(JDD)V` 上由 `ScrollHookTransformer` 把第三个形参推给
  `ScrollHook.onMouseWheel`，注册顺序保证「先累加、再由 InputBlock 决定是否短路」）、
  `SdlInput`（26.x SDL3：轮询 `SDL_GetMouseState` / `SDL_GetKeyboardState`；没有滚轮轮询能力,
  `scrollDelta()` 恒为 0，滚轮由上面的 `ScrollState` 提供）；三代都解析不出时退化为 `NoInput`。
- 旧 UI 库（Skija 后端、Setsuna 移植件、组件树、主题、动画、HUD、HUD 编辑器、纹理桥）
  **已整体删除**；`ui` 不再依赖任何第三方 UI 库。
- 3D 玩家预览（Render 分类的 Preview 卡片）**未实现，卡片降级为占位**：缺的前置条件是映射表里
  没有实体渲染面（`RenderManager` / `EntityRenderDispatcher` / `RenderTarget` 等类的
  `methods`/`fields` 为空），而 26.x 又不能自建离屏 framebuffer（SDL 栈上任何 LWJGL GL 调用都会
  让 JVM abort）。

### 3.5 runtime（bootstrap 层的全局状态）

`FrameDispatcher` / `FrameListener` 被追加到 **bootstrap** 搜索路径
（`NocturneAgent.installBootstrapBridge`），并由 `NocturneRuntime` 用
`Class.forName(name, true, null)` **强制从 bootstrap 取用**。

原因：注入到游戏方法里的那条调用由游戏的**隔离类加载器**（Fabric 的 `KnotClassLoader`）解析，
而它会把认得的所有 jar 各加载一遍——**本项目任何类都会出现两份**，静态状态各存一份。实测现象：
帧回调连续触发，但监听器列表恒为 0，界面永远不出现。因此所有跨加载器的静态状态（监听器列表、
绘制上下文汇）都必须放在 bootstrap 层，对外只传 JDK 类型（`Runnable` / `Consumer`），
避免"同名接口但不是同一个类型"的类型错误。

### 3.6 launcher（WPF 壳）

`launcher/` 是一个独立的 .NET 8 / WPF 项目（`NocturneLauncher.exe`），**不在 Gradle 构建内**。
它刻意保持极薄：不链接 jar 中的任何类型，只把 jar 当子进程驱动（`--list-json` / `--pid=`），
因此客户端升级后无需重新编译这个壳。它也是 `nocturne.bat` 之外的另一条启动路径。

## 4. 注入链

```mermaid
sequenceDiagram
    participant U as 用户
    participant G as injector (GUI)
    participant C as core
    participant A as agent (目标 JVM 内)
    participant R as client/ui

    U->>G: 双击 jar
    G->>C: ProcessScanner 找 Minecraft
    C->>C: 从命令行解析 mcVersion
    C->>A: Attacher.attach(pid, self.jar, "guiKey=54,mcVersion=1.8.9")
    Note over A: agentmain 被调用 → 守护线程 nocturne-init
    A->>R: NocturneClient.boot(Instrumentation)
    A->>A: 注册 FrameHookTransformer，retransform 三个帧交换点
    A->>R: OverlayBootstrap.install(loader, inst, guiKey)
    loop 每帧（Display.update 等）
        A->>R: NocturneRuntime.onFrame()
        R->>R: 20Hz 驱动 ModuleRegistry.tick() + GuiOverlay 绘制
    end
    U->>R: 右 Shift 唤出 GUI
```

## 5. 载荷与资源

`PayloadPack` 定义了自有封装格式（不复制第三方实现）：

```
MAGIC 'NTPK'(4) | VERSION(1) | nonce(12) | AES-256-GCM 密文 + 16B 标签
明文 = deflate( int count + (writeUTF 名称, int 长度, 字节)* )
```

`MemoryClassLoader` 内存优先（表内即 `defineClass`，允许遮蔽），表外委派父加载器且不持锁；
`getResource`/`getResourceAsStream` 用自定义 `memory:` `URLStreamHandler` 提供内存资源。
解析有硬上限（条目数 ≤ 2²⁰、单条 ≤ 64MiB、明文 ≤ 512MiB、拒绝重名），inflate 带无进展自旋保护。

**现状：已接入生产**——内嵌 ASM 不再以明文 jar 资源分发，改为构建期由 `PayloadTool asm-pack`
加密成 `dev/nocturne/agent/asm.pack`，agent 侧 `EmbeddedAsmLoader` 用同一密钥在内存解包加载
（`PayloadKey` 的种子写在代码里，只提高零成本静态扫描门槛，不构成对定向逆向的防护）。

## 6. 入口矩阵

| 环境 | 入口 | 行为 |
|---|---|---|
| `-javaagent` / attach | `MANIFEST.MF: Premain-Class`, `Agent-Class` = `dev.nocturne.agent.NocturneAgent` | 直接进入 agent 路径 |
| 双击 / `java -jar` | `Main-Class: dev.nocturne.injector.InjectorApp` | 双击出 GUI；参数含 `--list-json` 或 `--pid=<n>` 时**在启动 GUI 之前**转发给 `dev.nocturne.core.Nocturne` 走命令行 |
| WinUI/WPF 套壳 | `launcher/`（独立 C# 进程） | 靠 `--list-json` / `--pid=` 子进程协议驱动 jar，**不链接 jar 内任何类型** |

## 7. 跨版本策略

统一代码 + 运行时适配层。**版本由注入器传入（`mcVersion=` attach 选项），运行时零探测**：

| 区间 | 特征 | 适配方式 |
|---|---|---|
| 1.8.9 | Java 8，MCP 名 | 映射表 + 帧钩子（`Display.update`）+ GL 固定管线 |
| 1.12 – 1.21.x | 混淆 | 映射表（66 个 release 全部产出）+ 帧钩子（GLFW 交换点）+ 核心 profile 渲染 |
| 26.1 – 26.2 | Java 21，无混淆，SDL3 | 反射解析 + 核心 profile 渲染（SDL 栈上未实机验证） |
| 26.3 | Java 21，无混淆，SDL3 | **不注册帧钩子**；绘制走游戏自己的 `GuiGraphicsExtractor`，输入走 `GameInput`（鼠标取游戏事件态，键走 SDL 键盘状态） |

## 8. 阶段计划

见 `docs/PLAN.md`。版本能力矩阵见 `docs/VERSION-MATRIX.md`。
