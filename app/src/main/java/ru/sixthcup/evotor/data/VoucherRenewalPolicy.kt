package ru.sixthcup.evotor.data

/**
 * Что делать с выбранным сертификатом, если продлить резерв не удалось.
 *
 * Сетевая/серверная ошибка не должна молча стирать выбор кассира — чек просто
 * не отправляется, и кассир может повторить попытку. Сброс допустим только
 * когда сервер явно ответил, что этого ваучера у клиента больше нет.
 */
object VoucherRenewalPolicy {
    enum class Decision { KEEP, DROP }

    fun decide(ok: Boolean, offeredAfter: Boolean): Decision = when {
        !ok -> Decision.KEEP
        offeredAfter -> Decision.KEEP
        else -> Decision.DROP
    }
}
