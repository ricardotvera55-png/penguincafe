"""brew.9 (his 2026-12-18 ask: "expand the coffees, but i want more magical ones and make them all be craftable at the
arcane cooking pot, also the barista should be capable of using the alchemist cauldron as well for the magical coffee mix").

Writes only brew.9's files (res.py is left alone: the cloud rounds hand-edited files it would overwrite):
  - 10 new magic coffees: Alchemist Cauldron brew + bottling, a Barista recipe at the "cauldron" station (an Alchemist
    Cauldron or an Arcane Cooking Pot), an Arcane Cooking Pot recipe;
  - an Arcane Cooking Pot (farmers_spell:alchemist_cooking) recipe for EVERY café drink, from its Barista or Cooking Pot
    recipe (bottles become the pot's container);
  - names, item models, pictures (recoloured from the Arcane Espresso / Arcane Focus art) and the coffee_drinks tag.
Run: python -I magic9.py
"""
import colorsys, glob, json, os
from PIL import Image

NS = "penguincafe"
P = NS + ":"
A = os.path.join("resources", "assets", NS)
D = os.path.join("resources", "data", NS)
RC = os.path.join(D, "recipe")
MILK = "#c:drinks/milk"
BOTTLE = "minecraft:glass_bottle"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def it(i):
    return {"tag": i[1:]} if i.startswith("#") else {"item": i}


def res(i, n=1):
    return {"count": n, "id": i}


# name, English name, base fluid (cauldron), cauldron key item, other ingredients (pot / Barista), liquid colour
NEW = [
    ("cinder_roast", "Cinder Roast", "moka_espresso", "irons_spellbooks:cinder_essence", ["minecraft:blaze_powder"], 0xB5481E),
    ("thunderhead_shot", "Thunderhead Shot", "moka_espresso", "irons_spellbooks:lightning_bottle", ["minecraft:sugar"], 0x6FA8DC),
    ("sanctified_macchiato", "Sanctified Macchiato", "arcane_espresso", "minecraft:glistering_melon_slice", [MILK], 0xF3E2A0),
    ("bloodmoon_ristretto", "Bloodmoon Ristretto", "moka_espresso", "irons_spellbooks:blood_vial", ["minecraft:sweet_berries", "minecraft:nether_wart"], 0x7A0F1C),
    ("evokers_cortado", "Evoker's Cortado", "arcane_espresso", "minecraft:emerald", [MILK], 0x4E9A6B),
    ("wildwood_mocha", "Wildwood Mocha", "moka_espresso", "minecraft:glow_berries", ["minecraft:cocoa_beans", "minecraft:moss_block"], 0x5C7A2E),
    ("abyssal_black_brew", "Abyssal Black Brew", "arcane_espresso", "minecraft:glow_ink_sac", ["minecraft:ender_pearl"], 0x1B1530),
    ("frostpeak_frappe", "Frostpeak Frappé", "cold_brew_of_focus", "minecraft:packed_ice", ["minecraft:snowball", MILK, "minecraft:sugar"], 0xBFE6F5),
    ("moonlit_mana_latte", "Moonlit Mana Latte", "arcane_espresso", "minecraft:amethyst_shard", [MILK, "farmers_spell:amethyst_sugar"], 0x9C8BE0),
    ("archmages_latte", "Archmage's Latte", "caramel_magic_latte", "irons_spellbooks:arcane_essence", ["farmers_spell:amethyst_sugar", MILK], 0xE0B04A),
    # the second ten
    ("phoenix_flat_white", "Phoenix Flat White", "cinder_roast", "minecraft:golden_carrot", [MILK, "minecraft:honey_bottle"], 0xF0A050),
    ("starfall_cappuccino", "Starfall Cappuccino", "arcane_espresso", "minecraft:ender_eye", [MILK, "minecraft:sugar"], 0x3A3478),
    ("spellweavers_mocha", "Spellweaver's Mocha", "mana_mocha", "irons_spellbooks:arcane_essence", ["minecraft:cocoa_beans", MILK], 0x9A5AB0),
    ("runic_cold_foam", "Runic Cold Foam", "moka_espresso", "minecraft:lapis_lazuli", [MILK, "minecraft:ice"], 0x3E6FD8),
    ("shadowstep_brew", "Shadowstep Brew", "arcane_espresso", "minecraft:phantom_membrane", ["minecraft:ink_sac"], 0x2A2A38),
    ("wyrmfire_espresso", "Wyrmfire Espresso", "cinder_roast", "minecraft:dragon_breath", ["irons_spellbooks:lightning_bottle"], 0xA0306E),
    ("fairy_ring_frappe", "Fairy Ring Frappé", "moka_espresso", "minecraft:pink_petals", ["minecraft:sugar", "minecraft:ice", MILK], 0xF0A0C8),
    ("golems_grind", "Golem's Grind", "moka_espresso", "minecraft:iron_ingot", ["minecraft:sugar"], 0x6E6A66),
    ("sirens_sea_salt_latte", "Siren's Sea Salt Latte", "arcane_espresso", "minecraft:prismarine_crystals", [MILK, "minecraft:dried_kelp"], 0x5ABFB8),
    ("chronomancers_cold_brew", "Chronomancer's Cold Brew", "arcane_espresso", "minecraft:clock", ["minecraft:ice", "minecraft:sugar"], 0xC8A860),
]
EFFECTS = {"cinder_focus": ("Cinder Focus", 0xE0601E), "storm_focus": ("Storm Focus", 0x7FB8E8), "holy_focus": ("Holy Focus", 0xF3E2A0),
           "blood_focus": ("Blood Focus", 0x9A1424), "evoker_focus": ("Evoker's Focus", 0x4E9A6B), "wild_focus": ("Wildwood Focus", 0x6E9A3A),
           "abyss_focus": ("Abyssal Focus", 0x3A2C6B), "moonlit_focus": ("Moonlit Focus", 0x9C8BE0), "archmage_focus": ("Archmage's Focus", 0xE0B04A),
           "spellweaver_focus": ("Spellweaver's Focus", 0xD07AE0), "runeguard": ("Runeguard", 0x3E6FD8), "wyrmfire": ("Wyrmfire", 0xC23AA0),
           "golem_grit": ("Golem's Grit", 0x9A9A9A), "chrono_focus": ("Chronomancer's Focus", 0xE6C86E), "inspired": ("Inspired", 0xFFD24A)}

