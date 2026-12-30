package ru.sixthcup.evotor.integration

import android.os.RemoteException
import android.util.Log
import org.json.JSONObject
import ru.evotor.framework.core.IntegrationService
import ru.evotor.framework.core.action.event.receipt.discount.ReceiptDiscountEvent
import ru.evotor.framework.core.action.event.receipt.discount.ReceiptDiscountEventProcessor
import ru.evotor.framework.core.action.processor.ActionProcessor
import ru.evotor.framework.receipt.Receipt
import ru.evotor.framework.receipt.ReceiptApi
import ru.sixthcup.evotor.data.CardSession
import ru.sixthcup.evotor.data.CheckoutChoice
import ru.sixthcup.evotor.data.Choice
import ru.sixthcup.evotor.data.FiscalCalc
import ru.sixthcup.evotor.data.FiscalLines
import ru.sixthcup.evotor.data.Cart
import ru.sixthcup.evotor.data.DiscountCalc
import ru.sixthcup.evotor.data.DiscountFailure
import ru.sixthcup.evotor.data.PreorderPullSession
import ru.sixthcup.evotor.data.SalePrintLoyalty
import ru.sixthcup.evotor.data.SalePrintStore
import ru.sixthcup.evotor.data.CardInfo
import ru.sixthcup.evotor.data.CardProgress
import ru.sixthcup.evotor.data.VoucherCalc
import ru.sixthcup.evotor.net.DeviceLog
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Applies the discount for the bonus that the backend RESERVED when the QR was scanned
 * (free cup and/or cashback) and writes extras.sc for the backend to read after the SELL.
 * The terminal never decides balances: if there is no reservation, no discount is given.
 */
