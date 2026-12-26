# Phase 1 共享 KillAuraPresenter parity（1.21.1 / 1.21.2，2026-12-27）

## 配置
- 1.21.1：`probe.jar` 169423B（含 `KillAuraPresenter`/`KillAuraBindings`，旧 `KillAuraOverlay` 仍编译未实例化）+ 1.21.1 缓存 + `reference-1.21.1` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-kp1211/state`（session `ceb0817c-a42b-49e4-9e70-06b308bc8bbb`）；未设 `NOCTURNE_FRAMES`。
- 1.21.2：`probe.jar` 169420B（同结构）+ 1.21.2 缓存 + `/tmp/nocturne-1212-mapped` + 同存档 + quickplay + 临时 state `/tmp/p14-kp1212/state`（session `7ff78bde-a0d4-4055-8a04-e92a8eb1f4f0`）；未设 `NOCTURNE_FRAMES`。
- 两版本写 `state/runtime`（同 session UUID），request 关闭 HUD/names/worldEsp/worldTraj/worldOre/scaffold/stealer/invManager，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、三类目标 true、`killAura=true`；清空前方并 `/summon minecraft:zombie ~ ~ ~2`。

## 结果：两版本均 PASS（parity 一致）
- **1.21.1**：
  - `state/ack` 第二行 `active 79912695161464`（启用）/ `active 79930907016571`（测试中）；日志 `killaura state=active`。
  - `target id=296 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`；`attack id=296 before=20.0 after=20.0`；`damage id=296 health=19.06 → 16.06 → 15.059999 → 14.059999 → 13.059999 → 12.059999`；另召唤 `id=364` 与既有 `id=334` 受击。
  - `1211-killaura-esp.png`：燃烧僵尸周围可见粉色 ESP 框（粉色像素竖边 x=133..140、底边 y=148）；`1211-killaura-zombie.png` 为僵尸近战画面。
  - `killAura=false` 后 `killaura enabled=false`、`state=disabled`；`1211-killaura-disabled.png` 无僵尸/无粉框；ack 变回 `79967280921074`（无 active token）。
  - 工作目录 `/tmp/tmp.jqGlZxe2PD` 无 `frames.jsonl`；日志 443 行；无 tick/render unavailable/产品异常栈。
- **1.21.2**：
  - `state/ack` 第二行 `active 80054475757799`；日志 `killaura state=active`。
  - `target id=289 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`；`attack id=289 before=20.0 after=20.0`；`damage id=289 health=19.06 → 18.06 → … → 1.0599995 → 0.059999466`。
  - `1212-killaura-esp.png`：燃烧僵尸周围可见粉色 ESP 框（粉色像素竖边 x=131/163、横边 y=102）；`1212-killaura-zombie.png` 为僵尸近战画面。
  - `killAura=false` 后 `killaura enabled=false`、`state=disabled`；`1212-killaura-disabled.png` 无粉框；ack `80079451680208`（无 active token）。
  - 工作目录 `/tmp/tmp.G7lb6cfCfn` 无 `frames.jsonl`；日志 411 行；无 tick/render unavailable/产品异常栈。

## 未覆盖
- 玩家目标与动物目标（本次 MONSTER 及既有实体）；`killAuraEsp=false`；遮挡目标；CPS 精确测量；多目标切换；1.21.1/1.21.2 原生新建世界。

## 证据
`evidence/phase1-ka-parity-2026-12-27/`：`summary.md`、`1211-killaura-esp.png`、`1211-killaura-zombie.png`、`1211-killaura-disabled.png`、`1211-launch.log`、`1211-state-info.txt`、`1212-killaura-esp.png`、`1212-killaura-zombie.png`、`1212-killaura-disabled.png`、`1212-launch.log`、`1212-state-info.txt`。
