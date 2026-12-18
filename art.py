"""Penguin Café textures (pixel art drawn in code; the feast, pie and ham reuse Farmer's Delight's own art, recoloured).
python -I art.py  ->  resources/assets/penguincafe/textures/...

brew.10 (rounds 24-28, on brew.5): café Cubano under a golden espumita crown, espresso Romano with a lemon twist and wedge,
yuanyang as milk tea over coffee, a taller tiramisu slice with its rim showing, an oily shine on the dark roast beans;
mocha pancakes as three lit pancakes under syrup and cream, a lit crust edge on the brownie, cascara as curled husks,
cascara tea clear amber-red with husks floating; (rounds 29-30, on her teas) a star anise afloat on the Starlit Chai, an
aurora band round the matcha cup, a clear rose petal in the Nebula Rose Tea, amber zigzag shake marks on the Jitters icon.

brew.11 (rounds 31-36): lumpy streusel on the coffee cake slice and two icing drizzles on its block top, a penguin
affogato with white eye patches, a café bombón with a thick crema over golden condensed milk, a smaller Perked Up
arrow, nail heads in the horseshoe omen's groove, steam on the Romano, mocha and pumpkin spice latte, loose grain on the
spent grounds; in res.py the cezve shaped like a real one (foot, low belly, shoulder, neck, flared rim).
brew.12 (rounds 37-43, a deeper pass): bubbles rise in the arcane espresso, mana mocha and ristretto elixir; sparkles
twinkle on them, the cold brew, the cup of grounds, the Starlit Chai and the Aurora Matcha; her Cosmic Latte's stars
flicker; the burnt beans' embers breathe; the cezve's Turkish coffee foams (an animated block texture); the Coffee Hour,
Cosmic Focus and Ristretto Rush icons move; a feather quill in the espresso ink, a tooled bevel on the grimoire, a piped
peak on the dalgona; a cast ring on the café table's pole.
brew.13 (rounds 44-46): the Penguin Affogato's penguin blinks (twice, now and then); the Greek Frappé's ice catches the
light and a fleck of foam drifts; save_strip takes per-frame times. Rounds 47-48: the Café Bombón's swirl turns with a
glint up its spoon; the Dalgona's ice glints and its peak glows. Round 49: a thread of gold runs over the Espresso Ink. (The barista penguin's café life is in src/.)
brew.14 (rounds 50-53): the grimoire's steam drifts and its gold bar glints; the steak sizzles; syrup runs down the
pancakes; the cascara husks drift in the tea. frames_of takes per-frame times too.
Round 54: sheen() slides light across the brownie's top, the ham's coffee glaze and the dark roast's oil.

teas for her (on brew.10): Starlit Chai in a clay kulhad, Aurora Matcha Latte in a cream cup with a milk leaf, Nebula Rose
Tea in a glass teacup (pink to violet, a petal afloat), Twilight Butterfly Pea Tea iced, blue turning violet, with a
starfruit star on the rim; the chai and matcha steam, the two glasses twinkle like her London Fog.

brew.3 (polish): shaded cups with steam, see-through glasses with a shine, round flasks, proper beans, new effect icons,
faceted moka pot, hammered copper cezve, a tablecloth that hangs over the table's edge. Outlines take the colour of what
they border (darker), not one flat brown.

brew.8: animated: steam rises from the hot drinks, her and his drinks twinkle (save_strip, .mcmeta); five new coffees (pumpkin spice latte, Greek frappé, café Cubano, yuanyang, espresso Romano); the burnt
beans and the ristretto elixir lifted so they still read on the dark hotbar.

brew.7: hand-drawn flasks (liquid to the shoulder, glowing bubbles), a damp mound of spent grounds, the grimoire with gold
corners, a mug on the cover and a ribbon; the bowl servings in a bowl with a lit rim (bowl());
the tiramisu feast on its tray, café de olla in a round clay jarrito; the cup of grounds as an upturned fincan, an ink
bottle with a quill; Farmer's Delight art recoloured by hue (recolor_by), so the ham stays pink under a coffee glaze.

brew.6: demitasse and fincan with their coffee showing, a mocha mug under cream, plumper beans with a clear crease;
icons for Jitters (after-image), Coffee Hour, the horseshoe and crown; lit edges on the moka pot.

brew.5: every other drink in its own vessel (hand(): a bombón glass with a spoon, egg coffee in its hot-water bowl,
a cascara tea mug, a dalgona cloud, cold brew on the rocks, her Cosmic Latte, a penguin affogato in a coupe).

brew.4 (polish): his Caramel Magic Latte and her Cosmic London Fog drawn pixel by pixel (draw_map), the steak, brownie,
coffee cake, pancakes and cascara redrawn (paint); new icons for Caramel Focus (his latte), Perked Up, Ristretto Rush,
and the bird and fish omens."""
import colorsys, io, math, os, random, zipfile
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(HERE, "resources", "assets", "penguincafe", "textures")
# Farmer's Delight 1.21.1-1.3.4 textures that the coffee cake / glazed ham are recoloured from, copied into refs/fd/
FD_REFS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "refs", "fd")


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(4))