for n, nice, base, key, extra, col in NEW:
    w(os.path.join(RC, "alchemist_cauldron", "brew_" + n + ".json"),
      {"type": "irons_spellbooks:alchemist_cauldron_brew", "base_fluid": {"amount": 250, "id": P + base}, "input": it(key), "results": [{"amount": 250, "id": P + n}]})
    w(os.path.join(RC, "alchemist_cauldron", "empty_" + n + ".json"),
      {"type": "irons_spellbooks:alchemist_cauldron_empty", "fluid": {"amount": 250, "id": P + n}, "input": {"item": BOTTLE}, "result": res(P + n)})
    w(os.path.join(RC, "barista", n + ".json"),
      {"type": "penguincafe:barista", "station": "cauldron", "ingredients": [it(i) for i in [P + base, key] + extra], "result": res(P + n)})

# ---- the Arcane Cooking Pot: every drink. Its own recipe list comes from the Barista and Cooking Pot recipes already in
# the mod (one per drink; the Barista's wins), with the glass bottles taken out and served in a bottle instead.
pot = {}
for f in sorted(glob.glob(os.path.join(RC, "cooking", "*.json"))) + sorted(glob.glob(os.path.join(RC, "barista", "*.json"))):
    r = json.load(open(f, encoding="utf-8"))
    out = r["result"]["id"]
    if not out.startswith(P):
        continue
    name = os.path.splitext(os.path.basename(f))[0]
    ins = [i for i in r["ingredients"] if i != {"item": BOTTLE}]
    bottles = len(r["ingredients"]) - len(ins)
    if not ins or len(ins) > 6:
        continue
    o = {"type": "farmers_spell:alchemist_cooking", "ingredients": ins, "result": res(out, r["result"].get("count", 1)),
         "experience": 1.0, "cookingtime": 160}
    if out != P + "penguin_affogato":   # the affogato is a bowl dish (its bowl is one of its parts)
        o["container"] = {"id": BOTTLE}
    o["neoforge:conditions"] = [{"type": "neoforge:mod_loaded", "modid": "farmers_spell"}] + r.get("neoforge:conditions", [])
    pot[name] = o
for name, o in pot.items():
    w(os.path.join(RC, "arcane_pot", name + ".json"), o)
print(len(pot), "Arcane Cooking Pot recipes")

# ---- names
L = os.path.join(A, "lang", "en_us.json")
lang = json.load(open(L, encoding="utf-8"))
for n, nice, *_ in NEW:
    lang["item.penguincafe." + n] = nice
    lang["fluid_type.penguincafe." + n] = nice
for e, (nice, _) in EFFECTS.items():
    lang["effect.penguincafe." + e] = nice
w(L, lang)

# ---- the coffee_drinks tag
T = os.path.join(D, "tags", "item", "coffee_drinks.json")
tag = json.load(open(T, encoding="utf-8"))
for n, *_ in NEW:
    if P + n not in tag["values"]:
        tag["values"].append(P + n)
w(T, tag)


# ---- pictures: the Arcane Espresso's (animated, 16x64) with its purple liquid turned to each drink's colour
def recolour(src, dst, rgb, keep_mcmeta):
    im = Image.open(src).convert("RGBA")
    th, ts, tv = colorsys.rgb_to_hsv(*[c / 255 for c in rgb])
    px = im.load()
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s < 0.25 or not (0.62 < h < 0.92):   # glass, outline, cork, steam: keep
                continue
            nv = max(0.05, min(1, v * (0.55 + tv * 0.9)))
            nr, ng, nb = colorsys.hsv_to_rgb(th, min(1, ts * (0.6 + s)), nv)
            px[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255), a)
    im.save(dst)
    if keep_mcmeta and os.path.exists(src + ".mcmeta"):
        open(dst + ".mcmeta", "w").write(open(src + ".mcmeta").read())


def rgb(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255)


TI = os.path.join(A, "textures", "item")
for n, nice, base, key, extra, col in NEW:   # the pictures are drawn by art9.py
    w(os.path.join(A, "models", "item", n + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": P + "item/" + n}})
TE = os.path.join(A, "textures", "mob_effect")
for e, (nice, col) in EFFECTS.items():
    if e == "inspired":   # round 58: art9.py draws Inspired itself (a cup and a golden star)
        continue
    recolour(os.path.join(TE, "arcane_focus.png"), os.path.join(TE, e + ".png"), rgb(col), False)
print("brew.9 written")
