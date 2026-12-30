package ru.sixthcup.evotor.sell

import android.app.Activity
import android.os.Looper
import android.util.Log
import org.json.JSONObject
import ru.evotor.framework.core.IntegrationManagerCallback
import ru.evotor.framework.core.IntegrationManagerFuture
import ru.evotor.framework.core.action.command.open_receipt_command.OpenSellReceiptCommand
import ru.evotor.framework.core.action.event.receipt.changes.position.PositionAdd
import ru.evotor.framework.core.action.event.receipt.changes.receipt.SetExtra
import ru.evotor.framework.inventory.InventoryApi
import ru.evotor.framework.inventory.ProductItem
import ru.evotor.framework.navigation.NavigationApi
import ru.evotor.framework.receipt.Position
import ru.evotor.framework.receipt.Receipt
import ru.evotor.framework.receipt.ReceiptApi
import ru.sixthcup.evotor.data.CardSession
import ru.sixthcup.evotor.data.Cart
import ru.sixthcup.evotor.data.CheckoutChoice
import ru.sixthcup.evotor.data.Choice
import ru.sixthcup.evotor.data.ChoicePrint
import ru.sixthcup.evotor.data.ChoicePrintStore
import ru.sixthcup.evotor.data.DiscountCalc
import ru.sixthcup.evotor.data.FiscalCalc
import ru.sixthcup.evotor.data.FiscalLines
import ru.sixthcup.evotor.data.PendingPayment
import ru.sixthcup.evotor.data.PreorderPullSession
import ru.sixthcup.evotor.data.QueueNumberStore
import ru.sixthcup.evotor.data.VoucherCalc
import ru.sixthcup.evotor.net.DeviceLog
import java.math.BigDecimal

/**
 * Передача собранных позиций в Эвотор. APK — не касса: суммы, налоги и оплату считает POS.
 *
 * Docs: https://developer.evotor.ru/docs/doc_java_receipt_creation.html
 * `OpenSellReceiptCommand(positionAddList, setExtra).process(...)` открывает чек продажи;
 * по OK управление сразу возвращается Эвотору — `NavigationApi.createIntentForSellReceiptPayment()`.
 * Товар и все платные добавки уходят одним вызовом списком `PositionAdd` — это штатный
 * механизм integration-library v0.6.27, отдельный «добавить позицию» не нужен.
 */
object SellLauncher {

    data class Outcome(
        val ok: Boolean,
        val message: String,
        /** Позиция не найдена в номенклатуре терминала — нужно обновить каталог. */
        val catalogRefresh: Boolean = false,
        /** Чек не открывался: позиции в Эвотор не передавались (частичной продажи нет). */
        val blockedBeforeSend: Boolean = false,
    )

