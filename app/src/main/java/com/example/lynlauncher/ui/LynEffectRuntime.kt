package com.example.lynlauncher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.lynlauncher.plugin.EffectPresets
import com.example.lynlauncher.plugin.LynEffects
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Resolves the active effect dial step.
 * Battery saver lowers the dial to FROSTED. Device heat lowers it to SOLID. The saved choice
 * comes back when the limit clears. The system state is read on listeners, on resume and every
 * 15 seconds, so a missed thermal callback cannot lock the launcher in a low step.
 * [forceOverride] skips the battery saver and heat limits and runs [chosen] anyway.
 * [superPerformance] wins over every preset and force flag and runs SOLID.
 * Android reduced animations turn loops, motion and sensors off.
 * Listeners and sensors run only while the launcher is visible.
 */
@Composable
fun rememberEffectRuntime(
    chosen: String,
    forceOverride: Boolean = false,
    superPerformance: Boolean = false,
): LynEffects {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var visible by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> visible = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> visible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val power = remember(context) {
        runCatching { context.getSystemService(PowerManager::class.java) }.getOrNull()
    }
    val readAutoReason: () -> String? = remember(power) {
        {
            val saver = runCatching { power?.isPowerSaveMode == true }.getOrDefault(false)
            val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { power?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE }
                    .getOrDefault(PowerManager.THERMAL_STATUS_NONE)
            } else {
                PowerManager.THERMAL_STATUS_NONE
            }
            val hot = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                thermal >= PowerManager.THERMAL_STATUS_MODERATE
            when {
                saver -> "BATTERY SAVER"
                hot -> "DEVICE HOT"
                else -> null
            }
        }
    }
    var autoReason by remember { mutableStateOf<String?>(null) }
    var reducedMotion by remember { mutableStateOf(readReducedMotion(context)) }

    DisposableEffect(visible, context) {
        if (!visible) {
            autoReason = null
            return@DisposableEffect onDispose {}
        }
        autoReason = readAutoReason()
        reducedMotion = readReducedMotion(context)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                autoReason = readAutoReason()
            }
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        val thermalListener: PowerManager.OnThermalStatusChangedListener? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && power != null) {
                PowerManager.OnThermalStatusChangedListener { autoReason = readAutoReason() }.also { listener ->
                    runCatching {
                        power.addThermalStatusListener(ContextCompat.getMainExecutor(context), listener)
                    }
                }
            } else {
                null
            }

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && power != null && thermalListener != null) {
                runCatching { power.removeThermalStatusListener(thermalListener) }
            }
        }
    }

    // Re-check on a timer while visible. Some devices do not send a thermal callback when they cool.
    LaunchedEffect(visible, readAutoReason) {
        if (!visible) return@LaunchedEffect
        while (true) {
            delay(15_000L)
            autoReason = readAutoReason()
            reducedMotion = readReducedMotion(context)
        }
    }

    val clean = EffectPresets.clean(chosen)
    val auto = autoReason
    // Battery saver caps the dial at FROSTED. Device heat caps it at SOLID.
    val cap = when (auto) {
        "DEVICE HOT" -> EffectPresets.SOLID
        "BATTERY SAVER" -> EffectPresets.FROSTED
        else -> EffectPresets.IDGAF
    }
    val effective = when {
        superPerformance -> EffectPresets.SOLID
        forceOverride -> clean
        else -> EffectPresets.lower(clean, cap)
    }
    return LynEffects(
        chosen = clean,
        effective = effective,
        forcedReason = when {
            superPerformance -> "SUPER PERFORMANCE"
            !forceOverride && auto != null && effective != clean -> auto
            else -> null
        },
        autoReason = auto,
        forceOverride = forceOverride,
        superPerformance = superPerformance,
        visible = visible,
        reducedMotion = reducedMotion,
    )
}

/** True when Android reports that animations are off (Remove animations or animator scale 0). */
private fun readReducedMotion(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) <= 0.001f
}.getOrDefault(false)

/**
 * Gyroscope tilt state for specular shine and wallpaper parallax.
 * The sensor is registered only while [enabled] is true (IDGAF, launcher visible and
 * reduced motion off). It is unregistered when the launcher pauses.
 */
