"""Wielkie Łowisko: the 24 animals of Wulkaniczna Grota: black rock with glowing cracks, embers, smoke and fire."""
import math

import lowisko_smooth as smooth
from lowisko import EYE, SHINE
from lowisko_fish import both, rays
from lowisko_fish_kit import look
from lowisko_fish_soft import Soft as Fish
from lowisko_fish_soft import ball, drum, eye, fan, lathe, poly, ridge, rings, rod, soft, spot, strip, tube, vein, wing
from lowisko_giants import curve

ROCK, ROCK2, SOOT = "#3b3340", "#54495a", "#241f29"
LAVA, FIRE, HOT = "#ff5a1f*15", "#ffa02e*15", "#ffe67a*15"


def flame(f, z, y, high, part=None, lean=0, wide=2):
    """A flame that stands at (z, y) and leans to the back."""
    rows = ((0, wide, LAVA), (.34, wide * .75, FIRE), (.7, wide * .4, HOT))
    for i in range(high):
        s = i / high
        r, colour = next((w, c) for a, w, c in reversed(rows) if s >= a)
        r, back = max(1, round(r)), round(lean * s)
        ball(f, 0, y + i + .5, z + back, r, .5, r, colour, part, power=6)


def wegielek():
    f = Fish(7)
    ball(f, 0, 0, 0, 6.4, 6.6, 7.6, lambda x, y, z: ROCK2 if y > 0 or z < -5 else ROCK, power=3.4)
    for points, tone in ((((3.6, 1.4), (3.2, 4), (1, 5.4)), FIRE), (((3.6, 1.4), (.6, 2.2)), LAVA), (((1, 5.4), (-1.4, 4.6), (-3.4, 5.6)), LAVA),
                         (((-2.6, -5.6), (-4.4, -3), (-3.6, 0), (-5, 2.4)), LAVA), (((-3.6, 0), (-1.6, 1.6)), FIRE)):  # cracks that glow
        vein(f, points, tone, 1.1)
    flame(f, 1, 6, 6, wide=3, lean=2)
    f.put(-3, -4, -9, 2, -3, -8, FIRE)  # it grins
    f.put(-2, -3, -9, -2, -3, -9, ROCK)
    f.put(1, -3, -9, 1, -3, -9, ROCK)
    f.put(-1, -1, 7, 0, 0, 8, ROCK2, f.tail)
    fan(f, 8, 0, 6, 5, LAVA, HOT)
    wing(f, 6, 4, lambda s: (-1 - s, -2 + s, 2 + s), lambda i, z: FIRE if i == 3 else LAVA)
    f.eyes(1, -6, 3, "#ffe67a")
    return f


def papryczka():
    f = Fish(9)
    tube(f, [(-17, 3, 1, 1), (-13, 1, 2, 1.8), (-7, -.5, 3.6, 3), (-1, 0, 5, 4.2), (5, .5, 5.4, 4.6), (8, .5, 4.4, 3.8)],
         lambda s, up, side, x, y, z: "#ff7a5a" if up > .5 and z % 5 else "#b8141f" if up < -.6 else "#e8202a", power=3)
    for z, y in ((8, 0), (9, 0)):
        ball(f, 0, .5, z + .5, 4.6 - (z - 8), 5 - (z - 8), .5, "#3fae4a", f.tail if z > 8 else None, power=3)
    rod(f, [(0, 1, 10), (0, 3, 14), (0, 6, 17)], 1, "#2f8a3f", f.tail)
    for s in (1, -1):
        poly(f, [(9, 2 * s), (13, 9 * s), (18, 10 * s), (15, 5 * s), (11, 0)], "#3fae4a", f.tail, edge="#7fdc5a")
    for i, (r, tone) in enumerate(((1, LAVA), (2, FIRE), (2, HOT), (1, HOT))):  # it is that hot
        f.put(-r, 3 - r, -19 - i, r - 1, 2 + r, -19 - i, tone)
    f.side_fins(-1, -3, 4, "#3fae4a", 3)
    f.eyes(1, -6, 2, "#ffffff")
    return f


def zapalka():
    f = Fish(14)
    f.put(-2, -2, -8, 1, 1, 13, lambda x, y, z: "#c99a5a" if y == -2 or (z + y) % 9 == 0 else "#ecc78a")
    ball(f, 0, 0, -11, 3.6, 3.8, 4.6, "#c4202a", power=3)
    flame(f, -11, 3, 10, wide=3, lean=5)
    f.put(-1, -2, -17, 0, -1, -16, "#ffb03a")
    f.put(-2, -2, 14, 1, 1, 15, "#c99a5a", f.tail)
    fan(f, 16, 0, 7, 6, "#ecc78a", "#c99a5a", notch=.3)
    poly(f, [(0, 1), (3, 6), (8, 6), (9, 1)], "#c4202a", edge="#ffb03a")
    f.side_fins(-1, -4, 4, "#c4202a", 3)
    f.eyes(-1, -13, 2, "#ffffff")
    return f


def grzanka():
    f = Fish(8)
    crust = "#8a4a1f"
    f.put(-3, -8, -8, 2, 4, 7, crust)
    f.put(-3, 5, -9, 2, 8, 8, crust)
    f.put(-3, 9, -7, 2, 9, 6, crust)
    for x in (-4, 3):
        f.put(x, -6, -6, x, 7, 5, "#f6cf8a")
    for y, z in ((-3, -3), (-.5, -.5), (2, 2)):  # from the grill
        for side in (1, -1):
            strip(f, f.body, (3.55 * side, y - 2.6, z + 2.6), (3.55 * side, y + 3, z - 3), 1.2, 1.2, "#c98a45")
    for x in (-5, 4):  # butter that melts
        f.put(x, 2, 0, x, 6, 4, "#ffe45a")
        f.put(x, -2, 1, x, 1, 1, "#ffe45a")
        f.put(x, 0, 3, x, 1, 3, "#ffe45a")
    for z in (-3, 3):  # steam
        f.put(-1, 10, z, 0, 12, z, "#ffffff~120")
        f.put(-1, 13, z + 1, 0, 15, z + 1, "#ffffff~90")
    f.put(-1, -2, 8, 0, 1, 9, "#8a4a1f", f.tail)
    fan(f, 9, 0, 7, 6, "#f6cf8a", "#8a4a1f")
    wing(f, 2, 5, lambda s: (-4 - s, -3 + s, 1 + s), lambda i, z: "#8a4a1f")
    f.eyes(1, -6, 2, "#ffffff")
    f.put(-2, -3, -9, 1, -2, -8, "#c94a3a")
    return f


