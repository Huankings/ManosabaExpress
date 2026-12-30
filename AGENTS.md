# Wathe / Harpy / 扩展职业通用开发说明

本文件是当前这套 Wathe 自改源码与多个扩展职业 Mod 的通用协作规则。后续接到“新增功能、修 bug、接口公开化、扩展职业接入、编译联调”等任务时，先按这里的路径和流程读源码，再决定修改范围。

## 当前有效路径

旧 txt 中出现过的 `C:\Users\Huancat\Desktop\...`、旧版 `Wathe - 副本1 - 副本`、旧 `KinsWathe1.6.3` 等路径只作为历史语境；除非用户明确要求参考旧版，否则以后以本文件下面的路径为准。

| 项目 | 路径 | 用途                                                                                   |
| --- | --- |--------------------------------------------------------------------------------------|
| Wathe 当前主工程 | `D:\哈比快车最新源码\wathe\Wathe - 副本1` | MC 1.21.1 Fabric 类狼人杀玩法本体，优先在这里做公共 API 和核心机制。                                        |
| Wathe 隔离测试副本 | `D:\WatheBootQA-1226` | 后续整合包联调默认使用这里。先读 [测试实例路径与复跑说明](README_BOOT_TEST_INSTANCES.md)，按测试目的选择实例。 |
| Wathe 需求 txt | `D:\哈比快车最新源码\wathe\txt要求` | 用户历史需求、最近提示词和复盘材料。                                                                   |
| 通用提示词目录 | `D:\哈比快车最新源码\wathe\txt要求\开发通用模板提示词` | 放后续可复用的简化提示词。                                                                        |
| HarpyModLoader | `D:\哈比快车最新源码\harpymodloader\HarpyModLoader1` | 加载扩展职业、替换职业池、强制职业、权重和词条分配。                                                           |
| NoellesRoles | `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1` | 大型扩展职业源码，Yarn 命名，很多 Wathe API 接入示例。                                                  |
| kinssaba | `D:\哈比快车最新源码\kinswathe\kinssaba` | KinsWathe 自改扩展职业源码，Yarn 命名，包含商店、经济、词条、本能和 RoleName HUD 示例。                           |
| StarryExpress | `D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2` | 仅提供指南书 / 图鉴和装饰内容；角色与词条玩法已迁移到 NoellesRoles。源码采用 Mojang 官方映射，构建必须在工程根目录执行。gradle使用路径"D:\gradle-9.4.1" |

## 接任务时的固定流程

1. 先读用户本次需求；如果用户明确说“先不修改源码 / 先分析方案”，本轮只分析方案，不改文件。
2. 读取相关 txt，尤其是用户点名的 txt；如果需求属于最近类似改动，也用 `rg` 在 `D:\哈比快车最新源码\wathe\txt要求` 里找同类材料。
3. 读取当前工程 README、`build.gradle`、`gradle.properties`、`fabric.mod.json` 和相关源码入口。不要只靠历史提示词或记忆判断。
4. 用 `rg` 搜类名、方法名、物品 id、mixin 名、翻译 key、回放事件 id，再定位最小修改范围。
5. 能用 Wathe 公开 API 时优先用 API，少写深层 mixin；确实要 mixin 时，条件必须尽量窄，并区分服务端 / 客户端环境。
6. 玩法数值、价格、时长、距离、体力、速度、心情惩罚等平衡参数，优先集中放进 `GameConstants` 或对应职业 `*Constants`。
7. 关键代码必须写详细中文注释，尤其是 API 接入理由、服务端 / 客户端边界、同步、回合清理、胜利仲裁、商店扣款、外观优先级这些容易误解的位置。
8. 如果改了 Wathe API，先编译 Wathe，把新 jar 放进相关扩展 `libs`，再编译受影响扩展，不能只编译单个工程就结束。
9. 如果用户提到旧会话 id，但当前无法读取到完整会话内容，不要猜；应先说明缺失并询问，或者只基于本地未提交改动和源码事实继续。
10. 需要整合包测试且用户未另指定实例时，脚本回归用 `D:\WatheBootQA-1226\client`。实机测试直接在现有 PCL 的「版本选择」里选「Wathe 启动测试副本 1226」（`D:\WatheBootQA-1226\pack\.minecraft`）。新编译的 JAR 用「Wathe-本地联调」，验证服务器下发内容用「哈比快车谋杀案自动更新包」。后者与正式游玩版同名，启动前核对目录，避免误改正式包。

V2.1.2 启动对照专用的「Wathe-A-界面基线」和「Wathe-B-启动优化」请保留成对快照。新开发继续用「Wathe-本地联调」。复测与回退先读 [启动测试副本](README_BOOT_TEST_INSTANCES.md) 和 [启动实测](README_BOOT_OPTIMIZATION.md)，区分首次映射、常规复启及自动更新耗时。

## 必读源码入口

### Wathe 本体

