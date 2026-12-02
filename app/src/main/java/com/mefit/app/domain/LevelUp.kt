package com.mefit.app.domain

import com.mefit.app.data.Level
import com.mefit.app.data.SetLog
import com.mefit.app.data.Settings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class LevelUpSuggestion(val next: Level, val improvedLifts: List<String>, val sessions: Int)

/**
 * Suggests moving up a level when, over the last 6 weeks at the current level, the user trained
 * consistently (8+ logged sessions) and at least two main lifts improved by 5%+ (estimated max, or
 * total reps for bodyweight lifts).
 */
object LevelUp {
    const val WINDOW_DAYS = 42L
    const val MIN_SESSIONS = 8
    const val MIN_GAIN = 0.05

    fun evaluate(
        settings: Settings,
        logs: Map<String, Map<String, List<SetLog>>>,
        today: LocalDate,
        nameOf: (String) -> String,
    ): LevelUpSuggestion? {
        val next = when (settings.levelEnum) {
            Level.BEGINNER -> Level.INTERMEDIATE
            Level.INTERMEDIATE -> Level.EXPERT
            Level.EXPERT -> return null
        }
        val since = settings.levelSince?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        if (ChronoUnit.DAYS.between(since, today) < WINDOW_DAYS) return null
        settings.levelPromptSnoozedUntil?.let { s ->
            val until = runCatching { LocalDate.parse(s) }.getOrNull()
            if (until != null && today < until) return null
        }
        val from = today.minusDays(WINDOW_DAYS)
        val window = logs.mapNotNull { (d, day) ->
            val date = runCatching { LocalDate.parse(d) }.getOrNull() ?: return@mapNotNull null
            if (date < from || date > today) null else date to day
        }.sortedBy { it.first }
        if (window.size < MIN_SESSIONS) return null

        val improved = MAIN_LIFT_IDS.mapNotNull { id ->
            val sessions = window.mapNotNull { (_, day) -> day[id]?.takeIf { it.isNotEmpty() } }
            if (sessions.size < 4) return@mapNotNull null
            val first = sessions.take(2).map(::score).average()
            val last = sessions.takeLast(2).map(::score).average()
            if (first > 0 && (last - first) / first >= MIN_GAIN) nameOf(id) else null
        }
        return if (improved.size >= 2) LevelUpSuggestion(next, improved, window.size) else null
    }

    /** Estimated max (Epley) for loaded sets; total reps for bodyweight sets. */
    private fun score(sets: List<SetLog>): Double {
        val loaded = sets.filter { it.weight > 0 }
        return if (loaded.isNotEmpty()) loaded.maxOf { it.weight * (1 + it.reps / 30.0) }
        else sets.sumOf { it.reps }.toDouble()
    }
}
