# R0 统一目标清单与装配解析证据（2026-12-27）

## 结果

- `probe/targets.json`：103 目标。Fabric 49 = 13 ready/product + 36 probe_only（6 个 Host-only P00：1.15/1.15.1/1.16/1.16.1/26.1/26.2；30 个 alias）；Forge 54 = 1.8.9 ready/product + 28 probe_only + 25 inventory_only；blocked 0。
- 13 个 Fabric ready/product：1.14.4/1.15.2/1.16.5/1.18.1/1.19.2/1.19.4/1.20.6/1.21.1/1.21.2/1.21.6/1.21.11/26.3/26.4；含 26.4 复用 26.3 Bindings、1.21.2 复用 1.21.1、1.14.4 `HudMixin.java`/`mixins.json`。
- `probe/targets.py` 子命令：`validate --all|<target>`、`resolve <target>`、`list`、`affected <path>`（共享源码/入口/绑定/版本数据，支持目录，排序输出）、`build-input <target>`。
- 断链修复：`1.21.3/1.21.4/1.21.5` 的 `adapter` 与 manifest `resolution` 均直接指向 `1.21.1`（不再经 `1.21.2` 多跳）。
- 启动前校验：`probe/fabric/run.sh`、`probe/forge189/run.sh`、`client.sh` 调用 `targets.py validate` 对应目标。
- 构建输入：`probe/fabric/build.sh` 从 `build-input` 读取源列表/entry/bindings/mixins/fabric-api/mapped/JDK/release，移除 `26.4`/`1.21.2`/旧 Overlay 硬编码分支；保留 `<cache_dir> [mapped]` 参数、`$cache/probe.jar`、`fabric.mod.json`、1.16.5 `mods/*`+模块、非 1.16.5 `fabric-api.jar` 提取、mapped 中间 jar。
- 约束：未启动游戏/GUI/桌面；未重写六模块；未搬目录；未触碰未跟踪 P00。R1 待做。

## 验证（2026-12-27）

- `python3 -B probe/targets.py validate --all` → `valid: 103 target(s)`，exit 0。
- `python3 -m unittest probe/targets_test.py` → 11 tests PASS（全清单/计数/1.21.3-5 直连/26.4 与 1.21.2 绑定复用/理由/缺文件/重复提供者/别名链拒绝/affected 集合/build-input ready 源存在）。
- 13 个 Fabric ready 全部临时缓存 clean build PASS（1.14.4/1.15.2/1.16.5/1.18.1/1.19.2/1.19.4/1.20.6/1.21.1/1.21.2/1.21.6/1.21.11/26.3/26.4），日志 `/tmp/nocturne-r0-build/logs/`；原缓存 `probe.jar` 未修改。
- `bash -n probe/fabric/build.sh probe/fabric/run.sh probe/forge189/run.sh client.sh` PASS。

## 复现命令

```bash
python3 -B probe/targets.py validate --all
python3 -B probe/targets.py validate fabric:1.21.3
python3 -B probe/targets.py resolve fabric:1.21.3
python3 -B probe/targets.py affected probe/host/WorldPresenter.java
python3 -B probe/targets.py build-input fabric:1.21.1
python3 -m unittest probe/targets_test.py
bash -n probe/fabric/build.sh probe/fabric/run.sh probe/forge189/run.sh client.sh
```

- 清单边界：Fabric 其余 36 个 probe_only 未逐一真机；Forge 除 1.8.9 仅盘点（probe_only/inventory_only）；P12.3/P15.2 仍非 PASS。
