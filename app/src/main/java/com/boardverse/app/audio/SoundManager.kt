package com.boardverse.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R

enum class SfxType {
    DICE_ROLL,
    TOKEN_MOVE,
    CAPTURE,
    LADDER,
    SNAKE,
    SIX_BONUS,
    WIN
}

class SoundManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SfxType, Int>()
    private var mediaPlayer: MediaPlayer? = null

    var sfxEnabled: Boolean = true
    var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startMusic() else pauseMusic()
        }
    var vibrationEnabled: Boolean = true

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attributes)
            .build()

        runCatching {
            soundPool?.let { pool ->
                soundIds[SfxType.DICE_ROLL] = pool.load(context, R.raw.sfx_dice_roll, 1)
                soundIds[SfxType.TOKEN_MOVE] = pool.load(context, R.raw.sfx_token_move, 1)
                soundIds[SfxType.CAPTURE] = pool.load(context, R.raw.sfx_capture, 1)
                soundIds[SfxType.LADDER] = pool.load(context, R.raw.sfx_ladder, 1)
                soundIds[SfxType.SNAKE] = pool.load(context, R.raw.sfx_snake, 1)
                soundIds[SfxType.SIX_BONUS] = pool.load(context, R.raw.sfx_six, 1)
                soundIds[SfxType.WIN] = pool.load(context, R.raw.sfx_win, 1)
            }
        }
    }

    fun play(type: SfxType, volume: Float = 0.85f) {
        if (!sfxEnabled) return
        val id = soundIds[type] ?: return
        runCatching {
            soundPool?.play(id, volume, volume, 1, 0, 1f)
        }
    }

    fun vibrate(durationMs: Long = 28L) {
        if (!vibrationEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    fun startMusic() {
        if (!musicEnabled) return
        runCatching {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer.create(context, R.raw.bgm_ambient)?.apply {
                    isLooping = true
                    setVolume(0.28f, 0.28f)
                }
            }
            if (mediaPlayer?.isPlaying == false) {
                mediaPlayer?.start()
            }
        }
    }

    fun pauseMusic() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
    }

    fun release() {
        runCatching {
            soundPool?.release()
            soundPool = null
        }
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }
}
