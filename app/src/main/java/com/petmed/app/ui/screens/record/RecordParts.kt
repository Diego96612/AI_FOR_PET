package com.petmed.app.ui.screens.record

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petmed.app.care.Day
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.WheelColumn
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Sub
import java.util.Calendar

/** 子頁面共用外框：綠色頁首（返回鍵）加可捲動的內容。 */
@Composable
internal fun SubPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader(title = title, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}

/** 區塊小標題 */
@Composable
internal fun SectionTitle(text: String) {
    Text(text, color = Brand, fontWeight = FontWeight.Black, fontSize = 16.sp)
}

/** 刪除前先確認 */
@Composable
internal fun ConfirmDeleteDialog(what: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("刪除這筆資料") },
        text = { Text("$what\n刪除後無法復原。") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("刪除", color = Coral) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = Sub) } },
    )
}

/**
 * 日期滾輪，年份範圍可指定（回診與提醒需要選到明年）。日期格式 yyyy-MM-dd。
 */
@Composable
internal fun DateWheelDialog(
    initial: String,
    yearRange: IntRange,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val years = remember(yearRange) { yearRange.map { it.toString() } }
    var year by remember { mutableStateOf((initial.take(4).toIntOrNull() ?: yearRange.first).coerceIn(yearRange.first, yearRange.last)) }
    var month by remember { mutableStateOf(initial.drop(5).take(2).toIntOrNull() ?: 1) }
    var day by remember { mutableStateOf(initial.drop(8).take(2).toIntOrNull() ?: 1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("選擇日期") },
        text = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(Modifier.weight(2f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("年", fontSize = 12.sp, color = Sub)
                    WheelColumn(years, years.indexOf(year.toString()).coerceAtLeast(0), { year = years[it].toInt() })
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("月", fontSize = 12.sp, color = Sub)
                    WheelColumn((1..12).map { "%02d".format(it) }, month - 1, { month = it + 1 })
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("日", fontSize = 12.sp, color = Sub)
                    WheelColumn((1..31).map { "%02d".format(it) }, day - 1, { day = it + 1 })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val max = Calendar.getInstance(Day.TZ).apply { clear(); set(year, month - 1, 1) }
                    .getActualMaximum(Calendar.DAY_OF_MONTH)
                onConfirm("%04d-%02d-%02d".format(year, month, day.coerceAtMost(max)))
            }) { Text("確定", color = Brand) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = Sub) } },
    )
}

/** 今年（台灣時間） */
internal fun thisYear(): Int = Day.today().take(4).toInt()
