"""The keepers of the hunters' stalls (HuntGame.Shopkeeper). They stand behind a counter that is TOP pixels high at the size the
plugin draws them: what lies on it starts there, their legs are hardly seen."""

import math

from legendy_armor_kit import Piece, along, turned, unit

from .body import (arm, ball, boot, braid, brim, buttons, feather, fist, head, leaf, legs, mirrored, palm, rod, trunk, tube, v)
from .rig import Figure

TOP = 10.7


# ---- the weapons: an old hunter who looks after every rifle ------------------------------------------------


def rusznikarz():
    f = Figure("lowcy/rusznikarz", "Gunsmith of the hunters", 110, 29)
    n = Piece()
    boot(n, 3.1, mat="hide_d", high=7, w=4.7, cuff="hide")
    legs(n, 3, 12, "mossy_d", w=4.8, foot=7.4)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "plaid", 11.8, 23, 11.4, 7, 1.6)
    t.box("hide", (0, 15, -4.6), (8.6, 8.4, 1)).box("hide", (0, 20.4, -4.2), (6, 3.4, 1), (-4, 0, 0)).box("hide_d", (0, 13.4, -5.3), (6, 3.4, .8)).box("goldy", (2.6, 14.6, -5.6), (.8, .8, .4), pair=True)
    rod(t, "hide", (2.6, 21.8, -4.2), (4, 23.6, 0), 1.3, .8, pair=True)
    rod(t, "hide_d", (5.8, 22.4, -4), (-5.6, 13.2, -5.4), 2.3, 1)
    for i in range(5):      # brass cartridges in his belt
        k = .12 + i * .19
        t.box("goldy", (5.8 - 11.4 * k, 22.4 - 9.2 * k, -5 - 1.2 * k), (.95, 2.4, .95), (0, 0, -50)).box("coppery", (5.8 - 11.4 * k + .9, 22.4 - 9.2 * k + .8, -5 - 1.2 * k), (.8, .8, .8), (0, 0, -50))
    t.box("hide_d", (0, 12, 0), (12.2, 2, 9.8)).box("goldy", (0, 12, -5.4), (2.6, 2.4, .7))
    t.box("plaid", (0, 23.3, .4), (8, 1.8, 6.8)).box("plaid", (2, 22.8, -3.6), (3.2, 1.8, 1.2), (0, 0, -24), True)
    f.part("tulow", t, (0, 11.8, 0))
    y = 24
    h = head("tanned", "i_brown", "h_grey", smile=.9, eye=(2.2, 4.9), nose=(2.4, 2.1, 2), size=(8.8, 8.4, 8.4), mouth=None)
    h.horn(["h_grey", "h_grey", "h_grey_d"], ((.3, 2.7, -5), (2.8, 2.3, -6.3), (4.6, .2, -5.4), (5.2, -2.4, -4.4)), 2.4, 1, 6, True, bulge=.5)
    h.box("h_grey", (0, 2.6, -5), (2.4, 1.6, 1.4)).box("lips", (0, 1.2, -4.4), (2, .7, .5)).box("h_grey", (4.3, 3.2, -1.6), (1, 5, 3.6), pair=True).box("h_grey", (0, 3.4, 4.2), (8.8, 5.6, 1.2)).box("tanned_d", (0, .6, -4.3), (3, .8, .5))
    brim(h, "hide", (0, 8.6, .1), 7.8, 1, (-4, 0, 0)).box("hide", (5.8, 9.4, .4), (3.4, .9, 10.6), (-4, 0, 24), True)
    h.box("hide", (0, 10.8, .4), (8.8, 4, 8.8), (-5, 0, 0)).box("hide", (2.4, 13, .7), (3.6, 1.6, 8), (-5, 0, -10), True).box("hide_d", (0, 12.6, .7), (3, 1, 7.6), (-5, 0, 0)).box("hide_d", (0, 9.6, .3), (9.1, 1.5, 9.1), (-5, 0, 0))
    for i in range(5):      # teeth on the band
        h.box("tooth", (-3.4 + 1.7 * i, 9.3, -4.6), (.9, 1.3, .6), (0, 0, 45))
    feather(h, ["autumn", "autumn", "h_white"], ((4.6, 10, 1), (6.6, 14.6, 3), (6, 17.4, 7)), 2.4, 6, side=(1, 0, .2))
    feather(h, ["teal", "teal_d"], ((4.7, 10, 0), (7, 13, 1), (7.4, 15, 4)), 1.9, 5, side=(1, 0, .2))
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    # a long rifle rests in his left hand, the right one runs a cloth along the barrel
    a, b = v(-9.6, 16.2, -9.4), v(14, 26.4, -10.4)
    way, up = unit(b - a), v(0, .2, -1)
    l = arm((-7, 21.4, 0), (-10.6, 15.4, -2.4), (-6, 17.4, -9.6), "plaid", skin="tanned", grip=way, w=4.7, left=True, rolled=True, k=1.05)
    s = lambda q, o=0, z=0: a + way * q + v(-way[1], way[0], 0) * o + v(0, 0, z)
    rod(l, "plank_d", s(-6.5, -2), s(.6, -.2), 3.6, 2, side=(0, 0, 1)).box("goldy", s(-6.7, -2.1), (4, .9, 2.4), along(way))
    rod(l, "plank_d", s(-1), s(13), 2.4, 2, side=(0, 0, 1))
    rod(l, "ironly_d", s(3), s(25.6, .8), 1.6, 1.6)
    rod(l, "goldy", s(12.6, .4), s(13.8, .4), 2.6, 2.4)
    rod(l, "goldy", s(24.6, .8), s(26, .8), 2.2, 2.2)
    rod(l, "black", s(25.6, .8), s(26.2, .8), 1, 1)
    l.box("goldy", s(4.6, .4, -1.1), (3.4, 5, .5), along(way)).box("ironly", s(2.4, 1.8, -.8), (1, 2.6, 1), along(way) @ turned(0, 0, -30)).box("ruby", s(4.6, .4, -1.3), (1.2, 1.2, .4), along(way) @ turned(0, 0, 45), whole=True)
    tube(l, "goldy_d", s(4, 3.1), s(13, 3.1), 1.2)          # its scope
    tube(l, "goldy", s(12, 3.1), s(13.6, 3.1), 1.7)
    tube(l, "goldy", s(3.4, 3.1), s(4.8, 3.1), 1.6)
    l.round("glass_c", s(13.7, 3.1), 1.25, .3, along(way)).box("goldy_d", s(6, 1.8), (1, 1.6, 1), along(way)).box("goldy_d", s(11, 1.8), (1, 1.6, 1), along(way))
    f.part("reka_l", l, (-7, 21.4, 0), "tulow")
    r = arm((7, 21.4, 0), (11.6, 16, -4), (6.4, 23.2, -11), "plaid", skin="tanned", grip=(-.9, -.4, 0), w=4.7, rolled=True, k=1.05)
    r.box("ochre", (5.4, 22.6, -11.6), (4.6, 4.4, 2.6), (0, 0, 24)).box("ochre_d", (6.4, 19.8, -11.8), (3, 3, 1), (10, 0, 30)).box("ochre", (3.8, 20, -11.9), (2.2, 2.6, .9), (6, 0, 12))
    f.part("reka_p", r, (7, 21.4, 0), "tulow")
    c = Piece()             # on the counter: a wooden duck, a box of cartridges
    c.box("plank_d", (-10.4, TOP + 1.6, -9.4), (6, 3.2, 4.4), (0, 16, 0)).box("goldy", (-10.4, TOP + 1.6, -9.4), (6.2, .7, 4.6), (0, 16, 0)).box("dark_d", (-10.4, TOP + 3.1, -9.4), (5, .4, 3.4), (0, 16, 0))
    for i in range(4):
        for j in range(2):
            c.box("coppery" if (i + j) % 3 else "goldy", (-12.2 + 1.2 * i + .5 * j, TOP + 3.7, -9.6 + 1.5 * j - .35 * i), (.9, 1.6, .9), (0, 16, 0))
    x, z = 10.6, -9.6
    c.box("plank_d", (x, TOP + .4, z), (5, .8, 7.4), (0, 24, 0)).round("hide", (x, TOP + 2.2, z), 2.7, 2.6, (0, 24, 0)).box("owl_l", (x + 1.2, TOP + 2.6, z + 2.6), (3, 1.6, 2.6), (-24, 24, 0)).box("hide_d", (x + 2.2, TOP + 2.6, z - .4), (.8, 1.8, 4), (8, 24, 0)).box("hide_d", (x - 2.2, TOP + 2.6, z + 1.2), (.8, 1.8, 4), (8, 24, 0))
    c.box("wool", (x - .9, TOP + 3.9, z - 1.9), (1.9, .7, 1.9), (0, 24, 0)).box("green_d", (x - 1, TOP + 5.4, z - 2.1), (2.6, 2.6, 2.8), (0, 24, 0)).box("ochre", (x - 1.9, TOP + 5, z - 4), (1.8, .8, 1.9), (0, 24, 0)).box("black", (x + .2, TOP + 5.9, z - 3), (.5, .6, .6), (0, 24, 0)).box("black", (x - 2.3, TOP + 5.9, z - 1.9), (.5, .6, .6), (0, 24, 0))
    f.part("lada", c, (0, TOP, -9))
    keys = []
    for i in range(3):
        keys += [(i * 18, (0, 0, 0), tuple(-way * 2.4)), (i * 18 + 9, (0, 0, 0), tuple(way * 5.6))]
        f.on(i * 18 + 4, "szelest", (7, 23, -11))
    f.move("reka_p", *keys, (54, (0, 0, 0), tuple(-way * 2.4)), (62, (-20, -14, 10)), (92, (-20, -14, 10)))
    f.move("reka_l", (0, (0, 0, 0)), (54, (0, 0, 0)), (66, (26, 4, -16)), (74, (30, -12, -16)), (86, (30, 16, -16)), (98, (0, 0, 0)))      # he looks through the scope
    f.breathe("tulow", .25, .7, slow=2)
    f.move("glowa", (0, (-12, -10, 4)), (52, (-10, -14, 4)), (66, (4, 8, -10)), (74, (4, -2, -10)), (86, (4, 18, -10)), (98, (-10, -8, 2)))
    f.on(90, "blysk", (15, 32, -14))
    return f


