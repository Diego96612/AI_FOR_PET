package com.petmed.app.care

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 18 項長期紀錄的定義（簡報第 9 頁）。不做會員，所以 18 項全部開放。
 * 只記飼主自己看得到的事；App 不解讀成病名。
 */
object CareSpec {

    enum class Kind { SINGLE, MULTI, NUMBER }

    /** 一個輸入欄位。NUMBER 用 [unit]；SINGLE、MULTI 用 [options]。[normal] 是「沒有異狀」的選項。 */
    data class Field(
        val key: String,
        val label: String,
        val kind: Kind,
        val options: List<String> = emptyList(),
        val unit: String = "",
        val normal: String? = null,
        val optional: Boolean = false,
    )

    /** 一個紀錄項目，可以有好幾個欄位（例如排便：次數、軟硬、顏色）。 */
    data class Item(val key: String, val title: String, val group: String, val fields: List<Field>)

    const val GROUP_BASIC = "每天的基礎 8 項"
    const val GROUP_BODY = "身體 5 項"
    const val GROUP_ACTIVITY = "活動 5 項"

    private fun single(key: String, label: String, vararg o: String, normal: String? = o.firstOrNull(), optional: Boolean = false) =
        Field(key, label, Kind.SINGLE, o.toList(), normal = normal, optional = optional)

    private fun multi(key: String, label: String, vararg o: String) =
        Field(key, label, Kind.MULTI, o.toList(), normal = o.first())

    private fun number(key: String, label: String, unit: String, optional: Boolean = true) =
        Field(key, label, Kind.NUMBER, unit = unit, optional = optional)

    val items: List<Item> = listOf(
        // ── 基礎 8 項 ──
        Item("weight", "體重", GROUP_BASIC, listOf(number("weight", "體重", "公斤"))),
        Item("food", "飲食", GROUP_BASIC, listOf(single("food", "今天吃了多少", "吃光", "剩一半", "沒吃"))),
        Item("water", "喝水", GROUP_BASIC, listOf(
            single("water", "跟平常比", "正常", "變多", "變少"),
            number("water_ml", "量到的水量（選填）", "ml"),
        )),
        Item("stool", "排便", GROUP_BASIC, listOf(
            number("stool_count", "次數", "次"),
            single("stool_form", "軟硬", "成形", "偏軟", "水狀", "偏硬", optional = true),
            single("stool_color", "顏色", "咖啡色", "黑色", "帶血", "其他", optional = true),
        )),
        Item("urine", "排尿", GROUP_BASIC, listOf(
            single("urine", "跟平常比", "正常", "變多", "變少", "尿不出來"),
            number("urine_clumps", "貓砂尿塊（選填）", "團"),
        )),
        Item("energy", "精神", GROUP_BASIC, listOf(
            single("energy", "今天的精神", "無精打采", "有點懶", "正常", "活潑", "亢奮", normal = "正常"),
        )),
        Item("medication", "餵藥", GROUP_BASIC, listOf(
            single("medication", "餵藥狀況", "今天不用", "順利", "吐出", "拒吃", normal = "順利", optional = true),
        )),
        Item("coat", "毛髮", GROUP_BASIC, listOf(multi("coat", "毛髮狀況", "正常", "掉毛變多", "禿一塊"))),
        // ── 身體 5 項 ──
        Item("oral", "口腔", GROUP_BODY, listOf(multi("oral", "口腔", "正常", "口臭", "牙齦紅腫"))),
        Item("skin", "皮膚", GROUP_BODY, listOf(multi("skin", "皮膚", "正常", "發紅", "紅疹", "小膿包"))),
        Item("vomit", "嘔吐", GROUP_BODY, listOf(
            number("vomit_count", "次數", "次"),
            single("vomit_what", "吐了什麼", "沒吐", "毛球", "食物", "液體", "其他", optional = true),
        )),
        Item("eyes_nose", "眼鼻", GROUP_BODY, listOf(multi("eyes_nose", "眼鼻", "正常", "眼屎多", "眼紅", "流鼻水"))),
        Item("ears", "耳朵", GROUP_BODY, listOf(multi("ears", "耳朵", "正常", "有異味", "紅腫", "耳垢多", "甩頭抓耳"))),
        // ── 活動 5 項 ──
        Item("exercise", "運動", GROUP_ACTIVITY, listOf(
            number("exercise_min", "分鐘數", "分鐘"),
            single("exercise_gait", "走得順不順", "順", "有點卡", optional = true),
        )),
        Item("limbs", "四肢", GROUP_ACTIVITY, listOf(multi("limbs", "四肢", "正常", "起身慢", "上下樓困難", "一直舔腳"))),
        Item("grooming", "美容洗澡", GROUP_ACTIVITY, listOf(
            Field("grooming", "今天做了", Kind.MULTI, listOf("沒有", "洗澡", "剪指甲", "順便看皮膚"), normal = "沒有"),
        )),
        Item("recovery", "看診後恢復", GROUP_ACTIVITY, listOf(
            single("recovery", "跟看診前比", "沒有看診", "好轉", "差不多", "變差", optional = true),
        )),
        Item("voice", "叫聲", GROUP_ACTIVITY, listOf(single("voice", "叫聲", "正常", "變大聲", "變小聲", optional = true))),
    )

    val fields: List<Field> = items.flatMap { it.fields }
    fun field(key: String): Field? = fields.firstOrNull { it.key == key }

    /** 複選答案的分隔符號 */
    const val SEP = "；"

    private val gson = Gson()
    private val mapType = object : TypeToken<Map<String, String>>() {}.type

    fun decode(json: String): Map<String, String> =
        runCatching { gson.fromJson<Map<String, String>>(json, mapType) ?: emptyMap() }.getOrDefault(emptyMap())

    fun encode(values: Map<String, String>): String = gson.toJson(values.filterValues { it.isNotBlank() })
}

/** 日期一律用台灣時間。 */
object Day {
    val TZ: TimeZone = TimeZone.getTimeZone("Asia/Taipei")

    private fun fmt() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TZ }

    fun of(ms: Long): String = fmt().format(Date(ms))
    fun today(): String = of(System.currentTimeMillis())

    /** n 天前（n 可為負數代表 n 天後） */
    fun ago(n: Int, from: String = today()): String {
        val c = Calendar.getInstance(TZ).apply { time = fmt().parse(from)!!; add(Calendar.DAY_OF_YEAR, -n) }
        return fmt().format(c.time)
    }

    /** 12/14（一） */
    fun pretty(date: String): String {
        val d = runCatching { fmt().parse(date) }.getOrNull() ?: return date
        val c = Calendar.getInstance(TZ).apply { time = d }
        val wd = "日一二三四五六"[c.get(Calendar.DAY_OF_WEEK) - 1]
        return "${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.DAY_OF_MONTH)}（$wd）"
    }

    /** 星期幾的一個字：一、二…日 */
    fun weekday(date: String): String {
        val d = runCatching { fmt().parse(date) }.getOrNull() ?: return ""
        val c = Calendar.getInstance(TZ).apply { time = d }
        return "日一二三四五六"[c.get(Calendar.DAY_OF_WEEK) - 1].toString()
    }
}
