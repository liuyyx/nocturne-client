# P12 · 扩展版本与加载环境（ACTIVE；12.1 完成，12.4 完成，12.2 已实测 1.14/1.14.1/1.14.2/1.14.3/1.14.4/1.15/1.15.1/1.15.2/1.16/1.16.1/1.16.2/1.16.3/1.16.4/1.17/1.17.1/1.18/1.18.1/1.18.2/1.19/1.19.1/1.19.2/1.19.3/1.19.4/1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.5/1.20.6/1.21/1.21.1/1.21.2/1.21.3/1.21.4/1.21.5/1.21.6/1.21.7/1.21.8/1.21.9/1.21.10/26.1/26.1.1/26.1.2/26.2/26.4/Forge 1.12.2/1.13.2/1.14.2/1.14.3/1.14.4、Forge 1.15/1.15.1/1.15.2/1.16.1/1.16.2/1.16.3/1.16.4/1.16.5/1.17.1/1.18/1.18.1/1.18.2/1.19/1.19.1/1.19.2/1.19.3/1.19.4/1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.6/1.21/1.21.1/1.21.3/1.21.4/1.21.5/1.21.6/1.21.7）

本阶段尚未 PASS。已完成 12.1 清单与矩阵；12.2 已真机验证 26.1（族 M）、26.1.1/26.1.2（复用族 M Host）、26.2（族 N）、26.4（族 E）、1.20.6（族 F）、1.18.1（族 G）、1.14/1.14.1/1.14.2/1.14.3/1.14.4（族 Q，1.14–1.14.3 复用族 Q Host）、1.15/1.15.1/1.15.2（族 P）、1.16/1.16.1（族 O）、1.16.2/1.16.3/1.16.4/1.17/1.17.1/1.18/1.18.2/1.19（复用族 G/B Host）、1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.5（复用族 F Host）、1.19.4（族 H）、1.19.2（族 I）、1.19.1/1.19.3（复用族 H/I Host）、1.21.1（族 J）、1.21（复用族 J Host）、1.21.2（族 K）、1.21.3/1.21.4/1.21.5（复用族 K Host）、1.21.6（族 L）、1.21.7/1.21.8/1.21.9/1.21.10（复用族 L Host），1.19–1.20.6 全组逐个实测完成，1.21–1.21.10 已逐个实测，26.1–26.4 已逐个实测，Forge 1.12.2/1.13.2/1.14.2/1.14.3/1.14.4/1.15/1.15.1/1.15.2/1.16.1/1.16.2/1.16.3/1.16.4/1.16.5/1.17.1/1.18/1.18.1/1.18.2/1.19/1.19.1/1.19.2/1.19.3/1.19.4/1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.6/1.21/1.21.1/1.21.3/1.21.4/1.21.5/1.21.6/1.21.7 已补，其余 Forge/vanilla/NeoForge 族待补；12.3 待补（Fabric 46 个 P12.2 缓存的可选资源已补齐并校验，见 [12.3/resources.log](12.3/resources.log)）；12.4 完成。12.1 原始数据、来源快照和生成脚本可复跑。

## 12.1 清点（完成）

- 官方正式版清单快照：`plan/reports/P12/12.1/sources/version_manifest_v2.json`（2026-12-16 抓取，`latest.release=26.4`）。
- 对照旧计划 66 项：全部是官方正式版；官方新增 **26.4**（2026-12-08）未在旧清单中，已补入矩阵。范围 1.8.9–26.4 共 **67** 个正式版。
- 矩阵：`plan/reports/P12/12.1/inventory.jsonl`，**804 行 = 67 版本 × 4 加载环境（vanilla/Fabric/Forge/NeoForge）× 3 平台（Linux/Windows/macOS）**。每行含版本、加载器构建、平台、适用性与依据、能力 ID、构建摘要（原版客户端 SHA-1；其他需构建后填写）、JDK 及本机 JDK、来源、游戏实例、状态、日期。
- 统计（`summary.json`）：
  - 适用性：`applicable=510`，`n/a=93`，`UNKNOWN=201`。
  - 状态：`N/A=93`，`UNKNOWN=711`；本轮没有伪造 PASS（P12.3 未跑）。
  - 原版：67/67 适用；Forge：54 个版本存在精确前缀构建，13 个版本在 Forge Maven 元数据中无对应版本（记 N/A 并附来源）；Fabric：49 个版本有官方 loader profile（0.20.1），18 个版本不在 Fabric 官方游戏列表（记 N/A）；NeoForge：67 个版本 × 3 平台均因 `maven.neoforged.net` TLS 握手超时/EOF 无法抓取官方元数据，按计划保持 UNKNOWN，不能当 N/A。
- JDK：逐版本从官方 version JSON `javaVersion.majorVersion` 读取并写入矩阵；本机有 Java 8/17/21/25，**Java 16 缺失**（1.17、1.17.1 标记 local_jdk=null），需在 P12.3 前补齐或记录阻塞。
- 已有四锚点证据索引写入行内 `existing_evidence`：1.8.9 Forge（P00/P02/P04/P09/P10）、1.16.5 Fabric（P03/P04）、1.21.11 Fabric（P00/P04）、26.3 Fabric（P00/P04）；但 P12.3 的 ACCEPTANCE C 全项尚未执行，矩阵状态仍为 UNKNOWN。
- 复跑：`python3 -B probe/compat/inventory.py`（网络抓取官方清单/元数据并重写 `plan/reports/P12/12.1/`）；摘要校验见 `plan/reports/P12/12.1/sha256.txt`。

### 产物

