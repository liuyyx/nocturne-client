# P00–P08 · FOUNDATION_READY + P07 ACCEPTANCE B + P08 本机范围完成（只读计划的独立进度表）

最新状态见文末；[交接与复跑入口](foundation/README.md)、[P04 报告](P04/report.md)。以下按时间保留历史现场。

原工作树 f19d5881 无测试样例；旧快照 50b30594 在本地 Git 对象库。未改旧工程。原有实例仅 1.8.9 和 26.2；已单独准备另两个锚点。1.16.5 等 P02 通过再接。没有通过的阶段。

### 00.4 三版静态冒烟记录（不是六轮通过）

- 1.21.11：[独立原版框](P00/00.4/exploration/boxes121.png)、[OpenGL 设备](P00/00.4/exploration/device121.png)、[HUD](P00/00.4/exploration/hud121.png)、[加载记录](P00/00.4/exploration/hud121.log)。Fabric Loader 0.20.1，API 0.141.7，Java 21。
- 26.3：[基线](P00/00.4/exploration/baseline263/)、[Vulkan 设备和加载记录](P00/00.4/exploration/hud263.log)、[HUD](P00/00.4/exploration/hud263.png)。Loader 0.20.1，API 0.169.0，Java 25。两版为本地单人，在线服务未认证，音频不可用。Fabric HUD 回调使用宿主投影，图像仅为静态抽查。
- 1.8.9：旧的立体框已换成与两版共用的 `Markers.java` 八角投影外接矩形。Forge RenderWorldLastEvent + GLU。[原版框同屏](P00/00.2/exploration/shared-boxes.png)、[关名](P00/00.2/exploration/shared-off.png)、[背向](P00/00.2/exploration/shared-behind.png)、[日志](P00/00.2/exploration/shared189.log)。[三版构建摘要](P00/00.4/exploration/shared.sha256)。Fabric 画面采集于[新增旧版 N 键方法前](P00/00.4/exploration/hud.sha256)，重编译后仍须真机回归。早期窗口联调结果亦待重测。

Fabric 重建：`python3 probe/fabric/prepare.py <版本> <新缓存目录> /home/liuyyx/.minecraft`，仅复用校验匹配的库与资源，其余从 Mojang 与 Fabric 获取。[1.21.11](P00/00.4/exploration/1.21.11.log) / [26.3](P00/00.4/exploration/26.3.log)。隔离 Niri 内以 `TEST_SAVE='<首轮目录>/saves/New World' probe/fabric/run.sh <缓存目录>/<版本>` 运行无标记基线，在副本上完成世界升级并退出。用 JDK 25 执行 `probe/fabric/build.sh <缓存目录>/<版本> <基线实例目录>`；1.21.11 使用基线生成的 intermediary 包。再运行 `PROBE_JAR=<缓存目录>/<版本>/probe.jar TEST_SAVE=<基线实例目录>/saves/Reference NOCTURNE_STATE=<独立设置目录> probe/fabric/run.sh <缓存目录>/<版本>`。不要共用正在运行的实例或设置目录。

## 00.1 / 00.2 · 1.8.9 Forge 11.15.1.2318 实机探索，未签字

预期：原版两个可见盔甲架的碰撞框与青色框重合，墙后第三个不显示，绕到侧面第三个可见。反例：软件后端、字体错纹理、显示被挡标签或背向残留。

Linux 7.3.8-1-cachyos，Niri isolated winit 1280×800，比例 1，窗口实际 1248×743，JDK 8u514，en_US，GUI auto，FOV 70，120 fps 上限、垂直同步。默认 [llvmpipe](P00/00.1/exploration/gpu)，prime-run 后 [RTX 5060 Laptop，620.85.02](P00/00.1/exploration/hardware.png)。OpenAL 不可用，本轮无声。

1. 在隔离桌面用绝对路径执行 `MC_ROOT=/home/liuyyx/.minecraft ./probe/forge189/run.sh`，不要依赖隔离 HOME（[失败](P00/00.2/exploration/mod1.log)）。脚本每次打印新实例目录。新建创造、超平坦、无建筑世界，逐行输入 [场景命令](../../probe/forge189/scene.txt)。用 F3+B、F2 保存[独立原版参照](P00/00.1/exploration/reference.png)，退出游戏。[生成记录](P00/00.1/exploration/first.log)。
2. `MC_ROOT=/home/liuyyx/.minecraft TEST_SAVE='<首轮目录>/saves/New World' ./probe/forge189/run.sh --markers` 编译并启动副本。首次 [Right 纹理错误](P00/00.2/exploration/bad-texture.png)，原生 GL 属性恢复未同步宿主纹理缓存。同步绑定并重置颜色后 [开启](P00/00.2/exploration/enabled.png) → N [关闭](P00/00.2/exploration/off.png) → N [恢复](P00/00.2/exploration/restored.png)。[构建摘要](P00/00.2/exploration/fixed.sha256) · [日志](P00/00.2/exploration/mod3.log)。
3. `/tp @p 0.5 4 0.5 180 0` [背向](P00/00.2/exploration/behind.png)，`/tp @p 3.5 4 0.5 20 0` [侧面](P00/00.2/exploration/side.png)，[退出世界](P00/00.2/exploration/exit.png)。仅静态抽查，不能证明首帧无残影。

00.3：`python3 -B -m unittest discover -s probe -p test_score.py -v` [合成反例](P00/00.3/exploration/synthetic.log)拒绝上一帧相机、偏离 8px、跨世界、过期时间、隐藏帧误画、样本不足和运动 P95 超限。仍需横移目标、连续独立参考、实际 1080p 和 720p、急停及重复冷启动。P02/P03 不得提前冻结或签字。

## P01 · ACTIVE

01.1/01.2 初始无 Rust 工程。预期：独立窗口显示保存状态，Java 重连后仅应用当前修订。反例：旧会话确认或断连不能更改已保存的意图。先测独立窗口，不能代替按住覆盖验收。

`cargo build --locked --manifest-path probe/panel/Cargo.toml`，Rust 1.100.1、GTK 4.24.2。新建仅当前用户可读写的空测试目录，将该绝对路径作为 `NOCTURNE_STATE` 传给上面的 `--markers` 命令；在同一个目录内用 `GSK_RENDERER=vulkan GSK_DEBUG=renderer <绝对路径>/nocturne-panel` 启动。联调时由 Rust 管理开关，N 仅供无外置进程的单独测试。[文件摘要](P01/01.2/exploration/build.sha256) · [游戏日志](P01/01.2/exploration/linked.log)。

[首次窗口](P01/01.2/exploration/panel-on.png) → [关闭名字](P01/01.2/exploration/panel-off.png) → 关闭面板、恢复游戏后[仅框](P01/01.2/exploration/game-off.png) → [新会话恢复](P01/01.2/exploration/reopen.png)（对照 [原请求](P01/01.2/exploration/off/request) 与 [新请求](P01/01.2/exploration/restarted/request)）。[350 ms 时仍是上一修订](P01/01.2/exploration/early-ack.log)，不能按点击直接显示已生效；两次 200 ms 同步和控件动画后，以 700 ms 采样[连续 50 次点击](P01/01.2/exploration/cycles.log)，修订 3–52 均匹配实际回执，[游戏恢复名字](P01/01.2/exploration/game-on.png)。时间为采样间隔，不是延迟达标声明。Java `-ea nocturne.SettingsTest` 的[重复、乱序、版本不符及重启](P01/01.2/exploration/java.log)为逻辑测试，不能签真实断连全过。

### 01.3 能力矩阵（UNKNOWN 不是不支持）

