package com.kisandwaar.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Design 1 palette (Pawan-approved mockup, 24 Dec 2026)
val Emerald900 = Color(0xFF043D2B)
val Emerald800 = Color(0xFF065F46)
val Emerald700 = Color(0xFF047857)
val Emerald500 = Color(0xFF10B981)
val MintBg = Color(0xFFF2F8F3)
val MintStrip = Color(0xFFE7F6EC)
val TintGreen = Color(0xFFDCF2E3)
val TintBlue = Color(0xFFDCEBFA)
val TintPeach = Color(0xFFFDE3D8)
val TintLavender = Color(0xFFE3E0FA)
val AccentBlue = Color(0xFF2563EB)
val AccentPeach = Color(0xFFE0653A)
val AccentPurple = Color(0xFF6D28D9)
val MutedInk = Color(0xFF5B6B62)

enum class KdIcon { Sprout, Sugarcane, Doc, Woman, Building, Wheat, Chart, Home, Bell, Pin, Chevron, Clock, Bars, Person, Calendar, Money, Map, Bank, Check, Refresh, Back, Volume, Moon, Sun, Search, Share, Star, Info }

@Composable
fun KdIconView(icon: KdIcon, tint: Color, size: Dp = 34.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawKdIcon(icon, tint) }
}

private fun DrawScope.drawKdIcon(icon: KdIcon, c: Color) {
    val w = size.minDimension
    val sw = w * 0.075f
    val st = Stroke(width = sw, cap = StrokeCap.Round)
    fun p(x: Float, y: Float) = Offset(x * w, y * w)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, col: Color = c, width: Float = sw) =
        drawLine(col, p(x1, y1), p(x2, y2), strokeWidth = width, cap = StrokeCap.Round)
    fun circ(x: Float, y: Float, r: Float, fill: Boolean = false) =
        if (fill) drawCircle(c, r * w, p(x, y)) else drawCircle(c, r * w, p(x, y), style = st)
    fun path(block: Path.() -> Unit, fill: Boolean = false) {
        val path = Path().apply(block)
        if (fill) drawPath(path, c) else drawPath(path, c, style = st)
    }
    when (icon) {
        KdIcon.Sprout -> {
            line(0.5f, 0.92f, 0.5f, 0.45f)
            path({ moveTo(0.5f * w, 0.48f * w); quadraticBezierTo(0.18f * w, 0.48f * w, 0.14f * w, 0.14f * w); quadraticBezierTo(0.46f * w, 0.16f * w, 0.5f * w, 0.48f * w) })
            path({ moveTo(0.5f * w, 0.40f * w); quadraticBezierTo(0.82f * w, 0.40f * w, 0.86f * w, 0.08f * w); quadraticBezierTo(0.54f * w, 0.10f * w, 0.5f * w, 0.40f * w) })
            line(0.28f, 0.92f, 0.72f, 0.92f)
        }
        KdIcon.Sugarcane -> {
            for (x in listOf(0.34f, 0.5f, 0.66f)) {
                line(x, 0.38f, x, 0.94f)
                line(x - 0.045f, 0.58f, x + 0.045f, 0.58f); line(x - 0.045f, 0.76f, x + 0.045f, 0.76f)
            }
            path({ moveTo(0.5f * w, 0.4f * w); quadraticBezierTo(0.2f * w, 0.34f * w, 0.14f * w, 0.06f * w); quadraticBezierTo(0.42f * w, 0.12f * w, 0.5f * w, 0.4f * w) })
            path({ moveTo(0.5f * w, 0.4f * w); quadraticBezierTo(0.8f * w, 0.34f * w, 0.86f * w, 0.06f * w); quadraticBezierTo(0.58f * w, 0.12f * w, 0.5f * w, 0.4f * w) })
            line(0.5f, 0.4f, 0.5f, 0.1f)
        }
        KdIcon.Doc -> {
            drawRoundRect(c, p(0.22f, 0.1f), Size(0.52f * w, 0.68f * w), CornerRadius(0.06f * w), style = st)
            line(0.34f, 0.3f, 0.62f, 0.3f); line(0.34f, 0.44f, 0.62f, 0.44f); line(0.34f, 0.58f, 0.52f, 0.58f)
            circ(0.68f, 0.72f, 0.15f)
            line(0.62f, 0.72f, 0.67f, 0.77f); line(0.67f, 0.77f, 0.75f, 0.66f)
            line(0.62f, 0.84f, 0.58f, 0.96f); line(0.74f, 0.84f, 0.78f, 0.96f)
        }
        KdIcon.Woman -> {
            circ(0.5f, 0.3f, 0.16f)
            path({ moveTo(0.5f * w, 0.1f * w); quadraticBezierTo(0.16f * w, 0.22f * w, 0.2f * w, 0.92f * w) })
            path({ moveTo(0.5f * w, 0.1f * w); quadraticBezierTo(0.84f * w, 0.22f * w, 0.8f * w, 0.92f * w) })
            path({ moveTo(0.26f * w, 0.92f * w); quadraticBezierTo(0.3f * w, 0.58f * w, 0.5f * w, 0.54f * w); quadraticBezierTo(0.7f * w, 0.58f * w, 0.74f * w, 0.92f * w) })
            circ(0.72f, 0.78f, 0.055f, fill = true)
        }
        KdIcon.Building -> {
            line(0.5f, 0.06f, 0.5f, 0.2f); line(0.5f, 0.08f, 0.66f, 0.12f); line(0.66f, 0.12f, 0.5f, 0.17f)
            path({ moveTo(0.2f * w, 0.42f * w); quadraticBezierTo(0.5f * w, 0.12f * w, 0.8f * w, 0.42f * w) })
            line(0.14f, 0.46f, 0.86f, 0.46f)
            for (x in listOf(0.24f, 0.4f, 0.56f, 0.72f)) line(x, 0.56f, x, 0.78f)
            line(0.14f, 0.84f, 0.86f, 0.84f); line(0.1f, 0.94f, 0.9f, 0.94f)
        }
        KdIcon.Wheat -> {
            line(0.5f, 0.96f, 0.5f, 0.3f)
            for (i in 0..3) {
                val y = 0.22f + i * 0.16f
                path({ moveTo(0.5f * w, (y + 0.14f) * w); quadraticBezierTo(0.22f * w, (y + 0.08f) * w, 0.24f * w, y * w); quadraticBezierTo(0.46f * w, y * w, 0.5f * w, (y + 0.14f) * w) })
                path({ moveTo(0.5f * w, (y + 0.14f) * w); quadraticBezierTo(0.78f * w, (y + 0.08f) * w, 0.76f * w, y * w); quadraticBezierTo(0.54f * w, y * w, 0.5f * w, (y + 0.14f) * w) })
            }
        }
        KdIcon.Chart -> {
            line(0.14f, 0.12f, 0.14f, 0.88f); line(0.14f, 0.88f, 0.9f, 0.88f)
            path({ moveTo(0.2f * w, 0.7f * w); lineTo(0.42f * w, 0.48f * w); lineTo(0.58f * w, 0.6f * w); lineTo(0.84f * w, 0.26f * w) })
            line(0.7f, 0.24f, 0.86f, 0.24f); line(0.86f, 0.24f, 0.86f, 0.4f)
        }
        KdIcon.Home -> {
            path({ moveTo(0.14f * w, 0.48f * w); lineTo(0.5f * w, 0.14f * w); lineTo(0.86f * w, 0.48f * w) })
            path({ moveTo(0.24f * w, 0.4f * w); lineTo(0.24f * w, 0.86f * w); lineTo(0.76f * w, 0.86f * w); lineTo(0.76f * w, 0.4f * w) })
            drawRoundRect(c, p(0.42f, 0.6f), Size(0.16f * w, 0.26f * w), CornerRadius(0.03f * w), style = st)
        }
        KdIcon.Bell -> {
            path({ moveTo(0.28f * w, 0.78f * w); quadraticBezierTo(0.28f * w, 0.34f * w, 0.5f * w, 0.3f * w); quadraticBezierTo(0.72f * w, 0.34f * w, 0.72f * w, 0.78f * w) })
            line(0.2f, 0.78f, 0.8f, 0.78f); circ(0.5f, 0.88f, 0.06f, fill = true); line(0.5f, 0.3f, 0.5f, 0.18f)
        }
        KdIcon.Pin -> {
            path({ moveTo(0.5f * w, 0.94f * w); quadraticBezierTo(0.16f * w, 0.58f * w, 0.2f * w, 0.34f * w); quadraticBezierTo(0.26f * w, 0.1f * w, 0.5f * w, 0.1f * w); quadraticBezierTo(0.74f * w, 0.1f * w, 0.8f * w, 0.34f * w); quadraticBezierTo(0.84f * w, 0.58f * w, 0.5f * w, 0.94f * w) })
            circ(0.5f, 0.36f, 0.12f)
        }
        KdIcon.Chevron -> path({ moveTo(0.36f * w, 0.18f * w); lineTo(0.66f * w, 0.5f * w); lineTo(0.36f * w, 0.82f * w) })
        KdIcon.Clock -> { circ(0.5f, 0.5f, 0.38f); line(0.5f, 0.5f, 0.5f, 0.3f); line(0.5f, 0.5f, 0.66f, 0.58f) }
        KdIcon.Bars -> { line(0.24f, 0.86f, 0.24f, 0.52f, width = sw * 1.7f); line(0.5f, 0.86f, 0.5f, 0.24f, width = sw * 1.7f); line(0.76f, 0.86f, 0.76f, 0.42f, width = sw * 1.7f) }
        KdIcon.Person -> { circ(0.5f, 0.32f, 0.18f); path({ moveTo(0.18f * w, 0.9f * w); quadraticBezierTo(0.22f * w, 0.58f * w, 0.5f * w, 0.58f * w); quadraticBezierTo(0.78f * w, 0.58f * w, 0.82f * w, 0.9f * w) }) }
        KdIcon.Calendar -> {
            drawRoundRect(c, p(0.14f, 0.2f), Size(0.72f * w, 0.66f * w), CornerRadius(0.08f * w), style = st)
            line(0.14f, 0.4f, 0.86f, 0.4f); line(0.32f, 0.1f, 0.32f, 0.28f); line(0.68f, 0.1f, 0.68f, 0.28f)
            circ(0.34f, 0.58f, 0.04f, true); circ(0.52f, 0.58f, 0.04f, true); circ(0.34f, 0.74f, 0.04f, true)
        }
        KdIcon.Money -> { circ(0.5f, 0.5f, 0.4f); line(0.36f, 0.3f, 0.64f, 0.3f); line(0.36f, 0.42f, 0.64f, 0.42f); path({ moveTo(0.38f * w, 0.3f * w); quadraticBezierTo(0.66f * w, 0.44f * w, 0.42f * w, 0.56f * w); lineTo(0.64f * w, 0.78f * w) }) }
        KdIcon.Map -> {
            path({ moveTo(0.14f * w, 0.24f * w); lineTo(0.38f * w, 0.14f * w); lineTo(0.62f * w, 0.24f * w); lineTo(0.86f * w, 0.14f * w); lineTo(0.86f * w, 0.76f * w); lineTo(0.62f * w, 0.86f * w); lineTo(0.38f * w, 0.76f * w); lineTo(0.14f * w, 0.86f * w); close() })
            line(0.38f, 0.14f, 0.38f, 0.76f); line(0.62f, 0.24f, 0.62f, 0.86f)
        }
        KdIcon.Bank -> {
            path({ moveTo(0.12f * w, 0.36f * w); lineTo(0.5f * w, 0.12f * w); lineTo(0.88f * w, 0.36f * w) })
            for (x in listOf(0.24f, 0.42f, 0.6f, 0.76f)) line(x, 0.46f, x, 0.72f)
            line(0.12f, 0.82f, 0.88f, 0.82f)
        }
        KdIcon.Check -> { circ(0.5f, 0.5f, 0.4f); path({ moveTo(0.32f * w, 0.52f * w); lineTo(0.45f * w, 0.66f * w); lineTo(0.7f * w, 0.36f * w) }) }
        KdIcon.Refresh -> {
            path({ moveTo(0.82f * w, 0.34f * w); quadraticBezierTo(0.68f * w, 0.14f * w, 0.46f * w, 0.16f * w); quadraticBezierTo(0.18f * w, 0.2f * w, 0.16f * w, 0.5f * w); quadraticBezierTo(0.18f * w, 0.82f * w, 0.5f * w, 0.86f * w); quadraticBezierTo(0.76f * w, 0.88f * w, 0.86f * w, 0.66f * w) })
            path({ moveTo(0.66f * w, 0.32f * w); lineTo(0.84f * w, 0.3f * w); lineTo(0.82f * w, 0.5f * w) })
        }
        KdIcon.Back -> path({ moveTo(0.66f * w, 0.16f * w); lineTo(0.32f * w, 0.5f * w); lineTo(0.66f * w, 0.84f * w) })
        KdIcon.Volume -> {
            path({ moveTo(0.16f * w, 0.4f * w); lineTo(0.34f * w, 0.4f * w); lineTo(0.58f * w, 0.2f * w); lineTo(0.58f * w, 0.8f * w); lineTo(0.34f * w, 0.6f * w); lineTo(0.16f * w, 0.6f * w); close() })
            path({ moveTo(0.68f * w, 0.34f * w); quadraticBezierTo(0.84f * w, 0.5f * w, 0.68f * w, 0.66f * w) })
        }
        KdIcon.Moon -> path({ moveTo(0.72f * w, 0.12f * w); quadraticBezierTo(0.3f * w, 0.22f * w, 0.3f * w, 0.52f * w); quadraticBezierTo(0.3f * w, 0.82f * w, 0.72f * w, 0.9f * w); quadraticBezierTo(0.5f * w, 0.72f * w, 0.5f * w, 0.5f * w); quadraticBezierTo(0.5f * w, 0.28f * w, 0.72f * w, 0.12f * w) })
        KdIcon.Sun -> { circ(0.5f, 0.5f, 0.2f); for (a in 0..7) { val dx = kotlin.math.cos(a * Math.PI / 4).toFloat(); val dy = kotlin.math.sin(a * Math.PI / 4).toFloat(); line(0.5f + dx * 0.3f, 0.5f + dy * 0.3f, 0.5f + dx * 0.42f, 0.5f + dy * 0.42f) } }
        KdIcon.Search -> { circ(0.42f, 0.42f, 0.28f); line(0.63f, 0.63f, 0.86f, 0.86f) }
        KdIcon.Share -> { circ(0.24f, 0.5f, 0.1f); circ(0.76f, 0.2f, 0.1f); circ(0.76f, 0.8f, 0.1f); line(0.33f, 0.44f, 0.67f, 0.26f); line(0.33f, 0.56f, 0.67f, 0.74f) }
        KdIcon.Star -> path({ moveTo(0.5f * w, 0.1f * w); lineTo(0.62f * w, 0.38f * w); lineTo(0.9f * w, 0.4f * w); lineTo(0.68f * w, 0.6f * w); lineTo(0.76f * w, 0.9f * w); lineTo(0.5f * w, 0.72f * w); lineTo(0.24f * w, 0.9f * w); lineTo(0.32f * w, 0.6f * w); lineTo(0.1f * w, 0.4f * w); lineTo(0.38f * w, 0.38f * w); close() })
        KdIcon.Info -> { circ(0.5f, 0.5f, 0.4f); circ(0.5f, 0.32f, 0.045f, true); line(0.5f, 0.46f, 0.5f, 0.7f) }
    }
}

