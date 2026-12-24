package com.petmed.app.ui.screens.social

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petmed.app.care.Day
import com.petmed.app.data.model.Post
import com.petmed.app.data.repository.ConsentStore
import com.petmed.app.data.repository.DemoSeeder
import com.petmed.app.data.repository.Repo
import com.petmed.app.interview.PhotoStore
import com.petmed.app.shop.Food
import com.petmed.app.shop.foodsFor
import com.petmed.app.ui.components.ChoiceChip
import com.petmed.app.ui.components.GreenHeader
import com.petmed.app.ui.components.HealthNotice
import com.petmed.app.ui.components.PhotoThumb
import com.petmed.app.ui.components.PrimaryButton
import com.petmed.app.ui.components.Shape2
import com.petmed.app.ui.components.SmallTag
import com.petmed.app.ui.components.SvgArt
import com.petmed.app.ui.components.WhiteCard
import com.petmed.app.ui.navigation.DRAWER_GROUPS
import com.petmed.app.ui.navigation.DrawerRow
import com.petmed.app.ui.navigation.R
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.CatDark
import com.petmed.app.ui.theme.CatOrange
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Leaf
import com.petmed.app.ui.theme.Mint
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.SoftBlue
import com.petmed.app.ui.theme.SoftPink
import com.petmed.app.ui.theme.SoftYellow
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.theme.Sun
import com.petmed.app.ui.viewmodel.SocialViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun toast(c: Context, s: String) = Toast.makeText(c, s, Toast.LENGTH_SHORT).show()

private fun num(n: Int) = "%,d".format(n)

/** 頁首右邊的點數膠囊；[redeem] 為 true 時多一個黃色「兌換」。 */
@Composable
private fun PointsPill(balance: Int, redeem: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(99.dp)).background(Paper).clickable(onClick = onClick)
            .padding(start = 10.dp, end = if (redeem) 4.dp else 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(Icons.Default.Star, contentDescription = null, tint = Coral, modifier = Modifier.size(20.dp))
        Text("${num(balance)} 點", color = Ink, fontWeight = FontWeight.Black, fontSize = 14.sp)
        if (redeem) {
            Text(
                "兌換", color = Ink, fontWeight = FontWeight.Black, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(Sun).padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun SmallButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(99.dp)).background(if (enabled) Brand else Sub.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Paper, fontWeight = FontWeight.Black, fontSize = 13.sp) }
}

/** 貼文的圖：有照片就顯示照片，沒有就畫插圖。 */
@Composable
private fun PostPicture(artSeed: Int, photoPath: String, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(sleepArtBack(artSeed)), contentAlignment = Alignment.Center) {
        if (photoPath.isNotBlank()) {
            PhotoThumb(photoPath, Modifier.fillMaxSize(), maxEdge = 800, contentScale = ContentScale.Crop)
        } else {
            SvgArt(120f, 90f, sleepArt(artSeed), Modifier.fillMaxSize().padding(4.dp))
        }
    }
}