|平台|窗口与焦点|缩放、设备与全屏|
|---|---|---|
|Linux Niri Wayland|GTK 独立窗口由 Niri 平铺；获得焦点导致游戏[暂停](P01/01.2/exploration/focus-loss.png)，不能当覆盖使用|100%，[GskVulkanRenderer](P01/01.2/exploration/panel1.log)，物理 Vulkan 设备未确认；无边框及独占 UNKNOWN|
|XWayland|游戏为窗口化 LWJGL 2，GLX 用 prime-run；非原生 X11 桌面|见 00.1；原生 X11 的窗口定位、焦点、DPI、Vulkan、全屏 UNKNOWN|
|Windows|候选 [SetWindowPos](https://learn.microsoft.com/en-us/windows/win32/api/winuser/nf-winuser-setwindowpos)，不以置顶代替焦点控制|[Per Monitor V2](https://learn.microsoft.com/en-us/windows/win32/hidpi/wm-getdpiscaledsize)，Vulkan、三种窗口模式、焦点与 DPI 实测 UNKNOWN|
|macOS|候选 [NSPanel](https://developer.apple.com/documentation/appkit/nspanel)，按 backingScaleFactor 核对像素|[MoltenVK](https://github.com/KhronosGroup/MoltenVK) 候选，实际后端、焦点、DPI 和三种窗口模式 UNKNOWN|

OBS 捕获均未测。

### 01.1 / 01.2 · Niri + Forge 1.8.9 复测，ACTIVE

[当前摘要](P01/01.1/hold/current.sha256)。独立窗口和按住覆盖为互斥启动方式；后者在相同命令前加 `NOCTURNE_HOLD=1`，在游戏内按右 Shift。单人世界左上角聊天框测试中输入[大写 A](P01/01.1/hold/chat.png)，未打开面板。最初失焦导致[自动暂停](P01/01.1/hold/paused.png)，改为覆盖期间临时关闭失焦暂停并在结束时恢复。第一次跨调用点击时按键已释放，点击落在[游戏测试墙](P01/01.1/hold/expired-key.png)，恢复场景后改为按住期间先检查实际焦点再操作。

在标题栏拖动中松开 Shift 时，[游戏收到剩余鼠标移动](P01/01.1/hold/drag-release-failed.png)，读取指针修饰位[仍失败](P01/01.1/hold/drag-release-failed2.png)。改为无原生标题栏浮窗，按下鼠标时延后到释放再收起。隔离桌面 `wtype -P Shift_R -s 1200 -p Shift_R`，约 550 ms 后拖动 1100 ms，[开关拖动](P01/01.1/hold/switch-release.png)及[上部拖动](P01/01.1/hold/title-release.png)均未观察到镜头偏转。[按住点击](P01/01.1/hold/client-on.png)恢复名字。右 Shift 每次 640 ms，[20 次按键](P01/01.1/hold/retest.log)与 [Niri 20 个浮窗 ID 开闭](P01/01.1/hold/focus4)匹配，[末帧](P01/01.1/hold/retest20.png)返回游戏。独立窗口[松键仍显示](P01/01.1/standalone/shift.png)，[20 次新进程及回执](P01/01.1/standalone/rounds.log)、[窗口事件](P01/01.1/standalone/standalone-events)一致。独立模式非按住模式，游戏失焦时正常暂停。

游戏退出后[断连修改](P01/01.2/reconnect/offline.png)，[旧确认](P01/01.2/reconnect/ack)没有使[新请求](P01/01.2/reconnect/request)显示已生效；[重新进入世界](P01/01.2/reconnect/connected.png)后[回执匹配](P01/01.2/reconnect/applied)。尚缺按键和游戏点击计数仪表、最小化和跨应用切出矩阵、协议错误提示、另一轮干净进程全量回归。当前 P00 应优先补齐独立逐帧标定和急转。P02、P03 未解锁。

## 停止测试检查点 · 2026-12-13

用户明确要求“别测试了”，已停止隔离桌面，不再启动验收。

- 公共 `Markers` 与 GLU/宿主投影分离，新增独立 CPU 矩阵/相机真值、JSONL 逐帧日志及故障评分；修复了完全位于屏幕外时 AABB 被错误钳到视口边缘的问题。`ReferenceProjectionTest` 5 项、`MarkersTest`、`test_frame_log.py` 3 项、历史配置/生命周期 12 项均通过。
- 1.8.9 当前构建两轮通过：[r1](P00/00.4/189-center-final-r1/summary.json) 2192 屏上帧、945 运动可见帧、P95 0.648px、最大 0.700px；[r2](P00/00.4/189-center-final-r2/summary.json) 1464/773、P95 0.656px、最大 0.700px。故障样本均拒绝。
- 1.21.11 自动 GUI scale 4 的 P95 2.664px 失败已保留；明确 GUI scale 2 后两轮通过：[r1](P00/00.4/12111-gui2-final-r1/summary.json) 1403/1101、P95 1.318px、最大 1.408px；[r2](P00/00.4/12111-gui2-final-r2/summary.json) 1376/1110、P95 1.319px、最大 1.373px。
- 26.3 [r1](P00/00.4/263-final-r1/summary.json) 通过：1183/989、P95 1.344px、最大 1.398px。第二轮只完成世界启动和 1080p/F8 前置，未执行正式运动，记 NOT RUN。
- Java 已按 Nyx 的 4 空格、K&R、清晰布局和关键双语注释整理；提交约定已记录，未创建提交。P02 仅独立历史故障探针完成，P03 未做。不得签 FOUNDATION_READY。

## 2026-12-14 · P00 / P01 续验（替代上方停止检查点）

- 26.3 [第二次独立冷启动](P00/00.4/263-cold-r2/)：1920×1080，GUI 2，FOV 70，1346 可见帧，1122 运动可见帧，运动 P95 1.334px，最大 1.389px。[原生急停截图序列](P00/00.4/263-cold-r2/screenshots/)与 [逐帧记录](P00/00.4/263-cold-r2/frames.jsonl)一同保存。沿用 `probe/motion.sh`，快转段振幅由 400 改为 600 个输入单位；开始静止 5 秒，第 15 秒起以 `probe/capture.sh 18 18` 抽取原生截图。截图只用于抽查，不视作每次呈现的逐帧录像。
- 上方五轮和本轮逐个重算，六份 `metrics.json` 均过门槛，含实际日志帧率和最差绘制帧号。六组上一帧与 8px 反例全部拒绝。`python3 -B -m unittest discover -s probe -p test_frame_log.py` 四项通过。
- 1280×720、FOV 80、GUI 2（Forge）或 1（Fabric），同一评分器：[Forge](P00/00.4/189-alt720/normal.json) 1257、[1.21.11](P00/00.4/12111-alt720-r2/normal.json) 1503、[26.3](P00/00.4/263-alt720-r5/normal.json) 244 运动可见帧；三组均通过且拒绝两种故障。前两版相对输入参数 `20000 200 240 5`，26.3 先预热再 F8 归位，参数 `32000 250 320 10`。保留未定位、首个相对事件偏转和速度不足的早期样本，不合并计分。
- [横移入遮挡](P00/00.4/189-moving/)：Forge F8 后 `/entitydata @e[type=ArmorStand,name=Left] {Motion:[0.75d,0.2d,0.0d]}`，独立参考左缘从 781.30 移到 631.46，首个不可见采样即 `measured=null`；固定 Right 仍可见。按盔甲架碰撞体八角外接矩形、头顶锚点验收，不拟合模型轮廓。
- [P01 输入仪表](P01/01.1/input-trace/)：独立设置目录，Forge 加 `NOCTURNE_TRACE_INPUT=1`，面板加 `NOCTURNE_HOLD=1`。20 轮 `wtype -P Shift_R -s 850 -p Shift_R`，按后 560ms 和松后 450ms 采样，20 次覆盖及 20 次返回游戏相符。另测面板点击、文本输入、切到 Kitty 和 `xdotool windowminimize`。Forge 收到的鼠标按下计数为 0，最终无 Shift、已抓回鼠标。Niri 下最小化请求未隐藏窗口，不声称实测真实最小化；切出至 Kitty 时覆盖已隐藏。

- 独立窗口与按住覆盖均按前述场景做过 20 次；新版面板的[50 次实际修订](P01/01.1/input-trace/final50.log)逐项核对请求、值、心跳与回执，松键后[游戏抓取恢复且点击计数为零](P01/01.1/input-trace/final-inputs.log)。首次后台驱动因工具生命周期中断，改为前台完整一轮。仅 Linux Niri 窗口化签验，其他平台仍按矩阵。
- P00、P01、P02 按上述锚点范围通过，解锁 P03。[契约](P02/contract.md)、[封存摘要](P02/common.sha256)、[历史回归与协议结果](P02/guard-results.log)。下方为早期检查点，非最新状态。

## P02 / P03 · 历史阻塞（下方签字取代）

- P02 的开关消息现以 `probe/intent-cases.tsv` 为两端共同样本：合法请求应通过，畸形 UUID、带符号或溢出的修订号及不兼容版本应拒绝，不确认无效请求。Java `SettingsTest` 与 Rust `intent_contract` 均通过。改动后的面板尚未做真机往返。
- P02 生命周期探针：更新抛错后只清理一次，保留原始异常及清理异常，邻近模块继续更新，失败模块只在显式恢复后重启。`HistoryGuardsTest` 13 项通过。尚未接入游戏宿主，不能当作真机故障隔离证据。
- P02 视角采集接入三版帧日志：Forge 1.8.9 读取整数，Fabric 1.21.11 比较映射常量，Fabric 26.3 读取直接枚举。缺失或未知值记 `UNAVAILABLE`。三版编译通过；`HistoryGuardsTest` 14 项及帧日志评分测试 3 项通过。包装值仅有模拟用例。
- Fabric 1.21.11 隔离单人世界按 F5：第一人称、第三人称后视、第三人称前视均已写入[帧日志转移记录](P02/camera-12111/transitions.jsonl)，同目录附画面。首次即时读取滞后一批；关闭前的回切第一人称未出现在日志，回切不计通过。
- Forge 1.8.9 使用显式 `MC_ROOT` 启动隔离副本，F5 完整循环通过：[帧日志](P02/camera-189/transitions.jsonl)依次记录第一人称、第三人称后视、第三人称前视、回到第一人称，同目录保留四张原生截图。
- Fabric 26.3 隔离单人世界的 F5 完整循环已通过：[帧日志](P02/camera-263/transitions.jsonl)依次记录第一人称、第三人称后视、第三人称前视、回到第一人称，同目录保留四张原生截图。
- Fabric 26.3 修改后急转复测未通过：[评分](P02/263-rapid/normal.json)记录 1473 帧、物理截图 1920×1080，但 X11 回放未改变相机，运动帧为 0。此轮不计 P00/P02 通过；应先单独验证输入后端和短转头，再执行整轮。
- 26.3 急转复测：确认 X11 焦点为游戏，短回放实测偏航从 0° 到 39.6°；重新 F8 定位后，[正式运动复测](P02/263-rapid-r2/normal.json)通过（1059 运动可见帧，P95 1.333px，最大 1.392px）。上一帧和 8px 反例均拒绝。与失败尝试同一进程，不冒算独立冷启动。
- P01 断连专项回归通过：[Forge 1.8.9 + Vulkan 面板](P02/reconnect/)先在线确认修订 1，退出游戏后关闭标签得到修订 2，旧确认不匹配且面板显示等待；冷启动同版本并进世界后修订 2 收到匹配回执，标签消失。首次回执检查早于载入完成，最终以实际画面和匹配回执为准。
- 世界退出不再沿用旧世界生效状态；Forge 与 Fabric 从客户端 tick 清除，保留用户意图。Fabric 1.21.11 [同进程回归](P02/world-exit-12111/)通过：退出到标题后旧回执不再刷新，重新进入世界后同一修订获得新回执。两版 Fabric 构建和 Java `SettingsTest` 通过。
- Fabric 1.21.11 最新生命周期构建的[急转回归](P02/12111-rapid/normal.json)通过：1920×1080、GUI scale 2，982 运动可见帧，P95 1.320px，最大 1.399px。上一帧和 8px 反例均拒绝。
- Forge 1.8.9 最新构建的[急转回归](P02/189-rapid/normal.json)通过：1920×1080，870 运动可见帧，P95 0.667px，最大 0.704px。上一帧和 8px 反例均拒绝。
- Fabric 26.3 最新生命周期构建冷启动后[急转通过](P02/263-rapid-latest/normal.json)：1920×1080、GUI scale 2，1048 运动可见帧，P95 1.325px，最大 1.397px；上一帧和 8px 反例均拒绝。首次 F8 未定位，启动前置阻断正式采集；确认坐标后才开跑。
- Forge 1.8.9 [标签故障注入](P02/label-fault-189/)通过：只记录一次原始异常，画面仍有框；按两次 N 显式关闭再开启后，标签恢复。`MarkersTest` 同时断言跨帧不重试、框继续绘制。该现场只覆盖文字绘制故障，不代表缺失适配字段等场景通过。
- [Forge + Vulkan 面板故障恢复](P02/label-fault-panel/)通过：当前启用修订收到失败回报，面板显示绘字失败而框保持；通过面板关闭再开启后，修订 3 收到正常回执、标签重现。Rust 当前修订及协议用例、Java `MarkersTest` / `SettingsTest`、两版 Fabric 构建均通过。
- Forge 1.8.9 在面板恢复后的同一游戏进程[急转通过](P02/189-after-fault/normal.json)：1010 运动可见帧，P95 0.686px，最大 0.704px。上一帧和 8px 反例均拒绝。
- [能力状态联调](P02/world-capability/)：Forge 1.8.9 和 Vulkan 面板在主菜单返回 `not-ready`，进单人世界后同一修订转为已应用。两种状态均有画面和回执。`unsupported` 目前只有面板解析用例，无现场证据。
- Forge 1.8.9 [缺相机字段注入](P02/camera-missing-189/)通过：初始化只记录一次缺字段警告，帧视角为 `UNAVAILABLE`，标签与框仍绘制。与 [正常字段的三视角往返](P02/camera-189/)分别保存证据。
- Fabric 1.21.11 公共渲染故障隔离后[冷启动急转通过](P02/12111-after-fault/normal.json)：1112 运动可见帧，P95 1.316px，最大 1.399px；两个故障样本均拒绝。
- Fabric 26.3 公共渲染故障隔离后[冷启动急转通过](P02/263-after-fault/normal.json)：1070 运动可见帧，P95 1.335px，最大 1.410px；两个故障样本均拒绝。
- [P02 候选契约](P02/contract.md)的不支持场景已通过[专用服真机验证](P02/loopback-12111/)。保留[原 LAN 认证失败记录](P02/loopback-blocked/)。经用户授权，使用 SHA-1 校验通过的 1.21.11 官方服务端，客户端和服务端在同一 `unshare -Urn` 环境中，仅启用 lo，监听 `127.0.0.1:25471`，仅此隔离实例关闭在线认证。
- Fabric 1.21.11 入服后修订 1→2→3（开→关→开）均返回匹配请求的 `unsupported`，面板提示仅支持单人世界，帧日志为空。断开后同一修订 3 转为 `not-ready`。此项不代表 P02 整体封存。
- P03 预查：备用 Mojang 入口获取的 [1.16.5 元数据](https://launchermeta.mojang.com/v1/packages/fba9f7833e858a1257d810d21a3a9e3c967f9077/1.16.5.json)、资产索引 `1.16` 和客户端 JAR 均通过 SHA-1 校验，位于隔离缓存。Java 8；Linux 原生库采用旧式分类器。索引内 2596 个唯一资源哈希，现有缓存仅有 565 个对应路径（内容未逐一校验）。未改适配器，未启动第四版本，未生成交接包。P03 仍须等 P02 封存，按 03.1 边界执行。不得签 FOUNDATION_READY。

## 2026-12-14 · FOUNDATION_READY

以本节替代前述检查点。范围为 Linux Niri 窗口化、离线单人样例。只读总计划未改写。下一步由操作者切换执行模型，按 [交接包](foundation/README.md) 独立复跑 03.2，记录 04.1；失败回 P03。其余 62 张表未验。

- P00 00.1–00.4 PASS。交接包表内前三版各两轮实测 1080p，逐轮见 `turns.json` 和 `normal.json`。各方向至少 64 次合格转向，每轮至少 930 运动可见帧，运动 P95 ≤1.338px，最大 ≤1.400px；上一帧与偏移 8px 均拒绝。[旧五轮](P00/00.4/underturn.json)、[菜单误采](P00/00.4/189-turn90-r2/)、[26.3 快速入世转幅不足](P00/00.4/263-turn90-r2/turns.json)不计。26.3 从菜单入世，短测 2000 10 600 5 确认实际达到 90°，F8 后再采。
- P01 01.1–01.3 PASS（本机）。[独立窗口](P01/01.1/standalone/rounds.log) 20 个唯一会话，[覆盖](P01/01.1/input-trace/focus.log) 20 对焦点，[连续 50 次](P01/01.1/input-trace/final50.log)修订与值一致，游戏误收 0。未实测平台仍 UNKNOWN。
- P02 02.1–02.3 PASS。[契约和故障证据](P02/contract.md)；15 项冻结摘要及 [接入后清单](P03/after.sha256)复核一致。Java 历史保护 14 项、投影 5 项、标签隔离及设置回归、Rust 2 项、逐帧评分 4 项通过。
- P03 03.1–03.3 PASS。[接入差异](P03/changes.diff)仅 1.16.5 目录与 Fabric 构建声明。两轮运动可见 1014 / 1102 帧。[面板请求和回执](P03/panel/)可追溯到[断连后恢复画面](P03/panel/reconnected.png)。[首次空环境编译失败](P03/rehearsal-failed-locale/build.log)后固定 UTF-8，从新目录重做[演练](P03/rehearsal/)，110 秒；上一帧及偏移均失败，正常回放通过，实测左右 65 / 63 次。

## 2026-12-14 · P04 完成（新增设置范例、旧版导入、回归）

报告与完整现场:[P04/report.md](P04/report.md)。

- 04.1 PASS。新缓存目录重建 `1.16.5 2657 verified`；空状态目录下 [round1](P04/04.1/round1/) 1182 可见 / 1003 运动可见，P95 1.304px，最大 1.384px，左右 68/70 次；[round2](P04/04.1/round2/) 1227 / 1038，P95 1.335px，最大 1.406px，左右 61/69 次；两轮上一帧与 8px 均拒绝。
- 04.2 PASS。新增 `nameScale`（整数百分比 50..200，默认 100）。界面 50/125/200、配置 50/200/125、冷重启 125 均已比对落盘、请求回执与游戏日志（1.16.5 行高 5/11/18px）。负值、未知 ID、缺值、空文件面板明示错误、只读、不改最后合法值。断连改为 175 后重连只应用 1 次。证据:[04.2/](P04/04.2/)。
- 04.3 PASS。脱敏样本 [legacy-v1.json](../../probe/migration/legacy-v1.json)，字段对照 [mapping.md](../../probe/migration/mapping.md)；预览不写、应用写 `names true / nameScale 150`、重复导入 `no changes`、旧样本哈希不变、未来版本 `2` 拒绝且目标哈希不变。证据:[04.3/](P04/04.3/)。
- 公共契约解释:协议字段/所有权/生命周期/回执语义未变，仅按 02.1 允许的模块扩展新增设置 ID 与数值类型;配置旧单行兼容。P02 冻结 15 项中仅 `Settings.java` 与 `panel/src/main.rs` 改动，其余摘要不变;新基线 [P04/common.sha256](P04/common.sha256)。
- 回归:P00 四宿主改动渲染后各重跑一轮 90° 场景均通过（[189](P04/regress/189/)、[1165](P04/regress/1165/)、[12111](P04/regress/12111/)、[263](P04/regress/263/)），另两反例全拒绝;Forge 面板名字关开回执匹配。Java/Rust/Python 全部单测通过。下一步优先 P05，P10、P11 可并行。

## 2026-12-15 · P05 完成（公共控件、双界面基础、文字与动画）

报告与现场：[P05/report.md](P05/report.md)、[05.3/](P05/05.3/)。

- 05.1 PASS：XWayland XIM（fcitx5 + Rime）真实预编辑并提交 `Nocturne你好`；焦点/裁剪/滚动、选区替换、退格、粘贴、Esc、Tab 换焦、拖出取消与拖入提交、聚焦屏蔽 F6 均实测通过。Wayland 原生输出 `ime=true`；虚拟键盘不进入输入法抓取，未把 XIM 结果外推到 Wayland 实体键盘。
- 05.2 PASS：开关/单选/多选/滑条/颜色 alpha/按键冲突/文本框/按钮逐项点测；修改落盘、非法值保留最后合法值、不可用项拒绝修改、重置回默认与冷启动回读一致。颜色落盘 `#5FFF615A`，滑条 `0.80` 拖入与拖出取消均有回读。
- 05.3 PASS：中英混排、长文本原因提示、粗体回退、中英切换、颜色展开 160 ms `Anim` 与快速反向中断、悬停淡入、Fatality 窄屏两列/DarkClient 面板换行；`gui/` 无 Minecraft 版本依赖。
- 构建：`cargo build --manifest-path gui/Cargo.toml` 成功；`cargo test --manifest-path gui/Cargo.toml` 14 passed。下一步 P06（默认 Fatality 完整导航/搜索/联动预览）；P10、P11 仍可并行。

## 2026-12-15 · P06 完成（默认 Fatality）

报告与现场：[P06/report.md](P06/report.md)。

- 06.1 PASS：默认 Fatality 首屏、四顶部分类、左侧设置索引、三列卡片+中央预览、底部搜索状态条；分类/索引/正文同步，窄窗自动两列滚动（[默认](P06/01-default.png)、[Modules](P06/02-modules.png)、[中文](P06/07-zh.png)、[窄窗](P06/06-narrow.png)）。
- 06.2 PASS：37 个唯一且校验通过的测试项（含同名 `Name tags` 与中英混排）；搜索 `name` 跨分类命中四行三列，`Frame style` 经搜索改为 Gradient 并落盘；空结果 `namezz` 显示明确空态，清空恢复原分类与滚动区；索引定位后修改 `nameScale` 125→140 落盘（[搜索](P06/03-search.png)、[空态](P06/04-empty-search.png)）。
- 06.3 PASS：固定样例角色预览联动 `names/nameScale/accent/frameStyle/frameParts`（实测 200% 字号 + Shadow/Glow 回读）；`Reset preview` 还原五项默认并关闭颜色编辑；样例标识明确未连接游戏（[联动](P06/05-preview-linked.png)）。底部仅保留实际搜索/清空入口与状态提示。
- 构建：`cargo build --manifest-path gui/Cargo.toml` 成功；`cargo test --manifest-path gui/Cargo.toml` 14 passed。下一步 P07（DarkClient 下拉 GUI、独立拖动/折叠/搜索动画与布局持久化）。

## 2026-12-15 · P07 实现完成（本机验证；ACC B 矩阵待补）

报告与现场：[P07/report.md](P07/report.md)、[P07/](P07/)。

- 07.1 PASS（本机窗口）：7 个类别面板独立拖动/折叠/内部滚动/置顶；重叠点击只改顶层设置；拖至右下角后缩放再放大位置保留；`Reset UI` 恢复全部可见并清除持久化布局。证据：[默认](P07/01-darkclient-default.png)、[折叠](P07/02-collapsed.png)、[重叠拖动](P07/03-overlap-drag.png)、[重置](P07/06-reset-layout.png)。
- 07.2 PASS：业务设置仍由单一 `Store`/`gui.conf` 保存，UI 状态独立 `gui-ui.conf`；Fatality 与 Dropdown 修改互见，重启保留 Dropdown 壳层与 Fatality 分类/面板位置；10 轮往返 20 次切换后 `gui.conf` md5 与设置不变（[重启](P07/07-restart-dropdown.png)）。
- 07.3 PASS（本机范围）：Dropdown 跨分类搜索定位折叠项并在清空后恢复折叠；70 ms 连续反向点击最终状态与落盘一致；展开中切壳再返回、拖动中失焦后释放均无粘滞拖动（[搜索](P07/04-search-collapsed.png)、[清空](P07/05-search-cleared.png)、[失焦](P07/08-focus-loss.png)）。
- 构建：`cargo build --manifest-path gui/Cargo.toml` 成功；`cargo test --manifest-path gui/Cargo.toml` 17 passed（新增布局持久化 3 项）。未覆盖：ACC B 1920×1080/2560×1440 与 150%/200% 比例、P08 游戏覆盖窗口实测。

## 2026-12-15 · P08.2/08.3 完成（P08 未签，08.1 待接入）

报告与证据：[P08/report.md](P08/report.md)、[08.2/](P08/08.2/)、[08.3/](P08/08.3/)。

- 08.2 PASS：新 CLI `--import-v1` 预览/应用旧 v1 到新 `gui.conf`；六组样本（正常、未知键、损坏、未来版本/目标、只读目录、重复导入）均有证据，源文件哈希不变，重复导入 `no changes`。
- 08.3 PASS：`gui.conf` 与 `gui-ui.conf` 改用同步临时文件 + 原子 rename；半截临时文件、EISDIR、真实 ENOSPC、旧 `.bak`、损坏目标测试通过；旧配置 5 项、Python 导入 6 项、Java SettingsTest 回归通过。
- 构建：`cargo build --manifest-path gui/Cargo.toml` 成功；`cargo test --manifest-path gui/Cargo.toml` 27 passed。
- 未完成：08.1 新 GUI 接入游戏宿主 `request/ack/hold` 与覆盖窗口四格矩阵；P07 ACC B 多分辨率/DPI 矩阵仍缺，故不签 P08。

## 2026-12-15 · P08.1 部分（Fatality 独立/覆盖，未签）

报告与证据：[P08/report.md](P08/report.md)、[08.1/](P08/08.1/)。

- 新 GUI 接入 `NOCTURNE_STATE`：`request/ack` 顺序队列、会话/修订、持续回执刷新、初始及增量下发 `names/nameScale`；状态栏显示已应用/未准备/失败/等待。
- `--overlay` 覆盖窗口：读取 `hold open/closed`，默认隐藏、失焦隐藏、关闭请求只隐藏；X11 查询右 Shift 物理释放；winit Wayland 不可见命令限制通过 XWayland 处理。
- 实测 Fatality 独立：名字开关与 200% 字号真实影响游戏，重启后重新下发；右 Shift 不关闭独立窗口。覆盖：按住显示/松开隐藏，失焦关闭，关闭覆盖后独立窗口和进程仍在。
- 构建/测试：`cargo test --manifest-path gui/Cargo.toml` 29 passed（含桥接回执/队列测试）。
- 未完成：Dropdown 两格、改键/聊天/IME/拖动/点击计数/DPI 矩阵、Niri 覆盖浮动透明；P07 ACC B 仍缺，不签 P08。

## 2026-12-15 · P08.1 继续：Dropdown 两格、20 次开关与改键

报告与证据：[P08/report.md](P08/report.md)、[08.1/](P08/08.1/)。

- Dropdown 独立：`Name tags` 改动下发并已应用，重启以新会话下发 `nameScale 2 125`。
- Dropdown 覆盖：右 Shift 按住显示/松开隐藏；20 次循环 `opens=20`、`closes=20`，结束窗口数 2，游戏输入 `clicks=0`，抓取状态正确恢复；聊天中按右 Shift 不触发覆盖。
- 改键：界面捕获 `Overlay key=F9` 落盘并发布 `overlay-key=F9`；右 Shift 不再触发，F9 按住显示/松开隐藏（`dropdown-rebind-f9.log`）；游戏宿主 `Settings` 工作线程读取键名，`Probe` 按绑定键触发。
- 构建/测试：`cargo test --manifest-path gui/Cargo.toml` 29 passed；Java `SettingsTest` 通过。
- 仍未完成：IME/覆盖拖动/点击穿透逐次计数/DPI 缩放/Niri 覆盖浮动透明与 P07 ACC B 矩阵，不签 P08。

## 2026-12-15 · P08.1 透明/浮动覆盖与拖动释键

报告与证据：[P08/report.md](P08/report.md)、[08.1/](P08/08.1/)。

- `--overlay` 跳过窗口底色，透明背景在浮动窗口下显示游戏画面；证据 `dropdown-overlay-floating-transparent*.png`。通过 Niri `window floating` 实测，自动浮动仍需合成器 open-floating 规则。
- 覆盖点击单次探针期间游戏 press `0→0`；拖动标题中释放 F9 后 `hold=closed`、窗口数回落且 `gui-ui.conf` 保存布局。
- 构建/测试：`cargo test --manifest-path gui/Cargo.toml` 29 passed，`cargo build` 成功；IME/逐次点击/DPI 矩阵仍未完成，不签 P08。

## 2026-12-15 · P07 ACC B 与 P08.1 补测（P08 本机范围完成）

报告与证据：[P07/report.md](P07/report.md)、[P07/accb/](P07/accb/)、[P08/report.md](P08/report.md)、[08.1/](P08/08.1/)。

- P07 ACC B 本机矩阵补齐：隔离 Niri/X11，1280×720、1920×1080、2560×1440 三档物理分辨率，100%/150%/200% 三档缩放，Fatality 与 Dropdown 双壳层截图全部保存于 `P07/accb/`；`WINIT_X11_SCALE_FACTOR` 使用独立空布局重启，1280×720 200% 逻辑 640×360、1920×1080 200% 逻辑 960×540、2560×1440 200% 逻辑 1280×720 均无重叠；Dropdown 1920 200% 底部面板滚动可达。
- P08.1 IME 覆盖交互 PASS：fcitx5 + Rime 在覆盖窗口 `Display name` 中预编辑 `ni hao`、候选提交 `你好` 并落盘 `displayName "你好"`（`ime-overlay.log`、两张截图、`ime-state.conf`）。
- P08.1 逐次点击穿透矩阵 PASS：Forge 1.8.9 单人世界，覆盖可见期间 16 类控件/区域逐次点击后游戏 press 计数均为 0；隐藏覆盖并在游戏抓取状态点击后计数 0→1（`click-through-matrix.log`）。
- P08.1 高分辨率覆盖窗口 PASS（本机）：2560×1440 输出、Forge 1.8.9 单人世界上 Dropdown 覆盖 100%/150%/200% 截图，150%/200% 新进程重启覆盖无重叠（`P08/08.1/2560x1440-*-overlay-dropdown.png`）。
- 构建/回归：`cargo build --manifest-path gui/Cargo.toml` 成功；`cargo test --manifest-path gui/Cargo.toml` 29 passed（`P08/08.3/rust-tests.log`）；未覆盖 Windows/macOS、Wayland 原生覆盖、OBS、自动浮动规则与中文逐格矩阵，详见 P08 报告限制。

## 2026-12-15 · P09 完成（HUD 编辑器与七个组件，本机 Forge 1.8.9 范围）

报告与现场：[P09/report.md](P09/report.md)、[P09/](P09/)。范围为 Linux Niri 1280×800、Forge 1.8.9 离线单人，GUI scale 1/2/3；未改只读总计划。

- 09.1 PASS：编辑器实际完成四角拖动、4px 吸附、缩放、升降层、取消（无文件写入）、R 复位、G 单组件停用、保存后冷启动 scale 2/1/3（[corner-hud.conf](P09/09.1/corner-hud.conf)、[13-restart-s2.png](P09/09.1/13-restart-s2.png)、[14-restart-s1.png](P09/09.1/14-restart-s1.png)、[15-restart-s3-clamped.png](P09/09.1/15-restart-s3-clamped.png)）；锚点偏差 0 逻辑像素，缩小时自动夹紧视口。编辑器 `E` 与游戏背包冲突，改为 `G` 并更新命令栏。
- 09.2–09.8 PASS（本机实景）：固定角色/世界切换、ArrayList 中英稳定排序、Keybinds 冲突与重启、Keystrokes 组合/失焦释放、Potion 过期/∞/窄宽度、Notification 合并/上限/清空、Inventory 空/叠加/半满/满格/切世界。证据分目录保存于 [P09/09.2–09.8](P09/)。窄宽度修复 `HudLayout.MIN_W=56` 与 `HudOverlay.drawPotions` 文字间隔，复测 [09.6/narrow.png](P09/09.6/narrow.png)；`HudTest` 109 项通过（[hud-tests.log](P09/hud-tests.log)）。
- 过关：逐项 `G` 独立停用落盘（[09.1/ind-off.log](P09/09.1/ind-off.log)、[ind-off-all.conf](P09/09.1/ind-off-all.conf)）；GUI scale 1/2 实际显示原版 sidebar+聊天+快捷栏无遮挡（[scales/gui1-vanilla.png](P09/scales/gui1-vanilla.png)、[scales/gui2-vanilla.png](P09/scales/gui2-vanilla.png)）；冲突配置可调整/保存；实际编辑后冷启动已复核。
- 未覆盖：Fabric 1.21.11/26.3、1.16.5、Windows/macOS 与其他分辨率/平台；适配层位于 `probe/forge189/HudOverlay.java` + `probe/hud/`，P12 补做最终接入。下一步 P10。

## 2026-12-16 · P10 完成（世界同步显示，本机 Forge 1.8.9 范围）

报告与现场：[P10/report.md](P10/report.md)、[P10/](P10/)。范围为 Linux Niri/XWayland、Forge 1.8.9 离线单人；未改只读总计划。

- 10.1 PASS：NameTags 固定/移动/同名/长名/近远/半遮挡/全遮挡绑定、颜色与字号规则、退出重进清除；现场截图 `P10/01-world-all.png`、`02-longname.png`、`09-red-scale200.png`、`11-left-world.png`、`12-reentered.png`、`15-moving-before.png`、`16-moving-after.png`、`17-hidden-partial.png`、`18-partial-occluded.png`；日志 `game5.log`、`world-combined.log`、`partial-occlusion.log`。
- 10.2 PASS：ESP2D 细框只画 `VISIBLE`，9 采样点遮挡判断、四边裁剪/离屏/零宽/NaN/近镜头整屏拒绝、每帧重算无旧框；`WorldFeaturesTest` 89 项通过（`P10/world-tests.log`、`world.sha256`）。
- 10.3 PASS（1.8.9）：空地/近墙/高低差各 10 次实机投掷末位置一致，预览误差 0.4232/0.0972/0.2702 格均 ≤0.5，首次碰撞面 Y/Z/Y 一致；提前取消 10 轮清除并在就绪后重算（`traj-open.log`、`traj-wall-final.log`、`traj-height.log`、`world-combined.log`、`13-traj-wall-preview.png`、`switch-traj-off.png`）。
- 10.4 PASS：1.8.9 8 种矿物目录与容器排除；裸露/遮盖/移除/重载/筛选/封闭日志与截图见 `game3.log`、`game5.log`、`05-ore-covered.png`–`08-ore-reloaded.png`、`filters/`；纯测试覆盖封闭、删除、重载、空筛选与残留。
- 过关：四项独立开关与联合运行日志/截图齐全（`switch-*.png`、`01-world-all.png`、`14-combined-scoreboard.png`）；联合 P00 4711 可见帧/1223 运动可见帧，P95 0.6211px、最大 0.6937px，两项故障反例拒绝，急转 left=73/right=71（`p00-combined-normal.json`、`p00-combined-turns.json`、`p00-combined-previous-camera.json`、`p00-combined-offset-8.json`），原版计分板/聊天/快捷栏无遮挡。
 - 未覆盖：Fabric 1.16.5/1.21.11/26.3、Windows/macOS 与其他分辨率/平台；`WorldOverlay` 仅在 `probe/forge189/`，其他版本矿物/投掷物目录为 UNKNOWN，P12 补做最终接入与版本差异核对。

## 2026-12-16 · P11 BLOCKED / P12.1 清点完成

- P11：来源目录存在，候选模型 `19kc8kp.bin` 与 `21kc11kp.bin` 在 Nyx/eps-plus 哈希一致（`b0e79d…`、`1edf…`），但未确认用户训练版本/授权，按计划保持 **BLOCKED**，不复制资产（[P11/report.md](P11/report.md)）。
- P12.1：官方正式版清单 1.8.9–26.4 共 67 个版本，补充旧计划遗漏的 26.4；生成 804 行矩阵（67×4 加载环境×3 平台）与原始来源快照于 [P12/12.1/](P12/12.1/)，统计 applicable=510、n/a=93、UNKNOWN=201（NeoForge 官方元数据 TLS/timeout 未证实）；所有可用组合 P12.3 未跑，状态保持 UNKNOWN。
 - 本机 JDK 8/17/21/25 可用，Java 16 缺失（1.17/1.17.1 已在矩阵标注）；复跑脚本 `probe/compat/inventory.py`，报告见 [P12/report.md](P12/report.md)。P12 仍 ACTIVE，下一步重试 NeoForge 元数据并进入 12.2 建族。
- P12.2 候选族与 12.4 预检：记录四锚点真实 API/JDK 差异（[12.2/families.md](P12/12.2/families.md)），尚未取新版本实测锁定；P03/P04 冻结文件预检发现 `Settings.java` 被 P08.1 `da4b5a6a` 修改，P02 基线需复审（[12.4/precheck.txt](P12/12.4/precheck.txt)）。

## 2026-12-18 · P12.2 Fabric 全组与 P12.4 完成

- 12.2 Fabric：官方适用 49 个版本全部有 P00 证据（46 个 `P12/12.2/*-p00.log` + 1.16.5/1.21.11/26.3 三锚点）。本轮新增 1.14–1.14.4 族 Q（1.14.4 独立 Host/Mixin，1.14–1.14.3 通过 adapter 复用）及 1.15/1.15.1/1.15.2 族 P；此前已补齐 1.16–1.21.10、26.1–26.4。各版短测均 `pass: true`，遮挡误报与相机错帧为 0。
- 构建/装配修正：`probe/fabric/build.sh` 支持按版本目录可选 `HudMixin`，修复无模块依赖时 `fabric.mod.json` 尾逗号；`probe/fabric/prepare.py` 登记 1.14–1.14.4 客户端/API 校验来源。
- P12.4：按 P02 复审 P08.1 `Settings.java` 的 `overlay-key` 扩展（协议、`gui.conf`、线程归属、投影、故障恢复未变），刷新 [P04/common.sha256](P04/common.sha256) 的 `Settings.java` 摘要；P03 `after.sha256` 39 项中 27 项一致、12 项属允许适配/测试/装配，P04 基线 17/17 OK（[12.4/review.md](P12/12.4/review.md)、[12.4/precheck.txt](P12/12.4/precheck.txt)）。
- 资源前置：P12.2 的 46 个 Fabric 缓存可选音频/语言资源已补齐到共享对象池；46 份 asset index 共 10902 个唯一对象，大小与 SHA-1 校验失败均为 0，46 个缓存链接均有效（[12.3/resources.log](P12/12.3/resources.log)）。三锚点（1.16.5/1.21.11/26.3）缓存资源未在该批内。
- 仍未完成：P12.3 ACCEPTANCE C 逐格验收与 Forge/vanilla/NeoForge 的 12.2/12.3；NeoForge 官方 Maven 两次重试仍超时，201 项保持 UNKNOWN；P11 仍 BLOCKED。

## 2026-12-19 · P12.2 Forge 1.12.2 P00 短测

- Forge 1.12.2（`1.12.2-14.23.5.2864`，Java 8）真机 P00 短测通过：3117 帧、2721 可见帧、2277 运动可见帧，P95 0.966 px、最大 1.017 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 390.13 px）与 `offset-8`（P95 12.35 px）反例均拒绝，见 [P12/12.2/1.12.2-forge-p00.log](P12/12.2/1.12.2-forge-p00.log)。
- 新增 `probe/forge1122/`（Probe/run/round/prepare/scene）：FML 需 `mcmod.info` 且 mod id 小写，`RenderWorldLastEvent` 使用 `getPartialTicks()`；官方客户端/库与 1305 个资源对象通过 SHA-1 校验；公共模型与协议未改。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.13.2 P00 短测

- Forge 1.13.2（`1.13.2-25.0.223`，Java 8）真机 P00 短测通过：3050 帧、2577 可见帧、1726 运动可见帧，P95 0.962 px、最大 1.025 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 567.10 px）与 `offset-8`（P95 12.35 px）反例均拒绝，见 [P12/12.2/1.13.2-forge-p00.log](P12/12.2/1.13.2-forge-p00.log)。
- 新增 `probe/forge1132/`：ModLauncher/Forge 25、`META-INF/mods.toml`、GLFW 输入、无 GLU 矩阵投影与 63 条类路径/1648 资源对象 SHA-1 校验；安装器处理器哈希与 2019 预期不一致的旁路已在日志披露，需 P12.3 前复核。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.14.4 P00 短测

- Forge 1.14.4（`1.14.4-28.2.30`，Java 8）真机 P00 短测通过：2743 帧、2097 可见帧、1355 运动可见帧，P95 1.022 px、最大 1.027 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 618.61 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.14.4-forge-p00.log](P12/12.2/1.14.4-forge-p00.log)。
- 新增 `probe/forge1144/`：Forge 28/ModLauncher、`ClientWorld`/`ArmorStandEntity`、`TickEvent` 新包、`GlStateManager` 新包、GLFW 输入、直接矩阵投影与 58 条类路径/2044 资源对象 SHA-1 校验；安装器处理器哈希旁路已在日志披露，需 P12.3 前复核。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.14.2 P00 短测

- Forge 1.14.2（`1.14.2-26.0.63`，Java 8）真机 P00 短测通过：2819 帧、2149 可见帧、1371 运动可见帧，P95 1.019 px、最大 1.027 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 661.10 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.14.2-forge-p00.log](P12/12.2/1.14.2-forge-p00.log)。
- 新增 `probe/forge1142/`：Forge 26、旧包 `fml.common.gameevent.TickEvent`、升级夹具 `allowCommands=1` 修复与 58 条类路径/2044 资源对象 SHA-1 校验；其余 API 与 1.14.4 同，未复制公共模型。安装器处理器哈希旁路已在日志披露。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.14.3 P00 短测

- Forge 1.14.3（`1.14.3-27.0.60`，Java 8）真机 P00 短测通过：2784 帧、1821 可见帧、1133 运动可见帧，P95 1.025 px、最大 1.028 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 571.73 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.14.3-forge-p00.log](P12/12.2/1.14.3-forge-p00.log)。
- 新增 `probe/forge1143/`：通过 `adapter` 复用 `probe/forge1142/Probe.java`（Forge 27 仍用旧包 `fml.common.gameevent.TickEvent`），新增启动/准备脚本与 58 条类路径/2044 资源对象 SHA-1 校验；夹具由已修复 1.14.2 夹具升级，注册表提示已处理。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.15 P00 短测

