package com.reknoid.ui.game

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reknoid.data.ScoreRepository
import com.reknoid.game.*
import com.reknoid.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun GameScreen(
    scoreRepository: ScoreRepository,
    onBack: () -> Unit,
    onScores: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Screen dimensions are known once the composable is laid out; we store them
    // in state and initialise the game engine after the first measurement.
    var screenW by remember { mutableStateOf(0f) }
    var screenH by remember { mutableStateOf(0f) }

    var gameState by remember { mutableStateOf<GameState?>(null) }
    var newRecord by remember { mutableStateOf(false) }

    // Score pop animation
    val scoreScale = remember { Animatable(1f) }
    val coroutineScope = rememberCoroutineScope()
    // Wave flash
    val waveAlpha = remember { Animatable(0f) }

    // ── Game loop ───────────────────────────────────────────────────────────────
    LaunchedEffect(screenW, screenH) {
        if (screenW == 0f || screenH == 0f) return@LaunchedEffect
        if (gameState == null) {
            gameState = initialGameState(screenW, screenH)
        }
        var lastMs = System.currentTimeMillis()

        while (isActive) {
            delay(16L)
            val now = System.currentTimeMillis()
            val delta = (now - lastMs).coerceIn(1L, 50L).toFloat()
            lastMs = now

            val state = gameState ?: continue
            if (state.phase != GamePhase.PLAYING) continue

            val (newState, waveCleared) = tick(state, screenW, screenH, delta)

            if (waveCleared) {
                // Flash "WAVE N" and advance
                gameState = advanceWave(newState, screenW, screenH)
                launch {
                    waveAlpha.snapTo(1f)
                    waveAlpha.animateTo(0f, tween(1200))
                }
            } else if (newState.phase == GamePhase.OVER) {
                // Save score
                val prev = gameState?.score ?: 0
                val final = newState.score
                gameState = newState
                launch {
                    scoreRepository.highScores.collect { scores ->
                        newRecord = final > (scores.firstOrNull() ?: 0)
                    }
                }
                launch {
                    scoreRepository.saveScore(final)
                }
            } else {
                val prevScore = state.score
                gameState = newState
                if (newState.score != prevScore) {
                    launch {
                        scoreScale.animateTo(1.4f, spring(stiffness = Spring.StiffnessHigh))
                        scoreScale.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
                    }
                }
            }
        }
    }

    // ── Layout ─────────────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val state = gameState ?: return@detectDragGestures
                        if (state.phase == GamePhase.READY) {
                            gameState = state.copy(phase = GamePhase.PLAYING)
                        }
                        val paddle = state.paddle
                        val zoneTop = screenH * (1f - GameConstants.LOWER_ZONE_FRACTION)
                        val newX = (offset.x - paddle.width / 2f)
                            .coerceIn(GameConstants.WALL, screenW - GameConstants.WALL - paddle.width)
                        val fingerOffset = 100f
                        val newY = (offset.y - fingerOffset)
                            .coerceIn(zoneTop, screenH - GameConstants.PADDLE_H - 8f)
                        gameState = gameState?.copy(
                            paddle = paddle.copy(x = newX, y = newY)
                        )
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val state = gameState ?: return@detectDragGestures
                        if (state.phase != GamePhase.PLAYING) return@detectDragGestures
                        val paddle = state.paddle
                        val zoneTop = screenH * (1f - GameConstants.LOWER_ZONE_FRACTION)
                        val newX = (change.position.x - paddle.width / 2f)
                            .coerceIn(GameConstants.WALL, screenW - GameConstants.WALL - paddle.width)
                        val fingerOffset =180f
                        val newY = (change.position.y - fingerOffset)
                            .coerceIn(zoneTop, screenH - GameConstants.PADDLE_H - 8f)
                        gameState = state.copy(paddle = paddle.copy(x = newX, y = newY))
                    }
                )
            }
    ) {
        // Main Canvas – draws everything
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    if (screenW == 0f) {
                        screenW = coordinates.size.width.toFloat()
                        screenH = coordinates.size.height.toFloat()
                    }
                }
        ) {
            val state = gameState ?: return@Canvas
            drawGame(state, screenW, screenH, density.density)
        }

        // ── HUD ─────────────────────────────────────────────────────────────────
        gameState?.let { state ->
            if (state.phase != GamePhase.OVER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("WAVE", fontSize = 9.sp, color = TextDim, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Text("${state.wave + 1}", fontSize = 20.sp, color = Primary, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "${state.score}",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.graphicsLayer { scaleX = scoreScale.value; scaleY = scoreScale.value }
                    )
                    // Back
                    TextButton(onClick = onBack) {
                        Text("✕", color = TextSecondary, fontSize = 18.sp)
                    }
                }
            }

            // Ready prompt
            if (state.phase == GamePhase.READY) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 120.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("TOUCH TO LAUNCH", fontSize = 11.sp, color = TextSecondary, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Wave flash overlay
            if (waveAlpha.value > 0f) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "WAVE ${state.wave + 1}",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = Accent.copy(alpha = waveAlpha.value),
                        letterSpacing = 8.sp
                    )
                }
            }

            // Game Over overlay
            if (state.phase == GamePhase.OVER) {
                GameOverOverlay(
                    score     = state.score,
                    wave      = state.wave + 1,
                    newRecord = newRecord,
                    onReplay  = {
                        gameState = initialGameState(screenW, screenH)
                        newRecord = false
                    },
                    onScores  = onScores,
                    onMenu    = onBack
                )
            }
        }
    }
}

