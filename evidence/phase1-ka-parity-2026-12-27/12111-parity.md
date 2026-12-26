# 1.21.11 共享 KillAuraPresenter parity（2026-12-27）

- 当前 `1.21.11/probe.jar`（168976B，含 `KillAuraPresenter`/`KillAuraBindings`，旧 `KillAuraOverlay` 仍编译未实例化）；1.21.11 缓存（Java 21、assets 29）+ `reference-1.21.1` 降级副本 + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-kp12111/state`（session `cbe4edcf-3d62-45bc-9358-f8b2778bb1d9`）；**未设 `NOCTURNE_FRAMES`**；Welcome→Continue 入世 `(6.5,88,0.5)`。
- 写 `state/runtime`（同 session UUID），request 关闭 HUD/names/worldEsp/worldTraj/worldOre/scaffold/stealer/invManager，置 `killAuraEsp=true`、`killAuraRange=4`、`killAuraCps=12`、三类目标 true、`killAura=true`；`/fill ~-3 ~ ~-2 ~3 ~4 ~5 minecraft:air` 清空 12 格并 `/summon minecraft:zombie ~ ~ ~2`。
- **结果：PASS**
  - `state/ack` 第二行 `active 80284165537812`（启用）/ `active 80293871016550`（测试中）；日志 `killaura state=active`。
  - `killaura target id=442 category=MONSTER health=20.0 distance=1.699999988079071 candidates=1 esp=CIRCLE`；`attack id=442 before=20.0 after=20.0`；`damage id=442 health=19.06 → 18.688799`；后续重测 `id=528` 被攻击并降至 `0.5317011`；`target cleared id=442`/`id=528`。
  - `12111-killaura-esp.png`：燃烧僵尸周围可见粉色 ESP 框（混合 alpha 0x4c 较淡；粉色像素竖边 x≈146/187、横边 y≈84/161）；`12111-killaura-zombie.png` 为近战画面。
  - `killAura=false` 后 `killaura enabled=false`、`state=disabled`；`12111-killaura-disabled.png` 无僵尸/无粉框；ack 变回 `80354859397901`（无 active token）。
  - 工作目录 `/tmp/tmp.3nSJ2U9U9T` 无 `frames.jsonl`；日志 357 行；无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/产品异常栈。

## 未覆盖
- 玩家目标与动物目标（本次 MONSTER 及既有实体）；`killAuraEsp=false`；遮挡目标；CPS 精确测量；多目标切换；1.21.11 原生新建世界。

## 证据
`evidence/phase1-ka-parity-2026-12-27/`：`12111-parity.md`、`12111-killaura-esp.png`、`12111-killaura-zombie.png`、`12111-killaura-disabled.png`、`12111-launch.log`、`12111-state-info.txt`。
