"""Enemies and eggs for Legendy: a different creature for every region and a different egg for every slot.

Enemy ids are region * 10 + role (Pack.NAMES). The region picks the creature (goblin, mummy, yeti...),
the role picks its gear (shield, bow, staff...). Egg ids are region * 10 + sigil (Atlas.SIGILS):
the region picks the shape and decoration, the sigil picks the pattern on the shell.

Models use the same coordinates as the rest of legendy.py: x and z are centred on the block, y grows
from the feet and the face looks towards +z. All drawings are our own.
"""

import math
import os
import random

import legendy_dunes
import legendy_frost
import legendy_goblins
import legendy_rigs

# Colours added for these models. Older colours (black, steel, gold, ...) come from legendy.bosses().
COLORS = dict(
    c_leaf="6fbf3c", c_lime="a8d83f", c_brown="6e4426", c_sand="e3c27c", c_cream="f3e7cc",
    c_coral="ff7466", c_pink="f6a1c8", c_magma="ff7a16", c_rock="463b45", c_lilac="b98cff",
    c_storm="566684", c_cloud="eef3ff", c_teal="1f9f8f", c_ember="ffc23a", c_white="fbfbff",
    c_shell="f2d9b0",
)
REGIONS = 10
ROLES = 10


def palette(g):
    from PIL import Image
    rng = random.Random(1812)
    for name, value in COLORS.items():
        tile = Image.new("RGB", (16, 16))
        for x in range(16):
            for y in range(16):
                light = rng.uniform(.94, 1.06) + (.16 if y == 0 else -.16 if y == 15 else 0)
                tile.putpixel((x, y), tuple(min(255, int(v * light)) for v in bytes.fromhex(value)))
        g.save(tile, "textures", "item", "legendy", name + ".png")


def _write(g, key, parts, display=None):
    hues = sorted({p["faces"]["up"]["texture"][1:] for p in parts})
    model = {"textures": {h: "mchosting:item/legendy/" + h for h in hues}, "elements": parts}
    if display:
        model["display"] = display
    g.write_json(model, "models", "item", "legendy", key + ".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + key}},
                 "items", "legendy", key + ".json")


class Body:
    """Collects boxes in centred coordinates; pair() mirrors a box to the other side.

    part() names the limb the following boxes belong to, so an enemy can also be written as separate models
    that the game moves on their own: body, head, arm and leg. Arms and legs are split by side.
    """

    def __init__(self):
        self.parts = []
        self.limbs = []
        self.pivots = {}
        self.limb = "body"

    def part(self, name, pivot=None):
        """The following boxes belong to this limb; pivot is the joint (right side) it turns around."""
        self.limb = name
        if pivot:
            self.pivots[name] = pivot

    def box(self, x, y, z, w, h, d, color):
        lo = [8 + x, y, 8 + z]
        hi = [8 + x + w, y + h, 8 + z + d]
        for v in lo + hi:
            assert -16 <= v <= 32, (x, y, z, w, h, d)
        if color.startswith("r_"):
            # Materials shared with the bosses that have a skeleton (legendy_rigs.py).
            faces = legendy_rigs.shaded(color, w, h, d, len(self.parts))
        elif color.startswith("f_"):
            # Pattern textures keep one texel per model unit, so bricks and fur stay the same size on every box.
            def uv(a, b, u0, v0):
                a, b = min(16, max(1, a)), min(16, max(1, b))
                u0, v0 = round(u0 % (16 - a + 1), 2) if a < 16 else 0, round(v0 % (16 - b + 1), 2) if b < 16 else 0
                return [u0, v0, round(u0 + a, 2), round(v0 + b, 2)]
            sizes = {"north": (w, h, x, y), "south": (w, h, x, y), "east": (d, h, z, y), "west": (d, h, z, y),
                     "up": (w, d, x, z), "down": (w, d, x, z)}
            faces = {f: {"texture": "#" + color, "uv": uv(*sizes[f])} for f in sizes}
        else:
            faces = {f: {"texture": "#" + color, "uv": [0, 0, 16, 16]}
                     for f in ("north", "south", "east", "west", "up", "down")}
        self.parts.append({"from": [round(v, 3) for v in lo], "to": [round(v, 3) for v in hi], "faces": faces})
        if color.startswith("r_") and legendy_rigs.MATERIALS[color[2:]][2]:
            self.parts[-1]["light_emission"] = 15
        side = ("_r" if x + w / 2 >= 0 else "_l") if self.limb in ("arm", "leg", "fore", "shin") else ""
        self.limbs.append(self.limb + side)

    def pair(self, x, y, z, w, h, d, color):
        self.box(x, y, z, w, h, d, color)
        self.box(-x - w, y, z, w, h, d, color)

    def whole(self):
        """All the boxes as one still model; elbows, where there are any, are bent as if it stood ready."""
        out = []
        for limb, box in zip(self.limbs, self.parts):
            if limb.startswith("fore"):
                x, y, z = self.pivots["fore"]
                box = {**box, "rotation": {"origin": [8, y, 8 + z], "axis": "x", "angle": -45}}
            out.append(box)
        return out

    def split(self):
        """The boxes of every limb that has any."""
        groups = {}
        for limb, box in zip(self.limbs, self.parts):
            groups.setdefault(limb, []).append(box)
        return groups


# ---------------------------------------------------------------- enemies

class Anchors:
    def __init__(self, hand, head, face, eyes, back, shoulder):
        self.hand = hand          # right hand (x, y, z); the left hand is mirrored
        self.head = head          # skull: (half width, top y, back z, front z); hats sit on it
        self.top = head[1]
        self.face = face          # front of the face (z)
        self.eyes = eyes          # height of the eyes (y)
        self.back = back          # back of the body (z)
        self.shoulder = shoulder  # (x, y) of the right shoulder top


# Every creature draws its own crest (leaf hat, fin, flames...) unless the role brings a hat.

def goblin(b, hat):
    b.part("leg", (1.6, 3.2, 0))
    b.pair(.5, 0, -1.5, 2.2, 1.2, 3.6, "c_brown")
    b.pair(.7, 1.2, -1.2, 1.8, 2, 2.4, "c_leaf")
    b.part("body")
    b.box(-3, 3, -2, 6, 5, 4, "c_brown")
    b.box(-3.2, 3.6, -2.2, 6.4, .9, 4.4, "black")
    b.box(-.6, 3.5, 2.2, 1.2, 1.2, .3, "gold")
    b.part("arm", (3.8, 7.6, 0))
    b.pair(3, 4, -1, 1.6, 4, 2, "c_leaf")
    b.part("head", (0, 8, 0))
    b.box(-4, 8, -3.5, 8, 6, 7, "c_leaf")
    b.pair(4, 10, -1, 3, 2, 1, "c_leaf")
    b.pair(6.5, 11, -1, 2, 1.4, 1, "c_leaf")
    b.pair(4.5, 10.4, -.8, 2, 1.2, .3, "c_pink")
    b.pair(.8, 10.6, 3.5, 2, 1.6, .3, "c_ember")
    b.pair(1.3, 10.9, 3.7, .9, .9, .3, "black")
    b.box(-.7, 9.2, 3.5, 1.4, 2, 1.6, "c_lime")
    b.pair(.6, 8.3, 3.5, .7, .9, .3, "tooth")
    if not hat:
        b.box(-4.3, 13.4, -3.8, 8.6, 1.4, 7.6, "moss")
        b.box(-1.5, 14.8, -1, 3, 2, 3, "moss")
        b.box(-.5, 16.8, -.3, 1, 1.5, 1, "c_lime")
    return Anchors((4, 4.5, 0), (4, 14, -3.5, 3.5), 3.5, 11, -2, (3, 8))


