# 1.21.11 共享 StealerPresenter parity（2026-12-27）

- 当前 `1.21.11/probe.jar`（185858B，含 `StealerPresenter`/`StealerBindings`，旧 `StealerOverlay` 仍编译未实例化）；1.21.11 缓存（Java 21、assets 29）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-stp12111/state`（session `68dc11c1-909f-4f5e-b05a-d635c747af4d`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue 入世 `(1.5,82,7.5)`。
- 写 `state/runtime`（同 session UUID），request 关闭 HUD/世界层/模块，置 `stealer=true`、`stealerEnderChest=false`；`/setblock ~ ~1 ~1 minecraft:chest`（`Changed the block at 1, 83, 8`）、`/item replace block ~ ~1 ~1 container.0 with minecraft:diamond_sword 1`（`Replaced a slot at 1, 83, 8 with [Diamond Sword]`）、`/tp @s ~ ~ ~ 0 0` 后右键开箱。
- **结果：PASS**
  - 日志：`stealer menu open rows=3 title=Chest chestCount=1 invCount=0` → `stealer chest slot=0 item=minecraft.diamond_sword count=1` → `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1` → `stealer close reason=no_eligible chestCount=0 invCount=1`。
  - 背包 0→1、界面自动关闭：`12111-after-take-closed.png` 快捷栏末槽见钻石剑（取物在 0.15s 内完成，`12111-menu-open-active.png` 已为关闭后画面，开箱过程由日志确认）。
  - `state/ack` 轮询记录 `idle → active → idle`（`12111-state-info.txt`）。
  - 关闭测试：箱内放 emerald 后右键开箱并置 `stealer=false` → 日志 `stealer enabled=false`；`12111-disabled-chest-open.png` 显示 Chest 界面 emerald 仍在箱内、背包有钻石剑（未取物）。本次禁用生效早于菜单扫描，未输出 `stop reason=disabled` 行（1.21.1 已覆盖该行）。
  - 工作目录 `/tmp/tmp.SeguxXKuz1` 无 `frames.jsonl`；日志 302 行；无 `world tick unavailable`/`world render unavailable`/产品异常栈。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；纯钻石等 `Kind.OTHER` 过滤；装备评分比较；背包满；连续多件取物；禁用时菜单已打开触发 `stop reason=disabled` 的日志行；1.21.11 原生新建世界。

## 证据
`evidence/phase1-stealer-parity-2026-12-27/`：`12111-parity.md`、`12111-menu-open-active.png`、`12111-after-take-closed.png`、`12111-disabled-chest-open.png`、`12111-launch.log`、`12111-state-info.txt`。
