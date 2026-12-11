package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

/**
 * Строка серверного комбо в корзине: одна позиция с uuid комбо, компоненты не раскладываются.
 * Legacy-группы (`comboGroupId`/`comboId`) не используются.
 */
class ComboCartTest {

    @Before
    fun clean() {
        Cart.clear()
    }

    private fun offer(
        comboUuid: String? = "COMBO",
        components: List<ComboComponent> = listOf(
            ComboComponent(4, 1, "Капучино", "A"),
            ComboComponent(20, 1, "Круассан", "B"),
        ),
    ) = ComboOffer(
        id = 1,
        name = "Капучино + круассан",
        priceRub = BigDecimal("350"),
        imageUrl = null,
        autoApply = true,
        sellAs = ComboOffer.SELL_AS_SINGLE,
        evotorUuid = comboUuid,
        components = components,
    )

    private fun line(uuid: String, key: String, price: String, qty: String = "1") =
        CartLine(
            productUuid = uuid,
            name = "Товар $uuid",
            priceRub = BigDecimal(price),
            quantity = BigDecimal(qty),
            cartKey = key,
        )

    @Test
    fun `addCombo puts one line with the combo uuid`() {
        assertTrue(Cart.addCombo(offer()))
        val lines = Cart.all()
        assertEquals(1, lines.size)
        assertEquals("COMBO", lines[0].productUuid)
        assertEquals(1, lines[0].comboOfferId)
        assertEquals(0, BigDecimal("350").compareTo(lines[0].priceRub))
    }

    @Test
    fun `addCombo refuses a combo that is not fiscally ready`() {
        assertFalse(Cart.addCombo(offer(comboUuid = null)))
        assertTrue(Cart.isEmpty())
    }

    @Test
    fun `replaceWithCombo removes two component lines and adds one combo`() {
        Cart.add(line("A", "a", "200"))
        Cart.add(line("B", "b", "150"))
        assertTrue(Cart.replaceWithCombo(mapOf("a" to 1, "b" to 1), offer()))
        val lines = Cart.all()
        assertEquals(1, lines.size)
        assertEquals("COMBO", lines[0].productUuid)
        assertEquals(1, lines[0].comboOfferId)
        assertEquals(1, Cart.count())
    }

    @Test
    fun `replaceWithCombo keeps the remainder of a partially used line`() {
        Cart.add(line("A", "a", "200", qty = "3"))
        val oneComponent = offer(components = listOf(ComboComponent(4, 1, "Капучино", "A")))
        assertTrue(Cart.replaceWithCombo(mapOf("a" to 1), oneComponent))
        val a = Cart.all().first { it.productUuid == "A" }
        assertEquals(0, BigDecimal("2").compareTo(a.quantity))
        assertEquals(2, Cart.all().size)
    }

    @Test
    fun `replaceWithCombo does nothing when a line is missing`() {
        Cart.add(line("A", "a", "200"))
        assertFalse(Cart.replaceWithCombo(mapOf("a" to 1, "b" to 1), offer()))
        assertEquals("корзина не изменилась", 1, Cart.all().size)
        assertEquals("A", Cart.all()[0].productUuid)
    }

    @Test
    fun `combo line and additions are not atoms for auto apply`() {
        Cart.addCombo(offer())
        Cart.add(line("A", "a", "200"))
        Cart.add(line("B", "b", "150"))
        Cart.add(
            CartLine(
                productUuid = "MILK", name = "Молоко", priceRub = BigDecimal("60"),
                cartKey = "milk-line", optionId = 7,
            ),
        )
        val atoms = Cart.toAtoms()
        assertEquals(setOf("a", "b"), atoms.map { it.lineId }.toSet())
    }

    @Test
    fun `combo line survives save and restore encoding`() {
        Cart.addCombo(offer())
        val json = Cart.encode(Cart.all())
        val back = Cart.decode(json.getJSONObject(0))!!
        assertEquals(1, back.comboOfferId)
        assertEquals("COMBO", back.productUuid)
    }

    @Test
    fun `legacy cart json without combo field still decodes`() {
        val legacy = org.json.JSONObject()
            .put("u", "A").put("k", "a").put("n", "Товар").put("p", "200").put("q", "1")
            .put("f", false)
        val back = Cart.decode(legacy)!!
        assertEquals(null, back.comboOfferId)
        assertEquals("A", back.productUuid)
    }
}
