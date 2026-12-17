"""Penguin Café JSON: models, blockstates, lang, loot, recipes, tags.  python -I res.py"""
import json, os, shutil

HERE = os.path.dirname(os.path.abspath(__file__))
R = os.path.join(HERE, "resources")
A = os.path.join(R, "assets", "penguincafe")
D = os.path.join(R, "data")
NS = "penguincafe"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


for sub in ("models", "blockstates", "lang"):
    shutil.rmtree(os.path.join(A, sub), ignore_errors=True)
for sub in ("recipe", "loot_table", "tags"):
    shutil.rmtree(os.path.join(D, NS, sub), ignore_errors=True)
shutil.rmtree(os.path.join(D, "neoforge"), ignore_errors=True)
shutil.rmtree(os.path.join(D, "minecraft"), ignore_errors=True)

# ---------------------------------------------------------------- names
NAMES = {
    "green_coffee_beans": "Green Coffee Beans", "light_roast_beans": "Light Roast Beans", "medium_roast_beans": "Medium Roast Beans",
    "dark_roast_beans": "Dark Roast Beans", "burnt_coffee_beans": "Burnt Coffee Beans", "spent_coffee_grounds": "Spent Coffee Grounds",
    "cascara": "Cascara", "moka_espresso": "Moka Espresso", "turkish_coffee": "Turkish Coffee", "cascara_tea": "Cascara Tea",
    "cafe_de_olla": "Café de Olla", "egg_coffee": "Vietnamese Egg Coffee", "cafe_bombon": "Café Bombón", "dalgona_coffee": "Dalgona Coffee",
    "mocha": "Mocha", "arcane_espresso": "Arcane Espresso", "mana_mocha": "Mana Mocha", "ristretto_elixir": "Ristretto Elixir",
    "cold_brew_of_focus": "Cold Brew of Focus", "cosmic_latte": "Cosmic Latte", "caramel_magic_latte": "Caramel Magic Latte", "cosmic_london_fog": "Cosmic London Fog", "espresso_ink": "Espresso Ink",
    "cup_of_grounds": "Cup of Grounds", "baristas_grimoire": "Barista's Grimoire", "tiramisu_slice": "Tiramisu",
    "coffee_glazed_ham": "Coffee-Glazed Ham", "coffee_rubbed_steak": "Coffee-Rubbed Steak", "mocha_pancakes": "Mocha Pancakes",
    "espresso_brownie": "Espresso Brownie", "coffee_cake_slice": "Slice of Coffee Cake", "penguin_affogato": "Penguin Affogato",
    # brew.4: five more coffees
    "pumpkin_spice_latte": "Pumpkin Spice Latte", "greek_frappe": "Greek Frappé", "cafe_cubano": "Café Cubano",
    "yuanyang": "Yuanyang", "espresso_romano": "Espresso Romano",
    # teas for her
    "starlit_chai": "Starlit Chai", "aurora_matcha_latte": "Aurora Matcha Latte", "nebula_rose_tea": "Nebula Rose Tea",
    "twilight_butterfly_pea_tea": "Twilight Butterfly Pea Tea",
}
BLOCKS = {"moka_pot": "Moka Pot", "cezve": "Cezve", "penguin_cafe_table": "Penguin Café Table", "tiramisu": "Tiramisu Feast",
          "coffee_glazed_ham_block": "Coffee-Glazed Ham Feast", "coffee_cake": "Coffee Cake"}
EFFECTS = {"perked_up": "Perked Up", "jitters": "Jitters", "arcane_focus": "Arcane Focus", "ristretto_rush": "Ristretto Rush",
           "cold_focus": "Cold Focus", "cosmic_focus": "Cosmic Focus", "caramel_focus": "Caramel Focus", "coffee_hour": "Coffee Hour", "omen_crown": "Omen: the Crown",
           "omen_bird": "Omen: the Bird", "omen_fish": "Omen: the Fish", "omen_horseshoe": "Omen: the Horseshoe"}
FLUIDS = ["moka_espresso", "arcane_espresso", "mana_mocha", "ristretto_elixir", "cold_brew_of_focus", "cosmic_latte", "caramel_magic_latte", "espresso_ink"]

lang = {"itemGroup.penguincafe.main": "Penguin Café"}
for k, v in NAMES.items():
    lang[f"item.{NS}.{k}"] = v
