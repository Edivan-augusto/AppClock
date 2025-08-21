package com.automatizaay.fitblue.prefs

import android.content.Context
import android.content.SharedPreferences

object LastDevicePrefs {
    private const val FILE = "last_device_prefs"
    private const val KEY_ADDR = "last_address"
    private const val KEY_NAME = "last_name"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun save(ctx: Context, address: String, name: String?) {
        sp(ctx).edit().putString(KEY_ADDR, address)
            .putString(KEY_NAME, name ?: "")
            .apply()
    }

    fun address(ctx: Context): String? =
        sp(ctx).getString(KEY_ADDR, null)

    fun name(ctx: Context): String? =
        sp(ctx).getString(KEY_NAME, null)

    fun clear(ctx: Context) {
        sp(ctx).edit().clear().apply()
    }
}
