package com.mrk3vin.asistentedelvelde

class BatteryStatsSummaryBuilder {
    private var foundHeader = false
    private val summary = StringBuilder()

    fun onLine(line: String) {
        if (!foundHeader) {
            if (line.contains(SUMMARY_HEADER)) {
                foundHeader = true
                summary.append(SUMMARY_HEADER).append('\n')
            }
            return
        }
        if (UID_SUMMARY_LINE.containsMatchIn(line.trimStart())) {
            summary.append(line).append('\n')
        }
    }

    fun result(): String = if (foundHeader) summary.toString() else ""

    private companion object {
        const val SUMMARY_HEADER = "Estimated power use (mAh):"
        val UID_SUMMARY_LINE = Regex("""^Uid\s+(?:u\d+a\d+|\d+):\s*[0-9]""")
    }
}
