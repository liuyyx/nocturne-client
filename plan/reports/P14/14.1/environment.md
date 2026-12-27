# P14.1 · 基准前置记录(环境与阈值)

日期:2026-12-22
状态:**PARTIAL**。前置记录完成;四锚点（Forge 1.8.9、Fabric 1.21.11、Fabric 26.3、Fabric 1.16.5）均已完成三轮基线，其中 Forge 1.8.9 已完成 all-off、常用 HUD+标签框、GUI 展开三态各三轮；原游戏基线仍缺外部帧采样工具，四锚点场景/分辨率不同不可直接比较，1.16.5 Round2 长帧抖动原因待查；14.2 延迟 PASS；14.3 长稳 FAIL（Forge 1.8.9 上游 Netty 线程累积，无 Probe 对照已确认，需用户决定）。按计划先固定环境、场景与阈值,再执行 60s 预热 + 120s 采样 × 3 轮;不得在结果出来后调整阈值。

## 环境

- 系统:Linux 7.3.9-1-cachyos x64;Niri 隔离桌面输出 `winit` 1280×800 @60Hz,scale 1.0。
- GPU:NVIDIA GeForce RTX 5060 Laptop GPU,驱动 620.85.02;Minecraft 使用 `prime-run`/XWayland。
- 运行时:Java 8(`/usr/lib/jvm/java-8-openjdk`),Forge 1.8.9;现有离线实例另含 1.21.11 Fabric、26.3 Fabric、1.16.5 Fabric（Java 8 锚点已接入）。
- 显示:窗口 1280×800,全屏/无边框设置以 `options.txt` 为准;基准轮次不得中途改缩放、视距或帧率限制。

## 固定阈值(计划原文)

| 项 | 阈值 |
|---|---|
| 全部关闭 P95 帧时间增量 | ≤ max(原游戏 5%, 0.5 ms) |
| 常用 HUD(标签+框) P95 增量 | ≤ max(原游戏 10%, 1 ms) |
| GUI 设置操作到首个呈现帧 P95 | ≤ 50 ms,至少 100 次 |
| 长稳时长 | 每系统至少一个锚点 60 分钟 |
| 长稳循环 | GUI 100 次、世界 20 次、重连 10 次 |
| RSS 增长告警 | 超过起始稳定值 15% 必须给出分配证据、复测并消除未解释增长 |

## 采样状态定义

1. **原游戏**:不加载探针 jar,同一世界/路线/负载。
2. **接入后全部关闭**:加载探针但关闭 HUD/标签/框等全部功能。
3. **常用 HUD 加标签与框**:开启默认常用 HUD、标签与框。
4. **打开 GUI**:独立/覆盖面板展开,保持同一场景与相机路线。

每状态每次预热 60s、采样 120s、各 3 轮;记录每轮帧时间 P50/P95/P99、CPU、GPU、RSS、显存与异常长帧;按状态取三轮 P95 中位数,另报最差轮次。相机路线与负载需固定为同一场景脚本。

## 分析脚本与试点

