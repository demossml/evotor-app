package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** Auto-apply серверных комбо: только расчёт по корзине, без UI и без сети. */
class ComboEngineTest {

    private fun component(pid: Int, qty: Int, uuid: String) =
        ComboComponent(productId = pid, qty = qty, name = "c$pid", evotorUuid = uuid)

    private fun offer(
        id: Int = 1,
        autoApply: Boolean = true,
        comboUuid: String = "COMBO",
        components: List<ComboComponent> = listOf(component(4, 1, "A"), component(20, 1, "B")),
    ) = ComboOffer(
        id = id,
        name = "Комбо $id",
        priceRub = BigDecimal("350"),
        imageUrl = null,
        autoApply = autoApply,
        sellAs = ComboOffer.SELL_AS_SINGLE,
        evotorUuid = comboUuid,
        components = components,
    )

    private fun atom(uuid: String, qty: Int = 1, pid: Int? = null) =
        ComboEngine.CartAtom(lineId = uuid, productId = pid, evotorUuid = uuid, qty = qty)

    @Test
    fun `both components in cart - auto apply finds the combo`() {
        val cart = listOf(atom("A"), atom("B"))
        val found = ComboEngine.findAutoApply(cart, listOf(offer()))
        assertNotNull(found)
        val consumed = ComboEngine.linesConsumed(cart, found!!)!!
        assertEquals(setOf("A", "B"), consumed.keys)
    }

    @Test
    fun `only one component is not enough`() {
        val cart = listOf(atom("A"))
        assertNull(ComboEngine.findAutoApply(cart, listOf(offer())))
        assertNull(ComboEngine.linesConsumed(cart, offer()))
    }

    @Test
    fun `component qty two needs two units`() {
        val two = offer(components = listOf(component(4, 2, "A")))
        val cart = listOf(atom("A", qty = 2))
        val consumed = ComboEngine.linesConsumed(cart, two)!!
        assertEquals(mapOf("A" to 2), consumed)
    }

    @Test
    fun `partial line is consumed by qty and keeps the remainder`() {
        val cart = listOf(atom("A", qty = 3), atom("B", qty = 1))
        val consumed = ComboEngine.linesConsumed(cart, offer())!!
        assertEquals(mapOf("A" to 1, "B" to 1), consumed)
    }

    @Test
    fun `not fiscally ready offer is ignored`() {
        val noUuid = offer(comboUuid = "")
        assertNull(ComboEngine.findAutoApply(listOf(atom("A"), atom("B")), listOf(noUuid)))
        val brokenComponent = offer(components = listOf(component(4, 1, "A"), component(20, 1, "")))
        assertNull(ComboEngine.findAutoApply(listOf(atom("A"), atom("B")), listOf(brokenComponent)))
    }

    @Test
    fun `autoApply false is never selected`() {
        assertNull(ComboEngine.findAutoApply(listOf(atom("A"), atom("B")), listOf(offer(autoApply = false))))
    }

    @Test
    fun `component matches by product id when evotor uuid differs`() {
        val cart = listOf(atom("TERMINAL-A", pid = 4), atom("TERMINAL-B", pid = 20))
        assertEquals(setOf("TERMINAL-A", "TERMINAL-B"), ComboEngine.linesConsumed(cart, offer())!!.keys)
    }

    @Test
    fun `first ready auto apply offer in catalog order wins`() {
        val cart = listOf(atom("A"), atom("B"))
        val second = offer(id = 2)
        assertEquals(1, ComboEngine.findAutoApply(cart, listOf(offer(id = 1), second))!!.id)
    }
}
