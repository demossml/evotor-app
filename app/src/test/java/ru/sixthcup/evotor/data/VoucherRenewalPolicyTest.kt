package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Test

class VoucherRenewalPolicyTest {

    @Test
    fun `network failure keeps the chosen certificate`() {
        assertEquals(VoucherRenewalPolicy.Decision.KEEP, VoucherRenewalPolicy.decide(ok = false, offeredAfter = false))
        assertEquals(VoucherRenewalPolicy.Decision.KEEP, VoucherRenewalPolicy.decide(ok = false, offeredAfter = true))
    }

    @Test
    fun `successful renewal keeps the certificate when server still offers it`() {
        assertEquals(VoucherRenewalPolicy.Decision.KEEP, VoucherRenewalPolicy.decide(ok = true, offeredAfter = true))
    }

    @Test
    fun `successful renewal drops the certificate when server no longer offers it`() {
        assertEquals(VoucherRenewalPolicy.Decision.DROP, VoucherRenewalPolicy.decide(ok = true, offeredAfter = false))
    }
}
