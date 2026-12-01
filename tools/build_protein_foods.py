"""Builds app/src/main/assets/protein_foods.json: common protein foods per typical portion.

Uses the same USDA FoodData Central SR Legacy values as build_recipes.py.
"""
import json, sys, importlib.util

spec = importlib.util.spec_from_file_location("br", sys.argv[2] if len(sys.argv) > 2 else "tools/build_recipes.py")
src = open(spec.origin).read()
USDA = {}
exec(src[src.index("USDA = {"):src.index("\ndef I(")], {}, ns := {})
USDA = ns["USDA"]

# key, display name, portion label, grams, kind (animal/plant/supplement), budget-friendly
FOODS = [
    ("egg", "Eggs", "2 large eggs", 100, "animal", True),
    ("egg_white", "Egg whites", "4 egg whites", 132, "animal", True),
    ("chicken", "Chicken breast", "150 g raw", 150, "animal", False),
    ("chicken_thigh", "Chicken thigh (skinless)", "150 g raw", 150, "animal", True),
    ("beef90", "Lean ground beef (90%)", "150 g raw", 150, "animal", False),
    ("sirloin", "Lean steak (sirloin)", "150 g raw", 150, "animal", False),
    ("pork_tenderloin", "Pork tenderloin", "150 g raw", 150, "animal", False),
    ("tuna", "Tuna, canned in water", "1 can (120 g drained)", 120, "animal", True),
    ("sardines", "Sardines, canned", "1 can (90 g drained)", 90, "animal", True),
    ("mackerel", "Mackerel, canned", "100 g", 100, "animal", True),
    ("tilapia", "Tilapia / white fish", "150 g raw", 150, "animal", False),
    ("salmon", "Salmon", "150 g raw", 150, "animal", False),
    ("greek_yogurt", "Greek yogurt, plain nonfat", "170 g pot", 170, "animal", False),
    ("cottage1", "Cottage cheese (1%)", "200 g", 200, "animal", False),
    ("milk", "Low-fat milk", "1 glass (250 ml)", 250, "animal", True),
    ("queso_blanco", "Queso Paraguay / white cheese", "50 g", 50, "animal", False),
    ("mozzarella", "Mozzarella (part skim)", "50 g", 50, "animal", False),
    ("lentils", "Lentils, cooked", "1 cup (200 g)", 200, "plant", True),
    ("black_beans", "Black beans, cooked", "1 cup (170 g)", 170, "plant", True),
    ("chickpeas", "Chickpeas, cooked", "1 cup (165 g)", 165, "plant", True),
    ("pinto", "Pinto/poroto beans, cooked", "1 cup (170 g)", 170, "plant", True),
    ("tofu", "Tofu, firm", "150 g", 150, "plant", False),
    ("edamame", "Edamame", "1 cup (150 g)", 150, "plant", False),
    ("peanuts", "Peanuts (maní), roasted", "30 g handful", 30, "plant", True),
    ("peanut_butter", "Peanut butter", "2 tbsp (32 g)", 32, "plant", True),
    ("pumpkin_seeds", "Pumpkin seeds", "30 g", 30, "plant", False),
    ("almonds", "Almonds", "30 g", 30, "plant", False),
    ("oats", "Oats", "60 g dry", 60, "plant", True),
    ("quinoa", "Quinoa, cooked", "1 cup (185 g)", 185, "plant", False),
    ("whey", "Whey protein powder", "1 scoop (30 g)", 30, "supplement", False),
]

out = []
for key, name, portion, grams, kind, budget in FOODS:
    _, kcal, p, c, f = USDA[key]
    g = grams / 100
    out.append(dict(id=key, name=name, portion=portion, grams=grams, kind=kind, budget=budget,
                    protein=round(p * g, 1), kcal=round(kcal * g), usda=USDA[key][0]))
json.dump(out, open(sys.argv[1], "w"), ensure_ascii=False, indent=1)
for o in sorted(out, key=lambda o: -o["protein"]):
    print(f'{o["name"][:32]:32} {o["portion"][:22]:22} {o["protein"]:5} g  {o["kcal"]:4} kcal  {round(o["protein"]*100/o["kcal"],1):5} g/100kcal')