- 新增 `probe/benchmark.py`:从 `FrameLog` 的 `nanoTime` 计算帧间隔 P50/P95/P99、最大帧与 >50ms 长帧,支持 `--summarize` 对每状态多轮 P95 取中位数并报最差轮次;`--self-test` 通过。
- 资源采样:`--pid <pid> --duration <s> --interval <s>` 读取 `/proc/<pid>` 的 RSS/线程/FD/CPU,并查询 `nvidia-smi` GPU 利用率与显存;已用临时进程验证(RSS 2492kB、线程 1、FD 3、GPU 29%/显存 2376MB,仅工具验证)。
- 对一次 Forge 1.8.9 临时会话帧日志做 60s 预热 + 120s 窗口的**仪器试点**(非正式基准,未固定四状态/三轮/资源采样):7343 帧,P50 15.81ms、P95 20.43ms、P99 24.45ms、max 108.01ms、>50ms 3 帧;输出见 [pilot.json](pilot.json)。该窗口含菜单/加载过程,不用于门槛判定。
- **常用 HUD 加标签与框三轮实测（Forge 1.8.9、硬件 GL、固定场景，与 all-off 同场景/相机；2026-12-25）**：
  - 环境：Forge 1.8.9 + 探针（`./client.sh --overlay` 隐藏 GUI，游戏保持 focused），硬件 GL `prime-run`（NVIDIA GeForce RTX 5060 Laptop GPU），隔离桌面 1280×800；同一存档 `/tmp/nocturne-prod/game`，固定相机 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`、`FIRST_PERSON` 静止，`/time set 6000`、和平难度；默认常用 HUD（target/array/keybinds/keystrokes/potions/notifications/inventory）+ `names` + `worldEsp`，关闭 traj/ore/模块；每轮 60s 预热 + 120s 采样。
  - 第 1 轮：7829 帧，65.2 FPS，P50 15.109ms、P95 17.236ms、P99 19.400ms、max 21.987ms、>50ms 0。
  - 第 2 轮：7762 帧，64.7 FPS，P50 15.190ms、P95 17.626ms、P99 19.557ms、max 26.808ms、>50ms 0。
  - 第 3 轮：7614 帧，64.0 FPS，P50 15.294ms、P95 19.346ms、P99 21.365ms、max 25.727ms、>50ms 0。
  - `hud-summary.json`：**P95 中位数 17.626ms，最差轮 19.346ms**（3 轮）；相对 all-off P95 中位数 20.186ms 增量 **-2.560ms（-12.7%）**。证据：`evidence/p14-hud-2026-12-25/summary.md`、`hud-summary.json`、`hud-round{1,2,3}-frames.jsonl`。
  - 说明：与 all-off 同场景/同相机但非同一时间段（跨时段环境波动约 2-3ms，HUD 本轮反而更低）；原游戏基线仍缺，无法按原文 10%/1ms 判定；相对 all-off 增量为负（≤ +1ms），HUD 相对基线 PASS。早期 18.79ms 三轮为不同场景采样，不作为同场景增量依据。

## 接入后全部关闭基准（Forge 1.8.9，2026-12-25）

- 环境：Forge 1.8.9 + 探针（`./client.sh --overlay`，硬件 GL `prime-run`/NVIDIA GeForce RTX 5060 Laptop GPU，隔离桌面 1280×800）；新建 `/tmp/nocturne-alloff/state`，`gui.conf` 中全部 HUD（target/array/keybinds/keystrokes/potions/notifications/inventory）、`names/worldEsp/worldTraj/worldOre` 与 killAura/scaffold/stealer/invManager 均为 false；复用 `/tmp/nocturne-prod/game` 存档，固定相机 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`，第一人称静止无输入，`/time set 6000`、`/difficulty 0`。
- 三轮（每轮重启，60s 预热 + 120s 采样）：
  - 轮 1：7632 帧，63.6 FPS，P50 15.139ms、P95 19.785ms、P99 21.423ms、max 99.774ms、>50ms 1。
  - 轮 2：6985 帧，58.2 FPS，P50 16.956ms、P95 20.186ms、P99 22.021ms、max 114.436ms、>50ms 1。
  - 轮 3（重跑）：7369 帧，61.4 FPS，P50 15.576ms、P95 20.566ms、P99 22.011ms、max 24.815ms、>50ms 0。
  - `alloff-summary.json`：**P95 中位数 20.186ms，最差轮 20.566ms**（3 轮）。
- 资源：RSS 1260–1733MB、CPU 193.6–245.2%、GPU 9–13%、显存 472–488MB、线程 54–56、FD 181；日志 0 异常。
- 证据：`evidence/p14-alloff-2026-12-25/summary.md`、`alloff-summary.json`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`round{1,2,3}-launch.log`。

## GUI 展开三轮基准（2026-12-25）