class DiscountIntegrationService : IntegrationService() {
    override fun createProcessors(): MutableMap<String, ActionProcessor>? {
        val map = HashMap<String, ActionProcessor>()
        map[ReceiptDiscountEvent.NAME_SELL_RECEIPT] = object : ReceiptDiscountEventProcessor() {
            override fun call(action: String, event: ReceiptDiscountEvent, callback: Callback) {
                try {
                    val info = CardSession.get(applicationContext)
                    // Сессия предзаказа действует только пока её состав реально в корзине:
                    // иначе устаревший id/льгота испортили бы следующий чек.
                    val cartKeys = Cart.all().map { it.cartKey }
                    val preorderId = PreorderPullSession.orderId()
                        ?.takeIf { id -> cartKeys.any { it.startsWith("pre:$id:") } }
                    // Льгота заказа уже сидит в ценах позиций (SellLauncher). Карточные правила
                    // в этот чек не добавляем — иначе спишутся два правила сразу.
                    val orderBenefit = if (preorderId != null) PreorderPullSession.benefit() else null
                    if (orderBenefit != null) {
                        Log.i(
                            "DiscountIntegration",
                            "order_benefit order=${preorderId?.take(8)} kind=${orderBenefit.kind} " +
                                "rub=${orderBenefit.amountRub.toPlainString()} positions_only=1",
                        )
                        // Деньги уже в ценах позиций (SellLauncher); чековую скидку не возвращаем.
                        callback.skip()
                        return
                    }
                    if (info == null || info.code.isEmpty()) {
                        // Комбо и раньше уходило в позиции через SellLauncher; на чек — ничего.
                        Log.i("DiscountIntegration", "loyalty_discount_skip reason=no_card positions_only=1")
                        callback.skip()
                        return
                    }
                    val now = System.currentTimeMillis() / 1000
                    val reservedBase = DiscountCalc.reserved(info, now)
                    val reserved = reservedBase && info.canRedeem && CardSession.hasSecureProof(info)
                    val prices = receiptUnitPrices()
                    val receiptGross = prices.fold(BigDecimal.ZERO) { a, p -> a.add(p.second) }
                    // Если позиции открытого чека прочитать не удалось, берём корзину APK:
                    // иначе gross = 0 и любая скидка обнулялась min(gross) — чек уходил полной суммой.
                    val cartGross = Cart.gross()
                    val gross = if (receiptGross.signum() > 0) receiptGross else cartGross
                    // Подарок применяется только к реальным подарочным строкам корзины.
                    // Нельзя подменять их «самой дешёвой позицией чека»: еда/добавка
                    // получила бы скидку, которую backend не подтвердит.
                    val cartEligible = Cart.giftEligibleLines().map { it.priceRub }
                    val eligibleUnitPrices = cartEligible
                    if (cartEligible.isEmpty() && prices.isNotEmpty()) {
                        Log.w("DiscountIntegration", "gift_eligible_missing cart_empty=true receiptPositions=${prices.size}")
                    }
                    val requestedCb = if (CheckoutChoice.cashback(applicationContext)) CheckoutChoice.cashbackKopecks(applicationContext) else 0L
                    val freeChosen = CheckoutChoice.free(applicationContext)
                    // Ваучер: только с резервом и, если не stackable, без подарка.
                    val chosenVoucher = info.vouchers.firstOrNull { it.id == CheckoutChoice.voucherId(applicationContext) }
                    val choice = Choice.normalize(
                        freeChosen,
                        CheckoutChoice.cashback(applicationContext),
                        requestedCb,
                        CheckoutChoice.voucherId(applicationContext),
                    )
                    // Единый расчёт: та же функция, что рисует «к оплате» на экране кассы.
                    val calc = DiscountCalc.compute(
                        gross, eligibleUnitPrices, reserved, choice.free, info.freeAvailable, requestedCb, info.cashbackKopecks,
                        voucher = chosenVoucher,
                        voucherAllowed = VoucherCalc.allowedTogether(
                            chosenVoucher,
                            DiscountCalc.freeApplies(reserved, choice.free, info.freeAvailable, eligibleUnitPrices),
                        ),
                        cashbackAllowed = CardSession.cashbackRedeemable(info, reservedBase),
                    )
                    val freeDiscount = calc.free
                    val cbRub = calc.cashback
                    val freeApplied = freeDiscount.signum() > 0
                    // Комбо — такая же скидка, как кэшбэк: уходит ценой позиций в SellLauncher.
                    val comboRub = CheckoutChoice.comboRub(applicationContext)
                    val grossKopecks = DiscountCalc.kopecks(gross)
                    val split = FiscalCalc.split(gross, eligibleUnitPrices, info, choice, now, comboRub = comboRub)
                    val cartLines = Cart.all()
                    val built = if (cartLines.isNotEmpty()) FiscalLines.buildWithApplied(cartLines, split) else null
                    val voucherKopecks = built?.voucherKopecks ?: split.voucherKopecks
                    val appliedVoucherId = split.voucherId?.takeIf { voucherKopecks > 0L }
                    // Фактическая скидка после пола 1 ₽; cb в extras не должен превышать её.
                    val cbKopecks = built?.cashbackKopecks ?: split.cashbackKopecks
                    val appliedDiscountKopecks = built?.appliedDiscountKopecks ?: split.positionDiscountKopecks
                    val actualPayableKopecks = built?.payableKopecks ?: (grossKopecks - split.positionDiscountKopecks)
                    logDiscount(
                        reserved = reserved,
                        freeChosen = freeChosen,
                        freeAvail = info.freeAvailable,
                        eligibleCount = eligibleUnitPrices.size,
                        freeRub = freeDiscount,
                        cbRub = cbRub,
                        hasOp = info.reservationId != null,
                    )
                    // Снимок для печати: PrintExtra сработает после оплаты, спросить сервер будет нельзя.
                    savePrintSnapshot(info, freeApplied, cbKopecks)
                    if (receiptGross.signum() <= 0) {
                        Log.w("DiscountIntegration", "receipt_positions_unavailable fallback=cart grossKopecks=$grossKopecks")
                    }
                    Log.i(
                        "DiscountIntegration",
                        "fiscal_discount gross=$grossKopecks discount=$appliedDiscountKopecks " +
                            "net=$actualPayableKopecks gift=$freeApplied " +
                            "voucher=${appliedVoucherId ?: 0} cashback=$cbKopecks combo=${built?.comboKopecks ?: split.comboKopecks} " +
                            "applied=$appliedDiscountKopecks payable=$actualPayableKopecks " +
                            "on_positions=${split.positionDiscountKopecks} receiptPositions=${prices.size} " +
                            "receipt_discount=0 reason=already_on_positions",
                    )
                    DeviceLog.info(
                        "fiscal_discount",
                        JSONObject()
                            .put("gross", grossKopecks)
                            .put("discount", appliedDiscountKopecks)
                            .put("net", actualPayableKopecks)
                            .put("gift", freeApplied)
                            .put("voucher", appliedVoucherId ?: 0)
                            .put("cashback", cbKopecks)
                            .put("combo", built?.comboKopecks ?: split.comboKopecks)
                            .put("applied", appliedDiscountKopecks)
                            .put("payable", actualPayableKopecks)
                            .put("receiptPositions", prices.size),
                    )
                    // extras уже записал SellLauncher; чековую скидку не возвращаем — иначе удвоение.
                    callback.skip()
                } catch (t: Throwable) {
                    // Тихий skip скрывал дефект: пишем причину и показываем кассиру сообщение.
                    Log.e("DiscountIntegration", "discount_failed", t)
                    DeviceLog.error("discount_failed", JSONObject().put("error", t.javaClass.simpleName))
                    DiscountFailure.report(applicationContext, t.javaClass.simpleName)
                    try { callback.skip() } catch (_: Exception) {}
                }
                // ВАЖНО: CheckoutChoice здесь НЕ чистим. Эвотор может пересчитать чек несколько раз
                // (добавили позицию, сменили оплату) — очистка здесь отнимала уже применённый подарок.
                // Выбор живёт до конца чека: чистится при подтверждении оплаты или отмене.
            }
        }
        return map
    }

