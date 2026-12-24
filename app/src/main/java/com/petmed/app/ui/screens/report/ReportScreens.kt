package com.petmed.app.ui.screens.report

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petmed.app.care.CareRedFlags
import com.petmed.app.care.CareSpec
import com.petmed.app.care.Day
import com.petmed.app.care.TrendCalc
import com.petmed.app.data.model.VisitQuestion
import com.petmed.app.ui.components.BotAvatar
import com.petmed.app.ui.components.CatFace
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.RedFlagBanner
import com.petmed.app.ui.components.SmallTag
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.navigation.R
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Leaf
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.theme.Sun
import com.petmed.app.ui.viewmodel.DiscussMsg
import com.petmed.app.ui.viewmodel.ReportData
import com.petmed.app.ui.viewmodel.ReportViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

/** 報告分頁：日報、週報。 */
@Composable
fun ReportScreen(onNavigate: (String) -> Unit) {
    val vm: ReportViewModel = viewModel()
    val data by vm.data.collectAsState()
    var weekly by rememberSaveable { mutableStateOf(true) }
    val d = data

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader(
            title = d?.let { "${it.pet.name}的報告" } ?: "報告",
            subtitle = d?.let {
                if (weekly) "${Day.pretty(it.dates.first())} – ${Day.pretty(it.dates.last())}" else Day.pretty(it.dates.last())
            },
            trailing = { CatFace(Modifier.size(64.dp)) },
            below = {
                Row(Modifier.padding(start = 12.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("日報", selected = !weekly) { weekly = false }
                    ChoiceChip("週報", selected = weekly) { weekly = true }
                }
            },
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                d == null -> WhiteCard { Text("還沒有寵物資料。", color = Sub) }
                weekly -> WeekReport(d, vm, onNavigate)
                else -> DayReport(d, onNavigate)
            }
        }
    }
}

@Composable
private fun WeekReport(d: ReportData, vm: ReportViewModel, onNavigate: (String) -> Unit) {
    LaunchedEffect(d.pet.id, d.trend.sentence) { vm.explain(d) }
    val trend = d.trend

    WaterCard(d)

    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppetiteCard(d, Modifier.weight(1f).fillMaxHeight())
        WeightCard(d, Modifier.weight(1f).fillMaxHeight())
        UrineCard(d, Modifier.weight(1f).fillMaxHeight())
    }

    val summary = vm.aiSummary?.takeIf { it.first == trend.sentence }?.second
        ?: if (trend.changes.isEmpty()) trend.sentence else ReportViewModel.withVet(trend.sentence)
    BotBubble(summary)
    HealthNotice()

    PrimaryButton(
        "和 AI 整理看診問題",
        icon = { Icon(Icons.Default.QuestionAnswer, contentDescription = null, tint = Sun) },
    ) { vm.addFromReport(d) { onNavigate(R.QUESTIONS) } }

    // 上面的卡片沒有顯示到的變化
    val others = trend.changes.filter { it.key !in listOf("water", "water_ml", "food", "weight", "urine", "urine_clumps") }
    if (others.isNotEmpty()) {
        WhiteCard {
            Text("其他變化", color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
            others.forEach { Text("・${it.phrase}", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp)) }
        }
        HealthNotice()
    }
}

