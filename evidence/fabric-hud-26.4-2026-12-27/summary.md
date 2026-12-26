# Fabric 26.4 HUD 真机验证（2026-12-27）

## 准备/启动（PASS）
- `~/.cache/nocturne-fabric-p00/26.4` 完整：`game.json` Java 25、assetIndex `36`、`assets/{indexes,objects}`、`classpath`（8748B）、`client.jar`（本地 Forge 26.4 同 SHA1）、`fabric-api.jar`（1839181B）、`libraries`、`probe.jar`（60436B，含 `Host`/`HudOverlay`/`FrameLog`/`Markers`；`fabric.mod.json` 依赖 `minecraft =26.4`、`fabric-rendering-v1`/`fabric-lifecycle-events-v1`/`fabric-api-base`，无 mixin）。26.4 无需 mapped。
- 存档：使用 `/tmp/p14-263/save`（26.3 P00 盔甲架世界，含 `allowCommands`）通过 `TEST_SAVE` 复制为 `Reference`。
- 命令：`TEST_SAVE=/tmp/p14-263/save PROBE_JAR=.../26.4/probe.jar PROBE_QUICKPLAY=1 NOCTURNE_STATE=/tmp/p14-hud264/state NOCTURNE_FRAMES=... env -u WAYLAND_DISPLAY probe/fabric/run.sh <cache>/26.4`（Java 25）。流程：Welcome→Continue → 升级确认点 `I Know What I'm Doing!`（窗口 x≈0.69,y≈0.61）→「Upgrading World Completed / Do you want to join the world now?」点 `Yes`（x≈0.31,y≈0.61）→ 入世，玩家 `(0.5, 4.0, 0.5)`。

## HUD（PASS）
- 写 `state/runtime` 为 session UUID（`acb990c2-7506-4d39-b5ef-f044e5c3092a`），请求打开 HUD 7 组件、关闭其他模块（names=true，world 层与模块 false）。
- `01-hud.png` 可见（布局正常、无重叠）：Target（`NocturneTest`、`HP 20/20 ARM ...`）、Keybinds（Menu RSHIFT、HUD editor F7、Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）、右上 ArrayList（`Name Tags`）与 Notifications（`Name Tags enabled`）；另见 P00 场景盔甲架 `Right`/`Left` 名称标签与 Host fixture 框。
- 命令 `/effect give @s minecraft:speed 60 1` 后 `02-potion-effect.png` 中 Potions 显示 `Speed 0:59`（含倒计时）。
- 通知：`names=false` 后 `03-names-off-notification.png` 显示 `Name Tags disabled`（标签消失）；`names=true` 后 `04-names-on-notification.png` 显示 `Name Tags enabled x2`（标签恢复）。
- FrameLog 2466 条（`cameraFrame=drawFrame=2466`，viewport `[416,248]`，协议 1）；日志 472 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈；错误为离线认证 401、Realms JWT、Narrator flite、OpenAL 设备失败与缺失可选资源（icon/2 个 asset object）；本 HUD 测试无产品 markers 日志。

## 未覆盖
- ArrayList 完整条目（被原版教学 toast 部分遮挡）；HUD 编辑器拖拽/F7；世界层与 markers（本 probe.jar 仅 HUD 适配）；26.4 原生新建世界；其他药水效果。

## 证据
`evidence/fabric-hud-26.4-2026-12-27/`：`summary.md`、`01-hud.png`、`02-potion-effect.png`、`03-names-off-notification.png`、`04-names-on-notification.png`、`frames.jsonl`、`launch.log`。
