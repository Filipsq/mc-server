"""Jak złowić Lewiatana: the twelve guests, fish that only bite during an event (Occasion.java).

Four of them have no tail that wags: what is around the middle of the top, the saucer, the whirlwind and Charybdis turns
round and round (Species.spins), so it has to look right from every side.
"""
import math

from lowisko import EYE, SHINE, Fish, bump
from lowisko_fish import both, hump, loft, ridge, tube
from lowisko_fish_kit import ball, drum, fan, lathe, limb, look, poly, rod, spot, wing

GOLD, GOLD2, GOLD3, PALE = "#ffc93c", "#d9951f", "#8a5210", "#fff2a8"
WOOD, WOOD2 = "#a86f3f", "#6e4526"
IRON, IRON2, STEEL = "#2f3440", "#4a5264", "#c9d6e6"
FOAM, SEA, SEA2, SEA3 = "#eafcff", "#5fd0e8", "#2f9ad0", "#1c5fa0"

NINE = ("###", "#.#", "###", "..#", "###")


def ring(part, y1, y2, r, colour, gap=lambda a: False, x=0, z=0, wide=1.0):
    """A ring that lies flat, out of blocks of two by two, so that it has few sides. gap(0..1) leaves some of it out."""
    for a in range(-24, 24, 2):
        for b in range(-24, 24, 2):
            if r - wide <= math.hypot(a + 1 - x, b + 1 - z) < r + wide and not gap(math.atan2(b + 1 - z, a + 1 - x) / math.tau % 1):
                for p in ((a + i, y, b + k) for i in (0, 1) for k in (0, 1) for y in range(y1, y2 + 1)):
                    part.setdefault(p, colour)


def sztabka():
    f = Fish(8)
    f.put(-6, -6, -13, 5, -5, 8, GOLD2)  # a bar as it comes out of the mould
    f.put(-5, -4, -12, 4, 2, 7, GOLD)
    f.put(-4, 3, -11, 3, 4, 6, PALE)
    f.put(-3, 4, -9, 2, 4, 4, GOLD)
    for side in (-1, 1):  # "999" is stamped into it, to be read from both sides
        for digit in range(3):
            for row, line in enumerate(NINE):
                for i, mark in enumerate(line):
                    if mark == "#":
                        at = -4 + digit * 4 + i
                        f.body[-5 if side < 0 else 4, 1 - row, at if side < 0 else 2 - at] = GOLD3
    for x in (-5, 4):
        f.put(x, -4, 7, x, 2, 7, GOLD2)
    for z in range(-7, 3, 3):  # a crown on its back
        f.put(-1, 5, z, 0, 5 + (z == -4) + (z == -1), z + 1, GOLD2)
    f.put(-3, -3, -14, 2, -1, -13, GOLD2)  # thick golden lips
    f.put(-2, -2, -15, 1, -2, -14, GOLD3)
    look(f, 5, 0, -11, 3, "#ffffff")
    both(f, [(5, 4, z) for z in (-12, -11, -10, -9, -8)] + [(5, 3, -8)], GOLD3)  # very proud of itself
    both(f, [(5, -3, -9), (5, -3, -8)], "#ff9a5c")
    both(f, [(6, 5, 4), (6, 6, 4), (6, 7, 4), (6, 6, 3), (6, 6, 5)], "#ffffff*15")  # it glitters
    both(f, [(6, -3, -4), (6, -4, -4), (6, -5, -4), (6, -4, -5), (6, -4, -3)], "#ffffff*15")
    f.put(-2, -3, 8, 1, 1, 9, GOLD2, f.tail)
    for s in (1, -1):
        poly(f, [(9, -1), (12, -1 + 9 * s), (18, -1 + 11 * s), (17, -1 + 5 * s), (14, -1)], GOLD, f.tail, edge=PALE, step=2)
    wing(f, 6, 5, lambda s: (-4 - s, -2 + s, 3 + s), lambda i, z: PALE if i == 4 else GOLD)
    return f


