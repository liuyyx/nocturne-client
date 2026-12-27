# Fabric 1.16.5 热路径优化版六模块 parity（2026-12-27）

## 环境
- 优化版 `1.16.5/probe.jar`（sha256 `a32d009a0471e2374c42f8b14f60eaff0f5926f173738bb323792acb42c5547b`，186624B）+ `probe/fabric/1.16.5/run.sh` + `/tmp/p14-1165/save` + 临时 state `/tmp/p14-optpar/state`（session `92476901-8778-4ec2-b4b2-eadb4ef5723a`）；**未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`**；手动 Singleplayer→Reference→Play Selected World 入世。

## 结果
- **HUD：PASS** - `hud-on.png` 7 组件开启：Target（Player HP 20/20）、Keybinds 仅 `Menu RSHIFT`、Potions `Speed II`、Notifications/ArrayList（右侧部分被教程 toast 遮挡）、Inventory 9×4 实际数量 `10/5/3`、Keystrokes。全关（7 项 false）后 `hud-off.png` 无 HUD 绘制，ack 仅时间戳（**无 `active` runtime 残留**，早退生效）；重新开启 7 项后 `hud-reon.png` 布局/配置恢复、ack 回到 `active`。注：hud-off/reon 中青色/灰色大块为 1.16.5 原版 Speed II 药水粒子（World 阶段前 `/effect clear @s` 清除），非 HUD 残留。
- **World：PASS** - `world-esp-on.png` 鸡青色 `Entity` 名牌 + 1px 细框；`world-esp-off.png` 框消失、名牌保留；`world-names-off.png` 两者均消失。`world-ore-on.png` 见 `Diamond Ore` 标签+橙框，日志 `ores filter=all marks=1 (0,101,4=diamond)`；stone→`marks=0`（`world-ore-cleared.png`）；关闭 `world feature ore=false cleared`。worldTraj 重测（`launch-retest.log`）：`traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=52.5432 z=2.0000`，`world-traj2-on.png` 准星处青色终点框；切空槽→`traj preview cleared (no throwable held)`（`world-traj2-cleared.png`）；关闭 `cleared (disabled)`。
- **KillAura：PASS** - 日志 `target id=1286 category=MONSTER health=20.0 distance=1.7 candidates=1 esp=CIRCLE`、`attack before=20.0 after=20.0`、`damage 19.06 -> 18.688799 -> 18.317598 -> 17.717598 -> ... -> 14.484219`；ack active；`ka-on-0.png` 见僵尸粉色框；关闭 `enabled=false / state=disabled / target cleared`，`ka-off.png` 无框残留。
- **Scaffold：PASS** - `scaffold state=no_material`→给 stone 16→`state=active`、`scaffold place x=0 y=99 z=1 slot=0 before=16 after=15 ok=true placed=1`；`/execute if block 0 99 1 minecraft:stone` 输出 `SCAFFOLD_STONE_OK`；关闭 `state=disabled`，按键 2 后槽位恢复（`scaffold-on.png`/`scaffold-off.png`）。
- **Stealer：PASS** - 箱子放 diamond_sword：`menu open rows=3 title=Chest chestCount=1 invCount=0`、`chest slot=0 diamond_sword count=1`、`take slot=0 ... count=1 window=1`、`close reason=no_eligible chestCount=0 invCount=1`；`stealer-take.png` 界面关闭、剑入背包；关闭 `stealer enabled=false`，后续无 take。
- **InvManager：PASS（重测）** - 首次脚本因 Stealer 自动关箱后多余 Escape 打开暂停菜单未执行；干净重测（`launch-retest.log`）：`menu open invCount=33`、`plan moves=3 clicks=7`、`move index=1..3`、`sorted moves=3 clicks=7`、`after slot=0 dirt×5 / slot=9 dirt×20 / slot=10 stone×3 / slot=11 diamond×5`（热键栏 dirt×5 保护、合并正确，`invmanager-on2.png`）；ack `active 102960803988634`；关闭 `stop reason=disabled`、ack 回到时间戳（runtime 清除），`invmanager-off2.png`。
- **约束**：工作目录 `/tmp/tmp.xF85deSx4P` **无 `frames.jsonl`**（未设 NOCTURNE_FRAMES）；`launch.log` 250 行 + `launch-retest.log` 143 行，无产品异常/产品栈/崩溃（仅既有离线认证/OpenAL 告警）。

## 未覆盖/备注
- HUD 右侧 ArrayList/Notifications 部分被教程 toast 遮挡（布局恢复通过 Target/Keybinds/Potions/Inventory/Keystrokes 确认）。
- 首次脚本 worldTraj 未开启、InvManager 受暂停菜单影响，均已在 `launch-retest.log` 单独重测通过；无 1.16.5 原版对照。

## 证据
`evidence/phase1-1165-opt-parity-2026-12-27/`：`summary.md`、`hud-on.png`、`hud-off.png`、`hud-reon.png`、`world-esp-on.png`、`world-esp-off.png`、`world-names-off.png`、`world-ore-on.png`、`world-ore-cleared.png`、`world-traj-on.png`/`world-traj-cleared.png`、`world-traj2-on.png`/`world-traj2-cleared.png`、`ka-on-0..2.png`、`ka-off.png`、`scaffold-on.png`、`scaffold-off.png`、`stealer-take.png`、`invmanager-on2.png`、`invmanager-off2.png`、`launch.log`、`launch-retest.log`、`ack.txt`、`ack-retest.txt`、`runner.log`。
