# 版本矩阵

映射表现已覆盖 **1.8.9 – 26.3 的全部 66 个 release**（含 vanilla/Fabric/Forge/NeoForge 四套命名空间）；
>下面标注"真机"的行指**实际在机器上跑过**的版本：**1.8.9 / 1.12.2 / 1.16.5 / 1.20.1 / 1.21.1 / 1.21.4 / 1.21.10 / 1.21.11 / 26.2 / 26.3**。

## 2026-12-02 26.3 ClickGUI 点击与清晰度修复（`d921eb2a`）

- **HiDPI 点击错位（真机）**：26.3 的 `MouseHandler.xpos/ypos` 是窗口屏幕点，旧代码拿
  `Window.getWidth()` 的帧缓冲像素换算；1920 点窗口 / 2880 像素帧缓冲时点击整体缩到 0.33 倍。
  已改用 `MouseHandler.getScaledXPos/YPos(Window)`。
  真机日志：屏幕点 `(1521,36)` → 逻辑 `(380.25,9.0)`，命中关闭按钮后 `open=false`。
- **字形清晰度**：字形图集改为按最终物理尺寸 2× 超采样、线性下采样；`gui-extractor` 也允许
  使用字形图集，世界覆盖层文字不再永久退回游戏位图字体。26.3 原生 1080p 1:1 截图
  `tmp/263/ui-text-native-1080p.png`（全屏 5439×1619 被聊天预览压到 1568×467 才会看起来像马赛克）。
- **圆角/描边**：`ExtractorRenderer` 在物理像素空间逐行绘制圆角、描边，GUI scale 3/6 时不再出现
  3/6px 台阶；`ExtractorRendererTest.roundedRectUsesPhysicalPixelRowsOnHighGuiScale` 覆盖。
- **斜线**：26.x 的 Tracer/任意 `OverlayDraw.line` 改为 1×1 白纹理 + `pose.rotate`，一次 `blit`
  完成；不再按逻辑像素步进成方块链。`ExtractorRendererTest.lineUsesRotatedTextureInsteadOfFillStepping`
  覆盖，旧后端没有旋转能力时仍退回短线段。
- `gradlew build --console=plain --no-daemon` 通过。点击与文字两项为 26.3 真机实测；圆角/描边/斜线的
  物理像素路径当前只有编译与单测，最终版本尚未在 26.3 现场重跑（测试客户端的 patched jar 已被清理）。

## 2026-11-30 渲染/HUD 修复（静态验证，无真机）

- 代码提交至 `4808f2ae`。`gradlew build --console=plain --no-daemon` 通过（含全量单测、
  `distJar`/`launcherJar` 与 `verifyJarBytecode`）；`generate.py --check` 输出
  **66 表 `all tables up to date`**，逐版本 `javap` 全部 ok。
- 映射新增 `PlayerInfo#getLatency`（1.8.9/1.12.2 桥到 `getResponseTime`）；NameTags 可选 ping，
  ESP2D 增加 Max Distance 与 4px 最小框。
- 26.1+ 真实入口：`Projection#getMatrix` 的宽高比、`Lightmap#render` 的 LightMap 接管、
  `SkyRenderer#extractRenderState` 的天空颜色；首次成功回调后才标记 wired。旧版本明确标记不可用，
  ESP/名牌不被单独拉伸，Filter/CustomSky 保留屏幕色带降级并记录原因。
- Fabric 26.x 通过 `getMixins()` 按目标类资源存在性追加同样三个空壳 Mixin；1.21.1 等没有目标类的
  版本不会注册缺失目标。上述 Mixin 只做了编译与字节码单测，**未做真机验收**。
- 1.21.5–1.21.8 Chams 的 entity-first `render(E,DDD,F,PoseStack,MultiBufferSource,I)` 由 state
  描述符与 Entity 运行期名推导注册；只验证了描述符与字节码路径，**没有游戏内截图**。
- 帧后处理：降采样纹理改为线性过滤，上下文代数变化时丢弃旧纹理句柄，关闭后释放纹理/CPU 缓冲；
  Motion Blur 首帧只建历史，Strength=0 不再误模糊。AntiAlias 仍是 4× 降采样近似，不是 FXAA。
- 世界/HUD：生命值与吸收值统一口径；NameTags 远→近绘制；PlayerInfo 图腾按 UUID 统计；
  TargetHud/VictoryBanner/Watermark 动画改单调时钟；Inventory/MTF 停用时清理缓存。
- 覆盖层补齐：`Tracers`、`Item ESP`、`Storage ESP`、`Search` 已注册；Item/Storage 分类与
  Search 规则有确定性单测。Tracers/Item ESP 用 tick 快照插值，Search 为 1ms/tick 时间分片。
- bootstrap 桥版本加入 10 个桥类资源的内容指纹；同进程再次注入不同构建会拒绝旧桥，
  不再因 `0.1.0-SNAPSHOT` 相同而混装。
- **未完成**：本机没有运行中的 Minecraft/账号，以上全部不计入任何版本的真机视觉通过；
  26.1–26.3、1.21.5–1.21.8 的新钩子仍需逐版本截图与日志证据。
- 阻塞项：无真实游戏/账号 → 无法生成新视觉截图；Linux attach 与 macOS 无实机；
  `git push` 因 `git@ssh.github.com: Permission denied (publickey)` 失败，本地提交未推送。
  AntiAlias 仍是 4× 降采样近似，Shaders 是实体盒/剪影近似，均未变成真正的后处理着色器。

## 26.2 真机复验（2026-11-28，当前构建 `e3f8aa8b`）

- 官方 26.2-Fabric + Java 25 + NVIDIA 620.73.04：CLI `--pid=… --mcVersion=26.2` 实测
  `attach strategy: jdk-api` → `agent loaded`；日志含 `agent jar exposed to game loader`、
  `client installed (modules=50)`、`GUI overlay attached; backend=gui-extractor; input=glfw`。
- 世界内补发 `openGui=true` 后出现 `overlay active; input=glfw; backend=gui-extractor; screen=FaClickGui`；
  截图实际可见中文 NOCTURNE 面板、模块设置与右侧玩家预览。证据：
  `tmp/nocturne-26.2-real-20261128.log`、`tmp/nocturne-26.2-real-20261128.png`。
- 性能：旧构建曾让 Render thread 占 94% 单核，栈反复落在 `getAllLoadedClasses`；
  修复后 GUI 打开时实测 Render thread **20.9%**、Server thread **11.9%**，
  本次进程 `Can't keep up=0`、`VerifyError=0`、`NoClassDefFoundError=0`、`NoSuchMethodError=0`。
  数据：`tmp/nocturne-26.2-real-perf.txt`。
- 边界：合成右 Shift 只观察到 `hook H7 hit`，未改变 `glfwGetKey` 轮询态；最终走 `openGui`
  attach 验收，不记为物理快捷键通过。安装期被 LevelLoadingScreen 关闭后，重复 `openGui`
  现在会真正补开（`e3f8aa8b`）。

## 2026-11-28 Linux 构建与跨平台修复（构建与门禁实测）

- 构建：Temurin JDK 21 + Gradle 9.2.1 下 `gradlew build --console=plain --no-daemon` 实测
  `BUILD SUCCESSFUL`（含全量单测与 `verifyJarBytecode`）；修复前为 6 项单测失败
  （HUD 4、FaLayout 1、Windows 原生 1）。
- HUD：`HudModule`/`HudElementModule` 豁免激活闸门，修掉 `0f4e263c` 后「非活动期启用立即被
  onSuspend 注销」与汇迁移语义互相矛盾的问题（4 项测试复绿）。
- 输入：`FaClickGui` 命中测试扣除开窗动画偏移，消除动画期间点击落空及 `FaLayoutTest` 的时序依赖。
- core：Unix `javaProcessCommandLines()` 复用 ps args，恢复 `mcVersion`/GUI 版本列；Darwin 不再被
  `contains("win")` 误判为 Windows；HotSpot `return code: ` 解析修正；LWJGL2 热键轮询改走 `gameLoader`。
- 渲染：`ModernRenderer.physicalSize()` 改 `{0,0,w,h}`，Motion Blur/Anti Alias 不再因长度 2 提前返回；
  `GlRenderer` 帧末还原进入前的活动纹理单元。
- 战斗/Fabric：KillAura 队友检查移出 Hit Select 分支；`NocturneModEntry` 桥安装失败改为明确抛出。
  W2-P1-09 复核为误报：新增 double 形参帧回归通过，原实现不补 TOP（补了反而 `bad type array size`）。
- agent：agent jar 暴露移到 `selectMapping()` 之后，修掉 agentmain 恒等映射下永不暴露；
  `startAsMod` 发布 GUI 探测（修 hasScreen 恒 false 双驱动）并失败显式抛出；
  `ForeignScreenGuard` 按当前 screen 实例类型关界面，26.x 落到 `Gui.setScreen`（混淆/intermediary 名回归通过）。
- 包/运行时：RECEIVE 方向优先挑监听器接口形参，`write(ByteBuf)` 同名不再抢占；
  帧交换改走 `FrameDispatcher.frameHook()` 记录来源，绘制入口不再同帧双驱动；显式非正 pid 一律拒绝。
- 映射/构建：1.12.2 `send` 改真实 MCP 名 `sendPacket`；生成器 `javap` 改走 PATH，
  Forge maven 增加显式 UA/可用镜像，ModernResolver 增加继承链与 anchor 兜底；
  agent 的 Mixin/Loader/asm-tree 编译依赖改 Maven 坐标，不再依赖 Windows AppData 路径。
- 最终验证：`gradlew build` 全绿（含全量单测与 `verifyJarBytecode`）；
  `generate.py --check` 实测 **66 表 `all tables up to date`，逐版本 `javap` 全部 ok**；
  CLI `--list-json` 正常输出。当前没有运行中的 Minecraft 进程，因此仍未做真机注入/游戏内验收。

## GUI 故障复核（2026-11-21，正式 GUI 已恢复，模型预览待修）

- 1.21.1 正式游戏 attach 暴露 `GameplayHook.screenOpen(float)` 与五参数重载的
  `NoSuchMethodError`：通用门控把混淆后同名的无关方法全部展开注册。
- `registerGate` 现只使用映射中配对的描述符；无描述符时仅使用调用方显式候选，不再按名字
  或参数个数推断重载。`GateRegistrationOverloadTest` 两项行为回归通过，覆盖目标方法的
  放行/取消、同形引用重载、float 与五参数重载互不干扰。
- 修正 `CallbackHookTransformer` 新增异常处理器的 StackMapTable：处理器不读取局部槽，
  不再假定原始形参在整个方法体内一直有效。实例/静态方法复用并 chop 形参槽后的正常返回、
  异常传播与一次性消费回归通过；原有回调测试及两个正式 jar 的打包门禁通过。
- **1.21.1 正式游戏已复验显示**：当前工作树在独立测试世界 attach 成功，`gl-core` GUI
  可见；最终日志中 `NoSuchMethodError=0`、`VerifyError=0`。此前 native 内存不足退出的实例
  不算通过；本次使用受限堆内存重新启动并正常关闭。玩家模型预览仍不可用，不记为修复完成。
  证据：`tmp/epsilon-stage-gui-refined-final-20261121-1.21.1.log`。

## ClickGUI 视觉调整（2026-11-21）

- 普通浏览改为“侧栏选模块、主区显示当前设置”，搜索保留多模块结果；Render 玩家预览靠右辅助，
  内容区不足时顺排，不再把所有模块和预览等宽混在三列设置墙里。
  内容滚轮保持当前模块选择，侧栏滚动范围与上下留白使用同一口径。
- 增大语义字号与行高，标题放入独立标题带；统一左右留白，开关改为滑动式；诊断信息收进
  信息浮层，标题栏保留分类、语言与关闭。保留原有模块、配置与绘制后端，不修改世界模块状态。
- 定向验证覆盖模块选择后实际修改正确对象、搜索结果、宽窄布局边界、滚动、关闭释放焦点、
  控件映射与语言切换；两个正式 jar 及 `verifyJarBytecode` 通过。
- **1.21.1 正式游戏截图**：960×540 客户区与放大窗口均已查看，中文预览状态不再中英混排。
  证据：`tmp/gui-refined-narrow-1.21.1.png`、`tmp/gui-refined-wide-1.21.1.png`。
- **边界**：模型预览仍显示“模型预览暂不可用”。分类与设置点击仅由定向测试验证；
  本轮 `Ctrl+F` 未在真机打开搜索，不记为输入链路通过。其他版本的新视觉真机未验证。

## 审计 P2-18 复核（2026-11-21）

- `mouseDown` 只由左键按压置位，右键/中键不再污染左键拖拽状态；右键释放仍不结束左键拖动或写盘。
- 原报告影响需收窄：生产帧 `GuiOverlay` 在绘制前调用 `setViewport`，后者直接执行
  `updateScale`，不受 `render` 中的 `mouseDown` 分支限制；当前主路径“视口永久停摆”的归因不成立。
  本次修正状态置位范围，不把窗口恢复用例当作旧版本冻结的复现。
- 定向事件用例确认右击释放后同倍率视口变化仍正确夹取窗口；左拖期间交错右击/释放仍可继续拖动，
  且仅左键释放时保存布局。两个正式 jar 及字节码门禁通过。


## 审计 P2-19 复核（2026-11-21）

- `restoreInputState` 将 GUI 关闭异常与输入恢复分离：关闭保存失败仍继续处理指针，
  并在 `finally` 中调用 `setBlocked(false)`；指针恢复异常不再把 `inputRestored` 永久置为完成。
- `GuiOverlayPointerRestoreTest` 共 5 项通过，新增覆盖关闭保存异常后解除输入短路、
  指针接口异常后再次恢复可重试；正式 `distJar`/`launcherJar` 与字节码门禁由同次构建执行。
- 该修复只覆盖 panic/shutdown 恢复路径，不等同于所有线程或所有后端的真机关闭验收。

## 审计 P2-20/P2-21 复核（2026-11-21）

- Esc 关闭整个 GUI 后不再调用 `dispatchKeys`，同帧 Ctrl+F 等组合键不会重新打开隐藏搜索框；
  关闭仍立即同步鼠标基准并绘制世界覆盖层。
- 新增 `resetKeyboardBaselines`，统一清理可打印键、特殊键与绑定键基线；所有打开、关闭及原生界面
  交接路径复用，重开后的第一次 Backspace 不再被旧按下态吞掉。
- `GuiOverlayInputTest` 10 项、`GuiOverlayPointerRestoreTest` 5 项通过，覆盖 Esc 同帧组合键、
  关闭期间字符、重开后退格及原有原生界面交接；两个正式 jar 和 `verifyJarBytecode` 通过。

## 审计 P2-22 复核（2026-11-21）

- `FontRasterizer` 在图集能力判断边界捕获 `FontRegistry` 的类初始化错误；调试输出也不再
  重复调用未受保护的 `FontRegistry.available()`。
- 隔离类加载器隐藏 `java.awt.Font` 后，绑定仍返回可用游戏字体，布局宽度保持为正；
  日志明确记录 `NoClassDefFoundError` 与回退原因。
- `FontRasterizerTest` 8 项通过，两个正式 jar 与 `verifyJarBytecode` 通过。未对真实裁剪运行时启动游戏。

## 审计 P2-23 复核（2026-11-21）

- `RasterTextures.invalidate()` 在删除缓存纹理后清空 `owner`，同一 `Renderer` 下一次使用
  也会重新绑定，不再把旧上下文纹理句柄当作有效缓存。
- `RasterTexturesTest` 验证失效删除旧纹理、相同形状重新上传且句柄不同；正式 jar 与字节码门禁通过。

## 审计 P2-24 复核（2026-11-21）

- `popClip` 先弹出逻辑层，再按原生句柄是否存在恢复；缺少 `disableScissor` 不再早退，
  最外层用完整绘制区复位。空矩形仍不减少原生深度，多余 pop 不操作空栈。
