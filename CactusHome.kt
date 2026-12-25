package com.v2ray.ang.ui.mobile.main.component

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

    val spin by rememberInfiniteTransition(label = "orb").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isRunning) 4000 else 12000, easing = LinearEasing)),
        label = "spin"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(if (isRunning) Color(0xFF0F3D2A) else Color(0xFF0C1F18), Night, Night)))
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.cactus_icon), null, Modifier.size(44.dp).clip(CircleShape))
                Text("Cactus VPN", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                Text("☰", color = Ink, fontSize = 26.sp,
                    modifier = Modifier.clip(CircleShape).clickable { onMenu() }.padding(10.dp))
            }

            Box(
                modifier = Modifier.padding(top = 18.dp).size(250.dp).clip(CircleShape)
                    .clickable { onAction(MainAction.ToggleService) },
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val line = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(Mint.copy(alpha = if (isRunning) 0.16f else 0.06f))
                    listOf(0f to Mint, 180f to Pink).forEach { (offset, color) ->
                        drawArc(color, spin + offset, 100f, false, Offset(line.width, line.width),
                            size.copy(width = size.width - line.width * 2, height = size.height - line.width * 2), style = line)
                    }
                    drawCircle(if (isRunning) Mint else Panel, radius = size.minDimension * 0.34f)
                    val sign = if (isRunning) Night else Mint
                    val r = size.minDimension * 0.12f
                    val bold = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(sign, -55f, 290f, false, Offset(center.x - r, center.y - r),
                        androidx.compose.ui.geometry.Size(r * 2, r * 2), style = bold)
                    drawLine(sign, Offset(center.x, center.y - r * 1.35f), Offset(center.x, center.y - r * 0.2f),
                        strokeWidth = bold.width, cap = StrokeCap.Round)
                }
            }

            Text(if (isRunning) "متصل هستید" else "برای اتصال لمس کنید", color = if (isRunning) Mint else Ink,
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (isRunning) {
                Text(String.format(java.util.Locale.US, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60),
                    color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Light)
            }
            Text(status, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.clickable { onAction(MainAction.TestCurrentServer) }.padding(6.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("دانلود ↓", speed(down), Mint, Modifier.weight(1f))
                StatCard("آپلود ↑", speed(up), Pink, Modifier.weight(1f))
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Panel)
                    .border(1.dp, Mint.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .clickable { showServers = true }.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("سرور انتخابی", color = Muted, fontSize = 12.sp)
                    Text(name, color = Ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("تغییر ‹", color = Mint, fontWeight = FontWeight.Bold)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Action("📋", "افزودن لینک", Modifier.weight(1f)) { onAction(MainAction.ImportClipboard) }
                Action("📷", "اسکن QR", Modifier.weight(1f)) { onAction(MainAction.ImportQRcode) }
                Action("🔄", "به‌روزرسانی", Modifier.weight(1f)) { onAction(MainAction.UpdateSubscriptions) }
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

@Composable
private fun StatCard(title: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(Panel).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Muted, fontSize = 12.sp)
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Action(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(Panel).clickable { onClick() }.padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(icon, fontSize = 22.sp)
        Text(label, color = Ink, fontSize = 12.sp)
    }
}

private fun speed(bytes: Long): String =
    if (bytes >= 1_048_576L) String.format(java.util.Locale.US, "%.1f MB/s", bytes / 1_048_576.0)
    else (bytes / 1024L).toString() + " KB/s"
