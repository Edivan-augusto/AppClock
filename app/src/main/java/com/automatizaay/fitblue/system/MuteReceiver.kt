package com.automatizaay.fitblue.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.automatizaay.fitblue.prefs.VibrationPrefs
import com.automatizaay.fitblue.BuildConfig

class MuteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == NotificationHelper.ACT_TOGGLE_MUTE) {
            val before = VibrationPrefs.isMuted(context)
            val nowMuted = !before
            VibrationPrefs.setMuted(context, nowMuted)
            Log.d("MuteReceiver", "Toggle mute: $before -> $nowMuted")

            NotificationHelper.showOrUpdate(
                context = context,
                connected = NotificationHelper.lastConnected(context),
                isEle = BuildConfig.IS_ELE // no app “Ela”, false
            )
        } else {
            Log.w("MuteReceiver", "Ignored action: ${intent?.action}")
        }
    }
}
