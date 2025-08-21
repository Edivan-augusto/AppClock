package com.automatizaay.fitblue.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.automatizaay.fitblue.R
import com.automatizaay.fitblue.prefs.VibrationPrefs
import com.automatizaay.fitblue.BuildConfig

object NotificationHelper {
    private const val TAG = "NotificationHelper"

    // Canal/ID fixos
    const val CH_ID = "relay_fg"
    const val NOTIF_ID = 2001


    const val ACT_TOGGLE_MUTE = "com.automatizaay.fitblue.TOGGLE_MUTE"

    // Persistência simples do último "connected"
    private const val SP = "notif_state"
    private const val K_CONNECTED = "connected"

    fun lastConnected(context: Context): Boolean =
        context.getSharedPreferences(SP, Context.MODE_PRIVATE).getBoolean(K_CONNECTED, false)

    private fun saveConnected(context: Context, value: Boolean) {
        context.getSharedPreferences(SP, Context.MODE_PRIVATE)
            .edit().putBoolean(K_CONNECTED, value).apply()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CH_ID,
                "FitBlue Conexão",
                NotificationManager.IMPORTANCE_LOW
            )
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        }
    }

    /** Resolve recurso por nome; fallback seguro se não existir. */
    private fun resIdOr(context: Context, name: String, defType: String, fallback: Int): Int {
        val id = context.resources.getIdentifier(name, defType, context.packageName)
        return if (id != 0) id else fallback
    }

    private fun buildRemote(
        context: Context,
        connected: Boolean,
        isEle: Boolean
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.notification_relay)

        // Fundo
        val bgRes = if (isEle) {
            resIdOr(context, "relay_bg_ele", "color", android.R.color.holo_blue_dark)
        } else {
            resIdOr(context, "relay_bg_ela", "color", android.R.color.holo_red_light)
        }
        rv.setInt(R.id.relay_root, "setBackgroundResource", bgRes)

        // Ícone esquerdo
        val humanIcon = resIdOr(context, "ic_human_solid", "drawable", android.R.drawable.stat_sys_data_bluetooth)
        rv.setImageViewResource(R.id.relay_icon, humanIcon)

        val label = if (isEle) "Ele" else "Ela"

        // Título
        rv.setTextViewText(R.id.relay_title, label)

        // Status
        rv.setTextViewText(R.id.relay_status, if (connected) "Conectado" else "Desconectado")

        // Dot
        val dotOk = resIdOr(context, "relay_dot_ok", "drawable", android.R.drawable.presence_online)
        val dotOff = resIdOr(context, "relay_dot_off", "drawable", android.R.drawable.presence_offline)
        rv.setImageViewResource(R.id.relay_dot, if (connected) dotOk else dotOff)

        // Texto do toggle
        val muted = VibrationPrefs.isMuted(context)
        rv.setTextViewText(R.id.relay_toggle, if (muted) "Ativar" else "Silenciar")

        // PendingIntent -> BroadcastReceiver
        val pi = PendingIntent.getBroadcast(
            context,
            0,
            Intent(ACT_TOGGLE_MUTE).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        // **Clique amarrado nos dois IDs** (área e texto)
        rv.setOnClickPendingIntent(R.id.relay_toggle_area, pi)
        rv.setOnClickPendingIntent(R.id.relay_toggle, pi)

        Log.d(TAG, "RemoteViews montada (connected=$connected, muted=$muted)")
        return rv
    }

    /** Notificação custom (RemoteViews). */
    fun buildRelayNotification(
        context: Context,
        connected: Boolean,
        isEle: Boolean
    ): Notification {
        val smallIcon = resIdOr(context, "ic_bluetooth_circle_solid", "drawable", android.R.drawable.stat_sys_data_bluetooth)
        val remote = buildRemote(context, connected, isEle)
        return NotificationCompat.Builder(context, CH_ID)
            .setSmallIcon(smallIcon)
            .setOngoing(true)
            .setSilent(true)
            .setCustomContentView(remote)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .build()
    }

    /** Exibe/atualiza e salva último "connected". */
    fun showOrUpdate(context: Context, connected: Boolean, isEle: Boolean) {
        saveConnected(context, connected)
        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildRelayNotification(context, connected, isEle))
    }

    /** Notificação mínima p/ startForeground (o painel fica pelo showOrUpdate). */
    fun buildOngoingFromCurrent(context: Context): Notification {
        ensureChannel(context)
        val smallIcon = resIdOr(context, "ic_bluetooth_circle_solid", "drawable", android.R.drawable.stat_sys_data_bluetooth)
        return NotificationCompat.Builder(context, CH_ID)
            .setSmallIcon(smallIcon)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }
}