def iskierka():
    f = Fish(4)
    ball(f, 0, 0, -3, 3.6, 4, 4, HOT, power=2.4)
    for i in range(1, 8):  # its rays, every second one longer; behind it is the tail
        y, z = math.sin(math.radians(45 * i)), math.cos(math.radians(45 * i))
        ray = lambda far: (0, y * far, z * far - 2.6)
        if i % 2:
            strip(f, f.body, ray(2.6), ray(7.4), 1.7, 1.7, FIRE)
        else:
            strip(f, f.body, ray(3), ray(8.6 if i != 4 else 6.4), 2.6, 2.2, FIRE)
            strip(f, f.body, ray(6), ray(11 if i != 4 else 8.4), 1.5, 1.5, LAVA)
    strip(f, f.body, (3, 0, -1), (7, 0, -.6), 2, 2, FIRE, (0, 1, 0), True)
    f.put(-2, -2, 1, 1, 1, 3, FIRE)
    f.put(-2, -2, 4, 1, 1, 6, FIRE, f.tail)
    for x, y, z, r, tone in ((-1, 1, 8, 2, LAVA), (-2, -3, 10, 1, FIRE), (0, 2, 13, 1, LAVA), (-1, -1, 15, 1, HOT), (0, 4, 17, 0, LAVA), (-2, 0, 19, 0, FIRE)):
        f.put(x, y, z, x + r, y + r, z + r, tone, f.tail)  # sparks that fly behind it
    f.eyes(0, -6, 2, "#ffffff")
    return f


def swieczka():
    f = Fish(8)
    f.torso(18, 12, 9, .42, lambda t, up, side, x, y, z: "#fff3d6" if up > -.5 else "#e8cf9f", .5, .3)
    ball(f, 0, 5.5, 0, 6, .6, 6, "#e0a52e", power=2.6)  # a candlestick
    f.put(-3, 6, -3, 2, 14, 2, "#fffaf0")
    for x, z, y in ((-4, -2, 9), (3, 1, 8), (-1, -4, 10), (1, 3, 11), (3, -2, 11)):  # wax that ran down
        f.put(x, y, z, x, 13, z, "#fff3d6")
    f.put(-1, 15, -1, 0, 15, 0, SOOT)
    flame(f, 0, 16, 7, wide=2)
    for z in (-5, -2, 2, 5):
        base = min(y for (x, y, b) in f.body if b == z)
        both(f, [(1, base - 1, z), (1, base - 2, z)], "#fff3d6")
    f.put(-1, 3, 7, 0, 4, 8, "#e0a52e")
    fan(f, 8, 0, 7, 6, "#e0a52e", "#ffe08a")
    f.side_fins(-1, -4, 4, "#e0a52e", 3)
    f.eyes(0, -7, 2, "#ff9a3c")
    f.put(-1, -2, -10, 0, -2, -9, "#c4503a")
    return f


def smierdziuszek():
    f = Fish(8)
    def c(t, up, side, x, y, z):
        return "#e8f08a" if up < -.4 else "#8fae2a" if up > .4 or (z + 20) % 5 == 0 else "#b9d13a"
    f.torso(18, 13, 10, .42, c, .45, .28)
    for x, y, z, r in ((-4, 8, 1, 3), (0, 12, 5, 3), (-3, 16, 8, 2), (2, 9, 8, 2), (1, 18, 4, 1)):  # better not to smell it
        ball(f, x + r / 2, y + r / 2, z + r / 2, r * .8, r * .8, r * .8, "#c9f04a~105", power=3)
    f.put(-1, 0, -12, 0, 1, -10, "#8fae2a")
    f.put(-3, -2, -14, 2, 0, -12, "#e8b46a")  # a clothes-peg on its own nose
    f.put(-1, -2, -14, 0, 3, -13, "#c98a45")
    f.put(-4, 2, -13, 3, 2, -12, "#aab8c4")
    ridge(f, -3, [2, 3, 3, 2, 3, 3, 2, 1], rays("#8fae2a", "#e8f08a"))
    f.side_fins(-2, -4, 4, "#8fae2a", 3)
    f.fork(7, 6, rays("#8fae2a", "#b9d13a", 1), .4)
    f.eyes(2, -8, 2, "#ffffff")
    spot(f, 5, -8, 5, -6, "#5f7a1a")
    spot(f, -2, -7, -1, -6, "#6fae4a")
    return f