    fun openSellReceipt(
        activity: Activity,
        freeApplied: Boolean,
        spendCashback: Boolean,
        cashbackKopecks: Long,
        voucherId: Int? = null,
        /**
         * Номенклатура, уже проверенная вызывающим до резервирования номера очереди.
         * `null` — искать в терминале здесь (старое поведение).
         */
        preflight: Map<String, ProductItem.Product>? = null,
        /** Уже прочитанный черновик чека из фонового preflight; не вызываем ReceiptApi на UI. */
        preflightReceipt: Receipt? = null,
        onDone: (Outcome) -> Unit,
    ) {
        val deliver: (Outcome) -> Unit = { outcome ->
            val apply = {
                if (!activity.isFinishing && !activity.isDestroyed) onDone(outcome)
            }
            if (Looper.myLooper() == Looper.getMainLooper()) apply()
            else activity.runOnUiThread(apply)
        }
        val lines = Cart.all()
        if (lines.isEmpty()) {
            deliver(Outcome(false, "Корзина пуста"))
            return
        }
        try {
            val positionAdds = ArrayList<PositionAdd>(lines.size + 2)
            // Льгота уходит в чек ценами позиций: receiptDiscount срабатывает не на всех прошивках.
            // Предзаказ: если его состав действительно в корзине, заказ несёт своё правило льготы.
            val preorderId = PreorderPullSession.orderId()
            val preorderInCart = preorderId != null && lines.any { it.cartKey.startsWith("pre:$preorderId:") }
            // В чек уходит только сессия, чьи строки реально лежат в корзине.
            val preorderForExtra = preorderId?.takeIf { preorderInCart }
            val orderBenefit = if (preorderInCart) PreorderPullSession.benefit() else null
            // Комбо — такая же скидка, как кэшбэк: уходит ценой позиций, а не чековым discount.
            val comboRub = CheckoutChoice.comboRub(activity)
            val split = FiscalCalc.split(
                Cart.gross(), Cart.giftEligibleLines().map { it.priceRub },
                CardSession.get(activity), Choice.normalize(freeApplied, spendCashback, cashbackKopecks, voucherId),
                System.currentTimeMillis() / 1000,
                orderBenefitRub = orderBenefit?.amountRub ?: BigDecimal.ZERO,
                comboRub = comboRub,
            )
            val built = FiscalLines.buildWithApplied(lines, split)
            val fiscalLines = built.lines
            if (split.positionDiscountKopecks > 0) {
                // Пол 1 ₽ на единицу может «съесть» последний рубль скидки — фиксируем в лог.
                val appliedPosition = DiscountCalc.kopecks(Cart.gross()) - FiscalLines.payableKopecks(fiscalLines)
                if (appliedPosition < split.positionDiscountKopecks) {
                    Log.w(
                        "SellLauncher",
                        "discount_shortfall requested=${split.positionDiscountKopecks} " +
                            "applied=$appliedPosition reason=min_1_ruble_per_unit",
                    )
                }
                Log.i(
                    "SellLauncher",
                    "fiscal_positions discount=${built.appliedDiscountKopecks} gift=${built.giftKopecks > 0L} " +
                        "voucher=${if (built.voucherKopecks > 0L) split.voucherId ?: 0 else 0} cashback=${built.cashbackKopecks} " +
                        "combo=${built.comboKopecks} payable=${built.payableKopecks} lines=${fiscalLines.size}",
                )
            }
            // Решение «какие строки корзины станут позициями и по какой цене» считает чистый
            // ReceiptPlan (его же проверяют тесты); здесь только обращение к номенклатуре терминала.
            val terminal = HashMap<String, ProductItem.Product?>()
            val plan = ReceiptPlan.plan(fiscalLines) { uuid ->
                val item = preflight?.get(uuid) ?: try {
                    InventoryApi.getProductByUuid(activity, uuid) as? ProductItem.Product
                } catch (_: Throwable) {
                    null
                }
                terminal[uuid] = item
                item?.let { TerminalItem(it.uuid, it.price) }
            }
            // Товара нет в номенклатуре — чек не открываем: «ручная» позиция из
            // newInstance(uuid, productUuid, name, Measure, …) получает ProductType.NORMAL
            // и TaxNumber = null, корректную фискализацию гарантировать нельзя.
            val blocked = ReceiptPlan.blockReason(plan)
            if (blocked != null) {
                plan.missing.forEach { m ->
                    Log.e("SellLauncher", "position_missing_in_terminal product=${m.productUuid} name=${m.name}")
                }
                deliver(
                    Outcome(
                        ok = false,
                        message = blocked,
                        catalogRefresh = plan.missing.isNotEmpty() || plan.priceMismatch.isNotEmpty() || plan.missingPrice.isNotEmpty(),
                        blockedBeforeSend = true,
                    ),
                )
                return
            }
            plan.priceMismatch.forEach { uuid ->
                Log.w("SellLauncher", "price_mismatch product=$uuid")
            }
            plan.positions.forEach { pos ->
                // Позиция с настоящим товаром Эвотор несёт его НДС/тип/код/единицу измерения.
                val item = terminal[pos.productUuid]
                    ?: error("position without terminal item ${pos.productUuid}")
                val builder = Position.Builder.newInstance(item, pos.quantity).setPrice(pos.price)
                // Цена со скидкой — только когда она реально ниже; 0 ₽ не бывает (пол 1 ₽ в FiscalCalc).
                pos.discountPrice?.let { discounted ->
                    builder.setPriceWithDiscountPosition(discounted)
                    Log.i(
                        "SellLauncher",
                        "fiscal_pos product=${pos.productUuid} price=${pos.price.toPlainString()} " +
                            "withDiscount=${discounted.toPlainString()} qty=${pos.quantity.toPlainString()}",
                    )
                }
                positionAdds.add(PositionAdd(builder.build()))
            }
            if (positionAdds.isEmpty()) {
                // Недостижимо после blockReason, но чек без позиций открывать нельзя.
                deliver(Outcome(false, "Корзина пуста"))
                return
            }
            val card = CardSession.get(activity)
            val queue = QueueNumberStore.peek(activity)
            // Решение кассира фиксируем до открытия чека: модель сама снимает «ваучер + кэшбэк».
            CheckoutChoice.save(activity, freeApplied, spendCashback, cashbackKopecks, voucherId)
            // Единый контракт extras: { appId: { sc: {v:2,c,op,free,cb,ts,kind} } } + плоский sc.
            var extrasFree = 0
            var extrasCb = 0L
            var extrasHasOp = card?.reservationId != null
            var extrasVoucher = 0
            val setExtra = when {
                // Льгота предзаказа — единственное правило чека: карточные free/cb/ваучер не шлём.
                orderBenefit != null -> {
                    Log.i(
                        "SellLauncher",
                        "order_benefit order=${preorderId?.take(8)} kind=${orderBenefit.kind} " +
                            "rub=${orderBenefit.amountRub.toPlainString()} card=${card != null}",
                    )
                    SetExtra(
                        CardSession.extras(
                            card, freeApplied = false, cashbackKopecks = 0L, queue = queue,
                            voucherId = null,
                            // Предзаказ, состав которого лежит в этом чеке: backend свяжет SELL с заказом.
                            preorderId = preorderForExtra,
                        ),
                    )
                }
                card != null && card.code.isNotEmpty() -> {
                    val reservedBase = DiscountCalc.reserved(card, System.currentTimeMillis() / 1000)
                    val reserved = reservedBase && card.canRedeem && CardSession.hasSecureProof(card)
                    val eligible = Cart.giftEligibleLines().map { it.priceRub }
                    val voucher = card.vouchers.firstOrNull { it.id == voucherId }
                    val calc = DiscountCalc.compute(
                        Cart.gross(), eligible, reserved, freeApplied, card.freeAvailable,
                        if (spendCashback) cashbackKopecks else 0L, card.cashbackKopecks,
                        voucher = voucher,
                        voucherAllowed = VoucherCalc.allowedTogether(
                            voucher,
                            DiscountCalc.freeApplies(reserved, freeApplied, card.freeAvailable, eligible),
                        ),
                        cashbackAllowed = CardSession.cashbackRedeemable(card, reservedBase),
                    )
                    extrasFree = if (built.giftKopecks > 0L) 1 else 0
                    // Фактическая скидка после пола 1 ₽; иначе backend спишет больше, чем ушло в чек.
                    extrasCb = built.cashbackKopecks
                    extrasHasOp = card.reservationId != null
                    // Ваучер уходит только если он реально даёт скидку (резерв есть, stackable соблюдён).
                    extrasVoucher = if (built.voucherKopecks > 0L) voucher?.id ?: 0 else 0
                Log.i(
                    "SellLauncher",
                    "receipt_discount free=${extrasFree} cb=$extrasCb voucher=$extrasVoucher " +
                        "voucherRub=${calc.voucher.toPlainString()} total=${calc.total.toPlainString()} " +
                        "applied=${built.appliedDiscountKopecks} payable=${built.payableKopecks}",
                )
                    DeviceLog.info(
                        "receipt_discount",
                        JSONObject()
                            .put("free", extrasFree)
                            .put("cb", extrasCb)
                            .put("voucher", extrasVoucher)
                            .put("voucherRub", calc.voucher.toPlainString())
                            .put("total", calc.total.toPlainString())
                            .put("applied", built.appliedDiscountKopecks)
                            .put("payable", built.payableKopecks),
                    )
                    SetExtra(
                        CardSession.extras(
                            card, extrasFree > 0, extrasCb,
                            queue = queue,
                            voucherId = extrasVoucher.takeIf { it > 0 },
                            preorderId = preorderForExtra,
                        ),
                    )
                }
                // Карты нет, но состав предзаказа в чеке: backend должен получить sc.preorder.
                preorderForExtra != null -> SetExtra(
                    CardSession.extras(
                        info = null, freeApplied = false, cashbackKopecks = 0L,
                        queue = queue, voucherId = null, preorderId = preorderForExtra,
                    ),
                )
                else -> null
            }

            val positionsTotal = Cart.all().sumOf { line -> line.lineTotal() }
            val hasToppings = lines.any { it.optionId != null }

            // Выбор без цены (корица): печатается PrintExtra, в позиции чека не входит. Сохраняем
            // до открытия чека — PrintExtra срабатывает уже после оплаты.
            ChoicePrintStore.save(activity, ChoicePrint.entriesFrom(lines))

            // Гонка «проверка в sendReceipt → открытие чека»: между ними до 1.5 с ожидания номера
            // очереди. Если черновик появился за это время, команда дополнит его — фиксируем в лог.
            val raceReceipt = preflightReceipt
            if (raceReceipt != null && raceReceipt.getPositions().isNotEmpty()) {
                Log.w("SellLauncher", "receipt_race_detected positions=${raceReceipt.getPositions().size}")
            } else if (raceReceipt != null) {
                Log.i("SellLauncher", "receipt_race_empty_draft positions=0")
            }
            OpenSellReceiptCommand(positionAdds, setExtra).process(
                activity,
                IntegrationManagerCallback { future ->
                    try {
                        val result = future.result
                        if (result?.type == IntegrationManagerFuture.Result.Type.OK) {
                            // Чек уже открыт: состояние «оплата не подтверждена» должно пережить
                            // уход на экран Эвотор и возможный перезапуск процесса.
                            PendingPayment.set(activity)
                            try {
                                activity.startActivity(NavigationApi.createIntentForSellReceiptPayment())
                            } catch (e: Throwable) {
                                Log.e("SellLauncher", "receipt_open_failed ${e.javaClass.simpleName}")
                                deliver(
                                    Outcome(
                                        false,
                                        "Чек открыт, но экран оплаты не запустился. " +
                                            "Откройте чек в Эвоторе вручную.",
                                    ),
                                )
                                return@IntegrationManagerCallback
                            }
                            Log.i(
                                "SellLauncher",
                                "positions_sent count=${positionAdds.size} sum=${positionsTotal.toPlainString()} " +
                                    "toppings=$hasToppings",
                            )
                            if (setExtra != null) {
                                Log.i(
                                    "SellLauncher",
                                    "extras_written v=2 hasOp=$extrasHasOp free=$extrasFree cb=$extrasCb voucher=$extrasVoucher",
                                )
                                DeviceLog.info(
                                    "extras_written",
                                    JSONObject()
                                        .put("v", 2)
                                        .put("hasOp", extrasHasOp)
                                        .put("free", extrasFree)
                                        .put("cb", extrasCb)
                                        .put("voucher", extrasVoucher),
                                )
                            }
                            deliver(Outcome(true, "Чек открыт"))
                        } else {
                            CheckoutChoice.clear(activity)
                            ChoicePrintStore.clear(activity)
                            val msg = result?.error?.message ?: "Не удалось открыть чек"
                            Log.e("SellLauncher", "receipt_rejected $msg")
                            deliver(Outcome(false, msg))
                        }
                    } catch (e: Exception) {
                        CheckoutChoice.clear(activity)
                        ChoicePrintStore.clear(activity)
                        Log.e("SellLauncher", "integration", e)
                        Log.e("SellLauncher", "receipt_error ${e.javaClass.simpleName}")
                        deliver(Outcome(false, e.message ?: "Integration error"))
                    }
                },
            )
        } catch (e: Throwable) {
            CheckoutChoice.clear(activity)
            ChoicePrintStore.clear(activity)
            Log.e("SellLauncher", "openSellReceipt", e)
            Log.e("SellLauncher", "receipt_build_failed ${e.javaClass.simpleName}")
            deliver(Outcome(false, e.message ?: "OpenSellReceiptCommand failed"))
        }
    }
}
