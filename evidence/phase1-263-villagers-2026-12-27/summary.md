# Fabric 26.3 killAuraVillagers 真机验证（2026-12-27）

## 结论
**PASS** — 新 26.3 `probe.jar` + 新 GUI 二进制中 `killAuraVillagers` 默认 false、GUI Combat 面板可见可点击；默认关闭时召唤 Villager 无 VILLAGER target/attack；开启后日志出现 `target ... category=VILLAGER` 并产生 `attack`/`damage`；关闭后 target cleared/disabled，恢复默认状态。

## 环境（严格仅隔离桌面）
- `mcp-niri_cua_isolated` 隔离桌面；XWayland `DISPLAY=:3`、`XAUTHORITY=/tmp/niri-cua-lzx0axfl/Xauthority`、`WAYLAND_DISPLAY=wayland-1`、`XDG_RUNTIME_DIR=/tmp/niri-cua-lzx0axfl/run`；未触碰宿主桌面输入/聚焦/剪贴板/截图。
- 26.3 `probe.jar` 198463B sha256 `50a39d95bbeede6e…`；新 GUI 54212064B sha256 `b978a6c4af6ad459…`；缓存 + `/tmp/p14-263/save` 临时副本 + 临时 state `/tmp/phase1-263-villagers/state` + `nocturne-gui --overlay`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。

## 步骤与结果
1. **默认 false**：MODULES → Combat 面板可见 `Target villagers` 复选框默认未勾选（`03-combat-villagers-off.png`）；点击 `Kill Aura` 开启后 `gui.conf` 为 `killAura true`、`killAuraVillagers false`（ack `killAura 32 true`）。释放 RShift 回游戏，`/summon minecraft:villager ~ ~ ~2` 后等待约 2.2s，日志无 `category=VILLAGER` 目标/attack/damage；`05-villager-default-off.png` 可见 Villager 目标 HUD/名牌但无 KillAura 目标日志；PASS。
2. **GUI 开启**：物理 RShift 打开覆盖 GUI，点击 Combat 面板 `Target villagers`（1227,419），`gui.conf` 更新 `killAuraVillagers true`、ack `killAuraVillagers 33 true`；`04-combat-villagers-on.png` 复选框已勾选（footer `Saved · applied in game`）。释放后重新召唤 Villager，日志：
   - `killaura target id=767 category=VILLAGER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`
   - `killaura attack id=767 before=20.0 after=20.0` 及后续 attack
   - `killaura damage id=767 health=19.0`、`18.6`
   - `06-villager-attacked.png` 显示 Villager 周围粉色 KillAura ESP 框与名牌；PASS。
3. **关闭/恢复**：GUI 关闭 `Target villagers` 后日志 `killaura target cleared id=767`；关闭 `Kill Aura` 后 `killaura enabled=false`、`killaura state=disabled`；`gui.conf` 恢复 `killAura false`、`killAuraVillagers false`（ack `killAura 39 false`）；`07-restored-defaults.png` 确认两开关均未勾选；PASS。

## 状态/日志/清理
- 最终 ack `1 a16acf28-a3af-c7a4-eb63-e505752ea910 killAura 39 false`，runtime `a16acf28-a3af-c7a4-eb63-e505752ea910`；`ack`/`runtime` 已保存。
- 未设 `NOCTURNE_FRAMES`，证据目录无 `frames.jsonl`。
- 日志无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/FATAL；Exception 33/ERROR 9 为既有离线认证/缺失资源/Narrator/OpenAL 告警；`gui.log` 0 字节。
- 已关闭游戏/GUI 并停止隔离桌面。

## 未覆盖/限制
- 单次真机样本；仅验证 Fatality 外观下的 Combat 开关，未测 Dropdown；未验证其他类别（players/mobs/animals）回归；未测多村民/玩家组合。
- 首次开启后旧村民已离开/消失，已重新召唤新鲜 Villager 完成开启验证。

## 证据
`evidence/phase1-263-villagers-2026-12-27/`：
`summary.md`、`launch.log`、`01-fatality-default.png`、`02-modules-tab.png`、`03-combat-villagers-off.png`、`04-combat-villagers-on.png`、`05-villager-default-off.png`、`06-villager-attacked.png`、`07-restored-defaults.png`、`gui.conf`、`gui.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`hold`、`overlay-key`。