for k, v in BLOCKS.items():
    lang[f"block.{NS}.{k}"] = v
    lang[f"item.{NS}.{k}"] = v
for k, v in EFFECTS.items():
    lang[f"effect.{NS}.{k}"] = v
for k in FLUIDS:
    lang[f"fluid_type.{NS}.{k}"] = NAMES[k]
w(os.path.join(A, "lang", "en_us.json"), lang)

# ---------------------------------------------------------------- item models
for k in NAMES:
    w(os.path.join(A, "models", "item", k + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{k}"}})
for k in ("tiramisu", "coffee_cake"):
    w(os.path.join(A, "models", "item", k + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{k}"}})
w(os.path.join(A, "models", "item", "coffee_glazed_ham_block.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/coffee_glazed_ham_block"}})
for k in ("moka_pot", "cezve", "penguin_cafe_table"):
    w(os.path.join(A, "models", "item", k + ".json"), {"parent": f"{NS}:block/{k}"})


# ---------------------------------------------------------------- block models
def faces(tex, uv=None, up=None, down=None):
    f = {}
    for side in ("north", "south", "east", "west"):
        f[side] = {"texture": tex} | ({"uv": uv} if uv else {})
    f["up"] = {"texture": up or tex}
    f["down"] = {"texture": down or tex}
    return f


def el(frm, to, tex, **kw):
    return {"from": frm, "to": to, "faces": faces(tex, **kw)}


moka = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
        "textures": {"particle": f"{NS}:block/moka_pot", "pot": f"{NS}:block/moka_pot", "handle": f"{NS}:block/moka_pot_handle"},
        # brew.3: eight-sided (two crossed boxes per chamber), the waist where the halves screw together, a lid with a
        # black knob, a pointed spout at the front and the black handle at the side
        # brew.9: an hourglass, as a real moka pot: each chamber flares away from the joint, a dark seal ring between
        "elements": [el([5, 0, 6], [11, 1, 10], "#pot"), el([6, 0, 5], [10, 1, 11], "#pot"),
                     el([5.5, 1, 6.5], [10.5, 4, 9.5], "#pot"), el([6.5, 1, 5.5], [9.5, 4, 10.5], "#pot"),
                     el([6, 4, 6.5], [10, 5, 9.5], "#handle"), el([6.5, 4, 6], [9.5, 5, 10], "#handle"),
                     el([5.5, 5, 6.5], [10.5, 7, 9.5], "#pot"), el([6.5, 5, 5.5], [9.5, 7, 10.5], "#pot"),
                     el([4.5, 7, 6], [11.5, 9, 10], "#pot"), el([6, 7, 4.5], [10, 9, 11.5], "#pot"),
                     el([5, 9, 6.5], [11, 9.5, 9.5], "#pot"), el([6.5, 9, 5], [9.5, 9.5, 11], "#pot"),
                     el([6, 9.5, 6.5], [10, 10, 9.5], "#pot"), el([6.5, 9.5, 6], [9.5, 10, 10], "#pot"),
                     el([7.5, 10, 7.5], [8.5, 11, 8.5], "#handle"),
                     el([4.8, 2, 7.5], [5.5, 3, 8.5], "#pot"),   # the safety valve on the boiler
                     el([7, 7.5, 3.5], [9, 9, 4.5], "#pot"), el([7.5, 8.5, 2.7], [8.5, 9.2, 3.5], "#pot"),
                     el([11.5, 8, 7.5], [13, 9, 8.5], "#handle"), el([12, 5, 7.5], [13, 9, 8.5], "#handle"),
                     el([10.5, 5, 7.5], [12, 6, 8.5], "#handle")],
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 1, 0], "scale": [1.2, 1.2, 1.2]},
                    "ground": {"translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
                    "fixed": {"scale": [1, 1, 1]},
                    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.6, 0.6, 0.6]},
                    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]}}}