@Composable
fun rememberGyroTilt(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(enabled, context) {
        if (!enabled) {
            tilt.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }
        val manager = runCatching {
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()
        val sensor = runCatching { manager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) }.getOrNull()
        if (manager == null || sensor == null) {
            tilt.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            private var lastTimestamp = 0L

            override fun onSensorChanged(event: SensorEvent) {
                val dt = if (lastTimestamp == 0L) {
                    0.016f
                } else {
                    ((event.timestamp - lastTimestamp) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastTimestamp = event.timestamp
                val current = tilt.value
                // Gyroscope values are radians per second. Integrate into a small clamped tilt.
                // Frame-rate independent decay: same feel on 60 Hz and 144 Hz screens.
                val decay = kotlin.math.exp(-dt / 0.26f)
                val nx = (current.x * decay - event.values[1] * dt * 0.95f).coerceIn(-1f, 1f)
                val ny = (current.y * decay + event.values[0] * dt * 0.95f).coerceIn(-1f, 1f)
                // Skip tiny changes so the shine does not redraw for sensor noise.
                if (kotlin.math.abs(nx - current.x) > 0.0015f || kotlin.math.abs(ny - current.y) > 0.0015f) {
                    tilt.value = Offset(nx, ny)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        runCatching { manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME) }
        onDispose {
            runCatching { manager.unregisterListener(listener) }
            tilt.value = Offset.Zero
        }
    }
    return tilt
}

/** Dominant color of album art, used for the IDGAF glow. Null when art is missing or flat. */
@Composable
fun rememberAlbumGlowColor(artwork: ImageBitmap?): Color? {
    val state = produceState<Color?>(initialValue = null, key1 = artwork) {
        value = if (artwork == null) {
            null
        } else {
            withContext(Dispatchers.Default) { extractGlowColor(artwork) }
        }
    }
    return state.value
}

/** A few distinct colors pulled from the current wallpaper for the theme editor. */
@Composable
fun rememberWallpaperSwatches(bitmap: ImageBitmap?): List<Color> {
    val state = produceState(initialValue = emptyList<Color>(), key1 = bitmap) {
        value = if (bitmap == null) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) { extractWallpaperSwatches(bitmap) }
        }
    }
    return state.value
}

/** Mean relative luminance of the wallpaper from 0 (black) to 1 (white). Null without a wallpaper. */
@Composable
fun rememberWallpaperBrightness(bitmap: ImageBitmap?): Float? {
    val state = produceState<Float?>(initialValue = null, key1 = bitmap) {
        value = if (bitmap == null) {
            null
        } else {
            withContext(Dispatchers.Default) { extractWallpaperBrightness(bitmap) }
        }
    }
    return state.value
}

private fun extractWallpaperBrightness(image: ImageBitmap): Float? = runCatching {
    val source = image.asAndroidBitmap()
    val side = 16
    val small = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    Canvas(small).drawBitmap(source, null, Rect(0, 0, side, side), Paint(Paint.FILTER_BITMAP_FLAG))
    val pixels = IntArray(side * side)
    small.getPixels(pixels, 0, side, 0, 0, side, side)
    fun linear(v: Float): Double =
        if (v <= 0.03928f) (v / 12.92).toDouble() else Math.pow(((v + 0.055) / 1.055).toDouble(), 2.4)
    var total = 0.0
    var sum = 0.0
    for (pixel in pixels) {
        val alpha = ((pixel ushr 24) and 0xFF) / 255f
        if (alpha < 0.25f) continue
        val r = ((pixel shr 16) and 0xFF) / 255f
        val g = ((pixel shr 8) and 0xFF) / 255f
        val b = (pixel and 0xFF) / 255f
        val lum = 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
        sum += lum * alpha
        total += alpha
    }
    if (total <= 0.0) null else (sum / total).toFloat()
}.getOrNull()

private fun extractWallpaperSwatches(image: ImageBitmap): List<Color> = runCatching {
    val source = image.asAndroidBitmap()
    val width = 24
    val height = 24
    val small = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(small).drawBitmap(
        source,
        null,
        Rect(0, 0, width, height),
        Paint(Paint.FILTER_BITMAP_FLAG),
    )
    val pixels = IntArray(width * height)
    small.getPixels(pixels, 0, width, 0, 0, width, height)
    data class Bucket(val weight: Float, val r: Float, val g: Float, val b: Float)
    val sums = HashMap<Int, FloatArray>()
    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 64) continue
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        val high = max(r, max(g, b))
        val low = min(r, min(g, b))
        val weight = 1f + (high - low) / 255f * 2.5f
        val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
        val sum = sums.getOrPut(key) { FloatArray(4) }
        sum[0] += weight
        sum[1] += r * weight
        sum[2] += g * weight
        sum[3] += b * weight
    }
    val sorted = sums.values.sortedByDescending { it[0] }
    val picked = ArrayList<Color>(6)
    for (sum in sorted) {
        if (picked.size >= 6) break
        var r = sum[1] / sum[0] / 255f
        var g = sum[2] / sum[0] / 255f
        var b = sum[3] / sum[0] / 255f
        val high = max(r, max(g, b))
        val low = min(r, min(g, b))
        // Lift dark wallpaper colors so swatches stay visible in the editor.
        if (high < 0.32f) {
            val lift = (0.36f + high * 0.6f) / high.coerceAtLeast(0.001f)
            r = (r * lift).coerceIn(0f, 1f)
            g = (g * lift).coerceIn(0f, 1f)
            b = (b * lift).coerceIn(0f, 1f)
        }
        val mean = (r + g + b) / 3f
        r = (mean + (r - mean) * 1.35f).coerceIn(0f, 1f)
        g = (mean + (g - mean) * 1.35f).coerceIn(0f, 1f)
        b = (mean + (b - mean) * 1.35f).coerceIn(0f, 1f)
        val color = Color(r, g, b)
        if (picked.none { colorDistance(it, color) < 0.14f }) picked.add(color)
    }
    picked
}.getOrDefault(emptyList())

