# Fabric 26.4 世界层真机验证（2026-12-27）

## 配置
- 当前 `probe.jar`（82677B，含 26.4 `Host`/`HudOverlay`/`WorldOverlay`；无 `KillAuraOverlay`）。
- 26.4 缓存（Java 25、assets 36）+ `/tmp/p14-263/save`（26.3 P00 盔甲架世界，`allowCommands=1`，经 `TEST_SAVE` 复制为 Reference）+ `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-w264/state`；写 `state/runtime` 为 session UUID（`8580a59e-1906-4cfc-8eb5-8c92f4160695`），请求关闭 HUD/模块，置 `names=true`、`worldEsp=true`。
- 启动：`env -u WAYLAND_DISPLAY probe/fabric/run.sh <26.4>`；Welcome→Continue → 升级确认 `I Know What I'm Doing!`（x≈0.69,y≈0.61）→「Upgrading World Completed」`Yes`（x≈0.31,y≈0.61）→ 入世 `(0.5, 4.0, 0.5)`。
- 为隔离场景，用 `/gamemode creative` 在 `y=99` 铺石平台、`/tp @s 0.5 100 0.5 0 15`、切回 survival，清空上方并 `/summon minecraft:chicken 0.5 100 3.5 {NoAI:1b}`。注：测试脚本最初对 26.4 聊天多发了 BackSpace 导致命令截断（`ston`/`@`/`ai`/`{NoAI:1` 报错），去掉 BackSpace 后全部命令成功；属测试输入问题，非产品缺陷。

## 结果（PASS）
- **names/worldEsp PASS**：`01b-esp-on.png` 鸡显示青色名牌 `Chicken`（26.4 显示实体实际名而非通用 `Entity`）+ 青色细框（另有 `Pig` 标签/框）；`worldEsp=false` 且 `names=false` 后 `02-esp-off.png` 框与标签均消失；恢复 `names=true`（`worldEsp` 仍关）后 `03-names-off.png` 标签重现、框不出现。
- **worldOre PASS**：`worldOre=true` 后日志 `world feature ore=true`、`ores filter=all marks=0`；`/setblock 0 101 3 minecraft:diamond_ore` 后 `ores filter=all marks=1 [0,101,3=diamond]`；`04-ore-on.png` 显示 `Diamond Ore` 标签与橙色/青色矿物框；改 stone 后 `marks=0`（`05-ore-cleared.png` 无框/标签）；关闭后 `world feature ore=false cleared`。
- **worldTraj PASS**：`/give @s minecraft:snowball 16` 选槽 1 后日志 `traj preview kind=SNOWBALL axis=z ticks=0 x=0.5000 y=101.5200 z=2.0000`；`06-traj-on.png` 石方块处显示青色终点框；切槽 2 后 `traj preview cleared (no throwable held)`，`07-traj-cleared.png` 无框。
- FrameLog 6267 条（协议 1，viewport `[416,248]`）；日志 516 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈；告警为离线认证 401、Realms、Narrator、OpenAL、缺失可选资源/图标与 26.3 存档升级的 `forge.*` 资源位置告警；无产品 markers 日志。

## 未覆盖
- 多步轨迹（ticks=0）；自然生成实体；矿石遮挡/筛选；KillAura（本 probe.jar 不含 KillAura 适配）；26.4 原生新建世界；通用 `Entity` 名牌（26.4 显示实际实体名）。

## 证据
`evidence/fabric-world-26.4-2026-12-27/`：`summary.md`、`01-esp-on.png`、`01b-esp-on.png`、`02-esp-off.png`、`03-names-off.png`、`04-ore-on.png`、`05-ore-cleared.png`、`06-traj-on.png`、`07-traj-cleared.png`、`ore-log.txt`、`traj-log.txt`、`frames.jsonl`、`launch.log`。
