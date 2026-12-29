"""Jak złowić Lewiatana: rare fish of all islands that were sculpted a second time.

They are shown large on the screen for seconds, so each has one thing that nobody else around its island has: a real sword, a
back of crystals, a gown of ice. All of them are smooth (lowisko_fish_soft.py); the files of the islands take them from here.
"""
import math

import lowisko_smooth as smooth
from lowisko import EYE
from lowisko_fish_soft import Soft as Fish
from lowisko_fish_soft import add, ball, drum, eye, facing, finish, loft, rings, rod, spot, strip, tube, vein
from lowisko_giants import curve


def body(f, z1, z2, high, wide, colour, mid=((0, 0), (1, 0)), power=2.3, step=3.0):
    """A straight body; high, wide and mid are points (0..1 along, size) of a line without corners."""
    loft(f, z1, z2 - 1, lambda t: curve(mid, t), lambda t: curve(high, t), lambda t: curve(wide, t), colour, power=power, step=step)


def stick(f, a, b, wide, colour, tail=False, mirror=False):
    """A horn, a paw or a feeler: its start is in the body, so it is not drawn."""
    f.web([a], [b], wide, colour, None, tail, mirror, wide)


def gem(f, a, b, wide, colour, tail=False, mirror=False):
    """A crystal: a stick that stands on its edge, with a pointed end."""
    way = smooth.one(smooth.less(b, a))
    tip = tuple(p + w * wide * .5 for p, w in zip(b, way))
    f.ray(a, b, wide, colour, wide, tail, mirror, 45)
    f.web([b], [tip], wide * .55, colour, None, tail, mirror, wide * .55, roll=45)


def miecznik():
    """Its nose is a real sword, with a golden hilt."""
    f = Fish(10)
    def skin(t, up, side, x, y, z):
        return "#23409f" if up > .75 else "#3f6fe8" if up > .3 else "#6fd8ff" if up > -.2 else "#ffffff"
    body(f, -10, 10, ((0, 3), (.1, 4.6), (.32, 6), (.62, 4.4), (1, 1.7)), ((0, 2.4), (.1, 3.6), (.32, 4.4), (.62, 3.4), (1, 1.4)), skin, step=3.4)
    blade, round_ = "#e6eefc", ("east", "west", "up", "down", "north")
    f.card((-.8, -1.9, -18), (.8, 1.9, -11.4), blade, round_, mirror=False)  # the blade gets narrower twice
    f.card((-.7, -1.3, -22), (.7, 1.3, -17.8), blade, round_, mirror=False)
    f.card((-.6, -.6, -23.9), (.6, .6, -21.8), "#ffffff", round_, mirror=False)
    f.card((.8, -.5, -20.6), (.95, .5, -12), "#6f9cf0", ("east",))
    f.card((-1.6, -4.4, -12), (1.6, 4.4, -10), "#ffd24a", smooth.SIDES, mirror=False)  # the hilt
    f.card((-2, 3.8, -12.6), (2, 6, -9.8), "#ffb02e", smooth.SIDES, mirror=False)
    f.card((-2, -6, -12.6), (2, -3.8, -9.8), "#ffb02e", smooth.SIDES, mirror=False)
    sail, rim = ("#3f6fe8", "#5583f4"), "#8fe4ff"
    f.web([(-5, 4.8), (7, 2.4)], [(-5.4, 14), (-1.6, 18.4), (2.6, 17.6), (6.4, 13.6), (9.4, 8.4)], 4.4, sail, rim, thick=1.1, tip=.14)
    for z, y in ((-2.8, 9), (.4, 12.4), (.8, 7.6), (4, 9.6)):  # spots on its sail
        f.card((.9, y, z), (1.2, y + 1.5, z + 1.5), "#23409f", ("east",))
    f.web([(4, -3), (7, -2)], [(7, -8.4), (9.4, -6)], 2.8, sail, rim)
    f.web([(10, 1), (10, .4), (10, -.4), (10, -1)], [(19.4, 14), (16, 6), (16, -6), (19.4, -14)], 3.6, sail, rim, True, thick=1.2, tip=.16)
    f.web([(3.4, -2.2, -5), (3.4, -2.8, -3.4)], [(9.4, -7.4, 3.6), (7.4, -8.4, 5)], 2.8, sail, rim, mirror=True, thick=.8)
    for z in (.6, 3.4):
        spot(f, -2, z, 0, z, "#3f6fe8")
    f.eyes(-.4, -7.4, 3, "#ffd24a")
    return f


