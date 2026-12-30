package ru.sixthcup.evotor.net

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import ru.sixthcup.evotor.BuildConfig
import ru.sixthcup.evotor.data.CardInfo
import ru.sixthcup.evotor.data.PhoneUtil
import java.net.HttpURLConnection
import java.net.URL

/**
 * Бонусная карта по телефону: lookup/register через тот же Evotor proxy, что и LoyaltyApi.
 * Секретов в APK нет; Authorization добавляет Cloud.
 */
object CustomersApi {

    /** Версия согласия на обработку телефона; требует backend. */
    const val CONSENT_VERSION = "v1"
    const val NO_CONNECTION_MESSAGE = "Нет связи с сервером, карту сейчас выдать нельзя"

    /** Кандидат из поиска по 4 цифрам: полного телефона и карты здесь нет by design. */
    data class SuffixMatch(
        val userId: Int,
        /** Код оператора + последние 4: `+7 999 ••• 45 67` — иначе матчи неразличимы. */
        val phoneHint: String? = null,
        val nickname: String? = null,
        val registeredAt: Long = 0L,
    )

    data class SuffixResult(
        val matches: List<SuffixMatch> = emptyList(),
        val truncated: Boolean = false,
        val httpStatus: Int = 0,
        val error: String? = null,
    ) {
        val ok: Boolean get() = error == null
    }

    /** Выбранный клиент: профиль + готовый телефонный resolve (резерв/`canRedeem`). */
    data class Selected(val profile: Profile, val loyalty: CardInfo)

    data class SelectResult(
        val selected: Selected? = null,
        val httpStatus: Int = 0,
        val error: String? = null,
    ) {
        val ok: Boolean get() = error == null && selected != null
    }

    data class Profile(
        val found: Boolean,
        val cardCode: String? = null,
        val cardId: String? = null,
        val balanceKopecks: Long = 0L,
        val effectiveEarnPercent: Int? = null,
        val earnSource: String? = null,
        val phoneMasked: String? = null,
        val created: Boolean = false,
        val httpStatus: Int = 0,
        val error: String? = null,
        /** id гостя; сервер отдаёт его в CustomerView (lookup/register/suffix/select). */
        val userId: Int? = null,
    ) {
        val ok: Boolean get() = error == null
    }

    fun lookup(phone: String): Profile = request("lookup", phone, consentVersion = null)
    fun register(phone: String, consentVersion: String): Profile = request("register", phone, consentVersion)

    /**
     * Поиск клиентов по последним 4 цифрам. Только чтение.
     * В списке маска с кодом оператора; полного телефона и `cardCode` сервер не отдаёт.
     */
    fun suffix(suffix: String): SuffixResult {
        val s = suffix.filter { it.isDigit() }
        if (s.length != 4) return SuffixResult(error = "invalid_suffix")
        if (DeviceAuthPolicy.blockedError(DeviceHeaders.ensureStoreUuid()) != null) {
            return SuffixResult(error = DeviceAuthPolicy.MISSING_STORE)
        }
        val raw = postJson("suffix", JSONObject().put("suffix", s))
        if (raw.status == 0) return SuffixResult(error = raw.text)
        return if (raw.status in 200..299) parseSuffix(raw.text, raw.status)
        else SuffixResult(httpStatus = raw.status, error = errorCodeOf(raw.text) ?: "http_error")
    }

    /**
     * Выбрать клиента из найденных. Сервер сам проверяет суффикс и делает телефонный
     * resolve — касса не присылает и не получает полный номер.
     */
    fun selectSuffix(suffix: String, userId: Int): SelectResult {
        val s = suffix.filter { it.isDigit() }
        if (s.length != 4 || userId <= 0) return SelectResult(error = "invalid_selection")
        if (DeviceAuthPolicy.blockedError(DeviceHeaders.ensureStoreUuid()) != null) {
            return SelectResult(error = DeviceAuthPolicy.MISSING_STORE)
        }
        val raw = postJson("suffix/select", JSONObject().put("suffix", s).put("userId", userId))
        if (raw.status == 0) return SelectResult(error = raw.text)
        return if (raw.status in 200..299) parseSelect(raw.text, raw.status)
        else SelectResult(httpStatus = raw.status, error = errorCodeOf(raw.text) ?: "http_error")
    }

