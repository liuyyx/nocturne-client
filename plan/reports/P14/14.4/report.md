# P14.4 · 历史回归复验(PARTIAL:自动回归通过,游戏内复跑与计分板待补)

日期:2026-12-22
环境:Linux 7.3.9-1-cachyos x64;Java 8(`/usr/lib/jvm/java-8-openjdk`);Python 3;Rust/Cargo;Forge 1.8.9 库路径。

## 本轮复跑结果

命令与完整输出见 [regression.log](regression.log)(以 `ALL_REGRESSION_OK` 结尾)。

| 范围 | 结果 |
|---|---|
| `probe.config.HistoryGuardsTest` | PASS:14 tests(未来配置保留、当前配置原子保存/备份、未知/缺失字段、生命周期与激活期、相机视角形状) |
| `nocturne.MarkersTest` | PASS:屏外包围盒与标签异常隔离 |
| `nocturne.ReferenceProjectionTest` | PASS:5 tests |
| `nocturne.SettingsTest` | PASS:共享意图样例、50 次变更、规模样例、重复/过期修订与重启 |
| `nocturne.combat.KillAuraTest` | PASS:26 checks |
| `nocturne.movement.ScaffoldTest` | PASS:31 checks |
| `nocturne.player.StealerTest` | PASS:40 checks |
| `nocturne.player.InvManagerTest` | PASS:86 checks |
| `nocturne.hud.HudTest` | PASS:109 checks |
| `nocturne.world.WorldFeaturesTest` | PASS:89 checks |
| Python `unittest discover -s probe` | PASS:6 tests(帧日志/计分脚本) |
| Python `probe/migration/test_import_v1.py` | PASS:6 tests(导入反例/范围/只读目录/未知键) |
| `cargo test --manifest-path gui/Cargo.toml` | PASS:29 passed |

## 既有历史故障证据索引

- P02 三个历史故障:`offset-8` 与 `previous-camera` 在 1.8.9、1.21.11、26.3 的 rapid/after-fault 记录均标记 `pass:false`;`normal` 记录通过,见 [P02](../../P02/contract.md)、`plan/reports/P02/{189,12111,263}-rapid/` 与 `*-after-fault/`。
- P08 导入反例:自动导入测试与 `probe/migration/legacy-v1.json`、[P08 报告](../../P08/report.md)。
- P00 过期帧反例:见 `plan/reports/P00/00.3/`。
- 断连/禁用:见 `plan/reports/P02/reconnect/` 与 [P08 报告](../../P08/report.md)。

## 未完成项

- 本轮未重新启动游戏执行 P02/P00/P08 的游戏内故障场景;仅重跑自动回归并引用既有真机证据。
- 未在同一场景复验原版计分板未被覆盖或改动。
- 因此 14.4 记 **PARTIAL**;P14 整体仍未完成(14.1–14.3 性能/长稳未做)。