- `ExtractorScissorBalanceTest`、`ExtractorRendererGuiGraphicsTest`、`ExtractorRendererTest` 通过；
  新增无 `disableScissor` 回归。正式 jar 与字节码门禁通过，未宣称所有版本真机验证。

## 审计 P2-25 复核（2026-11-21）

- 新纹理先完成像素写入，再注册并加入句柄表；写入失败立即 `close()`，不返回新建有效 id。
- 回归验证失败对象已关闭、TextureManager 未注册、句柄表无新增；正常注册上传和区域更新仍通过。
  两个正式 jar 与字节码门禁通过。

## 审计 P2-64 复核（2026-11-21）

- `bindLegacy` 在 GUI 裁剪 enable/disable 任一缺失时尝试完整 RenderSystem 配对；
  若仍不完整则禁用裁剪，不混用两个来源的半套句柄。
- 新增仅 GUI `enableScissor` 的绑定回归，确认两个句柄均来自 RenderSystem 且保留宽高口径。
  `ExtractorRendererLegacyTest` 15 项与裁剪平衡测试通过，正式 jar 和字节码门禁通过。

## 审计 P2-65 复核（2026-11-21）

- 通用 `bind()` 要求 `guiWidth/guiHeight` 或窗口回退来源；fill/text 存在但无任何尺寸来源时
  返回 null，不再产出按 0 尺寸布局的半后端。已有 1.20–1.21 窗口回退保持可用。
- 新增无尺寸/无窗口来源回归，`ExtractorRendererTest` 13 项与 GuiGraphics 形态测试通过；
  正式 jar 与字节码门禁通过。

## 审计 P2-66 复核（2026-11-21）

- `mappedNames` 保留规范名，恒等映射下 `drawString` 仍参与名称优先选择；
  不再因与 `drawCenteredString` 同形而依赖反射顺序。
- 新增同形重载实际绘制回归，`ExtractorRendererLegacyTest` 16 项通过；正式 jar 与字节码门禁通过。

## 审计 P2-26 复核（2026-11-21）

- extractor 绑定失败不再直接结束安装尝试；GL11 就绪时进入既有 `selectBackend`，
  按 ModernRenderer/固定管线契约降级。GL11 尚未就绪时保留重试，不构造空后端。
- `OverlayBackendGuardTest` 3 项与预览帧源回归通过，两个正式 jar 和字节码门禁通过；
  未对真实缺映射版本做真机降级验收。

## 审计 P2-27 复核（2026-11-21）

- 1.16–1.19 的 gl-core 优先探测改用 `ModernGlApi.bind`，不再用只验证固定管线入口的
  `GlApi.bind` 误判核心 profile 可用；核心入口缺失时可进入 gui-stack。
- 核心 GL 测试、后端保护测试及两个正式 jar/字节码门禁通过；未做该版本段真机验收。

## 审计 P2-28 复核（2026-11-21）

- CrystalChams 的剪影与竖向盒共用实体脚部 Y 作为盒底，移除错误的 `-radius` 偏移；
  高度仍为 `2*radius`，不改变缩放与颜色配置。
- `CrystalChamsGeometryTest` 通过真实投影端点验证底部和顶部位置，正式 jar 与字节码门禁通过。

## 审计 P2-29 复核（2026-11-21）

- FreeCamera Rotate 模式的 yaw/pitch 差分先折算到 `[-180,180)`，跨 ±180° 不再累加约 360°；
  pitch 仍按原范围夹取。
- `FreeCameraRotationTest` 验证 ±358° 折为 ±2°、普通差值不变；正式 jar 与字节码门禁通过。

## 审计 P2-30 复核（2026-11-21）

- FreeCamera 覆写 `runsWhileInactive()`，死亡界面关闭激活闸门后仍接收 tick，
  使 `Toggle On Death` 能实际调用 `setEnabled(false)`，而非只挂起并在复活时恢复。
- 新增真实 ModuleRegistry 死亡 tick 回归，验证模块最终禁用；旋转回归与正式 jar/字节码门禁通过。

## 审计 P2-62 复核（2026-11-21）

- VictoryBanner 每次攻击的目标观察结束后统一清除 `target/targetId`，不再因目标仍存在
  而每 tick 全实体扫描；目标消失时启动横幅的既有降级语义保留。
- 新增扫描状态回归，正式 jar 与字节码门禁通过；未把目标离开列表宣称为确证击杀。

## 审计 P2-63 复核（2026-11-21）

- PlayerInfo 的每次挂起实体观察用 `try/finally` 清除 `pendingId`；无世界、无本地坐标、
  换世界、停用与重新启用均清理挂起状态，避免异常后主扫描永久停在 pending 分支。
- 新增异常遍历后下一 tick 恢复列表的回归，正式 jar 与字节码门禁通过。

## 审计 P2-31 复核（2026-11-21）

- `faceAvailable=false` 且 GUI 打开时每帧重申幂等 `releaseMouse()`，移除 `!mouseReleased`
  一次性门控；窗口重新激活后游戏自行抓回也能再次释放。
- 新增真实抑制方法连续两帧调用回归，确认释放次数为 2；既有原生界面恢复判定不变，
  正式 jar 与字节码门禁通过。

## 审计 P2-32 复核（2026-11-21）

- 旧版 `inGameHasFocus` 在原生 Screen 存在时不再提前写回，保留 `savedFocus`，
  待界面关闭后恢复原始值；主菜单原本 false 的语义不变。
- 新增原生界面开启/关闭两阶段回归，ForeignScreenGuard 8 项与正式 jar/字节码门禁通过。

## 审计 P2-33 复核（2026-11-21）

- `frameThread` 移到成功取得帧锁后，并只在首次登记；竞争失败或另一驱动来源不能覆盖
  游戏线程归属，`runOnGameThread` 的本地执行判据不再随最后调用者漂移。
- 新增跨线程归属回归，FrameDispatcher 7 项与链接测试通过；正式 jar 和字节码门禁通过。

## 审计 P2-34 复核（2026-11-21）

- 去抖保存与显式 `flush()` 只在 `saveNow()` 成功时推进 `savedSeq`；失败保留脏序列并
  按去抖窗口退避重试，避免临时 I/O 故障后永久丢配置。
- 新增目录占用导致失败、无新增修改重试保存的回归；ModuleConfigStore 9 项与正式门禁通过。

## 审计 P2-35 复核（2026-11-21）

- `PacketController.onMainThread()` 在主线程尚未登记时返回 false，异线程释放只撤销所有权并
  请求 pump，不再把任意线程当作游戏线程直接发包。
- 新增首帧前异线程排队、登记后泵送回归；PacketController 13 项与正式 jar/字节码门禁通过。

## 审计 P2-36 复核（2026-11-21）

- `RenderEvent` 改为每个驱动线程一个复用实例，消除双驱动源在分发锁外同时更新同一对象
  的字段竞争；同线程仍不逐帧分配。
- 新增同线程身份复用与跨线程实例隔离回归，NocturneRuntime 4 项及正式 jar/字节码门禁通过。

## 审计 P2-37 复核（2026-11-21）

- 分数、队伍查询/格式化/颜色及显示槽方法缓存统一为不可变 `MethodCache`，用单个 volatile
  引用发布方法与 owner，消除跨线程错配窗口。
- 计分板 8 项与槽位测试通过，含缓存项一致性回归；正式 jar 和字节码门禁通过。

## 审计 P2-38 复核（2026-11-21）

- `resolve()` 已解析时检查当前游戏加载器中的主类身份；同名类被替换会失效旧状态并立即
  重新解析，不再等待 `getInstance()` 抛异常或绑定旧 ClassLoader。
- 新增两个子加载器定义同名 FakeMinecraft 的回归，验证主类身份切换；正式 jar 与字节码门禁通过。

## 审计 P2-39 复核（2026-11-21）

- `invalidate()` 统一清理 `typeCache`、构造器、BlockPos、计分板/队伍与显示槽缓存，
  连同字段/方法/调用计划缓存，避免旧 Class 强引用旧 ClassLoader。
- 跨加载器重载回归增加类型缓存清空断言；计分板行为与正式 jar/字节码门禁由同次验证覆盖。

## 审计 P2-40 复核（2026-11-21）

- 订阅建立后复核运行状态，已停用时立即退订；非活动期新启用模块登记待恢复并立即挂起。
- 恢复成功才移除待恢复标记，失败模块不继续 tick，后续转换可重试恢复。
- 新增非活动启用与恢复失败回归，生命周期 4 项、注册表测试及正式 jar/字节码门禁通过。

## 审计 P2-41 复核（2026-11-21）

- Unix attach 改用 `lstat`，连接后以 SO_PEERCRED/getpeereid 复核真实对端 UID。
- Windows 协议拆分拒绝边界内无 NUL 的段；PE 函数表限 65536 项；远线程检查退出码查询与
  实际返回码；最近错误码改为线程局部。
- Windows `attach.c` 已由 MSVC 编译，attach 协议/策略测试和正式 jar/字节码门禁通过。
  当前 Windows 主机未编译运行 Unix 分支，未宣称 Linux/macOS 真机验证。

## 审计 P2-42 复核（2026-11-21）

- `randomizedJar` 将 `classSalt` 声明为输入；无盐时 `upToDateWhen=false`，固定盐才允许复用。
- `--check --in 原 jar --out 随机化 jar --salt ...` 按实际打包类条目重算并校验映射；
  仅被引用未打包的类型不再误报缺条目。
- Python 正误盐/缺输出测试通过；固定盐正式构建、真实交付 jar 盐校验与字节码门禁通过。

## 审计 P2-69 复核（2026-11-21）

- 当前 `nCloseProcess` 为 native `void`；成功 `openProcess` 后库已就绪，关闭路径不会再次
  经历首次加载失败。原报告“关闭抛异常覆盖成功结果”的触发前提在当前实现中不成立。
- 未添加无必要的 `closeProcessQuietly` 包装；`WindowsAttachStrategyTest` 与正式 jar/字节码门禁通过。

## 审计 P2-70 复核（2026-11-21）

- `PosixAttachNative.write()` 的 IOException 包装为 `DeliveryUnknownException`，
  部分写入后不再被当作普通连接错误换 `/tmp` 重放。
- 新增隔离 native 替身回归，验证真实策略仅连接主路径一次；Posix/Windows 测试和正式门禁通过。
  未在 Linux/macOS 真机执行原生 socket。

## 审计 P2-43 复核（2026-11-21）

- `--check` 在已有表或显式 `--only` 覆盖的版本缺 resolver 时记入失败，不再跳过陈旧比较。
  无映射源且不属本次覆盖的版本仍保留明确 skipped 报告。
- 两项 Python 进程级回归通过，正式 jar/字节码门禁通过。另一次 1.21.1 快速检查实际报告
  `mappings-1.21.1.json` STALE；该表现有漂移单列处理，不记为本项通过。

## 审计 P2-44 复核（2026-11-21）

- 新增与 jar 无关的 `absent_reason_problems`，在 `--check` 建表后直接校验三态；
  `ambiguous` 与未知状态均失败，`--fast`/无 jar 不再绕过。
- 三项映射门禁回归通过，含快速路径不调用 javap 仍拒绝 ambiguous；正式 jar 和字节码门禁通过。

## 审计 P2-45 复核（2026-11-21）

- vanilla 字段 jar 查询携带 `descriptors["vanilla"]`，字段名存在但类型不符也会失败。
- 新增所有命名空间字段描述符结构校验，非法/截断类型在 `--check` 主循环直接失败。
- 五项映射测试通过，覆盖 jar 参数与非 vanilla 错误；正式 jar 与字节码门禁通过。

## 审计 P2-46 复核（2026-11-21）

- ModernResolver 的 absent 状态不再只看映射源：缺 jar 时为 unverified；有 jar 时反查类与
  实际宿主成员，发现对应物改标 ambiguous，确实查不到才保留 verified。
- 9 项 namespaces/generate 测试通过，覆盖无 jar、jar 命中和成员反查；正式 jar 与字节码门禁通过。

## 审计 P2-47 复核（2026-11-21）

- CLI 新增 `--mcVersion=<版本>`：显式提供版本时直接组装 agent 选项，不再在 attach 前
  执行 WMI 全命令行查询；无该参数时保留既有识别流程。
- CLI 与 AgentOptions 测试、两个正式 jar 和字节码门禁通过；未对慢 WMI 环境做真机计时验收。

## 审计 P2-48 复核（2026-11-21）

- 注入 worker 取得目标命令行后立即 `GameVersion.fromCommandLine` 重算版本，再组装 attach
  选项；异步表格的旧标签/占位符不再决定本次 `mcVersion`。
- 新增旧表格占位符与命令行重算版本的选项回归，GameVersion/KeyCodes 测试及正式门禁通过。

## 审计 P2-49 复核（2026-11-21）

- `describeFailure` 在通用 cause 解包前识别 `AttachException.deliveryUnknown()`，
  显示“可能已送达、请勿重复点击注入”，不再落入“游戏拒绝 attach”。
- 新增真实 ExecutionException 包装回归，DescribeFailure 7 项与正式 jar/字节码门禁通过。

## Epsilon 视觉移植：阶段 0 公共通道（2026-11-12）

- 新增共享颜色/实体分类、剪影/竖向盒/世界标签、九锚点 HUD 元素汇与生命周期迁移；
  该阶段没有注册视觉功能模块，正式 GUI 仍只有此前的 `Kill Aura`，不得把公共通道当作 51 项移植完成。
- `Camera#setup` 使用头部捕获 `this`、尾部无参消费，不读取 RETURN 处的局部槽；
  只织入映射候选的配对描述符，不枚举同混淆名的其它重载。26.x 规范 `setup` 映射到真实 `update`。
- `gradle build --console=plain --no-daemon` **实测通过**，包括单测、ASM 载荷闸门与
  `verifyJarBytecode`；颜色边界、分类、几何、九锚点/反向堆叠、汇迁移、绘制异常隔离、
  相机栈配对及 HUD/菜单字体缓存共存均有测试覆盖。
- `python tools/mapping/generate.py --check` **实测通过**：66 张表最新，177 个规范类；
  旧版独立相机/库存 getter 等缺失按真实 `absentReason` 保留，未伪装成可用。
- **1.8.9 真机公共 HUD 通道实测通过**：`client installed (modules=1)`、`backend=gl-fixed`；
  关闭 ClickGUI 后两个临时元素仍持续绘制，截图 `tmp/epsilon-stage-0c-1.8.9-hud.png`，
  日志 `tmp/epsilon-stage-0c-1.8.9.log`。独立相机按映射缺失输出 `camera aligned hook unavailable`。
- **1.21.1 真机公共 HUD / 相机回调实测通过**：`backend=gl-core`，关闭 ClickGUI 后元素及文字可见；
  图集仅供 core profile 使用，固定管线/游戏 API 绘制栈沿用原有文字面。
  日志有 `camera aligned hook woven: ffy.a(Ldcc;Lbsr;ZZF)V -> cameraBegin + cameraEnd`
  与 `stage zero camera callback verified: ffy`。
  证据：`tmp/epsilon-stage-0c-1.21.1.log`、`tmp/epsilon-stage-0c-1.21.1-hud.png`；
  窗口放大后的锚点重排截图 `tmp/epsilon-stage-0b-1.21.1-hud-resized.png`。
- 临时 `HUD TOP LEFT` / `HUD BOTTOM RIGHT` 仅是通道验收标记，**不属于产品模块**，
  验收实例已退出，探针源码与 jar 已清除；后续批次必须注册真实模块并从 GUI 验证。
- 边界：0b 轮 1.21.1 日志仍观察到既有 Hud/Screen/Chams 重定义的 `VerifyError`；
  本节不将这些路径或尚未落地的视觉模块记为通过，其余版本真机均**未验证**。

## Epsilon 视觉移植：阶段 1 实体/世界覆盖层（2026-11-13）

- 注册 `ESP 2D`、`Name Tags`、`Health`、`Jump Circle`、`Hat`、`Block Highlight`、`TNT Timer`、
  `Logout Spots`，连同既有 `Kill Aura` 共 9 个模块。反射快照、实体缓存淘汰、屏外名牌剔除与
  TNT 屏幕细分均在客户端层完成，不引入版本分支或新 Mixin。
