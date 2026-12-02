package com.mefit.app.domain

import com.mefit.app.data.Exercise
import com.mefit.app.data.Goal
import com.mefit.app.data.Intensity
import com.mefit.app.data.Level
import com.mefit.app.data.SetLog
import kotlin.math.roundToInt

/**
 * Evidence-based programming rules.
 *
 * Strength needs progressive overload on the same lifts: heavier loads (roughly 80%+ of max, i.e. a
 * weight you can lift only a few more times), multi-joint lifts early in the session, at least twice
 * a week, and a gradual increase in weight or reps over time (ACSM position stands 2009 and 2026).
 * Sets are prescribed by reps in reserve (RIR): how many more good reps you could have done.
 */

/** A main lift slot: movement pattern with candidates in order of preference (dataset ids). */
enum class Pattern(val label: String, val candidates: List<String>) {
    SQUAT(
        "Squat",
        listOf(
            "Barbell_Squat", "Barbell_Full_Squat", "Hack_Squat", "Leg_Press", "Smith_Machine_Squat",
            "Goblet_Squat", "Split_Squat_with_Dumbbells", "Dumbbell_Lunges", "Bodyweight_Walking_Lunge", "Bodyweight_Squat",
        ),
    ),
    HINGE(
        "Hip hinge",
        listOf(
            "Romanian_Deadlift", "Barbell_Deadlift", "Stiff-Legged_Dumbbell_Deadlift", "Kettlebell_One-Legged_Deadlift",
            "Barbell_Hip_Thrust", "Single_Leg_Glute_Bridge",
        ),
    ),
    H_PUSH(
        "Horizontal press",
        listOf(
            "Barbell_Bench_Press_-_Medium_Grip", "Dumbbell_Bench_Press", "Machine_Bench_Press", "Leverage_Chest_Press",
            "Dumbbell_Floor_Press", "Push-Ups_With_Feet_Elevated", "Pushups",
        ),
    ),
    V_PUSH(
        "Overhead press",
        listOf(
            "Standing_Military_Press", "Seated_Dumbbell_Press", "Machine_Shoulder_Military_Press",
            "Arnold_Dumbbell_Press", "Handstand_Push-Ups",
        ),
    ),
    H_PULL(
        "Row",
        listOf(
            "Bent_Over_Barbell_Row", "Seated_Cable_Rows", "One-Arm_Dumbbell_Row", "Bent_Over_Two-Dumbbell_Row",
            "Two-Arm_Kettlebell_Row", "Inverted_Row",
        ),
    ),
    V_PULL("Vertical pull", listOf("Pullups", "Wide-Grip_Lat_Pulldown", "Chin-Up")),
}

/** Main lifts that open each session type (big multi-joint lifts first, per ACSM ordering advice). */
fun mainPatterns(type: TrainingType): List<Pattern> = when (type) {
    TrainingType.PUSH -> listOf(Pattern.H_PUSH, Pattern.V_PUSH)
    TrainingType.PULL -> listOf(Pattern.V_PULL, Pattern.H_PULL)
    TrainingType.LEGS, TrainingType.LOWER -> listOf(Pattern.SQUAT, Pattern.HINGE)
    TrainingType.UPPER -> listOf(Pattern.H_PUSH, Pattern.H_PULL, Pattern.V_PUSH)
    TrainingType.FULL_BODY -> listOf(Pattern.SQUAT, Pattern.H_PUSH, Pattern.H_PULL)
    else -> emptyList()
}

val MAIN_LIFT_IDS: Set<String> = Pattern.entries.flatMap { it.candidates }.toSet()

data class Prescription(
    val sets: Int,
    val repLow: Int,
    val repHigh: Int,
    val rest: String,
    /** How hard: shown as e.g. "Heavy · stop with 1–2 reps left". */
    val effort: String,
    val isMain: Boolean = false,
    /** Display override for holds and cardio, e.g. "30–45 s hold". */
    val repsText: String? = null,
    val deload: Boolean = false,
) {
    val reps: String get() = repsText ?: if (repLow == repHigh) "$repLow" else "$repLow–$repHigh"
    val setsText: String get() = "$sets"
}