- [12.1/inventory.md](12.1/inventory.md)（逐版本可读表）
- [12.1/inventory.jsonl](12.1/inventory.jsonl)（804 行矩阵）
- [12.1/versions.json](12.1/versions.json)、[12.1/fabric-loaders.json](12.1/fabric-loaders.json)、[12.1/neoforge-status.json](12.1/neoforge-status.json)
- [12.1/summary.json](12.1/summary.json)、[12.1/run.log](12.1/run.log)、[12.1/sha256.txt](12.1/sha256.txt)
- 原始快照：[sources/version_manifest_v2.json](12.1/sources/version_manifest_v2.json)、[sources/forge-maven-metadata.xml](12.1/sources/forge-maven-metadata.xml)、[sources/fabric-games.json](12.1/sources/fabric-games.json)

## 12.2 适配族（部分锁定）

Fabric 官方适用 49 版已全部有 P00 短测证据（46 份 `12.2/*-p00.log` + 1.16.5/1.21.11/26.3 锚点）；Forge 已补 1.12.2、1.13.2、1.14.2、1.14.3、1.14.4、1.15、1.15.1、1.15.2、1.16.1、1.16.2、1.16.3、1.16.4、1.16.5、1.17.1、1.18、1.18.1、1.18.2、1.19、1.19.1、1.19.2、1.19.3、1.19.4、1.20、1.20.1、1.20.2、1.20.3、1.20.4、1.20.6、1.21、1.21.1、1.21.3、1.21.4、1.21.5、1.21.6、1.21.7（分别新增 `probe/forge1122/`、`probe/forge1132/`、`probe/forge1142/`、`probe/forge1143/`、`probe/forge1144/`、`probe/forge115/`、`probe/forge1151/`、`probe/forge1152/`、`probe/forge1161/`、`probe/forge1162/`、`probe/forge1163/`、`probe/forge1164/`、`probe/forge1165/`、`probe/forge1171/`、`probe/forge118/`、`probe/forge1181/`、`probe/forge1182/`、`probe/forge119/`、`probe/forge1191/`、`probe/forge1192/`、`probe/forge1193/`、`probe/forge1194/`、`probe/forge120/`、`probe/forge1201/`、`probe/forge1202/`、`probe/forge1203/`、`probe/forge1204/`、`probe/forge1206/`、`probe/forge121/`、`probe/forge1211/`、`probe/forge1213/`、`probe/forge1214/`、`probe/forge1215/`、`probe/forge1216/`、`probe/forge1217/`，均通过 P00 短测），1.8.9 仍为既有锚点；vanilla、NeoForge 及其他 Forge 版本的 12.2/12.3 仍待补。

已复核四个现成锚点的实际宿主 API/JDK 差异，形成族 A（1.8.9 Forge/固定管线/MCP 反射）、B（1.16.5 Fabric/Yarn + HudRenderCallback + MatrixStack）、C（1.21.11 Fabric/Yarn + HudElementRegistry/DrawContext）、D（26.3 Fabric/直接类名 + GuiGraphicsExtractor/SDL）。新增 26.4 Fabric 真机验证：`HudElement` 签名从 `(context, tick)` 变为 `extractRenderState(GuiGraphicsExtractor)`，时间改取 `Minecraft.getDeltaTracker()`；已补 `probe/fabric/26.4/Host.java`，升级复制测试世界后通过 P00 短测（1975 运动可见帧、P95 0.933 px、遮挡误报 0、相机错帧 0），锁定族 E。另新增 1.20.6 Fabric 真机验证：`HudRenderCallback` 为 `(DrawContext, float)`、尚无 `HudElementRegistry`、投影 API 为 `getBasicProjectionMatrix(double)` + JOML；已补 `probe/fabric/1.20.6/Host.java`，通过 P00 短测（1988 运动可见帧、P95 0.943 px、遮挡误报 0、相机错帧 0），锁定族 F。另新增 1.18.1 Fabric 真机验证：仍用 `HudRenderCallback(MatrixStack, float)`，但投影 API 改为单参数 `getBasicProjectionMatrix(double)` + `class_1158/1159/1162`；已补 `probe/fabric/1.18.1/Host.java`，通过 P00 短测（2070 运动可见帧、P95 0.939 px、遮挡误报 0、相机错帧 0），锁定族 G；1.18.1 运行须避开 MC-215553 的 `maxFps:0`。1.17/1.17.1 通过 `probe/fabric/1.17/adapter`、`probe/fabric/1.17.1/adapter` 复用 1.18.1 Host，并用临时 Azul JRE 16 与 `PROBE_JAVA` 真机通过 P00 短测（1.17：2007 运动可见帧、P95 0.944 px；1.17.1：2075 运动可见帧、P95 0.933 px；遮挡误报与相机错帧均为 0）。1.18.2 与 1.19 分别通过 `probe/fabric/1.18.2/adapter`、`probe/fabric/1.19/adapter` 复用 1.18.1 Host（未复制实现），真机 P00 短测分别通过（1.18.2：2226 运动可见帧、P95 0.937 px；1.19：2236 运动可见帧、P95 0.944 px；遮挡误报与相机错帧均为 0）。1.20.4 通过 `probe/fabric/1.20.4/adapter` 复用 1.20.6 Host，真机通过 P00 短测（2279 运动可见帧、P95 0.944 px、遮挡误报 0、相机错帧 0）；1.20.2 通过 `probe/fabric/1.20.2/adapter` 复用 1.20.6 Host，真机通过 P00 短测（2032 运动可见帧、P95 0.944 px、遮挡误报 0、相机错帧 0）。1.19.4 为混合 API（MatrixStack 回调 + JOML 投影），新增 `probe/fabric/1.19.4/Host.java`，真机 P00 短测通过（1976 运动可见帧、P95 0.946 px、遮挡误报 0、相机错帧 0），锁定族 H。详见 [12.2/families.md](12.2/families.md)、[12.2/26.4-p00.log](12.2/26.4-p00.log)、[12.2/1.20.6-p00.log](12.2/1.20.6-p00.log)、[12.2/1.17-p00.log](12.2/1.17-p00.log)、[12.2/1.17.1-p00.log](12.2/1.17.1-p00.log)、[12.2/1.18.1-p00.log](12.2/1.18.1-p00.log)、[12.2/1.18.2-p00.log](12.2/1.18.2-p00.log)、[12.2/1.19-p00.log](12.2/1.19-p00.log)、[12.2/1.19.4-p00.log](12.2/1.19.4-p00.log)、[12.2/1.20.2-p00.log](12.2/1.20.2-p00.log) 与 [12.2/1.20.4-p00.log](12.2/1.20.4-p00.log)。仅锁定已验证版本，不推断其他版本；1.17/1.17.1/1.18.1/1.18.2/1.19/1.19.4/1.20.2/1.20.4/1.20.6 可选音频/语言资源尚未下载；其他版本及系统级 Java 16 仍待补，12.2 未 PASS。

