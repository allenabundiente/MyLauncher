package com.example.lynlauncher.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.lynlauncher.plugin.SoundPack
import com.example.lynlauncher.plugin.SoundStyles
import com.example.lynlauncher.plugin.ValueClamp
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Lets composables reach the feedback engine without passing it through every screen. */
val LocalLynFeedback = staticCompositionLocalOf<FeedbackEngine?> { null }

/**
 * Short sound ticks and haptic taps for dock, folder and media buttons.
 * Uses assets/sounds/<name> when the pack sound exists. If it is missing, plays a generated placeholder tone.
 */
class FeedbackEngine(context: Context) {

    private val appContext = context.applicationContext
    private val random = Random.Default

    private var soundPool: SoundPool? = null
    private val sounds = HashMap<String, Int>()
    private val previews = HashMap<String, Int>()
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

    fun toggle() {
        play("toggle")
        haptic()
    }

    fun back() {
        play("back")
        haptic()
    }

    /** Short tech beep and haptic tick when the radial menu selection changes. */
    fun radialTick() {
        play("radial_tick")
        haptic()
    }

    /** Rising beep when the radial menu opens. */
    fun radialOpen() {
        play("radial_open")
    }

    /** Beep when the radial menu switches rings. */
    fun radialSwitch() {
        play("radial_switch")
    }

    /** Falling beep when the radial menu closes. */
    fun radialClose() {
        play("radial_close")
    }

    /** Plays one style sound once for the CONFIG preview buttons. The active style stays the same. */
    fun preview(fileName: String) {
        val id = previews[fileName] ?: return
        val pool = soundPool ?: return
        val vol = volume
        if (vol <= 0.001f) return
        runCatching { pool.play(id, vol, vol, 1, 0, basePitch.coerceIn(0.5f, 2f)) }
    }

    /** Plays one loaded pack profile once, for the PACK preview button. */
    fun previewProfile(profile: String) {
        val id = sounds[profile] ?: return
        val pool = soundPool ?: return
        val vol = volume
        if (vol <= 0.001f) return
        runCatching { pool.play(id, vol, vol, 1, 0, basePitch.coerceIn(0.5f, 2f)) }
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
        previews.clear()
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
        previews.clear()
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

        // Copy a packed asset sound once, then load it from a plain file path.
        fun loadPacked(fileName: String): Int = runCatching {
            val packed = File(dir, fileName)
            if (!packed.exists() || packed.length() == 0L) {
                appContext.assets.open("sounds/$fileName").use { input ->
                    packed.outputStream().use { out -> input.copyTo(out) }
                }
            }
            pool.load(packed.absolutePath, 1)
        }.getOrDefault(0)

        // Sound file imported with a pack zip. Stored in filesDir/pack_sounds.
        val packSounds = File(appContext.filesDir, "pack_sounds")
        fun loadImported(fileName: String): Int = runCatching {
            if (fileName.length > 64 || fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) {
                return@runCatching 0
            }
            val file = File(packSounds, fileName)
            if (file.parentFile?.canonicalFile != packSounds.canonicalFile) return@runCatching 0
            if (!file.isFile || file.length() == 0L) return@runCatching 0
            pool.load(file.absolutePath, 1)
        }.getOrDefault(0)

        profiles.forEach { (profile, fileName) ->
            val imported = loadImported(fileName)
            val id = when {
                imported != 0 -> imported
                else -> if (fileName in assetSounds) {
                    loadPacked(fileName)
                } else {
                    runCatching {
                        // Placeholder sound: a short generated beep stored once as a small WAV file.
                        // The file name includes the style file, so each style keeps its own tone.
                        val safe = fileName.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                            .ifEmpty { profile }
                        val wav = File(dir, "gen3_$safe.wav")
                        if (!wav.exists() || wav.length() == 0L) {
                            val tone = toneFor(profile, fileName)
                            synthWav(wav, tone.first, tone.second)
                        }
                        pool.load(wav.absolutePath, 1)
                    }.getOrDefault(0)
                }
            }
            if (id != 0) sounds[profile] = id
        }

        // Preload every style file so the preview buttons play at once.
        SoundStyles.FILES.forEach { fileName ->
            if (fileName !in assetSounds) return@forEach
            val id = loadPacked(fileName)
            if (id != 0) previews[fileName] = id
        }
        // Built-in styles without an asset file (the new TECH and NEON presets) get a generated
        // preview beep, so their PREVIEW buttons play a sound too.
        SoundStyles.ALL.forEach { style ->
            val fileName = style.preview
            if (fileName in assetSounds) return@forEach
            val id = runCatching {
                val safe = fileName.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                    .ifEmpty { "preview" }
                val wav = File(dir, "gen3_$safe.wav")
                if (!wav.exists() || wav.length() == 0L) {
                    val tone = toneFor("media_button", fileName)
                    synthWav(wav, tone.first, tone.second)
                }
                pool.load(wav.absolutePath, 1)
            }.getOrDefault(0)
            if (id != 0) previews[fileName] = id
        }
    }

