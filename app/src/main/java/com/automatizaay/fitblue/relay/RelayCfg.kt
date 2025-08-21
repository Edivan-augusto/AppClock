package com.automatizaay.fitblue.relay

import android.content.Context

object RelayCfg {
    private const val PREF = "relay_cfg"
    private const val K_BASE = "base_url"
    private const val K_API  = "api_key"

    /** Default para você: Railway + sua chave passada no Postman. */
    private const val DEF_BASE = "https://backwatch-production.up.railway.app"
    private const val DEF_API  = "02185669648"

    fun baseUrl(ctx: Context): String =
        ctx.getSharedPreferences(PREF, 0).getString(K_BASE, DEF_BASE)!!

    fun apiKey(ctx: Context): String? =
        ctx.getSharedPreferences(PREF, 0).getString(K_API, DEF_API)
}
