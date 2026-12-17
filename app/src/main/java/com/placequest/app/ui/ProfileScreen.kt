@file:OptIn(ExperimentalMaterial3Api::class)

package com.placequest.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.placequest.app.data.Badge
import com.placequest.app.data.Levels
import com.placequest.app.data.Reminders
import com.placequest.app.data.Status
import com.placequest.app.data.TopicItem
import com.placequest.app.repo
import com.placequest.app.ui.theme.Gold
import com.placequest.app.ui.theme.Wrong

@Composable
fun ProfileScreen(onTopic: (String) -> Unit) {
    val repo = LocalContext.current.repo()
    val vm: MainViewModel = viewModel(factory = viewModelFactory { initializer { MainViewModel(repo) } })
    val topics by vm.topics.collectAsStateWithLifecycle()
    val streak by vm.streak.collectAsStateWithLifecycle()
    val user by vm.user.collectAsStateWithLifecycle()
    val badges by vm.badges.collectAsStateWithLifecycle()

    val answered = topics.sumOf { it.progress?.totalAnswered ?: 0 }
    val correct = topics.sumOf { it.progress?.totalCorrect ?: 0 }
    val accuracy = if (answered == 0) null else correct * 100 / answered
    val done = topics.count { it.status == Status.COMPLETED }
    val level = Levels.levelFor(user.xp)
    var confirmReset by remember { mutableStateOf(false) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Profile", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(16.dp))
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(Levels.progress(user.xp), MaterialTheme.colorScheme.primary, diameter = 84.dp, stroke = 9.dp) {
                            Text("$level", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(18.dp))
                        Column {
                            Text(Levels.title(level), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("${user.xp} XP", color = Gold, fontWeight = FontWeight.Bold)
                            Text(
                                "${Levels.toNext(user.xp)} XP to level ${level + 1}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("$streak", "day streak", Modifier.weight(1f))
                    StatCard("$done/${topics.size}", "completed", Modifier.weight(1f))
                    StatCard(accuracy?.let { "$it%" } ?: "–", "accuracy", Modifier.weight(1f))
                }
            }

            item {
                Text(
                    "Achievements  ${badges.count { it.unlocked }}/${badges.size}",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(badges.chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { BadgeCard(it, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            item { SectionLabel("Subjects") }
            items(Subjects) { s -> SubjectRow(s, topics.filter { it.topic.subject == s.id }) }

            val revise = topics.filter { (it.progress?.attempts ?: 0) > 0 && it.progress!!.accuracy < 70 }
                .sortedBy { it.progress!!.accuracy }.take(3)

            if (revise.isNotEmpty()) {
                item { SectionLabel("Revise these next") }
                items(revise, key = { "revise_" + it.topic.id }) { TopicRow(it) { onTopic(it.topic.id) } }
            }

            item { SectionLabel("Settings") }
            item { ReminderCard() }

            item {
                TextButton(onClick = { confirmReset = true }) {
                    Text("Reset all progress", color = Wrong, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all progress?") },
            text = { Text("This clears your XP, streak, achievements and quiz history. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = { vm.resetAll(); confirmReset = false }) { Text("Reset", color = Wrong) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ReminderCard() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(Reminders.isOn(ctx)) }
    var hour by remember { mutableIntStateOf(Reminders.savedHour(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { Reminders.enable(ctx, hour); on = true }
    }

    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily reminder", fontWeight = FontWeight.Bold)
                    Text(
                        "A nudge to keep your streak going. Skipped if you've already studied.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = on, onCheckedChange = { want ->
                    when {
                        !want -> { Reminders.disable(ctx); on = false }
                        Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else -> { Reminders.enable(ctx, hour); on = true }
                    }
                })
            }

            if (on) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8 to "8 AM", 13 to "1 PM", 19 to "7 PM", 21 to "9 PM").forEach { (h, label) ->
                        FilterChip(
                            selected = hour == h,
                            onClick = { hour = h; Reminders.setHour(ctx, h) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.padding(14.dp)) {
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BadgeCard(b: Badge, modifier: Modifier) {
    Surface(
        modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp,
        border = if (b.unlocked) BorderStroke(1.5.dp, Gold) else null
    ) {
        Column(Modifier.padding(14.dp).alpha(if (b.unlocked) 1f else 0.4f)) {
            Text(if (b.unlocked) b.title.take(1) else "🔒", fontSize = 26.sp)
            Spacer(Modifier.height(6.dp))
            Text(b.title, fontWeight = FontWeight.Bold)
            Text(b.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TopicRow(item: TopicItem, onClick: () -> Unit) {
    val accent = accentFor(item.topic.subject)
    val p = item.progress
    val attempted = (p?.attempts ?: 0) > 0
    val weak = attempted && p!!.accuracy < 60

    Surface(
        onClick = onClick, shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(item.topic.title.take(1), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.topic.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                    if (weak) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = Wrong.copy(alpha = 0.14f)) {
                            Text("Needs work", color = Wrong, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { if (attempted) p!!.accuracy / 100f else 0f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = accent, trackColor = accent.copy(alpha = 0.16f)
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    if (attempted) "Accuracy ${p!!.accuracy}%  ·  Best ${p.bestScore}%  ·  ${p.attempts} ${if (p.attempts == 1) "attempt" else "attempts"}"
                    else item.status.label,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun SubjectRow(s: SubjectInfo, group: List<TopicItem>) {
    val done = group.count { it.status == Status.COMPLETED }
    val answered = group.sumOf { it.progress?.totalAnswered ?: 0 }
    val correct = group.sumOf { it.progress?.totalCorrect ?: 0 }

    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(s.color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(s.label.take(1), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(s.label, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { if (group.isEmpty()) 0f else done / group.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = s.color, trackColor = s.color.copy(alpha = 0.16f)
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    "$done of ${group.size} topics" + if (answered > 0) "  ·  Accuracy ${correct * 100 / answered}%" else "",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}