package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.sixthcup.evotor.net.CustomersApi
import java.math.BigDecimal

/**
 * Сквозная проверка бизнес-логики телефонного сценария:
 * ответ suffix/select → ClientOffers → выбор сертификата/баллов → предпросмотр цены → extras.sc.
 */
class PhoneCertificateFlowTest {

    private val response = """
        {"ok":true,
         "profile":{"userId":7,"cardCode":"12345","phoneMasked":"+7 ••• ••• 12 34",
                    "balanceKopecks":5000,"effectiveEarnPercent":5,"earnSource":"global"},
         "loyalty":{"ok":true,"cardCode":"12345","kind":"code","identifiedBy":"PHONE",
                    "paidCups":1,"cupsForFree":5,"freeAvailable":0,
                    "cashback":5000,"balanceKopecks":5000,
                    "reservationId":"R-phone","reservationExpiresAt":9999999999,
                    "freeStatus":"NONE","canRedeem":true,
                    "vouchers":[{"id":12,"title":"Скидка 15%","kind":"percent","value":15,
                                 "redemptionMode":"once","stackableWithFreeCup":false,
                                 "expiresDay":20000,"imageUrl":null}]}}
    """.trimIndent()

    private fun phoneCard(): CardInfo {
        val selected = CustomersApi.parseSelect(response).selected!!
        val p = selected.profile
        val l = selected.loyalty
        val cardCode = p.cardCode!!
        // Точно как applyCard в MainActivity после телефонного resolve.
        return l.copy(
            code = cardCode,
            cardCode = cardCode,
            cashbackKopecks = p.balanceKopecks,
            balanceKopecks = p.balanceKopecks,
            effectiveEarnPercent = p.effectiveEarnPercent,
            phoneMasked = p.phoneMasked,
            identifiedBy = "PHONE",
            kind = l.kind ?: "code",
            phoneUserId = p.userId,
            phoneSuffix = "1234",
        )
    }

    @Test
    fun `phone selection keeps renewal identity for activity recreation`() {
        val selected = CustomersApi.parseSelect(response).selected!!
        assertEquals(7, selected.profile.userId)
        val card = phoneCard()
        assertEquals(PhoneIdentity("1234", 7), PhoneRenewal.credential(card))
    }

    @Test
    fun `suffix select returns both certificate and cashback offers`() {
        val card = phoneCard()
        val offers = ClientOffers.of(card, 1_000)
        assertEquals(1, offers.vouchers.size)
        assertEquals(12, offers.vouchers.single().id)
        assertTrue(offers.cashback)
        assertTrue(offers.any)
    }

    @Test
    fun `choosing certificate changes price and sends voucher without cashback`() {
        val card = phoneCard()
        val choice = Choice.normalize(free = false, cashback = false, cashbackKopecks = 0L, voucherId = 12)
        val benefits = LoyaltyPreview.of(card, choice, BigDecimal("400"), emptyList(), 1_000)
        assertEquals(BigDecimal("60.00"), benefits.voucher)
        assertEquals(BigDecimal("340.00"), benefits.payable)
        assertEquals(0, benefits.cashback.signum())

        val sc = CardSession.sc(card, freeApplied = false, cashbackKopecks = 0L, voucherId = 12)
        assertEquals(12, sc.getInt("voucherId"))
        assertEquals(0L, sc.getLong("cb"))
        assertEquals("R-phone", sc.getString("op"))
    }

    @Test
    fun `choosing cashback clears certificate and sends cb without voucher`() {
        val card = phoneCard()
        val choice = Choice.normalize(free = false, cashback = true, cashbackKopecks = 5000L, voucherId = null)
        val benefits = LoyaltyPreview.of(card, choice, BigDecimal("400"), emptyList(), 1_000)
        assertEquals(BigDecimal("50.00"), benefits.cashback)
        assertEquals(BigDecimal("350.00"), benefits.payable)
        assertEquals(0, benefits.voucher.signum())

        val sc = CardSession.sc(card, freeApplied = false, cashbackKopecks = 5000L, voucherId = null)
        assertFalse(sc.has("voucherId"))
        assertEquals(5000L, sc.getLong("cb"))
    }

    @Test
    fun `persisted phone card applies certificate to cart and changes price`() {
        val card = CardInfoJson.decode(CardInfoJson.encode(phoneCard()))!!
        val voucherId = card.vouchers.single().id
        assertTrue(ClientOffers.of(card, 1_000).vouchers.any { it.id == voucherId })

        val line = CartLine("p-1", "Latte", BigDecimal("480.00"), BigDecimal.ONE, null, false)
        val choice = Choice.normalize(free = false, cashback = false, cashbackKopecks = 0L, voucherId = voucherId)
        val benefits = LoyaltyPreview.of(card, choice, line.priceRub, emptyList(), 1_000, lines = listOf(line))
        assertEquals(BigDecimal("72.00"), benefits.voucher)
        assertEquals(BigDecimal("408.00"), benefits.payable)

        val split = FiscalCalc.split(line.priceRub, emptyList(), card, choice, 1_000)
        assertEquals(7200L, split.voucherKopecks)
        assertEquals(voucherId, split.voucherId)
        val built = FiscalLines.buildWithApplied(listOf(line), split)
        assertEquals(7200L, built.voucherKopecks)
        assertEquals(7200L, built.appliedDiscountKopecks)
        assertEquals(40800L, built.payableKopecks)
        assertEquals(40800L, FiscalLines.payableKopecks(built.lines))

        val sc = CardSession.sc(card, freeApplied = false, cashbackKopecks = 0L, voucherId = voucherId)
        assertEquals(voucherId, sc.getInt("voucherId"))
        assertEquals("R-phone", sc.getString("op"))
        assertEquals(0L, sc.getLong("cb"))
        assertFalse(ClientOffers.of(card, 1_000).vouchers.isEmpty())
    }
}
