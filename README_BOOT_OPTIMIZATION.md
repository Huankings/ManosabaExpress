# 2026-12-26 客户端首启优化实测

**本地联调版从 PCL 点击启动到可按 Enter 的中位数缩短 7.709 秒（21.1%）。** 使用现有桌面 PCL，同一台电脑交替运行五组。测试目录及脚本见 [启动测试副本](README_BOOT_TEST_INSTANCES.md)。未修改正式游玩包或远程分发清单，未拆分资源。

## 核心数据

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

## 启动器与自动更新

- 两组均关闭测试实例的启动内存优化，均直接加载本地模组。这十次测量不计自动更新检查、下载，也没有把历史内存清理时间算进 7.709 秒。
- 原正式包的四次 PCL 历史记录，从点击到启动进程完成约 6.05～11.25 秒，内存优化本身持续约 5.93～10.93 秒，并行进行的其它检查会覆盖其中一部分。在同机自动更新副本关闭该选项后，[本次完整启动](<D:/WatheBootQA-1226/logs/pcl-A0.pcl.json>) 仅这一段为 0.632 秒。两批环境、内存占用和缓存不同，不能把差值当作固定收益。
- 自动更新版在当前 PCL 实测使用服务器下发的原有模组，启动检查无下载，AutoModpack 预启动 2.295 秒，点击至就绪 40.282 秒，至按钮可用 40.931 秒。另一次脚本运行预启动 6.022 秒。网络与发现模组有波动，保留启动更新、版本同步和原有校验流程。
- 另做了 [自动更新兼容性检查](<D:/WatheBootQA-1226/logs/online-summary.csv>)。脚本以 1280×720、最大堆 4,812 MiB 启动原分发版，从创建 Java 进程前至可确认分别为 42.126 秒、32.304 秒。第二次只在客户端临时加入 ModernFix。两次启动检查都无下载，预启动分别为 2.846 和 2.285 秒，仍有旧版约 2 秒的遮罩等待。各一次，仅用于确认能一起启动，不计入五组对照；临时添加的 JAR 已移出自动更新副本。
- 新 JAR 尚未由正式 AutoModpack 服务器下发，不能把本地直载的 28.884 秒当作正式在线版上线后的实测值。需要在更新源使用候选清单重新发布后再测完整在线流程。

## 源码与配置取舍

- [MenuOverlayMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuOverlayMixin.java) 只在首启成功回调已返回、标题页已初始化且仍持有同一个遮罩时结束原本不可见的品牌淡出。交接仍需玩家确认，保留 640 毫秒退场和减少动态设置。
- [MenuLifecycleMixin](src/main/java/dev/doctor4t/wathe/mixin/client/menu/MenuLifecycleMixin.java) 将首次加载的前台上限取玩家设置与 90 FPS 的较小值。60 和 90 FPS 的两次筛查各约 26～27 秒，未看出可靠的速度差，选 90 兼顾动效。就绪后还原玩家原有限制。[MenuArt](src/main/java/dev/doctor4t/wathe/client/gui/menu/MenuArt.java) 缓存三行文案的分字、宽度与字距，离场释放。
- [HandcraftedBlockStatesMixin](src/main/java/dev/doctor4t/wathe/mixin/client/HandcraftedBlockStatesMixin.java) 根据 JFR 中的方块状态匹配热点，只处理 Handcrafted 中至少 128 个状态的方块。完整规范键精准命中时先缩小候选，再执行原版谓词。部分条件、非规范顺序和无效键走全量路径。不跨重载缓存烘焙模型。升级 Minecraft 映射时优先复核 `method_61064`。没有改第三方源码。
- [WatheClient](src/main/java/dev/doctor4t/wathe/client/WatheClient.java) 去掉空的全局模型加载监听。匕首模型和公开类保留。NoellesRoles 在 [NoellesRolesEventBootstrap](<D:/哈比快车最新源码/noellesroles/NoellesRoles - 副本 - 副本 - 副本5.7.1/src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesEventBootstrap.java>) 复用 Harpy 初始化时已经加载的配置，保留开局重读和禁用项持久化。
- 线程数 8、12、16 的单次筛查在原代码、移出 FastBoot 和旧 Modern UI 的情况下分别约 30.54、30.73、33.12 秒，同配置默认一次约 32.22 秒。样本不足以推广固定线程数，最终未设 `max.bg.threads`。保留正常数据转换，未开启 ModernFix 的实验性动态资源加载。
- 临时移出 Handcrafted 只做过启动诊断，未在缺家具的情况下打开世界。所有交付配置和上述五组均有完整家具模组。首启音乐仍为流式播放，未更改音频文件或进行资源拆分。