class C:
    def __init__(self, w=16, h=16):
        self.im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.w, self.h = w, h

    def p(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.im.putpixel((x, y), c)

    def blend(self, x, y, c):
        """Paint c over what is there (c's alpha says how much)."""
        if not (0 <= x < self.w and 0 <= y < self.h):
            return
        under = self.im.getpixel((x, y))
        a = c[3] / 255
        if under[3] == 0:
            self.im.putpixel((x, y), c)
            return
        out = tuple(int(round(under[i] * (1 - a) + c[i] * a)) for i in range(3)) + (max(under[3], c[3]),)
        self.im.putpixel((x, y), out)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.p(x, y, c)

    def get(self, x, y):
        return self.im.getpixel((x, y))

    def filled(self, x, y):
        return 0 <= x < self.w and 0 <= y < self.h and self.im.getpixel((x, y))[3] > 0

    def outline(self, c=None, f=0.42, minalpha=90):
        """Selective outline: each empty pixel next to the drawing takes the darkened colour of its neighbour (or c)."""
        src = self.im.copy()
        for y in range(self.h):
            for x in range(self.w):
                if src.getpixel((x, y))[3] != 0:
                    continue
                for dx, dy in ((0, 1), (1, 0), (-1, 0), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < self.w and 0 <= yy < self.h:
                        n = src.getpixel((xx, yy))
                        if n[3] >= minalpha:
                            col = c if c else shade(n, f)
                            self.p(x, y, col[:3] + (255,))
                            break

    def save(self, rel):
        path = os.path.join(TEX, rel + ".png")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        self.im.save(path)


def sparkle(c, x, y, col, big=False):
    c.p(x, y, (255, 255, 255, 255))
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        c.p(x + dx, y + dy, col)
    if big:
        for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            c.p(x + dx, y + dy, col[:3] + (150,))


# ---------------------------------------------------------------- brew.8: animation
def save_strip(rel, frames, frametime, times=None):
    """An animated texture: the frames stacked top to bottom, with its .png.mcmeta beside it. brew.13: times gives each
    frame its own length in ticks (a blink is short, the open eyes long)."""
    w, h = frames[0].size
    strip = Image.new("RGBA", (w, h * len(frames)), (0, 0, 0, 0))
    for i, f in enumerate(frames):
        strip.paste(f, (0, i * h))
    path = os.path.join(TEX, rel + ".png")
    strip.save(path)
    with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
        if times:
            fr = ",\n".join('      {"index": %d, "time": %d}' % (i, t) for i, t in enumerate(times))
            f.write('{\n  "animation": {\n    "interpolate": false,\n    "frames": [\n%s\n    ]\n  }\n}\n' % fr)
        else:
            f.write('{\n  "animation": {\n    "frametime": %d,\n    "interpolate": false\n  }\n}\n' % frametime)


SWAY = [0, 0, 1, 1, 0, 0, -1, -1]


def animate_steam(name, frames=4, frametime=5, glints=()):
    """Lift the steam (see-through white) off a hot drink and let it rise: each wisp becomes three pixels climbing from
    where it started, fading as they go; a second wisp runs two frames behind the first."""
    path = os.path.join(TEX, "item", name + ".png")
    base = Image.open(path).convert("RGBA")
    pts = [(x, y) for y in range(base.height) for x in range(base.width)
           if base.getpixel((x, y))[:3] == (255, 255, 255) and 0 < base.getpixel((x, y))[3] < 255]
    for (x, y) in pts:
        base.putpixel((x, y), (0, 0, 0, 0))
    clusters = []
    for (x, y) in sorted(pts):
        for cl in clusters:
            if any(abs(x - cx) <= 1 for (cx, cy) in cl):
                cl.append((x, y)); break
        else:
            clusters.append([(x, y)])
    out = []
    for f in range(frames):
        im = base.copy()
        for i, cl in enumerate(clusters):
            x0, y0 = max(cl, key=lambda p: p[1])
            phase = (f + 2 * i) % frames
            for j, a in enumerate((200, 160, 110)):
                k = phase + j
                x, y = x0 + SWAY[k % len(SWAY)], y0 - k + 1
                if 0 <= y < im.height and 0 <= x < im.width and im.getpixel((x, y))[3] == 0:
                    im.putpixel((x, y), (255, 255, 255, a))
        for i, (gx, gy) in enumerate(glints):             # brew.11: a small sparkle shrinks to a glint and back
            if (f + i) % 4 == 3:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    im.putpixel((gx + dx, gy + dy), (0, 0, 0, 0))
                im.putpixel((gx, gy), base.getpixel((gx + 1, gy)))
        out.append(im)
    save_strip("item/" + name, out, frametime)


# ---------------------------------------------------------------- beans
def bean(c, cx, cy, base, ang, rx=2.3, ry=3.1):
    """One roasted bean: an oval with light from the top left and the S-shaped crease."""
    ca, sa = math.cos(ang), math.sin(ang)
    for y in range(c.h):
        for x in range(c.w):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            u, v = dx * ca + dy * sa, -dx * sa + dy * ca      # u across, v along
            if (u / rx) ** 2 + (v / ry) ** 2 > 1:
                continue
            light = 1.0 + 0.28 * (-(dx + dy) / (rx + ry) * 1.6)
            col = shade(base, light)
            if abs(u - 0.55 * math.sin(v * 1.1 * 3.1 / ry)) < 0.5 and abs(v) < ry - 0.5:
                col = shade(base, 0.5)
            c.p(x, y, col)


# ---------------------------------------------------------------- cups
# ---------------------------------------------------------------- glasses
GLASS = (214, 236, 242, 150)
GLASS_DK = (150, 186, 198, 190)


def draw_map(c, rows, pal, ramp=""):
    """Hand-placed pixels: one string per row, '.' is empty; letters in ramp get the light-from-the-left ramp."""
    shades = {5: 1.12, 6: 1.04, 7: 1.0, 8: 0.95, 9: 0.88, 10: 0.78}
    for y, row in enumerate(rows):
        assert len(row) == c.w, (y, row)
        for x, ch in enumerate(row):
            if ch != ".":
                c.p(x, y, shade(pal[ch], shades.get(x, 1.0)) if ch in ramp else pal[ch])


# brew.4: his Caramel Magic Latte, drawn by hand: a swirl of cream over the rim with a caramel lattice and a caramel bead,
# caramel running down the inside of the glass into the caramel layer, espresso at the bottom, violet sparks
CARAMEL_LATTE = [
    "................",
    ".......KC.......",
    "......WWWv......",
    ".....WCCWCv.....",
    "....WWWWCWvv....",
    "...WCWWWWWCvv...",
    "....GvCvvvvg....",
    "....GMCMMCMg....",
    "....GLCLLCLg....",
    "....GLLLLLLg....",
    "....GAAAAAAg....",
    "....GKAAAAAg....",
    "....GEEEEEEg....",
    "....GEEEEEEg....",
    "....FFFFFFFF....",
    "................"]
# brew.4: her Cosmic London Fog: a cloud of vanilla foam with stardust, a gold crescent moon rising beside it,
# Earl Grey turning from lilac to deep space (with stars) down the glass, lilac fog curling off it
LONDON_FOG = [
    "..yY............",
    ".Y..............",
    ".Y....OOo.......",
    "..yY.OOOOoOo....",
    "....OO*OOOOOo...",
    "...OOOOOOO*Ooq..",
    "....qqqqqqqq....",
    "....GTTTTTTg....",
    "....GTTTTTTg....",
    "....GUUUUUUg....",
    "....GUUUUUUg....",
    "....GVVsVVVg....",
    "....GNNNNbNg....",
    "....GNsNNNNg....",
    "....FFFFFFFF....",
    "................"]


def glass_body(rows, pal, ramp, shine):
    """The hand-drawn glass before its outline (the caramel_focus icon reuses it)."""
    c = C()
    draw_map(c, rows, dict(pal, G=GLASS, g=GLASS_DK, F=GLASS_DK), ramp)
    for y in shine:
        c.blend(5, y, (255, 255, 255, 85))
    return c


def hand_glass(name, rows, pal, ramp, shine, sparkles, wisps=()):
    """brew.8: four frames: the sparkles twinkle in turn (big, small, gone to a glint) and the fog drifts up a pixel."""
    frames = []
    for f in range(4):
        c = glass_body(rows, pal, ramp, shine)
        c.outline(minalpha=120)
        for i, (x, y, col, big) in enumerate(sparkles):
            step = (f + i) % 4
            if step == 3:
                c.p(x, y, col)                  # between twinkles: just a glint
            else:
                sparkle(c, x, y, col, big if step == 0 else False)
        for (x, y, a) in wisps:                 # see-through, never outlined
            yy = y - (1 if f >= 2 else 0)
            if 0 <= yy and c.get(x, yy)[3] == 0:
                c.p(x, yy, (228, 220, 250, a))
        frames.append(c.im)
    save_strip("item/" + name, frames, 6)


def twinkle(name, c, sparkles, extra=None, frametime=6):
    """brew.11: four frames of an item drawn without its sparkles: each sparkle twinkles in turn (big, small, gone to a
    glint), and extra(c, frame) may move anything else (bubbles rising, stars flickering)."""
    frames = []
    for f in range(4):
        fc = C(c.w, c.h)
        fc.im = c.im.copy()
        for i, (x, y, col, big) in enumerate(sparkles):
            step = (f + i) % 4
            if step == 3:
                fc.p(x, y, col)
            else:
                sparkle(fc, x, y, col, big if step == 0 else False)
        if extra:
            extra(fc, f)
        frames.append(fc.im)
    save_strip("item/" + name, frames, frametime)


def flicker(points, rows):
    """brew.11: little stars inside a drink dim one at a time to the colour around them."""
    def extra(c, f):
        for k, (x, y) in enumerate(points):
            if (f + k) % 3 == 0:
                under = c.get(x, y - 1) if rows[y - 1][x] not in "sb" else c.get(x + 1, y)
                c.p(x, y, mix(c.get(x, y), under, 0.7))
    return extra


CARAMEL_PAL = {"W": hexc("fdf8ee"), "v": hexc("e2d3bc"), "C": hexc("c97a26"), "K": hexc("f0b050"), "M": hexc("ead6b4"),
               "L": hexc("c8955f"), "A": hexc("d98b2e"), "E": hexc("3b2314")}
hand_glass("caramel_magic_latte", CARAMEL_LATTE, CARAMEL_PAL, "MLAE", (7, 8, 10, 11),
           [(14, 2, hexc("c9a0ff"), True), (2, 9, hexc("c9a0ff"), False), (13, 11, hexc("f0b860"), False)])
hand_glass("cosmic_london_fog", LONDON_FOG,
           {"O": hexc("f7f2ff"), "o": hexc("ddd2f0"), "q": hexc("b9abd9"), "*": hexc("ffe9a0"), "Y": hexc("ffe08a"),
            "y": hexc("d8a84a"), "T": hexc("cdbde8"), "U": hexc("a48fd0"), "V": hexc("6e56b0"), "N": hexc("3a2a78"),
            "s": hexc("fff6b0"), "b": hexc("cfe0ff")}, "TUVN", (8, 9, 11),
           [(14, 9, hexc("ffe9a8"), True), (2, 11, hexc("b9a6ff"), False)],
           wisps=((13, 2, 150), (14, 1, 130), (14, 0, 90), (12, 1, 80), (2, 7, 140), (1, 6, 110), (2, 5, 70)))


# ---------------------------------------------------------------- flasks (the Alchemist Cauldron's coffees)
# ---------------------------------------------------------------- brew.4 food, hand-placed
def paint(c, rows, pal, light=None):
    """One string per row, '.' empty; upper-case letters get light(x, y) as a shade factor."""
    for y, row in enumerate(rows):
        assert len(row) == c.w, (y, row)
        for x, ch in enumerate(row):
            if ch != ".":
                c.p(x, y, shade(pal[ch], light(x, y)) if light and ch.isupper() else pal[ch])


DIAG = lambda x, y: 1.16 - 0.022 * (x + y)


# ---- steak: a seared steak with a fat rim and a bone, rubbed with ground coffee, grill marks across it
STEAK = [
"................",
"................",
"......fffff.....",
"....mmMMMMMff...",
"...mMMMMMMMMMf..",
"..mMMMMMMMMMMMf.",
"..mMMMMMMMMMMMf.",
".mMMMMMMMMMMMMf.",
".mMMMMMMMMMMMMf.",
".mMMMMMMMMMMMf..",
"..mMMMMMMMMMf...",
"..bBMMMMMMMm....",
".bBBbmMMMmm.....",
".bBb..mmm.......",
"................",
"................"]
def steak():
    c = C()
    paint(c, STEAK, {"M": hexc("8a4026"), "f": hexc("ead7bd"), "m": hexc("5e2a18"), "B": hexc("f2e8d6"), "b": hexc("cdbfa6")}, DIAG)
    for y in range(16):
        for x in range(16):
            if STEAK[y][x] == "M" and (x - y) % 4 == 0 and 3 < x + y < 22:
                c.p(x, y, hexc("3a1a0e"))                       # grill marks
    r = random.Random(3)
    for _ in range(14):
        x, y = r.randint(2, 13), r.randint(3, 11)
        if STEAK[y][x] == "M" and (x - y) % 4 != 0:
            c.p(x, y, hexc("2a170c") if r.random() < 0.6 else hexc("b0683e"))
    c.outline()
    return c

# ---- brownie / coffee cake: an iso slab (top face lit, left side mid, right side dark)
SLAB = [
"................",
"................",
"................",
"................",
"................",
".....TTTTTTTTTT.",
"....TTTTTTTTTTR.",
"...TTTTTTTTTTRR.",
"..EEEEEEEEEERRR.",
"..LLLLLLLLLLRRR.",
"..LLLLLLLLLLRRR.",
"..LLLLLLLLLLRRR.",
"..LLLLLLLLLLRR..",
"..LLLLLLLLLLR...",
"................",
"................"]
def slab(top, left, right, deco, edge=0.42, lip=1.18):
    c = C()
    paint(c, SLAB, {"T": top, "L": left, "R": right, "E": shade(left, lip)}, lambda x, y: 1.1 - 0.02 * x)
    deco(c)
    c.outline(f=edge)
    return c

def brownie_deco(c):
    hi, crack = hexc("9a6440"), hexc("2a1408")
    for (x, y) in ((6, 5), (11, 5), (4, 7), (9, 6), (12, 7), (7, 7)):
        c.p(x, y, hi)                                           # the shiny crackled crust
    for (x, y) in ((8, 5), (5, 6), (10, 7), (13, 5)):
        c.p(x, y, crack)
    for (x, y) in ((4, 10), (7, 12), (9, 10), (3, 12), (11, 11), (6, 9), (13, 10)):
        c.p(x, y, hexc("1a0c04"))                               # chocolate chunks in the side
    c.p(8, 6, hexc("8a5a34")); c.p(9, 5, hexc("5a3420")); c.p(8, 7, hexc("4f2d17"))   # a coffee bean on top
    c.p(9, 4, hexc("2a170c")); c.p(8, 4, hexc("6b4128"))


def cake_deco(c):
    # brew.9: crumbs kept inside the top (heaped on the edge they outlined into spikes), two strokes of icing
    r = random.Random(4)
    for y in range(5, 8):
        for x in range(16):
            if SLAB[y][x] == "T" and r.random() < 0.45:
                c.p(x, y, hexc("e0b070") if r.random() < 0.6 else hexc("6e4020"))   # streusel crumbs
    for (x, y) in ((5, 7), (6, 6), (7, 5), (9, 7), (10, 6), (11, 5)):
        c.p(x, y, hexc("fbf3e4"))                               # icing
    for x in range(2, 15):
        if SLAB[10][x] in "LR":
            c.p(x, 10, hexc("8a4e2a") if SLAB[10][x] == "L" else hexc("6a3a20"))   # the cinnamon layer
    for x in (3, 6, 9):
        c.p(x, 11, hexc("9a5a32"))

# ---- pancakes: a stack of three, chocolate-coffee syrup running down, a dollop of cream, a plate
CAKES = [   # brew.10: three pancakes as lenses (lit golden edge over a shadowed underside), syrup running down two sides
"................",
"................",
"................",
".......Ww.......",
"......WWWw......",
".....WWcWWw.....",
"...TTsSSSSsTT...",
"..PPPsPPPPPsPPP.",
"...pppspppppsp..",
"..QQQQsQQQQQsQQ.",
"...qqqqqqqqqqq..",
"..PPPPPPPPPPPPP.",
"...ppppppppppp..",
".DDDDDDDDDDDDDD.",
"DDDDDDDDDDDDDDDD",
".dddddddddddddd."]
def pancakes():
    c = C()
    paint(c, CAKES, {"P": hexc("a06c3e"), "p": hexc("5a3620"), "Q": hexc("b07a48"), "q": hexc("643e24"), "T": hexc("c08e5c"),
                     "S": hexc("3b2314"), "s": hexc("4a2a16"), "W": hexc("fbf7ef"), "w": hexc("e2d6c2"), "c": hexc("6b4128"),
                     "D": hexc("eceae4"), "d": hexc("b8b4ac")}, lambda x, y: 1.1 - 0.018 * x)
    c.p(7, 6, hexc("7a4c2c"))      # shine on the syrup
    c.outline(f=0.55)
    return c

# ---- cascara: dried coffee-cherry husks, curled and wrinkled, red-brown with a paler, ochre inside
# brew.10: three bigger husks, each curled like a cupped shell so the ochre inside shows against the dark red skin
HUSKS = [["..ooo..", ".oIhIo.", "oIiiIIo", "oiiiIdo", "odIIddo", ".oddoo."],
         [".ooo...", "oIhIoo.", "oiiIIIo", "odiiIdo", ".oddddo", "..ooo.."],
         ["...ooo.", "..oIhIo", ".oIiiIo", "oIiiido", "oddIddo", ".oooo.."]]


def cascara():
    c = C()
    for (x, y), shape in zip(((1, 1), (8, 3), (3, 9)), HUSKS):
        one = C()
        pal = {"o": hexc("9a2e1c"), "d": hexc("641e12"), "I": hexc("c87a3c"), "i": hexc("9a5428"), "h": hexc("e8aa68")}
        for dy, row in enumerate(shape):
            for dx, ch in enumerate(row):
                if ch != ".":
                    one.p(x + dx, y + dy, pal[ch])
        one.outline()
        c.im.alpha_composite(one.im)
    return c


_steak = steak()   # brew.14: animated further down, once frames_of exists
slab(hexc("74452a"), hexc("4a2a18"), hexc("341c0e"), brownie_deco, edge=0.6, lip=1.55).save("item/espresso_brownie")   # brew.9: lifted for the dark hotbar; brew.10: a lit crust edge and a softer outline
slab(hexc("a06c3a"), hexc("e8bc84"), hexc("b88a58"), cake_deco).save("item/coffee_cake")
_cakes = pancakes()   # brew.14: animated further down
cascara().save("item/cascara")


# ---------------------------------------------------------------- brew.5 drinks, each in its own vessel
GL = {"G": GLASS, "g": GLASS_DK, "f": GLASS_DK, "r": (240, 250, 252, 190)}


def left_lit(x0, x1, hi=1.12, lo=0.8):
    return lambda x, y: hi - (hi - lo) * min(1, max(0, (x - x0) / max(1, x1 - x0)))


def hand(name, rows, pal, light=None, shine=(), shine_x=5, post=None, minalpha=120, save=True):
    c = C(len(rows[0]), len(rows))
    paint(c, rows, dict(GL, **pal), light)
    for y in shine:
        c.blend(shine_x, y, (255, 255, 255, 85))
    c.outline(minalpha=minalpha)
    if post:
        post(c)
    if save:
        c.save("item/" + name)
    return c


def wisps(pts, col=(255, 255, 255)):
    def draw(c):
        for (x, y, a) in pts:
            if c.get(x, y)[3] == 0:
                c.p(x, y, col + (a,))
    return draw


# Café Bombón: a short glass, condensed milk under espresso, a long spoon to stir them
_bombon = hand("cafe_bombon", [   # brew.11: a thicker crema, a soft swirl where the espresso meets the golden condensed milk
    "................",
    "................",
    "............s...",
    "...........s....",
    "..........s.....",
    "....rrrrrsrr....",
    "....GCcCsCcg....",
    "....GEEEsEEg....",
    "....GEEEEEEg....",
    "....GEEeEEeg....",
    "....GeMeeMeG....",
    "....GMMMMMMg....",
    "....GMmMMMMg....",
    "....GMMMMMMg....",
    "....ffffffff....",
    "................"],
    {"C": hexc("d09a5e"), "c": hexc("a8703c"), "E": hexc("3b2314"), "e": hexc("8a6a4a"), "M": hexc("f0d898"),
     "m": hexc("fff4d0"), "s": hexc("cfd4da")},
    left_lit(5, 10), shine=(8, 9, 12), save=False)


def frames_of(name, base, n, frametime, edit, times=None):
    """brew.13: n frames of an item drawn once: edit(c, f) changes a copy for each frame (times: each frame's length)."""
    out = []
    for f in range(n):
        fc = C(base.w, base.h)
        fc.im = base.im.copy()
        edit(fc, f)
        out.append(fc.im)
    save_strip("item/" + name, out, frametime, times)


def _stir(c, f):
    """brew.13: the spoon turns: where the espresso meets the condensed milk the swirl goes round, and a glint runs up
    the spoon's handle."""
    for y in (9, 10):
        row = [_bombon.get(x, y) for x in range(5, 11)]
        for i in range(6):
            c.p(5 + i, y, row[(i + f) % 6])
    gx, gy = ((8, 6), (9, 5), (10, 4), (11, 3))[f]
    c.p(gx, gy, (255, 255, 255, 255))


frames_of("cafe_bombon", _bombon, 4, 6, _stir)

# Vietnamese egg coffee: a cup of coffee under golden whipped egg, standing in a bowl of hot water to keep it warm
hand("egg_coffee", [
    "................",
    "................",
    "................",
    "................",
    "......YYYY......",
    ".....YYcYYYy....",
    "....YYYYYcYYy...",
    "....WWWWWWWW....",
    "....WWWWWWWWh...",
    "....WWWWWWWW.h..",
    ".BBwwWWWWWWwwBB.",
    ".BBBBBBBBBBBBBB.",
    "..bbbbbbbbbbbb..",
    "...BBBBBBBBBB...",
    ".....BBBBBB.....",
    "................"],
    {"Y": hexc("f6d880"), "y": hexc("d8b058"), "c": hexc("8a5a34"), "W": hexc("f4f0e8"), "h": hexc("d8d2c6"),
     "B": hexc("eef0f2"), "b": hexc("4a78b8"), "w": (170, 210, 232, 255)},
    left_lit(2, 13), post=wisps(((6, 1, 120), (7, 2, 160), (6, 3, 190), (10, 1, 120), (9, 2, 160), (10, 3, 190))))

# Cascara tea: a glass mug of ruby-amber tea, husks floating in it, steam
# brew.10: clear amber-red tea, lighter at the top and deeper below, two husks floating (the dark dots read as jam)
hand("cascara_tea", [
    "................",
    "................",
    "................",
    "................",
    "...rrrrrrrrr....",
    "...GTkITTkIg....",
    "...GAAkAAAAgHH..",
    "...GAAAAAAAg..H.",
    "...GAAAAAAAg..H.",
    "...GABAAAAAgHH..",
    "...GBBBBABBg....",
    "...GBBBBBBBg....",
    "...GDDDDDDDg....",
    "...fffffffff....",
    "................",
    "................"],
    {"T": hexc("f0a060"), "A": hexc("c8622c", 225), "B": hexc("a8441e", 235), "D": hexc("8a3216", 240),
     "k": hexc("8a2a18"), "I": hexc("e0a050"), "H": (196, 226, 234, 220)},
    left_lit(4, 10), shine=(6, 7, 9, 10), shine_x=4,
    post=wisps(((5, 1, 120), (6, 2, 160), (5, 3, 190), (8, 0, 100), (9, 1, 140), (8, 2, 170))))

# Dalgona: a cloud of whipped coffee heaped on iced milk, coffee bleeding down into the milk
_dalgona = hand("dalgona_coffee", [   # brew.11: the whip piped up into a curled peak, each ripple lit on top, shadowed under
    "................",
    ".......LD.......",
    ".....LDdLD......",
    "....LDdLDDDd....",
    "...LDdLDDdLDd...",
    "...DdDDdDDdDdd..",
    "....GDDdDDdg....",
    "....GMDMMDMg....",
    "....GMMMMMMg....",
    "....GMMMIiMg....",
    "....GMMMiiMg....",
    "....GMMMMMMg....",
    "....GMIiMMMg....",
    "....GMMMMMMg....",
    "....ffffffff....",
    "................"],
    {"D": hexc("d39a5e"), "d": hexc("a8703c"), "L": hexc("f0c890"), "M": hexc("f4f0e8"), "I": hexc("ffffff"),
     "i": hexc("d6eaf2")},
    left_lit(5, 10), shine=(10, 13), save=False)


def _dalgona_glint(c, f):
    """brew.13: the ice in the milk catches the light, one cube then the other, and the whip's tip glows a moment."""
    if f == 0:
        c.p(9, 9, (255, 255, 255, 255))
        c.p(10, 9, mix(c.get(10, 9), (255, 255, 255, 255), 0.6))
    if f == 2:
        c.p(6, 12, (255, 255, 255, 255))
    if f == 1:
        c.p(7, 1, mix(c.get(7, 1), (255, 246, 220, 255), 0.6))


frames_of("dalgona_coffee", _dalgona, 4, 9, _dalgona_glint)

# Cold Brew of Focus: a tall tumbler, big ice, beads of cold on the glass, a frosty spark
_c = hand("cold_brew_of_focus", [
    "................",
    "................",
    "....rrrrrrrr....",
    "....GSSSSSSg....",
    "....GCIICCCg....",
    "....GCIiCCCg....",
    "....GCCCCCCb....",
    "....GCCCCIIg....",
    "....GCCCCIig....",
    "....bCCCCCCg....",
    "....GCCIICCg....",
    "....GCCIiCCb....",
    "....GCCCCCCg....",
    "....GCCCCCCg....",
    "....ffffffff....",
    "................"],
    {"S": hexc("6b4a32"), "C": hexc("3a2618"), "I": (232, 248, 255, 240), "i": (176, 214, 232, 240), "b": (240, 252, 255, 255)},
    left_lit(5, 10), shine=(5, 6, 9, 12), save=False)
twinkle("cold_brew_of_focus", _c, [(13, 2, hexc("bfefff"), True)])   # brew.11: the frost glint twinkles

# Cosmic Latte (hers): the colour of the universe as foam, sinking through dawn pinks into deep space, a gold star afloat
COSMIC = [
    "................",
    "........y.......",
    ".......yYy......",
    "....rrrrYrrr....",
    "....GOOOOOOg....",
    "....GPPPPPPg....",
    "....GQQQQQQg....",
    "....GVVVVVVg....",
    "....GVVsVVVg....",
    "....GNNNNNbg....",
    "....GNsNNNNg....",
    "....GKKKbKKg....",
    "....GKKKKKsg....",
    "....GKbKKKKg....",
    "....ffffffff....",
    "................"]
_c = hand("cosmic_latte", COSMIC,
    {"O": hexc("fff4dc"), "P": hexc("f2d4c8"), "Q": hexc("c8a0c8"), "V": hexc("7a58b0"), "N": hexc("4a3290"),
     "K": hexc("261a5a"), "s": hexc("fff6b0"), "b": hexc("cfe0ff"), "Y": hexc("ffe08a"), "y": hexc("e0b040")},
    left_lit(5, 10), shine=(5, 6, 8, 10), save=False)
twinkle("cosmic_latte", _c, [(13, 5, hexc("ffe9a8"), True), (2, 10, hexc("b9a6ff"), False)],
        flicker([(x, y) for y, r in enumerate(COSMIC) for x, ch in enumerate(r) if ch in "sb"], COSMIC))   # brew.11: her stars twinkle

# Penguin Affogato: a penguin of ice cream in a glass coupe, espresso poured round it
_aff = hand("penguin_affogato", [   # brew.11: white eye patches, little flippers dipped in the espresso, crema flecks
    "................",
    "................",
    "......kKKk......",
    ".....KKKKKK.....",
    ".....KWKKWK.....",
    ".....KeWWeK.....",
    ".....KWooWK.....",
    "....kKWWWWKk....",
    "..rCkEWWWWEkCr..",
    "..GEEEEEEEEEEg..",
    "...GEECEECEEg...",
    "....GggggggG....",
    "......Gg........",
    "......Gg........",
    "....ffffffff....",
    "................"],
    {"K": hexc("2a2a36"), "k": hexc("1a1a24"), "W": hexc("fbf8f2"), "e": hexc("101018"), "o": hexc("f0a030"),
     "C": hexc("c8925a"), "E": hexc("3b2314")},
    left_lit(3, 12), post=lambda c: c.p(6, 3, (74, 74, 92, 255)), save=False)


def _blink(closed):
    """brew.13: the little penguin blinks (twice, now and then): its eyes close to a soft line on the white patch."""
    fc = C(_aff.w, _aff.h)
    fc.im = _aff.im.copy()
    if closed:
        for x in (6, 9):
            fc.p(x, 5, hexc("8a8a98"))
    return fc.im


save_strip("item/penguin_affogato", [_blink(False), _blink(True), _blink(False), _blink(True)], 0, times=(110, 3, 5, 3))


# ---------------------------------------------------------------- brew.6 cups and beans, hand-placed
SAUCER = {"S": hexc("efece6"), "s": hexc("b8b4ac")}


def demitasse(name, pal, extra_rows=None, post=None):
    rows = [
        "................",
        "................",
        "................",
        "................",
        "....wwwwwww.....",
        "...wCCCCCCCw....",
        "...WcEEEEEcWhh..",
        "...WWWWWWWWW..h.",
        "...WWWWWWWWW..h.",
        "...WWWWWWWWWhh..",
        "....WWWWWWW.....",
        ".....WWWWW......",
        ".SSSSSSSSSSSSSS.",
        "..ssssssssssss..",
        "................",
        "................"]
    if extra_rows:
        rows = [extra_rows.get(i, r) for i, r in enumerate(rows)]
    return hand(name, rows, dict(SAUCER, **pal), left_lit(3, 11), post=post)


CUP = {"W": hexc("f6f2ea"), "w": hexc("dcd6ca"), "h": hexc("d8d2c6")}
demitasse("moka_espresso", dict(CUP, C=hexc("c8925a"), c=hexc("a8703c"), E=hexc("3b2314")),
          post=wisps(((6, 1, 120), (7, 2, 170), (6, 3, 200), (9, 0, 100), (10, 1, 150), (9, 2, 190))))
# Turkish coffee: a fincan with a red band and gold rim, thick dark foam on top
demitasse("turkish_coffee", dict(CUP, C=hexc("7a5434"), c=hexc("5a3a22"), E=hexc("2a170c"), w=hexc("e0b84a"), R=hexc("b23a2e"), r=hexc("e0b84a")),
          extra_rows={8: "...RRRRRRRRR..h.", 9: "...WrWrWrWrWhh.."},
          post=wisps(((6, 1, 120), (7, 2, 170), (6, 3, 200))))

# Mocha: a tall mug under a swirl of whipped cream with chocolate drizzled over it
hand("mocha", [
    "................",
    ".......Ww.......",
    "......WcWw......",
    ".....WWWccw.....",
    "....WcWWWWWw....",
    "...WWccWWWccw...",
    "..mmmmmmmmmmm...",
    "..MMMMMMMMMMMhh.",
    "..MMMMMMMMMMM..h",
    "..MMMMMMMMMMM..h",
    "..MMMMMMMMMMMhh.",
    "...MMMMMMMMM....",
    ".SSSSSSSSSSSSSS.",
    "..ssssssssssss..",
    "................",
    "................"],
    dict(SAUCER, W=hexc("fdf8ee"), w=hexc("e2d6c2"), c=hexc("5a3520"), m=hexc("b88458"), M=hexc("8e5c3a"), h=hexc("74482c")),
    left_lit(2, 12, 1.22, 0.78), post=wisps(((13, 2, 110), (12, 3, 160), (13, 4, 190))))   # brew.9: a cocoa mug (the white one merged with the cream and its band read as a moustache)

# beans: plump, lit from the top left, the crease running down the middle
BEAN = [".LLB.",
        "LHBBD",
        "LBcBD",
        "LBcBD",
        "LcBBD",
        "BcBDD",
        ".BDD."]


def beans(name, base, edge=0.42, oil=None):
    c = C()
    for (x0, y0) in ((2, 1), (9, 2), (5, 8)):
        one = C()
        pal = {"L": shade(base, 1.2), "H": shade(base, 1.55), "B": base, "D": shade(base, 0.78), "c": shade(base, 0.45)}
        for dy, row in enumerate(BEAN):
            for dx, ch in enumerate(row):
                if ch != ".":
                    one.p(x0 + dx, y0 + dy, pal[ch])
        one.outline(f=edge)
        if oil:   # brew.10: an oily shine where the light catches a dark roast
            one.p(x0 + 1, y0 + 1, oil)
            one.p(x0 + 1, y0 + 2, oil[:3] + (150,))
        c.im.alpha_composite(one.im)
    c.save("item/" + name)


beans("green_coffee_beans", hexc("8fae6b"))
beans("light_roast_beans", hexc("b5814c"))
beans("medium_roast_beans", hexc("7c4a26"))
beans("dark_roast_beans", hexc("4f2d17"), edge=0.55, oil=hexc("c89a72"))   # brew.10: oily shine, softer edge for the hotbar
beans("burnt_coffee_beans", hexc("3e2e26"))   # brew.8: a shade lighter, so it still reads on the dark hotbar
_burnt0 = Image.open(os.path.join(TEX, "item", "burnt_coffee_beans.png")).convert("RGBA")
# brew.11: animated: the embers in the cracks breathe (each in its own time) and the smoke curls up and fades
EMBER = [hexc("e86a28"), hexc("c8501e"), hexc("9a3a18"), hexc("c8501e")]
SMOKE = [((13, 2, 110), (14, 1, 130), (13, 0, 90)), ((14, 2, 90), (13, 1, 130), (14, 0, 100)),
         ((13, 1, 120), (14, 0, 110), (4, 1, 70)), ((14, 1, 100), (13, 0, 80), (4, 0, 90))]
_frames = []
for f in range(4):
    _burnt = _burnt0.copy()
    for k, (x, y) in enumerate(((4, 3), (11, 4), (7, 11))):
        _burnt.putpixel((x, y), EMBER[(f + k) % 4])           # embers still glowing in the cracks
    for (x, y, a) in SMOKE[f]:
        if _burnt0.getpixel((x, y))[3] == 0:
            _burnt.putpixel((x, y), (150, 150, 150, a))      # a curl of smoke
    _frames.append(_burnt)
save_strip("item/burnt_coffee_beans", _frames, 7)


# ---------------------------------------------------------------- brew.7 flasks, grounds, grimoire
FLASK = [
    "................",
    "......kKKk......",
    "......kKKk......",
    ".......Gg.......",
    ".......Gg.......",
    "......rGgr......",
    ".....GeeeEg.....",
    "....GSSSSSSg....",
    "...GLLLLLLLLg...",
    "...GLLLLLLLLg...",
    "...GLLLLLLLLg...",
    "...GLLLLLLLLg...",
    "....GLLLLLLg....",
    ".....gLLLLg.....",
    "......gggg......",
    "................"]
VIAL = [
    "................",
    "................",
    "................",
    ".......kK.......",
    ".......kK.......",
    ".......Gg.......",
    "......rGgr......",
    "......GeEg......",
    ".....GSSSSg.....",
    "....GLLLLLLg....",
    "....GLLLLLLg....",
    "....GLLLLLLg....",
    ".....GLLLLg.....",
    "......gggg......",
    "................",
    "................"]


def potion(name, rows, liquid, glow, bubbles, sparkles, surface=None):
    """brew.11: animated: the bubbles rise through the liquid (and start again at the bottom), the sparkle twinkles."""
    def post(c):
        hy = next(y for y, r in enumerate(rows) if "L" in r)
        c.blend(5, hy, (255, 255, 255, 200)); c.blend(5, hy + 1, (255, 255, 255, 120))   # the shine on the glass
    base = hand(name, rows, {"k": hexc("8a5e38"), "K": hexc("b88a5a"), "e": (222, 240, 246, 120), "E": (255, 255, 255, 170),
                             "S": surface or shade(liquid, 1.45), "L": liquid}, lambda x, y: 1.25 - 0.045 * (x + 0.6 * y - 6),
                post=post, minalpha=110, save=False)

    def rise(c, f):
        for (x, y) in bubbles:
            ys = [yy for yy in range(len(rows)) if rows[yy][x] == "L"]
            ny = ys[(ys.index(y) - f) % len(ys)] if y in ys else y
            c.p(x, ny, glow)
            if ny + 1 in ys and f % 2:
                c.p(x, ny + 1, mix(c.get(x, ny + 1), glow, 0.35))   # a faint trail under a moving bubble
    twinkle(name, base, sparkles, rise, 5)


potion("arcane_espresso", FLASK, hexc("4a2a6e"), hexc("d4b8ff"), ((6, 10), (9, 9), (8, 12), (10, 11)),
       [(13, 3, hexc("c9a8ff"), True)])
potion("mana_mocha", FLASK, hexc("3448a8"), hexc("b9d4ff"), ((7, 11), (9, 9), (10, 12)),
       [(2, 4, hexc("9fc0ff"), True)])
potion("ristretto_elixir", VIAL, hexc("2e1609"), hexc("f0a040"), ((5, 10), (6, 11), (7, 11), (8, 10), (9, 9)),
       [(12, 5, hexc("ffb850"), True)], surface=hexc("b0602a"))   # brew.8: an amber surface and a swirl of embers


def grounds():
    """Spent grounds: a damp, grainy mound (two-tone dither, lit top left, wet and dark at the foot),
    a pressed dent on top and crumbs that rolled away.  brew.9: more grain and light so it is not a flat dome."""
    c = C()
    r = random.Random(7)
    for y in range(4, 15):
        for x in range(16):
            dx, dy = (x + 0.5 - 8) / 7.0, (14.5 - y) / 9.5
            if dx * dx + dy * dy > 1 or dy < 0:
                continue
            f = 1.0 + 0.55 * dy - 0.35 * dx - (0.22 if y >= 13 else 0)
            g = r.random()                                     # brew.11: loose random grain (the checker read as knitting)
            f *= 1.28 if g < 0.3 else (0.74 if g > 0.7 else 1.0)
            c.p(x, y, shade(hexc("5a3a26"), f))   # brew.9: a shade lighter for the dark hotbar
    for (x, y) in ((7, 7), (8, 7), (9, 8)):
        c.p(x, y, hexc("2a1a10"))                     # pressed dent
    for (x, y) in ((7, 8), (8, 8)):
        c.p(x, y, hexc("8a6444"))                     # its lit lower lip
    for (x, y) in ((5, 6), (10, 6), (4, 9), (6, 5), (11, 9)):
        c.p(x, y, hexc("9a7450"))                     # dry crumbs catching the light
    c.outline()
    for (x, y) in ((1, 14), (14, 13), (15, 14), (2, 13)):
        c.p(x, y, hexc("3a2416"))                     # crumbs that rolled away
    c.save("item/spent_coffee_grounds")


grounds()


def _grim(c, f):
    """brew.14: the steam over the gold cup on the cover drifts side to side, and a glint runs along the gold bar."""
    if f % 2:
        for a, b in (((6, 4), (7, 4)), ((8, 4), (9, 4)), ((7, 5), (6, 5)), ((9, 5), (8, 5))):
            pa, pb = c.get(*a), c.get(*b)
            c.p(*a, pb)
            c.p(*b, pa)
    gx = 3 + f * 2
    if 4 <= gx <= 10:
        c.p(gx, 11, hexc("fff6c0"))
        if gx + 1 <= 10:
            c.p(gx + 1, 11, hexc("f6dc78"))


def _sizzle(c, f):
    """brew.14: the steak sizzles: a lit glint crosses the meat between the grill marks, and fat on the rim shines."""
    if f < 6:
        for (x, y) in ((3 + f * 2, 4 + f), (4 + f * 2, 4 + f)):
            if STEAK[y][x] == "M" and (x - y) % 4 != 0:
                c.p(x, y, mix(c.get(x, y), hexc("d0905e"), 0.7))
    fx = 6 + (f % 5)
    c.p(fx, 2, hexc("fff4e2"))


def _syrup(c, f):
    """brew.14: a drop of mocha syrup runs down each side of the stack, and the cream on top catches the light."""
    for x in (6, 12):
        y = 6 + f % 5
        if y <= 9 and CAKES[y][x] == "s":
            c.p(x, y, hexc("9a6236"))
            if y + 1 <= 9 and CAKES[y + 1][x] == "s":
                c.p(x, y + 1, hexc("6a3c20"))
    if f in (0, 1):
        c.p(8, 4, hexc("ffffff"))


def grimoire():
    """The Barista's Grimoire: leather with a darker spine, gold corners and a gold cup with steam on the cover,
    the page edges showing, a red ribbon to keep the place.  brew.11: a tooled bevel round the cover, lit top left."""
    return hand("baristas_grimoire", [
        "................",
        "..YDDDDDDDDDY...",
        "..DbbbbbbbbbDPp.",
        "..DbBBBBBBBcDPp.",
        "..DbBBsBsBBcDPp.",
        "..DbBBBsBsBcDPp.",
        "..DbGGGGGBBcDPp.",
        "..DbGHHHGggcDPp.",
        "..DbGGGGGBgcDPp.",
        "..DbGGGGGggcDPp.",
        "..DbBGGGBBBcDPp.",
        "..DbYYYYYYYcDPp.",
        "..DbccccccccDPp.",
        "..YDDDDDDDDDYpp.",
        "......RR........",
        "......Rr........"],
        {"B": hexc("6a3c22"), "D": hexc("3e2214"), "b": hexc("8e5634"), "c": hexc("4a2a16"), "Y": hexc("e8c547"), "G": hexc("e8c547"), "g": hexc("b08a20"),
         "H": hexc("fff0a0"), "s": (255, 255, 255, 170), "P": hexc("f0e4c8"), "p": hexc("cdbd9a"),
         "R": hexc("c0392b"), "r": hexc("8a2418")}, lambda x, y: 1.1 - 0.025 * x, save=False)


frames_of("baristas_grimoire", grimoire(), 6, 6, _grim)
frames_of("coffee_rubbed_steak", _steak, 8, 3, _sizzle)
frames_of("mocha_pancakes", _cakes, 5, 5, _syrup)


# ---------------------------------------------------------------- brew.7 bowls, hand-placed
BOWL = [
    ".OOOOOOOOOOOOOO.",
    ".WWWWWWWWWWWWWW.",
    "..WWWWWWWWWWWW..",
    "...WWWWWWWWWW...",
    "....WWWWWWWW....",
    ".....ffffff....."]
BOWL_PAL = {"O": hexc("b88a5a"), "W": hexc("8a5a32"), "f": hexc("5e3a1e")}


def bowl(name, food, pal, light=None, post=None):
    rows = food[:8] + BOWL + ["." * 16, "." * 16]
    # food may spill over the rim: where the food row 8 has a letter, keep it
    rim = list(BOWL[0])
    for x, ch in enumerate(food[8]):
        if ch != ".":
            rim[x] = ch
    rows[8] = "".join(rim)
    hand(name, rows, dict(BOWL_PAL, **pal), light or (lambda x, y: 1.15 - 0.03 * x if y >= 9 else 1.08 - 0.02 * x), post=post)


# brew.9: the slice sits up out of the bowl so its layers read (cocoa, mascarpone, soaked ladyfingers), a bean on top
# brew.10: a narrower, taller slice with a lit cocoa top, white mascarpone and warm sponge, its right side in shade,
# the bowl's rim showing either side (the old slice filled the bowl and read as a striped bowl)
bowl("tiramisu_slice", [
    "................",
    "....tttttttT....",
    "....TTTTTTTT....",
    "....MMMMMMMQ....",
    "....LlLLlLLq....",
    "....LLLlLLLq....",
    "....MMMMMMMQ....",
    "....LLlLLLlq....",
    ".OOOMMMMMMMQOOO."],
    {"t": hexc("8e6444"), "T": hexc("5a3a22"), "M": hexc("fbf4e4"), "Q": hexc("d6c8ae"), "L": hexc("b47c44"),
     "l": hexc("8a5428"), "q": hexc("7a4a26")},
    light=lambda x, y: 1.0 if y < 9 else 1.15 - 0.03 * x,
    post=lambda c: [c.p(x, y, hexc("4a2a16")) for (x, y) in ((5, 1), (8, 1), (10, 1), (7, 2))]
    + [c.p(7, 0, hexc("3a2010")), c.p(8, 0, hexc("5a3420"))])

bowl("coffee_glazed_ham", [
    "................",
    "................",
    "...........BB...",
    "..........Bbb...",
    "....GGGGGGb.....",
    "...GgGGGGGGG....",
    "..GGGGGgGGGGG...",
    "..PPPPPPPPPPP...",
    "..rRrPPPPPPrRrR."],
    {"G": hexc("5a2e18"), "g": hexc("a8643c"), "P": hexc("c87a64"), "B": hexc("f2ece0"), "b": hexc("cfc6b4"),
     "R": hexc("f4f0e4"), "r": hexc("d8d2c2")},
    post=lambda c: [c.p(x, y, hexc("e8a888")) for (x, y) in ((4, 7), (8, 7))])


# ---------------------------------------------------------------- brew.7 tiramisu feast, café de olla
hand("tiramisu", [
    "................",
    "................",
    "................",
    "................",
    ".....TTTTTTTTTT.",
    "....TTTTTTTTTTR.",
    "...TTTTTTTTTTRR.",
    "...CCCCCCCCCCRR.",
    "...MMMMMMMMMMRR.",
    "...LLLLLLLLLLRR.",
    "...MMMMMMMMMMRR.",
    "...LLLLLLLLLLR..",
    "YYYYYYYYYYYYYYYY",
    "yyyyyyyyyyyyyyyy",
    ".ssssssssssssss.",
    "................"],
    {"T": hexc("6b4a2e"), "C": hexc("5a3a22"), "M": hexc("f4ead6"), "L": hexc("9a6a3c"), "R": hexc("cfc2a8"),
     "Y": hexc("c8c8c8"), "y": hexc("9a9a9a"), "s": hexc("6a6a6a")},
    lambda x, y: 1.1 - 0.018 * x,
    post=lambda c: [c.p(x, y, hexc("4a2a16")) for (x, y) in ((6, 4), (9, 5), (12, 4), (5, 6), (8, 6), (11, 6), (7, 5))]
    + [c.p(x, 9, hexc("7a5030")) for x in (5, 8, 11)] + [c.p(x, 11, hexc("7a5030")) for x in (6, 9)])

# Café de olla: a round clay jarrito with a cream-painted band, a cinnamon stick standing in the coffee, steam
hand("cafe_de_olla", [
    "................",
    "...........kK...",
    "..........kK....",
    "....ooooookKo...",
    "....oEEEEkKEo...",
    "...TTTTTTTTTTT..",
    "..TTTTTTTTTTTThh",
    "..TTTPTTTPTTTT.h",
    "..PPPPPPPPPPPP.h",
    "..TTTTTTTTTTTThh",
    "..TTTTTTTTTTTT..",
    "...TTTTTTTTTT...",
    "....TTTTTTTT....",
    "................",
    "................",
    "................"],
    {"o": hexc("d08a58"), "E": hexc("4a2a16"), "T": hexc("b8683a"), "P": hexc("f0d8a8"), "p": hexc("d8a060"),
     "h": hexc("9a5430"), "k": hexc("8a4a24"), "K": hexc("b06a34")},
    lambda x, y: 1.14 - 0.03 * x,
    post=wisps(((5, 1, 120), (6, 2, 160), (5, 3, 190), (8, 0, 100), (8, 1, 150), (7, 2, 180))))


# ---------------------------------------------------------------- brew.7 cup of grounds, espresso ink
# Cup of Grounds: the fincan turned over on its saucer to read the grounds, which run down its side; a glint of fortune
_c = hand("cup_of_grounds", [
    "................",
    "................",
    "................",
    "................",
    "......wwww......",
    ".....WWWWWW.....",
    ".....WWWWgW.....",
    "....WWWWWWgWhh..",
    "....WWgWWWgW..h.",
    "....WWgWWWWW..h.",
    "...WWWgWWWWgWh..",
    "...yyyyyyyyyyy..",
    ".SSgSSSSSSSSgSS.",
    "..ssggssssssss..",
    "................",
    "................"],
    {"W": hexc("f6f2ea"), "w": hexc("dcd6ca"), "y": hexc("e0b84a"), "h": hexc("d8d2c6"),
     "g": hexc("4a2c18"), "S": hexc("efece6"), "s": hexc("b8b4ac")},
    left_lit(3, 13), save=False)
twinkle("cup_of_grounds", _c, [(13, 3, hexc("e8c547"), True)])   # brew.11: the glint of fortune twinkles
# brew.9: upturned on its saucer, foot ring up, grounds running down into a stain (the red band and dots read as a
# snowman in a scarf)

# Espresso Ink: a squat glass bottle of coffee-black ink with a parchment label, a cork and a quill in it
_ink = hand("espresso_ink", [   # brew.11: a real feather quill: a vane either side of a darker shaft, the barb tips shaded
    "............FFf.",
    "..........FFqfw.",
    ".........FFqfw..",
    "........FFqfw...",
    "........Fqf.....",
    "......kKq.......",
    "......kKq.......",
    ".....rGgGr......",
    "....GIIIIIg.....",
    "...GIIIIIIIg....",
    "...GIPPPPPIg....",
    "...GIPlllPIg....",
    "...GIPPPPPIg....",
    "...GIIIIIIIg....",
    "....ggggggg.....",
    "................"],
    {"I": hexc("24140a"), "P": hexc("e8d7b0"), "l": hexc("6b4a2e"), "k": hexc("8a5e38"), "K": hexc("b88a5a"),
     "q": hexc("a89a80"), "f": hexc("e0d8c8"), "F": hexc("fbf7ef"), "w": hexc("c8bca4")},
    left_lit(4, 11), post=lambda c: (c.blend(5, 9, (255, 255, 255, 140)), c.blend(5, 13, (255, 255, 255, 90))), save=False)


def _ink_glint(c, f):
    """brew.13: a thread of gold runs over the ink now and then: it is magic ink, after all."""
    if f < 5:
        x = 5 + f
        c.p(x, 9, mix(c.get(x, 9), (240, 200, 90, 255), 0.55))
        if x + 1 <= 10:
            c.p(x + 1, 9, mix(c.get(x + 1, 9), (240, 200, 90, 255), 0.25))


frames_of("espresso_ink", _ink, 8, 4, _ink_glint)


# ---------------------------------------------------------------- brew.8: the five new coffees
# Pumpkin Spice Latte: an orange mug under whipped cream dusted with cinnamon
hand("pumpkin_spice_latte", [
    "................",
    ".......Ww.......",
    "......WcWw......",
    ".....WWWWcw.....",
    "....WcWWWWWw....",
    "...WWWWcWWcWw...",
    "..mmmmmmmmmmm...",
    "..MMMgMMMgMMMhh.",
    "..MMMgMMMgMMM..h",
    "..MMMgMMMgMMM..h",
    "..MMMgMMMgMMMhh.",
    "...MMgMMMgMM....",
    ".SSSSSSSSSSSSSS.",
    "..ssssssssssss..",
    "................",
    "................"],
    dict(SAUCER, W=hexc("fdf8ee"), w=hexc("e2d6c2"), c=hexc("b0602a"), m=hexc("f6b070"), M=hexc("e88a3c"),
         g=hexc("c0682c"), h=hexc("c06a2a")),
    left_lit(2, 12), post=wisps(((13, 2, 110), (12, 3, 160), (13, 4, 190))))   # brew.9: pumpkin ribs down the mug instead of a band that read as a moustache

# Greek Frappé: a tall glass, a thick cold foam over the coffee, ice, a striped straw
_frappe_c = hand("greek_frappe", [
    "...........zz...",
    "..........zw....",
    ".........zw.....",
    "....rrrrrwrr....",
    "....GFFFwFFg....",
    "....GFFFFFFg....",
    "....GaFFFaFg....",
    "....GaaaaaaG....",
    "....GCCCCCCg....",
    "....GCIICCCg....",
    "....GCIiCCCg....",
    "....GCCCCIIg....",
    "....GCCCCIig....",
    "....GCCCCCCg....",
    "....ffffffff....",
    "................"],
    {"F": hexc("e8cfa0"), "a": hexc("b8885a"), "C": hexc("4a2e1c"), "I": (232, 248, 255, 240), "i": (176, 214, 232, 240),
     "w": hexc("fbf7ef"), "z": hexc("d8403a")}, left_lit(5, 10), shine=(8, 12), save=False)


def _frappe(f):
    """brew.13: the ice cubes catch the light in turn and a fleck of foam drifts across the top."""
    fc = C(_frappe_c.w, _frappe_c.h)
    fc.im = _frappe_c.im.copy()
    if f == 0:
        fc.p(6, 9, (255, 255, 255, 255))
    if f == 2:
        fc.p(9, 11, (255, 255, 255, 255))
    fc.p((5, 6, 9, 10)[f], 5, hexc("fbf0d8"))
    return fc.im


save_strip("item/greek_frappe", [_frappe(f) for f in range(4)], 8)

# Café Cubano: a demitasse brimming over with golden espumita (espresso whipped with sugar)
# brew.10: the espumita heaped above the rim as a tan dome with a dark crema ring (the flat pale top read as milk)
demitasse("cafe_cubano", dict(CUP, U=hexc("f4d29a"), V=hexc("fbe8c4"), u=hexc("d8a462"), k=hexc("8a5428")),
          extra_rows={3: ".....VVUUu......", 4: "....wVUUUUuw....", 5: "...wkUUuUUukw...", 6: "...WkkkkkkkWhh.."},
          post=wisps(((10, 0, 110), (11, 1, 160), (10, 2, 190))))
# Espresso Romano: an espresso with a twist of lemon peel over the rim and a lemon wedge on the saucer
# brew.10: a real curl of peel and a wedge (the one-pixel curl was lost at item size)
demitasse("espresso_romano", dict(CUP, C=hexc("c8925a"), c=hexc("a8703c"), E=hexc("3b2314"), L=hexc("f8dc3c"),
                                  l=hexc("d0a818"), Y=hexc("fff4b0")),
          extra_rows={3: "...L............", 4: "...Llwwwwww.....",
                      9: "LL.WWWWWWWWWhh..", 10: "lYL.WWWWWWW.....", 11: ".lYL.WWWWW......"},
          post=wisps(((7, 1, 120), (8, 2, 170), (7, 3, 200), (10, 0, 100), (11, 1, 150), (10, 2, 190))))   # brew.11: it steams

# Yuanyang: a glass mug of coffee and milk tea, the two meeting in the middle (the mandarin-duck pair)
# brew.10: milk tea above, coffee below, a soft wave where they meet (the diagonal swirl read as a pattern on the glass)
hand("yuanyang", [
    "................",
    "................",
    "................",
    "...rrrrrrrr.....",
    "...GtttttTg.....",
    "...GTTTTTTgHH...",
    "...GTTTTTTg..H..",
    "...GTKTTTKg..H..",
    "...GKKTTKKg..H..",
    "...GKKKKKKgHH...",
    "...GKKKKKKg.....",
    "...GKKKKKKg.....",
    "...GkkkkkkG.....",
    "...ffffffff.....",
    "................",
    "................"],
    {"t": hexc("e4c09a"), "T": hexc("c8955e"), "K": hexc("5a3620"), "k": hexc("42261a"), "H": (196, 226, 234, 220)},
    left_lit(4, 9), shine=(5, 6, 10), shine_x=4,
    post=wisps(((5, 0, 120), (6, 1, 160), (5, 2, 190), (8, 0, 120), (9, 1, 160), (8, 2, 190))))


# ---------------------------------------------------------------- teas for her (his "more tea recipes for my wife")
# Starlit Chai: masala chai in a ribbed cutting-chai glass, cinnamon dusted on the foam, a gold star beside it, steam
# (a clay kulhad read as a flower pot)
hand("starlit_chai", [
    "................",
    "................",
    "................",
    "................",
    "...rrrrrrrrrr...",
    "...GOOOaOOOOg...",
    "...GOOaAaOcOg...",
    "....GCDaCDCg....",
    "....GCDCCDCg....",
    "....GCDCCDCg....",
    "....GCDCCDCg....",
    ".....GDCCDg.....",
    ".....ffffff.....",
    "................",
    "................",
    "................"],
    {"O": hexc("f0d8b0"), "c": hexc("9a5a34"), "C": hexc("c4864a"), "D": hexc("dca870"), "a": hexc("6a2e1a"), "A": hexc("b0603a")},
    left_lit(4, 11), shine=(8, 9), shine_x=5,   # brew.10: a star anise afloat on the foam (her "starlit")
    post=lambda c: (wisps(((6, 1, 120), (7, 2, 170), (6, 3, 200), (9, 0, 100), (10, 1, 150), (9, 2, 190)))(c),
                    sparkle(c, 13, 2, hexc("ffd870"), False)))
# Aurora Matcha Latte: a cream cup of whisked matcha with a white leaf of milk on top, a green-teal glint, steam
hand("aurora_matcha_latte", [
    "................",
    "................",
    "................",
    "................",
    "...wwwwwwwwww...",
    "..wmMMLMLMMMmw..",
    "..wMMMLLLMMMMwhh",
    "..WwmMMLMMMmwW.h",
    "..WWwwwwwwwwWWhh",
    "..ggggttttvvvv..",
    "...WWWWWWWWWW...",
    "....WWWWWWWW....",
    ".SSSSSSSSSSSSSS.",
    "..ssssssssssss..",
    "................",
    "................"],
    dict(SAUCER, W=hexc("f4efe2"), w=hexc("d8cfbc"), h=hexc("d2c8b4"), M=hexc("7cc24a"), m=hexc("5e9a36"), L=hexc("f4f6e4"),
         g=hexc("6ad88a"), t=hexc("4cc8c8"), v=hexc("a684e8")),   # brew.10: an aurora band, green to teal to violet
    left_lit(2, 13, 1.16, 0.8),
    post=lambda c: (wisps(((6, 1, 120), (7, 2, 170), (6, 3, 200), (10, 0, 100), (11, 1, 150), (10, 2, 190)))(c),
                    sparkle(c, 14, 3, hexc("7ff0c8"), False)))
# Nebula Rose Tea: a glass teacup of pink tea deepening to violet like a nebula, a rose petal and a star afloat, on a saucer
NEBULA_ROSE = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "...rrrrrrrrrr...",
    "...GPPkkPPPPg...",
    "...GPkppPPxPgHH.",
    "...GQQQQQQQQg..H",
    "...GQQQxQQQQg..H",
    "....GVVVVVVg.HH.",
    ".....gVVVVg.....",
    ".SSSSSSSSSSSSSS.",
    "..ssssssssssss..",
    "................",
    "................"]
hand_glass("nebula_rose_tea", NEBULA_ROSE,
           dict(SAUCER, r=(240, 250, 252, 190), H=(196, 226, 234, 220), P=hexc("f6bcd6"), p=hexc("e0406a"), k=hexc("ff9ab8"),
                Q=hexc("d47ab4"), V=hexc("8a4a9e"), x=hexc("fff6b0")), "PQV", (7, 9),
           [(13, 3, hexc("ffb8dc"), True), (1, 8, hexc("b9a6ff"), False)],
           wisps=((6, 3, 140), (7, 2, 110), (6, 1, 80), (10, 3, 130), (11, 2, 100)))
# Twilight Butterfly Pea Tea: iced, deep blue at the bottom turning violet where the lemon went in, ice, a starfruit slice
TWILIGHT = [
    "................",
    "...........Y....",
    "..........yYy...",
    "....rrrrrryry...",
    "....GVVIVVVg....",
    "....GVIiVVVg....",
    "....GUUUUUUg....",
    "....GUUUUIIg....",
    "....GBBBBIig....",
    "....GBBBBBBg....",
    "....GBsBBBBg....",
    "....GNNNNNNg....",
    "....GNNNNsNg....",
    "....GNNNNNNg....",
    "....FFFFFFFF....",
    "................"]
hand_glass("twilight_butterfly_pea_tea", TWILIGHT,
           {"r": (240, 250, 252, 190), "V": hexc("a070dc"), "U": hexc("6e64d4"), "B": hexc("3a6ed0"), "N": hexc("1f3a94"),
            "I": (232, 248, 255, 240), "i": (176, 214, 232, 240), "s": hexc("fff6b0"), "Y": hexc("ffe060"), "y": hexc("d8a830")},
           "VUBN", (5, 6, 9, 10),
           [(2, 4, hexc("c9a0ff"), True), (13, 11, hexc("9fd0ff"), False)])
animate_steam("starlit_chai", glints=((13, 2),))
animate_steam("aurora_matcha_latte", glints=((14, 3),))

# brew.8: the hot drinks steam
# brew.11: and the Romano, the mocha and the pumpkin spice latte
for _n in ("moka_espresso", "turkish_coffee", "egg_coffee", "cascara_tea", "cafe_de_olla", "cafe_cubano", "yuanyang",
           "espresso_romano", "mocha", "pumpkin_spice_latte"):
    animate_steam(_n)


def _husks_drift():
    """brew.14: the two cascara husks floating on the tea drift slowly, the left one out and back to the right, the
    right one to the left a frame later, so the cup's surface looks like it moves."""
    path = os.path.join(TEX, "item", "cascara_tea.png")
    im = Image.open(path).convert("RGBA")
    for f in range(im.height // 16):
        o = f * 16
        g = lambda x, y: im.getpixel((x, y + o))
        put = lambda x, y, col: im.putpixel((x, y + o), col)
        if f in (1, 2):
            t, k, i, a, k2 = g(4, 5), g(5, 5), g(6, 5), g(5, 6), g(6, 6)
            put(5, 5, t); put(6, 5, k); put(7, 5, i); put(6, 6, a); put(7, 6, k2)
        if f in (2, 3):
            k, i, t = g(9, 5), g(10, 5), g(8, 5)
            put(8, 5, k); put(9, 5, i); put(10, 5, t)
    im.save(path)


_husks_drift()


def sheen(name, y0, y1, n=7, strength=0.4, rest=90, step=2, pick=None):
    """brew.14: light slides across a glossy surface now and then: a diagonal band two pixels wide sweeps over the
    rows y0..y1 (inside pixels only, never the outline), then the item rests as drawn for a few seconds."""
    path = os.path.join(TEX, "item", name + ".png")
    base = Image.open(path).convert("RGBA")
    w, h = base.size
    inside = lambda x, y: all(0 <= x + dx < w and 0 <= y + dy < h and base.getpixel((x + dx, y + dy))[3] > 0
                              for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)))
    pts = [(x, y) for y in range(y0, y1 + 1) for x in range(w) if inside(x, y) and (pick is None or pick(base.getpixel((x, y))))]
    if not pts:
        raise SystemExit("sheen: nothing to shine on " + name)
    lo = min(x + y for x, y in pts)
    frames = [base]
    for f in range(1, n):
        im = base.copy()
        d = lo + (f - 1) * step
        for (x, y) in pts:
            if d <= x + y <= d + 1:
                im.putpixel((x, y), mix(im.getpixel((x, y)), (255, 248, 230, 255), strength))
        frames.append(im)
    save_strip("item/" + name, frames, 2, times=[rest] + [2] * (n - 1))


