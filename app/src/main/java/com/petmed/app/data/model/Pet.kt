package com.petmed.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * 寵物檔案。全家共用同一份資料：雲端硬碟裡用 [uid] 對應，各支手機的 [id] 可能不同。
 */
@Entity(tableName = "pets")
data class Pet(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val species: String,
    val breed: String = "",
    val birthDate: String = "",
    val weight: String = "",
    val notes: String = "",
    /** 是否住室內（導購依此挑選、手冊判斷用） */
    val indoor: Boolean = true,
    /** 公、母、不確定 */
    val sex: String = "",
    val uid: String = UUID.randomUUID().toString()
)
