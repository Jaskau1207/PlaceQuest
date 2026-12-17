@file:OptIn(ExperimentalMaterial3Api::class)

package com.placequest.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.placequest.app.data.PASS_PERCENT
import com.placequest.app.repo
import com.placequest.app.ui.theme.Correct
import com.placequest.app.ui.theme.Gold
import com.placequest.app.ui.theme.Wrong
import kotlinx.coroutines.delay

private enum class OptionState { Idle, Correct, Wrong, Dim, Hidden }

@Composable
fun QuizScreen(id: String, onExit: () -> Unit, onHome: () -> Unit) {
    val repo = LocalContext.current.repo()
    val vm: QuizViewModel = viewModel(factory = viewModelFactory { initializer { QuizViewModel(repo, id) } })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val answered = ui.selected != null && !ui.finished

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(ui.title, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onExit) { Icon(Icons.Filled.Close, contentDescription = "Close quiz") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            AnimatedVisibility(visible = answered, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
                    Button(
                        onClick = vm::next,
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp)
                    ) {
                        Text(if (ui.index + 1 < ui.questions.size) "Next question" else "See results", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { pad ->
        when {
            ui.loading -> Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            ui.finished -> ResultContent(ui, pad, onRetry = vm::retry, onHome = onHome)
            else -> QuestionContent(ui, pad, onSelect = vm::select, onFifty = vm::fifty)
        }
    }
}

@Composable
private fun QuestionContent(ui: QuizUi, pad: PaddingValues, onSelect: (Int) -> Unit, onFifty: () -> Unit) {
    val q = ui.current ?: return
    val total = ui.questions.size
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(ui.selected) {
        val s = ui.selected ?: return@LaunchedEffect
        haptic.performHapticFeedback(if (s == q.correct) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
    }

    Column(
        Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Question ${ui.index + 1} of $total", Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!ui.mock) {
                AssistChip(
                    onClick = onFifty, enabled = !ui.lifelineUsed && ui.selected == null,
                    label = { Text("50/50") }
                )
                Spacer(Modifier.width(10.dp))
            }
            Text("Score ${ui.score}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (ui.index + if (ui.selected != null) 1 else 0) / total.toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
        )

        if (ui.timed) {
            var remaining by remember(ui.index) { mutableIntStateOf(ui.seconds * 1000) }
            LaunchedEffect(ui.index, ui.selected) {
                if (ui.selected == null) {
                    while (remaining > 0) { delay(100); remaining -= 100 }
                    onSelect(-1)
                }
            }
            val low = remaining < 5000
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { remaining / (ui.seconds * 1000f) },
                    modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape),
                    color = if (low) Wrong else Color(0xFF14B8A6)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "${(remaining + 999) / 1000}s", fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    color = if (low) Wrong else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(if (ui.mock) "${subjectInfo(q.subject).label} · ${q.topicTitle}" else q.topicTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
        } else {
            Spacer(Modifier.height(28.dp))
        }

        Text(q.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
        Spacer(Modifier.height(24.dp))
        q.options.forEachIndexed { i, text ->
            val state = when {
                i in ui.hidden -> OptionState.Hidden
                ui.selected == null -> OptionState.Idle
                i == q.correct -> OptionState.Correct
                i == ui.selected -> OptionState.Wrong
                else -> OptionState.Dim
            }
            OptionCard("ABCD"[i].toString(), text, state, enabled = ui.selected == null && state != OptionState.Hidden) { onSelect(i) }
            Spacer(Modifier.height(12.dp))
        }
        AnimatedVisibility(visible = ui.selected != null, enter = fadeIn() + expandVertically()) {
            val ok = ui.selected == q.correct
            val c = if (ok) Correct else Wrong
            Surface(shape = RoundedCornerShape(18.dp), color = c.copy(alpha = 0.12f), modifier = Modifier.padding(top = 4.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        when { ok -> "Correct"; ui.selected == -1 -> "Time's up"; else -> "Not quite" },
                        color = c, fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(q.explanation, style = MaterialTheme.typography.bodyMedium, lineHeight = 22.sp)
                }
            }
        }
    }
}

@Composable
private fun OptionCard(letter: String, text: String, state: OptionState, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when (state) {
            OptionState.Correct -> Correct.copy(alpha = 0.14f)
            OptionState.Wrong -> Wrong.copy(alpha = 0.14f)
            else -> scheme.surface
        }, label = "container"
    )
    val border by animateColorAsState(
        when (state) {
            OptionState.Correct -> Correct
            OptionState.Wrong -> Wrong
            else -> scheme.outlineVariant
        }, label = "border"
    )
    val badge = when (state) {
        OptionState.Correct -> Correct
        OptionState.Wrong -> Wrong
        else -> scheme.primary
    }
    val solid = state == OptionState.Correct || state == OptionState.Wrong
    Surface(
        onClick = onClick, enabled = enabled,
        shape = RoundedCornerShape(16.dp), color = container,
        border = BorderStroke(1.5.dp, border),
        modifier = Modifier.fillMaxWidth().alpha(
            when (state) { OptionState.Dim -> 0.55f; OptionState.Hidden -> 0.15f; else -> 1f }
        )
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = if (solid) badge else badge.copy(alpha = 0.14f), modifier = Modifier.size(32.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        when (state) { OptionState.Correct -> "✓"; OptionState.Wrong -> "✕"; else -> letter },
                        color = if (solid) Color.White else badge, fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
        }
    }
}

@Composable
private fun ResultContent(ui: QuizUi, pad: PaddingValues, onRetry: () -> Unit, onHome: () -> Unit) {
    val passed = ui.percent >= PASS_PERCENT
    val ringColor = if (passed) Correct else MaterialTheme.colorScheme.primary
    val message = when {
        ui.percent >= 90 -> "Outstanding"
        ui.percent >= PASS_PERCENT -> "Nice work"
        ui.percent >= 40 -> "Getting there"
        else -> "Keep practising"
    }
    Box(Modifier.fillMaxSize().padding(pad)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                ProgressRing(ui.percent / 100f, ringColor, diameter = 168.dp, stroke = 14.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${ui.percent}%", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${ui.score} of ${ui.questions.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(message, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                ui.xpEarned?.let { xp ->
                    Surface(shape = CircleShape, color = Gold.copy(alpha = 0.18f)) {
                        Text(
                            "+$xp XP", color = Gold, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    when {
                        ui.daily -> "Come back tomorrow for a fresh set."
                        ui.mock -> "Revise the weakest subject below, then try again."
                        passed -> "${ui.title} is now marked as completed."
                        else -> "Score $PASS_PERCENT% or more to complete ${ui.title}."
                    },
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onHome, modifier = Modifier.weight(1f).height(52.dp)) { Text("All topics") }
                    Button(onClick = onRetry, modifier = Modifier.weight(1f).height(52.dp)) {
                        Text(if (ui.daily || ui.mock) "Play again" else "Try again", fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (ui.mock) item { SubjectBreakdown(ui) }
            if (ui.wrong.isNotEmpty()) {
                item {
                    Text(
                        "Review your mistakes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 12.dp)
                    )
                }
                items(ui.wrong.size) { i ->
                    val q = ui.wrong[i]
                    Surface(
                        shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(q.text, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Text("Answer: ${q.options[q.correct]}", color = Correct, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(q.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (passed) Confetti(Modifier.fillMaxSize())
    }
}

@Composable
private fun SubjectBreakdown(ui: QuizUi) {
    Column(Modifier.fillMaxWidth().padding(top = 28.dp)) {
        Text("By subject", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Subjects.forEach { s ->
            val rows = ui.tally.filter { it.first == s.id }
            if (rows.isNotEmpty()) {
                val c = rows.count { it.second }
                Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${s.emoji} ${s.label}", Modifier.width(110.dp), fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(
                        progress = { c / rows.size.toFloat() },
                        modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
                        color = s.color, trackColor = s.color.copy(alpha = 0.16f)
                    )
                    Text("$c/${rows.size}", Modifier.width(44.dp), textAlign = TextAlign.End, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
