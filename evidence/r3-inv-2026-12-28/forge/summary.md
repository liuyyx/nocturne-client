# Forge 1.8.9 R3 Stealer/InvManager 共享 Presenter 真机验证（2026-12-28）

## 结论
- **共享路径注册：PASS** — 启动日志 `[nocturne.Probe:init:280] stealer registered`、`[nocturne.Probe:init:320] invmanager registered`（`settings != null` 共享 Presenter 分支）；未设置 `NOCTURNE_STEALER`/`NOCTURNE_INVMANAGER`，日志无 `StealerOverlay:`/`InvManagerOverlay:` 旧路径，无重复 tick/双份日志。
- **Stealer：PASS（共享 StealerBindings/StealerPresenter，普通箱）**
  - 空箱：`stealer menu open rows=3 title=Chest key=container.chest chestCount=0 invCount=0` → `stealer close reason=no_eligible chestCount=0 invCount=0`。
  - 放 diamond_sword 后：`menu open rows=3 title=Chest key=container.chest chestCount=1 invCount=0`、`stealer chest slot=0 item=sworddiamond count=1`、`stealer take slot=0 item=sworddiamond name=sworddiamond count=1 window=2`、`close reason=no_eligible chestCount=0 invCount=1`（`01-stealer-take.png`；注：1.8.9 该旧物品名显示 `sworddiamond`，实际为 Diamond Sword）。
  - 关闭 `stealer=false`：`stealer enabled=false`；放 apple 于箱中，开箱无任何 stealer/take 日志；重新 `stealer=true` 开箱 → `menu open ... chestCount=1 invCount=33`、`stealer chest slot=0 item=apple count=1`、`stealer take slot=0 item=apple name=apple count=1 window=5`、`close reason=no_eligible chestCount=0 invCount=34`（`02-stealer-disabled-open.png`、`05-stealer-enabled-after-disabled.png`），证明禁用期间未取物。
  - runtime/ack：请求 `stealer 34 true` 后 ack 第 2 行 `idle`（无箱开时）；全局无 `stealer active` 采样行但 runtime token 由 Presenter 上报。
- **InvManager：PASS（共享 InvManagerBindings/InvManagerPresenter）**
  - hotbar.0 dirt×5；`slot.inventory.0..3` = dirt10 / diamond5 / dirt10 / stone3；`invManagerDelay=50`、`invManager=true`，按 E 打开背包：
    - `invmanager enabled=true`、`invmanager menu open invCount=33`
    - `before slot=0 dirt:0 count=5`、`slot=9 dirt:0 count=10`、`slot=10 diamond:0 count=5`（日志显示 `item=diamond:0`）、`slot=11 dirt:0 count=10`、`slot=12 stone:0 count=3`
    - `invmanager plan moves=3 clicks=7 invCount=33`
    - `move index=1/3 clicks=2 slots=11,9`、`move index=2/3 clicks=3 slots=12,10,12`、`move index=3/3 clicks=2 slots=12,11`
    - `sorted moves=3 clicks=7 invCount=33`、`clean invCount=33`
    - `after slot=0 dirt:0 count=5`（hotbar 不变）、`slot=9 dirt:0 count=20`、`slot=10 stone:0 count=3`、`slot=11 diamond:0 count=5`（合并正确；`03-invmanager-sorted.png`）
  - 保持背包打开时 `invManager=false` → `invmanager enabled=false`、`invmanager stop reason=disabled`（ack `invManager 39 false`；`04-invmanager-disabled.png`）；随后关闭/重开背包无新 plan/move/sorted（总计 plan=1、move=3、sorted=1、无重复写入）。关闭前 ack `invManager 38 true | active`。
- **日志/异常**：所有 stealer/invmanager 业务日志来源分别为 `StealerBindings:info` / `InvManagerBindings:info`（无旧路径双写）；无 `confirm-mismatch`/fault/`write_rejected`；`FATAL` 0、`Exception` 0、`world render unavailable` 0；无 `frames.jsonl`。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`（先 stop 清理；未提交/未改源码）；产品 jar `/tmp/nocturne-r3-inv/forge-game/mods/nocturne-probe.jar`，**376522 B**，2026-12-28 23:38:03，sha256 `e5ecdc1a9471207f499fb689bd907304ff41677e2fdf559e00b692191b0cfaac`；临时 state/game `/tmp/r3inv/forge`，存档副本 `新的世界`；无 `NOCTURNE_STEALER`/`NOCTURNE_INVMANAGER`/FRAMES/FIXTURE。
- 场景：`/gamemode 0`、`/difficulty 0`，玩家 `(0.5,101,0.5)`，平台 stone `(0/1,100,0/1)`，箱子 `(0,102,2)`（普通单箱）；入世后杀 GUI，state/request 串行；`stealer=true/false`、`invManager=true/false`。
- 游戏/GUI 已关闭、隔离桌面已停止（`state: stopped`），无残留进程。

## 证据
`evidence/r3-inv-2026-12-28/forge/`：
`summary.md`、`forge-client.log`、`game.log`、`gui.log`、`ack`、`request`、`runtime`、`latency.jsonl`、`overlay-key`、`launch.json`、`01-stealer-take.png`、`02-stealer-disabled-open.png`、`03-invmanager-sorted.png`、`04-invmanager-disabled.png`、`05-stealer-enabled-after-disabled.png`。

## 未覆盖
- 未测大箱/末影箱/中英文标题（locale）；仅普通单箱英文标题 `Chest`。
- 未采样 `stealer active`（仅 ack `idle` 与日志/inv 变化确认）；未测多物品/满包/窗口快速切换。
- 未测 legacy `settings==null` + `NOCTURNE_STEALER=1`/`NOCTURNE_INVMANAGER=1` 路径（时间盒跳过）。
- 第一次放置 diamond_sword 因 1.8.9 聊天 `_` 输入失败（`minecraft:diamond-sword` 报错）后改用 wchord 成功；非产品问题。