- `python tools/mapping/generate.py --check`（含 66 版 jar 交叉校验）与完整 `gradle build`
  **实测通过**。修复固定管线几何批次后直接绘制游戏文字导致的 `GL_INVALID_OPERATION`，
  `GlRendererTest.textClosesPendingGeometryBatch` 覆盖该切换。
- **1.21.1 真机通过覆盖层验收**：`client installed (modules=9)`，随后
  `world overlay: drawing (427x240): 59 draw call(s) from 8 module(s)`；画面可见实体框/血条、
  血量、第三人称名牌与帽子。证据 `tmp/epsilon-stage-1-final-1.21.1.log`、
  `tmp/epsilon-stage-1-final-1.21.1.png`。既有 Hud/Screen/Chams 重定义 `VerifyError` 仍按阶段 0
  的边界记录，本批不声称修复这些路径。
- **1.8.9 真机通过覆盖层验收**：`client installed (modules=9)`、`backend=gl-fixed`，最终日志为
  `world overlay: drawing (1280x720): 167 draw call(s) from 8 module(s)`；实体框/血条与文字同帧
  可见，修复后未再出现 1282。证据 `tmp/epsilon-stage-1-final-fixed-1.8.9.log`、
  `tmp/epsilon-stage-1-final-fixed-1.8.9.png`。
- 本轮未构造可辨识的 TNT 引爆与多人退服/重进场景；`TNT Timer` 的引爆表现和 `Logout Spots`
  的包驱动行为均为**未验证**。1.8.9 映射表缺少独立玩家移除包，不得据此声称该版退服标记可用。
  其余版本真机均未验证。

## Epsilon 视觉移植：阶段 2 扫描类（2026-11-14）

- 注册 `Block ESP`、`Hole ESP`、`Xray`、`No Ghost Blocks` 共 4 个模块（与阶段 1 合计 13 个）。
  `Block ESP`/`Hole ESP`/`Xray` 为 tick 快照 + 绘制期零反射；`No Ghost Blocks` 走
  `MultiPlayerGameMode#destroyBlock` 的布尔门（`GameplayHook.Sink.destroyBlock` 返回 `false`
  抑制客户端预测移除；`destroyBlock` 签名已入 66 张表，1.8.9 MCP 桥 `onPlayerDestroyBlock`）。
  计划曾设想把 `destroyStop()` 改成布尔钩子，实现采用更贴合 boolean 目标方法的 `destroyBlock` 门；
  两条路径接线点不同，`destroyStop` 路径未真实验收，不记为等价。
- **1.8.9 容器坐标根因修复**：`aliases-1.8.9.toml` 的 `[fields.x/y/z]` 规则 scope 指向
  `Vec3`(Vec3D)，而规则表按成员名全局键控，`Vec3i` 的 y/z 被错路由到 `NULL_VECTOR`（b）与
  y（c）——症状是 `getBlockPos` 非空但 `blockCoordinates` 返回 null（真机探针
  `chest=true pos=null`，无日志无异常）。按 srg/fields.csv/javap 三重证据改为按类覆盖：
  `x=a / y=c / z=d`（forge `field_177962_a/177960_b/177961_c`），1.8.9 表重生成，
  `generate.py --check`（含 66 版 jar 交叉校验）通过。1.12.2 及其余 legacy/modern 表经核对无此错位。
- **低帧率性能退化修复**：JFR（`tmp/nocturne-performance-before.jfr`）显示 Render 线程垃圾
  几乎全部来自 `HoleEspModule.scan` → `GameBridge.callMapped` →
  `ObfuscatedMapping.methodCandidates` 每格重建候选集合。三处修复：① `ObfuscatedMapping`
  类/字段/方法候选按（宿主，名）记忆化（表不可变，结果安全共享）；② `GameBridge` 新增
  调用计划缓存 `(实例类, 宿主, 规范名, arity) → Method`，命中即「校验实参 → 调用」，
  同键不同实参形状由 `matchesArgs` 把关回落全量解析，`invalidate()` 一并清空；
  ③ Hole ESP/Xray 扫描循环改为单次取 `world()` 并逐格复用 `BlockPos`（`blockStateAt`/
  `hasBlockCollision` 新增带 world/坐标重载）。新增 `GameBridgePlanCacheTest` 与
  `ObfuscatedMappingCandidateCacheTest` 钉住缓存语义。
- **真机**：1.8.9/1.21.1 场景（GUI 滚动、洞/矿/容器绘制、No Ghost Blocks 冒烟）在修复前已
  真机跑过，证据 `tmp/epsilon-stage-2-*-1.8.9/1.21.1.log/png`。
- **1.8.9 容器坐标复验通过（2026-11-14）**：`client installed (modules=13)` 后场景命令送达，
  探针输出 `chest=true pos=[2, 4, -4]`（修复前为 `pos=null`）；画面同时可见 Block ESP
  箱子描边、Hole ESP 安全洞绿填充、Xray 钻石矿青框，`world overlay: drawing (1280x720):
  18 draw call(s) from 3 module(s)`。证据 `tmp/epsilon-stage-2verify-1.8.9.log`、
  `tmp/epsilon-stage-2fix-blockesp-1.8.9.png`。
- 1.21.1 性能复验见下节 JFR 对比；其余版本真机未验证。
- **1.21.1 性能复验通过（2026-11-14）**：同机 `settings=profile` 60s 采样，三扫描模块全开
  （`world overlay: drawing (427x240): 59 draw call(s) from 3 module(s)`，地下致密场景）。
  修复前 12.4s 窗口采样分配 1.204 TB（≈97 GB/s），top 帧为
  `HoleEspModule.scan`/`GameBridge.callMapped`；修复后 60s 窗口 11.2 GB（≈187 MB/s，
  约 500×），nocturne 帧合计 ≈1.86 GB（`callMapped` 变参与扫描调用，已缓存的
  `readField` 仅 8 MB/60s），`HoleEspModule.scan` 跌出 top 榜；`Method.getParameterTypes`
  经形参记忆化后归零；GC 46 次/12.4s → 30 次/60s。证据
  `tmp/nocturne-performance-before.jfr`、`tmp/nocturne-performance-after3.jfr/.json`。
  修复后 top 帧 `Field.copy/getDeclaredFields` 的采样栈 5 帧且不含 nocturne 帧，
  归为原版/JDK 反射内部；未再观察到 <30 FPS 退化。

## Epsilon 视觉移植：阶段 3 弹道（进行中，2026-11-14）

- `Trajectories` 与 `ProjectileSimulator` 已接入；完整构建和 66 版映射及 jar 交叉校验实测通过。
- 隔离世界的中间构建中，1.8.9 手持弓可见轨迹与命中标记，日志
  `tmp/epsilon-stage-3traj-fixed-1.8.9.log` 记录 6 次绘制，截图
  `tmp/epsilon-stage-3-1.8.9-trajectory.png`。
- 同一中间构建的 1.21.1 在负高度手持弓可见轨迹，日志
  `tmp/epsilon-stage-3traj-fixed-1.21.1.log` 记录 7 次绘制，截图
  `tmp/epsilon-stage-3-1.21.1-trajectory.png`。
- 眼高与命中面修复后的构建在 1.21.1 显示手持弓轨迹，日志
  `tmp/epsilon-stage-3traj-final-1.21.1.log` 记录 25 次绘制，截图
  `tmp/epsilon-stage-3-final-1.21.1.png`。
- 路径与目标快照改为缓冲池后，1.21.1 仍显示弓轨迹，日志
  `tmp/epsilon-stage-3pool-1.21.1.log` 记录 25 次绘制，截图
  `tmp/epsilon-stage-3pool-1.21.1.png`；加入惰性实体扫描后，1.8.9 显示弓轨迹与四角命中面，
  日志 `tmp/epsilon-stage-3pool-final-1.8.9.log` 记录 6 次绘制，截图
  `tmp/epsilon-stage-3pool-final-1.8.9.png`。
- 区块边界现使用映射 `Level#isLoaded(BlockPos)`，无法解析时停止模拟并记录 unavailable；
  未加载目标不读取水状态的回归测试通过。1.13–1.14.3 用实际 intermediary 的
  `method_8477` 跨代桥接，66 版映射与 jar 交叉校验通过。
- 接入区块检查后，1.21.1 手持弓仍可见轨迹，日志
  `tmp/epsilon-stage-3loaded-1.21.1.log` 记录 25 次绘制，截图
  `tmp/epsilon-stage-3loaded-1.21.1.png`；该构建的 1.8.9、其他弹射物和其他版本尚未真机验证。
  桥接调用仍有分配，不将阶段 3 的零分配要求记为完成。
- 本轮重新启动 1.8.9 时，隔离测试窗口在注入前消失，已取消该次注入；因此不将此次
  区块检查构建记为 1.8.9 真机通过。
- 后续修正穿越未加载区块的 DDA 截断和遍历上限，并避免未加载起点产生虚假线段；
  对应回归测试、完整构建与 66 版映射和 jar 交叉校验通过。此构建尚未真机验证。

## Epsilon 视觉移植：阶段 4 实体外观（进行中，2026-11-14）

- 已注册 Chams、Crystal Chams、Pop Chams、Ysm Model；完整构建及图腾事件字段、
  YSM 几何回归测试通过。图腾效果依赖状态包事件，尚未实机触发验证。
- 1.21.1 隔离世界注入后生成末影水晶，截图
  `tmp/epsilon-stage-4appearance-1.21.1.png` 可见水晶覆盖轮廓；日志
  `tmp/epsilon-stage-4appearance-1.21.1.log` 记录三个启用模块共 38 次绘制。
  截图还出现大面积青色边框，来源待核对；不能将整阶段记为真机通过。
- 1.8.9 启用 Chams 后观察到自身第一人称包围盒产生贯穿画面的白线，截图
  `tmp/epsilon-stage-4appearance-before-1.8.9.png`；修正后注入并启用 Chams 与
  Crystal Chams，白线不再出现，日志 `tmp/epsilon-stage-4self-fixed-1.8.9.log`
  记录 8 次绘制，截图 `tmp/epsilon-stage-4self-fixed-1.8.9.png`。
- 1.8.9 水晶描边、YSM 自定义文件加载、图腾触发与其他版本尚未真机验证。


## Epsilon 视觉移植：阶段 5–10 与收尾（2026-11-14，1.8.9 / 1.21.1 真机注入验收）

- 阶段 5（效果/粒子）`HitParticles/Particles/MasEffects/KillEffect`、阶段 6（屏幕/GUI）
  `BetterChat/BetterScoreboard/TitleReplace/NoRender/Fullbright/WorldTweaks`、
  阶段 7（相机/手/动画）`CameraClip/FreeCamera/SneakTweak/HandView/GameAnimation/ItemPhysics/AspectRatio`、
  阶段 8（后处理降级组）`MotionBlur/AntiAlias/Filter/CustomSky/Shaders`、
  `registerModules()` 与真机日志 `client installed (modules=51)` 均为 51 个模块（此前记 55 为笔误，已订正）；
  `Totem Animation` 因无浮空图腾绘制钩子不注册，已重写为诚实占位（不订阅包、不声称等价）。
  后处理五项为降级占位，不等价于上游后处理链。
- 静态门禁：`gradle.bat build --console=plain --no-daemon` 实测 `BUILD SUCCESSFUL`
  （含 `verifyJarBytecode`、全量单测）；`python generate.py`（无 `--check` 重生成 26.x 五表）
  + `python generate.py --check` 实测 `all tables up to date`、66 版逐 jar 交叉校验通过。
- 收尾修复（静态 + 单测 + 本轮 1.8.9/1.21.1 真机注入验证）：`HudElementModuleTest` 改按 id 计数消除全局污染；
  `GameplayEventsTest` 补 4 个转发强断言；`CameraClip/FreeCamera/ItemPhysics` 的
  `setPosition/setDeltaMovement(DDD)` 改 `bridge.construct(Vec3, x,y,z)` 单参对齐映射描述符；
  `ObfuscatedMapping.isClassAbsent/classNameIn` 的斜杠键修正 + `isMemberAbsent` 补查字段表；
  `MasEffects` 环形索引改 `&(len-1)` 防溢出负索引；`Watermark` cached 初值取 `text.get()`；
  `NocturneClient.hideVanillaScoreboard` javadoc 与实现对齐；
  `requirements.txt`/`aliases-1.8.9|1.12.2.toml` 把 `rainLevel/thunderLevel/setRainLevel/setThunderLevel`
  四条别名从 `ClientLevel` 迁到 `Level` 段（1.8.9–1.14.3 生成表四项 resolved，解除 NoRender Weather 死开关）。
- 只读审查归并（A2/A7）：`GuiOverlay.needsFrame` 补第 5 参 `frameEffectsActive`，修
  `Motion Blur`/`Anti Alias` 单开且 GUI 关、无 HUD 时整帧早退「开了没反应」；
  `frameEffects.render` 包 `catch(Throwable)` 限流，异常不再中断本帧覆盖/HUD；
  `FrameEffects` 删未注册的 `InventoryBlur` 死消费者与死 `0.35` 权重、裸强转改 `instanceof`、
  `perspective()==-1`（人称不可读）放行第一人称；`ServerGuard` 告警串改冷却前置避免热路径分配；
  `Derp` javadoc 与 `AttackEvent`/`UseItemEvent` 接线对齐。两处 `destroyStop`/`destroyBlock`
  文档分叉已订正为实际接线（见阶段 2 与 `.omp/plans/EPSILON_PLAN.md`），不改代码接线。
  A2 的 `markerY`「墙盒下移」与 A7 的 `Derp Jitter cycle==0` 经核对为误报（前者由
  `HoleEspSurfaceTest` 钉住 `isWall` 三连以 y 为中心、`-1` 落墙底正确；后者短路返回 `0f`），未改。
- **真机注入验收（2026-11-14，当前构建 `940215c8` 之后 + 本轮 P1 修复）**：
  - **1.8.9**（`tmp/epsilon-stage-stage5to10-1.8.9.log`，截图 `tmp/real-189-client.png`）：
    `client installed (modules=51)`、`frame hook is live`、`GUI opened on install (openGui=true)`、
    `GUI overlay attached; backend=gl-fixed; input=lwjgl2`、`world3d backend=gl-fixed`、无 `VerifyError`/崩溃；
    前台窗口客户区 `853x480` 截图像素分析确认自绘 FaClickGui 矩形面板（大面积精确纯色 +
    淡蓝强调色行）真实绘制。
  - **1.21.1**（`tmp/epsilon-stage-stage5to10-1.21.1.log`，截图 `tmp/real-1211-client.png`）：
    `client installed (modules=51)`、`frame hook is live`、`GUI overlay attached; backend=gl-core; input=glfw`、
    `overlay active; input=glfw; backend=gl-core; screen=FaClickGui`、
    **`world overlay: drawing (427x240): 69 draw call(s) from 3 module(s), enabled=[Chams,Crystal Chams,Ysm Model]`**；
    截图像素分析确认 GUI 面板真实绘制。Hud/Screen/Chams 重定义路径的 `VerifyError` 为阶段 0 起
    记录的既有降级（转换器失败沿用原字节码），不阻断 GUI / 帧钩子 / 覆盖层，本批不声称修复这些路径。
  - 注入方式：1.8.9 用 JDK8 `tmp/Attach8.java`（`VirtualMachine.loadAgent` 带
    `mcVersion=1.8.9,openGui=true`），1.21.1 用 JDK21 `probe.AttachArgs`（同参数）；
    均绕过 CLI 只传 `mcVersion` 的限制，靠 `openGui=true` 在 LWJGL2/GLFW 下直接看到界面。
