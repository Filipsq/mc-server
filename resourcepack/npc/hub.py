"""The people of the hub itself. Everybody else who stands there comes from the game whose entrance it is."""

import math

from legendy_armor_kit import Piece, along, turned, unit

from .body import (arm, boot, brim, buttons, fist, head, legs, palm, rod, trunk, tube, v)
from .rig import Figure


def little_fish(p, at, back="autumn", belly="white"):
    """A fish as long as a hand, its nose up."""
    at = v(*at)
    p.box(back, at, (1.6, 4.4, 2.7)).box(belly, at + (0, .2, -1.2), (1.4, 3.4, .8)).box(back, at + (0, 2.4, 0), (1.3, 1.4, 1.9))
    p.box("white", at + (0, .9, 0), (1.8, .8, 2.9)).box("white", at + (0, -1.2, 0), (1.7, .7, 2.7))
    p.box("bright", at + (.85, 1.9, -.2), (.3, .9, .9), pair=False, whole=True).box("black", at + (1, 1.9, -.2), (.3, .5, .5))
    p.box("bright", at + (-.85, 1.9, -.2), (.3, .9, .9), whole=True).box("black", at + (-1, 1.9, -.2), (.3, .5, .5))
    p.box(back, at + (0, 0, 1.9), (.6, 2.4, 1.6), (18, 0, 0)).box(back, at + (0, -3, .9), (.6, 2.4, 1.3), (-28, 0, 0)).box(back, at + (0, -3, -.9), (.6, 2.4, 1.3), (28, 0, 0))
    return p


# ---- at the pier of the fishing game: he fishes in his own bucket, and something bites -------------------------------


