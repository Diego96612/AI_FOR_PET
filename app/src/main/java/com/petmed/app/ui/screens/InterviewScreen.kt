package com.petmed.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petmed.app.data.model.HealthCase
import com.petmed.app.interview.QType
import com.petmed.app.interview.ReportBuilder
import com.petmed.app.ui.components.PhotoAddRow
import com.petmed.app.ui.viewmodel.InterviewViewModel
import com.petmed.app.ui.viewmodel.Msg
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.platform.LocalContext
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.interview.Question
import com.petmed.app.ui.components.BotAvatar
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.RedFlagBanner
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Leaf
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.theme.Sun
import com.petmed.app.ui.viewmodel.InterviewUi

@Composable
fun InterviewScreen(
    onBack: () -> Unit = {},
    onOpenCase: (Long) -> Unit = {},
    openCaseId: Long? = null,
    vm: InterviewViewModel = viewModel(),
    onOpenSettings: () -> Unit = {}
) {
    val ui by vm.ui.collectAsState()
    val cases by vm.cases.collectAsState()
    val petName by vm.petName.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // 第一次出現時才開始（避免從報告頁返回時把對話重置）；openCaseId 代表開啟既有紀錄來補充或更正
    LaunchedEffect(Unit) { vm.enter(openCaseId) }

    // 捲到最後一則訊息，作答選項接在下面
    LaunchedEffect(ui.messages.size, ui.current?.id, ui.busy, ui.resumeOffer) {
        if (ui.messages.isNotEmpty()) listState.animateScrollToItem(ui.messages.size - 1)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp), drawerContainerColor = Mint) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brand)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("狀況紀錄", color = Paper, fontSize = 17.sp, fontWeight = FontWeight.Black)
                        IconButton(onClick = { vm.start(allowOffer = false); scope.launch { drawerState.close() } }) {
                            Icon(Icons.Default.Add, contentDescription = "新的狀況紀錄", tint = Paper)
                        }
                    }
                    if (cases.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("還沒有紀錄", color = Sub, fontSize = 14.sp)
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(cases) { c ->
                                CaseRow(c) {
                                    scope.launch { drawerState.close() }
                                    // 還沒問完的紀錄：直接接續問診；已完成的：看摘要與報告
                                    if (c.status == HealthCase.STATUS_DONE) onOpenCase(c.id) else vm.resume(c.id)
                                }
                                HorizontalDivider(color = Leaf.copy(alpha = 0.4f), thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        }
    ) {
        Column(Modifier.fillMaxSize().background(Mint).imePadding()) {
            ChatHeader(
                petName = petName,
                number = if (ui.total > 0 && !ui.finished) minOf(ui.answered + 1, ui.total) else 0,
                total = ui.total,
                chatMode = ui.chatMode,
                onBack = onBack,
                onHistory = { scope.launch { drawerState.open() } },
                onSettings = onOpenSettings
            )

            val q = ui.current
            val offer = ui.resumeOffer
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ui.messages) { m ->
                    when (m) {
                        is Msg.Bot -> BotBubble(m.text)
                        is Msg.User -> UserBubble(m.text, m.typed)
                        is Msg.Alert -> RedFlagBanner(m.flag.title, m.flag.guidance, m.flag.source)
                    }
                }
                if (ui.busy) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Brand, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("處理中…", color = Sub, fontSize = 12.sp)
                        }
                    }
                }
                if (offer != null) {
                    item {
                        WhiteCard {
                            Text("你有一份還沒完成的紀錄", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "「${offer.title.ifBlank { "（未命名）" }}」，已回答 ${offer.answered} 題，最後更新 ${ReportBuilder.formatTime(offer.updatedAt)}。要接續嗎？",
                                color = Sub, fontSize = 13.sp, lineHeight = 19.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton("接續上次的紀錄") { vm.resume(offer.caseId) }
                            TextButton(onClick = { vm.declineResume() }, modifier = Modifier.fillMaxWidth()) {
                                Text("不接續，開始新的紀錄", color = Sub)
                            }
                        }
                    }
                } else if (ui.finished && ui.caseId != null) {
                    item { PrimaryButton("查看摘要與報告") { onOpenCase(ui.caseId!!) } }
                } else if (q != null && !ui.busy) {
                    item(key = "answer_${q.id}") { AnswerArea(q, ui, vm) }
                }
            }

            HealthNotice(Modifier.padding(horizontal = 14.dp))
            Spacer(Modifier.height(6.dp))

            val canType = offer == null && !ui.busy && (q != null || ui.finished)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Paper)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = input, onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("不想選，也可以自己打字", color = Sub, fontSize = 14.sp) },
                    shape = RoundedCornerShape(26.dp),
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Mint, unfocusedContainerColor = Mint, disabledContainerColor = Mint,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    )
                )
                Spacer(Modifier.width(10.dp))
                val ready = canType && input.isNotBlank()
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(if (ready) Sun else Sun.copy(alpha = 0.4f))
                        .clickable(enabled = ready) { vm.answerText(input); input = "" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "送出", tint = Ink)
                }
            }
        }
    }
}

