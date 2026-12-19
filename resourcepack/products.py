"""Pictures of every cosmetic for the shop's cards and for MCHOSTING-COSMETICS/previews (512x512, clear
background). Things with a model in the pack are rendered from that model; particles and animals that the
game draws itself get a small drawing of ours.

    python3 resourcepack/products.py board.png     # all pictures on one board
"""
import math
import os
import re
import sys

from PIL import Image, ImageFilter

import creatures
import render3d
from voxels import Scene

HERE = os.path.dirname(os.path.abspath(__file__))
ENUM = os.path.join(HERE, "..", "kosmetyki", "src", "main", "java", "pl", "mchosting", "server", "kosmetyki",
                    "Cosmetic.java")


def cosmetics():
    """(NAME, slot, title, price) of every cosmetic, in the order of the Cosmetic enum."""
    out = []
    with open(ENUM, encoding="utf-8") as f:
        for m in re.finditer(r'^\s+([A-Z0-9_]+)\(Slot\.([A-Z]+), "([^"]+)", "[^"]*", ([0-9_]+)\)', f.read(), re.M):
            out.append((m.group(1), m.group(2), m.group(3), int(m.group(4).replace("_", ""))))
    return out


AURAS = {
    "AURA_ZIELONA": ["#B8FFC8", "#57E389", "#1E9A52"],
    "AURA_NIEBIESKA": ["#C8F4FF", "#4AC8FF", "#2A6AE8"],
    "AURA_OGNISTA": ["#FFF3A0", "#FFA53A", "#E8401E"],
    "AURA_CZARNA": ["#8A5CFF", "#3A3450", "#15131E"],
    "AURA_SNIEZNA": ["#FFFFFF", "#D8F4FF", "#9CCBEA"],
    "AURA_TECZOWA": ["#FF5A5A", "#FFCB45", "#57E389", "#4AC8FF", "#C45CFF", "#FF5A5A"],
    "AURA_SAKURY": ["#FFE4F0", "#FFB7D5", "#F06A9A"],
    "AURA_GALAKTYKI": ["#FFFFFF", "#B44DFF", "#3A2A8A", "#58FFFF"],
    "AURA_FENIKSA": ["#FFF3A0", "#FFCB45", "#FF7A1E", "#D82A1A"],
    "AURA_ZORZY": ["#00E5D4", "#58FFB0", "#4DC3FF", "#B44DFF", "#00E5D4"],
    "AURA_BURZOWA": ["#FFFFFF", "#FFF04D", "#5A6A8A", "#FFF04D"],
    "AURA_OTCHLANI": ["#C45CFF", "#3A1466", "#120820", "#8A5CFF"],
}

TRAILS = {
    "SLAD_OGNISTY": ["#FFF3A0", "#FFA53A", "#E8401E"], "SLAD_LODOWY": ["#FFFFFF", "#C8F4FF", "#6AB4E8"],
    "SLAD_SERDUSZEK": ["#FF8AA8", "#FF3A5A", "#C81838"], "SLAD_NUTEK": ["#57E389", "#4AC8FF", "#C45CFF", "#FFCB45"],
    "SLAD_GWIEZDNY": ["#FFFFFF", "#FFF6C0", "#FFCB45"],
    "SLAD_TECZOWY": ["#FF5A5A", "#FFCB45", "#57E389", "#4AC8FF", "#C45CFF"],
    "SLAD_SAKURY": ["#FFE4F0", "#FFB7D5", "#F06A9A"], "SLAD_CIENIA": ["#6A6078", "#3A3450", "#15131E"],
    "SLAD_ISKIER": ["#FFFFFF", "#FFF04D", "#58FFFF"], "SLAD_NATURY": ["#C8FF8A", "#57E389", "#1E9A52"],
}

BURSTS = {
    "TELEPORT_BLYSK": ["#FFFFFF", "#FFF6C0", "#C8F4FF"], "TELEPORT_PORTAL": ["#E070FF", "#8A2AE0", "#2A0A4A"],
    "TELEPORT_FENIKSA": ["#FFF3A0", "#FF7A1E", "#D82A1A"], "TELEPORT_MROZU": ["#FFFFFF", "#C8F4FF", "#4AA8E8"],
    "TELEPORT_SAKURY": ["#FFE4F0", "#FFB7D5", "#F06A9A"], "TELEPORT_BURZY": ["#FFFFFF", "#FFF04D", "#5A6A8A"],
    "TELEPORT_GWIAZD": ["#FFFFFF", "#FFCB45", "#B44DFF"], "TELEPORT_CHMURKA": ["#FFFFFF", "#E8F0F8", "#B8C8D8"],
}

