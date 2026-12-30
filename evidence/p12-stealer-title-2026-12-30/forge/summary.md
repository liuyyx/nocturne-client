# P12.3 Stealer 自定义名/中文标题真机 - Forge 1.8.9（2026-12-30）

## 结论
- 1) 自定义名箱子（`MyChest`）：**PASS** — 自定义名箱被拒绝，无 `stealer menu open`/`take`/`close`，GUI 保持打开且 diamond_sword 留在箱内（`01-custom-open.png`）。
- 2) 中文标题普通箱（`zh_CN`）：**PASS** — 识别 `title=箱子 key=container.chest`，`take apple` → `close no_eligible`，物品进入背包（`02/03` 截图）。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/STEALER/GUI overlay。
- `/tmp/nocturne-r4-fix/forge189-probe.jar` → `/tmp/p12-title-forge/game/mods/nocturne-probe.jar`，**442660 B**，sha256 `41d4a5de02b98fa13252b3f926c4772f88103f9f94b76dacb49cf34fa7b51ae1`（核实匹配）。
- 独立 game/state/存档副本；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；`/tmp/p12-title-forge/game/options.txt` 设为 `lang:zh_CN`（1.8.9 正确语言码；首次误写 `zh_cn` 时仍英文，重启用 `zh_CN` 后 UI/聊天/标题均中文）。
- 场景：y=100 平台，玩家 `(-26.5,101,282.5)` yaw0/pitch0；箱子放 `(-27,102,283)`（面前）。

## 1. 自定义名箱子（MyChest）
- 命令（中文回显）：
  - `/clear nocturnetest`
  - `/setblock -27 102 283 chest` → `方块已放置`
  - `/blockdata -27 102 283 {CustomName:"MyChest"}` → `方块数据更新为：{CustomName:"MyChest",x:-27,y:102,z:283,Items:[],id:"Chest",Lock:""}`
  - `/replaceitem block -27 102 283 slot.container.0 diamond_sword 1` → `将0号物品栏的物品替换为了1 * [钻石剑]`
  - `/tp nocturnetest -26.5 101 282.5 0 0`
- 状态：`stealer=false`、`stealerEnderChest=false` 等；`stealer=true` 后对 `(-27,102,283)` 右键（桌面指针 `(640,400)`）。
- 结果（`01-custom-open.png`）：GUI 标题显示 `MyChest`，diamond_sword 仍在箱内、玩家物品栏空、GUI 保持打开；日志窗口内 **0 条** `stealer menu open`/`chest`/`take`/`close`（自定义标题不被接受；未取物）；`confirm-mismatch`/`write_rejected`/`fault` 均为 0。
- 说明：首次尝试因测试输入未正确键入花括号导致 `Data tag parsing failed`，改用 wchord 输入 `{ } "` 后 `blockdata` 成功（回显完整 `CustomName:"MyChest"`）；最终证据为成功重试。

## 2. 中文标题普通箱（zh_CN）
- 命令：`/setblock -27 102 283 air`；`/setblock -27 102 283 chest`；`/replaceitem block -27 102 283 slot.container.0 apple 1`；`/clear nocturnetest`；`/tp nocturnetest -26.5 101 282.5 0 0`。
- 状态：`stealer=true`，右键打开。
- 关键日志（`forge-client.log` 20:55:10–11）：
  - `[Nocturne] stealer menu open rows=3 title=箱子 key=container.chest chestCount=1 invCount=0`
  - `[Nocturne] stealer chest slot=0 item=apple count=1`
  - `[Nocturne] stealer take slot=0 item=apple name=apple count=1 window=2`
  - `[Nocturne] stealer close reason=no_eligible chestCount=0 invCount=1`
- 截图：`02-chinese-after.png`（箱自动关闭）、`03-inv-chinese.png`（hotbar 末格获得 1 apple，HUD/中文 UI）；仅 1 次 take，无重复/丢失。

## 日志/清理/未覆盖
- `FATAL` 0、`Exception` 1（环境告警）、`world render unavailable` 0、无 `frames.jsonl`；无 `confirm-mismatch`/`write_rejected`/`fault`（自定义箱段与中文箱段均清空确认）。
- 已 `stealer=false`；`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`forge-client.log` 已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：自定义名仅测 ASCII `MyChest`（未测中文自定义名）；未测铁砧重命名路径；未测 en_us 普通箱回归（已有 R4 证据）；`zh_cn` 误码首轮未保留为新证据（改用 `lang:zh_CN` 正确码后完成测试）。

## 证据
`evidence/p12-stealer-title-2026-12-30/forge/`：
`summary.md`、`forge-client.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`00-main-menu.png`（zh_CN 主菜单）、`01-custom-open.png`、`02-chinese-after.png`、`03-inv-chinese.png`。
