package ru.sixthcup.evotor.data

import java.math.RoundingMode

/** Входная строка корзины, развёрнутая в единицы для раскладки скидки. */
data class PricingLineInput(
    val lineIndex: Int,
    val productUuid: String,
    val name: String,
    val unitPriceKopecks: Long,
    val quantity: Int,
    val freeEligible: Boolean,
    val optionId: Int?,
    val comboGroupId: String?,
)

/** Результат по одной единице позиции. */
data class PricedUnit(
    val lineIndex: Int,
    val productUuid: String,
    val name: String,
    val originalPriceKopecks: Long,
    val discountKopecks: Long,
    val finalPriceKopecks: Long,
) {
    val applied: Boolean get() = discountKopecks > 0L
}

/** Агрегат по исходной строке корзины для UI. */
data class LinePricing(
    val lineIndex: Int,
    val productUuid: String,
    val name: String,
    val quantity: Int,
    val originalTotalKopecks: Long,
    val discountKopecks: Long,
    val payableTotalKopecks: Long,
)

/** Полный результат расчёта одного чека: единицы, строки и суммы в копейках. */
data class AppliedPricing(
    val units: List<PricedUnit>,
    val lines: List<LinePricing>,
    val giftKopecks: Long,
    val voucherKopecks: Long,
    val cashbackKopecks: Long,
    val comboKopecks: Long,
    val orderBenefitKopecks: Long,
    val appliedDiscountKopecks: Long,
    val grossKopecks: Long,
    val payableKopecks: Long,
    val voucherId: Int?,
    val floorApplied: Boolean,
)

/**
 * Единый калькулятор цен позиций: сертификат раскладывается по единицам так же,
 * как списание баллов (cashback). Все суммы — в целых копейках.
 */
object PositionDiscountCalculator {
    const val MIN_UNIT_PRICE_KOPECKS: Long = DiscountCalc.GIFT_FISCAL_MIN_KOPECKS

    /**
     * Скидка сертификата в копейках. Процент округляется вниз (в пользу кассы):
     * floor(baseKopecks * value / 100). Fixed уже хранится в копейках.
     */
    fun voucherDiscountKopecks(
        baseKopecks: Long,
        voucher: ResolveVoucher?,
        reserved: Boolean = true,
        allowed: Boolean = true,
    ): Long {
        if (voucher == null || !reserved || !allowed) return 0L
        val base = baseKopecks.coerceAtLeast(0L)
        if (base <= 0L) return 0L
        val raw = if (voucher.isPercent) {
            base * voucher.value.coerceIn(0, 100).toLong() / 100L
        } else {
            voucher.value.toLong().coerceAtLeast(0L)
        }
        return raw.coerceIn(0L, base)
    }

    fun inputsFromCart(lines: List<CartLine>): List<PricingLineInput> = lines.mapIndexed { index, line ->
        PricingLineInput(
            lineIndex = index,
            productUuid = line.productUuid,
            name = line.name,
            unitPriceKopecks = DiscountCalc.kopecks(line.priceRub).coerceAtLeast(0L),
            quantity = line.quantity.setScale(0, RoundingMode.DOWN).toInt().coerceAtLeast(1),
            freeEligible = line.freeEligible,
            optionId = line.optionId,
            comboGroupId = line.comboGroupId,
        )
    }

