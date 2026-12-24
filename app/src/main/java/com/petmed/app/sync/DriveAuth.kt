package com.petmed.app.sync

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 取得 Google 雲端硬碟的存取權（Android Identity 的 AuthorizationClient）。
 * 權限用完整的 drive：drive.file 只能讀寫 App 自己建立、或使用者用挑選器選過的檔案，
 * 家人讀不到別人分享過來的資料夾（Google 官方文件 api-specific-auth）。
 * App 實際只讀寫「AI照顧日記」資料夾。
 */
object DriveAuth {
    const val SCOPE_FILE = "https://www.googleapis.com/auth/drive.file"
    const val SCOPE_FULL = "https://www.googleapis.com/auth/drive"

    /** 目前使用的權限範圍 */
    const val SCOPE = SCOPE_FULL

    sealed interface Outcome {
        data class Token(val accessToken: String) : Outcome
        /** 第一次要讓使用者按「允許」：用 ActivityResultLauncher 開這個 PendingIntent */
        data class NeedsConsent(val intent: PendingIntent) : Outcome
        data class Failed(val message: String) : Outcome
    }

    private fun prefs(c: Context) = c.getSharedPreferences("drive_auth", Context.MODE_PRIVATE)

    /** 使用者選的 Google 帳號（信箱）。空白代表還沒選。 */
    fun accountEmail(c: Context): String = prefs(c).getString("email", "") ?: ""
    fun setAccountEmail(c: Context, email: String) = prefs(c).edit().putString("email", email).apply()

    private fun request(c: Context): AuthorizationRequest {
        val b = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE)))
        val email = accountEmail(c)
        if (email.isNotBlank()) b.setAccount(Account(email, "com.google"))
        return b.build()
    }

    /** 取得存取權杖。已授權過會直接回傳；第一次會回傳 NeedsConsent。 */
    suspend fun authorize(c: Context): Outcome = try {
        val r = Identity.getAuthorizationClient(c).authorize(request(c)).await()
        val pi = r.pendingIntent
        android.util.Log.i("DriveAuth", "authorize：需要同意=${r.hasResolution()} 有權杖=${r.accessToken != null}")
        when {
            r.hasResolution() && pi != null -> Outcome.NeedsConsent(pi)
            r.accessToken != null -> Outcome.Token(r.accessToken!!)
            else -> Outcome.Failed("沒有取得雲端硬碟的存取權。")
        }
    } catch (e: Exception) {
        android.util.Log.w("DriveAuth", "authorize 失敗：${e.javaClass.simpleName} ${e.message}")
        Outcome.Failed("連不上 Google 帳號：${e.message ?: e.javaClass.simpleName}")
    }

    /** 使用者在授權畫面按完後，從回傳的 Intent 取出權杖。 */
    fun tokenFromResult(c: Context, data: Intent?): String? = runCatching {
        Identity.getAuthorizationClient(c).getAuthorizationResultFromIntent(data).accessToken
    }.getOrNull()

    /** 已授權時直接拿權杖，需要使用者操作時回傳 null（背景同步用）。 */
    suspend fun silentToken(c: Context): String? = (authorize(c) as? Outcome.Token)?.accessToken
}

suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
