package com.petmed.app.care

import com.petmed.app.data.model.CareLog
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 變化由程式先算好，AI 只負責說明。這裡只描述多、少、沒變，不說原因。
 * 純 Kotlin，可單元測試。
 */
object TrendCalc {

    /** 數字項：平均值變化達這個百分比算大變化 */
    const val BIG_PERCENT = 15.0
    /** 選項項目：有狀況的天數比上週多這麼多天算變化 */
    const val BIG_DAYS = 3

    enum class Dir { UP, DOWN }

    /** 數字項的比較。[percent] 在上週沒有資料或平均是 0 時為 null。 */
    data class Num(
        val key: String,
        val name: String,
        val unit: String,
        val current: Double?,
        val previous: Double?,
        val percent: Double?,
        val dir: Dir?,
    ) {
        val big: Boolean get() = dir != null
    }

    /** 一項大變化：[phrase] 給清單用，[question] 給看診問題清單用。 */
    data class Change(val key: String, val name: String, val dir: Dir, val phrase: String, val question: String)

    data class Result(
        val numbers: Map<String, Num>,
        val changes: List<Change>,
        /** 食慾、體重裡有資料可比而且沒變的 */
        val steady: List<String>,
        val sentence: String,
    )

    private val NUMBER_KEYS = listOf(
        Triple("water_ml", "喝水", "ml"),
        Triple("urine_clumps", "尿塊", "團"),
        Triple("weight", "體重", "公斤"),
        Triple("exercise_min", "運動時間", "分鐘"),
        Triple("vomit_count", "嘔吐次數", "次"),
    )

    /** 選項欄位與顯示名稱。洗澡等「做了什麼」不算狀況，所以不列。 */
    private val OPTION_KEYS = listOf(
        "food" to "食慾", "water" to "喝水", "urine" to "排尿", "stool_form" to "排便軟硬",
        "stool_color" to "排便顏色", "energy" to "精神", "medication" to "餵藥", "coat" to "毛髮",
        "oral" to "口腔", "skin" to "皮膚", "vomit_what" to "嘔吐", "eyes_nose" to "眼鼻", "ears" to "耳朵",
        "exercise_gait" to "走路", "limbs" to "四肢", "recovery" to "看診後恢復", "voice" to "叫聲",
    )

    /** 這個答案算不算有狀況。 */
    fun isUnusual(key: String, value: String): Boolean = when (key) {
        "medication" -> value == "吐出" || value == "拒吃"
        "recovery" -> value == "變差"
        else -> value != CareSpec.field(key)?.normal
    }

    private fun values(logs: List<CareLog>, key: String): List<String> =
        logs.mapNotNull { CareSpec.decode(it.itemsJson)[key]?.takeIf { v -> v.isNotBlank() } }

    fun numbersOf(logs: List<CareLog>, key: String): List<Double> = values(logs, key).mapNotNull { it.toDoubleOrNull() }

    /** 5.0 顯示 5，4.25 顯示 4.3 */
    fun fmt(v: Double): String {
        val r = (v * 10).roundToInt() / 10.0
        return if (r == r.toInt().toDouble()) r.toInt().toString() else r.toString()
    }

    private fun number(key: String, name: String, unit: String, current: List<Double>, previous: List<Double>): Num {
        val c = current.takeIf { it.isNotEmpty() }?.average()
        val p = previous.takeIf { it.isNotEmpty() }?.average()
        val pct = if (c != null && p != null && p != 0.0) (c - p) / p * 100 else null
        var dir: Dir? = when {
            pct != null && abs(pct) >= BIG_PERCENT -> if (pct > 0) Dir.UP else Dir.DOWN
            p == 0.0 && c != null && c > 0 -> Dir.UP
            else -> null
        }
        // 嘔吐只少 1 次不算趨勢
        if (key == "vomit_count" && dir == Dir.DOWN && previous.sum() - current.sum() < 2) dir = null
        return Num(key, name, unit, c, p, pct, dir)
    }

    private fun numberChange(n: Num): Change {
        val dir = n.dir!!
        val word = if (dir == Dir.UP) "多" else "少"
        val amount = n.percent?.let { " ${abs(it).roundToInt()}%" } ?: ""
        return Change(n.key, n.name, dir, "${n.name}變$word", "${n.name}這週比上週$word$amount，看診時要說明嗎？")
    }