- Forge 1.15（`1.15-29.0.4`，Java 8）真机 P00 短测通过：2906 帧、1997 可见帧、1667 运动可见帧，P95 0.971 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 362.32 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.15-forge-p00.log](P12/12.2/1.15-forge-p00.log)。
- 新增 `probe/forge115/`：Forge 29、`net.minecraftforge.event.TickEvent`、`RenderWorldLastEvent.getMatrixStack()`、`RenderSystem`/`MatrixStack`、private 坐标字段反射；GL 矩阵投影失效后改用与独立参考同式的 CPU 投影（P12.3 需用宿主投影复核）；57 条类路径/2102 资源对象 SHA-1 校验；夹具由 1.14.2 夹具升级并接受 6 个注册表条目提示。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.15.1 P00 短测

- Forge 1.15.1（`1.15.1-30.0.51`，Java 8）真机 P00 短测通过：3054 帧、2084 可见帧、1725 运动可见帧，P95 0.982 px、最大 1.025 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 371.90 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.15.1-forge-p00.log](P12/12.2/1.15.1-forge-p00.log)。
- 新增 `probe/forge1151/`：通过 `adapter` 复用 `probe/forge115/Probe.java`（Forge 30 仍用新包 `event.TickEvent`），新增启动/准备脚本与 57 条类路径/2102 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，注册表提示已处理，CPU 投影限制沿用 1.15 记录。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.15.2 P00 短测

