package com.reelscounter.kk.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelscounter.kk.ReelsService
import com.reelscounter.kk.data.Apps
import com.reelscounter.kk.data.ReelEvent
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val PAD = PaddingValues(16.dp, 16.dp, 16.dp, 120.dp)

fun serviceOn(c: Context): Boolean {
    val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    return s.contains(c.packageName + "/" + ReelsService::class.java.name, true) ||
        s.contains(c.packageName + "/.ReelsService", true)
}

@Composable
fun ReelsApp(vm: VM) {
    val ev by vm.events.collectAsState()
    val today by vm.today.collectAsState()
    val total by vm.total.collectAsState()
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf(serviceOn(ctx)) }
    LaunchedEffect(Unit) { while (true) { active = serviceOn(ctx); delay(1500) } }
    BackHandler(tab != 0) { tab = 0 }
    val todayEv = remember(ev, today) { ev.filter { it.day == today } }
    val perDay = remember(ev, today) { (0..6).map { i -> val d = today - 6 + i; d to ev.count { it.day == d } } }
    val streak = remember(ev, today, vm.limit) { streakOf(ev, today, vm.limit, vm.installDay) }
    CompositionLocalProvider(LocalDark provides vm.dark) {
        Ambient {
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                Crossfade(tab, label = "tab") { t ->
                    when (t) {
                        0 -> TodayScreen(vm, todayEv, total, streak, active)
                        1 -> InsightsScreen(ev, today, perDay, vm.limit)
                        else -> SettingsScreen(vm, active)
                    }
                }
                NavBar(tab, Modifier.align(Alignment.BottomCenter)) { tab = it }
            }
        }
    }
}

