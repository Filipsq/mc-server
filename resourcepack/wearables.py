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


HD = 8  # texture pixels per pixel of the armour picture in the game's layers (512x256)
BOOT_ROWS = 9  # how many of the leg's 12 rows the boot covers, from the sole up
GLOVE_ROWS = 8  # the same for a glove on the arm, from the fingertips up

# For the game's armour box of a leg or an arm (the picture's sides in the order outer, front, inner,
# back, each seen from outside, then the bottom; the top is hidden in the body): which way to look at the shop's model
# (yaw, pitch as in render3d) and which part of the model's space the face shows.
# The boot's front is the model's -z; the glove hangs from the arm upside down (fingers to the
# ground), with the back of the hand outwards and the thumb to the front.
# The sides are seen a little from above the model, as in the shop, so the tops of horns, flames and
# fingers show on the body too.
TILT = 20
BOOT_VIEWS = {"outer": (-90, TILT), "front": (180, TILT), "inner": (90, TILT), "back": (0, TILT), "bottom": (0, -90)}
GLOVE_VIEWS = {"outer": (180, TILT), "front": (-90, TILT), "inner": (0, TILT), "back": (90, TILT), "bottom": (0, 90)}
BOOT_CORE = ([4.2, 0, 3.2], [11.8, 15.6, 13.8])
GLOVE_CORE = ([3.9, 0, 4.2], [12.1, 15.4, 11.6])


def _view(faces, yaw, pitch, core, size):
    """The model seen straight from one side, cut to the core box, lit from the viewer."""
    import numpy as np
    import render3d
    turn = render3d.rotation("x", pitch) @ render3d.rotation("y", yaw)
    lo_c, hi_c = np.array(core[0], float), np.array(core[1], float)
    pts = np.array([turn @ np.array([(lo_c, hi_c)[(i >> a) & 1][a] for a in range(3)]) for i in range(8)])
    lo, hi = pts.min(0), pts.max(0)
    span = max(hi[0] - lo[0], hi[1] - lo[1])
    mid = (lo + hi) / 2
    fit = (np.array([mid[0] - span / 2, mid[1] - span / 2, 0]), np.array([mid[0] + span / 2, mid[1] + span / 2, 0]))
    light = np.linalg.inv(turn) @ np.array([0.1, 0.45, 0.9])
    old, render3d.LIGHT = render3d.LIGHT, light / np.linalg.norm(light)
    try:
        picture, _ = render3d.render(faces, size=size, yaw=yaw, pitch=pitch, margin=0, fit=fit, oversample=2)
    finally:
        render3d.LIGHT = old
    scale = size / span
    box = (round((lo[0] - fit[0][0]) * scale), round((fit[1][1] - hi[1]) * scale),
           round((hi[0] - fit[0][0]) * scale), round((fit[1][1] - lo[1]) * scale))
    picture = picture.crop(box)
    rgb = picture.convert("RGB").point(lambda v: min(255, int(v * 1.12)))
    rgb.putalpha(picture.split()[3])
    return rgb


def model_faces(kit, theme, boot):
    """The faces of the shop's own model of one glove or boot (toys.py), ready for render3d."""
    import numpy as np
    import render3d
    import toys
    name = ("buty_" if boot else "rekawice_") + theme
    textures = toys.theme_textures(kit, theme, toys.seed_of(name))
    refs = {}
    for key, image in textures.items():
        ref = f"wearables:{name}/{key}"
        render3d._textures[ref] = np.asarray(image.convert("RGBA"))
        refs[key] = ref
    return render3d.faces_of({"textures": refs, "elements": toys.single(kit, theme, boot)})


def _clean(image):
    """No half-transparent pixels: the game draws armour with a cut-out, so they would show as holes."""
    alpha = image.split()[3].point(lambda a: 255 if a >= 110 else 0)
    image.putalpha(alpha)
    return image


def layer(kit, theme, boot):
    """The 512x256 armour picture: the shop's 3D model of the glove or boot seen from all six sides
    and laid on the arm or the leg, so that the body shows the same thing as the shop."""
    side = 4 * HD
    rows = (BOOT_ROWS if boot else GLOVE_ROWS) * HD
    views, core = (BOOT_VIEWS, BOOT_CORE) if boot else (GLOVE_VIEWS, GLOVE_CORE)
    faces = model_faces(kit, theme, boot)
    image = Image.new("RGBA", (64 * HD, 32 * HD), (0, 0, 0, 0))
    left = 0 if boot else 40 * HD  # legs start at x=0, arms at x=40
    for i, face in enumerate(("outer", "front", "inner", "back")):
        picture = _view(faces, *views[face], core, 256)
        if not boot:
            picture = picture.rotate(180)  # the fingers point to the ground
        picture = _clean(picture.resize((side, rows), Image.LANCZOS))
        image.alpha_composite(picture, (left + i * side, 32 * HD - rows))
    picture = _view(faces, *views["bottom"], core, 256)
    image.alpha_composite(_clean(picture.resize((side, side), Image.LANCZOS)), (left + 2 * side, 16 * HD))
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
    import gear3d
    for name, theme, boot in names():
        if name in gear3d.PIECES:
            continue
        kit.save(layer(kit, theme, boot), "textures", "entity", "equipment", "humanoid", "kosmetyki", name + ".png")
        kit.write_json({"layers": {"humanoid": [{"texture": "mchosting:kosmetyki/" + name}]}},
                       "equipment", "kosmetyki", name + ".json")
    # The items' own models (what the inventory and the shop show) are the 3D pairs of toys.py. The ones of gear3d.py have
    # everything from gear3d_pack.py.


