package com.petmed.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.sync.DriveSync
import com.petmed.app.ui.components.BotAvatar
import com.petmed.app.ui.components.DEMO_NOTICE
import com.petmed.app.ui.components.LocalOpenDrawer
import com.petmed.app.ui.screens.CasePhotoScreen
import com.petmed.app.ui.screens.CaseReportScreen
import com.petmed.app.ui.screens.HospitalSearchScreen
import com.petmed.app.ui.screens.InterviewScreen
import com.petmed.app.ui.screens.MedicationRecordScreen
import com.petmed.app.ui.screens.ProfileScreen
import com.petmed.app.ui.screens.VaccineGuideScreen
import com.petmed.app.ui.screens.home.CardDetailScreen
import com.petmed.app.ui.screens.home.CardsScreen
import com.petmed.app.ui.screens.home.HomeScreen
import com.petmed.app.ui.screens.orders.OrderDetailScreen
import com.petmed.app.ui.screens.orders.OrdersScreen
import com.petmed.app.ui.screens.record.AppointmentsScreen
import com.petmed.app.ui.screens.record.CheckupsScreen
import com.petmed.app.ui.screens.record.ExpensesScreen
import com.petmed.app.ui.screens.record.RecordScreen
import com.petmed.app.ui.screens.report.DiscussScreen
import com.petmed.app.ui.screens.report.QuestionsScreen
import com.petmed.app.ui.screens.report.RedFlagListScreen
import com.petmed.app.ui.screens.report.ReportScreen
import com.petmed.app.ui.screens.settings.AboutScreen
import com.petmed.app.ui.screens.settings.ConsentScreen
import com.petmed.app.ui.screens.settings.SettingsScreen
import com.petmed.app.ui.screens.social.ShopScreen
import com.petmed.app.ui.screens.social.SocialScreen
import com.petmed.app.ui.screens.social.TasksScreen
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.theme.Sun
import kotlinx.coroutines.launch

/** 所有頁面的路由。畫面之間用 onNavigate(R.XXX) 切換。 */
object R {
    // 下方導覽的五個主分頁
    const val HOME = "home"
    const val RECORD = "record"
    const val REPORT = "report"
    const val SOCIAL = "social"
    const val SHOP = "shop"

    // 左上角功能列表
    const val AI_CHAT = "ai_chat"
    const val HANDBOOK = "handbook"
    const val ORDERS = "orders"
    const val ORDER = "order/{id}"
    fun order(id: Long) = "order/$id"
    const val QUESTIONS = "questions"
    const val DISCUSS = "discuss"
    const val REMINDERS = "reminders"
    const val APPOINTMENTS = "appointments"
    const val EXPENSES = "expenses"
    const val CHECKUPS = "checkups"
    const val HOSPITAL = "hospital"
    const val RED_FLAGS = "red_flags"
    const val CARDS = "cards"
    const val CARD = "card/{id}"
    fun card(id: String) = "card/$id"
    const val TASKS = "tasks"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val CONSENT = "consent"

    // AI 紀錄助理產生的看診前報告
    const val CASE = "case/{id}"
    fun case(id: Long) = "case/$id"
    const val CASE_PHOTOS = "case/{id}/photos"
    fun casePhotos(id: Long) = "case/$id/photos"
    const val CASE_CHAT = "case_chat/{id}"
    fun caseChat(id: Long) = "case_chat/$id"

    val tabs = listOf(HOME, RECORD, REPORT, SOCIAL, SHOP)
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab(R.HOME, "首頁", Icons.Default.Home),
    Tab(R.RECORD, "紀錄", Icons.Default.Edit),
    Tab(R.REPORT, "報告", Icons.AutoMirrored.Filled.TrendingUp),
    Tab(R.SOCIAL, "社群", Icons.Default.People),
    Tab(R.SHOP, "導購", Icons.Default.ShoppingBag),
)

/** 左上角功能列表的一項 */
data class DrawerEntry(val route: String, val label: String, val icon: ImageVector)

