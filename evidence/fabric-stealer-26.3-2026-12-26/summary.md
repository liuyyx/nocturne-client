# Fabric 26.3 Stealer 真机验证（2026-12-26）

## 配置
- 新 `probe.jar` 12-26 17:25 构建（121991B，含 26.3 `StealerOverlay` 与共享 `nocturne.player.Stealer`）。
- 缓存 + `/tmp/p14-263/save` + `PROBE_QUICKPLAY=1` + 临时 state `/tmp/p14-st263/state`；写 `state/runtime` 为 request session UUID（`21efe5b8-1ea9-48f8-92f8-0f03d7583a9b`），再写请求关闭 HUD/names/worldEsp/worldTraj/worldOre/killAura/scaffold，置 `stealer=true`、`stealerEnderChest=false`。
- 进入世界后 `ack` 第二行 `idle ...`（`idle 48364070566595`）。

## 结果（PASS）
- 命令成功：`/setblock ~ ~1 ~1 minecraft:chest` → `Changed the block at 0, 5, 1`；`/item replace block ~ ~1 ~1 container.0 with minecraft:diamond_sword 1` → `Replaced 1 slot(s) at 0, 5, 1 with [Diamond Sword]`。
- 对准箱子右键（`--button right`）后日志：
  - `stealer menu open rows=3 title=Chest chestCount=1 invCount=0`
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 背包 0→1，界面自动关闭，快捷栏可见钻石剑（`01-menu-open-active.webp` 开箱瞬间、`02-after-take-closed.webp` 取后关闭）。
- `state/ack` 轮询记录 `idle → active → idle`（`active 48380786365226`，`ack-tokens.txt`）。
- 关闭测试：箱内放入 `iron_pickaxe`×1，右键开箱后 40ms 内置 `stealer=false`：日志 `stealer enabled=false`、`stealer stop reason=disabled chestCount=1 invCount=1`、`chest-after slot=0 item=minecraft.iron_pickaxe count=1`；未取物，箱子界面保持打开（`03-disabled-chest-open.webp`）。
- FrameLog 5931 行正常；无崩溃/异常栈，仅离线缺失可选资源 `NoSuchFileException` 告警（19 行）。

## 未覆盖
- 末影箱（`stealerEnderChest=true`）；大箱子（rows=6）；纯钻石等 `Kind.OTHER` 过滤（已在 1.21.11 验证）；装备评分比较与跳过；背包满（hasRoom=false）；连续多件取物；关闭后重复开箱状态。

## 证据
`evidence/fabric-stealer-26.3-2026-12-26/`：`summary.md`、`01-menu-open-active.webp`、`02-after-take-closed.webp`、`03-disabled-chest-open.webp`、`stealer-log.txt`、`ack-tokens.txt`、`frames.jsonl`、`launch.log`。