- 环境/状态：Forge 1.8.9 + 探针（`./client.sh --overlay`），硬件 GL `prime-run`/NVIDIA GeForce RTX 5060 Laptop GPU，隔离桌面 1280×800；`/tmp/nocturne-alloff/state` 全部 HUD/world 功能关闭；xdotool 按住右 Shift 使覆盖 GUI 持续显示并聚焦，游戏继续渲染；同一存档 `/tmp/nocturne-prod/game`、固定相机 `[-58.5, 69.62, 289.5, yaw 159.6, pitch -18.75]`、第一人称静止、`/time set 6000`、和平难度；每轮 60s 预热 + 120s 采样。
- Round1 引用 `evidence/p14-alloff-2026-12-25/gui-pilot-*`（同场景同配置试点，复制为 `gui-round1-*`）；Round2/3 为本次新采样。
  - 轮 1（试点）：8223 帧，69.9 FPS，P50 14.315ms、**P95 17.072ms**、P99 18.585ms、max 114.101ms、>50ms 1；RSS 1307–1601MB、CPU 210.2%、GPU 9%、显存 472MB、线程 56、FD 181。
  - 轮 2：8303 帧，69.2 FPS，P50 14.308ms、P95 15.856ms、P99 17.276ms、max 21.702ms、>50ms 0；RSS 1308–1474MB、CPU 199.6%、GPU 9%、显存 474MB、线程 56、FD 181。
  - 轮 3：8093 帧，67.4 FPS，P50 14.371ms、P95 18.519ms、P99 20.152ms、max 23.631ms、>50ms 0；RSS 1348–1464MB、CPU 201.4%、GPU 9%、显存 472MB、线程 56、FD 181。
- `gui-summary.json`：**P95 中位数 17.072ms，最差轮 18.519ms**（3 轮）；GUI 展开 P95 中位数不高于 all-off 20.186ms / HUD 17.626ms，硬件 GL 下覆盖 GUI 不造成帧率下降，三轮 PASS。证据：`evidence/p14-gui-2026-12-25/summary.md`、`gui-summary.json`、`gui-round{1,2,3}-frames.jsonl`、`gui-round{1,2,3}-stats.json`、`gui-round{1,2,3}-resources.json`、`gui-round{2,3}-launch.log`。

## Fabric 1.21.11 锚点基线（2026-12-26）

