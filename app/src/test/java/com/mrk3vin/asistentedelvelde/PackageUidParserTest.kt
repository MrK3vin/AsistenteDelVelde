package com.mrk3vin.asistentedelvelde

import org.junit.Assert.assertEquals
import org.junit.Test

class PackageUidParserTest {
    @Test
    fun associatesPackageHeadersWithUserIds() {
        val output = """
            Packages:
              Package [com.example.one] (1234abcd):
                userId=10123 pkg=Package{1234abcd com.example.one}
              Package [com.example.two] (5678abcd):
                userId=10456 pkg=Package{5678abcd com.example.two}
        """.trimIndent()

        val result = PackageUidParser.parse(output)

        assertEquals(
            listOf(
                PackageUid(10_123, "com.example.one"),
                PackageUid(10_456, "com.example.two")
            ),
            result
        )
    }

    @Test
    fun readsPackageFromUserIdLineWhenHeaderIsNotAvailable() {
        val output = "userId=10225 pkg=Package{2036fd1 com.example.testapp.first}"

        val result = PackageUidParser.parse(output)

        assertEquals(listOf(PackageUid(10_225, "com.example.testapp.first")), result)
    }

    @Test
    fun ignoresLinesWithoutPackageOrUid() {
        val output = """
            Packages:
              codePath=/data/app/example
              userId=not-a-number
        """.trimIndent()

        assertEquals(emptyList<PackageUid>(), PackageUidParser.parse(output))
    }

    @Test
    fun prefersPackageFromUserIdLine() {
        val output = """
            Package [com.example.old] (1234abcd):
              userId=10123 pkg=Package{1234abcd com.example.new}
        """.trimIndent()

        assertEquals(
            listOf(PackageUid(10_123, "com.example.new")),
            PackageUidParser.parse(output)
        )
    }

    @Test
    fun doesNotReusePackageAfterMalformedUserId() {
        val output = """
            Package [com.example.one] (1234abcd):
              userId=not-a-number
              userId=10123
        """.trimIndent()

        assertEquals(emptyList<PackageUid>(), PackageUidParser.parse(output))
    }
}
