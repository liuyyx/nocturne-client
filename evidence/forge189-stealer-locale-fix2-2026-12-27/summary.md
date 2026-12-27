# Forge 1.8.9 Stealer 本地化标题修复2复测（2026-12-27）

## 结论：PASS
- 普通箱：`stealer menu open rows=3 title=箱子 key=container.chest ...` → `take slot=0 apple count=1` → `close no_eligible chestCount=0 invCount=1`；`not_chest` 0 次。
- 大箱：`rows=6 title=大型箱子 key=container.chestDouble ...` → `take slot=0 apple count=1` → `close no_eligible`。
- 末影箱：`rows=3 title=末影箱 key=container.enderchest ...` → `take slot=0 apple count=1` → `close no_eligible`；`stealerEnderChest` 已恢复 false。
- 无 `frames.jsonl`；无 FATAL；游戏/GUI/隔离桌面已关闭。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留；不提交 git。
- 当前 Forge 源码经 `client.sh --overlay` 自动构建：`nocturne-probe.jar` **215777B，16:05:33**（`/tmp/forge189-stealer-locale-fix2/game/mods/`）；`NOCTURNE_SOFTWARE_GL=1`；`gui.log` 0 字节。
- 临时 game `/tmp/forge189-stealer-locale-fix2/game`：1.8.9 存档副本 `Reference` + `options.txt lang:zh_CN`；中文标题/世界列表/聊天正常；临时 state `/tmp/forge189-stealer-locale-fix2/state`；未设 FRAMES/FIXTURE。
- state/request：`stealer=true`、`stealerEnderChest=false`（后续测试临时 true 再恢复 false）；runtime 会话 `f2fe8c6d-10d5-d8d4-9eb4-14351a2a9397`。

## 关键操作/日志
- 场景：y=100 石平台；玩家 `(-454.5,101,-1333.5)` yaw 0；箱子 `(-455,102,-1331)`，`/replaceitem block -455 102 -1331 slot.container.0 apple 1`（日志 `将0号物品栏的物品替换为了1 * [苹果]`）。
- **普通箱**（16:06:21–22）：
  - `stealer enabled=true`
  - `stealer menu open rows=3 title=箱子 key=container.chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=apple count=1`
  - `stealer take slot=0 item=apple count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - 截图 `01-normal-chest-zh.png`（箱子 GUI 标题 `箱子`，slot0 苹果）。
- **大箱**（16:06:40–41）：相邻 `chest` `(-455/ -454,102,-1331)` 形成大箱：
  - `stealer menu open rows=6 title=大型箱子 key=container.chestDouble chestCount=1 invCount=0`
  - `stealer take slot=0 item=apple count=1 window=2`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - 截图 `02-double-chest-zh.png`。
- **末影箱**（16:07:21）：`/replaceitem entity NocturneTest slot.enderchest.0 apple 1`（日志 `将200号物品栏的物品替换为了1 * [苹果]`）；`/setblock -455 102 -1331 ender_chest`；`stealerEnderChest=true`：
  - `stealer menu open rows=3 title=末影箱 key=container.enderchest chestCount=1 invCount=0`
  - `stealer take slot=0 item=apple count=1 window=3`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
  - 截图 `03-enderchest-zh.png`；随后 `stealerEnderChest=false`。
- 日志统计：`stealer menu open` 3、`stealer take` 3、`close no_eligible` 3、`not_chest` 0；`key=container.chest` 2（含 chestDouble 子串）、`key=container.chestDouble` 1、`key=container.enderchest` 1；`stealer-log.txt` 已保存。

## 自定义名箱子（未覆盖）
- 尝试 `/blockdata -455 102 -1331 {CustomName:"Chest"}`，因 1.8.9 聊天中 NBT 引号/冒号输入工具限制，返回 `数据标签解析失败：Invalid tag encountered, expected '{' as first char`；未成功设置自定义名，因此 custom 拒绝分支未在本轮真机验证（标注未覆盖）。

## 状态/日志/清理
- 最终 `ack`：`1 f2fe8c6d-10d5-d8d4-9eb4-14351a2a9397 stealer 37 false`；`runtime` 同会话；`request`/`ack`/`runtime`/`gui.log`/`overlay-key`/`hold`/`game.log`/`options.txt` 已保存；无 `frames.jsonl`。
- `FATAL` 0、`world tick unavailable` 0、`world render unavailable` 0；Exception 1 为测试请求竞争导致的 `Nocturne settings ... Unsupported version or invalid setting`（非功能异常，后续请求与 ack 正常）；ERROR 为既有 FML 签名/Twitch/存档缺失 mod 告警。
- 已关闭 `stealer=false`；游戏/GUI 已关闭、隔离桌面已停止，无残留。

## 未覆盖
- 自定义名 `Chest`/中文名拒绝分支（blockdata NBT 命令输入受限）。
- GUI 修改 stealer（本轮用 state/request）；未测 diamond_sword/其他物品；未测英文 locale。

## 证据
`evidence/forge189-stealer-locale-fix2-2026-12-27/`：
`summary.md`、`forge-client.log`、`game.log`、`stealer-log.txt`、`options.txt`、`01-normal-chest-zh.png`、`02-double-chest-zh.png`、`03-enderchest-zh.png`、`request`、`ack`、`runtime`、`gui.log`、`overlay-key`、`hold`。
