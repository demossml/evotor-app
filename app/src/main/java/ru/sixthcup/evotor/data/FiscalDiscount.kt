package ru.sixthcup.evotor.data

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Раскладка льготы между позициями и чеком.
 *
 * Вся денежная скидка (подарок, ваучер, кэшбэк, комбо, льгота заказа) уходит **ценами
 * позиций** через `Position.setPriceWithDiscountPosition`: чековая скидка
 * `evo.v2.receipt.sell.receiptDiscount` на части прошивок не срабатывает без тапа иконки.
 * Поэтому `receiptDiscountKopecks` здесь всегда 0 — оставлен для совместимости.
 */
data class FiscalSplit(
    /** Вся скидка, которая уйдёт в позиции, копейки. */
    val positionDiscountKopecks: Long,
    /** Скидка на чек, копейки. После переноса в позиции всегда 0. */
    val receiptDiscountKopecks: Long,
    val giftApplied: Boolean,
    val voucherId: Int?,
    /** Сработал фискальный пол 1 ₽: скидка урезана, чек не может стать нулевым. */
    val floorApplied: Boolean,
    /** Фактически применённые части после пола — для логов и extras.sc.cb. */
    val giftKopecks: Long = 0L,
    val voucherKopecks: Long = 0L,
    val cashbackKopecks: Long = 0L,
    val comboKopecks: Long = 0L,
    val orderBenefitKopecks: Long = 0L,
) {
    val totalDiscountKopecks: Long get() = positionDiscountKopecks + receiptDiscountKopecks
}

object FiscalCalc {
    /** Подарок в фискальном чеке — минимум 1 ₽ (0 пробивать нельзя). */
    val GIFT_FISCAL_MIN: BigDecimal = BigDecimal("1.00")

    fun split(
        gross: BigDecimal,
        eligibleUnitPrices: List<BigDecimal>,
        card: CardInfo?,
        choice: Choice,
        nowSec: Long,
        /**
         * Скидка льготы предзаказа (рубли). Больше нуля — карточные правила не применяются.
         */
        orderBenefitRub: BigDecimal = BigDecimal.ZERO,
        /** Выгода комбо (рубли): реальные позиции в чеке, скидка — их ценами. */
        comboRub: BigDecimal = BigDecimal.ZERO,
    ): FiscalSplit {
        val grossKopecks = DiscountCalc.kopecks(gross).coerceAtLeast(0L)
        val comboRequested = DiscountCalc.kopecks(comboRub).coerceAtLeast(0L)
        if (orderBenefitRub.signum() > 0) return orderBenefitSplit(grossKopecks, orderBenefitRub, comboRequested)
        if (card == null || card.code.isEmpty()) return noCardSplit(grossKopecks, comboRequested)
        val reservedBase = DiscountCalc.reserved(card, nowSec)
        val reserved = reservedBase && card.canRedeem && CardSession.hasSecureProof(card)
        val voucher = choice.voucherId?.let { id -> card.vouchers.firstOrNull { it.id == id } }
        val calc = DiscountCalc.compute(
            gross = gross,
            eligibleUnitPrices = eligibleUnitPrices,
            reserved = reserved,
            freeChosen = choice.free,
            freeAvailable = card.freeAvailable,
            requestedCashbackKopecks = choice.cashbackKopecks,
            cardCashbackKopecks = card.cashbackKopecks,
            voucher = voucher,
            voucherAllowed = VoucherCalc.allowedTogether(
                voucher,
                DiscountCalc.freeApplies(reserved, choice.free, card.freeAvailable, eligibleUnitPrices),
            ),
            cashbackAllowed = CardSession.cashbackRedeemable(card, reservedBase),
        )
        val giftApplied = calc.free.signum() > 0
        // Подарок опускает цену ОДНОЙ единицы ровно до 1 ₽.
        val cheapestEligible = eligibleUnitPrices.minOrNull()?.let { DiscountCalc.kopecks(it) } ?: 0L
        val giftRequested = if (giftApplied) {
            (cheapestEligible - DiscountCalc.GIFT_FISCAL_MIN_KOPECKS).coerceAtLeast(0L)
        } else 0L
        val voucherRequested = DiscountCalc.kopecks(calc.voucher)
        val cashbackRequested = DiscountCalc.kopecks(calc.cashback)
        // Всё уходит в позиции: на чеке должен остаться минимум 1 ₽.
        val maxPosition = (grossKopecks - DiscountCalc.GIFT_FISCAL_MIN_KOPECKS).coerceAtLeast(0L)
        var room = maxPosition
        val giftKopecks = minOf(giftRequested, room).also { room -= it }
        val voucherKopecks = minOf(voucherRequested, room).also { room -= it }
        val cashbackKopecks = minOf(cashbackRequested, room).also { room -= it }
        val comboKopecks = minOf(comboRequested, room)
        val requested = giftRequested + voucherRequested + cashbackRequested + comboRequested
        return FiscalSplit(
            positionDiscountKopecks = giftKopecks + voucherKopecks + cashbackKopecks + comboKopecks,
            receiptDiscountKopecks = 0L,
            giftApplied = giftApplied,
            voucherId = voucher?.id?.takeIf { voucherKopecks > 0L },
            floorApplied = requested > maxPosition || giftApplied,
            giftKopecks = giftKopecks,
            voucherKopecks = voucherKopecks,
            cashbackKopecks = cashbackKopecks,
            comboKopecks = comboKopecks,
        )
    }

