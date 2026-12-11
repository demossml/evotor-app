package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.sixthcup.evotor.net.ProductConfigApi

/** Кэш конфигурации переживает запись/чтение без потери схем (нужен для офлайна). */
class ProductConfigCacheTest {

    private val store = "STORE-UUID"

    private fun config(): ProductConfig = ProductConfig(
        schemaVersion = 1,
        storeUuid = store,
        productId = 501,
        volumes = listOf(
            VolumeOption(501, "VOL-250", "Капучино 250 мл", "250 мл", 250, "ml", java.math.BigDecimal("250"), true),
            VolumeOption(502, "VOL-350", "Капучино 350 мл", "350 мл", 350, "ml", java.math.BigDecimal("300"), true),
        ),
        milk = MilkConfig(
            required = true,
            byProductId = mapOf(
                501 to MilkScheme(
                    schemeId = 7,
                    options = listOf(
                        MilkOption(1, null, "Обычное молоко", null, isFree = true, isDefault = true, sendToReceipt = false, available = true),
                        MilkOption(2, 900, "Кокосовое", "COCONUT", isFree = false, isDefault = false, sendToReceipt = true, available = true),
                    ),
                ),
            ),
        ),
        additions = AdditionsConfig(
            required = false,
            byProductId = mapOf(
                501 to AdditionScheme(
                    schemeId = 12,
                    options = listOf(
                        AdditionOption(21, 901, "Ванильный сироп", "syrup", "VANILLA", java.math.BigDecimal("50"), false, 1, false, false, true, true),
                    ),
                ),
            ),
        ),
    )

    @Test
    fun `cache roundtrip keeps volumes, milk and additions`() {
        val json = ProductConfigCache.toJson(config())
        val back = ProductConfigApi.parse(json.getJSONObject("config").toString(), 501, store).config
        assertNotNull(back)
        assertEquals(2, back!!.volumes.size)
        assertEquals(2, back.milkFor(501)!!.options.size)
        assertTrue(back.milk!!.required)
        assertEquals(1, back.additionsFor(501)!!.options.size)
        assertEquals(true, back.milkFor(501)!!.options.first().isFree)
    }

    @Test
    fun `cache json declares schema version and store`() {
        val cfg = ProductConfigCache.toJson(config()).getJSONObject("config")
        assertEquals(1, cfg.optInt("schemaVersion"))
        assertEquals(store, cfg.getString("storeUuid"))
    }

    @Test
    fun `stale cache record is not fresh but still usable within hard limit`() {
        val now = 1_800_000_000_000L
        assertTrue(ProductConfigCache.isFresh(now, now))
        assertTrue(ProductConfigCache.isFresh(now - ProductConfigCache.MAX_AGE_MS, now))
        assertTrue(
            "на 1 мс старше soft TTL — не fresh",
            !ProductConfigCache.isFresh(now - ProductConfigCache.MAX_AGE_MS - 1, now),
        )
        assertTrue(
            "stale ещё usable для UI",
            ProductConfigCache.isUsable(now - ProductConfigCache.MAX_AGE_MS - 1, now),
        )
        assertEquals(ProductConfigCache.Age.STALE, ProductConfigCache.ageOf(now - ProductConfigCache.MAX_AGE_MS - 1, now))
        assertEquals(ProductConfigCache.Age.FRESH, ProductConfigCache.ageOf(now, now))
        assertTrue(
            "старше hard TTL — не usable",
            !ProductConfigCache.isUsable(now - ProductConfigCache.HARD_MAX_AGE_MS - 1, now),
        )
        assertEquals(ProductConfigCache.Age.MISS, ProductConfigCache.ageOf(now - ProductConfigCache.HARD_MAX_AGE_MS - 1, now))
        assertTrue("нет времени записи — не годна", !ProductConfigCache.isFresh(0L, now))
        // Граница жёсткого потолка включительно — запись ещё используется.
        assertTrue(ProductConfigCache.isUsable(now - ProductConfigCache.HARD_MAX_AGE_MS, now))
        assertEquals(ProductConfigCache.Age.STALE, ProductConfigCache.ageOf(now - ProductConfigCache.HARD_MAX_AGE_MS, now))
        assertEquals(ProductConfigCache.Age.MISS, ProductConfigCache.ageOf(0L, now))
    }

    @Test
    fun `manual catalog refresh makes even a fresh config stale`() {
        val now = 1_800_000_000_000L
        val savedAt = now - 60_000L // минуту назад — по мягкому TTL ещё FRESH
        assertEquals(ProductConfigCache.Age.FRESH, ProductConfigCache.ageOf(savedAt, now))
        assertEquals(
            "после «Обновить» схема перечитывается с сервера",
            ProductConfigCache.Age.STALE,
            ProductConfigCache.ageOf(savedAt, now, freshSince = now),
        )
        // Запись, сохранённая уже после «Обновить», снова свежая.
        assertEquals(
            ProductConfigCache.Age.FRESH,
            ProductConfigCache.ageOf(now, now, freshSince = now - 1_000L),
        )
    }

    // АУДИТ Q4: схема берётся строго для своего объёма, без подстановки чужой
    @Test
    fun `audit Q4 - milk scheme of another volume is not used`() {
        val cfg = config()
        // У 501 есть схема; volume uuid 350 в конфигурации есть, но схемы для 502 нет.
        assertEquals(2, cfg.milkForVolume("VOL-250")!!.options.size)
        assertNull("у 350 мл своей схемы нет — подставлять схему 250 нельзя", cfg.milkForVolume("VOL-350"))
        assertNull("неизвестный объём не получает чужую схему", cfg.milkForVolume("VOL-UNKNOWN"))
    }
}
