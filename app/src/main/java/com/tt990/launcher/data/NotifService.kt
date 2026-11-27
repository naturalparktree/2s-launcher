package com.tt990.launcher.data

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** One notification as shown in the notification centre. */
class NotifItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val time: Long,
    val contentIntent: PendingIntent?,
    val autoCancel: Boolean,
    val clearable: Boolean,
)

/**
 * Notification listener. Keeps [NotifStore] up to date. Needs "notification access"
 * (Settings > Apps > Special app access > Notification access), granted once.
 */
class NotifService : NotificationListenerService() {

    override fun onListenerConnected() {
        NotifStore.service = this
        refresh()
    }

    override fun onListenerDisconnected() {
        if (NotifStore.service === this) NotifStore.service = null
        NotifStore.update(emptyList())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = refresh()

    private fun refresh() {
        val list = try { activeNotifications?.toList() ?: emptyList() } catch (_: Exception) { emptyList() }
        NotifStore.update(list.mapNotNull(::toItem).sortedByDescending { it.time })
    }

    private fun toItem(sbn: StatusBarNotification): NotifItem? {
        val n = sbn.notification
        if (sbn.packageName == packageName) return null
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        if (n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return null
        if (sbn.isOngoing) return null
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_TEXT)
            ?: ex.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null
        return NotifItem(
            key = sbn.key,
            packageName = sbn.packageName,
            title = title.ifEmpty { text },
            text = if (title.isEmpty()) "" else text.replace('\n', ' '),
            time = sbn.postTime,
            contentIntent = n.contentIntent,
            autoCancel = n.flags and Notification.FLAG_AUTO_CANCEL != 0,
            clearable = sbn.isClearable,
        )
    }

    companion object {
        fun component(ctx: Context) = ComponentName(ctx, NotifService::class.java)
    }
}

/** In-process store the launcher reads from. */
object NotifStore {
    @Volatile var service: NotifService? = null
    var items: List<NotifItem> = emptyList(); private set
    private val listeners = LinkedHashSet<() -> Unit>()

    fun update(list: List<NotifItem>) {
        items = list
        listeners.toList().forEach { it() }
    }

    fun addListener(l: () -> Unit) { listeners += l }
    fun removeListener(l: () -> Unit) { listeners -= l }

    fun dismiss(item: NotifItem) {
        try { service?.cancelNotification(item.key) } catch (_: Exception) {}
    }

    private var lastKick = 0L

    /**
     * Reconnects the listener if it's allowed but not connected. If the system killed the app
     * at a bad moment (e.g. a background cleaner), it can give up rebinding and requestRebind
     * alone does nothing. Then turning our own service component off and on makes it rebind.
     */
    fun ensureBound(ctx: Context) {
        if (service != null) return
        val app = ctx.applicationContext
        val cn = NotifService.component(app)
        val nm = app.getSystemService(android.app.NotificationManager::class.java) ?: return
        if (!nm.isNotificationListenerAccessGranted(cn)) return
        try { NotificationListenerService.requestRebind(cn) } catch (_: Exception) {}
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            val now = System.currentTimeMillis()
            if (service != null || now - lastKick < 30_000) return@postDelayed
            lastKick = now
            android.util.Log.i("NotifStore", "listener not connected, re-enabling component")
            try {
                val pm = app.packageManager
                pm.setComponentEnabledSetting(cn, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, android.content.pm.PackageManager.DONT_KILL_APP)
                pm.setComponentEnabledSetting(cn, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, android.content.pm.PackageManager.DONT_KILL_APP)
                NotificationListenerService.requestRebind(cn)
            } catch (_: Exception) {}
        }, 2000)
    }
}
