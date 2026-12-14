package ru.sixthcup.evotor.integration

import android.util.Log
import org.json.JSONObject
import ru.evotor.framework.core.IntegrationService
import ru.evotor.framework.core.action.event.receipt.changes.receipt.print_extra.SetPrintExtra
import ru.evotor.framework.core.action.event.receipt.print_extra.PrintExtraRequiredEvent
import ru.evotor.framework.core.action.event.receipt.print_extra.PrintExtraRequiredEventProcessor
import ru.evotor.framework.core.action.event.receipt.print_extra.PrintExtraRequiredEventResult
import ru.evotor.framework.core.action.processor.ActionProcessor
import ru.evotor.devices.commons.printer.printable.IPrintable
import ru.evotor.devices.commons.printer.printable.PrintableText
import ru.evotor.framework.receipt.PrintGroup
import ru.evotor.framework.receipt.Receipt
import ru.evotor.framework.receipt.ReceiptApi
import ru.evotor.framework.receipt.print_extras.PrintExtraPlacePrintGroupTop
import ru.sixthcup.evotor.data.ChoicePrintStore
import ru.sixthcup.evotor.data.PreorderPullSession
import ru.sixthcup.evotor.data.QueueNumber
import ru.sixthcup.evotor.data.QueueNumberStore
import ru.sixthcup.evotor.data.ReceiptPrintText
import ru.sixthcup.evotor.data.SaleConfirmStore
import ru.sixthcup.evotor.data.SalePrintStore

/**
 * Печать публичного номера заказа на чеке продажи: «ЗАКАЗ № 47».
 *
 * Официальный механизм Эвотора: `evo.v2.receipt.sell.printExtra.REQUIRED` +
 * `ru.evotor.permission.receipt.printExtra.SET`. Номер приходит с backend
 * (`QueueNumberApi`) и лежит в [QueueNumberStore] под текущую продажу.
 *
 * Ошибка печати/отсутствие номера **не отменяют фискализацию**: сервис молча ничего
 * не добавляет, ошибка уходит в лог.
 */
class ReceiptPrintExtraService : IntegrationService() {

    private companion object {
        const val TAG = "QueuePrintExtra"
    }

    override fun createProcessors(): Map<String, ActionProcessor> = mapOf(
        PrintExtraRequiredEvent.NAME_SELL_RECEIPT to object : PrintExtraRequiredEventProcessor() {
            override fun call(
                action: String,
                event: PrintExtraRequiredEvent,
                callback: ActionProcessor.Callback,
            ) {
                // Снимок собираем до callback; очистка и markPrinted — только после того,
                // как Evotor принял результат. Иначе ошибка/повтор PrintExtra теряла номер,
                // лояльность и выбор, а mark-paid мог сработать без напечатанного чека.
                val built = try {
                    buildResult()
                } catch (t: Throwable) {
                    Log.e(TAG, "print_extra_build_failed", t)
                    Built(PrintExtraRequiredEventResult(emptyList()), null)
                }
                var delivered = false
                try {
                    callback.onResult(built.result)
                    delivered = true
                } catch (t: Throwable) {
                    Log.e(TAG, "print_extra_callback_failed", t)
                }
                if (!delivered) return
                try {
                    SaleConfirmStore.markPrinted(
                        this@ReceiptPrintExtraService,
                        PreorderPullSession.orderId(),
                    )
                } catch (t: Throwable) {
                    Log.w(TAG, "sale_confirm_failed", t)
                }
                try {
                    built.cleanup?.invoke()
                } catch (t: Throwable) {
                    Log.w(TAG, "print_extra_cleanup_failed", t)
                }
            }
        },
    )

    private data class Built(
        val result: PrintExtraRequiredEventResult,
        val cleanup: (() -> Unit)?,
    )

    private fun buildResult(): Built {
        val number = QueueNumberStore.peek(this)
        val loyalty = SalePrintStore.peek(this)
        val choice = ChoicePrintStore.peek(this)
        val lines = ReceiptPrintText.lines(number, loyalty, choice)
        if (lines.isEmpty()) {
            Log.i(TAG, "print_extra_skip nothing_to_print")
            return Built(PrintExtraRequiredEventResult(emptyList()), null)
        }
        Log.i(
            TAG,
            "print_extra order=${number?.orderId?.take(8) ?: "-"} number=${number?.publicNumber ?: "-"} " +
                "loyaltyCard=${loyalty?.cardFound ?: false} reward=${loyalty?.rewardApplied ?: false} " +
                "choiceLines=${choice.size} lines=${lines.size}",
        )
        val place = PrintExtraPlacePrintGroupTop(printGroupId())
        val printables = lines.map { PrintableText(it) as IPrintable }.toTypedArray()
        val result = PrintExtraRequiredEventResult(listOf(SetPrintExtra(place, printables)))
        val cleanup: () -> Unit = {
            QueueNumberStore.clear(this)
            SalePrintStore.clear(this)
            ChoicePrintStore.clear(this)
        }
        return Built(result, cleanup)
    }

    /**
     * Группа печати берётся у текущего чека: у каждой кассы свой идентификатор.
     * Если чек недоступен — используем группу по умолчанию; при ошибке POS extra не напечатает,
     * но чек останется корректным.
     */
    private fun printGroupId(): String {
        val fromReceipt = try {
            ReceiptApi.getReceipt(this, Receipt.Type.SELL)
                ?.printDocuments?.firstOrNull()?.printGroup?.identifier
        } catch (t: Throwable) {
            Log.w(TAG, "print_group_receipt_unavailable: ${t.javaClass.simpleName}")
            null
        }
        return fromReceipt?.takeIf { it.isNotBlank() } ?: PrintGroup.DEFAULT.identifier
    }
}
