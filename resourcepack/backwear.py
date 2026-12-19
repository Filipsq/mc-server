"""Things for the back (kosmetyki): the technical prototypes of every way of putting one on.

1. Native wings (`wings` equipment layer): the game draws them itself where an elytra would be,
   so they sit on the body exactly, fold when standing and spread when sneaking. One wing is a
   10x20 plate; we paint it at 40x80. Used for wings ("skrzydla_feniksa") and for a two-part cloak
   ("plaszcz_zorzy"). Both wings show the same picture, so the pictures are left-right symmetric.
2. A cape drawn at 40x64 and shown as a 3D item that the plugin keeps behind the back
   ("peleryna_zorzy_polarnej"), like the older capes.
3. A backpack: a 3D model the plugin keeps on the back, stiff ("plecak_lisek").

`build(kit)` writes the pack files (kit is the generator module). Run on its own for a preview:
    python3 backwear.py out.png
Our own drawings and models.
"""

import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw

import capes2
import headwear
import wearables

Z = 4  # texture pixels per pixel of the game's 64x32 elytra picture
WING_W, WING_H = 10 * Z, 20 * Z


def phoenix_wing():
    """Rows of flame feathers, dark red at the shoulder to bright yellow at the tip."""
    rnd = random.Random(41)
    out = np.zeros((WING_H, WING_W, 4), dtype=np.uint8)
    stops = [(0, "#5c0a08"), (0.3, "#c0260c"), (0.55, "#ff6e10"), (0.8, "#ffc030"), (1, "#fff2a0")]
    row_h, feather = 9, 8
    mid = (WING_W - 1) / 2

    def half_width(y):
        t = y / (WING_H - 1)
        return mid * min(1.0, 0.72 + 1.6 * t) * (1 - max(0.0, (t - 0.22) / 0.78) ** 1.7) + 0.5

    for y in range(WING_H):
        for x in range(WING_W):
            row = y // row_h
            fx = (x + (row % 2) * feather // 2) % feather - (feather - 1) / 2
            fy = y - row * row_h
            if fy >= row_h - abs(fx) * 1.25:  # past this feather's pointed end: the row below shows
                row += 1
                fx = (x + (row % 2) * feather // 2) % feather - (feather - 1) / 2
                fy = y - row * row_h
            tip = (row + 1) * row_h - abs(fx) * 1.25
            if abs(x - mid) > half_width(min(WING_H - 1, row * row_h + 2)):
                continue
            t = min(1.0, max(0.0, (y + 6) / WING_H))
            color = capes2.gradient(stops, np.array([t]))[0]
            shade = 0.62 + 0.4 * min(1.0, (fy + row_h * 0.4) / row_h)  # in the shadow of the row above
            if abs(fx) < 0.6:
                shade += 0.16  # the shaft
            if tip - y < 1.6:
                color = color * 0.4 + capes2.rgb("#fff6b8") * 0.6  # the glowing rim of the feather
            if rnd.random() < 0.02:
                color = capes2.rgb("#ffffd8")
            out[y, x, :3] = np.clip(color * shade, 0, 255)
            out[y, x, 3] = 255
    alpha = out[..., 3] > 0
    edge = alpha & ~(np.roll(alpha, 1, 1) & np.roll(alpha, -1, 1) & np.roll(alpha, -1, 0))
    out[edge, :3] = (out[edge, :3] * 0.45).astype(np.uint8)
    image = Image.fromarray(out, "RGBA")
    d = ImageDraw.Draw(image)
    d.rectangle((3, 0, WING_W - 4, 4), fill=(240, 184, 42, 255), outline=(90, 52, 0, 255))  # the golden shoulder
    d.line((5, 1, WING_W - 6, 1), fill=(255, 240, 160, 255))
    d.rectangle((WING_W // 2 - 2, 1, WING_W // 2 + 1, 3), fill=(255, 90, 40, 255), outline=(120, 20, 8, 255))
    return image


def cloak_wing():
    return capes2.draw("zorza_polarna", 0, WING_H)


WINGS = {"skrzydla_feniksa": phoenix_wing, "plaszcz_zorzy": cloak_wing}


def wings_texture(face):
    """The elytra picture: the wing's outer and inner face (box 10x20x2 at 22,0 of 64x32)."""
    image = Image.new("RGBA", (64 * Z, 32 * Z), (0, 0, 0, 0))
    image.paste(face, (24 * Z, 2 * Z))
    image.paste(face.transpose(Image.FLIP_LEFT_RIGHT), (36 * Z, 2 * Z))
    return image


def wings_icon(face):
    """Shop icon: both wings side by side."""
    half = face.resize((16, 32), Image.NEAREST)
    icon = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    icon.paste(half, (0, 0))
    icon.paste(half.transpose(Image.FLIP_LEFT_RIGHT), (16, 0))
    return icon


# ---- the backpack, in the same coordinates as headwear.py: one unit is one pixel of the skin, the
# body is x 4..12, the shoulders are at y=4 and the back is the plane z=10 (behind is +z).

def pack_textures(kit):
    n = kit.noise_texture
    return {
        "leather": n("#9a5a2a", "#7a421a", 301, light="#b87440"),
        "leather_dark": n("#6a3a16", "#4e280c", 302),
        "leather_light": n("#c08a50", "#a06c38", 303, light="#d8a468"),
        "gold": n("#f0b82a", "#c08a18", 304, light="#ffe066"),
        "fox": n("#f08a2a", "#d06c18", 305, light="#ffae50"),
        "white": n("#f8f4ec", "#dcd4c4", 306),
        "black": n("#1c1c22", "#0e0e12", 307),
    }


def pack_elements(kit):
    el, both = kit.element, headwear.both
    parts = [
        el([4.6, -6.5, 10], [11.4, 2.5, 13.6], "#leather"),              # the bag
        el([4.4, 0.6, 10], [11.6, 3, 14], "#leather_dark"),              # the lid
        el([5.6, -5.8, 13.6], [10.4, -2, 14.8], "#leather_light"),       # the front pocket
        el([5.4, -2.6, 13.6], [10.6, -1.6, 15], "#leather_dark"),        # and its flap
        el([7.4, -3.2, 15], [8.6, -2, 15.3], "#gold"),
        el([7.5, -1, 14], [8.5, 3.05, 14.3], "#leather_light"),          # the strap that closes the lid
        el([7.2, 0, 14.3], [8.8, 1.2, 14.6], "#gold"),
        el([5.6, -7, 10.4], [10.4, -6.5, 13.2], "#leather_dark"),        # the bottom
        el([5.3, 3, 12.4], [10.7, 7.2, 16.2], "#fox"),                   # the fox: its head looks back
        el([7, 3.2, 16.2], [9, 4.8, 17.4], "#white"),                    # snout
        el([7.6, 4.3, 17.4], [8.4, 4.9, 17.7], "#black"),                # nose
    ]
    for e in (
        el([3.8, -6, 10.6], [4.6, -2.5, 13], "#leather_light"),          # side pockets
        el([5, 2.4, 9.9], [6.2, 4.1, 10.2], "#leather_dark"),            # where the straps start
        el([5.3, 3, 16.2], [7, 4.6, 16.4], "#white"),                    # cheeks
        el([6.1, 5.2, 16.2], [6.9, 6, 16.4], "#black"),                  # eyes
        el([5.4, 7.2, 13.4], [7, 8.6, 14.6], "#fox"),                    # ears with dark tips
        el([5.7, 8.6, 13.5], [6.7, 9.5, 14.5], "#black"),
        el([5.8, 7.3, 14.6], [6.6, 8.3, 14.7], "#white"),
        el([5.7, 2.5, 14], [6.9, 3.3, 14.9], "#fox"),                    # paws on the lid
    ):
        parts += both(e)
    parts += [el([11.4, -5.4, 11], [13.4, -3.4, 13], "#fox"), el([13.4, -5, 11.3], [14.6, -3.8, 12.7], "#white")]  # tail
    return parts


SKIN_PIXEL = 0.9  # model units per skin pixel: the player is 32 pixels and 1.8 blocks tall


def to_model(e):
    """The same box in the model the plugin shows: top of the model (y=16) is the shoulder line,
    the back of the body is z=9 and behind the player is -z (see Wearers.rideBack)."""
    f, t = e["from"], e["to"]
    x0, x1 = (round(8 + (v - 8) * SKIN_PIXEL, 3) for v in (f[0], t[0]))
    y0, y1 = (round(16 + (v - 4) * SKIN_PIXEL, 3) for v in (f[1], t[1]))
    z0, z1 = (round(9 - (v - 10) * SKIN_PIXEL, 3) for v in (t[2], f[2]))
    out = dict(e, **{"from": [x0, y0, z0], "to": [x1, y1, z1]})
    faces = dict(e["faces"])
    if "north" in faces and "south" in faces:
        faces["north"], faces["south"] = faces["south"], faces["north"]
    out["faces"] = faces
    return out


PACK_DISPLAY = {
    "gui": {"rotation": [20, 215, 0], "translation": [0, -4.5, 0], "scale": [0.85, 0.85, 0.85]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def flat_item(kit, name, icon):
    kit.save(icon, "textures", "item", "kosmetyki", name + ".png")
    tex = "mchosting:item/kosmetyki/" + name
    kit.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": tex}},
                   "models", "item", "kosmetyki", name + ".json")
    kit.write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + ".json")


def build(kit):
    gloves = [name for name, _, boot in wearables.names() if not boot]
    for name, draw in WINGS.items():
        face = draw()
        kit.save(wings_texture(face), "textures", "entity", "equipment", "wings", "kosmetyki", name + ".png")
        layer = [{"texture": "mchosting:kosmetyki/" + name}]
        kit.write_json({"layers": {"wings": layer}}, "equipment", "kosmetyki", name + ".json")
        for glove in gloves:  # one chest item can show gloves and wings: a ready pair for each
            kit.write_json({"layers": {"humanoid": [{"texture": "mchosting:kosmetyki/" + glove}], "wings": layer}},
                           "equipment", "kosmetyki", "zestaw", f"{glove}__{name}.json")
        flat_item(kit, name, wings_icon(face))
    # The 40x64 cape as a 3D item, built like the older capes (square picture, cape in the middle).
    art = capes2.draw("zorza_polarna")
    square = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    square.paste(art, (12, 0))
    name = "peleryna_zorzy_polarnej"
    kit.save(square, "textures", "item", "kosmetyki", name + ".png")
    tex = "mchosting:item/kosmetyki/" + name
    kit.write_json({"textures": {"layer0": tex, "particle": tex}, "gui_light": "front", "display": kit.CAPE_DISPLAY,
                    "elements": kit.voxels(square, 0.5, 10)},
                   "models", "item", "kosmetyki", name + ".json", compact=True)
    kit.write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + ".json")
    tex = pack_textures(kit)
    elements = pack_elements(kit)
    kit.pet_model("plecak_lisek", {k: tex[k] for k in headwear.used(elements)}, [to_model(e) for e in elements],
                  display=PACK_DISPLAY)


# ---- preview ----

def figure(kit):
    """A plain grey player in the coordinates of headwear.py, whole."""
    el = kit.element
    return [el([4, 4, 4], [12, 12, 12], "#skin"), el([4, -8, 6], [12, 4, 10], "#shirt"),
            el([0, -8, 6], [4, 4, 10], "#skin2"), el([12, -8, 6], [16, 4, 10], "#skin2"),
            el([4, -20, 6], [7.95, -8, 10], "#legs"), el([8.05, -20, 6], [12, -8, 10], "#legs")]


def back_view(u):
    """The same figure flat, seen from behind; returns (image, x of the middle, y of the shoulders)."""
    image = Image.new("RGBA", (34 * u, 40 * u), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    cx, top = 17 * u, 2 * u
    grey, dark, legs = (150, 152, 160, 255), (104, 108, 120, 255), (88, 92, 104, 255)
    d.rectangle((cx - 4 * u, top, cx + 4 * u, top + 8 * u), fill=grey)
    d.rectangle((cx - 4 * u, top + 8 * u, cx + 4 * u, top + 20 * u), fill=dark)
    d.rectangle((cx - 8 * u, top + 8 * u, cx - 4 * u - 1, top + 20 * u), fill=grey)
    d.rectangle((cx + 4 * u + 1, top + 8 * u, cx + 8 * u, top + 20 * u), fill=grey)
    d.rectangle((cx - 4 * u, top + 20 * u, cx - 1, top + 32 * u), fill=legs)
    d.rectangle((cx + 1, top + 20 * u, cx + 4 * u, top + 32 * u), fill=legs)
    return image, cx, top + 8 * u


def folded(face, u, angle=9):
    """Both wings as the game hangs them on a standing player: tops together, a little apart below."""
    big = face.resize((10 * u, 20 * u), Image.NEAREST)
    out = Image.new("RGBA", (34 * u, 26 * u), (0, 0, 0, 0))
    for side in (-1, 1):
        wing = Image.new("RGBA", out.size, (0, 0, 0, 0))
        img = big if side == 1 else big.transpose(Image.FLIP_LEFT_RIGHT)
        x = 17 * u if side == 1 else 17 * u - big.width
        wing.paste(img, (x, 2 * u))
        out.alpha_composite(wing.rotate(-side * angle, center=(17 * u, 2 * u), resample=Image.NEAREST))
    return out


def preview(kit, path, u=10):
    cells = []
    body, cx, shoulders = back_view(u)
    cape = body.copy()
    art = capes2.draw("zorza_polarna").resize((10 * u, 16 * u), Image.NEAREST)
    cape.alpha_composite(art, (cx - 5 * u, shoulders))
    cells.append(("Peleryna Zorzy Polarnej", "wariant A: doczepiana, 40×64", cape))
    for name, label, note in (("plaszcz_zorzy", "Płaszcz Zorzy", "wariant B: natywny, dwie poły"),
                              ("skrzydla_feniksa", "Skrzydła Feniksa", "natywne, złożone na plecach")):
        pic = body.copy()
        pic.alpha_composite(folded(WINGS[name](), u), (0, shoulders - 2 * u))
        cells.append((label, note, pic))
    tex = pack_textures(kit)
    colors = {"#" + k: tuple(round(sum(p[i] for p in image.convert("RGB").get_flattened_data()) / 256) for i in range(3))
              for k, image in tex.items()}
    colors.update({"#skin": (150, 152, 160), "#skin2": (134, 136, 144), "#shirt": (104, 108, 120), "#legs": (88, 92, 104)})
    lights = dict(headwear.FACES)
    headwear.FACES["south"], headwear.FACES["north"] = (lights["south"][0], 0.9), (lights["north"][0], 0.6)
    pack = headwear.render(figure(kit) + pack_elements(kit), colors, unit=u, yaw=180 + 32, pitch=14)
    headwear.FACES.update(lights)
    cells.append(("Plecak z liskiem", "model 3D doczepiany do pleców", pack))
    cell_w, cell_h = 34 * u + 40, 40 * u + 110
    sheet = Image.new("RGBA", (cell_w * len(cells), cell_h), (24, 26, 34, 255))
    d = ImageDraw.Draw(sheet)
    for i, (label, note, pic) in enumerate(cells):
        x = i * cell_w
        d.rounded_rectangle((x + 8, 8, x + cell_w - 8, cell_h - 8), radius=14, fill=(36, 39, 50, 255))
        sheet.alpha_composite(pic, (x + (cell_w - pic.width) // 2, 20 + (40 * u - pic.height) // 2))
        for text, size, dy, fill in ((label, 22, 84, (255, 255, 255, 255)), (note, 16, 52, (170, 178, 196, 255))):
            f = kit.font(size)
            d.text((x + (cell_w - f.getlength(text)) / 2, cell_h - dy), text, font=f, fill=fill)
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    sheet.save(path)


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    preview(generator, sys.argv[1] if len(sys.argv) > 1 else "backwear-preview.png")
