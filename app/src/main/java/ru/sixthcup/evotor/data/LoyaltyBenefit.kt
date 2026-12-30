package ru.sixthcup.evotor.data

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Итог по льготам для одного чека в виде, готовом для UI: строки, скидка, к оплате.
 *
 * Числа считает [DiscountCalc] — тот же объект, которым пользуется
 * `DiscountIntegrationService`, поэтому сумма на экране и сумма в чеке совпадают.
 */
data class Benefits(
    val free: BigDecimal,
    val voucher: BigDecimal,
    val cashback: BigDecimal,
    /** Скидка, которая уйдёт в фискальный чек (совпадает с `PayBreakdown.discountKopecks`). */
    val total: BigDecimal,
    val payable: BigDecimal,
    val voucherTitle: String?,
    /** Сработал фискальный пол 1 ₽: чек не может стать нулевым. */
    val floorApplied: Boolean = false,
    /** Скидка льготы предзаказа: карточные free/voucher/cashback при этом нулевые. */
    val orderBenefit: BigDecimal = BigDecimal.ZERO,
    val orderBenefitTitle: String? = null,
) {
    val hasAny: Boolean get() = total.signum() > 0
    val hasGift: Boolean get() = free.signum() > 0
    val hasVoucher: Boolean get() = voucher.signum() > 0
    val hasCashback: Boolean get() = cashback.signum() > 0
    val hasOrderBenefit: Boolean get() = orderBenefit.signum() > 0

    /** Короткая подпись для полосы корзины: «подарок −180 ₽ · ваучер −60 ₽». */
    fun shortLabel(): String? {
        val parts = ArrayList<String>(3)
        if (hasOrderBenefit) parts.add("бонус заказа −${money(orderBenefit)}")
        if (hasGift) parts.add("подарок −${money(free)}")
        if (hasVoucher) parts.add("ваучер −${money(voucher)}")
        if (hasCashback) parts.add("кэшбэк −${money(cashback)}")
        return if (parts.isEmpty()) null else parts.joinToString(" · ")
    }

    /** Строки для блока льгот в корзине и в листе перед оплатой. */
    fun lines(): List<String> {
        val out = ArrayList<String>(3)
        if (hasOrderBenefit) {
            out.add((orderBenefitTitle?.takeIf { it.isNotBlank() }?.let { "Бонус заказа «$it»" } ?: "Бонус заказа") +
                " −${money(orderBenefit)}" + if (floorApplied) " (в чеке 1 ₽)" else "")
        }
        if (hasGift) out.add("Подарок −${money(free)}" + if (floorApplied) " (в чеке 1 ₽)" else "")
        if (hasVoucher) out.add((voucherTitle?.let { "Ваучер «$it»" } ?: "Ваучер") + " −${money(voucher)}")
        if (hasCashback) out.add("Кэшбэк −${money(cashback)}")
        return out
    }

    private fun money(v: BigDecimal): String =
        v.setScale(2, RoundingMode.DOWN).stripTrailingZeros().toPlainString() + " ₽"

    companion object {
        val NONE = Benefits(
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null,
            orderBenefit = BigDecimal.ZERO,
        )
    }
}

