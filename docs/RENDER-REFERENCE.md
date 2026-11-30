# 渲染参考审计

参考快照：

- EPS Plus：`/home/liuyyx/项目/eps-plus/common/src/main/java/com/github/epsilon/`
- NeoRaven 26.3：`/home/liuyyx/项目/NeoRaven26.3/common/src/main/java/xyz/daikirai/`

审计日期 2026-11-30。两个参考仓库都**没有世界渲染截图**（只有 GUI/模型纹理），因此本文只记录
源码可见的参数、几何和性能策略；不能替代 `docs/VERSION-MATRIX.md` 的真机验收。

## 1. 世界覆盖层

| 效果 | 参考行为/参数 | 当前实现 | 差异与限制 |
|---|---|---|---|
| ESP2D | AABB 八角投影；黑色外描边 + 类别色内描边；血条在左侧，宽度随屏幕高度缩放；血量含吸收值 | 真实 AABB + partial tick 插值；4px 最小框；Max Distance 128；同一血条公式 | 未逐版本截图；没有参考的 3D 角点/边近裁剪独立实现（复用 `projectBounds`） |
| NameTags | 玩家/组队/好友分段；远→近排序；透视缩放；生命值含吸收；可选击退标签 | 名字/好友/队伍合并标签；远→近排序；`Show Health` 含吸收；`Show Ping` 默认关闭 | 无头像/图标/模糊；ping 依赖 Tab `PlayerInfo` 映射；未真机截图 |
| Tracers | 从玩家眼睛到目标眼睛的线；可隐藏隐身；线宽/颜色/Rainbow；关闭 view bobbing | 屏幕中心到目标眼睛；partial tick 插值；Range 256；隐身/好友/彩虹选项 | 起点固定屏幕中心，未读取真实投影眼睛点；不关闭原版 view bobbing |
| Item ESP | 铁/金/钻石/绿宝石；按同位置堆叠计数；距离缩放盒体 | 精确 id 后缀匹配；tick 快照；数量变化才重建文本；盒体+数量 | 未合并同位置多实体计数；未绘制参考的实体盒填充 |
| Block ESP | 容器方块实体扫描；分类颜色；低透明填充+十二边描边；扫描缓存 | 1s 扫描、50ms 方块实体缓存、4096 上限；填充/描边 | 只覆盖方块实体；命令方块/屏障等无方块实体目标不提供 |
| Storage ESP | 箱子/熔炉/漏斗等容器，按类别着色 | 独立模块；箱子/末影箱/潜影盒/桶/熔炉/漏斗/投掷器/发射器/酿造台/刷怪笼/信标；1s 扫描 | 整格盒体，不贴合漏斗等非整格形状 |
| Search | 按规则文本查找方块，时间分片扫描 | 1ms/tick 扫描；comma/space/semicolon 规则；4096 结果；世界/规则/范围/中心变化清空 | 只扫描已加载世界；没有参考的“搜索点建面”优化 |
| Chams | 实体模型双 pass 剪影，深度/颜色/纹理状态恢复；版本专用钩子 | entity-first render 或 26.x extract→submit 关联；真实几何+深度恢复 | 1.21.5–1.21.8 仅验证描述符推导，未真机截图；无模型替换 |
| Crystal Chams | 水晶脚部基准、旋转/浮动/缩放、剪影/盒体 | 真实水晶实体几何基准、盒体/剪影、颜色/消失清理 | 未做逐版本截图 |
| Pop Chams | 图腾弹出复制体、姿态/淡出 | 真实死亡/图腾事件快照；单调时钟；秒级位移/缩放 | 无玩家模型复制体，只有快照几何 |
| Trajectories | 投掷物初速/阻力/重力、蓄力、方块/实体碰撞、落点 | 模拟器覆盖多投掷物；partial tick；落点/轨迹生命周期 | 未逐版本真机验收 |
| Particles / HitParticles | 环境粒子、命中粒子、数量/速度/淡出 | 固定数组上限、真实命中上升沿、屏幕淡出、世界切换清理 | 视觉密度未与参考截图对照 |
| MasEffects / KillEffect / TntTimer | 命中箱、击杀效果、TNT 引信 | 单调时钟、真实死亡/引信、距离/透明度/脉冲 | 无逐版本截图 |
| Filter | Shader 模式 alpha 混合；LightMap 模式清空光照图为纯色 | Shader 全屏色调；26.1+ LightMap 清空光照纹理并取消原渲染 | 旧版 LightMap 回退屏幕色调并记录降级 |
| AntiAlias | FXAA shader | 4× 降采样 + 线性放大近似 | **不是 FXAA**，无深度边缘检测 |
| MotionBlur | 历史帧混合 | 4× 降采样历史混合；Strength/Samples；首帧建历史、零强度停用 | CPU 回读/降采样，成本高于 GPU 后处理 |
| CustomSky | 天空阶段着色器 | 26.1+ 替换 skyColor/日出日落色；Cine 脉冲、Euabe 交替、Local 背景 | 无自定义天空几何/纹理；旧版顶部色带降级 |
| Shaders | 实体/箱子轮廓与发光 shader | 世界空间盒体/剪影/雪/烟雾/渐变近似 | **没有 shader 编译/链接/uniform 路径**，是几何近似 |

## 2. 颜色、深度与生命周期

- 类别颜色遵循“玩家/好友/怪物/动物/环境/其他”分离；好友优先于队伍色。
- 深度：2D 覆盖层由 `GuiOverlay.beginFrame` 统一关深度；3D/实体钩子（Chams、Glider 等）
  必须快照并恢复深度/纹理/颜色状态，异常时保留原版渲染。
- 透明度：整帧效果只在 `reliableAlphaBlend()` 为 true 的后端启用；固定管线 fail-closed。
- 时间：动画、超时、扫描节流一律 `System.nanoTime()`；墙钟只用于人类日志。
- 世界切换：所有快照/缓存清空；跨线程队列（LogoutSpots/PlayerInfo）只在游戏线程消费。
- 关闭/panic：模块 `onStop` 清空集合；`panic` 后 FrameDispatcher 不再驱动，模块状态不得复活。

## 3. 性能策略

- 实体遍历走 `RenderSupport.forEachEntity` + `GameBridge.type()` 缓存，禁止每实体候选
  `Class.forName` 循环。
- 方块实体走 `BlockEntityScan` 50ms 共享缓存；BlockESP/StorageESP 再按 1s 扫描。
- Xray/Search 使用可暂停体素游标，按 1–4ms/tick 时间片推进，移动/换世界作废旧扫描。
- 世界覆盖层绘制期不创建 `List`/`Map`/格式化字符串；文本只在数值变化时重建。
- `WorldProjection` 复用 `ScreenPoint` 与包围盒数组；AABB 投影包含近平面裁剪。
- 帧后处理复用 ARGB 缓冲与纹理句柄；上下文代数变化时丢弃旧句柄，关闭后释放。
- 参考实测（EPS/NeoRaven 文档）：覆盖层约占 8.3ms 帧预算的 11–25%；容器约 5µs/个。
  本仓库未在相同场景重复微基准，不能引用为自身数据。

## 4. 未覆盖/需真机

- 参考仓库没有世界渲染截图，无法做逐像素颜色/线宽对照。
- 26.1–26.3 的 Projection/Lightmap/Sky 钩子、1.21.5–1.21.8 Chams 入口、Fabric 26.x
  Mixin 均只通过编译/字节码/映射校验。
- 3D 玩家预览、Linux attach、macOS 无运行环境。
- AntiAlias 与 Shaders 是明确的几何/CPU 近似，不宣称达到参考 shader 的视觉质量。
