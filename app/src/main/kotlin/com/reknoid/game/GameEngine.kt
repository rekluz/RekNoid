package com.reknoid.game

import androidx.compose.ui.graphics.Color
import com.reknoid.ui.theme.EggRowColors
import com.reknoid.ui.theme.EggRowPoints
import com.reknoid.ui.theme.PaddleColor
import com.reknoid.ui.theme.Primary
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

// ── Constants ─────────────────────────────────────────────────────────────────

object GameConstants {
    const val WALL         = 5f
    const val BALL_RADIUS  = 10f
    const val PADDLE_W     = 180f
    const val PADDLE_H     = 14f
    const val PADDLE_BOTTOM_OFFSET = 260f
    const val LOWER_ZONE_FRACTION = 0.28f
    const val EGG_COLS     = 6
    const val EGG_ROWS_BASE= 6
    const val EGG_H        = 30f
    const val EGG_GAP_X    = 6f
    const val EGG_GAP_Y    = 8f
    const val EGG_START_Y  = 100f

    const val INITIAL_SPEED   = 15f
    const val SPEED_PER_WAVE  = 0.8f
    const val MAX_SPEED       = 22f
}

// ── Factory helpers ───────────────────────────────────────────────────────────

fun makeEggs(wave: Int, screenW: Float): List<Egg> {
    val baseRows = min(GameConstants.EGG_ROWS_BASE + wave / 2, 10)
    val eggW = (screenW - GameConstants.WALL * 2 - 8f) / GameConstants.EGG_COLS - GameConstants.EGG_GAP_X
    val totalW = GameConstants.EGG_COLS * eggW + (GameConstants.EGG_COLS - 1) * GameConstants.EGG_GAP_X
    val startX = (screenW - totalW) / 2f
    
    var id = 0
    val result = mutableListOf<Egg>()
    
    // Create a grid of possible positions
    val slots = mutableListOf<Pair<Int, Int>>()
    for (r in 0 until baseRows + 2) { // Allow for some extra rows to spread them out
        for (c in 0 until GameConstants.EGG_COLS) {
            slots.add(r to c)
        }
    }
    
    // Randomly pick a subset of these slots to create a "scattered" look
    // We want roughly (baseRows * EGG_COLS) total eggs
    val targetCount = baseRows * GameConstants.EGG_COLS
    slots.shuffle()
    
    val selectedSlots = slots.take(targetCount).sortedWith(compareBy({ it.first }, { it.second }))

    for ((r, c) in selectedSlots) {
        val colorIdx = r % EggRowColors.size
        
        // Add slight randomization to position within the slot
        val jitterX = (Random.nextFloat() - 0.5f) * 12f
        val jitterY = (Random.nextFloat() - 0.5f) * 12f
        
        result += Egg(
            id      = id++,
            x       = startX + c * (eggW + GameConstants.EGG_GAP_X) + jitterX,
            y       = GameConstants.EGG_START_Y + r * (GameConstants.EGG_H + GameConstants.EGG_GAP_Y) + jitterY,
            width   = eggW,
            height  = GameConstants.EGG_H,
            color   = EggRowColors[colorIdx],
            points  = EggRowPoints[colorIdx],
            row     = r,
            active  = true
        )
    }
    return result
}

fun initialGameState(screenW: Float, screenH: Float): GameState {
    val paddleY = screenH - GameConstants.PADDLE_BOTTOM_OFFSET - GameConstants.PADDLE_H
    return GameState(
        ball = makeBall(screenW, screenH, wave = 0),
        paddle = Paddle(
            x      = screenW / 2f - GameConstants.PADDLE_W / 2f,
            y      = paddleY,
            width  = GameConstants.PADDLE_W,
            height = GameConstants.PADDLE_H
        ),
        eggs = makeEggs(wave = 0, screenW = screenW),
        particles = emptyList()
    )
}

private fun makeBall(screenW: Float, screenH: Float, wave: Int): Ball {
    val speed = min(GameConstants.INITIAL_SPEED + wave * GameConstants.SPEED_PER_WAVE, GameConstants.MAX_SPEED)
    val angle  = (Random.nextFloat() - 0.5f) * 0.8f          // -0.4..0.4 rad from vertical
    return Ball(
        x      = screenW / 2f,
        y      = screenH * 0.65f,
        vx     = speed * kotlin.math.sin(angle),
        vy     = -speed,
        radius = GameConstants.BALL_RADIUS
    )
}

// ── Tick ──────────────────────────────────────────────────────────────────────

/**
 * Advances the game by one logical frame.
 * Returns the updated [GameState] and a flag indicating whether all eggs
 * were cleared this frame (triggers wave transition at the call site).
 */
