"""Jak złowić Lewiatana: the twelve guests, fish that only bite during an event (Occasion.java).

Four of them have no tail that wags: what is around the middle of the top, the saucer, the whirlwind and Charybdis turns
round and round (Species.spins), so it has to look right from every side.
"""
import math

import lowisko_smooth as smooth
from lowisko import EYE, SIDES, Fish

GOLD, GOLD2, GOLD3, PALE = "#ffc93c", "#e09a24", "#8a5210", "#fff2a8"
WOOD, WOOD2 = "#b87a45", "#7a4e2c"
IRON, IRON2, STEEL = "#3a4152", "#5a647a", "#d4e0f0"
FOAM, SEA, SEA2, SEA3 = "#eafcff", "#6fdcf0", "#3aa8e0", "#1c5fa0"

NINE = ((2, 0, 3, 5), (0, 2, 1, 5), (1, 4, 2, 5), (1, 2, 2, 3), (0, 0, 2, 1))  # its strokes: from (u, v) to (u, v)


def star(f, x, y, z, size=1.5, colour="#ffffff*15", tail=False, mirror=False):
    """It glitters: a small cross that shines."""
    s, t = size, size / 3
    f.card((x - t, y - s, z - t), (x + t, y + s, z + t), colour, SIDES, tail, mirror)
    f.card((x - t * .9, y - t, z - s), (x + t * .9, y + t, z + s), colour, SIDES, tail, mirror)


def wind(f, y, radius, high, colour, gaps=(), x=0., z=0., wide=1.6, spin=0.):
    """A flat ring of eight strips around the middle; gaps leave some of them out. It has no ends, one can look through it."""
    k = (radius - wide * .4) * math.tan(math.pi / 8)
    for i in range(8):
        if i not in gaps:
            f.slats["ogon"].append(smooth.Slat((x + radius - wide, y, z - k), (x + radius, y + high, z + k), colour, (0, i * 45 + spin, 0),
                                               ("east", "west", "up"), (x, y, z)))


def sztabka():
    f = Fish(8)
    f.put(-6, -6, -13, 5, -5, 8, GOLD2)  # a bar as it comes out of the mould
    f.put(-5, -4, -12, 4, 2, 7, GOLD)
    f.put(-4, 3, -11, 3, 4, 6, PALE)
    for side in (-1, 1):  # "999" is stamped into it, to be read from both sides
        for digit in range(3):
            for u1, v1, u2, v2 in NINE:
                a, b = -4 + digit * 4 + u1, -4 + digit * 4 + u2
                z1, z2 = (a, b) if side < 0 else (3 - b, 3 - a)
                f.card((5 * side, v1 - 3, z1), (5.1 * side, v2 - 3, z2), GOLD3, ("east" if side > 0 else "west",), mirror=False)
    f.web([(-6, 4.6), (-3, 4.6), (0, 4.6), (3, 4.6)], [(-5.6, 7.4), (-2.4, 8.4), (.8, 8.4), (4, 7.4)], 1.8, GOLD2, PALE, thick=1.4)  # a crown on its back
    f.put(-3, -3, -14, 2, -1, -13, GOLD2)  # thick golden lips
    f.card((-2, -2.2, -14.6), (2, -1.6, -14), GOLD3, SIDES, mirror=False)
    f.eye(-1, -11, 4, "#ffffff")
    f.card((4.8, 3, -11.6), (6, 3.9, -6.6), GOLD3, SIDES, turn=-12)  # very proud of itself
    f.mark(-3, -9, -1.6, -7, "#ff9a5c")
    star(f, 6.4, 5.6, 4, 1.6, mirror=True)
    star(f, 6.4, -4, -4, 1.3, mirror=True)
    f.card((-2, -3, 7.6), (2, 1.6, 10), GOLD2, SIDES, True, False)
    f.web([(9, .4), (9, -.4), (9, -1), (9, -1.6)], [(17.6, 9.6), (17, 4), (17, -5.4), (17.6, -11)], 4.2, (GOLD, "#ffd65e"), PALE, True, thick=1.4)
    f.paddles(-3.6, -1, 6.4, 2.4, (GOLD, "#ffd65e"), PALE, out=.8)
    return f


def skarbonka():
    f = Fish(7)
    pink, light, dark = "#ff9ec8", "#ffd4e6", "#e86fa4"
    f.hull([(-11, -5, 5, 5), (-9, -7, 7, 7), (-6, -8, 8, 8), (2, -7, 7, 7), (5, -5, 5, 5)], 8, [(-5, pink), (-9, light)], "#ffb4d6", light, soft=2)
    f.disc(0, -1, -12, 4, 1.8, light, "z", 1)  # a snout
    f.card((.7, -2.4, -14.05), (2.1, .6, -13.8), "#b8427c", ("north",))
    f.card((-2, -5.8, -11.2), (2, -5.1, -11), "#b8427c", ("north",), mirror=False)
    f.card((-2, 7.6, -7.4), (2, 8.3, 3.4), dark, SIDES, mirror=False)  # the slot
    f.disc(0, 11.6, -2, 5, .9, GOLD, "x")  # one more coin, and it is full
    f.disc(1.02, 11.6, -2, 3.6, .1, PALE, "x", 1, mirror=True, rims=False)
    f.card((1.1, 9.4, -2.5), (1.32, 13.8, -1.5), GOLD3, ("east",))
    star(f, 0, 15.8, -5, 1.3)
    f.ray((5, 6, -9), (7.4, 11, -10.4), 2, dark, 4.4, mirror=True)  # ears
    f.ray((5, 5.6, -10.1), (6.8, 9.4, -11.1), .6, light, 2.8, mirror=True)
    for y, z in ((1.6, -.6), (-2.4, 3.2), (3.4, 4)):  # flowers, as on clay from the fair
        x = f.side(y - .5, z - .5, y + .5, z + .5) + .05
        f.disc(x, y, z, 1.7, .08, "#ffffff", "x", 1, mirror=True, rims=False)
        f.card((x, y - .6, z - .6), (x + .2, y + .6, z + .6), "#5fb8ff", ("east",))
    for z in (-5.6, 4):  # trotters
        f.card((2.6, -9.6, z - 1.4), (5.8, -6, z + 1.6), pink, SIDES)
        f.card((2.5, -10.6, z - 1.5), (5.9, -9.4, z + 1.7), "#b8427c", SIDES)
    f.eye(-.2, -10, 4, "#ffffff")
    f.mark(-2.6, -7.4, -1, -5, "#ff6aa0")
    f.paddles(-1.6, -3, 5.4, 2.2, light, dark, out=.9)
    f.snake([(7.4, 0, 1.6, 1.6), (10, 1.4, 1.5, 1.5), (10.6, 4, 1.4, 1.4), (8.6, 5, 1.3, 1.3), (7.8, 3.4, 1.2, 1.2)], dark, tail=True)  # a curl, and only then the fin
    f.ray((8, 0), (12, .4), 1.8, dark, 1.6, True)
    f.web([(11, 1.4), (11, .4), (11, -.6)], [(18, 7), (17, .4), (18, -6.4)], 4.4, (pink, "#ffb4d6"), light, True, thick=1.2)
    return f


