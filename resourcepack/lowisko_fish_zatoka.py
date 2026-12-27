"""Wielkie Łowisko: the 24 animals of Koralowa Zatoka, a warm reef: bright, round and funny."""
import math

import lowisko_smooth as smooth
from lowisko import EYE, SHINE, SIDES, Fish


def bands(*rows):
    """A rule for the skin with stripes around the body: (from z, colour or bands from the top), the last one that fits."""
    def colour(x, y, z):
        tone = next(tone for at, tone in reversed(rows) if z >= at)
        return tone if isinstance(tone, str) else next(c for at, c in tone if y >= at)
    return colour


def blazenek():
    f = Fish(7)
    skin, white, dark = [(3, "#ff7a1f"), (-3, "#ff9636"), (-9, "#ffc070")], "#ffffff", "#4a2038"
    f.hull([(-9, -3, 2, 2), (-8, -4, 4, 4), (-6, -5, 5, 5), (-2, -6, 6, 5), (3, -5, 5, 4), (5, -4, 4, 3), (7, -3, 3, 2)], 8,
           bands((-9, skin), (-5, dark), (-4, white), (-2, dark), (-1, skin), (2, dark), (3, white), (5, dark), (6, skin)), soft=2)
    fin = ("#ff8a2a", "#ffa040")
    f.web([(-4, 5), (0, 5)], [(-4, 9.6), (-1.6, 10), (.8, 9)], 2.6, fin, dark)
    f.web([(2, 5), (6, 3)], [(4, 9.6), (6.6, 8.6), (8.4, 6.6)], 2.6, fin, dark)
    f.web([(1, -5.4), (5, -4)], [(3, -9.6), (6.4, -8)], 3.2, fin, dark)
    f.web([(7, 2), (7, 0), (7, -2)], [(13, 5.4), (14, 0), (13, -5.4)], 5, fin, dark, True)
    f.paddles(-2, -1, 6, 2.4, fin, dark, out=.8)
    f.eye(-.4, -8, 4, "#ffe07a")
    f.put(-1, -2, -10, 0, -2, -10, "#c4501f")
    return f


def pokolec():
    f = Fish(9)
    blue, navy, gold = "#3a8bff", "#1f2f7a", "#ffd83c"
    f.hull([(-9, -2, 2, 2), (-8, -4, 4, 3), (-6, -6, 6, 3), (-3, -7, 7, 3), (3, -6, 6, 3), (6, -4, 4, 2), (8, -2, 2, 2)], 10,
           bands((-9, [(3, "#2f6cf0"), (-4, blue), (-9, "#a8d8ff")]), (6, [(-2, gold), (-9, blue)])), "#2450d0", soft=2)
    f.mark(2.4, -3.4, 4.6, 5.6, navy)  # the palette of a painter is drawn on its side
    f.mark(-1.4, 2.6, 2.6, 5.2, navy)
    f.mark(1.4, -3.4, 2.6, -1.4, navy)
    fin, tip = ("#2f6cf0", "#4a8cff"), "#9fd8ff"
    f.web([(-5, 5.6), (6, 4)], [(-5, 9), (-2, 10.6), (1.6, 10.8), (5, 9.8), (8.4, 7)], 3.4, fin, tip)
    f.web([(-2, -6.4), (6, -4)], [(-.4, -10.2), (3.4, -10), (7.6, -7.4)], 3.4, fin, tip)
    f.web([(9, 1.4), (9, .3), (9, -.3), (9, -1.4)], [(16, 8), (13.6, 3.4), (13.6, -3.4), (16, -8)], 3, (gold, "#ffe680"), "#ffb52e", True)
    f.paddles(-1.4, -3, 6, 2.2, gold, "#ffb52e", out=.8)
    f.eye(-.4, -8, 3.8, "#e4f6ff")
    f.put(-1, -2, -10, 0, -2, -10, "#a8d8ff")
    return f


def chetonik():
    f = Fish(7)
    sun, pale, dark = "#ffdc3c", "#fff6c0", "#3a2a48"
    f.hull([(-7, -4, 4, 2), (-5, -6, 6, 3), (-2, -8, 8, 3), (4, -6, 6, 3), (6, -4, 4, 2)], 8,
           bands((-7, pale), (-4, dark), (-2, [(3, "#ffc42e"), (-5, sun), (-9, pale)]), (6, "#ff9a2e")), soft=2)
    f.ray((-5, -1.6), (-12.6, -2.4), 2.2, "#ffb52e", 2)
    f.ray((-12.2, -2.4), (-14, -2.6), 2.3, dark, 2.1)
    for z, y in ((-1, -1), (0, -3), (1, -5)):
        f.mark(y, z, y + .7, z + 4, "#ffb52e", 32)
    f.disc(3.05, 3.4, 3, 2.5, .1, "#ffffff", "x", 1, mirror=True)  # a painted eye at the wrong end: nobody knows where it will swim to
    f.disc(3.2, 3.4, 3, 1.5, .1, dark, "x", 1, mirror=True, rims=False)
    fin, tip = ("#ffc93c", "#ffd95e"), "#ff9a2e"
    f.web([(-4, 6), (6, 5)], [(-4, 9.6), (-1, 11.4), (2.4, 11.8), (5.6, 11), (8.6, 8.4)], 3.4, fin, tip)
    f.web([(-1, -7.4), (6, -4)], [(2, -11), (5.4, -10.8), (8.6, -8)], 3.4, fin, tip)
    f.web([(7, 1.6), (7, 0), (7, -1.6)], [(12.6, 4), (12.8, 0), (12.6, -4)], 4, sun, dark, True)
    f.paddles(-2.4, -1, 4.6, 2, pale, tip)
    f.eye(-.6, -5.4, 3.6, "#ffffff")
    return f


