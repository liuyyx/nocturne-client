# C. hud-keybinds.conf 结果

1. 初始 state 无 `hud-keybinds.conf`，默认 HUD 显示 Menu RSHIFT / HUD editor F7 / Language F9（`03-world-loaded.webp`）。
2. 写入自定义文件（仅含 `editor F8`、`attack Attack G`），重启产品进入世界：`C1-custom-keybinds-2.webp` 显示 HUD editor F8、Attack G、Menu RSHIFT、Language F9。→ 自定义绑定生效；menu 跟随 overlay-key（RSHIFT）；缺失的 language 补默认 F9。PASS。
3. 编辑器：按 F7 打开（`C2-editor-open.webp`），再按 F7 保存（`C3-editor-saved.webp`）。日志出现 `hud editor open` / `hud editor saved`；生成 `hud.conf` 并更新 `hud-keybinds.conf`（保留 editor F8、attack G，并写入 menu RSHIFT、language F9）。存档：`C-hud-keybinds.conf`、`C-hud.conf`。
4. 再次重启进入世界：`C6-restart-world-keybinds.webp` 仍显示 HUD editor F8 / Attack G / Menu RSHIFT / Language F9。→ 重启保留。PASS。
5. 偏差记录：产品 HUD 编辑器只支持布局拖拽/保存（保存时写回当前 keybinds），没有重绑定按键的 UI；F7 开关在代码中硬编码，不随 keybinds 的 editor 值变化（显示 F8 但实际仍需按 F7）。自定义改键通过直接编辑 `hud-keybinds.conf` 验证。
