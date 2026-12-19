"""brew.9 art (his "make the icons more magic coffee-like not like potion bottles"): the magic coffees as cups, mugs and
tall glasses with magic steam and twinkling sparkles. 16x16, 4 animation frames (16x64) like the other café drinks.
Run: python -I art9.py
"""
import os
from PIL import Image

T = os.path.join("resources", "assets", "penguincafe", "textures", "item")
OUT = (40, 26, 30, 255)
CUP, CUP_S, CUP_D = (240, 236, 228, 255), (206, 198, 188, 255), (160, 150, 142, 255)
GLASS, GLASS_E = (210, 232, 242, 110), (168, 206, 224, 230)


def c(rgb, a=255):
    return (rgb[0], rgb[1], rgb[2], a)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(rgb, f):
    return tuple(max(0, min(255, int(v * f))) for v in rgb)


class Pic:
    def __init__(self):
        self.im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        self.px = self.im.load()

    def put(self, x, y, col):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[x, y] = col

    def rect(self, x0, y0, x1, y1, col):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.put(x, y, col)

    def empty(self, x, y):
        return self.px[x, y][3] == 0


def sparkle(p, x, y, col, big):
    p.put(x, y, c(mix(col, (255, 255, 255), 0.6)))
    if big:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.put(x + dx, y + dy, c(col, 220))


def steam(p, xs, top, bottom, col, frame):
    """Two wisps of magic steam drifting up (shift one row a frame)."""
    for k, x0 in enumerate(xs):
        for y in range(top, bottom + 1):
            phase = (y + frame + k * 2) % 4
            x = x0 + (1 if phase in (1, 2) else 0)
            a = int(90 + 140 * (y - top) / max(1, bottom - top))
            if (y + frame + k) % 5 != 0:
                p.put(x, y, c(mix(col, (255, 255, 255), 0.35), a))


# ---------------------------------------------------------------- brew.11 cloud, round 65 on: every magic cup its own
# (his "make the magic coffee icons different and better"). Each drink has its own vessel (demitasse, teacup, mug,
# cappuccino bowl, stein, tumbler, tall glass, Irish glass, frappé cup, takeaway cup, mason jar), its own cup colour and
# its own symbol, lit from the left like the older café cups, outlined in a dark shade of what it borders, and 4 frames:
# steam, the symbol glowing up and down, two sparkles, and a touch of its own for some.

def _r(p, x0, y0, x1, y1, col):
    p.rect(x0, y0, x1, y1, col)


def v_demitasse(p, d):
    cup, rim, liq, foam = d["cup"], d["rim"], d["liq"], d["foam"]
    _r(p, 2, 13, 13, 13, c(shade(cup, 0.92))); _r(p, 4, 14, 11, 14, c(shade(cup, 0.7)))        # saucer
    _r(p, 3, 6, 11, 6, c(rim))                                      # round 70: a row taller and a pixel wider,
    _r(p, 3, 7, 11, 7, c(foam)); p.put(3, 7, c(liq)); p.put(11, 7, c(liq))   # so it holds its own beside the mugs
    _r(p, 3, 8, 11, 11, c(cup)); _r(p, 4, 12, 10, 12, c(shade(cup, 0.85)))
    for (x, y) in ((12, 8), (13, 8), (13, 9), (13, 10), (12, 11)):
        p.put(x, y, c(shade(cup, 0.9)))
    return {"face": (7, 10), "steam": ((6, 8), 0, 4)}


def v_teacup(p, d):
    cup, rim, liq, foam = d["cup"], d["rim"], d["liq"], d["foam"]
    _r(p, 1, 12, 13, 12, c(shade(cup, 0.95))); _r(p, 3, 13, 11, 13, c(shade(cup, 0.72)))       # saucer
    _r(p, 2, 7, 12, 7, c(rim))
    _r(p, 3, 8, 11, 8, c(foam)); p.put(3, 8, c(liq)); p.put(11, 8, c(liq))
    _r(p, 2, 9, 12, 9, c(cup)); _r(p, 3, 10, 11, 10, c(cup)); _r(p, 5, 11, 9, 11, c(shade(cup, 0.85)))
    for (x, y) in ((13, 8), (14, 8), (14, 9), (13, 10)):
        p.put(x, y, c(shade(cup, 0.9)))
    return {"face": (7, 9), "steam": ((6, 9), 1, 5)}


