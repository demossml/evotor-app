package ru.sixthcup.evotor.net

import android.os.Handler
import android.os.Looper
import android.util.Log
import org.json.JSONObject
import ru.sixthcup.evotor.data.DeviceLogBatch
import ru.sixthcup.evotor.data.DeviceLogEntry
import ru.sixthcup.evotor.data.DeviceLogQueue
import kotlin.concurrent.thread

/**
 * Диагностические события кассы: локальный logcat + фоновая батч-отправка на backend.
 * Никогда не блокирует UI; при офлайне очередь ограничена и старые события отбрасываются.
 */
object DeviceLog {
    private const val TAG = "SixthCup"
    private const val FLUSH_DELAY_MS = 1500L
    private val lock = Any()
    private val queue = DeviceLogQueue(DeviceLogBatch.MAX_QUEUE)
    private var scheduled = false
    private var flushing = false
    private val handler: Handler? by lazy {
        try { Handler(Looper.getMainLooper()) } catch (_: Throwable) { null }
    }

    fun info(event: String, meta: JSONObject = JSONObject()) = record("info", event, meta, null)
    fun warn(event: String, meta: JSONObject = JSONObject(), t: Throwable? = null) = record("warn", event, meta, t)
    fun error(event: String, meta: JSONObject = JSONObject(), t: Throwable? = null) = record("error", event, meta, t)

    fun maskCard(code: String): String = DeviceLogBatch.maskCard(code)

    /** Досрочно инициировать отправку (например, при onPause). */
    fun flushNow() = scheduleFlush(0L)

    private fun record(level: String, event: String, meta: JSONObject, t: Throwable?) {
        val msg = if (meta.length() > 0) "$event $meta" else event
        when (level) {
            "error" -> if (t != null) Log.e(TAG, msg, t) else Log.e(TAG, msg)
            "warn" -> if (t != null) Log.w(TAG, msg, t) else Log.w(TAG, msg)
            else -> Log.i(TAG, msg)
        }
        val delay = synchronized(lock) {
            queue.add(DeviceLogEntry(level, event, meta))
            if (scheduled || flushing) return@synchronized -1L
            scheduled = true
            if (queue.size() >= DeviceLogBatch.FLUSH_THRESHOLD) 0L else FLUSH_DELAY_MS
        }
        if (delay >= 0L) scheduleFlush(delay)
    }

    private fun scheduleFlush(delayMs: Long) {
        val h = handler
        if (h == null) {
            flushTick()
            return
        }
        h.postDelayed({ flushTick() }, delayMs)
    }

    private fun flushTick() {
        val batch: List<DeviceLogEntry>
        synchronized(lock) {
            scheduled = false
            if (flushing || queue.isEmpty()) return
            flushing = true
            batch = queue.take(DeviceLogBatch.MAX_BATCH)
        }
        if (batch.isEmpty()) {
            synchronized(lock) { flushing = false }
            return
        }
        thread(name = "device-log-upload") {
            try { DeviceLogApi.send(batch) } catch (_: Throwable) {}
            var nextDelay = -1L
            synchronized(lock) {
                flushing = false
                if (!queue.isEmpty() && !scheduled) {
                    scheduled = true
                    nextDelay = if (queue.size() >= DeviceLogBatch.FLUSH_THRESHOLD) 0L else FLUSH_DELAY_MS
                }
            }
            if (nextDelay >= 0L) scheduleFlush(nextDelay)
        }
    }
}