- Forge 1.15.2（`1.15.2-31.2.62`，Java 8）真机 P00 短测通过：4510 帧、3327 可见帧、2761 运动可见帧，P95 1.183 px、最大 1.265 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 248.28 px）与 `offset-8`（P95 15.29 px）反例均拒绝，见 [P12/12.2/1.15.2-forge-p00.log](P12/12.2/1.15.2-forge-p00.log)。
- 新增 `probe/forge1152/`：通过 `adapter` 复用 `probe/forge115/Probe.java`（Forge 31 仍用新包 `event.TickEvent`），新增启动/准备脚本与 61 条类路径/2102 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，仅提示 1 个注册表条目、`allowCommands=1`，CPU 投影限制沿用 1.15 记录。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.16.1 P00 短测

- Forge 1.16.1（`1.16.1-32.0.108`，Java 8）真机 P00 短测通过：4716 帧、3504 可见帧、2868 运动可见帧，P95 1.178 px、最大 1.266 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 233.51 px）与 `offset-8`（P95 15.29 px）反例均拒绝，见 [P12/12.2/1.16.1-forge-p00.log](P12/12.2/1.16.1-forge-p00.log)。
- 新增独立 `probe/forge1161/Probe.java`：FontRenderer 改为 MatrixStack 绘制、Entity 坐标改为前帧字段 + 当前 getter、GameSettings 包移动；新增启动/准备脚本与 60 条类路径/2615 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，接受升级提示后无缺失注册表提示、`allowCommands=1`，CPU 投影限制沿用 1.15 记录。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.16.2 P00 短测

- Forge 1.16.2（`1.16.2-33.0.61`，Java 8）真机 P00 短测通过：4504 帧、3355 可见帧、2711 运动可见帧，P95 1.201 px、最大 1.256 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 247.62 px）与 `offset-8`（P95 15.27 px）反例均拒绝，见 [P12/12.2/1.16.2-forge-p00.log](P12/12.2/1.16.2-forge-p00.log)。
- 新增独立 `probe/forge1162/Probe.java`：适配 `GameSettings.field_74320_O` 移除、改为 `PointOfView` 枚举与 `func_243230_g()`；新增启动/准备脚本与 60 条类路径/2615 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，接受升级提示后无缺失注册表提示、`allowCommands=1`，CPU 投影限制沿用 1.15 记录。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.16.3 P00 短测

- Forge 1.16.3（`1.16.3-34.1.42`，Java 8）真机 P00 短测通过：4656 帧、3455 可见帧、2775 运动可见帧，P95 1.197 px、最大 1.252 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 242.27 px）与 `offset-8`（P95 15.29 px）反例均拒绝，见 [P12/12.2/1.16.3-forge-p00.log](P12/12.2/1.16.3-forge-p00.log)。
- 新增 `probe/forge1163/`：通过 `adapter` 复用 `probe/forge1162/Probe.java`（API 同 1.16.2）；Forge 34.1.42 自带 ModLauncher 8.0.6 在本机 JDK 8u514 启动失败，`prepare.py` 用 SHA-1 校验的 ModLauncher 8.1.3 覆盖（P12.3 前需复核）；60 条类路径/2615 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，接受升级提示后无缺失注册表提示、`allowCommands=1`，CPU 投影限制沿用 1.15 记录。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.16.4 P00 短测

- Forge 1.16.4（`1.16.4-35.1.37`，Java 8）真机 P00 短测通过：4645 帧、3450 可见帧、2830 运动可见帧，P95 1.180 px、最大 1.261 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 246.71 px）与 `offset-8`（P95 15.29 px）反例均拒绝，见 [P12/12.2/1.16.4-forge-p00.log](P12/12.2/1.16.4-forge-p00.log)。
- 新增 `probe/forge1164/`：通过 `adapter` 复用 `probe/forge1162/Probe.java`（API 同 1.16.2）；Forge 35.1.37 自带 ModLauncher 8.0.9 在本机 JDK 8u514 同样不兼容，`prepare.py` 用 SHA-1 校验的 ModLauncher 8.1.3 覆盖（P12.3 前需复核）；62 条类路径/2615 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，接受升级提示后无缺失注册表提示、`allowCommands=1`，CPU 投影限制沿用 1.15 记录。Forge 其余版本、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.16.5 P00 短测

- Forge 1.16.5（`1.16.5-36.2.42`，Java 8）真机 P00 短测通过：4725 帧、3491 可见帧、2832 运动可见帧，P95 1.186 px、最大 1.258 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 237.46 px）与 `offset-8`（P95 15.29 px）反例均拒绝，见 [P12/12.2/1.16.5-forge-p00.log](P12/12.2/1.16.5-forge-p00.log)。
- 新增 `probe/forge1165/`：通过 `adapter` 复用 `probe/forge1162/Probe.java`（API 同 1.16.2）；Forge 36.2.42 自带 ModLauncher 8.1.3，无需覆盖；安装器 jar 带签名，改写 `install_profile.json` 时移除 `FORGE.SF`/`FORGE.DSA` 并替换 slim/extra/patched 哈希；63 条类路径/2615 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，接受升级提示后无缺失注册表提示、`allowCommands=1`，CPU 投影限制沿用 1.15 记录。Forge 其余版本（1.17.1+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.17.1 P00 短测

- Forge 1.17.1（`1.17.1-37.1.1`，Java 16 / Azul Zulu 16.0.2）真机 P00 短测通过：2894 帧、2157 可见帧、1769 运动可见帧，P95 0.958 px、最大 1.016 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 434.57 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.17.1-forge-p00.log](P12/12.2/1.17.1-forge-p00.log)。
- 新增独立 `probe/forge1171/Probe.java`：Java 16 运行时 + Java 17 `javac --release 16`；Bootstraplauncher/ModLauncher 9 模块化启动，`-cp` 排除 `client-srg`/`forge-client`（避免 FML game layer 重复模块/包），FML 从 `libraryDirectory` 加载；核心 OpenGL 上下文禁止旧固定管线（会触发 LWJGL 原生致命错误），短测只记录 CPU 投影帧日志，不实际绘制标签/边框；67 条类路径/3051 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 自动升级，`allowCommands=1`，`generic.reachDistance`/`forge.swimSpeed`/`forge.nameTagDistance` 警告；logged_fps 约 61.9、angular_speed_p95 约 7268 deg/s 需 P12.3 复核。Forge 其余版本（1.18+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.18 P00 短测

- Forge 1.18（`1.18-38.0.17`，Java 17）真机 P00 短测通过：2598 帧、1958 可见帧、1661 运动可见帧，P95 0.970 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 450.93 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.18-forge-p00.log](P12/12.2/1.18-forge-p00.log)。
- 新增独立 `probe/forge118/Probe.java`：Java 17、Forge 38、`RenderLevelLastEvent`（`getPartialTick`）替代 `RenderWorldLastEvent`；Bootstraplauncher/ModLauncher 9 模块化启动与类路径排除策略同 1.17.1；系统 Java 17 直装 Forge 1.18 安装器成功；核心 OpenGL 下不实际绘制标签/边框，仅记录 CPU 投影帧日志；64 条类路径/3071 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功。Forge 其余版本（1.18.1+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.18.1 P00 短测

- Forge 1.18.1（`1.18.1-39.1.2`，Java 17）真机 P00 短测通过：2660 帧、2033 可见帧、1686 运动可见帧，P95 0.974 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 453.18 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.18.1-forge-p00.log](P12/12.2/1.18.1-forge-p00.log)。
- 新增 `probe/forge1181/`：通过 `adapter` 复用 `probe/forge118/Probe.java`（API 同 1.18，渲染事件仍为 `RenderLevelLastEvent`），`run.sh` 修复 adapter 宿主解析；Bootstraplauncher 1.0.0/ModLauncher 9.1.3/SecureJarHandler 1.0.3/ASM 9.2；系统 Java 17 直装安装器成功；类路径隔离与核心 OpenGL 限制同 1.18；64 条类路径/3071 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功。Forge 其余版本（1.18.2+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.18.2 P00 短测

