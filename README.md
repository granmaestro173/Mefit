# MeFit 💪

An Android app for gym and home training. It has a custom training calendar, auto-built workouts that list the machines you'll use, an 876-exercise library, and diet plans with personal calorie and macro targets.

Built with Kotlin and Jetpack Compose (Material 3, dark theme). Requires Android 8.0 (API 26) or newer.

## Features

| Tab | What it does |
|---|---|
| **Today** | Week strip, monthly stats and streak. Shows the planned session for the selected day: type, gym or home, estimated time, the **machines and stations you'll use**, and each exercise with sets × reps and rest for your goal. Tick off exercises, mark the day complete, or tap **New mix** to reshuffle. You can switch between gym and home with one tap. |
| **Plan** | A custom month calendar. Tap any day to choose one of 10 session types (Push, Pull, Legs, Upper, Lower, Full body, Core, Cardio & HIIT, Mobility, Rest), gym or home, add a note, or mark it complete. **Auto-plan** fills 1–8 weeks from a template: PPL, Upper/Lower, Full body 3x, Home only, or Hybrid. |
| **Exercises** | Search and filter by gym machines and weights, home (your equipment), muscle, equipment or type. The detail page shows an animated start/end demo, the machine needed, muscles worked, step-by-step instructions and suggested sets and reps. |
| **Recipes** | 55 original gym recipes (including Paraguayan, Latin, Mediterranean and vegan dishes) across breakfast, pre-workout, post-workout, lunch, dinner and snacks. Calories and macros per serving are calculated from **USDA FoodData Central**. Filter by meal, your diet style, high protein, cutting, bulking, vegetarian, budget, no cooking, meal prep or gluten-free. Each recipe shows how much of your daily target it covers, scales ingredients to any number of portions, and can be saved as a favorite. Diet meal slots and Today's workout suggest a recipe. |
| **Protein guide** | Your daily protein and per-meal targets (ISSN: 1.4–2.0 g/kg a day, 20–40 g per meal). A **"Do I need a shake today?"** checker adds up what you've eaten and shows the gap. 29 natural sources (animal, plant, budget) with USDA protein per portion. Covers when protein powder actually helps, how much to take, which type, and how to choose a safe brand: third-party seals, protein per scoop, amino spiking and heavy-metal findings, with examples sold in Paraguay. |
| **Diet** | Daily calories (Mifflin-St Jeor × activity, adjusted for your goal), protein/carb/fat targets and water. There are 6 diet styles (Balanced, High-protein cut, Lean bulk, Mediterranean, Vegetarian, Budget) with a sample day scaled to your calories, key principles, and what to eat more of or limit. |
| **My equipment** | Two lists: **My gym** (free weights plus 19 machines and stations, such as cable station, lat pulldown, leg press, Smith machine and treadmill) and **My home**. Every planned and daily workout uses only what you've ticked. A live counter shows how many exercises your setup unlocks. **I only train at home** turns every planned day into a home workout. Home presets: Bodyweight only, Basic kit, or Full home gym. Pull-ups only appear if you tick **Pull-up bar**. |
| **Strength training** | Each session opens with main lifts (squat, hinge, presses, rows, pull-ups). MeFit picks the best version your equipment allows and keeps it the same every week so you can add weight. Accessories stay fixed for 4-week blocks. Every exercise shows sets × reps, rest and how hard to push ("stop with 1–2 reps left"). **Log sets** records weight × reps, and MeFit tells you next time whether to add weight, add reps or stay put (double progression). Exercise pages show your history and estimated max. |
| **Progression over time** | **Auto-extend:** your weekly schedule keeps repeating and stays filled 6 weeks ahead. **Volume cycles:** 6-week cycles: weeks 1–2 base sets, weeks 3–4 +1 set per exercise, week 5 +2 sets, week 6 deload (about half the sets, ~10% lighter). Accessories rotate each cycle; main lifts stay. **Weekly sets per muscle** (Plan tab) counts hard sets and flags muscles under 10/week. **Level-up:** after 6+ weeks at a level with 8+ logged sessions and 2+ main lifts up ≥5%, Today offers to move you up. |
| **Intensity** | Light (2–3 reps left) / Moderate (1–2) / **Hard** (default: 1 rep left, last set to failure, +1 set on accessories) / Max (every safe set to failure, drop sets on isolation and machine moves, +1 set everywhere, 45–60 s accessory rest, HIIT cardio). Heavy barbell lifts never go to failure without safety bars or a spotter. Deload weeks override it. |
| **Notifications** | Settings → Notifications: a training-day reminder at your chosen time; a "window closing" nudge 3 hours later (by 21:00) if the session isn't done; losing-gains warnings after 4 days with missed sessions, then at 1, 2, 3 and 5 weeks off (based on detraining research: little loss in 2–3 weeks, strength can drop after ~3–5); an optional Monday/Thursday weigh-in reminder. Quiet hours 22:00–07:00; backs off during long breaks. Runs on WorkManager about hourly. |
| **Body weight** | Log your weight; MeFit shows the 7-day average and weekly % change against your goal (lean bulk +0.25–0.5%/week, cut −0.5–1%/week, maintain ±0.25%) and suggests ±150–250 kcal adjustments. |
| **Edit a day** | On Today, tap **Edit** to swap an exercise for another one that works the same muscles with your equipment, remove an exercise, add one, or reorder them. Your edits are saved for that day; tap **Reset to suggested** to undo them. |
| **Settings** (gear icon) | Name, level, training goal (strength, muscle or endurance), equipment, and your body profile for the diet targets. |

