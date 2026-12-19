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

from weapon_kit import Mat, Sprite, W

FONT = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 13)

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
    curved_blade(s, 15, 13, 26, 3, "blade", "edge", "spine")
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
    curved_blade(s, 15, 13, 26, 2, "blade", "edge", "spine")
    # Icicles growing out of the back of the blade.
    for y, n in ((17, 3), (23, 4), (29, 3)):
        off = -round(2 * ((y - 13) / 25) ** 2)
        for k in range(n):
            s.dot(14 + off - k, y + k, "ice")
            if k < n - 1:
                s.dot(14 + off - k, y + k + 1, "ice")
    # Frost crystals near the guard.
    s.dot(18, 14, "ice"); s.dot(19, 15, "ice", 3)
    return s


# --- 04 Raigen, storm katana ---------------------------------------------------------------
def raigen():
    s = Sprite({
        "blade": Mat("#5a4a9a", .5, mode="flat"),
        "edge": Mat("#ffe64a", .5, glow=True, mode="flat"),
        "spine": Mat("#2a2050", 1, mode="flat"),
        "bolt": Mat("#fff6a0", 1, glow=True, mode="flat"),
        "guard": Mat("#f2c020", 1.5, dark="#946a08", light="#fff08a"),
        "grip": Mat("#3a2a72", 1.5, dark="#1a1040"),
        "cord": Mat("#b48af0", 1.5, dark="#6a48b0"),
    }, grip=6)
    wrap(s, 15, 2, 11, "grip", "cord")
    s.ring(16.5, 0.5, 2.2, "guard", 1.1)
    # Guard like a lightning bolt, sharp and lopsided.
    s.rows(11, 10, """
....G.......
...GGGGGG.G.
.GGGGGGGGGG.
GG...GGG....
""", {"G": "guard"})
    s.box(14, 11, 19, 13, 3, "guard", 1)
    curved_blade(s, 15, 14, 25, 3, "blade", "edge", "spine", width=4)
    # A bolt running up the blade and two notches in its back.
    for i, y in enumerate(range(16, 35)):
        off = -round(3 * ((y - 14) / 24) ** 2)
        s.dot(16 + off + (i // 2) % 2, y, "bolt")
    for y in (21, 28):
        off = -round(3 * ((y - 14) / 24) ** 2)
        s.dot(15 + off, y, None)
        s.dot(14 + off, y + 1, "edge"); s.dot(13 + off, y + 2, "edge")
    return s


# --- 05 Noctis, abyss scythe ----------------------------------------------------------------
def noctis():
    s = Sprite({
        "shaft": Mat(depth=1, **NIGHT),
        "band": Mat("#8a4ae0", 1.5, dark="#4a1e90", light="#c49aff"),
        "blade": Mat("#1e1a30", 1, dark="#0a0814", light="#3e3660"),
        "edge": Mat("#c070ff", .5, glow=True, mode="flat"),
        "eye": Mat("#ff5ad8", 2, glow=True, mode="core"),
        "bone": Mat("#d8d0e8", 1.5, dark="#7a7096"),
    }, grip=18)
    s.rect(15, 2, 17, 42, "shaft")
    for y in (6, 14, 22, 30, 37):
        s.rect(15, y, 17, y + 1, "band")
        s.box(14.5, y, 17.5, y + 1, 1.5, "band", 1)
    s.rows(15, 0, """
SS
.S
""", {"S": "bone"})
    # Crescent blade sweeping forward and down.
    steps = 60
    for i in range(steps + 1):
        t = i / steps
        a = math.radians(108 - 128 * t)
        ox, oy = 15.5 + 15.5 * math.cos(a) * (1 if a < math.pi / 2 else .35), 29 + 14.5 * math.sin(a)
        thick = 8 * (1 - t) ** .7 + .8
        for k in range(int(thick * 2) + 1):
            f = k / 2
            x, y = ox - f * math.cos(a) * .9, oy - f * math.sin(a)
            s.dot(x, y, "edge" if f > thick - 1.3 else "blade")
    # Joint with a watching eye and horns.
    s.disc(16, 42.5, 2.6, "bone")
    s.rect(15, 42, 17, 44, "eye")
    s.box(15, 42, 17, 44, 2.5, "eye", 3)
    s.path([(13, 44), (11, 46), (11, 47)], "bone")
    s.path([(18, 45), (20, 47)], "bone")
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
        "blade": Mat("#3a3458", .5, mode="flat"),
        "edge": Mat("#a66aff", .5, glow=True, mode="flat"),
        "spine": Mat("#16122a", 1, mode="flat"),
        "guard": Mat("#5a4a8a", 1.5, dark="#2a2050", light="#9a8ad0"),
        "grip": Mat("#1e1a30", 1.5, dark="#0c0a18", light="#3a3458"),
        "gem": Mat("#d07aff", 2, glow=True, mode="core"),
    }, grip=4)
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
    curved_blade(s, 15, 10, 15, 2, "blade", "edge", "spine", width=4)
    # Saw teeth on the back.
    for y in (13, 16, 19):
        off = -round(2 * ((y - 10) / 14) ** 2)
        s.dot(14 + off, y, "spine")
    return s


