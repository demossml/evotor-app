package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.sixthcup.evotor.net.CustomersApi

class PhoneSuffixTest {

    private fun match(id: Int) = CustomersApi.SuffixMatch(userId = id)

    @Test
    fun `exactly four digits is suffix mode`() {
        assertEquals(PhoneSuffix.Mode.SUFFIX, PhoneSuffix.mode("4567"))
        assertEquals(PhoneSuffix.Mode.SUFFIX, PhoneSuffix.mode(" 45 67 "))
    }

    @Test
    fun `fewer digits ask for more, not a search`() {
        assertEquals(PhoneSuffix.Mode.EMPTY, PhoneSuffix.mode(""))
        assertEquals(PhoneSuffix.Mode.SUFFIX_SHORT, PhoneSuffix.mode("45"))
        assertEquals(PhoneSuffix.Mode.SUFFIX_SHORT, PhoneSuffix.mode("456"))
    }

    @Test
    fun `ten and eleven digits are a full phone`() {
        assertEquals(PhoneSuffix.Mode.PHONE, PhoneSuffix.mode("9991234567"))
        assertEquals(PhoneSuffix.Mode.PHONE, PhoneSuffix.mode("+7 999 123-45-67"))
        assertEquals(PhoneSuffix.Mode.PHONE, PhoneSuffix.mode("89991234567"))
    }

    @Test
    fun `five to nine digits are an incomplete phone`() {
        assertEquals(PhoneSuffix.Mode.PHONE_INCOMPLETE, PhoneSuffix.mode("45678"))
        assertEquals(PhoneSuffix.Mode.PHONE_INCOMPLETE, PhoneSuffix.mode("999123"))
    }

    @Test
    fun `digits strips separators and caps at eleven`() {
        assertEquals("79991234567", PhoneSuffix.digits("+7 (999) 123-45-67"))
        assertEquals("99912345678", PhoneSuffix.digits("999123456789999"))
    }

    @Test
    fun `single match auto-selects`() {
        val only = match(7)
        assertSame(only, PhoneSuffix.autoSelect(listOf(only)))
    }

    @Test
    fun `several or zero matches need an explicit choice`() {
        assertNull(PhoneSuffix.autoSelect(listOf(match(1), match(2))))
        assertNull(PhoneSuffix.autoSelect(emptyList()))
    }

    @Test
    fun `isSuffix rejects other lengths`() {
        assertTrue(PhoneSuffix.isSuffix("4567"))
        assertTrue(!PhoneSuffix.isSuffix("456"))
        assertTrue(!PhoneSuffix.isSuffix("45678"))
    }

    @Test
    fun `hint explains the current mode`() {
        assertTrue(PhoneSuffix.hint("").contains("4 цифры"))
        assertTrue(PhoneSuffix.hint("45").contains("Ещё 2"))
        assertTrue(PhoneSuffix.hint("4567").contains("последним 4"))
        assertTrue(PhoneSuffix.hint("999123").contains("10–11"))
        assertTrue(PhoneSuffix.hint("9991234567").contains("Полный номер"))
    }
}
