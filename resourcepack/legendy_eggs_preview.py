"""Pictures of the hatchery eggs, region sigils and banners outside the game (render3d).

    python3 legendy_eggs_preview.py <folder>             every sheet
    python3 legendy_eggs_preview.py <folder> region 3    only one region's large sheet
"""

import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import legendy_eggs
import render3d

BG = (24, 30, 46, 255)
STONE = (222, 205, 168, 255)
MODELS = os.path.join(render3d.ROOT, "mchosting", "models", "item", "legendy")


def font(size, bold=True):
    name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    try:
        return ImageFont.truetype("/usr/share/fonts/truetype/dejavu/" + name, size)
    except OSError:
        return ImageFont.load_default()


def count():
    n = 0
    while os.path.exists(os.path.join(MODELS, "egg%d.json" % n)):
        n += 1
    return n


def model(key):
    with open(os.path.join(MODELS, key + ".json"), encoding="utf-8") as f:
        return json.load(f)


def fit(yaw, pitch, lo, hi):
    """The view space bounds of a box in model space, so every egg is drawn at the same size."""
    view = render3d.rotation("x", pitch) @ render3d.rotation("y", yaw)
    pts = np.array([view @ np.array([x, y, z]) for x in (lo[0], hi[0]) for y in (lo[1], hi[1])
                    for z in (lo[2], hi[2])])
    return pts.min(axis=0), pts.max(axis=0)


BOX = ((-2, 0.5, -2), (18, 21.5, 18))     # the part of model space every egg picture shows


def egg(number, size, yaw=22, pitch=10):
    faces = render3d.faces_of(model("egg%d" % number))
    picture, light = render3d.render(faces, size, yaw, pitch, margin=.02, fit=fit(yaw, pitch, *BOX))
    return picture


def foot(size, yaw=22, pitch=10):
    """The row of the picture where the middle of an egg's foot is drawn."""
    lo, hi = fit(yaw, pitch, *BOX)
    view = render3d.rotation("x", pitch) @ render3d.rotation("y", yaw)
    unit = size * .96 / max(hi[0] - lo[0], hi[1] - lo[1])
    return int(size / 2 - ((view @ np.array([8, 1, 8.0]))[1] - (lo[1] + hi[1]) / 2) * unit)


def in_slot(key, size):
    """A model the way the inventory draws it: the display.gui pose, the 16 pixel slot filling the picture."""
    m = model(key)
    if m.get("parent") == "minecraft:item/generated":
        tex = Image.open(render3d.asset(m["textures"]["layer0"], "textures", ".png")).convert("RGBA")
        return tex.resize((size, size), Image.NEAREST)
    gui = m.get("display", {}).get("gui", {})
    rx, ry, rz = gui.get("rotation", (0, 0, 0))
    turn = render3d.rotation("x", rx) @ render3d.rotation("y", ry) @ render3d.rotation("z", rz)
    scale = np.array(gui.get("scale", (1, 1, 1)), float)
    move = np.array(gui.get("translation", (0, 0, 0)), float)
    faces = []
    for pts, normal, ref, uv, glow in render3d.faces_of(m):
        faces.append(([turn @ ((p - 8) * scale) + move for p in pts], turn @ normal, ref, uv, glow))
    picture, _ = render3d.render(faces, size, 0, 0, margin=0,
                                 fit=(np.array([-8, -8, -99.0]), np.array([8, 8, 99.0])))
    return picture


def text(draw, at, value, f, fill=(255, 255, 255, 255), anchor="la"):
    draw.text((at[0] + 1, at[1] + 1), value, font=f, fill=(0, 0, 0, 200), anchor=anchor)
    draw.text(at, value, font=f, fill=fill, anchor=anchor)


def region_color(r):
    return legendy_eggs.rgb(legendy_eggs.REGION_COLORS[r]) + (255,)