- **本轮 scout 归并（A3/A5/A9 三路只读审查）**：
  - 修 `Fullbright` 夜视 P1（`appliedEffect` 身份守卫导致每 tick 续期失效、停用后残留；
    改用 `weApplied` 布尔，停用走映射表精确 `removeEffect` 调用）与 `TrajectoriesModule` 的
    `tickCount` 自动装箱。
  - 按计划 `EPSILON_PLAN.md:7,265` 把 `TitleReplaceModule` 落 `Category.PLAYER`；
    按 A5/A9 硬规则补齐 `TitleReplace`/`NoRender`/`BetterChat`/`BetterScoreboard`/
    `PlayerInfoElement` 的「上游降级」javadoc，逐项点名删除的设置与原因。
  - A3 的 `worldMinY` 回退 0 建议经 `ProjectileSimulatorTest.unmappedWorldMinimumDoesNotStopNegativeHeightTrajectory`
    判定为误报并撤销：`getMinY` 规范名在 1.21.1 标 `absent(verified)` 但该版世界有负 Y，
    未映射时 `-Infinity` 是有意的安全默认，避免误截断负高度弹道。
  - **未改（审查建议 / 已知限制，不得记为完成）**：Chams.accept 复用与 Ysm `originalAllowed`
    恒 true 接线（语义不同 / 计划允许降级）；A3/A5/A9 的热路径每 tick 分配（BetterScoreboard
    `new Line[]`、Trajectories DDA `new BlockPos`、itemDescription/itemDisplayName、Chams `int[3]`、
    HandView 每帧 `construct`）、PopChams 包线程遍历实体；A9 的映射门禁垃圾键
    （`east(int)`/`getFOVModifier(float,boolean)` 等字面字段键）、1.8.9/1.12.2 legacy 别名缺失
    （TitleReplace actionbar、HandView 主手/挥臂）、`ObfuscatedMapping` 忽略 `absentReason`、
    `TotemAnimationModule` 诚实占位半接线。这些改动会触发 66 表重生成或改运行期解析/热路径，
    超出本轮「实机验收 + P1 修复」范围，需单独一轮真机复验。

- **边界**：仅 1.8.9 / 1.21.1 两版做了本轮构建的注入 + GUI 可见性 + 覆盖层绘制验收；
  55→51 笔误已订正；其余 64 版真机未跑；阶段 5–10 各模块的逐项游戏行为（粒子形态、
  HUD 内容、后处理降级观感、图腾触发）、1.21.1 阶段 4 青色边框来源、上述未并回的审查项，
  均不得记为通过。

## Kill Aura 移植（2026-11-12，真机未验证）

- 已按 eps 上游行为重写并注册 `Kill Aura`：Single/Switch 选靶、四类优先级、受限旋转、
  1.8 CPS 与 1.9+ 冷却攻击、Hit Select、进食/Scaffold 暂停，以及 CaptureMark / Circle /
  Firefly / Deobf 四种文字或线条 ESP。`Pause On Eat` 当前以“正在使用任意物品”近似，
  Deobf 不依赖上游纹理资源。
- `TargetManager` 新增 Players / Mobs / Animals / Villagers / Ambient / Water / Others 七类开关，
  水生生物优先于动物分类，盔甲架始终排除；距离改为眼睛到 AABB 的三轴外距，缺少包围盒时退回脚部。
- 映射面新增 `VILLAGER / MONSTER / WATER_MOB` 及 modern 别名、1.8.9/1.12.2 legacy 桥接；
  66 份表已重写，`python tools/mapping/generate.py --check`（含 javap）全部通过。
- 定向目标/几何测试、完整 `gradle test` 与 `gradle build` 均通过；`verifyJarBytecode` 通过，
  agent 与 launcher 两个 jar 均已生成。新增测试覆盖分类开关、Water 优先级、盔甲架排除、
  眼到 AABB 距离、box 12 边与 circle 分段数。
- **真机未验证**：本次没有运行中的游戏进程，未执行 1.21.1 注入；旋转、实际攻击与四种 ESP
  的真机表现均不得视为通过。

## 模块层清空（2026-11-12，待重写）

模块实现（`client/.../module/modules/**`，211 个 main 源文件 + 33 个测试）已整体删除，**模块层重写中**。
框架保留且单测覆盖：`Module` / `ModuleRegistry` / `GameModule` / `HudModule` / `ModuleKeybinds` / `Category` /
`ModuleConfigStore`、`TargetManager` 的好友与视线过滤、`HudModuleTest` 的 HUD 行迁移。
随之删除的挂钩点：`NocturneClient.registerModules` / `DEFAULT_ENABLED_MODULES` / `-Dnocturne.debug.modules`、
`GameplayEvents` 的 Xray/HandView/Totem/CameraClip/Timer/NoFog/NoRender 分支、`FrameEffects` 的
AntiAlias/Filter/CustomSky/Shaders 后处理与 Game Animation 动画、`GuiOverlay` 的 HUD 文本设置样式、
`TargetManager` 的 TargetFilter/AntiBot 过滤。本节之前所有「N 个注册模块」的验收结论**只属于已删除的实现**，
不得当成当前构建的能力。

## 映射生成器强化（2026-11-08，仅离线/单测，**未真机**）

本批不碰渲染数学，只把"表里的名字和描述符真的存在吗"这件事变成可执行的门禁：

- **描述符来自真实 jar**：类层级的 javap 结果现在被用来生成 `signatures` / `descriptors`，并作为
  `ModernResolver._on_jar` 的择优依据——候选方法必须在 jar 里声明同样的描述符，否则丢弃并试下一个
  重载。1.16.x 的 `Style#withColor` 之前写成 `(I)Lk;`（真实是 `(Lk;)Lob;`），就是这样被清掉的。
- **`--check` 默认连 jar 一起校验**（新增 `--fast` 退回纯文本比较）；`--javap` 单独跑交叉校验。
- **`absent` 带 `absentReason`**：`verified` / `ambiguous` / `unverified`，`--javap` 打印
  `absent verified=N unverified=M`，出现 `ambiguous` 直接 exit 1；旧版 anchor/legacy 路径一律记
  `unverified`，不再冒充"确认没有"。
- **成员别名表** `tools/mapping/member-aliases.txt`：改名不写 `absent`，按链式别名回退；
  `requirements.txt` 新增 `#成员!field` 强制字段标记（同名方法/字段并存时用）。
- **扫描面扩大**到 `agent/` 与 `ui/`，并修掉"同语句内两个字面量都被当成字段"的误判（改为按直接包裹的
  桥调用判定）；生成器对"按字段登记但映射源里是方法"直接报错。agent 的 timer 钩子因此补上了
  `resolveDescriptor`（`()F|()D`）。
- 规模：**165 个规范类 / 66 张表**。各版本 resolved / absent（`generate.py` 汇总行里的
  `absent` 是成员级 + 类整缺之和，下表分开列）：

| 版本 | resolved | absent（成员级） | 类整体 absent |
|---|---|---|---|
| 26.3 | 407 | 103 | 22 |
| 1.21.11 | 416 | 95 | 23 |
| 1.20.1 | 418 | 80 | 23 |
| 1.16.5 | 403 | 88 | 31 |
| 1.12.2 | 308 | 132 | 57 |
| 1.8.9 | 311 | 120 | 59 |

- 门禁：`generate.py --check --javap` → exit 0、0 problems、66 张表最新；单测 554 项
  （agent 71 / client 225 / ui 147 / core 65 / injector 46）。`client` 里
  `WorldProjectionNearPlaneTest.pointInsideTheNearPlaneStaysOnScreen` 由本批之外的新渲染测试引入，
  断言与透视数学不自洽（沿视线插值到近平面不改变屏幕位置），由渲染批次负责修；本批不改渲染数学。
- UI 侧：`UiBackend` 新增 `reliableAlphaBlend` 能力位（默认 `false`，`ModernRenderer`/`ExtractorRenderer`
  报 `true`），`OverlayDraw`/`BackendOverlayDraw` 据此决定整屏 alpha 混合；`GameBridge` 增加前置检查。

## 真机回归验收（提交 2d6c6a6）

- 2026-11-08：`2d6c6a6` 在 **1.8.9 与 26.3** 真机上完成回归，全部通过；测试 501 项零失败，
  66 张映射表 `generate.py --check` 通过，映射面 **162 个类**（26.3：resolved 393 / absent 147；该批之后已扩到 165 / 407，见上节）。
- 门禁命令：`gradle :agent:test :client:test :ui:test :dist:distJar --rerun-tasks --offline` →
  `BUILD SUCCESSFUL`；测试 agent 69 / client 184 / ui 140 / core 62 / injector 46 = **501 项零失败**。
- 交付 jar：`nocturne-0.1.0-SNAPSHOT.jar` 1170 个类，major 只有 51/52（`over52=0`），无
  `META-INF/versions`、无 `module-info`；`nocturne-launcher-0.1.0-SNAPSHOT.jar` 在此基础上多 37 个
  `net/miginfocom/**`（MigLayout，major 55），属启动器专用，agent 可见面仍是纯 Java 8。
- 1.8.9（原版 + LWJGL2）：GUI **开 / 关 / 重开**正常；GUI 打开时鼠标、滚轮、键盘都不穿透到游戏；
  关闭 GUI 后指针抓取与输入恢复；按 Esc 关闭自绘 GUI **不弹出暂停菜单**。
- 26.3（Fabric 0.19.5）：`sink=true`；`grabMouse` / `turnPlayer` / `onScroll` / SDL 滚轮四处输入钩子
  `patched=true`；原生暂停菜单与自绘 GUI 同时存在时不再互相遮挡；`disableScissor` 的
  `InvocationTargetException` 出现 **0 次**，无 `NoSuchMethodError` / `VerifyError` / 崩溃。
- 真机日志：`tmp/mc-1_8_9-run.log`、`tmp/mc-26_3_Fabric_0_19_5.log`（推送前的旧构建里这两份日志
  记录的 `screenOpen` / `disableScissor` / `getDisplayObjective` 三类报错均已在本轮修复）。
- 2026-11-08 `38705b4`：26.x 改由 `Gui.setScreen(Screen)` 投递 `ScreenEvent`（`Minecraft` 侧
  `setScreen` 仍 absent），26.3 真机 `hook H10 hit`；1.8.9 / 1.12.2 / 1.20.1 的 `Gui` 无此方法，
  表里显式 `absent`，不重复挂载。复验门禁：测试 505 项零失败（client 184 → 188），
  映射面仍 162 个类（26.3 resolved 394 / absent 147）。

### 已知缺口与明确降级（同一次回归的边界）

| 项 | 现状 | 说明 |
|---|---|---|
| 早期世代的 `ScreenEvent` | 1.8.9 / 1.12.2 / 1.20.1 的 `Gui` 没有 `setScreen`，表中显式标 `absent` | 26.x 已改为由 `Gui.setScreen(Screen)` 投递（`38705b4`，真机 `hook H10 hit`）；两代按版本互斥，不重复挂载，早期世代也不假装能投 |
| 1.21.5–26.3 Chams / 部分 Xray | 26.3 已实测钩子：Chams `submit`/`extractEntity`、Xray `ModelBlockRenderer#tesselateBlock` 均织入；26.2+ 区块失效已改走 `invalidateCompiledGeometry`（`reloadChunks=true`） | 1.21.5–1.21.11 的逐版本视觉仍未截图；没有真实绘制入口时仍显式写 `unavailable`，不静默假装生效 |
| 1.8.9 `Couldn't load chunk` | 存档自身问题，非客户端缺陷 | 该 NPE 的栈帧全部在 `1.8.9.jar` 内（`dn.a` → `MinecraftServer.run`），没有 nocturne 帧；换存档不复现 |

## 跨版本移植依赖验收

- 2026-11-06：映射要求扩至 **161 个规范类**；补 `KeyMapping#setAll/set/click`、`Entity#getDisplayName/getCustomName`、
  `Level#getBlockState` 与 1.14.4 的 `MultiPlayerLevel#entitiesForRendering`。`GameBridge` 增加
  `ClientLevel → MultiPlayerLevel → Level`、`ClientLevel → LevelReader → Level` 的方块/实体回退；
  输入短路按映射表所有类名/方法名/描述符组合注册，Fabric/Forge 命名空间不再只试原版混淆名。
- 2026-11-08：GUI 打开时阻断真实输入链——26.x `MouseHandler#turnPlayer(D)V`、`MouseHandler#onScroll(JDD)V`；
  1.8.9/1.12.2 `MouseHelper#mouseXYChange()V` 与 `Inventory#changeCurrentItem(I)V`。前两者防止视角旋转/快捷栏滚动，
  后者配合 `Minecraft.inGameHasFocus=false` 锁住 1.8.9 相机。
- 2026-11-04：公共动作、实体/物品/世界桥、移动与输入事件、双向包队列、OverlayDraw 线/纹理原语
  已接通；映射要求扩展到 125 个规范类。旧版字段 fallback 覆盖背包、物品数量、实体尺寸、TNT 引信，
  队伍与旁观者方法按真实 `EntityPlayer` 声明位置解析。
- 修正 1.12.2 `Vec3i` 上游源错位：三套运行期坐标固定为 vanilla `a/b/c`、intermediary
  `field_11175/field_11174/field_11173`、SRG `field_72450_a/field_72448_b/field_72449_c`。
- `build test dist --rerun-tasks` 通过，共执行 447 个测试且零失败；分发 jar 包含 66 张映射表和动作契约，
  抽查新增类均为 Java 8 字节码。
- 带原始 StackMapTable 的 move/packet 回归样本在修复前均抛出真实 `VerifyError`，补回参数
  `CHECKCAST` 后通过；混合 3/4 参与 6/7 参移动包构造器也有独立回归覆盖。
- `python tools/mapping/generate.py --javap` 对 66/66 个真实 client jar 的全部已解析 vanilla 成员
  校验通过。此处不声明 66 个版本均完成真机运行验收。

## OpenVape 全量模块移植验收

- 2026-11-05：按 `ModManager` 权威注册表覆盖 **108 个去重顶层模块**，另保留 Watermark/AutoRespawn，
  总计 110 个注册模块。分类数量为 COMBAT 23 / MOVEMENT 9 / RENDER 38 / WORLD 11 /
  INVENTORY 11 / PLAYER 11 / MISC 7。重复注册的 BedPlates/NoItemRelease/Timer 只保留一个实例。
- `OpenVapeModuleRegistryTest` 验证全部模块构造、分类数量与无游戏环境启停；不可逆 Panic 单独排除。
  完整 `build test` 通过，457 个测试零失败。
- 所有转换器按钩子类与方法做精确幂等检查；attackPost 在头部捕获 Player/Entity、所有 RETURN
  消费捕获，取消攻击不产生 post。真实 ASM 样本覆盖 StackMapTable、pre/post 链和重复 retransform。
- Chams 接 `EntityRenderDispatcher` 首参回调；Xray 接 `BlockRenderDispatcher` 的
  `BlockState + BlockPos` 双参门控并支持真实 Cave Mode；Timer 按版本写真实字段
  （1.8.9 `timerSpeed`、1.12.2 `tickLength`、1.16.5+ `msPerTick`），1.21+ 的 `DeltaTracker`
  接口没有可织入方法体，能力表显式报不可用而不是假 woven。新增转换器均通过 JVM verifier 行为测试。
- `GuiOverlay` 已提供真实文本/多行 HUD、ActiveModules、后端渲染状态与帧缓冲读取；
  InventoryBlur 使用 4× 降采样，MotionBlur 使用可配权重的历史帧混合。
- 映射要求扩展至 161 个规范类；`python tools/mapping/generate.py --javap` 对 66/66 个真实 client jar
  的全部已解析 vanilla 成员校验通过。复杂商业 AI、完整轨迹预测与伤害模型按 Nocturne 的公共动作/目标/
  放置/渲染接口重写核心行为，不复制 OpenVape 实现文本，也不把该结论外推为全部版本真机通过。

## 模块框架扩展验收

- 基线有 14 个模块类、13 个已注册模块；`XrayModule` 仍未注册，没有因分包而启用未接通的渲染功能。
  本轮新增 `KeepSprintModule`、`FastPlaceModule`、`SpawnerFinderModule`、`AutoToolModule`、
  `AutoClickerModule`、`NoFallModule` 后为 20 个模块类、19 个已注册模块。