# ---- the optics: an inventor who sees through everything ------------------------------------------------------


def optyk():
    f = Figure("lowcy/optyk", "Optician of the hunters", 120, 31)
    n = Piece()
    boot(n, 2.5, mat="hide", high=5, w=3.8, cuff="goldy")
    legs(n, 2.4, 13, "grey_d", w=3.6, d=4, foot=5.4)
    n.flare("blue_d", (0, 13.6, 0), (9.2, 6.6), (12.6, 10.4), 9.4, .8, sides="sew", folds=3, hem=("goldy", .8))
    f.part("nogi", n)
    t = Piece()
    trunk(t, "blue_d", 12.8, 24.4, 9.4, 5.8)
    t.box("white", (0, 19.6, -3), (3.8, 9.8, .9)).box("ochre", (0, 17, -3.3), (4, 5.6, .8))
    buttons(t, "goldy", 0, (15.4, 17, 18.6), -3.9, .8)
    t.box("blue", (2.9, 20.4, -3.3), (2, 8.6, 1), (0, 10, -8), True).box("blue", (0, 24.2, .8), (8.6, 2.4, 6)).box("red", (0, 23.4, -3.6), (2, 1.6, 1), (0, 0, 20), True)
    for x, yy in ((4.2, 15), (3.6, 18), (4.4, 21.8)):       # little stars on his coat
        t.box("goldy", (x, yy, -3.35), (1, 1, .5), (0, 0, 45), True)
    t.box("hide", (0, 13.4, 0), (9.8, 1.7, 7)).box("goldy", (0, 13.4, -3.7), (2, 2, .6)).box("hide_d", (4.4, 12, -2.4), (2.6, 3.4, 2.8), (0, 0, 6), True)
    tube(t, "goldy", (4.4, 12.6, -3.6), (4.4, 16.2, -3.2), .7)
    f.part("tulow", t, (0, 12.8, 0))
    y = 25.4
    h = head("peach", "i_blue", None, smile=1.4, eye=(2.1, 4.9), size=(7.8, 8.4, 7.8), nose=(1.7, 3, 2.4))
    for i, (x, yy, z, a) in enumerate(((0, 9.6, 0, 0), (3, 9, .4, -34), (4.6, 6.8, .6, -62), (2.2, 9.4, 3, -20), (4.2, 5.4, 2.8, -80))):        # white hair that stands up
        for s in (1, -1) if x else (1,):
            h.horn(["h_white", "h_white", "h_white_d"], ((x * s, yy - 1.4, z), ((x + 1.4 + .3 * i) * s, yy + 1.8, z + .6), ((x + 3 - .2 * i) * s, yy + (3.6 if i % 2 else 2.6), z + 1.6)), 3, 1, 4, bulge=.4)
    h.box("h_white", (0, 8.6, .6), (8.2, 1.6, 7.6)).box("h_white", (0, 5, 4), (7.8, 6.6, 1.4)).box("h_white", (4, 4.8, 1.6), (1, 5, 4.4), pair=True)
    h.box("hide", (0, 6.4, 0), (8.3, 1.4, 8.4)).box("goldy", (4.2, 6.2, -1), (.9, 2, 2), pair=True)
    # goggles: a big lens and a turret of three
    h.round("goldy_d", (2.1, 5.2, -4.2), 2.4, 1.4, (90, 0, 0)).round("goldy", (2.1, 5.2, -4.7), 2.5, .7, (90, 0, 0)).round("glass_c", (2.1, 5.2, -4.9), 1.9, .6, (90, 0, 0)).box("i_blue", (2, 5.1, -5.2), (1.5, 1.7, .3)).box("black", (2, 5.1, -5.35), (.8, .9, .3)).box("bright", (2.5, 5.7, -5.45), (.6, .6, .2), whole=True)
    h.round("coppery", (-2.1, 5.2, -4.4), 2.1, 1.8, (90, 0, 0)).round("goldy", (-2.1, 5.2, -5.4), 1.8, 1, (90, 0, 0)).round("glow_i", (-2.1, 5.2, -5.7), 1.3, .6, (90, 0, 0)).box("bright", (-1.7, 5.7, -6.1), (.5, .5, .2), whole=True).box("goldy", (0, 5.4, -4.4), (1.4, .8, .8))
    h.horn(["h_white"], ((.3, 2.9, -4.4), (2, 2.9, -5.2), (3.4, 3.8, -4.6)), 1.3, .5, 4, True)
    f.part("glowa", h.moved((0, y, -.2)), (0, y, -.2), "tulow")
    k = Piece()             # a red glass that folds down over his eye
    at = v(-2.1, y + 7.2, -4.4)
    rod(k, "goldy", at, at + (0, 2.6, -.2), .7).box("goldy_d", at, (1.4, 1, 1)).round("goldy", at + (0, 4.2, -.3), 1.9, .5, (90, 0, 0)).round("ruby", at + (0, 4.2, -.4), 1.4, .5, (90, 0, 0))
    f.part("szkielko", k, at, "glowa")
    hand = (6.4, 20.6, -11.4)
    r = arm((5.6, 22.8, 0), (9.6, 17.4, -4), hand, "blue_d", skin="peach", grip=(0, 1, 0), w=3.7, cuff="goldy", hand="hide", k=.9)
    x, yy, z = hand         # a magnifying glass as large as his face
    tube(r, "plank_d", (x, yy - 3, z), (x, yy + 2, z), .9)
    r.round("goldy", (x, yy + 6, z), 4.3, .9, (90, 0, 0)).round("glass_c", (x, yy + 6, z), 3.6, 1.1, (90, 0, 0)).box("bright", (x + 1.4, yy + 7.6, z - .7), (.8, 2, .2), (0, 0, -40), whole=True).box("goldy", (x, yy + 1.9, z), (1.8, 1, 1.8))
    f.part("reka_p", r, (5.6, 22.8, 0), "tulow")
    l = arm((-5.6, 22.8, 0), (-10.4, 18.4, -3), (-10.6, 21.4, -8.6), "blue_d", skin="peach", grip=(.3, -.3, -1), w=3.7, cuff="goldy", hand="hide", left=True, k=.9)
    f.part("reka_l", l, (-5.6, 22.8, 0), "tulow")
    c = Piece()             # a telescope on three legs on the counter
    at = v(-10, 20, -12.4)
    for a in (0, 120, 240):
        q = math.radians(a + 30)
        rod(c, "plank_d", (at[0] + math.sin(q) * 4, TOP, at[2] + math.cos(q) * 4), at + (0, -1, 0), 1, .9)
    c.round("goldy", at + (0, -1.2, 0), 1.7, 1.4)
    for i, (px, r1, m) in enumerate(((8.6, 2, "ruby"), (11.6, 1.5, "glow_i"))):      # lenses on a little stand
        c.box("goldy_d", (px, TOP + .3, -9 - i), (2.2, .6, 2.2)).box("goldy_d", (px, TOP + 1.2, -9 - i), (.6, 1.8, .6)).round("goldy", (px, TOP + 2 + r1, -9 - i), r1 + .4, .6, (90, 0, 0)).round(m if m == "glow_i" else "glass_c", (px, TOP + 2 + r1, -9 - i), r1, .8, (90, 0, 0))
    f.part("lada", c, (0, TOP, -10))
    g = Piece()
    for z0, z1, r1, m in ((9, 4, 1.7, "goldy_d"), (4.6, -2, 2.2, "coppery"), (-1.6, -8, 2.7, "goldy")):
        tube(g, m, at + (0, 1.4, z0 - 1), at + (0, 1.4, z1 - 1), r1, side=(0, 1, 0))
    for z0, r1 in ((8.8, 2.1), (4, 2.6), (-2, 3), (-8.6, 3.2)):
        g.round("goldy_d" if z0 < 0 else "goldy", at + (0, 1.4, z0 - 1), r1, .9, (90, 0, 0))
    g.round("glow_i", at + (0, 1.4, -10.2), 2.4, .4, (90, 0, 0)).box("bright", at + (1, 2.5, -10.45), (.8, .8, .2), whole=True)
    f.part("luneta", g, at)
    f.move("luneta", (0, (4, -22, 0)), (30, (12, 20, 0)), (48, (12, 20, 0)), (78, (2, 0, 0)), (96, (16, -26, 0)))
    f.move("reka_l", (0, (4, -12, 0)), (30, (8, 8, 0)), (48, (8, 8, 0)), (78, (0, 0, 0)), (96, (10, -14, 0)))
    f.move("reka_p", (0, (0, 0, 0)), (14, (0, 0, 0)), (26, (24, 36, 0)), (36, (22, 26, 0)), (46, (24, 38, 0)), (58, (0, 0, 0)))
    f.move("glowa", (0, (-4, -10, 0)), (14, (0, 0, 0)), (26, (2, 4, 6)), (46, (2, -4, -6)), (62, (0, 0, 0)), (84, (0, 20, 0)), (106, (0, 16, 4)))
    f.move("szkielko", (0, (0, 0, 0)), (62, (0, 0, 0)), (68, (-176, 0, 0), "hit"), (108, (-176, 0, 0)), (114, (0, 0, 0)))
    f.breathe("tulow", .2, .8, slow=3)
    f.on(36, "blysk", (3, 32, -14)).on(68, "tik", (-2, 30, -6)).on(112, "tik", (-2, 34, -6))
    return f


