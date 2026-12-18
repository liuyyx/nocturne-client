# P12.4 · P02 契约复审：P08.1 overlay-key 扩展

日期：2026-12-18
范围：P08.1 提交 `da4b5a6a` 对公共冻结文件 `probe/forge189/Settings.java` 的改动（以及配套 `Probe.java`、`gui/src/bridge.rs`、`gui/src/app.rs`）。

## 变更事实

- `Settings.java` 新增 `overlayKey`（默认 `RSHIFT`）、`overlayKey()` getter；既有设置工作线程在同步循环读取同目录 `overlay-key`，限制 ≤32 字节 ASCII、trim 后匹配 `[A-Za-z0-9]{1,16}`，非法/超限文件忽略并保留默认值。
- `Probe.java` 在客户端帧读取 getter 并更新原版 `Keyboard` 键码；`gui/src/bridge.rs` 用既有 `write_atomic` 发布 `overlay-key`，`gui/src/app.rs` 从新 GUI 的 `secondKey` 取值（默认 `RSHIFT`）。
- 现有 P08.1 真机证据：`plan/reports/P08/08.1/dropdown-rebind-f9.log`、`dropdown-rebind-f9-ui.png`、`dropdown-rebind-f9-overlay.png`（F9 改键后按住显示/松开隐藏）。

## 契约核对

| 冻结项 | 结论 | 依据 |
|---|---|---|
| `settings`/`request`/`ack` 协议字段与编码 | 未变 | 仍为 `1 names true|false`、`1 <session> <settingID> <revision> <value>`、两行 ack；`overlay-key` 是独立可选文件 |
| `gui.conf` 配置格式 | 未变 | `secondKey` 只在新 GUI 持久化配置内，`overlay-key` 不属于 `gui.conf` |
| 线程归属 | 未变 | 文件读取仍在 `Settings` 后台工作线程；客户端帧只读 volatile getter |
| 世界代次/投影采样时机 | 未变 | 未触碰世界、相机或采样代码 |
| 故障恢复/订阅所有权 | 未变 | 未新增订阅；非法 `overlay-key` 静默忽略并保留默认键 |

## 复审结论

接受 P08.1 的 `overlay-key` 作为 02.1 允许的输入/控件扩展，不修改 P02 协议与 `contract.md`；按强模型复审记录将 `probe/forge189/Settings.java` 新摘要刷新到 `plan/reports/P04/common.sha256`（`b08b134a7a07e132a044071e8336bd27d76c17cddb1bb82ac45aa4b831b5d6cc`）。原有 P02/P03/P04 回归与 P08.1 真机证据保持有效。
