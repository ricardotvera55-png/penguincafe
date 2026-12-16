"""Penguin Café textures (pixel art drawn in code; the feast, pie and tray reuse Farmer's Delight's own art, recoloured).
python -I art.py  ->  resources/assets/penguincafe/textures/..."""
import colorsys, io, os, zipfile
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(HERE, "resources", "assets", "penguincafe", "textures")
FD = r"C:\Users\ricar\curseforge\minecraft\Instances\EmiCardo 1.21.1\mods\FarmersDelight-1.21.1-1.3.4.jar"


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


class C:
    def __init__(self, w=16, h=16):
        self.im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.w, self.h = w, h

    def p(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.im.putpixel((x, y), c)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.p(x, y, c)

    def get(self, x, y):
        return self.im.getpixel((x, y))

    def outline(self, c):
        src = self.im.copy()
        for y in range(self.h):
            for x in range(self.w):
                if src.getpixel((x, y))[3] == 0:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        xx, yy = x + dx, y + dy
                        if 0 <= xx < self.w and 0 <= yy < self.h and src.getpixel((xx, yy))[3] > 0 and src.getpixel((xx, yy)) != c:
                            self.p(x, y, c)
                            break

    def save(self, rel):
        path = os.path.join(TEX, rel + ".png")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        self.im.save(path)


OUT = hexc("2a1a12")


# ---------------------------------------------------------------- beans
def beans(name, base):
    c = C()
    spots = [(3, 5), (8, 3), (9, 9), (4, 10)]
    for (x, y) in spots:
        for dy in range(4):
            for dx in range(3):
                if (dx, dy) in ((0, 0), (2, 0), (0, 3), (2, 3)):
                    continue
                c.p(x + dx, y + dy, shade(base, 1.15 if dx == 0 else (0.85 if dx == 2 else 1.0)))
        c.p(x + 1, y + 1, shade(base, 0.55))
        c.p(x + 1, y + 2, shade(base, 0.55))
    c.outline(shade(base, 0.45))
    c.save("item/" + name)


beans("green_coffee_beans", hexc("8fae6b"))
beans("light_roast_beans", hexc("b5814c"))
beans("medium_roast_beans", hexc("7c4a26"))
beans("dark_roast_beans", hexc("4a2a16"))
beans("burnt_coffee_beans", hexc("231a16"))


def grounds():
    c = C()
    import random
    r = random.Random(7)
    for y in range(8, 15):
        half = (y - 7) + 1
        for x in range(8 - half, 8 + half):
            if 1 <= x <= 14:
                c.p(x, y, shade(hexc("4a3020"), 0.7 + 0.6 * r.random()))
    c.outline(hexc("1d120b"))
    c.save("item/spent_coffee_grounds")


grounds()


def cascara():
    c = C()
    for (x, y) in ((3, 4), (9, 3), (6, 9), (10, 10), (2, 11)):
        c.rect(x, y, x + 2, y + 1, hexc("8c2f1e"))
        c.p(x + 1, y, hexc("b9503a"))
        c.p(x + 3, y + 1, hexc("6a2316"))
    c.outline(hexc("3a120b"))
    c.save("item/cascara")


cascara()


# ---------------------------------------------------------------- cups, glasses, bottles
def cup(name, liquid, body=hexc("f2efe8"), saucer=True, foam=None, deco=None):
    c = C()
    for y in range(6, 13):
        for x in range(3, 12):
            col = body
            if x >= 10:
                col = shade(body, 0.85)
            if x == 3:
                col = shade(body, 1.05)
            c.p(x, y, col)
    c.rect(4, 13, 10, 13, shade(body, 0.8))
    for (x, y) in ((12, 7), (13, 8), (13, 9), (13, 10), (12, 11)):
        c.p(x, y, shade(body, 0.8))
    c.rect(3, 5, 11, 5, shade(body, 0.95))
    c.rect(4, 5, 10, 5, liquid)
    c.rect(4, 6, 10, 6, shade(liquid, 0.8))
    if foam:
        c.rect(5, 5, 9, 5, foam)
    if deco:
        c.rect(3, 9, 11, 9, deco)
        c.p(5, 10, deco); c.p(8, 10, deco)
    if saucer:
        c.rect(1, 14, 14, 14, shade(body, 0.9))
        c.rect(2, 15, 13, 15, shade(body, 0.7))
    c.outline(hexc("4b3a30"))
    c.save("item/" + name)


def glass(name, layers, top=None, ice=False, star=False):
    """layers: list of (height, colour) from the bottom."""
    c = C()
    rim = hexc("d9eef2", 200)
    for y in range(3, 15):
        c.p(4, y, rim)
        c.p(11, y, rim)
    c.rect(5, 14, 10, 14, rim)
    y = 13
    for h, col in layers:
        for _ in range(h):
            if y < 4:
                break
            c.rect(5, y, 10, y, col)
            c.p(5, y, shade(col, 1.12))
            c.p(10, y, shade(col, 0.85))
            y -= 1
    if top:
        c.rect(5, y, 10, y, top)
        c.p(6, y - 1, top); c.p(8, y - 1, top)
    if ice:
        c.rect(6, 6, 7, 7, hexc("e9f8ff", 230))
        c.rect(8, 9, 9, 10, hexc("e9f8ff", 210))
    if star:
        for (x, yy) in ((6, 6), (9, 8), (7, 11)):
            c.p(x, yy, hexc("fff6b0"))
    c.outline(hexc("5d7480"))
    c.save("item/" + name)


def bottle(name, liquid, glow=None, small=False):
    c = C()
    cork = hexc("a07850")
    if small:
        c.rect(6, 3, 9, 3, cork)
        c.rect(6, 4, 9, 5, hexc("cfe3e8", 200))
        body = [(6, 5, 9), (7, 4, 11), (8, 4, 11), (9, 4, 11), (10, 4, 11), (11, 4, 11), (12, 5, 10), (13, 6, 9)]
        y0 = 6
    else:
        c.rect(6, 1, 9, 2, cork)
        c.rect(6, 3, 9, 4, hexc("cfe3e8", 200))
        body = [(5, 5, 10), (6, 4, 11), (7, 3, 12), (8, 3, 12), (9, 3, 12), (10, 3, 12), (11, 3, 12), (12, 4, 11), (13, 5, 10)]
        y0 = 5
    for (y, a, b) in body:
        for x in range(a, b + 1):
            col = liquid if y >= y0 + 1 else hexc("cfe3e8", 200)
            if x == a:
                col = shade(col, 1.2)
            if x == b:
                col = shade(col, 0.8)
            c.p(x, y, col)
    if glow:
        for (x, y) in ((6, 9), (9, 11), (8, 8), (10, 10)):
            c.p(x, y, glow)
    c.outline(hexc("2c2c38"))
    c.save("item/" + name)


ESP = hexc("3b2314")
CREMA = hexc("c8925a")
cup("moka_espresso", ESP, foam=CREMA)
cup("turkish_coffee", hexc("2a170c"), body=hexc("e9e1d4"), deco=hexc("b23a2e"), foam=hexc("6b4a2e"))
cup("cafe_de_olla", hexc("4a2a16"), body=hexc("b8683a"), saucer=False)
cup("mocha", hexc("5a3520"), foam=hexc("f4efe6"))
glass("egg_coffee", [(6, hexc("3b2314"))], top=hexc("f4d06f"))
glass("cafe_bombon", [(4, hexc("efe1bd")), (4, hexc("3b2314"))])
glass("dalgona_coffee", [(5, hexc("f3f0ea")), (3, hexc("c48a52"))], top=hexc("d9a46b"))
glass("cascara_tea", [(8, hexc("b5532e", 220))])
bottle("arcane_espresso", hexc("5b3a8c"), glow=hexc("c9a8ff"))
bottle("mana_mocha", hexc("4f5fc0"), glow=hexc("a9c9ff"))
bottle("ristretto_elixir", hexc("1e0f07"), glow=hexc("d08c3a"), small=True)
glass("cold_brew_of_focus", [(8, hexc("3e2a1e"))], ice=True)
glass("cosmic_latte", [(8, hexc("f2e3c6"))], top=hexc("fff8e8"), star=True)
glass("caramel_magic_latte", [(3, hexc("4a2c1a")), (4, hexc("d8b58a")), (2, hexc("efe2cc"))], top=hexc("c98b4a"))
bottle("espresso_ink", hexc("24140a"), glow=hexc("6b4a2e"), small=True)


def cup_of_grounds():
    c = C()
    body = hexc("e9e1d4")
    for y in range(5, 12):
        for x in range(4, 12):
            c.p(x, y, body if x < 10 else shade(body, 0.85))
    c.rect(4, 11, 11, 11, hexc("b23a2e"))
    for (x, y) in ((5, 6), (7, 7), (9, 6), (6, 9), (8, 9)):
        c.p(x, y, hexc("3b2314"))
    c.rect(2, 13, 13, 13, shade(body, 0.9))
    c.rect(3, 14, 12, 14, shade(body, 0.7))
    c.outline(hexc("4b3a30"))
    c.save("item/cup_of_grounds")


cup_of_grounds()


def grimoire():
    c = C()
    leather = hexc("5a3520")
    c.rect(3, 2, 12, 13, leather)
    c.rect(3, 2, 4, 13, shade(leather, 0.7))
    c.rect(12, 3, 13, 13, hexc("efe3c8"))
    c.rect(5, 2, 12, 2, shade(leather, 1.2))
    gold = hexc("e8c547")
    for (x, y) in ((7, 6), (8, 5), (9, 6), (9, 7), (9, 8), (8, 9), (7, 8), (7, 7)):
        c.p(x, y, gold)
    c.p(8, 7, shade(leather, 0.6)); c.p(8, 6, hexc("3b2314")); c.p(8, 8, hexc("3b2314"))
    c.rect(5, 11, 11, 11, gold)
    c.outline(hexc("24140a"))
    c.save("item/baristas_grimoire")


grimoire()


def bowl_food(name, mound):
    c = C()
    wood = hexc("8a5a32")
    for y in range(9, 14):
        inset = (y - 9) // 2
        c.rect(2 + inset, y, 13 - inset, y, wood if y > 9 else shade(wood, 1.15))
    c.rect(2, 9, 13, 9, shade(wood, 0.8))
    mound(c)
    c.outline(hexc("2a1a12"))
    c.save("item/" + name)


def tiramisu_mound(c):
    for y, col in ((5, hexc("6b4a2e")), (6, hexc("f1e6cf")), (7, hexc("8a5a32")), (8, hexc("f1e6cf"))):
        c.rect(4, y, 11, y, col)
    for x in (5, 7, 9):
        c.p(x, 5, hexc("4a2a16"))


def ham_mound(c):
    c.rect(4, 5, 11, 8, hexc("6a3a22"))
    c.rect(5, 4, 10, 4, hexc("8a4e2c"))
    c.p(6, 6, hexc("c08060")); c.p(9, 7, hexc("c08060"))
    c.rect(11, 3, 12, 4, hexc("efe8dc"))


def affogato_mound(c):
    c.rect(5, 4, 10, 8, hexc("f6f1e7"))
    c.rect(6, 3, 9, 3, hexc("f6f1e7"))
    c.rect(5, 7, 10, 8, hexc("6b4a2e"))
    c.p(6, 5, hexc("2a1a12")); c.p(9, 5, hexc("2a1a12")); c.p(7, 6, hexc("f0a030")); c.p(8, 6, hexc("f0a030"))


bowl_food("tiramisu_slice", tiramisu_mound)
bowl_food("coffee_glazed_ham", ham_mound)
bowl_food("penguin_affogato", affogato_mound)


def steak():
    c = C()
    c.rect(3, 5, 12, 11, hexc("7a3a22"))
    c.rect(4, 4, 11, 4, hexc("7a3a22"))
    c.rect(4, 12, 11, 12, hexc("7a3a22"))
    import random
    r = random.Random(3)
    for _ in range(14):
        c.p(r.randint(4, 11), r.randint(5, 11), hexc("2a170c"))
    c.rect(11, 6, 12, 9, hexc("efe3c8"))
    c.outline(hexc("2a1208"))
    c.save("item/coffee_rubbed_steak")


steak()


def pancakes():
    c = C()
    for i, y in enumerate((12, 10, 8)):
        c.rect(3, y, 12, y + 1, hexc("6b4128") if i % 2 == 0 else hexc("8a5634"))
    c.rect(5, 7, 10, 7, hexc("3b2314"))
    c.p(7, 6, hexc("f4efe6")); c.p(8, 6, hexc("f4efe6"))
    c.rect(2, 14, 13, 14, hexc("e9e6e0"))
    c.outline(hexc("24140a"))
    c.save("item/mocha_pancakes")


pancakes()


def brownie():
    c = C()
    c.rect(4, 6, 11, 11, hexc("3a2012"))
    c.rect(4, 6, 11, 6, hexc("5a3520"))
    c.p(6, 8, hexc("6b4a2e")); c.p(9, 9, hexc("6b4a2e")); c.p(7, 10, hexc("6b4a2e"))
    c.outline(hexc("160b05"))
    c.save("item/espresso_brownie")


brownie()


def cake_slice():
    c = C()
    c.rect(3, 7, 12, 12, hexc("c89462"))
    c.rect(3, 9, 12, 9, hexc("6b4a2e"))
    c.rect(3, 6, 12, 6, hexc("e8d7b0"))
    for x in (4, 6, 8, 10):
        c.p(x, 5, hexc("8a5a32"))
    c.outline(hexc("3a2012"))
    c.save("item/coffee_cake_slice")


cake_slice()


# ---------------------------------------------------------------- block textures
def solid(rel, base, noise=0.08, seed=1):
    import random
    r = random.Random(seed)
    c = C()
    for y in range(16):
        for x in range(16):
            c.p(x, y, shade(base, 1 + (r.random() - 0.5) * 2 * noise))
    return c


s = solid("block/moka_pot", hexc("a8adb3"), 0.06)
for y in range(16):
    for x in (3, 7, 11):
        s.p(x, y, hexc("8d9298"))
s.save("block/moka_pot")
solid("block/moka_pot_handle", hexc("26262b"), 0.05).save("block/moka_pot_handle")
s = solid("block/cezve", hexc("c06a3a"), 0.1, 2)
for x in range(16):
    s.p(x, 2, hexc("e08a52")); s.p(x, 13, hexc("8a4424"))
s.save("block/cezve")
solid("block/cezve_handle", hexc("6a4428"), 0.1, 3).save("block/cezve_handle")
solid("block/coffee_inside", hexc("2a170c"), 0.12, 4).save("block/coffee_inside")

cloth = C()
for y in range(16):
    for x in range(16):
        cloth.p(x, y, hexc("c0392b") if ((x // 4) + (y // 4)) % 2 == 0 else hexc("f4efe6"))
cloth.save("block/cafe_table_top")
s = solid("block/cafe_table_wood", hexc("6a4428"), 0.1, 5)
for y in range(16):
    s.p(5, y, hexc("5a3820")); s.p(11, y, hexc("5a3820"))
s.save("block/cafe_table_wood")
solid("block/cafe_table_metal", hexc("2e2e33"), 0.06, 6).save("block/cafe_table_metal")

# tiramisu block: cocoa-dusted top, layered side
t = solid("x", hexc("6b4a2e"), 0.18, 7)
t.save("block/tiramisu_top")
side = C()
for y in range(16):
    col = [hexc("6b4a2e"), hexc("f1e6cf"), hexc("f1e6cf"), hexc("8a5a32"), hexc("8a5a32"), hexc("f1e6cf"), hexc("f1e6cf"), hexc("a0703c")][(y // 2) % 8]
    for x in range(16):
        side.p(x, y, col)
side.save("block/tiramisu_side")


# ---------------------------------------------------------------- recolours of Farmer's Delight art
def fd(rel):
    with zipfile.ZipFile(FD) as z:
        return Image.open(io.BytesIO(z.read("assets/farmersdelight/textures/" + rel + ".png"))).convert("RGBA")


def recolor(img, hue, sat_mul, val_mul):
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s_, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if hue is not None:
                h = hue
            s_ = min(1, s_ * sat_mul)
            v = min(1, v * val_mul)
            rr, gg, bb = colorsys.hsv_to_rgb(h, s_, v)
            px[x, y] = (int(rr * 255), int(gg * 255), int(bb * 255), a)
    return out


def save_img(img, rel):
    path = os.path.join(TEX, rel + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


COFFEE_HUE = 0.07
save_img(recolor(fd("block/honey_glazed_ham"), COFFEE_HUE, 1.0, 0.55), "block/coffee_glazed_ham")
save_img(recolor(fd("block/honey_glazed_ham_details"), COFFEE_HUE, 0.9, 0.7), "block/coffee_glazed_ham_details")
save_img(recolor(fd("item/honey_glazed_ham_block"), COFFEE_HUE, 1.0, 0.6), "item/coffee_glazed_ham_block")
save_img(recolor(fd("block/apple_pie_top"), COFFEE_HUE, 0.8, 0.6), "block/coffee_cake_top")
save_img(recolor(fd("block/apple_pie_inner"), COFFEE_HUE, 0.7, 0.7), "block/coffee_cake_inner")
save_img(recolor(fd("item/apple_pie_slice"), COFFEE_HUE, 0.8, 0.65), "item/coffee_cake_slice")


def item_from_feast():
    c = C()
    tray = hexc("9a9a9a")
    c.rect(1, 11, 14, 13, tray)
    c.rect(2, 14, 13, 14, shade(tray, 0.7))
    for y, col in ((5, hexc("6b4a2e")), (6, hexc("f1e6cf")), (7, hexc("f1e6cf")), (8, hexc("8a5a32")), (9, hexc("f1e6cf")), (10, hexc("a0703c"))):
        c.rect(3, y, 12, y, col)
    for x in (4, 6, 8, 10):
        c.p(x, 5, hexc("4a2a16"))
    c.outline(hexc("2a1a12"))
    c.save("item/tiramisu")


item_from_feast()


def coffee_cake_item():
    c = C()
    c.rect(2, 8, 13, 13, hexc("c89462"))
    c.rect(2, 10, 13, 10, hexc("6b4a2e"))
    c.rect(2, 7, 13, 7, hexc("e8d7b0"))
    for x in range(3, 13, 2):
        c.p(x, 6, hexc("8a5a32"))
    c.rect(1, 14, 14, 14, hexc("d9d4c8"))
    c.outline(hexc("3a2012"))
    c.save("item/coffee_cake")


coffee_cake_item()


# ---------------------------------------------------------------- effect icons (18x18)
def icon(name, draw):
    c = C(18, 18)
    draw(c)
    c.outline(hexc("1a1a1a"))
    c.save("mob_effect/" + name)


def bean_icon(col):
    def d(c):
        for y in range(4, 14):
            for x in range(5, 13):
                if (x - 8.5) ** 2 / 14 + (y - 8.5) ** 2 / 26 <= 1:
                    c.p(x, y, col)
        for y in range(5, 13):
            c.p(9 if y % 3 else 8, y, shade(col, 0.5))
    return d


icon("perked_up", bean_icon(hexc("8b5a2b")))
icon("jitters", lambda c: [c.p(x, 9 + (2 if x % 4 < 2 else -2), hexc("e8a040")) for x in range(2, 16)] and None)
icon("arcane_focus", bean_icon(hexc("7a52d0")))
icon("ristretto_rush", bean_icon(hexc("2a1408")))
icon("cold_focus", bean_icon(hexc("9fd8f0")))
icon("cosmic_focus", lambda c: [c.p(x, y, hexc("f2e3c6")) for x in range(4, 14) for y in range(4, 14) if abs(x - 8.5) + abs(y - 8.5) <= 5] and None)
icon("caramel_focus", lambda c: ([c.p(x, y, hexc("c98b4a")) for x in range(4, 14) for y in range(5, 14) if (x - 8.5) ** 2 + (y - 9.5) ** 2 <= 18], [c.p(x, 4 + (x % 3 == 0), hexc("f4d9a8")) for x in range(5, 13)], c.p(8, 7, hexc("b47ef0")), c.p(10, 10, hexc("b47ef0"))) and None)
icon("coffee_hour", lambda c: (c.rect(5, 7, 12, 13, hexc("f2efe8")), c.rect(6, 7, 11, 7, hexc("3b2314")), c.p(13, 9, hexc("f2efe8")), c.p(13, 10, hexc("f2efe8"))) and None)
icon("omen_crown", lambda c: (c.rect(4, 9, 13, 12, hexc("e8c547")), [c.p(x, 8, hexc("e8c547")) for x in (4, 8, 9, 13)], [c.p(x, 7, hexc("e8c547")) for x in (4, 8, 13)]) and None)
icon("omen_bird", lambda c: [c.p(x, 8 + abs(x - 9) // 2, hexc("8fc9e8")) for x in range(3, 16)] and None)
icon("omen_fish", lambda c: (c.rect(5, 7, 11, 11, hexc("4c7fd0")), c.rect(12, 6, 13, 12, hexc("4c7fd0")), c.p(6, 8, hexc("ffffff"))) and None)
icon("omen_horseshoe", lambda c: ([c.p(x, y, hexc("7bc96f")) for x in range(4, 14) for y in range(4, 15) if 9 <= (x - 8.5) ** 2 + (y - 8) ** 2 <= 22 and y < 13 or (y >= 13 and x in (4, 5, 12, 13))]) and None)
print("art done")
