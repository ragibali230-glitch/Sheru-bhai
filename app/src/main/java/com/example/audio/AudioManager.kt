package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.example.data.AudioSettings
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Self-contained synthesized PCM audio engine using Android AudioTrack + optional Hindi TTS.
 * Zero external audio assets required; all failures are safely caught so audio never crashes gameplay.
 */
class AudioManager(context: Context) {
    private val sampleRate = 22050
    private val sfxExecutor = Executors.newCachedThreadPool()
    @Volatile private var settings = AudioSettings()
    @Volatile private var initialized = false
    @Volatile private var released = false

    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        val hindi = Locale("hi", "IN")
                        val res = tts?.isLanguageAvailable(hindi) ?: TextToSpeech.LANG_NOT_SUPPORTED
                        if (res >= TextToSpeech.LANG_AVAILABLE) {
                            tts?.language = hindi
                        } else {
                            tts?.language = Locale.US
                        }
                        tts?.setPitch(0.84f)
                        tts?.setSpeechRate(0.92f)
                        ttsReady = true
                    }
                }
            }
        }
    }

    fun unlock() {
        initialized = true
    }

    fun updateSettings(newSettings: AudioSettings) {
        settings = newSettings
        if (newSettings.muted || !newSettings.voiceEnabled) {
            runCatching { tts?.stop() }
        }
    }

    private fun effSfxGain(): Float =
        if (settings.muted) 0f else (settings.masterVolume * settings.sfxVolume).coerceIn(0f, 1f)

    private fun effMusicGain(): Float =
        if (settings.muted) 0f else (settings.masterVolume * settings.musicVolume).coerceIn(0f, 1f)

    fun speakDialogue(hindiText: String) {
        if (!initialized || !ttsReady || settings.muted || !settings.voiceEnabled) return
        runCatching {
            tts?.speak(hindiText, TextToSpeech.QUEUE_FLUSH, null, "sheru_line")
        }
    }

    fun stopSpeech() {
        runCatching { tts?.stop() }
    }

    fun playClick() = playSfx(0.06f, 0.25f) { t, _ ->
        (sin(2 * PI * (680 + 420 * t) * t) * exp(-42.0 * t)).toFloat()
    }

    fun playRoyalBass() = playSfx(0.85f, 0.55f, isMusic = true) { t, dur ->
        val env = (1.0 - t / dur).coerceIn(0.0, 1.0)
        val f = 58.0 - 18.0 * (t / dur)
        ((sin(2 * PI * f * t) * 0.7 + sin(2 * PI * (f * 2.0) * t) * 0.28 + sin(2 * PI * (f * 3.0) * t) * 0.1) * env).toFloat()
    }

    fun playShot() = playSfx(0.14f, 0.42f) { t, _ ->
        val env = exp(-28.0 * t)
        val tone = sin(2 * PI * (240.0 * exp(-10.0 * t) + 75.0) * t)
        val noise = (Random.nextFloat() * 2f - 1f) * 0.55
        ((tone * 0.6 + noise * 0.45) * env).toFloat()
    }

    fun playImpact() = playSfx(0.12f, 0.35f) { t, _ ->
        val env = exp(-30.0 * t)
        ((sin(2 * PI * 115.0 * t) * 0.65 + (Random.nextFloat() * 2f - 1f) * 0.35) * env).toFloat()
    }

    fun playExplosion() = playSfx(0.75f, 0.68f) { t, dur ->
        val env = exp(-4.8 * t) * (1.0 - (t / dur) * 0.3).coerceAtLeast(0.0)
        val boom = sin(2 * PI * (95.0 * exp(-4.0 * t) + 32.0) * t)
        val crackle = (Random.nextFloat() * 2f - 1f) * 0.72
        ((boom * 0.65 + crackle * 0.55) * env).toFloat()
    }

    fun playPickup() = playSfx(0.32f, 0.4f) { t, _ ->
        val f = if (t < 0.11f) 587.3 else if (t < 0.2f) 880.0 else 1174.6
        val env = exp(-6.5 * t)
        (sin(2 * PI * f * t) * env).toFloat()
    }

    fun playCheckpoint() = playSfx(0.28f, 0.38f) { t, _ ->
        val f = if (t < 0.12f) 523.25 else 783.99
        val env = exp(-7.5 * t)
        ((sin(2 * PI * f * t) + 0.3 * sin(2 * PI * f * 1.5 * t)) * 0.7 * env).toFloat()
    }

    fun playHorn() = playSfx(0.42f, 0.42f) { t, dur ->
        val env = if (t < 0.03f) t / 0.03f else if (t > dur - 0.06f) ((dur - t) / 0.06f).coerceAtLeast(0f) else 1f
        val a = sin(2 * PI * 320.0 * t)
        val b = sin(2 * PI * 405.0 * t)
        (((a + b) * 0.45 + 0.15 * sin(2 * PI * 640.0 * t)) * env).toFloat()
    }

    fun playEnginePulse(speedRatio: Float, nitro: Boolean) {
        val gain = effSfxGain()
        if (!initialized || gain <= 0.01f || released) return
        val baseFreq = 52.0 + speedRatio.coerceIn(0f, 1.4f) * 95.0 + if (nitro) 48.0 else 0.0
        playSfx(0.11f, 0.18f) { t, dur ->
            val env = sin(PI * (t / dur)).coerceIn(0.0, 1.0)
            val rumble = sin(2 * PI * baseFreq * t) * 0.55 +
                sin(2 * PI * (baseFreq * 2.0) * t) * 0.25 +
                if (nitro) (Random.nextFloat() * 2f - 1f) * 0.22 else 0.0
            (rumble * env).toFloat()
        }
    }

    fun playNitro() = playSfx(0.45f, 0.34f) { t, dur ->
        val env = sin(PI * (t / dur)).coerceIn(0.0, 1.0)
        val sweep = sin(2 * PI * (280.0 + 900.0 * (t / dur)) * t)
        val hiss = (Random.nextFloat() * 2f - 1f) * 0.5
        ((sweep * 0.38 + hiss * 0.62) * env).toFloat()
    }

    fun playTireScreech() = playSfx(0.18f, 0.14f) { t, dur ->
        val env = sin(PI * (t / dur)).coerceIn(0.0, 1.0)
        val mod = sin(2 * PI * 24.0 * t)
        ((sin(2 * PI * (1280.0 + 80.0 * mod) * t) * 0.55 + (Random.nextFloat() * 2f - 1f) * 0.28) * env).toFloat()
    }

    fun playGavelSlam() = playSfx(0.38f, 0.62f) { t, _ ->
        val env = exp(-18.0 * t)
        val knock = sin(2 * PI * (165.0 * exp(-8.0 * t) + 60.0) * t)
        val crack = (Random.nextFloat() * 2f - 1f) * exp(-40.0 * t) * 0.6
        ((knock * 0.8 + crack) * env).toFloat()
    }

    fun playCountdownTick(urgent: Boolean) = playSfx(0.09f, if (urgent) 0.42f else 0.26f) { t, _ ->
        val f = if (urgent) 1046.5 else 720.0
        (sin(2 * PI * f * t) * exp(-25.0 * t)).toFloat()
    }

    fun playCrowdCheer() = playSfx(1.05f, 0.32f) { t, dur ->
        val env = (sin(PI * (t / dur))).coerceIn(0.0, 1.0)
        val wash = (Random.nextFloat() * 2f - 1f) * 0.65
        val chord = sin(2 * PI * 293.66 * t) * 0.15 + sin(2 * PI * 440.0 * t) * 0.15
        ((wash + chord) * env).toFloat()
    }

    fun playVictoryFanfare() = playSfx(1.1f, 0.5f, isMusic = true) { t, dur ->
        val f = when {
            t < 0.18f -> 392.00
            t < 0.36f -> 493.88
            t < 0.56f -> 587.33
            else -> 783.99
        }
        val env = if (t < 0.56f) 0.85f else ((dur - t) / (dur - 0.56f)).coerceIn(0f, 1f)
        ((sin(2 * PI * f * t) * 0.6 + sin(2 * PI * (f * 1.5) * t) * 0.25 + sin(2 * PI * (f * 2.0) * t) * 0.15) * env).toFloat()
    }

    private fun playSfx(
        durationSec: Float,
        volume: Float,
        isMusic: Boolean = false,
        generator: (t: Float, dur: Float) -> Float,
    ) {
        if (!initialized || released) return
        val gain = (if (isMusic) effMusicGain() else effSfxGain()) * volume
        if (gain <= 0.005f) return

        runCatching {
            sfxExecutor.execute {
                if (released) return@execute
                runCatching {
                    val samples = (sampleRate * durationSec).toInt().coerceAtLeast(128)
                    val buffer = ShortArray(samples)
                    for (i in 0 until samples) {
                        val t = i.toFloat() / sampleRate
                        val s = (generator(t, durationSec) * gain).coerceIn(-0.98f, 0.98f)
                        buffer[i] = (s * Short.MAX_VALUE).toInt().toShort()
                    }
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build(),
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setSampleRate(sampleRate)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build(),
                        )
                        .setBufferSizeInBytes(buffer.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(buffer, 0, buffer.size)
                    track.play()
                    Thread.sleep((durationSec * 1000).toLong() + 40L)
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun release() {
        released = true
        runCatching { tts?.stop(); tts?.shutdown() }
        runCatching { sfxExecutor.shutdownNow() }
    }
}
