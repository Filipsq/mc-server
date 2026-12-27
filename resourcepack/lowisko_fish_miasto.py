"""Wielkie Łowisko: the 24 animals of Zatopione Miasto: the deep sea, old copper, treasure, ghosts and old gods."""
import math

import lowisko_smooth as smooth
from lowisko import EYE, SHINE, bump
from lowisko_fish import both
from lowisko_fish_kit import look
from lowisko_fish_soft import Soft as Fish
from lowisko_fish_soft import PLATE, add, ball, drum, fan, hump, lathe, limb, loft, poly, ridge, rings, rod, soft, split, spot, strip, tube, wing

COPPER, COPPER2, GREEN, GREEN2, GOLD, GOLD2 = "#c8743c", "#e8a06a", "#4fae94", "#86dcc0", "#ffc93c", "#d9951f"
DEEP, DEEP2, DOT = "#1b2f4f", "#2c4c78", "#5ff5e0*14"


def starybut():
    f = Fish(8)
    leather, dark = "#8a5a36", "#5f3b24"
    f.put(-5, -8, -14, 4, -7, 7, "#2f2622")
    f.put(-5, -9, 1, 4, -9, 7, "#2f2622")
    ball(f, 0, -4, -7, 5, 3.4, 7.4, leather, power=3)
    f.put(-5, -6, -2, 4, -1, 7, leather)
    f.put(-4, 0, -1, 3, 9, 7, leather)
    f.put(-5, 8, -2, 4, 10, 7, dark)
    f.put(-5, -6, -14, 4, -4, -11, dark)
    for y, z in ((-1, -5), (1, -3), (4, -3), (7, -3)):  # laces
        f.put(-3, y, z, 2, y, z + 1, "#f4e8c0")
    both(f, [(4, y, z) for y in (2, 3, 4) for z in (2, 3, 4)], "#d9a03a")  # a patch
    both(f, [(4, y, z) for y, z in ((1, 1), (5, 5), (1, 5), (5, 1))], "#f4e8c0")
    f.put(-3, 11, 0, 2, 13, 5, "#5fc4e0")  # somebody lives in it
    both(f, [(x, y, z) for x in (3,) for y in (12, 13) for z in (0, 1, 2)], "#ffffff")
    both(f, [(3, 12, 0), (3, 13, 0), (3, 12, 1), (4, 12, 0)], EYE)
    f.put(-2, 14, 2, 1, 15, 4, "#5fc4e0")
    f.put(-2, -4, 8, 1, -1, 9, "#5fc4e0", f.tail)  # through the hole in its heel
    fan(f, 10, -2.5, 7, 5.5, "#5fc4e0", "#c9f0fa", strips=3)
    f.put(-6, 3, 5, -5, 9, 5, "#4f9a4a")
    f.put(5, -1, -4, 5, 3, -4, "#4f9a4a")
    return f


def osciak():
    f = Fish(9)
    bone, shade = "#f7f2dc", "#cfc4a0"
    ball(f, 0, 1, -11, 4, 5, 5.6, bone, power=2.7)
    f.put(-3, -5, -16, 2, -4, -7, shade)
    for z in range(-16, -8, 2):
        f.put(-3, -3, z, 2, -3, z, bone)
    f.put(-1, 0, -6, 0, 1, 8, shade)
    for z, high in ((-4, 8), (-1, 7), (2, 6), (5, 4)):
        f.put(-1, -high, z, 0, high, z, bone)
        f.put(-1, high, z + 1, 0, high + 1, z + 1, bone)
        f.put(-1, -high - 1, z + 1, 0, -high, z + 1, bone)
    both(f, [(x, y, z) for x in (3, 4) for y in (1, 2, 3) for z in (-13, -12, -11)], "#2a2433")
    both(f, [(4, 2, -12)], "#8fff7a*15")
    f.put(-1, 0, 9, 0, 1, 12, shade, f.tail)
    for s in (1, -1):
        for far, up in ((21, 9), (19, 5)):
            strip(f, f.tail, (0, .4 * s, 11), (0, up * s, far), 1.7, 1.8 - up * .06, bone)
    return f


def moneciak():
    f = Fish(9)
    drum(f, "x", 0, 0, 0, 9, 1.4, GOLD)
    drum(f, "x", 0, 0, 0, 9.4, 2.4, GOLD2, hole=7.6)
    for x in (-3, 2):  # a crown is stamped on it
        f.put(x, -5, 0, x, -3, 6, GOLD2)
        for z in (0, 3, 6):
            f.put(x, -2, z, x, -1 + (z == 3), z, GOLD2)
    both(f, [(3, y, z) for y, z in ((5, -5), (6, -4), (5, -4), (-6, -3))], "#fff6c0")  # it glitters
    both(f, [(2, -2, z) for z in (-6, -5, -4, -3)] + [(2, -1, -2), (2, -1, -7)], "#8a5210")
    look(f, 3, 1, -5, 2, "#ffffff")
    for s in (1, -1):
        poly(f, [(-1, 8 * s), (3, 13 * s), (7, 12 * s), (6, 7 * s)], GREEN, edge=GREEN2)
    f.put(-1, -2, 9, 0, 1, 10, GREEN, f.tail)
    fan(f, 11, 0, 7, 6, GREEN, GREEN2, notch=.3)
    wing(f, 2, 5, lambda s: (-3 - s, -1 + s, 2 + s), lambda i, z: GREEN)
    return f


def klucznik():
    f = Fish(6)
    drum(f, "x", 0, 0, -11, 8, 1.6, COPPER, hole=3.4)
    for y, z in ((9, -11), (-9, -11), (0, -20)):  # a clover at the end of the key
        drum(f, "x", 0, y, z, 2.6, 1.6, COPPER2)
    ball(f, 0, 0, -11, 1.2, 3.4, 3.4, GREEN, power=4)
    f.eyes(-1, -12, 3, "#ffffff")
    f.put(-2, -2, -3, 1, 1, 5, COPPER)
    f.put(-3, -3, -2, 2, 2, -1, COPPER2)
    f.put(-3, -3, 2, 2, 2, 3, GREEN)
    f.put(-2, -2, 6, 1, 1, 21, COPPER, f.tail)
    f.put(-2, -2, 22, 1, 1, 22, COPPER2, f.tail)
    for z1, z2, low in ((10, 12, -9), (14, 15, -6), (17, 20, -9)):  # its beard opens a door that nobody has found
        f.put(-1, low, z1, 0, -3, z2, COPPER2, f.tail)
    f.put(-1, -7, 13, 0, -6, 13, COPPER2, f.tail)
    f.put(-1, 2, 12, 0, 5, 14, GREEN, f.tail)
    f.put(-1, 2, 15, 0, 3, 17, GREEN, f.tail)
    return f


