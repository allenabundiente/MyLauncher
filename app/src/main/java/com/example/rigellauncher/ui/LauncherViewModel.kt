package com.example.rigellauncher.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.rigellauncher.data.ArtStorage
import com.example.rigellauncher.feedback.FeedbackEngine
import com.example.rigellauncher.plugin.CardOverride
import com.example.rigellauncher.plugin.DockPin
import com.example.rigellauncher.plugin.FolderSpec
import com.example.rigellauncher.plugin.IconShapes
import com.example.rigellauncher.plugin.ImportResult
import com.example.rigellauncher.plugin.LauncherPackLoader
import com.example.rigellauncher.plugin.LoadedPacks
import com.example.rigellauncher.plugin.PackFileStatus
import com.example.rigellauncher.plugin.PackFiles
import com.example.rigellauncher.plugin.RigelDesign
import com.example.rigellauncher.plugin.RigelGeometry
import com.example.rigellauncher.plugin.RigelPalette
import com.example.rigellauncher.plugin.RigelPalettes
import com.example.rigellauncher.plugin.ValueClamp
import com.example.rigellauncher.plugin.WallpaperStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

/** State from packs, design choices, folders, art, wallpaper and sound settings. */
@Immutable
data class LauncherUiState(
    val palette: RigelPalette = RigelPalette(),
    val geometry: RigelGeometry = RigelGeometry(),
    val cardOverrides: Map<String, CardOverride> = emptyMap(),
    val design: RigelDesign = RigelDesign(),
    val folders: List<FolderSpec> = emptyList(),
    val dockPins: List<DockPin> = DockPin.DEFAULT_PINS,
    val artPath: String? = null,
    val artVersion: Int = 0,
    val wallpaperPath: String? = null,
    val wallpaperVersion: Int = 0,
    val soundVolume: Float = 0.65f,
    val hapticsEnabled: Boolean = true,
    val packSource: String = "BUILT-IN PACK",
    val packFiles: List<PackFileStatus> = emptyList(),
    val message: String? = null,
)

