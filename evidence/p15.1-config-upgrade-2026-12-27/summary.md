# P15.1 旧配置升级 / 回退离线 CLI 验证（2026-12-27）

## 结论
**PASS** — 使用当前 `gui/target/debug/nocturne-gui` 的纯离线 `--import-v1`（preview/apply/repeat）与 `--rollback` 验证 v1 升级、`.bak` 轮换、回退及缺失/无效备份保护；未修改 `probe/migration/legacy-v1.json`，未启动游戏，未调用桌面工具。

## 环境与方式
- 二进制：`gui/target/debug/nocturne-gui`（当前构建）。
- `NOCTURNE_GUI_STATE` 指向 `evidence/p15.1-config-upgrade-2026-12-27/state`（及 `state-missing`、`state-invalid`）；所有 CLI 命令、输出与退出码见 `commands.log`。
- 原文件 `probe/migration/legacy-v1.json` 仅读取/复制，不修改；副本为 `state/legacy-v1.json`。

## 1. v1 预览与 apply
- 原文件 sha256：`2c97b705024b1d6bc5af086fe8b0cd286520bbd9df2060212d87c8e242fec8ed`；副本前后 sha256 相同。
- Preview（exit 0）：未创建 `gui.conf`；报告：
  - `mapped: modules.NameTags.enabled -> names`
  - `converted: modules.NameTags.values.scale -> nameScale (x100 -> 150%, target 150%)`
  - `excluded: modules.NameTags.bind=82`、`excluded: modules.NameTags.values.showOwn=false`
  - `unrecognized: modules.TargetHud=...`、`unrecognized: profile="sanitized-sample"`、`unrecognized: modules.NameTags.values.rainbow=true`
  - `change: nameScale: 125 -> 150`；`preview only; no files written`。
- Apply（exit 0）：写入 `state/gui.conf`，映射 `names true`、`nameScale 150`（`nocturne-ui 1`）；`gui.conf` sha256 `bf671f111e054b3734194f7360e265d5fc98ffd984dd36de1592fe8c0c87bb3e`；副本与原件 sha256 不变。
- 重复 Apply（exit 0）：输出 `no changes`，`gui.conf` sha256 仍为 `bf671f...`。

## 2. 变更、备份轮换与回退
- 由 v1 副本生成不同 legacy `state/legacy-change.json`（`NameTags.enabled=false`、`scale=1.0`；sha256 `aec394c65997876674f6ef7a0389b2f44a90abfdfa1565c03057ef5fdf6df4c6`）。
- 再次 Apply（exit 0）：报告 `change: names: true -> false`、`change: nameScale: 150 -> 100`，写入 `gui.conf`；新 `gui.conf` sha256 `144859a286adc96217a5626c2242bcdf74e8dd461146d939ca7d9b49d28093f4`；`.bak` sha256 `bf671f111e054b3734194f7360e265d5fc98ffd984dd36de1592fe8c0c87bb3e`，与上一版 v1 `gui.conf` 一致。
- `--rollback`（exit 0）：输出 `restored .../state/gui.conf from .../state/gui.conf.bak`；当前 `gui.conf` 恢复为 v1（`names true`、`nameScale 150`），sha256 `bf671f...`；`.bak` 保持 `bf671f...`；原 legacy 文件与 v1 副本 sha256 均保持 `2c97b705...`。
- 缺失 `.bak`（`state-missing`，exit 1）：`error: backup not found: .../state-missing/gui.conf.bak`；当前 `gui.conf` 前后 sha256 均 `bf671f...`。
- 无效 `.bak`（`state-invalid`，内容 `nocturne-ui 1\nnameScale 999\n`，exit 1）：`error: invalid backup .../state-invalid/gui.conf.bak: Value out of range: 999 (50..200)`；当前 `gui.conf` 前后 sha256 均 `bf671f...`。

## 3. 证据文件
- `summary.md`、`commands.log`、`hashes.txt`、`preview.txt`、`apply-repeat.txt`、`pre-second.log`、`second-apply.txt`
- `artifacts/`（`v1-gui.conf`、`v2-gui.conf`、`v2-gui.conf.bak`、`rollback-gui.conf`、`rollback-gui.conf.bak`、`legacy-change.json` 及其 settings 摘要）；临时 state 目录（`state/`、`state-missing/`、`state-invalid/`）验证后已清理。

## 未覆盖 / 备注
- **未覆盖**：旧 `modules.json` 降级导出（downgrade/export）仍缺；未启动 GUI 做交互式保存/断线重连（本任务为纯离线 CLI 验证）。
- **过程说明**：首次探测 CLI 时误用了未识别的 `--help`，该二进制将其当作 GUI 启动；已立即终止该进程（pid 2153444），未调用桌面工具；此后全部仅使用 `--import-v1` / `--rollback` 与文件操作。未启动游戏，未触碰未跟踪 P00 目录。
