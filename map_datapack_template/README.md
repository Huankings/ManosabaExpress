# Wathe map datapack template

这个目录是地图投票数据包模板，不属于 mod 源码。使用时可以把整个目录复制到世界存档的 `datapacks` 目录下，然后按自己的地图改名和改坐标。

## 必要文件

- `pack.mcmeta`：Minecraft 数据包声明。1.21.1 使用 `pack_format: 48`。
- `data/wathe/dimension/<map_id>.json`：注册新维度，例如 `wathe:template_map`。
- `data/wathe/dimension_type/<type_id>.json`：可选。如果维度直接使用 `minecraft:overworld` 类型，可以不需要；模板保留一份自定义类型方便复制。
- `data/wathe/maps/<map_id>.json`：Wathe 地图投票和地图增强配置。当前 Wathe 只读取 `data/wathe/maps/*.json`，所以这里的命名空间必须是 `wathe`。

## 额外注意

数据包只负责注册维度和规则，不会自动生成建筑。真实地图方块需要存在于世界存档对应维度目录里，例如 `dimensions/wathe/template_map`。

新维度第一次使用前，还需要站在该维度里用 `/wathe:mapVariables set ...` 配置大厅出生点、旁观出生点、准备区、游玩区域、重置模板区域等 Wathe 维度变量。

## 制作静态雪景

在 [template_map.json](data/wathe/maps/template_map.json) 的 `enhancements` 内修改已有的两段配置。模板默认保持移动列车、关闭下雪。以下片段用于静态雪景，合并时保留地图的其他字段。

```json
{
  "visual": {
    "static_map": true,
    "hud": true,
    "train_speed": 0,
    "time_of_day": "NIGHT"
  },
  "snow_particles": {
    "enabled": true,
    "count": 200,
    "spawn_offset_x": -20.0,
    "spawn_range_y": 10.0,
    "spawn_range_z": 12.0,
    "static_fall_speed": 0.045,
    "static_drift_strength": 0.035,
    "static_sway_strength": 0.018
  }
}
```

- `static_map: true` 会让开局车速归零。已开启降雪时，静态地图或运行车速为 0 的地图显示自然雪，支持 `wathe:generic`。移动列车使用原定向雪。
- 自然雪以玩家眼睛为中心，`spawn_range_z` 同时决定 X、Z 水平半径（1～32 格），`spawn_range_y` 决定上方范围（1～24 格），下方延伸该值的四分之一。忽略列车专用的 `spawn_offset_x`。只有露天取样点生成雪花。
- `count` 是密度参数，0 禁止生成。自然雪会分摊生成量，实际可见数量还受粒子设置、遮挡、地面碰撞和寿命影响。
- 三个 `static_*` 速度参数依次控制基础下落、随机水平漂移和摆动，单位为格/tick，范围 0～1。省略时沿用示例默认值。想让雪垂直下落，可将后两项同时设为 0。
- 保存后执行 `/reload` 并重新开局。局内可用 `/wathe:setVisual snow true` 或 `false` 临时切换。没有配置雪的旧静态地图默认无雪。