def sheet(out, cell=190):
    """Ten regions by ten eggs; every row is a region, eggs in order."""
    n = count()
    regions = n // legendy_eggs.PER_REGION
    left, top = 250, 60
    img = Image.new("RGBA", (left + cell * legendy_eggs.PER_REGION + 20, top + regions * (cell + 34) + 20), BG)
    d = ImageDraw.Draw(img)
    text(d, (20, 14), "Legendy: jajka Wylęgarni (%d)" % n, font(30), (246, 196, 83, 255))
    for r in range(regions):
        y = top + r * (cell + 34)
        d.rectangle((10, y + 4, left - 14, y + cell + 24), fill=(34, 42, 62, 255), outline=region_color(r), width=3)
        sig = in_slot("region/sigil%d" % r, 96) if os.path.exists(os.path.join(MODELS, "region", "sigil%d.json" % r)) \
            else None
        if sig:
            img.alpha_composite(sig, (72, y + 14))
        text(d, (left // 2 - 2, y + 124), "%02d" % (r + 1), font(22), region_color(r), "ma")
        text(d, (left // 2 - 2, y + 152), legendy_eggs.REGIONS[r], font(20), anchor="ma")
        for i in range(legendy_eggs.PER_REGION):
            number = r * legendy_eggs.PER_REGION + i
            x = left + i * cell
            base = y - 6 + foot(cell)
            d.rectangle((x + 24, base, x + cell - 24, base + 8), fill=STONE)
            img.alpha_composite(egg(number, cell), (x, y - 6))
            text(d, (x + cell // 2, y + cell + 2), "%d (id %d)" % (i + 1, number), font(15, False),
                 (200, 208, 226, 255), "ma")
    img.convert("RGB").save(out)


def region(r, out, cell=420):
    """One region the way the display shows it: upper row the second egg of every dungeon, lower row the first."""
    cols = legendy_eggs.PER_REGION // 2
    img = Image.new("RGBA", (cols * cell + 40, 2 * (cell + 40) + 90), BG)
    d = ImageDraw.Draw(img)
    text(d, (20, 16), "%02d  %s" % (r + 1, legendy_eggs.REGIONS[r]), font(40), region_color(r))
    for i in range(legendy_eggs.PER_REGION):
        number = r * legendy_eggs.PER_REGION + i
        x = 20 + (i // 2) * cell
        y = 80 + (1 - i % 2) * (cell + 40)
        base = y - 12 + foot(cell)
        d.rectangle((x + 50, base, x + cell - 50, base + 16), fill=STONE)
        img.alpha_composite(egg(number, cell), (x, y - 12))
        back = egg(number, cell // 3, yaw=205, pitch=10)
        img.alpha_composite(back, (x + cell - cell // 3, y))
        text(d, (x + cell // 2, y + cell - 8), "jajko %d  (id %d)" % (i + 1, number), font(20), anchor="ma")
    img.convert("RGB").save(out)


def icons(out, slot=72):
    """Every egg as an inventory icon in a slot (4.5 times the size of a slot at GUI scale 1)."""
    n = count()
    regions = n // legendy_eggs.PER_REGION
    pad, left = 8, 230
    step = slot + pad
    img = Image.new("RGBA", (left + legendy_eggs.PER_REGION * step + 20 + 260, 60 + regions * step + 20),
                    (198, 198, 198, 255))
    d = ImageDraw.Draw(img)
    text(d, (16, 14), "Ikony jajek w oknie (display.gui)", font(26), (60, 40, 20, 255))
    for r in range(regions):
        y = 60 + r * step
        text(d, (16, y + slot // 2 - 10), legendy_eggs.REGIONS[r], font(18), (50, 50, 50, 255))
        for i in range(legendy_eggs.PER_REGION):
            x = left + i * step
            d.rectangle((x, y, x + slot, y + slot), fill=(139, 139, 139, 255), outline=(55, 55, 55, 255))
            img.alpha_composite(in_slot("egg%d" % (r * legendy_eggs.PER_REGION + i), slot), (x, y))
        # The same icons at the real sizes of GUI scale 2 and 3.
        for k, real in enumerate((32, 48)):
            for i in range(4):
                x = left + legendy_eggs.PER_REGION * step + 20 + k * 110 + (i % 2) * (real + 4)
                yy = y + (i // 2) * 0
                if i < 2:
                    d.rectangle((x, yy + 8, x + real, yy + 8 + real), fill=(139, 139, 139, 255))
                    img.alpha_composite(in_slot("egg%d" % (r * legendy_eggs.PER_REGION + i * 9), real), (x, yy + 8))
    img.convert("RGB").save(out)


def banners(out):
    """Sigils (flat icons) and banners of every region."""
    regions = len(legendy_eggs.REGIONS)
    cell = 230
    img = Image.new("RGBA", (regions * cell + 40, 760), BG)
    d = ImageDraw.Draw(img)
    text(d, (20, 14), "Symbole i sztandary regionów", font(30), (246, 196, 83, 255))
    for r in range(regions):
        x = 20 + r * cell
        text(d, (x + cell // 2, 62), "%02d %s" % (r + 1, legendy_eggs.REGIONS[r]), font(17), region_color(r), "ma")
        d.rectangle((x + 51, 96, x + 51 + 128, 96 + 128), fill=(139, 139, 139, 255))
        img.alpha_composite(in_slot("region/sigil%d" % r, 128), (x + 51, 96))
        d.rectangle((x + 20, 236, x + 20 + 32, 236 + 32), fill=(139, 139, 139, 255))
        img.alpha_composite(in_slot("region/sigil%d" % r, 32), (x + 20, 236))
        d.rectangle((x + 60, 236, x + 60 + 48, 236 + 48), fill=(139, 139, 139, 255))
        img.alpha_composite(in_slot("region/sigil%d" % r, 48), (x + 60, 236))
        faces = render3d.faces_of(model("region/banner%d" % r))
        for k, (yaw, w) in enumerate(((0, 150), (38, 76))):
            pic, _ = render3d.render(faces, 300, yaw, 8, margin=.02,
                                     fit=fit(yaw, 8, (-2, -17, 4), (18, 11, 12)))
            pic = pic.crop((150 - w // 2 - 10, 0, 150 + w // 2 + 10, 300))
            img.alpha_composite(pic, (x + 6 + k * 150 - (0 if k == 0 else 20), 300))
        d.rectangle((x + 80, 640, x + 80 + 72, 640 + 72), fill=(139, 139, 139, 255))
        img.alpha_composite(in_slot("region/banner%d" % r, 72), (x + 80, 640))
    text(d, (20, 724), "góra: sigil w slocie (128, 32, 48 px)   środek: sztandar z przodu i z boku   dół: sztandar"
         " jako ikona", font(15, False), (200, 208, 226, 255))
    img.convert("RGB").save(out)


def main(folder, *what):
    os.makedirs(folder, exist_ok=True)
    if what and what[0] == "region":
        for r in what[1:]:
            region(int(r), os.path.join(folder, "region-%02d.png" % (int(r) + 1)))
        return
    sheet(os.path.join(folder, "arkusz-jajek.png"))
    for r in range(count() // legendy_eggs.PER_REGION):
        region(r, os.path.join(folder, "region-%02d.png" % (r + 1)))
    icons(os.path.join(folder, "ikony-gui.png"))
    banners(os.path.join(folder, "sigile-i-sztandary.png"))


if __name__ == "__main__":
    main(*sys.argv[1:])
