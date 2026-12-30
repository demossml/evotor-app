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
    /** Процент сертификата, если применён percent-ваучер; нужен для округления цены вверх до рубля. */
    val voucherPercent: Int? = null,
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
            voucherPercent = voucher?.takeIf { it.isPercent && voucherKopecks > 0L }?.value,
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
        val giftKopecks: Long = 0L,
        val voucherKopecks: Long = 0L,
        val orderBenefitKopecks: Long = 0L,
    ) {
        val appliedDiscountKopecks: Long
            get() = giftKopecks + voucherKopecks + cashbackKopecks + comboKopecks + orderBenefitKopecks
        val payableKopecks: Long get() = FiscalLines.payableKopecks(lines)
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
        val applied = PositionDiscountCalculator.apply(lines, split)
        val unitsByLine = applied.units.groupBy { it.lineIndex }
        val out = ArrayList<FiscalLine>(plain.size + 2)
        lines.forEachIndexed { idx, _ ->
            val lineUnits = unitsByLine[idx].orEmpty()
            val full = lineUnits.count { it.discountKopecks == 0L }
            if (full > 0) {
                out.add(plain[idx].copy(quantity = BigDecimal(full)))
            }
            lineUnits.filter { it.discountKopecks > 0L }.forEach { u ->
                val discounted = u.finalPriceKopecks
                out.add(
                    plain[idx].copy(
                        quantity = BigDecimal.ONE,
                        unitPriceWithDiscount = BigDecimal(discounted).divide(BigDecimal(100), 2, RoundingMode.DOWN),
                    ),
                )
            }
        }
        return Built(
            lines = out,
            cashbackKopecks = applied.cashbackKopecks,
            comboKopecks = applied.comboKopecks,
            giftKopecks = applied.giftKopecks,
            voucherKopecks = applied.voucherKopecks,
            orderBenefitKopecks = applied.orderBenefitKopecks,
        )
    }

    /** Сумма к оплате по позициям, копейки. Должна совпадать с тем, что покажет касса. */
    fun payableKopecks(list: List<FiscalLine>): Long =
        list.fold(0L) { acc, l -> acc + DiscountCalc.kopecks(l.total()) }
}