/** 深綠頁首：返回、AI 小幫手、題數進度。 */
@Composable
private fun ChatHeader(
    petName: String,
    number: Int,
    total: Int,
    chatMode: Boolean,
    onBack: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brand)
            .statusBarsPadding()
            .padding(start = 4.dp, end = 10.dp, top = 6.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Paper)
            }
            BotAvatar(Modifier.size(42.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (chatMode) "補充與修改" else "AI 紀錄助理", color = Paper, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text("幫你把${petName.ifBlank { "牠" }}的狀況問清楚", color = Paper.copy(alpha = 0.85f), fontSize = 13.sp)
            }
            IconButton(onClick = onHistory) { Icon(Icons.Default.History, contentDescription = "狀況紀錄", tint = Paper) }
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "設定", tint = Paper) }
        }
        if (number > 0) {
            Text(
                "$number / $total 題", color = Paper, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End).padding(end = 8.dp)
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(total) { i ->
                    Box(
                        Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(99.dp))
                            .background(if (i < number) Sun else Paper.copy(alpha = 0.2f))
                    )
                }
            }
        }
    }
}

/** 目前題目的作答區：兩欄膠囊選項、照片、其他動作。 */
@Composable
private fun AnswerArea(q: Question, ui: InterviewUi, vm: InterviewViewModel) {
    val context = LocalContext.current
    val canUnknown = q.id != "pet_pick" && q.id != "species_pick"
    Column(Modifier.fillMaxWidth().padding(start = 46.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (q.hint.isNotBlank()) Text(q.hint, color = Sub, fontSize = 12.sp)
        val options = if (canUnknown && "不確定" !in q.options) q.options + "不確定" else q.options
        options.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { opt ->
                    ChoiceChip(opt, selected = opt in ui.picked, modifier = Modifier.weight(1f)) {
                        when {
                            opt == "不確定" && opt !in q.options -> vm.answerUnknown()
                            q.type == QType.MULTI -> vm.toggle(opt)
                            else -> vm.confirmChoice(opt)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (q.type == QType.MULTI) {
            PrimaryButton("確定", enabled = ui.picked.isNotEmpty()) { vm.confirmChoice() }
        }
        val cid = ui.caseId
        if (q.photoHint.isNotBlank() && cid != null) {
            WhiteCard {
                if (ConsentStore.granted(context, ConsentStore.CAMERA)) {
                    PhotoAddRow(
                        caseId = cid,
                        hint = "要不要拍一張「${q.photoHint}」？近拍和全景各一張、光線充足。這是方便獸醫參考，不是診斷；不想拍可以略過。",
                        defaultTopic = q.photoTopic,
                        onSave = { file, note, topic -> vm.addPhoto(file, note, topic) }
                    )
                } else {
                    Text("你沒有同意使用相機與相簿，所以不能拍照。", color = Sub, fontSize = 13.sp)
                }
            }
        }
        if (ui.canFinishEarly) {
            TextButton(onClick = { vm.finishEarly() }) { Text("先到這邊，幫我整理", color = Brand) }
        }
    }
}

@Composable
private fun BotBubble(text: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        BotAvatar(Modifier.size(36.dp))
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 5.dp))
                .background(Paper)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(text, color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
        }
    }
}

@Composable
private fun UserBubble(text: String, typed: Boolean) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Box(
            Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 5.dp))
                .background(Brand)
                .padding(horizontal = 16.dp, vertical = 11.dp)
        ) {
            Text(text, color = Paper, fontSize = 15.sp, lineHeight = 22.sp)
        }
        Text(if (typed) "自己打字" else "點選回答", color = Sub, fontSize = 11.sp)
    }
}

@Composable
private fun CaseRow(c: HealthCase, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            c.title.ifBlank { "（未命名）" }, color = Ink, fontSize = 14.sp,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        val status = if (c.status == HealthCase.STATUS_DONE) "已完成" else "未完成・點此繼續"
        Text(
            "${c.petName.ifBlank { "未指定寵物" }}・${ReportBuilder.formatTime(c.updatedAt)}・$status",
            color = Sub, fontSize = 12.sp
        )
    }
}