def mummy(b, hat):
    b.part("leg", (1.5, 5, 0))
    b.pair(.4, 0, -1.2, 2.2, 5, 2.4, "c_cream")
    for y in (1, 3):
        b.pair(.3, y, -1.3, 2.4, .6, 2.6, "c_sand")
    b.part("body")
    b.box(-3, 5, -1.8, 6, 6.5, 3.6, "c_cream")
    for y in (5.8, 7.6, 9.4):
        b.box(-3.1, y, -1.9, 6.2, .7, 3.8, "c_sand")
    b.box(-3.2, 9.8, -2, 6.4, 1.5, 4, "gold")
    b.box(-1.2, 7, 1.9, 2.4, 2, .4, "aqua")
    b.part("arm", (3.8, 10.3, 0))
    b.pair(3, 9.5, -.8, 1.6, 1.6, 5, "c_cream")
    b.pair(2.9, 9.4, 1.6, 1.8, 1.8, .7, "c_sand")
    b.part("head", (0, 11.5, 0))
    b.box(-2.5, 11.5, -2.5, 5, 5, 5, "c_cream")
    b.box(-2.6, 13, -2.6, 5.2, .6, 5.2, "c_sand")
    b.box(-2, 13.6, 2.5, 4, 1, .3, "black")
    b.pair(.6, 13.7, 2.6, 1, .6, .3, "aqua")
    b.pair(2.5, 10, -2.2, 1, 6.5, 3.5, "gold")
    b.pair(2.55, 11, -2.25, 1, .7, 3.6, "lapis")
    b.pair(2.55, 13, -2.25, 1, .7, 3.6, "lapis")
    if not hat:
        b.box(-3, 16.5, -3, 6, 1, 6, "gold")
        b.box(-.6, 15.6, 2.7, 1.2, 2.4, .6, "lapis")
        b.box(-.4, 17.5, 2.6, .8, 1.2, .8, "aqua")
    return Anchors((3.8, 10.2, 4), (2.9, 16.5, -2.8, 2.8), 2.5, 13.8, -1.8, (3, 11))


def yeti(b, hat):
    b.part("leg", (2.3, 3, 0))
    b.pair(.8, 0, -2, 3, 3, 4.2, "c_white")
    b.pair(.8, 0, 1.6, 3, 1, 1, "c_storm")
    b.part("body")
    b.box(-5, 3, -3, 10, 8, 6, "c_white")
    b.box(-3, 4, 2.9, 6, 5, .4, "ice")
    b.part("arm", (6.3, 10, 0))
    b.pair(5, 2, -1.5, 2.6, 8.5, 3, "c_white")
    b.pair(5, 1, -1.6, 2.6, 1.4, 3.2, "c_storm")
    b.part("head", (0, 10.5, .5))
    b.box(-3.2, 10.5, -2.2, 6.4, 5.5, 5.4, "c_white")
    b.box(-2.2, 11, 3.1, 4.4, 3.4, .3, "lapis")
    b.pair(.6, 12.6, 3.3, 1.2, 1, .2, "frost")
    b.pair(.5, 11, 3.3, .7, 1, .3, "tooth")
    b.part("body")
    b.box(-5.2, 9.5, -3.2, 10.4, 1.5, 6.4, "frost")
    if not hat:
        b.part("head")
        b.pair(3, 14.5, 0, 1.2, 2.2, 1.2, "tooth")
        b.pair(3.6, 16, 0, 1, 1.6, 1, "tooth")
        b.box(-1.6, 16, -1.6, 3.2, .8, 3.6, "frost")
    return Anchors((6.3, 2.5, 0), (3.2, 16, -2.2, 3.2), 3.2, 13, -3, (5, 11))


def fishman(b, hat):
    b.part("leg", (1.7, 3.8, 0))
    b.pair(.6, 0, -1, 2.4, .8, 4, "c_teal")
    b.pair(.8, .8, -1.2, 1.8, 3, 2.4, "aqua")
    b.part("body")
    b.box(-3.2, 3.8, -2.2, 6.4, 5.5, 4.4, "aqua")
    b.box(-2.2, 4.2, 2.1, 4.4, 4.4, .4, "c_cream")
    for y in (4.5, 6.3, 8):
        b.pair(2.4, y, -2.3, .9, .8, 4.6, "c_teal")
    b.part("arm", (4, 8.9, .1))
    b.pair(3.2, 4.5, -.8, 1.6, 4.4, 1.8, "aqua")
    b.pair(4.8, 6, -.8, 1.6, .8, 1.8, "c_coral")
    b.part("head", (0, 9.2, 0))
    b.box(-4, 9.2, -3.4, 8, 5.5, 7.4, "aqua")
    b.pair(3.6, 11, 1.2, 1.4, 2.6, 2.6, "c_white")
    b.pair(4.4, 11.6, 2.4, .8, 1.4, 1.2, "black")
    b.box(-2.8, 9.8, 4, 5.6, 1, .4, "c_coral")
    b.pair(4, 9.6, -1.6, 2.4, 2, .6, "c_coral")
    b.part("body")
    b.box(-.4, 5.5, -4.8, .8, 4, 2.6, "c_coral")
    if not hat:
        b.part("head")
        for i, h in enumerate((2.5, 3.6, 3, 2)):
            b.box(-.4, 14.7, -3 + i * 1.6, .8, h, 1.6, "c_coral")
    return Anchors((4, 4.6, .2), (4, 14.7, -3.4, 4), 4, 12, -3.4, (3.2, 9))


def mushroom(b, hat):
    b.part("leg", (1.6, 1.2, .5))
    b.pair(.4, 0, -1, 2.4, 1.2, 3, "c_brown")
    b.part("body")
    b.box(-2.6, 1, -2.6, 5.2, 8.5, 5.2, "c_cream")
    b.box(-2, 1.5, 2.6, 4, 3, .3, "c_shell")
    b.pair(.6, 6.6, 2.6, 1, 1.6, .3, "black")
    b.pair(.8, 7.6, 2.7, .5, .5, .3, "c_white")
    b.pair(1.7, 5.8, 2.6, .9, .5, .3, "c_pink")
    b.part("arm", (3.3, 7, 0))
    b.pair(2.6, 4, -.7, 1.4, 3.2, 1.4, "c_cream")
    b.part("head", (0, 9, 0))
    b.box(-5.4, 9, -5.4, 10.8, .8, 10.8, "c_pink")
    b.box(-6, 9.8, -6, 12, 2.6, 12, "red")
    b.box(-4.6, 12.4, -4.6, 9.2, 1.6, 9.2, "red")
    b.box(-2.6, 14, -2.6, 5.2, 1, 5.2, "red")
    for x, z in ((-5.2, 2.4), (3.4, 3.8), (3.6, -4), (-3.8, -4.6)):
        b.box(x, 12.4, z, 1.6, .4, 1.6, "c_white")
    for x in (-4.4, -.6, 3):
        b.box(x, 10.6, 5.8, 1.6, 1.4, .4, "c_white")
        b.box(x + .4, 10.4, -6.2, 1.6, 1.4, .4, "c_white")
    for z in (-3.6, .8):
        b.pair(5.8, 10.6, z, .4, 1.4, 1.6, "c_white")
    if not hat:
        b.box(-.8, 15, -.8, 1.6, .4, 1.6, "c_white")
    return Anchors((3.3, 4, .3), (2.6, 15, -2.6, 2.6), 2.6, 7, -2.6, (2.6, 7.5))


