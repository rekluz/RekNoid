package com.reknoid.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.reknoid.R

class SoundManager(context: Context) {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val brickHit = soundPool.load(context, R.raw.impactplate_medium_000, 1)
    private val brickBreak = soundPool.load(context, R.raw.impactmining_003, 1)
    private val paddleHit = soundPool.load(context, R.raw.impactmetal_light_004, 1)
    private val lifeLost = soundPool.load(context, R.raw.impacttin_medium_002, 1)
    private val powerUpCollect = soundPool.load(context, R.raw.laserretro_000, 1)

    fun playBrickHit() = soundPool.play(brickHit, 0.6f, 0.6f, 1, 0, 1f)
    fun playBrickBreak() = soundPool.play(brickBreak, 0.8f, 0.8f, 1, 0, 1f)
    fun playPaddleHit() = soundPool.play(paddleHit, 0.7f, 0.7f, 1, 0, 1f)
    fun playLifeLost() = soundPool.play(lifeLost, 1f, 1f, 1, 0, 1f)
    fun playPowerUpCollect() = soundPool.play(powerUpCollect, 0.8f, 0.8f, 1, 0, 1f)

    fun release() = soundPool.release()
}
