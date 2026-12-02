package com.mefit.app.domain

import com.mefit.app.data.Settings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Where a date falls in the 6-week volume cycle. */
data class Phase(
    val cycle: Int,        // 0-based cycle number since the cycle start
    val week: Int,         // 1..6
    val extraSets: Int,    // sets added to every exercise this week
    val deload: Boolean,
    val enabled: Boolean,
) {
    val label: String
        get() = when {
            !enabled -> ""
            deload -> "Deload week · recover"
            extraSets > 0 -> "Week $week of ${Cycle.LENGTH} · +$extraSets set${if (extraSets > 1) "s" else ""}"
            else -> "Week $week of ${Cycle.LENGTH} · base volume"
        }

    companion object {
        val NONE = Phase(cycle = 0, week = 1, extraSets = 0, deload = false, enabled = false)
    }
}

/**
 * 6-week cycles: weeks 1–2 base volume, weeks 3–4 one extra set per exercise, week 5 two extra sets,
 * week 6 deload (about half the sets, lighter weights). Accessory exercises rotate each new cycle.
 */
object Cycle {
    const val LENGTH = 6
    const val MAX_SETS = 6

    fun startOf(settings: Settings): LocalDate =
        settings.cycleStart?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: mondayOf(LocalDate.now())

    fun mondayOf(d: LocalDate): LocalDate = d.minusDays((d.dayOfWeek.value - 1).toLong())

    fun phase(date: LocalDate, settings: Settings): Phase {
        val start = startOf(settings)
        val weeks = Math.floorDiv(ChronoUnit.DAYS.between(start, date), 7L)
        val cycle = Math.floorDiv(weeks, LENGTH.toLong()).toInt()
        val week = Math.floorMod(weeks, LENGTH.toLong()).toInt() + 1
        if (!settings.volumeCycles) return Phase(cycle, week, 0, deload = false, enabled = false)
        return when (week) {
            1, 2 -> Phase(cycle, week, 0, false, true)
            3, 4 -> Phase(cycle, week, 1, false, true)
            5 -> Phase(cycle, week, 2, false, true)
            else -> Phase(cycle, week, 0, true, true)
        }
    }
}
