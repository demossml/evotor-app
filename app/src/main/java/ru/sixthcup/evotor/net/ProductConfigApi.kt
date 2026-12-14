package ru.sixthcup.evotor.net

import android.util.Log
import org.json.JSONObject
import ru.sixthcup.evotor.BuildConfig
import ru.sixthcup.evotor.data.AdditionOption
import ru.sixthcup.evotor.data.AdditionScheme
import ru.sixthcup.evotor.data.AdditionsConfig
import ru.sixthcup.evotor.data.ChoiceConfig
import ru.sixthcup.evotor.data.ChoiceOption
import ru.sixthcup.evotor.data.ChoiceScheme
import ru.sixthcup.evotor.data.MilkOption
import ru.sixthcup.evotor.data.MilkScheme
import ru.sixthcup.evotor.data.MilkConfig
import ru.sixthcup.evotor.data.ProductConfig
import ru.sixthcup.evotor.data.VolumeOption
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL

/**
 * Конфигурация конкретного товара из backend через тот же прокси Evotor Cloud, что и каталог.
 *
 * `GET /api/devices/products/{productId}/configuration?storeUuid=…`
 *
 * Авторизацию добавляет облако: в APK нет ни токенов, ни заголовков `Authorization`.
 * Таймауты — под ограничения прокси (connect ≤ 5 с, read ≤ 10 с). Вызывать только с фона.
 */
/**
 * Право кассы добавить товар в чек **без** окна конфигурации.
 *
 * Только явное подтверждение сервера (`ok`, схем нет) даёт это право. Сетевая ошибка,
 * 404 и отсутствие `productId` — не дают: у товара может быть обязательная схема молока,
 * и молчаливая продажа обошла бы её.
 */
object ProductConfigPolicy {
    fun silentAddAllowed(result: ProductConfigApi.FetchResult?): Boolean {
        if (result == null) return false
        return result.config != null && result.noConfiguration
    }
}

object ProductConfigApi {
    private const val TAG = "ProductConfig"
    const val SCHEMA_VERSION = 1
    private const val TIMEOUT_CONNECT_MS = 5000
    private const val TIMEOUT_READ_MS = 10000

    data class FetchResult(
        val config: ProductConfig?,
        val httpStatus: Int = 0,
        val error: String? = null,
        /** 404 — маршрут не реализован на backend: работаем по старой схеме каталога. */
        val unsupported: Boolean = false,
        /** 200, но JSON не содержит ни объёмов, ни схем — обычное добавление товара. */
        val noConfiguration: Boolean = false,
    )

    fun fetch(productId: Int, storeUuid: String): FetchResult {
        if (productId <= 0 || storeUuid.isBlank()) return FetchResult(null, 0, "bad request")
        var conn: HttpURLConnection? = null
        return try {
            val url = BuildConfig.API_BASE_URL.trimEnd('/') +
                "/api/devices/products/$productId/configuration?storeUuid=" + android.net.Uri.encode(storeUuid)
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_CONNECT_MS
                readTimeout = TIMEOUT_READ_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-Evotor-Store-Uuid", storeUuid)
            }
            DeviceHeaders.apply(conn)
            val status = conn.responseCode
            val body = (if (status in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            when {
                status == 404 -> {
                    Log.i(TAG, "config_unsupported product=$productId status=404")
                    FetchResult(null, status, "HTTP 404", unsupported = true)
                }
                status == 401 || status == 403 -> {
                    Log.w(TAG, "config_forbidden product=$productId status=$status")
                    FetchResult(null, status, "Нет доступа к конфигурации товара (HTTP $status)")
                }
                status == 429 -> {
                    Log.w(TAG, "config_rate_limited product=$productId")
                    FetchResult(null, status, "Сервер перегружен, повторите через минуту")
                }
                status !in 200..299 -> {
                    Log.w(TAG, "config_http product=$productId status=$status len=${body.length}")
                    FetchResult(null, status, "Ошибка сервера (HTTP $status)")
                }
                else -> parse(body, productId, storeUuid, status)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "config_failed product=$productId", e)
            FetchResult(null, 0, e.message ?: e.javaClass.simpleName)
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) {}
        }
    }

