package com.tt990.launcher.data

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager

/** Live phone state for the idle screen: signal, battery, carrier and unread texts. */
class PhoneStatus(private val ctx: Context, private val onChange: () -> Unit) {
    /** 0..5 bars. */
    var signalBars = 0; private set
    /** 0..5 bars. */
    var batteryBars = 0; private set
    /** Battery level, 0-100. */
    var batteryPct = 0; private set
    var charging = false; private set
    var carrier = ""; private set
    var unreadTexts = 0; private set
    var wifi = false; private set
    var bluetooth = false; private set
    /** On a charger (charging or full). */
    var plugged = false; private set

    private val handler = Handler(Looper.getMainLooper())
    private val tm = ctx.getSystemService(TelephonyManager::class.java)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_BATTERY_CHANGED) readBattery(i)
            if (i.action == BluetoothAdapter.ACTION_STATE_CHANGED) readBluetooth()
            onChange()
        }
    }

    private val signalCallback = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
        override fun onSignalStrengthsChanged(s: SignalStrength) {
            setSignal(s); onChange()
        }
    }

    private val smsObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) { readUnread(); onChange() }
    }

    private val cm = ctx.getSystemService(ConnectivityManager::class.java)
    private val wifiNets = HashSet<Network>()
    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(n: Network) { handler.post { wifiNets += n; wifi = true; onChange() } }
        override fun onLost(n: Network) { handler.post { wifiNets -= n; wifi = wifiNets.isNotEmpty(); onChange() } }
    }

    fun start() {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(android.media.AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        readBluetooth()
        wifiNets.clear(); wifi = false
        try {
            cm?.registerNetworkCallback(
                NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), wifiCallback)
        } catch (_: Exception) {}
        ctx.registerReceiver(receiver, f)?.let { readBattery(it) }
        carrier = tm?.simOperatorName?.ifBlank { tm.networkOperatorName } ?: ""
        tm?.signalStrength?.let { setSignal(it) }
        try { tm?.registerTelephonyCallback(ctx.mainExecutor, signalCallback) } catch (_: SecurityException) {}
        if (hasSmsPermission()) {
            ctx.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, smsObserver)
            readUnread()
        }
    }

    fun stop() {
        ctx.unregisterReceiver(receiver)
        tm?.unregisterTelephonyCallback(signalCallback)
        try { cm?.unregisterNetworkCallback(wifiCallback) } catch (_: Exception) {}
        ctx.contentResolver.unregisterContentObserver(smsObserver)
    }

    fun hasSmsPermission() =
        ctx.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    private fun setSignal(s: SignalStrength) {
        // level is 0..4. Map to 5 bars, 0 when there's no signal.
        signalBars = when (s.level) { 0 -> 0; 1 -> 2; 2 -> 3; 3 -> 4; else -> 5 }
    }

    private fun readBattery(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (level < 0) 0 else level * 100 / scale
        batteryPct = pct.coerceIn(0, 100)
        batteryBars = ((pct + 19) / 20).coerceIn(0, 5)
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
        charging = st == BatteryManager.BATTERY_STATUS_CHARGING
        plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    }

    private fun readBluetooth() {
        bluetooth = try {
            ctx.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
        } catch (_: SecurityException) {
            android.provider.Settings.Global.getInt(ctx.contentResolver, "bluetooth_on", 0) != 0
        }
    }

    private fun readUnread() {
        unreadTexts = try {
            ctx.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI, arrayOf(Telephony.Sms._ID),
                "${Telephony.Sms.READ} = 0", null, null
            )?.use { it.count } ?: 0
        } catch (_: Exception) { 0 }
    }
}
