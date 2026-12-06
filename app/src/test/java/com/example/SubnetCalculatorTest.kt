package com.example

import com.example.domain.SubnetCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubnetCalculatorTest {

    @Test
    fun `calculate subnet for 192_168_1_75 slash 27 returns exact block`() {
        val res = SubnetCalculator.calculate("192.168.1.75", 27)
        assertTrue(res.isValid)
        assertEquals("192.168.1.64", res.networkAddress)
        assertEquals("192.168.1.95", res.broadcastAddress)
        assertEquals("192.168.1.65", res.firstUsableHost)
        assertEquals("192.168.1.94", res.lastUsableHost)
        assertEquals("255.255.255.224", res.subnetMask)
        assertEquals("0.0.0.31", res.wildcardMask)
        assertEquals(30L, res.usableHosts)
        assertEquals("Private IP (RFC 1918)", res.scopeLabelBn)
    }

    @Test
    fun `calculate invalid ip returns error`() {
        val res = SubnetCalculator.calculate("999.168.1.1", 24)
        assertFalse(res.isValid)
    }

    @Test
    fun `calculate transmission and propagation delay matches formula`() {
        val delay = SubnetCalculator.calculateDelay(
            packetBytes = 1500.0,
            bandwidthMbps = 10.0,
            distanceKm = 10.0
        )
        assertEquals(1.2, delay.transmissionMs, 0.001)
        assertEquals(0.05, delay.propagationMs, 0.001)
    }
}
