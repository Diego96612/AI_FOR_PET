package com.petmed.app.ui.screens.settings

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.data.repository.DemoSeeder
import com.petmed.app.data.repository.DemoStore
import com.petmed.app.data.repository.FamilyStore
import com.petmed.app.interview.AiAssist
import com.petmed.app.interview.AiKeyStore
import com.petmed.app.interview.AiProvider
import com.petmed.app.sync.DriveAuth
import com.petmed.app.sync.DriveSync
import com.petmed.app.ui.components.BotAvatar
import com.petmed.app.ui.components.CatFace
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.DEMO_NOTICE
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.OFFICIAL_NOTICE
import com.petmed.app.ui.components.PrimaryButton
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ───────────────────────── 第一次開啟：同意清單 ─────────────────────────

@Composable
fun ConsentScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val checked = remember { mutableStateMapOf<String, Boolean>().apply { ConsentStore.items.forEach { put(it.key, false) } } }
    var busy by remember { mutableStateOf(false) }
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val ready = ConsentStore.items.filter { it.required }.all { checked[it.key] == true }

    Column(Modifier.fillMaxSize().background(Mint)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)).background(Brand)
                .statusBarsPadding().padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CatFace(Modifier.size(56.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("歡迎使用 AI照顧日記", color = Paper, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    Text("開始之前，請先看過下面 6 項", color = Paper.copy(alpha = 0.85f), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                DEMO_NOTICE, color = Ink, fontWeight = FontWeight.Black, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(Sun).padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ConsentStore.items.forEach { item ->
                val on = checked[item.key] == true
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Paper)
                        .border(2.dp, if (on) Sun else Paper, RoundedCornerShape(18.dp))
                        .clickable { checked[item.key] = !on }.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(on, onCheckedChange = { checked[item.key] = it },
                        colors = CheckboxDefaults.colors(checkedColor = Brand, checkmarkColor = Paper))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(6.dp))
                            SmallTag(if (item.required) "必要" else "選填", color = if (item.required) Coral else Sub)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(item.detail, color = Sub, fontSize = 12.5.sp, lineHeight = 18.sp)
                    }
                }
            }
            TextButton(onClick = { ConsentStore.items.forEach { checked[it.key] = true } }) {
                Text("全部同意", color = Brand, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.background(Paper).navigationBarsPadding().padding(16.dp)) {
            if (!ready) Text("必要的兩項都勾選後才能開始。", color = Coral, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
            PrimaryButton(if (busy) "準備示範資料中…" else "同意並開始", enabled = ready && !busy) {
                busy = true
                ConsentStore.save(context, checked.toMap())
                if (checked[ConsentStore.NOTIFY] == true && Build.VERSION.SDK_INT >= 33) {
                    notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                scope.launch {
                    withContext(Dispatchers.IO) { DemoSeeder.seedIfEmpty(context) }
                    onDone()
                }
            }
        }
    }
}

// ───────────────────────── 設定：雲端硬碟、家人、AI、示範資料 ─────────────────────────

@Composable
fun SettingsScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by DriveSync.status.collectAsState()
    var email by remember { mutableStateOf(DriveAuth.accountEmail(context)) }
    var me by remember { mutableStateOf(FamilyStore.myName(context)) }
    var message by remember { mutableStateOf<String?>(null) }
    var shareTo by remember { mutableStateOf("chou89130pq@gmail.com") }
    var confirmClear by remember { mutableStateOf(false) }

    fun afterAuthorized() {
        scope.launch {
            message = DriveSync.syncNow(context)
            me = FamilyStore.myName(context)
        }
    }

    val authLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK && DriveAuth.tokenFromResult(context, r.data) != null) afterAuthorized()
        else message = "沒有完成 Google 授權。"
    }

    fun authorize() {
        scope.launch {
            when (val o = DriveAuth.authorize(context)) {
                is DriveAuth.Outcome.Token -> afterAuthorized()
                is DriveAuth.Outcome.NeedsConsent -> authLauncher.launch(IntentSenderRequest.Builder(o.intent).build())
                is DriveAuth.Outcome.Failed -> message = o.message
            }
        }
    }

    val accountPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val name = r.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (r.resultCode == Activity.RESULT_OK && !name.isNullOrBlank()) {
            DriveAuth.setAccountEmail(context, name)
            email = name
            authorize()
        }
    }

    var aiKey by remember { mutableStateOf(AiKeyStore.savedKey(context, AiProvider.GEMINI)) }
    var aiModel by remember { mutableStateOf(AiKeyStore.savedModel(context, AiProvider.GEMINI)) }
    var aiResult by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("雲端硬碟與 AI 設定", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WhiteCard {
                Title("Google 帳號與雲端硬碟")
                Body(if (email.isBlank()) "還沒登入。登入後，紀錄會備份到你的雲端硬碟「${DriveSync.rootName(context)}」，每天一個資料夾。"
                     else "目前帳號：$email\n名稱：$me")
                Spacer(Modifier.height(4.dp))
                Body("同步狀態：$status")
                Spacer(Modifier.height(10.dp))
                PrimaryButton(if (email.isBlank()) "選擇 Google 帳號並登入" else "切換帳號") {
                    accountPicker.launch(AccountManager.newChooseAccountIntent(null, null, arrayOf("com.google"), null, null, null, null))
                }
                Spacer(Modifier.height(8.dp))
                OutlineButton("立即同步") { scope.launch { message = DriveSync.syncNow(context) } }
            }
            WhiteCard {
                Title("家人共用")
                Body("把資料夾分享給家人，全家看得到同一隻寵物的紀錄，誰餵過、幾點餵的都看得到，避免重複餵藥。名稱用各自的 Google 名稱。")
                val members = FamilyStore.members(context)
                if (members.isNotEmpty()) Body("家人：" + members.joinToString("、"))
                val shared = FamilyStore.sharedWith(context)
                if (shared.isNotEmpty()) Body("已分享給：" + shared.joinToString("、"))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(shareTo, { shareTo = it.trim() }, label = { Text("家人的 Gmail") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlineButton("分享資料夾給這位家人") { scope.launch { message = DriveSync.shareWith(context, shareTo) } }
            }
            WhiteCard {
                Title("AI（Gemini）")
                if (!ConsentStore.granted(context, ConsentStore.AI)) {
                    Text("你沒有同意把資料送給 AI，所以 AI 功能目前關閉。", color = Coral, fontSize = 13.sp)
                    OutlineButton("改為同意") {
                        ConsentStore.save(context, ConsentStore.items.associate { it.key to ConsentStore.granted(context, it.key) } + (ConsentStore.AI to true))
                        aiResult = "已改為同意。"
                    }
                }
                Body("到 Google AI Studio 建立免費的 API 金鑰後貼在這裡。金鑰只存在這支手機。")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(aiKey, { aiKey = it }, label = { Text("Gemini API 金鑰") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(aiModel, { aiModel = it }, label = { Text("模型") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlineButton("儲存並測試連線") {
                    AiKeyStore.save(context, AiProvider.GEMINI, aiKey, aiModel, AiProvider.GEMINI.defaultUrl)
                    aiResult = "測試中…"
                    scope.launch { aiResult = withContext(Dispatchers.IO) { AiAssist.ping() } }
                }
                aiResult?.let { Body(it) }
            }
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Title("示範資料")
                    Spacer(Modifier.width(8.dp))
                    if (DemoStore.isDemo(context)) SmallTag("示範中")
                }
                Body("示範資料是虛構的米粒（貓，8 歲）14 天紀錄，同步時寫到「${DriveSync.ROOT_DEMO}」，不會混進真的紀錄。")
                Spacer(Modifier.height(8.dp))
                OutlineButton("重新載入示範資料") {
                    scope.launch { withContext(Dispatchers.IO) { DemoSeeder.reset(context) }; message = "已重新載入示範資料。" }
                }
                Spacer(Modifier.height(8.dp))
                OutlineButton("清除示範資料，開始記錄自己的寵物", danger = true) { confirmClear = true }
            }
            WhiteCard {
                Title("關於")
                Body(DEMO_NOTICE)
                Spacer(Modifier.height(6.dp))
                OutlineButton("AI 的角色、授權與聲明") { onNavigate(R.ABOUT) }
            }
        }
    }

    message?.let {
        AlertDialog(onDismissRequest = { message = null }, confirmButton = { TextButton({ message = null }) { Text("好", color = Brand) } }, text = { Text(it) })
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清除示範資料？") },
            text = { Text("這支手機上的所有紀錄都會刪除（雲端硬碟的示範資料夾不會刪）。之後到「寵物檔案與家人」新增你的寵物。") },
            confirmButton = {
                TextButton({
                    confirmClear = false
                    scope.launch { withContext(Dispatchers.IO) { DemoSeeder.clear(context) }; message = "已清除，請到「寵物檔案與家人」新增寵物。" }
                }) { Text("清除", color = Coral) }
            },
            dismissButton = { TextButton({ confirmClear = false }) { Text("取消") } }
        )
    }
}

// ───────────────────────── 關於：AI 的角色、授權、聲明（注意事項第 12、16 條） ─────────────────────────

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("關於這個 App", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BotAvatar(Modifier.size(40.dp)); Spacer(Modifier.width(8.dp)); Title("聲明")
                }
                Body(DEMO_NOTICE + "所有示範資料都是虛構的，沒有使用真實飼主或就診資料。")
                Spacer(Modifier.height(6.dp))
                Body(OFFICIAL_NOTICE)
            }
            WhiteCard {
                Title("AI 在這個 App 做什麼")
                AI_ROLES.forEach { (name, input, output) ->
                    Spacer(Modifier.height(8.dp))
                    Text(name, color = Brand, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Body("輸入：$input")
                    Body("輸出：$output")
                }
                Spacer(Modifier.height(8.dp))
                Body("AI 不說病名、不給劑量、不改變照顧方式；輸出會再經過程式檢查，含有診斷或劑量字眼就丟掉。紅燈單是固定規則，AI 失效也會提醒。")
            }
            WhiteCard {
                Title("使用的外部資源與授權")
                LICENSES.forEach { Body("• $it") }
            }
        }
    }
}