1.17 也通过 `probe/fabric/1.17/adapter` 复用 1.18.1 Host，使用临时 Azul JRE 16 与 `PROBE_JAVA` 真机通过 P00 短测（2007 运动可见帧、P95 0.944 px、遮挡误报 0、相机错帧 0），见 [12.2/1.17-p00.log](12.2/1.17-p00.log)。1.17/1.17.1 均已验证，Java 16 仍仅位于临时目录。

1.20.1 也通过 `probe/fabric/1.20.1/adapter` 复用 1.20.6 Host，真机通过 P00 短测（2113 运动可见帧、P95 0.933 px、遮挡误报 0、相机错帧 0），见 [12.2/1.20.1-p00.log](12.2/1.20.1-p00.log)。

1.20 也通过 `probe/fabric/1.20/adapter` 复用 1.20.6 Host，真机通过 P00 短测（2084 运动可见帧、P95 0.931 px、遮挡误报 0、相机错帧 0），见 [12.2/1.20-p00.log](12.2/1.20-p00.log)。

1.20.3 与 1.20.5 也分别通过 `probe/fabric/1.20.3/adapter`、`probe/fabric/1.20.5/adapter` 复用 1.20.6 Host，真机 P00 短测通过（1.20.3：2188 运动可见帧、P95 0.942 px；1.20.5：2133 运动可见帧、P95 0.933 px；遮挡误报与相机错帧均为 0），见 [12.2/1.20.3-p00.log](12.2/1.20.3-p00.log)、[12.2/1.20.5-p00.log](12.2/1.20.5-p00.log)。至此 1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.5/1.20.6 全组均已逐个实测。

1.19.2 发现投影仍为族 G 的 `class_1159` 但聊天入口改为 `method_44099(String)`，新增 `probe/fabric/1.19.2/Host.java` 锁定族 I，真机 P00 短测通过（2167 运动可见帧、P95 0.951 px、遮挡误报 0、相机错帧 0），见 [12.2/1.19.2-p00.log](12.2/1.19.2-p00.log)。1.19.3 通过 `probe/fabric/1.19.3/adapter` 复用 1.19.4 的族 H Host，真机 P00 短测通过（2125 运动可见帧、P95 0.945 px），见 [12.2/1.19.3-p00.log](12.2/1.19.3-p00.log)。

1.19.1 通过 `probe/fabric/1.19.1/adapter` 复用 1.19.2 的族 I Host，真机 P00 短测通过（2147 运动可见帧、P95 0.935 px、遮挡误报 0、相机错帧 0），见 [12.2/1.19.1-p00.log](12.2/1.19.1-p00.log)。连同 1.19（族 G）、1.19.2（族 I）、1.19.3/1.19.4（族 H），1.19–1.19.4 全组均已逐个实测。

1.21.1 发现 `HudRenderCallback` 签名变为 `(DrawContext, RenderTickCounter)`，且相机四元数包含朝向翻转（手工投影只乘逆旋转）；新增 `probe/fabric/1.21.1/Host.java` 锁定族 J，真机 P00 短测通过（2098 运动可见帧、P95 0.946 px、遮挡误报 0、相机错帧 0），见 [12.2/1.21.1-p00.log](12.2/1.21.1-p00.log)。1.21 通过 `probe/fabric/1.21/adapter` 复用同一 Host，真机 P00 短测通过（1955 运动可见帧、P95 0.944 px），见 [12.2/1.21-p00.log](12.2/1.21-p00.log)。

1.21.2 发现 `getFov` 返回 `float`、`getBasicProjectionMatrix(float)` 参数改为 `float`，新增 `probe/fabric/1.21.2/Host.java` 锁定族 K，真机 P00 短测通过（2011 运动可见帧、P95 0.944 px），见 [12.2/1.21.2-p00.log](12.2/1.21.2-p00.log)。1.21.3/1.21.4/1.21.5 均通过 adapter 复用同一 Host，真机 P00 短测通过。1.21.6 发现 `DrawContext.getMatrices()` 改为 JOML `Matrix3x2fStack`，新增 `probe/fabric/1.21.6/Host.java` 锁定族 L，真机 P00 短测通过（2114 运动可见帧、P95 0.933 px），见 [12.2/1.21.6-p00.log](12.2/1.21.6-p00.log)；1.21.7/1.21.8/1.21.9/1.21.10 均通过 adapter 复用同一 Host，真机 P00 短测通过。1.21.11 为既有族 C 锚点。

