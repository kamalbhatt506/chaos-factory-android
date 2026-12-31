package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.engine.GameEventListener
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class CartoonAudioManager(context: Context) : GameEventListener {

    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.55f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var hapticsEnabled: Boolean = true

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    private var activeSfxTracks = mutableListOf<AudioTrack>()

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun startMusic() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            musicTrack = track
            runCatching { track.play() }

            // Playful bouncy cartoon factory loop (C major / pentatonic marimba feel)
            val melody = doubleArrayOf(
                523.25, 0.0, 659.25, 587.33, 523.25, 783.99, 659.25, 0.0,
                587.33, 659.25, 783.99, 880.0, 783.99, 0.0, 659.25, 587.33,
                523.25, 523.25, 659.25, 783.99, 1046.5, 880.0, 783.99, 659.25,
                587.33, 0.0, 659.25, 523.25, 392.0, 0.0, 523.25, 0.0
            )
            val bass = doubleArrayOf(
                130.81, 0.0, 196.0, 0.0, 130.81, 0.0, 196.0, 0.0,
                146.83, 0.0, 220.0, 0.0, 196.0, 0.0, 146.83, 0.0,
                130.81, 0.0, 196.0, 0.0, 174.61, 0.0, 196.0, 0.0,
                146.83, 0.0, 196.0, 0.0, 130.81, 0.0, 130.81, 0.0
            )
            val stepSamples = (sampleRate * 0.165).toInt()
            val pcm = ShortArray(stepSamples)
            var step = 0

            while (isActive) {
                val vol = if (musicEnabled) musicVolume.coerceIn(0f, 1f) * 0.24f else 0f
                val mFreq = melody[step % melody.size]
                val bFreq = bass[step % bass.size]
                for (i in 0 until stepSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 9.5)
                    val mWave = if (mFreq > 0.0) {
                        sin(2.0 * PI * mFreq * t) * 0.72 + sin(4.0 * PI * mFreq * t) * 0.18
                    } else 0.0
                    val bWave = if (bFreq > 0.0) {
                        val bEnv = exp(-t * 5.0)
                        sin(2.0 * PI * bFreq * t) * 0.55 * bEnv
                    } else 0.0
                    val sample = ((mWave * env + bWave) * vol * Short.MAX_VALUE).toInt()
                    pcm[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                if (vol > 0.001f) {
                    runCatching { track.write(pcm, 0, pcm.size) }
                } else {
                    delay(140)
                }
                step++
            }
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        musicTrack = null
    }

    private fun playPcm(samples: ShortArray) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        scope.launch {
            val byteSize = samples.size * 2
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            runCatching {
                track.write(samples, 0, samples.size)
                track.play()
                synchronized(activeSfxTracks) {
                    activeSfxTracks.add(track)
                    if (activeSfxTracks.size > 8) {
                        val old = activeSfxTracks.removeAt(0)
                        runCatching { old.stop(); old.release() }
                    }
                }
                delay((samples.size * 1000L / sampleRate) + 80L)
                synchronized(activeSfxTracks) {
                    activeSfxTracks.remove(track)
                }
                track.release()
            }
        }
    }

    private fun synthSweep(
        startHz: Double,
        endHz: Double,
        durationSec: Double,
        gain: Double = 0.5,
        vibratoHz: Double = 0.0,
        vibratoDepth: Double = 0.0
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val vol = sfxVolume.coerceIn(0f, 1f) * gain
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val t = i.toDouble() / sampleRate
            val freq = startHz + (endHz - startHz) * p + sin(2.0 * PI * vibratoHz * t) * vibratoDepth
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - p).let { it * it }
            val v = (sin(phase) * env * vol * Short.MAX_VALUE).toInt()
            out[i] = v.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthNotes(freqs: DoubleArray, noteSec: Double, gain: Double = 0.48): ShortArray {
        val perNote = (sampleRate * noteSec).toInt().coerceAtLeast(1)
        val out = ShortArray(perNote * freqs.size)
        val vol = sfxVolume.coerceIn(0f, 1f) * gain
        for ((idx, f) in freqs.withIndex()) {
            var phase = 0.0
            for (i in 0 until perNote) {
                val p = i.toDouble() / perNote
                phase += 2.0 * PI * f / sampleRate
                val env = exp(-p * 4.5)
                val v = ((sin(phase) + 0.25 * sin(phase * 2.0)) * env * vol * Short.MAX_VALUE).toInt()
                out[idx * perNote + i] = v.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun buzz(ms: Long) {
        if (!hapticsEnabled) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        }
    }

    fun playButtonClick() {
        playPcm(synthSweep(460.0, 740.0, 0.06, 0.28))
        buzz(12)
    }

    override fun onJump(isDouble: Boolean) {
        if (isDouble) {
            playPcm(synthSweep(420.0, 980.0, 0.14, 0.42))
            buzz(18)
        } else {
            playPcm(synthSweep(260.0, 620.0, 0.12, 0.40))
        }
    }

    override fun onSpring() {
        playPcm(synthSweep(220.0, 880.0, 0.28, 0.48, vibratoHz = 26.0, vibratoDepth = 55.0))
        buzz(25)
    }

    override fun onCoin(combo: Int, isGem: Boolean) {
        val base = 780.0 + (combo.coerceAtMost(8) * 65.0)
        if (isGem) {
            playPcm(synthNotes(doubleArrayOf(base, base * 1.25, base * 1.5), 0.075, 0.42))
            buzz(20)
        } else {
            playPcm(synthNotes(doubleArrayOf(base, base * 1.33), 0.06, 0.36))
        }
    }

    override fun onPowerUp() {
        playPcm(synthNotes(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.08, 0.46))
        buzz(30)
    }

    override fun onCheckpoint() {
        playPcm(synthNotes(doubleArrayOf(659.25, 880.0, 1174.66), 0.09, 0.42))
        buzz(28)
    }

    override fun onSecretFound() {
        playPcm(synthNotes(doubleArrayOf(587.33, 739.99, 880.0, 1174.66, 1479.98), 0.08, 0.44))
        buzz(35)
    }

    override fun onBotStomp() {
        playPcm(synthSweep(340.0, 120.0, 0.16, 0.55))
        buzz(35)
    }

    override fun onShieldSave() {
        playPcm(synthSweep(900.0, 320.0, 0.22, 0.5, vibratoHz = 22.0, vibratoDepth = 40.0))
        buzz(40)
    }

    override fun onChaosEvent() {
        playPcm(synthNotes(doubleArrayOf(440.0, 587.33, 440.0, 698.46), 0.07, 0.34))
    }

    override fun onDefeat() {
        playPcm(synthSweep(420.0, 110.0, 0.45, 0.52, vibratoHz = 12.0, vibratoDepth = 22.0))
        buzz(75)
    }

    override fun onVictory() {
        playPcm(synthNotes(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 987.77, 1046.5), 0.11, 0.5))
        buzz(50)
    }

    fun release() {
        stopMusic()
        synchronized(activeSfxTracks) {
            activeSfxTracks.forEach { runCatching { it.stop(); it.release() } }
            activeSfxTracks.clear()
        }
        scope.cancel()
    }
}
