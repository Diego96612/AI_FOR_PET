package com.petmed.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petmed.app.care.Day
import com.petmed.app.data.model.MedicationRecord
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.data.repository.FamilyStore
import com.petmed.app.data.repository.Repo
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.SmallTag
import com.petmed.app.ui.components.WheelTimePicker
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.screens.record.ConfirmDeleteDialog
import com.petmed.app.ui.screens.record.DateWheelDialog
import com.petmed.app.ui.screens.record.thisYear
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.viewmodel.MedicationViewModel

private val DAY_NAMES = listOf("日", "一", "二", "三", "四", "五", "六")

private fun kindName(kind: String) = if (kind == MedicationRecord.KIND_FEED) "餵食" else "用藥"

/** 用藥、餵食提醒（目前寵物） */
@Composable
fun MedicationRecordScreen(
    onBack: () -> Unit = {},
    medicationViewModel: MedicationViewModel = viewModel()
) {
    val context = LocalContext.current
    val all by medicationViewModel.records.collectAsState()
    val pet by remember { Repo.currentPet(context) }.collectAsState(initial = null)
    // petId 0 是舊版沒有指定寵物的提醒，一併列出以免找不到
    val records = all.filter { it.petId == (pet?.id ?: -1) || it.petId == 0 }
        .sortedBy { if (it.isRepeat) it.repeatTime else it.dateTime }
    val notifyAgreed = ConsentStore.granted(context, ConsentStore.NOTIFY)

    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MedicationRecord?>(null) }
    var deleting by remember { mutableStateOf<MedicationRecord?>(null) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("用藥、餵食提醒", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!notifyAgreed) {
                Text("尚未同意通知，提醒只顯示在 App 內，不會跳出通知。", color = Sub, fontSize = 13.sp)
            }
            PrimaryButton("新增提醒", enabled = pet != null) {
                if (notifyAgreed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                adding = true
            }
            if (records.isEmpty()) Text("還沒有提醒。", color = Sub, fontSize = 14.sp)
            records.forEach { r ->
                ReminderCard(
                    r,
                    onToggle = { medicationViewModel.toggleRepeatActive(r, it) },
                    onDone = { medicationViewModel.update(r.copy(isCompleted = !r.isCompleted)) },
                    onEdit = { editing = r },
                    onDelete = { deleting = r },
                )
            }
            HealthNotice()
        }
    }

    val petId = pet?.id
    if (adding && petId != null) {
        ReminderDialog(existing = null, petId = petId, onDismiss = { adding = false }) {
            medicationViewModel.insert(it)
            adding = false
        }
    }
    editing?.let { old ->
        ReminderDialog(existing = old, petId = old.petId, onDismiss = { editing = null }) {
            medicationViewModel.editRecord(old, it)
            editing = null
        }
    }
    deleting?.let { r ->
        ConfirmDeleteDialog(r.medicationName, onDismiss = { deleting = null }, onConfirm = {
            medicationViewModel.delete(r)
            deleting = null
        })
    }
}

