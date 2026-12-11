package ru.sixthcup.evotor.data

/**
 * Сопоставление корзины с серверными комбо (`combos[]`): только расчёт, без Android и без UI.
 *
 * Правила v1 (контракт `sellAs = single_product`):
 * - в чек уходит одна позиция комбо, компоненты в чек не добавляются;
 * - одну и ту же строку корзины нельзя засчитать дважды в одном комбо;
 * - количество учитывается: строка с `qty = 3` может отдать 1 единицу и остаться с `qty = 2`.
 *
 * Legacy-комбо из меток Эвотор (`Combos.kt`) здесь не участвует.
 */
object ComboEngine {

    data class CartAtom(
        /** Стабильный ключ строки корзины ([CartLine.cartKey]). */
        val lineId: String,
        /** Backend `productId` из enrich; `null`, если товар не сопоставлен с сервером. */
        val productId: Int?,
        val evotorUuid: String,
        val qty: Int,
    )

    /**
     * Первое `autoApply`-комбо (в порядке каталога), которое корзина покрывает полностью.
     *
     * Выгода по цене компонентов не считается: в контракте `components[]` цен нет,
     * поэтому при нескольких подходящих комбо берём первый готовый — порядок каталога
     * и есть приоритет (см. ТЗ A2).
     */
    fun findAutoApply(cart: List<CartAtom>, offers: List<ComboOffer>): ComboOffer? =
        offers.asSequence()
            .filter { it.autoApply && it.isFiscalReady }
            .firstOrNull { linesConsumed(cart, it) != null }

    /**
     * Что забрать из корзины для **одной** сборки [offer]: `lineId → qty`.
     * `null` — компонентов не хватает (или комбо не готово фискально).
     */
    fun linesConsumed(cart: List<CartAtom>, offer: ComboOffer): Map<String, Int>? {
        if (!offer.isFiscalReady) return null
        val left = cart.associate { it.lineId to it.qty }.toMutableMap()
        val consumed = LinkedHashMap<String, Int>()
        for (component in offer.components) {
            var need = component.qty.coerceAtLeast(1)
            for (atom in cart) {
                if (need <= 0) break
                if (!matches(atom, component)) continue
                val available = left[atom.lineId] ?: 0
                if (available <= 0) continue
                val take = minOf(available, need)
                left[atom.lineId] = available - take
                consumed[atom.lineId] = (consumed[atom.lineId] ?: 0) + take
                need -= take
            }
            if (need > 0) return null
        }
        return consumed
    }

    /** Сначала Evotor UUID, затем backend `productId` — как в контракте каталога. */
    private fun matches(atom: CartAtom, component: ComboComponent): Boolean {
        val uuid = component.evotorUuid?.trim().orEmpty()
        if (uuid.isNotEmpty() && atom.evotorUuid.equals(uuid, ignoreCase = true)) return true
        return component.productId > 0 && atom.productId != null && atom.productId == component.productId
    }
}