# ---- the targets: she paints them herself -----------------------------------------------------------------------


def platnerz():
    f = Figure("lowcy/platnerz", "Maker of targets", 96, 28)
    n = Piece()
    boot(n, 2.9, mat="hide", high=6.4, cuff="wool")
    legs(n, 2.8, 11.6, "sand_d", knee="hide", foot=6.8)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "green", 11.2, 22, 9.6, 6, 0, 1.3)
    t.box("sand", (0, 14.4, -3.6), (8.2, 7, 1)).box("sand", (0, 19.2, -4), (5.8, 3.4, 1), (-5, 0, 0)).box("sand_d", (0, 13, -4.2), (5.6, 3, .8))
    for x, yy, m in ((2.4, 16.6, "red"), (-1.8, 17.4, "ball_b"), (1, 11.6, "red"), (-2.8, 14.8, "goldy"), (3, 13.2, "ball_b"), (-.6, 19.6, "red")):       # paint on her apron
        t.box(m, (x, yy, -4.5 if yy < 18 else -4.7), (1.3, 1.1, .4), (0, 0, 20 * x))
    rod(t, "sand", (2.4, 20.6, -3.8), (3.4, 22.4, 0), 1.2, .8, pair=True)
    t.box("hide", (0, 11.6, 0), (10.4, 1.8, 7.4))
    for x, m in ((4.6, "red"), (3.2, "goldy")):       # brushes in the belt
        rod(t, "plank", (x, 10, -4.4), (x + .5, 15, -4.8), .7).box("ironly", (x + .55, 15.2, -4.8), (.9, 1, .9)).box(m, (x + .6, 16.3, -4.8), (.9, 1.6, .9))
    t.box("green_d", (0, 22, .2), (7.4, 1.8, 6.2))
    rod(t, "hide_d", (-4.6, 9.4, 4.8), (3.6, 24, 4.8), 4.2, 3)       # a quiver
    rod(t, "goldy", (3.2, 23.2, 4.8), (3.8, 24.4, 4.8), 4.6, 3.4)
    for i, (dx, m) in enumerate(((0, "red"), (1.2, "white"), (-1.1, "ball_b"), (.4, "goldy"))):
        rod(t, "plank", (3.8 + dx, 24, 4.4 + .4 * (i % 2)), (5.4 + dx, 28, 4.4 + .5 * (i % 2)), .5).box(m, (5.4 + dx, 28.2, 4.4 + .5 * (i % 2)), (1.6, 2.4, .5), (0, 0, -22))
    f.part("tulow", t, (0, 11.2, 0))
    y = 23
    h = head("peach", "i_green", "h_red", lashes="h_red_d", smile=1.1, eye=(2.2, 4.9), size=(8.4, 8.2, 8.2), nose=(1.3, 1.5, 1.2))
    for x, yy in ((1.4, 3.3), (3, 3.6), (2.2, 2.7)):
        h.box("peach_d", (x, yy, -4.2), (.5, .5, .3), pair=True)
    h.box("ball_b", (3.4, 2.6, -4.2), (1.8, .7, .3), (0, 0, 24)).box("red", (-3.3, 3, -4.2), (1.2, 1.1, .3), (0, 0, 10))
    h.box("h_red", (0, 8.6, .3), (9.4, 2, 9.2)).box("h_red", (0, 5, 4.2), (9.2, 7.8, 1.8)).box("h_red", (4.4, 5.6, 1), (1.2, 6.4, 6.6), (0, 0, 2), True)
    h.horn(["h_red"], ((1.6, 8.8, -4.2), (-2, 9, -5.8), (-4.6, 6.8, -4.8), (-4.8, 3.8, -4)), 2.3, .9, 6).horn(["h_red"], ((1.6, 8.8, -4.2), (3.6, 8.4, -5.2), (4.8, 6, -4.4)), 2, .9, 4)
    h.box("green_d", (0, 8.4, .2), (9.7, 1.7, 9.6), (6, 0, 0)).box("green_d", (4.2, 9.6, 3), (3.4, 1.7, 1.2), (0, 30, 34)).box("green_d", (4.8, 8.4, 3.8), (2.6, 1.6, 1.2), (0, 30, -20))
    braid(h, "h_red", ((4.2, 3, 3.2), (6.8, 0, .6), (7, -4.6, -3), (6.2, -8.4, -4.6)), 3.2, 1.8, 7)
    f.part("glowa", h.moved((0, y, -.2)), (0, y, -.2), "tulow")
    c = v(-10, 19, -11.6)            # her left hand holds the target from behind
    l = arm((-5.8, 20.6, 0), (-11, 14.8, -1.6), c + (0, 0, 1.8), "green", skin="peach", grip=(0, 1, 0), left=True, rolled=True)
    f.part("reka_l", l, (-5.8, 20.6, 0), "tulow")
    g = Piece()
    g.round("plank_d", c, 7.6, 1.2, (90, 0, 0))
    for r1, m, z in ((7, "wool", .5), (5.5, "red", .7), (4.1, "wool", .9), (2.7, "ball_b", 1.1), (1.3, "goldy", 1.3)):
        g.round(m, c - (0, 0, z), r1, .7, (90, 0, 0))
    for i in range(4):
        a = math.pi * i / 2 + .5
        g.box("ironly_d", c + (math.sin(a) * 7.5, math.cos(a) * 7.5, 0), (2.4, 1.4, 1.5), (0, 0, -math.degrees(a)))
    q = math.radians(35)
    at = c + (math.sin(q) * 3, math.cos(q) * 3, -1.2)      # one arrow that hit
    rod(g, "plank", at, at + (1, 1, -4.6), .55).box("white", at + (1.1, 1.1, -5), (1.9, .4, 1.8), along((1, 1, -4.6))).box("red", at + (1.1, 1.1, -5), (.4, 1.9, 1.8), along((1, 1, -4.6)))
    f.part("tarcza", g, c, "reka_l")
    hand = v(2.6, 16.6, -13)
    r = arm((5.8, 20.6, 0), (9.8, 15.4, -5), hand, "green", skin="peach", grip=(-1, .1, .06), rolled=True, band="hide")
    d = unit(v(-1, .1, .06))
    rod(r, "plank", hand - d * 3, hand + d * 5, .9).box("ironly", hand + d * 5.4, (1.2, 1.4, 1.2), along(d)).box("red", hand + d * 6.9, (1.3, 2, 1.1), along(d)).box("red_d", hand + d * 7.9, (.8, .9, .7), along(d))
    f.part("reka_p", r, (5.8, 20.6, 0), "tulow")
    o = Piece()             # three pots of paint
    for x, z, m in ((10.4, -8.6, "red"), (7.4, -10, "ball_b"), (11.6, -11.6, "goldy")):
        o.round("ironly", (x, TOP + 1.4, z), 1.8, 2.8).round(m, (x, TOP + 2.8, z), 1.45, .3).box(m, (x - 1.2, TOP + 1.9, z - 1.1), (.8, 1.8, .7)).round("ironly_d", (x, TOP + .4, z), 1.95, .5)
    f.part("lada", o, (9, TOP, -10))
    f.move("tarcza", (0, (0, 0, 0)), (56, (0, 0, 240), "lin"), (62, (0, 0, 252), "out"), (80, (0, 0, 252)), (95.9, (0, 0, 360), "smooth"), (96, (0, 0, 0), "hold"))
    keys = []
    for i in range(4):
        keys += [(i * 14, (0, 0, 0)), (i * 14 + 7, (-5, 0, -3), (0, -.8, 0))]
    f.move("reka_p", *keys, (56, (0, 0, 0)), (64, (-16, -34, 0)), (69, (-26, -40, 0)), (74, (-16, -34, 0)), (88, (0, 0, 0)))      # and into the pot
    f.move("reka_l", (0, (0, 0, 0)), (58, (0, 0, 0)), (68, (16, 10, -4)), (80, (16, 6, -4)), (92, (0, 0, 0)))
    f.breathe("tulow", .25, .8, slow=2)
    f.move("glowa", (0, (-8, 20, 4)), (28, (-6, 16, -4)), (54, (-8, 20, 4)), (68, (-2, 26, -6)), (80, (-2, 24, -6)))
    f.on(69, "farba", (9, 15, -11)).on(78, "blysk", (-4, 28, -13))
    return f