object LoyaltyPreview {
    /**
     * @param gross сумма чека до скидок (без комбо)
     * @param eligible цены единиц, участвующих в подарке
     */
    fun of(
        card: CardInfo?,
        choice: Choice,
        gross: BigDecimal,
        eligible: List<BigDecimal>,
        nowSec: Long,
        /**
         * Льгота предзаказа (из `PreorderPullSession`). Если задана — она единственное правило,
         * карточные подарок/ваучер/кэшбэк в этот чек не идут.
         */
        orderBenefit: OrderBenefit? = null,
        /**
         * Строки корзины: по ним считается фактическая скидка в позициях (пол 1 ₽ на единицу),
         * чтобы цифра на экране совпала с чеком. Пусто — берём расчёт из [FiscalCalc].
         */
        lines: List<CartLine> = emptyList(),
        /** Выгода комбо (рубли): считается тем же split, что уйдёт в чек. */
        comboRub: BigDecimal = BigDecimal.ZERO,
    ): Benefits {
        if (orderBenefit != null && orderBenefit.hasAmount && gross.signum() > 0) {
            val split = FiscalCalc.split(
                gross, eligible, card, choice, nowSec,
                orderBenefitRub = orderBenefit.amountRub,
                comboRub = comboRub,
            )
            val appliedKopecks = if (lines.isEmpty()) {
                split.totalDiscountKopecks
            } else {
                (DiscountCalc.kopecks(gross) - FiscalLines.payableKopecks(FiscalLines.build(lines, split)))
                    .coerceAtLeast(0L)
            }
            val total = BigDecimal(appliedKopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN)
            val payable = BigDecimal((DiscountCalc.kopecks(gross) - appliedKopecks).coerceAtLeast(0))
                .divide(BigDecimal(100), 2, RoundingMode.DOWN)
            return Benefits(
                free = BigDecimal.ZERO,
                voucher = BigDecimal.ZERO,
                cashback = BigDecimal.ZERO,
                total = total,
                payable = payable,
                voucherTitle = null,
                floorApplied = split.floorApplied,
                orderBenefit = total,
                orderBenefitTitle = orderBenefit.title.takeIf { it.isNotBlank() },
            )
        }
        if (card == null || card.code.isEmpty()) {
            // Без карты остаётся только комбо — тоже через общий split.
            val bd = FiscalCalc.split(gross, eligible, null, choice, nowSec, comboRub = comboRub)
            val grossKopecks = DiscountCalc.kopecks(gross)
            val built = if (lines.isNotEmpty()) FiscalLines.buildWithApplied(lines, bd) else null
            val appliedKopecks = if (built != null) {
                (grossKopecks - FiscalLines.payableKopecks(built.lines)).coerceAtLeast(0L)
            } else {
                bd.totalDiscountKopecks
            }
            val payable = BigDecimal((grossKopecks - appliedKopecks).coerceAtLeast(0L))
                .divide(BigDecimal(100), 2, RoundingMode.DOWN)
            return Benefits.NONE.copy(
                total = BigDecimal(appliedKopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN),
                payable = payable,
                floorApplied = bd.floorApplied || (built != null && appliedKopecks < bd.totalDiscountKopecks),
            )
        }
        val voucher = choice.voucherId?.let { id -> card.vouchers.firstOrNull { it.id == id } }
        // Итог и части — из того же расклада, что уходит в позиции: цифры не разойдутся.
        val bd = FiscalCalc.split(gross, eligible, card, choice, nowSec, comboRub = comboRub)
        val grossKopecks = DiscountCalc.kopecks(gross)
        val built = if (lines.isNotEmpty()) FiscalLines.buildWithApplied(lines, bd) else null
        val appliedKopecks = if (built != null) {
            (grossKopecks - FiscalLines.payableKopecks(built.lines)).coerceAtLeast(0L)
        } else {
            bd.totalDiscountKopecks
        }
        val total = BigDecimal(appliedKopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN)
        val payable = BigDecimal((grossKopecks - appliedKopecks).coerceAtLeast(0L))
            .divide(BigDecimal(100), 2, RoundingMode.DOWN)
        fun rub(kopecks: Long): BigDecimal =
            BigDecimal(kopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN)
        val voucherKopecks = built?.voucherKopecks ?: bd.voucherKopecks
        val giftKopecks = built?.giftKopecks ?: bd.giftKopecks
        val cashbackKopecks = built?.cashbackKopecks ?: bd.cashbackKopecks
        return Benefits(
            free = rub(giftKopecks),
            voucher = rub(voucherKopecks),
            cashback = rub(cashbackKopecks),
            total = total,
            payable = payable,
            voucherTitle = voucher?.title?.takeIf { voucherKopecks > 0L },
            floorApplied = bd.floorApplied || (built != null && appliedKopecks < bd.totalDiscountKopecks),
        )
    }

    /** Можно ли предложить гостю выбор льготы сразу после привязки карты. */
    fun canOffer(card: CardInfo?, nowSec: Long): Boolean {
        if (card == null || card.code.isEmpty() || card.errorCode != null) return false
        if (!card.canRedeem) return false
        if (card.freeStatus == "OFFLINE" || card.freeStatus == "ERROR") return false
        // Ручной числовой код не даёт безопасного proof; телефон и QR — дают.
        if (!CardSession.hasSecureProof(card)) return false
        if (!DiscountCalc.reserved(card, nowSec)) return false
        return card.freeAvailable > 0 || card.vouchers.isNotEmpty()
    }
}
