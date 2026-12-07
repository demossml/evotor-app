package ru.sixthcup.evotor.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.sixthcup.evotor.data.CatalogProduct
import ru.sixthcup.evotor.data.DrinkConfig
import ru.sixthcup.evotor.data.ProductConfigGuard
import ru.sixthcup.evotor.data.ToppingRules
import ru.sixthcup.evotor.net.ProductConfigApi
import java.math.BigDecimal

/**
 * Прод-кейс: `GET /products/5/configuration` отдаёт 3 объёма, молоко (2 опции) и добавки (17),
 * `configErrors: []`, но в листе на терминале были видны только объёмы.
 *
 * Причина: лист собирал опции только по каталогу (`#mods`, `toppings[]`, `#opt=`), а
 * `optionsFor()` при полной серверной конфигурации даже не вызывался. Проверяется весь путь
 * «JSON → parse → ConfigOptsMapper → опции листа» для выбранного объёма.
 */
class ConfigSheetRenderTest {

    private val store = "20261017-AD69-40F0-80D2-3C027B1A4BF8"

    private fun prodJson(): String {
        val additions = (1..17).joinToString(",") { i ->
            val group = when {
                i <= 8 -> "syrup"
                i <= 11 -> "sugar"
                else -> "extra"
            }
            """{"id":$i,"productId":${900 + i},"name":"Добавка $i","groupKey":"$group",
               "evotorUuid":"ADD-$i","priceRub":${30 + i},"required":false,"maxCount":1,
               "isDefault":false,"zeroOption":false,"available":true,"sendToReceipt":true}"""
        }
        return """
        {"ok":true,"schemaVersion":1,"storeUuid":"$store","productId":5,"generatedAt":1793457343,
         "volumes":[
           {"productId":3,"evotorUuid":"VOL-250","name":"Капучино 250 мл","label":"250 мл","sizeValue":250,"sizeUnit":"ml","priceRub":250,"available":true,"notReadyReason":null},
           {"productId":4,"evotorUuid":"VOL-350","name":"Капучино 350 мл","label":"350 мл","sizeValue":350,"sizeUnit":"ml","priceRub":300,"available":true,"notReadyReason":null},
           {"productId":5,"evotorUuid":"VOL-400","name":"Капучино 400 мл","label":"400 мл","sizeValue":400,"sizeUnit":"ml","priceRub":340,"available":true,"notReadyReason":null}],
         "milk":{"required":true,"byProductId":{
           "3":{"schemeId":1,"options":[
             {"id":1,"label":"Обычное молоко","evotorUuid":null,"isFree":true,"isDefault":true,"sendToReceipt":false,"available":true},
             {"id":2,"productId":2,"label":"Овсяное молоко","evotorUuid":"MILK-OAT","isFree":false,"isDefault":false,"sendToReceipt":true,"available":true}]},
           "4":{"schemeId":1,"options":[
             {"id":1,"label":"Обычное молоко","evotorUuid":null,"isFree":true,"isDefault":true,"sendToReceipt":false,"available":true},
             {"id":2,"productId":2,"label":"Овсяное молоко","evotorUuid":"MILK-OAT","isFree":false,"isDefault":false,"sendToReceipt":true,"available":true}]},
           "5":{"schemeId":1,"options":[
             {"id":1,"label":"Обычное молоко","evotorUuid":null,"isFree":true,"isDefault":true,"sendToReceipt":false,"available":true},
             {"id":2,"productId":2,"label":"Овсяное молоко","evotorUuid":"MILK-OAT","isFree":false,"isDefault":false,"sendToReceipt":true,"available":true}]}}},
         "additions":{"required":false,"byProductId":{
           "3":{"schemeId":1,"options":[$additions]},
           "4":{"schemeId":1,"options":[$additions]},
           "5":{"schemeId":1,"options":[$additions]}}},
         "configErrors":[]}
        """.trimIndent()
    }

    /** Цены берём «из номенклатуры терминала»: всё, что перечислено в конфигурации, есть в кассе. */
    private val priceOf: (String) -> BigDecimal? = { uuid ->
        when {
            uuid.startsWith("VOL-") -> BigDecimal(uuid.removePrefix("VOL-"))
            uuid == "MILK-OAT" -> BigDecimal("70")
            uuid.startsWith("ADD-") -> BigDecimal("40")
            else -> null
        }
    }

    @Test
    fun `prod configuration renders milk and additions for the selected volume`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config
        assertNotNull("конфигурация с прода должна приниматься", cfg)
        assertEquals(3, cfg!!.volumes.size)
        assertTrue(cfg.configErrors.isEmpty())

