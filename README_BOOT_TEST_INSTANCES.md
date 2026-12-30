# Wathe 启动测试副本

2026-12-26 建立，2026-12-29 增加 V2.1.2 启动对照，2026-12-30 在「Wathe-本地联调」和 `client` 更新 V2.2.1 界面。均使用 Minecraft 1.21.1 和 Java 21，游戏目录各自独立。[实测与配置说明](README_BOOT_OPTIMIZATION.md) 分开记录两次启动优化。

## 用现有 PCL 启动

打开桌面的 PCL，在「版本选择」左侧选 **Wathe 启动测试副本 1226**。核对下面的目录是 `D:\WatheBootQA-1226\pack\.minecraft\`。如果换了启动器，在「添加已有文件夹」里选这一层，里面有 assets、libraries 和 versions。

| 版本 | 用途 | 目录 |
| --- | --- | --- |
| **Wathe-A-界面基线** | 已验收的 V2.1.2 界面，Fabric Loader 0.17.2 | [A 目录](<D:/WatheBootQA-1226/pack/.minecraft/versions/Wathe-A-界面基线>) |
| **Wathe-B-启动优化** | 相同界面加本轮客户端优化，Fabric Loader 0.18.4 | [B 目录](<D:/WatheBootQA-1226/pack/.minecraft/versions/Wathe-B-启动优化>) |
| **Wathe-本地联调** | 测试刚编译的候选 JAR。所有模组直接放在该版本的 mods 下 | [版本目录](<D:/WatheBootQA-1226/pack/.minecraft/versions/Wathe-本地联调>) · [mods](<D:/WatheBootQA-1226/pack/.minecraft/versions/Wathe-本地联调/mods>) |
| **哈比快车谋杀案自动更新包** | 复测 PCL、联网更新和服务器实际下发的版本。进入时可能重新下载模组 | [隔离版本](<D:/WatheBootQA-1226/pack/.minecraft/versions/哈比快车谋杀案自动更新包>) · [更新管理的模组](<D:/WatheBootQA-1226/pack/.minecraft/versions/哈比快车谋杀案自动更新包/automodpack/modpacks/Annina/mods>) |
| 脚本专用 client | 直载回归、资源重载、临时存档和单变量对照 | [脚本实例](<D:/WatheBootQA-1226/client>) · [mods](<D:/WatheBootQA-1226/client/mods>) |

自动更新副本与正式包的版本名相同。只看启动按钮上的名字无法区分两者，先核对左侧文件夹。正式包在 `D:\mc\哈比快车整合包\versions\哈比快车谋杀案自动更新包`。本次未向正式包部署文件。副本包含本机的更新配置，勿将整个目录或原始日志公开分发。

### 自己比较启动时间

1. 在上述测试文件夹里刷新版本列表。A、B 都是本地直载，原来的「Wathe-本地联调」和同名自动更新副本各自保留。无需换 JAR，也无需复制个人存档。
2. 本机两版已完成首次准备，可直接对照。若换电脑、更新加载器或清除了缓存，先让两版各完成一次初始映射。出现确认提示后按 Enter，确认主菜单可以操作，再从游戏正常退出。
3. 比较常规复启时依次跑 A、B，下一轮跑 B、A，再跑 A、B。一次只开一个客户端，保持相同电源模式、窗口大小和前台焦点。
4. 双击 [查看我的启动对照.cmd](<D:/WatheBootQA-1226/speed-1229/查看我的启动对照.cmd>)。工具只读这两个副本的游戏日志，从各自最新的常规记录取相同次数计算中位数，最多五次。首次生成映射和内部计时探针的结果单独识别，不计入个人常规成绩。

工具读取 ModernFix 写出的 `Game took … seconds to start`，起点是游戏 JVM 启动。若要包括启动器，用秒表从点击 PCL 的「启动游戏」量到「点击鼠标或按 Enter 进入游戏」第一次可确认。别把停在确认页的时间算进去。多人连接受网络和服务器影响，单独比较。

想退回去时直接选择 A。两版的存档、选项、模组和资源包配置互相独立。日常开发及换包使用「Wathe-本地联调」，避免覆盖 A、B 的对照条件。

## 文件与复跑

### 门存盘修复版 B

[Wathe 1230-B](<D:/WatheBootQA-1226/door-save-1230-B/wathe-1.3.4-1.21.1.jar>) 沿用原版本号。更新后在日志核对 `[WatheSave/B] client 1230-B`。本机脚本 `client` 和「Wathe-本地联调」都用 B 版。移动中进入暂停菜单并保存、重进，另用同一盘面对照关服时仍有门需要写盘的情况。[测试结果和回收清单](<D:/WatheBootQA-1226/door-save-1230/门存盘修复与复测.md>)。

### 保存世界诊断版 A

自动更新包在 2026-12-30 04:47 下载了 [Wathe 1230-A](<D:/WatheBootQA-1226/save-1230-A/wathe-1.3.4-1.21.1.jar>)。当次首启四次单人保存完成。随后无下载启动复现了门存盘循环，见上方 B 版记录。A 版保留作历史对照。游戏仍在等待时可以使用[线程采集工具](<D:/WatheBootQA-1226/save-1230/卡在保存世界时双击.cmd>)，详见[采集说明](<D:/WatheBootQA-1226/save-1230/保存世界排查记录.md>)。

诊断版单独放在 `save-1230-A`。A 版的临时运行目录和脚本已回收。

### 随机质证卡牌

[随机卡牌原构建](<D:/WatheBootQA-1226/ui-cards-final/wathe-1.3.4-1.21.1.jar>) 保留作历史对照。仍用 Loader 0.17.2。四个扩展按顺序构建，内容与退出修复版一致。正式游玩包及 PCL 的自动更新副本各自独立。

1. 在「选项 → 辅助功能设置」打开「完整播放进出场动画」，到「菜单外观」关闭「减少动态」。完整播放默认开启，若曾手动关闭则保留选择。
2. 连续进入同一存档或同一服务器，等证词和物证都出现，再退出并重新进入。名称、灯色可相同，卡牌内容应改变。13 组用尽后重新洗牌，新一轮第一组不得与上一轮最后一组相同。重新启动客户端会重洗。
3. 同一进程反复进行多人 → 单人 → 多人 → 单人，检查选中行与搜索条件恢复、保存与断开完成。未进入质证就取消或跳过时不占用一组。快连与减少动态仍允许省略质证。

[13 组中英文实机画面与复跑](<D:/WatheBootQA-1226/ui-cards-1230/随机质证与实测.md>) 提供当批工具。先用 `prepare.ps1` 从脚本副本的 `BootQA` 生成临时目录。`control` 只读正式包的模组文件，`lobby` 是本机回环房主，`bare` 用于原版字体。工具不读取个人存档，不运行自动更新器。若下发清单或 JAR 已变更，先核对脚本的批次约束。无需在 PCL 版本里安装探针。

### 日常构建与启动复核

下列命令在 PowerShell 7 执行。测试名和构建输出目录请用未占用的名称。`build.ps1` 会把新依赖传给扩展工程，游戏实例中的 JAR 需另行同步。运行游戏前先退出同一实例的旧进程。

```powershell
Set-Location -LiteralPath 'D:\WatheBootQA-1226'
# 从 Wathe 开始逐级构建。StarryExpress 在自身根目录使用 D:\gradle-9.4.1
.\build.ps1 -Destination next-build-01
# 验证现有 client 的首启、操作和重载，不替换它的模组
.\run.ps1 -Tag next-smoke-01 -Check
# 不加载计时探针，手动体验 client
.\run.ps1 -Tag manual-01 -Manual
```

当前脚本副本的[启动与重载日志](<D:/WatheBootQA-1226/logs/uiCards-smoke.log>)。与 PCL 使用相同的共享资源目录，实例内的日志、存档和设置互相独立。`run.ps1` 的旧 `-Port` 访客模式依赖已回收的目录。双客户端请用本轮 `pair.ps1`。

### 回退与历史证据

| 版本 | 留存内容 |
| --- | --- |
| 多人转单人退出修复 | [上一版 Wathe](<D:/WatheBootQA-1226/ui-exit-final/wathe-1.3.4-1.21.1.jar>)、[同一进程的复现与修复](<D:/WatheBootQA-1226/ui-exit-1230/退出修复与复跑.md>)。回退到这一版仍保留 Carpet 修复，质证恢复为按名称选取的三组内容。 |
| V2.2.1「月蚀与归途」 | [旧版界面记录](<D:/WatheBootQA-1226/ui-v221/V2.2.1-界面联调记录.md>)、[开关实录](<D:/WatheBootQA-1226/ui-v221/media>)、[当时构建](<D:/WatheBootQA-1226/ui-v221/bundle>)。 |
| 12 月 29 日启动对照 | [操作说明](<D:/WatheBootQA-1226/speed-1229/0-启动对照说明.md>)、[实测表](<D:/WatheBootQA-1226/speed-1229/reports>)、[A](<D:/WatheBootQA-1226/speed-1229/reference>) 和 [B](<D:/WatheBootQA-1226/speed-1229/bundle>)。实际复测按上方的 PCL 步骤进行。 |
| V2.1.2「第十三盏灯」 | [界面记录](<D:/WatheBootQA-1226/ui-v212/V2.1.2-界面联调记录.md>)、[原构建](<D:/WatheBootQA-1226/ui-v212/bundle>)、[实录](<D:/WatheBootQA-1226/ui-v212/media/Wathe-V2.1.2-进服实录.mp4>)。 |
| 12 月 26 日启动对照 | [构建与计时日志](<D:/WatheBootQA-1226/logs>)、[旧版构建](<D:/WatheBootQA-1226/out>)、[独立优化模组](<D:/WatheBootQA-1226/addons>)。 |

阶段性联调完成后，重复测试世界、临时客户端、过期脚本、中间构建和多余采样帧已移入 Windows 回收站，见[按原位置列出的记录](<D:/WatheBootQA-1226/ui-cards-1230/results/已回收.csv>)。历史文档内的旧命令用于复盘。正式游玩、现有 PCL 版本、脚本基准、构建工具、版本证据和原始备份各自保留。
