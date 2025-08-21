package com.automatizaay.fitblue

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.automatizaay.fitblue.system.NotificationHelper
import com.automatizaay.fitblue.ui.theme.AppTheme

class MainActivity : ComponentActivity() {

    // permissões Bluetooth/Notificação
    private val reqPerms = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* telas já reagem sozinhas */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Canal + notificação persistente (status inicial: desconectado)
        NotificationHelper.ensureChannel(this)
        NotificationHelper.showOrUpdate(this, connected = false, isEle = BuildConfig.IS_ELE)

        // Pede permissões mínimas
        requestBtPerms()

        setContent {
            AppTheme {
                AppRoot(context = this) // sua navegação / telas
            }
        }
    }

    private fun requestBtPerms() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms += Manifest.permission.BLUETOOTH_SCAN
            perms += Manifest.permission.BLUETOOTH_CONNECT
        } else {
            perms += Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.POST_NOTIFICATIONS
        }
        if (perms.isNotEmpty()) {
            reqPerms.launch(perms.toTypedArray())
        }
    }
}
