# Nocturne 基础交接 · Linux Niri 窗口化

范围：自有离线单人世界、命名盔甲架、名字开关和碰撞体框。不能外推到其他加载器、联机、所有实体或其余 62 份历史表。先核对[进度](../progress.md)、[冻结契约](../P02/contract.md)、[原始差异](../P03/changes.diff)。P03 以外不改冻结项。

## 03.2 空目录接手演练

在仓库根目录用 Bash。硬件基线 RTX 5060 Laptop，Niri isolated winit 1280×800、比例 1、XWayland、prime-run，游戏窗口可大于桌面。依赖 JDK 8 与 25（`/usr/lib/jvm/java-{8,25}-openjdk`）、Python 3.11+、jq、curl、unzip、cc、libXtst、libX11、xdotool。面板另需 Rust、GTK4、Vulkan。命令里的 `iso` 是机器上的隔离 Niri 工具，不在宿主桌面回放鼠标。每次启动脚本均复制存档并打印 `Test instance: <目录>`，绝不指向用户在玩的存档。

先选择只读资源和测试世界。`CACHE_SOURCE` 是含 game.json、client.jar、assets、libraries、mods 的已准备 1.16.5 目录；没有缓存可传空目录，准备器按摘要获取上游。`FIXTURE` 是已经升级并退出的测试存档目录。当前机器的临时来源见[演练记录](../P03/rehearsal/environment.txt)。缓存可删除，不能把临时路径当永久依赖。

重建存档：在隔离 Niri 中用 `MC_ROOT=/home/liuyyx/.minecraft probe/forge189/run.sh` 启动 Forge 1.8.9，创造、允许命令、超平坦、无建筑。按 [scene.txt](../../../probe/forge189/scene.txt) 每行一次执行并保存退出。下方无探针启动时先将 `FIXTURE` 设成该世界目录；单人 → Reference → 确认升级副本，F3+B 核对原版框，保存退出后将 `FIXTURE` 改为 `$B/saves/Reference`。已有升级副本则直接在无探针主菜单退出。

```bash
R=$PWD
V=$R/probe/fabric/1.16.5
D=$(mktemp -d)
C=$D/1.16.5
mkdir "$D/state"
iso() { mcp__niri_cua_isolated_launch --shell --command "$1"; }
sha256sum -c plan/reports/P02/common.sha256
python3 "$V/prepare.py" "$D" "$CACHE_SOURCE"
iso "TEST_SAVE='$FIXTURE' '$V/run.sh' '$C' > '$D/base.log' 2>&1"
```

等到主菜单后关掉基线窗口，再执行：

```bash
B=$(awk 'NR==1{print $3}' "$D/base.log")
bash probe/fabric/build.sh "$C" "$B"
iso "NOCTURNE_STATE='$D/state' TEST_SAVE='$FIXTURE' PROBE_JAR='$C/probe.jar' '$V/run.sh' '$C' > '$D/game.log' 2>&1"
```

等主菜单，选 Singleplayer → 第一项 → Play Selected World，等两个青色框出现。未显示时不要跑分。隔离桌面用 `mcp__niri_cua_isolated_list_windows` 取当前游戏 ID 赋给 `ID`。仅对平铺窗口切换一次 floating。以下命令在同一 shell 执行：

```bash
W=$(awk 'NR==1{print $3}' "$D/game.log")
mcp__niri_cua_isolated_window floating --id "$ID"
mcp__niri_cua_isolated_niri_action set-window-width --args 1920 --args --id --args "$ID"
mcp__niri_cua_isolated_niri_action set-window-height --args 1105 --args --id --args "$ID"
mcp__niri_cua_isolated_move --x 960 --y 540 --space output --mode instant
mcp__niri_cua_isolated_key F8 --hold-ms 180
```

等两秒，确认焦点为游戏、第一人称。启动采集后约 50 秒内不操作桌面。

```bash
iso "'$V/round.sh' '$W' '$D/result' > '$D/round.log' 2>&1; echo \$? > '$D/exit'"
```

`exit` 出现后必须为 0。`round.sh` 先检查世界、视角、遮挡及 GUI 视口，再采 5 秒静止、10 秒匀速、快转、横移、跳跃、F5，先注入上一帧和 8px 偏移，再重评正确数据。`--fault` 命令返回 0 表示**如期拒绝**，依据是 JSON 的 `pass:false`。如预检失败，保留该目录和日志，查首个偏差，不覆盖历史结果。

```bash
jq -s -e 'map(.pass)==[false,false,true]' "$D/result/"{previous-camera,offset-8,normal}.json
python3 -B probe/score_frame_log.py "$D/result/frames.jsonl"
sha256sum -c plan/reports/P02/common.sha256
```

