package com.mefit.app.domain

/** Weekly hard sets per muscle group (primary muscle = 1 set, secondary = ½ set). */
object Volume {
    /** Display groups and the dataset muscles they cover. */
    val GROUPS: List<Pair<String, Set<String>>> = listOf(
        "Chest" to setOf("chest"),
        "Back" to setOf("lats", "middle back", "traps"),
        "Shoulders" to setOf("shoulders"),
        "Biceps" to setOf("biceps"),
        "Triceps" to setOf("triceps"),
        "Quads" to setOf("quadriceps"),
        "Hamstrings" to setOf("hamstrings"),
        "Glutes" to setOf("glutes"),
        "Calves" to setOf("calves"),
        "Abs" to setOf("abdominals"),
    )

    /** At least ~10 hard sets per muscle per week is linked to better muscle growth (ACSM 2026). */
    const val LOW = 10
    const val HIGH = 20

    private val HARD = setOf("strength", "powerlifting", "olympic weightlifting", "strongman", "plyometrics")

    fun perMuscle(workouts: List<Workout>): List<Pair<String, Double>> {
        val totals = DoubleArray(GROUPS.size)
        workouts.flatMap { it.items }.forEach { item ->
            if (item.exercise.category !in HARD || item.prescription.repsText != null) return@forEach
            val sets = item.prescription.sets.toDouble()
            GROUPS.forEachIndexed { i, (_, muscles) ->
                when {
                    item.exercise.primaryMuscles.any { it in muscles } -> totals[i] += sets
                    item.exercise.secondaryMuscles.any { it in muscles } -> totals[i] += sets / 2
                }
            }
        }
        return GROUPS.mapIndexed { i, (name, _) -> name to totals[i] }
    }
}
