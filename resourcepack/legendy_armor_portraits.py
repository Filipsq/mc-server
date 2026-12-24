"""Pictures of the armour sets for the painted windows (legendy_gui_armor.py): somebody wears them in the land they come from.

A set is put together from the models of the pack, as the stand on the square shows it (legendy_armor_icons.stands). So the
pictures are those of the real armour; after a change of its models only the windows have to be built again.

Preview: python3 legendy_armor_portraits.py <folder>
"""
import json
import os
import re
import sys
from collections import namedtuple

import numpy as np
from PIL import Image, ImageFilter

import cores
import legendy_figures as figures
import legendy_gui as G
import legendy_gui_look as L
import legendy_maps as maps
import render3d
from legendy_gui_bestiary import SOURCE, TONES
from legendy_scenes import block, glow, lay

Set = namedtuple("Set", "id zone title style color parts")
STANDS = "mchosting:item/legendy/zbrojmistrz/stojak/"
# The pieces of a set that belong to each of its four parts; not every set has all of them.
PIECES = {"head": ("head",), "chest": ("front", "back", "arm_r", "arm_l", "tails", "ribbon", "ends", "cape", "heart"), "legs": ("legs",),
          "feet": ("feet",)}
BUST, WHOLE = (138, 138), (210, 282)        # pixels of the two pictures, four for one of the menu
YAW, PITCH = 205, 8                         # the models look away from the viewer until they are turned around
DEEP = "#0E1730"                            # what the lower end of a picture fades into, under the words


def _sets():
    """The sets as the plugin has them, in the order of ArmorSet.java."""
    with open(os.path.join(SOURCE, "combat", "ArmorSet.java"), encoding="utf-8") as f:
        code = f.read()
    text = r'\s*"([^"]*)"'
    found = re.findall(rf'^    ([A-Z]+)\(\s*(\d+),{text},{text},\s*0x([0-9A-F]{{6}}),.*?,{text},{text},{text},{text}\)', code, re.M | re.S)
    assert len(found) == len(re.findall(r"^    [A-Z]+\($", code, re.M)), "ArmorSet.java looks different now"
    return [Set(name.lower(), int(zone), title, style, "#" + color, parts) for name, zone, title, style, color, *parts in found]


SETS = _sets()


# ---- who wears it ---------------------------------------------------------------------------------------------------------


def _box(x, y, z, w, h, d, color):
    """The sides of a box around the point (x, y, z)."""
    return block(x - w / 2, y - h / 2, z - d / 2, w, h, d, color)


def hero():
    """A plain figure of our own, as large as a player; the armour hides most of it."""
    skin, hair, cloth = "#D9A06E", "#4A2E1C", "#2A3350"
    faces = _box(0, 28, 0, 8, 8, 8, skin)
    for y, z, h, d in ((31.1, .3, 2.2, 8), (29.4, 1.6, 3.4, 5.2), (30.3, -3.95, 1.2, .5)):
        faces += _box(0, y, z, 8.3, h, d, hair)
    for side in (-1, 1):
        faces += _box(2 * side, 27.6, -4.03, 2, 1.1, .1, "#F6F8FF") + _box(1.55 * side, 27.6, -4.08, 1.05, 1.1, .1, "#3A6FD8")
        faces += _box(2 * side, 28.7, -4.05, 2.2, .5, .12, hair)
        faces += _box(6 * side, 18, 0, 4, 12, 4, cloth) + _box(1.95 * side, 6, 0, 3.9, 12, 4, "#222A44")
    faces += _box(0, 26.3, -4.05, 1.6, .9, .3, "#C98D5E") + _box(0, 25, -4.03, 2.6, .5, .1, "#9A5A3E")
    return faces + _box(0, 18, 0, 8, 12, 4, cloth)


def _piece(name):
    """A model of the stand at its place: 0 is the ground, one unit is a pixel of the figure."""
    path = render3d.asset(STANDS + name, "models", ".json")
    if not os.path.exists(path):
        return []
    with open(path, encoding="utf-8") as f:
        place = json.load(f)["display"]["fixed"]
    return figures.moved(render3d.faces_of(render3d.load_model(STANDS + name), (-8, -8, -8)), at=place["translation"], size=place["scale"][0])


def worn(name, parts=tuple(PIECES)):
    """These parts of a set, on nobody."""
    return [face for part in parts for piece in PIECES[part] for face in _piece(f"{name}_{piece}")]


# ---- the pictures ---------------------------------------------------------------------------------------------------------


def _behind(land, armor, size, corner, wide, blur):
    """A piece of the region's map, out of focus: ``wide`` of its pixels from the point ``corner``."""
    w, h = size
    x, y = corner
    part = land.crop((x, y, x + wide, y + round(wide * h / w))).resize(size, Image.LANCZOS).filter(ImageFilter.GaussianBlur(blur))
    return Image.blend(part, Image.new("RGBA", size, G.rgb(L.mix(TONES[armor.zone][0], "#0A1020", .5))), .28)


def _faded(picture, start, end):
    """The lower part gets dark between these shares of the height."""
    y = np.linspace(0, 1, picture.height)
    fade = np.clip((y - start) / (end - start), 0, 1) * 240
    dark = Image.new("RGBA", picture.size, G.rgb(DEEP))
    dark.putalpha(Image.fromarray(np.repeat(fade[:, None], picture.width, 1).astype(np.uint8), "L"))
    picture.alpha_composite(dark)
    return picture


def _bust(armor, land):
    """Head and shoulders, for a tile."""
    w, h = BUST
    picture = _behind(land, armor, BUST, (444, 40), 190, 1.6)
    glow(picture, w / 2, h * .4, w * .62, TONES[armor.zone][1], 185)
    faces = hero() + worn(armor.id, ("head", "chest"))
    view, unit = figures.looking(YAW, PITCH), 3.8
    middle = (view @ np.array([0, 25, 0]))[0]
    top = figures.bounds(faces, view)[1][1]
    who = figures.draw(faces, view, unit, (w / 2 - middle * unit, 8 + top * unit), w, h, 1.18)
    picture.alpha_composite(figures.outlined(who, 2))
    return _faded(picture, .54, .74)


def _whole(armor, land):
    """The whole set, for its own window."""
    w, h = WHOLE
    picture = _behind(land, armor, WHOLE, (432, 10), w, 1.9)
    glow(picture, w / 2, h * .4, w * .56, TONES[armor.zone][1], 185)
    glow(picture, w / 2 + 4, 211, 76, "#04060E", 230, .34)
    who = figures.figure(hero() + worn(armor.id), 202, 198, YAW, PITCH, 2, 1.18)
    lay(picture, who, w / 2 - who.width / 2, 216 - who.height)
    return _faded(picture, .73, .82)


def _both(armor):
    land = maps.scene(armor.zone, lord=False).convert("RGBA")
    return _bust(armor, land), _whole(armor, land)


def pictures():
    """(bust, whole) of every set."""
    return cores.each(_both, SETS)


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for armor, (small, large) in zip(SETS, pictures()):
        small.save(os.path.join(folder, armor.id + "_bust.png"))
        large.save(os.path.join(folder, armor.id + "_whole.png"))