/** 功能列表：依「AI、照顧、醫療、社群、帳號」分組 */
val DRAWER_GROUPS: List<Pair<String, List<DrawerEntry>>> = listOf(
    "AI" to listOf(
        DrawerEntry(R.AI_CHAT, "AI 紀錄助理", Icons.Default.SmartToy),
        DrawerEntry(R.HANDBOOK, "手冊與 AI 問答", Icons.AutoMirrored.Filled.MenuBook),
        DrawerEntry(R.ORDERS, "拍醫囑轉照顧表", Icons.Default.CameraAlt),
        DrawerEntry(R.DISCUSS, "和 AI 討論", Icons.Default.Forum),
        DrawerEntry(R.QUESTIONS, "看診問題清單", Icons.Default.QuestionAnswer),
    ),
    "日常照顧" to listOf(
        DrawerEntry(R.REMINDERS, "用藥、餵食提醒", Icons.Default.Notifications),
        DrawerEntry(R.EXPENSES, "支出紀錄", Icons.Default.Paid),
        DrawerEntry(R.CHECKUPS, "體檢紀錄", Icons.Default.MonitorHeart),
    ),
    "醫療服務" to listOf(
        DrawerEntry(R.APPOINTMENTS, "回診提醒", Icons.Default.CalendarMonth),
        DrawerEntry(R.HOSPITAL, "附近醫院", Icons.Default.LocalHospital),
        DrawerEntry(R.CARDS, "知識小卡", Icons.Default.Style),
        DrawerEntry(R.RED_FLAGS, "紅燈單", Icons.Default.Warning),
    ),
    "社群與遊戲" to listOf(
        DrawerEntry(R.TASKS, "任務與點數", Icons.Default.Star),
    ),
    "家人與設定" to listOf(
        DrawerEntry(R.PROFILE, "寵物檔案與家人", Icons.Default.Pets),
        DrawerEntry(R.SETTINGS, "雲端硬碟與 AI 設定", Icons.Default.Settings),
        DrawerEntry(R.ABOUT, "關於這個 App", Icons.Default.Info),
    ),
)

