package com.petmed.app.ui.screens.record

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petmed.app.care.Day
import com.petmed.app.data.database.AppDatabase
import com.petmed.app.data.model.Appointment
import com.petmed.app.data.model.Checkup
import com.petmed.app.data.model.Expense
import com.petmed.app.data.model.Pet
import com.petmed.app.data.repository.Repo
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.SmallTag
import com.petmed.app.ui.components.WheelTimePicker
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Sub
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EXPENSE_CATEGORIES = listOf("飼料", "醫療", "用品", "美容", "其他")

/** 支出紀錄 */
@Composable
fun ExpensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.getInstance(context).recordDao() }
    val scope = rememberCoroutineScope()
    val pet by remember { Repo.currentPet(context) }.collectAsState(initial = null)
    val list by remember(pet?.id) { pet?.let { dao.observeExpenses(it.id) } ?: flowOf(emptyList()) }
        .collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Expense?>(null) }
    val month = Day.today().take(7)

    SubPage("支出紀錄", onBack) {
        WhiteCard {
            Text("本月合計", color = Sub, fontSize = 12.sp)
            Text(
                "%,d 元".format(list.filter { it.date.startsWith(month) }.sumOf { it.amount }),
                color = Brand, fontWeight = FontWeight.Black, fontSize = 32.sp,
            )
        }
        PrimaryButton("新增支出", enabled = pet != null) { adding = true }
        if (list.isEmpty()) EmptyHint("還沒有支出紀錄。")
        list.forEach { e ->
            WhiteCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Day.pretty(e.date), color = Sub, fontSize = 13.sp)
                    SmallTag(e.category, color = Brand)
                    Text("%,d 元".format(e.amount), color = Ink, fontWeight = FontWeight.Black, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    DeleteText { deleting = e }
                }
                if (e.note.isNotBlank()) Text(e.note, color = Ink, fontSize = 14.sp)
            }
        }
    }

    val p = pet
    if (adding && p != null) ExpenseDialog(p, onDismiss = { adding = false }) { e ->
        adding = false
        scope.launch { dao.upsertExpense(e); Repo.changed(context) }
    }
    deleting?.let { e ->
        ConfirmDeleteDialog("${e.category} ${e.amount} 元", onDismiss = { deleting = null }, onConfirm = {
            deleting = null
            scope.launch { dao.deleteExpense(e); Repo.changed(context) }
        })
    }
}

@Composable
private fun ExpenseDialog(pet: Pet, onDismiss: () -> Unit, onSave: (Expense) -> Unit) {
    var date by remember { mutableStateOf(Day.today()) }
    var category by remember { mutableStateOf(EXPENSE_CATEGORIES.first()) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val value = amount.toIntOrNull()

    FormDialog("新增支出", canSave = value != null && value > 0, onDismiss = onDismiss, onSave = {
        onSave(Expense(petId = pet.id, date = date, category = category, amount = value ?: 0, note = note.trim()))
    }) {
        PastDateField(date) { date = it }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EXPENSE_CATEGORIES.forEach { c -> ChoiceChip(c, selected = c == category) { category = c } }
        }
        OutlinedTextField(
            value = amount,
            onValueChange = { s -> if (s.length <= 7 && s.all { it.isDigit() }) amount = s },
            label = { Text("金額") }, suffix = { Text("元") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        TextInput(note, "備註（選填）") { note = it }
    }
}

/** 體檢紀錄 */
@Composable
fun CheckupsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.getInstance(context).recordDao() }
    val scope = rememberCoroutineScope()
    val pet by remember { Repo.currentPet(context) }.collectAsState(initial = null)
    val list by remember(pet?.id) { pet?.let { dao.observeCheckups(it.id) } ?: flowOf(emptyList()) }
        .collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Checkup?>(null) }

    SubPage("體檢紀錄", onBack) {
        Text("App 只記錄，不解讀檢查結果", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        PrimaryButton("新增體檢紀錄", enabled = pet != null) { adding = true }
        if (list.isEmpty()) EmptyHint("還沒有體檢紀錄。")
        list.forEach { c ->
            WhiteCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(Day.pretty(c.date), color = Sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    DeleteText { deleting = c }
                }
                Text("${c.item}：${c.result}", color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
                if (c.hospital.isNotBlank()) Text(c.hospital, color = Sub, fontSize = 13.sp)
                if (c.note.isNotBlank()) Text(c.note, color = Ink, fontSize = 14.sp)
            }
        }
        HealthNotice()
    }

    val p = pet
    if (adding && p != null) CheckupDialog(p, onDismiss = { adding = false }) { c ->
        adding = false
        scope.launch { dao.upsertCheckup(c); Repo.changed(context) }
    }
    deleting?.let { c ->
        ConfirmDeleteDialog("${Day.pretty(c.date)} ${c.item}", onDismiss = { deleting = null }, onConfirm = {
            deleting = null
            scope.launch { dao.deleteCheckup(c); Repo.changed(context) }
        })
    }
}

