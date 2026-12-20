package com.example.mobiledev.ui.merchant

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests voor Int.toTimeText(): minuten sinds middernacht naar "uu:mm" (ophaaluur van een pakket). */
class TimeTextTest {

    @Test
    fun midnight_isDoubleZero() {
        assertEquals("00:00", 0.toTimeText())
    }

    @Test
    fun minutesAreConvertedToHoursAndMinutes() {
        assertEquals("17:30", 1050.toTimeText())
        assertEquals("18:05", 1085.toTimeText())
    }

    @Test
    fun singleDigitHoursGetALeadingZero() {
        assertEquals("09:05", 545.toTimeText())
    }

    @Test
    fun lastMinuteOfTheDay() {
        assertEquals("23:59", 1439.toTimeText())
    }
}