# --- 08 Solaris, spear of light -------------------------------------------------------------
def solaris():
    s = Sprite({
        "shaft": Mat("#f6efd8", 1, dark="#b8a878"),
        "gold": Mat(depth=1.5, **GOLD),
        "head": Mat("#ffe680", 1, dark="#d09a20", light="#fff8c8"),
        "light": Mat("#fffbe0", 1, glow=True, mode="flat"),
        "ray": Mat("#ffd24a", .5, glow=True, mode="flat"),
        "ribbon": Mat("#ffffff", .5, dark="#d8d0b0"),
    }, grip=18)
    s.rect(15, 2, 17, 34, "shaft")
    for y in (4, 16, 20, 30):
        s.rect(15, y, 17, y + 1, "gold")
        s.box(14.5, y, 17.5, y + 1, 1.5, "gold", 1)
    s.rows(15, 0, """
GG
GG
""", {"G": "gold"})
    # Sun disc behind the socket, rays all around.
    s.ring(16, 35, 4.2, "ray", 1.2)
    for a in range(0, 360, 45):
        r = math.radians(a + 22.5)
        s.line((16 + 4.6 * math.cos(r), 35 + 4.6 * math.sin(r)), (16 + 6.4 * math.cos(r), 35 + 6.4 * math.sin(r)), "ray")
    s.rect(14, 33, 18, 37, "gold")
    # Leaf-shaped head with a core of light.
    straight_blade(s, 37, 11, lambda t: 3.2 - 2 * abs(t - .25), "head", "gold", "light", tip=6)
    s.path([(14, 31), (11, 28), (10, 25)], "ribbon")
    s.path([(17, 31), (20, 29), (21, 26)], "ribbon")
    return s


# --- 09 Astra, star bow ---------------------------------------------------------------------
def astra():
    s = Sprite({
        "limb": Mat("#3a3a9a", 1.5, dark="#1a1850", light="#7a7ae0"),
        "trim": Mat("#b48aff", 1.5, dark="#6a40c0", light="#e0c8ff"),
        "star": Mat("#fff6c8", 2, glow=True, mode="core"),
        "string": Mat("#bfe8ff", .5, mode="flat"),
        "gold": Mat(depth=2, **GOLD),
        "moon": Mat("#ffe9a0", 1, glow=True, dark="#d0a040"),
    }, grip=24)
    for y in range(3, 46):
        t = (y - 24) / 21
        x = 22 - 11 * t * t + (3 * (abs(t) - .8) / .2 if abs(t) > .8 else 0)  # recurved tips
        s.dot(x - 1, y, "limb"); s.dot(x, y, "limb"); s.dot(x + 1, y, "limb")
        if abs(t) < .16:
            s.dot(x - 1, y, "gold"); s.dot(x + 2, y, "gold")
            s.dot(x, y, "gold"); s.dot(x + 1, y, "gold")
        elif (y % 6) == 0:
            s.dot(x, y, "trim"); s.dot(x + 1, y, "trim")
    s.line((13, 3), (13, 45), "string")
    # Crescent moons on the tips and stars along the limbs.
    for y, flip in ((46, 1), (2, -1)):
        s.dot(14, y, "moon"); s.dot(15, y, "moon"); s.dot(16, y - flip, "moon"); s.dot(13, y - flip, "moon")
    for y in (10, 17, 31, 38):
        t = (y - 24) / 21
        x = int(22 - 11 * t * t)
        s.dot(x + 2, y, "star")
        s.box(x + 1.5, y - .5, x + 3.5, y + 1.5, 2, "star", 3)
    s.box(20, 22, 25, 27, 2.5, "gold", 1)
    return s