def rekin():
    """A spiny dogfish: a broad flat head with a grin, white stars on its sides and a thorn before each fin on its back."""
    f = Fish(11)
    back, side, pale = "#3d6cb4", "#5f93cf", "#ffffff"
    def skin(t, up, s, x, y, z):
        return back if up > .75 else side if up > -.3 else pale
    body(f, -22, 11, ((.045, 1.1), (.1, 3), (.2, 5), (.38, 6.8), (.66, 4.8), (1, 1.8)), ((.045, 1.8), (.1, 3.9), (.2, 5.4), (.38, 6.2), (.66, 4), (1, 1.5)), skin,
         ((0, 2.2), (.2, .8), (.4, 0), (1, 1)), 2.4, 4.2)
    fin, tip = ("#3d6cb4", "#4f82c8"), "#b4e0ff"
    f.web([(-5, 5.4), (3, 4.6)], [(-.4, 15), (2.6, 13.4), (5.4, 9), (6.6, 6)], 4, fin, tip, thick=1.4, tip=.14)
    f.web([(7, 3)], [(11.4, 7.4)], 3.4, fin, tip, thick=1.2, tip=.2)
    for z, y in ((-6.2, 5.6), (5.6, 3.4)):
        stick(f, (z, y - .6), (z + 1.6, y + 3.4), 1, "#fff3d0")
    f.web([(5, -2, -7.4), (5, -2.6, -4.4)], [(14.4, -6.6, 1), (11.6, -7.6, 4)], 4, fin, tip, mirror=True, thick=1, tip=.14)
    f.web([(11, 1.8), (11, 1.2), (11, .6), (11, 0)], [(21, 14.4), (18.4, 8.4), (16.4, 2), (17.4, -6)], 3.8, fin, tip, True, thick=1.3, tip=.15)
    vein(f, ((-.4, -19.4), (-1.6, -16.6), (-2, -13.8), (-1, -11)), "#7a2440", 1.5)  # its grin
    for z in (-16.6, -13.6):
        spot(f, -1.6, z, -1.6, z, "#ffffff", lift=.9)
    for z in (-7.2, -5):  # gills
        vein(f, ((2.4, z), (-1.6, z + .8)), "#23405f", .7)
    for y, z in ((2.4, 0),):
        spot(f, y, z, y, z, "#e4f4ff")
    f.eyes(.8, -13.2, 3, "#ffe07a")
    for s in (1, -1):  # the brow of somebody who is up to something
        place = facing(f, 4.2, -12, s)
        x = place[0][0] if place else 5 * s
        strip(f, f.body, (x + .3 * s, 3.8, -14.4), (x + .5 * s, 5.2, -9.4), 1.9, 1.6, back, (s, .5, 0))
    return f


def karp():
    """A carp that grew into crystal: its skin is cut like a gem, and light comes out of its back."""
    f = Fish(8)
    cuts = {2: ("#7f7bff", "#9a8cff", "#6a62ee"), 1: ("#5fb0ff", "#5fd8ff", "#7f9cff"), 0: ("#5fd8ff", "#9ff4ff", "#6fe4ff"), -1: ("#c8f8ff", "#e4ffff", "#9ff4ff")}
    def skin(t, up, side, x, y, z):
        row = 2 if up > .8 else 1 if up > .2 else 0 if up > -.5 else -1
        return cuts[row][(round(t * 9) + round(up * 4) * 2 ) % 3]
    high, wide = ((.045, 1.8), (.16, 5.6), (.4, 9), (.7, 6.4), (1, 2.6)), ((.045, 1.6), (.16, 4.6), (.4, 6.2), (.7, 4.4), (1, 1.9))
    body(f, -12, 8, high, wide, skin, step=3.6, power=2)
    light, light2 = "#d8ffff*8", "#b9a6ff*8"
    for a, b, w, tone in (((0, 6, -6), (0, 13.6, -8.4), 3, light), ((0, 7, -2), (0, 18.6, -2.6), 4, light2), ((0, 6, 2.4), (0, 14.6, 4.4), 3.4, light),
                          ((0, 4.4, 5.4), (0, 10, 9), 2.6, light2)):  # a crown of crystals
        gem(f, a, b, w, tone)
    for a, b, w, tone in (((2.6, 6, -4.4), (6, 12.6, -6), 2.4, light2), ((2.8, 6, .6), (6.6, 13, 1.4), 2.6, light)):
        gem(f, a, b, w, tone, mirror=True)
    fin, tip = ("#8f7bff", "#a994ff"), "#e9ccff"
    for (z, y), w, tone in (((20, 13), 4, light2), ((22.6, 6.4), 3.6, light), ((21, 0), 3, light2), ((22.6, -6.4), 3.6, light), ((20, -13), 4, light2)):
        gem(f, (0, y * .1, 7), (0, y * .92, 8 + (z - 8) * .9), w * .9, tone, True)
    f.web([(2, -6), (5, -4)], [(4.4, -13), (8.4, -10)], 3.6, fin, tip, thick=1.3)
    f.web([(-5, -7), (-3, -7.4)], [(-4, -12.6), (-.6, -13)], 3, fin, tip, thick=1.2)
    f.web([(5, -2, -4), (5, -3.4, -3)], [(12, -5.4, 3), (10, -8, 3)], 3.2, fin, tip, mirror=True, thick=.9)
    for y, z in ((3, .4), (-1, 2.4), (.8, -2.6)):  # glitter
        spot(f, y, z, y + .6, z + .6, "#ffffff")
    f.eyes(-.4, -8.8, 3.6, "#ffffff")
    f.ray((2, -3, -11), (4.4, -6.6, -13), 1, "#ffb0ea", 1, mirror=True)
    f.card((-1.6, -2.6, -13.4), (1.6, -.8, -11.6), "#ffb0ea", smooth.SIDES, mirror=False)
    return f