def petarda():
    f = Fish(9)
    def c(x, y, z):
        return "#ffd23c" if z in (-6, 7) else "#ffffff" if -1 <= z <= 2 else "#e8202a"
    drum(f, "z", 0, 0, 0, 5.4, 8.6, c)
    rings(f, [((0, 0, z), (1, 0, 0), (0, 1, 0), r, r, 0) for z, r in ((-14, 1.3), (-12.8, 2.3), (-10.8, 3.9), (-8.4, 5.3))], "#2f5fd0", power=2, sides=12)  # its nose
    f.put(-1, -1, -15, 0, 0, -14, "#ffd23c")
    for x in (-6, 5):
        for dy, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            f.put(x, dy - 1, 1 + dz, x, dy, 1 + dz, "#ffd23c")
    f.put(-1, -8, -3, 0, -6, 20, "#c99a5a")  # it is still on its stick
    for s in (1, -1):
        poly(f, [(4, 5 * s), (9, 10 * s), (11, 10 * s), (8, 4 * s)], "#2f5fd0", edge="#ffd23c")
    wing(f, 5, 5, lambda s: (0, 3 + 4 * s, 8 + 2 * s), lambda i, z: "#2f5fd0")
    rod(f, [(0, 0, 9), (0, 2, 12), (0, -1, 15), (0, 1, 18)], .9, "#f0e6d0", f.tail)
    ball(f, 0, 1, 19.5, 2, 2, 2, HOT, f.tail, power=3)
    for y, z in ((5, 21), (-3, 21), (4, 17), (-2, 18), (1, 23)):
        f.put(-1, y, z, 0, y, z, FIRE, f.tail)
    f.eyes(0, -5, 3, "#ffffff")
    return f


def dymek():
    f = Fish(7)
    for x, y, z, r, tone in ((0, -1, 0, 6.2, "#b4adbc"), (0, 4, -3, 4.8, "#d6d0dc"), (0, 4.2, 3.4, 4.8, "#c6bfcd"), (0, -2, -6, 4.6, "#d6d0dc"),
                             (0, -3, 5, 4.2, "#a49cae")):
        ball(f, x, y, z, r, r * .9, r, tone, power=3)
    f.put(-3, -8, -4, 2, -7, 4, FIRE)  # there is no smoke without fire
    f.put(-2, -9, -2, 1, -9, 2, LAVA)
    for x, y, z, r in ((-2, -1, 8, 4), (-2, 2, 12, 3), (-1, 5, 16, 2), (0, 8, 19, 1)):
        ball(f, x + r / 2, y + r / 2, z + r / 2, r * .75, r * .75, r * .75, "#c6bfcd~150", f.tail, power=3)
    both(f, [(x, y, z) for x in (5, 6) for y in (-3, -2) for z in (-3, -2, -1)], "#d6d0dc")
    f.eyes(-1, -9, 2, "#ffffff")
    f.put(-1, -4, -11, 0, -4, -10, "#7a5f8a")
    return f


def salamandra():
    f = Fish(5)
    line = lambda z: 2.2 * math.sin((z + 14) * .26)
    def body(part, marks, wide, high):
        def tone(t, up, side, x, y, z):
            return "#ffc93c" if up < -.6 else FIRE if (math.floor(z / 2.6) * 3 + (2 if up > .8 else x > line(z))) % 4 == 0 else SOOT
        rings(f, [((line(z), high(z) / 2, z), (1, 0, 0), (0, 1, 0), wide(z), high(z) / 2, i / len(marks)) for i, z in enumerate(marks)], tone, part, 2.6, 8)
    body(f.body, [-20, -18.4, -15.6, -12.6, -10, -7.4, -4.8, -2.2, .4, 3, 6], lambda z: curve([(-20, 2), (-18, 3.2), (-14, 4.4), (-10, 3.2), (-3, 4.6), (6, 3.4)], z),
         lambda z: curve([(-20, 2.4), (-15, 4.4), (-10, 3.6), (-3, 4.6), (6, 3.6)], z))
    body(f.tail, [4.6, 7.2, 9.8, 12.4, 15, 17.6, 20.2, 23], lambda z: 3.5 - 2.7 * (z - 4.6) / 18.4, lambda z: 3.7 - 2.4 * (z - 4.6) / 18.4)
    for z, turn in ((-8, -3), (3, 3)):  # four feet with fingers
        rod(f, [(3, 1.8, z + 1), (8.4, 1.6, z + 1), (9.6, .9, z + 1 + turn)], 1, SOOT, mirror=True)
        for d in (-1.6, 0, 1.6):
            strip(f, f.body, (9, .7, z + 1 + turn), (11.6, .6, z + 1 + turn * 1.3 + d), .9, .9 - abs(d) * .05, FIRE, (0, 1, 0), True)
    for x, side in ((line(-16) - 3, -1), (line(-16) + 3, 1)):
        f.put(round(x) - 1, 3, -17, round(x) + 1, 4, -15, "#ffc93c")
        f.put(round(x) + (side > 0) - 1, 4, -18, round(x) + (side > 0), 5, -16, EYE)
        f.body[round(x) + (side > 0) - (side < 0), 5, -18] = SHINE
    rod(f, [(line(-19), 1.6, -19.5), (line(-19), 1.3, -22)], .7, LAVA)
    for s in (-.9, .9):
        rod(f, [(line(-19), 1.3, -21.6), (line(-19) + s, 1.6, -23.6)], .4, LAVA)
    return f


def kominiarz():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        return "#e8dfe8" if up < -.6 or t < .2 and up < .1 else "#2b2630"
    f.torso(20, 11, 7, .38, c, .5, .28)
    lathe(f, 0, -4, 5, 5, lambda t: 5.4, SOOT)
    lathe(f, 0, -4, 6, 13, lambda t: 3.6, lambda x, y, z: "#c4202a" if y < 8 else SOOT)
    for z in (-3, 0, 3):  # golden buttons bring luck
        both(f, [(3, -1, z), (3, -1, z + 1)], "#ffd23c")
    rod(f, [(0, 4, 2), (0, 13, 10)], 1, "#c98a45")  # a brush for chimneys
    drum(f, "x", 0, 15, 12, 4.4, 1, "#6a5f70")
    for a in range(10):
        way = (0, math.sin(a * math.pi / 5), math.cos(a * math.pi / 5))
        strip(f, f.body, tuple(m + 3.6 * w for m, w in zip((0, 15, 12), way)), tuple(m + 7.4 * w for m, w in zip((0, 15, 12), way)), 1.7, 1.5, SOOT)
    drum(f, "x", 0, 15, 12, 1.6, 2, "#ffd23c")
    ball(f, 0, 0, -10, 1.4, 1.4, 1.4, "#c4503a", power=4)
    fan(f, 9, 0, 7, 6, "#2b2630", "#c4202a", notch=.2)
    f.eyes(1, -7, 2, "#ffffff")
    f.put(-3, -2, -10, 2, -2, -9, "#ffffff")
    return f