def kosterka():
    f = Fish(7)
    f.hull([(-8, -6, 6, 6), (7, -5, 5, 5)], 8, [(-4, "#ffdc2e"), (-9, "#fff3b8")], soft=0)
    dark = "#3f2f56"
    for y, z in ((3, -2.6), (3, 1), (3, 4.4), (.2, -.6), (.2, 2.8), (-2.8, -2.4), (-2.8, 1), (-2.8, 4.4)):  # one could play dice with it
        f.mark(y, z, y + 1.8, z + 1.8, dark)
    for x, z in ((1.6, -4.4), (1.6, 3.4)):
        f.card((x, 6, z), (x + 2, 6.1, z + 2), dark, ("up",))
    f.card((-2, -2.8, -9.6), (2, -.4, -8), "#ff9f8a", SIDES, mirror=False)
    f.card((-1, -1.9, -9.7), (1, -1.3, -9.6), "#a8401a", ("north",), mirror=False)
    f.card((5, -3.4, -8.1), (3.4, -2, -8), "#ffb0a0", ("north",))
    fin, tip = ("#ffb52e", "#ffc654"), "#fff3b8"
    f.web([(1, 5.6), (4, 5.6)], [(3.4, 9.6), (6.4, 8.8)], 2.8, fin, tip)
    f.web([(1, -5.6), (4, -5.6)], [(3.4, -9.6), (6.4, -8.8)], 2.8, fin, tip)
    f.ray((7, 0), (10, 0), 2.4, "#ffdc2e", 2.2, True)
    f.web([(9.4, .8), (9.4, 0), (9.4, -.8)], [(14.4, 4.4), (15, 0), (14.4, -4.4)], 3.8, fin, tip, True)
    f.paddles(-1.4, 0, 4.6, 2, fin, tip, out=.9)
    f.eye(.2, -7.4, 4.4, "#ffffff")
    return f


def trabka():
    f = Fish(13)
    gold, light, deep = "#ffcf40", "#fff0a0", "#e0901f"
    f.disc(0, 0, -2, 2.8, 14, gold, "z", 0)
    for z, r, tone in ((-15.4, 3.4, deep), (-17, 4.4, gold), (-18.4, 5.4, light), (-19.6, 6.6, gold)):  # the horn
        f.disc(0, 0, z, r, .8, tone, "z")
    f.disc(0, 0, -20.4, 4.8, .06, "#a8501a", "z", 1)
    for z in (-6, 9):
        f.disc(0, 0, z, 3.3, .7, deep, "z")
    f.disc(0, 0, 12.4, 2, 1.4, gold, "z")
    for i, z in enumerate((-2.6, .8, 4.2)):  # the three keys of a trumpet
        f.card((-.7, 2, z), (.7, 5.4 - i % 2, z + 1.4), "#fff6df", SIDES, mirror=False)
        f.disc(0, 5.9 - i % 2, z + .7, 1.4, .5, "#ff5a6a")
    f.snake([(-4, -2.4, 1.6, 1.6), (-3, -5.4, 1.6, 1.6), (4, -5.4, 1.6, 1.6), (5, -2.4, 1.6, 1.6)], deep, first=False)
    fin, tip = ("#ff8f3a", "#ffa858"), light
    f.web([(8, -2)], [(11, -6)], 2.6, fin, tip)
    f.web([(13, 1), (13, 0), (13, -1)], [(20, 5.6), (20.6, 0), (20, -5.6)], 5, fin, tip, True)
    f.paddles(-1, -9, 5, 1.8, fin, tip, x=2.6)
    f.eye(-1.2, -13.4, 3.6, "#ffffff", x=2.7)
    return f


def rozgwiazda():
    f = Fish(-5)
    deep, skin, light = "#e8433a", "#ff7a50", "#ffd27a"
    for i in range(5):
        a = i * math.tau / 5
        sx, sz = math.sin(a), -math.cos(a)
        at = lambda r, y=0.: (sx * r, y, sz * r)
        front = i == 0  # the arm in front waves
        near = 0 if not front else 4.4
        for side in (-1, 1):  # two bars that meet at the tip make an arm that gets thinner
            edge = lambda r, w, y: (sx * r - sz * w * side, y, sz * r + sx * w * side)
            f.ray(edge(near, 3.4 - near * .14, .1 + side * .03), edge(15.6, .5, -.2 + side * .03), 3, deep, 2.8, front)
            f.ray(edge(near, 1.9 - near * .08, 1 + side * .03), edge(13.4, .1, .5 + side * .03), 2.4, skin, 1.6, front)
        for r, y in ((6.6, 2.1), (9.4, 2), (11.8, 1.8)):
            f.disc(sx * r, y, sz * r, .9, .3, light, ends=1, tail=front)
    f.disc(0, 1.6, 0, 6, 1.6, skin)
    f.bulb(.6, 2.6, -4.6, 3.6)
    f.ray((0, 3.2, 2.4), (2.4, 3.2, 1.6), .3, "#8a1f2a", .8, mirror=True)  # a smile
    f.card((3.2, 3.1, .4), (4.8, 3.3, 1.8), "#ffb0c0", ("up",))
    return f


def jezowiec():
    f = Fish(0)
    f.hull([(-7, -5, 1, 4), (-6, -7, 3, 6), (-4, -8, 4, 7), (4, -7, 3, 6), (6, -5, 1, 4)], 7, [(-2, "#7a48c8"), (-9, "#5f36a4")], "#8f5fe0", soft=2)
    for i, (x, y, z) in enumerate(((1, .1, 0), (1, .5, .5), (1, -.6, .4), (.7, .2, .9), (.4, -.5, 1), (.8, -.8, -.4), (.35, -1, .3), (1, .6, -.35),
                                   (.4, -1, -.5), (0, .1, 1.1), (1, 0, .9))):
        size = math.sqrt(x * x + y * y + z * z)
        a, b = (tuple(k * v / size + m for v, m in zip((x, y, z), (0, -2, 0))) for k in (5.4, 12.4 + i % 3 * .6))
        slat = smooth.bar(a, b, 1.2, 1.2, "#d9a4ff" if i % 2 else "#b278f4")
        f.slats["cialo"] += [slat, slat.mirrored()]
    f.eye(-3.8, -6.8, 4.6, "#ffffff")
    f.card((-1, -4.6, -7.1), (1, -4, -7), "#ffb0e0", ("north",), mirror=False)
    straw, dark, red = "#ffe28a", "#f0bc4a", "#ff5a6e"
    f.disc(0, 4.6, 0, 9, .5, dark, tail=True)  # its hat of straw
    f.disc(0, 5, 0, 7.4, .4, straw, ends=1, tail=True)
    f.disc(0, 6.4, 0, 5.3, 1.2, red, ends=0, tail=True)
    f.disc(0, 8.4, 0, 5, 1.6, straw, ends=1, tail=True)
    f.disc(0, 10.2, 0, 3.6, .5, dark, ends=1, tail=True)
    f.disc(5.6, 6.6, -2, 1.8, .4, "#ffffff", "x", 1, True, True)  # a flower on the hat
    f.disc(6.1, 6.6, -2, .8, .3, "#ffb52e", "x", 1, True, True)
    return f