sheen("espresso_brownie", 5, 7)                                    # the fudgy top catches the light
sheen("coffee_glazed_ham", 4, 6, n=6, strength=0.35)               # the coffee glaze
sheen("dark_roast_beans", 0, 15, n=9, strength=0.22, rest=110)      # the oil on a dark roast


# ---------------------------------------------------------------- block textures
def solid(base, noise=0.08, seed=1):
    r = random.Random(seed)
    c = C()
    for y in range(16):
        for x in range(16):
            c.p(x, y, shade(base, 1 + (r.random() - 0.5) * 2 * noise))
    return c


# moka pot: brushed, eight-sided aluminium (a facet every six pixels, so every face shows two)
s = C()
r = random.Random(11)
FACET = [1.18, 1.08, 1.0, 0.93, 0.84, 0.76]
for y in range(16):
    for x in range(16):
        s.p(x, y, shade(hexc("a9aeb4"), FACET[(x + 1) % 6] * (1 + (r.random() - 0.5) * 0.05)))
for x in range(16):
    s.p(x, 10, shade(hexc("a9aeb4"), 0.7))      # where the two halves screw together (y 6 in the model)
    s.p(x, 7, shade(s.get(x, 7), 1.12))          # brew.6: the lit top edge of the upper chamber (y 9)
    s.p(x, 12, shade(s.get(x, 12), 1.12))        # ... and of the boiler (y 4)
    s.p(x, 15, shade(s.get(x, 15), 0.72))        # the base, darkened by the flame