def samoglow():
    """The sunfish: nothing but a head as round as the moon, with two fins."""
    f = Fish(6)
    def skin(t, up, side, x, y, z):
        return "#3f70c8" if up > .8 else "#5a9ce8" if up > .3 else "#8accff" if up > -.3 else "#c0ecff" if up > -.7 else "#f8ffff"
    body(f, -14, 6, ((0, 3), (.1, 7), (.34, 11.4), (.7, 12), (1, 9.6)), ((0, 2.6), (.1, 4), (.34, 5.6), (.7, 4.6), (1, 1.6)), skin, step=4)
    fin, tip = ("#4f88dc", "#639cec"), "#b4e4ff"
    for s in (1, -1):  # it swims with these two, it has no real tail
        f.web([(-1, 9.6 * s), (2, 9.6 * s), (4.6, 8.6 * s)], [(3.4, 21 * s), (7, 20.4 * s), (9.4, 16.6 * s)], 4, fin, tip, thick=1.8, tip=.14)
    f.web([(5, 7.6), (5, 3.8), (5, 0), (5, -3.8), (5, -7.6)], [(9.6, 9.6), (11.4, 5), (12, 0), (11.4, -5), (9.6, -9.6)], 5.2, ("#5a9ce8", "#74b0f4"), tip, True, thick=2.2, tip=.26)
    for y, z, big in ((6, -4, 1.4), (8.2, -.6, 1), (4.6, .4, 1.6), (1.4, 2.4, 1), (-4, 2.6, 1.4)):  # the seas of the moon
        spot(f, y, z, y + big, z + big, "#e4f6ff")
    f.card((-2.2, -2.2, -16.4), (2.2, 1.4, -13), "#e4f6ff", smooth.SIDES, mirror=False)  # it always looks surprised
    f.card((-1.2, -1.3, -16.6), (1.2, .5, -16.2), "#8a3f5a", ("north",), mirror=False)
    f.card((2.1, -1.3, -16.4), (2.35, .3, -14.6), "#8a3f5a", ("east",))
    f.web([(5, -1.6, -1.6), (5, -3.4, -1)], [(10.6, -1.4, 5), (9.6, -4.6, 5.4)], 3.2, fin, tip, mirror=True, thick=.9)
    f.eyes(1.4, -9.6, 4, "#ffffff")
    for s in (1, -1):
        x = facing(f, 6, -7.6, s)
        x = x[0][0] if x else 4 * s
        strip(f, f.body, (x + .9 * s, 5.8, -10.6), (x + .7 * s, 6, -4.6), 1.8, 2, "#3f70c8", (s, .3, 0))  # sleepy
    spot(f, -2.4, -9, -1.2, -7.4, "#ff9eb8")
    f.card((4.8, -8, -4.6), (6, -5.6, -.6), "#ffd84a", smooth.SIDES)  # a small friend cleans it
    f.card((5, -8.4, -.8), (5.7, -5.2, 1), "#ff9a3a", smooth.SIDES)
    f.card((6, -7, -4), (6.15, -6, -3), EYE, ("east",))
    return f