def rogatnica():
    f = Fish(10)
    orange, gold, blue, navy = "#ff8a3a", "#ffc83c", "#3f6fd8", "#2c3f8f"
    f.hull([(-12, -2, 2, 2), (-10, -4, 4, 3), (-8, -6, 6, 3), (-5, -8, 7, 4), (1, -7, 6, 4), (5, -5, 5, 3), (8, -3, 3, 2)], 11,
           bands((-12, orange), (-8, "#fff0a8"), (-6, [(4, gold), (0, blue), (-9, navy)]), (5, [(0, blue), (-9, navy)]), (8, gold)), soft=2)
    for y, z in ((-2.6, -2.6), (-2.6, .8), (-4.8, -4), (-4.8, -.8), (-4.6, 2.4)):  # big white dots under its belt
        f.disc(4.05, y, z, 1.2, .08, "#ffffff", "x", 1, mirror=True, rims=False)
    f.ray((-4.6, 6), (-3.2, 13), 1.8, gold, .9)
    f.web([(-3, 6), (0, 6)], [(-.6, 11), (1.6, 8.6)], 2.6, ("#ffd86a", gold), "#ff8a3a")
    fin, tip = ("#6fc4ff", "#9fdcff"), "#e4f8ff"
    f.web([(2, 5.4), (8, 2.6)], [(5, 11), (7.6, 10), (10.4, 7)], 3, fin, tip)
    f.web([(2, -6), (8, -2.6)], [(5, -11), (7.6, -10), (10.4, -7)], 3, fin, tip)
    f.web([(10, 1.6), (10, 0), (10, -1.6)], [(17, 5.6), (16, 0), (17, -5.6)], 4.4, (gold, "#ffd86a"), navy, True)
    f.paddles(-.6, -3, 4.6, 2, orange, "#fff0a8", out=.8)
    f.eye(2, -7, 3.8, "#fff0a8")
    f.card((-1.6, -1.4, -13), (1.6, .6, -11.8), "#ffb08a", SIDES, mirror=False)
    return f


def ananasek():
    f = Fish(8)
    gold, deep = "#ffd23c", "#e8902a"
    f.hull([(-9, -4, 3, 3), (-8, -5, 5, 5), (-5, -6, 6, 6), (3, -5, 5, 5), (6, -4, 4, 4)], 8, [(3, "#ffb52e"), (-4, gold), (-9, "#ffec9a")], "#f09f2a", soft=2)
    for i in range(3):  # the net on its skin
        f.mark(-3.4, -3 + i * 3.2, 3.6, -2.5 + i * 3.2, deep, 38)
        f.mark(-3.4, -3 + i * 3.2, 3.6, -2.5 + i * 3.2, deep, -38, .16)
    leaf, tip = ("#3fae4f", "#5fcf4a"), "#b4f06a"  # its crown is its tail
    f.card((-3, -3, 7.6), (3, 3, 9), "#3fae4f", SIDES, True, False)
    f.web([(8, 2), (8, 1), (8, 0), (8, -1), (8, -2)], [(13, 11), (17.4, 7), (19.4, 0), (17.4, -7), (13, -11)], 4, leaf, tip, True)
    f.web([(1, 2, 8), (1, -2, 8)], [(6.4, 4.6, 15), (6.4, -4.6, 15)], 3.4, leaf, tip, True, True)
    f.web([(-2, 5.6), (1, 5.6)], [(1, 9.6), (4, 9)], 2.6, leaf, tip)
    f.paddles(-1.4, -1, 5.6, 2.2, leaf, tip, out=.8)
    f.eye(-.4, -8, 4.2, "#ffffff")
    f.card((-2, -2.8, -9.6), (2, -1.6, -8.8), "#ff9e7a", SIDES, mirror=False)
    f.mark(-2.4, -6, -1, -4.4, "#ff9e7a")
    return f


def papugoryba():
    f = Fish(11)
    pink, gold = "#ff8fb8", "#ffd84a"
    f.hull([(-12, -3, 2, 3), (-11, -5, 4, 4), (-9, -6, 6, 5), (-5, -7, 7, 5), (2, -6, 6, 4), (6, -4, 4, 3), (9, -3, 3, 2)], 12,
           [(3, "#1fc4b4"), (0, "#3fe4d0"), (-2, gold), (-9, pink)], "#169a9a", "#ffc4d8", soft=2)
    for y, z in ((3.4, -3), (1.4, -1), (3.4, 1), (1.4, 3), (.8, 6)):
        f.mark(y, z, y + 1, z + 1.8, "#a4fff0")
    f.card((-2, -2, -14), (2, .6, -11.8), "#fff6df", SIDES, mirror=False)  # a beak, to bite off coral
    f.card((-1.8, -2.8, -13.4), (1.8, -1.8, -11.8), "#ffdf9a", SIDES, mirror=False)
    f.web([(-8, 5), (-6, 6), (-4, 6.6)], [(-6, 11.4), (-2.6, 12.4), (.4, 11.4)], 2.6, ("#ff5a6a", gold, "#ff5a6a"), "#fff0a0")  # and a crest, like a real parrot
    fin, tip = ("#5f7fff", "#7f9bff"), pink
    f.web([(0, 6.4), (8, 3)], [(4, 10), (7, 8.6), (10, 6)], 3.2, fin, tip)
    f.web([(1, -6), (8, -3)], [(4, -9.6), (7, -8.4), (10, -6)], 3.2, fin, tip)
    f.web([(11, 1.6), (11, .4), (11, -.4), (11, -1.6)], [(20, 9), (17, 3.6), (17, -3.6), (20, -9)], 3.4, fin, tip, True)
    f.paddles(-1.4, -4, 8, 2.4, ("#ff5a6a", gold, "#ff5a6a"), "#fff0a0", rays=3, out=.7)
    f.eye(.6, -10, 4, "#ffee9a")
    return f


