# P12.3 剩余真机 - Fabric 1.21.1（2027-01-01）

## 结论摘要
- Stealer 默认 usefulOnly：**PASS**（普通箱同时放 emerald / iron_ingot / diamond_sword / apple：取 d sword+apple，留 emerald+iron_ingot，自动 close no_eligible）。
- 自然实体/遮挡（燃烧 Zombie + 石墙）：**PASS（核心）**（白天燃烧 Zombie 仍显示 `Entity` 标签 + ESP 框；石墙阻挡时无标签/框穿透，拆墙后恢复；关闭 names/worldEsp 后清除）；仅一个僵尸清晰入镜，两实体同屏遮挡未完整同帧。
- Anvil/自定义名箱子未测（未覆盖，源码 `acceptsTitle` 仅接受原版 Chest/Large Chest/Ender Chest 标题）。
- 无 FATAL/Exception（离线环境告警除外）/frames；游戏/隔离桌面已停止，未提交。

## 环境/构建
- 严格仅隔离桌面；清理残留；未提交；未设 FRAMES/FIXTURE/legacy flags。
- 当前工作树/HEAD 基线重建 jar：`/tmp/bow3-cache/1.21.1/probe.jar`（复制到 `/tmp/rem5-fabric/work/mods/probe.jar`），**307431 B**，sha256 `cee011cc4c245a015c0b5d89c269a02809394907fc2b6eda825108d4c8927c83`；含 `ProjectileLifecycle$GroundProbe`、`WorldBindings`（class_1667/class_1665 inGround 修复）、HUD 编辑器共享类。临时 gameDir `/tmp/rem5-fabric/work` + state `/tmp/rem5-fabric/state`；KnotClient Java 21；`launch.log`。

## 1. Stealer usefulOnly（默认 true）
- 场景：平台 `/fill -3 120 -3 3 120 7 stone`（77 格）；箱子 `(0,121,2)`；放入：
  - `container.0 emerald 1`、`container.1 iron_ingot 1`、`container.2 diamond_sword 1`、`container.3 apple 1`；`/tp NocturneTest 0.5 121 0.5 0 25`；`stealer=true`。
- 右键开箱日志（`launch.log` 10:45:49）：
  - `stealer menu open rows=3 title=Chest chestCount=4 invCount=0`
  - `stealer chest slot=0 emerald / slot=1 iron_ingot / slot=2 diamond_sword / slot=3 apple`
  - `stealer take slot=2 item=diamond_sword name=diamond_sword count=1 window=1`
  - `stealer take slot=3 item=apple name=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=2 invCount=2`
  - `stealer chest-after slot=0 item=emerald count=1`、`slot=1 item=iron_ingot count=1`
- 截图 `f01-stealer-usefulonly.png`：快捷栏/背包有 diamond_sword、apple；箱子保留 emerald、iron_ingot；界面自动关闭；`stealer=disabled` toast。
- Anvil 自定义名箱子：**未覆盖**（本轮时间优先给其它项；源码 `Stealer.acceptsTitle` 仅接受 Chest/Large Chest/Ender Chest，自定义标题应拒绝，未真机构造）。

## 2. 自然实体（燃烧 Zombie）与石墙遮挡
- `/time set 6000`（白天）；`/summon minecraft:zombie 0.5 121 4.5` 与 `2.2 121 4.5`（日志两次 `Summoned new Zombie`，10:46:09/10）；`names=true`、`worldEsp=true`、`stealer=false`。
- 石墙 `(0,121,3)` + `(0,122,3)` 阻挡：`f02-zombie-occluded.png` 中墙体后无穿透标签/ESP 框（墙顶可见燃烧粒子；玩家 HP 18/20 证明 Zombie 自然存在/攻击；可见侧 Zombie 当时未在同帧清晰入镜）。
- 拆墙（`setblock ... air`）后 `f03-zombie-restored.png`：燃烧 Zombie（可见明火）显示单个 `Entity` 标签 + 青色 ESP 框；白天燃烧状态下仍正确渲染；此时 HP 12/20，说明是自然实体行为。
- 关闭 names/worldEsp（request 14/15 false）→ `f04-disabled.png`：无标签/框，toast `Name Tags disabled` / `ESP disabled`。
- 未覆盖/说明：两 Zombie 均召唤成功，但 `f02` 遮挡时仅墙体/燃烧粒子，恢复后仅一个 Zombie 清晰同帧；未做严格“同帧一遮挡一可见”双实体判定（玩家被近身攻击）。

## 3. 箭落地 cleared 与异常
- 本轮未重复 Fabric 弓箭清除（上一轮 `evidence/p12-bow-2027-01-01/fabric-rerun3/summary.md` 已 PASS：近墙 z=8 arrow/snowball 均在 ~1s cleared、青框像素归 0）；本轮聚焦 Stealer/自然实体。
- `launch.log`：`FATAL` 0、`Exception` 18（离线认证/资源环境既有告警）、`world render unavailable` 0、无 `frames.jsonl`；无产品异常栈，无 confirm-mismatch/write_rejected。
- 游戏/隔离桌面已停止，无残留；未提交/推送；未改源码。

## 证据
`evidence/p12-remaining5-2027-01-01/fabric/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`f01-stealer-usefulonly.png`、`f02-zombie-occluded.png`、`f03-zombie-restored.png`、`f04-disabled.png`。
