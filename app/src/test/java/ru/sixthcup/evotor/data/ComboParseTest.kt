package ru.sixthcup.evotor.data

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.sixthcup.evotor.net.CatalogApi
import java.io.File
import java.math.BigDecimal

/**
 * Контракт `combos[]` из `/api/devices/catalog`: разбор без падений, пропуск чужих режимов,
 * сохранение в офлайн-кэш. Live backend для тестов не нужен — только фикстура JSON.
 */
class ComboParseTest {

    private val combosJson = """
        [
          {"id":12,"name":"Капучино + круассан","priceRub":350,"imageUrl":null,"autoApply":true,
           "sellAs":"single_product","evotorUuid":"COMBO-12",
           "components":[
             {"productId":4,"qty":1,"name":"Капучино 250 мл","evotorUuid":"CAP-250"},
             {"productId":20,"qty":1,"name":"Круассан","evotorUuid":"CROISSANT"}]},
          {"id":13,"name":"Другой режим","priceRub":100,"autoApply":true,
           "sellAs":"bundle","evotorUuid":"BUNDLE-13","components":[]}
        ]
    """.trimIndent()

    private fun enrich() = CatalogApi.Enrich(
        productId = 4,
        name = "Капучино 250 мл",
        imageUrl = null,
        recipe = null,
        countsAsCup = false,
        freeEligible = false,
        toppings = emptyList(),
        upsell = emptyList(),
    )

    @Test
    fun `one combo is parsed with components and price`() {
        val list = ComboJson.parse(JSONArray(combosJson))
        assertEquals(1, list.size)
        val combo = list.single()
        assertEquals(12, combo.id)
        assertEquals("Капучино + круассан", combo.name)
        assertEquals(0, BigDecimal("350").compareTo(combo.priceRub))
        assertEquals("COMBO-12", combo.evotorUuid)
        assertTrue(combo.autoApply)
        assertEquals(listOf(4, 20), combo.components.map { it.productId })
        assertEquals(listOf("CAP-250", "CROISSANT"), combo.components.map { it.evotorUuid })
        assertTrue("uuid комбо и всех компонентов на месте", combo.isFiscalReady)
    }

    @Test
    fun `missing combos key is an empty list and does not fail the catalog`() {
        val payload = CatalogApi.parsePayload("""{"products":[]}""")
        assertTrue(payload.combos.isEmpty())
        assertTrue(ComboJson.parse(null).isEmpty())
    }

    @Test
    fun `combo with another sellAs is skipped`() {
        val list = ComboJson.parse(JSONArray(combosJson))
        assertTrue("bundle в v1 не поддерживается", list.none { it.id == 13 })
    }

    @Test
    fun `catalog payload carries combos from json`() {
        val payload = CatalogApi.parsePayload("""{"products":[],"combos":$combosJson}""")
        assertEquals(1, payload.combos.size)
        assertEquals("COMBO-12", payload.combos.single().evotorUuid)
    }

    @Test
    fun `combo without combo uuid is parsed but not fiscal ready`() {
        val json = """
            [{"id":1,"name":"Без uuid","priceRub":100,"autoApply":true,"sellAs":"single_product","evotorUuid":null,
              "components":[{"productId":4,"qty":1,"name":"Капучино","evotorUuid":"CAP"}]}]
        """.trimIndent()
        val combo = ComboJson.parse(JSONArray(json)).single()
        assertEquals(false, combo.isFiscalReady)
    }

    @Test
    fun `catalog cache keeps combos after save and load`() {
        val file = File.createTempFile("combo-cache", ".json")
        try {
            val offer = ComboJson.parse(JSONArray(combosJson)).single()
            val payload = CatalogApi.Payload(
                byUuid = mapOf("CAP-250" to enrich()),
                upsellDefault = emptyList(),
                combos = listOf(offer),
            )
            CatalogCache.saveTo(file, payload)
            val back = CatalogCache.loadFrom(file)!!
            assertEquals(1, back.combos.size)
            assertEquals("COMBO-12", back.combos.single().evotorUuid)
            assertEquals(2, back.combos.single().components.size)
        } finally {
            file.delete()
        }
    }
}