- `Category` 增至七项，模块按分类分包并连续注册。Java 8 进程实际启动后，
  `FaClickGui` 分类摘要为 `COMBAT, MOVEMENT, RENDER, PLAYER, MISC (5/7)`，空分类不占 Tab。
- `gradle build test` 通过；修正效果常量的持有类为 `MobEffects` 并重建映射后，
  66 张表的 `generate.py --check` 与 `generate.py --javap` 均通过。
- 1.8.9 / 1.16.5 实机主菜单上确认原有四个 Tab 可见；截图为
  `tmp/phase0-1.8.9.png`、`tmp/phase0-1.16.5.png`。本轮不据此声明模块游戏行为已验收。
- 26.3 Fabric 的本轮 `premain` 诊断只确认启动与模块装配；日志出现 Mixin 注册，
  但未出现绘制回调、GUI 不可见，因此不记为通过。证据：`tmp/phase0-26.3-retry.log`。

## 游戏事件投递验收

- 2026-10-30 在 26.3 原版主类运行、注入当前构建后，H1–H8 均在真机日志命中：玩家 tick 前后、
  `sendPosition` 前后、双向网络包、实体攻击前置/后置、左键与使用物品、SDL 键盘和鼠标输入。
- 抓取运行中的 `MultiPlayerGameMode` 字节码确认：`attack` 先调用 `GameplayHook.attack`，取消时直接返回；
  正常路径末尾调用 `GameplayHook.attackPost`。同类多转换器链保留前置与后置钩子，且后置先织、门控后织，
  避免门控新增的 `RETURN` 被误当作正常返回。单元测试覆盖这两条顺序约束。
- `sh C:/Users/liuyyx/Desktop/nocturne-client/tmp/gw.sh test dist` 全绿；
  本轮只验收 26.3，不把该结论外推到其余 65 个映射版本。

## 动作翻译层验收

- `contract/actions.yaml` 已打入交付 jar；原有 `attack / place / useItem / setRotation / sendPacket /
  readState` 六项已扩展为攻击/点击、主副手使用与挥手、容器、聊天、换槽、射线、移动与玩家命令等
  完整移植动作面。契约测试覆盖内容与重复 id 拒绝；绑定测试覆盖候选回退、真实 `Method`/构造器
  调用、全部未命中和调用失败后的一次性禁用。
- 2026-10-30 在 26.3 真机上原有六个动作均 `available=true`；`readState` 返回真实坐标、朝向与地面状态，
  `setRotation`、`place`、`useItem`、`sendPacket` 均实际调用返回 `true`。`attack` 的候选绑定与真实
  方法调用由单元测试覆盖，26.3 上绑定成功。
- 真机曾发现 `sendPacket` 错绑 Netty `Connection`：`LocalPlayer.connection` 的实际类型是
  `ClientPacketListener`，调用因此被 `IllegalArgumentException` 拒绝。契约已改为
  `ClientPacketListener.send(Packet)`，并在新实例复测 `sendPacket=true`；契约测试固定该宿主。

## 设置值与 GUI 可见性验收

- 新增 `TextValue / BoundsNumberValue / SlotValue / KeyValue / GroupValue / MultiBoolValue`，
  覆盖文本截断、区间钳制与排序、槽位/按键哨兵、子组、固定选项多选。`Value.visibleWhen`
  是动态条件，只影响 GUI，不改变模块读值。
- Fatality 已提供文本编辑、双滑轨、九槽、按键捕获、多选弹层和分组行；隐藏行高度归零，
  子行同时受父组展开状态、父组条件和自身条件约束。单元测试覆盖全部行映射和这些组合规则。
- 离屏运行真实 `FaClickGui` 的 `docs/research/LabFatalityGui.java`，`Controls` 卡片显示六类新控件
  与展开子项，`LAB distinctColors=650 / PASS`，证据 `tmp/fatality-controls.png`。首轮发现文本行
  未把当前值同步到编辑缓冲、只显示占位符，已修复并重新渲染确认。此项是离屏表面验收，
  不冒充 26.3 或其他版本的真机交互结论。

## 动作映射面扩充验收

- 需求表补入 `ClientPacketListener.send`、`MultiPlayerGameMode.useItemOn/useItem`、
  `LocalPlayer.connection`、`InteractionHand.MAIN_HAND`、`Minecraft.hitResult` 与
  `BlockHitResult.getBlockPos/getDirection`。`MAIN_HAND` 由映射字段名解析，不在混淆版本上硬编码。
- 交互方法存在两代签名：1.16.5 的 `useItem` 带 `Level`、`useItemOn` 带 `ClientLevel`，26.x 已移除。
  契约给每个候选显式声明 `arguments`，绑定器选中间标后按该顺序装配实参；缺失首候选时回退下一形状。
- `--javap` 首轮暴露 22 个旧版错误：1.8.9–1.14.3 的 `getBlockPos` 被全局规则误指到
  `TileEntity.getPos`；1.14 又把 `RayTraceResult` 基类当成 `BlockHitResult`，且方法 ID 已拆成
  `method_17777/17780`。已分别修正别名、1.14 类锚点与方法锚点。
- 全量 `generate.py --javap` 通过：66 个版本的每一条已解析成员都与真实客户端 jar 对上，
  22 个问题清零。26.3 真机用修正后的多签名契约复测 `place=true`、`useItem=true`。
- 1.8.9 没有 `InteractionHand`，因此 `place/useItem` 仍按契约显式降级；没有伪报为已支持。

## B1 状态与输入模块验收

- `KeepSprint` 已移植：攻击前捕获水平动量，攻击后仅在确认原版 0.6 减速确实发生、玩家存活且满足
  空中条件时恢复动量与疾跑；Velocity/Normal 两组参数、Buffer Abuse 累计与回落均已接上。
  映射同时支持现代 `getDeltaMovement/setDeltaMovement` 与旧版 `motionX/motionZ`，受击计时读
  `LivingEntity.hurtTime`。Buffer 计数状态机单独测试了爆发、回落与重置序列。
- `FastPlace` 已移植：按 All/Blocks/Projectiles 过滤主副手物品，通过映射类别判定
  `BlockItem/SnowballItem/EggItem`，再压缩 `Minecraft.rightClickDelay`。
- 2026-10-31 的 26.3 真机同步验收：两个模块均注册成功，`FastPlace.onTick()` 在同一线程把
  `rightClickDelay` 从 4 写成 1；异步采样看到 0 是游戏每 tick 递减造成的，不是模块失效。
- 新增物品/运动/延迟需求后，`generate.py --javap` 对 66 个版本全绿（82 类），
  `gradle test dist` 全绿。
- 尚未移植的复杂输入模块（SafeWalk/InvWalk/AntiAFK）依赖移动输入锁或旋转控制，留给对应批次，
  不把它们算进本次“已验收”。

## B2 渲染覆盖层模块验收

- 2026-11-29：补齐 1.9–1.14.3 的方块状态读取与 1.14–1.14.3 的 StorageEsp 区块表；
  `StorageEspMappingTest` 和 66 版映射 jar 门禁通过，上述旧版尚未真机验收。
- `SpawnerFinder` 已移植：复用新抽出的 `BlockEntityScan` 遍历已加载区块，按
  `SpawnerBlockEntity#getSpawner` 读刷怪逻辑，优先 `BaseSpawner#getEntityNameToSpawn`，
  26.3 退回 `getOrCreateDisplayEntity`；白名单按 `minecraft:` 命名空间归一化后匹配。
  `StorageEsp` 同步改用共享扫描器，三套区块表形态只在 `BlockEntityScan` 维护一份。
- 已补 `SpawnerBlockEntity/BaseSpawner` 及其方法映射；1.8.9/1.12.2 走
  `TileEntityMobSpawner.getSpawnerBaseLogic`。全量 66 版本 `generate.py --javap` 全绿（84 类）。
- 真机 26.3：夜晚放置带 Zombie 的刷怪笼后，扫描到 `spawnerName=Zombie`；
  独立投影 + 计数型 `OverlayDraw` 直接调用模块得到 `draws=3 text=Zombie [4]`，
  证明模块收集、匹配、投影与标签绘制链路正确。
- **26.3 Fabric 已修复并真机可见**：SDL 栈没有帧钩子，唯一入口是 `Screen/Hud.extractRenderState*`。
  attach 时这两个类已被 Fabric Mixin 追加接口，`redefineClasses` 会报“attempted to change
  superclass or interfaces”；改为 `premain` 在类首次定义前注册 ASM 回调，26.3 日志出现
  `hook transform`、`gui draw hook active`、`frame hook is live`、`GUI overlay attached`，
  桌面截图可见三列 FatClickGui。`premain` 还提前注册 `LocalPlayer` 事件钩子，避免同样的
  Mixin 结构变化。
- **26.3 运行中 attach 已恢复 GUI**：先 `retransformClasses` 捕获包含 Fabric Mixin 接口的**当前字节**，
  再在其上注入并 redefine，`Hud/Screen` 不再因接口集合变化被拒。真机日志出现
  `hook transform`、`gui draw hook active`、`GUI overlay attached`，主菜单截图可见完整三栏。
  游戏事件钩子也改为同一策略：`LocalPlayer.tick/sendPosition`、`Connection.send/channelRead0`、
  `MultiPlayerGameMode.attack`、`Minecraft.startAttack/startUseItem`、`KeyboardHandler.keyPress`
  均以当前字节注入；运行中 attach 真机验证 NoFall `motion.events=136 forcedGround=54`。
  不再要求 26.3 必须启动期 `-javaagent`。
- 开关键除配置键外额外接受 **INSERT**（AWT `VK_INSERT`）：第三方客户端常占用右 Shift，
  两个入口都能开关，避免“按了只开别人的面板”。1.8.9 已用真实按键注入分别验证右 Shift 与 INSERT。
- 26.3 点击自绘界面会把光标拽回中心：`MouseHandler#onButton` 不能整条屏蔽（`activeButton` 是界面
  按钮来源），改为对 `MouseHandler#grabMouse` 做输入短路。真机将光标放到 `(1000,800)` 点击后仍为
  `(1000,800)`，不再居中。
- 2026-11-01 追加：`InputBlock` 的 `blocked` 也会被 Knot 再加载一份，导致 `grabMouse` 短路读到
  `false`。占用/按键状态已统一搬到 bootstrap 的 `KeySink`；复验光标 `(1000,800)` 点击后仍为
  `(1000,800)`，GUI 保持打开。
- 用户指正刷怪笼白天不刷怪；已把世界设为夜晚后验证，测试环境正确。

## B3 背包与物品模块验收

- `AutoTool` 已移植：准星指向方块时，按 `ItemStack#getDestroySpeed(BlockState)` 在快捷栏
  0–8 槽中选最高分，`Instant swap / Swap to delay / Swap back / Swap back delay /
  Only while sneaking` 已接。武器评分、战斗中/使用中过滤没有可靠映射面，故不提供假开关。
- 映射补入 `ClassType.INVENTORY`、`Player#inventory`、`Inventory#selected`、
  `ItemStack#getDestroySpeed`；1.8.9/1.12.2 分别走 `currentItem` 与 `getStrVsBlock`。
- 单元测试覆盖最高分、全空、并列保持当前槽。26.3 真机同步验收：石头目标下钻石镐速度 8.0，
  模块把选中槽从 1 切到 0；命令语法错误与“打泥土不加速”两个测试假象已排除。
- 全量 66 版本 `generate.py --javap` 全绿（84 类），`gw.sh test dist` 全绿。

## B4 点击与攻击模块验收

- 动作契约新增 `click`，绑定 `Minecraft#startAttack`（零参），模块不再自行反射点击入口。
- `AutoClicker` 已移植：CPS、Normal/Extra/Extra+ 随机化、Jitter、Hold to click、Trigger mode
  （准星为 `EntityHitResult` 才点击）；左键按下状态由 `MouseButtonEvent` 维护。
- 26.3 真机：`clickAvailable=true`，投递按住事件后 800ms 内 `clicks=5`，日志同时出现 H6 命中，
  证明点击确实进入游戏左键入口。
- 物品白名单、破方块保留、HitSelect/BlockHit 互锁尚未移植，因此未提供对应假开关。
- 全量 66 版本 `--javap` 全绿（85 类），客户端测试与 `dist` 构建通过。

## B5 旋转与放置模块验收

- 新增共享 `RotationController`：优先级 + TTL 仲裁，收到请求立即把 yaw/pitch 写入本地玩家，
  Motion 事件同向提交；`AimAssist` 与 `Scaffold` 只登记朝向，不各自反射。
- `Scaffold` 移植可运行子集：扫快捷栏方块、选槽、向下寻找“实心支撑 + 上方空气”的表面、
  通过动作层对支撑面 UP 执行放置；不做移动接管或 GodBridge。
- 26.3 真机：请求 yaw=90/pitch=20 后 `PlayerState` 立即读到 `yaw=90.0 pitch=20.0`；
  支撑方块非空气、上方目标为空气，`placeAt=true` 后目标 `targetAirAfter=false`（方块真实落下）。
- 1.8.9 绑定面：`action.place=true`、`action.attack=true`、`action.click=true`、
  `action.setRotation=true`；旧版放置候选 `onPlayerRightClick` 已进映射。
- 1.8.9 真机补齐：打开 GUI 时每帧把 `Minecraft.inGameHasFocus` 压为 false，实测 `true → false`
  且移动鼠标后 yaw 不变；`Entity#onGround` 补 `onGround` 别名后 `PlayerState` 不再返回空快照，
  Scaffold/AimAssist 能读到真实坐标。
- 1.8.9 相机：零参 `getEyePosition` 的 arity 回退会误命中同名无参方法并返回 World 对象；
  按 `Vec3` 返回类型剔除后，`CameraState.update=true`，世界覆盖层恢复。

## B7 大型状态机模块验收

- `KillAura` 移植：目标列表复用 `TargetManager`，按 Swing/Attack range、Max angle、Max targets、
  APS 与目标过滤执行真实 `MultiPlayerGameMode#attack`。
- 26.3 真机：召唤僵尸后 `targets=1 distance≈3.0`，1–3 秒内血量由 20 → 18.12 → 14.06，
  证明攻击动作确实到达服务端。
- 1.8.9 真机：帧钩子原先直接调 `FrameDispatcher.dispatch`，模块 tick 根本未执行；新增
  `ModuleTicker` 挂到同一分发器后，`ticks` 正常增长，客户端测试僵尸 `targets=1 attacks=9`。
- 1.8.9 集成服务端：通过游戏聊天命令在服务端生成僵尸，KillAura（Mobs=true，范围 6）使血量
  `17.16 → 10.72`，`attacks=10`；攻击包确实到达服务端。

## B8 目标选择与视角模块验收

- 新增共享 `TargetManager`：活体/玩家/怪物/隐身过滤、距离、水平半角、按距离/角度/血量排序。
- `AimAssist` 移植：距离、Max angle、水平/垂直速度、Require mouse down、目标模式与目标过滤；
  26.3 真机在按住目标期间 yaw 由 61.56° 平滑推进到 90°，同时目标仍在 3 格内。
- 不提供穿墙可见性过滤；模块不把“角度内”宣称成“能看见”。

## B6 网络包模块状态

- `NoFall` 已实现：订阅 `MotionEvent.pre`，仅当未滑翔、非创造/飞行、下落距离 >2.224 且垂直速度为负时，
  把提交给服务端的 `onGround` 置 true；跳跃/鞘翅 `isFallFlying`、Abilities 字段均走映射并带旧版回退。
- 补入 `Abilities`、`Player#getAbilities/capabilities`、`isFallFlying`、`motionY` 映射；
  全量 66 版本 `--javap` 全绿（86 类），纯条件单测覆盖滑翔/创造/速度边界。