w(os.path.join(A, "models", "block", "moka_pot.json"), moka)
def cezve_model(inside):
    """brew.3: the coffee sits a pixel below a rim; empty it shows the dark copper inside, ready it foams."""
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {"particle": f"{NS}:block/cezve", "pot": f"{NS}:block/cezve", "handle": f"{NS}:block/cezve_handle", "inside": f"{NS}:block/{inside}"},
            # brew.4: a wide belly, a waist under the brass rim, the pouring lip, a handle that thickens into a grip
            # brew.11: shaped like a real cezve: a narrow foot, the widest belly low down, a sloped shoulder, a narrow
            # neck (the coffee a pixel under the rim) and a flared rim around it
            "elements": [el([5.5, 0, 5.5], [10.5, 1, 10.5], "#pot"), el([4.75, 1, 4.75], [11.25, 3, 11.25], "#pot"),
                         el([5.25, 3, 5.25], [10.75, 4, 10.75], "#pot"), el([6, 4, 6], [10, 5, 10], "#pot", up="#inside"),
                         el([5, 5, 5], [11, 6, 6], "#pot"), el([5, 5, 10], [11, 6, 11], "#pot"),
                         el([5, 5, 6], [6, 6, 10], "#pot"), el([10, 5, 6], [11, 6, 10], "#pot"),
                         el([4.5, 5, 7], [5, 6, 9], "#pot"), el([10.75, 3, 7.5], [13, 4, 8.5], "#handle"),
                         el([13, 3, 7.25], [16, 4.5, 8.75], "#handle")],
            "display": moka["display"]}


w(os.path.join(A, "models", "block", "cezve.json"), cezve_model("cezve_inside"))
w(os.path.join(A, "models", "block", "cezve_full.json"), cezve_model("coffee_inside"))
DRAPE = {"uv": [0, 0, 16, 2], "texture": "#drape"}
table = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
         "textures": {"particle": f"{NS}:block/cafe_table_wood", "top": f"{NS}:block/cafe_table_top", "wood": f"{NS}:block/cafe_table_wood",
                      "metal": f"{NS}:block/cafe_table_metal", "drape": f"{NS}:block/cafe_table_drape"},
         "elements": [el([0, 13.5, 0], [16, 16, 16], "#top", down="#wood"), el([7, 1, 7], [9, 12, 9], "#metal"),
                      # brew.4: a round (eight-sided) cast foot and a collar under the top
                      el([4, 0, 5], [12, 1, 11], "#metal"), el([5, 0, 4], [11, 1, 12], "#metal"), el([6.5, 1, 6.5], [9.5, 1.5, 9.5], "#metal"),
                      el([6, 12, 6], [10, 13.5, 10], "#metal"),
                      # brew.11: a cast ring half way up the pole, as on a bistro table
                      el([6.5, 6, 6.5], [9.5, 7, 9.5], "#metal"),
                      # brew.3: the cloth hangs a little over each edge (flat, cut out at the scalloped hem)
                      {"from": [0, 11.5, -0.05], "to": [16, 13.5, -0.05], "faces": {"north": DRAPE, "south": DRAPE}},
                      {"from": [0, 11.5, 16.05], "to": [16, 13.5, 16.05], "faces": {"south": DRAPE, "north": DRAPE}},
                      {"from": [-0.05, 11.5, 0], "to": [-0.05, 13.5, 16], "faces": {"west": DRAPE, "east": DRAPE}},
                      {"from": [16.05, 11.5, 0], "to": [16.05, 13.5, 16], "faces": {"east": DRAPE, "west": DRAPE}}]}
w(os.path.join(A, "models", "block", "penguin_cafe_table.json"), table)


def tiramisu_stage(n):
    depth = {0: 13, 1: 10.5, 2: 8, 3: 5.5}[n]
    tray = {"from": [1, 0, 1], "to": [15, 2, 15], "faces": {
        "north": {"uv": [1, 14, 15, 16], "texture": "#tray"}, "east": {"uv": [1, 14, 15, 16], "texture": "#tray"},
        "south": {"uv": [1, 14, 15, 16], "texture": "#tray"}, "west": {"uv": [1, 14, 15, 16], "texture": "#tray"},
        "up": {"uv": [1, 1, 15, 15], "texture": "#tray"}, "down": {"uv": [1, 1, 15, 15], "texture": "#tray_bottom"}}}
    cake = {"from": [3, 2, 3], "to": [13, 8, depth], "faces": {
        "north": {"uv": [3, 8, 13, 14], "texture": "#side"}, "south": {"uv": [3, 8, 13, 14], "texture": "#side"},
        "east": {"uv": [3, 8, 13, 14], "texture": "#side"}, "west": {"uv": [3, 8, 13, 14], "texture": "#side"},
        "up": {"texture": "#top"}, "down": {"texture": "#side"}}}
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {"particle": f"{NS}:block/tiramisu_top", "tray": "farmersdelight:block/tray", "tray_bottom": "farmersdelight:block/tray_bottom",
                         "top": f"{NS}:block/tiramisu_top", "side": f"{NS}:block/tiramisu_side"},
            "elements": [tray, cake]}


