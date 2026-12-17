@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.placequest.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.placequest.app.data.QuestionEntity
import com.placequest.app.repo

@Composable
fun FlashcardScreen(id: String, onBack: () -> Unit) {
    val repo = LocalContext.current.repo()
    val vm: TopicViewModel = viewModel(factory = viewModelFactory { initializer { TopicViewModel(repo, id) } })
    val cards = vm.cards
    val accent = accentFor(vm.topic?.subject ?: "DSA")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(vm.topic?.title.orEmpty(), fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { pad ->
        if (cards.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val pager = rememberPagerState(pageCount = { cards.size })
        Column(Modifier.fillMaxSize().padding(pad).navigationBarsPadding()) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text(
                    "Card ${pager.currentPage + 1} of ${cards.size}",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (pager.currentPage + 1) / cards.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = accent
                )
            }
            HorizontalPager(pager, Modifier.weight(1f), pageSpacing = 8.dp) { page ->
                FlipCard(cards[page], accent)
            }
            Text(
                "Tap a card to flip it, swipe for the next one",
                Modifier.fillMaxWidth().padding(bottom = 20.dp), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FlipCard(q: QuestionEntity, accent: Color) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(450), label = "flip")
    Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
        Surface(
            onClick = { flipped = !flipped },
            shape = RoundedCornerShape(28.dp),
            color = if (rotation <= 90f) MaterialTheme.colorScheme.surface else accent,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 380.dp).graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
        ) {
            if (rotation <= 90f) {
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Question", color = accent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(20.dp))
                    Text(q.text, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
                }
            } else {
                Column(
                    Modifier.padding(28.dp).graphicsLayer { rotationY = 180f },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Text("Answer", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    Text(q.options[q.correctIndex], color = Color.White, textAlign = TextAlign.Center, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(20.dp))
                    Text(q.explanation, color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center, lineHeight = 24.sp)
                }
            }
        }
    }
}
