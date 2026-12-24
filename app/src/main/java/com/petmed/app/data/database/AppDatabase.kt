package com.petmed.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.petmed.app.data.dao.CaseDao
import com.petmed.app.data.dao.MedicationRecordDao
import com.petmed.app.data.dao.OrderDao
import com.petmed.app.data.dao.PetDao
import com.petmed.app.data.dao.RecordDao
import com.petmed.app.data.dao.ReportDao
import com.petmed.app.data.dao.SocialDao
import com.petmed.app.data.dao.VaccineDao
import com.petmed.app.data.model.Appointment
import com.petmed.app.data.model.CareCheck
import com.petmed.app.data.model.CareLog
import com.petmed.app.data.model.CaseEvent
import com.petmed.app.data.model.CaseField
import com.petmed.app.data.model.CasePhoto
import com.petmed.app.data.model.Checkup
import com.petmed.app.data.model.DailyLog
import com.petmed.app.data.model.Expense
import com.petmed.app.data.model.HealthCase
import com.petmed.app.data.model.MedicationRecord
import com.petmed.app.data.model.Pet
import com.petmed.app.data.model.PointEntry
import com.petmed.app.data.model.Post
import com.petmed.app.data.model.ReportCache
import com.petmed.app.data.model.VaccineRecord
import com.petmed.app.data.model.VetOrder
import com.petmed.app.data.model.VisitQuestion

/**
 * 版本 8（AI照顧日記）：新增長期紀錄、打勾、支出、體檢、回診、醫囑、問題清單、報告、社群、點數。
 * 原型階段資料都會同步到飼主的雲端硬碟，所以升級時直接重建資料表（fallbackToDestructiveMigration）。
 */
@Database(
    entities = [
        MedicationRecord::class, Pet::class,
        HealthCase::class, CaseField::class, CaseEvent::class, DailyLog::class, CasePhoto::class,
        VaccineRecord::class,
        CareLog::class, CareCheck::class, Expense::class, Checkup::class, Appointment::class,
        VetOrder::class, VisitQuestion::class, ReportCache::class, Post::class, PointEntry::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun medicationRecordDao(): MedicationRecordDao
    abstract fun petDao(): PetDao
    abstract fun caseDao(): CaseDao
    abstract fun vaccineDao(): VaccineDao
    abstract fun recordDao(): RecordDao
    abstract fun reportDao(): ReportDao
    abstract fun orderDao(): OrderDao
    abstract fun socialDao(): SocialDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "petmed.db")
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