s.save("block/moka_pot")
s = C()
for y in range(16):
    for x in range(16):
        s.p(x, y, shade(hexc("26262b"), 1.35 if (x + y) % 7 == 0 else 1.0))
s.save("block/moka_pot_handle")

# cezve: hammered copper with a shine down the middle and a brass rim (rows 10-15 are the body's sides)
s = C()
r = random.Random(2)
for y in range(16):
    for x in range(16):
        band = 1.25 if x in (6, 7) else (1.1 if x in (5, 8) else (0.82 if x >= 10 else 1.0))
        s.p(x, y, shade(hexc("c06a3a"), band * (1 + (r.random() - 0.5) * 0.12)))
for (x, y) in ((2, 12), (9, 13), (13, 11), (4, 14), (11, 13), (7, 12)):   # soft hammer dents (lit top, shaded bottom)
    s.p(x, y, shade(s.get(x, y), 1.12)); s.p(x, y + 1, shade(s.get(x, y + 1), 0.92))
for x in range(16):
    s.p(x, 10, hexc("e0b050")); s.p(x, 15, hexc("7a3a1c"))
s.save("block/cezve")
s = C()
for y in range(16):
    for x in range(16):
        g = (y + int(round(1.2 * math.sin(x * 0.55 + y * 1.3)))) % 3      # brew.7: wavy grain along the handle
        s.p(x, y, shade(hexc("6a4428"), 1.12 if g == 0 else (0.86 if g == 2 else 1.0)))
