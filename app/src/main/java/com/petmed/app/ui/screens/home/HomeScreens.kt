package com.petmed.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petmed.app.care.CARD_ART_H
import com.petmed.app.care.CARD_ART_W
import com.petmed.app.care.CARD_CATEGORIES
import com.petmed.app.care.Day
import com.petmed.app.care.KNOWLEDGE_CARDS
import com.petmed.app.care.KnowledgeCard
import com.petmed.app.care.knowledgeCardById
import com.petmed.app.data.repository.Repo
import com.petmed.app.ui.components.CatFace
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.HeaderPill
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.SmallTag
import com.petmed.app.ui.components.SvgArt
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.navigation.R
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.theme.Sun

/** 衛教專區首頁：分類、精選大卡、小卡兩欄、快速入口。 */
@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val pet by Repo.currentPet(context).collectAsState(initial = null)
    var category by rememberSaveable { mutableStateOf("全部") }

    val petText = pet?.let { p ->
        val age = Repo.ageYears(p)
        if (age != null) "${p.name}，$age 歲" else p.name
    } ?: "尚未建立寵物"

    val featured = knowledgeCardById("feed_cat")
    val gridCards = KNOWLEDGE_CARDS
        .filter { it.id != "feed_cat" }
        .filter { category == "全部" || it.category == category }

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader(
            title = "衛教專區",
            trailing = {
                HeaderPill(
                    text = petText,
                    leading = { CatFace(Modifier.size(28.dp)) },
                    onClick = { onNavigate(R.PROFILE) },
                )
            },
            below = {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickEntry("AI 紀錄助理", Modifier.weight(1f)) { onNavigate(R.AI_CHAT) }
                    QuickEntry("拍醫囑", Modifier.weight(1f)) { onNavigate(R.ORDERS) }
                    QuickEntry("今日任務", Modifier.weight(1f)) { onNavigate(R.TASKS) }
                }
            },
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CARD_CATEGORIES.forEach { c ->
                    ChoiceChip(c, selected = category == c) { category = c }
                }
            }

            if (featured != null) {
                WhiteCard(padding = 14.dp) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("貓不肯吃藥怎麼辦", color = Ink, fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Sun)
                                .clickable { onNavigate(R.card(featured.id)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "前往小卡", tint = Ink, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        featured.steps.forEachIndexed { i, step ->
                            StepCell(index = i + 1, text = step, bg = featured.bg, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            gridCards.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { card ->
                        CardTile(card, Modifier.weight(1f)) { onNavigate(R.card(card.id)) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            HealthNotice()
        }
    }
}

/** 知識小卡清單，可依分類篩選。 */
@Composable
fun CardsScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    var category by rememberSaveable { mutableStateOf("全部") }
    val list = KNOWLEDGE_CARDS.filter { category == "全部" || it.category == category }

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader(title = "知識小卡", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CARD_CATEGORIES.forEach { c ->
                    ChoiceChip(c, selected = category == c) { category = c }
                }
            }
            list.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { card ->
                        CardTile(card, Modifier.weight(1f)) { onNavigate(R.card(card.id)) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** 單張小卡的詳細頁。打開時給 10 點（同一天只給一次）。 */
@Composable
fun CardDetailScreen(cardId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val card = knowledgeCardById(cardId)
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(cardId) {
        if (card != null) {
            val got = Repo.award(context, "task:${Day.today()}:card", "讀一張知識小卡", 10)
            if (got) snackbar.showSnackbar("得到 10 點")
        }
    }

    Scaffold(
        containerColor = Mint,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState()),
        ) {
            GreenHeader(title = card?.title ?: "找不到這張小卡", onBack = onBack)
            if (card != null) {
                Column(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(card.bg),
                        contentAlignment = Alignment.Center,
                    ) {
                        SvgArt(CARD_ART_W, CARD_ART_H, card.art, Modifier.fillMaxSize().padding(16.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallTag(card.category, color = Brand)
                        SmallTag("待獸醫審閱", color = Ink)
                    }
                    WhiteCard {
                        card.steps.forEachIndexed { i, step ->
                            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                                Box(
                                    Modifier.size(26.dp).clip(CircleShape).background(Brand),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${i + 1}", color = Paper, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(step, color = Ink, fontSize = 16.sp, lineHeight = 24.sp, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Text("出處：${card.source}", color = Sub, fontSize = 12.sp, lineHeight = 18.sp)
                    HealthNotice()
                }
            }
        }
    }
}

@Composable
private fun QuickEntry(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(99.dp))
            .background(Paper)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
    }
}

@Composable
private fun StepCell(index: Int, text: String, bg: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(70.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg),
            contentAlignment = Alignment.TopStart,
        ) {
            // 每一步配一個簡單圖示：1 看標籤、2 包進食物、3 觀察
            val icon = when (index) {
                1 -> Icons.Outlined.Description
                2 -> Icons.Outlined.Restaurant
                else -> Icons.Outlined.Visibility
            }
            Icon(icon, contentDescription = null, tint = Brand, modifier = Modifier.align(Alignment.Center).size(32.dp))
            Box(
                Modifier
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Ink),
                contentAlignment = Alignment.Center,
            ) {
                Text("$index", color = Paper, fontWeight = FontWeight.Black, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(text, color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun CardTile(card: KnowledgeCard, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Paper)
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(card.bg),
            contentAlignment = Alignment.Center,
        ) {
            SvgArt(CARD_ART_W, CARD_ART_H, card.art, Modifier.fillMaxSize().padding(8.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(card.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
    }
}
