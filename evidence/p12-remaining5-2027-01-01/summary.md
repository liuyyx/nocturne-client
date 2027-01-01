# P12.3 剩余真机验证汇总（2027-01-01，HEAD b22e8963）

## 结论总览
| 子项 | Forge 1.8.9 | Fabric 1.21.1 |
|---|---|---|
| 1. Stealer usefulOnly（diamond_sword/apple 取、emerald/iron_ingot 留） | **部分 PASS**：apple 取、emerald 留；diamond_sword/iron_ingot 因 1.8.9 命令输入 `_` 被转 `-` 无法放入箱子，未覆盖 | **PASS**：4 件同箱，取 diamond_sword+apple，留 emerald+iron_ingot，close no_eligible chestCount=2 invCount=2 |
| 1b. Anvil 标题/自定义名箱子拒绝 | 未覆盖（输入/时间限制；源码 acceptsTitle 仅接受 Chest 类标题） | 未覆盖（同上，源码静态核对） |
| 2. 自然实体（燃烧 Zombie）与遮挡 | **BLOCKED**：`/summon Zombie` 两次 `Unable to summon object`；仅见既存 Horses 标签/ESP，无 Zombie/石墙遮挡 | **PASS（核心）**：白天燃烧 Zombie 显示 `Entity`+ESP 框；石墙后无穿透，拆墙恢复，关闭后清除；仅一个 Zombie 清晰同帧 |
| 3. 箭落地 cleared（Forge） | **FAIL（场景无效）**：准星点对紧邻箱子，预览 `ticks=0 z=283.0625`；发射后 4s 无 `traj preview cleared (projectile ended)` | 未重复（上一轮 `fabric-rerun3` PASS：箭/雪球 ~1s cleared、青像素 0） |

## 关键日志摘录
- Forge `forge-client.log`：
  - `stealer menu open rows=3 title=Chest chestCount=2 invCount=0`；`stealer take slot=3 item=apple ...`；`stealer close reason=no_eligible chestCount=1 invCount=1`；`stealer chest-after slot=0 item=emerald count=1`；
  - 失败输入：`There is no such item with name minecraft:diamond-sword` / `minecraft:iron-ingot`（xdotool `_`→`-`）；`/say a_b` 回显 `a-b`；
  - `[CHAT] Unable to summon object`（两次）；
  - `traj preview kind=ARROW axis=Z ticks=0 x=-26.5000 y=102.5200 z=283.0625`；之后无 cleared。
- Fabric `launch.log`：
  - `stealer menu open rows=3 title=Chest chestCount=4 invCount=0`；`take slot=2 diamond_sword`、`take slot=3 apple`；`close reason=no_eligible chestCount=2 invCount=2`；`chest-after slot=0 emerald / slot=1 iron_ingot`；
  - `/summon minecraft:zombie` 两次成功；`f03-zombie-restored.png` 燃烧 Zombie 单个 `Entity` 标签 + ESP 框；关闭 names/worldEsp 后 `f04-disabled.png` 清除。

## 异常/清理
- Forge：`FATAL` 0、`Exception` 4（均为测试 request 大写 `False/True` 导致 `Invalid boolean value`，改小写后正常）、`world render unavailable` 0、无 `frames.jsonl`。
- Fabric：`FATAL` 0、`Exception` 18（离线认证/资源环境告警）、`world render unavailable` 0、无 `frames.jsonl`。
- 严格仅隔离桌面；游戏/GUI/隔离桌面已停止，无残留；未提交/推送；未改源码。

## 未覆盖
- Forge：diamond_sword/iron_ingot 入箱（输入工具 `_` 问题）、自定义名/anvil 箱子、Zombie 燃烧/遮挡、有效石墙/开阔地箭落地 cleared（本轮场景点对箱子无效）。
- Fabric：自定义名/anvil 箱子、两 Zombie 同帧一遮挡一可见的严格截图、大箱/末影箱等 Stealer 边界。
- 两份子证据：`evidence/p12-remaining5-2027-01-01/forge/summary.md`、`evidence/p12-remaining5-2027-01-01/fabric/summary.md`；本文件 `summary.md`。