def v_mug(p, d):
    cup, rim, liq, foam = d["cup"], d["rim"], d["liq"], d["foam"]
    _r(p, 3, 4, 10, 4, c(rim))
    _r(p, 3, 5, 10, 5, c(liq)); _r(p, 4, 5, 9, 5, c(foam))
    _r(p, 3, 6, 10, 14, c(cup)); _r(p, 3, 6, 10, 6, c(shade(cup, 0.85)))
    for (x, y) in ((11, 7), (12, 7), (12, 8), (12, 9), (12, 10), (12, 11), (11, 11)):
        p.put(x, y, c(shade(cup, 0.9)))
    return {"face": (6, 10), "steam": ((5, 8), 0, 3)}


def v_bowl(p, d):
    cup, rim, liq, foam = d["cup"], d["rim"], d["liq"], d["foam"]
    _r(p, 1, 12, 14, 12, c(shade(cup, 0.95))); _r(p, 3, 13, 12, 13, c(shade(cup, 0.72)))       # saucer
    _r(p, 1, 7, 13, 7, c(rim))
    _r(p, 2, 8, 12, 8, c(foam)); p.put(2, 8, c(liq)); p.put(12, 8, c(liq))
    _r(p, 1, 9, 13, 9, c(cup)); _r(p, 2, 10, 12, 10, c(cup)); _r(p, 4, 11, 10, 11, c(shade(cup, 0.85)))
    for (x, y) in ((14, 8), (15, 9), (14, 10)):
        p.put(x, y, c(shade(cup, 0.9)))
    return {"face": (7, 9), "steam": ((5, 9), 1, 5)}


def v_stein(p, d):
    cup, rim, liq, foam = d["cup"], d["rim"], d["liq"], d["foam"]
    _r(p, 3, 4, 11, 14, c(cup))
    for x in (3, 6, 9):                                            # foam bubbling over the brim
        _r(p, x, 3, x + 2, 3, c(foam))
    p.put(4, 2, c(foam)); p.put(8, 2, c(foam)); p.put(10, 2, c(foam))
    _r(p, 3, 4, 11, 4, c(foam)); p.put(5, 5, c(foam)); p.put(9, 5, c(foam))
    _r(p, 3, 6, 11, 6, c(rim)); _r(p, 3, 13, 11, 13, c(rim))    # two bands
    for (x, y) in ((12, 6), (13, 6), (13, 7), (13, 8), (13, 9), (13, 10), (13, 11), (12, 12)):
        p.put(x, y, c(shade(rim, 0.85)))
    return {"face": (7, 9), "steam": ((6, 9), 0, 1)}


def v_tumbler(p, d):
    liq, foam = d["liq"], d["foam"]
    for y in range(7, 16):
        p.put(4, y, c(GLASS_E[:3])); p.put(11, y, c(GLASS_E[:3]))
    _r(p, 5, 15, 10, 15, c(GLASS_E[:3]))
    _r(p, 5, 8, 10, 8, c(foam)); _r(p, 5, 9, 10, 10, c(mix(foam, liq, 0.5))); _r(p, 5, 11, 10, 14, c(liq))
    _r(p, 5, 7, 10, 7, (210, 232, 242, 120))
    return {"face": (7, 12), "steam": ((6, 9), 2, 6)}


def v_tall(p, d):
    liq, foam, acc = d["liq"], d["foam"], d["sym"]
    for y in range(4, 15):
        p.put(4, y, c(GLASS_E[:3])); p.put(11, y, c(GLASS_E[:3]))
    _r(p, 5, 15, 10, 15, c(GLASS_E[:3]))
    for y in range(5, 15):
        col = liq if y >= 10 else mix(liq, d.get("layer", acc), 0.55) if y >= 7 else foam
        _r(p, 5, y, 10, y, c(col))
    _r(p, 5, 4, 10, 4, c(foam))
    return {"face": (7, 11), "steam": ((6, 9), 0, 3)}


def v_irish(p, d):
    liq, foam = d["liq"], d["foam"]
    for y in range(3, 11):
        p.put(4, y, c(GLASS_E[:3])); p.put(11, y, c(GLASS_E[:3]))
    _r(p, 5, 3, 10, 5, c(foam)); _r(p, 5, 6, 10, 10, c(liq)); _r(p, 5, 11, 10, 11, c(GLASS_E[:3]))
    _r(p, 7, 12, 8, 13, c(GLASS_E[:3])); _r(p, 5, 14, 10, 14, c(GLASS_E[:3]))
    return {"face": (7, 8), "steam": ((6, 9), 0, 2)}


