package ru.sixthcup.evotor.data

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/**
 * Разбор `combos[]` из `/api/devices/catalog` и сохранение в [CatalogCache].
 *
 * Правила совместимости:
 * - нет ключа/массива — пустой список (старый backend, старый кэш);
 * - `sellAs != single_product` — пропускаем: касса v1 не умеет другие режимы;
 * - битая запись (нет id/имени, нет массива components) не роняет каталог.
 */
object ComboJson {

    fun parse(a: JSONArray?): List<ComboOffer> {
        if (a == null) return emptyList()
        val out = ArrayList<ComboOffer>(a.length())
        val seen = HashSet<Int>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val offer = parseOffer(o) ?: continue
            if (seen.add(offer.id)) out.add(offer)
        }
        return out
    }

    fun toJson(list: List<ComboOffer>): JSONArray = JSONArray().apply {
        list.forEach { c ->
            val comps = JSONArray()
            c.components.forEach { x ->
                comps.put(
                    JSONObject()
                        .put("productId", x.productId)
                        .put("qty", x.qty)
                        .put("name", x.name)
                        .put("evotorUuid", x.evotorUuid ?: JSONObject.NULL),
                )
            }
            put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("priceRub", c.priceRub.toPlainString())
                    .put("imageUrl", c.imageUrl ?: JSONObject.NULL)
                    .put("autoApply", c.autoApply)
                    .put("sellAs", c.sellAs)
                    .put("evotorUuid", c.evotorUuid ?: JSONObject.NULL)
                    .put("components", comps),
            )
        }
    }

    private fun parseOffer(o: JSONObject): ComboOffer? {
        val sellAs = o.optString("sellAs").trim()
        if (sellAs != ComboOffer.SELL_AS_SINGLE) return null
        val id = o.optInt("id", 0)
        val name = o.optString("name").trim()
        if (id <= 0 || name.isEmpty()) return null
        return ComboOffer(
            id = id,
            name = name,
            priceRub = money(o.opt("priceRub")),
            imageUrl = strOrNull(o, "imageUrl"),
            autoApply = o.optBoolean("autoApply", false),
            sellAs = sellAs,
            evotorUuid = strOrNull(o, "evotorUuid"),
            components = parseComponents(o.optJSONArray("components")),
        )
    }

    private fun parseComponents(a: JSONArray?): List<ComboComponent> {
        if (a == null) return emptyList()
        val out = ArrayList<ComboComponent>(a.length())
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val productId = o.optInt("productId", 0)
            val uuid = strOrNull(o, "evotorUuid")
            // Ни id, ни uuid — сопоставить с корзиной нечем.
            if (productId <= 0 && uuid == null) continue
            out.add(
                ComboComponent(
                    productId = productId,
                    qty = if (o.has("qty") && !o.isNull("qty")) o.optInt("qty", 1) else 1,
                    name = o.optString("name").trim(),
                    evotorUuid = uuid,
                ),
            )
        }
        return out
    }

    /** `priceRub` приходит числом или строкой; иное — 0, чтобы не ронять каталог. */
    private fun money(v: Any?): BigDecimal = try {
        when (v) {
            is Number -> BigDecimal(v.toString())
            is String -> if (v.isBlank()) BigDecimal.ZERO else BigDecimal(v.trim())
            else -> BigDecimal.ZERO
        }
    } catch (_: Throwable) {
        BigDecimal.ZERO
    }

    /** JSON `null`/отсутствие → `null`; на Android `optString` вернул бы текст "null". */
    private fun strOrNull(o: JSONObject, key: String): String? =
        if (!o.has(key) || o.isNull(key)) null else o.optString(key).trim().ifEmpty { null }
}