## Where the data comes from

* **Exercises:** [free-exercise-db](https://github.com/yuhonas/free-exercise-db) is an open, **public-domain (Unlicense)** dataset of 876 exercises with instructions, muscles, equipment and images. The JSON is bundled in `app/src/main/assets/exercises.json`, so the library works offline. Images load from the project's GitHub over the internet.
* **Equipment fixes:** free-exercise-db records only one piece of equipment per exercise. MeFit adds what's missing (`domain/Requirements.kt`): 54 hand-checked exercises tagged "bodyweight" or "no equipment" that really need a bench, pull-up bar, dip bars, Smith machine, partner, foam roller or jump rope, plus automatic bench, incline bench and rack detection for free-weight moves.
* **Recipe nutrition:** [USDA FoodData Central](https://fdc.nal.usda.gov/) SR Legacy values (public domain, CC0), read from the USDA rows of the [tempo-food-db](https://www.npmjs.com/package/tempo-food-db) package. `tools/build_recipes.py` holds every ingredient's USDA entry and rebuilds `assets/recipes.json`. The recipes themselves are original to MeFit.
* **Diet targets:** These use the Mifflin-St Jeor equation, protein of 1.6–2.0 g/kg (in line with sports-nutrition guidance such as the ISSN position stand) and about 25–33% of energy from fat. The meal plans are general templates written for the app. They are not medical advice.

## Build & run

### Option A: Android Studio (easiest)
1. Install [Android Studio](https://developer.android.com/studio) (Ladybug 2024.2 or newer).
2. Choose **File → Open** and select this `MeFit` folder. Let Gradle sync; it downloads the dependencies.
3. Plug in your phone (with USB debugging on) or start an emulator, then press **Run ▶**.

To get an installable APK, choose **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

### Option B: Command line
```bash
./gradlew assembleDebug          # needs JDK 17 and the Android SDK (ANDROID_HOME or local.properties)
# APK → app/build/outputs/apk/debug/app-debug.apk
```

### Option C: Let GitHub build it (no setup)
Push this folder to a GitHub repo. The included workflow (`.github/workflows/build-apk.yml`) builds the APK on every push. Download it from the run's **Artifacts** section and install it on your phone.

## Project layout
```
app/src/main/java/com/mefit/app/
├── data/        Models.kt (Exercise, DayPlan, Settings…), Repository.kt (assets + local storage)
├── domain/      Training.kt (session types, workout generator, machine names, week templates)
│                Nutrition.kt (calorie/macro math, diet plans)
└── ui/          MeFitApp.kt (navigation), AppViewModel.kt, theme/, components/, screens/
```

Ideas for next steps: rest-timer notifications, logging weights per set, progress charts, and syncing with the wger API.