def imp(b, hat):
    b.part("leg", (1.8, 3.6, 0))
    b.pair(.6, 0, -1.6, 2.4, 3.6, 3.2, "c_rock")
    b.pair(.6, 1.4, 1.65, 1.2, .5, .2, "c_magma")
    b.part("body")
    b.box(-3.6, 3.6, -2.4, 7.2, 6, 4.8, "c_rock")
    b.box(-.4, 4, 2.42, .8, 5, .2, "c_magma")
    b.box(-2.6, 7, 2.42, 2.6, .6, .2, "c_magma")
    b.box(.4, 5.4, 2.42, 2.2, .6, .2, "c_magma")
    b.part("arm", (4.9, 9.5, 0))
    b.pair(3.4, 8, -2, 3, 3, 4, "c_rock")
    b.pair(4.2, 4, -1.2, 2, 4.5, 2.4, "c_rock")
    b.pair(4.2, 3.4, -1.3, 2, .8, 2.6, "c_magma")
    b.part("head", (0, 9.6, 0))
    b.box(-3, 9.6, -2.4, 6, 4.6, 5, "c_rock")
    b.box(-2.2, 11.6, 2.62, 4.4, 1, .3, "black")
    b.pair(.6, 11.7, 2.7, 1.2, .8, .3, "c_ember")
    b.box(-1.6, 10.2, 2.62, 3.2, .5, .3, "c_magma")
    b.part("body")
    b.box(-.4, 3, -4.4, .8, .8, 2.2, "c_rock")
    b.box(-.7, 3.4, -5.4, 1.4, 1.4, 1.2, "c_magma")
    if not hat:
        b.part("head")
        b.pair(3, 12.4, 0, 1.4, 1.4, 1.4, "black")
        b.pair(4.2, 13.4, 0, 1.2, 2, 1.2, "black")
        b.pair(4.4, 15.2, .1, .8, 1.4, .8, "c_rock")
        for x, h in ((-2.4, 2.2), (-.8, 3.4), (.9, 2.8), (2.2, 1.8)):
            b.box(x, 14.2, -1.6, 1.4, h, 2.4, "c_magma")
            b.box(x + .3, 14.2 + h, -1.2, .8, h * .45, 1.6, "c_ember")
    return Anchors((5.2, 3.6, 0), (3, 14.2, -2.4, 2.6), 2.6, 12, -2.4, (3.4, 11))


def frog(b, hat):
    b.part("leg", (3.1, 3, -.4))
    b.pair(1.4, 0, -1, 3.4, 1, 5, "c_leaf")
    b.pair(1.8, 1, -2.4, 2.6, 2.4, 4, "c_lime")
    b.part("body")
    b.box(-4, 2.6, -3, 8, 6, 6, "c_lime")
    b.box(-3, 3, 2.9, 6, 4.6, .4, "c_cream")
    b.box(-4.2, 6.2, -3.2, 8.4, 1, 6.4, "red")
    b.part("arm", (4.8, 7.6, 0))
    b.pair(4, 4, -1, 1.6, 4, 2, "c_lime")
    b.part("head", (0, 8.6, 0))
    b.box(-5, 8.6, -3.5, 10, 4, 7, "c_lime")
    b.box(-4.6, 9.6, 3.45, 9.2, .6, .3, "wine")
    b.pair(1.6, 12.6, .2, 3.4, 2.6, 3.4, "c_lime")
    b.pair(2.2, 13, 3.5, 2.2, 1.8, .3, "c_white")
    b.pair(2.8, 13.2, 3.7, 1.1, 1.3, .3, "black")
    for x, z in ((-3.6, -2), (2.2, -2.8), (-1, -.6)):
        b.box(x, 12.6, z, 1.4, .3, 1.4, "c_leaf")
    if not hat:
        b.box(-5.2, 11, -3.7, 10.4, 1, 7.4, "red")
        b.pair(.4, 10.2, -5, 1, 1.6, 1.6, "red")
        b.pair(.9, 9.2, -6, 1, 1.4, 1.2, "red")
    return Anchors((4.8, 4.2, 0), (1.4, 12.6, -3, 3), 3.5, 13, -3, (4, 8.6))


def golem(b, hat):
    b.part("leg", (2.3, 4, 0))
    b.pair(.8, 0, -2, 3, 4, 4, "steel")
    b.part("body")
    b.box(-4.6, 4, -2.8, 9.2, 7, 5.6, "steel")
    b.box(-1.6, 6.4, 2.7, 3.2, 3.2, .5, "c_lilac")
    b.box(-.8, 7.2, 3.1, 1.6, 1.6, .4, "aqua")
    b.part("arm", (6, 10, 0))
    b.pair(4.6, 3, -1.6, 2.8, 8, 3.2, "steel")
    b.pair(4.4, 2.2, -1.8, 3.2, 1.6, 3.6, "violet")
    b.part("head", (0, 11, 0))
    b.box(-2.4, 11, -2, 4.8, 3.6, 4.4, "steel")
    b.box(-1.8, 12.2, 2.35, 3.6, .9, .3, "aqua")
    b.part("arm")
    for x, z, h, c in ((4.8, -1, 4, "aqua"), (6, .4, 2.6, "c_lilac"), (5.2, -2.2, 2, "c_white")):
        b.pair(x - 1, 11, z, 1.4, h, 1.4, c)
    b.part("body")
    for x, z, h, c in ((-2.6, -4.2, 4, "c_lilac"), (0, -4, 5.6, "aqua"), (2.4, -4.2, 3.2, "violet")):
        b.box(x - .8, 7.5, z, 1.6, h, 1.6, c)
    if not hat:
        b.part("head")
        b.box(-.7, 14.6, -.8, 1.4, 2.4, 1.4, "c_lilac")
        b.box(.8, 14.6, .2, 1, 1.4, 1, "aqua")
    return Anchors((6, 2.5, 0), (2.4, 14.6, -2, 2.4), 2.4, 12.6, -2.8, (4.6, 11))


