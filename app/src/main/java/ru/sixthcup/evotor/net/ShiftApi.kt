package ru.sixthcup.evotor.net

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import ru.sixthcup.evotor.BuildConfig
import java.net.HttpURLConnection
import java.net.URL

/**
 * API смены 6.7: табель, пожелания, рекомендация перерыва, команда, сводка.
 * Контракт — BACKEND-API.md. Вызывать с фона. Ничего не подставляем «вместо» ответа:
 * сеть/HTTP-ошибка → [Res.Fail], пустой ответ → пустой список/null (UI показывает «нет данных»).
 */
object ShiftApi {
    sealed class Res<out T> {
        data class Ok<T>(val value: T) : Res<T>()
        data class Fail(val message: String) : Res<Nothing>()
    }

    // ── модели ──
    /** Один день табеля текущего сотрудника: план + эффективный факт (read-only). */
    data class TsDay(
        val date: String,
        val status: String,
        val from: String?,
        val to: String?,
        val note: String?,
        val actualNames: List<String> = emptyList(),
        val actualMinutes: Int = 0,
        val match: String? = null,
        val warnings: List<String> = emptyList(),
        val planEmployeeName: String? = null,
        val approvalStatus: String? = null,
        val replacementPending: Boolean = false,
        val manualFact: Boolean = false,
        val plannedMinutes: Int = 0,
        val cashMinutes: Int = 0,
        val factSource: String? = null,
    ) {
        /** Номер дня месяца из `yyyy-MM-dd`. */
        val day: Int get() = date.takeLast(2).toIntOrNull() ?: 0
    }

    /** status: open | sent | approved | rejected | closed. */
    data class Wishes(val month: String, val status: String, val days: List<String>, val editable: Boolean, val limit: Int?, val deadline: String?)

    data class BreakRec(val from: String, val to: String, val reason: String?)

    data class BreakState(
        val recommendation: BreakRec?,
        val activeStart: String?,
        val activeStartedAt: Long?,
        val actualStart: String?,
        val actualEnd: String?,
        val actualMinutes: Int?,
        val status: String?,
        val staffLinked: Boolean,
    )

    data class Member(val name: String, val role: String?, val receipts: Int?, val revenueRub: Int?, val status: String? = null)

    data class Summary(
        val receipts: Int?, val revenueRub: Int?, val avgRub: Int?, val drinksPct: Int?,
        val hourly: List<Pair<Int, Int>>, val top: List<Pair<String, Int>>,
        val sessionFound: Boolean = true,
        val status: String? = null,
        val cashKopecks: Int? = null,
        val cardKopecks: Int? = null,
        val cashBalanceKopecks: Int? = null,
        val source: String? = null,
        val sessionNumber: String? = null,
    )

    data class TimesheetPage(val days: List<TsDay>, val staffLinked: Boolean, val employeeName: String?, val published: Boolean = true, val readOnly: Boolean = true, val storeName: String? = null)

    // ── запросы ──
    fun timesheet(fromIso: String, toIso: String): Res<List<TsDay>> =
        call("GET", "/api/devices/timesheet?from=$fromIso&to=$toIso", null).map { parseTimesheet(it) }

    fun timesheetPage(fromIso: String, toIso: String): Res<TimesheetPage> =
        call("GET", "/api/devices/timesheet?from=$fromIso&to=$toIso", null).map { parseTimesheetPage(it) }

    fun breakRecommendation(): Res<BreakRec?> =
        call("GET", "/api/devices/breaks/recommendation", null).map { parseBreak(it) }

    fun breakState(): Res<BreakState> =
        call("GET", "/api/devices/breaks/recommendation", null).map { parseBreakState(it) }

    fun startBreak(): Res<BreakState> =
        call("POST", "/api/devices/shift/breaks/start", "{}").map { parseBreakState(it) }

    fun endBreak(): Res<BreakState> =
        call("POST", "/api/devices/shift/breaks/end", "{}").map { parseBreakState(it) }

    fun team(sessionNumber: Long? = null): Res<List<Member>> {
        val q = sessionNumber?.let { "?sessionNumber=$it" } ?: ""
        return call("GET", "/api/devices/shift/team$q", null).map { parseTeam(it) }
    }

    fun summary(sessionNumber: Long? = null): Res<Summary> {
        val q = sessionNumber?.let { "?sessionNumber=$it" } ?: ""
        return call("GET", "/api/devices/shift/summary$q", null).map { parseSummary(it) }
    }