private val AI_ROLES = listOf(
    Triple("AI 紀錄助理", "飼主的回答（點選或打字）、寵物基本資料", "依題庫挑下一題追問，整理成看診前報告"),
    Triple("每日與每週報告", "程式先算好的 18 項變化（例如喝水比上週多 26%）", "用白話說明變化，問飼主要不要加進看診問題清單"),
    Triple("拍醫囑轉照顧表", "藥袋、處方單的照片", "「幾點、誰、做什麼」的照顧表；看不懂的列進問題清單，不推測劑量"),
    Triple("手冊與 AI 問答、和 AI 討論", "飼主的問題、團隊整理的公開衛教資料", "依資料回答；怎麼處理一律請飼主諮詢獸醫，並記下要問獸醫的問題"),
)

private val LICENSES = listOf(
    "Google Gemini API（免費版，依 Google 服務條款使用）",
    "Google Drive API、Google Play services（依 Google 服務條款使用）",
    "Kotlin、Jetpack Compose、Room、Navigation、OkHttp、Retrofit、Gson（Apache License 2.0）",
    "衛教內容：團隊整理的公開資料（ASPCA、VCA Animal Hospitals、Cornell Feline Health Center、AAFP／ISFM），尚未經獸醫審閱",
    "緊急提示：Merck Veterinary Manual 飼主版、AVMA Pet First Aid",
    "附近醫院：臺北市政府資料開放平臺（動物醫院名冊）",
    "插圖：團隊自行繪製，沒有使用商標或商品照片",
    "法國皇家商品名稱與適用對象取自法國皇家台灣官網，未經法國皇家背書",
)

@Composable
private fun Title(t: String) = Text(t, color = Ink, fontWeight = FontWeight.Black, fontSize = 17.sp)

@Composable
private fun Body(t: String) = Text(t, color = Sub, fontSize = 13.5.sp, lineHeight = 20.sp)

@Composable
private fun OutlineButton(text: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp))
            .border(2.dp, if (danger) Coral else Leaf, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick).padding(vertical = 11.dp),
        color = if (danger) Coral else Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}
