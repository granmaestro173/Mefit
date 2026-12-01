"""Builds app/src/main/assets/recipes.json.

Nutrition per 100 g comes from USDA FoodData Central SR Legacy (public domain), taken from the
usda_sr_legacy rows of the tempo-food-db npm package. Recipes are original to MeFit.
"""
import json, sys

# key: (USDA SR Legacy description, kcal, protein, carbs, fat) per 100 g
USDA = {
 "egg": ("Egg, whole, raw, fresh", 143, 12.6, 0.7, 9.5),
 "egg_white": ("Egg, white, raw, fresh", 52, 10.9, 0.7, 0.2),
 "oats": ("Cereals, oats, regular and quick, not fortified, dry", 379, 13.2, 67.7, 6.5),
 "milk": ("Milk, fluid, 1% fat, without added vitamin A and vitamin D", 42, 3.4, 5.0, 1.0),
 "greek_yogurt": ("Yogurt, Greek, plain, nonfat", 59, 10.2, 3.6, 0.4),
 "banana": ("Bananas, raw", 89, 1.1, 22.8, 0.3),
 "blueberries": ("Blueberries, raw", 57, 0.7, 14.5, 0.3),
 "strawberries": ("Strawberries, raw", 32, 0.7, 7.7, 0.3),
 "apple": ("Apples, raw, with skin", 52, 0.3, 13.8, 0.2),
 "peanut_butter": ("Peanut butter, smooth style, without salt", 598, 22.2, 22.3, 51.4),
 "chicken": ("Chicken, broiler or fryers, breast, skinless, boneless, meat only, raw", 120, 22.5, 0.0, 2.6),
 "beef90": ("Beef, ground, 90% lean meat / 10% fat, raw", 176, 20.0, 0.0, 10.0),
 "turkey93": ("Turkey, ground, 93% lean, 7% fat, raw", 150, 18.7, 0.0, 8.3),
 "salmon": ("Fish, salmon, Atlantic, farmed, raw", 208, 20.4, 0.0, 13.4),
 "tuna": ("Fish, tuna, light, canned in water, drained solids", 86, 19.4, 0.0, 1.0),
 "sardines": ("Fish, sardine, Atlantic, canned in oil, drained solids with bone", 208, 24.6, 0.0, 11.5),
 "rice_white": ("Rice, white, long-grain, cooked", 130, 2.7, 28.2, 0.3),
 "rice_brown": ("Rice, brown, long-grain, cooked", 123, 2.7, 25.6, 1.0),
 "pasta": ("Pasta, cooked, without added salt", 158, 5.8, 30.9, 0.9),
 "potato": ("Potatoes, boiled, cooked without skin, flesh, without salt", 86, 1.7, 20.0, 0.1),
 "sweet_potato": ("Sweet potato, raw, unprepared", 86, 1.6, 20.1, 0.1),
 "cassava": ("Cassava, raw", 160, 1.4, 38.1, 0.3),
 "black_beans": ("Beans, black, mature seeds, cooked, boiled", 132, 8.9, 23.7, 0.5),
 "lentils": ("Lentils, mature seeds, cooked, boiled, without salt", 116, 9.0, 20.1, 0.4),
 "chickpeas": ("Chickpeas (garbanzo beans, bengal gram), mature seeds, cooked, boiled", 164, 8.9, 27.4, 2.6),
 "tofu": ("Tofu, firm, prepared with calcium sulfate and magnesium chloride (nigari)", 78, 9.0, 2.9, 4.2),
 "cottage": ("Cheese, cottage, lowfat, 2% milkfat", 81, 10.5, 4.8, 2.3),
 "ricotta": ("Cheese, ricotta, part skim milk", 138, 11.4, 5.1, 7.9),
 "mozzarella": ("Cheese, mozzarella, part skim milk", 254, 24.3, 2.8, 15.9),
 "feta": ("Cheese, feta", 265, 14.2, 3.9, 21.5),
 "parmesan": ("Cheese, parmesan, grated", 420, 28.4, 13.9, 27.8),
 "whey": ("Beverages, Protein powder whey based", 352, 78.1, 6.3, 1.6),
 "bread_ww": ("Bread, whole-wheat", 252, 12.5, 42.7, 3.5),
 "tortilla": ("Tortillas, ready-to-bake or -fry, flour, shelf stable", 297, 8.0, 49.3, 7.6),
 "rice_cake": ("Snacks, rice cakes, brown rice, multigrain", 387, 8.5, 80.1, 3.5),
 "olive_oil": ("Oil, olive, salad or cooking", 884, 0.0, 0.0, 100.0),
 "avocado": ("Avocados, raw", 160, 2.0, 8.5, 14.7),
 "spinach": ("Spinach, raw", 23, 2.9, 3.6, 0.4),
 "broccoli": ("Broccoli, raw", 34, 2.8, 6.6, 0.4),
 "red_pepper": ("Peppers, sweet, red, raw", 26, 1.0, 6.0, 0.3),
 "tomato": ("Tomatoes, red, ripe, cooked", 18, 1.0, 4.0, 0.1),
 "tomato_canned": ("Tomatoes, red, ripe, canned, packed in tomato juice", 16, 0.8, 3.5, 0.3),
 "onion": ("Onions, raw", 40, 1.1, 9.3, 0.1),
 "garlic": ("Garlic, raw", 149, 6.4, 33.1, 0.5),
 "carrot": ("Carrots, raw", 41, 0.9, 9.6, 0.2),
 "cucumber": ("Cucumber, with peel, raw", 15, 0.7, 3.6, 0.1),
 "corn": ("Corn, sweet, yellow, raw", 86, 3.3, 18.7, 1.4),
 "mixed_veg": ("Vegetables, mixed, frozen, unprepared", 72, 3.3, 13.5, 0.5),
 "lemon": ("Lemon juice, raw", 22, 0.4, 6.9, 0.2),
 "honey": ("Honey", 304, 0.3, 82.4, 0.0),
 "almonds": ("Nuts, almonds", 579, 21.2, 21.6, 49.9),
 "walnuts": ("Nuts, walnuts, english", 654, 15.2, 13.7, 65.2),
 "chia": ("Seeds, chia seeds, dried", 486, 16.5, 42.1, 30.7),
 "cocoa": ("Cocoa, dry powder, unsweetened", 228, 19.6, 57.9, 13.7),
 "quinoa": ("Quinoa, cooked", 120, 4.4, 21.3, 1.9),
 "soy_sauce": ("Soy sauce made from soy (tamari)", 60, 10.5, 5.6, 0.1),
 "tortilla_corn": ("Tortillas, ready-to-bake or -fry, corn", 218, 5.7, 44.6, 2.9),
 "mango": ("Mangos, raw", 60, 0.8, 15.0, 0.4),
 "pineapple": ("Pineapple, raw", 50, 0.5, 13.1, 0.1),
 "dates": ("Dates, medjool", 277, 1.8, 75.0, 0.2),
 "ham": ("Ham, sliced, pre-packaged, deli meat (96%fat free, water added)", 107, 16.9, 0.7, 4.0),
 "cheddar_rf": ("Cheese, cheddar, reduced fat", 316, 27.4, 2.7, 20.4),
 "shrimp": ("Crustaceans, shrimp, raw", 85, 20.1, 0.0, 0.5),
 "cod": ("Fish, cod, Atlantic, raw", 82, 17.8, 0.0, 0.7),
 "tilapia": ("Fish, tilapia, raw", 96, 20.1, 0.0, 1.7),
 "pork_tenderloin": ("Pork, fresh, loin, tenderloin, raw", 109, 21.0, 0.0, 2.2),
 "sirloin": ("Beef, top sirloin, steak, raw", 127, 22.3, 0.0, 3.5),
 "chicken_thigh": ("Chicken, dark meat, thigh, meat only, raw", 121, 19.7, 0.0, 4.1),
 "zucchini": ("Squash, summer, zucchini, raw", 17, 1.2, 3.1, 0.3),
 "mushrooms": ("Mushrooms, white, raw", 22, 3.1, 3.3, 0.3),
 "cabbage": ("Cabbage, raw", 25, 1.3, 5.8, 0.1),
 "romaine": ("Lettuce, cos or romaine, raw", 17, 1.2, 3.3, 0.3),
 "edamame": ("Edamame, frozen, prepared", 121, 11.9, 8.9, 5.2),
 "coconut_milk": ("Nuts, coconut milk, canned (liquid expressed from grated meat and water)", 197, 2.0, 2.8, 21.3),
 "hummus": ("Hummus, commercial", 237, 7.8, 15.0, 17.8),
 "pita_ww": ("Bread, pita, whole-wheat", 262, 9.8, 55.9, 1.7),
 "cornmeal": ("Cornmeal, whole-grain, yellow", 362, 8.1, 76.9, 3.6),
 "milk_whole": ("Milk, whole, 3.25% milkfat, with added vitamin D", 61, 3.2, 4.8, 3.3),
 "peas": ("Peas, green, frozen, unprepared", 77, 5.2, 13.6, 0.4),
 "queso_blanco": ("Cheese, white, queso blanco", 310, 20.4, 2.5, 24.3),
 "couscous": ("Couscous, cooked", 112, 3.8, 23.2, 0.2),
 "soba": ("Noodles, japanese, soba, cooked", 99, 5.1, 21.4, 0.1),
 "pumpkin": ("Pumpkin, raw", 26, 1.0, 6.5, 0.1),
 "kale": ("Kale, raw", 35, 2.9, 4.4, 1.5),
 "orange": ("Oranges, raw", 47, 0.9, 11.8, 0.1),
 "dark_choc": ("Chocolate, dark, 70-85% cacao solids", 598, 7.8, 45.9, 42.6),
 "peanuts": ("Peanuts, all types, dry-roasted, without salt", 587, 24.4, 21.3, 49.7),
 "pasta_ww": ("Pasta, whole-wheat, cooked", 149, 6.0, 30.1, 1.7),
 "bulgur": ("Bulgur, cooked", 83, 3.1, 18.6, 0.2),
 "ginger": ("Ginger root, raw", 80, 1.8, 17.8, 0.8),
 "mackerel": ("Fish, mackerel, jack, canned, drained solids", 156, 23.2, 0.0, 6.3),
 "cauliflower": ("Cauliflower, raw", 25, 1.9, 5.0, 0.3),
 "green_beans": ("Beans, snap, green, raw", 31, 1.8, 7.0, 0.2),
 "salsa": ("Sauce, salsa, ready-to-serve", 29, 1.5, 6.6, 0.2),
 "curry": ("Spices, curry powder", 325, 14.3, 55.8, 14.0),
 "pinto": ("Beans, pinto, mature seeds, cooked, boiled", 143, 9.0, 26.2, 0.7),
 "cottage1": ("Cheese, cottage, lowfat, 1% milkfat", 72, 12.4, 2.7, 1.0),
 "pumpkin_seeds": ("Seeds, pumpkin and squash seed kernels, dried", 559, 30.2, 10.7, 49.1),
 "flax": ("Seeds, flaxseed", 534, 18.3, 28.9, 42.2),
 "sweet_potato_baked": ("Sweet potato, cooked, baked in skin, flesh, without salt", 90, 2.0, 20.7, 0.2),
 "spinach_frozen": ("Spinach, frozen, chopped or leaf, unprepared", 29, 3.6, 4.2, 0.6),
}

