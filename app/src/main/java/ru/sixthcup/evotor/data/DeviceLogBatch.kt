package ru.sixthcup.evotor.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.ArrayDeque

/** Одно диагностическое событие кассы для отправки на `/api/devices/logs`. */
data class DeviceLogEntry(
    val level: String,
    val message: String,
    val meta: JSONObject = JSONObject(),
)

/**
 * Чистая логика батчинга и маскировки диагностических логов APK.
 * Сетевую отправку делает [ru.sixthcup.evotor.net.DeviceLogApi].
 */
object DeviceLogBatch {
    const val MAX_BATCH = 20
    const val MAX_QUEUE = 100
    const val FLUSH_THRESHOLD = 10

    private val DROP_KEY = Regex(
        "token|secret|password|passwd|authorization|cookie|jwt|phone|card|proof|payload|qr",
        RegexOption.IGNORE_CASE,
    )

    fun toJson(entries: List<DeviceLogEntry>): JSONObject {
        val arr = JSONArray()
        entries.take(MAX_BATCH).forEach { e ->
            val o = JSONObject()
                .put("level", if (e.level == "error" || e.level == "warn" || e.level == "info") e.level else "info")
                .put("message", e.message.take(500))
            if (e.meta.length() > 0) o.put("meta", sanitizeMeta(e.meta))
            arr.put(o)
        }
        return JSONObject().put("entries", arr)
    }

    /** Убирает потенциально чувствительные ключи meta; вызывающий код всё равно передаёт только безопасные поля. */
    fun sanitizeMeta(meta: JSONObject): JSONObject {
        val out = JSONObject()
        meta.keys().forEach { key ->
            if (DROP_KEY.containsMatchIn(key)) return@forEach
            val v = meta.opt(key)
            if (v != null && v != JSONObject.NULL) out.put(key, v)
        }
        return out
    }

    /** Номер карты в логах: только последние 2 цифры; подписанный QR/длинный токен не раскрываем. */
    fun maskCard(code: String): String {
        val s = code.trim()
        if (s.isEmpty()) return "••"
        if (s.contains('.') || s.length > 12) return "[token]"
        return "••" + s.takeLast(2)
    }
}

/** Ограниченная очередь событий: при офлайне старые записи отбрасываются, память не растёт. */
class DeviceLogQueue(private val maxSize: Int = DeviceLogBatch.MAX_QUEUE) {
    private val items = ArrayDeque<DeviceLogEntry>()

    fun add(entry: DeviceLogEntry) {
        while (items.size >= maxSize) items.removeFirst()
        items.addLast(entry)
    }

    fun size(): Int = items.size
    fun isEmpty(): Boolean = items.isEmpty()
    fun clear() = items.clear()

    fun take(max: Int): List<DeviceLogEntry> {
        val out = ArrayList<DeviceLogEntry>(minOf(max, items.size))
        while (out.size < max && items.isNotEmpty()) out.add(items.removeFirst())
        return out
    }
}
