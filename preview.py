"""Draws the café's block models (axis-aligned cubes, auto or given UVs) in a 3/4 view from the front left, so a model can
be checked without starting the game.  python -I preview.py out.png model [model...]"""
import json, os, sys
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "resources", "assets", "penguincafe")
S = 14          # pixels per model unit


def tex(ref, textures):
    while ref.startswith("#"):
        ref = textures[ref[1:]]
    ns, path = ref.split(":")
    if ns != "penguincafe":
        return None
    im = Image.open(os.path.join(A, "textures", path + ".png")).convert("RGBA")
    return im.crop((0, 0, im.width, im.width)) if im.height > im.width else im   # an animated strip: its first frame


def auto_uv(face, f, t):
    return {"north": [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], "south": [f[0], 16 - t[1], t[0], 16 - f[1]],
            "west": [f[2], 16 - t[1], t[2], 16 - f[1]], "east": [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]],
            "up": [f[0], f[2], t[0], t[2]], "down": [f[0], 16 - t[2], t[0], 16 - f[2]]}[face]


def proj(x, y, z, ox, oy):
    return (ox + (x - z) * 0.866 * S, oy - (x + z) * 0.5 * S - y * S)


def corners(face, f, t):
    """The face's corners as (a, b) -> point, a running along the texture's u, b along v."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    if face == "north":   # z = z0, seen from -z: u runs +x -> -x... texture u goes right as x goes down
        return lambda a, b: (x1 - (x1 - x0) * a, y1 - (y1 - y0) * b, z0)
    if face == "west":
        return lambda a, b: (x0, y1 - (y1 - y0) * b, z0 + (z1 - z0) * a)
    if face == "up":
        return lambda a, b: (x0 + (x1 - x0) * a, y1, z0 + (z1 - z0) * b)
    raise ValueError(face)


def render(model_name, rot=0):
    m = json.load(open(os.path.join(A, "models", "block", model_name + ".json")))
    textures = m.get("textures", {})
    img = Image.new("RGBA", (int(40 * S), int(36 * S)), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    ox, oy = 20 * S, 30 * S
    els = sorted(m["elements"], key=lambda e: (-(e["from"][0] + e["to"][0] + e["from"][2] + e["to"][2]), e["from"][1]))
    for e in els:
        f, t = e["from"], e["to"]
        for face, light in (("north", 0.8), ("west", 0.62), ("up", 1.0)):
            fd = e["faces"].get(face)
            if not fd:
                continue
            ti = tex(fd["texture"], textures)
            if ti is None:
                continue
            uv = fd.get("uv") or auto_uv(face, f, t)
            pt = corners(face, f, t)
            n = 16
            for i in range(n):
                for j in range(n):
                    a0, a1, b0, b1 = i / n, (i + 1) / n, j / n, (j + 1) / n
                    u = uv[0] + (uv[2] - uv[0]) * (a0 + a1) / 2
                    v = uv[1] + (uv[3] - uv[1]) * (b0 + b1) / 2
                    px = ti.getpixel((min(15, max(0, int(u * ti.width / 16))), min(ti.height - 1, max(0, int(v * ti.height / 16)))))
                    if px[3] < 20:
                        continue
                    col = tuple(int(c * light) for c in px[:3]) + (255,)
                    poly = [proj(*pt(a0, b0), ox, oy), proj(*pt(a1, b0), ox, oy), proj(*pt(a1, b1), ox, oy), proj(*pt(a0, b1), ox, oy)]
                    d.polygon(poly, fill=col)
    return img


if __name__ == "__main__":
    out = sys.argv[1]
    imgs = [render(n) for n in sys.argv[2:]]
    sheet = Image.new("RGBA", (sum(i.width for i in imgs), imgs[0].height), (139, 139, 139, 255))
    x = 0
    for i in imgs:
        sheet.alpha_composite(i, (x, 0))
        x += i.width
    sheet.save(out)
