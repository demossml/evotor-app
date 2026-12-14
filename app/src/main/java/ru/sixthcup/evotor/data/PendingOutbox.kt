package ru.sixthcup.evotor.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import ru.sixthcup.evotor.net.KitchenApi

/**
 * Небольшой durable-outbox для операций, которые не должны теряться после kill:
 * mark-paid предзаказа и создание kitchen-заказа. Хранится в SharedPreferences через commit().
 */
object PendingOutbox {
    private const val PREF = "sixthcup_outbox"
    private const val KEY = "tasks"
    private const val DEAD_KEY = "dead"
    const val MAX_TASKS = 50
    const val MAX_ATTEMPTS = 20

    data class Task(val id: String, val type: String, val payload: JSONObject, val attempts: Int = 0)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    @Synchronized
    fun list(ctx: Context): List<Task> {
        val raw = prefs(ctx).getString(KEY, null) ?: return emptyList()
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Task(id, o.optString("type"), o.optJSONObject("payload") ?: JSONObject(), o.optInt("attempts", 0))
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    @Synchronized
    private fun save(ctx: Context, tasks: List<Task>) {
        val a = JSONArray()
        tasks.forEach { t ->
            a.put(JSONObject().put("id", t.id).put("type", t.type).put("attempts", t.attempts).put("payload", t.payload))
        }
        prefs(ctx).edit().putString(KEY, a.toString()).commit()
    }

    private fun ensureCapacity(ctx: Context) {
        val cur = list(ctx)
        if (cur.size >= MAX_TASKS) {
            val drop = cur.take(cur.size - MAX_TASKS + 1)
            val dead = prefs(ctx).getString(DEAD_KEY, null) ?: "[]"
            val arr = try { JSONArray(dead) } catch (_: Throwable) { JSONArray() }
            drop.forEach { t -> arr.put(JSONObject().put("id", t.id).put("type", t.type).put("payload", t.payload).put("deadAt", System.currentTimeMillis())) }
            while (arr.length() > MAX_TASKS) arr.remove(0)
            prefs(ctx).edit().putString(DEAD_KEY, arr.toString()).commit()
            save(ctx, cur.drop(drop.size))
        }
    }

    /** Увеличить счётчик попыток; после MAX_ATTEMPTS задача уходит в dead-letter. */
    @Synchronized
    fun bumpAttempt(ctx: Context, id: String): Boolean {
        val cur = list(ctx)
        val task = cur.firstOrNull { it.id == id } ?: return false
        if (task.attempts + 1 >= MAX_ATTEMPTS) {
            val dead = prefs(ctx).getString(DEAD_KEY, null) ?: "[]"
            val arr = try { JSONArray(dead) } catch (_: Throwable) { JSONArray() }
            arr.put(JSONObject().put("id", task.id).put("type", task.type).put("payload", task.payload).put("deadAt", System.currentTimeMillis()))
            while (arr.length() > MAX_TASKS) arr.remove(0)
            prefs(ctx).edit().putString(DEAD_KEY, arr.toString()).commit()
            save(ctx, cur.filterNot { it.id == id })
            return false
        }
        save(ctx, cur.map { if (it.id == id) it.copy(attempts = it.attempts + 1) else it })
        return true
    }

    @Synchronized
    fun enqueueMarkPaid(ctx: Context, orderId: String): String {
        val existing = list(ctx).firstOrNull { it.type == "mark_paid" && it.payload.optString("orderId") == orderId }
        if (existing != null) return existing.id
        ensureCapacity(ctx)
        val id = "mp:$orderId"
        save(ctx, list(ctx) + Task(id, "mark_paid", JSONObject().put("orderId", orderId)))
        return id
    }

    @Synchronized
    fun enqueueKitchen(
        ctx: Context,
        clientOrderId: String,
        storeUuid: String,
        lines: List<KitchenApi.Line>,
        totalKopecks: Long,
        queueOrderId: String?,
    ): String {
        val id = "kitchen:$clientOrderId"
        val existing = list(ctx).firstOrNull { it.id == id }
        if (existing != null) return id
        val a = JSONArray()
        lines.forEach { l ->
            val mods = JSONArray(); l.mods.forEach { mods.put(it) }
            a.put(JSONObject().put("name", l.name).put("qty", l.qty).put("mods", mods).put("note", l.note ?: JSONObject.NULL))
        }
        ensureCapacity(ctx)
        val payload = JSONObject()
            .put("clientOrderId", clientOrderId)
            .put("storeUuid", storeUuid)
            .put("lines", a)
            .put("totalKopecks", totalKopecks)
            .put("queueOrderId", queueOrderId ?: JSONObject.NULL)
        save(ctx, list(ctx) + Task(id, "kitchen", payload))
        return id
    }

    @Synchronized
    fun remove(ctx: Context, id: String) {
        save(ctx, list(ctx).filterNot { it.id == id })
    }

    fun kitchenLines(task: Task): List<KitchenApi.Line> {
        val a = task.payload.optJSONArray("lines") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val mods = o.optJSONArray("mods")?.let { arr -> (0 until arr.length()).map { arr.optString(it) } } ?: emptyList()
            KitchenApi.Line(o.optString("name"), o.optInt("qty", 1), mods, o.optString("note").takeIf { it.isNotBlank() && it != "null" })
        }
    }
}