def v_frappe(p, d):
    liq, foam = d["liq"], d["foam"]
    for y in range(5, 16):                                          # a clear cup, narrower at the foot
        i = (y - 5) // 4
        p.put(3 + i, y, c(GLASS_E[:3])); p.put(12 - i, y, c(GLASS_E[:3]))
        _r(p, 4 + i, y, 11 - i, y, c(liq))
    _r(p, 4, 15, 11, 15, c(GLASS_E[:3]))
    _r(p, 3, 4, 12, 4, c(GLASS_E[:3]))                              # the dome's rim
    _r(p, 5, 3, 10, 3, c(foam)); _r(p, 6, 2, 9, 2, c(foam)); p.put(7, 1, c(foam)); p.put(8, 1, c(foam))
    p.put(4, 3, c(GLASS_E[:3])); p.put(11, 3, c(GLASS_E[:3])); p.put(5, 2, c(GLASS_E[:3])); p.put(10, 2, c(GLASS_E[:3]))
    for (x, y) in ((11, 0), (11, 1), (10, 2)):                      # the straw
        p.put(x, y, c(d["straw"]))
    return {"face": (7, 10), "steam": None}


def v_takeaway(p, d):
    cup, rim = d["cup"], d["rim"]
    _r(p, 4, 2, 11, 2, (196, 190, 204, 255)); _r(p, 3, 3, 12, 3, (160, 154, 170, 255))   # a pale lid
    p.put(9, 2, (60, 56, 70, 255))                                                        # its sip hole
    for y in range(4, 16):
        i = (y - 4) // 5
        _r(p, 4 + i, y, 11 - i, y, c(cup))
    _r(p, 4, 7, 11, 11, c(rim))                                     # the sleeve
    return {"face": (7, 9), "steam": ((9,), 0, 1)}


def v_jar(p, d):
    liq, foam = d["liq"], d["foam"]
    _r(p, 4, 2, 11, 3, (168, 172, 180, 255)); _r(p, 5, 2, 7, 2, (220, 224, 230, 255))  # the lid
    for y in range(4, 16):
        p.put(3, y, c(GLASS_E[:3])); p.put(12, y, c(GLASS_E[:3]))
    _r(p, 4, 15, 11, 15, c(GLASS_E[:3])); p.put(3, 15, (0, 0, 0, 0)); p.put(12, 15, (0, 0, 0, 0))
    _r(p, 4, 4, 11, 5, (210, 232, 242, 120)); _r(p, 4, 6, 11, 6, c(foam)); _r(p, 4, 7, 11, 14, c(liq))
    for (x, y) in ((10, 0), (10, 1)):                               # a straw through the lid
        p.put(x, y, c(d["straw"]))
    return {"face": (7, 10), "steam": None}


VESSELS = {"demitasse": v_demitasse, "teacup": v_teacup, "mug": v_mug, "bowl": v_bowl, "stein": v_stein,
           "tumbler": v_tumbler, "tall": v_tall, "irish": v_irish, "frappe": v_frappe, "takeaway": v_takeaway, "jar": v_jar}

S = {   # the symbols: '#' the drink's colour, '+' its bright heart
    "star": [".#.", "#+#", ".#."],
    "bolt": [".+#", "+#.", "#.."],
    "block": ["###", "#+#", "###"],
    "crescent": ["##.", "#..", "##."],
    "cross": [".#.", "#+#", ".#."],
    "weave": ["#.#", ".+.", "#.#"],
    "drop": ["..#..", ".###.", "##+##", "#####", ".###."],
    "flame": ["..#..", ".##..", ".#+#.", "##+##", ".###."],
    "eye": [".###.", "##+##", ".###."],
    "wings": ["#.#", "#+#", ".#."],
    "shoot": ["+..", ".#.", "..#"],
    "scale": [".#.", "#+#", "#+#", ".#."],
    "leaf": ["...##", "..#+#", ".#+#.", "##...", "#...."],
    "fangs": ["#.#", "#.#", ".+."],
    "chevrons": ["#..#.", ".#..#", "#..#."],
    "moon": [".##", "#..", "#..", ".##"],
    "wave": ["..#..", ".#+#.", "#####"],
    "snow": ["#.#.#", ".###.", "##+##", ".###.", "#.#.#"],
    "shroom": [".###.", "#+#+#", "..#..", "..#.."],
    "slits": ["##...", ".###.", "...##"],
    "clock": [".###.", "#.#.#", "#.++#", "#...#", ".###."],
    "rune": ["##..", "#.#.", "##..", "#.#.", "#..#"],
}

