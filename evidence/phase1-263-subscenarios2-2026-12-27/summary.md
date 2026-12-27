# P12.3 子场景补充 2（Fabric 26.3，2026-12-27）

## 结论
- **Stealer 大箱（double chest）：PASS** — 放置 `chest[facing=north,type=left]`（-1,5,1）+ `chest[facing=north,type=right]`（0,5,1）成功形成 Large Chest；打开后 `rows=6 title=Large Chest chestCount=1`，放入 diamond_sword 后 `take slot=0` 成功。
- **Stealer 末影箱：PASS** — `stealerEnderChest=false` 时打开 Ender Chest 无 `stealer menu open`/take 日志（不操作）；设为 true 后日志 `stealer menu open rows=3 title=Ender Chest chestCount=0 invCount=1`，随后 `close reason=no_eligible`，无异常。末影箱为空，仅验证容器接受/不操作，无物品可 take。
- **worldTraj 多步轨迹：FAIL（ticks>0 未达成）**；**cleared：PASS** — 雪球/高处斜向地面/清空路径后，日志始终为 `traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=9.3112 z=1.9854`（6 次预览均为 ticks=0，终点恰为首 tick 段末）。路径坐标 y=8..10/z=1..3 经 `/execute if block ... minecraft:air` 确认全空气，仍返回 ticks=0，说明 26.3 `WorldBindings.raycast` 未过滤 `BlockHitResult.Type.MISS`（仅判 `hit == null`），miss 被当成首 tick 命中；多步路径无法展示。空槽切换 -> `traj preview cleared (no throwable held)`；关闭 worldTraj -> `traj preview cleared (disabled)`（截图 07 + `Trajectories disabled` toast）。
- **Scaffold 延迟/黑名单：未覆盖**（时间优先给前两项）。

## 环境/现场
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（自动启动，未触碰宿主输入/桌面）；不提交 git。
- 进程重启后 `/tmp/p14-263/save` 已被清空，改用 `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11/reference-p00-20261219` 复制到 `/tmp/phase1-263-sub2/save`；26.3 首次加载提示旧世界升级，确认后升级并进入世界（`Reference` / 存档名 `新的世界`）。
- 26.3 `probe.jar`（198463B，sha256 `50a39d95bbeede6e…`）+ 新 GUI `gui/target/debug/nocturne-gui --overlay` + 临时 state `/tmp/phase1-263-sub2/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。

## 详细证据
### 1. Stealer 大箱
- `01-double-chest-open.png`：原版 Large Chest GUI，6 行（54 格），slot 0 为 Diamond Sword；此时 `stealer=false` 仅打开界面。
- 菜单保持打开时设置 `stealer=true`，日志：
  - `[13:39:30] stealer enabled=true`
  - `[13:39:30] stealer menu open rows=6 title=Large Chest chestCount=1 invCount=0`
  - `[13:39:30] stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `[13:39:30] stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `[13:39:30] stealer close reason=no_eligible chestCount=0 invCount=1`
- `02-double-chest-stealer-take.png`：自动关闭后游戏界面，快捷栏获得 Diamond Sword，ArrayList 显示 Chest Stealer。

### 2. 末影箱
- `/setblock 0 5 1 minecraft:ender_chest`；默认 `stealerEnderChest=false` 右键打开，`03-ender-chest-off.png` 显示 Ender Chest GUI（空）；该时段无 `stealer menu open`/`stealer take` 日志。
- 界面保持打开时设置 `stealerEnderChest=true`，日志：
  - `[13:39:42] stealer menu open rows=3 title=Ender Chest chestCount=0 invCount=1`
  - `[13:39:43] stealer close reason=no_eligible chestCount=0 invCount=1`
- `04-ender-chest-on.png`：自动关闭后的游戏界面，无异常；随后恢复 `stealer=false`、`stealerEnderChest=false`（日志 `stealer enabled=false`）。

### 3. worldTraj
- 搭建高处石台（0/1,7,0）与前方 z=8 墙，`/tp NocturneTest 0.5 8 0.5 0 8`，`/give ... snowball 16`，`worldTraj=true`；清空前方区域并确认路径空气。
- 6 条 `traj preview kind=SNOWBALL` 全为 `axis=z ticks=0`，最后一条 `x=0.5000 y=9.3112 z=1.9854`；`05-traj-snowball.png` 可见终点框但位于首步近点，非远处命中点。
- 切空槽（键 2）：`traj preview cleared (no throwable held)`，`06-traj-cleared-slot.png` 无终点框。
- 切回雪球后 `worldTraj=false`：`traj preview cleared (disabled)`，`07-traj-cleared-disabled.png` 显示 toast `Trajectories disabled`、无终点框。
- 根因定位（代码证据）：`probe/fabric/26.3/WorldBindings.java:152-167` 只判断 `hit == null`，未判断 `hit.getType() == HitResult.Type.MISS`；1.21+ `world.clip` 对 miss 返回 endpoint 的 BlockHitResult，导致每段首 tick 即误判命中。

## 状态/日志/清理
- 最终 `ack`：`1 4446c29a-8033-cadc-f280-027f1334aa5f worldTraj 39 false`；`runtime` 同 session；`request`/`ack`/`runtime`/`latency.jsonl`/`gui.log` 已复制到证据目录。
- 未设 `NOCTURNE_FRAMES`，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/`FATAL`；Exception 34/ERROR 9 为旧 1.21.11 存档升级序列化告警、离线认证/资源/OpenAL 告警；日志另有 1 条测试脚本首版请求带尾随换行导致的 `Invalid boolean value for stealerEnderChest`（已修正，非产品功能异常）。
- 已关闭游戏/GUI 并停止隔离桌面，无残留。

## 未覆盖
- worldTraj `ticks>0` 多步路径/远处命中框（当前实现 bug，FAIL）；弓+箭未单独测（同一路径逻辑）。
- Scaffold 延迟/黑名单（未测）。
- 末影箱内实际物品 take（箱子为空；仅验证 title 接受/开关行为）。
- 旧 1.21.11 reference 世界升级产生的既有数据告警未逐条清理。

## 证据
`evidence/phase1-263-subscenarios2-2026-12-27/`：
`summary.md`、`launch.log`、`01-double-chest-open.png`、`02-double-chest-stealer-take.png`、`03-ender-chest-off.png`、`04-ender-chest-on.png`、`05-traj-snowball.png`、`06-traj-cleared-slot.png`、`07-traj-cleared-disabled.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`gui.log`、`overlay-key`。
