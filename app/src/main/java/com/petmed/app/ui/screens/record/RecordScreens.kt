package com.petmed.app.ui.screens.record

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petmed.app.care.CareRedFlags
import com.petmed.app.care.CareSpec
import com.petmed.app.care.Day
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.CareCheck
import com.petmed.app.data.model.CareLog
import com.petmed.app.data.model.MedicationRecord
import com.petmed.app.data.model.Pet
import com.petmed.app.data.repository.FamilyStore
import com.petmed.app.data.repository.Repo
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.HeaderPill
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.RedFlagBanner
import com.petmed.app.ui.components.SmallTag
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.navigation.R
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Leaf
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.Sub
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 紀錄分頁：今天的照顧（家人打勾）、18 項紀錄、快速入口。 */
@Composable
fun RecordScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val pet by remember { Repo.currentPet(context) }.collectAsState(initial = null)
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val today = Day.today()
    // picked 為 null 代表今天，跨日後自動跟著換
    val date = picked ?: today
    fun go(d: String) { picked = if (d >= today) null else d }

    val snackbar = remember { SnackbarHostState() }
    val scroll = rememberScrollState()

    Box(Modifier.fillMaxSize().background(Mint)) {
        Column(Modifier.fillMaxSize()) {
            GreenHeader(
                title = pet?.let { "${it.name}的紀錄" } ?: "紀錄",
                below = {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderPill("◀", onClick = { go(Day.ago(1, date)) })
                        Text(Day.pretty(date), color = Paper, fontWeight = FontWeight.Black, fontSize = 17.sp)
                        if (date < today) HeaderPill("▶", onClick = { go(Day.ago(-1, date)) })
                        else Text("今天", color = Paper.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                },
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val p = pet
                if (p == null) {
                    WhiteCard {
                        Text("尚未建立寵物資料。", color = Ink, fontSize = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("建立寵物資料") { onNavigate(R.PROFILE) }
                    }
                } else {
                    DayContent(p, date, snackbar, onSavedWithFlag = { scroll.animateScrollTo(0) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("提醒" to R.REMINDERS, "回診" to R.APPOINTMENTS, "支出" to R.EXPENSES, "體檢" to R.CHECKUPS)
                        .forEach { (text, route) ->
                            ChoiceChip(text, selected = false, modifier = Modifier.weight(1f)) { onNavigate(route) }
                        }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

/** 某一隻寵物某一天的內容 */
@Composable
private fun DayContent(pet: Pet, date: String, snackbar: SnackbarHostState, onSavedWithFlag: suspend () -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var stored by remember(pet.id, date) { mutableStateOf<CareLog?>(null) }
    var values by remember(pet.id, date) { mutableStateOf(emptyMap<String, String>()) }
    LaunchedEffect(pet.id, date) {
        db.recordDao().observeLog(pet.id, date).distinctUntilChanged().collect { log ->
            stored = log
            values = log?.let { CareSpec.decode(it.itemsJson) } ?: emptyMap()
        }
    }

    CareRedFlags.check(stored).forEach { RedFlagBanner(it.title, it.guidance, it.source) }

    TodayCare(pet, date, snackbar)

    SectionTitle("18 項紀錄")
    CareSpec.items.groupBy { it.group }.forEach { (group, items) ->
        var open by rememberSaveable(group) { mutableStateOf(group == CareSpec.GROUP_BASIC) }
        WhiteCard {
            Row(
                Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(group, color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.weight(1f))
                val filled = items.count { item -> item.fields.any { !values[it.key].isNullOrBlank() } }
                SmallTag("已填 $filled/${items.size}")
                Text(if (open) "  ▲" else "  ▼", color = Brand, fontSize = 12.sp)
            }
            if (open) items.forEach { item ->
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Mint)
                Text(item.title, color = Brand, fontWeight = FontWeight.Black, fontSize = 15.sp)
                item.fields.forEach { field ->
                    FieldInput(field, showLabel = field.label != item.title, value = values[field.key].orEmpty()) { v ->
                        values = if (v.isBlank()) values - field.key else values + (field.key to v)
                    }
                }
            }
        }
    }

    PrimaryButton("儲存紀錄") {
        scope.launch {
            val old = db.recordDao().getLog(pet.id, date)
            if (old == null && values.isEmpty()) {
                snackbar.showSnackbar("還沒有填寫任何項目")
                return@launch
            }
            // 保留這個畫面沒有的欄位，只覆蓋 18 項
            val known = CareSpec.fields.map { it.key }.toSet()
            val merged = (old?.let { CareSpec.decode(it.itemsJson) } ?: emptyMap()).filterKeys { it !in known } + values
            val log = CareLog(
                id = old?.id ?: 0, petId = pet.id, date = date,
                itemsJson = CareSpec.encode(merged), note = old?.note.orEmpty(),
                updatedBy = FamilyStore.myName(context), updatedAt = System.currentTimeMillis(),
            )
            db.recordDao().upsertLog(log)
            // 點數只在記錄當天時給
            val got = date == Day.today() && Repo.award(context, "task:$date:record", "完成每日紀錄", 30)
            Repo.changed(context)
            if (CareRedFlags.check(log).isNotEmpty()) onSavedWithFlag()
            snackbar.showSnackbar(if (got) "已儲存，得到 30 點" else "已儲存，這次沒有新增點數")
        }
    }
    stored?.takeIf { it.updatedBy.isNotBlank() }?.let {
        Text("最後儲存：${it.updatedBy} ${stamp(it.updatedAt, "M/d HH:mm")}", color = Sub, fontSize = 12.sp)
    }
    HealthNotice()
}

/** 一個欄位的輸入元件 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldInput(field: CareSpec.Field, showLabel: Boolean, value: String, onChange: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        if (field.kind == CareSpec.Kind.NUMBER) {
            OutlinedTextField(
                value = value,
                onValueChange = { s ->
                    if (s.length <= 6 && s.count { it == '.' } <= 1 && s.all { it.isDigit() || it == '.' }) onChange(s)
                },
                label = { Text(field.label) },
                suffix = { Text(field.unit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            return@Column
        }
        if (showLabel) Text(field.label, color = Sub, fontSize = 12.sp)
        val chosen = value.split(CareSpec.SEP).filter { it.isNotBlank() }.toSet()
        FlowRow(
            Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            field.options.forEach { option ->
                ChoiceChip(option, selected = option in chosen) {
                    val next = when {
                        option in chosen -> chosen - option
                        field.kind == CareSpec.Kind.SINGLE -> setOf(option)
                        // 「正常」和其他選項互斥
                        option == field.normal -> setOf(option)
                        else -> chosen - setOfNotNull(field.normal) + option
                    }
                    onChange(field.options.filter { it in next }.joinToString(CareSpec.SEP))
                }
            }
        }
    }
}

/** 當天的餵食、用藥提醒與家人打勾 */
@Composable
private fun TodayCare(pet: Pet, date: String, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()
    val reminders by remember { db.medicationRecordDao().getAll() }.collectAsState(initial = emptyList())
    val checks by remember(pet.id, date) { db.recordDao().observeChecks(pet.id, date) }.collectAsState(initial = emptyList())
    val me = FamilyStore.myName(context)

    // Calendar.DAY_OF_WEEK：1=日 … 7=六
    val weekday = "日一二三四五六".indexOf(Day.weekday(date)) + 1
    val list = reminders.filter { r ->
        r.petId == pet.id && r.isRepeat && r.isRepeatActive &&
            weekday.toString() in r.repeatDays.split(",").map { it.trim() }
    }.sortedBy { it.repeatTime }

    SectionTitle(if (date == Day.today()) "今天的照顧" else "${Day.pretty(date)}的照顧")
    WhiteCard {
        if (list.isEmpty()) {
            Text("這天沒有提醒。可以到「提醒」新增。", color = Sub, fontSize = 14.sp)
        }
        list.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(Modifier.padding(vertical = 6.dp), color = Mint)
            val isFeed = r.kind == MedicationRecord.KIND_FEED
            val key = if (isFeed) "feed:${r.medicationName}" else "med:${r.id}:${r.repeatTime}"
            val check = checks.firstOrNull { it.taskKey == key }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(r.repeatTime, color = Brand, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.padding(end = 10.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.medicationName, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        (if (isFeed) "餵食" else "用藥") + "・負責：" + r.assignee.ifBlank { "誰都可以" },
                        color = Sub, fontSize = 12.sp,
                    )
                    if (check != null) {
                        val late = Day.of(check.doneAt) != date
                        val time = stamp(check.doneAt, if (late) "M/d HH:mm" else "HH:mm")
                        Text(
                            "已由 ${check.doneBy} $time " + if (late) "補登" else "完成",
                            color = Brand, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
                when {
                    check == null -> ActionPill("打勾", Brand, Paper) {
                        scope.launch {
                            db.recordDao().upsertCheck(
                                CareCheck(petId = pet.id, date = date, taskKey = key, label = r.medicationName, doneBy = me)
                            )
                            val got = isFeed && date == Day.today() &&
                                Repo.award(context, "task:$date:feed", "餵食打勾", 20)
                            Repo.changed(context)
                            if (got) snackbar.showSnackbar("已打勾，得到 20 點")
                        }
                    }
                    check.doneBy == me -> ActionPill("取消", Mint, Ink) {
                        scope.launch {
                            db.recordDao().deleteCheck(pet.id, date, key)
                            Repo.changed(context)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (bg == Mint) Leaf.copy(alpha = 0.35f) else bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text, color = fg, fontWeight = FontWeight.Black, fontSize = 14.sp)
    }
}

private fun stamp(ms: Long, pattern: String): String =
    SimpleDateFormat(pattern, Locale.TAIWAN).apply { timeZone = Day.TZ }.format(Date(ms))
