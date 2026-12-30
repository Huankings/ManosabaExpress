# 月蚀与归途的独立资源

[Manosaba Express V2.2.1 网页工程](<D:/ai工作需求/mc游戏界面设计网页化/Manosaba-Express-V2.2>) 提供原始绘制函数。仅在重制书页、加载读数或拟音时运行 [export.cjs](export.cjs)。游戏和 Gradle 构建只读取成品。主标题艺术字、星盘、列车和庭审沿用 [基础零件](../menu-v212/README.md)。

使用安装了 Playwright 和 Edge 的 Node.js 环境，另需带 libvorbis 的 FFmpeg。在 Wathe 根目录运行。

```powershell
$source = 'D:\ai工作需求\mc游戏界面设计网页化\Manosaba-Express-V2.2'
$work = Join-Path $env:TEMP 'wathe-express-v221'
node .\tools\menu-v221\export.cjs $source $work (Get-Command ffmpeg.exe).Source
```

| 文件 | 规格与核对重点 |
| --- | --- |
| `archive.png` | 1064 × 1384。左上为退庭封皮，右上为归档封皮，底部是左右两张内页。各块 524 × 684，四边留 4 像素隔离带。运行时透视和封面落字见 [ExpressReturnArt](../../src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressReturnArt.java)。 |
| `progress.png` | 792 × 180。上排 11 个独立读数符号，下排为中英加载提示。脚本读取原型内的 Inter Frozen Medium 和思源黑体 CN Medium，只输出首次加载期间需要的像素，游戏中无新增字库。 |
| `ring / tick / sheet / leaf / gather / closebook.ogg` | 48 kHz 单声道 Vorbis。取自原型的金属、纸面、气流和合册短音，保留原曲。 |

检查透明边缘、月环中心读数、书脊透视和短音音量后，分别放入 [贴图](../../src/main/resources/assets/wathe/textures/gui/menu/express) 及 [拟音](../../src/main/resources/assets/wathe/sounds/menu/trial)。图集分块须与 [ExpressSprite](../../src/main/java/dev/doctor4t/wathe/client/gui/menu/ExpressSprite.java) 一致，拟音名须与 [sounds.json](../../src/main/resources/assets/wathe/sounds.json) 一致。临时产物和网页文件留在工程之外。
