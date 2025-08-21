package com.automatizaay.fitblue.ble

import android.app.Application

/** Fornece uma única instância do BleManager para todo o app (VMs e Service). */
object BleProvider {
    @Volatile private var instance: BleManager? = null

    fun get(app: Application): BleManager {
        val curr = instance
        if (curr != null) return curr
        return synchronized(this) {
            instance ?: BleManager(app).also { instance = it }
        }
    }
}
