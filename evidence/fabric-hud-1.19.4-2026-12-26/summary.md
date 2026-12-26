# Fabric 1.19.4 HUD 真机验证（2026-12-26）

## 准备/启动
- `~/.cache/nocturne-fabric-p00/1.19.4` 原为最小缓存（14 个 asset objects，Java 17，assets index 3）；执行 `python3 -B probe/fabric/prepare.py 1.19.4 /home/liuyyx/.cache/nocturne-fabric-p00 /home/liuyyx/.cache/nocturne-fabric-p00/1.21.11 --skip-optional-assets` → `1.19.4 75 verified; Java 17 assets 3 optional_skipped True`（12.2s），补齐 `assets/`、`libraries/`、`classpath`。
- 临时映射基线 `/tmp/nocturne-1194-mapped/.fabric/remappedJars/minecraft-1.19.4-0.20.1/client-intermediary.jar` 存在；`probe.jar` 61008B 含 `Host.class`、`HudOverlay.class`。
- 用 `probe/fabric/run.sh` + 1.19.4 缓存 + `reference-1.21.1`（`allowCommands=1`）+ `PROBE_QUICKPLAY=1` 启动：1.19.4 不支持 quickplay，Welcome 后停在主菜单；手动 Singleplayer → Reference → Play Selected World → 弹出 `Downgrading a world is not supported` → 点 `I know what I'm doing!` 后成功加载（临时副本；`NocturneTest logged in ... at (-0.5, 77.0, 3.5)`；`[Nocturne] nameScale 100 fontHeight 9`）。降级世界触发服务端非致命日志 `No key range in MapLike[{event_delay:0,selector:{tick:-1L}}]`（数据包不兼容，不影响运行）。

## HUD 结果（PASS）
- 临时 state `/tmp/p14-hud1194/state`；写 `state/runtime` 为 request session UUID（`2343ec4a-0961-4ed2-87e8-8ee78923003a`），请求打开 HUD 7 组件，关闭 names/worldEsp/worldTraj/worldOre/killAura/scaffold/stealer/invManager。
- `01-hud.png` 可见：Target HUD（`Player HP 20/20 ARM ...`）、Keybinds（Menu RSHIFT / HUD editor F7 / Language F9）、Potions（`No effects`）、Inventory 网格、Keystrokes（WASD/LMB/RMB/Shift/SPC）、ArrayList 面板（默认功能全关为空）。
- 置 `names=true` 时通知栏显示 `Name Tags enabled`（`02-arraylist-notification.png`）；置 `names=false` 后显示 `Name Tags disabled x2`（`03-hud-final.png`）。ArrayList 面板可见，但条目文字位于右上角，被原版教学 toast（`Move with W A S D`）遮挡，未直接目视确认条目文本。
- FrameLog 7165 行正常；无 `world tick unavailable`/`world render unavailable`/产品异常栈；日志 32 条 ERROR 为离线认证/Narrator/图标/声音及降级世界数据包 `MapLike` 告警，9 条 bad 为可选资源缺失/异常堆栈。

## 未覆盖
- ArrayList 条目文本（被原版教学 toast 遮挡）；真实药水效果显示；HUD 编辑器拖拽/持久化；1.19.4 世界层 names/worldEsp/worldTraj/worldOre（本次 probe.jar 仅 HUD 适配）；新建 1.19.4 世界路径。

## 证据
`evidence/fabric-hud-1.19.4-2026-12-26/`：`summary.md`、`01-hud.png`、`02-arraylist-notification.png`、`03-hud-final.png`、`frames.jsonl`、`launch.log`。