- 环境/探针：缓存 `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11`，存档 `reference-p00-20261219`；`probe/fabric/run.sh`（`prime-run`，Java 21，窗口 960×600，逻辑视口 416×248）；探针 jar 为 12-19 16:15 构建（17837 字节，含 `FrameLog`/`Host`，本次未重建）；每轮首次出现 “Welcome to Minecraft” 后点击 Continue，经 `--quickPlaySingleplayer Reference` 进入世界，未修改探针/脚本。
- 场景：`reference-p00-20261219`（P00 盔甲架场景 Right/Left/Hidden，3 targets）；第一人称静止，实际相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`；聊天 `/time set 6000`、`/difficulty peaceful` 因虚拟键盘丢字未生效，保持存档原昼夜/难度。**场景、分辨率与窗口均与 1.8.9 不同，不可直接比较绝对值。**
- 三轮（每轮 60s 预热 + 120s 采样）：
  - 轮 1：3549 帧，29.8 FPS，P50 33.524ms、P95 36.682ms、P99 37.413ms、max 43.153ms、>50ms 0；RSS 2561–2569MB、CPU 99.0%、GPU 8%、显存 415MB、线程 74、FD 226。
  - 轮 2：3564 帧，30.2 FPS，P50 33.161ms、P95 36.448ms、P99 37.198ms、max 39.389ms、>50ms 0；RSS 2606–2620MB、CPU 101.8%、GPU 9%、显存 430MB、线程 68、FD 226。
  - 轮 3：3562 帧，29.6 FPS，P50 33.841ms、P95 36.018ms、P99 36.601ms、max 44.762ms、>50ms 0；RSS 2703–2736MB、CPU 98.6%、GPU 8%、显存 428MB、线程 71、FD 226。
- `summary.json`：**P95 中位数 36.448ms，最差轮 36.682ms**（3 轮），约 30fps；三轮均 0 帧 >50ms、相机每轮唯一一致；日志仅离线网络图标/用户属性警告，无异常栈。证据：`evidence/p14-anchor-1.21.11-2026-12-26/summary.md`、`summary.json`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`round{1,2,3}-launch.log`。

## Fabric 26.3 锚点基线（2026-12-26）

- 准备/构建：`python3 -B probe/fabric/prepare.py 26.3 ~/.cache/nocturne-fabric-p00 ~/.minecraft --skip-optional-assets` 成功（`26.3 90 verified; Java 25 assets 34 optional_skipped True`，耗时 21s，复用 `~/.minecraft` 缓存并跳过可选资源）；`bash probe/fabric/build.sh ~/.cache/nocturne-fabric-p00/26.3` 成功，`probe.jar` 为 12-26 11:12 构建（21984 字节，JDK 25，含 `FrameLog`/`Host`）。
- 环境/场景：`env -u WAYLAND_DISPLAY probe/fabric/run.sh <cache>/26.3`（prime-run 硬件 GL，Java 25，窗口 960×600，逻辑视口 416×248）；`TEST_SAVE=/tmp/p14-263/save`（1.21.11 reference 存档副本，原缓存存档未污染），`PROBE_QUICKPLAY=1`；每轮新 `$work` 首次出现 Welcome 后 Continue，并确认存档升级，3 轮均进入同一升级副本的 P00 盔甲架场景（Right/Left/Hidden），第一人称静止，实际相机 `[0.5, ~5.62, 0.5, yaw 0, pitch 0]`，FOV≈70，约 30fps；未修改难度/时间（存档继承，室内场景）。与 1.21.11 锚点同场景/同视口；**与 1.8.9 场景/分辨率/窗口不同，不可直接比较绝对值**。
- 三轮（每轮 60s 预热 + 120s 采样）：
  - 轮 1：3600 帧，30.0 FPS，P50 33.168ms、P95 35.740ms、P99 36.178ms、max 42.868ms、>50ms 0；RSS 3020–3072MB、CPU 96.0%、GPU 28%、显存 895MB、线程 71、FD 235。
  - 轮 2：3597 帧，30.0 FPS，P50 33.383ms、P95 35.313ms、P99 35.923ms、max 85.190ms、>50ms 4；RSS 2963–2970MB、CPU 93.0%、GPU 8%、显存 841MB、线程 79、FD 235。
  - 轮 3：3600 帧，30.0 FPS，P50 33.647ms、P95 34.981ms、P99 35.281ms、max 40.107ms、>50ms 0；RSS 2955–2966MB、CPU 102.2%、GPU 39%、显存 1173MB、线程 69、FD 235。
- `summary.json`：**P95 中位数 35.313ms，最差轮 35.740ms**（3 轮），约 30fps、416×248；三轮相机/viewport 唯一一致；日志无 FATAL/崩溃/死锁，含离线网络/图标警告及 `--skip-optional-assets` 导致的缺失资源 `NoSuchFileException` 告警，不影响进入世界与帧日志。与 1.21.11 同场景/视口（P95 36.448ms）；不可与 1.8.9 直接比较。证据：`evidence/p14-anchor-26.3-2026-12-26/summary.md`、`summary.json`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`round{1,2,3}-launch.log`。

## Fabric 1.16.5 锚点基线（2026-12-26）

- 准备/构建：`python3 -B probe/fabric/1.16.5/prepare.py ~/.cache/nocturne-fabric-p00 ~/.minecraft` 成功（167s；`assets/classpath/client.jar/game.json/libraries/mods`，日志 `prepare.log`）；`bash probe/fabric/build.sh <cache>/1.16.5 /tmp/tmp.mUWY9vERK7` 成功，`probe.jar` 12-26 11:31 构建（22608 字节，含 `FrameLog`/`Host`）；Java 8、prime-run、窗口 960×600。
- 场景/限制：新建默认世界（随机种子、Survival、默认难度 Normal、默认时间白天），玩家出生在树顶附近，第一人称静止，实际相机 `[-51.5, ~82.62, -169.5, yaw 0, pitch 0]`，逻辑视口 `624×372`，FOV≈70；未执行 F8 归位/时间/难度命令（世界本身白天、未受攻击）。与 1.8.9（固定原存档/1248×743）、1.21.11/26.3（P00 盔甲架/416×248）场景/分辨率不同，**不可直接比较绝对值**；1.16.5 不支持 quickplay，每轮手动 Singleplayer → 选存档 → Play Selected World。
- 三轮（每轮 60s 预热 + 120s 采样）：
  - 轮 1：9031 帧，75.3 FPS，P50 12.895ms、P95 16.770ms、P99 28.091ms、max 93.711ms、>50ms 3；RSS 2429–2465MB、CPU 130.0%、GPU 9%、显存 766MB、线程 53、FD 197。
  - 轮 2：7806 帧，65.1 FPS，P50 13.733ms、P95 24.991ms、P99 64.194ms、max 196.078ms、>50ms 112；RSS 2426–2445MB、CPU 138.4%、GPU 10%、显存 431MB、线程 54、FD 197。
  - 轮 3：9244 帧，77.0 FPS，P50 12.681ms、P95 15.298ms、P99 16.749ms、max 23.703ms、>50ms 0；RSS 2441–2493MB、CPU 160.4%、GPU 8%、显存 429MB、线程 54、FD 197。
- `summary.json`：**P95 中位数 16.770ms，最差轮 24.991ms**（3 轮）；三轮相机/viewport 一致；Round2 明显长帧抖动（112 帧 >50ms、max 196ms、FPS 降至 65），原因未定位（宿主/桌面调度波动可能）；日志无 FATAL/崩溃/死锁，仅离线 Realms 认证失败与 OpenAL 无设备告警。证据：`evidence/p14-anchor-1.16.5-2026-12-26/summary.md`、`summary.json`、`round{1,2,3}-frames.jsonl`、`round{1,2,3}-stats.json`、`round{1,2,3}-resources.json`、`round{1,2,3}-launch.log`。

## P14.2 延迟复测（2026-12-26，PASS）

- 环境：`./client.sh --overlay`（硬件 GL/prime-run），state/game 复用 `/tmp/nocturne-prod`，已有世界（HUD 开启），按住右 Shift 显示覆盖 GUI（Dropdown 外观）。
- 修复：Probe overlay 期间临时设 `limitFramerate=260` + `Display.setVSyncEnabled(false)`（关闭/退出恢复）；`Settings.synchronize` 拆分 request/overlay-key 5ms 轮询与 200ms ack 心跳，新 raw/状态变化立即写 ack（`lastRaw`/inWorld pending/FIFO/`leaveWorld` 与客户端 tick 归属不变）。
- 结果：110 次 Name tags 复选框操作（间隔 190ms），`latency.jsonl` 恰好 110 行（`id=names`，revision 28–137 连续，无菜单回放/启动请求）；`benchmark.py --latency`：`count=110, p50=13ms, p95=25ms, max=27ms, pass=true`（门槛 P95 ≤ 50ms）；覆盖模式 `frames.jsonl` 尾部 150 帧步长中位数 15.82ms（约 63.2fps）；释放 RShift 后 GUI 隐藏、Minecraft 恢复焦点，`options.txt` 保持 `maxFps:120 / enableVsync:true / pauseOnLostFocus:true`，日志无异常。
- 说明：早期 2026-12-25 约 5fps/`frameMs` 200ms、P95 219/204ms FAIL 已由 overlay 帧率修复与同步轮询修复解决；证据 `evidence/overlay-latency-2026-12-26/`（`2-sync-summary.md`、`latency-sync.jsonl`、`latency-sync-summary.json`、`frames.jsonl`、`sync-launch.log`、`sync-gui.log`）。

## P14.3 长稳实测（2026-12-26，FAIL）

- 环境：产品模式 `./client.sh --overlay`（硬件 GL/prime-run，RTX 5060），state/game 复用 `/tmp/nocturne-prod`，同一存档 `save-source`；预热 60s 后循环 60 分钟，固定第一人称静止。
- 循环结果：GUI 切换 100/100、世界重进 20/20、GUI↔游戏 IPC 重连 10/10 全部成功；崩溃/死锁/卡输入/配置损坏均 0（`events.jsonl` 全部 `ok=true`，`gui.conf` 校验恢复，日志无异常栈）。
- 资源对比：RSS 1587→2249 MB（**+41.74%**）、线程 62→100（**+61.29%**）、FD 181→181（**0%**）、显存 456→531 MB（**+16.45%**）；显存前 8 分钟升至 525–533 MB 后基本平台，FD 稳定 179–181。
- 原因证据：`threads.txt` 共 98 线程，其中 **Netty 47 个**（`Netty Server IO #0..#23` 24 个、`Netty Local Client IO #0..#22` 23 个），约每次世界重进 +2 未回收，均空闲在 Netty event loop，无 Probe 栈；`jcmd GC.heap_info`/`jstat` 显示堆提交扩张（Young 651 MB + Old 730 MB 已提交约 1381 MB）与线程/direct buffer 原生内存共同推高 RSS。
- 无 Probe 对照（`evidence/p14-long-control-2026-12-26/summary.md`）：不加载 `nocturne-probe.jar` 的 Forge 1.8.9 同存档 10 次世界重进（`TEST_SAVE=... ./probe/forge189/run.sh`，临时 gameDir 无 mods），Netty 线程 9→37（约 2.8/次）、线程总数 61→91、RSS 1831→2015 MB（+10.04%）、FD 179→180 稳定；方向/量级与 Probe 组长稳一致，确认 **Netty 线程累积为 Forge 1.8.9/Minecraft 上游行为，非 Probe 引入**；Probe 组幅度更大包含多 10 次世界重进、100 次 GUI 操作与 10 次 GUI 重启。
- 源码根因：Forge 1.8.9 `NetworkSystem` 静态 `NioEventLoopGroup`（`Netty Server IO #%d`）与 `NetworkManager` 静态 `LocalEventLoopGroup`（`Netty Local Client IO #%d`）使用 `nThreads=0`（默认 2×CPU；本机 20 CPU → 每组 40 上限）；`NetworkSystem.b()` 只关闭 channel、不调用 `shutdownGracefully`；`Minecraft.loadWorld(null)` 的 `initiateShutdown`/server 线程退出 `stopServer` 不关闭静态组，每个新世界 local channel 轮询下一个 event loop，约 +2 线程/世界直至上限。
- Probe/Overlay 清理：`Probe.previousWorld`、`WorldOverlay.collisionWorld`/`cachedCollision`/`serverTracked`（同步清空、删无用 `level`）、`KillAuraOverlay`/`ScaffoldOverlay` unsupported 清理、`StealerOverlay.lastLower`（含 null 保护）、`InvManagerOverlay.lastScreen`；`HudOverlay.worldRef`/`lastTargetEntity` 原已清；无订阅泄漏。清理避免额外世界/屏幕引用，但无法安全消除上游静态 Netty 线程组（反射 `shutdownGracefully` 会破坏后续单机/网络连接，禁止）；`-Dio.netty.eventLoopThreads=2` 仅可选 JVM 限流、需另行验证。
- 结论：**FAIL**（上游 Forge 1.8.9 Netty 线程累积；RSS 超过 15% 告警阈值）。需用户决定接受该上游限制，或更换锚点/调整计划；2026-12-27 清理后复测已完成并仍 **FAIL**（RSS +32.71%、线程 57→97/Netty 46；`evidence/p14-long-rerun-2026-12-27/`）；Fabric 26.3 替代锚点亦 **FAIL**，无 Probe 对照确认上游 Netty/RSS 累积（`evidence/p14-long-26.3-2026-12-27/`）。历史证据：`evidence/p14-long-2026-12-26/`、`evidence/p14-long-control-2026-12-26/`。

