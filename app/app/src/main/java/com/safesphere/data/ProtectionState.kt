package com.safesphere.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

// VPN ka status yahan save hota hai. Person 1 ki service start/stop par
// setVpnActive() call karegi, aur HeartbeatWorker isActive padhega.
object ProtectionState {

    private const val PREFS = "safesphere_protection"
    private const val KEY_VPN_ACTIVE = "vpn_active"

    fun setVpnActive(context: Context, active: Boolean) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val changed = prefs.getBoolean(KEY_VPN_ACTIVE, false) != active
        prefs.edit().putBoolean(KEY_VPN_ACTIVE, active).apply()
        // The VPN just started or stopped: tell the server right away, so the parent doesn't
        // keep seeing an old "protection off" (or "on") until the next regular heartbeat.
        if (changed) sendHeartbeatNow(app)
    }

    fun isVpnActive(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_VPN_ACTIVE, false)

    private fun sendHeartbeatNow(app: Context) {
        try {
            val request = OneTimeWorkRequestBuilder<HeartbeatWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(app)
                .enqueueUniqueWork("vpn_state_push", ExistingWorkPolicy.REPLACE, request)
        } catch (e: Exception) {
            // WorkManager not ready (for example in a test): the regular heartbeat will catch up.
        }
    }
}