        val opts = ConfigOptsMapper.all(cfg, "VOL-400", priceOf)
        assertNotNull("опции должны собираться для объёма 400 мл (productId 5)", opts)
        assertTrue("молоко должно быть в листе", opts!!.milk.size >= 1)
        assertEquals(2, opts.milk.size)
        val additions = opts.syrup.size + opts.sugar.size + opts.extra.size
        assertEquals("все 17 добавок: 8 сироп + 3 сахар + 6 прочее", 17, additions)
    }

    @Test
    fun `every volume gets its own scheme`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config!!
        for (uuid in listOf("VOL-250", "VOL-350", "VOL-400")) {
            val opts = assertNotNull(ConfigOptsMapper.all(cfg, uuid, priceOf)).let { ConfigOptsMapper.all(cfg, uuid, priceOf)!! }
            assertEquals("молоко для $uuid", 2, opts.milk.size)
            assertEquals("добавки для $uuid", 17, opts.syrup.size + opts.sugar.size + opts.extra.size)
        }
    }

    // Регресс: условие «нужны ли опции» игнорировало конфигурацию, и лист оставался с объёмами.
    @Test
    fun `sheet asks for options when only the server config has them`() {
        assertTrue(
            "конфигурация без меток каталога всё равно даёт опции",
            SheetOptionsPolicy.needed(
                configPresent = true,
                supportsMods = false,
                hasToppings = false,
                hasEvotorOptions = false,
            ),
        )
        assertTrue(SheetOptionsPolicy.needed(true, false, false, false))
        assertTrue(SheetOptionsPolicy.needed(false, true, false, false))
        assertTrue(SheetOptionsPolicy.needed(false, false, true, false))
        assertTrue(SheetOptionsPolicy.needed(false, false, false, true))
        assertFalse("совсем нечего показывать", SheetOptionsPolicy.needed(false, false, false, false))
    }

    // UUID — GUID: регистр не должен решать, найдётся ли схема объёма.
    @Test
    fun `volume uuid match ignores case`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config!!
        val lower = ConfigOptsMapper.all(cfg, "vol-400", priceOf)
        assertNotNull(lower)
        assertEquals(2, lower!!.milk.size)
    }

    // Обычное молоко не идёт в чек, платное — идёт; обязательное молоко блокирует «В чек».
    @Test
    fun `required milk blocks the receipt until chosen and zero option stays out`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config!!
        val opts = ConfigOptsMapper.all(cfg, "VOL-400", priceOf)!!

        val blocked = ToppingRules.blockers(ConfigOptsMapper.ruleGroups(opts), emptySet())
        assertTrue("молоко обязательно", blocked.any { it.contains("Молоко") })

        val regular = opts.milk.first { it.label.startsWith("Обычное") }
        assertTrue("обычное молоко — zero-option", regular.zeroOption)
        assertEquals(BigDecimal.ZERO, regular.price)
        assertTrue(ToppingRules.blockers(ConfigOptsMapper.ruleGroups(opts), setOf(regular.key)).isEmpty())

        val oat = opts.milk.first { it.label.startsWith("Овсяное") }
        assertEquals(BigDecimal("70"), oat.price)
        assertEquals("MILK-OAT", oat.evotorUuid)
    }

    // ГЛАВНЫЙ КЕЙС: uuid в ответе не совпадает с uuid товара на терминале.
    // Раньше объём не находился и лист оставался с одними объёмами — теперь сопоставление
    // идёт по productId и размеру.
    @Test
    fun `volume is matched by backend product id when uuids differ`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config!!
        // Терминал отдаёт свой uuid, сервер — свой; у товара 350 мл backend id = 4.
        val ref = ru.sixthcup.evotor.data.VolumeRef(
            evotorUuid = "TERMINAL-UUID-350", backendProductId = 4, sizeMl = null, name = "Капучино",
        )
        assertEquals(4, ProductConfigGuard.volumeProductId(cfg, ref))
        val opts = ConfigOptsMapper.all(cfg, ref, priceOf)!!
        assertEquals(2, opts.milk.size)
        assertEquals(17, opts.syrup.size + opts.sugar.size + opts.extra.size)
    }

    @Test
    fun `volume is matched by size when uuid and product id are unknown`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config!!
        val ref = ru.sixthcup.evotor.data.VolumeRef(
            evotorUuid = "ZZZ", backendProductId = null, sizeMl = 400, name = "Капучино 400 мл",
        )
        assertEquals(5, ProductConfigGuard.volumeProductId(cfg, ref))
        assertEquals(2, ConfigOptsMapper.all(cfg, ref, priceOf)!!.milk.size)
    }

    @Test
    fun `unmatched volume is reported with both uuids on screen`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config!!
        val ref = ru.sixthcup.evotor.data.VolumeRef(evotorUuid = "OTHER", backendProductId = 999, sizeMl = null, name = "Другой")
        assertNull(ProductConfigGuard.volumeProductId(cfg, ref))
        val text = ru.sixthcup.evotor.data.ConfigDiagnostics.hint(
            ru.sixthcup.evotor.data.ConfigDiagnostics.Fetch(5, store, true, 200, false, null, false),
            ru.sixthcup.evotor.data.ConfigDiagnostics.View(
                milkOptions = 0, additionOptions = 0, catalogToppings = 0,
                volumeMatched = false, hasSchemes = true, configErrors = emptyList(),
                terminalUuid = "OTHER",
                volumeProductId = null,
                volumeUuids = cfg.volumes.map { "${it.productId}:${it.evotorUuid ?: "-"}" },
            ),
        )
        assertNotNull(text)
        assertTrue(text!!, text.contains("OTHER"))
        assertTrue(text, text.contains("5:VOL-400"))
    }

    @Test
    fun `config with links error blocks the sale with its own text`() {
        val json = prodJson().replace("\"configErrors\":[]", "\"configErrors\":[\"links\"]")
        val cfg = ProductConfigApi.parse(json, 5, store).config!!
        assertNull(ConfigOptsMapper.all(cfg.copy(volumes = cfg.volumes.map { it.copy(evotorUuid = null) }), "VOL-400", priceOf))
        val blocked = ProductConfigGuard.blockers(cfg.copy(volumes = cfg.volumes.map { it.copy(evotorUuid = null) }), "VOL-400")
        assertTrue(blocked.toString(), blocked.first().contains("не привязаны"))
    }

    // ---- Молоко V1: фикстуры владельца. Форма /configuration на проде — required + byProductId. ----

    private fun milkJson(productId: Int, volumePid: Int, volumeUuid: String, milk: String, additions: String = "{}") = """
        {"ok":true,"schemaVersion":1,"storeUuid":"$store","productId":$productId,
         "volumes":[{"productId":$volumePid,"evotorUuid":"$volumeUuid","name":"Напиток","label":"200 мл","available":true}],
         "milk":$milk,"additions":$additions}
    """.trimIndent()

    private fun drink(uuid: String, name: String, price: String) = CatalogProduct(
        uuid = uuid, name = name, priceRub = BigDecimal(price), allowToSell = true,
        recipe = null, description = null, article = null,
    )

    /** Фикстура A: капучино — бесплатное «Обычное» + платная альтернатива. */
    private val cappuccinoMilk = """
        {"required":true,"byProductId":{"4":{"schemeId":1,"options":[
          {"id":7,"label":"Обычное молоко","isDefault":true,"isFree":true,"sendToReceipt":false,"available":true},
          {"id":8,"productId":63,"label":"Кокосовое молоко","evotorUuid":"MILK-COCONUT","isDefault":false,"isFree":false,"sendToReceipt":true,"available":true}
        ]}}}
    """.trimIndent()

    @Test
    fun `fixture A - cappuccino keeps the milk section and free milk stays out of the receipt`() {
        val cfg = ProductConfigApi.parse(milkJson(4, 4, "VOL-200", cappuccinoMilk), 4, store).config!!
        val price: (String) -> BigDecimal? = { if (it == "MILK-COCONUT") BigDecimal("60") else null }
        val opts = ConfigOptsMapper.all(cfg, "VOL-200", price)!!

        assertEquals(2, opts.milk.size)
        assertEquals(
            "секция молока не скрывается при наличии бесплатного «Обычного»",
            listOf(SheetSections.MILK),
            SheetSections.forOpts(1, opts.milk, opts.syrup, opts.sugar, opts.extra),
        )

        val regular = opts.milk.first { it.label.startsWith("Обычное") }
        val paid = opts.milk.first { it.label.startsWith("Кокосовое") }
        assertEquals(regular.key, ToppingRules.defaultOf(opts.milk.map { it.rule() })?.key)
        assertTrue(regular.zeroOption)
        assertTrue("платная альтернатива доступна, если есть в номенклатуре", paid.sellable)
        assertEquals(BigDecimal("60"), paid.price)

        val freeLines = DrinkConfig.receiptLines(drink("VOL-200", "Капучино 200 мл", "180"), listOf(regular.toTopping("milk")))
        assertEquals("бесплатное молоко не создаёт позицию", 1, freeLines.size)

        val paidLines = DrinkConfig.receiptLines(drink("VOL-200", "Капучино 200 мл", "180"), listOf(paid.toTopping("milk")))
        assertEquals(listOf("VOL-200", "MILK-COCONUT"), paidLines.map { it.uuid })
        assertEquals(BigDecimal("60"), paidLines[1].priceRub)
        assertEquals(DrinkConfig.Role.MILK, paidLines[1].role)
    }

    /** Фикстура B: американо — молоко необязательное, по умолчанию платное 30 ₽. */
    private val americanoMilk = """
        {"required":false,"byProductId":{"1":{"schemeId":2,"options":[
          {"id":1,"label":"Молоко","isDefault":true,"isFree":false,"sendToReceipt":true,"evotorUuid":"MILK-30","available":true},
          {"id":2,"label":"Молоко кокосовое","isDefault":false,"isFree":false,"sendToReceipt":true,"evotorUuid":"MILK-COCONUT","available":true}
        ]}}}
    """.trimIndent()

    @Test
    fun `fixture B - optional americano milk can be skipped and default paid milk adds one line`() {
        val cfg = ProductConfigApi.parse(milkJson(1, 1, "VOL-AM", americanoMilk), 1, store).config!!
        val price: (String) -> BigDecimal? = {
            when (it) {
                "MILK-30" -> BigDecimal("30")
                "MILK-COCONUT" -> BigDecimal("60")
                else -> null
            }
        }
        val opts = ConfigOptsMapper.all(cfg, "VOL-AM", price)!!

        assertEquals(2, opts.milk.size)
        assertTrue("required=false: молоко не обязано быть выбранным", opts.milk.none { it.required })
        assertTrue(ToppingRules.blockers(ConfigOptsMapper.ruleGroups(opts), emptySet()).isEmpty())

        val defaultOpt = opts.milk.first { it.key == ToppingRules.defaultOf(opts.milk.map { o -> o.rule() })?.key }
        assertFalse(defaultOpt.zeroOption)
        val lines = DrinkConfig.receiptLines(drink("VOL-AM", "Американо 200 мл", "120"), listOf(defaultOpt.toTopping("milk")))
        assertEquals(2, lines.size)
        assertEquals("MILK-30", lines[1].uuid)
        assertEquals(BigDecimal("30"), lines[1].priceRub)
    }

    @Test
    fun `fixture C - legacy americano without milk opens without a milk section`() {
        val json = """
            {"ok":true,"schemaVersion":1,"storeUuid":"$store","productId":1,
             "volumes":[{"productId":1,"evotorUuid":"VOL-AM","name":"Американо 200 мл","label":"200 мл","available":true}],
             "additions":{"required":false,"byProductId":{"1":{"schemeId":1,"options":[
               {"id":21,"name":"Бурбонская ваниль","groupKey":"12","evotorUuid":"ADD-1","priceRub":40,
                "required":false,"maxCount":2,"isDefault":false,"zeroOption":false,"available":true,"sendToReceipt":true}]}}}}
        """.trimIndent()
        val cfg = ProductConfigApi.parse(json, 1, store).config!!
        assertNull(cfg.milk)
        val opts = ConfigOptsMapper.all(cfg, "VOL-AM") { if (it == "ADD-1") BigDecimal("40") else null }!!
        assertTrue(opts.milk.isEmpty())
        assertFalse(SheetSections.forOpts(1, opts.milk, opts.syrup, opts.sugar, opts.extra).contains(SheetSections.MILK))
        assertTrue(ProductConfigGuard.blockers(cfg, "VOL-AM").isEmpty())
    }

    @Test
    fun `milk is not duplicated in the additions section`() {
        val cfg = ProductConfigApi.parse(prodJson(), 5, store).config!!
        val opts = ConfigOptsMapper.all(cfg, "VOL-400", priceOf)!!
        val sections = SheetSections.forOpts(3, opts.milk, opts.syrup, opts.sugar, opts.extra)
        assertEquals(listOf("Объём", "Молоко", "Сироп", "Сахар", "Добавки"), sections)
        assertEquals("секция «Молоко» одна", 1, sections.count { it == SheetSections.MILK })

        val milkLabels = opts.milk.map { it.label.lowercase() }.toSet()
        val addonLabels = (opts.syrup + opts.sugar + opts.extra).map { it.label.lowercase() }
        assertTrue("молоко не должно дублироваться в добавках: $addonLabels", addonLabels.none { it in milkLabels })
    }
}
