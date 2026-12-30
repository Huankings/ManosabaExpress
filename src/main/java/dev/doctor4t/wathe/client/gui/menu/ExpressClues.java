package dev.doctor4t.wathe.client.gui.menu;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 质证时的两张纸签。每次进场持有自己的一份签，单人与多人只共用客户端本次运行的抽取顺序。
 * 短案均为背景故事，既不读取玩家身份、地图或服名，也不消耗世界随机数或写入存档。
 */
final class ExpressClues {
    // 翻译键与中英文兜底随同一条线索保存。资源重载后按当前语言取字，不缓存渲染结果。
    record Line(String key, String zh, String en) {}
    private record Pair(Line testimony, Line evidence) {}

    // 一轮对应十三席。按整对洗牌，保留最初三组的翻译键，已有资源包仍可单独覆盖它们。
    private static final List<Pair> DECK = Arrays.asList(
            new Pair(new Line("trial.bell", "午夜后，钟楼再没响过。", "“The bell fell silent at midnight.”"),
                     new Line("trial.recording", "钟楼录音 · 零时十三分的钟声", "A bell recorded at 12:13 a.m.")),
            new Pair(new Line("trial.ferry", "今晚，渡船没有离岸。", "“The ferry never left tonight.”"),
                     new Line("trial.pier", "渡口簿 · 零时十三分离岸", "Pier log · Departed at 12:13 a.m.")),
            new Pair(new Line("trial.snow", "雪停后，无人穿过中庭。", "“No one crossed after the snow.”"),
                     new Line("trial.print", "中庭新雪上，留着一行足印。", "Fresh footprints in the court.")),
            new Pair(new Line("trial.ticket.claim", "我没上过这趟列车。", "“I never boarded this train.”"),
                     new Line("trial.ticket.proof", "她的车票上有今夜的剪孔。", "Her ticket was punched tonight.")),
            new Pair(new Line("trial.letter.claim", "我没拆过那封信。", "“I never opened that letter.”"),
                     new Line("trial.letter.proof", "她袖口粘着半枚火漆印。", "Half the wax seal on her cuff.")),
            new Pair(new Line("trial.mirror.claim", "镜子里只有我一个人。", "“I was alone in the mirror.”"),
                     new Line("trial.mirror.proof", "镜中，第二道影子在招手。", "A second shadow waves back.")),
            new Pair(new Line("trial.rose.claim", "我没碰过那枝蔷薇。", "“I never touched the rose.”"),
                     new Line("trial.rose.proof", "她的白手套里嵌着一根刺。", "A thorn in her white glove.")),
            new Pair(new Line("trial.register.claim", "我早在清晨就签了名。", "“I signed the roll at dawn.”"),
                     new Line("trial.register.proof", "入夜了，只有她的墨迹未干。", "At dusk, only her ink is wet.")),
            new Pair(new Line("trial.candle.claim", "第十三支蜡烛没点过。", "“Candle XIII was never lit.”"),
                     new Line("trial.candle.proof", "烛芯焦黑，蜡泪尚温。", "A black wick. The wax is warm.")),
            new Pair(new Line("trial.music_box.claim", "我没给八音盒上过弦。", "“I never wound the music box.”"),
                     new Line("trial.music_box.proof", "发条钥匙上有她的指纹。", "Her prints on the winding key.")),
            new Pair(new Line("trial.banquet.claim", "她缺席了昨晚的宴会。", "“She missed the banquet.”"),
                     new Line("trial.banquet.proof", "晚宴合照里，她坐在第十三席。", "Photo · She sits in seat XIII.")),
            new Pair(new Line("trial.vial.claim", "那只玻璃瓶是空的。", "“The glass vial was empty.”"),
                     new Line("trial.vial.proof", "瓶底，一只血蝶正在振翅。", "Crimson wings stir in the vial.")),
            new Pair(new Line("trial.library.claim", "我从未借过禁书。", "“I never borrowed a banned book.”"),
                     new Line("trial.library.proof", "禁书的借阅卡上有她的魔印。", "Her sigil on the loan card."))
    );

    // 只有客户端绘制纸签时才访问。位置到末尾后再洗牌，首轮也从随机顺序开始。
    private static int next = DECK.size();
    private static Pair previous;
    private Pair selected;

    Line line(boolean evidence) {
        // 原版可能连续切换多个加载屏幕，再把剩余动画交给世界首帧。只在第一张可见纸签上
        // 抽取一次，此后两侧、每一帧和减少动态的静态画面都复用同一对。提前取消或跳过不消耗签。
        if (selected == null) {
            if (next == DECK.size()) {
                var random = ThreadLocalRandom.current();
                Collections.shuffle(DECK, random);
                // 跨轮也不能连看同一案。等概率换入其余任一案，避免固定偏向第二张。
                if (DECK.size() > 1 && DECK.getFirst() == previous) {
                    Collections.swap(DECK, 0, random.nextInt(1, DECK.size()));
                }
                next = 0;
            }
            selected = DECK.get(next++);
            previous = selected;
        }
        return evidence ? selected.evidence() : selected.testimony();
    }
}
