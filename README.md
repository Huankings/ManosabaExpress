# Wathe 源码说明文档

Wathe 是一个基于 **Minecraft 1.21.1 + Fabric** 的列车狼人杀 / 社交推理玩法 Mod。本项目在原 Wathe 的基础上做了较多自改，重点方向是：

- 让服务器能围绕“杀手、平民、义警、中立”等阵营组织一局对局；
- 支持地图投票、多维度地图、地图变量、地图增强配置和地图重置；
- 提供心情 / 任务 / 商店 / 金币 / 毒药 / 尸体 / 回放 / 本能透视等核心系统；
- 把职业扩展常用的 mixin 注入点整理成公开 API，方便 NoellesRoles、KinsWathe 等扩展职业 Mod 接入，也支持 StarryExpress 指南书读取和展示职业资料；
- 通过 HarpyModLoader 这类加载层，把本体职业位替换为扩展职业池，实现更复杂的职业局。

如果把整个玩法看成一台列车桌游引擎，那么 Wathe 本体负责“开局、分配、胜负、基础资源和 UI”，扩展 Mod 负责“新职业、新技能、新结算规则和新商品”。

## 运行环境

| 项目 | 当前配置 |
| --- | --- |
| Minecraft | `1.21.1` |
| Fabric Loader | `0.16.10` |
| Java | `21+` |
| Mod 版本 | `1.3.4-1.21.1` |
| Gradle 插件 | Fabric Loom |
| 主要依赖 | Fabric API、Cardinal Components API、MidnightLib、Ratatouille、DataSync、Simple Voice Chat API |

常用开发命令：

```powershell
.\gradlew build
.\gradlew runClient
.\gradlew runServer
```

源码入口由 `src/main/resources/fabric.mod.json` 定义：

| EntryPoint | 类 | 作用 |
| --- | --- | --- |
| `main` | `dev.doctor4t.wathe.Wathe` | 服务端 / 通用初始化入口 |
| `client` | `dev.doctor4t.wathe.client.WatheClient` | 客户端渲染、HUD、按键、音效、模型入口 |
| `fabric-datagen` | `dev.doctor4t.wathe.datagen.WatheDatagen` | 数据生成入口 |
| `cardinal-components` | `dev.doctor4t.wathe.cca.WatheComponents` | CCA 组件注册入口 |
| `voicechat` | `dev.doctor4t.wathe.compat.TrainVoicePlugin` | Simple Voice Chat 兼容入口 |

## 目录导览

