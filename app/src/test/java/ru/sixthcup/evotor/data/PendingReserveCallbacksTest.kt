package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingReserveCallbacksTest {

    @Test
    fun `all queued callbacks are drained in order`() {
        val q = PendingReserveCallbacks<Int>()
        q.add(1)
        q.add(2)
        q.add(3)
        assertEquals(3, q.size)
        assertEquals(listOf(1, 2, 3), q.drain())
        assertTrue(q.drain().isEmpty())
        assertEquals(0, q.size)
    }

    @Test
    fun `clear drops pending callbacks`() {
        val q = PendingReserveCallbacks<String>()
        q.add("a")
        q.clear()
        assertTrue(q.drain().isEmpty())
    }
}
