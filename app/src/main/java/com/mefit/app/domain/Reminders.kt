package com.mefit.app.domain

import com.mefit.app.data.DayPlan
import com.mefit.app.data.SetLog
import com.mefit.app.data.Settings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** A notification to show. [key] makes sure each one is sent only once. */
data class Notice(val key: String, val title: String, val text: String)

/**
 * Decides which reminders are due. Pure logic (no Android), so it can be reasoned about and tested.
 *
 * Inactivity warnings follow detraining research: 1–3 weeks off causes little or no loss of muscle
 * or strength, losses can begin after roughly 3–5 weeks, and "muscle memory" brings them back quickly.
 */
object Reminders {
    val QUIET_START: LocalTime = LocalTime.of(22, 0)
    val QUIET_END: LocalTime = LocalTime.of(7, 0)
    const val WINDOW_HOURS = 3L

    fun isTrainingDone(date: LocalDate, plans: Map<String, DayPlan>, logs: Map<String, Map<String, List<SetLog>>>): Boolean =
        plans[date.toString()]?.done == true || !logs[date.toString()].isNullOrEmpty()

    /** Most recent day with a completed session or logged sets, on or before [today]. */
    fun lastActive(today: LocalDate, plans: Map<String, DayPlan>, logs: Map<String, Map<String, List<SetLog>>>): LocalDate? {
        val doneDays = plans.filterValues { it.done }.keys + logs.filterValues { it.isNotEmpty() }.keys
        return doneDays.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.filter { it <= today }.maxOrNull()
    }

    fun due(
        now: LocalDateTime,
        settings: Settings,
        plans: Map<String, DayPlan>,
        logs: Map<String, Map<String, List<SetLog>>>,
        weights: Map<String, Double>,
        alreadySent: (String) -> Boolean,
    ): List<Notice> {
        if (!settings.notificationsEnabled) return emptyList()
        val time = now.toLocalTime()
        if (time >= QUIET_START || time < QUIET_END) return emptyList()
        val today = now.toLocalDate()
        val out = mutableListOf<Notice>()

        val plan = plans[today.toString()]
        val type = plan?.let { TrainingType.of(it.type) }
        val trainingDay = type != null && type != TrainingType.REST
        val done = isTrainingDone(today, plans, logs)
        val reminderAt = LocalTime.of(settings.reminderHour.coerceIn(0, 23), settings.reminderMinute.coerceIn(0, 59))
        val where = if (plan?.location == "HOME" || settings.homeOnly) "at home" else "at the gym"
        // Back off when someone is clearly away: no "still waiting" nudges after 4 inactive days,
        // and no daily reminders after 2 weeks (only the losing-gains warnings remain).
        val inactiveDays = lastActive(today, plans, logs)?.let { ChronoUnit.DAYS.between(it, today) } ?: 0L

        // 1) Training-day reminder at the chosen time.
        if (settings.notifyWorkout && trainingDay && !done && time >= reminderAt && inactiveDays < 14) {
            val key = "workout_$today"
            if (!alreadySent(key)) out += Notice(
                key, "Today: ${type!!.label} $where",
                "${type.description}. Your workout is ready, tap to open it.",
            )
        }

        // 2) "Window closing": the session is still not done a few hours later.
        val windowAt = minOf(reminderAt.plusHours(WINDOW_HOURS), LocalTime.of(21, 0))
        if (settings.notifyWindow && trainingDay && !done && time >= windowAt && windowAt > reminderAt && inactiveDays < 4) {
            val key = "window_$today"
            if (!alreadySent(key)) out += Notice(
                key, "Your ${type!!.label} session is still waiting",
                "There's still time today. Short on time? Do just the main lifts (about 20 minutes) to keep your week on track.",
            )
        }

        // 3) Inactivity / detraining warnings: only the highest new threshold, once per break.
        if (settings.notifyInactive) {
            val last = lastActive(today, plans, logs)
            if (last != null) {
                val days = ChronoUnit.DAYS.between(last, today)
                val missed = (1 until days).count { i ->
                    val p = plans[last.plusDays(i).toString()]
                    p != null && TrainingType.of(p.type) != TrainingType.REST
                }
                val threshold = THRESHOLDS.lastOrNull { days >= it.days }
                if (threshold != null && (missed > 0 || threshold.days >= 7)) {
                    val key = "inactive_${threshold.days}_$last"
                    if (!alreadySent(key)) out += Notice(key, threshold.title(days), threshold.text(missed))
                }
            }
        }

        // 4) Weigh-in reminder on Monday and Thursday mornings.
        if (settings.notifyWeighIn && today.dayOfWeek.value in setOf(1, 4) && time < LocalTime.of(11, 0) &&
            weights[today.toString()] == null
        ) {
            val key = "weighin_$today"
            if (!alreadySent(key)) out += Notice(
                key, "Weigh-in day",
                "Step on the scale after the bathroom, before eating, and log it in Diet. It keeps your calories on target.",
            )
        }
        return out
    }

    private class Threshold(val days: Long, val title: (Long) -> String, val text: (Int) -> String)

    private val THRESHOLDS = listOf(
        Threshold(4, { d -> "$d days since your last workout" }) { missed ->
            "You've missed $missed planned session${if (missed == 1) "" else "s"}. Getting back today keeps your routine going."
        },
        Threshold(7, { _ -> "A week without training" }) { _ ->
            "No gains lost yet, but habits fade fast. Even a short session today counts."
        },
        Threshold(14, { _ -> "2 weeks off" }) { _ ->
            "You're still in the safe window: studies show little or no loss of muscle or strength yet. Train this week to keep it that way."
        },
        Threshold(21, { _ -> "3 weeks off: your gains are at risk" }) { _ ->
            "Strength can start dropping after about 3–5 weeks without training. A light session now protects what you've built."
        },
        Threshold(35, { d -> "${d / 7} weeks without training" }) { _ ->
            "Some strength and size has probably faded, but muscle memory brings it back quickly. Restart at Light intensity and build up."
        },
    )
}