def _limb(x0, y0, z0, w, h, d, u0, v0, ref, mirror=False, grow=0.0):
    """A box of the player model with the armour picture's strips on it, the way the game lays them."""
    def rect(u, v, du, dv, flip=False):
        a, b = (u + du, u) if flip else (u, u + du)
        return [a * 16 / 64, v * 16 / 32, b * 16 / 64, (v + dv) * 16 / 32]
    strips = {"outer": rect(u0, v0 + d, d, h, mirror), "front": rect(u0 + d, v0 + d, w, h, mirror),
              "inner": rect(u0 + d + w, v0 + d, d, h, mirror), "back": rect(u0 + 2 * d + w, v0 + d, w, h, mirror),
              "down": rect(u0 + d + w, v0, w, d, mirror)}
    outer, inner = ("west", "east") if mirror else ("east", "west")
    faces = {outer: strips["outer"], "north": strips["front"], inner: strips["inner"], "south": strips["back"],
             "down": strips["down"]}
    return {"from": [x0 - grow, y0 - grow, z0 - grow], "to": [x0 + w + grow, y0 + h + grow, z0 + d + grow],
            "faces": {k: {"uv": uv, "texture": ref} for k, uv in faces.items()}}


def preview(path):
    """Every theme: the shop's models on the left, then a grey mannequin wearing them as the game draws it
    (front, side, back)."""
    import numpy as np
    import generator
    import render3d
    grey = np.zeros((32, 64, 4), np.uint8)
    grey[...] = (128, 132, 142, 255)
    render3d._textures["wearables:skin"] = grey
    body = [_limb(0, 0, -2, 4, 12, 4, 0, 16, "#skin"), _limb(-4, 0, -2, 4, 12, 4, 0, 16, "#skin", True),
            _limb(-4, 12, -2, 8, 12, 4, 16, 16, "#skin"), _limb(4, 12, -2, 4, 12, 4, 40, 16, "#skin"),
            _limb(-8, 12, -2, 4, 12, 4, 40, 16, "#skin", True), _limb(-4, 24, -4, 8, 8, 8, 0, 0, "#skin")]
    cells = []
    for theme in THEMES:
        refs = {"skin": "wearables:skin"}
        for boot in (False, True):
            ref = f"wearables:layer/{theme}/{boot}"
            render3d._textures[ref] = np.asarray(layer(generator, theme, boot))
            refs["boot" if boot else "glove"] = ref
        armour = [_limb(0, 0, -2, 4, 12, 4, 0, 16, "#boot", grow=1), _limb(-4, 0, -2, 4, 12, 4, 0, 16, "#boot", True, 1),
                  _limb(4, 12, -2, 4, 12, 4, 40, 16, "#glove", grow=1),
                  _limb(-8, 12, -2, 4, 12, 4, 40, 16, "#glove", True, 1)]
        faces = render3d.faces_of({"textures": refs, "elements": body + armour})
        fit = (np.array([-13, -3, 0]), np.array([13, 34, 0]))
        row = [render3d.render(faces, 360, yaw, 10, fit=fit)[0] for yaw in (150, 215, 300)]
        shop = []
        for boot in (False, True):
            name = ("buty_" if boot else "rekawice_") + theme
            shop.append(render3d.item(name, size=180, yaw=145)[0])
        cell = Image.new("RGBA", (180 + 3 * 360, 360), (36, 39, 50, 255))
        cell.alpha_composite(shop[0], (0, 0))
        cell.alpha_composite(shop[1], (0, 180))
        for i, picture in enumerate(row):
            cell.alpha_composite(picture, (180 + i * 360, 0))
        font = __import__("PIL.ImageFont", fromlist=["x"]).truetype(
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
        ImageDraw.Draw(cell).text((10, 6), THEMES[theme][4] + ": sklep | w grze", font=font, fill=(255, 255, 255, 255))
        cells.append(cell)
    sheet = Image.new("RGBA", (cells[0].width * 2, cells[0].height * ((len(cells) + 1) // 2)), (24, 26, 34, 255))
    for i, cell in enumerate(cells):
        sheet.alpha_composite(cell, ((i % 2) * cell.width, (i // 2) * cell.height))
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    sheet.save(path)


if __name__ == "__main__":
    preview(sys.argv[1] if len(sys.argv) > 1 else "wearables-preview.png")
