package com.reknoid.game

import androidx.compose.ui.graphics.Color
import com.reknoid.ui.theme.PaddleColor
import com.reknoid.ui.theme.Primary
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object GameEngine {
    object GameConstants {
        const val WALL                 = 5f
        const val BALL_RADIUS          = 10f
        const val PADDLE_W             = 180f
        const val PADDLE_H             = 14f
        const val PADDLE_BOTTOM_OFFSET = 260f
        const val EGG_COLS             = 6
        const val EGG_ROWS_BASE        = 6
        const val EGG_H                = 30f
        const val EGG_GAP_X            = 6f
        const val EGG_GAP_Y            = 8f
        const val EGG_START_Y          = 100f
        const val INITIAL_SPEED        = 15f
        const val SPEED_PER_WAVE       = 0.8f
        const val MAX_SPEED            = 22f
    }

    const val POWER_UP_FALL_SPEED    = 5f
    const val WIDE_PADDLE_DURATION   = 10000f
    const val WIDE_PADDLE_MULTIPLIER = 1.6f
    const val SLOW_BALL_DURATION     = 8000f
    const val SLOW_BALL_MULTIPLIER   = 0.5f
    const val LASER_PADDLE_DURATION  = 10000f
    const val LASER_COOLDOWN         = 350f
    const val LASER_SPEED            = 18f

    fun maxHpFor(type: BrickType): Int = when (type) {
        BrickType.NORMAL         -> 1
        BrickType.STRONG_2       -> 2
        BrickType.STRONG_3       -> 3
        BrickType.INDESTRUCTIBLE -> Int.MAX_VALUE
        BrickType.POWER_UP       -> 1
        BrickType.EXPLOSIVE      -> 1
        BrickType.EMPTY          -> 0
    }

    fun makeEggs(wave: Int, screenW: Float): List<Egg> {
        val baseRows = min(GameEngine.GameConstants.EGG_ROWS_BASE + wave / 2, 10)
        val eggW     = (screenW - GameEngine.GameConstants.WALL * 2 - 8f) / GameEngine.GameConstants.EGG_COLS - GameEngine.GameConstants.EGG_GAP_X
        val totalW   = GameEngine.GameConstants.EGG_COLS * eggW + (GameEngine.GameConstants.EGG_COLS - 1) * GameEngine.GameConstants.EGG_GAP_X
        val startX   = (screenW - totalW) / 2f

        var id = 0
        val result = mutableListOf<Egg>()
        val slots  = mutableListOf<Pair<Int, Int>>()

        for (r in 0 until baseRows + 2) {
            for (c in 0 until GameEngine.GameConstants.EGG_COLS) slots.add(r to c)
        }

        slots.shuffle()
        val selectedSlots = slots.take(baseRows * GameEngine.GameConstants.EGG_COLS)
            .sortedWith(compareBy({ it.first }, { it.second }))

        for ((r, c) in selectedSlots) {
            val x = startX + c * (eggW + GameEngine.GameConstants.EGG_GAP_X)
            val y = GameEngine.GameConstants.EGG_START_Y + r * (GameEngine.GameConstants.EGG_H + GameEngine.GameConstants.EGG_GAP_Y)
        val type = when {
            r == 0 && wave >= 3                      -> BrickType.STRONG_3
            r <= 1 && wave >= 1                      -> BrickType.STRONG_2
            wave >= 2 && Random.nextFloat() < 0.12f  -> BrickType.POWER_UP
            else                                     -> BrickType.NORMAL
        }
        result += createEggFromBrick(id++, x, y, eggW, GameEngine.GameConstants.EGG_H, type, r)
    }
    return result
}

    fun initialGameState(screenW: Float, screenH: Float): GameState {
        val paddleY = screenH - GameEngine.GameConstants.PADDLE_BOTTOM_OFFSET - GameEngine.GameConstants.PADDLE_H
        return GameState(
            balls  = listOf(makeBall(screenW, screenH, 0)),
            paddle = Paddle(screenW / 2f - GameEngine.GameConstants.PADDLE_W / 2f, paddleY, GameEngine.GameConstants.PADDLE_W, GameEngine.GameConstants.PADDLE_H),
            eggs   = makeEggs(0, screenW),
            lives  = 3,
            phase  = GamePhase.START
        )
    }

    fun advanceWave(state: GameState, screenW: Float, screenH: Float): GameState {
        val nextWave = state.wave + 1
        val paddleY  = screenH - GameEngine.GameConstants.PADDLE_BOTTOM_OFFSET - GameEngine.GameConstants.PADDLE_H
        return state.copy(
            balls               = listOf(makeBall(screenW, screenH, nextWave)),
            paddle              = state.paddle.copy(x = screenW / 2f - GameEngine.GameConstants.PADDLE_W / 2f, y = paddleY, width = GameEngine.GameConstants.PADDLE_W),
            eggs                = makeEggs(nextWave, screenW),
            wave                = nextWave,
            phase               = GamePhase.READY,
            particles           = emptyList(),
            ballTrails          = emptyList(),
            powerUpDrops        = emptyList(),
            lasers              = emptyList(),
            widePaddleTimer     = 0f,
            slowBallTimer       = 0f,
            laserPaddleTimer    = 0f,
            laserCooldownTimer  = 0f
        )
    }

    internal fun makeBall(screenW: Float, screenH: Float, wave: Int): Ball {
    val speed = min(GameEngine.GameConstants.INITIAL_SPEED + wave * GameEngine.GameConstants.SPEED_PER_WAVE, GameEngine.GameConstants.MAX_SPEED)
    val angle = (Random.nextFloat() - 0.5f) * 0.8f
    return Ball(screenW / 2f, screenH * 0.65f, speed * sin(angle), -speed, GameEngine.GameConstants.BALL_RADIUS)
}

    private var dropSeq     = 0L
    private var particleSeq = 0L
    private var laserSeq     = 0L

    fun tick(state: GameState, screenW: Float, screenH: Float, deltaMs: Float): Triple<GameState, Boolean, GameEvent> {
    if (state.phase != GamePhase.PLAYING) return Triple(state, false, GameEvent())

    val dt      = (deltaMs / 16.67f).coerceIn(0.5f, 2.5f)
    val baseSpeed = min(GameEngine.GameConstants.INITIAL_SPEED + state.wave * GameEngine.GameConstants.SPEED_PER_WAVE, GameEngine.GameConstants.MAX_SPEED)
    val speedMultiplier = if (state.slowBallTimer > 0f) GameEngine.SLOW_BALL_MULTIPLIER else 1f
    val speed = baseSpeed * speedMultiplier

    val newParticles   = state.particles.toMutableList()
    val newBallTrails  = state.ballTrails.toMutableList()
    val spawnedDrops   = mutableListOf<PowerUpDrop>()
    val spawnedLasers  = mutableListOf<Laser>()
    var eggs           = state.eggs.toMutableList()
    var totalScore     = 0
    val survivingBalls = mutableListOf<Ball>()
    var newLasers      = state.lasers.toMutableList()
    var event          = GameEvent()

    // ── Power-up timers ────────────────────────────────────────────────────────
    val newWidePaddleTimer = (state.widePaddleTimer - deltaMs).coerceAtLeast(0f)
    val newSlowBallTimer  = (state.slowBallTimer - deltaMs).coerceAtLeast(0f)
    val newLaserPaddleTimer = (state.laserPaddleTimer - deltaMs).coerceAtLeast(0f)
    val newLaserCooldown  = (state.laserCooldownTimer - deltaMs).coerceAtLeast(0f)
    val effectivePaddleW  = if (newWidePaddleTimer > 0f) GameEngine.GameConstants.PADDLE_W * GameEngine.WIDE_PADDLE_MULTIPLIER else GameEngine.GameConstants.PADDLE_W
    val paddle            = state.paddle.copy(width = effectivePaddleW)

    // ── Auto-fire lasers ────────────────────────────────────────────────────────
    val autoFire = newLaserPaddleTimer > 0f && newLaserCooldown <= 0f
    if (autoFire) {
        spawnedLasers += Laser(++laserSeq, paddle.x + 8f, paddle.y, 0f, -GameEngine.LASER_SPEED)
        spawnedLasers += Laser(++laserSeq, paddle.x + paddle.width - 8f, paddle.y, 0f, -GameEngine.LASER_SPEED)
        newLasers = spawnedLasers.toMutableList()
    }

    // ── Update lasers ────────────────────────────────────────────────────────────
    val survivingLasers = mutableListOf<Laser>()
    for (laser in state.lasers + spawnedLasers) {
        var lx = laser.x + laser.vx * dt
        var ly = laser.y + laser.vy * dt * 8f

        var hitEgg = false
        for (i in eggs.indices) {
            val egg = eggs[i]
            if (!egg.active) continue
            if (lx >= egg.x && lx <= egg.x + egg.width && ly >= egg.y && ly <= egg.y + egg.height) {
                if (egg.type != BrickType.INDESTRUCTIBLE) {
                    val newHp = egg.hp - 1
                    if (newHp <= 0) {
                        eggs[i] = egg.copy(hp = 0, active = false)
                        totalScore += egg.points
                        spawnBurst(newParticles, egg.x + egg.width / 2f, egg.y + egg.height / 2f, egg.color, 10)
                        if (egg.type == BrickType.POWER_UP) {
                            val dropType = PowerUpType.entries.filter { it != PowerUpType.LASER_PADDLE }.random()
                            spawnedDrops += PowerUpDrop(++dropSeq, egg.x + egg.width / 2f, egg.y + egg.height, dropType)
                        }
                    } else {
                        eggs[i] = egg.copy(hp = newHp)
                        spawnBurst(newParticles, egg.x + egg.width / 2f, egg.y + egg.height / 2f, egg.color, 4)
                    }
                }
                hitEgg = true
                break
            }
        }

        if (!hitEgg && ly > GameEngine.GameConstants.WALL) {
            survivingLasers += laser.copy(x = lx, y = ly)
        }
    }

    // ── Ball loop ───────────────────────────────────────────────────────────────
    for (ball in state.balls) {
        var bx = ball.x + ball.vx * dt * speedMultiplier
        var by = ball.y + ball.vy * dt * speedMultiplier
        var vx = ball.vx
        var vy = ball.vy
        val r  = ball.radius

        // Walls
        if (bx - r <= GameEngine.GameConstants.WALL)           { bx = GameEngine.GameConstants.WALL + r;           vx = abs(vx);  spawnWallParticles(newParticles, bx, by, Primary) }
        if (bx + r >= screenW - GameEngine.GameConstants.WALL) { bx = screenW - GameEngine.GameConstants.WALL - r;  vx = -abs(vx); spawnWallParticles(newParticles, bx, by, Primary) }
        if (by - r <= GameEngine.GameConstants.WALL)            { by = GameEngine.GameConstants.WALL + r;           vy = abs(vy);  spawnWallParticles(newParticles, bx, by, Primary) }

        // Paddle
        if (vy > 0f &&
            by + r >= paddle.y &&
            by + r <= paddle.y + paddle.height + abs(vy) + 2f &&
            bx >= paddle.x - r &&
            bx <= paddle.x + paddle.width + r
        ) {
            by = paddle.y - r
            val hitRatio = ((bx - paddle.x) / paddle.width).coerceIn(0f, 1f)
            val angle    = (hitRatio - 0.5f) * 2f * (Math.PI / 180.0 * 70.0).toFloat()
            vx = speed * sin(angle) + paddle.vx * 0.45f
            vy = -abs(speed * cos(angle))
            spawnBurst(newParticles, bx, paddle.y, PaddleColor, 6)
            event = event.copy(paddleHit = true)
        }

        // Eggs
        for (i in eggs.indices) {
            val egg = eggs[i]
            if (!egg.active) continue
            val closestX = bx.coerceIn(egg.x, egg.x + egg.width)
            val closestY = by.coerceIn(egg.y, egg.y + egg.height)
            val dx = bx - closestX
            val dy = by - closestY
            if (dx * dx + dy * dy <= r * r) {
                if (egg.type != BrickType.INDESTRUCTIBLE) {
                    val newHp = egg.hp - 1
                    if (newHp <= 0) {
                        eggs[i] = egg.copy(hp = 0, active = false)
                        totalScore += egg.points
                        spawnBurst(newParticles, egg.x + egg.width / 2f, egg.y + egg.height / 2f, egg.color, 10)
                        spawnFragments(newParticles, egg.x, egg.y, egg.width, egg.height, egg.color, 8)
                        spawnFlash(newParticles, egg.x + egg.width / 2f, egg.y + egg.height / 2f, egg.color)
                        event = event.copy(brickBreak = true)
                        if (egg.type == BrickType.POWER_UP) {
                            val dropType = PowerUpType.entries.filter { it != PowerUpType.LASER_PADDLE }.random()
                            spawnedDrops += PowerUpDrop(++dropSeq, egg.x + egg.width / 2f, egg.y + egg.height, dropType)
                        }
                    } else {
                        eggs[i] = egg.copy(hp = newHp)
                        spawnBurst(newParticles, egg.x + egg.width / 2f, egg.y + egg.height / 2f, egg.color, 4)
                        event = event.copy(brickHit = true)
                    }
                }
                if (abs(dx) > abs(dy)) vx = -vx else vy = -vy
                break
            }
        }

        if (by - r <= screenH + 20f) {
            survivingBalls += Ball(bx, by, vx, vy, r)
            newBallTrails.add(BallTrail(bx, by, 0.6f))
            newBallTrails.add(BallTrail(bx - ball.vx * 0.3f, by - ball.vy * 0.3f, 0.3f))
            newBallTrails.add(BallTrail(bx - ball.vx * 0.6f, by - ball.vy * 0.6f, 0.1f))
        }
    }

    // ── Power-up drops ─────────────────────────────────────────────────────────
    var finalWidePaddleTimer = newWidePaddleTimer
    var finalSlowBallTimer   = newSlowBallTimer
    var finalLaserPaddleTimer = newLaserPaddleTimer
    var finalLaserCooldown   = newLaserCooldown
    val finalBalls           = survivingBalls.toMutableList()
    val remainingDrops       = mutableListOf<PowerUpDrop>()

    for (drop in state.powerUpDrops + spawnedDrops) {
        val newY   = drop.y + GameEngine.POWER_UP_FALL_SPEED * dt * 8f
        val caught = newY + 8f >= paddle.y &&
                newY <= paddle.y + paddle.height &&
                drop.x >= paddle.x - 10f &&
                drop.x <= paddle.x + paddle.width + 10f

        if (caught) {
            event = event.copy(powerUpCollect = true)
            when (drop.type) {
                PowerUpType.WIDE_PADDLE -> {
                    finalWidePaddleTimer = GameEngine.WIDE_PADDLE_DURATION
                }
                PowerUpType.MULTI_BALL -> {
                    val s = speed
                    finalBalls += Ball(paddle.x + effectivePaddleW / 2f - 12f, paddle.y - GameEngine.GameConstants.BALL_RADIUS, -s * 0.5f,  -s * 0.866f, GameEngine.GameConstants.BALL_RADIUS)
                    finalBalls += Ball(paddle.x + effectivePaddleW / 2f + 12f, paddle.y - GameEngine.GameConstants.BALL_RADIUS,  s * 0.5f,  -s * 0.866f, GameEngine.GameConstants.BALL_RADIUS)
                }
                PowerUpType.SLOW_BALL -> {
                    finalSlowBallTimer = GameEngine.SLOW_BALL_DURATION
                }
                PowerUpType.LASER_PADDLE -> {
                    finalLaserPaddleTimer = GameEngine.LASER_PADDLE_DURATION
                    finalLaserCooldown = GameEngine.LASER_COOLDOWN
                }
            }
        } else if (newY < screenH + 20f) {
            remainingDrops += drop.copy(y = newY)
        }
    }

    // ── Particles ──────────────────────────────────────────────────────────────
    val updatedParticles = newParticles
        .map    { it.copy(x = it.x + it.vx * dt, y = it.y + it.vy * dt, vy = it.vy + 0.12f * dt, life = it.life - 0.035f * dt) }
        .filter { it.life > 0f }

    val updatedTrails = newBallTrails
        .map { it.copy(alpha = it.alpha - 0.04f * dt) }
        .filter { it.alpha > 0f }

    val newScore = state.score + totalScore

    // ── Ball-out / life loss ─────────────────────────────────────────────────
    if (finalBalls.isEmpty()) {
        val livesLeft = state.lives - 1
        event = event.copy(lifeLost = true)
        return if (livesLeft > 0) {
            Triple(
                state.copy(
                    balls              = listOf(makeBall(screenW, screenH, state.wave)),
                    paddle             = paddle,
                    lives              = livesLeft,
                    phase              = GamePhase.READY,
                    eggs               = eggs,
                    particles          = updatedParticles,
                    ballTrails         = emptyList(),
                    powerUpDrops       = emptyList(),
                    lasers             = emptyList(),
                    widePaddleTimer   = 0f,
                    slowBallTimer     = 0f,
                    laserPaddleTimer  = 0f,
                    laserCooldownTimer = 0f,
                    score              = newScore
                ),
                false,
                event
            )
        } else {
            Triple(
                state.copy(
                    balls              = emptyList(),
                    paddle             = paddle,
                    lives              = 0,
                    phase              = GamePhase.OVER,
                    eggs               = eggs,
                    particles          = updatedParticles,
                    ballTrails         = emptyList(),
                    powerUpDrops       = emptyList(),
                    lasers             = emptyList(),
                    widePaddleTimer   = 0f,
                    slowBallTimer     = 0f,
                    laserPaddleTimer  = 0f,
                    laserCooldownTimer = 0f,
                    score              = newScore
                ),
                false,
                event
            )
        }
    }

    val waveCleared = totalScore > 0 && eggs.none { it.active && it.type != BrickType.INDESTRUCTIBLE }

    return Triple(
        state.copy(
            balls               = finalBalls,
            paddle              = paddle,
            eggs                = eggs,
            particles           = updatedParticles,
            ballTrails          = updatedTrails,
            powerUpDrops        = remainingDrops,
            lasers              = survivingLasers,
            widePaddleTimer     = finalWidePaddleTimer,
            slowBallTimer       = finalSlowBallTimer,
            laserPaddleTimer    = finalLaserPaddleTimer,
            laserCooldownTimer = finalLaserCooldown,
            score               = newScore
        ),
        waveCleared,
        event
    )
    }

    private fun spawnWallParticles(list: MutableList<Particle>, x: Float, y: Float, color: Color) {
        repeat(3) {
            list += Particle(++particleSeq, x, y, (Random.nextFloat() - 0.5f) * 4f, (Random.nextFloat() - 0.5f) * 4f, 1f, 3f, color)
        }
    }

    private fun spawnBurst(list: MutableList<Particle>, x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            list += Particle(++particleSeq, x, y, (Random.nextFloat() - 0.5f) * 6f, (Random.nextFloat() - 0.5f) * 6f, 1f, 4f, color)
        }
    }

    private fun spawnFragments(list: MutableList<Particle>, x: Float, y: Float, w: Float, h: Float, color: Color, count: Int) {
        repeat(count) {
            val fx = x + Random.nextFloat() * w
            val fy = y + Random.nextFloat() * h
            list += Particle(++particleSeq, fx, fy, (Random.nextFloat() - 0.5f) * 8f, (Random.nextFloat() - 0.5f) * 8f - 2f, 1f, 3f, color)
        }
    }

    private fun spawnFlash(list: MutableList<Particle>, x: Float, y: Float, color: Color) {
        repeat(1) {
            list += Particle(++particleSeq, x, y, 0f, 0f, 1f, 12f, Color.White.copy(alpha = 0.9f))
        }
    }
}