object Programming {
    /** Beginners need less volume to progress; advanced lifters need a bit more. */
    private fun setsFor(level: Level, base: Int): Int = when (level) {
        Level.BEGINNER -> (base - 1).coerceAtLeast(2)
        Level.INTERMEDIATE -> base
        Level.EXPERT -> base + 1
    }

    fun prescribe(
        ex: Exercise,
        goal: Goal,
        level: Level,
        isMain: Boolean,
        phase: Phase = Phase.NONE,
        intensity: Intensity = Intensity.HARD,
    ): Prescription {
        val base = applyIntensity(basePrescription(ex, goal, level, isMain), ex, goal, intensity)
        if (!phase.enabled || base.repsText != null) return base
        return when {
            phase.deload -> base.copy(
                sets = ((base.sets + 1) / 2).coerceAtLeast(1),
                effort = "Deload · about 10% lighter, stop with 3–4 reps left",
                deload = true,
            )
            phase.extraSets > 0 -> base.copy(sets = (base.sets + phase.extraSets).coerceAtMost(Cycle.MAX_SETS))
            else -> base
        }
    }

    private val FREE_WEIGHT = setOf("barbell", "dumbbell", "kettlebells", "e-z curl bar", "body only")

    /** Adjusts effort (reps in reserve), sets and rest for the chosen intensity. HARD leaves [p] unchanged. */
    private fun applyIntensity(p: Prescription, ex: Exercise, goal: Goal, intensity: Intensity): Prescription {
        if (intensity == Intensity.HARD) return p
        return when (ex.category) {
            "stretching" -> if (intensity == Intensity.MAX) p.copy(effort = "Deeper · ease further into the stretch, never painful") else p
            "cardio" -> when (intensity) {
                Intensity.LIGHT -> p.copy(effort = "Easy · you can talk in full sentences", repsText = "10–20 min")
                Intensity.MODERATE -> p
                else -> p.copy(effort = "Intervals · 30 s hard, 90 s easy", repsText = "8–10 rounds")
            }
            "plyometrics" -> when (intensity) {
                Intensity.LIGHT -> p.copy(sets = (p.sets - 1).coerceAtLeast(1), effort = "Controlled · soft landings, about half effort")
                Intensity.MODERATE -> p.copy(effort = "Controlled power · stop well before you slow down")
                else -> p.copy(rest = "2 min", effort = "Max effort · every rep as high or far as possible, full rest")
            }
            else -> {
                val strengthMain = goal == Goal.STRENGTH && p.isMain
                val endurance = goal == Goal.ENDURANCE
                when (intensity) {
                    Intensity.LIGHT -> p.copy(
                        sets = (p.sets - 1).coerceAtLeast(1),
                        effort = "Light · stop with ${if (endurance) "4–5" else "3–4"} reps left" +
                            if (strengthMain) " (≈70–75% of max)" else "",
                    )
                    Intensity.MODERATE -> p.copy(
                        effort = "Moderate · stop with ${if (endurance) "3–4" else "2–3"} reps left" +
                            if (strengthMain) " (≈75–80% of max)" else "",
                    )
                    else -> when {
                        strengthMain -> p.copy(
                            rest = "3 min",
                            effort = "Max · stop with 1 rep left (≈85–90%+ of max). Use safety bars or a spotter",
                        )
                        p.isMain || ex.equipment in FREE_WEIGHT ->
                            p.copy(effort = "Max · stop with 1 rep left; never grind a free-weight rep with bad form")
                        else -> p.copy(effort = "Max · last set to failure, other sets 1 rep left")
                    }
                }
            }
        }
    }

