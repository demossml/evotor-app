package ru.sixthcup.evotor.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Блокируют только подтверждённые сервером схемы. Неизвестная конфигурация (нет ответа,
 * нет productId, 404) продажу не блокирует — касса продаёт по каталогу с плашкой причины.
 */
class ProductConfigGuardTest {

    private val ref = VolumeRef(evotorUuid = "VOL-1")

    private fun volumeOnlyConfig(productId: Int = 700) = ProductConfig(
        schemaVersion = 1,
        storeUuid = "S",
        productId = productId,
        volumes = listOf(
            VolumeOption(
                productId = productId,
                evotorUuid = null, // backend не связал объёмы с Эвотором (configErrors: links)
                name = "350 мл",
                label = "350 мл",
                sizeValue = 350,
                sizeUnit = "мл",
                priceRub = BigDecimal("250.00"),
                available = true,
            ),
        ),
    )

    @Test
    fun `configuration not received never blocks the sale`() {
        assertTrue(ProductConfigGuard.blockers(null, ref).isEmpty())
        assertTrue(ProductConfigGuard.blockers(null, VolumeRef(evotorUuid = null)).isEmpty())
        // F-02: для известного товара отсутствие серверной схемы блокирует продажу.
        assertTrue(ProductConfigGuard.blockers(null, ref, requireKnownConfig = true).isNotEmpty())
    }

    @Test
    fun `legacy product without configuration is allowed`() {
        assertTrue(ProductConfigGuard.blockers(null, ref).isEmpty())
    }

    @Test
    fun `required milk without scheme is still blocked when configuration exists`() {
        val cfg = ProductConfig(
            schemaVersion = 1,
            storeUuid = "S",
            productId = 501,
            milk = MilkConfig(required = true, byProductId = emptyMap()),
        )
        val blocked = ProductConfigGuard.blockers(cfg, ref)
        assertTrue(blocked.toString(), blocked.any { it.contains("Нет схемы молока") })
    }

    @Test
    fun `volumes only config applies by product id and does not block`() {
        val cfg = volumeOnlyConfig(productId = 700)
        // Объём по uuid не сопоставлен, но ответ запрошен именно для этого товара.
        assertTrue(ProductConfigGuard.appliesTo(cfg, setOf("VOL-1"), 700))
        assertTrue(ProductConfigGuard.blockers(cfg, ref).isEmpty())
    }

    @Test
    fun `volumes only config without product id is not applied`() {
        val cfg = volumeOnlyConfig(productId = 700)
        assertFalse(ProductConfigGuard.appliesTo(cfg, setOf("VOL-1"), null))
        assertFalse(ProductConfigGuard.appliesTo(cfg, setOf("VOL-1"), 0))
        assertFalse(ProductConfigGuard.appliesTo(cfg, setOf("VOL-1"), 999))
    }

    @Test
    fun `config with schemes and unmatched product id is not applied`() {
        val cfg = ProductConfig(
            schemaVersion = 1,
            storeUuid = "S",
            productId = 501,
            milk = MilkConfig(required = true, byProductId = emptyMap()),
        )
        assertFalse(ProductConfigGuard.appliesTo(cfg, setOf("VOL-1"), 999))
    }

    @Test
    fun `config with schemes applies when volume uuid matches`() {
        val cfg = ProductConfig(
            schemaVersion = 1,
            storeUuid = "S",
            productId = 501,
            volumes = listOf(
                VolumeOption(
                    productId = 501,
                    evotorUuid = "VOL-1",
                    name = "350 мл",
                    label = "350 мл",
                    sizeValue = 350,
                    sizeUnit = "мл",
                    priceRub = null,
                    available = true,
                ),
            ),
            milk = MilkConfig(required = true, byProductId = emptyMap()),
        )
        assertTrue(ProductConfigGuard.appliesTo(cfg, setOf("VOL-1"), null))
    }
}
