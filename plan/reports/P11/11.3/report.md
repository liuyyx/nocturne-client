# P11.3 Scaffold · Forge 1.8.9 离线两轮

日期：2026-12-21
范围：Linux Niri 隔离桌面、Forge 1.8.9（11.15.1.2318）、Java 8、离线单人世界，自建短测试路段与可恢复测试背包。

## 实现

- 纯模型：`probe/movement/Scaffold.java`，测试 `probe/movement/ScaffoldTest.java`（31 checks，见 [11.3-tests.log](../11.3-tests.log)）。
- 宿主：`probe/forge189/ScaffoldOverlay.java`，由 `Probe.java` 在 `NOCTURNE_SCAFFOLD=1` 时注册；`J` 键切换启停。
- 宿主行为：热键栏 0..8 找首个非黑名单 `ItemBlock`，目标为脚下同层前方一格；目标空气且脚下支撑实心时，通过 `PlayerControllerMP.func_178890_a` 在支撑方块朝目标的面上放置；`Swap Back` 恢复原槽位；`NOCTURNE_SCAFFOLD_DELAY` 可覆盖延迟（默认 1 tick）。
- 纯模型默认配置按 eps-plus 主基线：`Mode=TellyBridge`、`Swap Back=true`、`Place Delay=1`、`Place Delay Random=2`、`Rotation Speed=127`、`Swing Hand=true`、`Emergency Placement=true` 及默认黑名单；宿主离线验收固定 1 tick 延迟。完整设置对照与差异见 [11.3-behavior-spec.md](../11.3-behavior-spec.md)。

## 两轮固定场景

两轮独立启动、独立存档副本；每轮从生存模式、平台 `x=296..302, z=296..300, y=129`、玩家 `(300.5, 130.0, 300.5)`、yaw 0 开始。

| 场景 | 第一轮 | 第二轮 |
|---|---|---|
| 无材料 | [game.log](r1/game.log)、[01-no-material.png](r1/01-no-material.png)；`scaffold state=no_material`，无放置 | [game.log](r2/game.log)、[01-no-material.png](r2/01-no-material.png)；同上 |
| 有材料/耗尽 | 给 3 石头；依次在 `(300,129,301/302/303)` 放置，`before/after` 为 `3→2→1→0`，`ok=true`；随后 `no_material`；[02-place-1.png](r1/02-place-1.png)、[03-exhausted.png](r1/03-exhausted.png) | 同样 3 次放置，`3→2→1→0`，随后 `no_material`；[02-place-1.png](r2/02-place-1.png)、[03-exhausted.png](r2/03-exhausted.png) |
| 取消 | 给 2 石头后按 J：`enabled=false`、`state=disabled`，传送前进后无新放置；[04-cancelled.png](r1/04-cancelled.png) | 同样取消后无放置；[04-cancelled.png](r2/04-cancelled.png) |
| 恢复 | 再按 J：`enabled=true`，目标 `(300,129,304)` 放置，`2→1`；[05-reenabled.png](r1/05-reenabled.png) | 同样在 `(300,129,304)` 放置，`2→1`；[05-reenabled.png](r2/05-reenabled.png) |
| 离开世界 | 暂停菜单保存退出：`scaffold world changed` → `state=idle`，无后续放置；[06-title.png](r1/06-title.png) | 同样 `world changed` → `idle`；[06-title.png](r2/06-title.png) |

## 差异与限制

- 覆盖 Scaffold 核心放置、材料消耗/耗尽、取消、恢复与离开世界；未实现来源中的 GodBridge/Polar/Elowen/Raven 模式、旋转管理、SafeWalk、静默/背包切换与视觉高亮。
- 测试通过逐格传送前进构造路段，未做连续行走/跳跃/搭高；材料数量通过实际放置日志的 `before/after` 与物品数量变化核对。
- 仅 Forge 1.8.9；未覆盖其他加载器/版本与公共服务器。
