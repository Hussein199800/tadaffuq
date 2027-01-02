package com.tadaffuq.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role as A11yRole
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.ui.theme.T
import kotlin.math.cos
import kotlin.math.sin

/** رافد يصب في الحلقة: قسم وسرعته الفعلية الآن ([active] وفيه عمل جارٍ). */
data class Stream(val label: String, val icon: ImageVector, val tint: Tint, val speed: Long, val active: Boolean, val onClick: () -> Unit)

/**
 * حلقة التدفّق: روافد الأقسام تصب فيها، وسماكة كل رافد من سرعته الفعلية، والقوس من التقدم الفعلي.
 * لا حركة حين لا تمر بيانات، ولا رقم حين لا تنزيل: في السكون هي زر [idle].
 */
@Composable
fun FlowRing(streams: List<Stream>, progress: Float?, history: List<Long>, description: String, idleIcon: ImageVector, idleTitle: String, idleText: String, size: Dp = 196.dp, onClick: () -> Unit) {
    val speed = streams.sumOf { it.speed }
    val active = streams.any { it.active }
    val moving = speed > 0 && !LocalReduceMotion.current
    val phase = if (moving) rememberInfiniteTransition(label = "flow").animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "phase").value else 0f
    val dark = isDark()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = streams.map { it.tint.color() }
    val widths = streams.map { s -> animateFloatAsState(if (!s.active) 1.5f else (4f + 8f * (s.speed / 8_000_000f).coerceIn(0f, 1f)), tween(700), label = "w").value }
    val arc = animateFloatAsState(progress ?: 0f, tween(600), label = "arc").value
    val card = T.extra.card
    val line = T.extra.hairline

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth()) {
            streams.forEachIndexed { i, s ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = A11yRole.Button, onClick = s.onClick).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(s.icon, null, tint = colors[i], modifier = Modifier.size(18.dp))
                        Text(s.label, style = MaterialTheme.typography.labelLarge)
                    }
                    if (s.active) Text(Fmt.speed(s.speed), style = MaterialTheme.typography.titleSmall, color = colors[i])
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(size + 46.dp).semantics { contentDescription = description }, contentAlignment = Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.toPx() / 2
                val m = Offset(this.size.width / 2, this.size.height - r - 8.dp.toPx())
                val ring = Brush.sweepGradient(colors + colors.first(), m)
                val glow = if (active) 1f else 0.45f
                drawCircle(Brush.radialGradient(listOf(colors.first().copy(alpha = 0.22f * glow), Color.Transparent), m, r * 1.45f), r * 1.45f, m)
                drawCircle(Brush.radialGradient(0f to card, 0.72f to card.copy(alpha = if (dark) 0.7f else 0.95f), 1f to colors.last().copy(alpha = 0.16f), center = m, radius = r), r, m)
                streams.forEachIndexed { i, s ->
                    var x = this.size.width * (i + 0.5f) / streams.size
                    if (rtl) x = this.size.width - x
                    val side = if (streams.size == 1) -0.4f else (x - m.x) / (this.size.width / 2)
                    val dir = if (side > 0) -1f else 1f
                    val rr = r * (0.94f - 0.055f * i)
                    val a0 = -90f + side * 50f
                    val rad = Math.toRadians(a0.toDouble())
                    val e = Offset(m.x + rr * cos(rad).toFloat(), m.y + rr * sin(rad).toFloat())
                    val t = Math.toRadians(a0 + 90.0 * dir)
                    val pull = r * 0.42f
                    val path = Path().apply {
                        moveTo(x, 0f)
                        cubicTo(x, e.y * 0.7f, e.x - pull * cos(t).toFloat(), e.y - pull * sin(t).toFloat(), e.x, e.y)
                        if (s.active) arcTo(Rect(m, rr), a0, dir * 150f, false)
                    }
                    val c = colors[i]
                    val w = widths[i].dp.toPx()
                    if (!s.active) { drawPath(path, c.copy(alpha = 0.35f), style = Stroke(w, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 14f)))); return@forEachIndexed }
                    fun fade(a: Float) = Brush.verticalGradient(0f to c.copy(alpha = a * 0.3f), 0.18f to c.copy(alpha = a), 0.5f to c.copy(alpha = a * 0.8f), 1f to c.copy(alpha = a * 0.05f), startY = 0f, endY = m.y + r)
                    drawPath(path, fade(0.14f), style = Stroke(w * 3.2f, cap = StrokeCap.Round))
                    drawPath(path, fade(0.95f), style = Stroke(w, cap = StrokeCap.Round))
                    if (moving && s.speed > 0) drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 95f), -phase * 96f * 12)))
                }
                drawCircle(line, r, m, style = Stroke(6.dp.toPx()))
                drawCircle(ring, r, m, alpha = if (active) 0.35f else 0.8f, style = Stroke(if (active) 6.dp.toPx() else 2.5.dp.toPx()))
                if (arc > 0f) drawArc(ring, -90f, arc.coerceIn(0f, 1f) * 360f * (if (rtl) -1 else 1), false, Offset(m.x - r, m.y - r), Size(r * 2, r * 2), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            }
            Column(Modifier.padding(bottom = 8.dp).size(size).clip(CircleShape).clickable(role = A11yRole.Button, onClick = onClick).padding(horizontal = 30.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                if (!active) {
                    Box(Modifier.size(52.dp).clip(CircleShape).then(Modifier), contentAlignment = Alignment.Center) { Icon(idleIcon, null, tint = colors.first(), modifier = Modifier.size(38.dp)) }
                    Text(idleTitle, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Text(idleText, style = MaterialTheme.typography.labelSmall, color = T.extra.secondaryText, textAlign = TextAlign.Center)
                } else {
                    val parts = Fmt.speed(speed).filter { it != '\u2066' && it != '\u2069' }.split(' ', limit = 2)
                    Text(Fmt.iso(parts[0]), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    Text(parts.getOrElse(1) { "" }, style = MaterialTheme.typography.labelMedium, color = T.extra.secondaryText)
                    Spacer(Modifier.height(4.dp))
                    if (history.count { it > 0 } > 2) Wave(history, colors, Modifier.width(size * 0.55f).height(26.dp))
                }
            }
        }
    }
}

/** خط السرعة من عيّنات حقيقية، الأحدث في نهاية اتجاه القراءة. */
@Composable
private fun Wave(history: List<Long>, colors: List<Color>, modifier: Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        val peak = history.max().coerceAtLeast(1).toFloat()
        val step = size.width / (history.size - 1)
        val p = Path()
        history.forEachIndexed { i, v ->
            val x = (i * step).let { if (rtl) size.width - it else it }
            val y = size.height - 2 - (size.height - 6) * v / peak
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        val b = Brush.horizontalGradient(if (colors.size > 1) colors else colors + colors)
        drawPath(p, b, 0.2f, Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(p, b, 1f, Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}
