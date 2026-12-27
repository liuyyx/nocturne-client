# Forge 1.8.9 killAuraVillagers 真机验证（2026-12-27）

## 结论：PASS
- 默认 `killAuraVillagers=false`、GUI 开启 `Kill Aura` 后：日志仅 `killaura enabled=true` / `state=active`，无 VILLAGER target/attack/damage（`05-default-no-target.png`）。
- GUI Combat 面板可见 `Target villagers` 默认未勾选（`03-gui-combat-default.png`）；点击开启后 `gui.conf` 写入 `killAuraVillagers true`、ack `killAuraVillagers 30 true`；目标/伤害日志出现，关闭后 `target cleared` 与 `disabled`，最终恢复默认。

## 环境/现场
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 当前 Forge 1.8.9 产品 `client.sh --overlay`（GUI 可见，`gui.log` 0 字节；`NOCTURNE_SOFTWARE_GL=1`）；临时 state `/tmp/forge189-villagers/state`、临时 game `/tmp/forge189-villagers/game`（复制 1.8.9 存档 `新的世界` 为 `Reference`）；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 进入世界后因原地面有大量史莱姆，搭建 y=100 石平台并传送玩家到 `(-454.5,101,-1333.5)` yaw 0；用 1.8.9 格式 `/summon Villager -454.5 101 -1331.5` 在准星前约 2 格召唤村民（1.8.9 实体名区分大小写，xdotool 需用 wchord 输入大写 `V`）。注：首次传送早于平台搭建导致玩家落地，平台建好后重新传送至平台才进入有效场景。

## 关键操作/日志
1. **默认关闭 + Kill Aura 开启（GUI）**：打开 MODULES -> Combat（`02-gui-default.png`、`03-gui-combat-default.png`），点击 `Kill Aura`（`04-gui-killaura-on-villagers-off.png`）；`gui.conf`: `killAura true`、`killAuraVillagers false`；日志 14:57:29 `killaura enabled=true`、`state=active`；等待 1.6s 无 VILLAGER target/attack/damage（`05-default-no-target.png`）。
2. **开启 Target villagers（GUI）**：点击 Combat 的 `Target villagers`（`06-gui-villagers-on.png`）；`gui.conf`: `killAuraVillagers true`、`killAuraEsp true`；ack `killAuraVillagers 30 true`。释放 RShift 后日志（14:58:15–17）：
   - `killaura target id=1155617 category=VILLAGER health=20.0 distance=2.0630018181170495 candidates=2 esp=CIRCLE`
   - `killaura attack id=1155617 before=20.0 after=20.0`
   - `killaura damage id=1155617 health=19.0`
   - `killaura target id=1342573 category=VILLAGER health=20.0 distance=1.547402043963021 candidates=1 esp=CIRCLE`
   - 后续 attack/damage；`07-villager-attacked.png` 显示目标 Villager、Target HUD `Villager 20/20`、世界 ESP 青色框与 KillAura ESP 渲染（默认 `espMain=0xFFFFB7C5` 粉色）。
3. **关闭 Target villagers**：GUI 取消勾选（`08-gui-villagers-off.png`）；日志 `killaura target cleared`；`gui.conf` 为 `killAuraVillagers false`。
4. **关闭 Kill Aura**：GUI 取消勾选（`09-gui-disabled.png`）；日志 `killaura enabled=false`、`killaura state=disabled`；最终 `gui.conf`: `killAura false`、`killAuraVillagers false`、`killAuraEsp true`。

## 状态/日志/清理
- 最终 `ack`：`1 1901b202-17c9-68f0-6ea1-861ba8e1be2c killAura 32 false`；`runtime` 同会话；`gui.conf`/`gui.log`/`request`/`ack`/`runtime`/`overlay-key`/`hold`/`latency.jsonl`/`game.log` 已保存到证据目录。
- 未设 FRAMES，无 `frames.jsonl`。
- 日志统计：`category=VILLAGER` 2、`killaura attack` 10、`killaura damage` 3、`target cleared` 2；无 `FATAL`/`Exception`/`world tick unavailable`/`world render unavailable`/`product trajectory read failed`。
- 游戏/GUI 已关闭、隔离桌面已停止，无残留。

## 未覆盖/说明
- 仅验证 GUI DarkClient/Fatality 默认外观与 Combat 面板；未测 Dropdown 外观、其他类别开关、多目标切换细节。
- 场景为自建 y=100 平台；仅两名 Villager，未测其他生物/玩家组合；ESP 仅截图确认渲染，未做逐像素颜色核对（世界 ESP 青色框与 KillAura 默认粉色叠加）。
- 1.8.9 聊天粘贴/Ctrl+V 不可用且 xdotool 大写输入异常，测试用 xdotool type + wchord 输入实体名；属测试工具限制。

## 证据
`evidence/forge189-villagers-2026-12-27/`：
`summary.md`、`01-default-scene.png`、`02-gui-default.png`、`03-gui-combat-default.png`、`04-gui-killaura-on-villagers-off.png`、`05-default-no-target.png`、`06-gui-villagers-on.png`、`07-villager-attacked.png`、`08-gui-villagers-off.png`、`09-gui-disabled.png`、`gui.conf`、`gui.log`、`request`、`ack`、`runtime`、`overlay-key`、`hold`、`latency.jsonl`、`game.log`、`forge-client.log`。
