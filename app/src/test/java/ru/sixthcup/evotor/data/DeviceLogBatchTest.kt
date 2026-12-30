package ru.sixthcup.evotor.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceLogBatchTest {

    @Test
    fun `batch is limited to twenty entries and keeps level message meta`() {
        val entries = (1..25).map {
            DeviceLogEntry("info", "event_$it", JSONObject().put("voucherId", it))
        }
        val arr = DeviceLogBatch.toJson(entries).getJSONArray("entries")
        assertEquals(20, arr.length())
        val first = arr.getJSONObject(0)
        assertEquals("info", first.getString("level"))
        assertEquals("event_1", first.getString("message"))
        assertEquals(1, first.getJSONObject("meta").getInt("voucherId"))
    }

    @Test
    fun `sensitive meta keys are dropped`() {
        val meta = JSONObject()
            .put("userId", 7)
            .put("voucherId", 6)
            .put("token", "secret")
            .put("phone", "79995551234")
            .put("card", "12345")
            .put("reservation", "R-1")
        val clean = DeviceLogBatch.sanitizeMeta(meta)
        assertEquals(7, clean.getInt("userId"))
        assertEquals(6, clean.getInt("voucherId"))
        assertEquals("R-1", clean.getString("reservation"))
        assertFalse(clean.has("token"))
        assertFalse(clean.has("phone"))
        assertFalse(clean.has("card"))
    }

    @Test
    fun `queue keeps at most max entries and drops oldest`() {
        val q = DeviceLogQueue(maxSize = 3)
        (1..5).forEach { q.add(DeviceLogEntry("info", "e$it")) }
        assertEquals(3, q.size())
        assertEquals(listOf("e3", "e4", "e5"), q.take(10).map { it.message })
        assertTrue(q.isEmpty())
    }

    @Test
    fun `maskCard hides number and token`() {
        assertEquals("••34", DeviceLogBatch.maskCard("1234"))
        assertEquals("••12", DeviceLogBatch.maskCard("0012"))
        assertEquals("[token]", DeviceLogBatch.maskCard("payload.signature"))
        assertEquals("••", DeviceLogBatch.maskCard(""))
    }
}
