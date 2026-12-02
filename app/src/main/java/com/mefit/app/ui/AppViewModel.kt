package com.mefit.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mefit.app.data.DayPlan
import com.mefit.app.data.Exercise
import com.mefit.app.data.ExerciseRepository
import com.mefit.app.data.LocalStore
import com.mefit.app.data.ProteinFood
import com.mefit.app.data.ProteinFoodRepository
import com.mefit.app.data.Recipe
import com.mefit.app.data.RecipeRepository
import com.mefit.app.data.SetLog
import com.mefit.app.data.Location
import com.mefit.app.data.Settings
import com.mefit.app.data.AutoPlan
import com.mefit.app.data.Level
import com.mefit.app.domain.Cycle
import com.mefit.app.domain.LevelUp
import com.mefit.app.domain.LevelUpSuggestion
import com.mefit.app.domain.Phase
import com.mefit.app.domain.TrainingType
import com.mefit.app.domain.WeightCheck
import com.mefit.app.domain.WeightTrend
import com.mefit.app.domain.WEEK_TEMPLATES
import com.mefit.app.domain.Workout
import com.mefit.app.domain.WorkoutGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ExerciseRepository(app)
    private val recipeRepo = RecipeRepository(app)
    private val proteinRepo = ProteinFoodRepository(app)
    private val store = LocalStore(app)

    private val _exercises = MutableStateFlow<List<Exercise>>(emptyList())
    val exercises: StateFlow<List<Exercise>> = _exercises.asStateFlow()
    private var byId: Map<String, Exercise> = emptyMap()

    private val _recipes = MutableStateFlow<List<Recipe>>(emptyList())
    val recipes: StateFlow<List<Recipe>> = _recipes.asStateFlow()

    private val _proteinFoods = MutableStateFlow<List<ProteinFood>>(emptyList())
    val proteinFoods: StateFlow<List<ProteinFood>> = _proteinFoods.asStateFlow()

    private val _plans = MutableStateFlow(store.loadPlans())
    val plans: StateFlow<Map<String, DayPlan>> = _plans.asStateFlow()

    private val _logs = MutableStateFlow(store.loadLogs())
    val logs: StateFlow<Map<String, Map<String, List<SetLog>>>> = _logs.asStateFlow()

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _weights = MutableStateFlow(store.loadWeights())
    val weights: StateFlow<Map<String, Double>> = _weights.asStateFlow()

    init {
        // First run of this version: anchor the volume cycle and the level clock.
        val today = LocalDate.now()
        updateSettings {
            it.copy(
                cycleStart = it.cycleStart ?: Cycle.mondayOf(today).toString(),
                levelSince = it.levelSince ?: today.toString(),
            )
        }
        extendAutoPlan()
        viewModelScope.launch {
            val list = repo.load()
            byId = list.associateBy { it.id }
            _exercises.value = list
        }
        viewModelScope.launch { _recipes.value = recipeRepo.load() }
        viewModelScope.launch { _proteinFoods.value = proteinRepo.load() }
    }

    fun exercise(id: String): Exercise? = byId[id]

    fun logFor(date: LocalDate, exerciseId: String): List<SetLog> =
        _logs.value[date.toString()]?.get(exerciseId).orEmpty()

    fun saveLog(date: LocalDate, exerciseId: String, sets: List<SetLog>) {
        _logs.update { all ->
            val day = all[date.toString()].orEmpty().toMutableMap()
            if (sets.isEmpty()) day.remove(exerciseId) else day[exerciseId] = sets
            val next = all.toMutableMap()
            if (day.isEmpty()) next.remove(date.toString()) else next[date.toString()] = day
            next
        }
        store.saveLogs(_logs.value)
    }

    /** Past sessions for an exercise, newest first, optionally only before [before]. */
    fun history(exerciseId: String, before: LocalDate? = null): List<Pair<LocalDate, List<SetLog>>> =
        _logs.value.mapNotNull { (d, day) -> day[exerciseId]?.let { LocalDate.parse(d) to it } }
            .filter { before == null || it.first < before }
            .sortedByDescending { it.first }

    fun recipe(id: String): Recipe? = _recipes.value.firstOrNull { it.id == id }

    fun toggleFavorite(id: String) = updateSettings {
        it.copy(favoriteRecipes = if (id in it.favoriteRecipes) it.favoriteRecipes - id else it.favoriteRecipes + id)
    }

    fun planFor(date: LocalDate): DayPlan? = _plans.value[date.toString()]

    fun setPlan(date: LocalDate, plan: DayPlan?) {
        _plans.update { current ->
            val next = current.toMutableMap()
            if (plan == null) next.remove(date.toString()) else next[date.toString()] = plan
            next
        }
        store.savePlans(_plans.value)
    }

    fun toggleDone(date: LocalDate) {
        val p = planFor(date) ?: return
        setPlan(date, p.copy(done = !p.done))
    }

    fun shuffle(date: LocalDate) {
        val p = planFor(date) ?: return
        setPlan(date, p.copy(shuffle = p.shuffle + 1, exercises = null))
    }

    private fun templateDay(templateIndex: Int, date: LocalDate): DayPlan? {
        val template = WEEK_TEMPLATES.getOrNull(templateIndex) ?: return null
        val (type, loc) = template.days[date.dayOfWeek.value - 1]
        val where = if (_settings.value.homeOnly) Location.HOME else loc
        return DayPlan(type.name, where.name)
    }

    /**
     * Fills [weeks] weeks starting from the Monday of [from]'s week; keeps days already marked done.
     * With [repeat], the schedule keeps extending itself (see [extendAutoPlan]).
     */
    fun applyTemplate(templateIndex: Int, from: LocalDate, weeks: Int, repeat: Boolean = false) {
        if (WEEK_TEMPLATES.getOrNull(templateIndex) == null) return
        val monday = Cycle.mondayOf(from)
        val last = monday.plusDays(weeks * 7L - 1)
        _plans.update { current ->
            val next = current.toMutableMap()
            var d = monday
            while (d <= last) {
                if (next[d.toString()]?.done != true) templateDay(templateIndex, d)?.let { next[d.toString()] = it }
                d = d.plusDays(1)
            }
            next
        }
        store.savePlans(_plans.value)
        updateSettings {
            it.copy(autoPlan = if (repeat) AutoPlan(templateIndex, monday.toString(), last.toString()) else null)
        }
        extendAutoPlan()
    }

    /** Keeps a repeating schedule filled 6 weeks ahead. Days you removed inside the filled range stay empty. */
    fun extendAutoPlan(today: LocalDate = LocalDate.now()) {
        val ap = _settings.value.autoPlan ?: return
        val horizon = today.plusWeeks(6)
        var d = LocalDate.parse(ap.filledUntil).plusDays(1)
        if (d > horizon) return
        _plans.update { current ->
            val next = current.toMutableMap()
            while (d <= horizon) {
                if (next[d.toString()] == null) templateDay(ap.template, d)?.let { next[d.toString()] = it }
                d = d.plusDays(1)
            }
            next
        }
        store.savePlans(_plans.value)
        updateSettings { it.copy(autoPlan = ap.copy(filledUntil = horizon.toString())) }
    }

    fun stopAutoPlan() = updateSettings { it.copy(autoPlan = null) }

    // ---------- Volume cycle ----------
    fun phaseFor(date: LocalDate): Phase = Cycle.phase(date, _settings.value)

    fun restartCycle() = updateSettings { it.copy(cycleStart = Cycle.mondayOf(LocalDate.now()).toString()) }

    /** Planned workouts for the Monday–Sunday week containing [date]. */
    fun weekWorkouts(date: LocalDate): List<Workout> {
        val monday = Cycle.mondayOf(date)
        return (0..6).mapNotNull { i ->
            val d = monday.plusDays(i.toLong())
            planFor(d)?.takeIf { TrainingType.of(it.type) != TrainingType.REST }?.let { workoutFor(d, it) }
        }
    }

    // ---------- Level-up ----------
    fun levelUpSuggestion(today: LocalDate = LocalDate.now()): LevelUpSuggestion? =
        LevelUp.evaluate(_settings.value, _logs.value, today) { id -> byId[id]?.name ?: id.replace('_', ' ') }

    fun acceptLevelUp(next: Level) = updateSettings { it.copy(level = next.name) }

    fun snoozeLevelUp() = updateSettings {
        it.copy(levelPromptSnoozedUntil = LocalDate.now().plusWeeks(2).toString())
    }

    // ---------- Body weight ----------
    fun logWeight(date: LocalDate, kg: Double?) {
        _weights.update { all ->
            val next = all.toMutableMap()
            if (kg == null) next.remove(date.toString()) else next[date.toString()] = kg
            next
        }
        store.saveWeights(_weights.value)
        // Keep the profile weight (used for diet targets) at the recent average.
        val recent = _weights.value.filterKeys { LocalDate.parse(it) >= date.minusDays(6) }.values
        if (recent.isNotEmpty()) {
            val avg = Math.round(recent.average() * 10) / 10.0
            updateSettings { it.copy(weightKg = avg) }
        }
    }

    fun weightCheck(today: LocalDate = LocalDate.now()): WeightCheck? =
        WeightTrend.check(_weights.value.mapKeys { LocalDate.parse(it.key) }, _settings.value.bodyGoalEnum, today)

    fun applyCalorieNudge(kcal: Int) = updateSettings {
        it.copy(
            calorieAdjust = (it.calorieAdjust + kcal).coerceIn(-750, 750),
            lastCalorieCheck = LocalDate.now().toString(),
        )
    }

    fun dismissCalorieNudge() = updateSettings { it.copy(lastCalorieCheck = LocalDate.now().toString()) }

    fun resetCalorieAdjust() = updateSettings { it.copy(calorieAdjust = 0) }

    fun clearMonth(anyDayInMonth: LocalDate) {
        _plans.update { current ->
            current.filterKeys {
                val d = LocalDate.parse(it)
                !(d.year == anyDayInMonth.year && d.month == anyDayInMonth.month)
            }
        }
        store.savePlans(_plans.value)
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        val before = _settings.value
        _settings.update { old ->
            val new = transform(old)
            // Changing level restarts the level clock used for level-up suggestions.
            if (new.level != old.level) new.copy(levelSince = LocalDate.now().toString(), levelPromptSnoozedUntil = null)
            else new
        }
        if (_settings.value != before) store.saveSettings(_settings.value)
    }

    fun workoutFor(date: LocalDate, plan: DayPlan): Workout {
        val type = TrainingType.of(plan.type)
        val loc = locationOf(plan)
        val phase = phaseFor(date)
        plan.exercises?.let { ids ->
            return WorkoutGenerator.fromIds(byId, ids, type, loc, _settings.value, phase)
        }
        // Same accessories for a whole 6-week cycle so you can progress on them; "New mix" bumps plan.shuffle.
        val block = Cycle.phase(date, _settings.value).cycle.toLong()
        val seed = block * 1013 + type.ordinal * 7 + loc.ordinal * 17 + plan.shuffle * 101
        return WorkoutGenerator.generate(_exercises.value, type, loc, _settings.value, seed, phase)
    }

    /** Where this day actually happens: always home when the user has said they don't use a gym. */
    fun locationOf(plan: DayPlan): Location =
        if (_settings.value.homeOnly) Location.HOME
        else runCatching { Location.valueOf(plan.location) }.getOrDefault(Location.GYM)

    /** Edits a day's exercise list; the first edit freezes the auto-generated list so it can be changed. */
    private fun editExercises(date: LocalDate, transform: (List<String>) -> List<String>) {
        val plan = planFor(date) ?: return
        val current = plan.exercises ?: workoutFor(date, plan).items.map { it.exercise.id }
        setPlan(date, plan.copy(exercises = transform(current).distinct()))
    }

    fun removeExercise(date: LocalDate, id: String) = editExercises(date) { it - id }

    fun addExercise(date: LocalDate, id: String) = editExercises(date) { it + id }

    fun swapExercise(date: LocalDate, oldId: String, newId: String) =
        editExercises(date) { list -> list.map { if (it == oldId) newId else it } }

    fun moveExercise(date: LocalDate, id: String, delta: Int) = editExercises(date) { list ->
        val i = list.indexOf(id)
        val j = i + delta
        if (i < 0 || j !in list.indices) list
        else list.toMutableList().apply { add(j, removeAt(i)) }
    }

    fun resetExercises(date: LocalDate) {
        val plan = planFor(date) ?: return
        setPlan(date, plan.copy(exercises = null))
    }

    /** Alternatives for [id]: same main muscle and kind of exercise, doable with this day's equipment. */
    fun alternatives(date: LocalDate, id: String): List<Exercise> {
        val plan = planFor(date) ?: return emptyList()
        val ex = byId[id] ?: return emptyList()
        val loc = locationOf(plan)
        val inUse = workoutFor(date, plan).items.map { it.exercise.id }.toSet()
        val kind = kindOf(ex.category)
        return _exercises.value.filter { c ->
            c.id !in inUse && kindOf(c.category) == kind &&
                c.primaryMuscles.any { it in ex.primaryMuscles } &&
                WorkoutGenerator.fits(c, loc, _settings.value)
        }.sortedWith(
            compareByDescending<Exercise> { it.primaryMuscles.firstOrNull() == ex.primaryMuscles.firstOrNull() }
                .thenBy { it.name },
        )
    }

    /** Everything doable on this day's equipment, exercises for the session's muscles first. */
    fun addable(date: LocalDate): List<Exercise> {
        val plan = planFor(date) ?: return emptyList()
        val loc = locationOf(plan)
        val type = TrainingType.of(plan.type)
        val targets = WorkoutGenerator.targetMuscles(type)
        val cats = type.slots.flatMap { it.categories }.toSet()
        val inUse = workoutFor(date, plan).items.map { it.exercise.id }.toSet()
        return _exercises.value.filter { it.id !in inUse && WorkoutGenerator.fits(it, loc, _settings.value) }
            .sortedWith(
                compareByDescending<Exercise> {
                    (targets.isEmpty() || it.primaryMuscles.any { m -> m in targets }) && it.category in cats
                }.thenBy { it.name },
            )
    }

    /** How many exercises the user's equipment unlocks at [location]. */
    fun countAvailable(location: Location, settings: Settings): Int =
        _exercises.value.count { WorkoutGenerator.fits(it, location, settings) }

    private fun kindOf(category: String?): String = when (category) {
        "stretching" -> "stretch"
        "cardio", "plyometrics" -> "cardio"
        else -> "strength"
    }
}