def szaszlyk():
    f = Fish(12)
    f.put(-1, -1, -23, 0, 0, 21, "#aab8c4")
    f.put(-1, -2, -22, 0, 1, -22, "#aab8c4")
    ball(f, 0, 0, -13, 4.6, 5.4, 5.6, lambda x, y, z: "#ffb58a" if y < -2 else "#ff7a4a", power=2.6)  # the head of a fish
    f.put(-2, -3, -20, 1, -2, -18, "#c4503a")
    f.eyes(1, -16, 2, "#ffffff")
    for z, r, long, tone in ((-6, 6, 1, "#58b83f"), (-3.5, 4.6, .6, "#f4ecff"), (-2.5, 5.6, .6, "#b06fd0"), (.5, 5, 1.6, "#a8562a"), (4.5, 6, 1.4, "#e8302a"),
                            (8, 5.2, 1, "#ffc93c")):
        ball(f, 0, 0, z, r, r, long, tone, power=4)
    f.put(-6, -4, 0, 5, 4, 0, "#5f2a14")  # from the grill
    f.put(-1, 5, -7, 0, 6, -6, "#2f8a2a")
    f.put(-3, -3, 10, 2, 2, 11, "#ff7a4a")
    f.put(-2, -2, 12, 1, 1, 13, "#ff7a4a", f.tail)
    fan(f, 13, 0, 8, 7, "#ff7a4a", "#ffd9b0", notch=.35)
    f.put(-1, -1, 14, 0, 0, 22, "#aab8c4", f.tail)
    for z, y in ((-4, -7), (2, -8), (6, -7)):
        f.put(-1, y, z, 0, y + 1, z + 1, FIRE)
    return f


def bazaltowiec():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        return "#8f8298" if up < -.4 else LAVA if y == 0 and z % 4 and t > .3 else ROCK2
    f.torso(20, 12, 10, .42, c, .42, .3)
    for i, (x, z, high) in enumerate(((-4, -6, 5), (-1, -7, 8), (2, -5, 6), (-5, -3, 9), (-2, -3, 13), (1, -2, 11), (-4, 0, 12), (-1, 1, 16), (2, 1, 9),
                                     (-3, 4, 8), (0, 5, 11), (-2, 7, 5))):  # columns like the pipes of an organ
        f.put(x, 1, z, x + 2, high, z + 2, (ROCK, "#6a5d70", SOOT)[i % 3])
        f.put(x, high + 1, z, x + 2, high + 1, z + 2, "#a396ad" if i % 4 else FIRE)
    f.put(-4, -3, -13, 3, -1, -10, "#8f8298")
    f.put(-3, -2, -13, 2, -2, -13, LAVA)
    wing(f, 5, 5, lambda s: (-2 - 2 * s, -3 + s, 2 + 2 * s), lambda i, z: ROCK if i < 4 else LAVA)
    fan(f, 9, 0, 7, 6, ROCK, LAVA)
    f.eyes(0, -8, 2, "#ffc93c")
    return f


def obsydianek():
    f = Fish(9)
    def c(t, up, side, x, y, z):  # every side of the splinter shines differently
        i = min(3, int(t * 4))
        return ("#b79aff", "#6a4fb8", "#8a6fe0", "#5a3fa0")[(i + (x > 0)) % 4] if up > 0 else ("#4a3590", "#33235e", "#1b1236", "#33235e")[(i + (x > 0)) % 4]
    marks = ((-23.6, .3, .3, 0), (-11, 1.8, 3.2, 0), (-3, 4.4, 7.6, .4), (3, 4.4, 8.4, .2), (9.6, 2.2, 3.4, 0))
    rings(f, [((0, y, z), (1, 0, 0), (0, 1, 0), w, h, i / 4) for i, (z, w, h, y) in enumerate(marks)], c, power=2, sides=4, edge=True, inner=True)
    for s in (1, -1):  # an edge as sharp as a knife
        poly(f, [(-4, 4 * s), (4, 13 * s), (7, 13 * s), (5, 4 * s)], "#33235e", edge="#ff5ad0*12", strips=3)
        strip(f, f.body, (0, 5 * s, -5), (0, 13.6 * s, 4), 1, 1.9, "#ff5ad0*12")
        poly(f, [(9, 1 * s), (16, 9 * s), (20, 9 * s), (15, 0)], "#33235e", f.tail, edge="#ff5ad0*12", strips=3)
        strip(f, f.tail, (0, 1.6 * s, 9), (0, 10 * s, 17), 1, 1.9, "#ff5ad0*12")
    f.put(-1, -2, 8, 0, 1, 13, "#33235e", f.tail)
    for side in (1, -1):
        eye(f, side, side * 4.1, -1, -5, 3, "#ff5ad0*12", f.body, (side, 0, 0))
    return f