- **26.3 真机通过**：`premain` 在类定义期织入 `LocalPlayer.sendPosition` 的 motionPre/Post；
  桥接 bootstrap 与游戏加载器的 `GameplayHook.Sink` 后，3.5s 内观察到 `motion.events=140`、
  `forcedGround=56`。把玩家切生存并传送至空中后，56 个提交包被 NoFall 改成 onGround=true，
  证明 MotionEvent 与 NoFall 的提交改写都在真实游戏路径上生效。
- 1.8.9 侧 `motionPre/Post` 已由 `--javap` 匹配的旧名（`bew.p()` 等）织入；本轮未进入世界，
  不额外声明 1.8.9 NoFall 真机通过。

## B9 既有模块设置项对齐

- `Sprint` 按上游补 `Cancel Invis`：隐身且勾选时不再强制疾跑，避免疾跑粒子暴露位置；
  映射补 `Entity#isInvisible`（1.8.9/1.12.2 走别名），纯条件单测覆盖蹲下/隐身/静止。
- 已逐项检查现有模块：可执行行为均有真实设置项；上游依赖渲染 pass、目标管理或物品白名单的设置
  未伪造，按能力边界不提供。B9 以“可执行设置已对齐”收口，后续新增能力时再补对应项。

## 1. 映射表：每版本一张，四个加载器命名空间

表的规模为 **165 个类**（客户端实际解析的规范面；1.8.9–26.3 共 66 张表，26.3 resolved 407 / absent 103）。每个类/成员带
`vanilla` / `fabric` / `forge` / `neoforge` 四套运行期名 + **配套的 JNI 描述符**；
运行时按 `vanilla → fabric → forge → neoforge → 规范名` 依次尝试，因此
**同一份表同时服务原版、Fabric、Forge、NeoForge 四种安装**（不做加载器探测）。

| 命名空间 | 运行期类名 | 运行期成员名 | 数据源 |
|---|---|---|---|
| `vanilla` | 混淆（`enn`） | 混淆（`N`、`f_90977_`） | Mojang 官方 `client_mappings`（1.14.4+）；1.8.9/1.12.2 用本机 SRG |
| `fabric` | intermediary（`net.minecraft.class_1657`） | intermediary（`method_1551`） | FabricMC/intermediary（1.14+）、Legacy-Fabric/Legacy-Intermediaries（1.8.2–1.13.2） |
| `forge` | 可读名（`net.minecraft.client.Minecraft`） | SRG：`func_`/`field_` ≤1.15.2，`m_`/`f_` ≥1.16.5 | MinecraftForge/MCPConfig `joined.tsrg` |
| `neoforge` | 同 forge | 1.20.1 同 forge；**1.20.2+ 即 Mojmap 名**（未混淆） | 同 forge / 恒等 |

**覆盖 66 张表**：`1.8.9 – 26.3` 的**每一个 release** 都有表。
`python tools/mapping/generate.py --check` 全绿；生成器与联表细节见 `tools/mapping/README.md`。

**1.9 – 1.14.3 怎么来的**：这些版本早于 Mojang 官方映射（1.14.4 首发），且 1.13+ 没有 MCP 人类名，
两条老路都到不了。改走 **intermediary 锚点**：intermediary 名跨版本稳定（`class_310`/`field_1724`
在每个版本都指向同一个成员），于是先在 1.12.2 学到 `规范名 → intermediary`，再到目标版本的 tiny
文件里反查出混淆名，Forge 命名空间再由混淆名接该版本的 SRG（1.9–1.12.1 用 MCP 自己的
`joined.srg`，1.13–1.14.3 用 MCPConfig）。

**唯一的不完整**：`1.9.1 / 1.9.3 / 1.10.1` 三个点版本 MCP 从未发布 SRG，因此它们的表只有
`vanilla` / `fabric` 两套名（`forge` 缺省）；其余 63 个版本四套齐全。

以下是**真机验证过**的版本的绘制/帧钩子差异：

| 版本 | 混淆 | 映射表来源 | 绘制代际 | 帧钩子目标 | 表状态 |
|---|---|---|---|---|---|
| 1.8.9 | 混淆 | SRG+MCP CSV+人工别名 → +fabric/forge 命名空间 | A | `Display.update()V` | ✅ 已产出（193 具名成员；`--javap` 通过） |
| 1.12.2 | 混淆 | 同上（`vanilla1122` / `forge1122`） | A | `Display.update()V` | ✅ 已产出（189，`--javap` 通过） |
| 1.16.5 | 混淆 | ProGuard + MCPConfig + intermediary | B | `glfwSwapBuffers(J)V` | ✅ 已产出（212，`--javap` 通过） |
| 1.21.4 | ✅ **真机已实测**（BMWClient 整合包 + Fabric：`backend=gui-extractor`、`Screen.render` 钩子织入；我方 UI 渲染正常，被整合包自带 LiquidBounce 菜单覆盖） | ✅ | ✅ 已产出 | ✅ 可见（三列面板 + 中文标签） |
| 1.21.10 | ✅ **真机已实测**（`1.21.10-opal` + Fabric：`class_437.method_25394` 织入 → `backend=gui-extractor` → `first frame 427x240, font=class_327`；`overlay active`） | ✅ | ✅ 已产出 | ✅ 可见（三列 + 文字） |
| 1.21.11 | ✅ **真机已实测**（`class_437.method_25394` 织入 → `backend=gui-extractor` → `first frame 427x240, font=class_327`；`FaClickGui` 完整显示，文字按设计字号缩放） | ✅ | ✅ 已产出 | ✅ 可见（三列 + 中文标签，无截断） |
| 1.20.1 | 混淆 | 同上 | B | `glfwSwapBuffers(J)V` | ✅ 已产出（219，`--javap` 通过） |
| 1.21.4 | 混淆 | 同上 | B | `glfwSwapBuffers(J)V` | ✅ 已产出（219，`--javap` 通过） |
| 1.21.10 | 混淆 | 同上 | B | `glfwSwapBuffers(J)V` | ✅ 已产出（221，`--javap` 通过） |
| 1.21.11 | 混淆 | 同上 | B | `glfwSwapBuffers(J)V` | ✅ 已产出（220，`--javap` 通过） |
| 26.2 | 未混淆 | 恒等（+ 逐成员存在性校验） | C | `SDL_GL_SwapWindow(J)Z` | ✅ 已产出（221，`--javap` 通过） |
| 26.3 | 未混淆 | 恒等（+ 逐成员存在性校验） | C | `SDL_GL_SwapWindow(J)Z` | ✅ 已产出（221，`--javap` 通过） |

> 各版本行内的成员数差异来自 `absent`：该版本运行时**没有**对应类/成员时显式标注，
> 由运行期打一次性日志并回退规范名，而不是把规范名当混淆名静默使用。

> **已知不确定项（1.16.5 的 Forge 成员名）**：本世界 MCPConfig 的 1.16.5 `joined.tsrg` 给的是
> `m_`/`f_`（与它 1.14.4–1.15.2 的 `func_`、1.17+ 的 `m_` 自洽），而本机 OpenVape 的
> `forge1165/methods.csv` 给的是 `func_71410_x`。两种说法不能同时成立，且本机**没有**可裁决的
> Forge 1.16.5 运行产物（`libraries/net/minecraftforge/forge` 仅有 1.8.9 与 1.20.1）。当前按
> MCPConfig 生成；装一台 Forge 1.16.5 后用 `--javap`-等价的方式核对即可定案。

> 26.x 的映射表不是「不必要」：未混淆只意味着**名字相同**，成员**存不存在**仍逐版本不同
> （例如 26.2 的 HUD 入口与 26.1 不兼容）。表里的 `"absent": true` 就是给这种情况用的。

## 2. 运行时选表

- 注入器判定版本族（命令行里的 `--version <id>` 或 `versions/<实例名>/`），随 agent 参数传 `mcVersion=`。
- agent 读 `/mappings-<版本族>.json`；没有表或版本未知 → 恒等映射 + **日志**（不静默）。
- 版本族归一化：`1.8.9优化` → `1.8.9`；`26.3-Fabric 0.19.5` → `26.3`。

## 3. 绘制/输入能力矩阵

| 能力 | 代际 A（1.8.9/1.12.2） | 代际 B（1.13–1.21.x） | 代际 C（26.1–26.3） |
|---|---|---|---|
| **UI 绘制后端** | `gl-fixed`（固定管线） | 1.13–1.19 = `gl-core`（`ModernRenderer`；1.16–1.19 默认走它——`gui-stack` 只有 gl-core 绑不上核心 profile 时才用，`fill` 整数像素矩形 + 位图字体缩放导致圆角阶梯与方块字）；1.20–1.21 = `gui-graphics`（D2 sink；日志 `gui-graphics stack`，`backendName()` 仍报 `gui-extractor`；1.21.1 attach 与 1.21.11 的历史实测仍是 `gl-core`） | `gui-extractor` |
| 矩形 | `Gui.drawRect` | 1.16–1.19 `GuiComponent.fill(PoseStack,…)`；1.20–1.21 `GuiGraphics.fill` | `GuiGraphicsExtractor.fill` |
| 文字 | `FontRenderer.drawString`（自绘） | `drawString(PoseStack,Font,…)` / `GuiGraphics.drawString(Font,…)` | `extractor.text(Font,…)`（字体不自绘） |
| 字体度量 | `getStringWidth` / 行高 9 | `Font.width` | `Font.width` / `lineHeight` |
| 裁剪 | 直接 GL `glScissor` | 1.19.1+ `GuiComponent.enableScissor(x1,y1,x2,y2)`；1.16–1.18 无该原语，回退 `RenderSystem.enableScissor(x,y,w,h)`（静态） | `enableScissor/disableScissor` |
| 按键 | `KeyBinding` + LWJGL2 `Keyboard` | `KeyMapping` / `InputConstants.Type.KEYSYM.getOrCreate(vk)` | `InputConstants.isKeyDown` |
| 鼠标 | LWJGL2 `Mouse` | `MouseHandler.xpos()/ypos()` | 同左 |

### 3.1 1.16–1.19 `GuiComponent` 成员可用性（映射表实测）

数据直接读 `client/src/main/resources/mappings-<版本>.json` 的 `net/minecraft/client/gui/GuiComponent.methods`；
`absent` 是生成器标注的「该版本运行时没有此成员」。`drawCenteredString` 未进 `tools/mapping/requirements.txt`，
表里没有该项（1.16.5 实测为 `a`，与 `fill` 同名，这正是绑定必须先查映射名、不能只按签名匹配的原因）。

| 版本 | `fill` | `drawString` | `drawCenteredString` | `enableScissor` | `disableScissor` |
|---|---|---|---|---|---|
| 1.16 | `a` | `c` | 未纳入表 | `absent` | `absent` |
| 1.16.1 | `a` | `c` | 未纳入表 | `absent` | `absent` |
| 1.16.2 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.16.3 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.16.4 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.16.5 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.17 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.17.1 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.18 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.18.1 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.18.2 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.19 | `a` | `b` | 未纳入表 | `absent` | `absent` |
| 1.19.1 | `a` | `b` | 未纳入表 | `a` | `l` |
| 1.19.2 | `a` | `b` | 未纳入表 | `a` | `l` |
| 1.19.3 | `a` | `b` | 未纳入表 | `a` | `l` |
| 1.19.4 | `a` | `b` | 未纳入表 | `a` | `l` |

### 3.2 输入钩子矩阵

| 目标 | 织入方式 | 关键约束 |
|---|---|---|
| `KeyboardInput#tick()V` | 头部 `inputTickCapture(Object)` + 末尾无参 `inputTick()`（`InputTickHookTransformer`） | 1.16.5 的 `RETURN` 处 StackMapTable 会把槽 0 裁成 `top`；末尾 `aload 0` 会触发 `VerifyError: Bad local variable type`。多返回点重复消费为空操作。 |
| `EntityRenderDispatcher#render(...)` | 头部 `chamsPre(Object)` 捕获实体 + 末尾无参 `chamsPost()`（双端 `CallbackHookTransformer`） | 实体形参在末尾可能被裁成 `top`；禁止单点末尾 `aload`。 |
| `Hud` / `Screen` 绘制入口 | 头部捕获绘制上下文 + 末尾无参消费 | 1.16–1.19 的 `PoseStack` 与 26.x 的 `GuiGraphicsExtractor` 同一规则；单点末尾注入已从注册路径移除。 |
| `KeyMapping#setAll/set/click` | `InputBlockTransformer` | 映射表必须带 `setAll()V`、`set(InputConstants$Key,boolean)`、`click(InputConstants$Key)` 的三命名空间描述符；注册按所有类名/方法名/描述符组合尝试。 |

## 4. 验收状态

| 版本 | 注入 | 帧钩子 | 表 | 界面可见（真机） |
|---|---|---|---|---|
| 1.8.9 | ✅ **真机已实测**（官方 1.8.9 + LWJGL2：attach → `agentmain` → 帧钩子 live → 叠加层 attach → 右 Shift 开/关，四个分类面板与模块名正常显示；`tmp/mc189*.log`） | ✅ | ✅ 已有表 | ✅ 可见（`backend=gl-fixed` 固定管线、`screen=ClickGui`（旧界面）；P5 输入：右 Shift 唤出 ✅ / Esc 关闭 ✅ / 鼠标点选 ✅ / 滚轮 ✅（2026-11-08 真人验收，@2d6c6a6；此前合成事件进不了 LWJGL2 队列，只能走读派发链）；2026-11-08 复验：`openGui=true` 进世界后 `inGameHasFocus=false`，`MouseHelper#mouseXYChange` 与 `Inventory#changeCurrentItem` 均 `patched=true`，视角/快捷栏输入链已短路；@2d6c6a6 再验：开/关/重开正常、鼠标/滚轮/键盘不穿透、关闭后恢复、Esc 关闭自绘 GUI 不弹暂停菜单） |
| 1.16.5 | ✅ **真机已实测**（官方 1.16.5 + LWJGL3；**默认 `backend=gl-core`**；D3.1 性能收尾后：同色几何合批 `draw/s=1056`、相机按 partialTicks 插值、类解析走桥缓存、陷阱箱判定按方块实体缓存）（2026-11-03 起：`gui-stack` 观感明显粗糙——圆角 1px 阶梯、位图字体缩放方块字，因此降为 gl-core 不可用时的兜底，`-Dnocturne.ui.backend=game` 可强制）；`gui-stack` 绑定亦已验收（`dkv fill=a text=b scissor=rendersystem poseScale=true`）） | ✅ | ✅ 已产出 | ✅ 可见可点（`backend=gl-core`；滚轮经 `MouseHandler#onScroll` 织入 `ScrollState`，界面开着时物品栏不再跟着滚；点击不再穿透挥手臂；2026-11-06 复验：`KeyboardInput#tick` 改为头捕获/尾无参后进世界不再 `VerifyError`，INSERT 可开中文面板） |
| 26.2 | ✅ **真机已实测**（修复后） | ✅ 帧钩子按设计不注册（GLFW 交换点只驱动输入轮询） | ✅ 已产出 | ✅ 可见可点（`backend=gui-extractor; input=glfw`；`GuiDrawHook` 织入成功；截图 `docs/research/fatality-26.2-fixed.png`） |
| 26.2（Vulkan） | ⏳ | 未验 | ✅ 已产出 | ⏳ 待真机（26.2 的图形 API 需在游戏设置里手动切换，本次实测的是 OpenGL 路径） |
| 26.3 | ✅ 已实测（真实 26.3 + Fabric：attach → agentmain → 引导完成，游戏稳定不崩） | ⏳ 字节码级已验证（SDL 目标；SDL 栈下按设计不注册帧钩子，绘制由 GUI 绘制钩子驱动） | ✅ 已产出 | ✅ 可见可点（`backend=gui-extractor`、`input=game`、`screen=ClickGui`；三列面板与模块名正常，点击 `FullBright` 行状态翻转；2026-10-29 原版 26.3 复验浮点字形矩阵与线性采样生效；2026-11-08 已补 `MouseHandler#turnPlayer(D)V`/`onScroll(JDD)V` 输入短路；@2d6c6a6 真机复验：`sink=true`、`grabMouse`/`turnPlayer`/`onScroll`/SDL 滚轮均 `patched=true`，GUI 开/关/重开正常，鼠标/滚轮/键盘不穿透，关闭后恢复，原生暂停菜单不再遮挡自绘 GUI，`disableScissor` 的 `InvocationTargetException` 出现 0 次） |