SPRITES = {"PET_KURCZAK": "kurczak", "PET_KOTEK": "kot", "PET_LISEK": "lis", "PET_ZABKA": "zaba",
           "PET_KROLIK": "krolik", "PET_WILCZEK": "wilk", "PET_PANDA": "panda", "PET_PANCERNIK": "pancernik",
           "LATAJACY_NIETOPERZ": "nietoperz", "LATAJACY_PSZCZOLKA": "pszczola", "LATAJACY_PAPUGA": "papuga"}


def ramp(colors, t):
    t = max(0.0, min(1.0, t)) * (len(colors) - 1)
    i = min(int(t), len(colors) - 2)
    a, b = (render_rgb(c) for c in (colors[i], colors[i + 1]))
    return tuple(round(a[k] + (b[k] - a[k]) * (t - i)) for k in range(3))


def render_rgb(value):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def aura(colors):
    sc = Scene()
    sc.box(4, 4, 0, 2, 1, 3, "#24405C")
    sc.box(4, 4, 3, 2, 1, 3, "#3A6A8E")
    sc.box(3, 4, 3, 1, 1, 3, "#C8D4E0")
    sc.box(6, 4, 3, 1, 1, 3, "#C8D4E0")
    sc.box(4, 4, 6, 2, 2, 2, "#C8D4E0")
    seen = set()
    for z, r, start in ((0, 4.4, 0), (3, 3.6, 120)):
        for deg in range(start, start + (360 if z == 0 else 200), 6):
            a = math.radians(deg)
            p = (round(4.5 + r * math.cos(a)), round(4.5 + r * math.sin(a)), z)
            if p not in seen:
                seen.add(p)
                sc.box(p[0], p[1], z, 1, 1, 1, ramp(colors, (deg % 360) / 360), glow=True)
    for i, (x, y, z) in enumerate(((0, 8, 5), (9, 1, 6), (8, 8, 8), (1, 1, 9), (9, 5, 3), (5, 9, 10))):
        sc.box(x, y, z, 1, 1, 1, ramp(colors, i / 5), glow=True)
    return sc.render(40)


def trail(colors):
    """Footsteps on a strip of ground with the trail's particles rising behind them."""
    sc = Scene()
    sc.box(0, 0, 0, 4, 12, 1, "#17304A")
    for i, (x, y) in enumerate(((0, 1), (2, 3), (0, 5), (2, 7), (0, 9))):
        sc.box(x, y, 1, 2, 1, 1, ramp(colors, i / 4), glow=True)
        sc.box(x, y + 1, 1, 1, 1, 1, ramp(colors, i / 4), glow=True)
    for i, (x, y, z) in enumerate(((3, 1, 3), (1, 2, 5), (3, 4, 4), (0, 4, 7), (2, 6, 3), (3, 8, 5), (1, 8, 2),
                                   (0, 10, 4), (2, 11, 2), (1, 5, 9))):
        sc.box(x, y, z, 1, 1, 1, ramp(colors, (i % 5) / 4), glow=True)
    return sc.render(40)


def burst(colors):
    """A ring on the ground and a column of sparks: where the player vanishes."""
    sc = Scene()
    seen = set()
    for deg in range(0, 360, 6):
        a = math.radians(deg)
        p = (round(4.5 + 4.4 * math.cos(a)), round(4.5 + 4.4 * math.sin(a)))
        if p not in seen:
            seen.add(p)
            sc.box(p[0], p[1], 0, 1, 1, 1, ramp(colors, abs(deg - 180) / 180), glow=True)
    for z in range(1, 11):
        a = math.radians(z * 47)
        r = 2.6 * (1 - z / 14)
        sc.box(round(4.5 + r * math.cos(a)), round(4.5 + r * math.sin(a)), z, 1, 1, 1, ramp(colors, z / 10), glow=True)
        if z % 2:
            sc.box(round(4.5 - r * math.cos(a)), round(4.5 - r * math.sin(a)), z, 1, 1, 1, ramp(colors, 1 - z / 10),
                   glow=True)
    sc.box(4, 4, 11, 2, 2, 2, colors[0], glow=True)
    return sc.render(40)