# name: vessel, cup, rim (or band/sleeve), liquid, foam, symbol, symbol colour, extra
DRINKS = {
    "arcane_espresso": ("demitasse", (112, 76, 176), (214, 196, 250), (60, 34, 22), (176, 120, 70), "star", (230, 210, 255), {}),
    "thunderhead_shot": ("demitasse", (92, 100, 118), (200, 210, 224), (40, 30, 30), (180, 196, 214), "bolt", (255, 232, 80), {}),
    "golems_grind": ("demitasse", (128, 116, 104), (184, 176, 166), (50, 40, 34), (160, 156, 150), "block", (226, 150, 80), {}),
    "bloodmoon_ristretto": ("teacup", (122, 20, 34), (214, 120, 128), (70, 8, 16), (150, 40, 50), "crescent", (255, 90, 100), {}),
    "sanctified_macchiato": ("teacup", (246, 242, 228), (255, 226, 130), (110, 70, 40), (250, 244, 220), "cross", (240, 190, 60), {"halo": True}),
    "spellweavers_mocha": ("teacup", (184, 110, 200), (236, 200, 246), (88, 50, 34), (230, 200, 240), "weave", (255, 230, 255), {}),
    "mana_mocha": ("mug", (52, 92, 176), (150, 190, 246), (88, 50, 30), (200, 216, 250), "drop", (120, 200, 255), {}),
    "cinder_roast": ("mug", (52, 44, 44), (110, 96, 92), (60, 24, 14), (214, 110, 50), "flame", (255, 140, 40), {"embers": True}),
    "abyssal_black_brew": ("mug", (34, 24, 52), (90, 70, 130), (20, 14, 30), (70, 56, 110), "eye", (170, 120, 255), {}),
    "phoenix_flat_white": ("bowl", (232, 120, 52), (255, 200, 120), (120, 70, 30), (250, 220, 170), "wings", (255, 230, 120), {"embers": True}),
    "starfall_cappuccino": ("bowl", (52, 54, 120), (150, 150, 230), (70, 46, 30), (220, 214, 250), "shoot", (255, 240, 170), {}),
    "wyrmfire_espresso": ("stein", (150, 40, 110), (230, 120, 190), (60, 14, 40), (240, 160, 210), "scale", (255, 190, 110), {}),
    "wildwood_mocha": ("stein", (122, 82, 44), (78, 52, 28), (76, 50, 28), (196, 226, 150), "leaf", (110, 200, 70), {}),
    "evokers_cortado": ("tumbler", None, None, (96, 60, 34), (226, 214, 190), "fangs", (90, 220, 130), {}),
    "ristretto_elixir": ("tumbler", None, None, (150, 70, 20), (255, 190, 90), "chevrons", (255, 236, 160), {}),
    "moonlit_mana_latte": ("tall", None, None, (96, 64, 50), (232, 230, 250), "moon", (240, 236, 255), {"layer": (170, 150, 250)}),
    "sirens_sea_salt_latte": ("tall", None, None, (100, 70, 50), (226, 246, 244), "wave", (240, 255, 252), {"layer": (80, 210, 200)}),
    "archmages_latte": ("irish", None, None, (110, 66, 30), (250, 232, 190), "star", (255, 210, 80), {}),
    "frostpeak_frappe": ("frappe", None, None, (150, 196, 226), (244, 250, 255), "snow", (255, 255, 255), {"straw": (140, 110, 220), "ice": True}),
    "fairy_ring_frappe": ("frappe", None, None, (240, 170, 200), (255, 230, 240), "shroom", (220, 60, 90), {"straw": (120, 200, 120)}),
    "shadowstep_brew": ("takeaway", (74, 70, 86), (112, 96, 150), None, None, "slits", (214, 204, 255), {"smoke": True}),
    "chronomancers_cold_brew": ("jar", None, None, (60, 40, 26), (230, 214, 170), "clock", (240, 200, 90), {"straw": (230, 200, 120)}),
    "runic_cold_foam": ("jar", None, None, (40, 56, 110), (200, 220, 255), "rune", (120, 180, 255), {"straw": (90, 130, 240)}),
}
SPARKS = [((1, 2), (14, 3)), ((14, 6), (1, 5)), ((13, 1), (1, 9)), ((2, 1), (14, 9))]
PULSE = (0.0, 0.25, 0.5, 0.25)


