package com.rekluzpong.ui.scores

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rekluzpong.data.ScoreRepository
import com.rekluzpong.ui.theme.*
import kotlinx.coroutines.launch

private val MEDAL = listOf(Gold, Silver, Bronze)

@Composable
fun ScoresScreen(
    scoreRepository: ScoreRepository,
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    val scores by scoreRepository.highScores.collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title  = { Text("Clear Scores?", color = TextPrimary) },
            text   = { Text("This will delete all saved high scores.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    coroutineScope.launch { scoreRepository.clearScores() }
                    showClearDialog = false
                }) { Text("CLEAR", color = Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("CANCEL", color = TextSecondary) }
            },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .drawBehind {
                val color = Color(0xFF1A1A4A).copy(alpha = 0.22f)
                for (i in 0..8) drawLine(color, Offset(0f, size.height / 8 * i), Offset(size.width, size.height / 8 * i), 1f)
            }
            .systemBarsPadding()
    ) {
        // ── Header ───────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("‹ BACK", color = TextSecondary, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 2.sp)
            }
            Text(
                text = "HIGH SCORES",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = 4.sp,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            if (scores.isNotEmpty()) {
                TextButton(onClick = { showClearDialog = true }) {
                    Text("CLEAR", color = TextDim, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            } else {
                Spacer(Modifier.width(60.dp))
            }
        }

        // ── Best score banner ─────────────────────────────────────────────────
        if (scores.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                shape   = RoundedCornerShape(10.dp),
                color   = Surface,
                border  = androidx.compose.foundation.BorderStroke(1.dp, Gold.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("★", color = Gold, fontSize = 16.sp)
                    Spacer(Modifier.width(10.dp))
                    Text("PERSONAL BEST", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                    Text(
                        text = "${scores.first()}",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = Gold
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("PTS", fontSize = 11.sp, color = Gold.copy(alpha = 0.6f), modifier = Modifier.align(Alignment.Bottom).padding(bottom = 4.dp))
                }
            }
        }

        // ── Score list ────────────────────────────────────────────────────────
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            if (scores.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("🎮", fontSize = 48.sp)
                        Text("No scores yet", fontSize = 18.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Text("Play a game to set your first record", fontSize = 13.sp, color = TextDim, textAlign = TextAlign.Center)
                    }
                }
            } else {
                itemsIndexed(scores) { index, score ->
                    ScoreRow(rank = index, score = score, best = scores.first())
                }
            }
        }

        // ── Play button ───────────────────────────────────────────────────────
        Button(
            onClick  = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            shape  = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent)
        ) {
            Text("PLAY", color = Background, fontWeight = FontWeight.Bold,
                fontSize = 16.sp, letterSpacing = 4.sp,
                modifier = Modifier.padding(vertical = 6.dp))
        }
    }
}

@Composable
private fun ScoreRow(rank: Int, score: Int, best: Int) {
    val isFirst   = rank == 0
    val barFrac   = score.toFloat() / best.coerceAtLeast(1)
    val rowColor  = if (isFirst) SurfaceLight else Surface
    val barColor  = when {
        rank == 0 -> Accent
        rank < 3  -> PrimaryDim
        else      -> Border
    }

    Surface(
        shape  = RoundedCornerShape(8.dp),
        color  = rowColor,
        border = if (isFirst)
            androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.4f))
        else
            androidx.compose.foundation.BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank / medal
            Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.Center) {
                if (rank < 3) {
                    Text("${listOf("★","✦","✧")[rank]}", color = MEDAL[rank], fontSize = 18.sp)
                } else {
                    Text("${rank + 1}", color = TextDim, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.width(12.dp))

            // Progress bar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(Border, RoundedCornerShape(2.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFrac)
                        .fillMaxHeight()
                        .background(barColor, RoundedCornerShape(2.dp))
                )
            }

            Spacer(Modifier.width(12.dp))

            Text(
                text       = "$score",
                fontSize   = 20.sp,
                fontWeight = FontWeight.Bold,
                color      = if (isFirst) Accent else TextPrimary
            )
        }
    }
}