// ── Canvas drawing ─────────────────────────────────────────────────────────────

private fun DrawScope.drawGame(state: GameState, screenW: Float, screenH: Float, density: Float) {
    // Background grid
    val gridColor = Color(0xFF1A1A4A).copy(alpha = 0.22f)
    val cols = 7; val rows = 12
    for (i in 0..cols) drawLine(gridColor, Offset(size.width / cols * i, 0f), Offset(size.width / cols * i, size.height), 1f)
    for (i in 0..rows) drawLine(gridColor, Offset(0f, size.height / rows * i), Offset(size.width, size.height / rows * i), 1f)

    // Walls (top, left, right)
    val wallW = GameConstants.WALL
    val wallColor = Primary
    drawRect(wallColor, Offset(0f, 0f), Size(size.width, wallW))
    drawRect(wallColor, Offset(0f, 0f), Size(wallW, size.height))
    drawRect(wallColor, Offset(size.width - wallW, 0f), Size(wallW, size.height))

    // Eggs
    for (egg in state.eggs) {
        if (!egg.active) continue
        drawRoundRect(
            color        = egg.color.copy(alpha = 0.2f),
            topLeft      = Offset(egg.x, egg.y),
            size         = Size(egg.width, egg.height),
            cornerRadius = CornerRadius(8f)
        )
        drawRoundRect(
            color        = egg.color,
            topLeft      = Offset(egg.x, egg.y),
            size         = Size(egg.width, egg.height),
            cornerRadius = CornerRadius(8f),
            style        = Stroke(width = 1.5f)
        )
        // Shine streak
        drawRoundRect(
            color        = egg.color.copy(alpha = 0.5f),
            topLeft      = Offset(egg.x + 4f, egg.y + 3f),
            size         = Size(egg.width - 8f, 6f),
            cornerRadius = CornerRadius(3f),
            style        = Stroke(width = 1f)
        )
    }

    // Particles
    for (p in state.particles) {
        drawCircle(
            color  = p.color.copy(alpha = p.life),
            radius = p.size / 2f,
            center = Offset(p.x, p.y)
        )
    }

    // Ball (with glow layers)
    val ball = state.ball
    drawCircle(BallColor.copy(alpha = 0.15f), ball.radius * 3f, Offset(ball.x, ball.y))
    drawCircle(BallColor.copy(alpha = 0.35f), ball.radius * 1.8f, Offset(ball.x, ball.y))
    drawCircle(BallColor, ball.radius, Offset(ball.x, ball.y))

    // Paddle (with glow)
    val paddle = state.paddle
    drawRoundRect(
        color        = PaddleColor.copy(alpha = 0.25f),
        topLeft      = Offset(paddle.x - 4f, paddle.y - 4f),
        size         = Size(paddle.width + 8f, paddle.height + 8f),
        cornerRadius = CornerRadius((paddle.height + 8f) / 2f)
    )
    drawRoundRect(
        color        = PaddleColor,
        topLeft      = Offset(paddle.x, paddle.y),
        size         = Size(paddle.width, paddle.height),
        cornerRadius = CornerRadius(paddle.height / 2f)
    )
}

// ── Game Over Overlay ──────────────────────────────────────────────────────────

@Composable
private fun GameOverOverlay(
    score: Int,
    wave: Int,
    newRecord: Boolean,
    onReplay: () -> Unit,
    onScores: () -> Unit,
    onMenu: () -> Unit
) {
    val animScale = remember { Animatable(0.8f) }
    val animAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { animAlpha.animateTo(1f, tween(300)) }
        launch { animScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background.copy(alpha = 0.9f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .graphicsLayer { scaleX = animScale.value; scaleY = animScale.value; alpha = animAlpha.value }
        ) {
            Text("GAME OVER", fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 8.sp, color = TextPrimary)

            if (newRecord) {
                Surface(
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Gold),
                    color  = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("★", color = Gold, fontSize = 12.sp)
                        Text("NEW RECORD", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text     = "$score",
                fontSize = 80.sp,
                fontWeight = FontWeight.Bold,
                color    = Accent,
                letterSpacing = 2.sp
            )
            Text("POINTS", fontSize = 12.sp, color = TextSecondary, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
            Text("Reached wave $wave", fontSize = 13.sp, color = TextDim, letterSpacing = 2.sp)

            Spacer(Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Play again
                Button(
                    onClick = onReplay,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("PLAY AGAIN", color = Background, fontWeight = FontWeight.Bold,
                        fontSize = 12.sp, letterSpacing = 2.sp,
                        modifier = Modifier.padding(vertical = 4.dp))
                }
                // Scores
                OutlinedButton(
                    onClick = onScores,
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("SCORES", color = Primary, fontWeight = FontWeight.Bold,
                        fontSize = 12.sp, letterSpacing = 2.sp,
                        modifier = Modifier.padding(vertical = 4.dp))
                }
                // Menu icon
                OutlinedButton(
                    onClick = onMenu,
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Border),
                    modifier = Modifier.width(52.dp)
                ) {
                    Text("⌂", color = TextSecondary, fontSize = 18.sp)
                }
            }
        }
    }
}
