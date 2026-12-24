package com.petmed.app.ui.screens.orders

import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petmed.app.data.model.VetOrder
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.interview.OrderItem
import com.petmed.app.interview.OrderProtocol
import com.petmed.app.interview.PhotoStore
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.PhotoThumb
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.SmallTag
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.navigation.R
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.viewmodel.OrderViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun dateText(ms: Long) = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.TAIWAN).format(Date(ms))

/** 拍醫囑轉照顧表：拍照或選照片，列出每張醫囑。 */
@Composable
fun OrdersScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val vm: OrderViewModel = viewModel()
    val context = LocalContext.current
    val orders by vm.orders.collectAsState()
    val busy by vm.busy.collectAsState()
    val message by vm.message.collectAsState()
    val fallback by vm.fallback.collectAsState()
    val created by vm.created.collectAsState()
    var rawPath by rememberSaveable { mutableStateOf("") }
    val allowed = ConsentStore.granted(context, ConsentStore.CAMERA)

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val raw = rawPath.takeIf { it.isNotEmpty() }?.let { File(it) }
        rawPath = ""
        if (raw != null) if (ok) vm.fromCamera(raw) else raw.delete()
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.fromGallery(uri)
    }

    LaunchedEffect(created) {
        created?.let { vm.created.value = null; onNavigate(R.order(it)) }
    }

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("拍醫囑轉照顧表", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WhiteCard {
                Text("拍藥袋或處方單，AI 幫你轉成幾點、誰、做什麼", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                PrimaryButton("拍照", enabled = allowed && !busy) {
                    val f = vm.newCameraFile()
                    rawPath = f.absolutePath
                    runCatching { camera.launch(PhotoStore.uriFor(context, f)) }
                        .onFailure { vm.message.value = "這支手機找不到相機。" }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton("從相簿選", enabled = allowed && !busy) {
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                if (!allowed) Text("你沒有同意使用相機與相簿，所以不能拍照。", color = Coral, fontSize = 13.sp)
                if (!vm.aiOn()) {
                    TextButton(enabled = !busy, onClick = { vm.useDemo() }) { Text("用示範藥袋試試", color = Brand) }
                }
                if (busy) Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Brand, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("讀取照片中", color = Sub, fontSize = 13.sp)
                }
                message?.let { Text(it, color = Coral, fontSize = 13.sp) }
            }
            if (orders.isEmpty()) Text("還沒有醫囑。", color = Sub, fontSize = 14.sp)
            orders.forEach { o ->
                WhiteCard(Modifier.clickable { onNavigate(R.order(o.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dateText(o.createdAt), color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text(
                                OrderProtocol.parseStored(o.aiJson).map { it.what }.filter { it.isNotBlank() }
                                    .joinToString("、").ifBlank { "尚未填寫" },
                                color = Sub, fontSize = 13.sp
                            )
                        }
                        SmallTag(
                            if (o.status == VetOrder.STATUS_CONFIRMED) "已啟用" else "待確認",
                            color = if (o.status == VetOrder.STATUS_CONFIRMED) Brand else Coral
                        )
                    }
                }
            }
        }
    }

    fallback?.let { f ->
        AlertDialog(
            onDismissRequest = { vm.cancelFallback() },
            title = { Text("沒辦法自動轉寫") },
            text = { Text(f.reason) },
            confirmButton = { TextButton(onClick = { vm.useManual(f) }) { Text("手動輸入", color = Brand) } },
            dismissButton = { TextButton(onClick = { vm.useDemo(f) }) { Text("用示範藥袋試試", color = Brand) } }
        )
    }
}

/** 一張醫囑：原始照片、可編輯的照顧表、看不懂的地方、啟用。 */
@Composable
fun OrderDetailScreen(orderId: Long, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val vm: OrderViewModel = viewModel()
    val flow = remember(orderId) { vm.observeOrder(orderId) }
    val order by flow.collectAsState(initial = null)

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("照顧表", onBack = onBack)
        val o = order
        if (o == null) Text("找不到這張醫囑。", color = Sub, modifier = Modifier.padding(16.dp))
        else OrderBody(o, vm, onNavigate)
    }
}