for n in range(4):
    w(os.path.join(A, "models", "block", f"tiramisu_stage{n}.json"), tiramisu_stage(n))
HAM_TEX = {"particle": f"{NS}:block/coffee_glazed_ham", "ham": f"{NS}:block/coffee_glazed_ham", "details": f"{NS}:block/coffee_glazed_ham_details"}
for n in range(4):
    w(os.path.join(A, "models", "block", f"coffee_glazed_ham_block_stage{n}.json"),
      {"parent": f"farmersdelight:block/honey_glazed_ham_block_stage{n}", "textures": HAM_TEX})
w(os.path.join(A, "models", "block", "coffee_glazed_ham_block_leftovers.json"),
  {"parent": "farmersdelight:block/honey_glazed_ham_block_leftovers", "textures": {"details": f"{NS}:block/coffee_glazed_ham_details"}})
PIE = {"bottom": "farmersdelight:block/pie_bottom", "side": "farmersdelight:block/pie_side", "top": f"{NS}:block/coffee_cake_top", "inner": f"{NS}:block/coffee_cake_inner"}
w(os.path.join(A, "models", "block", "coffee_cake.json"), {"parent": "farmersdelight:block/template_pie", "textures": {k: PIE[k] for k in ("bottom", "side", "top")}})
for n in (1, 2, 3):
    w(os.path.join(A, "models", "block", f"coffee_cake_slice{n}.json"), {"parent": f"farmersdelight:block/template_pie_slice{n}", "textures": PIE})

# ---------------------------------------------------------------- blockstates
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def var(model, face):
    v = {"model": model}
    if ROT[face]:
        v["y"] = ROT[face]
    return v


bs = {"variants": {}}
for name in ("moka_pot", "cezve"):
    bs = {"variants": {}}
    for face in ROT:
        for brewing in ("false", "true"):
            for cups in range(4):
                model = f"{NS}:block/cezve_full" if name == "cezve" and cups > 0 else f"{NS}:block/{name}"
                bs["variants"][f"brewing={brewing},cups={cups},facing={face}"] = var(model, face)
    w(os.path.join(A, "blockstates", name + ".json"), bs)
w(os.path.join(A, "blockstates", "penguin_cafe_table.json"), {"variants": {"": {"model": f"{NS}:block/penguin_cafe_table"}}})
bs = {"variants": {}}
for face in ROT:
    for s in range(5):
        bs["variants"][f"facing={face},servings={s}"] = var(f"{NS}:block/tiramisu_stage{ {4: 0, 3: 1, 2: 2, 1: 3, 0: 3}[s] }", face)
w(os.path.join(A, "blockstates", "tiramisu.json"), bs)
bs = {"variants": {}}
for face in ROT:
    for s in range(5):
        m = "coffee_glazed_ham_block_leftovers" if s == 0 else f"coffee_glazed_ham_block_stage{4 - s}"
        bs["variants"][f"facing={face},servings={s}"] = var(f"{NS}:block/{m}", face)
w(os.path.join(A, "blockstates", "coffee_glazed_ham_block.json"), bs)
bs = {"variants": {}}
for face in ROT:
    for b in range(4):
        bs["variants"][f"bites={b},facing={face}"] = var(f"{NS}:block/coffee_cake" + (f"_slice{b}" if b else ""), face)
w(os.path.join(A, "blockstates", "coffee_cake.json"), bs)

# ---------------------------------------------------------------- loot
LT = os.path.join(D, NS, "loot_table", "blocks")
for name in ("moka_pot", "cezve", "penguin_cafe_table"):
    w(os.path.join(LT, name + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                                                                          "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for name, prop, full in (("tiramisu", "servings", "4"), ("coffee_glazed_ham_block", "servings", "4"), ("coffee_cake", "bites", "0")):
    w(os.path.join(LT, name + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                                                                          "conditions": [{"condition": "minecraft:block_state_property", "block": f"{NS}:{name}", "properties": {prop: full}}]}]})

