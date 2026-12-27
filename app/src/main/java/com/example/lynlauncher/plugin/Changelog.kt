package com.example.lynlauncher.plugin

/** One release entry for the changelog at the bottom of CONFIG. */
data class ChangelogEntry(
    val version: String,
    val title: String,
    val items: List<String>,
)

/** App changelog. Newest first. */
object Changelog {
    val ENTRIES: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "0.10.0",
            title = "GLASS MATERIAL UPDATE",
            items = listOf(
                "ON ANDROID 13+, EACH TOP-LEVEL GLASS PANEL NOW DRAWS THE WALLPAPER SLICE DIRECTLY BEHIND IT, SO THE GLASS LINES UP WHILE YOU SCROLL AND CHANGE PAGES.",
                "THE GLASS SLICE USES ONE CACHED BLURRED WALLPAPER WITH A 1.6X SATURATION BOOST, A 25-40% TINT BLENDED FROM THE WALLPAPER HUE AND PALETTE, AND 3% STATIC NOISE.",
                "THE RIM IS BRIGHT AT THE TOP-LEFT AND NEARLY INVISIBLE ELSEWHERE. EDGE REFRACTION STAYS IN THE OUTER 12-20 DP.",
                "OLDER ANDROIDS KEEP THE DRAWN RIM AND TINT. PERFORMANCE KEEPS SOLID TINT. WHEN NO WALLPAPER CAN BE READ, THE GLASS FALLS BACK TO A SOLID TINT. NO NEW PERMISSIONS.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.9",
            title = "WEB APPS IN LAYOUT PACKS",
            items = listOf(
                "A LAYOUT PACK CAN SET WEB APP SHORTCUTS WITH A webApps ARRAY IN launcher_layout.json.",
                "THE CHECKS AND LIMITS ARE THE SAME AS WEB APPS IN BACKUPS: 24 ENTRIES, UNIQUE IDS, CLEAN NAMES, HTTP OR HTTPS LINKS, VALID OPEN-WITH AND SHORTCUT VALUES.",
                "BAD PACK WEB APP DATA REJECTS THE PACK BEFORE ANY FILE CHANGES. A PACK WITHOUT webApps KEEPS YOUR CURRENT WEB APPS. NO NEW PERMISSIONS.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.8",
            title = "EDIT WEB APP FROM LONG PRESS",
            items = listOf(
                "LONG PRESS A WEB APP IN APPS, HOME, A FOLDER, GAME OR SEARCH AND TAP EDIT WEB APP.",
                "LYN OPENS CONFIG > WEB APPS WITH THAT WEB APP READY TO EDIT: NAME, LINK, ICON AND BROWSER.",
                "IF THE WEB APP IS GONE, THE SECTION SAYS SO AND NOTHING ELSE CHANGES. NO NEW PERMISSIONS.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.7",
            title = "GRID COLUMNS 4 5 6",
            items = listOf(
                "CONFIG > APP INDEX NOW HAS GRID COLUMNS: PICK 4, 5 OR 6.",
                "THE CHOICE SETS THE NUMBER OF COLUMNS IN THE APPS GRID, THE APPS WATERFALL AND THE APP GRID IN A HOME FOLDER.",
                "ONLY 4, 5 AND 6 ARE KEPT. BAD SAVED VALUES AND BAD BACKUP VALUES FALL BACK TO 4. NO NEW PERMISSIONS.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.6",
            title = "WEB APP ICON CROP AND PREVIEW",
            items = listOf(
                "A PICKED WEB APP IMAGE IS CROPPED TO A CENTERED SQUARE BEFORE IT IS SHRUNK AND SAVED AS THE ICON.",
                "EDIT WEB APP SHOWS A SMALL ICON PREVIEW, SO YOU SEE THE RESULT BEFORE YOU CLOSE THE EDITOR.",
                "THE PREVIEW UPDATES AFTER PICK IMAGE AND REMOVE IMAGE. CHECKS AND LIMITS ARE THE SAME: REAL IMAGES UNDER 8 MB, APP STORAGE ONLY, NO NEW PERMISSIONS.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.5",
            title = "REMOVE WEB APP ICONS",
            items = listOf(
                "TAP REMOVE IMAGE NEXT TO PICK IMAGE IN CONFIG > WEB APPS > EDIT TO CLEAR A TYPED WEB APP ICON.",
                "THE ICON FILE IS DELETED FROM APP STORAGE AND THE WEB APP SHOWS ITS LETTER TILE AGAIN IN APPS, FOLDERS, HOME, GAME AND THE HOME CARD WIDGET.",
                "BAD IDS AND UNKNOWN WEB APPS DO NOTHING. BROWSER SHORTCUTS STILL USE THEIR BROWSER SHORTCUT ICON.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.4",
            title = "PICK WEB APP ICONS",
            items = listOf(
                "PICK AN IMAGE FOR A TYPED WEB APP ICON IN CONFIG > WEB APPS > EDIT > PICK IMAGE.",
                "THE IMAGE IS COPIED INTO APP STORAGE WITH THE ART STORAGE, CHECKED AS A REAL IMAGE UNDER 8 MB AND SHRUNK TO A SMALL PNG.",
                "THE NEW ICON SHOWS IN APPS, FOLDERS, HOME, GAME AND THE HOME CARD WIDGET. NO NETWORK PERMISSION IS NEEDED. REMOVING THE WEB APP DELETES ITS ICON FILE.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.3",
            title = "EDIT WEB APPS",
            items = listOf(
                "EDIT A WEB APP IN CONFIG > WEB APPS: TAP EDIT TO CHANGE ITS NAME AND LINK.",
                "PICK WHICH INSTALLED BROWSER OPENS A TYPED LINK, OR KEEP THE DEFAULT BROWSER.",
                "IF THE CHOSEN BROWSER IS GONE, THE LINK OPENS IN THE DEFAULT BROWSER. BROWSER SHORTCUTS TAKE A NEW NAME ONLY. BACKUPS SAVE THE CHOSEN BROWSER.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.2",
            title = "WEB APPS IN BACKUPS",
            items = listOf(
                "EXPORT BACKUP NOW SAVES YOUR WEB APPS: TYPED LINKS AND BROWSER SHORTCUTS.",
                "IMPORT BACKUP RESTORES THE WEB APPS LIST AND REMOVES OLD WEB APP ICONS.",
                "BAD WEB APP DATA REJECTS THE WHOLE BACKUP BEFORE ANY CHANGE. OLD BACKUPS KEEP YOUR CURRENT WEB APPS.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.1",
            title = "WEB APP PIN REQUESTS",
            items = listOf(
                "WHEN LYN IS THE DEFAULT HOME APP, ADD TO HOME SCREEN IN BRAVE AND OTHER BROWSERS ASKS LYN TO ADD THE WEB APP.",
                "LYN SHOWS A CONFIRM DIALOG. ADD PINS THE SHORTCUT AND ADDS IT TO APPS. CANCEL PINS NOTHING.",
                "REQUESTS FROM NON-BROWSER APPS, APP WIDGETS AND BAD SHORTCUT DATA ARE IGNORED. LIMITS AND CHECKS STAY THE SAME.",
            ),
        ),
        ChangelogEntry(
            version = "0.9.0",
            title = "WEB APPS AS APPS",
            items = listOf(
                "ADD WEBSITE APPS IN CONFIG > WEB APPS: TYPE A NAME AND A LINK, LIKE YOUTUBE FROM BRAVE.",
                "INSTALLED BROWSER SHORTCUTS SHOW IN CONFIG > WEB APPS AND ADD AS APPS WITH ONE TAP.",
                "WEB APPS SHOW IN APPS, FOLDERS, HOME SHORTCUTS, GAME, SEARCH, THE HOME CARD WIDGET AND LYN:// LINKS.",
                "LINKS OPEN IN YOUR DEFAULT BROWSER. WEB APPS WORK OFFLINE IN LYN AND RUN NO PACK CODE.",
            ),
        ),
        ChangelogEntry(
            version = "0.8.0",
            title = "HOME CARDS ON ANDROID WIDGETS",
            items = listOf(
                "NEW LYN HOME CARD WIDGET: PUT ONE SAVED HOME CARD ON ANY ANDROID HOME SCREEN.",
                "PICK CLOCK, BATTERY, STORAGE, MEMORY, UPTIME, CALENDAR, NOTE, APP SHORTCUT, HERO IMAGE, FOLDER, MUSIC OR CONTROL PANEL.",
                "TAP THE WIDGET TO OPEN THE APP, THE HOME NOTE OR THE RIGHT LYN TAB.",
                "THE WIDGET READS LOCAL DATA ONLY. IT WORKS OFFLINE AND CHANGES NO SETTINGS.",
            ),
        ),
        ChangelogEntry(
            version = "0.7.0",
            title = "ANDROID GLOBAL SEARCH",
            items = listOf(
                "LYN SHOWS ITS APPS AND HOME NOTES AS READ-ONLY SUGGESTIONS IN ANDROID SEARCH.",
                "TAP AN APP SUGGESTION TO OPEN THE APP. TAP A NOTE SUGGESTION TO OPEN THE NOTE ON HOME.",
                "SEARCH WORKS OFFLINE. THE PROVIDER ONLY READS LOCAL DATA AND CANNOT WRITE.",
                "HIDDEN APPS STAY HIDDEN. CUSTOM APP LABELS SHOW IN SEARCH.",
            ),
        ),
        ChangelogEntry(
            version = "0.6.0",
            title = "ICON PACKS & CUSTOM APP ICONS",
            items = listOf(
                "THEME PACKS CAN POINT TO AN INSTALLED ANDROID ICON PACK WITH AN iconPack BLOCK IN launcher_theme.json.",
                "CUSTOM APP ICONS: MAP AN APP TO AN ICON NAME IN THE PACK OR PUT .PNG OR .WEBP FILES UNDER icons/ IN A PACK ZIP.",
                "CONFIG > PACKS SHOWS THE ACTIVE ICON PACK, ITS STATE AND THE IMPORTED ICON FILES.",
                "MISSING ICON PACKS AND BAD ICON NAMES FALL BACK TO THE APP ICON. PACKS STILL RUN NO CODE.",
            ),
        ),
        ChangelogEntry(
            version = "0.5.0",
            title = "SHORTCUTS, LINKS, WIDGET & NOTIFICATION DOTS",
            items = listOf(
                "APP SHORTCUTS: LONG PRESS AN APP ICON TO RUN ITS ANDROID SHORTCUTS.",
                "HOME KEY RETURNS TO THE HOME TAB. ASSIST AND SEARCH INTENTS OPEN APPS SEARCH.",
                "LYN:// LINKS AND THE LYN QUICK TABS WIDGET OPEN TABS, SEARCH OR AN APP FROM OTHER APPS AND LAUNCHERS.",
                "NOTIFICATION DOTS ON APP ICONS IN APPS, HOME FOLDERS AND HOME SHORTCUT CARDS.",
                "PACKS: PACK.JSON MANIFEST, SINGLE PACK EXPORT, SOUND FILES IN ZIPS, APPS RULES IN LAYOUT PACKS AND PACK_FORMAT.MD.",
            ),
        ),
        ChangelogEntry(
            version = "0.4.1",
            title = "UNIVERSAL SELECT & PAGE BACK",
            items = listOf(
                "SELECT BUTTON WORKS EVERYWHERE: DOCK PAGES, HOME CARDS, APP TILES, SETTINGS, SLIDERS AND DIALOGS.",
                "BACK BUTTON GOES ONE PAGE BACK TO THE PAGE YOU CAME FROM, NOT STRAIGHT TO HOME.",
                "FOCUS STARTS ON THE ACTIVE DOCK PAGE AND SLIDERS MOVE WITH THE D-PAD.",
            ),
        ),
        ChangelogEntry(
            version = "0.4.0",
            title = "PAGE TRANSITIONS & SUPER PERFORMANCE",
            items = listOf(
                "PAGE TRANSITIONS FOR DOCK PAGE CHANGES: EFFECT, SPEED AND QUALITY SETTINGS.",
                "SUPER PERFORMANCE MODE: STOPS HEAVY ANIMATIONS, TURNS PAGE TRANSITIONS OFF AND FREES CACHED IMAGES TO SAVE BATTERY AND MEMORY.",
                "CHANGELOG: RELEASE NOTES AT THE BOTTOM OF CONFIG.",
            ),
        ),
        ChangelogEntry(
            version = "0.3.0",
            title = "MEDIA PANEL & SETTINGS",
            items = listOf(
                "MUSIC APP PICKER POPUP: OPEN A CHOSEN MUSIC APP AND SEND PLAY, PAUSE, NEXT AND PREVIOUS.",
                "SOUND WAVE BACKGROUND WITH STYLE, COLOR, SPEED AND HEIGHT SETTINGS.",
                "MEDIA VOLUME SLIDER FOR THE MEDIA STREAM.",
                "NEW SETTINGS LAYOUT: SIDEBAR, SEARCH FIELD, GROUPED SECTIONS AND REFERENCE CONTROLS.",
                "SEARCH STAYS CLOSED ON TAB VISITS. LEAVING SEARCH FOCUSES THE FIRST RESULT.",
            ),
        ),
        ChangelogEntry(
            version = "0.2.0",
            title = "HOME, WORLD & CONTROLLER",
            items = listOf(
                "HOME PAGES: ADD, REMOVE, REORDER AND SCROLL DIRECTION.",
                "FOLDER APP PICKER, WIDGET LOOK, RICH NOTES AND RESIZABLE CONTROL PANEL.",
                "FULL CONTROLLER SUPPORT WITH KEY MAPPING, CONFLICT HANDLING AND RESET.",
                "GLASS ICON TILES, EFFECT PRESETS, CLEANER SCREEN TOGGLES AND APP INDEX LAYOUTS.",
                "GAME MODE INTRO ANIMATION WITH CUSTOM VIDEO.",
            ),
        ),
        ChangelogEntry(
            version = "0.1.0",
            title = "FIRST BUILD",
            items = listOf(
                "GLASS SHELL, BENTO HOME, APP INDEX, MEDIA CAROUSEL AND GAME MODE.",
                "PACKS, THEME EDITOR, BACKUP EXPORT AND IMPORT.",
            ),
        ),
    )
}