def zolwik():
    f = Fish(-8)
    skin, light, shell, deep, line = "#8fe87a", "#c4ff9a", "#3fb45a", "#2c8a4a", "#ffe49a"
    f.disc(0, -.6, 1, 8, 1, "#fff0b8")
    for y, r, half, tone in ((1, 9.4, .7, "#e0a050"), (2.6, 8.6, 1, deep), (4.2, 6.8, .9, shell), (5.6, 4.4, .6, "#6fd46a")):
        f.disc(0, y, 1, r, half, tone, ends=1)
    for x, z in ((0, -4.6), (0, 6.6), (5, -1.4), (5, 3.4)):  # plates of its shell
        f.card((x - 1.3, 5.1, z - 1.3), (x + 1.3, 5.3, z + 1.3), line, ("up", "north", "south", "east", "west"), mirror=x > 0)
        f.card((x - .8, 5.3, z - .8), (x + .8, 5.36, z + .8), shell, ("up",), mirror=x > 0)
    f.web([(6, .4, -5), (7, .4, -3)], [(17, -.8, -9.4), (15.4, -.8, -5)], 4, (skin, "#7ad46a"), light, mirror=True, roll=90, thick=1)
    f.web([(5, .4, 7)], [(10.4, -.6, 13.4)], 3.6, skin, light, mirror=True, roll=90, thick=1)
    f.ray((9, .4), (13.6, 0), 1.2, skin, 1.4)
    f.card((-2, .2, -11), (2, 3, -7), skin, SIDES, True, False)  # it looks around
    f.hull([(-18, 0, 4, 3), (-17, -1, 5, 4), (-13, 0, 5, 3)], -11, [(-9, skin)], light, part=f.tail)
    f.eye(1, -17.4, 3.4, "#ffffff", tail=True)
    f.mark(-.4, -16, .6, -14.2, "#ff9eb8", tail=True)
    f.card((-1.6, .5, -18.1), (1.6, 1, -18), "#3f8a4a", ("north",), True, False)
    for i in range(5):  # a small starfish travels with it
        a = i * math.tau / 5
        f.ray((3, 6.2, 1), (3 + 2.2 * math.sin(a), 5.9, 1 - 2.2 * math.cos(a)), 1, "#ff6a7e", 1.2)
    return f


def langusta():
    f = Fish(4)
    red, deep, pale, blue = ("#ff4f5a", "#ff6a68"), "#c42a48", "#ffd8a8", "#6f86ff"
    f.snake([(-11, .6, 4, 4), (-7, 1.4, 6.6, 5.8), (-2, 2, 7, 6.2), (2, 2, 6.4, 5.8), (5, 1.6, 5.8, 5.2), (8, 1, 5.2, 4.8), (11, -.2, 4.6, 4.2),
             (14, -2.2, 3.8, 3.6), (16, -4.4, 3, 3)], red, pale, share=.28)
    for z, y, h, w, turn in ((2, 2, 7, 6.6, 4), (5, 1.6, 6.4, 5.9, 10), (8, 1, 5.8, 5.4, 16), (11, -.2, 5.2, 4.8, 28)):  # its rings
        f.card((-w / 2, y - h / 2 + 1, z - .5), (w / 2, y + h / 2, z + .5), "#ffe49a", SIDES, z >= 4, False, turn)
    f.web([(0, -4.6, 15.6)] * 5, [(-6.4, -7, 17), (-4, -7.8, 20), (0, -8.2, 21.4), (4, -7.8, 20), (6.4, -7, 17)], 3, ("#ff4f5a", blue), "#ffe49a", True, roll=90)
    f.ray((2, 2, -10), (3.6, 6.4, -15), 1.2, "#ffa05a", 1.2, mirror=True)  # long feelers
    f.ray((3.6, 6.4, -15), (6, 13.4, -22.4), .8, "#ffc07a", .8, mirror=True)
    f.ray((1.6, -.4, -11), (3, -2.4, -18.6), .8, "#ffa05a", .8, mirror=True)
    f.ray((1.2, 3.4, -10), (1.6, 5.8, -13), 1, "#ffe49a", 1, mirror=True)  # horns
    f.card((-3, 3.8, -8), (3, 5, -1), deep, SIDES, mirror=False, turn=-4)
    for i, z in enumerate((-7.4, -4.6, -1.8, 1)):
        back = i * 1.6 - 2.4
        f.ray((2, -.6, z), (7, .6, z + back * .6), 1.1, blue, 1.1, mirror=True)
        f.ray((6.8, .8, z + back * .6), (8.4, -5.4, z + back), 1, "#93a6ff", 1, mirror=True)
    f.bulb(1.2, 2.8, -11.4, 2.6)
    return f


def osmiorniczka():
    f = Fish(0)
    pink, light, deep = "#ff9ec8", "#ffd4e6", "#ff74ae"
    f.hull([(-7, 0, 8, 5), (-6, -2, 10, 7), (-3, -2, 11, 7), (4, -1, 10, 6), (6, 1, 8, 4)], 7, [(-9, pink)], "#ffb8d8", light, soft=2)
    f.disc(8.6, 11, 2.4, 5, .6, deep, "x", 2, mirror=True, turn=0)  # ears like those of an elephant
    f.disc(9.3, 11, 2.4, 3.4, .25, light, "x", 1, mirror=True)
    f.disc(0, -2.6, 0, 6, 1, deep, ends=1, tail=True)
    f.disc(0, -4.2, 0, 7.4, .8, pink, tail=True)
    for i in range(8):  # its arms roll up at their ends
        x, z = math.cos((i + .5) * math.pi / 4), math.sin((i + .5) * math.pi / 4)
        if x > 0:
            f.snake([(5 * x, 5 * z, -4.6, 2.8, 2.8), (8.4 * x, 8.4 * z, -8.4, 2.6, 2.6), (12 * x, 12 * z, -8.2, 2.2, 2.4)], deep, None, tail=True, mirror=True, first=False)
            f.snake([(11.6 * x, 11.6 * z, -8.4, 2.2, 2.3), (12.6 * x, 12.6 * z, -5, 1.8, 2)], light, None, tail=True, mirror=True)
    f.eye(.6, -5.6, 5, "#ffffff")
    f.mark(-1.2, -3.6, .2, -1.4, "#ff6a9c")
    f.card((-1, .6, -7.1), (1, 1.6, -7), "#c23a6e", ("north",), mirror=False)
    f.card((-.9, 10, -4), (.9, 11.8, -2.4), "#ffd84a", SIDES, mirror=False)  # a bow on its head
    f.web([(.6, 11, -3.2), (.6, 10.8, -3.2)], [(4.4, 12.8, -3.2), (4.4, 9.8, -3.2)], 2, ("#2fd4c4", "#22b8ac"), "#a4fff0", mirror=True, thick=1.2)
    return f