def kociolek():
    f = Fish(-9)
    for i in range(3):
        ball(f, 0, -9 + i, 1 + i, 4.6 - i * .5, 1.6, 12 - i * 2, "#e8a05a" if i else "#ffcf9a", power=3)
    lathe(f, 0, 3, -7, 5, lambda t: 5 + 4.6 * math.sin(math.pi * (t * .72 + .14)), lambda x, y, z: ROCK if y > -5 else SOOT)
    drum(f, "y", 0, 7, 3, 9.4, 1, SOOT, hole=7.4, sides=12)
    lathe(f, 0, 3, 6, 6, lambda t: 7.8, "#8ff04a*13")  # the soup is ready
    for x, y, z, r in ((-4, 8, 1, 2), (1, 8, 5, 3), (-1, 11, 2, 1), (3, 13, 4, 1), (-3, 14, 5, 1)):
        ball(f, x + r / 2, y + r / 2 - .5, z + r / 2, r * .75, r * .75, r * .75, "#c9ff8a*13", power=4)
    f.put(-1, 8, 6, 1, 15, 8, "#c98a45")
    for x, z, y in ((-10, 1, 1), (9, 4, 3), (-2, -7, 2)):
        f.put(x, y, z, x + 1 if x < 0 else x, 8, z + 1, "#8ff04a*13")
    drum(f, "x", 9.5, 1, 3, 2.4, .5, "#c9a03a", mirror=True, hole=1.2)
    ball(f, 0, -7, -11, 3.6, 3.4, 4, "#e8a05a", f.tail, power=3)
    for x in (-4, 2):  # eyes on stalks look around
        f.put(x, -4, -13, x + 1, 1, -12, "#e8a05a", f.tail)
        f.put(x, 2, -14, x + 1, 4, -11, "#ffffff", f.tail)
        f.put(x if x < 0 else x + 1, 2, -15, x if x < 0 else x + 1, 3, -13, EYE, f.tail)
    f.put(-2, -8, -16, 1, -8, -15, "#c4503a", f.tail)
    return f


def skorpion():
    f = Fish(7)
    ball(f, 0, -3, -4, 5, 3.4, 6, ROCK2, power=3)
    for i, z in enumerate((2, 4, 6)):
        ball(f, 0, -3, z, 4.6 - i * .5, 3 - i * .2, 1, SOOT if i % 2 else ROCK, power=4)
        f.put(-3, -1, z + 1, 2, -1, z + 1, LAVA)
    f.put(-1, 0, -8, 0, 0, 1, FIRE)
    dots = [(9, -2, 2.4), (13, 0, 2.3), (16, 4, 2.2), (16, 9, 2.1), (13, 13, 2), (8, 15, 1.9)]  # its tail, over its back
    for i, (z, y, r) in enumerate(dots):
        ball(f, 0, y, z, r, r + .4, r + .4, ROCK2 if i % 2 else ROCK, f.tail, power=4)
        if i:
            a = dots[i - 1]
            f.put(-1, round((y + a[1]) / 2), round((z + a[0]) / 2), 0, round((y + a[1]) / 2), round((z + a[0]) / 2), LAVA, f.tail)
            f.put(-3, round(y) - 1, round(z) - 1, 2, round(y), round(z), FIRE, f.tail)
    ball(f, 0, 14.5, 3.5, 2.4, 2.4, 2.8, LAVA, f.tail, power=3)
    f.put(-1, 11, 0, 0, 14, 1, HOT, f.tail)
    f.put(-1, 9, -1, 0, 11, 0, HOT, f.tail)
    for i, z in enumerate((-6, -3, 0, 3)):
        rod(f, [(4, -2.6, z + .5), (7.4, -1, z + i * 1.4 - 1.4), (9.6, -7, z + i * 2 - 2.4)], .7, "#6a5d70", mirror=True)
    rod(f, [(4, -2, -8), (8, -1, -11), (7, 0, -15)], 1.2, ROCK, mirror=True)
    both(f, [(x, y, z) for x in range(5, 10) for y in (-1, 0, 1) for z in range(-19, -14)], ROCK2)
    both(f, [(x, y, z) for x in (5, 9) for y in (-1, 0, 1) for z in (-22, -21, -20)], ROCK2)
    both(f, [(x, 0, z) for x in (6, 8) for z in (-21, -20)], LAVA)
    f.eyes(-2, -9, 2, FIRE)
    return f


def kometa():
    f = Fish(4)
    ball(f, 0, 0, -7, 7.4, 7.4, 7.4, lambda x, y, z: ROCK2 if y > 0 else ROCK, power=2.7)
    for y, z, big in ((-3, -5, 2), (4, -9, 1), (4, -4, 1), (-5, -10, 1)):  # craters that glow
        spot(f, y - 1, z - 1, y + big, z + big, "#6a5d70")
        spot(f, y, z, y + big - 1, z + big - 1, LAVA, lift=.6)
    for half, tone, outer, inner in (
            (3, LAVA, [(-6, 7), (0, 9), (4, 8)], [(1, 8), (4, 8), (9, 11), (8, 7), (16, 8), (12, 4), (19, 2), (12, -1), (17, -6), (9, -5), (10, -10), (4, -8), (1, -8)]),
            (4, FIRE, [(-3, 6), (4, 6)], [(1, 6), (9, 6), (8, 3), (15, 4), (11, 0), (16, -3), (9, -3), (9, -7), (4, -6), (1, -6)]),
            (5, HOT, [(-1, 4), (4, 4)], [(1, 4), (4, 4), (8, 3), (7, 1), (12, 0), (7, -2), (8, -5), (4, -4), (1, -4)])):
        # What it leaves behind. The tail begins inside the body, so that no gap opens when it wags.
        poly(f, [*outer, *((z, -y) for z, y in reversed(outer))], tone, at=(-half - 1, half))
        poly(f, inner, tone, f.tail, at=(-half - 1, half))
    f.put(-1, 0, 20, 0, 1, 21, FIRE, f.tail)
    f.put(-1, -5, 19, 0, -4, 19, HOT, f.tail)
    f.eyes(0, -11, 3, "#ffffff")
    f.put(-2, -4, -15, 1, -3, -13, FIRE)  # it grins
    return f


