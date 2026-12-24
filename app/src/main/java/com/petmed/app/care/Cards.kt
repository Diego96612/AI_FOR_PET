package com.petmed.app.care

import androidx.compose.ui.graphics.Color
import com.petmed.app.ui.components.Shape2
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.CatOrange
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Leaf
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.SoftBlue
import com.petmed.app.ui.theme.SoftPink
import com.petmed.app.ui.theme.SoftYellow
import com.petmed.app.ui.theme.Sun

/**
 * 知識小卡的一張卡片。
 * 內容取自 `app/src/main/assets/動物保健依據(全).txt`，改寫成短句；沒有出處的寫【待補】。
 * 所有卡片都標「待獸醫審閱」。不寫病名診斷、不寫劑量、不寫療效。
 */
data class KnowledgeCard(
    val id: String,
    val title: String,
    val category: String,
    val steps: List<String>,
    val source: String,
    val art: List<Shape2>,
    val bg: Color,
)

/** 分類篩選用，順序即畫面順序。 */
val CARD_CATEGORIES = listOf("全部", "餵藥", "預防", "看診", "檢查")

/** 插圖的座標範圍：寬 120、高 80。 */
const val CARD_ART_W = 120f
const val CARD_ART_H = 80f

val KNOWLEDGE_CARDS: List<KnowledgeCard> = listOf(
    KnowledgeCard(
        id = "feed_cat",
        title = "貓餵藥三步驟",
        category = "餵藥",
        steps = listOf(
            "先確認藥品標籤與獸醫師指示",
            "藥可包進少量濕食，依指示給藥",
            "給藥後觀察，確認貓有吞下",
        ),
        source = "【待補】",
        art = listOf(
            Shape2.E(60f, 66f, 40f, 8f, SoftYellow),
            Shape2.P("M38 36c2-14 14-22 22-22s20 8 22 22z", fill = CatOrange),
            Shape2.P("M24 40h72l-8 26a6 6 0 0 1-6 5H38a6 6 0 0 1-6-5z", fill = Brand),
            Shape2.R(20f, 36f, 80f, 8f, 4f, fill = Leaf),
            Shape2.R(70f, 16f, 18f, 8f, 4f, fill = Sun),
        ),
        bg = SoftYellow,
    ),
    KnowledgeCard(
        id = "mosquito_heartworm",
        title = "蚊子會傳染心絲蟲",
        category = "預防",
        steps = listOf(
            "蚊子叮咬會把心絲蟲幼蟲傳給狗",
            "定期投予預防藥物，最有效",
            "投藥前先做血液篩檢，確認未感染",
        ),
        source = "ESCCAP Guideline 05；Merck Veterinary Manual（狗心絲蟲病）",
        art = listOf(
            Shape2.P("M56 40c-4-16 6-28 18-22 4 10-4 22-18 22z", stroke = Brand, width = 2.5f),
            Shape2.P("M64 40c4-16-6-28-18-22-4 10 4 22 18 22z", stroke = Brand, width = 2.5f),
            Shape2.P("M30 46l40-6 22 6-22 6z", fill = Ink),
            Shape2.C(100f, 46f, 6f, fill = Ink),
            Shape2.P("M50 50l-8 16M62 50l-2 18M70 50l6 16", stroke = Ink, width = 3f),
        ),
        bg = SoftBlue,
    ),
    KnowledgeCard(
        id = "rabies_shot",
        title = "狂犬病疫苗多久打一次",
        category = "預防",
        steps = listOf(
            "幼犬不早於 12 週齡施打第一劑",
            "第一劑後 1 年內追加一次",
            "之後依疫苗標示（1 年或 3 年），以當地法規為準",
        ),
        source = "WSAVA 2024 Guidelines for the Vaccination of Dogs and Cats",
        art = listOf(
            Shape2.P("M22 37h40M22 26v22", stroke = Brand, width = 5f),
            Shape2.R(44f, 24f, 60f, 26f, 6f, fill = Paper, stroke = Brand, width = 3f),
            Shape2.R(64f, 27f, 37f, 20f, 3f, fill = Leaf),
            Shape2.R(102f, 31f, 11f, 12f, 3f, fill = Sun),
            Shape2.P("M112 37h6", stroke = Ink, width = 2.6f),
        ),
        bg = SoftYellow,
    ),
    KnowledgeCard(
        id = "cage_cat",
        title = "讓貓願意進外出籠",
        category = "看診",
        steps = listOf(
            "外出籠可當貓的安全躲藏空間",
            "放在高處、貓平常待的地方較好",
            "【待補】讓貓熟悉籠子的具體做法",
        ),
        source = "動物保健依據（貓的居家安全空間段落）",
        art = listOf(
            Shape2.P("M52 16a14 8 0 0 1 16 0", stroke = Ink, width = 4f),
            Shape2.R(20f, 18f, 80f, 46f, 12f, fill = Coral),
            Shape2.R(32f, 26f, 56f, 36f, 8f, fill = Paper),
            Shape2.P("M46 46l4-12 6 4h8l6-4 4 12v10c0 8-6 12-12 12s-12-4-12-12z", fill = CatOrange),
        ),
        bg = SoftYellow,
    ),
    KnowledgeCard(
        id = "gum_check",
        title = "在家怎麼看牙齦",
        category = "檢查",
        steps = listOf(
            "每週刷牙 2–3 次，有助口腔健康",
            "注意口臭、流口水、牙齦紅腫出血",
            "牙齦持續出血腫脹，應儘速就醫",
        ),
        source = "動物保健依據（口腔健康段落）",
        art = listOf(
            Shape2.R(20f, 14f, 80f, 14f, 4f, fill = Coral),
            Shape2.P("M28 28h12l-2 14h-8zM46 28h12l-2 10h-8zM64 28h12l-2 10h-8zM82 28h12l-2 10h-8z", fill = Paper),
            Shape2.C(70f, 40f, 12f, stroke = Ink, width = 4f),
            Shape2.P("M80 50l14 14", stroke = Ink, width = 6f),
        ),
        bg = SoftPink,
    ),
    KnowledgeCard(
        id = "body_shape",
        title = "體態怎麼看",
        category = "檢查",
        steps = listOf(
            "用 1–9 分評估，4–5 分為理想體態",
            "從上方看應有腰身，側面有腹部收縮線",
            "6 分以上為過重，請諮詢獸醫師",
        ),
        source = "WSAVA Global Nutrition Toolkit（體態評分）",
        art = listOf(
            Shape2.C(36f, 40f, 16f, fill = Sun),
            Shape2.C(82f, 40f, 22f, fill = CatOrange),
            Shape2.C(82f, 34f, 3f, fill = Ink),
        ),
        bg = Color(0xFFE2F3EB),
    ),
    KnowledgeCard(
        id = "water_intake",
        title = "喝水量怎麼量",
        category = "檢查",
        steps = listOf(
            "每天固定記錄飲水量與排尿情況",
            "【待補】每公斤體重的參考飲水量",
            "飲水或排尿量異常增加，應儘速就醫",
        ),
        source = "動物保健依據（口腔與用藥段落）",
        art = listOf(
            Shape2.P("M60 10c12 18 22 30 22 42a22 22 0 0 1-44 0c0-12 10-24 22-42z", fill = SoftBlue, stroke = Brand, width = 2.5f),
            Shape2.P("M52 52a10 10 0 0 0 8 8", stroke = Paper, width = 3f),
        ),
        bg = SoftBlue,
    ),
    KnowledgeCard(
        id = "heatstroke",
        title = "中暑的徵兆",
        category = "預防",
        steps = listOf(
            "移到陰涼通風處，給少量飲水",
            "用室溫涼水（非冰水）淋濕全身",
            "一邊降溫、一邊儘速送醫；意識改變請送急診",
        ),
        source = "AVMA First Aid Tips for Pet Owners",
        art = listOf(
            Shape2.C(60f, 40f, 14f, fill = Sun),
            Shape2.P("M60 8v8M60 64v8M28 40h8M84 40h8M37 17l6 6M77 57l6 6M83 17l-6 6M43 57l-6 6", stroke = Coral, width = 4f),
        ),
        bg = SoftYellow,
    ),
    KnowledgeCard(
        id = "forbidden_food",
        title = "不能吃的食物",
        category = "預防",
        steps = listOf(
            "洋蔥、大蒜、韭菜、蔥會破壞紅血球",
            "無糖口香糖、部分花生醬可能含木糖醇",
            "酒精、生麵團、咖啡因飲料都要避免",
        ),
        source = "動物保健依據（人類食物風險與木糖醇段落）",
        art = listOf(
            Shape2.C(60f, 40f, 26f, stroke = Coral, width = 6f),
            Shape2.P("M42 58L78 22", stroke = Coral, width = 6f),
        ),
        bg = SoftPink,
    ),
    KnowledgeCard(
        id = "rainy_skin",
        title = "梅雨季的皮膚照顧",
        category = "預防",
        steps = listOf(
            "寢具與食盆水碗要經常清洗",
            "持續搔抓、舔咬或出現濕紅病灶，應就醫",
            "規律做跳蚤防治，減少皮膚過敏",
        ),
        source = "動物保健依據（皮膚與居家照顧段落）",
        art = listOf(
            Shape2.R(20f, 22f, 80f, 36f, 16f, fill = Paper, stroke = Leaf, width = 3f),
            Shape2.C(42f, 40f, 8f, fill = Coral),
            Shape2.C(70f, 44f, 6f, fill = Coral),
        ),
        bg = Color(0xFFE2F3EB),
    ),
)

/** 依 id 找卡片，找不到回傳 null。 */
fun knowledgeCardById(id: String): KnowledgeCard? = KNOWLEDGE_CARDS.firstOrNull { it.id == id }