26.1 使用 GLFW 输入与双参数 `extractRenderState(GuiGraphicsExtractor, DeltaTracker)`，相机为 `getMainCamera()`；新增 `probe/fabric/26.1/Host.java` 锁定族 M，真机 P00 短测通过（2225 运动可见帧、P95 0.947 px），见 [12.2/26.1-p00.log](12.2/26.1-p00.log)。26.1.1/26.1.2 均通过 adapter 复用同一 Host，真机 P00 短测通过（2171/2173 运动可见帧、P95 0.933/0.937 px），见 [12.2/26.1.1-p00.log](12.2/26.1.1-p00.log)、[12.2/26.1.2-p00.log](12.2/26.1.2-p00.log)。26.2 相机访问器改为 `mainCamera()`，新增 `probe/fabric/26.2/Host.java` 锁定族 N，真机 P00 短测通过（2255 运动可见帧、P95 0.941 px），见 [12.2/26.2-p00.log](12.2/26.2-p00.log)；26.3/26.4 分别为既有族 D/E 锚点。

1.18 通过 `probe/fabric/1.18/adapter` 复用 1.18.1 的族 G Host，真机 P00 短测通过（2083 运动可见帧、P95 0.939 px、遮挡误报 0、相机错帧 0），见 [12.2/1.18-p00.log](12.2/1.18-p00.log)。

1.16.4 通过 `probe/fabric/1.16.4/adapter` 复用 1.16.5 的族 B Host，真机 P00 短测通过（2054 运动可见帧、P95 0.962 px、遮挡误报 0、相机错帧 0），见 [12.2/1.16.4-p00.log](12.2/1.16.4-p00.log)。1.16.3 也通过 `probe/fabric/1.16.3/adapter` 复用 1.16.5 Host，真机 P00 短测通过（2063 运动可见帧、P95 0.933 px），见 [12.2/1.16.3-p00.log](12.2/1.16.3-p00.log)。1.16.2 通过 `probe/fabric/1.16.2/adapter` 复用 1.16.5 Host，真机 P00 短测通过（2046 运动可见帧、P95 0.951 px），见 [12.2/1.16.2-p00.log](12.2/1.16.2-p00.log)。

1.16.1 发现无 `Perspective` 枚举（改用 int 字段）与 `getLerpedPos(float)`，新增 `probe/fabric/1.16.1/Host.java` 锁定族 O，真机 P00 短测通过（2015 运动可见帧、P95 0.939 px），见 [12.2/1.16.1-p00.log](12.2/1.16.1-p00.log)。1.16 同样需要手动插值与 int perspective，且 Fabric API 尚无 `fabric-lifecycle-events-v1`，新增 `probe/fabric/1.16/Host.java`，真机 P00 短测通过（2022 运动可见帧、P95 0.939 px），见 [12.2/1.16-p00.log](12.2/1.16-p00.log)；`build.sh` 改为按实际模块生成依赖。

1.14.4 的 Fabric API 0.28.5 无 `HudRenderCallback`，且无 `MatrixStack`/`RenderSystem`、旧 `class_1159` 无可用投影导出；新增 `probe/fabric/1.14.4/Host.java` 与 `HudMixin.java` 注入 `InGameHud.method_1753`，文本缩放改用 `GlStateManager`，投影由相机位置/yaw/pitch/FOV 的 CPU 公式计算（与独立参考同式，P12.3 需复核原生投影），真机 P00 短测通过（1798 运动可见帧、P95 0.943 px、遮挡误报 0、相机错帧 0），见 [12.2/1.14.4-p00.log](12.2/1.14.4-p00.log)，锁定族 Q。

1.14.3/1.14.2/1.14.1/1.14 分别通过 `probe/fabric/<版本>/adapter` 复用 1.14.4 Host（未复制实现），真机 P00 短测均通过：1.14.3（1575 运动可见帧、P95 0.951 px）、1.14.2（1527、0.952 px）、1.14.1（1631、0.941 px）、1.14（1611、0.946 px），遮挡误报与相机错帧均为 0，见 [12.2/1.14.3-p00.log](12.2/1.14.3-p00.log)、[12.2/1.14.2-p00.log](12.2/1.14.2-p00.log)、[12.2/1.14.1-p00.log](12.2/1.14.1-p00.log)、[12.2/1.14-p00.log](12.2/1.14-p00.log)。1.14 的 Fabric API 0.2.7 为旧元数据且无嵌套模块，`build.sh` 同步修复无模块依赖时 `fabric.mod.json` 的尾逗号。

1.15.2 的 `HudRenderCallback` 仅传 `float`，无 `MatrixStack`/`DrawContext`；新增 `probe/fabric/1.15.2/Host.java` 使用 `class_332.fill`、`FontRenderer.method_1720` 与 RenderSystem 矩阵锁定族 P，真机 P00 短测通过（2075 运动可见帧、P95 0.963 px），见 [12.2/1.15.2-p00.log](12.2/1.15.2-p00.log)。1.15.1 同样使用 `HudRenderCallback(float)`，但 Fabric API 0.4.27 尚无 `fabric-lifecycle-events-v1`，新增 `probe/fabric/1.15.1/Host.java`，真机 P00 短测通过（2085 运动可见帧、P95 0.933 px），见 [12.2/1.15.1-p00.log](12.2/1.15.1-p00.log)。1.15 的 Fabric API 0.4.24 无 `HudRenderCallback`，新增 `probe/fabric/1.15/Host.java` 与 `HudMixin.java` 注入 `InGameHud.method_1753`，`build.sh` 支持可选 mixin，真机 P00 短测通过（2043 运动可见帧、P95 0.933 px），见 [12.2/1.15-p00.log](12.2/1.15-p00.log)。

Forge 1.12.2 真机通过 P00 短测（3117 帧、2721 可见帧、2277 运动可见帧、P95 0.966 px、最大 1.017 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.12.2-forge-p00.log](12.2/1.12.2-forge-p00.log)。新增适配器 `probe/forge1122/`（`mcmod.info`、`RenderWorldLastEvent.getPartialTicks()`、1.12.2 场景命令与 SHA-1 校验准备器），公共模型未改。

