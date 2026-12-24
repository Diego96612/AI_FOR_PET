package com.petmed.app.sync

import android.content.Context
import com.google.gson.GsonBuilder
import com.petmed.app.care.Day
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.Appointment
import com.petmed.app.data.model.CareCheck
import com.petmed.app.data.model.CareLog
import com.petmed.app.data.model.Checkup
import com.petmed.app.data.model.Expense
import com.petmed.app.data.model.MedicationRecord
import com.petmed.app.data.model.Pet
import com.petmed.app.data.model.Post
import com.petmed.app.data.model.VetOrder
import com.petmed.app.data.model.VisitQuestion
import com.petmed.app.data.repository.DemoStore
import com.petmed.app.data.repository.FamilyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 手機 ⇄ Google 雲端硬碟。資料夾結構：
 * ```
 * AI照顧日記/                （示範資料寫到「AI照顧日記（示範）」）
 *   共用資料.json             寵物檔案、提醒、回診、問題清單、醫囑、自己的貼文
 *   2026-12-24/
 *     紀錄.json               18 項紀錄、支出、體檢
 *     打勾_周子謙.json         每位家人自己的打勾（分開存，同時寫也不會蓋掉）
 *     照片/                   醫囑等照片
 * ```
 * 寵物在雲端用 uid 對應，因為每支手機的資料庫 id 不同。
 */
object DriveSync {

    const val ROOT = "AI照顧日記"
    const val ROOT_DEMO = "AI照顧日記（示範）"
    private const val SHARED_FILE = "共用資料.json"
    private const val DAY_FILE = "紀錄.json"
    private const val PHOTO_DIR = "照片"
    /** 每次同步處理最近幾天 */
    private const val DAYS = 14

    private val gson = GsonBuilder().create()
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pending: Job? = null

    private val _status = MutableStateFlow("還沒同步")
    /** 給設定頁顯示的同步狀態 */
    val status: StateFlow<String> = _status

    fun rootName(c: Context) = if (DemoStore.isDemo(c)) ROOT_DEMO else ROOT

    /** 資料改動後呼叫：3 秒內的多次改動合併成一次同步。沒登入時什麼都不做。 */
    fun schedule(c: Context) {
        val app = c.applicationContext
        pending?.cancel()
        pending = scope.launch { delay(3000); syncNow(app) }
    }

