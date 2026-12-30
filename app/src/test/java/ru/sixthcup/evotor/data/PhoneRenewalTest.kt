package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneRenewalTest {

    @Test
    fun `suffixOf takes last four digits from full phone or suffix`() {
        assertEquals("1234", PhoneRenewal.suffixOf("79995551234"))
        assertEquals("1234", PhoneRenewal.suffixOf("1234"))
        assertEquals("1234", PhoneRenewal.suffixOf("+7 (999) 555-12-34"))
        assertNull(PhoneRenewal.suffixOf("12"))
        assertNull(PhoneRenewal.suffixOf(""))
    }

    @Test
    fun `of combines typed digits and positive userId`() {
        assertEquals(PhoneIdentity("1234", 7), PhoneRenewal.of("79995551234", 7))
        assertEquals(PhoneIdentity("1234", 7), PhoneRenewal.of("1234", 7))
        assertNull(PhoneRenewal.of(null, 7))
        assertNull(PhoneRenewal.of("1234", null))
        assertNull(PhoneRenewal.of("1234", 0))
    }

    @Test
    fun `fromSuffix accepts only four digits and positive userId`() {
        assertEquals(PhoneIdentity("1234", 7), PhoneRenewal.fromSuffix("1234", 7))
        assertNull(PhoneRenewal.fromSuffix("12345", 7))
        assertNull(PhoneRenewal.fromSuffix("1234", null))
        assertNull(PhoneRenewal.fromSuffix("1234", 0))
    }

    @Test
    fun `credential is only available for phone card with stored identity`() {
        val base = card()
        assertEquals(
            PhoneIdentity("1234", 7),
            PhoneRenewal.credential(base.copy(identifiedBy = "PHONE", phoneSuffix = "1234", phoneUserId = 7)),
        )
        // Старая сессия PHONE без идентичности после обновления APK.
        assertNull(PhoneRenewal.credential(base.copy(identifiedBy = "PHONE")))
        // QR/CODE никогда не продлеваются телефонным credential.
        assertNull(
            PhoneRenewal.credential(
                base.copy(identifiedBy = "QR", phoneSuffix = "1234", phoneUserId = 7),
            ),
        )
        assertNull(
            PhoneRenewal.credential(
                base.copy(identifiedBy = "CODE", phoneSuffix = "1234", phoneUserId = 7),
            ),
        )
    }

    private fun card() = CardInfo(
        code = "12345",
        cardCode = "12345",
        paidCups = 1,
        cupsForFree = 5,
        freeAvailable = 0,
        cashbackKopecks = 5000,
        reservationId = "R-1",
        reservationExpiresAt = 9_999_999_999L,
        freeStatus = "NONE",
        canRedeem = true,
        kind = "code",
    )
}
