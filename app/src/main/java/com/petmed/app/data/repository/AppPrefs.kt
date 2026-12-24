package com.petmed.app.data.repository

import android.content.Context

/**
 * 第一次開啟 App 要同意的 6 項。必要的沒勾不能進入；選填的不同意只關掉對應功能。
 */
object ConsentStore {
    data class Item(val key: String, val title: String, val detail: String, val required: Boolean)

    const val NOTICE = "notice"
    const val DRIVE = "drive"
    const val AI = "ai"
    const val CAMERA = "camera"
    const val NOTIFY = "notify"
    const val BRAND = "brand"

    val items = listOf(
        Item(NOTICE, "這是示意 App，不是診斷",
            "此 App 為示意原型，不是法國皇家官方 App。本作品提供之資訊僅供輔助參考，不能取代獸醫師之診斷、治療或專業建議。" +
                "貓犬之健康與營養需求可能因個體狀況而異，如有健康疑慮或需要調整飲食與照護方式，請諮詢合格獸醫師。", true),
        Item(DRIVE, "紀錄存在你自己的 Google 雲端硬碟",
            "紀錄存在這支手機，並備份到你的 Google 雲端硬碟「AI照顧日記」資料夾，每天一個資料夾。Google 授權畫面會顯示可存取整個雲端硬碟，這是為了讀到家人分享的資料夾；App 只會讀寫「AI照顧日記」資料夾。" +
                "你可以把資料夾分享給家人，一起照顧同一隻寵物。", true),
        Item(AI, "寵物資料會送給 Gemini AI 整理",
            "使用 AI 功能時，會把寵物的紀錄與你拍的照片送給 Google Gemini（免費版）整理，不會送你的名字、帳號和地點。" +
                "免費版的內容 Google 可能拿來改進產品，也可能有人工審閱。不同意的話 AI 功能會關閉，其他功能照常。", false),
        Item(CAMERA, "使用相機與相簿", "用來拍藥袋、處方單和寵物照片。不同意就不能拍照。", false),
        Item(NOTIFY, "傳送通知", "用來提醒餵藥、餵食和回診。不同意就不會跳出提醒。", false),
        Item(BRAND, "提供去識別化資料給法國皇家",
            "同意後，未來可能把去識別化的照顧習慣統計提供給法國皇家。這是原型，現在不會真的送出任何資料。", false),
    )

    private fun p(c: Context) = c.getSharedPreferences("consent", Context.MODE_PRIVATE)

    fun isDone(c: Context) = p(c).getBoolean("done", false)
    fun granted(c: Context, key: String) = p(c).getBoolean(key, false)

    fun save(c: Context, values: Map<String, Boolean>) {
        val e = p(c).edit()
        values.forEach { (k, v) -> e.putBoolean(k, v) }
        e.putBoolean("done", items.filter { it.required }.all { values[it.key] == true })
        e.apply()
    }
}

/**
 * 帳號與家人。名稱一律用 Google 帳號的名稱。
 * - 擁有者：建立「AI照顧日記」資料夾並分享給家人。
 * - 家人：用擁有者分享的資料夾。
 */
object FamilyStore {
    private fun p(c: Context) = c.getSharedPreferences("family", Context.MODE_PRIVATE)

    /** 目前登入的 Google 名稱（還沒登入時用「我」） */
    fun myName(c: Context): String = p(c).getString("my_name", null)?.ifBlank { null } ?: "我"
    fun myEmail(c: Context): String = p(c).getString("my_email", "") ?: ""
    fun setMe(c: Context, name: String, email: String) =
        p(c).edit().putString("my_name", name).putString("my_email", email).apply()

    /** 雲端硬碟根資料夾 id（擁有者自己建立，或家人從分享取得） */
    fun rootFolderId(c: Context): String = p(c).getString("root_id", "") ?: ""
    fun setRootFolderId(c: Context, id: String) = p(c).edit().putString("root_id", id).apply()

    /** 分享給的家人信箱，以逗號分隔 */
    fun sharedWith(c: Context): List<String> =
        (p(c).getString("shared_with", "") ?: "").split(',').map { it.trim() }.filter { it.isNotEmpty() }
    fun setSharedWith(c: Context, emails: List<String>) = p(c).edit().putString("shared_with", emails.joinToString(",")).apply()

    /** 家人名單（名稱），用來顯示「誰打勾」 */
    fun members(c: Context): List<String> =
        (p(c).getString("members", "") ?: "").split(',').map { it.trim() }.filter { it.isNotEmpty() }
    fun setMembers(c: Context, names: List<String>) = p(c).edit().putString("members", names.distinct().joinToString(",")).apply()

    fun lastSyncAt(c: Context): Long = p(c).getLong("last_sync", 0L)
    fun setLastSyncAt(c: Context, ms: Long) = p(c).edit().putLong("last_sync", ms).apply()
}

/** 示範模式：載入模擬資料時為 true，同步時寫到「AI照顧日記（示範）」資料夾，不混進真的紀錄。 */
object DemoStore {
    private fun p(c: Context) = c.getSharedPreferences("demo", Context.MODE_PRIVATE)
    fun isDemo(c: Context) = p(c).getBoolean("demo", false)
    fun setDemo(c: Context, v: Boolean) = p(c).edit().putBoolean("demo", v).apply()
    fun seeded(c: Context) = p(c).getBoolean("seeded", false)
    fun setSeeded(c: Context, v: Boolean) = p(c).edit().putBoolean("seeded", v).apply()
}

/** 目前選的寵物。 */
object CurrentPet {
    private fun p(c: Context) = c.getSharedPreferences("current_pet", Context.MODE_PRIVATE)
    fun id(c: Context): Int = p(c).getInt("id", 0)
    fun set(c: Context, id: Int) = p(c).edit().putInt("id", id).apply()
}
