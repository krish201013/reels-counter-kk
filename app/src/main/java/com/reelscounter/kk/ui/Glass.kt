package com.reelscounter.kk.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalDark = compositionLocalOf { true }
val Blue = Color(0xFF6C7BFF)
val Cyan = Color(0xFF3DDCFF)
val Violet = Color(0xFFA06BFF)
val Pink = Color(0xFFFF4F9A)
val Red = Color(0xFFFF6B6B)

@Composable fun ink() = if (LocalDark.current) Color.White else Color(0xFF0B1020)

@Composable
fun GText(t: String, size: Int = 15, w: FontWeight = FontWeight.Normal, alpha: Float = 1f, mod: Modifier = Modifier) =
    Text(t, modifier = mod, color = ink().copy(alpha), fontSize = size.sp, fontWeight = w)

@Composable
fun Ambient(content: @Composable BoxScope.() -> Unit) {
    val dark = LocalDark.current
    val bg = if (dark) listOf(Color(0xFF07040F), Color(0xFF0E1020)) else listOf(Color(0xFFF1ECFF), Color(0xFFDCE6FA))
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(bg)).drawBehind {
        fun glow(c: Color, x: Float, y: Float) = drawCircle(
            Brush.radialGradient(listOf(c, Color.Transparent), Offset(size.width * x, size.height * y), size.width * .8f),
            size.width * .8f, Offset(size.width * x, size.height * y))
        glow(Violet.copy(if (dark) .38f else .28f), .1f, .1f)
        glow(Pink.copy(if (dark) .22f else .18f), .95f, .42f)
        glow(Cyan.copy(if (dark) .26f else .22f), .15f, .92f)
    }, content = content)
}

fun Modifier.glass(dark: Boolean, r: Dp = 24.dp): Modifier {
    val s = RoundedCornerShape(r)
    val a = if (dark) 0.10f else 0.55f
    return clip(s)
        .background(Brush.linearGradient(listOf(Color.White.copy(a + .08f), Color.White.copy(a * .4f))))
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(.7f), Violet.copy(.25f), Cyan.copy(.5f))), s)
}

fun Modifier.squish(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.93f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "squish")
    this.graphicsLayer { scaleX = s; scaleY = s }.clickable(src, null, onClick = onClick)
}

@Composable
fun Glass(mod: Modifier = Modifier, r: Dp = 24.dp, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val m = if (onClick != null) mod.squish(onClick) else mod
    Column(m.glass(LocalDark.current, r).padding(16.dp), content = content)
}

@Composable
fun Pill(text: String, sel: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val fill = if (sel) Brush.linearGradient(listOf(Violet, Blue))
    else Brush.linearGradient(listOf(Color.White.copy(.08f), Color.White.copy(.08f)))
    Box(Modifier.squish(onClick).clip(shape).background(fill).border(1.dp, Color.White.copy(.25f), shape)
        .padding(horizontal = 16.dp, vertical = 9.dp)) {
        Text(text, fontSize = 14.sp, color = if (sel) Color.White else ink().copy(.85f))
    }
}

@Composable
fun Bar(frac: Float, color: Color) {
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "bar")
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(.1f))) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
fun NavBar(tab: Int, mod: Modifier, onTab: (Int) -> Unit) {
    val tabs = listOf("Today" to Icons.Default.Home, "Insights" to Icons.Default.DateRange, "Settings" to Icons.Default.Settings)
    Row(mod.navigationBarsPadding().padding(horizontal = 32.dp, vertical = 12.dp)
        .glass(LocalDark.current, 32.dp).padding(8.dp)) {
        tabs.forEachIndexed { i, (l, ic) ->
            val sel = i == tab
            val s by animateFloatAsState(if (sel) 1.25f else 1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium), label = "ni")
            Column(Modifier.weight(1f).squish { onTab(i) }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(ic, l, Modifier.size(24.dp).graphicsLayer { scaleX = s; scaleY = s }, tint = if (sel) Cyan else ink().copy(.6f))
                Text(l, fontSize = 11.sp, color = if (sel) Cyan else ink().copy(.6f))
            }
        }
    }
}