def harpy(b, hat):
    b.part("leg", (1.6, 3.5, 0))
    b.pair(.8, 0, -.4, .6, .5, 2.6, "gold")
    b.pair(1.6, 0, -.4, .6, .5, 2.6, "gold")
    b.pair(1, .5, -.5, 1.2, 3, 1.2, "gold")
    b.part("body")
    b.box(-3, 3.5, -2, 6, 6.5, 4, "c_storm")
    b.box(-2, 4, 1.9, 4, 4.5, .4, "c_cloud")
    b.part("arm", (3, 9.5, -.8))
    b.pair(3, 4.4, -1.2, 5, 5.6, .9, "c_storm")
    b.pair(5, 3.4, -1.25, 3, 1.4, 1, "c_cloud")
    b.pair(7, 4.4, -1.25, 1.4, 4.6, 1, "c_cloud")
    b.part("head", (0, 10, 0))
    b.box(-2.8, 10, -2.6, 5.6, 4.6, 5.2, "c_storm")
    b.box(-1, 10.8, 2.6, 2, 1.4, 2, "gold")
    b.box(-.6, 10.4, 4.4, 1.2, 1, .8, "gold")
    b.pair(.8, 12.4, 2.62, 1.2, 1.2, .3, "c_ember")
    b.pair(1.2, 12.7, 2.8, .5, .6, .3, "black")
    b.part("body")
    b.box(-1.4, 2.2, -3.6, 2.8, 2.2, 1.6, "c_cloud")
    b.box(-.9, 1.2, -4.6, 1.8, 1.6, 1.2, "aqua")
    if not hat:
        b.part("head")
        for i, (h, c) in enumerate(((3.6, "aqua"), (4.4, "c_cloud"), (3.4, "aqua"))):
            b.box(-.5, 14.6, -2.4 + i * 1.4, 1, h - i * .3, 1.2, c)
    return Anchors((7.5, 4.2, 0), (2.8, 14.6, -2.6, 2.6), 2.6, 13, -2.6, (3, 10))


def wraith(b, hat):
    b.part("body")
    b.box(-2, 1.4, -2, 4, 2, 4, "violet")
    for x, z in ((-2.4, -1), (1.4, .4), (-.6, 1.4)):
        b.box(x, .2, z, 1, 1.4, 1, "violet")
    b.box(-3, 3.4, -3, 6, 5.5, 6, "night")
    b.box(-3.6, 8.9, -3.3, 7.2, 4.5, 6.6, "night")
    b.box(-3.7, 8.4, -3.4, 7.4, .8, 6.8, "c_lilac")
    b.box(-3.1, 3.2, -3.1, 6.2, .6, 6.2, "c_lilac")
    b.part("arm", (4.5, 11.2, 0))
    b.pair(3.6, 6.8, -1.2, 1.8, 4.6, 2.4, "night")
    b.pair(3.5, 6, -1.3, 2, 1, 2.6, "c_lilac")
    b.pair(3.9, 5, -.7, 1.2, 1, 1.4, "frost")
    b.part("head", (0, 13.4, 0))
    b.box(-3.2, 13.4, -3.2, 6.4, 5.6, 6.6, "violet")
    b.box(-2.4, 13.8, 3.32, 4.8, 4, .2, "black")
    b.pair(.5, 15.4, 3.45, 1.3, 1.3, .3, "aqua")
    b.box(-3.4, 13.2, -3.4, 6.8, .7, 7, "c_lilac")
    b.part("body")
    for y in (5, 7, 9.8, 12):
        b.box(-.5, y, 3.05 if y < 9 else 3.35, 1, 1, .3, "sun")
    if not hat:
        b.part("head")
        b.box(-1, 19, -1.6, 2, 1.4, 2, "violet")
        b.box(-.7, 21.4, -.7, 1.4, 1.4, 1.4, "sun")
        b.pair(.7, 21.8, -.3, .8, .6, .6, "sun")
        b.box(-.3, 22.8, -.3, .6, .8, .6, "sun")
    return Anchors((4.5, 6.6, .2), (3.2, 19, -3.2, 3.4), 3.3, 16, -3.2, (3.6, 11.4))


CREATURES = (goblin, mummy, yeti, fishman, mushroom, imp, frog, golem, harpy, wraith)
# Metal, accent and gem colours of each region's gear.
GEAR = (
    ("c_brown", "red", "gold"), ("gold", "lapis", "aqua"), ("silver", "ice", "lapis"),
    ("c_coral", "c_teal", "c_pink"), ("c_brown", "violet", "c_ember"), ("black", "c_magma", "c_ember"),
    ("bronze", "red", "gold"), ("silver", "c_lilac", "aqua"), ("silver", "aqua", "c_ember"),
    ("gold", "c_lilac", "aqua"),
)


def _cap(b, a, color, lift=0):
    """A helmet shell over the skull; returns its top."""
    hw, top, z0, z1 = a.head
    b.box(-hw - .4, top - 1.4 + lift, z0 - .4, 2 * hw + .8, 1.8, z1 - z0 + .8, color)
    b.box(-hw + .5, top + .4 + lift, z0 + .5, 2 * hw - 1, 1, z1 - z0 - 1, color)
    return top + 1.4 + lift


def shield(b, a, metal, accent, gem):
    x, y, z = a.hand
    front = max(a.face, z + 1.5)
    b.part("arm")
    b.box(-x - 4, y - 3.5, front, 7, 9, 1, metal)
    b.box(-x - 3.4, y - 2.9, front + .9, 5.8, 7.8, .3, accent)
    b.box(-x - 1.4, y - 2.9, front + 1.1, 1.8, 7.8, .3, "c_white")
    b.box(-x - 3.4, y + .2, front + 1.1, 5.8, 1.6, .3, "c_white")
    b.box(-x - 1.5, y + .1, front + 1.3, 2, 1.8, .5, gem)
    b.box(-x - 4.2, y + 5.3, front - .1, 7.4, .7, 1.3, "silver")
    b.part("head")
    top = _cap(b, a, "silver")
    b.box(-.6, top, -.6, 1.2, 1, 1.2, gem)
    b.part("arm")
    b.box(x - .4, y - 1.4, z + .4, .8, .8, 3.6, "silver")
    b.box(x - .9, y - 1.9, z + .2, 1.8, 1.8, .6, metal)


def bow(b, a, metal, accent, gem):
    x, y, z = a.hand
    b.part("arm")
    for i, dz in enumerate((0, 1, 1.7, 2, 1.7, 1, 0)):
        b.box(x - .5, y - 5.6 + i * 1.7, z + dz, 1, 1.9, 1, "c_brown" if i != 3 else accent)
    b.box(x - .15, y - 5.4, z - .1, .3, 11.4, .3, "c_white")
    b.box(x - .25, y, z - .6, .5, .5, 4.6, "c_shell")
    b.box(x - .6, y - .3, z + 3.6, 1.2, 1.1, 1.2, gem)
    b.part("body")
    b.box(-2.4, a.shoulder[1] - 5, a.back - 1.8, 2.4, 5.4, 1.8, accent)
    for i, dx in enumerate((-2.1, -1.4, -.7)):
        b.box(dx, a.shoulder[1] + .4, a.back - 1.4 + i * .1, .5, 1.6 + i * .4, .5, gem)
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .3, top - .9, z0 - .3, 2 * hw + .6, 1.2, z1 - z0 + .6, accent)
    b.box(-hw - .3, top - .9, z1 + .3, 2 * hw + .6, .6, 1.4, accent)
    b.box(hw - .6, top + .3, z0 + .6, .8, 3.6, 1.6, gem)
    b.box(hw - .5, top + 3.9, z0 + .2, .6, 1.4, 1.2, "c_white")