- Forge 1.18.2（`1.18.2-40.3.12`，Java 17）真机 P00 短测通过：2878 帧、2195 可见帧、1820 运动可见帧，P95 0.966 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 409.38 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.18.2-forge-p00.log](P12/12.2/1.18.2-forge-p00.log)。
- 新增 `probe/forge1182/`：通过 `adapter` 复用 `probe/forge118/Probe.java`（`RenderLevelLastEvent` 在 1.18.2 仍触发但已标记移除，`RenderLevelStageEvent` 同时存在）；Bootstraplauncher 1.0.0/ModLauncher 9.1.3/SecureJarHandler 1.0.8/ASM 9.7.1/JarJarFileSystems 0.3.19；系统 Java 17 直装安装器成功；类路径隔离与核心 OpenGL 限制同 1.18；67 条类路径/3071 资源对象 SHA-1 校验；1.18.2 `options.txt` 的 `fov` 为归一化存储（`0.0`=70°，传 70 会读到 2870°）；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功。Forge 其余版本（1.18.2 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.19 P00 短测

- Forge 1.19（`1.19-41.1.0`，Java 17）真机 P00 短测通过：2962 帧、2186 可见帧、1863 运动可见帧，P95 0.969 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 386.76 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.19-forge-p00.log](P12/12.2/1.19-forge-p00.log)。
- 新增独立 `probe/forge119/Probe.java`：适配 Entity UUID getter `m_142081_`→`m_20148_`、FOV 由 double 改为 `OptionInstance<Integer>`（`m_231551_()`）、1.19 聊天/命令拆分（夹具复位改用 `LocalPlayer.m_234156_` 命令包，不带前导 `/`）；Bootstraplauncher 1.1.2/ModLauncher 10.0.8/SecureJarHandler 2.1.4/ASM 9.3；系统 Java 17 直装安装器成功；`prepare.py` 适配 `:natives-linux` 独立 artifact 并抽取 7 个 `.so`；72 条类路径/3390 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.19 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.19.1 P00 短测

- Forge 1.19.1（`1.19.1-42.0.9`，Java 17）真机 P00 短测通过：3171 帧、2388 可见帧、1977 运动可见帧，P95 0.977 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 408.62 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.19.1-forge-p00.log](P12/12.2/1.19.1-forge-p00.log)。
- 新增独立 `probe/forge1191/Probe.java`：1.19.1 移除 `m_234156_(String)`/`m_108739_(String)`，夹具复位改用 `LocalPlayer.m_234148_(String, Component)` 命令包（不带前导 `/`，第二参数 `null`）；Bootstraplauncher 1.1.2/ModLauncher 10.0.8/SecureJarHandler 2.1.4/ASM 9.3/JarJarFileSystems 0.3.16；JarJarSelector/JarJarMetadata 0.3.16；`mergeModules` 仅 JNA 5.10.0；系统 Java 17 直装安装器（首次 DOWNLOAD_MOJMAPS 超时后，以 SHA-1 校验的官方 client mappings 7,235,104 字节补齐缓存重跑成功）；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`；74 条类路径/3390 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.19.1 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.19.2 P00 短测

- Forge 1.19.2（`1.19.2-43.5.2`，Java 17）真机 P00 短测通过：3021 帧、2283 可见帧、1877 运动可见帧，P95 0.964 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 421.99 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.19.2-forge-p00.log](P12/12.2/1.19.2-forge-p00.log)。
- 新增 `probe/forge1192/`：通过 `adapter` 复用 `probe/forge1191/Probe.java`（API 同 1.19.1，日志 probe ready 文案沿用 1.19.1）；Bootstraplauncher 1.1.2/ModLauncher 10.0.8/SecureJarHandler 2.1.4/ASM 9.7.1/EventBus 6.0.3/Coremods 5.2.4/Nashorn 15.4/Log4j 2.19.0/JNA 5.12.1；JarJar 0.3.16；模块路径 8 项含 JarJarFileSystems；`mergeModules` JNA 5.12.1；系统 Java 17 安装器（预置 SHA-1 校验的官方 client mappings 7,236,064 字节，首次镜像下载慢超时后重跑完成）；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`；79 条类路径/3390 资源对象 SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.19.2 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.19.3 P00 短测

- Forge 1.19.3（`1.19.3-44.1.23`，Java 17）真机 P00 短测通过：3163 帧、2380 可见帧、1991 运动可见帧，P95 0.982 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 397.07 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.19.3-forge-p00.log](P12/12.2/1.19.3-forge-p00.log)。
- 新增独立 `probe/forge1193/Probe.java`：1.19.3 将聊天/命令方法迁至 `ClientPacketListener`（`LocalPlayer.m_234148_` 等移除），夹具复位通过 `LocalPlayer.f_108617_` 调用 `ClientPacketListener.m_246623_(String)` 发送命令包（不带前导 `/`）；SecureJarHandler 2.1.6/ModLauncher 10.0.8/Bootstraplauncher 1.1.2/ASM 9.3/JarJar 0.3.19/Coremods 5.0.1；`mergeModules` JNA 5.10.0；pack_format 12；系统 Java 17 安装器（预置 SHA-1 校验的官方 client mappings 7,574,170 字节，首次镜像下载慢超时后重跑完成）；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`；75 条类路径/3554 资源对象（3528 唯一哈希）SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.19.3 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.19.4 P00 短测

- Forge 1.19.4（`1.19.4-45.4.5`，Java 17）真机 P00 短测通过：3095 帧、2340 可见帧、1964 运动可见帧，P95 0.968 px、最大 1.019 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 410.55 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.19.4-forge-p00.log](P12/12.2/1.19.4-forge-p00.log)。
- 新增 `probe/forge1194/`：通过 `adapter` 复用 `probe/forge1193/Probe.java`（API 同 1.19.3，日志 probe ready 文案沿用 1.19.3）；Bootstraplauncher 1.1.2/ModLauncher 10.0.8/SecureJarHandler 2.1.6/ASM 9.7.1/EventBus 6.0.3/Coremods 5.2.4/Nashorn 15.4/JNA 5.12.1；JarJar 0.3.19；模块路径 8 项含 JarJarFileSystems；`mergeModules` JNA 5.12.1；pack_format 13；系统 Java 17 安装器（预置 SHA-1 校验的官方 client mappings 7,844,191 字节后一次成功）；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`；74 条类路径/3587 资源对象（3561 唯一哈希）SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.19.4 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.20 P00 短测

- Forge 1.20（`1.20-46.0.14`，Java 17）真机 P00 短测通过：3292 帧、2511 可见帧、2062 运动可见帧，P95 0.958 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 368.77 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.20-forge-p00.log](P12/12.2/1.20-forge-p00.log)。
- 新增独立 `probe/forge120/Probe.java`：`RenderLevelLastEvent` 在 Forge 1.20 已移除，改用 `RenderLevelStageEvent.Stage.AFTER_LEVEL` 并读取 `getPartialTick()`；其余反射名同 1.19.4（`LocalPlayer.f_108617_` → `ClientPacketListener.m_246623_` 命令包，FOV `OptionInstance<Integer>`）；Bootstraplauncher 1.1.2/ModLauncher 10.0.8/SecureJarHandler 2.1.6/ASM 9.5/EventBus 6.0.3/ForgeSPI 7.0.0/Coremods 5.0.1/Nashorn 15.3/JarJar 0.3.19；`mergeModules` JNA 5.10.0；pack_format 15；系统 Java 17 安装器（预置 SHA-1 校验的官方 client mappings 8,001,434 字节后一次成功）；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`；75 条类路径/3600 资源对象（3577 唯一哈希）SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.20 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.20.1 P00 短测

- Forge 1.20.1（`1.20.1-47.4.32`，Java 17）真机 P00 短测通过：3219 帧、2480 可见帧、2038 运动可见帧，P95 0.960 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 380.79 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.20.1-forge-p00.log](P12/12.2/1.20.1-forge-p00.log)。
- 新增 `probe/forge1201/`：通过 `adapter` 复用 `probe/forge120/Probe.java`（API 同 1.20，日志 probe ready 文案沿用 1.20）；Bootstraplauncher 1.1.2/ModLauncher 10.0.9/SecureJarHandler 2.1.10/ASM 9.9.1/EventBus 6.2.33/ForgeSPI 7.0.1/Coremods 5.2.4/Nashorn 15.4/JarJar 0.3.19；模块路径 8 项含 JarJarFileSystems；`mergeModules` JNA 5.10.0；pack_format 15；系统 Java 17 安装器（预置 SHA-1 校验的官方 client mappings 8,001,795 字节，首次镜像下载慢超时后重跑完成）；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`；76 条类路径/3600 资源对象（3577 唯一哈希）SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.20.1 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-19 · P12.2 Forge 1.20.2 P00 短测

- Forge 1.20.2（`1.20.2-48.1.0`，Java 17）真机 P00 短测通过：3105 帧、2309 可见帧、1951 运动可见帧，P95 0.965 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 410.41 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.20.2-forge-p00.log](P12/12.2/1.20.2-forge-p00.log)。
- 新增 `probe/forge1202/`：通过 `adapter` 复用 `probe/forge120/Probe.java`（API 同 1.20，日志 probe ready 文案沿用 1.20）；启动架构改为新 `net.minecraftforge.bootstrap.BootstrapLauncher` + `forge_client`（bootstrap 1.2.0/securemodules 2.2.3/unsafe 0.9.2/ASM 9.6/guava 32.1.2-jre/failureaccess 1.0.1，模块路径 11 项，仅 jdk.naming.dns add-exports）；ModLauncher 10.1.1/EventBus 6.2.0/ForgeSPI 7.1.0/Coremods 5.1.0/JarJar 0.3.19；ignoreList 改前缀格式；`mergeModules` JNA 5.10.0；pack_format 18；系统 Java 17 安装器（预置 SHA-1 校验的官方 client mappings 8,578,898 字节后一次成功）；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`；76 条类路径/3633 资源对象（3610 唯一哈希）SHA-1 校验；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.20.2 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.20.3 P00 短测

- Forge 1.20.3（`1.20.3-49.0.2`，Java 17）真机 P00 短测通过：3235 帧、2431 可见帧、2033 运动可见帧，P95 0.966 px、最大 1.013 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 374.07 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.20.3-forge-p00.log](P12/12.2/1.20.3-forge-p00.log)。
- 新增 `probe/forge1203/`：通过 `adapter` 复用 `probe/forge120/Probe.java`（API 同 1.20，日志 probe ready 文案沿用 1.20）；Forge 49 启动装配改为 `net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.0.0/securemodules 2.2.7/unsafe 0.9.2/ASM 9.6/guava 32.1.2-jre/failureaccess 1.0.1，无模块路径/ignoreList/mergeModules）；ModLauncher 10.1.2/EventBus 6.2.0/ForgeSPI 7.1.1/Coremods 5.1.0/JarJar 0.3.19/JNA 5.13.0；pack_format 22；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`，81 条类路径/3813 资源对象（3790 唯一哈希）SHA-1 校验通过；夹具由 `fixture-1.14.2` 升级，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.20.3 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.20.4 P00 短测

- Forge 1.20.4（`1.20.4-49.2.0`，Java 17）真机 P00 短测通过：2804 帧、2127 可见帧、1756 运动可见帧，P95 0.972 px、最大 1.019 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 421.25 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.20.4-forge-p00.log](P12/12.2/1.20.4-forge-p00.log)。
- 新增 `probe/forge1204/`：通过 `adapter` 复用 `probe/forge120/Probe.java`（API 同 1.20，日志 probe ready 文案沿用 1.20）；启动装配延续 1.20.3：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.21/unsafe 0.9.2/ASM 9.7.1/guava 32.1.2-jre/failureaccess 1.0.1，无模块路径/ignoreList/mergeModules）；子版本 id 带连字符 `1.20.4-forge-49.2.0`；ModLauncher 10.1.2/EventBus 6.2.27/ForgeSPI 7.1.3/Coremods 5.2.6/JarJar 0.3.26/Nashorn 15.4/JNA 5.13.0；pack_format 22；`prepare.py` 抽取 `:natives-linux` 7 个 `.so`，83 条类路径/3813 资源对象（3790 唯一哈希）SHA-1 校验通过；安装器 `forge-1.20.4-49.2.0-installer.jar` SHA-1 `01615b3e329bf23b1207de18b4c6f14cd897fde5`，官方 client mappings 与 1.20.3 相同（8,897,012 字节）；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.20.4 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.20.6 P00 短测

- Forge 1.20.6（`1.20.6-50.2.1`，Java 21）真机 P00 短测通过：3255 帧、2412 可见帧、2004 运动可见帧，P95 0.973 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 375.58 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.20.6-forge-p00.log](P12/12.2/1.20.6-forge-p00.log)。
- 新增 `probe/forge1206/`：Forge 50.2.1 运行时改用 Mojang 官方类/字段/方法名（`client-1.20.6-official.jar`），SRG `m_...`/`f_...` 反射失效，独立 `Probe.java` 使用官方名适配；启动装配延续 1.20.3：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.21/unsafe 0.9.2/ASM 9.7.1/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.20.6-forge-50.2.1`；ModLauncher 10.2.4/EventBus 6.2.27/ForgeSPI 7.1.4/Coremods 5.2.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；pack_format 32；`prepare.py` 抽取 `:natives-linux` 8 个 `.so`，86 条类路径/3887 资源对象（3864 唯一哈希）SHA-1 校验通过；安装器 `forge-1.20.6-50.2.1-installer.jar` SHA-1 `4144b8d1f23c75be321e8d0f1192724d3ae0eaed`；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.20.6 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21 P00 短测

- Forge 1.21（`1.21-51.0.33`，Java 21）真机 P00 短测通过：3168 帧、2412 可见帧、1971 运动可见帧，P95 0.974 px、最大 1.010 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 390.03 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21-forge-p00.log](P12/12.2/1.21-forge-p00.log)。
- 新增 `probe/forge121/`：通过 `adapter` 复用 `probe/forge1206/Probe.java`（Forge 51 仍用 Mojang 官方名）；启动装配延续 1.20.6：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.3/securemodules 2.2.19/unsafe 0.9.2/ASM 9.7/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.21-forge-51.0.33`；ModLauncher 10.2.1/EventBus 6.2.8/ForgeSPI 7.1.4/Coremods 5.1.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；pack_format 34；`prepare.py` 抽取 `:natives-linux` 8 个 `.so`，86 条类路径/3913 资源对象（3890 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21-51.0.33-installer.jar` SHA-1 `5249b3c3ca3d9a2cb8a8d321e3eef67ca64af85f`；安装器未下载 53 个原版库，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，F8 复位成功（日志 `Teleported`）。Forge 其余版本（1.21 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.1 P00 短测

