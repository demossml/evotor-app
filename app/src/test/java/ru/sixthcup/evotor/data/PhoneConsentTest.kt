package ru.sixthcup.evotor.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Согласие гостя: полный номер и выпуск карты — только с ним.
 * Поиск по 4 цифрам от согласия не зависит (это проверяет UI, здесь — контракт правила).
 */
class PhoneConsentTest {

    @Test
    fun `full lookup requires consent`() {
        assertFalse(PhoneConsent.fullLookupAllowed(false))
        assertTrue(PhoneConsent.fullLookupAllowed(true))
    }

    @Test
    fun `card creation requires consent`() {
        assertFalse(PhoneConsent.createAllowed(false))
        assertTrue(PhoneConsent.createAllowed(true))
    }

    @Test
    fun `message tells the cashier what consent covers`() {
        assertTrue(PhoneConsent.MESSAGE.contains("полному номеру"))
        assertTrue(PhoneConsent.MESSAGE.contains("выпуск карты"))
    }
}
