package com.petmed.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petmed.app.ui.theme.Brand
import com.petmed.app.ui.theme.CatDark
import com.petmed.app.ui.theme.CatOrange
import com.petmed.app.ui.theme.Coral
import com.petmed.app.ui.theme.Ink
import com.petmed.app.ui.theme.Leaf
import com.petmed.app.ui.theme.Paper
import com.petmed.app.ui.theme.SoftPink
import com.petmed.app.ui.theme.Sub
import com.petmed.app.ui.theme.Sun

/** 注意事項第 35 條規定的提示文字，一字不改。 */
const val OFFICIAL_NOTICE =
    "本作品提供之資訊僅供輔助參考，不能取代獸醫師之診斷、治療或專業建議。貓犬之健康與營養需求可能因個體狀況而異，" +
        "如有健康疑慮或需要調整飲食與照護方式，請諮詢合格獸醫師。"

const val DEMO_NOTICE = "此 App 為示意原型，不是法國皇家官方 App。"

/** 由 AppShell 提供：任何頁面都能打開左側功能列表。 */
val LocalOpenDrawer = compositionLocalOf<() -> Unit> { {} }

/**
 * 綠色頁首（示意圖的樣式）：左邊三條線或返回鍵、標題、右邊放膠囊。
 * - 主分頁用 [onBack] = null，會顯示三條線並打開功能列表。
 * - 子頁面傳 [onBack]，顯示返回鍵。
 */
@Composable
fun GreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val openDrawer = LocalOpenDrawer.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brand)
            .statusBarsPadding()
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Paper)
                }
            } else {
                IconButton(onClick = onMenu ?: openDrawer) {
                    Icon(Icons.Default.Menu, contentDescription = "功能列表", tint = Paper)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Paper, fontSize = 24.sp, fontWeight = FontWeight.Black, lineHeight = 32.sp)
                if (subtitle != null) Text(subtitle, color = Paper.copy(alpha = 0.85f), fontSize = 13.sp)
            }
            trailing()
        }
        below()
    }
}

/** 白色膠囊（頁首右邊的點數、寵物名）。 */
@Composable
fun HeaderPill(text: String, modifier: Modifier = Modifier, leading: @Composable (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
    Row(
        modifier
            .clip(RoundedCornerShape(99.dp))
            .background(Paper)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        leading?.invoke()
        Text(text, color = Ink, fontWeight = FontWeight.Black, fontSize = 14.sp)
    }
}

/** 白色圓角卡片。 */
@Composable
fun WhiteCard(modifier: Modifier = Modifier, padding: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Paper)
            .padding(padding),
        content = content
    )
}

/** 黃色或白色的膠囊按鈕（選項、分類）。 */
@Composable
fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) Sun else Paper)
            .border(2.dp, if (selected) Sun else Leaf, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Ink, fontWeight = if (selected) FontWeight.Black else FontWeight.Bold, fontSize = 15.sp)
    }
}

/** 深綠色主要按鈕。 */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: @Composable (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(99.dp))
            .background(if (enabled) Brand else Sub.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon?.invoke()
        if (icon != null) Spacer(Modifier.width(8.dp))
        Text(text, color = Paper, fontWeight = FontWeight.Black, fontSize = 16.sp)
    }
}

/**
 * 官方提示文字。規定不能只放頁尾：放在健康資訊區塊的**正下方**，一打開頁面就看得到。
 */
@Composable
fun HealthNotice(modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Paper.copy(alpha = 0.7f))
            .border(1.dp, Leaf, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("ⓘ", color = Brand, fontWeight = FontWeight.Black, fontSize = 13.sp)
        Spacer(Modifier.width(6.dp))
        Text(OFFICIAL_NOTICE, color = Sub, fontSize = 11.5.sp, lineHeight = 16.sp)
    }
}

/** 紅燈單提示：碰到就直接告訴飼主很嚴重，請盡快就醫。 */
@Composable
fun RedFlagBanner(title: String, guidance: String, source: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SoftPink)
            .border(2.dp, Coral, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = Coral)
            Spacer(Modifier.width(6.dp))
            Text("紅燈：$title", color = Coral, fontWeight = FontWeight.Black, fontSize = 17.sp)
        }
        Spacer(Modifier.size(6.dp))
        Text(guidance, color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
        Spacer(Modifier.size(4.dp))
        Text("出處：$source", color = Sub, fontSize = 11.sp)
    }
}

// ───────────────────────── 插圖：直接畫 SVG 的形狀 ─────────────────────────

