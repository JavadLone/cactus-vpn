package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.ui.mobile.main.MainAction
import kotlinx.coroutines.delay

private val Mint = Color(0xFF2EE59D)
private val Pink = Color(0xFFFF6FAE)
private val Night = Color(0xFF06120E)
private val Panel = Color(0xFF112A20)
private val Ink = Color(0xFFEAFFF4)
private val Muted = Color(0xFF8FB8A5)

@Composable
internal fun CactusHome(
    isRunning: Boolean,
    status: String,
    selectedGuid: String?,
    onAction: (MainAction) -> Unit,
    onMenu: () -> Unit,
    serverList: @Composable (close: () -> Unit) -> Unit,
) {
    var showServers by rememberSaveable { mutableStateOf(false) }
    var lastGuid by rememberSaveable { mutableStateOf(selectedGuid) }
    LaunchedEffect(selectedGuid) {
        if (selectedGuid != lastGuid) showServers = false
        lastGuid = selectedGuid
    }
    val name = remember(selectedGuid) {
        selectedGuid?.let { MmkvManager.decodeServerConfig(it)?.remarks } ?: "سروری انتخاب نشده"
    }

    var down by remember { mutableLongStateOf(0L) }
    var up by remember { mutableLongStateOf(0L) }
    var seconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isRunning) {
        down = 0L
        up = 0L
        seconds = 0L
        if (isRunning) {
            val uid = android.os.Process.myUid()
            var rx = android.net.TrafficStats.getUidRxBytes(uid)
            var tx = android.net.TrafficStats.getUidTxBytes(uid)
            while (true) {
                delay(1000)
                val newRx = android.net.TrafficStats.getUidRxBytes(uid)
                val newTx = android.net.TrafficStats.getUidTxBytes(uid)
                down = (newRx - rx).coerceAtLeast(0L)
                up = (newTx - tx).coerceAtLeast(0L)
                rx = newRx
                tx = newTx
                seconds += 1
            }
        }
    }

    var total by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isRunning) { total = 0L }
    LaunchedEffect(seconds) { total += down + up }
    val flow by rememberInfiniteTransition(label = "flow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "f"
    )
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(900)) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val push by animateFloatAsState(if (pressed) 0.92f else 1f, label = "push")
    val flag = remember(name) { flagOf(name) }
    val rise = Modifier.graphicsLayer {
        alpha = enter.value
        translationY = (1f - enter.value) * 140f
        rotationX = (1f - enter.value) * 30f
    }

    val spin by rememberInfiniteTransition(label = "orb").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isRunning) 4000 else 12000, easing = LinearEasing)),
        label = "spin"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Night)) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                listOf(
                    Offset(w * (0.2f + 0.2f * flow), h * 0.08f) to if (isRunning) Mint else Color(0xFF1C7A5A),
                    Offset(w * (0.95f - 0.2f * flow), h * 0.28f) to Color(0xFF0E7490)
                ).forEach { (c, color) ->
                    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), c, w * 0.85f), w * 0.85f, c)
                }
                for (i in 0 until 34) {
                    val y = ((i * 0.137f + flow * (if (i % 2 == 0) 0.06f else 0.03f)) % 1f) * h
                    drawCircle(Ink.copy(alpha = 0.18f), 1.6.dp.toPx(), Offset((i * 0.618f % 1f) * w, h - y))
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.cactus_icon), null,
                        Modifier.size(52.dp).shadow(14.dp, CircleShape, spotColor = Mint).clip(CircleShape))
                    Text("Cactus VPN", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                    Text("＋", color = Ink, fontSize = 30.sp,
                        modifier = Modifier.clip(CircleShape).clickable { onAction(MainAction.ImportClipboard) }.padding(8.dp))
                }

                Box(
                    modifier = Modifier.size(236.dp).graphicsLayer { scaleX = push; scaleY = push }.clip(CircleShape)
                        .clickable(press, indication = null) { onAction(MainAction.ToggleService) },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2
                        val main = if (isRunning) Mint else Color(0xFF2C8C6A)
                        for (k in 0..2) {
                            val p = (flow + k / 3f) % 1f
                            drawCircle(main.copy(alpha = (1f - p) * 0.5f), r * (0.7f + 0.3f * p), style = Stroke(2.dp.toPx()))
                        }
                        drawCircle(Brush.radialGradient(listOf(main.copy(alpha = 0.6f), Color.Transparent), center, r), r)
                        drawCircle(Color.Black.copy(alpha = 0.45f), r * 0.68f, center + Offset(0f, 12.dp.toPx()))
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xFFB8FFE0), main, Color(0xFF04281B)),
                                center - Offset(r * 0.22f, r * 0.34f), r * 1.05f), r * 0.68f
                        )
                        rotate(spin) {
                            drawCircle(Brush.sweepGradient(listOf(Color.Transparent, Color.White, Color.Transparent, Pink, Color.Transparent)),
                                r * 0.68f, style = Stroke(4.dp.toPx()))
                        }
                        drawOval(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                            center.y - r * 0.64f, center.y - r * 0.18f),
                            Offset(center.x - r * 0.4f, center.y - r * 0.64f),
                            androidx.compose.ui.geometry.Size(r * 0.8f, r * 0.42f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(64.dp).graphicsLayer {
                            val beat = 1f + 0.1f * kotlin.math.sin(flow * 6.2832f)
                            scaleX = beat
                            scaleY = beat
                        }) {
                            val r = size.minDimension * 0.38f
                            listOf(15.dp.toPx() to Color.White.copy(alpha = 0.3f), 7.dp.toPx() to Color.White).forEach { (width, color) ->
                                drawArc(color, -55f, 290f, false, Offset(center.x - r, center.y - r),
                                    androidx.compose.ui.geometry.Size(r * 2, r * 2), style = Stroke(width, cap = StrokeCap.Round))
                                drawLine(color, Offset(center.x, center.y - r * 1.25f), Offset(center.x, center.y - r * 0.15f),
                                    strokeWidth = width, cap = StrokeCap.Round)
                            }
                        }
                        Text(if (isRunning) "قطع اتصال" else "اتصال", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        if (isRunning) Text(String.format(java.util.Locale.US, "%02d:%02d:%02d",
                            seconds / 3600, seconds / 60 % 60, seconds % 60), color = Color.White, fontSize = 15.sp)
                    }
                }

                Column(rise.fillMaxWidth().glass()) {
                    Canvas(Modifier.fillMaxWidth().height(130.dp).padding(10.dp)) {
                        val w = size.width
                        val h = size.height
                        val step = 11.dp.toPx()
                        var x = 0f
                        while (x < w) {
                            var y = 0f
                            while (y < h) {
                                val wave = kotlin.math.sin(x / w * 11f) + kotlin.math.cos(y / h * 7f + x / w * 5f)
                                if (wave > -0.35f) drawCircle(Ink.copy(alpha = 0.13f), 2.dp.toPx(), Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                        val from = Offset(w * 0.76f, h * 0.72f)
                        val to = Offset(w * 0.22f, h * 0.42f)
                        val path = Path().apply {
                            moveTo(from.x, from.y)
                            cubicTo(w * 0.64f, h * 0.05f, w * 0.36f, 0f, to.x, to.y)
                        }
                        drawPath(path, Mint.copy(alpha = if (isRunning) 0.9f else 0.35f),
                            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -flow * 96f)))
                        listOf(from to Color.White, to to Mint).forEach { (p, color) ->
                            drawCircle(color.copy(alpha = 0.35f * (1f - flow)), (8f + 22f * flow).dp.toPx(), p)
                            drawCircle(color, 6.dp.toPx(), p)
                        }
                        if (isRunning) {
                            val measure = PathMeasure().apply { setPath(path, false) }
                            drawCircle(Pink, 5.dp.toPx(), measure.getPosition(measure.length * flow))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("🇮🇷 شما", color = Ink, fontSize = 13.sp)
                        Text("خروجی $flag", color = Mint, fontSize = 13.sp)
                    }
                    Text(status, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clickable { onAction(MainAction.TestCurrentServer) }.padding(12.dp))
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                        StatCard("↓ دانلود", speed(down), Mint, Modifier.weight(1f))
                        StatCard("↑ آپلود", speed(up), Pink, Modifier.weight(1f))
                        StatCard("مصرف", amount(total), Ink, Modifier.weight(1f))
                    }
                }

                Row(rise.fillMaxWidth().glass().clickable { showServers = true }.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(flag, fontSize = 34.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("سرور انتخابی", color = Muted, fontSize = 12.sp)
                        Text(name, color = Ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("تغییر ‹", color = Mint, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(130.dp))
            }
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth()
                    .shadow(18.dp, RoundedCornerShape(28.dp), spotColor = Mint).glass()
                    .border(2.dp, Brush.linearGradient(listOf(Color.Transparent, Mint, Pink, Color.Transparent),
                        start = Offset(flow * 1800f - 600f, 0f), end = Offset(flow * 1800f, 0f)), RoundedCornerShape(28.dp))
                    .padding(8.dp)
            ) {
                Action("🏠", "خانه", Modifier.weight(1f), 0) {}
                Action("🌍", "سرورها", Modifier.weight(1f), 1) { showServers = true }
                Action("📷", "اسکن", Modifier.weight(1f), 2) { onAction(MainAction.ImportQRcode) }
                Action("🔄", "آپدیت", Modifier.weight(1f), 3) { onAction(MainAction.UpdateSubscriptions) }
                Action("⚙️", "منو", Modifier.weight(1f), 4) { onMenu() }
            }
        }

        AnimatedVisibility(showServers, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            BackHandler { showServers = false }
            androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = Night, contentColor = Ink) {
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                Box(Modifier.weight(1f)) { serverList { showServers = false } }
                Text("بازگشت به خانه", color = Night, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(18.dp)).background(Mint)
                        .clickable { showServers = false }.padding(14.dp))
            }
            }
        }
    }
}