# --- 10 Arcanum, archmage staff --------------------------------------------------------------
def arcanum():
    s = Sprite({
        "shaft": Mat("#5a3a7a", 1, dark="#2a1840", light="#8a64b0"),
        "gold": Mat(depth=1.5, **GOLD),
        "crystal": Mat("#c07aff", 2.5, glow=True, mode="core", dark="#7a30d0"),
        "shard": Mat("#e8c8ff", .5, glow=True, mode="flat"),
        "gem": Mat("#6ae8ff", 1.5, glow=True, mode="core"),
    }, grip=17)
    s.rect(15, 3, 17, 33, "shaft")
    for y in (5, 13, 21, 28):
        s.rect(15, y, 17, y + 2, "gold")
        s.box(14.5, y, 17.5, y + 2, 1.5, "gold", 1)
    s.dot(15, 9, "gem"); s.dot(16, 17, "gem"); s.dot(15, 25, "gem")
    s.rows(14, 0, """
GGGG
.GG.
.MM.
""", {"G": "gold", "M": "gem"})
    # Golden claws curling around a floating crystal.
    s.rows(9, 32, """
....G......G..
...GG......GG.
..GG........GG
..G..........G
..G..........G
..GG........GG
...GG......GG.
....GGG..GGG..
.....GGGGGG...
......GGGG....
""", {"G": "gold"})
    s.rows(13, 35, """
..CC..
.CCCC.
CCCCCC
CCCCCC
.CCCC.
..CC..
""", {"C": "crystal"})
    s.box(14, 36, 18, 40, 3, "crystal", 3)
    # Loose shards circling the head.
    for x, y in ((9, 44), (22, 45), (7, 37), (25, 39), (16, 44), (16, 46)):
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
    curved_blade(s, 15, 15, 24, 3, "blade", "edge", "spine")
    # A flowering twig winding up the blade, loose petals in the air.
    for y in range(16, 30):
        off = -round(3 * ((y - 15) / 23) ** 2)
        if y % 5 == 1:
            s.dot(14 + off, y, "wood"); s.dot(13 + off, y + 1, "petal"); s.dot(12 + off, y + 1, "petal", 2)
        if y % 5 == 3:
            s.dot(18 + off, y, "leaf")
    for x, y in ((9, 36), (21, 33), (7, 29)):
        s.dot(x, y, "petal", 2)
    return s


# --- 13 Nereus, ocean trident -------------------------------------------------------------------
def nereus():
    s = Sprite({
        "shaft": Mat("#1e7a8a", 1, dark="#0c3e4a", light="#4ab8c8"),
        "gold": Mat(depth=1.5, **GOLD),
        "prong": Mat("#58d8e8", 1, dark="#1a8aa0", light="#c8f8ff"),
        "water": Mat("#a8f4ff", 1, glow=True, mode="flat"),
        "pearl": Mat("#f4ffff", 2, glow=True, mode="core"),
        "coral": Mat("#ff7a6a", 1, dark="#c04038"),
    }, grip=18)
    s.rect(15, 2, 17, 34, "shaft")
    for y in (4, 12, 24, 31):
        s.rect(15, y, 17, y + 1, "gold")
        s.box(14.5, y, 17.5, y + 1, 1.5, "gold", 1)
    s.rows(14, 0, """
.GG.
GPPG
""", {"G": "gold", "P": "pearl"})
    # Three prongs on a wave-shaped crossbar.
    s.rows(8, 33, """
.......WW.......
.......PP.......
W......PP......W
P......PP......P
P.....PPPP.....P
PP....PPPP....PP
PP.....PP.....PP
.PP....PP....PP.
.PPP...PP...PPP.
..PPPPPPPPPPPP..
...PPPPGGPPPP...
.....GGGGGG.....
......GGGG......
""", {"P": "prong", "W": "water", "G": "gold"})
    s.rect(15, 35, 17, 37, "pearl")
    s.box(15, 35, 17, 37, 2.5, "pearl", 3)
    # Wave curls and coral on the bar.
    s.dot(11, 37, "water"); s.dot(20, 37, "water")
    s.dot(13, 33, "coral"); s.dot(18, 33, "coral")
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
        "iron": Mat("#4a4652", 1.5, dark="#1e1c26", light="#8a8696"),
        "gem": Mat("#ff4a6a", 2.5, glow=True, mode="core"),
        "grip": Mat("#2a1a20", 1.5, dark="#120a0e", light="#5a3a44"),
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
    curved_blade(s, 15, 16, 23, 2, "blade", "edge", "spine")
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
    s.box(11, 11.5, 21, 12.5, 4.5, "gold", 2)
    return s


