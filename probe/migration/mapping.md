# 旧版 v1 → 新配置字段对照

脱敏样本:[`legacy-v1.json`](legacy-v1.json)。工具:[`import_v1.py`](import_v1.py)。
目标配置字节格式与面板一致:`1\nnames <bool>\nnameScale <percent>\n`。
工具永不写入旧样本;预览不写任何文件;重复导入报告 `no changes` 且文件字节不变。

| 旧键 | 目标 ID | 旧单位 | 转换 | 结果 |
|---|---|---|---|---|
| `version` | 配置版本 | 整数 `1` | 非 `1` 拒绝 | 已识别 |
| `modules.NameTags.enabled` | `names` | 布尔 | 原样 | 已迁移 |
| `modules.NameTags.values.scale` | `nameScale` | 倍率(1.0 = 100%) | `round(x*100)`,结果限制在 50..200 | 已迁移,单位换算 |
| `modules.NameTags.bind` | 无 | GLFW 键码(`82` = R) | 无(本阶段设置表无按键绑定) | 未迁移,报告 |
| `modules.NameTags.values.showOwn` | 无 | 布尔 | 无 | 未迁移,报告 |
| `modules.NameTags.values.*` 其余键 | 无 | 任意 | 无 | 未识别,报告 |
| `modules.<其他模块>` | 无 | - | 无 | 未识别,报告 |
| 根级其他字段(如 `profile`) | 无 | - | 无 | 未识别,报告 |

非法数据明示且不写目标:旧版版本不是 `1`、缺 `modules.NameTags`、`enabled` 非布尔、`scale` 非有限数或超出旧版范围 0.25..2.0、目标配置版本不是 `1`、目标含重复 ID/未知 ID/越界值。`scale` 在旧版合法范围但换算后低于 50%(例如 0.25 → 25%)时钳到 50%,并在输出中记录换算与钳制。
