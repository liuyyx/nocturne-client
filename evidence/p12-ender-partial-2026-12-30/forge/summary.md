# P12.3 Stealer 末影箱部分堆叠/合并真机 - Forge 1.8.9（2026-12-30）

## 结论:PASS
- 主背包 slot9 apple×30 + 末影箱 slot0 apple×40 → Stealer 取末影箱后自动合并为 **apple×64（slot9）+ apple×6（hotbar 末格）共 70**，末影箱清空（`chestCount=0`）、自动关闭（`close reason=no_eligible`）；无 `confirm-mismatch`/`write_rejected`/`fault`/重复 take/物品丢失。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI overlay。
- `/tmp/nocturne-r4-fix/forge189-probe.jar` → `/tmp/p12-ender-forge/game/mods/nocturne-probe.jar`，**442660 B**，sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`（核实匹配）。
- 独立 game/state/存档副本；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界补给 y=100 平台（4 个 setblock 因已为 stone 回显 `The block couldn't be placed`，无影响），tp `(-26.5,101,282.5)` yaw0、survival、resistance、time 1000。

## 操作/坐标/前后槽位
- 命令：`/clear nocturnetest`；`/replaceitem entity nocturnetest slot.inventory.0 apple 30`（回显 `Replaced slot 9 with 30 * [Apple]`）；`/replaceitem entity nocturnetest slot.enderchest.0 apple 40`（回显 `Replaced slot 200 with 40 * [Apple]`）；`/setblock -27 102 283 ender_chest`（回显 `Block placed`，面前方块）。
- 状态：`names=false`、`worldEsp=false`、`killAura=false`、`scaffold=false`、`invManager=false`、`stealer=false`、`stealerEnderChest=true`；随后 `stealer=true`，桌面指针 `(640,400)` 对 `(-27,102,283)` 末影箱右键。
- 操作前（`01-ender-before.png`）：主背包仅 slot9 apple×30；末影箱 slot0 apple×40；`02-ender-open.png` 记录打开阶段。
- 操作后（`03-ender-after.png`/`04-inv-after.png`）：末影箱关闭清空；主背包 slot9 apple×64，hotbar 末格 apple×6（合计 70）；其余槽空。

## 关键日志（`forge-client.log` 20:43:48–49）
- `stealer menu open rows=3 title=Ender Chest key=container.enderchest chestCount=40 invCount=30`
- `stealer chest slot=0 item=apple count=40`
- `stealer take slot=0 item=apple name=apple count=40 window=1`
- `stealer close reason=no_eligible chestCount=0 invCount=70`
- 仅 1 次 take；`confirm-mismatch` 0、`write_rejected` 0、`fault` 0；ack `stealer 9 true`/`stealer 10 false`；runtime session 正常。

## 异常/清理/未覆盖
- `FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。
- 已 `stealer=false`、游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：仅测试 apple 40+30 单组部分堆叠；未测多组/多种物品/provider 合并、不可堆叠物、末影箱关闭后再次打开视觉复核（清空由 `chestCount=0` 与 take 后截图/日志确认）；未测 GUI overlay。

## 证据
`evidence/p12-ender-partial-2026-12-30/forge/`：
`summary.md`、`forge-client.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-ender-before.png`、`02-ender-open.png`、`03-ender-after.png`、`04-inv-after.png`。