@Composable
private fun LikeButton(p: Post, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(99.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            if (p.likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (p.likedByMe) "取消讚" else "按讚",
            tint = if (p.likedByMe) Coral else Sub, modifier = Modifier.size(20.dp),
        )
        Text(num(p.likes), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

// ───────────────────────── 社群 ─────────────────────────

@Composable
fun SocialScreen(onNavigate: (String) -> Unit) {
    val vm: SocialViewModel = viewModel()
    val context = LocalContext.current
    val posts by vm.posts.collectAsState(initial = emptyList())
    val ranking by vm.ranking.collectAsState(initial = emptyList())
    val balance by vm.balance.collectAsState(initial = 0)
    var showRanking by rememberSaveable { mutableStateOf(false) }
    var writing by rememberSaveable { mutableStateOf(false) }

    val week = SocialViewModel.weekKey(System.currentTimeMillis())
    val joined = posts.any { it.mine && it.topic == DemoSeeder.TOPIC && SocialViewModel.weekKey(it.createdAt) == week }

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("社群", trailing = { PointsPill(balance) { onNavigate(R.TASKS) } })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Sun).padding(14.dp)) {
                Text("本週主題：${DemoSeeder.TOPIC}", color = Ink, fontWeight = FontWeight.Black, fontSize = 19.sp)
                Spacer(Modifier.height(4.dp))
                listOf(
                    "每人每週一篇。",
                    "按讚前幾名得獎品（示意）。",
                    "網紅帳號不參加活動和衝榜。",
                    "請不要為了拍照吵醒或擺弄寵物。",
                ).forEach { Text("・$it", color = Ink, fontSize = 13.sp, lineHeight = 19.sp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ChoiceChip("動態", !showRanking) { showRanking = false }
                ChoiceChip("衝榜", showRanking) { showRanking = true }
                Spacer(Modifier.weight(1f))
                SmallButton("發文") { writing = true }
            }
            if (showRanking) {
                ranking.take(10).forEachIndexed { i, p -> RankRow(i + 1, p) { vm.toggleLike(p) } }
            } else {
                posts.forEach { p -> PostCard(p) { vm.toggleLike(p) } }
            }
            Text("社群內容為模擬資料", color = Sub, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }

    if (writing) {
        PostDialog(joined = joined, onDismiss = { writing = false }) { text, seed, photo, contest ->
            writing = false
            vm.publish(text, seed, photo, contest) { given ->
                toast(context, if (given) "已發文，獲得 50 點" else "已發文")
            }
        }
    }
}

@Composable
private fun RankRow(rank: Int, p: Post, onLike: () -> Unit) {
    WhiteCard(padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val medal = when (rank) {
                1 -> Sun
                2 -> Color(0xFFCBD3D8)
                3 -> Color(0xFFE0A370)
                else -> Mint
            }
            Box(Modifier.size(30.dp).clip(CircleShape).background(medal), contentAlignment = Alignment.Center) {
                Text("$rank", color = Ink, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
            Spacer(Modifier.width(8.dp))
            PostPicture(p.artSeed, p.photoPath, Modifier.width(88.dp).height(66.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(p.petName.ifBlank { "寵物" }, color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
                Text(p.author, color = Sub, fontSize = 12.sp)
            }
            LikeButton(p, onLike)
        }
    }
}

@Composable
private fun PostCard(p: Post, onLike: () -> Unit) {
    WhiteCard(padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (p.petName.isBlank()) p.author else "${p.author}・${p.petName}",
                    color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp,
                )
                Text(Day.pretty(Day.of(p.createdAt)), color = Sub, fontSize = 11.sp)
            }
            if (p.topic.isNotBlank()) SmallTag(p.topic)
        }
        if (p.text.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(p.text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
        }
        Spacer(Modifier.height(8.dp))
        PostPicture(p.artSeed, p.photoPath, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        LikeButton(p, onLike)
    }
}

@Composable
private fun PostDialog(joined: Boolean, onDismiss: () -> Unit, onSend: (String, Int, String, Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    var seed by rememberSaveable { mutableStateOf(0) }
    var photo by rememberSaveable { mutableStateOf("") }
    var contest by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val canPhoto = ConsentStore.granted(context, ConsentStore.CAMERA)

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val file = withContext(Dispatchers.IO) { PhotoStore.processUri(context, 0L, uri) }
            if (file != null) photo = file.path else error = "這張照片處理失敗，請換一張。"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Paper,
        title = { Text("發文", color = Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it.take(200); error = "" },
                    modifier = Modifier.fillMaxWidth(), label = { Text("想分享什麼") }, minLines = 2,
                )
                Spacer(Modifier.height(8.dp))
                Text("選一張插圖", color = Sub, fontSize = 12.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(SLEEP_ART_COUNT) { i ->
                        val on = photo.isBlank() && seed == i
                        Box(
                            Modifier.border(3.dp, if (on) Brand else Color.Transparent, RoundedCornerShape(16.dp))
                                .clickable { seed = i; photo = "" }.padding(3.dp)
                        ) { PostPicture(i, "", Modifier.width(72.dp).height(54.dp)) }
                    }
                }
                TextButton(enabled = canPhoto, onClick = {
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("從相簿選照片", color = if (canPhoto) Brand else Sub) }
                if (!canPhoto) Text("尚未同意使用相機與相簿。", color = Sub, fontSize = 11.sp)
                if (photo.isNotBlank()) PostPicture(seed, photo, Modifier.fillMaxWidth().height(140.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = contest && !joined, enabled = !joined, onCheckedChange = { contest = it })
                    Text(if (joined) "本週已參加${DemoSeeder.TOPIC}" else "參加${DemoSeeder.TOPIC}", color = Ink, fontSize = 14.sp)
                }
                Text("送出前會經 AI 審核（示意）。", color = Sub, fontSize = 11.sp)
                if (error.isNotBlank()) Text(error, color = Coral, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val bad = SocialViewModel.review(text)
                when {
                    text.isBlank() -> error = "請輸入文字。"
                    bad != null -> error = "AI 審核（示意）未通過：內容含「$bad」，請修改。"
                    else -> onSend(text, seed, photo, contest && !joined)
                }
            }) { Text("送出", color = Brand, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = Sub) } },
    )
}

// ───────────────────────── 任務與點數 ─────────────────────────

private class Reward(val name: String, val cost: Int)

private val REWARDS = listOf(Reward("試吃包", 500), Reward("濕糧", 800), Reward("折價券", 1000))

@Composable
fun TasksScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val vm: SocialViewModel = viewModel()
    val context = LocalContext.current
    val balance by vm.balance.collectAsState(initial = 0)
    val points by vm.points.collectAsState(initial = emptyList())
    var confirm by remember { mutableStateOf<Reward?>(null) }
    val today = Day.today()
    val keys = points.map { it.key }.toSet()
    val posted = "week:${SocialViewModel.weekKey(System.currentTimeMillis())}:post" in keys

    Column(Modifier.fillMaxSize().background(Mint)) {
        GreenHeader("任務與點數", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WhiteCard {
                Text("目前點數", color = Sub, fontSize = 13.sp)
                Text("${num(balance)} 點", color = Brand, fontWeight = FontWeight.Black, fontSize = 40.sp)
            }
            SectionTitle("每日任務")
            WhiteCard {
                TaskRow("完成每日紀錄", 30, "task:$today:record" in keys) { onNavigate(R.RECORD) }
                TaskRow("餵食打勾", 20, "task:$today:feed" in keys) { onNavigate(R.RECORD) }
                TaskRow("讀一張知識小卡", 10, "task:$today:card" in keys) { onNavigate(R.CARDS) }
            }
            SectionTitle("每週任務")
            WhiteCard { TaskRow("每週發文", 50, posted) { onNavigate(R.SOCIAL) } }
            SectionTitle("衝榜")
            WhiteCard {
                Text(
                    "每兩週結算一次，分消費榜和社群榜。獎品是其他廠商贊助的玩具、用品（示意）。網紅帳號不參加衝榜。",
                    color = Ink, fontSize = 14.sp, lineHeight = 21.sp,
                )
            }
            SectionTitle("兌換（示意）")
            WhiteCard {
                REWARDS.forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text("${num(r.cost)} 點", color = Sub, fontSize = 12.sp)
                        }
                        SmallButton(if (balance >= r.cost) "兌換" else "點數不足", enabled = balance >= r.cost) { confirm = r }
                    }
                }
                Text("未來可接法國皇家 Health Point（示意）。", color = Sub, fontSize = 11.sp)
            }
            SectionTitle("點數紀錄")
            WhiteCard {
                if (points.isEmpty()) Text("還沒有紀錄。", color = Sub, fontSize = 13.sp)
                points.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.reason, color = Ink, fontSize = 14.sp)
                            Text(Day.pretty(e.date), color = Sub, fontSize = 11.sp)
                        }
                        Text(
                            if (e.points > 0) "+${num(e.points)}" else num(e.points),
                            color = if (e.points > 0) Brand else Coral, fontWeight = FontWeight.Black, fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }

    confirm?.let { r ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = Paper,
            title = { Text("兌換${r.name}", color = Ink, fontWeight = FontWeight.Black) },
            text = { Text("會使用 ${num(r.cost)} 點。這是示意功能，不會寄送實品。", color = Ink) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    vm.redeem(r.name, r.cost) { ok -> toast(context, if (ok) "已兌換（示意）" else "點數不足") }
                }) { Text("確定兌換", color = Brand, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("取消", color = Sub) } },
        )
    }
}