s.p(4, 6, hexc("4a2c18")); s.p(5, 6, hexc("3a2210")); s.p(11, 12, hexc("4a2c18"))   # knots
s.save("block/cezve_handle")

# inside the cezve: dark tinned copper when empty, foaming coffee when the cups are ready
# brew.4: tinned copper, darker towards the middle, a worn bright ring where the coffee line sits
s = C()
r = random.Random(4)
for y in range(16):
    for x in range(16):
        d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
        col = mix(hexc("6a4a38"), hexc("2a1a12"), min(1, max(0, (7.5 - d) / 6)))
        if 2.6 < d < 3.4:                       # the model shows only the middle 6x6
            col = shade(col, 1.3)
        s.p(x, y, shade(col, 1 + (r.random() - 0.5) * 0.1))
s.save("block/cezve_inside")
# brew.9: foaming Turkish coffee, painted in the middle 6x6 the model shows: a darker ring where it meets the copper,
# crema lit from the top left, one fat bubble (the light/dark bubble pairs read as a waffle checker)
s = C()
r = random.Random(5)
for y in range(16):
    for x in range(16):
        s.p(x, y, shade(hexc("6a4024"), 1 + (r.random() - 0.5) * 0.1))
FOAM = ["aaaaaa",
        "aLlCCa",
        "alCCCa",
        "aCCCca",
        "aCcccb",
        "abaabb"]
