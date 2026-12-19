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


def espresso(p, liq, accent, foam, frame):
    """A small cup on a saucer."""
    p.rect(1, 13, 14, 13, OUT); p.rect(2, 12, 13, 12, CUP_S); p.rect(3, 14, 12, 14, OUT)
    p.rect(2, 13, 13, 13, CUP_D)
    for y in range(7, 12):
        p.put(3, y, OUT); p.put(11, y, OUT)
        p.rect(4, y, 10, y, CUP if y < 10 else CUP_S)
    p.rect(4, 12, 10, 12, OUT)
    p.rect(3, 6, 11, 6, OUT)                                    # brew.11 cloud: the rim seen from just above,
    p.rect(4, 7, 10, 7, c(mix(CUP[:3], (255, 255, 255), 0.55)))   # lit, with the crema inside it
    p.put(3, 7, OUT); p.put(11, 7, OUT)
    p.rect(4, 8, 10, 8, c(foam)); p.put(4, 8, c(liq)); p.put(10, 8, c(liq)); p.put(5, 8, c(mix(foam, (255, 255, 255), 0.5)))
    p.put(7, 8, c(mix(foam, accent, 0.5)))
    p.put(12, 8, OUT); p.put(13, 9, OUT); p.put(13, 10, OUT); p.put(12, 11, OUT); p.put(12, 9, CUP_S); p.put(12, 10, CUP_S)
    # a glowing rune on the cup
    p.put(7, 10, c(accent)); p.put(6, 9, c(accent, 200)); p.put(8, 9, c(accent, 200))
    steam(p, (5, 8), 0, 5, accent, frame)


def mug(p, liq, accent, foam, frame):
    """A round mug with foam art."""
    for y in range(6, 15):
        p.put(2, y, OUT); p.put(11, y, OUT)
        p.rect(3, y, 10, y, CUP if y < 11 else CUP_S)
    p.rect(2, 4, 11, 4, OUT); p.rect(3, 15, 10, 15, OUT); p.put(2, 15, (0, 0, 0, 0)); p.put(11, 15, (0, 0, 0, 0))
    p.put(2, 5, OUT); p.put(11, 5, OUT)
    p.rect(3, 5, 10, 5, c(mix(CUP[:3], (255, 255, 255), 0.55)))          # brew.11 cloud: the lit rim
    p.rect(3, 6, 10, 6, c(liq)); p.rect(4, 6, 9, 6, c(foam)); p.put(5, 6, c(mix(foam, accent, 0.45))); p.put(6, 6, c(accent)); p.put(7, 6, c(mix(foam, accent, 0.45)))
    p.rect(3, 7, 10, 7, c(shade(CUP[:3], 0.88)))                          # the rim's shadow inside
    for y in (8, 9, 10, 11):
        p.put(12, y, CUP_S)
    p.put(12, 7, OUT); p.put(13, 8, OUT); p.put(13, 9, OUT); p.put(13, 10, OUT); p.put(13, 11, OUT); p.put(12, 12, OUT)
    # a band of the drink's magic round the mug, with a star on it
    p.rect(3, 10, 10, 10, c(shade(accent, 0.8))); p.put(6, 9, c(accent)); p.put(6, 11, c(accent)); p.put(5, 10, c(accent)); p.put(7, 10, c(accent))
    p.put(6, 10, c(mix(accent, (255, 255, 255), 0.7)))
    steam(p, (4, 8), 0, 3, accent, frame)


def glass(p, liq, accent, foam, frame, ice=False, cream=False):
    """A tall glass: coffee below, the magic layer above, foam (or cream) on top."""
    for y in range(4, 15):
        p.put(4, y, c(GLASS_E[:3])); p.put(11, y, c(GLASS_E[:3]))
    p.rect(5, 15, 10, 15, c(GLASS_E[:3]))
    for y in range(5, 15):
        col = liq if y >= 10 else mix(liq, accent, 0.55) if y >= 7 else foam
        p.rect(5, y, 10, y, c(col))
    for y in range(7, 10):     # the swirl where the layers meet
        p.put(6 + (y % 3), y, c(mix(accent, (255, 255, 255), 0.45)))
    p.rect(5, 4, 10, 4, c(foam)); p.put(5, 5, c(mix(foam, (255, 255, 255), 0.4)))
    if cream:
        p.rect(5, 3, 10, 3, c(foam)); p.rect(6, 2, 9, 2, c(foam)); p.put(7, 1, c(foam)); p.put(8, 2, c(accent))
    if ice:
        p.put(6, 11, (230, 248, 255, 230)); p.put(9, 12, (230, 248, 255, 230)); p.put(7, 13, (230, 248, 255, 230))
    p.put(11, 6, (255, 255, 255, 160))   # light on the glass
    for y in range(6, 14, 3):           # brew.11 cloud: a streak of light down the left of the glass
        p.put(5, y, c(mix(p.px[5, y][:3], (255, 255, 255), 0.45)))
    # outline round the outside
    for y in range(1, 16):
        for x in range(16):
            if p.empty(x, y) and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and not p.empty(x + dx, y + dy) and p.px[x + dx, y + dy][3] > 150
                                     for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                if x in (3, 12) or y == 16:
                    p.put(x, y, OUT)
    if not cream:
        steam(p, (6, 9), 0, 3, accent, frame)


