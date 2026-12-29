package ru.sixthcup.evotor.net

import android.util.Log
import org.json.JSONObject
import ru.sixthcup.evotor.BuildConfig
import ru.sixthcup.evotor.data.CardInfo
import ru.sixthcup.evotor.data.VoucherJson
import java.net.HttpURLConnection
import java.net.URL

/**
 * Calls our backend through the Evotor cloud proxy (HTTPS only, ports 80/443, no WebSocket).
 * The cloud injects the Authorization header configured in the developer cabinet, so there is
 * NO secret in this APK. Timeouts stay below the cloud limits (5 s connect / 10 s read).
 * Blocking: call from a background thread only.
 */
object LoyaltyApi {
    /** QR-токен или числовой код карты: для ручного кода списание по-прежнему запрещено на кассе. */
    fun resolve(code: String): CardInfo {
        val isToken = code.contains('.')
        return postResolve(
            body = JSONObject().put("code", code),
            credential = code,
            isToken = isToken,
            identifiedBy = null,
            logLabel = "resolve",
        )
    }

    /**
     * Телефонный сценарий кассы: backend сам находит/создаёт карту по номеру.
     * Это не числовой код карты и не device-proof: phone передаётся отдельным полем,
     * а `canRedeem` из ответа — единственное разрешение на списание.
     */
    fun resolveByPhone(phone: String): CardInfo = postResolve(
        body = JSONObject().put("phone", phone),
        credential = "",
        isToken = false,
        identifiedBy = "PHONE",
        logLabel = "resolve_phone",
    )