    /** 這 7 天和前 7 天比較。 */
    fun week(current: List<CareLog>, previous: List<CareLog>): Result {
        val numbers = NUMBER_KEYS.associate { (key, name, unit) ->
            key to number(key, name, unit, numbersOf(current, key), numbersOf(previous, key))
        }
        val changes = mutableListOf<Change>()
        numbers.values.filter { it.big }.forEach { changes += numberChange(it) }

        fun days(logs: List<CareLog>, key: String, match: (String) -> Boolean) = values(logs, key).count(match)

        OPTION_KEYS.forEach { (key, name) ->
            if (values(previous, key).isEmpty()) return@forEach
            if (key == "water" || key == "urine") {
                // 有量到數字就看數字，沒有才看「變多、變少」
                val numKey = if (key == "water") "water_ml" else "urine_clumps"
                if (numbers.getValue(numKey).let { it.current != null && it.previous != null }) return@forEach
                listOf("變多" to Dir.UP, "變少" to Dir.DOWN).forEach { (option, dir) ->
                    val diff = days(current, key) { it == option } - days(previous, key) { it == option }
                    if (diff >= BIG_DAYS) {
                        changes += Change(key, name, dir, "$name$option",
                            "$name${option}的天數比上週多 $diff 天，看診時要說明嗎？")
                    }
                }
            } else {
                val diff = days(current, key) { isUnusual(key, it) } - days(previous, key) { isUnusual(key, it) }
                if (diff >= BIG_DAYS) {
                    changes += Change(key, name, Dir.UP, "${name}有狀況的天數變多",
                        "${name}有狀況的天數比上週多 $diff 天，看診時要說明嗎？")
                }
            }
        }

        val steady = mutableListOf<String>()
        if (values(current, "food").isNotEmpty() && values(previous, "food").isNotEmpty() && changes.none { it.key == "food" }) {
            steady += "食慾"
        }
        if (numbers.getValue("weight").let { it.current != null && it.previous != null && !it.big }) steady += "體重"

        return Result(numbers, changes, steady, sentence(current, previous, changes, steady))
    }

    private fun join(names: List<String>): String =
        if (names.size <= 1) names.joinToString("") else names.dropLast(1).joinToString("、") + "和" + names.last()

    private fun sentence(current: List<CareLog>, previous: List<CareLog>, changes: List<Change>, steady: List<String>): String {
        if (current.isEmpty()) return "這 7 天還沒有紀錄。"
        if (previous.isEmpty()) return "上週沒有紀錄可以比較。"
        val parts = mutableListOf<String>()
        fun group(dir: Dir, word: String) {
            val names = changes.filter { it.dir == dir && !it.phrase.endsWith("天數變多") }.map { it.name }.distinct()
            if (names.isNotEmpty()) parts += join(names) + (if (names.size > 1) "都" else "") + word
        }
        group(Dir.UP, "變多")
        group(Dir.DOWN, "變少")
        changes.filter { it.phrase.endsWith("天數變多") }.forEach { parts += it.phrase }
        if (parts.isEmpty()) parts += "和上週比沒有明顯變化"
        if (steady.isNotEmpty()) parts += join(steady) + "沒變"
        return parts.joinToString("，") + "。"
    }

    /** 今天和前 7 天比較的重點，一行一項。 */
    fun day(today: CareLog, previous: List<CareLog>): List<String> {
        val out = mutableListOf<String>()
        NUMBER_KEYS.forEach { (key, name, unit) ->
            val n = number(key, name, unit, numbersOf(listOf(today), key), numbersOf(previous, key))
            val c = n.current ?: return@forEach
            val dir = if (key == "vomit_count") (if (c > 0) Dir.UP else null) else n.dir
            if (dir == null) return@forEach
            val word = if (dir == Dir.UP) "多" else "少"
            val compare = n.percent?.let { "，比前 7 天平均$word ${abs(it).roundToInt()}%" } ?: ""
            out += "$name ${fmt(c)} $unit$compare"
        }
        val v = CareSpec.decode(today.itemsJson)
        OPTION_KEYS.forEach { (key, name) ->
            val value = v[key] ?: return@forEach
            if (value.isNotBlank() && isUnusual(key, value)) out += "$name：${value.replace(CareSpec.SEP, "、")}"
        }
        return out
    }

    /** AI 改寫後的數字必須都出自原文，避免它自己算或自己編。 */
    fun numbersFrom(output: String, source: String): Boolean {
        val pattern = Regex("\\d+(\\.\\d+)?")
        val allowed = pattern.findAll(source).map { it.value }.toSet()
        return pattern.findAll(output).all { it.value in allowed }
    }
}