def kranik():
    f = Fish(9)
    drum(f, "z", 0, 0, 0, 4.4, 8, COPPER)
    for z in (-6, 4):
        drum(f, "z", 0, 0, z, 5.6, 1, GREEN)
    drum(f, "z", 0, 0, -11, 3.6, 3, COPPER2)
    ball(f, 0, 0, -15.5, 3.6, 3.6, 3, COPPER2, power=3)
    drum(f, "y", 0, -5, -15.5, 3.4, 3, COPPER2)
    drum(f, "y", 0, -8.5, -15.5, 4.2, 1, GREEN)
    f.put(-1, -13, -17, 0, -11, -15, "#4fc4ff*11")  # it always drips
    f.put(-1, -18, -17, 0, -16, -15, "#4fc4ff*11")
    drum(f, "y", 0, 6, -1, 1.8, 2.4, COPPER2)
    drum(f, "y", 0, 9.5, -1, 6, 1, "#e0353f", hole=3.6)
    f.put(-5, 9, -2, 4, 9, -1, "#e0353f")
    f.put(-1, 9, -6, 0, 9, 4, "#e0353f")
    f.put(-1, 10, -2, 0, 11, -1, GOLD)
    f.put(-2, -2, 8, 1, 1, 10, GREEN, f.tail)
    fan(f, 11, 0, 8, 7, GREEN, GREEN2, notch=.3)
    wing(f, 4, 5, lambda s: (-2 - s, -2 + s, 2 + s), lambda i, z: GREEN2 if i == 4 else GREEN)
    f.eyes(0, -3, 3, "#ffffff")
    return f


def siekiernik():
    f = Fish(5)
    silver, light, back, white = "#c3d5e6", "#d3e2f0", "#3a4f70", "#ffffff"
    edge = [(-10.6, 2.6), (-10, -2.6), (-7.6, -7.4), (-3.6, -10.8), (.8, -10.8), (4, -6.6), (6.6, .4)]  # a flat body with a belly like an axe
    for i, (a, b) in enumerate(zip(edge, edge[1:])):
        way, long, thick = smooth.one((0, b[1] - a[1], b[0] - a[0])), math.dist(a, b), 5.7 - abs(i - 2.9) * .2
        middle, inward = (0, (a[1] + b[1]) / 2, (a[0] + b[0]) / 2), (0, way[2], -way[1])
        at = lambda deep: tuple(p + q * deep for p, q in zip(middle, inward))
        strip(f, f.body, at((8, 8, 11, 14.6, 10, 8)[i]), at(1.2), long, thick, light if i % 2 else silver)
        strip(f, f.body, tuple(p - q * (long / 2 + .5) for p, q in zip(middle, way)), tuple(p + q * (long / 2 + .5) for p, q in zip(middle, way)), 2.8, 3.4 + i % 2 * .16, white)  # its sharp side
    for z, y, big in ((-7.2, -2.6, 1.9), (-4.6, -5.8, 1.9), (-1.4, -7.2, 1.9), (1.8, -5.6, 1.9), (-4.2, -1.4, 1.1), (-1.4, -2.4, 1.1), (1.4, -1.4, 1.1)):
        add(f, f.body, (2.6, y - big / 2, z), (2.6, y + big / 2, z), big, 1, (1, 0, 0), DOT, PLATE, mirror=True)  # lamps along the blade
    for i, (a, b) in enumerate((((4, -8), (5.4, -3)), ((5.4, -3.2), (3, 7)))):
        strip(f, f.body, (0, *a), (0, *b), 6 + i * .2, 3, back, (0, 1, 0))
    strip(f, f.tail, (0, .4, 2.4), (0, 1, 9), 6.4, 3, silver)
    poly(f, [(-2, 4), (-1, 10), (2, 10), (4, 4)], back, edge=silver)
    fan(f, 7, 1, 8, 6, back, silver, notch=.4)
    f.put(-4, 2, -9, 3, 6, -5, "#ffffff")  # it always looks up
    both(f, [(4, y, z) for y in (4, 5, 6) for z in (-8, -7, -6)], EYE)
    both(f, [(4, 6, -8)], SHINE)
    f.put(-2, -1, -11, 1, 0, -10, "#8a3f5f")
    return f


def smutas():
    f = Fish(9)
    pink, light, dark = "#f0a8b0", "#ffd0d0", "#d9808f"
    ball(f, 0, 0, -2, 8, 7.4, 9, lambda x, y, z: light if y < -4 else pink, power=3)
    ball(f, 0, 0, 7, 5, 4.4, 3, pink, power=3)
    ball(f, 0, -1.5, -12, 2.6, 3.4, 2.6, dark, power=3)  # its nose
    f.put(-2, -6, -13, 1, -5, -11, dark)
    f.put(-5, -6, -11, 4, -5, -10, "#a84f66")  # nobody has told it a joke yet
    both(f, [(5, -7, -10), (5, -8, -9), (6, -7, -9), (6, -8, -8)], "#a84f66")
    f.eyes(1, -8, 2, "#ffffff")
    both(f, [(8, 4, z) for z in (-9, -8, -7, -6)] + [(7, 4, -9), (8, 3, -6)], dark)  # tired eyelids
    both(f, [(8, -1, -7), (8, -3, -7), (8, -4, -7)], "#7fd0ff*9")  # a tear
    f.put(-2, -2, 9, 1, 1, 11, pink, f.tail)
    fan(f, 11, 0, 7, 6, pink, dark)
    wing(f, 7, 5, lambda s: (-3 - 2 * s, -1 + s, 3 + s), lambda i, z: dark if i == 4 else pink)
    hump(f, -2, 5, 3, dark)
    return f