`normal.json` 要求至少 600 可见、120 运动可见，运动与总体 P95 均 ≤2px、最大 ≤5px、错帧/跨代/遮挡误显均为零。查看 `worst_draw_frame` 对应的 `drawFrame` 和原生 screenshots；截图只用于肉眼抽查，不用于代替同帧数据。另测 720p 时给 run.sh 增加 `PROBE_GUI_SCALE=1 PROBE_FOV=0.25`，窗口 1280×745，F8 后确认日志视口 1280×720、FOV 80；不用限定 1080p 的 round.sh。使用同一 C 驱动参数 `20000 200 240 5`，截取该段完整 JSONL 后执行同一评分器。

再执行 `python3 -B plan/reports/foundation/turns.py "$D/result/frames.jsonl"`。该检查独立统计第 15 秒后至换向点的实测偏航角，排除 F5 切换帧，只计 80°–100°，左右各至少 10 次。不能把通过几何评分等同于达到转幅要求。

## 四个宿主与原始证据

|宿主|渲染与输入|现场|
|---|---|---|
|Forge 1.8.9 / Java 8|RenderWorldLastEvent、GLU、整数视角、LWJGL 2 右 Shift|[一](../P00/00.4/189-turn90-r1/)、[二](../P00/00.4/189-turn90-r2-world/)、[输入](../P01/01.1/input-trace/)|
|Fabric 1.21.11 / Java 21|HUD、宿主 projectToScreen、intermediary 视角常量|[一](../P00/00.4/12111-turn90-r1/)、[二](../P00/00.4/12111-turn90-r2/)、[回环禁用](../P02/loopback-12111/)|
|Fabric 26.3 / Java 25|Vulkan、HUD、宿主投影和直接枚举|[一](../P00/00.4/263-cold-r2/)、[二](../P00/00.4/263-turn90-menu/)、[变焦](../P00/00.4/263-alt720-r5/)|
|Fabric 1.16.5 / Java 8|HudRenderCallback、同帧 partial、原生投影乘 Y 轴半周及相机逆旋转|[原版参照和失败](../P03/baseline/)、[第一轮](../P00/00.4/1165-r1/)、[第二轮](../P03/round2/)、[变焦](../P00/00.4/1165-alt720/)、[横移](../P03/moving/)|

第四版首次直接使用逆旋转时可见目标 `measured=null`。原生相机朝 +Z、投影朝 -Z；在版本宿主合成半周旋转后，两侧框重新出现，墙后隐藏。未修改 CPU 真值。最小文件为版本目录内 `Host.java`、`fabric.sha1`、`prepare.py`、`run.sh`、`round.sh` 和 `probe/fabric/build.sh`；其余由 [公共摘要](../P02/common.sha256) 锁定。

## 面板回放

在新游戏实例进入世界后，`cargo build --locked --manifest-path probe/panel/Cargo.toml`，在同一隔离桌面以 `$D/state` 为工作目录、`GSK_RENDERER=vulkan` 启动构建的 `nocturne-panel`。初始应用 → 关名 → 关闭窗口按 Esc 恢复游戏，框在而字消失 → 重开面板，另一个会话的修订 1 仍为关 → 打开 → 关闭面板恢复游戏。退出游戏后再改为关，过期 ack 不能显示应用；重启同一设置目录的游戏，主菜单 not-ready，入世后回执首行须匹配 `request`。[同版开关、重启和断连证据](../P03/panel/)。按住覆盖仅在 Forge 1.8.9 联调，启动面板另加 `NOCTURNE_HOLD=1`，不可在同目录并行开两个写入者。

## 变更边界

|新增工作|允许的最小变化|禁止|
|---|---|---|
|控件|复用已有布尔意图，改显示文字|在控件中直接更新游戏状态|
|布局|调整外置面板间距|在布局层轮询游戏世界|
|模块|按 names 的 ID、类别、翻译键、默认、前置能力定义新模块，先验证现有能力|给未知能力默认放行，或私改协议字段|
|版本|按 1.16.5 目录补数据、宿主、构建注册和同版测试，执行上方重建及评分|在 Markers、设置、GUI、真值中写版本判断|
|宿主能力|将原生相机枚举转换为已有 CameraView；在仓库根运行 `python3 -B -m unittest discover -s probe -p test_frame_log.py`，预期四项通过|跨帧缓存上一帧投影，猜枚举序号|

生命周期、协议、配置格式、线程归属、帧时间和宿主边界须强模型复审。遇到不兼容写 `NEEDS_ARCHITECT`，不得自行扩大契约。切换执行模型由操作者完成，接手者首先复跑 03.2，再进入 04.1。
