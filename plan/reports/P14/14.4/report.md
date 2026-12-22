# P14.4 · 历史回归复验(PASS:原始帧/自动回归复跑,计分板引用 P10 同场景现场)

日期:2026-12-22
环境:Linux 7.3.9-1-cachyos x64;Java 8(`/usr/lib/jvm/java-8-openjdk`);Python 3;Rust/Cargo;Forge 1.8.9 库路径。

## 自动回归

完整输出见 [regression.log](regression.log)(以 `ALL_REGRESSION_OK` 结尾)。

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
| `cargo test --manifest-path gui/Cargo.toml` | PASS:29 passed(含 bridge 过期 ack/断连事件忽略) |

## 原始帧历史故障复跑

命令与完整 JSON 见 [historical-replay.log](historical-replay.log)。

- P02 `normal` 在三锚点原始帧均 `pass:true`:1.8.9 1181 帧、1.21.11 1506 帧、26.3 1561 帧。
- P02 `previous-camera` 三锚点均 `pass:false`(如 1.8.9 P95 530.23 px@1080p)。
- P02 `offset-8` 三锚点均 `pass:false`(如 1.8.9 P95 8.50 px@1080p)。
- P00 过期帧计分测试 4 tests OK;P08 导入反例 6 tests OK。
- 断连/禁用:P02 [reconnect](../../P02/reconnect/)、[P08 报告](../../P08/report.md) 与 Rust bridge 测试覆盖。

## 计分板

原版 sidebar/聊天/快捷栏同屏未被覆盖或改动:见 [P10 报告](../../P10/report.md) 与 `plan/reports/P10/14-combined-scoreboard.png`(同一 Forge 1.8.9 联合场景现场)。

## 范围说明

本轮复跑的是封存真机原始帧与自动回归,并引用 P10 同场景计分板现场;未重新录制 P02/P00 游戏内场景。14.4 记 **PASS(本机 Linux/Forge 1.8.9 及既有锚点原始帧范围)**;P14 整体仍因 14.1–14.3 性能/长稳未完成而 ACTIVE。