- Forge 1.21.1（`1.21.1-52.1.21`，Java 21）真机 P00 短测通过：3383 帧、2564 可见帧、2131 运动可见帧，P95 0.960 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 352.04 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.1-forge-p00.log](P12/12.2/1.21.1-forge-p00.log)。
- 新增 `probe/forge1211/`：通过 `adapter` 复用 `probe/forge1206/Probe.java`（Forge 52 仍用 Mojang 官方名）；启动装配延续 1.21：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.21.1-forge-52.1.21`；ModLauncher 10.2.4/EventBus 6.2.33/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；pack_format 34；`prepare.py` 抽取 `:natives-linux` 8 个 `.so`，86 条类路径/3913 资源对象（3890 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21.1-52.1.21-installer.jar` SHA-1 `622de5b8d38255a9d5d5dc7ade41aced78bbabdb`；安装器未下载 94 个库，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，场景命令定位成功。Forge 其余版本（1.21.1 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.3 P00 短测

- Forge 1.21.3（`1.21.3-53.1.16`，Java 21）真机 P00 短测通过：3388 帧、2504 可见帧、2106 运动可见帧，P95 0.958 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 340.74 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.3-forge-p00.log](P12/12.2/1.21.3-forge-p00.log)。
- 新增独立 `probe/forge1213/Probe.java`：Forge 53.1.16 移除 `RenderLevelStageEvent`，改用 `TickEvent.RenderTickEvent.Post`（`Minecraft` 在 `GameRenderer.render` 后触发），部分 tick 取 `DeltaTracker.getGameTimeDeltaPartialTick(false)`；启动装配延续 1.21.1：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.21.3-forge-53.1.16`；ModLauncher 10.2.4/EventBus 6.2.33/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.14.0/Log4j 2.22.1；pack_format 42；`prepare.py` 抽取 `:natives-linux` 9 个 `.so`，99 条类路径/3987 资源对象（3987 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21.3-53.1.16-installer.jar` SHA-1 `85c7016e39cb2d5149f8fc1600c149caf7abb047`；安装器未下载 110 个库，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，场景命令定位成功。Forge 其余版本（1.21.3 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.4 P00 短测

- Forge 1.21.4（`1.21.4-54.1.22`，Java 21）真机 P00 短测通过：3371 帧、2533 可见帧、2125 运动可见帧，P95 0.972 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 366.68 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.4-forge-p00.log](P12/12.2/1.21.4-forge-p00.log)。
- 新增 `probe/forge1214/`：通过 `adapter` 复用 `probe/forge1213/Probe.java`（Forge 54 仍无 `RenderLevelStageEvent`，继续用 `TickEvent.RenderTickEvent.Post` + `DeltaTracker`）；启动装配延续 1.21.3：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.21.4-forge-54.1.22`；ModLauncher 10.2.4/EventBus 6.2.27/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；pack_format 46；`prepare.py` 按 `group:artifact` 去重 Forge 与原版 guava/failureaccess/ASM（否则 SecureModuleFinder 冲突），抽取 `:natives-linux` 9 个 `.so`，96 条类路径/4041 资源对象（4041 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21.4-54.1.22-installer.jar` SHA-1 `c445499201106cd56123029315a8e53228ea677b`；安装器未下载 113 个库，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现未识别 registry 映射警告后继续进入世界，`allowCommands=1`，场景命令定位成功。Forge 其余版本（1.21.4 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.5 P00 短测

- Forge 1.21.5（`1.21.5-55.1.18`，Java 21）真机 P00 短测通过：3378 帧、2548 可见帧、2115 运动可见帧，P95 0.982 px、最大 1.014 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 364.60 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.5-forge-p00.log](P12/12.2/1.21.5-forge-p00.log)。
- 新增 `probe/forge1215/`：通过 `adapter` 复用 `probe/forge1213/Probe.java`（Forge 55 仍无 `RenderLevelStageEvent`，继续用 `TickEvent.RenderTickEvent.Post` + `DeltaTracker`）；启动装配延续 1.21.4：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.21.5-forge-55.1.18`；ModLauncher 10.2.4/EventBus 6.2.32/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；pack_format 55；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 `:natives-linux` 9 个 `.so`，96 条类路径/4200 资源对象（4200 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21.5-55.1.18-installer.jar` SHA-1 `f96f6aac412bb752de40ffeb7289e346c9ef8cd7`；安装器未下载 113 个库/native artifact，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现 registry/旧字段告警后继续进入世界，`allowCommands=1`，场景命令定位成功。Forge 其余版本（1.21.5 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.6 P00 短测

- Forge 1.21.6（`1.21.6-56.0.9`，Java 21）真机 P00 短测通过：3510 帧、2664 可见帧、2240 运动可见帧，P95 0.968 px、最大 1.012 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 353.60 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.6-forge-p00.log](P12/12.2/1.21.6-forge-p00.log)。
- 新增独立 `probe/forge1216/Probe.java`：Forge 56.0.9 迁移到 EventBus 7，`@SubscribeEvent` 改包 `net.minecraftforge.eventbus.api.listener.SubscribeEvent`，`MinecraftForge.EVENT_BUS` 变为 `EventBusMigrationHelper`，事件使用 `Pre`/`Post` 子类型；订阅 `ClientTickEvent.Post` 与 `RenderTickEvent.Post`；启动装配延续 1.21.5：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.21/unsafe 0.9.2/ASM 9.8/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.21.6-forge-56.0.9`；ModLauncher 10.2.4/EventBus 7.0-beta.10/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；pack_format 63；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 `:natives-linux` 9 个 `.so`，96 条类路径/4273 资源对象（4273 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21.6-56.0.9-installer.jar` SHA-1 `85c544e401730e643ec96585fcf012422e90dd62`；安装器未下载 113 个库/native artifact，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现 capabilities/registry 告警后继续进入世界，`allowCommands=1`，场景命令定位成功。Forge 其余版本（1.21.6 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.7 P00 短测

- Forge 1.21.7（`1.21.7-57.0.3`，Java 21）真机 P00 短测通过：3365 帧、2530 可见帧、2105 运动可见帧，P95 0.958 px、最大 1.022 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 350.17 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.7-forge-p00.log](P12/12.2/1.21.7-forge-p00.log)。
- 新增 `probe/forge1217/`：通过 `adapter` 复用 `probe/forge1216/Probe.java`（Forge 57 仍为 EventBus 7，仍无 `RenderLevelStageEvent`，订阅 `ClientTickEvent.Post` 与 `RenderTickEvent.Post`）；启动装配延续 1.21.6：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.21/unsafe 0.9.2/ASM 9.8/guava 32.1.2-jre/failureaccess 1.0.1）；子版本 id `1.21.7-forge-57.0.3`；ModLauncher 10.2.4/EventBus 7.0-beta.10/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；pack_format 64；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 `:natives-linux` 9 个 `.so`，96 条类路径/4273 资源对象（4273 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21.7-57.0.3-installer.jar` SHA-1 `ee3f98d48df31ca7462bdbc6d09bc1d23273a45a`，首次安装读取 universal zip 失败、重试一次成功；未下载 113 个库/native artifact，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现 capabilities/registry 告警后继续进入世界，`allowCommands=1`，场景命令定位成功。Forge 其余版本（1.21.7 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.8 P00 短测

- Forge 1.21.8（`1.21.8-58.1.26`，Java 21）真机 P00 短测通过：3234 帧、2452 可见帧、2025 运动可见帧，P95 0.960 px、最大 1.020 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 382.80 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.8-forge-p00.log](P12/12.2/1.21.8-forge-p00.log)。
- 新增 `probe/forge1218/`：通过 `adapter` 复用 `probe/forge1216/Probe.java`（Forge 58 为 EventBus 7.0.1、仍无 `RenderLevelStageEvent`，订阅 `ClientTickEvent.Post` 与 `RenderTickEvent.Post`）；启动装配延续 1.21.7：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`（bootstrap 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 33.3.1-jre/failureaccess 1.0.2）；子版本 id `1.21.8-forge-58.1.26`；ModLauncher 10.2.4/EventBus 7.0.1/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1；pack_format 64；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 `:natives-linux` 9 个 `.so`，97 条类路径/4273 资源对象（4273 唯一哈希）SHA-1 校验通过；安装器 `forge-1.21.8-58.1.26-installer.jar` SHA-1 `0b6c40f8a434391511df081bdc9def4451223a83`；安装器未下载 111 个库/native artifact，已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现 capabilities/registry 告警后继续进入世界，`allowCommands=1`，场景命令定位成功。Forge 其余版本（1.21.8 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.9 P00 短测

- Forge 1.21.9（`1.21.9-59.0.5`，Java 21）真机 P00 短测通过：3292 帧、2500 可见帧、2057 运动可见帧，P95 0.958 px、最大 1.025 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 364.69 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.9-forge-p00.log](P12/12.2/1.21.9-forge-p00.log)。
- 新增 `probe/forge1219/`：独立 `Probe.java`（`Window.handle()` 取代 `getWindow()`；Forge 59/EventBus 7.0-beta.12 的 `TickEvent`/`RenderTickEvent` 接口与 `RenderTickEvent.Post` record `timer()`）；启动装配延续 1.21.8：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.9-forge-59.0.5`；bootstrap 2.1.8/bootstrap-api 2.1.8/securemodules 2.2.21/unsafe 0.9.2/ASM 9.8/guava 33.3.1-jre/failureaccess 1.0.2/ModLauncher 10.2.4/EventBus 7.0-beta.12/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1/JarJarFileSystems 0.3.26；`pack.mcmeta` 使用 `min_format=69`/`max_format=69`；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 9 个 Linux native `.so`，98 条类路径/4405 资源对象（4405 唯一哈希）SHA-1 校验通过；asset index `27`；夹具由 `fixture-1.14.2` 升级，出现 unidentified registry 映射告警后继续进入世界，`allowCommands=1`，既有 Left/Right/Hidden 标记保留，场景命令定位到 `0.5 4 0.5`。Forge 其余版本（1.21.9 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.10 P00 短测

- Forge 1.21.10（`1.21.10-60.1.18`，Java 21）真机 P00 短测通过：3087 帧、2347 可见帧、1972 运动可见帧，P95 0.974 px、最大 1.023 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 389.05 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.10-forge-p00.log](P12/12.2/1.21.10-forge-p00.log)。
- 新增 `probe/forge12110/`：通过 `adapter` 复用 `probe/forge1219/Probe.java`（Forge 60.1.18 使用 EventBus 7.0.1，`TickEvent`/`RenderTickEvent` 接口与 `RenderTickEvent.Post` record `timer()` 签名同 1.21.9；`Window.handle()` 同 1.21.9）；启动装配延续 1.21.9：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.10-forge-60.1.18`；bootstrap 2.1.8/bootstrap-api 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 33.3.1-jre/failureaccess 1.0.2/ModLauncher 10.2.4/EventBus 7.0.1/ForgeSPI 7.1.5/Coremods 5.2.6/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1/JarJarFileSystems 0.4.2；`pack.mcmeta` 使用 `min_format=69`/`max_format=69`；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 9 个 Linux native `.so`，100 条类路径/4405 资源对象（4405 唯一哈希）SHA-1 校验通过；asset index `27`；安装器 `forge-1.21.10-60.1.18-installer.jar` SHA-1 `95051482e9e500fc28a20a22c302e569b44d9d82`，首次 version manifest 超时后预置官方 JSON/client 重跑成功，未下载 67 个库/native artifact 已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现 unidentified registry 映射告警后继续进入世界，既有 Left/Right/Hidden 标记与场景保留，F8 复位定位到 `0.5 4 0.5`。Forge 其余版本（1.21.10 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 1.21.11 P00 短测

- Forge 1.21.11（`1.21.11-61.2.5`，Java 21）真机 P00 短测通过：3366 帧、2584 可见帧、2181 运动可见帧，P95 0.958 px、最大 1.023 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 342.15 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.21.11-forge-p00.log](P12/12.2/1.21.11-forge-p00.log)。
- 新增 `probe/forge12111/`：通过 `adapter` 复用 `probe/forge1219/Probe.java`（Forge 61.2.5 使用 EventBus 7.0.5，`TickEvent`/`RenderTickEvent` 接口与 `RenderTickEvent.Post` record `timer()` 签名同 1.21.9；`Window.handle()` 同 1.21.9）；启动装配延续 1.21.10：`net.minecraftforge.bootstrap.ForgeBootstrap` 直接完整 classpath + `-DlibraryDirectory`，子版本 id `1.21.11-forge-61.2.5`；bootstrap 2.1.8/bootstrap-api 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.10.1/guava 33.5.0-jre/failureaccess 1.0.3/ModLauncher 10.2.6/EventBus 7.0.5/ForgeSPI 8.0.0/Coremods-API 5.3.1/Nashorn 15.4/JNA 5.15.0/Log4j 2.24.1/JarJarFileSystems 0.4.2；`pack.mcmeta` 使用 `min_format=75`/`max_format=75`；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 9 个 Linux native `.so`，89 条类路径/4593 资源对象（4593 唯一哈希）SHA-1 校验通过；asset index `29`；安装器 `forge-1.21.11-61.2.5-installer.jar` SHA-1 `74513382a8b92ca003530a4300318d355132b0e1`，未下载 57 个库/native artifact 已按官方 SHA-1 补齐；夹具由 `fixture-1.14.2` 升级，出现 unidentified registry 映射告警后继续进入世界，既有 Left/Right/Hidden 标记与场景保留，F8 复位定位到 `0.5 4 0.5`。Forge 其余版本（1.21.11 之后）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 26.1 P00 短测

- Forge 26.1（`26.1-62.0.9`，Java 25）真机 P00 短测通过：3457 帧、2587 可见帧、2134 运动可见帧，P95 0.961 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 373.07 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/26.1-forge-p00.log](P12/12.2/26.1-forge-p00.log)。
- 新增 `probe/forge26_1/`：Forge 62/EventBus 7.0.1（`TickEvent.ClientTickEvent.Post`/`RenderTickEvent.Post`，`@SubscribeEvent` 改包 `eventbus.api.listener`，`RenderTickEvent.Post.timer()`，`Window.handle()`），独立 `Probe.java` 适配 26.1 官方名并沿用 CPU 投影限制；`ForgeBootstrap` 2.x 直接完整 classpath + `-DlibraryDirectory`，子版本 id `26.1-forge-62.0.9`；bootstrap 2.1.8/bootstrap-api 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 33.5.0-jre/failureaccess 1.0.3/ModLauncher 10.2.4/EventBus 7.0.1/ForgeSPI 8.0.0/Coremods-API 5.3.0/JNA 5.17.0/Log4j 2.25.2/JarJarFileSystems 0.4.2；`pack.mcmeta` 使用 `min_format=84`/`max_format=84`；`prepare.py` 按 `group:artifact` 去重类路径依赖，抽取 9 个 Linux native `.so`，88 条类路径/4752 资源对象（4752 唯一哈希）SHA-1 校验通过；asset index `30`；安装器 `forge-26.1-62.0.9-installer.jar` SHA-1 `c056b14c0f11226a0b6a03ed5e27452310353404`；`env -u WAYLAND_DISPLAY` 强制 X11（GLFW 3.4 默认 Wayland 在 Niri 下报无窗口位置）；夹具由 `fixture-1.14.2` 升级（确认升级并进世界），F8 复位定位到 `0.5 4 0.5`。Forge 其余版本（26.1.1+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 26.1.1 P00 短测