@Composable
private fun SectionTitle(text: String) = Text(text, color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)

@Composable
private fun TaskRow(title: String, reward: Int, done: Boolean, onGo: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("+$reward 點", color = Sub, fontSize = 12.sp)
        }
        if (done) {
            Text(
                "已完成", color = Ink, fontWeight = FontWeight.Black, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(Sun).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        } else SmallButton("前往", onClick = onGo)
    }
}

// ───────────────────────── 導購 ─────────────────────────

private const val FOOD_CATEGORY = "飼料"
private val CATEGORIES = listOf(FOOD_CATEGORY, "玩具", "睡窩", "外出", "清潔")

@Composable
fun ShopScreen(onNavigate: (String) -> Unit) {
    val vm: SocialViewModel = viewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val pet by vm.pet.collectAsState(initial = null)
    val balance by vm.balance.collectAsState(initial = 0)
    var category by rememberSaveable { mutableStateOf(FOOD_CATEGORY) }

    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }

    ModalNavigationDrawer(
        drawerState = drawer,
        // 關著的時候不吃滑動手勢，避免和全 App 的功能列表打架
        gesturesEnabled = drawer.isOpen,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = Paper) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                    DrawerTitle("分類")
                    CATEGORIES.forEach { c ->
                        Text(
                            c, color = Ink, fontSize = 15.sp,
                            fontWeight = if (c == category) FontWeight.Black else FontWeight.Medium,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(99.dp)).background(if (c == category) Sun else Paper)
                                .clickable { category = c; scope.launch { drawer.close() } }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                        )
                    }
                    DRAWER_GROUPS.forEach { (group, entries) ->
                        DrawerTitle(group)
                        entries.forEach { e ->
                            DrawerRow(e, selected = false) { route ->
                                scope.launch { drawer.close() }
                                onNavigate(route)
                            }
                        }
                    }
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize().background(Mint)) {
            GreenHeader(
                "導購專區",
                onMenu = { scope.launch { drawer.open() } },
                trailing = { PointsPill(balance, redeem = true) { onNavigate(R.TASKS) } },
            )
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("示意畫面，非法國皇家官方 App", color = Sub, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CATEGORIES.forEach { c -> CategoryTile(c, c == category, Modifier.weight(1f)) { category = c } }
                }

                val p = pet
                val age = p?.let { Repo.ageYears(it) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (p != null) "依${p.name}的資料挑選" else "尚未建立寵物",
                        color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.weight(1f),
                    )
                    if (age != null) SmallTag("$age 歲", Ink)
                    if (p != null) SmallTag(if (p.indoor) "住室內" else "會外出", Ink)
                }
                HealthNotice()

                if (category == FOOD_CATEGORY) {
                    val foods = if (p == null) emptyList()
                    else foodsFor(Repo.isCat(p), age, p.indoor, p.weight.toFloatOrNull())
                    if (foods.isEmpty()) {
                        Text(
                            if (p == null) "建立寵物檔案後，會依資料列出飼料。" else "目前沒有符合${p.name}資料的品項。",
                            color = Sub, fontSize = 14.sp,
                        )
                    } else {
                        TwoColumns(foods) { food, m -> FoodCard(food, m) { openUrl(context, food.url) } }
                    }
                } else {
                    TwoColumns(ADS.filter { it.category == category }) { ad, m -> AdCard(ad, m) }
                }
            }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        toast(context, "這支手機沒有可以開啟網頁的 App")
    }
}