def perloplaw():
    """A clam that opens like a treasure: the pearl in it has a face and looks around."""
    f = Fish(-2)
    rib, deep, pink, pale = ("#b48ae0", "#c9a4f0"), "#8a5cc0", "#ffc4dc", "#fff0f7"
    def bowl(tips, lift, place):
        """Seven ribs from the hinge, each of two planks, so that the shell is round: tips are (to the side, away from the hinge)."""
        for i, (x, r) in enumerate(tips):
            root, bend, end = place(x * .16, 1.4, -.6), place(x * .72, r * .62, lift), place(x, r, 0)
            tone = {"out": rib[i % 2], "in": pink if i % 2 else pale, "": deep}
            strip(f, f.body, root, bend, 6, 1.7 - i % 2 * .14, tone, place(0, 0, 1, True))
            strip(f, f.body, bend, end, 5.8, 1.5 - i % 2 * .14, tone, place(0, 0, 1, True))
    def lower(x, r, lift, way=False):
        return (0, -1, 0) if way else (x, -5.6 - lift, 10 - r)
    c, s = math.cos(math.radians(80)), math.sin(math.radians(80))
    def upper(x, r, lift, way=False):  # it stands open
        return (0, c, s) if way else (x, -4.6 + r * s + lift * c, 11.6 - r * c + lift * s)
    bowl(((-15, 10), (-13.6, 17), (-7.6, 22), (0, 23.6), (7.6, 22), (13.6, 17), (15, 10)), 2.6, lower)
    bowl(((-13.4, 11), (-11.6, 17.6), (-6.4, 22), (0, 23.6), (6.4, 22), (11.6, 17.6), (13.4, 11)), 2.6, upper)
    f.ray((-6, -5.6, 10.4), (6, -5.6, 10.4), 3.6, deep, 3.6)
    ball(f, 0, 1.4, -3.4, 7.4, 7.2, 7.4, lambda x, y, z: "#ffffff" if y > 3 else pale if y > -3 else "#ffd9ea", f.tail, 2.2)
    for s in (1, -1):
        eye(f, s, 6.6 * s, .6, -8.2, 3.6, "#ffd9ea", f.tail, (s, .1, -.5))
    f.card((-1.2, -.8, -11.2), (1.2, .2, -10.6), "#c23a6e", ("north",), True, False)
    f.card((4.4, -1.6, -9.8), (6, -.4, -8.6), "#ff9ec4", ("north", "east"), True)
    return f


