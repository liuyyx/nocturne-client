# P12.3 满背包 Stealer / 弓箭 Trajectory（Fabric 26.3，2026-12-27）

## 结论
- **Stealer 满包/部分容量：PASS** — 36 格全满（invCount=2304）时无 take、不刷物品、不循环，箱子 diamond_sword 保持（chestCount=1）；清 1 格后成功 take 到该空格（invCount 2240→2241，`HAS_SWORD`）；再次打开空箱 `close no_eligible`。
- **worldTraj 弓+箭多步：PASS** — 持弓日志 `traj preview kind=ARROW axis=z ticks=2 x=0.5000 y=8.3617 z=8.0000`；`ticks=0` 计数 0；切空槽/关闭均 `cleared`。
- **状态/日志/清理：PASS**。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 26.3 `probe.jar`（198553B，sha256 `2d807e30ceb4dea9…`）；缓存 + `/tmp/phase1-263-trajfix/save`（1.21.11 reference 副本）复制到 `/tmp/phase1-263-fullinv-bow/save`，26.3 升级加载；临时 state `/tmp/phase1-263-fullinv-bow/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 本次 GUI `--overlay` 启动 MCP 子进程退出 143 未起（无 GUI 进程），使用游戏 + state/request（runtime 会话 `22222222-3333-4444-5555-666666666666`）；`ack`/`runtime` 正常。

## 1. Stealer 满包/部分容量
- 设置：`stealer=false`；`/clear @s`；玩家 `(0.5,4,0.5)`；箱子 `(0,5,1)`，`/item replace block 0 5 1 container.0 with minecraft:diamond_sword 1`；用 `/item replace entity @s container.0..35 with minecraft:dirt 64` 填满 36 格（分两批 0..25、26..35 执行）。
- **满包打开**：`stealer=true` 后右键开箱，日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=2304`（36×64 确认全满）
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer close reason=no_eligible chestCount=1 invCount=2304`
  - `stealer chest-after slot=0 item=minecraft.diamond_sword count=1`
  - 无 `stealer take`；箱子与背包不变；截图 `01-fullinv-no-take.png`。
- **清 1 格重开**：`/clear @s minecraft:dirt 64` 后 `invCount=2240`；再次开箱：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=2240`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=2`
  - `stealer close reason=no_eligible chestCount=0 invCount=2241`
  - `/execute if items entity @s container.* minecraft:diamond_sword run say HAS_SWORD` -> `[NocturneTest] HAS_SWORD`；截图 `02-partial-take.png`。
- **第三次打开空箱**：`menu open rows=3 title=Chest chestCount=0 invCount=2241` -> `close reason=no_eligible chestCount=0 invCount=2241`；截图 `03-second-open-empty.png`。
- 关闭 `stealer=false`（`stealer enabled=false`）；清理箱子/背包恢复现场。

## 2. worldTraj 弓+箭多步
- 场景：`/setblock 0/1 7 0 stone` 高台；z=8 石墙 `(x0..2,y4..12,z8)`；清空路径 `(-2..3,y6..14,z1..6)`；`/tp @s 0.5 8 0.5 0 8`；`/give @s minecraft:bow 1`、`/give @s minecraft:arrow 64`；选中弓槽（键 1）；`worldTraj=true`。
- 日志（14:25:37）：`[Nocturne] traj preview kind=ARROW axis=z ticks=2 x=0.5000 y=8.3617 z=8.0000`；无需拉弓/右键（`WorldBindings.mainHandKind` 仅检查主手物品为 BOW，按 3.0 速度模拟）；整份日志 `ticks=0` 出现 0 次、`kind=ARROW` 2 次。
- 截图 `04-traj-arrow.png` 显示墙面终点框；切空槽（键 3）-> `traj preview cleared (no throwable held)`（`05-traj-cleared-slot.png`）；切回弓后 `worldTraj=false` -> `traj preview cleared (disabled)`（`06-traj-cleared-disabled.png`）。

## 状态/日志/清理
- 最终 `ack`：`1 22222222-3333-4444-5555-666666666666 worldTraj 6 false`；`runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl` 已保存。
- 未设 `NOCTURNE_FRAMES`，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 33/ERROR 9 为旧 reference 存档升级序列化、离线资源/OpenAL 等既有告警；无产品功能异常。
- 游戏已关闭、隔离桌面已停止；无残留。

## 未覆盖/说明
- GUI `--overlay` 本次未启动（MCP 启动失败 143），使用游戏直连 state/request；无 `gui.log`。
- 满包仅验证 dirt×64 全满 + 不可堆叠 sword（maxStack=1）；未测部分堆叠/多物品混合容量。
- 弓箭仅验证持弓预览（未拉弓/未实际发射/不消耗箭）；单次样本；ARROW `ticks=2` 由高台与 z=8 墙几何决定。
- 其余 Stealer 物品类别/末影箱不在本轮范围。

## 证据
`evidence/phase1-263-fullinv-bow-2026-12-27/`：
`summary.md`、`launch.log`、`01-fullinv-no-take.png`、`02-partial-take.png`、`03-second-open-empty.png`、`04-traj-arrow.png`、`05-traj-cleared-slot.png`、`06-traj-cleared-disabled.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
