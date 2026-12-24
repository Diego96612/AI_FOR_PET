package com.petmed.app.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.petmed.app.care.Day
import com.petmed.app.care.Knowledge
import com.petmed.app.care.TrendCalc
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.CareLog
import com.petmed.app.data.model.Pet
import com.petmed.app.data.model.ReportCache
import com.petmed.app.data.model.VisitQuestion
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.data.repository.Repo
import com.petmed.app.interview.AiAssist
import com.petmed.app.interview.RedFlag
import com.petmed.app.interview.RedFlagDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 報告畫面要用的資料。 */
data class ReportData(
    val pet: Pet,
    /** 這 7 天的日期（舊到新，最後一個是今天） */
    val dates: List<String>,
    val current: List<CareLog>,
    val previous: List<CareLog>,
    val trend: TrendCalc.Result,
    val todayLog: CareLog?,
    val todayLines: List<String>,
)

sealed class DiscussMsg {
    data class User(val text: String) : DiscussMsg()
    data class Ai(val text: String, val question: String?) : DiscussMsg()
    data class Flag(val flag: RedFlag) : DiscussMsg()
    data class Info(val text: String) : DiscussMsg()
}

/** 報告、看診問題清單、和 AI 討論共用。 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModel(app: Application) : AndroidViewModel(app) {

    private val context = app.applicationContext
    private val db = AppDatabase.getInstance(app)

    private val pet = Repo.currentPet(context)

    val data: StateFlow<ReportData?> = pet.flatMapLatest { p ->
        if (p == null) flowOf(null) else {
            val today = Day.today()
            db.recordDao().observeLogs(p.id, Day.ago(13, today), today).map { logs -> build(p, today, logs) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val questions: StateFlow<List<VisitQuestion>> = pet.flatMapLatest { p ->
        if (p == null) flowOf(emptyList()) else db.reportDao().observeQuestions(p.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val petName: StateFlow<String> = pet.map { it?.name ?: "" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private fun build(p: Pet, today: String, logs: List<CareLog>): ReportData {
        val dates = (6 downTo 0).map { Day.ago(it, today) }
        val current = logs.filter { it.date >= dates.first() }
        val previous = logs.filter { it.date < dates.first() }
        val todayLog = logs.firstOrNull { it.date == today }
        val before = logs.filter { it.date >= Day.ago(7, today) && it.date < today }
        return ReportData(
            pet = p, dates = dates, current = current, previous = previous,
            trend = TrendCalc.week(current, previous),
            todayLog = todayLog,
            todayLines = todayLog?.let { TrendCalc.day(it, before) } ?: emptyList(),
        )
    }

    fun aiReady(): Boolean = ConsentStore.granted(context, ConsentStore.AI) && AiAssist.available

    // ── 週報的 AI 說明 ──

    /** AI 改寫的兩句話；null 就用程式產生的句子。 */
    var aiSummary by mutableStateOf<Pair<String, String>?>(null)
        private set
    private var asking = ""

    /** 同一隻寵物一天只問一次；快取裡記著原句，資料改過就改用新的原句。 */
    fun explain(d: ReportData) {
        val source = d.trend.sentence
        val today = Day.today()
        val tag = "${d.pet.id}:$today"
        viewModelScope.launch {
            val cached = db.reportDao().getReport(d.pet.id, today, "WEEK")
            if (cached != null) {
                val parts = cached.text.split(SPLIT)
                aiSummary = if (parts.size == 2 && parts[0] == source) source to parts[1] else null
                return@launch
            }
            if (d.trend.changes.isEmpty() || !aiReady() || asking == tag) return@launch
            asking = tag
            val facts = source + "\n" + d.trend.changes.joinToString("\n") { it.question.substringBefore("，看診") }
            val reply = withContext(Dispatchers.IO) {
                AiAssist.ask(
                    "你把寵物照顧紀錄的比較結果改寫成兩句白話的繁體中文（台灣用語）。只能重述提供的內容和數字，" +
                        "不說原因、不推測、不提病名、不給建議與處置。第二句請飼主看診時詢問獸醫。不用驚嘆號，只輸出兩句話。",
                    facts,
                )
            }?.trim()
            if (reply == null) return@launch
            val ok = reply.isNotEmpty() && reply.length <= 120 && AiAssist.isSafe(reply) &&
                TrendCalc.numbersFrom(reply, facts) && listOf("因為", "可能", "！", "!").none { reply.contains(it) }
            android.util.Log.i("ReportAI", "ok=$ok reply=$reply")
            val text = if (ok) reply else withVet(source)
            db.reportDao().upsertReport(ReportCache(petId = d.pet.id, date = today, kind = "WEEK", text = source + SPLIT + text))
            aiSummary = source to text
        }
    }

    // ── 看診問題清單 ──

    private suspend fun insertIfNew(petId: Int, text: String, source: String) {
        if (db.reportDao().allQuestions(petId).none { it.text == text }) {
            db.reportDao().upsertQuestion(VisitQuestion(petId = petId, text = text, source = source))
            Repo.changed(context)
        }
    }

    fun addQuestion(text: String, source: String = VisitQuestion.SOURCE_OWNER) {
        val t = text.trim()
        if (t.isEmpty()) return
        viewModelScope.launch { Repo.currentPetOnce(context)?.let { insertIfNew(it.id, t, source) } }
    }

    /** 依大變化產生問題，寫完才換頁。 */
    fun addFromReport(d: ReportData, then: () -> Unit) {
        viewModelScope.launch {
            d.trend.changes.forEach { insertIfNew(d.pet.id, it.question, VisitQuestion.SOURCE_REPORT) }
            then()
        }
    }

    fun toggle(q: VisitQuestion) = viewModelScope.launch {
        db.reportDao().updateQuestion(q.copy(done = !q.done)); Repo.changed(context)
    }

    fun delete(q: VisitQuestion) = viewModelScope.launch {
        db.reportDao().deleteQuestion(q); Repo.changed(context)
    }

    // ── 和 AI 討論 ──

    val messages = mutableStateListOf<DiscussMsg>()
    var thinking by mutableStateOf(false)
        private set

    fun send(input: String) {
        val text = input.trim()
        if (text.isEmpty() || thinking) return
        messages += DiscussMsg.User(text)
        RedFlagDetector.detect(text).forEach { messages += DiscussMsg.Flag(it) }
        if (!aiReady()) {
            messages += DiscussMsg.Info("AI 目前不能使用。請到「雲端硬碟與 AI 設定」貼上金鑰。")
            return
        }
        thinking = true
        viewModelScope.launch {
            val p = Repo.currentPetOnce(context)
            val species = p?.let {
                when {
                    Repo.isCat(it) -> "貓"
                    it.species.contains("狗") || it.species.contains("犬") -> "狗"
                    else -> null
                }
            }
            val history = messages.dropLast(1).mapNotNull {
                when (it) {
                    is DiscussMsg.User -> "飼主：${it.text}"
                    is DiscussMsg.Ai -> "助理：${it.text}"
                    else -> null
                }
            }.takeLast(6).joinToString("\n")
            val week = data.value?.trend?.sentence ?: ""
            val reply = withContext(Dispatchers.IO) {
                val chunks = Knowledge.search(context, text, species, 3)
                AiAssist.ask(
                    "你是寵物照顧紀錄的討論助理，用繁體中文（台灣用語）簡短回答。規則：只能依「資料」段落提供資訊，" +
                        "資料沒有的就說目前資料沒有提到；不說任何病名、不推測原因、不給劑量、不推薦藥物、不教怎麼處理；" +
                        "飼主問怎麼辦時一律請他諮詢獸醫。不用驚嘆號，不用標記語法。" +
                        "最後一行固定寫「$ASK」加上一題飼主可以問獸醫的問題。",
                    "寵物種類：${species ?: "未填"}\n本週紀錄：$week\n資料：\n" +
                        chunks.joinToString("\n---\n") { it.text }.ifEmpty { "（沒有相關段落）" } +
                        "\n先前對話：\n$history\n飼主這次問：$text",
                )
            }?.trim()
            messages += when {
                reply == null -> DiscussMsg.Info(AiAssist.lastError ?: "AI 這次沒有回覆，請再試一次。")
                !AiAssist.isSafe(reply) -> DiscussMsg.Ai("這個問題請直接詢問獸醫。可以先把它記到看診問題清單。", text)
                else -> {
                    val lines = reply.lines().filter { it.isNotBlank() }
                    val question = lines.lastOrNull { it.contains(ASK) }
                    val body = lines.filter { it != question }.joinToString("\n")
                    DiscussMsg.Ai(body.ifEmpty { "請看診時詢問獸醫。" }, question?.substringAfter(ASK)?.trim()?.ifEmpty { null })
                }
            }
            thinking = false
        }
    }

    companion object {
        private const val SPLIT = "\u0001"
        private const val ASK = "要問獸醫的問題："

        fun withVet(sentence: String) = sentence + "看診時可以問獸醫。"
    }
}
