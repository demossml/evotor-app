package ru.sixthcup.evotor.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Контракт новых ответов кассы: список по 4 цифрам и выбор клиента.
 * Разбор чистый (org.json), Android-заглушки не нужны.
 */
class CustomersSuffixParseTest {

    @Test
    fun `suffix response parses matches and truncation`() {
        val body = """
            {"ok":true,"found":true,"truncated":true,"matches":[
              {"userId":7,"phoneHint":"+7 999 ••• 45 67","nickname":"Анна","registeredAt":1730000000},
              {"userId":8,"phoneHint":"+7 916 ••• 45 67","nickname":"","registeredAt":0}
            ]}
        """.trimIndent()
        val r = CustomersApi.parseSuffix(body)
        assertTrue(r.ok)
        assertTrue(r.truncated)
        assertEquals(listOf(7, 8), r.matches.map { it.userId })
        assertEquals("+7 999 ••• 45 67", r.matches[0].phoneHint)
        assertEquals("Анна", r.matches[0].nickname)
        assertNull(r.matches[1].nickname)
    }

    @Test
    fun `suffix response skips broken entries and keeps empty list`() {
        val body = """{"ok":true,"found":false,"matches":[{"userId":0},{"phoneHint":"x"}]}"""
        val r = CustomersApi.parseSuffix(body)
        assertTrue(r.ok)
        assertTrue(r.matches.isEmpty())
    }

    @Test
    fun `suffix server error is a code, not HTML`() {
        val r = CustomersApi.parseSuffix("""{"ok":false,"error":"rate_limited"}""")
        assertTrue(!r.ok)
        assertEquals("rate_limited", r.error)
    }

    @Test
    fun `select response returns profile and phone resolve`() {
        val body = """
            {"ok":true,
             "profile":{"userId":7,"cardCode":"123456789","phoneMasked":"+7 ••• ••• 45 67",
                        "balanceKopecks":12000,"effectiveEarnPercent":5,"earnSource":"global"},
             "loyalty":{"ok":true,"cardCode":"123456789","kind":"code","paidCups":2,"cupsForFree":5,
                        "freeAvailable":0,"cashback":12000,"balanceKopecks":12000,
                        "effectiveEarnPercent":5,"cashbackReserved":12000,
                        "reservationId":"R-1","reservationExpiresAt":1730000600,
                        "freeStatus":"NONE","vouchers":[],"canRedeem":true}}
        """.trimIndent()
        val r = CustomersApi.parseSelect(body)
        assertTrue(r.ok)
        assertNotNull(r.selected)
        val selected = r.selected!!
        assertTrue(selected.profile.found)
        assertEquals(7, selected.profile.userId)
        assertEquals("123456789", selected.profile.cardCode)
        assertEquals("code", selected.loyalty.kind)
        assertEquals("PHONE", selected.loyalty.identifiedBy)
        assertEquals("R-1", selected.loyalty.reservationId)
        assertTrue(selected.loyalty.canRedeem)
        assertEquals(12000L, selected.loyalty.cashbackKopecks)
    }

    @Test
    fun `select response keeps phone vouchers from suffix flow`() {
        val body = """
            {"ok":true,
             "profile":{"userId":7,"cardCode":"123456789","phoneMasked":"+7 ••• ••• 45 67",
                        "balanceKopecks":5000,"effectiveEarnPercent":5,"earnSource":"global"},
             "loyalty":{"ok":true,"cardCode":"123456789","kind":"code","identifiedBy":"PHONE",
                        "paidCups":2,"cupsForFree":5,"freeAvailable":0,"cashback":5000,
                        "balanceKopecks":5000,"cashbackReserved":5000,
                        "reservationId":"R-phone","reservationExpiresAt":1730000600,
                        "freeStatus":"NONE","canRedeem":true,
                        "vouchers":[{"id":12,"title":"Скидка 15%","kind":"percent","value":15,
                                     "redemptionMode":"once","stackableWithFreeCup":false,
                                     "expiresDay":20000,"imageUrl":null}]}}
        """.trimIndent()
        val r = CustomersApi.parseSelect(body)
        assertTrue(r.ok)
        val selected = r.selected!!
        assertEquals("PHONE", selected.loyalty.identifiedBy)
        assertEquals(1, selected.loyalty.vouchers.size)
        assertEquals(12, selected.loyalty.vouchers.single().id)
        assertEquals("Скидка 15%", selected.loyalty.vouchers.single().title)
    }

    @Test
    fun `select without loyalty is an error`() {
        val body = """{"ok":true,"profile":{"userId":7,"cardCode":"123"}}"""
        val r = CustomersApi.parseSelect(body)
        assertTrue(!r.ok)
        assertEquals("bad_response", r.error)
    }

    @Test
    fun `select server error is a code`() {
        val r = CustomersApi.parseSelect("""{"ok":false,"error":"customer_not_found"}""")
        assertTrue(!r.ok)
        assertEquals("customer_not_found", r.error)
    }
}
