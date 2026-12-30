# Manosaba Express 图集与拟音导出

正常游戏和 Gradle 构建只使用工程内的成品资源。需要重制图集时才使用这里的脚本。当前素材来自 [已确认的 V2.1.2 网页源目录](<D:/ai工作需求/mc游戏界面设计网页化/Manosaba-Express-V2>)，包括网页绘制的夜景、文字轮廓、列车零件、前后蝶翼、高窗、座席和信纸。

在 Wathe 工程根目录运行。制图电脑需要 Node.js、Playwright、Edge 和 Sharp，拟音导出需要带 `libvorbis` 的 FFmpeg。字标位置由网页采用的本机字体度量决定，换电脑重制时先核对中英文字形。

```powershell
$source = 'D:\ai工作需求\mc游戏界面设计网页化\Manosaba-Express-V2'
$work = Join-Path $env:TEMP 'wathe-express-v212'
node .\tools\menu-v212\export.cjs $source "$work\art"
node .\tools\menu-v212\effects.cjs $source "$work\effects" (Get-Command ffmpeg.exe).Source
```

- 核对 `art\regions.inc` 与 [ExpressSprite 枚举项](../../src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressSprite.java)。每项记录图集、整图宽高、取样像素矩形、原稿相对锚点的位置与尺寸。重排图集时须将枚举项与 [PNG](../../src/main/resources/assets/wathe/textures/gui/menu/express) 一起更新。
- `effects.cjs` 只渲染网页 `courtCue` 的七种短拟音。成品在 [sounds/menu/trial](../../src/main/resources/assets/wathe/sounds/menu/trial)，与 [sounds.json](../../src/main/resources/assets/wathe/sounds.json) 的 `menu.trial.*` 配套。
- 脚本通过内存副本把原型绘制函数中的关节分开。若原型改了函数名或局部结构，先核对脚本中的锚点。游戏里的星盘、车距、避让、纸张撕裂、烛火、红线、蝶群和状态机均独立在 Java 中计算，不能靠替换一张全屏图片更新动作。
- 所有贴图保持原有透明度。局内公告、投票等仍复用 `ornaments.png`。切勿删除正在使用的共用素材。
