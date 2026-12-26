# Phase 1 共享 StealerPresenter parity（1.21.1 / 1.21.2，2026-12-27）

## 配置
- 1.21.1：`probe.jar` 186196B（含 `StealerPresenter`/`StealerBindings`，旧 `StealerOverlay` 仍编译未实例化）+ 1.21.1 缓存 + `reference-1.21.1` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-stp1211/state`（session `0cbb08bd-c81c-4d57-90b3-3822c69656d0`）；未设 `NOCTURNE_FRAMES`。
- 1.21.2：`probe.jar` 186196B（同结构）+ 1.21.2 缓存 + `/tmp/nocturne-1212-mapped` + 同存档 + quickplay + 临时 state `/tmp/p14-stp1212/state`（session `28e0a7b9-3c05-4098-a5cc-07694ba5ec32`）；未设 `NOCTURNE_FRAMES`。
- 两版本写 `state/runtime`（同 session UUID），request 关闭 HUD/世界层/模块，置 `stealer=true`、`stealerEnderChest=false`；`/setblock ~ ~1 ~1 minecraft:chest`、`/item replace block ~ ~1 ~1 container.0 with minecraft:diamond_sword 1`、`/tp @s ~ ~ ~ 0 0` 后右键开箱。

## 结果：两版本均 PASS（parity 一致）
- **1.21.1**（玩家 `(10.5,76,5.5)`，箱 `(10,77,6)`）：
  - 日志：`stealer menu open rows=3 title=Chest chestCount=1 invCount=0` → `chest slot=0 item=minecraft.diamond_sword count=1` → `take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1` → `close reason=no_eligible chestCount=0 invCount=1`；背包 0→1、界面自动关闭（`1211-menu-open-active.png`、`1211-after-take-closed.png` 快捷栏末槽见钻石剑）。
  - `state/ack` 轮询记录 `idle → active → idle`（`/tmp/stp1211-ack.txt`）。
  - 关闭：`stealer=false` 后日志 `stealer enabled=false`、`stealer stop reason=disabled chestCount=0 invCount=2`；随后在禁用状态开箱（箱内 emerald）未取物，`1211-disabled-chest-open2.png` 显示 Chest 界面 emerald 仍在箱内、背包有钻石剑/铁镐。
  - 工作目录 `/tmp/tmp.5ZNFtd7IFK` 无 `frames.jsonl`；日志 414 行；无 tick/render unavailable/产品异常栈。
- **1.21.2**（玩家 `(-9.5,72,-4.5)`，箱 `(-10,73,-4)`）：
  - 日志：`stealer menu open rows=3 title=Chest chestCount=1 invCount=0` → `take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1` → `close reason=no_eligible chestCount=0 invCount=1`；背包 0→1、界面自动关闭（`1212-menu-open-active.png`、`1212-after-take-closed.png`）。
  - `state/ack` 轮询记录 `idle → active → idle`（`1212-state-info.txt`）。
  - 关闭：`stealer=false` 后日志 `stealer enabled=false`；禁用状态开箱（emerald）未取物，`1212-disabled-chest-open2.png` 显示 Chest 界面 emerald 仍在箱内、背包有钻石剑。（本次禁用时箱子已关闭，故未触发 `stop reason=disabled` 行；1.21.1 已覆盖该行。）
  - 工作目录 `/tmp/tmp.L8NGtWq5Id` 无 `frames.jsonl`；日志 394 行；无 tick/render unavailable/产品异常栈。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；纯钻石等 `Kind.OTHER` 过滤；装备评分比较；背包满；连续多件取物；1.21.2 禁用时箱子保持打开触发 `stop reason=disabled` 的日志行；原生新建世界。

## 证据
`evidence/phase1-stealer-parity-2026-12-27/`：`summary.md`、`1211-menu-open-active.png`、`1211-after-take-closed.png`、`1211-disabled-chest-open2.png`、`1211-launch.log`、`1211-state-info.txt`、`1212-menu-open-active.png`、`1212-after-take-closed.png`、`1212-disabled-chest-open2.png`、`1212-launch.log`、`1212-state-info.txt`。
