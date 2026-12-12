package com.tt990.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony

/** The built-in roles. Each has a pixel icon, a short label and a colour slot in the theme. */
enum class Role(val label: String, val tagline: String) {
    PHONE("Call", "Start dialing!"), TEXT("Text", "Send a text!"), CONTACTS("Contacts", "Find a friend!"),
    CAMERA("Camera", "Say cheese!"), MUSIC("Music", "Press play!"), MAPS("Maps", "Find your way!"),
    ALARM("Alarm", "Rise and shine!"), CALENDAR("Calendar", "What's on?"), SETTINGS("Settings", "Tweak it!"),
    /** Not an app: toggles the flashlight. */
    TORCH("Torch", "Let there be light!"),
    /** Not an app: opens 2s launcher's own settings. */
    LAUNCHER("2s settings", "Make it yours!"),
    /** Not an app: the * key on the touch keypad (next palette). */
    PALETTE("Palette", "New colours!"),
    /** Not an app: the 0 key on the touch keypad (Ring / Vibrate / Silent). */
    RINGER("Ringer", "Ring, buzz or hush!"),
    /** Not an app: opens the favorites ring (Settings > Favorites). */
    FAVORITES("Favorites", "Your top picks!"),
}

/** One app in the ring / pinned slots. [role] is set when it's the default app for a role. */
class AppEntry(
    val component: ComponentName,
    val label: String,
    val role: Role?,
    val icon: Drawable?,
    /** Extra line shown in the picker (e.g. a phone number). */
    val note: String? = null,
) {
    val shortLabel: String get() = role?.label ?: label
    val tagline: String get() = role?.tagline ?: "Press OK to open!"
    val isTorch: Boolean get() = role == Role.TORCH
}

/**
 * Key assignments, stored locally in SharedPreferences.
 * - keypad: keys 1-9 open keySlots[N-1].
 * - shortcuts: the apps on the phone's 3 shortcut keys, also shown on the idle screen.
 * - all: every launchable app, A-Z, for the All ring.
 */
class AppSlots(private val ctx: Context) {
    private val pm = ctx.packageManager
    private val prefs = ctx.getSharedPreferences("slots", Context.MODE_PRIVATE)

    /** Ring order (only apps that are installed). */
    var slots: List<AppEntry> = emptyList(); private set
    /** Slots by position: key N opens keySlots[N-1]. Null when that app isn't installed. */
    var keySlots: List<AppEntry?> = emptyList(); private set
    /** Apps on the 3 hardware shortcut keys; shown on the idle screen. */
    var dock: List<AppEntry> = emptyList(); private set

    /** Saved tokens: 9 keypad slots and 3 shortcut keys. "" = empty. */
    var slotTokens: List<String> = emptyList(); private set
    var dockTokens: List<String> = emptyList(); private set
    /** Right soft key on the idle screen: a token like the keypad slots. "" (default) = nothing. */
    var rightToken: String = ""; private set
    var rightKey: AppEntry? = null; private set
    /** Favorite apps, shown as a ring by the right soft key (touch phones, or the "Favorites" right key). Tokens in order; none by default. */
    var favTokens: List<String> = emptyList(); private set
    /** Favorites that are installed, in order. */
    val favorites: List<AppEntry> get() = favTokens.mapNotNull { entryFor(it) }

    private var launchable: Set<ComponentName> = emptySet()
    private var roles: Map<Role, ComponentName> = emptyMap()