private fun Modifier.glass(): Modifier = this
    .clip(RoundedCornerShape(28.dp))
    .background(Brush.verticalGradient(listOf(Color(0xF21A3A2D), Color(0xF20A1913))))
    .border(1.dp, Brush.verticalGradient(listOf(Color(0x66B8FFE0), Color(0x142EE59D))), RoundedCornerShape(28.dp))

@Composable
private fun StatCard(title: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Muted, fontSize = 12.sp)
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
    }
}

@Composable
private fun Action(icon: String, label: String, modifier: Modifier, index: Int, onClick: () -> Unit) {
    val t by rememberInfiniteTransition(label = "nav").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "t"
    )
    // each icon hops in turn, like a wave
    val p = (t - index * 0.14f + 1f) % 1f
    val hop = if (p < 0.3f) kotlin.math.sin(p / 0.3f * 3.1416f) else 0f
    Column(modifier.clip(RoundedCornerShape(24.dp)).clickable { onClick() }.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(38.dp)) { drawCircle(Mint.copy(alpha = 0.1f + 0.3f * hop)) }
            Text(icon, fontSize = 22.sp, modifier = Modifier.graphicsLayer {
                translationY = -hop * 10.dp.toPx()
                rotationZ = kotlin.math.sin(p * 40f) * 14f * hop
                scaleX = 1f + 0.3f * hop
                scaleY = 1f + 0.3f * hop
            })
        }
        Text(label, color = if (hop > 0.4f) Mint else Ink, fontSize = 11.sp)
    }
}

/** First flag emoji in the server name, skipping the home flag. */
private fun flagOf(name: String): String {
    val c = name.codePoints().toArray()
    var i = 0
    while (i < c.size - 1) {
        if (c[i] in 0x1F1E6..0x1F1FF && c[i + 1] in 0x1F1E6..0x1F1FF) {
            val f = String(c, i, 2)
            if (f != "🇮🇷") return f
            i += 2
        } else i++
    }
    return "🌍"
}

private fun amount(bytes: Long): String =
    if (bytes >= 1_048_576L) String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
    else (bytes / 1024L).toString() + " KB"

private fun speed(bytes: Long): String =
    if (bytes >= 1_048_576L) String.format(java.util.Locale.US, "%.1f MB/s", bytes / 1_048_576.0)
    else (bytes / 1024L).toString() + " KB/s"
