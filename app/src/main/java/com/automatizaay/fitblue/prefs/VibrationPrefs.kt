package com.automatizaay.fitblue.prefs

import android.content.Context

object VibrationPrefs {
    private const val PREF = "fitblue_prefs"
    private const val KEY_MUTED = "mute_vibration"

    fun isMuted(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, 0).getBoolean(KEY_MUTED, false)

    fun setMuted(ctx: Context, value: Boolean) {
        ctx.getSharedPreferences(PREF, 0).edit().putBoolean(KEY_MUTED, value).apply()
    }
}
