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
import wings3d

Z = 4  # texture pixels per pixel of the game's 64x32 elytra picture
WING_W, WING_H = 10 * Z, 20 * Z


def feather_wing(stops, rim, sparkle, shoulder, seed=41, stars=0.02):
    """Rows of pointed feathers, coloured along `stops` from the shoulder to the tip."""
    rnd = random.Random(seed)
    out = np.zeros((WING_H, WING_W, 4), dtype=np.uint8)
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
                color = color * 0.4 + capes2.rgb(rim) * 0.6  # the glowing rim of the feather
            if rnd.random() < stars:
                color = capes2.rgb(sparkle)
            out[y, x, :3] = np.clip(color * shade, 0, 255)
            out[y, x, 3] = 255
    return finish_wing(out, shoulder)


def finish_wing(out, shoulder):
    """Darkens the outline and puts the clasp on the shoulder: (plate, its edge, its light, gem, gem's edge)."""
    alpha = out[..., 3] > 0
    edge = alpha & ~(np.roll(alpha, 1, 1) & np.roll(alpha, -1, 1) & np.roll(alpha, -1, 0))
    out[edge, :3] = (out[edge, :3] * 0.45).astype(np.uint8)
    image = Image.fromarray(out, "RGBA")
    d = ImageDraw.Draw(image)
    plate, plate_edge, light, gem, gem_edge = (tuple(int(v) for v in capes2.rgb(c)) + (255,) for c in shoulder)
    d.rectangle((3, 0, WING_W - 4, 4), fill=plate, outline=plate_edge)
    d.line((5, 1, WING_W - 6, 1), fill=light)
    d.rectangle((WING_W // 2 - 2, 1, WING_W // 2 + 1, 3), fill=gem, outline=gem_edge)
    return image


GOLD = ("#f0b82a", "#5a3400", "#fff0a0")


def phoenix_wing():
    return feather_wing([(0, "#5c0a08"), (0.3, "#c0260c"), (0.55, "#ff6e10"), (0.8, "#ffc030"), (1, "#fff2a0")],
                        "#fff6b8", "#ffffd8", GOLD + ("#ff5a28", "#781408"))


def grid():
    y, x = np.mgrid[0:WING_H, 0:WING_W].astype(np.float32)
    return x, y, (WING_W - 1) / 2


def paint(color, keep):
    out = np.zeros((WING_H, WING_W, 4), dtype=np.uint8)
    out[..., :3] = np.clip(color, 0, 255)
    out[..., 3] = np.where(keep, 255, 0)
    return out


def bat_wing(skin, bone, glow, shoulder):
    """A leathery wing: finger bones fanning out from the shoulder, the skin scalloped between them."""
    x, y, mid = grid()
    t = y / (WING_H - 1)
    color = capes2.gradient(skin, t) * (0.85 + 0.15 * np.cos((x - mid) / mid * math.pi))[..., None]
    scallop = 7 * np.abs(np.sin((x + 0.5) / WING_W * math.pi * 3))
    keep = (np.abs(x - mid) <= mid * (0.75 + 0.5 * np.minimum(t * 3, 1)) + 0.5) & (y <= WING_H - 2 - scallop)
    for tip in (2, 13, 26, 37):
        along = np.clip((y - 2) / (WING_H - 6), 0, 1)
        line = np.abs(x - (mid + (tip - mid) * along)) <= 0.9
        color[line] = capes2.rgb(bone)
        color[np.abs(x - (mid + (tip - mid) * along) + 1.2) <= 0.5] *= 0.75
    veins = ((x * 3 + y) % 11 == 0) & (y > 10)
    color[veins] = color[veins] * 0.7 + capes2.rgb(glow) * 0.3
    return finish_wing(paint(color, keep), shoulder)


def butterfly_wing(inner, border, spot, shoulder):
    """Two rounded lobes with a dark border, veins and bright spots."""
    x, y, mid = grid()
    upper = ((x - mid) / 19.5) ** 2 + ((y - 24) / 24) ** 2
    lower = ((x - mid) / 15.5) ** 2 + ((y - 58) / 19) ** 2
    r = np.minimum(upper, lower)
    keep = r <= 1
    color = capes2.gradient(inner, np.clip(r, 0, 1))
    color[r > 0.72] = capes2.rgb(border)
    veins = (np.abs(((x - mid) * 2.2 + (y % 40)) % 9) < 0.9) & (r <= 0.72)
    color[veins] = capes2.rgb(border) * 1.3
    for cx, cy in ((6, 10), (33, 10), (4, 26), (35, 26), (10, 42), (29, 42), (8, 66), (31, 66), (19, 74)):
        color[((x - cx) ** 2 + (y - cy) ** 2 <= 2.2) & keep] = capes2.rgb(spot)
    eye = (x - mid) ** 2 + (y - 56) ** 2
    color[(eye <= 30) & keep] = capes2.rgb(spot)
    color[(eye <= 12) & keep] = capes2.rgb(border)
    return finish_wing(paint(color, keep), shoulder)


def crystal_wing(light, mid_tone, dark, glow, shoulder):
    """Long shards of crystal hanging from the shoulder, the longest in the middle."""
    x, y, mid = grid()
    color = np.zeros((WING_H, WING_W, 3), dtype=np.float32)
    keep = np.zeros((WING_H, WING_W), dtype=bool)
    for cx, half, length in ((6, 4.5, 44), (33, 4.5, 46), (13, 5.5, 62), (26, 5.5, 60), (19.5, 6.5, 78)):
        body = (np.abs(x - cx) <= np.minimum(half, (length - y) * 0.55 + 0.5)) & (y <= length) & (y >= 2)
        color[body] = capes2.rgb(mid_tone)
        color[body & (x < cx - half * 0.3)] = capes2.rgb(light)
        color[body & (x > cx + half * 0.35)] = capes2.rgb(dark)
        color[body & (np.abs(x - cx + half * 0.3) < 0.6) & (y > 6)] = capes2.rgb(glow)
        keep |= body
    color = color * (1.05 - 0.25 * (y / WING_H))[..., None]
    return finish_wing(paint(color, keep), shoulder)


def cyber_wing(metal, line, second, shoulder):
    """Plates of dark metal with lines of light, each plate narrower than the one above."""
    x, y, mid = grid()
    plate = (y // 13).astype(int)
    half = mid + 0.5 - plate * 2.6
    inside = y - plate * 13
    keep = (np.abs(x - mid) <= half - np.maximum(0, inside - 9) * 0.9) & (plate < 6)
    color = capes2.gradient(metal, inside / 13) * (0.9 + 0.1 * np.cos((x - mid) / mid * math.pi))[..., None]
    color[(inside == 1) | (np.abs(np.abs(x - mid) - (half - 2)) < 0.6)] = capes2.rgb(line)
    color[(np.abs(x - mid) < 0.6) & (inside > 2) & (inside < 9)] = capes2.rgb(second)
    color[((x - mid).astype(int) % 6 == 3) & (inside == 6)] = capes2.rgb(second)
    return finish_wing(paint(color, keep), shoulder)


SILVER = ("#c8d8e8", "#3a4a5a", "#ffffff")
DARK = ("#3a3048", "#0c0814", "#8a78a8")


def cloak_wing():
    return capes2.draw("zorza_polarna", 0, WING_H)


WINGS = {
    "skrzydla_feniksa": phoenix_wing,
    "plaszcz_zorzy": cloak_wing,
    "skrzydla_zorzy": lambda: feather_wing(
        [(0, "#0a3a5a"), (0.3, "#12a89a"), (0.55, "#3affc0"), (0.8, "#8a7cff"), (1, "#e0c8ff")], "#e8fff8", "#ffffff",
        SILVER + ("#2be0a0", "#0c7a5a"), seed=7),
    "skrzydla_aniola": lambda: feather_wing(
        [(0, "#b8c8dc"), (0.35, "#e4ecf6"), (0.7, "#ffffff"), (1, "#fff4c8")], "#fff8dc", "#ffe890",
        GOLD + ("#8ad0ff", "#1a50b8"), seed=11, stars=0.012),
    "skrzydla_upadlego": lambda: feather_wing(
        [(0, "#08060c"), (0.4, "#1a1424"), (0.75, "#34204c"), (1, "#5a2a6a")], "#c0283a", "#ff5a6a",
        DARK + ("#e02a3a", "#5a0c14"), seed=13, stars=0.015),
    "skrzydla_galaktyki": lambda: feather_wing(
        [(0, "#0a0828"), (0.35, "#2a1c7a"), (0.6, "#7a3ac8"), (0.85, "#ff6ac0"), (1, "#ffd8a0")], "#ffd0f0", "#ffffff",
        SILVER + ("#a070ff", "#3a1c8a"), seed=17, stars=0.06),
    "skrzydla_smoka": lambda: bat_wing([(0, "#7a1c14"), (0.6, "#b8341c"), (1, "#e86a2a")], "#3a0c08", "#ffc040",
                                       GOLD + ("#e83a3a", "#5a0c0c")),
    "skrzydla_nietoperza": lambda: bat_wing([(0, "#1c1826"), (0.6, "#2e2840"), (1, "#48406a")], "#0c0a12", "#b070ff",
                                            DARK + ("#b070ff", "#3a1c6a")),
    "skrzydla_motyla": lambda: butterfly_wing([(0, "#fff0a0"), (0.4, "#ffb03a"), (1, "#f0641c")], "#2a1408", "#ffffff",
                                              GOLD + ("#58ffff", "#0c6a7a")),
    "skrzydla_cyber": lambda: cyber_wing([(0, "#2e3e50"), (1, "#141c26")], "#00f0ff", "#ff3ad0",
                                         ("#202c3a", "#00f0ff", "#a0ffff", "#ff3ad0", "#5a0c48")),
    "skrzydla_krysztalowe": lambda: crystal_wing("#e8ffff", "#6ae0f8", "#1e7acd", "#ffffff",
                                                 SILVER + ("#58ffff", "#0c6a8a")),
}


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


# ---- more backpacks: the same bag in other colours with another friend looking out of it ----

def shade(color, by):
    r, g, b = (int(color[i:i + 2], 16) for i in (1, 3, 5))
    return "#%02x%02x%02x" % tuple(max(0, min(255, round(v * by))) for v in (r, g, b))


PACKS = {
    # name: bag, pocket, metal, head, face (snout, cheeks), dark (eyes, nose), accent, kind
    "plecak_panda": ("#2a2a32", "#f4f0e8", "#c8d0d8", "#f8f4ec", "#f8f4ec", "#1c1c22", "#1c1c22", "panda"),
    "plecak_czarny_kotek": ("#6a3a9a", "#9a62c8", "#f0b82a", "#24222c", "#3a3644", "#5ce06a", "#f08aa8", "cat"),
    "plecak_maly_smok": ("#7a2a22", "#a84a32", "#f0b82a", "#3aa84a", "#8ad86a", "#1c1c22", "#f0d040", "dragon"),
    "plecak_aksolotl": ("#3a8ac8", "#6ab4e8", "#f8f4ec", "#f8a8c8", "#fcc8dc", "#1c1c22", "#d85a8a", "axolotl"),
    "plecak_zabka": ("#c8a83a", "#e8cc5a", "#f8f4ec", "#5ab83a", "#a8e070", "#1c1c22", "#f8f4ec", "frog"),
    "plecak_krolik": ("#e89ab8", "#f8c4d8", "#f8f4ec", "#f8f4ec", "#f8f4ec", "#3a2a32", "#f08aa8", "rabbit"),
    "plecak_duszek": ("#2a3a6a", "#4a62a8", "#a8e8ff", "#e8f6ff", "#e8f6ff", "#1a2444", "#a8e8ff", "ghost"),
}


def friend_textures(kit, name):
    bag, pocket, metal, head, face, dark, accent, _ = PACKS[name]
    n, seed = kit.noise_texture, 400 + 10 * list(PACKS).index(name)
    return {
        "bag": n(bag, shade(bag, 0.78), seed, light=shade(bag, 1.2)),
        "bag_dark": n(shade(bag, 0.68), shade(bag, 0.5), seed + 1),
        "pocket": n(pocket, shade(pocket, 0.82), seed + 2, light=shade(pocket, 1.12)),
        "metal": n(metal, shade(metal, 0.78), seed + 3, light=shade(metal, 1.2)),
        "head": n(head, shade(head, 0.86), seed + 4, light=shade(head, 1.1)),
        "face": n(face, shade(face, 0.9), seed + 5),
        "dark": n(dark, shade(dark, 0.7), seed + 6),
        "accent": n(accent, shade(accent, 0.8), seed + 7, light=shade(accent, 1.15)),
    }


def friend_elements(kit, name):
    el, both, kind = kit.element, headwear.both, PACKS[name][7]
    parts = [
        el([4.6, -6.5, 10], [11.4, 2.5, 13.6], "#bag"),
        el([4.4, 0.6, 10], [11.6, 3, 14], "#bag_dark"),                  # the lid
        el([5.6, -5.8, 13.6], [10.4, -2, 14.8], "#pocket"),
        el([5.4, -2.6, 13.6], [10.6, -1.6, 15], "#bag_dark"),
        el([7.4, -3.2, 15], [8.6, -2, 15.3], "#metal"),
        el([7.5, -1, 14], [8.5, 3.05, 14.3], "#pocket"),
        el([7.2, 0, 14.3], [8.8, 1.2, 14.6], "#metal"),
        el([5.6, -7, 10.4], [10.4, -6.5, 13.2], "#bag_dark"),
    ]
    paired = [
        el([3.8, -6, 10.6], [4.6, -2.5, 13], "#pocket"),                 # side pockets
        el([5, 2.4, 9.9], [6.2, 4.1, 10.2], "#bag_dark"),                # where the straps start
        el([5.7, 2.5, 14], [6.9, 3.3, 14.9], "#head"),                   # paws on the lid
    ]
    eyes = el([6.1, 5.2, 16.2], [6.9, 6, 16.4], "#dark")
    if kind == "frog":                                                    # a wide, low head with eyes on top
        parts += [el([4.9, 3, 12.2], [11.1, 6.2, 16.2], "#head"), el([5.6, 3, 16.2], [10.4, 4.2, 16.5], "#face"),
                  el([6.4, 3.5, 16.5], [9.6, 3.8, 16.6], "#dark")]
        paired += [el([5.2, 6.2, 14.2], [7.2, 7.8, 16.2], "#head"), el([5.5, 6.5, 16.2], [6.9, 7.6, 16.4], "#accent"),
                   el([6, 6.7, 16.4], [6.7, 7.4, 16.5], "#dark")]
        paired[2] = el([5.5, 2.5, 14], [7.1, 3.2, 15.2], "#head")
    elif kind == "ghost":                                                 # round, no ears, a wavy hem
        parts += [el([5.3, 3, 12.4], [10.7, 7.4, 16.2], "#head"), el([5.9, 7.4, 13], [10.1, 8.2, 15.6], "#head"),
                  el([7.3, 3.6, 16.2], [8.7, 4.6, 16.4], "#dark"),
                  el([11.4, -5.4, 11.4], [12.8, -3.6, 12.8], "#accent"), el([12.8, -4.4, 11.7], [13.8, -2.6, 12.5], "#accent")]
        paired += [el([5.9, 5, 16.2], [6.9, 6.4, 16.4], "#dark"), el([5.3, 2.2, 14.9], [6.5, 3, 16.2], "#head")]
        paired[2] = el([4.6, 4, 13.4], [5.3, 5.4, 15], "#head")           # small arms at the sides
    else:
        parts += [el([5.3, 3, 12.4], [10.7, 7.2, 16.2], "#head")]
        paired.append(eyes)
    if kind == "panda":
        parts += [el([7, 3.3, 16.2], [9, 4.6, 16.9], "#face"), el([7.6, 4.1, 16.9], [8.4, 4.7, 17.1], "#dark")]
        paired += [el([5.7, 4.6, 16.2], [7.2, 6.4, 16.35], "#accent"),    # the patches round the eyes
                   el([6.2, 5.2, 16.35], [6.8, 5.8, 16.45], "#face"),
                   el([5, 6.6, 13.4], [6.8, 8.4, 14.8], "#accent")]       # round ears
        paired.remove(eyes)
    elif kind == "cat":
        parts += [el([7.2, 3.4, 16.2], [8.8, 4.5, 16.8], "#face"), el([7.7, 4.3, 16.8], [8.3, 4.7, 17], "#accent"),
                  el([11.4, -5.6, 11.4], [12.6, -1, 12.6], "#head"), el([12, -1, 11.4], [13.2, 0.4, 12.6], "#head")]
        paired += [el([5.4, 7.2, 13.4], [7, 8.6, 14.6], "#head"), el([5.7, 8.6, 13.5], [6.7, 9.5, 14.5], "#head"),
                   el([5.8, 7.3, 14.6], [6.6, 8.5, 14.7], "#accent"),
                   el([5.1, 4, 16.2], [6.5, 4.2, 16.3], "#face")]         # whiskers
    elif kind == "dragon":
        parts += [el([6.6, 3.1, 16.2], [9.4, 5.2, 18.2], "#head"), el([6.8, 3.1, 18.2], [9.2, 3.9, 18.4], "#face"),
                  el([7.5, 7.2, 12.8], [8.5, 8, 15.8], "#accent"),        # the crest
                  el([11.4, -5.4, 11], [13.6, -3.6, 12.8], "#head"), el([13.6, -4.8, 11.4], [15, -3.2, 12.4], "#accent")]
        paired += [el([6.8, 4.6, 18.2], [7.4, 5.2, 18.4], "#dark"),       # nostrils
                   el([5.6, 7.2, 13], [6.6, 9, 14], "#accent"),           # horns
                   el([5.2, 8.6, 12.6], [6, 10, 13.4], "#accent"),
                   el([2.2, -1, 11.6], [4.6, 2.6, 12], "#accent"),        # little wings on the bag
                   el([1.2, 0.6, 11.6], [2.2, 3.6, 12], "#head")]
    elif kind == "axolotl":
        parts += [el([6.4, 3.1, 16.2], [9.6, 4.4, 16.8], "#face"), el([7, 3.5, 16.8], [9, 3.75, 16.9], "#dark")]
        for i, (y, reach) in enumerate(((6.4, 2.2), (5.2, 2.8), (4, 2.2))):  # three gills on each side
            paired.append(el([5.3 - reach, y, 13.6 + 0.3 * i], [5.3, y + 0.8, 14.4 + 0.3 * i], "#accent"))
        paired[paired.index(eyes)] = el([5.6, 5, 16.2], [6.3, 5.7, 16.4], "#dark")
    elif kind == "rabbit":
        parts += [el([7.1, 3.3, 16.2], [8.9, 4.6, 16.8], "#face"), el([7.6, 4.3, 16.8], [8.4, 4.8, 17], "#accent"),
                  el([11.4, -5.6, 11.2], [13.2, -3.8, 13], "#head")]      # a round tail
        paired += [el([5.7, 7.2, 13.6], [7.1, 11.6, 14.8], "#head"), el([6, 7.6, 14.8], [6.8, 11, 14.9], "#accent")]
    for e in paired:
        parts += both(e)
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
    # On the player's back the model is turned around, so the bag lies on the back and the friend looks
    # backwards, away from the player; the shift keeps the side that touches the back (z = 10) in place.
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 4], "scale": [1, 1, 1]},
}


