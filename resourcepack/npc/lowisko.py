"""The people of the fishing game "Jak złowić Lewiatana" who are only there (Market.java places them)."""

import math

import numpy as np

from legendy_armor_kit import Piece, along, angles, turned, unit

from .body import (arm, boot, braid, brim, buttons, feather, head, legs, mirrored, rod, trunk, tube, v)
from .rig import Figure


def bones(p, at, k=1.):
    """A skull on crossed bones, looking to the front."""
    x, y, z = at
    for s in (-1, 1):
        p.box("white_d", (x, y - .6 * k, z + .15), (5.6 * k, .8 * k, .4), (0, 0, 28 * s))
    p.box("white", (x, y + .5 * k, z), (3.1 * k, 2.4 * k, .8)).box("white", (x, y - 1.1 * k, z), (1.9 * k, 1.1 * k, .8))
    p.box("black", (x + .75 * k, y + .4 * k, z - .3), (.85 * k, .95 * k, .4), pair=not x)
    return p.box("black", (x, y - .55 * k, z - .3), (.45 * k, .5 * k, .4))


def parrot_body(p, at):
    """The parrot without its head and wings; at: between its feet."""
    at = v(*at)
    p.box("goldy_d", at + (.8, .5, -.4), (.8, 1.1, 1.8), pair=False).box("goldy_d", at + (-.8, .5, -.4), (.8, 1.1, 1.8))
    p.box("red", at + (0, 3.4, .2), (3.8, 4.8, 3.6), (-14, 0, 0)).box("red", at + (0, 5.4, -.4), (3.4, 2.6, 3.2), (-8, 0, 0))
    p.box("ball_y", at + (0, 3.4, -1.7), (2.6, 3.8, .7), (-14, 0, 0))
    for x, mat, long in ((0, "ball_b", 8), (.9, "red_d", 6.6), (-.9, "red_d", 6.6)):
        rod(p, mat, at + (x, 1.8, 1.6), at + (x * 1.5, 1.8 - long * .8, 1.6 + long * .5), 1.1, .5)
    return p


