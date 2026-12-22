"""Armour sets of Legendy (proposal): the pictures the game draws on the player's body and a 3D helmet for each set.

The game's armour picture is 64x32; ours is four times larger (256x128). `body(name)` gives the two layers
(humanoid: chest, arms and boots; humanoid_leggings: hips and legs) and `helmet(name)` the boxes of the helmet in the
units of headwear.py: the head is the cube from 4 to 12, the face looks north (z=4).

Nothing here is part of the pack yet. Run it for the preview sheets:

    python3 resourcepack/legendy_armor.py <folder>
"""

import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import render3d
from headwear import both
from wearables import _limb, ramp

Z = 4
S = 4 * Z  # side of a limb
H = 12 * Z  # height of a limb or of the body

# Bonuses of the proposal. They take over from the weapon paths Sila (+15% damage) and Skupienie (-20% cooldowns), which
# go away together with the arrival of the armour (Fiq 2026-12-23), so a full set is worth about as much as Sila was.
SETS = {
    "goblin": {"name": "Zbroja Króla Goblinów", "from": "za darmo po wygraniu lochu 1", "style": "NA START",
               "color": "#8ED35A", "piece": "+2% obrażeń, +1 HP", "total": "8% i 4", "full": "kolejne +2% obrażeń"},
    "skeld": {"name": "Łuski Skelda", "from": "Kraina Lodu • lochy 11–15", "style": "SKUPIENIE",
              "color": "#8FDCFF", "piece": "+6% mocy umiejętności i ULT", "total": "24%",
              "full": "odnowienie umiejętności −20%"},
    "zarodnik": {"name": "Szata Matki Zarodników", "from": "Grzybowy Las • lochy 21–25", "style": "ŻYCIE",
                 "color": "#FF8A7A", "piece": "+4 HP", "total": "16", "full": "+8 HP po każdej wygranej sali"},
    "kragor": {"name": "Pancerz Kragora", "from": "Kuźnia Magmy • lochy 26–30", "style": "SIŁA",
               "color": "#FF9A3A", "piece": "+3% obrażeń", "total": "12%", "full": "kolejne +3% obrażeń"},
    "kitsune": {"name": "Strój Jadeitowej Kitsune", "from": "Bambusowy Gaj • lochy 31–35", "style": "SZYBKOŚĆ",
                "color": "#4FE0B0", "piece": "+2,5% szybkości", "total": "10%", "full": "unik wraca 20% szybciej"},
    "nox": {"name": "Całun Noxa", "from": "Astralne Ruiny • lochy 46–50", "style": "KRYTYKI",
            "color": "#C79BFF", "piece": "+4% szansy na krytyk", "total": "16%", "full": "krytyk bije ×2 zamiast ×1,6"},
}

GOLD = ramp("#7a4a0c", "#b87a18", "#e8b434", "#ffe486")
LEATHER = ramp("#2c1a0e", "#4a2e18", "#6a4424", "#8a5e34")
MOSS = ramp("#20381a", "#325826", "#4a7c34", "#6ea648")
CREAM = ramp("#8c7c64", "#b8a688", "#dccdb0", "#f6ecd6")
ICE = ramp("#1c4470", "#2e6ea4", "#5aa6d8", "#a4dcf8")
FROST = ramp("#8cb4d0", "#b8d8ea", "#e0f2fb", "#ffffff")
RED = ramp("#5c1014", "#8e1a1c", "#c42c28", "#ea5444")
BASALT = ramp("#15121a", "#221e28", "#332d3a", "#4a4252")
LAVA = ramp("#b83206", "#f0660c", "#ffa020", "#ffe070")
VIOLET = ramp("#241640", "#3a2466", "#563690", "#7a52bc")
WHITE = ramp("#9a9caa", "#c4c4cc", "#e6e2dc", "#fffaf0")
JADE = ramp("#0c4a3c", "#127058", "#1e9a78", "#4cd0a4")
NIGHT = ramp("#0c0a1c", "#16122e", "#221c46", "#322a62")
SILVER = ramp("#4c5068", "#7c82a0", "#b4bad2", "#eef0ff")
GLOW = {"skeld": (190, 250, 255, 255), "zarodnik": (190, 255, 90, 255), "kragor": (255, 214, 90, 255),
        "kitsune": (120, 255, 214, 255), "nox": (238, 150, 255, 255), "goblin": (255, 90, 70, 255)}