@Composable
private fun DrawerTitle(text: String) =
    Text(text, color = Sub, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))

@Composable
private fun <T> TwoColumns(list: List<T>, cell: @Composable (T, Modifier) -> Unit) {
    list.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { cell(it, Modifier.weight(1f)) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun CategoryTile(name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(17.dp)).background(if (selected) Sun else Paper),
            contentAlignment = Alignment.Center,
        ) { SvgArt(48f, 48f, categoryIcon(name, if (selected) Ink else Brand), Modifier.size(29.dp)) }
        Text(name, color = Ink, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Black else FontWeight.Medium)
    }
}

@Composable
private fun FoodCard(food: Food, modifier: Modifier, onBuy: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Paper).padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(99.dp).clip(RoundedCornerShape(14.dp)).background(if (food.isCat) SoftYellow else SoftBlue)) {
            SvgArt(150f, 116f, bagArt(food.isCat), Modifier.fillMaxSize().padding(4.dp))
        }
        Spacer(Modifier.height(6.dp))
        CardText(food.name, food.audience)
        Spacer(Modifier.height(6.dp))
        SmallButton("前往購買", Modifier.fillMaxWidth(), onClick = onBuy)
    }
}

/** 固定行數，讓同一列的卡片一樣高。 */
@Composable
private fun CardText(title: String, sub: String) {
    Text(title, color = Ink, fontWeight = FontWeight.Black, fontSize = 14.sp, lineHeight = 20.sp, minLines = 2, textAlign = TextAlign.Center)
    Text(sub, color = Sub, fontSize = 12.sp, lineHeight = 16.sp, minLines = 2, textAlign = TextAlign.Center)
}

