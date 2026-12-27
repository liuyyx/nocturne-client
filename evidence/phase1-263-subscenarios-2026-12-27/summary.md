# P12.3 子场景真机补齐（Fabric 26.3，2026-12-27）

## 结论
- **1. KillAura 分类与 ESP 关闭：部分 FAIL** — ANIMAL（Cow）与 MONSTER（Zombie）目标/攻击/伤害与 `killAuraEsp=false` 无粉色框均 PASS；**VILLAGER 分类 FAIL**：当前 26.3 `KillAura.Config.villagers` 默认 false 且 `KillAuraPresenter`/`Settings`/GUI 无 `killAuraVillagers` 设置项，state/request 无法启用村民类别；召唤 Villager 后无 `category=VILLAGER` 目标日志。
- **2. worldOre 遮挡：PASS** — 可见 `marks=1 [0,5,3=diamond]` + `Diamond Ore` 标签/框；stone 遮挡后 `marks=0` 标签/框消失；移除遮挡恢复 `marks=1`；关闭 `worldOre` 输出 `cleared`。
- **3. Stealer 可选：部分验证** — 单箱 `rows=3 title=Chest` 取物成功；大箱子 `rows=6` 未形成（相邻 setblock 仍打开单箱 rows=3），末影箱未覆盖。
- **4. 状态/日志：PASS** — ack/runtime 正常；未设 `NOCTURNE_FRAMES`、无 `frames.jsonl`；无产品异常/FATAL。

## 环境与配置
- 隔离桌面仅 `mcp-niri_cua_isolated`；XWayland `DISPLAY=:3`、`XAUTHORITY=/tmp/niri-cua-l3adiut9/Xauthority`、`WAYLAND_DISPLAY=wayland-1`、`XDG_RUNTIME_DIR=/tmp/niri-cua-l3adiut9/run`；未触碰宿主桌面。
- 26.3 缓存 + `probe.jar` + `/tmp/p14-263/save` 临时副本 + 临时 state `/tmp/phase1-263-sub/state`；未启动 GUI，按任务允许通过 `state/request` 配置；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 命令输入使用隔离 Wayland 剪贴板（wl-copy）+ 隔离 xdotool Ctrl+V/聊天；截图使用隔离 grim。

## 1. KillAura
- 配置：HUD 7 项/names/world* 关闭；`killAuraRange=4`、`killAuraCps=12`、`killAuraPlayers=false`、`killAuraMobs=true`、`killAuraAnimals=true`、`killAuraEsp=true`、`killAura=true`（ack `active`）。
- **ANIMAL**：`/summon minecraft:cow ~ ~ ~2` → 日志 `killaura target id=682 category=ANIMAL health=10.0 ... esp=CIRCLE`、`attack`、`damage`（另有 id=767 同样 category=ANIMAL），`01-killaura-animal-esp-on.png` 可见粉色框；PASS。
- **MONSTER**：`/summon minecraft:zombie ~ ~ ~2` → 日志 `killaura target id=802 category=MONSTER health=20.0 ... esp=CIRCLE`、`attack`、`damage`；`02-killaura-monster-esp-on.png` 有粉色框；设置 `killAuraEsp=false`（rev22）后 `03-killaura-monster-esp-off.png` 无粉色框；恢复 `killAuraEsp=true`；PASS。
- **VILLAGER**：`/summon minecraft:villager ~ ~ ~2`（聊天日志 `Summoned new Villager`）后等待约 2s，日志无 `category=VILLAGER`/attack/damage，`04-villager-attempt.png`；源码确认 `KillAuraPresenter.syncConfig` 未同步 villagers 且 `Settings.SPECS` 无 `killAuraVillagers`，`KillAura.Config.villagers` 恒默认 false；FAIL（功能缺口）。
- 关闭：`killAuraEsp=true`、`killAura=false`，日志 `killaura enabled=false`、`state=disabled`。

## 2. worldOre 遮挡
- 初始保存场景有 3 个 redstone 矿（marks=3）；临时清除后 `marks=0`。
- `/setblock ~ ~1 ~3 minecraft:diamond_ore` → 日志 `ores filter=all marks=1 [0,5,3=diamond]`；`05-ore-visible.png` 可见 `Diamond Ore` 标签与框。
- `/setblock ~ ~1 ~2 minecraft:stone` → `marks=0`；`06-ore-occluded.png` 无标签/框。
- `/setblock ~ ~1 ~2 minecraft:air` → `marks=1 [0,5,3=diamond]`；`07-ore-restored.png` 标签/框恢复。
- `worldOre=false` → `world feature ore=false cleared`，`08-ore-disabled.png`；PASS。

## 3. Stealer（可选）
- 配置 `stealer=true`、`stealerEnderChest=false`；放置 (0,5,1)/(1,5,1) 两个 chest 并在 container.0 放入 diamond_sword；右键开箱日志 `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`、`take slot=0 item=minecraft:diamond_sword`、`close reason=no_eligible`；`09-stealer-large-chest.png`。
- 未形成双箱 `rows=6`（仍单箱 rows=3）；末影箱未测试；作为可选未覆盖项记录。

## 4. 状态/日志/清理
- 最终 ack `1 dfa73b76-a057-43a4-8d49-924f3275636e stealer 29 false`，runtime `dfa73b76-a057-43a4-8d49-924f3275636e`；无 `frames.jsonl`（未设 `NOCTURNE_FRAMES`）。
- 日志无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 35/ERROR 10 为既有离线认证/缺失资源/OpenAL/区块序列化告警；未启动 GUI，无 `gui.log`。
- 已关闭游戏并停止隔离桌面。

## 未覆盖/限制
- **VILLAGER KillAura 类别不可配置（FAIL）**；未新增/修改源码。
- Stealer 双箱 rows=6 标题行过滤与末影箱取物未完成；单箱取物通过。
- 未通过 GUI 修改配置（使用 state/request，任务允许）；单次真机样本。

## 证据
`evidence/phase1-263-subscenarios-2026-12-27/`：
`summary.md`、`launch.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-killaura-animal-esp-on.png`、`02-killaura-monster-esp-on.png`、`03-killaura-monster-esp-off.png`、`04-villager-attempt.png`、`05-ore-visible.png`、`06-ore-occluded.png`、`07-ore-restored.png`、`08-ore-disabled.png`、`09-stealer-large-chest.png`。