def pirat():
    f = Figure("lowisko/pirat", "Pirate on the raft who sells treasure maps", 160, 28.6)
    n = Piece()
    # one boot with a wide cuff, one leg of wood
    b = Piece()
    b.box("hide_k", (3.3, .45, -1.2), (5, .9, 8), (0, -10, 0)).box("hide", (3.3, 1.8, -1.5), (4.7, 2.2, 6.8), (0, -10, 0))
    b.box("hide", (3.3, 4.6, .4), (4.7, 5, 4.9), (0, -10, 0)).box("hide_d", (3.3, 7.4, .3), (6.4, 2, 6.6), (0, -10, 0))
    b.box("goldy", (3, 3.2, -3.1), (2.2, 1.8, .7), (0, -10, 0)).box("hide_k", (2.95, 3.2, -3.5), (1, .8, .3), (0, -10, 0))
    rod(b, "stripes_r", (3.2, 7.6, .2), (2.9, 12.4, 0), 4.7, 5)
    n.extend(b)
    tube(n, "plank_d", (-3.4, 0, -.2), (-3.2, 6.6, 0), 1.05).round("ironly", (-3.4, .5, -.2), 1.5, 1)
    n.round("plank", (-3.2, 6.7, 0), 2.1, 1.6).round("hide_k", (-3.2, 7.8, 0), 2.7, 1).round("goldy", (-3.2, 6, 0), 1.5, .5)
    rod(n, "stripes_r", (-3.2, 8, 0), (-2.9, 12.4, 0), 4.9, 5.1)
    n.box("stripes_r", (0, 12, 0), (10.6, 3, 6.2))
    f.part("nogi", n)

    t = Piece()
    trunk(t, "white", 12, 23.4, 11.4, 7.4, 3)
    # a long red coat, open over a round belly
    t.box("ruby_c", (4.9, 18, -1.4), (4.2, 11.4, 9), (0, 6, -3), True).box("ruby_c", (0, 18, 4.4), (12.4, 11.8, 2.8))
    t.flare("ruby_c", (0, 13, .6), (12.6, 8.8), (16.4, 13.4), 8.4, .9, sides="ew", folds=2, lining="red_d").flare("ruby_c", (0, 13, .6), (12.6, 8.8), (16.4, 13.4), 8.4, .9, sides="s", folds=3, lining="red_d")
    t.box("goldy", (2.9, 18.2, -6), (.7, 10.4, .7), (0, 6, -3), True)
    buttons(t, "goldy", 4.1, (15.6, 18, 20.4), -6.05, 1.1)
    buttons(t, "goldy", -4.1, (15.6, 18, 20.4), -6.05, 1.1)
    t.box("ruby_c", (4.6, 22.6, -4), (3.4, 3.2, 3), (-12, 0, -24), True).box("goldy", (4.9, 21.2, -5.1), (3.6, .6, 1), (-12, 0, -24), True)
    # sash, belt and a buckle as big as a plate
    t.box("violet", (0, 14, -.4), (12.6, 2.4, 11)).box("hide_k", (0, 12.4, -.4), (12.9, 1.8, 11.4))
    t.box("goldy", (0, 12.6, -6.3), (4.6, 3.8, .9)).box("hide_k", (0, 12.6, -6.7), (2.6, 1.9, .5)).box("goldy", (.4, 12.6, -7), (2, .7, .4))
    t.horn(["violet", "violet_d"], ((-4.8, 13.4, -5.6), (-6.2, 10.4, -6.6), (-5.6, 7, -6.2)), 2.4, 2, 4)
    rod(t, "hide_d", (-5.4, 23.6, -3.4), (5.4, 13.6, -6.4), 1.8, .8)
    # two rolled maps look over his right shoulder
    for x, z, high in ((3.4, 5.8, 29.5), (5.8, 5.4, 27.6)):
        tube(t, "paper", (x, 15, z), (x + 1.2, high, z + .6), 1.25)
        t.round("goldy_d", (x + 1.2, high + .1, z + .6), .75, .3)
        t.round("red", (x + 1.0, high - 3.4, z + .5), 1.5, .8)
    t.round("hide", (4.6, 16.6, 5.8), 3.1, 7).round("hide_d", (4.6, 20, 5.8), 3.4, 1)
    f.part("tulow", t, (0, 12, 0))

    y = 23.8
    h = head("tanned", "i_brown", "h_black", smile=1.7, eye=(2.2, 5), nose=(3, 2.6, 2.8), size=(9, 8.6, 8.4), angry=8, mouth=None, big=1.1)
    # the patch, and the gold in his smile and ear
    h.round("black", (-2.2, 5, -4.75), 1.95, .7, (90, 0, 0)).box("hide_k", (-1.2, 7, -4.5), (6.4, .7, .5), (0, 0, 26)).box("hide_k", (4.6, 5.6, -1.4), (.4, .7, 6.4), (12, 0, 0))
    h.box("black", (.1, 1.5, -5.2), (4.4, 1.7, .6)).box("tooth", (-1, 2, -5.5), (1.2, .8, .3), whole=True).box("goldy", (.4, 1.95, -5.5), (1.2, .9, .3)).box("tooth", (1.5, 2, -5.5), (.8, .8, .3), whole=True)
    h.round("goldy", (5.5, 2.4, .2), 1.2, .5, (0, 0, 90)).round("black", (5.5, 2.4, .2), .6, .6, (0, 0, 90))
    # the black beard
    h.box("h_black", (0, -.2, -3.8), (9.4, 2.6, 3)).box("h_black", (3.9, 1.8, -3.4), (2.2, 3.6, 3), (0, 0, 8), True).box("h_black", (4.6, 4, -1), (1, 5, 3.4), pair=True)
    h.box("h_black", (0, -2.8, -4.4), (8, 3.6, 3.2), (-8, 0, 0)).box("h_black", (0, -5.4, -4.8), (5.6, 3, 2.8), (-14, 0, 0))
    h.horn(["h_black"], ((.4, 3, -5.6), (3.2, 2.5, -6.8), (6.2, 4, -6), (6.6, 5.6, -5.4)), 1.9, .7, 6, True)
    h.box("h_black", (0, 4, 4.1), (9.2, 7, 1.6)).box("h_black", (0, 0, 4.2), (8, 3, 1.5))
    f.part("glowa", h.moved((0, y, -.3)), (0, y, -.3), "tulow")
    # two plaits with red bows hang from the beard and swing
    k = Piece()
    braid(k, "h_black", ((1.8, -5.6, -5.2), (2.4, -8.4, -5.8), (2.1, -11, -5.2)), 2.1, 1.3, 4, "red", True)
    f.part("warkocze", k.moved((0, y, -.3)), (0, y - 5.4, -5.4), "glowa")

    # the hat with three horns, a skull and a feather: it jumps off a bald head when the parrot shouts
    c, m = Piece(), (0, 8.4, .2)
    brim(c, "dark", (0, 8.2, .2), 6.6, 1)
    c.box("dark", (0, 9.8, .4), (9.4, 3.2, 9)).box("dark", (0, 11.8, .5), (7.4, 1.6, 7.2)).box("goldy", (0, 9, .3), (9.7, .9, 9.3))
    for s in (-1, 1):
        c.box("dark", (4 * s, 10.6, -4), (8.6, 4.8, 1), turned(0, 32 * -s, 0) @ turned(-16, 0, 0)).box("goldy", (4 * s, 13.1, -4.6), (8.8, .6, 1.2), turned(0, 32 * -s, 0) @ turned(-16, 0, 0))
        c.box("dark", (6.2 * s, 10.4, 2), (1, 4.4, 9.4), turned(0, 14 * s, 0) @ turned(0, 0, 14 * -s)).box("goldy", (6.8 * s, 12.7, 2), (1.2, .6, 9.6), turned(0, 14 * s, 0) @ turned(0, 0, 14 * -s))
    c.box("dark", (0, 10.6, -6.4), (3.4, 5, 1), (-16, 0, 0))
    bones(c, (0, 11, -7.4), 1.25)
    feather(c, ["red", "ball_y", "ball_b"], ((6, 9.6, 2), (9, 14.4, 4), (8.4, 17.6, 9), (6.4, 15.6, 12.4)), 2.6, 7)
    f.part("kapelusz", c.moved((0, y, -.3)), (0, y + m[1], -.3), "glowa")

    # his right hand shows a map to everybody who comes by
    hand = v(11.6, 16.4, -8.6)
    r = arm((6.9, 21.4, 0), (12.6, 15.4, -1.6), hand, "ruby_c", skin="tanned", grip=(-.25, 1, 0), w=4.9, cuff="goldy", k=1.05)
    f.part("reka_p", r, (6.9, 21.4, 0), "tulow")
    q, a = Piece(), hand + (-.6, 6.6, -.4)
    q.box("paper", a, (10, 8, .5)).box("strawy_d", a + (0, 0, .1), (10.4, 8.4, .3))
    for s in (-1, 1):
        q.round("paper", a + (0, 4.2 * s, 0), .95, 10.8, (0, 0, 90)).round("goldy_d", a + (0, 4.2 * s, 0), .5, 11.4, (0, 0, 90))
    q.box("leafy", a + (-1.4, .4, -.35), (5, 3.6, .3)).box("sand_d", a + (-1, .2, -.3), (6, 4.8, .3)).box("teal", a + (3.4, -2, -.3), (1.6, .5, .3), (0, 0, 14)).box("teal", a + (3, 2.4, -.3), (1.8, .5, .3), (0, 0, -10))
    for x, z in ((3.6, .8), (2.5, .1), (1.4, .5)):
        q.box("hide_k", a + (x, z - .4, -.5), (.6, .4, .3), (0, 0, 20))
    for s in (-1, 1):
        q.box("red", a + (-1, .8, -.6), (2.6, .7, .3), (0, 0, 45 * s))
    f.part("mapa", q, hand, "reka_p")

    # instead of the left hand: a hook, on the hip
    e, w = v(12.6, 15.6, .6), v(9.4, 16.4, -6.4)
    l = arm((6.9, 21.4, 0), e, w, "ruby_c", skin="tanned", w=4.9, cuff="goldy", hand="goldy_d", k=.7)
    way = unit(w - e)
    tube(l, "goldy_d", w - way * .6, w + way * 1.2, 2.3)
    l.horn(["ironly", "ironly", "ironly", "bright"], (w + way * 1, w + way * 3, w + way * 4 + (-1.4, 1.6, 0), w + way * 3 + (-1.6, 4.4, 0), w + (1, 5.4, -1.6)), 1.5, .7, 9)
    f.part("reka_l", mirrored(l), (-6.9, 21.4, 0), "tulow")

    # the parrot on his left shoulder
    at = v(-8.6, 24, .6)
    f.part("papuga", parrot_body(Piece(), at), at, "tulow")
    neck, g = at + (0, 6.2, -.6), Piece()
    g.box("red", neck + (0, 1.5, -.1), (3.4, 3.4, 3.6)).box("white", neck + (0, 1.5, -.9), (3.6, 1.8, 1.7)).box("red_d", neck + (0, 3.4, .4), (1.4, 1.2, 2.4), (-20, 0, 0)).box("ball_y", neck + (0, 4, 1.4), (1, 2, .7), (-40, 0, 0))
    for s in (-1, 1):
        g.box("black", neck + (1.8 * s, 1.8, -.9), (.3, .9, .9)).box("bright", neck + (1.95 * s, 2.1, -1.1), (.2, .35, .35), whole=True)
    g.horn(["dark", "dark", "black"], (neck + (0, 1.8, -1.6), neck + (0, 1.5, -3.2), neck + (0, .1, -3.6)), 1.9, .8, 4)
    f.part("dziob", g, neck, "papuga")
    j = Piece().box("dark_d", neck + (0, .3, -2), (1.2, .6, 1.8), (10, 0, 0))
    f.part("zuchwa", j, neck + (0, .5, -1.2), "dziob")
    for s, name in ((1, "skrzydlo_p"), (-1, "skrzydlo_l")):
        o, i = at + (1.9 * s, 5, .2), Piece()
        i.box("red", o + (.3 * s, -1.2, .4), (.8, 2.8, 3.4), (-16, 0, 0)).box("ball_y", o + (.3 * s, -2.8, 1.1), (.75, 1.2, 3), (-16, 0, 0)).box("ball_b", o + (.3 * s, -4.2, 1.7), (.7, 2.2, 2.6), (-16, 0, 0))
        f.part(name, i, o, "papuga")

    # He rocks on his wooden leg and shows the map. At 96 the parrot shouts into his ear: he starts, the hat flies up and lands.
    f.move("tulow", *[(i * 16, (0, 0, 1.6 if i % 2 else -1.6), (0, -.3 if i % 2 else 0, 0)) for i in range(6)],
           (95, (0, 0, -1)), (99, (-5, 0, 5), (0, .7, 0), "out"), (112, (3, 0, 0)), (130, (0, 0, 0)), (146, (0, 0, 1)))
    f.move("glowa", (0, (4, -8, 0)), (26, (10, -20, 3)), (52, (0, 6, -3)), (78, (-3, 12, 0)), (95, (0, 4, 0)), (99, (-10, -14, 9), "out"), (108, (0, 10, 0)),
           (118, (4, 34, 4)), (138, (4, 34, 4)), (150, (2, 0, 0)))
    f.move("warkocze", *[(i * 16, (5 if i % 2 else -4, 0, 4 if i % 2 else -4)) for i in range(6)], (99, (26, 0, 0), "out"), (108, (-10, 0, 0)), (120, (6, 0, 4)), (140, (-3, 0, -3)))
    f.move("kapelusz", (0, (0, 0, 0)), (95, (0, 0, 0)), (102, (-14, 0, -10), (0, 8.2, 1), "out"), (110, (6, 0, 4), (0, 0, 0), "hit"), (113, (-3, 0, -2), (0, .8, 0), "out"), (117, (0, 0, 0)))
    f.move("reka_p", (0, (0, 0, 0)), (24, (6, 0, 3)), (50, (-3, 0, -2)), (76, (4, 0, 2)), (95, (0, 0, 0)), (100, (22, 0, 12), "out"), (114, (-4, 0, 0)), (130, (0, 0, 0)))
    f.move("mapa", (0, (0, 0, 0)), (24, (-6, 0, 6)), (50, (3, 0, -8)), (76, (-4, 0, 4)), (95, (0, 0, 0)), (101, (-18, 0, -16), "out"), (112, (6, 0, 6)), (124, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (95, (0, 0, 0)), (100, (10, 0, -16), "out"), (112, (0, 0, 0)), (122, (18, 0, -6)), (128, (10, 0, -4)), (134, (18, 0, -6)), (146, (0, 0, 0)))
    f.move("papuga", (0, (0, 0, 0)), (20, (0, -14, 0)), (40, (0, 10, 4)), (60, (0, 0, 0)), (84, (-8, -30, 0)), (94, (-14, -40, 0)), (97, (12, -40, 0), (0, .8, 0), "hit"), (110, (8, -40, 0)), (124, (0, 0, 0)))
    f.move("dziob", (0, (0, 0, 0)), (12, (0, 30, 12)), (24, (0, 30, 12)), (30, (0, -20, -10)), (46, (0, -20, -10)), (54, (24, 0, 0)), (60, (0, 0, 0)), (90, (-16, 0, 0)), (97, (10, 0, 0), "hit"), (112, (4, 0, 0)), (126, (0, 20, 16)), (146, (0, 20, 16)))
    f.move("zuchwa", (0, (0, 0, 0)), (94, (0, 0, 0)), (96, (34, 0, 0)), (100, (4, 0, 0)), (103, (34, 0, 0)), (108, (0, 0, 0)))
    for s, name in ((1, "skrzydlo_p"), (-1, "skrzydlo_l")):
        f.move(name, (0, (0, 0, 0)), (93, (0, 0, 0)), (97, (0, 0, 96 * s), "out"), (100, (0, 0, 30 * s)), (103, (0, 0, 100 * s)), (106, (0, 0, 30 * s)), (109, (0, 0, 90 * s)), (116, (0, 0, 0)))
    return f


# ---- the tavern of the settlement: a cook who fights with his own soup --------------------------------------------


BAR = 16            # the top of the bar; its near edge is 14 pixels in front of him


def upright(way, was):
    """The turn that swings a ladle from one way to another and keeps its bowl open to the top."""
    def frame(d):
        d = unit(d)
        up = unit(v(0, 1, 0) - d[1] * d)
        return np.stack([d, up, np.cross(d, up)], 1)
    return frame(way) @ frame(was).T


def karczmarz():
    f = Figure("lowisko/karczmarz", "Cook in the tavern of the settlement", 160, 29.4)
    n = Piece()
    boot(n, 3.1, mat="hide_k", sole="black", high=4.6, w=4.8)
    legs(n, 3.1, 12, "denim", foot=4.8, w=5, d=5.4)
    f.part("nogi", n)

    t = Piece()
    trunk(t, "stripes_h", 11.8, 23.6, 12.4, 7.6, 3.4)
    # a white apron with an anchor, a red neckerchief, a checked cloth over the string
    t.box("white", (0, 14.6, -5.9), (10.6, 7.6, 1.1)).box("white", (0, 9.4, -5.6), (11.2, 4.6, 1), (5, 0, 0)).box("white", (0, 19.8, -5.3), (7, 4.6, 1.1), (-4, 0, 0))
    t.box("white_d", (0, 12, -.4), (13, 1.3, 11)).box("white_d", (0, 9.2, -6.2), (6.6, 3, .5), (5, 0, 0))
    rod(t, "white", (3, 21.6, -5), (4.2, 24, -.6), 1.4, .8, pair=True)
    t.box("blue_d", (0, 18.6, -6), (.8, 4.4, .5)).box("blue_d", (0, 19.8, -6), (2.8, .8, .5)).box("blue_d", (0, 21, -5.9), (1.5, 1.3, .5)).box("blue_d", (1.3, 17, -6), (2, .8, .5), (0, 0, 34), True)
    t.box("red", (0, 23.3, -3.2), (7.6, 1.9, 2.2)).box("red", (0, 23.7, .6), (8, 1.7, 7)).box("red_d", (0, 22.8, -4.7), (1.8, 1.7, 1.1)).box("red", (1.4, 21.4, -5.3), (1.5, 3, .7), (0, 0, 24), True)
    t.box("plaid", (-6.7, 10.4, -.8), (.9, 6, 4.6), (0, 0, -4)).box("plaid", (-6.4, 12.8, -.8), (1.6, 1, 4.8))
    f.part("tulow", t, (0, 11.8, 0))

    y = 24
    h = head("peach", "i_blue", "h_red", smile=1.8, eye=(2.2, 5.2), nose=(3, 2.4, 2.6), size=(9.4, 8.6, 8.6), mouth=None, big=1.08)
    h.box("peach_d", (3.2, 3, -4.5), (2, 1.5, .5), pair=True)
    # a moustache like two waves
    h.horn(["h_red"], ((.2, 3.1, -5.2), (3.4, 1.2, -7), (7.6, 2.2, -6.2), (7.8, 6, -5.2)), 2.7, .9, 7, True)
    h.box("h_red_d", (0, 3, -5.4), (2, 1.6, 1.6)).box("black", (0, 1.3, -4.6), (2.6, .8, .5)).box("lips", (0, .8, -4.8), (1.8, .6, .5)).box("h_red", (0, -.7, -4.8), (2.2, 1.6, 1.2), (-10, 0, 0))
    h.box("h_red", (0, 4.2, 4.3), (9.6, 5.6, 1.4)).box("h_red", (4.8, 4.6, 1.4), (1, 4.6, 5), pair=True)
    f.part("glowa", h.moved((0, y, -.3)), (0, y, -.3), "tulow")

    # the hat, as high as he is proud of it
    c = Piece()
    c.round("white", (0, 9.6, .1), 5.3, 4).round("white_d", (0, 7.9, .1), 5.5, 1)
    c.round("white", (.4, 13.2, .4), 6.6, 3.8, (4, 0, -5)).round("white", (1, 16.2, .9), 7.2, 3, (7, 0, -9)).round("white", (1.4, 18.4, 1.2), 5.4, 2, (9, 0, -12))
    for i in range(7):
        a = math.radians(i * 30 - 90)
        c.box("white_d", (math.sin(a) * 6.35, 12.6, .3 - math.cos(a) * 6.35), (.5, 3, .5), (0, -math.degrees(a), 0))
    f.part("czapka", c.moved((0, y, -.3)), (0, y + 8.2, -.3), "glowa")

    # his right hand stirs with a long ladle
    pot, hand = v(4.6, BAR, -21.8), v(9.6, 26.9, -13.4)
    tip = pot + (.4, 4.9, .2)
    way, long = unit(tip - hand), float(np.linalg.norm(tip - hand))
    r = arm((6.9, 21.6, 0), (12.6, 19.4, -5.6), hand, "stripes_h", skin="peach", grip=-way, w=5, rolled=True, k=1.05)
    r.box("blue_d", (13.8, 23.2, -9), (.5, 2.4, .7), (0, 0, 14)).box("blue_d", (13.7, 22.4, -9), (.5, .7, 2), (0, 0, 14))
    f.part("reka_p", r, (6.9, 21.6, 0), "tulow")
    q = Piece()
    tube(q, "plank", hand - way * 3.4, tip - way * 1.2, .75).round("plank_d", hand - way * 3.6, 1.1, 1, along(way))
    q.round("ironly", tip, 2.3, 1.9).round("amber", tip + (0, 1, 0), 1.8, .3)
    f.part("chochla", q, hand, "reka_p")

    # the left one rests on his belly
    l = arm((-6.9, 21.6, 0), (-13, 16.4, 1), (-7.6, 14.2, -7.6), "stripes_h", skin="peach", flat=(.5, 0, 1), left=True, w=5, rolled=True, k=1.05)
    f.part("reka_l", l, (-6.9, 21.6, 0), "tulow")

    # on the bar: the copper pot, a fish that waits for its turn, bowls
    g = Piece()
    g.round("ironly_d", pot + (0, .5, 0), 5.4, 1).round("coppery", pot + (0, 4.1, 0), 6.7, 6.4).round("coppery", pot + (0, 1.4, 0), 6.2, 1.2).round("ironly", pot + (0, 7.6, 0), 7.1, 1)
    g.round("amber", pot + (0, 8.05, 0), 6, .4)
    for x, z, m in ((-2.6, 1.8, "leafy"), (2.4, 2.6, "berry"), (-1.4, -3, "berry"), (3, -2.2, "leafy")):
        g.box(m, pot + (x, 8.3, z), (1.5, .5, 1.3), (0, 40 * x, 8))
    for s in (-1, 1):
        g.box("ironly_d", pot + (7.4 * s, 5.8, 0), (1.4, 1, 4.6)).box("ironly_d", pot + (8.4 * s, 5.8, 0), (1, 1, 3))
    board = v(-9.6, BAR + .5, -22)
    g.box("plank", board, (10.6, 1, 6.4), (0, 8, 0))
    g.box("teal", board + (.6, 1.5, 0), (5.6, 1.6, 2.6), (0, 8, 0)).box("white", board + (.6, .9, -.2), (4.8, .8, 2.4), (0, 8, 0)).box("teal_d", board + (4.4, 1.4, -.5), (2.2, .9, 3.4), (0, 8, 0)).box("teal_d", board + (-2.8, 1.5, .4), (1.6, 1.4, 2.2), (0, 8, 0)).box("black", board + (-2.6, 2.1, -.9), (.6, .5, .4), (0, 8, 0))
    g.round("ball_y", board + (-1, 2.5, 1.4), 1.2, .5, (0, 0, 8)).round("ball_y", board + (1.8, 2.5, .2), 1.2, .5, (0, 0, -6))
    f.part("lada", g, (0, BAR, -22))

    # and one that does not want to wait
    at, k = pot + (0, 4, 0), Piece()
    k.box("ball_b", at, (2.2, 3, 5.2)).box("ball_w", at + (0, -.9, -.3), (2.3, 1.3, 4.4)).box("ball_b", at + (0, .1, -3), (1.7, 2, 1.2)).box("ball_y", at + (0, 1.9, .3), (.6, 1.4, 2.6), (-14, 0, 0))
    k.box("ball_y", at + (0, .9, 3.6), (.7, 2.6, 2), (40, 0, 0)).box("ball_y", at + (0, -.9, 3.6), (.7, 2.6, 2), (-40, 0, 0)).box("white", at + (1.1, .6, -1.9), (.4, 1.2, 1.2), pair=False).box("black", at + (1.3, .6, -2), (.3, .7, .7))
    k.box("white", at + (-1.1, .6, -1.9), (.4, 1.2, 1.2)).box("black", at + (-1.3, .6, -2), (.3, .7, .7))
    f.part("rybka", k, at, "lada")

    # He stirs, tastes, and the fish jumps for it: the hat flies up, the ladle sends the fish back.
    sip = turned(2, -9, 0)
    mouth = v(1.2, y + 2.2, -8.7)
    lifted = v(6.9, 21.6, 0) + sip @ (hand - (6.9, 21.6, 0))
    taste = angles(sip.T @ upright(mouth - lifted, tip - hand))
    f.move("reka_p", *[(i * 8, *((((3, 0, 0),), ((0, 4, 0),), ((-3, 0, 0),), ((0, -4, 0),))[i % 4])) for i in range(8)],
           (65, (9, -2, 0)), (74, (2, -9, 0)), (90, (2, -9, 0)), (97, (20, -4, 18), "out"), (102, (24, 2, 4)), (106, (4, -2, -4), "hit"), (114, (12, 0, 2)), (124, (16, 0, 6)), (134, (10, 0, 4)), (146, (3, 0, 0)))
    f.move("chochla", (0, (0, 0, 0)), (64, (0, 0, 0)), (75, taste), (90, taste), (97, (60, 0, 0), "out"), (102, (78, 0, 0)), (106, (12, 0, 0), "hit"), (115, (50, 0, 0)), (124, (50, 0, 0)), (138, (0, 0, 0)))
    f.move("glowa", (0, (-6, -8, 0)), (16, (-8, -14, 3)), (32, (-6, -8, 0)), (48, (-8, -14, -3)), (64, (-4, -8, 0)), (74, (8, -6, 0)), (82, (3, -4, 5)), (90, (0, 0, -4)),
           (96, (12, -10, 8), "out"), (102, (10, -12, 6)), (106, (-10, -14, 0), "hit"), (117, (0, 10, 6)), (126, (0, 10, -6)), (138, (-4, 0, 0)))
    f.move("czapka", (0, (0, 0, 0)), (92, (0, 0, 0)), (99, (-10, 0, 12), (0, 6.4, .6), "out"), (107, (0, 0, 0), (0, 0, 0), "hit"), (110, (0, 0, -3), (0, .7, 0), "out"), (114, (0, 0, 0)))
    f.move("tulow", (0, (0, 0, 0)), (16, (-1, 0, 1), (0, -.2, 0)), (32, (0, 0, 0)), (48, (-1, 0, -1), (0, -.2, 0)), (64, (0, 0, 0)), (76, (2, 0, 0)), (90, (0, 0, 0)), (96, (7, -4, 0), (0, .4, 0), "out"), (102, (6, -4, 0)), (106, (-4, -6, 0), "hit"), (119, (1, 4, 0)), (140, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (32, (2, 0, -2)), (64, (0, 0, 0)), (92, (0, 0, 0)), (97, (14, 0, -34), "out"), (106, (8, 0, -24)), (118, (0, 0, 0)), (124, (6, 0, -3)), (130, (0, 0, 0)), (136, (6, 0, -3)), (142, (0, 0, 0)))
    f.move("rybka", (0, (0, 0, 0)), (89, (0, 0, 0)), (92, (60, 0, 0), (0, 5, 0), "lin"), (99, (150, 0, 0), (0, 18, 0), "out"), (102, (190, 0, 0), (0, 17, 0)), (107, (360, 0, 0), (0, 0, 0), "hit"), (107.1, (0, 0, 0), "hold"))
    for tick in (4, 44, 118, 146):
        f.on(tick, "dym", pot + (0, 11, 0))
    f.on(91, "plusk", pot + (0, 9, 0)).on(107, "plusk", pot + (0, 9, 0)).on(103, "stuk", pot + (0, 22, 0)).on(84, "blysk", (0, 30, -9))
    return f


FIGURES = {"lowisko/pirat": pirat, "lowisko/karczmarz": karczmarz}