# ---------------------------------------------------------------- tags
T = os.path.join(D, NS, "tags")
ROASTED = [f"{NS}:light_roast_beans", f"{NS}:medium_roast_beans", f"{NS}:dark_roast_beans"]
w(os.path.join(T, "item", "roasted_coffee.json"), {"values": ROASTED})
COFFEES = ["moka_espresso", "turkish_coffee", "cafe_de_olla", "egg_coffee", "cafe_bombon", "dalgona_coffee", "mocha",
           "arcane_espresso", "mana_mocha", "ristretto_elixir", "cold_brew_of_focus", "cosmic_latte", "caramel_magic_latte",
           "cosmic_london_fog", "pumpkin_spice_latte", "greek_frappe", "cafe_cubano", "yuanyang", "espresso_romano",
           "starlit_chai", "aurora_matcha_latte", "nebula_rose_tea", "twilight_butterfly_pea_tea"]   # her tea: in the tag so a Courier's Coffee Run finds it (the café table still takes coffee only)
w(os.path.join(T, "item", "coffee_drinks.json"), {"values": [f"{NS}:{c}" for c in COFFEES]})
w(os.path.join(T, "item", "ice_cream.json"), {"values": [{"id": i, "required": False} for i in (
    "frostworks:glacier_ice_cream", "farmers_spell:frosted_ice_cream_bucket", "farmers_spell:frosted_shaved_ice",
    "pamhc2foodextended:mochaicecreamitem", "pamhc2foodextended:vanillaicecreamitem", "pamhc2foodextended:cherryicecreamitem",
    "pamhc2foodextended:mintchocolatechipicecreamitem", "pamhc2foodextended:neapolitanicecreamitem")]})
w(os.path.join(D, "minecraft", "tags", "block", "mineable", "pickaxe.json"), {"values": [f"{NS}:moka_pot", f"{NS}:cezve"]})
w(os.path.join(D, "minecraft", "tags", "block", "mineable", "axe.json"), {"values": [f"{NS}:penguin_cafe_table"]})
w(os.path.join(D, "farmersdelight", "tags", "block", "feasts.json"), {"values": [f"{NS}:tiramisu", f"{NS}:coffee_glazed_ham_block"]})
w(os.path.join(D, "neoforge", "data_maps", "item", "compostables.json"), {"values": {
    f"{NS}:spent_coffee_grounds": {"chance": 0.5}, f"{NS}:burnt_coffee_beans": {"chance": 0.3},
    f"{NS}:cascara": {"chance": 0.3}, f"{NS}:green_coffee_beans": {"chance": 0.3}}})

# ---------------------------------------------------------------- recipes
RC = os.path.join(D, NS, "recipe")


def it(i):
    return {"tag": i[1:]} if i.startswith("#") else {"item": i}


def res(i, n=1):
    return {"count": n, "id": i}


def shapeless(name, ins, out, n=1, cond=None):
    r = {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [it(i) for i in ins], "result": res(out, n)}
    if cond:
        r["neoforge:conditions"] = cond
    w(os.path.join(RC, name + ".json"), r)


def shaped(name, pattern, key, out, n=1):
    w(os.path.join(RC, name + ".json"), {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                                         "key": {k: it(v) for k, v in key.items()}, "result": res(out, n)})


P = NS + ":"
MILK = "#c:drinks/milk"
EGG = "#c:eggs"
ROAST = "#penguincafe:roasted_coffee"

# CD1: cherries on the Cutting Board
w(os.path.join(RC, "cutting", "coffee_cherries.json"), {"type": "farmersdelight:cutting", "ingredients": [{"item": "pamhc2crops:coffeebeanitem"}],
    "result": [{"item": res(P + "green_coffee_beans")}, {"item": res(P + "cascara"), "chance": 0.5}],
    "tool": [{"type": "farmersdelight:item_ability", "action": "knife_dig"}, {"tag": "c:tools/knife"}]})
# CD2: the roast, step by step, in the Skillet (or on a campfire)
for a, b in (("green_coffee_beans", "light_roast_beans"), ("light_roast_beans", "medium_roast_beans"),
             ("medium_roast_beans", "dark_roast_beans"), ("dark_roast_beans", "burnt_coffee_beans")):
    w(os.path.join(RC, "roast", b + ".json"), {"type": "minecraft:campfire_cooking", "category": "food", "ingredient": {"item": P + a},
                                               "result": res(P + b), "cookingtime": 300, "experience": 0.1})