    fun load() {
        byPackage.clear()
        launchable = launchableComponents()
        roles = resolveRoles(launchable)
        roleByPackage = roles.entries.associate { (r, c) -> c.packageName to r }

        // Tokens are "role:NAME" (resolved to the current default app each time),
        // a flattened component for a specific app, or "" for an empty key.
        slotTokens = (prefs.getString(KEY_SLOTS, null)?.split(',') ?: DEFAULT_SLOTS).padTo(9)
        dockTokens = (prefs.getString(KEY_DOCK, null)?.split(',') ?: DEFAULT_DOCK).padTo(3)
        if (!prefs.contains(KEY_SLOTS) || !prefs.contains(KEY_DOCK)) save(slotTokens, dockTokens, reload = false)

        keySlots = slotTokens.map { entryFor(it) }
        slots = keySlots.filterNotNull()
        dock = dockTokens.mapNotNull { entryFor(it) }
        rightToken = prefs.getString(KEY_RIGHT, "") ?: ""
        rightKey = entryFor(rightToken)
        favTokens = (prefs.getString(KEY_FAVS, "") ?: "").split(',').filter { it.isNotBlank() }
    }

    fun saveFavorites(tokens: List<String>) {
        prefs.edit().putString(KEY_FAVS, tokens.filter { it.isNotBlank() }.joinToString(",")).apply()
        load()
    }

    fun saveRight(token: String) {
        prefs.edit().putString(KEY_RIGHT, token).apply()
        load()
    }

    private fun List<String>.padTo(n: Int) = (this + List(n) { "" }).take(n)

    fun save(slotTokens: List<String>, dockTokens: List<String>, reload: Boolean = true) {
        prefs.edit().putString(KEY_SLOTS, slotTokens.joinToString(","))
            .putString(KEY_DOCK, dockTokens.joinToString(",")).apply()
        if (reload) load()
    }

    /** Token for an entry picked in the settings. */
    fun tokenFor(app: AppEntry?): String = when {
        app == null -> ""
        app.role == Role.TORCH -> "role:TORCH"
        app.role == Role.LAUNCHER -> "role:LAUNCHER"
        app.role == Role.FAVORITES -> "role:FAVORITES"
        else -> app.component.flattenToString()
    }

    /** Resolves a token to an entry, or null if empty / not installed. */
    fun entryFor(token: String): AppEntry? {
        if (token.isBlank()) return null
        if (token == "role:TORCH") return AppEntry(ComponentName(ctx.packageName, "torch"), "Torch", Role.TORCH, null)
        if (token == "role:FAVORITES") return AppEntry(ComponentName(ctx.packageName, "favorites"), "Favorites", Role.FAVORITES, null)
        if (token == "role:LAUNCHER") return AppEntry(ComponentName(ctx.packageName, "settings"), "2s settings", Role.LAUNCHER, null)
        val cn = if (token.startsWith("role:")) {
            val role = Role.entries.firstOrNull { it.name == token.removePrefix("role:") } ?: return null
            roles[role] ?: return null
        } else {
            ComponentName.unflattenFromString(token) ?: return null
        }
        if (cn !in launchable) return null   // uninstalled
        val roleOf = roles.entries.firstOrNull { it.value == cn }?.key
        return try {
            val ai = pm.getActivityInfo(cn, 0)
            AppEntry(cn, ai.loadLabel(pm).toString(), roleOf, ai.loadIcon(pm))
        } catch (e: PackageManager.NameNotFoundException) { null }
    }

    private var roleByPackage: Map<String, Role> = emptyMap()
    private val byPackage = HashMap<String, AppEntry?>()

    /** An entry for a package (for notification icons and colours). Cached. */
    fun entryForPackage(pkg: String): AppEntry? = byPackage.getOrPut(pkg) {
        try {
            val ai = pm.getApplicationInfo(pkg, 0)
            val cn = pm.getLaunchIntentForPackage(pkg)?.component ?: ComponentName(pkg, "")
            AppEntry(cn, ai.loadLabel(pm).toString(), roleByPackage[pkg], ai.loadIcon(pm))
        } catch (e: PackageManager.NameNotFoundException) { null }
    }