def staff(b, a, metal, accent, gem):
    x, y, z = a.hand
    top = max(a.top + 2, y + 11)
    b.part("arm")
    b.box(x - .5, y - 4, z - .5, 1, top - y + 4, 1, "c_brown")
    b.box(x - 1.6, top, z - 1.6, 3.2, 3.2, 3.2, gem)
    b.box(x - 1, top + 3.2, z - 1, 2, .8, 2, "c_white")
    for dx in (-2.5, 1.7):
        b.box(x + dx, top + .4, z - .5, .8, 3.4, 1, accent)
        b.box(x + dx + (.4 if dx < 0 else -.4), top + 3.8, z - .5, .8, 1.6, 1, accent)
    b.box(x - 1.2, top - 1, z - 1.2, 2.4, 1, 2.4, accent)
    for i in range(3):
        b.box(x - .9 + i * .1, top - 2.4 - i * 1.5, z + .5, .5, 1.2, .5, "tooth")
    b.part("body")
    b.box(-2, a.eyes - 4.4, a.face, 4, .8, .5, "tooth")
    b.box(-.7, a.eyes - 5.4, a.face + .1, 1.4, 1.4, .6, gem)
    b.box(-3, a.shoulder[1] - 6.5, a.back - .8, 6, 6.6, .6, accent)
    b.box(-1, a.shoulder[1] - 4.5, a.back - 1, 2, 2, .3, gem)


def daggers(b, a, metal, accent, gem):
    x, y, z = a.hand
    b.part("arm")
    for hx in (x - .4, -x - .4):
        b.box(hx - .5, y - .5, z + .9, 1.8, 1, .6, "gold")
        b.box(hx, y - .3, z, .8, .8, 1, "c_brown")
        b.box(hx, y - .4, z + 1.5, .8, .9, 4.4, "silver")
        b.box(hx + .2, y - .2, z + 5.9, .4, .5, 1, "c_white")
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .3, a.eyes - 3, a.face - 1.4, 2 * hw + .6, 1.8, 1.8, accent)
    b.box(-hw - .3, a.eyes + 1.4, z0 - .3, 2 * hw + .6, 1, z1 - z0 + .6, accent)
    b.box(hw - .8, a.eyes - 2.6, a.back - 3, 1.2, 1.2, 3, accent)
    b.box(hw - .6, a.eyes - 4.6, a.back - 4.4, 1, 2.4, 1.2, accent)
    b.box(hw - 2.6, a.eyes - 3.6, a.back - 3.6, 1, 1.6, 1, accent)


def bomb(b, a, metal, accent, gem):
    x, y, z = a.hand
    b.part("arm")
    b.box(x - 2, y - 1.4, z + .6, 4, 4, 4, "black")
    b.box(x - 1.4, y - 2, z + 1.2, 2.8, 5.2, 2.8, "black")
    b.box(x - 1.4, y - .8, z + .1, 2.8, 2.8, 5, "black")
    b.box(x - .4, y - .2, z + 5.1, .8, 1.6, .2, "c_white")
    b.box(x - .4, y + 3.2, z + 2.2, .8, 1.2, .8, "c_shell")
    b.box(x - .1, y + 4.4, z + 2.3, .8, .8, .6, "c_shell")
    b.box(x - .4, y + 5, z + 1.9, 1.4, 1.4, 1.4, "c_ember")
    b.box(x, y + 6.4, z + 2.2, .7, .8, .7, "sun")
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .2, a.eyes - .5, z0 - .2, 2 * hw + .4, .9, z1 - z0 + .4, "c_brown")
    b.pair(.3, a.eyes - 1.1, a.face, 2.4, 2.2, .8, "gold")
    b.pair(.7, a.eyes - .7, a.face + .7, 1.6, 1.4, .3, gem)
    b.part("body")
    b.box(-3.4, a.shoulder[1] - 5.4, a.back - 2.6, 6.8, 5.6, 2.6, "red")
    b.box(-3.6, a.shoulder[1] - 3.4, a.back - 2.8, 7.2, .9, 3, "black")
    b.pair(1, a.shoulder[1] + .2, a.back - 2, 1.2, 1, 1.2, "c_shell")


def axes(b, a, metal, accent, gem):
    x, y, z = a.hand
    b.part("arm")
    for hx in (x, -x):
        b.box(hx - .4, y - 3, z - .4, .8, 11, .8, "c_brown")
        b.box(hx - .3, y + 3.6, z + .4, .6, 4.4, 2.2, "silver")
        b.box(hx - .3, y + 3, z + 2.6, .6, 5.6, 1, "c_white")
        b.box(hx - .3, y + 4.4, z - 2, .6, 2.8, 1.6, "silver")
        b.box(hx - .5, y + 8, z - .5, 1, .8, 1, accent)
    b.part("head")
    top = _cap(b, a, "silver")
    hw = a.head[0]
    b.pair(hw + .3, top - 2, -.8, 1.8, 1.4, 1.6, "tooth")
    b.pair(hw + 1.5, top - 1.4, -.7, 1.2, 2.8, 1.4, "tooth")
    b.pair(hw + 1.7, top + 1.4, -.5, .8, 1.4, 1, "c_white")
    b.part("arm")
    b.pair(a.shoulder[0] - .6, a.shoulder[1] - .4, -2, 3, 1.6, 4, accent)
    b.part("head")
    b.box(-2.4, a.eyes - 2.2, a.face, 1.6, .7, .3, accent)
    b.box(.8, a.eyes - 2.2, a.face, 1.6, .7, .3, accent)


def sack(b, a, metal, accent, gem):
    x, y, z = a.hand
    back = a.back
    sy = a.shoulder[1]
    b.part("body")
    b.box(-3.6, sy - 7, back - 5, 7.2, 7, 5, "c_shell")
    b.box(-2.8, sy, back - 4.2, 5.6, 1.6, 3.4, "c_shell")
    b.box(-2.2, sy + 1.2, back - 3.6, 4.4, .8, 2.2, "c_brown")
    for dx, dz, dy in ((-1.8, -3.2, 2), (.2, -3.4, 2.4), (-.6, -2.2, 2.8), (1, -2.4, 2)):
        b.box(dx, sy + dy, back + dz, 1.4, .5, 1.4, "gold")
    b.box(-1.6, sy - 5, back - 5.3, 3.2, 3.2, .4, "gold")
    b.box(-.6, sy - 4.4, back - 5.5, 1.2, 2, .3, "sun")
    b.part("arm")
    for i in range(4):
        b.box(x - 1.2 + (i % 2) * .3, y - .4 + i * .6, z + .5, 2.2, .5, 2.2, "gold" if i % 2 == 0 else "sun")
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .3, top - .8, z0 - .3, 2 * hw + .6, 1.2, z1 - z0 + .6, "gold")
    for dx in (-hw - .3, -.6, hw - .9):
        b.box(dx, top + .4, z1 - .9, 1.2, 1.4, 1.2, "gold")
        b.box(dx, top + .4, z0 - .3, 1.2, 1.4, 1.2, "gold")
    b.box(-.7, top - .7, z1 + .3, 1.4, 1, .4, gem)


