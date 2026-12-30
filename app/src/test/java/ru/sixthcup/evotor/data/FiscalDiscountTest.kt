package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Фискальный расклад: подарок и ваучер уходят ценами позиций (`priceWithDiscountPosition`),
 * кэшбэк и комбо — скидкой на чек. Подарок в ККТ — минимум 1 ₽.
 */
class FiscalDiscountTest {

    private fun d(s: String) = BigDecimal(s)
    private val now = 1_000_000L

    private fun card(
        freeAvailable: Int = 1,
        vouchers: List<ResolveVoucher> = emptyList(),
        reservationId: String? = "R-1",
        canRedeem: Boolean = true,
    ) = CardInfo(
        code = "payload.sig", cardCode = "0012", paidCups = 3, cupsForFree = 5,
        freeAvailable = freeAvailable, cashbackKopecks = 5000,
        reservationId = reservationId, reservationExpiresAt = 0L, freeStatus = "RESERVED",
        vouchers = vouchers, canRedeem = canRedeem,
    )

    private fun line(
        uuid: String = "p1",
        name: String = "Латте",
        price: String = "250",
        qty: String = "1",
        eligible: Boolean = true,
        optionId: Int? = null,
        comboGroupId: String? = null,
    ) = CartLine(
        productUuid = uuid,
        name = name,
        priceRub = d(price),
        quantity = d(qty),
        freeEligible = eligible,
        optionId = optionId,
        comboGroupId = comboGroupId,
    )

    private fun choice(free: Boolean = false, cashback: Boolean = false, kopecks: Long = 0L, voucher: Int? = null) =
        Choice.normalize(free, cashback, kopecks, voucher)

    // ── split ────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `canRedeem false disables gift`() {
        val s = FiscalCalc.split(d("250"), listOf(d("250")), card(canRedeem = false), choice(free = true), now)
        assertEquals(0L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertFalse(s.giftApplied)
    }

