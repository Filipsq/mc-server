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
    "ogniste": (ramp("#2a0806", "#4a100a", "#7a1c0c", "#a82c10"), ramp("#c83a08", "#f06a10", "#ffa820", "#ffe070"),
                (255, 240, 170, 255), "flame", "Ogniste"),
    "lodowe": (ramp("#0c2848", "#144a7a", "#2070a8", "#3a98cc"), ramp("#58b8e8", "#90d8f8", "#c8f0ff", "#ffffff"),
               (255, 255, 255, 255), "crystal", "Lodowe"),
    "zlote": (ramp("#5a3606", "#8a5a0c", "#b88418", "#dca82a"), ramp("#f0c440", "#ffe070", "#fff2a8", "#fffbe0"),
              (255, 255, 255, 255), "ornament", "Złote"),
    "otchlani": (ramp("#08060e", "#120c1e", "#1e1430", "#2c1e46"), ramp("#6a2ac0", "#9a4af0", "#c880ff", "#f0d0ff"),
                 (230, 190, 255, 255), "crack", "Otchłani"),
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
        kit.save(icon(theme, boot), "textures", "item", "kosmetyki", name + ".png")
        tex = "mchosting:item/kosmetyki/" + name
        kit.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": tex}},
                       "models", "item", "kosmetyki", name + ".json")
        kit.write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + ".json")
    build_hands(kit)


HAND_DISPLAY = {
    # Only the wearer's own first-person view shows it; everywhere else it has no size.
    "firstperson_righthand": {"rotation": [110, 20, 0], "translation": [-1, 3.5, 1], "scale": [1.5, 1.5, 1.5]},
    "firstperson_lefthand": {"rotation": [110, -20, 0], "translation": [-1, 3.5, 1], "scale": [1.5, 1.5, 1.5]},
    **{where: {"scale": [0, 0, 0]} for where in
       ("thirdperson_righthand", "thirdperson_lefthand", "gui", "ground", "fixed", "head")},
}
ARM = 12  # skin pixels of arm the first-person glove covers


def build_hands(kit):
    """The glove as the wearer sees it on their own arm: a long gauntlet (the game does not draw
    armour layers in first person, so the plugin shows this in the empty hand instead)."""
    for name, theme, boot in names():
        if boot:
            continue
        sides = wrap(theme, ARM * Z, False, seed=17 + len(theme))
        kit.save(sides, "textures", "item", "kosmetyki", name + "_dlon.png")
        tex = "mchosting:item/kosmetyki/" + name + "_dlon"
        faces = {}
        # The picture holds the outer, front, inner and back side, each a quarter of its width.
        for i, face in enumerate(("east", "north", "west", "south")):
            faces[face] = {"uv": [i * 4, 0, i * 4 + 4, 16], "texture": "#glove"}
        faces["down"] = {"uv": [5, 14, 7, 15.5], "texture": "#glove"}  # the fist
        faces["up"] = {"uv": [1, 0.2, 3, 1], "texture": "#glove"}
        kit.write_json({"textures": {"glove": tex, "particle": tex}, "display": HAND_DISPLAY,
                        "elements": [{"from": [5.8, 2, 5.8], "to": [10.2, 14, 10.2], "faces": faces}]},
                       "models", "item", "kosmetyki", name + "_dlon.json")
        kit.write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + "_dlon.json")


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