def book(b, a, metal, accent, gem):
    x, y, z = a.hand
    bx, by, bz = -x - 2.4, y + 2, max(a.face, z) + 1.4
    b.part("arm")
    b.box(bx, by, bz, 4.8, .6, 3.6, accent)
    b.box(bx + .3, by + .6, bz + .3, 2, .6, 3, "c_cream")
    b.box(bx + 2.5, by + .6, bz + .3, 2, .6, 3, "c_cream")
    b.box(bx + 1.8, by + 2.4, bz + 1.2, 1.2, 1.2, 1.2, gem)
    b.box(bx + 2.1, by + 4.2, bz + 1.5, .6, .8, .6, "c_white")
    b.box(x - .4, y - 2, z + .4, .8, 7, .8, "c_brown")
    b.box(x - .8, y + 5, z, 1.6, 1.6, 1.6, gem)
    b.part("body")
    b.box(-4, a.shoulder[1] - 8, a.back - 1, 8, 8.6, .8, accent)
    b.box(-4, a.shoulder[1] - 8, a.back - 1.2, 8, 1, .3, "gold")
    b.part("head")
    hw, top, z0, z1 = a.head
    d = z1 - z0
    b.box(-hw - 1.6, top - .5, z0 - 1.6, 2 * hw + 3.2, .8, d + 3.2, accent)
    b.box(-hw + .2, top + .3, z0 + .2, 2 * hw - .4, 2, d - .4, accent)
    b.box(-hw + .1, top + .3, z0 + .1, 2 * hw - .2, .8, d - .2, "gold")
    b.box(-hw * .6, top + 2.3, z0 + d * .2, hw * 1.2, 2, d * .6, accent)
    b.box(-hw * .3, top + 4.3, z0 + d * .2, hw * .6 + .3, 1.6, d * .3 + .3, accent)
    b.box(-.4, top + 5.5, z0 - .6, .8, .8, d * .2 + 1.2, accent)
    b.box(-.6, top + 4.6, z0 - 1.2, 1.2, 1.2, 1.2, gem)


def spear(b, a, metal, accent, gem):
    x, y, z = a.hand
    b.part("arm")
    b.box(x - .4, y - 5, z - .4, .8, 16, .8, "c_brown")
    b.box(x - .9, y + 11, z - .6, 1.8, 2, 1.2, "silver")
    b.box(x - .6, y + 13, z - .5, 1.2, 1.6, 1, "silver")
    b.box(x - .3, y + 14.6, z - .3, .6, 1.2, .6, "c_white")
    b.box(x - .8, y + 10, z - .8, 1.6, 1, 1.6, accent)
    b.box(x + .4, y + 8.4, z - .2, .5, 1.8, .5, gem)
    b.part("body")
    sy = a.shoulder[1]
    b.box(-3, sy - 6, a.back - 3, 6, 5.6, 3, "c_brown")
    b.box(-3.2, sy - 4.4, a.back - 3.2, 6.4, .9, 3.4, accent)
    b.box(-3.6, sy - .4, a.back - 2.8, 7.2, 1.8, 1.8, "c_shell")
    b.box(-1, sy - 5.4, a.back - 3.4, 2, 2, .4, "gold")
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .5, top - 2.4, z0 - .5, 2 * hw + 1, 2.8, (z1 - z0) * .62, accent)
    b.box(-hw - .5, top - .4, z0 - .5, 2 * hw + 1, .8, z1 - z0 + 1.2, accent)
    b.box(-hw * .5, top + .4, z0 - .9, hw, 1, 1.6, accent)
    b.box(-3.4, a.eyes - 4.6, a.face - 1, 6.8, 1, 1.4, accent)


def halberd(b, a, metal, accent, gem):
    x, y, z = a.hand
    b.part("arm")
    b.box(x - .45, y - 5, z - .45, .9, 17, .9, "black")
    b.box(x - .35, y + 8.4, z + .4, .7, 5, 2.4, "silver")
    b.box(x - .35, y + 9.2, z + 2.8, .7, 3.4, 1, "c_white")
    b.box(x - .35, y + 9.6, z - 2.2, .7, 1.6, 1.8, "silver")
    b.box(x - .5, y + 12, z - .5, 1, 3.4, 1, "silver")
    b.box(x - .3, y + 15.4, z - .3, .6, 1, .6, "c_white")
    b.box(x - .7, y + 7.4, z - .7, 1.4, 1, 1.4, "gold")
    b.pair(a.shoulder[0] - 1, a.shoulder[1] - .8, -2.2, 3.4, 2, 4.4, "silver")
    b.pair(a.shoulder[0] - .8, a.shoulder[1] + 1.2, -1.4, 2.6, .6, 2.8, "gold")
    b.part("body")
    sx, sy = a.shoulder
    b.box(-sx + .4, sy - 4.4, a.face - 1.2 if a.face - 1.2 > 2 else 2, 2 * sx - .8, 3.6, .7, "silver")
    b.box(-.8, sy - 3.6, (a.face - 1.2 if a.face - 1.2 > 2 else 2) + .6, 1.6, 1.8, .4, gem)
    b.part("head")
    top = _cap(b, a, "silver")
    hw, _, z0, z1 = a.head
    b.pair(hw - .3, a.eyes - 2.4, z1 - 2, .8, a.top - a.eyes + 1.2, 2.2, "silver")
    b.box(-.6, top, z0 - .6, 1.2, 2, z1 - z0 + .4, accent)
    b.box(-.5, top + 2, z0 - 1, 1, 1.4, (z1 - z0) * .7, accent)
    b.box(-.5, top - 2.6, z0 - 1.6, 1, 3, 1.3, accent)


ROLES_GEAR = (shield, bow, staff, daggers, bomb, axes, sack, book, spear, halberd)
HATTED = {0, 1, 5, 6, 7, 8, 9}


# Regions whose enemies have elbows and knees and a body of their own for every role.
TRIBES = (legendy_goblins, legendy_dunes, legendy_frost)

LIMBS = ("body", "head", "arm_r", "arm_l", "leg_r", "leg_l", "fore_r", "fore_l", "shin_r", "shin_l")
RIGS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "resources",
                    "moby", "rigi.txt")


def foes(g):
    """Writes every enemy twice: whole (menus, gallery) and cut into limbs for the animated enemies in the game.

    Most enemies are their region's creature with the gear of their role; legendy_foes.FAMILIES gives some roles a
    creature or a gear of their own. The joints the limbs turn around, the build and the height of every model go
    to the plugin as moby/rigi.txt, in blocks from the middle of the model.
    """
    import legendy_foes
    palette(g)
    legendy_foes.build(g)
    rigs = ["# Generated by resourcepack/legendy_creatures.py - joints of the enemies' limbs.",
            "# model limb x y z   (model = 10 * region + role; blocks from the middle of the model, before scaling)",
            "# model build biped|quadruped|scorpion|floater, model height h (top of the model above the feet)"]
    for index in range(REGIONS * ROLES):
        region, role = divmod(index, ROLES)
        body = Body()
        family = legendy_foes.FAMILIES.get(index)
        if region < len(TRIBES) and role in TRIBES[region].ROLES:
            TRIBES[region].draw(body, region, role)
        elif family is not None and family.draw is not None:
            family.draw(body, region, role)
        else:
            anchors = CREATURES[region](body, role in HATTED or family is not None)
            gear = family.gear if family is not None else ROLES_GEAR[role]
            gear(body, anchors, *GEAR[region])
        build = family.build if family is not None else "floater" if region == 9 else "biped"
        _write(g, "foe" + str(index), body.whole())
        groups = body.split()
        assert set(groups) <= set(LIMBS), sorted(groups)
        for limb, boxes in groups.items():
            _write(g, "foe%d_%s" % (index, limb), boxes)
        for limb in set(LIMBS) - set(groups):
            # A limb this creature no longer has (a fire spirit floats): its old model must not linger in the pack.
            for kind, ext in (("models/item/legendy", ".json"), ("items/legendy", ".json")):
                stale = os.path.join(g.NS, *kind.split("/"), "foe%d_%s%s" % (index, limb, ext))
                if os.path.exists(stale):
                    os.remove(stale)
        rigs.append("%d build %s" % (index, build))
        rigs.append("%d height %.4f" % (index, max(p["to"][1] for p in body.parts) / 16))
        for limb in LIMBS:
            if limb not in groups:
                continue
            x, y, z = body.pivots.get(limb.split("_")[0], (0, 0, 0))
            if limb.endswith("_l"):
                x = -x
            rigs.append("%d %s %.4f %.4f %.4f" % (index, limb, x / 16, (y - 8) / 16, z / 16))
    with open(RIGS, "w", encoding="utf-8") as f:
        f.write("\n".join(rigs) + "\n")