def smoczek():
    f = Fish(7)
    red, belly = "#e8483a", "#ffd9a0"
    ball(f, 0, -2, 2, 5.4, 6, 7, lambda x, y, z: belly if y < -4 or z < -2 and abs(x + .5) < 3 else red, power=3)
    ball(f, 0, 4, -8, 6, 5.6, 5.6, red, power=3)  # the big head of a baby
    f.put(-4, 0, -16, 3, 4, -13, "#ff7a62")
    f.put(-3, 4, -16, 2, 4, -15, "#ff7a62")
    f.put(-4, -1, -18, 3, 4, -17, "#4fb8ff")  # a "smoczek" is a baby dragon and also a dummy
    f.put(-2, 0, -20, 1, 3, -19, "#ffe08a")
    f.put(-1, 1, -21, 0, 2, -21, "#4fb8ff")
    both(f, [(3, 9, z) for z in (-7, -6, -5)] + [(3, 10, z) for z in (-5, -4)] + [(3, 11, -3)], "#ffe08a")
    for i, z in enumerate((-8, -4, 0, 4)):
        f.put(-1, 9 - i * (2 if i > 1 else 1) - (i > 1) * 1, z, 0, 11 - i * (2 if i > 1 else 1) - (i > 1), z + 1, "#ffb03a")
    poly(f, [(0, 3), (2, 12), (5, 9), (8, 12), (10, 7), (6, 2)], "#ff9a5a", at=(6, 6), mirror=True, edge=red)
    both(f, [(x, y, z) for x in (3, 4) for y in (-9, -8) for z in (-3, -2, -1)] + [(x, y, z) for x in (3, 4) for y in (-9, -8) for z in (4, 5, 6)], red)
    both(f, [(5, y, z) for y in (-3, -2) for z in (-6, -5, -4)], red)
    for z, y, r in ((8, -3, 3), (11, -3, 2.6), (14, -2, 2), (17, 0, 1.6)):
        ball(f, 0, y, z, r, r, 2.4, red, f.tail, power=3)
    flame(f, 19, 1, 8, f.tail, wide=2)
    f.eyes(4, -11, 3, "#ffffff")
    spot(f, 2, -9, 2, -8, "#ff9eb0")
    return f


def nietoperek():
    f = Fish(6)
    fur, skin = "#4a3560", "#e0503a*9"
    f.torso(18, 11, 9, .38, lambda t, up, side, x, y, z: "#b59ac4" if up < -.5 else fur, .45, .3)
    poly(f, [(-8, 4), (-9, 13), (-4, 8), (-3, 4)], fur, at=(2, 4), mirror=True)  # big ears
    poly(f, [(-7, 5), (-8, 11), (-5, 8), (-5, 5)], "#ff9eb0", at=(5, 5), mirror=True)
    tips = ((9, 18.6, 4.4), (9.4, 17.8, 12.2), (9, 11.6, 18.4), (7.6, 4.4, 19))  # wings of thin skin between bones that glow
    for i, ((x1, y1, z1), (x2, y2, z2)) in enumerate(zip(tips, tips[1:])):
        far = ((x1 + x2) / 2 - .6, (y1 + y2) / 2 * .86, (z1 + z2) / 2 * .86)
        strip(f, f.body, (5, 4 - i, 2.4 + i), far, math.dist((y1, z1), (y2, z2)) * .8, .9 - i * .12, "#7a4a9a" if i % 2 else "#8a5aac", (1, -.25, -.1), True)
    for x, y, z in tips:
        strip(f, f.body, (4.8, 2, 2), (x, y, z), 1.1, 1.8, skin, (1, -.25, -.1), True)
    f.put(-2, -1, -11, 1, 1, -10, "#e88a9a")
    both(f, [(1, -4, -9), (1, -5, -9)], "#ffffff")
    f.put(-2, -3, -9, 1, -3, -8, "#8a1f3a")
    fan(f, 6, 0, 7, 5, "#7a4a9a", fur)
    both(f, [(1, -6, 1), (1, -7, 1), (1, -7, 0)], "#ffb03a")
    for side in (1, -1):
        eye(f, side, side * 3.4, 0, -8, 3, "#ffc93c", f.body, (side, .1, -.45))
    return f


def kowal():
    f = Fish(-4)
    ball(f, 0, 0, 3, 8.4, 4.6, 6.6, lambda x, y, z: "#f0b48a" if y < -2 else "#b8452a", power=3)
    f.put(-3, -4, -5, 2, 1, -4, "#7a4a2a")  # his apron
    for x in (-6, 4):
        f.put(x, 4, -3, x + 1, 6, -2, "#b8452a")
        f.put(x, 7, -4, x + 1, 8, -2, EYE)
        f.body[x + (x > 0), 8, -4] = SHINE
    f.put(-4, 4, 1, 3, 5, 7, "#4a4f5e")  # the anvil
    f.put(-3, 6, 2, 2, 7, 6, "#6a7080")
    f.put(-4, 8, -2, 3, 10, 9, "#8a92a4")
    f.put(-2, 9, -5, 1, 10, -3, "#8a92a4")
    f.put(-1, 11, -3, 0, 11, 8, FIRE)  # and what he makes on it
    f.put(-3, 11, 6, 2, 11, 6, LAVA)
    for i, z in enumerate((1, 4, 7)):
        both(f, [(x, y, z + i + d) for x in (9, 10) for y in (-1, 0) for d in (0, 1)] + [(11, y, z + i) for y in range(-6, 0)], "#8a2f1f")
    f.put(6, 0, -7, 8, 1, -4, "#b8452a", f.tail)  # one hand is a hammer
    f.put(6, 0, -12, 8, 2, -8, "#d95a35", f.tail)
    f.put(6, 3, -11, 7, 10, -10, "#a8733a", f.tail)
    f.put(5, 11, -14, 8, 15, -7, "#6a7080", f.tail)
    f.put(5, 11, -15, 8, 15, -15, "#aab4c4", f.tail)
    f.put(-9, -1, -9, -7, 0, -4, "#b8452a", f.tail)  # the other one holds the iron
    f.put(-9, -1, -14, -9, 1, -10, "#d95a35", f.tail)
    f.put(-7, -1, -14, -7, 1, -10, "#d95a35", f.tail)
    f.put(-8, 0, -20, -8, 0, -13, HOT, f.tail)
    f.put(-9, 0, -21, -7, 0, -20, FIRE, f.tail)
    for x, y, z in ((3, 15, -2), (-4, 13, 1), (5, 13, 4), (-2, 17, 3)):  # sparks
        f.put(x, y, z, x, y, z, HOT)
    return f


