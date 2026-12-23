"""The twenty weapons of the Legends combat system: our own blocky, fairy-tale designs.

Each function draws one weapon with `weapon_kit.Sprite`. `build(g)` writes the item models,
textures and item definitions `mchosting:legendy/bron/<id>` into the pack;
`python3 legendy_weapons.py sheet out.png` draws a contact sheet and
`python3 legendy_weapons.py renders <dir>` the 512x512 shop pictures.
"""

import math
import os
import sys

from PIL import Image, ImageDraw

from PIL import ImageFont

import legendy_armor as armor
from weapon_kit import Mat, Sprite, W

FONT = ImageFont.truetype("arialbd.ttf" if os.name == "nt" else "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 13)

STEEL = dict(color="#aeb8c8", dark="#59627a", light="#e6ecf5")
GOLD = dict(color="#f0b82a", dark="#8a5a08", light="#ffe680")
BRONZE = dict(color="#b8763a", dark="#5e3516", light="#e6a868")
WOOD = dict(color="#7a4a2a", dark="#40220f", light="#a66c40")
NIGHT = dict(color="#2a2440", dark="#120e22", light="#4a4070")


def wrap(s, x, y0, y1, a, b, width=3):
    """A handle wound with cord: diamonds of `b` on `a`."""
    for y in range(y0, y1):
        for i in range(width):
            s.dot(x + i, y, b if (y + i) % 3 == 0 else a)


def curved_blade(s, x, y0, length, curve, body, edge, spine, width=3):
    """A single-edged blade: spine on the left, cutting edge on the right, tip swept back."""
    for i in range(length):
        y = y0 + i
        t = i / (length - 1)
        off = -round(curve * t * t)
        left = max(0, i - (length - width))  # the tip closes from the edge side
        for k in range(width - left):
            mat = spine if k == 0 else edge if k == width - left - 1 else body
            s.dot(x + off + k, y, mat)
    return x - round(curve)


def straight_blade(s, y0, length, half, body, edge, core=None, tip=5, cx=16):
    """A double-edged blade around column `cx`; `half` may be a function of 0..1."""
    for i in range(length):
        y = y0 + i
        t = i / (length - 1)
        h = half(t) if callable(half) else half
        h = min(h, (length - i) * h / tip + .5) if length - i <= tip else h
        h = max(1, round(h))
        for x in range(cx - h, cx + h):
            rim = x in (cx - h, cx + h - 1)
            s.dot(x, y, edge if rim else core if core and x in (cx - 1, cx) else body)


def shaft(s, y0, y1, mat, bands=(), band="gold", x=15, width=3):
    """A round pole three pixels wide with raised bands."""
    s.rect(x, y0, x + width, y1, mat)
    for y in bands:
        s.rect(x, y, x + width, y + 1, band)
        s.box(x - .5, y, x + width + .5, y + 1, 2, band, 1)


def leaf(s, y0, length, half, body, edge, core=None, cx=16):
    """A double-edged head of odd width around column `cx`; `half(t)` is its half width for t in 0..1."""
    for i in range(length):
        h = max(0, round(half(i / (length - 1))))
        for x in range(cx - h, cx + h + 1):
            s.dot(x, y0 + i, edge if abs(x - cx) == h and h else core if core and x == cx else body)


# --- 01 Kazen, wind katana ---------------------------------------------------------------
def kazen():
    s = Sprite({
        "blade": Mat("#eefaf6", .5, mode="flat"),
        "edge": Mat("#7df2d0", .5, glow=True, mode="flat"),
        "spine": Mat("#3fb6a8", 1, mode="flat"),
        "guard": Mat("#2fc4c0", 1.5, dark="#167a84"),
        "white": Mat("#f4fbff", 1.5, dark="#a8c4d0"),
        "cord": Mat("#2aa8a8", 1.5, dark="#146a74"),
        "ribbon": Mat("#9af5d8", .5, dark="#4ac0a0"),
        "gold": Mat(depth=1.5, **GOLD),
    }, grip=6)
    wrap(s, 15, 2, 11, "white", "cord")
    s.rect(15, 1, 18, 2, "gold")
    s.rect(14, 0, 19, 1, "gold")
    # A swirl guard, open like a gust of wind.
    s.ring(16.5, 12, 3.6, "guard", 1.3, 300, 200)
    s.rect(15, 11, 18, 13, "gold")
    s.box(13, 11, 20, 13, 3, "guard", 1)
    curved_blade(s, 15, 13, 26, 3, "blade", "edge", "spine", width=4)
    # Feather fins on the back of the blade.
    for y, n in ((16, 3), (19, 2), (22, 2)):
        for k in range(n):
            s.dot(14 - k, y - k, "edge", 2 if k else 3)
    # Ribbons flying from the pommel.
    s.path([(14, 1), (12, 2), (10, 1)], "ribbon")
    s.path([(19, 0), (21, 1), (22, 0)], "ribbon")
    return s


# --- 02 Ignar, phoenix sword --------------------------------------------------------------
def ignar():
    s = Sprite({
        "blade": Mat("#d8433a", 1, dark="#7a1418", light="#ff8a5a"),
        "edge": Mat("#ff9a2a", .5, mode="flat"),
        "core": Mat("#ffd24a", 1, glow=True, mode="flat"),
        "gold": Mat(depth=1.5, **GOLD),
        "wing": Mat("#ff9a2a", 1, dark="#b84a08", light="#ffd060"),
        "grip": Mat("#7a1a22", 1.5, dark="#3e0a10"),
        "gem": Mat("#ff4a3a", 2, glow=True, mode="core"),
    }, grip=6)
    wrap(s, 15, 2, 10, "grip", "gold", 2)
    s.rows(14, 0, """
.GG.
GGGG
""", {"G": "gold"})
    # Blade: a tongue of flame, wavy on both sides.
    straight_blade(s, 13, 26, lambda t: 3.2 + .9 * math.sin(t * 15) * (1 - t), "blade", "edge", "core", tip=8)
    # Phoenix wings as the guard, feathers sweeping up.
    s.rows(6, 10, """
W.........W.........
WW..W.........W..WW.
WWW.WW......WW.WWW..
.WWWWWW....WWWWWW...
..WWWWWGGGGWWWWW....
....WWWGGGGWWW......
""", {"W": "wing", "G": "gold"})
    s.mirror()
    s.rect(15, 10, 17, 12, "gem")
    s.box(15, 10, 17, 12, 2.5, "gem", 2)
    s.box(13, 10, 19, 11, 2, "gold", 1)
    # Tail feathers under the pommel.
    s.dot(13, 0, "wing"); s.dot(18, 0, "wing")
    return s


# --- 03 Hyora, ice katana -----------------------------------------------------------------
def hyora():
    s = Sprite({
        "blade": Mat("#cfeeff", .5, mode="flat"),
        "edge": Mat("#f4fdff", .5, glow=True, mode="flat"),
        "spine": Mat("#5aa8e0", 1, mode="flat"),
        "ice": Mat("#8fdcff", 1, glow=True, dark="#3a8ad0", light="#e8fbff"),
        "frost": Mat("#e8f8ff", 1.5, dark="#8ab8d8"),
        "navy": Mat("#26407a", 1.5, dark="#101e44"),
        "cord": Mat("#7cc4f0", 1.5, dark="#3a7ab8"),
        "silver": Mat(depth=1.5, **STEEL),
    }, grip=6)
    wrap(s, 15, 2, 11, "navy", "cord")
    # An icicle for a pommel.
    s.rows(15, 0, """
III
.I.
""", {"I": "ice"})
    # Snowflake guard: six points.
    s.rect(12, 11, 21, 13, "frost")
    for dx in (-5, 5):
        s.dot(16 + dx, 11, "ice"); s.dot(16 + dx, 12, "ice")
    for dx, dy in ((-4, 13), (-3, 14), (4, 13), (-4, 10), (4, 10), (-3, 9), (3, 9)):
        s.dot(16 + dx, dy, "ice")
    s.box(13, 11, 20, 13, 3, "frost", 1)
    s.box(15, 11, 18, 13, 4, "ice", 2)
    curved_blade(s, 15, 13, 26, 2, "blade", "edge", "spine", width=4)
    # Icicles growing out of the back of the blade.
    for y, n in ((17, 3), (23, 4), (29, 3)):
        off = -round(2 * ((y - 13) / 25) ** 2)
        for k in range(n):
            s.dot(14 + off - k, y + k, "ice")
            if k < n - 1:
                s.dot(14 + off - k, y + k + 1, "ice")
    # Frost crystals near the guard.
    s.dot(19, 14, "ice"); s.dot(20, 15, "ice", 3)
    return s


# --- 04 Raigen, storm katana ---------------------------------------------------------------
def raigen():
    s = Sprite({
        "blade": Mat("#3f55e0", 1, dark="#1c2a8a", light="#8aa2ff"),
        "spine": Mat("#1a2060", 1, mode="flat"),
        "edge": Mat("#ffe64a", .5, glow=True, mode="flat"),
        "bolt": Mat("#fffbd0", 1, glow=True, mode="flat"),
        "guard": Mat("#f2c020", 1.5, dark="#946a08", light="#fff08a"),
        "grip": Mat("#3a2a72", 1.5, dark="#1a1040"),
        "cord": Mat("#b48af0", 1.5, dark="#6a48b0"),
        "gem": Mat("#6ae8ff", 2, glow=True, mode="core"),
    }, grip=6, grip_x=16.5)
    wrap(s, 15, 3, 11, "grip", "cord")
    s.rows(14, 0, """
.GGG.
GGMGG
.GGG.
""", {"G": "guard", "M": "gem"})
    # Guard like a lightning bolt, sharp and lopsided, with a storm gem.
    s.rows(10, 11, """
.G.........GG
GGGGGGMGGGGG.
..GGGGGGGG...
""", {"G": "guard", "M": "gem"})
    s.box(13, 11, 20, 13, 2.5, "guard", 1)
    s.box(15.5, 11.5, 17.5, 13.5, 3, "gem", 2)
    # The blade is a bolt itself: it steps left and right every few rows and leans back at the tip.
    rows = 29
    for i in range(rows):
        t = i / (rows - 1)
        off = (i // 5) % 2 - round(3 * t * t)
        width = 5 if i < rows - 5 else rows - i
        for k in range(width):
            mat = "spine" if k == 0 and width > 2 else "edge" if k == width - 1 else "blade"
            s.dot(14 + off + k, 14 + i, mat)
        if width >= 4:
            s.dot(14 + off + 2, 14 + i, "bolt")
            if i % 5 == 4:  # link to the next step of the bolt
                s.dot(14 + off + (3 if (i // 5) % 2 == 0 else 1), 14 + i, "bolt")
    # Sparks jumping off the edge.
    for x, y in ((21, 20), (20, 30), (9, 37)):
        s.dot(x, y, "bolt")
    return s


# --- 05 Noctis, abyss scythe ----------------------------------------------------------------
def noctis():
    s = Sprite({
        "shaft": Mat("#4a3c82", 1.5, dark="#231a4a", light="#7a68c0"),
        "band": Mat("#b07af0", 1.5, dark="#5a2ea0", light="#e0c4ff"),
        "blade": Mat("#3a2c78", 1, dark="#1a1240", light="#6a58c0"),
        "back": Mat("#1e1640", 1.5, mode="flat"),
        "edge": Mat("#d08aff", .5, glow=True, mode="flat"),
        "eye": Mat("#ff5ad8", 2, glow=True, mode="core"),
        "bone": Mat("#e0d8f0", 2, dark="#8a80a8"),
        "star": Mat("#ffffff", 1, glow=True, mode="flat"),
    }, grip=16, grip_x=16.5)
    # A wide crescent sweeping forward and down; the cutting edge glows on the inside of the curve.
    steps = 90
    for i in range(steps + 1):
        t = i / steps
        a = math.radians(104 - 140 * t)
        thick = 8.5 * (1 - t) ** .75 + 1.2
        for k in range(int(thick * 2) + 1):
            f = k / 2
            x, y = 14 + (16.4 - f) * math.cos(a), 28 + (16 - f) * math.sin(a)
            s.dot(x, y, "back" if f < 1 else "edge" if f > thick - 1.6 else "blade")
    for x, y in ((20, 40), (24, 37), (26, 32), (22, 36)):
        s.dot(x, y, "star")
    shaft(s, 2, 42, "shaft", (5, 12, 20, 28, 35), "band")
    s.rows(15, 0, """
BBB
.B.
""", {"B": "bone"})
    # Joint with a watching eye, horns and a spike on the back.
    s.disc(16.5, 42.5, 3.1, "bone")
    s.rect(16, 42, 18, 44, "eye")
    s.box(15.5, 41.5, 17.5, 43.5, 3, "eye", 3)
    s.path([(14, 45), (12, 46), (11, 47)], "bone")
    s.path([(19, 45), (20, 47)], "bone")
    s.rows(8, 40, """
B.....
BBB...
.BBBBB
""", {"B": "bone"})
    return s


# --- 06 Terron, titan hammer ---------------------------------------------------------------
def terron():
    s = Sprite({
        "wood": Mat(depth=1.5, **WOOD),
        "bronze": Mat(depth=2, **BRONZE),
        "stone": Mat("#8a8478", 4.5, dark="#4a463e", light="#bcb6a6"),
        "moss": Mat("#6aa84a", 4.5, dark="#3a6a26", light="#9ad06a"),
        "rune": Mat("#ffc44a", 4.5, glow=True, mode="flat"),
        "crystal": Mat("#ffe08a", 2, glow=True, mode="core"),
    }, grip=9)
    s.rect(15, 1, 18, 27, "wood")
    for y in (4, 12, 20, 25):
        s.rect(15, y, 18, y + 2, "bronze")
    s.rows(14, 0, """
BBBBB
""", {"B": "bronze"})
    # Stone head, wider than it is tall, with bronze caps.
    s.rect(8, 27, 25, 39, "stone")
    s.rect(8, 27, 10, 39, "bronze"); s.rect(23, 27, 25, 39, "bronze")
    s.rect(7, 29, 8, 37, "bronze"); s.rect(25, 29, 26, 37, "bronze")
    s.rect(14, 26, 19, 28, "bronze")
    # Glowing crack-rune across the face.
    s.path([(12, 36), (14, 33), (13, 31), (16, 30), (17, 33), (20, 34), (21, 31)], "rune")
    s.dot(16, 35, "rune"); s.dot(19, 30, "rune")
    # Moss and crystals on top.
    s.rect(11, 39, 22, 40, "moss")
    s.rows(12, 40, """
..C...C..
.CC.C.CC.
""", {"C": "crystal"})
    for x in (11, 16, 21):
        s.dot(x, 38, "moss")
    return s


# --- 07 Umbra, shadow dagger ----------------------------------------------------------------
def umbra():
    s = Sprite({
        "blade": Mat("#6a5ab0", 1, dark="#2e2460", light="#a898e8"),
        "edge": Mat("#c89aff", .5, glow=True, mode="flat"),
        "spine": Mat("#2a2050", 1, mode="flat"),
        "guard": Mat("#8a7ac8", 1.5, dark="#3a2e70", light="#c8bcf8"),
        "grip": Mat("#2a2444", 1.5, dark="#120e24", light="#4a4270"),
        "gem": Mat("#e07aff", 2, glow=True, mode="core"),
    }, grip=4, grip_x=16.5)
    wrap(s, 15, 2, 7, "grip", "guard")
    s.rows(14, 0, """
.GMG.
..G..
""", {"G": "guard", "M": "gem"})
    # Hooked guard pointing forward.
    s.rows(12, 7, """
G.......G
GGGGGGGGG
.GGGMGGG.
""", {"G": "guard", "M": "gem"})
    s.box(14, 7, 19, 9, 2.5, "guard", 1)
    s.box(15.5, 6.5, 17.5, 8.5, 3, "gem", 2)
    curved_blade(s, 14, 10, 19, 3, "blade", "edge", "spine", width=5)
    # Saw teeth on the back and a line of shadow light along the blade.
    for y in (13, 17, 21):
        off = -round(3 * ((y - 10) / 18) ** 2)
        s.dot(13 + off, y, "spine")
    for y in range(12, 24):
        off = -round(3 * ((y - 10) / 18) ** 2)
        s.dot(16 + off, y, "blade", 3 if y % 2 else 2)
    return s


# --- 08 Solaris, spear of light -------------------------------------------------------------
def solaris():
    s = Sprite({
        "shaft": Mat("#f6efd8", 1.5, dark="#b8a878"),
        "gold": Mat(depth=1.5, **GOLD),
        "head": Mat("#ffe680", 1.5, dark="#d09a20", light="#fff8c8"),
        "rim": Mat("#f0b82a", 1, dark="#a06a10", light="#ffe680"),
        "light": Mat("#fffbe0", 1.5, glow=True, mode="flat"),
        "ray": Mat("#ffd24a", .5, glow=True, mode="flat"),
        "ribbon": Mat("#ffffff", .5, dark="#d8d0b0"),
        "gem": Mat("#ff9a3a", 2, glow=True, mode="core"),
    }, grip=16, grip_x=16.5)
    shaft(s, 2, 29, "shaft", (4, 11, 21, 26), "gold")
    s.rows(15, 0, """
GGG
.G.
""", {"G": "gold"})
    # Sun disc behind the socket, rays all around.
    s.ring(16.5, 31.5, 5.6, "ray", 1.4)
    for a in range(0, 360, 45):
        r = math.radians(a)
        s.line((16.5 + 6 * math.cos(r), 31.5 + 6 * math.sin(r)), (16.5 + 8 * math.cos(r), 31.5 + 8 * math.sin(r)), "ray")
    s.rect(14, 29, 19, 34, "gold")
    s.dot(16, 31, "gem")
    s.box(15.5, 30.5, 17.5, 32.5, 2.5, "gem", 2)
    # Broad leaf-shaped head with a core of light.
    leaf(s, 34, 14, lambda t: 2 + 8 * t if t < .25 else 4 * (1 - ((t - .25) / .75) ** 1.4), "head", "rim", "light")
    s.path([(14, 27), (11, 25), (10, 22)], "ribbon")
    s.path([(18, 27), (21, 26), (22, 23)], "ribbon")
    return s


# --- 09 Astra, star bow ---------------------------------------------------------------------
def astra():
    s = Sprite({
        "limb": Mat("#3f3fb0", 1.5, dark="#1a1850", light="#7a7ae0"),
        "trim": Mat("#c8a8ff", 1.5, dark="#6a40c0", light="#f0e0ff"),
        "star": Mat("#fff6c8", 2, glow=True, mode="core"),
        "string": Mat("#bfe8ff", .5, glow=True, mode="flat"),
        "gold": Mat(depth=2, **GOLD),
        "moon": Mat("#ffe9a0", 1.5, glow=True, dark="#d0a040"),
    }, grip=24, grip_x=22)

    def limb(y):
        t = (y - 24) / 21
        return t, round(22 - 11 * t * t + (3 * (abs(t) - .8) / .2 if abs(t) > .8 else 0))  # recurved tips

    for y in range(3, 46):
        t, x = limb(y)
        for k in (-2, -1, 0):
            s.dot(x + k, y, "limb")
        s.dot(x + 1, y, "trim")  # a pale line along the back of the bow
        if abs(t) < .17:
            for k in (-2, -1, 0, 1):
                s.dot(x + k, y, "gold")
        elif y % 6 == 0:
            s.dot(x - 1, y, "trim"); s.dot(x, y, "trim")
    s.line((12, 3), (12, 45), "string")
    # Crescent moons on the tips and stars along the limbs.
    for y, flip in ((46, 1), (2, -1)):
        for x, dy in ((12, -flip), (13, 0), (14, 0), (15, 0), (16, -flip)):
            s.dot(x, y + dy, "moon")
    for y in (9, 16, 32, 39):
        _, x = limb(y)
        s.dot(x + 2, y, "star"); s.dot(x + 3, y, "star")
        s.box(x + 1.5, y - .5, x + 3.5, y + 1.5, 2.5, "star", 3)
    # A four-pointed star on the grip.
    s.rows(19, 22, """
..S..
.SSS.
SSSSS
.SSS.
..S..
""", {"S": "star"})
    s.box(20, 23, 23, 26, 3, "star", 3)
    s.box(19.5, 20.5, 23.5, 21.5, 2.5, "gold", 1)
    s.box(19.5, 27.5, 23.5, 28.5, 2.5, "gold", 1)
    return s


# --- 10 Arcanum, archmage staff --------------------------------------------------------------
def arcanum():
    s = Sprite({
        "shaft": Mat("#6a4a9a", 1.5, dark="#2a1840", light="#9a78c8"),
        "gold": Mat(depth=1.5, **GOLD),
        "crystal": Mat("#c07aff", 2.5, glow=True, mode="core", dark="#7a30d0"),
        "shard": Mat("#e8c8ff", .5, glow=True, mode="flat"),
        "gem": Mat("#6ae8ff", 2, glow=True, mode="core"),
    }, grip=15, grip_x=16.5)
    shaft(s, 3, 32, "shaft", (6, 13, 21, 28), "gold")
    for y in (10, 17, 25):
        s.dot(16, y, "gem")
    s.rows(14, 0, """
GGGGG
.GGG.
..M..
""", {"G": "gold", "M": "gem"})
    # Golden claws curling around a big floating crystal.
    s.rows(7, 31, """
....G.........G....
...GG.........GG...
..GG...........GG..
..GG...........GG..
.GG.............GG.
.GG.............GG.
.GG.............GG.
..GG...........GG..
..GGG.........GGG..
...GGG.......GGG...
....GGGG...GGGG....
.....GGGGGGGGG.....
.......GGGGG.......
........GGG........
""", {"G": "gold"})
    s.rows(13, 34, """
...C...
..CCC..
.CCCCC.
CCCCCCC
CCCCCCC
CCCCCCC
.CCCCC.
.CCCCC.
..CCC..
...C...
""", {"C": "crystal"})
    s.box(14.5, 36, 18.5, 42, 3.5, "crystal", 3)
    s.box(15, 31, 18, 33, 2.5, "gold", 1)
    # Loose shards circling the head.
    for x, y in ((16, 46), (12, 46), (21, 47), (5, 40), (27, 37)):
        s.dot(x, y, "shard")
    return s


# --- 11 Draven, dragon greatsword -------------------------------------------------------------
def draven():
    s = Sprite({
        "blade": Mat("#8a2a22", 1.5, dark="#3e0e0c", light="#c85a40"),
        "edge": Mat("#e8d8c8", .5, dark="#9a8a7a", mode="flat"),
        "fire": Mat("#ff8a1a", 1.5, glow=True, mode="flat"),
        "scale": Mat("#5a1612", 1.5, mode="flat"),
        "horn": Mat("#e8d8b0", 2, dark="#9a8050"),
        "bronze": Mat(depth=2, **BRONZE),
        "grip": Mat("#2a1a14", 1.5, dark="#120a08", light="#5a3a2a"),
        "eye": Mat("#ffe24a", 2.5, glow=True, mode="core"),
    }, grip=7)
    wrap(s, 15, 2, 12, "grip", "bronze")
    s.rows(14, 0, """
BBBBB
.BBB.
""", {"B": "bronze"})
    # Dragon-head guard with horns.
    s.rows(8, 12, """
H..............H
HH............HH
.HHBBBBBBBBBBHH.
..BBBBEBBEBBBB..
...BBBBBBBBBB...
""", {"H": "horn", "B": "bronze", "E": "eye"})
    s.box(11, 13, 21, 15, 3, "bronze", 1)
    # Broad cleaver blade: straight back, toothed edge, burning fuller.
    for y in range(17, 41):
        t = (y - 17) / 23
        left, right = 12, 20 + (1 if 0.1 < t < .8 else 0)
        if t > .82:
            left += round((t - .82) / .18 * 7)
        for x in range(left, right + 1):
            s.dot(x, y, "edge" if x == right else "scale" if x == left else "blade")
        if y % 4 == 1 and t < .8:
            s.dot(right + 1, y, "edge"); s.dot(right + 1, y + 1, "edge")
    for y in range(18, 36):
        s.dot(15, y, "fire")
        if y % 3 == 0:
            s.dot(16, y, "fire")
    return s


# --- 12 Hanami, sakura katana ------------------------------------------------------------------
def hanami():
    s = Sprite({
        "blade": Mat("#fff0f6", .5, mode="flat"),
        "edge": Mat("#ff9ac8", .5, glow=True, mode="flat"),
        "spine": Mat("#d8608a", 1, mode="flat"),
        "petal": Mat("#ffb0d4", 1.5, dark="#e0609a", light="#ffe0ee"),
        "gold": Mat(depth=2, **GOLD),
        "wood": Mat(depth=1.5, **WOOD),
        "cord": Mat("#ff8ac0", 1.5, dark="#c04a80"),
        "leaf": Mat("#7ad06a", 1, dark="#3a8a3a"),
    }, grip=6)
    wrap(s, 15, 2, 11, "wood", "cord")
    s.rows(14, 0, """
.GGG.
GGGGG
""", {"G": "gold"})
    # A five-petal blossom as the guard.
    s.rows(12, 9, """
...PP....
.PPPPPP..
PPPPGPPPP
PPPGGGPPP
.PPPGPPP.
..PP.PP..
""", {"P": "petal", "G": "gold"})
    s.box(13, 10, 20, 13, 2.5, "petal", 1)
    s.box(15, 11, 18, 13, 3.5, "gold", 2)
    curved_blade(s, 15, 15, 24, 3, "blade", "edge", "spine", width=4)
    # A flowering twig winding up the blade, loose petals in the air.
    for y in range(16, 30):
        off = -round(3 * ((y - 15) / 23) ** 2)
        if y % 5 == 1:
            s.dot(14 + off, y, "wood"); s.dot(13 + off, y + 1, "petal"); s.dot(12 + off, y + 1, "petal", 2)
        if y % 5 == 3:
            s.dot(19 + off, y, "leaf")
    for x, y in ((9, 36), (21, 33), (7, 29)):
        s.dot(x, y, "petal", 2)
    return s


# --- 13 Nereus, ocean trident -------------------------------------------------------------------
def nereus():
    s = Sprite({
        "shaft": Mat("#1e8a9a", 1.5, dark="#0c3e4a", light="#5ac8d8"),
        "gold": Mat(depth=1.5, **GOLD),
        "prong": Mat("#58d8e8", 1.5, dark="#1a8aa0", light="#c8f8ff"),
        "water": Mat("#c8fbff", 1.5, glow=True, mode="flat"),
        "pearl": Mat("#f4ffff", 2, glow=True, mode="core"),
        "coral": Mat("#ff7a8a", 1.5, dark="#c04058", light="#ffb0b8"),
        "shell": Mat("#ffe6dc", 2, dark="#e0a090", light="#ffffff"),
    }, grip=16, grip_x=16.5)
    shaft(s, 2, 30, "shaft", (4, 12, 22), "gold")
    s.rows(14, 0, """
.GGG.
GGPGG
""", {"G": "gold", "P": "pearl"})
    # Three barbed prongs on a wave-shaped bar, a shell at the fork.
    s.rows(6, 29, """
..........W..........
.........WWW.........
.........WWW.........
..W.....WWWWW.....W..
.WWW.....PPP.....WWW.
.WWW.....PPP.....WWW.
WWWWW....PPP....WWWWW
.PPP.....PPP.....PPP.
.PPP.....PPP.....PPP.
.PPP.....PPP.....PPP.
.PPP.....PPP.....PPP.
.PPPP....PPP....PPPP.
..PPPP...PPP...PPPP..
...PPPPPPPPPPPPPPP...
....PPPPPPPPPPPPP....
......SSSSSSSSS......
.......SSSSSSS.......
........GGGGG........
.........GGG.........
""", {"P": "prong", "W": "water", "G": "gold", "S": "shell"})
    for x in (13, 15, 17, 19):  # ribs of the shell
        s.dot(x, 32, "shell", 0)
    s.rect(16, 33, 17, 35, "pearl")
    s.box(15.5, 33, 17.5, 35, 2.5, "pearl", 3)
    s.box(12, 31, 21, 33, 2.5, "shell", 1)
    # Coral growing on the shaft.
    s.path([(14, 15), (13, 16), (12, 18)], "coral")
    s.path([(13, 16), (11, 16)], "coral")
    s.path([(18, 24), (19, 25), (20, 27)], "coral")
    s.path([(19, 25), (21, 25)], "coral")
    s.path([(14, 26), (12, 27)], "coral")
    return s


# --- 14 Feral, beast gauntlet ---------------------------------------------------------------------
def feral():
    s = Sprite({
        "plate": Mat("#c8642a", 3.5, dark="#6a2e0c", light="#f09a50"),
        "fur": Mat("#e8c890", 3.5, dark="#a8844a", light="#fff0c8"),
        "dark": Mat("#3a2418", 3, dark="#1a0e08", light="#6a4630"),
        "claw": Mat("#fff0a0", 1.5, glow=True, dark="#e0a030", light="#ffffe0"),
        "gem": Mat("#ffb020", 4, glow=True, mode="core"),
        "stud": Mat(depth=4, **BRONZE),
    }, grip=6)
    s.rows(9, 0, """
....C...C...C.
....C...C...C.
...CC..CC..CC.
...CC..CC..CC.
..PPPPPPPPPPPP
..PPSPPSPPSPPP
.PPPPPPPPPPPPP
.PPPPPPGGPPPPP
.PPPPPPGGPPPPP
..PPPPPPPPPPP.
..DDDDDDDDDDD.
..DDDDDDDDDDD.
..PPPPPPPPPPP.
.FFFFFFFFFFFFF
.FFFFFFFFFFFFF
FFFFFFFFFFFFFF
.DDDDDDDDDDDD.
.DDDDDDDDDDDD.
""", {"C": "claw", "P": "plate", "S": "stud", "G": "gem", "D": "dark", "F": "fur"})
    return s


# --- 15 Grimor, spell book --------------------------------------------------------------------------
def grimor():
    s = Sprite({
        "cover": Mat("#6a3aa8", 3, dark="#30165a", light="#a070e0"),
        "gold": Mat(depth=3.5, **GOLD),
        "page": Mat("#f6eed8", 2.5, dark="#b8a880"),
        "rune": Mat("#6af0ff", 3.5, glow=True, mode="core"),
        "glyph": Mat("#b8f8ff", .5, glow=True, mode="flat"),
        "strap": Mat(depth=3.5, **BRONZE),
    }, grip=8)
    s.rows(9, 3, """
GGCCCCCCCCGGPP
GCCCCCCCCCCGPP
CCCCGGGGCCCCPP
CCCGRRRRGCCCPP
CCGRRCCRRGCCPP
CCGRCRRCRGCCSS
CCGRCRRCRGCCSS
CCGRRCCRRGCCPP
CCCGRRRRGCCCPP
CCCCGGGGCCCCPP
GCCCCCCCCCCGPP
GGCCCCCCCCGGPP
""", {"C": "cover", "G": "gold", "P": "page", "R": "rune", "S": "strap"})
    # Runes rising from the pages.
    for x, y in ((11, 18), (14, 20), (18, 19), (21, 22), (16, 23), (12, 24)):
        s.dot(x, y, "glyph")
    s.rows(14, 17, """
.G.
GGG
""", {"G": "glyph"})
    return s


# --- 16 Vortex, mechanical crossbow -------------------------------------------------------------------
def vortex():
    s = Sprite({
        "steel": Mat(depth=1.5, **STEEL),
        "dark": Mat("#3a4458", 1.5, dark="#1a2030", light="#6a7890"),
        "cell": Mat("#4af0ff", 2, glow=True, mode="core"),
        "brass": Mat(depth=2, **BRONZE),
        "bolt": Mat("#c8fbff", 1, glow=True, mode="flat"),
        "grip": Mat("#5a3a2a", 1.5, dark="#2a1810", light="#8a6040"),
    }, grip=6)
    s.rows(12, 0, """
...BB...
...BB...
...BB...
..SBBS..
..SSSS..
.BSCCSB.
.BSCCSB.
..SSSS..
..SDDS..
..SDDS..
..SCCS..
..SDDS..
..SDDS..
..SRRS..
.RRRRRR.
..SDDS..
..SDDS..
..DDDD..
..DCCD..
..DDDD..
..DDDD..
..DGGD..
...GG...
...GG...
...GG...
...GG...
...GG...
..GGGG..
""", {"S": "steel", "D": "dark", "C": "cell", "R": "brass", "B": "bolt", "G": "grip"})
    # The bow arms reach out to both sides of the stock, with a glowing string.
    s.box(14, 21, 18, 23, 8, "steel", 1)
    s.box(14.5, 20, 17.5, 21, 9, "dark", 1)
    s.box(15, 19, 17, 20, 9.5, "cell", 2)
    s.box(15.5, 12, 16.5, 13, 9.5, "bolt", 1)
    # A cog on the side.
    s.box(13, 15, 19, 17, 2.5, "brass", 1)
    return s


# --- 17 Crimson, blood blade ---------------------------------------------------------------------------
def crimson():
    s = Sprite({
        "blade": Mat("#c81e3a", 1, dark="#5a0818", light="#ff6a7a"),
        "edge": Mat("#ff8a9a", .5, mode="flat"),
        "core": Mat("#ff2a4a", 1, glow=True, mode="flat"),
        "iron": Mat("#7a7488", 1.5, dark="#3a3446", light="#c0bad0"),
        "gem": Mat("#ff4a6a", 2.5, glow=True, mode="core"),
        "grip": Mat("#4a2a34", 1.5, dark="#1e0e14", light="#7a4a58"),
    }, grip=6)
    wrap(s, 15, 3, 10, "grip", "iron", 2)
    # Heart pommel.
    s.rows(14, 0, """
I.I.
IIII
.II.
""", {"I": "iron"})
    # Curling iron guard.
    s.rows(8, 9, """
.I............I.
I.I..........I.I
I..III....III..I
.II..IIIIII..II.
......IIII......
""", {"I": "iron"})
    s.rect(15, 11, 17, 13, "gem")
    s.box(15, 11, 17, 13, 3, "gem", 2)
    s.box(13, 10, 19, 12, 2.5, "iron", 1)
    # Crystal blade with two pairs of barbs.
    straight_blade(s, 14, 26, lambda t: 2.2 + (1.6 if .12 < t < .2 or .42 < t < .5 else 0), "blade", "edge", "core", tip=9)
    for y in (17, 25):
        for side in (-1, 1):
            s.dot(16 + side * 4 - (1 if side < 0 else 0), y - 1, "edge")
            s.dot(16 + side * 5 - (1 if side < 0 else 0), y - 2, "edge")
    return s


# --- 18 Chronos, time katana -----------------------------------------------------------------------------
def chronos():
    s = Sprite({
        "blade": Mat("#d8b46a", .5, mode="flat"),
        "edge": Mat("#6affe0", .5, glow=True, mode="flat"),
        "spine": Mat("#7a5a2a", 1, mode="flat"),
        "tick": Mat("#b8fff0", .5, glow=True, mode="flat"),
        "gear": Mat(depth=2, **BRONZE),
        "gold": Mat(depth=2.5, **GOLD),
        "grip": Mat("#1e5a5a", 1.5, dark="#0c2e30"),
        "cord": Mat("#d8b46a", 1.5, dark="#8a6a30"),
        "glass": Mat("#a8fff0", 1.5, glow=True, mode="core"),
    }, grip=6)
    wrap(s, 15, 3, 10, "grip", "cord")
    # Hourglass pommel.
    s.rows(14, 0, """
GGGGG
.GLG.
GGGGG
""", {"G": "gold", "L": "glass"})
    # A cog for a guard, with clock hands.
    s.disc(16.5, 12.5, 3.2, "gear")
    for a in range(0, 360, 60):
        r = math.radians(a)
        s.dot(16.5 + 4 * math.cos(r) - .5, 12.5 + 4 * math.sin(r) - .5, "gear")
    s.disc(16.5, 12.5, 2.2, "gold")
    s.dot(16, 12, "glass"); s.dot(16, 13, "glass"); s.dot(17, 12, "glass")
    s.box(14, 11, 19, 14, 2.5, "gear", 1)
    s.box(15, 11, 18, 14, 3.5, "gold", 2)
    curved_blade(s, 15, 16, 23, 2, "blade", "edge", "spine", width=4)
    # Minute marks along the blade.
    for y in range(19, 37, 3):
        off = -round(2 * ((y - 17) / 21) ** 2)
        s.dot(16 + off, y, "tick")
    return s


# --- 19 Nebula, galaxy sword ---------------------------------------------------------------------------------
def nebula():
    s = Sprite({
        "blade": Mat("#2a1e6a", 1, dark="#100a30", light="#5a48b8"),
        "edge_a": Mat("#ff6ad8", .5, glow=True, mode="flat"),
        "edge_b": Mat("#6ad8ff", .5, glow=True, mode="flat"),
        "star": Mat("#ffffff", 1, glow=True, mode="flat"),
        "moon": Mat("#d8c8ff", 1.5, dark="#7a68c0", light="#ffffff"),
        "planet": Mat("#ff9a4a", 2.5, glow=True, mode="core"),
        "grip": Mat("#1a1440", 1.5, dark="#0a0820", light="#3a3080"),
        "silver": Mat(depth=1.5, **STEEL),
    }, grip=6)
    wrap(s, 15, 2, 10, "grip", "silver", 2)
    s.rows(14, 0, """
.SS.
SSSS
""", {"S": "silver"})
    # Crescent-moon guard cradling a small planet.
    s.ring(16, 14.5, 6, "moon", 1.6, 200, 340)
    s.rect(15, 10, 17, 12, "planet")
    s.box(15, 10, 17, 12, 3, "planet", 2)
    s.box(12.5, 10.5, 19.5, 11.5, .5, "moon", 2)
    # Leaf blade: night sky inside, pink on one edge and cyan on the other.
    for i in range(27):
        y = 13 + i
        t = i / 26
        h = 2 + 1.6 * math.sin(min(1, t * 1.25) * math.pi) ** 1.2
        h = max(1, round(min(h, (27 - i) * .8 + .5)))
        for x in range(16 - h, 16 + h):
            s.dot(x, y, "edge_a" if x == 16 - h else "edge_b" if x == 16 + h - 1 else "blade")
    for x, y in ((15, 17), (17, 21), (14, 25), (16, 28), (17, 32), (15, 35), (16, 23)):
        s.dot(x, y, "star")
    return s


# --- 20 Eternum, the creator's blade ----------------------------------------------------------------------------
def eternum():
    s = Sprite({
        "blade": Mat("#fffdf0", 1, dark="#d8c890", light="#ffffff"),
        "gold": Mat(depth=1.5, **GOLD),
        "light": Mat("#ffffff", 1, glow=True, mode="flat"),
        "wing": Mat("#ffffff", 1, dark="#c8d0e8", light="#ffffff"),
        "cyan": Mat("#6af0ff", 2, glow=True, mode="core"),
        "pink": Mat("#ff7ae0", 2, glow=True, mode="core"),
        "sun": Mat("#ffe24a", 2.5, glow=True, mode="core"),
        "grip": Mat("#e8e0c8", 1.5, dark="#a89868"),
    }, grip=6)
    wrap(s, 15, 3, 10, "grip", "gold", 2)
    s.rows(14, 0, """
.CC.
GCCG
.GG.
""", {"G": "gold", "C": "cyan"})
    # Wings for a guard.
    s.rows(5, 9, """
W.....................
WW..W.................
WWW.WW..W.............
.WWWWWW.WW............
..WWWWWWWWWG..........
....WWWWWWGG..........
......WWWGGG..........
""", {"W": "wing", "G": "gold"})
    s.mirror()
    s.rect(15, 10, 17, 13, "sun")
    s.box(15, 10, 17, 13, 3, "sun", 3)
    # Split blade: two golden-edged halves around a seam of pure light.
    for i in range(27):
        y = 15 + i
        t = i / 26
        h = 3 if t < .75 else max(1, round(3 * (1 - t) / .25 + .5))
        for x in range(16 - h, 16 + h):
            rim = x in (16 - h, 16 + h - 1)
            seam = x in (15, 16) and t < .9
            s.dot(x, y, "light" if seam else "gold" if rim else "blade")
    for y, mat in ((20, "cyan"), (27, "pink"), (34, "cyan")):
        s.rect(15, y, 17, y + 2, mat)
        s.box(15, y, 17, y + 2, 2, mat, 3)
    # A shard of light floating above the tip, and a halo behind the guard.
    s.rows(15, 43, """
.S
SS
SS
.S
""", {"S": "sun"})
    # Small and round: the player looks straight at it when the blade points ahead.
    s.box(13, 11.5, 19, 12.5, 2, "gold", 1)
    s.box(14, 11.4, 18, 12.6, 3, "gold", 2)
    return s


# id -> (designer, Polish name, kind) ; the kind picks how the weapon sits in the hand.
WEAPONS = {
    "kazen": (kazen, "Katana Wiatru", "blade"),
    "ignar": (ignar, "Miecz Feniksa", "blade"),
    "hyora": (hyora, "Lodowa Katana", "blade"),
    "raigen": (raigen, "Ostrze Burzy", "blade"),
    "noctis": (noctis, "Kosa Otchłani", "scythe"),
    "terron": (terron, "Młot Tytana", "heavy"),
    "umbra": (umbra, "Sztylety Cienia", "short"),
    "solaris": (solaris, "Włócznia Światła", "pole"),
    "astra": (astra, "Łuk Gwiazd", "bow"),
    "arcanum": (arcanum, "Kostur Arcymaga", "staff"),
    "draven": (draven, "Wielki Miecz Smoka", "heavy"),
    "hanami": (hanami, "Ostrze Sakury", "blade"),
    "nereus": (nereus, "Trójząb Oceanu", "pole"),
    "feral": (feral, "Rękawice Bestii", "fist"),
    "grimor": (grimor, "Księga Zaklęć", "book"),
    "vortex": (vortex, "Kusza Mechaniczna", "crossbow"),
    "crimson": (crimson, "Ostrze Krwi", "blade"),
    "chronos": (chronos, "Katana Czasu", "blade"),
    "nebula": (nebula, "Miecz Galaktyki", "blade"),
    "eternum": (eternum, "Ostrze Stwórcy", "blade"),
}

# How every kind sits in the hand. `third` and `first` are (lean, scale): lean turns the weapon's long axis
# (the drawing's +y) in the plane of the swing.
#   third person: 0 = straight out of the fist, at a right angle to the arm; +72 = upright when the player
#                 stands still (the arm hangs 18 degrees forward); -90 = along the arm, past the fist.
#   first person: 0 = upright on the screen, negative = the tip leans away from the player.
# The drawing's +x (cutting edge, bow back, hook) always ends up on the far side, away from the player.
# `fist` moves the first-person grip (x right, y up, z towards the player; 16 = one block); `icon` turns the
# inventory picture when the flat front view hides the shape.
POSES = {
    "blade": dict(third=(32, .62), first=(-24, .5)),
    "short": dict(third=(14, .7), first=(-28, .6)),
    "heavy": dict(third=(44, .72), first=(-18, .52)),
    "pole": dict(third=(52, .7), first=(-30, .46), fist=(0, -1.5, 0)),
    "scythe": dict(third=(48, .7), first=(-20, .46), fist=(0, -1.5, 0)),
    "staff": dict(third=(70, .68), first=(-12, .46), fist=(0, -1.5, 0)),
    "bow": dict(third=(62, .66), first=(-8, .46), fist=(0, .5, 0)),
    "fist": dict(third=(-90, .55), first=(-60, .62), fist=(-3, 3.5, -2)),
    "book": dict(third=(40, .6), first=(-30, .62), fist=(-3, 3, -2)),
    "crossbow": dict(third=(-18, .7), first=(-68, .6), fist=(0, 1.5, 1), icon=(-52, 38, -38)),
}
PAIRS = ("fist", "short")  # kinds held one in each hand
# Weapons that strike themselves: for the time of a blow the item in the hand gives way to a large model of the same
# weapon (`Hands` in the plugin, poses in walka/ruch.yml). The model is `reka_<weapon>` in legendy_attacks.py.
SWINGING = ("terron", "ignar", "kazen", "feral", "umbra", "vortex", "nereus", "hyora", "solaris", "grimor", "raigen", "astra", "hanami", "noctis", "arcanum", "draven", "crimson", "chronos", "nebula", "eternum")
# What such a weapon does while the attack button is down, by kind: how many degrees it leans back around the end of its
# handle and how far the hand goes (right, up and towards the player, in pixels). A bow is not drawn back, it is raised.
DRAWN_BACK = {"fist": (0, (.6, -.8, 2.6)), "short": (16, (.4, -.6, 1.6)), "crossbow": (3, (-1.2, .9, 1.6)), "pole": (4, (.3, -.2, 2.4)),
              "staff": (7, (.3, -.2, 2.0)), "bow": (0, (-1.6, .9, -1.2))}
LEANT_BACK = (14, (0, 0, 0))  # all the others
THIRD_FIST = (0, -2, 1.75)  # middle of the fist: 2 px behind the front of the arm, 1.75 px above its end
FIRST_FIST = (1.4, -1.2, -1.5)  # where a vanilla tool's handle sits, a little further from the eye
FIRST_YAW = 102  # past 90 the flat side of the weapon turns a little towards the player


def _turn(point, yaw, lean, tilt=0):
    """`point` after the display rotation [tilt, yaw, lean] (Z first, then Y, then X, like the client)."""
    x, y, z = point
    a = math.radians(lean)
    x, y = x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a)
    a = math.radians(yaw)
    x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
    a = math.radians(tilt)
    y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
    return x, y, z


def display(sprite, kind, key=None):
    pose = POSES[kind].copy()
    if key in ("terron", "draven", "arcanum", "noctis"):
        third, first = {"terron":(18,-36), "draven":(25,-31), "arcanum":(65,-13),
                        "noctis":(47,-27)}[key]
        pose.update(third=(third,.76), first=(first,.54), fist=(.4,-.6,-.6))
    # Inventory icon: turned 45 degrees like vanilla tools and as large as the slot allows.
    tilt, yaw, roll = pose.get("icon", (0, 0, -45))
    points = []
    for x0, y0, z0, x1, y1, z1, *_ in sprite.cuboids():
        for x in (x0, x1):
            for y in (y0, y1):
                for z in (z0, z1):
                    points.append(_turn((x - W / 2, y + sprite.base() - 8, z), yaw, roll, tilt))
    xs, ys = [p[0] for p in points], [p[1] for p in points]
    scale = min(.9, 15.6 / max(max(xs) - min(xs), max(ys) - min(ys)))
    out = {"gui": {
        "rotation": [tilt, yaw, roll],
        "scale": [round(scale, 4)] * 3,
        "translation": [round(-scale * (min(xs) + max(xs)) / 2, 3), round(-scale * (min(ys) + max(ys)) / 2, 3), 0],
    }}
    # The point of the handle that sits in the fist, from the middle of the model.
    grip = (sprite.grip_x - W / 2, 2.5 + sprite.lift() - 8, 0)

    def held(lean, size, fist, yaw):
        at = _turn([c * size for c in grip], yaw, lean)
        return {"rotation": [0, yaw, lean], "translation": [round(f - c, 3) + 0.0 for f, c in zip(fist, at)],
                "scale": [size] * 3}

    fist = [a + b for a, b in zip(FIRST_FIST, pose.get("fist", (0, 0, 0)))]
    for hand in ("right", "left"):
        out["thirdperson_" + hand + "hand"] = held(*pose["third"], THIRD_FIST, 90)
        out["firstperson_" + hand + "hand"] = held(*pose["first"], fist, FIRST_YAW)
    # Shown on stands and in the weapon reveal: upright, centred on its own middle.
    x0, y0, x1, y1 = sprite.bounds()
    mid_y = (y0 + y1) / 2 + sprite.base() - 8
    out["fixed"] = {"rotation": [0, 180, 0], "translation": [0, round(-mid_y * .5, 3), 0], "scale": [.5] * 3}
    out["ground"] = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [.4] * 3}
    return out


# Silhouette and relief on both sides, kept away from the actual grip.
def finish(key, s):
    if key == "arcanum":
        for sign in (-1, 1):
            x = 16 + sign*6
            s.path([(16,24),(x,30),(x+sign*5,36),(x+sign*4,40)], "gold", 2)
            s.line((x,30),(x,26), "gold")
            s.disc(x,25,1.7,"gem")
            s.line((x+sign*5,37),(x+sign*6,42),"shard")
        s.box(15,35,18,40,3.8,"gem",3)
        s.box(13.5,28,19.5,30,2.7,"gold",2)
    elif key == "terron":
        for x in (8,22):
            s.box(x,29,x+3,39,5.1,"bronze",2)
            for y in (30,36):
                s.box(x+.5,y,x+2.5,y+2,5.6,"rune",3)
        s.path([(11,39),(13,43),(16,44),(19,43),(21,39)],"crystal",2)
    elif key == "grimor":
        s.ring(16,23,6,"glyph",1.3,15,165)
        for x in (9,20):
            for y in (4,14):
                s.box(x,y,x+3,y+1.6,4,"gold",2)
        s.line((19,5),(21,1),"strap",2)
    elif key == "vortex":
        for z,y in ((7,19),(5,17),(3,15)):
            s.box(15,y,17,y+2,z,"brass",2)
            s.box(15.6,y+.4,16.4,y+1.6,z+.35,"cell",3)
    elif key == "feral":
        for x in (11,15,19):
            s.box(x,8,x+2,12,4.6,"stud",2)
            s.box(x+.3,9,x+1.7,11,5,"gem",3)
        # The strength of the beast glows inside: the player looks into the gauntlets from behind.
        s.box(11,-.3,20,1,2.1,"gem",1)
        s.box(12.5,-.5,18.5,1,1.3,"gem",2)
    elif key == "astra":
        for y,sign in ((13,-1),(35,1)):
            for i in range(3):
                s.line((20+i,y-sign*i),(24+i,y+sign*(7-2*i)),"gold" if not i else "moon")
    elif key == "chronos":
        s.ring(16,12,6,"gear",1.7)
        for i in range(8):
            a=i*math.pi/4
            s.disc(16+6*math.cos(a),12+6*math.sin(a),1.3,"tick")
        s.box(15,12,16,16,4,"glass",3)
        s.box(16,11,19,12,4,"glass",3)
    elif key == "noctis":
        for j in range(4):
            s.ring(11+j,22+j*2,2,"band")
        s.disc(10,19,2,"eye")
    elif key == "nebula":
        s.ring(16,14,7,"moon",1,150,355)
        for x,y in ((9,14),(22,12),(12,19),(23,29)):
            s.line((x-1,y),(x+1,y),"star")
            s.line((x,y-2),(x,y+2),"star")
    elif key == "kazen":
        s.path([(16,2),(11,5),(7,5),(4,9)],"ribbon",2)
        s.path([(16,2),(10,2),(6,4)],"white")
    elif key == "raigen":
        s.path([(16,12),(10,15),(12,16),(7,21)],"bolt",2)
        s.path([(17,12),(22,14),(21,15),(25,18)],"guard",2)
    elif key == "umbra":
        s.ring(16,4,4,"guard",1.4,110,350)
        s.line((13,8),(10,13),"edge",2)
    elif key == "hanami":
        s.path([(15,11),(10,13),(7,17),(5,17)],"wood")
        for x,y in ((5,17),(8,15),(11,13)):
            s.disc(x,y,1.8,"petal")
            s.dot(x,y,"gold")
    else:
        # Distinct swept quillons and prongs.
        y,reach,rise,material,tip = {
            "draven":(14,10,9,"horn","fire"), "hyora":(12,6,6,"ice","frost"),
            "ignar":(11,11,7,"wing","core"), "solaris":(30,8,7,"ray","light"),
            "nereus":(28,9,5,"coral","pearl"), "crimson":(11,8,-6,"iron","gem"),
            "eternum":(12,12,9,"wing","sun")
        }[key]
        for sign in (-1,1):
            x=16+sign*reach
            s.path([(16,y),(x-sign*2,y+rise*.35),(x,y+rise)],material,2)
            s.disc(x,y+rise,1.45,tip)
    return s


def relief(sprite):
    """Expand applied details only where their outer planes coincide with an earlier face."""
    parts=sprite.elements()
    planes = {}
    for i,box in enumerate(parts):
        applied = i >= len(parts) - len(sprite.extras)
        for axis,(low,high) in enumerate((("west","east"),("down","up"),("north","south"))):
            for side,field,delta in ((low,"from",-.012),(high,"to",.012)):
                if side not in box["faces"]:
                    continue
                while True:
                    p=box[field][axis]
                    other=planes.setdefault((side,p),[])
                    if not applied or not any(all(a["from"][j]<=box["to"][j] and box["from"][j]<=a["to"][j]
                                   for j in range(3) if j!=axis) for a in other):
                        other.append(box)
                        break
                    box[field][axis]=round(p+delta,4)
        assert all(-16<=a<b<=32 for a,b in zip(box["from"],box["to"]))
    return parts


def handle_end(sprite, kind=None):
    """What a weapon turns around in `Hands`, from the middle of the model: the end of its handle, or the grip of a bow."""
    return (sprite.grip_x - W / 2, 2.5 + sprite.lift() - 8 if kind == "bow" else sprite.base() + sprite.bounds()[1] - 8, 0)


def held(key, sprite):
    """The pose of `reka_<key>`, the model that strikes in the player's hands: the end of the handle is on the origin and
    the weapon stands on it. A bow lies on its back instead, so that the way of its arrow points up like a blade."""
    kind = WEAPONS[key][2]
    lean = 90 if kind == "bow" else 0
    at = _turn(handle_end(sprite, kind), 0, lean)
    pose = {"translation": [round(-c, 3) + 0.0 for c in at]}
    return {"fixed": {"rotation": [0, 0, lean], **pose} if lean else pose}


def drawn_back(sprite, poses, kind):
    """The pose in the player's own hand turned back around the end of the handle: the answer to a click."""
    pose = poses["firstperson_righthand"]
    (tilt, yaw, lean), size = pose["rotation"], pose["scale"][0]
    back, moved = DRAWN_BACK.get(kind, LEANT_BACK)
    end = [c * size for c in handle_end(sprite, kind)]
    before, after = _turn(end, yaw, lean, tilt), _turn(end, yaw, lean + back, tilt)
    return dict(pose, rotation=[tilt, yaw, lean + back],
                translation=[round(t + a - b + m, 3) for t, a, b, m in zip(pose["translation"], before, after, moved)])


def swinging(g, key, sprite, poses, kind):
    """Items of a weapon that strikes itself: it leans back the moment the button goes down, and while it is away from
    the hand (`<key>_cios`) only the icon is left of it. A pair is drawn back in both hands."""
    folder, name = ("models", "item", "legendy", "bron"), "mchosting:item/legendy/bron/" + key
    own = ["firstperson_righthand", "firstperson_lefthand"] if kind in PAIRS else ["firstperson_righthand"]
    pose = drawn_back(sprite, poses, kind)
    g.write_json({"parent": name, "display": {hand: pose for hand in own}}, *folder, key + "_zamach.json", compact=True)
    plain = {"type": "minecraft:model", "model": name}

    def item(suffix, hands, model, **more):
        weapon = {"type": "minecraft:select", "property": "minecraft:display_context",
                  "cases": [{"when": hands, "model": model}], "fallback": plain}
        g.write_json({"model": armor.composite(weapon, armor.sleeve()), **more},
                     "items", "legendy", "bron", key + suffix + ".json", compact=True)

    item("", own if kind in PAIRS else own[0], {
        "type": "minecraft:condition", "property": "minecraft:keybind_down", "keybind": "key.attack",
        "on_true": {"type": "minecraft:model", "model": name + "_zamach"}, "on_false": plain})
    item("_cios", ["firstperson_righthand", "firstperson_lefthand", "thirdperson_righthand", "thirdperson_lefthand"],
         {"type": "minecraft:empty"}, hand_animation_on_swap=False)


def build(g):
    for key, (design, _, kind) in WEAPONS.items():
        sprite = finish(key, design())
        sheet = sprite.texture()
        if sprite.animated():
            g.save(sheet, "textures", "item", "legendy", "bron", key + ".png")
            g.write_json({"animation": {"frametime": 3, "interpolate": True}},
                         "textures", "item", "legendy", "bron", key + ".png.mcmeta")
        else:
            g.save(sheet.crop((0, 0, sheet.width, sheet.width)), "textures", "item", "legendy", "bron", key + ".png")
        poses = display(sprite, kind, key)
        g.write_json({
            "textures": {"t": "mchosting:item/legendy/bron/" + key, "particle": "mchosting:item/legendy/bron/" + key},
            "display": poses,
            "elements": relief(sprite),
        }, "models", "item", "legendy", "bron", key + ".json", compact=True)
        g.write_json({"model": armor.composite(armor.plain("item/legendy/bron/" + key), armor.sleeve())},
                     "items", "legendy", "bron", key + ".json", compact=True)
        if key in SWINGING:
            swinging(g, key, sprite, poses, kind)


def sheet(path, size=300):
    keys = list(WEAPONS)
    cols = 5
    out = Image.new("RGBA", (cols * size, (len(keys) + cols - 1) // cols * (size + 26)), (24, 22, 40, 255))
    d = ImageDraw.Draw(out)
    for i, key in enumerate(keys):
        design, name, _ = WEAPONS[key]
        picture = finish(key, design()).render(size)
        x, y = i % cols * size, i // cols * (size + 26)
        out.alpha_composite(picture, (x, y))
        d.text((x + size / 2, y + size + 10), f"{i + 1:02d} {key.upper()} - {name}", anchor="mm",
               fill=(240, 235, 255, 255), font=FONT)
    out.save(path)


def renders(folder):
    os.makedirs(folder, exist_ok=True)
    for key, (design, _, _) in WEAPONS.items():
        finish(key, design()).render(512, margin=.08).save(os.path.join(folder, key + ".png"))


if __name__ == "__main__":
    if sys.argv[1] == "sheet":
        sheet(sys.argv[2])
    elif sys.argv[1] == "renders":
        renders(sys.argv[2])
