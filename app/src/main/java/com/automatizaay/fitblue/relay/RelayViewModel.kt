package com.automatizaay.fitblue.relay

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicReference

/**
 * Mantém o histórico recebido (24h no servidor) para o "Ele".
 * Polling leve (3s). Sem libs extras.
 */
class RelayViewModel : ViewModel() {

    private val _history = MutableStateFlow<List<RelayMessage>>(emptyList())
    val history: StateFlow<List<RelayMessage>> = _history

    private val lastSinceIso = AtomicReference<String?>(null)
    @Volatile private var pollingStarted = false

    fun startPolling(periodMs: Long = 3000L) {
        if (pollingStarted) return
        pollingStarted = true
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                try { pullOnce() } catch (e: Exception) {
                    Log.w("RelayVM", "pull error: ${e.message}")
                }
                delay(periodMs)
            }
        }
    }

    fun sendGesture(kind: String, payload: JSONObject? = null, alsoAppendHistory: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val obj = RelayApi.sendGesture(kind, payload)
                if (alsoAppendHistory) {
                    appendToHistory(obj.toRelayMessage())
                }
                Log.d("RelayVM", "send ok: $kind")
            } catch (e: Exception) {
                Log.e("RelayVM", "send error: ${e.message}", e)
            }
        }
    }

    private fun pullOnce() {
        val items: JSONArray = RelayApi.pull(lastSinceIso.get())
        if (items.length() == 0) return
        val newList = _history.value.toMutableList()
        for (i in 0 until items.length()) {
            newList.add(items.getJSONObject(i).toRelayMessage())
        }
        val last = items.getJSONObject(items.length() - 1)
        lastSinceIso.set(last.getString("created_at"))
        _history.value = newList
    }

    private fun appendToHistory(msg: RelayMessage) {
        val cur = _history.value.toMutableList()
        cur.add(msg)
        _history.value = cur
        lastSinceIso.set(msg.createdAt)
    }
}

// ===== Models =====
data class RelayMessage(
    val id: Int,
    val createdAt: String,
    val sender: String,
    val recipient: String,
    val kind: String,
    val payload: JSONObject?
)

// JSON -> modelo
private fun JSONObject.toRelayMessage(): RelayMessage {
    return RelayMessage(
        id = getInt("id"),
        createdAt = getString("created_at"),
        sender = getString("sender"),
        recipient = getString("recipient"),
        kind = getString("kind"),
        payload = if (has("payload") && !isNull("payload")) get("payload") as? JSONObject else null
    )
}