@Composable
private fun CheckupDialog(pet: Pet, onDismiss: () -> Unit, onSave: (Checkup) -> Unit) {
    var date by remember { mutableStateOf(Day.today()) }
    var item by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var hospital by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    FormDialog("新增體檢紀錄", canSave = item.isNotBlank() && result.isNotBlank(), onDismiss = onDismiss, onSave = {
        onSave(Checkup(petId = pet.id, date = date, item = item.trim(), result = result.trim(), hospital = hospital.trim(), note = note.trim()))
    }) {
        PastDateField(date) { date = it }
        TextInput(item, "項目") { item = it }
        TextInput(result, "結果") { result = it }
        TextInput(hospital, "醫院（選填）") { hospital = it }
        TextInput(note, "備註（選填）") { note = it }
    }
}

/** 回診提醒 */
@Composable
fun AppointmentsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.getInstance(context).recordDao() }
    val scope = rememberCoroutineScope()
    val pet by remember { Repo.currentPet(context) }.collectAsState(initial = null)
    val list by remember(pet?.id) { pet?.let { dao.observeAppointments(it.id) } ?: flowOf(emptyList()) }
        .collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Appointment?>(null) }
    val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = Day.TZ }.format(Date())

    fun save(a: Appointment) {
        scope.launch { dao.upsertAppointment(a); Repo.changed(context) }
    }

    SubPage("回診提醒", onBack) {
        PrimaryButton("新增回診", enabled = pet != null) { adding = true }
        listOf("即將到來" to list.filter { !it.done }, "已完成" to list.filter { it.done }.reversed())
            .forEach { (title, group) ->
                SectionTitle(title)
                if (group.isEmpty()) EmptyHint("目前沒有資料。")
                group.forEach { a ->
                    WhiteCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${Day.pretty(a.dateTime.take(10))} ${a.dateTime.drop(11)}",
                                color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp,
                            )
                            if (!a.done && a.dateTime < now) SmallTag("時間已過", color = Coral)
                        }
                        if (a.hospital.isNotBlank()) Text(a.hospital, color = Ink, fontSize = 14.sp)
                        if (a.purpose.isNotBlank()) Text(a.purpose, color = Sub, fontSize = 13.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { save(a.copy(done = !a.done)) }) {
                                Text(if (a.done) "改回未完成" else "標記完成", color = Brand, fontWeight = FontWeight.Bold)
                            }
                            DeleteText { deleting = a }
                        }
                    }
                }
            }
    }

    val p = pet
    if (adding && p != null) AppointmentDialog(p, onDismiss = { adding = false }) { a ->
        adding = false
        save(a)
    }
    deleting?.let { a ->
        ConfirmDeleteDialog("${a.dateTime} ${a.hospital}", onDismiss = { deleting = null }, onConfirm = {
            deleting = null
            scope.launch { dao.deleteAppointment(a); Repo.changed(context) }
        })
    }
}

@Composable
private fun AppointmentDialog(pet: Pet, onDismiss: () -> Unit, onSave: (Appointment) -> Unit) {
    var date by remember { mutableStateOf(Day.today()) }
    var hour by remember { mutableStateOf(10) }
    var minute by remember { mutableStateOf(0) }
    var hospital by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }

    FormDialog("新增回診", canSave = hospital.isNotBlank() || purpose.isNotBlank(), onDismiss = onDismiss, onSave = {
        onSave(
            Appointment(petId = pet.id, dateTime = "$date %02d:%02d".format(hour, minute), hospital = hospital.trim(), purpose = purpose.trim())
        )
    }) {
        DateLine(date) { picking = true }
        WheelTimePicker(initialHour = hour, initialMinute = minute, onTimeChange = { h, m -> hour = h; minute = m })
        TextInput(hospital, "醫院") { hospital = it }
        TextInput(purpose, "目的") { purpose = it }
    }
    if (picking) DateWheelDialog(date, thisYear()..thisYear() + 2, onDismiss = { picking = false }, onConfirm = {
        date = it
        picking = false
    })
}

// ───────────── 共用小元件 ─────────────

@Composable
private fun EmptyHint(text: String) {
    Text(text, color = Sub, fontSize = 14.sp)
}

@Composable
private fun DeleteText(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text("刪除", color = Sub, fontSize = 13.sp) }
}

@Composable
private fun TextInput(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun DateLine(date: String, onClick: () -> Unit) {
    Text(
        "日期：${date.take(4)}/${Day.pretty(date)}　更改",
        color = Brand, fontWeight = FontWeight.Bold, fontSize = 15.sp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    )
}

/** 支出、體檢的日期：不能選未來 */
@Composable
private fun PastDateField(date: String, onChange: (String) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    DateLine(date) { picking = true }
    if (picking) DateWheelDialog(date, 2000..thisYear(), onDismiss = { picking = false }, onConfirm = {
        onChange(minOf(it, Day.today()))
        picking = false
    })
}

@Composable
private fun FormDialog(
    title: String,
    canSave: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) { content() }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = canSave) { Text("儲存", color = if (canSave) Brand else Sub) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = Sub) } },
    )
}