def skarbonka():
    f = Fish(7)
    pink, light, dark = "#ff9ec4", "#ffd0e2", "#e06a9c"
    ball(f, 0, 0, -2, 8, 7.6, 9.4, lambda x, y, z: light if y < -4 else pink, power=2.6)
    drum(f, "z", 0, -1, -12.5, 3.6, 1.5, light)  # a snout
    f.put(-3, -2, -15, -2, 0, -14, "#a83a6e")
    f.put(1, -2, -15, 2, 0, -14, "#a83a6e")
    f.put(-2, -5, -11, 1, -5, -11, "#a83a6e")
    f.put(-1, 7, -7, 0, 7, 3, "#5a1f3a")  # the slot
    for z in (-8, 4):
        f.put(-2, 7, z, 1, 7, z, dark)
    f.put(-2, 7, -7, -2, 7, 3, dark)
    f.put(1, 7, -7, 1, 7, 3, dark)
    drum(f, "x", 0, 11, -2, 5, 1, GOLD, keep=True)  # one more coin, and it is full
    drum(f, "x", 0, 11, -2, 5, 1, GOLD2, hole=4.2)
    for x in (-1, 0):
        f.put(x, 9, -2, x, 12, -2, GOLD3)
        f.put(x, 13, -3, x, 13, -1, GOLD3)
    f.body[0, 14, -5] = f.body[-1, 14, -5] = "#ffffff*15"
    for x, tip in ((-7, -8), (4, 6)):  # ears
        f.put(x, 5, -10, x + 2, 9, -8, pink)
        f.put(x, 6, -11, x + 2, 8, -11, dark)
        f.put(min(x, tip), 9, -11, min(x, tip) + 1, 10, -9, dark)
    for y, z in ((1, 1), (-2, 5), (3, 5)):  # flowers, as on clay from the fair
        spot(f, y, z - 1, y, z + 1, "#ffffff")
        spot(f, y - 1, z, y + 1, z, "#ffffff")
        spot(f, y, z, y, z, "#5fb8ff")
    for z in (-7, 3):  # trotters
        both(f, [(x, y, z + d) for x in (3, 4, 5) for y in (-9, -8, -7) for d in (0, 1, 2)], pink)
        both(f, [(x, -10, z + d) for x in (3, 4, 5) for d in (0, 1, 2)], "#a83a6e")
    f.eyes(1, -10, 2, "#ffffff")
    both(f, [(8, -2, -6), (8, -2, -5)], "#ff5c94")
    wing(f, 8, 5, lambda s: (-1 + 2 * s, -4 + 2 * s, 1 + s), lambda i, z: dark if i == 4 else light)
    for z, y in ((7, 1), (8, 1), (9, 2), (10, 3), (10, 4), (9, 5), (8, 5), (7, 4), (7, 3)):  # a curl, and only then the fin
        f.put(-1, y, z, 0, y, z, dark, f.tail)
    f.put(-1, 0, 8, 0, 1, 11, dark, f.tail)
    fan(f, 11, .5, 8, 7, pink, light, notch=.4)
    return f


