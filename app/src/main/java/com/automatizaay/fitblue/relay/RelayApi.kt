package com.automatizaay.fitblue.relay

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.max
import com.automatizaay.fitblue.BuildConfig

/**
 * Cliente HTTP minimalista pro backend Relay, sem dependências extras.
 * Endpoints:
 *  - POST /send  (ele -> ela)
 *  - GET  /pull?client=ele&since=ISO8601
 */
object RelayApi {
    // ===== CONFIG =====
    var BASE_URL: String = "https://backwatch-production.up.railway.app"
    var API_KEY: String? = "02185669648" // se você definiu no Railway, setar em tempo de execução

    // Perfil deste app (Ele)
    private val SENDER: String get() = if (BuildConfig.IS_ELE) "ele" else "ela"
    private val RECIPIENT: String get() = if (BuildConfig.IS_ELE) "ela" else "ele"

    private fun httpPostJson(path: String, body: JSONObject): JSONObject {
        val conn = (URL("$BASE_URL$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            API_KEY?.let { setRequestProperty("X-API-Key", it) }
        }
        return try {
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(body.toString()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { br ->
                val text = br.readText()
                if (code !in 200..299) error("HTTP $code: $text")
                JSONObject(text)
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGet(pathWithQuery: String): JSONObject {
        val conn = (URL("$BASE_URL$pathWithQuery").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
            API_KEY?.let { setRequestProperty("X-API-Key", it) }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { br ->
                val text = br.readText()
                if (code !in 200..299) error("HTTP $code: $text")
                JSONObject(text)
            }
        } finally {
            conn.disconnect()
        }
    }

    /** Envia gesto simples para RECIPIENT. */
    @Throws(Exception::class)
    fun sendGesture(kind: String, payload: JSONObject? = null): JSONObject {
        val body = JSONObject()
            .put("sender", SENDER)
            .put("recipient", RECIPIENT)
            .put("kind", kind)
        if (payload != null) body.put("payload", payload)
        return httpPostJson("/send", body)
    }

    /** Puxa mensagens destinadas ao cliente=SENDER ("ele"). */
    @Throws(Exception::class)
    fun pull(sinceIso: String? = null, limit: Int = 100): JSONArray {
        val sb = StringBuilder("/pull?client=").append(SENDER)
        if (!sinceIso.isNullOrBlank()) {
            sb.append("&since=").append(URLEncoder.encode(sinceIso, "UTF-8"))
        }
        sb.append("&limit=").append(max(1, limit))
        val json = httpGet(sb.toString())
        return json.getJSONArray("items")
    }
}
