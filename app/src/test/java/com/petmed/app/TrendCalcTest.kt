package com.petmed.app

import com.petmed.app.care.CareSpec
import com.petmed.app.care.TrendCalc
import com.petmed.app.data.model.CareLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendCalcTest {

    private fun log(vararg v: Pair<String, String>) =
        CareLog(petId = 1, date = "2026-12-24", itemsJson = CareSpec.encode(mapOf(*v)))

    // 和示範資料一樣的數字
    private val thisWater = listOf(160, 170, 180, 205, 220, 235, 240)
    private val lastWater = listOf(158, 162, 160, 159, 161, 160, 160)
    private val thisClumps = listOf(3, 4, 4, 4, 4, 4, 5)

    private val current = thisWater.indices.map { i ->
        log("food" to "吃光", "water_ml" to "${thisWater[i]}", "urine_clumps" to "${thisClumps[i]}",
            "weight" to "4.2", "vomit_count" to "0", "medication" to "順利", "recovery" to "好轉")
    }
    private val previous = lastWater.indices.map { i ->
        log("food" to "吃光", "water_ml" to "${lastWater[i]}", "urine_clumps" to "3",
            "weight" to "4.2", "vomit_count" to if (i == 2) "1" else "0", "medication" to "今天不用", "recovery" to "沒有看診")
    }

    @Test
    fun demoWeek() {
        val r = TrendCalc.week(current, previous)
        assertEquals(26, Math.round(r.numbers.getValue("water_ml").percent!!).toInt())
        assertEquals(listOf("water_ml", "urine_clumps"), r.changes.map { it.key })
        assertEquals("喝水和尿塊都變多，食慾和體重沒變。", r.sentence)
        assertEquals("喝水這週比上週多 26%，看診時要說明嗎？", r.changes.first().question)
    }

    @Test
    fun optionNeedsThreeMoreDays() {
        val prev = List(7) { log("eyes_nose" to "正常") }
        val two = List(7) { log("eyes_nose" to if (it < 2) "眼屎多" else "正常") }
        val three = List(7) { log("eyes_nose" to if (it < 3) "眼屎多" else "正常") }
        assertTrue(TrendCalc.week(two, prev).changes.isEmpty())
        assertEquals("眼鼻有狀況的天數變多。", TrendCalc.week(three, prev).sentence)
    }

    @Test
    fun waterWithoutNumbersUsesOptions() {
        val prev = List(7) { log("water" to "正常") }
        val cur = List(7) { log("water" to if (it < 4) "變多" else "正常") }
        assertEquals("喝水變多。", TrendCalc.week(cur, prev).sentence)
    }

    @Test
    fun emptyWeeks() {
        assertEquals("這 7 天還沒有紀錄。", TrendCalc.week(emptyList(), previous).sentence)
        assertEquals("上週沒有紀錄可以比較。", TrendCalc.week(current, emptyList()).sentence)
    }

    @Test
    fun today() {
        val lines = TrendCalc.day(log("water_ml" to "240", "food" to "剩一半", "medication" to "今天不用"), previous)
        assertEquals(listOf("喝水 240 ml，比前 7 天平均多 50%", "食慾：剩一半"), lines)
    }

    @Test
    fun aiNumbersMustComeFromSource() {
        assertTrue(TrendCalc.numbersFrom("喝水多了 26%。", "喝水比上週多 26%"))
        assertFalse(TrendCalc.numbersFrom("喝水多了 30%。", "喝水比上週多 26%"))
    }
}