    private fun postResolve(
        body: JSONObject,
        credential: String,
        isToken: Boolean,
        identifiedBy: String?,
        logLabel: String,
    ): CardInfo {
        val startedAt = System.currentTimeMillis()
        if (DeviceAuthPolicy.blockedError(DeviceHeaders.ensureStoreUuid()) != null) {
            Log.w("LoyaltyApi", "$logLabel blocked missing_store")
            return offline(
                code = credential,
                isToken = isToken,
                note = DeviceAuthPolicy.missingStoreMessage(),
                drop = true,
                errorCode = DeviceAuthPolicy.MISSING_STORE,
            )
        }
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(BuildConfig.API_BASE_URL.trimEnd('/') + "/api/devices/loyalty/resolve").openConnection() as HttpURLConnection)
            conn.requestMethod = "POST"
            conn.connectTimeout = 4000
            conn.readTimeout = 6000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            DeviceHeaders.apply(conn)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val text = (if (status in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            val o = try { JSONObject(text) } catch (_: Throwable) { JSONObject() }
            if (status == 200 && o.optBoolean("ok")) {
                parseResolve(o, credential, identifiedBy)
            } else {
                // Серверная ошибка нашего API (не проблема карты) — отдельное событие в журнале.
                if (status >= 500 || status == 401 || status == 403) {
                    Log.e(
                        "LoyaltyApi",
                        "http_error POST /api/devices/loyalty/resolve $logLabel code=$status ms=${System.currentTimeMillis() - startedAt}",
                    )
                }
                val reason = o.optString("error").ifBlank { o.optString("code") }.ifBlank { null }
                // Unknown/invalid card: do not attach it to the receipt at all.
                offline(credential, isToken, resolveErrorText(status, reason), drop = resolveDrop(status), errorCode = reason)
            }
        } catch (e: Throwable) {
            offline(credential, isToken, if (e is java.net.SocketTimeoutException) "Сервер не ответил вовремя." else "Нет связи с сервером.", drop = false)
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) {}
        }
    }

    /**
     * Разбор успешного ответа `resolve`. Читаем все известные алиасы: backend уже переименовывал
     * поля (`paid_total` → `paidCups`), а ручной код отдаёт остаток цикла — без `paidTotal`
     * прогресс не восстановить.
     */
    internal fun parseResolve(o: JSONObject, code: String, identifiedBy: String? = null): CardInfo {
        val cardCode = o.optString("cardCode")
        // Для phone-запроса credential пустой: личность карты приходит в cardCode.
        val actualCode = code.trim().ifBlank { cardCode.trim() }
        val kind = o.optString("kind").trim().takeIf { it == "token" || it == "code" }
            ?: if (actualCode.contains('.')) "token" else "code"
        val serverIdentifiedBy = o.optString("identifiedBy").trim()
            .takeIf { it == "PHONE" || it == "QR" || it == "CODE" }
        return CardInfo(
        code = actualCode,
        cardCode = o.optString("cardCode"),
        paidCups = intOf(o, "paidCups", "cups", "cupsTowardFree", "paid") ?: 0,
        cupsForFree = intOf(o, "cupsForFree", "cups_for_free", "goal")?.takeIf { it > 0 } ?: 5,
        freeAvailable = intOf(o, "freeAvailable", "free_available") ?: 0,
        cashbackKopecks = longOf(o, "balanceKopecks", "balance_kopecks", "balance", "cashback", "cashbackKopecks", "cashback_kopecks") ?: 0L,
        balanceKopecks = longOf(o, "balanceKopecks", "balance_kopecks", "balance", "cashback", "cashbackKopecks", "cashback_kopecks") ?: 0L,
        reservationId = if (!o.has("reservationId") || o.isNull("reservationId")) null
        else o.optString("reservationId").ifBlank { null },
        reservationExpiresAt = longOf(o, "reservationExpiresAt", "reservation_expires_at") ?: 0L,
        freeStatus = o.optString("freeStatus", "NONE"),
        // Старый backend без поля: QR-токен считаем правомочным, код — нет.
        canRedeem = o.optBoolean("canRedeem", kind != "code"),
        kind = kind,
        identifiedBy = identifiedBy ?: serverIdentifiedBy ?: if (kind == "token") "QR" else "CODE",
        effectiveEarnPercent = intOf(o, "effectiveEarnPercent", "effective_earn_percent", "earnPercent", "percent"),
        phoneMasked = o.optString("phoneMasked", o.optString("phone_masked")).trim().takeIf { it.isNotEmpty() },
        // Сервер пока не присылает seq; поле читается на будущее и не влияет на чек.
        seq = intOf(o, "seq")?.takeIf { it > 0 },
        paidTotal = intOf(o, "paidTotal", "paid_total")?.takeIf { it >= 0 },
        freeUsed = intOf(o, "freeUsed", "free_used")?.takeIf { it >= 0 },
        // Отсутствие поля — не ошибка: старый backend просто не присылает ваучеры.
        vouchers = VoucherJson.parse(o.optJSONArray("vouchers")),
        )
    }

    private fun intOf(o: JSONObject, vararg keys: String): Int? {
        for (k in keys) {
            if (!o.has(k) || o.isNull(k)) continue
            val v = o.optInt(k, Int.MIN_VALUE)
            if (v != Int.MIN_VALUE) return v
        }
        return null
    }

    private fun longOf(o: JSONObject, vararg keys: String): Long? {
        for (k in keys) {
            if (!o.has(k) || o.isNull(k)) continue
            val v = o.optLong(k, Long.MIN_VALUE)
            if (v != Long.MIN_VALUE) return v
        }
        return null
    }

    /**
     * Текст для кассира по ответу resolve. Различаем только то, что сервер уже различает
     * (`{ "error": "<code>" }`), иначе остаётся прежняя общая формулировка.
     */
    internal fun resolveErrorText(status: Int, code: String?): String = when {
        code == "card_blocked" -> "Карта заблокирована."
        code == "card_not_found" || code == "invalid_card" ->
            "Карта не найдена. Проверьте номер или отсканируйте QR."
        code == "proxy_not_configured" -> "Сервер лояльности не настроен. Обратитесь к администратору."
        code == "rate_limited" || status == 429 -> "Слишком много запросов к карте. Подождите минуту и повторите."
        code == "reservation_conflict" -> "Карта уже используется в другом чеке. Завершите его и повторите."
        status == 400 || status == 404 -> "Карта не найдена или недействительна. Проверьте номер или QR."
        status == 401 || status == 403 -> DeviceAuthPolicy.authMessage(status)
        status == 503 -> "Сервер лояльности временно недоступен (503). Повторите позже."
        status >= 500 -> "Сервер лояльности временно недоступен ($status)."
        else -> "Неожиданный ответ сервера ($status)."
    }

    /**
     * Карту не прикрепляем к чеку при любом HTTP-отказе: 401/403, 404, 429, 5xx.
     * Подписанный QR остаётся только при сетевом исключении/таймауте — это отдельная ветка catch.
     */
    internal fun resolveDrop(status: Int): Boolean = DeviceAuthPolicy.dropCard(status)

    /**
     * Server unreachable: a signed QR still goes into the receipt so the cup can be credited after the sale
     * (the backend verifies the signature itself) — but WITHOUT any bonus. A bare number is not accepted offline.
     */
    private fun offline(code: String, isToken: Boolean, note: String, drop: Boolean, errorCode: String? = null): CardInfo =
        CardInfo(code = if (drop || !isToken) "" else code, cardCode = "", paidCups = 0, cupsForFree = 5, freeAvailable = 0,
            cashbackKopecks = 0, reservationId = null, reservationExpiresAt = 0, freeStatus = if (drop) "ERROR" else "OFFLINE",
            note = note, errorCode = errorCode)
}