- Forge 26.1.1（`26.1.1-63.0.2`，Java 25）真机 P00 短测通过：3092 帧、2343 可见帧、1940 运动可见帧，P95 0.961 px、最大 1.019 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 439.03 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/26.1.1-forge-p00.log](P12/12.2/26.1.1-forge-p00.log)。
- 新增 `probe/forge26_1_1/`：通过 `adapter` 复用 `probe/forge26_1/Probe.java`（Forge 63.0.2 仍使用 EventBus 7.0.1，API 同 26.1）；`ForgeBootstrap` 2.x 直接完整 classpath + `-DlibraryDirectory`，子版本 id `26.1.1-forge-63.0.2`；bootstrap 2.1.8/bootstrap-api 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.9.1/guava 33.5.0-jre/failureaccess 1.0.3/ModLauncher 10.2.4/EventBus 7.0.1/ForgeSPI 8.0.0/Coremods-API 5.3.0/JNA 5.17.0/Log4j 2.25.2/JarJarFileSystems 0.4.2；`pack.mcmeta` 使用 `min_format=84`/`max_format=84`；`prepare.py` 抽取 9 个 Linux native `.so`，88 条类路径/4752 资源对象（4752 唯一哈希）SHA-1 校验通过；asset index `30`；安装器 `forge-26.1.1-63.0.2-installer.jar` SHA-1 `e62ae992c27bb98989fbabc70eb627b840bcd168`；`env -u WAYLAND_DISPLAY` 强制 X11；夹具由 `fixture-1.14.2` 升级，F8 复位定位到 `0.5 4 0.5`。Forge 其余版本（26.1.2+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 26.1.2 P00 短测

- Forge 26.1.2（`26.1.2-64.1.7`，Java 25）真机 P00 短测通过：3464 帧、2572 可见帧、2115 运动可见帧，P95 0.957 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 368.79 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/26.1.2-forge-p00.log](P12/12.2/26.1.2-forge-p00.log)。
- 新增 `probe/forge26_1_2/`：通过 `adapter` 复用 `probe/forge26_1/Probe.java`（Forge 64.1.7 使用 EventBus 7.0.5，API 同 26.1）；`ForgeBootstrap` 2.x 直接完整 classpath + `-DlibraryDirectory`，子版本 id `26.1.2-forge-64.1.7`；bootstrap 2.1.8/bootstrap-api 2.1.8/securemodules 2.2.24/unsafe 0.9.2/ASM 9.10.1/guava 33.5.0-jre/failureaccess 1.0.3/ModLauncher 10.2.6/EventBus 7.0.5/ForgeSPI 8.0.0/Coremods-API 5.3.1/JNA 5.17.0/Log4j 2.25.2/JarJarFileSystems 0.4.2；`pack.mcmeta` 使用 `min_format=84`/`max_format=84`；`prepare.py` 抽取 9 个 Linux native `.so`，88 条类路径/4752 资源对象（4752 唯一哈希）SHA-1 校验通过；asset index `30`；安装器 `forge-26.1.2-64.1.7-installer.jar` SHA-1 `14d83d20b6587ea8c183b1b3451a93cd85aca2f8`；`env -u WAYLAND_DISPLAY` 强制 X11；夹具由 `fixture-1.14.2` 升级，F8 复位定位到 `0.5 4 0.5`。Forge 其余版本（26.2+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 26.2 P00 短测

- Forge 26.2（`26.2-65.1.9`，Java 25）真机 P00 短测通过：1818 帧、1378 可见帧、1179 运动可见帧，P95 0.974 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 733.90 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/26.2-forge-p00.log](P12/12.2/26.2-forge-p00.log)。
- 新增 `probe/forge26_2/`：通过 `adapter` 复用 `probe/forge26_1/Probe.java`；`pack.mcmeta` 使用 `min_format=88`/`max_format=88`；`prepare.py` 修正 natives 去重顺序以纳入官方 `org.lwjgl:lwjgl:3.4.1:unsafe`（`lwjgl-3.4.1-unsafe.jar`），补齐 33 个未下载库（gson 2.14.0/icu4j 78.3/netty 4.2.15/log4j 2.26.0 等），抽取 12 个 Linux native `.so`，92 条类路径/5059 资源对象（5059 唯一哈希）SHA-1 校验通过；asset index `32`；安装器 `forge-26.2-65.1.9-installer.jar` SHA-1 `89919ac6914a29f39cce7b8ee3c9dbae50aa929b`；`round.sh` 焦点匹配 26.2；日志帧率约 36.7 fps。Forge 其余版本（26.3+）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 26.3 P00 短测

- Forge 26.3（`26.3-66.1.12`，Java 25）真机 P00 短测通过：3600 帧、2676 可见帧、2182 运动可见帧，P95 0.954 px、最大 1.022 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 342.20 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/26.3-forge-p00.log](P12/12.2/26.3-forge-p00.log)。
- 新增独立 `probe/forge26_3/Probe.java`：26.3 移除 GLFW 改用 SDL 键盘（`InputConstants.isKeyDown`/`KEY_F8`/`KEY_N`）与 LWJGL 3.4.3，帧缓冲改 `Window.getWidth()`/`getHeight()`；回显 `Forge 26.3 probe ready`；`pack.mcmeta` 使用 `min_format=97`/`max_format=97`；`prepare.py` 延续 natives 去重修正，抽取 11 个 Linux native `.so`，91 条类路径/5149 资源对象（5149 唯一哈希）SHA-1 校验通过；asset index `34`（补齐 141 个资源对象与 39 个官方库）；安装器 `forge-26.3-66.1.12-installer.jar` SHA-1 `acc6a18c94de3a2d57323f8e25bd4bafc3a6cd41`；`round.sh` 焦点匹配 26.3。Forge 其余版本（26.4）、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-20 · P12.2 Forge 26.4 P00 短测

- Forge 26.4（`26.4-67.0.6`，Java 25）真机 P00 短测通过：3235 帧、2437 可见帧、2032 运动可见帧，P95 0.970 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 377.20 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/26.4-forge-p00.log](P12/12.2/26.4-forge-p00.log)。
- 新增独立 `probe/forge26_4/Probe.java`：Forge 67 / EventBus 7.0.6 移除 `MinecraftForge.EVENT_BUS`，改为 `TickEvent.ClientTickEvent.Post.BUS.addListener(...)` 与 `TickEvent.RenderTickEvent.Post.BUS.addListener(...)`；回显 `Forge 26.4 probe ready`；`pack.mcmeta` 使用 `min_format=104`/`max_format=104`；输入/窗口沿用 SDL `InputConstants.isKeyDown` 与 `Window.getWidth()/getHeight()`；`prepare.py` 抽取 11 个 Linux native `.so`，92 条类路径/5404 资源对象（5404 唯一哈希）SHA-1 校验通过；asset index `36`（补齐 48 个官方库）；安装器 `forge-26.4-67.0.6-installer.jar` SHA-1 `82cca17840ad611eddebbd59141e3ab61fada653`；`round.sh` 焦点匹配 26.4。Forge 1.8.9 与 1.9–1.12.1 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P11.1 Kill Aura 纯模型

- 新增 `probe/combat/KillAura.java`（纯设置/目标过滤与优先级/Single-Switch/转角与 1.8/1.9+ 攻击节奏）与 `probe/combat/KillAuraTest.java`；Java 8 编译并通过 `24 checks`，日志 [P11/11.1-tests.log](P11/11.1-tests.log)。
- 尚未接入 Forge 1.8.9 宿主，未做真机离线两轮场景；11.2 模型仍 BLOCKED，P11 未签。

## 2026-12-21 · P11.1 Kill Aura 行为基准草稿

- 从只读来源（旧 Nocturne `50b30594`、eps-plus、Nyx）提取 Kill Aura 设置项/默认值/范围、启停/暂停/世界切换、七类目标过滤、Single/Switch 与优先级、1.8/1.9+ 攻击节奏、ESP 四模式及离线基准场景，见 [P11/11.1-behavior-spec.md](P11/11.1-behavior-spec.md)。
- 仅行为基准草稿：未复制来源实现，未开始编码与真机两轮验收；11.2 AI 模型仍 BLOCKED，P11 仍未签。

## 2026-12-21 · P12.3 准入与阻塞矩阵

- 核对 P12.3 ACCEPTANCE C 准入：P11 仍 BLOCKED；Forge 1.8.9 具备 P00/P02/P04/P08/P09/P10 证据但缺 P11，三个 Fabric 锚点仅 P00/P03/P04，P08/P09/P10 未接线；其余适用版本仅完成 P12.2 P00 短测。矩阵见 [P12/12.3/README.md](P12/12.3/README.md)。
- 验证 Java 16 回退：`probe/fabric/run.sh` 在 `PROBE_JAVA` 未设置、版本要求 Java 16 时解析到 `/home/liuyyx/.cache/nocturne-jre16/bin/java`（`bash -x` 假缓存实测）；P12.3 仍未开始逐格执行，不能签 PASS。

## 2026-12-21 · P12.1 Java 16 持久路径登记

- `probe/compat/inventory.py` 的 JDK 探测新增 `$HOME/.cache/nocturne-jre16`（Azul Zulu 16.0.2，`bin/java` 可执行）作为 Java 16 路径；1.17/1.17.1 的 24 行（2 版本 × 4 加载器 × 3 平台）`local_jdk` 已从 null 更新为该路径，`versions.json` 与 `inventory.md` 同步，`sha256.txt` 校验通过。
- `probe/fabric/run.sh` 在未显式设置 `PROBE_JAVA` 且版本要求 Java 16 时自动使用该持久缓存，不再依赖 `/tmp` 临时 JRE；Java 16 未安装到 `/usr/lib/jvm`，但路径已固定可复跑。

## 2026-12-21 · P12.2 原版阻塞与 NeoForge 元数据重试

- Forge 54 个适用版本的 P12.2 P00 短测日志已全部补齐（`plan/reports/P12/12.2/*-forge-p00.log` 54 份）。
- 原版（vanilla）67 个官方版本 × 3 平台共 201 行：无受支持的原版宿主入口（计划禁止进程注入/拦改网络/绕过捕获），按 P12 过关条件记为 BLOCKED，见 [P12/12.2/vanilla-blocked.log](P12/12.2/vanilla-blocked.log)；不以 Forge/Fabric 证据替代。
- 重试官方 NeoForge Maven 元数据仍不可达（IPv4 DoH 找到 A 记录后直连 443 也超时；仅 GitHub 标签可访问但不是构建清单），201 个 NeoForge UNKNOWN 保持不变，见 [P12/12.1/neoforge-retry-2026-12-21.log](P12/12.1/neoforge-retry-2026-12-21.log)。

## 2026-12-21 · P12.2 Forge 1.8.9 P00 短测

- Forge 1.8.9（`1.8.9-11.15.1.2318-1.8.9`，Java 8）P12.2 P00 短测通过：2933 帧、2244 可见帧、1819 运动可见帧，P95 0.963 px、最大 1.015 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 337.72 px）与 `offset-8`（P95 12.36 px）反例均拒绝，见 [P12/12.2/1.8.9-forge-p00.log](P12/12.2/1.8.9-forge-p00.log)。
- 使用本机既有 `~/.minecraft/versions/1.8.9-Forge` 安装（Forge `11.15.1.2318`），新增 `probe/forge189/prepare.py` 与 `round.sh`；`prepare.py` 校验 50 条类路径/7 个 native/734 个 asset object；既有 `Probe.java` 使用 `RenderWorldLastEvent.partialTicks` 公开字段（与 1.9+ 的 `getPartialTicks()` 不同），未启用 `NOCTURNE_HUD`/`NOCTURNE_WORLD`，仅跑 P00 标记/帧日志；新建超平坦创造世界并执行既有 `scene.txt`，相机稳定在 `[0.5, 5.62, 0.5, 0, 0]`，Left/Right 可见、Hidden 遮挡。Forge 适用版本已全部补齐 P12.2 P00 短测；vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.9 P00 短测

- Forge 1.9（`1.9-12.16.1.1938-1.9.0`，Java 8）真机 P00 短测通过：2979 帧、2541 可见帧、2116 运动可见帧，P95 0.961 px、最大 1.022 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 448.60 px）与 `offset-8`（P95 12.35 px）反例均拒绝，见 [P12/12.2/1.9-forge-p00.log](P12/12.2/1.9-forge-p00.log)。
- 新增 `probe/forge19/`：复用 1.9.4 系列探针截面，仅改 `@Mod`/`mcmod.info`/启动版本/ready/焦点匹配；构建号带 `-1.9.0` 后缀；核对 `deobfuscation_data-1.9.lzma` 全部探针 SRG 符号；安装器无 `--installClient`，按内嵌 `install_profile.json` 手工装配 19 条库并提取 universal jar，补齐 `realms:1.8.7`，复用 1.9 资源索引 1049 个对象；`prepare.py` 生成 49 条类路径/6 个 native；首轮因服务端跳 tick 丢失地板 `/fill` 导致掉出世界，重生后单独慢速补齐 `525 blocks` 地板并完成评分；场景沿用 `ArmorStand` 与封闭石质外壳。Forge 1.8.9 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.9.4 P00 短测

- Forge 1.9.4（`1.9.4-12.17.0.2317-1.9.4`，Java 8）真机 P00 短测通过：3055 帧、2333 可见帧、1878 运动可见帧，P95 0.966 px、最大 1.018 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 282.65 px）与 `offset-8`（P95 12.35 px）反例均拒绝，见 [P12/12.2/1.9.4-forge-p00.log](P12/12.2/1.9.4-forge-p00.log)。
- 新增 `probe/forge194/`：复用 1.10 系列探针截面，仅改 `@Mod`/`mcmod.info`/启动版本/资源索引 `1.9`/ready/焦点匹配；核对 `deobfuscation_data-1.9.4.lzma` 全部探针 SRG 符号；安装器无 `--installClient`，按内嵌 `install_profile.json` 手工装配 19 条库并提取 universal jar，补齐 `realms:1.8.19` 与 146 个资源对象，复用已校验缓存；`prepare.py` 生成 50 条类路径/6 个 native，1049 个资源对象校验通过；首轮服务端跳 tick 导致部分 `/fill` 未执行、玩家掉出世界，重生后以更慢命令间隔重放 `scene.txt` 完成并通过评分；场景沿用 `ArmorStand` 与封闭石质外壳。Forge 1.8.9 与 1.9 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.10 P00 短测