Forge 1.13.2 真机通过 P00 短测（3050 帧、2577 可见帧、1726 运动可见帧、P95 0.962 px、最大 1.025 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.13.2-forge-p00.log](12.2/1.13.2-forge-p00.log)。新增 `probe/forge1132/`（ModLauncher 启动、`META-INF/mods.toml`、GLFW 输入、直接矩阵投影与处理器产物类路径准备器）；公共模型未改。

Forge 1.14.4 真机通过 P00 短测（2743 帧、2097 可见帧、1355 运动可见帧、P95 1.022 px、最大 1.027 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.14.4-forge-p00.log](12.2/1.14.4-forge-p00.log)。新增 `probe/forge1144/`（Forge 28/ModLauncher、`ClientWorld`/`ArmorStandEntity`、`GlStateManager` 新入口与 2044 对象校验准备器）；公共模型未改。

Forge 1.14.2 真机通过 P00 短测（2819 帧、2149 可见帧、1371 运动可见帧、P95 1.019 px、最大 1.027 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.14.2-forge-p00.log](12.2/1.14.2-forge-p00.log)。新增 `probe/forge1142/`（Forge 26、旧包 `fml.common.gameevent.TickEvent`、升级夹具 `allowCommands` 修复与 2044 对象校验准备器）；公共模型未改。

Forge 1.14.3 真机通过 P00 短测（2784 帧、1821 可见帧、1133 运动可见帧、P95 1.025 px、最大 1.028 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.14.3-forge-p00.log](12.2/1.14.3-forge-p00.log)。通过 `probe/forge1143/adapter` 复用 1.14.2 探针，未复制实现；新增启动/准备脚本与 1.14.3 记录。

Forge 1.15 真机通过 P00 短测（2906 帧、1997 可见帧、1667 运动可见帧、P95 0.971 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.15-forge-p00.log](12.2/1.15-forge-p00.log)。新增 `probe/forge115/`（RenderSystem/MatrixStack、private 字段反射、CPU 投影限制与 2102 对象校验准备器）；公共模型未改。

Forge 1.15.1 真机通过 P00 短测（3054 帧、2084 可见帧、1725 运动可见帧、P95 0.982 px、最大 1.025 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.15.1-forge-p00.log](12.2/1.15.1-forge-p00.log)。通过 `probe/forge1151/adapter` 复用 1.15 探针，未复制实现；新增启动/准备脚本与 1.15.1 记录。

Forge 1.15.2 真机通过 P00 短测（4510 帧、3327 可见帧、2761 运动可见帧、P95 1.183 px、最大 1.265 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.15.2-forge-p00.log](12.2/1.15.2-forge-p00.log)。通过 `probe/forge1152/adapter` 复用 1.15 探针，未复制实现；新增启动/准备脚本与 1.15.2 记录。

Forge 1.16.1 真机通过 P00 短测（4716 帧、3504 可见帧、2868 运动可见帧、P95 1.178 px、最大 1.266 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.16.1-forge-p00.log](12.2/1.16.1-forge-p00.log)。新增独立 `probe/forge1161/Probe.java`（MatrixStack 字体绘制、新 Entity 坐标 getter/前帧字段与 2615 对象校验准备器）；公共模型未改。

Forge 1.16.2 真机通过 P00 短测（4504 帧、3355 可见帧、2711 运动可见帧、P95 1.201 px、最大 1.256 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.16.2-forge-p00.log](12.2/1.16.2-forge-p00.log)。新增 `probe/forge1162/Probe.java` 适配 `GameSettings` 的 `PointOfView` 枚举 getter；公共模型未改。

Forge 1.16.3 真机通过 P00 短测（4656 帧、3455 可见帧、2775 运动可见帧、P95 1.197 px、最大 1.252 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.16.3-forge-p00.log](12.2/1.16.3-forge-p00.log)。通过 `probe/forge1163/adapter` 复用 1.16.2 探针；因 ModLauncher 8.0.6 与 JDK 8u514 不兼容，prepare 脚本改用 SHA-1 校验的 ModLauncher 8.1.3 覆盖 jar（P12.3 前需复核）。

Forge 1.16.4 真机通过 P00 短测（4645 帧、3450 可见帧、2830 运动可见帧、P95 1.180 px、最大 1.261 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.16.4-forge-p00.log](12.2/1.16.4-forge-p00.log)。通过 `probe/forge1164/adapter` 复用 1.16.2 探针；Forge 自带的 ModLauncher 8.0.9 同样以 SHA-1 校验的 8.1.3 覆盖（P12.3 前需复核）。

Forge 1.16.5 真机通过 P00 短测（4725 帧、3491 可见帧、2832 运动可见帧、P95 1.186 px、最大 1.258 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.16.5-forge-p00.log](12.2/1.16.5-forge-p00.log)。通过 `probe/forge1165/adapter` 复用 1.16.2 探针；Forge 36.2.42 自带 ModLauncher 8.1.3，无需覆盖；安装器签名与产物哈希旁路已记录。

Forge 1.17.1 真机通过 P00 短测（2894 帧、2157 可见帧、1769 运动可见帧、P95 0.958 px、最大 1.016 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.17.1-forge-p00.log](12.2/1.17.1-forge-p00.log)。新增独立 `probe/forge1171/Probe.java`：Java 16、Bootstraplauncher/ModLauncher 9 模块化启动、类路径排除 FML 托管的 client/forge-client jar、核心上下文下禁用旧固定管线绘制（只记 CPU 投影帧日志）。