def I(key, grams, label):
    return {"key": key, "grams": grams, "label": label}

R = []
def recipe(id, name, meal, minutes, servings, tags, blurb, ingredients, steps):
    R.append(dict(id=id, name=name, meal=meal, minutes=minutes, servings=servings, tags=tags,
                  blurb=blurb, ingredients=ingredients, steps=steps))

# ---------------- Breakfast ----------------
recipe("protein-oats", "Protein overnight oats", "breakfast", 5, 1, ["no-cook", "meal-prep", "budget"],
  "Make it the night before and grab it on the way to the gym.",
  [I("oats",60,"60 g rolled oats"), I("milk",200,"200 ml low-fat milk"), I("greek_yogurt",100,"100 g Greek yogurt"),
   I("chia",10,"1 tbsp chia seeds"), I("blueberries",80,"½ cup blueberries"), I("honey",10,"2 tsp honey")],
  ["Mix oats, milk, yogurt and chia in a jar.", "Cover and refrigerate overnight (at least 4 hours).",
   "Top with blueberries and honey in the morning."])
recipe("veggie-egg-scramble", "Spinach & pepper egg scramble", "breakfast", 10, 1, ["vegetarian", "cut"],
  "High protein, very few calories: ideal when cutting.",
  [I("egg",100,"2 eggs"), I("egg_white",132,"4 egg whites"), I("spinach",60,"2 handfuls spinach"),
   I("red_pepper",75,"½ red pepper, diced"), I("olive_oil",5,"1 tsp olive oil"), I("bread_ww",40,"1 slice whole-wheat bread")],
  ["Heat the oil in a non-stick pan and soften the pepper for 3 minutes.", "Add the spinach until it wilts.",
   "Pour in the whisked eggs and whites, stir gently until just set.", "Serve with toasted bread."])
