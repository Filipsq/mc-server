"""Gloves and boots (kosmetyki, slots REKAWICE and BUTY): equipment layers that the game draws on
the player's arms and feet, so they move with every step and every swing. Our own drawings.

The game's armour picture is 64x32; ours is four times larger (256x128) for detail. Only the
hands and forearms (gloves) or the feet and ankles (boots) are painted, the rest stays clear.
`build(kit)` writes the layer textures, the equipment files and the shop icons. Run this file on
its own for a preview on a plain mannequin:  python3 wearables.py out.png
"""

import math
import os
import random
import sys

from PIL import Image, ImageDraw

Z = 4  # texture pixels per pixel of the game's 64x32 armour picture
SIDE = 4 * Z  # width of one side of an arm or a leg
GLOVE_H = 22  # rows painted up from the fingertips (5.5 skin pixels)
BOOT_H = 26


def ramp(*colors):
    return [tuple(int(c.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for c in colors]


def pick(r, v):
    return r[max(0, min(len(r) - 1, int(v * len(r))))]


# name -> base ramp (dark to light), accent ramp, glow colour, motif
THEMES = {
    "ogniste": (ramp("#120e10", "#1e181a", "#2c2426", "#3c3034"), ramp("#c8200a", "#ff5a10", "#ffa820", "#ffe070"),
                (255, 240, 170, 255), "crack", "Ogniste"),
    "lodowe": (ramp("#0c2848", "#144a7a", "#2070a8", "#3a98cc"), ramp("#58b8e8", "#90d8f8", "#c8f0ff", "#ffffff"),
               (255, 255, 255, 255), "crystal", "Lodowe"),
    "zlote": (ramp("#5a3606", "#8a5a0c", "#b88418", "#dca82a"), ramp("#f0c440", "#ffe070", "#fff2a8", "#fffbe0"),
              (255, 255, 255, 255), "ornament", "Złote"),
    "otchlani": (ramp("#08060e", "#120c1e", "#1e1430", "#2c1e46"), ramp("#6a2ac0", "#9a4af0", "#c880ff", "#f0d0ff"),
                 (230, 190, 255, 255), "crack", "Otchłani"),
    # The collections of Cosmetics 3.0 (the four above are Feniks, Lodowiec, Królewska and Otchłań).
    "zorzy": (ramp("#06162e", "#0a2a4a", "#0e4a66", "#12707a"), ramp("#1fd6b0", "#58ffd0", "#9a7cff", "#e0c8ff"),
              (220, 255, 245, 255), "aurora", "Zorzy"),
    "sakury": (ramp("#4a1830", "#7a2c4c", "#a84a6c", "#d87898"), ramp("#f098b8", "#ffc0d8", "#ffe0ec", "#ffffff"),
               (255, 255, 255, 255), "petal", "Sakury"),
    "galaktyki": (ramp("#070616", "#100c2c", "#1c1448", "#2c2068"), ramp("#5a4ae0", "#a070ff", "#ff8ad8", "#ffe8a0"),
                  (255, 255, 255, 255), "star", "Galaktyki"),
    # Burza (board B07/R07): bronze and gold with turquoise lightning.
    "cyber": (ramp("#24160a", "#3a2412", "#56381a", "#764e24"), ramp("#a8701a", "#e0a830", "#ffd860", "#fff0b0"),
              (74, 240, 232, 255), "bolt", "Burzy"),
    # Drzewo Życia (board B10/R10): bark brown with leaves and moss.
    "natury": (ramp("#26160a", "#3c2412", "#58381c", "#784e28"), ramp("#2e8a2a", "#4cc040", "#8ae060", "#d0ffa0"),
               (200, 255, 150, 255), "leaf", "Drzewa Życia"),
    "niebios": (ramp("#8aa4c8", "#b0c8e4", "#d4e4f6", "#f2f8ff"), ramp("#f0d070", "#ffe8a0", "#fff6d8", "#ffffff"),
                (255, 255, 255, 255), "feather", "Niebios"),
    "teczowe": (ramp("#3a1a8a", "#5a2cc0", "#7a4ae8", "#9a78ff"), ramp("#ff4a5a", "#ffd83a", "#3ae07a", "#5ac8ff"),
                (255, 255, 255, 255), "rainbow", "Tęczowe"),
}


def wrap(theme, height, boot, seed):
    """The four sides of a glove or a boot side by side: outer, front, inner, back."""
    base, accent, glow, motif, _ = THEMES[theme]
    rnd = random.Random(seed)
    w = SIDE * 4
    image = Image.new("RGBA", (w, height), (0, 0, 0, 0))
    px = image.load()
    for y in range(height):
        for x in range(w):
            edge = min(x % SIDE, SIDE - 1 - x % SIDE) / (SIDE / 2)  # darker towards the corners
            px[x, y] = pick(base, 0.25 + 0.5 * edge + 0.25 * (1 - y / height) + rnd.random() * 0.12)
    d = ImageDraw.Draw(image)
    # The cuff: a bright band with a dark seam under it and a stud on every side.
    d.rectangle((0, 0, w - 1, 3), fill=accent[1])
    d.line((0, 0, w - 1, 0), fill=accent[3])
    d.line((0, 4, w - 1, 4), fill=base[0])
    for side in range(4):
        cx = side * SIDE + SIDE // 2
        d.rectangle((cx - 1, 1, cx, 2), fill=glow)
    floor = height - (4 if boot else 0)
    if boot:  # a dark sole and a bright toe cap on the front
        d.rectangle((0, floor, w - 1, height - 1), fill=base[0])
        d.line((0, floor, w - 1, floor), fill=accent[0])
        d.rectangle((SIDE + 2, floor - 7, 2 * SIDE - 3, floor - 1), fill=accent[1])
        d.line((SIDE + 2, floor - 7, 2 * SIDE - 3, floor - 7), fill=accent[3])
    else:  # knuckle plates on the front and the outer side
        for i in range(4):
            x = SIDE + 1 + i * 4
            d.rectangle((x, floor - 6, x + 2, floor - 3), fill=accent[2])
            d.point((x, floor - 6), fill=glow)
        d.rectangle((2, floor - 6, SIDE - 3, floor - 4), fill=accent[0])
    if motif == "flame":
        for x in range(0, w, 3):
            tall = rnd.randint(4, 10)
            for i in range(tall):
                y = floor - 9 - i if not boot else floor - 9 - i
                if 5 < y < floor:
                    px[min(w - 1, x + (i % 2)), y] = pick(accent, 1 - i / tall)
        for _ in range(10):
            px[rnd.randrange(w), rnd.randrange(6, floor - 1)] = glow
    elif motif == "crystal":
        for _ in range(9):
            cx, cy, r = rnd.randrange(2, w - 2), rnd.randrange(8, floor - 4), rnd.randint(1, 3)
            d.polygon([(cx, cy - r - 1), (cx + r, cy), (cx, cy + r + 1), (cx - r, cy)], fill=accent[1], outline=accent[3])
        for _ in range(8):
            px[rnd.randrange(w), rnd.randrange(6, floor - 1)] = glow
    elif motif == "ornament":
        for side in range(4):
            x0 = side * SIDE
            d.line((x0 + 2, 7, x0 + SIDE - 3, 7), fill=accent[2])
            d.arc((x0 + 3, 8, x0 + SIDE - 4, 16), 0, 180, fill=accent[3])
            d.rectangle((x0 + SIDE // 2 - 1, 9, x0 + SIDE // 2, 10), fill=(220, 40, 60, 255))
    elif motif == "crack":
        for _ in range(7):
            x, y = rnd.randrange(w), 6
            while y < floor - 1:
                px[x % w, y] = pick(accent, rnd.random())
                x += rnd.choice((-1, 0, 0, 1))
                y += 1
                if rnd.random() < 0.12:
                    break
    elif motif == "aurora":
        for x in range(w):
            for band, colour in ((0.0, 0.2), (2.1, 0.75)):
                y = int(9 + (floor - 16) * (0.5 + 0.42 * math.sin(x / 5.0 + band)))
                for i in range(4):
                    if 5 < y + i < floor:
                        px[x, y + i] = pick(accent, colour + i * 0.06)
        for _ in range(9):
            px[rnd.randrange(w), rnd.randrange(6, floor - 1)] = glow
    elif motif == "petal":
        for _ in range(12):
            cx, cy = rnd.randrange(2, w - 2), rnd.randrange(8, floor - 3)
            for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)):
                px[cx + dx, cy + dy] = pick(accent, 0.3 + rnd.random() * 0.5)
            px[cx, cy] = (255, 226, 120, 255)
    elif motif == "star":
        for _ in range(26):
            px[rnd.randrange(w), rnd.randrange(6, floor - 1)] = pick(accent, rnd.random())
        for _ in range(5):
            cx, cy = rnd.randrange(2, w - 2), rnd.randrange(8, floor - 3)
            for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)):
                px[cx + dx, cy + dy] = accent[1]
            px[cx, cy] = glow
    elif motif == "bolt":
        for side in range(4):   # a lightning bolt down every side
            x0 = side * SIDE + SIDE // 2
            points = [(x0 + 2, 6), (x0 - 1, 11), (x0 + 1, 11), (x0 - 2, floor - 3)]
            d.line(points, fill=glow, width=1)
            d.line([(x + 1, y) for x, y in points], fill=(200, 255, 250, 255), width=1)
        for _ in range(6):
            px[rnd.randrange(w), rnd.randrange(6, floor - 1)] = glow
    elif motif == "rainbow":
        colours = [(255, 74, 90, 255), (255, 154, 42, 255), (255, 216, 58, 255), (58, 224, 122, 255),
                   (90, 200, 255, 255), (154, 92, 255, 255)]
        top, bottom = 6, floor - 2
        for y in range(top, bottom):
            for x in range(w):
                px[x, y] = colours[min(5, (y - top) * 6 // max(1, bottom - top))]
        for x in range(0, w, SIDE):
            d.line((x, top, x, bottom - 1), fill=base[0])
    elif motif == "circuit":
        for side in range(4):
            x0 = side * SIDE
            d.line((x0 + 3, 7, x0 + 3, floor - 4), fill=accent[0])
            d.line((x0 + 3, 12, x0 + SIDE - 4, 12, x0 + SIDE - 4, floor - 6), fill=accent[1])
            d.rectangle((x0 + SIDE - 5, floor - 7, x0 + SIDE - 3, floor - 5), fill=accent[2])
            px[x0 + 3, 7] = glow
            px[x0 + 3, floor - 4] = glow
    elif motif == "leaf":
        for _ in range(8):
            cx, cy = rnd.randrange(3, w - 3), rnd.randrange(8, floor - 4)
            d.polygon([(cx - 2, cy + 1), (cx, cy - 2), (cx + 2, cy + 1), (cx, cy + 3)], fill=pick(accent, rnd.random() * 0.6))
            d.line((cx, cy - 1, cx, cy + 2), fill=accent[3])
    elif motif == "feather":
        for side in range(4):
            x0 = side * SIDE
            for i in range(3):
                y = 8 + i * 5
                if y + 4 < floor:
                    d.arc((x0 + 2, y, x0 + SIDE - 3, y + 6), 200, 340, fill=accent[i % 2])
        for _ in range(8):
            px[rnd.randrange(w), rnd.randrange(6, floor - 1)] = glow
    return image


def layer(theme, boot):
    """The 256x128 armour picture with one glove or boot painted where the arm or leg is."""
    height = BOOT_H if boot else GLOVE_H
    sides = wrap(theme, height, boot, seed=(31 if boot else 17) + len(theme))
    image = Image.new("RGBA", (64 * Z, 32 * Z), (0, 0, 0, 0))
    left = 0 if boot else 40 * Z  # legs start at x=0, arms at x=40 (sides: outer, front, inner, back)
    image.paste(sides, (left, 32 * Z - height))
    sole = Image.new("RGBA", (SIDE, SIDE), THEMES[theme][0][0] if boot else THEMES[theme][1][1])
    image.paste(sole, (left + 2 * SIDE, 16 * Z))  # the underside of the foot or the fist
    return image


def icon(theme, boot):
    """A 32x32 shop icon: a fist or a boot filled with the same drawing."""
    art = wrap(theme, 32, boot, seed=5 + len(theme)).crop((SIDE, 0, 2 * SIDE, 32)).resize((32, 32), Image.NEAREST)
    mask = Image.new("L", (32, 32), 0)
    d = ImageDraw.Draw(mask)
    if boot:
        d.polygon([(9, 3), (20, 3), (20, 18), (29, 22), (29, 29), (9, 29)], fill=255)
    else:
        d.rounded_rectangle((7, 2, 24, 29), radius=5, fill=255)
        d.rounded_rectangle((22, 12, 28, 22), radius=3, fill=255)  # the thumb
    out = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    out.paste(art, (0, 0), mask)
    edge = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    alpha = out.split()[3].load()
    ep = edge.load()
    for y in range(32):
        for x in range(32):
            if not alpha[x, y] and any(0 <= x + dx < 32 and 0 <= y + dy < 32 and alpha[x + dx, y + dy]
                                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                ep[x, y] = (20, 14, 10, 255)
    edge.alpha_composite(out)
    return edge


def names():
    """(model name, theme, is a boot) for every glove and boot; names follow the Cosmetic enum."""
    return [(("buty_" if boot else "rekawice_") + theme, theme, boot) for boot in (False, True) for theme in THEMES]


def build(kit):
    for name, theme, boot in names():
        kit.save(layer(theme, boot), "textures", "entity", "equipment", "humanoid", "kosmetyki", name + ".png")
        kit.write_json({"layers": {"humanoid": [{"texture": "mchosting:kosmetyki/" + name}]}},
                       "equipment", "kosmetyki", name + ".json")
    # The items' own models (what the inventory and the shop show) are the 3D pairs of toys.py.


def preview(path, u=14):
    """Each theme's gloves and boots on a plain mannequin seen from the front."""
    font = __import__("PIL.ImageFont", fromlist=["x"]).truetype(
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    cell_w, cell_h = 400, 560
    sheet = Image.new("RGBA", (cell_w * len(THEMES), cell_h), (24, 26, 34, 255))
    d = ImageDraw.Draw(sheet)
    for i, theme in enumerate(THEMES):
        x0 = i * cell_w
        d.rounded_rectangle((x0 + 8, 8, x0 + cell_w - 8, cell_h - 8), radius=14, fill=(36, 39, 50, 255))
        cx, top = x0 + cell_w // 2, 40
        grey, dark, legs = (150, 152, 160, 255), (112, 116, 128, 255), (92, 96, 108, 255)
        d.rectangle((cx - 4 * u, top, cx + 4 * u, top + 8 * u), fill=grey)
        d.rectangle((cx - 4 * u, top + 8 * u, cx + 4 * u, top + 20 * u), fill=dark)
        d.rectangle((cx - 8 * u, top + 8 * u, cx - 4 * u - 1, top + 20 * u), fill=grey)
        d.rectangle((cx + 4 * u + 1, top + 8 * u, cx + 8 * u, top + 20 * u), fill=grey)
        d.rectangle((cx - 4 * u, top + 20 * u, cx - 1, top + 32 * u), fill=legs)
        d.rectangle((cx + 1, top + 20 * u, cx + 4 * u, top + 32 * u), fill=legs)
        for boot in (False, True):
            height = BOOT_H if boot else GLOVE_H
            front = wrap(theme, height, boot, seed=(31 if boot else 17) + len(theme)).crop((SIDE, 0, 2 * SIDE, height))
            # Armour is drawn one pixel larger than the body on every side.
            w, h = int(6 * u), int((height / Z + 1) * u)
            big = front.resize((w, h), Image.NEAREST)
            bottom = top + (32 if boot else 20) * u + u
            for side in (-1, 1):
                mid = cx + side * (2 if boot else 6) * u
                sheet.alpha_composite(big if side == 1 else big.transpose(Image.FLIP_LEFT_RIGHT),
                                      (int(mid - w / 2), bottom - h))
        d = ImageDraw.Draw(sheet)
        label = THEMES[theme][4] + ": rękawice i buty"
        d.text((cx - font.getlength(label) / 2, cell_h - 44), label, font=font, fill=(255, 255, 255, 255))
        for j, boot in enumerate((False, True)):
            sheet.alpha_composite(icon(theme, boot).resize((64, 64), Image.NEAREST), (x0 + 24, 30 + j * 76))
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    sheet.save(path)


if __name__ == "__main__":
    preview(sys.argv[1] if len(sys.argv) > 1 else "wearables-preview.png")
