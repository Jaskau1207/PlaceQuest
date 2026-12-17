@file:OptIn(ExperimentalMaterial3Api::class)

package com.placequest.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.placequest.app.data.TopicItem
import com.placequest.app.repo

@Composable
fun IntroScreen(id: String, onBack: () -> Unit, onQuiz: () -> Unit, onCards: () -> Unit) {
    val repo = LocalContext.current.repo()
    val vm: TopicViewModel = viewModel(factory = viewModelFactory { initializer { TopicViewModel(repo, id) } })
    val progress by vm.progress.collectAsStateWithLifecycle()
    val topic = vm.topic

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
                Row(
                    Modifier.navigationBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onClick = onCards, modifier = Modifier.weight(1f).height(52.dp)) { Text("Flashcards") }
                    Button(onClick = onQuiz, modifier = Modifier.weight(1.4f).height(52.dp)) {
                        Text("Start quiz", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { pad ->
        if (topic == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val accent = accentFor(topic.subject)
        val status = TopicItem(topic, progress).status
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp,
                top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 24.dp
            )
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.65f))))
                        .padding(22.dp)
                ) {
                    Text(topic.emoji, fontSize = 40.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(topic.title, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                            Text(
                                status.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text("${subjectInfo(topic.subject).label} · ${topic.questionCount} questions", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    }
                }
            }
            item {
                SectionTitle("Overview")
                Text(topic.intro, style = MaterialTheme.typography.bodyLarge, lineHeight = 26.sp)
            }
            item { SectionTitle("Key points") }
            items(topic.keyPoints.size) { i ->
                Row(Modifier.padding(vertical = 5.dp)) {
                    Box(Modifier.padding(top = 9.dp, end = 12.dp).size(7.dp).clip(CircleShape).background(accent))
                    Text(topic.keyPoints[i], style = MaterialTheme.typography.bodyLarge)
                }
            }
            item {
                SectionTitle("Quick facts")
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        topic.complexity.forEachIndexed { i, row ->
                            val (name, value) = row.split("|").let { it[0] to it.getOrElse(1) { "" } }
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.15f)) {
                                    Text(
                                        value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                SectionTitle("Example")
                CodeBlock(topic.code)
            }
        }
    }
}