def midas():
    f = Fish(8)
    f.hull([(-14, -5, 4, 4), (-12, -7, 7, 6), (-8, -8, 8, 7), (0, -7, 7, 6), (5, -5, 5, 4)], 9, bands_midas, "#ffdc6a", PALE, soft=1)
    red, fur, spotted = "#e0354a", "#fff8ec", "#3a3145"
    f.card((-8, -5, -3), (8, 9.4, 5.1), red, SIDES, mirror=False)  # a mantle with ermine around it
    f.card((-7, -3.6, 4.8), (7, 8, 9.6), "#c42a40", SIDES, mirror=False)
    f.card((-8.8, -6, -4.6), (8.8, 10.2, -2.6), fur, SIDES, mirror=False)
    f.card((-8.6, -6.4, -3), (8.6, -4.4, 5.6), fur, SIDES, mirror=False)
    f.card((-7.6, -4.6, 5.4), (7.6, -2.8, 10.2), fur, SIDES, mirror=False)
    for y, z, x in ((6.6, -4.2, 8.8), (2.4, -4.2, 8.8), (-1.8, -4.2, 8.8), (-5.9, 0, 8.6), (-5.9, 3.4, 8.6), (-4.2, 7.6, 7.6)):
        f.card((x - .1, y, z), (x + .1, y + 1.1, z + 1.3), spotted, ("east",))
    f.card((-5, 7.4, -12.6), (5, 10.6, -5), GOLD2, SIDES, mirror=False)  # his crown
    f.card((-4, 10, -11.6), (4, 12.4, -6), red, SIDES, mirror=False)
    for z in (-11.7, -8.8, -5.9):
        f.ray((4.4, 10, z), (5.4, 14.6, z), 2, GOLD, 1, mirror=True)
        f.card((4.8, 14.4, z - .8), (6.2, 16, z + .8), "#ff4f7a*14", SIDES)
    f.ray((0, 10, -12.2), (0, 15, -13), 1, GOLD, 2.2)
    for z, tone in ((-10.6, "#4fe0b8*12"), (-7.8, "#ff4f7a*12")):
        f.card((4.8, 8.2, z), (5.3, 9.8, z + 1.7), tone, ("east", "north", "south", "up", "down"))
    f.card((-1, 8.2, -13.1), (1, 9.8, -12.4), "#5fb8ff*13", SIDES, mirror=False)
    f.eye(-.2, -11.6, 4, "#ffffff")
    f.card((-2.2, -3, -15.4), (2.2, -.8, -13.6), "#ff9a5c", SIDES, mirror=False)  # lips of a carp
    f.ray((3, -3, -13.4), (4.6, -6.4, -15), 1, GOLD2, 1, mirror=True)  # and its long whiskers
    f.ray((4.6, -6.2, -15), (4.8, -9.8, -13.6), .8, GOLD2, .8, mirror=True)
    f.disc(0, -10.4, -6, 3, 1.2, GOLD2, "z")  # a ruby as big as an egg
    f.disc(0, -10.4, -6.6, 1.9, 1, "#ff4f7a*14", "z", 1)
    f.card((-2, -2, 8.4), (2, 2, 11.4), GOLD2, SIDES, True, False)
    f.web([(10, 1.4), (10, .4), (10, -.4), (10, -1.4)], [(20, 14), (18, 5), (18, -5), (20, -14)], [5, 4.4, 4.4, 5], (GOLD, "#ffd65e"), PALE, True, thick=1.3)
    for s in (1, -1):
        f.card((-1.4, s * 8 - 1.1, 15), (1.4, s * 8 + 1.1, 17.2), "#ff4f7a*12", SIDES, True, False)
    return f


def bands_midas(x, y, z):
    if z < -9 and y < 2 or y < -5:
        return PALE
    return "#ffd65e" if y > 3 else GOLD