    /**
     * Льгота предзаказа одной суммой: уходит ценами позиций. Комбо складывается с ней
     * в тот же общий лимит (минимум 1 ₽ на чеке).
     */
    private fun orderBenefitSplit(
        grossKopecks: Long,
        benefitRub: BigDecimal,
        comboRequested: Long,
    ): FiscalSplit {
        if (grossKopecks < DiscountCalc.GIFT_FISCAL_MIN_KOPECKS) {
            return FiscalSplit(0L, 0L, giftApplied = false, voucherId = null, floorApplied = false)
        }
        val maxDiscount = grossKopecks - DiscountCalc.GIFT_FISCAL_MIN_KOPECKS
        val requested = DiscountCalc.kopecks(benefitRub).coerceAtLeast(0L)
        val benefit = requested.coerceAtMost(maxDiscount)
        val combo = comboRequested.coerceAtMost(maxDiscount - benefit)
        return FiscalSplit(
            positionDiscountKopecks = benefit + combo,
            receiptDiscountKopecks = 0L,
            giftApplied = false,
            voucherId = null,
            floorApplied = requested + comboRequested > maxDiscount,
            orderBenefitKopecks = benefit,
            comboKopecks = combo,
        )
    }

    /** Без карты остаётся только выгода комбо — тоже ценами позиций. */
    private fun noCardSplit(grossKopecks: Long, comboRequested: Long): FiscalSplit {
        if (comboRequested <= 0L) {
            return FiscalSplit(0L, 0L, giftApplied = false, voucherId = null, floorApplied = false)
        }
        val maxDiscount = (grossKopecks - DiscountCalc.GIFT_FISCAL_MIN_KOPECKS).coerceAtLeast(0L)
        val combo = comboRequested.coerceAtMost(maxDiscount)
        return FiscalSplit(
            positionDiscountKopecks = combo,
            receiptDiscountKopecks = 0L,
            giftApplied = false,
            voucherId = null,
            floorApplied = combo < comboRequested,
            comboKopecks = combo,
        )
    }
}

/**
 * Позиция для Эвотора с ценой «как есть» и (опционально) ценой со скидкой.
 * Позиции не склеиваются: скидочная единица выносится отдельной строкой, чтобы скидка
 * легла ровно на неё.
 */
data class FiscalLine(
    val productUuid: String,
    val name: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    val unitPriceWithDiscount: BigDecimal?,
    val recipe: String? = null,
    /** Группа комбо: нужна, чтобы распределить выгоду по строкам набора. */
    val comboGroupId: String? = null,
) {
    fun total(): BigDecimal = (unitPriceWithDiscount ?: unitPrice).multiply(quantity)
}

object FiscalLines {
    data class Built(
        val lines: List<FiscalLine>,
        /** Сколько кэшбэка реально легло в цену позиций после пола 1 ₽. */
        val cashbackKopecks: Long,
        /** Сколько выгоды комбо реально легло в цену позиций. */
        val comboKopecks: Long,
    )

    private data class Unit(val lineIndex: Int, val priceKopecks: Long, val comboGroupId: String?) {
        var discount: Long = 0L
    }

    /**
     * Раскладывает скидку [split] по позициям корзины в копейках.
     *
     * Порядок: подарок (одна самая дешёвая единица до 1 ₽) → ваучер/кэшбэк по порядку →
     * комбо пропорционально строкам его группы → льгота заказа/остаток по порядку.
     * Каждая единица остаётся минимум за 1 ₽.
     */
    fun build(lines: List<CartLine>, split: FiscalSplit): List<FiscalLine> =
        buildWithApplied(lines, split).lines

