package ru.sixthcup.evotor.data

import java.math.BigDecimal

/**
 * Компонент серверного комбо (`combos[].components[]` в `/api/devices/catalog`).
 * В чек компонент отдельной строкой **не** идёт: продаётся одна позиция — сам товар комбо.
 */
data class ComboComponent(
    val productId: Int,
    val qty: Int,
    val name: String,
    val evotorUuid: String?,
)

/**
 * Комбо с сервера в режиме `sellAs = single_product`: одна позиция в чеке с [evotorUuid] комбо.
 *
 * Это **не** legacy-комбо из меток номенклатуры (`Combos.kt`, две строки + скидка):
 * тот механизм здесь не используется, пока backend не отдаст `combos[]`.
 * Поля — ровно контракт backend; ничего не выводим из названий товаров.
 */
data class ComboOffer(
    val id: Int,
    val name: String,
    val priceRub: BigDecimal,
    val imageUrl: String?,
    val autoApply: Boolean,
    val sellAs: String,
    val evotorUuid: String?,
    val components: List<ComboComponent>,
) {
    /** Можно ли провести комбо фискально: один uuid комбо и все компоненты выгружены на точку. */
    val isFiscalReady: Boolean
        get() = sellAs == SELL_AS_SINGLE &&
            !evotorUuid.isNullOrBlank() &&
            components.isNotEmpty() &&
            components.all { !it.evotorUuid.isNullOrBlank() && it.qty >= 1 }

    companion object {
        const val SELL_AS_SINGLE = "single_product"
    }
}