    fun opsLog(type: String, sumKopecks: Long, comment: String?, sessionNumber: Long?, clientId: String): Res<Boolean> {
        val body = JSONObject()
            .put("type", type)
            .put("sumKopecks", sumKopecks)
            .put("comment", comment ?: "")
            .put("clientId", clientId)
        if (sessionNumber != null) body.put("sessionNumber", sessionNumber.toString())
        return call("POST", "/api/devices/shift/ops-log", body.toString()).map { it.optBoolean("ok", true) }
    }

    // ── разбор (чистые функции, покрыты тестами) ──
    fun parseTimesheet(o: JSONObject): List<TsDay> {
        val a = o.optJSONArray("days") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val d = a.optJSONObject(i) ?: return@mapNotNull null
            val date = d.optString("date")
            if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(date)) return@mapNotNull null
            val actual = d.optJSONArray("actual") ?: JSONArray()
            val names = (0 until actual.length()).mapNotNull { j ->
                actual.optJSONObject(j)?.optStr("employeeName")?.takeIf { it.isNotBlank() }
            }.distinct()
            val actualMinutes = if (d.has("actualMinutes")) d.optInt("actualMinutes", 0) else (0 until actual.length()).sumOf { j -> actual.optJSONObject(j)?.optInt("minutes") ?: 0 }
            val manualFact = (0 until actual.length()).any { j ->
                val sk = actual.optJSONObject(j)?.optStr("sourceKind")
                sk == "manual" || sk == "manual_fact" || sk == "hours"
            }
            val warnings = d.optJSONArray("warnings")?.let { wa -> (0 until wa.length()).mapNotNull { wa.optString(it).takeIf { v -> v.isNotBlank() } } } ?: emptyList()
            TsDay(
                date, d.optString("status", "work"), d.optStr("from"), d.optStr("to"), d.optStr("note"),
                actualNames = names, actualMinutes = actualMinutes, match = d.optStr("match"), warnings = warnings,
                planEmployeeName = d.optStr("planEmployeeName"), approvalStatus = d.optStr("approvalStatus"),
                replacementPending = d.optBoolean("replacementPending", false), manualFact = manualFact,
            plannedMinutes = d.optInt("plannedMinutes", 0), cashMinutes = d.optInt("cashMinutes", 0), factSource = d.optStr("factSource"),
            )
        }
    }

    fun parseTimesheetPage(o: JSONObject): TimesheetPage = TimesheetPage(
        days = parseTimesheet(o),
        staffLinked = if (o.has("staffLinked")) o.optBoolean("staffLinked", true) else true,
        employeeName = o.optStr("employeeName"),
        published = if (o.has("published")) o.optBoolean("published", true) else true,
        readOnly = if (o.has("readOnly")) o.optBoolean("readOnly", true) else true,
        storeName = o.optStr("storeName"),
    )

    fun parseBreakState(o: JSONObject): BreakState {
        val rec = if (o.has("recommendation") && !o.isNull("recommendation")) {
            val r = o.optJSONObject("recommendation")
            if (r != null) {
                val from = r.optStr("from") ?: r.optStr("start")
                val to = r.optStr("to") ?: r.optStr("end")
                if (from != null && to != null) BreakRec(from, to, r.optStr("reason") ?: r.optStr("hint")) else null
            } else null
        } else parseBreak(o)
        val active = o.optJSONObject("active")
        val actual = o.optJSONObject("actual")
        return BreakState(
            recommendation = rec,
            activeStart = active?.optStr("start"),
            activeStartedAt = active?.optLongOrNull("startedAt"),
            actualStart = actual?.optStr("start"),
            actualEnd = actual?.optStr("end"),
            actualMinutes = actual?.optIntOrNull("minutes"),
            status = o.optStr("status"),
            staffLinked = if (o.has("staffLinked")) o.optBoolean("staffLinked", true) else true,
        )
    }

    fun parseWishes(o: JSONObject, month: String): Wishes {
        val a = o.optJSONArray("days") ?: JSONArray()
        val status = o.optString("status", "open").ifBlank { "open" }
        return Wishes(
            month = o.optStr("month") ?: month,
            status = status,
            days = (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() },
            editable = if (o.has("editable")) o.optBoolean("editable") else status == "open" || status == "draft",
            limit = if (o.has("limit") && !o.isNull("limit")) o.optInt("limit") else null,
            deadline = o.optStr("deadline"),
        )
    }

    fun parseBreak(o: JSONObject): BreakRec? {
        val r = if (o.has("recommendation")) o.optJSONObject("recommendation") else o
        if (r == null) return null
        val from = r.optStr("from") ?: return null
        val to = r.optStr("to") ?: return null
        return BreakRec(from, to, r.optStr("reason"))
    }

    fun parseTeam(o: JSONObject): List<Member> {
        val a = o.optJSONArray("people") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val p = a.optJSONObject(i) ?: return@mapNotNull null
            val name = p.optStr("name") ?: return@mapNotNull null
            Member(name, p.optStr("role"), p.optIntOrNull("receipts"), p.optIntOrNull("revenueRub"), p.optStr("status"))
        }
    }

    fun parseSummary(o: JSONObject): Summary {
        val h = o.optJSONArray("hourly") ?: JSONArray()
        val t = o.optJSONArray("top") ?: JSONArray()
        val shift = o.optJSONObject("shift")
        return Summary(
            receipts = o.optIntOrNull("receipts") ?: o.optIntOrNull("receiptsCount"),
            revenueRub = o.optIntOrNull("revenueRub"),
            avgRub = o.optIntOrNull("avgReceiptRub"),
            drinksPct = o.optIntOrNull("drinksSharePct"),
            hourly = (0 until h.length()).mapNotNull { i -> h.optJSONObject(i)?.let { it.optIntOrNull("hour")?.let { hr -> hr to (it.optIntOrNull("revenueRub") ?: 0) } } },
            top = (0 until t.length()).mapNotNull { i -> t.optJSONObject(i)?.let { x -> x.optStr("name")?.let { n -> n to (x.optIntOrNull("qty") ?: 0) } } },
            sessionFound = if (o.has("sessionFound")) o.optBoolean("sessionFound", true) else true,
            status = o.optStr("status") ?: shift?.optStr("status"),
            cashKopecks = o.optIntOrNull("cashKopecks"),
            cardKopecks = o.optIntOrNull("cardKopecks"),
            cashBalanceKopecks = o.optIntOrNull("cashBalanceKopecks"),
            source = o.optStr("source"),
            sessionNumber = shift?.optStr("sessionNumber") ?: o.optStr("sessionNumber"),
        )
    }

    // ── HTTP ──
    private fun call(method: String, path: String, body: String?): Res<JSONObject> {
        return try {
            val conn = URL(BuildConfig.API_BASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 4000
            conn.readTimeout = 8000
            conn.setRequestProperty("Accept", "application/json")
            DeviceHeaders.apply(conn)
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val status = conn.responseCode
            val text = (if (status in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (status in 200..299) {
                Res.Ok(if (text.isBlank()) JSONObject() else JSONObject(text))
            } else {
                val msg = try { JSONObject(text).optString("message") } catch (_: Throwable) { "" }
                Log.w("ShiftApi", "$method $path HTTP $status")
                Res.Fail(
                    msg.ifBlank {
                        when {
                            DeviceAuthPolicy.authFailure(status) -> DeviceAuthPolicy.authMessage(status)
                            status == 404 -> "Сервер пока не поддерживает этот раздел"
                            status == 429 -> "Слишком много запросов. Подождите минуту."
                            else -> "Ошибка сервера ($status)"
                        }
                    },
                )
            }
        } catch (e: Throwable) {
            Log.w("ShiftApi", "$method $path failed: ${e.message}")
            Res.Fail("Нет связи с сервером")
        }
    }

    private inline fun <T, R> Res<T>.map(f: (T) -> R): Res<R> = when (this) {
        is Res.Ok -> try { Res.Ok(f(value)) } catch (e: Throwable) { Res.Fail("Некорректный ответ сервера") }
        is Res.Fail -> this
    }

    private fun JSONObject.optStr(k: String): String? =
        if (!has(k) || isNull(k)) null else optString(k).trim().takeIf { it.isNotEmpty() }

    private fun JSONObject.optIntOrNull(k: String): Int? =
        if (!has(k) || isNull(k)) null else if (get(k) is Number) optDouble(k).toInt() else null

    private fun JSONObject.optLongOrNull(k: String): Long? =
        if (!has(k) || isNull(k)) null else if (get(k) is Number) optDouble(k).toLong() else null
}
