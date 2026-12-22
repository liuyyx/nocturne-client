# P11.4 Stealer · Forge 1.8.9 离线两轮

日期：2026-12-21
范围：Linux Niri 隔离桌面、Forge 1.8.9（11.15.1.2318）、Java 8、离线单人世界，自建箱子测试位与可恢复测试背包。

## 实现

- 纯模型：`probe/player/Stealer.java`，测试 `probe/player/StealerTest.java`（40 checks，见 [11.4-tests.log](../11.4-tests.log)）。
- 宿主：`probe/forge189/StealerOverlay.java`，由 `Probe.java` 在 `NOCTURNE_STEALER=1` 时注册；`L` 键可切换启停（界面外）。
- 宿主行为：只在打开的 `GuiChest` 中工作；读取 3/6 行箱子标题与槽位；按纯模型筛选有用物品、比较装备档位、检查 36 格主背包容量；通过 `PlayerControllerMP.func_78753_a(windowId, slot, 0, 1, player)` 每次移动一个槽位；每次 take 固定 110 ms 间隔；无可拿项 100 ms 后调用 `EntityPlayerSP.func_71053_j` 自动关闭；界面消失/按 Esc 立即记录 `screen_closed` 并停止。
- 纯模型默认配置按 eps/Nyx 主基线：`Min Delay=110`、`Max Delay=140`、`Close Delay=100`、`Auto Close=true`、`Pick Ender Chest=false`、`Useful Loot Only=true`；完整筛选规则与差异见 [11.4-behavior-spec.md](../11.4-behavior-spec.md)。

## 两轮固定场景

两轮独立启动、独立存档副本；每轮从生存模式、平台 `x=296..302, z=296..301, y=129`、箱子 `(300,130,301)`、玩家 `(300.5,130,299.5)`、yaw 0/pitch 29 开始。两轮结果逐项一致。

| 场景 | 第一轮 | 第二轮 |
|---|---|---|
| 空箱 | [game.log](r1/game.log)、[01-empty.png](r1/01-empty.png)；`open chestCount=0 invCount=0` → `close reason=no_eligible chestCount=0 invCount=0`，无 take | [game.log](r2/game.log)、[01-empty.png](r2/01-empty.png)；同样无 take 自动关闭 |
| 部分物品/筛选 | 箱子 `bow`、`stick`、`apple`、`stone×16`；`open chestCount=19 invCount=0`；取 `slot0 bow`、`slot2 apple`、`slot3 stone`，未取 `slot1 stick`；`close chestCount=1 invCount=18`；`chest-after slot=1 stick`；[02-partial.png](r1/02-partial.png) | 同样 3 次 take、跳过 `stick`、`1/18` 自动关闭；[02-partial.png](r2/02-partial.png) |
| 满背包 | 36 格 `bow`（`invCount=36`），箱子 `bow`；无 take；`close chestCount=1 invCount=36`；`chest-after slot=0 bow`；[03-full.png](r1/03-full.png) | 同样无 take、`1/36` 不变；[03-full.png](r2/03-full.png) |
| 不可容纳 | 35 格 `bow` + `stone×63`（`invCount=98`），箱子 `stone×64`；取 `slot0 stone count=64`（仅移动 1）；`close chestCount=63 invCount=99`；`chest-after slot=0 stone count=63`；总数 162 守恒；[04-uncontainable.png](r1/04-uncontainable.png) | 同样移动 1、`63/99`、`chest-after stone 63`；[04-uncontainable.png](r2/04-uncontainable.png) |
| 操作中关界面 | 9 格 `apple×16`（`chestCount=144`）；首个 take 触发 Esc，关闭前共 4 次 take；`stop reason=screen_closed chestCount=80 invCount=64`；关闭后无 take；`chest-after` 为 slot4..8 各 16，和 80；总数 144 守恒；[05-closed-during.png](r1/05-closed-during.png) | 同样首个 take 触发 Esc、关闭前 4 次 take，`stop chestCount=80 invCount=64`，无关闭后 take；[05-closed-during.png](r2/05-closed-during.png) |

## 差异与限制

- 覆盖空箱、部分物品筛选、满背包、不可容纳剩余、操作中关界面五类场景；未实现来源的 `Instant`、类别开关、`Useful Loot Only` 运行时切换、末影箱开关 UI、carried 物品检查与容器同步校验。
- 装备比较按材质档位（4/3/2/1），未精算耐久/附魔/保护；箱子格按槽位升序确定性选择，未复刻随机洗牌。
- 仅 Forge 1.8.9；未覆盖其他版本/加载器与公共服务器。