def wstaznik():
    f = Fish(5)
    line = [(-15, 3.6, 4.2, 3.4), (-12, .4, 4.6, 3.6), (-9, -3, 4.6, 3.4), (-5.4, -4.6, 4.4, 3.2), (-1, -2.4, 4, 3), (2.4, 1.6, 3.8, 2.8), (5.6, 4.6, 3.4, 2.6),
            (9, 5.4, 3, 2.2), (13, 3, 2.6, 2), (16.4, 0, 2.2, 1.6), (20, -2, 1.4, 1.2)]
    f.snake(line, ("#2f6bff", "#3f7cff"), "#a4d8ff", ("#ffd23c", 1.9))
    f.card((-1.9, 4, -20), (1.9, 6.4, -13.6), "#ffd23c", SIDES, mirror=False)  # an open mouth, it is singing
    f.card((-1.7, 1.2, -18.6), (1.7, 2.8, -14), "#ffe680", SIDES, mirror=False, turn=14)
    f.card((-1.4, 2.6, -18), (1.4, 4, -15), "#e0455a", ("north", "east", "west"), mirror=False)
    f.ray((.8, 6, -19.4), (1.8, 9, -21), .7, "#fff0a0", 1.4, mirror=True)  # leaves on its nose
    f.eye(4.6, -16.4, 3.4, "#ffffff", x=1.9)
    return f


def ustnik():
    f = Fish(8)
    blue, gold, navy, cyan = "#3f86ff", "#ffdc4a", "#26327a", "#7fe4ff"
    f.hull([(-9, -4, 3, 2), (-7, -6, 6, 3), (-5, -8, 8, 3), (-3, -9, 9, 3), (3, -8, 8, 3), (6, -5, 5, 3)], 8,
           bands((-9, "#ffffff"), (-6, navy), (-4, cyan), (-3, [(5, "#2f6fe8"), (-9, blue)])), "#2f6fe8", soft=2)
    for i in range(4):  # yellow stripes that rise to the back
        f.mark(-5.4 + i * 2.8, -2.4, -4.4 + i * 2.8, 6.6, gold, -20)
    f.card((-1.2, -2, -11), (1.2, .4, -8.8), "#ffb52e", SIDES, mirror=False)
    fin = (blue, "#5a9cff")
    for s, tip in ((1, "#ffd23c"), (-1, "#ff8f4a")):  # fins like the ends of a scarf
        f.web([(0, 7.4 * s), (2, 7 * s), (4, 6 * s), (6, 4 * s)], [(6, 13 * s), (18, 18.6 * s), (12.4, 10.6 * s), (11, 6 * s)], [3.6, 3.4, 3.6, 3], fin, tip)
    f.web([(8, 1.6), (8, 0), (8, -1.6)], [(14, 4), (14.6, 0), (14, -4)], 4, ("#ffb52e", "#ffc95a"), "#fff0a0", True)
    f.paddles(-2.4, -2, 5.6, 2, gold, "#ffb52e")
    f.eye(-.4, -7.4, 3.8, "#ff9a3a")
    return f


def skrzydlica():
    f = Fish(8)
    red, deep, pale = "#f0503f", "#a82a34", "#fff1e0"
    f.hull([(-10, -2, 2, 2), (-9, -4, 4, 3), (-6, -5, 5, 4), (2, -4, 4, 4), (5, -3, 3, 3)], 9,
           bands((-10, red), (-7, pale), (-6, red), (-3, pale), (-2, red), (1, pale), (2, red), (4, pale), (5, red), (7, pale)), soft=2)
    for i, (z, high) in enumerate(((-6, 12), (-4, 14.4), (-2, 15.4), (0, 14.6), (2, 12.4), (4, 9))):  # poison spines
        f.ray((z, 4), (z + 2, high), 1.2, pale if i % 2 else red)
        f.ray((z + 1.9, high - .6), (z + 2.3, high + 1.4), 1.3, deep, 1)
    f.ray((-6, 5.6), (4, 5), 3, deep, .5)
    tips = [(9, -9, -4), (10, -12.6, 0), (10.4, -13, 4), (10, -11, 8.4), (9, -7, 12), (8, -2.6, 14)]
    for i, tip in enumerate(tips):  # on every side a big striped fan with the tips of its rays standing out
        root = (3.4, -.4, -4 + i * .7)
        half = tuple(p + (q - p) * .52 for p, q in zip(root, tip))
        near = tuple(p + (q - p) * .9 for p, q in zip(root, tip))
        f.ray(root, half, 1.9, red, .7, mirror=True)
        f.ray(half, near, 2, pale, .72, mirror=True)
        f.ray(near, tip, 1.3, deep, .8, mirror=True)
    f.web([(2, -3.6), (5, -2.6)], [(4, -9), (7, -7.4)], 2.8, (red, pale), deep)
    f.web([(8, 1.6), (8, .6), (8, -.6), (8, -1.6)], [(14.6, 6), (15.6, 2), (15.6, -2), (14.6, -6)], 3, (pale, red), deep, True)
    f.ray((2, 4, -8), (3.6, 8, -9.4), 1, deep, 1, mirror=True)
    f.eye(-.4, -8.6, 3.8, "#ffd04a")
    f.card((-1.6, -2, -11), (1.6, -.8, -9.8), "#ffb08a", SIDES, mirror=False)
    return f


def mandaryn():
    f = Fish(7)
    blue, orange, green, navy = "#3f9cff", "#ff8a2f", "#2fe0b0", "#2a3fb8"
    f.hull([(-9, -3, 1, 3), (-8, -5, 4, 5), (-5, -6, 6, 5), (1, -5, 5, 5), (4, -4, 4, 4), (6, -3, 3, 3)], 8,
           bands((-9, [(1, blue), (-9, "#ffe45a")]), (-5, [(3, "#2f7cf0"), (-3, blue), (-9, green)])), navy, soft=2)
    for i, z in enumerate((-3.4, -.8, 1.8, 4.4)):  # wavy ribbons, as on a silk coat
        f.mark(.6, z, 4.2, z + 1.1, orange, 32)
        f.mark(-3, z, .8, z + 1.1, orange, -32, .16)
    fin = (green, "#5ff4c8")
    f.web([(-5, 5), (-3, 5.6), (-1, 5.6)], [(-5, 13), (-1.6, 12), (1, 9.6)], [2.4, 3, 2.8], (blue, "#66b4ff"), orange)
    f.web([(1, 5), (5, 3.6)], [(4.4, 10), (7.4, 9), (9.4, 6.4)], 3.2, (blue, "#66b4ff"), orange)
    f.web([(0, -5), (4, -4)], [(2.6, -8.6), (6, -8)], 3, (blue, "#66b4ff"), orange)
    f.web([(2, -5, -6), (2, -5, -4)], [(3.6, -10, -5), (3.8, -9.4, -1.8)], 3, fin, orange, mirror=True)
    f.paddles(-1.4, -2, 8.4, 2.8, fin, orange, rays=3, out=.85)
    f.web([(7, 2), (7, 0), (7, -2)], [(13.6, 5.8), (14.6, 0), (13.6, -5.8)], 5, (blue, "#66b4ff"), orange, True)
    f.eye(.8, -7.4, 4, "#ff6a4a")
    f.card((-1.8, -2, -10), (1.8, -.6, -8.8), orange, SIDES, mirror=False)
    return f