    /** Разбор ответа. Публичный для тестов: повреждённый JSON не должен ронять кассу. */
    fun parse(body: String, expectedProductId: Int, expectedStoreUuid: String, httpStatus: Int = 200): FetchResult =
        try {
            val root = JSONObject(body)
            if (!root.optBoolean("ok", true)) {
                FetchResult(null, httpStatus, root.optString("error").ifBlank { "ok=false" })
            } else {
                val schema = root.optInt("schemaVersion", 0)
                if (schema != SCHEMA_VERSION) {
                    Log.w(TAG, "config_schema_mismatch got=$schema expected=$SCHEMA_VERSION")
                    FetchResult(null, httpStatus, "Несовместимая версия конфигурации ($schema)")
                } else {
                    // Обязательные поля проверяем по типу и значению; отсутствующее поле
                    // не подменяем ожидаемым — конфигурация отклоняется.
                    val storeRaw = root.opt("storeUuid")
                    val storeUuid = (storeRaw as? String)?.trim().orEmpty()
                    val pidRaw = root.opt("productId")
                    val productId = when (pidRaw) {
                        is Int -> pidRaw
                        is Long -> pidRaw.toInt()
                        else -> 0
                    }
                    when {
                        storeUuid.isEmpty() -> {
                            Log.w(TAG, "config_store_missing product=$expectedProductId type=${storeRaw?.javaClass?.simpleName}")
                            FetchResult(null, httpStatus, "В ответе нет торговой точки")
                        }
                        expectedStoreUuid.isNotEmpty() && !storeUuid.equals(expectedStoreUuid, ignoreCase = true) -> {
                            Log.w(TAG, "config_store_mismatch want=$expectedStoreUuid got=$storeUuid")
                            FetchResult(null, httpStatus, "Конфигурация другой точки")
                        }
                        productId <= 0 -> {
                            Log.w(TAG, "config_product_missing type=${pidRaw?.javaClass?.simpleName}")
                            FetchResult(null, httpStatus, "В ответе нет идентификатора товара")
                        }
                        // Q9: чужой товар приходит при ошибке на сервере или подмене кэша.
                        productId != expectedProductId -> {
                            Log.w(TAG, "config_product_mismatch want=$expectedProductId got=$productId")
                            FetchResult(null, httpStatus, "Конфигурация другого товара")
                        }
                        else -> {
                            val config = ProductConfig(
                                schemaVersion = schema,
                                storeUuid = storeUuid,
                                productId = productId,
                                volumes = parseVolumes(root.optJSONArray("volumes")),
                                milk = parseMilk(root.optJSONObject("milk")),
                                additions = parseAdditions(root.optJSONObject("additions")),
                                choice = parseChoice(root.optJSONObject("choices")),
                                configErrors = parseConfigErrors(root.optJSONArray("configErrors")),
                                configHash = root.optString("configHash"),
                            )
                            val empty = config.volumes.size <= 1 && config.milk == null && config.additions == null && config.choice == null
                            Log.i(
                                TAG,
                                "config_ok product=$productId volumes=${config.volumes.size} " +
                                    "milk=${config.milk?.byProductId?.values?.sumOf { it.options.size } ?: 0} " +
                                    "additions=${config.additions?.byProductId?.values?.sumOf { it.options.size } ?: 0} " +
                                    "store=${config.storeUuid}",
                            )
                            FetchResult(config, httpStatus, null, noConfiguration = empty)
                        }
                    }
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "config_parse_failed ${e.javaClass.simpleName}")
            FetchResult(null, httpStatus, "Некорректный ответ конфигурации")
        }

    /** `configErrors: ["links"]` или `[{"code":"links"}]` — коды, а не готовый текст. */
    private fun parseConfigErrors(a: org.json.JSONArray?): List<String> {
        if (a == null) return emptyList()
        val out = ArrayList<String>(a.length())
        for (i in 0 until a.length()) {
            val raw = a.opt(i)
            val code = when (raw) {
                is String -> raw
                is JSONObject -> raw.optString("code").ifBlank { raw.optString("error") }
                else -> ""
            }.trim()
            if (code.isNotEmpty()) out.add(code)
        }
        return out
    }

    private fun parseVolumes(a: org.json.JSONArray?): List<VolumeOption> {
        if (a == null) return emptyList()
        val out = ArrayList<VolumeOption>(a.length())
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val uuid = strOrNull(o, "evotorUuid")
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            out.add(
                VolumeOption(
                    productId = o.optInt("productId", 0),
                    evotorUuid = uuid,
                    name = name,
                    label = o.optString("label").ifBlank { name },
                    sizeValue = if (o.has("sizeValue") && !o.isNull("sizeValue")) o.optInt("sizeValue") else null,
                    sizeUnit = strOrNull(o, "sizeUnit"),
                    priceRub = if (o.has("priceRub") && !o.isNull("priceRub")) money(o.optString("priceRub")) else null,
                    available = if (o.has("available")) o.optBoolean("available", true) else true,
                    notReadyReason = strOrNull(o, "notReadyReason"),
                ),
            )
        }
        return out
    }