recipe("pb-banana-toast", "Peanut butter banana toast", "breakfast", 5, 1, ["vegetarian", "budget", "bulk"],
  "Quick, cheap calories for bulking or long training days.",
  [I("bread_ww",80,"2 slices whole-wheat bread"), I("peanut_butter",32,"2 tbsp peanut butter"),
   I("banana",118,"1 medium banana"), I("milk",250,"1 glass low-fat milk")],
  ["Toast the bread.", "Spread peanut butter and top with sliced banana.", "Serve with a glass of milk."])
recipe("cottage-pancakes", "Cottage cheese oat pancakes", "breakfast", 15, 1, ["vegetarian", "high-protein"],
  "Fluffy pancakes with 40 g+ protein and no protein powder.",
  [I("oats",50,"50 g oats"), I("cottage",150,"150 g cottage cheese"), I("egg",100,"2 eggs"),
   I("strawberries",100,"1 cup strawberries"), I("honey",10,"2 tsp honey")],
  ["Blend oats, cottage cheese and eggs until smooth.", "Cook small pancakes in a non-stick pan, 2 minutes per side.",
   "Serve with strawberries and a drizzle of honey."])
recipe("mandioca-egg-breakfast", "Mandioca with eggs & tomato", "breakfast", 25, 1, ["budget", "gluten-free"],
  "A filling Paraguayan-style breakfast: boiled mandioca, eggs and fresh tomato.",
  [I("cassava",150,"150 g mandioca (cassava)"), I("egg",150,"3 eggs"), I("tomato",100,"1 tomato"),
   I("olive_oil",5,"1 tsp oil")],
  ["Peel the mandioca, cut into chunks and boil in salted water 20 minutes until tender.",
   "Fry or scramble the eggs in the oil.", "Serve with the mandioca and sliced tomato."])

# ---------------- Pre-workout ----------------
recipe("banana-rice-cakes", "Banana & honey rice cakes", "pre-workout", 3, 1, ["vegetarian", "no-cook", "gluten-free"],
  "Fast carbs that are easy on the stomach 30–60 minutes before training.",
  [I("rice_cake",27,"3 rice cakes"), I("banana",118,"1 banana, sliced"), I("honey",10,"2 tsp honey"),
   I("peanut_butter",8,"½ tbsp peanut butter")],
  ["Spread a thin layer of peanut butter on the rice cakes.", "Top with banana slices and honey."])
recipe("yogurt-berry-bowl", "Greek yogurt berry bowl", "pre-workout", 3, 1, ["vegetarian", "no-cook", "cut"],
  "Light protein and carbs that won't sit heavy in the gym.",
  [I("greek_yogurt",200,"200 g Greek yogurt"), I("blueberries",75,"½ cup blueberries"),
   I("strawberries",75,"½ cup strawberries"), I("oats",20,"2 tbsp oats"), I("honey",7,"1 tsp honey")],
  ["Spoon yogurt into a bowl.", "Top with berries, oats and honey."])
recipe("sweet-potato-toast", "Sweet potato & egg toast", "pre-workout", 15, 1, ["gluten-free", "vegetarian"],
  "Slow carbs plus a little protein, about 90 minutes before a session.",
  [I("sweet_potato",150,"1 small sweet potato"), I("egg",100,"2 eggs"), I("spinach",30,"1 handful spinach")],
  ["Slice the sweet potato lengthways about 1 cm thick and toast or bake at 200 °C for 12 minutes.",
   "Fry or poach the eggs.", "Top the sweet potato slices with spinach and eggs."])

# ---------------- Post-workout ----------------
recipe("recovery-shake", "Chocolate recovery shake", "post-workout", 3, 1, ["no-cook", "vegetarian", "high-protein"],
  "Protein plus carbs right after training.",
  [I("whey",30,"1 scoop whey protein"), I("milk",300,"300 ml low-fat milk"), I("banana",118,"1 banana"),
   I("oats",30,"30 g oats"), I("cocoa",5,"1 tsp cocoa powder")],
  ["Blend everything with a few ice cubes until smooth."])
recipe("no-powder-shake", "No-powder protein shake", "post-workout", 3, 1, ["no-cook", "vegetarian", "budget"],
  "Same recovery idea without protein powder.",
  [I("greek_yogurt",200,"200 g Greek yogurt"), I("milk",200,"200 ml low-fat milk"), I("banana",118,"1 banana"),
   I("peanut_butter",16,"1 tbsp peanut butter"), I("honey",7,"1 tsp honey")],
  ["Blend everything until smooth. Add ice if you like it cold."])
recipe("chicken-rice-bowl", "Classic chicken, rice & broccoli", "post-workout", 25, 1, ["meal-prep", "gluten-free", "high-protein"],
  "The gym classic for a reason: lean protein, carbs and greens.",
  [I("chicken",170,"170 g chicken breast"), I("rice_white",200,"1 cup cooked white rice"), I("broccoli",150,"1½ cups broccoli"),
   I("olive_oil",7,"½ tbsp olive oil"), I("soy_sauce",15,"1 tbsp soy sauce"), I("garlic",6,"2 garlic cloves")],
  ["Season the chicken and cook in the oil with garlic, 6–7 minutes per side.",
   "Steam the broccoli for 5 minutes.", "Slice the chicken and serve over rice with broccoli and soy sauce."])
recipe("tuna-pasta", "Tuna tomato pasta", "post-workout", 15, 1, ["budget", "high-protein"],
  "Pantry ingredients, ready in 15 minutes.",
  [I("pasta",220,"220 g cooked pasta (about 80 g dry)"), I("tuna",120,"1 can tuna in water, drained"),
   I("tomato_canned",200,"200 g canned tomatoes"), I("onion",50,"½ onion"), I("garlic",6,"2 garlic cloves"),
   I("olive_oil",7,"½ tbsp olive oil"), I("parmesan",10,"1 tbsp grated parmesan")],
  ["Cook the pasta.", "Soften onion and garlic in the oil, add tomatoes and simmer 8 minutes.",
   "Stir in tuna and pasta, top with parmesan."])

# ---------------- Lunch ----------------
recipe("beef-burrito-bowl", "Lean beef burrito bowl", "lunch", 20, 1, ["gluten-free", "bulk"],
  "Big, satisfying bowl for building muscle.",
  [I("beef90",150,"150 g lean ground beef"), I("rice_brown",180,"¾ cup cooked brown rice"), I("black_beans",100,"½ cup black beans"),
   I("corn",50,"¼ cup corn"), I("tomato",80,"1 small tomato, diced"), I("avocado",50,"⅓ avocado"), I("lemon",10,"squeeze of lime/lemon")],
  ["Brown the beef with salt, cumin and paprika.", "Warm the beans and corn.",
   "Build the bowl: rice, beans, corn, beef, tomato and avocado. Finish with lemon juice."])
