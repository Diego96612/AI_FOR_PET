package com.petmed.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.petmed.app.data.model.Appointment
import com.petmed.app.data.model.CareCheck
import com.petmed.app.data.model.CareLog
import com.petmed.app.data.model.Checkup
import com.petmed.app.data.model.Expense
import com.petmed.app.data.model.PointEntry
import com.petmed.app.data.model.Post
import com.petmed.app.data.model.ReportCache
import com.petmed.app.data.model.VetOrder
import com.petmed.app.data.model.VisitQuestion
import kotlinx.coroutines.flow.Flow

/** 紀錄分頁：長期紀錄、打勾、支出、體檢、回診。 */
@Dao
interface RecordDao {
    @Query("SELECT * FROM care_logs WHERE petId = :petId AND date = :date LIMIT 1")
    fun observeLog(petId: Int, date: String): Flow<CareLog?>

    @Query("SELECT * FROM care_logs WHERE petId = :petId AND date = :date LIMIT 1")
    suspend fun getLog(petId: Int, date: String): CareLog?

    /** from、to 都含，格式 yyyy-MM-dd */
    @Query("SELECT * FROM care_logs WHERE petId = :petId AND date BETWEEN :from AND :to ORDER BY date ASC")
    fun observeLogs(petId: Int, from: String, to: String): Flow<List<CareLog>>

    @Query("SELECT * FROM care_logs WHERE petId = :petId AND date BETWEEN :from AND :to ORDER BY date ASC")
    suspend fun getLogs(petId: Int, from: String, to: String): List<CareLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: CareLog): Long

    @Query("SELECT * FROM care_checks WHERE petId = :petId AND date = :date ORDER BY doneAt ASC")
    fun observeChecks(petId: Int, date: String): Flow<List<CareCheck>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheck(check: CareCheck): Long

    @Query("DELETE FROM care_checks WHERE petId = :petId AND date = :date AND taskKey = :taskKey")
    suspend fun deleteCheck(petId: Int, date: String, taskKey: String)

    @Query("SELECT * FROM expenses WHERE petId = :petId ORDER BY date DESC, id DESC")
    fun observeExpenses(petId: Int): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(e: Expense): Long

    @Delete
    suspend fun deleteExpense(e: Expense)

    @Query("SELECT * FROM checkups WHERE petId = :petId ORDER BY date DESC, id DESC")
    fun observeCheckups(petId: Int): Flow<List<Checkup>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckup(c: Checkup): Long

    @Delete
    suspend fun deleteCheckup(c: Checkup)

    @Query("SELECT * FROM appointments WHERE petId = :petId ORDER BY dateTime ASC")
    fun observeAppointments(petId: Int): Flow<List<Appointment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppointment(a: Appointment): Long

    @Delete
    suspend fun deleteAppointment(a: Appointment)

    // ── 雲端同步用：取某一天的全部資料 ──
    @Query("SELECT * FROM care_logs WHERE date = :date")
    suspend fun logsOn(date: String): List<CareLog>

    @Query("SELECT * FROM care_checks WHERE date = :date")
    suspend fun checksOn(date: String): List<CareCheck>

    @Query("SELECT * FROM expenses WHERE date = :date")
    suspend fun expensesOn(date: String): List<Expense>

    @Query("SELECT * FROM checkups WHERE date = :date")
    suspend fun checkupsOn(date: String): List<Checkup>

    @Query("SELECT * FROM appointments")
    suspend fun allAppointments(): List<Appointment>
}

/** 報告分頁：看診問題清單、報告說明快取。 */
@Dao
interface ReportDao {
    @Query("SELECT * FROM visit_questions WHERE petId = :petId ORDER BY done ASC, createdAt DESC")
    fun observeQuestions(petId: Int): Flow<List<VisitQuestion>>

    @Query("SELECT * FROM visit_questions WHERE petId = :petId")
    suspend fun allQuestions(petId: Int): List<VisitQuestion>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(q: VisitQuestion): Long

    @Update
    suspend fun updateQuestion(q: VisitQuestion)

    @Delete
    suspend fun deleteQuestion(q: VisitQuestion)

    @Query("SELECT * FROM report_cache WHERE petId = :petId AND date = :date AND kind = :kind LIMIT 1")
    suspend fun getReport(petId: Int, date: String, kind: String): ReportCache?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(r: ReportCache): Long
}

/** 拍醫囑轉照顧表。 */
@Dao
interface OrderDao {
    @Query("SELECT * FROM vet_orders WHERE petId = :petId ORDER BY createdAt DESC")
    fun observeOrders(petId: Int): Flow<List<VetOrder>>

    @Query("SELECT * FROM vet_orders WHERE id = :id")
    fun observeOrder(id: Long): Flow<VetOrder?>

    @Query("SELECT * FROM vet_orders WHERE id = :id")
    suspend fun getOrder(id: Long): VetOrder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(o: VetOrder): Long

    @Delete
    suspend fun deleteOrder(o: VetOrder)

    @Query("SELECT * FROM vet_orders")
    suspend fun allOrders(): List<VetOrder>
}

/** 社群與遊戲：貼文、點數。 */
@Dao
interface SocialDao {
    @Query("SELECT * FROM posts ORDER BY createdAt DESC")
    fun observePosts(): Flow<List<Post>>

    @Query("SELECT * FROM posts WHERE topic = :topic ORDER BY likes DESC")
    fun observeRanking(topic: String): Flow<List<Post>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPost(p: Post): Long

    @Update
    suspend fun updatePost(p: Post)

    @Query("SELECT * FROM posts WHERE mine = 1")
    suspend fun myPosts(): List<Post>

    @Query("SELECT COALESCE(SUM(points), 0) FROM points")
    fun observeBalance(): Flow<Int>

    @Query("SELECT * FROM points ORDER BY id DESC")
    fun observePoints(): Flow<List<PointEntry>>

    @Query("SELECT * FROM points WHERE date = :date")
    fun observePointsOn(date: String): Flow<List<PointEntry>>

    /** key 重複就忽略：同一件事只給一次點數。回傳 -1 代表已經給過。 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addPoints(p: PointEntry): Long

    @Query("SELECT * FROM points")
    suspend fun allPoints(): List<PointEntry>
}
