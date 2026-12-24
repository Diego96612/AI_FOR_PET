package com.petmed.app.ui.screens.social

import androidx.compose.ui.graphics.Color
import com.petmed.app.ui.components.Shape2
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.CatDark
import com.petmed.app.ui.theme.CatOrange
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Leaf
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.SoftBlue
import com.petmed.app.ui.theme.SoftPink
import com.petmed.app.ui.theme.SoftYellow
import com.petmed.app.ui.theme.Sun

/** 「睡著的貓或狗」插圖，座標 120×90。10 種姿勢，毛色與底色依編號變化。 */
const val SLEEP_ART_COUNT = 10

private class Coat(val fur: Color, val dark: Color, val line: Color = Ink)

private val COATS = listOf(
    Coat(CatOrange, CatDark),
    Coat(Color(0xFFB7BEC4), Color(0xFF808A93)),
    Coat(Color(0xFFC89A6B), Color(0xFF8E6440)),
    Coat(Color(0xFF4A5250), Color(0xFF2C3331), line = Paper),
    Coat(Color(0xFFF2D9A6), Color(0xFFC99F5C)),
    Coat(Color(0xFFFFFAF2), Color(0xFFD97B1F)),
    Coat(Color(0xFFA7775A), Color(0xFF6E4A35)),
    Coat(Color(0xFFD9CFC3), Color(0xFF7A6A5C)),
    Coat(Color(0xFFF0B46A), Color(0xFFB8732E)),
    Coat(Color(0xFF9AA5B1), Color(0xFF4F5B66)),
)

private val BACKS = listOf(SoftYellow, SoftBlue, SoftPink, Mint)

fun sleepArtBack(seed: Int): Color = BACKS[seed.mod(BACKS.size)]

private fun p(d: String, fill: Color? = null, stroke: Color? = null, width: Float = 0f) = Shape2.P(d, fill, stroke, width)

/** 閉著眼睛的頭：貓是尖耳，狗是垂耳。 */
private fun head(x: Float, y: Float, c: Coat, dog: Boolean): List<Shape2> = buildList {
    if (!dog) {
        add(p("M${x - 16} ${y - 4}L${x - 15} ${y - 24}L${x - 2} ${y - 14}z", fill = c.fur))
        add(p("M${x + 16} ${y - 4}L${x + 15} ${y - 24}L${x + 2} ${y - 14}z", fill = c.fur))
        add(p("M${x - 12} ${y - 13}L${x - 12} ${y - 19}L${x - 7} ${y - 15}z", fill = Coral))
        add(p("M${x + 12} ${y - 13}L${x + 12} ${y - 19}L${x + 7} ${y - 15}z", fill = Coral))
    }
    add(Shape2.E(x, y, 18f, 16f, c.fur))
    if (dog) {
        add(Shape2.E(x - 17f, y - 1f, 6f, 13f, c.dark))
        add(Shape2.E(x + 17f, y - 1f, 6f, 13f, c.dark))
        add(Shape2.E(x, y + 6f, 10f, 7f, Color(0xFFFFF3E0)))
    }
    add(p("M${x - 11} ${y - 2}q4 4 8 0M${x + 3} ${y - 2}q4 4 8 0", stroke = c.line, width = 2f))
    add(p("M${x - 3} ${y + 4}h6l-3 3.5z", fill = if (dog) Ink else Coral))
    add(p("M${x} ${y + 8}q-2 3-5 1M${x} ${y + 8}q2 3 5 1", stroke = if (dog) Ink else c.line, width = 1.4f))
}

private fun zz(x: Float, y: Float): List<Shape2> = listOf(
    p("M$x ${y}h8l-8 9h8", stroke = Brand, width = 2.2f),
    p("M${x + 12} ${y - 8}h5l-5 6h5", stroke = Brand, width = 1.8f),
)

