# Fabric 1.18.1 世界层真机验证（2026-12-26）

## 配置
- 当前 `probe.jar`（100424B，含 1.18.1 `Host`/`HudOverlay`/`WorldOverlay`/`KillAuraOverlay`）。
- 1.18.1 缓存 + `/tmp/nocturne-1181-mapped` + `reference-1.21.1` 降级副本（手动 Singleplayer→Reference→Play，通过旧版本 + Experimental Settings 双确认，后者按钮 y≈0.567）+ 临时 state `/tmp/p14-wk1181/state`；写 `state/runtime` 为 session UUID（`8e0090d3-666e-4d9b-9357-75bc6289eded`），请求关闭 HUD/模块，置 `names=true`、`worldEsp=true`。
- 玩家初始 `(-115.5, 71.0, -153.5)`（该点位于水下，测试中溺水死亡一次；后续用 `/gamemode creative` 在 `y=99` 搭石平台并回到 survival 继续）。

## 结果
- **names/worldEsp PASS**：清空区域并召唤 NoAI 鸡后，`01-esp-on.png` 显示青色 `Entity` 名牌 + 青色细框；`worldEsp=false` 后 `02-esp-off.png` 框消失、名牌保留；`names=false` 后 `03-names-off.png` 名牌消失。
- **worldOre PASS（框/日志），标签截图未捕获**：
  - `worldOre=true` 后日志 `world feature ore=true`、`ores filter=all marks=0`；`/setblock ~ ~1 ~1 minecraft:diamond_ore` 后 `ores filter=all marks=1 [-116,72,-153=diamond]`；`04-ore-on.png` 显示钻石矿方块与橙色/青色矿物框。
  - 改 stone 后 `marks=0`（`05-ore-cleared.png`）；`worldOre=false` 后 `world feature ore=false cleared`。
  - `Diamond Ore` 文字标签因近距遮挡、地形（竹子/树叶）及溺水干扰未能拍到（日志标记与框正常，标签渲染在 1.19.4/1.19.2 已验证；记为未覆盖）。
- **worldTraj PASS**：在石平台上 `/give @s minecraft:snowball 16` 并选槽 1 后日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=-115.5000 y=101.5200 z=-152.0000`，`06c-traj-on.png` 准星处有青色终点框；切槽 2 后 `traj preview cleared (no throwable held)`，`07c-traj-cleared.png` 无框；关闭后 `traj preview cleared (disabled)`。
- FrameLog 21133 条（协议 1，viewport `[416,248]`）；日志 5794 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈；错误为离线认证/Realms/OpenAL/缺失声音与降级数据包告警。

## 未覆盖
- `Diamond Ore` 标签截图；矿石遮挡模式；自然生成实体；多步轨迹（ticks=0）；世界层其它开关（traj 以外的世界层全量回归）。

## 证据
`evidence/fabric-world-1.18.1-2026-12-26/`：`summary.md`、`01-esp-on.png`、`02-esp-off.png`、`03-names-off.png`、`04-ore-on.png`、`05-ore-cleared.png`、`06c-traj-on.png`、`07c-traj-cleared.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`。
