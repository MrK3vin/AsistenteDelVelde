package com.mrk3vin.asistentedelvelde

data class PackageUid(val uid: Int, val packageName: String)

object PackageUidParser {
    private val packageHeader = Regex("""^\s*Package \[([^\]]+)\]""")
    private val userId = Regex("""\buserId=(\d+)\b""")
    private val packageInUserLine = Regex("""pkg=Package\{[0-9a-fA-F]+\s+([^}]+)\}""")

    fun parse(output: String): List<PackageUid> {
        val result = mutableListOf<PackageUid>()
        var currentPackage: String? = null
        output.lineSequence().forEach { line ->
            val header = packageHeader.find(line)
            if (header != null) {
                currentPackage = header.groupValues[1]
            }
            if (line.contains("userId=")) {
                val uid = userId.find(line)?.groupValues?.get(1)?.toIntOrNull()
                val packageName = packageInUserLine.find(line)?.groupValues?.get(1)
                    ?: currentPackage
                if (uid != null && packageName != null) {
                    result.add(PackageUid(uid, packageName))
                }
                currentPackage = null
            }
        }
        return result.distinct()
    }
}