    private fun parseMilk(o: JSONObject?): MilkConfig? {
        if (o == null || o == JSONObject.NULL) return null
        val byProduct = linkedMapOf<Int, MilkScheme>()
        val map = o.optJSONObject("byProductId") ?: JSONObject()
        for (key in map.keys()) {
            val pid = key.toIntOrNull() ?: continue
            val scheme = map.optJSONObject(key) ?: continue
            byProduct[pid] = MilkScheme(
                schemeId = if (scheme.has("schemeId") && !scheme.isNull("schemeId")) scheme.optInt("schemeId") else null,
                options = parseMilkOptions(scheme.optJSONArray("options")),
            )
        }
        // Схема без единой опции — то же, что «не назначена»: пустые секции не рисуем.
        if (byProduct.values.all { it.options.isEmpty() }) return null
        return MilkConfig(required = o.optBoolean("required", false), byProductId = byProduct)
    }

    private fun parseMilkOptions(a: org.json.JSONArray?): List<MilkOption> {
        if (a == null) return emptyList()
        val out = ArrayList<MilkOption>(a.length())
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val label = o.optString("label").trim().ifEmpty { o.optString("name").trim() }
            if (label.isEmpty()) continue
            out.add(
                MilkOption(
                    id = o.optInt("id", 0),
                    productId = if (o.has("productId") && !o.isNull("productId")) o.optInt("productId") else null,
                    label = label,
                    evotorUuid = strOrNull(o, "evotorUuid"),
                    isFree = o.optBoolean("isFree", false),
                    isDefault = o.optBoolean("isDefault", false),
                    // Нет поля — обычное правило: бесплатное не отправляем, платное отправляем.
                    sendToReceipt = if (o.has("sendToReceipt")) o.optBoolean("sendToReceipt", true) else !o.optBoolean("isFree", false),
                    available = if (o.has("available")) o.optBoolean("available", true) else true,
                    notReadyReason = strOrNull(o, "notReadyReason"),
                ),
            )
        }
        return out
    }

    /**
     * `choices: null | {required, byProductId:{pid:{schemeId|null,title,options[],error?}}}`.
     * Объёмы без схемы (`schemeId=null`) остаются в карте пустыми: блока нет, продажа не ограничена.
     * Если ни у одного объёма схемы нет, выбор считаем неназначенным (`null`).
     */
    private fun parseChoice(o: JSONObject?): ChoiceConfig? {
        if (o == null || o == JSONObject.NULL) return null
        val byProduct = linkedMapOf<Int, ChoiceScheme>()
        val map = o.optJSONObject("byProductId") ?: JSONObject()
        for (key in map.keys()) {
            val pid = key.toIntOrNull() ?: continue
            val scheme = map.optJSONObject(key) ?: continue
            val schemeId = if (scheme.has("schemeId") && !scheme.isNull("schemeId")) scheme.optInt("schemeId") else null
            val options = parseChoiceOptions(scheme.optJSONArray("options"))
            val invalid = strOrNull(scheme, "error") == "invalid_scheme" ||
                (schemeId != null && options.size < 2)
            byProduct[pid] = ChoiceScheme(
                schemeId = schemeId,
                title = strOrNull(scheme, "title").orEmpty(),
                options = options,
                invalid = invalid,
            )
        }
        if (byProduct.values.none { it.schemeId != null }) return null
        return ChoiceConfig(required = o.optBoolean("required", true), byProductId = byProduct)
    }

    private fun parseChoiceOptions(a: org.json.JSONArray?): List<ChoiceOption> {
        if (a == null) return emptyList()
        val out = ArrayList<ChoiceOption>(a.length())
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val id = o.optInt("id", 0)
            val label = strOrNull(o, "label") ?: continue
            if (id <= 0) continue
            out.add(ChoiceOption(id = id, label = label, isDefault = o.optBoolean("isDefault", false)))
        }
        return out
    }

    private fun parseAdditions(o: JSONObject?): AdditionsConfig? {
        if (o == null || o == JSONObject.NULL) return null
        val byProduct = linkedMapOf<Int, AdditionScheme>()
        val map = o.optJSONObject("byProductId") ?: JSONObject()
        for (key in map.keys()) {
            val pid = key.toIntOrNull() ?: continue
            val scheme = map.optJSONObject(key) ?: continue
            byProduct[pid] = AdditionScheme(
                schemeId = if (scheme.has("schemeId") && !scheme.isNull("schemeId")) scheme.optInt("schemeId") else null,
                options = parseAdditionOptions(scheme.optJSONArray("options")),
            )
        }
        if (byProduct.values.all { it.options.isEmpty() }) return null
        return AdditionsConfig(required = o.optBoolean("required", false), byProductId = byProduct)
    }

    private fun parseAdditionOptions(a: org.json.JSONArray?): List<AdditionOption> {
        if (a == null) return emptyList()
        val out = ArrayList<AdditionOption>(a.length())
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val name = o.optString("name").trim().ifEmpty { o.optString("label").trim() }
            if (name.isEmpty()) continue
            out.add(
                AdditionOption(
                    id = o.optInt("id", 0),
                    productId = if (o.has("productId") && !o.isNull("productId")) o.optInt("productId") else null,
                    name = name,
                    groupKey = o.optString("groupKey", "extra"),
                    evotorUuid = strOrNull(o, "evotorUuid"),
                    priceRub = money(o.optString("priceRub")),
                    required = o.optBoolean("required", false),
                    maxCount = o.optInt("maxCount", 1).coerceAtLeast(1),
                    isDefault = o.optBoolean("isDefault", false),
                    zeroOption = o.optBoolean("zeroOption", false),
                    available = if (o.has("available")) o.optBoolean("available", true) else true,
                    sendToReceipt = if (o.has("sendToReceipt")) o.optBoolean("sendToReceipt", true) else true,
                    notReadyReason = strOrNull(o, "notReadyReason"),
                ),
            )
        }
        return out
    }

    /**
     * Строка из JSON: отсутствует / `null` / пустая → `null`.
     * На Android `optString` для JSON `null` возвращает текст "null" — его нельзя принимать за UUID.
     */
    internal fun strOrNull(o: JSONObject, key: String): String? =
        if (!o.has(key) || o.isNull(key)) null else o.optString(key).trim().ifEmpty { null }

    private fun money(raw: String): BigDecimal = try {
        BigDecimal(raw.trim())
    } catch (_: Throwable) {
        BigDecimal.ZERO
    }
}
