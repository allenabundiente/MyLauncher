package com.example.lynlauncher.plugin

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import com.example.lynlauncher.data.WebApps
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Loads the JSON packs (theme, layout, sound), imports new ones, and keeps backups.
 * Rules: no code runs from packs, every value is clamped, bad input falls back to defaults.
 * Import and backup restore validate everything before any file is written.
 * Zip import rejects path traversal, limits entry count and limits total and per-file size.
 */
class LauncherPackLoader(private val context: Context) {

    private val packsDir = File(context.filesDir, "packs")
    private val userDir = File(context.filesDir, "user")
    private val userLayoutFile = File(userDir, "launcher_layout_user.json")

    private data class ThemePart(
        val palette: LynPalette,
        val geometry: LynGeometry,
        val overrides: Map<String, CardOverride>,
        val wallpaperStyle: String,
        val wallpaperStrength: Float,
        val icons: PackIcons = PackIcons(),
    )

    private data class LayoutPart(
        val folders: List<FolderSpec>,
        val pins: List<DockPin>,
        val apps: Map<String, PackAppRule>,
        val webApps: List<com.example.lynlauncher.data.WebApp>?,
    )

    /** Reads imported packs when present, else the bundled packs in assets. */
    fun load(): LoadedPacks {
        val themeText = readPack(PackFiles.THEME)
        val layoutText = readPack(PackFiles.LAYOUT)
        val soundText = readPack(PackFiles.SOUND)

        val theme = themeText?.let { text ->
            runCatching { parseTheme(JSONObject(text)) }.getOrNull()
        }
        val layout = layoutText?.let { text ->
            runCatching { parseLayout(JSONObject(text)) }.getOrNull()
        }
        val sound = soundText?.let { text ->
            runCatching { parseSound(JSONObject(text)) }.getOrNull()
        }
        val userFolders = readUserFolders()

        val imported = (theme != null && File(packsDir, PackFiles.THEME).isFile) ||
            (layout != null && File(packsDir, PackFiles.LAYOUT).isFile) ||
            (sound != null && File(packsDir, PackFiles.SOUND).isFile)

        return LoadedPacks(
            palette = theme?.palette ?: LynPalette(),
            geometry = theme?.geometry ?: LynGeometry(),
            cardOverrides = theme?.overrides ?: emptyMap(),
            folders = userFolders ?: layout?.folders ?: LoadedPacks.DEFAULT_FOLDERS,
            dockPins = layout?.pins ?: DockPin.DEFAULT_PINS,
            appRules = layout?.apps ?: emptyMap(),
            webApps = layout?.webApps,
            sound = sound ?: SoundPack(),
            icons = theme?.icons ?: PackIcons(),
            defaultDesign = LynDesign(
                wallpaperStyle = theme?.wallpaperStyle ?: WallpaperStyles.AURORA,
                wallpaperStrength = theme?.wallpaperStrength ?: 0.75f,
            ),
            imported = imported,
        )
    }

    /** Imports one JSON pack, a zip of pack files, or a zip with sounds/ files. Validation runs before any write. */
    fun importPack(uri: Uri): ImportResult {
        val bytes = readLimited(uri, MAX_IMPORT_BYTES)
            ?: return ImportResult(false, "PACK NOT READ: FILE CANNOT BE OPENED OR IS OVER 2 MB")
        if (bytes.isEmpty()) return ImportResult(false, "PACK IS EMPTY")

        val files: Map<String, String>
        val sounds: Map<String, ByteArray>
        val icons: Map<String, ByteArray>
        if (isZip(bytes)) {
            val zipped = unzipPacks(bytes)
                ?: return ImportResult(false, "ZIP REJECTED: BAD PATH OR TOO LARGE")
            if (zipped.json.isEmpty()) return ImportResult(false, "ZIP HAS NO PACK FILES")
            files = zipped.json
            sounds = zipped.sounds
            icons = zipped.icons
        } else {
            val text = String(bytes, Charsets.UTF_8)
            val obj = runCatching { JSONObject(text) }.getOrNull()
                ?: return ImportResult(false, "PACK IS NOT VALID JSON")
            val name = detectPackName(obj)
                ?: return ImportResult(false, "UNKNOWN PACK: USE THEME, LAYOUT, SOUND OR PACK KEYS")
            files = mapOf(name to text)
            sounds = emptyMap()
            icons = emptyMap()
        }

        for ((name, text) in files) {
            if (text.toByteArray(Charsets.UTF_8).size > MAX_JSON_BYTES) {
                return ImportResult(false, "$name IS OVER 64 KB")
            }
            val obj = runCatching { JSONObject(text) }.getOrNull()
                ?: return ImportResult(false, "$name IS NOT VALID JSON")
            if (name == PackFiles.LAYOUT && !validPackWebApps(obj)) {
                return ImportResult(false, "WEB APPS IN LAYOUT PACK ARE NOT VALID")
            }
            if (!validate(name, obj)) {
                return ImportResult(false, "$name IS NOT A VALID ${name.removeSuffix(".json").uppercase()} PACK")
            }
        }

        for ((name, text) in files) {
            if (!writeAtomic(File(packsDir, name), text)) {
                return ImportResult(false, "PACK COULD NOT BE SAVED")
            }
        }
        if (sounds.isNotEmpty() && !writeSounds(sounds)) {
            return ImportResult(false, "SOUND FILES COULD NOT BE SAVED")
        }
        if (icons.isNotEmpty() && !writeIcons(icons)) {
            return ImportResult(false, "ICON FILES COULD NOT BE SAVED")
        }

        val soundNote = if (sounds.isEmpty()) "" else {
            ", ${sounds.size} SOUND FILE" + if (sounds.size == 1) "" else "S"
        }
        val iconNote = if (icons.isEmpty()) "" else {
            ", ${icons.size} ICON FILE" + if (icons.size == 1) "" else "S"
        }
        return ImportResult(true, "PACK SAVED: ${files.keys.joinToString(", ")}$soundNote$iconNote", files.keys.toList())
    }

