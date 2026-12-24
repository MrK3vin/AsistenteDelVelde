package com.mrk3vin.asistentedelvelde

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppBatteryUsageMapperTest {
    @Test
    fun groupsSharedUidAndSortsByConsumption() {
        val usage = listOf(
            BatteryUsage(10_123, 2.0),
            BatteryUsage(10_456, 4.5)
        )
        val packages = listOf(
            PackageUid(10_123, "com.example.one"),
            PackageUid(10_123, "com.example.shared"),
            PackageUid(10_456, "com.example.two")
        )

        val result = AppBatteryUsageMapper.map(usage, packages)

        assertEquals(2, result.size)
        assertEquals(10_456, result[0].uid)
        assertEquals(4.5, result[0].milliAmpHours, 0.0001)
        assertEquals(
            listOf("com.example.one", "com.example.shared"),
            result[1].packageNames
        )
    }

    @Test
    fun ignoresUsageWithoutInstalledPackage() {
        val result = AppBatteryUsageMapper.map(
            listOf(BatteryUsage(1_000, 3.0)),
            emptyList()
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun removesDuplicatePackageNames() {
        val result = AppBatteryUsageMapper.map(
            listOf(BatteryUsage(10_123, 1.0)),
            listOf(
                PackageUid(10_123, "com.example.one"),
                PackageUid(10_123, "com.example.one")
            )
        )

        assertEquals(listOf("com.example.one"), result.single().packageNames)
    }

    @Test
    fun keepsLastUsageForDuplicateUid() {
        val result = AppBatteryUsageMapper.map(
            listOf(
                BatteryUsage(10_123, 1.0),
                BatteryUsage(10_123, 2.0)
            ),
            listOf(PackageUid(10_123, "com.example.one"))
        )

        assertEquals(1, result.size)
        assertEquals(2.0, result.single().milliAmpHours, 0.0001)
    }
}
