# LYN Launcher
My very own homescreen launcher

## Device test checklist

Install the debug APK, set it as the home app, and open the CONFIG tab.

- **Glass controls:** In CONFIG, move the BLUR STRENGTH, GLASS TINT and GLASS OPACITY sliders. Check that the top bar, the large glass window and the dock or rail change at once. Check that text on glass stays readable on bright and dark wallpapers. Tap RESET TO DEFAULTS and check that the sliders return to their default values.
- **Glass shine on Android 13 and newer:** On Android 13 or newer, check the bright edge, inner highlight and soft shine on the glass panels. Move and resize the panels and check that the shine follows the edges.
- **Older phone fallback:** On Android 12 or older, check that the panels show flat frosted glass with a light tint and no shine. Check that the app runs with no errors on this phone.
- **Top pill bar:** Check that the slim top pill bar shows the search control, the clock and the battery level. Tap the search pill and check that it opens APPS with the search field focused and the keyboard open. Check that the clock shows the current time and the battery shows the current level.
- **Tablet icon rail:** On a tablet, check that the narrow floating icon rail sits on the left side of the glass window. Tap the icons and check that each tab opens and the active icon is highlighted.
- **Phone bottom dock:** On a phone, check that the glass dock sits at the bottom of the screen. Tap the icons and check that each tab opens and the active icon is highlighted. On a tablet, switch TABLET DOCK between RAIL and SPLIT in CONFIG and check that the icons move between the side rail and the bottom dock.
- **Presets:** Tap each palette chip. The colors change at once. Tap PACK to return to the theme pack colors.
- **Wallpaper styles:** Tap each style chip. The backdrop changes. Move the STRENGTH slider and check the change. Pick CUSTOM with no image and check that HOME shows a pick prompt. Pick an image and check that it shows on HOME.
- **Pack remove and reset:** Import a theme pack with PACK IMPORT. Check the pack list shows it as IMPORTED with a fingerprint. Tap REMOVE and check that the built-in look returns. Tap RESET TO DEFAULTS, confirm, and check that all settings go back to defaults.
- **Folder editor:** Tap + ADD FOLDER. Type a title, pick a CORAL, AMBER, or ROSE accent, and select apps. Check that SAVE is off with no apps selected. Save the folder and check that HOME shows it. Edit it and rename it. Check that the new title shows. Delete it and check that it is gone.
- **Backup export and import:** Tap EXPORT BACKUP and save the file. Change some settings. Tap IMPORT BACKUP and pick the file. Check that the settings return. Import a bad file and check that an error message shows.
- **Icon shapes:** Tap ROUND, CIRCLE, and SQUARE. Check that app icons on HOME and APPS follow the shape.
- **Gamepad keys on GAME:** Connect a gamepad, open GAME, and check the PAD CONNECTED badge. Check D-pad and left stick to move the focus ring, A to launch, X to switch GAMES and ALL, L1 and R1 to change tabs, and B or BACK to return to HOME. Press the system BACK key in GAME and check that it returns to HOME.
- **App shortcuts:** Long press an app icon on APPS and check its own Android shortcuts under OPEN APP (for example "New note"). If no shortcuts show, set LYN as the default launcher and try again.
- **HOME key:** Open the CONFIG tab and press the system HOME key. LYN goes back to the HOME tab.
- **Notification dots:** Turn on notification access and get a new message or email. Check the small coral dot on the app icon in APPS, HOME folders and HOME app shortcut cards. Clear the notification and check that the dot goes away.
- **Pack tools:** In CONFIG > PACKS, import a zip with `pack.json`, `sound.json` and `sounds/*.wav` files. Check that `pack.json` shows NAME · VERSION · BY AUTHOR, and that the sound files show as `sounds/<name>`. Pick the PACK sound style and check that pack profiles play. Tap EXPORT on a pack row and check that the saved file is valid JSON. Import a layout pack with an `apps` block and check the label, hidden, game and favorite rules. Check that a pack-hidden app shows in HIDDEN APPS with a SHOW button.
- **Quick Tabs widget:** On another home screen, add the LYN Quick Tabs widget. Tap HOME, APPS, SEARCH and MEDIA and check that each opens the right LYN tab.
- **Automation links:** With LYN open, run `adb shell am start -a android.intent.action.VIEW -d "lyn://search?q=notes"` and check that APPS opens with the search text. Run `adb shell am start -a android.intent.action.VIEW -d "lyn://app/com.android.settings"` and check that the app opens.
- **Icon pack and custom app icons:** Install an Android icon pack. Import a theme zip with `launcher_theme.json` that has an `iconPack` block (`package` plus an `icons` map) and `icons/<name>.png` files. Check that CONFIG > PACKS shows `ICON PACK: <package> · INSTALLED` and `CUSTOM APP ICONS: <count>`, and that `icons/<name>` rows show with no EXPORT or REMOVE button. Check that the mapped apps show the pack icon in HOME and APPS, and that other apps use the icon pack's `appfilter.xml` icons. Remove `launcher_theme.json` and check that app icons return to normal. Import a theme pack with an icon pack that is not installed and check that `NOT INSTALLED` shows and app icons stay normal.