def swietlik():
    f = Fish(6)
    ball(f, 0, 0, -8, 4.4, 4.6, 4.6, DEEP2, power=2.6)
    ball(f, 0, 0, -2, 4, 4.4, 3.4, DEEP, power=2.6)
    ball(f, 0, 0, 2, 4.2, 4.6, 3.6, "#e8ff5a*15", power=2.6)
    f.put(-4, -1, 0, 3, 0, 5, "#b8e02a*13")
    for z in (3,):
        f.put(-4, -4, z, 3, 3, z, "#b8e02a*13")
    f.put(-1, 0, 5, 0, 0, 5, DEEP)
    both(f, [(1, 5, -10), (1, 6, -11), (2, 7, -12), (2, 8, -13)], DEEP2)  # feelers with lamps
    both(f, [(x, y, z) for x in (2, 3) for y in (9, 10) for z in (-15, -14)], "#e8ff5a*15")
    poly(f, [(-4, 4), (-3, 12), (3, 14), (7, 11), (3, 6)], "#b9f0ff~120", at=(2, 2), mirror=True, edge="#dffaff")
    f.put(-1, -1, 6, 0, 0, 8, DEEP2, f.tail)
    fan(f, 8, 0, 6, 5, DEEP2, "#e8ff5a*13")
    f.eyes(0, -11, 3, "#ffffff")
    f.put(-2, -3, -13, 1, -2, -11, "#ff8f9a")
    for z in (-7, -4):
        both(f, [(2, -5, z), (3, -6, z)], DEEP)
    return f


def ogorek():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        return "#9fd05a" if up < -.4 else "#3f8a34" if (x + 9) % 4 == 0 and up > .2 else "#5fae42"
    loft(f, -13, 9, lambda t: 1.2 * math.sin(t * math.pi) - 1, lambda t: 5.6 * bump(t * .92 + .04, .5, .4), lambda t: 5.2 * bump(t * .92 + .04, .5, .4), c, power=2.6)
    for x, y, z in ((3, 4, -6), (-4, 4, -2), (2, 5, 1), (-3, 4, 5), (4, 3, 4), (0, 5, -8), (5, 1, 0), (-6, 1, 2), (5, 0, 6), (-6, 0, -4)):
        f.put(x, y, z, x, y + 1, z, "#d9f08a")  # warts, as on every good cucumber
    for z in (-7, -4, -1, 2, 5):
        both(f, [(2, -7, z), (2, -8, z), (3, -8, z)], "#ff9a7a")
    for a in range(6):  # its mouth is a flower
        y, r = -1 + 4 * math.sin(a * math.pi / 3), 4 * math.cos(a * math.pi / 3)
        f.put(math.floor(r) - 1 + (r > 0), math.floor(y), -17, math.floor(r) + (r > 0), math.floor(y) + 1, -14, "#ff7fa8" if a % 2 else "#ffc2d6")
    f.put(-2, -2, -15, 1, 0, -14, "#8a2f4f")
    f.put(-3, -3, 9, 2, 2, 12, "#5fae42", f.tail)
    f.put(-2, -2, 13, 1, 1, 15, "#3f8a34", f.tail)
    fan(f, 15, 0, 6, 5, "#5fae42", "#d9f08a")
    f.eyes(1, -9, 2, "#ffffff")
    spot(f, -2, -9, -2, -8, "#ff9a7a")
    return f


def polykacz():
    f = Fish(8)
    skin, mouth = "#2a2348", "#a83a6e"
    f.put(-4, 5, -19, 3, 8, -4, skin)  # the upper jaw
    f.put(-3, 9, -17, 2, 9, -6, "#463a72")
    f.put(-3, 4, -18, 2, 4, -4, mouth)
    for i, (z1, z2, y) in enumerate(((-18, -15, -8), (-16, -10, -11), (-12, -4, -12), (-6, 0, -10), (-2, 3, -6))):  # a mouth like a sack
        f.put(-5, y - 1, z1, 4, y, z2, skin)
        f.put(-4, y + 1, z1 + 1, 3, y + 1, z2, mouth)
        for x in (-6, 5):
            f.put(x, y, z1 + (i == 0), x, (-6, -5, -4, -2, 5)[i], z2, "#463a72")
    f.put(-5, -7, -19, 4, -6, -18, skin)
    f.put(-5, -5, 0, 4, 7, 4, skin)
    for x in (-4, -2, 1, 3):
        f.put(x, 3, -19, x, 4, -19, "#ffffff")
        f.put(x, -5, -19, x, -4, -19, "#ffffff")
    tube(f, [(4.4, 1, 4.8, 3.9), (8, 1.2, 3.6, 3.1), (12, 1.6, 2.4, 2.2), (16, 2.6, 1.6, 1.5), (21, 3.6, 1, 1)], lambda s, up, side, x, y, z: "#463a72" if .3 < s < .65 else skin, f.tail, more=0)
    f.put(-2, 2, 20, 1, 5, 22, "#ff6fd0*15", f.tail)  # a light at the end of its tail
    for z in (-15, -11, -7):
        both(f, [(4, 6, z)], DOT)
    f.eyes(6, -18, 2, "#ffe08a")
    return f


def zmijowiec():
    f = Fish(9)
    skin, back = "#2f6a7a", "#1b3a4a"
    loft(f, -10, 9, lambda t: 0, lambda t: 4.6 - 2.4 * t, lambda t: 3.6 - 2 * t, lambda t, up, side, x, y, z: back if up > .3 else "#8fc4c4" if up < -.6 else skin, power=3)
    f.put(-3, 1, -17, 2, 5, -10, skin)
    f.put(-3, 6, -15, 2, 6, -9, back)
    f.put(-3, -7, -18, 2, -5, -8, skin)  # its mouth never closes
    f.put(-2, -4, -16, 1, -4, -9, "#a83a4a")
    f.put(-2, 0, -15, 1, 0, -10, "#a83a4a")
    for z, y1, y2, x in ((-18, -4, 6, 3), (-15, -4, 0, 3), (-13, -4, -1, 3), (-17, -8, 0, 2), (-14, -5, 0, 2), (-12, -3, 0, 2)):
        both(f, [(x, y, z) for y in range(y1, y2 + 1)], "#ffffff")
    for z in range(-7, 9, 3):
        spot(f, -1, z, -1, z, DOT)
    for z in range(-6, 9, 3):
        f.put(-1, min(y for (x, y, b) in f.body if b == z) - 1, z, 0, min(y for (x, y, b) in f.body if b == z) - 1, z, DOT)
    rod(f, [(0, 5, -4), (0, 12, -6), (0, 15, -13)], .5, back)  # a lamp on a long ray
    rod(f, [(-1, 5, -4), (-1, 12, -6), (-1, 15, -13)], .5, back)
    ball(f, 0, 14.5, -15, 1.6, 1.8, 1.8, DOT, power=4)
    for z1, r in ((9, 2), (13, 1)):
        f.put(-r, -r, z1, r - 1, r - 1, z1 + 5, skin, f.tail)
    fan(f, 18, 0, 5, 6, skin, back, notch=.4)
    ridge(f, 4, [2, 3, 3, 2], back)
    ridge(f, 4, [2, 3, 3, 2], back, True)
    f.eyes(3, -14, 2, "#d9ff8a*10")
    return f