fun tick(state: GameState, screenW: Float, screenH: Float, deltaMs: Float): Pair<GameState, Boolean> {
    if (state.phase != GamePhase.PLAYING) return state to false

    val dt = (deltaMs / 16.67f).coerceIn(0.5f, 2.5f)    // normalise to ~60 fps frame
    val speed = min(
        GameConstants.INITIAL_SPEED + state.wave * GameConstants.SPEED_PER_WAVE,
        GameConstants.MAX_SPEED
    )

    // ── Move ball ──────────────────────────────────────────────────────────────
    var bx = state.ball.x + state.ball.vx * dt
    var by = state.ball.y + state.ball.vy * dt
    var vx = state.ball.vx
    var vy = state.ball.vy

    // Normalise speed
    val cur = sqrt(vx * vx + vy * vy)
    if (cur > 0f) { vx = vx / cur * speed; vy = vy / cur * speed }

    val newParticles = state.particles.toMutableList()

    // ── Wall bounces ───────────────────────────────────────────────────────────
    val r = state.ball.radius
    if (bx - r <= GameConstants.WALL) {
        bx = GameConstants.WALL + r; vx = abs(vx)
        spawnWallParticles(newParticles, bx, by, Primary)
    }
    if (bx + r >= screenW - GameConstants.WALL) {
        bx = screenW - GameConstants.WALL - r; vx = -abs(vx)
        spawnWallParticles(newParticles, bx, by, Primary)
    }
    if (by - r <= GameConstants.WALL) {
        by = GameConstants.WALL + r; vy = abs(vy)
        spawnWallParticles(newParticles, bx, by, Primary)
    }

    // ── Paddle collision ───────────────────────────────────────────────────────
    val paddle = state.paddle
    if (vy > 0f &&
        by + r >= paddle.y &&
        by + r <= paddle.y + paddle.height + abs(vy) + 2f &&
        bx >= paddle.x - r &&
        bx <= paddle.x + paddle.width + r
    ) {
        by = paddle.y - r
        val hitRatio = ((bx - paddle.x) / paddle.width).coerceIn(0f, 1f)
        // Max angle ±70° — cos() stays positive so vy is always upward
        val maxAngle = (Math.PI / 180.0 * 70.0).toFloat()
        val angle = (hitRatio - 0.5f) * 2f * maxAngle
        vx = speed * kotlin.math.sin(angle)
        vy = -speed * kotlin.math.cos(angle)
        // Failsafe: never let the ball go downward after a paddle hit
        if (vy > 0f) vy = -vy
        spawnBurst(newParticles, bx, paddle.y, PaddleColor, 6)
    }

    // ── Egg collisions ─────────────────────────────────────────────────────────
    val eggs = state.eggs.toMutableList()
    var scoreGained = 0
    var waveCleared = false

    for (i in eggs.indices) {
        val egg = eggs[i]
        if (!egg.active) continue

        // Circle–AABB overlap
        val closestX = bx.coerceIn(egg.x, egg.x + egg.width)
        val closestY = by.coerceIn(egg.y, egg.y + egg.height)
        val dx = bx - closestX
        val dy = by - closestY
        if (dx * dx + dy * dy > r * r) continue

        eggs[i] = egg.copy(active = false)
        scoreGained += egg.points
        spawnBurst(newParticles, egg.x + egg.width / 2f, egg.y + egg.height / 2f, egg.color, 10)

        // Determine reflection axis
        val overlapL = bx - egg.x
        val overlapR = egg.x + egg.width - bx
        val overlapT = by - egg.y
        val overlapB = egg.y + egg.height - by
        if (min(overlapL, overlapR) < min(overlapT, overlapB)) {
            vx = if (overlapL < overlapR) -abs(vx) else abs(vx)
        } else {
            vy = if (overlapT < overlapB) -abs(vy) else abs(vy)
        }
        break    // one egg per frame keeps physics stable
    }

    val newScore = state.score + scoreGained
    if (scoreGained > 0 && eggs.none { it.active }) waveCleared = true

    // ── Update particles ───────────────────────────────────────────────────────
    val updatedParticles = newParticles
        .map { p ->
            p.copy(
                x    = p.x + p.vx * dt,
                y    = p.y + p.vy * dt,
                vy   = p.vy + 0.12f * dt,
                life = p.life - 0.035f * dt
            )
        }
        .filter { it.life > 0f }

    // ── Ball escaped ───────────────────────────────────────────────────────────
    val newPhase = if (by - r > screenH + 20f) GamePhase.OVER else GamePhase.PLAYING

    val newBall  = state.ball.copy(x = bx, y = by, vx = vx, vy = vy)
    val newState = state.copy(
        ball      = newBall,
        eggs      = eggs,
        particles = updatedParticles,
        score     = newScore,
        phase     = newPhase
    )
    return newState to waveCleared
}

/** Advance to the next wave: reset ball & eggs, keep score. */
fun advanceWave(state: GameState, screenW: Float, screenH: Float): GameState {
    val nextWave = state.wave + 1
    val paddleY  = screenH - GameConstants.PADDLE_BOTTOM_OFFSET - GameConstants.PADDLE_H
    return state.copy(
        ball      = makeBall(screenW, screenH, nextWave),
        eggs      = makeEggs(nextWave, screenW),
        particles = emptyList(),
        paddle    = state.paddle.copy(
            x = screenW / 2f - GameConstants.PADDLE_W / 2f,
            y = paddleY
        ),
        wave      = nextWave,
        phase     = GamePhase.PLAYING
    )
}

// ── Particle helpers ──────────────────────────────────────────────────────────

private var particleSeq = 0L

private fun spawnWallParticles(list: MutableList<Particle>, x: Float, y: Float, color: Color) {
    repeat(3) {
        val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
        list += Particle(
            id    = ++particleSeq,
            x = x, y = y,
            vx    = kotlin.math.cos(angle) * (1.5f + Random.nextFloat() * 2.5f),
            vy    = kotlin.math.sin(angle) * (1.5f + Random.nextFloat() * 2.5f),
            life  = 1f,
            size  = 2f + Random.nextFloat() * 3f,
            color = color
        )
    }
    trimParticles(list)
}

private fun spawnBurst(list: MutableList<Particle>, x: Float, y: Float, color: Color, count: Int) {
    repeat(count) {
        val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
        val spd   = 1.5f + Random.nextFloat() * 4f
        list += Particle(
            id    = ++particleSeq,
            x = x, y = y,
            vx    = kotlin.math.cos(angle) * spd,
            vy    = kotlin.math.sin(angle) * spd,
            life  = 1f,
            size  = 2f + Random.nextFloat() * 5f,
            color = color
        )
    }
    trimParticles(list)
}

private fun trimParticles(list: MutableList<Particle>) {
    if (list.size > 80) list.subList(0, list.size - 80).clear()
}