/** Tinted circle + line icon — design-1 card motif. */
@Composable
fun IconCircle(icon: KdIcon, tint: Color, bg: Color, circle: Dp = 76.dp, iconSize: Dp = 46.dp) {
    Box(Modifier.size(circle).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        KdIconView(icon, tint, iconSize)
    }
}

/** White design-1 service card: tinted icon circle, chevron, title, subtitle, accent bar. */
@Composable
fun ServiceCard(
    icon: KdIcon, title: String, sub: String, tint: Color, tintBg: Color,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background == DarkBg
    Card(
        modifier = modifier.shadow(10.dp, RoundedCornerShape(26.dp)).clickable { onClick() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                IconCircle(icon, tint, if (dark) tintBg.copy(alpha = 0.25f) else tintBg)
                KdIconView(KdIcon.Chevron, tint.copy(alpha = 0.55f), 24.dp)
            }
            Spacer(Modifier.height(14.dp))
            Text(title, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, lineHeight = 30.sp)
            Text(sub, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f), lineHeight = 20.sp)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth(0.72f).height(4.dp).clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(tint, tint.copy(alpha = 0.25f)))))
        }
    }
}

/** Inner-screen title block in design-1 language. */
@Composable
fun ScreenHead(icon: KdIcon, title: String, sub: String, tint: Color, tintBg: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconCircle(icon, tint, tintBg, circle = 64.dp, iconSize = 38.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, lineHeight = 34.sp)
            Text(sub, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f), lineHeight = 20.sp)
        }
    }
    Box(Modifier.width(64.dp).height(4.dp).clip(RoundedCornerShape(50))
        .background(Brush.horizontalGradient(listOf(tint, tint.copy(alpha = 0.2f)))))
    Spacer(Modifier.height(12.dp))
}