def pirat():
    f = Fish(9)
    skin, dark, belly, red = "#4fd0b4", "#2c9a88", "#fff4d6", "#f0404a"
    def c(x, y, z):
        if -3 <= z < 7: return "#ffffff" if (z + 3) % 4 < 2 else "#3a70dc"  # the shirt of a sailor
        return belly if y < -2 else skin
    f.hull([(-12, -3, 3, 3), (-11, -5, 4, 5), (-7, -6, 5, 6), (-3, -6, 6, 6), (3, -5, 5, 5), (7, -3, 3, 3)], 10, c, soft=1)
    f.card((-6.4, 2.8, -11.6), (6.4, 4.6, -3), red, SIDES, mirror=False)  # a bandana with dots
    f.card((-5.4, 4.4, -11), (5.4, 7.4, -3.2), red, SIDES, mirror=False)
    f.card((-4, 7.2, -10), (4, 8.4, -4.4), "#ff5f62", SIDES, mirror=False)
    for y, z in ((5.2, -9.6), (5.8, -7), (4.8, -5)):
        f.card((5.3, y, z), (5.5, y + 1.1, z + 1.1), "#ffffff", ("east",))
    for x in (-3.6, -.6, 2.4):
        f.card((x, 5.2, -11.1), (x + 1.1, 6.3, -11), "#ffffff", ("north",), mirror=False)
    f.ray((3, 5.6, -3.4), (4.4, 6.8, 3), 2.4, red, 1)
    f.ray((3, 5, -3.4), (5.6, 3, 2), 2.2, "#c42a3a", 1)
    f.eye(-1.4, -10.4, 4, "#ffe07a")
    f.card((-7, -1.6, -10.8), (-5, 2.9, -6), "#2a2433", SIDES, mirror=False)  # a patch on one eye
    f.card((-4, -3, -12.8), (4, -1.8, -11.6), "#a84a5a", SIDES, mirror=False)  # one golden tooth
    f.card((1, -2.6, -13), (2.2, -1.6, -12.6), "#ffc93c*9", SIDES, mirror=False)
    f.card((-2.4, -2.6, -13), (-1.2, -1.6, -12.6), "#ffffff", SIDES, mirror=False)
    f.disc(6.3, -4.4, -6, 1.6, .3, GOLD, "x", 2, mirror=True)  # an earring
    f.card((5, -2.4, -.4), (8.6, .4, 2.6), "#ffffff", SIDES, mirror=False)  # one fin is a hook
    f.disc(9.2, -1, 1.1, 2, .8, GOLD2, "x")
    f.ray((9.6, -1, 1.1), (13, -1.4, 1.1), 1.1, STEEL, 1.1)
    f.ray((12.8, -1, 1.1), (13.4, -5.4, 1.1), 1.1, STEEL, 1.1)
    f.ray((13.6, -5.2, 1.1), (10, -7, 1.1), 1.1, STEEL, 1.1)
    f.ray((10.2, -7.2, 1.1), (9.2, -4.8, 1.1), .9, STEEL, .9)
    f.web([(-5.4, -1, 1), (-5.4, -2.4, 1)], [(-9.4, -2.6, 7), (-9.2, -5, 6)], 2.4, (skin, "#66dcc4"), dark, thick=.7)
    f.disc(0, -6.2, 1.6, 2.2, .8, WOOD2)  # and it swims with a wooden leg
    f.disc(0, -9.6, 1.6, 1.3, 3, WOOD, ends=0)
    f.disc(0, -12.8, 1.6, 2, .6, WOOD2)
    f.card((-2, -2, 9.4), (2, 2, 11), "#3a70dc", SIDES, True, False)
    f.web([(10, 1.2), (10, .4), (10, -.4), (10, -1.2)], [(19, 10), (17, 4), (17, -4), (19, -10)], 4, (skin, "#66dcc4"), dark, True)
    f.card((-.9, 5.4, 14), (.9, 7.2, 15.8), belly, SIDES, True, False, 40)  # its tail was mended once
    f.web([(2, 4.6), (6, 4)], [(4.4, 9), (7.4, 8), (9.4, 6)], 2.6, (dark, "#3ab09c"), skin)
    return f