> **2026-12-01 26.3 NeoForge 世界覆盖层真机复验（当前构建，Java 25）**：复用本机缓存的 NeoForge
> 26.3 运行时，剥离参考客户端自己的 mod 类/资源后启动纯 NeoForge 客户端；CLI
> `--pid=… --mcVersion=26.3` attach 走 `jdk-api`，日志出现 `agent loaded`、
> `mapping table loaded: mappings-26.3.json`、`GUI overlay attached; backend=gui-extractor;
> input=game`。世界加载后二次 attach `openGui=true`，自绘界面可见（截图
> `tmp/263/nocturne-26.3-gui-inworld-20261201.png`）。启用 12 个世界覆盖层模块后日志出现
> `world overlay: drawing (427x267): 702 draw call(s) from 12 module(s)`，同帧截图
> `tmp/263/nocturne-26.3-overlays-20261201.png` 可见 Block Highlight 框、粒子，以及修复前 Hat
> 在第一人称产生的异常横线；日志
> `tmp/263/nocturne-26.3-neoforge-20261201.log`。
>
> 同次真机复现一个 26.3 专属缺陷：`Options#cameraType` 在 26.x 是 `CameraType` 枚举（不再是
> `OptionInstance`），旧 `GameBridge.perspective()` 对枚举调用 `OptionInstance#get` 失败并返回 -1，
> Hat 的 “Only Third Person” 因 `perspective()==0` 为 false，在第一人称把帽环画进镜头，表现为
> 横跨天空的线（`tmp/263/nocturne-26.3-hat-bug-20261201.png`）。已改为按枚举名读取/写回
> `cameraType`，并让 Hat 在人称未知时也跳过本地玩家；运行时探针在修复构建上打印
> `[nocturne-test] perspective=0`，`PerspectiveFallbackTest` / `HatTest` 与完整 `./gradlew build`
> 均通过。修复后的世界内 Hat 截图未重拍：测试角色在死亡界面，Wayland/XWayland 合成输入未能
> 送达 Respawn 按钮；不把该格记为视觉复验通过。
>
> **2026-12-01 26.3 区块重建修复**：26.3 已没有 `LevelRenderer#allChanged()`，旧
> `GameBridge.reloadChunks()` 必然失败并打印 `Xray falls back to ore boxes only`。现按运行期方法
> 存在性回退到 26.2+ 的 `invalidateCompiledGeometry(ClientLevel, Options, Camera, BlockColors)`；
> `tools/mapping/requirements.txt` 已补 `Minecraft#getBlockColors`、`GameRenderer#mainCamera`、
> `LevelRenderer#invalidateCompiledGeometry`，66 张表重新生成后
> `python3 tools/mapping/generate.py --check` 全部 `javap: ok`。26.3 运行时探针输出
> `[nocturne-test] reloadChunks=true`，日志不再出现上述降级；`ChunkReloadFallbackTest` 与完整
> `./gradlew build` 通过。Xray 的方块剔除钩子仍只记为“已织入”，未做 26.3 视觉截图。
>
> **2026-12-01 26.3 受伤镜头钩子**：26.1+ 的 `GameRenderer#hurtCamera()` 已移除，受伤位移在
> `bobHurt(CameraRenderState,PoseStack)`。已补该入口的 `noHurtCamera` 门控和
> `GameplayHook.noHurtCamera(Object,Object)` 形参重载；26.3 attach 日志为
> `gameplay hook already applied by retransform: ...GameRenderer.bobHurt -> noHurtCamera`，
> 不再出现 `NoSuchMethodError`。尚未做受伤状态下的截图对比。
>
> **2026-12-01 26.3 雾开关**：`No Render` 的 Fog 在 26.x 改走 `FogRenderer.fogEnabled` +
> `toggleFog()`（`GameBridge.setFogEnabled`），只在状态不同时翻转；`FogToggleTest` 覆盖重复调用
> 不闪烁，`WorldTweaksModule` 的雾设置尚未接入同一开关。未做雾开启/关闭截图对比。
>
> **2026-12-01 26.3 实体覆盖层真机验收**：26.3 的 `ClientLevel` 只剩
> `addEntity(Entity)`，`spawnFakePlayer` 旧的 `addEntity(int,Entity)` 失败；已补单参回退。
> 在创造/无敌测试角色前方 3 格生成 `TestDummy` 后，截图
> `tmp/263/nocturne-26.3-esp2d-nametags-20261201.png` 同时可见：ESP 2D 的橙色实体框与满血条、
> NameTags 的 `TestDummy ❤ 20.0`、Tracers 竖线、Hat 锥帽。近距离时名牌顶部被视口裁掉半行；
> 已把名牌起点夹进视口并加 `NameTagsLayoutTest`，修复后的世界内截图未重拍。
>
> **2026-12-01 Linux 原生 attach 通道真机验证**：用临时 JDK 21 目标 JVM 直接调用
> `PosixAttachStrategy.attach(pid, dist.jar, "mcVersion=26.3")`，目标 stdout 出现
> `agent loaded via agentmain args=[mcVersion=26.3]`、`bootstrap bridge installed: 11 entries`、
> `mapping table loaded: mappings-26.3.json`，证明 `unix-domain` 通道完成了 agent 投递与加载，
> 不是只做编译/单测。目标是空白 JVM，不是 Minecraft，因此只证明 attach 通道，不证明游戏钩子；
> macOS 仍无运行环境，未验收。
>
> **2026-12-01 Fabric 通道一致性审计**：mod 形态的 `NocturneMixinPlugin` 覆盖
> `Screen/Hud` 绘制、`MouseHandler`/`KeyboardHandler` 输入以及投影/光照/天空钩子；`attack`、
> `destroy`、`packetSend/Receive`、实体渲染等 gameplay 钩子仍只由 attach 的 Instrumentation
> 转换器安装。这是当前 Fabric mod 路径的设计边界，不把“GUI 可用”外推成“全部 gameplay 模块可用”；
> 1.21.1/26.3 Fabric 的 GUI/输入验收结论不变。

✅ 已完成 · ⏳ 进行中/待验证。此表只写实测结论，不写「应该能行」。



> **P5-D 输入穿透修复（2026-10-09，真机 26.3 通过）**：界面开着时，同一次点击/按键会**同时**打在后面的
> 原生界面上（点模块顺带按到「回到游戏」、Esc 顺带打开暂停菜单）——因为我们的界面不是 vanilla
> `Screen`，MC 的输入派发不知道我们吃掉了它。
>
> 处置：新增 **输入短路钩子**（`InputBlockTransformer` + bootstrap 层共享标志 `InputBlock`），
> 界面开着时让游戏侧这些入口直接返回：
> `KeyboardHandler#keyPress`、`KeyMapping#setAll/set/click`（移动、攻击、使用、单次动作）、
> `ContainerEventHandler#mouseClicked`（屏幕的点击派发）。
> - **不屏蔽** `MouseHandler#onButton`：它同时负责记录 `activeButton`/`isLeftPressed`，而我们的鼠标按钮
>   正是从那里读的（`MouseButtonInfo` 里没有按下/抬起信息，那是单独的 int 形参），屏蔽它等于把自己的
>   点击也砍掉。屏蔽屏幕的点击入口效果相同且不碰自身输入。
> - 短路时布尔入口返回 `true`（"已处理"）：返回 `false` 会被调用方当成没处理，走到"点外面关界面"那类分支。
> - 真机证据：世界里开着我们的界面按 Esc → 界面关闭、**不出现暂停菜单**；日志
>   `input block registered on ...`（5 处）+ 单元测试把补丁后的类**真正定义并调用**（插入的是分支，
>   栈帧写错就是 VerifyError，只断言字节码没有意义）。

> **P5-C 输入修正（2026-10-09，真机 26.3 通过）**：P4-C 记的"可点"不成立——点击一直落空，因为**鼠标状态取错了源**：
> - `SDL_GetMouseState` 只在"有鼠标焦点的窗口"上给坐标，没焦点时静默返回 `0,0`、掩码 `0`（不报错）；
>   同一环境里 `SDL_GetGlobalMouseState` 也恒为 `0,0`（`SDL_GetKeyboardState` 却是有效缓冲，说明 SDL 实例是活的）。
>   游戏自己收到的事件坐标是真实的：`MouseHandler.xpos()=484,279`。
> - `MouseHandler.isLeftPressed()` 只在"没有 screen、也没有 overlay"时更新（26.3 `onButton` 字节码），
>   主菜单/聊天/背包打开时恒为 false——不能当按钮来源。
>
> 处置：新增输入源 **`GameInput`**（只在 SDL 世代接管，GLFW/LWJGL2 那条轮询路保持不动）。
> 位置取 `MouseHandler.xpos/ypos`，按 `界面逻辑尺寸 / Window.getWidth()` 换算；按钮取
> `MouseHandler.activeButton`（按下时无条件记录）→ `MouseButtonInfo.button()`（1=左 2=中 3=右）；
> 键走 `InputConstants.isKeyDown(scancode)`；指针抓取仍走 `MouseHandler.releaseMouse/grabMouse`。
> - 真机证据：`input=game`；按住左键时 `activeButton=MouseButtonInfo button=1`；
>   `overlay first click: mouse=242,140 left=true ... surface=427x240`（484 × 427/854 = 242）；
>   点击 `FullBright` / `Watermark` 状态翻转（面板区像素差 0.5M–1.2M，全屏 27M，含世界亮度变化）。
> - 顺带修掉：`ExtractorRenderer` 帧间把绘制区尺寸清零，输入侧换算因此读到 0；现在保留最近一次有效值。
> - 滚轮：SDL 世代已落地（见下方 P5-D）；L2/GLFW 世代仍待真人验收。

> **P5-D SDL 滚轮落地（2026-10-10，真机 26.3 验证）**：此前 `GameInput` 在 SDL 世代给不出滚轮
> （SDL 没有轮询接口），界面能开能点但滚不动。
>
> - 落点：`ScrollHook`（agent，织入 `SDLEventHandler#handleMouseWheelEvent`——游戏的事件分发用
>   `lookupswitch` 按类型分流，滚轮**不会**走到 `Window.handleEvent`，那是 `default` 分支）
>   → `ScrollState`（bootstrap 层中转）→ `GameInput.scrollDelta()` 每帧取走；同时短路
>   `MouseHandler#onScroll`，否则界面开着时滚轮会顺带切快捷栏。
> - **2026-11-01 滚轮修复**：26.3 的 Knot 给 `ScrollHook` 再加载一份 `ScrollState`，与叠加层的
>   bootstrap 份静态字段分裂（hook class id 1820305762 / UI id 972588132）。现在 `ScrollState`
>   只做 API 转发，真正状态放在只在 bootstrap 存在的 `KeySink`；真机日志变为
>   `scroll wheel event seen: y=...` → `scroll delta consumed: ...`，面板实际滚动。
> - **2026-11-01 性能修复**：26.3 开 NameTags 从 100+ 掉到 11 帧。JFR 采样显示热点不是文字绘制，而是
>   `GameBridge.inferParameters` 每个实体、每一帧重新扫描继承链方法表（`collectMethods`/`signature`
>   占满 Render thread）。NameTags 同时做了一遍 `onRender` 计数和一遍绘制；现在去掉重复扫描、
>   按类缓存方法表，并把 LivingEntity 解析与玩家坐标缓存/复用。同场景真机回到 101 帧。
> - **2026-11-01 D2/DrawPlan**：`PlannedBackend` 重新接入 extractor；文本/渐变/玩家模型前先 flush 几何，
>   防止底色盖字。26.3 真机 GUI 正常。1.20.1 修正 HUD 映射（vanilla `eow`）与描述符
>   `eow.render(Leox;F)V`；`attackPost` 的 chop 帧末尾注入改为安全跳过，世界不再 VerifyError。
>   1.20.1 的 GUI 可见性仍缺一次真人键盘验收（合成键盘到不了 GLFW）。
> - 原生 Screen（暂停菜单/主菜单/聊天）出现时停止绘制自绘 GUI 与世界覆盖层；NameTags 不再盖住
>   “回到游戏”菜单。
> - 真机证据：`callback hook woven: ...SDLEventHandler.handleMouseWheelEvent`；把一个真实 `SDL_Event`
>   结构喂进钩子后 `scroll wheel event seen: y=4.0` → `scroll delta consumed: 4.0` → 面板整体平移
>   （前后截图对比）。
> - 合成鼠标输入在这台机器上进不了 SDL 队列（独立 SDL3 探针实测：`SendInput` 与
>   `PostMessage(WM_MOUSEWHEEL)` 都收不到滚轮），因此"物理滚轮"一项留给真人按一下确认。
> - 顺带：`CallbackHookTransformer` 现在打印"织入成功 / 目标未命中"——此前目标对不上时静默返回，
>   钩子失效无从发现。


> **P4-F 固定管线代崩溃 / 字号 / 中文（2026-10-18，真机 1.12.2 通过）**
>
> **① 注入后 15–60 秒崩溃（1.8.9 + 1.12.2）**：三次崩溃栈完全一致，落在 MC 自己的
> `EntityRenderer.updateCameraAndRender`，解引用的是 `Minecraft.player`（`LocalPlayer` stub 为
> `bew`/`bud`，经本项目映射表确认）。根因是 `ForeignScreenGuard.applyLegacyFocusFlag`：
> 它每帧按 `!guiOpen` 写 `Minecraft.inGameHasFocus`，**主菜单也照写 → 把游戏置成"在游戏中"**，
> 而主菜单里 `player` 是 null。修法：只在「界面打开 **且** 在世界里」时压制，并且先记下游戏
> 原值、关闭时恢复到原值（主菜单原本是 false，绝不能被写成 true）。
> A/B：修前两次运行均在 15–60 s 内崩；修后同一流程持续存活、无新崩溃报告。
> 对照实验另证：注入但不安装叠加层（钩子照旧）时也稳定 → 崩溃由叠加层触发，钩子无关。
>
> **② 字号太小**：`GlRenderer` 自动缩放用 `round(min(w,h)/320)`，854×480 的窗口被算成 2 倍
> （逻辑 427×240），设计缩放掉到 0.41、字约 4px。改为 `floor(min(w,h)/540)`（540 = 设计稿高度）、
> 下限 1 倍：同窗口逻辑 854×480、设计缩放 0.86（字约 8.4px）。手动 `=` / `-` 仍然可调。
>
> **③ 中文化**：新增 `fatality/FaStrings`（英文→中文对照，只作用于**显示层**；模块名/参数名
> 仍是英文键，不动注册表/搜索/持久化契约）。翻译挂在 `FaDraw` 的三个对齐变体（先翻译再量宽，
> 保证右对齐/居中不偏）与 `BackendFaDraw.text`；搜索框输入中文会先映射回英文名再匹配。
> 正文/标签字体本来就是 MiSans（含中文），无需额外字体回退。
>
> **④ 审计带来的附加修复**：`ModernGlApi` 混合因子查询常量 0x0C30–0x0C33 → 0x80C9/0x80C8/0x80CB/0x80CA
> （核心 profile 下旧值是 GL_INVALID_ENUM，还原会用到垃圾因子）；`NocturneRuntime.onFrame` 给
> `driveModules()` 加兜底（帧钩子里的异常会直接逃进 `Display.update` 打崩游戏）；
> `GlRenderer.deleteTexture` 补 `id<=0` 契约；`GuiOverlay.dispatchKeys` 补派发
> Backspace/Enter/Delete/Tab/方向键（此前文本框能输入、能粘贴，但删不掉也提交不了）。