@Composable
fun AppNavGraph() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val back by nav.currentBackStackEntryAsState()
    val route = back?.destination?.route
    val start = remember { if (ConsentStore.isDone(context)) R.HOME else R.CONSENT }

    LaunchedEffect(Unit) { if (ConsentStore.isDone(context)) DriveSync.schedule(context) }

    fun go(target: String) {
        scope.launch { drawer.close() }
        if (target in R.tabs) {
            nav.navigate(target) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else nav.navigate(target) { launchSingleTop = true }
    }
    val up: () -> Unit = { nav.popBackStack() }

    CompositionLocalProvider(LocalOpenDrawer provides { scope.launch { drawer.open() } }) {
        ModalNavigationDrawer(
            drawerState = drawer,
            gesturesEnabled = route != R.CONSENT,
            drawerContent = { AppDrawer(current = route, onPick = ::go) }
        ) {
            Scaffold(
                containerColor = Mint,
                bottomBar = { if (route in R.tabs) BottomBar(route, ::go) }
            ) { pad ->
                NavHost(nav, startDestination = start, modifier = Modifier.padding(bottom = pad.calculateBottomPadding())) {
                    composable(R.CONSENT) {
                        ConsentScreen(onDone = {
                            nav.navigate(R.HOME) { popUpTo(R.CONSENT) { inclusive = true } }
                        })
                    }
                    composable(R.HOME) { HomeScreen(onNavigate = ::go) }
                    composable(R.RECORD) { RecordScreen(onNavigate = ::go) }
                    composable(R.REPORT) { ReportScreen(onNavigate = ::go) }
                    composable(R.SOCIAL) { SocialScreen(onNavigate = ::go) }
                    composable(R.SHOP) { ShopScreen(onNavigate = ::go) }

                    composable(R.AI_CHAT) {
                        InterviewScreen(onBack = up, onOpenCase = { id -> go(R.case(id)) }, onOpenSettings = { go(R.SETTINGS) })
                    }
                    composable(R.HANDBOOK) { VaccineGuideScreen(onBack = up) }
                    composable(R.ORDERS) { OrdersScreen(onBack = up, onNavigate = ::go) }
                    composable(R.ORDER, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        OrderDetailScreen(orderId = e.arguments?.getLong("id") ?: 0L, onBack = up, onNavigate = ::go)
                    }
                    composable(R.QUESTIONS) { QuestionsScreen(onBack = up, onNavigate = ::go) }
                    composable(R.DISCUSS) { DiscussScreen(onBack = up, onNavigate = ::go) }
                    composable(R.REMINDERS) { MedicationRecordScreen(onBack = up) }
                    composable(R.APPOINTMENTS) { AppointmentsScreen(onBack = up) }
                    composable(R.EXPENSES) { ExpensesScreen(onBack = up) }
                    composable(R.CHECKUPS) { CheckupsScreen(onBack = up) }
                    composable(R.HOSPITAL) { HospitalSearchScreen(onBack = up) }
                    composable(R.RED_FLAGS) { RedFlagListScreen(onBack = up) }
                    composable(R.CARDS) { CardsScreen(onBack = up, onNavigate = ::go) }
                    composable(R.CARD, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                        CardDetailScreen(cardId = e.arguments?.getString("id") ?: "", onBack = up)
                    }
                    composable(R.TASKS) { TasksScreen(onBack = up, onNavigate = ::go) }
                    composable(R.PROFILE) { ProfileScreen(onBack = up) }
                    composable(R.SETTINGS) { SettingsScreen(onBack = up, onNavigate = ::go) }
                    composable(R.ABOUT) { AboutScreen(onBack = up) }

                    composable(R.CASE, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        val id = e.arguments?.getLong("id") ?: 0L
                        CaseReportScreen(caseId = id, onBack = up, onOpenPhotos = { go(R.casePhotos(id)) }, onContinueChat = { go(R.caseChat(id)) })
                    }
                    composable(R.CASE_PHOTOS, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        CasePhotoScreen(caseId = e.arguments?.getLong("id") ?: 0L, onBack = up)
                    }
                    composable(R.CASE_CHAT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        InterviewScreen(onBack = up, onOpenCase = { up() }, openCaseId = e.arguments?.getLong("id") ?: 0L, onOpenSettings = { go(R.SETTINGS) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AppDrawer(current: String?, onPick: (String) -> Unit) {
    ModalDrawerSheet(drawerContainerColor = Paper) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().background(Brand).padding(horizontal = 20.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotAvatar(Modifier.size(44.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("AI照顧日記", color = Paper, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Text(DEMO_NOTICE, color = Paper.copy(alpha = 0.8f), fontSize = 11.sp)
                }
            }
            DRAWER_GROUPS.forEach { (group, entries) ->
                Text(group, color = Sub, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))
                entries.forEach { e -> DrawerRow(e, selected = e.route == current, onPick) }
            }
            HorizontalDivider(Modifier.padding(top = 10.dp))
        }
    }
}

/** 一列功能（導購頁的分類選單也用這個樣式）。 */
@Composable
fun DrawerRow(e: DrawerEntry, selected: Boolean, onPick: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) Sun else Paper)
            .clickable { onPick(e.route) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(e.icon, contentDescription = null, tint = Brand, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(e.label, color = Ink, fontSize = 15.sp, fontWeight = if (selected) FontWeight.Black else FontWeight.Medium)
    }
}

@Composable
private fun BottomBar(current: String?, onPick: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(Paper)
            .navigationBarsPadding()
            .height(64.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TABS.forEach { t ->
            val on = t.route == current
            Column(
                Modifier
                    .weight(1f)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { onPick(t.route) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(width = 52.dp, height = 30.dp).clip(RoundedCornerShape(99.dp)).background(if (on) Sun else Paper),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(t.icon, contentDescription = t.label, tint = if (on) Ink else Sub, modifier = Modifier.size(23.dp))
                }
                Text(t.label, color = if (on) Ink else Sub, fontSize = 12.sp, fontWeight = if (on) FontWeight.Black else FontWeight.Normal)
            }
        }
    }
}