def armata():
    f = Fish(-6)
    skin, dark, light = "#ff7a4a", "#d9502f", "#ffe0b4"
    for y, wide, z1, z2, tone in ((-9, 7, -4, 7, light), (-8, 9, -6, 8, light), (-7, 10, -7, 9, skin), (-4, 9, -6, 8, "#ff9264")):
        f.put(-wide, y, z1, wide - 1, {-7: -5}.get(y, y), z2 - 1, tone)
    for z, back in ((-1, -1), (3, .6), (7, 2.4)):  # legs
        f.ray((8, -5, z), (12, -3.6, z + back * .5), 1.5, skin, 1.5, mirror=True)
        f.ray((11.8, -3.4, z + back * .5), (13.6, -9.4, z + back), 1.2, dark, 1.2, mirror=True)
    f.card((-5, -3, -4), (5, -1, 10), WOOD, SIDES, mirror=False)  # the carriage of the gun
    f.card((3.2, -1.2, 0), (5.2, 4.6, 9), WOOD2, SIDES)
    f.disc(5.2, 1.6, 4.4, 1.5, .4, GOLD, "x", 1, mirror=True)
    for z1, z2, r, tone in ((-13, -10.6, 4.3, GOLD2), (-10.6, -2, 3.3, IRON), (-2, 0, 4.2, GOLD2), (0, 7, 3.9, IRON), (7, 9, 4.4, GOLD2)):
        f.disc(0, 5, (z1 + z2) / 2, r, (z2 - z1) / 2, tone, "z", 2 if tone == GOLD2 else 0)
    f.disc(0, 5, 9.6, 2, 1.2, IRON2, "z", -1)
    f.disc(0, 5, -13.1, 3, .06, "#1c1826", "z", 1, rims=False)
    f.disc(0, 5, -13.3, 1.8, .06, "#ff8a2a*14", "z", 1, rims=False)  # it is loaded
    f.card((3.7, 5, 1.4), (4.3, 8, 5.4), "#ffffff", ("east", "up", "down", "north", "south"))  # a skull on both sides
    f.card((3.7, 3.8, 2.2), (4.25, 5.2, 4.6), "#ffffff", ("east", "down", "north", "south"))
    for z in (2, 3.8):
        f.card((4.2, 5.8, z), (4.4, 7, z + 1), EYE, ("east",))
    f.ray((0, 8.4, 6), (0, 13, 7.6), 1, "#e8cf9a", 1)  # the fuse burns
    f.card((-1.6, 12.6, 6), (1.6, 15.8, 9.2), "#ff8a2a*15", SIDES, mirror=False, turn=45)
    f.card((-1, 13.4, 5.6), (1, 15, 9.6), "#ffe25a*15", SIDES, mirror=False)
    for x, y, z in ((2.4, 17.6, 9), (-2.4, 17, 10.6), (.8, 18.8, 5.4)):
        f.card((x, y, z), (x + .8, y + .8, z + .8), "#ffd23c*15", SIDES, mirror=False)
    f.ray((7, -4, -4), (7.4, 1, -6), 1.4, skin, 1.4, mirror=True)  # its eyes stand on stalks, left and right of the gun
    f.bulb(5.6, .6, -8.4, 3.6)
    f.card((5.2, 4, -8.8), (9.6, 5, -4.6), dark, SIDES, turn=14)  # it means business
    f.card((-4, -5.4, -7.2), (4, -3.8, -6.6), "#7a1f2a", ("north",), mirror=False)
    for x in (-3.4, -.7, 2):
        f.card((x, -4.8, -7.4), (x + 1.4, -3.8, -7.1), "#ffffff", ("north",), mirror=False)
    f.ray((7.4, -5, -5), (7.6, -5, -11), 2.4, dark, 2.4, True, True)  # one claw holds a ball, the other the match
    f.card((5.6, -7.4, -14.6), (10, -2.6, -10), skin, SIDES, True)
    f.card((5.8, -7.8, -18), (9.8, -6.2, -13), light, SIDES, True, turn=-6)
    f.card((5.8, -3.8, -18), (9.8, -2.2, -13), light, SIDES, True, turn=6)
    f.disc(7.8, -5, -17.6, 2.7, 2.6, IRON, "z", 2, True)
    f.ray((-7.8, -8, -16), (-7.8, 6, -16), 1.6, WOOD, 1.6, True)
    f.card((-9, 5.6, -17.2), (-6.6, 8.4, -14.8), "#ffb52e*15", SIDES, True, False, 45)
    f.card((-8.4, 7, -16.6), (-7.2, 10, -15.4), "#fff0a0*15", SIDES, True, False)
    return f


def korsarz():
    f = Fish(11)
    skin, belly, coat = "#6fa0d4", "#ffffff", "#d93a50"
    def c(x, y, z):
        if -5 <= z < 7: return GOLD if z in (-5, 6) else "#ffffff" if y < -5 else coat
        return belly if y < -1 else skin
    f.hull([(-20, -4, 1, 3), (-18, -6, 3, 5), (-14, -7, 5, 6), (-7, -8, 7, 7), (0, -7, 7, 6), (5, -5, 5, 5), (8, -3, 3, 3)], 12, c, soft=1)
    f.card((-5.2, -4.4, -18.4), (5.2, -2, -14), "#7a2438", ("north", "east", "west"), mirror=False)  # a wide grin
    f.card((-3.2, -4, -20.2), (3.2, -2, -20), "#7a2438", ("north",), mirror=False)
    for i, z in enumerate((-17.6, -16)):
        f.card((5, -3.2, z), (5.5, -2, z + 1), "#ffc93c*10" if i else "#ffffff", ("east", "north", "down"))
    for x in (-2.6, -.6, 1.4):
        f.card((x, -3.2, -20.5), (x + 1.2, -2, -20.1), "#ffffff", ("north", "east", "west", "down"), mirror=False)
    f.eye(-.4, -14.4, 4, "#ffe07a")
    f.ray((6.7, 4.6, -14.6), (6.7, -1.8, -10.6), .8, "#ff9aa8", .3, mirror=True)  # a scar goes right through its eye
    hat = "#43335a"
    f.card((-8, 5, -17), (8, 6.4, -2), hat, SIDES, mirror=False)  # a hat with three corners
    f.card((-5, 6.2, -14), (5, 11, -5), hat, SIDES, mirror=False)
    f.card((-5.2, 6.4, -14.2), (5.2, 7.6, -4.8), GOLD, SIDES, mirror=False)
    f.ray((0, 8, -17.4), (0, 8, -15.4), 4.4, hat, 9)
    f.card((-4.6, 10, -17.6), (4.6, 11, -15.2), GOLD, SIDES, mirror=False)
    f.card((7, 6, -12), (8.8, 9.4, -2.4), hat, SIDES)
    f.card((6.9, 9.2, -12.2), (8.9, 10.2, -2.2), GOLD, SIDES)
    f.card((-1.7, 7.4, -17.8), (1.7, 9.8, -17.4), "#ffffff", ("north",), mirror=False)
    f.card((-.9, 6.6, -17.8), (.9, 7.5, -17.4), "#ffffff", ("north",), mirror=False)
    f.card((.4, 8, -17.9), (1.3, 9, -17.6), EYE, ("north",))
    f.web([(-7, 10.6), (-6, 10.6), (-5, 10.4)], [(-4.4, 18.6), (-1, 18.6), (1.6, 15.6)], 2.8, ("#fff6df", "#ffe8d0"), "#ffc9b0")  # a white feather
    f.card((-3, -9.8, -6.4), (3, -7, -4.6), "#ffffff", SIDES, mirror=False)  # lace under its chin
    f.card((-2, -11.8, -6), (2, -9.4, -5), "#dfe8f4", SIDES, mirror=False)
    for y in (3, 0, -3):
        f.disc(6.1, y, 3.4, .8, .2, GOLD, "x", 1, mirror=True)  # buttons
    f.card((5.4, 5.4, -4.6), (8.15, 6.6, .4), GOLD, SIDES)
    f.web([(7, 4.4), (9, 3)], [(9.4, 8), (11.4, 6)], 2.4, "#4f7cb0", skin)
    f.ray((5.6, -3.6, .6), (10, -4.4, 1.4), 2.6, coat, 2.8, mirror=True)
    f.ray((9.4, -4.4, 1.4), (11.6, -4.6, 1.4), 2.4, skin, 2.4, mirror=True)
    f.ray((11, -8.4, .8), (11, -3, 1.2), 1.4, WOOD2, 1.4, mirror=True)  # a sabre on each side, so that everybody sees one
    f.card((10, -3, -1.6), (12, -2, 4.4), GOLD, SIDES)
    f.ray((11, -7.4, -1), (11, -2.4, -1.4), 1, GOLD, 1, mirror=True)
    f.ray((11, -2, 1.2), (11, 5, 2), 2.2, STEEL, .8, mirror=True)
    f.ray((11, 4.6, 2), (11, 12, 4.8), 1.9, "#ffffff", .7, mirror=True)
    f.card((-2, -2, 11.4), (2, 2, 13), skin, SIDES, True, False)
    f.disc(0, 0, 14, 3, .9, GOLD, "z", 2, True)
    f.web([(14, 1), (14, .2), (14, -1)], [(22, 14.4), (20, 5), (20, -8.6)], [4.4, 4.4, 4], (skin, "#84b2e0"), belly, True, thick=1.2)
    return f