Forge 1.18 真机通过 P00 短测（2598 帧、1958 可见帧、1661 运动可见帧、P95 0.970 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.18-forge-p00.log](12.2/1.18-forge-p00.log)。Java 17、Forge 38、`RenderLevelLastEvent` 替换 `RenderWorldLastEvent`；新增独立 `probe/forge118/Probe.java`，直装安装器成功。

Forge 1.18.1 真机通过 P00 短测（2660 帧、2033 可见帧、1686 运动可见帧、P95 0.974 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.18.1-forge-p00.log](12.2/1.18.1-forge-p00.log)。通过 `probe/forge1181/adapter` 复用 1.18 探针；升级 Bootstraplauncher 1.0.0/ModLauncher 9.1.3/SecureJarHandler 1.0.3/ASM 9.2；Java 17 直装安装器成功。

Forge 1.18.2 真机通过 P00 短测（2878 帧、2195 可见帧、1820 运动可见帧、P95 0.966 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.18.2-forge-p00.log](12.2/1.18.2-forge-p00.log)。通过 `probe/forge1182/adapter` 复用 1.18 探针（`RenderLevelLastEvent` 仍触发但已标记移除）；升级 Bootstraplauncher 1.0.0/ModLauncher 9.1.3/SecureJarHandler 1.0.8/ASM 9.7.1/JarJarFileSystems 0.3.19；Java 17 直装安装器成功；1.18.2 `options.txt` 的 `fov` 为归一化存储（`0.0`=70°）。

Forge 1.19 真机通过 P00 短测（2962 帧、2186 可见帧、1863 运动可见帧、P95 0.969 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.19-forge-p00.log](12.2/1.19-forge-p00.log)。新增独立 `probe/forge119/Probe.java` 适配 UUID getter、FOV `OptionInstance<Integer>` 与命令包 API；升级 Bootstraplauncher 1.1.2/ModLauncher 10.0.8/SecureJarHandler 2.1.4/ASM 9.3；Java 17 直装安装器成功；prepare.py 适配 `:natives-linux` 独立 artifact。

Forge 1.19.1 真机通过 P00 短测（3171 帧、2388 可见帧、1977 运动可见帧、P95 0.977 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.19.1-forge-p00.log](12.2/1.19.1-forge-p00.log)。新增独立 `probe/forge1191/Probe.java` 适配 1.19.1 命令 API（`LocalPlayer.m_234148_(String, Component)` 命令包）；安装器需预置官方 Mojmap 后重跑；JarJar 0.3.16/JarJarFileSystems 模块回归；Java 17 安装器成功；prepare.py 抽取 `:natives-linux` 7 个 `.so`。

Forge 1.19.2 真机通过 P00 短测（3021 帧、2283 可见帧、1877 运动可见帧、P95 0.964 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.19.2-forge-p00.log](12.2/1.19.2-forge-p00.log)。通过 `probe/forge1192/adapter` 复用 1.19.1 探针（API 同 1.19.1）；升级 ASM 9.7.1/EventBus 6.0.3/Coremods 5.2.4/Log4j 2.19.0/JNA 5.12.1；JarJar 0.3.16 与 JarJarFileSystems 模块；预置 SHA-1 校验的官方 Mojmap 并续跑安装器成功；prepare.py 抽取 `:natives-linux` 7 个 `.so`。

Forge 1.19.3 真机通过 P00 短测（3163 帧、2380 可见帧、1991 运动可见帧、P95 0.982 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.19.3-forge-p00.log](12.2/1.19.3-forge-p00.log)。新增独立 `probe/forge1193/Probe.java`：聊天/命令 API 迁至 `ClientPacketListener`，夹具复位经 `LocalPlayer.f_108617_` 调用 `m_246623_` 命令包；SecureJarHandler 2.1.6/JarJar 0.3.19；预置官方 Mojmap 7,574,170 字节并续跑安装器成功；asset index 切换为 `2`（3554 对象/3528 唯一）；pack_format 12。

Forge 1.19.4 真机通过 P00 短测（3095 帧、2340 可见帧、1964 运动可见帧、P95 0.968 px、最大 1.019 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.19.4-forge-p00.log](12.2/1.19.4-forge-p00.log)。通过 `probe/forge1194/adapter` 复用 1.19.3 探针（API 同 1.19.3）；Coremods 5.2.4/Nashorn 15.4/JNA 5.12.1；asset index `3`（3587 对象/3561 唯一）；pack_format 13；预置 SHA-1 校验的官方 Mojmap 7,844,191 字节后安装器一次成功。

Forge 1.20 真机通过 P00 短测（3292 帧、2511 可见帧、2062 运动可见帧、P95 0.958 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.20-forge-p00.log](12.2/1.20-forge-p00.log)。新增独立 `probe/forge120/Probe.java`：`RenderLevelLastEvent` 已移除，改用 `RenderLevelStageEvent.Stage.AFTER_LEVEL`；ASM 9.5/ForgeSPI 7.0.0/Coremods 5.0.1/Nashorn 15.3；asset index `5`（3600 对象/3577 唯一）；pack_format 15；预置 SHA-1 校验的官方 Mojmap 8,001,434 字节后安装器一次成功。

Forge 1.20.1 真机通过 P00 短测（3219 帧、2480 可见帧、2038 运动可见帧、P95 0.960 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.20.1-forge-p00.log](12.2/1.20.1-forge-p00.log)。通过 `probe/forge1201/adapter` 复用 1.20 探针（API 同 1.20）；ModLauncher 10.0.9/SecureJarHandler 2.1.10/ASM 9.9.1/EventBus 6.2.33/ForgeSPI 7.0.1；asset index `5`（3600 对象/3577 唯一）；预置 SHA-1 校验的官方 Mojmap 8,001,795 字节后续跑安装器成功。

