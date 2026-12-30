package com.tadaffuq.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role as A11yRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tadaffuq.app.ui.theme.T

private val Gold = Color(0xFFF2B84B)

/** موجة بعرض المساحة تبدأ على ارتفاع [y] وتتأرجح بمقدار [amp]؛ [close] يغلقها إلى الأسفل. */
private fun wave(s: Size, y: Float, amp: Float, close: Boolean) = Path().apply {
    moveTo(0f, y)
    cubicTo(s.width * 0.28f, y + amp, s.width * 0.42f, y + amp, s.width * 0.6f, y)
    cubicTo(s.width * 0.74f, y - amp * 0.8f, s.width * 0.88f, y - amp * 0.8f, s.width, y)
    if (close) { lineTo(s.width, s.height); lineTo(0f, s.height); close() }
}

/** رأس خفيف بلون الثيم الداكن وحافة سفلية مموّجة بخط ذهبي. [bleed] ملتصق بأعلى الشاشة، وإلا بطاقة بزوايا. */
@Composable
fun Hero(bleed: Boolean, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val top = T.extra.hero
    val end = lerp(top, Color(0xFF2F6FCB), 0.45f)
    Column(
        modifier.fillMaxWidth()
            .then(if (bleed) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(22.dp)))
            .drawBehind {
                val amp = 9.dp.toPx()
                val y = size.height - 12.dp.toPx()
                val edge = wave(size, y, amp, false)
                val body = Path().apply {
                    addPath(edge)
                    lineTo(size.width, 0f); lineTo(0f, 0f); close()
                }
                val fill = Brush.verticalGradient(listOf(top, end), startY = 0f, endY = size.height * 1.4f)
                if (bleed) drawPath(body, fill) else drawRect(fill)
                drawPath(wave(size, y - 7.dp.toPx(), amp, false), Color.White.copy(alpha = 0.10f), style = Stroke(6.dp.toPx()))
                drawPath(edge, Gold, style = Stroke(2.5.dp.toPx()))
            }
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        content = content,
    )
}

/**
 * بطاقة خدمة: خلفية باستيل بلون القسم، عنوان بلونه وسطر شرح، رسم متجهي خفيف، وموجة أدكن أسفلها عليها سهم.
 * النص يلتف وتكبر البطاقة معه (لا قص عند تكبير الخط).
 */
@Composable
fun ServiceCard(title: String, text: String, @DrawableRes art: Int, tint: Tint, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val dark = isDark()
    val c = if (dark) tint.dark else tint.light
    val card = T.extra.card
    val from = lerp(card, c, if (dark) 0.10f else 0.05f)
    val to = lerp(card, c, if (dark) 0.18f else 0.14f)
    Column(
        modifier.heightIn(min = 104.dp).clip(RoundedCornerShape(20.dp))
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(from, to)))
                drawPath(wave(size, size.height - 26.dp.toPx(), 7.dp.toPx(), true), c.copy(alpha = 0.10f))
                drawPath(wave(size, size.height - 15.dp.toPx(), 6.dp.toPx(), true), c.copy(alpha = 0.16f))
            }
            .clickable(role = A11yRole.Button, onClick = onClick)
            .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 8.dp),
    ) {
        Row {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c)
                Text(text, style = MaterialTheme.typography.labelSmall, color = T.extra.secondaryText)
            }
            Spacer(Modifier.width(6.dp))
            Image(painterResource(art), null, Modifier.size(46.dp))
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.align(Alignment.End).size(24.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = T.extra.onRole, modifier = Modifier.size(18.dp))
        }
    }
}