def kosmonauta():
    f = Fish(9)
    suit, grey, blue = "#ffffff", "#c4d0de", "#3a80e8"
    f.hull([(-3, -6, 6, 6), (4, -5, 5, 5), (7, -4, 4, 4)], 10, lambda x, y, z: blue if z in (2, 6) else suit, soft=2)
    f.hull([(-13, -2, 3, 2), (-12, -4, 4, 4), (-8, -4, 4, 4)], -4, lambda x, y, z: "#fff0d0" if y < -1 else "#ffffff" if z in (-7, -6) else "#ff8a3c", "#ff7430", soft=1)
    f.eye(-1, -12, 3.6, "#ffe07a")
    f.card((-1, -1.6, -14), (1, -.6, -12.8), "#d95a2f", SIDES, mirror=False)
    f.web([(-10, 3.6), (-7, 3.6)], [(-8.6, 6.4), (-5.8, 6.4)], 2, "#ff7430", "#ffe07a")
    f.disc(0, 0, -3.4, 7.2, 1, GOLD, "z")  # the ring of its helmet
    glass = "#c4ecff~64"
    f.cone((0, 0, 0), [(-4.4, 6.7), (-12, 6.9), (-15.4, 5), (-16.8, 2)], glass, "z")
    f.card((-2, -2, -16.8), (2, 2, -16.7), glass, ("north",), mirror=False)
    f.ray((3.4, 5.4, -13), (3.4, 5.4, -8.4), .8, "#ffffff~210*10", 1.4, mirror=True)
    for x, tone in ((-3, "#f04a55"), (3, "#ffc93c")):  # two bottles with fire under them
        f.disc(x, 7.4, 2, 2.5, 5, tone, "z")
        f.disc(x, 7.4, -3.4, 1.3, .8, grey, "z", 1)
        f.disc(x, 7.4, 7.6, 1.5, 1, IRON2, "z", -1)
        f.ray((x, 7.4, 8), (x, 7, 12.4), 1.8, "#ffd23c*15", 1.8)
        f.ray((x, 7, 12), (x, 6.4, 15), 1, "#ff7a2a*15", 1)
    f.card((-5.6, 5.4, -.6), (5.6, 7.6, 1.2), grey, SIDES, mirror=False)
    f.card((5.4, -2.4, -2), (6.5, 2.4, 1.6), grey, ("east", "up", "down", "north", "south"))  # lamps on its chest
    for y, z, w, tone in ((.4, -1.4, 1.1, "#ff4f5a*14"), (.4, .2, 1.1, "#6beb6b*14"), (-1.6, -1.4, 2.7, "#5fd0ff*13")):
        f.card((6.4, y, z), (6.65, y + 1.1, z + w), tone, ("east",))
    f.ray((4.4, 6, -3.4), (4.8, 12, -4.2), .8, IRON2, .8)  # an antenna
    f.card((3.8, 11.6, -5.2), (5.8, 13.6, -3.2), "#ff4f5a*15", SIDES, mirror=False)
    f.paddles(-3, 1, 6, 2.6, suit, blue, out=.8, x=5.6)
    f.card((-2, -2, 9.4), (2, 2, 11), grey, SIDES, True, False)
    f.web([(10, 1.4), (10, .4), (10, -.4), (10, -1.4)], [(19, 9.6), (17.4, 4), (17.4, -4), (19, -9.6)], 4, (suit, "#e4ecf6"), blue, True, thick=1.2)
    return f