Forge 1.20.2 真机通过 P00 短测（3105 帧、2309 可见帧、1951 运动可见帧、P95 0.965 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.20.2-forge-p00.log](12.2/1.20.2-forge-p00.log)。启动架构改为 `net.minecraftforge.bootstrap.BootstrapLauncher` + `forge_client`（bootstrap 1.2.0/securemodules 2.2.3/unsafe 0.9.2/ASM 9.6/guava 32.1.2-jre，模块路径 11 项，仅 jdk.naming.dns add-exports）；通过 `probe/forge1202/adapter` 复用 1.20 探针；asset index `8`（3633 对象/3610 唯一）；pack_format 18；预置 SHA-1 校验的官方 Mojmap 8,578,898 字节后一次安装成功。

Forge 1.20.3 真机通过 P00 短测（3235 帧、2431 可见帧、2033 运动可见帧、P95 0.966 px、最大 1.013 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.20.3-forge-p00.log](12.2/1.20.3-forge-p00.log)。Forge 49 启动装配改为 `net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.0.0/securemodules 2.2.7/ModLauncher 10.1.2/ForgeSPI 7.1.1/EventBus 6.2.0/JNA 5.13.0），不再使用 1.20.2 的模块路径与 ignoreList/mergeModules；通过 `probe/forge1203/adapter` 复用 1.20 探针；asset index `12`（3813 对象/3790 唯一）；pack_format 22。

Forge 1.20.4 真机通过 P00 短测（2804 帧、2127 可见帧、1756 运动可见帧、P95 0.972 px、最大 1.019 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.20.4-forge-p00.log](12.2/1.20.4-forge-p00.log)。启动装配延续 1.20.3：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id 带连字符 `1.20.4-forge-49.2.0`；bootstrap 2.1.8/securemodules 2.2.21/ASM 9.7.1/EventBus 6.2.27/ForgeSPI 7.1.3/Coremods 5.2.6/JarJar 0.3.26/Nashorn 15.4；通过 `probe/forge1204/adapter` 复用 1.20 探针；asset index `12`（3813 对象/3790 唯一）；pack_format 22。

Forge 1.20.6 真机通过 P00 短测（3255 帧、2412 可见帧、2004 运动可见帧、P95 0.973 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.20.6-forge-p00.log](12.2/1.20.6-forge-p00.log)。Forge 50.2.1 运行时改用 Mojang 官方类/字段/方法名（`client-1.20.6-official.jar`），SRG 反射名失效，新增独立 `probe/forge1206/Probe.java`；启动装配延续 1.20.3：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id 为 `1.20.6-forge-50.2.1`；bootstrap 2.1.8/securemodules 2.2.21/ASM 9.7.1/ModLauncher 10.2.4/EventBus 6.2.27/ForgeSPI 7.1.4/Coremods 5.2.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；asset index `16`（3887 对象/3864 唯一）；pack_format 32；Java 21。

Forge 1.21 真机通过 P00 短测（3168 帧、2412 可见帧、1971 运动可见帧、P95 0.974 px、最大 1.010 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.21-forge-p00.log](12.2/1.21-forge-p00.log)。通过 `probe/forge121/adapter` 复用 1.20.6 探针（API 同 1.20.6）；启动装配延续 1.20.6：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21-forge-51.0.33`；bootstrap 2.1.3/securemodules 2.2.19/ASM 9.7/ModLauncher 10.2.1/EventBus 6.2.8/ForgeSPI 7.1.4/Coremods 5.1.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；asset index `17`（3913 对象/3890 唯一）；pack_format 34；Java 21；安装器未下载 53 个原版库，已按官方 SHA-1 补齐。

Forge 1.21.1 真机通过 P00 短测（3383 帧、2564 可见帧、2131 运动可见帧、P95 0.960 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.21.1-forge-p00.log](12.2/1.21.1-forge-p00.log)。通过 `probe/forge1211/adapter` 复用 1.20.6 探针（API 同 1.20.6）；启动装配延续 1.21：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.1-forge-52.1.21`；bootstrap 2.1.8/securemodules 2.2.24/ASM 9.9.1/ModLauncher 10.2.4/EventBus 6.2.33/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；asset index `17`（3913 对象/3890 唯一）；pack_format 34；Java 21；安装器未下载 94 个库，已按官方 SHA-1 补齐。

Forge 1.21.3 真机通过 P00 短测（3388 帧、2504 可见帧、2106 运动可见帧、P95 0.958 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.21.3-forge-p00.log](12.2/1.21.3-forge-p00.log)。Forge 53.1.16 移除 `RenderLevelStageEvent`，新增独立 `probe/forge1213/Probe.java` 订阅 `TickEvent.RenderTickEvent.Post`，部分 tick 取 `DeltaTracker.getGameTimeDeltaPartialTick(false)`；启动装配延续 1.21.1：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.3-forge-53.1.16`；bootstrap 2.1.8/securemodules 2.2.24/ASM 9.9.1/ModLauncher 10.2.4/EventBus 6.2.33/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；asset index `18`（3987 对象/3987 唯一）；pack_format 42；Java 21；安装器未下载 110 个库，已按官方 SHA-1 补齐。

