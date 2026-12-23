package com.example.lynlauncher.ui

/** Top-level tabs of the launcher shell. Ids match the dockPins in launcher_layout.json. */
enum class LynTab(val id: String, val label: String) {
    HOME("home", "HOME"),
    APPS("apps", "APPS"),
    MEDIA("media", "MEDIA"),
    SYS("sys", "SYS"),
    GAME("game", "GAME"),
    CONFIG("config", "CONFIG"),
    ;

    companion object {
        fun fromId(id: String): LynTab = entries.firstOrNull { it.id == id } ?: HOME
    }
}