class Face:
    """One side of a limb or of the body, drawn in texture pixels from its top left corner."""

    def __init__(self, sheet, x, y, w, rnd, side):
        self.sheet, self.x, self.y, self.w, self.rnd, self.side = sheet, x, y, w, rnd, side
        self.d = ImageDraw.Draw(sheet)

    def rect(self, x0, y0, x1, y1, color):
        x0, x1, y0, y1 = max(0, x0), min(self.w - 1, x1), max(0, y0), min(H - 1, y1)
        if x0 <= x1 and y0 <= y1:
            self.d.rectangle((self.x + x0, self.y + y0, self.x + x1, self.y + y1), fill=color)

    def dot(self, x, y, color):
        self.rect(x, y, x, y, color)

    def cloth(self, y0, y1, r, fold=5, x0=0, x1=None):
        """Fabric or hide: soft vertical folds."""
        x1 = self.w - 1 if x1 is None else x1
        for x in range(x0, x1 + 1):
            wave = 0.5 + 0.5 * math.sin((x + 1.5) * 2 * math.pi / fold)
            for y in range(y0, y1 + 1):
                v = 0.9 + 1.3 * wave - 0.5 * (y - y0) / max(1, y1 - y0) + self.rnd.random() * 0.5
                self.dot(x, y, r[max(0, min(3, int(v)))])

    def plate(self, x0, y0, x1, y1, r, tone=2):
        """A solid plate: light top edge, dark lower edge, a little wear."""
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                shade = tone - (1 if (y - y0) > (y1 - y0) * 0.62 else 0)
                if self.rnd.random() < 0.07:
                    shade -= 1
                self.dot(x, y, r[max(0, shade)])
        self.rect(x0, y0, x1, y0, r[3])
        self.rect(x0, y0, x0, y1, r[min(3, tone + 1)] if tone < 2 else r[2])
        self.rect(x0, y1, x1, y1, r[0])
        self.rect(x1, y0, x1, y1, r[0])

    def band(self, y, h, r):
        self.rect(0, y, self.w - 1, y + h - 1, r[2])
        self.rect(0, y, self.w - 1, y, r[3])
        self.rect(0, y + h - 1, self.w - 1, y + h - 1, r[0])

    def scales(self, y0, y1, r, size=8, alt=None):
        """Rows of overlapping scales, drawn from the bottom up."""
        rows = list(range(y0, y1 + 1, size // 2 + 1))
        for i, y in reversed(list(enumerate(rows))):
            for x in range(-size // 2 if i % 2 else 0, self.w, size):
                use = alt if alt and self.rnd.random() < 0.16 else r
                for dy in range(size):
                    cut = [0, 0, 0, 0, 0, 1, 2, 3][min(7, dy * 8 // size)]
                    if y + dy <= y1:
                        self.rect(x + cut, y + dy, x + size - 1 - cut, y + dy, use[max(0, 2 - dy * 3 // size)])
                        if x + cut >= 0:
                            self.dot(x + cut, y + dy, use[3] if dy < size * .6 else use[1])
                        self.dot(x + size - 1 - cut, y + dy, use[0])

    def crack(self, x, y, end, r):
        """A glowing crack running down."""
        while y <= end:
            self.dot(x, y, r[3 if self.rnd.random() < .4 else 2])
            self.dot(x + 1, y, r[1])
            if self.rnd.random() < .5:
                x += self.rnd.choice((-1, 1))
                self.dot(x, y, r[2])
            y += 1

    def gem(self, cx, cy, n, glow, rim):
        for dy in range(-n - 1, n + 2):
            w = n + 1 - abs(dy)
            self.rect(cx - w, cy + dy, cx + w - 1, cy + dy, rim[1 if dy > 0 else 3])
        for dy in range(-n, n + 1):
            w = n - abs(dy)
            if w > 0:
                self.rect(cx - w, cy + dy, cx + w - 1, cy + dy, glow)
        self.rect(cx - 1, cy - n + 1, cx - 1, cy - 1, (255, 255, 255, 255))

    def spots(self, y0, y1, count, color, big=3):
        for _ in range(count):
            n = self.rnd.randint(2, big)
            x, y = self.rnd.randrange(0, max(1, self.w - n)), self.rnd.randrange(y0, max(y0 + 1, y1 - n))
            self.rect(x, y, x + n - 1, y + n - 1, color)
            self.dot(x + n - 1, y + n - 1, CREAM[1])


def wrap(sheet, u, wide, rnd):
    """The four sides of a box in the picture: outer, front, inner, back."""
    x = u * Z
    out = {}
    for side, w in (("outer", S), ("front", wide), ("inner", S), ("back", wide)):
        out[side] = Face(sheet, x, 20 * Z, w, rnd, side)
        x += w
    return out


def caps(sheet, u, wide, r, bottom):
    """The top and the bottom of a box."""
    d = ImageDraw.Draw(sheet)
    for i, color in enumerate((r[2], bottom[0])):
        x = u * Z + S + i * wide
        d.rectangle((x, 16 * Z, x + wide - 1, 20 * Z - 1), fill=color)
        if i == 0:
            d.rectangle((x, 16 * Z, x + wide - 1, 16 * Z + 1), fill=r[3])


def body(name):
    """The two armour pictures of a set: (humanoid, humanoid_leggings)."""
    rnd = random.Random(name)
    top = Image.new("RGBA", (64 * Z, 32 * Z), (0, 0, 0, 0))
    low = Image.new("RGBA", (64 * Z, 32 * Z), (0, 0, 0, 0))
    chest, arm, boot = wrap(top, 16, 2 * S, rnd), wrap(top, 40, S, rnd), wrap(top, 0, S, rnd)
    hips, leg = wrap(low, 16, 2 * S, rnd), wrap(low, 0, S, rnd)
    main = {"goblin": LEATHER, "skeld": ICE, "zarodnik": RED, "kragor": BASALT, "kitsune": WHITE, "nox": NIGHT}[name]
    caps(top, 16, 2 * S, main, main)
    caps(top, 40, S, {"goblin": GOLD, "kitsune": JADE, "nox": SILVER, "skeld": FROST}.get(name, main), LEATHER)
    caps(top, 0, S, main, main)
    glow = GLOW[name]
    globals()["_" + name](chest, arm, boot, hips, leg, glow)
    if name in ("goblin", "zarodnik"):  # bare hands: the player's own skin shows
        ImageDraw.Draw(top).rectangle((40 * Z + 2 * S, 16 * Z, 40 * Z + 3 * S - 1, 20 * Z - 1), fill=(0, 0, 0, 0))
        for f in arm.values():
            f.rect(0, 42, f.w - 1, 47, (0, 0, 0, 0))
    return top, low


def _goblin(chest, arm, boot, hips, leg, glow):
    for side, f in chest.items():
        f.cloth(0, 47, MOSS, 6)
        if side in ("front", "back"):
            f.plate(3, 2, 28, 30, LEATHER)
            for x in (6, 25):
                for y in (6, 14, 22):
                    f.rect(x, y, x + 1, y + 1, GOLD[3])
            for i in range(26):  # a strap across
                f.rect(3 + i, 3 + i, 6 + i, 4 + i, LEATHER[0])
                f.rect(3 + i, 2 + i, 6 + i, 2 + i, LEATHER[3])
            if side == "front":
                f.gem(16, 16, 4, glow, GOLD)
        f.band(33, 7, LEATHER)
        if side == "front":
            f.plate(11, 31, 20, 41, GOLD)
            f.rect(14, 34, 17, 38, LEATHER[0])
        for x in range(0, f.w, 6):  # a ragged hem
            f.rect(x, 44 + (x // 6) % 2 * 2, x + 3, 47, MOSS[0])
    for f in arm.values():
        f.cloth(12, 30, MOSS, 5)
        f.plate(0, 0, f.w - 1, 12, GOLD)
        f.rect(6, 4, 9, 7, GOLD[0])
        f.rect(7, 4, 8, 6, glow)
        f.plate(0, 28, f.w - 1, 41, LEATHER)
        f.band(31, 3, GOLD)
        f.band(37, 3, GOLD)
    for f in hips.values():
        f.cloth(24, 47, LEATHER, 6)
    for side, f in leg.items():
        f.cloth(0, 34, LEATHER, 6)
        if side in ("front", "outer"):
            f.plate(2, 14, 11, 23, MOSS)  # a patch with stitches
            for x in range(2, 12, 3):
                f.dot(x, 13, CREAM[2])
                f.dot(x, 24, CREAM[2])
    for side, f in boot.items():
        f.plate(0, 30, f.w - 1, 47, LEATHER, 1)
        f.band(28, 5, MOSS)
        f.band(43, 5, LEATHER)
        if side == "front":
            f.plate(3, 38, 12, 43, GOLD)


def _fur(f, y0, y1):
    for x in range(0, f.w, 2):
        end = y1 - f.rnd.randint(0, 3)
        f.rect(x, y0, x + 1, end, FROST[f.rnd.choice((2, 3, 2))])
        f.rect(x, end, x + 1, end, FROST[0])


def _skeld(chest, arm, boot, hips, leg, glow):
    for side, f in chest.items():
        f.scales(0, 47, ICE, 8, FROST)
        if side == "front":
            for i, y in enumerate(range(10, 46, 6)):  # the pale belly of a dragon
                w = 7 - (i > 3)
                f.plate(16 - w, y, 15 + w, y + 5, FROST)
            f.gem(16, 16, 5, glow, SILVER)
        if side == "back":
            for y in range(12, 46, 8):  # a crest along the spine
                f.gem(16, y, 3, glow, FROST)
        _fur(f, 0, 11 if side in ("front", "back") else 8)
    for side, f in arm.items():
        f.scales(10, 32, ICE, 8, FROST)
        _fur(f, 0, 13)
        f.plate(0, 30, f.w - 1, 43, ICE)
        f.plate(3, 27, 12, 37, FROST)
        f.rect(7, 29, 8, 34, glow)
        f.rect(0, 44, f.w - 1, 47, ICE[0])
        for x in range(1, f.w, 4):
            f.rect(x, 44, x + 1, 47, FROST[3])
    for f in hips.values():
        f.scales(22, 47, ICE, 8)
        f.band(38, 5, SILVER)
    for side, f in leg.items():
        f.scales(0, 40, ICE, 8, FROST)
        if side == "front":
            f.plate(2, 16, 13, 27, FROST)
            f.rect(7, 18, 8, 24, glow)
    for side, f in boot.items():
        f.plate(0, 31, f.w - 1, 47, ICE)
        _fur(f, 27, 35)
        if side in ("front", "outer"):
            for x in range(1, f.w, 5):
                f.rect(x, 43, x + 2, 47, FROST[3])
                f.rect(x, 43, x, 47, FROST[1])


def _zarodnik(chest, arm, boot, hips, leg, glow):
    for side, f in chest.items():
        f.cloth(0, 47, CREAM, 4)
        f.rect(0, 0, f.w - 1, 15, RED[2])
        for x in range(f.w):  # a short cape of a mushroom cap with a scalloped edge
            end = 15 + int(3 * abs(math.sin(x * math.pi / 8)))
            f.rect(x, 0, x, end, RED[2 if x % 8 not in (0, 7) else 1])
            f.dot(x, end, RED[0])
        f.rect(0, 0, f.w - 1, 1, RED[3])
        f.spots(3, 14, 5 if f.w > S else 2, CREAM[3], 4)
        f.band(32, 6, LEATHER)
        if side == "front":
            f.plate(12, 30, 19, 39, GOLD)
            f.gem(16, 35, 3, glow, GOLD)
            for x, y in ((5, 24), (25, 26)):  # vials with glowing spores
                f.rect(x, y - 1, x + 2, y - 1, LEATHER[3])
                f.rect(x, y, x + 2, y + 5, glow)
                f.dot(x, y, (255, 255, 255, 255))
        for _ in range(8):
            f.dot(f.rnd.randrange(f.w), f.rnd.randrange(20, 47), glow)
    for f in arm.values():
        f.cloth(10, 41, CREAM, 4)
        f.rect(0, 0, f.w - 1, 13, RED[2])
        f.rect(0, 0, f.w - 1, 1, RED[3])
        f.rect(0, 13, f.w - 1, 14, RED[0])
        f.spots(2, 13, 3, CREAM[3], 4)
        f.plate(0, 31, f.w - 1, 41, MOSS)
        f.band(29, 3, LEATHER)
        f.rect(4, 35, 5, 36, glow)
        f.rect(10, 37, 11, 38, glow)
    for f in hips.values():
        f.cloth(22, 47, CREAM, 4)
    for f in leg.values():
        f.cloth(0, 40, CREAM, 4)
        f.rect(0, 20, f.w - 1, 23, RED[2])
        f.rect(0, 23, f.w - 1, 23, RED[0])
        for x in range(1, f.w, 5):
            f.rect(x, 21, x + 1, 22, CREAM[3])
        for x in range(0, f.w, 4):
            f.rect(x + 1, 24, x + 1, 25 + f.rnd.randint(1, 5), MOSS[2])
    for f in boot.values():
        f.plate(0, 30, f.w - 1, 47, LEATHER)
        f.band(28, 5, MOSS)
        f.rect(0, 44, f.w - 1, 47, LEATHER[0])
        f.rect(3, 38, 5, 40, RED[3])
        f.rect(4, 41, 4, 42, CREAM[3])


def _kragor(chest, arm, boot, hips, leg, glow):
    for side, f in chest.items():
        f.rect(0, 0, f.w - 1, 47, LAVA[1])
        if side in ("front", "back"):
            for box in ((0, 0, 14, 17), (17, 0, 31, 17), (0, 20, 8, 33), (23, 20, 31, 33), (11, 26, 20, 35),
                        (0, 36, 14, 47), (17, 38, 31, 47)):
                f.plate(*box, BASALT)
            f.gem(16, 19, 6, glow, LAVA)
            f.crack(5, 3, 14, LAVA)
            f.crack(25, 6, 16, LAVA)
        else:
            for box in ((0, 0, 15, 12), (0, 15, 15, 28), (0, 31, 15, 47)):
                f.plate(*box, BASALT)
            f.crack(8, 16, 26, LAVA)
    for side, f in arm.items():
        f.rect(0, 0, f.w - 1, 47, LAVA[1])
        f.plate(0, 0, 15, 15, BASALT)
        f.plate(1, 18, 14, 27, VIOLET, 1)
        f.plate(0, 30, 15, 47, BASALT)
        f.crack(4, 2, 12, LAVA)
        f.crack(10, 31, 42, LAVA)
        f.rect(0, 16, 15, 16, LAVA[3])
    for f in hips.values():
        f.plate(0, 22, f.w - 1, 47, BASALT, 1)
    for side, f in leg.items():
        f.rect(0, 0, f.w - 1, 40, LAVA[0])
        f.plate(0, 0, 15, 12, BASALT)
        f.plate(1, 15, 14, 25, VIOLET, 1)
        f.plate(0, 28, 15, 40, BASALT)
        f.crack(6, 2, 10, LAVA)
        if side == "front":
            f.gem(8, 20, 3, glow, LAVA)
    for side, f in boot.items():
        f.plate(0, 28, 15, 40, BASALT)
        f.rect(0, 41, 15, 42, LAVA[2])
        f.plate(0, 43, 15, 47, BASALT)
        f.crack(9, 29, 39, LAVA)


def _kitsune(chest, arm, boot, hips, leg, glow):
    for side, f in chest.items():
        f.cloth(0, 47, WHITE, 8)
        if side in ("front", "back"):
            for y in range(0, 24):  # crossed lapels
                a = 4 + y * 12 // 24
                for x0, r in ((a, JADE), (27 - a, JADE)):
                    f.rect(x0, y, x0 + 4, y, r[2])
                    f.dot(x0, y, GOLD[2])
                    f.dot(x0 + 4, y, r[0])
        f.plate(0, 26, f.w - 1, 37, JADE)
        f.rect(0, 26, f.w - 1, 26, GOLD[3])
        f.rect(0, 37, f.w - 1, 37, GOLD[1])
        f.band(30, 3, RED)
        if side == "front":
            f.gem(16, 31, 5, glow, GOLD)
        if side == "back":  # a bow
            f.plate(6, 24, 14, 34, RED)
            f.plate(17, 24, 25, 34, RED)
            f.plate(14, 27, 17, 32, GOLD)
        f.band(45, 3, JADE)
    for side, f in arm.items():
        f.cloth(0, 47, WHITE, 8)
        f.plate(0, 0, 15, 11, JADE)
        f.rect(0, 11, 15, 12, GOLD[2])
        if side == "outer":
            f.gem(8, 6, 3, glow, GOLD)
        f.plate(0, 33, 15, 45, JADE)
        f.rect(0, 33, 15, 33, GOLD[3])
        f.rect(0, 45, 15, 45, GOLD[1])
        f.rect(0, 46, 15, 47, WHITE[1])
        for i in range(3):  # a flame like the tip of the fox's tail
            f.rect(5 + i, 22 + i * 2, 10 - i, 23 + i * 2, JADE[3 - i])
    for f in hips.values():
        f.cloth(22, 47, JADE, 6)
    for side, f in leg.items():
        f.cloth(0, 40, JADE, 6)
        if side in ("front", "outer"):
            f.cloth(0, 24, WHITE, 8, 2, 13)
            f.rect(2, 23, 13, 24, GOLD[2])
            f.rect(6, 8, 9, 15, RED[2])
            f.rect(7, 9, 8, 13, GOLD[3])
    for side, f in boot.items():
        f.cloth(28, 47, WHITE, 8)
        f.band(29, 4, JADE)
        f.band(35, 3, RED)
        f.rect(0, 45, f.w - 1, 47, LEATHER[1])
        if side == "front":
            f.gem(8, 41, 2, glow, GOLD)


def _nox(chest, arm, boot, hips, leg, glow):
    for side, f in chest.items():
        f.cloth(0, 47, NIGHT, 6)
        if side == "front":
            f.plate(13, 3, 18, 34, SILVER)
            for i, y in enumerate((5, 12, 19, 26)):  # ribs
                w = 10 - (i == 3) * 3
                for k in range(w):
                    f.rect(12 - k, y + k // 3, 12 - k, y + 2 + k // 3, SILVER[3 - k // 4])
                    f.rect(19 + k, y + k // 3, 19 + k, y + 2 + k // 3, SILVER[2 - k // 5])
            f.gem(16, 14, 6, glow, GOLD)
        else:
            for _ in range(10 if f.w > S else 4):  # stars
                f.dot(f.rnd.randrange(f.w), f.rnd.randrange(2, 34), f.rnd.choice((glow, SILVER[3])))
        if side == "back":  # the moon
            for y in range(-8, 9):
                a, b = int((64 - y * y) ** .5), int(max(0, 49 - y * y) ** .5)
                f.rect(16 - a, 15 + y, 15 + a, 15 + y, SILVER[3])
                f.rect(19 - b, 14 + y, 18 + b, 14 + y, NIGHT[1])
        f.band(36, 4, GOLD)
        for x in range(0, f.w, 8):
            f.rect(x, 41, x + 5, 47, VIOLET[1])
            f.rect(x, 41, x, 47, VIOLET[3])
    for side, f in arm.items():
        f.cloth(0, 47, NIGHT, 5)
        f.plate(0, 0, 15, 7, SILVER)
        f.plate(1, 9, 14, 15, SILVER, 1)
        if side in ("outer", "front"):
            f.rect(7, 2, 8, 5, glow)
        f.plate(0, 31, 15, 43, VIOLET)
        f.band(29, 3, GOLD)
        f.rect(7, 34, 8, 40, glow)
        for x in (1, 5, 9, 13):
            f.rect(x, 44, x + 1, 47, SILVER[2])
    for f in hips.values():
        f.cloth(22, 47, NIGHT, 6)
    for side, f in leg.items():
        f.cloth(0, 40, NIGHT, 5)
        if side in ("front", "outer"):
            f.cloth(0, 20, VIOLET, 5, 2, 13)
            f.rect(2, 20, 13, 21, GOLD[2])
            f.plate(3, 23, 12, 31, SILVER)
            f.rect(7, 25, 8, 28, glow)
    for side, f in boot.items():
        f.plate(0, 30, 15, 47, NIGHT)
        f.band(29, 3, GOLD)
        if side == "front":
            for y in (34, 38, 42):
                f.plate(3, y, 12, y + 3, SILVER)


MATERIALS = {"gold": GOLD, "leather": LEATHER, "moss": MOSS, "cream": CREAM, "ice": ICE, "frost": FROST, "red": RED,
             "basalt": BASALT, "lava": LAVA, "violet": VIOLET, "white": WHITE, "jade": JADE, "night": NIGHT,
             "silver": SILVER, "goblin": ramp("#3c6a22", "#568e30", "#74b242", "#9ad65e")}


def materials():
    """A 32x32 picture of every material (two texture pixels for one pixel of the skin)."""
    out = {}
    for name, r in MATERIALS.items():
        rnd = random.Random(name)
        picture = Image.new("RGBA", (32, 32))
        # quiet wear: close to the middle tone, so big helmets do not look like static
        shades = [tuple((3 * r[2][i] + r[k][i]) // 4 for i in range(3)) + (255,) for k in (0, 2, 3)]
        for y in range(32):
            for x in range(32):
                picture.putpixel((x, y), shades[rnd.choices((0, 1, 2), (14, 72, 14))[0]])
        out[name] = picture
    for name, color in GLOW.items():
        out["glow_" + name] = Image.new("RGBA", (32, 32), color)
    out["pink"] = Image.new("RGBA", (32, 32), (244, 160, 170, 255))
    return out


def box(a, b, material, turn=None, glow=False):
    """A box with textures at the scale of the skin; turn = (axis, degrees, origin)."""
    w, h, d = (b[i] - a[i] for i in range(3))
    sizes = {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}
    e = {"from": list(a), "to": list(b),
         "faces": {k: {"uv": [0, 0, min(16, u), min(16, v)], "texture": "#" + material} for k, (u, v) in sizes.items()}}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(turn[2])}
    if glow:
        e["light_emission"] = 15
    return e


def shell(material, y0, y1=12.9, face=True, t=.9):
    """A close helmet: top, back and sides down to y0; face=True leaves the front open."""
    lo, hi = 4 - t, 12 + t
    out = [box((lo, 12.6, lo), (hi, y1, hi), material), box((lo, y0, 12.6), (hi, 12.6, hi), material),
           *both(box((lo, y0, 4.6), (3.4, 12.6, 12.6), material)), box((lo, 10.4, lo), (hi, 12.6, 3.4), material),
           *both(box((lo, y0, lo), (4.6, 10.4, 4.6), material))]
    return out if face else out + [box((4.6, y0, lo), (11.4, 10.4, 3.4), material)]


def helmet(name):
    glow = "glow_" + name
    if name == "goblin":
        out = shell("leather", 7.5)
        out += [box((2.7, 10.4, 2.7), (13.3, 11.6, 13.3), "moss")]
        # a crown far too big, worn askew
        tilt = ("z", -10, (8, 13, 8))
        for a, b in (((3.2, 13, 3.2), (12.8, 15, 4)), ((3.2, 13, 12), (12.8, 15, 12.8)), ((3.2, 13, 4), (4, 15, 12)),
                     ((12, 13, 4), (12.8, 15, 12))):
            out.append(box(a, b, "gold", tilt))
        for x in (3.2, 6.9, 10.6):
            for z in (3.2, 11.8):
                out.append(box((x, 15, z), (x + 2.2, 17, z + 1), "gold", tilt))
                out.append(box((x + .6, 17, z), (x + 1.6, 18.2, z + 1), "gold", tilt))
        out.append(box((7, 13.4, 2.8), (9, 15.4, 3.6), glow, tilt, True))
        ear = [box((.6, 7.6, 7), (3.2, 10.4, 8.2), "goblin"), box((-1.6, 8.6, 7.1), (.8, 10.8, 8.1), "goblin"),
               box((-3, 9.8, 7.2), (-1.4, 11.2, 8), "goblin"), box((.8, 8.2, 6.8), (2.8, 9.6, 7.2), "pink"),
               box((-.8, 7.4, 7.2), (0, 8.8, 8), "gold")]
        return out + [e for part in ear for e in both(part)]
    if name == "skeld":
        out = shell("ice", 4)
        out += [box((5.2, 10.6, .4), (10.8, 12.8, 3.4), "ice"), box((5.8, 12.2, -.6), (10.2, 13.4, 3), "frost"),
                *both(box((5.6, 9.2, .6), (6.6, 10.6, 1.6), "frost")), *both(box((3.2, 9.6, 1.6), (4.8, 10.6, 3.2), "frost")),
                *both(box((3.6, 11.8, 1.8), (5.4, 13, 3), glow, None, True)),
                box((7.2, 12.8, 4), (8.8, 15.6, 6.4), "frost"), box((7.2, 12.8, 7), (8.8, 15, 9.4), "frost"),
                box((7.2, 12.8, 10), (8.8, 14.2, 12.6), "frost"),
                *both(box((2, 11.8, 7.4), (4.6, 14.4, 10.6), "frost")), *both(box((1.2, 13.4, 9.8), (3.6, 16, 13), "frost")),
                *both(box((.6, 15.2, 12.2), (2.8, 17.6, 15.4), "frost")), *both(box((.4, 17, 14.6), (2.2, 19, 17), "frost")),
                *both(box((.6, 18.6, 16.4), (1.8, 20.2, 18.4), glow, None, True)),
                *both(box((1.4, 6, 9), (3.4, 9, 10.2), "frost", ("y", -22.5, (3, 7, 9)))),
                *both(box((.6, 9, 9), (3.4, 11, 10.2), "frost", ("y", -22.5, (3, 9, 9))))]
        return out
    if name == "zarodnik":
        out = [box((3.1, 9.8, 3.1), (12.9, 12.6, 12.9), "cream"),
               box((-1.5, 11.6, -1.5), (17.5, 13, 17.5), "cream"), box((-2.4, 12.6, -2.4), (18.4, 15, 18.4), "red"),
               box((-.4, 15, -.4), (16.4, 17.2, 16.4), "red"), box((2, 17.2, 2), (14, 19, 14), "red"),
               box((4.8, 19, 4.8), (11.2, 20.2, 11.2), "red")]
        for x, z, y, n in ((1, 2, 17.2, 3), (11, .6, 17.2, 3.4), (12.6, 11, 17.2, 3), (.6, 11.4, 17.2, 3.4), (6, 5.4, 20.2, 3.6),
                           (3.4, 9.6, 19, 2.4), (11.4, 4, 19, 2)):
            out.append(box((x, y - .2, z), (x + n, y + .5, z + n), "white"))
        for x, n in ((1, 3), (7.6, 4), (14, 2.6)):
            out += [box((x, 12.9, -2.8), (x + n, 14.7, -2.2), "white"), box((x, 12.9, 18.2), (x + n, 14.7, 18.8), "white"),
                    box((-2.8, 12.9, x), (-2.2, 14.7, x + n), "white"), box((18.2, 12.9, x), (18.8, 14.7, x + n), "white")]
        for x, z, n in ((-.8, -.8, 3), (16, -.8, 2.4), (-.8, 15.6, 2.4), (16, 15.6, 3), (16, 7, 1.8), (-.8, 6.6, 1.8)):
            out += [box((x + .2, 11.6 - n, z + .2), (x + .6, 11.6, z + .6), "moss"),
                    box((x - .2, 10.6 - n, z - .2), (x + 1, 11.8 - n, z + 1), glow, None, True)]
        return out
    if name == "kragor":
        out = shell("basalt", 4, 13.2, False, 1.1)
        out += [*both(box((4.6, 7, 2.6), (7.4, 8.4, 3), glow, None, True)), box((2.6, 8.6, 2.3), (13.4, 10.2, 3.2), "basalt"),
                box((7.4, 4, 2.4), (8.6, 8.6, 3), "basalt"), box((5, 5, 2.7), (11, 5.6, 3), "lava", None, True),
                box((2.6, 11.2, 2.6), (13.4, 11.8, 13.4), "lava", None, True),
                *both(box((.2, 9.4, 6), (3, 12.4, 9.4), "violet")), *both(box((-2.6, 8.6, 5.4), (.4, 11.6, 8.8), "violet")),
                *both(box((-3.6, 8.2, 2.4), (-1.2, 10.6, 6), "violet")), *both(box((-3.2, 8.8, .4), (-1.6, 10.4, 2.4), "lava", None, True)),
                box((6.4, 13.2, 3.6), (9.6, 15.2, 12.6), "basalt"), box((6.8, 15.2, 4.4), (9.2, 17.4, 7.2), "lava", None, True),
                box((6.8, 15.2, 7.8), (9.2, 18.8, 10), glow, None, True), box((6.8, 15.2, 10.6), (9.2, 16.8, 12.4), "lava", None, True),
                *both(box((4, 13.2, 5), (5.8, 14.6, 8), "basalt")), *both(box((4.2, 13.2, 9), (5.8, 15.2, 11.4), "violet"))]
        return out
    if name == "kitsune":
        out = [box((3.2, 11, 3.2), (12.8, 12.8, 12.8), "white"), box((3.2, 7, 11), (12.8, 11, 12.8), "white"),
               *both(box((3.2, 5, 9), (3.9, 11, 11.4), "white")),
               box((3, 9.9, 2.9), (13, 11.1, 13), "jade"), box((7, 9.6, 2.5), (9, 11.6, 3.1), "gold"),
               box((7.4, 10, 2.3), (8.6, 11.2, 2.7), glow, None, True)]
        ear = [box((3.2, 12.8, 6.4), (6.8, 15.4, 8.6), "white"), box((3.6, 15.4, 6.6), (6.2, 17.6, 8.4), "white"),
               box((4, 17.6, 6.8), (5.4, 19.4, 8.2), "jade"), box((3.9, 12.9, 6), (6.1, 15.8, 6.6), "pink")]
        out += [e for part in ear for e in both(part)]
        # a fox mask pushed up on the forehead
        lift = ("x", -22.5, (8, 12, 4))
        out += [box((4.6, 11.6, 1.6), (11.4, 15.8, 2.8), "white", lift), box((6.4, 11.2, .2), (9.6, 13, 1.8), "white", lift),
                box((7.3, 12.4, -.2), (8.7, 13.2, .4), "basalt", lift), *both(box((5, 13.4, 1.3), (6.8, 14.2, 1.8), "red", lift)),
                box((7.4, 14.2, 1.3), (8.6, 15.6, 1.8), glow, lift, True), *both(box((4.6, 15.8, 1.8), (6, 17.2, 2.6), "jade", lift))]
        out += [*both(box((2.4, 5.4, 5), (3.2, 9.8, 6), "red")), *both(box((2.2, 4.4, 4.8), (3.4, 5.6, 6.2), "gold"))]
        return out
    # nox: a deep hood, a small crown and a veil of night
    out = shell("night", 3.6, 13.2, True, 1.3)
    out += [box((3.4, 13.2, 4.4), (12.6, 14.6, 13.8), "night"), box((4.8, 13.4, 11), (11.2, 14.4, 16), "violet"),
            box((5.8, 11.4, 14), (10.2, 13.4, 18), "violet"), box((6.8, 9.6, 16.2), (9.2, 11.4, 18.6), "violet"),
            box((2.6, 10, 2.2), (13.4, 11.2, 2.9), "violet"), *both(box((2.3, 3.6, 2.2), (4.2, 10, 3), "violet")),
            box((2.5, 11.4, 2.3), (13.5, 12.4, 13.6), "gold"), box((7.1, 11.4, 1.7), (8.9, 14.4, 2.5), "gold"),
            box((7.4, 14.4, 1.8), (8.6, 16.8, 2.5), glow, None, True), *both(box((4.2, 12.4, 1.8), (5.8, 14.6, 2.5), "gold")),
            *both(box((4.5, 14.6, 1.9), (5.5, 15.8, 2.5), "gold")),
            # a crescent moon standing behind the head
            box((5, 13.6, 12.6), (11, 15, 13.8), "silver"), *both(box((3.4, 14.4, 12.6), (5.6, 16.4, 13.8), "silver")),
            *both(box((2.8, 16, 12.6), (4.6, 18.6, 13.8), "silver")), *both(box((3.4, 18.4, 12.6), (5, 19.8, 13.8), "silver")),
            *both(box((4.6, 19.4, 12.8), (5.8, 20.4, 13.6), glow, None, True)),
            box((7.2, 16.4, 12.6), (8.8, 18, 13.6), glow, None, True),
            box((4, 7, 3.2), (12, 10.2, 3.7), "silver"), *both(box((4.9, 8, 3), (7, 9, 3.4), glow, None, True))]
    return out


# ---- preview -----------------------------------------------------------------------------------

def skin():
    """A plain player's own look under the armour: 64x32, four times larger."""
    rnd = random.Random(4)
    face, shirt, hair, trousers = (ramp("#a8704e", "#c08a64", "#d29c76", "#e2b08c"), ramp("#3c4a5c", "#4a5a70", "#586a82", "#6a7e96"),
                                   ramp("#2c1c12", "#3c281a", "#4c3422", "#5c402a"), ramp("#2a2e40", "#343a50", "#404760", "#4c5470"))
    im = Image.new("RGBA", (64, 32))
    px = im.load()
    for y in range(32):
        for x in range(64):
            r = face if y < 16 or (x >= 40 and y > 22) else trousers if x < 16 else shirt
            if y < 16 and (y < 10 or 16 <= x and y < 14 and x >= 24 or (y < 12 and not 8 <= x < 16)):
                r = hair
            px[x, y] = r[rnd.choice((1, 2, 2, 2))]
    for x, color in ((9, (255, 255, 255, 255)), (10, (52, 92, 160, 255)), (13, (52, 92, 160, 255)), (14, (255, 255, 255, 255))):
        px[x, 12] = color
    for x in (11, 12):
        px[x, 14] = (150, 88, 70, 255)
    return im


def figure(name, extra=None, head=None):
    """The faces of a player in the set. extra: more pictures over the chest, arms and boots; head: other headwear."""
    refs = {"skin": "armor:skin"}
    render3d._textures["armor:skin"] = np.asarray(skin())
    top, low = body(name)
    for key, picture in (("top", top), ("low", low), *(extra or {}).items(), *materials().items()):
        refs[key] = f"armor:{name}/{key}"
        render3d._textures[refs[key]] = np.asarray(picture)

    def limbs(ref, grow, torso=True, legs=True):
        out = []
        if legs:
            # a hair of difference, so the two legs do not fight for the same plane
            out += [_limb(0, 0, -2, 4, 12, 4, 0, 16, ref, grow=grow), _limb(-4, 0, -2, 4, 12, 4, 0, 16, ref, True, grow + .002)]
        if torso:
            out += [_limb(-4, 12, -2, 8, 12, 4, 16, 16, ref, grow=grow + .02), _limb(4, 12, -2, 4, 12, 4, 40, 16, ref, grow=grow),
                    _limb(-8, 12, -2, 4, 12, 4, 40, 16, ref, True, grow)]
        return out

    parts = limbs("#skin", 0) + [_limb(-4, 24, -4, 8, 8, 8, 0, 0, "#skin")]
    parts += [_limb(0, 0, -2, 4, 12, 4, 0, 16, "#low", grow=.5), _limb(-4, 0, -2, 4, 12, 4, 0, 16, "#low", True, .502),
              _limb(-4, 12, -2, 8, 12, 4, 16, 16, "#low", grow=.5)]
    parts += limbs("#top", 1, legs="boots" not in (extra or {}))
    for i, key in enumerate(extra or {}):
        parts += limbs("#" + key, 1.006 + i * .004)
    # The top of the shoulders and of the head.
    parts += [{"from": [a, 25, -3], "to": [b, 25.02, 3], "faces": {"up": {"uv": [u / 4, 8, (u + 4) / 4, 10], "texture": "#top"}}}
              for a, b, u in ((3, 9, 44), (-9, -3, 44))]
    parts += [{"from": [-4, 32, -4], "to": [4, 32.01, 4], "faces": {"up": {"uv": [2, 0, 4, 4], "texture": "#skin"}}}]
    faces = render3d.faces_of({"textures": refs, "elements": parts})
    if head is None:
        return faces + render3d.faces_of({"textures": refs, "elements": helmet(name)}, (-8, 20, -8))
    return faces + head


FIT = (np.array([-14.5, -3, 0]), np.array([14.5, 43, 0]))


def shot(faces, size, yaw):
    picture = render3d.render(faces, size, yaw, 9, margin=0, fit=FIT)[0]
    alpha = picture.split()[3]
    picture = picture.convert("RGB").point(lambda v: min(255, int(v * 1.18)))
    picture.putalpha(alpha)
    return picture


def font(size, bold=True):
    return ImageFont.truetype("/usr/share/fonts/opentype/inter/Inter-%s.otf" % ("Bold" if bold else "Medium"), size)


BACK = (20, 26, 42, 255)


def sheet():
    w, h = 900, 960
    strip = 372
    out = Image.new("RGBA", (2 * w + 60, 3 * h + strip + 100), BACK)
    for i, (name, s) in enumerate(SETS.items()):
        card = Image.new("RGBA", (w, h), (30, 38, 60, 255))
        d = ImageDraw.Draw(card)
        d.rectangle((0, 0, w, 7), fill=s["color"])
        d.text((30, 26), s["name"], font=font(48), fill="#FFFFFF")
        tag = font(28)
        tw = d.textlength(s["style"], font=tag)
        d.rounded_rectangle((30, 96, 30 + tw + 28, 140), 8, fill=s["color"])
        d.text((44, 101), s["style"], font=tag, fill="#141A2A")
        d.text((30 + tw + 46, 101), s["from"], font=font(28, False), fill="#A9B6D0")
        faces = figure(name)
        for k, yaw in enumerate((152, -32)):
            card.alpha_composite(shot(faces, 640, yaw), (-60 + k * 400, 164))
        for y, words, color in ((834, f"1 część: {s['piece']} (razem {s['total']})", "#FFFFFF"),
                                (888, "Komplet: " + s["full"], s["color"])):
            f = font(33)
            assert d.textlength(words, font=f) <= w - 60, words
            d.text((30, y), words, font=f, fill=color)
        out.alpha_composite(card, (20 + (i % 2) * (w + 20), 20 + (i // 2) * (h + 20)))
    top, d = 3 * h + 80, ImageDraw.Draw(out)
    d.rectangle((20, top, 2 * w + 39, top + strip - 1), fill=(30, 38, 60, 255))
    d.rectangle((20, top, 2 * w + 39, top + 7), fill="#F6C453")
    d.text((50, top + 28), "Co z Siłą i Skupieniem?", font=font(48), fill="#FFFFFF")
    for y, old, new, color in (
            (108, "Siła: +15% obrażeń", "Pancerz Kragora: razem też +15%", SETS["kragor"]["color"]),
            (162, "Skupienie: odnowienie −20%", "Łuski Skelda: też −20%, a do tego mocniejsze umiejętności",
             SETS["skeld"]["color"])):
        d.text((50, top + y), old, font=font(34), fill="#A9B6D0")
        # an arrow, drawn
        d.line((590, top + y + 21, 640, top + y + 21), fill="#F6C453", width=6)
        d.polygon([(636, top + y + 9), (656, top + y + 21), (636, top + y + 33)], fill="#F6C453")
        assert 690 + d.textlength(new, font=font(34)) <= 2 * w + 20, new
        d.text((690, top + y), new, font=font(34), fill=color)
    for y, words in ((236, "Wybór był darmowy, więc nikt nie traci kryształów, broni ani jej poziomów."),
                     (290, "Kto ma już wygrany loch 1, przy wejściu dostaje cały komplet Króla Goblinów.")):
        assert 50 + d.textlength(words, font=font(34)) <= 2 * w + 20, words
        d.text((50, top + y), words, font=font(34), fill="#FFFFFF")
    return out


def mixed(name="kragor", theme="lodowe", hat="glowa_kaptur_kotka"):
    """The set next to the same set worn with gloves, boots and headwear from the wardrobe."""
    root = os.path.join(render3d.ROOT, "mchosting", "textures", "entity", "equipment", "humanoid", "kosmetyki")
    gloves, boots = (Image.open(os.path.join(root, f"{k}_{theme}.png")).convert("RGBA") for k in ("rekawice", "buty"))
    hats = render3d.faces_of(render3d.load_model("mchosting:item/kosmetyki/" + hat), (-8, 20, -8))
    cards = (("Sama zbroja", figure(name)), ("Zbroja + kosmetyki", figure(name, {"gloves": gloves, "boots": boots}, hats)))
    notes = ("Zakładasz i widać cały zestaw.", "Kosmetyki na wierzchu, bonusy dalej działają.")
    out = Image.new("RGBA", (1240, 860), BACK)
    d = ImageDraw.Draw(out)
    for i, (label, faces) in enumerate(cards):
        d.rectangle((20 + i * 610, 20, 610 + i * 610, 840), fill=(30, 38, 60, 255))
        d.text((44 + i * 610, 784), notes[i], font=font(23, False), fill="#A9B6D0")
        d.text((44 + i * 610, 40), label, font=font(36), fill="#FFFFFF")
        out.alpha_composite(shot(faces, 660, 152), (-15 + i * 610, 100))
    return out


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    sheet().convert("RGB").save(os.path.join(folder, "zestawy.jpg"), quality=88)
    mixed().convert("RGB").save(os.path.join(folder, "z-kosmetykami.jpg"), quality=88)
