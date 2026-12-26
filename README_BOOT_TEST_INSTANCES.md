# Wathe 启动测试副本

2026-12-26 建立，适用于本机 Minecraft 1.21.1、Fabric Loader 0.17.2、Java 21。对应的 [实测与配置说明](README_BOOT_OPTIMIZATION.md) 记录了五组 PCL 对照。

## 用现有 PCL 启动

打开桌面的 PCL，在「版本选择」左侧选 **Wathe 启动测试副本 1226**。核对下面的目录是 `D:\WatheBootQA-1226\pack\.minecraft\`。如果换了启动器，在「添加已有文件夹」里选这一层，里面有 assets、libraries 和 versions。

| 版本 | 用途 | 目录 |
| --- | --- | --- |
| **Wathe-本地联调** | 测试刚编译的候选 JAR。所有模组直接放在该版本的 mods 下 | [版本目录](<D:/WatheBootQA-1226/pack/.minecraft/versions/Wathe-本地联调>) · [mods](<D:/WatheBootQA-1226/pack/.minecraft/versions/Wathe-本地联调/mods>) |
| **哈比快车谋杀案自动更新包** | 复测 PCL、联网更新和服务器实际下发的版本。进入时可能重新下载模组 | [隔离版本](<D:/WatheBootQA-1226/pack/.minecraft/versions/哈比快车谋杀案自动更新包>) · [更新管理的模组](<D:/WatheBootQA-1226/pack/.minecraft/versions/哈比快车谋杀案自动更新包/automodpack/modpacks/Annina/mods>) |
| 脚本专用 client | 直载回归、资源重载、临时存档和单变量对照 | [脚本实例](<D:/WatheBootQA-1226/client>) · [mods](<D:/WatheBootQA-1226/client/mods>) |

自动更新副本与正式包的版本名相同。只看启动按钮上的名字无法区分两者，先核对左侧文件夹。正式包在 `D:\mc\哈比快车整合包\versions\哈比快车谋杀案自动更新包`。本次未向正式包部署文件。副本包含本机的更新配置，勿将整个目录或原始日志公开分发。

平时手动游玩选「Wathe-本地联调」，无需再开第二个 PCL。测试结束已移除两个副本中的临时 JVM 探针参数，两者均保留独立版本目录、窗口化和关闭启动内存优化的设置。PCL 已切回原有正式版本，测试文件夹仍在左侧列表中。

## 文件与复跑

- [测试根目录](<D:/WatheBootQA-1226>) 中，`out` 存放五个正式构建，`addons` 存放独立的客户端优化模组，`baseline` 保存旧版对照文件。临时计时探针 `probe.jar` 在根目录，不能打进交付包。
- [计时与截图](<D:/WatheBootQA-1226/logs>) 保存启动分段、构建记录、JFR 和界面核对图。PCL 的启动计时从按钮日志开始。直接调用 Java 的脚本单独计时，不含启动器。
- [临时联机访客](<D:/WatheBootQA-1226/guest>) 只用于本机联调，测试世界为脚本实例下的 `saves\BootQA`。双客户端脚本 [world-test.ps1](<D:/WatheBootQA-1226/world-test.ps1>) 使用本机回环端口 25496，复跑时换用新的 `-Index`，不要指定正式存档。
- 在 PowerShell 7 中执行下列命令。先退出正在使用对应副本的游戏。脚本按固定目录运行，不会在正式版本下启动。每次使用不同的测试名，避免覆盖同名日志。

```powershell
Set-Location -LiteralPath 'D:\WatheBootQA-1226'
# 手动游玩脚本副本，不加载计时工具
.\run.ps1 -Tag manual01 -Manual
# 自动检查提示、空格拦截、确认、多人按钮、家具模型及资源重载，完成后自动退出
.\run.ps1 -Tag check01 -Check
# 走完整自动更新副本，仍从 Java 进程前计时
.\run.ps1 -Tag update01 -Pack
```

在 [stage.ps1](<D:/WatheBootQA-1226/stage.ps1>) 中，A 代表旧版，B 代表候选组合，OnlyCode 代表仅替换自研模组。脚本会覆盖所选测试实例中同名的五个 JAR，并切换测试涉及的第三方模组。如果后来更换过 JAR，请先另存自己的测试版本。

```powershell
# 在脚本专用实例做 5 组交替测试，完成后恢复 B 组
.\repeat.ps1 -Prefix retry01
.\stats.ps1 -Prefix retry01
# 按需重置 PCL 的本地联调实例，不操作自动更新副本
.\stage.ps1 -Variant B -Target pcl
```

要复测包含 PCL 的完整点击链路，仅给选定的测试版本追加临时 JVM 参数 `-Dfabric.addMods=D:\WatheBootQA-1226\probe.jar`。点击一次启动，等待探针自动进入多人列表并正常退出。随后在测试根目录运行 `.\collect-pcl.ps1 -Tag new01`，自动更新副本再加 `-Pack`。每次退出后先收集数据再启动下一轮，测完移除该参数。探针会自动按键、点击按钮和退出游戏，仅供隔离测试。

复跑前核对目标 JAR 与测试日期。AutoModpack 后续下发的内容可能与 12 月 26 日快照不同，测试时区分「发生下载」和「无更新」。