@Composable
private fun OrderBody(order: VetOrder, vm: OrderViewModel, onNavigate: (String) -> Unit) {
    var items by remember(order.id) { mutableStateOf(OrderProtocol.parseStored(order.aiJson)) }
    var checked by rememberSaveable(order.id) { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(false) }
    val busy by vm.busy.collectAsState()
    val questionFlow = remember(order.petId) { vm.questions(order.petId) }
    val questions by questionFlow.collectAsState(initial = emptyList())
    val draft = order.status == VetOrder.STATUS_DRAFT
    val members = remember { vm.members() }

    fun update(next: List<OrderItem>) {
        items = next
        vm.saveDraft(order.id, next)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WhiteCard {
            Text("原始照片　${dateText(order.createdAt)}", color = Sub, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            if (order.photoPath.isBlank()) {
                Text("示範資料，沒有照片", color = Sub, fontSize = 14.sp)
            } else {
                PhotoThumb(
                    order.photoPath,
                    Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)).clickable { zoom = true },
                    maxEdge = 900, contentScale = ContentScale.Fit
                )
                Text("點照片可以放大", color = Sub, fontSize = 12.sp)
            }
        }

        items.forEachIndexed { i, item ->
            ItemEditor(
                item = item, members = members, enabled = draft,
                onChange = { new -> update(items.mapIndexed { j, x -> if (j == i) new else x }) },
                onRemove = { update(items.filterIndexed { j, _ -> j != i }) }
            )
        }
        if (draft) TextButton(onClick = { update(items + OrderItem()) }) { Text("＋ 新增一項", color = Brand) }
        HealthNotice()

        val unclear = order.unclear.lines().filter { it.isNotBlank() }
        if (unclear.isNotEmpty()) {
            WhiteCard {
                Text("看不懂的地方", color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
                unclear.forEach { text ->
                    val added = questions.any { it.text == text }
                    Spacer(Modifier.height(6.dp))
                    Text(text, color = Ink, fontSize = 14.sp)
                    TextButton(enabled = !added, onClick = { vm.addQuestion(order.petId, text) }) {
                        Text(if (added) "已在看診問題清單" else "加入看診問題清單", color = if (added) Sub else Brand)
                    }
                }
            }
        }

        if (draft) {
            val valid = items.any { it.what.isNotBlank() && it.times.isNotEmpty() }
            Row(Modifier.fillMaxWidth().clickable { checked = !checked }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked, onCheckedChange = { checked = it })
                Text("我已對照原始照片確認", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            if (!valid) Text("至少要有一項填好名稱和時間。", color = Sub, fontSize = 13.sp)
            else if (items.any { it.what.isBlank() || it.times.isEmpty() }) Text("沒有名稱或時間的項目不會建立提醒。", color = Sub, fontSize = 13.sp)
            PrimaryButton("啟用照顧表", enabled = checked && valid && !busy) { vm.activate(order.id, items) }
        } else {
            Text("照顧表已啟用，提醒會每天重複。療程結束後，請到提醒頁關閉。", color = Brand, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            PrimaryButton("查看提醒") { onNavigate(R.REMINDERS) }
        }
    }

    if (zoom) {
        Dialog(onDismissRequest = { zoom = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Ink).clickable { zoom = false }, contentAlignment = Alignment.Center) {
                PhotoThumb(order.photoPath, Modifier.fillMaxSize(), maxEdge = 1600, contentScale = ContentScale.Fit)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemEditor(
    item: OrderItem,
    members: List<String>,
    enabled: Boolean,
    onChange: (OrderItem) -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current

    fun pickTime(old: String?) {
        val parts = (old ?: "08:00").split(":")
        TimePickerDialog(context, { _, h, m ->
            val t = "%02d:%02d".format(h, m)
            onChange(item.copy(times = (item.times.filter { it != old } + t).distinct().sorted()))
        }, parts[0].toInt(), parts[1].toInt(), true).show()
    }

    WhiteCard {
        OutlinedTextField(
            value = item.what, onValueChange = { onChange(item.copy(what = it)) }, enabled = enabled,
            label = { Text("藥名或事項") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text("時間（建議時間，可修改）", color = Sub, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item.times.forEach { t ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChoiceChip(t, selected = true) { if (enabled) pickTime(t) }
                    if (enabled) TextButton(onClick = { onChange(item.copy(times = item.times - t)) }) {
                        Text("刪除", color = Sub, fontSize = 12.sp)
                    }
                }
            }
            if (enabled) ChoiceChip("＋ 時間", selected = false) { pickTime(null) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = item.days, onValueChange = { onChange(item.copy(days = it)) }, enabled = enabled,
            label = { Text("天數") }, modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        Text("負責的家人", color = Sub, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ChoiceChip("誰都可以", selected = item.who.isBlank()) { if (enabled) onChange(item.copy(who = "")) }
            members.forEach { m ->
                ChoiceChip(m, selected = item.who == m) { if (enabled) onChange(item.copy(who = m)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = item.note, onValueChange = { onChange(item.copy(note = it)) }, enabled = enabled,
            label = { Text("備註") }, modifier = Modifier.fillMaxWidth()
        )
        if (enabled) TextButton(onClick = onRemove) { Text("移除這一項", color = Coral) }
    }
}
