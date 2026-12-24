package com.petmed.app.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.MedicationRecord
import com.petmed.app.data.model.VetOrder
import com.petmed.app.data.model.VisitQuestion
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.data.repository.FamilyStore
import com.petmed.app.data.repository.Repo
import com.petmed.app.interview.AiAssist
import com.petmed.app.interview.AiKeyStore
import com.petmed.app.interview.OrderDraft
import com.petmed.app.interview.OrderItem
import com.petmed.app.interview.OrderProtocol
import com.petmed.app.interview.PhotoStore
import com.petmed.app.notification.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 照片拍好但 AI 不能用時，讓飼主選手動輸入或示範藥袋。 */
data class OrderFallback(val photoPath: String, val reason: String)

@OptIn(ExperimentalCoroutinesApi::class)
class OrderViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val db = AppDatabase.getInstance(application)

    val orders: StateFlow<List<VetOrder>> = Repo.currentPet(application)
        .flatMapLatest { p -> if (p == null) flowOf(emptyList()) else db.orderDao().observeOrders(p.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val busy = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val fallback = MutableStateFlow<OrderFallback?>(null)
    /** 新建好的醫囑，畫面導過去後清掉 */
    val created = MutableStateFlow<Long?>(null)

    init { AiKeyStore.load(application) }

    fun aiOn(): Boolean = ConsentStore.granted(app, ConsentStore.AI) && AiAssist.available

    fun observeOrder(id: Long) = db.orderDao().observeOrder(id)

    fun newCameraFile(): File = File(photoDir(), "raw_${System.currentTimeMillis()}.jpg")

    private fun photoDir() = File(app.filesDir, "case_photos/orders").apply { mkdirs() }

    fun fromCamera(raw: File) = handle {
        val out = save(Uri.fromFile(raw))
        raw.delete()
        out
    }

    fun fromGallery(uri: Uri) = handle { save(uri) }

    private fun handle(makePhoto: () -> File?) {
        if (busy.value) return
        busy.value = true
        message.value = null
        viewModelScope.launch {
            val photo = withContext(Dispatchers.IO) { makePhoto() }
            if (photo == null) {
                message.value = "這張照片處理失敗，請換一張再試。"
            } else if (!aiOn()) {
                fallback.value = OrderFallback(photo.absolutePath, "AI 目前沒有開啟。")
            } else {
                val draft = withContext(Dispatchers.IO) {
                    val data = Base64.encodeToString(photo.readBytes(), Base64.NO_WRAP)
                    AiAssist.askWithImage(OrderProtocol.SYSTEM_PROMPT, OrderProtocol.USER_PROMPT, data)
                        ?.let { OrderProtocol.parse(it) }
                }
                if (draft == null) fallback.value = OrderFallback(photo.absolutePath, AiAssist.lastError ?: "AI 這次沒有讀出內容。")
                else insert(photo.absolutePath, draft)
            }
            busy.value = false
        }
    }

    /** 依 EXIF 轉正、長邊縮到 1600、JPEG 85。重新編碼後不含拍攝位置。 */
    private fun save(uri: Uri): File? = try {
        val resolver = app.contentResolver
        val orientation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val opts = BitmapFactory.Options().apply { inSampleSize = PhotoStore.sampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE) }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }?.let { src ->
            val (w, h) = PhotoStore.fitWithin(src.width, src.height, MAX_EDGE)
            val scaled = Bitmap.createScaledBitmap(src, w, h, true)
            val m = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            }
            val upright = Bitmap.createBitmap(scaled, 0, 0, w, h, m, true)
            val out = File(photoDir(), "order_${System.currentTimeMillis()}.jpg")
            out.outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            out
        }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    fun useManual(f: OrderFallback) {
        fallback.value = null
        viewModelScope.launch { insert(f.photoPath, OrderDraft(listOf(OrderItem()), emptyList())) }
    }

    /** 示範藥袋沒有照片，剛拍的照片不留。 */
    fun useDemo(f: OrderFallback? = null) {
        fallback.value = null
        f?.let { PhotoStore.deleteFile(it.photoPath) }
        viewModelScope.launch { insert("", OrderProtocol.DEMO) }
    }

    fun cancelFallback() {
        fallback.value?.let { PhotoStore.deleteFile(it.photoPath) }
        fallback.value = null
    }

    private suspend fun insert(photoPath: String, draft: OrderDraft) {
        val pet = Repo.currentPetOnce(app)
        if (pet == null) {
            message.value = "請先到「寵物檔案與家人」新增寵物。"
            return
        }
        created.value = db.orderDao().upsertOrder(
            VetOrder(
                petId = pet.id, photoPath = photoPath, aiJson = OrderProtocol.toJson(draft.items),
                unclear = draft.unclear.joinToString("\n")
            )
        )
        Repo.changed(app)
    }

    /** 編輯中的照顧表隨時存回草稿。 */
    fun saveDraft(id: Long, items: List<OrderItem>) {
        viewModelScope.launch {
            val order = db.orderDao().getOrder(id) ?: return@launch
            if (order.status != VetOrder.STATUS_DRAFT) return@launch
            db.orderDao().upsertOrder(order.copy(aiJson = OrderProtocol.toJson(items)))
            Repo.changed(app)
        }
    }

    fun members(): List<String> = FamilyStore.members(app).ifEmpty { listOf(FamilyStore.myName(app)) }

    fun questions(petId: Int) = db.reportDao().observeQuestions(petId)

    fun addQuestion(petId: Int, text: String) {
        viewModelScope.launch {
            if (db.reportDao().allQuestions(petId).any { it.text == text }) return@launch
            db.reportDao().upsertQuestion(VisitQuestion(petId = petId, text = text, source = VisitQuestion.SOURCE_ORDER))
            Repo.changed(app)
        }
    }

    /** 每個時間建立一筆每天重複的提醒，醫囑改為已啟用。 */
    fun activate(id: Long, items: List<OrderItem>) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            val order = db.orderDao().getOrder(id)
            if (order != null && order.status == VetOrder.STATUS_DRAFT) {
                val notify = ConsentStore.granted(app, ConsentStore.NOTIFY)
                items.filter { it.what.isNotBlank() }.forEach { item ->
                    item.times.forEach { time ->
                        val record = MedicationRecord(
                            medicationName = if (item.times.size > 1) "${item.what.trim()}（$time）" else item.what.trim(),
                            isRepeat = true, repeatDays = "1,2,3,4,5,6,7", repeatTime = time,
                            kind = MedicationRecord.KIND_MED, orderId = id, petId = order.petId, assignee = item.who,
                            notes = "醫囑轉來" + if (item.days.isBlank()) "" else "，天數：${item.days}"
                        )
                        val newId = db.medicationRecordDao().insert(record).toInt()
                        if (notify) AlarmScheduler.scheduleRepeat(app, record.copy(id = newId))
                    }
                }
                db.orderDao().upsertOrder(
                    order.copy(aiJson = OrderProtocol.toJson(items), status = VetOrder.STATUS_CONFIRMED, confirmedAt = System.currentTimeMillis())
                )
                Repo.changed(app)
            }
            busy.value = false
        }
    }

    private companion object {
        const val MAX_EDGE = 1600
    }
}