recipe("chickpea-feta-salad", "Chickpea, cucumber & feta salad", "lunch", 10, 1, ["vegetarian", "no-cook", "mediterranean"],
  "Mediterranean salad with plant protein and good fats.",
  [I("chickpeas",160,"1 cup cooked chickpeas"), I("cucumber",100,"½ cucumber"), I("tomato",100,"1 tomato"),
   I("onion",30,"¼ red onion"), I("feta",40,"40 g feta"), I("olive_oil",10,"2 tsp olive oil"), I("lemon",15,"1 tbsp lemon juice"),
   I("greek_yogurt",100,"100 g Greek yogurt (on the side)")],
  ["Chop the vegetables.", "Toss with chickpeas, crumbled feta, olive oil and lemon.",
   "Serve with Greek yogurt on the side for extra protein."])
recipe("chicken-wrap", "Chicken avocado wrap", "lunch", 15, 1, ["high-protein"],
  "Portable lunch for busy days.",
  [I("tortilla",70,"1 large flour tortilla"), I("chicken",130,"130 g chicken breast"), I("avocado",50,"⅓ avocado"),
   I("spinach",30,"1 handful spinach"), I("tomato",60,"½ tomato"), I("greek_yogurt",30,"2 tbsp Greek yogurt")],
  ["Cook and slice the chicken.", "Spread yogurt and mashed avocado on the tortilla.",
   "Add spinach, tomato and chicken, then roll up tightly."])
recipe("lentil-stew", "Hearty lentil stew (4 portions)", "lunch", 40, 4, ["vegetarian", "budget", "meal-prep", "gluten-free"],
  "Cook once, eat four times. Cheap, high in fibre and plant protein.",
  [I("lentils",800,"4 cups cooked lentils (about 300 g dry)"), I("carrot",150,"2 carrots"), I("onion",150,"1 large onion"),
   I("tomato_canned",400,"1 can chopped tomatoes"), I("potato",300,"2 potatoes"), I("olive_oil",20,"1½ tbsp olive oil"),
   I("garlic",12,"4 garlic cloves"), I("egg",200,"4 boiled eggs (1 per portion)")],
  ["Soften onion, carrot and garlic in the oil for 5 minutes.",
   "Add diced potato, tomatoes, lentils and water to cover; simmer 25 minutes.",
   "Season with salt, cumin and paprika. Serve each portion with a boiled egg."])

# ---------------- Dinner ----------------
recipe("salmon-potatoes", "Lemon salmon with potatoes & greens", "dinner", 30, 1, ["gluten-free", "mediterranean"],
  "Omega-3s and quality protein for recovery.",
  [I("salmon",150,"150 g salmon fillet"), I("potato",200,"2 small potatoes"), I("broccoli",120,"1 cup broccoli"),
   I("olive_oil",5,"1 tsp olive oil"), I("lemon",15,"1 tbsp lemon juice")],
  ["Boil the potatoes for 15 minutes.", "Bake the salmon at 200 °C for 12–15 minutes with lemon and salt.",
   "Steam the broccoli and toss the potatoes with olive oil."])
recipe("turkey-stir-fry", "Turkey veggie stir-fry", "dinner", 20, 1, ["high-protein"],
  "Lean protein and a big plate of vegetables.",
  [I("turkey93",150,"150 g lean ground turkey"), I("mixed_veg",200,"2 cups frozen mixed vegetables"),
   I("rice_white",130,"⅔ cup cooked rice"), I("soy_sauce",15,"1 tbsp soy sauce"), I("garlic",6,"2 garlic cloves"),
   I("olive_oil",5,"1 tsp oil")],
  ["Brown the turkey with garlic in the oil.", "Add the vegetables and stir-fry 6–8 minutes.",
   "Season with soy sauce and serve over rice."])
recipe("tofu-quinoa-bowl", "Crispy tofu quinoa bowl", "dinner", 25, 1, ["vegetarian", "gluten-free"],
  "Complete plant protein from tofu and quinoa.",
  [I("tofu",200,"200 g firm tofu"), I("quinoa",185,"1 cup cooked quinoa"), I("broccoli",100,"1 cup broccoli"),
   I("red_pepper",75,"½ red pepper"), I("soy_sauce",15,"1 tbsp soy sauce"), I("olive_oil",7,"½ tbsp oil")],
  ["Press the tofu, cube it and pan-fry in the oil until golden, about 10 minutes.",
   "Stir-fry the broccoli and pepper.", "Serve over quinoa with soy sauce."])
recipe("beef-pasta-bolognese", "Lean beef bolognese (4 portions)", "dinner", 35, 4, ["meal-prep", "bulk"],
  "Family-size batch that freezes well.",
  [I("beef90",500,"500 g lean ground beef"), I("pasta",900,"900 g cooked pasta (about 320 g dry)"),
   I("tomato_canned",800,"2 cans chopped tomatoes"), I("onion",150,"1 large onion"), I("carrot",100,"1 carrot"),
   I("garlic",12,"4 garlic cloves"), I("olive_oil",15,"1 tbsp olive oil"), I("parmesan",40,"40 g parmesan")],
  ["Soften onion, carrot and garlic in the oil.", "Add the beef and brown it.",
   "Add tomatoes and simmer 20 minutes.", "Serve over pasta with parmesan."])
recipe("chicken-mandioca", "Chicken with mandioca & salad", "dinner", 35, 1, ["gluten-free", "budget"],
  "Local-style plate: grilled chicken, boiled mandioca and a fresh salad.",
  [I("chicken",170,"170 g chicken breast"), I("cassava",150,"150 g mandioca"), I("tomato",100,"1 tomato"),
   I("onion",30,"¼ onion"), I("lemon",10,"lemon juice"), I("olive_oil",7,"½ tbsp olive oil")],
  ["Boil the peeled mandioca in salted water for 20 minutes.",
   "Grill the seasoned chicken 6–7 minutes per side.", "Toss tomato and onion with lemon and oil."])

# ---------------- Snacks ----------------
recipe("cottage-fruit", "Cottage cheese & fruit", "snack", 2, 1, ["vegetarian", "no-cook", "cut"],
  "Slow-digesting protein. Good before bed.",
  [I("cottage",200,"200 g cottage cheese"), I("strawberries",100,"1 cup strawberries"), I("walnuts",10,"a few walnuts")],
  ["Top cottage cheese with fruit and walnuts."])
