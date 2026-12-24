package com.petmed.app.care

import com.petmed.app.data.model.CareLog
import com.petmed.app.interview.RedFlagDetector

/**
 * 紅燈單：碰到就直接告訴飼主很嚴重，請盡快就醫。三種會員都有（本 App 不分會員）。
 * 只收有出處的項目；用規則比對，不靠 AI，AI 失效也會提醒。
 */
object CareRedFlags {

    data class Flag(val title: String, val guidance: String, val source: String)

    /** 長期紀錄裡的紅燈項目 */
    val URINE_BLOCKED = Flag(
        "尿不出來",
        "一直蹲貓砂盆或廁所卻尿不出來，可能是尿道阻塞，屬於緊急狀況，公貓尤其要注意。請立刻聯絡獸醫或急診動物醫院，盡快就醫。",
        "Merck Veterinary Manual 飼主版（貓下泌尿道疾病：尿道阻塞為緊急狀況）"
    )

    /** 依某一天的紀錄找出紅燈。備註欄的文字也會用緊急關鍵字比對（中毒、抽搐、呼吸困難等）。 */
    fun check(log: CareLog?): List<Flag> {
        if (log == null) return emptyList()
        val v = CareSpec.decode(log.itemsJson)
        val out = mutableListOf<Flag>()
        if (v["urine"] == "尿不出來") out += URINE_BLOCKED
        RedFlagDetector.detect(log.note).forEach { out += Flag(it.title, it.guidance, it.source) }
        return out
    }

    /** 給紅燈單頁面列出全部項目 */
    fun all(): List<Flag> = listOf(URINE_BLOCKED) +
        com.petmed.app.interview.RedFlag.values().map { Flag(it.title, it.guidance, it.source) }
}
