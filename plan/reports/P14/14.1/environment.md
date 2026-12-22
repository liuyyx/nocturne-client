# P14.1 · 基准前置记录(环境与阈值)

日期:2026-12-22
状态:**前置记录完成,采样 TODO**。按计划先固定环境、场景与阈值,再执行 60s 预热 + 120s 采样 × 3 轮;不得在结果出来后调整阈值。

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
- **HUD+标签框三轮实测**(Forge 1.8.9、1280×800、固定场景、每轮 60s 预热 + 120s 采样):
  - 第 1 轮:7816 帧,P95 19.05ms、P99 20.11ms、max 24.17ms、>50ms 0;RSS 1.37–1.55GB、线程 56、FD 183、CPU 208.18%、GPU 7%/显存 2563MB。
  - 第 2 轮:7930 帧,P95 18.79ms、P99 20.19ms、max 24.48ms、>50ms 0;RSS 1.73–1.89GB、线程 56、FD 183、CPU 204.97%、GPU 7%/显存 2575MB。
  - 第 3 轮:7849 帧,P95 18.74ms、P99 19.90ms、max 23.24ms、>50ms 0;RSS 1.74–1.90GB、线程 56、FD 183、CPU 212.19%、GPU 7%/显存 2575MB。
  - 三轮 P95 中位数 18.79ms,最差 19.05ms;证据 [hud-r1-frames.json](hud-r1-frames.json)、[hud-r2-frames.json](hud-r2-frames.json)、[hud-r3-frames.json](hud-r3-frames.json)、[hud-r1-resources.json](hud-r1-resources.json)、[hud-r2-resources.json](hud-r2-resources.json)、[hud-r3-resources.json](hud-r3-resources.json)、[hud-summary.json](hud-summary.json)。

## 待执行

- 为 1.8.9/1.21.11/26.3/1.16.5 四个锚点分别固定场景与相机路线;当前缺 1.16.5。
- 剩余状态:原游戏、接入后全部关闭、GUI 展开各执行 60s 预热 + 120s 采样 × 3 轮并记录资源;HUD 状态已完成 3 轮。
