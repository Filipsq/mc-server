"""The recipes of the hatchery eggs: one function per region, ten eggs each (see legendy_eggs.py for the kit).

In every region the eggs 2c and 2c + 1 share a theme (they come from one dungeon); the second one is richer, and
the themes grow from plain shells to crowned, ringed and horned ones.
"""

import math

from legendy_eggs import (Art, Egg, above, band, below, cracks, facets, fade, mottled, noise, plain, scales, spots,
                          sprinkle, stripes, tone, mix, wave)

GOLD, GOLD_D, GOLD_L = "e9b93c", "a87420", "ffe88c"
CREAM, WHITE, INK = "f6ecd0", "ffffff", "1d1a24"


def soft(color, seed=0, spread=.07):
    """A shell colour with gentle voxel grain."""
    return mottled((color, tone(color, 1 + spread), tone(color, 1 - spread)), seed, weights=(4, 2, 2))


def gold_hoop(e, y, **kw):
    return e.hoop(y, GOLD, corner=GOLD_D, **kw)


# ------------------------------------------------------------------------------------------ 0 Zielona Dolina

G_DARK, G_MID, G_LIGHT, G_LEAF, G_PALE = "2c6e2f", "3b8a38", "55a646", "8fd052", "c8ee7c"
WOOD, WOOD_D, EMERALD, EMERALD_L = "7b5230", "553620", "1fc46a", "8ff5b4"


def _leaf(w, h, lift=.5, color=G_LEAF, vein=G_PALE, edge=G_DARK, x0=None, x1=None):
    a = Art(w, h)
    a.leaf(w / 2 if x0 is None else x0, h - .5, w / 2 if x1 is None else x1, .5, w / 2 - 1, color, None, lift)
    a.outline(edge)
    a.line(w / 2 if x0 is None else x0, h - 2, w / 2 if x1 is None else x1, 2, vein, lift)
    return a


def _flower(size=7, petal=WHITE, heart=GOLD, lift=.5, shade="d9e4ee"):
    a = Art(size, size)
    c = size / 2
    for k in range(5):
        ang = math.radians(-90 + k * 72)
        a.disc(c + math.cos(ang) * size * .27, c + math.sin(ang) * size * .27, size * .23, petal, lift)
    a.disc(c, c, size * .16, heart, lift)
    return a


