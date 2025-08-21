package com.automatizaay.fitblue.system

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.automatizaay.fitblue.R
import com.automatizaay.fitblue.prefs.VibrationPrefs

/**
 * Helper independente para a notificação "painel" do Relay.
 * Não interfere no seu NotificationHelper existente.
 */
object RelayNotification {
    const val CH_ID = "relay_fg"              // pode reaproveitar o mesmo canal do serviço
    const val NOTIF_ID = 2001                 // mesmo ID do serviço (se quiser manter 1 notificação)
    const val ACTION_TOGGLE_MUTE = "com.automatizaay.fitblue.action.TOGGLE_MUTE"

    // guarda o último "connected" para quando o receiver disparar
    private const val SP = "relay_notif_state"
    private const val K_CONNECTED = "connected"

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CH_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CH_ID, "FitBlue Relay", NotificationManager.IMPORTANCE_LOW).apply {
                        setShowBadge(false)
                        description = "Painel do Relay e serviço em 1º plano"
                    }
                )
            }
        }
    }

    /** Chame para exibir/atualizar o painel. */
    fun showOrUpdate(
        context: Context,
        connected: Boolean,
        isEle: Boolean
    ) {
        // persiste o último estado
        context.getSharedPreferences(SP, Context.MODE_PRIVATE)
            .edit().putBoolean(K_CONNECTED, connected).apply()

        val muted = VibrationPrefs.isMuted(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(context)

        val rv = buildRemoteViews(
            context = context,
            connected = connected,
            muted = muted,
            isEle = isEle,
            mutePendingIntent = buildToggleMutePI(context)
        )

        val notif = NotificationCompat.Builder(context, CH_ID)
            .setSmallIcon(R.drawable.ic_human_solid)
            .setOngoing(true)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(rv)
            .build()

        nm.notify(NOTIF_ID, notif)
    }

    /** Notificação para startForeground() do RelayService (se quiser usar a mesma carinha). */
    fun buildForeground(context: Context, isEle: Boolean): Notification {
        val connected = lastConnected(context)
        val muted = VibrationPrefs.isMuted(context)
        val rv = buildRemoteViews(
            context, connected, muted, isEle, buildToggleMutePI(context)
        )

        return NotificationCompat.Builder(context, CH_ID)
            .setSmallIcon(R.drawable.ic_human_solid)
            .setOngoing(true)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(rv)
            .build()
    }

    /** Pega o último "connected" salvo (usado pelo receiver). */
    fun lastConnected(ctx: Context): Boolean =
        ctx.getSharedPreferences(SP, Context.MODE_PRIVATE).getBoolean(K_CONNECTED, false)

    // -------------------- internos --------------------

    private fun buildRemoteViews(
        context: Context,
        connected: Boolean,
        muted: Boolean,
        isEle: Boolean,
        mutePendingIntent: PendingIntent
    ): RemoteViews {
        val pkg = context.packageName
        return RemoteViews(pkg, R.layout.notification_relay).apply {
            // fundo azul/rosa
            setInt(
                R.id.relay_root, "setBackgroundResource",
                if (isEle) R.color.relay_bg_ele else R.color.relay_bg_ela
            )

            // status e bolinha
            setTextViewText(R.id.relay_status, if (connected) "Conectado" else "Desconectado")
            val dotColor = context.getColor(
                if (connected) R.color.relay_dot_ok else R.color.relay_dot_off
            )
            setInt(R.id.relay_dot, "setColorFilter", dotColor)

            // toggle
            setImageViewResource(
                R.id.relay_toggle,
                if (muted) R.drawable.toggle_on else R.drawable.toggle_off
            )

            setOnClickPendingIntent(R.id.relay_toggle_area, mutePendingIntent)
            setOnClickPendingIntent(R.id.relay_toggle, mutePendingIntent)
        }
    }

    private fun buildToggleMutePI(context: Context): PendingIntent {
        val i = Intent(context, com.automatizaay.fitblue.system.MuteReceiver::class.java).apply {
            action = ACTION_TOGGLE_MUTE
        }
        return PendingIntent.getBroadcast(
            context, 1001, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