    /** Every launchable app, sorted by name. Loaded on demand. */
    fun allApps(): List<AppEntry> {
        val launchable = launchableComponents()
        val roleOf = resolveRoles(launchable).entries.associate { (r, c) -> c to r }
        return launchable.mapNotNull { cn ->
            try {
                val ai = pm.getActivityInfo(cn, 0)
                AppEntry(cn, ai.loadLabel(pm).toString(), roleOf[cn], ai.loadIcon(pm))
            } catch (e: PackageManager.NameNotFoundException) { null }
        }.plus(AppEntry(ComponentName(ctx.packageName, "settings"), "2s settings", Role.LAUNCHER, null))
            .sortedBy { it.label.lowercase() }
    }

    fun launchIntent(app: AppEntry): Intent =
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

    private fun launchableComponents(): Set<ComponentName> {
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(main, PackageManager.ResolveInfoFlags.of(0))
            .map { ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
            .filter { it.packageName != ctx.packageName }
            .toSet()
    }

    /** Finds the default app for each role and returns its launcher activity. */
    private fun resolveRoles(launchable: Set<ComponentName>): Map<Role, ComponentName> {
        fun pkgFor(intent: Intent): String? =
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
                ?.activityInfo?.packageName?.takeIf { it != "android" }
                ?: pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
                    .firstOrNull()?.activityInfo?.packageName

        fun category(cat: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, cat)

        val pkgs = mapOf(
            Role.PHONE to pkgFor(Intent(Intent.ACTION_DIAL)),
            Role.TEXT to (Telephony.Sms.getDefaultSmsPackage(ctx)
                ?: pkgFor(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))),
            Role.CONTACTS to (pkgFor(category(Intent.CATEGORY_APP_CONTACTS))
                ?: pkgFor(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
                ?: pkgFor(Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE))),
            Role.CAMERA to pkgFor(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),
            Role.MUSIC to (pkgFor(category(Intent.CATEGORY_APP_MUSIC))
                ?: pkgFor(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("file:///x.mp3"), "audio/*"))),
            Role.MAPS to (pkgFor(category(Intent.CATEGORY_APP_MAPS))
                ?: pkgFor(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))),
            Role.ALARM to pkgFor(Intent(AlarmClock.ACTION_SHOW_ALARMS)),
            Role.CALENDAR to pkgFor(category(Intent.CATEGORY_APP_CALENDAR)),
            Role.SETTINGS to pkgFor(Intent(Settings.ACTION_SETTINGS)),
        )
        val out = mutableMapOf<Role, ComponentName>()
        for ((role, found) in pkgs) {
            val pkg = PREFERRED[role]?.firstOrNull { p -> launchable.any { it.packageName == p } } ?: found
            if (pkg == null) continue
            val cn = launchable.firstOrNull { it.packageName == pkg } ?: continue
            out[role] = cn
        }
        return out
    }

    companion object {
        private const val KEY_SLOTS = "slots_v3"
        private const val KEY_DOCK = "dock_v2"
        private const val KEY_RIGHT = "right_key"
        private const val KEY_FAVS = "favorites"

        /** Keys 1-9. */
        val DEFAULT_SLOTS = listOf(
            "role:CONTACTS",                    // 1 Contacts
            "com.whatsapp/com.whatsapp.Main",   // 2 WhatsApp (empty if not installed)
            "role:MUSIC",                       // 3 Music (Symfonium when installed)
            "role:TORCH",                       // 4 Torch
            "role:CAMERA",                      // 5 Camera
            "role:MAPS",                        // 6 Maps
            "role:ALARM",                      // 7 Clock
            "role:CALENDAR",                    // 8 Calendar
            "role:SETTINGS",                    // 9 Settings
        )

        /** The 3 hardware shortcut keys, in order. */
        val DEFAULT_DOCK = listOf(
            "role:PHONE",
            "com.whatsapp/com.whatsapp.Main",
            "role:CAMERA",
        )

        /** Apps to prefer for a role when installed, before the system default. */
        val PREFERRED = mapOf(Role.MUSIC to listOf("app.symfonik.music.player"))
    }
}