    /** (unit price, line total) for every position of the open sell receipt. */
    /**
     * Диагностика: почему скидка применена или не применена. По этим строкам на терминале
     * видно причину без разбора кода.
     */
    private fun logDiscount(
        reserved: Boolean,
        freeChosen: Boolean,
        freeAvail: Int,
        eligibleCount: Int,
        freeRub: BigDecimal,
        cbRub: BigDecimal,
        hasOp: Boolean,
    ) {
        if (freeRub.signum() > 0 || cbRub.signum() > 0) {
            Log.i(
                "DiscountIntegration",
                "loyalty_discount reserved=$reserved freeChosen=$freeChosen freeAvail=$freeAvail " +
                    "eligibleCount=$eligibleCount freeRub=${freeRub.toPlainString()} cbRub=${cbRub.toPlainString()} " +
                    "op=${if (hasOp) "yes" else "no"}",
            )
            return
        }
        val reason = when {
            !reserved -> "no_reservation"
            freeChosen && eligibleCount == 0 -> "no_eligible"
            freeChosen && freeAvail <= 0 -> "no_free_available"
            !freeChosen -> "not_chosen"
            else -> "no_benefit"
        }
        Log.i(
            "DiscountIntegration",
            "loyalty_discount_skip reason=$reason reserved=$reserved freeChosen=$freeChosen " +
                "freeAvail=$freeAvail eligibleCount=$eligibleCount op=${if (hasOp) "yes" else "no"}",
        )
    }

    /** Что напечатать про лояльность на этом чеке. Персональных данных нет. */
    private fun savePrintSnapshot(info: CardInfo?, freeApplied: Boolean, cbKopecks: Long) {
        try {
            val card = info?.takeIf { it.code.isNotEmpty() || it.cardCode.isNotEmpty() }
            if (card == null) {
                SalePrintStore.save(
                    applicationContext,
                    SalePrintLoyalty(cardFound = false, progressCurrent = 0, progressTarget = 0, progressKnown = false),
                )
                return
            }
            val progress = CardProgress.of(card)
            SalePrintStore.save(
                applicationContext,
                SalePrintLoyalty(
                    cardFound = true,
                    progressCurrent = progress.cups,
                    progressTarget = progress.goal,
                    // Для ручного кода сервер скрывает прогресс — недостоверное «0 из 5» не печатаем.
                    progressKnown = progress.giftKnown,
                    // Чашки считает backend в poll; на кассе этой цифры ещё нет — не выдумываем.
                    cupsEarnedThisSale = 0,
                    rewardApplied = freeApplied || cbKopecks > 0,
                    rewardTitle = if (freeApplied) "Бесплатный кофе" else if (cbKopecks > 0) "Кэшбэк" else null,
                ),
            )
        } catch (t: Throwable) {
            Log.w("DiscountIntegration", "print_snapshot_failed", t)
        }
    }

    private fun receiptUnitPrices(): List<Pair<BigDecimal, BigDecimal>> {
        return try {
            val receipt = ReceiptApi.getReceipt(this, Receipt.Type.SELL) ?: return emptyList()
            (receipt.getPositions() ?: return emptyList()).map { p ->
                val total = p.getTotalWithoutDiscounts() ?: BigDecimal.ZERO
                val qty = p.getQuantity()?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
                Pair(total.divide(qty, 2, RoundingMode.DOWN), total)
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

}
