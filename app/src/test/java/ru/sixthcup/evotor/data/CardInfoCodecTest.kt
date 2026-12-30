package ru.sixthcup.evotor.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardInfoCodecTest {

    @Test
    fun `round trip keeps phone identity and all card fields`() {
        val voucher = ResolveVoucher(
            id = 12,
            title = "Скидка 15%",
            kind = "percent",
            value = 15,
            redemptionMode = "once",
            stackableWithFreeCup = false,
            expiresDay = 20000,
            imageUrl = "https://example.test/voucher.png",
        )
        val info = CardInfo(
            code = "payload.signature",
            cardCode = "0012",
            paidCups = 3,
            cupsForFree = 5,
            freeAvailable = 0,
            cashbackKopecks = 5000,
            balanceKopecks = 5000,
            reservationId = "R-phone",
            reservationExpiresAt = 9_999_999_999L,
            freeStatus = "NONE",
            canRedeem = true,
            kind = "token",
            identifiedBy = "PHONE",
            effectiveEarnPercent = 5,
            phoneMasked = "+7 ••• ••• 12 34",
            note = "note",
            seq = 42,
            paidTotal = 12,
            freeUsed = 1,
            vouchers = listOf(voucher),
            phoneUserId = 7,
            phoneSuffix = "1234",
        )
        val decoded = CardInfoJson.decode(CardInfoJson.encode(info))
        assertEquals(info, decoded)
    }

    @Test
    fun `old session json without phone fields decodes with nulls`() {
        val old = JSONObject()
            .put("code", "0012")
            .put("cardCode", "0012")
            .put("paidCups", 1)
            .put("cupsForFree", 5)
            .put("freeAvailable", 0)
            .put("cb", 5000)
            .put("res", JSONObject.NULL)
            .put("resExp", 0)
            .put("status", "NONE")
            .put("canRedeem", true)
            .put("kind", "code")
            .put("balance", 5000)
            .put("identifiedBy", "PHONE")
        val decoded = CardInfoJson.decode(old)!!
        assertNull(decoded.phoneUserId)
        assertNull(decoded.phoneSuffix)
    }

    @Test
    fun `broken phone fields are ignored`() {
        val raw = CardInfoJson.encode(
            CardInfo(
                code = "0012", cardCode = "0012", paidCups = 0, cupsForFree = 5, freeAvailable = 0,
                cashbackKopecks = 0, reservationId = null, reservationExpiresAt = 0, freeStatus = "NONE",
                identifiedBy = "PHONE", phoneUserId = 7, phoneSuffix = "1234",
            ),
        )
        raw.put("phoneSuffix", "12")
        raw.put("phoneUserId", 0)
        val decoded = CardInfoJson.decode(raw)!!
        assertNull(decoded.phoneUserId)
        assertNull(decoded.phoneSuffix)
    }
}
