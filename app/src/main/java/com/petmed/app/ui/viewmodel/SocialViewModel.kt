package com.petmed.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.petmed.app.care.Day
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.PointEntry
import com.petmed.app.data.model.Post
import com.petmed.app.data.repository.DemoSeeder
import com.petmed.app.data.repository.FamilyStore
import com.petmed.app.data.repository.Repo
import kotlinx.coroutines.launch
import java.util.Calendar

/** 社群、任務與點數、導購頁首共用的資料。 */
class SocialViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.getInstance(app).socialDao()

    val posts = dao.observePosts()
    val ranking = dao.observeRanking(DemoSeeder.TOPIC)
    val balance = dao.observeBalance()
    val points = dao.observePoints()
    val pet = Repo.currentPet(app)

    fun toggleLike(p: Post) = viewModelScope.launch {
        val liked = !p.likedByMe
        dao.updatePost(p.copy(likedByMe = liked, likes = (p.likes + if (liked) 1 else -1).coerceAtLeast(0)))
        Repo.changed(getApplication())
    }

    /** 發文並給每週發文點數。[onDone] 回傳是否有拿到點數。 */
    fun publish(text: String, artSeed: Int, photoPath: String, contest: Boolean, onDone: (Boolean) -> Unit) =
        viewModelScope.launch {
            val app = getApplication<Application>()
            val petName = Repo.currentPetOnce(app)?.name ?: ""
            dao.upsertPost(
                Post(
                    author = FamilyStore.myName(app), petName = petName, text = text.trim(), artSeed = artSeed,
                    topic = if (contest) DemoSeeder.TOPIC else "", mine = true, photoPath = photoPath,
                )
            )
            val given = Repo.award(app, "week:${weekKey(System.currentTimeMillis())}:post", "每週發文", 50)
            Repo.changed(app)
            onDone(given)
        }

    /** 兌換（示意）：寫一筆負點數；點數不夠回傳 false。 */
    fun redeem(name: String, cost: Int, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = dao.allPoints().sumOf { it.points } >= cost
        if (ok) {
            dao.addPoints(PointEntry(key = "redeem:${System.currentTimeMillis()}", date = Day.today(), reason = "兌換$name", points = -cost))
            Repo.changed(getApplication())
        }
        onDone(ok)
    }

    companion object {
        /** 台灣時間的 ISO 週次，例如 2026-W52 */
        fun weekKey(ms: Long): String {
            val c = Calendar.getInstance(Day.TZ).apply {
                firstDayOfWeek = Calendar.MONDAY
                minimalDaysInFirstWeek = 4
                timeInMillis = ms
            }
            return "%d-W%02d".format(c.weekYear, c.get(Calendar.WEEK_OF_YEAR))
        }

        private val BLOCKED = listOf(
            "白痴", "智障", "垃圾", "去死", "幹你", "王八", "廢物",
            "虐待", "打死", "毒死",
            "根治", "治好", "特效藥", "偏方",
            "加賴", "加line", "http", "www.", "代購", "投資", "賺錢",
        )

        /** AI 審核（示意）：關鍵字比對。回傳擋下的字詞，沒有問題回傳 null。 */
        fun review(text: String): String? {
            val t = text.lowercase()
            return BLOCKED.firstOrNull { it in t }
        }
    }
}