def ufo():
    f = Fish(0)
    # The saucer stands still, everything under it turns.
    for y, r, half, tone, ends in ((-1, 9.6, 1, "#8fa0b8", -1), (1, 13.6, .9, "#d0dce8", 2), (2.3, 11.6, .5, "#9a6ae8", 1), (3.2, 8.4, .6, "#f0f6fc", 1)):
        f.disc(0, y, 0, r, half, tone, ends=ends)
    for i in range(8):  # lamps all around
        a = (i + .5) * math.tau / 8
        x, z = 13.4 * math.cos(a), 13.4 * math.sin(a)
        f.card((x - 1.1, 0, z - 1.1), (x + 1.1, 2.4, z + 1.1), ("#ff5a8a*15", "#ffe36e*15", "#6bff9a*15", "#5fd0ff*15")[i % 4], SIDES, mirror=False)
    f.hull([(-4, 3, 9, 3), (-3, 3, 10, 4), (3, 3, 9, 3)], 4, [(-9, "#8ff05a")], "#b4ff7a", soft=1)  # the pilot
    f.bulb(.5, 5, -4.7, 3.2, "#ffffff")
    f.card((-1.2, 3.9, -4.1), (1.2, 4.6, -4), "#2f6a2a", ("north",), mirror=False)
    f.ray((1.6, 9.6, 0), (2.8, 13, 0), .8, "#5fc442", .8, mirror=True)
    f.card((2, 12.6, -1), (4, 14.6, 1), "#ff8adc*15", SIDES)
    f.cone((0, 0, 0), [(3.8, 7.4), (7.6, 7.2), (10.6, 5), (11.6, 2)], "#a9ffe0~66")  # its dome
    f.card((-2.4, -11.6, -3), (2.4, -8, 3), "#ffffff", SIDES, True, False)  # somebody will miss this cow
    f.card((-2.6, -10.6, -1), (2.6, -7.9, 1.4), "#4a4252", SIDES, True, False)
    f.card((-1.8, -10, -5.6), (1.8, -7, -2.8), "#ffffff", SIDES, True, False)
    f.card((-1.4, -9.9, -6.4), (1.4, -8.4, -5.4), "#ffb0b8", SIDES, True, False)
    f.card((1.7, -8, -4.6), (1.95, -7.1, -3.7), EYE, ("east",), True)
    f.ray((1.6, -7.6, -3.8), (3.2, -6.8, -3.6), .9, "#4a4252", 1.2, True, True)
    for z in (-2.2, 2.2):
        f.ray((1.6, -11, z), (2, -14, z * 1.3), 1.2, "#4a4252", 1.2, True, True)
    f.cone((0, 0, 0), [(-2, 4), (-16, 7)], "#c9ffb0~42*13", tail=True)
    for i in range(6):  # and it is a jellyfish after all
        a = i * math.tau / 6 + .3
        at = lambda r, y: (r * math.cos(a), y, r * math.sin(a))
        f.ray(at(8, -1.6), at(10.4, -8), 2, "#9a6ae8", 2, True)
        f.ray(at(10.4, -7.8), at(9.8, -13), 1.8, "#bc98ff", 1.8, True)
        f.ray(at(9.8, -12.8), at(8.4, -16.6), 1.6, "#e3c2ff*12", 1.6, True)
    return f


def ksiezyc():
    f = Fish(9)
    moon, shade, night = "#fff4d4", "#dcc894", "#3a429a"
    f.hull([(-16, -5, 5, 5), (-14, -8, 8, 8), (-10, -9, 9, 9), (0, -8, 8, 8), (4, -6, 6, 6), (7, -4, 4, 4)], 10,
           [(-3, moon), (-9, night)], None, "#2f3580", soft=2)
    for y, z, r in ((3.4, -2.4, 2.4), (.2, 2, 1.3), (5, 2, 1.1), (-.8, -5.4, 1.1)):  # craters
        x = f.side(y - .5, z - .5, y + .5, z + .5) + .05
        f.disc(x, y, z, r, .08, shade, "x", 1, mirror=True, rims=False)
        f.disc(x + .1, y - r * .1, z + r * .1, r * .66, .08, "#c4ad78", "x", 1, mirror=True, rims=False)
    f.disc(4, 9, -4, 1.7, .08, shade, ends=1, rims=False)
    f.disc(-4, 9, 0 - 7, 1.3, .08, shade, ends=1, rims=False)
    f.mark(-3, -14.6, -2.3, -10, "#8a5a7a", 10)  # it smiles in its sleep
    f.mark(-1.6, -8.8, -.2, -6.8, "#ffb0c4")
    for i, (y, z) in enumerate(((-5, -10), (-6.4, -5), (-4.4, -7), (-5, 0), (-6.6, -2), (-4.4, 4), (-5, -3))):  # its belly is the night
        f.mark(y, z, y + .9, z + .9, "#ffffff*15" if i > 4 else "#ffe36e*15", 45)
    f.eye(-1.4, -13.6, 4.4, "#a89cc8")
    x = f.side(-1.4, -13.6, 3, -9.2)
    f.card((x - .4, .8, -14), (x + 1.1, 3.4, -8.8), "#c9bce4", ("east", "north", "south", "down", "up"))  # half asleep
    f.disc(0, 9.2, -5, 1.6, .4, shade, ends=1)  # it blows stars, and the moon rides on them
    f.ray((-5, 9), (-5, 12.6), 1.4, "#8fb8ff~150*13", 1.4)
    arc = [(-1.6 + 5.4 * math.cos(math.radians(a)), 17 + 5.4 * math.sin(math.radians(a))) for a in (64, 108, 152, 196, 240, 284, 328)]
    for (a, b), wide in zip(zip(arc, arc[1:]), (1.6, 2.6, 3.2, 3.4, 2.8, 1.8)):
        f.ray(a, b, wide, "#ffe36e*15", 2, over=.5)
    for x, y, z in ((3.4, 13, -10), (-4, 16, 2.6), (3.4, 19.6, 2)):
        star(f, x, y, z, 1.5)
    f.ray((4, 7.6), (4.4, 14.6), .7, STEEL, .7)  # somebody has been here
    f.card((-.2, 12.8, 4.6), (.2, 14.4, 9.4), "#ffffff", SIDES, mirror=False)
    f.card((-.2, 11.2, 4.6), (.2, 12.8, 9.4), "#f04a5a", SIDES, mirror=False)
    f.paddles(-4.4, -5, 8, 3, ("#4a55c0", "#5f6ad4"), "#a4acff", out=.8)
    f.ray((8, 0), (14, 1), 5, moon, 5, True)
    f.ray((13, .8), (17, 3.6), 3.4, moon, 3.4, True)
    f.web([(0, 3.4, 15), (1, 3.6, 16)], [(9, 5.6, 21.4), (5, 5.4, 22.6)], 4, (moon, "#fff8e4"), shade, True, True, roll=90, thick=1.2)
    star(f, 6.6, 7.4, 20.4, 1.2, "#ffe36e*15", True, True)
    return f


