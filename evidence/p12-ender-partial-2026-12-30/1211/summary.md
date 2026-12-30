# P12.3 Stealer 末影箱部分堆叠/合并真机 - Fabric 1.21.1（2026-12-30）

## 结论:PASS
- 主背包 slot9 apple×30 + 末影箱 slot0 apple×40 → Stealer 取末影箱后自动合并为 **apple×64（slot9）+ apple×6（hotbar slot8）共 70**，末影箱清空（`chestCount=0`）、自动关闭（`close reason=no_eligible`）；无 `confirm-mismatch`/`write_rejected`/`fault`/重复 take/物品丢失。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI overlay。
- `/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p12-ender-1211/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`（核实匹配）。
- 独立 save 副本（`/tmp/p12-ender-1211/save`）+ 临时 state；`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1` + `PROBE_QUICKPLAY=1`；进入世界建 y=120 平台，tp `(0.5,121,0.5)` yaw0/pitch0、survival、resistance、time day；`/setblock 0 122 1 minecraft:ender_chest`（面前方块）。

## 操作/坐标/前后槽位
- 命令：`/clear @s`；`/item replace entity @s container.9 with minecraft:apple 30`（主背包 slot9，回显 `Replaced a slot ... [Apple]`）；`/item replace entity @s enderchest.0 with minecraft:apple 40`（末影箱 slot0，回显 `Replaced a slot ... [Apple]`）。
- 状态：`names=false`、`worldEsp=false`、`killAura=false`、`scaffold=false`、`invManager=false`、`stealer=false`、`stealerEnderChest=true`；随后 `stealer=true`，在桌面指针 `(640,400)` 对 `(0,122,1)` 末影箱右键。
- 操作前（`01-ender-before.png`）：主背包仅 slot9 apple×30；末影箱 slot0 apple×40；`02-ender-open.png` 记录打开阶段。
- 操作后（`03-ender-after.png`/`04-inv-after.png`）：末影箱关闭清空；主背包 slot9 apple×64，hotbar slot8 apple×6（合计 70）；其余槽空。

## 关键日志（`launch.log` 20:42:07）
- `stealer menu open rows=3 title=Ender Chest chestCount=40 invCount=30`
- `stealer chest slot=0 item=apple count=40`
- `stealer take slot=0 item=apple name=apple count=40 window=1`
- `stealer close reason=no_eligible chestCount=0 invCount=70`
- 仅 1 次 take；`confirm-mismatch` 0、`write_rejected` 0、`fault` 0；ack `stealer 9 true`/`stealer 10 false`；runtime session 正常。

## 异常/清理/未覆盖
- `FATAL` 0、`Exception` 18（离线 auth/缺 assets 既有环境告警）、`world render unavailable` 0、无 `frames.jsonl`。
- 已 `stealer=false`、游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：仅测试 apple 40+30 单组部分堆叠；未测多组/多种物品/provider 合并、不可堆叠物、末影箱关闭后再次打开视觉复核（清空由 `chestCount=0` 与 take 后截图/日志确认）；未测 GUI overlay。

## 证据
`evidence/p12-ender-partial-2026-12-30/1211/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-ender-before.png`、`02-ender-open.png`、`03-ender-after.png`、`04-inv-after.png`。
