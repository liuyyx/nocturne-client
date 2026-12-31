# P12.3 末影箱多组 + Stealer 其他物品/英文标题真机 - Forge 1.8.9（2026-12-31）

## 结论
- 1) 末影箱多组/不可堆叠：**PASS**（默认 usefulOnly 下 sword/apple40/apple30 取入合并 64+6、不可堆叠 sword 正确；iron_ingot×5 非有用物品按预期留箱，与 Fabric 相同）。
- 2) 普通箱 emerald/iron_pickaxe/diamond_sword + 英文 `Chest` + 自定义名 `MyChest` + 禁用后不取：**PASS（按 usefulOnly 只取 gear；emerald 未取，实际记录）**。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 因 /tmp 旧 Forge jar 已清理，使用当前源码 `NOCTURNE_BUILD_ONLY=1 bash probe/forge189/run.sh --product` 重建到 `/tmp/p12-rem2-forge/game/mods/nocturne-probe.jar`，**442660 B**，sha256 `80a69a0a34e8d87284e598dbb14a1dd21d0ba7fec3ae481936af024cc915ae3f`。
- 独立 game/state/存档副本（`新的世界` 复制为 Reference）；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`；进入世界后 creative、tp y151、再铺 y150 地板（首次未传送到位时 setblock 因 chunk 未加载返回 `Cannot place block outside of the world` 且角色坠落；已恢复并重建平台后重测，最终日志/证据为之后的有效运行）；survival+resistance，tp `(0.5,151,0.5) yaw0`。

## 1. 末影箱多组/不可堆叠（PASS，默认 usefulOnly）
- `/clear nocturnetest`；`/setblock 0 152 1 ender_chest`；`/replaceitem entity nocturnetest slot.enderchest.0 diamond_sword 1`、`.1 apple 40`、`.2 apple 30`、`.3 iron_ingot 5`（回显 slots 200–203）；`stealerEnderChest=true`、`stealer=true`；右键。
- 日志（`forge-client.log` 19:27:54–55）：
  - `stealer menu open rows=3 title=Ender Chest key=container.enderchest chestCount=76 invCount=0`
  - `chest slot=0 sworddiamond 1 / slot=1 apple 40 / slot=2 apple 30 / slot=3 ingotiron 5`
  - `take slot=0 sworddiamond 1`、`take slot=1 apple 40`、`take slot=2 apple 30`
  - `close reason=no_eligible chestCount=5 invCount=71`
  - `chest-after slot=3 ingotiron 5`（未取）
- `02-ender-inventory.png`：apple×6、apple×64、diamond_sword（71 件）；iron_ingot 留箱。原因与 Fabric 相同：默认 `Stealer.Config.usefulOnly=true`，iron_ingot 为 OTHER 非有用物品，按产品语义预期留箱；非写入/合并错误。

## 2. Stealer 其他物品/英文标题/自定义名/禁用（PASS）
- 普通箱（`/setblock 0 152 1 chest`）：slot0 emerald×2、slot1 iron_pickaxe×1、slot2 diamond_sword×1；`stealerEnderChest=false`、`stealer=true`；右键。
  - 日志：`stealer menu open rows=3 title=Chest key=container.chest chestCount=4 invCount=0`（英文标题正常识别）；`chest slot=0 emerald 2 / slot=1 pickaxeiron 1 / slot=2 sworddiamond 1`；`take slot=1 pickaxeiron` → `take slot=2 sworddiamond`；`close reason=no_eligible chestCount=2 invCount=2`；`chest-after slot=0 emerald 2`。
  - `04-items-inventory.png`：热键栏 iron_pickaxe + diamond_sword（2 件）；emerald 留箱（非 gear/有用物品被跳过，符合 usefulOnly 逻辑，评分仅对有用物品取）。
- 自定义名箱：`/replaceitem block 0 152 1 slot.container.0 diamond_sword 1` + `/blockdata 0 152 1 {CustomName:"MyChest"}`（回显 `Block data updated to: {CustomName:"MyChest"...}`）；`stealer=true` 右键：**无任何 stealer 日志/不取物**；`05-custom-chest.png` 显示 GUI 标题 `MyChest`，钻石剑仍在箱内。
- 禁用：`stealer=false`；普通箱放 apple×1，右键：**无 stealer 日志/不取物**；`06-disabled.png` 显示 `Chest` 内 apple 保留。
- 全程无 `confirm-mismatch`/`write_rejected`/`fault`；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 清理/未覆盖
- `forge-client.log`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `01`–`06` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：**未测试 `usefulOnly=false` 配置**（默认 usefulOnly 下 emerald/iron_ingot 非有用物品留箱为预期）；未走铁砧重命名路径（用 `/blockdata {CustomName:"MyChest"}` 成功）；首轮 chunk 未加载/角色坠落的无效尝试已用重试覆盖，最终证据为 19:27–19:28 有效日志/截图。

## 证据
`evidence/p12-remaining2-2026-12-31/forge/`：
`summary.md`、`forge-client.log`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01-ender-after.png`、`02-ender-inventory.png`、`03-items-after.png`、`04-items-inventory.png`、`05-custom-chest.png`、`06-disabled.png`。