/** Mini sparkline from real history values. */
@Composable
fun Sparkline(values: List<Int>, color: Color, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    Canvas(modifier) {
        val min = values.min().toFloat(); val max = values.max().toFloat()
        val range = (max - min).coerceAtLeast(1f)
        val pts = values.mapIndexed { i, v ->
            Offset(size.width * i / (values.size - 1), size.height * (1f - (v - min) / range * 0.85f - 0.07f))
        }
        val fill = Path().apply {
            moveTo(pts.first().x, size.height)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(pts.last().x, size.height); close()
        }
        drawPath(fill, color.copy(alpha = 0.15f))
        for (i in 0 until pts.size - 1) drawLine(color, pts[i], pts[i + 1], strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawCircle(color, 5f, pts.last())
    }
}

/** Emerald hero decoration: curved field lines + wheat silhouette, drawn, no image asset. */
@Composable
fun HeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val lineCol = Color.White.copy(alpha = 0.13f)
        for (i in 0..5) {
            val y = size.height * (0.62f + i * 0.075f)
            val path = Path().apply {
                moveTo(size.width * 0.3f, size.height)
                quadraticBezierTo(size.width * 0.62f, y, size.width * 1.02f, y - size.height * 0.06f)
            }
            drawPath(path, lineCol, style = Stroke(2.5f))
        }
        for (i in 0..2) {
            val path = Path().apply {
                moveTo(size.width * (0.78f + i * 0.09f), -size.height * 0.1f)
                quadraticBezierTo(size.width * (0.7f + i * 0.1f), size.height * 0.45f, size.width * (0.86f + i * 0.08f), size.height * 0.95f)
            }
            drawPath(path, Color.White.copy(alpha = 0.09f), style = Stroke(2f))
        }
        // wheat stalk right side
        val cx = size.width * 0.93f
        drawLine(Color.White.copy(alpha = 0.16f), Offset(cx, size.height * 0.98f), Offset(cx, size.height * 0.3f), 3f, StrokeCap.Round)
        for (i in 0..4) {
            val y = size.height * (0.32f + i * 0.11f)
            drawOval(Color.White.copy(alpha = 0.14f), Offset(cx - size.width * 0.045f, y), Size(size.width * 0.04f, size.height * 0.09f))
            drawOval(Color.White.copy(alpha = 0.14f), Offset(cx + size.width * 0.008f, y), Size(size.width * 0.04f, size.height * 0.09f))
        }
    }
}
