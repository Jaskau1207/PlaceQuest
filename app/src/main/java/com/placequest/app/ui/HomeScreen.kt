@file:OptIn(ExperimentalMaterial3Api::class)

package com.placequest.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.placequest.app.data.Levels
import com.placequest.app.data.Status
import com.placequest.app.data.TopicItem
import com.placequest.app.data.UserEntity
import com.placequest.app.repo

@Composable
fun HomeScreen(onTopic: (String) -> Unit, onDaily: () -> Unit, onMock: () -> Unit) {
    val repo = LocalContext.current.repo()
    val vm: MainViewModel = viewModel(factory = viewModelFactory {
        initializer { MainViewModel(repo) }
    })
    val topics by vm.topics.collectAsStateWithLifecycle()
    val streak by vm.streak.collectAsStateWithLifecycle()
    val user by vm.user.collectAsStateWithLifecycle()
    val dailyDone by vm.dailyDone.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf("All") }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = pad.calculateTopPadding() + 12.dp,
                bottom = 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HomeHeader(
                    user, streak,
                    topics.count { it.status == Status.COMPLETED },
                    topics.size
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionCard(
                        "Daily challenge",
                        if (dailyDone) "Done today. Replay for practice."
                        else "5 questions, ${QUESTION_SECONDS}s each, picked from your weak spots.",
                        listOf(Color(0xFF0D9488), Color(0xFF2563EB)),
                        "",
                        Modifier.weight(1f),
                        onDaily
                    )
                    ActionCard(
                        "Mock interview",
                        "15 questions, 3 from each subject, ${MOCK_SECONDS}s each.",
                        listOf(Color(0xFFEA580C), Color(0xFFDB2777)),
                        "",
                        Modifier.weight(1f),
                        onMock
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SubjectFilterRow(filter, { filter = it }, Modifier.padding(top = 4.dp))
            }

            Subjects.filter { filter == "All" || it.id == filter }.forEach { s ->
                val group = topics.filter { it.topic.subject == s.id }

                if (group.isNotEmpty()) {
                    item(key = "h_${s.id}", span = { GridItemSpan(maxLineSpan) }) {
                        SubjectHeader(
                            s,
                            group.count { it.status == Status.COMPLETED },
                            group.size
                        )
                    }

                    items(group, key = { it.topic.id }) { t ->
                        TopicCard(t) {
                            onTopic(t.topic.id)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(user: UserEntity, streak: Int, done: Int, total: Int) {
    val level = Levels.levelFor(user.xp)

    Column {
        Text(
            "PlaceQuest",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            "Placement prep for DSA, Networks, OOPs, OS and DBMS.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))

        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))
                    )
                )
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(
                    Levels.progress(user.xp),
                    Color.White,
                    diameter = 64.dp,
                    stroke = 7.dp
                ) {
                    Text(
                        "$level",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    )
                }

                Spacer(Modifier.width(16.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        Levels.title(level),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )

                    Text(
                        "${user.xp} XP · ${Levels.toNext(user.xp)} to level ${level + 1}",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 13.sp
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Streak",
                        fontSize = 14.sp,
                        color = Color.White
                    )
                    Text(
                        "$streak",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = {
                    if (total == 0) 0f else done / total.toFloat()
                },
                modifier = Modifier.fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f)
            )

            Spacer(Modifier.height(6.dp))

            Text(
                "$done of $total topics completed",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ActionCard(
    title: String,
    sub: String,
    colors: List<Color>,
    emoji: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            Modifier.fillMaxWidth()
                .height(156.dp)
                .background(Brush.linearGradient(colors))
                .padding(16.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            Text(
                title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                sub,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun SubjectHeader(s: SubjectInfo, done: Int, total: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            s.label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            "$done/$total done",
            color = s.color,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun TopicCard(item: TopicItem, onClick: () -> Unit) {
    val accent = accentFor(item.topic.subject)
    val p = item.progress
    val scorePercent = if ((p?.attempts ?: 0) > 0) p!!.bestScore else 0

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        item.topic.title.take(1),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }

                Spacer(Modifier.weight(1f))

                ProgressRing(
                    scorePercent / 100f,
                    accent,
                    diameter = 46.dp,
                    stroke = 5.dp
                ) {
                    Text(
                        "$scorePercent%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                item.topic.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                minLines = 2
            )

            Spacer(Modifier.height(2.dp))

            Text(
                "${item.topic.questionCount} questions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(10.dp))

            StatusChip(item.status)
        }
    }
}