    // ---- pack management ----

    /** Deletes one imported pack file. Bundled packs in assets stay available as fallback. */
    fun removeImported(name: String): Boolean {
        if (name !in PackFiles.ALL) return false
        // Imported sound files belong to the sound pack, so they go with sound.json.
        if (name == PackFiles.SOUND) {
            runCatching { soundFilesDir().listFiles()?.forEach { file -> if (file.isFile) file.delete() } }
        }
        // Icon pack rules and custom icons belong to the theme pack, so they go with launcher_theme.json.
        if (name == PackFiles.THEME) {
            runCatching { iconFilesDir().listFiles()?.forEach { file -> if (file.isFile) file.delete() } }
        }
        return runCatching { File(packsDir, name).delete() }.getOrDefault(false)
    }

    /** Active text of one pack file: the imported file when present, else the bundled file. */
    fun packText(name: String): String? {
        if (name !in PackFiles.ALL) return null
        return readPack(name)
    }

    /** Removes all imported packs, sound files and icon files, and the user folder layout. */
    fun resetAll(): Boolean = runCatching {
        packsDir.listFiles()?.forEach { file -> if (file.isFile) file.delete() }
        soundFilesDir().listFiles()?.forEach { file -> if (file.isFile) file.delete() }
        iconFilesDir().listFiles()?.forEach { file -> if (file.isFile) file.delete() }
        if (userLayoutFile.exists()) userLayoutFile.delete()
        true
    }.getOrDefault(false)

    /** Saves edited folders as a user layout. The file is validated and clamped before writing. */
    fun saveUserFolders(folders: List<FolderSpec>): Boolean {
        val clean = sanitizeFolders(folders) ?: return false
        return writeAtomic(userLayoutFile, foldersJson(clean))
    }

    /** Status of each pack: built-in, imported or user layout, with size and fingerprint. */
    fun packStatus(): List<PackFileStatus> {
        val list = ArrayList<PackFileStatus>()
        PackFiles.ALL.sorted().forEach { name ->
            val importedFile = File(packsDir, name)
            val text: String?
            val source: String
            if (importedFile.isFile) {
                source = "IMPORTED"
                text = if (importedFile.length() <= MAX_JSON_BYTES) {
                    runCatching { importedFile.readText() }.getOrNull()
                } else null
            } else {
                source = "BUILT-IN"
                text = readAssetPack(name)
            }
            // A manifest row shows only when a pack.json exists; there is no built-in manifest.
            if (name == PackFiles.MANIFEST && text == null) return@forEach
            val manifest = if (name == PackFiles.MANIFEST) {
                runCatching { parseManifest(JSONObject(text)) }.getOrNull()?.takeIf { !it.isEmpty }
            } else null
            list.add(
                PackFileStatus(
                    name = name,
                    source = source,
                    sizeBytes = text?.toByteArray(Charsets.UTF_8)?.size ?: 0,
                    fingerprint = text?.let { fingerprint(it) } ?: "--",
                    manifest = manifest,
                ),
            )
        }
        readUserFoldersText()?.let { text ->
            list.add(
                PackFileStatus(
                    name = "launcher_layout_user.json",
                    source = "USER",
                    sizeBytes = text.toByteArray(Charsets.UTF_8).size,
                    fingerprint = fingerprint(text),
                ),
            )
        }
        soundFilesDir().listFiles()?.filter { it.isFile }?.sortedBy { it.name }?.forEach { file ->
            val bytes = if (file.length() <= MAX_SOUND_BYTES) {
                runCatching { file.readBytes() }.getOrNull()
            } else null
            list.add(
                PackFileStatus(
                    name = "sounds/${file.name}",
                    source = "IMPORTED",
                    sizeBytes = bytes?.size ?: file.length().toInt(),
                    fingerprint = bytes?.let { fingerprintBytes(it) } ?: "--",
                ),
            )
        }
        iconFilesDir().listFiles()?.filter { it.isFile }?.sortedBy { it.name }?.forEach { file ->
            val bytes = if (file.length() <= PackIcons.MAX_ICON_FILE_BYTES) {
                runCatching { file.readBytes() }.getOrNull()
            } else null
            list.add(
                PackFileStatus(
                    name = "icons/${file.name}",
                    source = "IMPORTED",
                    sizeBytes = bytes?.size ?: file.length().toInt(),
                    fingerprint = bytes?.let { fingerprintBytes(it) } ?: "--",
                ),
            )
        }
        return list
    }

    // ---- backup ----

    /** Builds a versioned full profile JSON text: imported packs, user layout, settings and media. */
    fun exportBackup(settings: JSONObject, media: JSONObject? = null): String {
        val root = JSONObject()
        root.put("format", PROFILE_FORMAT)
        root.put("version", PROFILE_VERSION)
        root.put("createdAt", System.currentTimeMillis())
        val packs = JSONObject()
        PackFiles.ALL.sorted().forEach { name ->
            val file = File(packsDir, name)
            if (file.isFile && file.length() <= MAX_JSON_BYTES) {
                runCatching { file.readText() }.getOrNull()?.let { packs.put(name, it) }
            }
        }
        root.put("packs", packs)
        readUserFoldersText()?.let { root.put("userFolders", it) }
        root.put("settings", settings)
        if (media != null && media.length() > 0) root.put("media", media)
        return root.toString(2)
    }