Forge 1.21.4 真机通过 P00 短测（3371 帧、2533 可见帧、2125 运动可见帧、P95 0.972 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.21.4-forge-p00.log](12.2/1.21.4-forge-p00.log)。通过 `probe/forge1214/adapter` 复用 1.21.3 探针（Forge 54 仍无 `RenderLevelStageEvent`）；启动装配延续 1.21.3：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.4-forge-54.1.22`；`prepare.py` 按 `group:artifact` 去重 Forge 与原版 guava/failureaccess/ASM，ForgeBootstrap SecureModuleFinder 方可启动；bootstrap 2.1.8/securemodules 2.2.24/ASM 9.9.1/ModLauncher 10.2.4/EventBus 6.2.27/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；asset index `19`（4041 对象/4041 唯一）；pack_format 46；Java 21；安装器未下载 113 个库，已按官方 SHA-1 补齐。

Forge 1.21.5 真机通过 P00 短测（3378 帧、2548 可见帧、2115 运动可见帧、P95 0.982 px、最大 1.014 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.21.5-forge-p00.log](12.2/1.21.5-forge-p00.log)。通过 `probe/forge1215/adapter` 复用 1.21.3 探针（Forge 55 仍无 `RenderLevelStageEvent`）；启动装配延续 1.21.4：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.5-forge-55.1.18`；`prepare.py` 按 `group:artifact` 去重 Forge 与原版依赖；bootstrap 2.1.8/securemodules 2.2.24/ASM 9.9.1/ModLauncher 10.2.4/EventBus 6.2.32/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；asset index `24`（4200 对象/4200 唯一）；pack_format 55；Java 21；安装器未下载 113 个库/native artifact，已按官方 SHA-1 补齐。

Forge 1.21.6 真机通过 P00 短测（3510 帧、2664 可见帧、2240 运动可见帧、P95 0.968 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.21.6-forge-p00.log](12.2/1.21.6-forge-p00.log)。Forge 56.0.9 迁移到 EventBus 7（`@SubscribeEvent` 改包 `net.minecraftforge.eventbus.api.listener.SubscribeEvent`，事件使用 `Pre`/`Post` 子类型）；新增独立 `probe/forge1216/Probe.java` 订阅 `ClientTickEvent.Post` 与 `RenderTickEvent.Post`；启动装配延续 1.21.5：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.6-forge-56.0.9`；bootstrap 2.1.8/securemodules 2.2.21/ASM 9.8/ModLauncher 10.2.4/EventBus 7.0-beta.10/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；asset index `26`（4273 对象/4273 唯一）；pack_format 63；Java 21；安装器未下载 113 个库/native artifact，已按官方 SHA-1 补齐。

Forge 1.21.7 真机通过 P00 短测（3365 帧、2530 可见帧、2105 运动可见帧、P95 0.958 px、最大 1.022 px，遮挡误报与相机错帧均为 0；`previous-camera` 与 `offset-8` 故障反例均拒绝），见 [12.2/1.21.7-forge-p00.log](12.2/1.21.7-forge-p00.log)。通过 `probe/forge1217/adapter` 复用 1.21.6 探针（Forge 57 仍为 EventBus 7、无 `RenderLevelStageEvent`）；启动装配延续 1.21.6：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.7-forge-57.0.3`；bootstrap 2.1.8/securemodules 2.2.21/ASM 9.8/ModLauncher 10.2.4/EventBus 7.0-beta.10/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；asset index `26`（4273 对象/4273 唯一）；pack_format 64；Java 21；安装器首次失败、重试成功；未下载 113 个库/native artifact，已按官方 SHA-1 补齐。

## 12.4 防止架构退化（完成）

已按 P02 强模型复审流程审查 P08.1 对 `probe/forge189/Settings.java` 的 `overlay-key` 扩展（见 [12.4/review.md](12.4/review.md)）：`settings`/`request`/`ack` 协议、`gui.conf` 格式、线程归属、世界/投影与故障恢复均未改变，仅在既有设置工作线程读取独立可选文件，属于 02.1 允许的输入/控件扩展；未修改 P02 契约，刷新 P04 [common.sha256](../P04/common.sha256) 中 `Settings.java` 摘要。

[12.4/precheck.txt](12.4/precheck.txt)：P03 `after.sha256` 39 项中 27 项一致、12 项均为适配器/测试/装配（含 P04 已允许的设置/面板改动），无缺失；P04 `common.sha256` 17/17 OK。新增版本只落在版本目录、adapter/intermediary 数据与 build/prepare 装配脚本，公共业务层无加载器/平台/版本分支；12.4 预检通过。

## 未完成 / 下一步

1. 重试 NeoForge 官方元数据并把 201 个 UNKNOWN 归类（只有权威资料证明不存在的组合才记 N/A）。
2. 1.17/1.17.1 均已用临时 Azul JRE 16 验证；考虑把 Java 16 放入系统路径；Fabric 官方适用 49 版均已完成 P00 短测（46 个 P12.2 缓存 + 1.16.5/1.21.11/26.3 三锚点）；Forge 1.12.2/1.13.2/1.14.2/1.14.3/1.14.4/1.15/1.15.1/1.15.2/1.16.1/1.16.2/1.16.3/1.16.4/1.16.5/1.17.1/1.18/1.18.1/1.18.2/1.19/1.19.1/1.19.2/1.19.3/1.19.4/1.20/1.20.1/1.20.2/1.20.3/1.20.4/1.20.6/1.21/1.21.1/1.21.3/1.21.4/1.21.5/1.21.6/1.21.7 已完成 P00 短测且分别有 1305/1648/2044/2044/2044/2102/2102/2102/2615/2615/2615/2615/2615/3051/3071/3071/3071/3390/3390/3390/3554/3587/3600/3600/3633/3813/3813/3887/3913/3913/3987/4041/4200/4273/4273 个资源对象通过大小/SHA-1 校验；其中 46 个 P12.2 缓存的可选音频/语言资源已补齐并通过 10902 个对象的大小与 SHA-1 校验（见 [12.3/resources.log](12.3/resources.log)）。
3. 12.3 在首个可用原生环境按 ACCEPTANCE C 逐格跑测；当前已有 Forge 1.8.9 与三个 Fabric 探针锚点的 P00/P03/P04 证据，但不能替代全项验收。

P11 仍为 BLOCKED（见 [P11/report.md](../P11/report.md)）；P12 不因 12.1 清点自动 PASS。
