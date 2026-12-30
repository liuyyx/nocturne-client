# P12.3 Stealer 自定义名/中文标题真机 - Fabric 1.21.1（2026-12-30）

## 结论
- 1) 自定义名箱子（`MyChest`）：**PASS** — 自定义名箱被拒绝，无 `stealer menu open`/`take`/`close`，GUI 保持打开且 diamond_sword 留在箱内（`01-custom-open.png`）。
- 2) 中文标题普通箱（`zh_cn`）：**PASS** — 识别 `title=箱子`（`key=container.chest`），`take apple` → `close no_eligible`，物品进入背包（`02/03` 截图）。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI overlay。
- `/tmp/nocturne-r4-fix/fabric/1.21.1/probe.jar` → `/tmp/p12-title-1211/probe.jar`，**296250 B**，sha256 `c7f236d5a9499b151000fd3e65283f8d89313fa8857f26d97b39ffecd0635eb9`（核实匹配）。
- 独立 save 副本 + 临时 state；固定 gameDir `/tmp/p12-title-1211/work` + `options.txt:lang:zh_cn`；运行 `KnotClient`（`--version 1.21.1`、`--quickPlaySingleplayer`、classpath `~/.cache/nocturne-fabric-p00/1.21.1`）。
- **环境说明**：fabric-p00 1.21.1 assets 缓存缺少 `minecraft/lang/zh_cn.json`（index 17 哈希 `de1ae476…` 对象不存在）；本次改用同版本完整缓存 `~/.cache/nocturne-forge-1.21.1/assets`（含该官方对象）并 `--assetIndex 17`，未伪造资源；聊天/UI/标题均实际显示中文（`已更改位于...`、`stealer menu open ... title=箱子`）。
- 场景：y=120 平台，玩家 `(0.5,121,0.5)` yaw0/pitch0；箱子放 `(0,122,1)`（面前）。

## 1. 自定义名箱子（MyChest）
- 命令（回显均为中文）：
  - `/clear @s`
  - `/setblock 0 122 1 minecraft:chest` → `已更改位于0, 122, 1的方块`
  - `/data merge block 0 122 1 {CustomName:'{"text":"MyChest"}'}` → `已修改位于0, 122, 1的方块数据`
  - `/item replace block 0 122 1 container.0 with minecraft:diamond_sword 1` → `已用[钻石剑]替换位于0, 122, 1的槽位`
- 状态：`stealer=false`、`stealerEnderChest=false` 等；`stealer=true` 后对 `(0,122,1)` 右键（桌面指针 `(640,400)`，右键事件）。
- 结果（`01-custom-open.png`）：GUI 标题显示 `MyChest`，diamond_sword 仍在箱内、玩家物品栏空、GUI 未被 Stealer 关闭；日志窗口内 **0 条** `stealer menu open`/`chest`/`take`/`close`（自定义标题不被接受；未取物）；`confirm-mismatch`/`write_rejected`/`fault` 均为 0。

## 2. 中文标题普通箱（zh_cn）
- 命令：`/setblock 0 122 1 minecraft:air`；`/setblock 0 122 1 minecraft:chest`；`/item replace block 0 122 1 container.0 with minecraft:apple 1`；`/clear @s`；`/tp @s 0.5 121 0.5 0 0`。
- 状态：`stealer=true`，右键打开。
- 关键日志（`launch.log` 20:47:45–46）：
  - `[Nocturne] stealer menu open rows=3 title=箱子 chestCount=1 invCount=0`
  - `[Nocturne] stealer chest slot=0 item=apple count=1`
  - `[Nocturne] stealer take slot=0 item=apple name=apple count=1 window=2`
  - `[Nocturne] stealer close reason=no_eligible chestCount=0 invCount=1`
- 截图：`02-chinese-after.png`（箱自动关闭）、`03-inv-chinese.png`（背包获得 1 apple）；仅 1 次 take，无重复/丢失。

## 日志/清理/未覆盖
- `FATAL` 0、`Exception` 2（离线环境 Narrator/资源告警）、`world render unavailable` 0、无 `frames.jsonl`；无 `confirm-mismatch`/`write_rejected`/`fault`。
- 已 `stealer=false`；`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json`/`launch.log` 已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：自定义名仅测 ASCII `MyChest` 单字面文本（未测中文自定义名/自定义名+普通箱混合场景）；未测铁砧重命名放置路径；未测 en_us 普通箱回归（已有 R4 证据）；未在原 fabric-p00 缺资源缓存下强测中文（已用完整 1.21.1 资源缓存完成真实中文测试，并记录限制）。

## 证据
`evidence/p12-stealer-title-2026-12-30/1211/`：
`summary.md`、`launch.log`、`launch.json`、`request`、`ack`、`runtime`、`latency.jsonl`、`01-custom-open.png`、`02-chinese-after.png`、`03-inv-chinese.png`。
