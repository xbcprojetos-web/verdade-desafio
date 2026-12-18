package com.example

import com.example.domain.MomentContext
import com.example.domain.MomentEngine
import com.example.domain.MomentType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek

class MomentEngineTest {

    @Test
    fun testSpecialDatePriority() {
        val context = MomentContext(
            hourOfDay = 10,
            dayOfWeek = DayOfWeek.MONDAY,
            durationAvailableMinutes = 15,
            isSpecialDate = true
        )
        val result = MomentEngine.calculateMoment(context)
        assertEquals(MomentType.SPECIAL_DATE, result)
    }

    @Test
    fun testReconnectionPriority() {
        val context = MomentContext(
            hourOfDay = 12,
            dayOfWeek = DayOfWeek.TUESDAY,
            durationAvailableMinutes = 40,
            hoursSinceLastSession = 170 // More than 1 week
        )
        val result = MomentEngine.calculateMoment(context)
        assertEquals(MomentType.RECONNECTION, result)
    }

    @Test
    fun testLateNightRange() {
        val context = MomentContext(
            hourOfDay = 23,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            durationAvailableMinutes = 30
        )
        val result = MomentEngine.calculateMoment(context)
        assertEquals(MomentType.LATE_NIGHT, result)
    }

    @Test
    fun testMorningConnectionRange() {
        val context = MomentContext(
            hourOfDay = 8,
            dayOfWeek = DayOfWeek.THURSDAY,
            durationAvailableMinutes = 20
        )
        val result = MomentEngine.calculateMoment(context)
        assertEquals(MomentType.MORNING_CONNECTION, result)
    }

    @Test
    fun testQuickBreakRange() {
        val context = MomentContext(
            hourOfDay = 14,
            dayOfWeek = DayOfWeek.THURSDAY,
            durationAvailableMinutes = 10
        )
        val result = MomentEngine.calculateMoment(context)
        assertEquals(MomentType.QUICK_BREAK, result)
    }

    @Test
    fun testWeekendDateNightRange() {
        val context = MomentContext(
            hourOfDay = 20,
            dayOfWeek = DayOfWeek.SATURDAY,
            durationAvailableMinutes = 60
        )
        val result = MomentEngine.calculateMoment(context)
        assertEquals(MomentType.DATE_NIGHT, result)
    }
}