def zolwwulkan():
    f = Fish(-9)
    ball(f, 0, -3, 2, 9, 3.4, 11, lambda x, y, z: "#f0cf8a" if y < -4 else "#6a5d70", power=3)
    lathe(f, 0, 2, 0, 12, lambda t: 9.6 * (1 - (int(t * 6.5) + .5) / 6.5) ** 1.25 + 3, lambda x, y, z: ROCK if y // 2 % 2 else ROCK2)
    lathe(f, 0, 2, 12, 13, lambda t: 2.6, LAVA)
    for x, z, ys in ((-1, -1, (12, 4)), (2, 2, (11, 0)), (-4, 3, (11, 2)), (0, 5, (11, 5))):  # lava runs down the hill
        for y in range(ys[1], ys[0] + 1):
            out = 9.6 * (1 - (y + .5) / 13) ** 1.25 + 3
            a = math.atan2(z - 2 + .1, x + .5)
            f.put(math.floor(out * math.cos(a)), y, math.floor(2 + out * math.sin(a)), math.floor(out * math.cos(a)) + 1, y,
                  math.floor(2 + out * math.sin(a)) + 1, FIRE if y > 7 else LAVA)
    f.put(-2, 14, 0, 1, 16, 3, HOT)
    for x, y, z, r in ((-2, 18, 2, 4), (0, 21, 6, 2)):
        f.put(x, y, z, x + r - 1, y + r - 2, z + r, "#b4adbc~170")
    for z in (-5, 7):
        both(f, [(x, y, z + d) for x in (6, 7, 8) for y in range(-10, -4) for d in range(4)], "#7f9a5a")
        both(f, [(x, -10, z - 1) for x in (6, 8)], "#f0e6c0")
    f.put(-1, -3, 13, 0, -2, 16, "#7f9a5a")
    f.put(-2, -3, -13, 1, 0, -8, "#7f9a5a", f.tail)
    ball(f, 0, 0, -15, 4, 3.8, 4.4, "#8fae66", f.tail, power=3)
    f.put(-2, -3, -20, 1, -2, -19, "#5f7a45", f.tail)
    look(f, 4, 0, -18, 2, None, f.tail)
    both(f, [(4, 2, z) for z in (-18, -17, -16)], "#5f7a45", f.tail)
    return f


def samuraj():
    f = Fish(10)
    dark, cord, gold, rows = "#2a2140", "#e0303a", "#ffc93c", (.24, .4, .56, .72)
    def c(t, up, side, x, y, z):
        if up < -.6: return "#8f86a8"
        return cord if any(abs(t - row) < .02 for row in rows) else gold if y == 0 else dark if y > 0 else "#463a66"
    f.torso(24, 12, 9, .4, c, .45, .28, sorted((0, .08, 1, .9, *(row + s * .019 for row in rows for s in (1, -1)))))
    ball(f, 0, 4, -8, 6, 4.4, 5, dark, power=3, where=lambda x, y, z: y > 1)  # a helmet
    f.put(-7, 1, -7, 6, 2, -3, cord)
    for s in (1, -1):  # with golden horns
        x = 1 if s > 0 else -3
        f.put(x, 7, -13, x + 1, 9, -12, gold)
        f.put(x + s, 10, -14, x + s + 1, 13, -13, gold)
        f.put(x + s * 2, 14, -14, x + s * 2 + 1, 17, -14, gold)
    f.put(-1, 6, -14, 0, 8, -13, "#ff5ad0*12")
    f.put(-4, -4, -14, 3, -3, -11, "#c4202a")  # and a mask
    f.put(-3, -3, -15, 2, -3, -14, "#ffffff")
    f.put(-1, 5, 3, 0, 20, 3, "#a8733a")  # his flag
    f.put(-1, 9, 4, 0, 20, 10, "#8a5fd6")
    f.put(-2, 13, 6, 1, 16, 8, gold)
    f.put(-2, 14, 5, 1, 15, 9, gold)
    for x in (-6, 5):  # a sword on each side
        f.put(x, -5, -1, x, -4, 3, cord)
        f.put(x, -6, 4, x, -3, 4, gold)
        f.put(x, -5, 5, x, -4, 17, "#cfd6e6")
        f.put(x, -4, 18, x, -4, 20, "#cfd6e6")
    fan(f, 10, 0, 8, 8, dark, cord, notch=.3)
    poly(f, [(0, -5), (2, -10), (7, -9), (7, -3)], cord, edge=gold)
    f.eyes(-1, -10, 2, gold)
    both(f, [(5, 2, z) for z in range(-12, -7)], cord)
    return f


def smokwawelski():
    f = Fish(8)
    green, dark, belly = "#3fa04a", "#2a7040", "#f0dc8a"
    ball(f, 0, -2, 2, 6.6, 7.4, 8.6, lambda x, y, z: belly if y < -6 else green, power=3)
    tube(f, [(-4, 2, 4.4, 4), (-8, 7, 3.6, 3.2), (-10, 11, 3.6, 3.2)], lambda s, up, side, x, y, z: belly if up < -.5 else green, power=5)
    ball(f, 0, 14, -12, 4.4, 4, 5, green, power=4)
    f.put(-3, 11, -21, 2, 14, -17, green)
    f.put(-3, 9, -20, 2, 10, -14, "#c4303a")
    f.put(-3, 8, -20, 2, 8, -13, green)
    both(f, [(2, 10, -21), (2, 10, -18), (1, 15, -20), (1, 15, -19)], "#ffffff")
    for x in (-4, 3):
        f.put(x, 18, -9, x, 19, -8, "#fff0c0")
        f.put(x, 19, -7, x, 21, -6, "#fff0c0")
    for i, (r, tone) in enumerate(((1, HOT), (2, FIRE), (2, LAVA))):  # real fire
        f.put(-r, 10 - r, -22 - i // 2 - (i > 0), r - 1, 9 + r, -22 - i // 2 - (i > 0), tone)
    for z, y in ((-8, 18), (-5, 13), (-1, 7), (4, 6)):  # spikes down its back
        f.put(-1, y, z, 0, y + 2, z + 1, "#ffb03a")
    poly(f, [(-2, 4), (-2, 20), (6, 15), (8, 22), (12, 13), (18, 14), (14, 6), (8, 3)], "#8fd05a", at=(7, 7), mirror=True, edge=dark, step=2)
    for z in (-5, 5):  # short legs
        both(f, [(x, y, z + d) for x in (4, 5, 6) for y in range(-12, -7) for d in range(4)], dark)
        f.put(-7, -12, z - 1, -5, -12, z - 1, "#fff0c0")
        f.put(4, -12, z - 1, 6, -12, z - 1, "#fff0c0")
    ball(f, 0, -3, -12, 3.4, 3, 3.4, "#ffffff", power=5)  # a sheep that is not a sheep: do not eat it
    f.put(-2, -3, -18, 1, -1, -16, "#3a3340")
    both(f, [(2, -2, -17)], "#ffffff")
    f.put(-1, 0, -13, 0, 2, -13, "#f0e6d0")
    f.put(-1, 3, -13, 0, 3, -13, HOT)
    both(f, [(x, y, z) for x in (3, 4) for y in (-3, -2) for z in (-9, -8, -7)], dark)
    f.eyes(14, -15, 2, "#ffc93c")
    tube(f, [(7, -5, 4.4, 4.2), (11, -4, 3.7, 3.5), (15, -1.6, 2.8, 2.6), (18, 1.6, 2, 1.9), (20, 4.4, 1.6, 1.5)], lambda s, up, side, x, y, z: green, f.tail, more=0)
    poly(f, [(17, 3), (15, 9), (20, 14), (23, 7), (20, 2)], "#ffb03a", f.tail, at=(-2, 1), step=2)
    return f


def feniks():
    f = Fish(6)
    glow = ("#d92a2a*13", "#ff5a1f*14", "#ff8f2a*15", "#ffc23c*15", "#fff09a*15")
    f.torso(18, 10, 7, .4, lambda t, up, side, x, y, z: "#ffe08a*8" if up < -.4 else "#ff8f2a*15" if up > .4 else "#ffb03a*8", .55, .3)
    tube(f, [(-6, 3, 2.8, 2.4), (-9, 7, 2.4, 2), (-10, 10, 2.8, 2.4)], lambda s, up, side, x, y, z: "#ffb03a*8", power=4)
    f.put(-1, 9, -16, 0, 10, -13, "#5f3a2a")  # its beak
    f.put(-1, 8, -16, 0, 8, -15, "#5f3a2a")
    for z1, y1, z2, y2, k in ((-10, 12, -5, 18, 4), (-9, 12, -2, 15, 3), (-9, 11, 0, 11, 2), (-11, 13, -9, 20, 3)):
        strip(f, f.body, (0, y1, z1), (0, y2 + .5, z2), 1.7, 1.7, glow[k])
    # Two wings of fire, raised high: every row of feathers is lighter and shorter than the one behind it.
    for row, (x, wide, tips) in enumerate(((4.3, 4.6, ((1, 20), (6.5, 22), (12, 21), (17, 17.5), (20.5, 12.5), (21.5, 7))),
                                           (5.1, 4, ((1, 14.5), (5.5, 16), (10, 14.5), (13.5, 11), (15, 6.5))),
                                           (5.9, 3.2, ((1, 9.5), (4.5, 10.8), (7.8, 9), (9.6, 5.8))))):
        for i, (z, y) in enumerate(tips):
            at = i / (len(tips) - 1)
            strip(f, f.body, (x - 1.2, 2.6 - at * 2, .5 + at * 4), (x + y * .1, y, z), wide, 1 - i % 2 * .16, glow[row + (row > 0)], mirror=True, tip=glow[row + 1] if row == 0 else None)
    for (y1, y2, z), k, wide in (((2, 7, 21), 1, 4.4), ((-.6, -3, 21.5), 3, 4.8), ((-2, -13.5, 19.5), 2, 4.4)):  # a tail like a train
        strip(f, f.tail, (0, y1 * .6, 5), (0, y2, z), wide, 2.4 - k * .2, glow[k])
        way = smooth.one((0, y2 - y1 * .6, z - 5))
        for back, big, thick, tone in ((2, 4.4, 3.4, "#4fd0ff*13"), (.9, 2, 4.4, "#ffffff*15")):
            strip(f, f.tail, tuple(p - q * back for p, q in zip((0, y2, z), way)), tuple(p + q * (big - back) for p, q in zip((0, y2, z), way)), big, thick, tone)
    both(f, [(1, -6, -1), (1, -7, -1), (1, -8, -2), (1, -8, -3), (1, -6, 2), (1, -7, 2), (1, -8, 1), (1, -8, 0)], "#5f3a2a")
    f.eyes(9, -12, 2, "#ffffff")
    return f


FISH = soft({"wegielek": wegielek, "papryczka": papryczka, "zapalka": zapalka, "grzanka": grzanka, "iskierka": iskierka,
        "swieczka": swieczka, "smierdziuszek": smierdziuszek, "petarda": petarda, "dymek": dymek, "salamandra": salamandra,
        "kominiarz": kominiarz, "szaszlyk": szaszlyk, "bazaltowiec": bazaltowiec, "obsydianek": obsydianek,
        "kociolek": kociolek, "skorpion": skorpion, "kometa": kometa, "smoczek": smoczek, "nietoperek": nietoperek,
        "kowal": kowal, "zolwwulkan": zolwwulkan, "samuraj": samuraj, "smokwawelski": smokwawelski, "feniks": feniks})
