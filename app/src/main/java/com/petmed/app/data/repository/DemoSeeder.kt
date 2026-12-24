package com.petmed.app.data.repository

import android.content.Context
import com.petmed.app.care.CareSpec
import com.petmed.app.care.Day
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.Appointment
import com.petmed.app.data.model.CareCheck
import com.petmed.app.data.model.CareLog
import com.petmed.app.data.model.Checkup
import com.petmed.app.data.model.Expense
import com.petmed.app.data.model.MedicationRecord
import com.petmed.app.data.model.Pet
import com.petmed.app.data.model.PointEntry
import com.petmed.app.data.model.Post
import com.petmed.app.data.model.VetOrder
import com.petmed.app.data.model.VisitQuestion

/**
 * 模擬資料（全部虛構，沒有真實飼主或就診資料）：米粒，貓，8 歲，住室內，14 天的紀錄。
 * - 這 7 天（含今天）喝水 160→240 ml，上週平均約 160 ml；尿塊這週平均 4 團，上週 3 團。食慾、體重沒變。
 * - 社群貼文與「睡姿大賞」衝榜 10 筆、點數 1,250 點。
 * 同步時寫到「AI照顧日記（示範）」，不會混進真的紀錄。
 */
object DemoSeeder {

    const val PET_NAME = "米粒"
    const val TOPIC = "睡姿大賞"

    /** 這 7 天的喝水量（6 天前 → 今天），和簡報週報圖一致 */
    val WATER_THIS_WEEK = listOf(160, 170, 180, 205, 220, 235, 240)
    private val WATER_LAST_WEEK = listOf(158, 162, 160, 159, 161, 160, 160)
    private val CLUMPS_THIS_WEEK = listOf(3, 4, 4, 4, 4, 4, 5)

    suspend fun seedIfEmpty(c: Context) {
        val db = AppDatabase.getInstance(c)
        if (DemoStore.seeded(c) || db.petDao().getAllOnce().isNotEmpty()) return
        seed(c)
    }

    /** 清掉所有資料，重新放入示範資料。 */
    suspend fun reset(c: Context) {
        AppDatabase.getInstance(c).clearAllTables()
        seed(c)
    }

    /** 清掉示範資料，開始記錄自己的寵物。 */
    suspend fun clear(c: Context) {
        AppDatabase.getInstance(c).clearAllTables()
        DemoStore.setDemo(c, false)
        DemoStore.setSeeded(c, true)
    }

