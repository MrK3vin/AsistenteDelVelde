package com.mrk3vin.asistentedelvelde

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryStatsParserTest {
    @Test
    fun parsesAndSortsApplicationAndSystemUids() {
        val output = """
            Estimated power use (mAh): Capacity: 5000, Computed drain: 320
            Screen: 120
            Uid u0a96: 6.26 ( cpu=6.26 )
            Uid 1000: 3.91
            Uid u0a123: 0.50
        """.trimIndent()

        val result = BatteryStatsParser.parse(output)

        assertEquals(3, result.size)
        assertEquals(10_096, result[0].uid)
        assertEquals(6.26, result[0].milliAmpHours, 0.0001)
        assertEquals(1_000, result[1].uid)
        assertEquals(3.91, result[1].milliAmpHours, 0.0001)
        assertEquals(10_123, result[2].uid)
        assertEquals(0.50, result[2].milliAmpHours, 0.0001)
    }

    @Test
    fun decodesUidFromSecondaryUser() {
        val output = """
            Estimated power use (mAh): Capacity: 5000
            Uid u10a10: 1.25
        """.trimIndent()

        val result = BatteryStatsParser.parse(output)

        assertEquals(1, result.size)
        assertEquals(1_010_010, result[0].uid)
        assertEquals(1.25, result[0].milliAmpHours, 0.0001)
    }

    @Test
    fun ignoresDetailedUidSectionsAndAcceptsDecimalComma() {
        val output = """
            Estimated power use (mAh): Capacity: 5000
            Uid 10096:
                Wake lock: 10 times
            Uid u0a96: 1,25 ( cpu=1.25 )
        """.trimIndent()

        val result = BatteryStatsParser.parse(output)

        assertEquals(1, result.size)
        assertEquals(10_096, result[0].uid)
        assertEquals(1.25, result[0].milliAmpHours, 0.0001)
    }

    @Test
    fun returnsEmptyListWhenEstimateIsUnavailable() {
        val output = """
            Statistics since last charge:
            Uid 10096:
                Wake lock: 10 times
        """.trimIndent()

        assertTrue(BatteryStatsParser.parse(output).isEmpty())
    }

    @Test
    fun ignoresMalformedUidAndValue() {
        val output = """
            Estimated power use (mAh): Capacity: 5000
            Uid u0a96: not-a-number
            Uid 999999999999: 1.0
            Uid u0a96: 2.5
        """.trimIndent()

        val result = BatteryStatsParser.parse(output)

        assertEquals(1, result.size)
        assertEquals(10_096, result.single().uid)
        assertEquals(2.5, result.single().milliAmpHours, 0.0001)
    }

    @Test
    fun keepsLastValueForDuplicateUid() {
        val output = """
            Estimated power use (mAh): Capacity: 5000
            Uid u0a96: 1.0
            Uid u0a96: 2.0
        """.trimIndent()

        val result = BatteryStatsParser.parse(output)

        assertEquals(1, result.size)
        assertEquals(2.0, result.single().milliAmpHours, 0.0001)
    }
}