def flat_item(kit, name, icon):
    kit.save(icon, "textures", "item", "kosmetyki", name + ".png")
    tex = "mchosting:item/kosmetyki/" + name
    kit.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": tex}},
                   "models", "item", "kosmetyki", name + ".json")
    kit.write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + ".json")


def build(kit):
    import gear3d
    gloves = [name for name, _, boot in wearables.names() if not boot]
    for name, draw in WINGS.items():
        if name in wings3d.WINGS:   # these pairs are 3D models now, not the game's elytra layer
            continue
        face = draw()
        kit.save(wings_texture(face), "textures", "entity", "equipment", "wings", "kosmetyki", name + ".png")
        layer = [{"texture": "mchosting:kosmetyki/" + name}]
        kit.write_json({"layers": {"wings": layer}}, "equipment", "kosmetyki", name + ".json")
        for glove in gloves:  # one chest item can show gloves and wings: a ready pair for each
            kit.write_json({"layers": {"humanoid": [{"texture": "mchosting:kosmetyki/" + glove}], "wings": layer}},
                           "equipment", "kosmetyki", "zestaw", f"{glove}__{name}.json")
        flat_item(kit, name, wings_icon(face))
    # The 40x64 capes as 3D items, built like the older capes (square picture, cape in the middle).
    for name, drawing in capes2.MODELS.items():
        if name in gear3d.PIECES:
            continue
        art = capes2.draw(drawing)
        square = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        square.paste(art, (12, 0))
        if drawing in capes2.ANIMATED:   # a strip of frames; the model is cut from the first one
            strip = Image.new("RGBA", (64, 64 * capes2.FRAMES), (0, 0, 0, 0))
            for frame in range(capes2.FRAMES):
                moving = capes2.draw(drawing, frame)
                assert moving.split()[3].tobytes() == art.split()[3].tobytes(), drawing
                strip.paste(moving, (12, 64 * frame))
            kit.save(strip, "textures", "item", "kosmetyki", name + ".png")
            kit.write_json({"animation": {"frametime": 3, "interpolate": True}},
                           "textures", "item", "kosmetyki", name + ".png.mcmeta")
        else:
            kit.save(square, "textures", "item", "kosmetyki", name + ".png")
        tex = "mchosting:item/kosmetyki/" + name
        kit.write_json({"textures": {"layer0": tex, "particle": tex}, "gui_light": "front",
                        "display": kit.CAPE_DISPLAY, "elements": kit.voxels(square, 0.5, 10)},
                       "models", "item", "kosmetyki", name + ".json", compact=True)
        kit.write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + ".json")
    tex = pack_textures(kit)
    elements = pack_elements(kit)
    kit.pet_model("plecak_lisek", {k: tex[k] for k in headwear.used(elements)}, [to_model(e) for e in elements],
                  display=PACK_DISPLAY)
    for name in PACKS:
        tex, elements = friend_textures(kit, name), friend_elements(kit, name)
        kit.pet_model(name, {k: tex[k] for k in headwear.used(elements)}, [to_model(e) for e in elements],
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