    fun buildWithApplied(lines: List<CartLine>, split: FiscalSplit): Built {
        val plain = lines.map {
            FiscalLine(
                productUuid = it.productUuid,
                name = it.name,
                quantity = it.quantity,
                unitPrice = it.priceRub,
                unitPriceWithDiscount = null,
                recipe = it.recipe,
                comboGroupId = it.comboGroupId,
            )
        }
        if (split.positionDiscountKopecks <= 0L) return Built(plain, 0L, 0L)

        // Единицы в копейках: скидка применяется к единицам, а не к строкам целиком.
        val units = ArrayList<Unit>()
        lines.forEachIndexed { idx, line ->
            val qty = line.quantity.setScale(0, RoundingMode.DOWN).toInt().coerceAtLeast(1)
            val priceKopecks = DiscountCalc.kopecks(line.priceRub)
            repeat(qty) { units.add(Unit(idx, priceKopecks, line.comboGroupId)) }
        }
        if (units.isEmpty()) return Built(plain, 0L, 0L)

        var giftApplied = 0L
        if (split.giftApplied && split.giftKopecks > 0L) {
            val giftIdx = giftUnitIndex(units.map { it.priceKopecks }, lines)
            if (giftIdx != null) {
                val unit = units[giftIdx]
                val room = room(unit)
                val take = minOf(split.giftKopecks, room)
                unit.discount += take
                giftApplied = take
            }
        }
        // Ваучер и кэшбэк взаимоисключающие; порядок внутри — по строкам корзины.
        val voucherApplied = allocateSequential(units, split.voucherKopecks)
        val cashbackApplied = allocateSequential(units, split.cashbackKopecks)
        val comboApplied = allocateCombo(units, split.comboKopecks)
        val orderApplied = allocateSequential(units, split.orderBenefitKopecks)
        // Страховка от расхождения округления/пола: остаток — по порядку.
        val accounted = giftApplied + voucherApplied + cashbackApplied + comboApplied + orderApplied
        val leftover = (split.positionDiscountKopecks - accounted).coerceAtLeast(0L)
        if (leftover > 0L) allocateSequential(units, leftover)

        val out = ArrayList<FiscalLine>(plain.size + 2)
        lines.forEachIndexed { idx, _ ->
            val lineUnits = units.filter { it.lineIndex == idx }
            val full = lineUnits.filter { it.discount == 0L }.size
            if (full > 0) {
                out.add(plain[idx].copy(quantity = BigDecimal(full)))
            }
            lineUnits.filter { it.discount > 0L }.forEach { u ->
                val discounted = u.priceKopecks - u.discount
                out.add(
                    plain[idx].copy(
                        quantity = BigDecimal.ONE,
                        unitPriceWithDiscount = BigDecimal(discounted).divide(BigDecimal(100), 2, RoundingMode.DOWN),
                    ),
                )
            }
        }
        return Built(out, cashbackApplied, comboApplied)
    }

    /** Сумма к оплате по позициям, копейки. Должна совпадать с тем, что покажет касса. */
    fun payableKopecks(list: List<FiscalLine>): Long =
        list.fold(0L) { acc, l -> acc + DiscountCalc.kopecks(l.total()) }

    private fun room(unit: Unit): Long =
        (unit.priceKopecks - unit.discount - DiscountCalc.GIFT_FISCAL_MIN_KOPECKS).coerceAtLeast(0L)

    private fun allocateSequential(units: List<Unit>, amount: Long): Long {
        if (amount <= 0L) return 0L
        var remaining = amount
        for (unit in units) {
            if (remaining <= 0L) break
            val take = minOf(room(unit), remaining)
            if (take <= 0L) continue
            unit.discount += take
            remaining -= take
        }
        return amount - remaining
    }

    /**
     * Комбо: пропорционально ценам единиц одной группы, с добором остатка.
     * Если комбо-строк в чеке нет (старые данные) — обычный порядок.
     */
    private fun allocateCombo(units: List<Unit>, amount: Long): Long {
        if (amount <= 0L) return 0L
        val comboUnits = units.filter { it.comboGroupId != null }
        val targets = comboUnits.ifEmpty { units }
        var remaining = amount
        val weight = targets.sumOf { it.priceKopecks.toLong() }
        if (weight > 0L) {
            targets.forEachIndexed { index, unit ->
                if (remaining <= 0L) return@forEachIndexed
                val share = if (index == targets.lastIndex) remaining else amount * unit.priceKopecks / weight
                val take = minOf(room(unit), share.coerceAtLeast(0L), remaining)
                if (take <= 0L) return@forEachIndexed
                unit.discount += take
                remaining -= take
            }
        }
        if (remaining > 0L) remaining -= allocateSequential(targets, remaining)
        if (remaining > 0L) remaining -= allocateSequential(units, remaining)
        return amount - remaining
    }

    private fun giftUnitIndex(prices: List<Long>, lines: List<CartLine>): Int? {
        // Самая дешёвая единица среди подарочных позиций (не добавки).
        var best: Int? = null
        var bestPrice = Long.MAX_VALUE
        var offset = 0
        lines.forEach { line ->
            val qty = line.quantity.setScale(0, RoundingMode.DOWN).toInt().coerceAtLeast(1)
            if (line.freeEligible && line.optionId == null) {
                for (k in 0 until qty) {
                    val i = offset + k
                    if (i < prices.size && prices[i] < bestPrice) {
                        bestPrice = prices[i]; best = i
                    }
                }
            }
            offset += qty
        }
        return best
    }
}