def rybak():
    f = Figure("hub/rybak", "Fisherman at the pier", 140, 28.6)
    n = Piece()
    boot(n, 3.3, mat="teal_d", sole="hide_k", high=8.4, w=4.9, cuff="teal", toe=-10)
    legs(n, 3.1, 12, "denim_d", w=4.6, foot=8.6)
    n.flare("ball_y", (0, 13.4, .2), (11.6, 8), (15.4, 12.4), 6.4, .9, sides="sew", folds=3, lining="ochre_d")
    n.box("ball_y", (4.6, 10.2, -5), (5.4, 6.6, .9), (-19, 4, 4), True).box("ochre", (2.1, 10.2, -5.35), (.9, 6.4, .8), (-19, 0, 4), True)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "ball_y", 12, 23.2, 11.8, 7.6, 1.6)
    t.box("ochre", (0, 17.8, -5), (1.7, 11, 1), (-3, 0, 0))
    buttons(t, "teal_d", 2.6, (15, 18, 21), -5.3, 1.3)
    t.box("stripes", (0, 22.9, -3.3), (5, 2.6, 1.8), (-10, 0, 0)).box("ball_y", (3.4, 23.4, -2.2), (3.4, 2.4, 4.6), (0, 0, -16), True).box("ball_y", (0, 23.7, 3), (8.6, 2.6, 2.6), (8, 0, 0))
    t.box("ochre", (3.8, 14.2, -4.9), (3.6, .9, 1), (0, 6, 0), True).box("ball_y", (3.8, 13, -4.8), (3.4, 2, .9), (0, 6, 0), True)       # pockets
    for i in range(9):      # a coil of rope from his left shoulder to the right hip
        a, b = (v(-5.6 + 11.6 * k, 24.2 - 11.8 * k, -4.4 - 1.6 * math.sin(math.pi * k)) for k in (i / 9, (i + 1) / 9))
        rod(t, "sand" if i % 2 else "sand_d", a, b, 1.7, 1.5, .4)
    rod(t, "sand_d", (-5.6, 24.4, -4), (-5.4, 24.6, 3.6), 1.7, 1.5)
    rod(t, "sand_d", (-5.4, 24.6, 3.8), (6, 12.6, 4.8), 1.7, 1.5)
    f.part("tulow", t, (0, 12, 0))
    y = 23.8
    h = head("tanned", "i_blue", "h_white", smile=1.2, eye=(2.2, 5), nose=(2.6, 2.4, 2.3), size=(8.8, 8.4, 8.2), mouth=None)
    # a beard like foam
    h.box("h_white", (0, 1.4, -3.9), (8.8, 3.6, 2)).box("h_white", (0, -1.2, -4.4), (7.4, 3.6, 2.4), (-8, 0, 0)).box("h_white", (0, -3.8, -4.6), (5, 3.2, 2.2), (-14, 0, 0)).box("h_white_d", (0, -5.6, -4.3), (2.6, 2, 1.7), (-16, 0, 20))
    h.box("h_white", (4.3, 3, -1.6), (1.2, 5, 4), pair=True).box("h_white_d", (2.4, -2.6, -5.4), (1.3, 4, .8), (-10, 0, 10), True)
    h.horn(["h_white"], ((.3, 2.9, -5.2), (2.8, 2.8, -6), (4.8, 1, -5.2)), 2, .9, 5, True).box("lips", (0, 1.5, -5.1), (2.2, .7, .4)).box("h_white", (0, 4, 4.1), (8.8, 5.4, 1.2))
    # the yellow hat of the storm: short in front, long over the neck
    brim(h, "ball_y", (0, 8, .4), 6.9, 1, (-5, 0, 0)).box("ball_y", (0, 6.7, 6.6), (9.4, .9, 6), (-32, 0, 0)).box("ball_y", (4.4, 6.8, 5.6), (3.4, .9, 6), (-30, 30, -10), True)
    h.box("ochre", (0, 9, .3), (9.3, 1.5, 9.1), (-5, 0, 0)).box("ball_y", (0, 10.6, .4), (8.8, 2.4, 8.6), (-5, 0, 0)).box("ball_y", (0, 12.2, .6), (6.8, 1.6, 6.6), (-5, 0, 0)).box("ochre", (0, 11, .4), (1.2, 2.6, 8.9), (-5, 0, 0))
    h.box("ochre", (0, 9.6, -4.6), (2.6, 2.4, .6), (-5, 0, 0)).box("teal_d", (0, 9.6, -5), (1, 1.6, .4), (-5, 0, 0)).box("teal_d", (0, 9, -5), (2, .6, .4), (-5, 0, 0))      # an anchor
    f.part("glowa", h.moved((0, y, -.3)), (0, y, -.3), "tulow")
    # his right hand holds the rod, its line ends in the bucket
    hand, tip = v(8.2, 16.6, -9.2), v(12.6, 38.6, -15)
    way = unit(tip - hand)
    r = arm((6.8, 21.4, 0), (11.4, 15.6, -2.6), hand, "ball_y", skin="tanned", grip=way, w=4.7, cuff="ochre", k=1.05)
    rod(r, "sand_d", hand - way * 7, hand + way * 3.4, 1.7)
    tube(r, "ironly_d", hand - way * 7.6, hand - way * 6.6, 1.2)
    rod(r, "red", hand + way * 3.2, hand + way * 12, 1.1)
    rod(r, "white", hand + way * 12, hand + way * 13.4, 1.2)
    rod(r, "red", hand + way * 13.4, tip, .85)
    for q in (8, 16, 22.4):
        r.box("goldy", hand + way * q + (0, 0, -.5), (.6, 1, 1.1), along(way))
    m = along(way)
    r.round("ironly", hand + way * 5.2 + (0, -.6, -1.9), 1.9, 1.7, m @ turned(0, 0, 90)).round("goldy", hand + way * 5.2 + (0, -.6, -1.9), 1.1, 2.1, m @ turned(0, 0, 90))
    f.part("reka_p", r, (6.8, 21.4, 0), "tulow")
    w = v(12.6, 0, -15)     # where the bucket stands
    z = Piece()
    rod(z, "white", tip, w + (0, 8.4, 0), .32)
    f.part("zylka", z, tip)
    s = Piece()
    s.round("white", w + (0, 8.2, 0), 1.15, .9).round("red", w + (0, 9.1, 0), 1.15, 1).round("red", w + (0, 9.9, 0), .7, .7).box("red", w + (0, 10.8, 0), (.4, 1.4, .4))
    f.part("splawik", s, w + (0, 8.2, 0))
    k = Piece()
    for i in range(8):
        a = math.radians(45 * i)
        x, d = math.sin(a), math.cos(a)
        k.box("plank" if i % 2 else "plank_d", w + (x * 4.1, 4.1, d * 4.1), (3.7, 8.2, .9), turned(0, 45 * i, 0) @ turned(4, 0, 0))
    k.round("plank_d", w + (0, .5, 0), 3.8, 1).round("ironly_d", w + (0, 2, 0), 4.85, .9).round("ironly_d", w + (0, 6.4, 0), 5.15, .9)
    k.round("ball_b", w + (0, 7, 0), 4, .6).box("white", w + (1.6, 7.35, 1), (1.6, .2, .6), (0, 20, 0)).box("white", w + (-1.8, 7.35, -1.2), (1.3, .2, .5), (0, -30, 0))
    f.part("wiadro", k, w + (0, 4, 0))
    f.part("ryba", little_fish(Piece(), w + (0, 3.6, 0)), w + (0, 3.6, 0))
    # his left hand rests on the hip until the fish jumps
    l = arm((-6.8, 21.4, 0), (-12.4, 16.2, 1.2), (-6.8, 13.2, -3.4), "ball_y", skin="tanned", grip=(.4, -.2, -1), w=4.7, cuff="ochre", left=True, k=1.05)
    f.part("reka_l", l, (-6.8, 21.4, 0), "tulow")
    f.breathe("tulow", .3, 1, slow=2)
    # the float dances, goes under, and then the fish leaps out of the bucket and back into it
    f.move("splawik", *[(i * 8, (0, 0, 7 if i % 2 else -7), (0, .35 if i % 2 else 0, 0)) for i in range(9)], (74, (0, 0, 0), (0, -1.8, 0), "hit"), (84, (0, 0, 0), (0, -1.8, 0)), (92, (0, 0, 9), (0, .8, 0), "out"), (104, (0, 0, -8), (0, .4, 0)), (120, (0, 0, 7), (0, .2, 0)))
    f.move("ryba", (0, (0, 0, 0)), (77.9, (0, 0, 0)), (78, (0, 0, 0)),
           *[(78 + 3 * i, (-24 * i, 200 * i / 8, 0), (-3.2 * math.sin(math.pi * i / 8), 88 * i / 8 * (1 - i / 8), 0), "lin") for i in range(1, 9)],
           (102.1, (0, 0, 0), "hold"))
    f.move("glowa", (0, (6, -10, 0)), (34, (4, -16, 3)), (66, (8, -20, 0)), (78, (6, -22, 0)), (88, (-16, -22, -4), "out"), (100, (6, -22, 4)), (118, (-3, 0, 0)))
    f.move("reka_p", (0, (0, 0, 0)), (72, (0, 0, 0)), (78, (-1.4, 0, 0), "hit"), (86, (1.6, 0, .6), "out"), (104, (0, 0, 0)))
    f.move("zylka", (0, (0, 0, 0)), (72, (0, 0, 0)), (78, (0, 0, 0), (0, -.9, 0), "hit"), (86, (.6, 0, 0), (0, .3, .3), "out"), (104, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (78, (0, 0, 0)), (87, (34, 0, -22), "out"), (98, (30, 0, -16)), (114, (0, 0, 0)))
    f.on(78, "plusk", w + (0, 8, 0)).on(101, "plusk", w + (0, 8, 0))
    return f


FIGURES = {"hub/rybak": rybak}
