# 2s launcher

A home-screen launcher for keypad flip phones, in the style of 2000s phones. Made for the **TTfone TT990** (Android 14, 320x480 screen) and the **TTfone TT290** (Android 13, 240x320 screen). No touch needed. Everything works from the keys.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01_pixel_idle.png" width="150" alt="Pixel theme"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/11_gloss_notifications.png" width="150" alt="Gloss theme with notifications"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04_lcd_menu.png" width="150" alt="Vintage LCD app ring"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08_y2k_menu.png" width="150" alt="Y2K Desktop app ring"> <img src="docs/themes/christmas.gif" width="150" alt="Christmas theme: Santa flying by">

- Eight themes, each with its own palettes: **Pixel**, **Vintage LCD**, **Gloss**, **Y2K Desktop**, **Handheld**, **Neon Arcade**, **Teletext** and **Pocket Pet**, plus a seasonal **Christmas** theme (Dec 1 to Jan 6). See every theme and palette in **[THEMES.md](THEMES.md)**.
- Idle screen with a clock, date, signal and battery bars, unread texts and an optional notification list.
- An app ring with every installed app, A-Z.
- Keys 1-9 open an app. Holding 1-9 calls a speed-dial contact.
- Type to find, like texting (5 = J, 5 5 = K).
- Key sounds: Keypad (dial tones), Beep, Chiptune, Bubble, Click.
- Backup and restore of all settings to a file, optionally protected with a password.
- No internet permission, no ads, no tracking. Fonts are bundled.

It runs on other Android 13+ phones too, scaled to fit. Some phones send different key codes, so a few keys may not work as described.

## Install

1. Download the APK from [Releases](https://github.com/naturalparktree/2s-launcher/releases) and open it on the phone.
2. Press Home, pick **2s launcher**, choose **Always**.
   Or: Settings > Apps > Default apps > Home app > 2s launcher.

Your old launcher stays installed. To switch back: Settings > Apps > Default apps > Home app, and pick it (on the TT990 it's **Launcher3**).

Full step-by-step guide, including the optional extras, updating and troubleshooting: **[INSTALL.md](INSTALL.md)**.

## Keys

**Home screen**
- Left soft key or OK: all apps. Right soft key: an app or the torch of your choice (Settings > Keys > Right key; empty by default).
- 1-9: open the app on that key. Hold 1-9: call its speed-dial contact.
- `0`: Ring / Vibrate / Silent.
- `*`: next palette. `#`: settings.
- With notifications showing: Up/Down select, OK opens, `0` dismisses.

**App ring**
- Up/Down turn the ring, Left/Right jump to the previous/next letter, OK opens.
- Right soft key: back.
- Type a name like a text message (5 = J, 5 5 = K, 0 = space).

Call and End keys are never touched, so calls always work normally.

## Settings (`#`)

Up/Down pick a row, Left/Right change it (with a live preview), OK saves, right soft key cancels. Keys and Speed dial are saved as soon as you pick.

| Row | What it does |
|---|---|
| Theme, Palette | Look of the launcher |
| Notifications | Show notifications on the home screen |
| Key tones | Sound on each key press (quiet in Vibrate/Silent) |
| Ringtone | Opens the phone's ringtone list |
| Keys | Which app is on keys 1-9, the right soft key, and the 3 shortcut keys (the TT290 has no shortcut keys; its home screen shows the apps on keys 1-3) |
| Speed dial | Which contact holding 1-9 calls |
| Backup | Save to `Download/2s-launcher-backup.json` (optional password), or Restore from it |
| Christmas | Auto (Dec 1 to Jan 6), On or Off |
| Animations | Moving scenery (Santa, snow) on or off |
| Battery % | Show the battery percentage next to the date |

Default keys: 1 Contacts, 2 WhatsApp, 3 Music, 4 Torch, 5 Camera, 6 Maps, 7 Clock, 8 Calendar, 9 Settings. Shortcut keys (home screen apps): Phone, WhatsApp, Camera. A key shows as empty if its app isn't installed.

## Permissions

Asked for when needed:
- **SMS** (read): the unread-texts count.
- **Contacts** and **Phone**: speed dial. Without Phone, speed dial opens the dialer instead of calling.

Optional extras need a computer with [adb](https://developer.android.com/tools/adb), once:

```
adb shell cmd notification allow_listener io.github.naturalparktree.twos/com.tt990.launcher.data.NotifService
adb shell cmd notification allow_dnd io.github.naturalparktree.twos
adb shell appops set io.github.naturalparktree.twos WRITE_SETTINGS allow
adb shell pm grant io.github.naturalparktree.twos android.permission.WRITE_SECURE_SETTINGS
```

| Line | Enables |
|---|---|
| 1 | Notifications on the home screen (or allow it in Settings > Notifications > Device & app notifications) |
| 2 | Silent mode on `0` |
| 3 | Changing the ringtone |
| 4 | Changing the TT990 hardware shortcut keys from Settings > Keys |

## Build from source

Needs Android Studio (or a JDK 17+ and the Android SDK).

```
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The debug build installs as a separate app (`io.github.naturalparktree.twos.debug`). For a signed release build, see [RELEASE.md](RELEASE.md).

## How it was made

2s launcher was designed and directed by naturalparktree and largely coded with an AI assistant (Claude, by Anthropic). Every change was tested by hand on a real TT990 before release, and all the code is open for review.

## License

GPL-3.0, see [LICENSE](LICENSE). Copyright 2026 naturalparktree.

Fonts (SIL Open Font License, files in `app/src/main/assets/licenses`): Pixelify Sans, Silkscreen, Sniglet, Comic Neue, Press Start 2P, VT323.
