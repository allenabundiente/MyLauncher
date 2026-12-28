# LYN PACK FORMAT

LYN packs are data files only. No code from a pack runs. Every value is checked and clamped on
load. Bad or missing values fall back to the built-in defaults.

## Pack files

| File | Purpose |
| --- | --- |
| `launcher_theme.json` | Colors, shape, glass, card color overrides and wallpaper style. |
| `launcher_layout.json` | HOME folders and dock buttons. |
| `sound.json` | Sound volume, pitch, haptics and feedback profiles. |
| `pack.json` | Optional name, author, version and description. Shown in CONFIG. |

A pack can be one JSON file or a `.zip` with any mix of these files plus optional sound files
in a `sounds/` folder and icon files in an `icons/` folder. Import packs in
**CONFIG > PACKS > PACK IMPORT**.
Export one active pack file with the **EXPORT** button on its row in **ACTIVE PACK FILES**.
Export all packs and the full LYN setup together with **EXPORT PROFILE**.

## Zip rules

- Entry names must be exactly a pack file name, or `packs/<name>` (for example `packs/sound.json`).
- A pack file with any other folder in its path rejects the zip.
- Sound files must be named `sounds/<file>.wav` or `sounds/<file>.ogg`. The file name uses
  lowercase letters, digits, `_`, `.` and `-`, up to 64 characters.
- Icon files must be named `icons/<file>.png` or `icons/<file>.webp`. The file name uses
  lowercase letters, digits, `_`, `.` and `-`, up to 64 characters.
- Other files are skipped. A zip must contain at least one pack JSON file.
- No `..`, no backslash and no leading `/` in entry names.
- At most 24 entries. Total unpacked size is at most 2 MB. Each JSON file is at most 64 KB.
- Each sound file is at most 512 KB. A zip holds at most 8 sound files. Empty sound files are skipped.
- Each icon file is at most 256 KB. A zip holds at most 12 icon files. Empty icon files are skipped.
- A single JSON file import must be at most 64 KB.

## launcher_theme.json

```json
{
  "colors": {
    "bg": "#13110F",
    "surfacePrimary": "#EDE8D8",
    "surfaceSecondary": "#A89A87",
    "surfaceContrast": "#1B1917",
    "textOnLight": "#1A1715",
    "textOnDark": "#EDE8D8",
    "accentCoral": "#E57E57",
    "accentAmber": "#F5BE6B",
    "accentRose": "#EC5E68"
  },
  "geometry": {
    "cardRadiusDp": 26,
    "gridGapDp": 12,
    "dockMode": "rail_left",
    "glassOpacity": 1,
    "glassBlur": 0.65,
    "glassTint": 0.45,
    "mainCardOpacity": 1,
    "mainCardBlur": 1,
    "borderWidthDp": 1,
    "shadowScale": 1
  },
  "cardOverrides": {
    "music_widget": { "bg": "#1B1917", "accent": "#E57E57", "text": "#EDE8D8" }
  },
  "wallpaper": { "style": "aurora", "strength": 0.75 },
  "iconPack": {
    "package": "com.example.iconpack",
    "icons": { "com.spotify.music": "spotify_custom" }
  }
}
```

- `palette` is accepted as another name for `colors`. The pack is valid when at least one of
  `colors`, `palette`, `geometry`, `cardOverrides`, `wallpaper`, `iconPack` or `icons` is present.
- Colors use `#RRGGBB` or `#AARRGGBB`. Bad colors keep the default.
- `cardOverrides` keys must match `^[a-z0-9_]{1,32}$`, at most 24 entries. Known keys:
  `art_widget`, `music_widget`, `calendar_widget`, `notes_widget`, `memory_widget`,
  `uptime_widget`. Each entry can set `bg`, `accent` and `text`.

| Field | Default | Allowed range |
| --- | --- | --- |
| `cardRadiusDp` | 26 | 0 to 40 |
| `gridGapDp` | 12 | 0 to 28 |
| `dockMode` | `rail_left` | `rail_left` or `bottom_split` |
| `glassOpacity` | 1 | 0.4 to 1 |
| `glassBlur` | 0.65 | 0 to 1 |
| `glassTint` | 0.45 | 0 to 1 |
| `mainCardOpacity` | 1 | 0 to 1 |
| `mainCardBlur` | 1 | 0 to 1 |
| `borderWidthDp` | 1 | 0 to 3 |
| `shadowScale` | 1 | 0 to 2 |
| `wallpaperStrength` | 0.75 | 0.15 to 1 |

Wallpaper styles: `aurora`, `grid`, `orbit`, `waves`, `solid`, `custom`. `custom` needs a
wallpaper image picked on the phone. Image files inside packs are not supported yet.

