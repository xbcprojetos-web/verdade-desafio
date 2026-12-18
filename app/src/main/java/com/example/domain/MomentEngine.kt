package com.example.domain

import java.time.DayOfWeek

enum class MomentType {
    QUICK_BREAK,
    DATE_NIGHT,
    WEEKEND_FUN,
    LATE_NIGHT,
    MORNING_CONNECTION,
    SPECIAL_DATE,
    CELEBRATION,
    RECONNECTION
}

data class MomentContext(
    val hourOfDay: Int,
    val dayOfWeek: DayOfWeek,
    val durationAvailableMinutes: Int,
    val isSpecialDate: Boolean = false,
    val isHoliday: Boolean = false,
    val isTraveling: Boolean = false,
    val isCommemorativeEvent: Boolean = false,
    val lastInteractionTimestamp: Long = 0L,
    val hoursSinceLastSession: Int = 0
)

object MomentEngine {
    fun calculateMoment(context: MomentContext): MomentType {
        if (context.isSpecialDate || context.isCommemorativeEvent) {
            return MomentType.SPECIAL_DATE
        }
        if (context.isHoliday && context.durationAvailableMinutes >= 60) {
            return MomentType.CELEBRATION
        }
        if (context.hoursSinceLastSession >= 168) { // 7 days without connection
            return MomentType.RECONNECTION
        }
        if (context.hourOfDay >= 23 || context.hourOfDay < 4) {
            return MomentType.LATE_NIGHT
        }
        if (context.hourOfDay in 5..11) {
            return MomentType.MORNING_CONNECTION
        }
        
        val isWeekend = context.dayOfWeek == DayOfWeek.SATURDAY || 
                        context.dayOfWeek == DayOfWeek.SUNDAY || 
                        (context.dayOfWeek == DayOfWeek.FRIDAY && context.hourOfDay >= 18)
        
        if (isWeekend) {
            return if (context.durationAvailableMinutes >= 45) {
                MomentType.DATE_NIGHT
            } else {
                MomentType.WEEKEND_FUN
            }
        }
        
        if (context.durationAvailableMinutes <= 15) {
            return MomentType.QUICK_BREAK
        }
        
        return MomentType.DATE_NIGHT
    }
}