# CD4, CD6: Farmer's Delight's Cooking Pot
def pot(name, ins, out, tab="drinks", n=1, time=200):
    w(os.path.join(RC, "cooking", name + ".json"), {"type": "farmersdelight:cooking", "cookingtime": time, "experience": 0.5,
                                                    "ingredients": [it(i) for i in ins], "recipe_book_tab": tab, "result": res(out, n)})


pot("cascara_tea", [P + "cascara", P + "cascara"], P + "cascara_tea")
# brew.3: her Cosmic London Fog (Pam's tea leaves and vanilla, milk, sugar, Astral Sorcery's stardust; Arcane Essence without it)
FOG = ["pamhc2crops:tealeafitem", MILK, "pamhc2trees:vanillabeanitem", "minecraft:sugar"]
NO_ASTRAL = [{"type": "neoforge:not", "value": {"type": "neoforge:mod_loaded", "modid": "astralsorcery"}}]
for nm, extra, cond in (("cosmic_london_fog", "astralsorcery:stardust", [{"type": "neoforge:mod_loaded", "modid": "astralsorcery"}]),
                        ("cosmic_london_fog_arcane", "irons_spellbooks:arcane_essence", NO_ASTRAL)):
    w(os.path.join(RC, "cooking", nm + ".json"), {"type": "farmersdelight:cooking", "cookingtime": 200, "experience": 0.5,
        "ingredients": [it(i) for i in FOG + [extra]], "recipe_book_tab": "drinks",
        "result": res(P + "cosmic_london_fog"), "neoforge:conditions": cond})
pot("cafe_de_olla", [ROAST, "pamhc2trees:cinnamonitem", "minecraft:sugar"], P + "cafe_de_olla")
pot("egg_coffee", [ROAST, EGG, "minecraft:sugar", MILK], P + "egg_coffee")
pot("cafe_bombon", [P + "moka_espresso", MILK, "minecraft:sugar"], P + "cafe_bombon")
pot("dalgona_coffee", [ROAST, "minecraft:sugar", "minecraft:sugar", MILK], P + "dalgona_coffee")
pot("mocha", [ROAST, "minecraft:cocoa_beans", MILK], P + "mocha")
# brew.4: five more coffees from the Cooking Pot
pot("pumpkin_spice_latte", [ROAST, "minecraft:pumpkin", "pamhc2trees:cinnamonitem", MILK, "minecraft:sugar"], P + "pumpkin_spice_latte")
pot("greek_frappe", [P + "moka_espresso", "minecraft:sugar", "minecraft:ice"], P + "greek_frappe")
pot("cafe_cubano", [P + "moka_espresso", "minecraft:sugar", "minecraft:sugar"], P + "cafe_cubano")
pot("yuanyang", [ROAST, "pamhc2crops:tealeafitem", MILK, "minecraft:sugar"], P + "yuanyang")
pot("espresso_romano", [P + "moka_espresso", "pamhc2trees:lemonitem"], P + "espresso_romano")
# teas for her: chai, matcha latte, rose and lychee, butterfly pea (a cornflower) with lemon and a star of starfruit
TEA = "pamhc2crops:tealeafitem"
pot("starlit_chai", [TEA, "pamhc2crops:gingeritem", "pamhc2trees:cinnamonitem", "pamhc2trees:peppercornitem", MILK, "minecraft:sugar"], P + "starlit_chai")
pot("aurora_matcha_latte", [TEA, TEA, MILK, "minecraft:sugar"], P + "aurora_matcha_latte")
pot("nebula_rose_tea", [TEA, "minecraft:rose_bush", "pamhc2trees:lycheeitem", "minecraft:sugar"], P + "nebula_rose_tea")
pot("twilight_butterfly_pea_tea", ["minecraft:cornflower", "pamhc2trees:lemonitem", "pamhc2trees:starfruititem", "minecraft:sugar", "minecraft:ice"],
    P + "twilight_butterfly_pea_tea")
pot("mocha_pancakes", [EGG, "minecraft:wheat", MILK, "minecraft:cocoa_beans", ROAST], P + "mocha_pancakes", tab="meals", n=2)