def perlowysmok():
    """A dragon of pearl: every ring of its body has another colour of mother-of-pearl, and it guards the largest pearl."""
    f = Fish(9)
    shell, belly, rose, gold = ("#ffc9de", "#d9c4ff", "#bfe6ff", "#c4f7e6"), "#fffaf0", "#ff7fb8", "#ffcb42"
    def skin(s, up, side, x, y, z):
        if up < -.35: return belly
        return shell[int(s * 15.99) % 4] if up < .8 else "#ffffff"
    line = [(-11, 9, 4.4, 4), (-9.4, 4, 4.8, 4.5), (-6.4, -1, 4.95, 4.8), (-1.6, -4.8, 4.95, 4.8), (3.4, -4.4, 4.9, 4.4), (6.8, -1.4, 4.6, 4), (9, 1.6, 4.2, 3.6)]
    tube(f, line, skin, more=0)
    tube(f, [(8, .6, 4, 3.4), (11, 4, 3.7, 3.1), (15, 4.8, 3.1, 2.6), (19, 1, 1.8, 1.5)], skin, f.tail, more=0)
    for z, y, a, tail in ((-5.4, 6.2, 62, False), (-1.6, 1.6, 78, False), (3, 1.6, 108, False), (9.4, 7.6, 116, True), (13.8, 8.8, 76, True)):  # a golden comb
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        f.web([(z - c, y - 1.4 * s)], [(z + 3.8 * c, y + 3.8 * s)], 3.2, gold, None, tail, thick=1.4)
    rings(f, [((0, 11.6, -13.4 + 5 * u), (1, 0, 0), (0, 1, 0), 4.8 * v, 4.7 * v, u) for u, v in ((-.95, .72), (-.6, .98), (.4, 1), (.95, .6))], "#ffffff", power=2.8, sides=10, caps=(True, False))  # its head
    f.card((-3, 8, -22.2), (3, 12.4, -16), "#ffffff", ("north", "east", "west", "up"), mirror=False)
    f.card((-2.6, 6.2, -21.4), (2.6, 8, -14), rose, ("north", "east", "west", "down"), mirror=False)
    f.card((-2.9, 12, -22.8), (2.9, 13.4, -20.6), "#ffc9de", ("north", "east", "west", "up"), mirror=False)
    stick(f, (2.4, 15, -13), (4.6, 22.4, -10), 1.6, gold, mirror=True)  # antlers
    stick(f, (3.4, 18.4, -11.6), (5.4, 22, -15.4), 1.3, gold, mirror=True)
    f.web([(4, 14.6, -11), (4.2, 11.4, -10.4), (4, 8.6, -10)], [(8.4, 19, -4.4), (9.6, 13.4, -2.6), (8.2, 7.4, -3.4)], 3.8, (rose, "#ff9cca"), gold, mirror=True, thick=1)
    stick(f, (2.8, 9.4, -22), (6, 4, -22.6), 1, "#ffb01f", mirror=True)  # whiskers
    stick(f, (6, 4, -22.6), (7, -1, -19.4), .8, "#ffb01f", mirror=True)
    rings(f, [((0, -7, -15.4 + 5 * u), (1, 0, 0), (0, 1, 0), 5 * v, 5 * v, u) for u, v in ((-.92, .42), (-.42, .95), (.42, .95), (.92, .42))],
          lambda t, up, *_: "#fff4fb*15" if up > -.6 else "#ffd9ea*12", sides=8)  # the pearl
    stick(f, (3.6, -4.4, -6), (6.4, -6.4, -10.6), 2.4, "#ffc9de", mirror=True)
    stick(f, (6.4, -6.4, -10.6), (4.8, -5.4, -15), 1.7, gold, mirror=True)
    stick(f, (3.4, -7.6, 3), (5, -13.4, 4.4), 2.4, "#d9c4ff", mirror=True)
    stick(f, (5, -13.4, 5), (5, -13.8, .4), 1.5, gold, mirror=True)
    f.web([(18, 2.6), (18.6, 1.6), (19, .6), (19, -.4)], [(21.4, 14.4), (22, 7.6), (22, .6), (20.8, -7)], 4.2, (rose, "#ffcb42"), "#fff0a0", True, thick=1.8, tip=.2)
    f.eyes(11.4, -15.4, 2.8, "#4ff0d0")
    return f


def krolowasniegu():
    """The queen of the snow: a crown of ice, a collar of fur and a train like frost on a window."""
    f = Fish(9)
    def skin(t, up, side, x, y, z):
        if up < -.7: return "#ffffff"
        return "#dff6ff" if up < -.2 else "#a9e2ff" if up < .4 else "#6fc0f0"
    body(f, -13, 9, ((.045, 2), (.16, 5.2), (.36, 7), (.7, 4.8), (1, 2)), ((.045, 1.8), (.16, 4.3), (.36, 5.4), (.7, 3.6), (1, 1.6)), skin, step=4.4)
    ice, frost = ("#6fc0f0", "#a9e2ff"), "#ffffff"
    f.web([(8, 1.4 - .467 * i) for i in range(7)], [(14.6, 17.6), (19.4, 13), (22.4, 6.8), (23.4, 0), (22.4, -6.8), (19.4, -13), (14.6, -17.6)], 6, ice, frost, True, thick=1.2, tip=.12)
    for z, y in ((14.4, 10), (17.4, 5.4), (18.4, 0), (17.4, -5.4), (14.4, -10)):  # frost flowers on her train
        f.card((1.4, y - 1.3, z - 1.3), (1.75, y + 1.3, z + 1.3), "#e4ffff*13", ("east",), True, turn=45)
    f.web([(-1, 6), (3, 5.4)], [(2, 15), (6.4, 14.4)], 5.2, ice, frost, thick=1.3, tip=.14)
    f.web([(0, -6), (4, -4.8)], [(2.6, -14), (7, -13)], 5.2, ice, frost, thick=1.3, tip=.14)
    drum(f, "z", 0, 0, -3.6, 7.9, 1.5, "#ffffff", sides=10)  # a collar of fur
    f.web([(4.4, -2, -1.4), (4.2, -3.6, .4)], [(12.6, -4.4, 5.4), (10, -7.4, 7.4)], 4, ice, frost, mirror=True, thick=.9, tip=.16)
    f.card((-3.8, 4.8, -11), (3.8, 7, -5.4), "#ffd24a", ("north", "east", "west", "up"), mirror=False)  # her crown: gold with spikes of ice
    gem(f, (0, 6, -10), (0, 16, -11.4), 3, "#9ff0ff*13")
    gem(f, (2.6, 6, -9.6), (4.4, 12.6, -10.4), 2.2, "#d8ffff*13", mirror=True)
    gem(f, (2.8, 6, -6.6), (5.2, 11.4, -5.6), 2.2, "#9ff0ff*13", mirror=True)
    f.card((3.8, 5.1, -9), (4.2, 6.7, -7.4), "#ff6fb8*15", ("east",))
    f.card((-.8, 5.1, -11.4), (.8, 6.7, -11), "#ff6fb8*15", ("north",), mirror=False)
    f.eyes(-.8, -9.8, 3.2, "#ffffff")
    for z in (-10.4, -7.6):  # eyelashes
        strip(f, f.body, (4, 2.6, z * .8 - 1.8), (5.6, 4.4, z - .3), .9, .7, "#5f4fb8", (-1, 1, 0), mirror=True)
    spot(f, -2.6, -8.8, -1.8, -7.6, "#ff9ed0")
    f.card((-1.1, -2.2, -14), (1.1, -.6, -12.8), "#ff5a8f", smooth.SIDES, mirror=False)
    return f


