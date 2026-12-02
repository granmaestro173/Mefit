package com.mefit.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mefit.app.domain.Progression
import com.mefit.app.domain.WeightTrend
import com.mefit.app.ui.AppViewModel
import com.mefit.app.ui.components.Panel
import com.mefit.app.ui.components.SectionTitle
import com.mefit.app.ui.theme.Coral
import com.mefit.app.ui.theme.Lime
import com.mefit.app.ui.theme.Sky
import java.time.LocalDate

/** Body weight log, 7-day trend vs goal, and one-tap calorie nudges. */
@Composable
fun BodyWeightCard(vm: AppViewModel, modifier: Modifier = Modifier) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var input by rememberSaveable(weights[today.toString()]) {
        mutableStateOf(weights[today.toString()]?.let { Progression.fmt(it).replace(',', '.') } ?: "")
    }
    val check = vm.weightCheck(today)

    Column(modifier) {
        SectionTitle("Body weight")
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { v -> input = v.filter { it.isDigit() || it == '.' || it == ',' }.take(6) },
                        label = { Text("Today (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = {
                        input.replace(',', '.').toDoubleOrNull()?.takeIf { it in 30.0..300.0 }?.let { vm.logWeight(today, it) }
                    }) { Text("Save") }
                }

                if (check != null) {
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text("7-day average", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${"%.1f".format(check.currentAvg)} kg", style = MaterialTheme.typography.titleLarge)
                        }
                        check.weeklyChangePct?.let { pct ->
                            Column(Modifier.weight(1f)) {
                                Text("Weekly change", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val onTrack = pct in check.targetLowPct..check.targetHighPct
                                Text(
                                    "${"%+.2f".format(pct)}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (onTrack) Lime else Coral,
                                )
                            }
                        }
                    }
                    WeightChart(weights, today)
                    Text(check.message, style = MaterialTheme.typography.bodyMedium)

                    if (check.suggestKcal != 0 && WeightTrend.canSuggest(settings.lastCalorieCheck, today)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { vm.applyCalorieNudge(check.suggestKcal) }) {
                                Text("${if (check.suggestKcal > 0) "Add" else "Remove"} ${kotlin.math.abs(check.suggestKcal)} kcal")
                            }
                            TextButton(onClick = { vm.dismissCalorieNudge() }) { Text("Not now") }
                        }
                    }
                } else {
                    Text(
                        "Log your weight a few times a week (morning, after the bathroom, before eating). After two weeks " +
                            "MeFit checks your trend against your goal and suggests calorie changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (settings.calorieAdjust != 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Calories adjusted ${"%+d".format(settings.calorieAdjust)} kcal from your weigh-ins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Sky,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.resetCalorieAdjust() }) { Text("Reset") }
                    }
                }
            }
        }
    }
}

/** Last 35 days: daily weigh-ins as dots, 7-day average as a line. */
@Composable
private fun WeightChart(weights: Map<String, Double>, today: LocalDate) {
    val from = today.minusDays(34)
    val points = weights.mapNotNull { (d, w) ->
        val date = runCatching { LocalDate.parse(d) }.getOrNull() ?: return@mapNotNull null
        if (date < from || date > today) null else date to w
    }.sortedBy { it.first }
    if (points.size < 2) return
    val avg = points.map { (d, _) ->
        val window = points.filter { it.first in d.minusDays(6)..d }.map { it.second }
        d to window.average()
    }
    val lo = points.minOf { it.second } - 0.5
    val hi = points.maxOf { it.second } + 0.5
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        fun x(d: LocalDate) = (java.time.temporal.ChronoUnit.DAYS.between(from, d).toFloat() / 34f) * size.width
        fun y(w: Double) = size.height - ((w - lo) / (hi - lo)).toFloat() * size.height
        points.forEach { (d, w) -> drawCircle(dotColor.copy(alpha = 0.6f), radius = 4f, center = Offset(x(d), y(w))) }
        val path = Path()
        avg.forEachIndexed { i, (d, w) -> if (i == 0) path.moveTo(x(d), y(w)) else path.lineTo(x(d), y(w)) }
        drawPath(path, Lime, style = Stroke(width = 5f, cap = StrokeCap.Round))
    }
    Row {
        Text("${"%.1f".format(lo + 0.5)} – ${"%.1f".format(hi - 0.5)} kg · last 5 weeks", style = MaterialTheme.typography.labelSmall,
            color = Color.Gray)
    }
}