# ---- the animals: a farmer with a lamb on his arm ------------------------------------------------------------------


def hodowca():
    f = Figure("lowcy/hodowca", "Keeper of the animals", 110, 29)
    n = Piece()
    boot(n, 3.2, mat="green_d", sole="black", high=7.4, w=4.8, cuff="green")
    legs(n, 3.2, 12, "denim", w=5, foot=7.8)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "plaid_g", 11.8, 23.2, 12, 7.2, 2.4)
    t.box("denim", (0, 14, -.7), (12.6, 5.2, 10)).box("denim", (0, 18.6, -4.9), (7.6, 5.4, 1.1), (-3, 0, 0)).box("denim_d", (0, 18.4, -5.6), (4, 3, .7), (-3, 0, 0)).box("goldy", (3, 20.4, -5.6), (1.4, 1.4, .7), pair=True)
    rod(t, "denim", (3, 20.6, -5), (4.2, 23.8, -.6), 1.8, .9, pair=True)
    rod(t, "denim", (4.2, 23.8, -.6), (3, 16, 4.4), 1.8, .9, pair=True)
    t.box("leafy", (.2, 20.4, -5.9), (1.6, 2.4, .5), (0, 0, 20)).box("ochre", (-.5, 20.8, -6), (1.5, 1.5, .5), (0, 0, 45))        # an ear of corn in the pocket
    t.box("plaid_g", (0, 23.6, .3), (8.4, 1.8, 7)).box("red", (0, 23, -3.4), (6.6, 1.8, 1.8)).box("red", (0, 21.6, -4.4), (3, 3, .8), (0, 0, 45))
    f.part("tulow", t, (0, 11.8, 0))
    y = 24.2
    h = head("tanned", "i_blue", "h_brown", smile=1.7, eye=(2.2, 4.9), nose=(2.6, 2, 2), size=(9, 8.2, 8.4))
    h.box("tooth", (0, 1.5, -4.35), (1.5, .8, .3)).box("h_brown", (4.3, 3, -1.4), (1, 4.6, 3.4), pair=True).box("h_brown", (0, 4.4, 4.2), (9, 5.4, 1.2)).box("h_brown", (0, .4, -4), (5.6, 1.2, 1.2)).box("h_brown", (3.2, 1.2, -4), (2, 2, 1.2), (0, 0, 30), True)
    rod(h, "strawy", (1.4, 1.7, -4.6), (4.6, 1.2, -8.2), .5).box("strawy", (4.9, 1.4, -8.6), (.9, .9, 1.8), (0, 30, 0))
    brim(h, "strawy", (0, 8.4, .1), 7.8, .9, (-3, 0, 0), droop=1.4, n=14)
    h.round("strawy", (0, 10.6, .3), 4.9, 3.6, (-3, 0, 0)).round("strawy", (0, 12.6, .4), 4, 1.2, (-3, 0, 0)).round("red_d", (0, 9.5, .2), 5.1, 1.2, (-3, 0, 0)).box("ball_y", (4.6, 10, -2.4), (2, 2, .8), (0, -60, 45)).box("coppery", (4.8, 10, -2.6), (.9, .9, .9), (0, -60, 45))
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    k, at = Piece(), v(.4, y + 13, -.2)        # a chick on his hat
    ball(k, "chick", at + (0, 1.7, .2), 1.9)
    k.box("chick", at + (0, 4, -.5), (2.5, 2.3, 2.4)).box("ochre", at + (0, 3.8, -2), (1, .7, 1.1)).box("black", at + (.8, 4.3, -1.65), (.45, .6, .3), pair=False).box("black", at + (-.8, 4.3, -1.65), (.45, .6, .3)).box("chick", at + (1.8, 1.9, .5), (.6, 1.6, 2.2), (14, 0, -14)).box("chick", at + (-1.8, 1.9, .5), (.6, 1.6, 2.2), (14, 0, 14)).box("ball_y", at + (0, 5.4, -.4), (.5, 1.2, .8), (30, 0, 0)).box("ochre", at + (.6, .1, -.4), (.5, .7, 1.2)).box("ochre", at + (-.6, .1, -.4), (.5, .7, 1.2))
    f.part("kurczak", k, at, "glowa")
    # a lamb in the crook of his left arm
    l = arm((-7.4, 21.4, 0), (-11.2, 15.4, -3), (-3.6, 15.6, -11), "plaid_g", skin="tanned", flat=(0, .7, .7), w=4.9, left=True, rolled=True, k=1.1)
    b = v(-6.4, 18.6, -8.4)
    l.tufts("wool", [(b[0] + x, b[1] + yy, b[2] + z) for x in (-3, 0, 3) for yy in (-1, 1.6) for z in (-1.6, 1.6)], (4.4, 4, 4.2), 8)
    for x, z in ((-3.4, -2.6), (-1, -3.4), (2.4, -3)):
        rod(l, "h_grey_d", b + (x, -2, z), b + (x - .4, -5.4, z - .8), 1.2).box("black", b + (x - .4, -5.8, z - .8), (1.3, 1, 1.3))
    f.part("reka_l", l, (-7.4, 21.4, 0), "tulow")
    g, at = Piece(), b + (4.4, 2.4, -.8)       # its head
    g.box("h_grey_d", at + (1.4, 1, -1.6), (3.2, 3.2, 3.8), (0, -30, 0)).box("dark", at + (2.2, .3, -3.2), (2.4, 2, 1.6), (0, -30, 0)).box("wool", at + (.8, 3, -.6), (3.8, 1.8, 3.4), (0, -30, 8)).box("pinky", at + (2.6, .6, -4), (.9, .6, .4), (0, -30, 0))
    g.box("h_grey_d", at + (-.9, 1.6, -2.6), (2.2, 1, 1.1), (0, -30, 24)).box("h_grey_d", at + (2.9, 1.6, .6), (2.2, 1, 1.1), (0, -30, -24)).box("bright", at + (.5, 1.5, -3.2), (.9, .9, .4), (0, -30, 0), whole=True).box("bright", at + (3, 1.5, -2), (.4, .9, .9), (0, -30, 0), whole=True).box("black", at + (.6, 1.4, -3.4), (.5, .7, .3), (0, -30, 0)).box("black", at + (3.2, 1.4, -2.1), (.3, .7, .5), (0, -30, 0))
    f.part("jagnie", g, at, "reka_l")
    hand = (9.6, 17.4, -9.6)
    r = arm((7.4, 21.4, 0), (11.6, 15.4, -2.6), hand, "plaid_g", skin="tanned", flat=(0, 1, .1), w=4.9, rolled=True, k=1.1)
    for i in range(7):
        r.box("goldy" if i % 2 else "ochre", (8.6 + 1.1 * (i % 3), 18.7 + .3 * (i % 2), -11.4 + .8 * (i // 2)), (.9, .7, .9), (0, 40 * i, 10))
    f.part("reka_p", r, (7.4, 21.4, 0), "tulow")
    c = Piece()             # a sack of grain and a carrot
    x, z = 11, -9
    c.round("sand", (x, TOP + 1.8, z), 3.2, 3.6).round("sand_d", (x, TOP + 3.8, z), 3.4, 1.1).round("goldy", (x, TOP + 4.2, z), 2.7, .7).round("ochre", (x, TOP + 4.7, z), 1.7, .5).box("green", (x, TOP + 1.8, z - 3.1), (2.6, 2, .4))
    rod(c, "autumn", (-11.6, TOP + .9, -12.4), (-7, TOP + .8, -13.4), 1.7).box("autumn", (-6.2, TOP + .7, -13.6), (1.8, 1, 1)).horn(["leafy"], ((-11.8, TOP + 1, -12.4), (-13.6, TOP + 2, -12), (-15, TOP + 1.4, -11)), 1.3, .5, 3).horn(["leafy_d"], ((-11.8, TOP + 1, -12.2), (-13, TOP + 1.2, -11), (-14, TOP + .8, -9.8)), 1.2, .5, 3)
    f.part("lada", c, (0, TOP, -10))
    f.breathe("tulow", .3, 1, slow=2)
    f.move("reka_p", (0, (0, 0, 0)), (10, (0, 0, 0)), (20, (-16, -12, 0)), (27, (22, 26, 0), "hit"), (36, (26, 32, 0)), (50, (0, 0, 0)), (60, (-16, -12, 0)), (67, (22, 30, 0), "hit"), (76, (26, 34, 0)), (92, (0, 0, 0)))
    f.on(26, "ziarno", (5, 21, -14)).on(66, "ziarno", (5, 21, -14))
    f.move("reka_l", (0, (0, 0, 0)), (14, (3, 4, 0)), (28, (0, 0, 0)), (42, (3, 4, 0)), (56, (0, 0, 0)), (70, (3, 4, 0)), (84, (0, 0, 0)))
    f.move("jagnie", (0, (0, 0, 0)), (22, (14, 20, 0)), (30, (-22, 6, 0)), (36, (4, 6, 0)), (42, (-22, 6, 0)), (54, (6, -10, 14)), (86, (6, -10, 14)))
    keys = [(0, (0, 0, 0))]
    for a in (30, 38, 70, 78):          # it hops for the grain
        keys += [(a, (0, 0, 0)), (a + 3, (-10, 20, 0), (0, 2.4, 0), "out"), (a + 6, (0, 0, 0), (0, 0, 0), "hit")]
    f.move("kurczak", *keys, (90, (0, 0, 0)), (96, (0, 40, 0)), (104, (0, 40, 0)))
    f.move("glowa", (0, (-4, 12, 0)), (20, (0, -10, 0)), (36, (-6, 6, 4)), (52, (-10, 18, 6)), (62, (0, -10, 0)), (78, (-6, 6, 4)))
    f.on(56, "serduszko", (-3, 27, -10))
    return f


# ---- the bank: a pig who is a money box -------------------------------------------------------------------------------


def bankier():
    f = Figure("lowcy/bankier", "Banker of the hunters", 100, 27)
    n = Piece()
    n.box("dark_d", (3, 1.6, -.6), (4.4, 3.2, 5.6), (0, -8, 0), True).box("white", (3, 3.4, -.2), (4.6, 1.2, 5), (0, -8, 0), True)
    legs(n, 3, 10, "grey_d", foot=3.6, w=4.8, d=5.6)
    n.box("dark", (3.4, 8.6, 5), (5, 8, 1), (-10, 8, 4), True).box("ruby_c", (3.4, 8.6, 4.5), (4.4, 7.6, .4), (-10, 8, 4), True)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "dark", 10.4, 21.8, 13.4, 9.4, 1.6)
    t.box("ruby_c", (0, 15, -5.8), (9.4, 9.4, 1.2)).box("ruby_c", (0, 14.4, -6.4), (7, 6.4, 1)).box("white", (0, 20.6, -5.2), (4.6, 3, 1.4))
    buttons(t, "goldy", 0, (12.6, 14.6, 16.6), -7.1, 1.1)
    t.box("dark", (4.8, 17, -5.8), (3.2, 9.8, 1.8), (0, 14, -10), True).box("dark_d", (4.4, 18.6, -6.7), (2, 7, .6), (0, 14, -12), True)
    t.horn(["goldy"], ((-1, 13.6, -7.4), (-3, 11.6, -7.8), (-5.4, 13.8, -6.8)), .7, .7, 6).box("goldy", (-5.6, 14.2, -6.7), (1.6, 1.6, .7), (0, 0, 45))        # a watch chain
    t.box("blue", (0, 20.6, -6.2), (3, 2, 1.2), (0, 0, 22), True).box("goldy", (0, 20.6, -6.9), (1.3, 1.3, .7), (0, 0, 45))
    t.horn(["pinky"], ((0, 11.6, 5.4), (1.6, 13, 7.4), (0, 14.4, 8), (-1.4, 12.8, 8.4), (.4, 11.8, 9.6)), 1.2, .8, 8)
    f.part("tulow", t, (0, 10.4, 0))
    y = 21.4
    h = Piece()
    h.box("pinky", (0, 5, 0), (11.4, 9.4, 10)).box("pinky", (0, 5, -.2), (10, 10, 9.4)).box("pinky", (3.4, 2.6, -4.6), (4, 4, 2), (0, 12, 0), True).box("pinky", (0, 1, -4), (6, 2, 2.6))
    h.box("peach", (0, 4.2, -5.8), (5.6, 4, 2.4)).box("peach_d", (1.3, 4.2, -7.05), (1.2, 1.9, .4), pair=True).box("black", (0, 1.6, -5.4), (3.4, .6, .5)).box("black", (2, 1.9, -5.3), (1.3, .6, .5), (0, 0, 30), True)
    h.box("bright", (3, 6.8, -5.05), (2.2, 2.4, .5), whole=True, pair=True).box("black", (2.7, 6.7, -5.3), (1.3, 1.7, .4), pair=True).box("bright", (3, 7.3, -5.5), (.6, .6, .3), whole=True, pair=True).box("h_grey_d", (3.1, 8.8, -5.2), (3, .9, .9), (0, 0, 9), True)
    h.box("lips", (4.6, 4.4, -5), (1.5, 1.1, .4), pair=True)
    h.round("goldy", (-3, 6.8, -5.5), 2.2, .6, (90, 0, 0)).round("glass_c", (-3, 6.8, -5.55), 1.7, .55, (90, 0, 0)).box("black", (-2.7, 6.7, -5.85), (1.2, 1.6, .2)).box("bright", (-2.4, 7.4, -5.95), (.6, .6, .2), whole=True)
    rod(h, "goldy", (-5, 5.8, -5.3), (-5.8, .4, -4.4), .4)
    for s in (1, -1):       # ears that hang over
        h.box("pinky", (4.6 * s, 10, -1.4), (3.8, 3.4, 1.6), (-10, 0, -34 * s)).box("pinky", (6 * s, 9.2, -3), (3.2, 3, 1.4), (-44, 0, -44 * s)).box("lips", (4.7 * s, 10, -2.3), (2, 2, .4), (-10, 0, -34 * s))
    h.box("h_grey", (0, 3, -6.4), (2.2, 1.2, 1.2))
    h.horn(["h_grey"], ((.3, 2.9, -6.6), (2.6, 2.6, -7.4), (4.6, 3.8, -6.4)), 1.5, .6, 5, True)
    brim(h, "dark", (.4, 10.6, .4), 5.6, .9, (0, 0, -6)).round("ruby_c", (.5, 11.7, .4), 4, 1.5, (0, 0, -6)).round("dark", (.8, 14.6, .4), 3.9, 5, (0, 0, -6)).round("dark", (1.1, 17.2, .4), 4.3, .9, (0, 0, -6))
    h.box("goldy_d", (1.15, 17.7, .4), (5.6, .5, 1.8), (0, 0, -6)).box("black", (1.2, 17.9, .4), (4.6, .4, .9), (0, 0, -6))        # the slot for coins
    h.box("goldy", (.55, 11.9, -3.8), (2.2, 2.2, .6), (0, 0, 39)).box("goldy", (2.6, 11.9, -3.6), (.7, 2.4, .7), (0, 0, -20))
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    hand = (9.8, 17, -9.4)
    r = arm((7.8, 20, 0), (12, 14.6, -2.6), hand, "dark", skin="pinky", flat=(0, 1, .1), w=5.2, cuff="white", hand="white", k=1.1)
    f.part("reka_p", r, (7.8, 20, 0), "tulow")
    m, at = Piece(), v(9.8, 18.6, -10.4)      # a coin as large as his palm
    m.round("goldy", at, 3, .9).round("goldy_d", at, 2.3, 1.1).box("goldy", at, (1.6, 1.3, 1.6), (0, 45, 0))
    f.part("moneta", m, at)
    l = arm((-7.8, 20, 0), (-12.4, 14.4, -2.6), (-8, 15.6, -9.8), "dark", skin="pinky", flat=(.3, .5, .6), w=5.2, cuff="white", hand="white", left=True, k=1.1)
    b = v(-7, 17.8, -9.6)
    ball(l, "ochre_d", b, 3.4)
    l.box("ochre_d", b + (0, 3.6, 0), (2.4, 2.4, 2.4), (0, 45, 0)).round("red", b + (0, 2.9, 0), 1.7, .8).box("ochre", b + (0, 5, 0), (4, 1.4, 4), (0, 45, 0)).round("goldy", b + (0, 0, -3.3), 1.6, .6, (90, 0, 0)).box("goldy_d", b + (0, 0, -3.7), (.8, 1.7, .3))
    f.part("reka_l", l, (-7.8, 20, 0), "tulow")
    c = Piece()             # stacks of coins, one ingot
    for x, z, high in ((3.6, -11, 4), (6.6, -13.6, 2), (.6, -13.4, 6), (-2.6, -11.6, 3)):
        for i in range(high):
            c.round("goldy" if i % 2 else "goldy_d", (x + .22 * ((i * 7) % 3 - 1), TOP + .45 + .9 * i, z + .2 * ((i * 5) % 3 - 1)), 1.55, .88)
    for x, yy in ((10.4, .9), (13.4, .9), (11.9, 2.6)):
        c.box("goldy", (x, TOP + yy, -11), (2.7, 1.7, 5), (0, 8, 0)).box("goldy_d", (x, TOP + yy + .8, -11), (1.7, .3, 3.8), (0, 8, 0))
    f.part("lada", c, (0, TOP, -11))
    f.move("reka_p", (0, (0, 0, 0)), (7, (-9, 0, 0)), (11, (12, 0, 0), "hit"), (16, (0, 0, 0)), (31, (0, 0, 0)), (34, (-7, 0, 0), "out"), (42, (0, 0, 0)))
    flip = [(0, (0, 0, 0)), (7, (0, 0, 0), (0, -2.4, 0)), (10, (0, 0, 0), (0, 1.6, 0), "hit")]
    for i in range(1, 8):       # up it goes, over itself, and down again
        q = i / 7
        flip.append((10 + i * 3, (180 * i, 0, 0), (0, 1.6 * (1 - q) - 2 * q + 4 * 17 * q * (1 - q), 0), "lin"))
    f.move("moneta", *flip, (42, (1260, 0, 0)), (99.9, (1260, 0, 0), "hold"), (100, (0, 0, 0), "hold"))
    f.move("glowa", (0, (-8, -16, 0)), (8, (-8, -16, 0)), (20, (14, -14, 0)), (32, (-10, -16, 0)), (48, (-6, -10, 0)), (60, (-14, 18, 6)), (82, (-14, 18, -4)))
    f.move("reka_l", (0, (0, 0, 0)), (54, (0, 0, 0)), (62, (10, 6, 0)), (65, (4, 6, 0), "hit"), (69, (10, 6, 0)), (72, (4, 6, 0), "hit"), (76, (10, 6, 0)), (79, (4, 6, 0), "hit"), (90, (0, 0, 0)))
    f.breathe("tulow", .3, .8, slow=2)
    f.on(10, "moneta", (9.8, 21, -10.4)).on(31, "moneta", (9.8, 18, -10.4))
    for i in (65, 72, 79):
        f.on(i, "brzek", (-7, 18, -10))
    return f


# ---- the classes: somebody in a hood who calls from a dark corner -----------------------------------------------


def paser():
    f = Figure("lowcy/paser", "Shady seller of the hunters' classes", 220, 28)
    n = Piece()
    boot(n, 2.9, mat="hide_k", high=6.4, w=4.4, cuff="hide_d", buckle="goldy_d")
    legs(n, 2.8, 12, "grey_d", foot=6.6, w=4.2)
    f.part("nogi", n)
    # a long coat with patches; under it a vest and a belt with keys that are not his
    t = Piece()
    trunk(t, "hide_d", 11.4, 22.6, 10, 6)
    t.box("mossy_d", (0, 17, -3.1), (4.4, 10, .9)).box("hide_k", (0, 12, 0), (10.8, 1.7, 7)).box("goldy", (0, 12, -3.7), (2, 1.9, .6))
    for i, x in enumerate((2.6, 3.5, 4.3)):
        t.box("goldy" if i % 2 else "ironly", (x, 9.8 - .5 * i, -3.8), (.6, 2.6, .4), (0, 0, 8 * i - 8)).box("goldy" if i % 2 else "ironly", (x, 8.4 - .5 * i, -3.8), (1.2, .8, .4))
    t.flare("dark", (0, 14.6, .5), (12.4, 8.4), (16.6, 13), 12.6, .9, folds=3, sides="sew", lining="violet_d", hem=("dark_d", .9))
    t.box("dark", (0, 18.4, 4), (12, 9, 1.4)).box("dark", (5.9, 18.4, .6), (1.2, 9, 7.6), pair=True).box("dark", (4.9, 18.6, -3.6), (2.6, 8.8, 1.2), pair=True)
    t.flare("dark", (4.7, 14.4, -3.4), (3, 1), (5, 5), 12.4, .9, sides="n", lining="violet_d", hem=("dark_d", .9))
    t.box("dark", (0, 22.6, .4), (13, 2.6, 8.4)).box("ochre_d", (6.6, 17, 1), (.4, 3, 3), (12, 0, 0)).box("white_d", (6.85, 18.4, 1), (.2, .5, 1), (12, 0, 0))
    t.box("ochre_d", (3.4, 9.6, 6.4), (3.6, 3.4, .5), (-14, 0, 8)).box("mossy_d", (-4, 15.8, 4.8), (3.2, 3.2, .4), (0, 0, -10))
    f.part("tulow", t, (0, 11.4, 0))
    # the hood: a black hole with two eyes, a long nose and a smile with one tooth of gold
    y = 23.6
    h = Piece()
    h.box("dark_d", (0, 4.4, 1), (7.8, 8, 7.4)).box("black", (0, 4.2, -2.6), (7, 7.6, .8))
    h.box("violet_d", (4.5, 4.4, -.4), (1.7, 9.8, 9), (0, 0, 4), True).box("violet_d", (0, 9.6, -.2), (10, 2, 9.4), (4, 0, 0)).box("violet_d", (0, 10.8, .8), (7.6, 1.6, 7.6), (4, 0, 0)).box("violet_d", (0, 4.6, 5), (10, 10.4, 1.6))
    h.box("violet", (3, 9, -5), (4.6, 1.8, 1.2), (6, 6, -12), True).box("violet", (5, 4.4, -4.8), (1.7, 8.2, 1.2), (0, 10, 4), True).box("violet", (3.2, -.2, -4.6), (4, 1.6, 1.2), (-6, 8, 24), True).box("violet", (0, 9.6, -5.2), (2, 1.6, 1.2), (6, 0, 0))
    h.horn(["violet_d", "violet_d", "violet"], ((0, 10, 2.6), (0, 13.2, 5.4), (1.6, 12, 9), (2.4, 8.4, 11)), 6, 1.4, 7, bulge=.6)
    h.box("ochre_d", (3.4, 10.5, 1.4), (3, .5, 3), (4, 24, -6)).box("violet_d", (0, -.4, .6), (10.4, 2.4, 9)).box("goldy", (0, -.6, -4.4), (2.2, 2.2, .7), (0, 0, 45))
    h.box("tanned_d", (0, 4.7, -3.8), (1.5, 2.2, 1.8), (14, 0, 0)).box("tanned", (0, 3.9, -4.7), (1.9, 1.5, 2.4), (22, 0, 0))
    h.box("tanned_d", (0, 1, -2.9), (6, 2, .9))
    for i in range(-3, 4):
        h.box("goldy" if i == 1 else "bright", (i * .86, 1.35 + .11 * i * i, -3.55), (.8, 1.15, .4), (0, 0, i * 9), whole=i != 1)
    f.part("glowa", h.moved((0, y, -.6)), (0, y, -.6), "tulow")
    e = Piece()
    for s in (1, -1):
        e.box("sun", (1.95 * s, y + 5.5, -3.8), (2.3, 1.5, .5), (0, 0, 14 * s), whole=True).box("black", (1.75 * s, y + 5.45, -4), (.6, 1.3, .4), (0, 0, 14 * s))
    f.part("oczy", e, (0, y + 5.4, -3.6), "glowa")
    # the side of the coat that he opens, with what he sells sewn into the lining
    p, x0, z0 = Piece(), -5.8, -4.2
    p.box("dark", (x0 + 5, 18.6, z0 - .3), (9.8, 8.6, .9)).box("dark", (x0 + 5.2, 9, z0 - .5), (10.8, 11.4, .9)).box("dark_d", (x0 + 5.2, 3.6, z0 - .5), (11, .9, 1.1))
    p.box("violet_d", (x0 + 5, 18.4, z0 + .3), (9.2, 8.2, .3)).box("violet_d", (x0 + 5.2, 9.4, z0 + .1), (10, 10.4, .3))
    p.box("dark", (x0 + 8, 21.4, z0 - .9), (4, 4.4, .8), (0, 0, 30)).box("mossy_d", (x0 + 3, 7.6, z0 - 1), (3.4, 3.4, .4), (0, 0, 14)).box("ochre", (x0 + 9.4, 11.4, z0 - 1), (1.4, 1.4, .5)).box("ochre", (x0 + 9.4, 15.4, z0 - .8), (1.4, 1.4, .5))
    z = z0 + .75
    for cx, cy in ((2.7, 19.6), (7.4, 19.6), (2.7, 14), (7.4, 14)):
        p.box("ochre_d", (x0 + cx, cy, z - .2), (4.4, 4.9, .3))
    p.round("sun", (x0 + 2.7, 19.6, z + .1), 1.8, .4, (90, 0, 0)).box("goldy_d", (x0 + 2.7, 19.6, z + .35), (.8, 1.9, .3))                    # Bogacz
    p.round("bright", (x0 + 7.4, 19.6, z + .1), 1.9, .3, (90, 0, 0)).round("ruby", (x0 + 7.4, 19.6, z + .25), 1.35, .3, (90, 0, 0)).round("bright", (x0 + 7.4, 19.6, z + .4), .7, .3, (90, 0, 0))     # Strzelec
    for a in (45, 135, 225, 315):                                                                                                        # Szczesciarz
        p.box("foxfire", (x0 + 2.7 + 1.05 * math.cos(math.radians(a)), 14.1 + 1.05 * math.sin(math.radians(a)), z + .15), (1.35, 1.35, .3), whole=True)
    p.box("foxfire", (x0 + 2.9, 12.4, z + .1), (.4, 1.5, .3), (0, 0, 12), whole=True)
    p.box("glow_a", (x0 + 7.4, 15.4, z + .15), (3.2, .5, .3), whole=True).box("glow_a", (x0 + 7.4, 14, z + .15), (.5, 3.4, .3), whole=True).box("glow_a", (x0 + 6, 13.9, z + .15), (1.7, .6, .3), whole=True).box("glow_a", (x0 + 8.8, 13.9, z + .15), (1.7, .6, .3), whole=True).box("glow_a", (x0 + 7.4, 12.3, z + .15), (2, .5, .3), whole=True)      # Kupiec
    f.part("pola", p, (x0, 15, z0), "tulow")
    l = arm((-6.6, 21.2, 0), (-9.6, 15.4, -3.6), (-1, 14.6, -7.4), "dark", skin="tanned", grip=(0, 1, 0), w=4.4, cuff="violet", hand="hide_d", knuckles="tanned", left=True)
    f.part("reka_l", l, (-6.6, 21.2, 0), "tulow")
    # the right arm bends at the elbow and at the wrist: he calls with the whole of it
    top, elbow, wrist = (6.6, 21.2, 0), v(9.8, 14.8, -1.8), v(9, 16.4, -9)
    u, low, way = Piece(), Piece(), unit(wrist - elbow)
    over = unit(elbow - top)
    u.box("dark", top + over * .2, (5.3, 4.2, 5.4), along(over)).box("dark", top - over * 1.7, (3.6, 2.2, 3.8), along(over))
    rod(u, "dark", top, elbow, 4.4, 4.5, 1)
    f.part("reka_p", u, top, "tulow")
    low.box("dark", elbow, (4.3, 4.1, 4.5), along(way + over))
    rod(low, "dark", elbow, wrist - way * .5, 4.1, 4.2, .3)
    rod(low, "dark", elbow + way * .8, elbow + way * 4, 4.55, 4.6)
    rod(low, "violet", wrist - way * 1.6, wrist - way * .1, 4.9, 5)
    f.part("przedramie", low, elbow, "reka_p")
    g = palm(wrist + way * 1.9, way, (-.2, 1, 0), "tanned", curl=10, k=1.12, thumb=12)
    g.box("hide_d", wrist + way * .9, (4.5, 2.1, 2.2), along(way, (0, 1, 0)))
    f.part("dlon", g, wrist, "przedramie")
    # a rat that has seen it all
    q, at = Piece(), v(-6.6, 24.6, .6)
    q.box("h_grey_d", at + (0, 1.3, .6), (2.8, 2.8, 4), (-10, 0, 0)).box("h_grey", at + (0, 2.3, -1.6), (2.3, 2, 2.6), (8, 0, 0)).box("h_grey", at + (0, 1.9, -3.2), (1.3, 1.2, 1.4), (12, 0, 0)).box("pinky", at + (0, 2, -4), (.7, .6, .5)).box("pinky", at + (1.2, 3.6, -1), (1.3, 1.4, .4), (0, -20, -14)).box("pinky", at + (-1.2, 3.6, -1), (1.3, 1.4, .4), (0, 20, 14))
    q.box("ruby", at + (.95, 2.7, -2.6), (.5, .6, .5), whole=True).box("ruby", at + (-.95, 2.7, -2.6), (.5, .6, .5), whole=True)
    q.horn(["pinky"], (at + (0, .8, 2.4), at + (-1.4, 0, 4.6), at + (-1, -2.6, 5.6), at + (-2.4, -4.4, 5)), .7, .4, 6)
    f.part("szczur", q, at, "tulow")

    # he looks round, whispers behind his hand, waves the hunter closer with the whole arm and opens his coat
    f.move("tulow", (0, (0, 0, 0)), (24, (-3, 10, 0)), (52, (-3, -10, 0)), (68, (-9, 0, 0)), (100, (-9, 4, 0)), (136, (-7, 4, 0)), (148, (2, 0, 0)), (200, (2, 0, 0)), (214, (0, 0, 0)))
    f.move("glowa", (0, (0, 0, 0)), (12, (0, 34, 0)), (28, (0, 34, 2)), (40, (0, -36, 0)), (56, (0, -36, -2)), (68, (4, 0, 0)), (100, (4, 6, 8)), (134, (2, 6, 8)), (150, (-14, 14, 0)), (170, (-4, 0, -6)), (200, (0, 0, 6)), (212, (0, 0, 0)))
    f.move("oczy", (0, (0, 0, 0)), (6, (0, 0, 0), (-.5, 0, 0)), (28, (0, 0, 0), (-.5, 0, 0)), (32, (0, 0, 0), (.5, 0, 0)), (56, (0, 0, 0), (.5, 0, 0)), (62, (0, 0, 0)))
    down, lips = ((-20, 3, 10), (-63, 4, 1), (11, -8, 73)), ((26, 0, -3), (43, 16, 23), (29, -14, 25))
    out, near = ((37, 3, 0), (-25, -1, 0), (-4, 0, 1)), ((14, 6, -3), (46, 0, 8), (55, -6, 12))
    for name, late, i in ("reka_p", 0, 0), ("przedramie", 0, 1), ("dlon", 2, 2):
        waves = [(108 + 7 * k + late, (near if k % 2 else out)[i]) for k in range(6)]
        f.move(name, (0, down[i]), (56 + late, down[i]), (70, lips[i]), (96 + late, lips[i]), *waves, (143 + late, near[i]), (156 + late, down[i]))
    f.move("pola", (0, (0, 0, 0)), (146, (0, 0, 0)), (158, (0, 152, 0), "out"), (164, (0, 144, 0)), (196, (0, 148, 0)), (208, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (146, (0, 0, 0)), (158, (0, 84, 0), "out"), (164, (0, 79, 0)), (196, (0, 82, 0)), (208, (0, 0, 0)))
    f.move("szczur", (0, (0, 0, 0)), (14, (10, 26, 0)), (30, (-6, -10, 0)), (44, (8, -30, 0)), (60, (0, 0, 0)), (64, (24, 0, 0), (0, -3.6, 2)), (104, (24, 0, 0), (0, -3.6, 2)), (110, (-8, -20, 0)), (150, (0, 0, 0)), (160, (14, -34, 0)), (196, (14, -34, 0)))
    f.on(150, "szelest", (-6, 14, -6)).on(160, "blysk", (-10, 21, -7)).on(172, "blysk", (-14, 15, -8)).on(184, "blysk", (-10, 15, -7)).on(204, "szelest", (-4, 14, -6))
    return f


FIGURES = {"lowcy/rusznikarz": rusznikarz, "lowcy/optyk": optyk, "lowcy/platnerz": platnerz, "lowcy/hodowca": hodowca, "lowcy/bankier": bankier,
           "lowcy/paser": paser}
