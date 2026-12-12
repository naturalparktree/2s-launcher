package com.tt990.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.util.Log
import com.tt990.launcher.MainActivity

/**
 * After an update the system kills the launcher. On some firmware (TT290) the Home key then keeps
 * reopening the stock launcher's leftover home task instead of resolving Home again, so the user is
 * stuck on the stock launcher until 2s launcher is started once. When we are the default Home app,
 * start ourselves again right after the update. Without "Display over other apps" (Settings > Update
 * restart) Android only lets this through when a system app (e.g. Settings) is in front; with it,
 * always (so an update finishing in the background brings the home screen up). Skipped during calls.
 */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val default = context.packageManager.resolveActivity(home, 0)?.activityInfo?.packageName
        if (default != context.packageName) return
        // Never cover a ringing or ongoing call.
        val audio = context.getSystemService(AudioManager::class.java)
        if (audio != null && audio.mode != AudioManager.MODE_NORMAL) return
        try {
            context.startActivity(Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Log.w("2s", "restart after update failed", e)
        }
    }
}