    /**
     * Раскладывает уже посчитанные части [FiscalSplit] по единицам позиций.
     * Порядок один в один с прежним `FiscalLines.buildWithApplied`:
     * подарок → сертификат → кэшбэк → комбо → льгота заказа → остаток.
     */
    fun apply(lines: List<CartLine>, split: FiscalSplit): AppliedPricing {
        val inputs = inputsFromCart(lines)
        val units = ArrayList<MutableUnit>()
        inputs.forEach { input ->
            repeat(input.quantity) {
                units.add(
                    MutableUnit(
                        lineIndex = input.lineIndex,
                        productUuid = input.productUuid,
                        name = input.name,
                        originalPriceKopecks = input.unitPriceKopecks,
                        freeEligible = input.freeEligible,
                        optionId = input.optionId,
                        comboGroupId = input.comboGroupId,
                    ),
                )
            }
        }

        var giftApplied = 0L
        if (split.giftApplied && split.giftKopecks > 0L) {
            giftUnitIndex(units)?.let { idx ->
                val unit = units[idx]
                val take = minOf(split.giftKopecks, room(unit))
                unit.discountKopecks += take
                giftApplied = take
            }
        }
        val percent = split.voucherPercent?.takeIf { split.voucherKopecks > 0L && !split.giftApplied }
        val voucherApplied = if (percent != null) {
            allocateVoucherPercentRoundedToRuble(units, percent)
        } else {
            allocateSequential(units, split.voucherKopecks)
        }
        val cashbackApplied = allocateSequential(units, split.cashbackKopecks)
        val comboApplied = allocateCombo(units, split.comboKopecks)
        val orderApplied = allocateSequential(units, split.orderBenefitKopecks)
        // Страховка от расхождения округления/пола: остаток — по порядку.
        val accounted = giftApplied + voucherApplied + cashbackApplied + comboApplied + orderApplied
        val leftover = if (percent != null) {
            // Разницу округления цены до рубля в пользу кассы не раздаём обратно.
            val otherRequested = (split.positionDiscountKopecks - split.voucherKopecks).coerceAtLeast(0L)
            val otherApplied = giftApplied + cashbackApplied + comboApplied + orderApplied
            (otherRequested - otherApplied).coerceAtLeast(0L)
        } else {
            (split.positionDiscountKopecks - accounted).coerceAtLeast(0L)
        }
        if (leftover > 0L) allocateSequential(units, leftover)

        val pricedUnits = units.map { u ->
            PricedUnit(
                lineIndex = u.lineIndex,
                productUuid = u.productUuid,
                name = u.name,
                originalPriceKopecks = u.originalPriceKopecks,
                discountKopecks = u.discountKopecks,
                finalPriceKopecks = (u.originalPriceKopecks - u.discountKopecks).coerceAtLeast(0L),
            )
        }
        val linePricing = inputs.map { input ->
            val lineUnits = pricedUnits.filter { it.lineIndex == input.lineIndex }
            val discount = lineUnits.sumOf { it.discountKopecks }
            val original = input.unitPriceKopecks * input.quantity
            LinePricing(
                lineIndex = input.lineIndex,
                productUuid = input.productUuid,
                name = input.name,
                quantity = input.quantity,
                originalTotalKopecks = original,
                discountKopecks = discount,
                payableTotalKopecks = (original - discount).coerceAtLeast(0L),
            )
        }
        val appliedTotal = pricedUnits.sumOf { it.discountKopecks }
        val gross = inputs.sumOf { it.unitPriceKopecks * it.quantity }
        return AppliedPricing(
            units = pricedUnits,
            lines = linePricing,
            giftKopecks = giftApplied,
            voucherKopecks = voucherApplied,
            cashbackKopecks = cashbackApplied,
            comboKopecks = comboApplied,
            orderBenefitKopecks = orderApplied,
            appliedDiscountKopecks = appliedTotal,
            grossKopecks = gross,
            payableKopecks = (gross - appliedTotal).coerceAtLeast(0L),
            voucherId = split.voucherId?.takeIf { voucherApplied > 0L },
            floorApplied = split.floorApplied || appliedTotal < split.positionDiscountKopecks,
        )
    }

    private data class MutableUnit(
        val lineIndex: Int,
        val productUuid: String,
        val name: String,
        val originalPriceKopecks: Long,
        val freeEligible: Boolean,
        val optionId: Int?,
        val comboGroupId: String?,
        var discountKopecks: Long = 0L,
    )

    private fun room(unit: MutableUnit): Long =
        (unit.originalPriceKopecks - unit.discountKopecks - MIN_UNIT_PRICE_KOPECKS).coerceAtLeast(0L)

    private fun allocateSequential(units: List<MutableUnit>, amount: Long): Long {
        if (amount <= 0L) return 0L
        var remaining = amount
        for (unit in units) {
            if (remaining <= 0L) break
            val take = minOf(room(unit), remaining)
            if (take <= 0L) continue
            unit.discountKopecks += take
            remaining -= take
        }
        return amount - remaining
    }

    /**
     * Процентный сертификат: цена единицы = ceil(цена / 100 * (100 - процент))
     * с округлением вверх до целого рубля. Остаток копеек остаётся у кассы.
     */
    private fun allocateVoucherPercentRoundedToRuble(units: List<MutableUnit>, percent: Int): Long {
        val p = percent.coerceIn(0, 100)
        var applied = 0L
        for (unit in units) {
            if (unit.originalPriceKopecks <= 0L) continue
            val numerator = unit.originalPriceKopecks * (100L - p)
            val roundedRubles = (numerator + 9999L) / 10000L
            val finalPrice = (roundedRubles * 100L).coerceAtLeast(MIN_UNIT_PRICE_KOPECKS)
                .coerceAtMost(unit.originalPriceKopecks)
            val discount = (unit.originalPriceKopecks - finalPrice).coerceAtLeast(0L)
            unit.discountKopecks += discount
            applied += discount
        }
        return applied
    }

    /** Комбо: пропорционально ценам единиц одной группы, с добором остатка. */
    private fun allocateCombo(units: List<MutableUnit>, amount: Long): Long {
        if (amount <= 0L) return 0L
        val comboUnits = units.filter { it.comboGroupId != null }
        val targets = comboUnits.ifEmpty { units }
        var remaining = amount
        val weight = targets.sumOf { it.originalPriceKopecks }
        if (weight > 0L) {
            targets.forEachIndexed { index, unit ->
                if (remaining <= 0L) return@forEachIndexed
                val share = if (index == targets.lastIndex) remaining else amount * unit.originalPriceKopecks / weight
                val take = minOf(room(unit), share.coerceAtLeast(0L), remaining)
                if (take <= 0L) return@forEachIndexed
                unit.discountKopecks += take
                remaining -= take
            }
        }
        if (remaining > 0L) remaining -= allocateSequential(targets, remaining)
        if (remaining > 0L) remaining -= allocateSequential(units, remaining)
        return amount - remaining
    }

    private fun giftUnitIndex(units: List<MutableUnit>): Int? {
        var best: Int? = null
        var bestPrice = Long.MAX_VALUE
        units.forEachIndexed { index, unit ->
            if (unit.freeEligible && unit.optionId == null && unit.originalPriceKopecks < bestPrice) {
                bestPrice = unit.originalPriceKopecks
                best = index
            }
        }
        return best
    }
}