| 路径 | 说明 |
| --- | --- |
| `src/main/java/dev/doctor4t/wathe/Wathe.java` | Mod 总初始化：注册物品、方块、命令、网络包、数据包重载、回放格式器、任务点系统等 |
| `src/main/java/dev/doctor4t/wathe/api` | 给本体和扩展 Mod 使用的公开 API：职业、阵营、游戏模式、商店、经济、胜利、任务完成、本能、HUD 等 |
| `src/main/java/dev/doctor4t/wathe/api/sync` | 玩家私有 CCA 的选择性观察者同步：按组件和职业窄范围开放，不恢复全员广播 |
| `src/main/java/dev/doctor4t/wathe/game/instinct/InstinctMoodSyncHandler.java` | 原生本能的目标心情同步规则：杀手能力玩家与旁观/创造视角按目标真实心情显示颜色 |
| `README_PLAYER_COMPONENT_SYNC_API.md` | 目标毒药透视、观察者规则、转职补发和撤销权限清理的完整说明 |
| `src/main/java/dev/doctor4t/wathe/api/stamina` | 玩家体力公开 API：清空、回满、增减体力、调整体力上限、解析心情惩罚档位 |
| `src/main/java/dev/doctor4t/wathe/api/mood` | 按玩家动态转换有效心情类型，统一服务端任务机制与客户端表现 |
| `src/main/java/dev/doctor4t/wathe/api/round` | 服务端结算阵营迁移，普通阵营个人胜负与栏目一致 |
| `src/main/java/dev/doctor4t/wathe/api/movement` | 玩家移动速度公开 API：叠加、倍率、覆盖和优先级修正 |
| `src/main/java/dev/doctor4t/wathe/api/client/inventory` | 背包按钮公开 API：扩展按钮注册、三类背包 screen type、动态分组、分页和头像辅助 |
| [`src/main/java/dev/doctor4t/wathe/api/client/mood`](src/main/java/dev/doctor4t/wathe/api/client/mood) | [心情 HUD](#心情-hud) 样式及逐帧绘制接口，另含低心情幻觉手持物与手臂姿势 API |
| `src/main/java/dev/doctor4t/wathe/api/client/hud` | 通用屏幕 HUD 叠加 API：右下角职业状态、全屏遮罩、狙击镜等自由绘制入口 |
| `src/main/java/dev/doctor4t/wathe/api/client/tooltip` | 物品多行描述、准确冷却读秒和动态附加文本 API |
| `src/main/java/dev/doctor4t/wathe/api/psycho` | 疯魔 profile、专属冷却图标元数据，以及统一枚举/清理已注册疯魔图标冷却的公开 API |
| `src/main/java/dev/doctor4t/wathe/cca` | Cardinal Components 状态组件：世界状态、玩家状态、计分板全局状态 |
| `src/main/java/dev/doctor4t/wathe/cca/PlayerStaminaComponent.java` | 玩家体力、额外上限修正、本局初始化标记 |
| `src/main/java/dev/doctor4t/wathe/game` | 对局生命周期、游戏模式、地图效果、地图重置任务 |
| `src/main/java/dev/doctor4t/wathe/command` | 管理员和玩家指令：心情、体力、碰撞、地图和调试开关 |
| `src/main/java/dev/doctor4t/wathe/client` | 客户端 HUD、界面、渲染、模型、按键逻辑 |
| [`client/gui/menu`](src/main/java/dev/doctor4t/wathe/client/gui/menu) 与 [`mixin/client/menu`](src/main/java/dev/doctor4t/wathe/mixin/client/menu) | 游戏菜单主题、过渡、列表与原生界面接入 |
| `src/main/java/dev/doctor4t/wathe/config/datapack` | 地图投票和地图增强 JSON 读取 |
| `src/main/java/dev/doctor4t/wathe/item` | 匕首、枪、毒药、鸡尾酒、钥匙、手雷等物品逻辑 |
| `src/main/java/dev/doctor4t/wathe/block` | 列车方块、门、床、座椅、托盘、灯、玻璃等方块逻辑 |
| `src/main/java/dev/doctor4t/wathe/entity` | 尸体、手雷、爆竹、纸条、座位等实体 |
| `src/main/java/dev/doctor4t/wathe/record` | 对局事件记录和回放文本生成 |
| `src/main/java/dev/doctor4t/wathe/task` | 任务点扫描、同步和客户端透视数据 |
| `src/main/resources/assets/wathe` | 材质、模型、语言文件、音效、粒子 |
| `map_datapack_template` | 地图投票数据包模板 |
| `README_SHOP_CURRENCY_API.md` | 商店多货币系统专项教程 |
| `README_PLAYER_BODY_HUD_API.md` | 尸体死因/身份/阵营/凶手快照与动态准心 HUD API |
| `README_ITEM_TOOLTIP_API.md` | 物品描述与动态冷却 tooltip 接入教程 |
| `README_DOOR_API.md` | 单门/双门的门组事务、撬开、锁门和修复 API |
| `README_PSYCHO_MODE_API.md` | 疯魔 profile、暂停恢复、专属图标冷却与跨扩展统一清理教程 |

## 启动初始化流程

排查客户端启动速度时，先查 [隔离测试实例与复跑入口](README_BOOT_TEST_INSTANCES.md) 和 [启动优化、实测与回退](README_BOOT_OPTIMIZATION.md)。12 月 29 日的 A、B 两版使用相同的 Manosaba Express V2.1.2 界面。A 保留验收时的 Wathe 和 Fabric Loader 0.17.2，B 使用本轮 Wathe 和 Loader 0.18.4。平时开发仍用「Wathe-本地联调」。

客户端在原版初始化期间并行执行 DataSync 的一次连通性检查，保留真实结果和原来的离线处理。家具使用单次烘焙内的面复用和选中轮廓候选索引。版本判断和单项回退开关见 [TmmMixinPlugin](src/main/java/dev/doctor4t/wathe/mixin/TmmMixinPlugin.java)。没有修改开局判定、支持者资格、登录协议、材质分辨率或进服转场。

`Wathe.onInitialize()` 是服务端和通用逻辑的总入口，主要做这些事：

1. 初始化 `GameConstants`，载入对局时长、任务、商店、冷却、金钱等常量。
2. 注册 `data/wathe/maps/*.json` 的数据包重载器，供地图投票和地图增强系统使用。
3. 初始化物品、方块、实体、粒子、声音、方块实体、DataComponent。
4. 注册自定义命令参数：时间、游戏模式、地图效果。
5. 注册所有 `/wathe:*` 管理员指令和 `/instinct key` 玩家指令。
6. 注册 C2S / S2C 网络包，例如开枪、刺杀、商店购买、任务完成、地图投票、手雷模式同步。
7. 注册方块交互黑名单，让地图数据包能禁止玩家右键某些装饰方块。
8. 注册床效果、回放格式器和对局事件钩子。
9. 监听玩家加入 / 离开，用于 supporter 检查、地图投票状态同步、晚加入玩家传送、回放记录。
10. 初始化任务点扫描 / 同步系统和调度器。

本项目有一处重要自改：`Wathe.executeSupporterCommand(...)` 已经取消 supporter 二次校验，只保留 Brigadier 指令本身的 OP 权限判断。也就是说，本地调试和服务器管理员可以正常执行原本需要 supporter entitlement 的测试指令。

## 游戏菜单界面

Manosaba Express 菜单由 `WatheClient#onInitializeClient` 调用 `MenuTheme.register()` 注册。`MenuTheme.Kind.of` 决定接入主题的屏幕，`MenuLifecycleMixin.WorldReveal` 在 `GameRenderer#render` 中采样单调时钟，每帧更新位姿。按钮回调、输入框、列表选择、存档和联网仍由 Minecraft 或对应模组处理。客户端注入点登记在 [wathe.mixins.json](src/main/resources/wathe.mixins.json) 的 `client` 列表。

当前前台对应 [Manosaba Express V2.2.1「月蚀与归途」](<D:/ai工作需求/mc游戏界面设计网页化/Manosaba-Express-V2.2/index.html>)。首启中文标题与主菜单英文双行字标采用已确认的艺术字。菜单标签、卷宗文字和运行时状态由当前 `TextRenderer` 测宽与绘制，支持 Modern UI 和原版字体。网页中的模拟服务器、车厢、审片工具和时间轴仅供设计预览。

**选项 → 辅助功能设置 → 完整播放进出场动画**，也可从主菜单下方的人形图标进入，滚到末尾即可找到。**默认开启**。界面用实际画出的帧补完剩余动作，再露出世界或名册。手动关闭后保留选择。世界已就绪时可按空格跳过。加载、联网、存盘和游戏计时照常运行。

| 页面或问题 | 定位入口 |
| --- | --- |
| 首启与等待确认 | [MenuOverlayMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuOverlayMixin.java) 读取原版进度，[ExpressMoon](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressMoon.java) 绘制月环、十三星位、进度读数与引路蝶。[ExpressScene](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressScene.java) 接续艺术字和天平。左键、Enter 或小键盘 Enter 解封一次，空格不进入。普通资源重载与局内传送沿用 [MenuGalaxyParticles](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuGalaxyParticles.java)。 |
| 首启、标题与名册往返 | [ExpressMotion](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressMotion.java) 从确认开始约 842 毫秒展开，在标题和名册间按点击时刻起步。星盘进场 680 毫秒、返回 568 毫秒，两程各在前 25% 的有效时间移动约 60.5%。快速反向接续当前速度和位置。减少动态只在固定构图间淡化。 |
| 星轨与蝴蝶 | [ExpressRailway](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressRailway.java) 用弧长定位前后轮架，[ExpressTrain](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressTrain.java) 投影锅炉、车顶、车钩和连杆。双弧每圈 21.8 秒。前景蝶按照整列车经过的时段绕行，提前约 3.6 秒偏航，尾车离开后约 4.5 秒飞回。关节与振翅相位见 [ExpressWings](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressWings.java)。 |
| 主界面按钮排布和返回动效 | [MenuTitleLayout](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuTitleLayout.java) 移除 `menu.online`（Minecraft Realms），同步调整视觉和 Tab 顺序为多人游戏在前、单人游戏在后，模组及底部工具按剩余行补位。[MenuTheme](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuTheme.java) 的 `screenChanging`、`Page.layout` 与 `audioPanelPose` 管理从子页返回时的位姿。菜单外观和全屏入口从上方进场，音乐面板、滑块、静音键和 `title.credits` 从下方进场，共用约 380 ms 的减速曲线。现有模组按钮、语言、辅助功能、静音和版权链接保持原生回调。 |
| 暂停菜单、选项、按钮悬停和滑块 | [MenuTheme](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuTheme.java) 的 `Page.layout` 驱动 Esc 标题和按钮的四角进退场。选项从父页打开时四角进场，`MenuLifecycleMixin.Options` 在返回父页时触发退场，子页往返沿用即时切换。[MenuButtonsMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuButtonsMixin.java) 接入真实渲染和命中，`MenuFonts.buttonLabel` 按字形块改变间距，`MenuSliderStyle` 统一滑轨和滑块。 |
| 创建世界、难度锁、局域网、统计信息和进度 | [MenuWorldScreensMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuWorldScreensMixin.java) 与 [MenuWorldUi](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuWorldUi.java) 处理专用控件和进度窗体。[MenuWorldTabs](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuWorldTabs.java) 驱动「游戏 / 世界 / 更多」从屏幕外横向错峰切换。同排控件保持间距，原版 `TabManager` 保存输入与选项状态。主题同样覆盖游戏规则、实验性内容、数据包、世界自定义和预设子页。 |
| 生成前准备、读取存档、保存退出和确认框 | [MenuScreenMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuScreenMixin.java) 与 `MenuTheme.isWorldPreparation` 接管指定的 `MessageScreen`，强制绘制的第一帧即显示完整状态。[MenuConfirmationMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuConfirmationMixin.java) 处理删除服务器、删除世界、锁定难度及数据包验证失败的确认页。 |
| 服务器名册与存档卷宗 | [ExpressArchive](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressArchive.java) 按原生列表布置操作栏、搜索框、切角卡片、选中蝶印和金线。[MenuListMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuListMixin.java) 统一绘制与点击位置。[MenuListIconMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuListIconMixin.java) 保留服务器图标、原生排序、带格式的 MOTD、在线人数与 No Chat Reports。缺省图标使用火漆印，短描述旁补真实延迟。存档副标题根据空间切换单栏或双栏。 |
| 资源包列表 | [MenuPackColumnsMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuPackColumnsMixin.java) 适配资源包窄窗口双栏。[MenuPackMotion](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuPackMotion.java) 按资源包 ID 配对，处理两栏启用、移除和快速回切。 |
| 归档和退庭 | [ExpressReturn](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressReturn.java) 区分暂停页预览、实际退出和目标页恢复。[ExpressReturnArt](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressReturnArt.java) 独立投影封面和内页，合册后由火漆飞向真实选中行。单人用夜紫，联机用酒红。 |
| 传唤、质证、蝶群揭幕 | [ExpressJourney](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressJourney.java) 连接实际加载屏幕。[ExpressDossier](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressDossier.java) 绘制卷宗和红线，[ExpressCourt](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressCourt.java) 按序点亮十三席，[ExpressTrialArt](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressTrialArt.java) 计算主蝶轨迹和斜向揭幕。联网时的烛火计数仅描述画面，单人建图显示原版百分比。 |
| 连接、进入或退出世界、资源包重载失败 | [MenuLifecycleMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuLifecycleMixin.java) 和 [MenuNavigation](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuNavigation.java) 管理加载画面和原列表的选择、搜索、滚动与焦点恢复。[MenuPackReloadMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuPackReloadMixin.java) 在手动应用资源包失败时恢复上次可用的资源包顺序，回退成功后重开资源包列表。 |

### 菜单配置与资源

- 主界面和原版选项中的「菜单外观」打开 [MenuOptionsScreen](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuOptionsScreen.java)。[MenuPreferences](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuPreferences.java) 将菜单性能、减少动态、音乐音量和上次非零音量存到实例的 `config/wathe-menu.json`。默认性能档为「标准」，减少动态关闭，音乐音量为 45%。「低配」降低菜单粒子、蝴蝶等二维效果开销，「减少动态」控制飞行和持续动画。
- [MenuAudio](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuAudio.java) 使用 `wathe:menu.theme` 循环播放主界面一侧的音乐。替换曲目时可在资源包中覆盖 `assets/wathe/sounds/menu/theme.ogg`，或更新源码中的 [theme.ogg](src/main/resources/assets/wathe/sounds/menu/theme.ogg)。流式条目在 [sounds.json](src/main/resources/assets/wathe/sounds.json) 的 `menu.theme`，实际音量由菜单滑块和原版主音量共同决定。
- [MenuCanvas](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuCanvas.java) 注册 `menu_surface` 和 `menu_sprite` 着色器。圆角、边线和贴图绘制分别从 [shaders/core](src/main/resources/assets/wathe/shaders/core) 和 [textures/gui/menu](src/main/resources/assets/wathe/textures/gui/menu) 定位。菜单翻译使用 `wathe.menu.*`。中文在 [zh_cn.json](src/main/resources/assets/wathe/lang/zh_cn.json)，英文维护 [WatheLangGen](src/main/java/dev/doctor4t/wathe/datagen/WatheLangGen.java) 与 [生成的 en_us.json](src/main/generated/assets/wathe/lang/en_us.json)。

- [辅助功能设置](src/main/java/dev/doctor4t/wathe/mixin/client/ui/AccessibilityOptionsScreenMixin.java) 使用原版列表、按钮与读屏，`completeTransitions` 写入同一个 `config/wathe-menu.json`。新实例或旧文件缺少该字段时按 `true` 读取，已保存的 `false` 继续生效。菜单外观中的「减少动态」优先，保留开关选择。
- [13 种短拟音](src/main/resources/assets/wathe/sounds/menu/trial) 采用 `menu.trial.*`，首启、选行、翻页和合册与进服共用主音量和菜单音量。菜单原曲和局内声音保持原设置。
- [ExpressSprite](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressSprite.java) 与 [16 张图集](src/main/resources/assets/wathe/textures/gui/menu/express) 配套。重制时参见 [基础图集](tools/menu-v212/README.md) 和 [月蚀与归途](tools/menu-v221/README.md)。日常构建无需 Node、浏览器、外置字体或网页文件。

### 进服交接与回归

连接、读档、临时 `ProgressScreen` 和地形页共享一次传唤。原生取消按钮仍可使用。只有真实世界帧已提交才揭幕，长连接在展翼处等待。两种模式都不阻塞渲染线程或延迟网络回调。

**证词与物证**由 [ExpressClues](src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressClues.java) 成对抽取。单人和多人共用 13 组短案，同一客户端内每轮打乱顺序，全部出现后再洗牌，连续两次不会重复。首次绘出纸签时才取一组，切换加载页和世界首帧续播时沿用。纸签出现前就取消、跳过或走快连省略质证，不会消耗一组。重启客户端重新洗牌。服务器名和存档名只影响抬头、入席提示和原有庭审灯色。

| 偏好 | 进入世界 | 主动退出 |
| --- | --- | --- |
| 关闭 | 沿用快连和原版加载节奏。世界首帧后将余下动作压缩到约 1.11～1.30 秒。 | 按正常回调返回列表，短合册和收尾可被操作打断。 |
| 开启，默认 | 传唤、十三席、蝶群共 8.40 秒有效动画时间，含加载期间已显示的部分。每帧最多推进 50 毫秒，阻塞之后接上最后一帧。 | 合册和落印共 1.24 秒有效时间。第 0.66 秒仍在保存或断开时等待，目标页恢复后继续。 |
| 减少动态 | 静态构图、短淡出，省略拟音与飞行。 | 印章短暂淡出，不补播整段。 |

完整播放只延后显示。服务器、角色和计时仍在运行。受伤、着火、缺氧、死亡、已开局、隐藏 HUD 或另开界面会停止交接。空格或鼠标左右键可提前揭幕，触发的按下事件不会同时攻击或跳跃。移动键正常传递。退出以暂停菜单真实 `disconnect` 为准，取消连接、连接失败、重生和换维度不会误盖归档章。独立 GUI 批次保持图层顺序，提交前后复位 `menu_sprite` 的 `Veil` 参数。

#### 多人退出后再保存单人世界

在 MC 1.21.1 中，主动退出多人调用 `MinecraftClient.disconnect()`，直接进入两参重载。Carpet `1.4.147+v240613` 的客户端清理挂在单参重载和被动掉线回调上。退出多人时如果漏过清理，随后单人保存可能在 `CarpetServer.onServerClosed(null)` 中断，暂停页只剩 Replay 控件，按 Esc 又进入连接丢失页。

- [CarpetDisconnectMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/CarpetDisconnectMixin.java) 仅在上述版本的客户端生效。主动退出已握手的远端世界时调用 Carpet 自己的清理方法。未安装、未握手、单人及局域网房主均不走这次补充清理。
- [MenuNavigation.runDisconnect](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuNavigation.java) 在原版回调结束时核对实际目标页。若未到达目标则撤回合册，避免把暂停按钮留在透明状态。异常继续向上传递，保存和网络关闭各由原流程执行。
- [同进程回归与实机对照](<D:/WatheBootQA-1226/ui-exit-1230/退出修复与复跑.md>) 用同一客户端连续退出多人和单人，分别检查选择项、搜索条件、存档保存及连接释放。换包仅需更新客户端 Wathe，完整播放默认开启。

若归档动画仍在播放、日志停在 `Saving worlds`，检查集成服务器的退出任务。`1230-B` 修复了[门写盘时重新加载区块](README_DOOR_API.md#门的存档与区块卸载)的问题。`DoorBlockEntity.writeNbt` 只读本门的损坏标记，正常交互、旧图自愈和动画不变。[慢保存观测](src/main/java/dev/doctor4t/wathe/mixin/client/IntegratedSaveTraceMixin.java)仍只在客户端的集成服务器工作。对应日志为 `[WatheSave/B]`，保留原版保存条件和写盘流程。[正式现场和 A/B 复测](<D:/WatheBootQA-1226/door-save-1230/门存盘修复与复测.md>)。

[测试副本与复跑说明](README_BOOT_TEST_INSTANCES.md) · [V2.2.1 实机对照与交接](<../游戏界面图标/界面描述文档/Wathe 前端界面与 UI 生图交接.md#月蚀与归途>)。改动集中于客户端界面，保持既有启动优化。联调沿用整合包的 Fabric Loader 0.17.2。

整合包的界面兼容入口、调试顺序和验收路径见 [AGENTS.md 的游戏界面开发与联调](AGENTS.md#游戏界面开发与联调)。

### 谋杀模式欢迎公告

管理员（权限等级 2 及以上）输入 `/wathe welcomeColor` 查看全服设置，也可用 `/wathe:welcomeColor`。下列两项默认开启，随存档跨维度保存，修改后同步到在线玩家当前的公告和后续转职公告，不重播动画或声音。关闭时只还原相应部分的职业原色，“欢迎登岛”和第二行保留魔法配色。

| 指令 | 控制范围 |
| --- | --- |
| `/wathe welcomeColor role <true|false>` | 第一行职业名的粉白混色 |
| `/wathe welcomeColor goal <true|false>` | 第三行职业介绍的淡紫混色，包含换行内容 |

- [RoundTextRenderer](src/main/java/dev/doctor4t/wathe/client/gui/RoundTextRenderer.java) 将 `wathe:murder` 和 `harpymodloader:modded` 的欢迎包交给 [WelcomeAnimation](src/main/java/dev/doctor4t/wathe/client/gui/welcome/WelcomeAnimation.java)。开局和转职复用同一个入口，扩展继续注册职业、颜色和本地化目标即可。新的欢迎包、停局和断线会清理上一条公告。
- [WelcomeTextLayout](src/main/java/dev/doctor4t/wathe/client/gui/welcome/WelcomeTextLayout.java) 用客户端当前字体测宽并保留样式。完全展开的额外字距由 `TRACKING` 控制，聚拢时的字符中心距比例由 `COMPACT` 控制。天平跟随首尾字形，长目标自动换行。粒子密度和漂浮幅度沿用菜单性能与减少动态设置。
- [WelcomeSoundController](src/main/java/dev/doctor4t/wathe/client/gui/welcome/WelcomeSoundController.java) 用非空间化声音实例播放前奏与四个拍点。正常情况下第 80 tick 启动渐强声，第 100、160、220 tick 展开各行，第 278 tick 文字消失，第 279 tick 播放收尾音，再过 650 毫秒星点消失。开局黑幕仍静音时只短暂推迟本地公告，服务端安全时间照常运行。

## 对局生命周期

核心流程在 `GameFunctions` 和 `GameWorldComponent` 里。

### 状态机

`GameWorldComponent.GameStatus` 有四个状态：

| 状态 | 含义 |
| --- | --- |
| `INACTIVE` | 未开局，大厅 / 等待阶段 |
| `STARTING` | 开局黑屏淡入淡出阶段 |
| `ACTIVE` | 对局进行中 |
| `STOPPING` | 结算 / 停局黑屏阶段 |

### 开局流程

管理员执行 `/wathe:start` 后，大致流程是：

1. `StartCommand` 读取当前世界的 `GameWorldComponent`、`GameMode` 和 `MapEffect`。
2. `GameFunctions.startGame(...)` 检查地图投票是否还在进行。
3. 从 `MapVariablesWorldComponent.readyArea` 里统计准备区玩家。
4. 如果人数满足当前世界统一解析出的开局人数门槛，进入开局流程。
5. 如果开启了渐进式地图重置，先执行 `MapResetTask`，完成后再进入 `STARTING`。
6. `GameWorldComponent.tickCommon()` 推进黑屏计时，时间到后调用 `GameFunctions.initializeGame(...)`。
7. `baseInitialize(...)` 会清理旧状态、设置游戏规则、切换玩家模式、重置玩家组件、复制地图、应用地图增强、分配房间和钥匙。
8. 当前 `GameMode.initializeGame(...)` 分配职业和初始物品。
9. `GameEvents.ON_FINISH_INITIALIZE` 触发，给扩展 Mod 一个“所有初始分配完成后”的稳定事件点。
10. `GameRecordManager.completeInitialization(...)` 记录本局初始职业快照，之后局中转职才会被记录成转职事件。

### 死亡流程

验尸与击杀历史使用 `DeathContext.attributedKillerUuid()` 读取本次死亡归因。毒发入口随死亡请求携带施毒者 UUID 与物品快照，施毒者离线也能归因。带毒玩家死于坠落等其他无凶手原因时，尸体会保留无凶手状态。延迟伤害可在死亡请求的附加数据里写入 `DeathContext.ATTRIBUTED_KILLER_KEY`，代理攻击也可在前置阶段调用 `attributeKillerTo(uuid)` 指定真实所有者。回放的 `replay_actor` 用于展示身份。

扩展在确认死亡后的回调中使用此归因，并排除自杀与代理死亡。仅持有尸体离线快照的事件可调用 `ReplayGenerator.formatPlayerName(uuid, name, role)`，沿用 Wathe 的阵营色、职业色及回放显示模式。

玩家死亡统一走 `GameFunctions.killPlayer(...)`：

- 将玩家切到旁观模式，清理心情任务，必要时生成尸体实体；
- 根据死亡原因记录回放事件；
- 支持毒药、床毒、自定义武器、自定义死亡原因等额外 NBT 数据；
- 触发 `AllowPlayerDeath` 事件，扩展职业可以实现护盾、免死、替死等逻辑；
- 通过 `DeathApi` 暴露死亡请求、致死确认前、切旁观后、心情重置前、尸体生成时和死亡结束后的分阶段钩子；
- 根据 `ShouldDropOnDeath` 判断死亡时掉落哪些物品；
- 平民死亡会增加倒计时惩罚时间；
- 杀手击杀后获得金币收益，并刷新已使用的 Derringer。

源码里保留了旧 4 参 `killPlayer(victim, spawnBody, killer, deathReason)` 的完整方法体，同时新增 5 参重载临时挂载额外回放数据。旧扩展仍能暂时兼容，但新增死亡奖励、反噬、尸体标记、特殊存活和击杀收益归属应优先接 `DeathApi`，不要再 mixin `GameFunctions.killPlayer(...)` 的局部变量或返回点。

### 结算流程

Murder 模式每 tick 判断：

- 时间耗尽，通常乘客 / 时间结算；
- 所有平民死亡，杀手胜利；
- 所有杀手阵营玩家死亡，乘客胜利；
- 如果扩展 Mod 注册了 `VictoryApi` 规则，则先交给自定义胜利规则仲裁。

最终 `GameRoundEndComponent` 保存结算数据，`GameFunctions.stopGame(...)` 切到 `STOPPING`，淡出结束后 `finalizeGame(...)` 负责清理、回放、地图投票等后续流程。

## 内置游戏模式

注册表在 `WatheGameModes`：

| ID | 类 | 玩法 |
| --- | --- | --- |
| `wathe:murder` | `MurderGameMode` | 主要狼人杀模式。分配平民、杀手、义警；杀手杀光平民胜利，乘客找出并清除杀手胜利 |
| `wathe:discovery` | `DiscoveryGameMode` | 探索 / 展示模式。所有玩家都是 `DISCOVERY_CIVILIAN`，时间耗尽后结束 |
| `wathe:loose_ends` | `LooseEndsGameMode` | 大乱斗模式。所有玩家获得 Loose End 职业和武器，最后存活者获胜 |

`WatheGameModes.registerGameMode(id, gameMode)` 可注册扩展模式。HarpyModLoader 就会注册类似 `harpymodloader:modded` 的模式，用于在 Murder 规则基础上替换职业池。

## 职业、阵营与角色表

核心类：

- `Role`：职业对象，包含 ID、职业颜色、是否按平民处理、是否能使用杀手功能、心情类型、最大冲刺时间、是否能看时间。
- `Faction`：更明确的阵营语义，当前有 `CIVILIAN`、`VIGILANTE`、`KILLER`、`NEUTRAL`。
- `WatheRoles`：职业注册表。
- `GameWorldComponent.roles`：当前世界 / 当前对局里的玩家 UUID 到职业映射。

内置职业：

| 职业 ID | 阵营 | 说明 |
| --- | --- | --- |
| `wathe:civilian` | 平民 | 真实心情，会接任务，普通乘客 |
| `wathe:vigilante` | 义警 | 真实心情，默认会获得左轮 |
| `wathe:killer` | 杀手 | 假心情，可使用杀手商店和杀手本能 |
| `wathe:loose_end` | 中立 | Loose Ends 模式使用 |
| `wathe:discovery_civilian` | 平民 | Discovery 模式使用，无心情任务 |

旧 Wathe 主要依赖 `isInnocent()` 和 `canUseKiller()` 判断职业语义，扩展多了之后容易混淆。本项目增加了 `Faction`：

- 玩家名字可以按阵营色显示；
- 职业名可以继续按职业自己的颜色显示；
- 结算、回放、职业替换、扩展模式可以明确判断“杀手 / 中立 / 义警 / 平民”。

扩展职业推荐这样注册：

```java
public static final Role MY_NEUTRAL = WatheRoles.registerNeutralRole(new Role(
        MyMod.id("my_neutral"),
        0xE0B637,
        false,
        false,
        Role.MoodType.FAKE,
        WatheRoles.CIVILIAN.getMaxSprintTime(),
        true
));
```

## CCA 组件设计

Wathe 用 Cardinal Components API 保存大量状态，入口是 `WatheComponents`。

### WorldComponent

| 组件 | 作用 |
| --- | --- |
| `TrainWorldComponent` | 列车视觉状态：速度、HUD、雪、雾、时间等 |
| `GameWorldComponent` | 当前世界的对局状态、职业映射、模式、地图效果、房间、碰撞、跳跃、渐进式重置等 |
| `MapVariablesWorldComponent` | 地图坐标：出生点、旁观点、准备区、游戏区、模板区、粘贴偏移 |
| `MapEnhancementsWorldComponent` | 当前维度地图增强配置的同步缓存 |
| `WorldBlackoutComponent` | 停电状态、黑幕调试配置、停电药水开关和同步倒计时 |
| `GameTimeComponent` | 对局倒计时 |
| `AutoStartComponent` | 自动开局设置 |
| `GameRoundEndComponent` | 结算数据 |
| `TaskPointWorldComponent` | 当前地图任务点缓存 |

### EntityComponent

| 组件 | 作用 |
| --- | --- |
| `PlayerLifeStateComponent` | 特殊玩法存活授权，例如旁观 / 创造但仍按局内存活计算 |
| `PlayerMoodComponent` | 心情、任务、低心情幻视、任务完成逻辑 |
| `PlayerShopComponent` | 金币和多货币余额、购买入口 |
| `PlayerPoisonComponent` | 毒药来源、毒发计时、毒药回放数据 |
| `PlayerPsychoComponent` | 疯魔模式状态 |
| `PlayerNoteComponent` | 纸条编辑状态 |
| `PlayerBlackoutEffectComponent` | Wathe 停电系统发放的短时夜视 / 失明归属，防止误删其它来源药水 |
| `PlayerGrenadeComponent` | 手雷直投 / 蓄力模式偏好 |
| `PlayerInstinctComponent` | 本能键开关 / 长按模式偏好 |

### ScoreboardComponent

| 组件 | 作用 |
| --- | --- |
| `ScoreboardRoleSelectorComponent` | 杀手 / 义警 / 中立 / 具体职业权重、强制职业、职业位抽取 |
| `MapVotingComponent` | 全服唯一的地图投票状态 |
| `GameRoundEndComponent` | 计分板层级也注册了一份结算组件，用于跨维度读取 |

地图投票放在 ScoreboardComponent 上是很关键的设计：玩家会被传送到不同维度，如果投票状态绑在某个世界上，切图后容易丢状态或读错世界。

`ScoreboardRoleSelectorComponent` 同时保存新版职业分配权重账本。账本按玩家 UUID 记录每个阵营出现次数、具体职业出现次数、上一局阵营 / 职业、连续次数、最后已知玩家名，以及管理员手动设置的调试覆盖权重。参与计算的有效历史按约 27 局半衰，原始整数次数仍保留用于审计和旧存档兼容；新玩家使用伪历史先验，回归玩家使用有上限的回归补偿。它挂在 scoreboard 上，因此能跨地图和维度继续生效，也能保留已经离线但仍有历史记录的玩家。

权重系统默认开启，只影响开局抽取概率，不会阻止管理员手动指定职业。开关保存在全局 scoreboard，所有维度和游戏模式共用。只有 `wathe:murder` 和 `harpymodloader:modded` 会推进权重轮次并记录历史；Loose Ends、Discovery 默认完全排除。Wathe 原版杀手 / 义警位、Harpy 的中立位和扩展具体职业都会共用同一份账本；杀手与中立分别按各自目标份额计算，同时对两者总次数施加共享稀缺压力。最终记录发生在所有开局初始化监听完成之后，所以 `/forceRole` 这类开局强制结果会计入下一局权重，而局内 `/setRole` 调试转职不会计入开局历史。

当前自动权重参数集中在 `ScoreboardRoleSelectorComponent`：`HISTORY_DECAY_PER_ROUND=0.975` 控制约 27 局半衰，调高会记忆更久、调低会更快回归随机；`PRIOR_PARTICIPATION_ROUNDS=4` 是新玩家伪历史，调高会减轻老玩家优势、调低会强化历史缺口；`DEFICIT_TEMPERATURE=1.35` 控制缺口敏感度，调高使分配平滑、调低更照顾欠缺玩家；`STREAK_COOLDOWN_STRENGTH=0.28` 控制连局冷却，调高更少连任、调低更随机；`SHARED_SCARCE_PRESSURE_STRENGTH=0.22` 控制杀手+中立共享压力，调高会更强地限制稀缺阵营总次数偏高者；`RETURNING_PLAYER_BONUS_CAP=0.45` 限制回归补偿，调高更照顾久未上线玩家、调低可避免回归首局过度偏向稀缺阵营；`MIN_ASSIGNMENT_WEIGHT=0.35` 和 `MAX_ASSIGNMENT_WEIGHT=3.5` 分别是自动票数下限/上限，扩大区间会增强历史差异，缩小区间会让整体更均匀。比如缺口为 1.35 时，温度 1.35 会产生约 `e` 倍票数；把温度调到 2.70 后约为 1.65 倍。所有参数都只改变抽取倾向，不会绕过 `forceRole`、职业互斥或 `ROLE_MAX`。

权重报告中的 `actual/eligible` 表示“实际获得次数 / 进入有效候选池次数”。阵营的 eligible 只在该阵营候选池建立时记录一次；具体职业的 eligible 只有职业启用、该职业本轮仍有槽位、且玩家进入该职业随机候选池时才记录。旧存档没有 eligible 字段时会用旧参与次数保守迁移，新对局会逐步改用真实候选池数据。

## 地图变量、地图增强与地图投票

Wathe 的地图系统分为两层。

### 地图变量

`MapVariablesWorldComponent` 保存一张地图运行所需的基础坐标：

- 大厅出生点；
- 旁观出生点；
- 准备区；
- 游戏区域；
- 地图重置模板区域；
- 模板粘贴偏移；
- 默认游戏模式和地图效果。

这些值主要通过 `/wathe:mapVariables set ...` 在游戏内配置，并写进世界 CCA。

### 地图增强 JSON

`data/wathe/maps/*.json` 由 `MapEnhancementsConfigurationReloader` 读取。模板在 `map_datapack_template`。

一个地图 JSON 可以声明：

- `dimension`：地图所在维度；
- `display_name`、`description`：地图投票界面显示；
- `min_players`、`max_players`：人数限制；
- `enhancements.rooms`：房间、房间名、容量、出生点；
- `scenery`：背景景物范围；
- `visibility`：昼 / 夜 / 黄昏视距；
- `fog`：雾起点、终点、夜晚颜色；
- `camera_shake`：室内 / 室外镜头晃动；
- `snow_particles`：雪粒子数量和范围；
- `interaction_blacklist`：禁止交互方块或方块标签；
- `gravity`、`movement`、`jump`：重力、移速、跳跃规则；
- `visual`：静态地图、HUD、列车速度、时间；
- `ambience`：室内 / 室外环境音；
- `special_roles.enabled_roles`：给扩展 Mod 读取的地图特殊职业白名单。

简化示例：

```json
{
  "dimension": "wathe:template_map",
  "display_name": "Template Map",
  "description": "A sample Wathe map.",
  "min_players": 4,
  "max_players": 16,
  "enhancements": {
    "visual": {
      "static_map": false,
      "hud": false,
      "train_speed": 100,
      "time_of_day": "NIGHT"
    },
    "jump": {
      "allowed": true,
      "stamina_cost": 0.0
    },
    "rooms": [
      {
        "name": "Room A",
        "max_players": 2,
        "spawn_points": [
          { "x": 10.5, "y": 65.0, "z": 20.5, "yaw": 180.0, "pitch": 0.0 }
        ]
      }
    ]
  }
}
```

### 静态地图与零速自然雪

在 `enhancements.visual` 中设置 `"static_map": true`，并在同级 `snow_particles` 中显式设置 `"enabled": true`。支持 `wathe:generic`。完整示例见 [地图数据包模板](map_datapack_template/README.md#制作静态雪景)。

| `snow_particles` 字段 | 默认值 | 用途 |
| --- | --- | --- |
| `enabled` | 配置段内为 true | 开局默认开关。静态图整段缺省时保持无雪，移动列车保留地图效果默认值 |
| `count` | 350 | 移动列车每 tick 的生成尝试数。自然雪按密度换算，0 或负值禁止生成 |
| `spawn_offset_x` | -180 | 仅用于移动列车前方的生成面 |
| `spawn_range_y` | 48 | 列车垂直范围。自然雪取 1～24 格，眼睛上方一倍、下方四分之一倍 |
| `spawn_range_z` | 32 | 列车 Z 轴范围。自然雪用作 X、Z 两轴半径，限制在 1～32 格 |
| `static_fall_speed` | 0.045 | 自然雪基础下落速度 |
| `static_drift_strength` | 0.035 | 自然雪随机水平漂移强度 |
| `static_sway_strength` | 0.018 | 自然雪周期摆动强度 |

三个新字段均可省略，取值 0～1，单位为格/tick。将漂移和摆动同时设为 0 可垂直降雪。自然雪只影响客户端粒子，不改变原版世界天气。标准粒子设置下最多保留 `min(count × 3, 1200)` 片，减少和最少档再分别降至约 1/2 和 1/8。雪花按寿命分批生成，只在已加载且可见天空的位置生成。

静态图开局速度归零。非静态图在局内用 `/wathe:setVisual trainSpeed 0` 停车后，已开启的列车雪自动改为自然雪，恢复正速度后回到定向雪。静态图始终使用自然雪。开局配置在 `/reload` 后下一局应用，局内 `/wathe:setVisual snow true|false` 临时覆盖开关，不能绕过 `count` 限制。

### 地图投票

`MapVotingComponent` 负责全服地图投票：

1. 从数据包读取所有地图。
2. 按当前在线人数过滤 `min_players` / `max_players`。
3. 如果设置了 `randommapcount`，随机抽取候选地图。
4. 上一局胜负公告结束后，投票页自动打开一次。默认 U 键开关，Esc 关闭，滚轮浏览，左键或 Tab 选中后按 Enter 提交。仅 OP 时普通玩家仍可浏览。
5. 如果所有需要投票的人都投完，自动把剩余时间缩短到 5 秒。
6. 投票结束后按票数做加权随机，而不是简单最高票。
7. 轮盘水平居中，中心距屏幕顶部约为屏高的 17%，顶部至少留 8 个 GUI 逻辑像素。滚动 6 秒、展示结果 2 秒。它不占用键鼠，Esc、聊天和背包正常使用。返回游戏后按服务端进度继续。减少动态模式用进度条代替滚动。
8. `GameFunctions.finalizeVoting(...)` 将其他维度的玩家传送到选中地图，已经在目标维度的玩家只更新重生点。

如果只有一张合格地图，系统会直接选中它，不进入投票界面。

## 地图重置与渐进式重置

Wathe 的地图通常是“模板区复制到游戏区”。配置项来自：

- `resetTemplateArea`：模板区域；
- `resetPasteOffset`：模板区到游戏区的偏移。

`GameFunctions.tryResetTrain(...)` 会按方块、方块实体、非完整方块的顺序复制，并清理旧尸体、掉落物、爆竹、纸条等实体。

本项目新增了 `MapResetTask` 渐进式重置：

- 默认开启；
- `/wathe:setGradualReset false` 可以关闭；
- 差异重置子模式也默认开启，可用 `/wathe:setDifferentialReset false` 单独关闭；
- 差异模式会先分 tick 对照模板区和游玩区，再只恢复 BlockState、方块实体 NBT 或 Data Components 不同的位置；
- 差异模式关闭后仍使用原有的完整分块渐进复制，渐进式总开关关闭后才回到一次性完整重置；
- 重置期间会按阶段给玩家显示“地图检查中 xx%”“地图重置中 xx%”或“地图同步中 xx%”；
- 完成后再进入 `STARTING` 黑屏阶段。

## 心情与任务系统

核心组件是 `PlayerMoodComponent`。

心情值现在还会直接联动体力恢复和移动速度惩罚，相关数值和阈值见下一节。

### 心情类型

`Role.MoodType` 有三种：

| 类型 | 含义 |
| --- | --- |
| `REAL` | 真实心情，会掉心情、刷任务、任务完成回血 |
| `FAKE` | 假心情，通常给杀手 / 中立伪装用，HUD 表现可像有心情但不按真实平民任务规则死亡 |
| `NONE` | 无心情，不参与心情任务 |

### 动态转换玩家心情类型

`Role#getMoodType()` 只表示职业注册时的基础类型。实际玩法统一读取
`PlayerMoodTypeApi.resolveMoodType(player)`，支持同一职业的不同玩家具有不同的有效类型。
用 `PlayerMoodTypeApi.registerResolver(id, priority, resolver)` 注册，结果类为
`PlayerMoodTypeApi.MoodTypeResult`：`pass()` 继续，`override(Role.MoodType.REAL|FAKE|NONE)` 接管。
priority 越大越先执行，同优先级后注册者先执行，相同 id 替换旧规则；无人接管时回退职业基础类型。
无职业玩家固定为 NONE，不执行 resolver；已有 NONE 职业可以被显式转换。

```java
// 在扩展的通用初始化里注册；MySyncedState 代表扩展自己的、两端都已同步的状态。
PlayerMoodTypeApi.registerResolver(MyMod.id("mood/my_effect"), 0, context -> {
    if (MySyncedState.isEnabled(context.player())) {
        return PlayerMoodTypeApi.MoodTypeResult.override(Role.MoodType.REAL);
    }
    return PlayerMoodTypeApi.MoodTypeResult.pass();
});
```

服务端掉心情、任务奖励、固定阈值补槽、精神崩溃和任务发放资格，以及客户端预测、任务文案与警告
都读取有效类型。FAKE 会把底层心情也归一为 1，之后恢复 REAL 从满值开始；NONE 沿用满值语义。
转换保留已有任务、进度与计时，不会冒充任务完成或发放金币；FAKE 不会再按真实心情阈值补槽，NONE 暂停任务处理。
新增任务发放仍受全局槽位和 assignment rule 限制。

resolver 必须是无副作用的纯选择器，两端条件应来自已同步的词条/组件状态。不能在 resolver 内再次调用本 API、
`getMood()` 或 `isLowerThanMid()`，否则会递归解析类型。HUD 可通过 `MoodHudContext.effectiveMoodType()` 判断类型；
职业专属图标和样式仍由 `MoodHudApi` 控制，转换类型不会擅自替换扩展注册的美术样式。
动态条件在消失、死亡重置、词条移除或回合清理后不成立时返回 PASS，即恢复职业默认类型，无额外玩家静态缓存。

### 真实心情扣减规则

扩展可通过 `PlayerMoodReductionApi.registerRule(id, priority, rule)` 给职业或词条注册免降条件。
优先级从高到低，同优先级后注册者优先，相同 ID 替换。返回 `PASS` 继续询问，`APPLY` 确认扣减，`SKIP` 保留当前值。
规则可区分 `TASK_DRAIN`（任务自然衰减）和 `DIRECT`（普通 `setMood(float)` 扣值），并从上下文读取当前值和目标值。
自然衰减在服务端结算与客户端预测时共用规则，扩展应在通用初始化注册，并让回调只读取已同步的状态。

已经成立的枪械误伤惩罚通过 `setMoodWithCause(..., GUN_FRIENDLY_FIRE_PENALTY)` 强制设置真实心情。
`/wathe:setMood` 使用 `ADMIN_COMMAND`，可以直接把受保护的真实心情调低。这两种来源优先于所有扣减保护规则。
任务奖励仍使用普通心情设置入口。固定时长的自然衰减保护仍可使用 `setMoodDrainProtectionTicks`，心情类型、回合重置与快照恢复各自处理。

### 任务生成规则

本项目对原任务系统做了重要调整：

- 心情值限制在 `0.0 ~ 1.0`；
- 默认只要身上有任意任务，就按单任务速度掉心情；开启多任务倍率开关后，会按当前任务数量倍数扣除心情；
- 固定阈值模式下，第一个任务仍按原有冷却刷新，低心情只会按原有阈值临时补到最多 3 个任务；把动态槽位设置到 4 个或更多不会改变固定阈值模式；
- 随机事件模式下，开局首个任务仍使用 `TIME_TO_FIRST_TASK`，首个任务成功发放后，后续任务按 35~55 秒随机事件发放，任务完成不会重置计时；
- 扩展 Mod 可以通过 `MoodTaskApi.assignRandomTasks(...)` / `fillRandomTaskSlots(...)` 主动发放随机心情任务，也可以用 `MoodTaskApi.assignTask(player, taskId)` 指定发放某个注册任务；
- 扩展 Mod 可以用 `MoodTaskApi.registerAssignmentRule(...)` 在任务进入任务栏前阻止 Wathe 自动发放、外部随机发放或指定发放；专属职业任务节奏应使用这个入口，不要用 tick 删除任务来兜底；
- 心情任务现在按 `Identifier` 注册，内置任务默认进入随机池，扩展任务默认只允许指定发放，除非定义里显式启用随机池；
- 外部主动发放任务和随机事件模式共用当前世界的动态最大任务槽位，默认 3，最低为 1，也可以通过指令设置为更高数量；固定阈值模式仍最多自动补到 3 个；
- 心情回升后不会强行删除已有任务，但不会继续补新任务；
- 完成一个任务只移除该任务，不会清空全部任务；
- 长期卡住的任务会在其他任务完成若干次后自动移除，但不奖励心情；管理员可以关闭清理机制，关闭期间保留已有累计值并暂停继续累计；
- 任务完成会记录回放，并触发 `TaskCompletionApi`。

内置任务包括：

| 任务 | 条件 |
| --- | --- |
| `sleep` | 睡觉 |
| `outside` | 靠近能看到天空的位置 |
| `water` | 接触水 |
| `fire` | 靠近火焰或点燃的营火 |
| `shift` | 潜行 |
| `stare` | 近距离看着其他存活玩家 |
| `away` | 远离其他存活玩家 |
| `eat` | 吃食物 |
| `drink` | 喝鸡尾酒 |
| `run` | 疾跑 |
| `sit` | 坐在座位上 |
| `potion` | 喝药水 |
| `music` | 右键音符盒 |
| `book` | 阅读讲台上的书 |
| `stay` | 原地静止 |
| `fish` | 钓鱼收获 |
| `cook` | 从熔炉 / 烟熏炉取出熟食 |

## 玩家体力与移动速度系统

核心组件是 `PlayerStaminaComponent`，公开 API 是 `PlayerStaminaApi` 和 `PlayerMovementApi`。

- `PlayerStaminaComponent` 保存当前体力、额外上限修正、本局初始化标记，并通过 `wathe:stamina` 同步。
- 客户端体力条由 [StaminaHud](src/main/java/dev/doctor4t/wathe/client/gui/StaminaHud.java) 在 `MAIN_HUD` 绘制。辅助功能中的「wathe体力值」提供关、无边框和有边框三档，默认有边框，设置保存在本机 Wathe 配置中。
- `PlayerStaminaApi` 提供 `setStamina(...)`、`addStamina(...)`、`drainStamina(...)`、`clearStamina()`、`fillStamina()`、`increaseMaxStamina(...)`、`decreaseMaxStamina(...)`、`resetMaxStaminaBonus()`、`getMaxStamina()`、`isExhausted()`、`canSprint(...)`、`canSelfMove(...)`、`canJump(...)` 和 `resolveMoodPenaltyProfile(...)`。
- `PlayerMovementApi` 提供 `registerSpeedModifier(...)`、`resolveMovementSpeed(...)`、`isMovementControlActive(...)` 和 `resolveExtraSprintJumpSpeed(...)`；如果扩展职业要叠加加速、减速或覆盖速度，不要再自己 mixin `PlayerEntity#getMovementSpeed()` / `LivingEntity#jump()`。
- 当前基础走路速度是 `0.07`，基础疾跑速度是 `0.1`。高心情或未启用惩罚时，疾跑每 tick 消耗 `1.0`，非疾跑每 tick 恢复 `0.8`。
- 原版疾跑起跳会绕过 `getMovementSpeed()` 额外追加固定 `0.2` 水平冲量；Wathe 现在把它替换为世界级同步配置，默认 `0.0`。使用 `/wathe:extrajumpspeed <非负小数>` 可为所有局内存活玩家统一设置，例如 `0.05`；不带参数可查询。原版这段冲量不读取速度/缓慢药水，因此指令值也不会再乘药水倍率。
- 中等心情惩罚开启后，`mood < MID_MOOD_THRESHOLD (0.55)` 时疾跑每 tick 消耗 `1.2`，恢复速度变为 `0.6`，走路和静止都可以恢复。
- 低落心情惩罚开启后，`mood <= DEPRESSIVE_MOOD_THRESHOLD (0.2)` 时直接禁止疾跑；若还在移动，走路每 tick 消耗 `1.5`，静止每 tick 恢复 `0.4`。
- 如果只开启中等惩罚，低落心情也会沿用中等惩罚；两个惩罚开关默认都关闭，必须通过调试指令显式开启。
- 体力归零只会阻止玩家自主水平移动和跳跃，击退、传送、水流、载具等外力位移仍然保留。
- 调试心情用 `/wathe:setMood <0-1> [players]`，调试体力惩罚开关用 `/wathe:moodStaminaPenalty`。

### 有限体力免消耗

`PlayerStaminaApi.registerConsumptionRule(id, priority, rule)` 在本次扣除之前询问扩展，规则可返回
`StaminaConsumptionResult.PASS`、`CONSUME` 或 `SKIP`。高 priority 优先、同优先级后注册优先、同 id 替换。
context 包含玩家、职业、世界、体力组件、心情惩罚档位、消耗原因、请求量、当前体力和上限。

```java
PlayerStaminaApi.registerConsumptionRule(MyMod.id("stamina/my_effect"), 0, context -> {
    return MySyncedState.isEnabled(context.player())
            ? PlayerStaminaApi.StaminaConsumptionResult.SKIP
            : PlayerStaminaApi.StaminaConsumptionResult.PASS;
});
// 扩展能力的普通成本：允许规则免除，返回 true 表示已进入扣除流程，不表示余额足够。
PlayerStaminaApi.consumeStamina(player, 20f, PlayerStaminaApi.StaminaConsumptionCause.CUSTOM);
```

Wathe 疾跑使用 SPRINT，低落心情走路使用 WALK；移动 tick 通过 `consumeStaminaFromServerTick` 保留低频同步。
非有限正数和非正数请求被拒绝；剩余体力不足时仍钳制到 0。能力若要求付足成本，应另外检查余额。
`drainStamina`、`clearStamina`、`setStamina` 保留强制改值语义，不受免消耗规则影响。
免消耗不提高上限、不自动回满，也不豁免归零后的移动/跳跃限制或低心情禁跑；恢复体力继续按原规则执行。
NoellesRoles 厨师疯魔由 `CookStaminaHandler` 接入：成功启动时回满一次，持续期间跳过正常消耗，结束即回退。

### 结算阵营迁移

`dev.doctor4t.wathe.api.round.RoundEndFactionApi` 在服务端生成结算快照时解析每个玩家的栏目：

```java
RoundEndFactionApi.registerRule(MyMod.id("round/my_effect"), 0, context -> {
    if (MyState.shouldSettleAsCivilian(context.player())) {
        return RoundEndFactionApi.RoundEndFactionResult.moveTo(Faction.CIVILIAN);
    }
    return RoundEndFactionApi.RoundEndFactionResult.pass();
});
```

支持平民、义警、杀手、中立四个普通栏目。context 提供服务端世界、对局组件、玩家、真实职业、原始阵营、
WinStatus 和 CustomVictory。高 priority 优先、同优先级后注册优先、同 id 替换；PASS 回退后续规则/真实阵营。
不要把“仍然存活”当作词条迁移的必要条件，死者也应按照结算时仍然有效的规则进入对应栏目。

迁移后的栏目同时参与 `GameRoundEndComponent.didWin(uuid)`：杀手胜利时杀手栏目获胜，乘客胜利/超时时
非杀手栏目获胜。个人胜负音效、回放 PLAYER_RESULT 的 `is_winner` 和所有 didWin 调用方使用同一结果。
已有自定义独立胜利 UUID 与普通共胜额外赢家仍优先仲裁；Loose Ends 保留原有专属布局与判定。
真实职业名称、职业颜色、头像和死亡红叉保持原值，结果通过原有世界/全局 scoreboard 组件跨维度保存，
不在客户端重读已清除的词条状态。无需修改 RoundEndData 三参构造或新增网络包。

该接口不改变局内阵营、商店、杀手能力、同伙提示、体力上限、职业权重或游戏结束条件；
完整的“阵营转换”应由扩展按需求分别接入相关玩法 API。服务端注册器无需依赖 Minecraft 客户端类。

### 临时参与者与代理死亡

`dev.doctor4t.wathe.api.PlayerParticipationApi` 供临时控制另一玩家身体、但必须保留双方真实身份的机制使用。扩展用 `PlayerParticipationApi.register(Rule)` 注册组合式规则：有效职业依次传递；胜负、商店、心情 tick 和相机权限采取全规则同意；任务归属使用首个返回另一玩家的 `taskBeneficiary` 结果。

时停快照外部注册的玩家组件、世界组件、`TimekeeperSnapshotParticipant` 和 `TimekeeperRewindListener` 共用唯一 ID 命名空间。一个系统同时注册 participant 与 listener 时必须分别使用不同的 `Identifier`；重复 ID 会在启动期直接报错。

- `GameWorldComponent.getRole(...)` 返回解析后的有效职业；结算职业、职业历史等身份用途用 `getAssignedRole(UUID)` 读取原始职业，不能把临时身份覆写回角色表。
- `countsForVictory` 接入 `GameFunctions.isPlayerEliminated(...)` 和 `VictoryApi` 的 alive list。它管理的是额外胜负席位，不会改变 `isPlayerAliveAndSurvival(...)`、实体模式或特殊存活授权。
- `canUseShop` 过滤 `ShopApi.resolveShop(...)`，并阻止 Murder 默认被动收入发给没有独立商店权限的临时操作者。扩展自己直接发放的经济奖励仍须自行检查。
- `ticksMood` 在 `PlayerMoodComponent.serverTick()` 前控制完整的心情与任务调度；镜像双方应只由一侧驱动任务，另一侧复制状态。外部/指定任务发放和完成另用 `MoodTaskApi` 规则过滤。
- `taskBeneficiary` 将 Wathe 任务完成回调、收益和完成回放归给真正受益玩家，避免镜像状态变成重复完成。
- `canChangeCamera` 在 `ServerPlayerEntity#setCameraEntity` 与旁观传送包入口过滤相机。旁观传送入口无法提前解析目标，必须把 `target == null` 视为拒绝。

代理实体正式死亡时可在本次 `DeathContext` 调用 `markProxyDeath()`。它让 `confirmedDeath()` 返回 false，并让 Wathe 保留死亡记录/死亡频道收尾，但跳过默认击杀奖励、尸体生成、代理库存掉落及平民死亡加时。所有已注册的 `DeathApi` handler 仍会运行；扩展 handler 必须在真实击杀进度、赏金或招募等副作用前检查 `context.isProxyDeath()` / `context.confirmedDeath()`。

`PlayerLifeStateComponent.isRoundDead()` 是本局正式死亡标记，与验尸显示用的 `isForensicallyDead()`、creative/spectator 特殊存活授权相互独立。Wathe 确认死亡时设置，新局初始化/玩家重置时清除；`TimekeeperSnapshots` 捕获并恢复此标记，避免死亡玩家的历史职业状态与模式快照不一致。`GameEvents.BEFORE_ROUND_END_SNAPSHOT` 在结算读取职业、模式、存活状态前触发；`GameEvents.BEFORE_GAME_STOP` 在切换停局状态和大厅清理前触发。控制关系必须在结算快照边界前收束，并在停局事件中覆盖管理员直接结束等路径。

### 任务点透视

`TaskPointScanner` 会扫描当前地图实际游戏区域，找出床、火源、水、座位、音符盒、讲台、炉子、托盘、带钥匙门等任务点。扫描范围不是全世界，而是根据 `resetTemplateArea + resetPasteOffset` 推导当前列车区域，并且必须落在 `playArea` 内。

任务点类型现在由 `MoodTaskPointApi` 按 `Identifier` 注册，同步包直接发送 id 集合，不再受旧 enum bitmask 限制。扩展任务可以在自己的 `MoodTaskDefinition` 里绑定任务点 id，并用 `MoodTaskPointApi.registerScanHandler(...)` 为地图扫描追加自己的任务点。

客户端按 `Y` 可切换任务点透视。管理员可以用：

- `/wathe:taskPoints reload`：重新扫描并同步；
- `/wathe:taskPoints refresh`：只重新发送缓存；
- `/wathe:taskPoints autoRefresh true|false`：控制每局开局是否自动重扫。

## 商店与经济系统

核心类：

- `PlayerShopComponent`：保存玩家金币和多货币余额，处理购买请求；
- `EconomyApi`：声明货币、余额 HUD、被动收入资格、被动收入修改器；
- `ShopApi`：解析玩家当前可见商品、职业商店、商店修改器、购买交付；
- `ShopEntry`、`ShopPrice`、`ShopPayment`、`CurrencyAmount`：商品和价格结构。

默认逻辑：

- 杀手能力角色默认有金币 HUD 和被动金币收入；
- 注册了商店或经济规则的扩展职业也可以显示金币 HUD；
- 商店购买由 Wathe 统一扣钱、播放音效、发送失败提示、记录回放；
- 商品交付类型分为 `ShopEntry.PurchaseType.ITEM` 与 `ACTION`：普通构造、`giveToInventory`、`directToHotbar` 默认是给予物品，`ShopEntry.action(...)` 是购买即生效；
- `/wathe:shopCooldownBypass <true|false>` 控制普通给予类商品能否在物品冷却期间继续购买，默认关闭并随世界保存；无参数可查询状态；
- 即使该开关开启，疯魔模式、停电和扩展注册的其它 `ACTION` 商品仍然会被冷却拦截；开关也不会清除、缩短或绕过物品实际使用时的冷却；
- 开发环境下如果余额不足，会自动补测试资金，方便调试购买流程；
- `balance` 旧字段仍保留，用作 `wathe:money` 的镜像，兼容旧扩展源码；
- 多货币 API 仍保留，但默认杀手商店当前已恢复为纯金币价格，任务币发放常量目前暂停。

更完整的多货币教程见 `README_SHOP_CURRENCY_API.md`。

扩展职业注册专属商店示例：

```java
ShopApi.registerRoleShop(MY_ROLE, player -> List.of(
        ShopEntry.giveToInventory(
                new ItemStack(MyItems.SPECIAL_TOOL),
                ShopPrice.money(150),
                ShopEntry.Type.TOOL
        )
));
```

购买即执行能力而不交付显示物品时，必须使用 `ShopEntry.action(...)`。自定义 provider 如果覆写
`purchase(...)`，应调用 `ShopApi.isPurchaseCooldownBlocked(context)`；只有旧式集中交付逻辑无法从
条目本身表达类型时，才使用带 `actionPurchase` 参数的重载，不能在扩展里重新复制开关判断。

## 本能、HUD 与客户端体验

客户端入口是 `WatheClient`。

主要功能：

- 注册实体 / 方块实体渲染器；
- 注册粒子工厂、模型加载插件、方块透明 / 裁剪渲染层；
- 锁定部分客户端选项，例如 gamma、视距、字幕、自动跳跃、云、音量分类；
- 注册背景环境音：列车内、列车外、疯魔模式低频音；
- 处理黑屏淡入淡出时的主音量变化；
- 渲染回合开始 / 结束文本、商店 HUD、时间 HUD、心情 HUD、任务点透视；
- 自动打开地图投票界面；
- 处理手雷投掷模式、本能键、地图投票键、任务点键。

默认按键：

| 按键 | 功能 |
| --- | --- |
| `Left Alt` | 本能 |
| `Y` | 任务点透视开关 |
| `U` | 地图投票界面 |
| 手持手雷左键 | 切换直投 / 蓄力投掷模式 |

本能系统已经 API 化：

- `InstinctApi.registerAvailability(...)` 决定某玩家当前是否能开启本能；
- `InstinctApi.registerHighlight(...)` 决定某个目标显示什么描边颜色；
- 默认杀手本能和旁观者本能只是 priority 0 的默认 handler；
- 扩展职业可以给非杀手职业增加本能，也可以屏蔽或改写目标颜色。

玩家和尸体隐藏也已经 API 化：

- `TargetVisibilityApi.registerBodyRule(...)` 可决定某具 `PlayerBodyEntity` 是否对观察者渲染、可被准心选中、可被道具交互、可被攻击；
- `TargetVisibilityApi.registerPlayerRule(...)` 可决定玩家实体是否隐藏、不可选中、不可交互或不可攻击；
- Wathe 本体已经把默认尸体渲染、玩家渲染、客户端 `canHit`、RoleNameHud 尸体射线、刀枪默认目标、尸袋、匕首 / 枪击服务端命中和本能描边接入该 API；
- 客户端隐藏不是权威防护，扩展职业自己的服务端 use / packet / attack handler 仍应调用 `canInteractWithBody(...)`、`canInteractWithPlayer(...)`、`canAttackPlayer(...)` 或 `canAttackEntity(...)`。
- `WeaponTargetingApi` 提供客户端武器发包前的公共射线工具：准心 / HUD 使用 visible 入口，真实攻击发包使用 attackable 入口，枪械还可使用 `resolveVisibleGunTarget(...)` / `resolveAttackableGunTarget(...)` 接入 `GunShotApi` 目标覆写链；
- 准心需要表达“现在确实可以命中”时，用 `isSameEntityTarget(visibleTarget, attackTarget)` 确认 VISIBLE 与 ATTACK 指向同一实体；服务端收到实体 id 后用 `isWithinTargetingRange(source, target, range)` 按眼睛到目标可瞄准碰撞箱的距离复核，不能再用实体中心 `distanceTo(...)` 与客户端射线比较。
- 武器准心和命中都按方块实际碰撞形状检测。草、花、蕨等无碰撞植被可穿过。台阶、栏杆、玻璃板和门只在射线切到实体部分时遮挡。枪械使用 `BlockPolicy.FIREARM`，可穿过 `minecraft:leaves` 标签的树叶。匕首、球棒与非枪械能力使用 `STANDARD`，树叶继续遮挡。
- 自定义角度、悦灵等实体可用 `WeaponTargetingApi.raycast(...)`，独立服务端结算用 `hasClearPathToTarget(...)` 复核遮挡。枪击上下文的 `hasValidGeometry(...)` 同时验证距离和枪械遮挡。枪械目标覆写通过 `GunTargetContext.purpose()` 查询预览或真实命中权限。

`/instinct key toggle|hold|check` 可切换本能键模式：

- 开关模式：按一下打开，再按一下关闭；
- 长按模式：按住才生效。

### 心情 HUD

[InGameHudMixin](src/main/java/dev/doctor4t/wathe/mixin/client/ui/InGameHudMixin.java) 在 `renderMainHud` 末尾调用 [MoodRenderer](src/main/java/dev/doctor4t/wathe/client/gui/MoodRenderer.java)。渲染器读取同步的心情、任务和疯魔组件，用单调帧间时间处理心情涨跌、任务行位移、条宽与透明度。入局、切世界、死亡和停局时清理或对齐显示状态。心情值的扣减和任务奖励由服务端机制处理。

| 要定位的表现 | 当前实现 |
| --- | --- |
| 真心情和假心情 | 默认真心情在 **55%** 和 **20%** 切换表情，条色在薄荷青、香槟金和冷紫三档之间过渡。默认假心情使用酒红到玫瑰粉，末个任务结束时回伸并淡出。有效类型通过 `MoodHudContext.effectiveMoodType()` 读取。 |
| 上下箭头和崩溃警告 | 选用箭头的样式在显示心情下穿阈值时播放下箭头。[TaskCompletePayload](src/main/java/dev/doctor4t/wathe/util/TaskCompletePayload.java) 收包触发上箭头，两者按约 **700 毫秒**的位移和透明度曲线播放。真心情的崩溃警告沿用对局的心情死亡开关。 |
| 疯魔面具、眼睛和倒计时 | `MoodRenderer#renderPsycho` 在有护盾时用 `body`，零护盾时用 `hitBody`，`eyes` 是单独图层。每两 tick 生成一组残影，出生后的十二 tick 内用小数年龄计算位移和淡出。护盾损失放大面具位移，眼睛在对应面具层上叠加自身偏移。倒计时按组件读数绘制，并平滑消化加时或同步修正。 |
| 默认贴图与配色 | [HUD 精灵目录](src/main/resources/assets/wathe/textures/gui/sprites/hud) 中的七张 `mood_*.png` 为 **14×17**，两张 `arrow_*.png` 为 **10×13**。普通条色在 `MoodRenderer`，默认疯魔文字和倒计时端点色另见 [PsychoMoodHudStyle](src/main/java/dev/doctor4t/wathe/api/client/mood/PsychoMoodHudStyle.java)。 |

扩展在客户端用 [MoodHudApi](src/main/java/dev/doctor4t/wathe/api/client/mood/MoodHudApi.java) 注册样式。临时 `registerMoodProvider(...)` 按优先级先于 `registerRoleStyle(...)`，疯魔样式另走 `registerPsychoStyle(...)`。扩展对局可注册可见模式。普通职业通过 [MoodHudStyle](src/main/java/dev/doctor4t/wathe/api/client/mood/MoodHudStyle.java) 的 `barColor(int)`、`barColor(context -> rgb)`、`hsvMoodBar()` 或 `barGradient(...)` 选色，由 [MoodHudBar](src/main/java/dev/doctor4t/wathe/api/client/mood/MoodHudBar.java) 绘制浮点宽度和柔化条尾。自绘可读 `moodBarWidthExact()`，旧 `bar(...)` 回调仍传整数宽度。条的收尾依赖 `moodAlpha()`，用任务是否仍活跃直接控制可见性会截断淡出。

普通静态叠层用 `overlays(...)`。带时间线的叠层用 `overlay(...)`，在共享图标位姿下调用 [MoodHudContext](src/main/java/dev/doctor4t/wathe/api/client/mood/MoodHudContext.java) 的 `drawIconSprite(spriteId, alpha)`。纵向帧表通过资源包的 `assets/minecraft/atlases/gui.json` 和 `unstitch` 在加载时拆成独立帧，职业负责选帧和透明度。NoellesRoles 的星界使者和仇杀客已使用该路径。

排查动画拉伸时比对实际实例中 Wathe 与扩展 JAR 的哈希、资源包及 GUI 缩放，在存档副本的**正常职业 HUD**分别截图，检查帧的几何与透明叠加。独立绘制的帧格在旧路径上也曾通过，不能覆盖整合包内的正常 HUD。旧包关闭 ImmediatelyFast HUD 批处理后仍可复现拉伸。更新拆帧接口时将 Wathe 与 NoellesRoles 的编译产物成对验证。

### 物品 Tooltip API

物品的多行说明和原版物品冷却读秒统一由
`dev.doctor4t.wathe.api.client.tooltip.ItemTooltipApi` 调度。Wathe 自带物品和扩展物品使用同一条
`ItemTooltipCallback`，扩展客户端只需调用 `registerItem(...)` 或 `registerItems(...)`，不应再复制
`TextUtils.getTooltipForItem(...)`、颜色和冷却格式化逻辑。

冷却读秒直接读取客户端当前 `ItemCooldownManager.Entry` 的 `endTick - tick`。这里得到的是服务端本次
真正写入的剩余 tick，因此阵营左轮冷却、`GunShotApi` modifier、开局冷却、普通冷却和临时冷却即使
总时长不同，也不会再出现“从固定总时长开始、按错误倍率下降”。`GameConstants.ITEM_COOLDOWNS` 只负责
提供服务端默认玩法数值，不能用于 tooltip 反推当前冷却。

物品还需要展示数据组件或职业组件状态时使用 `registerAppender(...)`。只有时停者怀表这种完全不走
原版 `ItemCooldownManager` 的业务冷却，才应在 appender 中读取扩展自己的同步组件。完整示例和客户端
环境边界见 `README_ITEM_TOOLTIP_API.md`。

### 通用 HUD 叠加 API

职业/词条需要画“自由位置”的屏幕 HUD 时，优先接入 `dev.doctor4t.wathe.api.client.hud` 包，不要再给 `InGameHud` 写扩展 mixin。这个 API 面向右下角状态文字、全屏遮罩、狙击镜、开局安全提示等通用叠加内容；如果只是心情条、顶部时间、准心图标、准心名字或背包按钮，应优先使用对应的专用 API。

核心类型：

- `HudOverlayApi.register(id, layer, priority, renderer)`：注册任意 HUD provider。
- `HudOverlayApi.registerAliveRole(id, layer, priority, role, renderer)`：注册职业 HUD，并自动要求本地玩家是该职业且符合 Wathe 的 `GameFunctions.isPlayerAliveAndSurvival(...)` 存活定义。
- `HudOverlayLayer.BEFORE_HUD`：在原版 HUD 前绘制，适合控制、绑架、开局安全提示这类要尽早盖住画面的内容。
- `HudOverlayLayer.MAIN_HUD`：在 Wathe 主 HUD 后绘制，适合常规右下角职业状态。
- `HudOverlayLayer.AFTER_HUD`：在全部 HUD 后绘制，适合狙击镜等必须压在最上层的遮罩。
- `HudOverlayContext`：提供 `client`、`player`、`gameWorld`、`drawContext`、`textRenderer`、屏幕尺寸、`aliveAndSurvival`、debug/HUD 隐藏状态和 `renderHotbar()`。
- `HudOverlayLayout`：提供常用的右下角多行文字和准心附近居中绘制工具。

常规职业状态示例：

```java
HudOverlayApi.registerAliveRole(
        MyMod.id("hud/my_role/status"),
        HudOverlayLayer.MAIN_HUD,
        HudOverlayApi.DEFAULT_PRIORITY,
        MY_ROLE,
        context -> HudOverlayLayout.drawBottomRightLine(
                context,
                Text.translatable("hud.mymod.my_role.ready"),
                MY_ROLE.color()
        )
);
```

全屏遮罩或狙击镜这类不是“某职业右下角文字”的 HUD 可以直接 `register(...)`，但必须在 provider 内自己判断存活状态：

```java
HudOverlayApi.register(MyMod.id("hud/my_role/scope"), HudOverlayLayer.AFTER_HUD, 1000, context -> {
    if (!context.aliveAndSurvival()) {
        return;
    }
    context.drawContext().fill(0, 0, context.width(), context.height(), 0xAA000000);
    context.renderHotbar();
});
```

### 准心图标公开 API

职业/物品需要替换屏幕中心的 crosshair 图标时，优先接入 `dev.doctor4t.wathe.api.client.gui.CrosshairHudApi`，不要再 mixin `CrosshairRenderer`。这个 API 只负责 3x3 准心和准心下方 10x7 小图标；准心名字、尸体文字和同伙提示仍然走 `RoleNameHudApi`，狙击镜大遮罩仍然走 `HudOverlayApi`。

### 准心职业与阵营固定行 API

`RoleNameHudApi.registerRoleDetailsLine(...)` 与 `registerAffiliationLine(...)` 用于玩家名字上方的固定身份信息。Wathe 统一按“职业详情、阵营归属、玩家名字、杀手同伙”排版并复用名字的淡入透明度；扩展不应再 mixin `RoleNameRenderer`，也不应通过 `registerExtraHud(...)` 复制这些固定行坐标。

阵营 provider 返回不带中括号的正文和 24 位 RGB，Wathe 使用本地化格式 `[%s]` 包装整行，因此括号和正文始终同色。扩展可以用更高 priority 覆盖特殊职业的称呼；全部 provider 返回 `null` 时，非存活观察者会按 `Role#getFaction()` 显示平民、义警、杀手或中立阵营，并直接读取 `Faction.displayColor()`。`GameFunctions.isPlayerAliveAndSurvival(...)` 玩家以及具有特殊存活授权的 spectator/creative 不会获得这类观察者信息。

### 玩家尸体验尸信息 API

玩家尸体的真实死者、死亡时名字、死因、职业、凶手和可回溯死亡经过时间由
`PlayerBodyInfoApi` / `PlayerBodyInfoSnapshot` 统一保存。真实死亡由 Wathe 自动初始化；造尸、播放尸体等人工尸体在
spawn 前调用 `initializeSynthetic(...)`。客户端五行信息和附加职业提示通过 `PlayerBodyHudApi` 连续排版，
扩展只注册逐行 `SHOW / HIDE / OBFUSCATE`、文本 provider 或 additional lines，不再复制射线和固定 y 坐标。

存活玩家默认看不到尸体玩家名，防止外观伪装被名字直接识破；非存活玩家可看完整信息。凶手状态以
`isPlayerAliveAndSurvival(...)` 为基础，特殊机制可使用 `PlayerLifeStateApi.setForensicallyDead(...)` 标记
“玩法上临时存活但验尸应算死亡”的状态。完整接口、伪尸体和时停回溯说明见 `README_PLAYER_BODY_HUD_API.md`。

核心入口：

- `CrosshairHudApi.registerProvider(id, priority, provider)`：短路接管默认准心。返回 `PASS` 继续交给低优先级 provider 或 Wathe 默认准心；返回 `HANDLED` 表示本帧已经处理完，可以是已绘制自定义准心，也可以是故意隐藏默认准心。
- `CrosshairHudApi.registerOverlay(id, priority, renderer)`：默认准心后追加绘制，不会阻止默认准心和其他 overlay，适合怀表冷却条这类只补一条进度条的场景。
- `CrosshairHudApi.Context`：提供 `client`、`player`、`drawContext`、`tickCounter`、主手物品、`tickDelta` 和屏幕中心坐标。
- `FogOverrideApi.registerProvider(id, priority, provider)`：在原版和地图雾完成后接管最终 fog start/end/shape；返回 `FogOverride.pass()` 继续交给下一个 provider。
- `FogOverrideApi.FogContext`：提供当前客户端、相机、小数 tick，以及原版/地图已经计算出的基础雾值。最终值会通过 RenderSystem getter 暴露给 Iris 的标准 `FogUniforms` 路径。
- `renderStandardCrosshair(...)`、`renderKnifeProgressCrosshair(...)`、`renderBatProgressCrosshair(...)`、`renderIconProgressCrosshair(...)`：复用 Wathe 的准心纹理和 blend 设置，避免扩展复制渲染状态。

准心只是客户端提示，不能作为玩法结果来源。扩展物品在 C2S 包、服务端 use/attack 逻辑里仍然必须重新校验职业、存活、冷却、距离和目标合法性。

## 主要物品和玩法效果

Wathe 本体提供了不少社交推理玩法道具：

| 类型 | 例子 | 说明 |
| --- | --- | --- |
| 近战 / 远程武器 | `knife`、`revolver`、`derringer`、`bat` | 击杀、击退、冷却、回放命中 |
| 道具 | `grenade`、`firecracker`、`crowbar`、`lockpick`、`body_bag`、`note` | 爆炸、引诱、撬门、开锁、藏尸、留言 |
| 毒药 | `poison_vial`、`scorpion`、床 / 托盘毒效果 | 延迟毒发、记录毒源、可被扩展格式化回放 |
| 商店物品 | `blackout`、`psycho_mode` | 停电、疯魔模式 |
| 地图 / 建筑物品 | 门、钥匙、托盘、床、座椅、灯、玻璃、栏杆 | 支撑列车地图和任务系统 |

毒药、床效果、托盘效果都有公开注册点：

- `TrayEffectRegistry`
- `BedEffectRegistry`
- `TrayParticleRegistry`
- `BedParticleRegistry`
- `CanSeePoison`
- `ReplayRegistry` 的 tray / bed formatter

## 回放与对局记录

核心类：

- `GameRecordManager`：采集事件，保存当前对局和上一局记录；
- `GameRecordHooks`：从 Fabric / mixin / 游戏流程中挂接事件；
- `GameRecordTypes`：事件类型常量；
- `ReplayRegistry`：注册事件格式化器；
- `ReplayGenerator`：把记录转成聊天文本并发送。

回放系统分两层：

1. 记录层只保存结构化事件，例如谁买了什么、谁击杀了谁、谁完成了任务。
2. 展示层通过 `ReplayRegistry` 把事件翻译成玩家能读懂的文本。

记录的事件包括：

- 对局开始 / 结束；
- 玩家加入 / 离开；
- 初始职业快照；
- 局中转职；
- 商店购买；
- 物品使用 / 命中 / 拾取；
- 食物 / 饮料 / 托盘 / 床毒；
- 毒药状态；
- 死亡和死亡原因；
- 护盾格挡；
- 技能使用；
- 全局事件；
- 门交互；
- 任务完成；
- 每个玩家结算结果。

局内实时回放只发送给非存活视角，避免活人通过聊天气泡类 Mod 泄露信息。对局结束后，完整回放会发送给所有玩家。

### 回溯职业修正接口

时间回溯可能把世界时间倒回到一次职业变化之前，但对局记录本身仍然保留回溯前已经写入的 `ROLE_CHANGED` 事件。扩展如果在回溯结束后修复了运行时职业映射，不要直接调用普通 `recordRoleChange(...)`：普通事件会按倒回后的世界 tick 排序，旧时间线中的转职事件可能再次把回放职业缓存覆盖回未来状态。

Wathe 提供专用入口：

```java
GameRecordManager.recordRoleCorrection(
        world,
        playerUuid,
        oldRole,
        newRole
);
```

该入口仍记录为 `ROLE_CHANGED`，但附带内部字段 `rewind_role_restore=true` 和回溯终点 tick。`ReplayGenerator` 会把它作为新的回放时间线分支：

- 修正事件本身不会显示为一条聊天回放；
- 修正后的职业会用于后续事件中的玩家名牌/职业显示；
- 位于修正屏障之前、但 world tick 晚于回溯终点的旧职业变化会被视为已废弃的未来时间线，不再重新应用；
- 修正屏障之后正常发生的新转职仍会继续生效。

此接口只修正回放显示缓存，不会修改 `GameWorldComponent` 的角色表，也不会触发职业分配事件。扩展必须先完成自己的运行时状态恢复，再调用该接口；不要用它替代正常转职记录。

扩展格式化示例：

```java
ReplayRegistry.registerGlobalEventFormatter(
        MyMod.id("ritual_complete"),
        MyReplayFormatters::formatRitualComplete
);

GameRecordManager.recordGlobalEvent(
        world,
        MyMod.id("ritual_complete"),
        caster,
        null
);
```

## 扩展 API 总览

| API / 事件 | 作用 | 典型用途 |
| --- | --- | --- |
| `WatheRoles` | 注册职业和阵营 | 新增杀手、平民、义警、中立职业 |
| `WatheGameModes` | 注册游戏模式 | HarpyModLoader 的 Modded Murder |
| `WatheMapEffects` | 注册地图效果 | 自定义昼夜、列车视觉、开局物品 |
| `GameEvents` | 对局开始 / 初始化完成事件 | 开局赋额外职业、刷新扩展状态 |
| `VictoryApi` | 胜利仲裁 | 独立胜利、保活、共胜 |
| `PlayerParticipationApi` | 临时代理参与者权限与收益归属 | 代理身体、单一胜负席位、商店/心情/相机/任务规则 |
| `EconomyApi` | 金币 HUD、被动收入、多货币 | 富豪、任务大师、自定义货币 |
| `ShopApi` | 职业商店和商店修改器 | 给某职业专属商品，或改默认杀手商品 |
| `MoodTaskApi` | 注册、发放、拦截发放、移除和完成心情任务 | 职业专属任务、技能给目标追加指定任务、补满任务槽、阻止自动/指定发放或特殊状态完成任务 |
| `MoodTaskPointApi` | 注册任务点类型和扫描 handler | 扩展任务点透视、新任务点颜色和名称 |
| `TaskCompletionApi` | 任务完成事件、任务收益和默认收入抑制规则 | 任务大师、完成任务减冷却、服务员帮人完成任务时跳过目标默认收入 |
| `GunShotApi` | 枪击接管、客户端目标覆写、左轮误伤惩罚、冷却修正 | 自定义手枪、假枪、无声枪、按状态调整左轮冷却 |
| `KnifeAttackApi` | 匕首客户端目标覆写、服务端刺击接管、蓄力与命中音效规则 | 非玩家实体的匕首命中、静语者无声匕首 |
| `KnifeCooldownApi` | Wathe 默认匕首刺杀后的冷却流水线修正 | 职业免冷却、词条缩短冷却、按目标状态调整冷却 |
| `GrenadeApi` | 扩展手雷投掷模式注册、服务端爆炸处理 | 假手雷、无声手雷、爆炸影响扩展实体 |
| `ItemPickupApi` | 普通掉落物的服务端 `PASS / ALLOW / DENY` 拾取判定 | 禁止职业捡物、重伤缴械、覆盖 Wathe 默认枪械拾取限制 |
| `WeaponTargetingApi` | 武器射线目标、VISIBLE/ATTACK 同目标确认、服务端碰撞箱距离复核 | 尸体伪装隐藏准心但仍可被刀枪命中、扩展武器统一发包前选人、避免极限距离假锁定 |
| `DeathApi` | 击杀/死亡分阶段钩子、默认击杀收益规则、尸体生成回调 | 赏金奖励、时间狭缝、双重人格致死转化、验尸官尸体数据 |
| `BlackoutApi` | 停电触发/恢复、恢复时间修改、停电药水分配 | 工程师恢复电力、杀手侧中立夜视、独立中立失明、地图或职业改停电时长 |
| `DoorApi` | 单门/双门的原子开关、撬开、锁门和修复 | 撬棍、开锁器、工具箱、控门技能、撞门技能 |
| `InstinctApi` | 本能资格和描边 | 新职业透视、状态高亮、本能压制 |
| `PlayerLifeStateApi` | 特殊玩法存活状态 | 旁观 / 创造但仍参与胜负和 HUD |
| `TargetVisibilityApi` | 玩家 / 尸体可见、可选中、可交互、可攻击规则 | 隐藏刺客尸体、隐藏玩家准心名、禁止对应道具交互或攻击 |
| `MoodHudApi` | 心情 HUD 样式 | 特殊职业心情条 |
| `HudOverlayApi` | 通用屏幕 HUD 叠加 | 右下角职业状态、全屏遮罩、狙击镜、开局安全提示 |
| `CrosshairHudApi` | 准心图标 / 准心下方小进度条 | 扩展武器锁定提示、蓄力条、隐藏默认准心 |
| `RoleNameHudApi` | 准心名字 / 职业详情行 / 阵营归属行 / 实体名牌 / 准心额外 HUD | 扩展职业名显示规则、观察者阵营字样、非玩家播放体名牌、准心附近提示 |
| `PlayerBodyInfoApi` / `PlayerBodyHudApi` | 尸体快照、五行验尸信息和动态附加行 | 验尸官、医师、秃鹫、伪尸体、时停回溯死亡时间 |
| `PlayerAppearanceApi` | 玩家外观覆写 | 伪装、变形 |
| `BodyAppearanceApi` | 尸体外观覆写 | 双重人格、伪尸体 |
| `HeldItemInvisibilityApi` | 手持物隐藏 | 某些技能道具对其他活人不可见 |
| `PsychosisItemApi` | 低心情幻觉手持物与手臂姿势覆盖 | 指定危险物品、随机物品、职业/词条幻觉效果 |
| `TimeHudApi` | 时间 HUD | 自定义时间显示 |
| `InventoryButtonApi` | 背包按钮生命周期 | 职业选人按钮、图鉴按钮、分页按钮、输入阶段阻止 E 键关闭 |
| `ItemTooltipApi` | 物品多行描述、实际冷却读秒和动态附加文本 | 扩展物品说明、动态枪械冷却、物品组件状态 |
| `TrayEffectRegistry` | 托盘效果 | 毒药、药剂、陷阱 |
| `BedEffectRegistry` | 床效果 | 床毒、床炸弹 |
| `TrayParticleRegistry` | 托盘客户端粒子 | 原生毒药粒子、扩展药剂粒子 |
| `BedParticleRegistry` | 床客户端粒子 | 原生蝎子粒子、扩展床效果粒子 |
| `AllowPlayerDeath` | 死亡拦截 | 护盾、免死、替死 |
| `AllowPlayerPunching` | 攻击权限 | 特殊职业允许 / 禁止拳击 |
| `AllowPlayerOpenLockedDoor` | 锁门权限 | 万能钥匙、职业开门 |
| `ShouldDropOnDeath` | 死亡掉落扩展 | 自定义武器死亡掉落 |
| `CanSeePoison` | 毒药可见性 | 验毒职业、特殊视觉 |
| `RecordEvents` | 对局记录完成 | 生成额外回放、统计数据 |
| `ReplayRegistry` | 回放文本格式器 | 自定义技能 / 物品 / 死亡原因文本 |

### 匕首攻击、手雷爆炸、冷却与掉落物拾取 API

#### 自定义球棒

`dev.doctor4t.wathe.api.combat.BatAttackApi.registerBat(item, modeResolver, customHitHandler)` 将扩展物品接入球棒命中、准心、持握姿势与右键蓄力保护。注册放在通用初始化。两端共享的 resolver 用已同步职业和状态返回下列模式：

| 模式 | 行为 |
| --- | --- |
| `PASS` | 继续 Wathe 原版球棒或疯魔 profile 流程 |
| `DISABLED` | 禁用当前持有者的攻击与球棒表现 |
| `LETHAL` | 满蓄力发起标准球棒致死请求，提供 Wathe 命中回放和死因 |
| `CUSTOM` | 满蓄力触发服务端回调，由扩展处理效果和专属回放 |
| `DEBUG_CUSTOM` | 非存活且非原版旁观的调试者免蓄力执行自定义命中，准心始终就绪，不消耗蓄力。仍验证目标存活、可攻击权限、射程与遮挡，效果和回放由扩展处理 |
| `DEBUG_LETHAL` | 非存活调试玩家使用标准球棒致死逻辑，跳过蓄力 |

扩展球棒的命中目标由 Wathe 校验存活及可攻击权限，普通旁观继续使用原版旁观交互。自定义命中的玩家和物品快照从 `BatAttackApi.HitContext` 读取。疯魔临时发放、锁栏和回收继续由 `PsychoModeProfile` 负责，已有疯魔近战保持兼容。

职业绑定的效果可在 `GameEvents.ON_ASSIGNED_ROLE_CHANGED` 收尾。事件在局内服务器调用 `GameWorldComponent.addRole` 写入新职业后触发，提供玩家 UUID 和新旧正式职业。

`KnifeAttackApi` 同时公开客户端目标规则和服务端刺击处理器。客户端 `KnifeTargetContext.Purpose.VISIBLE` 只用于准心/HUD，必须尊重 TARGET；`ATTACK` 用于真实发包，必须尊重 ATTACK。目标规则返回 `PASS / TARGET / MISS`。服务端收到包后会权威检查主手匕首、三格距离和 `TargetVisibilityApi.canAttackEntity(...)`；三格距离通过 `WeaponTargetingApi.isWithinTargetingRange(...)` 按攻击者眼睛到目标可瞄准碰撞箱最近点计算，与客户端射线口径一致。玩法存活攻击者还必须通过物品冷却检查，普通非存活攻击者则保留旧版“可刺杀存活目标且无匕首 CD”的调试/旁观行为。随后才执行 `registerStabHandler(...)`，处理器返回 `PASS / HANDLED / CANCEL`。扩展不能把客户端射线当成真实伤害授权，也不要再 mixin `KnifeItem` 或 `KnifeStabPayload.Receiver`。默认蓄力匕首命中后只播放刺中声音，不再额外广播普通挥手动画。

静音规则通过 `KnifeAttackApi.registerSoundRule(id, priority, rule)` 注册。上下文含攻击者、使用的物品、`PREPARE` 或 `STAB` 阶段，以及可空的目标。蓄力在两端查询，使用已同步的角色和物品信息。命中在服务端默认反馈中查询。优先级高者先执行，同优先级后注册者先执行。返回 `PASS` 继续检查，`PLAY` 明确播放，`MUTE` 跳过声音。原有举刀、刺击、命中回放、死亡和冷却走同一流程。扩展自行重放默认匕首的命中反馈时也应调用 `KnifeAttackApi.shouldPlaySound(context)`。

对需要按接收者过滤的普通聊天，`DebugIdentityCommunication.tryBroadcast(message, sender, mayReceive)` 能按过滤条件复用 Wathe 的调试身份。未启用伪装时返回 false，由调用者继续发送原签名消息。

Wathe 默认匕首在服务端完成距离、可攻击性与死亡流程后，使用 `KnifeCooldownApi.modifyCooldown(...)` 计算最终冷却。扩展通过 `KnifeCooldownApi.registerCooldownModifier(id, priority, modifier)` 注册；modifier 会按 priority 从高到低组成流水线，每个处理器都能读到前一步的 `currentCooldown`。结果自动限制为非负数；仅缩短冷却的规则建议返回 `Math.min(currentCooldown, targetTicks)`，避免把其它规则已经缩短的冷却重新拉长。`KnifeCooldownContext` 提供攻击者、目标、使用时的物品快照、对局组件、基础冷却和 Wathe 默认是否真正写冷却。扩展不应再 mixin `KnifeStabPayload.Receiver` 的尾部重写冷却。

`GrenadeApi` 负责两类扩展：`registerThrowableItem(...)` 让非 `GrenadeItem` 子类也能复用直投/蓄力切换；`registerExplosionHandler(...)` 在服务端手雷碰撞后接管爆炸。`GrenadeExplosionContext` 将默认声音、粒子、玩家范围伤害和完整默认爆炸拆成独立方法，因此假手雷可以只播放表现，无声手雷可以只省略声音。所有 handler 最终都由 Wathe 统一销毁实体，不要手动调用 `super.onCollision(...)` 或 `discard()`。默认范围继续沿用旧版包围盒扩张语义，公开化不会顺带改变爆炸平衡。

`ItemPickupApi.registerRule(id, priority, rule)` 用于服务端普通 `ItemEntity` 拾取判定。`PASS` 继续询问低优先级规则，全部 PASS 后回退到 Wathe 现有枪械拾取规则；`DENY` 取消本次拾取；`ALLOW` 仅覆盖 Wathe 的职业/枪械限制并继续调用原版方法。因此 ALLOW 不会跳过拾取延迟、owner、背包空间、统计、进度准则和 Wathe 拾取回放。强制缴械或全面禁拾规则必须使用高于普通 ALLOW 特权的 priority。该 API 不包括箭、三叉戟或扩展自定义投射物的 `tryPickup`。扩展不应再 mixin `ItemEntity#onPlayerCollision` 复制原版拾取代码。

### 低心情幻觉手持物 API

客户端扩展可使用 `dev.doctor4t.wathe.api.client.mood.PsychosisItemApi` 注册幻觉 provider。provider 返回 `Result.item(stack)`、`Result.itemWithPose(stack, pose)` 或 `Result.PASS`；结果只影响观察者看到的模型，不会修改目标真实物品，也不能用于服务端攻击判定。Wathe 默认低心情幻觉按 priority 0 运行：高于 0 的 provider 优先覆盖默认结果，低于或等于 0 的 provider 仅在默认结果为 PASS 时才会继续尝试。特殊存活授权（`PlayerLifeStateApi`）的 spectator/creative 仍按局内存活处理并继续看到幻觉；普通死亡旁观、创造、停局、断线和世界切换会自动清空物品及手臂姿势缓存。

### 停电机制公开 API

停电机制由 Wathe 本体统一管理，扩展 Mod 不应再靠客户端监听 `ambient.blackout` 音效或 mixin `WorldBlackoutComponent` 私有字段来判断黑幕时间。核心入口在 `dev.doctor4t.wathe.api.blackout`：

- `BlackoutApi.trigger(world)`：触发停电，商店里的停电器也走这个入口。
- `BlackoutApi.restorePower(world)`：恢复电力，统一恢复灯光、清理停电倒计时、同步客户端黑幕并清掉 Wathe 自己发放的停电药水。
- `BlackoutApi.registerDurationModifier(id, priority, handler)`：修改本轮停电“开始恢复”和“完全恢复”的 tick。
- `BlackoutApi.registerEffectRule(id, priority, handler)`：按玩家/职业/分组分配 `NIGHT_VISION`、`BLINDNESS` 或 `NONE`，`PASS` 表示交给后续规则。

默认规则是杀手阵营获得夜视，平民、义警和中立获得失明；如果玩家在停电期间拥有夜视，客户端黑幕会完全消失，Wathe 停电系统自己给出的失明也会立即解除。黑幕不透明度和药水效果可用 `/wathe:blackout overlay <0-100>`、`/wathe:blackout potionEffects <true|false>` 调试。

大地图的灯光恢复采用按 `ChunkSection` 分组的预算队列：同一个 16×16×16 区块分段内的灯集中同步，
每盏灯只写入一次最终状态，不再执行逐灯的“灭、亮、灭、恢复”方块闪烁，也不再逐灯发送恢复声音。
开始恢复和完全恢复各播放一次有限的全局声音。每 tick 的最大批次数、单批最大灯数和软耗时预算集中在
`GameConstants.BLACKOUT_RECOVERY_*`；恢复窗口过短且灯异常多时，尾部批次允许延后少量 tick，优先保护
服务器 TPS 和客户端区块重建帧时间。CCA 客户端同步只发送黑幕时间线和配置，不发送完整灯坐标列表；
完整待恢复列表仍会写入世界存档，服务器重启后可重建恢复队列。

恢复阶段还会播放低频全局循环提示声，使用旧版逐灯真正恢复时的 `BLOCK_LIGHT_TOGGLE`
（`light_toggle.ogg`，音量 `0.5`、音调 `0.5`）：开始恢复时立即播放一次，后续间隔在
`BLACKOUT_RECOVERY_SOUND_MIN_INTERVAL` 与 `BLACKOUT_RECOVERY_SOUND_MAX_INTERVAL` 之间随机，
直到最后一盏灯恢复。强制恢复、停局和新局会清理循环计时，不会跨局残留。

### 背包按钮公开 API

背包按钮统一由 `dev.doctor4t.wathe.api.client.inventory` 包提供。扩展 Mod 不需要再 mixin
`LimitedInventoryScreen`、原版 `InventoryScreen` 或 `CreativeInventoryScreen` 来追加按钮；只要在客户端初始化时注册 provider，Wathe 会在对应 screen 打开后统一调度 `init`、`tick`、`render`、`close` 和“背包键是否允许关闭”。

核心类型：

- `InventoryButtonApi`：注册 provider，并负责每个 screen 实例的生命周期调度。
- `InventoryScreenType`：区分 `LIMITED`、`VANILLA`、`CREATIVE` 三种背包界面。
- `InventoryButtonContext`：提供当前 screen、玩家、字体、界面尺寸、背景坐标，以及 `addWidget`、`replaceGroup`、`clearGroup`、`setGroupVisible` 等操作。
- `InventoryButtonExtension`：扩展侧每次打开背包都会创建一个实例，可以保存当前页、已选目标、临时输入状态。
- `InventoryButtonLayout`、`InventoryPageState`、`InventoryPageSwitchWidget`：提供 NoellesRoles 同款居中分页布局、跨 screen 页码缓存和上一页/下一页按钮。
- `InventoryPlayerHeadHelper`：渲染玩家头像时优先读取原始皮肤，避免变形/伪装状态造成“伪装套娃”。

示例：

```java
public static void register() {
    InventoryButtonApi.registerProvider(MyMod.id("inventory/my_role"), InventoryButtonApi.DEFAULT_PRIORITY, context -> {
        if (context.type() != InventoryScreenType.LIMITED || context.player() == null) {
            return null;
        }
        return MyRoleComponent.KEY.get(context.requirePlayer()).canUseButton()
                ? new MyRoleInventoryButtons()
                : null;
    });
}

final class MyRoleInventoryButtons implements InventoryButtonExtension {
    private static final Identifier GROUP = MyMod.id("inventory_group/my_role");

    @Override
    public void init(InventoryButtonContext context) {
        context.addWidget(GROUP, new MyRoleTargetButton(context.requireLimitedScreen(), 0, 0));
    }

    @Override
    public void tick(InventoryButtonContext context) {
        // 动态显示/隐藏整组按钮。需要重建列表时用 replaceGroup 或 clearGroup。
        context.setGroupVisible(GROUP, MyRoleComponent.KEY.get(context.requirePlayer()).canUseButton());
    }

    @Override
    public boolean allowInventoryKeyClose(InventoryButtonContext context, int keyCode, int scanCode) {
        return !MyRoleInputState.isTyping();
    }
}
```

`replaceGroup` / `clearGroup` 的“删除”语义是隐藏并禁用旧 widget，而不是直接从 Minecraft screen 内部列表移除。这样可以稳定兼容不同映射和版本，也能避免误删其他扩展挂到同一个背包里的按钮。需要像召集者这类动态增删列表时，优先把同一组玩家头像和翻页按钮放进同一个 group，再整体重建或显隐。

页码缓存由 Wathe 在开局、停局、结算完成和断线时统一清理。扩展侧只需要使用 `InventoryPageState` 保存某类按钮的当前页，不要自己监听对局重置事件重复清理。

## 扩展工程如何接入

用户给出的几个工程可以按职责理解：

| 工程 | 路径 | 作用 |
| --- | --- | --- |
| HarpyModLoader | `D:\哈比快车最新源码\harpymodloader\HarpyModLoader1` | 扩展职业加载层，注册 modded 游戏模式，按阵营替换职业位，管理强制职业和权重 |
| NoellesRoles | `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1` | 大型职业扩展，使用职业注册、经济、商店、任务、回放、本能、HUD、床 / 托盘效果等 API |
| KinsWathe / kinssaba | `D:\哈比快车最新源码\kinswathe\kinssaba` | 职业与词条扩展，包含 Licensed Villain 等自定义胜利，使用商店、经济、任务、本能、HUD API |
| StarryExpress | `D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2` | 指南书 / 图鉴与装饰 Mod；角色和词条玩法已迁移到 NoellesRoles，StarryExpress 不再注册或实现角色、词条功能 |

HarpyModLoader 的思路是“先让 Wathe 开一局 modded murder，再由加载层按阵营替换默认职业”。例如先给所有人设成 `WatheRoles.CIVILIAN`，再从扩展职业池里挑选杀手、中立、义警、平民职业覆盖。Wathe 本体提供稳定的职业映射、结算、回放和 API，扩展加载层负责“这局到底出现哪些职业”。

Harpy 还在 `org.agmas.harpymodloader.api.neutral` 提供中立细分类注册表。杀手中立、普通中立、独立中立仍全部属于 Wathe `Faction.NEUTRAL`，细分类只用于扩展共享的准心阵营字样、杀手侧本能/同伙表现和职业内部规则查询，不改变 Wathe 的基础阵营分配、权重或结算。自定义分类默认只有名称与颜色，杀手侧能力必须显式开启。

Harpy 当前也接入了 Wathe 的统一权重账本。原版杀手 / 义警先按阵营权重抽位，扩展职业替换阶段按真实阵营槽位规划，再使用“剩余槽位 / 剩余职业类型”配额。杀手和中立分别读取自身份额，同时共享稀缺阵营压力；具体职业再叠加职业缺口和短期连续冷却。这样可以降低“同一玩家连续拿杀手 / 中立”和“同一扩展职业连续落到同一玩家”的概率，同时避免职业列表顺序造成周期性。

Harpy 侧公开了 `org.agmas.harpymodloader.api.assignment`，用于替代扩展 mixin Harpy 私有分配函数：

- `RoleAssignmentApi.registerMutualExclusion(...)` / `registerOneWayExclusion(...)`：注册职业同阶段互斥或单向排斥，例如 Hacker 和 Mimic 不同局随机生成。
- `RoleAssignmentApi.registerBeforePhaseHandler(...)` / `registerAfterPhaseHandler(...)`：在 `CIVILIAN_REPLACEMENT`、`VIGILANTE_REPLACEMENT`、`KILLER_REPLACEMENT` 阶段前后补职业或做绑定生成。
- `RoleAssignmentPhaseContext.assignRole(...)`：阶段回调里写入补位职业，并统一触发 Harpy 的 `ModdedRoleAssigned` 事件链。
- `ModifierAssignmentApi.registerModifierExcludesRole(...)` / `registerModifierRequiresRole(...)`：注册词条与职业的排斥或绑定。
- `ModifierAssignmentApi.registerModifierMutualExclusion(...)` / `registerModifierOneWayExclusion(...)`：注册同玩家词条互斥。
- `ModifierAssignmentApi.registerBeforeAssignmentHandler(...)` / `registerBeforeAnnouncementHandler(...)` / `registerAfterAssignmentHandler(...)`：替代词条分配 HEAD、公告前和 TAIL 类 mixin，适合强制恋人、强制双重人格、动态词条上限这类逻辑。

扩展接入时按 NoellesRoles 的格式拆小类：职业规则放 `roles/<role>/<RoleName>RoleAssignmentRules.java`，词条规则放 `modifiers/<modifier>/<ModifierName>ModifierAssignmentRules.java`，再由扩展自己的 bootstrap 调用 `init()`。不要把多个职业/词条的 Harpy 分配规则塞进一个大类，也不要重新 mixin `ModdedMurderGameMode#findAndAssignPlayers` 或 `assignModifiers`。

## 玩家碰撞 API

Wathe 玩家之间的物理碰撞统一通过 `dev.doctor4t.wathe.api.collision.PlayerCollisionApi` 暴露，扩展职业不要再 mixin `Entity#collidesWith`、`EntityView#getEntityCollisions`、`Entity#pushAwayFrom` 或 `LivingEntity#pushAway`。

规则按 priority 从高到低执行，同 priority 后注册者先执行。`PlayerCollisionContext` 是有方向的 `self -> other`：如果只判断 `self`，就是单向规则；如果判断任意一方满足条件，就是双向规则。

可返回的模式：

- `PASS`：不接管，继续询问低优先级规则或原版逻辑。
- `SOLID`：像 spark 版本一样把另一名玩家当实体墙，真正阻挡移动；只在两个玩家已经重叠时保留原版轻微推挤，用于解卡。
- `VANILLA_PUSH`：恢复原版 MC 玩家手感，可穿过但仍有轻微推挤。
- `NO_COLLISION`：完全无碰撞、无推挤，像空气一样穿过。

Wathe 默认规则仍受 `/wathe:playerCollision` 和 `/wathe:startnoCollision` 控制：对局运行中、碰撞开关开启、开局免碰撞结束、双方都是局内存活玩家时返回 `SOLID`；开局免碰撞窗口内返回 `VANILLA_PUSH`；其它情况交回原版。

## 管理员与玩家指令

大多数 `/wathe:*` 指令要求 OP 权限等级 2。当前源码已经取消 supporter 二次限制，因此管理员和控制台可直接调试。

| 指令 | 作用 |
| --- | --- |
| `/wathe:start` | 开始当前世界的对局 |
| `/wathe:stop` | 停止当前对局，走正常结算 / 清理流程 |
| `/wathe:stop force` | 强制停止 |
| `/wathe:setmode <mode>` | 切换当前世界默认游戏模式 |
| `/wathe:setTimer <time>` | 设置对局倒计时 |
| `/wathe:setMoney <players> <amount>` | 设置玩家金币 |
| `/wathe:setTaskMoney <players> <amount>` | 设置玩家任务币余额 |
| `/wathe:setkiller <count>` | 固定每局杀手数量，`-1` 恢复比例分配 |
| `/wathe:forceRole killer <players>` | 强制某些玩家成为杀手位 |
| `/wathe:forceRole vigilante <players>` | 强制某些玩家成为义警位 |
| `/wathe:gameSettings help` | 查看游戏设置帮助 |
| `/wathe:gameSettings weights check` | 查看权重状态 |
| `/wathe:gameSettings weights reset` | 重置权重 |
| `/wathe:gameSettings set weights <true|false>` | 开关权重系统；只切换是否读取历史，不会清空账本 |
| `/wathe:gameSettings set autoStart <...>` | 设置自动开局 |
| `/wathe:gameSettings set backfire <chance>` | 设置开枪反噬概率 |
| `/wathe:gameSettings set roleDividend killer <value>` | 设置杀手比例分母；新世界默认 6，旧世界保留已保存的分母 |
| `/wathe:gameSettings set roleDividend vigilante <value>` | 设置义警比例分母 |
| `/wathe:gameSettings killerEconomy check` | 按当前准备区人数预览杀手开局补贴 |
| `/wathe:gameSettings killerEconomy preview <players>` | 按指定人数预览，不发金币、不消费调试余数 |
| `/wathe:gameSettings killerEconomy coinsPerRemainder <coins\|reset>` | 设置每余 1 人的金币补贴（按世界保存，0 关闭，`reset` 恢复默认 10） |
| `/wathe:gameSettings killerEconomy remainder <players\|auto>` | 覆盖下一场 Murder / Harpy 的余数（0 至分母减 1），或恢复自动取余 |
| `/wathe:gameSettings set bounds <true|false>` | 开关旁观者限制在游戏区 |
| `/wathe:mapVariables help` | 查看地图变量帮助 |
| `/wathe:mapVariables set gameModeAndMapEffect <mode> <effect>` | 设置地图默认模式和效果 |
| `/wathe:mapVariables set spawnPosition` | 设置大厅出生点为当前位置 |
| `/wathe:mapVariables set spectatorSpawnPosition` | 设置旁观出生点 |
| `/wathe:mapVariables set readyArea ...` | 设置准备区 |
| `/wathe:mapVariables set playAreaOffset ...` | 设置游戏区偏移 |
| `/wathe:mapVariables set playArea ...` | 设置游戏区域 |
| `/wathe:mapVariables set resetTemplateArea ...` | 设置地图重置模板区域 |
| `/wathe:mapVariables set resetPasteOffset ...` | 设置模板粘贴偏移 |
| `/wathe:setVisual snow <true|false>` | 开关雪粒子 |
| `/wathe:setVisual fog <true|false>` | 开关雾 |
| `/wathe:setVisual hud <true|false>` | 开关列车 HUD |
| `/wathe:setVisual trainSpeed <value>` | 设置列车速度 |
| `/wathe:setVisual time <day|night|sundown>` | 设置全服视觉时间 |
| `/wathe:setVisual resetMapEffects` | 重置地图视觉效果 |
| `/wathe:lockToSupporters <true|false>` | 原 supporter 锁指令，当前源码实际始终不锁 |
| `/wathe:moodEffectDeath <true|false|check>` | 开关心情归零死亡 |
| `/wathe:setMood <0-1> [players]` | 设置自己或指定玩家的心情值 |
| `/wathe:moodStaminaPenalty` | 查看中等 / 低落心情体力惩罚开关状态 |
| `/wathe:moodStaminaPenalty mid <true|false>` | 开关中等心情体力惩罚 |
| `/wathe:moodStaminaPenalty depressive <true|false>` | 开关低落心情体力惩罚 |
| `/wathe:moodTask list` | 列出当前注册的心情任务 id |
| `/wathe:moodTask assign <task> [player]` | 指定发放某个心情任务，不写玩家时默认自己 |
| `/wathe:moodTask remove <task> [player]` | 只移除某个心情任务，不加心情、不触发任务完成 |
| `/wathe:moodTask complete <task> [player]` | 按完成流程完成某个心情任务，会加心情并触发任务完成 API |
| `/wathe:moodTaskSettings` | 查看多任务心情设置 |
| `/wathe:moodTaskSettings drainMultiplier <true|false>` | 开关按任务数量倍数扣除心情 |
| `/wathe:moodTaskSettings spawnMode <threshold|random>` | 切换固定心情阈值或随机事件发放模式 |
| `/wathe:moodTaskSettings maxSlots <数量>` | 设置最大任务槽位，最低为 1，默认 3 |
| `/wathe:moodTaskSettings stuckCleanup <true|false>` | 开关卡死任务自动清理，关闭期间保留已有累计值 |
| `/wathe:allowjump <true|false|check>` | 开关局内存活玩家跳跃 |
| `/wathe:extrajumpspeed [非负小数]` | 查询或设置所有局内存活玩家共用的疾跑起跳额外水平速度，默认 `0.0` |
| `/wathe:playerCollision <true|false|check>` | 开关局内存活玩家碰撞 |
| `/wathe:startnoCollision <seconds|check>` | 设置开局无碰撞保护时间 |
| `/wathe:startPlayerCount [players]` | 查询或设置当前游戏模式准备区达到多少玩家后允许开局 |
| `/wathe:startPlayerCount mode <gameMode> [players]` | 查询或设置指定游戏模式的开局人数 |
| `/wathe:startPlayerCount list` | 列出所有已注册游戏模式的开局人数 |
| `/wathe:setGradualReset <true|false|check>` | 开关渐进式地图重置 |
| `/wathe:setDifferentialReset <true|false|check>` | 开关渐进式重置的差异扫描子模式，默认开启 |
| `/wathe:gamemode <player> <mode> [specialAlive]` | 调试用：切换玩家原版游戏模式，并可标记 Wathe 玩法存活 |
| `/wathe:taskPoints reload` | 重扫任务点并广播 |
| `/wathe:taskPoints refresh` | 广播当前任务点缓存 |
| `/wathe:taskPoints autoRefresh <true|false|check>` | 开关开局自动重扫任务点 |
| `/wathe:blackout trigger` | 调试用：立即触发停电 |
| `/wathe:blackout restore` | 调试用：立即恢复电力并清理停电黑幕 / 药水 |
| `/wathe:blackout overlay [0-100]` | 查看或设置停电黑幕不透明度，0 为关闭，100 为完全不透明 |
| `/wathe:blackout potionEffects [true|false]` | 查看或开关停电期间 Wathe 统一发放的夜视 / 失明 |
| `/wathe:debugDisguise set <targets> <appearance> permanent` | 管理员调试：让指定玩家永久显示为目标玩家的外观和准心名字 |
| `/wathe:debugDisguise set <targets> <appearance> seconds <seconds>` | 管理员调试：让指定玩家限时显示为目标玩家，按现实时间秒数倒计时 |
| `/wathe:debugDisguise setAll <appearance> permanent` | 管理员调试：让所有玩家永久显示为目标玩家 |
| `/wathe:debugDisguise setAll <appearance> seconds <seconds>` | 管理员调试：让所有玩家限时显示为目标玩家 |
| `/wathe:debugDisguise clear <targets>` | 解除指定玩家的调试变形；存在全局规则时，这些玩家会排除全局变形并恢复原貌 |
| `/wathe:debugDisguise clearAll` | 解除所有调试变形、全局规则和全局排除 |
| `/wathe:debugDisguise list` | 查看当前有效的全局/单人调试变形及剩余时间 |
| `/wathe:debugBodyDisguise set <owners> <appearance> permanent` | 管理员调试：让指定死者的尸体永久显示为目标玩家的尸体外观 |
| `/wathe:debugBodyDisguise set <owners> <appearance> seconds <seconds>` | 管理员调试：让指定死者的尸体按现实时间限时显示为目标玩家 |
| `/wathe:debugBodyDisguise setAll <appearance> permanent` | 管理员调试：让所有尸体永久显示为目标玩家的尸体外观 |
| `/wathe:debugBodyDisguise setAll <appearance> seconds <seconds>` | 管理员调试：让所有尸体按现实时间限时显示为目标玩家 |
| `/wathe:debugBodyDisguise clear <owners>` | 解除指定死者尸体的调试变形；存在全局规则时，这些尸体会排除全局变形 |
| `/wathe:debugBodyDisguise clearAll` | 解除所有尸体调试变形、全局规则和全局排除 |
| `/wathe:debugBodyDisguise list` | 查看当前有效的尸体全局/单人调试变形及剩余时间 |
| `/wathe:debugIdentity set <targets> <identity> permanent` | 管理员调试：让指定玩家的 Tab 名/头像和旁观按钮名永久显示为目标玩家 |
| `/wathe:debugIdentity set <targets> <identity> seconds <seconds>` | 管理员调试：让指定玩家的 Tab 名/头像和旁观按钮名按现实时间限时显示为目标玩家 |
| `/wathe:debugIdentity setAll <identity> permanent` | 管理员调试：让所有玩家永久使用目标玩家的 Tab/旁观显示身份 |
| `/wathe:debugIdentity setAll <identity> seconds <seconds>` | 管理员调试：让所有玩家限时使用目标玩家的 Tab/旁观显示身份 |
| `/wathe:debugIdentity clear <targets>` | 解除指定玩家的 Tab/旁观身份伪装；存在全局规则时排除全局伪装 |
| `/wathe:debugIdentity clearAll` | 解除所有 Tab/旁观身份伪装规则 |
| `/wathe:debugIdentity list` | 查看当前有效的 Tab/旁观身份全局/单人伪装及剩余时间 |
| `/wathe:debugChatIdentity set <targets> <identity> permanent` | 管理员调试：让指定玩家的聊天栏发送者名称永久显示为目标玩家，聊天气泡仍归真实发送者 |
| `/wathe:debugChatIdentity set <targets> <identity> seconds <seconds>` | 管理员调试：让指定玩家的聊天栏发送者名称按现实时间限时显示为目标玩家 |
| `/wathe:debugChatIdentity setAll <identity> permanent` | 管理员调试：让所有玩家永久使用目标玩家的聊天栏显示名称 |
| `/wathe:debugChatIdentity setAll <identity> seconds <seconds>` | 管理员调试：让所有玩家限时使用目标玩家的聊天栏显示名称 |
| `/wathe:debugChatIdentity clear <targets>` | 解除指定玩家的聊天栏身份伪装；存在全局规则时排除全局伪装 |
| `/wathe:debugChatIdentity clearAll` | 解除所有聊天栏身份伪装规则 |
| `/wathe:debugChatIdentity list` | 查看当前有效的聊天栏身份全局/单人伪装及剩余时间 |
| `/wathe:debugReplayIdentity set <targets> <identity> permanent` | 管理员调试：让指定玩家后续回放事件中的名字永久显示为目标玩家 |
| `/wathe:debugReplayIdentity set <targets> <identity> seconds <seconds>` | 管理员调试：让指定玩家后续回放事件中的名字按现实时间限时显示为目标玩家 |
| `/wathe:debugReplayIdentity setAll <identity> permanent` | 管理员调试：让所有玩家后续回放事件中的名字永久显示为目标玩家 |
| `/wathe:debugReplayIdentity setAll <identity> seconds <seconds>` | 管理员调试：让所有玩家后续回放事件中的名字限时显示为目标玩家 |
| `/wathe:debugReplayIdentity clear <targets>` | 解除指定玩家的回放身份伪装；存在全局规则时排除全局伪装 |
| `/wathe:debugReplayIdentity clearAll` | 解除所有回放身份伪装规则 |
| `/wathe:debugReplayIdentity list` | 查看当前有效的回放身份全局/单人伪装及剩余时间 |
| `/wathe:mapvoting restart` | 重新开始地图投票 |
| `/wathe:mapvoting onlyop <true|false>` | 是否只允许 OP 投票 |
| `/wathe:mapvoting randommapcount <count>` | 每轮随机候选地图数量 |
| `/wathe:mapvote` | 管理员重新发起投票，等同于 `/wathe:mapvoting restart` |
| `/wathe:giveRoomKey <players> <roomName>` | 给玩家指定房间钥匙 |
| `/instinct key toggle|hold|check` | 设置本能键为开关 / 长按模式，或查看当前模式 |

`UpdateDoorsCommand` 源码存在，但在 `Wathe.java` 中注册被注释掉了，所以 `/wathe:updateDoors` 当前不会出现在游戏里。

HarpyModLoader 也注册了一组无命名空间的调试指令，主要给 modded murder 和扩展职业使用：

| 指令 | 作用 |
| --- | --- |
| `/listRoles` | 列出当前可识别职业，长列表直接发给管理员，不依赖 `sendCommandFeedback` |
| `/setEnabledRole <role> <true|false>` | 开关某个扩展职业随机生成；不会阻止管理员显式 `/forceRole` |
| `/setEnabledModifier <modifier> <true|false>` | 开关某个扩展词条随机生成 |
| `/forceRole <player>` | 查询玩家下一局被强制指定的扩展职业 |
| `/forceRole <player> <role>` | 强制玩家下一局成为指定扩展职业；只影响下一次 Harpy 开局，开局后会清空队列 |
| `/forceModifier <player> <modifier>` | 强制玩家下一局获得指定扩展词条；开局后会清空队列 |
| `/setRole <player> <role>` | 局内调试转职，默认等同 `reset` 模式 |
| `/setRole <player> <role> reset` | 硬重置转职：清旧职业和词条、触发扩展重置、保留 Wathe 本局钥匙和信件、不播放结算、不传送出游戏区，然后发新职业物品和欢迎公告 |
| `/setRole <player> <role> state` | 状态转职：清旧职业物品并触发扩展重置，但保留心情任务、金币、毒药、体力、便签等 Wathe 本局进度，并保留/重广播当前词条 |
| `/setRole <player> <role> soft` | 轻量转职：只通知旧职业移除并写入新职业，适合只想快速切身份的窄调试 |
| `/roleWeights` 或 `/roleWeights list all` | 查询在线玩家和已有离线记录的完整权重账本 |
| `/roleWeights list online` | 只查询当前在线玩家权重 |
| `/roleWeights list stored` | 只查询已经存储的历史权重记录 |
| `/roleWeights enabled <true|false>` | 开关全服务器的权重系统；不会自动清空历史 |
| `/roleWeights reset all` | 清空所有已保存权重和调试覆盖 |
| `/roleWeights reset online` | 清空当前世界在线玩家权重 |
| `/roleWeights reset storedOffline` | 清空有权重记录但当前不在线的玩家 |
| `/roleWeights reset player <players>` | 清空指定在线玩家权重 |
| `/roleWeights reset uuid <uuid>` | 按 UUID 清空某个离线或在线玩家权重 |
| `/roleWeights set player <player> faction <civilian|vigilante|killer|neutral> <weight>` | 覆盖指定玩家某阵营的调试权重，范围 `0.0` 到 `10000.0` |
| `/roleWeights set player <player> role <role> <weight>` | 覆盖指定玩家某具体职业的调试权重；优先于阵营覆盖 |
| `/roleWeights clearOverride player <players>` | 清除指定玩家的调试覆盖权重，但保留历史次数 |
| `/roleWeights preview faction <civilian|vigilante|killer|neutral>` | 预览当前在线玩家在某阵营上的实时抽取权重和百分比，不消耗、不记录 |
| `/roleWeights preview role <role>` | 预览某个具体职业的实时替换权重和百分比 |

权重查询和预览同样直接 `sendMessage` 给执行者，服务器关闭 command feedback 时管理员也能看到完整报告。`/forceRole` 会通过开局最终职业计入下一局权重；`/forceModifier` 只强制词条，不直接改变职业权重；`/setRole` 是局内调试工具，不会把调试转职写进开局分配历史。

### 杀手开局经济补贴

原版 Murder 与 Harpy 模式在最终职业和初始余额设置完成后，用 `实际参赛人数 % 杀手比例分母` 算余数。每余一人给每名最终杀手阵营玩家追加默认 10 金币，不改变杀手名额，不覆盖职业自己的初始余额。分母为 6 时，7 人局普通杀手从 120 加到 130、扒手从 50 加到 60；12 人局有两个自然杀手位且不额外发金币。调试余数只用于下一场适用模式，不写入存档。

## 数据生成、资源和语言

Datagen 入口是 `WatheDatagen`，相关类包括：

- `WatheModelGen`
- `WatheLangGen`
- `WatheItemTagGen`
- `WatheBlockTagGen`
- `WatheBlockLootTableGen`

资源文件集中在 `src/main/resources/assets/wathe`：

- `textures/item`：物品贴图；
- `textures/entity`：实体 / 方块实体贴图；
- `textures/particle`：粒子贴图；
- `lang/*.json`：多语言文本；
- `sounds.json`：音效声明；
- `particles/*.json`：粒子声明。

中文语言文件是 `assets/wathe/lang/zh_cn.json`。

## 当前源码里的重要自改点

这部分是为了让后来维护的人快速知道“这里不是原版 Wathe 行为”。

1. supporter 指令限制已放开：`executeSupporterCommand` 只依赖 OP 权限。
2. `GameWorldComponent.isLockedToSupporters()` 始终返回 `false`，服务器不会真的锁 supporter。
3. 游戏模式开局人数已按模式分开：Murder 默认 6 人、Harpy modded 默认 6 人、Discovery 默认 1 人、Loose Ends 默认 2 人；各模式硬性最低人数和默认门槛都集中在 `GameConstants`，并可用 `/wathe:startPlayerCount` 按模式动态调整。
4. 新增或强化了 `Faction` 阵营语义，避免扩展职业继续混用 `isInnocent` 和 `canUseKiller`。
5. 义警左轮延后到最终职业确定后发放，避免扩展义警替换后仍拿到原版左轮。
6. 地图投票支持跨维度晚加入玩家回拉，避免玩家出生在错误世界。
7. 对局记录在所有开局扩展监听器跑完后才锁定初始职业快照，避免扩展职业开局二次赋职被误记成局中转职。
8. 死亡回放支持额外 NBT，并保留旧 `killPlayer` 方法体兼容旧 mixin。
9. 心情系统支持多任务并行、卡死任务自动清理、外部掉心情倍率和保护时间。
10. 任务点系统可扫描地图内实际任务点，并在客户端透视显示。
11. 商店系统改成 `ShopApi`，职业商店、商品修改、统一扣款和回放都走公开入口。
12. 胜利系统改成 `VictoryApi`，独立胜利、保活、共胜不必再 mixin Murder 模式。
13. 本能系统改成 `InstinctApi`，扩展职业可注册自己的可用性和描边颜色。
14. 通用屏幕 HUD 改成 `HudOverlayApi`，扩展职业的右下角状态、全屏遮罩和狙击镜可以统一接入，并默认按 Wathe 存活定义过滤。
15. 停电机制改成 `BlackoutApi`，黑幕、夜视/失明、恢复电力和停电时长都由 Wathe 本体统一同步，扩展只注册规则。
16. 玩家跳跃、碰撞、开局无碰撞、心情死亡、渐进式重置都可用指令动态配置。
17. 玩家之间的物理碰撞改成 `PlayerCollisionApi`，Wathe 默认硬阻挡、原版推挤可穿过、完全无碰撞无推挤三种模式都可由扩展按优先级覆盖。
18. 玩家体力已经迁到 `PlayerStaminaComponent`，移动速度和心情惩罚也已经公开化；扩展不需要再 shadow `PlayerEntity` 的输入字段或重写 `travel/jump/getMovementSpeed`。
19. 职业分配权重改成统一账本：按阵营和具体职业记录历史、连续次数和调试覆盖；权重默认开启，开关不会自动清空历史，查询和预览命令不依赖 command feedback。
20. Harpy 扩展职业 / 词条分配规则改成公开 API：互斥、单向排斥、绑定生成、词条与职业绑定/排斥、公告前强制配对都走 `org.agmas.harpymodloader.api.assignment`，扩展不应再 mixin Harpy 分配方法。
21. Harpy `/setRole` 是局内调试转职指令，默认 `reset`；它不会传送玩家、不会播放结算音效，会保留 Wathe 本局钥匙和信件，并在转职后重新发送开局欢迎公告。
22. 默认匕首冷却已改为 `KnifeCooldownApi` 流水线，扩展可按攻击者、目标和对局状态组合修正，不再需要注入匕首网络包接收器。
23. 普通掉落物拾取已改为 `ItemPickupApi` 优先级判定链，扩展可明确拒绝或覆盖 Wathe 默认枪械限制，原版拾取副作用和 Wathe 回放仍统一保留。
24. 匕首目标/服务端命中已改为 `KnifeAttackApi`，手雷模式/爆炸已改为 `GrenadeApi`；扩展可处理非玩家目标、假爆炸和无声爆炸，不再注入 `KnifeItem`、`KnifeStabPayload.Receiver`、`GrenadeThrowModePayload.Receiver` 或 `GrenadeEntity#onCollision`。
25. 临时控制/代理身体的参与权限可通过 `PlayerParticipationApi` 分开解析有效职业、胜负席位、商店、心情、相机与任务归属；代理死亡用 `DeathContext.markProxyDeath()` 抑制默认真实淘汰副作用；结算快照和任意停局分别有 `GameEvents.BEFORE_ROUND_END_SNAPSHOT` / `BEFORE_GAME_STOP` 收尾边界。

## 新扩展职业的推荐接入顺序

如果你要写一个新的职业扩展 Mod，推荐按这个顺序做：

1. 在扩展 Mod 初始化时用 `WatheRoles.registerCivilianRole` / `registerKillerRole` / `registerNeutralRole` 注册职业。
2. 如果职业需要专属商店，用 `ShopApi.registerRoleShop` 或 `registerShopModifier`。
3. 如果职业需要金币 HUD / 被动收入，用 `EconomyApi` 注册。
4. 如果职业需要新增心情任务，用 `MoodTaskApi.registerTask` 注册 `MoodTaskDefinition`；专属任务默认只指定发放，只有明确需要普通随机出现时才启用随机池。
5. 如果职业需要主动给玩家追加心情任务，用 `MoodTaskApi.assignTask`、`assignRandomTasks` 或 `fillRandomTaskSlots`。
6. 如果职业需要阻止 Wathe 自动刷任务、阻止外部随机发放或阻止指定发放，用 `MoodTaskApi.registerAssignmentRule`；不要等任务出现在 HUD 后再 tick 删除。
7. 如果职业需要任务点透视，用 `MoodTaskPointApi.registerTaskPoint` 和 `registerScanHandler`，并把任务点 id 绑定到任务定义。
8. 如果职业和任务完成有关，用 `TaskCompletionApi.AFTER_TASK_COMPLETE`、任务收益 provider、任务收入规则或 `MoodTaskApi.registerCompletionRule`。
9. 如果职业改变胜负，用 `VictoryApi.registerRule`。
10. 如果职业需要本能透视，用 `InstinctApi.registerAvailability` 和 `registerHighlight`。
11. 如果职业需要普通屏幕 HUD，用 `HudOverlayApi.registerAliveRole`；准心图标和准心下方小进度条用 `CrosshairHudApi`；准心名字、实体名牌或准心附近提示用 `RoleNameHudApi`。
12. 如果职业需要记录技能，用 `GameRecordManager.recordSkillUse` / `recordGlobalEvent`，再用 `ReplayRegistry` 注册格式器。
13. 如果职业会伪装、换皮、伪尸体，用 `PlayerAppearanceApi` / `BodyAppearanceApi`。
13. 如果职业会让旁观 / 创造玩家仍参与胜负，用 `PlayerLifeStateApi` 授权，并在清理时撤销。
14. 如果职业或词条要改变玩家之间的物理碰撞，用 `PlayerCollisionApi.registerRule(...)`，不要再新增 Entity / EntityView / LivingEntity 的碰撞 mixin。
15. 如果职业或词条要影响 Harpy 开局生成规则，用 `RoleAssignmentApi` / `ModifierAssignmentApi` 注册互斥、绑定或生命周期回调；按职业/词条拆小类，再由扩展 bootstrap 聚合初始化。

一个最小的独立胜利规则示例：

```java
VictoryApi.registerRule(MyMod.id("victory/my_role"), VictoryApi.DEFAULT_PRIORITY, context -> {
    List<ServerPlayerEntity> winners = context.alivePlayers().stream()
            .filter(player -> context.gameWorld().isRole(player, MY_ROLE))
            .toList();

    if (winners.size() == 1 && context.alivePlayers().size() == 1) {
        return VictoryApi.VictoryResult.customWin(CustomVictory.of(
                MY_ROLE.identifier(),
                MY_ROLE.color(),
                winners
        ));
    }

    if (!winners.isEmpty() && context.hasVanillaWinner()) {
        return VictoryApi.VictoryResult.keepRunning();
    }

    return VictoryApi.VictoryResult.pass();
});
```

## 维护建议

- 优先使用 `api` 包里的公开入口，尽量减少对 `game`、`cca` 内部字段的 mixin 注入。
- 新增心情任务时注册 `MoodTaskDefinition`，不要再往 `PlayerMoodComponent.Task` 追加 enum；旧 enum 只保留给 Wathe 内置任务和旧扩展兼容。
- 新增回放事件时同时考虑记录字段、格式器和翻译键。
- 新增货币或商店价格时，优先阅读 `README_SHOP_CURRENCY_API.md`。
- 新地图优先从 `map_datapack_template` 复制，再用 `/wathe:mapVariables` 配置坐标。
- 普通职业 HUD 不要新增 `InGameHud` / `CrosshairRenderer` / `RoleNameRenderer` mixin；优先用 `HudOverlayApi`、`CrosshairHudApi`、`RoleNameHudApi`，并删除已被 API 替代的旧 mixin 配置。
- 涉及胜负、死亡、复活、旁观 / 创造存活状态时，务必统一使用 `GameFunctions.isPlayerAliveAndSurvival(...)` 和 `PlayerLifeStateApi`，不要只看原版 `isSpectator()`。
- 涉及职业阵营时，优先使用 `role.getFaction()` 或 `GameWorldComponent.isFaction(...)`。

这份 README 主要说明 Wathe 本体。具体扩展职业的玩法细节，应在各自扩展工程中继续补充单独文档。

### 疯魔模式公开 API

疯魔 profile、护盾、临时物品、加时、最低冷却和可恢复暂停的完整接入说明见
`README_PSYCHO_MODE_API.md`。新增接口包括 `PsychoModeProfile.Builder#cooldownItem`、
`PsychoModeApi.addRemainingTicks`、`addArmourLayers`、`ensureMinimumCooldown`、`pause/resume` 和 `PsychoModeState`。
扩展不得为了加时或暂停而直接写 `PlayerPsychoComponent` 字段。

### 托盘公开 API（1.3.3）

`TrayEffectHandler#replayDisplay` 为效果提供统一回放名称；Wathe 自动生成托盘放置、取物和消费句式，并以白色 `[效果名]` 显示。`TrayTakeRegistry.registerRule` 可按职业/物品覆盖背包加主手的同类物品上限，默认上限为 1。`TrayParticleRegistry.registerProvider` 可注册托盘粒子 provider，原生毒药粒子已迁移到该调度器，扩展无需再 mixin 托盘方块实体。

### 床粒子公开 API（1.3.3）

`BedEffectRegistry` 继续负责服务端床效果的放置、睡眠触发、所有者和回放；`BedParticleRegistry.registerProvider` 负责客户端床粒子。provider 通过 `BedParticleContext` 读取床效果 ID、坐标、客户端世界和观察者，按 priority 从高到低执行，返回 `true` 表示本次已经处理，返回 `false` 才继续低优先级 provider。

Wathe 原生蝎子床粒子已经迁移到默认 provider，并保留原有的杀手 / `CanSeePoison` 可见性规则和刷新概率。扩展床粒子应按职业拆分 handler 后注册，不应再注入 `TrimmedBedBlockEntity.clientTick`；该 API 只影响客户端视觉，不改变真实床效果和回放。

### 客户端输入与最终动作公开 API（1.3.3）

`ClientInputApi` 统一提供 KeyBinding、键盘、鼠标按钮、滚轮、输入 tick 维护，以及攻击、使用、
选取方块和持续挖掘最终动作规则。扩展使用有优先级的 `PASS / ALLOW / BLOCK` 链接入；需要自行
完成自定义攻击时可返回 `ActionResult.handled(...)`。按键残留清理和真实物理键读取也由该 API
提供，扩展不应再 mixin `KeyBinding` 私有字段或 `MinecraftClient` 动作方法。完整说明见
`README_CLIENT_INPUT_API.md`。

世界级数据若必须早于新局职业分配清理，使用 `GameEvents.ON_BEGIN_INITIALIZE`；玩家级 Harpy
扩展状态继续使用 `ResetPlayerEvent`，避免重复公开同义 reset 接口。

### RoleNameHud 动态附加行（1.3.4）

`RoleNameHudApi.registerAdditionalLine(id, priority, provider)` 用于注册准心名字区域的动态
附加信息。provider 返回 `RoleNameHudApi.AdditionalLine`，只描述文字、RGB 颜色、相对缩放和
`Placement.ABOVE_ROLE_DETAILS` / `Placement.ABOVE_NAME` / `Placement.BELOW_COHORT`，不应直接操作矩阵或猜测 Y 坐标。

Wathe 会统一绘制职业详情、阵营、名字、杀手同伙，再绘制 `BELOW_COHORT` 行；`ABOVE_NAME`
行会从玩家名字向上排列。多家扩展同时注册时会按 priority 稳定排序并自动增加行距，因此
不会出现同伙提示与职业附加提示重叠。旧 `registerExtraHud` 仍保留兼容，但新增准心信息应优先
使用动态附加行接口。涉及 Wathe API 的扩展必须先构建 Wathe，再替换依赖 jar 后构建下游工程。

### 非存活观察者身份和尸体透视覆盖

客户端公开入口为 `dev.doctor4t.wathe.api.client.appearance.ObserverRoleDisplayApi`。

- `registerPlayerDisplay(id, priority, handler)` 注册观察者显示身份。上下文提供观察者、目标实体和默认职业，返回 `PlayerDisplay(role, detailsSourceUuid)`，分别决定职业名/色/阵营和身体词条资料来源。
- `registerBodyColor(id, priority, handler)` 注册尸体透视显示色。上下文包含观察者、尸体和默认颜色，返回 24 位 RGB，负值表示隐藏描边。
- 两类规则均按 priority 降序、同优先级后注册优先执行，同 id 替换，返回 null 继续后续规则。
- 解析入口统一采用 `GameFunctions.isPlayerSpectatingOrCreative(viewer)`。具有特殊存活授权的旁观玩家继续使用存活视角。

Harpy 玩家观察者本能和 Wathe 尸体观察者本能使用 `OBSERVER_INSTINCT_PRIORITY`，其内部再询问显示 API。扩展可以用常规 priority 登记临时身体身份。尸体入口检查本能开关，最终描边经过 `TargetVisibilityApi` 可见性判定。

`RoleNameHudApi.TargetLineContext` 新增 `detailsSourceUuid()`，三参数构造入口继续可用。职业详情和阵营行使用统一解析后的职业，Harpy 使用资料来源 UUID 组织 `职业[词条][词条]`。provider 应仅读取同步数据。

NoellesRoles 灵媒在接管阶段返回灵媒职业和灵媒 UUID。原尸体透视色由灵媒接受召唤前的真实分配职业冻结，写入该尸体的专用显示色组件，并随尸体 NBT 和回溯保存。验尸信息沿用 Wathe 的死亡时快照。

更新该 API 后，按 Wathe、HarpyModLoader、NoellesRoles 的顺序构建和传递非 sources jar，再验证相关下游扩展。


## 首次进世界与循环环境音

如果只在启动客户端后第一次进存档或服务器时听到短促的多曲叠音，先检查环境音的注册入口。Ratatouille 1.4.3 的 `BackgroundAmbience.tryStarting` 在声音实例为空时会跳过播放条件。它以音量系数 1 创建循环，到声音 tick 才按条件调整音量。断线后注册对象仍在，单纯重进容易漏掉问题。

| 场景 | 客户端接入方式 |
| --- | --- |
| 普通疯魔和扩展职业 | 在 profile 指定 `backgroundSound(sound, true)`，客户端初始化调用 [PsychoModeClientApi.registerBackgroundAmbience](src/main/java/dev/doctor4t/wathe/api/client/psycho/PsychoModeClientApi.java)。保留按声音 ID 去重、活跃 profile 匹配和全场音乐让位。 |
| 列车内外或有独立优先条件的循环音 | 初始化时调用一次 [BackgroundAmbienceApi.register(sound, condition, fadeTicks)](src/main/java/dev/doctor4t/wathe/api/client/sound/BackgroundAmbienceApi.java)。条件只读当前玩家和世界，渐变时长以游戏刻计。示例见 [WatheClient](src/main/java/dev/doctor4t/wathe/client/WatheClient.java)。 |

两个入口都会在第一次创建声源前检查条件。条件暂不满足时保留注册，下一刻继续判断。切换世界时，列车音直接读取当前世界的对局状态和车速，避免沿用旧缓存。加入已有疯魔的对局时，收到有效状态后即可正常播放。

复测要完全退出客户端再启动，在加载世界前监听声音请求。整合包副本中，无人疯魔、列车静止时首次进入的 7 条疯魔和 2 条列车音请求由 9 条降至 0 条。还需验证正常激活、音乐让位与恢复、列车内外切换和资源重载。详见 [疯魔背景音乐接入](README_PSYCHO_MODE_API.md#客户端背景音乐)。

## 可疾跑失明、疯魔音乐让位与延迟复活

- 失明仍由服务端发放并同步。客户端用 `BlindnessSprintApi.registerRule(id, priority, rule)` 读取实际失明及其同步来源，自有失明可返回 `ALLOW`。同 ID 替换旧规则，高优先级先执行。`PASS` 继续判定，`BLOCK` 保留失明起跑限制。雾效、体力与其它起跑条件沿用原流程。
- 全场时刻用 `PsychoModeClientApi.registerBackgroundSuppression(id, predicate)` 让位疯魔背景音乐。任一规则生效就停止已经登记的疯魔环境声并禁止重启。解除后由仍生效的 profile 恢复，服务端疯魔、护盾和视觉继续运行。
- 延迟复活可在死亡确认阶段调用 `DeathContext.requireBody()` 请求生成标准尸体，并用 `retainItemOnDeath(item)` 保留本次默认掉落中的指定物品。代理死亡继续跳过尸体与掉落。查看与交互使用 `TargetVisibilityApi` 分别控制。
- `PlayerParticipationApi.canChangeCamera` 同时约束原版旁观左键、潜行退出和旁观传送包。扩展显式调用 `setCameraEntity` 绑定与还原镜头。

## 门碰撞与体力消耗倍率

- [门组与按玩家放行](README_DOOR_API.md)说明 `DoorApi` 和 `DoorCollisionApi`。扩展可选择性允许玩家穿过 Wathe 门、原版类型门、活板门和栅栏门。
- [体力 API](README_STAMINA_API.md)说明 `PlayerStaminaApi.registerConsumptionMultiplier(...)`。疾跑、低心情走路和扩展正常消耗使用同一套倍率解析。
