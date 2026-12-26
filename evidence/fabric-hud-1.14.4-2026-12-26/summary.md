# Fabric 1.14.4 HUD 真机验证（2026-12-27）

## 准备/启动（PASS）
- `~/.cache/nocturne-fabric-p00/1.14.4` 完整：`game.json` Java 8、assetIndex `1.14`、`assets/{indexes,objects}`、`classpath`（6041B）、`client.jar`、`fabric-api.jar`（640674B）、`libraries`、`probe.jar`（60194B）。
- Mixin 配置生效：`fabric.mod.json` 声明 `"mixins":["nocturne.mixins.json"]`；`nocturne.mixins.json` 为 `required:true`、`package:nocturne.mixin`、`compatibilityLevel:JAVA_8`、`client:["HudMixin"]`、`defaultRequire:1`；jar 含 `nocturne/mixin/HudMixin.class`。启动日志显示 Mixin 服务初始化（sponge-mixin 0.17.5 / MixinExtras 0.5.5），无任何 mixin 错误；HUD 正常渲染证明注入生效。
- `/tmp/nocturne-1144-mapped/.fabric/remappedJars/minecraft-1.14.4-0.20.1/client-intermediary.jar` 存在（25596076B）。
- 1.14.4 无 quickplay；`probe/fabric/run.sh 1.14.4`（Java 8）+ `TEST_SAVE=reference-1.21.1` + `PROBE_JAR=1.14.4/probe.jar` + 临时 `NOCTURNE_STATE=/tmp/p14-hud1144/state` 启动，手动 Singleplayer→Reference→Play。
- 出现「This world was last played in version 1.21.1...」提示，点 `Load Anyway`（窗口 x≈0.31,y≈0.60）后成功加载；玩家 `(11.5, 74.0, 40.5)`，日志 `[Nocturne] nameScale 100 fontHeight 9`。降级存档导致部分 1.21.1 区块 `Chunk file ... is missing level data, skipping` / `Failed to save chunk`（服务端非致命，世界可玩）。

## HUD（PASS）
- 写 `state/runtime` 为 session UUID（`1689de8e-65db-45b3-9864-fb8e0736e4db`），请求打开 HUD 7 组件、关闭其他模块（names=true，world 层与模块 false）。
- `01-hud.png` 可见：Target（`Player`、`HP 20/20 ARM ...`）、Keybinds（Menu RSHIFT、HUD editor F7、Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）与右上 ArrayList 面板。
- 命令 `/effect give @s minecraft:speed 60 1` 后 `02-potion-effect.png` 中 Potions 显示 `Speed II`。
- 通知：`names=false` 后 `03-names-off-notification.png` 显示 `Name Tags disabled`；`names=true` 后 `04-names-on-notification.png` 显示 `Name Tags enabled x2`。
- FrameLog 2841 条（`cameraFrame=drawFrame=2841`，viewport `[416,248]`，协议 1）；日志 3131 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈/mixin 错误；错误仅离线认证/Realms/OpenAL（无音频）、缺失声音与降级区块读写告警。本测试关闭世界层，日志无 markers。

## 未覆盖
- ArrayList 条目文字（被原版教学 toast 遮挡）；HUD 编辑器拖拽/F7；世界层与 markers（本 probe.jar 为 HUD 适配）；1.14.4 原生新建世界；其他药水效果。

## 证据
`evidence/fabric-hud-1.14.4-2026-12-26/`：`summary.md`、`01-hud.png`、`02-potion-effect.png`、`03-names-off-notification.png`、`04-names-on-notification.png`、`frames.jsonl`、`launch.log`。