    private fun basePrescription(ex: Exercise, goal: Goal, level: Level, isMain: Boolean): Prescription {
        when (ex.category) {
            "stretching" -> return Prescription(2, 1, 1, "15 s", "Easy · gentle stretch, no pain", repsText = "30–45 s hold")
            "cardio" -> return Prescription(1, 1, 1, "—", "Moderate · you can still talk in short sentences", repsText = "10–15 min")
            "plyometrics" -> return Prescription(3, 5, 8, "60–90 s", "Explosive · stop before you slow down")
        }
        val bodyweight = ex.equipment == "body only"
        return when (goal) {
            Goal.STRENGTH -> if (isMain) {
                Prescription(setsFor(level, 4), 3, 6, "2–3 min", "Heavy · stop with 1–2 reps left (≈80–90% of max)", true)
            } else {
                Prescription(setsFor(level, 3), 6, 10, "90 s", "Hard · stop with 2 reps left")
            }
            Goal.MUSCLE -> when {
                isMain -> Prescription(setsFor(level, 4), 6, 10, "2 min", "Hard · stop with 1–2 reps left", true)
                ex.mechanic == "compound" -> Prescription(setsFor(level, 3), 8, 12, "90 s", "Hard · stop with 1–2 reps left")
                else -> Prescription(setsFor(level, 3), 10, 15, "60 s", "Hard · stop with 1–3 reps left")
            }
            Goal.ENDURANCE -> Prescription(
                setsFor(level, 3), if (bodyweight) 12 else 12, 20, "45 s", "Moderate · stop with 2–4 reps left", isMain,
            )
        }
    }
}

/** What to do next time, based on the last logged session (double progression). */
object Progression {
    private val LOWER_BODY = setOf("quadriceps", "hamstrings", "glutes", "calves", "lower back", "adductors", "abductors")

    /** Smallest sensible jump in load for this exercise, in kg. */
    fun increment(ex: Exercise): Double {
        val lower = ex.primaryMuscles.any { it in LOWER_BODY }
        return when (ex.equipment) {
            "dumbbell", "kettlebells" -> 2.0
            "barbell", "e-z curl bar", "machine", "cable" -> if (lower) 5.0 else 2.5
            else -> 0.0
        }
    }

    data class Advice(val headline: String, val suggestedWeight: Double?)

    fun advise(ex: Exercise, rx: Prescription, last: List<SetLog>?): Advice {
        if (rx.repsText != null) return Advice("Log it to keep track.", null)
        if (last.isNullOrEmpty()) {
            return Advice(
                "First time: warm up, then find a weight you can lift ${rx.repHigh} times with the effort shown. Log it.",
                null,
            )
        }
        val weight = last.maxOf { it.weight }
        if (rx.deload) {
            val inc = increment(ex)
            if (weight <= 0.0) return Advice("Deload week: do about half your usual reps and keep it easy.", 0.0)
            val light = if (inc > 0) Math.round(weight * 0.9 / inc) * inc else weight * 0.9
            return Advice("Deload week: use about ${fmt(light)} kg (≈90% of last time) and stop well before failure.", light)
        }
        val allTop = last.all { it.reps >= rx.repHigh }
        val missed = last.any { it.reps < rx.repLow }
        val inc = increment(ex)
        return when {
            weight <= 0.0 && allTop ->
                Advice("You hit ${rx.repHigh}+ reps on every set: move to a harder variation or add load (e.g. a backpack).", 0.0)
            weight <= 0.0 -> Advice("Aim for 1 more rep per set than last time.", 0.0)
            allTop && inc > 0 -> Advice("All sets hit ${rx.repHigh} reps: go up to ${fmt(weight + inc)} kg and aim for ${rx.repLow}+ reps.", weight + inc)
            missed -> Advice("Some sets fell below ${rx.repLow} reps: stay at ${fmt(weight)} kg (drop ~10% if form broke down).", weight)
            else -> Advice("Stay at ${fmt(weight)} kg and add a rep to each set until you reach ${rx.repHigh}.", weight)
        }
    }

    fun fmt(kg: Double): String = if (kg % 1.0 == 0.0) kg.roundToInt().toString() else "%.1f".format(kg)

    fun summary(sets: List<SetLog>): String {
        if (sets.isEmpty()) return ""
        val w = sets.map { it.weight }.distinct()
        val reps = sets.joinToString("/") { it.reps.toString() }
        return if (w.size == 1) {
            if (w[0] <= 0.0) "${sets.size} sets · $reps reps" else "${fmt(w[0])} kg × $reps"
        } else sets.joinToString(", ") { "${fmt(it.weight)}×${it.reps}" }
    }
}
