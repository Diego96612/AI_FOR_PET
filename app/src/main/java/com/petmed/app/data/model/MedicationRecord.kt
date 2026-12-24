package com.petmed.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 提醒（用藥、餵食）。拍醫囑轉成的照顧表，確認後也會變成這裡的提醒。
 */
@Entity(tableName = "medication_records")
data class MedicationRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val medicationName: String,
    val dateTime: String = "",
    val isCompleted: Boolean = false,
    val notes: String = "",
    val isRepeat: Boolean = false,
    val repeatDays: String = "",      // "2,4,6" = 週一,週三,週五 (Calendar.DAY_OF_WEEK)
    val repeatTime: String = "",      // "18:00"
    val isRepeatActive: Boolean = true,
    val petId: Int = 0,
    /** MED 用藥、FEED 餵食 */
    val kind: String = KIND_MED,
    /** 由哪一張醫囑轉來（0 代表手動新增） */
    val orderId: Long = 0,
    /** 負責的家人（空白代表誰都可以） */
    val assignee: String = ""
) {
    companion object {
        const val KIND_MED = "MED"
        const val KIND_FEED = "FEED"
    }
}