    private fun request(path: String, phone: String, consentVersion: String?): Profile {
        val normalized = PhoneUtil.normalize(phone)
        if (!PhoneUtil.isValid(normalized)) {
            return Profile(found = false, error = "invalid_phone")
        }
        if (DeviceAuthPolicy.blockedError(DeviceHeaders.ensureStoreUuid()) != null) {
            Log.w("CustomersApi", "customers/$path blocked missing_store")
            return Profile(found = false, error = DeviceAuthPolicy.MISSING_STORE)
        }
        val body = JSONObject().put("phone", normalized).apply {
            if (consentVersion != null) {
                put("pdConsent", true)
                put("pdConsentVersion", consentVersion)
            }
        }
        val raw = postJson(path, body)
        if (raw.status == 0) return Profile(found = false, error = raw.text)
        return if (raw.status in 200..299) parse(raw.text, raw.status) else {
            val code = errorCodeOf(raw.text).orEmpty()
            Log.w("CustomersApi", "POST customers/$path HTTP ${raw.status} code=$code")
            Profile(found = false, httpStatus = raw.status, error = errorText(raw.status, code))
        }
    }

    /** HTTP-ответ без исключений; `status = 0` — сеть/таймаут, причина в `text`. */
    private data class Raw(val status: Int, val text: String)

    private fun postJson(path: String, body: JSONObject): Raw {
        var conn: HttpURLConnection? = null
        return try {
            val url = BuildConfig.API_BASE_URL.trimEnd('/') + "/api/devices/customers/$path"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 4000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                DeviceHeaders.apply(this)
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val text = (if (status in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            Raw(status, text)
        } catch (e: Throwable) {
            Log.e("CustomersApi", "customers/$path failed", e)
            Raw(0, if (e is java.net.SocketTimeoutException) "timeout" else "network")
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) {}
        }
    }

    private fun errorCodeOf(body: String): String? =
        runCatching { JSONObject(body).optString("error") }.getOrNull()?.takeIf { it.isNotBlank() }

    /** Публичный для тестов: ответ может быть плоским или `{profile:{...}}`. */
    internal fun parse(body: String, status: Int = 200): Profile {
        val root = runCatching { JSONObject(body) }.getOrElse {
            return Profile(found = false, httpStatus = status, error = "bad_response")
        }
        if (root.has("ok") && !root.optBoolean("ok", true)) {
            return Profile(
                found = false,
                httpStatus = status,
                error = root.optString("error").ifBlank { "server_error" },
            )
        }
        val o = root.optJSONObject("profile")
            ?: root.optJSONObject("customer")
            ?: root.optJSONObject("result")
            ?: root
        return parseProfile(o, status, root.optBoolean("found", false))
    }

    /** Разбор профиля клиента из готового JSON: lookup/register/select используют один код. */
    internal fun parseProfile(o: JSONObject, status: Int, defaultFound: Boolean = false): Profile {
        val found = o.optBoolean("found", defaultFound)
        fun str(vararg keys: String): String? {
            for (k in keys) {
                if (o.has(k) && !o.isNull(k)) {
                    val v = o.optString(k).trim()
                    if (v.isNotEmpty()) return v
                }
            }
            return null
        }
        fun long(vararg keys: String): Long? {
            for (k in keys) {
                if (o.has(k) && !o.isNull(k)) {
                    val v = o.optLong(k, Long.MIN_VALUE)
                    if (v != Long.MIN_VALUE) return v
                }
            }
            return null
        }
        fun int(vararg keys: String): Int? {
            for (k in keys) {
                if (o.has(k) && !o.isNull(k)) {
                    val v = o.optInt(k, Int.MIN_VALUE)
                    if (v != Int.MIN_VALUE) return v
                }
            }
            return null
        }
        return Profile(
            found = found,
            cardCode = str("cardCode", "card_code", "code"),
            cardId = str("cardId", "card_id", "id"),
            balanceKopecks = long("balanceKopecks", "balance_kopecks", "balance", "cashback", "bonusBalanceKopecks") ?: 0L,
            effectiveEarnPercent = int("effectiveEarnPercent", "effective_earn_percent", "earnPercent", "percent"),
            earnSource = str("earnSource", "earn_source"),
            // В UI и кэш кладём только маску, даже если сервер вернул полный номер.
            phoneMasked = PhoneUtil.masked(str("phoneMasked", "phone_masked", "phone").orEmpty()).ifEmpty { null },
            created = o.optBoolean("created", false),
            httpStatus = status,
            userId = int("userId", "user_id")?.takeIf { it > 0 },
        )
    }

    /** Публичный для тестов: разбор ответа списка клиентов по 4 цифрам. */
    internal fun parseSuffix(body: String, status: Int = 200): SuffixResult {
        val root = runCatching { JSONObject(body) }.getOrElse {
            return SuffixResult(httpStatus = status, error = "bad_response")
        }
        if (root.has("ok") && !root.optBoolean("ok", true)) {
            return SuffixResult(httpStatus = status, error = root.optString("error").ifBlank { "server_error" })
        }
        val arr = root.optJSONArray("matches") ?: JSONArray()
        val out = ArrayList<SuffixMatch>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val userId = o.optInt("userId", 0)
            if (userId <= 0) continue
            out.add(
                SuffixMatch(
                    userId = userId,
                    phoneHint = o.optString("phoneHint").takeIf { it.isNotBlank() },
                    nickname = o.optString("nickname").takeIf { it.isNotBlank() },
                    registeredAt = o.optLong("registeredAt", 0L),
                ),
            )
        }
        return SuffixResult(out, root.optBoolean("truncated", false), status)
    }