def baczek():
    f = Fish(0)
    red, yellow, blue, white = "#ff4a55", "#ffcf3a", "#3a9af0", "#ffffff"
    # Its head with the knob stands still, the striped half below it turns.
    for y, r, half, tone in ((1.4, 10.6, .6, yellow), (3.2, 10.2, 1.4, red), (5, 8.4, .6, white), (6.2, 6.6, .7, red), (7.4, 4.4, .6, yellow)):
        f.disc(0, y, 0, r, half, tone, ends=1)
    f.disc(0, 1, 0, 10.6, .2, yellow, ends=-1, rims=False)
    f.ray((0, 7.6, 0), (0, 14.6, 0), 2, WOOD, 2)
    f.disc(0, 15.6, 0, 3.2, 1.6, yellow)
    f.disc(0, 17.4, 0, 2.2, .5, PALE, ends=1)
    f.disc(9.4, 5, -5, 4.2, 1, white, "x", 2, mirror=True)  # it is quite dizzy
    f.disc(10.45, 5, -5, 3.5, .06, "#5fc8ff", "x", 1, mirror=True, rims=False)
    curl = [(7.6, -5.6), (7.4, -2.8), (4.6, -2), (2.6, -4), (3.4, -6.6), (5.8, -6.2), (5.4, -4.2)]
    for (y1, z1), (y2, z2) in zip(curl, curl[1:]):
        f.ray((10.7, y1, z1), (10.7, y2, z2), .9, EYE, .3, mirror=True, over=.3)
    f.card((-3, 1, -11.4), (3, 2.8, -10), "#8a1f2c", SIDES, mirror=False)
    f.card((-1.2, 0, -13), (1.2, 1.2, -10.4), "#ff9ec4", SIDES, mirror=False, turn=-14)  # with its tongue out
    f.web([(9.6, 4.6), (9.6, 3.6), (9.6, 2.6)], [(18, 11.6), (16.4, 3.6), (18, -4.4)], 4.4, (yellow, "#ffdc6a"), red, thick=1.2)
    f.paddles(4, -1, 5.6, 2.4, (yellow, "#ffdc6a"), red, out=1, x=9.6)
    stripes = (blue, white, yellow, white)
    for y, r, half, spin in ((-1.2, 9.4, 1.9, 0), (-5, 7, 2, 1), (-8.8, 4.2, 1.9, 2)):
        f.disc(0, y, 0, r, half, stripes[spin:] + stripes[:spin], ends=0, tail=True)
        f.disc(0, y - half + .1, 0, r, .1, white if spin != 1 else yellow, ends=-1, tail=True, rims=False)
    f.disc(0, -11.4, 0, 2, .9, red, ends=-1, tail=True)
    f.ray((0, -12, 0), (0, -15.4, 0), 1.4, STEEL, 1.4, True)
    wind(f, -9, 10.4, .8, "#dff8ff~150*10", (2, 5), wide=1.1)  # the wind it makes
    wind(f, -13, 6.6, .8, "#dff8ff~150*10", (0, 4), wide=1.1, spin=20)
    return f


def cyklon():
    f = Fish(0)
    skin, belly, dark = ("#5f9ce0", "#6faaea"), "#e4f4ff", "#3a68b0"
    f.snake([(1.5, 10, 4.4, 4), (2.6, 6, 5, 4.4), (1.2, 2, 7.4, 5.8), (.6, -3, 7, 5.6)], skin, None, tail=False)
    for y, z in ((6.4, .2), (3.2, -1.4), (0, -2.8)):
        f.card((-2.2, y - 1.3, z - .8), (2.2, y + 1.3, z + 1.6), belly, SIDES, mirror=False)
    f.hull([(-5, 8, 13, 2), (-3, 8, 14, 3), (3, 9, 14, 2)], 5, [(9, "#6faaea"), (-9, belly)], soft=1)
    f.ray((-4, 10), (-10, 8.8), 2.8, "#6faaea", 2.6)
    f.disc(0, 8.6, -10.6, 2.1, 1.1, dark, "z")
    f.eye(9.4, -4.4, 4, "#ffffff")
    f.card((2.4, 12.6, -5.4), (4, 13.7, -.4), dark, SIDES, turn=-14)  # a wild look
    cloud = "#ffffff"
    f.disc(0, 14.6, .6, 5, .9, "#b4c4dc")  # a storm for hair
    for x, y, z, r, half in ((0, 17.6, 0, 4, 2.2), (-3, 16.4, 3, 3, 1.8), (3, 16.4, 3, 3, 1.8), (0, 16, 5.4, 3, 2.2)):
        f.disc(x, y, z, r, half, cloud if r > 3 else "#eef4ff", ends=1)
    f.ray((5.4, 17.4, 4), (6, 13.4, 2), 1.8, "#ffe45a*15", 1.2, mirror=True)  # with lightning in it
    f.ray((6, 14, 1.6), (5.6, 13, 4.6), 1.5, "#ffe45a*15", 1.2, mirror=True)
    f.ray((5.6, 13.6, 4.4), (6.4, 8.4, 2), 1.4, "#ffe45a*15", 1.1, mirror=True)
    f.web([(4, 6.4), (4.4, 3), (4, -.4)], [(9.6, 8.4), (10.6, 3.4), (9, -2)], 3.4, (cloud, "#dff0ff"), SEA)
    f.paddles(2.6, -.6, 5, 2, cloud, SEA, out=.9)
    for i, (y, r) in enumerate(((-6, 9.6), (-9, 8), (-12, 6.4), (-15, 4.8), (-18, 3.2))):  # from here on it is wind
        wind(f, y, r, 1.8, ("#eafcff~200", "#9fd8f0~180", "#5fb0e0~170")[i % 3], (i * 3 % 8, (i * 3 + 4) % 8)[:1 + i % 2],
             1.2 * math.sin(i * 1.7), 1.2 * math.cos(i * 1.7), 2.4, i * 17)
    f.cone((0, 0, 0), [(-4.6, 6), (-12, 3.6), (-19.6, 1.4)], "#9fd8f0~120", tail=True)
    f.card((8, -4.4, 3), (11.4, -3.4, 5), WOOD, SIDES, True, False, 20)  # what it has picked up on the way
    f.ray((-10.4, -8, -7), (-7.4, -7, -8), 2, "#ff8a3c", 1, True)
    f.ray((-7.4, -7, -8), (-6, -7, -8.4), 2.8, "#ffb070", .8, True)
    f.card((-10, -12.4, 4), (-8, -11, 6), "#6bd05a", SIDES, True, False)
    f.card((6, -12.4, -7), (7.8, -10.8, -5.2), "#f04a55", SIDES, True, False)
    return f