recipe("boiled-eggs-apple", "Boiled eggs & apple", "snack", 12, 1, ["vegetarian", "budget", "gluten-free"],
  "Cheap, portable protein snack.",
  [I("egg",100,"2 boiled eggs"), I("apple",180,"1 apple")],
  ["Boil eggs for 9 minutes, cool in cold water, peel.", "Eat with an apple."])
recipe("trail-mix-yogurt", "Yogurt with nuts & honey", "snack", 2, 1, ["vegetarian", "no-cook"],
  "Easy extra calories and protein between meals.",
  [I("greek_yogurt",170,"170 g Greek yogurt"), I("almonds",25,"a small handful of almonds"), I("honey",10,"2 tsp honey"),
   I("chia",5,"1 tsp chia")],
  ["Stir honey into the yogurt and top with almonds and chia."])
recipe("sardine-toast", "Sardines on toast", "snack", 5, 1, ["budget", "high-protein"],
  "Protein, omega-3 and calcium from the bones, for very little money.",
  [I("bread_ww",80,"2 slices whole-wheat bread"), I("sardines",90,"1 can sardines, drained"), I("tomato",60,"½ tomato"),
   I("lemon",5,"squeeze of lemon")],
  ["Toast the bread.", "Mash sardines with lemon and pile onto the toast with sliced tomato."])
recipe("ricotta-protein-pudding", "Chocolate ricotta protein pudding", "snack", 5, 1, ["vegetarian", "no-cook", "high-protein"],
  "Dessert that helps you hit your protein target.",
  [I("ricotta",150,"150 g part-skim ricotta"), I("whey",15,"½ scoop whey protein"), I("cocoa",8,"1 tbsp cocoa"),
   I("honey",10,"2 tsp honey"), I("strawberries",60,"a few strawberries")],
  ["Whisk ricotta, whey, cocoa and honey until smooth.", "Chill 10 minutes and top with strawberries."])

# ================= Batch 2: more variety =================
# ---- Paraguayan & Latin ----
recipe("vori-vori-light", "Vori vori, lighter (4 portions)", "lunch", 50, 4, ["meal-prep", "gluten-free", "latin"],
  "Paraguay's comforting chicken soup with little cornmeal-and-cheese balls, made leaner with more chicken and vegetables.",
  [I("chicken",500,"500 g chicken breast"), I("cornmeal",120,"120 g yellow cornmeal (harina de maíz)"), I("queso_blanco",80,"80 g queso Paraguay / fresh white cheese"),
   I("egg",50,"1 egg"), I("onion",120,"1 onion"), I("red_pepper",120,"1 red pepper"), I("carrot",100,"1 carrot"),
   I("pumpkin",250,"250 g pumpkin (andai)"), I("olive_oil",15,"1 tbsp oil")],
  ["Soften chopped onion, pepper and carrot in the oil in a large pot.",
   "Add diced chicken, pumpkin and 2 litres of water; simmer 20 minutes.",
   "Mix cornmeal, crumbled cheese, egg and a pinch of salt with a little hot broth into a firm dough; roll into marble-sized balls.",
   "Drop the balls into the simmering soup and cook 10–12 minutes until they float and are tender."])
recipe("bife-koygua", "Bife koygua with rice", "dinner", 25, 1, ["gluten-free", "latin", "high-protein"],
  "Paraguayan 'hidden steak': beef under a blanket of onions and tomato, topped with an egg.",
  [I("sirloin",170,"170 g lean sirloin steak"), I("onion",150,"1 large onion, sliced"), I("tomato",100,"1 tomato"),
   I("egg",50,"1 egg"), I("rice_white",150,"¾ cup cooked rice"), I("olive_oil",7,"½ tbsp oil")],
  ["Season and sear the steak 3 minutes per side; set aside.",
   "In the same pan soften the onion and tomato in the oil for 8 minutes.",
   "Return the steak, cover it with the onions, crack the egg on top and cover until the egg sets.", "Serve with rice."])
recipe("mandio-chyryry", "Mandi'o chyryry (mandioca hash)", "breakfast", 30, 1, ["gluten-free", "latin", "vegetarian", "budget"],
  "Pan-fried mandioca with egg and onion, using far less oil than the classic.",
  [I("cassava",200,"200 g mandioca"), I("egg",100,"2 eggs"), I("onion",60,"½ onion"), I("olive_oil",10,"2 tsp oil"),
   I("cottage1",100,"100 g cottage cheese (on the side)")],
  ["Boil peeled mandioca 20 minutes until tender, drain and roughly mash.",
   "Soften the onion in the oil, add the mandioca and fry until golden.",
   "Stir in the beaten eggs until set. Serve with cottage cheese for extra protein."])
recipe("huevos-rancheros", "Huevos rancheros bowl", "breakfast", 15, 1, ["vegetarian", "gluten-free", "latin"],
  "Eggs, beans, salsa and corn tortillas: a savory start with plenty of fibre.",
  [I("egg",100,"2 eggs"), I("pinto",130,"⅔ cup pinto beans"), I("tortilla_corn",50,"2 small corn tortillas"),
   I("salsa",60,"¼ cup salsa"), I("avocado",40,"¼ avocado"), I("olive_oil",5,"1 tsp oil")],
  ["Warm the beans with a splash of water and mash lightly.", "Fry the eggs in the oil.",
   "Warm the tortillas; top with beans, eggs, salsa and avocado."])
recipe("chicken-fajitas", "Chicken fajita wraps", "lunch", 20, 1, ["high-protein", "latin"],
  "Sizzling peppers and chicken in warm tortillas.",
  [I("chicken",160,"160 g chicken breast, sliced"), I("red_pepper",120,"1 red pepper"), I("onion",80,"½ onion"),
   I("tortilla_corn",75,"3 corn tortillas"), I("greek_yogurt",50,"3 tbsp Greek yogurt"), I("salsa",40,"salsa"), I("olive_oil",7,"½ tbsp oil")],
  ["Season chicken with cumin, paprika and garlic.", "Stir-fry chicken, pepper and onion in the oil for 8 minutes.",
   "Fill warm tortillas and top with yogurt and salsa."])
recipe("beef-stuffed-peppers", "Beef & rice stuffed peppers (4 portions)", "dinner", 45, 4, ["meal-prep", "gluten-free", "high-protein"],
  "Oven-baked peppers filled with lean beef, rice and tomato.",
  [I("beef90",500,"500 g lean ground beef"), I("red_pepper",600,"4 large peppers"), I("rice_brown",400,"2 cups cooked brown rice"),
   I("tomato_canned",400,"1 can chopped tomatoes"), I("onion",120,"1 onion"), I("cheddar_rf",80,"80 g reduced-fat cheese")],
  ["Brown the beef with the onion; stir in rice and half the tomatoes.",
   "Halve and seed the peppers, fill them and pour the rest of the tomatoes around.",
   "Top with cheese and bake at 190 °C for 30 minutes."])

