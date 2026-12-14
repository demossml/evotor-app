package ru.sixthcup.evotor.data

import android.content.Context
import org.json.JSONObject
import ru.sixthcup.evotor.net.KitchenApi
import java.io.File

/**
 * Состояние последнего kitchen-заказа на этой кассе и одна повторная попытка create.
 *
 * Живёт в памяти: касса показывает номер и статус текущего заказа, историю хранит backend.
 * Ошибка сети не должна ломать продажу — [createWithRetry] возвращает null и пишет лог.
 */
object KitchenQueue {

    data class Last(
        val orderId: String,
        val queueNumber: String,
        val status: String,
        val at: Long = System.currentTimeMillis(),
    ) {
        val done: Boolean get() = KitchenApi.isDone(status)
    }

    @Volatile
    private var last: Last? = null
    private var ctx: Context? = null

    /** Восстановить последний kitchen-заказ после kill процесса. */
    fun attach(context: Context) {
        if (ctx != null) return
        ctx = context.applicationContext
        last = load(ctx!!)
    }

    fun last(): Last? = last

    fun remember(created: KitchenApi.Created) {
        last = Last(created.id, created.queueNumber, created.status)
        persist()
    }

    /** Обновить статус, если он относится к текущему заказу. */
    fun applyStatus(update: KitchenApi.Status) {
        val cur = last ?: return
        if (cur.orderId != update.id) return
        last = cur.copy(status = update.status.ifBlank { cur.status })
        persist()
    }

    fun clear() {
        last = null
        persist()
    }

    private fun file(c: Context): File = File(c.filesDir, "kitchen_last.json")

    private fun persist() {
        val c = ctx ?: return
        try {
            val value = last
            if (value == null) {
                file(c).delete()
                return
            }
            val o = JSONObject()
                .put("id", value.orderId)
                .put("queue", value.queueNumber)
                .put("status", value.status)
                .put("at", value.at)
            AtomicFile.writeText(file(c), o.toString())
        } catch (_: Throwable) {
        }
    }

    private fun load(c: Context): Last? {
        return try {
            val text = AtomicFile.readText(file(c)) ?: return null
            val o = JSONObject(text)
            val id = o.optString("id")
            if (id.isBlank()) return null
            Last(
                orderId = id,
                queueNumber = o.optString("queue"),
                status = o.optString("status"),
                at = o.optLong("at", System.currentTimeMillis()),
            )
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Одна повторная попытка при сетевой/серверной ошибке. `attempts = 2` (первая + retry).
     * Финальный 4xx не повторяется. Возвращает последний результат.
     */
    internal fun attempt(
        attempts: Int = 2,
        send: (Int) -> KitchenApi.Result<KitchenApi.Created>,
    ): KitchenApi.Result<KitchenApi.Created> {
        var result: KitchenApi.Result<KitchenApi.Created> =
            KitchenApi.Result.Err("not started", retryable = false)
        var i = 1
        while (i <= attempts.coerceAtLeast(1)) {
            result = send(i)
            if (result is KitchenApi.Result.Ok) return result
            if (result is KitchenApi.Result.Err && !result.retryable) return result
            i++
        }
        return result
    }

    /** create c ретраем; null — заказ не создан (продажа уже прошла, откатывать нечего). */
    fun createWithRetry(
        clientOrderId: String,
        storeUuid: String,
        lines: List<KitchenApi.Line>,
        totalKopecks: Long?,
        queueOrderId: String?,
        onError: (String) -> Unit = {},
    ): KitchenApi.Created? {
        val result = attempt {
            KitchenApi.create(
                clientOrderId = clientOrderId,
                storeUuid = storeUuid,
                lines = lines,
                totalKopecks = totalKopecks,
                queueOrderId = queueOrderId,
            )
        }
        return when (result) {
            is KitchenApi.Result.Ok -> result.value.also { remember(it) }
            is KitchenApi.Result.Err -> {
                onError("kitchen not created: ${result.error} status=${result.httpStatus}")
                null
            }
        }
    }
}
