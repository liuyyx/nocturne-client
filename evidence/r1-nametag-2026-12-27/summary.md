# R1 共享 NameTags 最小执行路径证据（2026-12-27）

## 改动

- 新增纯 Java 8 `probe/host/NameTagCapabilities.java` + `probe/host/NameTagPresenter.java`：`SettingsView`、`WorldView`、`Camera`、`Entities`（回调 + 可复用只读 `EntityView`）、`Render.centered(text,x,baseline,color,scale)` 显式 scale、`Runtime`、可选 `Log`；无 MC 类型、`Settings` import、加载器/版本判断。
- 语义：`names=false` 在相机/实体/投影/绘制前早退（零实体查询、零 render 调用；runtime/清理一次）；`fontHeight=max(1,round(baseFontHeight*percent/100f))`，scale 50–200 夹紧；逐实体过滤 self/非 living 非 fixture/不可见（仅 VISIBLE 画标签）；`ReferenceProjection.bounds` + `NameTagStyle.display`/颜色；`(round(bounds[4]), round(bounds[5]) + fontHeight)`；generation 变化/离世清状态并写 runtime null；runtime/log 去重；`shouldCancelVanillaName(living, rawName)`。
- Fabric 1.21.1：新增 `probe/fabric/1.21.1/NameTagBindings.java`，复用 `WorldBindings` 实体流（新增可复用 `forEachNameTagEntity`）与 Host 相机字段；`Host` 在 `settings != null` 产品路径构造 `NameTagPresenter`，新增 `centeredScaled` 显式 scale；`WorldPresenter` 新增 `legacyNames` 构造重载，1.21.1 传 `false` 关闭旧 names runtime/draw，其他 Host 默认 `true` 不动；fixture/`settings==null` 保留原 Markers/FrameLog 循环。1.21.2 复用 1.21.1 Host/Bindings，随实现族启用共享路径；其他 11 个 ready 构建不含 NameTag 源。
- Forge 1.8.9：`WorldOverlay` 产品路径构造 `NameTagPresenter` + 内部反射适配器（现有实体/相机/9 点 `visibility`/`centered(..., scale, true)`/runtime/log；`livingName` 由 `shouldCancelVanillaName` 驱动）；关闭旧 product names draw/runtime，保留 ESP/traj/ore/align；`Probe` 产品路径跳过 fixture marker 绘制，fixture/`settings==null` 保留旧行为；`setNames` 保留 `settings.labelFailed(false)` off->on 语义，product 开关日志由共享 presenter 输出。
- R0 维护：`targets.json` 新增 `nametag` source group，1.21.1 实现族（1.21/1.21.1/1.21.2/1.21.3/1.21.4/1.21.5）与 Forge 1.8.9 包含；Forge 28 个 `probe_only` 补 `source_groups=["core"]`；`probe/targets.py` 拒绝重复 `source_groups` 组名、组内重复文件、跨组重复源文件（不再 set 静默去重）；`targets_test.py` 更新至 13 tests。

## 验证（未启动游戏/GUI/桌面，未触碰 P00）

- Java 8 Forge 路径全量编译（含共享 NameTag + 测试）PASS：`/tmp/nocturne-r1-nametag/javac-forge.log`。
- `NameTagPresenterTest` 72 checks、`StealerTest` 72 checks、`SettingsTest`、`HudTest` 130 checks、`WorldFeaturesTest` 129 checks、`FrameLogTest` 全部 PASS：`/tmp/nocturne-r1-nametag/*.log`。
- `python3 -B probe/targets.py validate --all` → `valid: 103 target(s)`；`python3 -m unittest probe/targets_test.py` → 13 tests OK：`/tmp/nocturne-r1-nametag/targets-test.log`。
- 13 个 Fabric ready（1.14.4/1.15.2/1.16.5/1.18.1/1.19.2/1.19.4/1.20.6/1.21.1/1.21.2/1.21.6/1.21.11/26.3/26.4）临时缓存 build PASS：`/tmp/nocturne-r1-nametag/build/logs/`；仅 1.21.1/1.21.2 jar 含 `NameTag*` 类，其余 11 个不含。
- `bash -n probe/fabric/build.sh probe/fabric/run.sh probe/forge189/run.sh client.sh` PASS；`sha256sum -c plan/reports/P04/common.sha256` 17/17 OK：`/tmp/nocturne-r1-nametag/common-sha256.log`。

## 复现命令

```bash
python3 -B probe/targets.py validate --all
python3 -m unittest probe/targets_test.py
# Java 8 编译/测试见 /tmp/nocturne-r1-nametag/javac-forge.log 与测试日志
bash -n probe/fabric/build.sh probe/fabric/run.sh probe/forge189/run.sh client.sh
sha256sum -c plan/reports/P04/common.sha256
```

## 待真机

- Forge 1.8.9 与 Fabric 1.21.1（及复用 1.21.1 的 1.21.2）：names 开关、50/100/200 字号、可见/遮挡/自身/fixture、runtime/log、vanilla 名称取消、无同帧双画；真机 parity 后另行提交修复。
- 风险：Forge 产品 names 开启且 ESP/align 同时开启时，旧 drawEntities 与共享适配器各自计算一次 9 点 visibility（双绘制/双写已避免）；Fabric 1.21.2 随 1.21.1 实现族进入共享路径。
