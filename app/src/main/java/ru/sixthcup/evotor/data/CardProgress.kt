package ru.sixthcup.evotor.data

/**
 * Что касса показывает гостю про прогресс и подарок — считается из ответа `resolve`.
 *
 * Ключевая разница: **QR-токен и телефонная идентификация** (в том числе по 4 цифрам) дают резерв,
 * поэтому сервер сообщает, сколько подарков реально можно списать; **ручной цифровой код карты**
 * резерва не создаёт, и backend обнуляет `freeAvailable`/`cashback` (антифрод). Модель разделяет
 * эти два факта: [giftAvailable] (что показать) и [redeemEnabled] (что можно списать чеком).
 */
data class CardProgress(
    /** Заполнено кружков в текущем цикле: 0…[goal]. */
    val cups: Int,
    val goal: Int,
    /** Подарок есть или уже заработан — можно сообщить гостю. */
    val giftAvailable: Boolean,
    /** Сервер дал достаточные данные, чтобы утверждать это (иначе — «уточните по QR»). */
    val giftKnown: Boolean,
    /** Списывать подарок в этом чеке можно по QR или телефону с живым резервом. */
    val redeemEnabled: Boolean,
    /** Кэшбэк в копейках. */
    val cashbackKopecks: Long,
    /** Сервер сообщил сумму (для ручного кода она скрыта). */
    val cashbackKnown: Boolean,
    /** `token` | `code` — по чему гость идентифицирован. */
    val kind: String,
) {
    val left: Int get() = (goal - cups).coerceAtLeast(0)

    companion object {
        fun of(info: CardInfo, nowSec: Long = System.currentTimeMillis() / 1000): CardProgress {
            val goal = info.cupsForFree.coerceAtLeast(1)
            val kind = CardSession.effectiveKind(info)
            // Телефонный resolve проводной контракт тоже отдаёт kind=code, но это не ручной код карты.
            val manual = kind == "code" && !CardSession.isPhoneCard(info)

            // paidTotal (если сервер его отдал) — единственный точный источник: paidCups у ручного
            // кода означает остаток цикла, а не «сколько набрано».
            val cups = info.paidTotal?.let { (it % goal).coerceIn(0, goal) }
                ?: info.paidCups.coerceIn(0, goal)
            val earned = info.paidTotal?.let { it / goal - (info.freeUsed ?: 0) }

            val giftAvailable = info.freeAvailable > 0 ||
                (earned != null && earned > 0) ||
                info.paidCups >= goal ||
                (info.paidTotal != null && info.paidTotal > 0 && cups == 0)
            val giftKnown = info.freeAvailable > 0 || earned != null || info.paidCups >= goal || !manual

            val reserveAlive = info.reservationExpiresAt == 0L ||
                info.reservationExpiresAt + ReservationPolicy.GRACE_SEC >= nowSec
            val redeemEnabled = !manual && info.canRedeem && info.reservationId != null &&
                info.freeAvailable > 0 && reserveAlive

            return CardProgress(
                cups = cups,
                goal = goal,
                giftAvailable = giftAvailable,
                giftKnown = giftKnown,
                redeemEnabled = redeemEnabled,
                cashbackKopecks = info.cashbackKopecks.coerceAtLeast(0L),
                cashbackKnown = info.cashbackKopecks > 0 || !manual,
                kind = kind,
            )
        }
    }
}
