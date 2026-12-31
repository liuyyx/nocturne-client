# 00.1 · 1.21.11 Fabric 基线（PASS）

- 环境：Linux，隔离 Niri 桌面；Minecraft 1.21.11、Fabric Loader 0.20.1、Java 21.0.13.1。
- 实际游戏 F3：NVIDIA GeForce RTX 5060 Laptop GPU、OpenGL 3.3.0、驱动 620.85.02；游戏视口 1248×743。`baseline-hitboxes.png` 可见这些信息及相机位置 (0.5, 4, 0.5)、朝南、视角 (0, 0)。GUI 缩放 2；`baseline-options.txt` 保留实际选项。
- 原版无自定义标记的碰撞体参考：`baseline-clean.png`、`baseline-hitboxes.png`。白线是原版实体碰撞框，不是模型轮廓。画面中两个可见盔甲架提供两个独立参照；中央墙后还有遮挡区域。
- `probe-anchor.png` 是安装探针后的画面，仅供对照，不作为无标记基线。
- `baseline-right-moved.png` 记录指令成功将 Right 移至 (4.5, 4, 8.5)；该截图仅证明一次位移，不证明连续横移或同帧性能。此前多次输入失败是输入末尾多出字符；粘贴后删除多余字符才成功。
- 重建：使用 `probe/fabric/run.sh`，缓存 `/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11`，以 `TEST_SAVE=/home/liuyyx/.cache/nocturne-fabric-p00/1.21.11/reference-p00-20261219` 复制存档至临时实例；不传 `PROBE_JAR` 可启动无探针基线。日志和选项分别见 `baseline.log`、`baseline-options.txt`。该存档来自旧版复制并升级，日志包含旧 Forge 属性反序列化警告。

## 重复启动与横移

第二次从同一存档复制到新的临时实例启动，未加载探针；[截图](../fabric-12111-r2/baseline-hitboxes.png) 显示相同相机坐标和朝向，以及两处原版碰撞框。对应日志与选项在同一目录。两次启动重现了静态参照。
 
第二个临时实例中，在 (0, 0, 0) 放置始终激活的重复命令方块，命令为 `execute as @e[name=Right] at @s run tp @s ~0.03 ~ ~`。原版反馈和碰撞框记录了 Right 的连续横移：见 [起始](../fabric-12111-r2/movement-start.png)、[运动中](../fabric-12111-r2/movement.png) 和 [停止](../fabric-12111-r2/movement-stop.png)。以 `setblock 0 0 0 air` 移除了命令方块；更改仅在临时存档副本。
 
随后在临时副本中使用四个重复命令方块实现有限区间往返：两个方块根据 `back` 标签分别执行 `tp @s ~0.03 ~ ~` 和 `tp @s ~-0.03 ~ ~`；另外两个分别在 x≥6 时添加标签、x≤2 时移除标签。三张截图记录了[正向](../fabric-12111-r2/oscillation-forward.png)、[反向](../fabric-12111-r2/oscillation-reverse.png)、[再次正向](../fabric-12111-r2/oscillation-forward-again.png)及原版碰撞框。测试后用 `fill 0 0 0 3 0 0 air` 移除四个命令方块。
 
00.1 的静态参照、重复启动及横移场景已建立。逐帧独立参照和连续运动采集属于后续 00.3 验收；这些截图不证明同帧测量通过。下一步执行 00.2 的隐藏、生命周期和外置进程中断验收。