/**
 * Loads packs, design choices and art, imports packs and backups,
 * saves folders, and keeps the feedback engine in sync.
 */
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = appContext.getSharedPreferences("rigel_prefs", Context.MODE_PRIVATE)
    private val loader = LauncherPackLoader(appContext)

    val feedback = FeedbackEngine(appContext)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var packs: LoadedPacks = LoadedPacks()

    init {
        val loaded = loader.load()
        packs = loaded
        val savedVolume = prefs.getFloat(KEY_VOLUME, Float.NaN)
        val volume = if (savedVolume.isNaN()) loaded.sound.globalVolume else ValueClamp.volume(savedVolume)
        val haptics = prefs.getBoolean(KEY_HAPTICS, true)
        val artPath = prefs.getString(KEY_ART, null)?.takeIf { File(it).isFile }
        val wallpaperPath = prefs.getString(KEY_WALLPAPER, null)?.takeIf { File(it).isFile }
        val design = readDesign(loaded)

        feedback.applySoundPack(loaded.sound, haptics)
        feedback.setVolume(volume)
        _uiState.value = LauncherUiState(
            palette = RigelPalettes.paletteFor(design.preset, loaded.palette),
            geometry = readGeometry(loaded),
            cardOverrides = if (design.preset == RigelPalettes.PACK) loaded.cardOverrides else emptyMap(),
            design = design,
            folders = loaded.folders,
            dockPins = loaded.dockPins,
            artPath = artPath,
            wallpaperPath = wallpaperPath,
            soundVolume = volume,
            hapticsEnabled = haptics,
            packSource = if (loaded.imported) "IMPORTED PACK" else "BUILT-IN PACK",
            packFiles = loader.packStatus(),
        )
    }

    // ---- art and wallpaper ----

    /** Copies the picked image into app storage and shows it on the HOME card. */
    fun onArtPicked(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { ArtStorage.save(appContext, uri) }
            if (path != null) {
                prefs.edit().putString(KEY_ART, path).apply()
                _uiState.update {
                    it.copy(
                        artPath = path,
                        artVersion = it.artVersion + 1,
                        message = "ART SAVED",
                    )
                }
            } else {
                _uiState.update { it.copy(message = "IMAGE NOT SAVED: PICK AN IMAGE UNDER 8 MB") }
            }
        }
    }

    fun onRemoveArt() {
        ArtStorage.delete(appContext, _uiState.value.artPath)
        prefs.edit().remove(KEY_ART).apply()
        _uiState.update {
            it.copy(artPath = null, artVersion = it.artVersion + 1, message = "ART REMOVED")
        }
    }

    /** Copies the picked image into app storage and uses it as the custom wallpaper. */
    fun onWallpaperPicked(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                ArtStorage.save(appContext, uri, fileName = "wallpaper_image", maxBytes = 12 * 1024 * 1024)
            }
            if (path == null) {
                _uiState.update { it.copy(message = "IMAGE NOT SAVED: PICK AN IMAGE UNDER 12 MB") }
                return@launch
            }
            ArtStorage.delete(appContext, _uiState.value.wallpaperPath)
            prefs.edit()
                .putString(KEY_WALLPAPER, path)
                .putString(KEY_WALL_STYLE, WallpaperStyles.CUSTOM)
                .apply()
            val design = _uiState.value.design.copy(wallpaperStyle = WallpaperStyles.CUSTOM)
            _uiState.update { it.copy(wallpaperPath = path, wallpaperVersion = it.wallpaperVersion + 1) }
            publish(packs, design, message = "WALLPAPER SET")
        }
    }

    // ---- design setters ----

    fun setPreset(id: String) {
        val clean = RigelPalettes.cleanPreset(id)
        prefs.edit().putString(KEY_PRESET, clean).apply()
        publish(packs, _uiState.value.design.copy(preset = clean), message = "PALETTE: ${clean.uppercase()}")
    }

    fun setWallpaperStyle(style: String) {
        val clean = WallpaperStyles.clean(style)
        prefs.edit().putString(KEY_WALL_STYLE, clean).apply()
        publish(packs, _uiState.value.design.copy(wallpaperStyle = clean), message = "WALLPAPER: ${clean.uppercase()}")
    }

    fun setWallpaperStrength(value: Float) {
        val clean = ValueClamp.wallpaperStrength(value)
        prefs.edit().putFloat(KEY_WALL_STRENGTH, clean).apply()
        publish(packs, _uiState.value.design.copy(wallpaperStrength = clean))
    }

    fun setIconShape(shape: String) {
        val clean = IconShapes.clean(shape)
        prefs.edit().putString(KEY_ICON_SHAPE, clean).apply()
        publish(packs, _uiState.value.design.copy(iconShape = clean), message = "ICON SHAPE: ${clean.uppercase()}")
    }

    fun setCardRadius(value: Float) {
        val clean = ValueClamp.cardRadius(value)
        prefs.edit().putFloat(KEY_GEO_RADIUS, clean).apply()
        _uiState.update { it.copy(geometry = it.geometry.copy(cardRadiusDp = clean)) }
    }

    fun setGridGap(value: Float) {
        val clean = ValueClamp.gridGap(value)
        prefs.edit().putFloat(KEY_GEO_GAP, clean).apply()
        _uiState.update { it.copy(geometry = it.geometry.copy(gridGapDp = clean)) }
    }

    fun setGlassOpacity(value: Float) {
        val clean = ValueClamp.glassOpacity(value)
        prefs.edit().putFloat(KEY_GEO_GLASS, clean).apply()
        _uiState.update { it.copy(geometry = it.geometry.copy(glassOpacity = clean)) }
    }

    fun setBorderWidth(value: Float) {
        val clean = ValueClamp.borderWidth(value)
        prefs.edit().putFloat(KEY_GEO_BORDER, clean).apply()
        _uiState.update { it.copy(geometry = it.geometry.copy(borderWidthDp = clean)) }
    }

    fun setShadowScale(value: Float) {
        val clean = ValueClamp.shadowScale(value)
        prefs.edit().putFloat(KEY_GEO_SHADOW, clean).apply()
        _uiState.update { it.copy(geometry = it.geometry.copy(shadowScale = clean)) }
    }

    /** Sets the tablet dock mode. Mirrors geometry.dockMode from the theme pack until changed here. */
    fun setDockMode(mode: String) {
        val clean = when (mode) {
            RigelGeometry.DOCK_BOTTOM_SPLIT -> RigelGeometry.DOCK_BOTTOM_SPLIT
            else -> RigelGeometry.DOCK_RAIL_LEFT
        }
        prefs.edit().putString(KEY_GEO_DOCK, clean).apply()
        _uiState.update {
            it.copy(
                geometry = it.geometry.copy(dockMode = clean),
                message = if (clean == RigelGeometry.DOCK_BOTTOM_SPLIT) {
                    "TABLET DOCK: BOTTOM SPLIT"
                } else {
                    "TABLET DOCK: LEFT RAIL"
                },
            )
        }
    }

    // ---- sound ----

    fun setVolume(value: Float) {
        val clamped = ValueClamp.volume(value)
        prefs.edit().putFloat(KEY_VOLUME, clamped).apply()
        feedback.setVolume(clamped)
        _uiState.update { it.copy(soundVolume = clamped) }
    }

    fun setHaptics(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        feedback.setHaptics(enabled)
        _uiState.update { it.copy(hapticsEnabled = enabled) }
    }

    // ---- packs and folders ----

    /** Imports a JSON pack or a zip of packs, then reloads theme, layout and sound. */
    fun importPack(uri: Uri) {
        viewModelScope.launch {
            val result: ImportResult = withContext(Dispatchers.IO) { loader.importPack(uri) }
            if (!result.ok) {
                _uiState.update { it.copy(message = result.message) }
                return@launch
            }
            // A new theme pack should set the look it carries, so drop manual design overrides.
            if (PackFiles.THEME in result.files) clearDesignOverrides()
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            feedback.applySoundPack(loaded.sound, _uiState.value.hapticsEnabled)
            publish(loaded, readDesign(loaded), message = result.message, status = status)
        }
    }

    fun removePack(name: String) {
        if (name !in PackFiles.ALL) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { loader.removeImported(name) }
            if (name == PackFiles.THEME) clearDesignOverrides()
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            feedback.applySoundPack(loaded.sound, _uiState.value.hapticsEnabled)
            publish(loaded, readDesign(loaded), message = "PACK REMOVED: $name", status = status)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { loader.resetAll() }
            ArtStorage.delete(appContext, prefs.getString(KEY_WALLPAPER, null))
            prefs.edit()
                .remove(KEY_PRESET)
                .remove(KEY_WALL_STYLE)
                .remove(KEY_WALL_STRENGTH)
                .remove(KEY_ICON_SHAPE)
                .remove(KEY_GEO_RADIUS)
                .remove(KEY_GEO_GAP)
                .remove(KEY_GEO_GLASS)
                .remove(KEY_GEO_BORDER)
                .remove(KEY_GEO_SHADOW)
                .remove(KEY_GEO_DOCK)
                .remove(KEY_WALLPAPER)
                .remove(KEY_VOLUME)
                .remove(KEY_HAPTICS)
                .apply()
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            feedback.applySoundPack(loaded.sound, true)
            feedback.setVolume(loaded.sound.globalVolume)
            _uiState.update {
                it.copy(
                    wallpaperPath = null,
                    wallpaperVersion = it.wallpaperVersion + 1,
                    soundVolume = loaded.sound.globalVolume,
                    hapticsEnabled = true,
                )
            }
            publish(loaded, readDesign(loaded), message = "RESET TO DEFAULTS", status = status)
        }
    }

    /** Saves edited HOME folders as a user layout file. */
    fun saveFolders(folders: List<FolderSpec>) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { loader.saveUserFolders(folders) }
            if (!ok) {
                _uiState.update { it.copy(message = "FOLDERS NOT SAVED: ADD AT LEAST ONE APP PER FOLDER") }
                return@launch
            }
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            publish(loaded, _uiState.value.design, message = "FOLDERS SAVED", status = status)
        }
    }

    // ---- backup ----

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val state = _uiState.value
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val root = JSONObject()
                    root.put("volume", state.soundVolume.toDouble())
                    root.put("haptics", state.hapticsEnabled)
                    val design = state.design
                    root.put(
                        "design",
                        JSONObject()
                            .put("preset", design.preset)
                            .put("wallpaperStyle", design.wallpaperStyle)
                            .put("wallpaperStrength", design.wallpaperStrength.toDouble())
                            .put("iconShape", design.iconShape),
                    )
                    val geometry = state.geometry
                    root.put(
                        "geometry",
                        JSONObject()
                            .put("cardRadiusDp", geometry.cardRadiusDp.toDouble())
                            .put("gridGapDp", geometry.gridGapDp.toDouble())
                            .put("glassOpacity", geometry.glassOpacity.toDouble())
                            .put("borderWidthDp", geometry.borderWidthDp.toDouble())
                            .put("shadowScale", geometry.shadowScale.toDouble())
                            .put("dockMode", geometry.dockMode),
                    )
                    val text = loader.exportBackup(root)
                    val out = appContext.contentResolver.openOutputStream(uri) ?: return@runCatching false
                    out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    true
                }.getOrDefault(false)
            }
            _uiState.update { it.copy(message = if (ok) "BACKUP SAVED" else "BACKUP NOT SAVED") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    val input = appContext.contentResolver.openInputStream(uri) ?: return@runCatching null
                    input.use { stream ->
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8 * 1024)
                        var total = 0
                        while (true) {
                            val read = stream.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_BACKUP_INPUT_BYTES) return@use null
                            out.write(buffer, 0, read)
                        }
                        out.toByteArray()
                    }
                }.getOrNull()
            }
            if (bytes == null) {
                _uiState.update { it.copy(message = "BACKUP NOT READ: FILE CANNOT BE OPENED OR IS OVER 512 KB") }
                return@launch
            }
            val result = withContext(Dispatchers.IO) { loader.importBackup(bytes) }
            if (!result.ok) {
                _uiState.update { it.copy(message = result.message) }
                return@launch
            }
            applyBackupSettings(result.settings ?: JSONObject())
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            feedback.applySoundPack(loaded.sound, _uiState.value.hapticsEnabled)
            publish(loaded, readDesign(loaded), message = result.message, status = status)
        }
    }

    // ---- internals ----

    private fun applyBackupSettings(settings: JSONObject) {
        val prefsEdit = prefs.edit()
        val current = _uiState.value

        val volume = if (settings.has("volume")) {
            val raw = settings.optDouble("volume", Double.NaN)
            if (raw.isFinite()) ValueClamp.volume(raw.toFloat()) else current.soundVolume
        } else current.soundVolume
        prefsEdit.putFloat(KEY_VOLUME, volume)
        feedback.setVolume(volume)

        val haptics = if (settings.has("haptics")) settings.optBoolean("haptics", current.hapticsEnabled) else current.hapticsEnabled
        prefsEdit.putBoolean(KEY_HAPTICS, haptics)
        feedback.setHaptics(haptics)

        val designObj = settings.optJSONObject("design")
        val design = current.design.copy(
            preset = designObj?.optString("preset")?.let { RigelPalettes.cleanPreset(it) } ?: current.design.preset,
            wallpaperStyle = designObj?.optString("wallpaperStyle")?.let { WallpaperStyles.clean(it) } ?: current.design.wallpaperStyle,
            wallpaperStrength = designObj?.optDouble("wallpaperStrength", Double.NaN)?.takeIf { it.isFinite() }
                ?.let { ValueClamp.wallpaperStrength(it.toFloat()) } ?: current.design.wallpaperStrength,
            iconShape = designObj?.optString("iconShape")?.let { IconShapes.clean(it) } ?: current.design.iconShape,
        )
        prefsEdit.putString(KEY_PRESET, design.preset)
        prefsEdit.putString(KEY_WALL_STYLE, design.wallpaperStyle)
        prefsEdit.putFloat(KEY_WALL_STRENGTH, design.wallpaperStrength)
        prefsEdit.putString(KEY_ICON_SHAPE, design.iconShape)

        val geoObj = settings.optJSONObject("geometry")
        if (geoObj != null) {
            val geo = current.geometry
            fun read(key: String, fallback: Float, clamp: (Float) -> Float): Float {
                val raw = geoObj.optDouble(key, Double.NaN)
                return if (raw.isFinite()) clamp(raw.toFloat()) else fallback
            }
            prefsEdit.putFloat(KEY_GEO_RADIUS, read("cardRadiusDp", geo.cardRadiusDp, ValueClamp::cardRadius))
            prefsEdit.putFloat(KEY_GEO_GAP, read("gridGapDp", geo.gridGapDp, ValueClamp::gridGap))
            prefsEdit.putFloat(KEY_GEO_GLASS, read("glassOpacity", geo.glassOpacity, ValueClamp::glassOpacity))
            prefsEdit.putFloat(KEY_GEO_BORDER, read("borderWidthDp", geo.borderWidthDp, ValueClamp::borderWidth))
            prefsEdit.putFloat(KEY_GEO_SHADOW, read("shadowScale", geo.shadowScale, ValueClamp::shadowScale))
            val dockMode = geoObj.optString("dockMode", "")
            if (dockMode == RigelGeometry.DOCK_BOTTOM_SPLIT || dockMode == RigelGeometry.DOCK_RAIL_LEFT) {
                prefsEdit.putString(KEY_GEO_DOCK, dockMode)
            }
        }
        prefsEdit.apply()

        _uiState.update {
            it.copy(soundVolume = volume, hapticsEnabled = haptics, design = design)
        }
    }

    private fun readDesign(loaded: LoadedPacks): RigelDesign {
        val defaults = loaded.defaultDesign
        return RigelDesign(
            preset = RigelPalettes.cleanPreset(prefs.getString(KEY_PRESET, null) ?: defaults.preset),
            wallpaperStyle = WallpaperStyles.clean(prefs.getString(KEY_WALL_STYLE, null) ?: defaults.wallpaperStyle),
            wallpaperStrength = prefFloat(KEY_WALL_STRENGTH, defaults.wallpaperStrength)
                .let { if (it.isFinite()) ValueClamp.wallpaperStrength(it) else defaults.wallpaperStrength },
            iconShape = IconShapes.clean(prefs.getString(KEY_ICON_SHAPE, null) ?: defaults.iconShape),
        )
    }

    private fun readGeometry(loaded: LoadedPacks): RigelGeometry {
        val base = loaded.geometry
        val savedDock = prefs.getString(KEY_GEO_DOCK, null)
        val dockMode = when (savedDock) {
            RigelGeometry.DOCK_BOTTOM_SPLIT, RigelGeometry.DOCK_RAIL_LEFT -> savedDock
            else -> base.dockMode
        }
        return base.copy(
            cardRadiusDp = ValueClamp.cardRadius(prefFloat(KEY_GEO_RADIUS, base.cardRadiusDp)),
            gridGapDp = ValueClamp.gridGap(prefFloat(KEY_GEO_GAP, base.gridGapDp)),
            glassOpacity = ValueClamp.glassOpacity(prefFloat(KEY_GEO_GLASS, base.glassOpacity)),
            borderWidthDp = ValueClamp.borderWidth(prefFloat(KEY_GEO_BORDER, base.borderWidthDp)),
            shadowScale = ValueClamp.shadowScale(prefFloat(KEY_GEO_SHADOW, base.shadowScale)),
            dockMode = dockMode,
        )
    }

    private fun prefFloat(key: String, default: Float): Float {
        if (!prefs.contains(key)) return default
        val value = prefs.getFloat(key, default)
        return if (value.isFinite()) value else default
    }

    private fun clearDesignOverrides() {
        prefs.edit()
            .remove(KEY_PRESET)
            .remove(KEY_WALL_STYLE)
            .remove(KEY_WALL_STRENGTH)
            .remove(KEY_ICON_SHAPE)
            .remove(KEY_GEO_RADIUS)
            .remove(KEY_GEO_GAP)
            .remove(KEY_GEO_GLASS)
            .remove(KEY_GEO_BORDER)
            .remove(KEY_GEO_SHADOW)
            .remove(KEY_GEO_DOCK)
            .apply()
    }

    private fun publish(
        loaded: LoadedPacks,
        design: RigelDesign,
        message: String? = _uiState.value.message,
        status: List<PackFileStatus> = _uiState.value.packFiles,
    ) {
        _uiState.update {
            it.copy(
                palette = RigelPalettes.paletteFor(design.preset, loaded.palette),
                geometry = readGeometry(loaded),
                cardOverrides = if (design.preset == RigelPalettes.PACK) loaded.cardOverrides else emptyMap(),
                design = design,
                folders = loaded.folders,
                dockPins = loaded.dockPins,
                packSource = if (loaded.imported) "IMPORTED PACK" else "BUILT-IN PACK",
                packFiles = status,
                message = message,
            )
        }
    }

    override fun onCleared() {
        feedback.release()
        super.onCleared()
    }

    private companion object {
        const val KEY_VOLUME = "sound_volume"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_ART = "art_path"
        const val KEY_WALLPAPER = "wallpaper_path"
        const val KEY_PRESET = "design_preset"
        const val KEY_WALL_STYLE = "design_wallpaper_style"
        const val KEY_WALL_STRENGTH = "design_wallpaper_strength"
        const val KEY_ICON_SHAPE = "design_icon_shape"
        const val KEY_GEO_RADIUS = "geo_card_radius"
        const val KEY_GEO_GAP = "geo_grid_gap"
        const val KEY_GEO_GLASS = "geo_glass_opacity"
        const val KEY_GEO_BORDER = "geo_border_width"
        const val KEY_GEO_SHADOW = "geo_shadow_scale"
        const val KEY_GEO_DOCK = "geo_dock_mode"
        const val MAX_BACKUP_INPUT_BYTES = 512 * 1024
    }
}
