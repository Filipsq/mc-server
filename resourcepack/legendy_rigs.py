"""Bosses of Legends with a real skeleton: every bone is a model of its own that turns around its joint.

The older bosses (legendy_bosses.py) are four stiff pieces, so their legs and jaws cannot move. A boss drawn here is
a tree of bones (hips, spine, chest, upper arm, forearm, thigh, shin, foot, jaw, ears, cape...). The plugin poses the
tree (rig.Rig, KingMotion) and gives every bone one item display.

Coordinates of a bone are its own: the joint is at 0, 0, 0, the creature faces +z and "_r" is the side at +x. One unit
is one texel of the 16x16 material tiles, so stitches, scratches and fur keep the same size on every box; the top row
of every tile is lit and the bottom is dark, which gives each box soft shading.

    python3 legendy_rigs.py            draws the models, the textures and the bone table of the plugin
"""

import json
import math
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(HERE, "pack", "assets", "mchosting")
TABLES = os.path.join(HERE, "..", "legendy", "src", "main", "resources", "bossowie")

# ---------------------------------------------------------------- materials


def _rgb(value):
    return tuple(bytes.fromhex(value))


def _mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def _skin(base, dark, spot):
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .22)
        if rng.random() < .05:
            c = _mix(c, _rgb(spot), .7)
        return c
    return paint


def _plate(base, scratch, rust):
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(scratch), rng.random() * .12)
        if (x * 3 + y * 5) % 17 == 0 or (x * 3 + y * 5) % 17 == 1 and x % 2:
            c = _mix(c, _rgb(scratch), .45)
        if y > 11 and rng.random() < .22:
            c = _mix(c, _rgb(rust), .5)
        return c
    return paint


def _fur(base, tip):
    def paint(x, y, rng):
        lock = (x * 5 + (x // 3) * 3) % 7
        c = _mix(_rgb(base), _rgb(tip), ((y + lock) % 6) / 7)
        return _mix(c, _rgb(base), rng.random() * .3)
    return paint


def _cloth(base, dark):
    def paint(x, y, rng):
        fold = .5 + .5 * math.sin(x * 1.25)
        c = _mix(_rgb(base), _rgb(dark), .65 * fold)
        if (x + y) % 2:
            c = _mix(c, _rgb(dark), .10)
        return c
    return paint


def _grain(base, dark, step=4):
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .25)
        if x % step == step - 1:
            c = _mix(c, _rgb(dark), .6)
        return c
    return paint


def _hide(base, dark, thread):
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .35)
        if y == 2 and x % 3 != 2:
            c = _mix(c, _rgb(thread), .6)
        return c
    return paint


# name -> (painter, how much the shading of the tile varies from top to bottom, whether it glows)
MATERIALS = {
    "skin": (_skin("6fa53a", "4c7c2b", "93c04c"), .34, False),
    "skin_d": (_skin("507f2d", "38601f", "6fa53a"), .30, False),
    "rage": (_skin("8c3a2b", "5c2019", "ff8a3a"), .34, False),
    "rage_d": (_skin("5e231c", "3b1411", "8c3a2b"), .30, False),
    "rage_b": (_skin("b0603a", "8a3f28", "ffb04a"), .28, False),
    "coal": (_cloth("35303a", "17151b"), .30, False),
    "belly": (_skin("a9b86a", "8a9c50", "c6cf8c"), .28, False),
    "mouth": (_skin("6a1f2a", "45121b", "8f3440"), .20, False),
    "iron": (_plate("5d6675", "a7b2c4", "7a4a2c"), .40, False),
    "iron_d": (_plate("373d4a", "6b7487", "5e3a26"), .36, False),
    "blade": (_plate("aab6c8", "f2f7ff", "7d8798"), .22, False),
    "gold": (_plate("e3a52e", "ffe08a", "9c6215"), .38, False),
    "fur": (_fur("4b3222", "8a6442"), .26, False),
    "fur_l": (_fur("7b5b3c", "c09a6a"), .26, False),
    "leather": (_hide("6b4226", "472a17", "c79a5e"), .30, False),
    "cloth": (_cloth("a3262c", "5c1119"), .30, False),
    "cloth_d": (_cloth("6e1820", "3c0a10"), .30, False),
    "leaf": (_cloth("4f7a2c", "2f4f1c"), .30, False),
    "plum": (_cloth("5b3a86", "34205a"), .30, False),
    "wood": (_grain("6e4a2b", "422a17"), .26, False),
    "bone": (_grain("e9dcb8", "b39f74", 5), .26, False),
    "claw": (_grain("3a332c", "1d1915", 5), .26, False),
    "black": (_skin("1c1a20", "121015", "2a2730"), .15, False),
    "eye": (lambda x, y, rng: _rgb("ffd23a"), .10, True),
    "fire": (lambda x, y, rng: _mix(_rgb("ff7a1e"), _rgb("ffd84a"), rng.random()), .10, True),
    "ruby": (lambda x, y, rng: _mix(_rgb("e0202e"), _rgb("ff8a8a"), .8 if x + y in (3, 4) else 0), .30, True),
}

