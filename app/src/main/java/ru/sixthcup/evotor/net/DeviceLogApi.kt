package ru.sixthcup.evotor.net

import ru.sixthcup.evotor.BuildConfig
import ru.sixthcup.evotor.data.DeviceLogBatch
import ru.sixthcup.evotor.data.DeviceLogEntry
import java.net.HttpURLConnection
import java.net.URL

/** Отправка диагностических событий кассы на backend `POST /api/devices/logs`. */
object DeviceLogApi {
    fun send(entries: List<DeviceLogEntry>): Boolean {
        if (entries.isEmpty()) return true
        if (DeviceAuthPolicy.blockedError(DeviceHeaders.ensureStoreUuid()) != null) return false
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(BuildConfig.API_BASE_URL.trimEnd('/') + "/api/devices/logs").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 3000
                readTimeout = 4000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                DeviceHeaders.apply(this)
            }
            val body = DeviceLogBatch.toJson(entries).toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            try {
                (if (status in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }
            } catch (_: Throwable) {
                // тело ответа не важно для фоновой диагностики
            }
            status in 200..299
        } catch (_: Throwable) {
            false
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) {}
        }
    }
}