def critter(kind):
    sc = Scene()
    if kind == "PET_AKSOLOTL":
        pink, dark = "#FFA8C8", "#E86A9A"
        sc.box(0, 0, 1, 4, 7, 2, pink)
        sc.box(1, -3, 1, 2, 3, 2, dark)                      # the tail
        sc.box(-1, 5, 1, 6, 4, 3, pink)                      # the head
        for x in (-2, 5):
            for z in (2, 3, 4):
                sc.box(x, 6 + (z - 3), z, 1, 1, 1, dark, glow=z == 4)   # gills
        sc.box(0, 8, 3, 1, 1, 1, "#1A1414")
        sc.box(3, 8, 3, 1, 1, 1, "#1A1414")
        for x, y in ((0, 1), (3, 1), (0, 4), (3, 4)):
            sc.box(x, y, 0, 1, 1, 1, dark)
    elif kind == "LATAJACY_ALLAY":
        blue, light = "#5AD4FF", "#C8F4FF"
        sc.box(0, 0, 0, 3, 2, 3, blue)
        sc.box(-1, -1, 3, 5, 4, 4, blue)
        sc.box(0, 2, 4, 1, 1, 2, "#1E4A8A")
        sc.box(2, 2, 4, 1, 1, 2, "#1E4A8A")
        for side in (-2, 4):
            sc.box(side, 0, 1, 1, 1, 3, light, glow=True)   # little wings
        sc.box(1, 0, 8, 1, 1, 1, "#FFFFFF", glow=True)
    else:  # the small ghast
        white, grey = "#F4F8FF", "#C8D0DC"
        sc.box(0, 0, 3, 6, 6, 6, white)
        for x, y in ((0, 5), (2, 5), (4, 5), (5, 3), (5, 1), (1, 2), (3, 3)):
            sc.box(x, y, 3 - (2 + (x + y) % 2), 1, 1, 2 + (x + y) % 2, grey)
        sc.box(1, 5, 6, 1, 1, 1, "#3A4050")
        sc.box(4, 5, 6, 1, 1, 1, "#3A4050")
        sc.box(2, 5, 4, 2, 1, 1, "#3A4050")
    return sc.render(40)


def sprite(key):
    import generator as g
    shape, *colors = g.ANIMALS[key]
    figure = g.animal_figure(shape, colors)
    figure = figure.crop(figure.getbbox())
    return figure, Image.new("RGBA", figure.size, (0, 0, 0, 0))


def raw(name):
    """The cosmetic's picture and its glowing parts, any size."""
    low = name.lower()
    if name in AURAS:
        return aura(AURAS[name])
    if name in TRAILS:
        return trail(TRAILS[name])
    if name in BURSTS:
        return burst(BURSTS[name])
    if low in creatures.MODELS:
        return render3d.item(low, yaw=145, parts=creatures.winged(low))
    if name in SPRITES:
        return sprite(SPRITES[name])
    if name in ("PET_AKSOLOTL", "LATAJACY_ALLAY", "LATAJACY_GHAST"):
        return critter(name)
    if name.startswith("GLOWA_"):
        return render3d.item(low, yaw=145)
    if name.startswith("PLECAK_"):
        return render3d.item(low, yaw=215, pitch=16)
    if name.startswith("PELERYNA_"):
        return render3d.item(low, yaw=205, pitch=10)
    if name == "LATAJACY_AKWARIUM":
        return render3d.item(low, parts=(("latajacy_akwarium_rybka", (0, 0, 0)),))
    return render3d.item(low)


def picture(name, size=512, margin=0.06):
    """The cosmetic on a clear square: as big as fits, with a soft light around its glowing parts."""
    pic, lit = raw(name)
    box = pic.getbbox()
    pic, lit = pic.crop(box), lit.crop(box)
    f = size * (1 - 2 * margin) / max(pic.size)
    resample = Image.NEAREST if f >= 3 and name in SPRITES else Image.LANCZOS
    new = (max(1, round(pic.width * f)), max(1, round(pic.height * f)))
    pic, lit = pic.resize(new, resample), lit.resize(new, Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    at = ((size - new[0]) // 2, (size - new[1]) // 2)
    if lit.getbbox():
        small = Image.new("RGBA", (size // 4, size // 4), (0, 0, 0, 0))
        small.alpha_composite(lit.resize((max(1, new[0] // 4), max(1, new[1] // 4))), (at[0] // 4, at[1] // 4))
        halo = small.filter(ImageFilter.GaussianBlur(size / 110)).resize((size, size), Image.BILINEAR)
        out.alpha_composite(halo)
    out.alpha_composite(pic, at)
    return out


def board(path, cell=160):
    items = cosmetics()
    cols = 12
    sheet = Image.new("RGBA", (cols * cell, -(-len(items) // cols) * cell), (16, 36, 58, 255))
    for i, (name, *_rest) in enumerate(items):
        sheet.alpha_composite(picture(name, cell), ((i % cols) * cell, (i // cols) * cell))
    sheet.save(path)


if __name__ == "__main__":
    sys.path.insert(0, HERE)
    board(sys.argv[1] if len(sys.argv) > 1 else "products.png")