# ---- Asian ----
recipe("shrimp-fried-rice", "Shrimp & egg fried rice", "post-workout", 20, 1, ["high-protein", "asian"],
  "Takeaway flavour with lean shrimp and lots of carbs for recovery.",
  [I("shrimp",150,"150 g shrimp"), I("rice_white",200,"1 cup cooked rice (day-old is best)"), I("egg",50,"1 egg"),
   I("peas",60,"½ cup peas"), I("carrot",50,"½ carrot"), I("soy_sauce",15,"1 tbsp soy sauce"), I("olive_oil",7,"½ tbsp oil"), I("ginger",5,"1 tsp grated ginger")],
  ["Stir-fry the shrimp in half the oil until pink; set aside.", "Scramble the egg, then add the vegetables and ginger.",
   "Add the rice and remaining oil, fry 3 minutes, return the shrimp and season with soy sauce."])
recipe("chicken-curry", "Light chicken curry with rice", "dinner", 35, 1, ["gluten-free", "asian", "high-protein"],
  "Creamy curry with a little coconut milk and plenty of vegetables.",
  [I("chicken",170,"170 g chicken breast"), I("coconut_milk",50,"50 ml coconut milk"), I("tomato_canned",150,"150 g canned tomatoes"),
   I("onion",80,"½ onion"), I("spinach",60,"2 handfuls spinach"), I("curry",6,"2 tsp curry powder"), I("rice_white",150,"¾ cup cooked rice"),
   I("greek_yogurt",50,"3 tbsp Greek yogurt")],
  ["Soften the onion with the curry powder for 3 minutes.", "Add diced chicken and brown it.",
   "Add tomatoes and coconut milk; simmer 15 minutes. Stir in spinach.", "Serve over rice with a spoon of yogurt."])
recipe("soba-tofu-salad", "Soba noodle & tofu salad", "lunch", 20, 1, ["vegetarian", "asian", "no-cook"],
  "Cold buckwheat noodles with crisp vegetables and tofu.",
  [I("soba",200,"200 g cooked soba noodles"), I("tofu",150,"150 g firm tofu"), I("edamame",75,"½ cup edamame"),
   I("cabbage",80,"1 cup shredded cabbage"), I("carrot",50,"½ carrot"), I("soy_sauce",15,"1 tbsp soy sauce"), I("lemon",10,"lime/lemon juice"),
   I("peanuts",10,"1 tbsp chopped peanuts")],
  ["Cook and rinse the noodles under cold water.", "Cube the tofu (pan-fry it if you like it crisp).",
   "Toss everything with soy sauce and citrus; top with peanuts."])
recipe("beef-broccoli", "Beef & broccoli stir-fry", "dinner", 20, 1, ["high-protein", "asian"],
  "Lean steak strips with broccoli in a ginger-soy sauce.",
  [I("sirloin",160,"160 g lean sirloin, thin strips"), I("broccoli",200,"2 cups broccoli"), I("rice_white",150,"¾ cup cooked rice"),
   I("soy_sauce",20,"1½ tbsp soy sauce"), I("ginger",5,"1 tsp ginger"), I("garlic",6,"2 garlic cloves"), I("olive_oil",7,"½ tbsp oil"), I("honey",7,"1 tsp honey")],
  ["Sear the beef in hot oil 2 minutes; remove.", "Stir-fry broccoli, garlic and ginger 4 minutes with a splash of water.",
   "Return the beef, add soy sauce and honey, toss and serve over rice."])
recipe("edamame-snack", "Salted edamame", "snack", 6, 1, ["vegan", "vegetarian", "gluten-free", "high-protein"],
  "A bowl of plant protein in five minutes.",
  [I("edamame",150,"1 cup shelled edamame"), I("lemon",5,"squeeze of lemon")],
  ["Boil or microwave the edamame 4 minutes.", "Season with salt and lemon."])

# ---- Mediterranean ----
recipe("greek-chicken-pita", "Greek chicken pita with tzatziki", "lunch", 20, 1, ["mediterranean", "high-protein"],
  "Lemon-oregano chicken, crunchy salad and a yogurt-cucumber sauce.",
  [I("chicken",150,"150 g chicken breast"), I("pita_ww",64,"1 whole-wheat pita"), I("greek_yogurt",80,"80 g Greek yogurt"),
   I("cucumber",80,"½ cucumber"), I("tomato",60,"½ tomato"), I("onion",20,"red onion slices"), I("lemon",10,"lemon juice"), I("olive_oil",5,"1 tsp olive oil")],
  ["Marinate the chicken in lemon, oregano and oil; grill 6 minutes per side.",
   "Grate half the cucumber into the yogurt with garlic and salt for tzatziki.",
   "Fill the pita with chicken, tomato, onion, the rest of the cucumber and tzatziki."])
recipe("baked-cod-sweet-potato", "Baked cod with sweet potato wedges", "dinner", 35, 1, ["gluten-free", "mediterranean", "cut"],
  "Very lean white fish with crispy oven wedges.",
  [I("cod",200,"200 g cod fillet"), I("sweet_potato",200,"1 medium sweet potato"), I("green_beans",120,"1 cup green beans"),
   I("olive_oil",10,"2 tsp olive oil"), I("lemon",15,"lemon")],
  ["Cut sweet potato into wedges, toss with half the oil and bake at 210 °C for 25 minutes.",
   "Add the cod (with lemon, salt and herbs) to the tray for the last 12 minutes.", "Steam the green beans and serve."])
recipe("tuna-quinoa-salad", "Tuna & quinoa power salad", "lunch", 10, 1, ["gluten-free", "mediterranean", "high-protein", "no-cook"],
  "Make-ahead salad that holds up well in a lunchbox.",
  [I("tuna",120,"1 can tuna, drained"), I("quinoa",150,"¾ cup cooked quinoa"), I("chickpeas",80,"⅓ cup chickpeas"),
   I("cucumber",80,"½ cucumber"), I("tomato",80,"cherry tomatoes"), I("olive_oil",10,"2 tsp olive oil"), I("lemon",15,"1 tbsp lemon juice")],
  ["Toss everything together and season with salt, pepper and herbs."])
