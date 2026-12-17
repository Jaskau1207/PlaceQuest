@file:OptIn(ExperimentalMaterial3Api::class)

package com.placequest.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.placequest.app.data.Status
import kotlin.math.sin
import kotlin.random.Random
import com.placequest.app.ui.theme.Correct
import com.placequest.app.ui.theme.Gold

data class SubjectInfo(val id: String, val label: String, val emoji: String, val color: Color)

val Subjects = listOf(
    SubjectInfo("DSA", "DSA", "", Color(0xFF6366F1)),
    SubjectInfo("CN", "Networks", "", Color(0xFF0EA5E9)),
    SubjectInfo("OOP", "OOPs", "", Color(0xFFEC4899)),
    SubjectInfo("OS", "OS", "", Color(0xFFF59E0B)),
    SubjectInfo("DBMS", "DBMS", "", Color(0xFF10B981))
)

fun subjectInfo(id: String): SubjectInfo = Subjects.firstOrNull { it.id == id } ?: Subjects[0]
fun accentFor(subject: String): Color = subjectInfo(subject).color

@Composable
fun SubjectFilterRow(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected == "All", { onSelect("All") }, label = { Text("All") })
        Subjects.forEach { s ->
            FilterChip(selected == s.id, { onSelect(s.id) }, label = { Text(s.label) })
        }
    }
}

@Composable
fun statusColor(status: Status): Color = when (status) {
    Status.COMPLETED -> Correct
    Status.IN_PROGRESS -> Gold
    Status.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    diameter: Dp = 56.dp,
    stroke: Dp = 6.dp,
    content: @Composable () -> Unit = {}
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800), label = "ring")
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val topLeft = Offset(w / 2, w / 2)
            val arc = Size(this.size.width - w, this.size.height - w)
            drawArc(color.copy(alpha = 0.18f), 0f, 360f, false, topLeft, arc, style = Stroke(w))
            if (animated > 0f) {
                drawArc(color, -90f, 360f * animated, false, topLeft, arc, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

@Composable
fun StatusChip(status: Status, modifier: Modifier = Modifier) {
    val c = statusColor(status)
    Surface(modifier, shape = CircleShape, color = c.copy(alpha = 0.14f)) {
        Text(
            status.label, color = c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CodeBlock(code: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Color(0xFF0B1020)) {
        Text(
            code,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(16.dp),
            color = Color(0xFFD6DBF5), fontFamily = FontFamily.Monospace,
            fontSize = 12.5.sp, lineHeight = 19.sp, softWrap = false
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier = modifier.padding(top = 24.dp, bottom = 10.dp),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
    )
}

private class Piece(val x: Float, val speed: Float, val drift: Float, val size: Float, val color: Color, val phase: Float, val spin: Float)

@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val palette = remember {
        listOf(Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF3B82F6), Color(0xFF22C55E))
    }
    val pieces = remember {
        List(80) {
            Piece(
                Random.nextFloat(), 0.6f + Random.nextFloat() * 0.9f, (Random.nextFloat() - 0.5f) * 0.25f,
                7f + Random.nextFloat() * 8f, palette.random(), Random.nextFloat() * 6.28f, 180f + Random.nextFloat() * 540f
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(3400, easing = LinearEasing)) }
    Canvas(modifier) {
        val p = t.value
        val fade = 1f - ((p - 0.75f) / 0.25f).coerceIn(0f, 1f)
        pieces.forEach { c ->
            val cx = (c.x + c.drift * p + sin(c.phase + p * 9f) * 0.02f) * size.width
            val cy = (-0.05f + p * c.speed * 1.2f) * size.height
            val w = c.size.dp.toPx()
            rotate(c.spin * p, Offset(cx, cy)) {
                drawRect(c.color.copy(alpha = fade), Offset(cx - w / 2, cy - w / 3), Size(w, w * 0.6f))
            }
        }
    }
}