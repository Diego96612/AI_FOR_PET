package com.petmed.app.ui.theme

import androidx.compose.ui.graphics.Color

// ── AI照顧日記 色票（綠＋鮮黃＋白，對應簡報示意圖 App畫面_v2）──
/** 主色：深綠，頁首、主要按鈕 */
val Brand = Color(0xFF0F5C48)
/** 背景：淡薄荷綠 */
val Mint = Color(0xFFE2F3EB)
/** 線條、次要強調：葉綠 */
val Leaf = Color(0xFF7CC7A8)
/** 強調色：鮮黃，選中狀態、重點 */
val Sun = Color(0xFFFFC83D)
/** 警示：珊瑚紅，只用在紅燈單與「變多／變少」的重點 */
val Coral = Color(0xFFF2603C)
/** 文字主色 */
val Ink = Color(0xFF12312A)
/** 次要文字 */
val Sub = Color(0xFF4F6B62)
val Paper = Color(0xFFFFFFFF)
/** 插圖用：橘貓 */
val CatOrange = Color(0xFFF7A145)
val CatDark = Color(0xFFD97B1F)
/** 插圖底色 */
val SoftYellow = Color(0xFFFFF1CC)
val SoftPink = Color(0xFFFFE3D9)
val SoftBlue = Color(0xFFDCEDF7)

// ── 舊畫面沿用的名稱，對應到新色票，避免舊程式要全部改名 ──
val Orange = Brand
val OrangeDark = Ink
val Green = Leaf
val GreenDark = Brand
val Blue = Color(0xFF3D8BBF)
val Cream = Mint
val CreamDark = Color(0xFFCDE6DA)
val Brown = Ink
val BrownLight = Sub
val White = Paper
val Red = Coral
val Purple = Color(0xFFB3A3D4)
val Pink = SoftPink