recipe("shrimp-zucchini-pasta", "Garlic shrimp & zucchini pasta", "dinner", 20, 1, ["mediterranean", "high-protein"],
  "Light, lemony pasta with lots of protein.",
  [I("pasta_ww",180,"180 g cooked whole-wheat pasta"), I("shrimp",150,"150 g shrimp"), I("zucchini",150,"1 zucchini"),
   I("garlic",9,"3 garlic cloves"), I("olive_oil",10,"2 tsp olive oil"), I("lemon",10,"lemon juice"), I("parmesan",10,"1 tbsp parmesan")],
  ["Cook the pasta.", "Sauté garlic and sliced zucchini in the oil 4 minutes; add shrimp until pink.",
   "Toss with pasta, lemon and parmesan."])
recipe("hummus-plate", "Hummus snack plate", "snack", 5, 1, ["vegan", "vegetarian", "mediterranean", "no-cook"],
  "Dips and crunch between meals.",
  [I("hummus",60,"4 tbsp hummus"), I("pita_ww",32,"½ whole-wheat pita"), I("carrot",80,"1 carrot"), I("cucumber",80,"½ cucumber")],
  ["Cut vegetables into sticks and pita into triangles; dip."])
recipe("couscous-chicken", "Lemon chicken couscous", "post-workout", 20, 1, ["mediterranean", "high-protein"],
  "Fast carbs and lean protein ready in 20 minutes.",
  [I("chicken",150,"150 g chicken breast"), I("couscous",200,"1 cup cooked couscous"), I("zucchini",100,"½ zucchini"),
   I("red_pepper",80,"½ pepper"), I("olive_oil",7,"½ tbsp olive oil"), I("lemon",15,"lemon juice")],
  ["Pour boiling water over the couscous, cover 5 minutes, fluff.", "Grill the chicken and vegetables.",
   "Mix with couscous, lemon and olive oil."])

# ---- Vegan & vegetarian ----
recipe("sweet-potato-chili", "Black bean & sweet potato chili (4 portions)", "lunch", 45, 4, ["vegan", "vegetarian", "meal-prep", "gluten-free", "budget"],
  "Hearty plant-based chili that freezes perfectly.",
  [I("black_beans",500,"2½ cups black beans"), I("pinto",250,"1¼ cups pinto beans"), I("sweet_potato",400,"2 sweet potatoes"),
   I("tomato_canned",800,"2 cans tomatoes"), I("onion",150,"1 onion"), I("red_pepper",150,"1 pepper"), I("olive_oil",15,"1 tbsp oil"),
   I("corn",150,"1 cup corn")],
  ["Soften onion and pepper in the oil.", "Add diced sweet potato, spices (cumin, paprika, chili) and tomatoes; simmer 15 minutes.",
   "Add beans and corn; simmer 15 more minutes until thick."])
recipe("lentil-bolognese", "Lentil bolognese", "dinner", 30, 1, ["vegan", "vegetarian", "budget"],
  "All the comfort of bolognese with plant protein.",
  [I("lentils",200,"1 cup cooked lentils"), I("pasta_ww",180,"180 g cooked whole-wheat pasta"), I("tomato_canned",200,"200 g canned tomatoes"),
   I("mushrooms",80,"mushrooms"), I("onion",60,"½ onion"), I("carrot",50,"½ carrot"), I("olive_oil",7,"½ tbsp olive oil")],
  ["Soften onion, carrot and mushrooms in the oil.", "Add lentils and tomatoes; simmer 15 minutes.", "Serve over pasta."])
recipe("tofu-scramble-wrap", "Tofu scramble breakfast wrap", "breakfast", 15, 1, ["vegan", "vegetarian"],
  "Egg-free scramble with turmeric, spinach and peppers.",
  [I("tofu",200,"200 g firm tofu"), I("tortilla",60,"1 flour tortilla"), I("spinach",40,"handful of spinach"),
   I("red_pepper",60,"½ pepper"), I("olive_oil",5,"1 tsp oil"), I("salsa",30,"salsa")],
  ["Crumble the tofu into a hot pan with the oil, turmeric, salt and pepper.", "Add pepper and spinach and cook 5 minutes.",
   "Wrap in the tortilla with salsa."])
recipe("chickpea-curry", "Chickpea & spinach curry", "dinner", 25, 1, ["vegan", "vegetarian", "gluten-free", "budget"],
  "Fragrant, filling and ready in 25 minutes.",
  [I("chickpeas",200,"1 cup chickpeas"), I("spinach_frozen",100,"100 g frozen spinach"), I("tomato_canned",200,"200 g canned tomatoes"),
   I("coconut_milk",40,"40 ml coconut milk"), I("onion",60,"½ onion"), I("curry",6,"2 tsp curry powder"), I("rice_brown",150,"¾ cup brown rice")],
  ["Soften the onion with curry powder.", "Add tomatoes, chickpeas, spinach and coconut milk; simmer 15 minutes.", "Serve with rice."])

# ---- More breakfasts ----
recipe("ham-egg-muffins", "Ham & cheese egg muffins (6 muffins)", "breakfast", 25, 3, ["meal-prep", "gluten-free", "high-protein", "cut"],
  "Bake a batch on Sunday; two muffins per portion.",
  [I("egg",300,"6 eggs"), I("egg_white",132,"4 egg whites"), I("ham",120,"120 g lean ham"), I("spinach",60,"2 handfuls spinach"),
   I("red_pepper",80,"½ pepper"), I("cheddar_rf",45,"45 g reduced-fat cheese")],
  ["Whisk eggs and whites; stir in chopped ham, spinach, pepper and cheese.",
   "Pour into 6 greased muffin cups.", "Bake at 180 °C for 20 minutes. Keeps 4 days in the fridge."])
recipe("banana-protein-pancakes", "Banana protein pancakes", "breakfast", 15, 1, ["vegetarian", "high-protein"],
  "Three ingredients plus a scoop of whey.",
  [I("banana",118,"1 ripe banana"), I("egg",100,"2 eggs"), I("oats",40,"40 g oats"), I("whey",15,"½ scoop whey"),
   I("greek_yogurt",80,"80 g Greek yogurt (topping)"), I("honey",7,"1 tsp honey")],
  ["Blend banana, eggs, oats and whey.", "Cook small pancakes 2 minutes per side.", "Top with yogurt and honey."])
recipe("mango-chia-pudding", "Mango chia yogurt pudding", "breakfast", 5, 1, ["vegetarian", "no-cook", "meal-prep", "gluten-free"],
  "Tropical overnight pudding: make it the evening before.",
  [I("greek_yogurt",170,"170 g Greek yogurt"), I("milk",100,"100 ml low-fat milk"), I("chia",20,"2 tbsp chia seeds"),
   I("mango",120,"½ mango, diced"), I("honey",7,"1 tsp honey")],
  ["Stir chia, yogurt, milk and honey together.", "Refrigerate at least 4 hours.", "Top with mango."])
