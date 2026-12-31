# P12.3 末影箱多组/不可堆叠真机 - Fabric 1.21.1（2026-12-31）

## 结论:PASS（默认 usefulOnly 下 sword+apple 多组/合并 64+6/不可堆叠均正确取入；iron_ingot 按预期留箱）
- 默认 `Stealer.Config.usefulOnly=true`：Stealer 取走 diamond_sword、apple40、apple30（apple 合并为 64+6、不可堆叠 sword 正确），**iron_ingot×5 按预期留在末影箱**（OTHER 非有用物品；`close reason=no_eligible chestCount=5 invCount=71`，`chest-after slot=3 item=iron_ingot count=5`）。日志/截图保留原始记录。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 当前 jar `~/.cache/nocturne-fabric-p00/1.21.1/probe.jar` → `/tmp/p12-rem2-fab/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`。
- 独立 save（`reference-1.21.1` 副本）+ 临时 state；`probe/fabric/run.sh ~/.cache/nocturne-fabric-p00/1.21.1` + `PROBE_QUICKPLAY=1`；进入世界建 y=120 平台，tp `(0.5,121,0.5)` yaw0、survival+resistance；末影箱 `(0,122,1)`。

## 操作/槽位/日志
- `/clear @s`；末影箱：slot0 diamond_sword×1、slot1 apple×40、slot2 apple×30、slot3 iron_ingot×5（命令全部回显 `Replaced a slot ...`）；`stealerEnderChest=true`、`stealer=true`；右键末影箱。
- 日志（`launch.log` 19:24:17）：
  - `stealer menu open rows=3 title=Ender Chest chestCount=76 invCount=0`
  - `stealer chest slot=0 diamond_sword 1 / slot=1 apple 40 / slot=2 apple 30 / slot=3 iron_ingot 5`
  - `stealer take slot=0 item=diamond_sword count=1 window=1`
  - `stealer take slot=1 item=apple count=40 window=1`
  - `stealer take slot=2 item=apple count=30 window=1`
  - `stealer close reason=no_eligible chestCount=5 invCount=71`
  - `stealer chest-after slot=3 item=iron_ingot count=5`
- 背包截图 `02-inventory-after.png`：apple×6、apple×64、diamond_sword（共 71）；末影箱剩 iron_ingot×5。`01-after-ender-take.png` 为自动关闭后世界画面。
- 说明：默认 `Stealer.Config.usefulOnly=true`；iron_ingot 分类为 OTHER 非有用物品（非 block/food/gear），因此按产品语义留箱；非写入/合并错误，为预期行为。
- 异常：无 `confirm-mismatch`/`write_rejected`/`fault`；`FATAL` 0、`Exception` 19（离线 auth/缺 assets 环境告警）、`world render unavailable` 0、无 `frames.jsonl`。

## 清理/未覆盖
- `launch.log`/`launch.json`/`request`/`ack`/`runtime`/`latency.jsonl` 及 `01`/`02` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：**未测试 `usefulOnly=false` 配置**（无产品开关记录；默认 usefulOnly 下 iron_ingot 留箱为预期）；未测其他不可堆叠/非有用物品（如 emerald）；未重开末影箱视觉确认（`chest-after` 日志确认剩余 iron_ingot）。

## 证据
`evidence/p12-remaining2-2026-12-31/fabric/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-after-ender-take.png`、`02-inventory-after.png`。
