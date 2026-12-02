package com.mefit.app.domain

import com.mefit.app.data.BodyGoal
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Weekly body-weight trend and calorie nudges. */
data class WeightCheck(
    val currentAvg: Double,          // 7-day average, kg
    val previousAvg: Double?,        // 7-day average one week earlier
    val weeklyChangePct: Double?,    // % of body weight per week
    val targetLowPct: Double,
    val targetHighPct: Double,
    val suggestKcal: Int,            // 0 = on track
    val message: String,
)

object WeightTrend {
    fun targetRange(goal: BodyGoal): Pair<Double, Double> = when (goal) {
        BodyGoal.GAIN -> 0.25 to 0.5          // lean bulk
        BodyGoal.LOSE -> -1.0 to -0.5         // keeps muscle while cutting
        BodyGoal.MAINTAIN -> -0.25 to 0.25
    }

    private fun avg(weights: Map<LocalDate, Double>, from: LocalDate, to: LocalDate): Double? {
        val v = weights.filterKeys { it in from..to }.values
        return if (v.size >= 3) v.average() else null
    }

    /**
     * Compares the last 7 days' average with the 7 days before. Needs at least 3 weigh-ins in each week.
     * If the change is outside the goal's range, suggests ±150 kcal (±250 kcal if far off).
     */
    fun check(weights: Map<LocalDate, Double>, goal: BodyGoal, today: LocalDate): WeightCheck? {
        if (weights.isEmpty()) return null
        val (lo, hi) = targetRange(goal)
        val current = avg(weights, today.minusDays(6), today)
            ?: weights.maxByOrNull { it.key }!!.value.let {
                return WeightCheck(it, null, null, lo, hi, 0,
                    "Weigh yourself 3+ times a week (same time, after the bathroom, before eating) to see your trend.")
            }
        val previous = avg(weights, today.minusDays(13), today.minusDays(7))
            ?: return WeightCheck(current, null, null, lo, hi, 0,
                "Keep weighing in. After two weeks MeFit compares your weekly averages and adjusts calories if needed.")
        val pct = (current - previous) / previous * 100
        val (kcal, msg) = when {
            pct < lo -> {
                val far = pct < lo - 0.5
                val k = if (far) 250 else 150
                k to "You're ${if (pct < 0) "losing" else "gaining only"} ${"%.2f".format(kotlin.math.abs(pct))}% a week; " +
                    "your goal is ${fmtRange(lo, hi)}. Add about $k kcal a day."
            }
            pct > hi -> {
                val far = pct > hi + 0.5
                val k = if (far) -250 else -150
                k to "You're ${if (pct > 0) "gaining" else "losing only"} ${"%.2f".format(kotlin.math.abs(pct))}% a week; " +
                    "your goal is ${fmtRange(lo, hi)}. Eat about ${-k} kcal a day less."
            }
            else -> 0 to "On track: ${"%+.2f".format(pct)}% a week (goal ${fmtRange(lo, hi)}). Keep your calories as they are."
        }
        return WeightCheck(current, previous, pct, lo, hi, kcal, msg)
    }

    fun fmtRange(lo: Double, hi: Double): String = "${"%+.2f".format(lo)}% to ${"%+.2f".format(hi)}% per week"

    /** Suggestions are offered at most once a week. */
    fun canSuggest(lastCheck: String?, today: LocalDate): Boolean {
        val last = lastCheck?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return true
        return ChronoUnit.DAYS.between(last, today) >= 7
    }
}
