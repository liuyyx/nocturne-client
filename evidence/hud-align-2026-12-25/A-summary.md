# A. World-align 诊断结果 (2026-12-25)

命令：`NOCTURNE_STATE=/tmp/nocturne-prod/state NOCTURNE_GAME_DIR=/tmp/nocturne-prod/game NOCTURNE_SOFTWARE_GL=1 NOCTURNE_WORLD_ALIGN=1 ./client.sh`
状态：进入已有世界（非新建），召唤猪/僵尸；完成第一人称快速转头 ~11s、F5 后视转头 ~10s、F5 前视转头 ~10s（最后再补一轮第一人称 ~11s）。
原始数据：`A-world-align.jsonl`（7546 行）；日志：`A-game.log`。

按最后连续 view 块统计（世界内、有目标，count 111-123）：

| view | 帧数 | max_box max | max_box P95 | max_box P50 | max_label max | max_label P95 | nulls 总数 | count 范围 | 帧 max_box>1 |
|---|---|---|---|---|---|---|---|---|---|
| 0 第一人称 | 328 | 2,403,595.7 px | 92,289.2 px | 1,120.2 px | 25,491.1 px | 6,759.7 px | 23,430 | 111-117 | 328/328 |
| 1 第三人称后视 | 446 | 7,729.1 px | 21.86 px | 0.113 px | 1,231.6 px | 2.784 px | 10,445 | 114-123 | 102/446 |
| 2 第三人称前视 | 305 | 980,336.2 px | 6,654.0 px | 0.018 px | 9,231.4 px | 882.3 px | 23,108 | 112-120 | 87/305 |

结论：**FAIL（>1px）**。
- 第一人称：全部 328 帧 max_box > 1px，中位误差 1120px，且随目标距离变化；与 `WorldOverlay.drawEntities` 传入 `ty - alignBaseY`（未减 eyeHeight 1.62）的固定 Y 偏移量级一致。疑似诊断矩阵输入基准错误（应传相对相机/眼睛的位移）。
- 第三人称后/前视：P50 分别 0.11/0.02px（多数帧通过），但仍有 102/446、87/305 帧出现大误差（P95 21.9/6654px，最大 7.7k/980k px），集中在近裁剪面/近距离实体；max 值受近平面 W 极小放大。
- nulls：每帧大量 null（view0 均值 71.4/帧、view1 23.4/帧、view2 75.8/帧），因世界内存在 110+ 个 living 实体且多数位于相机后方；count 分布稳定（view0 111-117、view1 114-123、view2 112-120）。
- 日志：无 `world-align disabled`、无 `world tick unavailable`/`world render unavailable`/`product trajectory read failed`、无异常栈（仅 OpenAL 无声卡环境报错）。