- `README.md`：当前自改 Wathe 的总说明。
- `README_SHOP_CURRENCY_API.md`：商店多货币、默认价格读取和扩展接入教程。
- `src/main/java/dev/doctor4t/wathe/Wathe.java`：总初始化、命令、网络包和系统注册。
- `src/main/java/dev/doctor4t/wathe/game/GameConstants.java`：核心常量、默认商店、冷却、体力、移动速度、心情惩罚、被动收入上限、任务币实验开关。
- `src/main/java/dev/doctor4t/wathe/game/GameFunctions.java`：开局、死亡、停局、地图重置、玩家存活判定。
- `src/main/java/dev/doctor4t/wathe/game/gamemode/MurderGameMode.java`：Murder 模式胜负、被动收入和循环。
- `src/main/java/dev/doctor4t/wathe/cca/GameWorldComponent.java`：对局状态、角色表、跳跃 / 碰撞 / 地图状态。
- `src/main/java/dev/doctor4t/wathe/cca/PlayerShopComponent.java`：金币、多货币余额、购买结算。
- `src/main/java/dev/doctor4t/wathe/cca/PlayerMoodComponent.java`：心情和任务完成入口。
- `src/main/java/dev/doctor4t/wathe/cca/PlayerLifeStateComponent.java`：Wathe 特殊存活授权、验尸死亡状态和本局正式死亡标记。
- `src/main/java/dev/doctor4t/wathe/api/PlayerParticipationApi.java`：临时代理参与者的有效职业、胜负资格、商店权限、心情 tick、相机目标和任务收益归属规则。
- `src/main/java/dev/doctor4t/wathe/cca/PlayerStaminaComponent.java`：玩家体力、额外体力上限修正、本局初始化标记。
- `src/main/java/dev/doctor4t/wathe/api/stamina/PlayerStaminaApi.java`：玩家体力公开 API。
- `src/main/java/dev/doctor4t/wathe/api/movement/PlayerMovementApi.java`：玩家移动速度公开 API。
- `src/main/java/dev/doctor4t/wathe/command/SetMoodCommand.java`：调试用设置玩家心情值。
- `src/main/java/dev/doctor4t/wathe/command/MoodStaminaPenaltyCommand.java`：中等 / 低落心情体力惩罚开关。
- `src/main/java/dev/doctor4t/wathe/command/ExtraJumpSpeedCommand.java`：全局疾跑起跳额外水平速度调试，默认 `0.0`。
- `src/main/java/dev/doctor4t/wathe/mixin/PlayerEntityMixin.java`：Wathe 玩家速度和体力 tick 主入口。
- `src/main/java/dev/doctor4t/wathe/mixin/LivingEntityMixin.java`：体力归零时拦截自主移动输入和跳跃。
- `src/main/java/dev/doctor4t/wathe/client/gui/StoreRenderer.java`：右上角货币和商店价格渲染。
- `src/main/java/dev/doctor4t/wathe/client/gui/CrosshairRenderer.java`：Wathe 局内准心图标、武器锁定和小进度图标渲染。
- `src/main/java/dev/doctor4t/wathe/client/gui/RoleNameRenderer.java`：准心玩家名 / 同伙提示 / 额外 HUD。
- `src/main/java/dev/doctor4t/wathe/client/gui/BlackoutOverlayRenderer.java`：Wathe 本体停电黑幕 HUD，使用服务端同步的 `WorldBlackoutComponent`，不要再让扩展监听音效计时黑幕。
- `src/main/java/dev/doctor4t/wathe/client/gui/MoodRenderer.java`、`TimeRenderer.java`：心情和时间 HUD。心情条动效、取帧和联调入口见 [心情 HUD](#心情-hud)。
- `src/main/java/dev/doctor4t/wathe/api/client/hud/*`：通用屏幕 HUD 叠加 API，扩展职业右下角状态、全屏遮罩和狙击镜优先看这里。
- `src/main/java/dev/doctor4t/wathe/api/client/tooltip/ItemTooltipApi.java`：物品多行描述、当前实际冷却读秒和动态附加文本公开 API。
- `src/main/java/dev/doctor4t/wathe/api/client/fog/FogOverrideApi.java`：客户端最终雾效 provider API，兼容原版地图雾与 Iris 标准 fog uniform。
- `src/main/java/dev/doctor4t/wathe/mixin/client/scenery/RenderSystemFogStateMixin.java`：把 Wathe 最终雾距暴露给 RenderSystem getter，供 Iris `FogUniforms` 读取。
- `src/main/java/dev/doctor4t/wathe/mixin/client/ui/InGameHudMixin.java`：Wathe 统一调度 `HudOverlayApi` 的客户端注入点，扩展侧一般不应再直接 mixin 这个类。
- 客户端菜单从 `WatheClient#onInitializeClient` 进入 `MenuTheme.register()`，界面定位见 [游戏界面开发与联调](#游戏界面开发与联调)。
- 首启与加载转场见 [加载星系](#加载星系)。局内欢迎公告、转职重播、全服混色指令和前奏漏播见 [谋杀模式欢迎公告](#谋杀模式欢迎公告)。

### Wathe API

优先检查 `src/main/java/dev/doctor4t/wathe/api` 下已有公开接口：

- 职业与阵营：`Role`、`Faction`、`WatheRoles`、`WatheGameModes`
- 临时参与身份：`PlayerParticipationApi`，组合有效职业、胜负参与、商店/被动收入、心情 tick、相机目标与任务收益归属
- 商店：`ShopApi`、`ShopPrice`、`ShopPayment`、`RoleShopProvider`、`ShopPurchaseContext`
- 经济：`EconomyApi`、`CurrencyDefinition`、`CurrencyAmount`
- 心情任务：`MoodTaskApi`、`MoodTaskDefinition`，包括任务注册、主动发放、发放前拦截、删除和完成拦截
- 心情任务点透视：`MoodTaskPointApi`、`TaskPointDefinition`、`TaskPointScanContext`
- 任务完成：`TaskCompletionApi`
- 胜利：`VictoryApi`
- 枪击 / 左轮反火 / 武器目标：`GunShotApi`、`GunShotContext`、`GunTargetContext`、`RevolverPenaltyContext`、`WeaponTargetingApi`
- 匕首目标 / 服务端命中：`KnifeAttackApi`、`KnifeTargetContext`、`KnifeTargetResult`、`KnifeStabContext`、`KnifeStabResult`
- 匕首冷却：`KnifeCooldownApi`、`KnifeCooldownContext`
- 自定义球棒：`BatAttackApi`、`BatAttackApi.HitMode`、`BatAttackApi.HitContext`。非致死球棒用 `CUSTOM`，非存活创造调试用 `DEBUG_CUSTOM` 免蓄力执行同一服务端回调。优先保留原版旁观交互，不给正常存活玩家开放调试模式。两端共用目标校验与准心，扩展自行记录命中回放。修改后先构建 Wathe 并向四个依赖工程同步非 sources jar。
- 手雷投掷模式 / 爆炸：`GrenadeApi`、`GrenadeExplosionContext`、`GrenadeExplosionResult`
- 普通掉落物拾取：`ItemPickupApi`、`ItemPickupContext`、`ItemPickupResult`
- 击杀 / 死亡阶段：`DeathApi`、`DeathContext`、`BodySpawnContext`
- 结算 / 停局边界：`GameEvents.BEFORE_ROUND_END_SNAPSHOT`、`GameEvents.BEFORE_GAME_STOP`
- 局内正式转职收尾：`GameEvents.ON_ASSIGNED_ROLE_CHANGED`，通过 `GameWorldComponent.addRole` 写入新职业后触发，临时参与身份和历史快照恢复沿用各自流程。
- 停电机制：`BlackoutApi`、`BlackoutDuration`、`BlackoutEffectContext`、`BlackoutEffectResult`
- 门组事务：`DoorApi`、`DoorApi.RepairMode`、`DoorApi.OperationResult`；完整说明见 `README_DOOR_API.md`
- 本能：`InstinctApi`
- 玩家存活：`PlayerLifeStateApi`
- 玩家体力：`PlayerStaminaApi`、`PlayerStaminaComponent`
- 有限体力免消耗：`PlayerStaminaApi.registerConsumptionRule`、`consumeStamina`（强制扣除仍用 `drainStamina`）
- 动态玩家心情类型：`dev.doctor4t.wathe.api.mood.PlayerMoodTypeApi`
- 真实心情扣减规则：`dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi`
- 结算阵营迁移：`dev.doctor4t.wathe.api.round.RoundEndFactionApi`（同时影响普通阵营个人胜负）
- 玩家移动速度：`PlayerMovementApi`
- 玩家 / 尸体可见、可选中、可交互、可攻击：`TargetVisibilityApi`
- 玩家物理碰撞：`PlayerCollisionApi`、`PlayerCollisionContext`、`PlayerCollisionMode`
- 外观：`PlayerAppearanceApi`、`BodyAppearanceApi`
- 通用屏幕 HUD：`HudOverlayApi`、`HudOverlayContext`、`HudOverlayLayer`、`HudOverlayLayout`
- 物品描述与冷却读秒：`ItemTooltipApi`
- 客户端最终雾效 / Iris 兼容：`FogOverrideApi`
- 客户端键盘、鼠标、KeyBinding、输入 tick 和最终攻击/使用动作：`ClientInputApi`；完整说明见 `README_CLIENT_INPUT_API.md`
- 准心图标 / 准心下方小进度条：`CrosshairHudApi`
- 准心名字 / 实体名牌 / 准心额外 HUD：`RoleNameHudApi`
- 玩家尸体信息快照 / 五行验尸 HUD：`PlayerBodyInfoApi`、`PlayerBodyInfoSnapshot`、`PlayerBodyHudApi`；完整说明见 `README_PLAYER_BODY_HUD_API.md`
- 心情 HUD：`MoodHudApi`
- 时间 HUD：`TimeHudApi`
- 疯魔模式：`PsychoModeApi`、`PsychoModeProfile`、`PsychoShieldContext`、`PsychoShieldResult`、客户端 `PsychoModeClientApi`
- 疯魔加时 / 增加护盾 / 暂停恢复 / 冷却图标：先读 `README_PSYCHO_MODE_API.md`；使用 `addRemainingTicks`、`addArmourLayers`、`pause/resume`、`ensureMinimumCooldown`，不要直接写疯魔组件字段。
- 手持物隐藏：`HeldItemInvisibilityApi`
- 低心情幻觉手持物：`PsychosisItemApi`（指定/随机物品、手臂姿势与 priority 覆盖）
- 背包按钮：`InventoryButtonApi`、`InventoryScreenType`、`InventoryButtonContext`、`InventoryPageState`、`InventoryPageSwitchWidget`
- 床 / 托盘 / 毒药 / 回放：`BedEffectRegistry`、`BedParticleRegistry`、`TrayEffectRegistry`、`TrayParticleRegistry`、`CanSeePoison`、`ReplayRegistry`

## 停电机制 API

## 门组机制 API（最新）

- Wathe 小门的上半格没有方块实体，双门则由两个下半格方块实体组成；扩展先用 `DoorApi.findDoor(world, clickedPos)` 解析，再对整个门组操作。
- 普通开关、永久撬开、临时锁门和修复分别使用 `DoorApi.toggle`、`pryOpen`、`jamClosed`、`repair`。不要再组合 `setBlasted`、`setJammed`、`setCloseCountdown` 和两次 `toggle`。
- 门组不变量是两侧 `OPEN` 一致，永久损坏与锁定按整组处理。`pryOpen` 最终必须整组打开且永久损坏；`jamClosed` 最终必须整组关闭且统一刷新锁定时间。
- 永久撬开优先于临时锁门。潜行开锁器不得把已撬开的门写成“损坏但关闭”；修复时才清除损坏/锁定标记。
- `DoorApi.maintainGroupInvariants` 由服务端门 tick 修复旧存档的关闭损坏门和单侧损坏门；不能删除这条自愈链路，否则旧地图会继续保留永久锁死状态。
- `RepairMode.CLOSE` 用于 NoellesRoles 工具箱与巫妖；`OPEN_THEN_AUTOCLOSE` 用于 kinssaba 扳手。扩展必须明确选择修复后的表现。
- 门状态、冷却、声音和回放以服务端为准；客户端只能确认交互和显示同步结果。旧 `DoorBlockEntity#blast/jam/toggle` 保留兼容并委托 API，新代码直接使用 `DoorApi`。
- 修改门机制后必须回归同 tick 关门+撬门、开门+锁门、双门两侧、自动关门、修复、按钮、列车门、时停回溯、区块重载和地图重置。

## 托盘公开化 API（最新）

- `TrayEffectHandler#replayDisplay` 提供效果本地化名称，Wathe 通用回放会将效果渲染为醒目的白色 `[效果名]`；扩展不再为每个托盘效果注册 placement/take/consume 三套 formatter。
- `TrayTakeRegistry.registerRule` 注册取物上限规则，返回背包与主手同类物品的最大总数；Wathe 默认值为 1。
- `TrayParticleRegistry.registerProvider` 注册客户端托盘粒子 provider。原生毒药粒子由 Wathe 默认 provider 调度，扩展不应再 mixin `BeveragePlateBlockEntity`。

## 床粒子公开化 API（最新）

- `BedEffectRegistry` 负责服务端床效果的放置、睡眠触发、所有者和回放状态；`BedParticleRegistry` 只负责客户端粒子表现，二者不要混用。
- `BedParticleRegistry.registerProvider(id, priority, provider)` 注册客户端床粒子 provider；provider 上下文通过 `BedParticleContext` 提供客户端世界、床坐标、`TrimmedBedBlockEntity` 和本地观察者。
- provider 返回 `true` 表示本次床效果已经处理，返回 `false` 才继续询问低优先级 provider；priority 越高越先执行，相同 id 会替换旧注册。
- Wathe 原生蝎子床粒子已经由默认 provider 调度，并保留杀手 / `CanSeePoison` 可见性和原有稀疏刷新概率。扩展不应再 mixin `TrimmedBedBlockEntity.clientTick`。
- 扩展按职业拆到 `client/roles/<role>/<RoleName>BedParticleHandler`，再由 `client/bed/*BedParticles` 聚合入口调用；床粒子只能改变客户端视觉，不代表服务端床效果已经触发。

### 低心情幻觉手持物接入

扩展职业需要让观察者客户端脑补目标手持指定/随机物品或指定手臂姿势时，使用 `dev.doctor4t.wathe.api.client.mood.PsychosisItemApi` 注册 provider，不要再直接读取 `PlayerMoodComponent` 的幻觉 Map 或新增玩家渲染 mixin。Wathe 默认幻觉是 priority 0：更高 priority 覆盖默认结果，更低/同等 priority 仅在默认结果 PASS 时生效；返回 `Result.PASS` 继续链路。该 API 只改变客户端视觉，不代表真实物品和服务端攻击判定。普通死亡、停局、断线会清除缓存；具有 `PlayerLifeStateApi` 特殊存活授权的 spectator/creative 仍保留并显示低心情幻觉。

停电机制优先接 `dev.doctor4t.wathe.api.blackout`，不要再 mixin `WorldBlackoutComponent` 私有 ticks，也不要在扩展客户端监听 `WatheSounds.AMBIENT_BLACKOUT` 自己计时黑幕。

- 触发停电：服务端用 `BlackoutApi.trigger(world)`。
- 恢复电力：服务端用 `BlackoutApi.restorePower(world)`，它会恢复灯光、清空停电倒计时、同步客户端黑幕并清理 Wathe 自己发放的停电夜视/失明。
- 修改“开始恢复 / 完全恢复”时间：`BlackoutApi.registerDurationModifier(id, priority, handler)`，返回 `BlackoutDuration.of(minTicks, maxTicks)`。
- 修改药水效果：`BlackoutApi.registerEffectRule(id, priority, handler)`，返回 `BlackoutEffectResult.nightVision()` / `blindness()` / `none()` / `pass()`。
- 默认规则：杀手阵营获得夜视；平民、义警、中立获得失明。玩家只要拥有夜视，停电黑幕完全消失，Wathe 停电自己发放的失明也会让位并解除。
- 调试指令：`/wathe:blackout trigger`、`/wathe:blackout restore`、`/wathe:blackout overlay <0-100>`、`/wathe:blackout potionEffects <true|false>`。
- 大地图灯光恢复由 `WorldBlackoutComponent` 按 `ChunkSection` 分组并通过预算队列调度；不要改回“每 tick 遍历所有灯并逐灯倒计时”，也不要在恢复前让每盏灯反复切换 `LIT`。
- 每盏灯在自然恢复阶段只允许写入一次最终状态；恢复开始和完全恢复只各播放一次全局声音，禁止重新加入逐灯恢复声音包。
- 恢复阶段如需还原灯光反馈，只能使用 `BLACKOUT_RECOVERY_SOUND_MIN_INTERVAL` / `BLACKOUT_RECOVERY_SOUND_MAX_INTERVAL` 控制的全局随机间隔循环声；循环必须在灯全部恢复、强制恢复、停局和新局时清零，不能按灯发送声音。
- 恢复性能参数集中在 `GameConstants.BLACKOUT_RECOVERY_*`。当恢复窗口很短且灯异常多时，允许尾部批次延后少量 tick，优先保证服务器 TPS 和客户端帧时间，不能为了严格追赶最大时间而绕过批次或耗时预算。
- 停电 CCA 的客户端同步只包含时间线、黑幕和药水配置，不能重新把完整灯坐标列表发送给客户端；灯坐标只用于服务端运行状态和世界存档。
- 扩展代码组织：按职业或词条拆到 `roles/<role>/<RoleName>BlackoutHandler` 或 `modifiers/<modifier>/*BlackoutHandler`，聚合 bootstrap 只调用各 handler 的 `init()`。NoellesRoles 的杀手侧中立 / 独立中立示例见 `NoellesRolesBlackoutBootstrap`。

### HarpyModLoader

- `src/main/java/org/agmas/harpymodloader/Harpymodloader.java`
- `src/main/java/org/agmas/harpymodloader/modded_murder/ModdedMurderGameMode.java`
- `src/main/java/org/agmas/harpymodloader/modifiers/HMLModifiers.java`
- `src/main/java/org/agmas/harpymodloader/modifiers/Modifier.java`
- `src/main/java/org/agmas/harpymodloader/api/assignment/*`
- `src/main/java/org/agmas/harpymodloader/events/ModdedRoleAssigned.java`
- `src/main/java/org/agmas/harpymodloader/events/ResetPlayerEvent.java`
- `src/main/java/org/agmas/harpymodloader/commands/*`

Harpy 当前按 `role.getFaction()` 分平民、义警、杀手、中立池；扩展职业应显式注册阵营，避免继续只靠 `isInnocent()` 和 `canUseKiller()` 推断。

Harpy 在 `org.agmas.harpymodloader.api.neutral` 提供中立细分类：杀手中立、普通中立、独立中立以及扩展自定义分类。职业先保持 `Faction.NEUTRAL`，再通过 `NeutralRoleCategoryApi.registerRole(...)` 登记细分类；自定义分类默认只提供准心字样与颜色，只有显式开启能力标记时才获得“杀手本能显示职业色”或单向“杀手同伙”。扩展不得重新维护只能由自己消费的中立职业集合。

Harpy 分配限制、绑定生成、强制配对和词条 / 职业互斥优先接 `org.agmas.harpymodloader.api.assignment`：

- 职业同局互斥 / 单向排斥：`RoleAssignmentApi.registerMutualExclusion(...)`、`registerOneWayExclusion(...)`。
- 职业绑定或阶段末补位：`registerBeforePhaseHandler(...)` / `registerAfterPhaseHandler(...)`，阶段为 `CIVILIAN_REPLACEMENT`、`VIGILANTE_REPLACEMENT`、`KILLER_REPLACEMENT`；写最终职业用 `RoleAssignmentPhaseContext.assignRole(...)`。
- 词条与职业绑定 / 排斥：`ModifierAssignmentApi.registerModifierRequiresRole(...)`、`registerModifierExcludesRole(...)`。
- 同玩家词条互斥：`registerModifierMutualExclusion(...)`、`registerModifierOneWayExclusion(...)`。
- 强制恋人、强制双重人格、动态词条上限等替代 `assignModifiers` mixin 的逻辑，使用 `registerBeforeAssignmentHandler(...)`、`registerBeforeAnnouncementHandler(...)`、`registerAfterAssignmentHandler(...)`。

扩展侧按 NoellesRoles 格式拆小类：`roles/<role>/<RoleName>RoleAssignmentRules` 或 `modifiers/<modifier>/<ModifierName>ModifierAssignmentRules`，聚合 bootstrap 只调用 `init()`。除非 Harpy API 不能表达需求，不要再新增 `ModdedMurderGameMode#findAndAssignPlayers`、`assignModifiers` 或权重 mixin。

Harpy 调试指令重点：

- `/setRole <player> <role>` 默认走 `reset`，可显式加 `reset` / `state` / `soft`。`reset` 保留 Wathe 本局钥匙和信件，不传送、不播放结算，并重新发送开局公告；`state` 保留 Wathe 心情任务、金币、毒药、体力、便签等本局进度并保留词条；`soft` 只做最轻量身份切换。
- `/roleWeights` 查询当前权重，`list all|online|stored`、`enabled <true|false>`、`reset all|online|storedOffline|player|uuid`、`set player ... faction|role ...`、`clearOverride player ...`、`preview faction|role ...` 用于调试公平分配。
- `/forceRole <player> <role>` 和 `/forceModifier <player> <modifier>` 只影响下一次 Harpy 开局，开局后清空；`/forceRole` 的最终职业会计入权重，`/forceModifier` 不直接改变职业权重，局内 `/setRole` 调试转职不计入权重。

### NoellesRoles

- `Noellesroles.java`：角色、词条、packet id、经济 API、事件注册。
- `NoellesRolesComponents.java`：CCA 组件。
- `ModItems.java`：物品注册。
- `NoellesRolesShops.java`、`shop/NoellesRolesShopBootstrap.java`：商店和多货币兼容。
- `roleassign/NoellesRolesRoleAssignedBootstrap.java`：分配后发物品和初始化状态。
- `combat/NoellesRolesCombatBootstrap.java`：枪击、匕首目标/命中/冷却和手雷爆炸 API 接入总入口。
- `pickup/NoellesItemPickupHandlers.java`：掉落物拾取 API 聚合入口，只调用各职业 / 词条的 `*ItemPickupHandler.init()`。
- `death/NoellesRolesDeathBootstrap.java`：死亡保护、反噬和 DeathApi 分阶段击杀机制总入口。
- `record/NoellesRolesReplayFormatters.java`：回放格式化。
- `client/NoellesrolesClient.java`：客户端初始化。
- `client/hud/NoellesHudHandlers.java`、`NoellesHudSupport.java`：Wathe 通用 HUD API 的总注册入口和布局辅助。
- `client/roles/<role>/*StatusHud.java`：按职业拆分的普通屏幕 HUD provider。
- `client/appearance`、`client/instinct`、`client/visibility`、`client/inventory`、`client/ui`：外观、本能、隐藏物品、背包按钮和界面。

### kinssaba

- `KinsWathe.java`
- `KinsWatheRoles.java`
- `KinsWatheComponents.java`
- `KinsWatheItems.java`
- `KinsWatheShopBootstrap.java`、`KinsWatheShops.java`
- `victory/KinsWatheVictoryRules.java`
- `roles/*`、`mixin/*`、`client/hud/*`、`client/instinct/*`、`client/role_name/*`

kinssaba 使用 Yarn 命名，经济和任务收入集中在 `KinsWatheRoles.registerEconomyApi()`。

### StarryExpress

- `StarryExpress.java`
- `StarryExpressItems.java`、`ModBlocks.java`、`ModSounds.java`：装饰物品、方块和声音注册。
- `client/gui/screen/GuidebookScreen.java`：指南书 / 图鉴界面，读取 Wathe、HarpyModLoader 和 NoellesRoles 的注册资料。
- `client/inventory/StarryInventoryButtons.java`：在背包界面提供指南书入口。
- `client/render/blockentity/PlushBlockEntityRenderer.java`：装饰方块渲染。

StarryExpress 当前只作为指南书 / 图鉴和装饰 Mod 使用，不再定义或注册角色、词条及其玩法逻辑。指南书中的角色资料来自 Wathe、HarpyModLoader 和 NoellesRoles 的现有注册表；源码采用 Mojang 官方映射，构建时要在 `D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2` 执行。

## 游戏界面开发与联调

改菜单时先读 [README 的游戏菜单界面索引](README.md#游戏菜单界面)，再按玩家的操作入口跟踪 [主题源码](src/main/java/dev/doctor4t/wathe/client/gui/menu) 和 [客户端菜单 mixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu)。编辑源码使用原生 `apply_patch`。涉及动画状态、模组兼容或原版回调的关键处写中文注释。

| 本地对照 | 路径 |
| --- | --- |
| 前端交接 | [V2.2.1 说明](README.md#游戏菜单界面) · [V1 历史移植记录](<D:/ai工作需求/mc游戏界面设计网页化/Wathe 菜单界面移植说明.md>) |
| 网页原型 | [Manosaba Express V2.2.1](<D:/ai工作需求/mc游戏界面设计网页化/Manosaba-Express-V2.2/index.html>)，核对 `transition.js`、`moonseal.js`、`orrery.js`、`archive.js`、`journey.js` 和 `return.js` |
| 历次菜单测试与需求 | `D:\哈比快车最新源码\wathe\txt要求\开发通用模板提示词\1\游戏界面前端修改.txt`，截图在 `D:\哈比快车最新源码\wathe\游戏界面图标` |
| 加载与公告交接 | [视觉说明、拍点和实机对照](<../游戏界面图标/界面描述文档/Wathe 前端界面与 UI 生图交接.md>) · [游戏界面前端修改2.txt](../txt要求/开发通用模板提示词/1/游戏界面前端修改2.txt) |
| 默认本地联调模组目录 | `D:\WatheBootQA-1226\pack\.minecraft\versions\Wathe-本地联调\mods`，自动更新、脚本和双客户端路径见 [测试副本说明](README_BOOT_TEST_INSTANCES.md) |
| 旧测试实例（历史复现） | `D:\mc\哈比快车整合包\versions\列车对方测试\.minecraft\versions\哈比快车测试\mods` |

### 按现象定位

- 主界面缺按钮或出现空行时，先查 `MenuTitleLayout.prepare / arrange`。按钮按翻译键识别，在模组装配完毕后集中排布。修改顺序时同步核对 Tab 焦点。菜单外观、音乐和版权的返回动效查 `MenuTheme.screenChanging / Page.layout / audioPanelPose`，动画范围按实际控件边界算到屏幕外。
- 子页突然出现原版边框时，先查 `MenuTheme.Kind.of`，再核对该屏幕或控件是否覆写背景、按钮和标题。删除服务器、删除存档及难度锁共用 `ConfirmScreen`，在 `MenuTheme.CONFIRM_TITLES` 中用翻译键限定范围。创建世界标签由 `MenuWorldScreensMixin.Tabs` 接入原版 `TabManager#setCurrentTab`，离场控件仅由 `MenuWorldTabs.renderDeparting` 绘制，选页和表单状态归原版。
- 动效跳帧、悬停卡住或点击位置偏移时，查 `MenuLifecycleMixin.WorldReveal`、`MenuTheme.prepareWidget / Pose` 与 `MenuButtonsMixin`。动效用单调时间逐帧计算，点击和拖动按同一位姿逆算。鼠标悬停与键盘焦点分别处理，列表内嵌按钮按实际绘制位置取样。
- 资源包选中变黑底白框时，查 `MenuListMixin` 包裹的 `EntryListWidget#renderEntry` 选中背景调用，覆盖有无滚动条时的原版分支。跨栏跳动查 `MenuPackMotionMixin` 包裹的 `PackScreen#updatePackLists`，飞行卡片在 `GameRenderer` 提交 GUI 批次后绘制。重载叠字查 `MenuOverlayMixin`，失败后回退与重开列表查 `MenuPackReloadMixin` 和 `MenuNavigation`。出现 `ClosedChannelException` 时同时检查 `MenuSoundExecutorMixin`，流式 OGG 读取期间通过 `LockSupport.unpark` 唤醒声音线程，避免中断关闭 Fabric 共享资源通道。
- 第三方界面先核对实际安装的 JAR 和运行中的 Screen 类。`MenuTheme.Kind.COMPAT` 管 Sodium、Reese’s Sodium Options、Iris、Controlling、ETF / EMF、Mod Menu、ReplayMod 和 RuOK 等入口的主题接入。Controlling 的键位行继续处理按键设置与冲突，No Chat Reports 继续绘制多人列表右侧状态图标，`MenuListIconMixin` 只收进左侧预览图和对应操作符号。ReplayMod 暂停页录制控件另查 `MenuReplayRecordingMixin`，ETF 返回资源包页的状态恢复另查 `MenuNavigation.beforeScreenChange`。

### 地图投票与自然雪

- 地图配置说明和示例见 [README](README.md#静态地图与零速自然雪) 与 [模板](map_datapack_template/README.md#制作静态雪景)。`GameFunctions.applyMapEnhancementsAtRoundStart` 在地图效果初始化后写入实时雪开关并同步地图参数。`snow_particles.enabled` 只决定开局默认值，客户端不要重复拦截局内指令。旧静态图未配置雪时保持无雪。
- `ClientWorldMixin.wathe$addSnowflakes` 区分静态图、实际零速与移动列车。自然雪由 `StaticSnowSpawner` 按客户端世界分开管理，`SnowflakeParticle` 复用贴图但独立计算运动。不要为降雪放宽全局 `isTrainMoving`，也不要在自然雪 X 速度为零时销毁。修改配置时同时检查 Codec、五参兼容构造、CCA 旧键缺省和模板。
- `WatheClient.handleMapVotingScreen` 仅在可投票阶段允许打开 `MapVotingScreen`。自动打开等待上一局胜负公告，玩家主动关闭后本轮不反复弹出。卡片命中查 `MapVotingLayout` 和绘制后的实际位置，材质查 `MapVotingArt`。地图由服务端 `MapVotingComponent` 按票数加权选择，管理员 `/wathe:mapvote` 用于重开投票。
- 轮盘通过 `MapRouletteHud` 注册普通 `MAIN_HUD`，不依赖职业存活或地图 HUD 开关。只关闭自己的选票页，不抢其他 Screen、鼠标或 Esc。`MapRouletteAnimation` 用同步剩余 tick 校准 6 秒滚动与 2 秒结果。回归时检查晚加入、重开投票、同维度结束、跨维度、Tab、F1、聊天、背包、暂停和减少动态。

### 加载星系

- V2.2.1 月环和标题查 `ExpressMoon / ExpressScene`。主标题保留艺术字，正文走当前 `TextRenderer`。左键或 Enter 解封，空格无效。`ExpressMotion` 按点击时刻启动双向减速，`ExpressArchive` 复用原生列表。列车与避让查 `ExpressRailway / ExpressTrain / ExpressWings`。
- 辅助功能「完整播放进出场动画」对应 `wathe-menu.json` 的 `completeTransitions`，新装及旧配置缺键默认开启，保留显式关闭，减少动态优先。`ExpressJourney / ExpressReturn` 按已绘帧续播，禁止阻塞握手或保存。保留真实百分比、读屏、取消、独立批次与 `Veil` 复位。主动退出才合册，失败和取消不盖章。回归覆盖开关、卡顿、跳过及原列表恢复，见 [交接文档](<../游戏界面图标/界面描述文档/Wathe 前端界面与 UI 生图交接.md#月蚀与归途>)。
- 退出回归须在同一客户端连续跑多人 → 单人 → 多人 → 单人。存档恢复须等实际列表替换占位行。若保存时只剩 Replay 按钮，先看首个异常和 `CarpetDisconnectMixin` 的版本门控，再检查 `MenuNavigation.runDisconnect` 的清理。见[复跑记录](<D:/WatheBootQA-1226/ui-exit-1230/退出修复与复跑.md>)。
- 停在 `Saving worlds` 且动效继续时，先看 `[WatheSave/B]` 和[保存线程栈](<D:/WatheBootQA-1226/door-save-1230/门存盘修复与复测.md>)。`DoorBlockEntity.writeNbt` 必须读 `isBlastedDirect()`，禁止存盘时查世界或门组。回归时让含门的区块在卸载时确实需要写盘，核对无回载且 `All dimensions are saved`。
- 进场证词与物证由 `ExpressJourney` 持有的 `ExpressClues` 在首次显示时成对抽取，单人和多人共用 13 组，跨轮防连重。`courtRoute` 仅控制灯色。增补文案时同步中英语言表、英文生成器及兜底。[连续进入与首帧续播回归](<D:/WatheBootQA-1226/ui-cards-1230/随机质证与实测.md>)按需创建临时实例。

### 谋杀模式欢迎公告

- 开局、Harpy 转职和扩展重发都走 `AnnounceWelcomePayload.Receiver → RoundTextRenderer.startWelcome → tick / renderHud`。[WelcomeAnimation.supports](src/main/java/dev/doctor4t/wathe/client/gui/welcome/WelcomeAnimation.java) 只匹配 `wathe:murder` 和 `harpymodloader:modded`。保留其它模式与结算原有分支。新包覆盖、停局、结算、断线时清理旧公告和它自己的声音实例。扩展沿用职业注册、翻译和原公告包，无需逐职业注入 HUD。
- [WelcomeTextLayout](src/main/java/dev/doctor4t/wathe/client/gui/welcome/WelcomeTextLayout.java) 用当前 `TextRenderer` 测宽、按样式和字形簇绘制，兼容 Modern UI。保留收束重叠（`COMPACT = .56F`）和展开小字距（`TRACKING = .28F` 上限），天平跟踪首尾字形。第三行经 `RoleAnnouncementText.welcomeGoal` 回退单复数译文。文字向内收时 `WelcomeParticleRenderer` 让星尘向外飞，第四拍后再淡出。拍点见 [交接文档](<../游戏界面图标/界面描述文档/Wathe 前端界面与 UI 生图交接.md#欢迎公告时间线>)。
- 全服混色由 [WelcomeColorCommand](src/main/java/dev/doctor4t/wathe/command/WelcomeColorCommand.java) 在 `Wathe` 注册。权限等级 2 及以上用 `/wathe welcomeColor` 查询，`role <true|false>` 控制第一行职业名，`goal <true|false>` 控制第三行。兼容 `/wathe:welcomeColor`。两项独立，默认开启，关闭只还原相应职业原色。模板「欢迎登岛」和第二行始终保留魔法配色。
- [WelcomeColorComponent](src/main/java/dev/doctor4t/wathe/cca/WelcomeColorComponent.java) 挂在全服 scoreboard，注册位置为 `WatheComponents.registerScoreboardComponentFactories` 和 `fabric.mod.json` 的 `wathe:welcome_color`。NBT 的 `Role`、`Goal` 缺键分别按 true 读取，显式 false 要跨重启保留。服务端 `KEY.sync`，客户端逐帧选取缓存的原色或混色字形。不要改职业注册色、重发公告、重建轨迹或把开关写进本机菜单配置。
- 前奏漏播先查 `WatheClient.isRoundFadeMuted` 和 `WelcomeSoundController`。黑幕含额外停留时间，主音量增益须限制在 0～1，不能外推成负值。保留 `sounds.json` 对 `ui.riser` 的预加载、非空间化 UI 声源、起奏前最多 20 tick 等待和启动阶段最多一次补播。尊重主动静音。正常结束允许尾音自然播完，避免按整个音效分类停声。

### 编译与实机核对

- 界面改动优先落在 Wathe 客户端。扩展源码只在联调确认存在兼容问题且任务允许时调整。纯文档更新校验链接和源码位置即可。
- 公告联调在整合包副本用临时脚本发真实公告包，覆盖原版和扩展、Modern UI 开关、长文、转职覆盖、提前结算、黑幕延迟和声源中断。播放中切换混色四种组合，检查模板、职业名、第二行、第三行的实际颜色，再重连或重启验证持久化。脚本和取色记录见 [公告回归资料](<../游戏界面图标/界面描述文档/Wathe 前端界面与 UI 生图交接.md#公告回归资料>)，临时测试模组不得进入交付包。
- 任务要求完整联调时，先编译 Wathe，将 `build/libs/wathe-1.3.4-1.21.1.jar` 同步到四个扩展的 `libs`，按 [编译和 jar 传递顺序](#编译和-jar-传递顺序) 构建 HarpyModLoader、NoellesRoles、kinssaba 和 StarryExpress。StarryExpress 在工程根目录使用 `D:\gradle-9.4.1\bin\gradle.bat`。
- 在整合包测试实例或其副本中用新 JAR 复现目标路径。改布局时检查普通分辨率和窄窗口、鼠标点击和 Tab 顺序。改动画时检查标准、低配和减少动态，以及进场时的快速返回。改资源包时检查两栏启用与移除、同栏换序、有无滚动条的选中样式，并在副本中验证失败回退。涉及单人存档创建、删除确认或难度锁时使用临时世界。

## 映射命名差异

跨项目复制逻辑时必须先转换命名：

| Yarn / Wathe / Noelles / kinssaba | Mojang 官方映射 / StarryExpress 指南书 |
| --- | --- |
| `Identifier` | `ResourceLocation` |
| `Text` | `Component` |
| `ServerPlayerEntity` | `ServerPlayer` |
| `PlayerEntity` | `Player` |
| `World` / `ServerWorld` | `Level` / `ServerLevel` |
| `getDefaultStack()` | `getDefaultInstance()` |
| `getWorld()` | `level()` |
| `getUuid()` | `getUUID()` |
| `getStackInHand(...)` | `getItemInHand(...)` |

不要直接把 StarryExpress 指南书的 Mojang 命名代码粘到 Wathe / Noelles / kinssaba，也不要反过来硬粘。

## 职业和阵营注册规则

新职业优先显式注册阵营：

```java
public static final Role MY_ROLE = WatheRoles.registerCivilianRole(new Role(
        MY_ROLE_ID,
        MyRoleConstants.ROLE_COLOR,
        true,
        false,
        Role.MoodType.REAL,
        WatheRoles.CIVILIAN.getMaxSprintTime(),
        false
));
```

常见语义：

- 平民阵营：`WatheRoles.registerCivilianRole(...)`
- 义警阵营：`WatheRoles.registerVigilanteRole(...)`
- 杀手阵营：`WatheRoles.registerKillerRole(...)`
- 中立阵营：`WatheRoles.registerNeutralRole(...)`

旧扩展里仍有不少 `WatheRoles.registerRole(...)`。如果本次任务不涉及阵营问题，不要为了“整理”大规模改；如果涉及胜利、RoleName 阵营色、左轮冷却、被动收入上限、Harpy 分配池，则应优先迁移到显式阵营。

Harpy 最大生成数使用：

```java
Harpymodloader.setRoleMaximum(MY_ROLE, 1);
```

修改 forceRole、中立替换、义警替换时重点检查：

- `Harpymodloader.OVERWRITE_ROLES`
- `Harpymodloader.ROLE_MAX`
- `ModdedMurderGameMode.assignVannilaRoles`
- `assignCivilianReplacingRoles`
- `assignVigilanteReplacingRoles`
- `assignKillerReplacingRoles`

职业权重账本在 Wathe `ScoreboardRoleSelectorComponent`，开关在 `GameWorldComponent.enableWeights` 且默认开启。修改抽取算法时注意：

- 原版杀手 / 义警、中立阵营和 Harpy 具体扩展职业共用同一份 `RoleWeightRecord`。
- `recordRoundAssignments(...)` 必须保持在 `GameEvents.ON_FINISH_INITIALIZE` 之后调用，确保开局强制职业和扩展最终职业计入历史。
- 局内 `/setRole` 调试转职不得写入权重历史。
- 权重开关只决定是否读取历史，不应顺手清空历史；清空请走 `/wathe:gameSettings weights reset` 或 Harpy `/roleWeights reset ...`。
- 长报告和权重查询使用 `sendMessage`，不要依赖 `sendCommandFeedback`。

## 商店和经济规则

商店统一优先使用 `ShopApi`：

- 完全替换某职业商店：`ShopApi.registerRoleShop(role, provider)`
- 静态职业商店：`ShopApi.registerStaticRoleShop(...)`
- 只追加 / 移除 / 替换默认商店条目：`ShopApi.registerShopModifier(id, priority, handler)`
- 通用购买逻辑：`ShopApi.defaultPurchase(context)`
- 统一购买冷却判断：`ShopApi.isPurchaseCooldownBlocked(...)`

扩展 provider 的 `purchase(...)` 只负责判断商品是否交付成功；不要自己扣钱、播放通用购买音效或写通用购买回放。扣钱、失败提示、音效和回放由 `PlayerShopComponent#tryBuy(...)` 统一做。

商店商品必须明确区分交付类型：

- 普通 `new ShopEntry(...)`、`giveToInventory(...)`、`directToHotbar(...)` 都是 `PurchaseType.ITEM`。
- 疯魔、停电、恢复电力、刷新冷却等购买后立即执行能力且不给显示物品的商品，必须用 `ShopEntry.action(...)`，类型为 `PurchaseType.ACTION`。
- `/wathe:shopCooldownBypass <true|false>` 默认关闭；开启后只有 `ITEM` 可以在商品物品冷却期间继续购买，`ACTION` 始终受冷却限制。
- 开关只影响商店购买检查，不清理物品冷却，也不改变物品 use、攻击或能力 packet 的真实冷却校验。
- 覆写 provider `purchase(...)` 时调用 `ShopApi.isPurchaseCooldownBlocked(...)`，不要在扩展里重新读取世界开关或直接复制 `isCoolingDown` 组合条件。

非杀手职业商店不要使用默认只适合杀手快捷栏的交付逻辑，优先用：

- `ShopEntry.giveToInventory(...)`
- `ShopEntry.directToHotbar(...)`
- `ShopEntry.action(...)`
- 或扩展自己的 `DirectGiveShopEntry` / provider 交付逻辑

多货币价格规则：

- 纯金币：`new ShopEntry(stack, int, type)` 或 `ShopPrice.money(int)`
- 多货币同时支付：`ShopPrice.allOf(CurrencyAmount.money(...), CurrencyAmount.taskMoney(...))`
- 多方案任选：`ShopPrice.anyOf(ShopPrice.option(...), ShopPrice.option(...))`
- 读取默认第 0 组金币：`ShopApi.getDefaultMoneyPrice(item, 0, fallback)`
- 读取某组某货币：`ShopApi.getDefaultCurrencyPrice(item, optionIndex, currencyId, fallback)`
- 只有明确要完整继承默认价格结构时，才使用 `ShopApi.getDefaultShopPrice(item)`

中立 / 平民职业通常只能读默认商品的金币价格，不要完整复制默认杀手 `ShopPrice`，否则后续 Wathe 重新启用任务币时可能导致该职业买不起。

当前任务币状态：

- `EconomyApi.TASK_MONEY`、`CurrencyAmount.taskMoney(...)` 和 `/wathe:setTaskMoney` 相关能力保留。
- 默认杀手商店当前恢复为纯金币。
- `GameConstants.TASK_MONEY_PER_KILLER_TASK = 0`
- `GameConstants.TASK_MONEY_PER_KILL = 0`
- `EconomyApi` 中任务币 HUD 注册逻辑目前注释暂停。

被动收入：

- Wathe 默认杀手能力角色拥有被动收入。
- 非杀手职业要被动收入：`EconomyApi.registerPassiveIncomeRole(s)`
- 动态允许 / 禁止：`EconomyApi.registerPassiveIncomeRule(...)`
- 修改数值：`EconomyApi.registerPassiveIncomeModifier(...)`
- 最终上限由 `GameConstants.getPassiveMoneyAmount(faction, currentBalance, baseIncome)` 统一裁剪。

任务收入：

- 新增心情任务优先用 `MoodTaskApi.registerTask(...)` 注册 `MoodTaskDefinition`，不要继续往 `PlayerMoodComponent.Task` 追加 enum；旧 enum 只作为 Wathe 内置任务和旧扩展兼容层保留。
- 内置任务默认进入随机池；扩展任务默认只允许指定发放，只有明确希望进入普通随机任务池时才在定义里显式启用随机。
- 指定发任务用 `MoodTaskApi.assignTask(player, taskId)`；随机发放和补槽继续用 `assignRandomTasks(...)` / `fillRandomTaskSlots(...)`。
- 任务槽位由当前世界的 `GameWorldComponent` 动态设置，默认 3、最低 1，也允许高于 3。固定心情阈值模式仍只按原有 1 / 2 / 3 个心情档位自动补到最多 3 个；超过 3 的槽位不会改变固定阈值机制，只供随机事件模式和扩展主动发放使用。
- 随机事件模式的开局首个自动任务仍使用 `GameConstants.TIME_TO_FIRST_TASK`；首个任务成功发放后，后续事件使用 `GameConstants.RANDOM_MOOD_TASK_MIN_COOLDOWN` / `RANDOM_MOOD_TASK_MAX_COOLDOWN`（默认 35~55 秒），任务完成不会重置计时。该来源在 `MoodTaskApi.AssignmentSource` 中是 `INTERNAL_RANDOM_EVENT`。
- 阻止任务发放用 `MoodTaskApi.registerAssignmentRule(...)`，可按 `AssignmentSource` 区分 `INTERNAL_PRIMARY_COOLDOWN`、`INTERNAL_RANDOM_EVENT`、低心情补槽、外部随机发放和指定发放；不要用 tick 内删除任务来模拟“禁止发放”，否则客户端会看到任务闪现。
- 单纯删除任务用 `MoodTaskApi.removeTask(...)`；按完成流程完成任务用 `MoodTaskApi.completeTask(...)`，后者会加心情、写回放、触发任务完成 API。
- 阻止特殊状态完成任务，例如附身/控制/失控，用 `MoodTaskApi.registerCompletionRule(...)`，不要再 mixin `PlayerMoodComponent#completeTask(...)`。
- 新任务点透视类型用 `MoodTaskPointApi.registerTaskPoint(...)`，地图扫描追加用 `MoodTaskPointApi.registerScanHandler(...)`，任务定义里绑定对应任务点 id。
- 普通任务完成监听：`TaskCompletionApi.AFTER_TASK_COMPLETE`
- 旧金币收入兼容：`TaskCompletionApi.registerTaskIncomeProvider(...)`
- “任务完成但跳过 Wathe 默认收入”的特殊场景用 `TaskCompletionApi.registerTaskIncomeRule(...)` 返回 `SUPPRESS_DEFAULT_INCOME`，不要再 mixin `TaskCompletionApi.handleTaskCompleted(...)`。
- 拥有杀手能力的玩家不会叠加旧任务金币 provider；Taskmaster 这类“杀手完成任务也额外给金币”的设计，应像 kinssaba 一样用 `AFTER_TASK_COMPLETE` 单独补发。

集合去重坑：

- 给 `registerTaskIncomeProvider` 或类似职业名单补职业时，不要用 `Set.of(...)` 容纳可能重复的 `Role`。
- `Set.of(...)` 遇到重复元素会在 main entrypoint 初始化时抛 `IllegalArgumentException: duplicate element`，服务器直接启动失败。
- 需要去重时用 `new LinkedHashSet<>(List.of(...))`，并在中文注释里说明原因。

## 外观、尸体和 RoleName HUD

接口公开化需求优先检查这些 API，避免扩展继续各自 mixin 渲染器：

- 玩家外观：`PlayerAppearanceApi.registerPlayerSkin(...)`
- 客户端尸体皮肤覆盖：`PlayerAppearanceApi.registerBodySkin(...)`
- 服务端生成尸体外观 UUID：`BodyAppearanceApi.register(...)`
- 准心名字：`RoleNameHudApi.registerName(...)`
- 准心职业详情固定行：`RoleNameHudApi.registerRoleDetailsLine(...)`
- 准心阵营归属固定行：`RoleNameHudApi.registerAffiliationLine(...)`
- 准心射线来源：`RoleNameHudApi.registerRaycastSource(...)`
- 准心目标过滤：`RoleNameHudApi.registerPlayerTargetFilter(...)`
- 同伙状态：`RoleNameHudApi.registerCohortState(...)`
- 目标单向显示为同伙：`RoleNameHudApi.registerCohortTargetState(...)`
- 非玩家实体名牌：`RoleNameHudApi.registerEntityName(...)`
- 隐藏同伙提示：`RoleNameHudApi.registerCohortHint(...)`
- 准心额外 HUD：`RoleNameHudApi.registerExtraHud(...)`
- 玩家 / 尸体隐藏、不可准心选中、不可道具交互、不可攻击：`TargetVisibilityApi.registerPlayerRule(...)`、`TargetVisibilityApi.registerBodyRule(...)`

`registerEntityName(...)` 只给魔术师播放体这类“非玩家实体也要在准心处显示名字”的窄场景使用；普通玩家名仍用 `registerName(...)`，避免绕开同伙提示、精神错乱混淆和玩家目标过滤。

`registerRoleDetailsLine(...)` 与 `registerAffiliationLine(...)` 由 Wathe 统一排成“职业详情、阵营归属、玩家名字、杀手同伙”，不要再通过 `registerExtraHud(...)` 手算这几行的固定坐标。阵营 provider 返回不带中括号的正文与 RGB，Wathe 会用 `[%s]` 统一包装并让括号同色；默认四阵营颜色读取 `Faction.displayColor()`。默认阵营行只对 `GameFunctions.isPlayerSpectatingOrCreative(...)` 的非存活观察者显示，特殊存活 spectator/creative 不得泄漏阵营。

尸体死因、死亡时职业、凶手和死亡经过时间统一由 Wathe `PlayerBodyInfoApi` 写入 `PlayerBodyEntity`；
扩展不得再建立自己的 `BodyDeathReasonComponent`。人工伪尸体必须在 spawn 前调用
`PlayerBodyInfoApi.initializeSynthetic(...)`。尸体五行 HUD 使用 `PlayerBodyHudApi` 的逐行规则和 provider；
职业操作提示使用 `registerAdditionalLines(...)`，禁止重新通过 `RoleNameHudApi.registerExtraHud(...)` 固定 y 坐标绘制。
存活玩家默认不得看到尸体玩家名。时停狭缝这类“玩法仍存活、验尸应算死亡”的机制使用
`PlayerLifeStateApi.setForensicallyDead(...)`，不要把所有特殊存活 spectator 一律判死。

`TargetVisibilityApi` 面向“某个观察者是否能看见 / 选中 / 交互 / 攻击某个玩家或玩家尸体”。它会接入 Wathe 的玩家和尸体渲染、`LivingEntity#canHit` 客户端选中、RoleNameHud 尸体射线、默认刀枪准心目标、尸袋、匕首 / 枪击服务端命中和本能描边。扩展隐藏尸体或隐藏玩家时优先注册 API 规则，不要再 mixin `PlayerBodyEntityRenderer`、`LivingEntity#canHit`、`RoleNameRenderer` 或 `CrosshairRenderer`；服务端职业能力和物品仍必须在自己的 handler 里调用 `canInteractWithBody(...)`、`canInteractWithPlayer(...)`、`canAttackPlayer(...)` / `canAttackEntity(...)` 重新校验。

`WeaponTargetingApi` 提供客户端选人和服务端命中复核。准心、HUD 和名字提示走 visible 入口，真实发包走 attackable 入口。准心通过 `isSameEntityTarget(...)` 确认两种权限命中同一实体。枪械目标覆写可以通过 `GunTargetContext.purpose()` 区分预览和发包。

- `BlockPolicy.STANDARD` 用于匕首、球棒和普通能力。`FIREARM` 额外跳过 `minecraft:leaves` 方块标签。两种规则都跳过无碰撞草花，台阶、栏杆、玻璃板和门只按实际碰撞形状遮挡。通过 `raycast(...)` 查询自定义实体或偏移视角，通过 `raycastBlockingBlock(...)` 查询遮挡面。
- 服务端既要按扩张碰撞箱复核距离，也要用 `hasClearPathToTarget(...)` 复核遮挡。普通枪击及可代替玩家的实体可使用 `GunShotContext.hasValidGeometry(...)`。权限、存活、手持物、冷却和职业逻辑由请求处理器检查。注册球棒和疯魔近战的左键、HUD、服务端遮挡走 `BatAttackApi`。

## 玩家碰撞机制 API

玩家之间的物理碰撞优先接 `dev.doctor4t.wathe.api.collision`，不要再让扩展 mixin `Entity#collidesWith`、`EntityView#getEntityCollisions`、`Entity#pushAwayFrom` 或 `LivingEntity#pushAway`。

- 注册规则：`PlayerCollisionApi.registerRule(id, priority, handler)`。
- handler 返回 `PASS` 表示继续低优先级规则和 Wathe 默认规则。
- `SOLID`：像 spark 魔改 Wathe 一样把玩家当实体墙，真正阻挡移动；只在两个玩家已经重叠时保留原版轻微推挤，用于解卡。
- `VANILLA_PUSH`：原版 MC 玩家推挤，可穿过但仍有轻微推挤，例如 NoellesRoles 的 FEATHER。
- `NO_COLLISION`：完全无碰撞、无推挤，玩家之间像空气一样穿过，例如 NoellesRoles 灵术师脱体本体。
- `PlayerCollisionContext` 是有方向的 `self -> other`；单向规则只判断 `self`，双向规则判断任意一方。由于原版推挤一次会同时改双方速度，只要任意方向返回 `NO_COLLISION`，Wathe 就会取消该次推挤。
- Wathe 默认规则仍由 `/wathe:playerCollision` 和 `/wathe:startnoCollision` 控制：对局运行中、碰撞开关开启、开局免碰撞结束、双方都是局内存活玩家时返回 `SOLID`；开局免碰撞窗口返回 `VANILLA_PUSH`。
- 扩展侧按职业或词条拆到 `roles/<role>/<RoleName>PlayerCollisionHandler` 或 `modifiers/<modifier>/*PlayerCollisionHandler`，聚合类只调用各 handler 的 `init()`。

外观优先级经验：

- priority 越大越先执行。
- handler 返回 `null` / `PASS` 表示让低优先级继续处理。
- 召集者这类全局限时伪装应高于普通主动变形。
- 灵术师出窍这种“只影响自己客户端看到的一切”的视觉覆盖应走客户端 handler，并注意不改变服务端真实身份 / 尸体 owner。
- 双重人格这类低优先级外观应给主动变形让路。
- `PlayerAppearanceApi.resolveOriginalSkinTextures(...)` 用于防止伪装套娃，不要读取目标实体当前已经被覆盖过的皮肤再二次套用。

## 客户端雾效与 Iris 兼容

Wathe 的地图雾和扩展职业临时雾效统一走：

- `src/main/java/dev/doctor4t/wathe/api/client/fog/FogOverrideApi.java`
- `src/main/java/dev/doctor4t/wathe/mixin/client/scenery/WorldRendererMixin.java`
- `src/main/java/dev/doctor4t/wathe/mixin/client/scenery/RenderSystemFogStateMixin.java`

接入规则：

- 原版、液体状态和 Wathe 地图雾先由 `BackgroundRenderer.applyFog(...)` 写入基础 start、end、shape。
- 扩展通过 `FogOverrideApi.registerProvider(id, priority, provider)` 在基础雾完成后接管最终值。
- provider 返回 `FogOverride.pass()` 时继续询问低优先级 provider；priority 越大越优先。
- `WorldRendererMixin` 每帧先调用 `FogOverrideApi.beginFrame()`，再调用 `applyOverrides(...)`；扩展不要再直接注入 `WorldRenderer.render` 覆盖雾距。
- `RenderSystemFogStateMixin` 把本帧最终值暴露给 RenderSystem getter。Iris 1.21.1 的标准 `FogUniforms` 通过这些 getter 更新 `fogStart` / `fogEnd`，因此不需要直接依赖 Iris 私有类，也不能把 Iris 写成 Wathe 的必需依赖。
- `WorldRendererMixin` 在世界渲染返回前调用 `FogOverrideApi.endFrame()`。该方法使用原版 `BackgroundRenderer.clearFog()` 把 `FogStart` 切到无雾值，再清空 getter override；不能把世界基础雾值直接留给 GUI，否则 1.21.1 的文字 shader 会按白天/夜晚的 `FogColor` 把聊天、tab 和 HUD 文字染白或染黑。
- 只给本人或局内存活玩家生效的规则，仍要在 provider 内判断观察者 / 持有者状态；旁观、创造和调试视角不能被无意限制。
- 雾效 start/end 的过渡时间属于玩法数值，放在对应职业 `*Constants`；不要在 provider 里散落 magic number。

如果新增或修改 `FogOverrideApi`，必须先编译 Wathe，再把新的 `build/libs/wathe-*.jar` 复制到受影响扩展的 `libs`，最后编译扩展。修改 API 后不要只编译扩展源码，否则本地依赖 jar 可能仍然没有新接口。

## 玩家体力和移动速度 API

玩家体力优先接 `dev.doctor4t.wathe.api.stamina.PlayerStaminaApi`，玩家速度优先接 `dev.doctor4t.wathe.api.movement.PlayerMovementApi`。扩展不应再读取旧 `sprintingTicks` NBT，也不要再自己 shadow `forwardSpeed` / `sidewaysSpeed` 或 mixin `travel()`、`jump()`、`getMovementSpeed()` 来覆盖 Wathe 的统一逻辑。

- `PlayerStaminaComponent` 保存当前体力、额外体力上限修正和本局初始化标记，CCA id 是 `wathe:stamina`。
- `PlayerStaminaApi` 负责清空、回满、增减体力、增加 / 减少体力上限、重置上限修正、判断是否耗尽、是否能疾跑、是否能自主水平移动和是否能跳跃。
- 有限体力不消耗用 `registerConsumptionRule(id, priority, rule)`，返回 `PASS` / `CONSUME` / `SKIP`；不要再用巨大上限和每 tick 回满抵消扣除。普通能力成本走 `consumeStamina(player, amount, cause)`，支持 `SPRINT`、`WALK`、`CUSTOM`；`drainStamina/clearStamina/setStamina` 是不受免消耗影响的强制改值入口。免消耗不改变低心情禁跑、上限或归零限制。
- `PlayerMovementApi.registerSpeedModifier(id, priority, handler)` 负责速度修正规则；handler 返回 `ADD`、`MULTIPLY`、`OVERRIDE` 或 `PASS`，Wathe 会按 priority 从高到低累计。`isMovementControlActive(...)` 统一判断 Wathe 是否接管玩家移动，`resolveExtraSprintJumpSpeed(...)` 负责把原版固定 `0.2` 疾跑起跳冲量替换成世界级配置。
- `GameConstants` 集中存基础走路速度、基础疾跑速度、默认疾跑起跳额外速度、三档疾跑消耗、三档恢复、低落走路消耗、`MID_MOOD_THRESHOLD`、`DEPRESSIVE_MOOD_THRESHOLD` 和两个默认关闭的心情体力惩罚开关。
- `/wathe:extrajumpspeed [非负小数]` 查询或设置所有局内存活玩家共用的疾跑起跳额外水平速度，默认 `0.0`；原版该冲量不读取速度/缓慢药水，指令值也不乘药水倍率。
- 中等惩罚开启时，低于 `MID_MOOD_THRESHOLD` 使用中等规则：疾跑消耗增加、恢复降低，走路和静止都可以恢复。
- 低落惩罚开启时，到达并低于 `DEPRESSIVE_MOOD_THRESHOLD` 会禁跑；走路消耗体力，静止恢复。体力归零时不能自主水平移动和跳跃，但击退、传送、水流、载具等外力位移仍保留。
- 如果只开启中等惩罚而没有开启低落惩罚，低落心情也沿用中等规则。
- 调试指令：`/wathe:setMood <0-1> [players]`、`/wathe:moodStaminaPenalty`、`/wathe:moodStaminaPenalty mid <true|false>`、`/wathe:moodStaminaPenalty depressive <true|false>`。
- 扩展侧按职业或词条拆到 `roles/<role>/<RoleName>MovementHandler` 或 `modifiers/<modifier>/*MovementHandler`，聚合 bootstrap 只调用各 handler 的 `init()`。
- 体力消耗规则也可按 `*StaminaHandler` 拆分，复用移动 bootstrap；NoellesRoles 的厨师由 `CookStaminaHandler` 注册，启动疯魔时仅回满一次，规则跟随已同步的疯魔 profile，无需额外 tick/上限备份状态。

## 真实心情扣减 API

- 保护自然衰减或普通技能扣值使用 `PlayerMoodReductionApi.registerRule(id, priority, rule)`。`PASS` 继续，`APPLY` 允许扣减，`SKIP` 保留当前值。优先级越大越先执行，同优先级后注册者先执行，相同 ID 替换。
- 自然衰减规则在服务端和客户端预测中都执行。回调只读取同步状态和上下文里的当前值、目标值及来源。已有的 `setMoodDrainProtectionTicks` 继续用于固定时长的自然衰减保护。
- `setMood(float)` 保持普通扣值语义。已经成立的枪械误伤惩罚使用 `setMoodWithCause(..., GUN_FRIENDLY_FIRE_PENALTY)`，管理员指令使用 `ADMIN_COMMAND`，两者直接通过扣减保护。调用方需先完成相应的误伤判定或管理员权限校验。
- 任务回升、有效心情类型、回合重置及快照恢复继续由各自的流程处理。扩展按职业或词条注册保护规则，使用通用初始化让两端加载同一规则。

## 动态心情类型与结算阵营 API

- `Role#getMoodType()` 是职业基础属性；玩家运行时类型必须读 `PlayerMoodTypeApi.resolveMoodType(player)`，不要直接修改共享 Role。
- `registerResolver(id, priority, resolver)` 返回 `MoodTypeResult.pass()` 或 `override(REAL|FAKE|NONE)`。高 priority 优先，同优先级后注册优先，同 id 替换。无职业玩家固定 NONE；有职业的 NONE 可以被转换。
- resolver 在客户端与服务端都会执行，条件必须来自两端已同步的职业/词条/组件，不得依赖仅服务端 Map。resolver 不得改状态、发任务、发包或递归调用 `getMood/isLowerThanMid/resolveMoodType`。
- REAL/FAKE 转换统一影响下降、奖励、固定阈值补槽、崩溃、发任务资格、HUD 文案和预测；FAKE 底层心情归一为 1，再转 REAL 从满值开始。转换不完成或清除已有任务，NONE 暂停任务处理；HUD 扩展用 `MoodHudContext.effectiveMoodType()`，专属美术仍由 MoodHudApi 决定。
- NoellesRoles 聚合入口是 `NoellesRolesMoodTypeBootstrap`，具体规则放 `roles/<role>/*MoodTypeHandler` 或 `modifiers/<modifier>/*MoodTypeHandler`；当前入口有意为空，不注册善良/内鬼示例词条。
- `RoundEndFactionApi.registerRule(id, priority, handler)` 返回 `RoundEndFactionResult.pass()` 或 `moveTo(Faction)`。只在服务端写结算快照时执行，保留真实职业名/色、头像和死亡状态，复用现有全局结算同步。不要重新 mixin RoundTextRenderer 或改 RoundEndData 三参构造。
- 普通阵营迁移同时改变 `didWin`、个人胜负音效和回放 is_winner；CustomVictory 独立赢家和普通共胜额外赢家仍优先。迁移不等于实时阵营/杀手能力/结束条件转换，不能联动修改职业权重或 Harpy 分配池。
- NoellesRoles 聚合入口是 `NoellesRolesRoundEndBootstrap`，具体规则放 `roles/<role>/*RoundEndHandler` 或 `modifiers/<modifier>/*RoundEndHandler`。不要要求玩家仍存活才迁移，避免死亡队友失去结算归属；条件应在词条清理前的快照生成时读取。
- 生命周期随扩展已有组件/词条 reset；不为 resolver 建独立静态玩家缓存。涉及新运行态状态时评估时停回溯和两端同步，详细示例见 README 对应章节。

## 客户端循环环境音与冷启动回归

- 普通疯魔继续走 `PsychoModeClientApi.registerBackgroundAmbience`。其他条件循环音走 [BackgroundAmbienceApi](src/main/java/dev/doctor4t/wathe/api/client/sound/BackgroundAmbienceApi.java)。只有该封装内部直接调用 Ratatouille 的 `AmbienceUtil.registerBackgroundAmbience`。同一音轨只选一个入口，注册放在客户端初始化阶段。
- Ratatouille 1.4.3 首次实例为空会绕过条件。保留首次创建前的检查，之后交回父类处理重启和渐变。升级依赖时重新核对 `tryStarting` 和断线行为。不要在首秒全局静音、延迟所有音乐或修改玩家音量。列车条件直接从传入玩家所在世界取组件，保持原有非 INACTIVE 且车速大于零的规则。
- 在副本里先注册声音监听，再从全新 JVM 首次进单人和本地服务器。无人疯魔且静止时，检查前 100 个可操作 tick 及加载阶段的目标声音请求均为零。仅看下一刻音量或同进程重进会漏报。再测同曲去重、全场让位与恢复、跨维度、重连已有疯魔、资源重载、列车内外和欢迎公告。测试探针不能打进正式包。

## 疯魔模式 API

扩展职业要接入疯魔机制时，优先使用 `dev.doctor4t.wathe.api.psycho`，不要再 mixin `PlayerPsychoComponent`、球棒命中音效、`psycho_drone` 背景音或疯魔皮肤渲染器。

- 基础定义：用 `PsychoModeProfile.copyOf(PsychoModeApi.createDefaultProfile(), id)` 继承 Wathe 默认疯魔，再覆盖 `durationTicks`、`armour`、`grantedItems`、`hitSound`、`shieldSound`、`backgroundSound(sound, play)`、`visualSettings`、`nameTranslationKey` 等字段。
- 启动/结束：服务端用 `PsychoModeApi.start(player, profileId)` 启动；强制收束、回合清理、召集等场景用 `PsychoModeApi.stop(player, recordReplay)`，不要直接改 `psychoTicks/armour`。
- 需要超过初始持续时间时用 `PsychoModeApi.addRemainingTicks(...)`；动态增加护盾用 `PsychoModeApi.addArmourLayers(...)`，两者都会校验当前 profile 并同步组件。临时让位但之后仍需恢复同一次疯魔时用 `pause/resume` 和 `PsychoModeState`，真正结束仍用 `stop`。
- 有独立商店图标的 profile 应调用 `cooldownItem(item)`。跨职业压制用 `ensureMinimumCooldown` 托底冷却，不要在调用方维护 profile-to-item 硬编码表。
- `pause` 会回收 profile 临时物品且不写结束回放；调用方必须把快照存进同步/时间线状态，并在恢复失败（例如快捷栏空间不足）时保留快照重试。
- 查询状态：用 `PsychoModeApi.isActive(player)`、`isActive(player, profileId)`、`getActiveProfile(player)`、`getRemainingTicks(player)`、`getArmour(player)`，避免扩展依赖 CCA 内部字段。
- 枚举与清理专属图标冷却：用 `PsychoModeApi.registeredProfiles()` 读取只读 profile 快照；需要清除全部疯魔购买图标冷却时直接调用 `clearRegisteredProfileCooldowns(player)`。不要在黑客、召集或全场事件里硬编码 Wathe 与各扩展的疯魔物品清单。
- 授予物品：profile 的 `grantedItems` 会被 Wathe 打 `PSYCHO_GRANTED_PROFILE` 标记，结束时只回收该 profile 授予的临时物品，避免误删玩家自己持有的同类物品。
- 锁栏/防丢弃：默认锁 profile 授予物品；特殊武器可用 `lockedItemPredicate` / `meleeWeaponPredicate` 定义，不要再写 `ServerPlayNetworkHandler`、`PlayerInventory`、`MinecraftClient` 的锁槽 mixin。
- 护盾交互：穿盾/强制挡盾用 `PsychoModeApi.registerShieldRule(id, priority, handler)`，handler 读取 `PsychoShieldContext` 并返回 `BYPASS`、`BLOCK` 或 `PASS`。
- 声音与音乐：球棒/近战命中声音走 profile 的 `hitSound`，护盾声音走 `shieldSound`，背景音乐走 `backgroundSound` 和 `playBackgroundSound`；自定义背景音乐还要在客户端初始化调用 `PsychoModeClientApi.registerBackgroundAmbience(sound, intervalTicks)`。
- 皮肤：profile 可给默认 `PsychoVisualSettings.skin(...)`；扩展需要覆盖时在客户端用 `PsychoModeClientApi.registerVisualProvider(id, priority, provider)`。这是“profile 默认皮肤 + 扩展按优先级覆盖”的双层机制。
- Mood 显示：自定义疯魔完整/破损图标、跑马文本、文本颜色和倒计时条颜色用 `MoodHudApi.registerPsychoStyle(...)` 返回 `PsychoMoodHudStyle`；Wathe 统一按当前护盾是否大于 0 切换 body / hitBody，0 护盾 profile 启动后应直接显示破损图标。颜色 provider 可返回 `0xRRGGBB` 或 `0xAARRGGBB`，渲染器会重新写入 HUD 需要的 alpha。
- 回放名称：疯魔结束回放使用 `PsychoModeApi.REPLAY_MODE_NAME_KEY` 中的翻译 key，默认名称是 `psycho_mode.wathe.default`；疯魔护盾抵挡回放使用 `PsychoModeApi.REPLAY_SHIELD_NAME_KEY`，默认名称是 `psycho_shield.wathe.default`。扩展 profile 要给自己的 `psycho_mode.<modid>.<name>` / `psycho_shield.<modid>.<name>` 翻译，`replay.global.wathe.psycho_mode_end` 会显示成“%s的%s结束”，护盾抵挡会显示成“%s 的%s抵挡……”。
- 扩展代码组织：NoellesRoles、kinssaba 等扩展要按职业拆到 `roles/<role>/...PsychoHandler`，聚合 bootstrap 只调用各职业 `init()`，不要把所有疯魔规则塞进一个公共大类。

## 本能、HUD、手持物隐藏

### 本能透视

- 是否能开本能：`InstinctApi.registerAvailability(...)`
- 某目标颜色 / 隐藏：`InstinctApi.registerHighlight(...)`
- 返回 `PASS` 继续，`ENABLE` / `DISABLE` 或 `color(...)` / `hide()` 结束。
- 全局压制本能的效果应使用更高 priority 返回 `DISABLE`。

### 心情 HUD

- [README 的心情 HUD](README.md#心情-hud) 记录默认配色、贴图尺寸和扩展接入。定位时从 `InGameHudMixin#renderMainHud` 跟到 [`MoodRenderer#renderHud`](src/main/java/dev/doctor4t/wathe/client/gui/MoodRenderer.java)，回合和玩家状态清理从 `WatheClient` 注册的 `MoodRenderer.register()` 跟踪。
- 固定样式用 `MoodHudApi.registerRoleStyle`，短期覆盖用 `registerMoodProvider`，疯魔用 `registerPsychoStyle`。扩展通过 `MoodHudContext` 读取当帧显示值和有效类型。下箭头由显示值下穿阈值触发，上箭头由 `TaskCompletePayload.Receiver` 触发，完成包紧随长帧恢复时仍应播放。
- 条尾跳格先查 [`MoodHudStyle`](src/main/java/dev/doctor4t/wathe/api/client/mood/MoodHudStyle.java) 和 [`MoodHudBar`](src/main/java/dev/doctor4t/wathe/api/client/mood/MoodHudBar.java)。用 `barColor`、`hsvMoodBar`、`barGradient` 或 `moodBarWidthExact()` 保留浮点条宽。旧整数回调保留给已有调用。假心情收尾使用 Wathe 的 `moodAlpha()`，避免把 `hasMoodTasks()` 当作淡出条件。
- 动画竖条或拉伸优先核对 `assets/minecraft/atlases/gui.json` 的 `unstitch` 源帧范围和运行时 sprite ID，再查 `MoodHudContext.drawIconSprite`。职业动画统一使用拆好的 GUI 精灵，避免回退到 `drawIconFrame` 的独立纹理裁剪路径。
- 疯魔优先查 `MoodRenderer#renderPsycho`。每两 tick 一组残影、十二 tick 衰减，亮眼位移相对对应面具层。改动后检查满护盾、受击和初始零护盾，同时核对默认与自定义眼睛层。
- 联调先核对运行实例的 JAR 哈希，将 Wathe 与 NoellesRoles 同步到同一批次。测试在整合包存档副本用实际 HUD 截帧，覆盖星界使者普通与能力星芒、仇杀客七帧转职、真心情升降和假心情淡出。单独绘制帧表和只核对帧号都不足以排除拉伸。

### 时间 HUD

- 顶部时间替换 / 隐藏：`TimeHudApi.registerProvider(...)`
- 固定色特殊倒计时用 `TimeDisplay.showFixedColor(...)`
- 普通动态倒计时用 `showCountdown(...)` 或 `showDynamic(...)`

### 通用屏幕 HUD

- 普通右下角职业状态用 `HudOverlayApi.registerAliveRole(...)`，它会同时判断本地玩家职业和 Wathe 的 `GameFunctions.isPlayerAliveAndSurvival(...)` 存活定义。
- 非职业专属但仍只应给活人看的 HUD，例如被控制、被绑架、开局安全、停电提示、狙击镜遮罩，用 `HudOverlayApi.register(...)`，并在 provider 内显式检查 `context.aliveAndSurvival()`。
- `HudOverlayLayer.BEFORE_HUD` 适合尽早盖住画面的提示；`MAIN_HUD` 适合常规状态文字；`AFTER_HUD` 适合压在最上层的遮罩，需要复画快捷栏时调用 `context.renderHotbar()`。
- 同一 layer 内 priority 越大越晚渲染，因此会盖住低 priority 的 HUD。
- 扩展侧按职业和词条拆文件，聚合类只负责调用各 `register()`；不要把所有职业 HUD 塞进一个大类。
- 普通 HUD 不要再新增 `InGameHud` / `RoleNameRenderer` mixin；如果 API 已覆盖旧 mixin，要同步删除源码文件和 mixin json 条目。

### 物品 Tooltip

- 扩展物品的标准描述与冷却读秒使用 `ItemTooltipApi.registerItem(...)` / `registerItems(...)`，不要再注册自己的全局 `ItemTooltipCallback`。
- `.tooltip` 翻译允许使用 `\n` 分行；灰色描述、红色冷却文字和紧凑时间格式由 Wathe 统一处理。
- 读秒必须读取当前 `ItemCooldownManager.Entry` 的 `endTick - tick`，禁止使用 `GameConstants.ITEM_COOLDOWNS * getCooldownProgress(...)` 反推，否则 GunShotApi modifier、开局冷却和多来源冷却会显示错误。
- 真正的动态额外说明使用 `ItemTooltipApi.registerAppender(...)`；只有不走原版物品冷却管理器的业务冷却才读取扩展同步组件。
- tooltip 是客户端显示，不得作为服务端购买、攻击或能力合法性判断依据。修改 API 后按 Wathe、Harpy、NoellesRoles 顺序传递 jar 并编译。

### 准心图标 HUD

- 替换屏幕中心 3x3 准心或准心下方 10x7 小图标时用 `CrosshairHudApi.registerProvider(...)`，不要再 mixin `CrosshairRenderer`。
- 只在默认准心后额外补进度条时用 `CrosshairHudApi.registerOverlay(...)`，例如时停者怀表冷却/蓄力条。
- Provider 返回 `PASS` 表示继续交给后续 provider 或 Wathe 默认准心；返回 `HANDLED` 表示本帧已处理完，包含狙击枪开镜这种“故意隐藏默认准心”的情况。
- 扩展侧按职业或词条拆文件，聚合类只调用各 `register()`；准心只是客户端提示，服务端仍必须重新校验职业、存活、冷却、距离和目标合法性。

### 手持物隐藏

- 某职业某物品隐藏：`HeldItemInvisibilityApi.registerHiddenItem(role, item)`
- 多物品：`registerHiddenItems(...)`。需要跨职业主动隐藏及原版 Actionbar 提示时，使用 `registerHiddenItem(item)`。
- 动态状态隐藏：`registerRule(...)`
- API 已处理“本人 F5 看自己仍可见、死亡 / 旁观 / 创造可见、只隐藏局内存活玩家视角”的边界，不要在扩展里重复写整套渲染 mixin。

## 背包按钮和分页

扩展要在背包里加按钮时，优先接 `dev.doctor4t.wathe.api.client.inventory`，不要再新增 `LimitedInventoryScreen` / `InventoryScreen` / `CreativeInventoryScreen` 的 screen mixin。

- `InventoryScreenType.LIMITED`：Wathe 局内限制背包，职业选人按钮通常只挂这里。
- `InventoryScreenType.VANILLA`：原版玩家背包，适合图鉴、帮助入口等非职业状态按钮。
- `InventoryScreenType.CREATIVE`：创造背包，适合 StarryExpress 指南书这类创造模式也要显示的入口。
- 扩展在客户端初始化时用 `InventoryButtonApi.registerProvider(id, priority, provider)` 注册。provider 返回 `null` 表示当前 screen 不需要按钮。
- `InventoryButtonContext.addWidget(groupId, widget)` 会把 widget 加入命名分组；动态列表用 `replaceGroup` / `clearGroup` / `setGroupVisible`，不要直接操作 screen 内部 children。
- “删除 widget”在 API 里表现为隐藏、禁用和解除焦点，目的是兼容 MC screen 内部列表没有稳定公开删除接口的情况。
- 需要 NoellesRoles 同款换页时使用 `InventoryButtonLayout`、`InventoryPageState`、`InventoryPageSwitchWidget`。Wathe 会在开局、停局、结算完成、断线时统一 reset 页码。
- 输入框或二阶段选择期间禁止 E 键关背包时，在 `InventoryButtonExtension.allowInventoryKeyClose(...)` 返回 `false`，关闭时清理静态输入状态放进 `close(...)`。
- 变形怪这类“点击后头像和翻页按钮都要消失”的场景，应让头像和翻页按钮共享同一个可见性条件或同一个 group，避免只隐藏一部分按钮。

## 胜利、死亡和回放

### 临时参与者与代理死亡

- 击杀历史与真实尸体从 `DeathContext.attributedKillerUuid()` 读取本次归因。使用 `confirmedDeath()` 检查击杀成立，按玩法排除自杀。确认后仍需要保留先前结果的机制应在延迟复活、特殊存活恢复前处理。
- 毒发入口随本次死亡请求传入 `poisoner` UUID 和毒物快照。尚未发作的毒不参与其他死因归因。需要离线归因的延迟伤害通过 `DeathContext.ATTRIBUTED_KILLER_KEY` 随附加死亡数据传入实际来源，也可在 `registerBeforeAttempt` 中通过 `attributeKillerTo(uuid)` 指定代理攻击的真实所有者。`replay_actor` 专用于回放身份。
- 回放中需要以离线尸体快照兜底时调用 `ReplayGenerator.formatPlayerName(uuid, name, role)`，沿用既有显示模式。

需要让一个玩家暂时操作另一名玩家的身体、但仍保留两人的真实职业身份时，使用 `PlayerParticipationApi.register(Rule)` 声明玩法维度，不要改写真实角色表。`effectiveRole(world, uuid, assigned)` 按注册顺序传递有效职业；`countsForVictory`、`canUseShop`、`ticksMood` 和 `canChangeCamera` 必须由所有规则同意；`taskBeneficiary` 使用首个返回不同玩家的规则作为任务收益归属。

时停扩展的玩家/世界组件、`TimekeeperSnapshotParticipant` 和 `TimekeeperRewindListener` 共用同一组外部 ID 唯一性校验；同一扩展同时注册快照参与者和生命周期监听器时，必须使用两个不同的 `Identifier`。重复 ID 会在模组初始化期直接抛出异常，而不是延迟到第一次回溯。

- `GameWorldComponent.getRole(...)` 返回有效职业；结算、身份历史和真实职业判断使用 `getAssignedRole(UUID)`。不要把临时有效职业写回真实角色表。
- `countsForVictory` 接入 `GameFunctions.isPlayerEliminated(...)` 与 `VictoryApi` 的存活名单，用于判断该玩家是否再额外占一个胜负席位；它不改变 `isPlayerAliveAndSurvival(...)` 或游戏模式。
- `canUseShop` 在 `ShopApi.resolveShop(...)` 过滤商品，并用于 Murder 默认被动收入入口。它不会自动拦截任意扩展自己直接发放的金币。
- `ticksMood` 在 `PlayerMoodComponent.serverTick()` 前过滤整套心情/任务 tick。镜像任务应由一侧驱动，另一侧只复制状态；任务分配与完成仍通过 `MoodTaskApi` 规则明确控制。
- `taskBeneficiary` 统一 Wathe 任务完成事件、收益与完成回放的受益玩家，避免镜像双方重复完成同一任务。
- `canChangeCamera` 在 `ServerPlayerEntity#setCameraEntity` 和旁观传送包入口检查视角。旁观传送没有已解析目标上下文，锁视角规则应对 `target == null` 返回拒绝。
- `PlayerLifeStateComponent.isRoundDead()` 独立于 `isForensicallyDead()` 和 alive override。它记录本局 Wathe 确认过的正式死亡，用于区分死者与管理员临时旁观；新局/玩家重置时清除。不能用它替代 `GameFunctions.isPlayerSpectatingOrCreative` 或特殊存活授权。

代理身体死亡可在 `DeathContext` 上调用 `markProxyDeath()`。`confirmedDeath()` 对代理死亡返回 `false`。Wathe 仍记录本次死亡并执行死亡频道等流程，但会跳过默认击杀奖励、尸体生成、代理物品掉落和平民死亡加时。后续 `DeathApi` handler 仍会执行；自定义连杀、赏金、招募等真实淘汰副作用必须显式检查 `isProxyDeath()` / `confirmedDeath()`。

`GameEvents.BEFORE_ROUND_END_SNAPSHOT` 在结算读取玩家职业、模式和死亡状态之前触发；`BEFORE_GAME_STOP` 在切换停局状态和大厅重置之前触发。成对库存或控制关系应在前一个事件前解除以保证结算快照，在后一个事件也应确保管理员直接停局等路径可以清理。两者用途不同，不可互相替代。

特殊胜利优先接入 `VictoryApi`：

- 不参与：`VictoryApi.VictoryResult.pass()`
- 拖住普通结算：`VictoryApi.VictoryResult.keepRunning()`
- 普通阵营共胜：`VictoryApi.VictoryResult.vanillaWin(...)`
- 独立胜利：`VictoryApi.VictoryResult.customWin(...)`
- 主动立即结束：`VictoryApi.endGameWithCustomVictory(...)`

新增独立胜利必须明确：

- 只剩自己是否独胜；
- 是否允许杀手 / 乘客共胜；
- 是否需要拖住 `TIME` 超时结算；
- 死亡队友 / 伴侣是否也要写进胜利阵营；
- 结算页颜色和翻译 key。

枪击接管、左轮误伤惩罚、枪械客户端目标覆写和开火后冷却修正优先接 `dev.doctor4t.wathe.api.combat.GunShotApi`。客户端武器射线优先接 `WeaponTargetingApi`，按“视觉目标 TARGET / 真实攻击 ATTACK”选择对应入口。扩展侧要按职业或词条拆 handler，再由聚合 bootstrap 注册；不要再 mixin `GunShootPayload`、`RevolverItem` 或 `DerringerItem` 的通用流程。

## 球棒、匕首攻击、手雷爆炸与掉落物拾取 API

- 独立球棒通过 `BatAttackApi.registerBat(item, modeResolver, customHitHandler)` 在通用初始化注册。资格解析器两端调用，只读同步状态。按物品查询，`PASS` 回退原版球棒与已有疯魔 profile，`DISABLED` 吞掉攻击并隐藏球棒表现。
- `LETHAL` 和 `CUSTOM` 都要求满蓄力。前者通过 Wathe 标准球棒死因、命中回放和死亡保护链，后者仅在服务端处理自定义效果。`DEBUG_LETHAL`、`DEBUG_CUSTOM` 分别免蓄力执行致死和自定义回调，只给非存活且非旁观玩家使用。
- 准心、持握姿势、隐藏目标攻击选择和右键蓄力保护统一查询 `BatAttackApi.isBatWeapon`，扩展使用已有接口，避免再次包装 `PlayerEntity#attack`。

- 匕首客户端目标走 `KnifeAttackApi.registerTargetRule(...)`，按 `KnifeTargetContext.Purpose.VISIBLE / ATTACK` 区分准心与真实发包；不要再 mixin `KnifeItem#getKnifeTarget`。
- 匕首蓄力和命中反馈的声音走 `KnifeAttackApi.registerSoundRule(...)`。`PREPARE` 由 `KnifeItem#use` 在两端查询，目标为空；`STAB` 由服务端 `KnifeStabContext#playDefaultFeedback` 查询。规则只读已同步职业和物品，返回 `MUTE` 只禁止播放对应音效。自定义命中处理需要播放 Wathe 默认声音时也先调用 `shouldPlaySound(...)`。
- 聊天扩展需要定向发送时，可通过 `DebugIdentityCommunication.tryBroadcast(..., mayReceive)` 保留 Wathe 的调试身份。接收条件应用于每位玩家，返回 false 时再由扩展转发原签名消息。
- 匕首服务端命中走 `KnifeAttackApi.registerStabHandler(...)`。Wathe 会权威校验主手匕首、按碰撞箱口径计算的三格距离和 ATTACK 权限；只有玩法存活攻击者需要通过匕首冷却检查，普通非存活攻击者必须保留“可刺杀存活目标且无匕首 CD”的旧行为。扩展返回 `HANDLED` 或 `CANCEL` 后默认玩家刺杀不再执行。
- `UseAction.SPEAR` 这类蓄力匕首在成功命中后不要再调用 `swingHand(...)`；举刀/收刀姿势已经表达攻击动作，额外挥手只会造成重复动画。刺中声音、回放、死亡和冷却仍按各自流程执行。
- Wathe 默认匕首刺杀后的冷却修正走 `KnifeCooldownApi.registerCooldownModifier(...)`，扩展不要再 mixin `KnifeStabPayload.Receiver`。
- `KnifeCooldownContext` 提供攻击者、目标、服务端使用物品快照、对局组件、基础冷却和默认是否会写入冷却。modifier 在 `GameFunctions.killPlayer(...)` 返回后调用，因此可以消费 DeathApi 确认死亡阶段写入的一次性标记。
- 匕首 modifier 是流水线：priority 越大越先执行，后续规则读取已修正的 `currentCooldown`，最终自动限制为非负数。只缩短冷却时使用 `Math.min(currentCooldown, targetTicks)`，不要覆盖其它规则更短的结果。
- 扩展手雷用 `GrenadeApi.registerThrowableItem(...)` 加入直投/蓄力模式，用 `registerExplosionHandler(...)` 修改爆炸。`GrenadeExplosionContext` 已拆出默认声音、粒子和玩家伤害；不要再 mixin `GrenadeThrowModePayload.Receiver` 或 `GrenadeEntity#onCollision`。
- 手雷 handler 不得再次调用 `super.onCollision(...)` 或自行 `discard()`；实体生命周期由 Wathe 统一结束。假手雷等无伤害变体必须显式过滤职业召唤物/播放体附加处理，避免只取消玩家伤害。
- 普通 `ItemEntity` 拾取走 `ItemPickupApi.registerRule(...)`，服务端是最终权威。`PASS` 继续询问并在最后回退 Wathe 默认规则，`DENY` 取消拾取，`ALLOW` 覆盖 Wathe 的职业/枪械限制。
- `ALLOW` 不直接交付物品，而是继续调用原版 `ItemEntity#onPlayerCollision`；拾取延迟、owner、背包空间、统计、进度准则和 Wathe 拾取回放都不得在扩展里重写。
- 强制缴械、重伤、招募等 `DENY` 规则必须使用高于普通拾取特权 `ALLOW` 的 priority。扩展按 `roles/<role>/*ItemPickupHandler` 或 `modifiers/<modifier>/*ItemPickupHandler` 拆分，聚合类只调用 `init()`。
- 该拾取 API 不接管箭、三叉戟和扩展自定义投射物的 `tryPickup`；这些实体仍由自身的拾取实现负责。

死亡保护优先接 `AllowPlayerDeath` 或各扩展已有死亡引导器；击杀奖励、重复死亡吞噬、致死确认前转化、确认死亡后清理、心情重置前处理和尸体生成回调优先接 `dev.doctor4t.wathe.api.death.DeathApi`，不要把大量死亡特判堆到主类或 mixin `GameFunctions.killPlayer(...)`。

`DeathApi` 优先级约定：重复死亡保护最高，其次是特殊存活保护、死亡流程状态、回放上下文、致死确认前拦截、普通逻辑、确认死亡后的奖励 / 二段机制、最终清理。priority 越大越先执行；同 priority 后注册的规则先执行。

需要新死因或技能事件时同时补：

- 事件 id / death reason id；
- `GameRecordManager` 记录；
- `ReplayRegistry` 格式器；
- `zh_cn.json` / `en_us.json` 翻译；
- 回合结束和玩家重置清理。

回放数据尽量存稳定 id、UUID 和必要显示名兜底；展示文字用 `Text.translatable(...)` / `Component.translatable(...)`，不要把中文句子硬编码进记录数据。

### 回溯职业修正（Replay timeline correction）

时停/时间回溯类扩展在最终历史帧落地后，如果只静默修改运行时职业表，Wathe 回放仍会沿用初始职业快照和此前的 `ROLE_CHANGED` 时间线。此时必须使用：

```java
GameRecordManager.recordRoleCorrection(world, playerUuid, oldRole, newRole);
```

该方法写入 `ROLE_CHANGED` 结构，并带有 `rewind_role_restore=true` 与回溯终点 tick。`ReplayGenerator` 会将其视为职业时间线屏障：不显示修正事件本身，修正后的职业用于后续事件；位于屏障之前但 tick 晚于回溯终点的旧职业变化不会再次覆盖修正结果。

接入约束：

- 先恢复扩展自己的 CCA/世界组件和运行时职业映射，再记录 correction；
- correction 只用于回放时间线，不触发 `ModdedRoleAssigned`、职业开局物品或任务初始化；
- 正常时间线中的真实转职仍使用 `recordRoleChange(...)` 或 `GameWorldComponent.addRole(...)`；
- `ReplayGenerator.sendLiveEvent(...)` 与完整回放都会隐藏 correction 事件，但都会应用它对后续职业缓存的影响；
- 不要把 `GameWorldComponent` 整体加入时停快照来解决回放问题，除非同时评估角色变更副作用和全局配置回滚。

## CCA、网络包和客户端分层

需要跨 tick、死亡、掉线、回合重置、客户端显示的状态，优先建 CCA 组件：

- 玩家状态：entity component
- 世界共享状态：world component
- 跨维度 / 全服唯一状态：scoreboard component
- 只给本人显示的状态用 `shouldSyncWith` 限制同步范围
- 所有人可见的标记 / 外观 / HUD 状态可同步给所有人，再由客户端 handler 判断观看者身份
- 默认私有、但少数职业客户端需要观察目标状态的玩家组件，按组件和观察者注册窄规则。Wathe 内置组件使用 `PlayerComponentSyncApi.registerObserverRule(...)`；扩展自有组件使用 `registerNbtObserverRule(...)`，并保证收到空 NBT 能清空客户端状态。局中转职后可用 `syncTrackedToRecipient(...)` 补发当前追踪目标，禁止为此恢复全员同步。
- 原生本能会在客户端读取无辜目标 `PlayerMoodComponent.getMood()`；必须保留 `game/instinct/InstinctMoodSyncHandler` 的内置观察规则，按 `canUseKillerFeatures` 兼容扩展杀手并覆盖旁观/创造视角，不能把心情一概收窄为仅本人，否则本能恒绿。颜色阈值与 5 tick 校准保持既有语义。

网络包规则：

- C2S 包只表达玩家意图，服务端必须重新校验职业、存活、冷却、距离、目标合法性和对局状态。
- S2C 包只同步客户端渲染所需状态，不要让客户端决定服务端玩法结果。
- 新增 packet 要补 payload codec、注册入口、接收器和初始化调用顺序。

客户端代码：

- HUD、屏幕、相机、模型谓词、按键、渲染混入放 `src/client/java`；普通屏幕 HUD 优先接 `HudOverlayApi`，准心图标优先接 `CrosshairHudApi`，准心名字 / 目标文字优先接 `RoleNameHudApi`，只有 API 不够表达时才保留窄 mixin。
- 服务端逻辑、物品行为、死亡、任务、胜利、组件注册放 `src/main/java`。
- client mixin 注册到 `*.client.mixins.json`，common/server mixin 注册到主 mixin json。

## 常见需求类型处理模板

### Wathe 接口公开化

1. 找出现有扩展的重复 mixin / helper。
2. 在 Wathe 设计一个窄 API：注册 handler、priority、PASS 语义、上下文 record；背包按钮类需求优先考虑 `InventoryButtonApi` 的 screen type、group 和 lifecycle，普通屏幕 HUD 优先考虑 `HudOverlayApi` 的 layer 和存活过滤。
3. 疯魔类需求优先抽成 `PsychoModeApi` profile / shield rule / client visual provider；持续时间、护盾、授予物品、锁栏、声音、背景音乐、皮肤、结束回放名称都应由 profile 或对应 handler 表达。
4. Wathe 原逻辑改成先询问 API，再走默认行为。
5. 把 NoellesRoles / kinssaba 中相关逻辑接入 API；StarryExpress 只在指南书或装饰功能涉及对应客户端 API 时接入。
6. 删除或停用已不需要的扩展 mixin，并同步 mixin json。
7. 如果新增或调整了 API，同步更新 Wathe / 扩展 README 与 AGENTS，避免后续维护继续按旧 mixin 路线开发。
8. 编译 Wathe，复制 jar，再编译受影响扩展。

### 商店 / 经济改动

1. 先读 `README_SHOP_CURRENCY_API.md`、`ShopApi`、`EconomyApi`、`PlayerShopComponent`、`StoreRenderer`。
2. 明确是改默认杀手商店、职业专属商店、货币 HUD、任务收益、击杀收益还是被动收入。
3. 判断扩展是否应完整继承价格，还是只读某个 option 的某种货币。
4. 价格、收入、HUD 坐标和阈值放常量。
5. 渲染改动必须关注背景框、居中、多行向上扩展、余额到 0 的过渡动画。

### 玩家体力 / 移动机制改动

1. 先读 `PlayerStaminaComponent`、`PlayerStaminaApi`、`PlayerMovementApi`、`GameConstants`、`GameWorldComponent`、`PlayerEntityMixin` 和 `LivingEntityMixin`。
2. 明确要改的是体力存储、体力消耗 / 恢复、体力上限、速度叠加、疾跑起跳额外速度、心情惩罚档位，还是体力归零后的自主移动 / 跳跃限制。
3. 所有体力、速度、心情阈值和惩罚数值放 `GameConstants`；需要跨世界保存 / 同步的开关放 `GameWorldComponent`。
4. 扩展侧只调用 `PlayerStaminaApi` 或注册 `PlayerMovementApi.registerSpeedModifier(...)`，不要再新增 `PlayerEntity#getMovementSpeed`、`LivingEntity#travel`、`LivingEntity#jump` 这类重复 mixin。
5. 改了 Wathe API 后，先编译 Wathe，复制新 jar，再编译 NoellesRoles / kinssaba 等受影响扩展。

### 新职业 / 新词条

1. 明确中文名、英文 id、阵营、职业色、MoodType、是否能看时间、最大冲刺时间。
2. 注册角色 / 词条和 Harpy 最大数。
3. 需要状态就建组件，需要交互就建 packet，需要商店就接 `ShopApi`。
4. 补开局分配、重置、回合结束清理、死亡保护、胜利规则、回放、语言文件和客户端表现。
5. 编译并检查服务器启动风险，尤其是集合重复、mixin 注入点和映射命名。

### bug 修复

1. 记录现象、复现步骤、期望结果。
2. 用 `rg` 找入口和最近改动，不凭名称猜。
3. 先判断是服务端逻辑、客户端显示、同步、配置、mixin 注入点还是依赖 jar 过旧。
4. 修复后至少编译直接受影响项目；跨 Wathe API 的修复要做完整 jar 传递和扩展编译。

## 编译和 jar 传递顺序

只改 Wathe：

```powershell
cd "D:\哈比快车最新源码\wathe\Wathe - 副本1"
.\gradlew.bat build
```

Wathe 改动会影响扩展时，复制输出 jar：

- 到 Harpy：`D:\哈比快车最新源码\harpymodloader\HarpyModLoader1\libs`
- 到 NoellesRoles：`D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\libs`
- 到 kinssaba：`D:\哈比快车最新源码\kinswathe\kinssaba\libs`
- 到 StarryExpress：`D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2\libs`

Harpy 的 `build.gradle` 使用固定文件名：

```text
libs/wathe-${tmm_version}.jar
```

当前 `tmm_version=1.3.4-1.21.1`，所以 Harpy 侧要确保存在：

```text
libs/wathe-1.3.4-1.21.1.jar
```

如果 Wathe 改了 Harpy 需要的 API，顺序是：

```powershell
cd "D:\哈比快车最新源码\wathe\Wathe - 副本1"
.\gradlew.bat build

cd "D:\哈比快车最新源码\harpymodloader\HarpyModLoader1"
.\gradlew.bat build
```

然后把新的 `harpymodloader-*.jar` 放进 NoellesRoles、kinssaba、StarryExpress 等需要本地 Harpy 的 `libs`。

扩展编译：

```powershell
cd "D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1"
.\gradlew.bat build

cd "D:\哈比快车最新源码\kinswathe\kinssaba"
.\gradlew.bat build

cd "D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2"
& "D:\gradle-9.4.1\bin\gradle.bat" build
```

StarryExpress 当前只构建指南书和装饰内容；其源码路径虽然位于 `src`，构建目录仍是父目录 `StarryExpress1.3.2`。

## 后续提示词简化格式

用户后续可以少写路径，直接写：

```text
请按 Wathe 根目录 AGENTS.md 的流程处理。
任务类型：接口公开化 / Wathe 功能 / 扩展职业 / bug 修复 / 商店经济 / 胜利结算 / HUD 外观
目标工程：Wathe / Harpy / NoellesRoles / kinssaba / StarryExpress（指南书） / 多工程联调
需求：
复现或现状：
期望：
参考文件或参考职业：
是否先只给方案：
是否允许修改扩展：
编译要求：
中文注释：需要详细中文注释
```

如果用户没写“先只给方案”，默认应在读完源码后直接实现、编译并汇报结果。

## 客户端输入和 Reset 公开化

- 扩展不得再 mixin `KeyBinding`、`Keyboard`、`Mouse`、`MinecraftClient#doAttack`、`doItemUse`、`doItemPick` 或 `handleBlockBreaking`；统一使用 `dev.doctor4t.wathe.api.client.input.ClientInputApi`。
- 输入规则按 priority 从高到低执行；`PASS` 继续、`ALLOW` 保留原版并停止低优先级、`BLOCK` 取消。KeyBinding 可用 `KeyResult.override(...)`，自定义最终动作可用 `ActionResult.handled(...)`。
- 清短按缓存使用 `ClientInputApi.clearPressQueue(...)`；同时释放持续状态使用 `releaseKey(...)`；需要特殊相机读取真实绑定时使用 `isPhysicallyPressed(...)`，扩展不得自行 accessor `timesPressed` / `boundKey`。
- 最终动作规则只是客户端体验层，服务端攻击、物品和 packet handler 必须继续做权威校验。
- 世界组件必须在新局分配前清理时使用 `GameEvents.ON_BEGIN_INITIALIZE`；Harpy 玩家组件重置使用 `ResetPlayerEvent`。不要再新增 `GameFunctions#resetPlayer/initializeGame/finalizeGame` reset mixin。
- 扩展按“一个客户端输入 bootstrap + 多个职业/词条 `*InputRules`”和“一个 reset bootstrap + 多个职业 `*ResetHandler`”拆分，聚合类只负责调用注册方法。

## 准心名字动态附加行 API

- `RoleNameHudApi.registerAdditionalLine(...)` 是职业/词条准心附加信息的首选入口。
- provider 只返回 `RoleNameHudApi.AdditionalLine`，不要自行 push 矩阵或写固定 Y 坐标。
- `Placement.BELOW_COHORT` 会排在名字和“杀手同伙”之后；`Placement.ABOVE_NAME` 会排在名字之前。
- `Placement.ABOVE_ROLE_DETAILS` 会排在职业详情、阵营和名字等全部基础信息之前，适合全局状态提示。
- Wathe `RoleNameRenderer` 负责收集所有 provider、补透明度、计算行距；扩展只提供文字、颜色和缩放。
- `registerExtraHud` 仅用于尚未迁移的兼容 HUD。新增或重构 HUD 时必须迁移到动态附加行，避免与 Harpy 同伙行重叠。
- 修改该 API 后必须先构建 Wathe，将非 sources jar 替换到 HarpyModLoader、NoellesRoles、kinssaba 等依赖工程，再按依赖顺序构建。

## 观察者身份显示公开 API

- 入口为 `api/client/appearance/ObserverRoleDisplayApi`，玩家显示身份用 `registerPlayerDisplay`，尸体透视色用 `registerBodyColor`。
- 规则包含稳定 id、priority 和只读上下文，null 表示 PASS，同优先级后注册优先，同 id 替换。所有身份覆盖经过 `isPlayerSpectatingOrCreative` 的普通非存活边界。
- 观察者本能最高优先级在内部调用显示 API，扩展覆盖优先级在该独立注册表中比较。Wathe 尸体入口位于 `client/instinct/ObserverBodyInstinctHandler`，Harpy 玩家入口位于自身 observer 包。
- `PlayerDisplay.role` 供职业名、职业色和阵营使用，`detailsSourceUuid` 供 Harpy 读取身体词条。`RoleNameHudApi.TargetLineContext` 提供该 UUID，并保留旧三参数构造入口。
- 灵媒原尸体的覆盖色取自接受召唤前 `getAssignedRole` 的颜色，保存在具体尸体的 `noellesroles:medium_body_color` CCA。Wathe 的死亡职业和验尸快照继续按既有机制保存。
- 修改身份显示 API 后，更新本项目 README、相关尸体 API 文档及 Harpy/Noelles 文档，按依赖顺序构建和复制非 sources jar。


## 可疾跑失明、疯魔音乐让位与延迟复活

- 失明仍由服务端发放并同步。客户端用 `BlindnessSprintApi.registerRule(id, priority, rule)` 读取实际失明及其同步来源，自有失明可返回 `ALLOW`。同 ID 替换旧规则，高优先级先执行。`PASS` 继续判定，`BLOCK` 保留失明起跑限制。雾效、体力与其它起跑条件沿用原流程。
- 全场时刻用 `PsychoModeClientApi.registerBackgroundSuppression(id, predicate)` 让位疯魔背景音乐。任一规则生效就停止已经登记的疯魔环境声并禁止重启。解除后由仍生效的 profile 恢复，服务端疯魔、护盾和视觉继续运行。
- 延迟复活可在死亡确认阶段调用 `DeathContext.requireBody()` 请求生成标准尸体，并用 `retainItemOnDeath(item)` 保留本次默认掉落中的指定物品。代理死亡继续跳过尸体与掉落。查看与交互使用 `TargetVisibilityApi` 分别控制。
- `PlayerParticipationApi.canChangeCamera` 同时约束原版旁观左键、潜行退出和旁观传送包。扩展显式调用 `setCameraEntity` 绑定与还原镜头。

## 按玩家放行的门碰撞与体力倍率

- 按玩家穿门走 `DoorCollisionApi.registerRule(id, priority, rule)`，与 `DoorApi` 的门组事务分开。两端从已同步状态判断；用 `Context.type()` 选择 `WATHE`、`MINECRAFT_DOOR`、`MINECRAFT_TRAPDOOR`、`MINECRAFT_FENCE_GATE`，用 `DEFAULT` 让后续规则判断。Wathe 注册的普通门也归入 `WATHE`。
- 正常体力消耗倍率走 `PlayerStaminaApi.registerConsumptionMultiplier(...)`。倍率在 `PASS/CONSUME/SKIP` 判断后累乘，`drainStamina` 等强制扣值忽略倍率。扩展需要自己按 `SPRINT/WALK/CUSTOM` 筛选来源。
- 消耗型护盾在 `AllowPlayerDeath` 拦截时调用 `DeathApi.markShieldAbsorbed(victim)`，后续可通过 `DeathContext.blockedByShield()` 识别。常驻免疫、替死和致死转化保留自己的阶段语义。
- 相关说明见 [门组与碰撞 API](README_DOOR_API.md) 和 [体力 API](README_STAMINA_API.md)。