## launcher_layout.json

```json
{
  "folders": [
    {
      "id": "folder_dev",
      "title": "DEV",
      "accent": "coral",
      "packages": ["com.termux", "com.android.chrome"]
    }
  ],
  "dockPins": [
    { "id": "home", "label": "HOME", "action": "TAB_HOME" },
    { "id": "apps", "label": "APPS", "action": "TAB_APPS" },
    { "id": "game", "label": "GAME", "action": "TAB_GAME" }
  ],
  "apps": {
    "com.spotify.music": { "label": "MUSIC", "favorite": true, "game": true },
    "com.android.chrome": { "hidden": true }
  },
  "webApps": [
    { "id": "web_1", "label": "YOUTUBE", "url": "https://youtube.com" },
    { "id": "web_2", "label": "NEWS", "openWith": "com.brave.browser" }
  ]
}
```

- At least one of `folders`, `apps` or `webApps` is required. At most 8 folders. At most 12 apps per folder.
-   `folders` missing or invalid falls back to the default folders.
- Folder `id` must match `^[a-z0-9_]{1,32}$` and be unique.
- Folder `title` is limited to 20 characters.
- Folder `accent` is `coral`, `amber` or `rose`.
- Each package must be a valid Android package name. Unknown packages stay in the folder list
  but show no icon until the app is installed.
- `dockPins` has at most 8 entries. The `id` uses the same rule as folder ids.
- Dock actions: `TAB_HOME`, `TAB_APPS`, `TAB_MEDIA`, `TAB_SYS`, `TAB_GAME`, `TAB_CONFIG`,
  `OPEN_SETTINGS`. Unknown actions are dropped.
- Pin labels are limited to 7 characters: letters, digits, space, `&`, `+`, `/`.
- When no `game` pin is present, the launcher adds a GAME pin so the tab stays reachable.
- Folder edits made in CONFIG save to `launcher_layout_user.json` and beat the pack layout.
  Dock pins still come from the pack.
- `apps` holds optional per-app rules, at most 100 entries. Keys must be valid Android package
  names. Each entry can set `label` (up to 24 characters), `hidden`, `game` and `favorite`.
- Pack app rules apply to every activity of that package. The user's own rename, hide, favorite
  or game marks win over pack rules. A CONFIG change is saved in `app_overrides` and is not part
  of the layout pack.
- Apps hidden by a pack show in CONFIG > HIDDEN APPS with a `FROM PACK` note and a SHOW button.
  SHOW saves a user override, so the app stays visible until the user hides it again.
- Removing the layout pack removes its rules. User overrides stay.
- `webApps` is optional. It uses the same format, checks and limits as web apps in backups:
  at most 24 entries, unique ids matching `^[a-z0-9_]{1,24}$`, labels up to 40 characters,
  `http` or `https` links up to 500 characters, valid `openWith` browser packages, and valid
  `browser` plus `shortcut` pairs for browser shortcuts. A browser shortcut cannot also have
  `openWith`.
- Bad `webApps` data rejects the whole layout pack on import or backup restore before any
  file changes. A stored layout pack with bad `webApps` data is ignored and falls back to the
  default layout. A layout pack without `webApps` keeps the current web apps.

## Icon pack and custom app icons

A theme pack can point to an installed Android icon pack, give custom icons to some apps, or
both. See the `iconPack` block in the `launcher_theme.json` example above.

- `iconPack.package`: package name of an installed Android icon pack (for example
  `com.example.iconpack`). The launcher reads the icon pack's `appfilter.xml` from its assets
  (or from `res/xml`) and uses its drawables. Bad package names are dropped.
- `iconPack.icons`: optional map of app package name to icon name, at most 100 entries.
  Icon names use lowercase letters, digits, `_`, `.` and `-`, up to 64 characters.
- `icons` at the root of `launcher_theme.json` works as another name for `iconPack.icons`.
- Icon lookup order for an app:
  1. An imported icon file from the pack zip (`icons/<name>.png` or `icons/<name>.webp`)
     whose name matches the app icon name.
  2. The drawable with the icon name in the icon pack package.
  3. The icon pack's `appfilter.xml` entry for the app activity or package.
  4. The app's own icon. A missing icon pack, missing drawable or bad file never breaks the
     icon; the app's own icon shows instead.
- Imported icon files live in `filesDir/pack_icons`. They show in CONFIG > PACKS > ACTIVE
  PACK FILES as `icons/<name>` and are removed with `launcher_theme.json` or RESET TO DEFAULTS.
- Imported icon files are not part of a backup file and are not saved by the single-file EXPORT
  button. Share them in a zip.