# ---------------------------------------------------------------- eggs

SIGIL_GEMS = ("c_pink", "c_cloud", "sun", "frost", "c_ember", "c_lilac", "c_white", "aqua", "c_coral", "violet")
# shell, accent, second accent, radius, height, pointiness
EGG_REGIONS = (
    ("c_leaf", "c_cream", "moss", 6.1, 14, .16),
    ("c_sand", "bronze", "gold", 5.5, 15, .3),
    ("frost", "ice", "c_white", 6.3, 14, .1),
    ("c_pink", "c_coral", "c_cream", 5.9, 14, .2),
    ("c_cream", "c_shell", "red", 5.7, 12, .05),
    ("c_rock", "c_magma", "c_ember", 6.1, 14, .18),
    ("c_lime", "moss", "c_leaf", 5.7, 14.5, .22),
    ("violet", "c_lilac", "aqua", 6.1, 14, .2),
    ("c_storm", "sun", "c_cloud", 5.9, 14, .18),
    ("night", "violet", "sun", 6.1, 14, .16),
)


def _egg_voxels(radius, height, point, stretch):
    """Filled voxels of an egg standing on y=1, wider at the bottom like a real egg."""
    height = round(height + stretch)
    cells = set()
    for y in range(1, 1 + height):
        u = (y + .5 - 1 - height / 2) / (height / 2)
        r = radius * math.sqrt(max(0, 1 - u * u)) * (1 - point * u) + .15
        for x in range(16):
            for z in range(16):
                if (x + .5 - 8) ** 2 + (z + .5 - 8) ** 2 <= r * r:
                    cells.add((x, y, z))
    return cells, height


def _pattern(sigil, x, y, z, t, angle, shell, accent, second, gem):
    front = z > 8 and abs(x + .5 - 8) < 3.2
    if sigil == 0:  # Rosy: dots
        n = (x * 37 + y * 61 + z * 17) % 13
        return accent if n in (0, 5) else shell
    if sigil == 1:  # Echa: rings
        return accent if abs(t - .38) < .05 or abs(t - .62) < .05 else shell
    if sigil == 2:  # Blasku: spiral
        return accent if (y + round(angle / (2 * math.pi) * 10)) % 5 == 0 else shell
    if sigil == 3:  # Mgły: misty top
        return second if t > .7 else second if t > .55 and (x + z) % 2 else shell
    if sigil == 4:  # Iskier: zigzag band
        zig = abs(((angle / (2 * math.pi) * 16) % 2) - 1) * 2
        return gem if abs(y - (6 + zig)) < .6 else accent if abs(y - (7 + zig)) < 1 else shell
    if sigil == 5:  # Tajemnic: meridians
        k = (angle / (2 * math.pi) * 8) % 1
        return accent if k < .22 and .12 < t < .9 else shell
    if sigil == 6:  # Pełni: moon spots front and back
        for cz in (1, -1):
            if (x + .5 - 8) ** 2 + (y - 7) ** 2 < 6 and (z - 8) * cz > 2:
                return gem
        return shell
    if sigil == 7:  # Run: rune band
        if abs(t - .5) < .09:
            return gem if (round(angle / (2 * math.pi) * 14)) % 2 else second
        return shell
    if sigil == 8:  # Świtu: dawn bottom
        return accent if t < .3 else gem if t < .38 else shell
    # Zaćmienia: half dark, gold seam
    if abs(x + .5 - 8) < .6:
        return "gold"
    return "black" if x < 8 else shell


def _surface_boxes(cells, colors):
    """Greedy merges equally coloured voxels into boxes; inner voxels match any colour."""
    def color_at(c):
        return colors.get(c)

    covered = set()
    boxes = []
    order = sorted(cells, key=lambda c: (c[1], c[2], c[0]))
    for start in order:
        if start in covered or color_at(start) is None:
            continue
        color = color_at(start)

        def fits(c):
            return c in cells and c not in covered and (color_at(c) is None or color_at(c) == color)

        x0, y0, z0 = start
        x1 = x0
        while fits((x1 + 1, y0, z0)):
            x1 += 1
        z1 = z0
        while all(fits((x, y0, z1 + 1)) for x in range(x0, x1 + 1)):
            z1 += 1
        y1 = y0
        while all(fits((x, y1 + 1, z)) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)):
            y1 += 1
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    covered.add((x, y, z))
        boxes.append(((x0, y0, z0), (x1 + 1, y1 + 1, z1 + 1), color))
    return boxes