def light(p):
    """Light from the left, as the older café cups: each solid pixel a little darker to the right."""
    for y in range(16):
        for x in range(16):
            r, g, b, a = p.px[x, y]
            if a == 255:
                p.put(x, y, c(shade((r, g, b), 1.12 - 0.024 * x)))


def outline(p):
    """A dark shade of what it borders, round every solid shape."""
    src = p.im.copy().load()
    for y in range(16):
        for x in range(16):
            if src[x, y][3]:
                continue
            nb = [src[x + dx, y + dy] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
                  if 0 <= x + dx < 16 and 0 <= y + dy < 16 and src[x + dx, y + dy][3] >= 200]
            if nb:
                m = tuple(sum(n[i] for n in nb) // len(nb) for i in range(3))
                p.put(x, y, c(mix(shade(m, 0.34), (40, 26, 30), 0.35)))


def symbol(p, face, rows, col, f):
    h, w = len(rows), len(rows[0])
    x0, y0 = face[0] - w // 2, face[1] - h // 2
    glow = c(mix(col, (255, 255, 255), PULSE[f] * 0.6))
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch == "#":
                p.put(x0 + i, y0 + j, glow)
            elif ch == "+":
                p.put(x0 + i, y0 + j, c(mix(col, (255, 255, 255), 0.75)))


def extras(p, name, d, f):
    """The touches some drinks have of their own."""
    if d.get("halo"):                                                 # Sanctified: a halo over the cup
        ring = (255, 226, 120, 255 if f % 2 == 0 else 200)
        for x in range(5, 10):
            p.put(x, 1, ring)
        p.put(4, 2, ring); p.put(10, 2, ring)
    if d.get("embers"):                                               # Cinder, Phoenix: embers rise and go out
        at = ((7, 3), (6, 2), (8, 0), None)[f]
        if at and p.px[at[0], at[1]][3] < 255:
            p.put(at[0], at[1], (255, 190, 70, 255) if f < 2 else (255, 120, 40, 210))
    if d.get("ice"):                                                  # his Frostpeak: the ice glints in turn
        for i, (x, y) in enumerate(((5, 13), (10, 13), (5, 7))):
            p.put(x, y, (255, 255, 255, 255) if i == f % 4 else (220, 240, 252, 230))
    if d.get("smoke"):                                                # Shadowstep: a wisp of shadow drifts off
        for i, (x, y) in enumerate(((3, 6), (2, 4), (3, 2))):
            if (i + f) % 4 != 3 and p.empty(x, y):
                p.put(x, y, (60, 54, 80, 150 - i * 30))
    if name == "thunderhead_shot" and f == 2:                         # a flash in the storm cloud
        for (x, y) in ((8, 0), (7, 1), (8, 1), (7, 2), (6, 3)):
            p.put(x, y, (255, 236, 90, 255))
    if name == "moonlit_mana_latte":                                  # moonlight glides down the glass
        y = (6, 8, 10, 12)[f]
        p.put(10, y, (236, 232, 255, 255))
    if name == "sirens_sea_salt_latte":                               # a wave of light over the teal
        for x in range(5, 11):
            if (x - 5 + f) % 4 == 0:
                p.put(x, 8, c(mix(p.px[x, 8][:3], (220, 255, 250), 0.6)))
    if name == "fairy_ring_frappe":                                   # fairy dust on the cream
        x, y = ((6, 2), (9, 2), (8, 1), (7, 3))[f]
        p.put(x, y, (255, 190, 230, 255))
    if name == "archmages_latte":                                     # gold runs over the cream
        p.put((6, 7, 8, 9)[f], 4, (255, 240, 170, 255))


def draw(name, frame):
    vessel, cup, rim, liq, foam, sym, scol, extra = DRINKS[name]
    d = dict(extra, cup=cup, rim=rim, liq=liq, foam=foam, sym=scol)
    p = Pic()
    a = VESSELS[vessel](p, d)
    light(p)
    symbol(p, a["face"], S[sym], scol, frame)
    if vessel in ("tall", "tumbler", "irish", "frappe", "jar"):      # a streak of light down the glass
        for y in range(5, 14, 3):
            if p.px[5, y][3] == 255:
                p.put(5, y, c(mix(p.px[5, y][:3], (255, 255, 255), 0.4)))
    outline(p)
    if a["steam"]:
        xs, top, bottom = a["steam"]
        steam(p, xs, top, bottom, scol if name != "thunderhead_shot" else (120, 130, 150), frame)
    extras(p, name, d, frame)
    s1, s2 = SPARKS[frame]
    for (x, y), big in ((s1, True), (s2, frame % 2 == 0)):
        if p.empty(x, y):
            sparkle(p, x, y, scol, big)
    return p.im


def inspired(frame):
    """Round 58: the Inspired effect icon (18x18, 8 frames): a café cup like Perked Up's, its steam curling up into a
    golden star that pulses and throws off sparks, so it reads as the café's own idea of 'inspired', not a potion."""
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    px = im.load()
    put = lambda x, y, col: 0 <= x < 18 and 0 <= y < 18 and px.__setitem__((x, y), col)
    cream, gold, dk = (250, 240, 214), (255, 210, 74), (196, 140, 40)
    for y in range(10, 16):                                    # the cup, lit from the left
        for x in range(3, 12):
            put(x, y, c(shade(cream if y < 14 else mix(cream, gold, 0.35), 1.08 - 0.02 * x)))
    for x in range(3, 12):
        put(x, 10, c(mix(cream, (255, 255, 255), 0.5)))       # rim
    for x in range(4, 11):
        put(x, 11, c((92, 56, 30)))                            # the coffee
    put(6, 11, c((200, 150, 100))); put(7, 11, c(gold)); put(8, 11, c((200, 150, 100)))
    for x in range(3, 12):
        put(x, 13, c(shade(gold, 1.05 - 0.02 * x)))            # a gold band
    for (x, y) in ((12, 11), (13, 12), (13, 13), (12, 14)):   # handle
        put(x, y, c(shade(cream, 0.85)))
    for x in range(2, 14):
        put(x, 16, c(shade(mix(cream, gold, 0.4), 0.9 - 0.01 * x)))   # saucer
    # steam rising to the star
    for i, (x, y) in enumerate(((7, 9), (6, 8), (7, 7))):
        a = 210 - i * 40
        put(x + (1 if (frame + i) % 4 in (1, 2) else 0), y, (255, 248, 230, a))
    # the star: a plus with a bright heart; big on even frames, small on odd, sparks going round it
    cx, cy = 9, 4
    big = frame % 4 in (0, 1)
    put(cx, cy, c((255, 252, 220)))
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        put(cx + dx, cy + dy, c(gold))
    if big:
        for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            put(cx + dx, cy + dy, c(dk, 230))
        for dx, dy in ((1, 1), (-1, -1), (1, -1), (-1, 1)):
            put(cx + dx, cy + dy, c(mix(gold, (255, 255, 255), 0.3), 150))
    sx, sy = ((14, 2), (15, 6), (13, 8), (4, 3), (3, 6), (5, 1), (12, 1), (15, 4))[frame]
    put(sx, sy, c(mix(gold, (255, 255, 255), 0.6)))
    # outline: a dark shade of whatever it borders (as art.py's icons)
    src = im.copy().load()
    for y in range(18):
        for x in range(18):
            if src[x, y][3]:
                continue
            nb = [src[x + dx, y + dy] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
                  if 0 <= x + dx < 18 and 0 <= y + dy < 18 and src[x + dx, y + dy][3] == 255]
            if nb and y >= 9:
                m = tuple(sum(n[i] for n in nb) // len(nb) for i in range(3))
                put(x, y, c(shade(m, 0.42)))
    return im


if __name__ == "__main__":
    E = os.path.join("resources", "assets", "penguincafe", "textures", "mob_effect")
    strip = Image.new("RGBA", (18, 18 * 8), (0, 0, 0, 0))
    for f in range(8):
        strip.paste(inspired(f), (0, f * 18))
    strip.save(os.path.join(E, "inspired.png"))
    with open(os.path.join(E, "inspired.png.mcmeta"), "w", newline="\n") as fh:
        fh.write('{\n  "animation": {\n    "frametime": 4,\n    "interpolate": false\n  }\n}\n')
    for n in DRINKS:
        sheet = Image.new("RGBA", (16, 64), (0, 0, 0, 0))
        for f in range(4):
            sheet.paste(draw(n, f), (0, f * 16))
        sheet.save(os.path.join(T, n + ".png"))
        with open(os.path.join(T, n + ".png.mcmeta"), "w", newline="\n") as fh:
            fh.write('{\n  "animation": {\n    "frametime": 5,\n    "interpolate": false\n  }\n}\n')
    print(len(DRINKS), "cups drawn")
