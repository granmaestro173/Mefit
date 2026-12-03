package com.mefit.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.mefit.app.domain.Notice
import com.mefit.app.notify.Notifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mefit.app.data.Activity
import com.mefit.app.data.BodyGoal
import com.mefit.app.data.Goal
import com.mefit.app.data.Intensity
import com.mefit.app.data.Level
import com.mefit.app.data.Sex
import com.mefit.app.ui.AppViewModel
import com.mefit.app.ui.components.ChoiceChip
import com.mefit.app.ui.components.Panel
import com.mefit.app.ui.components.SectionTitle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit, openEquipment: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Profile & settings") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            OutlinedTextField(
                value = s.name,
                onValueChange = { v -> vm.updateSettings { it.copy(name = v.take(24)) } },
                label = { Text("Your name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
            )
            Effect("Used to greet you on the Today screen.")

            SectionTitle("Training level")
            Effect("Beginner: easier exercises and one set fewer per exercise. Expert: harder variations allowed and one extra set.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Level.entries.forEach { l ->
                    ChoiceChip(l.label, s.levelEnum == l, { vm.updateSettings { it.copy(level = l.name) } })
                }
            }

            SectionTitle("Training goal")
            Effect("Changes reps, sets, rest, how heavy to go and when MeFit tells you to add weight. Main lifts (squat, press, row…) open every session either way.")
            Goal.entries.forEach { g ->
                RadioLine(g.label, g.blurb, s.goalEnum == g) { vm.updateSettings { it.copy(goal = g.name) } }
            }

            SectionTitle("Intensity")
            Effect("How hard every set is pushed, on all exercises: reps left in the tank, failure and drop sets, how heavy main lifts are, extra sets, rest, cardio and jump effort.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Intensity.entries.forEach { i ->
                    ChoiceChip(i.label, s.intensityEnum == i, { vm.updateSettings { it.copy(intensity = i.name) } })
                }
            }
            Text(
                s.intensityEnum.blurb,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp),
            )

            SectionTitle("Volume cycles")
            Effect("6-week cycles: weeks 1–2 base sets, weeks 3–4 +1 set, week 5 +2 sets, week 6 a lighter deload week. Exercises rotate each new cycle; main lifts stay.")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Build volume, then deload", style = MaterialTheme.typography.bodyLarge)
                    val phase = vm.phaseFor(java.time.LocalDate.now())
                    if (phase.enabled) {
                        Text(phase.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Switch(checked = s.volumeCycles, onCheckedChange = { on -> vm.updateSettings { it.copy(volumeCycles = on) } })
            }
            if (s.volumeCycles) {
                TextButton(onClick = { vm.restartCycle() }) { Text("Restart cycle from this week") }
            }

            NotificationSettings(vm, s)

            SectionTitle("My equipment")
            Effect("Decides which exercises can appear in your plan, daily workouts and swaps.")
            Panel(onClick = openEquipment) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Gym & home equipment", style = MaterialTheme.typography.titleMedium)
                        Text(
                            equipmentSummary(s),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }

            SectionTitle("Body (for diet targets)")
            Effect("Used only for your calorie, protein, carb, fat and water targets in Diet and the % values on recipes.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach { x ->
                    ChoiceChip(x.label, s.sexEnum == x, { vm.updateSettings { it.copy(sex = x.name) } })
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Age", s.age.toString(), Modifier.weight(1f)) { v ->
                    v.toIntOrNull()?.takeIf { it in 13..100 }?.let { n -> vm.updateSettings { it.copy(age = n) } }
                }
                NumberField("Height cm", s.heightCm.toString(), Modifier.weight(1f)) { v ->
                    v.toIntOrNull()?.takeIf { it in 120..230 }?.let { n -> vm.updateSettings { it.copy(heightCm = n) } }
                }
                NumberField("Weight kg", trimDouble(s.weightKg), Modifier.weight(1f), decimal = true) { v ->
                    v.replace(',', '.').toDoubleOrNull()?.takeIf { it in 30.0..300.0 }
                        ?.let { n -> vm.updateSettings { it.copy(weightKg = n) } }
                }
            }

            SectionTitle("Activity level")
            Effect("Multiplies your resting calories to estimate what you burn in a day.")
            Activity.entries.forEach { a ->
                RadioLine(a.label, null, s.activityEnum == a) { vm.updateSettings { it.copy(activity = a.name) } }
            }

            SectionTitle("Body goal")
            Effect("Lose fat: about 15–20% fewer calories and more protein. Gain muscle: about 10% more calories.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyGoal.entries.forEach { b ->
                    ChoiceChip(b.label, s.bodyGoalEnum == b, { vm.updateSettings { it.copy(bodyGoal = b.name) } })
                }
            }

            SectionTitle("About & credits")
            Panel {
                Text(
                    "Exercises, instructions and images come from free-exercise-db " +
                        "(github.com/yuhonas/free-exercise-db), an open, public-domain exercise dataset. " +
                        "Images load from GitHub, so an internet connection is needed to see them. " +
                        "Calorie targets use the Mifflin-St Jeor equation. MeFit gives general guidance, not medical advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NotificationSettings(vm: AppViewModel, s: com.mefit.app.data.Settings) {
    val context = LocalContext.current
    fun enable() {
        vm.updateSettings { it.copy(notificationsEnabled = true) }
        Notifier.createChannel(context)
        Notifier.schedule(context)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enable()
        else Toast.makeText(context, "Notifications are blocked. Allow them in Android settings → Apps → MeFit.", Toast.LENGTH_LONG).show()
    }

    SectionTitle("Notifications")
    Effect("Reminders on training days, a nudge if your session is still waiting later that day, and warnings when time off starts to put your gains at risk.")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Allow notifications", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = s.notificationsEnabled && Notifier.hasPermission(context),
            onCheckedChange = { on ->
                if (!on) {
                    vm.updateSettings { it.copy(notificationsEnabled = false) }
                    Notifier.cancel(context)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifier.hasPermission(context)) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else enable()
            },
        )
    }
    if (!s.notificationsEnabled) return

    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Reminder time", style = MaterialTheme.typography.bodyLarge)
            Text("On training days. Your usual workout time works well.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = {
            TimePickerDialog(context, { _, h, m ->
                vm.updateSettings { it.copy(reminderHour = h, reminderMinute = m) }
            }, s.reminderHour, s.reminderMinute, true).show()
        }) { Text("%02d:%02d".format(s.reminderHour, s.reminderMinute), style = MaterialTheme.typography.titleMedium) }
    }
    NotifyToggle("Training-day reminder", "\"Today: Push at the gym\" at your reminder time.", s.notifyWorkout) { on ->
        vm.updateSettings { it.copy(notifyWorkout = on) }
    }
    NotifyToggle(
        "Window closing",
        "If the session still isn't done 3 hours later (by 21:00 at the latest), a nudge with a 20-minute short version.",
        s.notifyWindow,
    ) { on -> vm.updateSettings { it.copy(notifyWindow = on) } }
    NotifyToggle(
        "Losing-gains warnings",
        "After 4 days with missed sessions, then at 1, 2, 3 and 5 weeks off. Research shows little loss in the first 2–3 weeks; strength can start dropping after about 3–5.",
        s.notifyInactive,
    ) { on -> vm.updateSettings { it.copy(notifyInactive = on) } }
    NotifyToggle("Weigh-in reminder", "Monday and Thursday mornings, if you haven't logged your weight.", s.notifyWeighIn) { on ->
        vm.updateSettings { it.copy(notifyWeighIn = on) }
    }
    TextButton(onClick = {
        Notifier.createChannel(context)
        Notifier.show(
            context,
            Notice("test_${System.currentTimeMillis()}", "MeFit notifications are on 💪", "This is how your reminders will look."),
        )
    }) { Text("Send a test notification") }
    Effect("Quiet hours 22:00–07:00. Android checks about once an hour, so reminders can arrive up to an hour after the set time.")
}

@Composable
private fun NotifyToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Effect(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

private fun trimDouble(d: Double): String = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()

@Composable
private fun NumberField(
    label: String,
    initial: String,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
    onValid: (String) -> Unit,
) {
    // Keep the raw text locally so partially typed values ("1", "17") don't get rejected mid-typing.
    var text by rememberSaveable(label) { mutableStateOf(initial) }
    OutlinedTextField(
        value = text,
        onValueChange = { v ->
            val clean = v.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.take(5)
            text = clean
            onValid(clean)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
    )
}

@Composable
private fun RadioLine(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
