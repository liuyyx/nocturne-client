# P12.2 适配族候选（待逐族实测后锁定；尚未 PASS）

依据：四个已有锚点宿主的实际 API/JDK 差异与 P12.1 矩阵。未按版本号主观切段；下列是**候选能力族**，新版本必须先验证再归族，尚不能把族内其余版本当作通过。

## 锚点复核

| 锚点 | 宿主入口与渲染能力 | JDK | 映射/键盘 | 已有证据 |
|---|---|---|---|---|
| 1.8.9 Forge | `RenderWorldLastEvent`、固定管线 GL、`HudOverlay`/`WorldOverlay`；反射字段/方法名 | 8 | MCP/SRG 字段名；LWJGL2 `Keyboard` | P00/P02/P04/P09/P10 |
| 1.16.5 Fabric | `HudRenderCallback`；`MatrixStack`/`class_332`/`class_1159` 投影；反射 FOV | 8 | Yarn 1.16.5 intermediary (`class_*`)；GLFW | P03/P04 |
| 1.21.11 Fabric | `HudElementRegistry.addLast`；`DrawContext` (`class_332`)、相机投影 API；FOV 私有访问器 | 21 | Yarn 1.21.11+build.6 intermediary (`class_*`)；GLFW | P00/P02/P04 |
| 26.3 Fabric | `HudElementRegistry.addLast`；`GuiGraphicsExtractor`、`Camera`/`Minecraft` 直接类名 | 25 | 直接/Mojang 风格类名；LWJGL SDL 键盘 | P00/P02/P04 |

## 候选族（实际差异）

- **族 A（legacy Forge/固定管线）**：代表 1.8.9 Forge。差异：Forge 事件总线、MCP/SRG 反射、固定管线 GL、Java 8；当前仅 1.8.9 适配器。
- **族 B（legacy Fabric/Yarn + HudRenderCallback）**：代表 1.16.5 Fabric。差异：Fabric `HudRenderCallback`、`MatrixStack` 绘制、intermediary `class_*`、Java 8；已验证 1.16.5 全套 P00/P04 与 P03。
- **族 C（现代 Fabric/Yarn + HudElementRegistry）**：代表 1.21.11 Fabric。差异：`HudElementRegistry`、`DrawContext` 绘制、Yarn intermediary、Java 21；已验证 P00/P02/P04。
- **族 D（26.x Fabric/直接类名 + SDL）**：代表 26.3 Fabric。差异：直接类名 API、`GuiGraphicsExtractor`、SDL 键盘、Java 25；已验证 P00/P02/P04 探针，但 P09/P10 世界/编辑器尚未接入。
- **其他 JDK 边界**：1.17/1.17.1 官方要求 Java 16（本机缺失，矩阵 local_jdk=null）；1.20.5+ 要求 Java 21；26.1+ 要求 Java 25。它们是否形成独立 API 族需用首个新版本实机验证，不能凭 JDK 号直接切族。

## 待办

1. 选一个有新差异的版本先真机验证（优先补 Java 16 后验证 1.17.1 或直接验证 1.18/1.20.6/26.4 中的代表），再补齐该族。
2. P12.3 ACCEPTANCE C 逐格跑测前，不得把候选族标为 PASS；NeoForge 仍 UNKNOWN。
3. 复用策略：按同一族复用宿主适配器，只改版本数据/构建注册/测试；不得在公共层新增版本分支或复制同名实现。