def duszek():
    f = Fish(6)
    sheet = "#dffcf4~175"
    lathe(f, 0, -1, -7, 10, lambda t: 7 * min(1, 1.08 - max(0, t - .62) ** 2 * 5.2), sheet)
    for i in range(10):  # the hem of its sheet
        a = i * math.tau / 10
        x, z = round(5.6 * math.cos(a)), round(-1 + 5.6 * math.sin(a))
        f.put(x - 1, -11 if i % 2 else -9, z - 1, x, -8, z, "#b9f0e0~175")
    look(f, 6, 2, -5, 3, None)
    f.put(-2, -3, -9, 1, 0, -8, "#23344a")
    both(f, [(x, y, z) for x in (7, 8, 9) for y in (-1, 0) for z in (-3, -2, -1)] + [(9, 1, z) for z in (-3, -2)], "#b9f0e0~175")
    lathe(f, 0, -1, 10, 10, lambda t: 5.4, GREEN)  # a little helmet: once it was a guard of this town
    lathe(f, 0, -1, 11, 13, lambda t: 4.6 - 2.4 * t, GREEN)
    f.put(-1, 13, -6, 0, 17, 5, "#e0353f")
    f.put(-1, -4, 6, 0, -1, 8, "#b9f0e0~175", f.tail)
    fan(f, 9, -2.5, 8, 6, "#dffcf4~175", "#86dcc0", notch=.35)
    f.put(-9, -7, -4, -8, -3, -3, "#4a5a6e")
    f.put(-10, -11, -5, -7, -8, -2, "#4a5a6e")
    return f


def lodzik():
    f = Fish(-6)
    brown, cream = "#a8502a", "#fff0d9"
    drum(f, "x", 0, 1.5, 3.5, 9.4, 2.4, lambda x, y, z: brown if int((math.atan2(y + .5 - 1.5, z + .5 - 3.5) + 4) / math.tau * 12) % 2 else cream)
    drum(f, "x", 0, 1.5, 3.5, 7.8, 3.6, cream)
    drum(f, "x", 0, 1.5, 3.5, 3.4, 5, brown)
    for k in range(6):  # stripes that wind around the shell
        a, b = k * math.tau / 6, k * math.tau / 6 + .45
        strip(f, f.body, (3.3, 1.5 + 2.6 * math.sin(a), 3.5 + 2.6 * math.cos(a)), (3.3, 1.5 + 7.6 * math.sin(b), 3.5 + 7.6 * math.cos(b)), 2.9, 1.4 - k % 2 * .1, brown, mirror=True)
    f.put(-4, -6, -7, 3, 2, -4, cream)
    f.put(-4, 3, -8, 3, 6, -3, "#d9703a")  # its hood
    f.put(-4, -5, -8, 3, 2, -7, "#ffb58a")
    look(f, 5, -1, -6, 3, "#ffe08a")
    for i, (x, y, long) in enumerate(((-4, 1, 9), (-2, 2, 12), (0, 1, 10), (2, 2, 11), (-3, -1, 12), (-1, -2, 14), (1, -1, 11), (3, -2, 9), (-2, -4, 10), (0, -4, 12), (2, -5, 8))):
        drop = (y + 1) * .35
        rod(f, [(x + .5, y + .5, -7), (x + .5, y + .5 + drop, -8 - long * .6)], .55, "#ffb58a" if i % 2 else "#ff8f6a", f.tail)
        rod(f, [(x + .5, y + .5 + drop, -8 - long * .6), (x + .5, y + .5 + drop * 2.4, -10 - long)], .5, cream, f.tail)
    return f


