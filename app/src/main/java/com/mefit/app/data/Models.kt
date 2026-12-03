package com.mefit.app.data

import kotlinx.serialization.Serializable

/** One exercise from the open-source free-exercise-db dataset (public domain, Unlicense). */
@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val level: String? = null,
    val mechanic: String? = null,
    val force: String? = null,
    val equipment: String? = null,
    val category: String? = null,
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    val images: List<String> = emptyList(),
) {
    val imageUrls: List<String>
        get() = images.map { IMAGE_BASE + it }

    val equipmentLabel: String
        get() = equipment?.replaceFirstChar { it.uppercase() } ?: "Other / none"

    val isMachine: Boolean
        get() = equipment == "machine" || equipment == "cable"

    companion object {
        const val IMAGE_BASE =
            "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"
    }
}

enum class Location(val label: String) { GYM("Gym"), HOME("Home") }

enum class Goal(val label: String, val blurb: String) {
    STRENGTH("Strength", "Heavy main lifts for 3–6 reps, 2–3 min rests, add weight as soon as you hit the top reps"),
    MUSCLE("Build muscle", "6–12 reps taken close to failure (1–2 reps left), moderate rests"),
    ENDURANCE("Endurance & tone", "Lighter loads for 12–20 reps with short rests"),
}

/** How hard each set is pushed, i.e. how many reps you leave "in the tank". HARD is the default programming. */
/** How hard each set is pushed. HARD is the default programming. */
enum class Intensity(val label: String, val blurb: String) {
    LIGHT("Light", "Stop with 2–3 reps left. Still challenging; for busy weeks, coming back from a break or learning form."),
    MODERATE("Moderate", "Stop with 1–2 reps left on every set. Solid, steady progress."),
    HARD("Hard", "1 rep left, and the last set of each exercise to failure (machines, cables, isolation, bodyweight). One extra set on accessories."),
    MAX("Max", "Every set to failure where it's safe, drop sets on isolation and machine moves, +1 set on everything, short rests and HIIT cardio. Heavy barbell lifts stop 0–1 rep short unless you have safety bars or a spotter."),
}

enum class Level(val label: String, val rank: Int) {
    BEGINNER("Beginner", 0), INTERMEDIATE("Intermediate", 1), EXPERT("Expert", 2);

    companion object {
        fun rankOf(datasetLevel: String?): Int = when (datasetLevel) {
            "intermediate" -> 1
            "expert" -> 2
            else -> 0
        }
    }
}

/**
 * Everything MeFit can ask "do you have this?" about. Free-weight keys match the dataset's
 * `equipment` field; machine keys are station names (see domain.stationFor).
 */
data class EquipmentItem(val key: String, val label: String)

object EquipmentCatalog {
    const val OTHER_MACHINES = "Other machines"
    const val PULL_UP_BAR = "pull-up bar"
    const val BENCH = "bench"
    const val ADJUSTABLE_BENCH = "adjustable bench"
    const val SQUAT_RACK = "squat rack"
    const val DIP_BARS = "dip bars"
    const val JUMP_ROPE = "jump rope"
    const val PARTNER = "partner"
    const val BICYCLE = "bicycle"
    const val SKATES = "skates"

    val FREE_WEIGHTS = listOf(
        EquipmentItem("dumbbell", "Dumbbells"),
        EquipmentItem("barbell", "Barbell & plates"),
        EquipmentItem("e-z curl bar", "EZ curl bar"),
        EquipmentItem("kettlebells", "Kettlebells"),
        EquipmentItem("medicine ball", "Medicine ball"),
    )
    val BENCHES_AND_BARS = listOf(
        EquipmentItem(BENCH, "Flat bench / sturdy box"),
        EquipmentItem(ADJUSTABLE_BENCH, "Incline/decline bench"),
        EquipmentItem(SQUAT_RACK, "Squat / power rack"),
        EquipmentItem(PULL_UP_BAR, "Pull-up bar"),
        EquipmentItem(DIP_BARS, "Dip bars"),
    )
    val ACCESSORIES = listOf(
        EquipmentItem("bands", "Resistance bands"),
        EquipmentItem(JUMP_ROPE, "Jump rope"),
        EquipmentItem("exercise ball", "Exercise ball"),
        EquipmentItem("foam roll", "Foam roller"),
        EquipmentItem(BICYCLE, "Bicycle"),
        EquipmentItem(SKATES, "Inline skates"),
        EquipmentItem(PARTNER, "Training partner"),
    )
    val MACHINES = listOf(
        "Cable station", "Lat pulldown", "Seated cable row", "Smith machine", "Leg press",
        "Hack squat machine", "Leg curl machine", "Leg extension machine", "Calf raise machine",
        "Pec deck", "Plate-loaded lever machine", "Dip machine", "Hip abductor / adductor",
        "Treadmill", "Stationary bike", "Rowing machine", "Elliptical", "Stair climber", OTHER_MACHINES,
    ).map { EquipmentItem(it, it) }

    /** Non-machine groups as shown on the equipment screen. */
    val GROUPS: List<Pair<String, List<EquipmentItem>>> = listOf(
        "Free weights" to FREE_WEIGHTS,
        "Benches, racks & bars" to BENCHES_AND_BARS,
        "Accessories & other" to ACCESSORIES,
    )

    private val ALL_ITEMS = FREE_WEIGHTS + BENCHES_AND_BARS + ACCESSORIES + MACHINES
    val ALL_KEYS: Set<String> = ALL_ITEMS.map { it.key }.toSet()
    val MACHINE_KEYS: Set<String> = MACHINES.map { it.key }.toSet()

