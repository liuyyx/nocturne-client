# P04 · 新增字号设置、旧版导入与回归

范围:Linux Niri 隔离桌面、离线单人样例、1.16.5 宿主实测。P00–P03 结果保持不变。

## 契约边界

- 新增设置 `nameScale`:视觉,类型整数百分比,范围 `50..200`,默认 `100`;仅单人世界生效,文本绘制能力。翻译键建议 `nocturne.module.nameScale`(UI 文本当前为英文 `Name size (%)`)。
- 协议字段未变:`1 <session> <settingID> <revision> <value>`。值为按设置类型解释的单个 token(`names`: `true|false`;`nameScale`: 无符号十进制 `50..200`)。所有权、修订规则、`ack` 第二行状态、帧消费时机、断连语义与 P02 相同。
- 配置格式向后兼容:`1 names true` 旧单行仍可读;写出规范形式为 `1\nnames <bool>\nnameScale <percent>\n`,版本仍为 `1`。未知 ID、重复 ID、越界值、缺少值和未来版本一律拒绝并保持只读。
- P02 冻结清单中仅两项实现文件变化:`probe/forge189/Settings.java`(设置注册表与数值类型、按 ID 的意图合并)和 `probe/panel/src/main.rs`(配置解析、字号控件、顺序发送与回执刷新)。`Markers.java`、`FrameLog.java`、`ReferenceProjection.java`、`probe/config/*`、`intent-cases.tsv`、`Cargo.toml/lock`、`score_frame_log.py` 与 `contract.md` 摘要不变;其余改动只涉及四个版本宿主与版本目录。新基线摘要见 [`common.sha256`](common.sha256),与 P02 的差异仅上述两项。
- `Markers` 未改:宿主在 `fontHeight()` 与 `centered()` 中按已应用百分比缩放字形和行高;实际字号 `round(baseHeight * percent / 100)`。

## 04.1 交接复跑

隔离缓存从已校验源重建到新目录:`python3 probe/fabric/1.16.5/prepare.py <新目录> /tmp/tmp.48DnMePjKK/fabric/1.16.5` → `1.16.5 2657 verified`。`probe/fabric/1.16.5/run.sh` 增加 `PROBE_QUICKPLAY` 预留与 `LC_ALL=C.UTF-8`;1.16.5 不识别 quickplay,仍按文档手动入世、窗口 1920×1105、F8 归位。

- 正确样例 + 两个反例([round1](04.1/round1/)):1182 可见 / 1003 运动可见,整体 P95 1.304px,最大 1.384px;`previous-camera` 与 `offset-8` 均拒绝;实测左右 68/70 次 80°–100° 转向。
- 恢复样例([round2](04.1/round2/)):另一干净进程同样流程,1227 可见 / 1038 运动可见,P95 1.335px,最大 1.406px,反例拒绝,左右 61/69 次。一次第二轮尝试因前置进程已被空闲桌面回收而未过预检,未计分、未留目录。空配置目录下两次运行均无 `settings`、`request` 或 `ack` 残留。

## 04.2 字号设置全流程

实现:`probe/forge189/Settings.java`、`probe/panel/src/main.rs`、四宿主 `centered`/`fontHeight`。面板顺序发送请求(前一个回执落定再发下一个),并持续按当前请求刷新回执。

### 界面、配置与重启

| 路径 | 值 | 落盘 `settings` | 请求 / 回执(首行匹配,第二行为已应用标记) | 实际字号证据 |
|---|---|---|---|---|
| 界面减号 10 次 | 50 | `min.settings` | `min.request` / `min.ack` | `host-session1.log`:`nameScale 50 fontHeight 5`;`game-min-50.png` |
| 界面加号 30 次 | 200 | `max.settings` | `max.request` / `max.ack` | `nameScale 200 fontHeight 18`;`game-max-200.png` |
| 界面减号 15 次 | 125 | `mid.settings` | `mid.request` / `mid.ack` | `nameScale 125 fontHeight 11`;`game-mid-125.png` |
| 编辑配置文件重启面板 | 50 / 200 / 125 | `cfg-*.request` | `cfg-min/max/mid.{request,ack}` | `host-session1.log` 中对应行;`cfg-*.png` |
| 冷重启游戏 + 重启面板 | 125 | `restart.settings` | `restart.{request,ack}` | `host-session2.log` 首行 `nameScale 125 fontHeight 11`;`restart.png` |

界面截图:`ui-min-50.png`、`ui-max-200.png`、`ui-mid-125.png`。1.16.5 基础行高 9px,百分比 50/125/200 → 5/11/18px。面板点击/配置写入后配置与参数一致;面板新会话使用新 UUID、修订从 1 起。

### 非法输入