    private suspend fun seed(c: Context) {
        val db = AppDatabase.getInstance(c)
        val today = Day.today()
        val birth = (today.take(4).toInt() - 8).toString() + "-03-15"
        val petId = db.petDao().insert(
            Pet(name = PET_NAME, species = "貓", breed = "米克斯", birthDate = birth, weight = "4.2", indoor = true, sex = "公",
                notes = "示範資料")
        ).toInt()
        CurrentPet.set(c, petId)
        val me = FamilyStore.myName(c)
        val family = "周子謙"
        FamilyStore.setMembers(c, listOf(me, family))

        // ── 14 天長期紀錄 ──
        for (i in 13 downTo 0) {
            val date = Day.ago(i)
            val thisWeek = i <= 6
            val ml = if (thisWeek) WATER_THIS_WEEK[6 - i] else WATER_LAST_WEEK[13 - i]
            val clumps = if (thisWeek) CLUMPS_THIS_WEEK[6 - i] else 3
            val v = mutableMapOf(
                "food" to "吃光",
                "water" to if (ml >= 200) "變多" else "正常",
                "water_ml" to ml.toString(),
                "stool_count" to "1", "stool_form" to "成形", "stool_color" to "咖啡色",
                "urine" to if (clumps >= 4) "變多" else "正常",
                "urine_clumps" to clumps.toString(),
                "energy" to "正常",
                "medication" to if (i <= 4) "順利" else "今天不用",
                "coat" to "正常",
                "oral" to "正常", "skin" to "正常", "eyes_nose" to if (i in 5..9) "眼屎多" else "正常", "ears" to "正常",
                "vomit_count" to if (i == 11) "1" else "0",
                "exercise_min" to (15 + (i * 7) % 11).toString(), "exercise_gait" to "順",
                "limbs" to "正常", "voice" to "正常",
                "recovery" to if (i <= 4) "好轉" else "沒有看診",
            )
            if (i == 11) v["vomit_what"] = "毛球"
            if (i == 0 || i == 7) v["weight"] = "4.2"
            if (i == 9) v["grooming"] = "剪指甲${CareSpec.SEP}順便看皮膚"
            db.recordDao().upsertLog(
                CareLog(petId = petId, date = date, itemsJson = CareSpec.encode(v),
                    updatedBy = if (i % 3 == 0) family else me, updatedAt = System.currentTimeMillis() - i * 86_400_000L)
            )
            if (i >= 1) {
                db.recordDao().upsertCheck(CareCheck(petId = petId, date = date, taskKey = "feed:早餐", label = "早餐", doneBy = family, doneAt = at(date, "08:05")))
                db.recordDao().upsertCheck(CareCheck(petId = petId, date = date, taskKey = "feed:晚餐", label = "晚餐", doneBy = me, doneAt = at(date, "19:05")))
            }
        }
        db.recordDao().upsertCheck(CareCheck(petId = petId, date = today, taskKey = "feed:早餐", label = "早餐", doneBy = family, doneAt = at(today, "08:05")))

        // ── 提醒：餵食兩餐，加上醫囑轉來的眼藥水 ──
        val everyDay = "1,2,3,4,5,6,7"
        db.medicationRecordDao().insert(MedicationRecord(medicationName = "早餐", isRepeat = true, repeatDays = everyDay, repeatTime = "08:00", kind = MedicationRecord.KIND_FEED, petId = petId))
        db.medicationRecordDao().insert(MedicationRecord(medicationName = "晚餐", isRepeat = true, repeatDays = everyDay, repeatTime = "19:00", kind = MedicationRecord.KIND_FEED, petId = petId))
        val orderId = db.orderDao().upsertOrder(
            VetOrder(petId = petId, photoPath = "", createdAt = System.currentTimeMillis() - 5 * 86_400_000L, status = VetOrder.STATUS_CONFIRMED,
                aiJson = """{"items":[{"what":"眼藥水","times":["08:00","20:00"],"days":"7 天","who":"","note":"藥袋寫 BID，一天兩次"}]}""",
                unclear = "藥袋上「OS」是點哪一眼？", confirmedAt = System.currentTimeMillis() - 5 * 86_400_000L)
        )
        db.medicationRecordDao().insert(MedicationRecord(medicationName = "眼藥水（早）", isRepeat = true, repeatDays = everyDay, repeatTime = "08:00", petId = petId, orderId = orderId, notes = "醫囑轉來，共 7 天"))
        db.medicationRecordDao().insert(MedicationRecord(medicationName = "眼藥水（晚）", isRepeat = true, repeatDays = everyDay, repeatTime = "20:00", petId = petId, orderId = orderId, notes = "醫囑轉來，共 7 天"))

        // ── 回診、支出、體檢、問題清單 ──
        db.recordDao().upsertAppointment(Appointment(petId = petId, dateTime = Day.ago(-3) + " 10:30", hospital = "示意動物醫院（士林區）", purpose = "回診：看眼睛"))
        db.recordDao().upsertExpense(Expense(petId = petId, date = Day.ago(10), category = "飼料", amount = 1280, note = "乾糧 2 公斤"))
        db.recordDao().upsertExpense(Expense(petId = petId, date = Day.ago(5), category = "醫療", amount = 650, note = "看眼睛"))
        db.recordDao().upsertExpense(Expense(petId = petId, date = Day.ago(3), category = "用品", amount = 299, note = "貓砂"))
        db.recordDao().upsertCheckup(Checkup(petId = petId, date = Day.ago(5), item = "體重", result = "4.2 公斤", hospital = "示意動物醫院"))
        db.reportDao().upsertQuestion(VisitQuestion(petId = petId, text = "藥袋上「OS」是點哪一眼？", source = VisitQuestion.SOURCE_ORDER))
        db.reportDao().upsertQuestion(VisitQuestion(petId = petId, text = "點完眼藥水會一直眨眼，這樣正常嗎？", source = VisitQuestion.SOURCE_OWNER))

        // ── 社群：睡姿大賞 10 筆（虛構）＋一般貼文 ──
        val ranking = listOf(
            Triple("小魚媽", "布丁", 328), Triple("阿肥爸", "黑糖", 291), Triple("Momo", "麻糬", 264), Triple("林小姐", "可樂", 237),
            Triple("貓奴阿哲", "芝麻", 215), Triple("豆花家", "豆花", 198), Triple("Yuki", "雪球", 176), Triple("陳先生", "旺財", 152),
            Triple("小安", "奶茶", 131), Triple("阿凱", "牛奶", 109),
        )
        val now = System.currentTimeMillis()
        ranking.forEachIndexed { i, (who, pet, likes) ->
            db.socialDao().upsertPost(Post(author = who, petName = pet, text = "${pet}的招牌睡姿，參加這週的睡姿大賞！", artSeed = i,
                likes = likes, createdAt = now - (i + 1) * 3_600_000L * 5, topic = TOPIC))
        }
        listOf(
            Triple("豆花家", "豆花", "今天第一次自己進外出籠，給牠一個讚"),
            Triple("林小姐", "可樂", "換了新的貓抓板，整個下午都在上面"),
            Triple("阿凱", "牛奶", "量了一週喝水量，原來每天差這麼多"),
        ).forEachIndexed { i, (who, pet, text) ->
            db.socialDao().upsertPost(Post(author = who, petName = pet, text = text, artSeed = 10 + i, likes = 40 - i * 9, createdAt = now - (i + 1) * 7_200_000L))
        }

        // ── 點數：合計 1,250 點 ──
        db.socialDao().addPoints(PointEntry(key = "welcome", date = Day.ago(13), reason = "新用戶禮", points = 520))
        for (i in 13 downTo 0) {
            db.socialDao().addPoints(PointEntry(key = "task:${Day.ago(i)}:record", date = Day.ago(i), reason = "完成每日紀錄", points = 30))
            if (i >= 1) db.socialDao().addPoints(PointEntry(key = "task:${Day.ago(i)}:feed", date = Day.ago(i), reason = "餵食打勾", points = 20))
        }
        db.socialDao().addPoints(PointEntry(key = "week:demo1:post", date = Day.ago(8), reason = "每週發文", points = 50))

        DemoStore.setDemo(c, true)
        DemoStore.setSeeded(c, true)
    }

    /** 台灣時間某天某時的毫秒，示範打勾時間用。 */
    private fun at(date: String, hm: String): Long =
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.TAIWAN)
            .apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Taipei") }
            .parse("$date $hm")?.time ?: System.currentTimeMillis()
}
