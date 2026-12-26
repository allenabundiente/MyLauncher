# LYN AUTOMATION LINKS

Other apps can control a few LYN Launcher actions with `lyn://` links. An automation app, a
shortcut, a browser link or `adb` can send these links. Links only switch tabs, open search or
start an installed app. They do not change settings, themes or packs.

## Links

| Link | Action |
| --- | --- |
| `lyn://tab/home` | Open the HOME tab. |
| `lyn://tab/apps` | Open the APPS tab. |
| `lyn://tab/media` | Open the MEDIA tab. |
| `lyn://tab/sys` | Open the SYS tab. |
| `lyn://tab/game` | Open the GAME tab. |
| `lyn://tab/config` | Open the CONFIG tab. |
| `lyn://search?q=<text>` | Open APPS and put `<text>` in the search field. |
| `lyn://app/<package>` | Start an installed app, for example `lyn://app/com.spotify.music`. |
| `lyn://app?package=<package>` | The same as above, with a query value. |

Rules:

- The scheme is `lyn`. Tab ids are fixed: `home`, `apps`, `media`, `sys`, `game`, `config`.
- Search text is cleaned of control characters, trimmed and cut to 64 characters.
- This version of `lyn://app/` starts the app's normal launcher screen. Android app shortcuts
  cannot be started by link yet.
- Unknown tabs, unknown apps and bad package names do nothing. LYN stays as it is.

## Start a link

From another Android app:

```kotlin
startActivity(
    Intent(Intent.ACTION_VIEW, Uri.parse("lyn://search?q=notes")),
)
```

From a computer with `adb`:

```sh
adb shell am start -a android.intent.action.VIEW -d "lyn://tab/media"
adb shell am start -a android.intent.action.VIEW -d "lyn://search?q=notes"
adb shell am start -a android.intent.action.VIEW -d "lyn://app/com.spotify.music"
```

From an automation app such as Tasker, use **Send Intent** with action `android.intent.action.VIEW`
and the link as the data URI.

## Pause and resume

- A link that arrives while LYN is open runs in the open launcher.
- A link that starts LYN from closed also runs. The home screen opens first, then the tab or
  search opens.
- Pressing HOME while LYN is open goes back to the HOME tab.
