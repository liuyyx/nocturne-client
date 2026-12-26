# Fabric 1.14.4 世界层真机验证（2026-12-27）

## 配置
- 当前 `probe.jar`（82033B，含 1.14.4 `Host`/`HudOverlay`/`WorldOverlay`，`HudMixin` 通过 `nocturne.mixins.json` 生效；无 `KillAuraOverlay`）。
- 1.14.4 缓存（Java 8、assets 1.14）+ `/tmp/nocturne-1144-mapped` + `reference-1.21.1` 降级副本（`allowCommands=1`，手动 Singleplayer→Reference→Play→`Load Anyway`，窗口 x≈0.31,y≈0.60）+ 临时 state `/tmp/p14-w1144/state`；写 `state/runtime` 为 session UUID（`6a27a163-c478-48a8-b3b4-8098288c8f6d`），请求关闭 HUD/模块，置 `names=true`、`worldEsp=true`。
- 玩家 `(17.5, 72.0, 24.5)`；`/fill ~-3 ~ ~-2 ~3 ~4 ~5 minecraft:air` 清空 91 格并 `/summon minecraft:chicken ~ ~ ~2 {NoAI:1b}`。

## 结果（PASS）
- **names/worldEsp PASS**：`01-esp-on.png` 鸡显示青色 `Entity` 名牌 + 青色细框；`worldEsp=false` 且 `names=false` 后 `02-esp-off.png` 框与标签均消失；恢复 `names=true`（`worldEsp` 仍关）后 `03-names-off.png` 标签重现、框不出现。
- **worldOre PASS**：`worldOre=true` 后日志 `world feature ore=true`、`ores filter=all marks=0`；`/setblock 17 73 28 minecraft:diamond_ore` 后 `ores filter=all marks=1 [17,73,28=diamond]`；`04-ore-on.png` 显示 `Diamond Ore` 标签与橙色/青色矿物框；改 stone 后 `marks=0`（`05-ore-cleared.png` 无框/标签）；关闭后 `world feature ore=false cleared`。
- **worldTraj PASS**：`/give @s minecraft:snowball 16` 选槽 1 后日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=17.5000 y=73.5200 z=26.0000`；`06-traj-on.png` 石方块处显示青色终点框；切槽 2 后 `traj preview cleared (no throwable held)`，`07-traj-cleared.png` 无框。
- FrameLog 4061 条（协议 1，viewport `[416,248]`）；日志 3155 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈/mixin 错误；告警为离线认证/Realms/OpenAL（无音频）/缺失声音与 1.21.1 存档降级区块告警；本测试未产生 markers 日志。

## 未覆盖
- 多步轨迹（ticks=0）；自然生成实体；矿石遮挡/筛选；KillAura（本 probe.jar 不含 KillAura 适配）；1.14.4 原生新建世界。

## 证据
`evidence/fabric-world-1.14.4-2026-12-26/`：`summary.md`、`01-esp-on.png`、`02-esp-off.png`、`03-names-off.png`、`04-ore-on.png`、`05-ore-cleared.png`、`06-traj-on.png`、`07-traj-cleared.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`。