private fun colorDistance(a: Color, b: Color): Float {
    val dr = a.red - b.red
    val dg = a.green - b.green
    val db = a.blue - b.blue
    return kotlin.math.sqrt(dr * dr + dg * dg + db * db)
}

private fun extractGlowColor(image: ImageBitmap): Color? = runCatching {
    val source = image.asAndroidBitmap()
    val width = 16
    val height = 16
    val small = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(small).drawBitmap(
        source,
        null,
        Rect(0, 0, width, height),
        Paint(Paint.FILTER_BITMAP_FLAG),
    )
    val pixels = IntArray(width * height)
    small.getPixels(pixels, 0, width, 0, 0, width, height)
    var r = 0.0
    var g = 0.0
    var b = 0.0
    var total = 0.0
    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 32) continue
        val pr = (pixel shr 16) and 0xFF
        val pg = (pixel shr 8) and 0xFF
        val pb = pixel and 0xFF
        val high = max(pr, max(pg, pb))
        val low = min(pr, min(pg, pb))
        // Weight saturated and mid-bright colors more than near-black or white.
        val weight = (1f + (high - low) / 255f * 2f) * (0.35f + high / 255f)
        r += pr * weight
        g += pg * weight
        b += pb * weight
        total += weight
    }
    if (total <= 0.0) return@runCatching null
    var avgR = (r / total / 255.0).toFloat()
    var avgG = (g / total / 255.0).toFloat()
    var avgB = (b / total / 255.0).toFloat()
    val high = max(avgR, max(avgG, avgB))
    val low = min(avgR, min(avgG, avgB))
    if (high < 0.05f) return@runCatching null
    val saturation = (high - low) / high.coerceAtLeast(0.001f)
    if (saturation < 0.06f) return@runCatching null
    // Lift saturation and brightness so the glow reads on a dark wallpaper.
    val mean = (avgR + avgG + avgB) / 3f
    val boost = 1.35f
    avgR = (mean + (avgR - mean) * boost).coerceIn(0f, 1f)
    avgG = (mean + (avgG - mean) * boost).coerceIn(0f, 1f)
    avgB = (mean + (avgB - mean) * boost).coerceIn(0f, 1f)
    Color(red = avgR, green = avgG, blue = avgB)
}.getOrNull()