fp = {"a": hexc("a8743e"), "b": hexc("8e5e30"), "L": hexc("f0d4a4"), "l": hexc("e0b47c"), "C": hexc("c89660"),
      "c": hexc("b0804a"), "h": hexc("f6e2bc"), "o": hexc("8a5a2c")}
base = s.im.copy()
# brew.11: animated: the foam rises and settles; one fat bubble swells, a small one beside it, then they pop
BUBBLES = [((3, 2, "h"),), ((3, 2, "h"), (2, 3, "h")), ((3, 2, "o"), (2, 3, "h")), ((4, 3, "h"),)]
frames = []
for f, bub in enumerate(BUBBLES):
    s = C(); s.im = base.copy()
    for dy, row in enumerate(FOAM):
        for dx, ch in enumerate(row):
            col = fp[ch]
            if f in (1, 2) and ch in "Cc":
                col = shade(col, 1.06)          # the foam lifts and catches more light
            s.p(5 + dx, 5 + dy, col)
    for (bx, by, ch) in bub:
        s.p(5 + bx, 5 + by, fp[ch])
    frames.append(s.im)
save_strip("block/coffee_inside", frames, 8)

# the tablecloth: red and cream gingham; the drape's hem is scalloped (cut out)
cloth = C()
RED, CREAM = hexc("c0392b"), hexc("f4efe6")
for y in range(16):
    for x in range(16):
        a, b = (x // 4) % 2, (y // 4) % 2
        if a == 0 and b == 0:
            col = RED
        elif a == 1 and b == 1:
            col = CREAM
        else:
            col = mix(RED, CREAM, 0.55)
        if (x + y) % 2 == 0:
            col = shade(col, 0.96)
        if x % 4 == 3 or y % 4 == 3:
            col = shade(col, 0.93)               # brew.4: the weave between squares
        cloth.p(x, y, col)
cloth.save("block/cafe_table_top")
drape = C()
for y in range(16):
    for x in range(16):
        if y >= 2 or (y == 1 and x % 4 in (0, 3)):
            continue
        drape.p(x, y, shade(cloth.get(x, y), 0.9 - 0.06 * y))
drape.save("block/cafe_table_drape")
s = solid(hexc("6a4428"), 0.1, 5)
for y in range(16):
    s.p(5, y, hexc("5a3820")); s.p(11, y, hexc("5a3820"))
s.save("block/cafe_table_wood")
s = C()
for y in range(16):
    for x in range(16):
        # brew.7: wrought iron, a polished streak where the pole shows it (columns 7-8) and on the foot
        f = {7: 1.55, 8: 1.12, 2: 1.25, 12: 1.2, 13: 0.85}.get(x, 1.0)
        s.p(x, y, shade(hexc("2e2e33"), f * (1.06 if y % 5 == 0 else 1.0)))
s.save("block/cafe_table_metal")

# tiramisu block: cocoa-dusted top, layered side
# brew.4: cocoa sifted over the cream (fine, even dust, a little cream peeking through), layered side with
# coffee-soaked ladyfingers (darker where they touch, their crumb showing) between mascarpone
t = C()
r = random.Random(7)
for y in range(16):
    for x in range(16):
        # brew.9: an even, fine dust (single-pixel flecks, low contrast); the blotches and cream specks read as dirt
        v = r.random()
        col = hexc("7a5234") if v < 0.6 else (hexc("8a6040") if v < 0.88 else hexc("684428"))
        t.p(x, y, shade(col, 1.04 if (x + y) % 2 else 0.98))
t.save("block/tiramisu_top")
side = C()
r = random.Random(9)
for y in range(16):
    for x in range(16):
        row = y % 8
        if row == 0:
            col = hexc("6a4628")                                    # the cocoa on top / between
        elif row in (1, 2, 3):
            col = shade(hexc("f2e6cc"), 1.0 - 0.03 * (row - 1))      # mascarpone
        else:
            col = hexc("9a6a3c") if row in (4, 7) else hexc("b07c48")  # a soaked ladyfinger
            if x % 5 == 4:
                col = shade(col, 0.75)                             # where two ladyfingers meet
        side.p(x, y, shade(col, 1 + (r.random() - 0.5) * 0.08))
side.save("block/tiramisu_side")


# ---------------------------------------------------------------- recolours of Farmer's Delight art
def fd(rel):
    return Image.open(os.path.join(FD_REFS, rel + ".png")).convert("RGBA")


def recolor(img, hue, sat_mul, val_mul):
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r_, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s_, v = colorsys.rgb_to_hsv(r_ / 255, g / 255, b / 255)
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


def recolor_by(img, rule):
    """brew.7: recolour only some hues: rule(h, s, v) -> (h, s, v) or None to keep the pixel."""
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r_, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s_, v = colorsys.rgb_to_hsv(r_ / 255, g / 255, b / 255)
            n = rule(h, s_, v)
            if n:
                rr, gg, bb = colorsys.hsv_to_rgb(n[0], min(1, n[1]), min(1, n[2]))
                px[x, y] = (int(rr * 255), int(gg * 255), int(bb * 255), a)
    return out


def ham_rule(h, s_, v):
    """The honey glaze (orange to yellow) turns to a dark coffee glaze; the pink meat, the greens and the plate stay."""
    if 0.035 < h < 0.18 and s_ > 0.3:
        return COFFEE_HUE, s_ * 0.95, v * 0.6
    return None


save_img(recolor_by(fd("block/honey_glazed_ham"), ham_rule), "block/coffee_glazed_ham")
save_img(recolor_by(fd("block/honey_glazed_ham_details"), ham_rule), "block/coffee_glazed_ham_details")
save_img(recolor_by(fd("item/honey_glazed_ham_block"), ham_rule), "item/coffee_glazed_ham_block")
# brew.9: streusel, not a pie lattice: a golden crust ring, lumpy crumbs lit from the top left, one ribbon of icing
# brew.11: the straight ribbon read as a cutting board; now heaped crumbs, each lit on top and shadowed below, and two wavy drizzles
t = C()
r = random.Random(11)
for y in range(2, 14):
    for x in range(2, 14):
        edge = x in (2, 13) or y in (2, 13)
        t.p(x, y, shade(hexc("c8904e") if edge else hexc("8a5428"), (1.06 if x + y < 15 else 0.94) * (1 + (r.random() - 0.5) * 0.12)))
for _ in range(22):
    x, y = r.randint(3, 11), r.randint(3, 11)
    t.p(x, y, hexc("eabc7c")); t.p(x + 1, y, hexc("d09a5a")); t.p(x, y + 1, hexc("b47e48")); t.p(x + 1, y + 1, hexc("6e4020"))
ice = set()
for base, ph in ((5, 0.0), (10, 2.0)):
    for x in range(3, 13):
        ice.add((x, base + int(round(math.sin(x * math.pi / 3 + ph)))))
for (x, y) in ice:
    if (x, y + 1) not in ice:
        t.p(x, y + 1, hexc("6e4020"))                # the drizzle's shadow on the crumbs
for (x, y) in ice:
    t.p(x, y, hexc("fbf3e4"))                        # two gentle drizzles of icing
t.save("block/coffee_cake_top")
# brew.9: the cut face matches the slice: streusel, sponge, the cinnamon ribbon, sponge
t = C()
r = random.Random(12)
for x in range(2, 14):
    for y, col in ((12, "b07c4a"), (13, "f0cc8a"), (14, "9a5a30"), (15, "e2b878")):
        c0 = hexc(col)
        if y == 12 and r.random() < 0.5:
            c0 = hexc("e0b070")
        if y == 14 and x % 3 == 0:
            c0 = hexc("7a4424")
        t.p(x, y, shade(c0, 1 + (r.random() - 0.5) * 0.08))
t.save("block/coffee_cake_inner")
# brew.9: the recoloured pie slice was a blob; a wedge cut from the coffee cake, streusel on top, a cinnamon ribbon inside
hand("coffee_cake_slice", [   # brew.11: lumpy two-tone streusel standing above the cut, air holes in the sponge, a lit crust side
    "................",
    "................",
    "................",
    "...........kTk..",
    "........tTkTtTE.",
    ".....kTtTTkTtEEE",
    "..tTkTtTTkTtTEEE",
    ".kTTtTkTTtTkTEEE",
    ".SSSSSSSSSSSEEEE",
    ".SShSSSSShSSEEEE",
    ".CcCCcCCcCCcEEEE",
    ".SSSSShSSSSSEEEE",
    ".SShSSSSSSSSEEE.",
    ".bbbbbbbbbbbEE..",
    "................",
    "................"],
    {"T": hexc("c8904e"), "t": hexc("7a4424"), "k": hexc("f0c480"), "S": hexc("f2d29a"), "h": hexc("d8b070"),
     "C": hexc("a0643a"), "c": hexc("7a4424"), "b": hexc("c08a50"), "E": hexc("b47a48")},
    left_lit(1, 12, 1.1, 0.88))


# ---------------------------------------------------------------- effect icons (18x18)
def icon(name, draw):
    c = C(18, 18)
    post = draw(c)
    c.outline(f=0.35)
    if post:
        post(c)
    c.save("mob_effect/" + name)


def icon_frames(name, draw, n, frametime):
    """brew.11: an animated effect icon: draw(c, frame) for each frame, outlined like the others."""
    frames = []
    for f in range(n):
        c = C(18, 18)
        post = draw(c, f)
        c.outline(f=0.35)
        if post:
            post(c)
        frames.append(c.im)
    save_strip("mob_effect/" + name, frames, frametime)


def icon_bean(c, base):
    bean(c, 8.5, 9.5, base, 0.45, rx=3.4, ry=4.9)


def i_perked(c):
    """A mug with two curls of steam and a green arrow going up.  brew.11: a smaller arrow so the mug leads, a wider mug."""
    paint(c, [
        "..................",
        "..............A...",
        ".............AAa..",
        "............AAAAa.",
        ".............AAa..",
        ".............AAa..",
        "..................",
        "..................",
        "..WWWWWWWWW.......",
        "..WcccccccW.......",
        "..WWWWWWWWWhhh....",
        "..WWWWWWWWW...h...",
        "..WWWWWWWWW...h...",
        "..WWWWWWWWWhhh....",
        "...WWWWWWW........",
        "..................",
        "..................",
        ".................."],
        {"W": hexc("f4f0e8"), "c": hexc("6b4128"), "h": hexc("d8d2c6"), "A": hexc("5ccf5c"), "a": hexc("3f9f3f")},
        lambda x, y: 1.12 - 0.035 * max(0, x - 2) if x <= 10 else 0.85)
    c.p(3, 9, hexc("8a5a34")); c.p(4, 9, hexc("8a5a34"))

    def steam_curls(c):
        for (x, y, a) in ((4, 7, 230), (4, 6, 210), (3, 5, 190), (3, 4, 160), (4, 3, 120),
                          (8, 7, 230), (8, 6, 210), (9, 5, 190), (9, 4, 160), (8, 3, 120)):
            c.p(x, y, (255, 255, 255, a))
    return steam_curls


def i_jitters(c):
    """brew.6: a bean shaking, shake marks either side, a drop of sweat.
    brew.10: amber zigzag shake marks (the white marks and the faint after-image were lost on the light
    inventory grey)."""
    icon_bean(c, hexc("8b5a2b"))

    def sweat(c):
        for (x, y) in ((2, 5), (1, 6), (2, 7), (1, 8), (2, 9), (15, 8), (16, 9), (15, 10), (16, 11), (15, 12)):
            c.p(x, y, hexc("e08a1c"))   # one-pixel zigzags, drawn after the outline so they stay thin
        c.p(13, 2, hexc("cfefff")); c.p(13, 3, hexc("9fd8ff")); c.p(12, 3, hexc("cfefff")); c.p(13, 4, hexc("6ab0e0"))
    return sweat


def i_arcane(c):
    """brew.7: a violet bean in a glow of mana, a spark over it."""
    icon_bean(c, hexc("7a52d0"))

    def aura(c):
        for y in range(18):
            for x in range(18):
                if c.get(x, y)[3] == 0:
                    d = math.hypot(x + 0.5 - 8.5, (y + 0.5 - 9.5) * 0.75)
                    if 4.6 < d < 6.2 and (x + y) % 2 == 0:
                        c.p(x, y, (200, 170, 255, 110))
        sparkle(c, 14, 4, hexc("e0c8ff"), True)
    return aura


def i_ristretto(c, f=0):
    """A tiny espresso cup dashing to the right, orange speed lines behind it, a spark of heat over it."""
    paint(c, [
        "..................",
        "..................",
        "..................",
        "..................",
        "..................",
        "..................",
        "..................",
        "..................",
        "........WWWWWW....",
        "........WccccWh...",
        "........WWWWWW.h..",
        "........WWWWWW.h..",
        "........WWWWWWh...",
        ".........WWWW.....",
        ".......SSSSSSSS...",
        "........ssssss....",
        "..................",
        ".................."],
        {"W": hexc("f4f0e8"), "c": hexc("2a1408"), "h": hexc("d8d2c6"), "o": hexc("f0a040"), "S": hexc("e8e4dc"),
         "s": hexc("b8b2a6"), "F": hexc("ffd070"), "f": hexc("f08a30")},
        lambda x, y: 1.1 - 0.04 * max(0, x - 8))
    c.p(9, 9, hexc("6b4128"))

    def rush(c):
        for k, (y, x0, x1) in enumerate(((9, 1, 6), (11, 0, 6), (13, 2, 7))):   # speed lines, fading behind the cup
            sh = (f + k) % 3 - 1                                              # brew.11: they flicker back and forth
            for x in range(max(0, x0 + sh), x1 + 1):
                c.p(x, y, hexc("f0a040", 110 + int(145 * (x - x0) / (x1 - x0))) if x >= x0 else hexc("f0a040", 90))
        sparkle(c, 11, 5, hexc("ffb850"), False)
    return rush


def i_cold(c):
    """brew.7: an icy bean with frost on it and a six-armed snowflake."""
    icon_bean(c, hexc("4e98cc"))                     # brew.9: deeper ice so the bean reads
    for y in range(18):                               # frost along its top-left edge
        for x in range(18):
            if c.get(x, y)[3] and (not c.get(x - 1, y)[3] or not c.get(x, y - 1)[3]) and x + y < 19:
                c.p(x, y, hexc("e8f8ff"))
    for (x, y) in ((10, 8), (8, 11)):
        c.p(x, y, (255, 255, 255, 255))

    def flake(c):
        w, b = hexc("ffffff"), hexc("bfeaff")
        for i in (-2, -1, 1, 2):
            c.p(14 + i, 3, b); c.p(14, 3 + i, b)
        for i in (-1, 1):
            c.p(14 + i, 3 + i, b); c.p(14 + i, 3 - i, b)
        c.p(14, 3, w)
        for (x, y) in ((12, 1), (16, 1), (12, 5), (16, 5)):
            c.p(x, y, (220, 246, 255, 170))
    return flake


def i_cosmic(c, f=0):
    """Deep space with the cosmic-latte star in it."""
    for y in range(18):
        for x in range(18):
            d = math.hypot(x + 0.5 - 9, y + 0.5 - 9)
            if d <= 7.5:
                c.p(x, y, mix(hexc("5a3a9c"), hexc("1c1240"), min(1, d / 7.5)))
    star = hexc("f2e3c6")
    reach = 5 if f % 2 == 0 else 4                              # brew.11: the star's rays pulse (animated)
    for i in range(-reach, reach + 1):
        col = star if abs(i) < 4 else shade(star, 0.85)
        c.p(9 + i, 9, col); c.p(9, 9 + i, col)
    for i in (-1, 0, 1):
        for j in (-1, 0, 1):
            c.p(9 + i, 9 + j, star)
    c.p(9, 9, (255, 255, 255, 255))
    for k, (x, y) in enumerate(((13, 13), (12, 4), (5, 13))):
        c.p(x, y, hexc("cfe0ff") if (f + k) % 4 else hexc("6a5aa8"))   # the little stars twinkle in turn
    for (x, y) in ((4, 4), (3, 5), (3, 6), (4, 7)):             # brew.7: her crescent moon
        c.p(x, y, hexc("ffe08a"))
    c.p(5, 4, hexc("d8a84a")); c.p(5, 7, hexc("d8a84a"))


def i_caramel(c):
    """His Caramel Magic Latte, as the item draws it, with a violet spark."""
    c.im.alpha_composite(glass_body(CARAMEL_LATTE, CARAMEL_PAL, "MLAE", (7, 8, 10, 11)).im, (1, 2))
    return lambda c: (sparkle(c, 15, 3, hexc("c9a0ff"), True), sparkle(c, 2, 12, hexc("f0b860"), False))


MINUTE = [[(9, 9), (10, 9), (11, 9)], [(9, 10), (10, 11), (11, 12)], [(8, 10), (8, 11), (8, 12)],
          [(7, 10), (6, 11), (5, 12)], [(5, 9), (6, 9), (7, 9)], [(7, 7), (6, 6), (5, 5)], [(8, 3), (8, 4)],
          [(10, 7), (11, 6), (12, 5)]]


def i_hour(c, f=0):
    """brew.6: a clock lit from the top left, twelve ticks, the hands at coffee o'clock, a bean at the pin."""
    for y in range(18):
        for x in range(18):
            dx, dy = x + 0.5 - 9, y + 0.5 - 9
            d = math.hypot(dx, dy)
            if d <= 7.6:
                if d < 6.4:
                    c.p(x, y, shade(hexc("f4ecda"), 1.03 - 0.012 * (dx + dy)))
                else:
                    c.p(x, y, shade(hexc("c69c6d"), 1.06 - 0.025 * (dx + dy)))
    for k in range(12):
        a = k * math.pi / 6
        x, y = int(round(9 + 5.4 * math.sin(a) - 0.5)), int(round(9 - 5.4 * math.cos(a) - 0.5))
        c.p(x, y, hexc("8b5a2b") if k % 3 == 0 else hexc("cdb898"))
    for y in range(5, 9):
        c.p(8, y, hexc("3b2314"))
    for (x, y) in MINUTE[f % 8]:                  # brew.11: the minute hand goes round (animated)
        c.p(x, y, hexc("5a3a24"))
    c.p(8, 9, hexc("6b4128")); c.p(9, 8, hexc("6b4128")); c.p(8, 8, hexc("a8703c"))


def i_crown(c):
    gold, dk = hexc("f0cc4a"), hexc("b08a20")
    for y in range(9, 14):
        for x in range(3, 15):
            c.p(x, y, gold if y < 13 else dk)
    for (x, top) in ((3, 5), (6, 7), (9, 4), (12, 7), (14, 5)):
        for y in range(top, 9):
            c.p(x, y, gold)
            if x == 9 and y > top + 1:
                c.p(x - 1, y, gold); c.p(x + 1, y, gold)
    c.p(3, 4, hexc("ff6060")); c.p(9, 3, hexc("60c0ff")); c.p(14, 4, hexc("ff6060"))
    c.p(6, 11, hexc("c0392b")); c.p(9, 11, hexc("3a7ad0")); c.p(12, 11, hexc("c0392b"))
    c.rect(3, 9, 14, 9, hexc("fff0a0"))
    for x in range(3, 15):
        c.p(x, 12, shade(gold, 0.88))                       # brew.6: the band curves away below
    for (x, y) in ((6, 11), (9, 11), (12, 11), (3, 4), (9, 3), (14, 4)):
        c.blend(x, y, (255, 255, 255, 70))
    return lambda c: sparkle(c, 15, 2, hexc("fff0a0"), False)


def i_bird(c):
    """brew.9: a swallow in profile, flying right: a swept wing raised, a forked tail, a red throat, a white belly
    (the head-on one read as a bat)."""
    paint(c, [
        "..................",
        "..................",
        "..................",
        "..................",
        ".....w............",
        ".....Ww...........",
        "......WWw.........",
        "......WWWw........",
        ".......WWWWw......",
        "........WWWWW.BBB.",
        "..T.....BBBBBBBBBk",
        "...TTBBBBBBBBBrr..",
        "...TT..bbbbbbbbr..",
        "..T.....bbbbbb....",
        "..................",
        "..................",
        "..................",
        ".................."],
        {"W": hexc("3f7cc0"), "w": hexc("7ab4e6"), "B": hexc("2a5290"), "T": hexc("24467a"), "b": hexc("f0f6ff"),
         "r": hexc("d0502c"), "k": hexc("3a3a3a")},
        lambda x, y: 1.2 - 0.03 * y)


def i_fish(c):
    """A plump blue fish swimming left: a lit back, a pale belly, fins and a forked tail."""
    paint(c, [
        "..................",
        "..................",
        "..................",
        "..................",
        "......ddd.........",
        ".....BBBBBB.....t.",
        "...BBBBBBBBBB..tt.",
        "..BBeBBBBBBBBBtTt.",
        "..BBBBBBBBBBBBTT..",
        "..LLLBBBBBBBBBTT..",
        "..LLLLLLLLLLLLtTt.",
        "...LLLLLLLLLL..tt.",
        ".....LLLLLL.....t.",
        "......dd..........",
        "..................",
        "..................",
        "..................",
        ".................."],
        {"B": hexc("4c7fd0"), "L": hexc("b8d4f4"), "T": hexc("4c7fd0"), "t": hexc("2f5a9a"), "d": hexc("2f5a9a"), "e": hexc("12121e")},
        lambda x, y: 1.18 - 0.05 * max(0, y - 5))
    c.p(4, 6, (255, 255, 255, 255))
    for (x, y) in ((7, 7), (9, 8), (11, 7), (8, 9)):
        c.p(x, y, hexc("3a68b0"))                    # scales


def i_horseshoe(c):
    """An upturned horseshoe (luck stays in): lit on its inner edge, shaded outside, bright nail holes, a glint of luck."""
    g, dk, hi = hexc("8fd87f"), hexc("4f9a45"), hexc("c8f4b8")
    for y in range(18):
        for x in range(18):
            dx, dy = x + 0.5 - 9, y + 0.5 - 10
            d = math.hypot(dx, dy) if dy >= 0 else abs(dx)
            if 3.2 <= d <= 6.3 and dy > -7:
                c.p(x, y, hi if d < 4.1 else (g if d < 5.4 else dk))
    # brew.11: a groove round the middle of the shoe with bright nail heads in it, so it reads as a horseshoe, not a U
    for (x, y) in ((4, 4), (4, 6), (4, 8), (4, 10), (13, 4), (13, 6), (13, 8), (13, 10), (5, 12), (12, 12), (7, 14), (10, 14), (8, 14), (9, 14), (6, 13), (11, 13)):
        c.p(x, y, hexc("3f7a38"))                  # the groove
    for (x, y) in ((4, 5), (4, 9), (13, 5), (13, 9), (6, 13), (11, 13)):
        c.p(x, y, hexc("f0ffe8"))                  # nail heads
    for (x, y) in ((3, 3), (14, 3)):
        c.p(x, y, hexc("6ab85e"))                  # the heels
    return lambda c: sparkle(c, 15, 15, hexc("e8ffd8"), False)


icon("perked_up", i_perked)
icon("jitters", i_jitters)
icon("arcane_focus", i_arcane)
icon_frames("ristretto_rush", i_ristretto, 3, 3)
icon("cold_focus", i_cold)
icon_frames("cosmic_focus", i_cosmic, 4, 8)
icon("caramel_focus", i_caramel)
icon_frames("coffee_hour", i_hour, 8, 10)
icon("omen_crown", i_crown)
icon("omen_bird", i_bird)
icon("omen_fish", i_fish)
icon("omen_horseshoe", i_horseshoe)
print("art done")
