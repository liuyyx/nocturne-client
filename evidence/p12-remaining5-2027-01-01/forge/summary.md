# P12.3 剩余真机 - Forge 1.8.9（2027-01-01）

## 结论摘要
- Stealer usefulOnly：**部分 PASS**（emerald 留箱、apple 取入；diamond_sword/iron_ingot 因 1.8.9 命令输入工具 `_` 被转成 `-` 无法放入箱子，未覆盖）。
- 自然实体/遮挡：**BLOCKED/未覆盖**（`/summon Zombie` 返回 `Unable to summon object`；仅观察到既有 Horses 在暂停菜单后方带 Name tags/ESP）。
- 箭落地 cleared：**FAIL/场景无效**（准星点对近处箱子，`traj preview kind=ARROW ... ticks=0 z=283.0625`；发射后 4s 内无 `traj preview cleared (projectile ended)` 日志）。

## 环境/构建
- 严格仅隔离桌面；清理残留；未提交；未设 FRAMES/FIXTURE/STEALER。
- 使用既有当前基线 Forge jar `/tmp/p12-bow-forge/game/mods/nocturne-probe.jar`（复制到 `/tmp/rem5-forge/game`），**444542 B**，sha256 `f433536fd1fb88c878a7b8e892e7034499b3cedd4ebf739027e769cf43d20830`（c6e4539b 构建；当前 HEAD b22e8963 后续提交仅 Fabric/HUD 共享，Forge189 源未改）。启动 `probe/forge189/run.sh --product`，`NOCTURNE_GAME_DIR=/tmp/rem5-forge/game NOCTURNE_STATE=/tmp/rem5-forge/state NOCTURNE_SOFTWARE_GL=1`；临时 state/存档副本；日志 `forge-client.log`。

## 1. Stealer usefulOnly（默认 true，不设 legacy flags）
- 场景：平台 y=100（`-27..-26, 282..283`）；普通箱子 `(-27,102,283)`，日志 `stealer menu open rows=3 title=Chest key=container.chest chestCount=2 invCount=0`。
- 成功放入 chest：`slot0 emerald`、`slot3 apple`（`/replaceitem` 用 item 名，`emerald`/`apple` 无下划线成功）。
- 开启 `stealer=true` 开箱日志（10:41:07–08，`forge-client.log`）：
  - `stealer take slot=3 item=apple name=apple count=1 window=2`
  - `stealer close reason=no_eligible chestCount=1 invCount=1`
  - `stealer chest-after slot=0 item=emerald count=1`
  - `hud inventory occupied=1 total=1`；`f02-stealer-usefulonly.png` 可见 apple 入包、emerald 留箱。
- 10:42:04 复测同箱同结果：`take slot=3 item=apple`、`close reason=no_eligible chestCount=1 invCount=1`、`chest-after slot=0 item=emerald count=1`。
- **未覆盖**：`diamond_sword`/`iron_ingot` 放入失败：本隔离 X11 下 xdotool 键入 `_` 实际输出 `-`（`/say a_b` 回显 `a-b`；`replaceitem`/`give` 报 `minecraft:diamond-sword` / `minecraft:iron-ingot` `There is no such item`），数字 ID 在 1.8.9 命令被解析为 Air；无法把这两件放入箱子，故仅确认 emerald 留箱、apple 取入。Anvil/自定义名箱子也因同一输入/时间限制未执行（源码 `Stealer.acceptsTitle` 仅接受 Chest/Large Chest/Ender Chest 标题，属静态核对非真机）。

## 2. 自然实体与遮挡
- 尝试在自建平台召唤 Zombie：
  - 10:44:10/12 两次 `/summon Zombie -26.5 101 288.5` / `-25.2 101 288.5` 均返回聊天 `Unable to summon object`（日志 `forge-client.log`）；`f10-zombie-occluded.png`/`f11-zombie-restored.png` 无 Zombie。
  - 原因未定位（可能 1.8.9 实体名大小写/输入转换或平台/坐标问题；未继续消耗时间排查）。
- 既有自然实体观测：Reference 存档中自然 Horses 在 f08（Game Menu 暂停背景）显示 Name tags/ESP 框；无法作为 Zombie 燃烧/石墙遮挡验证。
- 结论：**Zombie 燃烧显示与两实体遮挡 BLOCKED**（未覆盖），需下一次用可靠实体名输入/预设场景补测。

## 3. 箭落地 cleared
- 10:44:16 `/clear`、`/give bow 1`、`/give arrow 5`；`worldTraj=true`（`world feature traj=true` 10:44:04）。
- 玩家 `(-26.5,101,282.5)` 前方紧邻箱子 `(-27,102,283)`：预览日志仅 `[Nocturne] traj preview kind=ARROW axis=Z ticks=0 x=-26.5000 y=102.5200 z=283.0625`（10:44:18，点对箱子，ticks=0）。
- 拉满右键 1.3s 发射，等待 2s/4s（`f12-bow-draw.png`、`f13-bow-after-2s.png`、`f14-bow-after-4s.png`）；日志**无** `traj preview cleared (projectile ended)`；之后仅 stealer 杂项日志。按要求明确 **FAIL**（本轮场景为点对箱子无效，未完成开阔地/石墙前测试；此前 `evidence/p12-bow-2027-01-01/forge/summary.md` 在石墙场景曾 PASS，但本轮无新有效 PASS 证据）。

## 4. 状态/异常/清理
- 最终状态请求：`names=false`、`worldEsp=false`（`worldTraj` 与 `stealer` 未复位，证据保留 request）；`request`/`ack`/`runtime`/`launch.json`/`forge-client.log` 已保存。
- `forge-client.log`：`FATAL` 0、`Exception` 4（均为测试 request 使用大写 `False/True` 导致的 `Invalid boolean value`，非产品缺陷；改为小写后正常）、`world render unavailable` 0、无 `frames.jsonl`。
- 游戏/隔离桌面已停止，无残留；未提交/推送。

## 证据
`evidence/p12-remaining5-2027-01-01/forge/`：
`summary.md`、`forge-client.log`、`launch.json`、`request`、`ack`、`runtime`、`f00-chest-ready.png`、`f01-stealer-chest.png`、`f02-stealer-usefulonly.png`、`f03-customname-chest.png`、`f04-give-test.png`、`f05-stealer-all.png`、`f06-stealer-usefulonly-final.png`、`f07-zombie-occluded.png`、`f08-zombie-restored.png`、`f09-zombie-disabled.png`、`f10-zombie-occluded.png`、`f11-zombie-restored.png`、`f12-bow-draw.png`、`f13-bow-after-2s.png`、`f14-bow-after-4s.png`、`f15-disabled.png`。