## 场景差异与缺口

- HUD 轮次与 all-off 已对齐同一存档/固定相机/第一人称静止场景（非同时间段，跨时段波动约 2-3ms）；HUD 增量按同场景 all-off 20.186ms 计算为 -2.560ms/-12.7%，早期 18.79ms 为不同场景采样。
- 原游戏状态（不加载探针 jar）仍缺精确帧时间基线：2026-12-27 审计确认本机无 `mangohud`/`PresentMon`/`apitrace`/`intel_gpu_top`/`perf`/`vkcapture`/`vkbasalt`/`fpsmon`/`dstat`，仅有 `nvtop`/`nvidia-smi`/`vkcube`/`vulkaninfo`/`glxgears`/`glxinfo`（均无 Minecraft 帧时间采集能力）；最小解锁条件为安装 MangoHud/PresentMon 或允许最小外部帧采样，否则无法精确测不加载 probe 的原游戏帧时间，亦无法计算相对原游戏的 5%/0.5ms 增量判定。
- 四锚点均有三轮基线：1.8.9（all-off 20.186ms、同场景 HUD 17.626ms、GUI 17.072ms/最差 18.519ms；固定原存档/1248×743）；1.21.11 Fabric（P95 中位数 36.448ms、最差 36.682ms、约 30fps、416×248、reference 场景）；26.3 Fabric（P95 中位数 35.313ms、最差 35.740ms、约 30fps、416×248、同场景升级副本、准备 21s/90 verified）；1.16.5 Fabric（原基线 P95 中位数 16.770ms、最差 24.991ms、新建世界树顶/624×372、准备 167s、Round2 抖动 112 帧 >50ms；2026-12-27 三轮复测未复现：P95 26.54/25.44/26.28ms，Round2 max 49.70ms/0 帧>50ms，`evidence/p14-anchor-1.16.5-rerun-2026-12-27/`）。四锚点场景/分辨率/负载不同，不可直接比较；1.8.9 有 all-off/HUD/GUI 三态三轮，其他锚点仅单状态三轮；14.1 保持 PARTIAL（原游戏基线缺外部帧采样工具、四锚点不可直接比较、原最小 jar 未留存）。

