package com.kaiqiu.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SigningTest {
    @Test
    fun md5_matchesStandardVectors() {
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", Signing.md5Hex(""))
        assertEquals("900150983cd24fb0d6963f7d28e17f72", Signing.md5Hex("abc"))
        assertEquals("e10adc3949ba59abbe56e057f20f883e", Signing.md5Hex("123456"))
    }

    @Test
    fun signParams_matchWebAlgorithmAtFixedTimestamp() {
        val params = Signing.signParams(1_798_118_144_123L)
        assertEquals("1798118144123", params["timestamp"])
        assertEquals("c57d3d7841e87c8629b39b4127f14064", params["token"])
    }

    @Test
    fun signParams_replaceEveryDigitOneInLastFourDigits() {
        val params = Signing.signParams(1_798_118_141_111L)
        assertEquals("1798118141111", params["timestamp"])
        assertEquals("e8207ab87ceb3afd69f36c85fadfb227", params["token"])
    }

    @Test
    fun signParams_onlyTransformLastFourDigits() {
        val params = Signing.signParams(1_700_000_011_991L)
        assertEquals("1700000011991", params["timestamp"])
        assertEquals("6fc626de5d85c656767dd1ddffb45c03", params["token"])
    }

    @Test
    fun differentTimestamps_produceDifferentSignatures() {
        assertNotEquals(
            Signing.signParams(1_798_118_144_123L)["token"],
            Signing.signParams(1_798_118_144_124L)["token"],
        )
    }
}
