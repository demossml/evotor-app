package ru.sixthcup.evotor.data

/**
 * Гейт фонового обновления карты на экране «Карта гостя»:
 * запрос уходит только при входе на экран, а не на каждую перерисовку.
 */
object CardScreenRefreshGate {
    fun onEnter(current: Boolean): Boolean = !current
    fun onLeave(): Boolean = false
}