def kowal():
    """A blacksmith: he carries his anvil on his back, a hammer in one hand and red iron in the other."""
    f = Fish(-4)
    red, light, dark, pale = "#d95a35", "#ff8a4a", "#8a2f1f", "#f0b48a"
    iron, iron2, iron3, wood = "#6a7080", "#8a92a4", "#aab4c4", "#a8733a"
    lava, fire, hot = "#ff5a1f*15", "#ffa02e*15", "#ffe67a*15"
    ball(f, 0, -2, 3, 10, 5, 8, lambda x, y, z: pale if y < -4 else red if y < 0 else light, power=2.6)
    for i, z in enumerate((-.6, 3, 6.6)):  # legs with knees
        rod(f, [(8, -2, z), (13.5, .6, z + i), (16.5, -9, z + i * 1.4)], lambda s: 1.2 - s * .4, dark, mirror=True)
    f.card((-4.4, -6.6, -5.8), (4.4, 1, -4.4), "#7a4a2a", smooth.SIDES, mirror=False)  # his apron
    f.card((-1.6, -4.4, -6), (1.6, -2, -5.8), wood, ("north",), mirror=False)
    f.card((2.6, 1.6, -4.8), (4.2, 5.6, -3.2), light, smooth.SIDES)
    f.bulb(2, 5.4, -5.6, 3.4)
    f.card((-4.4, 2, 1.6), (4.4, 4.2, 8.4), "#4a4f5e", smooth.SIDES, mirror=False)  # the anvil
    f.card((-2.8, 4, 2.8), (2.8, 7, 7.4), iron, smooth.SIDES, mirror=False)
    f.card((-4.6, 6.8, 0), (4.6, 10.4, 11), iron2, smooth.SIDES, mirror=False)
    f.card((-2.8, 7.6, -3), (2.8, 10.3, .4), iron2, smooth.SIDES, mirror=False)
    f.card((-1.4, 8.4, -5), (1.4, 10.2, -2.6), iron3, smooth.SIDES, mirror=False)
    f.card((-1.1, 10.2, -2), (1.1, 11.8, 10), fire, smooth.SIDES, mirror=False)  # a sword that he has just begun
    f.card((-3.2, 10.2, 6.6), (3.2, 11.6, 8), lava, smooth.SIDES, mirror=False)
    for side, hand in ((1, 0), (-1, -1.4)):  # his arms
        f.ray((side * 5, -1.6, -1), (side * 11, .4, -9), 3.6, red, 3.4, True)  # deep in the shell, or it would show a gap when he swings it
        f.ray((side * 11, .4, -8), (side * 9, 1 + hand, -13.4), 4.2, light, 4.4, True)
    f.ray((9, .4, -13), (9, 11.6, -13), 1.8, wood, 1.8, True)  # the hammer
    f.card((6, 10.6, -17.4), (12, 16.4, -9.4), iron, smooth.SIDES, True, False)
    f.card((5.6, 10.2, -18.6), (12.4, 16.8, -17), iron3, smooth.SIDES, True, False)
    f.card((5.6, 10.2, -9.8), (12.4, 16.8, -8.2), iron3, smooth.SIDES, True, False)
    for y in (-2.4, .8):  # his tongs with the iron
        f.card((-10.2, y, -17.6), (-7.8, y + 1.2, -12), dark, smooth.SIDES, True, False)
    f.card((-9.8, -1.2, -23), (-8.2, .8, -15), hot, smooth.SIDES, True, False)
    f.card((-10, -1.5, -23.9), (-8, 1.1, -21), lava, smooth.SIDES, True, False)
    for x, y, z in ((3, 14, 0), (-3, 15.6, 4), (4, 13.4, 7)):  # sparks
        f.card((x, y, z), (x + 1.1, y + 1.1, z + 1.1), hot, smooth.SIDES, mirror=False)
    return f