    /** Checks a profile without changing any file or setting. */
    fun previewBackup(bytes: ByteArray): BackupResult {
        val parsed = parseProfile(bytes)
        if (!parsed.ok) return parsed
        return parsed.copy(
            packs = emptyMap(),
            userFoldersText = null,
            settings = null,
            wallpaperBytes = null,
            heroArtBytes = emptyMap(),
            webIconBytes = emptyMap(),
            introVideoBytes = null,
        )
    }

    /**
     * Validates a profile (or an old version 1 backup), then replaces imported packs and the user
     * layout. Settings stay with the caller, and the wallpaper and media bytes are returned separately.
     */
    fun importBackup(bytes: ByteArray): BackupResult {
        val parsed = parseProfile(bytes)
        if (!parsed.ok) return parsed
        val applied = runCatching {
            packsDir.listFiles()?.forEach { file -> if (file.isFile) file.delete() }
            if (userLayoutFile.exists()) userLayoutFile.delete()
            true
        }.getOrDefault(false)
        if (!applied) return BackupResult(false, "OLD PACKS COULD NOT BE CLEARED")

        for ((name, text) in parsed.packs) {
            if (!writeAtomic(File(packsDir, name), text)) {
                return BackupResult(false, "BACKUP COULD NOT BE SAVED")
            }
        }
        if (parsed.userFoldersText != null && !writeAtomic(userLayoutFile, parsed.userFoldersText)) {
            return BackupResult(false, "BACKUP LAYOUT COULD NOT BE SAVED")
        }
        return parsed.copy(
            message = if (parsed.preview?.legacy == true) "BACKUP RESTORED" else "PROFILE RESTORED",
            packs = emptyMap(),
            userFoldersText = null,
        )
    }

    private fun parseProfile(bytes: ByteArray): BackupResult {
        if (bytes.size > MAX_PROFILE_BYTES) return BackupResult(false, "PROFILE IS OVER 72 MB")
        val root = runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull()
            ?: return BackupResult(false, "PROFILE IS NOT VALID JSON")
        val format = root.optString("format")
        val version = root.optInt("version", -1)
        val legacy = format == LEGACY_BACKUP_FORMAT && version == 1
        if (!legacy) {
            if (format != PROFILE_FORMAT) return BackupResult(false, "NOT A LYN PROFILE FILE")
            if (version != PROFILE_VERSION) return BackupResult(false, "PROFILE VERSION NOT SUPPORTED")
        }

        val files = LinkedHashMap<String, String>()
        val packsObj = root.optJSONObject("packs") ?: JSONObject()
        val keys = packsObj.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            if (name !in PackFiles.ALL) return BackupResult(false, "BACKUP HAS AN UNKNOWN PACK FILE")
            val text = packsObj.optString(name, "")
            if (text.isBlank()) return BackupResult(false, "$name IN BACKUP IS EMPTY")
            if (text.toByteArray(Charsets.UTF_8).size > MAX_JSON_BYTES) return BackupResult(false, "$name IN BACKUP IS OVER 64 KB")
            val obj = runCatching { JSONObject(text) }.getOrNull()
                ?: return BackupResult(false, "$name IN BACKUP IS NOT VALID JSON")
            if (!validate(name, obj)) return BackupResult(false, "$name IN BACKUP IS NOT A VALID PACK")
            files[name] = text
        }

        var userFoldersText: String? = null
        val rawUser = root.optString("userFolders", "")
        if (rawUser.isNotBlank()) {
            if (rawUser.toByteArray(Charsets.UTF_8).size > MAX_JSON_BYTES) {
                return BackupResult(false, "BACKUP LAYOUT IS OVER 64 KB")
            }
            val obj = runCatching { JSONObject(rawUser) }.getOrNull()
                ?: return BackupResult(false, "BACKUP LAYOUT IS NOT VALID")
            val folders = parseFoldersStrict(obj)
                ?: return BackupResult(false, "BACKUP LAYOUT HAS NO VALID FOLDERS")
            val clean = sanitizeFolders(folders) ?: return BackupResult(false, "BACKUP LAYOUT HAS NO VALID FOLDERS")
            userFoldersText = foldersJson(clean)
        }

