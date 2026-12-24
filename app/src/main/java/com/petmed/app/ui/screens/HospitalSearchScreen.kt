package com.petmed.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petmed.app.data.model.Hospital
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.viewmodel.HospitalViewModel

/** 附近醫院：示意版只列士林區，可撥電話、開地圖。 */
@Composable
fun HospitalSearchScreen(
    onBack: () -> Unit = {},
    hospitalViewModel: HospitalViewModel = viewModel()
) {
    var query by rememberSaveable { mutableStateOf("") }
    val hospitals by hospitalViewModel.hospitals.collectAsState()
    val isLoading by hospitalViewModel.isLoading.collectAsState()
    val error by hospitalViewModel.error.collectAsState()
    val context = LocalContext.current
    val filtered = hospitals.filter { query.isBlank() || it.name.contains(query) || it.address.contains(query) }

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("附近醫院（士林區，示意）", onBack = onBack)
        LazyColumn(
            Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("醫院名稱或路名") }, singleLine = true
                )
                Text("資料來源：臺北市資料大平臺。看診時間請先打電話確認。", color = Sub, fontSize = 12.sp)
            }
            when {
                isLoading -> item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Brand)
                    }
                }
                error != null -> item {
                    WhiteCard {
                        Text(error.orEmpty(), color = Ink, fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("重新載入") { hospitalViewModel.fetchHospitals() }
                    }
                }
                filtered.isEmpty() -> item { Text("找不到符合的醫院。", color = Sub, fontSize = 14.sp) }
                else -> items(filtered, key = { it.id }) { HospitalCard(context, it) }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HospitalCard(context: Context, hospital: Hospital) {
    // 開放資料的臺北市市話沒有區碼
    val phone = if (hospital.phone.length == 8 && !hospital.phone.startsWith("0")) "02${hospital.phone}" else hospital.phone
    WhiteCard {
        Text(hospital.name, color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
        Text(hospital.address, color = Sub, fontSize = 13.sp)
        Text(phone, color = Sub, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("撥電話", selected = true) {
                open(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
            }
            ChoiceChip("開地圖", selected = false) {
                open(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode("臺北市${hospital.address} ${hospital.name}"))))
            }
        }
    }
}

private fun open(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "這支手機沒有可以開啟的 App。", Toast.LENGTH_SHORT).show() }
}