def lisciasty():
    f = Fish(7)
    skin, pale = ("#f0dc4a", "#e4cc3c"), "#fff6b0"
    f.snake([(-9, 8, 4, 3.4), (-7, 4.6, 4, 3.4), (-4.4, 1.6, 5, 4), (0, .4, 6, 4.8), (4, 0, 5.2, 4.2), (8, -1.4, 3.8, 3.2), (12, -3.2, 3, 2.6), (15.6, -5.8, 2.4, 2.2),
             (16, -9, 2, 2), (13.4, -10.6, 1.8, 1.8)], skin, pale, share=.28)
    f.hull([(-13, 6, 10, 2), (-11, 5, 11, 3)], -7, [(-9, skin[0])], "#c9d84a")
    f.ray((-12.6, 7.6), (-20.4, 7.2), 1.8, skin[0], 1.8)
    f.disc(0, 7.2, -20.8, 1.6, .6, "#e09a2a", "z")
    leaf, light = ("#3fae5a", "#58c45a"), "#c4f06a"
    def branch(z, y, way, long, tail=False):
        """A leaf like seaweed: a stem, the blade and its bright vein."""
        a = math.radians(way)
        at = lambda r: (z + r * math.cos(a), y + r * math.sin(a))
        f.ray(at(0), at(long * .4), 1.2, leaf[0], .8, tail)
        f.ray(at(long * .3), at(long * .86), 3.8, leaf[1], .9, tail)
        f.ray(at(long * .8), at(long * 1.06), 2.4, leaf[0], .7, tail)
        f.ray(at(long * .3), at(long * .9), .8, light, 1.1, tail)
    for spot in ((-9, 10, 105, 8), (-4, 3, 62, 10), (2, 2.4, 52, 10), (-5, .6, -128, 9), (-1, -2, -100, 9.6), (5, -1.4, -66, 9)):
        branch(*spot)
    for spot in ((9, .4, 42, 9), (12, -4, -74, 7.4), (16, -5, 10, 7)):
        branch(*spot, True)
    f.eye(6.8, -12.4, 3.4, "#ffffff")
    return f


def bokser():
    f = Fish(-2)
    skin, pale, brown = "#ffb98a", "#fff1df", "#a85a3a"
    for y, wide, z1, z2, tone in ((-1, 7, -1, 9, pale), (0, 8, -3, 10, skin), (1, 8, -3, 10, skin), (2, 8, -2, 10, skin), (3, 6, -1, 8, "#ffd2a8")):
        f.put(-wide, y, z1, wide - 1, y, z2 - 1, tone)
    for z in (.4, 3.4, 6.2):  # its stripes
        f.card((-6.1, 3.9, z), (6.1, 4.1, z + 1.3), brown, ("up", "east", "west", "north", "south"), mirror=False)
        f.mark(-.2, z, 3, z + 1.3, brown)
    f.card((-2, .1, -3.1), (2, .8, -3), "#8a2f2a", ("north",), mirror=False)
    f.card((4.4, .4, -3.1), (6, 1.8, -3), "#ff9a8a", ("north",))
    f.ray((3.2, 3, -1), (3.4, 6, -1.4), 1.6, skin, 1.6, mirror=True)
    f.bulb(1.6, 5.6, -3.4, 3.8)
    for i, z in enumerate((2, 5, 8)):
        f.ray((7, 1, z), (12, 2, z + i - .6), 1.6, skin, 1.6, mirror=True)
        f.ray((11.7, 2.2, z + i - .6), (13.4, -5.6, z + i * 1.6 - .6), 1.4, brown, 1.4, mirror=True)
    for side, y, z in ((1, 7, -9), (-1, -1, -13)):  # one glove up, one in front: a boxer never lets go of them
        x = side * 6.6
        f.ray((x * .9, .6, -1), (side * 9, y * .4, (z + 4) * .5), 2.4, skin, 2.4, True)
        f.ray((side * 9, y * .4, (z + 4) * .5), (x, y - .4, z + 5), 2.4, skin, 2.4, True)
        red, light = "#ff3a46", "#ff6a6a"
        f.disc(x, y, z, 4.4, 2.6, red, "z", 2, True)
        f.disc(x, y, z - 1.4, 3.4, 2.6, light, "z", 1, True)
        f.card((x - side * 5.4, y - .4, z - 2.4), (x - side * 3.4, y + 2.6, z + 2), "#d9202f", SIDES, True, False)
        f.disc(x, y, z + 3.8, 3.2, 1.3, "#ffffff", "z", 2, True)
        f.card((x + side * 4.3, y + .2, z - 1.8), (x + side * 4.5, y + 1.6, z + .4), "#ffd0d0", ("east", "west"), True, False)
    return f


def perloplaw():
    f = Fish(-2)
    rib, deep, pink = ("#b48ae0", "#c9a4f0"), "#8a5cc0", "#ffc4dc"
    ways = [math.radians(v) for v in (-66, -44, -22, 0, 22, 44, 66)]
    hinge, high = (0, -3.4, 9), 15  # two fans of ribs, one lies and the other stands open
    f.web([hinge] * 7, [(high * math.sin(a), -4, 9 - 19.4 * math.cos(a) * (.94 + .06 * math.cos(a))) for a in ways], 6.4, rib, deep, thick=2.4, roll=90, tip=.12)
    f.disc(0, -2.2, -1.4, 8.6, .5, pink, ends=1)
    f.disc(0, -1.9, -1.4, 6.4, .5, "#fff0f7", ends=1)
    f.web([(0, -3.4, 12.6)] * 7, [(high * math.sin(a), -3.4 + 21 * math.cos(a) * (.94 + .06 * math.cos(a)), 14.4) for a in ways], 6.4, rib, deep, thick=2, roll=90, tip=.12)
    f.disc(0, 6.4, 11.4, 8, .5, pink, "z", 1)
    f.disc(0, 6.4, 11, 6, .5, "#fff0f7", "z", 1)
    f.ray((-5, -3.2, 11), (5, -3.2, 11), 3.4, deep, 5)
    f.hull([(-7, 0, 6, 3), (-6, -2, 8, 5), (-4, -2, 8, 6), (0, -2, 8, 5), (2, 0, 6, 3)], 3, [(-9, "#fff6fc*8")], part=f.tail, soft=2)
    f.eye(1.6, -6, 3.8, "#ffd9ea", tail=True)
    f.mark(-.4, -5.4, .8, -3.4, "#ff9ec4", tail=True)
    f.card((-1, 1.2, -7.1), (1, 2, -7), "#c23a6e", ("north",), True, False)
    return f