配置设为负值 `-10`、未知 ID `accent 150`、缺值 `nameScale` 和空文件分别启动面板:面板明示错误(`Invalid nameScale value: -10` / `Unknown setting ID: accent` / `Missing value for nameScale` / `Empty configuration; read only`),禁用控件,不写回原文件;游戏保持最后合法值 `nameScale 125`([`invalid/`](04.2/invalid/),每个 `*.settings` 字节保持非法输入原样)。协议解析层同样拒绝负值、超界、未知 ID、空值;见 `intent-cases-scale.tsv` 与 `SettingsTest`。

### 断连修改只应用一次

关闭面板后在配置中把 125 改为 175,再启动面板(新会话):`recover.request` 为修订 2 值 175,`recover.ack` 匹配;`host-session2.log` 中 `nameScale 175 fontHeight 16` 仅出现 1 次,截图 `recover.png`。

## 04.3 旧版 v1 迁移样本

对照表:[`probe/migration/mapping.md`](../../../probe/migration/mapping.md)。脱敏样本 `probe/migration/legacy-v1.json`(深拷自无个人信息样例,`NameTags` 含 `enabled=true`、`bind=82`、`values.scale=1.5`、`showOwn=false`、未知 `rainbow=true`,另有其他模块与根字段)。

- 预览([`preview.txt`](04.3/preview.txt)):输出 `names: false -> true`、`nameScale: 125 -> 150`;`bind=82` 与 `showOwn=false` 明确列为未迁移;`profile`、`TargetHud`、`rainbow` 列为未识别。文件哈希不变。
- 应用([`apply.txt`](04.3/apply.txt)):写规范配置 `1 / names true / nameScale 150`,无重复项;样本哈希保持 `2c97b7…`。
- 重复导入([`repeat.txt`](04.3/repeat.txt)):`no changes`,配置哈希保持 `f71fd4…`。
- 未来版本只读([`future.log`](04.3/future.log)):目标配置版本 `2` 被拒绝(`Unsupported target configuration version: 2`),前后哈希同为 `85b174…`;Java `HistoryGuardsTest` 未来配置项与面板 `config_tests` 版本 2 项均通过。
- 单测:6 项通过(`probe/migration/test_import_v1.py`),覆盖预览不写、创建、幂等、旧样本不变、未来版本/非法旧版/越界/钳制/非法目标拒绝。

## 回归(渲染与配置变更后)

P00 全部四宿主改动 `centered`/`fontHeight` 后重跑完整 90° 场景(先预热指针、F8 归位、1920×1105 窗口;1.16.5/1.21.11/26.3 逻辑视口 960×540,1.8.9 为 1920×1080):

| 版本 | 可见 / 运动可见 | P95 / 最大(换算 1080p) | 实测转向 左/右 | 两反例 | 证据 |
|---|---|---|---|---|---|
| 1.8.9 Forge | 1230 / 972 | 0.668 / 0.700px | 61 / 65 | 拒绝 | [regress/189](regress/189/) |
| 1.21.11 Fabric | 1298 / 1075 | 1.301 / 1.406px | 63 / 71 | 拒绝 | [regress/12111](regress/12111/) |
| 26.3 Fabric | 1340 / 1106 | 1.335 / 1.410px | 71 / 75 | 拒绝 | [regress/263](regress/263/) |
| 1.16.5 Fabric | 1353 / 1117 | 1.299 / 1.404px | 64 / 70 | 拒绝 | [regress/1165](regress/1165/) |

26.3 回归说明:首轮夹具是旧 26.3 存档,其石柱被此前测试点击破坏导致隐藏目标可见,未计分;改用 1.21.11 夹具经游戏升级后含完整遮挡柱,重跑通过。1.16.5 夹具沿用 1.16.5 存档。所有不计分轮次保留在 `regress/263` 历史之外或未纳入当前目录。

面板新协议回归(Forge 真机):关闭名字后仅剩框、再开启后名字与框同时出现;`panel-names-toggle.{settings,request,ack,png}` 记录修订 3 往返与游戏截图(窗口裁剪导致画面左上偏置,不影响判读)。

## 自动检查(最后一次修改后)

`java -ea`:`HistoryGuardsTest`(14 项)、`MarkersTest`、`ReferenceProjectionTest`(5 项)、`SettingsTest`(共享命名意图、50 次开关、字号样本、重复/倒退、重启)全通过;`cargo fmt --check` + `cargo test` 5 项通过;`python3 -B -m unittest discover -s probe`(逐帧评分与图像评分 6 项)与 `probe/migration` 6 项通过。证据原始输出见 [`tests.log`](tests.log)。

## 结论与下一步

- 04.1、04.2、04.3 PASS;新增设置范例说明在本报告与 `mapping.md`,三组实测:字号界面/配置/重启、非法输入、断连只应用一次;旧版样本预览/应用/重复导入。
- 公共契约理解为字段/所有权/生命周期不变;扩展设置注册表属于 02.1 允许的模块/控件扩展。若评审要求连注册表也冻结,则应把 `Settings.java` 与 `main.rs` 的新增项作为 P02 修订并重新封存。
- 下一步:P05 优先;P10、P11 同时具备条件。其余 62 张历史表仍未验。