    /** Публичный для тестов: разбор выбранного клиента (`profile` + `loyalty`). */
    internal fun parseSelect(body: String, status: Int = 200): SelectResult {
        val root = runCatching { JSONObject(body) }.getOrElse {
            return SelectResult(httpStatus = status, error = "bad_response")
        }
        if (!root.optBoolean("ok", false)) {
            return SelectResult(httpStatus = status, error = root.optString("error").ifBlank { "server_error" })
        }
        val profileJson = root.optJSONObject("profile")
            ?: return SelectResult(httpStatus = status, error = "bad_response")
        val loyaltyJson = root.optJSONObject("loyalty")
            ?: return SelectResult(httpStatus = status, error = "bad_response")
        val profile = parseProfile(profileJson, status, defaultFound = true)
        if (!profile.ok) return SelectResult(httpStatus = status, error = profile.error)
        if (profile.cardCode.isNullOrBlank()) return SelectResult(httpStatus = status, error = "card_code_missing")
        // Телефонный resolve: credential пустой — личность карты берётся из cardCode.
        val loyalty = LoyaltyApi.parseResolve(loyaltyJson, "", "PHONE")
        if (loyalty.code.isEmpty()) return SelectResult(httpStatus = status, error = "bad_response")
        return SelectResult(Selected(profile, loyalty), status)
    }

    /** Текст для кассира: без стека и без внутренних кодов. */
    fun errorText(status: Int, code: String? = null): String {
        val c = code?.trim()?.lowercase().orEmpty()
        return when {
            c == "invalid_suffix" -> "Введите ровно 4 последние цифры номера."
            c == "customer_not_found" -> "Клиент не найден. Обновите поиск."
            c == "invalid_selection" -> "Выберите клиента из списка."
            c == "invalid_phone" || status == 400 -> "Проверьте номер телефона: нужен российский номер из 11 цифр."
            c == "consent_required" -> "Нужно согласие клиента на обработку телефона."
            c == DeviceAuthPolicy.MISSING_STORE -> DeviceAuthPolicy.missingStoreMessage()
            c == "unauthorized" || status == 401 || status == 403 -> DeviceAuthPolicy.authMessage(status)
            c == "rate_limited" || status == 429 -> "Слишком много запросов. Подождите минуту и повторите."
            status == 503 || c == "service_unavailable" -> "Сервис бонусов временно недоступен. Повторите позже."
            c == "network" -> "Нет связи с сервером. Проверьте интернет."
            c == "timeout" -> "Сервер не ответил вовремя. Повторите."
            c == "bad_response" -> "Сервер вернул непонятный ответ. Повторите."
            status >= 500 -> "Ошибка сервиса бонусов ($status). Повторите позже."
            c.isNotEmpty() -> "Не удалось выполнить запрос: $c"
            else -> "Не удалось выполнить запрос ($status)."
        }
    }
}