def _egg_extras(region, sigil, b, top, shell, accent, second, gem, radius):
    """Region decorations in centred coordinates; small offsets keep faces off the shell planes."""
    level = sigil // 3
    if region == 0:  # leaf sprout
        b.box(-.4, top - .2, -.4, .8, 1.8 + level * .4, .8, "moss")
        b.box(-3, top + 1.2 + level * .4, -.6, 2.8, .5, 1.6, "c_leaf")
        b.box(.2, top + 1.6 + level * .4, -.8, 2.6, .5, 1.6, "c_lime")
        if sigil >= 5:
            b.box(-.9, top + 2.2 + level * .4, -.9, 1.8, 1.4, 1.8, "c_pink")
    elif region == 1:  # scarab and gold tip
        b.box(-1.4, 6, radius - .1, 2.8, 2.6, .8, "gold")
        b.box(-.9, 6.4, radius + .6, 1.8, 1.8, .4, "aqua")
        b.pair(1.3, 6.6, radius, 1.4, .5, .5, "gold")
        b.box(-1, top - .3, -1, 2, 1, 2, "gold")
        b.box(-.5, top + .7, -.5, 1, 1 + level * .5, 1, "sun")
    elif region == 2:  # ice spikes
        spikes = ((-4.6, -.8, 4.4), (3.8, 2, 5.4), (.6, -4.6, 3.8), (-2.2, 4, 3.2), (4.6, -3, 3))
        for i, (x, z, h) in enumerate(spikes[:3 + level]):
            y = top - 4.5
            h += 1.5
            b.box(x - .7, y, z - .7, 1.4, h, 1.4, "ice" if i % 2 else "aqua")
            b.box(x - .35, y + h, z - .35, .7, 1.2, .7, "c_white")
        b.box(-2, top - .4, -2, 4, .6, 4, "c_white")
    elif region == 3:  # coral branches and a pearl
        for side in (1, -1):
            def arm(x, y, z, w, h, d):
                b.box(x if side > 0 else -x - w, y, z, w, h, d, "c_coral")
            x = radius - .6
            arm(x, 3, -.6, 2, 1.2, 1.2)
            arm(x + 1, 3, -.6, 1.2, 5 + level, 1.2)
            arm(x + 2, 5, -.5, 1.6, 1, 1)
            arm(x + 2.6, 5, -.5, 1, 3 + level * .5, 1)
            arm(x + .2, 7 + level, -.5, 1, 1.6, 1)
        b.box(-1, top - .3, -1, 2, 1.8, 2, "c_cloud")
        b.box(-.4, top + 1.5, -.4, .8, .5, .8, "c_white")
        for x, z in ((-2.4, 3.4), (2, -3.8)):
            b.box(x, 1.2, z, 1.2, 1.2, 1.2, "c_cloud")
    elif region == 4:  # mushroom cap
        cap = second if sigil % 2 == 0 else "violet"
        w = 12 - (sigil % 3)
        b.box(-w / 2 + .2, top - 2.5, -w / 2 + .2, w - .4, .4, w - .4, "c_pink")
        b.box(-w / 2, top - 2.1, -w / 2, w, 2, w, cap)
        b.box(-w / 2 + 1.5, top - .1, -w / 2 + 1.5, w - 3, 1.4, w - 3, cap)
        b.box(-.9, top + 1.3, -.9, 1.8, .4, 1.8, "c_white")
        for x, z in ((-w / 2 + .6, w / 2 - 2.2), (w / 2 - 2.2, w / 2 - 2), (w / 2 - 2.4, -w / 2 + .8),
                     (-w / 2 + 1, -w / 2 + .6)):
            b.box(x, top - .1, z, 1.5, .3, 1.5, "c_white")
        for x in (-w / 2 + 1.4, 1.2)[:1 + (level > 0)]:
            b.box(x, top - 1.6, w / 2, 1.6, 1.2, .3, "c_white")
            b.box(-x - 1.6, top - 1.6, -w / 2 - .3, 1.6, 1.2, .3, "c_white")
    elif region == 5:  # flames
        for i, (x, h) in enumerate(((-1.6, 2), (0, 3), (1.5, 2.2), (-.6, 1.6))[:2 + level]):
            b.box(x - .7, top - .4, -.7 + (i % 2) * .4, 1.4, h, 1.4, "c_magma")
            b.box(x - .35, top - .4 + h, -.35 + (i % 2) * .4, .7, h * .5, .7, "c_ember")
    elif region == 6:  # bamboo stalks
        for i, angle in enumerate((40, 160, 280, 100)[:2 + (level > 1)]):
            a = math.radians(angle)
            x, z = math.cos(a) * (radius + .4), math.sin(a) * (radius + .4)
            h = 9 + i % 2 * 3 + level
            for s in range(0, int(h), 3):
                b.box(x - .6, 1 + s, z - .6, 1.2, 2.7, 1.2, "c_leaf")
                b.box(x - .7, 1 + s + 2.7, z - .7, 1.4, .3, 1.4, "moss")
            b.box(x + .5, 1 + h - 1, z - .3, 2.2, .4, .8, "c_leaf")
    elif region == 7:  # crystal cluster
        crystals = ((0, 0, 4, "aqua"), (-1.8, .6, 2.6, "c_lilac"), (1.6, -.8, 3, "c_white"),
                    (.6, 1.8, 2.2, "c_lilac"), (-.8, -1.8, 2.4, "aqua"))
        for x, z, h, c in crystals[:2 + level]:
            b.box(x - .6, top - 1, z - .6, 1.2, h, 1.2, c)
        b.box(radius - .4, 4, -.6, 1.4, 2.4, 1.2, "aqua")
        b.box(-radius - 1, 6, -.6, 1.4, 1.8, 1.2, "c_lilac")
    elif region == 8:  # little wings and a cloud
        for side in (1, -1):
            x = radius - .5 if side > 0 else -radius - 2.5
            b.box(x, 7, -1, 3, 1.6, 2, "c_cloud")
            b.box(x + (1 if side > 0 else 0), 8.6, -1, 2, 1.6 + level * .4, 2, "c_cloud")
        b.box(-3.6, .2, -3.6, 7.2, 1.2, 7.2, "c_cloud")
        b.box(-.4, top - .1, -.4, .8, 1.4, .8, "sun")
    else:  # planet ring and a small moon
        r = radius + 1.6
        b.box(-r, 6.2, -r, 2 * r, .4, 2 * r, "gold")
        b.box(-r + 1.2, 6.25, -r + 1.2, 2 * r - 2.4, .4, 2 * r - 2.4, "night")
        b.box(radius + 1, top - 1, -.6, 1.2, 1.2, 1.2, "c_white")
        if level >= 2:
            b.box(-radius - 2.4, top - 3, .6, 1, 1, 1, "sun")
    if sigil >= 7:  # crown for the dearest eggs
        for x, z in ((-1.4, -1.4), (.6, -1.4), (-1.4, .6), (.6, .6)):
            b.box(x, top + (3.6 if region in (0, 2, 4, 5, 7) else 1.2), z, .8, 1.2, .8, "gold")
        y = top + (3.2 if region in (0, 2, 4, 5, 7) else .8)
        b.box(-1.6, y, -1.6, 3.2, .5, 3.2, "gold")
        b.box(-.4, y + .5, -.4, .8, .8, .8, gem)


def eggs(g):
    palette(g)
    for number in range(100):
        region, sigil = divmod(number, 10)
        shell, accent, second, radius, height, point = EGG_REGIONS[region]
        gem = SIGIL_GEMS[sigil]
        cells, tall = _egg_voxels(radius + (sigil % 3 - 1) * .25, height, point, (sigil % 2) * .6)
        colors = {}
        for (x, y, z) in cells:
            exposed = any(n not in cells for n in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z),
                                                     (x, y, z + 1), (x, y, z - 1)))
            if not exposed:
                continue
            t = (y - 1) / max(1, tall - 1)
            angle = math.atan2(z + .5 - 8, x + .5 - 8)
            color = _pattern(sigil, x, y, z, t, angle, shell, accent, second, gem)
            if region == 5 and color == shell and (x * 5 + y * 3 + z * 7) % 9 == 0:
                color = "c_magma"
            if region == 9 and color == shell and (x * 11 + y * 7 + z * 13) % 17 == 0:
                color = "sun"
            colors[(x, y, z)] = color
        b = Body()
        for lo, hi, color in _surface_boxes(cells, colors):
            b.box(lo[0] - 8, lo[1], lo[2] - 8, hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2], color)
        top = 1 + tall
        extras = Body()
        _egg_extras(region, sigil, extras, top, shell, accent, second, gem, radius)
        for part in extras.parts:  # nudge decorations off the shell planes
            part["from"] = [round(v - .01, 3) for v in part["from"]]
            part["to"] = [round(v + .01, 3) for v in part["to"]]
        _write(g, "egg" + str(number), b.parts + extras.parts, {"gui": {"rotation": [15, 30, 0]}})