# CD5, CD6: crafting
shapeless("tiramisu", [P + "moka_espresso", P + "moka_espresso", "minecraft:sugar", EGG, "minecraft:milk_bucket",
                       "minecraft:cocoa_beans", "minecraft:wheat", "minecraft:wheat", "minecraft:bowl"], P + "tiramisu")
shapeless("coffee_glazed_ham_block", ["farmersdelight:smoked_ham", P + "moka_espresso", "minecraft:sugar", P + "dark_roast_beans",
                                      "farmersdelight:cooked_rice", "farmersdelight:cooked_rice", "minecraft:bowl"], P + "coffee_glazed_ham_block")
shaped("coffee_cake", ["RMR", "SES", "WWW"], {"R": ROAST, "M": "minecraft:milk_bucket", "S": "minecraft:sugar", "E": EGG, "W": "minecraft:wheat"}, P + "coffee_cake")
shapeless("coffee_cake_from_slices", [P + "coffee_cake_slice"] * 4, P + "coffee_cake")
shapeless("coffee_rubbed_steak", ["minecraft:cooked_beef", P + "dark_roast_beans"], P + "coffee_rubbed_steak")
shapeless("espresso_brownie", ["minecraft:cocoa_beans", "minecraft:cocoa_beans", "minecraft:sugar", EGG, "minecraft:wheat", P + "moka_espresso"], P + "espresso_brownie", n=4)
shapeless("penguin_affogato", [P + "moka_espresso", "#penguincafe:ice_cream", "minecraft:bowl"], P + "penguin_affogato")
# CD8: grounds back into the soil
shapeless("organic_compost_from_coffee_grounds", ["minecraft:dirt", "farmersdelight:straw", "farmersdelight:straw", "minecraft:bone_meal", "minecraft:bone_meal",
                                                  P + "spent_coffee_grounds", P + "spent_coffee_grounds", P + "spent_coffee_grounds", P + "spent_coffee_grounds"],
          "farmersdelight:organic_compost")
# CD3, CP6: the pots and the café table
shaped("moka_pot", [" N ", "I I", "III"], {"N": "minecraft:iron_nugget", "I": "minecraft:iron_ingot"}, P + "moka_pot")
shaped("cezve", ["C C", "CCS"], {"C": "minecraft:copper_ingot", "S": "minecraft:stick"}, P + "cezve")
shaped("penguin_cafe_table", ["WWW", " I ", " I "], {"W": "#minecraft:wool", "I": "minecraft:iron_ingot"}, P + "penguin_cafe_table")
# CM3, CM8
w(os.path.join(RC, "inked_scroll.json"), {"type": "penguincafe:inked_scroll", "category": "misc"})
shaped("baristas_grimoire", ["AEA", "DBD", "AEA"], {"A": "irons_spellbooks:arcane_essence", "E": P + "moka_espresso", "D": P + "dark_roast_beans", "B": "minecraft:book"}, P + "baristas_grimoire")


# CM1-CM6, CM3's ink: Iron's Alchemist Cauldron
def brew(name, base, inp, out, cond=None):
    r = {"type": "irons_spellbooks:alchemist_cauldron_brew", "base_fluid": {"amount": 250, "id": base}, "input": it(inp), "results": [{"amount": 250, "id": out}]}
    if cond:
        r["neoforge:conditions"] = cond
    w(os.path.join(RC, "alchemist_cauldron", "brew_" + name + ".json"), r)


def empty(name):
    w(os.path.join(RC, "alchemist_cauldron", "empty_" + name + ".json"), {"type": "irons_spellbooks:alchemist_cauldron_empty",
        "fluid": {"amount": 250, "id": P + name}, "input": {"item": "minecraft:glass_bottle"}, "result": res(P + name)})


ASTRAL = [{"type": "neoforge:mod_loaded", "modid": "astralsorcery"}]
brew("moka_espresso", "minecraft:water", P + "dark_roast_beans", P + "moka_espresso")
brew("arcane_espresso", P + "moka_espresso", "irons_spellbooks:arcane_essence", P + "arcane_espresso")
brew("mana_mocha", P + "arcane_espresso", "minecraft:cocoa_beans", P + "mana_mocha")
brew("ristretto_elixir", P + "moka_espresso", "minecraft:blaze_powder", P + "ristretto_elixir")
brew("cold_brew_of_focus", P + "arcane_espresso", "irons_spellbooks:permafrost_shard", P + "cold_brew_of_focus")
brew("cosmic_latte", P + "arcane_espresso", "astralsorcery:stardust", P + "cosmic_latte", ASTRAL)
brew("caramel_magic_latte", P + "arcane_espresso", "minecraft:sugar", P + "caramel_magic_latte")
brew("espresso_ink", "irons_spellbooks:common_ink", P + "dark_roast_beans", P + "espresso_ink")
for f in FLUIDS:
    empty(f)