@Composable
private fun WaterCard(d: ReportData) {
    val byDate = d.current.associateBy { it.date }
    val values = d.dates.map { date -> byDate[date]?.let { TrendCalc.numbersOf(listOf(it), "water_ml").firstOrNull() } }
    val n = d.trend.numbers.getValue("water_ml")

    WhiteCard(padding = 16.dp) {
        val average = n.current
        if (average == null) {
            // 沒有量到 ml：改看「變多、變少」的天數
            val choices = d.current.mapNotNull { CareSpec.decode(it.itemsJson)["water"] }
            Text("這 7 天喝水", color = Sub, fontSize = 14.sp)
            Text(
                if (choices.isEmpty()) "沒有紀錄" else "變多 ${choices.count { it == "變多" }} 天、變少 ${choices.count { it == "變少" }} 天",
                color = Brand, fontWeight = FontWeight.Black, fontSize = 24.sp,
            )
            return@WhiteCard
        }
        Text("每天平均喝水", color = Sub, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                Text("${average.roundToInt()}", color = Brand, fontWeight = FontWeight.Black, fontSize = 44.sp)
                Text(" ml", color = Brand, fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
            n.percent?.let { p ->
                val pct = abs(p).roundToInt()
                val label = if (pct == 0) "和上週差不多" else "比上週${if (p > 0) "多" else "少"} $pct%"
                Text(
                    label, color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(Sun).padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BarChart(values, n.previous)
        Row(Modifier.fillMaxWidth()) {
            d.dates.forEach {
                Text(Day.weekday(it), color = Sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        n.previous?.let {
            Text("- - -  上週平均 ${it.roundToInt()} ml", color = Sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** 7 根長條，最後一根（今天）用強調色；虛線是上週平均。 */
@Composable
private fun BarChart(values: List<Double?>, baseline: Double?) {
    val max = (values.filterNotNull() + listOfNotNull(baseline)).maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val barMax = 130.dp
    Box(Modifier.fillMaxWidth().height(barMax + 22.dp)) {
        Row(Modifier.fillMaxSize()) {
            values.forEachIndexed { i, v ->
                Column(
                    Modifier.weight(1f).fillMaxHeight().padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(v?.let { TrendCalc.fmt(it) } ?: "–", color = Ink, fontWeight = FontWeight.Black, fontSize = 13.sp, lineHeight = 18.sp)
                    Box(
                        Modifier.fillMaxWidth().height(barMax * ((v ?: 0.0) / max).toFloat())
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (i == values.lastIndex) Coral else Leaf)
                    )
                }
            }
        }
        if (baseline != null) {
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height - barMax.toPx() * (baseline / max).toFloat()
                drawLine(
                    Ink, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                )
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, note: String, modifier: Modifier, color: Color = Brand) {
    WhiteCard(modifier, padding = 8.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Sub, fontSize = 13.sp)
            Text(value, color = color, fontWeight = FontWeight.Black, fontSize = 18.sp, textAlign = TextAlign.Center)
            Text(note, color = Sub, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun AppetiteCard(d: ReportData, modifier: Modifier) {
    val food = d.current.mapNotNull { CareSpec.decode(it.itemsJson)["food"] }
    val left = food.count { it != "吃光" }
    when {
        food.isEmpty() -> StatCard("食慾", "沒紀錄", "這 7 天", modifier)
        left == 0 -> StatCard("食慾", "正常", "${food.size} 天都吃完", modifier)
        else -> StatCard("食慾", "$left 天沒吃完", "共記 ${food.size} 天", modifier, if (d.trend.changes.any { it.key == "food" }) Coral else Brand)
    }
}

@Composable
private fun WeightCard(d: ReportData, modifier: Modifier) {
    val n = d.trend.numbers.getValue("weight")
    val latest = TrendCalc.numbersOf(d.current, "weight").lastOrNull()
    val note = when {
        latest == null -> "這 7 天"
        n.previous == null -> "上週沒紀錄"
        TrendCalc.fmt(latest) == TrendCalc.fmt(n.previous) -> "和上週一樣"
        else -> "上週 ${TrendCalc.fmt(n.previous)} 公斤"
    }
    StatCard("體重", latest?.let { "${TrendCalc.fmt(it)} 公斤" } ?: "沒紀錄", note, modifier, if (n.big) Coral else Brand)
}

@Composable
private fun UrineCard(d: ReportData, modifier: Modifier) {
    val n = d.trend.numbers.getValue("urine_clumps")
    if (n.current != null) {
        StatCard(
            "尿塊", "每天 ${TrendCalc.fmt(n.current)} 團",
            n.previous?.let { "上週 ${TrendCalc.fmt(it)} 團" } ?: "上週沒紀錄",
            modifier, if (n.big) Coral else Brand,
        )
    } else {
        val urine = d.current.mapNotNull { CareSpec.decode(it.itemsJson)["urine"] }
        val unusual = urine.count { it != "正常" }
        val value = when {
            urine.isEmpty() -> "沒紀錄"
            unusual == 0 -> "正常"
            else -> "$unusual 天不同"
        }
        StatCard("排尿", value, "這 7 天", modifier, if (d.trend.changes.any { it.key == "urine" }) Coral else Brand)
    }
}

@Composable
private fun DayReport(d: ReportData, onNavigate: (String) -> Unit) {
    val log = d.todayLog
    if (log == null) {
        WhiteCard { Text("今天還沒有紀錄。", color = Ink, fontSize = 16.sp) }
        PrimaryButton("記錄今天") { onNavigate(R.RECORD) }
        return
    }
    CareRedFlags.check(log).forEach { RedFlagBanner(it.title, it.guidance, it.source) }
    WhiteCard(padding = 16.dp) {
        Text("今天的重點", color = Ink, fontWeight = FontWeight.Black, fontSize = 17.sp)
        Text("和前 7 天比較", color = Sub, fontSize = 12.sp)
        if (d.todayLines.isEmpty()) {
            Text("今天記的項目和前幾天差不多。", color = Ink, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
        } else {
            d.todayLines.forEach { Text("・$it", color = Ink, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp)) }
        }
    }
    HealthNotice()
}

@Composable
private fun BotBubble(text: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        BotAvatar()
        Spacer(Modifier.width(8.dp))
        Text(
            text, color = Ink, fontSize = 15.sp, lineHeight = 23.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp))
                .background(Paper)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

private fun sourceLabel(source: String) = when (source) {
    VisitQuestion.SOURCE_REPORT -> "報告"
    VisitQuestion.SOURCE_DISCUSS -> "AI 討論"
    VisitQuestion.SOURCE_ORDER -> "醫囑"
    else -> "自己加"
}

@Composable
private fun InputBar(value: String, hint: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Paper).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        TextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(hint, color = Sub) },
            modifier = Modifier.weight(1f),
            maxLines = 3,
            shape = RoundedCornerShape(24.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Mint, unfocusedContainerColor = Mint,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = Ink, unfocusedTextColor = Ink,
            ),
        )
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onSend, modifier = Modifier.size(46.dp).clip(CircleShape).background(Sun)) {
            Icon(Icons.Default.ArrowUpward, contentDescription = "送出", tint = Ink)
        }
    }
}

/** 看診問題清單。 */
@Composable
fun QuestionsScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val vm: ReportViewModel = viewModel()
    val list by vm.questions.collectAsState()
    val name by vm.petName.collectAsState()
    val context = LocalContext.current
    var input by rememberSaveable { mutableStateOf("") }
    val add = { vm.addQuestion(input); input = "" }

    Column(Modifier.fillMaxSize().background(Mint).imePadding()) {
        GreenHeader(title = "看診問題清單", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("看診時打開這頁，一題一題問獸醫", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (list.isEmpty()) WhiteCard { Text("目前沒有問題。可以在下方輸入。", color = Sub) }
            list.forEach { q ->
                WhiteCard(padding = 8.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(q.done, onCheckedChange = { vm.toggle(q) }, colors = CheckboxDefaults.colors(checkedColor = Brand))
                        Column(Modifier.weight(1f)) {
                            Text(
                                q.text, color = if (q.done) Sub else Ink, fontSize = 15.sp, lineHeight = 22.sp,
                                textDecoration = if (q.done) TextDecoration.LineThrough else null,
                            )
                            Spacer(Modifier.height(4.dp))
                            SmallTag(sourceLabel(q.source))
                        }
                        IconButton(onClick = { vm.delete(q) }) {
                            Icon(Icons.Default.Delete, contentDescription = "刪除", tint = Sub)
                        }
                    }
                }
            }
            if (list.isNotEmpty()) {
                PrimaryButton("分享", icon = { Icon(Icons.Default.Share, contentDescription = null, tint = Sun) }) {
                    val text = "${name}的看診問題清單\n" +
                        list.mapIndexed { i, q -> "${i + 1}. ${q.text}${if (q.done) "（已問）" else ""}" }.joinToString("\n")
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, "分享看診問題"))
                }
            }
            PrimaryButton("和 AI 討論") { onNavigate(R.DISCUSS) }
            HealthNotice()
        }
        InputBar(input, "自己加一題", { input = it }, add)
    }
}

/** 和 AI 討論。 */
@Composable
fun DiscussScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val vm: ReportViewModel = viewModel()
    // 收集資料，讓提示詞帶得到本週紀錄
    val data by vm.data.collectAsState()
    val questions by vm.questions.collectAsState()
    var input by rememberSaveable { mutableStateOf("") }
    val ready = remember { vm.aiReady() }
    val listState = rememberLazyListState()
    val send = {
        if (input.isNotBlank() && !vm.thinking) { vm.send(input); input = "" }
    }

    LaunchedEffect(vm.messages.size, vm.thinking) {
        val count = listState.layoutInfo.totalItemsCount
        if (vm.messages.isNotEmpty() && count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(Modifier.fillMaxSize().background(Mint).imePadding()) {
        GreenHeader(
            title = "和 AI 討論",
            subtitle = data?.let { "一起整理要問獸醫的問題（${it.pet.name}）" } ?: "一起整理要問獸醫的問題",
            onBack = onBack,
            trailing = { BotAvatar() },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                BotBubble("想問什麼都可以輸入。我依照顧資料回答，並幫你整理要問獸醫的問題。")
            }
            if (!ready) {
                item {
                    WhiteCard {
                        Text("AI 目前不能使用。請到「雲端硬碟與 AI 設定」貼上金鑰，並同意使用 AI。", color = Ink, fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("前往設定") { onNavigate(R.SETTINGS) }
                    }
                }
            }
            items(vm.messages) { m ->
                when (m) {
                    is DiscussMsg.User -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            m.text, color = Paper, fontSize = 15.sp, lineHeight = 23.sp,
                            modifier = Modifier.widthIn(max = 280.dp)
                                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp))
                                .background(Brand).padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                    is DiscussMsg.Ai -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotBubble(m.text)
                        m.question?.let { q ->
                            val added = questions.any { it.text == q }
                            Text("要問獸醫的問題：$q", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            ChoiceChip(if (added) "已加入看診問題清單" else "加入看診問題清單", selected = !added) {
                                vm.addQuestion(q, VisitQuestion.SOURCE_DISCUSS)
                            }
                        }
                        HealthNotice()
                    }
                    is DiscussMsg.Flag -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RedFlagBanner(m.flag.title, m.flag.guidance, m.flag.source)
                        HealthNotice()
                    }
                    is DiscussMsg.Info -> BotBubble(m.text)
                }
            }
            if (vm.thinking) item { BotBubble("整理中，請稍候。") }
            item { Spacer(Modifier.height(4.dp)) }
        }
        InputBar(input, "輸入訊息", { input = it }, send)
    }
}

/** 紅燈單：全部項目。 */
@Composable
fun RedFlagListScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader(title = "紅燈單", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("碰到這些情況，請立刻聯絡獸醫或急診動物醫院", color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
            HealthNotice()
            CareRedFlags.all().forEach { RedFlagBanner(it.title, it.guidance, it.source) }
        }
    }
}
