package com.petmed.app.sync

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Google Drive API v3 的最小用法（直接呼叫 REST，不用大型函式庫）。全部在背景執行緒呼叫。
 * 參考：developers.google.com/workspace/drive/api（files.create、files.list、permissions.create、about.get）
 */
class DriveClient(private val token: String) {

    data class DriveFile(val id: String, val name: String, val mimeType: String)

    class DriveException(val code: Int, message: String) : IOException(message)

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()

    private val api = "https://www.googleapis.com/drive/v3"
    private val upload = "https://www.googleapis.com/upload/drive/v3"
    private val json = "application/json; charset=utf-8".toMediaType()

    private fun req(url: String) = Request.Builder().url(url).header("Authorization", "Bearer $token")

    private fun exec(r: Request): String = http.newCall(r).execute().use { resp ->
        val body = resp.body?.string() ?: ""
        if (!resp.isSuccessful) throw DriveException(resp.code, "雲端硬碟回應 ${resp.code}：${body.take(200)}")
        body
    }

    private fun obj(s: String): JsonObject = JsonParser.parseString(s).asJsonObject

    private fun quote(s: String) = s.replace("\\", "\\\\").replace("'", "\\'")

    /** 目前帳號的名稱與信箱 */
    fun aboutUser(): Pair<String, String> {
        val u = obj(exec(req("$api/about?fields=user(displayName,emailAddress)").get().build())).getAsJsonObject("user")
        return (u.get("displayName")?.asString ?: "") to (u.get("emailAddress")?.asString ?: "")
    }

    fun list(q: String): List<DriveFile> {
        val url = "$api/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", q)
            .addQueryParameter("fields", "files(id,name,mimeType)")
            .addQueryParameter("pageSize", "200")
            .addQueryParameter("spaces", "drive")
            .build()
        val arr = obj(exec(req(url.toString()).get().build())).getAsJsonArray("files") ?: return emptyList()
        return arr.map { val o = it.asJsonObject; DriveFile(o["id"].asString, o["name"].asString, o["mimeType"].asString) }
    }

    fun children(parentId: String): List<DriveFile> = list("'${quote(parentId)}' in parents and trashed = false")

    fun findChild(parentId: String?, name: String, folder: Boolean? = null): DriveFile? {
        val parent = if (parentId == null) "'root' in parents" else "'${quote(parentId)}' in parents"
        val type = when (folder) {
            true -> " and mimeType = '$FOLDER'"
            false -> " and mimeType != '$FOLDER'"
            null -> ""
        }
        return list("name = '${quote(name)}' and $parent and trashed = false$type").firstOrNull()
    }

    /** 別人分享給我的資料夾（家人用）。drive.file 權限下可能找不到，見 DriveAuth 說明。 */
    fun findSharedFolder(name: String): DriveFile? =
        list("name = '${quote(name)}' and sharedWithMe = true and mimeType = '$FOLDER' and trashed = false").firstOrNull()

    fun get(id: String): DriveFile {
        val o = obj(exec(req("$api/files/${id}?fields=id,name,mimeType").get().build()))
        return DriveFile(o["id"].asString, o["name"].asString, o["mimeType"].asString)
    }

    fun createFolder(name: String, parentId: String?): String {
        val body = JsonObject().apply {
            addProperty("name", name); addProperty("mimeType", FOLDER)
            if (parentId != null) add("parents", com.google.gson.JsonArray().apply { add(parentId) })
        }
        return obj(exec(req("$api/files?fields=id").post(body.toString().toRequestBody(json)).build()))["id"].asString
    }

    fun ensureFolder(name: String, parentId: String?): String =
        findChild(parentId, name, folder = true)?.id ?: createFolder(name, parentId)

    /** 同名檔案存在就覆蓋內容，否則新增。回傳檔案 id。 */
    fun putFile(parentId: String, name: String, mime: String, bytes: ByteArray): String {
        val existing = findChild(parentId, name, folder = false)
        val media = bytes.toRequestBody(mime.toMediaType())
        return if (existing != null) {
            exec(req("$upload/files/${existing.id}?uploadType=media&fields=id").patch(media).build())
            existing.id
        } else {
            val meta = JsonObject().apply {
                addProperty("name", name)
                add("parents", com.google.gson.JsonArray().apply { add(parentId) })
            }
            val body = MultipartBody.Builder().setType("multipart/related".toMediaType())
                .addPart(meta.toString().toRequestBody(json))
                .addPart(media)
                .build()
            obj(exec(req("$upload/files?uploadType=multipart&fields=id").post(body).build()))["id"].asString
        }
    }

    fun download(fileId: String): ByteArray = http.newCall(req("$api/files/$fileId?alt=media").get().build()).execute().use { resp ->
        if (!resp.isSuccessful) throw DriveException(resp.code, "下載失敗 ${resp.code}")
        resp.body?.bytes() ?: ByteArray(0)
    }

    /** 分享給家人（可編輯）。Google 會寄通知信給對方。 */
    fun shareWith(fileId: String, email: String) {
        val body = JsonObject().apply {
            addProperty("role", "writer"); addProperty("type", "user"); addProperty("emailAddress", email)
        }
        exec(req("$api/files/$fileId/permissions?sendNotificationEmail=true").post(body.toString().toRequestBody(json)).build())
    }

    companion object {
        const val FOLDER = "application/vnd.google-apps.folder"
    }
}
