package ru.sixthcup.evotor.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.sixthcup.evotor.data.CatalogProduct
import ru.sixthcup.evotor.data.Names
import java.math.BigDecimal

/**
 * `productId` для схемы обязан находиться тем же приоритетом, что и enrich витрины:
 * uuid → артикул `sc-<id>` → точное имя → имя. Иначе товар, сматченный по артикулу,
 * остаётся без configuration.
 */
class CatalogIdentityTest {

    private fun enrich(id: Int) = CatalogApi.Enrich(
        productId = id,
        imageUrl = null,
        recipe = null,
        countsAsCup = null,
        freeEligible = null,
        toppings = emptyList(),
        upsell = emptyList(),
    )

    private fun product(uuid: String, name: String, article: String? = null) = CatalogProduct(
        uuid = uuid,
        name = name,
        priceRub = BigDecimal("100"),
        allowToSell = true,
        recipe = null,
        description = null,
        article = article,
    )

    private fun payload() = CatalogApi.Payload(
        byUuid = mapOf("u-1" to enrich(1)),
        upsellDefault = emptyList(),
        byArticle = mapOf("sc-7" to enrich(7)),
        byNameExact = mapOf(Names.normalizeExact("Капучино 300 мл") to enrich(30)),
        byName = mapOf(Names.normalize("Капучино") to enrich(3)),
    )

    @Test
    fun `uuid has priority over article and name`() {
        assertEquals(1, CatalogApi.enrichFor(payload(), product("u-1", "Капучино", "sc-7"))?.productId)
    }

    @Test
    fun `article finds product when uuid differs`() {
        assertEquals(7, CatalogApi.enrichFor(payload(), product("other", "Капучино", "SC-7"))?.productId)
    }

    @Test
    fun `exact name with volume is used when no uuid or article`() {
        assertEquals(30, CatalogApi.enrichFor(payload(), product("other", "Капучино 300 мл"))?.productId)
    }

    @Test
    fun `normalized name is the last fallback`() {
        assertEquals(3, CatalogApi.enrichFor(payload(), product("other", "Капучино"))?.productId)
    }

    @Test
    fun `unknown product and empty payload give null`() {
        assertNull(CatalogApi.enrichFor(payload(), product("other", "Латте")))
        assertNull(CatalogApi.enrichFor(null, product("u-1", "Капучино")))
    }
}