fun sleepArt(seed: Int): List<Shape2> {
    val c = COATS[(seed + seed / SLEEP_ART_COUNT * 3).mod(COATS.size)]
    val dog = seed.mod(3) == 2
    return when (seed.mod(SLEEP_ART_COUNT)) {
        // 0 捲成一團
        0 -> listOf<Shape2>(Shape2.C(64f, 52f, 30f, fill = c.fur),
            p("M76 28q14 8 16 22M66 26q10 4 14 12", stroke = c.dark, width = 4f)) +
            head(46f, 58f, c, dog) +
            p("M92 58q-6 28-44 22", stroke = c.dark, width = 9f) + zz(96f, 18f)
        // 1 母雞蹲
        1 -> listOf<Shape2>(p("M92 70q22-2 16-24", stroke = c.dark, width = 8f),
            Shape2.R(24f, 42f, 72f, 38f, 19f, fill = c.fur),
            p("M38 46v10M82 46v10", stroke = c.dark, width = 4f)) +
            head(60f, 42f, c, dog) +
            Shape2.E(46f, 79f, 10f, 5f, c.dark) + Shape2.E(74f, 79f, 10f, 5f, c.dark) + zz(92f, 20f)
        // 2 翻肚
        2 -> listOf<Shape2>(p("M58 58L52 26M72 56l4-30M88 58l10-26M98 66l16-14", stroke = c.fur, width = 10f),
            Shape2.E(74f, 66f, 34f, 17f, c.fur), Shape2.E(74f, 62f, 22f, 9f, Color(0xFFFFF3E0)),
            Shape2.C(52f, 25f, 6f, fill = c.dark), Shape2.C(76f, 25f, 6f, fill = c.dark)) +
            head(32f, 62f, c, dog) + zz(12f, 22f)
        // 3 側躺伸腿
        3 -> listOf<Shape2>(p("M94 62q22 0 18-22", stroke = c.dark, width = 7f),
            Shape2.E(68f, 62f, 36f, 16f, c.fur),
            p("M54 70l-10 14M66 74l-4 12M86 72l12 12M96 68l16 8", stroke = c.fur, width = 9f),
            p("M64 48v10M76 48v12M88 52v9", stroke = c.dark, width = 4f)) +
            head(34f, 54f, c, dog) + zz(56f, 22f)
        // 4 蓋被子枕枕頭
        4 -> listOf<Shape2>(Shape2.R(10f, 34f, 56f, 40f, 16f, fill = Paper)) +
            head(40f, 50f, c, dog) +
            Shape2.R(34f, 58f, 78f, 28f, 14f, fill = Leaf) +
            p("M38 62h68", stroke = Paper, width = 5f) +
            Shape2.C(58f, 76f, 3f, fill = Paper) + Shape2.C(78f, 72f, 3f, fill = Paper) + Shape2.C(96f, 78f, 3f, fill = Paper) + zz(82f, 30f)
        // 5 睡在紙箱裡
        5 -> listOf<Shape2>(Shape2.E(66f, 50f, 34f, 20f, c.fur),
            p("M20 50l-10-12h20zM100 50l12-12H94z", fill = Color(0xFFD9A066))) +
            head(44f, 40f, c, dog) +
            Shape2.R(20f, 50f, 80f, 36f, 3f, fill = Color(0xFFC98A4B)) +
            p("M60 50v36", stroke = Color(0xFFEBC390), width = 8f) +
            Shape2.E(32f, 52f, 7f, 5f, c.dark) + Shape2.E(57f, 52f, 7f, 5f, c.dark) + zz(92f, 16f)
        // 6 窩在圓形睡窩
        6 -> listOf<Shape2>(Shape2.E(60f, 62f, 52f, 25f, Coral), Shape2.E(60f, 57f, 39f, 17f, Color(0xFFFFF3E0)),
            Shape2.E(68f, 54f, 27f, 17f, c.fur)) +
            head(48f, 52f, c, dog) +
            p("M92 56q-2 18-32 15", stroke = c.dark, width = 7f) +
            p("M8 62q6 24 52 25t52-25", stroke = Coral, width = 7f) + zz(94f, 20f)
        // 7 趴平往前伸手
        7 -> listOf<Shape2>(p("M100 66q16-8 8-30", stroke = c.dark, width = 7f),
            Shape2.E(76f, 68f, 34f, 13f, c.fur), p("M96 74l20 6", stroke = c.fur, width = 9f),
            p("M44 74L10 80M60 78l-30 8", stroke = c.fur, width = 10f),
            p("M70 56v9M84 57v9", stroke = c.dark, width = 4f)) +
            head(46f, 60f, c, dog) + zz(70f, 26f)
        // 8 坐著打瞌睡
        8 -> listOf<Shape2>(p("M78 80q28 2 22-20", stroke = c.dark, width = 8f),
            Shape2.E(60f, 62f, 24f, 24f, c.fur), Shape2.E(60f, 68f, 12f, 15f, Color(0xFFFFF3E0))) +
            head(54f, 34f, c, dog) +
            Shape2.E(48f, 84f, 9f, 5f, c.dark) + Shape2.E(72f, 84f, 9f, 5f, c.dark) + zz(86f, 20f)
        // 9 掛在層板邊
        else -> listOf<Shape2>(Shape2.C(98f, 20f, 11f, fill = Sun), Shape2.C(103f, 16f, 10f, fill = sleepArtBack(seed)),
            Shape2.E(62f, 42f, 34f, 17f, c.fur), p("M62 27v9M74 28v9", stroke = c.dark, width = 4f),
            Shape2.R(8f, 54f, 104f, 8f, 4f, fill = Brand),
            p("M88 50q16 6 10 34", stroke = c.dark, width = 8f), p("M56 52v24", stroke = c.fur, width = 9f)) +
            head(34f, 42f, c, dog) + zz(56f, 10f)
    }
}
