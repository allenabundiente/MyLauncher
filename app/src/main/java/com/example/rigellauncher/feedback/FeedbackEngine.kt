package com.example.rigellauncher.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.rigellauncher.plugin.SoundPack
import com.example.rigellauncher.plugin.ValueClamp
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Lets composables reach the feedback engine without passing it through every screen. */
val LocalRigelFeedback = staticCompositionLocalOf<FeedbackEngine?> { null }

/**
 * Short sound ticks and haptic taps for dock, folder and media buttons.
 * Uses assets/sounds/<name> when the pack sound exists. If it is missing, plays a generated placeholder tone.
 */
class FeedbackEngine(context: Context) {

    private val appContext = context.applicationContext
    private val random = Random.Default

    private var soundPool: SoundPool? = null
    private val sounds = HashMap<String, Int>()
    private var profiles: Map<String, String> = SoundPack.DEFAULT_PROFILES

    private var volume = 0.65f
    private var basePitch = 1f
    private var pitchJitter = 0.03f
    private var hapticMs = 7
    private var hapticsEnabled = true

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    /** Applies a sound pack. Old sounds are dropped and the needed ones are loaded again. */
    fun applySoundPack(pack: SoundPack, haptics: Boolean) {
        basePitch = ValueClamp.pitch(pack.basePitch)
        pitchJitter = pack.pitchJitter.coerceIn(0f, 0.2f)
        hapticMs = ValueClamp.hapticMs(pack.hapticMs)
        hapticsEnabled = haptics
        profiles = pack.profiles
        loadSounds()
    }

    fun setVolume(value: Float) {
        volume = ValueClamp.volume(value)
    }

    fun setHaptics(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    fun dockTap() {
        play("dock_tap")
        haptic()
    }

    fun folderOpen() {
        play("folder_open")
        haptic()
    }

    fun mediaButton() {
        play("media_button")
        haptic()
    }

    fun haptic() {
        if (!hapticsEnabled || hapticMs <= 0) return
        val vib = vibrator ?: return
        runCatching {
            vib.vibrate(VibrationEffect.createOneShot(hapticMs.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun release() {
        runCatching { soundPool?.release() }
        soundPool = null
        sounds.clear()
    }

    private fun play(profile: String) {
        val id = sounds[profile] ?: return
        val pool = soundPool ?: return
        val vol = volume
        if (vol <= 0.001f) return
        val rate = (basePitch * (1f + pitchJitter * (random.nextFloat() * 2f - 1f))).coerceIn(0.5f, 2f)
        runCatching { pool.play(id, vol, vol, 1, 0, rate) }
    }

    private fun loadSounds() {
        runCatching { soundPool?.release() }
        sounds.clear()
        val pool = runCatching {
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .build()
        }.getOrNull() ?: return
        soundPool = pool

        val assetSounds = runCatching { appContext.assets.list("sounds")?.toSet().orEmpty() }.getOrDefault(emptySet())
        val dir = File(appContext.filesDir, "feedback").apply { runCatching { mkdirs() } }

        profiles.forEach { (profile, fileName) ->
            val id = runCatching {
                val file = if (fileName in assetSounds) {
                    // Copy the packed sound once, then load it from a plain file path.
                    val packed = File(dir, fileName)
                    if (!packed.exists() || packed.length() == 0L) {
                        appContext.assets.open("sounds/$fileName").use { input ->
                            packed.outputStream().use { out -> input.copyTo(out) }
                        }
                    }
                    packed
                } else {
                    // Placeholder sound: a short generated tone stored once as a small WAV file.
                    val wav = File(dir, "gen_$profile.wav")
                    if (!wav.exists() || wav.length() == 0L) {
                        val tone = toneFor(profile)
                        synthWav(wav, tone.first, tone.second)
                    }
                    wav
                }
                pool.load(file.absolutePath, 1)
            }.getOrDefault(0)
            if (id != 0) sounds[profile] = id
        }
    }

    private fun toneFor(profile: String): Pair<Double, Int> = when (profile) {
        "dock_tap" -> 150.0 to 120
        "folder_open" -> 230.0 to 100
        "media_button" -> 620.0 to 70
        else -> 300.0 to 80
    }

    /** Writes a small mono 16-bit WAV with a fast decay. */
    private fun synthWav(file: File, frequency: Double, durationMs: Int) {
        val sampleRate = 44100
        val samples = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val pcm = ByteArray(samples * 2)
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-5.0 * i.toDouble() / samples)
            val wave = sin(2.0 * PI * frequency * t) * 0.6 + sin(2.0 * PI * frequency * 2.0 * t) * 0.15
            val value = (wave * env * 0.8 * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (value and 0xFF).toByte()
            pcm[i * 2 + 1] = ((value shr 8) and 0xFF).toByte()
        }

        val out = ByteArrayOutputStream()
        fun ascii(text: String) = out.write(text.toByteArray(Charsets.US_ASCII))
        fun le32(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
            out.write((value shr 16) and 0xFF)
            out.write((value shr 24) and 0xFF)
        }
        fun le16(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
        }

        ascii("RIFF")
        le32(36 + pcm.size)
        ascii("WAVE")
        ascii("fmt ")
        le32(16)
        le16(1)
        le16(1)
        le32(sampleRate)
        le32(sampleRate * 2)
        le16(2)
        le16(16)
        ascii("data")
        le32(pcm.size)
        out.write(pcm)
        file.writeBytes(out.toByteArray())
    }
}
