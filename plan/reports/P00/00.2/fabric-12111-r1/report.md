# 00.2 · 1.21.11 Fabric 初步观察（ACTIVE）

在复制的离线存档中使用探针启动游戏。`visible.png` 显示 Right 和 Left 的标签及细框；将 Right 传送到墙后后，`occluded.png` 不再显示它的标记；将玩家转向 180° 后，`behind.png` 未见标记；退出世界后 `menu.png` 未见标记。

`frames.jsonl` 为探针自身记录，不是独立真值。共 3197 行；其中 Right 的 visible 且 measured 非空 1020 条、不可见且 measured 为空 2176 条；所有不可见目标 measured 非空共 0 条。原始运行日志和探针哈希分别见 `client.log` 和 `probe.sha256`。

这些截图不能证明遮挡、背向或退出世界的首个有效隐藏帧没有残影；探针自身的可见性字段也不能独立证明遮挡。外置设置进程暂停 5 秒、关闭窗口后的移动跟随、名字开关和世界切换尚未验证。00.2 保持 ACTIVE。