def amfornik():
    f = Fish(0)
    clay, black = "#d9804a", "#33262a"
    for i, r in enumerate((3.4, 3, 4, 5.4, 6.8, 7.9, 8.6, 8.6, 7.8, 5.8, 3.6, 3.2, 4.8)):  # a jar as the old Greeks made them
        tone = black if i in (0, 5, 8, 12) else clay
        lathe(f, 0, 0, -16 + i * 2, -15 + i * 2, lambda t: r, tone)
    for p in [p for p in f.body if p[1] in (-4, -3, -2, -1) and ((p[0] + 20) // 2 + (p[2] + 20) // 2 + p[1] // 2) % 3 == 0]:
        f.body[p] = "#ffe0b0"
    for z1, z2, y1, y2 in ((-9, -4, 6, 7), (-10, -9, 1, 7), (-9, -7, 0, 1)):  # two handles
        f.put(-1, y1, z1, 0, y2, z2, black)
        f.put(-1, y1, -1 - z2, 0, y2, -1 - z1, black)
    ball(f, 0, 13, 0, 4.4, 4.4, 4.4, "#8a6fe0", f.tail, power=3)  # who is at home?
    look(f, 4, 13, -4, 2, "#ffffff", f.tail)
    f.put(-1, 11, -5, 0, 11, -5, "#3a2a6e", f.tail)
    for x, z, y in ((-6, -2, 4), (5, -2, 2), (-2, -6, 3), (1, 5, 4), (-6, 2, 6), (5, 2, 5)):  # arms over the rim
        f.put(x, y, z, x, 10, z + 1, "#8a6fe0", f.tail)
        f.put(min(x, 0), 10, min(z, 0) if abs(z) > 3 else z, max(x, 0), 10, max(z, 0) if abs(z) > 3 else z + 1, "#8a6fe0", f.tail)
    return f


def butelkowiec():
    f = Fish(9)
    glass = "#7fe0b0~95"
    f.put(-3, -3, -5, 2, 2, 5, "#fff0c9")  # a letter
    f.put(-3, -3, -6, 2, 2, -6, "#e8cf9a")
    for y in (-1, 1):
        both(f, [(2, y, z) for z in (-4, -3, -2, 2, 3, 4)], "#8a6f4a")
    f.put(-4, -1, -1, 3, 0, 0, "#e0353f")  # and its seal
    drum(f, "z", 0, 0, 1, 6.4, 8, glass, keep=True)
    drum(f, "z", 0, 0, -8, 5, 1, glass)
    drum(f, "z", 0, 0, -12, 3, 3, glass)
    drum(f, "z", 0, 0, -14.5, 3.8, .5, "#4fb88a~170")
    drum(f, "z", 0, 0, -17, 2.4, 2, "#c99a5a")
    f.put(-1, -1, 9, 0, 0, 10, "#2f9a72", f.tail)
    fan(f, 10, 0, 8, 7, "#7fe0b0~150", "#2f9a72", notch=.3)
    poly(f, [(-2, 6), (1, 11), (6, 10), (7, 5)], "#7fe0b0~150", edge="#2f9a72")
    wing(f, 6, 5, lambda s: (-1 - 2 * s, -1 + s, 3 + s), lambda i, z: "#2f9a72" if i == 4 else "#7fe0b0~150")
    f.eyes(2, -5, 2, "#ffffff")
    both(f, [(6, -1, z) for z in (-4, -3)], "#ff9ec4")
    return f


def nurek():
    f = Fish(9)
    f.torso(20, 11, 8, .5, lambda t, up, side, x, y, z: "#e8cf9a" if up < -.4 else "#4f7f9a" if z % 5 else "#e8cf9a", .5, .32)
    ball(f, 0, 1, -8, 7.4, 7.4, 7, COPPER, power=2.7)  # a helmet of copper
    drum(f, "z", 0, 0, -1, 7, 1, GREEN)
    for x, s in ((-8, -1), (7, 1)):
        for y in range(-3, 6):
            for z in range(-13, -4):
                r = math.hypot(y - .5, z + 8.5)
                if r <= 4.4:
                    f.body[x, y, z] = GOLD if r > 3 else "#a9f0ff~150*12"
                    if r > 3:
                        f.body[x + s, y, z] = GOLD
        f.put(x - s, -1, -11, x - s, 2, -7, "#ffe9c0*12")
        f.put(x, 0, -11, x, 1, -10, EYE)
    drum(f, "z", 0, 0, -15, 3.4, 1, GOLD)
    f.put(-2, -2, -16, 1, 1, -16, "#a9f0ff*12")
    for y, z in ((8, -8), (9, -8), (10, -7), (11, -6), (12, -6), (13, -5), (14, -4), (15, -4), (16, -3)):  # its hose
        f.put(-1, y, z, 0, y, z + 1, "#c4503a")
    f.put(-2, 6, -10, 1, 8, -7, GOLD)
    for x, y, z, r in ((2, 11, 1, 2), (-3, 15, 3, 1), (1, 19, 0, 2)):
        ball(f, x, y, z, r * .8, r * .8, r * .8, "#dffaff~150", power=4)
    f.put(-4, -7, -1, 3, -5, 4, "#5f6a78")  # weights
    fan(f, 9, 0, 9, 8, GREEN, GREEN2, notch=.3)
    wing(f, 4, 5, lambda s: (-2 - 2 * s, 1 + s, 4 + s), lambda i, z: GREEN2 if i == 4 else GREEN)
    return f


def mimik():
    f = Fish(-2)
    wood, dark = "#8a5a34", "#5f3b22"
    f.put(-7, -8, -7, 6, -1, 8, lambda x, y, z: GREEN if z in (-7, -6, 7, 8) and abs(x + .5) > 4 or y == -8 else dark if y == -4 else wood)
    f.put(-6, -1, -6, 5, -1, 7, "#3a1a2a")
    for i in range(12):  # the lid is wide open
        y, z = i, 8 - (0 if i < 9 else i - 8)
        f.put(-7, y, z, 6, y, z + 2, GREEN if i in (0, 1, 10, 11) else dark if i == 6 else wood)
    f.put(-7, 11, 1, 6, 12, 5, GREEN)
    f.put(-6, 0, 7, 5, 9, 7, "#6e2a4a")
    for z in range(-6, 7, 3):  # teeth
        both(f, [(6, 0, z), (6, 1, z), (6, 0, z + 1)], "#ffffff")
    for x in range(-6, 6, 3):
        f.put(x, 0, -7, x + 1, 1, -7, "#ffffff")
        f.put(x, 2, -7, x, 2, -7, "#ffffff")
        f.put(x, 8, 5, x + 1, 9, 6, "#ffffff")
    f.put(-5, 0, 2, 4, 1, 6, GOLD)  # it lures with gold
    f.put(-3, 2, 3, 2, 2, 6, GOLD)
    f.put(-1, 3, 4, 0, 4, 5, "#ff4f7a*12")
    for x in (-5, 2):
        f.put(x, 3, 3, x + 2, 6, 6, "#ffffff")
        f.put(x + 1, 4, 2, x + 2, 5, 2, EYE)
        f.put(x if x < 0 else x + 2, 4, 3, x if x < 0 else x + 2, 5, 4, EYE)
    f.put(-3, 0, -6, 2, 0, -1, "#ff6f8f", f.tail)  # its tongue
    f.put(-3, -2, -9, 2, 0, -7, "#ff6f8f", f.tail)
    f.put(-3, -7, -11, 2, -2, -9, "#ff6f8f", f.tail)
    f.put(-3, -8, -15, 2, -7, -10, "#ff6f8f", f.tail)
    f.put(-1, -6, -12, 0, 0, -12, "#d9486e", f.tail)
    for z in (-6, 5):
        both(f, [(x, y, z + d) for x in (5, 6) for y in (-10, -9) for d in (0, 1, 2)], GOLD2)
    return f


def gorgona():
    f = Fish(0)
    skin, snake = "#9fd0b0", "#3f8f5a"
    ball(f, 0, 1, 0, 6, 6.4, 6, skin, power=2.7)
    look(f, 6, 1, -4, 2, "#ffd23c*13")
    both(f, [(6, 4, z) for z in (-5, -4, -3, -2)], "#2f6a4a")
    f.put(-2, -3, -7, 1, -2, -6, "#a83a5a")
    both(f, [(0, -4, -7)], "#ffffff")
    drum(f, "y", 0, 6, 0, 6.4, .5, GOLD)
    for i, (x, z, y, bx, bz) in enumerate(((-5, -4, 13, -2, -3), (3, -5, 15, 2, -3), (-4, 1, 17, -3, -2), (3, 0, 14, 3, 3), (-1, -3, 18, 0, -4), (-3, 4, 13, -2, 4),
                                          (1, 4, 17, 1, 4))):  # do not look at her for long
        f.put(x, 5, z, x + 1, y - 4, z + 1, snake if i % 2 else "#5fb06a")
        x2, z2 = x + (1 if bx > 0 else -1), z + (1 if bz > 0 else -1)
        f.put(x2, y - 4, z2, x2 + 1, y - 1, z2 + 1, snake if i % 2 else "#5fb06a")
        f.put(x2, y, z2 + min(0, bz) // 2, x2 + 1, y + 1, z2 + 1 + max(0, bz) // 2, "#8fd87a")
        tip = z2 + min(0, bz) // 2 if bz < 0 else z2 + 1 + bz // 2
        f.put(x2, y + 1, tip, x2 + 1, y + 1, tip, "#ff4f5a*12")
    lathe(f, 0, 0, -7, -6, lambda t: 5, GOLD2, f.tail)
    for i in range(8):
        a = (i + .5) * math.pi / 4
        x, z = math.floor(4.4 * math.cos(a)), math.floor(4.4 * math.sin(a))
        long = 6 + (i * 5) % 5
        f.put(x, -8 - long, z, x + 1, -8, z + 1, skin if i % 2 else GREEN, f.tail)
        f.put(x + (1 if x > 0 else -1), -11 - long, z, x + 1 + (1 if x > 0 else -1), -9 - long, z + 1, DOT if i % 2 else GREEN2, f.tail)
    return f


def nakrecana():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        if z in (-6, 2): return GOLD2
        return GREEN if up < -.45 else COPPER if up < .4 else COPPER2
    f.torso(22, 14, 9, .42, c, .5, .3)
    for x in (-6, 5):  # a wheel that turns inside
        drum(f, "x", x + .5, 0, 2, 3.6, .5, GOLD, hole=1.4)
        f.put(x, -5, 1, x, 4, 2, GOLD)
        f.put(x, -1, -3, x, 0, 6, GOLD)
        f.put(x, -1, 1, x, 0, 2, "#5f2f1a")
        for y, z in ((3, -2), (3, 5), (-4, -2), (-4, 5)):
            f.put(x, y, z, x, y, z, GOLD)
    f.put(-1, 7, 0, 0, 11, 1, GOLD2)  # somebody has to wind it up
    drum(f, "x", 0, 14, -2.5, 3.4, 1, GOLD, hole=1.4)
    drum(f, "x", 0, 14, 3.5, 3.4, 1, GOLD, hole=1.4)
    f.put(-1, 12, -1, 0, 15, 2, GOLD)
    ridge(f, -8, [2, 3, 3], COPPER)
    f.put(-2, -3, -12, 1, -1, -11, COPPER2)
    f.put(-1, -2, -12, 0, -2, -12, "#5f2f1a")
    f.put(-1, -2, 9, 0, 1, 11, GOLD2, f.tail)
    for s in (1, -1):
        poly(f, [(10, 1 * s), (15, 9 * s), (20, 10 * s), (17, 4 * s), (14, 0)], COPPER, f.tail, edge=GREEN2)
    wing(f, 4, 6, lambda s: (-3 - 2 * s, -4 + s, 1 + s), lambda i, z: GREEN2 if i == 5 else GREEN)
    f.eyes(2, -8, 2, "#fff6c0*12")
    return f


def gladiator():
    f = Fish(5)
    red, light = "#c4303a", "#e8584a"
    tube(f, [(-11, 2, 3.4, 3), (-6, 1, 4.4, 4), (0, 1, 4.2, 3.8), (5, 0, 3.4, 3.2), (10, -2, 2.8, 2.8), (14, -5, 2.4, 2.4)],
         lambda s, up, side, x, y, z: "#ffb08a" if up < -.5 else light if z > 1 and z % 3 == 0 else red, power=4)
    ball(f, 0, 5, -10, 4.6, 4, 4.4, GREEN, power=4, where=lambda x, y, z: y > 2)  # the helmet of an arena
    f.put(-5, 3, -15, 4, 3, -6, GOLD)
    f.put(-5, -1, -8, -5, 3, -7, GREEN)
    f.put(4, -1, -8, 4, 3, -7, GREEN)
    f.put(-1, 9, -14, 0, 12, -4, "#e8323c")
    f.put(-1, 7, -5, 0, 11, -2, "#e8323c")
    f.put(-1, 13, -12, 0, 13, -7, "#ff7a5a")
    f.put(5, 0, -10, 6, 1, -6, red)  # a trident in one claw
    f.put(6, 0, -14, 8, 2, -10, light)
    f.put(7, -9, -12, 7, 14, -12, "#a8733a")
    f.put(7, 14, -15, 7, 14, -9, GOLD)
    for z in (-15, -12, -9):
        f.put(7, 15, z, 7, 19, z, GOLD)
    f.put(-7, 0, -10, -6, 1, -6, red)  # and a shield on the other
    drum(f, "x", -9, -1, -9, 7, 1, GREEN)
    drum(f, "x", -10.5, -1, -9, 5, .5, GOLD)
    drum(f, "x", -11.5, -1, -9, 2.6, .5, "#e8323c")
    for i, z in enumerate((-4, -1, 2)):
        both(f, [(4, 0, z), (5, 0, z), (6, 0, z + i - 1), (7, -1, z + i - 1)] + [(7, y, z + i - 1) for y in range(-7, -1)], light)
    for x in (-3, 2):
        f.put(x, 1, -15, x, 2, -14, EYE)
    rod(f, [(2, 1, -14), (3, 4, -20), (4, 10, -23)], .5, light, mirror=True)
    split(f)
    for i, turn in enumerate((-1, -.5, 0, .5, 1)):
        strip(f, f.tail, (.6 * turn, -4.6, 12.4), (6.6 * math.sin(turn), -9, 13 + 7 * math.cos(turn)), 2.7, 1.6 - abs(turn) * .3, light if i % 2 else red, (0, 1, 0), tip="#ffb08a")
    return f


def krakenek():
    f = Fish(0)
    skin, belly = "#7a4fc0", "#d9b0ff"
    ball(f, 0, -8, 1, 6.6, 6, 7, lambda x, y, z: "#5f3aa0" if y > -5 else skin, power=3)
    ball(f, 0, -5, 7, 5, 4.6, 4.4, "#5f3aa0", power=3)
    f.eyes(-9, -4, 3, "#ffe36e")
    f.put(-2, -13, -7, 1, -12, -6, "#3a1f6e")
    for s in (1, -1):  # it only wants to play with the ship
        for path in (((4, -10, -4), (9, -9, -9), (10, -2, -11), (7, 3, -9), (4, 5, -7)), ((6, -9, 2), (11, -7, 3), (12, 0, 3), (8, 5, 2), (5, 6, 1)),
                     ((4, -9, 7), (8, -8, 13), (9, 0, 14), (6, 4, 11), (4, 5, 9))):
            limb(f, [(s * x - (s < 0), y, z) for x, y, z in path], lambda t: belly if t > .75 else skin)
        limb(f, [(s * 3 - (s < 0), -12, -5), (s * 5 - (s < 0), -14, -10), (s * 4 - (s < 0), -12, -14)], skin)
    wood, dark = "#a86f3f", "#6e4526"
    for y, z1, z2, w in ((4, -8, 8, 2), (5, -10, 9, 3), (6, -11, 10, 4), (7, -12, 11, 4)):
        f.put(-w, y, z1, w - 1, y, z2, dark if y == 6 else wood, f.tail)
    f.put(-4, 8, 6, 3, 10, 11, wood, f.tail)
    f.put(-4, 9, 8, 3, 9, 9, "#ffe36e*14", f.tail)
    f.put(-1, 8, -17, 0, 9, -11, dark, f.tail)
    for z, top in ((-6, 19), (2, 22)):
        f.put(-1, 8, z, 0, top, z, dark, f.tail)
        f.put(-4, 11, z - 2, 3, top - 5, z - 1, "#fff6df", f.tail)
        f.put(-3, top - 4, z - 2, 2, top - 1, z - 1, "#ffe0b8", f.tail)
    f.put(-1, 21, 3, 0, 22, 7, "#e8323c", f.tail)
    return f


def kapitan():
    f = Fish(9)
    ghost, bone = "#5fe0c8~105", "#f0fff8"
    f.put(-1, 0, -4, 0, 1, 8, bone)
    for z, high in ((-2, 5), (1, 5), (4, 4)):
        f.put(-1, -high, z, 0, high, z, bone)
    ball(f, 0, 0, -8, 4.6, 5.4, 5, bone, power=2.7)
    size = lambda t: max(bump(t, .42, .5), .3 if t > .42 else 0)
    loft(f, -13, 8, lambda t: 0, lambda t: 7.4 * size(t), lambda t: 6 * size(t), ghost, power=2.6)
    look(f, 6, 0, -9, 2, "#b8ffe8*14")
    both(f, [(5, 0, -8), (5, 1, -8)], "#2a2433")
    f.put(-7, -1, -11, -7, 2, -7, "#2a2433")  # an eyepatch
    f.put(-7, 3, -6, -6, 3, -3, "#2a2433")
    f.put(-6, 5, -12, 5, 6, -1, "#33304a")  # and the hat of a captain
    f.put(-8, 6, -13, 7, 8, -11, "#33304a")
    f.put(-8, 6, -2, 7, 8, 0, "#33304a")
    f.put(-4, 7, -10, 3, 11, -3, "#33304a")
    f.put(-8, 8, -13, 7, 8, -13, GOLD)
    f.put(-8, 8, 0, 7, 8, 0, GOLD)
    f.put(-2, 8, -14, 1, 10, -14, bone)
    f.put(-1, 9, -15, 0, 9, -15, "#ff4f5a*12")
    for z, high in ((-3, 17), (-1, 19), (1, 16)):  # with a feather
        f.put(-1, 9, z, 0, high, z + 1, "#e8323c" if z else "#ff7a6a")
    for i, x in enumerate((-3, -1, 1)):  # its beard glows
        f.put(x, -10 - i % 2 * 2, -12, x + 1, -4, -10, "#7dffd9*13")
    f.put(6, -4, 0, 9, -3, 1, "#33304a")  # one fin is a hook
    f.put(9, -8, 0, 9, -4, 1, "#c9d6e6")
    f.put(7, -9, 0, 9, -9, 1, "#c9d6e6")
    f.put(7, -8, 0, 7, -8, 1, "#c9d6e6")
    f.put(-10, -4, 0, -7, -3, 1, "#33304a")  # the other one carries a lamp
    f.put(-10, -9, -1, -8, -6, 1, "#ffe36e*15")
    f.put(-10, -5, -1, -8, -5, 1, GOLD2)
    f.put(-10, -10, -1, -8, -10, 1, GOLD2)
    poly(f, [(3, 4), (6, 12), (9, 9), (11, 11), (9, 3)], "#5fe0c8~150")
    f.put(-1, -1, 9, 0, 1, 11, bone, f.tail)
    for shape in ([(9, 2), (15, 11), (18, 9), (22, 12), (19, 4), (15, 0)], [(9, -1), (15, 0), (19, -4), (22, -11), (17, -8), (14, -10)]):
        poly(f, shape, "#5fe0c8~140", f.tail, edge="#b8ffe8", step=2)
    return f


def posejdon():
    f = Fish(10)
    size = lambda t: max(bump(round(t * 12) / 12, .4, .45), .3 if t > .4 else 0)
    def c(t, up, side, x, y, z):
        return "#ffe3b8" if up < -.5 or z < -8 and y < 3 else "#2f7a72" if up > .7 else GREEN2 if int(t * 8) % 2 else GREEN
    loft(f, -14, 10, lambda t: 0, lambda t: 8 * size(t), lambda t: 6.4 * size(t), c, power=3)
    split(f)
    f.put(-5, 6, -12, 4, 8, -4, GOLD)  # his crown
    for z in (-12, -8, -4):
        both(f, [(4, y, z) for y in (9, 10, 11)] + [(4, 9, z + 1)], GOLD)
        f.put(-1, 9, z, 0, 13 if z == -8 else 11, z, GOLD)
    both(f, [(5, 7, -10), (5, 7, -6)], "#ff4f7a*13")
    f.put(-1, 7, -13, 0, 8, -13, "#5ff5e0*15")
    beard, light = "#f4fbff", "#c9e4ee"
    for i, (x, z, low) in enumerate(((-6, -10, -9), (-5, -13, -12), (-3, -15, -15), (-1, -16, -17), (1, -15, -15), (3, -13, -12), (4, -10, -9))):  # his beard flows in the current
        f.put(x, low, z, x + 1, -2, z + 2, beard if i % 2 else light)
        f.put(x, low - 1, z + 2, x + 1, low + 2, z + 5, beard if i % 2 else light)
    f.put(-4, -1, -16, 3, 0, -13, beard)
    f.put(-2, 0, -17, 1, 2, -14, "#f0b890")
    both(f, [(x, 4, z) for x in (4, 5) for z in (-13, -12, -11, -10)], beard)
    f.eyes(1, -11, 2, "#ffffff")
    for x in (-10, 9):  # a trident on each side, so that everybody sees it
        f.put(x, -16, -2, x, 13, -2, GOLD2)
        f.put(x, 13, -7, x, 14, 3, GOLD)
        for z in (-7, -2, 3):
            f.put(x, 15, z, x, 20 if z == -2 else 18, z, GOLD)
        f.put(x, 21, -2, x, 21, -2, "#5ff5e0*15")
        f.put(x, 10, -3, x, 11, -1, "#5ff5e0*13")
    both(f, [(x, y, z) for x in (6, 7, 8) for y in (-3, -2) for z in (-3, -2, -1)], "#2f7a72")
    poly(f, [(-3, 7), (0, 15), (4, 12), (6, 16), (9, 10), (10, 4)], "#8a5fd6", edge=GOLD, step=2)
    fan(f, 11, 0, 11, 12, GREEN, GOLD, notch=.35)
    both(f, [(3, y, 6) for y in range(-3, 4)], GOLD)
    return f


def atlantyda():
    f = Fish(12)
    size = lambda t: max(bump(round(t * 13) / 13, .36, .42), .28 if t > .36 else 0)
    def c(t, up, side, x, y, z):
        if y < -8: return "#cfe4f0"
        if y == -5 and z % 7 == 0 and side > .5: return DOT
        return DEEP2 if y > -6 else "#3f6a9a"
    loft(f, -21, 12, lambda t: -6, lambda t: 6.8 * size(t), lambda t: 8.4 * size(t), c, power=4)
    split(f)
    ball(f, 0, -.5, -2, 8.4, 1.4, 10.4, "#e8d9a0", power=6)  # the ground of a whole town
    marble, roof = "#fff6df", GOLD
    f.put(-3, 1, -4, 2, 2, 2, marble)  # a temple
    for x in (-3, 2):
        for z in (-4, -2, 0, 2):
            f.put(x, 3, z, x, 6, z, marble)
    f.put(-2, 3, -3, 1, 6, 1, "#5ff5e0*13")
    f.put(-4, 7, -5, 3, 7, 3, marble)
    f.put(-3, 8, -4, 2, 8, 2, roof)
    f.put(-2, 9, -3, 1, 9, 1, roof)
    f.put(-1, 10, -2, 0, 14, 0, marble)
    f.put(-1, 15, -2, 0, 17, 0, "#ff86dc*15")
    for x, z, high, tone in ((-6, -8, 7, GREEN), (4, -8, 5, roof), (-1, -10, 4, roof), (-6, 5, 6, roof), (4, 4, 8, GREEN)):  # towers with lights in their windows
        f.put(x, 1, z, x + 1, high, z + 2, marble)
        f.put(x, high + 1, z, x + 1, high + 1, z + 2, tone)
        f.put(x, high + 2, z + 1, x + 1, high + 2, z + 1, tone)
        f.put(x, high - 2, z + 1, x + 1, high - 1, z + 1, "#ffe36e*15")
    dome = "#a9f0ff~62"
    rings(f, [((0, y, -2), (1, 0, 0), (0, 0, 1), 8.8 * k, 11.6 * k, y / 13) for y, k in ((.9, 1), (5, .97), (8, .86), (10.6, .66), (12.6, .36))], dome, power=2.6, caps=(False, True))
    wing(f, 7, 9, lambda s: (-9 - 4 * s, -9 + 4 * s, -3 + 6 * s), lambda i, z: "#3f6a9a" if i < 8 else DOT)
    f.eyes(-6, -16, 2, "#ffe36e*13")
    f.put(-6, -10, -21, 5, -10, -13, DEEP)
    # The tail of a whale: it bends up behind the town.
    tube(f, [(12, -6, 3, 3.4), (15.5, -5, 2.5, 2.8), (18, -1.5, 2, 2.2), (19, 2.4, 1.5, 1.6)], lambda t, up, side, x, y, z: DEEP2, f.tail)
    for i, (x, y, z) in enumerate(((5, 4, 18.6), (8.6, 5.4, 19.6), (9.8, 7, 20.6))):
        strip(f, f.tail, (.2, 2 + i * .5, 17.6 + i * .7), (x, y, z), 2.7, 1.5 - i * .15, "#3f6a9a" if i % 2 else DEEP2, (0, 1, -.45), mirror=True, tip=DOT if i == 2 else None)
    return f


FISH = soft({"starybut": starybut, "osciak": osciak, "moneciak": moneciak, "klucznik": klucznik, "kranik": kranik,
        "siekiernik": siekiernik, "smutas": smutas, "swietlik": swietlik, "ogorek": ogorek, "polykacz": polykacz,
        "zmijowiec": zmijowiec, "duszek": duszek, "lodzik": lodzik, "amfornik": amfornik, "butelkowiec": butelkowiec,
        "nurek": nurek, "mimik": mimik, "gorgona": gorgona, "nakrecana": nakrecana, "gladiator": gladiator,
        "krakenek": krakenek, "kapitan": kapitan, "posejdon": posejdon, "atlantyda": atlantyda})