KING = sorted(MATERIALS)      # numbered first, so new materials never change the noise of the old ones


def _scales(base, dark, edge):
    """Overlapping scales, four texels wide, every other row shifted."""
    def paint(x, y, rng):
        row = y // 4
        u, v = (x + 2 * (row % 2)) % 4, y % 4
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .22)
        if v == 3 or v == 2 and u in (0, 3):
            c = _mix(c, _rgb(dark), .6)
        elif v == 0 and u in (1, 2):
            c = _mix(c, _rgb(edge), .35)
        return c
    return paint


def _marble(base, vein, dust):
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dust), rng.random() * .16)
        if (x * 2 + y * 3 + (y // 5) * 4) % 19 == 0:
            c = _mix(c, _rgb(vein), .4)
        return c
    return paint


def _web(base, dark, vein):
    """The skin of a wing: thin, with veins running to its edge."""
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .3)
        if (x + (y // 6)) % 6 == 0:
            c = _mix(c, _rgb(vein), .5)
        return c
    return paint


def _crystal(base, light):
    def paint(x, y, rng):
        t = ((x * 2 + y) % 9) / 9
        return _mix(_rgb(base), _rgb(light), .75 if t < .2 else .25 * t)
    return paint


def _wrap(base, dark):
    """Linen strips, wound unevenly."""
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .22)
        if (y + (x // 6)) % 4 == 3:
            c = _mix(c, _rgb(dark), .75)
        return c
    return paint


MATERIALS.update({
    # Golden Dunes
    "marble": (_marble("efe8d8", "b9a988", "cfc3a8"), .30, False),
    "marble_d": (_marble("c4b89f", "8f8167", "a69a80"), .30, False),
    "lapis": (_cloth("2b55c0", "15296f"), .30, False),
    "lapis_d": (_cloth("1c3a8c", "0f1d52"), .30, False),
    "sun": (lambda x, y, rng: _mix(_rgb("ffc73d"), _rgb("fff3b8"), rng.random() * .8), .08, True),
    "aqua": (lambda x, y, rng: _mix(_rgb("20c8c0"), _rgb("a8fff0"), .8 if x + y in (3, 4) else 0), .25, True),
    "linen": (_wrap("d9c8a0", "8f7a52"), .28, False),
    "linen_d": (_wrap("a8946a", "655232"), .28, False),
    "jackal": (_fur("24222c", "474252"), .26, False),
    "chitin": (_plate("b0641f", "e8a14a", "6e3410"), .36, False),
    "chitin_d": (_plate("74380f", "a85f22", "45200a"), .34, False),
    "tan": (_skin("b98258", "8d5c3a", "d6a077"), .30, False),
    "dune": (_cloth("c9803a", "8a4f1e"), .30, False),
    # Frozen Fjord
    "scale": (_scales("3f78c4", "234a86", "8fc4f2"), .30, False),
    "scale_d": (_scales("284f8f", "152c58", "4f86cc"), .28, False),
    "hail": (_scales("2a3656", "141b30", "5a74a8"), .30, False),
    "hail_d": (_scales("1b2440", "0c1122", "3b4d7c"), .28, False),
    "plate_i": (_grain("cfe6f2", "8db4cc", 6), .30, False),
    "web": (_web("5fb2d8", "3a7fae", "bfe9fa"), .22, False),
    "web_d": (_web("3c5f9c", "263f70", "7fd8ff"), .22, False),
    "ice": (_crystal("8fdcf2", "f4feff"), .25, False),
    "glow_i": (_crystal("5fe6ff", "f0ffff"), .12, True),
    "snow": (_fur("dfe9f0", "ffffff"), .28, False),
    "snow_d": (_fur("a9bccb", "d6e4ee"), .28, False),
    "skin_i": (_skin("5a86a8", "3d6283", "86b4d2"), .30, False),
    "skin_id": (_skin("3f6484", "2a4761", "5a86a8"), .30, False),
    "parka": (_hide("3d4f74", "263250", "c9d8ea"), .30, False),
    "parka_d": (_hide("7a4f38", "4c2f21", "e8c79a"), .30, False),
})


FIRST = KING + sorted(set(MATERIALS) - set(KING))      # the first three regions; later ones follow as declared


def _cracks(base, dark, glow):
    """Cooling lava: dark crust with thin burning cracks."""
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .4)
        if (x * 3 + y * 5 + (y // 4) * 3) % 23 == 0 or (x * 5 - y * 3) % 29 == 0:
            c = _mix(c, _rgb(glow), .75)
        return c
    return paint


def _spots(base, dark, spot):
    """The cap of a toadstool: pale warts on a shiny skin."""
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .2)
        for u, v, r in ((3, 4, 2.2), (11, 3, 1.7), (7, 10, 2.4), (14, 11, 1.6), (1, 13, 1.5)):
            if (x - u) ** 2 + (y - v) ** 2 < r * r:
                c = _mix(_rgb(spot), _rgb(base), rng.random() * .12)
        return c
    return paint


def _cane(base, dark, node):
    """Bamboo: long fibres and a pale ring at every joint."""
    def paint(x, y, rng):
        c = _mix(_rgb(base), _rgb(dark), rng.random() * .2)
        if x % 5 == 4:
            c = _mix(c, _rgb(dark), .4)
        if y % 8 == 6:
            c = _rgb(node)
        elif y % 8 == 7:
            c = _mix(c, _rgb(dark), .7)
        return c
    return paint


def _light(a, b):
    return lambda x, y, rng: _mix(_rgb(a), _rgb(b), rng.random() * .8)


MATERIALS.update({
    # Coral Reef
    "shell": (_scales("e0603c", "a83a28", "ffb08a"), .32, False),
    "shell_d": (_scales("a63c30", "6e2220", "e0724e"), .30, False),
    "deep": (_scales("2f4f9e", "1b2f66", "7fb0f0"), .32, False),
    "deep_d": (_scales("203468", "111d40", "4a70b4"), .30, False),
    "reef": (_scales("23a39a", "146a70", "7fe6cf"), .30, False),
    "reef_d": (_scales("176f78", "0d444f", "3fb0ac"), .28, False),
    "fin": (_web("f08a6a", "c0523f", "ffd0b0"), .22, False),
    "pearl": (_skin("eadfce", "c8b49e", "fff8ec"), .26, False),
    "coral": (_skin("ee7f8e", "bb4a66", "ffc4c4"), .30, False),
    "kelp": (_cloth("3d7a45", "1f4a30"), .30, False),
    "shark": (_skin("71859a", "4a5c70", "93a7ba"), .32, False),
    # Mushroom Forest
    "cap": (_spots("bb2f2f", "7e1a22", "f6ead2"), .30, False),
    "cap_v": (_spots("6b3b9a", "42216a", "b6ff8a"), .30, False),
    "cap_b": (_spots("b9773a", "7f4a22", "ecd0a0"), .30, False),
    "stalk": (_grain("e6d8bb", "b9a27c", 5), .28, False),
    "stalk_d": (_grain("b39c78", "7d6848", 5), .28, False),
    "gill": (_grain("e8b4a4", "a96a68", 2), .22, False),
    "moss": (_fur("4e7330", "8db04c"), .28, False),
    "moss_d": (_fur("324d22", "5b7d34"), .28, False),
    "bark": (_grain("6b5038", "3b2a1c", 3), .30, False),
    "spore": (_light("a6f04a", "f0ffb0"), .08, True),
    # Magma Forge
    "basalt": (_cracks("4a434b", "2b262d", "ff7a2a"), .34, False),
    "basalt_d": (_plate("352f38", "5b525e", "57291c"), .32, False),
    "magma": (_cracks("ff7a1e", "e2430f", "ffe070"), .06, True),
    "obsid": (_crystal("231a30", "7a5aa0"), .28, False),
    "imp": (_skin("b23a2c", "74211e", "e06a3e"), .32, False),
    "imp_d": (_skin("7a2622", "4b1517", "b23a2c"), .30, False),
    # Bamboo Grove
    "jade": (_marble("3fae7c", "bff5d2", "237a58"), .30, False),
    "jade_d": (_marble("22705a", "6fd0a0", "124a3e"), .30, False),
    "cream": (_fur("e9d7b4", "fff6e0"), .26, False),
    "cream_d": (_fur("c79b62", "ecca94"), .28, False),
    "bamboo": (_cane("8fb84a", "587a2a", "d6e69a"), .26, False),
    "bamboo_d": (_cane("5f8434", "38541e", "a6c06a"), .26, False),
    "straw": (_grain("d8b25a", "96733a", 2), .28, False),
    "silk": (_cloth("2f8f74", "16554a"), .30, False),
    "frog": (_skin("7fbf3c", "4f8a2a", "b8e070"), .32, False),
    "frog_d": (_skin("4d8630", "305a20", "7fbf3c"), .30, False),
    "foxfire": (_light("36e0a8", "d8fff0"), .08, True),
    # Crystal Caves
    "rock": (_marble("5d6078", "8f93ad", "44465c"), .34, False),
    "rock_d": (_marble("3d3f55", "666a86", "2a2b3d"), .32, False),
    "ame": (_crystal("8a4fd0", "e6c6ff"), .28, False),
    "ame_d": (_crystal("5a2f98", "b088e8"), .28, False),
    "prism": (_crystal("7fd8ea", "f6ffff"), .25, False),
    "glow_a": (_light("d050ff", "ffe0ff"), .08, True),
    "mole": (_fur("5b4a4e", "8c7674"), .28, False),
    # Storm Isles
    "feather": (_fur("3f5f94", "7fa4d6"), .28, False),
    "feather_d": (_fur("283e68", "4c6c9e"), .28, False),
    "storm": (_scales("4a4f94", "2b2d60", "98a0ee"), .30, False),
    "storm_d": (_scales("2c2e62", "181938", "5a60b0"), .28, False),
    "gale": (_scales("2c2a3c", "15141f", "7a70a8"), .30, False),
    "gale_d": (_scales("1c1a28", "0c0b13", "4a4468"), .28, False),
    "web_s": (_web("7c74d2", "4f489c", "ffe88a"), .22, False),
    "web_g": (_web("4b3c78", "2c2350", "fff07a"), .22, False),
    "beak": (_grain("e8a030", "a86418", 5), .26, False),
    "cloud": (_fur("8d99b4", "d8e0f0"), .30, False),
    "cloud_d": (_fur("4d5774", "8390ae"), .30, False),
    "bolt": (_light("ffe24a", "fffbe0"), .06, True),
    # Astral Ruins
    "void": (_cloth("3a2766", "1d1238"), .30, False),
    "void_d": (_cloth("1e1838", "0d0a1c"), .28, False),
    "night": (_plate("2d3560", "6b78b8", "4a2f70"), .34, False),
    "night_d": (_plate("1b2040", "3f4a80", "331f52"), .32, False),
    "moon": (_plate("c9cde6", "ffffff", "8a86b8"), .26, False),
    "star": (_light("58e8ff", "ffffff"), .06, True),
    "glow_v": (_light("a24dff", "f0ccff"), .08, True),
})


# The Colosseum champions: their hearts at the height of the pulse.
MATERIALS["bright"] = (_light("f4fff0", "ffffff"), .02, True)
# Veyra's flight feathers: blue without any violet, because violet panels between black bars read as a missing texture.
MATERIALS["plume"] = (_fur("5c8fd0", "b4dcf8"), .24, False)
MATERIALS["plume_d"] = (_fur("3c67a8", "7fb2e4"), .24, False)
MATERIALS["plume_g"] = (_fur("2f5590", "6fa8e8"), .24, False)


def textures():
    names = FIRST + [name for name in MATERIALS if name not in FIRST]
    for index, name in enumerate(names):
        paint, depth, _ = MATERIALS[name]
        rng = random.Random(400 + index)
        tile = Image.new("RGB", (16, 16))
        for y in range(16):
            for x in range(16):
                light = 1.12 - depth * (y / 15)
                if y == 0:
                    light += .12
                tile.putpixel((x, y), tuple(max(0, min(255, int(v * light))) for v in paint(x, y, rng)))
        path = os.path.join(PACK, "textures", "item", "legendy", "r_" + name + ".png")
        tile.save(path)


# ---------------------------------------------------------------- the builder


def shaded(texture, w, h, d, seed):
    """The six faces of a box, one texel per unit: sides start at the lit top row, the underside is dark."""
    def span(size, start):
        size = min(16, max(.5, size))
        return (start % (16 - size) if size < 16 else 0), size

    u = seed * 5 % 11
    faces = {}
    for face, (a, c) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h),
                         "up": (w, d), "down": (w, d)}.items():
        u0, uw = span(a, u)
        v0, vh = span(c, 0)
        if face == "up":
            vh = min(vh, 5)
        if face == "down":
            vh = min(vh, 4)
            v0 = 16 - vh
        faces[face] = {"texture": "#" + texture,
                       "uv": [round(v, 2) for v in (u0, v0, u0 + uw, v0 + vh)]}
    return faces


class Rig:
    """Bones in the order they were declared (a parent before its children) and the boxes of each."""

    def __init__(self, scale):
        self.scale = scale      # blocks per 16 units
        self.bones = {}         # name -> (parent, joint relative to the parent's joint)
        self.boxes = {}
        self.count = 0
        self.swap = {}

    def bone(self, name, parent, x, y, z):
        assert parent is None or parent in self.bones, parent
        self.bones[name] = (parent, (x, y, z))
        self.boxes[name] = []

    def pair(self, name, parent, x, y, z):
        """Two mirrored bones; the parent is mirrored too when it has sides."""
        for side, s in (("_r", 1), ("_l", -1)):
            self.bone(name + side, parent + side if parent + side in self.bones else parent, s * x, y, z)

    def b(self, bone, mat, x, y, z, w, h, d, r=None):
        """A box; r = (axis, angle) turns it around its own middle, r = (axis, angle, origin) around a point."""
        self.count += 1
        mat = self.swap.get(mat, mat)

        faces = shaded(mat, w, h, d, self.count)
        lo, hi = [x + 8, y + 8, z + 8], [x + w + 8, y + h + 8, z + d + 8]
        if not r:
            self._lift(bone, mat, lo, hi)
        assert min(lo) >= -16 and max(hi) <= 32, (bone, mat, lo, hi)
        e = {"from": [round(v, 3) for v in lo], "to": [round(v, 3) for v in hi], "faces": faces}
        if r:
            o = r[2] if len(r) > 2 else (x + w / 2, y + h / 2, z + d / 2)
            e["rotation"] = {"origin": [round(v + 8, 3) for v in o], "axis": r[0], "angle": r[1]}
        if MATERIALS[mat][2]:
            e["light_emission"] = 15
        self.boxes[bone].append(e)

    def _lift(self, bone, mat, lo, hi):
        """Two faces of different colours in one plane flicker, so the later box, the detail, stands out a hair."""
        for e in self.boxes[bone]:
            if "rotation" in e or e["faces"]["up"]["texture"] == "#" + mat:
                continue
            a, b = e["from"], e["to"]
            for axis in range(3):
                if any(min(hi[k], b[k]) - max(lo[k], a[k]) <= 0 for k in range(3) if k != axis):
                    continue
                if abs(lo[axis] - a[axis]) < .02:
                    lo[axis] = max(-16, a[axis] - .03)
                if abs(hi[axis] - b[axis]) < .02:
                    hi[axis] = min(32, b[axis] + .03)

    def m(self, bone, mat, x, y, z, w, h, d, r=None):
        """The box and its mirror image on the same bone."""
        self.b(bone, mat, x, y, z, w, h, d, r)
        self.b(bone, mat, -x - w, y, z, w, h, d, self._mirror(r))

    def p(self, bone, mat, x, y, z, w, h, d, r=None):
        """The box on the "_r" bone and its mirror image on the "_l" bone."""
        self.b(bone + "_r", mat, x, y, z, w, h, d, r)
        self.b(bone + "_l", mat, -x - w, y, z, w, h, d, self._mirror(r))

    @staticmethod
    def _mirror(r):
        if not r:
            return None
        out = (r[0], r[1] if r[0] == "x" else -r[1])
        return out + ((-r[2][0], r[2][1], r[2][2]),) if len(r) > 2 else out

    def write(self, key, table=True):
        for bone, boxes in self.boxes.items():
            name = key + "_" + bone
            mats = sorted({next(iter(e["faces"].values()))["texture"][1:] for e in boxes})
            model = {"textures": {m: "mchosting:item/legendy/r_" + m for m in mats}, "elements": boxes}
            _json(model, "models", "item", "legendy", name + ".json")
            _json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + name}},
                  "items", "legendy", name + ".json")
        if not table:
            return
        os.makedirs(TABLES, exist_ok=True)
        lines = ["# Generated by resourcepack/legendy_rigs.py - bones of a boss, parents before children.",
                 "# scale: blocks per 16 model units; then: bone parent x y z (joint from the parent's joint, in units)",
                 "scale %.3f" % self.scale]
        for bone, (parent, joint) in self.bones.items():
            lines.append("%s %s %.2f %.2f %.2f" % ((bone, parent or "-") + joint))
        with open(os.path.join(TABLES, key + ".txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")


def _json(value, *path):
    with open(os.path.join(PACK, *path), "w", encoding="utf-8") as f:
        json.dump(value, f, separators=(",", ":"))


# ---------------------------------------------------------------- the goblin king


# Phase II: the same body, scorched and glowing hot.
FURY = {"skin": "rage", "skin_d": "rage_d", "belly": "rage_b", "cloth": "coal", "cloth_d": "coal"}


def king(fury):
    """A hulking, hunched goblin king: long arms, a small mean head low between spiked shoulders, a two-handed axe.

    In fury (phase II) his iron glows, the crown burns and war paint covers his face.
    """
    k = Rig(1.55)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = FURY
    k.bone("hips", None, 0, 15.5, 0)
    k.bone("cloth", "hips", 0, 0, 5)
    k.bone("spine", "hips", 0, 2.5, 0)
    k.bone("chest", "spine", 0, 7, .5)
    k.bone("head", "chest", 0, 7.5, 5.5)
    k.bone("jaw", "head", 0, 1.6, 1.5)
    k.pair("ear", "head", 5.2, 5.6, .5)
    k.pair("arm", "chest", 9.6, 6.5, .5)
    k.pair("fore", "arm", 1.2, -10, 0)
    k.bone("axe", "fore_r", .6, -10.4, 1)
    k.bone("cape", "chest", 0, 8, -6.2)
    k.bone("cape2", "cape", 0, -13, 0)
    k.pair("thigh", "hips", 4.6, -.6, .3)
    k.pair("shin", "thigh", .4, -6.6, 0)
    k.pair("foot", "shin", 0, -5.4, 0)
    hot = "fire" if fury else "gold"
    trim = "cloth" if not fury else "fire"

    # hips: a wide belt with a skull buckle, tassets on the sides
    b("hips", "leather", -7, -2.6, -4.6, 14, 4.6, 9.6)
    b("hips", "fur", -6.4, -4.2, -4, 12.8, 2.6, 8.4)
    b("hips", "gold", -7.3, 1.2, -4.9, 14.6, 1, 10.2)
    b("hips", "bone", -2.4, -2.6, 4.6, 4.8, 4.4, 1.8)
    b("hips", "bone", -1.7, -3.8, 4.8, 3.4, 1.6, 1.3)
    m("hips", "black", .5, -1, 6.1, 1.3, 1.3, .5)
    b("hips", "black", -.4, -2.3, 6.1, .8, .9, .5)
    m("hips", "iron_d", 6.2, -5.4, -3.4, 1.8, 6.4, 6.8, ("z", 22.5, (7, 1, 0)))
    m("hips", "gold", 6.3, -5.7, -3.6, 1.9, .9, 7.2, ("z", 22.5, (7, 1, 0)))
    # loincloth, front only: it swings with the steps
    b("cloth", "cloth", -3, -9.4, -.6, 6, 8, .9)
    b("cloth", "cloth_d", -3, -10.8, -.6, 1.6, 1.6, .9)
    b("cloth", "cloth", -.6, -11.4, -.6, 1.8, 2.2, .9)
    b("cloth", "cloth_d", 1.6, -10.4, -.6, 1.4, 1.2, .9)
    b("cloth", "gold", -3.2, -3.4, -.4, 6.4, .9, 1)

    # belly: bare, round, with a scar
    b("spine", "skin", -7.2, -2, -4.6, 14.4, 9.6, 9.4)
    b("spine", "belly", -5.6, -1.6, 4.2, 11.2, 8.2, 2.2)
    b("spine", "belly", -4.4, -.8, 6, 8.8, 6, 1.1)
    b("spine", "skin_d", -.4, .6, 7, .8, .9, .3)
    b("spine", "mouth", 1.6, 2.6, 6.95, 3.6, .5, .3, ("z", 22.5))
    b("spine", "skin_d", -6.4, -1.4, -5.4, 12.8, 8, 1.4)

    # chest: heavy shoulders leaning over the belly, crossed straps, fur mantle
    b("chest", "skin", -9.4, -1.6, -5.6, 18.8, 9.8, 10.4)
    m("chest", "belly", .4, .6, 4.4, 7, 5.4, 1.5)
    b("chest", "skin_d", -.5, .4, 4.5, 1, 6, 1)
    b("chest", "skin_d", -7, -2.4, -4.6, 14, 1.6, 9)
    b("chest", "leather", -9, 2.6, 5.5, 18, 1.8, .8, ("z", 22.5))
    b("chest", "leather", -9, 2.6, 5.3, 18, 1.8, .8, ("z", -22.5))
    b("chest", "iron", -2, 1.8, 5.8, 4, 4, 1.1, ("z", 45))
    b("chest", "ruby", -1, 2.8, 6.6, 2, 2, .6, ("z", 45))
    b("chest", "fur", -10.2, 6.2, -6.6, 20.4, 3.6, 11)
    b("chest", "fur_l", -8, 8.6, -7, 16, 2.4, 8.6)
    for i in range(7):
        x = -9.6 + i * 2.8
        b("chest", ("fur_l", "fur")[i % 2], x, 4.2 - (i * 3) % 3 * .5, 4 - (abs(i - 3) == 0) * .3, 2.4, 3.6, 1.3)
        b("chest", ("fur", "fur_l")[i % 2], x, 3.2 - (i * 2) % 3 * .6, -7.3, 2.4, 5, 1.3)
    # a trophy chain of teeth
    for i in range(5):
        x = -4.4 + i * 2
        b("chest", "bone", x, 4.6 - (2 - abs(i - 2)) * .8, 5.7, .9, 2, .8)

    # head: wide and flat, hanging forward, a heavy brow and a hooked nose
    b("head", "skin", -5.2, 1.2, -3.4, 10.4, 7.6, 8.6)
    b("head", "skin", -4.4, 8, -2.8, 8.8, 1.8, 7)
    b("head", "skin_d", -5.6, 6.2, 3.8, 11.2, 1.9, 2.3)
    m("head", "skin_d", .5, 5.7, 4.7, 4.8, 1.5, 1.7, ("z", 22.5))
    m("head", "skin", 3.2, 1.8, 4.6, 2.2, 2.6, 1.4)
    m("head", "black", 1.1, 4.1, 5, 3, 2.1, .5)
    m("head", "eye", 1.6, 4.3, 5.25, 1.8, 1.1, .4)
    m("head", "black", 1.9, 4.4, 5.45, .5, .9, .4)
    b("head", "skin", -1.3, 3, 5, 2.6, 3.9, 2)
    b("head", "skin", -1.6, 2.2, 6, 3.2, 2.2, 2.4)
    b("head", "skin_d", -.9, 1.4, 6.8, 1.8, 1.2, 1.4)
    m("head", "black", .5, 2.1, 7.9, .7, .7, .6)
    b("head", "mouth", -4, .9, -1, 8, .8, 6)
    for x in (-3.4, -1.2, .4, 2.4):
        b("head", "bone", x, .1, 4.6, 1, 1.3, .8)
    b("head", "skin_d", -3.4, 0, -3, 6.8, 2, 4)
    # crown: a crude iron band with uneven spikes, bent gold over it
    b("head", "iron_d", -5, 8.4, -3.6, 10, 2, 8.6)
    b("head", hot, -5.2, 9.9, -3.8, 10.4, .8, 9)
    for x, h, tilt in ((-4.9, 3, 22.5), (-2.6, 4.2, 0), (-.7, 5.8, 0), (1.6, 3.8, 0), (3.6, 3.4, -22.5)):
        b("head", "gold", x, 10, 4, 1.4, h, 1.2, ("z", tilt) if tilt else None)
        b("head", "gold", x + .3, 10 + h, 4.2, .8, 1, .8, ("z", tilt, (x + .7, 10 + h / 2, 4.6)) if tilt else None)
    for z in (-3.4, -.6, 2):
        m("head", "gold", 4, 10, z, 1.2, 2.6 + (z == -.6) * 1.2, 1.2)
    b("head", "gold", -2.4, 10, -3.8, 4.8, 2.4, 1.1)
    b("head", "ruby", -1, 8.7, 4.9, 2, 1.7, .6)
    if fury:
        for x, h in ((-4.6, 3.4), (-2.3, 5), (-.4, 6.6), (1.9, 4.8), (3.8, 3.6)):
            b("head", "fire", x, 11, 3.6, .9, h, .9)
            b("head", "fire", x - .5, 11, -2.6, 1.3, h * .7, 1.3)
        b("spine", "fire", -3.6, 1.2, 7, 2.6, .5, .3, ("z", -22.5))
        b("spine", "fire", -1.4, 3.4, 7, 2, .5, .3, ("z", 45))
        m("chest", "fire", 3.4, 2.2, 5.8, 3, .5, .3, ("z", 45))
        p("fore", "fire", -1.4, -11.6, 3.3, .5, 3.4, .3)
        p("fore", "fire", 1.2, -11.4, 3.3, .5, 2.8, .3)

    # lower jaw: an underbite with two tusks
    b("jaw", "skin", -4.6, -3, -2, 9.2, 3, 7)
    b("jaw", "skin_d", -3.4, -4, -.6, 6.8, 1.4, 5)
    b("jaw", "mouth", -3.8, -.3, -1.4, 7.6, .5, 5.8)
    m("jaw", "bone", 2.9, -1.2, 4.4, 1.5, 3.6, 1.4)
    m("jaw", "bone", 3.2, 2, 4.6, 1, 1.7, 1, ("z", -22.5))
    m("jaw", "bone", .5, -.6, 4.4, 1, 1.4, .8)
    b("jaw", "black", -1.3, -5.6, 3, 2.6, 2.6, 1.4)
    b("jaw", "gold", -1.5, -4.4, 2.9, 3, .8, 1.7)
    b("jaw", "black", -.7, -7, 3.2, 1.4, 1.8, 1)

    # ears: long, tapered, torn, one with rings
    p("ear", "skin", -.6, -1.6, -.9, 4, 3.8, 1.8)
    p("ear", "belly", .2, -.9, .6, 3, 2.3, .5)
    p("ear", "skin", 3, -.9, -.8, 3.4, 2.9, 1.6)
    p("ear", "skin_d", 6, -.2, -.6, 2.6, 1.9, 1.2)
    p("ear", "skin_d", 8.2, .5, -.4, 1.8, .9, .8)
    b("ear_r", "gold", 4, -1.8, -.3, 1.2, 1.4, .5)
    b("ear_r", "gold", 6.4, -1, -.3, .9, 1.2, .5)

    # upper arms with spiked pauldrons
    p("arm", "skin", -2.6, -9.6, -2.6, 6, 11, 5.6)
    p("arm", "skin_d", -2.2, -10.4, -2.2, 5.2, 2, 4.8)
    p("arm", "iron", -2.8, .4, -4, 7.6, 3.6, 8.4)
    p("arm", "iron_d", 1.6, -3, -4.2, 4, 4.6, 8.8, ("z", 22.5, (2, 1, 0)))
    p("arm", hot, 2.2, -3.6, -4.4, 3.9, 1, 9.2, ("z", 22.5, (2, 1, 0)))
    p("arm", "iron", -2.2, 3.6, -3, 5.8, 1.4, 6.4)
    p("arm", "bone", .2, 4.6, -1.2, 2, 4, 2, ("z", -22.5))
    p("arm", "bone", .9, 8, -.8, 1.2, 2.4, 1.2, ("z", -22.5))
    p("arm", "bone", 3.6, 2.8, -.9, 1.7, 3.2, 1.7, ("z", -45))
    p("arm", "leather", -2.8, -5.2, -2.8, 6.3, 1.2, 6)

    # forearms wider than the upper arms, and huge fists
    p("fore", "skin", -3, -7.6, -3, 6.6, 8.6, 6.4)
    p("fore", "leather", -3.4, -7, -3.4, 7.4, 5.2, 7.2)
    p("fore", "iron", 1.6, -6.8, -3, 2.9, 5, 6.4)
    p("fore", hot, -3.6, -2.4, -3.6, 7.8, .9, 7.6)
    p("fore", "bone", 4, -5.8, -.7, 2, 1.4, 1.4)
    p("fore", "bone", 4, -3.6, -.7, 1.7, 1.2, 1.4)
    p("fore", "skin", -2.8, -12.4, -2.6, 6, 5.4, 6)
    for i in range(3):
        p("fore", "skin_d", -2.9 + i * 2.1, -13.2, 1.6, 1.8, 3.8, 2.6)
        p("fore", "claw", -2.6 + i * 2.1, -13.9, 3, 1.2, 1.4, 1.5)
    p("fore", "skin_d", -3.6, -11.6, -.6, 1.8, 3.4, 2.6)

    # axe: the haft runs forward (+z) out of the fist, the big blade points down, a spike backs it
    b("axe", "wood", -.9, -.9, -14, 1.8, 1.8, 36)
    b("axe", "leather", -1.1, -1.1, -4, 2.2, 2.2, 8)
    b("axe", "iron", -1.3, -1.3, -15, 2.6, 2.6, 2.4)
    b("axe", "iron_d", -1.6, -2.4, 14.4, 3.2, 4.8, 6)
    b("axe", hot, -1.8, -1.2, 13.6, 3.6, 2.4, 1)
    b("axe", hot, -1.8, -1.2, 20.2, 3.6, 2.4, 1)
    for i in range(4):
        b("axe", ("iron", "iron_d")[i % 2], -1 + i * .12, -4.6 - i * 2.2, 14.2 - i * 1.5, 2 - i * .24, 2.6, 5.2 + i * 3)
    b("axe", "blade", -.5, -13, 8, 1, 2, 16)
    b("axe", "blade", -.5, -11.6, 6.8, 1, 2.4, 2.2)
    b("axe", "blade", -.5, -11.6, 23.1, 1, 3.4, .8)
    b("axe", "iron", -.8, 2, 16, 1.6, 2.4, 2.8)
    b("axe", "blade", -.5, 4, 16.6, 1, 2.6, 1.6)
    b("axe", "cloth", -1.2, -1.4, 11.4, 2.4, 2.6, 1.6)
    if fury:
        b("axe", "fire", -.7, -13.7, 7.6, 1.4, .9, 16.4)
        b("axe", "fire", -1.25, -7, 13, 2.5, .8, 8)

    # cape in two halves, so it bends
    b("cape", "cloth", -8, -13, -1, 16, 13, 1.1)
    b("cape", "cloth_d", -8.4, -12.6, -1.3, 1.6, 11, 1.6)
    b("cape", "cloth_d", 6.8, -12.6, -1.3, 1.6, 11, 1.6)
    b("cape", "gold", -3, -8, -1.4, 6, 1, .6)
    b("cape", "gold", -2, -7, -1.4, 1, 3, .6)
    b("cape", "gold", -.5, -7, -1.4, 1, 4, .6)
    b("cape", "gold", 1, -7, -1.4, 1, 3, .6)
    b("cape2", "cloth", -8, -5, -1, 16, 5.4, 1)
    for i, h in enumerate((4, 2.4, 5, 3, 4.6, 1.8)):
        b("cape2", ("cloth", "cloth_d")[i % 2], -8 + i * 2.7, -5 - h, -1, 2.5, h + .2, .95)

    # legs: short, bent, with iron knees and clawed feet
    p("thigh", "skin", -2.8, -6.8, -3, 5.8, 7.8, 6.2)
    p("thigh", "fur", -3.1, -3.6, -3.3, 6.4, 4.6, 6.8)
    p("thigh", "fur_l", -3.1, -4.8, -3.3, 2, 1.6, 6.8)
    p("thigh", "fur_l", 1, -4.6, -3.3, 2.1, 1.4, 6.8)
    p("shin", "skin_d", -2.4, -5.4, -2.6, 4.8, 6.4, 5)
    p("shin", "iron", -2.8, -1.4, 1.2, 5.6, 3.8, 2.6)
    p("shin", "bone", -.7, -.4, 3.4, 1.4, 1.4, 1.8)
    p("shin", "leather", -2.8, -5, -3, 5.6, 2.4, 5.8)
    p("foot", "skin", -3, -3.2, -3, 6, 3.4, 8.4)
    p("foot", "skin_d", -2.8, -3.2, 4.8, 5.6, 2.2, 2)
    for i in range(3):
        p("foot", "claw", -2.7 + i * 2, -3.2, 6.2, 1.4, 1.5, 1.9)
    return k


# File of every boss that is not drawn here, by the name of its models.
DRAWN = dict(avar="legendy_avar", skeld="legendy_skeld", crab="legendy_crab", mother="legendy_mother",
             kragor="legendy_kragor", kitsune="legendy_kitsune", geode="legendy_geode", veyra="legendy_veyra",
             nox="legendy_nox")


def bosses():
    import importlib

    def drawing(module):
        return lambda fury: importlib.import_module(module).draw(Rig, fury)

    return {"king": king, **{key: drawing(module) for key, module in DRAWN.items()}}


def build():
    textures()
    drawn = bosses()
    for key, draw in drawn.items():
        draw(True).write(key + "_fury")
        draw(False).write(key)
    # Both phases share one skeleton.
    for key in drawn:
        os.remove(os.path.join(TABLES, key + "_fury.txt"))


if __name__ == "__main__":
    build()