> **P4-E `gl-core` 纹理上传崩溃修复（2026-10-18，真机 1.21.11 通过，含 A/B 因果与算式证明）**：
> 新界面第一次在真实 `gl-core`（1.21.11 + Fabric 0.19.5 + LWJGL 3.3.3 + NVIDIA 610.74）上跑，
> 首个纹理上传就把 JVM 打崩：`EXCEPTION_ACCESS_VIOLATION`，problematic frame `nvoglv64.dll`，
> Java 栈帧落在 `ModernRenderer.createWhiteTexture()` → `ModernGlApi.uploadTexture()` →
> `GL11C.nglTexImage2D`。
> - **实测状态**（在 `uploadTexture` 里插一次性 `glGetIntegerv` 探针读到）：游戏上传完图集**没有还原**
>   `GL_UNPACK_SKIP_ROWS=864`、`GL_UNPACK_ROW_LENGTH=1152`、`GL_UNPACK_SKIP_PIXELS=288`。
> - **算式**：GL 的像素源地址 = `base + ((SKIP_ROWS*ROW_LENGTH)+SKIP_PIXELS)*bpp`
>   = `base + 3,982,464`，而白纹理缓冲只有 4 字节 → 驱动读未映射内存。
> - **证明**（独立 GL 上下文探针，`docs/research/probes/TexUploadProbe.java`）：把红像素放在该偏移处，
>   以相同解包状态上传 1×1 后读回 `0xFF0000FF` → 偏移确实生效；而 `ROW_LENGTH=4096` 单独一项、
>   绑定 PBO 一项都不崩（PBO 项返回 `GL_INVALID_OPERATION`）——必要条件是 `SKIP_ROWS` 非 0。
> - **A/B**：去掉修复重跑 → 崩（复现 1 次）；加回修复 → 不崩（连续 3 次）。
> - **修复**：上传前把 `GL_UNPACK_ROW_LENGTH/SKIP_ROWS/SKIP_PIXELS` 归零，`gl-core` 与 `gl-fixed`
>   两条路径都改（固定管线走同一套驱动，旧界面没有纹理上传所以从未暴露）。
> - 证据：`docs/research/glcore-texture-upload-crash.md`、崩溃日志 `1.21.11-glcore-crash{,-hs_err}.log`、
>   正常运行截图 `fatality-1.21.11-glcore.png`。
> **P4-D 26.2 提取器修复（2026-10-18，真机 26.2 通过）**：此前 26.2 注入时 因为 `OverlayBootstrap.selectBackend()` 只在 `isSdlStack()`（`SDLVideo` 类存在）时选
> `gui-extractor`，但 26.2 运行的是 GLFW（无 SDL）→ 被误判为 `gl-core` → 帧回调里 `glCreateShader` 在无当前 GL 上下文情况下直接 `FATAL ERROR` / JVM abort（实测：进程 24996 直接挂掉，`FATAL ERROR` 写入日志）。修法两处：① 判定条件改为 `resolveLoaded(EXTRACTOR_CLASS)!=null`（只要 `GuiGraphicsExtractor` 在，任何 26.x 都走 extractor）；② `ExtractorRenderer.supportsTextures()` 报**能力**（`textureSupport`），不再依赖 `frame!=null`，并在 `uploadTexture()` 里加 `frame==null` 自保（帧外拒绝执行），这样 26.2 的帧回调（`glfwSwapBuffers` 里）不再触发 GL 调用，绘制只在 `GuiDrawHook` 提交的真实绘制上下文里发生。截图已存 `docs/research/fatality-26.2-fixed.png`。

> **P4-C 正式实现（2026-10-07，真机 26.3 通过）**：叠加层在 SDL 栈上可用了。
>
> - **绘制后端** `ExtractorRenderer`：把 `Renderer` 原语翻译成 `GuiGraphicsExtractor` 调用——
>   `fill` 收左上/右下两个角、`outline` 收左上 + 宽高、`enableScissor`/`disableScissor` 做裁剪、
>   `text(Font, String, x, y, argb)` 画字；圆角没有原语，用逐行内缩近似。坐标就是游戏的 GUI 缩放坐标
>   （`guiWidth()` = `Window.getGuiScaledWidth()`），所以布局与鼠标换算都不需要额外处理缩放。
> - **两个绘制入口都要织**：`Hud.extractRenderState`（游戏内）与
>   `Screen.extractRenderStateWithTooltipAndSubtitles`（主菜单/任意界面，`final`）。只织 HUD 那条的话
>   主菜单根本不调用它，界面永远画不出来（实测：注入后钩子一行日志都没有）；两条都织时，有界面就让
>   HUD 那条让位——界面在 HUD 之后提取、在上层，画在 HUD 层的内容会被盖住。
> - **坑（值得记住）**：注入到游戏方法里的那条调用由游戏的隔离类加载器解析，`GuiDrawHook` 因此存在
>   两份，静态字段互不可见。早先它直接调 `OverlayBootstrap.setDrawContext`，写进的是空副本，现象是
>   "界面已打开但一个像素都不画"（日志里只有 `overlay opened but renderer not ready`）。修法与帧分发
>   同路：把绘制上下文汇放到 **bootstrap 层**的 `FrameDispatcher`，由 `NocturneRuntime` 转发。
> - **真机证据**：注入后 `backend=gui-extractor; input=sdl`，随后
>   `extractor backend first frame: 427x240, font=Font`；三列面板（MOVEMENT / RENDER / PLAYER）与模块名
>   正常显示，点击 `FullBright` 行状态翻转（前后截图对比）。
> - **仍未做**：HUD 常显（旧 UI 库连同 HUD 一起删除，当前没有 HUD）；`ForeignScreenGuard` 依赖的
>   `Minecraft.inGameHasFocus` 在 26.3 不存在（该守卫在 26.x 上不生效，待换等价判据）；滚轮见 P5-D。

> **P4-C spike 结论（2026-10-06，真机 26.3 通过）**：SDL 栈下**游戏自己的绘制 API 可用**——
> `Screen.extractRenderState(GuiGraphicsExtractor,int,int,float)` 每帧调用（主菜单/世界内都调），
> 在其内调 `extractor.fill(10,10,140,50,0x80FF0000)` 成功在屏幕左上角画出红色半透明矩形，
> 游戏不崩、HUD/世界正常渲染（截图见证）。LWJGL GL 绑定依然全进程不可用（三处时机 native abort），
> 所以路线定为**改用游戏自身的绘制 API**（`fill`/`fillGradient`/`drawString` 走 RenderPearl 管线），
> 「经 SDL 自行 make current 后交 Skia」不再考虑。spike 代码已从生产代码移除（只留结论）。

> **1.8.9 真机结论**：官方 1.8.9（Mojang 直链）+ LWJGL2 上端到端可用——注入、帧钩子、叠加层装载、
> 右 Shift 唤出、四个分类面板与模块名显示全部正常（`backend=gl-fixed; input=lwjgl2; toggle key=54;
> mapping=obfuscated 1.8.9 (60 classes)`；`screen=ClickGui`）。Skija 在非 Java 8 运行时不可用
> （`sun.misc.Cleaner`），按设计回落到固定管线后端。
> 固定管线路径上有三处必须对齐游戏的状态管理，均已修好：① 绘制尺寸必须在 `beginFrame()` 之后同步
> （否则按 0 尺寸布局）；② GL 状态位必须用 `glPushAttrib`/`glPopAttrib` 原样归还（否则游戏
> `GlStateManager` 的布尔缓存与实际状态失配，主菜单背景会退化成无纹理纯色）；③ 绘制文字前要补一次
> `glEnable(GL_TEXTURE_2D)`（同样的缓存失配会让字形采不到字体图集，退化成色块）。

> **1.16.5（代际 B）现状（2026-10-06 真机已关闭）**：注入、帧钩子、输入层与叠加层装载全部正常，
> `backend=gl-core; input=glfw`，右 Shift 开 GUI 后 NOCTURNE 面板可见（当时为旧界面）、
> 字号正常（Skija 不分代，gl-core 画不出的问题被绕过）。`ModernGlApi.getInteger` 的余量校验
> （`flip()` 后查 `remaining()`）已修，不再有每帧 `BufferUnderflowException`。
> **注（后续订正）**：其后 Skija 路径因"直写外部帧缓冲会盖黑游戏"（1.8.9 与 1.16.5 真机实锤）
> 被从 `selectBackend` 移除。**这一行记录的是 Skija 启用当时的状态，未按当前代码在 1.16.5 上重新实测**。
> **2026-11-02 再订正**：1.13+ 不再一律走 `gl-core` —— 1.16–1.19 已改为 `gui-stack`
> （`GuiComponent.fill/drawString` + 游戏 `PoseStack`），只有 1.13–1.15 回落 `gl-core`；见 §3 与 §4。

> **「注入」列指什么**：目前唯一跑通的是 LWJGL2 实验靶（`tmp/lab189/Fake189v5`：真实 Java 8 +
> 真实 LWJGL2 + 真实 OpenGL 4.6，320×240 空白窗口，120 帧 `Display.update()`），**靶内没有 Minecraft**。
> 它证明的是 attach → `agentmain` → 帧钩子 → 叠加层这条链路在 Java 8 栈上成立；**不证明**任何
> Minecraft 相关行为（FontRenderer / `Gui.drawRect` / Options / player / world / 界面可见性）。

---

## 附：Fatality ClickGUI 移植（代码已落地；1.8.9 / 1.16.5 / 1.21.1 / 1.21.11 / 26.3 已真机验收，其余待验）

把界面从「Skija 直绘 + 移植自 Setsuna 的控件」换成「自绘 Fatality 风格 ClickGUI」，并**删除整个旧 UI 库**。
代码与离屏验证已完成，**真机矩阵部分重跑**——下面这张表里 ⏳ 的格子才是待验清单（每格要求：注入成功 →
`[nocturne] ... backend=<name>` 日志行 + 一张截图）。

| 版本 | loader | 期望后端 | 状态 |
|---|---|---|---|
| 1.8.9 | 原版 / Forge | `gl-fixed` | ✅ **已实测 2026-11-08 @2d6c6a6**（`backend=gl-fixed; input=lwjgl2`，`overlay active; screen=FaClickGui`；开/关/重开正常，鼠标/滚轮/键盘不穿透，Esc 关闭不弹暂停菜单） |
| 1.12.2 | Forge | `gl-fixed` | ⏳ 待真机 |
| 1.16.5 | Forge | `gl-core`（1.13–1.19；`gui-stack` 仅兜底） | ✅ 真机已验收 2026-11-03（gl-core 渲染；`gui-stack` 绑定亦验证 `scissor=rendersystem poseScale=true`） |
| 1.20.1 | Forge / Fabric | `gui-graphics`（1.20–1.21） | ⏳ 待真机（旧记录为 `gl-core`） |
| 1.21.1 | Fabric mod | `gui-extractor` | ✅ **已实测**（Mixin 绘制/输入钩子织入；修复 `NativeImage` 原图写入、独立 UV 区域的 11 参 `blit`、2× 栅格密度与 alpha 混合后，文字和柔和阴影正常；滚轮走 `ScrollState`，日志确认 `view.scroll` 从 34 连续变化到 404 且物品栏不滚动。隔离实例诊断构建验证 Esc 关闭自绘 GUI、原生暂停菜单返回游戏及右 Shift 重开；原生 Screen 与自绘 GUI 同时打开时鼠标拦截为 `false`，暂停菜单上重开自绘 GUI 后，Back to Game 已实机点击返回，原生输入未被拦截；返回按压在松开前不再穿透到自绘 GUI，后续新点击正常；左 Shift（GLFW 340）不再误触发右 Shift（GLFW 344）快捷键。颜色选择器二维渐变已复验无横条；Fabric HUD 改为 Gui.render 捕获 + GameRenderer 深度清理后绘制，准星与快捷栏不再覆盖 GUI，颜色弹窗和滚轮均已复验） |
| 1.21.8 | Fabric / NeoForge | `gui-graphics`（1.20–1.21） | ⏳ 待真机（旧记录为 `gl-core`） |
| 1.21.11 | Fabric | `gui-graphics`（旧实测 `gl-core`） | ✅ **已实测（旧路径）**；新 sink **待复验**（Fabric 0.19.5 + LWJGL 3.3.3 + NVIDIA 610.74：注入 → `backend=gl-core; input=glfw` → `overlay active; screen=FaClickGui`，新界面三列渲染正常、颜色 chip/滑条/图集文字都在；截图 `docs/research/fatality-1.21.11-glcore.png`。**首轮注入直接 `nvoglv64` ACCESS_VIOLATION 崩 JVM**，根因与修复见下方 P4-E） |
| 26.1 | Fabric / NeoForge | `gui-extractor` | ⏳ 待真机 |
| 26.2 | Fabric / NeoForge | `gui-extractor` | ⏳ 待真机（OpenGL 与 Vulkan 各一次） |
| 26.3 | Fabric / NeoForge | `gui-extractor` | ✅ **已实测 2026-11-08 @2d6c6a6**（`backend=gui-extractor; input=game`，`sink=true`、输入钩子 `patched=true`，原生暂停菜单不遮挡；绘制走游戏 extractor，OpenGL 已移除只剩 Vulkan，帧钩子按设计不注册） |

**已完成的验证**（可复现，证据在仓库内）：

- `ui` 模块 65 项单测全绿（`gradle :ui:test`）：`GlApi`/`ModernGlApi`/`ExtractorRenderer` 绑定、
  纹理上传的格式与字节序（`TextureUploadTest`）、字形图集复用与失效（`FontRasterizerTest`）、
  `Value` → 控件映射与搜索收窄（`FaGroupMappingTest`）、窗口尺寸/列数/瀑布流不越界（`FaLayoutTest`）。
- 离屏光栅截图：`docs/research/fatality-ui-1.png`（默认界面）、`fatality-ui-2-popup.png`（下拉浮层），
  生成器 `docs/research/LabFatalityGui.java`（用真实 `FaClickGui` + 一个 Java2D 版 `Renderer`）。
- 26.x 自定义纹理支路的签名逐条核对（用 JDK 25 的 `javap` 对 26.1.2 / 26.2 / 26.3 的客户端 jar）：
  `GuiGraphicsExtractor.blit(RenderPipeline, Identifier, int x, int y, float u, float v, int w, int h,
  int uWidth, int vHeight, int texW, int texH, int color)`、`DynamicTexture(String,int,int,boolean)`、
  `TextureManager.register/release`、`Identifier.fromNamespaceAndPath`、`NativeImage.getPointer/setPixel`、
  `MemoryUtil.memByteBuffer`、`RenderPipelines.GUI_TEXTURED`。**注意 26.3 把 RenderPipeline 的包名**
  从 `com.mojang.blaze3d.pipeline` 改成了 `com.mojang.renderpearl.api.pipeline`——按签名形状而非类型名绑定，
  才能三个版本共用一份代码。

**未实现且已降级的部分**：

| 项 | 现状 | 缺什么 |
|---|---|---|
| 3D 玩家预览（Render 分类 Player 卡片） | 已接游戏原生库存人物入口：1.8.9–1.14.4 固定管线 6 参、1.15–1.19.3 PoseStack 7 参、1.20–26.3 GuiGraphics 7/10 参；旋转字段在 `finally` 中恢复。仅声明实现覆盖，未逐版本真机验收 | 不需要自建 `EntityRenderDispatcher` 或 FBO；`INVENTORY_SCREEN` 的方法与玩家朝向字段已进映射表。SDL 仍只走游戏绘制队列 |
| 原版槽位选择器、按键绑定行、子设置展开、文本/区间/多选设置行 | 已移植并完成离屏验收 | 对应 `TextValue / BoundsNumberValue / SlotValue / KeyValue / GroupValue / MultiBoolValue` 与实际 Fatality 控件已落地；每个模块基类自带 `Bind` 行，捕获完整 AWT VK 表（字母/F 键/Insert 等），热键由 `ModuleKeybinds` 统一分发 |
| 物品图标（预览卡的装备行） | 未移植 | 物品渲染通路仍未实现，与设置值/GUI 可见性无关 |
| HUD / HUD 编辑器 | 已随旧 UI 库删除 | 用户确认删除；需要时按新绘制层重写 |
