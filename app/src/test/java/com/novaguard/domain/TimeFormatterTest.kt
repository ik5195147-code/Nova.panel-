package com.novaguard.domain

import com.novaguard.domain.usecase.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun clock_formatsMinutesOfDay() {
        assertEquals("00:00", TimeFormatter.clock(0))
        assertEquals("07:05", TimeFormatter.clock(7 * 60 + 5))
        assertEquals("22:00", TimeFormatter.clock(22 * 60))
        assertEquals("23:59", TimeFormatter.clock(1439))
    }

    @Test
    fun duration_isHumanReadable() {
        assertEquals("No limit", TimeFormatter.duration(0))
        assertEquals("45 min", TimeFormatter.duration(45))
        assertEquals("2 h", TimeFormatter.duration(120))
        assertEquals("1 h 30 min", TimeFormatter.duration(90))
    }
}
