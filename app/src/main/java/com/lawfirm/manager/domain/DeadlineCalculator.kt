package com.lawfirm.manager.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DeadlinePreset(val label: String, val days: Int)

object DeadlineCalculator {
    /** Editable presets – deadlines differ by jurisdiction and case type; always verify the applicable law. */
    val presets = listOf(
        DeadlinePreset("استئناف – 15 يوماً", 15),
        DeadlinePreset("استئناف – 30 يوماً", 30),
        DeadlinePreset("استئناف – 40 يوماً", 40),
        DeadlinePreset("نقض/تمييز – 60 يوماً", 60),
        DeadlinePreset("معارضة – 10 أيام", 10),
        DeadlinePreset("مدة مخصصة", 0)
    )

    /** Counting starts the day after the judgment date. If the last day is a weekend, optionally extend to the next working day. */
    fun compute(judgment: LocalDate, days: Int, extendWeekend: Boolean, weekend: Set<DayOfWeek> = setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)): LocalDate {
        var end = judgment.plusDays(days.toLong())
        if (extendWeekend) while (end.dayOfWeek in weekend) end = end.plusDays(1)
        return end
    }

    fun daysLeft(deadline: LocalDate, today: LocalDate = LocalDate.now()) = ChronoUnit.DAYS.between(today, deadline)
}