def samoglow():
    f = Fish(6)
    f.hull([(-13, -4, 3, 2), (-12, -6, 6, 3), (-9, -9, 9, 4), (-5, -11, 11, 4), (3, -9, 9, 4), (5, -6, 6, 3)], 6,
           [(4, "#5f94c8"), (-2, "#8fc0e4"), (-6, "#c0e2f4"), (-12, "#f4fcff")], "#41709f", soft=2)
    for y, z, big in ((5.6, -5, 1.8), (7, -1, 1.4), (4.4, 1, 1.6), (1.6, 3, 1.2), (.8, -.6, 1.3)):
        f.mark(y, z, y + big, z + big, "#e4f6ff")
    fin, tip = ("#4f80b4", "#6394c8"), "#a8d4f0"
    for s in (1, -1):  # it swims with these two, it has no real tail
        f.web([(1, 8 * s), (5, 6 * s)], [(6.6, 21 * s), (9.4, 19 * s)], [4, 4.4], fin, tip, True)
    f.web([(5, 5), (5, 2.5), (5, 0), (5, -2.5), (5, -5)], [(9, 7), (10, 3.4), (10.4, 0), (10, -3.4), (9, -7)], 3.6, fin, tip, True, thick=2.4)
    f.card((-1.8, -2, -15), (1.8, .6, -12.8), "#c0e2f4", SIDES, mirror=False)
    f.card((-1, -1.1, -15.1), (1, -.3, -15), "#8a3f5a", ("north",), mirror=False)
    f.paddles(-1.4, -2.6, 6, 2.6, fin, tip, out=.9)
    f.eye(.4, -10.4, 4, "#ffffff")
    f.mark(3.2, -10.6, 4.6, -6.2, "#41709f", out=.95)  # a sleepy eyelid
    f.card((4.1, -6.4, -3), (5.1, -4.4, .4), "#ffd84a", SIDES)  # a small friend cleans it
    f.card((4.3, -6.8, .4), (4.8, -4, 1.8), "#ff9a3a", SIDES)
    f.card((5.1, -5.4, -2.4), (5.2, -4.6, -1.6), EYE, ("east",))
    return f


def bojownik():
    f = Fish(8)
    teal, light, navy, gold = "#1fc4b0", "#5ff4dc", "#3a58d8", "#ffcf4a"
    f.hull([(-12, -1, 1, 1), (-11, -2, 3, 3), (-8, -4, 4, 4), (-2, -4, 4, 4), (3, -3, 3, 3), (7, -2, 2, 2)], 9,
           bands((-12, navy), (-6, [(1, teal), (-2, light), (-9, navy)])), "#148f9a", soft=1)
    veil = ("#17a898", "#2fc8b0")
    ways = [math.radians(v) for v in (-76, -52, -26, 0, 26, 52, 76)]
    f.web([(7.4, 1.6 * math.sin(a)) for a in ways], [(6.6 + 16.6 * math.cos(a), 17 * math.sin(a)) for a in ways], 7, veil, gold, True, tip=.12)
    for a in ways:  # the eyes of a peacock
        z, y = 6.6 + 11.4 * math.cos(a), 11.6 * math.sin(a)
        f.disc(.62, y, z, 2.2, .08, gold, "x", 1, True, True, rims=False)
        f.disc(.72, y, z, 1.6, .08, "#5fc8ff", "x", 1, True, True, rims=False)
        f.card((.8, y - .7, z - .7), (.9, y + .7, z + .7), "#2a2f9f", ("east",), True)
    f.web([(-3, 3.6), (4, 2.6)], [(-3, 10), (.4, 13), (4, 13), (7, 11)], 4, (navy, "#5a7af0"), gold)
    f.web([(-3, -3.6), (4, -2.6)], [(-3, -9), (.4, -12.6), (4, -13), (7, -11)], 4, (navy, "#5a7af0"), gold)
    f.ray((1.6, -3, -5), (2.4, -11.6, -2), 1, gold, 1, mirror=True)
    f.paddles(-1, -4, 6, 2.2, gold, "#fff0a0")
    f.web([(-8, 3.4), (-6.4, 4), (-4.8, 4)], [(-9.4, 7.6), (-6.6, 9), (-3.8, 8.4)], 1.2, teal, "#5fc8ff")  # the little crown of a peacock
    f.eye(-.6, -10.4, 3.8, "#ffee9a")
    return f


