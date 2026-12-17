"""Contact sheet: python -I sheet.py out.png scale tex_rel [tex_rel...]   (tex_rel like item/mocha; 'item/*' globs)
Each texture drawn at `scale` plus 1x and 2x copies (real item size) on Minecraft's inventory grey."""
import sys, os, glob
from PIL import Image, ImageDraw
TEX = os.path.join(os.path.dirname(os.path.abspath(__file__)), "resources", "assets", "penguincafe", "textures")
out, scale = sys.argv[1], int(sys.argv[2])
names = []
for a in sys.argv[3:]:
    if "*" in a:
        names += sorted(os.path.relpath(p, TEX)[:-4] for p in glob.glob(os.path.join(TEX, a + ".png")))
    else:
        names.append(a)
cell_w = 18 * scale + 60
cell_h = 18 * scale + 22
cols = max(1, min(len(names), 1400 // cell_w))
rows = (len(names) + cols - 1) // cols
sheet = Image.new("RGBA", (cols * cell_w, rows * cell_h), (139, 139, 139, 255))
d = ImageDraw.Draw(sheet)
for i, n in enumerate(names):
    im = Image.open(os.path.join(TEX, n + ".png")).convert("RGBA")
    if im.height > im.width:
        im = im.crop((0, 0, im.width, im.width))  # animated strip: first frame
    x, y = (i % cols) * cell_w + 4, (i // cols) * cell_h + 4
    big = im.resize((im.width * scale, im.height * scale), Image.NEAREST)
    sheet.alpha_composite(big, (x, y))
    sx = x + 18 * scale + 8
    # inventory slot look behind 1x and 2x
    for k, (ox, oy) in ((1, (sx, y)), (2, (sx, y + 24))):
        d.rectangle([ox - 1, oy - 1, ox + im.width * k, oy + im.height * k], fill=(139, 139, 139, 255), outline=(55, 55, 55, 255))
        sheet.alpha_composite(im.resize((im.width * k, im.height * k), Image.NEAREST), (ox, oy))
    d.text((x, y + 18 * scale + 2), n.split("/")[-1][:28], fill=(20, 20, 20, 255))
sheet.save(out)