    /** A typical commercial gym: everything except things a gym doesn't hand you. */
    val GYM_DEFAULT: Set<String> = ALL_KEYS - setOf(PARTNER, BICYCLE, SKATES)
    val DEFAULT_HOME: Set<String> = setOf("dumbbell", "bands")

    /** One-tap setups for people training at home. */
    val HOME_PRESETS: List<Pair<String, Set<String>>> = listOf(
        "Bodyweight only" to emptySet(),
        "Basic kit" to setOf("dumbbell", "bands"),
        "Full home gym" to setOf(
            "dumbbell", "barbell", "kettlebells", BENCH, ADJUSTABLE_BENCH, SQUAT_RACK, PULL_UP_BAR,
            "bands", JUMP_ROPE, "exercise ball", "medicine ball", "foam roll",
        ),
    )

    /** Bump when new equipment is added so existing gym setups gain it (see LocalStore). */
    const val CATALOG_VERSION = 3

    fun label(key: String): String = ALL_ITEMS.firstOrNull { it.key == key }?.label ?: key
}

/** A repeating weekly schedule: [template] index into WEEK_TEMPLATES, filled up to [filledUntil]. */
@Serializable
data class AutoPlan(val template: Int, val startMonday: String, val filledUntil: String)

@Serializable
data class DayPlan(
    val type: String,             // TrainingType.name
    val location: String = Location.GYM.name,
    val done: Boolean = false,
    val note: String = "",
    val shuffle: Int = 0,         // bumps the generator seed when the user asks for a new workout
    val exercises: List<String>? = null, // user-edited exercise ids for this day; null = auto-generated
)

enum class Sex(val label: String) { MALE("Male"), FEMALE("Female") }

enum class Activity(val label: String, val factor: Double) {
    SEDENTARY("Sedentary (desk job, little exercise)", 1.2),
    LIGHT("Light (1–3 workouts/week)", 1.375),
    MODERATE("Moderate (3–5 workouts/week)", 1.55),
    HIGH("High (6–7 workouts/week)", 1.725),
    ATHLETE("Very high (physical job + training)", 1.9),
}

enum class BodyGoal(val label: String) { LOSE("Lose fat"), MAINTAIN("Maintain"), GAIN("Gain muscle") }

@Serializable
data class Settings(
    val name: String = "",
    val level: String = Level.BEGINNER.name,
    val goal: String = Goal.MUSCLE.name,
    val intensity: String = Intensity.HARD.name,
    val homeEquipment: Set<String> = EquipmentCatalog.DEFAULT_HOME,
    val gymEquipment: Set<String> = EquipmentCatalog.GYM_DEFAULT,
    val equipmentReviewed: Boolean = false,
    val homeOnly: Boolean = false,
    val catalogVersion: Int = 1,
    val sex: String = Sex.MALE.name,
    val age: Int = 28,
    val heightCm: Int = 175,
    val weightKg: Double = 75.0,
    val activity: String = Activity.MODERATE.name,
    val bodyGoal: String = BodyGoal.MAINTAIN.name,
    val dietPlanId: String = "balanced",
    val favoriteRecipes: Set<String> = emptySet(),
    // Training progression
    val volumeCycles: Boolean = true,
    val cycleStart: String? = null,          // Monday the 6-week cycles count from
    val autoPlan: AutoPlan? = null,          // weekly schedule that keeps repeating
    val levelSince: String? = null,          // when the current level was set
    val levelPromptSnoozedUntil: String? = null,
    // Notifications
    val notificationsEnabled: Boolean = false,
    val reminderHour: Int = 17,
    val reminderMinute: Int = 0,
    val notifyWorkout: Boolean = true,       // reminder on training days
    val notifyWindow: Boolean = true,        // "still waiting" nudge later the same day
    val notifyInactive: Boolean = true,      // warnings after days without training
    val notifyWeighIn: Boolean = false,      // Monday & Thursday morning weigh-in
    // Body weight & calories
    val calorieAdjust: Int = 0,              // kcal added to the calculated target after weight check-ins
    val lastCalorieCheck: String? = null,
) {
    val levelEnum get() = runCatching { Level.valueOf(level) }.getOrDefault(Level.BEGINNER)
    val goalEnum get() = runCatching { Goal.valueOf(goal) }.getOrDefault(Goal.MUSCLE)
    val intensityEnum get() = runCatching { Intensity.valueOf(intensity) }.getOrDefault(Intensity.HARD)
    val sexEnum get() = runCatching { Sex.valueOf(sex) }.getOrDefault(Sex.MALE)
    val activityEnum get() = runCatching { Activity.valueOf(activity) }.getOrDefault(Activity.MODERATE)
    val bodyGoalEnum get() = runCatching { BodyGoal.valueOf(bodyGoal) }.getOrDefault(BodyGoal.MAINTAIN)

    fun equipmentFor(location: Location): Set<String> =
        if (location == Location.GYM && !homeOnly) gymEquipment else homeEquipment
}

/** A MeFit recipe. Nutrition is per serving, calculated from USDA FoodData Central (SR Legacy). */
@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val meal: String,           // breakfast, pre-workout, post-workout, lunch, dinner, snack
    val minutes: Int,
    val servings: Int,
    val tags: List<String> = emptyList(),
    val blurb: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val kcal: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
)

@Serializable
data class RecipeIngredient(val label: String, val grams: Int, val usda: String)

/** One logged set: [weight] in kg (0 = bodyweight) and completed [reps]. */
@Serializable
data class SetLog(val weight: Double, val reps: Int)

/** A protein-rich food per typical portion (USDA SR Legacy values). */
@Serializable
data class ProteinFood(
    val id: String,
    val name: String,
    val portion: String,
    val grams: Int,
    val kind: String,       // animal, plant, supplement
    val budget: Boolean,
    val protein: Double,
    val kcal: Int,
    val usda: String,
)
