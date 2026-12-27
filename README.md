# Nocturne Client

Nocturne 是 Forge 1.8.9 的 Linux 客户端，由 Rust GUI 与 Java 游戏模组组成。正式入口为仓库根目录的 `./client.sh`。

## 依赖

- Linux（当前仅支持 Forge 1.8.9，需要可用的 X11/XWayland 桌面）。
- 离线 Forge 1.8.9 实例：默认位于 `~/.minecraft/versions/1.8.9-Forge`，可用 `MC_ROOT` 指向其他 `.minecraft` 目录。
- Java 8：默认 `/usr/lib/jvm/java-8-openjdk`，可用 `JAVA8_HOME` 覆盖。
- `jq`、`cargo`（首次构建 GUI 时需要）。
- 图形启动默认使用 `prime-run`；无 NVIDIA 或需要软件渲染时设置 `NOCTURNE_SOFTWARE_GL=1`。

## 首次启动

```bash
cd /path/to/nocturne-client
./client.sh
```

首次运行或 GUI 源码/清单更新后会构建 GUI（二进制不存在或 `gui/src`、`gui/Cargo.toml`、`gui/Cargo.lock` 比二进制新）、编译并缓存 `nocturne-probe.jar`，然后打开 GUI 与游戏窗口。启动前会打印 state/game 路径；停止方式为在终端按 Ctrl-C（会同时关闭 GUI 和游戏）。

## 导入自己的存档

```bash
./client.sh --import-save /path/to/my-save
```

存档目录会复制到 `$game/saves/<目录名>`；若目标已存在则报错退出，不覆盖。导入完成后命令退出，不启动游戏。之后正常执行 `./client.sh`，在游戏单人世界列表中选择该存档。

## 覆盖窗口模式

```bash
./client.sh --overlay
```

`--overlay` 让 GUI 以透明、无边框、置顶的覆盖窗口启动，并初始隐藏：

- 按住右 Shift 显示覆盖界面，松开右 Shift 隐藏。
- 失焦或按 Esc 时隐藏。
- 独立窗口模式与覆盖窗口模式共享同一份 `gui.conf` 设置，Fatality 与 Dropdown 两种外观在两种窗口模式下都可用。
- 与独立窗口模式的区别：独立窗口模式常驻显示普通 GUI 窗口；覆盖窗口模式不占用普通窗口，仅在按住右 Shift 时显示在游戏画面上，适合游戏内快速调整。
- `--overlay` 与 `--import-save` 同时给出时，仍只执行存档导入并退出，不启动游戏。
- 已知限制：Wayland 会话下需要 XWayland 才能使用覆盖窗口。

## 状态与存档位置

默认目录：

- 状态目录（GUI 配置、IPC、日志）：`~/.nocturne/state`
  - `gui.conf`：GUI 设置持久化文件。
  - `gui.conf.bak`：成功覆盖已有 `gui.conf` 前的上一版自动备份（首次保存不创建）。
  - `request` / `ack` / `hello` / `hold` / `overlay-key`：GUI 与游戏之间的 IPC 文件。
  - `gui.log`、`game.log`：GUI 与游戏日志。
- 游戏目录：`~/.nocturne/game`
  - `saves/`：持久存档。
  - `mods/nocturne-probe.jar`：缓存的 probe 模组，源码变更或 `--rebuild` 时自动重编译并原子替换。

设置与存档跨重启保留：关闭后再次执行 `./client.sh` 会继续使用同一 state/game 目录；GUI 从 `gui.conf` 恢复设置并通过 IPC 重放到游戏。

## 配置回退

GUI 成功覆盖已有 `gui.conf` 前，会先把上一版完整内容原子写入同目录的 `gui.conf.bak`；首次保存不创建备份。备份或新文件写入失败时，当前 `gui.conf` 与旧备份保持不变。

需要回退到上一版配置时（不启动游戏）：

```bash
NOCTURNE_GUI_STATE="$HOME/.nocturne/state" ./gui/target/debug/nocturne-gui --rollback
```

直接运行 GUI 二进制时，state 目录取 `NOCTURNE_GUI_STATE`，未设置时为当前目录下 `state`；`./client.sh` 会将其设为 `~/.nocturne/state`。`--rollback` 会先校验 `gui.conf.bak` 可解析，再原子恢复 `gui.conf` 并保留 `.bak`；备份缺失或无效时报错退出且不修改当前文件。`--rollback` 不能与 `--import-v1` 或 `--overlay` 同时使用。已用构建后的 GUI 在临时 state 验证合法备份恢复（exit 0）、缺失/无效备份失败（stderr + exit 1，不改当前）及二次保存 `.bak` 轮换。

## 环境变量

| 变量 | 默认值 | 说明 |
|---|---|---|
| `NOCTURNE_STATE` | `~/.nocturne/state` | 状态与 IPC 目录（优先于 `NOCTURNE_GUI_STATE`） |
| `NOCTURNE_GUI_STATE` | 同 `NOCTURNE_STATE` | 兼容的 GUI 状态目录别名 |
| `NOCTURNE_GAME_DIR` | `~/.nocturne/game` | 持久游戏目录（存档、mods、选项） |
| `MC_ROOT` | `~/.minecraft` | 离线 Minecraft/Forge 实例根目录 |
| `JAVA8_HOME` | `/usr/lib/jvm/java-8-openjdk` | Java 8 安装目录 |
| `PROBE_WIDTH` / `PROBE_HEIGHT` | `960` / `600` | 游戏窗口尺寸 |
| `NOCTURNE_SOFTWARE_GL` | `0` | 设为 `1` 时使用 `LIBGL_ALWAYS_SOFTWARE=1` 而非 `prime-run` |

## 支持范围

- 当前仅支持 Linux 上的 Forge 1.8.9。
- 模块动作仅在单人世界生效；多人世界会暂停/清理模块状态。

## 停止

在运行 `./client.sh` 的终端按 Ctrl-C。GUI 会在退出时被关闭；存档与 `gui.conf` 保留在 state/game 目录中。

## 与测试入口的区别

- `./client.sh`：正式产品入口，使用持久 `~/.nocturne/game` 与 `~/.nocturne/state`，缓存 probe jar，日志写入 `$NOCTURNE_STATE/game.log`。
- `probe/forge189/run.sh --markers`：回归测试入口，每次创建临时 gameDir、现编译 `probe.jar`，支持 `TEST_SAVE` / `TEST_SAVE2` 等测试环境变量；`--product` 才是持久化产品模式。
