package com.petmed.app.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 長期紀錄：一隻寵物一天一筆。18 項的值存在 [itemsJson]（欄位鍵見 care/CareSpec.kt），
 * 例如 {"food":"吃光","water":"變多","water_ml":"205"}。沒填的鍵不存。
 */
@Entity(tableName = "care_logs", indices = [Index(value = ["petId", "date"], unique = true)])
data class CareLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    /** yyyy-MM-dd（台灣時間） */
    val date: String,
    val itemsJson: String = "{}",
    val note: String = "",
    /** 最後修改的家人（Google 名稱） */
    val updatedBy: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 家人打勾：誰在幾點完成了哪件事（餵食、餵藥）。同一天同一件事可以有不同人打勾，
 * 畫面上顯示「已由媽媽 08:05 完成」，避免重複餵藥。
 * taskKey 例：feed:早餐、med:12:08:00（med:提醒id:時間）。
 */
@Entity(tableName = "care_checks", indices = [Index(value = ["petId", "date", "taskKey"], unique = true)])
data class CareCheck(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    val date: String,
    val taskKey: String,
    val label: String,
    val doneBy: String,
    val doneAt: Long = System.currentTimeMillis()
)

/** 支出紀錄。 */
@Entity(tableName = "expenses", indices = [Index("petId")])
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    val date: String,
    /** 飼料、醫療、用品、美容、其他 */
    val category: String,
    /** 新台幣元 */
    val amount: Int,
    val note: String = ""
)

/** 體檢紀錄（飼主抄下來的檢查項目與結果，App 不解讀）。 */
@Entity(tableName = "checkups", indices = [Index("petId")])
data class Checkup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    val date: String,
    val item: String,
    val result: String,
    val hospital: String = "",
    val note: String = ""
)

/** 回診提醒。 */
@Entity(tableName = "appointments", indices = [Index("petId")])
data class Appointment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    /** yyyy-MM-dd HH:mm */
    val dateTime: String,
    val hospital: String = "",
    val purpose: String = "",
    val done: Boolean = false
)

/**
 * 醫囑（藥袋、處方單、衛教單的照片）。AI 只轉寫，看不懂的列進 [unclear]，
 * 飼主對照原始照片確認後（status = CONFIRMED）才變成提醒。
 */
@Entity(tableName = "vet_orders", indices = [Index("petId")])
data class VetOrder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    val photoPath: String,
    val createdAt: Long = System.currentTimeMillis(),
    val status: String = STATUS_DRAFT,
    /** AI 轉寫結果（JSON：items[{what, times[], days, who, note}]） */
    val aiJson: String = "",
    /** 看不懂、不推測的內容，一行一項 */
    val unclear: String = "",
    val confirmedAt: Long = 0
) {
    companion object {
        const val STATUS_DRAFT = "DRAFT"
        const val STATUS_CONFIRMED = "CONFIRMED"
    }
}

/** 看診問題清單：飼主看診時要問獸醫的問題。 */
@Entity(tableName = "visit_questions", indices = [Index("petId")])
data class VisitQuestion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    val text: String,
    /** REPORT 每日／每週報告、DISCUSS 和 AI 討論、ORDER 醫囑看不懂、OWNER 自己加 */
    val source: String = SOURCE_OWNER,
    val createdAt: Long = System.currentTimeMillis(),
    val done: Boolean = false
) {
    companion object {
        const val SOURCE_REPORT = "REPORT"
        const val SOURCE_DISCUSS = "DISCUSS"
        const val SOURCE_ORDER = "ORDER"
        const val SOURCE_OWNER = "OWNER"
    }
}

/** 報告的 AI 說明快取：同一天同一種報告只請 AI 說明一次，省額度。 */
@Entity(tableName = "report_cache", indices = [Index(value = ["petId", "date", "kind"], unique = true)])
data class ReportCache(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Int,
    val date: String,
    /** DAY、WEEK */
    val kind: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** 社群貼文。除了自己發的（mine = true），其他都是模擬資料。 */
@Entity(tableName = "posts")
data class Post(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val author: String,
    val petName: String,
    val text: String,
    /** 插圖編號（畫面用程式畫，不用真實照片） */
    val artSeed: Int = 0,
    val likes: Int = 0,
    val likedByMe: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** 參加的主題活動，例如「睡姿大賞」；空白代表一般貼文 */
    val topic: String = "",
    val mine: Boolean = false,
    /** 自己發的貼文若附照片，存在 App 私有資料夾 */
    val photoPath: String = ""
)

/** 點數紀錄。[key] 唯一，同一件事只給一次點數（例如 task:2026-12-24:record）。 */
@Entity(tableName = "points", indices = [Index(value = ["key"], unique = true)])
data class PointEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val date: String,
    val reason: String,
    /** 正數得到、負數兌換 */
    val points: Int
)
