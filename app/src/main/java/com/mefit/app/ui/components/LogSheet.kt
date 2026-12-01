package com.mefit.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mefit.app.data.Exercise
import com.mefit.app.data.SetLog
import com.mefit.app.domain.Prescription
import com.mefit.app.domain.Progression
import com.mefit.app.ui.theme.Lime
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private class SetRow(weight: String, reps: String) {
    var weight by mutableStateOf(weight)
    var reps by mutableStateOf(reps)
}

/** Bottom sheet to log weight × reps for each set, with last session and next-step advice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogSheet(
    exercise: Exercise,
    rx: Prescription,
    today: List<SetLog>,
    last: Pair<LocalDate, List<SetLog>>?,
    onSave: (List<SetLog>) -> Unit,
    onDismiss: () -> Unit,
) {
    val bodyweight = exercise.equipment == "body only" || exercise.equipment == null
    val advice = Progression.advise(exercise, rx, last?.second)
    val rows = remember(exercise.id) {
        val start = when {
            today.isNotEmpty() -> today.map { SetRow(kg(it.weight, bodyweight), it.reps.toString()) }
            else -> {
                val w = advice.suggestedWeight ?: last?.second?.maxOfOrNull { it.weight }
                List(rx.sets.coerceAtLeast(1)) { SetRow(w?.let { kg(it, bodyweight) } ?: "", "") }
            }
        }
        mutableStateListOf<SetRow>().apply { addAll(start) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(exercise.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${rx.setsText} sets × ${rx.reps} reps · rest ${rx.rest}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(rx.effort, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(12.dp))
            Panel {
                Column(Modifier.padding(14.dp)) {
                    if (last != null) {
                        Text(
                            "Last time (${last.first.format(DateTimeFormatter.ofPattern("d MMM"))}): ${Progression.summary(last.second)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(advice.headline, style = MaterialTheme.typography.bodyMedium, color = Lime)
                    if (rx.isMain) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Warm up first: 2–3 lighter sets (about 50%, 70% and 85% of today's weight) before your work sets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (bodyweight) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Bodyweight move: leave kg at 0, or enter extra load (backpack, vest).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            rows.forEachIndexed { i, row ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(24.dp))
                    OutlinedTextField(
                        value = row.weight,
                        onValueChange = { v -> row.weight = v.filter { it.isDigit() || it == '.' || it == ',' }.take(6) },
                        label = { Text(if (bodyweight) "Extra kg" else "kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = row.reps,
                        onValueChange = { v -> row.reps = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                    )
                    IconButton(onClick = { rows.removeAt(i) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove set")
                    }
                }
            }
            TextButton(onClick = {
                val prev = rows.lastOrNull()
                rows.add(SetRow(prev?.weight ?: "", ""))
            }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add set")
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val sets = rows.mapNotNull { r ->
                            val reps = r.reps.toIntOrNull() ?: return@mapNotNull null
                            if (reps <= 0) return@mapNotNull null
                            SetLog(r.weight.replace(',', '.').toDoubleOrNull() ?: 0.0, reps)
                        }
                        onSave(sets)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Save sets") }
                if (today.isNotEmpty()) {
                    OutlinedButton(onClick = { onSave(emptyList()) }) { Text("Clear") }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun kg(w: Double, bodyweight: Boolean): String =
    if (w <= 0.0) (if (bodyweight) "0" else "") else Progression.fmt(w).replace(',', '.')
