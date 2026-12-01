package com.unscroll.app.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageMinutesCalculatorTest {

    @Test
    fun combinesPartialRowsBeforeConvertingToMinutes() {
        val entries = listOf(
            "com.instagram.android" to 35_000L,
            "com.instagram.android" to 40_000L,
            "com.google.android.youtube" to 50_000L
        )

        assertEquals(
            1,
            usageMinutesFromForegroundMillis(entries, setOf("com.instagram.android"))
        )
    }

    @Test
    fun ignoresPackagesOutsideTheRequestedSet() {
        val entries = listOf(
            "com.instagram.android" to 120_000L,
            "com.example.other" to 900_000L
        )

        assertEquals(
            2,
            usageMinutesFromForegroundMillis(entries, setOf("com.instagram.android"))
        )
    }

    @Test
    fun negativeForegroundDurationsDoNotReduceTheTotal() {
        val entries = listOf(
            "com.instagram.android" to 90_000L,
            "com.instagram.android" to -30_000L
        )

        assertEquals(
            1,
            usageMinutesFromForegroundMillis(entries, setOf("com.instagram.android"))
        )
    }

    @Test
    fun returnsZeroWhenThereIsNoMatchingUsage() {
        val entries = listOf("com.example.other" to 300_000L)

        assertEquals(
            0,
            usageMinutesFromForegroundMillis(entries, setOf("com.instagram.android"))
        )
    }
}