def valley(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 7.0, .4)
    grass = mottled((G_MID, G_DARK, G_LIGHT), i, weights=(5, 2, 2))
    if c == 0:      # leaves
        e.paint(spots(6, 8, 2.6, G_LEAF, i, .7, 3, 30, inner=G_PALE) if rich else sprinkle(G_LIGHT, .05, i), grass)
        e.decal(_leaf(13, 23), 0, cy=15)
        if rich:
            for side in (1, 2, 3):
                e.decal(_leaf(9, 15, .5), side, cy=16)
            e.decal(_leaf(9, 13, .5, x1=1.5), 0, cx=8, cy=21)
            e.decal(_leaf(9, 13, .5, x1=7.5), 0, cx=24, cy=21)
            e.top(1, 2, WOOD)
            e.box(-3, 18.5, -.5, 3, 1, 1, G_LEAF).box(0, 19, -.5, 3, 1, 1, G_LEAF).box(-.5, 19, -.5, 1, 1.5, 1, WOOD)
        else:
            e.decal(_leaf(9, 15, 0), 2, cy=16)
        e.shards = (G_MID, G_LEAF, G_PALE)
    elif c == 1:    # vines
        e.paint(wave(13, .8, WOOD, 3, 5, .1), wave(20, .8, "9a6a3a", 2, 6, .55),
                spots(9, 6, 1.5, G_LEAF, i + 3, .55, 4, 29), grass)
        curl = Art.of((
            "..oooo....",
            ".o....o...",
            "o..oo..o..",
            "o.o..o.o..",
            "o.o.oo.o..",
            "o..o...o..",
            ".o....o...",
            "..oooo.o..",
            ".......o..",
            ".......o..",
            "......o...",
            ".....o....",), {"o": "b98548"}, {"o": .5})
        e.decal(curl, 0, cx=15, cy=14)
        for k, (phi, y) in enumerate(((45, 12), (-45, 8), (135, 9), (-135, 13), (90, 6), (-90, 11))):
            e.stud(phi, y, G_LEAF if k % 2 else G_PALE, 2, 1, .8)
        if rich:
            e.hoop(6.5, WOOD, .7, .8, corner="9a6a3a")
            e.hoop(13.5, WOOD, .7, .8, corner="9a6a3a")
            for phi in range(0, 360, 90):
                e.stud(phi + 22.5, 7.5, G_PALE, 1.5, 1.5, 1.2)
                e.stud(phi - 22.5, 14.5, G_LEAF, 1.5, 1.5, 1.2)
            e.top(1, 2.5, WOOD).box(.5, 18.5, -.5, 2, 1, 1, WOOD).box(1.5, 17.5, -.5, 1, 1, 1, G_LEAF)
        e.shards = (G_DARK, "9a6a3a", G_LEAF)
    elif c == 2:    # flowers
        e.paint(spots(7, 7, 1.6, WHITE, i, .5, 3, 30, inner=GOLD), wave(16, .6, G_LEAF, 5, 3), grass)
        e.decal(_flower(9), 0, cx=16, cy=13)
        e.decal(_flower(7), 0, cx=9, cy=21).decal(_flower(7), 0, cx=23, cy=22)
        for side in (1, 2, 3):
            e.decal(_flower(9, lift=0 if not rich else .5), side, cx=16, cy=15)
        e.stud(0, 10.5, GOLD, 1.5, 1.5, 1.1)
        if rich:
            e.hoop(14.2, G_LEAF, .8, .8, corner=G_PALE)
            for phi in range(0, 360, 45):
                r = e.surf(phi, 14.2) + .6
                e.orn(phi, -1, 1, 14.2, 16.2, r, r + 1, WHITE if phi % 90 == 0 else "ffd0e4")
                e.orn(phi, -.5, .5, 14.7, 15.7, r + .6, r + 1.4, GOLD)
            e.top(2, 1, GOLD).top(4, .6, WHITE, y=16.9)
        e.shards = (G_MID, WHITE, GOLD)
    elif c == 3:    # emeralds
        e.paint(wave(16, .55, GOLD, 4, 9, 0, True), wave(16, .55, GOLD, 4, 9, .5, True), grass)
        e.gem(0, 10.5, EMERALD, 4 if rich else 3, 5 if rich else 4, .8, rim=GOLD)
        for phi in (90, 180, 270):
            e.gem(phi, 10.5, EMERALD, 2, 3, .6, rim=GOLD)
        for phi in (45, 135, 225, 315):
            e.gem(phi, 6 if rich else 10.5, EMERALD, 1.5, 1.5, .6)
        if rich:
            for phi in (45, 135, 225, 315):
                e.gem(phi, 14, EMERALD, 1.5, 1.5, .6)
            gold_hoop(e, 3.2, thick=.6, tall=.8)
            e.top(3, 1, GOLD).top(2, 2, EMERALD, glow=True, y=18).top(1, .6, EMERALD_L, glow=True, y=20)
        e.shards = (G_MID, EMERALD, GOLD)
    else:           # the crown of the valley
        e.paint(below(24, WOOD_D, 6, 2.2), below(22.5, WOOD, 6, 2.2), above(6, G_LEAF, 8, 1.5),
                spots(8, 6, 1.4, G_PALE, i, .5, 7, 20), grass)
        sprig = Art(15, 15)
        sprig.leaf(7.5, 14, 7.5, 1, 3.4, GOLD, None, .5)
        sprig.leaf(7, 12, 1, 5, 2.6, GOLD, None, .5)
        sprig.leaf(8, 12, 14, 5, 2.6, GOLD, None, .5)
        sprig.outline(GOLD_D)
        sprig.line(7.5, 13, 7.5, 3, GOLD_L, .5)
        e.decal(sprig, 0, cy=14)
        gold_hoop(e, 5.2, thick=.7)
        for phi in range(45, 360, 90):
            e.gem(phi, 5.2, EMERALD, 1.5, 1.5, 1.3)
        e.top(4, 1, GOLD).top(2, 2.5, EMERALD, glow=True, y=18).top(1, .7, EMERALD_L, glow=True, y=20.5)
        if rich:
            for s in (-1, 1):
                e.horn(s, 12.5, WOOD, G_LEAF)
                e.box(s * 8.2 - 1, 16.5, -1.5, 2, 1, 3, G_LEAF)
            for phi in (90, 180, 270):
                e.decal(_leaf(9, 13, .5, GOLD, GOLD_L, GOLD_D), phi // 90, cy=14)
            for phi in range(0, 360, 90):
                e.gem(phi, 5.2, EMERALD, 2, 2, 1.3)
        e.shards = (G_MID, WOOD, EMERALD)
    return e


# ------------------------------------------------------------------------------------------ 1 Złote Wydmy

SAND, SAND_L, SAND_D, OCHRE, UMBER = "e3bd70", "f3dc9c", "c9994c", "b06f2e", "7c4a22"
LAPIS, TURQ, RUBY = "2c5fb8", "2fb9ae", "d8452c"

SCARAB = (
    "....hh.hh....",
    "...h.hhh.h...",
    "l...hhhhh...l",
    ".l.bbbbbbb.l.",
    "..lbbgbgbbl..",
    "...bbgbgbb...",
    "lllbbgbgbblll",
    "...bbgbgbb...",
    "..lbbgbgbbl..",
    ".l.bbbbbbb.l.",
    "l...bbbbb...l",
    ".....bbb.....",
)
ANKH = (
    "..oooo..",
    ".oo..oo.",
    ".oo..oo.",
    "..oooo..",
    "oooooooo",
    "oooooooo",
    "...oo...",
    "...oo...",
    "...oo...",
    "...oo...",
    "...oo...",
)


def _diamond(size, color, core, rim, lift=.5):
    a = Art(size, size)
    c = size / 2
    for y in range(size):
        for x in range(size):
            d = abs(x + .5 - c) + abs(y + .5 - c)
            if d <= c:
                a.dot(x, y, rim if d > c - 1.2 else core if d < c * .42 else color, lift)
    return a


def _sun(size, rays=8, disc=GOLD_L, ray=GOLD, lift=.5, rim=GOLD_D):
    a = Art(size, size)
    c = size / 2
    a.star(c, c, c, c * .5, rays, ray, lift)
    a.outline(rim)
    a.disc(c, c, c * .5, rim, lift)
    a.disc(c, c, c * .5 - 1, disc, lift + .5 if lift else 0)
    return a


def dunes(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 7.0, .43, 2.2)
    sand = soft(SAND, i, .06)
    if c == 0:      # dunes
        e.paint(wave(6, 1.2, SAND_L, 3, 1.5, .2), wave(11, 1.5, OCHRE, 2, 2.5, .1), wave(14.5, .8, UMBER, 2, 2.5, .13),
                wave(20, 1.6, OCHRE, 3, 2, .6), wave(23, .8, UMBER, 3, 2, .63), wave(27, 1.2, SAND_D, 4, 1.2), sand)
        if rich:
            e.hoop(4.2, SAND_L, .5, .8, corner=SAND)
            e.hoop(9.6, OCHRE, .6, 1, corner=UMBER)
            e.decal(_sun(9, 8, lift=.5), 0, cy=7)
            e.top(2, 1, SAND_L).top(1, 1, GOLD, y=18)
        e.shards = (SAND, OCHRE, UMBER)
    elif c == 1:    # gold diamonds
        e.paint(wave(16, .6, GOLD_D, 6, 10, 0, True), wave(16, .6, GOLD_D, 6, 10, .5, True),
                band(1, 3, GOLD), band(29, 31, GOLD), sand)
        e.decal(_diamond(13, GOLD, CREAM, GOLD_D), 0, cy=15)
        for side in (1, 2, 3):
            e.decal(_diamond(9 if not rich else 11, GOLD, CREAM, GOLD_D, .5 if rich else 0), side, cy=15)
        if rich:
            for phi in range(45, 360, 90):
                e.gem(phi, 9.5, GOLD_L, 2, 2, .8, rim=GOLD_D)
                e.stud(phi, 4.5, GOLD, 1.5, 1.5, .8)
                e.stud(phi, 14, GOLD, 1.5, 1.5, .8)
            gold_hoop(e, 2.4, thick=.5, tall=.8)
            e.top(3, 1, GOLD).top(1.5, 1.5, CREAM, y=18)
        e.shards = (SAND, GOLD, CREAM)
    elif c == 2:    # scarabs
        e.paint(band(2, 4, GOLD), band(4, 6, LAPIS), band(26, 28, LAPIS), band(28, 30, GOLD),
                stripes(16, .5, TURQ, 0, 6, 7), stripes(16, .5, TURQ, 0, 25, 26), sand)
        legend = {"h": UMBER, "b": "b5762a", "g": GOLD_L, "l": "5a3a1c"}
        beetle = Art.of(SCARAB, legend, {"b": 1, "g": 1, "h": .5})
        if rich:
            wings = Art(27, 14)
            for j in range(9):
                for x in range(1 + j, 13):
                    wings.dot(x, j + (12 - x) // 3, GOLD if j == 0 else TURQ if j % 3 == 0 else LAPIS, .5)
            wings.mirror().outline(GOLD_D)
            e.decal(wings, 0, cy=13)
            e.decal(beetle, 0, cy=16)
            e.gem(0, 15.2, RUBY, 2, 2, .8, rim=GOLD)
            gold_hoop(e, 3.4, thick=.6, tall=.8)
            for side in (1, 3):
                e.decal(Art.of(SCARAB, legend, {"b": .5, "g": .5}), side, cy=16)
        else:
            e.decal(beetle, 0, cy=15)
        e.shards = (SAND, "b5762a", LAPIS)
    elif c == 3:    # the sun
        sky = fade("c8792c", "8a4a20", i)
        if rich:
            e.paint(wave(23, 1.2, SAND_L, 3, 1.5), below(24, SAND, 3, 1.5), sky)
            e.decal(_sun(19, 12), 0, cy=14, flat=True)
            e.gem(0, 10, GOLD_L, 3, 3, .8)
            for side in (1, 2, 3):
                e.decal(_sun(11, 8), side, cy=14, flat=True)
            for phi in range(0, 360, 45):
                e.spike(phi, 14.6, 1.6, GOLD, 1, 1)
            e.top(3, 1, GOLD).top(1.5, 2, GOLD_L, y=18, glow=True)
        else:
            e.paint(sky)
            e.decal(_sun(17, 8, ray=GOLD_L, disc="fff3b0"), 0, cy=15, flat=True)
            e.decal(_sun(11, 8, lift=0), 2, cy=15)
        e.shards = ("b9702a", GOLD, GOLD_L)
    else:           # the pharaoh's egg
        e.paint(stripes(14, .5, LAPIS, 0, 0, 13), band(0, 13, GOLD), band(13, 15, GOLD_D),
                band(24, 26, TURQ), band(26, 28, GOLD), sand)
        plate = Art(12, 15)
        plate.rect(1, 0, 11, 15, LAPIS, .5).rect(0, 1, 12, 14, LAPIS, .5).outline(GOLD)
        plate.paste(Art.of(ANKH, {"o": GOLD_L}, {"o": 1}), 2, 2)
        e.decal(plate, 0, cy=20)
        gold_hoop(e, 9.6, thick=.7, tall=1.2)
        for phi in range(45, 360, 90):
            e.gem(phi, 9.6, TURQ, 1.5, 1.2, 1.3)
        e.top(4, 1, GOLD).top(3, 1, GOLD_L, y=18).top(2, 1, GOLD, y=19).top(1, 1, GOLD_L, y=20)
        if rich:
            for phi in (90, 180, 270):
                e.gem(phi, 9.6, RUBY, 2, 1.6, 1.3)
            gold_hoop(e, 3.4, thick=.6, tall=.8)
            # the cobra on the brow
            r = e.face(14.5)
            e.orn(0, -1, 1, 13.5, 16.5, r - .5, r + 1, GOLD)
            e.orn(0, -1.5, 1.5, 15.5, 17.5, r + .5, r + 1.5, GOLD_L)
            e.orn(0, -.5, .5, 16, 17, r + 1.5, r + 2, RUBY, True)
            for s in (-1, 1):       # the striped cloth falling on the shoulders
                e.orn(90 * s, -2.5, 2.5, 6, 13, e.face(10, 0, 1) - .3, e.face(10, 0, 1) + .8, LAPIS)
                e.orn(90 * s, -2.5, 2.5, 8, 9, e.face(10, 0, 1), e.face(10, 0, 1) + 1, GOLD)
                e.orn(90 * s, -2.5, 2.5, 11, 12, e.face(10, 0, 1), e.face(10, 0, 1) + 1, GOLD)
        e.shards = (GOLD, LAPIS, TURQ)
    return e


# ------------------------------------------------------------------------------------------ 2 Kraina Lodu

ICE, ICE_L, ICE_D, DEEP, SNOW, SILVER = "8ccff2", "c8ecff", "4f9ed8", "2d68ad", "f4fbff", "c4d4e6"


def _flake(size, color=SNOW, lift=.5, core=None):
    a = Art(size, size)
    c = size / 2
    r = c - .5
    for k in range(6):
        ang = math.radians(k * 60 + 90)
        dx, dy = math.cos(ang), math.sin(ang)
        a.line(c - .5, c - .5, c - .5 + dx * r, c - .5 + dy * r, color, lift)
        for t, length in ((.55, .3), (.8, .18)):
            if size < 11 and t > .6:
                continue
            for turn in (-60, 60):
                b = math.radians(k * 60 + 90 + turn)
                x, y = c - .5 + dx * r * t, c - .5 + dy * r * t
                a.line(x, y, x + math.cos(b) * r * length, y + math.sin(b) * r * length, color, lift)
    if core:
        a.disc(c, c, 1.6, core, lift)
    return a


def frost(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 6.0, .38, 1.75)
    ice = mottled((ICE, ICE_L, ICE_D), i, weights=(5, 2, 2))
    if c == 0:      # a cap of snow
        e.paint(above(9 if rich else 7, SNOW, seed=i, drip=7), above(11 if rich else 9, ICE_L, seed=i, drip=7),
                sprinkle(SNOW, .04, i), fade(ICE, DEEP, i))
        if rich:
            e.hoop(13.2, SNOW, .8, 1.4, corner="dfeefa")
            for phi in range(0, 360, 45):
                r = e.surf(phi, 12) + .4
                e.orn(phi, -.5, .5, 12.5 - 1.5 - (phi % 90) / 45, 12.6, r - .6, r + .4, ICE_L, True)
            e.top(3, 1, SNOW).top(1.5, 1, SNOW, y=18)
        e.shards = (ICE, SNOW, DEEP)
    elif c == 1:    # snowflakes
        e.paint(sprinkle(SNOW, .035, i), band(29, 31, SILVER) if rich else sprinkle(ICE_L, .02, i + 1),
                mottled((DEEP, "275c9c", "3877bd"), i, weights=(4, 2, 2)))
        e.decal(_flake(17 if rich else 15, core=ICE_L if rich else None), 0, cy=15, flat=True)
        if rich:
            for side in (1, 2, 3):
                e.decal(_flake(13, lift=0), side, cy=15)
            e.gem(0, 9.5, ICE_L, 1.5, 1.5, .9)
            e.hoop(2.6, SILVER, .5, .8, corner=SNOW)
            for phi in range(45, 360, 90):
                e.stud(phi, 12.5, SNOW, 1, 1, .8, glow=True)
                e.stud(phi, 6, SNOW, 1, 1, .8, glow=True)
        else:
            e.decal(_flake(9, lift=0), 1, cy=15).decal(_flake(9, lift=0), 3, cy=15).decal(_flake(11, lift=0), 2, cy=15)
        e.shards = (DEEP, SNOW, ICE_L)
    elif c == 2:    # icicles
        e.paint(cracks(SNOW, i, 8, 3, 28, .7), ice)
        for k, phi in enumerate(range(45, 360, 90)):
            e.crystal(phi, 11, 4.5 + (k % 2), ICE_L, 1.6, tip=SNOW)
        if rich:
            for k, phi in enumerate(range(0, 360, 90)):
                e.crystal(phi, 12.5, 3.5, ICE, 1.4, tip=SNOW)
                e.spike(phi + 45, 6.5, 2.4, ICE_L, 1.5, 1.5, True)
            e.top(2, 2, ICE_L, glow=True).top(1, 2, SNOW, y=19, glow=True)
        e.shards = (ICE, ICE_L, SNOW)
    elif c == 3:    # cut ice
        e.paint(facets((ICE, ICE_L, ICE_D, "a9dcf7", SNOW), 6, 8, i))
        e.decal(_diamond(11, ICE_L, SNOW, DEEP, .5), 0, cy=15)
        e.gem(0, 9.5, SNOW, 1.5, 1.5, 1.1)
        if rich:
            for side in (1, 2, 3):
                e.decal(_diamond(9, ICE_L, SNOW, DEEP, .5), side, cy=15)
            e.hoop(4, SILVER, .5, .8, corner=SNOW)
            e.top(2, 3.5, ICE_L, glow=True).top(1, 1.5, SNOW, y=20.5, glow=True)
            for s in (-1, 1):
                e.top(1.5, 2.2, ICE, x=s * 1.9, y=16.4, glow=True)
                e.top(1.5, 2.2, ICE, z=s * 1.9, y=16.4, glow=True)
        e.shards = (ICE_L, ICE_D, SNOW)
    else:           # the frozen crown
        e.paint(scales(9, 5, ICE_L, 3, 29), above(4, SNOW), band(27, 29, SILVER), fade(ICE, DEEP, i))
        e.decal(_flake(17, core=ICE_L, lift=.5), 0, cy=16, flat=True)
        e.gem(0, 9, "eaffff", 2, 2, 1.1, rim=SILVER)
        e.hoop(13.3, SILVER, .7, 1, corner=SNOW)
        for k, phi in enumerate(range(0, 360, 45)):
            r = e.surf(phi, 13.5) + .7
            e.orn(phi, -.7, .7, 13.8, 16 + (2.2 if k % 2 == 0 else .6), r - 1.2, r, ICE_L if k % 2 == 0 else ICE, True)
        e.top(1.6, 3, SNOW, glow=True)
        if rich:
            for s in (-1, 1):
                e.horn(s, 10.5, ICE, SNOW, 1.1)
            e.hoop(3.4, SILVER, .6, .8, corner=SNOW)
            for phi in range(45, 360, 90):
                e.gem(phi, 3.4, ICE_L, 1.4, 1.2, 1.2)
            for side in (1, 2, 3):
                e.decal(_flake(13, lift=0), side, cy=16)
        e.shards = (ICE, SILVER, SNOW)
    return e


# ------------------------------------------------------------------------------------------ 3 Koralowa Rafa

CORAL, PINK, ROSE, SEA, SEA_D, SEA_L = "ff7f8a", "ffb6c8", "dd4f78", "2fa8ba", "1c7896", "86e2e2"
PEARL, SANDY = "fff3ee", "f3d9a6"

TRIDENT = (
    "o...o...o",
    "o...o...o",
    "oo..o..oo",
    ".o..o..o.",
    ".ooooooo.",
    "..ooooo..",
    "....o....",
    "....o....",
    "...ooo...",
    "....o....",
    "....o....",
    "....o....",
    "....o....",
    "....o....",
)


def _scallop(size, color=PEARL, rib="f08aa6", lift=.5, rim=ROSE):
    a = Art(size, size)
    c = size / 2
    for y in range(size):
        for x in range(size):
            dx, dy = x + .5 - c, y + .5 - (size - 2.5)
            d = math.hypot(dx, dy)
            if dy <= .5 and d <= size - 3:
                ang = math.degrees(math.atan2(-dy, dx))
                ribbed = int((ang + 9) / 18) % 2 == 0 or d > size - 4.2
                a.dot(x, y, rib if ribbed and d > 2 else color, lift)
    a.rect(int(c) - 2, size - 3, int(c) + 3, size - 1, rib, lift)
    a.outline(rim or tone(rib, .75))
    return a


def _coral(w, h, color=CORAL, tip=PINK, lift=.5, seed=0):
    a = Art(w, h)

    def grow(x, y, ang, length, depth):
        x1, y1 = x + math.cos(ang) * length, y - math.sin(ang) * length
        a.line(x, y, x1, y1, color, lift, 2 if depth < 2 else 1)
        if depth >= 3 or length < 2.5:
            a.dot(x1, y1, tip, lift)
            return
        spread = .55 + noise(depth, int(x * 3), seed) * .3
        grow(x1, y1, ang + spread, length * .72, depth + 1)
        grow(x1, y1, ang - spread, length * .72, depth + 1)
    grow(w / 2 - .5, h - 1, math.pi / 2, h * .36, 0)
    return a


def reef(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 7.0, .36, 1.9)
    if c == 0:      # waves and bubbles
        e.paint(below(27, SANDY, 5, 1.2) if rich else wave(40, 1, SEA, 1),
                wave(8, .7, PEARL, 5, 1.6), wave(14, .7, SEA_L, 4, 1.8, .3), wave(20, .7, PEARL, 5, 1.6, .6),
                spots(7, 6, 1.6, SEA_L, i, .45, 3, 26, inner=PEARL), fade(SEA_L, SEA_D, i))
        if rich:
            for k, (phi, y) in enumerate(((0, 11), (45, 7), (90, 12), (135, 8), (180, 11), (225, 6), (270, 12),
                                         (315, 9), (22.5, 14), (202.5, 14))):
                e.stud(phi, y, PEARL if k % 2 else SEA_L, 1.5, 1.5, .9, glow=True)
            for phi in range(45, 360, 90):
                e.stud(phi, 2.6, PINK, 2, 1, .7)
            e.top(2, 1, PEARL)
        e.shards = (SEA, SEA_L, PEARL)
    elif c == 1:    # scallop shells
        e.paint(scales(8, 6, "f593ad", 0, 32), soft(PINK, i, .04))
        e.decal(_scallop(17 if rich else 15), 0, cy=15, flat=True)
        if rich:
            for side in (1, 2, 3):
                e.decal(_scallop(13, lift=.5 if side == 2 else 0), side, cy=15, flat=True)
            e.hoop(2.8, PEARL, .5, .8, corner=PINK)
            e.top(4, 1, ROSE).top(2, 2, PEARL, y=18, glow=True).top(5, .6, PINK, d=2, y=17.6, z=-1.5)
            e.gem(0, 6.6, PEARL, 1.5, 1.5, .9)
        else:
            e.decal(_scallop(11, lift=0), 2, cy=15)
        e.shards = (PINK, ROSE, PEARL)
    elif c == 2:    # corals
        e.paint(spots(8, 7, 1.3, SEA_L, i, .4, 2, 30), fade(SEA, "165e7c", i))
        e.decal(_coral(17, 20, seed=i), 0, cy=16, flat=True)
        e.decal(_coral(13, 16, "ffa64d", "ffd08a", 0, i + 1), 1, cy=17)
        e.decal(_coral(13, 16, "ffa64d", "ffd08a", 0, i + 2), 3, cy=17)
        e.decal(_coral(15, 18, lift=0, seed=i + 3), 2, cy=16)
        if rich:
            for k, phi in enumerate(range(45, 360, 90)):
                r = e.surf(phi, 12)
                color, tip = (CORAL, PINK) if k % 2 == 0 else ("ffa64d", "ffd08a")
                e.orn(phi, -.6, .6, 11, 15.5, r - .8, r + .4, color)
                e.orn(phi, -1.8, -.6, 13, 14, r - .6, r + .2, color)
                e.orn(phi, -2.4, -1.4, 13.5, 16.5, r - .6, r + .2, color)
                e.orn(phi, .6, 1.8, 12, 13, r - .6, r + .2, color)
                e.orn(phi, 1.4, 2.4, 12.5, 15, r - .6, r + .2, color)
                e.orn(phi, -.5, .5, 15.5, 16.5, r - .7, r + .3, tip)
            e.top(1.2, 2.5, CORAL).top(3.5, 1, CORAL, d=1, y=18.5).top(1, 1.5, PINK, x=-1.4, y=19.5)
            e.top(1, 1, PINK, x=1.4, y=19.5)
        e.shards = (SEA, CORAL, PINK)
    elif c == 3:    # pearls
        e.paint(scales(9, 5, "f3c3cf", 0, 32), fade(PEARL, "ffd4dc", i))
        for phi8 in range(16):
            phi = phi8 * 22.5
            e.stud(phi, 8.2 + (1.0 if phi8 % 2 else 0), PEARL if phi8 % 2 == 0 else "ffe1ea", 1.4, 1.4, 1.0, glow=True)
        e.decal(_scallop(13, GOLD_L, GOLD, .5, GOLD_D), 0, cy=10, flat=True)
        e.stud(0, 11, PEARL, 2, 2, 1.6, glow=True)
        if rich:
            for phi8 in range(8):
                e.stud(phi8 * 45 + 22.5, 13.6, PEARL, 1.2, 1.2, 1.0, glow=True)
            # an open clam with a pearl on the crown
            e.top(5, 1, ROSE, d=4).top(4, .6, PINK, d=3, y=18)
            e.top(2, 2, PEARL, y=18.4, glow=True)
            e.box(-2.5, 18, -3, 5, 4, 1, ROSE).box(-2, 18.5, -2.4, 4, 3, .5, PINK)
            gold_hoop(e, 3, thick=.5, tall=.8)
        e.shards = (PEARL, "ffc4d2", GOLD)
    else:           # the crown of the reef
        e.paint(band(22, 24, GOLD), band(24, 25, GOLD_D), wave(27, .8, SEA_L, 6, 1), scales(9, 5, SEA_D, 2, 22),
                fade(SEA_L, SEA, i))
        e.decal(Art.of(TRIDENT, {"o": GOLD_L}, {"o": .5}).outline(GOLD_D), 0, cy=13)
        gold_hoop(e, 5.6, thick=.7, tall=1)
        for phi in range(0, 360, 45):
            e.stud(phi, 5.6, PEARL, 1.4, 1.4, 1.4, glow=True)
        for k, phi in enumerate(range(45, 360, 90)):
            r = e.surf(phi, 14.5) + .4
            e.orn(phi, -.7, .7, 14, 18.5 + k % 2, r - 1.2, r, CORAL)
            e.orn(phi, -.5, .5, 18.5 + k % 2, 19.5 + k % 2, r - 1, r - .2, PINK)
            e.orn(phi, .7, 1.7, 15.5, 16.5, r - 1, r - .2, CORAL)
        e.top(2, 2, PEARL, glow=True).top(3, .8, GOLD, y=16.6)
        if rich:
            for s in (-1, 1):       # fins
                r = e.face(10, 0, 1)
                for n in range(3):
                    e.orn(90 * s, -.5, .5, 8 + n * 1.5, 12 + n * .8, r + n * 1.1 - .5, r + n * 1.1 + 1.2,
                          (SEA_L, SEA, SEA_L)[n])
                e.decal(_scallop(11, lift=0), 2 + s, cy=14)
            for phi in range(0, 360, 90):
                r = e.surf(phi, 14.5) + .4
                e.orn(phi, -.6, .6, 14.5, 17.6, r - 1.1, r, "ffa64d")
            e.gem(0, 5.6, CORAL, 2.2, 1.8, 1.5)
        e.shards = (SEA, GOLD, CORAL)
    return e


# ------------------------------------------------------------------------------------------ 4 Grzybowy Las

CAP, CAP_D, STEM, STEM_D, MOSS, MOSS_D = "c6402c", "8f2a22", "efe3c8", "cdb992", "5f8038", "3f5a28"
SPORE, DUSK, DUSK_L, BARK, BARK_D, SHELF = "45e6cc", "3a2c52", "57427a", "6f4c30", "4a3220", "e39a3c"


def _rune_ring(size, color=SPORE, lift=.5):
    a = Art(size, size)
    c = size / 2
    a.ring(c, c, c, color, 1.2, lift)
    a.ring(c, c, c - 3, color, 1.0, lift)
    for k in range(3):
        ang = math.radians(90 + k * 120)
        a.line(c - .5, c - .5, c - .5 + math.cos(ang) * (c - 3), c - .5 - math.sin(ang) * (c - 3), color, lift)
    a.disc(c, c, 1.6, WHITE, lift)
    return a


def mushrooms(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 6.6, .43, 2.1)
    if c == 0:      # the toadstool
        e.paint(above(15, None, 0), spots(6, 6, 2.0, WHITE, i, .9, 0, 15), above(13.5, CAP, 8, .8),
                above(15, CAP_D, 8, .8), stripes(22, .4, STEM_D, 0, 15, 19), mottled((STEM, "f7efdc", STEM_D), i,
                                                                                  weights=(5, 2, 1)))
        if rich:
            e.hoop(9.6, CAP, 1.1, 1.3, corner=CAP_D)
            for phi in range(0, 360, 45):
                e.stud(phi, 9.6, WHITE, 1.4, 1, 1.6)
                e.stud(phi + 22.5, 13.2, WHITE, 1.6, 1.6, .7)
            e.top(2, .7, WHITE)
        e.shards = (CAP, STEM, WHITE)
    elif c == 1:    # mushrooms growing on a mossy shell
        e.paint(above(9, MOSS, seed=i, drip=9), spots(8, 6, 1.2, "8fb04c", i, .4, 0, 14),
                mottled((BARK, BARK_D, "83603c"), i, weights=(4, 2, 2)))
        for k, (phi, y) in enumerate(((0, 9), (112.5, 11), (247.5, 8)) if not rich else
                                     ((0, 8), (67.5, 11.5), (135, 8), (202.5, 12), (270, 9), (315, 12))):
            e.shroom(phi, y, (CAP, "d98a2c", "b8527a")[k % 3], .9 if k % 2 else 1.1, dots=None)
        if rich:
            e.top(1.6, 2, STEM).disk(19, 3, 1.2, CAP).top(3.5, .8, "dc5a44", y=20.2)
            for x, z in ((-1.5, -1.5), (1, -.5), (-.5, 1.5)):
                e.box(x, 20.9, z, 1, .3, 1, WHITE)
        e.shards = (BARK, MOSS, CAP)
    elif c == 2:    # glowing spores
        swirl = lambda th, v: SPORE if (th / 360 * 3 + v / 18) % 1 < .07 else None  # noqa: E731
        e.paint(spots(8, 6, 1.5, SPORE, i, .5, 2, 30, inner=WHITE), swirl if rich else sprinkle(SPORE, .03, i),
                mottled((DUSK, DUSK_L, "2c2140"), i, weights=(4, 2, 2)))
        dots = ((0, 10), (90, 7), (180, 11), (270, 8), (45, 13), (225, 13))
        for phi, y in dots:
            e.stud(phi, y, SPORE, 1.4, 1.4, .9, glow=True)
        if rich:
            e.decal(_rune_ring(13), 0, cy=17, flat=True)
            for k, phi in enumerate(range(0, 360, 45)):
                r = e.surf(phi, 12.5)
                e.orn(phi, -.3, .3, 12.5, 14.5 + k % 2, r - .3, r + .3, DUSK_L)
                e.orn(phi, -.8, .8, 14.5 + k % 2, 16 + k % 2, r - .8, r + .8, SPORE, True)
            e.top(1, 2, DUSK_L).top(2.4, 2.4, SPORE, y=19, glow=True).top(1.2, .6, WHITE, y=21.4, glow=True)
        e.shards = (DUSK, SPORE, WHITE)
    elif c == 3:    # bracket fungi on bark
        e.paint(stripes(13, .22, BARK_D), sprinkle("8a6844", .08, i), above(5, MOSS, seed=i, drip=4) if rich else
                sprinkle(BARK_D, .05, i + 1), mottled((BARK, "7b5636", BARK_D), i, weights=(5, 2, 1)))
        spots_ = ((0, 9, 2.5), (90, 12, 2), (-90, 6.5, 2)) if not rich else \
            ((0, 5.5, 2.5), (45, 9, 2), (90, 12.5, 2), (157.5, 8, 2), (225, 11, 2.5), (270, 6, 2), (315, 13, 1.8))
        for phi, y, half in spots_:
            r = e.surf(phi, y) if phi % 90 else e.face(y, 0, int(phi // 90) % 4)
            e.orn(phi, -half, half, y, y + 1, r - .5, r + 1.6, SHELF)
            e.orn(phi, -half + .6, half - .6, y + .2, y + .9, r + 1.6, r + 2.3, CREAM)
            e.orn(phi, -half + .5, half - .5, y + 1, y + 1.5, r - .5, r + 1, "c97a2a")
        if rich:
            e.top(4, .8, MOSS).top(2, .8, "8fb04c", y=17.8)
            for phi in (22.5, 112.5, 202.5, 292.5):
                e.stud(phi, 10, SPORE, 1, 1, .7, glow=True)
        e.shards = (BARK, SHELF, MOSS)
    else:           # forest magic: a great cap, runes and lights
        e.paint(spots(7, 6, 1.7, WHITE, i, .9, 0, 11), above(11, CAP), band(11, 12, CAP_D),
                stripes(20, .4, STEM_D, 0, 12, 15), below(27, MOSS, 7, 1.2), mottled((STEM, "f7efdc", STEM_D), i,
                                                                                    weights=(5, 2, 1)))
        e.decal(_rune_ring(13), 0, cy=20, flat=True)
        e.hoop(11.6, CAP, 1.6, 1.4, corner=CAP_D)
        e.hoop(12.8, CAP, .8, 1.2, corner="dc5a44")
        for phi in range(0, 360, 45):
            e.stud(phi, 11.6, WHITE, 1.6, 1, 2.1)
            if phi % 90 == 0:
                e.stud(phi + 22.5, 14.6, WHITE, 1.5, 1.5, .8)
        e.gem(0, 7, SPORE, 1.5, 1.5, 1.2)
        e.top(2.5, .7, WHITE)
        if rich:
            for k, phi in enumerate((45, 135, 225, 315)):
                e.shroom(phi, 2.2, ("d98a2c", "b8527a")[k % 2], .8)
            for side in (1, 2, 3):
                e.decal(_rune_ring(11, lift=0), side, cy=20)
            e.top(1, 1.6, STEM, y=17.6).top(2.6, 2.4, SPORE, y=19.2, glow=True).top(1.2, .6, WHITE, y=21.6, glow=True)
            for phi in (90, 270):
                r = e.face(7, 0, 1)
                e.orn(phi, -.4, .4, 6, 8, r + 1.6, r + 2.4, SPORE, True)
        e.shards = (CAP, STEM, SPORE)
    return e


# ------------------------------------------------------------------------------------------ 5 Kuźnia Magmy

ROCK, ROCK_L, ROCK_D, LAVA, LAVA_L, LAVA_D = "3c3038", "574851", "251c25", "ff7a1a", "ffcf44", "c9380e"
OBS, OBS_L, OBS_D, IRON, IRON_D, IRON_L = "2b2040", "5c429a", "1a1328", "707683", "454952", "a2a9b6"

HAMMER = (
    ".iiiiiiiii.",
    "iIIIIIIIIIi",
    "iIiiiiiiiIi",
    "iIIIIIIIIIi",
    ".iiiiiiiii.",
    "....ww.....",
    "....ww.....",
    "....ww.....",
    "....ww.....",
    "....ww.....",
    "....gg.....",
    "....gg.....",
)


def forge(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 7.0, .4, 2.0)
    rock = mottled((ROCK, ROCK_L, ROCK_D), i, weights=(5, 2, 2))
    if c == 0:      # hot cracks
        e.paint(cracks(LAVA, i, 9 if rich else 6, 2, 30, 1.0 if rich else .8, LAVA_L), rock)
        if rich:
            for k, (phi, y) in enumerate(((0, 6), (45, 11), (112.5, 7), (180, 10), (225, 5.5), (292.5, 12))):
                e.stud(phi, y, LAVA_L if k % 2 else LAVA, 1.5, 1.5, .7, glow=True)
            e.top(3, .6, LAVA, glow=True).top(1.5, .5, LAVA_L, y=17.6, glow=True)
        e.shards = (ROCK, LAVA, LAVA_L)
    elif c == 1:    # flowing magma
        e.paint(above(4, LAVA_L, seed=i, drip=7), above(8, LAVA, seed=i, drip=13), above(9.5, LAVA_D, seed=i, drip=13),
                sprinkle(LAVA, .02, i), rock)
        e.top(3, .6, LAVA_L, glow=True)
        if rich:
            for k, phi in enumerate(range(0, 360, 45)):
                length = 3 + noise(k, 3, i) * 6
                y = 14.5 - (0 if k % 2 == 0 else 1)
                r = e.surf(phi, y - length / 2)
                e.orn(phi, -.75, .75, y - length, y + .5, r - 1.5, r + .5, LAVA, True)
                e.orn(phi, -1, 1, y - length - .6, y - length + 1, r - 1.5, r + .9, LAVA_L, True)
            e.hoop(15.6, ROCK_D, 1, 1.6, corner=ROCK_L)
            e.top(4, 1, LAVA, y=16.8, glow=True)
        e.shards = (ROCK, LAVA, LAVA_L)
    elif c == 2:    # obsidian plates
        e.paint(facets((OBS, OBS_D, "3a2c58", OBS_L), 6, 8, i), )
        e.hoop(9.2, IRON, .6, 1.2, corner=IRON_D)
        for phi in range(0, 360, 45):
            e.stud(phi, 9.2, GOLD if rich else IRON_L, 1, 1, 1.1)
        if rich:
            for phi in range(0, 360, 90):
                side = phi // 90
                r = e.face(11, 0, side)
                e.orn(phi, -3, 3, 4.5, 8, e.face(6, 0, side) - .4, e.face(6, 0, side) + .7, OBS_D)
                e.orn(phi, -2.5, 2.5, 10.5, 14, r - 1.4, r + .7, OBS_D)
                e.orn(phi, -1.5, 1.5, 11.2, 13.3, r, r + 1.1, OBS_L, True)
                e.orn(phi, -2, 2, 5.2, 7.2, e.face(6, 0, side), e.face(6, 0, side) + 1.1, LAVA, True)
            e.hoop(3.2, IRON, .5, .8, corner=IRON_D)
            e.top(3, 1, IRON).top(1.6, 2, OBS_L, y=18, glow=True)
        else:
            e.gem(0, 12.5, OBS_L, 2, 2, .8)
        e.shards = (OBS, OBS_L, IRON)
    elif c == 3:    # horns
        e.paint(wave(18, 1.2, LAVA, 6, 2.5, 0, True), wave(18, .5, LAVA_L, 6, 2.5, 0, True),
                cracks(LAVA_D, i, 5, 2, 12, .7), rock)
        for s in (-1, 1):
            e.horn(s, 11.5, "d8ceb8" if rich else ROCK_L, CREAM if rich else "d8ceb8", 1.25 if rich else .85)
        e.gem(0, 13.4, LAVA, 2.4 if rich else 1.6, 2.4 if rich else 1.6, .9, rim=IRON_D if rich else None)
        if rich:
            for phi in (135, 180, 225):
                e.crystal(phi, 9 + (phi == 180) * 2, 3, ROCK_L, 1.6, glow=False, tip="d8ceb8")
            e.hoop(2.8, ROCK_D, .7, 1, corner=ROCK_L)
            for phi in range(45, 360, 90):
                e.spike(phi, 2.8, 1.6, "d8ceb8", 1, 1)
        e.shards = (ROCK, LAVA, "d8ceb8")
    else:           # the heart of the forge
        e.paint(wave(16, 2.2, LAVA_D, 5, 1.8, 0, True), wave(16, 1.3, LAVA, 5, 1.8, 0, True),
                wave(16, .5, LAVA_L, 5, 1.8, 0, True), cracks(LAVA, i, 5, 2, 9, .7, LAVA_L), rock)
        e.hoop(11.4, IRON, .7, 1.4, corner=IRON_D)
        e.hoop(5.6, IRON, .7, 1.4, corner=IRON_D)
        for phi in range(0, 360, 45):
            e.stud(phi + 22.5, 11.4 if phi % 90 == 0 or not rich else 5.6, GOLD, 1, 1, 1.2)
            if not rich:
                e.stud(phi + 22.5, 5.6, GOLD, 1, 1, 1.2)
        plate = Art(13, 14)
        plate.rect(1, 0, 12, 14, ROCK_D, .5).rect(0, 1, 13, 13, ROCK_D, .5).outline(GOLD)
        plate.paste(Art.of(HAMMER, {"i": IRON_L, "I": WHITE, "w": "b97a40", "g": GOLD}, dict.fromkeys("iIwg", 1)), 1, 1)
        e.decal(plate, 0, cy=15)
        e.disk(16.6, 3, 1.4, IRON_D).top(3, .5, LAVA_L, y=18, glow=True)
        if rich:
            for s in (-1, 1):
                e.horn(s, 12.6, IRON_D, LAVA, 1.2)
            for k, phi in enumerate(range(0, 360, 45)):
                r = e.surf(phi, 15.5) + .6
                e.orn(phi, -.6, .6, 15.2, 18.4 + (k % 2) * 1.2, r - 1, r, IRON if k % 2 else IRON_L)
            for phi in (90, 270):       # chains
                side = phi // 90
                for n in range(3):
                    r = e.face(8.5, 0, side)
                    e.orn(phi, -.6 + (n % 2) * .3, .6 - (n % 2) * .3, 7 + n * 1.1, 8 + n * 1.1, r - .3, r + .8,
                          IRON_L if n % 2 else IRON)
            e.top(2, 1.6, LAVA, y=18.2, glow=True)
        e.shards = (ROCK, IRON, LAVA)
    return e


# ------------------------------------------------------------------------------------------ 6 Bambusowy Gaj

BAM, BAM_L, BAM_D, JADE, JADE_L, JADE_D = "9ccb50", "c8ea7c", "6b9b35", "2fae7a", "86e6b6", "1b7653"
RED, RED_D, STRAW, STRAW_D = "c9352c", "8e221e", "e2ca7c", "b99a4e"


def _bamboo_leaves(w, h, color=BAM_D, lift=.5, vein=BAM):
    """A bamboo cane with slim leaves to both sides."""
    a = Art(w, h)
    c = w // 2
    for k, (y, side, length) in enumerate(((h * .22, -1, .95), (h * .3, 1, 1.0), (h * .55, -1, 1.0), (h * .62, 1, .9),
                                           (h * .85, -1, .8))):
        reach = (w / 2 - 1) * length
        a.leaf(c + .5, y + 2, c + .5 + side * reach, y - 2.5, 1.5, color, None, lift)
    a.rect(c - 1, 0, c + 2, h, vein, lift)
    for y in range(3, h, 5):
        a.rect(c - 1, y, c + 2, y + 1, color, lift)
    return a


def _coin(size, color=JADE_L, rim=JADE_D, lift=1, square=False):
    a = Art(size, size)
    c = size / 2
    a.disc(c, c, c, rim, lift).disc(c, c, c - 1, color, lift)
    if square:
        a.rect(int(c) - 1, int(c) - 1, int(c) + 2, int(c) + 2, rim, lift)
    else:
        a.disc(c, c, c * .36, rim, lift)
    return a


def bamboo(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 6.2, .46, 2.5)
    if c == 0:      # bamboo stalks
        e.paint(band(9, 10, BAM_D), band(10, 11.5, BAM_L), band(20, 21, BAM_D), band(21, 22.5, BAM_L),
                stripes(8, .1, BAM_D), stripes(8, .22, BAM_L, .12), mottled((BAM, "a6d45c", "92c048"), i))
        if rich:
            e.hoop(6.4, BAM_L, .5, 1, corner=BAM)
            e.hoop(11.9, BAM_L, .5, 1, corner=BAM)
            e.top(1.4, 2.6, BAM).top(1.8, .6, BAM_L, y=18.2)
            e.box(.6, 19, -.5, 3, .8, 1, JADE).box(-3.4, 18.4, -.5, 3, .8, 1, JADE).box(1.2, 18, -.4, 1.6, .7, .8, JADE)
        e.shards = (BAM, BAM_L, BAM_D)
    elif c == 1:    # bamboo leaves
        e.paint(spots(6, 8, 1.4, BAM, i, .5, 2, 30), band(28, 30, BAM_D), band(2, 4, BAM_D) if rich else band(28, 30,
                BAM_D), mottled((STRAW, "ecd88e", "d8be6e"), i))
        e.decal(_bamboo_leaves(19, 17), 0, cy=15)
        if rich:
            for side in (1, 2, 3):
                e.decal(_bamboo_leaves(15, 13, lift=0), side, cy=15)
            e.gem(0, 6.6, JADE, 1.6, 1.6, .9, rim=GOLD)
            # a young shoot on the crown
            e.top(2.6, 2, BAM).top(3, .6, BAM_L, y=18.6).top(2, 2, BAM, y=19.2).top(2.4, .5, BAM_L, y=20.8)
            e.top(1.2, 1.5, BAM_D, y=21.3)
            e.box(1, 19.6, -.4, 2.6, .8, .8, JADE).box(-3.6, 20.4, -.4, 2.6, .8, .8, JADE)
        else:
            e.decal(_bamboo_leaves(15, 13, lift=0), 2, cy=15)
        e.shards = (STRAW, BAM_D, BAM)
    elif c == 2:    # jade coins
        e.paint(wave(6, .6, GOLD, 8, 1.2, 0, True), wave(26, .6, GOLD, 8, 1.2, 0, True),
                mottled((JADE_D, "23855f", "166447"), i))
        e.decal(_coin(13), 0, cy=13)
        if rich:
            for side in (1, 2, 3):
                e.decal(_coin(11, square=True), side, cy=14)
            r = e.face(6)
            e.orn(0, -.5, .5, 5.5, 7.6, r - .2, r + .7, RED)
            e.orn(0, -1, 1, 3, 5.6, r - .6, r + .9, RED)
            e.orn(0, -1, 1, 5.2, 5.8, r - .5, r + 1.1, GOLD)
            gold_hoop(e, 14.2, thick=.5, tall=.8)
            e.top(2, 1, GOLD).top(1.2, 1.2, JADE_L, y=18, glow=True)
        e.shards = (JADE_D, JADE_L, GOLD)
    elif c == 3:    # a woven basket
        weave = lambda th, v: STRAW_D if (int(th / 360 * 16) + int(v // 4)) % 2 == 0 else None  # noqa: E731
        e.paint(band(0, 3, STRAW_D), stripes(16, .08, "9a7c3a"), weave, mottled((STRAW, "ecd88e", "d8be6e"), i))
        for k in range(8):
            e.gem(k * 45, 9.5 if k % 2 == 0 else (6 if rich else 9.5), JADE, 1.5, 1.5, .7, rim=GOLD if rich else None)
        if rich:
            for k in range(4):
                e.gem(k * 90 + 45, 13, JADE, 1.5, 1.5, .7, rim=GOLD)
            e.hoop(3.2, JADE, .6, 1, corner=JADE_D)
            e.hoop(14.6, JADE, .6, 1, corner=JADE_D)
            e.disk(16.6, 3.5, 1, STRAW_D).disk(17.6, 2.5, .8, STRAW).top(1.4, 1.4, JADE_L, y=18.4, glow=True)
        e.shards = (STRAW, STRAW_D, JADE)
    else:           # the pagoda
        e.paint(wave(7, .6, GOLD, 8, 1.2, 0, True), band(24, 25.5, GOLD), band(25.5, 27, RED),
                mottled((JADE, "39bb86", "279a6b"), i))
        e.decal(_coin(11, GOLD_L, GOLD_D, 1, True), 0, cy=17)
        for side in (1, 2, 3):
            e.decal(_coin(9, GOLD_L, GOLD_D, .5, True), side, cy=17)

        def roof(y, r):
            e.disk(y, r, 1, RED).disk(y + 1, r - 1.5, 1, RED_D)
            for sx in (-1, 1):
                for sz in (-1, 1):
                    e.box(sx * (r - .6) - .75, y + .4, sz * (r - .6) - .75, 1.5, 1.4, 1.5, GOLD)
        roof(14.6 if rich else 15.4, 7 if rich else 6.5)
        if rich:
            e.top(5, 1.6, JADE, y=16.6)
            roof(18.2, 4.5)
            e.top(1.4, 1, GOLD, y=20.2).top(.8, 1.6, GOLD_L, y=21.2)
            for sx in (-1, 1):
                for sz in (-1, 1):       # tassels hanging from the corners
                    e.box(sx * 6.4 - .4, 11.6, sz * 6.4 - .4, .8, 3, .8, RED)
                    e.box(sx * 6.4 - .6, 11, sz * 6.4 - .6, 1.2, .8, 1.2, GOLD)
            e.hoop(3.4, JADE_L, .6, 1, corner=GOLD)
        else:
            e.top(1.4, 1, GOLD, y=17.4).top(.8, 1.2, GOLD_L, y=18.4)
        e.shards = (JADE, RED, GOLD)
    return e


# ------------------------------------------------------------------------------------------ 7 Kryształowe Groty

STONE, STONE_D, STONE_L, AME, AME_L, AME_D, FUCHSIA = "5b5069", "3f374d", "786d89", "a46bff", "d6b8ff", "6a3fc2", \
    "ff8fe2"


def _geode(w, h, seed, lift=0):
    a = Art(w, h)
    cx, cy = w / 2, h / 2
    for y in range(h):
        for x in range(w):
            ang = math.atan2(y + .5 - cy, x + .5 - cx)
            wobble = 1 + .16 * math.sin(ang * 3 + seed) + .1 * math.sin(ang * 7 + seed * 2)
            d = math.hypot((x + .5 - cx) / (w / 2), (y + .5 - cy) / (h / 2)) / wobble
            if d <= 1:
                a.dot(x, y, STONE_D if d > .86 else CREAM if d > .74 else AME_D if d > .52 else AME if d > .25
                      else AME_L, lift)
    return a


def caves(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 6.6, .4, 1.7)
    stone = mottled((STONE, STONE_L, STONE_D), i, weights=(5, 2, 2))
    if c == 0:      # amethyst specks
        e.paint(spots(7, 6, 1.3, AME, i, .5 if rich else .35, 2, 30, inner=AME_L), stone)
        marks = ((0, 9), (90, 6), (180, 10), (270, 7)) if not rich else \
            ((0, 9), (45, 5), (90, 7), (135, 11), (180, 9), (225, 5), (270, 7), (315, 11))
        for phi, y in marks:
            e.gem(phi, y, AME, 1.6, 1.6, .7)
        if rich:
            for phi in (45, 225):
                e.crystal(phi, 12, 3, AME, 1.4, tip=AME_L)
        e.shards = (STONE, AME, AME_L)
    elif c == 1:    # a geode
        e.paint(sprinkle(AME, .03, i), stone)
        e.decal(_geode(17 if rich else 13, 21 if rich else 17, i), 0, cy=15)
        for lat, y, h in ((-1, 9, 2), (1, 10.5, 2.5), (0, 7.5, 1.6)) + (((2.5, 8.5, 1.5), (-2.5, 11, 1.5)) if rich
                                                                      else ()):
            r = e.face(y, lat)
            e.orn(0, lat - .6, lat + .6, y - h / 2, y + h / 2, r - .5, r + (1.8 if rich else 1), AME_L, True)
        if rich:
            e.decal(_geode(13, 17, i + 4), 2, cy=15)
            for side in (1, 3):
                e.decal(_geode(9, 11, i + side), side, cy=15)
                e.spike(side * 90, 9.5, 2, AME, 1.5, 1.5, True)
            e.top(1.5, 2, AME, glow=True)
        e.shards = (STONE, AME_D, AME_L)
    elif c == 2:    # crystal clusters
        e.paint(cracks(AME, i, 7, 3, 28, .8, AME_L), stone)
        for k, phi in enumerate(range(45, 360, 90)):
            e.crystal(phi, 9.5 + (k % 2) * 2, 4 + (k % 2), AME, 1.8, tip=AME_L)
            e.crystal(phi + 22.5, 10.5, 2.6, AME_D, 1.2, tip=AME)
        if rich:
            for k, phi in enumerate(range(0, 360, 90)):
                e.spike(phi, 7 - (k % 2) * 2, 2.6, AME, 1.6, 1.6, True)
                e.spike(phi, 12.5, 1.8, FUCHSIA, 1.2, 1.2, True)
            e.top(2, 3, AME, glow=True).top(1, 1.6, AME_L, y=20, glow=True)
            e.top(1.2, 2, AME_D, x=1.6, z=.6, y=16.6, glow=True).top(1.2, 1.6, FUCHSIA, x=-1.5, z=-.8, y=16.6, glow=True)
        e.shards = (STONE, AME, AME_L)
    elif c == 3:    # a cut stone in a golden cage
        e.paint(stripes(4, .035, GOLD, -.0175) if rich else band(40, 41, GOLD),
                facets((AME, AME_L, AME_D, "8e56ea", "bb90ff"), 6, 8, i))
        gold_hoop(e, 7.4, thick=.5, tall=.9)
        if rich:
            gold_hoop(e, 12.6, thick=.5, tall=.9)
            for phi in range(0, 360, 90):
                e.gem(phi, 7.4, FUCHSIA, 1.6, 1.6, 1.1)
                e.stud(phi, 12.6, GOLD_L, 1.2, 1.2, 1.1)
            e.top(3, 1, GOLD).top(1.6, 2.4, AME_L, y=18, glow=True).top(.8, 1, WHITE, y=20.4, glow=True)
        else:
            e.gem(0, 7.4, FUCHSIA, 1.6, 1.6, 1.1)
        e.shards = (AME, AME_L, GOLD)
    else:           # the crystal crown
        e.paint(band(25, 27, GOLD), band(27, 28, GOLD_D), facets((AME_D, "5a34a8", "7b4ad6", STONE_D), 6, 8, i))
        e.gem(0, 9.5, FUCHSIA, 3, 4, .9, rim=GOLD)
        for k, phi in enumerate(range(0, 360, 45)):
            r = e.surf(phi, 13.6) + .6
            e.orn(phi, -.8, .8, 13.4, 17 + (2.6 if k % 2 == 0 else 1), r - 1.4, r, AME if k % 2 == 0 else AME_L, True)
        e.top(1.8, 3.4, AME_L, glow=True).top(.9, 1.2, WHITE, y=20.4, glow=True)
        for k, phi in enumerate(range(22, 360, 90)):
            phi = k * 90 + 22.5
            r = e.surf(phi, 8) + 2
            e.orn(phi, -.6, .6, 7 + k % 2, 9.6 + k % 2, r, r + 1.2, AME, True)
        if rich:
            for s in (-1, 1):
                e.horn(s, 11, AME_D, AME_L, 1.15)
            gold_hoop(e, 4.2, thick=.6, tall=1)
            for k in range(4):
                phi = k * 90 - 22.5
                r = e.surf(phi, 12) + 2.4
                e.orn(phi, -.7, .7, 11 + k % 2, 14.4 + k % 2, r, r + 1.4, FUCHSIA, True)
            for phi in (90, 180, 270):
                e.gem(phi, 9.5, FUCHSIA, 2, 3, .9, rim=GOLD)
        e.shards = (AME_D, AME, FUCHSIA)
    return e


# ------------------------------------------------------------------------------------------ 8 Wyspy Burz

STORM, STORM_D, STORM_L, CLOUD, CLOUD_D, BOLT, BOLT_L, ELEC = "3f5f9c", "27396b", "6189cc", "eef3ff", "b6c3de", \
    "ffe14a", "fff8b8", "7ee9ff"

LIGHTNING = (
    ".....oooo",
    "....oooo.",
    "...oooo..",
    "..oooo...",
    ".oooo....",
    "ooooooooo",
    ".ooooooo.",
    "....oooo.",
    "...oooo..",
    "..oooo...",
    ".oooo....",
    ".ooo.....",
    "ooo......",
    "oo.......",
    "o........",
)
RUNES = (
    ("ooooo", "...o.", "..o..", ".o...", "ooooo", "...o.", "..o.."),
    ("..o..", ".o.o.", "o...o", "o...o", "o...o", ".o.o.", "..o.."),
    ("o....", "oo...", "o.o..", "o..o.", "o.o..", "oo...", "o...."),
    ("o...o", ".o.o.", "..o..", ".o.o.", "o...o", ".o.o.", "..o.."),
)


def _bolt(lift=.5, scale=1):
    legend = {"o": BOLT}
    rows = LIGHTNING if scale == 1 else [r[::1] for r in LIGHTNING[::2]]
    a = Art.of(rows, legend, {"o": lift} if lift else None)
    a.outline("b8860b" if lift else "8a6a10")
    return a


def _rune(k, lift=.5, color=ELEC):
    rows = []
    for row in RUNES[k % 4]:        # every texel doubled: runes two texels thick
        wide = "".join(ch * 2 for ch in row)
        rows += [wide, wide]
    return Art.of(rows, {"o": color}, {"o": lift} if lift else None)


def _eye(size, lift=.5):
    a = Art(size, size)
    c = size / 2
    a.disc(c, c, c, STORM_D, lift)
    for y in range(size):
        for x in range(size):
            dx, dy = x + .5 - c, y + .5 - c
            d = math.hypot(dx, dy)
            if d <= c - 1 and (math.atan2(dy, dx) / (2 * math.pi) * 2 + d / c * 1.3) % 1 < .45:
                a.dot(x, y, CLOUD if d > c * .45 else ELEC, lift)
    a.disc(c, c, 1.6, BOLT_L, lift)
    return a


def storms(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 7.0, .42, 2.1)

    def cloud_ring(y, big=1.0):
        e.hoop(y, CLOUD, 1.2 * big, 1.6, corner=CLOUD_D)
        for k, phi in enumerate(range(0, 360, 45)):
            r = e.surf(phi, y) + .5
            e.orn(phi, -1.2, 1.2, y + .4, y + 1.9 + (k % 2) * .5, r - .8, r + 1.2 * big, CLOUD)

    if c == 0:      # clouds
        e.paint(above(7, CLOUD, 7, 1.6), above(9, CLOUD_D, 7, 1.6, .08), wave(19, 1.6, CLOUD, 5, 1.2, .3),
                wave(21, .8, CLOUD_D, 5, 1.2, .3), fade(STORM_L, STORM_D, i))
        if rich:
            cloud_ring(12.6)
            e.top(4, 1.4, CLOUD).top(2, 1, CLOUD, y=18.4)
            for phi in (0, 135, 247.5):
                r = e.surf(phi, 6.5)
                e.orn(phi, -1.6, 1.6, 6, 7.6, r - .4, r + 1, CLOUD)
                e.orn(phi, -.8, 1.2, 7.4, 8.4, r - .4, r + 1, CLOUD)
        e.shards = (STORM, CLOUD, STORM_L)
    elif c == 1:    # lightning
        e.paint(sprinkle(STORM_L, .05, i), above(5, CLOUD_D, 7, 1.4) if rich else sprinkle(ELEC, .01, i),
                mottled((STORM_D, "22315c", "30467f"), i))
        e.decal(_bolt(.5), 0, cy=16, flat=True)
        if rich:
            for side in (1, 2, 3):
                e.decal(_bolt(.5 if side == 2 else 0), side, cy=16, flat=True)
            for phi in range(45, 360, 90):
                e.stud(phi, 8, BOLT_L, 1.2, 1.2, .8, glow=True)
            e.disk(15.8, 4.5, 1.6, CLOUD).disk(17.2, 3, 1.2, CLOUD).top(2, .8, CLOUD_D, y=18.2)
        else:
            e.decal(_bolt(0), 2, cy=16)
        e.shards = (STORM_D, BOLT, CLOUD)
    elif c == 2:    # the wind
        swirl = lambda th, v: (CLOUD if (th / 360 * 3 + v / 15) % 1 < .16 else  # noqa: E731
                               ELEC if (th / 360 * 3 + v / 15) % 1 < .22 else None)
        e.paint(swirl, fade(STORM_L, STORM, i))
        cloud_ring(3.2, .8)
        if rich:
            gust = Art.of((
                "..oooo....",
                ".o....o...",
                "o..oo..o..",
                "o.o..o.o..",
                "o.o....o..",
                "o..oooo...",
                ".o........",
                "..oooooooo",
                "..........",
                "...ooooooo",), {"o": CLOUD}, {"o": .5})
            e.decal(gust, 0, cy=15, flat=True)
            cloud_ring(14, .7)
            e.top(1, 2.4, GOLD).top(4, .8, GOLD, d=.8, y=19).top(1.4, 1.4, GOLD_L, x=2.2, d=.8, y=18.7)
        e.shards = (STORM_L, CLOUD, ELEC)
    elif c == 3:    # electric runes and rods
        e.paint(band(4, 5, ELEC), band(27, 28, ELEC), sprinkle(STORM_L, .04, i),
                mottled((STORM_D, "22315c", "30467f"), i))
        for side in range(4):
            e.decal(_rune(side, .5 if side == 0 or rich else 0), side, cy=16, flat=True)
        for k, phi in enumerate(range(45, 360, 90 if not rich else 45)):
            if rich and phi % 90 == 0:
                e.spike(phi, 13.4, 1.4, GOLD, 1, 1)
                e.stud(phi, 13.4, ELEC, 1.4, 1.4, 2.6, glow=True, sink=-1.6)
            else:
                e.spike(phi, 11.5, 2, GOLD, 1, 1)
                e.stud(phi, 11.5, ELEC, 1.6, 1.6, 3.4, glow=True, sink=-2)
        if rich:
            e.hoop(3.2, ELEC, .5, .8, glow=True, corner=CLOUD)
            e.top(1, 3, GOLD).top(2, 2, ELEC, y=20, glow=True).top(3, .6, GOLD_D)
        e.shards = (STORM_D, ELEC, GOLD)
    else:           # the eye of the storm
        e.paint(above(8, CLOUD, 7, 1.6), above(10, CLOUD_D, 7, 1.6, .08), band(26, 27.5, GOLD), band(27.5, 28.5, GOLD_D),
                sprinkle(STORM_L, .04, i), mottled((STORM_D, "22315c", "30467f"), i))
        e.decal(_eye(13), 0, cy=17, flat=True)
        e.gem(0, 8.5, BOLT_L, 1.6, 1.6, 1.1)
        for side in (1, 3):
            e.decal(_bolt(.5), side, cy=18, flat=True)
        cloud_ring(13.4)
        e.disk(16.4, 4, 1.6, CLOUD).top(3.4, 1.2, CLOUD, y=18)
        if rich:
            for s in (-1, 1):
                e.horn(s, 9.4, GOLD, BOLT_L, 1.15)
            e.decal(_bolt(0), 2, cy=18)
            gold_hoop(e, 3.6, thick=.6, tall=1)
            for phi in range(45, 360, 90):
                e.stud(phi, 3.6, ELEC, 1.6, 1.4, 1.4, glow=True)
            # a bolt striking out of the cloud
            e.top(1.2, 1.6, BOLT, y=19.2, glow=True).top(1.2, 1.4, BOLT, x=.9, y=20.4, glow=True)
            e.top(1, 1.4, BOLT_L, x=1.6, y=21.6, glow=True)
        e.shards = (STORM_D, CLOUD, BOLT)
    return e


# ------------------------------------------------------------------------------------------ 9 Astralne Ruiny

NIGHT, NIGHT_D, NIGHT_L, VIOLET, STARC, RUIN, RUIN_D = "2b2460", "19143c", "4b40a6", "6a4bd8", "fff2b0", "d2c8b0", \
    "9c917c"


def _star(size, lift=.5, points=4, color=STARC, rim=None):
    """A sparkle: a broad four pointed star with a smaller one turned between its points."""
    a = Art(size, size)
    c = size / 2
    a.star(c, c, c * .62, c * .3, 4, GOLD, lift, -45)
    a.star(c, c, c, c * .36, points, color, lift)
    if rim:
        a.outline(rim)
    return a


def _moon(size, lift=.5):
    a = Art(size, size)
    c = size / 2
    a.disc(c, c, c, STARC, lift)
    a.disc(c + size * .22, c - size * .1, c * .82, None)
    for y in range(size):
        for x in range(size):
            if a.pix[y][x] is None:
                a.lift[y][x] = 0
    a.outline(GOLD_D)
    return a


def _constellation(w, h, seed, n=6):
    """Stars joined by thin lines; returns the picture and the stars' places."""
    a = Art(w, h)
    pts = []
    for k in range(n):
        x = 1.5 + (w - 3) * ((k + noise(k, 1, seed) * .8) / n)
        y = 1.5 + (h - 3) * noise(k, 2, seed)
        pts.append((x, y))
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        a.line(x0, y0, x1, y1, "9d8fe8")
    for x, y in pts:
        a.dot(x, y, STARC).dot(x + 1, y, GOLD).dot(x - 1, y, GOLD).dot(x, y + 1, GOLD).dot(x, y - 1, GOLD)
    return a, pts


def ruins(i):
    c, rich = divmod(i, 2)
    e = Egg(i, 6.6, .4, 1.85)
    sky = fade(NIGHT_L, NIGHT_D, i)
    stars = spots(7, 6, .9, STARC, i, .45, 1, 31)

    def star3d(y, size=1.0, color=STARC):
        """A glowing star stone in a golden claw on the crown."""
        e.top(1.2 * size, .8 * size, GOLD, y=y)
        e.top(2.4 * size, 2.4 * size, color, y=y + .8 * size, glow=True)
        e.top(1.2 * size, 3.6 * size, WHITE, y=y + .2 * size, glow=True, d=1.2 * size)
        e.top(3.6 * size, 1.2 * size, WHITE, y=y + 1.4 * size, glow=True, d=1.2 * size)

    if c == 0:      # a starry sky
        e.paint(sprinkle(STARC, .03, i), stars, sprinkle(VIOLET, .08, i + 1), sky)
        if rich:
            e.decal(_star(11, .5, rim=GOLD_D), 0, cy=15)
            for k, (phi, y) in enumerate(((45, 12), (90, 7), (135, 11), (180, 9), (225, 13), (270, 6), (315, 10))):
                e.stud(phi, y, STARC, 1.2, 1.2, .8, glow=True)
            star3d(17.4, .8)
        e.shards = (NIGHT, VIOLET, STARC)
    elif c == 1:    # the moon
        e.paint(sprinkle(STARC, .025, i), sprinkle(VIOLET, .06, i + 1), sky)
        e.decal(_moon(15 if rich else 13), 0, cy=15)
        if rich:
            e.decal(_star(7, .5), 1, cy=12).decal(_star(7, .5), 3, cy=17).decal(_moon(11, 0), 2, cy=15)
            e.hoop(15.4, GOLD, .4, .6, gap=1.4, corner=GOLD_L)
            # a golden crescent on the crown
            e.top(1, 1, GOLD_D).box(-2, 18, -.5, 4, 1, 1, GOLD).box(-3, 19, -.5, 1.4, 1.6, 1, GOLD)
            e.box(1.6, 19, -.5, 1.4, 1.6, 1, GOLD).box(-3, 20.6, -.5, 1, 1, 1, GOLD_L).box(2, 20.6, -.5, 1, 1, 1, GOLD_L)
        else:
            e.decal(_star(5, 0), 1, cy=13).decal(_star(5, 0), 3, cy=17)
        e.shards = (NIGHT, STARC, GOLD)
    elif c == 2:    # constellations
        e.paint(sprinkle(STARC, .02, i), sprinkle(VIOLET, .06, i + 1), sky)
        for side in range(4 if rich else 1):
            art, pts = _constellation(19, 17, i * 7 + side, 6 if rich else 5)
            e.decal(art, side, cy=15)
            x0, y0 = 16 - art.w // 2, int(round(15 - art.h / 2))
            for x, y in pts[::1 if side == 0 else 2]:
                lat, yy = (x0 + x) / 2 - 8, 17 - (y0 + y) / 2
                r = e.face(yy, lat, side)
                e.orn(side * 90, lat - .5, lat + .5, yy - .5, yy + .5, r - .3, r + .8, STARC, True)
        if rich:
            star3d(17.3, .9)
            gold_hoop(e, 2.8, thick=.5, tall=.8)
        e.shards = (NIGHT, "9d8fe8", STARC)
    elif c == 3:    # golden rings
        e.paint(sprinkle(STARC, .025, i), band(14, 15.5, GOLD), band(15.5, 16.5, GOLD_D), sky)
        e.decal(_star(9, .5, rim=GOLD_D), 0, cy=9)
        e.orbit(8.6, 7.6, GOLD, 1.6, 90, 1.3, 1, corner=GOLD_L)
        if rich:
            e.orbit(11.4, 7.4, GOLD_L, 1.4, 270, 1, .8, corner=GOLD)
            e.orn(90, -.9, .9, 9.4, 11.2, 8.4, 10.2, "ff9fe0", True)
            e.orn(270, -.8, .8, 6.2, 7.8, 8.4, 10, ELEC, True)
            for side in (1, 2, 3):
                e.decal(_star(7, .5), side, cy=9)
            star3d(17.3, .8)
        e.shards = (NIGHT, GOLD, STARC)
    else:           # the ruins among the stars
        bricks = lambda th, v: RUIN_D if v >= 21 and (int(v) % 4 == 0 or  # noqa: E731
                                                      int(th / 360 * 20 + (int(v) // 4 % 2) * .5) !=
                                                      int((th + 3.2) / 360 * 20 + (int(v) // 4 % 2) * .5)) else None
        e.paint(bricks, below(21, RUIN, seed=i, drip=-3), sprinkle(STARC, .03, i), stars, sky)
        arch = Art(11, 13)
        arch.disc(5.5, 5.5, 5.5, RUIN, .5).rect(0, 5, 11, 13, RUIN, .5)
        arch.disc(5.5, 6, 3.4, NIGHT_D, .5).rect(2, 6, 9, 13, NIGHT_D, .5)
        arch.outline(RUIN_D)
        arch.paste(_star(7, 1), 2, 4)
        e.decal(arch, 0, cy=17, flat=True)
        for k, phi in enumerate(range(45, 360, 90)):
            tall = (9, 6.5, 8, 5)[k] + (2 if rich else 0)
            r = e.surf(phi, 3.5) + .9
            e.orn(phi, -1, 1, 2.4, 2.4 + tall, r - 1.6, r + .4, RUIN)
            e.orn(phi, -1.4, 1.4, 2.4 + tall, 3.4 + tall, r - 2, r + .8, RUIN_D if k % 2 else CREAM)
            e.orn(phi, -1.4, 1.4, 1.6, 2.6, r - 2, r + .8, RUIN_D)
        e.orbit(12, 6.9, GOLD, 1.4, 90, 1.2, 1, corner=GOLD_L)
        star3d(17.3, .9)
        if rich:
            e.orbit(14.4, 5.4, GOLD_L, 1, 270, .9, .8, corner=GOLD)
            plain_arch = Art(arch.w, arch.h).paste(arch, 0, 0)
            plain_arch.lift = [[0.0] * arch.w for _ in range(arch.h)]
            for side in (1, 2, 3):
                e.decal(plain_arch, side, cy=17)
            for k, phi in enumerate((22.5, 112.5, 202.5, 292.5)):
                r = e.surf(phi, 14) + 2.6
                e.orn(phi, -.6, .6, 14 + k % 2, 15.2 + k % 2, r, r + 1.2, STARC, True)
            e.gem(0, 13.6, VIOLET, 1.8, 1.8, 1, rim=GOLD)
        e.shards = (NIGHT, RUIN, GOLD)
    return e


RECIPES = (valley, dunes, frost, reef, mushrooms, forge, bamboo, caves, storms, ruins)


def make(number):
    region, i = divmod(number, 10)
    e = RECIPES[region](i)
    e.number, e.seed = number, number * 17 + 3
    assert e.shards, number
    return e
