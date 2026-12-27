# P12.3 末影箱实际取物 / Scaffold yaw0 精确坐标（Fabric 26.3，2026-12-27）

## 结论
- **Stealer 末影箱实际物品：PASS** — 通过 `/item replace entity @s enderchest.0 with minecraft:diamond_sword 1` 放入末影箱；`stealerEnderChest=true` 时日志 `menu open rows=3 title=Ender Chest chestCount=1 invCount=0`（`chestCount` 为容器内物品数，非格数），`take slot=0 diamond_sword count=1`，`close no_eligible chestCount=0 invCount=1`；背包 `HAS_SWORD`、末影箱无残留（无 `ENDER_HAS_SWORD`）；再次打开空末影箱 `chestCount=0` 并 `close no_eligible`。
- **Scaffold yaw0 精确坐标：PASS（清除 y=100 阻挡后）** — 宽平台 y=99 已建；首次 `/tp @s 0.5 100 0.5 0 0` 后 Pos 被碰撞推到 `[-0.4144285483924013, 100.0, 0.08001883286895536]`、Rotation `[0.0, 0.0]`（两次读取一致）；清除 `(0,100,0)` 实体方块后重试，Pos `[0.5,100.0,0.5]`、Rotation `[0.0,0.0]`，日志 `scaffold place x=0 y=99 z=1 slot=0 before=64 after=64 ok=true placed=1`，`placed_yaw0` 确认 stone；关闭后 `SelectedItemSlot` 恢复 2。
- **状态/日志/清理：PASS**。

## 环境
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；先停止残留桌面/进程；不提交 git。
- 26.3 `probe.jar`（198553B，sha256 `2d807e30ceb4dea9…`）；缓存 + `/tmp/phase1-263-trajfix/save`（1.21.11 reference 副本）复制到 `/tmp/phase1-263-ender-yaw0/save`，26.3 升级加载；临时 state `/tmp/phase1-263-ender-yaw0/state`；未设 `NOCTURNE_FRAMES`/`NOCTURNE_FIXTURE`。
- 本次未启动 GUI，使用游戏 + state/request（runtime 会话 `44444444-5555-6666-7777-888888888888`）；`ack`/`runtime` 正常。

## 1. Stealer 末影箱实际物品
- 设置：`stealerEnderChest=true`；`stealer=false`；`/clear @s`；`/item replace entity @s enderchest.0 with minecraft:diamond_sword 1`（日志 `Replaced 1 slot(s) ... [Diamond Sword]`）；玩家 `(0.5,4,0.5)`；`/setblock 0 5 1 minecraft:ender_chest`。
- 打开末影箱（`01-enderchest-open.png`）后 `stealer=true`，日志（14:36:32–33）：
  - `stealer enabled=true`
  - `stealer menu open rows=3 title=Ender Chest chestCount=1 invCount=0`（实际持有 1 件物品，chestCount=1）
  - `stealer chest slot=0 item=minecraft.diamond_sword count=1`
  - `stealer take slot=0 item=minecraft.diamond_sword name=minecraft.diamond_sword count=1 window=1`
  - `stealer close reason=no_eligible chestCount=0 invCount=1`
- 验证：`/execute if items entity @s container.* minecraft:diamond_sword run say HAS_SWORD` -> `HAS_SWORD`；`enderchest.*` 无输出（`ENDER_HAS_SWORD` 计数 0）；`02-enderchest-taken.png`。
- 再次打开空末影箱（14:36:37）：`menu open rows=3 title=Ender Chest chestCount=0 invCount=1` -> `close reason=no_eligible chestCount=0 invCount=1`（`03-enderchest-empty.png`）；`stealer=false`（`stealer enabled=false`），无刷物品/异常。

## 2. Scaffold yaw0 精确坐标
- 平台：`/fill -2 99 -2 2 99 2 minecraft:stone` -> `Successfully filled 25 block(s)`；`/tp @s 0.5 100 0.5 0 0`。
- **首次偏差**：`/data get entity @s Pos` 读回 `[-0.4144285483924013d, 100.0d, 0.08001883286895536d]`，`Rotation` `[0.0f, 0.0f]`；0.8s 后再次读取完全相同（稳定，非鼠标/持续漂移）。`(0,100,0)` 存在实体方块，玩家传送进该位置后被碰撞推出；`/setblock 0 100 0 minecraft:air` 日志 `Changed the block at 0, 100, 0`。
- **重试**：再次 `/tp @s 0.5 100 0.5 0 0`，Pos `[0.5d, 100.0d, 0.5d]`、Rotation `[0.0f, 0.0f]`（0.8s 后一致）；`/setblock 0 99 1 minecraft:air` 清空目标；`hotbar.0=stone 64`、`hotbar.2=stick 1`，选中槽 2。
- `scaffold=true`：日志（14:37:37）`scaffold enabled=true`、`state=active`、`scaffold place x=0 y=99 z=1 slot=0 before=64 after=64 ok=true placed=1`；`/execute if block 0 99 1 minecraft:stone run say placed_yaw0` -> `placed_yaw0`；截图 `04-scaffold-yaw0.png`。
- `scaffold=false`：`enabled=false`、`state=disabled`；`/data get entity @s SelectedItemSlot` -> `2`（恢复原槽）；截图 `05-scaffold-disabled-slot-restored.png`。

## 状态/日志/清理
- 最终 `ack`：`1 44444444-5555-6666-7777-888888888888 scaffold 8 false`；`runtime` 同会话；`request`/`ack`/`runtime`/`latency.jsonl` 已保存。
- 未设 `NOCTURNE_FRAMES`，无 `frames.jsonl`。
- 无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`/`FATAL`；Exception 34/ERROR 9 为旧 reference 存档升级序列化、离线资源等既有告警；另有 1 条测试脚本请求协议拒绝日志 `Unsupported version or invalid setting`（14:36:39，非产品功能异常，后续请求正常）。
- 游戏已关闭、隔离桌面已停止，无残留。

## 未覆盖/说明
- 本次未启动 GUI `--overlay`（游戏直连 state/request）。
- 末影箱仅验证单件 diamond_sword；未测多物品/满末影箱/关闭末影箱开关切换。
- Scaffold 仅验证 yaw0 精确落点；首次失败根因为 `(0,100,0)` 场景实体方块碰撞，不是 Scaffold 逻辑缺陷；未复测其他 yaw/延迟/黑名单。

## 证据
`evidence/phase1-263-enderchest-yaw0-2026-12-27/`：
`summary.md`、`launch.log`、`01-enderchest-open.png`、`02-enderchest-taken.png`、`03-enderchest-empty.png`、`04-scaffold-yaw0.png`、`05-scaffold-disabled-slot-restored.png`、`request`、`ack`、`runtime`、`latency.jsonl`。
