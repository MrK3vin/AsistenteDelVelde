package com.mrk3vin.asistentedelvelde

data class AppBatteryUsage(
    val label: String,
    val packageNames: List<String>,
    val uid: Int,
    val milliAmpHours: Double
)

object AppBatteryUsageMapper {
    fun map(
        usage: List<BatteryUsage>,
        packages: List<PackageUid>
    ): List<AppBatteryUsage> {
        val packagesByUid = packages.groupBy { it.uid }
        val uniqueUsage = usage.associateBy { it.uid }.values
        return uniqueUsage.mapNotNull { battery ->
            val matches = packagesByUid[battery.uid].orEmpty()
            if (matches.isEmpty()) return@mapNotNull null
            val packageNames = matches.map { it.packageName }.distinct()
            AppBatteryUsage(
                label = packageNames.joinToString(" + "),
                packageNames = packageNames,
                uid = battery.uid,
                milliAmpHours = battery.milliAmpHours
            )
        }.sortedByDescending { it.milliAmpHours }
    }
}