/** 一個 SVG 形狀。座標用 viewBox 的座標。 */
sealed interface Shape2 {
    data class P(val d: String, val fill: Color? = null, val stroke: Color? = null, val width: Float = 0f) : Shape2
    data class C(val cx: Float, val cy: Float, val r: Float, val fill: Color? = null, val stroke: Color? = null, val width: Float = 0f) : Shape2
    data class E(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val fill: Color) : Shape2
    data class R(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float, val fill: Color? = null, val stroke: Color? = null, val width: Float = 0f) : Shape2
}

/**
 * 依 viewBox 等比例畫出一組形狀（置中）。插圖都用這個畫，不用圖片檔，沒有授權問題。
 * 路徑字串用 SVG 的 d 語法，可以從 `法國皇家簡報/build_app畫面_v2.py` 直接搬。
 */
@Composable
fun SvgArt(viewW: Float, viewH: Float, shapes: List<Shape2>, modifier: Modifier = Modifier) {
    val parsed = remember(shapes) {
        shapes.map { s -> if (s is Shape2.P) s to PathParser().parsePathString(s.d).toPath() else s to null }
    }
    Canvas(modifier) {
        val k = minOf(size.width / viewW, size.height / viewH)
        val dx = (size.width - viewW * k) / 2f
        val dy = (size.height - viewH * k) / 2f
        translate(dx, dy) {
            scale(k, k, pivot = Offset.Zero) {
                parsed.forEach { (s, path) ->
                    when (s) {
                        is Shape2.P -> {
                            s.fill?.let { drawPath(path!!, it) }
                            s.stroke?.let { drawPath(path!!, it, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                        }
                        is Shape2.C -> {
                            s.fill?.let { drawCircle(it, s.r, Offset(s.cx, s.cy)) }
                            s.stroke?.let { drawCircle(it, s.r, Offset(s.cx, s.cy), style = Stroke(s.width)) }
                        }
                        is Shape2.E -> drawOval(s.fill, Offset(s.cx - s.rx, s.cy - s.ry), Size(s.rx * 2, s.ry * 2))
                        is Shape2.R -> {
                            s.fill?.let { drawRoundRect(it, Offset(s.x, s.y), Size(s.w, s.h), CornerRadius(s.rx)) }
                            s.stroke?.let { drawRoundRect(it, Offset(s.x, s.y), Size(s.w, s.h), CornerRadius(s.rx), style = Stroke(s.width)) }
                        }
                    }
                }
            }
        }
    }
}

/** 橘貓頭（米粒）。 */
@Composable
fun CatFace(modifier: Modifier = Modifier.size(48.dp)) {
    SvgArt(120f, 92f, CAT_FACE, modifier)
}

/** AI 小幫手（黃色機器貓）。 */
@Composable
fun BotAvatar(modifier: Modifier = Modifier.size(40.dp)) {
    SvgArt(64f, 60f, BOT, modifier)
}

private val CAT_FACE = listOf(
    Shape2.P("M18 50L20 8l25 14h30l25-14 2 42c0 24-18 40-42 40S18 74 18 50z", fill = CatOrange),
    Shape2.P("M26 20l12 8-11 9zM94 20l-12 8 11 9z", fill = Coral),
    Shape2.P("M60 24v11M50 25l2 9M70 25l-2 9", stroke = CatDark, width = 4.5f),
    Shape2.P("M19 58h9M19 66l9-2M101 58h-9M101 66l-9-2", stroke = CatDark, width = 4f),
    Shape2.E(60f, 68f, 17f, 12f, Color(0xFFFFF3E0)),
    Shape2.C(43f, 52f, 6f, fill = Ink), Shape2.C(77f, 52f, 6f, fill = Ink),
    Shape2.C(45f, 50f, 2f, fill = Paper), Shape2.C(79f, 50f, 2f, fill = Paper),
    Shape2.P("M55 61h10l-5 6z", fill = Coral),
    Shape2.P("M60 67c-2 6-8 6-10 2M60 67c2 6 8 6 10 2", stroke = Ink, width = 2.4f),
)

private val BOT = listOf(
    Shape2.P("M10 27L12 5l16 11h8L52 5l2 22z", fill = Sun),
    Shape2.R(6f, 15f, 52f, 42f, 18f, fill = Sun),
    Shape2.R(13f, 24f, 38f, 23f, 11.5f, fill = Brand),
    Shape2.C(24f, 34f, 4f, fill = Paper), Shape2.C(40f, 34f, 4f, fill = Paper),
    Shape2.P("M28 40c2.5 2.5 5.5 2.5 8 0", stroke = Paper, width = 2.2f),
)

/** 小標籤（例如「示範資料」「待獸醫審閱」）。 */
@Composable
fun SmallTag(text: String, color: Color = Sub, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier
            .clip(RoundedCornerShape(99.dp))
            .border(1.5.dp, Leaf, RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 1.dp),
        color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold
    )
}
