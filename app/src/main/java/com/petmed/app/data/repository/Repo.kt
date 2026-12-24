package com.petmed.app.data.repository

import android.content.Context
import com.petmed.app.care.Day
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.Pet
import com.petmed.app.data.model.PointEntry
import com.petmed.app.sync.DriveSync
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 共用的小工具：目前寵物、點數、資料改動後同步。各畫面都用這裡，不要自己重寫。 */
object Repo {

    /** 目前選的寵物；沒選過就用第一隻。 */
    fun currentPet(c: Context): Flow<Pet?> =
        AppDatabase.getInstance(c).petDao().getAll().map { pets ->
            pets.firstOrNull { it.id == CurrentPet.id(c) } ?: pets.firstOrNull()
        }

    suspend fun currentPetOnce(c: Context): Pet? {
        val pets = AppDatabase.getInstance(c).petDao().getAllOnce()
        return pets.firstOrNull { it.id == CurrentPet.id(c) } ?: pets.firstOrNull()
    }

    /**
     * 給點數。同一個 key 只給一次（例如每天的紀錄任務只給一次）。回傳是否真的給了。
     * key 例：task:2026-12-24:record、task:2026-12-24:feed、task:2026-12-24:card、week:2026-W52:post
     */
    suspend fun award(c: Context, key: String, reason: String, points: Int): Boolean =
        AppDatabase.getInstance(c).socialDao().addPoints(PointEntry(key = key, date = Day.today(), reason = reason, points = points)) != -1L

    /** 資料改動後呼叫，3 秒後同步到雲端硬碟（沒登入就只存手機）。 */
    fun changed(c: Context) = DriveSync.schedule(c)

    /** 寵物年齡（歲），生日格式 yyyy-MM-dd；算不出來回傳 null */
    fun ageYears(pet: Pet): Int? {
        val y = pet.birthDate.take(4).toIntOrNull() ?: return null
        val m = pet.birthDate.drop(5).take(2).toIntOrNull() ?: 1
        val t = Day.today()
        val ty = t.take(4).toInt(); val tm = t.drop(5).take(2).toInt()
        return (ty - y - if (tm < m) 1 else 0).coerceAtLeast(0)
    }

    fun isCat(pet: Pet) = pet.species.contains("貓")
}