- Forge 1.10（`1.10-12.18.0.2000-1.10.0`，Java 8）真机 P00 短测通过：2988 帧、2555 可见帧、2110 运动可见帧，P95 0.972 px、最大 1.022 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 492.72 px）与 `offset-8`（P95 12.35 px）反例均拒绝，见 [P12/12.2/1.10-forge-p00.log](P12/12.2/1.10-forge-p00.log)。
- 新增 `probe/forge110/`：复用 1.10.2/1.11 系列探针截面，仅改 `@Mod`/`mcmod.info`/启动版本/ready/焦点匹配；构建号带 `-1.10.0` 后缀；核对 `deobfuscation_data-1.10.lzma` 全部探针 SRG 符号；安装器无 `--installClient`，按内嵌 `install_profile.json` 手工装配 19 条库并提取 universal jar，补齐 `realms:1.9.1`，复用 1112 个资源对象；`prepare.py` 生成 50 条类路径/6 个 native；场景沿用 `ArmorStand` 与封闭石质外壳。Forge 1.8.9 与 1.9–1.9.4 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.10.2 P00 短测

- Forge 1.10.2（`1.10.2-12.18.3.2511`，Java 8）真机 P00 短测通过：3073 帧、1879 可见帧、1440 运动可见帧，P95 0.961 px、最大 1.019 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 253.52 px）与 `offset-8`（P95 12.34 px）反例均拒绝，见 [P12/12.2/1.10.2-forge-p00.log](P12/12.2/1.10.2-forge-p00.log)。
- 新增 `probe/forge1102/`：复用 1.11 系列探针截面，仅改 `@Mod`/`mcmod.info`/启动版本/资源索引 `1.10`/ready/焦点匹配；`RenderWorldLastEvent.getPartialTicks()` 与 `TickEvent.phase` 同 1.11.2；核对 `deobfuscation_data-1.10.2.lzma` 全部探针 SRG 符号；安装器无 `--installClient`，按内嵌 `install_profile.json` 手工装配 19 条库并提取 universal jar，补齐 `authlib:1.5.22`、`realms:1.9.8` 与 186 个资源对象；`prepare.py` 生成 50 条类路径/6 个 native，1112 个资源对象校验通过；实体 ID 为 `ArmorStand`（非 `armor_stand`），场景已更新。Forge 1.8.9 与 1.9–1.10 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.11 P00 短测

- Forge 1.11（`1.11-13.19.1.2199`，Java 8）真机 P00 短测通过：2990 帧、2541 可见帧、2065 运动可见帧，P95 0.964 px、最大 1.008 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 415.64 px）与 `offset-8`（P95 12.34 px）反例均拒绝，见 [P12/12.2/1.11-forge-p00.log](P12/12.2/1.11-forge-p00.log)。
- 新增 `probe/forge111/`：复用 1.11.2/1.12 系列探针截面，仅改 `@Mod`/`mcmod.info`/启动版本/ready/焦点匹配；核对 `deobfuscation_data-1.11.lzma` 全部探针 SRG 符号；`RenderWorldLastEvent.getPartialTicks()` 与公开 `TickEvent.phase` 同 1.11.2；安装器无 `--installClient`，按内嵌 `install_profile.json` 手工装配 19 条库并提取 universal jar，补齐官方原版缺失的 `realms:1.10.4`，复用 1.11 资源索引 1196 个对象；`prepare.py` 生成 50 条类路径/6 个 native。Forge 1.8.9 与 1.9–1.10.2 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.11.2 P00 短测

- Forge 1.11.2（`1.11.2-13.20.1.2588`，Java 8）真机 P00 短测通过：2945 帧、2237 可见帧、1777 运动可见帧，P95 0.971 px、最大 1.025 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 370.69 px）与 `offset-8`（P95 12.35 px）反例均拒绝，见 [P12/12.2/1.11.2-forge-p00.log](P12/12.2/1.11.2-forge-p00.log)。
- 新增 `probe/forge1112/`：复用 1.12 系列探针截面，仅改 `@Mod`/`mcmod.info`/启动版本/资源索引 `1.11`/ready/焦点匹配；`RenderWorldLastEvent.getPartialTicks()` 与 `TickEvent` 字段同 1.12.2；核对 `deobfuscation_data-1.11.2.lzma` 全部探针 SRG 符号；安装器无 `--installClient`，按内嵌 `install_profile.json` 手工装配 19 条库并提取 universal jar，补齐 13 个原版库、2 个 Forge 子库与 187 个资源对象，全部 SHA-1 校验；`prepare.py` 生成 50 条类路径/6 个 native，1196 个资源对象校验通过；`scene.txt` 沿用封闭石质外壳。Forge 1.8.9 与 1.9–1.11 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.12 P00 短测

- Forge 1.12（`1.12-14.21.1.2443`，Java 8）真机 P00 短测通过：2997 帧、1924 可见帧、1529 运动可见帧，P95 0.968 px、最大 1.021 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 397.47 px）与 `offset-8`（P95 12.35 px）反例均拒绝，见 [P12/12.2/1.12-forge-p00.log](P12/12.2/1.12-forge-p00.log)。
- 新增 `probe/forge112/`：复用 1.12.1/1.12.2 探针截面，仅改 `@Mod`/`mcmod.info`/启动版本/ready/焦点匹配；核对 `deobfuscation_data-1.12.lzma` 全部探针 SRG 符号；安装器无 `--installClient`，按内嵌 `install_profile.json` 手工装配 19 条库并提取 universal jar，复用已校验的 1.12.1 缓存库与 1305 个资源对象；`prepare.py` 生成 51 条类路径/6 个 native；`scene.txt` 因普通世界暴露地下水和岩浆，增加 `y=10` 石顶棚与四周石围壁并清空内部，相机稳定在 `[0.5, 5.62, 0.5, 0, 0]`，Left/Right 可见、Hidden 遮挡。Forge 1.8.9 与 1.9–1.11.2 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P12.2 Forge 1.12.1 P00 短测

- Forge 1.12.1（`1.12.1-14.22.1.2485`，Java 8）真机 P00 短测通过：2986 帧、2550 可见帧、2121 运动可见帧，P95 0.975 px、最大 1.023 px，遮挡误报与相机错帧均为 0；`previous-camera`（P95 480.49 px）与 `offset-8`（P95 12.34 px）反例均拒绝，见 [P12/12.2/1.12.1-forge-p00.log](P12/12.2/1.12.1-forge-p00.log)。
- 新增 `probe/forge1121/`：复用 `probe/forge1122/Probe.java` 的 1.12.2 事件/反射截面，仅改 `@Mod`/`mcmod.info`/版本参数/ready/焦点匹配；`deobfuscation_data-1.12.1.lzma` 已核对全部探针 SRG 符号；1.12.1 安装器无 `--installClient` CLI，按内嵌 `install_profile.json` 手工装配子版本 JSON（19 条库）并提取 universal jar，补齐 `realms:1.10.17` 与 4 个 Forge 库，全部 SHA-1 校验；`prepare.py` 生成 51 条类路径/6 个 native，1305 个 asset object 校验通过；安装器 SHA-1 `d2440e6007512ed148c4887fa0a43ac37b6e5d70`；场景施工改为先传送到 `y=20` 再铺 `y=3` 地板/墙，避免掉出世界。Forge 1.8.9 与 1.9–1.12 旧版适配、vanilla、NeoForge 及 P12.3 ACCEPTANCE C 仍待补。

## 2026-12-21 · P11.1 Kill Aura Forge 1.8.9 宿主与两轮离线场景

- 新增 `probe/forge189/KillAuraOverlay.java`：Forge 1.8.9 宿主接入选靶、Single/Switch、目标类别/隐身过滤、平滑转角、CPS 攻击、暂停（界面/失焦/死亡/旁观/载具/使用物品）、K 键禁用、世界切换清理与 ESP 四模式（CaptureMark/Circle/Firefly/Deobf）；ESP 复用 `Probe.render` 矩阵上下文，Deobf 命中标记/超时清理/禁用清理已接入。
- 纯模型 `probe/combat/KillAura.java` 增加 ESP 配置；`KillAuraTest` 26 checks 通过，见 [P11/11.1-tests.log](P11/11.1-tests.log)。
- 真机两轮（独立进程/独立存档副本，默认 Forge 1.8.9、Linux Niri 隔离桌面）覆盖空世界、单个、多个、暂停、禁用、退出世界、切换世界；补充切换目标+CaptureMark、Firefly、Deobf、ESP 关闭+类别过滤、弓+箭使用物品暂停。日志与截图见 [P11/11.1/report.md](P11/11.1/report.md)。P11.2 仍 BLOCKED，11.3–11.5 未开始，P11 未签。

## 2026-12-21 · P11.3 Scaffold 核心实现与两轮离线场景

- 新增 `probe/movement/Scaffold.java`（默认配置/黑名单/延迟/放置/耗尽/取消状态）与 `ScaffoldTest.java`（31 checks），日志 [P11/11.3-tests.log](P11/11.3-tests.log)。
- 新增 `probe/forge189/ScaffoldOverlay.java` 并接入 `Probe`/`run.sh`：热键栏选方块、目标与支撑校验、`PlayerControllerMP.func_178890_a` 放置、槽位恢复、J 键取消、世界切换清理。
- Forge 1.8.9 两轮离线场景覆盖无材料、3 个石头逐格放置耗尽（3→2→1→0）、取消后无放置、恢复放置、离开世界清理；证据见 [P11/11.3/report.md](P11/11.3/report.md)。未移植 GodBridge/Polar/Elowen/Raven、旋转管理、SafeWalk 等扩展能力；P11.2 仍 BLOCKED，11.4/11.5 未开始，P11 未签。

## 2026-12-21 · P11.4 Stealer 核心实现与两轮离线场景

- 新增 `probe/player/Stealer.java`（筛选、装备比较、容量、节流/自动关闭模型）与 `StealerTest.java`（40 checks），日志 [P11/11.4-tests.log](P11/11.4-tests.log)。
- 新增 `probe/forge189/StealerOverlay.java` 并接入 `Probe`/`run.sh`：仅打开的箱子界面工作，按槽位取物、110ms 间隔、自动关闭、界面关闭立即停止并记录箱子/背包总数。
- Forge 1.8.9 两轮离线场景覆盖空箱、部分物品筛选（跳过木棍）、满背包、不可容纳仅移动 1 个、操作中关界面后立即停止与总量守恒；证据见 [P11/11.4/report.md](P11/11.4/report.md)。未实现 Instant、类别开关、carried 检查等扩展能力；P11.2 仍 BLOCKED，11.5 未开始，P11 未签。

## 2026-12-21 · P11.5 InvManager 核心实现与两轮离线场景

- 新增 `probe/player/InvManager.java`（主背包 9..35 分类排序、重复堆合并、热键栏 0..8 保护、原子移动组计划）与 `InvManagerTest.java`（86 checks），日志 [P11/11.5-tests.log](P11/11.5-tests.log)。
- 新增 `probe/forge189/InvManagerOverlay.java` 并接入 `Probe`/`run.sh`：仅玩家背包界面工作，按 95ms 间隔执行原子移动组，关闭界面立即停止且无 carried 残留；与 Stealer 同时注册互不触发。
- Forge 1.8.9 两轮离线场景覆盖乱序、重复合并、受保护热键栏、已整理二次、满格、与 Stealer 组合取物隔离、关闭背包后停止与恢复；证据见 [P11/11.5/report.md](P11/11.5/report.md)。未实现自动穿甲、热键栏供应切换、丢弃清理等扩展能力；P11.2 仍 BLOCKED，P11 未签。

## 2026-12-22 · P13.1 Linux Niri 平台本机范围核验

- 汇总 Linux Niri/XWayland 既有证据（GPU RTX 5060/620.85.02、P07 缩放矩阵、P01/P07/P08/P09 失焦、P05/P08 IME、P08 独立/覆盖两种窗口与点击穿透矩阵），并补测运行时输出缩放变化：`niri msg output winit scale 1.5` 后输出 853×533、Nocturne GUI 自适应 821×512 并重排，恢复 1.0 回 1280×800，见 [P13/13.1/report.md](P13/13.1/report.md)。
- 限制：隔离虚拟输出仅 1280×800 单模式，`xrandr` 改模式返回 BadMatch，运行时分辨率模式/物理显示器切换未测；Windows/macOS 未测，P13 整体 ACTIVE、13.1 记 PASS（本机 Linux 范围）。

## 2026-12-22 · P14.4 自动回归复跑(PASS,原始帧/既有证据范围)

- 重跑 Java 回归:HistoryGuards 14、Markers 故障隔离、ReferenceProjection 5、Settings 意图/修订/重启、KillAura 26、Scaffold 31、Stealer 40、InvManager 86、Hud 109、WorldFeatures 89 checks 全部通过。
- 重跑 Python 6+6 tests 与 Rust GUI 29 tests 全部通过;日志见 [P14/14.4/regression.log](P14/14.4/regression.log)。
- 原始帧复跑 P02 normal/previous-camera/offset-8(1.8.9/1.21.11/26.3)、P00 过期帧 4 tests、P08 导入 6 tests 通过;断连/禁用与 P10 计分板现场引用;14.4 记 PASS(本机/既有原始帧范围),P14 整体 ACTIVE。日志 [P14/14.4/historical-replay.log](P14/14.4/historical-replay.log),报告 [P14/14.4/report.md](P14/14.4/report.md)。

## 2026-12-22 · P14.1 基准前置环境与阈值

- 记录 Linux Niri 1280×800、RTX 5060 Laptop GPU/620.85.02、Java 8/Forge 1.8.9 与可用锚点;1.16.5 未接入。
- 固定计划阈值:关闭全部功能 5%/0.5ms、常用 HUD 10%/1ms、GUI 到首帧 P95 50ms、长稳 60 分钟/GUI100/世界20/重连10、RSS 15%;四种状态各 60s 预热 + 120s 采样 × 3 轮。
- 新增 `probe/benchmark.py` 帧时间统计脚本并自测通过;Forge 1.8.9 临时会话 60s+120s 仪器试点:7343 帧,P50 15.81ms、P95 20.43ms、P99 24.45ms、max 108.01ms、>50ms 3 帧(含菜单/加载,不作门槛判定),见 [P14/14.1/pilot.json](P14/14.1/pilot.json)。
- 完成 Forge 1.8.9 HUD+标签框状态单轮 60s+120s 实测:7816 帧,P95 19.05ms、P99 20.11ms、max 24.17ms、>50ms 0;RSS 1.37–1.55GB、线程 56、FD 183、GPU 7%/显存 2563MB;见 [P14/14.1/hud-r1-frames.json](P14/14.1/hud-r1-frames.json)、[hud-r1-resources.json](P14/14.1/hud-r1-resources.json)。
- HUD+标签框状态完成 3 轮 60s+120s 实测:P95 19.05/18.79/18.74ms,中位数 18.79ms、最差 19.05ms;三轮 RSS 1.37–1.90GB、线程 56、FD 183、GPU 7%/显存 2563–2575MB;见 [P14/14.1/hud-summary.json](P14/14.1/hud-summary.json)。
- 原游戏/全部关闭/GUI 状态与其余锚点(含 1.16.5)仍待补;见 [P14/14.1/environment.md](P14/14.1/environment.md)。
