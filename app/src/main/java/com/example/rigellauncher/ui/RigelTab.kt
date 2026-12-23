package com.example.rigellauncher.ui

/** Top-level tabs of the launcher shell. Ids match the dockPins in launcher_layout.json. */
enum class RigelTab(val id: String, val label: String) {
    HOME("home", "HOME"),
    APPS("apps", "APPS"),
    MEDIA("media", "MEDIA"),
    SYS("sys", "SYS"),
    GAME("game", "GAME"),
    CONFIG("config", "CONFIG"),
    ;

    companion object {
        fun fromId(id: String): RigelTab = entries.firstOrNull { it.id == id } ?: HOME
    }
}
