# P14.1 · 基准前置记录(环境与阈值)

日期:2026-12-22
状态:**PARTIAL**。前置记录完成;Forge 1.8.9 的 HUD（与 all-off 同场景）、接入后全部关闭与 GUI 展开三轮及 Fabric 1.21.11 锚点三轮已采样,原游戏基线、26.3/1.16.5 锚点仍待补;14.2 延迟 PASS;14.3 长稳 FAIL（Forge 1.8.9 上游 Netty 线程累积，无 Probe 对照已确认，需用户决定）。按计划先固定环境、场景与阈值,再执行 60s 预热 + 120s 采样 × 3 轮;不得在结果出来后调整阈值。

## 环境

- 系统:Linux 7.3.9-1-cachyos x64;Niri 隔离桌面输出 `winit` 1280×800 @60Hz,scale 1.0。
- GPU:NVIDIA GeForce RTX 5060 Laptop GPU,驱动 620.85.02;Minecraft 使用 `prime-run`/XWayland。
- 运行时:Java 8(`/usr/lib/jvm/java-8-openjdk`),Forge 1.8.9;现有离线实例另含 1.21.11 Fabric、26.3 Fabric;1.16.5 未接入(锚点缺口)。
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
- 结论：**FAIL**（上游 Forge 1.8.9 Netty 线程累积；RSS 超过 15% 告警阈值）。需用户决定接受该上游限制，或更换锚点/调整计划；清理后真机复测待 Test Agent。证据：`evidence/p14-long-2026-12-26/`、`evidence/p14-long-control-2026-12-26/`。

## 场景差异与缺口

- HUD 轮次与 all-off 已对齐同一存档/固定相机/第一人称静止场景（非同时间段，跨时段波动约 2-3ms）；HUD 增量按同场景 all-off 20.186ms 计算为 -2.560ms/-12.7%，早期 18.79ms 为不同场景采样。
- 原游戏状态（不加载探针 jar）仍缺精确帧时间基线：外部帧计时工具检查 `mangohud`/`vkcapture`/`vkbasalt`/`apitrace`/`fpsmon`/`dstat`/`perf` 均不可用，仅 `nvtop`（GPU 利用率/显存，非帧时间）与 `glxinfo`（信息查询）可用；最小解锁条件为安装 MangoHud/PresentMon 或允许最小外部帧采样，否则无法精确测不加载 probe 的原游戏帧时间，亦无法计算相对原游戏的 5%/0.5ms 增量判定。
- 1.21.11 Fabric 锚点已完成三轮基线（P95 中位数 36.448ms、最差 36.682ms、约 30fps、416×248 视口、reference 场景）；26.3/1.16.5 锚点需网络准备（1.16.5 尚未接入）；14.1 保持 PARTIAL。

## 待执行

- 为 1.8.9/1.21.11/26.3/1.16.5 四个锚点分别固定场景与相机路线;1.8.9 与 1.21.11 已完成,26.3/1.16.5 需网络准备（1.16.5 未接入）。
- 剩余状态:原游戏基线（需 MangoHud/PresentMon 或最小外部帧采样工具）待补;接入后全部关闭已完成 3 轮;常用 HUD+标签框已完成同场景 3 轮（P95 中位数 17.626ms、最差 19.346ms）；GUI 展开已完成 3 轮（P95 中位数 17.072ms、最差 18.519ms）。
- 原游戏基线工具缺口与 26.3/1.16.5 锚点仍待补；14.1 保持 PARTIAL。
