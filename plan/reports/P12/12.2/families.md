# P12.2 适配族（部分锁定；尚未 PASS）

依据：四个已有锚点宿主与新增 26.4 实测的实际 API/JDK 差异，以及 P12.1 矩阵。未按版本号主观切段；新版本必须先验证再归族，尚不能把族内其余版本当作通过。

## 锚点复核

| 锚点 | 宿主入口与渲染能力 | JDK | 映射/键盘 | 已有证据 |
|---|---|---|---|---|
| 1.8.9 Forge | `RenderWorldLastEvent`、固定管线 GL、`HudOverlay`/`WorldOverlay`；反射字段/方法名 | 8 | MCP/SRG 字段名；LWJGL2 `Keyboard` | P00/P02/P04/P09/P10 |
| 1.16.5 Fabric | `HudRenderCallback`；`MatrixStack`/`class_332`/`class_1159` 投影；反射 FOV | 8 | Yarn 1.16.5 intermediary (`class_*`)；GLFW | P03/P04 |
| 1.17 Fabric | 复用 1.18.1 Host；`HudRenderCallback(MatrixStack, float)`、单参数 `getBasicProjectionMatrix(double)` 返回 `class_1159` | 16 | Yarn 1.17+build.13 intermediary (`class_*`)；GLFW | [1.17-p00.log](1.17-p00.log) |
| 1.17.1 Fabric | 复用 1.18.1 Host；`HudRenderCallback(MatrixStack, float)`、单参数 `getBasicProjectionMatrix(double)` 返回 `class_1159` | 16 | Yarn 1.17.1+build.65 intermediary (`class_*`)；GLFW | [1.17.1-p00.log](1.17.1-p00.log) |
| 1.18.1 Fabric | `HudRenderCallback(MatrixStack, float)` 同 1.16.5；`GameRenderer.getBasicProjectionMatrix(double)` 单参数，返回 `class_1159` | 17 | Yarn 1.18.1+build.22 intermediary (`class_*`)；GLFW | [1.18.1-p00.log](1.18.1-p00.log) |
| 1.18.2 Fabric | 复用 1.18.1 Host；`HudRenderCallback(MatrixStack, float)`、单参数投影 API 相同 | 17 | Yarn 1.18.2+build.4 intermediary (`class_*`)；GLFW | [1.18.2-p00.log](1.18.2-p00.log) |
| 1.19 Fabric | 复用 1.18.1 Host；`HudRenderCallback(MatrixStack, float)`、单参数 `getBasicProjectionMatrix(double)` 与相机绘制 API 相同 | 17 | Yarn 1.19+build.4 intermediary (`class_*`)；GLFW | [1.19-p00.log](1.19-p00.log) |
| 1.19.1 Fabric | 复用 1.19.2 Host；投影 `class_1159` 与聊天入口 `method_44099(String)` 相同 | 17 | Yarn 1.19.1+build.6 intermediary (`class_*`)；GLFW | [1.19.1-p00.log](1.19.1-p00.log) |
| 1.19.2 Fabric | 投影同族 G（`class_1159`），但玩家聊天入口改为 `method_44099(String)`；需独立 Host | 17 | Yarn 1.19.2+build.28 intermediary (`class_*`)；GLFW | [1.19.2-p00.log](1.19.2-p00.log) |
| 1.19.3 Fabric | 复用 1.19.4 Host；`HudRenderCallback(MatrixStack, float)`、`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 17 | Yarn 1.19.3+build.5 intermediary (`class_*`)；GLFW | [1.19.3-p00.log](1.19.3-p00.log) |
| 1.19.4 Fabric | `HudRenderCallback(MatrixStack, float)`；`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f`、相机返回 `Quaternionf` | 17 | Yarn 1.19.4+build.2 intermediary (`class_*`)；GLFW | [1.19.4-p00.log](1.19.4-p00.log) |
| 1.21.11 Fabric | `HudElementRegistry.addLast`；`DrawContext` (`class_332`)、相机投影 API；FOV 私有访问器 | 21 | Yarn 1.21.11+build.6 intermediary (`class_*`)；GLFW | P00/P02/P04 |
| 1.20.6 Fabric | `HudRenderCallback` 回调为 `(DrawContext, float)`；尚无 `HudElementRegistry`；`GameRenderer.getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 21 | Yarn 1.20.6+build.3 intermediary (`class_*`)；GLFW | [1.20.6-p00.log](1.20.6-p00.log) |
| 1.21 Fabric | 复用 1.21.1 Host；`HudRenderCallback(DrawContext, RenderTickCounter)`、相机四元数含朝向翻转 | 21 | Yarn 1.21+build.9 intermediary (`class_*`)；GLFW | [1.21-p00.log](1.21-p00.log) |
| 1.21.1 Fabric | `HudRenderCallback(DrawContext, RenderTickCounter)`；相机四元数含朝向翻转；投影只乘逆旋转 | 21 | Yarn 1.21.1+build.3 intermediary (`class_*`)；GLFW | [1.21.1-p00.log](1.21.1-p00.log) |
| 1.21.2 Fabric | `getFov` 返回 `float`、`getBasicProjectionMatrix(float)`；需独立 Host；准备器去重官方 ASM 9.3 与 Fabric 9.10.1 | 21 | Yarn 1.21.2+build.1 intermediary (`class_*`)；GLFW | [1.21.2-p00.log](1.21.2-p00.log) |
| 1.21.3 Fabric | 复用 1.21.2 Host；`getFov`/投影参数为 `float` | 21 | Yarn 1.21.3+build.2 intermediary (`class_*`)；GLFW | [1.21.3-p00.log](1.21.3-p00.log) |
| 1.21.4 Fabric | 复用 1.21.2 Host；`getFov`/投影参数为 `float`，`getMatrices()` 仍为 `class_4587` | 21 | Yarn 1.21.4+build.8 intermediary (`class_*`)；GLFW | [1.21.4-p00.log](1.21.4-p00.log) |
| 1.21.5 Fabric | 复用 1.21.2 Host；`getTickProgress` 改名但 intermediary `method_60637` 不变 | 21 | Yarn 1.21.5+build.1 intermediary (`class_*`)；GLFW | [1.21.5-p00.log](1.21.5-p00.log) |
| 1.21.6 Fabric | `DrawContext.getMatrices()` 返回 JOML `Matrix3x2fStack`；文本矩阵改用 `pushMatrix/translate/scale/popMatrix`；需独立 Host | 21 | Yarn 1.21.6+build.1 intermediary (`class_*`)；GLFW | [1.21.6-p00.log](1.21.6-p00.log) |
| 1.21.7 Fabric | 复用 1.21.6 Host；`getMatrices()` 返回 `Matrix3x2fStack` | 21 | Yarn 1.21.7+build.8 intermediary (`class_*`)；GLFW | [1.21.7-p00.log](1.21.7-p00.log) |
| 1.21.8 Fabric | 复用 1.21.6 Host；`getMatrices()` 返回 `Matrix3x2fStack` | 21 | Yarn 1.21.8+build.1 intermediary (`class_*`)；GLFW | [1.21.8-p00.log](1.21.8-p00.log) |
| 1.21.9 Fabric | 复用 1.21.6 Host；仍保留 `HudRenderCallback(DrawContext, RenderTickCounter)` | 21 | Yarn 1.21.9+build.1 intermediary (`class_*`)；GLFW | [1.21.9-p00.log](1.21.9-p00.log) |
| 1.21.10 Fabric | 复用 1.21.6 Host；仍保留 `HudRenderCallback(DrawContext, RenderTickCounter)` | 21 | Yarn 1.21.10+build.3 intermediary (`class_*`)；GLFW | [1.21.10-p00.log](1.21.10-p00.log) |
| 1.20 Fabric | 复用 1.20.6 Host；`HudRenderCallback(DrawContext, float)`、`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 17 | Yarn 1.20+build.1 intermediary (`class_*`)；GLFW | [1.20-p00.log](1.20-p00.log) |
| 1.20.1 Fabric | 复用 1.20.6 Host；`HudRenderCallback(DrawContext, float)`、`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 17 | Yarn 1.20.1+build.10 intermediary (`class_*`)；GLFW | [1.20.1-p00.log](1.20.1-p00.log) |
| 1.20.2 Fabric | 复用 1.20.6 Host；`HudRenderCallback(DrawContext, float)`、`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 17 | Yarn 1.20.2+build.4 intermediary (`class_*`)；GLFW | [1.20.2-p00.log](1.20.2-p00.log) |
| 1.20.3 Fabric | 复用 1.20.6 Host；`HudRenderCallback(DrawContext, float)`、`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 17 | Yarn 1.20.3+build.1 intermediary (`class_*`)；GLFW | [1.20.3-p00.log](1.20.3-p00.log) |
| 1.20.4 Fabric | 复用 1.20.6 Host；`HudRenderCallback(DrawContext, float)`、`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 17 | Yarn 1.20.4+build.3 intermediary (`class_*`)；GLFW | [1.20.4-p00.log](1.20.4-p00.log) |
| 1.20.5 Fabric | 复用 1.20.6 Host；`HudRenderCallback(DrawContext, float)`、`getBasicProjectionMatrix(double)` 返回 JOML `Matrix4f` | 21 | Yarn 1.20.5+build.1 intermediary (`class_*`)；GLFW | [1.20.5-p00.log](1.20.5-p00.log) |
| 26.3 Fabric | `HudElementRegistry.addLast`；`GuiGraphicsExtractor`、`Camera`/`Minecraft` 直接类名 | 25 | 直接/Mojang 风格类名；LWJGL SDL 键盘 | P00/P02/P04 |
| 26.4 Fabric | `HudElementRegistry.addLast`；`HudElement.extractRenderState(GuiGraphicsExtractor)`；时间取 `Minecraft.getDeltaTracker()`；其余绘制/投影同上 | 25 | 直接类名；SDL 键盘 | [26.4-p00.log](26.4-p00.log) |

## 能力族（实际差异）

- **族 A（legacy Forge/固定管线）**：代表 1.8.9 Forge。差异：Forge 事件总线、MCP/SRG 反射、固定管线 GL、Java 8；当前仅 1.8.9 适配器。
- **族 B（legacy Fabric/Yarn + HudRenderCallback）**：代表 1.16.5 Fabric。差异：Fabric `HudRenderCallback`、`MatrixStack` 绘制、intermediary `class_*`、Java 8；已验证 1.16.5 全套 P00/P04 与 P03。
- **族 C（现代 Fabric/Yarn + HudElementRegistry）**：代表 1.21.11 Fabric。差异：`HudElementRegistry`、`DrawContext` 绘制、Yarn intermediary、Java 21；已验证 P00/P02/P04。
- **族 D（26.x Fabric/直接类名 + SDL）**：代表 26.3 Fabric。差异：直接类名 API、`GuiGraphicsExtractor`、SDL 键盘、Java 25；已验证 P00/P02/P04 探针，但 P09/P10 世界/编辑器尚未接入。
- **族 E（26.4 Fabric/直接类名 + `extractRenderState`）**：代表 26.4 Fabric。差异：`HudElement` 从 `(context, tick)` 变为 `extractRenderState(GuiGraphicsExtractor)`，时间从 `Minecraft.getDeltaTracker()` 获取；新增 `probe/fabric/26.4/Host.java`。已真机运行升级后的测试世界并通过 P00 短测（4926 帧、1975 运动可见帧、P95 0.933 px、遮挡误报 0、相机错帧 0），见 [26.4-p00.log](26.4-p00.log)。仅锁定 26.4 本身，其他 26.x 版本尚未验证。
- **族 F（1.20–1.20.6 Fabric/Yarn + `HudRenderCallback`/`DrawContext`）**：代表 1.20.6 Fabric。差异：回调签名是 `(class_332, float)`，尚无 `HudElementRegistry`；投影改为 `getBasicProjectionMatrix(double)` + JOML，intermediary 类名与 1.16.5 不同；新增 `probe/fabric/1.20.6/Host.java`。全组 1.20–1.20.6 均已逐个真机通过 P00 短测：1.20（2084 运动可见帧、P95 0.931 px）、1.20.1（2113、0.933 px）、1.20.2（2032、0.944 px）、1.20.3（2188、0.942 px）、1.20.4（2279、0.944 px）、1.20.5（2133、0.933 px）、1.20.6（1988、0.943 px）；遮挡误报与相机错帧均为 0，各版本见 `[版本]-p00.log`。除 1.20.6 外均通过 `probe/fabric/[版本]/adapter` 登记复用同一 Host（未复制实现）。因带宽限制跳过音频、非 `en_us` 语言、`realms/` 与 `icons/` 可选资源，需在 P12.3 全项验收前补齐。
- **族 G（1.17/1.17.1/1.18.1/1.18.2/1.19 Fabric/Yarn + `MatrixStack` `HudRenderCallback` + 单参数投影）**：代表 1.18.1 Fabric。差异：回调仍为 `(MatrixStack, float)`，但 `GameRenderer.getBasicProjectionMatrix(double)` 改为单参数且使用 `class_1158/1159/1162` 投影链；Java 16/17。新增 `probe/fabric/1.18.1/Host.java`。1.17 通过 `probe/fabric/1.17/adapter` 复用同一 Host，使用临时 Azul JRE 16 与 `PROBE_JAVA` 真机通过 P00 短测（4694 帧、2007 运动可见帧、P95 0.944 px），见 [1.17-p00.log](1.17-p00.log)。1.17.1 通过 `probe/fabric/1.17.1/adapter` 复用同一 Host，使用临时 Azul JRE 16 与 `PROBE_JAVA` 真机通过 P00 短测（6124 帧、2075 运动可见帧、P95 0.933 px），见 [1.17.1-p00.log](1.17.1-p00.log)。1.18.1 已真机通过 P00 短测（5155 帧、2070 运动可见帧、P95 0.939 px），见 [1.18.1-p00.log](1.18.1-p00.log)。1.18.2 通过 `probe/fabric/1.18.2/adapter` 复用同一 Host，真机通过 P00 短测（6289 帧、2226 运动可见帧、P95 0.937 px），见 [1.18.2-p00.log](1.18.2-p00.log)。1.19 通过 `probe/fabric/1.19/adapter` 复用同一 Host，真机通过 P00 短测（4564 帧、2236 运动可见帧、P95 0.944 px），见 [1.19-p00.log](1.19-p00.log)；其余组内版本仍须逐个实测。运行 1.18.1 禁止设置 `PROBE_UNLIMITED=1`（`maxFps:0` 触发 MC-215553）；音频/语言可选资源同样待补。
- **族 H（1.19.3/1.19.4 Fabric/Yarn + `MatrixStack` `HudRenderCallback` + JOML 投影）**：代表 1.19.4 Fabric。回调仍为 `(MatrixStack, float)`，但 `getBasicProjectionMatrix(double)` 返回 `org.joml.Matrix4f`、相机返回 `org.joml.Quaternionf`；新增 `probe/fabric/1.19.4/Host.java`。1.19.4 已真机通过 P00 短测（4048 帧、1976 运动可见帧、P95 0.946 px、遮挡误报 0、相机错帧 0），见 [1.19.4-p00.log](1.19.4-p00.log)。1.19.3 通过 `probe/fabric/1.19.3/adapter` 复用同一 Host（未复制实现），真机通过 P00 短测（5134 帧、2125 运动可见帧、P95 0.945 px），见 [1.19.3-p00.log](1.19.3-p00.log)；其他 1.19.x 版本仍须逐个实测。
- **族 I（1.19.1/1.19.2 Fabric/Yarn + `MatrixStack` `HudRenderCallback` + `class_1159` 投影 + 新聊天入口）**：代表 1.19.2 Fabric。差异：投影/相机仍为族 G 的 `class_1159/1158`，但 `ClientPlayerEntity.method_3142(String)` 已不存在，需使用 `method_44099(String)` 发送命令（不带前导斜杠）；新增 `probe/fabric/1.19.2/Host.java`。1.19.2 已真机通过 P00 短测（5004 帧、2167 运动可见帧、P95 0.951 px、遮挡误报 0、相机错帧 0），见 [1.19.2-p00.log](1.19.2-p00.log)。1.19.1 通过 `probe/fabric/1.19.1/adapter` 复用同一 Host（未复制实现），真机通过 P00 短测（5256 帧、2147 运动可见帧、P95 0.935 px），见 [1.19.1-p00.log](1.19.1-p00.log)；1.19–1.19.4 全组已逐个实测。
- **族 J（1.21/1.21.1 Fabric/Yarn + `HudRenderCallback(DrawContext, RenderTickCounter)` + 相机四元数翻转）**：代表 1.21.1 Fabric。差异：回调签名由 `(DrawContext, float)` 改为 `(DrawContext, RenderTickCounter)`，partial tick 取 `tick.method_60637(false)`；相机四元数包含 `π - yaw` 朝向翻转，手工投影只乘逆旋转（不能重复乘 Y 轴 180° 翻转）；新增 `probe/fabric/1.21.1/Host.java`。1.21.1 已真机通过 P00 短测（4813 帧、2098 运动可见帧、P95 0.946 px、遮挡误报 0、相机错帧 0），见 [1.21.1-p00.log](1.21.1-p00.log)。1.21 通过 `probe/fabric/1.21/adapter` 复用同一 Host（未复制实现），真机通过 P00 短测（4684 帧、1955 运动可见帧、P95 0.944 px），见 [1.21-p00.log](1.21-p00.log)；1.21.2 起归族 K/L，已逐个实测。
- **族 K（1.21.2–1.21.5 Fabric/Yarn + float FOV/投影参数）**：代表 1.21.2 Fabric。差异：`GameRenderer.getFov` 返回 `float`、`getBasicProjectionMatrix(float)` 接收 `float`；`HudRenderCallback(DrawContext, RenderTickCounter)` 与相机翻转约定同族 J；新增 `probe/fabric/1.21.2/Host.java`。1.21.2 已真机通过 P00 短测（4608 帧、2011 运动可见帧、P95 0.944 px），见 [1.21.2-p00.log](1.21.2-p00.log)。1.21.3/1.21.4/1.21.5 分别通过 `probe/fabric/1.21.3/adapter`、`1.21.4/adapter`、`1.21.5/adapter` 复用同一 Host（未复制实现），真机均通过 P00 短测，见对应日志。
- **族 L（1.21.6–1.21.10 Fabric/Yarn + `Matrix3x2fStack` GUI 矩阵）**：代表 1.21.6 Fabric。差异：`DrawContext.getMatrices()` 从 `class_4587` 变为 JOML `Matrix3x2fStack`，文本变换改用 `pushMatrix/translate/scale/popMatrix`；HUD 回调、投影参数与相机约定同族 K；新增 `probe/fabric/1.21.6/Host.java`。1.21.6 已真机通过 P00 短测（5788 帧、2114 运动可见帧、P95 0.933 px），见 [1.21.6-p00.log](1.21.6-p00.log)。1.21.7/1.21.8/1.21.9/1.21.10 分别通过 `probe/fabric/<版本>/adapter` 复用同一 Host，真机均通过 P00 短测，见对应日志；1.21.11 仍为族 C 锚点。
- **其他 JDK 边界**：1.17/1.17.1 官方要求 Java 16（系统路径缺失，矩阵 local_jdk=null；两者均已用临时 Azul JRE 16 验证）；1.20.5+ 要求 Java 21；26.1+ 要求 Java 25。它们是否形成独立 API 族需用首个新版本实机验证，不能凭 JDK 号直接切族。

## 待办

1. 已用 26.4 锁定族 E、用 1.20.6 锁定族 F、用 1.18.1 锁定族 G、用 1.19.4 锁定族 H、用 1.19.2 锁定族 I、用 1.21.1 锁定族 J、用 1.21.2 锁定族 K、用 1.21.6 锁定族 L，并用 1.17/1.17.1/1.18.2/1.19/1.19.1/1.19.3/1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.5/1.21/1.21.3/1.21.4/1.21.5/1.21.7/1.21.8/1.21.9/1.21.10 验证族内 Host 复用；1.17/1.17.1 已通过临时 JRE 16 验证；1.19–1.20.6 全组逐个实测完成；1.21–1.21.10 已逐个实测，1.21.11 为锚点；继续补齐其他族版本；1.17/1.17.1/1.18.1/1.18.2/1.19/1.19.1/1.19.2/1.19.3/1.19.4/1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.5/1.20.6/1.21/1.21.1/1.21.2/1.21.3/1.21.4/1.21.5/1.21.6/1.21.7/1.21.8/1.21.9/1.21.10 的可选音频/语言资源待补。
2. P12.3 ACCEPTANCE C 逐格跑测前，不得把尚未全项验收的族标为 PASS；NeoForge 仍 UNKNOWN。
3. 复用策略：按同一族复用宿主适配器，只改版本数据/构建注册/测试；不得在公共层新增版本分支或复制同名实现。
