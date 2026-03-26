package com.rekluzpong.ui.menu

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rekluzpong.ui.theme.*

@Composable
fun MenuScreen(
    onPlay: () -> Unit,
    onScores: () -> Unit
) {
    // Pulsing title animation
    val infiniteTransition = rememberInfiniteTransition(label = "title_pulse")
    val titleScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "scale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.7f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .drawBehind { drawGrid(this) },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
        ) {
            // ── Title ──────────────────────────────────────────────────────────
            Text(
                text = "Rekluz",
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = Primary.copy(alpha = glowAlpha),
                letterSpacing = 12.sp,
                modifier = Modifier.graphicsLayer { scaleX = titleScale; scaleY = titleScale }
            )
            Text(
                text = "PONG",
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = Accent,
                letterSpacing = 12.sp,
                modifier = Modifier
                    .graphicsLayer { scaleX = titleScale; scaleY = titleScale }
                    .offset(y = (-8).dp)
            )
            Text(
                text = "DX",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                letterSpacing = 8.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            HorizontalDivider(
                modifier = Modifier
                    .width(60.dp)
                    .padding(vertical = 24.dp),
                color = PrimaryDim,
                thickness = 2.dp
            )

            Text(
                text = "Destroy the eggs. Beat your record.",
                fontSize = 13.sp,
                color = TextSecondary,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(48.dp))

            // ── Play button ────────────────────────────────────────────────────
            Button(
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "PLAY",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Background,
                    letterSpacing = 4.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            // ── Scores button ──────────────────────────────────────────────────
            OutlinedButton(
                onClick = onScores,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Primary)
            ) {
                Text(
                    text = "HIGH SCORES",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary,
                    letterSpacing = 3.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }

        // ── Footer hint ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(4.dp).background(TextDim, RoundedCornerShape(2.dp)))
            Text("DRAG PADDLE TO PLAY", fontSize = 11.sp, color = TextDim, letterSpacing = 2.sp)
            Box(Modifier.size(4.dp).background(TextDim, RoundedCornerShape(2.dp)))
        }
    }
}

// Draws subtle background grid lines onto the canvas
private fun drawGrid(scope: androidx.compose.ui.graphics.drawscope.DrawScope) {
    val cols = 7
    val rows = 12
    val color = Color(0xFF1A1A4A).copy(alpha = 0.25f)
    for (i in 0..cols) {
        val x = scope.size.width / cols * i
        scope.drawLine(color, Offset(x, 0f), Offset(x, scope.size.height), 1f)
    }
    for (i in 0..rows) {
        val y = scope.size.height / rows * i
        scope.drawLine(color, Offset(0f, y), Offset(scope.size.width, y), 1f)
    }
}
