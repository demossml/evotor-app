package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Random

class PositionDiscountCalculatorTest {

    private fun d(s: String) = BigDecimal(s)
    private val now = 1_000_000L

    private val voucher15 = ResolveVoucher(id = 12, title = "15%", kind = "percent", value = 15)
    private val voucher20 = ResolveVoucher(id = 13, title = "20%", kind = "percent", value = 20)
    private val fixed300 = ResolveVoucher(id = 14, title = "300 ₽", kind = "fixed", value = 30000)
    private val noStack = ResolveVoucher(id = 15, title = "Без подарка", kind = "percent", value = 20, stackableWithFreeCup = false)

    private fun card(
        vouchers: List<ResolveVoucher> = emptyList(),
        freeAvailable: Int = 0,
        reservationId: String? = "R-1",
        canRedeem: Boolean = true,
    ) = CardInfo(
        code = "payload.sig", cardCode = "0012", paidCups = 1, cupsForFree = 5,
        freeAvailable = freeAvailable, cashbackKopecks = 0,
        reservationId = reservationId, reservationExpiresAt = 0L, freeStatus = "RESERVED",
        vouchers = vouchers, canRedeem = canRedeem,
    )

    private fun line(
        uuid: String = "p1",
        price: String = "480.00",
        qty: Int = 1,
        freeEligible: Boolean = false,
        comboGroupId: String? = null,
    ) = CartLine(
        productUuid = uuid,
        name = "Item $uuid",
        priceRub = d(price),
        quantity = BigDecimal(qty),
        freeEligible = freeEligible,
        comboGroupId = comboGroupId,
    )

    private fun splitFor(lines: List<CartLine>, vouchers: List<ResolveVoucher>, voucherId: Int): FiscalSplit {
        val card = card(vouchers = vouchers)
        val choice = Choice.normalize(false, false, 0L, voucherId)
        val gross = lines.fold(BigDecimal.ZERO) { acc, l -> acc.add(l.priceRub.multiply(l.quantity)) }
        val eligible = lines.filter { it.freeEligible }.map { it.priceRub }
        return FiscalCalc.split(gross, eligible, card, choice, now)
    }

    @Test
    fun `percent discount rounds down to kopeck in store favor`() {
        assertEquals(7200L, PositionDiscountCalculator.voucherDiscountKopecks(48000L, voucher15))
        assertEquals(4999L, PositionDiscountCalculator.voucherDiscountKopecks(33333L, voucher15))
        assertEquals(0L, PositionDiscountCalculator.voucherDiscountKopecks(33333L, voucher15, reserved = false))
        assertEquals(0L, PositionDiscountCalculator.voucherDiscountKopecks(33333L, voucher15, allowed = false))
    }

    @Test
    fun `percent voucher rounds final unit price up to whole ruble`() {
        val line250 = listOf(line(price = "250.00"))
        val split250 = splitFor(line250, listOf(voucher15), voucher15.id)
        val applied250 = PositionDiscountCalculator.apply(line250, split250)
        assertEquals(21300L, applied250.units.single().finalPriceKopecks)
        assertEquals(3700L, applied250.appliedDiscountKopecks)
        assertEquals(21300L, applied250.payableKopecks)

        val line333 = listOf(line(price = "333.00"))
        val split333 = splitFor(line333, listOf(voucher15), voucher15.id)
        val applied333 = PositionDiscountCalculator.apply(line333, split333)
        assertEquals(28400L, applied333.units.single().finalPriceKopecks)
        assertEquals(4900L, applied333.appliedDiscountKopecks)
        assertEquals(28400L, applied333.payableKopecks)
    }

    @Test
    fun `fixed voucher is capped by base and uses kopecks`() {
        assertEquals(30000L, PositionDiscountCalculator.voucherDiscountKopecks(48000L, fixed300))
        assertEquals(18000L, PositionDiscountCalculator.voucherDiscountKopecks(18000L, fixed300))
        assertEquals(0L, PositionDiscountCalculator.voucherDiscountKopecks(0L, fixed300))
    }