def gorgona():
    """A jellyfish with the face of Medusa. Do not look at her for long, her hair looks back."""
    f = Fish(0)
    skin, skin2, gold, green, green2 = "#9fd0b0", "#86dcc0", "#ffc93c", "#3f8f5a", "#5fb06a"
    rings(f, [((0, 0, -1 + 8 * u), (1, 0, 0), (0, 1, 0), 8 * v, 8 * v, u) for u, v in ((-.95, .5), (-.7, .84), (0, 1), (.7, .84), (.95, .5))],
          lambda t, up, *_: skin2 if up > .2 else skin if up > -.7 else "#7ab89a", sides=10)
    snakes = (((2.6, 7, -4), (5, 12.4, -7.6), (3.6, 16.6, -10.6), (3.8, 17, -14.4)), ((5.4, 6, -1), (11, 10.4, -2.6), (13, 14, -5), (13, 14, -9)),
              ((3.4, 6.6, 3), (6.4, 14, 5), (6, 18.6, 3.4), (6.4, 19, -.6)))
    for i, (a, b, c, d) in enumerate(snakes):
        tone = (green, green2)[i % 2]
        rod(f, [a, b, c], lambda s: 1.7 - .5 * s, tone, mirror=True)
        strip(f, f.body, c, d, 3.8, 2.8, "#8fd87a", (0, 1, 0), mirror=True)
        way = smooth.one(smooth.less(d, c))
        tip = tuple(p + q * 2 for p, q in zip(d, way))
        add(f, f.body, d, tip, 1.1, .7, (0, 1, 0), "#ff4f5a*12", ("out", "left", "right"), mirror=True)
        eyes = tuple(p + (q - p) * .62 for p, q in zip(c, d))
        f.card((eyes[0] - 2.2, eyes[1] + .5, eyes[2] - .6), (eyes[0] + 2.2, eyes[1] + 1.8, eyes[2] + .6), EYE, ("east", "west"))
    rings(f, [((0, 4 + 2 * t, -1), (1, 0, 0), (0, 0, 1), 7.8, 7.8, t) for t in (0, 1)], gold, None, 2, 10, (False, True))  # her diadem
    f.card((-1.4, 4.4, -9.4), (1.4, 7.6, -8), "#5ff5e0*14", ("north", "east", "west", "up"), mirror=False)
    for s in (1, -1):
        eye(f, s, 7.2 * s, -1.6, -6.4, 3.6, gold, f.body, (s, .05, -.45))
        strip(f, f.body, (7.5 * s, 2.2, -7.6), (8.1 * s, 3.4, -1.6), 1.7, 1.4, "#2f6a4a", (s, .3, 0))
    f.card((-2.2, -5, -9.3), (2.2, -3.4, -8.2), "#a83a5a", ("north", "east", "west"), mirror=False)
    f.card((.9, -6, -9.5), (1.9, -4.4, -8.6), "#ffffff", ("north", "east", "west"))
    rings(f, [((0, y, -1), (1, 0, 0), (0, 0, 1), w, w, t) for y, w, t in ((-10, 9, 0), (-6, 6, 1))], "#d9951f", f.tail, 2, 10, (False, False))
    for i in range(6):  # her skirt of arms
        a = (i + .5) * math.pi / 3
        c, s = math.cos(a), math.sin(a)
        long = 20 + i % 2 * 2.6
        strip(f, f.tail, (6 * c, -8.6, 6 * s - 1), (10.6 * c, -long, 10.6 * s - 1), 4.4, 1.8, ("#4fae94", "#86dcc0")[i % 2], (c, .3, s), tip=("#86dcc0", "#5ff5e0*14")[i % 2])
    return f


