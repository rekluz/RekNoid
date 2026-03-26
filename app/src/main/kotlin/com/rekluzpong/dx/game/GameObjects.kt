package com.rekluzpong.game

import androidx.compose.ui.graphics.Color

// ── Data classes ─────────────────────────────────────────────────────────────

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
    val height: Float
)

data class Egg(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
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
    val life: Float,          // 0..1
    val size: Float,
    val color: Color
)

enum class GamePhase { READY, PLAYING, OVER }

data class GameState(
    val ball: Ball,
    val paddle: Paddle,
    val eggs: List<Egg>,
    val particles: List<Particle>,
    val score: Int = 0,
    val wave: Int = 0,
    val phase: GamePhase = GamePhase.READY,
    val newRecord: Boolean = false
)