    @Test
    fun `15 percent of 480 rubles reduces position and total to 408 rubles`() {
        val lines = listOf(line(price = "480.00"))
        val split = splitFor(lines, listOf(voucher15), voucher15.id)
        assertEquals(7200L, split.voucherKopecks)
        assertEquals(12, split.voucherId)

        val applied = PositionDiscountCalculator.apply(lines, split)
        assertEquals(48000L, applied.grossKopecks)
        assertEquals(7200L, applied.appliedDiscountKopecks)
        assertEquals(40800L, applied.payableKopecks)
        assertEquals(7200L, applied.voucherKopecks)
        assertEquals(12, applied.voucherId)
        assertEquals(40800L, applied.lines.single().payableTotalKopecks)
        assertEquals(40800L, applied.units.single().finalPriceKopecks)
        assertEquals(40800L, FiscalLines.payableKopecks(FiscalLines.buildWithApplied(lines, split).lines))
    }

    @Test
    fun `fixed voucher larger than check leaves one ruble`() {
        val lines = listOf(line(price = "100.00"))
        val split = splitFor(lines, listOf(fixed300), fixed300.id)
        val applied = PositionDiscountCalculator.apply(lines, split)
        assertEquals(9900L, applied.appliedDiscountKopecks)
        assertEquals(100L, applied.payableKopecks)
        assertEquals(100L, applied.units.single().finalPriceKopecks)
        assertTrue(applied.floorApplied)
    }

    @Test
    fun `two units of same line are discounted sequentially and keep floor`() {
        val lines = listOf(line(price = "200.00", qty = 2))
        val split = FiscalSplit(
            positionDiscountKopecks = 10000L,
            receiptDiscountKopecks = 0L,
            giftApplied = false,
            voucherId = voucher20.id,
            floorApplied = false,
            voucherKopecks = 10000L,
        )
        val applied = PositionDiscountCalculator.apply(lines, split)
        assertEquals(10000L, applied.appliedDiscountKopecks)
        assertEquals(30000L, applied.payableKopecks)
        assertEquals(10000L, applied.lines.single().discountKopecks)
        assertEquals(30000L, applied.lines.single().payableTotalKopecks)
        assertTrue(applied.units.all { it.finalPriceKopecks >= 100L })
    }

    @Test
    fun `non stackable voucher is blocked by gift`() {
        val r = DiscountCalc.compute(
            d("400"), listOf(d("400")), reserved = true, freeChosen = true, freeAvailable = 1,
            requestedCashbackKopecks = 0L, cardCashbackKopecks = 0L,
            voucher = noStack,
            voucherAllowed = VoucherCalc.allowedTogether(noStack, freeChosen = true),
        )
        assertEquals(0, r.voucher.signum())
        assertEquals(0L, PositionDiscountCalculator.voucherDiscountKopecks(40000L, noStack, allowed = false))
    }

    @Test
    fun `property invariants for random voucher applications`() {
        val rnd = Random(20261230L)
        repeat(500) {
            val count = 1 + rnd.nextInt(4)
            val lines = (0 until count).map { i ->
                val priceKopecks = 100 + rnd.nextInt(30000)
                line(
                    uuid = "p$i",
                    price = BigDecimal(priceKopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN).toPlainString(),
                    qty = 1 + rnd.nextInt(3),
                    freeEligible = rnd.nextBoolean(),
                    comboGroupId = if (rnd.nextInt(4) == 0) "c1" else null,
                )
            }
            val voucher = if (rnd.nextBoolean()) {
                ResolveVoucher(1, "p", "percent", 1 + rnd.nextInt(100))
            } else {
                ResolveVoucher(2, "f", "fixed", 1 + rnd.nextInt(50000))
            }
            val split = splitFor(lines, listOf(voucher), voucher.id)
            val applied = PositionDiscountCalculator.apply(lines, split)
            val gross = applied.grossKopecks
            assertEquals(applied.units.sumOf { it.discountKopecks }, applied.appliedDiscountKopecks)
            assertEquals(gross - applied.appliedDiscountKopecks, applied.payableKopecks)
            assertTrue(applied.appliedDiscountKopecks <= split.voucherKopecks)
            assertTrue(applied.units.all { it.finalPriceKopecks >= 100L })
            assertEquals(applied.payableKopecks, applied.lines.sumOf { it.payableTotalKopecks })
            val rebuilt = FiscalLines.buildWithApplied(lines, split)
            assertEquals(applied.payableKopecks, rebuilt.payableKopecks)
            assertEquals(applied.appliedDiscountKopecks, rebuilt.appliedDiscountKopecks)
        }
    }
}
