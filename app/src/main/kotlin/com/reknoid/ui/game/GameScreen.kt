package com.reknoid.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reknoid.R
import com.reknoid.data.ScoreRepository
import com.reknoid.game.*
import com.reknoid.game.GameEngine.SLOW_BALL_DURATION
import com.reknoid.game.GameEngine.LASER_PADDLE_DURATION
import com.reknoid.game.GameEngine.WIDE_PADDLE_DURATION
import com.reknoid.game.SoundManager
import com.reknoid.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Colors used for power-up drop capsules
private val DropColorWidePaddle = Color(0xFF00FFAA)
private val DropColorMultiBall  = Color(0xFFFFAA00)
private val DropColorSlowBall   = Color(0xFF00AAFF)
private val DropColorLaser      = Color(0xFFFF0055)

@Composable
fun GameScreen(
    soundManager: SoundManager,
    scoreRepository: ScoreRepository,
    onBack: () -> Unit,
    onScores: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val density       = LocalDensity.current
    val screenW       = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenH       = with(density) { configuration.screenHeightDp.dp.toPx() }

    var gameState  by remember { mutableStateOf<GameState?>(null) }
    var newRecord  by remember { mutableStateOf(false) }

    val scoreScale = remember { Animatable(1f) }
    val waveAlpha  = remember { Animatable(0f) }
    val scope      = rememberCoroutineScope()

    // Initialize
    LaunchedEffect(Unit) {
        gameState = GameEngine.initialGameState(screenW, screenH)
    }

    // Game loop
    LaunchedEffect(gameState?.phase) {
        if (gameState?.phase == GamePhase.PLAYING) {
            while (gameState?.phase == GamePhase.PLAYING) {
                val start = System.currentTimeMillis()
                delay(16)
                val delta = (System.currentTimeMillis() - start).toFloat()

                gameState?.let { current ->
                    val (nextState, waveCleared, event) = GameEngine.tick(current, screenW, screenH, delta)

                    if (event.brickHit) soundManager.playBrickHit()
                    if (event.brickBreak) soundManager.playBrickBreak()
                    if (event.paddleHit) soundManager.playPaddleHit()
                    if (event.lifeLost) soundManager.playLifeLost()
                    if (event.powerUpCollect) soundManager.playPowerUpCollect()

                    if (waveCleared) {
                        scope.launch {
                            waveAlpha.snapTo(1f)
                            waveAlpha.animateTo(0f, tween(1500))
                        }
                        gameState = GameEngine.advanceWave(nextState, screenW, screenH)
                    } else {
                        if (nextState.score > current.score) {
                            scope.launch {
                                scoreScale.animateTo(1.2f, tween(50))
                                scoreScale.animateTo(1f, tween(100))
                            }
                        }
                        gameState = nextState
                    }
                }
            }
        } else if (gameState?.phase == GamePhase.OVER) {
            gameState?.let { finalState ->
                val best = scoreRepository.getBestScore()
                if (finalState.score > best) newRecord = true
                scoreRepository.saveScore(finalState.score)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        if (gameState?.phase == GamePhase.START || gameState?.phase == GamePhase.READY) {
                            gameState = gameState?.copy(phase = GamePhase.PLAYING)
                        }
                    },
                    onDrag = { _, dragAmount ->
                        gameState?.let { state ->
                            val newX = (state.paddle.x + dragAmount.x)
                                .coerceIn(GameEngine.GameConstants.WALL, screenW - GameEngine.GameConstants.WALL - state.paddle.width)
                            gameState = state.copy(paddle = state.paddle.copy(x = newX, vx = dragAmount.x))
                        }
                    },
                    onDragEnd = {
                        gameState = gameState?.copy(paddle = gameState!!.paddle.copy(vx = 0f))
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    if (gameState?.phase == GamePhase.START || gameState?.phase == GamePhase.READY) {
                        gameState = gameState?.copy(phase = GamePhase.PLAYING)
                    }
                }
            }
    ) {
        // 1. Background
        Image(
            painter      = painterResource(id = R.drawable.back6),
            contentDescription = null,
            modifier     = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // 2. Game canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            gameState?.let { state ->

                // Border
                drawRect(
                    color = Primary.copy(alpha = 0.5f),
                    style = Stroke(GameEngine.GameConstants.WALL * 2)
                )

                // Eggs — color shifts darker as hp drops
                state.eggs.filter { it.active }.forEach { egg ->
                    val hpRatio = if (egg.type == BrickType.INDESTRUCTIBLE) 1f
                    else (egg.hp.toFloat() / GameEngine.maxHpFor(egg.type)).coerceIn(0f, 1f)
                    drawRoundRect(
                        color       = egg.color.copy(alpha = 0.35f + 0.65f * hpRatio),
                        topLeft     = Offset(egg.x, egg.y),
                        size        = Size(egg.width, egg.height),
                        cornerRadius = CornerRadius(3f)
                    )
                    // Dark damage overlay
                    if (hpRatio < 1f) {
                        drawRoundRect(
                            color        = Color.Black.copy(alpha = (1f - hpRatio) * 0.45f),
                            topLeft      = Offset(egg.x, egg.y),
                            size         = Size(egg.width, egg.height),
                            cornerRadius = CornerRadius(3f)
                        )
                    }
                    // Indestructible hatching hint
                    if (egg.type == BrickType.INDESTRUCTIBLE) {
                        drawRoundRect(
                            color        = Color.White.copy(alpha = 0.12f),
                            topLeft      = Offset(egg.x, egg.y),
                            size         = Size(egg.width, egg.height),
                            cornerRadius = CornerRadius(3f),
                            style        = Stroke(1.5f)
                        )
                    }
                }

                // Power-up drops
                state.powerUpDrops.forEach { drop ->
                    val dropColor = when (drop.type) {
                        PowerUpType.WIDE_PADDLE -> DropColorWidePaddle
                        PowerUpType.MULTI_BALL  -> DropColorMultiBall
                        PowerUpType.SLOW_BALL   -> DropColorSlowBall
                        PowerUpType.LASER_PADDLE -> DropColorLaser
                    }
                    drawRoundRect(
                        color        = dropColor,
                        topLeft      = Offset(drop.x - 12f, drop.y - 7f),
                        size         = Size(24f, 14f),
                        cornerRadius = CornerRadius(5f)
                    )
                    drawRoundRect(
                        color        = Color.White.copy(alpha = 0.4f),
                        topLeft      = Offset(drop.x - 12f, drop.y - 7f),
                        size         = Size(24f, 14f),
                        cornerRadius = CornerRadius(5f),
                        style        = Stroke(1.5f)
                    )
                }

                // Lasers
                state.lasers.forEach { laser ->
                    drawRoundRect(
                        color        = DropColorLaser,
                        topLeft      = Offset(laser.x - 2f, laser.y),
                        size         = Size(4f, 16f),
                        cornerRadius = CornerRadius(2f)
                    )
                }

                // Paddle — glow when wide paddle is active
                val paddleGlow = if (state.widePaddleTimer > 0f) DropColorWidePaddle else PaddleColor
                drawRoundRect(
                    color        = paddleGlow,
                    topLeft      = Offset(state.paddle.x, state.paddle.y),
                    size         = Size(state.paddle.width, state.paddle.height),
                    cornerRadius = CornerRadius(4f)
                )

                // Balls
                state.balls.forEach { ball ->
                    drawCircle(
                        color  = Primary,
                        radius = ball.radius,
                        center = Offset(ball.x, ball.y)
                    )
                }

                // Ball trails (rendered before ball for layering)
                state.ballTrails.forEach { trail ->
                    drawCircle(
                        color  = Primary.copy(alpha = trail.alpha * 0.5f),
                        radius = GameEngine.GameConstants.BALL_RADIUS * 0.7f,
                        center = Offset(trail.x, trail.y)
                    )
                }

                // Particles
                state.particles.forEach { p ->
                    drawCircle(
                        color  = p.color.copy(alpha = p.life),
                        radius = p.size,
                        center = Offset(p.x, p.y)
                    )
                }
            }
        }

        // 3. HUD & overlays
        gameState?.let { state ->
            if (state.phase != GamePhase.OVER) {
                HUD(state, scoreScale.value)
            }

            if (waveAlpha.value > 0f) {
                WaveOverlay(state.wave + 1, waveAlpha.value)
            }

            if (state.phase == GamePhase.READY || state.phase == GamePhase.START) {
                LaunchPrompt(state.lives, state.phase)
            }

            if (state.phase == GamePhase.OVER) {
                GameOverOverlay(
                    score    = state.score,
                    wave     = state.wave + 1,
                    newRecord = newRecord,
                    onReplay = {
                        gameState = GameEngine.initialGameState(screenW, screenH)
                        newRecord = false
                    },
                    onScores = onScores,
                    onMenu   = onBack
                )
            }
        }
    }
}