def light(p):
    """brew.11 cloud (round 57): match the older café cups: light from the left (each solid pixel a little darker to the
    right), and the near-black outline turned into a dark shade of what it borders, so the cups don't look cut out."""
    src = p.im.copy().load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = src[x, y]
            if a < 255:
                continue
            if (r, g, b, a) == OUT:
                nb = [src[x + dx, y + dy] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
                      if 0 <= x + dx < 16 and 0 <= y + dy < 16 and src[x + dx, y + dy][3] == 255 and src[x + dx, y + dy] != OUT]
                if nb:
                    m = tuple(sum(n[i] for n in nb) // len(nb) for i in range(3))
                    p.put(x, y, c(mix(shade(m, 0.34), OUT[:3], 0.35)))
                continue
            p.put(x, y, c(shade((r, g, b), 1.1 - 0.022 * x)))


# name: (shape, liquid, foam, magic colour, extra)
DRINKS = {
    "arcane_espresso": ("espresso", (60, 34, 22), (176, 120, 70), (160, 110, 240), {}),
    "ristretto_elixir": ("espresso", (30, 14, 8), (120, 70, 36), (255, 170, 60), {}),
    "cinder_roast": ("espresso", (60, 24, 14), (214, 110, 50), (255, 110, 30), {}),
    "thunderhead_shot": ("espresso", (40, 30, 30), (180, 196, 214), (120, 200, 255), {}),
    "bloodmoon_ristretto": ("espresso", (70, 8, 16), (150, 40, 50), (230, 40, 60), {}),
    "mana_mocha": ("mug", (88, 50, 30), (214, 190, 240), (150, 100, 240), {}),
    "wildwood_mocha": ("mug", (76, 50, 28), (176, 210, 130), (110, 200, 70), {}),
    "abyssal_black_brew": ("mug", (20, 14, 30), (70, 56, 110), (140, 90, 230), {}),
    "evokers_cortado": ("mug", (96, 60, 34), (226, 214, 190), (70, 200, 120), {}),
    "sanctified_macchiato": ("glass", (110, 70, 40), (250, 244, 220), (255, 222, 110), {}),
    "moonlit_mana_latte": ("glass", (96, 64, 50), (232, 230, 250), (170, 150, 250), {}),
    "archmages_latte": ("glass", (150, 96, 46), (250, 232, 190), (255, 196, 70), {"cream": True}),
    "frostpeak_frappe": ("glass", (110, 82, 64), (244, 250, 255), (140, 214, 245), {"cream": True, "ice": True}),
    # the second ten
    "phoenix_flat_white": ("espresso", (120, 70, 30), (250, 210, 140), (255, 150, 40), {}),
    "wyrmfire_espresso": ("espresso", (60, 14, 40), (200, 90, 150), (230, 70, 190), {}),
    "golems_grind": ("espresso", (50, 40, 34), (160, 156, 150), (200, 200, 205), {}),
    "starfall_cappuccino": ("mug", (70, 46, 30), (220, 214, 250), (110, 90, 230), {}),
    "spellweavers_mocha": ("mug", (88, 50, 34), (230, 200, 240), (210, 120, 235), {}),
    "shadowstep_brew": ("mug", (18, 16, 22), (60, 60, 76), (150, 150, 190), {}),
    "runic_cold_foam": ("glass", (70, 46, 30), (200, 220, 255), (70, 120, 240), {"ice": True}),
    "fairy_ring_frappe": ("glass", (110, 76, 56), (255, 220, 236), (245, 140, 200), {"cream": True, "ice": True}),
    "sirens_sea_salt_latte": ("glass", (100, 70, 50), (226, 246, 244), (80, 210, 200), {}),
    "chronomancers_cold_brew": ("glass", (60, 40, 26), (230, 214, 170), (235, 200, 100), {"ice": True}),
}
SPARKS = [((1, 2), (13, 3)), ((14, 5), (2, 6)), ((13, 1), (1, 9)), ((2, 3), (14, 7))]


def draw(name, frame):
    global CUP, CUP_S, CUP_D
    shape, liq, foam, acc, extra = DRINKS[name]
    CUP = c(mix((240, 236, 228), acc, 0.18)); CUP_S = c(mix((206, 198, 188), acc, 0.25)); CUP_D = c(mix((160, 150, 142), acc, 0.3))
    p = Pic()
    {"espresso": espresso, "mug": mug}.get(shape, lambda *a: None)(p, liq, acc, foam, frame)
    if shape == "glass":
        glass(p, liq, acc, foam, frame, **extra)
    light(p)
    a, b = SPARKS[frame]
    sparkle(p, *a, acc, True)
    sparkle(p, *b, acc, frame % 2 == 0)
    return p.im


if __name__ == "__main__":
    for n in DRINKS:
        sheet = Image.new("RGBA", (16, 64), (0, 0, 0, 0))
        for f in range(4):
            sheet.paste(draw(n, f), (0, f * 16))
        sheet.save(os.path.join(T, n + ".png"))
        with open(os.path.join(T, n + ".png.mcmeta"), "w", newline="\n") as fh:
            fh.write('{\n  "animation": {\n    "frametime": 5,\n    "interpolate": false\n  }\n}\n')
    print(len(DRINKS), "cups drawn")
