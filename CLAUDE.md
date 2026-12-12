# TT990 Flip Launcher

A native Android home-screen launcher for the **TTfone TT990** flip phone, based on a set of 2000s-style designs.

## Current focus
Build **2b (Sidekick Carousel, Pixel)** first, then **2c (Sidekick Carousel, Vintage LCD)**.
They have the same layout and navigation, so build **one carousel layout with a theme system**. 2b and 2c are two themes of it. Every later design should plug into the same architecture.

## Device
- TTfone TT990, Android 14
- Screen Physical size: 320x480. The mockups are drawn at 360×480 (3:4 portrait). Scale them to the real resolution. For pixel themes, scale by a whole number so pixels stay crisp.
- Input: D-pad, OK (centre), left/right soft keys, keypad 0-9, Back/End. **No touch in normal use.** Every action must work from the keys.
- Key codes (measured): left soft = `KEYCODE_MENU`, right soft = `KEYCODE_BACK` (it is the phone's only Back key), red End = `KEYCODE_POWER` (handled by the system), camera key launches Camera (system). OK = `DPAD_CENTER`.
- **TT290** (also supported, same APK): Android 13 (minSdk 33), 240x320 screen at 1x, serial `MTK0002608031913550`. Same keys except OK = `ENTER`; red key is the real power key (no go-home on screen off, unlike the TT990 firmware). No hardware shortcut keys (no `first_shortcut` setting), so Settings > Keys shows only Key 1-9, nothing is written to secure settings, and the idle screen shows the apps on keys 1-3 (`MainActivity.hasShortcutKeys`). Layout: `CarouselView.Dims.COMPACT` (used when the view is smaller than 320x480); themes read `compact` and pick sizes with `sz(large, small)`.
- **Pixel 8a** (touch, same APK): 1080x2400, serial `43181JEKB06528`. Views at least 1.8x taller than wide use `CarouselView.Dims.tall(h)`: 360 base px wide at 3x, as tall as the window. There a 3x4 touch keypad (1-9 apps, `*` palette, `0` ringer, `#` 2s settings; `IdleState.pad`, roles `PALETTE`/`RINGER`) replaces the dock, drawn with each theme's app circles and labels (`theme.tall`, `labelMax`). Touch (`CarouselView.touch`): taps on hit areas recorded while drawing act as key presses (`onTouchKey`), hold 1-9 = speed dial, drag/fling turns the ring, tap a ring item to turn to it, tap the middle one or the panel to open; settings: tap a row to select, tap again to change (far right = next, the rest of the value = previous) or open. The status bar is hidden but the navigation bar stays (edge to edge, bottom padding from its insets); the Back gesture does nothing on the home screen; swipe up on the home screen opens the ring. Typing uses the system keyboard (the user rejected an on-screen T9 pad): `CarouselView.showKeyboard` / `hideKeyboard` with an `ImeTarget` and its own `InputConnection` (no suggestions); the ring's left soft key is Find / Hide (`searchTarget`, Enter opens), the password page opens it per field (`passTarget`, Enter = OK). The window pads for the keyboard (`ime()` insets) and `forceTall` keeps the tall layout while it is up. Favorites: the right soft key on idle is "Favorites" (a ring of `AppSlots.favorites`, pref `slots/favorites`); Settings row 12 "Favorites" (all phones) opens `Page.FAVS` (pick replaces, "(empty)" removes, "Add a favorite" appends); the Keys page hides "Right key" there. Settings pages: tap the `<  Page 1/3  >` arrows or swipe up / down (`onPage`).
- Dev machine: Windows, with adb on PATH. Install with `adb install -r`. If more than one device is connected, set `ANDROID_SERIAL` to the TT990's serial (see `adb devices`).
- App ID `io.github.naturalparktree.twos` (debug: `.debug` suffix); Kotlin package stays `com.tt990.launcher`. Release signing reads gitignored `keystore.properties`; see RELEASE.md.
- Never `git commit`/push or touch GitHub: the user does that.

## Hard requirements
- Kotlin, a single activity registered as HOME (`MAIN` + `HOME` + `DEFAULT`).
- Apps come from PackageManager (add `<queries>` for Android 11+). The user picks which apps are pinned and the ring order, stored locally.
- No INTERNET permission, no analytics, no ads.
- Bundle the fonts as local OFL files: Pixelify Sans, Silkscreen, Sniglet, Comic Neue. Never download them at runtime.
- Never break calls. The launcher must not intercept call keys or hide the incoming-call screen.
- Keep the stock launcher installed. Document how to switch back (Settings › Apps › Default apps › Home).

## Working style
- One screen at a time: build it, install it on the phone, have the user confirm, then move on.
- Keep answers short and to the point. Don't use the long dash "—".
- The reference designs are in `design/` (see below). Match them closely. Values in the mockups that look like data are placeholders and must come from real data: time, date, "2 new texts", "4 of 9", "Phone".

## Reference files (`design/`)
Each `.dc.html` file shows the idle screen and the menu screen side by side. They're HTML with inline styles: read the colours, sizes and layout from them. They need a canvas runtime to render, so use the PNG exports in `design/png/` for how they should look.

| File | Design | Layout |
|---|---|---|
| Main.dc.html | 1a Candy Grid · Gloss | 3×3 grid |
| Carousel.dc.html | 2a Sidekick Carousel · Gloss | carousel |
| Stripes.dc.html | 3a Stripe List + D-pad · Gloss | list + D-pad cross |
| GridPixel.dc.html | 1b Candy Grid · Pixel | 3×3 grid |
| **CarouselPixel.dc.html** | **2b Sidekick Carousel · Pixel** | **carousel (now)** |
| StripesPixel.dc.html | 3b Stripe List + D-pad · Pixel | list + D-pad cross |
| **CarouselLCD.dc.html** | **2c Sidekick Carousel · Vintage LCD** | **carousel (now)** |
| CarouselY2K.dc.html | 2d Y2K Desktop | carousel |
| CarouselY2Kfont.dc.html | 2di Y2K Desktop, Sniglet + Pixelify | carousel |
| CarouselY2KA/B/C.dc.html | 2di colour variants: Pastel Dream, Aqua Sky, Mint & Lilac | carousel |

So there are three layouts in total: **grid**, **carousel**, **list + D-pad cross**. Each design is a layout plus a theme.

## Navigation (all designs)
Decided with the user (overrides the mockup labels):

**Idle screen**
- Left soft key: "Apps", opens the ring (every installed app, A-Z). OK ("Jump") does the same.
- Right soft key: the "Right key" app from Settings > Keys (any app, Torch, Favorites, or empty = default; pref `slots/right_key`, `AppSlots.rightKey`), labelled with its short name; "Back" when a notification is selected. Favorites (`role:FAVORITES`, `Role.FAVORITES`, star icon) opens the favorites ring, the same as the Pixel's right key. The Keys ring was removed (2026-12-12): keys 1-9 already open their apps.
- Keys 1-9: open the app (or action) on that key directly.
- Shows the time, the date, an unread-SMS notice, and the 3 shortcut-key apps (Calls, WhatsApp, Camera).

**Keypad defaults:** 1 Contacts, 2 WhatsApp, 3 Music (Symfonium when installed, else default), 4 Torch (toggle), 5 Camera, 6 Maps, 7 Clock, 8 Calendar, 9 Settings. The user's own setup is restored via Backup.

**Hardware shortcut keys** (handled by firmware, not the launcher; set via `settings put secure first_shortcut|second_shortcut|third_shortcut <package>`): Calls, WhatsApp, Camera. Original values: `org.fossify.phone`, `org.fossify.camera`, `2`.

**Themes and palettes:** eight themes (Pixel, LCD, Gloss, Y2K, Handheld, Neon, Teletext, Pocket Pet), each with its own palettes (`PixelPalette.kt`, `LcdPalette.kt`, `GlossPalette.kt`, `Y2kPalette.kt`; shared helpers in `PixelKit.kt`; `Svg.kt` parses SVG path data for Gloss line icons and Y2K hearts). Themes are registered in `MainActivity.themes`; prefs `pal_pixel`, `pal_lcd`, `pal_gloss`, `pal_y2k`, `pal_green`, `pal_neon`, `pal_ttx`, `pal_pet`. Gloss uses the system sans (mockup's Verdana); Y2K uses Sniglet ExtraBold + Pixelify (2di). `*` cycles the palette of the current theme. `#` (or "2s settings" in the All ring) opens the settings screen: Theme / Palette / Notifications / Ringtone / Keys / Speed dial / Backup rows, left/right change with a live preview (whole screen + half-size idle preview); the main page shows 4 rows at a time (`CarouselView.SETTINGS_PER_PAGE`) with a "Page 1/2" hint, the page follows the selection, OK saves ("Edit" on Ringtone/Keys/Speed dial/Backup, which open instead), the right soft key cancels ("Back" when nothing is pending, since key/dial picks save straight away). Prefs `settings`: `theme`, `pal_pixel`, `pal_lcd`, `notif_centre`. Feedback uses the in-theme flash label, not toasts.

**New themes (2f-2i, designs in `design/png/`):** Press Start 2P is crisp only at multiples of 8 px. Theme hooks in `CarouselTheme` (all optional, defaults keep the carousel):
- 2f Handheld (`GreenTheme`): `idleHintAboveDock` puts the idle hint in a dialog box above the dock (`drawIdleHintBox`; `drawHint` stays plain text for settings).
- 2h Neon (`NeonTheme`): `drawHud` replaces the status strip with a score HUD (1UP date, HI-SCORE unread texts, LIVES battery hearts; data class `Hud`); signal bars under the clock (remembered from `drawSideBars`). Pixelated icons drop their background colour (`PixelKit.mapIcon`) and take neon colours.
- 2g Teletext (`TeletextTheme`): HUD with page numbers (`Hud.page` 100 idle / 200 menu / 300 settings, `Hud.pos` ring position); HOME banner in `drawIdleScene` with `idleTopInset` keeping room for it; idle apps as a page index (`dockListHeight` / `drawDockList`).
- 2i Pocket Pet (`PetTheme`): its own layout via `customIdle` / `drawIdleScreen` (keys 1-8 apps as dim icons from `IdleState.keyApps`, clock, hearts, walking pet with an unread bubble; notifications replace the pet) and `customMenu` / `drawMenuScreen` (the selected app's group of 8). `gridMenu`: left/right step one app, up/down 4 (`CarouselView.navUp/Down/Left/Right`).

**Animations (all themes, from the `@keyframes` in `design/*.dc.html`):** the layout sets `frameTime`, `animate` (Settings > Animations, system animations, screen on, not in settings), `onIdle` and `notifsShown` on the theme each frame. `PixelKit` helpers: `animTime` (0 when not animating, so stills are fixed), `phase`, `pingPong` (CSS alternate), `stepped` (CSS steps), `ease`, `mix`, `sprite` (SVG-style pixel paths via `PixelIcon.parse`). Idle motion runs through `drawIdleScene` (returning true keeps ~15 fps); `blinkMs` makes the layout redraw at each blink toggle on idle and in the menu (`blinkOn`). Per theme: Pixel clouds + plane; LCD bird with ghost trail; Gloss glint over the dock orbs; Y2K bouncing heart + sparkles (in `drawOverlay`, on top); Handheld hero walking/jumping a bush above the hint box, blinking ▼/◀ (0.4 s); Neon invaders, ship + laser, blinking attract/menu hint (0.6 s); Teletext clouds in the HOME banner, blinking idle hint and menu page number (0.5 s); Pocket Pet stepped walk. Scenes that would cover the notification list skip when `notifsShown`.

**Update restart:** an update kills the launcher; on the TT290 the Home key / Back then keep reopening the stock launcher's leftover home task until 2s launcher is started once. `data/UpdateReceiver` (MY_PACKAGE_REPLACED) starts MainActivity again if we are the default Home app and the audio mode is normal (no ringing or call). Background-start rules block it over ordinary apps unless "Display over other apps" is granted: Settings row 11 "Update restart" (On/Off, OK opens `ACTION_MANAGE_OVERLAY_PERMISSION`, a list on Android 11+). Granted, it works always (an update finishing in the background brings the home screen up).

**Christmas (2e, `theme/XmasTheme.kt`, designs in `design/christmas-theme/`):** extends PixelTheme. Seasonal override, not in the Theme list: settings row 8 "Christmas" Auto (Dec 1 to Jan 6) / On / Off, pref `settings/xmas`; `MainActivity.activeTheme` swaps it in (checked in `refresh`, so it switches at midnight). Idle scenery via the `drawIdleScene` theme hook: moon, Santa sprite (49x14 from `santa-sleigh.gif`, scale 3, crosses in 4.5 s every 8 s, legs every 180 ms, bob), falling snow, snow ground, side trees, big tree + presents (`presentsOn`: min(12, ceil(day/2)) in Dec, 12 until Jan 6; slot order from the 2e+ design; star twinkles on Dec 24). Clock card shows `countdown()`. Menu: bauble ring (yellow caps), holly title pill, candy-cane art panel (ink / diagonal red-white stripes / ink), stepped snow strip, green Open key (idle Jump stays red), yellow keypad glyph. CarouselView redraws the scene at ~15 fps only while idle, screen on, Settings row 9 "Animations" On (pref `settings/animations`, `CarouselView.animations`, applies to any theme's `drawIdleScene`) and system animations enabled; otherwise a still frame (sleigh parked left). Debug builds only: `adb shell am start -n io.github.naturalparktree.twos.debug/com.tt990.launcher.MainActivity --es xmas_date 2026-12-24` fakes the date.

**Clock digits:** drawn with our own 5x7 pixel digits (`PixelKit.drawDigits`), whole-pixel scale; Pixelify's 5 looked like an S. In Pixelify text, `PixelKit.txt` (use it instead of `c.drawText` in pixel themes) replaces only "2" and "5" with clean shapes on Pixelify's own pixel grid, anti-aliased like the font: Pixelify's 2 (bottom curl) and 5 read as 8 at 10-14px. (Full 5x7 digits were tried and rejected: too different from the font.) The status-strip date uses Silkscreen.

**Ringer:** `0` on idle cycles Ring/Vibrate/Silent (Silent needs DND access, granted via adb); glyph in the status strip. Settings row "Ringtone" opens the system picker; writes the default ringtone (WRITE_SETTINGS via appops).

**Key assignments:** Settings > Keys lists Key 1-9 and Shortcut 1-3; OK opens the ring as a picker (all apps + Torch + "(empty)"; shortcut keys: real apps only). Each pick is saved straight away (page 2 OK opens rows, so waiting for Save lost changes). Tokens in prefs `slots`: `slots_v3` (9) and `dock_v2` (3): `role:NAME`, a flattened component, or "". Saving writes `first/second/third_shortcut` (needs WRITE_SECURE_SETTINGS, granted via adb).

**Speed dial:** hold 1-9 calls a contact (ACTION_CALL, or ACTION_DIAL without CALL_PHONE). Short presses act on key up. Settings > Speed dial picks from Contacts (READ_CONTACTS) in the ring; saved straight away. Only contacts in the system provider show (not Fossify's private "Phone storage (not visible by other apps)"). Prefs `speeddial`: `d1`..`d9` = "name\tnumber". Empty by default.

**Type to find:** in the All ring (and pickers) multi-tap letters (5 = J, 5 5 = K, 1 s to commit, 0 = space) jump to the first name starting with the typed text, then any word.

**Status strip:** ringer, Wi-Fi (ACCESS_NETWORK_STATE callback), Bluetooth on, charging (plugged), battery (`PixelIcons.batteryLevel`, 4 fill steps). Settings row "Battery %" (pref `battery_pct`, default off) puts the percentage before the date.

**Key tones:** pref `settings/key_tones` = index into `KeySounds.NAMES` (Off, Keypad, Beep, Chiptune, Bubble, Click). `data/KeySounds.kt` synthesises every key sound (18 keys per set) into cache WAVs and plays them with SoundPool (sonification usage = system volume). Keypad = DTMF incl. A-D on the D-pad. Skipped unless ringer is Normal. Settings row 3; changing it plays the OK sound.

**Backup:** Settings > Backup. Save = MediaStore `Download/2s-launcher-backup.json` (prefs `settings`, `slots`, `speeddial` as typed JSON). Restore = ACTION_OPEN_DOCUMENT. Save opens a password page (Page.PASS: password + repeat, multi-tap with 1 = symbols, Left deletes, `*` case); empty = plain file. With a password, `data/BackupCrypto.kt` writes `{app, version, enc, iter, salt, iv, data}` (PBKDF2-SHA256 200k iterations, about 4 s on the TT990, + AES-256-GCM), on a background thread. Restore of an encrypted file asks once; wrong password fails the GCM check. On that page keys are never logged and typing keys all play the OK tone.

**Notification centre (optional, pref `settings/notif_centre`, default on):** when there are notifications, idle shows a compact clock band + list of at most 3 rows (`Dims.notifMaxRows`; the panel fits its rows so Christmas scenery stays visible below it, more scroll). Down/Up select, OK opens, 0 dismisses.

**Menu (carousel)**
- Up/down turns the ring, left/right jumps to the previous/next starting letter, OK opens. 0 and 2-9 type a multi-tap search.
- Right soft key (Back): back to idle. The left soft key does nothing outside idle; Back is on the right everywhere (menu, pickers, settings "Cancel"), as in other apps.
- The selected app is shown large in the centre panel, with its name as the title.

**Other layouts (later):** Grid: the D-pad moves between tiles, keys 1-9 jump to a tile. List: up/down moves the highlight, 1-9 jump to a row, with a scrollbar.

## Carousel layout (2b / 2c)
- Status strip at the top. Content area below it. Soft-key bar at the bottom.
- Idle: a clock card in the centre with **Nokia-style side bars** on either side: 5 signal bars on the left that get shorter going down, with an antenna glyph under them; 5 battery bars on the right that get longer going down, with a battery glyph under them. Dim the bars that aren't filled. Below that, a row of 4 pinned apps in circles with labels.
- Menu: a ring of 7 visible circular app icons on the left edge. The centre of the ring is off-screen (cx ≈ -50, cy ≈ 190, r ≈ 140, about 22° between items). The selected item is in the middle of the ring, larger (66 vs 42 px) with a highlight ring. A large art panel on the right shows the selected app's icon. "Start dialing!"-style hint text sits at the bottom right with a small keypad glyph.

## Themes
**2b Pixel (Sidekick)**
- Background lavender `#CFCBF7`, status strip `#E6E3FC`, ink and bars `#1A1446`, white panels.
- Borders 2px ink. Hard shadows (3–5px offset, no blur). Rounded pill title on white.
- App colours: pink `#FFB8D2`, peach `#FFCDAE`, butter `#FFE7A0`, sky `#B8DCFF`, lilac `#DCC6FF`, mint `#B8F0D2`, aqua `#AEEDEF`.
- Fonts: Pixelify Sans for clock and titles, Silkscreen for small labels and soft keys.

**2c Vintage LCD**
- Only 4 shades: `#DCD8EA` (light), `#ADA7CC`, `#6F6896`, `#2B2645` (ink).
- Backlight: a radial gradient that is lighter in the centre. A faint 3px pixel-grid overlay over everything. A 2px "ghosting" text shadow at 16% ink.
- Shading by dithering (2px checkerboard), never gradients. The selected item is inverted (ink fill, light icon).
- Thick dark bezel `#3A3550`. Soft-key labels drawn straight on the LCD; the centre one is inverted.

**Later themes (for reference)**
- Gloss (1a/2a/3a): pastel gel gradients (light/base, hard stop at 50%, darker/base), silver gel bars, glass orbs with a white highlight, Pixelify clock, Verdana/Tahoma UI.
- Y2K Desktop (2d/2di): Win98 grey bevels (`#C0C0C0`, white top-left, `#404040` bottom-right), pink gradient title bars, starfield panes, magenta marquee, glitter text (glow shadows), glossy hearts, candy orbs. 2di uses Sniglet + Pixelify Sans. Colour variants A/B/C are in their files.

## Pixel icons (12×12 grid)
Draw each icon as layers: `d` in ink, then `l` in the light colour, then `k` in ink on top. Render with nearest-neighbour scaling (vector drawables are fine).
```
phone    d: M3 1h6v10h-6z
         l: M4 2h4v3h-4z M4 6h1v1h-1z M7 6h1v1h-1z M4 8h1v1h-1z M7 8h1v1h-1z
text     d: M1 3h10v1h-10z M1 9h10v1h-10z M1 3h1v7h-1z M10 3h1v7h-1z M2 4h1v1h-1z M3 5h1v1h-1z M4 6h1v1h-1z M5 7h2v1h-2z M7 6h1v1h-1z M8 5h1v1h-1z M9 4h1v1h-1z
contacts d: M4 1h4v1h1v3h-1v1h-4v-1h-1v-3h1z M2 7h8v1h1v3h-10v-3h1z
         l: M5 3h1v1h-1z M7 3h1v1h-1z
camera   d: M4 2h4v1h3v8h-10v-8h3z
         l: M5 4h2v1h1v2h-1v1h-2v-1h-1v-2h1z
         k: M5 5h2v2h-2z
music    d: M5 1h6v2h-5v6h-1z M10 3h1v5h-1z M2 8h4v3h-4z M7 7h4v3h-4z
map      d: M4 1h4v1h1v1h1v4h-1v1h-1v1h-1v2h-2v-2h-1v-1h-1v-1h-1v-4h1v-1h1z
         l: M5 3h2v2h-2z
alarm    d: M4 1h4v1h2v2h1v4h-1v2h-2v1h-4v-1h-2v-2h-1v-4h1v-2h2z
         l: M4 3h4v1h1v4h-1v1h-4v-1h-1v-4h1z
         k: M6 4h1v3h-1z M7 6h1v1h-1z
calendar d: M1 2h10v9h-10z
         l: M2 5h8v5h-8z
         k: M3 1h1v2h-1z M8 1h1v2h-1z M3 6h1v1h-1z M5 6h1v1h-1z M7 6h1v1h-1z M3 8h1v1h-1z M5 8h1v1h-1z
settings d: M1 2h10v1h-10z M1 6h10v1h-10z M1 10h10v1h-10z M3 1h2v3h-2z M7 5h2v3h-2z M4 9h2v3h-2z
keypad   d: M1 1h2v2h-2z M5 1h2v2h-2z M9 1h2v2h-2z M1 5h2v2h-2z M5 5h2v2h-2z M9 5h2v2h-2z M1 9h2v2h-2z M5 9h2v2h-2z M9 9h2v2h-2z
```
Status glyphs (7×7 grid): antenna `M3 0h1v7h-1z M0 0h7v1h-7z M1 1h1v1h-1z M5 1h1v1h-1z`, battery `M2 0h3v1h1v6h-5v-6h1z`.
For apps that don't have a pixel icon, use the app's own icon, shrunk down and scaled back up with nearest-neighbour to make it pixelated, inside the themed circle.

## Default app set
Calls, Texts, Contacts, Camera, Music, Maps, Alarm, Calendar, Settings. The user installs apps through Aurora Store, so let any installed app be mapped to a slot.
