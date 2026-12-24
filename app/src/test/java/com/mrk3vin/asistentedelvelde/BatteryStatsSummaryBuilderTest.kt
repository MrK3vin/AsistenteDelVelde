package com.mrk3vin.asistentedelvelde

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryStatsSummaryBuilderTest {
    @Test
    fun keepsOnlyEstimatedUidLines() {
        val builder = BatteryStatsSummaryBuilder()
        builder.onLine("Statistics since last charge:")
        builder.onLine("Estimated power use (mAh): Capacity: 5000")
        builder.onLine("  Uid u0a96: 6.26 ( cpu=6.26 )")
        builder.onLine("  Uid 10096:")
        builder.onLine("    Wake lock: 10 times")

        val result = builder.result()

        assertTrue(result.contains("Estimated power use (mAh):"))
        assertTrue(result.contains("Uid u0a96: 6.26"))
        assertTrue(!result.contains("Wake lock"))
    }

    @Test
    fun returnsEmptyWhenHeaderIsMissing() {
        val builder = BatteryStatsSummaryBuilder()
        builder.onLine("Uid u0a96: 6.26")

        assertTrue(builder.result().isEmpty())
    }

    @Test
    fun acceptsNumericUidAndDecimalComma() {
        val builder = BatteryStatsSummaryBuilder()
        builder.onLine("Estimated power use (mAh):")
        builder.onLine("Uid 1000: 3,91")

        assertEquals(
            "Estimated power use (mAh):\nUid 1000: 3,91\n",
            builder.result()
        )
    }
}