@Composable
fun Ring(count: Int, limit: Int, modifier: Modifier) {
    val frac = (count.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f)
    val a by animateFloatAsState(frac, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow), label = "ring")
    val colors = if (count > limit) listOf(Red, Color(0xFFFFB86B), Red) else listOf(Cyan, Blue, Violet, Pink, Cyan)
    Canvas(modifier) {
        val sw = 26.dp.toPx()
        val tl = Offset(sw / 2, sw / 2)
        val sz = Size(size.width - sw, size.height - sw)
        drawArc(color = Color.White.copy(.09f), startAngle = 0f, sweepAngle = 360f, useCenter = false,
            topLeft = tl, size = sz, style = Stroke(width = sw, cap = StrokeCap.Round))
        rotate(-90f) {
            drawArc(brush = Brush.sweepGradient(colors), startAngle = 0f, sweepAngle = 360f * a, useCenter = false,
                topLeft = tl, size = sz, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun StatBox(label: String, value: String, mod: Modifier) = Glass(mod, 18.dp) {
    GText(value, 22, FontWeight.Bold); GText(label, 11, alpha = .65f)
}

@Composable
fun SetupCard(ctx: Context) {
    Glass(Modifier.fillMaxWidth()) {
        GText("Turn on counting", 18, FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        GText("Reels Counter KK counts swipes in Instagram, YouTube Shorts, TikTok and Facebook using an Accessibility service. It never reads or stores what you watch.", 13, alpha = .75f)
        Spacer(Modifier.height(8.dp))
        GText("1. Tap Accessibility, find Reels Counter KK and switch it on.\n2. If the switch is greyed out: tap App info, open the ⋮ menu, choose Allow restricted settings, then try again.", 13, alpha = .75f)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Accessibility", true) { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            Pill("App info", false) {
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
            }
        }
    }
}

@Composable
fun TodayScreen(vm: VM, todayEv: List<ReelEvent>, total: Int, streak: Int, active: Boolean) {
    val count = todayEv.size
    val ms = todayEv.sumOf { it.ms }
    val ctx = LocalContext.current
    val groups = todayEv.groupBy { it.app }
    val next = listOf(100, 500, 1000, 5000, 10000, 50000).firstOrNull { it > total }
    LazyColumn(contentPadding = PAD, verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        item {
            Column(Modifier.fillMaxWidth()) {
                GText("Reels Counter", 30, FontWeight.Bold)
                GText("KK  ·  pure glass", 14, alpha = .6f)
            }
        }
        if (!active) item { SetupCard(ctx) }
        item {
            Box(Modifier.size(270.dp), contentAlignment = Alignment.Center) {
                Ring(count, vm.limit, Modifier.fillMaxSize())
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val n by animateIntAsState(count, spring(stiffness = Spring.StiffnessLow), label = "count")
                    GText("$n", 64, FontWeight.Bold)
                    GText("of ${vm.limit} reels today", 13, alpha = .65f)
                }
            }
        }
        if (count > vm.limit) item {
            Text("You are ${count - vm.limit} over your daily limit", color = Red, fontSize = 14.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Pill("−1", false) { vm.undoOne() }
                Pill("+1 manual", true) { vm.addOne() }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBox("Watch time", fmtMs(ms), Modifier.weight(1f))
                StatBox("Under-limit streak", "${streak}d", Modifier.weight(1f))
                StatBox("All time", "$total", Modifier.weight(1f))
            }
        }
        item {
            Glass(Modifier.fillMaxWidth()) {
                GText("By app", 18, FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                if (groups.isEmpty()) GText("No reels counted yet today.", 13, alpha = .6f)
                groups.entries.sortedByDescending { it.value.size }.forEach { (name, list) ->
                    Row(Modifier.fillMaxWidth()) {
                        GText(name, 14, mod = Modifier.weight(1f))
                        GText("${list.size} · ${fmtMs(list.sumOf { it.ms })}", 13, alpha = .7f)
                    }
                    Spacer(Modifier.height(4.dp))
                    Bar(list.size.toFloat() / count, Color(Apps.colorOf(name)))
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        item {
            Glass(Modifier.fillMaxWidth()) {
                GText("Milestone", 18, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                if (next == null) GText("Legend status unlocked.", 14, alpha = .8f)
                else {
                    GText("$next reels all-time  ·  ${next - total} to go", 14, alpha = .8f)
                    Spacer(Modifier.height(8.dp))
                    Bar(total.toFloat() / next, Cyan)
                }
            }
        }
    }
}

@Composable
fun BarCol(count: Int, max: Int, over: Boolean, label: String, mod: Modifier) {
    val h by animateFloatAsState(count.toFloat() / max, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "h")
    Column(mod.fillMaxHeight(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
        GText("$count", 11, alpha = .7f)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth(.6f).height((110f * h).dp).clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(if (over) listOf(Red, Color(0xFFFFB86B)) else listOf(Cyan, Blue))))
        Spacer(Modifier.height(6.dp))
        GText(label, 11, alpha = .7f)
    }
}

@Composable
fun InsightsScreen(ev: List<ReelEvent>, today: Long, perDay: List<Pair<Long, Int>>, limit: Int) {
    val ctx = LocalContext.current
    val week = perDay.sumOf { it.second }
    val weekMs = ev.filter { it.day >= today - 6 }.sumOf { it.ms }
    val maxV = perDay.maxOf { it.second }.coerceAtLeast(1)
    val hi = perDay.maxByOrNull { it.second }
    val lo = perDay.minByOrNull { it.second }
    val fmt = remember { DateTimeFormatter.ofPattern("EEE d MMM") }
    val counts = remember(ev) { ev.groupingBy { it.day }.eachCount() }
    LazyColumn(contentPadding = PAD, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { GText("Insights", 30, FontWeight.Bold) }
        item {
            Glass(Modifier.fillMaxWidth()) {
                GText("Last 7 days", 18, FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().height(180.dp), verticalAlignment = Alignment.Bottom) {
                    perDay.forEach { (d, c) -> BarCol(c, maxV, c > limit, dayLabel(d), Modifier.weight(1f)) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBox("7-day total", "$week", Modifier.weight(1f))
                StatBox("Daily average", "${week / 7}", Modifier.weight(1f))
                StatBox("Time scrolled", fmtMs(weekMs), Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBox("Busiest day", hi?.let { dayLabel(it.first) + " " + it.second } ?: "-", Modifier.weight(1f))
                StatBox("Calmest day", lo?.let { dayLabel(it.first) + " " + it.second } ?: "-", Modifier.weight(1f))
                StatBox("Last 30 days", "${ev.size}", Modifier.weight(1f))
            }
        }
        item {
            Glass(Modifier.fillMaxWidth(), onClick = {
                val text = "I scrolled $week reels this week (about ${fmtMs(weekMs)}). Tracked with Reels Counter KK."
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text), "Share your week"))
            }) {
                GText("Share this week", 16, FontWeight.SemiBold)
                GText("Send your weekly reel count to a friend", 12, alpha = .6f)
            }
        }
        item {
            Glass(Modifier.fillMaxWidth()) {
                GText("History", 18, FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                (0..13).map { today - it }.forEach { d ->
                    val c = counts[d] ?: 0
                    Row(Modifier.fillMaxWidth()) {
                        GText(LocalDate.ofEpochDay(d).format(fmt), 13, mod = Modifier.weight(1f))
                        GText("$c", 13, FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Bar(c.toFloat() / limit.coerceAtLeast(1), if (c > limit) Red else Cyan)
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: VM, active: Boolean) {
    val ctx = LocalContext.current
    var confirm by remember { mutableIntStateOf(0) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(PAD), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GText("Settings", 30, FontWeight.Bold)
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GText("Counting service", 16, mod = Modifier.weight(1f))
                Text(if (active) "On" else "Off", color = if (active) Color(0xFF5CE08A) else Red, fontSize = 16.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Accessibility", false) { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                Pill("App info", false) {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                }
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GText("Dark theme", 16, mod = Modifier.weight(1f))
                Switch(vm.dark, vm::changeDark)
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            GText("Daily limit", 16)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("−10", false) { vm.changeLimit(vm.limit - 10) }
                GText("${vm.limit}", 24, FontWeight.Bold, mod = Modifier.padding(horizontal = 18.dp))
                Pill("+10", true) { vm.changeLimit(vm.limit + 10) }
            }
            Spacer(Modifier.height(6.dp))
            GText("A reminder pops up when you pass it, then every 25 reels.", 12, alpha = .6f)
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    GText("Loose detection", 16)
                    GText("Counts every vertical scroll in supported apps. Turn on if reels are not being counted.", 12, alpha = .6f)
                }
                Switch(vm.loose, vm::changeLoose)
            }
        }
        Glass(Modifier.fillMaxWidth(), onClick = { confirm = 1 }) { Text("Reset today's count", color = Red, fontSize = 16.sp) }
        Glass(Modifier.fillMaxWidth(), onClick = { confirm = 2 }) { Text("Erase all data", color = Red, fontSize = 16.sp) }
        Glass(Modifier.fillMaxWidth()) {
            GText("Reels Counter KK 1.0", 16)
            GText("Everything stays on this device. Counting is approximate and depends on the apps' layouts.", 12, alpha = .6f)
        }
    }
    if (confirm != 0) AlertDialog(onDismissRequest = { confirm = 0 },
        confirmButton = { TextButton({ if (confirm == 1) vm.clearToday() else vm.clearAll(); confirm = 0 }) { Text("Confirm") } },
        dismissButton = { TextButton({ confirm = 0 }) { Text("Cancel") } },
        title = { Text(if (confirm == 1) "Reset today's count?" else "Erase all data?") })
}