@Composable
private fun AdCard(ad: Ad, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Paper).padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(99.dp).clip(RoundedCornerShape(14.dp)).background(ad.back)) {
            SvgArt(150f, 116f, ad.art, Modifier.fillMaxSize().padding(4.dp))
            SmallTag("廣告", Ink, Modifier.align(Alignment.TopStart).padding(6.dp))
        }
        Spacer(Modifier.height(6.dp))
        CardText(ad.name, ad.shop)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)).border(1.5.dp, Leaf, RoundedCornerShape(99.dp)).padding(vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) { Text("廣告示意", color = Sub, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
    }
}

// ───────────────────────── 導購插圖 ─────────────────────────

private fun categoryIcon(name: String, color: Color): List<Shape2> {
    fun line(d: String) = Shape2.P(d, stroke = color, width = 3f)
    return when (name) {
        FOOD_CATEGORY -> listOf(line("M12 14h24l3 28H9z"), line("M14 14l2-8h16l2 8"), Shape2.C(24f, 28f, 5f, stroke = color, width = 3f))
        "玩具" -> listOf(
            Shape2.C(22f, 23f, 16f, stroke = color, width = 3f),
            line("M9 14c10 0 18 8 19 24M17 8c10 3 17 10 20 20M7 27c6 1 10 5 12 11"), line("M33 35c3 6 7 6 10 4"),
        )
        "睡窩" -> listOf(line("M6 26c0-12 36-12 36 0v8c0 8-36 8-36 0z"), line("M12 27c0-6 24-6 24 0s-24 6-24 0z"))
        "外出" -> listOf(line("M7 18h34v22H7z"), line("M17 18v-5a7 6 0 0 1 14 0v5"), line("M15 40V29a5 5 0 0 1 5-5h8a5 5 0 0 1 5 5v11"))
        else -> listOf(
            line("M15 22h16v17a3 3 0 0 1-3 3H18a3 3 0 0 1-3-3z"), line("M19 22v-6h8v6M17 8h13l3 5v3H19l-2-3z"),
            line("M39 8h2M39 13h4M39 18h2M20 31h6"),
        )
    }
}

