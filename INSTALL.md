# Installing 2s launcher

Made for the TTfone TT990 (Android 14) and TT290 (Android 13). It works on other Android 13+ phones too: on keypad phones some keys may behave differently, and touch phones with a tall screen (like the Google Pixel 8a) get a touch layout.

Your current launcher stays installed, so you can switch back at any time (see the end of this guide).

## 1. Get the APK

Download `2s-launcher-<version>.apk` from the [Releases page](https://github.com/naturalparktree/2s-launcher/releases).

- **On the phone:** open the Releases page in the browser and download the APK.
- **From a computer:** download it there, then copy it to the phone's `Download` folder over USB.
  If you have adb set up (see step 5), `adb install 2s-launcher-<version>.apk` does steps 1 and 2 in one go.

## 2. Install it

1. Open the APK from the browser's downloads or the Files app.
2. Android will say that apps from this source aren't allowed. Choose **Settings**, turn on **Allow from this source**, then go back.
3. Choose **Install**.

## 3. Make it your home screen

Press the **Home** key (on a touch phone: go home), pick **2s launcher** and choose **Always**.

If you aren't asked: Settings > Apps > Default apps > Home app > **2s launcher**.

## 4. Allow what it asks for

- **SMS:** shows the number of unread texts on the home screen.
- **Contacts and Phone:** asked for the first time you set up speed dial (Settings `#` > Speed dial). Without Phone, speed dial opens the dialer instead of calling straight away.

Everything else works without these.

## 5. Optional extras

### Notifications on the home screen (no computer needed)

1. Settings > Notifications > **Device & app notifications** > 2s launcher, and turn it on.
2. If the switch is greyed out or says **Restricted setting**: Android blocks this for apps installed from an APK. Go to Settings > Apps > 2s launcher, open the **⋮** menu (top right), choose **Allow restricted settings**, then try step 1 again.

### Restart after updates (no computer needed)

An update closes the launcher. To have it come back by itself: Settings (`#`) > **Update restart**, then allow **Display over other apps** for 2s launcher. On some phones this is a list: find 2s launcher in it.

### Silent mode on touch phones (no computer needed)

The first time you pick Silent (`0` on the keypad), the launcher opens Android's **Do Not Disturb access** page. Allow 2s launcher there, go back and pick Silent again.

### Silent mode, ringtone and TT990 shortcut keys (computer needed, once)

These need permissions that can only be given from a computer with adb.

1. On the phone, turn on developer options: Settings > About phone, then press **Build number** 7 times.
2. Settings > System > Developer options > turn on **USB debugging**.
3. On the computer, install the [Android platform tools](https://developer.android.com/tools/releases/platform-tools) (this includes adb).
4. Connect the phone with USB and allow the computer when the phone asks.
5. Run the lines you want:

```
adb shell cmd notification allow_dnd io.github.naturalparktree.twos
adb shell appops set io.github.naturalparktree.twos WRITE_SETTINGS allow
adb shell pm grant io.github.naturalparktree.twos android.permission.WRITE_SECURE_SETTINGS
adb shell cmd notification allow_listener io.github.naturalparktree.twos/com.tt990.launcher.data.NotifService
```

| Line | What it enables |
|---|---|
| 1 | `0` on the home screen cycles Ring / Vibrate / **Silent** (without it: Ring / Vibrate only). Not needed on touch phones, see above |
| 2 | Settings > Ringtone can change the ringtone |
| 3 | Settings > Keys can change the TT990's three hardware shortcut keys |
| 4 | Notifications on the home screen (the same as the "no computer" steps above) |

You can turn USB debugging off again afterwards. The permissions stay.

## Updating

Download the new APK and install it over the old one, the same way as in steps 1 and 2. Your settings are kept.

To get updates automatically, add `https://github.com/naturalparktree/2s-launcher` to [Obtainium](https://github.com/ImranR98/Obtainium).

## Moving to another phone, or reinstalling

Settings (`#`) > Backup > **Save** writes `Download/2s-launcher-backup.json`: theme, palettes, keys, favorites and speed dial. Copy that file over, install, then Settings > Backup > **Restore** and pick it.

Save asks for a password (typed twice). With one, the file is encrypted (AES-256) and Restore asks for it again. Leave it empty for a plain file. The backup holds your speed-dial names and numbers, and anything in Download can be read by other apps with file access, so a password is a good idea. There is no way to recover a forgotten password.

On the password page: type like a text message (`1` = symbols, `0` = space and 0), Left deletes, `*` switches upper/lower case, OK is done. On touch phones, tap a field and type with the phone's keyboard.

## Switching back to your old launcher

Settings > Apps > Default apps > Home app, and pick your old launcher (on the TT990 it's **Launcher3**, on a Pixel **Pixel Launcher**).

To remove 2s launcher completely, uninstall it after switching back: Settings > Apps > 2s launcher > Uninstall.

## Something doesn't work

- **Notifications stopped showing:** turn Notification access for 2s launcher off and on again (step 5). If they keep going missing, see the next section.
- **A key shows as empty:** its app isn't installed. Pick another one in Settings (`#`) > Keys.
- **Favorites says "No favorites yet":** add apps in Settings (`#`) > Favorites (last page).
- **Two "2s launcher" apps:** one is a debug build (from building the code yourself). Both have the same name; keep one as Home and uninstall the other.
- **Speed dial finds no contacts:** contacts must be in the phone's shared contacts, not only in an app's private storage.

### Notifications go missing (MediaTek phones, including the TT990)

The TT990 has a MediaTek feature called **DuraSpeed**. About 5 minutes after the screen turns off, it force-stops apps running in the background, and that includes the launcher. A force-stopped app gets no notifications until it's opened again, so the notification centre misses them. It can also stop your messaging apps (Signal, WhatsApp...), which then miss messages themselves.

The DuraSpeed screen in Settings doesn't help: on the TT990 its main switch and app switches don't stay saved. Use a computer with adb instead (see step 5):

```
adb shell dumpsys duraspeed addwhitelist io.github.naturalparktree.twos
adb shell dumpsys duraspeed screenoffclean false
```

The first line tells DuraSpeed to leave 2s launcher alone. Add your messaging apps' package names to the same line, for example `org.thoughtcrime.securesms` (Signal) and `com.whatsapp` (WhatsApp). The second line stops the clean-up after the screen turns off.

To check, run `adb shell dumpsys duraspeed config`: `PlatformWhitelist` should list your apps and `ScreenOffClean` should be `false`. These settings may reset when the phone restarts, so check again after a restart and repeat the commands if needed.

Problems and ideas: [open an issue](https://github.com/naturalparktree/2s-launcher/issues).
