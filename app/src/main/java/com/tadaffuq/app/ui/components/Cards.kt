package com.tadaffuq.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as A11yRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tadaffuq.app.ui.theme.T

/** تدرّج قسم بدرجتين غامقتين؛ النص الأبيض فوقه بتباين 4.5:1 على الأقل في الوضعين. */
enum class Flow(val from: Color, val to: Color) {
    VIDEO(Color(0xFF5B34D6), Color(0xFFBE2A74)),
    FILES(Color(0xFF1450B4), Color(0xFF0B7585));

    val brush: Brush get() = Brush.linearGradient(listOf(from, to))
}

@Composable
fun Tint.color(): Color = if (isDark()) dark else light

/** سطح هادئ بحافة رفيعة يلمع أعلاها؛ [tint] يلوّنه بخفة ليميّز قسماً أو حالة. */
@Composable
fun Modifier.glass(radius: Int = 24, tint: Color? = null): Modifier {
    val card = T.extra.card
    val line = T.extra.hairline
    val dark = isDark()
    val fill = if (tint == null) listOf((if (dark) Color.White.copy(alpha = 0.04f) else Color.Transparent).compositeOver(card), card)
    else listOf(tint.copy(alpha = if (dark) 0.22f else 0.13f).compositeOver(card), tint.copy(alpha = if (dark) 0.07f else 0.03f).compositeOver(card))
    val edge = if (tint == null) listOf(line, line.copy(alpha = line.alpha * 0.5f)) else listOf(tint.copy(alpha = 0.45f), tint.copy(alpha = 0.16f))
    val shape = RoundedCornerShape(radius.dp)
    return clip(shape).background(Brush.verticalGradient(fill)).border(1.dp, Brush.verticalGradient(edge), shape)
}

/** بطاقة قسم كبيرة بلون القسم: عنوان وشرح وحالة حقيقية، وأيقونة كبيرة باهتة في الخلفية. */
@Composable
fun SectionCard(title: String, text: String, status: String?, icon: ImageVector, flow: Flow, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = flow.from, spotColor = flow.to).clip(RoundedCornerShape(26.dp)).background(flow.brush)
            .clickable(role = A11yRole.Button, onClick = onClick).heightIn(min = 148.dp),
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.12f), modifier = Modifier.align(Alignment.BottomEnd).offset(18.dp, 20.dp).size(112.dp))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(23.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 6.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White)
            if (status != null) Text(status, style = MaterialTheme.typography.labelMedium, color = Color.White,
                modifier = Modifier.padding(top = 4.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 3.dp))
        }
    }
}

/** أداة صغيرة: أيقونة بلونها واسمها وسطر يشرحها أو رقم حقيقي. */
@Composable
fun ToolTile(title: String, text: String, icon: ImageVector, tint: Tint, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = tint.color()
    Column(
        modifier.glass(20).clickable(role = A11yRole.Button, onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.copy(alpha = if (isDark()) 0.18f else 0.13f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c, modifier = Modifier.size(23.dp))
        }
        Text(title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = T.extra.secondaryText, textAlign = TextAlign.Center)
    }
}

/** اختيار بين خيارات متجاورة في كبسولة واحدة. */
@Composable
fun <V> Segments(options: List<Pair<V, String>>, selected: V, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier, onSelect: (V) -> Unit) {
    Row(modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(4.dp)) {
        options.forEach { (v, label) ->
            val on = v == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(CircleShape).background(if (on) color else Color.Transparent)
                    .selectable(on, role = A11yRole.Tab) { onSelect(v) }.padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) T.extra.onRole else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
        }
    }
}

data class AppTab(val route: String, val label: Int, val icon: ImageVector, val tint: Tint)

/** شريط التنقل العائم: كبسولة فوق المحتوى، والتبويب المختار وحده ملوّن. */
@Composable
fun FloatingBar(tabs: List<AppTab>, selected: String?, onSelect: (String) -> Unit) {
    val dark = isDark()
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(32.dp)
        Row(
            Modifier.widthIn(max = 560.dp).fillMaxWidth()
                .shadow(if (dark) 0.dp else 14.dp, shape, ambientColor = Color(0x33142B4A), spotColor = Color(0x33142B4A))
                .clip(shape).background(if (dark) MaterialTheme.colorScheme.surfaceContainerHigh else T.extra.card).border(1.dp, T.extra.hairline, shape).padding(5.dp),
        ) {
            tabs.forEach { t ->
                val on = t.route == selected
                val c = t.tint.color()
                Column(
                    Modifier.weight(1f).heightIn(min = 54.dp).clip(RoundedCornerShape(27.dp)).background(if (on) c.copy(alpha = if (dark) 0.2f else 0.12f) else Color.Transparent)
                        .selectable(on, role = A11yRole.Tab) { onSelect(t.route) }.padding(horizontal = 2.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = if (on) c else T.extra.secondaryText, modifier = Modifier.size(24.dp))
                    Text(stringResource(t.label), style = MaterialTheme.typography.labelSmall, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) c else T.extra.secondaryText, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** أرضية التطبيق: وهج هادئ في الأعلى يذوب في لون الخلفية. */
@Composable
fun Modifier.ground(): Modifier = background(Brush.verticalGradient(0f to T.extra.glow, 0.42f to MaterialTheme.colorScheme.background))

/** زر دائري في رأس الشاشة. */
@Composable
fun RoundAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).glass(24).clickable(role = A11yRole.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
    }
}
