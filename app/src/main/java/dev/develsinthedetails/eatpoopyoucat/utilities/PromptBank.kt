package dev.develsinthedetails.eatpoopyoucat.utilities

import kotlin.random.Random

/**
 * Built-in offline bilingual prompt bank for Turn 1 inspiration dice.
 */
object PromptBank {
    private val zhPrompts = listOf(
        "一只戴高礼帽的猫正在给老鼠写一封长信",
        "恐龙骑着滑板车去菜市场买西瓜",
        "宇航员在月球上支起一口火锅",
        "企鹅戴着墨镜在沙漠里晒日光浴",
        "一只八爪鱼同时弹吉他、打鼓和吹喇叭",
        "机器人偷偷把闹钟藏进了冰箱",
        "长颈鹿因为脖子太长够不到低矮的雨伞",
        "大熊猫穿着西装在办公室里打瞌睡",
        "一只青蛙举着荷叶在雨里等公交车",
        "外星人第一次吃臭豆腐露出了怀疑人生的表情",
        "松鼠为了抢一颗坚果和乌鸦展开拔河比赛",
        "超人忘了带披风只好披着床单飞上天",
        "一只柯基坐在扫地机器人上巡视客厅",
        "猫咪把鱼缸当成了电视机看得入迷",
        "海盗船长对着藏宝图研究怎么点外卖",
        "雪人躲在太阳伞下面紧张地吹着小风扇",
        "一只柴犬背着书包急匆匆赶早八地铁",
        "乌龟背上驮着一栋冒烟的小木屋去旅行",
        "刺猬小心翼翼地抱着一串彩色气球",
        "大象踮着脚尖害怕踩到地上的小蚂蚁",
        "魔法师挥动魔杖把作业本变成了一盘烤串",
        "一只公鸡戴着降噪耳机拒绝在早上打鸣",
        "鲸鱼喷出的水柱顶起了一艘纸折小船",
        "懒惰的树懒在百米赛跑起点打了个哈欠",
        "一只仓鼠在滚轮里跑出了火花和闪电",
        "鸭子排成一排在斑马线上等红绿灯",
        "稻草人拿着手机和乌鸦一起自拍",
        "美人鱼坐在礁石上用吹风机吹干长发",
        "一只河马试图挤进一个迷你游泳圈",
        "小幽灵半夜掀开被子被自己的影子吓了一跳",
        "厨师抛起的煎饼粘在了天花板吊扇上",
        "一只绵羊理完发后害羞地裹紧了毛巾",
        "蜜蜂开着一架迷你直升机去采向日葵花蜜",
        "奶牛站在星空下好奇地盯着发光的飞碟",
        "一只橘猫稳稳地把笔记本电脑当成了暖手宝",
        "小熊抱紧蜂蜜罐结果整只头卡在了里面"
    )

    private val enPrompts = listOf(
        "A cat wearing a top hat writing a long letter to a mouse",
        "A dinosaur riding a scooter to buy a giant watermelon",
        "An astronaut cooking hotpot on the surface of the moon",
        "A penguin in sunglasses sunbathing in the desert",
        "An octopus playing guitar, drums, and trumpet all at once",
        "A robot sneaking an alarm clock into the refrigerator",
        "A giraffe struggling to fit under a tiny umbrella in the rain",
        "A panda in a business suit falling asleep at an office desk",
        "A frog holding a lily pad while waiting at a bus stop",
        "An alien trying spicy noodles for the very first time",
        "A squirrel and a crow having a tug-of-war over a giant acorn",
        "A superhero flying with a bedsheet after losing their cape",
        "A corgi riding a robot vacuum like a royal chariot",
        "A cat watching a goldfish bowl like it is a TV show",
        "A pirate captain reading a treasure map upside down",
        "A snowman nervously holding a tiny fan under a beach umbrella",
        "A dog wearing a backpack sprinting to catch the morning train",
        "A turtle carrying a cozy little cabin with a chimney on its shell",
        "A hedgehog very carefully hugging a bunch of balloons",
        "An elephant tiptoeing to avoid stepping on a tiny ant",
        "A wizard turning a pile of homework into a plate of tacos",
        "A rooster wearing headphones refusing to wake up at sunrise",
        "A whale balancing a paper boat on top of its water spout",
        "A sloth yawning dramatically at the starting line of a race",
        "A hamster running so fast on a wheel that sparks fly out",
        "A line of ducks patiently waiting at a crosswalk traffic light",
        "A scarecrow taking a cheerful selfie with a flock of crows",
        "A mermaid sitting on a rock drying her hair with a hairdryer",
        "A hippo trying to squeeze into a tiny inflatable duck float",
        "A little ghost getting startled by its own shadow at midnight",
        "A chef flipping a pancake straight onto the ceiling fan",
        "A freshly sheared sheep shyly wrapping itself in a towel",
        "A bumblebee piloting a tiny helicopter toward a sunflower",
        "A cow staring curiously at a glowing UFO in the night sky",
        "A chubby orange cat sleeping squarely on top of a warm laptop",
        "A bear getting its whole head stuck inside a giant honey jar"
    )

    private var lastIndex: Int = -1

    fun randomPrompt(isChinese: Boolean = AppLocaleManager.isChinese()): String {
        val list = if (isChinese) zhPrompts else enPrompts
        if (list.isEmpty()) return ""
        if (list.size == 1) return list[0]
        var idx = Random.nextInt(list.size)
        if (idx == lastIndex) {
            idx = (idx + 1) % list.size
        }
        lastIndex = idx
        return list[idx]
    }
}