# id -> (designer, Polish name, kind) ; the kind picks how the weapon sits in the hand.
WEAPONS = {
    "kazen": (kazen, "Katana Wiatru", "blade"),
    "ignar": (ignar, "Miecz Feniksa", "blade"),
    "hyora": (hyora, "Lodowa Katana", "blade"),
    "raigen": (raigen, "Ostrze Burzy", "blade"),
    "noctis": (noctis, "Kosa Otchłani", "pole"),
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

# In-hand poses: (third person lean, translation, scale), (first person lean, translation, scale).
# Lean is the forward tilt of the weapon's long axis; a staff stands almost upright.
POSES = {
    "blade": ((-35, [0, 5, 1], .8), (-23, [1, 2, 1], .65)),
    "short": ((-40, [0, 4, 1], .8), (-25, [1, 3, 1], .7)),
    "heavy": ((-28, [0, 5.5, 1], .92), (-20, [1, 1.5, 1], .68)),
    "pole": ((-14, [0, 4, 1], .9), (-26, [1, -1, 1], .55)),
    "staff": ((-6, [0, 4, 1], .9), (-20, [1, -1.5, 1], .55)),
    "bow": ((-8, [0, 4.5, 1], .85), (-12, [1, 0, 1], .6)),
    "fist": ((-70, [0, 2.5, 1.5], .8), (-55, [1, 3.5, 0], .7)),
    "book": ((-62, [0, 3, 1.5], .75), (-48, [1, 3.5, 0], .7)),
    "crossbow": ((-55, [0, 4, 1], .82), (-48, [1, 2.5, 0], .65)),
}


def display(sprite, kind):
    third, first = POSES[kind]
    x0, y0, x1, y1 = sprite.bounds()
    angle = math.radians(-38)
    corners = []
    for x in (x0, x1):
        for y in (y0, y1):
            mx, my = x - W / 2, y + sprite.base() - 8
            corners.append((math.cos(angle) * mx - math.sin(angle) * my, math.sin(angle) * mx + math.cos(angle) * my))
    xs, ys = zip(*corners)
    scale = min(.8, 14 / max(max(xs) - min(xs), max(ys) - min(ys)))
    out = {"gui": {
        "rotation": [0, 0, -38],
        "scale": [round(scale, 4)] * 3,
        "translation": [round(-scale * (min(xs) + max(xs)) / 2, 3), round(-scale * (min(ys) + max(ys)) / 2, 3), 0],
    }}
    def held(lean, move, size):
        # A lowered model is pushed back along the weapon's own axis so the fist stays on the grip.
        back = -sprite.lift() * size
        a = math.radians(lean)
        move = [round(move[0], 3), round(move[1] + back * math.cos(a), 3), round(move[2] + back * math.sin(a), 3)]
        return {"rotation": [0, 90, lean], "translation": move, "scale": [size] * 3}

    for hand in ("right", "left"):
        out["thirdperson_" + hand + "hand"] = held(*third)
        out["firstperson_" + hand + "hand"] = held(*first)
    # Shown on stands and in the weapon reveal: upright, centred on its own middle.
    mid_y = (y0 + y1) / 2 + sprite.base() - 8
    out["fixed"] = {"rotation": [0, 180, 0], "translation": [0, round(-mid_y * .5, 3), 0], "scale": [.5] * 3}
    out["ground"] = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [.4] * 3}
    return out


def build(g):
    for key, (design, _, kind) in WEAPONS.items():
        sprite = design()
        sheet = sprite.texture()
        if sprite.animated():
            g.save(sheet, "textures", "item", "legendy", "bron", key + ".png")
            g.write_json({"animation": {"frametime": 3, "interpolate": True}},
                         "textures", "item", "legendy", "bron", key + ".png.mcmeta")
        else:
            g.save(sheet.crop((0, 0, sheet.width, sheet.width)), "textures", "item", "legendy", "bron", key + ".png")
        g.write_json({
            "textures": {"t": "mchosting:item/legendy/bron/" + key, "particle": "mchosting:item/legendy/bron/" + key},
            "display": display(sprite, kind),
            "elements": sprite.elements(),
        }, "models", "item", "legendy", "bron", key + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/bron/" + key}},
                     "items", "legendy", "bron", key + ".json")


def sheet(path, size=300):
    keys = list(WEAPONS)
    cols = 5
    out = Image.new("RGBA", (cols * size, (len(keys) + cols - 1) // cols * (size + 26)), (24, 22, 40, 255))
    d = ImageDraw.Draw(out)
    for i, key in enumerate(keys):
        design, name, _ = WEAPONS[key]
        picture = design().render(size)
        x, y = i % cols * size, i // cols * (size + 26)
        out.alpha_composite(picture, (x, y))
        d.text((x + size / 2, y + size + 10), f"{i + 1:02d} {key.upper()} - {name}", anchor="mm",
               fill=(240, 235, 255, 255), font=FONT)
    out.save(path)


def renders(folder):
    os.makedirs(folder, exist_ok=True)
    for key, (design, _, _) in WEAPONS.items():
        design().render(512, margin=.08).save(os.path.join(folder, key + ".png"))


if __name__ == "__main__":
    if sys.argv[1] == "sheet":
        sheet(sys.argv[2])
    elif sys.argv[1] == "renders":
        renders(sys.argv[2])
