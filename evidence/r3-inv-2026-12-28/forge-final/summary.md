# Forge 1.8.9 R3 Stealer/InvManager 最终最小真机回归（2026-12-28）

## 结论：PASS（Stealer sword+apple / InvManager；1 条测试脚本 request 竞态 Exception）
- 产品 jar：`/tmp/nocturne-r3-inv/forge-game/mods/nocturne-probe.jar`，**376816 B**，2026-12-28 23:48:21，sha256 `2fea1b14ead5037bff8da1d930dde4851bf0ec138bb7cc8e0dfb3733a700250f`；无 FRAMES/FIXTURE/STEALER/INVMANAGER 环境变量；临时 state/game `/tmp/r3inv2/forge`（存档副本 `新的世界`）。
- 启动注册：`stealer registered`、`invmanager registered`（`Probe:init:280/320`）；业务日志全部来自 `StealerBindings:info` / `InvManagerBindings:info`，无 `StealerOverlay:`/`InvManagerOverlay:` 旧路径双写。

## Stealer（PASS）
- **diamond_sword（旧名显示 sworddiamond）**：`stealer enabled=true`；普通箱开箱：
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=sworddiamond count=1`
  - `stealer take slot=0 item=sworddiamond name=sworddiamond count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - 背包确认：`invCount=1` 且 HUD 更新（`01-stealer-sword.png`）；箱子空、界面自动关闭。
- **apple（显式 flags 后仍识别食物/Minecraft 物品）**：`/replaceitem ... apple 1`；开箱：
  - `stealer menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=33`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple name=apple count=1 window=2`
  - `stealer close reason=no_eligible chestCount=0 invCount=34`
  - 截图 `02-stealer-apple.png`；无异常取物。

## InvManager（PASS）
- 主背包 `slot.inventory.0..3` = dirt10 / diamond5 / dirt10 / stone3，hotbar.0 = dirt×5；`invManagerDelay=50`、`invManager=true`，E 打开背包：
  - `invmanager enabled=true`、`menu open invCount=33`
  - `before slot=0 dirt:0 count=5`、`slot=9 dirt:0 count=10`、`slot=10 diamond:0 count=5`、`slot=11 dirt:0 count=10`、`slot=12 stone:0 count=3`
  - `plan moves=3 clicks=7 invCount=33`
  - `move index=1/3 clicks=2 slots=11,9`、`index=2/3 clicks=3 slots=12,10,12`、`index=3/3 clicks=2 slots=12,11`
  - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
  - `after slot=0 dirt:0 count=5`（hotbar 不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`（合并正确；`03-invmanager-sorted.png`）
- 背包打开时 `invManager=false`（ack `invManager 37 false`）→ `invmanager enabled=false`、`invmanager stop reason=disabled`（`04-invmanager-disabled.png`）；关闭背包后无后续写入。
- 总计 `stealer take` 2 次（1 sword + 1 apple）、`invmanager plan` 1 次、`move` 3 次、`sorted` 1 次；无 `write_rejected`/`confirm-mismatch`/fault 产品行。

## 异常/清理
- `FATAL` 0、`world render unavailable` 0、无 `frames.jsonl`；`Exception` 1 为测试脚本连续写 `state/request` 的 revision 竞态（`Settings:synchronize:410 IllegalArgumentException: Unsupported version or invalid setting`，无堆栈/非产品函数异常）。
- 说明：首次放置 diamond_sword 需 `wchord` 输入下划线（1.8.9 聊天 xdotool `_` 输入限制）；一次 Escape 误开暂停导致 apple 首次未替换，关闭暂停后重测成功。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r3-inv-2026-12-28/forge-final/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`01-stealer-sword.png`、`02-stealer-apple.png`、`03-invmanager-sorted.png`、`04-invmanager-disabled.png`。

## 未覆盖
- 未测大箱/末影箱/中文标题/满包/窗口快速切换；未测 legacy `settings==null` 环境变量路径；未单独验证禁用 stealer 不取物（前轮 `forge/` 已覆）。
