package com.automatizaay.fitblue.relay

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.automatizaay.fitblue.ble.BleProvider
import com.automatizaay.fitblue.ble.BleWatchProtocol
import com.automatizaay.fitblue.system.NotificationHelper
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import com.automatizaay.fitblue.BuildConfig

class RelayService : Service() {

    companion object {
        private const val TAG = "RelayService"

        fun start(ctx: Context) {
            val i = Intent(ctx, RelayService::class.java)
            androidx.core.content.ContextCompat.startForegroundService(ctx, i)
        }
        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, RelayService::class.java))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    // Políticas
    private val liveWindowMs = 30_000L   // “ao vivo” se chegou até 30s
    private val cooldownMs   = 60_000L   // máx. 1 vibração por minuto
    private val vibrateMs    = 250L

    override fun onCreate() {
        super.onCreate()

        // Estado inicial coerente
        val initialConnected: Boolean = try {
            val ble = BleProvider.get(application as Application)
            ble.connected.value
        } catch (_: Throwable) {
            NotificationHelper.lastConnected(this)
        }

        NotificationHelper.ensureChannel(this)

        // Foreground com painel custom coerente com o estado inicial
        startForeground(
            NotificationHelper.NOTIF_ID,
            NotificationHelper.buildRelayNotification(
                this,
                connected = initialConnected,
                isEle = BuildConfig.IS_ELE // se “Ela”, mude para false
            )
        )

        // Sincroniza painel imediatamente
        NotificationHelper.showOrUpdate(
            applicationContext,
            connected = initialConnected,
            isEle = BuildConfig.IS_ELE
        )

        job = scope.launch { loop() }
    }

    override fun onDestroy() {
        job?.cancel()
        // Opcional: refletir “Desconectado” ao encerrar o serviço
        NotificationHelper.showOrUpdate(
            applicationContext,
            connected = false,
            isEle = BuildConfig.IS_ELE
        )
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun loop() {
        var firstSync = true
        var baselineIso: String? = null
        var lastVibrationAt = 0L

        while (currentCoroutineContext().isActive) {
            try {
                val base = RelayCfg.baseUrl(this@RelayService)
                val key  = RelayCfg.apiKey(this@RelayService)
                val client = if (BuildConfig.IS_ELE) "ele" else "ela"// este app é o “Ele”

                val urlStr = buildString {
                    append("$base/pull?client=$client&limit=50")
                    baselineIso?.let {
                        append("&since=")
                        append(URLEncoder.encode(it, "UTF-8"))
                    }
                }

                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 7000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    if (!key.isNullOrBlank()) setRequestProperty("x-api-key", key)
                }

                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                conn.disconnect()

                if (code !in 200..299) throw RuntimeException("HTTP $code: $body")

                val json  = JSONObject(body)
                val items = json.optJSONArray("items") ?: org.json.JSONArray()

                // Estado BLE atual desta iteração
                val ble = try { BleProvider.get(application as Application) } catch (_: Throwable) { null }
                var connectedNow = try { ble?.connected?.value ?: false } catch (_: Throwable) { false }

                if (items.length() > 0) {
                    val last = items.getJSONObject(items.length() - 1)
                    val createdAt = last.optString("created_at")
                    val sender    = last.optString("sender")

                    if (firstSync) {
                        // primeira sync: alinhar baseline, NÃO vibrar
                        baselineIso = createdAt
                        firstSync = false
                    } else {
                        val now = System.currentTimeMillis()
                        val age = now - parseIsoMillisCompat(createdAt)
                        val isLive  = age in 0..liveWindowMs
                        val fromHer = sender.equals("ela", true)

                        // Atualiza estado BLE (pode ter mudado)
                        connectedNow = try { ble?.connected?.value ?: false } catch (_: Throwable) { false }

                        // Atualiza painel com estado real
                        NotificationHelper.showOrUpdate(
                            applicationContext,
                            connected = connectedNow,
                            isEle = BuildConfig.IS_ELE
                        )

                        if (fromHer && isLive && connectedNow && now - lastVibrationAt >= cooldownMs) {
                            // 1 vibração curta
                            try {
                                ble?.sendRaw(BleWatchProtocol.setVibrationMode(true))
                                delay(vibrateMs)
                                ble?.sendRaw(BleWatchProtocol.setVibrationMode(false))
                                lastVibrationAt = now
                            } catch (_: Throwable) {
                                // BLE pode ter caído no meio
                            }
                        }

                        // avança baseline sempre
                        baselineIso = createdAt
                    }
                }

                // No fim do ciclo, reflete o estado atual (sem forçar true)
                runCatching {
                    val bleNow = BleProvider.get(application as Application)
                    val cNow = try { bleNow.connected.value } catch (_: Throwable) { false }
                    NotificationHelper.showOrUpdate(
                        this@RelayService,
                        connected = cNow,
                        isEle = BuildConfig.IS_ELE
                    )
                }

            } catch (_: CancellationException) {
                break
            } catch (t: Throwable) {
                Log.w(TAG, "loop error: ${t.message}")
            }

            delay(1500L) // polling rápido
        }
    }
}

/** Parser ISO-8601 compatível com API 24 (UTC). */
private fun parseIsoMillisCompat(iso: String): Long {
    val raw = iso.trim()
    // normaliza fração para 3 dígitos (ms)
    val normalized = run {
        val dot = raw.indexOf('.')
        if (dot >= 0) {
            var end = dot + 1
            while (end < raw.length && raw[end].isDigit()) end++
            val frac = raw.substring(dot + 1, end)
            val ms = if (frac.length >= 3) frac.substring(0, 3) else frac.padEnd(3, '0')
            raw.substring(0, dot) + "." + ms + raw.substring(end)
        } else raw
    }
    val hasTz = normalized.endsWith("Z") || normalized.matches(Regex(".*[+\\-]\\d\\d:\\d\\d$"))
    val patterns = if (hasTz) arrayOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    ) else arrayOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss"
    )
    for (p in patterns) {
        try {
            val sdf = SimpleDateFormat(p, Locale.US).apply {
                isLenient = true
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val d = sdf.parse(normalized)
            if (d != null) return d.time
        } catch (_: Throwable) { }
    }
    return 0L
}