/** 自己畫的飼料袋，不用商標和商品照。 */
private fun bagArt(cat: Boolean): List<Shape2> = listOf<Shape2>(
    Shape2.P("M46 22h58l8 84a4 4 0 0 1-4 4H42a4 4 0 0 1-4-4z", fill = if (cat) Brand else CatDark),
    Shape2.P("M46 22l3-14h52l3 14z", fill = Leaf),
    Shape2.P("M52 15h46", stroke = Paper, width = 2f),
    Shape2.R(52f, 42f, 46f, 44f, 16f, fill = Paper),
) + if (cat) listOf(
    Shape2.P("M61 66l1-18 9 8h8l9-8 1 18c0 18-28 18-28 0z", fill = CatOrange),
    Shape2.C(69f, 66f, 2.6f, fill = Ink), Shape2.C(81f, 66f, 2.6f, fill = Ink),
    Shape2.P("M72 72h6l-3 3.500z", fill = Coral),
) else listOf(
    Shape2.E(75f, 66f, 16f, 15f, CatOrange),
    Shape2.E(60f, 61f, 6f, 13f, CatDark), Shape2.E(90f, 61f, 6f, 13f, CatDark),
    Shape2.C(69f, 62f, 2.6f, fill = Ink), Shape2.C(81f, 62f, 2.6f, fill = Ink),
    Shape2.E(75f, 71f, 4.5f, 3.5f, Ink),
)

/** 虛構店家的示意廣告。 */
private class Ad(val category: String, val name: String, val shop: String, val back: Color, val art: List<Shape2>)

private val Blue2 = Color(0xFF3F8FBF)
private val Cream2 = Color(0xFFFFF3E0)

private fun path(d: String, fill: Color? = null, stroke: Color? = null, width: Float = 0f) = Shape2.P(d, fill, stroke, width)