recipe("cottage-toast", "Savory cottage cheese toast", "breakfast", 5, 1, ["vegetarian", "high-protein", "cut"],
  "Quick, high-protein toast with tomato and pepper.",
  [I("bread_ww",80,"2 slices whole-wheat bread"), I("cottage1",150,"150 g cottage cheese"), I("tomato",80,"1 small tomato"),
   I("pumpkin_seeds",8,"1 tbsp pumpkin seeds")],
  ["Toast the bread.", "Top with cottage cheese, sliced tomato, black pepper and pumpkin seeds."])

# ---- Pre/post-workout ----
recipe("date-energy-bites", "Date & oat energy bites (10 bites)", "pre-workout", 15, 5, ["vegetarian", "no-cook", "meal-prep"],
  "Two bites give quick carbs 30–45 minutes before training.",
  [I("dates",150,"8 Medjool dates, pitted"), I("oats",80,"80 g oats"), I("almonds",40,"40 g almonds"),
   I("cocoa",10,"1 tbsp cocoa"), I("whey",30,"1 scoop whey protein")],
  ["Blitz everything in a food processor until sticky.", "Roll into 10 balls and refrigerate."])
recipe("tropical-smoothie", "Tropical yogurt smoothie", "pre-workout", 5, 1, ["vegetarian", "no-cook", "gluten-free"],
  "Light and refreshing before a morning session.",
  [I("mango",100,"½ mango"), I("pineapple",100,"1 cup pineapple"), I("greek_yogurt",150,"150 g Greek yogurt"),
   I("orange",100,"juice of 1 orange (or 1 orange)")],
  ["Blend with ice until smooth."])
recipe("apple-pb", "Apple slices with peanut butter", "pre-workout", 3, 1, ["vegan", "vegetarian", "no-cook", "gluten-free", "budget"],
  "Simple carbs plus a little fat for steady energy.",
  [I("apple",180,"1 apple"), I("peanut_butter",16,"1 tbsp peanut butter")],
  ["Slice the apple and dip in peanut butter."])
recipe("choc-milk-recovery", "Chocolate milk & banana", "post-workout", 2, 1, ["vegetarian", "no-cook", "budget"],
  "Classic, cheap recovery: protein plus carbs.",
  [I("milk",400,"400 ml low-fat milk"), I("cocoa",10,"1 tbsp cocoa"), I("honey",15,"1 tbsp honey"), I("banana",118,"1 banana")],
  ["Shake or blend milk, cocoa and honey.", "Have it with a banana."])
recipe("pork-sweet-potato", "Pork tenderloin, sweet potato & greens", "post-workout", 35, 1, ["gluten-free", "high-protein"],
  "Lean pork is as lean as chicken breast and makes a nice change.",
  [I("pork_tenderloin",170,"170 g pork tenderloin"), I("sweet_potato_baked",200,"1 baked sweet potato"), I("kale",60,"2 cups kale"),
   I("olive_oil",7,"½ tbsp olive oil"), I("garlic",6,"2 garlic cloves")],
  ["Season and roast the pork at 200 °C for 20–25 minutes (63 °C inside); rest 5 minutes.",
   "Sauté kale with garlic in the oil.", "Serve with the sweet potato."])

# ---- Snacks & desserts ----
recipe("protein-mug-cake", "Chocolate protein mug cake", "snack", 5, 1, ["vegetarian", "high-protein"],
  "Dessert in 90 seconds.",
  [I("whey",30,"1 scoop whey"), I("oats",20,"2 tbsp oat flour/oats"), I("egg",50,"1 egg"), I("cocoa",8,"1 tbsp cocoa"),
   I("milk",40,"3 tbsp milk"), I("dark_choc",10,"a square of dark chocolate")],
  ["Mix everything except the chocolate in a mug.", "Push the chocolate into the middle.", "Microwave 60–90 seconds."])
recipe("frozen-yogurt-bark", "Frozen yogurt berry bark (4 portions)", "snack", 10, 4, ["vegetarian", "gluten-free", "meal-prep"],
  "Sweet, cold and high in protein.",
  [I("greek_yogurt",500,"500 g Greek yogurt"), I("honey",30,"2 tbsp honey"), I("strawberries",150,"1 cup strawberries"),
   I("blueberries",100,"¾ cup blueberries"), I("dark_choc",30,"30 g dark chocolate, chopped")],
  ["Mix yogurt and honey and spread on a lined tray.", "Scatter berries and chocolate on top.",
   "Freeze 3 hours, then break into pieces."])
recipe("mackerel-rice-cakes", "Mackerel & avocado rice cakes", "snack", 5, 1, ["gluten-free", "high-protein", "budget"],
  "Omega-3 rich snack from a can.",
  [I("rice_cake",27,"3 rice cakes"), I("mackerel",100,"100 g canned mackerel"), I("avocado",30,"a little avocado"), I("lemon",5,"lemon")],
  ["Mash mackerel with lemon and pepper.", "Spread avocado on the rice cakes and top with mackerel."])
recipe("cottage-pineapple", "Cottage cheese with pineapple & flax", "snack", 2, 1, ["vegetarian", "no-cook", "gluten-free", "cut"],
  "Night-time protein with a sweet touch.",
  [I("cottage1",200,"200 g cottage cheese"), I("pineapple",100,"1 cup pineapple"), I("flax",7,"1 tbsp ground flaxseed")],
  ["Top cottage cheese with pineapple and flax."])

out = []
for r in R:
    tot = [0.0, 0.0, 0.0, 0.0]
    for ing in r["ingredients"]:
        _, kcal, p, c, f = USDA[ing["key"]]
        g = ing["grams"] / 100
        for i, v in enumerate((kcal, p, c, f)): tot[i] += v * g
    s = r["servings"]
    kcal, p, c, f = (round(x / s) for x in tot)
    tags = set(r["tags"])
    if p * 4 / max(kcal, 1) >= 0.30: tags.add("high-protein")
    if kcal <= 450 and p >= 25: tags.add("cut")
    if kcal >= 600: tags.add("bulk")
    r2 = dict(r)
    r2["tags"] = sorted(tags)
    r2["kcal"], r2["protein"], r2["carbs"], r2["fat"] = kcal, p, c, f
    r2["ingredients"] = [dict(label=i["label"], grams=i["grams"], usda=USDA[i["key"]][0]) for i in r["ingredients"]]
    out.append(r2)

json.dump(out, open(sys.argv[1], "w"), ensure_ascii=False, indent=1)
for r in out:
    print(f'{r["meal"]:13} {r["name"][:40]:40} {r["kcal"]:4} kcal P{r["protein"]:3} C{r["carbs"]:3} F{r["fat"]:3}  {",".join(r["tags"])}')