    private fun toneFor(profile: String, fileName: String): Pair<Double, Int> {
        val prefix = fileName.substringBefore('_').lowercase()
        if (profile.startsWith("radial")) {
            return when (prefix) {
                "soft" -> when (profile) {
                    "radial_open" -> 660.0 to 75
                    "radial_switch" -> 580.0 to 55
                    "radial_close" -> 420.0 to 70
                    else -> 520.0 to 45
                }
                "thock" -> when (profile) {
                    "radial_open" -> 260.0 to 110
                    "radial_switch" -> 230.0 to 85
                    "radial_close" -> 180.0 to 100
                    else -> 210.0 to 70
                }
                "clack" -> when (profile) {
                    "radial_open" -> 900.0 to 45
                    "radial_switch" -> 800.0 to 35
                    "radial_close" -> 620.0 to 45
                    else -> 760.0 to 30
                }
                "tech" -> when (profile) {
                    "radial_open" -> 1320.0 to 90
                    "radial_switch" -> 1180.0 to 60
                    "radial_close" -> 760.0 to 80
                    else -> 1040.0 to 50
                }
                "neon" -> when (profile) {
                    "radial_open" -> 1760.0 to 80
                    "radial_switch" -> 1568.0 to 55
                    "radial_close" -> 990.0 to 75
                    else -> 1480.0 to 45
                }
                else -> when (profile) {
                    "radial_open" -> 1175.0 to 80
                    "radial_switch" -> 988.0 to 60
                    "radial_close" -> 659.0 to 75
                    else -> 880.0 to 45
                }
            }
        }
        return when (prefix) {
            "tech" -> when (profile) {
                "dock_tap" -> 740.0 to 70
                "folder_open" -> 1040.0 to 110
                "media_button" -> 1280.0 to 80
                "toggle" -> 880.0 to 60
                "back" -> 560.0 to 80
                else -> 960.0 to 70
            }
            "neon" -> when (profile) {
                "dock_tap" -> 990.0 to 65
                "folder_open" -> 1320.0 to 100
                "media_button" -> 1560.0 to 80
                "toggle" -> 1120.0 to 60
                "back" -> 690.0 to 80
                else -> 1180.0 to 70
            }
            else -> when (profile) {
                "dock_tap" -> 175.0 to 110
                "folder_open" -> 250.0 to 170
                "media_button" -> 390.0 to 130
                "toggle" -> 290.0 to 90
                "back" -> 250.0 to 125
                else -> 280.0 to 100
            }
        }
    }

    /** Writes a small mono 16-bit WAV with a soft attack and a short decay. */
    private fun synthWav(file: File, frequency: Double, durationMs: Int) {
        val sampleRate = 44100
        val samples = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val attack = (sampleRate * 7 / 1000).coerceAtLeast(1)
        val release = (sampleRate * 16 / 1000).coerceAtLeast(1)
        val pcm = ByteArray(samples * 2)
        var phase = 0.0
        for (i in 0 until samples) {
            val progress = i.toDouble() / samples
            val f = frequency * (1.0 - 0.12 * progress)
            phase += 2.0 * PI * f / sampleRate
            // The cosine attack and short release remove the sharp click of a hard onset.
            var env = 0.5 - 0.5 * cos(PI * (i.toDouble() / attack).coerceAtMost(1.0))
            env *= exp(-4.0 * progress)
            val left = samples - 1 - i
            if (left < release) env *= 0.5 - 0.5 * cos(PI * left.toDouble() / release)
            val wave = sin(phase) + 0.09 * sin(2.0 * phase) + 0.03 * sin(3.0 * phase)
            val value = (wave * env * 0.72 * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767)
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