    @Test
    fun `gift goes to positions, nothing to the receipt`() {
        val s = FiscalCalc.split(d("250"), listOf(d("250")), card(), choice(free = true), now)
        assertEquals(24900L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertTrue(s.giftApplied)
    }

    @Test
    fun `phone bonus can cover 100 percent but leaves 1 ruble`() {
        val phone = card(freeAvailable = 0, reservationId = null, canRedeem = true).copy(
            identifiedBy = "PHONE", cashbackKopecks = 25000, balanceKopecks = 25000,
        )
        val s = FiscalCalc.split(d("250"), listOf(d("250")), phone, choice(cashback = true, kopecks = 25000), now)
        assertEquals(24900L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertEquals(24900L, s.cashbackKopecks)
        assertTrue(s.floorApplied)

        // extras.cb = фактически применённый кэшбэк после пола 1 ₽.
        val built = FiscalLines.buildWithApplied(listOf(line(price = "250")), s)
        assertEquals(24900L, built.cashbackKopecks)
        assertEquals(d("1.00"), built.lines.single().unitPriceWithDiscount)
    }

    @Test
    fun `cashback goes to positions and is never doubled`() {
        val s = FiscalCalc.split(d("400"), emptyList(), card(freeAvailable = 0), choice(cashback = true, kopecks = 5000L), now)
        assertEquals(5000L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertEquals(5000L, s.cashbackKopecks)
    }

    @Test
    fun `cashback reduces the position price and extras cb`() {
        val phone = card(freeAvailable = 0, reservationId = null).copy(
            identifiedBy = "PHONE", cashbackKopecks = 30000, balanceKopecks = 30000,
        )
        val lines = listOf(line(price = "300"))
        val s = FiscalCalc.split(d("300"), emptyList(), phone, choice(cashback = true, kopecks = 10000), now)
        assertEquals(10000L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)

        val built = FiscalLines.buildWithApplied(lines, s)
        assertEquals(10000L, built.cashbackKopecks)
        assertEquals(0L, built.comboKopecks)
        assertEquals(d("200.00"), built.lines.single().unitPriceWithDiscount)
        assertEquals(20000L, FiscalLines.payableKopecks(built.lines))
    }

    @Test
    fun `combo discount is spread over combo lines and not sent to the receipt`() {
        val lines = listOf(
            line(uuid = "latte", price = "250", comboGroupId = "c1"),
            line(uuid = "croissant", name = "Круассан", price = "150", eligible = false, comboGroupId = "c1"),
        )
        val s = FiscalCalc.split(d("400"), emptyList(), null, choice(), now, comboRub = d("50"))
        assertEquals(5000L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertEquals(5000L, s.comboKopecks)

        val built = FiscalLines.buildWithApplied(lines, s)
        assertEquals(5000L, built.comboKopecks)
        assertEquals(35000L, FiscalLines.payableKopecks(built.lines))
        // Обе строки комбо получили скидку пропорционально, а не «всю на первую».
        assertEquals(2, built.lines.count { it.unitPriceWithDiscount != null })
        assertEquals(d("218.75"), built.lines.first { it.productUuid == "latte" }.unitPriceWithDiscount)
        assertEquals(d("131.25"), built.lines.first { it.productUuid == "croissant" }.unitPriceWithDiscount)
    }

    @Test
    fun `voucher goes to positions`() {
        val v = ResolveVoucher(id = 12, title = "15%", kind = "percent", value = 15)
        val s = FiscalCalc.split(d("400"), emptyList(), card(freeAvailable = 0, vouchers = listOf(v)), choice(voucher = 12), now)
        assertEquals(6000L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertEquals(12, s.voucherId)
    }

    @Test
    fun `position discount keeps one rouble on the receipt`() {
        val v = ResolveVoucher(id = 13, title = "100%", kind = "percent", value = 100)
        val s = FiscalCalc.split(d("300"), emptyList(), card(freeAvailable = 0, vouchers = listOf(v)), choice(voucher = 13), now)
        assertEquals(29900L, s.positionDiscountKopecks)
        assertEquals(100L, d("300").toKopecks() - s.totalDiscountKopecks)
    }

    @Test
    fun `no card means no fiscal discount`() {
        val s = FiscalCalc.split(d("250"), listOf(d("250")), null, choice(free = true), now)
        assertEquals(0L, s.totalDiscountKopecks)
    }

    @Test
    fun `numeric code without reservation keeps full prices`() {
        val manual = card(reservationId = null).copy(code = "1234567890", freeStatus = "NONE")
        val s = FiscalCalc.split(d("250"), listOf(d("250")), manual, choice(free = true), now)
        assertEquals(0L, s.totalDiscountKopecks)
    }

    // ── цены позиций ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `gift unit becomes exactly one rouble`() {
        val lines = listOf(line())
        val split = FiscalCalc.split(d("250"), listOf(d("250")), card(), choice(free = true), now)
        val fiscal = FiscalLines.build(lines, split)
        val discounted = fiscal.single { it.unitPriceWithDiscount != null }
        assertEquals(d("1.00"), discounted.unitPriceWithDiscount)
        assertEquals(100L, FiscalLines.payableKopecks(fiscal))
    }

    @Test
    fun `no benefit leaves prices untouched`() {
        val lines = listOf(line())
        val split = FiscalCalc.split(d("250"), listOf(d("250")), card(), choice(), now)
        val fiscal = FiscalLines.build(lines, split)
        assertNull(fiscal.single().unitPriceWithDiscount)
        assertEquals(25000L, FiscalLines.payableKopecks(fiscal))
    }

    @Test
    fun `mixed cart keeps paid positions at full price`() {
        val lines = listOf(line(uuid = "coffee", price = "180"), line(uuid = "cake", price = "120", eligible = false))
        val split = FiscalCalc.split(d("300"), listOf(d("180")), card(), choice(free = true), now)
        val fiscal = FiscalLines.build(lines, split)
        assertEquals(12000L + 100L, FiscalLines.payableKopecks(fiscal))
    }

    @Test
    fun `two units of the same drink discount only the gifted one`() {
        val lines = listOf(line(price = "250", qty = "2"))
        val split = FiscalCalc.split(d("500"), listOf(d("250")), card(), choice(free = true), now)
        val fiscal = FiscalLines.build(lines, split)
        // Одна единица за 1 ₽, вторая по полной: 251 ₽.
        assertEquals(25100L, FiscalLines.payableKopecks(fiscal))
        assertEquals(2, fiscal.size)
    }

    @Test
    fun `toppings never become the gifted unit`() {
        val lines = listOf(line(uuid = "coffee", price = "250"), line(uuid = "syrup", price = "50", eligible = true, optionId = 7))
        val split = FiscalCalc.split(d("300"), listOf(d("250")), card(), choice(free = true), now)
        val fiscal = FiscalLines.build(lines, split)
        val discounted = fiscal.filter { it.unitPriceWithDiscount != null }
        assertEquals(1, discounted.size)
        assertEquals("coffee", discounted.single().productUuid)
    }

    @Test
    fun `voucher percent is spread over positions`() {
        val v = ResolveVoucher(id = 12, title = "15%", kind = "percent", value = 15)
        val lines = listOf(line(price = "250"), line(uuid = "cake", price = "150", eligible = false))
        val split = FiscalCalc.split(d("400"), emptyList(), card(freeAvailable = 0, vouchers = listOf(v)), choice(voucher = 12), now)
        val fiscal = FiscalLines.build(lines, split)
        // 15% с округлением цены каждой единицы вверх до рубля: 250 -> 213, 150 -> 128.
        assertEquals(40000L - 5900L, FiscalLines.payableKopecks(fiscal))
    }

    @Test
    fun `position discount never produces zero price`() {
        val v = ResolveVoucher(id = 13, title = "100%", kind = "percent", value = 100)
        val lines = listOf(line(price = "300"))
        val split = FiscalCalc.split(d("300"), emptyList(), card(freeAvailable = 0, vouchers = listOf(v)), choice(voucher = 13), now)
        val fiscal = FiscalLines.build(lines, split)
        assertEquals(100L, FiscalLines.payableKopecks(fiscal))
        assertTrue(fiscal.all { (it.unitPriceWithDiscount ?: it.unitPrice).signum() > 0 })
    }

    private fun BigDecimal.toKopecks() = DiscountCalc.kopecks(this)
    // ── льгота предзаказа (P0-3) ─────────────────────────────────────────────────────────────

    @Test
    fun `order benefit replaces card rules instead of stacking`() {
        // У карты есть подарок, но у заказа — своё правило: применяем только его.
        val s = FiscalCalc.split(d("650"), listOf(d("250")), card(), choice(free = true), now, orderBenefitRub = d("300"))
        assertEquals(30000L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertFalse("подарок карты не должен включиться", s.giftApplied)
        assertNull(s.voucherId)
    }

    @Test
    fun `order benefit works without a card`() {
        val s = FiscalCalc.split(d("650"), emptyList(), null, choice(), now, orderBenefitRub = d("300"))
        assertEquals(30000L, s.positionDiscountKopecks)
        assertEquals(0L, s.receiptDiscountKopecks)
        assertFalse(s.floorApplied)
    }

    @Test
    fun `order benefit never zeroes the receipt`() {
        val s = FiscalCalc.split(d("300"), emptyList(), null, choice(), now, orderBenefitRub = d("300"))
        assertEquals(29900L, s.positionDiscountKopecks)
        assertTrue(s.floorApplied)
    }

    @Test
    fun `order benefit smaller than gross keeps the rest payable`() {
        val s = FiscalCalc.split(d("650"), emptyList(), null, choice(), now, orderBenefitRub = d("100.50"))
        assertEquals(10050L, s.positionDiscountKopecks)
        assertEquals(54950L, 65000L - s.totalDiscountKopecks)
    }
    @Test
    fun `order benefit distribution keeps every unit above zero`() {
        val lines = listOf(line(uuid = "a", price = "250"), line(uuid = "b", price = "400", eligible = false))
        val split = FiscalCalc.split(d("650"), emptyList(), null, choice(), now, orderBenefitRub = d("300"))
        val fiscal = FiscalLines.build(lines, split)
        assertEquals(35000L, FiscalLines.payableKopecks(fiscal))
        assertTrue(fiscal.all { (it.unitPriceWithDiscount ?: it.unitPrice).signum() > 0 })
    }

    @Test
    fun `order benefit never discounts a unit below one rouble`() {
        val lines = listOf(line(uuid = "a", price = "100"), line(uuid = "b", price = "100", eligible = false))
        val split = FiscalCalc.split(d("200"), emptyList(), null, choice(), now, orderBenefitRub = d("199"))
        val fiscal = FiscalLines.build(lines, split)
        // Каждая единица минимум 1 ₽: из 199 ₽ скидки применяется 198 ₽, к оплате 2 ₽.
        assertEquals(200L, FiscalLines.payableKopecks(fiscal))
        assertTrue(fiscal.all { (it.unitPriceWithDiscount ?: it.unitPrice).signum() > 0 })
    }
}