def charybda():
    f = Fish(0)
    skin, light, lips, throat = "#3a96dc", "#a4ecfa", "#ff8fb8", "#8a2560"
    f.hull([(1, -10, 12, 10), (5, -8, 10, 8), (8, -5, 7, 5)], 10, [(-6, skin), (-12, light)], "#2f7cc4", light, soft=2)
    f.hull([(-10, 7, 10, 5), (-8, 5, 11, 8), (-4, 3, 12, 10)], 1, [(-9, skin)], "#2f7cc4", lips, soft=1)  # the upper jaw
    f.hull([(-10, -8, -5, 5), (-8, -9, -3, 8), (-4, -10, -1, 10)], 1, [(-6, skin), (-12, light)], lips, light, soft=1)
    f.put(-9, -1, 0, 8, 2, 0, throat)
    for x, z, y in ((1.2, -10.2, 6), (3.8, -10.2, 6), (7, -8.2, 4), (8.8, -5.6, 3.6)):  # teeth, teeth, teeth
        f.card((x - .9, y - 1.6, z), (x + .9, y + 1.4, z + 1.5), "#ffffff", SIDES)
    for x, z, y in ((2.6, -10.2, -5.4), (5.4, -9.2, -4.6), (8, -7, -3.4), (9, -3.8, -2)):
        f.card((x - .9, y - .6, z), (x + .9, y + 2, z + 1.5), "#ffffff", SIDES)
    f.ray((0, -1.6, -1), (0, -3.6, -10), 1.6, "#ff5c8a", 6)  # its tongue
    f.ray((0, -3.4, -9.4), (0, -5.4, -14.4), 1.5, "#ff5c8a", 5.4)
    f.ray((0, -5, -14), (0, -9.6, -16), 1.5, "#ff7a9e", 5)
    f.ray((0, -.9, -1.6), (0, -2.7, -10), .3, "#d93f6e", 1.2)
    for x, py, pz, side in ((-5.6, 10, -8.4, -1), (5.6, 11.8, -8.4, 1)):  # eyes that look in two directions
        f.disc(x, 12.4, -5.4, 3.1, 2.7, "#ffffff", "z", 2)
        f.card((x - 1.2, py, pz), (x + 1.2, py + 2.4, pz + .5), EYE, ("north", "up", "down", "east", "west"), mirror=False)
        f.card((x - .8, py + 1.4, pz - .1), (x, py + 2.2, pz), "#ffffff", ("north",), mirror=False)
        f.card((x + side * 2.6, py, -6.8), (x + side * 3.3, py + 2.4, -4.6), EYE, ("east", "west", "up", "north", "south"), mirror=False)
        f.card((x - 3, 14.4, -8.2), (x + 3, 15.8, -2.6), "#1f5fa4", SIDES, mirror=False)
    f.web([(1, 11.4), (4, 11.4), (7, 9.6)], [(3, 16.4), (7.4, 16), (11, 12.4)], 3.4, (SEA, "#8fe8f8"), FOAM)
    for i in range(3):  # three arms of water go round it, and a boat that is too late
        dots = [(r * math.cos(a), r * math.sin(a)) for a, r in ((i * math.tau / 3 + s * .62, 11.4 + s * 2) for s in range(6))]
        for k, ((x1, z1), (x2, z2)) in enumerate(zip(dots, dots[1:])):
            f.ray((x1, -.5 + k % 2 * .06, z1), (x2, -.5 + k % 2 * .06, z2), 1.2, (SEA3, SEA2, SEA2, SEA, FOAM)[k], 4.6 - k * .7, True, over=.6)
    f.card((13, -.2, -4), (17, 2.2, 3.4), WOOD, SIDES, True, False)
    f.card((13.8, .4, -6), (16.2, 2.4, 5.2), WOOD2, SIDES, True, False)
    f.ray((15, 2, -.4), (15, 9.4, -.4), .8, WOOD2, .8, True)
    f.card((12.4, 4, -.1), (17.6, 8.6, .3), "#fff6df", SIDES, True, False)
    return f


FISH = {"sztabka": sztabka, "skarbonka": skarbonka, "midas": midas, "pirat": pirat, "armata": armata, "korsarz": korsarz,
        "kosmonauta": kosmonauta, "ufo": ufo, "ksiezyc": ksiezyc, "baczek": baczek, "cyklon": cyklon, "charybda": charybda}
