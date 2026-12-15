# P08 · 旧配置导入与安全写入（P08.1 待接入；不签 P08）

范围：Linux 本机，新 `gui` 配置与界面布局。P07 的 1920×1080/2560×1440 与 150%/200% 矩阵尚未测，按计划不签 P08；本轮只完成 08.2/08.3。

## 08.2 PASS · 旧 v1 导入新配置

工具：`nocturne-gui --import-v1 <modules.json> [--apply]`（默认只预览），状态目录用 `NOCTURNE_GUI_STATE`，写入新位置 `gui.conf`；旧源文件永不修改。工具实现在 `gui/src/import.rs`。

| 旧字段 | 新字段 | 分类 | 规则 |
|---|---|---|---|
| `modules.NameTags.enabled` | `names` | 已迁移 | 布尔原样 |
| `modules.NameTags.values.scale` | `nameScale` | 单位转换 | ×100，限制 50..200，并对齐目标滑条步长 5 |
| `modules.NameTags.bind` | 无 | 明确排除 | 旧模块热键语义不同，仅报告 |
| `modules.NameTags.values.showOwn` | 无 | 明确排除 | 仅报告 |
| 其他 `NameTags`/`values`/`modules`/根字段 | 不写入 | 未知保留 | 仅报告，源文件保持原样 |

六组样本与证据（[`08.2/`](08.2/)）：

1. 正常样本：`normal-preview.txt` 只预览不建目标；`normal-apply.txt` 写入 `names true / nameScale 150`，`normal.conf` 保留其余默认值；`source.sha256` 校验源文件未变。
2. 未知键样本：`unknown-apply.txt` 报告 `extra`、`TargetHud`、`profile`、`rainbow`、`bind`、`showOwn`；`unknown.conf` 不包含未知字段值。
3. 配置损坏：`corrupt.log` 返回 1，不创建目标。
4. 未来版本：旧样本 `version: 2` 在 `future-version.log` 返回 1；目标配置 `nocturne-ui 2` 在 `future-target.log` 返回 1，目标哈希不变（`future-target-check.txt`）。
5. 只读目录：目标目录 `chmod 555` 时 `read-only.log` 返回 1（`Permission denied`），旧目标哈希不变（`read-only-check.txt`）。
6. 重复导入：`normal-repeat.txt` 输出 `no changes`，目标哈希不变（`repeat-check.txt`）。

## 08.3 PASS · 安全退出与写入失败

`gui/src/config.rs` 提供共享 `write_atomic`：写同目录 `.new` 临时文件、`sync_all`、原子 `rename`、同步父目录；失败清理临时文件；`ConfigFile` 与 `UiStore` 共用。新增测试覆盖：

- 写入中断残留半截 `gui.conf.new` 被加载忽略，下一次保存覆盖恢复；
- 临时文件写失败（目录占位/EISDIR）保留旧文件；
- 磁盘满：`/dev/full` 符号链接注入真实 `ENOSPC`（errno 28），旧配置完整保留且临时文件清理；
- 旧 `gui.conf.bak` 存在时不影响当前文件读取；
- 目标损坏/未来版本保持只读并原样保留。

回归证据 [`08.3/`](08.3/)：
- `rust-tests.log`：`cargo test --manifest-path gui/Cargo.toml` 27 passed。
- `panel-config-tests.log`：旧面板 `cargo test` 5 passed（配置解析/P02 反例）。
- `legacy-python-tests.log`：旧迁移工具 6 passed。
- `java-settings-test.log`：`SettingsTest` 通过，覆盖 50 次开关、重复/倒退修订、离世界重入一次、重启恢复（退出停用不覆盖用户意图）。

## 未完成

- **08.1 四格窗口矩阵**：新 GUI 尚未接入游戏宿主的 `request/ack/hold` 协议与覆盖窗口；P01 的独立/覆盖窗口实测目前仍是旧 GTK 探针，不能当作新 GUI 证据。
- P07 `ACCEPTANCE B` 多分辨率/DPI 矩阵未跑，故 `P08` 未签署。
