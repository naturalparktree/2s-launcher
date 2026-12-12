package com.tt990.launcher

import android.Manifest
import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentValues
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.content.Context
import android.content.IntentFilter
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.ContactsContract.CommonDataKinds.Phone as P
import android.provider.MediaStore
import android.text.format.DateFormat
import android.util.Log
import android.view.KeyEvent
import android.view.WindowInsets
import android.view.WindowInsetsController
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.data.AppSlots
import com.tt990.launcher.data.BackupCrypto
import kotlin.concurrent.thread
import com.tt990.launcher.data.NotifItem
import com.tt990.launcher.data.NotifStore
import com.tt990.launcher.ui.NotifRow
import com.tt990.launcher.data.PhoneStatus
import com.tt990.launcher.theme.CarouselTheme
import com.tt990.launcher.theme.Fonts
import com.tt990.launcher.theme.GlossPalette
import com.tt990.launcher.theme.GlossTheme
import com.tt990.launcher.theme.GreenPalette
import com.tt990.launcher.theme.GreenTheme
import com.tt990.launcher.theme.NeonPalette
import com.tt990.launcher.theme.NeonTheme
import com.tt990.launcher.theme.TeletextPalette
import com.tt990.launcher.theme.TeletextTheme
import com.tt990.launcher.theme.PetPalette
import com.tt990.launcher.theme.PetTheme
import com.tt990.launcher.theme.PixelTheme
import com.tt990.launcher.theme.PixelPalette
import com.tt990.launcher.theme.LcdTheme
import com.tt990.launcher.theme.PixelIcon
import com.tt990.launcher.theme.PixelIcons
import com.tt990.launcher.theme.LcdPalette
import com.tt990.launcher.theme.Y2kPalette
import com.tt990.launcher.theme.Y2kTheme
import com.tt990.launcher.theme.XmasTheme
import com.tt990.launcher.data.Role
import com.tt990.launcher.ui.CarouselView
import com.tt990.launcher.ui.PadKey
import com.tt990.launcher.ui.IdleState
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var view: CarouselView
    private val settings by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private val dialPrefs by lazy { getSharedPreferences("speeddial", MODE_PRIVATE) }

    private lateinit var slots: AppSlots
    private lateinit var status: PhoneStatus

    // ---- looks: theme + palette per theme ----------------------------------------------

    /** One selectable theme with its own palettes; [key] is its palette pref. */
    private class ThemeSlot(val name: String, val key: String, val theme: CarouselTheme,
                            val palettes: List<String>, val setPal: (Int) -> Unit)

    private lateinit var themes: List<ThemeSlot>

    /** [pals] holds the chosen palette of every theme, in [themes] order. */
    /** [tones]: key sound set, an index into KeySounds.NAMES (0 = Off). */
    /** [xmas]: Christmas theme, 0 Auto (Dec 1 to Jan 6) / 1 On / 2 Off. [anim]: animated scenery on/off. */
    /** [batPct]: battery percentage next to the date in the status strip. */
    private data class Look(val theme: Int, val pals: List<Int>, val notif: Boolean, val tones: Int, val xmas: Int = 0, val anim: Boolean = true, val batPct: Boolean = false)

    private lateinit var saved: Look
    /** Non-null while the settings screen is open: the look being previewed. */
    private var pending: Look? = null
    private val look get() = pending ?: saved

    private fun loadLook(): Look {
        // Migrate the old single "palette" index (0-4 Pixel palettes, 5 = LCD).
        if (!settings.contains("theme") && settings.contains("palette")) {
            val old = settings.getInt("palette", 0)
            settings.edit().putInt("theme", if (old >= 5) 1 else 0).putInt("pal_pixel", if (old >= 5) 0 else old).apply()
        }
        return Look(settings.getInt("theme", 0).coerceIn(0, themes.size - 1),
            themes.map { settings.getInt(it.key, 0) }, settings.getBoolean("notif_centre", true),
            settings.getInt("key_tones", 1), settings.getInt("xmas", 0).coerceIn(0, 2),
            settings.getBoolean("animations", true), settings.getBoolean("battery_pct", false))
    }

    private fun saveLook(l: Look) {
        val e = settings.edit().putInt("theme", l.theme).putBoolean("notif_centre", l.notif).putInt("key_tones", l.tones).putInt("xmas", l.xmas).putBoolean("animations", l.anim).putBoolean("battery_pct", l.batPct)
        themes.forEachIndexed { i, t -> e.putInt(t.key, l.pals[i]) }
        e.apply()
        saved = l
    }

    private fun applyLook(l: Look) {
        themes.forEachIndexed { i, t -> t.setPal(Math.floorMod(l.pals[i], t.palettes.size)) }
        view.theme = activeTheme(l)
        view.animations = l.anim
        view.invalidate()
    }

    private lateinit var xmasTheme: XmasTheme

    /** The Christmas theme replaces the chosen one while it's on (Auto: Dec 1 to Jan 6). */
    private fun xmasOn(l: Look) = when (l.xmas) { 1 -> true; 2 -> false; else -> XmasTheme.inSeason(XmasTheme.today()) }
    private fun activeTheme(l: Look): CarouselTheme = if (xmasOn(l)) xmasTheme else themes[l.theme].theme

    /** Debug builds: `adb shell am start -n <pkg>/com.tt990.launcher.MainActivity --es xmas_date 2026-12-24`. */
    private fun readDebugDate(i: Intent?) {
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val d = i?.getStringExtra("xmas_date") ?: return
        XmasTheme.dateOverride = try { java.time.LocalDate.parse(d) } catch (e: Exception) { null }
    }

    private fun paletteOf(l: Look) = Math.floorMod(l.pals[l.theme], themes[l.theme].palettes.size)
    private fun withPalette(l: Look, i: Int): Look {
        val n = themes[l.theme].palettes.size
        return l.copy(pals = l.pals.toMutableList().also { it[l.theme] = Math.floorMod(i, n) })
    }

    /** `*`: next palette of the current theme; saved straight away. */
    private fun nextPalette() {
        val l = withPalette(saved, paletteOf(saved) + 1)
        saveLook(l); applyLook(l)
        view.flash(themes[l.theme].palettes[paletteOf(l)])
    }

    // ---- settings screen -----------------------------------------------------------------
    // Main page: Theme / Palette / Notifications / Ringtone / Keys / Speed dial / Backup.
    // Sub pages: Keys (1-9 + 3 shortcut keys), Speed dial (hold 1-9).
    // Look rows are pending until Save; Cancel restores them. Key, speed-dial, ringtone and
    // backup changes are saved straight away.

    private enum class Page { MAIN, KEYS, DIAL, PASS, FAVS }
    private var page = Page.MAIN

    private var pendingSlots: MutableList<String>? = null
    private var pendingDock: MutableList<String>? = null
    private var pendingDial: MutableList<String>? = null
    /** Backup row: false = Save, true = Restore. */
    private var backupRestore = false
    /** Index being picked: 0-8 keypad, 9-11 shortcut keys, 100-108 speed dial; -1 = none. */
    private var pickIndex = -1

    private fun openSettings() {
        pending = saved
        pendingSlots = slots.slotTokens.toMutableList()
        pendingDock = slots.dockTokens.toMutableList()
        pendingDial = loadDial().toMutableList()
        backupRestore = false
        setPage(Page.MAIN, 0)
        view.mode = CarouselView.Mode.SETTINGS
    }

    private fun setPage(p: Page, sel: Int) {
        page = p
        // Touch phones: the password page types with the system keyboard.
        if (tallScreen) {
            if (p == Page.PASS) view.showKeyboard("", password = true, target = passTarget) else closeKeyboard()
        }
        view.settingsKeysPage = p != Page.MAIN
        view.settingsOk = if (p == Page.PASS) "OK" else "Pick"
        view.settingsLeft = if (p == Page.PASS) "Delete" else ""
        if (p != Page.PASS) { clearPass(); view.settingsHelp = emptyList() }
        view.settingSel = sel
        updateSettingRows()
    }

    /**
     * True when the firmware has hardware shortcut keys (TT990: secure settings first/second/third_shortcut).
     * Without them (TT290) the Shortcut rows are hidden and the idle screen shows the apps on keys 1-3.
     */
    private val hasShortcutKeys by lazy {
        android.provider.Settings.Secure.getString(contentResolver, "first_shortcut") != null
    }

    /** Index of the "Right key" row in key-slot numbering (0-8 keypad, 9-11 shortcut keys). */
    private val RIGHT_KEY = 12

    /** Keys page rows, as key-slot indices: Key 1-9, Right key, then Shortcut 1-3 if the phone has them. */
    private val keyRows: List<Int> get() = (0 until 9) + (if (tallScreen) emptyList() else listOf(RIGHT_KEY)) +
        (if (hasShortcutKeys) (9 until 12).toList() else emptyList())   // touch phones: the right soft key shows Favorites

    private fun keyLabel(i: Int) = when {
        i < 9 -> "Key ${i + 1}"
        i == RIGHT_KEY -> "Right key"
        else -> "Shortcut ${i - 8}"
    }
    private fun keyToken(i: Int) = when {
        i < 9 -> pendingSlots!![i]
        i == RIGHT_KEY -> slots.rightToken
        else -> pendingDock!![i - 9]
    }

    private fun updateSettingRows() {
        when (page) {
            Page.KEYS -> {
                // Shortcut rows only on phones that have the hardware keys.
                view.settingRows = keyRows.map { i -> keyLabel(i) to (slots.entryFor(keyToken(i))?.label ?: "(empty)") }
                return
            }
            Page.DIAL -> {
                view.settingRows = (0 until 9).map { i -> "Hold ${i + 1}" to (dialName(pendingDial!![i]) ?: "(empty)") }
                return
            }
            Page.PASS -> { view.settingRows = passRows(); return }
            Page.FAVS -> {
                view.settingRows = slots.favTokens.mapIndexed { i, t -> "Favorite ${i + 1}" to (slots.entryFor(t)?.label ?: "(not installed)") } +
                    ("Add a favorite" to "+")
                return
            }
            Page.MAIN -> {}
        }
        val l = look
        // OK opens Ringtone / Keys / Speed dial / Backup, and saves on the other rows.
        view.settingsMainOk = if (view.settingSel in 4..7 || view.settingSel >= ROW_RESTART) "Edit" else "Save"
        // Key, speed-dial and backup changes are saved straight away, so only look changes can be cancelled.
        view.settingsMainBack = if (pending != null && pending != saved) "Cancel" else "Back"
        fun v(i: Int, s: String) = if (view.settingSel == i) "<  $s  >" else s
        view.settingRows = listOf(
            "Theme" to v(0, themes[l.theme].name),
            "Palette" to v(1, themes[l.theme].palettes[paletteOf(l)]),
            "Notifications" to v(2, if (l.notif) "On" else "Off"),
            "Key tones" to v(3, com.tt990.launcher.data.KeySounds.NAMES[l.tones.coerceIn(0, com.tt990.launcher.data.KeySounds.NAMES.size - 1)]),
            "Ringtone" to ringtoneTitle(),
            "Keys" to "Edit  >",
            "Speed dial" to "Edit  >",
            "Backup" to v(7, if (backupRestore) "Restore" else "Save"),
            "Christmas" to v(8, XMAS_NAMES[l.xmas]),
            "Animations" to v(9, if (l.anim) "On" else "Off"),
            "Battery %" to v(10, if (l.batPct) "On" else "Off"),
            // Opens Android's "Display over other apps" page; shows whether it's granted.
            "Update restart" to (if (android.provider.Settings.canDrawOverlays(this)) "On  >" else "Off  >"),
            // The right soft key's ring (touch phones, or Right key = Favorites).
            "Favorites" to "Edit  >",
        )
    }

    private fun changeSetting(dir: Int) {
        val l = pending ?: return
        if (view.settingSel == 7) { backupRestore = !backupRestore; updateSettingRows(); return }
        pending = when (view.settingSel) {
            0 -> l.copy(theme = Math.floorMod(l.theme + dir, themes.size))
            1 -> withPalette(l, paletteOf(l) + dir)
            2 -> l.copy(notif = !l.notif)
            3 -> l.copy(tones = Math.floorMod(l.tones + dir, com.tt990.launcher.data.KeySounds.NAMES.size))
            8 -> l.copy(xmas = Math.floorMod(l.xmas + dir, XMAS_NAMES.size))
            9 -> l.copy(anim = !l.anim)
            10 -> l.copy(batPct = !l.batPct)
            else -> return
        }
        applyLook(look); updateSettingRows(); refresh()
        if (view.settingSel == 3) keyTone(KeyEvent.KEYCODE_DPAD_CENTER, preview = true)
    }

    private fun closeSettings(save: Boolean) {
        val l = pending ?: return
        pending = null
        clearPass()
        val newSlots = pendingSlots
        val newDock = pendingDock
        val newDial = pendingDial
        pendingSlots = null; pendingDock = null; pendingDial = null
        var note: String? = if (save) "Saved" else null
        if (save) {
            saveLook(l)
            if (newSlots != null && newDock != null) {
                val dockChanged = newDock != slots.dockTokens
                slots.save(newSlots, newDock)
                if (dockChanged && !writeShortcutKeys()) note = "Shortcut keys need adb"
            }
            if (newDial != null) saveDial(newDial)
        }
        applyLook(saved)
        page = Page.MAIN
        view.settingsKeysPage = false
        view.mode = CarouselView.Mode.IDLE
        refresh()
        note?.let { view.flash(it) }
    }

    /** Points the phone's 3 hardware shortcut keys at the dock apps. Needs WRITE_SECURE_SETTINGS (granted via adb). */
    private fun writeShortcutKeys(): Boolean = if (!hasShortcutKeys) true else try {
        listOf("first_shortcut", "second_shortcut", "third_shortcut").forEachIndexed { i, key ->
            val pkg = slots.entryFor(slots.dockTokens.getOrElse(i) { "" })?.component?.packageName
            if (pkg != null) android.provider.Settings.Secure.putString(contentResolver, key, pkg)
        }
        true
    } catch (e: SecurityException) { false }

    /** Keys on the settings screen. Returns true if used. */
    private fun settingsKey(keyCode: Int, event: KeyEvent): Boolean {
        if (view.mode != CarouselView.Mode.SETTINGS) return false
        if (page == Page.PASS) return passKey(keyCode, event)
        val sub = page != Page.MAIN
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> { view.settingSel = Math.floorMod(view.settingSel - 1, view.settingRows.size); updateSettingRows() }
            KeyEvent.KEYCODE_DPAD_DOWN -> { view.settingSel = Math.floorMod(view.settingSel + 1, view.settingRows.size); updateSettingRows() }
            KeyEvent.KEYCODE_DPAD_LEFT -> if (!sub) changeSetting(-1)
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (!sub) changeSetting(1)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> when {
                page == Page.KEYS -> openPicker(keyRows[view.settingSel])
                page == Page.DIAL -> openDialPicker(view.settingSel)
                page == Page.FAVS -> openFavPicker(view.settingSel)
                view.settingSel == ROW_FAVS -> setPage(Page.FAVS, 0)
                view.settingSel == 4 -> pickRingtone()
                view.settingSel == 5 -> setPage(Page.KEYS, 0)
                view.settingSel == 6 -> setPage(Page.DIAL, 0)
                view.settingSel == 7 -> if (backupRestore) pickRestoreFile() else openPass(restoreRoot = null)
                view.settingSel == ROW_RESTART -> openOverlaySettings()
                else -> closeSettings(save = true)
            }
            KeyEvent.KEYCODE_BACK -> return false   // handled on key up (tracked)
            else -> {}   // swallow other keys (incl. the left soft key) while in settings
        }
        return true
    }

    /** Back (right soft key) in settings: sub page -> main page; main page -> cancel. */
    private fun settingsBack() {
        when (page) {
            Page.KEYS -> setPage(Page.MAIN, 5)
            Page.DIAL -> setPage(Page.MAIN, 6)
            Page.PASS -> if (!passBusy) setPage(Page.MAIN, 7)
            Page.FAVS -> setPage(Page.MAIN, ROW_FAVS)
            Page.MAIN -> closeSettings(save = false)
        }
    }

    // ---- app picker (the ring, used to choose an app for a key) ---------------------------

    private fun noneEntry() = AppEntry(ComponentName(packageName, "none"), "(empty)", null, null)
    private fun isNone(e: AppEntry) = e.component.className == "none" && e.component.packageName == packageName

    private fun openPicker(index: Int) {
        pickIndex = index
        val shortcut = index in 9 until 12
        val torch = slots.entryFor("role:TORCH")!!
        val favs = slots.entryFor("role:FAVORITES")!!
        val apps = slots.allApps()
        // Firmware shortcut keys can only open real apps.
        val list = if (shortcut) apps.filter { it.role != Role.LAUNCHER }
            else (apps + torch + favs).sortedBy { it.label.lowercase() } + noneEntry()
        val current = slots.entryFor(keyToken(index))?.component
        startPicker(list, list.indexOfFirst { it.component == current })
    }

    /** Favorites page: pick the app for favorite [i] ([i] = the count adds one; "(empty)" removes it). */
    private fun openFavPicker(i: Int) {
        pickIndex = FAV_PICK + i
        val torch = slots.entryFor("role:TORCH")!!
        val list = (slots.allApps() + torch).sortedBy { it.label.lowercase() } + noneEntry()
        val current = slots.favTokens.getOrNull(i)?.let { slots.entryFor(it)?.component }
        startPicker(list, list.indexOfFirst { it.component == current })
    }

    private fun startPicker(list: List<AppEntry>, sel: Int) {
        resetSearch()
        closeKeyboard()
        view.picking = true
        view.setRing(list, sel.coerceAtLeast(0))
        view.mode = CarouselView.Mode.MENU
    }

    private fun closePicker(pick: AppEntry?) {
        closeKeyboard()
        val i = pickIndex
        // A pick is saved straight away (like Ringtone and Backup): on page 2 OK opens a row
        // instead of saving, so waiting for Save lost speed-dial and key changes.
        var note: String? = null
        if (pick != null && i >= FAV_PICK) {
            val favs = slots.favTokens.toMutableList()
            val j = i - FAV_PICK
            val token = if (isNone(pick)) "" else slots.tokenFor(pick)
            if (j < favs.size) { if (token.isEmpty()) favs.removeAt(j) else favs[j] = token }
            else if (token.isNotEmpty()) favs += token
            slots.saveFavorites(favs)
            note = "Saved"
        } else if (pick != null && i >= 0) {
            if (i >= 100) {
                pendingDial!![i - 100] = if (isNone(pick)) "" else pick.label + "\t" + pick.component.className
                saveDial(pendingDial!!)
            } else if (i == RIGHT_KEY) {
                slots.saveRight(if (isNone(pick)) "" else slots.tokenFor(pick))
            } else {
                val token = if (isNone(pick)) "" else slots.tokenFor(pick)
                if (i < 9) pendingSlots!![i] = token else pendingDock!![i - 9] = token
                val dockChanged = pendingDock != slots.dockTokens
                slots.save(pendingSlots!!, pendingDock!!)
                if (dockChanged && !writeShortcutKeys()) note = "Shortcut keys need adb"
            }
            note = note ?: "Saved"
        }
        pickIndex = -1
        resetSearch()
        view.picking = false
        view.mode = CarouselView.Mode.SETTINGS
        view.settingsKeysPage = true
        updateSettingRows()
        refresh()
        note?.let { view.flash(it) }
    }

    /** Keys while picking. Returns true if used. */
    private fun pickerKey(keyCode: Int, event: KeyEvent): Boolean {
        if (pickIndex < 0) return false
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> view.navUp()
            KeyEvent.KEYCODE_DPAD_DOWN -> view.navDown()
            KeyEvent.KEYCODE_DPAD_LEFT -> view.navLeft()
            KeyEvent.KEYCODE_DPAD_RIGHT -> view.navRight()
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> closePicker(view.selectedApp)
            KeyEvent.KEYCODE_BACK -> return false   // handled on key up (tracked)
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> if (event.repeatCount == 0) typeKey(keyCode)
            else -> {}
        }
        return true
    }

    // ---- speed dial ----------------------------------------------------------------------
    // Hold 1-9 to call. Stored in prefs "speeddial" as d1..d9 = "name<TAB>number". Empty by default.

    private fun loadDial(): List<String> = (1..9).map { dialPrefs.getString("d$it", "") ?: "" }
    private fun saveDial(d: List<String>) {
        val e = dialPrefs.edit()
        d.forEachIndexed { i, v -> e.putString("d${i + 1}", v) }
        e.apply()
    }
    private fun dialName(v: String) = v.substringBefore('\t').ifEmpty { null }
    private fun dialNumber(v: String) = v.substringAfter('\t', "").ifEmpty { null }

    private var dialPickWaiting = -1

    private fun openDialPicker(index: Int) {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            dialPickWaiting = index
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE), REQ_CONTACTS)
            return
        }
        val contacts = loadContacts()
        if (contacts.isEmpty() && pendingDial!![index].isEmpty()) { view.flash("No contacts found"); return }
        val list = contacts + noneEntry()
        pickIndex = 100 + index
        val cur = dialNumber(pendingDial!![index])
        startPicker(list, list.indexOfFirst { it.component.className == cur })
    }

    /** Every phone number in Contacts, A-Z. A contact with several numbers gets one entry per number. */
    private fun loadContacts(): List<AppEntry> {
        data class Row(val name: String, val number: String, val type: String)
        val rows = ArrayList<Row>()
        try {
            contentResolver.query(P.CONTENT_URI, arrayOf(P.DISPLAY_NAME, P.NUMBER, P.TYPE, P.LABEL),
                null, null, P.DISPLAY_NAME + " COLLATE NOCASE ASC")?.use { c ->
                val seen = HashSet<String>()
                while (c.moveToNext()) {
                    val name = c.getString(0) ?: continue
                    val number = c.getString(1) ?: continue
                    val key = name + "|" + number.filter { it.isDigit() || it == '+' }
                    if (!seen.add(key)) continue
                    val type = P.getTypeLabel(resources, c.getInt(2), c.getString(3)).toString()
                    rows += Row(name, number, type)
                }
            }
        } catch (e: Exception) { Log.w(TAG, "contacts", e) }
        val count = rows.groupingBy { it.name }.eachCount()
        return rows.map { r ->
            val label = if ((count[r.name] ?: 0) > 1) "${r.name} (${r.type})" else r.name
            AppEntry(ComponentName("tel", r.number), label, Role.CONTACTS, null, note = r.number)
        }
    }

    /** Calls the contact on [n] (1-9). Returns false when that key has no contact. */
    private fun speedDial(n: Int): Boolean {
        val v = loadDial()[n - 1]
        val number = dialNumber(v) ?: return false
        val canCall = checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val i = Intent(if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { startActivity(i) } catch (e: Exception) { view.flash("Can't call") }
        return true
    }

    // ---- type to find in the All ring (multi-tap, like texting) -------------------------
    // 5 = J, 5 5 = K, 5 5 5 = L. A different key, or a 1 s pause, moves on to the next letter.
    // 0 types a space. The search clears 2.5 s after the last key.

    private val TAP = mapOf(
        KeyEvent.KEYCODE_2 to "abc2", KeyEvent.KEYCODE_3 to "def3", KeyEvent.KEYCODE_4 to "ghi4",
        KeyEvent.KEYCODE_5 to "jkl5", KeyEvent.KEYCODE_6 to "mno6", KeyEvent.KEYCODE_7 to "pqrs7",
        KeyEvent.KEYCODE_8 to "tuv8", KeyEvent.KEYCODE_9 to "wxyz9", KeyEvent.KEYCODE_0 to " 0",
    )
    private var typed = ""
    private var tapKey = -1
    private var tapTime = 0L
    private val typedReset = Runnable { resetSearch() }

    private fun resetSearch() {
        view.removeCallbacks(typedReset)
        typed = ""; tapKey = -1; view.search = ""
    }

    /** Lower case, accents removed. */
    private fun plain(s: String) = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }

    /** First app whose name starts with [q]; failing that, the first with a word starting with [q]. */
    private fun findTyped(apps: List<AppEntry>, q: String): Int {
        val names = apps.map { plain(it.label) }
        names.indexOfFirst { it.startsWith(q) }.let { if (it >= 0) return it }
        return names.indexOfFirst { n -> n.split(Regex("[^\\p{L}\\p{N}]+")).any { it.startsWith(q.trimStart()) } }
    }

    private fun typeKey(keyCode: Int) {
        val letters = TAP[keyCode] ?: return
        val now = android.os.SystemClock.uptimeMillis()
        typed = if (keyCode == tapKey && now - tapTime < 1000 && typed.isNotEmpty()) {
            val i = letters.indexOf(typed.last())
            typed.dropLast(1) + letters[(i + 1) % letters.length]
        } else typed + letters[0]
        tapKey = keyCode; tapTime = now
        val i = findTyped(view.ringApps, typed)
        view.search = typed.uppercase().replace(' ', '_') + if (i < 0) "?" else ""
        if (i >= 0) view.select(i)
        view.removeCallbacks(typedReset)
        view.postDelayed(typedReset, 2500)
    }

    // ---- backup --------------------------------------------------------------------------
    // Save writes Download/2s-launcher-backup.json (no permission needed). Restore opens the
    // system file picker, so a backup made before a reinstall can be read back.

    private val backupFiles = listOf("settings", "slots", "speeddial")

    private fun backupJson(): String {
        val root = JSONObject().put("app", "2s launcher").put("version", 1)
        for (f in backupFiles) {
            val o = JSONObject()
            for ((k, v) in getSharedPreferences(f, MODE_PRIVATE).all) {
                if (k == KEY_BACKUP_URI) continue
                o.put(k, when (v) {
                    is Int -> JSONObject().put("i", v)
                    is Boolean -> JSONObject().put("b", v)
                    is String -> JSONObject().put("s", v)
                    is Long -> JSONObject().put("l", v)
                    is Float -> JSONObject().put("f", v.toDouble())
                    is Set<*> -> JSONObject().put("set", JSONArray(v.map { it.toString() }))
                    else -> continue
                })
            }
            root.put(f, o)
        }
        return root.toString(2)
    }

    /** Saves the backup; with a [password] it's encrypted (off the UI thread, key derivation is slow). */
    private fun saveBackup(password: CharArray?) {
        // Save the pending settings first so the backup holds what's on screen.
        val l = pending
        if (l != null) {
            saveLook(l)
            slots.save(pendingSlots!!, pendingDock!!)
            saveDial(pendingDial!!)
        }
        val json = backupJson()
        if (password == null) {
            writeBackup(json.toByteArray(), "Saved to Download")
            if (page == Page.PASS) setPage(Page.MAIN, 7)
            return
        }
        passBusy = true
        updateSettingRows()
        thread {
            val t0 = android.os.SystemClock.uptimeMillis()
            val body = try {
                BackupCrypto.encrypt(json.toByteArray(), password)
            } catch (e: Exception) {
                Log.w(TAG, "encrypt", e); null
            } finally {
                password.fill('\u0000')
            }
            if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "encrypt ${android.os.SystemClock.uptimeMillis() - t0} ms")
            runOnUiThread {
                passBusy = false
                if (body == null) view.flash("Backup failed") else writeBackup(body.toByteArray(), "Saved with password")
                if (page == Page.PASS && pending != null) setPage(Page.MAIN, 7)
            }
        }
    }

    /** Writes Download/2s-launcher-backup.json (reusing the file we made last time if it's still there). */
    private fun writeBackup(bytes: ByteArray, done: String) {
        val cr = contentResolver
        fun write(u: Uri) = cr.openOutputStream(u, "wt")!!.use { it.write(bytes) }
        try {
            val old = settings.getString(KEY_BACKUP_URI, null)?.let(Uri::parse)
            try {
                if (old == null) throw IllegalStateException()
                write(old)
            } catch (e: Exception) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "2s-launcher-backup.json")
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val u = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException("insert")
                write(u)
                settings.edit().putString(KEY_BACKUP_URI, u.toString()).apply()
            }
            view.flash(done)
        } catch (e: Exception) {
            Log.w(TAG, "backup", e)
            view.flash("Backup failed")
        }
    }

    private fun pickRestoreFile() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "application/octet-stream", "text/plain"))
        try { startActivityForResult(i, REQ_RESTORE) } catch (e: Exception) { view.flash("No file picker") }
    }

    private fun restoreBackup(uri: Uri) {
        val root = try {
            val text = contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            JSONObject(text)
        } catch (e: Exception) {
            Log.w(TAG, "restore", e)
            view.flash("Can't read backup"); return
        }
        if (root.optString("app") != "2s launcher") { view.flash("Not a 2s backup"); return }
        if (BackupCrypto.isEncrypted(root)) {
            if (pending == null) openSettings()
            openPass(restoreRoot = root)
            return
        }
        applyRestore(root)
    }

    /** Restores a plain (or decrypted) backup and goes back to idle. */
    private fun applyRestore(root: JSONObject) {
        try {
            if (root.optString("app") != "2s launcher" || BackupCrypto.isEncrypted(root)) { view.flash("Not a 2s backup"); return }
            val keepUri = settings.getString(KEY_BACKUP_URI, null)
            for (f in backupFiles) {
                val o = root.optJSONObject(f) ?: continue
                val e = getSharedPreferences(f, MODE_PRIVATE).edit().clear()
                for (k in o.keys()) {
                    val v = o.getJSONObject(k)
                    when {
                        v.has("i") -> e.putInt(k, v.getInt("i"))
                        v.has("b") -> e.putBoolean(k, v.getBoolean("b"))
                        v.has("s") -> e.putString(k, v.getString("s"))
                        v.has("l") -> e.putLong(k, v.getLong("l"))
                        v.has("f") -> e.putFloat(k, v.getDouble("f").toFloat())
                        v.has("set") -> e.putStringSet(k, v.getJSONArray("set").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() })
                    }
                }
                if (f == "settings" && keepUri != null) e.putString(KEY_BACKUP_URI, keepUri)
                e.commit()
            }
        } catch (e: Exception) {
            Log.w(TAG, "restore", e)
            view.flash("Can't read backup"); return
        }
        pending = null; pendingSlots = null; pendingDock = null; pendingDial = null
        clearPass()
        pickIndex = -1; view.picking = false
        page = Page.MAIN; view.settingsKeysPage = false
        saved = loadLook()
        applyLook(saved)
        slots.load()
        writeShortcutKeys()
        view.mode = CarouselView.Mode.IDLE
        refresh()
        view.flash("Restored")
    }

    // ---- backup password page ------------------------------------------------------------
    // Multi-tap like texting (1 = symbols, 0 = space/0), Left deletes, * switches case, OK is done.
    // Saving asks twice; empty = plain backup. Restoring an encrypted file asks once.
    // Key tones on this page are all the same sound, so they don't give the digits away.

    private val PASS_TAP = TAP + (KeyEvent.KEYCODE_1 to ".,?!-_@1")
    /** Non-null while asking for the password of this encrypted backup. */
    private var passRestore: JSONObject? = null
    private val passText = arrayOf(StringBuilder(), StringBuilder())
    private var passTapKey = -1
    private var passTapTime = 0L
    private var passBusy = false
    private val passMask = Runnable { passTapKey = -1; if (page == Page.PASS) updateSettingRows() }

    private val passFields get() = if (passRestore != null) 1 else 2

    private fun openPass(restoreRoot: JSONObject?) {
        clearPass()
        passRestore = restoreRoot
        setPage(Page.PASS, 0)
    }

    private fun clearPass() {
        view.removeCallbacks(passMask)
        passText.forEach { sb -> for (i in sb.indices) sb.setCharAt(i, '\u0000'); sb.setLength(0) }
        passRestore = null
        passTapKey = -1
    }

    private fun passRows(): List<Pair<String, String>> {
        fun field(i: Int): String {
            if (passBusy) return if (i == 0) "Please wait..." else ""
            val t = passText[i]
            val sel = view.settingSel == i
            if (t.isEmpty()) return if (sel) "_" else "(empty)"
            val showLast = sel && passTapKey >= 0
            val masked = "*".repeat(t.length - if (showLast) 1 else 0) + if (showLast) t.last().toString() else ""
            return masked + if (sel) "_" else ""
        }
        val save = passRestore == null
        view.settingsHelp = if (tallScreen) {
            if (save) listOf("Tap a field to type", "Leave empty for no password") else listOf("Password of this backup")
        } else if (save) listOf(
            "Type like a text message",
            if (tallScreen) "Delete removes a letter" else "Left key deletes",
            if (tallScreen) "* changes case" else "Star key changes case",
            "Leave empty for no password",
        ) else listOf(
            "Password of this backup",
            if (tallScreen) "Delete removes a letter" else "Left key deletes",
            if (tallScreen) "* changes case" else "Star key changes case",
        )
        return buildList {
            add("Password" to field(0))
            if (save) add("Repeat password" to field(1))
        }
    }

    private fun passKey(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) return false   // handled on key up (tracked)
        if (passBusy) return true
        val t = passText[view.settingSel.coerceIn(0, passFields - 1)]
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                view.settingSel = Math.floorMod(view.settingSel + if (keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1, passFields)
                passTapKey = -1
            }
            // D-pad Left or the left soft key ("Delete") removes the last character.
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_SOFT_LEFT -> { if (t.isNotEmpty()) t.setLength(t.length - 1); passTapKey = -1 }
            KeyEvent.KEYCODE_STAR -> if (t.isNotEmpty()) {
                val c = t.last()
                t.setCharAt(t.length - 1, if (c.isUpperCase()) c.lowercaseChar() else c.uppercaseChar())
            }
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> if (event.repeatCount == 0) passType(t, keyCode)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { passDone(); return true }
            else -> {}
        }
        updateSettingRows()
        return true
    }

    private fun passType(t: StringBuilder, keyCode: Int) {
        val letters = PASS_TAP[keyCode] ?: return
        val now = android.os.SystemClock.uptimeMillis()
        if (keyCode == passTapKey && now - passTapTime < 1000 && t.isNotEmpty()) {
            val last = t.last()
            val next = letters[(letters.indexOf(last.lowercaseChar()) + 1) % letters.length]
            t.setCharAt(t.length - 1, if (last.isUpperCase()) next.uppercaseChar() else next)
        } else if (t.length < 64) {
            t.append(letters[0])
        }
        passTapKey = keyCode; passTapTime = now
        view.removeCallbacks(passMask)
        view.postDelayed(passMask, 1000)
    }

    private fun passChars(i: Int) = CharArray(passText[i].length) { passText[i][it] }

    private fun passDone() {
        val root = passRestore
        if (root == null) {
            val a = passText[0]; val b = passText[1]
            if (!a.contentEquals(b)) {
                b.setLength(0); view.settingSel = 1; updateSettingRows()
                view.flash("Passwords differ")
                return
            }
            saveBackup(if (a.isEmpty()) null else passChars(0))
            return
        }
        if (passText[0].isEmpty()) { view.flash("Type the password"); return }
        val pw = passChars(0)
        passBusy = true
        updateSettingRows()
        thread {
            val result: Any? = try {
                JSONObject(BackupCrypto.decrypt(root, pw).decodeToString())
            } catch (e: BackupCrypto.WrongPassword) {
                e
            } catch (e: Exception) {
                Log.w(TAG, "decrypt", e); null
            } finally {
                pw.fill('\u0000')
            }
            runOnUiThread {
                passBusy = false
                when (result) {
                    is JSONObject -> applyRestore(result)
                    is BackupCrypto.WrongPassword -> {
                        passText[0].setLength(0); passTapKey = -1
                        if (page == Page.PASS) updateSettingRows()
                        view.flash("Wrong password")
                    }
                    else -> { if (page == Page.PASS) setPage(Page.MAIN, 7); view.flash("Can't read backup") }
                }
            }
        }
    }

    // ---- key tones -------------------------------------------------------------------------
    // Played for keys that reach the launcher (Call/End never do). Silent in Vibrate/Silent mode;
    // loudness follows the system volume. Sounds are synthesised in KeySounds.

    private lateinit var sounds: com.tt990.launcher.data.KeySounds

    private fun keyTone(keyCode: Int, preview: Boolean = false) {
        if (audio.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL) return
        sounds.play(look.tones, keyCode, whenReady = preview)
    }

    override fun onDestroy() {
        sounds.release()
        super.onDestroy()
    }

    // ---- ringer mode & ringtone -------------------------------------------------------------

    private val audio by lazy { getSystemService(android.media.AudioManager::class.java) }

    private fun ringIcon() = when (audio.ringerMode) {
        android.media.AudioManager.RINGER_MODE_SILENT -> PixelIcons.mute
        android.media.AudioManager.RINGER_MODE_VIBRATE -> PixelIcons.vibrate
        else -> PixelIcons.bell
    }

    /** `0` on the home screen: Ring -> Vibrate -> Silent -> Ring. */
    private fun cycleRinger() {
        val am = audio
        val next = when (am.ringerMode) {
            android.media.AudioManager.RINGER_MODE_NORMAL -> android.media.AudioManager.RINGER_MODE_VIBRATE
            android.media.AudioManager.RINGER_MODE_VIBRATE -> android.media.AudioManager.RINGER_MODE_SILENT
            else -> android.media.AudioManager.RINGER_MODE_NORMAL
        }
        try {
            am.ringerMode = next
        } catch (e: SecurityException) {
            // Going into or out of Silent needs "Do Not Disturb access". Try Ring instead (this can
            // fail too when the phone is already Silent), and on touch phones open the access page.
            try { am.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL } catch (e2: SecurityException) {}
            view.flash("Silent needs DND access")
            if (tallScreen) try {
                startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            } catch (e3: Exception) {}
            refresh(); return
        }
        view.flash(when (next) {
            android.media.AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            android.media.AudioManager.RINGER_MODE_SILENT -> "Silent"
            else -> "Ring"
        })
        refresh()
    }

    private fun ringtoneTitle(): String = try {
        val uri = android.media.RingtoneManager.getActualDefaultRingtoneUri(this, android.media.RingtoneManager.TYPE_RINGTONE)
        if (uri == null) "None" else android.media.RingtoneManager.getRingtone(this, uri)?.getTitle(this) ?: "?"
    } catch (e: Exception) { "?" }

    /** Opens the system ringtone list. The choice applies straight away (not part of Save). */
    /**
     * Settings > Update restart: Android's "Display over other apps" page for this app. With it
     * granted, UpdateReceiver may start the launcher again after an update (see there).
     */
    private fun openOverlaySettings() {
        try {
            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            view.flash("Not available")
        }
    }

    private fun pickRingtone() {
        val current = android.media.RingtoneManager.getActualDefaultRingtoneUri(this, android.media.RingtoneManager.TYPE_RINGTONE)
        val i = Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_RINGTONE)
            .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current)
            .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, false)
            .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, "Ringtone")
        try { startActivityForResult(i, REQ_RINGTONE) } catch (e: Exception) { view.flash("No ringtone list") }
    }

    @Deprecated("Activity result API not used; plain Activity.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        if (requestCode == REQ_RESTORE) { data?.data?.let(::restoreBackup); return }
        if (requestCode != REQ_RINGTONE) return
        val uri: Uri? = data?.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        if (uri == null) return
        if (!android.provider.Settings.System.canWrite(this)) { view.flash("Ringtone needs adb grant"); return }
        android.media.RingtoneManager.setActualDefaultRingtoneUri(this, android.media.RingtoneManager.TYPE_RINGTONE, uri)
        updateSettingRows()
        view.flash(ringtoneTitle())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val fonts = Fonts(this)
        val pixel = PixelTheme(fonts)
        val lcd = LcdTheme(fonts)
        val gloss = GlossTheme(fonts)
        val y2k = Y2kTheme(fonts)
        val green = GreenTheme(fonts)
        val neon = NeonTheme(fonts)
        val ttx = TeletextTheme(fonts)
        val pet = PetTheme(fonts)
        xmasTheme = XmasTheme(fonts)
        readDebugDate(intent)
        themes = listOf(
            ThemeSlot("Pixel", "pal_pixel", pixel, PixelPalette.ALL.map { it.name }) { pixel.pal = PixelPalette.ALL[it] },
            ThemeSlot("LCD", "pal_lcd", lcd, LcdPalette.ALL.map { it.name }) { lcd.pal = LcdPalette.ALL[it] },
            ThemeSlot("Gloss", "pal_gloss", gloss, GlossPalette.ALL.map { it.name }) { gloss.pal = GlossPalette.ALL[it] },
            ThemeSlot("Y2K", "pal_y2k", y2k, Y2kPalette.ALL.map { it.name }) { y2k.pal = Y2kPalette.ALL[it] },
            ThemeSlot("Handheld", "pal_green", green, GreenPalette.ALL.map { it.name }) { green.pal = GreenPalette.ALL[it] },
            ThemeSlot("Neon", "pal_neon", neon, NeonPalette.ALL.map { it.name }) { neon.pal = NeonPalette.ALL[it] },
            ThemeSlot("Teletext", "pal_ttx", ttx, TeletextPalette.ALL.map { it.name }) { ttx.pal = TeletextPalette.ALL[it] },
            ThemeSlot("Pocket Pet", "pal_pet", pet, PetPalette.ALL.map { it.name }) { pet.pal = PetPalette.ALL[it] },
        )
        view = CarouselView(this, pixel)
        sounds = com.tt990.launcher.data.KeySounds(this)
        saved = loadLook()
        sounds.prepare(saved.tones)
        applyLook(saved)
        if (tallScreen) {
            // Tall phones keep the navigation bar (Home / Back gestures): draw edge to edge, up to the
            // camera cutout, and leave room for the bar at the bottom.
            window.setDecorFitsSystemWindows(false)
            val root = android.widget.FrameLayout(this)
            root.addView(view)
            view.forceTall = true
            root.setOnApplyWindowInsetsListener { v, insets ->
                // Room for the navigation bar, or for the keyboard when it is up.
                val nav = insets.getInsets(WindowInsets.Type.navigationBars()).bottom
                val kb = insets.getInsets(WindowInsets.Type.ime()).bottom
                v.setPadding(0, 0, 0, maxOf(nav, kb))
                val shown = insets.isVisible(WindowInsets.Type.ime())
                if (imeShown && !shown) view.keyboardClosed()
                imeShown = shown
                insets
            }
            setContentView(root)
        } else setContentView(view)
        view.onTouchKey = ::touchKey
        view.onRowTap = ::touchRow
        view.onNotifTap = ::touchNotif
        view.onPage = ::touchPage
        slots = AppSlots(this)
        status = PhoneStatus(this) { refresh() }
        getSystemService(CameraManager::class.java)?.registerTorchCallback(torchCallback, null)
        registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) = showIdle()
        }, IntentFilter(Intent.ACTION_SCREEN_OFF))

        if (savedInstanceState == null && !status.hasSmsPermission()) {
            requestPermissions(arrayOf(Manifest.permission.READ_SMS), REQ_SMS)
        }
    }

    override fun onStart() {
        super.onStart()
        hideSystemBars()
        if (view.mode == CarouselView.Mode.SETTINGS && page == Page.MAIN) updateSettingRows()   // e.g. back from the overlay page
        slots.load()
        if (view.mode == CarouselView.Mode.MENU && pickIndex < 0) {
            if (favRing) showFavorites(keep = view.selectedApp?.component) else showRing(keep = view.selectedApp?.component)
        }
        status.start()
        NotifStore.addListener(notifListener)
        NotifStore.ensureBound(this)
        refresh()
    }

    override fun onStop() {
        super.onStop()
        status.stop()
        NotifStore.removeListener(notifListener)
        notifFocus = -1
    }

    // ---- notification centre -------------------------------------------------------------

    private val notifListener: () -> Unit = { refresh() }
    private var notifFocus = -1
    private var notifItems: List<NotifItem> = emptyList()

    private val notifCentreOn: Boolean
        get() = look.notif

    private fun notifTime(t: Long, is24: Boolean): String {
        val now = java.util.Calendar.getInstance()
        val then = java.util.Calendar.getInstance().apply { timeInMillis = t }
        val sameDay = now.get(java.util.Calendar.YEAR) == then.get(java.util.Calendar.YEAR) &&
            now.get(java.util.Calendar.DAY_OF_YEAR) == then.get(java.util.Calendar.DAY_OF_YEAR)
        return if (sameDay) DateFormat.format(if (is24) "H:mm" else "h:mm", t).toString()
        else DateFormat.format("MMM d", t).toString()
    }

    private fun openNotif(item: NotifItem) {
        val pi = item.contentIntent
        try {
            if (pi != null) {
                // Android 14 blocks background starts from a PendingIntent unless allowed;
                // Android 13 (TT290) allows them by default and lacks this call.
                val opts = if (android.os.Build.VERSION.SDK_INT >= 34)
                    ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()
                else null
                pi.send(this, 0, null, null, null, null, opts)
            } else {
                packageManager.getLaunchIntentForPackage(item.packageName)?.let {
                    startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            if (item.autoCancel) NotifStore.dismiss(item)
        } catch (e: Exception) {
            view.flash("Can't open this")
        }
        notifFocus = -1
    }

    /** Handles idle-screen keys for the notification centre. Returns true if used. */
    private fun notifKey(keyCode: Int): Boolean {
        if (view.mode != CarouselView.Mode.IDLE || notifItems.isEmpty()) return false
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_DOWN -> notifFocus = (notifFocus + 1).coerceAtMost(notifItems.size - 1)
            KeyEvent.KEYCODE_DPAD_UP -> notifFocus = (notifFocus - 1).coerceAtLeast(-1)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                val item = notifItems.getOrNull(notifFocus) ?: return false
                openNotif(item)
            }
            KeyEvent.KEYCODE_0 -> {
                val item = notifItems.getOrNull(notifFocus) ?: return false
                if (item.clearable) NotifStore.dismiss(item) else view.flash("Can't clear this one")
            }
            else -> return false
        }
        refresh()
        return true
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == REQ_SMS && status.hasSmsPermission()) {
            status.stop(); status.start(); refresh()
        }
        if (requestCode == REQ_CONTACTS) {
            val i = dialPickWaiting
            dialPickWaiting = -1
            if (i < 0 || pendingDial == null) return
            if (checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) openDialPicker(i)
            else view.flash("Needs Contacts access")
        }
    }

    private var imeShown = false

    /** Tall touch phones (Pixel): keep the navigation bar for the Home / Back gestures. */
    private val tallScreen by lazy { resources.displayMetrics.let { it.heightPixels >= it.widthPixels * 1.8f } }

    private fun hideSystemBars() {
        window.insetsController?.let {
            it.hide(if (tallScreen) WindowInsets.Type.statusBars() else WindowInsets.Type.systemBars())
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun statusIcons(): List<PixelIcon> = buildList {
        add(ringIcon())
        if (status.wifi) add(PixelIcons.wifi)
        if (status.bluetooth) add(PixelIcons.bluetooth)
        if (status.plugged) add(PixelIcons.bolt)
        add(PixelIcons.batteryLevel(status.batteryPct))
    }

    private fun refresh() {
        // Auto Christmas switches on/off at midnight.
        if (view.mode != CarouselView.Mode.SETTINGS) activeTheme(look).let { if (view.theme !== it) view.theme = it }
        val now = Date()
        val is24 = DateFormat.is24HourFormat(this)
        val loc = Locale.getDefault()
        val time = DateFormat.format(if (is24) "H:mm" else "h:mm", now).toString()
        val ampm = DateFormat.format("a", now).toString().lowercase(loc)
        val dateTime = (if (look.batPct) "${status.batteryPct}%  " else "") +
            DateFormat.format("MMM d, ", now).toString() + time + (if (is24) "" else " $ampm")
        val weekday = DateFormat.format("EEEE", now).toString()
        val unread = status.unreadTexts
        val hint = when {
            unread == 1 -> "1 new text"
            unread > 1 -> "$unread new texts"
            tallScreen -> "Tap Jump for apps"
            else -> "Press Jump for apps"
        }
        notifItems = if (notifCentreOn) NotifStore.items else emptyList()
        if (notifFocus >= notifItems.size) notifFocus = notifItems.size - 1
        val rows = notifItems.map {
            NotifRow(slots.entryForPackage(it.packageName), it.title, it.text, notifTime(it.time, is24))
        }
        view.idle = IdleState(
            time = time,
            weekday = weekday,
            dateTime = dateTime,
            carrier = status.carrier,
            signalBars = status.signalBars,
            batteryBars = status.batteryBars,
            hint = hint,
            // Phones without shortcut keys (TT290): the idle apps are the apps on keys 1-3.
            dock = if (hasShortcutKeys) pendingDock?.mapNotNull { slots.entryFor(it) } ?: slots.dock
                else (pendingSlots ?: slots.slotTokens).take(3).mapNotNull { slots.entryFor(it) },
            notifs = rows,
            notifFocus = notifFocus,
            rightKey = if (tallScreen) "Favorites" else slots.rightKey?.shortLabel ?: "",
            icons = statusIcons(),
            shortDate = DateFormat.format("EEE d", now).toString(),
            unread = unread,
            keyApps = slots.keySlots.take(8),
            pad = if (tallScreen) padKeys() else emptyList(),
        )
    }

    // ---- touch (tall screens such as the Pixel 8a; the TTfones use keys only) --------------

    /** The touch keypad: keys 1-9 with their apps, then * (palette), 0 (ringer) and # (settings). */
    private fun padKeys(): List<PadKey> = buildList {
        fun short(s: String) = if (s.length > 9) s.take(8).trimEnd() + "." else s
        for (i in 0 until 9) {
            val app = slots.keySlots.getOrNull(i)
            add(PadKey(KeyEvent.KEYCODE_1 + i, if (app == null) "${i + 1}" else "${i + 1} ${short(app.shortLabel)}", app))
        }
        add(PadKey(KeyEvent.KEYCODE_STAR, "* Palette", AppEntry(ComponentName(packageName, "palette"), "Palette", Role.PALETTE, null)))
        add(PadKey(KeyEvent.KEYCODE_0, "0 ${ringerName()}", AppEntry(ComponentName(packageName, "ringer"), "Ringer", Role.RINGER, null)))
        add(PadKey(KeyEvent.KEYCODE_POUND, "# Setup", AppEntry(ComponentName(packageName, "settings"), "2s settings", Role.LAUNCHER, null)))
    }

    private fun ringerName() = when (audio.ringerMode) {
        android.media.AudioManager.RINGER_MODE_SILENT -> "Silent"
        android.media.AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
        else -> "Ring"
    }

    /** A tap (or hold) on the keypad, a soft key or the app panel acts like the same key press. */
    private fun touchKey(code: Int, long: Boolean) {
        val idle = view.mode == CarouselView.Mode.IDLE
        if (long) {
            if (idle && code in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 && !speedDial(code - KeyEvent.KEYCODE_0))
                view.flash("No speed dial on ${code - KeyEvent.KEYCODE_0}")
            return
        }
        // The app ring's left soft key: Find opens the keyboard to search, Hide closes it.
        if (view.mode == CarouselView.Mode.MENU && code == KeyEvent.KEYCODE_MENU) {
            keyTone(code)
            if (view.typing) { closeKeyboard(); resetSearch() }
            else { view.typing = true; view.showKeyboard(typed, password = false, target = searchTarget) }
            return
        }
        when {
            code == KeyEvent.KEYCODE_BACK -> { keyTone(code); rightSoft() }
            idle && code in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> {
                keyTone(code)
                slots.keySlots.getOrNull(code - KeyEvent.KEYCODE_1)?.let(::launch) ?: view.flash("Key ${code - KeyEvent.KEYCODE_0} is empty")
            }
            else -> onKeyDown(code, KeyEvent(KeyEvent.ACTION_DOWN, code))
        }
    }

    /** Keyboard search in the ring: the whole typed text, matched like the keypad search. Enter opens. */
    private val searchTarget = object : CarouselView.ImeTarget {
        override fun onImeText(text: String) {
            typed = plain(text)
            view.removeCallbacks(typedReset)
            if (typed.isEmpty()) { view.search = ""; return }
            val i = findTyped(view.ringApps, typed)
            view.search = text.uppercase() + if (i < 0) "?" else ""
            if (i >= 0) view.select(i)
        }
        override fun onImeDone() = touchKey(KeyEvent.KEYCODE_DPAD_CENTER, false)
    }

    /** Keyboard on the password page: types into the selected field. Enter = OK. */
    private val passTarget = object : CarouselView.ImeTarget {
        override fun onImeText(text: String) {
            val t = passText.getOrNull(view.settingSel) ?: return
            t.setLength(0); t.append(text); passTapKey = -1
            updateSettingRows()
        }
        override fun onImeDone() = passDone()
    }

    private fun closeKeyboard() { view.hideKeyboard(); view.typing = false }

    /** Settings by touch: the previous / next page of rows (the page arrows or a swipe). */
    private fun touchPage(dir: Int) {
        if (view.mode != CarouselView.Mode.SETTINGS || page != Page.MAIN) return
        val per = CarouselView.SETTINGS_PER_PAGE
        val pages = (view.settingRows.size + per - 1) / per
        keyTone(KeyEvent.KEYCODE_DPAD_DOWN)
        view.settingSel = Math.floorMod(view.settingSel / per + dir, pages) * per
        updateSettingRows()
    }

    /** A tap on a settings row selects it; a tap on the selected row changes it (left / right half) or opens it. */
    private fun touchRow(i: Int, x: Float) {
        if (view.mode != CarouselView.Mode.SETTINGS) return
        if (page == Page.PASS) {   // pick a field and type into it; OK is the soft key
            view.settingSel = i; updateSettingRows()
            passText.getOrNull(i)?.let { view.showKeyboard(it.toString(), password = true, target = passTarget) }
            return
        }
        if (view.settingSel != i) {
            keyTone(KeyEvent.KEYCODE_DPAD_DOWN)
            view.settingSel = i
            updateSettingRows()
            return
        }
        val opens = page != Page.MAIN || i in 4..6 || i >= ROW_RESTART
        val code = when {
            opens -> KeyEvent.KEYCODE_DPAD_CENTER
            // The value sits on the right as "< value >": its far end steps forward, the rest of it back.
            x in 0.55f..0.85f -> KeyEvent.KEYCODE_DPAD_LEFT
            else -> KeyEvent.KEYCODE_DPAD_RIGHT
        }
        onKeyDown(code, KeyEvent(KeyEvent.ACTION_DOWN, code))
    }

    private fun touchNotif(i: Int) {
        val item = notifItems.getOrNull(i) ?: return
        keyTone(KeyEvent.KEYCODE_DPAD_CENTER)
        openNotif(item)
        refresh()
    }

    // ---- keys ----------------------------------------------------------------------------
    // Call / End keys are never handled here, so calls always behave normally.
    // TT990: left soft = MENU, right soft = BACK, OK = DPAD_CENTER. TT290: the same, but OK = ENTER.
    // Right soft (Back) is Back everywhere, as in other apps; left soft only opens Apps on idle.
    // 1-9: a short press opens the key's app (on release); holding calls its speed-dial contact.
    // In the All ring, 2-9 type a T9 search instead.

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // On the password page keys are never logged, and every typing key plays the same tone.
        val secret = view.mode == CarouselView.Mode.SETTINGS && page == Page.PASS
        // Off by default. Debug: adb shell setprop log.tag.TT990 DEBUG
        if (!secret && Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "key down $keyCode ${KeyEvent.keyCodeToString(keyCode)} r=${event.repeatCount}")
        val menu = view.mode == CarouselView.Mode.MENU
        val typing = keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 || keyCode == KeyEvent.KEYCODE_STAR
        if (event.repeatCount == 0) keyTone(if (secret && typing) KeyEvent.KEYCODE_DPAD_CENTER else keyCode)
        if (pickerKey(keyCode, event)) return true
        if (settingsKey(keyCode, event)) return true
        if (notifKey(keyCode)) return true
        if (keyCode == KeyEvent.KEYCODE_STAR) { nextPalette(); return true }
        if (keyCode == KeyEvent.KEYCODE_POUND) { openSettings(); return true }
        if (keyCode == KeyEvent.KEYCODE_0 && menu) { if (event.repeatCount == 0) typeKey(keyCode); return true }
        if (keyCode == KeyEvent.KEYCODE_0 && !menu) { cycleRinger(); return true }
        when (keyCode) {
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_SOFT_LEFT -> {
                if (!menu) showRing()
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (!menu) showRing() else view.selectedApp?.let(::launch)
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP -> { if (menu) view.navUp(); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { if (menu) view.navDown(); return true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { if (menu) view.navLeft(); return true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { if (menu) view.navRight(); return true }
            KeyEvent.KEYCODE_SOFT_RIGHT -> { rightSoft(); return true }
            in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> {
                if (menu) {
                    if (event.repeatCount == 0) typeKey(keyCode)
                    return true
                }
                if (event.repeatCount == 0) event.startTracking()
                return true
            }
            // Track BACK so one pressed in another app (to come home) doesn't also act on release.
            KeyEvent.KEYCODE_BACK -> { event.startTracking(); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9) {
            return speedDial(keyCode - KeyEvent.KEYCODE_0)
        }
        return super.onKeyLongPress(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Touch phones: the Back gesture on the home screen does nothing (the right key app is a tap away).
            val idleTouch = view.touch && view.mode == CarouselView.Mode.IDLE && notifFocus == -1 && pickIndex < 0
            if (event.isTracking && !event.isCanceled && !idleTouch) rightSoft()
            return true
        }
        if (keyCode in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9) {
            if (event.isTracking && !event.isCanceled) {
                slots.keySlots.getOrNull(keyCode - KeyEvent.KEYCODE_1)?.let(::launch)
            }
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    /**
     * Back (right soft key): picker -> keys page, settings -> back a page, menu -> idle.
     * On idle: clears a selected notification, otherwise opens the "Right key" app (Settings > Keys).
     */
    private fun rightSoft() {
        if (pickIndex >= 0) closePicker(null)
        else if (view.mode == CarouselView.Mode.SETTINGS) settingsBack()
        else if (view.mode == CarouselView.Mode.MENU) showIdle()
        else if (notifFocus != -1) { notifFocus = -1; refresh() }
        else if (tallScreen) showFavorites()
        else slots.rightKey?.let(::launch)
    }

    /** True while the ring shows only the favorites (right soft key). */
    private var favRing = false

    /** The favorite apps as a ring (Settings > Favorites): the right soft key on touch phones, or any key set to Favorites. */
    private fun showFavorites(keep: ComponentName? = null) {
        val favs = slots.favorites
        if (favs.isEmpty()) { view.flash("No favorites yet"); return }
        resetSearch()
        closeKeyboard()
        favRing = true
        view.setRing(favs, favs.indexOfFirst { it.component == keep }.coerceAtLeast(0))
        view.mode = CarouselView.Mode.MENU
    }

    /** The app ring (every app, A-Z). */
    private fun showRing(keep: ComponentName? = null) {
        favRing = false
        resetSearch()
        closeKeyboard()
        val list = slots.allApps()
        view.setRing(list, list.indexOfFirst { it.component == keep }.coerceAtLeast(0))
        view.mode = CarouselView.Mode.MENU
    }

    private fun showIdle() {
        resetSearch()
        closeKeyboard()
        if (pickIndex >= 0) { pickIndex = -1; view.picking = false }
        if (pending != null) { closeSettings(save = false); return }
        view.mode = CarouselView.Mode.IDLE
        if (notifFocus != -1) { notifFocus = -1; refresh() }
    }

    // ---- torch ---------------------------------------------------------------------------

    private var torchOn = false
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId()) torchOn = enabled
        }
    }

    private fun torchCameraId(): String? {
        val cm = getSystemService(CameraManager::class.java) ?: return null
        return cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }

    private fun toggleTorch() {
        val cm = getSystemService(CameraManager::class.java) ?: return
        val id = torchCameraId() ?: run { view.flash("No torch"); return }
        try { cm.setTorchMode(id, !torchOn); torchOn = !torchOn } catch (e: Exception) {
            view.flash("Torch unavailable")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readDebugDate(intent); refresh()
        // Home pressed while we're already home: back to idle.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) showIdle()
    }

    private fun launch(app: AppEntry) {
        try {
            if (app.isTorch) { toggleTorch(); return }
            if (app.role == Role.LAUNCHER) { openSettings(); return }
            if (app.role == Role.FAVORITES) { showFavorites(); return }
            startActivity(slots.launchIntent(app))
        } catch (e: ActivityNotFoundException) {
            view.flash("Can't open ${app.label}")
        } catch (e: SecurityException) {
            view.flash("Can't open ${app.label}")
        }
    }

    companion object {
        private const val TAG = "TT990"
        private const val REQ_SMS = 1
        /** Settings row "Update restart". */
        private const val ROW_RESTART = 11
        /** Settings row "Favorites" (after Update restart). */
        private const val ROW_FAVS = 12
        /** pickIndex base for the favorites page. */
        private const val FAV_PICK = 200
        private const val REQ_RINGTONE = 2
        private const val REQ_RESTORE = 3
        private const val REQ_CONTACTS = 4
        private const val KEY_BACKUP_URI = "backup_uri"
        private val XMAS_NAMES = listOf("Auto", "On", "Off")
    }
}