def midas():
    f = Fish(8)
    size = lambda t: max(bump(round(t * 7) / 7, .42, .4), .36 if t > .4 else 0)
    def c(t, up, side, x, y, z):
        if y < -5 or z < -10 and y < 2: return PALE
        return GOLD2 if ((y + 20) // 2 % 2 == 0) and (z + 20 + (y + 20) // 4 % 2 * 2) % 4 == 0 and side > .6 else GOLD
    loft(f, -14, 8, lambda t: 0, lambda t: 9 * size(t), lambda t: 7 * size(t), c, power=3.4)
    red, fur, spotted = "#c4263a", "#fff8ec", "#2a2433"
    f.put(-7, 8, -3, 6, 9, 5, red)  # a mantle with ermine around it
    f.put(-8, -4, -3, 7, 7, 5, red)
    f.put(-6, 7, 6, 5, 8, 9, red)
    f.put(-7, -2, 6, 6, 6, 9, red)
    f.put(-8, 7, -4, 7, 9, -3, fur)
    f.put(-9, -5, -4, 8, 7, -3, fur)
    f.put(-9, -6, -4, 8, -5, 5, fur)
    f.put(-8, -4, 6, 7, -3, 9, fur)
    for y, z in ((6, -4), (2, -4), (-2, -4), (-6, -1), (-6, 3), (-4, 7)):
        both(f, [(8 if z < 6 else 7, y, z), (8 if z < 6 else 7, y, z + 1)], spotted)
    f.put(-5, 9, -12, 4, 10, -5, GOLD2)  # his crown
    f.put(-4, 11, -11, 3, 12, -6, red)
    for z in (-12, -9, -6):
        both(f, [(4, y, z + d) for y in (11, 12, 13) for d in (0, 1)], GOLD)
        both(f, [(4, y, z) for y in (14, 15)], "#ff4f7a*14")
    f.put(-1, 11, -12, 0, 14, -12, GOLD)
    both(f, [(5, y, z) for y in (9, 10) for z in (-10, -9)], "#4fe0b8*12")
    both(f, [(5, y, z) for y in (9, 10) for z in (-7, -6)], "#ff4f7a*12")
    f.put(-1, 9, -13, 0, 10, -13, "#5fb8ff*13")
    look(f, 6, 1, -10, 2, "#ffffff")
    f.put(-2, -3, -15, 1, -1, -14, "#ff9a5c")  # lips of a carp
    both(f, [(3, y, -14) for y in (-6, -5, -4)] + [(4, y, -15) for y in (-9, -8, -7)] + [(4, -9, -14)], GOLD2)  # and its long whiskers
    f.put(-2, -13, -6, 1, -10, -4, GOLD2)  # a ruby as big as an egg
    f.put(-1, -12, -7, 0, -11, -7, "#ff4f7a*14")
    f.put(-2, -11, -8, 1, -9, -4, GOLD2)
    f.put(-2, -2, 9, 1, 1, 11, GOLD2, f.tail)
    for s in (1, -1):
        poly(f, [(10, 0), (14, 10 * s), (20, 14 * s), (20, 6 * s), (16, 2 * s), (16, 0)], GOLD, f.tail, edge=PALE, step=2)
        f.put(-2, min(7 * s, 8 * s), 16, 1, max(7 * s, 8 * s), 17, "#ff4f7a*12", f.tail)
    return f


def pirat():
    f = Fish(9)
    skin, dark, belly, red = "#4fb8a0", "#2c8576", "#f6efd0", "#e0353f"
    def c(t, up, side, x, y, z):
        if -3 <= z <= 6: return "#ffffff" if (z + 3) % 4 < 2 else "#2f5fc0"  # the shirt of a sailor
        return belly if up < -.35 else dark if up > .7 else skin
    f.torso(24, 12, 8, .4, c, .5, .34)
    f.put(-4, 4, -10, 3, 7, -3, lambda x, y, z: "#ffffff" if (x * 2 + z + y) % 5 == 0 and y < 7 else red)  # a bandana with dots
    f.put(-5, 3, -10, 4, 4, -4, red)
    f.put(-2, 4, -2, 1, 6, 0, "#a81f2c")
    f.put(-3, 5, 1, -2, 6, 4, red)
    f.put(1, 3, 1, 2, 4, 5, red)
    f.eyes(0, -9, 2, "#ffffff")
    for x in (-5, 4):  # a patch on one eye
        if x < 0:
            f.put(x - 1, -1, -10, x, 2, -7, "#1f1a26")
        for z, y in ((-6, 2), (-5, 2)):
            f.put(x, y, z, x, y, z, "#1f1a26")
    f.put(-3, -3, -12, 2, -2, -11, "#a84a4a")  # one golden tooth
    f.put(1, -2, -13, 1, -2, -12, "#ffc93c*9")
    f.put(-2, -2, -12, -2, -2, -12, "#ffffff")
    both(f, [(4, y, z) for y, z in ((-3, -6), (-4, -7), (-4, -5), (-5, -6))], GOLD)  # an earring
    f.put(4, -2, 0, 8, -1, 2, "#ffffff")  # one fin is a hook
    f.put(8, -3, 0, 9, 0, 2, GOLD2)
    f.put(10, -2, 1, 12, -1, 1, STEEL)
    f.put(12, -6, 1, 12, -3, 1, STEEL)
    f.put(9, -7, 1, 11, -7, 1, STEEL)
    f.put(9, -6, 1, 9, -5, 1, STEEL)
    wing(f, 4, 5, lambda s: (-2 - s, 0 + s, 4 + s), lambda i, z: dark if i == 4 else skin, mirror=False)
    f.body = {(-1 - x if 4 <= x <= 8 and tone in (skin, dark) and y < -1 and 0 <= z <= 5 and abs(x) > 4 else x, y, z): tone
              for (x, y, z), tone in f.body.items()}
    f.put(-1, -12, 1, 0, -6, 2, WOOD)  # and it swims with a wooden leg
    f.put(-2, -7, 0, 1, -6, 3, WOOD2)
    f.put(-2, -13, 0, 1, -13, 3, WOOD2)
    f.put(-2, -2, 9, 1, 1, 10, "#2f5fc0", f.tail)
    for s in (1, -1):
        poly(f, [(10, 0), (14, 8 * s), (19, 10 * s), (18, 4 * s), (15, 0)], skin, f.tail, edge=dark, step=2)
    f.put(-1, 5, 17, 0, 6, 18, "#f6efd0", f.tail)  # its tail was mended once
    hump(f, 2, 7, 3, dark)
    return f


def armata():
    f = Fish(-6)
    skin, dark, light = "#ff7a4a", "#c8452a", "#ffd9a8"
    ball(f, 0, -5, 1, 10, 4, 8, lambda x, y, z: light if y < -6 else skin, power=3.4)
    for i, z in enumerate((-1, 3, 7)):  # legs
        both(f, [(9, -5, z), (10, -4, z), (11, -4, z)], skin)
        both(f, [(12, y, z) for y in (-9, -8, -7, -6, -5)], dark)
    f.put(-5, -1, -4, 4, 0, 9, WOOD)  # the carriage of the gun
    f.put(-5, 1, 0, -4, 4, 8, WOOD2)
    f.put(3, 1, 0, 4, 4, 8, WOOD2)
    both(f, [(5, y, z) for y in (2, 3) for z in (3, 4)], GOLD)
    for z1, z2, r, tone in ((-12, -10, 4, GOLD2), (-9, -3, 3.1, IRON), (-2, -1, 4, GOLD2), (0, 6, 3.7, IRON), (7, 8, 4.2, GOLD2)):
        drum(f, "z", 0, 6, (z1 + z2 + 1) / 2, r, (z2 - z1 + 1) / 2, tone)
    f.put(-2, 4, 9, 1, 7, 10, IRON2)
    f.put(-2, 4, -13, 1, 7, -13, "#120f18")
    f.put(-1, 5, -14, 0, 6, -13, "#ff8a2a*14")  # it is loaded
    for x in (-4, 3):  # a skull on both sides
        f.put(x, 6, 1, x, 9, 5, "#ffffff")
        f.put(x, 5, 2, x, 5, 4, "#ffffff")
        f.body[x, 7, 2] = f.body[x, 7, 4] = EYE
    for y, z in ((10, 6), (11, 6), (12, 7), (13, 7)):  # the fuse burns
        f.put(-1, y, z, 0, y, z, "#e8cf9a")
    f.put(-2, 14, 6, 1, 17, 9, "#ff8a2a*15")
    f.put(-1, 15, 5, 0, 16, 10, "#fff6c0*15")
    f.put(-3, 15, 7, 2, 16, 8, "#ffd23c*15")
    for x, y, z in ((2, 19, 9), (-3, 18, 11), (1, 20, 5)):
        f.body[x, y, z] = "#ffd23c*15"
    for x, side in ((-9, -1), (6, 1)):  # its eyes stand on stalks, left and right of the gun
        f.put(x + 1, -2, -6, x + 1, 1, -5, skin)
        f.put(x, 2, -8, x + 2, 5, -5, "#ffffff")
        out = x if side < 0 else x + 2
        f.put(out + side, 2, -8, out + side, 4, -7, EYE)
        f.body[out + side, 4, -8] = SHINE
        f.put(x + 1, 2, -9, x + 1, 4, -9, EYE)
        f.put(x, 6, -8, x + 2, 6, -5, dark)  # it means business
    f.put(-4, -4, -8, 3, -3, -7, "#7a1f2a")
    for x in (-4, -1, 2):
        f.put(x, -3, -8, x + 1, -3, -8, "#ffffff")
    both(f, [(x, y, z) for x in (7, 8) for y in (-5, -4) for z in range(-10, -5)], dark, f.tail)  # one claw holds a ball, the other the match
    both(f, [(x, y, z) for x in (6, 7, 8, 9) for y in range(-7, -2) for z in (-14, -13, -12, -11)], skin, f.tail)
    both(f, [(x, y, z) for x in (6, 7, 8, 9) for y in (-7, -3) for z in (-17, -16, -15)], light, f.tail)
    ball(f, 8, -4.5, -18, 2.6, 2.6, 2.6, IRON, f.tail, power=3)
    f.put(-9, -6, -16, -8, 5, -15, WOOD, f.tail)
    f.put(-9, 6, -16, -8, 8, -15, "#ffd23c*15", f.tail)
    f.put(-9, 9, -15, -9, 10, -15, "#ff8a2a*15", f.tail)
    return f


def korsarz():
    f = Fish(11)
    size = lambda t: max(bump(round(t * 9) / 9, .36, .5), .3 if t > .36 else 0)
    skin, dark, belly, coat = "#5f86ad", "#3f5f82", "#f1f5f2", "#b82a3e"
    def c(t, up, side, x, y, z):
        if -5 <= z <= 6: return GOLD if z in (-5, 6) else "#ffffff" if y < -5 else coat
        return belly if up < -.15 else skin
    loft(f, -20, 11, lambda t: 0, lambda t: 8 * size(t), lambda t: 6.4 * size(t), c, power=3)
    f.put(-6, -4, -17, 5, -2, -9, "#6a1f30")  # a wide grin
    f.put(-4, -4, -19, 3, -2, -18, "#6a1f30")
    for i, z in enumerate(range(-17, -9, 2)):
        both(f, [(6, -2, z), (6, -3, z)], "#ffc93c*10" if i == 1 else "#ffffff")
        both(f, [(6, -4, z + 1)], "#ffffff")
    for x in (-4, -1, 2):
        f.put(x, -3, -20, x + 1, -2, -20, "#ffffff")
    f.eyes(2, -13, 2, "#ffe08a")
    both(f, [(7, y, z) for y, z in ((5, -14), (4, -13), (0, -12), (-1, -11), (-2, -11))], "#ff9aa8")  # a scar goes right through its eye
    hat = "#33263f"
    f.put(-8, 6, -16, 7, 7, -2, hat)  # a hat with three corners
    f.put(-5, 8, -13, 4, 12, -5, hat)
    f.put(-5, 9, -14, 4, 9, -4, GOLD)
    f.put(-4, 8, -17, 3, 11, -16, hat)
    f.put(-4, 12, -17, 3, 12, -16, GOLD)
    f.put(-9, 7, -10, -9, 10, -3, hat)
    f.put(8, 7, -10, 8, 10, -3, hat)
    f.put(-9, 11, -10, -9, 11, -3, GOLD)
    f.put(8, 11, -10, 8, 11, -3, GOLD)
    f.put(-2, 9, -18, 1, 11, -18, "#ffffff")
    f.put(-1, 8, -18, 0, 8, -18, "#ffffff")
    f.body[-2, 10, -18] = f.body[1, 10, -18] = EYE
    for z, y1, y2 in ((-6, 12, 16), (-4, 11, 19), (-2, 11, 20), (0, 13, 18)):  # a white feather
        f.put(-1, y1, z, 0, y2, z + 1, "#fff6df" if z % 4 else "#ffd9c0")
    f.put(-3, -10, -6, 2, -7, -5, "#ffffff")  # lace under its chin
    f.put(-2, -12, -6, 1, -11, -5, "#dfe8ee")
    both(f, [(6, y, 4) for y in (3, 0, -3)], GOLD)  # buttons
    both(f, [(x, 5, z) for x in (5, 6) for z in (-4, -3, -2, -1)] + [(7, 4, z) for z in (-4, -2)], GOLD)
    hump(f, 7, 10, 4, dark)
    both(f, [(x, y, z) for x in (6, 7, 8) for y in (-5, -4) for z in (0, 1, 2)], coat)
    both(f, [(x, y, z) for x in (9, 10) for y in (-5, -4) for z in (0, 1, 2)], skin)
    for x in (-11, 10):  # a sabre on each side, so that everybody sees one
        f.put(x, -8, 0, x, -4, 1, WOOD2)
        f.put(x, -3, -2, x, -3, 3, GOLD)
        f.put(x, -7, -2, x, -4, -2, GOLD)
        for y1, y2, z in ((-2, 2, 0), (3, 6, 1), (7, 9, 2), (10, 11, 3), (12, 12, 4)):
            f.put(x, y1, z, x, y2, z, "#ffffff")
            f.put(x, y1, z + 1, x, y2, z + 1 + (y1 < 10), STEEL)
    f.put(-2, -2, 11, 1, 1, 12, skin, f.tail)
    drum(f, "z", 0, -.5, 14, 3, 1, GOLD, f.tail)
    poly(f, [(12, 0), (17, 11), (22, 15), (21, 7), (17, 0), (21, -8), (17, -9), (13, -3)], skin, f.tail, step=2)
    f.put(-1, 12, 19, 0, 13, 20, belly, f.tail)
    return f


def kosmonauta():
    f = Fish(9)
    suit, grey, blue = "#f2f6fa", "#b9c6d4", "#2f6fd0"
    f.torso(18, 12, 10, .5, lambda t, up, side, x, y, z: blue if z in (2, 6) else suit, .4, .4)
    ball(f, 0, .5, -8.5, 4, 4.4, 4.4, lambda x, y, z: "#fff0d0" if y < -1 else "#ffffff" if z == -7 else "#ff8a3c", power=2.6)
    look(f, 4, 0, -11, 2, "#ffffff")
    f.put(-1, -2, -14, 0, -1, -13, "#c4502a")
    f.put(-1, 5, -9, 0, 6, -6, "#e0602a")
    drum(f, "z", 0, .5, -3, 7, 1, GOLD)  # the ring of its helmet
    glass = "#bfeaff~72"
    for z1, z2, r in ((-13, -5, 7), (-15, -14, 5.4), (-17, -16, 3.2)):
        drum(f, "z", 0, .5, (z1 + z2 + 1) / 2, r, (z2 - z1 + 1) / 2, glass, keep=True)
    both(f, [(4, 6, z) for z in (-12, -11, -10)] + [(5, 5, -12)], "#ffffff~210*10")
    for x, side in ((-3, -1), (3, 1)):  # two bottles with fire under them
        drum(f, "z", x, 8, 2, 2.4, 5, "#e0353f" if side < 0 else "#ffc93c")
        f.put(x - 1, 7, -4, x, 8, -4, grey)
        f.put(x - 1, 7, 7, x, 8, 7, IRON2)
        f.put(x - 1, 7, 8, x, 8, 11, "#ffd23c*15")
        f.put(x - 1, 7, 12, x - (side > 0), 7, 14, "#ff7a2a*15")
    f.put(-4, 6, 0, 3, 7, 3, grey)
    both(f, [(5, y, z) for y in (-2, -1, 0, 1) for z in (-1, 0, 1)], grey)  # lamps on its chest
    both(f, [(5, 0, -1)], "#ff4f5a*14")
    both(f, [(5, 0, 1)], "#6beb6b*14")
    both(f, [(5, -2, z) for z in (-1, 0, 1)], "#5fd0ff*13")
    f.put(4, 8, -4, 4, 12, -4, IRON2)  # an antenna
    f.put(3, 13, -5, 5, 14, -3, "#ff4f5a*15")
    wing(f, 5, 5, lambda s: (-3 - s, 0 + s, 5 + s), lambda i, z: blue if i > 2 else suit)
    f.put(-2, -2, 9, 1, 1, 10, grey, f.tail)
    for s in (1, -1):
        poly(f, [(10, 0), (13, 8 * s), (19, 10 * s), (18, 3 * s), (16, 0)], suit, f.tail, edge=blue, step=2)
    return f


def ufo():
    f = Fish(0)
    # The saucer stands still, everything under it turns.
    for y1, y2, r, tone in ((-2, -1, 9, "#7f8fa4"), (0, 1, 13, "#c3cfdc"), (2, 2, 11, "#8a5fd6"), (3, 3, 8, "#e3ebf3")):
        lathe(f, 0, 0, y1, y2, lambda t: r, tone)
    for i in range(8):  # lamps all around
        a = (i + .5) * math.tau / 8
        x, z = (12 if abs(math.cos(a)) > .8 else 8) * (1 if math.cos(a) > 0 else -1), (12 if abs(math.sin(a)) > .8 else 8) * (1 if math.sin(a) > 0 else -1)
        x, z = (5 if abs(math.cos(a)) < .8 else 12) * (1 if math.cos(a) > 0 else -1), (5 if abs(math.sin(a)) < .8 else 12) * (1 if math.sin(a) > 0 else -1)
        f.put(x - 1, 0, z - 1, x, 2, z, ("#ff5a8a*15", "#ffe36e*15", "#6bff9a*15", "#5fd0ff*15")[i % 4])
    ball(f, 0, 6, 0, 4, 3.4, 4, "#8fe85a", power=3)  # the pilot
    for x in (-3, 1):
        f.put(x, 5, -5, x + 1, 7, -4, EYE)
        f.body[x, 7, -5] = SHINE
    both(f, [(4, y, z) for y in (5, 6, 7) for z in (-2, -1)], EYE)
    both(f, [(4, 7, -2)], SHINE)
    f.put(-1, 4, -5, 0, 4, -4, "#2f6a2a")
    both(f, [(2, y, 0) for y in (9, 10, 11)], "#5fae42")
    both(f, [(x, y, z) for x in (2, 3) for y in (12, 13) for z in (-1, 0)], "#ff8adc*15")
    for y1, y2, r in ((4, 8, 7), (9, 10, 5.4), (11, 11, 3.4)):  # its dome
        lathe(f, 0, 0, y1, y2, lambda t: r, "#a9ffe0~66", keep=True)
    f.put(-2, -11, -3, 1, -9, 2, "#ffffff", f.tail)  # somebody will miss this cow
    f.put(-2, -10, -1, 1, -9, 1, "#3a3340", f.tail)
    f.put(-2, -10, -5, 1, -8, -4, "#ffffff", f.tail)
    f.put(-1, -10, -6, 0, -9, -6, "#ffb0b8", f.tail)
    both(f, [(1, -8, -5), (2, -8, -5)] + [(1, y, z) for y in (-13, -12) for z in (-3, 2)], "#3a3340", f.tail)
    for y1, y2, r in ((-8, -3, 4.4), (-16, -9, 6)):
        lathe(f, 0, 0, y1, y2, lambda t: r, "#c9ffb0~42*13", f.tail, keep=True)
    for i in range(6):  # and it is a jellyfish after all
        a = i * math.tau / 6 + .3
        for k, (y1, y2, out) in enumerate(((-7, -3, 8.4), (-12, -8, 10), (-16, -13, 8.6))):
            p, q = math.floor(out * math.cos(a)), math.floor(out * math.sin(a))
            f.put(p, y1, q, p + 1, y2, q + 1, ("#8a5fd6", "#b48cff", "#e3c2ff*12")[k], f.tail)
    return f


def ksiezyc():
    f = Fish(9)
    moon, shade, rim, night = "#f4ecd0", "#b5a880", "#ffffff", "#2a2f6e"
    size = lambda t: max(bump(round(t * 8) / 8, .38, .4), .34 if t > .38 else 0)
    loft(f, -16, 9, lambda t: 0, lambda t: 9.4 * size(t), lambda t: 9 * size(t),
         lambda t, up, side, x, y, z: night if y < -3 else moon, power=3)
    for y, z, r in ((3, -2, 2), (0, 4, 1), (6, 3, 1), (-1, -5, 1)):  # craters
        spot(f, y - r, z - r + 1, y + r, z + r - 1, shade)
        spot(f, y - r + 1, z - r, y + r - 1, z + r, shade)
        spot(f, y - r - 1, z - r + 1, y - r - 1, z + r - 1, rim)
    for x1, x2, z1, z2 in ((-5, -2, -1, 2), (2, 3, 3, 4), (1, 3, -11, -9)):
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                f.body[x, max(y for (p, y, q) in f.body if p == x and q == z), z] = shade
    for y, z1, z2 in ((-3, -14, -11), (-2, -10, -9)):  # it smiles in its sleep
        spot(f, y, z1, y, z2, "#7a4a6a")
    spot(f, -1, -8, 0, -7, "#ffb0c0")
    for i, (y, z) in enumerate(((-5, -10), (-6, -5), (-4, -7), (-5, 0), (-7, -2), (-4, 4), (-5, -3), (-6, -9), (-4, 1))):  # its belly is the night
        spot(f, y, z, y, z, "#ffffff*15" if i > 5 else "#ffe36e*15")
    f.eyes(-1, -12, 3, "#8f86a8")
    for side in (-1, 1):  # half asleep
        xs = [p for (p, y, z) in f.body if y == 1 and z == -10 and (p >= 0) == (side > 0)]
        x = max(xs) if side > 0 else min(xs)
        f.put(min(x, x + side), 1, -13, max(x, x + side), 2, -9, "#b8aed0")
    f.put(-1, 8, -6, 0, 9, -5, shade)  # it blows stars, and the moon rides on them
    f.put(-1, 10, -6, 0, 12, -5, "#8fb8ff~150*13")
    for y in range(-6, 7):
        for z in range(-6, 7):
            if math.hypot(y, z) <= 5.4 and math.hypot(y - 1.6, z - 2.6) > 4.4:
                f.put(-1, 17 + y, -5 + z, 0, 17 + y, -5 + z, "#ffe36e*15")
    for x, y, z in ((3, 13, -10), (-4, 16, 2), (3, 19, 1)):
        f.put(x, y - 1, z, x, y + 1, z, "#ffffff*15")
        f.put(x, y, z - 1, x, y, z + 1, "#ffffff*15")
    f.put(0, 8, 4, 0, 14, 4, STEEL)  # somebody has been here
    f.put(0, 11, 5, 0, 12, 9, "#e0353f")
    f.put(0, 13, 5, 0, 14, 9, "#ffffff")
    wing(f, 8, 6, lambda s: (-4 - 3 * s, -7 + 3 * s, -2 + 2 * s), lambda i, z: "#4a55b0" if i < 5 else "#8f9af0")
    f.put(-3, -2, 9, 2, 2, 13, moon, f.tail)
    f.put(-2, 0, 14, 1, 3, 16, moon, f.tail)
    poly(f, [(0, 14), (4, 16), (10, 20), (12, 23), (6, 22), (0, 20)], moon, f.tail, at=(3, 4), axis="y", mirror=True, step=2)
    both(f, [(x, 5, z) for x, z in ((8, 21), (5, 18))], "#ffe36e*15", f.tail)
    return f


def baczek():
    f = Fish(0)
    red, yellow, blue, white = "#f0444f", "#ffcf3a", "#2f8fe0", "#ffffff"
    # Its head with the knob stands still, the striped half below it turns.
    for y1, y2, r, tone in ((1, 1, 10, yellow), (2, 4, 10, red), (5, 5, 8, white), (6, 6, 6.6, red), (7, 7, 4.4, yellow)):
        lathe(f, 0, 0, y1, y2, lambda t: r, tone)
    f.put(-1, 8, -1, 0, 14, 0, WOOD)
    ball(f, 0, 16, 0, 3, 2, 3, yellow, power=4)
    curl = {(1, k) for k in range(1, 6)} | {(k, 5) for k in range(1, 6)} | {(5, k) for k in range(1, 6)} | {(4, 1), (3, 1), (3, 2), (3, 3)}
    for x, side in ((-9, -1), (8, 1)):  # it is quite dizzy
        for dy in range(7):
            for dz in range(7):
                if dy not in (0, 6) or dz not in (0, 6):
                    f.body[x, 2 + dy, -9 + dz] = f.body[x - side, 2 + dy, -9 + dz] = white
                    f.body[x + side, 2 + dy, -9 + dz] = EYE if (dy, dz) in curl else white
    f.put(-3, 1, -11, 2, 2, -10, "#8a1f2c")
    f.put(-1, 0, -13, 0, 1, -11, "#ff9ec4")  # with its tongue out
    for s in (1, -1):
        poly(f, [(9, 3), (12, 3 + 7 * s), (18, 3 + 9 * s), (16, 3 + 3 * s), (14, 3)], yellow, edge=red, step=2)
    f.put(-1, 2, 9, 0, 4, 11, red)
    wing(f, 9, 5, lambda s: (4 + 4 * s, 0 + s, 5 + s), lambda i, z: yellow if i < 4 else red)
    for y1, y2, r in ((-3, 0, 9), (-7, -4, 6.4), (-11, -8, 3.6)):
        lathe(f, 0, 0, y1, y2, lambda t: r, lambda x, y, z: (blue, white, yellow, white, blue, white, yellow, white)[
            int((math.atan2(z + .5, x + .5) / math.tau * 8 - y1 * .12) % 8)], f.tail)
    f.put(-1, -15, -1, 0, -12, 0, STEEL, f.tail)
    ring(f.tail, -9, -9, 9.4, "#dff8ff~150*10", lambda a: a * 3 % 1 > .7)  # the wind it makes
    ring(f.tail, -13, -13, 6, "#dff8ff~150*10", lambda a: (a * 2 + .3) % 1 > .7)
    return f


def cyklon():
    f = Fish(0)
    skin, belly, dark = "#5f8fc8", "#dff0ff", "#3a5f98"
    c = lambda s, up, side, x, y, z: belly if up < -.25 else dark if y % 4 == 0 else skin
    tube(f, [(1.5, 9, 2.4, 2), (2.5, 5.5, 2.6, 2.2), (.5, 1.5, 4, 3), (.5, -2, 3.8, 3)], c, power=4)
    tube(f, [(3, 11, 3, 2.6), (-2.5, 11, 3, 2.6), (-5, 10.4, 1.7, 1.6), (-10, 8.8, 1.5, 1.4), (-11, 8.6, 2, 1.8)],
         lambda s, up, side, x, y, z: dark if s > .86 else belly if up < -.6 else skin, power=4)
    look(f, 3, 10, -4, 3, "#ffffff")
    both(f, [(4, 13, z) for z in (-5, -4, -3, -2, -1)] + [(4, 14, z) for z in (-2, -1)], dark)  # a wild look
    cloud = "#f4f8ff"
    f.put(-4, 14, -4, 3, 15, 5, "#aab8cc")  # a storm for hair
    for x, y, z, r in ((0, 18, 0, 3), (-3, 17, 3, 2.6), (3, 17, 3, 2.6), (0, 17, 5, 3), (0, 12, 6, 2.4)):
        ball(f, x, y, z, r, r * .9, r, cloud, power=4)
    for x in (-6, 5):  # with lightning in it
        for y1, y2, z in ((14, 16, 3), (12, 13, 4), (11, 11, 2), (11, 11, 3), (8, 10, 2)):
            f.put(x, y1, z, x, y2, z + 1, "#ffe45a*15")
    poly(f, [(3, 6), (9, 8), (8, 3), (10, 0), (4, -2)], cloud, edge=SEA, step=2)
    wing(f, 3, 5, lambda s: (2 + s, 0 + s, 3 + s), lambda i, z: SEA if i == 4 else cloud)
    for i, (y, r) in enumerate(((-6, 9), (-9, 7.4), (-12, 6), (-15, 4.4), (-18, 2.6))):  # from here on it is wind
        ring(f.tail, y, y + 1, r, ("#eafcff~200", "#9fd8f0~180", "#5fb0e0~170")[i % 3], lambda a: (a + i * .27) % 1 > .8,
             1.2 * math.sin(i * 1.7), 1.2 * math.cos(i * 1.7))
    for y1, y2, r in ((-9, -5, 4), (-14, -10, 2.6), (-19, -15, 1.4)):
        lathe(f, 0, 0, y1, y2, lambda t: r, "#9fd8f0~120", f.tail, keep=True)
    f.put(8, -4, 4, 11, -4, 5, WOOD, f.tail)  # what it has picked up on the way
    f.put(-10, -8, -8, -8, -7, -8, "#ff8a3c", f.tail)
    f.put(-7, -9, -8, -7, -6, -8, "#ff8a3c", f.tail)
    f.put(-10, -12, 4, -9, -12, 5, "#6bd05a", f.tail)
    f.put(6, -12, -7, 7, -11, -6, "#e0353f", f.tail)
    return f


def charybda():
    f = Fish(0)
    skin, dark, light, lips, throat = "#2f86c0", "#1c5a90", "#8fe0f0", "#ff8fb0", "#7a1f4f"
    def mouth(x, y, z):  # a wedge that opens to the front, in stairs of two
        k = z // 2 * 2
        return k < 0 and abs(y + .5) < 2 - k * .56
    for y, half in ((-10, 5.4), (-8, 8), (-6, 9.4), (-4, 10.4), (-2, 10.4), (0, 10.4), (2, 10.4), (4, 10.4), (6, 9.4), (8, 8), (10, 5.4)):
        lathe(f, 0, 0, y, y + 1, lambda t: half, light if y < -6 else skin)
    for p in list(f.body):
        if mouth(*p):
            del f.body[p]
    for x, y, z in list(f.body):
        if z < 2 and any(mouth(x, y + d, z) for d in (-1, 1)):
            f.body[x, y, z] = lips
        elif z in (0, 1) and abs(y + .5) < 4:
            f.body[x, y, z] = throat
    for z, x in ((-10, 1), (-10, 4), (-8, 7), (-5, 8), (-2, 9)):  # teeth, teeth, teeth
        half = math.ceil(2 - z // 2 * 2 * .56) - 1
        for s in (0, 1):
            y1, y2 = (half - 2, half) if s else (-half - 1, -half + 1)
            both(f, [(x + d, y, z) for d in (0, 1) for y in range(y1, y2 + 1)], "#ffffff")
    f.put(-3, -5, -9, 2, -3, -1, "#ff5c8a")  # its tongue
    f.put(-3, -7, -14, 2, -5, -10, "#ff5c8a")
    f.put(-3, -10, -16, 2, -6, -15, "#ff5c8a")
    f.put(-1, -4, -14, 0, -4, -10, "#d93f6e")
    f.put(-1, -2, -8, 0, -2, -1, "#d93f6e")
    for x in (-8, 3):  # eyes that look in two directions
        f.put(x, 8, -7, x + 4, 13, -3, "#ffffff")
        f.put(x, 14, -8, x + 4, 14, -3, dark)
    f.put(-6, 9, -8, -5, 10, -8, EYE)
    f.put(5, 11, -8, 6, 12, -8, EYE)
    f.put(-9, 9, -6, -9, 10, -5, EYE)
    f.put(8, 11, -5, 8, 12, -4, EYE)
    ridge(f, 0, [3, 5, 5, 3, 3], SEA)
    solid = set(f.body)
    for i in range(3):  # three arms of water go round it, and a boat that is too late
        for k in range(40):
            s = k / 39
            a, r = i * math.tau / 3 + s * 2.9, 12 + s * 9
            p, q = math.floor(r * math.cos(a) / 2) * 2, math.floor(r * math.sin(a) / 2) * 2
            for dp, dq in ((0, 0), (2, 0), (0, 2), (2, 2)) if s < .5 else ((0, 0),):
                for x, z in ((p + dp + g, q + dq + h) for g in (0, 1) for h in (0, 1)):
                    if (x, -1, z) not in solid and -24 <= x < 24 and -24 <= z < 24:
                        f.tail.setdefault((x, -1, z), FOAM if s > .45 else SEA2)
    f.put(13, 0, -4, 16, 1, 3, WOOD, f.tail)
    f.put(14, 0, -6, 15, 1, 5, WOOD2, f.tail)
    f.put(14, 2, 0, 15, 8, 0, WOOD2, f.tail)
    f.put(12, 4, 1, 17, 7, 1, "#fff6df", f.tail)
    return f


FISH = {"sztabka": sztabka, "skarbonka": skarbonka, "midas": midas, "pirat": pirat, "armata": armata, "korsarz": korsarz,
        "kosmonauta": kosmonauta, "ufo": ufo, "ksiezyc": ksiezyc, "baczek": baczek, "cyklon": cyklon, "charybda": charybda}
