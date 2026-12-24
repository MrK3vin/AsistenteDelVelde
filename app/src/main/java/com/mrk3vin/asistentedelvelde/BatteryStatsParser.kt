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
            val uid = decodeUid(match) ?: return@forEach
            val value = match.groupValues[4].replace(',', '.').toDoubleOrNull()
            if (value == null || !value.isFinite() || value < 0) return@forEach
            values[uid] = value
        }

        return values.map { (uid, value) -> BatteryUsage(uid, value) }
            .sortedByDescending { it.milliAmpHours }
    }

    private fun decodeUid(match: MatchResult): Int? {
        val userId = match.groupValues[1].toIntOrNull()
        val appOffset = match.groupValues[2].toIntOrNull()
        val numericUid = match.groupValues[3].toIntOrNull()
        return when {
            userId != null && appOffset != null -> {
                val uid = userId.toLong() * USER_RANGE + FIRST_APPLICATION_UID + appOffset
                if (uid >= 0 && uid <= Int.MAX_VALUE) uid.toInt() else null
            }
            numericUid != null -> numericUid
            else -> null
        }
    }
}
