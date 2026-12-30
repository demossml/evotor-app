package ru.sixthcup.evotor.data

import org.json.JSONObject

/**
 * Сериализация [CardInfo] для SharedPreferences без Android-зависимостей.
 *
 * Вынесена отдельно, чтобы телефонная идентичность (phoneUserId/phoneSuffix),
 * от которой зависит продление резерва после пересоздания Activity, покрывалась
 * обычным JUnit-тестом.
 */
object CardInfoJson {
    fun encode(info: CardInfo): JSONObject = JSONObject()
        .put("code", info.code).put("cardCode", info.cardCode).put("paidCups", info.paidCups)
        .put("cupsForFree", info.cupsForFree).put("freeAvailable", info.freeAvailable)
        .put("cb", info.cashbackKopecks).put("res", info.reservationId ?: JSONObject.NULL)
        .put("resExp", info.reservationExpiresAt).put("status", info.freeStatus)
        .put("canRedeem", info.canRedeem).put("kind", info.kind ?: JSONObject.NULL)
        .put("balance", info.balanceKopecks)
        .put("earnPercent", info.effectiveEarnPercent ?: JSONObject.NULL)
        .put("phoneMasked", info.phoneMasked ?: JSONObject.NULL)
        .put("identifiedBy", info.identifiedBy)
        .put("note", info.note ?: JSONObject.NULL)
        .put("seq", info.seq ?: JSONObject.NULL)
        .put("paidTotal", info.paidTotal ?: JSONObject.NULL)
        .put("freeUsed", info.freeUsed ?: JSONObject.NULL)
        .put("vouchers", VoucherJson.toJson(info.vouchers))
        .put("phoneUserId", info.phoneUserId ?: JSONObject.NULL)
        .put("phoneSuffix", info.phoneSuffix ?: JSONObject.NULL)

    fun decode(o: JSONObject): CardInfo? = try {
        val cb = o.optLong("cb")
        CardInfo(
            code = o.getString("code"), cardCode = o.optString("cardCode"), paidCups = o.optInt("paidCups"),
            cupsForFree = o.optInt("cupsForFree", 5), freeAvailable = o.optInt("freeAvailable"),
            cashbackKopecks = cb,
            balanceKopecks = if (o.has("balance") && !o.isNull("balance")) o.optLong("balance", cb) else cb,
            reservationId = if (o.isNull("res")) null else o.getString("res"),
            reservationExpiresAt = o.optLong("resExp"), freeStatus = o.optString("status", "NONE"),
            // Старый кэш без поля: безопасный default false, до повторного resolve.
            canRedeem = o.optBoolean("canRedeem", false),
            kind = if (o.isNull("kind")) null else o.optString("kind").takeIf { it == "token" || it == "code" },
            identifiedBy = o.optString("identifiedBy").ifBlank {
                if (o.optString("kind") == "token" || o.optString("code").contains('.')) "QR" else "CODE"
            },
            effectiveEarnPercent = if (o.has("earnPercent") && !o.isNull("earnPercent")) o.optInt("earnPercent") else null,
            phoneMasked = if (o.isNull("phoneMasked")) null else o.optString("phoneMasked").takeIf { it.isNotBlank() },
            note = if (o.isNull("note")) null else o.getString("note"),
            seq = if (o.isNull("seq")) null else o.optInt("seq").takeIf { it > 0 },
            paidTotal = if (!o.has("paidTotal") || o.isNull("paidTotal")) null else o.optInt("paidTotal"),
            freeUsed = if (!o.has("freeUsed") || o.isNull("freeUsed")) null else o.optInt("freeUsed"),
            vouchers = VoucherJson.parse(o.optJSONArray("vouchers")),
            phoneUserId = if (!o.has("phoneUserId") || o.isNull("phoneUserId")) null
            else o.optInt("phoneUserId").takeIf { it > 0 },
            phoneSuffix = if (!o.has("phoneSuffix") || o.isNull("phoneSuffix")) null
            else o.optString("phoneSuffix").takeIf { it.length == 4 },
        )
    } catch (_: Throwable) {
        null
    }
}
