package com.galerie.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationTest {
    @Test
    fun `formats minutes and hours`() {
        assertEquals("0:00", formatDuration(999))
        assertEquals("1:05", formatDuration(65_000))
        assertEquals("1:01:01", formatDuration(3_661_000))
    }
}
