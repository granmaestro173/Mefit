package com.mefit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mefit.app.data.ProteinFood
import com.mefit.app.domain.Nutrition
import com.mefit.app.domain.dietPlan
import com.mefit.app.ui.AppViewModel
import com.mefit.app.ui.components.ChoiceChip
import com.mefit.app.ui.components.Panel
import com.mefit.app.ui.components.SectionTitle
import com.mefit.app.ui.components.Tag
import com.mefit.app.ui.theme.Coral
import com.mefit.app.ui.theme.Lime
import com.mefit.app.ui.theme.Sky
import kotlin.math.roundToInt

/**
 * Protein guide: daily and per-meal targets (ISSN position stand), a food-first protein checker,
 * natural sources from USDA data, and how to choose a protein powder safely.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProteinScreen(vm: AppViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val foods by vm.proteinFoods.collectAsStateWithLifecycle()
    val plan = dietPlan(settings.dietPlanId)
    val t = Nutrition.targets(settings, plan)
    val kg = settings.weightKg
    val perKg = t.proteinG / kg
    val perMealMin = (0.25 * kg).roundToInt().coerceIn(20, 40)
    val perMeal4 = (t.proteinG / 4.0).roundToInt()
    val plantOnly = plan.id == "vegetarian"

    // Protein checker: portions eaten today per food id (kept while the screen is open).
    var portions by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    var filter by rememberSaveable { mutableStateOf(if (plantOnly) "plant" else "all") }
    val eaten = foods.sumOf { (portions[it.id] ?: 0) * it.protein }
    val gap = (t.proteinG - eaten).coerceAtLeast(0.0)
    val scoop = foods.firstOrNull { it.kind == "supplement" }?.protein ?: 23.4

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Protein guide") },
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
            // ---------- Target ----------
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.linearGradient(listOf(Coral.copy(alpha = 0.28f), MaterialTheme.colorScheme.surfaceContainer)))
                    .padding(20.dp),
            ) {
                Column {
                    Text("YOUR DAILY PROTEIN", style = MaterialTheme.typography.labelSmall, color = Coral)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${t.proteinG} g", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "≈ ${"%.1f".format(perKg)} g per kg · goal: ${settings.bodyGoalEnum.label.lowercase()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Split it over 4 meals: about $perMeal4 g each, every 3–4 hours. Each meal should have at least " +
                            "$perMealMin g (0.25 g per kg, 20–40 g per serving).",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Most people who train need 1.4–2.0 g per kg a day. Total daily protein matters more than timing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ---------- Checker ----------
            SectionTitle("Do I need a shake today?") {
                if (portions.isNotEmpty()) TextButton(onClick = { portions = emptyMap() }) { Text("Reset") }
            }
            Panel {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Add what you've eaten (or plan to eat) today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${eaten.roundToInt()} g", style = MaterialTheme.typography.headlineSmall, color = Coral)
                        Text(" of ${t.proteinG} g", style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (eaten / t.proteinG).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                        color = Coral,
                        trackColor = Color.Black.copy(alpha = 0.3f),
                        strokeCap = StrokeCap.Round,
                        drawStopIndicator = {},
                    )
                    Spacer(Modifier.height(10.dp))
                    val verdict = when {
                        portions.isEmpty() -> "Tap + on the foods below to see how close food alone gets you."
                        gap <= 0 -> "You've hit your target with food. No shake needed."
                        gap <= scoop + 3 -> "You're ${gap.roundToInt()} g short: one scoop of whey (~${scoop.roundToInt()} g) " +
                            "or a can of tuna / 200 g cottage cheese would cover it."
                        else -> "You're ${gap.roundToInt()} g short. Add another protein meal first; " +
                            "a shake can cover the last ~${scoop.roundToInt()} g."
                    }
                    Text(verdict, style = MaterialTheme.typography.bodyMedium, color = if (gap <= 0 && portions.isNotEmpty()) Lime else MaterialTheme.colorScheme.onSurface)
                }
            }

            // ---------- Natural sources ----------
            SectionTitle("Natural protein sources")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("All", filter == "all", { filter = "all" })
                ChoiceChip("Animal", filter == "animal", { filter = "animal" })
                ChoiceChip("Plant", filter == "plant", { filter = "plant" })
                ChoiceChip("Budget", filter == "budget", { filter = "budget" })
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Sorted by protein per portion. \"g/100 kcal\" shows how lean a source is: higher is better when cutting.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val shown = foods.filter {
                when (filter) {
                    "animal" -> it.kind == "animal"
                    "plant" -> it.kind == "plant"
                    "budget" -> it.budget
                    else -> true
                }
            }.sortedByDescending { it.protein }
            shown.forEach { f ->
                FoodRow(
                    food = f,
                    count = portions[f.id] ?: 0,
                    onChange = { n ->
                        portions = if (n <= 0) portions - f.id else portions + (f.id to n)
                    },
                )
                Spacer(Modifier.height(6.dp))
            }
            if (filter == "plant" || plantOnly) {
                Text(
                    "Plant tip: mix legumes (lentils, beans, chickpeas) with grains (rice, oats, corn) across the day " +
                        "to get all essential amino acids. Soy (tofu, edamame) is complete on its own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Lime,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }

            // ---------- Supplements ----------
            SectionTitle("Protein powder: do you need it?")
            Bullets(
                listOf(
                    "No: it's a convenience, not a requirement. Food can cover your target, as the checker above shows.",
                    "It helps when you're short on time, have a big target, or don't feel like eating after training.",
                    "How much: 1 scoop (about 20–30 g protein) when food falls short. Most people never need more than 1–2 scoops a day.",
                    "When: any time that suits you. Total daily protein matters most; before or after training both work.",
                    "Before bed: 30–40 g of slow protein (casein powder, or cottage cheese / Greek yogurt) supports overnight recovery.",
                ),
            )

            SectionTitle("Which type?")
            TypeRow("Whey concentrate", "Cheapest, tastes good, has a little lactose. A good default.")
            TypeRow("Whey isolate", "Higher protein per scoop, almost lactose-free. Pick this if milk upsets your stomach.")
            TypeRow("Casein", "Digests slowly. Useful before bed.")
            TypeRow("Plant blend (pea + rice)", "For vegans or dairy allergy. Pea-based tends to test lowest for heavy metals.")
            TypeRow("Egg white powder", "Dairy-free animal protein.")

            SectionTitle("How to choose a brand")
            Panel {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Check(Icons.Rounded.Verified, Lime, "Third-party seal",
                        "Look for Informed Sport, Informed Choice, NSF Certified for Sport or BSCG on the tub. They test batches " +
                            "for banned substances and check the label is accurate. Verify your product on the certifier's website.")
                    Check(Icons.Rounded.CheckCircle, Lime, "At least 70% protein",
                        "About 20–25 g protein per 30 g scoop. Divide grams of protein by scoop size to check.")
                    Check(Icons.Rounded.CheckCircle, Lime, "Compare price per 25 g of protein",
                        "Not price per tub. Cheaper tubs often have smaller or weaker scoops.")
                    Check(Icons.Rounded.Warning, Coral, "Avoid \"proprietary blends\" and amino spiking",
                        "Added glycine, taurine or creatine counted as protein inflates the number on the label.")
                    Check(Icons.Rounded.Warning, Coral, "Heavy metals",
                        "In 2025 tests of 160 powders, plant-based, organic and chocolate flavours had the most lead; " +
                            "whey and vanilla had the least. A certified whey or pea product in vanilla/unflavoured is the safest bet.")
                }
            }
            Spacer(Modifier.height(10.dp))
            Panel {
                Column(Modifier.padding(16.dp)) {
                    Text("Examples you can find in Paraguay", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• Optimum Nutrition Gold Standard 100% Whey: about 24 g protein per scoop; the product line is listed " +
                            "by Informed Choice.\n" +
                            "• Dymatize ISO100 (whey isolate): about 25 g per scoop; also listed by Informed Choice.\n" +
                            "• Regional brands (e.g. Star Nutrition, ENA) are cheaper and widely sold. Check the label for a " +
                            "third-party seal and the protein-per-scoop rule above.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "These are examples, not endorsements. Certification lists change, so check the current listing and buy " +
                            "from official sellers; counterfeit tubs are common on marketplaces.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionTitle("Check with a doctor first if")
            Bullets(
                listOf(
                    "you have kidney or liver disease,",
                    "you're pregnant or breastfeeding,",
                    "you're under 18 (food first; supplements are rarely needed),",
                    "you take medication or have a milk allergy.",
                ),
            )

            Text(
                "Sources: International Society of Sports Nutrition position stand on protein and exercise (2017); " +
                    "USDA FoodData Central (food values); Informed Sport/Choice and NSF certification programs; " +
                    "Clean Label Project protein powder report (2025). This is general information, not medical advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 20.dp),
            )
        }
    }
}

@Composable
private fun FoodRow(food: ProteinFood, count: Int, onChange: (Int) -> Unit) {
    val color = when (food.kind) {
        "plant" -> Lime
        "supplement" -> Sky
        else -> Coral
    }
    Panel {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(8.dp))
                    Text(food.name, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "${food.portion} · ${food.kcal} kcal · ${"%.1f".format(food.protein * 100 / food.kcal)} g/100 kcal" +
                        if (food.budget) " · budget" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("${food.protein.roundToInt()} g", style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            if (count > 0) {
                FilledTonalIconButton(onClick = { onChange(count - 1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Remove a portion", modifier = Modifier.size(16.dp))
                }
                Text("$count", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 8.dp))
            }
            FilledTonalIconButton(onClick = { onChange(count + 1) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Add a portion", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun Bullets(items: List<String>) {
    Panel {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { line ->
                Row {
                    Box(Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(Lime))
                    Spacer(Modifier.width(10.dp))
                    Text(line, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun TypeRow(name: String, text: String) {
    Row(Modifier.padding(bottom = 10.dp)) {
        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(140.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Check(icon: ImageVector, tint: Color, title: String, text: String) {
    Row {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