## 应用范围

[五个非 sources JAR](<D:/WatheBootQA-1226/out>) 按 Wathe → HarpyModLoader → NoellesRoles → kinssaba → StarryExpress 顺序构建，每级更新下游 libs。StarryExpress 在其工程根目录使用 `D:\gradle-9.4.1\bin\gradle.bat`。测试探针放在独立目录，正式 JAR 未包含探针。

后续若要复现 B 组，需要同时使用 [独立的 ModernFix](<D:/WatheBootQA-1226/addons>) 和本次自研模组，清单中保留新版 Modern UI，移出旧版和未命中注入目标的 FastBoot。自动更新应在分发源调整清单，不要仅替换正式客户端缓存。内存紧张的电脑应单独验证启动内存清理开关。

## 验证记录

- [构建产物 SHA-256 与副本核对](<D:/WatheBootQA-1226/logs/build-hashes.csv>) 涵盖五个工程、九处扩展依赖以及两份本地 B 组实例。可用 [verify-build.ps1](<D:/WatheBootQA-1226/verify-build.ps1>) 复核。
- [旧版](<D:/WatheBootQA-1226/logs/original1.log>)、[仅更新自研代码](<D:/WatheBootQA-1226/logs/geometryB.log>)、[优化组合低配](<D:/WatheBootQA-1226/logs/finalLow1.log>) 和 [减少动态](<D:/WatheBootQA-1226/logs/finalReduced1.log>) 在首载与资源重载后各检查一次。八次都读取 267 个 Handcrafted 方块、60,948 个状态，缺失模型为 0。固定随机种子读取 2,536,464 个四边形，几何坐标、朝向和贴图标识的汇总值一致。此项没有比较纹理像素、UV 及逐帧光照。
- 在测试进程中，Harpy 配置启动读取从两次降为一次。保留了原版及扩展已有的部分模型与音效警告，包括烟囱方块模型和通风管音效；本次不通过屏蔽日志处理这些无关问题。
- 核对了 [标准档提示](<D:/WatheBootQA-1226/logs/geometryB-ready.png>)、[低配主菜单](<D:/WatheBootQA-1226/logs/finalLow1-menu.png>)、[重载后多人列表](<D:/WatheBootQA-1226/logs/finalLow1-list.png>) 与 [减少动态提示](<D:/WatheBootQA-1226/logs/finalReduced1-ready.png>)。主 Enter、小键盘 Enter 和鼠标左键分别能确认，空格不触发。检查模式会额外取图和读模型，不并入五组计时。
- [失败回退测试](<D:/WatheBootQA-1226/logs/recover1.log>) 在脚本副本里临时使用引用缺失着色器的资源包。日志确认原版捕获错误、移除选中资源包并重新加载，随后能确认进入多人列表。测试结束已撤下故障包，恢复原配置。
- [临时存档主机](<D:/WatheBootQA-1226/logs/host01.log>) 先进入单人世界，再仅向 127.0.0.1 开放临时连接。[访客](<D:/WatheBootQA-1226/logs/guest01.log>) 加入后两端都看到两名玩家，分别登记 2,065 个物品。加载阶段及前 100 个可操作 tick 没有请求 Wathe 或 NoellesRoles 的 ambient 音轨，两个进程退出码均为 0。没有实测外网多人整局、每个职业技能和低内存机器。
- 主机日志有一条 DataSync 玩家资料预载取消，同类记录也见于之前的基线。ModernFix 的防死锁逻辑还报告跳过了 26 次炽足兽骑乘事件。存档加载和本机连接成功，未验证依赖此类游戏事件的第三方玩法。ModernFix 未嵌入 Wathe，建议仅作为客户端候选使用，不跟随 Wathe 直接部署到专用服务器。
