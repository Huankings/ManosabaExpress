# Wathe 客户端启动优化与实测

## 2026-12-29 · Manosaba Express V2.1.2

**在本机 PCL 做五组交替常规复启，从点击到可按 Enter 的中位数由 31.942 秒降到 28.475 秒，节省 3.467 秒（10.9%）。** 两版均为本地直载，使用已经验收的界面。自动更新、首次生成映射和手动停在确认页的时间单独处理。个人复测见 [两个测试版本及读数工具](README_BOOT_TEST_INSTANCES.md#自己比较启动时间)。

### 对照条件

| 条件 | A 界面基线 | B 启动优化 |
| --- | --- | --- |
| Wathe | 12 月 29 日 UI 验收版，SHA-256 前 12 位 `C7F25BCD130D` | [本轮构建](<D:/WatheBootQA-1226/speed-1229/bundle/wathe-1.3.4-1.21.1.jar>)，前 12 位 `2925CE0EB073` |
| Fabric Loader | 0.17.2，配套 ASM 9.8、Sponge Mixin 0.16.3 | [0.18.4](https://github.com/FabricMC/fabric-loader/releases/tag/0.18.4)，配套 ASM 9.9、Sponge Mixin 0.17.0 |
| 其它模组 | 同一份 82 个 JAR | 逐个核对与 A 一致 |

每个版本共 83 个模组文件，包含 ModernFix 5.25.1、Modern UI 3.13.0.1、Handcrafted、Iris、Sodium、ReplayMod 和语音模组。保留相同的中文、资源包、标准菜单、视距 23、模拟距离 12、四级 mipmap 和原音频设置。Fabric 还会加载嵌套库，菜单显示的模组数量可能高于文件数。两组均不运行 PCL 启动内存清理。本次没有再次计入 12 月 26 日已实现的首启优化。

### 分组结果

每次启动新 JVM，按顺序交替进行。表内为秒。PCL 使用自带 Java 21.0.7、854×480 窗口、自动分配 4,812～5,734 MiB 的最大堆。脚本使用本机 Microsoft OpenJDK 21.0.9、1280×720、固定最大堆 4,812 MiB，从创建 Java 进程前起算。两个实验各自比较 A 和 B，不能用两列的绝对差值计算启动器开销。

| 组 | PCL 顺序 | PCL A | PCL B | 脚本顺序 | 脚本 A | 脚本 B |
| --- | --- | ---: | ---: | --- | ---: | ---: |
| 1 | B → A | 32.619 | 28.918 | A → B | 27.286 | 23.107 |
| 2 | A → B | 30.280 | 29.336 | B → A | 24.613 | 22.527 |
| 3 | B → A | 30.137 | 27.967 | A → B | 24.656 | 23.239 |
| 4 | A → B | 32.074 | 28.475 | B → A | 25.504 | 22.646 |
| 5 | B → A | 31.942 | 27.626 | A → B | 24.505 | 22.137 |
| **中位数** | | **31.942** | **28.475** | | **24.656** | **22.646** |

[PCL 明细](<D:/WatheBootQA-1226/speed-1229/reports/pcl.csv>) · [脚本明细](<D:/WatheBootQA-1226/speed-1229/reports/ready.csv>) · [无计时模组的人工验证](<D:/WatheBootQA-1226/speed-1229/reports/manual.csv>)

两边使用同一份外置探针，确认标题屏幕已活动、载入遮罩已移除、就绪文案已绘制。探针当帧发送 Enter，等待多人按钮在画面内真正命中，再点击并检查列表。20 次常规计时全部通过，均在前台。主菜单可操作的 PCL 中位数从 32.598 秒降到 29.137 秒，打开多人列表从 32.873 秒降到 29.420 秒。没有连接外部游戏服务器。

两个新建 PCL 目录分别首次生成 Fabric 映射，A 用时 43.358 秒、B 用时 39.385 秒，各一次，仅作参考。测试没有清空系统文件缓存或重启电脑。撤下临时探针后再手动启动两版，ModernFix 报告 31.314 和 29.620 秒，确认等待、Enter、左键、空格拦截、多人列表和正常退出。工具用同一行日志统计，起点与点击 PCL 不同。实机图见 [A 启动页](<D:/WatheBootQA-1226/speed-1229/reports/A-ready.png>)、[B 启动页](<D:/WatheBootQA-1226/speed-1229/reports/B-ready.png>) 和 [B 主菜单](<D:/WatheBootQA-1226/speed-1229/reports/B-menu.png>)。

### 节省发生在哪里

固定堆脚本中，从 JVM 启动到资源加载开始由 18.112 秒降到 16.068 秒，资源加载至回调返回由 6.764 秒降到 6.437 秒，模型烘焙由 1.931 秒降到 1.781 秒。进程峰值工作集中位数为 2,330.2 和 2,179.0 MiB，采样内 GC 累计时间为 732 和 622 毫秒。各段独立取中位数，模型烘焙属于资源加载的一部分，不能相加。个别轮次 B 的资源加载较慢。主要收益在资源加载之前。

- 本机旧版 Mixin 的 `Bytecode.getOpcodeName` 会反射枚举字段，JFR 中出现了大量 `Class.copyFields`。新加载器配套的 Mixin 直接查指令名表。这里只换 B 的客户端运行库，保留原工程的编译依赖和 A 的加载器。
- [DataSyncReachability](src/main/java/dev/doctor4t/wathe/client/startup/DataSyncReachability.java) 与 [DataSyncStartupMixin](src/main/java/dev/doctor4t/wathe/mixin/client/DataSyncStartupMixin.java) 让原本同步的 Mojang 无凭据连通性 GET 和原版初始化并行。DataSync 仍在原位置拿到真实响应或异常，慢网络可能仍需等待。不会提前初始化数据注册表、跳过登录或改变支持者校验。按实际选中的 DataSync 0.9.0 或 0.10.2 启用，本包运行时选中后者。
- [HandcraftedQuadCache](src/main/java/dev/doctor4t/wathe/client/model/HandcraftedQuadCache.java) 只在一次同步烘焙内按旋转、Sprite、父元素、面和方向的引用复用。UV 锁定、其它命名空间及特殊类型走原路径。在 `finally` 中释放本轮索引。检测到的独立家具面对象由 1,626,162 个降到 194,291 个。面对象数与绘制数量、节省的秒数没有固定换算关系。
- [HandcraftedHighlightMixin](src/main/java/dev/doctor4t/wathe/mixin/client/HandcraftedHighlightMixin.java) 只对带颜色的家具选中轮廓预筛，原来的判断仍负责方向、形状、含水及其它条件。两项家具优化限定 Handcrafted 4.0.3，轮廓另需 Resourceful Lib 3.0.12。

### 家具、资源重载和网络

在脚本副本里用同一份外置校验模组，固定随机种子读取 267 个家具方块的 60,948 个状态，按顺序读取六个方向及无剔除面。两版均无缺失，返回 2,536,464 个四边形。摘要覆盖状态、粒子材质、贴图及图集标识、方向、色号、阴影和全部顶点数据（含 UV）。随后在同一个 JVM 重载测试包，把黑色橡木椅的面料和木材临时改成红羊毛与金块。新摘要与原来不同，且 A、B 的新摘要再次相同。

选中轮廓额外记录每个 JSON 条件对应的全部方块状态及其顺序。13,464 条条件共得到 41,552 个匹配，A、B 在重载前后保持一致。B 的测试探针观察到颜色表在 12,364 条带色匹配时存在。此项检查覆盖实际查询结果，没有比较第三方资源包的每个纹理像素。参见 [A 校验](<D:/WatheBootQA-1226/speed-1229/logs/releaseProof-A.log>)、[B 校验](<D:/WatheBootQA-1226/speed-1229/logs/releaseProof-B.log>) 和 [摘要对照](<D:/WatheBootQA-1226/speed-1229/reports/releaseProof-models.json>)。

DataSync 默认在主线程调用 `checkInternetAccess`，该方法直接等待网络。调整后只提前启动同一目标的无凭据请求。若其它模组改变 URL、请求头或方法则交回原实现。正常账户与资料拉取仍由原组件管理。[独立异常测试](<D:/WatheBootQA-1226/speed-1229/logs/speed29-release-network-test.txt>) 覆盖 I/O 失败、调用线程和工作线程中断、重复获取、入口缺失和请求变化。没有修改登录超时、服务器白名单或网络验证结果。

另用故意引用缺失着色器的 [故障资源包](<D:/WatheBootQA-1226/fixtures/BrokenBoot>) 验证原版回退。游戏报告找不到 `missing_qa_vertex.vsh`，自动卸下出错的资源包，重新加载后仍可进入多人列表，再次重载通过。脚本已移出临时资源包并按哈希校验配置恢复。见 [回退记录](<D:/WatheBootQA-1226/speed-1229/logs/releaseProof-fallback.log>)。绑定旧版构建的测试脚本已回收。

### 性能取舍

这台电脑有 32 个逻辑处理器。曾按 [Java 21 的编译线程选项](https://docs.oracle.com/en/java/javase/21/docs/specs/man/java.html) 分别筛查 3、4、6、8、10、12 个 JIT 编译线程。固定较低值有时能提前几秒进入菜单，但多个进世界样本在开启语音设备附近出现 0.44～0.55 秒的单帧停顿。一次 JFR 同期采到主线程查询 OpenAL 输出设备、语音线程打开采集设备，GC 停顿要短得多。默认设置的中间构建也出现过一次类似长帧，无法认定只有线程数这一项原因。最终保留 JVM 默认调度、GC、堆策略、完整的语音与设备检测、画质及逐帧动效。没有开启实验性的动态资源加载。

### 进入世界的复测

使用最终五件套，在独立车厢存档交替五组，每次从相同快照开始。通过真实菜单点击进入，统计到首个世界已打开、没有界面和遮罩且有玩家的帧。随后以相同位置和速度环视 30 秒，记录每帧耗时。开头 10 秒包含揭幕、测试定位和最初的区块加载。所有场次全程前台，未关闭语音、录制模组或机内服务端。结果见 [逐次数据](<D:/WatheBootQA-1226/speed-1229/reports/world-summary.csv>) 和 [实际车厢](<D:/WatheBootQA-1226/speed-1229/logs/drive-01B-arena.png>)。

| 五次中位数 | A | B |
| --- | ---: | ---: |
| 本地存档按钮至首个可操作帧 | 8.137 秒 | 8.308 秒 |
| 前 10 秒帧时间 P95 | 12.10 毫秒 | 11.00 毫秒 |
| 前 10 秒每次超过 50 毫秒的帧数 | 3 | 4 |
| 前 10 秒每次最慢帧的中位数 | 108.65 毫秒 | 103.62 毫秒 |
| 后 20 秒帧时间 P95 / P99 | 2.14 / 3.15 毫秒 | 2.11 / 3.07 毫秒 |
| 机内服务端 tick 耗时 P95 / P99 | 22.54 / 29.68 毫秒 | 21.53 / 32.39 毫秒 |
| 进世界测试全程的峰值工作集 | 2,477.6 MiB | 2,579.5 MiB |
| DataSync 检查占用主线程的时间 | 486 毫秒 | 5 毫秒 |

P95 表示该次采样里约 95% 的帧或 tick 在这个时间内完成。表中先为每次运行统计，再对五个结果取中位数。进入世界的差异有快有慢。稳定段十次都没有超过 50 毫秒的帧，但刚进入时仍会有较长帧，五次中最慢的单帧为 A 157.24 毫秒、B 198.25 毫秒。B 的游戏阶段峰值工作集比 A 高约 102 MiB，启动阶段则低约 151 MiB。上述小幅差异不能证明游戏整体有提速或退化。这里测的是单人临时车厢，不代表外网服务器、大地图或多人整局的表现。

额外两组中的 [A 版一次后台异常](<D:/WatheBootQA-1226/speed-1229/logs/driveExtra-01A.log>) 来自 Mod Menu 11.0.3 的 `UpdateCheckerUtil.checkForUpdates0`。该进程仍通过存档、环视和退出，结果计入统计。构建日志里的 `Cannot remap frustum` 警告也见于四个扩展上轮的界面验收构建。没有为这些既有问题改动第三方模组和扩展源码。

另在 `127.0.0.1` 验证跨版本联机。[基线主机](<D:/WatheBootQA-1226/speed-1229/logs/releaseHost.log>) 使用 A 的 Wathe 和 Loader 0.17.2，[优化版访客](<D:/WatheBootQA-1226/speed-1229/logs/releaseGuest.log>) 使用 B 的 Wathe 和 Loader 0.18.4。两边均检测到两个玩家、2,065 个注册物品，语音连接检查成功。自加载到前 100 个可操作 tick 内均未提前请求 Wathe 或 NoellesRoles 的 ambient 音轨。两个离线测试进程正常退出。这里只验证本机联机流程，没有测试公网登录、付费权益或专用服务器整局。

### 单独换 Wathe 的效果

另从正式客户端在本机的分发快照复制出 84 个模组。保留 FastBoot 1.3、两份 Modern UI 和原来的 Loader 0.17.2，未加入 ModernFix。对照时两版仍都是 V2.1.2，排除从旧界面换到新界面的影响。固定堆脚本本地直载，先完成一次映射，再交替三组，只更换 `wathe-1.3.4-1.21.1.jar`。

| 到可按 Enter | 第 1 组 | 第 2 组 | 第 3 组 | 中位数 |
| --- | ---: | ---: | ---: | ---: |
| 验收版 Wathe | 28.811 | 27.867 | 32.909 | 28.811 秒 |
| 新版 Wathe | 27.800 | 27.175 | 27.300 | 27.300 秒 |

本组只换 JAR 的中位数缩短 1.511 秒（5.2%），两版共六次都能实际打开多人列表。[逐轮数据](<D:/WatheBootQA-1226/speed-1229/reports/old-manifest.csv>) 包括第三组基线加载前的长等待。第一组基线同样出现过 Mod Menu 后台更新异常，未删除任何成绩。该实验与前面的 83 JAR 主对照分开运行，不能把差值相加，或相减来推算 Loader 的独立收益。

### 自动更新与离线

[AutoModpack 兼容实测](<D:/WatheBootQA-1226/speed-1229/reports/update-check.csv>) 在额外副本使用 4.0.5 和 Loader 0.18.4。先移出副本里带有正式绝对路径的文件缓存，保留更新检查及服务器清单。重建缓存和首次映射时预启动检查 6.425 秒，再次启动 2.069 秒。从创建 Java 进程前到就绪为 37.184、27.914 秒。两次都能打开多人列表，核对后 84 个模组 JAR 与正式快照完全一致。服务器此时下发的 Wathe 哈希前缀为 `ACB7C1A3EDDB`，仍为此前的版本。上述两次只用于检查兼容性，新版本尚未在更新服务器发布。

另让 B 的一个独立脚本进程遇到 HTTPS 连接拒绝。[断网模拟日志](<D:/WatheBootQA-1226/speed-1229/logs/releaseOffline.log>) 显示 DataSync 按自己的异常分支停用在线功能，仍能进入主菜单、打开列表并完成资源重载。没有修改系统代理、启动器全局参数或正式包。

### 回退与发布

要临时排查单项兼容问题，可在该测试版本的 Java 参数附加 `-Dwathe.disableDataSyncOverlap=true`、`-Dwathe.disableFurnitureReuse=true` 或 `-Dwathe.disableFurnitureHighlightIndex=true` 中的一项并重启。移除参数即可恢复。常规版本没有这些参数。要完整回到上轮界面验收状态，直接选 A，同时恢复原加载器与原模组，避免只换一个变量造成误判。

本轮已按 Wathe → HarpyModLoader → NoellesRoles → kinssaba → StarryExpress 逐级同步依赖并构建，StarryExpress 在工程根目录使用 `D:\gradle-9.4.1\bin\gradle.bat`。四个扩展没有改源码，重新编译后的文件与界面验收版完全相同。新旧 Wathe 文件名一致，上线或回退应核对哈希。见 [五个非 sources JAR](<D:/WatheBootQA-1226/speed-1229/bundle>)、[构建与依赖核对](<D:/WatheBootQA-1226/speed-1229/reports/build-files.csv>) 和 [JAR 内实际变化的 10 项](<D:/WatheBootQA-1226/speed-1229/reports/jar-changes.csv>)。

#### 从隔离测试转到分发

1. 本机测试保持两套独立实例。要复现整体 B，用 1.21.1、Java 21、Fabric Loader 0.18.4、[Wathe 候选 JAR](<D:/WatheBootQA-1226/speed-1229/bundle/wathe-1.3.4-1.21.1.jar>) 和 B 的客户端清单。不要直接覆盖正式游玩目录的自动更新缓存。
2. 若先做小范围验证，备份分发源旧 JAR 和清单，在测试分发源仅替换同名 Wathe。与本机快照一致的四个扩展无需重复替换。新文件的 SHA-256 是 `2925CE0EB0739BC25185F1ADBE4A9B558C3F03D51C834B46C39E701D96322CE6`。文件名相同无法区分新旧。
3. 要匹配完整 B 的其它条件，在客户端发行清单中保留 Modern UI 3.13.0.1，移出旧的 3.12.0.2 与 FastBoot 1.3，加入 [本机已有的 ModernFix 5.25.1](<D:/WatheBootQA-1226/addons/modernfix-fabric-5.25.1+mc1.21.1.jar>)。复核 PCL 实际使用的 Loader 版本。本机清单标注 0.18.4，但原游戏版本配置仍是 0.17.2。该配置只在客户端测试过，不要据此改专用服务器的性能模组。原 FastBoot 的三个注入目标均报告找不到，原两份 Modern UI 中实际只选中了 3.13.0.1。
4. 按现有 AutoModpack 发布流程重新生成并下发测试清单，再从独立的自动更新实例核对下载内容、无更新复启和进服。分开记录有下载、首次映射和常规复启。若需撤回，恢复分发源原件和原清单，再同步客户端。以上发布操作尚未执行。

## 2026-12-26 客户端首启优化实测

**本地联调版从 PCL 点击启动到可按 Enter 的中位数缩短 7.709 秒（21.1%）。** 使用现有桌面 PCL，同一台电脑交替运行五组。测试目录及脚本见 [启动测试副本](README_BOOT_TEST_INSTANCES.md)。未修改正式游玩包或远程分发清单，未拆分资源。

### 核心数据

A 组取自 12 月 26 日正式 AutoModpack 副本的本地快照，直载原来的 84 个模组 JAR。B 组在相同快照上使用本次构建，移出 FastBoot 1.3 和未被选中的 Modern UI 3.12.0.2，增加本机已有的 ModernFix Fabric 5.25.1+mc1.21.1，最终 83 个模组 JAR。保留 Modern UI 3.13.0.1、Handcrafted、Iris、Sodium 和原有已启用的地图资源包。两组通过启动参数额外加载同一份临时探针。

| 组别与顺序 | A 就绪 / 秒 | B 就绪 / 秒 | A 菜单命中 / 秒 | B 菜单命中 / 秒 |
| --- | ---: | ---: | ---: | ---: |
| 1 A → B | 42.066 | 28.884 | 42.713 | 29.538 |
| 2 B → A | 36.593 | 30.050 | 37.241 | 30.707 |
| 3 A → B | 36.291 | 27.719 | 36.939 | 28.370 |
| 4 B → A | 36.907 | 28.564 | 37.553 | 29.219 |
| 5 A → B | 36.174 | 29.242 | 36.823 | 29.893 |
| **中位数** | **36.593** | **28.884** | **37.241** | **29.538** |

[逐次计时 CSV](<D:/WatheBootQA-1226/logs/pcl-results.csv>) · [首轮原始标记 A](<D:/WatheBootQA-1226/logs/direct1A.metrics>) · [首轮原始标记 B](<D:/WatheBootQA-1226/logs/direct1B.metrics>) · [其余各轮与构建记录](<D:/WatheBootQA-1226/logs>)

起点取 PCL 的「按下按钮：启动游戏」日志时间。就绪点取首次绘制完成就绪文案、标题页处于活动状态且无加载遮罩时的帧末。立即通过客户端键盘事件发送 Enter，再检查多人按钮已激活、在可见区域且命中当帧绘制位置。最后实际点击并确认进入多人列表。没有加入外部服务器。十次均进入列表，点击启动到打开列表的中位数从 37.975 秒降到 30.288 秒。帧末标记没有包含显示器呈现延迟。

| 分段中位数 | A | B |
| --- | ---: | ---: |
| 点击至资源加载开始 | 21.383 秒 | 20.445 秒 |
| 资源加载开始至回调结束 | 13.256 秒 | 8.372 秒 |
| 其中模型 JSON 就绪至 ModelLoader 构建完成 | 4.772 秒 | 1.582 秒 |
| 其中模型烘焙 | 4.000 秒 | 2.149 秒 |
| 回调完成至可按 Enter | 2.004 秒 | 0.007 秒 |
| 就绪前首启画面绘制次数 | 17,677 帧 | 321 帧 |

各段独立取中位数，部分工作并行，不能将分段变化直接累加。B 是组合方案，数据不能拆算成某一个模组的独立收益。两组皆为新 JVM，使用已准备好的游戏文件和系统缓存，没有重启机器或清空系统文件缓存。PCL 自动分配最大堆 5,222～6,144 MiB，使用 854×480 前台窗口、Java 21、Fabric Loader 0.17.2、标准菜单、中文、关闭垂直同步。未把首轮偏慢样本剔除。1280×720 的脚本测试另计。

### 启动器与自动更新

- 两组均关闭测试实例的启动内存优化，均直接加载本地模组。这十次测量不计自动更新检查、下载，也没有把历史内存清理时间算进 7.709 秒。
- 原正式包的四次 PCL 历史记录，从点击到启动进程完成约 6.05～11.25 秒，内存优化本身持续约 5.93～10.93 秒，并行进行的其它检查会覆盖其中一部分。在同机自动更新副本关闭该选项后，[本次完整启动](<D:/WatheBootQA-1226/logs/pcl-A0.pcl.json>) 仅这一段为 0.632 秒。两批环境、内存占用和缓存不同，不能把差值当作固定收益。
- 自动更新版在当前 PCL 实测使用服务器下发的原有模组，启动检查无下载，AutoModpack 预启动 2.295 秒，点击至就绪 40.282 秒，至按钮可用 40.931 秒。另一次脚本运行预启动 6.022 秒。网络与发现模组有波动，保留启动更新、版本同步和原有校验流程。
- 另做了 [自动更新兼容性检查](<D:/WatheBootQA-1226/logs/online-summary.csv>)。脚本以 1280×720、最大堆 4,812 MiB 启动原分发版，从创建 Java 进程前至可确认分别为 42.126 秒、32.304 秒。第二次只在客户端临时加入 ModernFix。两次启动检查都无下载，预启动分别为 2.846 和 2.285 秒，仍有旧版约 2 秒的遮罩等待。各一次，仅用于确认能一起启动，不计入五组对照；临时添加的 JAR 已移出自动更新副本。
- 新 JAR 尚未由正式 AutoModpack 服务器下发，不能把本地直载的 28.884 秒当作正式在线版上线后的实测值。需要在更新源使用候选清单重新发布后再测完整在线流程。

### 源码与配置取舍

- [MenuOverlayMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuOverlayMixin.java) 只在首启成功回调已返回、标题页已初始化且仍持有同一个遮罩时结束原本不可见的品牌淡出。交接仍需玩家确认，保留 640 毫秒退场和减少动态设置。
- [MenuLifecycleMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuLifecycleMixin.java) 将首次加载的前台上限取玩家设置与 90 FPS 的较小值。60 和 90 FPS 的两次筛查各约 26～27 秒，未看出可靠的速度差，选 90 兼顾动效。就绪后还原玩家原有限制。[MenuArt](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuArt.java) 缓存三行文案的分字、宽度与字距，离场释放。
- [HandcraftedBlockStatesMixin](src/main/java/dev/doctor4t/wathe/mixin/client/HandcraftedBlockStatesMixin.java) 根据 JFR 中的方块状态匹配热点，只处理 Handcrafted 中至少 128 个状态的方块。完整规范键精准命中时先缩小候选，再执行原版谓词。部分条件、非规范顺序和无效键走全量路径。不跨重载缓存烘焙模型。升级 Minecraft 映射时优先复核 `method_61064`。没有改第三方源码。
- [WatheClient](src/main/java/dev/doctor4t/wathe/client/WatheClient.java) 去掉空的全局模型加载监听。匕首模型和公开类保留。NoellesRoles 在 [NoellesRolesEventBootstrap](<D:/哈比快车最新源码/noellesroles/NoellesRoles - 副本 - 副本 - 副本5.7.1/src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesEventBootstrap.java>) 复用 Harpy 初始化时已经加载的配置，保留开局重读和禁用项持久化。
- 线程数 8、12、16 的单次筛查在原代码、移出 FastBoot 和旧 Modern UI 的情况下分别约 30.54、30.73、33.12 秒，同配置默认一次约 32.22 秒。样本不足以推广固定线程数，最终未设 `max.bg.threads`。保留正常数据转换，未开启 ModernFix 的实验性动态资源加载。
- 临时移出 Handcrafted 只做过启动诊断，未在缺家具的情况下打开世界。所有交付配置和上述五组均有完整家具模组。首启音乐仍为流式播放，未更改音频文件或进行资源拆分。

### 应用范围

[五个非 sources JAR](<D:/WatheBootQA-1226/out>) 按 Wathe → HarpyModLoader → NoellesRoles → kinssaba → StarryExpress 顺序构建，每级更新下游 libs。StarryExpress 在其工程根目录使用 `D:\gradle-9.4.1\bin\gradle.bat`。测试探针放在独立目录，正式 JAR 未包含探针。

后续若要复现 B 组，需要同时使用 [独立的 ModernFix](<D:/WatheBootQA-1226/addons>) 和本次自研模组，清单中保留新版 Modern UI，移出旧版和未命中注入目标的 FastBoot。自动更新应在分发源调整清单，不要仅替换正式客户端缓存。内存紧张的电脑应单独验证启动内存清理开关。

### 验证记录

- [构建产物 SHA-256 与副本核对](<D:/WatheBootQA-1226/logs/build-hashes.csv>) 涵盖五个工程、九处扩展依赖以及两份本地 B 组实例。表中路径与哈希反映当批测试环境，现行版本见[测试副本说明](README_BOOT_TEST_INSTANCES.md)。
- [旧版](<D:/WatheBootQA-1226/logs/original1.log>)、[仅更新自研代码](<D:/WatheBootQA-1226/logs/geometryB.log>)、[优化组合低配](<D:/WatheBootQA-1226/logs/finalLow1.log>) 和 [减少动态](<D:/WatheBootQA-1226/logs/finalReduced1.log>) 在首载与资源重载后各检查一次。八次都读取 267 个 Handcrafted 方块、60,948 个状态，缺失模型为 0。固定随机种子读取 2,536,464 个四边形，几何坐标、朝向和贴图标识的汇总值一致。此项没有比较纹理像素、UV 及逐帧光照。
- 在测试进程中，Harpy 配置启动读取从两次降为一次。保留了原版及扩展已有的部分模型与音效警告，包括烟囱方块模型和通风管音效；本次不通过屏蔽日志处理这些无关问题。
- 核对了 [标准档提示](<D:/WatheBootQA-1226/logs/geometryB-ready.png>)、[低配主菜单](<D:/WatheBootQA-1226/logs/finalLow1-menu.png>)、[重载后多人列表](<D:/WatheBootQA-1226/logs/finalLow1-list.png>) 与 [减少动态提示](<D:/WatheBootQA-1226/logs/finalReduced1-ready.png>)。主 Enter、小键盘 Enter 和鼠标左键分别能确认，空格不触发。检查模式会额外取图和读模型，不并入五组计时。
- [失败回退测试](<D:/WatheBootQA-1226/logs/recover1.log>) 在脚本副本里临时使用引用缺失着色器的资源包。日志确认原版捕获错误、移除选中资源包并重新加载，随后能确认进入多人列表。测试结束已撤下故障包，恢复原配置。
- [临时存档主机](<D:/WatheBootQA-1226/logs/host01.log>) 先进入单人世界，再仅向 127.0.0.1 开放临时连接。[访客](<D:/WatheBootQA-1226/logs/guest01.log>) 加入后两端都看到两名玩家，分别登记 2,065 个物品。加载阶段及前 100 个可操作 tick 没有请求 Wathe 或 NoellesRoles 的 ambient 音轨，两个进程退出码均为 0。没有实测外网多人整局、每个职业技能和低内存机器。
- 主机日志有一条 DataSync 玩家资料预载取消，同类记录也见于之前的基线。ModernFix 的防死锁逻辑还报告跳过了 26 次炽足兽骑乘事件。存档加载和本机连接成功，未验证依赖此类游戏事件的第三方玩法。ModernFix 未嵌入 Wathe，建议仅作为客户端候选使用，不跟随 Wathe 直接部署到专用服务器。