## 2026-12-27 外部帧采样工具审计

- 缺失工具（全部 `command -v` 不可用）：`mangohud`、`PresentMon`、`apitrace`、`intel_gpu_top`、`perf`、`vkcapture`、`vkbasalt`、`fpsmon`、`dstat`。
- 现有工具：`nvtop`、`nvidia-smi`、`vkcube`、`vulkaninfo`、`glxgears`、`glxinfo`；其中 `nvtop`/`nvidia-smi` 仅 GPU 利用率/显存，`vkcube`/`vulkaninfo`/`glxgears`/`glxinfo` 为探测/信息工具，均无 Minecraft 帧时间采集。
- `probe/forge189/run.sh` 默认临时 gameDir 不加载 mods（无 Probe）；无 Probe 的 Forge 1.8.9 可复用存档/相机运行。若安装 `mangohud` 可采集原游戏帧时间，但安装需要网络/root，当前为外部阻塞；原最小 jar 未留存，无法直比。
- 结论：P14.1 原游戏外部帧采样仍缺，14.1 保持 PARTIAL。

## 待执行

- 为四个锚点分别固定场景与相机路线；1.8.9、1.21.11、26.3、1.16.5 均已完成三轮基线（场景/分辨率不同，不可直接比较）。
- 剩余状态：原游戏基线（需 MangoHud/PresentMon 或最小外部帧采样工具）待补；1.8.9 接入后全部关闭 3 轮、常用 HUD+标签框同场景 3 轮（P95 中位数 17.626ms、最差 19.346ms）、GUI 展开 3 轮（P95 中位数 17.072ms、最差 18.519ms）已完成；1.16.5 Round2 抖动 2026-12-27 复测未复现（`evidence/p14-anchor-1.16.5-rerun-2026-12-27/`）。
- 原游戏基线工具缺口仍待补；四锚点场景/分辨率差异与原最小 jar 未留存仍限制直比；1.16.5 Round2 抖动 2026-12-27 复测未复现；14.1 保持 PARTIAL。
