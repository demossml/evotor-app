package ru.sixthcup.evotor.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardScreenRefreshGateTest {

    @Test
    fun `refresh happens once on entering card screen`() {
        assertTrue(CardScreenRefreshGate.onEnter(current = false))
        assertFalse(CardScreenRefreshGate.onEnter(current = true))
    }

    @Test
    fun `leaving card screen re-arms refresh`() {
        assertFalse(CardScreenRefreshGate.onLeave())
        assertTrue(CardScreenRefreshGate.onEnter(CardScreenRefreshGate.onLeave()))
    }
}