private val ADS = listOf(
    Ad("玩具", "羽毛逗貓棒", "毛球小舖", SoftYellow, listOf(
        path("M22 100L78 26", stroke = Brand, width = 6f), path("M22 100L36 81", stroke = Sun, width = 9f),
        path("M78 26c30-14 44 8 32 28", stroke = Ink, width = 2.4f),
        path("M110 54c-18 6-26 22-22 42 14-6 22-20 22-42z", fill = Coral), path("M110 54c18 4 28 18 26 38-15-4-25-17-26-38z", fill = Sun),
        path("M110 54c-6 16-4 32 4 46 9-14 7-31-4-46z", fill = Leaf), Shape2.C(110f, 54f, 6f, fill = Ink),
    )),
    Ad("玩具", "瓦楞紙貓抓板", "貓爪工坊", Mint, listOf(
        path("M12 84c22 0 26-30 63-30s41 30 63 30v18H12z", fill = CatDark),
        path("M12 84c22 0 26-30 63-30s41 30 63 30", stroke = CatOrange, width = 9f),
        path("M34 94v6M48 84v16M62 76v24M76 74v26M90 77v23M104 85v15M118 94v6", stroke = Cream2, width = 2.6f),
        path("M75 50V32", stroke = Ink, width = 2.4f), Shape2.C(75f, 24f, 11f, fill = Coral),
        path("M67 17c6 1 13 6 16 14", stroke = Paper, width = 2.2f),
    )),
    Ad("玩具", "鈴鐺球組", "喵日子選物", SoftPink, listOf(
        Shape2.C(54f, 66f, 34f, fill = Blue2),
        path("M23 53c22 0 44 16 50 41M38 36c25 4 44 20 49 40M21 74c14 0 25 9 29 25", stroke = Paper, width = 3.4f),
        Shape2.C(112f, 78f, 22f, fill = Sun), path("M92 74h40", stroke = Ink, width = 3f),
        Shape2.C(112f, 85f, 4.5f, fill = Ink), path("M112 88v11", stroke = Ink, width = 3f),
        path("M106 57a6 6 0 0 1 12 0", stroke = Ink, width = 3f),
    )),
    Ad("玩具", "布偶魚", "汪喵玩具屋", SoftBlue, listOf(
        path("M100 63l36-26c-5 18-5 34 0 52z", fill = Brand), path("M12 64c20-38 70-38 96 0-26 38-76 38-96 0z", fill = Leaf),
        path("M44 40c9 14 9 34 0 48", stroke = Paper, width = 3.4f), Shape2.C(31f, 59f, 5f, fill = Ink),
        path("M19 71c5 3 9 3 13 0", stroke = Ink, width = 2.6f),
        path("M58 54c6 0 9 4 9 9M72 50c7 1 10 6 10 12M60 72c6 0 9 3 10 7", stroke = Brand, width = 3f),
    )),
    Ad("睡窩", "圓形軟墊睡窩", "好眠寵物舖", SoftYellow, listOf(
        Shape2.E(75f, 72f, 60f, 32f, Coral), Shape2.E(75f, 64f, 44f, 20f, Cream2),
        path("M15 72c4 46 116 46 120 0", stroke = CatDark, width = 4f),
    )),
    Ad("睡窩", "貓帳篷", "暖窩製所", Mint, listOf(
        path("M20 100L75 18l55 82z", fill = Leaf), path("M52 100c0-44 46-44 46 0z", fill = Brand),
        path("M75 18l-9-12M75 18l9-12", stroke = CatDark, width = 4f), Shape2.R(14f, 98f, 122f, 9f, 4.5f, fill = Sun),
    )),
    Ad("外出", "透氣外出提包", "出門趣選物", SoftBlue, listOf(
        path("M55 40c0-32 40-32 40 0", stroke = Ink, width = 6f), Shape2.R(22f, 40f, 106f, 64f, 18f, fill = Brand),
        path("M55 104V78c0-22 40-22 40 0v26z", fill = Mint),
        path("M62 76v28M75 68v36M88 76v28", stroke = Brand, width = 3f),
        Shape2.C(36f, 62f, 4f, fill = Sun), Shape2.C(114f, 62f, 4f, fill = Sun),
    )),
    Ad("外出", "反光胸背帶組", "步步寵物用品", SoftPink, listOf(
        Shape2.E(58f, 62f, 34f, 34f, Coral), Shape2.E(58f, 62f, 22f, 22f, SoftPink),
        path("M88 48c34-18 50 14 30 30s-6 32 16 24", stroke = Brand, width = 6f),
        Shape2.R(46f, 22f, 24f, 14f, 4f, fill = Ink), path("M30 50l12 10M74 92l-4-12", stroke = Sun, width = 4f),
    )),
    Ad("清潔", "寵物除毛梳", "淨淨生活館", Mint, listOf(
        path("M30 100l40-42", stroke = Sun, width = 16f), Shape2.R(58f, 24f, 72f, 34f, 14f, fill = Brand),
        path("M68 58v18M80 58v18M92 58v18M104 58v18M116 58v18", stroke = Ink, width = 3f),
    )),
    Ad("清潔", "寵物乾洗泡泡", "淨淨生活館", SoftBlue, listOf(
        Shape2.R(48f, 42f, 48f, 66f, 14f, fill = Blue2), Shape2.R(62f, 26f, 20f, 18f, 4f, fill = Ink),
        path("M56 16h34v12", stroke = Ink, width = 7f), Shape2.R(56f, 62f, 32f, 26f, 10f, fill = Paper),
        Shape2.C(112f, 40f, 10f, stroke = Brand, width = 2.5f), Shape2.C(126f, 62f, 6f, stroke = Brand, width = 2.5f),
        Shape2.C(110f, 76f, 4f, stroke = Brand, width = 2.5f),
    )),
)
