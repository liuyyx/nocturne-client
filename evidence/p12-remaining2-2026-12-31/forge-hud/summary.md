# P12.3 HUD 编辑器非法配置与其他组件缩放 - Forge 1.8.9（2026-12-31）

## 结论:PASS（非法/缺失配置回退合理；Target/Inventory 缩放保存成功；Keystrokes 因重叠未生效记为未覆盖）
- 重启加载含缺失组件/越界尺寸/重复层序的 `hud.conf` 与非法 editor 键的 `hud-keybinds.conf` 不崩溃：editor 键非法 `NotAKey` 回退 F7，F7 正常打开/保存，F8 无崩溃；缺失组件补默认、越界值 clamp。
- 之后成功对 **Target**（116×30→**128×44**）与 **Inventory**（140×64→**128×52**）做右下角缩放并 Ctrl+S 写入 `hud.conf`。

## 环境/构建
- 严格仅隔离桌面 `mcp-niri_cua_isolated`；清理残留；不提交；无 FRAMES/FIXTURE/GUI。
- 复用当前重建 jar `/tmp/p12-rem2-forge/game/mods/nocturne-probe.jar`（**442660 B**，sha256 `80a69a0a34e8d87284e598dbb14a1dd21d0ba7fec3ae481936af024cc915ae3f`）→ `/tmp/p12-rem2-forge-hud/game/mods/`；独立 game/state/存档副本；`probe/forge189/run.sh --product` + `NOCTURNE_SOFTWARE_GL=1`。

## 非法/缺失配置场景与重启结果
- 预置 `/tmp/p12-rem2-forge-hud/state/hud.conf`：
  ```
  nocturne-hud 1
  viewport 416 248
  item target_hud 8 8 116 30 1 5
  item array_list 999 999 10 10 1 5   # 越界 x/y/w/h + 与 target 重复 z=5；其余组件缺失
  ```
- 预置 `hud-keybinds.conf`：`bind editor HUD editor NotAKey`（其余 menu RSHIFT/language F9 正常）。
- 重启日志：
  - `[Nocturne] hud editor key invalid=NotAKey fallback=F7`
  - `[Nocturne] hud layout loaded /tmp/p12-rem2-forge-hud/state/hud.conf`
  - F7 打开 `hud editor open`；F8 按下无崩溃/无异常（`01b-after-f8.png`）；保存 `hud saved`。
- 回退/加载结果（`hud.conf`）：缺失的 keybinds/keystrokes/potion/notifications/inventory 补默认；array_list 越界 w/h 被 clamp 为最小 **56×24**，x/y 被 clamp 至右下 `348,212`（最终保存值，因初始 clamp/操作后位置）；重复 z 被保留但无崩溃；target 保持 8,8,116,30。截图 `01-invalid-editor.png` 显示 HUD 编辑器与提示 F7 save；底部 HUD Keybinds 面板仍显示 `HUD editor NotAKey`（显示文本未随 fallback 更新），但实际 F7 已可打开。

## 其他组件拖动/缩放保存（坐标公式 screen_x=mx*3, screen_y=my*3+2）
- **Target**（x8,y8,w116,h30；handle mx116..123,my30..37）：按 (360,104) 保持 0.35s → 3 步至 (396,140) → Ctrl+S；结果 `target_hud 8 8 128 44 1 6`（**116×30→128×44**，+12 逻辑宽、高 42 snap4→44；z=6 因选中 raise）。
- **Inventory**（x8,y104,w140,h64；handle mx140..147,my160..167）：按 (432,494) 保持 0.35s → 3 步至 (396,458) → Ctrl+S；结果 `inventory_hud 8 104 128 52 1 7`（**140×64→128×52**，-12/-12）；截图 `04-inventory-resized.png`。
- **Keystrokes（未覆盖/未生效）**：默认 x336,y182,w72,h58 与 clamp 到 `348,212,56,24` 的 array_list 重叠，按 (1212,710)→(1176,674) 实际命中 array_list（z5）并拖动到 `348,212`，未改变 keystrokes 尺寸（仍 72×58）；`02-resized.png`/`04` 记录实际。
- 最终保存 `hud.conf`：viewport 416 248；keybinds 8,44,96,54 z1；keystrokes 336,182,72,58 z2；potion_hud 138,8,140,42 z3；notifications 133,54,150,66 z4；array_list 348,212,56,24 z5；target_hud 8,8,128,44 z6；inventory_hud 8,104,128,52 z7；日志多次 `hud saved /tmp/p12-rem2-forge-hud/state/hud.conf`；F7 退出后再打开 `03-reopen.png` 正常。
- 日志：无 confirm-mismatch/write_rejected/fault；`FATAL` 0、`Exception` 0、`world render unavailable` 0、无 `frames.jsonl`。

## 清理/未覆盖
- `forge-client.log`/`game.log`/`hud.conf`/`hud-keybinds.conf`/`request`/`ack`/`runtime`/`latency.jsonl`/`launch.json` 及 `01`/`01b`/`02`/`03`/`04` 截图已保存；游戏与隔离桌面已停止，无残留；未提交。
- 未覆盖：Keystrokes 缩放因与非法 array_list 重叠未生效；未测 Notifications 缩放；最终保存后未做第二次冷重启（仅 F7 重开验证）；`hud-keybinds.conf` 的 NotAKey 仅验证 editor 键 F7 回退，HUD Keybinds 文本未刷新为 F7。

## 证据
`evidence/p12-remaining2-2026-12-31/forge-hud/`：
`summary.md`、`forge-client.log`、`game.log`、`hud.conf`、`hud-keybinds.conf`、`request`、`ack`、`runtime`、`latency.jsonl`、`launch.json`、`01-invalid-editor.png`、`01b-after-f8.png`、`02-resized.png`、`03-reopen.png`、`04-inventory-resized.png`。