@Composable
private fun ReminderCard(
    r: MedicationRecord,
    onToggle: (Boolean) -> Unit,
    onDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    WhiteCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SmallTag(kindName(r.kind), color = Brand)
                    if (r.orderId > 0) SmallTag("來自醫囑", color = Ink)
                }
                Text(r.medicationName, color = Ink, fontWeight = FontWeight.Black, fontSize = 17.sp)
                val time = if (r.isRepeat) {
                    val days = r.repeatDays.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }
                    (if (days.size == 7) "每天" else days.joinToString(" ") { "週${DAY_NAMES[it - 1]}" }) + "  " + r.repeatTime
                } else r.dateTime
                Text(time, color = Brand, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("負責：${r.assignee.ifBlank { "誰都可以" }}", color = Sub, fontSize = 12.sp)
                if (r.notes.isNotBlank()) Text(r.notes, color = Sub, fontSize = 12.sp)
            }
            if (r.isRepeat) {
                Switch(
                    checked = r.isRepeatActive,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!r.isRepeat) {
                TextButton(onClick = onDone) { Text(if (r.isCompleted) "取消完成" else "標記完成", color = Brand) }
            }
            TextButton(onClick = onEdit) { Text("編輯", color = Brand) }
            TextButton(onClick = onDelete) { Text("刪除", color = Sub) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderDialog(
    existing: MedicationRecord?,
    petId: Int,
    onDismiss: () -> Unit,
    onConfirm: (MedicationRecord) -> Unit,
) {
    val context = LocalContext.current
    var kind by remember { mutableStateOf(existing?.kind ?: MedicationRecord.KIND_MED) }
    var name by remember { mutableStateOf(existing?.medicationName ?: "") }
    var assignee by remember { mutableStateOf(existing?.assignee ?: "") }
    var isRepeat by remember { mutableStateOf(existing?.isRepeat ?: true) }
    var days by remember {
        mutableStateOf(
            existing?.repeatDays?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet()
                ?.takeIf { it.isNotEmpty() } ?: (1..7).toSet()
        )
    }
    val oldTime = (if (existing?.isRepeat == true) existing.repeatTime else existing?.dateTime?.drop(11))?.split(":")
    var hour by remember { mutableStateOf(oldTime?.getOrNull(0)?.toIntOrNull() ?: 8) }
    var minute by remember { mutableStateOf(oldTime?.getOrNull(1)?.toIntOrNull() ?: 0) }
    var date by remember { mutableStateOf(existing?.dateTime?.take(10)?.ifBlank { null } ?: Day.today()) }
    var pickingDate by remember { mutableStateOf(false) }

    val members = remember {
        (listOf("") + FamilyStore.myName(context) + FamilyStore.members(context) + (existing?.assignee ?: "")).distinct()
    }
    val canSave = name.isNotBlank() && (!isRepeat || days.isNotEmpty())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "新增提醒" else "編輯提醒") },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(MedicationRecord.KIND_MED, MedicationRecord.KIND_FEED).forEach { k ->
                        ChoiceChip(kindName(k), selected = kind == k) { kind = k }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (kind == MedicationRecord.KIND_FEED) "餐別名稱" else "藥名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("負責的家人", color = Sub, fontSize = 12.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.forEach { m ->
                        ChoiceChip(m.ifBlank { "誰都可以" }, selected = assignee == m) { assignee = m }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("重複提醒", color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = isRepeat,
                        onCheckedChange = { isRepeat = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Brand),
                    )
                }
                if (isRepeat) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAY_NAMES.forEachIndexed { i, label ->
                            val d = i + 1
                            ChoiceChip(label, selected = d in days) { days = if (d in days) days - d else days + d }
                        }
                    }
                    if (days.isEmpty()) Text("請至少選一天", color = Coral, fontSize = 12.sp)
                } else {
                    Text(
                        "日期：$date　更改",
                        color = Brand, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().clickable { pickingDate = true }.padding(vertical = 4.dp),
                    )
                }
                WheelTimePicker(initialHour = hour, initialMinute = minute, onTimeChange = { h, m -> hour = h; minute = m })
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = {
                val time = "%02d:%02d".format(hour, minute)
                // 用 copy 保留醫囑編號、備註等欄位
                val base = existing ?: MedicationRecord(medicationName = "", petId = petId)
                onConfirm(
                    base.copy(
                        medicationName = name.trim(),
                        kind = kind,
                        assignee = assignee,
                        petId = petId,
                        isRepeat = isRepeat,
                        dateTime = if (isRepeat) "" else "$date $time",
                        repeatDays = if (isRepeat) days.sorted().joinToString(",") else "",
                        repeatTime = if (isRepeat) time else "",
                    )
                )
            }) { Text("儲存", color = if (canSave) Brand else Sub) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = Sub) } },
    )

    if (pickingDate) {
        DateWheelDialog(date, thisYear()..thisYear() + 2, onDismiss = { pickingDate = false }, onConfirm = {
            date = it
            pickingDate = false
        })
    }
}
