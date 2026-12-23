package com.mrk3vin.asistentedelvelde

data class BatteryUsage(val uid: Int, val milliAmpHours: Double)

object BatteryStatsParser {
    private const val SUMMARY_HEADER = "Estimated power use (mAh):"
    private const val FIRST_APPLICATION_UID = 10_000
    private const val USER_RANGE = 100_000

    private val uidLine = Regex(
        """^\s*Uid\s+(?:u(\d+)a(\d+)|(\d+)):\s*([0-9]+(?:[.,][0-9]+)?)\b"""
    )

    fun parse(output: String): List<BatteryUsage> {
        val start = output.indexOf(SUMMARY_HEADER)
        if (start < 0) return emptyList()

        val values = linkedMapOf<Int, Double>()
        output.substring(start).lineSequence().forEach { line ->
            val match = uidLine.find(line) ?: return@forEach
            val uid = when {
                match.groups[1] != null -> {
                    val userId = match.groupValues[1].toInt()
                    val appOffset = match.groupValues[2].toInt()
                    userId * USER_RANGE + FIRST_APPLICATION_UID + appOffset
                }
                match.groups[3] != null -> match.groupValues[3].toInt()
                else -> return@forEach
            }
            val value = match.groupValues[4].replace(',', '.').toDouble()
            values[uid] = value
        }

        return values.map { (uid, value) -> BatteryUsage(uid, value) }
            .sortedByDescending { it.milliAmpHours }
    }
}