# CP1, CX1: the Barista penguin's menu (Penguin Pals reads these)
def barista(name, station, ins, out, n=1, cond=None):
    r = {"type": "penguincafe:barista", "station": station, "ingredients": [it(i) for i in ins], "result": res(out, n)}
    if cond:
        r["neoforge:conditions"] = cond
    w(os.path.join(RC, "barista", name + ".json"), r)


BOTTLE = "minecraft:glass_bottle"
barista("moka_espresso", "moka", [P + "dark_roast_beans", BOTTLE, BOTTLE, BOTTLE], P + "moka_espresso", 3)
barista("turkish_coffee", "cezve", [P + "medium_roast_beans", BOTTLE, BOTTLE], P + "turkish_coffee", 2)
barista("arcane_espresso", "cauldron", [P + "moka_espresso", "irons_spellbooks:arcane_essence"], P + "arcane_espresso")
barista("mana_mocha", "cauldron", [P + "arcane_espresso", "minecraft:cocoa_beans"], P + "mana_mocha")
barista("ristretto_elixir", "cauldron", [P + "moka_espresso", "minecraft:blaze_powder"], P + "ristretto_elixir")
barista("cold_brew_of_focus", "cauldron", [P + "arcane_espresso", "irons_spellbooks:permafrost_shard"], P + "cold_brew_of_focus")
barista("cosmic_latte", "cauldron", [P + "arcane_espresso", "astralsorcery:stardust"], P + "cosmic_latte", cond=ASTRAL)
barista("caramel_magic_latte", "cauldron", [P + "arcane_espresso", "minecraft:sugar"], P + "caramel_magic_latte")
barista("cosmic_london_fog", "cauldron", FOG + ["astralsorcery:stardust"], P + "cosmic_london_fog", cond=ASTRAL)
barista("cosmic_london_fog_arcane", "cauldron", FOG + ["irons_spellbooks:arcane_essence"], P + "cosmic_london_fog", cond=NO_ASTRAL)
# brew.4: the new coffees, for the penguins too (the café table's counter, or the Moka Pot for the cubano)
barista("cafe_cubano", "moka", [P + "dark_roast_beans", "minecraft:sugar", BOTTLE, BOTTLE], P + "cafe_cubano", 2)
barista("pumpkin_spice_latte", "counter", [P + "medium_roast_beans", "minecraft:pumpkin", "pamhc2trees:cinnamonitem", BOTTLE], P + "pumpkin_spice_latte")
barista("greek_frappe", "counter", [P + "moka_espresso", "minecraft:sugar", "minecraft:ice"], P + "greek_frappe")
barista("yuanyang", "counter", [P + "medium_roast_beans", "pamhc2crops:tealeafitem", "minecraft:sugar", BOTTLE], P + "yuanyang")
barista("espresso_romano", "counter", [P + "moka_espresso", "pamhc2trees:lemonitem"], P + "espresso_romano")
# teas for her, from the café table's counter
barista("starlit_chai", "counter", [TEA, "pamhc2crops:gingeritem", "pamhc2trees:cinnamonitem", MILK, BOTTLE], P + "starlit_chai")
barista("aurora_matcha_latte", "counter", [TEA, TEA, MILK, BOTTLE], P + "aurora_matcha_latte")
barista("nebula_rose_tea", "counter", [TEA, "minecraft:rose_bush", "pamhc2trees:lycheeitem", BOTTLE], P + "nebula_rose_tea")
barista("twilight_butterfly_pea_tea", "counter", ["minecraft:cornflower", "pamhc2trees:lemonitem", "pamhc2trees:starfruititem", "minecraft:ice", BOTTLE],
        P + "twilight_butterfly_pea_tea")
barista("penguin_affogato", "counter", [P + "moka_espresso", "#penguincafe:ice_cream", "minecraft:bowl"], P + "penguin_affogato")
print("resources written")