        val settings = root.optJSONObject("settings") ?: JSONObject()
        // Web apps in a profile must pass the same checks before any file or setting changes.
        if (settings.has("webApps")) {
            val arr = settings.optJSONArray("webApps")
                ?: return BackupResult(false, "WEB APPS IN BACKUP ARE NOT VALID")
            if (WebApps.parseBackup(arr.toString()) == null) {
                return BackupResult(false, "WEB APPS IN BACKUP ARE NOT VALID")
            }
        }
        // Version 2 profiles carry the custom wallpaper image. Check it before any change.
        val wallpaperIncluded = !legacy && settings.has("wallpaperImage")
        var wallpaperBytes: ByteArray? = null
        if (wallpaperIncluded) {
            val rawImage = settings.opt("wallpaperImage")
            if (rawImage != null && rawImage != JSONObject.NULL && rawImage !is JSONObject) {
                return BackupResult(false, "WALLPAPER IN PROFILE IS NOT VALID")
            }
            val image = rawImage as? JSONObject
            if (image != null) {
                val data = image.optString("data", "")
                if (data.isBlank()) return BackupResult(false, "WALLPAPER IN PROFILE IS NOT VALID")
                val decoded = runCatching { Base64.decode(data, Base64.DEFAULT) }.getOrNull()
                    ?: return BackupResult(false, "WALLPAPER IN PROFILE IS NOT VALID")
                if (decoded.isEmpty() || decoded.size > MAX_WALLPAPER_BYTES) {
                    return BackupResult(false, "WALLPAPER IN PROFILE IS OVER 12 MB")
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(decoded, 0, decoded.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return BackupResult(false, "WALLPAPER IN PROFILE IS NOT AN IMAGE")
                }
                wallpaperBytes = decoded
            }
        }

        // Optional media blocks: hero art PNGs, web app icons and the intro video. Check all first.
        val heroArtBytes = LinkedHashMap<String, ByteArray>()
        val webIconBytes = LinkedHashMap<String, ByteArray>()
        var introVideoBytes: ByteArray? = null
        val rawMedia = root.opt("media")
        if (rawMedia != null && rawMedia != JSONObject.NULL && rawMedia !is JSONObject) {
            return BackupResult(false, "MEDIA IN PROFILE IS NOT VALID")
        }
        val mediaObj = rawMedia as? JSONObject
        if (mediaObj != null) {
            val heroObj = mediaObj.optJSONObject("heroArt")
            if (heroObj != null) {
                if (heroObj.length() > 32) return BackupResult(false, "HERO ART IN PROFILE IS TOO LARGE")
                val names = heroObj.keys()
                while (names.hasNext()) {
                    val name = names.next()
                    val key = HeroArts.cleanKey(name) ?: return BackupResult(false, "HERO ART IN PROFILE IS NOT VALID")
                    val data = heroObj.optString(name, "")
                    val decoded = runCatching { Base64.decode(data, Base64.DEFAULT) }.getOrNull()
                    if (decoded == null || decoded.isEmpty() || decoded.size > MAX_MEDIA_HERO_EACH) {
                        return BackupResult(false, "HERO ART IN PROFILE IS NOT VALID")
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(decoded, 0, decoded.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        return BackupResult(false, "HERO ART IN PROFILE IS NOT AN IMAGE")
                    }
                    heroArtBytes[key] = decoded
                }
            }
            val iconsObj = mediaObj.optJSONObject("webIcons")
            if (iconsObj != null) {
                if (iconsObj.length() > 24) return BackupResult(false, "WEB ICONS IN PROFILE ARE TOO LARGE")
                val names = iconsObj.keys()
                while (names.hasNext()) {
                    val name = names.next()
                    val id = WebApps.cleanId(name) ?: return BackupResult(false, "WEB ICON IN PROFILE IS NOT VALID")
                    val data = iconsObj.optString(name, "")
                    val decoded = runCatching { Base64.decode(data, Base64.DEFAULT) }.getOrNull()
                    if (decoded == null || decoded.isEmpty() || decoded.size > MAX_MEDIA_WEB_ICON) {
                        return BackupResult(false, "WEB ICON IN PROFILE IS NOT VALID")
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(decoded, 0, decoded.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        return BackupResult(false, "WEB ICON IN PROFILE IS NOT AN IMAGE")
                    }
                    webIconBytes[id] = decoded
                }
            }
            val rawVideo = mediaObj.opt("introVideo")
            if (rawVideo != null && rawVideo != JSONObject.NULL) {
                if (rawVideo !is String || rawVideo.isBlank()) {
                    return BackupResult(false, "INTRO VIDEO IN PROFILE IS NOT VALID")
                }
                val decoded = runCatching { Base64.decode(rawVideo, Base64.DEFAULT) }.getOrNull()
                    ?: return BackupResult(false, "INTRO VIDEO IN PROFILE IS NOT VALID")
                if (decoded.isEmpty() || decoded.size > MAX_MEDIA_VIDEO_BYTES) {
                    return BackupResult(false, "INTRO VIDEO IN PROFILE IS OVER 40 MB")
                }
                introVideoBytes = decoded
            }
        }

        val preview = BackupPreview(
            legacy = legacy,
            packCount = files.size,
            hasUserFolders = userFoldersText != null,
            hasWallpaper = wallpaperBytes != null,
            webAppCount = settings.optJSONArray("webApps")?.length() ?: 0,
            customThemeCount = settings.optJSONArray("themes")?.length() ?: 0,
            homePageCount = settings.optJSONObject("homePages")?.length() ?: 0,
            heroArtCount = heroArtBytes.size,
            webIconCount = webIconBytes.size,
            introVideoIncluded = introVideoBytes != null,
        )
        return BackupResult(
            ok = true,
            message = "PROFILE READY",
            settings = settings,
            wallpaperBytes = wallpaperBytes,
            wallpaperIncluded = wallpaperIncluded,
            heroArtBytes = heroArtBytes,
            webIconBytes = webIconBytes,
            introVideoBytes = introVideoBytes,
            preview = preview,
            packs = files,
            userFoldersText = userFoldersText,
        )
    }

    // ---- reading ----

    private fun readPack(name: String): String? {
        val file = File(packsDir, name)
        if (file.isFile) {
            if (file.length() > MAX_JSON_BYTES) return null
            return runCatching { file.readText() }.getOrNull()
        }
        return readAssetPack(name)
    }

    private fun readAssetPack(name: String): String? = runCatching {
        context.assets.open("packs/$name").use { stream ->
            val bytes = stream.readBytes()
            if (bytes.size > MAX_JSON_BYTES) null else String(bytes, Charsets.UTF_8)
        }
    }.getOrNull()

    private fun readUserFoldersText(): String? {
        if (!userLayoutFile.isFile || userLayoutFile.length() > MAX_JSON_BYTES) return null
        return runCatching { userLayoutFile.readText() }.getOrNull()
    }

    private fun readUserFolders(): List<FolderSpec>? {
        val text = readUserFoldersText() ?: return null
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: return null
        return parseFoldersStrict(obj)
    }

    private fun readLimited(uri: Uri, maxBytes: Int): ByteArray? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) return@use null
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        }
    }.getOrNull()

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()

    private data class ZipPack(
        val json: Map<String, String>,
        val sounds: Map<String, ByteArray>,
        val icons: Map<String, ByteArray>,
    )

    /**
     * Returns the allowed pack files, sound files and icon files from a zip, or null when the zip
     * breaks a rule. Pack JSON files sit at the root or in packs/. Sound files sit in sounds/
     * and icon files sit in icons/ with a safe name.
     */
    private fun unzipPacks(bytes: ByteArray): ZipPack? {
        val json = LinkedHashMap<String, String>()
        val sounds = LinkedHashMap<String, ByteArray>()
        val icons = LinkedHashMap<String, ByteArray>()
        return runCatching {
            ZipInputStream(bytes.inputStream()).use { zip ->
                var count = 0
                var total = 0
                while (true) {
                    val entry = zip.nextEntry ?: break
                    count++
                    if (count > MAX_ZIP_ENTRIES) return null
                    if (entry.isDirectory) continue
                    val rawName = entry.name
                    // Block traversal, absolute paths and backslashes.
                    if (rawName.contains("..") || rawName.contains('\\') || rawName.startsWith("/")) return null
                    val base = rawName.substringAfterLast('/')
                    val isPackFile = base in PackFiles.ALL
                    val isSoundFile = rawName == "sounds/$base" && SAFE_SOUND_FILE.matches(base)
                    val isIconFile = rawName == "icons/$base" && SAFE_ICON_FILE.matches(base)
                    if (isPackFile) {
                        if (rawName != base && rawName != "packs/$base") return null
                    } else if (!isSoundFile && !isIconFile) {
                        continue
                    }
                    if (isSoundFile && sounds.size >= MAX_SOUND_FILES) return null
                    if (isIconFile && icons.size >= PackIcons.MAX_IMPORTED_FILES) return null
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_IMPORT_BYTES) return null
                        out.write(buffer, 0, read)
                    }
                    if (isPackFile) {
                        if (out.size() > MAX_JSON_BYTES) return null
                        json[base] = String(out.toByteArray(), Charsets.UTF_8)
                    } else if (isSoundFile) {
                        if (out.size() > MAX_SOUND_BYTES) return null
                        if (out.size() == 0) continue
                        sounds[base] = out.toByteArray()
                    } else {
                        if (out.size() > PackIcons.MAX_ICON_FILE_BYTES) return null
                        if (out.size() == 0) continue
                        icons[base] = out.toByteArray()
                    }
                }
            }
            ZipPack(json, sounds, icons)
        }.getOrNull()
    }

    private fun soundFilesDir(): File = File(context.filesDir, "pack_sounds")

    private fun iconFilesDir(): File = File(context.filesDir, "pack_icons")

    /** Replaces the imported sound files with the files from one pack zip. */
    private fun writeSounds(sounds: Map<String, ByteArray>): Boolean = writeFiles(soundFilesDir(), sounds)

    /** Replaces the imported icon files with the files from one pack zip. */
    private fun writeIcons(icons: Map<String, ByteArray>): Boolean = writeFiles(iconFilesDir(), icons)

    private fun writeFiles(dir: File, files: Map<String, ByteArray>): Boolean {
        return runCatching {
            if (!dir.isDirectory && !dir.mkdirs()) return false
            dir.listFiles()?.forEach { file -> if (file.isFile) file.delete() }
            for ((name, bytes) in files) {
                val tmp = File(dir, "$name.tmp")
                tmp.writeBytes(bytes)
                val target = File(dir, name)
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) return false
            }
            true
        }.getOrDefault(false)
    }

    private fun detectPackName(obj: JSONObject): String? = when {
        obj.has("folders") || obj.has("apps") || obj.has("webApps") -> PackFiles.LAYOUT
        obj.has("colors") || obj.has("palette") || obj.has("cardOverrides") || obj.has("geometry") ||
            obj.has("wallpaper") || obj.has("iconPack") || obj.has("icons") -> PackFiles.THEME
        obj.has("profiles") || obj.has("globalVolume") || obj.has("hapticMs") || obj.has("basePitch") ->
            PackFiles.SOUND
        MANIFEST_REQUIRED.any { obj.has(it) } -> PackFiles.MANIFEST
        else -> null
    }

    private fun validate(name: String, obj: JSONObject): Boolean = when (name) {
        PackFiles.THEME ->
            obj.has("colors") || obj.has("palette") || obj.has("geometry") ||
                obj.has("cardOverrides") || obj.has("wallpaper") || obj.has("iconPack") || obj.has("icons")
        PackFiles.LAYOUT -> (obj.has("folders") || obj.has("apps") || obj.has("webApps")) && validPackWebApps(obj)
        PackFiles.SOUND -> obj.has("profiles") || obj.has("globalVolume") || obj.has("hapticMs") || obj.has("basePitch")
        PackFiles.MANIFEST -> MANIFEST_REQUIRED.any { obj.optString(it, "").isNotBlank() }
        else -> false
    }

    private fun fingerprint(text: String): String = fingerprintBytes(text.toByteArray(Charsets.UTF_8))

    private fun fingerprintBytes(bytes: ByteArray): String = runCatching {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        digest.take(4).joinToString("") { byte -> "%02X".format(byte) }
    }.getOrDefault("----")

    private fun writeAtomic(target: File, text: String): Boolean {
        val dir = target.parentFile ?: return false
        if (!dir.isDirectory && !dir.mkdirs()) return false
        val tmp = File(dir, target.name + ".tmp")
        val ok = runCatching {
            tmp.writeText(text)
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
        if (!ok) runCatching { tmp.delete() }
        return ok && target.isFile
    }

    // ---- parsing with clamps and defaults ----

    private fun parseTheme(root: JSONObject): ThemePart {
        val defaults = LynPalette()
        val colors = root.optJSONObject("colors") ?: root.optJSONObject("palette") ?: JSONObject()
        val palette = LynPalette(
            bg = readColor(colors, "bg", defaults.bg),
            surfacePrimary = readColor(colors, "surfacePrimary", defaults.surfacePrimary),
            surfaceSecondary = readColor(colors, "surfaceSecondary", defaults.surfaceSecondary),
            surfaceContrast = readColor(colors, "surfaceContrast", defaults.surfaceContrast),
            textOnLight = readColor(colors, "textOnLight", defaults.textOnLight),
            textOnDark = readColor(colors, "textOnDark", defaults.textOnDark),
            accentCoral = readColor(colors, "accentCoral", defaults.accentCoral),
            accentAmber = readColor(colors, "accentAmber", defaults.accentAmber),
            accentRose = readColor(colors, "accentRose", defaults.accentRose),
        )

        val geo = root.optJSONObject("geometry") ?: JSONObject()
        val dockMode = geo.optString("dockMode", LynGeometry.DOCK_RAIL_LEFT)
            .takeIf { it == LynGeometry.DOCK_BOTTOM_SPLIT } ?: LynGeometry.DOCK_RAIL_LEFT
        val geometry = LynGeometry(
            cardRadiusDp = ValueClamp.cardRadius(readFloat(geo, "cardRadiusDp", 26f)),
            gridGapDp = ValueClamp.gridGap(readFloat(geo, "gridGapDp", 12f)),
            dockMode = dockMode,
            glassOpacity = ValueClamp.glassOpacity(readFloat(geo, "glassOpacity", 1f)),
            glassBlur = ValueClamp.glassBlur(readFloat(geo, "glassBlur", 0.65f)),
            glassTint = ValueClamp.glassTint(readFloat(geo, "glassTint", 0.45f)),
            mainCardOpacity = ValueClamp.mainCardOpacity(readFloat(geo, "mainCardOpacity", 1f)),
            mainCardBlur = ValueClamp.mainCardBlur(readFloat(geo, "mainCardBlur", 1f)),
            borderWidthDp = ValueClamp.borderWidth(readFloat(geo, "borderWidthDp", 1f)),
            shadowScale = ValueClamp.shadowScale(readFloat(geo, "shadowScale", 1f)),
        )

        val wall = root.optJSONObject("wallpaper") ?: JSONObject()
        val wallpaperStyle = WallpaperStyles.clean(wall.optString("style", WallpaperStyles.AURORA))
        val wallpaperStrength = ValueClamp.wallpaperStrength(readFloat(wall, "strength", 0.75f))

        val overrides = LinkedHashMap<String, CardOverride>()
        val ov = root.optJSONObject("cardOverrides")
        if (ov != null) {
            val keys = ov.keys()
            var count = 0
            while (keys.hasNext() && count < MAX_OVERRIDES) {
                val key = keys.next()
                if (!SAFE_ID.matches(key)) continue
                val obj = ov.optJSONObject(key) ?: continue
                overrides[key] = CardOverride(
                    bg = readOptionalColor(obj, "bg"),
                    accent = readOptionalColor(obj, "accent"),
                    text = readOptionalColor(obj, "text"),
                )
                count++
            }
        }
        return ThemePart(palette, geometry, overrides, wallpaperStyle, wallpaperStrength, parseIcons(root))
    }

    /**
     * Reads the optional `iconPack` block (package and custom app icons) and the root `icons` map.
     * Package names and icon names must be safe. Bad entries are dropped.
     */
    private fun parseIcons(root: JSONObject): PackIcons {
        val block = root.optJSONObject("iconPack")
        val packPackage = PackIcons.cleanPackage(block?.optString("package", ""))
        val mapObj = block?.optJSONObject("icons") ?: root.optJSONObject("icons")
        val icons = LinkedHashMap<String, String>()
        if (mapObj != null) {
            val keys = mapObj.keys()
            while (keys.hasNext() && icons.size < PackIcons.MAX_ICONS) {
                val pkg = keys.next().trim()
                if (pkg.length > 128 || !PACKAGE_NAME.matches(pkg)) continue
                val name = PackIcons.cleanIconName(mapObj.optString(pkg, "")) ?: continue
                icons[pkg] = name
            }
        }
        return PackIcons(packPackage, icons)
    }

    private fun parseLayout(root: JSONObject): LayoutPart? {
        val folders = parseFoldersStrict(root) ?: LoadedPacks.DEFAULT_FOLDERS
        val pins = parsePins(root)
        val apps = parsePackApps(root)
        // Strict: a layout pack with bad webApps data is rejected as a whole and falls back safely.
        val webApps = if (root.has("webApps")) {
            val arr = root.optJSONArray("webApps") ?: return null
            WebApps.parseBackup(arr.toString()) ?: return null
        } else {
            null
        }
        return LayoutPart(folders, pins, apps, webApps)
    }

    /** Layout packs may carry webApps. When present they must pass the backup checks. */
    private fun validPackWebApps(root: JSONObject): Boolean {
        if (!root.has("webApps")) return true
        val arr = root.optJSONArray("webApps") ?: return false
        return WebApps.parseBackup(arr.toString()) != null
    }

    /** Reads the optional `apps` rules from launcher_layout.json. Keys must be Android package names. */
    private fun parsePackApps(root: JSONObject): Map<String, PackAppRule> {
        val obj = root.optJSONObject("apps") ?: return emptyMap()
        val result = LinkedHashMap<String, PackAppRule>()
        val keys = obj.keys()
        while (keys.hasNext() && result.size < MAX_APP_RULES) {
            val pkg = keys.next().trim()
            if (pkg.length > 128 || !PACKAGE_NAME.matches(pkg)) continue
            val app = obj.optJSONObject(pkg) ?: continue
            val label = app.optString("label", "")
                .filterNot { it.isISOControl() }.trim().take(MAX_APP_LABEL).ifEmpty { null }
            val hidden = app.optBoolean("hidden", false)
            val game = app.optBoolean("game", false)
            val favorite = app.optBoolean("favorite", false)
            if (label == null && !hidden && !game && !favorite) continue
            result[pkg] = PackAppRule(pkg, label, hidden, game, favorite)
        }
        return result
    }

    /** Returns valid folders, or null when none exist. Never falls back to defaults. */
    private fun parseFoldersStrict(root: JSONObject): List<FolderSpec>? {
        val arr = root.optJSONArray("folders") ?: return null
        val folders = ArrayList<FolderSpec>()
        for (i in 0 until minOf(arr.length(), MAX_FOLDERS)) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim().takeIf { SAFE_ID.matches(it) } ?: continue
            if (folders.any { it.id == id }) continue
            val title = obj.optString("title").trim().filter { !it.isISOControl() }.take(MAX_TITLE).ifBlank {
                id.removePrefix("folder_").replace('_', ' ').uppercase().take(MAX_TITLE)
            }
            val accent = obj.optString("accent").lowercase().takeIf { it in ACCENTS } ?: "coral"
            val pkgArr = obj.optJSONArray("packages") ?: continue
            val packages = ArrayList<String>()
            for (j in 0 until minOf(pkgArr.length(), MAX_FOLDER_APPS)) {
                val pkg = pkgArr.optString(j).trim()
                if (pkg.length <= 128 && PACKAGE_NAME.matches(pkg) && pkg !in packages) packages.add(pkg)
            }
            folders.add(FolderSpec(id = id, title = title.ifBlank { "FOLDER" }, accentKey = accent, packages = packages))
        }
        return folders.takeIf { it.isNotEmpty() }
    }

    /** Re-validates folders from the UI. Returns null when the list is empty or invalid. */
    private fun sanitizeFolders(folders: List<FolderSpec>): List<FolderSpec>? {
        val clean = ArrayList<FolderSpec>()
        for (folder in folders.take(MAX_FOLDERS)) {
            val id = folder.id.trim().takeIf { SAFE_ID.matches(it) } ?: continue
            if (clean.any { it.id == id }) continue
            val title = folder.title.trim().filter { !it.isISOControl() }.take(MAX_TITLE).ifBlank {
                id.removePrefix("folder_").replace('_', ' ').uppercase().take(MAX_TITLE)
            }
            val accent = folder.accentKey.lowercase().takeIf { it in ACCENTS } ?: "coral"
            val packages = folder.packages.map { it.trim() }.filter { it.length <= 128 && PACKAGE_NAME.matches(it) }
                .distinct().take(MAX_FOLDER_APPS)
            clean.add(FolderSpec(id = id, title = title.ifBlank { "FOLDER" }, accentKey = accent, packages = packages))
        }
        return clean.takeIf { it.isNotEmpty() }
    }

    private fun parsePins(root: JSONObject): List<DockPin> {
        val arr = root.optJSONArray("dockPins") ?: return DockPin.DEFAULT_PINS
        val pins = ArrayList<DockPin>()
        for (i in 0 until minOf(arr.length(), MAX_PINS)) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim().takeIf { SAFE_ID.matches(it) } ?: continue
            if (pins.any { it.id == id }) continue
            val action = obj.optString("action").trim().uppercase()
            if (action !in DockPin.ACTIONS) continue
            val label = obj.optString("label").trim().uppercase()
                .filter { it.isLetterOrDigit() || it == ' ' || it == '&' || it == '+' || it == '/' }
                .take(MAX_PIN_LABEL)
                .ifBlank {
                    DockPin.tabIdFor(action)?.uppercase()?.take(MAX_PIN_LABEL) ?: "TAB"
                }
            pins.add(DockPin(id = id, label = label, action = action))
        }
        if (pins.isEmpty()) return DockPin.DEFAULT_PINS
        // Older layout packs have no GAME pin. Add one so the new tab stays reachable.
        if (pins.none { DockPin.tabIdFor(it.action) == "game" }) {
            pins.add(DockPin("game", "GAME", DockPin.ACTION_GAME))
        }
        return pins.take(MAX_PINS)
    }

    private fun foldersJson(folders: List<FolderSpec>): String {
        val root = JSONObject()
        val arr = JSONArray()
        folders.take(MAX_FOLDERS).forEach { folder ->
            val obj = JSONObject()
            obj.put("id", folder.id)
            obj.put("title", folder.title.take(MAX_TITLE))
            obj.put("accent", folder.accentKey)
            val packages = JSONArray()
            folder.packages.take(MAX_FOLDER_APPS).forEach { packages.put(it) }
            obj.put("packages", packages)
            arr.put(obj)
        }
        root.put("folders", arr)
        return root.toString()
    }

    private fun parseSound(root: JSONObject): SoundPack {
        val defaults = SoundPack()
        val profiles = LinkedHashMap<String, String>()
        val profObj = root.optJSONObject("profiles")
        if (profObj != null) {
            val keys = profObj.keys()
            var count = 0
            while (keys.hasNext() && count < MAX_PROFILES) {
                val key = keys.next()
                if (!SAFE_ID.matches(key)) continue
                val raw = profObj.optString(key).trim()
                val base = raw.substringAfterLast('/').substringAfterLast('\\').lowercase()
                if (SAFE_SOUND_FILE.matches(base)) {
                    profiles[key] = base
                    count++
                }
            }
        }
        SoundPack.DEFAULT_PROFILES.forEach { (key, file) -> profiles.putIfAbsent(key, file) }
        return SoundPack(
            globalVolume = ValueClamp.volume(readFloat(root, "globalVolume", defaults.globalVolume)),
            basePitch = ValueClamp.pitch(readFloat(root, "basePitch", defaults.basePitch)),
            pitchJitter = readFloat(root, "pitchJitter", defaults.pitchJitter).coerceIn(0f, MAX_PITCH_JITTER),
            hapticMs = ValueClamp.hapticMs((root.opt("hapticMs") as? Number)?.toInt() ?: defaults.hapticMs),
            profiles = profiles,
        )
    }

    /** Reads pack.json metadata. Every field is cleaned, clamped and optional. */
    private fun parseManifest(root: JSONObject): PackManifest {
        fun field(key: String, max: Int): String =
            root.optString(key, "").filterNot { it.isISOControl() }.trim().take(max)
        return PackManifest(
            name = field("name", MAX_MANIFEST_NAME),
            author = field("author", MAX_MANIFEST_AUTHOR),
            version = field("version", MAX_MANIFEST_VERSION),
            description = field("description", MAX_MANIFEST_DESCRIPTION),
        )
    }

    private fun readFloat(obj: JSONObject, key: String, default: Float): Float {
        val value = (obj.opt(key) as? Number)?.toFloat() ?: return default
        return if (value.isFinite()) value else default
    }

    private fun readColor(
        obj: JSONObject,
        key: String,
        default: androidx.compose.ui.graphics.Color,
    ): androidx.compose.ui.graphics.Color {
        val raw = obj.optString(key, "").trim()
        if (!COLOR_HEX.matches(raw)) return default
        return runCatching { androidx.compose.ui.graphics.Color(Color.parseColor(raw)) }.getOrDefault(default)
    }

    private fun readOptionalColor(obj: JSONObject, key: String): androidx.compose.ui.graphics.Color? {
        val raw = obj.optString(key, "").trim()
        if (!COLOR_HEX.matches(raw)) return null
        return runCatching { androidx.compose.ui.graphics.Color(Color.parseColor(raw)) }.getOrNull()
    }

    companion object {
        const val PROFILE_FORMAT = "lyn_profile"
        /** Old single-file backups still import and restore their packs, folders and settings. */
        const val LEGACY_BACKUP_FORMAT = "lyn_backup"
        const val PROFILE_VERSION = 2
        const val MAX_JSON_BYTES = 64 * 1024
        const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
        const val MAX_SOUND_BYTES = 512 * 1024
        const val MAX_SOUND_FILES = 8
        const val MAX_PROFILE_BYTES = 72 * 1024 * 1024
        const val MAX_WALLPAPER_BYTES = 12 * 1024 * 1024
        const val MAX_MEDIA_HERO_EACH = 8 * 1024 * 1024
        const val MAX_MEDIA_WEB_ICON = 512 * 1024
        const val MAX_MEDIA_VIDEO_BYTES = 40 * 1024 * 1024
        const val MAX_ZIP_ENTRIES = 24
        const val MAX_OVERRIDES = 24
        const val MAX_FOLDERS = 8
        const val MAX_FOLDER_APPS = 12
        const val MAX_APP_RULES = 100
        const val MAX_APP_LABEL = 24
        const val MAX_PROFILES = 12
        const val MAX_TITLE = 20
        const val MAX_PINS = 8
        const val MAX_PIN_LABEL = 7
        const val MAX_PITCH_JITTER = 0.2f
        const val MAX_MANIFEST_NAME = 32
        const val MAX_MANIFEST_AUTHOR = 24
        const val MAX_MANIFEST_VERSION = 12
        const val MAX_MANIFEST_DESCRIPTION = 80

        // A manifest needs a name, author or description. A bare version key is not a manifest.
        val MANIFEST_REQUIRED = listOf("name", "author", "description")

        val SAFE_ID = Regex("^[a-z0-9_]{1,32}$")
        val SAFE_SOUND_FILE = Regex("^[a-z0-9_.-]{1,64}\\.(ogg|wav)$")
        val SAFE_ICON_FILE = Regex("^[a-z0-9_.-]{1,64}\\.(png|webp)$")
        val PACKAGE_NAME = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
        val COLOR_HEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
        val ACCENTS = setOf("coral", "amber", "rose")
    }
}
