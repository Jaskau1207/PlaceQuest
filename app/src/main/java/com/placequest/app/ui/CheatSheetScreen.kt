@file:OptIn(ExperimentalMaterial3Api::class)

package com.placequest.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.placequest.app.data.TopicEntity
import com.placequest.app.repo
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow

private data class Group(val topic: TopicEntity, val rows: List<Pair<String, String>>)

@Composable
fun CheatSheetScreen(onTopic: (String) -> Unit) {
    val repo = LocalContext.current.repo()
    val vm: MainViewModel = viewModel(factory = viewModelFactory { initializer { MainViewModel(repo) } })
    val topics by vm.topics.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("All") }
    val q = query.trim().lowercase()

    val groups = topics.filter { subject == "All" || it.topic.subject == subject }.mapNotNull { item ->
        val t = item.topic
        val rows = t.complexity.map { r -> r.split("|").let { it[0] to it.getOrElse(1) { "" } } }
        val shown = if (q.isEmpty() || t.title.lowercase().contains(q)) rows
        else rows.filter { (n, v) -> n.lowercase().contains(q) || v.lowercase().contains(q) }
        if (shown.isEmpty()) null else Group(t, shown)
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Cheat sheet", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Key facts for every subject in one place. Tap a topic to open it.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Search, e.g. TCP, heap or ACID") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                )
                Spacer(Modifier.height(12.dp))
                SubjectFilterRow(subject, { subject = it })
            }
            if (q.isEmpty() && (subject == "All" || subject == "DSA")) item { GrowthChart() }
            items(groups, key = { it.topic.id }) { g -> GroupCard(g, onTopic) }
            if (groups.isEmpty()) {
                item {
                    Text(
                        "Nothing matches \"$query\". Try a topic name or a complexity like O(n).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupCard(g: Group, onTopic: (String) -> Unit) {
    val accent = accentFor(g.topic.subject)
    Surface(
        onClick = { onTopic(g.topic.id) }, shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.topic.emoji, fontSize = 22.sp)
                Spacer(Modifier.width(10.dp))
                Text(g.topic.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            g.rows.forEachIndexed { i, (name, value) ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.15f)) {
                        Text(
                            value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

private class Curve(val label: String, val color: Color, val f: (Double) -> Double)

private val curves = listOf(
    Curve("O(1)", Color(0xFF10B981)) { 1.0 },
    Curve("O(log n)", Color(0xFF14B8A6)) { ln(it) / ln(2.0) },
    Curve("O(n)", Color(0xFF3B82F6)) { it },
    Curve("O(n log n)", Color(0xFFF59E0B)) { it * ln(it) / ln(2.0) },
    Curve("O(n²)", Color(0xFFF97316)) { it * it },
    Curve("O(2ⁿ)", Color(0xFFEF4444)) { 2.0.pow(it) }
)

@Composable
private fun GrowthChart() {
    val grid = MaterialTheme.colorScheme.outlineVariant
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.padding(16.dp)) {
            Text("How fast each one grows", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(
                "Time (vertical) as the input size n (horizontal) increases.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Canvas(Modifier.fillMaxWidth().height(180.dp)) {
                val cap = 64.0
                for (i in 0..4) {
                    val y = size.height * i / 4f
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                curves.forEach { c ->
                    val path = Path()
                    val steps = 70
                    for (s in 0..steps) {
                        val n = 1.0 + 7.0 * s / steps
                        val v = c.f(n)
                        val x = size.width * s / steps
                        val y = size.height * (1f - (min(v, cap) / cap).toFloat())
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        if (v > cap) break
                    }
                    drawPath(path, c.color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                curves.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(c.color, CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(c.label, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