- The active icon pack package and the custom icon count show at the top of
  **CONFIG > PACKS > ACTIVE PACK FILES**. A missing icon pack shows `NOT INSTALLED`.
- Icon packs and icon files are data only. No code from an icon pack or a pack runs.

Example theme zip with an icon pack and custom icons:

```
my_theme_pack.zip
├── launcher_theme.json
├── icons/
│   ├── terminal.png
│   └── notes.webp
└── pack.json
```

```json
{
  "iconPack": {
    "package": "com.example.iconpack",
    "icons": {
      "com.termux": "terminal",
      "com.example.notes": "notes"
    }
  }
}
```

## sound.json

```json
{
  "globalVolume": 0.65,
  "basePitch": 1.0,
  "pitchJitter": 0.03,
  "hapticMs": 7,
  "profiles": {
    "dock_tap": "my_tap.wav",
    "folder_open": "my_open.wav",
    "media_button": "my_select.wav",
    "toggle": "my_toggle.wav",
    "back": "my_back.wav"
  }
}
```

- `globalVolume`: 0 to 1, default 0.65.
- `basePitch`: 0.5 to 2, default 1.
- `pitchJitter`: 0 to 0.2, default 0.03.
- `hapticMs`: 0 to 40, default 7.
- `profiles`: at most 12 entries. Keys match `^[a-z0-9_]{1,32}$`.
- Profile values must be a plain file name ending in `.wav` or `.ogg` (lowercase, letters,
  digits, `_`, `.`, `-`). Folder parts are removed and only the base name is kept.
- Profile keys used by the launcher: `dock_tap`, `folder_open`, `media_button`, `toggle`, `back`.
- Missing keys get the SOFT style file names as defaults.
- The launcher looks for each profile file first in the sound files imported with the pack
  (`filesDir/pack_sounds`), then in its built-in sounds. If neither has the file, a generated
  placeholder tone plays.
- When the user picks a built-in style in CONFIG, that style's profiles replace the pack
  profiles. With the default PACK style, the pack profiles play as written.

## Sound files inside a zip

```
my_sound_pack.zip
├── sound.json
├── pack.json
└── sounds/
    ├── my_tap.wav
    └── my_select.ogg
```

- Profile values in `sound.json` are plain file names, for example `"dock_tap": "my_tap.wav"`.
- Importing a zip with `sounds/` files replaces the old imported sound files. Removing
  `sound.json` in CONFIG removes them too, and the built-in sounds play again.
- Imported sound files show in CONFIG > PACKS > ACTIVE PACK FILES as `sounds/<name>`.
- Imported sound files are not part of a backup file and are not saved by the single-file
  EXPORT button. Share them in a zip.
- Only `.wav` and `.ogg` files play. A sound file must be a normal audio file for Android's
  SoundPool (a short tick or click, about one second or less).

## pack.json

```json
{
  "name": "MIRA SOUND",
  "author": "AVA",
  "version": "1.2",
  "description": "Soft clicks with a deep open sound."
}
```

- `version` alone is not enough: at least one of `name`, `author` or `description` must be a
  non-empty text.
- `name`: up to 32 characters. `author`: up to 24. `version`: up to 12. `description`: up to 80.
- Control characters are removed. The line `NAME · V1.2 · BY AUTHOR` and the description show
  at the top of **CONFIG > PACKS > ACTIVE PACK FILES**.
- `pack.json` is included in backups and can be exported like any other pack file.

## Detection

When a JSON file is imported alone, the launcher picks the pack type from its keys:

1. `folders` or `apps` means `launcher_layout.json`.
2. `colors`, `palette`, `cardOverrides`, `geometry`, `wallpaper`, `iconPack` or `icons` means
   `launcher_theme.json`.
3. `profiles`, `globalVolume`, `hapticMs` or `basePitch` means `sound.json`.
4. `name`, `author` or `description` means `pack.json`.

## Profiles and old backups

**CONFIG > PROFILE > EXPORT PROFILE** writes a `lyn_profile` file (version 2, at most 24 MB):
imported pack files, `launcher_layout_user.json`, all app settings, the desktop grid, desktop
dock pins, folders and recents, desktop windows and widgets, HOME pages and page positions,
custom themes, the DEX theme, the wallpaper style and custom wallpaper image, controller and
desktop key mappings, Cyber Glass settings, radial menu slots and per-widget styles, and web apps. The wallpaper
image is stored in `settings.wallpaperImage` as base64. Hero art, web app icons, imported sound
files, imported icon files and the intro video stay on the phone.

Import validates the whole file, the web apps and the wallpaper image before it replaces any
pack file or setting. Import still accepts an old `lyn_backup` version 1 file (at most 512 KB)
with packs, user folders and the older settings block; settings it does not contain stay as
they are.