    /** 立刻同步（先下載合併，再上傳）。回傳給使用者看的結果。 */
    suspend fun syncNow(c: Context): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            val token = DriveAuth.silentToken(c)
            if (token == null) {
                return@withLock "還沒登入 Google，資料只存在這支手機。".also { _status.value = it }
            }
            try {
                val drive = DriveClient(token)
                val (name, email) = drive.aboutUser()
                if (name.isNotBlank()) FamilyStore.setMe(c, name, email)
                val root = ensureRoot(c, drive)
                pull(c, drive, root)
                push(c, drive, root)
                FamilyStore.setLastSyncAt(c, System.currentTimeMillis())
                "已同步到雲端硬碟「${rootName(c)}」".also { _status.value = it }
            } catch (e: Exception) {
                "同步失敗：${e.message ?: e.javaClass.simpleName}".also { _status.value = it }
            }
        }
    }

    /** 擁有者：找或建立自己的資料夾。家人：用分享過來的資料夾。 */
    private fun ensureRoot(c: Context, d: DriveClient): String {
        val key = "root_" + rootName(c)
        val prefs = c.getSharedPreferences("drive_sync", Context.MODE_PRIVATE)
        prefs.getString(key, null)?.let { id -> if (runCatching { d.get(id) }.isSuccess) return id }
        val id = d.findChild(null, rootName(c), folder = true)?.id
            ?: runCatching { d.findSharedFolder(rootName(c))?.id }.getOrNull()
            ?: d.createFolder(rootName(c), null)
        prefs.edit().putString(key, id).apply()
        if (!DemoStore.isDemo(c)) FamilyStore.setRootFolderId(c, id)
        return id
    }

    /** 分享資料夾給家人（擁有者在設定頁輸入信箱）。 */
    suspend fun shareWith(c: Context, email: String): String = withContext(Dispatchers.IO) {
        val token = DriveAuth.silentToken(c) ?: return@withContext "請先登入 Google。"
        try {
            val d = DriveClient(token)
            val root = ensureRoot(c, d)
            d.shareWith(root, email)
            FamilyStore.setSharedWith(c, (FamilyStore.sharedWith(c) + email).distinct())
            "已分享給 $email，對方會收到 Google 的通知信。"
        } catch (e: Exception) {
            "分享失敗：${e.message}"
        }
    }

    // ───────────────────────── 上傳 ─────────────────────────

    private suspend fun push(c: Context, d: DriveClient, root: String) {
        val db = AppDatabase.getInstance(c)
        val pets = db.petDao().getAllOnce()
        val uidOf = pets.associate { it.id to it.uid }
        fun uid(id: Int) = uidOf[id] ?: ""

        val shared = SharedBundle(
            pets = pets.map { PetDto.of(it) },
            reminders = db.medicationRecordDao().getAllOnce().map { ReminderDto.of(it, uid(it.petId)) },
            appointments = db.recordDao().allAppointments().map { ApptDto.of(it, uid(it.petId)) },
            questions = pets.flatMap { p -> db.reportDao().allQuestions(p.id) }.map { QuestionDto.of(it, uid(it.petId)) },
            orders = db.orderDao().allOrders().map { OrderDto.of(it, uid(it.petId)) },
            posts = db.socialDao().myPosts().map { PostDto.of(it) },
        )
        d.putFile(root, SHARED_FILE, "application/json", gson.toJson(shared).toByteArray())

        val me = FamilyStore.myName(c)
        for (i in 0 until DAYS) {
            val date = Day.ago(i)
            val logs = db.recordDao().logsOn(date)
            val checks = db.recordDao().checksOn(date).filter { it.doneBy == me }
            val expenses = db.recordDao().expensesOn(date)
            val checkups = db.recordDao().checkupsOn(date)
            val orders = db.orderDao().allOrders().filter { Day.of(it.createdAt) == date && it.photoPath.isNotBlank() }
            if (logs.isEmpty() && checks.isEmpty() && expenses.isEmpty() && checkups.isEmpty() && orders.isEmpty()) continue
            val folder = d.ensureFolder(date, root)
            if (logs.isNotEmpty() || expenses.isNotEmpty() || checkups.isNotEmpty()) {
                val day = DayBundle(date,
                    logs.map { LogDto.of(it, uid(it.petId)) },
                    expenses.map { ExpenseDto.of(it, uid(it.petId)) },
                    checkups.map { CheckupDto.of(it, uid(it.petId)) })
                d.putFile(folder, DAY_FILE, "application/json", gson.toJson(day).toByteArray())
            }
            if (checks.isNotEmpty()) {
                d.putFile(folder, "打勾_$me.json", "application/json",
                    gson.toJson(CheckBundle(checks.map { CheckDto.of(it, uid(it.petId)) })).toByteArray())
            }
            uploadPhotos(c, d, folder, orders.map { File(it.photoPath) })
        }
    }

    private fun uploadPhotos(c: Context, d: DriveClient, dayFolder: String, files: List<File>) {
        if (files.isEmpty()) return
        val prefs = c.getSharedPreferences("drive_sync", Context.MODE_PRIVATE)
        val done = prefs.getStringSet("photos", emptySet())!!.toMutableSet()
        val todo = files.filter { it.exists() && it.absolutePath !in done }
        if (todo.isEmpty()) return
        val dir = d.ensureFolder(PHOTO_DIR, dayFolder)
        todo.forEach { f ->
            d.putFile(dir, f.name, "image/jpeg", f.readBytes())
            done += f.absolutePath
        }
        prefs.edit().putStringSet("photos", done).apply()
    }

    // ───────────────────────── 下載合併 ─────────────────────────

    private suspend fun pull(c: Context, d: DriveClient, root: String) {
        val db = AppDatabase.getInstance(c)
        val children = d.children(root)

        children.firstOrNull { it.name == SHARED_FILE }?.let { f ->
            val b = gson.fromJson(String(d.download(f.id)), SharedBundle::class.java) ?: return@let
            mergeShared(c, b)
        }
        val members = mutableSetOf<String>()
        val recent = (0 until DAYS).map { Day.ago(it) }.toSet()
        children.filter { it.mimeType == DriveClient.FOLDER && it.name in recent }.forEach { dayFolder ->
            d.children(dayFolder.id).forEach { f ->
                when {
                    f.name == DAY_FILE -> gson.fromJson(String(d.download(f.id)), DayBundle::class.java)?.let { mergeDay(c, it) }
                    f.name.startsWith("打勾_") && f.name.endsWith(".json") -> {
                        members += f.name.removePrefix("打勾_").removeSuffix(".json")
                        gson.fromJson(String(d.download(f.id)), CheckBundle::class.java)?.let { b ->
                            val idOf = db.petDao().getAllOnce().associate { it.uid to it.id }
                            b.checks.orEmpty().forEach { dto -> idOf[dto.petUid]?.let { db.recordDao().upsertCheck(dto.toEntity(it)) } }
                        }
                    }
                }
            }
        }
        if (members.isNotEmpty()) FamilyStore.setMembers(c, FamilyStore.members(c) + members + FamilyStore.myName(c))
    }

    private suspend fun mergeShared(c: Context, b: SharedBundle) {
        val db = AppDatabase.getInstance(c)
        val local = db.petDao().getAllOnce()
        b.pets.orEmpty().forEach { dto -> if (local.none { it.uid == dto.uid }) db.petDao().insert(dto.toEntity()) }
        val idOf = db.petDao().getAllOnce().associate { it.uid to it.id }

        val reminders = db.medicationRecordDao().getAllOnce()
        b.reminders.orEmpty().forEach { r ->
            val pid = idOf[r.petUid] ?: return@forEach
            if (reminders.none { it.petId == pid && it.medicationName == r.name && it.repeatTime == r.repeatTime && it.repeatDays == r.repeatDays })
                db.medicationRecordDao().insert(r.toEntity(pid))
        }
        val appts = db.recordDao().allAppointments()
        b.appointments.orEmpty().forEach { a ->
            val pid = idOf[a.petUid] ?: return@forEach
            if (appts.none { it.petId == pid && it.dateTime == a.dateTime && it.purpose == a.purpose })
                db.recordDao().upsertAppointment(a.toEntity(pid))
        }
        b.questions.orEmpty().forEach { q ->
            val pid = idOf[q.petUid] ?: return@forEach
            if (db.reportDao().allQuestions(pid).none { it.text == q.text }) db.reportDao().upsertQuestion(q.toEntity(pid))
        }
        val orders = db.orderDao().allOrders()
        b.orders.orEmpty().forEach { o ->
            val pid = idOf[o.petUid] ?: return@forEach
            if (orders.none { it.petId == pid && it.createdAt == o.createdAt }) db.orderDao().upsertOrder(o.toEntity(pid))
        }
        val me = FamilyStore.myName(c)
        val mine = db.socialDao().myPosts()
        b.posts.orEmpty().filter { it.author != me }.forEach { p ->
            if (mine.none { it.createdAt == p.createdAt && it.author == p.author }) db.socialDao().upsertPost(p.toEntity())
        }
    }

    private suspend fun mergeDay(c: Context, b: DayBundle) {
        val db = AppDatabase.getInstance(c)
        val idOf = db.petDao().getAllOnce().associate { it.uid to it.id }
        b.logs.orEmpty().forEach { dto ->
            val pid = idOf[dto.petUid] ?: return@forEach
            val cur = db.recordDao().getLog(pid, b.date)
            if (cur == null || cur.updatedAt < dto.updatedAt) db.recordDao().upsertLog(dto.toEntity(pid, b.date, cur?.id ?: 0))
        }
        val exp = db.recordDao().expensesOn(b.date)
        b.expenses.orEmpty().forEach { e ->
            val pid = idOf[e.petUid] ?: return@forEach
            if (exp.none { it.petId == pid && it.category == e.category && it.amount == e.amount && it.note == e.note })
                db.recordDao().upsertExpense(e.toEntity(pid, b.date))
        }
        val chk = db.recordDao().checkupsOn(b.date)
        b.checkups.orEmpty().forEach { e ->
            val pid = idOf[e.petUid] ?: return@forEach
            if (chk.none { it.petId == pid && it.item == e.item && it.result == e.result })
                db.recordDao().upsertCheckup(e.toEntity(pid, b.date))
        }
    }

    // ───────────────────────── 雲端的 JSON 格式 ─────────────────────────

    data class SharedBundle(
        val pets: List<PetDto>? = null, val reminders: List<ReminderDto>? = null, val appointments: List<ApptDto>? = null,
        val questions: List<QuestionDto>? = null, val orders: List<OrderDto>? = null, val posts: List<PostDto>? = null,
    )
    data class DayBundle(val date: String, val logs: List<LogDto>? = null, val expenses: List<ExpenseDto>? = null, val checkups: List<CheckupDto>? = null)
    data class CheckBundle(val checks: List<CheckDto>? = null)

    data class PetDto(val uid: String, val name: String, val species: String, val breed: String, val birthDate: String,
                      val weight: String, val notes: String, val indoor: Boolean, val sex: String) {
        fun toEntity() = Pet(name = name, species = species, breed = breed, birthDate = birthDate, weight = weight,
            notes = notes, indoor = indoor, sex = sex, uid = uid)
        companion object { fun of(p: Pet) = PetDto(p.uid, p.name, p.species, p.breed, p.birthDate, p.weight, p.notes, p.indoor, p.sex) }
    }
    data class ReminderDto(val petUid: String, val name: String, val notes: String, val isRepeat: Boolean, val repeatDays: String,
                           val repeatTime: String, val dateTime: String, val kind: String, val assignee: String) {
        fun toEntity(pid: Int) = MedicationRecord(medicationName = name, notes = notes, isRepeat = isRepeat, repeatDays = repeatDays,
            repeatTime = repeatTime, dateTime = dateTime, kind = kind, assignee = assignee, petId = pid)
        companion object { fun of(r: MedicationRecord, u: String) = ReminderDto(u, r.medicationName, r.notes, r.isRepeat, r.repeatDays, r.repeatTime, r.dateTime, r.kind, r.assignee) }
    }
    data class ApptDto(val petUid: String, val dateTime: String, val hospital: String, val purpose: String, val done: Boolean) {
        fun toEntity(pid: Int) = Appointment(petId = pid, dateTime = dateTime, hospital = hospital, purpose = purpose, done = done)
        companion object { fun of(a: Appointment, u: String) = ApptDto(u, a.dateTime, a.hospital, a.purpose, a.done) }
    }
    data class QuestionDto(val petUid: String, val text: String, val source: String, val createdAt: Long, val done: Boolean) {
        fun toEntity(pid: Int) = VisitQuestion(petId = pid, text = text, source = source, createdAt = createdAt, done = done)
        companion object { fun of(q: VisitQuestion, u: String) = QuestionDto(u, q.text, q.source, q.createdAt, q.done) }
    }
    data class OrderDto(val petUid: String, val createdAt: Long, val status: String, val aiJson: String, val unclear: String, val confirmedAt: Long) {
        fun toEntity(pid: Int) = VetOrder(petId = pid, photoPath = "", createdAt = createdAt, status = status, aiJson = aiJson, unclear = unclear, confirmedAt = confirmedAt)
        companion object { fun of(o: VetOrder, u: String) = OrderDto(u, o.createdAt, o.status, o.aiJson, o.unclear, o.confirmedAt) }
    }
    data class PostDto(val author: String, val petName: String, val text: String, val artSeed: Int, val createdAt: Long, val topic: String) {
        fun toEntity() = Post(author = author, petName = petName, text = text, artSeed = artSeed, createdAt = createdAt, topic = topic, mine = false)
        companion object { fun of(p: Post) = PostDto(p.author, p.petName, p.text, p.artSeed, p.createdAt, p.topic) }
    }
    data class LogDto(val petUid: String, val itemsJson: String, val note: String, val updatedBy: String, val updatedAt: Long) {
        fun toEntity(pid: Int, date: String, id: Long) = CareLog(id = id, petId = pid, date = date, itemsJson = itemsJson, note = note, updatedBy = updatedBy, updatedAt = updatedAt)
        companion object { fun of(l: CareLog, u: String) = LogDto(u, l.itemsJson, l.note, l.updatedBy, l.updatedAt) }
    }
    data class ExpenseDto(val petUid: String, val category: String, val amount: Int, val note: String) {
        fun toEntity(pid: Int, date: String) = Expense(petId = pid, date = date, category = category, amount = amount, note = note)
        companion object { fun of(e: Expense, u: String) = ExpenseDto(u, e.category, e.amount, e.note) }
    }
    data class CheckupDto(val petUid: String, val item: String, val result: String, val hospital: String, val note: String) {
        fun toEntity(pid: Int, date: String) = Checkup(petId = pid, date = date, item = item, result = result, hospital = hospital, note = note)
        companion object { fun of(e: Checkup, u: String) = CheckupDto(u, e.item, e.result, e.hospital, e.note) }
    }
    data class CheckDto(val petUid: String, val date: String, val taskKey: String, val label: String, val doneBy: String, val doneAt: Long) {
        fun toEntity(pid: Int) = CareCheck(petId = pid, date = date, taskKey = taskKey, label = label, doneBy = doneBy, doneAt = doneAt)
        companion object { fun of(k: CareCheck, u: String) = CheckDto(u, k.date, k.taskKey, k.label, k.doneBy, k.doneAt) }
    }
}