def ichtiozaur():
    """It lives in the hot springs of the volcano: its skin is cooled lava, and the fire below comes through."""
    f = Fish(9)
    coal, coal2, dark, glow, hot, ember = "#5a3040", "#43222f", "#2c1722", "#ff8a1f*14", "#ffd23c*15", "#ff5a1f*13"
    def skin(t, up, side, x, y, z):
        return dark if up > .8 else coal2 if up > .3 else coal if up > -.3 else "#c2563a" if up > -.7 else "#ff9a5a"
    body(f, -13, 9, ((0, 4), (.16, 6.4), (.4, 8.6), (.72, 6), (1, 3)), ((0, 3.4), (.16, 5.4), (.4, 6.8), (.72, 4.6), (1, 2.2)), skin, power=2.4, step=3.6)
    f.card((-2.8, -.4, -18), (2.8, 3, -11.6), coal, smooth.SIDES, mirror=False)  # a long narrow snout
    f.card((-2.1, -.4, -23.8), (2.1, 1.9, -17.4), coal, smooth.SIDES, mirror=False)
    f.card((-1.6, 1.7, -23.4), (1.6, 2.7, -17.6), coal2, smooth.SIDES, mirror=False)
    f.card((-2.4, -5.2, -17.4), (2.4, -2.6, -11.4), "#c2563a", smooth.SIDES, mirror=False)
    f.card((-1.8, -4.6, -22.4), (1.8, -2.6, -17), "#ff9a5a", smooth.SIDES, mirror=False)
    f.card((-1.4, -2.7, -21.6), (1.4, -.3, -12), glow, ("east", "west", "north"), mirror=False)  # fire in its throat
    for i in range(4):
        f.card((1.5, -1.6, -22.8 + i * 2.8), (2.2 + (i > 1) * .5, -.2, -21.4 + i * 2.8), "#ffffff", ("east", "north", "south", "down"))
    for i in range(3):
        f.card((1.3, -3, -21.3 + i * 2.8), (1.9 + (i > 1) * .5, -1.8, -20 + i * 2.8), "#ffffff", ("east", "north", "south", "up"))
    for line in (((5, -4.6), (2.4, -2), (3.4, .6), (.6, 3.4)), ((.8, -3.4), (-1.8, -1), (-.6, 2)), ((4.6, 2.2), (2.2, 4.8), (2.8, 7.4))):  # cracks
        vein(f, line, hot if line[0][0] == 5 else glow, 1)
    for z1, y1, tips, w in ((-5, 7.4, ((-1.6, 16), (2, 20), (5.6, 17), (8.4, 12)), 4.6),):  # its fins burn: ember, fire, and white-hot tips
        roots = [(z1 + 2.4 * i, y1 - .5 * i) for i in range(4)]
        f.web(roots, tips, w, (dark, coal2), ember, thick=1.7, tip=.36)
        f.web([tuple(a + (b - a) * .8 for a, b in zip(r, t)) for r, t in zip(roots, tips)], [tuple(a + (b - a) * 1.12 for a, b in zip(r, t)) for r, t in zip(roots, tips)], w * .55, hot, thick=2.6)
    tips = ((21, 15.6), (18.4, 7), (18.4, -7), (21, -15.6))
    roots = ((9, 1.6), (9, .6), (9, -.6), (9, -1.6))
    f.web(roots, tips, 4.8, (coal2, coal), ember, True, thick=1.7, tip=.36)
    f.web([tuple(a + (b - a) * .84 for a, b in zip(r, t)) for r, t in zip(roots, tips)], [tuple(a + (b - a) * 1.1 for a, b in zip(r, t)) for r, t in zip(roots, tips)], 2.6, hot, tail=True, thick=2.6)
    f.web([(5.6, -4, -5.4), (5.4, -4.8, -2)], [(15.6, -11.6, 3.8), (11.6, -13.4, 7)], 5, (coal, coal2), glow, mirror=True, thick=1.1, tip=.26)
    f.web([(3.8, -4, 5)], [(8, -9.4, 10.6)], 3.6, (coal, coal2), glow, mirror=True, thick=1, tip=.28)
    for s in (1, -1):  # the largest eyes of all animals
        eye(f, s, 5.1 * s, -.4, -11.2, 4, "#ffd257*11", f.body, (s, .1, -.25), "#4a0f14")
    return f


RARE = {sculpt.__name__: (lambda sculpt=sculpt: finish(sculpt())) for sculpt in
        (miecznik, rekin, karp, samoglow, perloplaw, perlowysmok, krolowasniegu, kowal, gorgona, ichtiozaur)}
