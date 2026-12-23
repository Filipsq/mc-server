"""The shop in the lobby of the volleyball game (Lobby.shopkeeper)."""

import math

from legendy_armor_kit import Piece, turned

from .body import arm, head, rod, trunk, v
from .rig import Figure


def volleyball(p, at, r, colours=("ball_b", "ball_w", "ball_y", "ball_w")):
    """A ball of eight panels from pole to pole, so one sees it turn."""
    at = v(*at)
    p.round("ball_w", at, r * .62, r * 1.7)
    for low, high, wide in ((-.96, -.72, .62), (-.74, -.36, .87), (-.38, .38, 1), (.36, .74, .87), (.72, .96, .62)):
        for i in range(8):
            m, deep = turned(0, 45 * i, 0), r * .4
            p.box(colours[i % len(colours)], at + m @ v(0, r * (low + high) / 2, -(r * wide - deep / 2)), (2 * r * wide * .4142, r * (high - low), deep), m, soft=True)
    return p


def sprzedawca():
    f = Figure("smecz/sprzedawca", "Keeper of the ball shop", 100, 28)
    n = Piece()
    n.box("white", (2.9, 1.5, -1), (4.4, 2.6, 7.4), (0, -9, 0), True).box("ball_b", (2.95, 1.6, -3.4), (4.5, 1.2, 3), (0, -9, 0), True).box("ball_y", (2.9, .4, -1), (4.6, .8, 7.6), (0, -9, 0), True).box("ball_y", (4.9, 1.7, -.4), (.6, .9, 3.4), (20, -9, 0), True)
    rod(n, "white", (2.8, 2.4, .3), (2.8, 6.2, .2), 3.5, pair=True).box("ball_b", (2.8, 5.8, .2), (3.7, .7, 3.7), pair=True)
    rod(n, "peach", (2.8, 5.6, .2), (2.6, 12, 0), 3.4, pair=True)
    n.box("dark", (2.75, 8.4, -.3), (4.1, 3, 4.2), (0, -5, 0), True).box("ball_y", (2.75, 8.4, -2.3), (2.4, 1.6, .7), (0, -5, 0), True)
    n.box("blue_d", (2.6, 11.4, 0), (5, 3.6, 6), (0, 0, 4), True).box("white", (4.95, 11.4, 0), (.5, 3.7, 1.4), (0, 0, 4), True)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "blue", 11.6, 22, 9.2, 5.6, 0, 1.2)
    t.box("ball_y", (0, 15, 0), (9.5, 1.2, 6.5)).box("white", (0, 13.6, 0), (9.4, 1, 6.4)).box("white", (0, 22, 0), (6.4, 1.4, 5.4))
    for x, y, w, h0 in ((0, 19.8, 2.2, .7), (.8, 18.6, .7, 2), (0, 18.6, 2.2, .7), (-.8, 17.5, .7, 2), (0, 16.5, 2.2, .7)):       # number on her shirt (a 5 seen from the front)
        t.box("white", (-x, y, -4.3), (w, h0, .4))
    t.horn(["red"], ((2.6, 22, -3), (1.6, 19.4, -4.8), (0, 18.4, -5)), .6, .6, 4).horn(["red"], ((-2.6, 22, -3), (-1.2, 19.6, -4.8), (0, 18.4, -5)), .6, .6, 4)
    t.box("ball_y", (.4, 17.9, -5.2), (2.4, 1.5, 1.2), (0, 0, -8)).box("black", (.9, 18.3, -5.7), (.8, .6, .3), (0, 0, -8))       # a whistle
    # a net with balls on her back
    volleyball(t, (-2.6, 14.6, 7), 3.5)
    volleyball(t, (3.4, 15.8, 6.8), 3.2, ("ball_y", "ball_w", "red", "ball_w"))
    volleyball(t, (.2, 20.2, 7.2), 3.3, ("ball_b", "ball_w"))
    for s in (1, -1):
        rod(t, "wool", (0, 26, 6.6), (6 * s, 18, 7.6), .6)
        rod(t, "wool", (6 * s, 18, 7.6), (4 * s, 11.6, 7.4), .6)
        rod(t, "wool", (0, 26, 7.4), (3 * s, 18, 10.8), .6)
        rod(t, "wool", (3 * s, 18, 10.8), (2 * s, 11.6, 9), .6)
    rod(t, "wool", (6, 18, 7.6), (-6, 18, 7.6), .5, 7).box("wool", (0, 11.4, 7.8), (8, .6, 4))
    rod(t, "red_d", (0, 26, 6.8), (-3.6, 21.8, -3.2), 1.2, .8)
    f.part("tulow", t, (0, 11.6, 0))
    y = 23
    h = head("peach", "i_blue", "h_blond_d", lashes="h_brown", smile=1.8, eye=(2.2, 4.9), big=1.06, size=(8.4, 8.2, 8), nose=(1.3, 1.4, 1.2))
    h.box("tooth", (0, 1.5, -4.2), (1.7, .7, .3))
    h.box("h_blond", (0, 8.4, .4), (9, 1.8, 8.8)).box("h_blond", (0, 5.4, 4), (8.8, 6.6, 1.6)).box("h_blond", (4.3, 5.6, 1.2), (1.1, 5.6, 5.6), pair=True).horn(["h_blond"], ((1.6, 8.4, -4.2), (3.8, 7.4, -5), (4.8, 3.6, -4.2)), 1.9, .8, 5).horn(["h_blond"], ((1.4, 8.4, -4.2), (-3, 8, -5.2), (-4.8, 4, -4.2)), 2.1, .8, 6)
    h.box("white", (0, 8, -.2), (9.5, 1.8, 9.4)).box("ball_b", (0, 8.4, -6.4), (8.6, .8, 4.4), (8, 0, 0)).box("ball_y", (0, 8.1, -8.4), (8.7, .7, .8), (8, 0, 0)).box("ball_y", (0, 8.1, -4.95), (1.8, 1.8, .4), (0, 0, 45))       # a visor
    h.box("ball_y", (0, 9, 4.8), (2.6, 2.6, 1.6))
    f.part("glowa", h.moved((0, y, -.2)), (0, y, -.2), "tulow")
    k, at = Piece(), v(0, y + 9, 5)
    k.horn(["h_blond", "h_blond", "h_blond_d"], (at, at + (0, 3.4, 4), at + (0, -2, 7), at + (0, -9, 5.6), at + (0, -13, 6.6)), 3.6, 1.2, 9, bulge=.9)
    f.part("kucyk", k, at, "glowa")
    hand = v(9, 22, -8.4)
    r = arm((5.6, 20.4, 0), (10, 15.8, -2.6), hand, "blue", "peach", "peach", grip=(0, 1, 0), w=3.7, band="ball_y", k=.92)
    rod(r, "peach", hand + (-.4, 1, -.6), hand + (-.4, 4.2, -.6), 1)
    f.part("reka_p", r, (5.6, 20.4, 0), "tulow")
    c = hand + (-.4, 8.6, -.6)
    f.part("pilka", volleyball(Piece(), c, 4.3), c)
    l = arm((-5.6, 20.4, 0), (-10.2, 16.4, 1.6), (-6, 13.2, -2.4), "blue", "peach", "peach", grip=(0, -.4, 1), w=3.7, band="ball_y", left=True, k=.92)
    f.part("reka_l", l, (-5.6, 20.4, 0), "tulow")
    # the ball turns on her finger, then she throws it up and catches it on the finger again
    keys = [(0, (0, 0, 0))] + [(5 * i, (0, 90 * i, 0), "lin") for i in range(1, 13)]
    for i in range(1, 9):
        q = i / 8
        keys.append((66 + i * 3, (-90 * i, 1080, 0), (0, 4 * 13 * q * (1 - q), 0), "lin"))
    f.move("pilka", (0, (0, 0, 0)), *keys[1:13], (66, (0, 1080, 0), (0, -1.6, 0)), *keys[13:], (91, (-720, 1080, 0), (0, -1.2, 0), "out"), (96, (-720, 1080, 0)), (99.9, (-720, 1080, 0), "hold"), (100, (0, 0, 0), "hold"))
    f.move("reka_p", (0, (0, 0, 0)), (60, (0, 0, 0)), (66, (-7, 0, 0)), (69, (9, 0, 0), "hit"), (76, (0, 0, 0)), (88, (0, 0, 0)), (91, (-5, 0, 0), "out"), (96, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (62, (0, 0, 0)), (72, (0, 0, -6)), (84, (0, 0, -6)), (96, (0, 0, 0)))
    f.move("tulow", *[(i * 10, (0, 0, 0), (0, 0 if i % 2 else -.5, 0)) for i in range(10)])
    f.move("glowa", (0, (0, 8, 4)), (30, (0, 0, -4)), (58, (4, -12, 4)), (76, (20, -14, 0)), (90, (6, -12, 0)))
    f.move("kucyk", *[(i * 10, (6 if i % 2 else -6, 0, 5 * math.sin(i * 1.2566))) for i in range(10)])
    f.on(69, "odbicie", (9, 28, -9)).on(90, "odbicie", (9, 28, -9))
    return f


FIGURES = {"smecz/sprzedawca": sprzedawca}