// ── Sub-composables ───────────────────────────────────────────────────────────

@Composable
fun HUD(state: GameState, scoreScale: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Column {
            Text("WAVE", fontSize = 9.sp, color = TextDim, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text("${state.wave + 1}", fontSize = 20.sp, color = Primary, fontWeight = FontWeight.Bold)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text     = "${state.score}",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color    = TextPrimary,
                modifier = Modifier.graphicsLayer { scaleX = scoreScale; scaleY = scoreScale }
            )
            // Wide paddle timer bar
            if (state.widePaddleTimer > 0f) {
                val progress = (state.widePaddleTimer / WIDE_PADDLE_DURATION).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .width((60 * progress).dp)
                        .height(3.dp)
                        .background(DropColorWidePaddle)
                )
            }
            // Slow ball timer bar
            if (state.slowBallTimer > 0f) {
                val progress = (state.slowBallTimer / SLOW_BALL_DURATION).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .width((60 * progress).dp)
                        .height(3.dp)
                        .background(DropColorSlowBall)
                )
            }
            // Laser paddle timer bar
            if (state.laserPaddleTimer > 0f) {
                val progress = (state.laserPaddleTimer / LASER_PADDLE_DURATION).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .width((60 * progress).dp)
                        .height(3.dp)
                        .background(DropColorLaser)
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("LIVES", fontSize = 9.sp, color = TextDim, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { i ->
                    Text(
                        text  = if (i < state.lives) "●" else "○",
                        fontSize = 14.sp,
                        color = if (i < state.lives) PaddleColor else TextDim.copy(alpha = 0.3f)
                    )
                }
            }
            // Multi-ball count
            if (state.balls.size > 1) {
                Text("×${state.balls.size}", fontSize = 11.sp, color = DropColorMultiBall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LaunchPrompt(lives: Int, phase: GamePhase) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 160.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (lives < 3 && phase == GamePhase.READY) {
                Text(
                    "$lives ${if (lives == 1) "LIFE" else "LIVES"} REMAINING",
                    fontSize = 12.sp, color = PaddleColor, letterSpacing = 2.sp, fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(8.dp))
            }
            Text("TOUCH TO LAUNCH", fontSize = 14.sp, color = TextSecondary, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun WaveOverlay(waveNum: Int, alpha: Float) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            "WAVE $waveNum",
            fontSize   = 40.sp,
            fontWeight = FontWeight.Bold,
            color      = Accent.copy(alpha = alpha),
            letterSpacing = 8.sp
        )
    }
}

@Composable
fun GameOverOverlay(
    score: Int,
    wave: Int,
    newRecord: Boolean,
    onReplay: () -> Unit,
    onScores: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("GAME OVER", fontSize = 48.sp, color = Color.Red, fontWeight = FontWeight.ExtraBold)
            if (newRecord) Text("NEW RECORD!", fontSize = 20.sp, color = Color.Yellow)
            Spacer(Modifier.height(16.dp))
            Text("SCORE: $score", fontSize = 24.sp, color = Color.White)
            Text("WAVE: $wave",   fontSize = 18.sp, color = Color.Gray)
            Spacer(Modifier.height(32.dp))
            Button(onClick = onReplay)           { Text("PLAY AGAIN") }
            TextButton(onClick = onScores)       { Text("HIGH SCORES",  color = Color.White) }
            TextButton(onClick = onMenu)         { Text("MAIN MENU",    color = Color.Gray) }
        }
    }
}