def rafogrzbiet():
    f = Fish(12)
    f.hull([(-14, -4, 3, 4), (-12, -6, 5, 6), (-3, -5, 5, 6), (4, -4, 4, 5), (8, -3, 3, 3)], 12,
           [(3, "#5fc47a"), (-3, "#a884c4"), (-9, "#ffe3b8")], "#46a868", "#ffe3b8", soft=1)
    f.hull([(12, -2, 2, 2)], 14, [(-9, "#a884c4")], "#46a868", part=f.tail)
    for z in (-3, 1, 5):
        f.disc(6.05 if z < 4 else 5.05, .4, z, 1.1, .08, "#6ffff0*12", "x", 1, mirror=True, rims=False)
    f.card((-4.4, -3, -15.4), (4.4, -1, -13), "#7f5f9f", SIDES, mirror=False)  # a good-natured mouth
    red, blue = "#ff5a6a", ("#4fa8ff", "#7fc6ff")
    for a, b in (((-3, 4, -7), (-3.4, 15, -8)), ((-3.2, 8, -7.4), (-5.6, 13.4, -10)), ((-3.2, 9, -7.4), (-2, 14.4, -4))):  # red coral
        f.ray(a, b, 2, red, 2)
    f.disc(3, 7, -3, 3.4, 2, "#ff9ed0")  # brain coral
    f.disc(3, 9.4, -3, 2.2, .6, "#ffb8e0", ends=1)
    for i, (x, z, high) in enumerate(((-3, 2, 12.4), (0, 4.6, 15.4), (-3.4, 6.4, 9.4))):  # sponges like chimneys
        f.disc(x, (4 + high) / 2, z, 1.7, (high - 4) / 2, blue[i % 2], ends=1)
        f.disc(x, high + .1, z, 1, .06, "#1f4a9f", ends=1)
    f.ray((3, 4, 6.6), (3.4, 9.4, 7), 1.8, "#f0a83a", 1.8)
    f.disc(3.4, 10, 7, 4.2, .6, "#ffcf5a")  # table coral
    for i, (x, z) in enumerate(((1, -11), (3, -10), (.4, -9), (3, -7.6))):  # an anemone, and who lives in it
        f.ray((x, 4, z), (x + (x - 1.7) * .5, 9.4 + i % 2 * 1.4, z + (z + 9.4) * .5), 1.1, "#9ff47a" if i % 2 else "#ffb8ea", 1.1)
    f.card((1, 11, -5), (3, 13.6, .4), "#ff8f3a", SIDES, mirror=False)
    f.card((.9, 10.9, -2.6), (3.1, 13.7, -1.4), "#ffffff", SIDES, mirror=False)
    f.card((1.6, 11, .4), (2.4, 13.6, 2.4), "#ff8f3a", SIDES, mirror=False)
    f.card((.85, 12.2, -4.4), (3.15, 13.1, -3.5), EYE, ("east", "west"), mirror=False)
    fin, tip = ("#c86ad8", "#dc84ea"), "#ffc8f0"
    f.web([(12, 2), (12, .7), (12, -.7), (12, -2)], [(20, 9), (21, 3.2), (21, -3.2), (20, -9)], 4.8, fin, tip, True, thick=1.2)
    f.web([(3, -4), (8, -2.6)], [(6, -10), (10, -8)], 4, fin, tip)
    f.paddles(-2.4, -5, 8.4, 3, fin, tip, out=.9, rays=3)
    for i, z in enumerate((-12.6, -10.6, -8.6)):  # a beard of seaweed
        f.ray((1.6 + i, -5, z), (1.4 + i, -10.6 + i * .8, z + 1), 1, "#46a868", 1, mirror=True)
    f.eye(-.6, -11.6, 4.6, "#ffd24a")
    f.mark(3.4, -12, 4.4, -7, "#46a868", 8, .9)
    return f


def perlowysmok():
    f = Fish(9)
    white, pink, rose, gold = ("#ffffff", "#f4f0ff"), "#ffc9de", "#ff7fb8", "#ffcb42"
    line = [(-13, 8, 5.4, 5), (-10.4, 4, 5.8, 5.2), (-7, -1, 6, 5.4), (-2.4, -4.6, 6.2, 5.6), (2.4, -4, 6, 5.4), (6, -.4, 5.6, 5), (9, 3.4, 5.2, 4.6), (13, 5.6, 4.6, 4),
            (17, 3.4, 3.6, 3.2), (20.4, -.4, 2.6, 2.4)]
    f.snake(line, white, pink, (rose, 1.6), share=.3)
    for z, y, turn, tail in ((-7.6, 4, -50, False), (-1.4, .4, -10, False), (4.6, 4, 50, False), (10.6, 9.4, 30, True), (16.6, 8, -30, True)):  # golden thorns along its back
        a = math.radians(turn + 90)
        f.ray((z, y - 1), (z + 2.6 * math.cos(a) + 1, y + 2.4 * math.sin(a)), 1.4, gold, 1.4, tail)
    f.card((-3.6, 6, -19), (3.6, 12, -12), "#ffffff", SIDES, mirror=False)  # its head
    f.card((-2.8, 7.4, -23), (2.8, 10, -18), "#ffffff", SIDES, mirror=False)
    f.card((-2.9, 9.6, -23.4), (2.9, 10.8, -21), pink, SIDES, mirror=False)
    f.card((-2.4, 5, -22), (2.4, 6.4, -17), pink, SIDES, mirror=False)
    f.card((-2.2, 6.3, -21.6), (2.2, 7.5, -18), "#d9466e", ("north", "east", "west"), mirror=False)
    f.ray((2.4, 11.4, -14.4), (3.6, 19.6, -12), 1.2, gold, 1.2, mirror=True)  # antlers
    f.ray((2.9, 15, -13.4), (4, 18, -16.6), 1, gold, 1, mirror=True)
    f.ray((3.2, 17, -12.8), (4.4, 20.6, -9.8), 1, gold, 1, mirror=True)
    f.ray((2.6, 9, -22.6), (4.6, 5.4, -23), .7, "#ffb01f", .7, mirror=True)  # whiskers
    f.ray((4.6, 5.4, -23), (5, 1.4, -20.6), .6, "#ffb01f", .6, mirror=True)
    f.web([(2.8, 10.6, -13), (2.8, 9, -12.6), (2.8, 7.4, -12.4)], [(5, 14, -8), (5.6, 10.4, -6.6), (5, 6.8, -7)], 2.4, (rose, "#ff9cca"), gold, mirror=True)
    f.eye(7.6, -18, 3.8, "#4ff0d0")
    f.hull([(-18, -7, -3, 2), (-17, -8, -2, 3), (-13, -7, -3, 2)], -12, [(-24, "#fff4fb*15")])  # the pearl it guards
    f.ray((2.4, -1.4, -7), (4.4, -3.4, -12), 1.6, pink, 1.6, mirror=True)
    f.ray((4.2, -3.2, -11.6), (3, -4.4, -16), 1.1, gold, 1.1, mirror=True)
    f.ray((2.4, -5, 2), (4, -10.4, 3), 1.8, pink, 1.8, mirror=True)
    f.ray((4, -10.6, 3.4), (4, -10.8, -.4), 1.2, gold, 1.8, mirror=True)
    f.web([(19.6, .4), (20, 0), (20, -.8)], [(22.6, 8), (23, 2.4), (22, -7)], [2.6, 3, 2.6], (gold, rose), "#fff0a0", True, thick=2)
    return f


FISH = {"blazenek": blazenek, "pokolec": pokolec, "chetonik": chetonik, "kosterka": kosterka, "trabka": trabka,
        "rozgwiazda": rozgwiazda, "jezowiec": jezowiec, "rogatnica": rogatnica, "ananasek": ananasek,
        "papugoryba": papugoryba, "zolwik": zolwik, "langusta": langusta, "osmiorniczka": osmiorniczka,
        "wstaznik": wstaznik, "ustnik": ustnik, "skrzydlica": skrzydlica, "mandaryn": mandaryn, "lisciasty": lisciasty,
        "bokser": bokser, "perloplaw": perloplaw, "samoglow": samoglow, "bojownik": bojownik,
        "rafogrzbiet": rafogrzbiet, "perlowysmok": perlowysmok}
