# Fabric 26.3 MISS 过滤修复复测（worldTraj + 回归，2026-12-27）

## 结论
- **worldTraj 多步轨迹：PASS** — 修复后雪球日志 `traj preview kind=SNOWBALL axis=z ticks=5 x=0.5000 y=8.1460 z=8.0000`；全程 `ticks=0` 计数 0；终点框截图 `01-traj-snowball.png`。切空槽/关闭均 `cleared`。
- **worldOre 回归：PASS** — 矿石可见/遮挡/恢复 marks=4 -> 3 -> 4，diamond 命中正常。
- **KillAura 回归：PASS** — 僵尸真实受击 5 次，health 20.0 -> 19.06 -> 18.688799 -> 18.317598 -> 18.14022 -> 17.76902。
- **HUD names 开关：PASS** — `names false` -> `true` 均 ack，最终 `names 38 true`；截图 `08-names-off.png` / `09-names-on.png`。
- 状态/日志/清理：PASS。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程（清理 `isolated.py --xvfb`），不提交 git。
- 26.3 `probe.jar`：198553B，mtime 13:49:57，sha256 `2d807e30ceb4dea9…`；GUI `gui/target/debug/nocturne-gui --overlay`（54212064B，sha256 `b978a6c4af6ad459…`）。
- 存档：`/tmp/phase1-263-sub2/save`（缓存 1.21.11 reference 副本）复制到 `/tmp/phase1-263-trajfix/save`，26.3 首次加载提示旧世界升级，确认升级后进入世界；临时 state `/tmp/phase1-263-trajfix/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。

## 1. worldTraj 多步轨迹（PASS）
- 场景：石台 `(0/1,7,0)`、z=8 石墙 `(x0..2,y4..12,z8)`；清空路径 `(-2..3, y6..14, z1..6)`；`/tp NocturneTest 0.5 8 0.5 0 8`；`/give ... snowball 16`；`worldTraj=true`。
- 日志（13:54:16）：`[Nocturne] traj preview kind=SNOWBALL axis=z ticks=5 x=0.5000 y=8.1460 z=8.0000`；整份日志 `ticks=0` 出现 0 次、`ticks=5` 出现 2 次（切回雪球重复预览同值）。
- `01-traj-snowball.png`：高台斜视墙面，终点框位于视线下方墙面命中点（y=8.146）；ArrayList 显示 `Trajectories`。
- 切空槽（键 2）：`traj preview cleared (no throwable held)`，`02-traj-cleared-slot.png` 无终点框。
- 切回雪球后 `worldTraj=false`：`traj preview cleared (disabled)`，`03-traj-cleared-disabled.png` 无终点框（toast `Trajectories disabled`）。

## 2. 回归
### worldOre（PASS）
- 初始 `ores filter=all marks=3 [2,9,-5=redstone, 3,10,-5=redstone, 3,11,-4=redstone]`。
- `setblock 0 5 3 diamond_ore` -> `marks=4 [0,5,3=diamond, ...]`（`04-ore-visible.png`）。
- `setblock 0 5 2 stone` 遮挡 -> `marks=3`（`05-ore-occluded.png`）。
- `setblock 0 5 2 air` -> `marks=4` 恢复（`06-ore-restored.png`）。

### KillAura（PASS）
- `/summon minecraft:zombie ~ ~ ~2`（id=655）；`killAura=true` -> `killaura enabled=true`、`state=active`、`target id=655 category=MONSTER health=20.0 distance=1.7 candidates=1 esp=CIRCLE`。
- 真实伤害 5 次：`damage id=655 health=19.06`、`18.688799`、`18.317598`、`18.14022`、`17.76902`（`07-killaura-damage.png`）；随后 `killAura=false` -> `enabled=false`。

### HUD names（PASS）
- `names=false` ack 后截图 `08-names-off.png`；`names=true` ack 后截图 `09-names-on.png`；最终 ack `1 092eb02c-bcf4-054b-a83b-6e4851766586 names 38 true`。

## 状态/日志/清理
- 最终 ack `names 38 true`；`runtime` = `092eb02c-bcf4-054b-a83b-6e4851766586`（与 ack 会话一致）；`request`/`ack`/`runtime`/`latency.jsonl`/`gui.log`/`overlay-key` 已保存。
- 未设 `NOCTURNE_FRAMES`，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL/`Invalid boolean`；Exception 33/ERROR 9 为旧 1.21.11 reference 世界升级序列化、离线认证/缺失资源/OpenAL 等既有告警；无产品功能异常。
- 已关闭游戏/GUI 并停止隔离桌面，无残留进程。

## 未覆盖
- 仅验证 Fabric 26.3；其余 10 个 Fabric 版本（1.14.4–26.4）的 MISS 过滤修复未逐版本真机复测。
- 弓+箭轨迹未单独测（雪球已验证多步 `ticks=5`）；未测多段弹跳/实体碰撞等边界。
- 单次样本；worldOre/KillAura/names 仅覆盖本次场景。

## 证据
`evidence/phase1-263-traj-fix-2026-12-27/`：
`summary.md`、`launch.log`、`01-traj-snowball.png`、`02-traj-cleared-slot.png`、`03-traj-cleared-disabled.png`、`04-ore-visible.png`、`05-ore-occluded.png`、`06-ore-restored.png`、`07-killaura-damage.png`、`08-names-off.png`、`09-names-on.png`、`request`、`ack`、`runtime`、`latency.jsonl`、`gui.log`、`overlay-key`。
