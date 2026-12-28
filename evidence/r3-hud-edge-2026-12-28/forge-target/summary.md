# Forge 1.8.9 Target HUD 边界补测（2026-12-28）

## 结论：PASS
- **Target HUD（准星实体）显示：PASS** — 精确坐标场景下准星命中 Pig，屏幕左上出现 Forge Target HUD 面板：头像方块 `P`、名称 `Pig`、绿色血条、`10/10`（截图 `target.png`）。
- **移开准星后消失、不显示 self：PASS** — `/tp NocturneTest 0.5 101 0.5 180 0` 转身背对后，Target HUD 面板完全消失，无 Player/self 回退面板；其余 HUD（Keybinds/ArrayList/Potions/Inventory/Keystrokes）保持（`away.png`），符合旧 Forge 仅 `target != null` 时绘制语义（与 Fabric 的 self 面板差异仍为已知版本语义差异，非本轮缺陷）。
- **无异常**：`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`。

## 精确场景/坐标
- clean Forge jar：`/tmp/nocturne-r3-hud-final/forge-game/mods/nocturne-probe.jar`（323932B，sha256 `002b0a12134b316d…`，运行 `-u NOCTURNE_HUD_DEBUG`，无 debug 引用）；临时 state/game `/tmp/r3hud-target/forge`，存档副本 `新的世界`；无 FRAMES/FIXTURE/WORLD_ALIGN；无 GUI（入世后杀 GUI）。
- 玩家：`/gamemode 1`、`/difficulty 0`、`/tp NocturneTest 0.5 101 0.5 0 30` → 玩家坐标 `(0.5, 101.0, 0.5)`、yaw 0、pitch 30（look vector 向 +z 下倾 30°，眼高 y≈102.62）。
- 平台：`/setblock 0 100 0 stone`、`0 100 1`、`0 100 2`、`1 100 2`、`-1 100 2`（先 tp 等区块加载后设置）。
- 实体：`/summon Pig 0.5 101 2.5`（聊天 `Object successfully summoned`）→ 实体脚 `(0.5, 101, 2.5)`，距玩家 2.0 格；AABB x 0.05..0.95、y 101.0..101.9、z 2.05..2.95；视线在 z=2.5 处 y≈101.47，位于 Pig hitbox 内 → 命中。
- 说明：1.8.9 `/summon` 大写字母用 Wayland env `wchord 100 p shift`；窗口聚焦日志 `hud keystrokes focused=true`。

## 证据
`evidence/r3-hud-edge-2026-12-28/forge-target/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`launch.json`、`overlay-key`、`target.png`、`away.png`。

## 未覆盖
- 未测多实体切换/遮挡/死亡/最大距离边界；未测 target hud 血量动态变化动画；未测名称含空格/CustomName。
- 上轮 `forge/` 目录未覆盖改动（本轮独立 `forge-target/`）。
