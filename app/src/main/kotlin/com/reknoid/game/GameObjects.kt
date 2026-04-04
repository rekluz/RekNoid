package com.reknoid.game

import androidx.compose.ui.graphics.Color

enum class GamePhase {
    START, READY, PLAYING, WON, OVER
}

enum class PowerUpType {
    WIDE_PADDLE,
    MULTI_BALL,
    SLOW_BALL,
    LASER_PADDLE
}

data class Ball(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float
)

data class Paddle(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val vx: Float = 0f
)

data class Egg(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: BrickType,
    var hp: Int,
    val color: Color,
    val points: Int,
    val row: Int,
    val active: Boolean = true
)

data class Particle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val size: Float,
    val color: Color
)

data class PowerUpDrop(
    val id: Long,
    val x: Float,
    val y: Float,
    val type: PowerUpType
)

data class Laser(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float
)

data class GameState(
    val balls: List<Ball>,
    val paddle: Paddle,
    val eggs: List<Egg>,
    val particles: List<Particle> = emptyList(),
    val ballTrails: List<BallTrail> = emptyList(),
    val powerUpDrops: List<PowerUpDrop> = emptyList(),
    val lasers: List<Laser> = emptyList(),
    val widePaddleTimer: Float = 0f,
    val slowBallTimer: Float = 0f,
    val laserPaddleTimer: Float = 0f,
    val laserCooldownTimer: Float = 0f,
    val score: Int = 0,
    val lives: Int = 3,
    val wave: Int = 0,
    val phase: GamePhase = GamePhase.START
)

data class BallTrail(
    val x: Float,
    val y: Float,
    val alpha: Float
)

data class GameEvent(
    val brickHit: Boolean = false,
    val brickBreak: Boolean = false,
    val paddleHit: Boolean = false,
    val lifeLost: Boolean = false,
    val powerUpCollect: Boolean = false
)