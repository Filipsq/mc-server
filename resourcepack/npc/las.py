"""The people of the village in the forest (LasPlugin.host). Three of them stand two blocks from each other: keep them slim."""

import math

from legendy_armor_kit import Piece, along, turned, unit

from .body import (arm, ball, bell, boot, brim, buttons, feather, head, leaf, legs, rod, spectacles, trunk, tube, v)
from .rig import Figure


def lantern(p, at, light="fire"):
    """A lantern that hangs from `at`, 6 high."""
    x, y, z = at
    p.round("ironly_d", (x, y - .4, z), .9, .8).round("ironly_d", (x, y - 1.4, z), 1.9, .9).round("ironly", (x, y - 5.8, z), 2, .9).box(light, (x, y - 3.6, z), (1.9, 3.2, 1.9), (0, 45, 0), whole=True).round("amber", (x, y - 3.6, z), 1.5, 2.6)
    for a in range(4):
        q = math.radians(45 + 90 * a)
        rod(p, "ironly_d", (x + math.sin(q) * 1.8, y - 1.4, z + math.cos(q) * 1.8), (x + math.sin(q) * 1.8, y - 5.8, z + math.cos(q) * 1.8), .5)
    return p


# ---- the shop: a pedlar who knows every path ----------------------------------------------------------------------


def kupiec():
    f = Figure("las/kupiec", "Pedlar of the forest", 110, 28)
    n = Piece()
    boot(n, 2.9, mat="hide", high=6.4, cuff="wool")
    legs(n, 2.8, 11.6, "sand_d", foot=6.8)
    n.flare("mossy_d", (0, 13, .4), (10, 7), (15, 12), 8, .8, sides="sew", folds=4)
    for x, y, z, m in ((6.6, 8, -1.6, "ochre_d"), (-7, 7, 2, "red_d"), (3, 7.6, 6.4, "plaid_g"), (-3.4, 8.6, 6, "ochre_d")):       # patches
        n.box(m, (x, y, z), (.6, 3, 3) if abs(x) > 5 else (3, 3, .6), (0, 0, 12 if x > 0 else -12) if abs(x) > 5 else (-16, 0, 8))
    f.part("nogi", n)
    t = Piece()
    trunk(t, "ochre_d", 11.2, 22.4, 10, 6.4, .8)
    t.box("mossy", (3.6, 17, -3.6), (3.6, 11.4, 1.4), (0, 8, -5), True).box("mossy", (5, 17.4, .2), (1.6, 11, 7.4), pair=True).box("mossy", (0, 17.4, 3.9), (11, 11.4, 1.2))
    t.box("hide", (0, 12, 0), (11, 1.9, 8)).box("goldy", (0, 12, -4.3), (2.2, 2.2, .7))
    t.box("hide_d", (-4, 9.8, -3.8), (3.4, 3.6, 2.4), (0, 0, -6)).box("goldy", (-4, 10.4, -5.1), (.8, .8, .4))
    for x, y in ((3.8, 10.4), (5, 9.8)):       # mushrooms at the belt
        t.box("wool", (x, y, -4.2), (.8, 2, .8)).round("berry", (x, y + 1.2, -4.2), 1.3, .9).box("bright", (x + .4, y + 1.7, -4.9), (.5, .4, .4))
    # a pack as high as he is
    t.box("hide", (0, 18, 7.4), (9.6, 11, 5.6)).box("hide_d", (0, 21.6, 7.8), (10.2, 4.6, 6.2), (-6, 0, 0)).box("goldy", (2.6, 18.6, 10.4), (1.2, 1.4, .7), pair=True).box("hide_d", (2.6, 17, 10.3), (1, 5, .5), pair=True)
    tube(t, "plaid_g", (-6.4, 25.6, 7.6), (6.4, 25.6, 7.6), 2.4)
    for s in (1, -1):
        t.round("hide_d", (4 * s, 25.6, 7.6), 2.6, .9, (0, 0, 90))
    rod(t, "wood", (5.6, 13, 8), (6.4, 33, 9), 1).box("ironly", (6.4, 33.4, 9), (1.4, 2, 5.4))      # a pickaxe
    t.round("coppery", (-6, 16.6, 8.4), 2.4, 1.6, (0, 0, 90)).round("ironly_d", (-7, 16.6, 8.4), 1.7, .5, (0, 0, 90))        # a pan
    f.part("tulow", t, (0, 11.2, 0))
    y = 23.4
    h = head("peach", "i_brown", "h_grey", smile=1.3, eye=(2.1, 4.7), nose=(2.2, 2.6, 2.4), size=(8, 8, 7.8), mouth=None)
    h.box("h_grey", (0, 1.6, -4), (6.4, 2.6, 1.6)).box("h_grey", (0, -.2, -4.2), (4.4, 2.2, 1.6), (-6, 0, 0)).box("lips", (0, 2, -4.8), (1.8, .5, .3)).horn(["h_grey"], ((.3, 2.9, -4.8), (2.4, 2.4, -5.2), (3.4, 1, -4.6)), 1.3, .6, 4, True)
    h.box("mossy", (0, 8.8, .4), (9.8, 2.2, 9.2)).box("mossy", (4.6, 4.4, .6), (1.4, 8.8, 8.6), (0, 0, 3), True).box("mossy", (0, 4.4, 4.8), (9.6, 9, 1.4)).horn(["mossy", "mossy_d"], ((0, 9.6, 2.4), (0, 12, 5), (1, 10, 8.4), (2, 6.4, 9)), 5, 1.4, 6)
    h.box("mossy_d", (0, 9.2, -4.4), (9.8, 1.5, 1.2), (-10, 0, 0)).box("mossy_d", (4.7, 4.6, -4), (1.3, 8.6, 1), (0, 0, 3), True).box("mossy_d", (0, .2, .6), (10.4, 2, 8.4))
    leaf(h, "autumn", (2.6, 9.6, -4.6), (.8, 1, -.2), 3.4, 2)
    leaf(h, "leafy", (2.4, 9.6, -4.6), (-.4, 1, -.3), 3, 1.7)
    f.part("glowa", h.moved((0, y, -.2)), (0, y, -.2), "tulow")
    k, at = Piece(), v(-7.4, 24.4, 0)         # a raven on his shoulder
    k.box("raven", at + (0, 2, .6), (3, 3.6, 4.6), (-24, 0, 0)).box("raven", at + (0, 4.8, -1.2), (2.7, 2.7, 2.8)).horn(["dark_d", "black"], (at + (0, 4.7, -2.4), at + (0, 4.6, -4), at + (0, 3.9, -5)), 1.2, .5, 3).box("raven", at + (0, 1.2, 3.8), (2, .8, 3.4), (-34, 0, 0)).box("raven", at + (1.6, 2.1, .9), (.6, 2.8, 4.2), (-28, 0, 0)).box("raven", at + (-1.6, 2.1, .9), (.6, 2.8, 4.2), (-28, 0, 0)).box("i_gold", at + (1.35, 5.2, -1.7), (.3, .8, .8)).box("i_gold", at + (-1.35, 5.2, -1.7), (.3, .8, .8)).box("black", at + (.6, .1, -.2), (.6, .8, 1.4)).box("black", at + (-.6, .1, -.2), (.6, .8, 1.4))
    f.part("kruk", k, at, "tulow")
    hand = (8, 22.4, -9)
    r = arm((6, 20.8, 0), (10.4, 16.6, -2.6), hand, "mossy", skin="peach", grip=(0, 0, -1), w=4, cuff="mossy_d", hand="hide")
    f.part("reka_p", r, (6, 20.8, 0), "tulow")
    g = lantern(Piece(), (8, 19.6, -10.4))
    rod(g, "ironly_d", (8, 22.2, -10.4), (8, 19.4, -10.4), .6)
    f.part("latarnia", g, (8, 22.2, -10.4), "reka_p")
    l = arm((-6, 20.8, 0), (-9.8, 15, -2.6), (-5.6, 16, -9.6), "mossy", skin="peach", flat=(.1, 1, 0), w=4, cuff="mossy_d", hand="hide", left=True)
    x, z = -5.4, -10.4
    l.box("wool", (x, 18.2, z), (1.5, 2.6, 1.5)).round("autumn", (x, 19.8, z), 2.6, 1.1).round("autumn", (x, 20.7, z), 1.7, .9).box("bright", (x + 1.2, 20.5, z - 1.4), (.7, .5, .7)).box("bright", (x - 1.4, 20.4, z - .6), (.6, .5, .6)).box("wool", (x + 2, 17.6, z + .8), (1, 1.6, 1)).round("berry", (x + 2, 18.6, z + .8), 1.4, .9)
    f.part("reka_l", l, (-6, 20.8, 0), "tulow")
    f.breathe("tulow", .3, 1, slow=2)
    f.move("latarnia", *[(i * 11, (10 * math.cos(i * 1.257), 0, 8 * math.sin(i * 1.257))) for i in range(10)])
    f.move("reka_p", (0, (0, 0, 0)), (24, (10, 6, 0)), (60, (10, 6, 0)), (84, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (62, (0, 0, 0)), (72, (16, 8, 0)), (92, (16, 8, 0)), (102, (0, 0, 0)))
    f.move("glowa", (0, (0, 0, 0)), (24, (4, -20, 0)), (54, (4, -20, 0)), (70, (-10, 14, 6)), (92, (-10, 14, 6)))
    f.move("kruk", (0, (0, 0, 0)), (16, (0, 0, 0)), (20, (0, -30, 0), "out"), (34, (0, -30, 0)), (38, (-26, -30, 0), "hit"), (42, (0, -30, 0)), (56, (0, 0, 0)), (74, (0, 0, 0)), (78, (0, 24, 10), "out"), (96, (0, 24, 10)))
    f.on(30, "iskierki", (8, 16, -11))
    return f


# ---- the axes: a lumberjack who never stops chopping -----------------------------------------------------------------


def drwal():
    f = Figure("las/drwal", "Lumberjack of the village", 64, 29)
    n = Piece()
    boot(n, 3.4, mat="hide", high=7, w=4.8, cuff="wool", toe=-12)
    legs(n, 3.3, 12, "denim_d", w=4.9, foot=7.4)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "plaid", 11.6, 23.2, 12, 7.4, .8)
    t.box("plaid", (3, 20.8, -4), (5.6, 4.4, 1.6), (-5, 6, 0), True)
    rod(t, "hide_d", (3.4, 13, -4.6), (4.2, 23.6, -1.6), 1.6, .8, pair=True)
    rod(t, "hide_d", (4.2, 23.6, -1), (2, 13, 4.2), 1.6, .8, pair=True)
    t.box("hide_d", (0, 12, 0), (12.6, 2, 8.6)).box("goldy", (0, 12, -4.6), (2.6, 2.4, .7)).box("goldy", (3.5, 13.6, -5), (1.3, 1.3, .5), pair=True)
    t.box("plaid", (0, 23.4, .3), (8.4, 1.8, 6.8))
    f.part("tulow", t, (0, 11.6, 0))
    y = 24.2
    h = head("tanned", "i_brown", "h_black", smile=.7, eye=(2.2, 5.1), nose=(2.4, 2.1, 1.9), size=(8.8, 8.4, 8.2), mouth=None, angry=4)
    h.box("h_black", (0, 2, -4), (8.8, 3.6, 1.8)).box("h_black", (0, -.4, -4.2), (7.2, 3, 2.2), (-8, 0, 0)).box("h_black", (0, -2.8, -4.3), (5, 2.8, 2), (-12, 0, 0)).box("h_black", (4.2, 3.4, -1.8), (1.2, 5, 4), pair=True).box("lips", (0, 2.3, -5), (2.2, .6, .3))
    h.horn(["h_black"], ((.3, 3.2, -5), (2.6, 3, -5.8), (4.2, 1.6, -5)), 1.6, .8, 4, True).box("h_black", (0, 4, 4.2), (8.8, 5.6, 1.2))
    h.box("red_d", (0, 8.3, .1), (9.5, 2.8, 9.1)).box("red", (0, 10.6, .3), (8.8, 2.6, 8.6)).box("red", (0, 12.2, .5), (6.6, 1.6, 6.6))
    for i in range(7):
        h.box("red", (-4.2 + 1.4 * i, 8.3, -4.55), (.7, 2.6, .4))
    ball(h, "wool", (0, 14, .5), 1.9)
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    # both hands on the axe; it ends in the log at rest
    a, b = v(1.6, 18.6, -8.6), v(1.6, 14.4, -21)
    way = unit(b - a)
    p = arm((7.2, 21.6, 0), (9.6, 17.2, -3.8), a + way * 4.4 + (.4, 0, 0), "plaid", skin="tanned", grip=way, w=4.8, rolled=True, k=1.05)
    p.extend(arm((-7.2, 21.6, 0), (-8, 16.4, -3.4), a + way * -.6 - (.4, 0, 0), "plaid", skin="tanned", grip=way, w=4.8, rolled=True, left=True, k=1.05))
    rod(p, "wood", a - way * 3.4, b + way * 1.6, 1.4, 1.7, side=(1, 0, 0)).box("hide_d", a - way * 3, (1.9, 1.6, 2.2), along(way))
    down = unit(v(0, way[2], -way[1]))          # square to the handle, towards the log
    down = down if down[1] < 0 else -down
    for out, high, wide, thick, name in ((1.9, 2.6, 3.4, 1.5, "ironly_d"), (3.5, 2, 4.8, 1.1, "ironly"), (4.7, 1.4, 6, .6, "white")):
        p.box(name, b + down * out, (thick, high, wide), along(down, tuple(way)), soft=True)
    p.box("red_d", b + down * .4, (2.2, 2.2, 3.2), along(down, tuple(way))).box("ironly_d", b - down * 1.4, (2, 2, 2.6), along(down, tuple(way)))
    f.part("rece", p, (0, 21.6, 0), "tulow")
    s = Piece()             # a stump and chips around it
    s.round("barky", (1.6, 2.6, -21.6), 5.4, 5.2).round("plank", (1.6, 5.3, -21.6), 4.9, .5).round("plank_d", (1.6, 5.5, -21.6), 3.2, .3).round("plank", (1.6, 5.7, -21.6), 1.8, .3)
    for a0 in (20, 140, 250):
        q0 = math.radians(a0)
        s.horn(["barky", "barky_d"], ((1.6 + math.sin(q0) * 4.4, 2.4, -21.6 + math.cos(q0) * 4.4), (1.6 + math.sin(q0) * 6.8, .8, -21.6 + math.cos(q0) * 6.8)), 2.4, 1.2, 2)
    for i, (x, z) in enumerate(((-6, -17), (8.6, -18), (7.6, -13.6), (-5.4, -24))):
        s.box("plank", (x, .3, z), (2.2, .5, 1.1), (0, 50 * i, 8))
    f.part("pniak", s, (1.6, 0, -21.6))
    for side, name in ((1, "polano_p"), (-1, "polano_l")):     # two halves of the log: they fall apart, then the next one stands there
        g = Piece()
        for x, d in ((1, 5.2), (2.4, 3.6)):
            g.box("barky", (1.6 + side * x, 8.7, -21.6), (1.7 if x < 2 else 1.4, 5.8, d))
        g.box("plank", (1.6 + side * .2, 8.7, -21.6), (.5, 5.9, 5)).box("plank", (1.6 + side * 1.1, 11.6, -21.6), (1.7, .4, 4.6)).box("plank", (1.6 + side * 2.3, 11.6, -21.6), (1.1, .4, 3))
        f.part(name, g, (1.6 + side * 1.6, 5.8, -21.6))
        f.move(name, (0, (0, 0, 0), (side * 1.2, 0, 0), "hold"), (3, (0, 0, -side * 40), (side * 3.4, .4, 0), "out"), (9, (0, side * 20, -side * 92), (side * 6.4, -4.6, 0), "hit"),
               (30, (0, side * 20, -side * 92), (side * 6.4, -4.6, 0)), (30.5, (0, 0, 0), (0, -14, 0), "hold"), (36, (0, 0, 0), (0, -14, 0)), (37, (0, 0, 0), (0, 0, 0), "out"), (62.9, (0, 0, 0), (0, 0, 0)), (63, (0, 0, 0), (side * 1.2, 0, 0), "hold"))
    f.move("rece", (0, (-4, 0, 0)), (5, (-6, 0, 0)), (14, (10, 0, 0)), (30, (12, 0, 0)), (40, (40, 0, 0)), (54, (136, 0, 0)), (57, (140, 0, 0)), (63.9, (-4, 0, 0), "hit"))
    f.move("tulow", (0, (-9, 0, 0)), (12, (0, 0, 0)), (40, (0, 0, 0)), (56, (9, 0, 0)), (63.9, (-9, 0, 0), "hit"))
    f.move("glowa", (0, (-6, 0, 0)), (14, (4, 14, 0)), (28, (2, 14, 0)), (42, (-8, 0, 0)), (56, (-16, 0, 0)))
    f.on(63, "rabanie", (1.6, 9, -21.6)).on(37, "stuk_cichy", (1.6, 8, -21.6))
    return f


# ---- the building site: a builder with her saw horse ------------------------------------------------------------------


def budowniczy():
    f = Figure("las/budowniczy", "Builder of the village", 72, 26)
    n = Piece()
    boot(n, 3.2, mat="hide", high=6, w=4.8, cap="ironly")
    legs(n, 3.1, 10.6, "denim", w=4.9, knee="hide")
    f.part("nogi", n)
    t = Piece()
    trunk(t, "ochre", 10.2, 20.8, 11.4, 7, .8, .8)
    t.box("hide", (0, 13, -4.2), (9, 5.6, .9)).box("hide_d", (0, 10.8, 0), (12.2, 2.2, 8.6)).box("goldy", (0, 10.8, -4.6), (2.4, 2.4, .7))
    for x, m, z in ((5, "ironly", -3), (6, "ochre_d", 0), (-5, "red", -3)):       # tools in the belt
        t.box("hide_d", (x, 9.2, z), (2.8, 3.4, 2.8)).box("plank", (x, 11.8, z), (.8, 3, .8)).box(m, (x, 13.2, z), (1.3, 1.3, 1.6))
    t.box("ochre", (0, 21, .2), (8, 1.8, 6.6)).box("teal", (0, 20.4, -3.4), (6.4, 1.8, 1.6)).box("teal", (1.6, 18.6, -4.3), (2, 3.2, .8), (0, 0, 14))
    tube(t, "paper", (-7, 14, 5), (5, 22, 5.4), 1.2)       # a rolled plan on her back
    t.box("ruby_c", (-1, 18, 5.2), (1.6, 3.2, 3), (0, 0, 56))
    f.part("tulow", t, (0, 10.2, 0))
    y = 21.6
    h = head("umber", "i_green", "h_black", lashes="black", smile=1.4, eye=(2.2, 4.7), size=(8.6, 8, 8.2), nose=(1.8, 1.6, 1.5))
    for x, z, k in ((4.6, 3, 3), (5.2, 1, 2.8), (4.4, .6, 2.6), (3, 4.6, 3), (0, 4.8, 3.2)):       # curls
        for s in (1, -1) if x else (1,):
            ball(h, "h_black", (x * s, 1.6 + (k - 2.6) * 6, z), k * .62)
            ball(h, "h_black", (x * s * 1.02, 4.8, z + .4), k * .6)
    h.box("h_black", (3, 7.3, -4.2), (3, 1.7, 1.2), (0, 0, -14), True).box("h_black", (0, 5, 4), (8, 5, 1.4))
    h.box("goldy", (0, 9.2, .1), (9.6, 2.2, 9.4)).round("goldy", (0, 10.8, .2), 4.7, 2.4).round("goldy", (0, 12, .2), 3.4, 1).box("goldy", (0, 8.5, -5.4), (8.4, .9, 3), (6, 0, 0)).box("goldy_d", (0, 11, .2), (1.8, 3.2, 9.2)).box("goldy_d", (0, 8.3, .1), (9.9, .7, 9.7))       # a helmet
    h.box("hide_d", (0, 9.8, -4.9), (9.4, 1.2, .8)).round("goldy_d", (2, 10, -5.2), 1.7, .7, (84, 0, 0), True).round("glow_i", (2, 10, -5.5), 1.2, .5, (84, 0, 0), True)
    h.box("plank", (-5, 4.4, -.6), (.8, .8, 6.4), (6, 4, 0)).box("ironly_d", (-5.05, 4.75, -4), (.6, .6, 1), (6, 4, 0))        # a pencil behind her ear
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    o = Piece()             # a saw horse with a plank
    for z in (-13.4,):
        for x in (-6.4, 6.4):
            rod(o, "plank_d", (x - 1, 0, z - 3.4), (x, 9, z), 1.5, 1.5).box("plank_d", (x, 8.6, z), (1.7, 1.7, 3))
            rod(o, "plank_d", (x + 1, 0, z + 3), (x, 9, z), 1.5, 1.5)
        rod(o, "plank_d", (-6.4, 4.6, z), (6.4, 4.6, z), 1.2)
    o.box("plank", (0, 10.2, -13.4), (19, 1.6, 5.2)).box("plank_d", (0, 11.05, -13.4), (18.6, .15, .5))
    o.box("plank_d", (3.4, 8, -13.4), (4.4, 3.4, 4))       # what the plank is nailed to
    for x in (-6.8, -3.6):
        o.box("ironly", (x, 11.2, -13.4), (1, .5, 1))
    f.part("kozial", o, (0, 9, -13.4))
    g = Piece()             # the nail goes in with every blow
    g.box("ironly", (3.4, 12.8, -13.4), (.6, 3.6, .6)).box("ironly", (3.4, 14.6, -13.4), (1.5, .5, 1.5))
    f.part("gwozdz", g, (3.4, 11, -13.4))
    hand, end = v(8.4, 17.4, -8.6), v(3.4, 17.2, -13.4)
    r = arm((6.8, 19.4, 0), (11.4, 15, -2.6), hand, "ochre", skin="umber", grip=unit(end - hand), w=4.6, rolled=True, band="hide_d")
    way = unit(end - hand)
    rod(r, "plank", hand - way * 3.6, end, 1.3).box("hide_d", hand - way * 3, (1.8, 2, 1.8), along(way)).box("ironly_d", end, (3, 4.6, 3), (0, 46, 0)).box("ironly", end - (0, 2.1, 0), (3.4, .9, 3.4), (0, 46, 0)).box("ironly", end + (0, 2.4, 0), (1.6, 2, 2.6), (0, 46, 0))
    f.part("reka_p", r, (6.8, 19.4, 0), "tulow")
    l = arm((-6.8, 19.4, 0), (-10, 13.8, -4), (-2.2, 12.8, -12), "ochre", skin="umber", flat=(0, -1, 0), w=4.6, rolled=True, left=True, band="hide_d")
    f.part("reka_l", l, (-6.8, 19.4, 0), "tulow")
    down, up = [(0, (0, 0, 0), (0, 0, 0))], [(0, (0, 0, 0), "hit")]
    for i in range(3):          # three blows, each drives it deeper
        at = 14 * i
        up += [(at + 9, (50 - 4 * i, -26, 0)), (at + 13.9, (-7 * (i + 1) * .42, 0, 0), "hit")]
        down += [(at + 13.8, (0, 0, 0), (0, -.95 * i, 0)), (at + 14.2, (0, 0, 0), (0, -.95 * (i + 1), 0), "out")]
        f.on(at + 14, "gwozdz", (3.4, 14 - i, -13.4))
    f.move("reka_p", *up, (54, (26, 14, 22)), (64, (26, 14, 22)), (71.5, (0, 0, 0)))
    f.move("gwozdz", *down, (60, (0, 0, 0), (0, -2.85, 0)), (60.5, (0, 0, 0), (0, -4.2, 0)), (66, (0, 0, 0), (0, -4.2, 0)), (67, (0, 0, 0), (0, 0, 0), "out"))
    f.move("reka_l", (0, (0, 0, 0)), (46, (0, 0, 0)), (58, (18, -8, 0)), (64, (18, -8, 0)), (70, (0, 0, 0)))
    f.breathe("tulow", .15, -2, slow=1)
    f.move("glowa", (0, (-16, -8, 0)), (42, (-18, -8, 0)), (52, (-2, 12, 0)), (62, (-2, 12, 6)))
    return f


# ---- the watch: he keeps the light --------------------------------------------------------------------------------------


def straznik():
    f = Figure("las/straznik", "Night watch of the village", 100, 31)
    n = Piece()
    boot(n, 3.1, mat="ironly_d", sole="black", high=6.6, w=4.6, cuff="ironly", cap="ironly")
    legs(n, 3, 12.4, "dark", w=4.6, knee="ironly", foot=7)
    n.flare("teal_d", (0, 13, 0), (11, 7), (14, 11), 6.4, .8, folds=3, hem=("goldy_d", .8))
    f.part("nogi", n)
    t = Piece()
    trunk(t, "ironly_d", 12.2, 24, 11.4, 7, 0, .8)
    t.box("teal_d", (0, 17.6, -4.2), (7.4, 11.4, 1.1)).box("goldy_d", (3.8, 17.6, -4.3), (.7, 11.4, 1.1), pair=True).box("goldy", (0, 19, -4.9), (4.2, 4.2, .6), (0, 0, 45)).box("teal_d", (0, 19, -5.1), (3.2, 3.2, .5), (0, 0, 45))
    t.box("fire", (0, 18.7, -5.4), (1.6, 1.6, .4), (0, 0, 45), whole=True).box("fire", (0, 19.9, -5.4), (.8, 1.6, .4), whole=True)
    t.box("hide", (0, 12.8, 0), (12, 2, 8.4)).box("goldy", (0, 12.8, -4.6), (2.4, 2.4, .7))
    t.box("teal", (0, 13.4, 4.8), (12.4, 21.6, 1), (5, 0, 0)).box("goldy_d", (0, 3, 5.8), (12.6, .9, 1.1), (5, 0, 0))
    t.box("wool", (0, 24, .2), (12.8, 2.2, 8.6)).tufts("wool", [(x, 24, -4) for x in (-5, -2.5, 0, 2.5, 5)], (2.6, 2.6, 1.8), 4)
    rod(t, "goldy", (-3.8, 11.4, -5), (-5.4, 7, -5.2), .6).round("goldy", (-5.6, 6.4, -5.2), 1.3, .5, (90, 0, 0))       # keys
    f.part("tulow", t, (0, 12.2, 0))
    y = 25.2
    h = head("tanned", "i_teal", "h_brown", smile=.5, eye=(2.1, 4.7), size=(8.2, 8.2, 8), nose=(1.8, 2.1, 1.7), angry=6, mouth=None, ears=False)
    h.box("h_brown", (0, 1.3, -3.8), (7.2, 2.6, 1.6)).box("h_brown", (0, -.4, -3.9), (4.6, 1.8, 1.6)).box("lips", (0, 1.9, -4.5), (2, .5, .4)).horn(["h_brown"], ((.3, 2.6, -4.6), (2.2, 2.4, -5.2), (3.4, 1.2, -4.6)), 1.3, .6, 4, True)
    h.box("ironly", (0, 8.8, .1), (9.4, 3, 9.2)).box("ironly", (0, 10.8, .3), (7.4, 1.8, 7.4)).box("ironly_d", (0, 7.6, 0), (9.8, 1, 9.6)).box("ironly", (4.6, 4, .8), (1.2, 6.8, 7), pair=True).box("ironly", (0, 4.6, 4.5), (9.2, 7.6, 1.2)).box("goldy_d", (0, 6.4, -4.9), (1.2, 4, 1)).box("goldy", (0, 9.2, -4.7), (2.2, 2.2, .7), (0, 0, 45))
    h.horn(["teal", "teal", "teal_d"], ((0, 11.4, -3), (0, 15.4, 0), (0, 13, 5.6), (0, 6.6, 8)), 2, 1.4, 7, bulge=1.6, flat=.7)
    f.part("glowa", h.moved((0, y, -.3)), (0, y, -.3), "tulow")
    hand = v(10.4, 19.6, -5.6)
    r = arm((7, 22, 0), (11.4, 16.8, -1), hand, "ironly_d", "ironly", "tanned", grip=(0, 1, 0), w=4.6, cuff="goldy_d", hand="hide_d")
    r.box("ironly", (8.2, 24, 0), (6, 2.6, 7.6), (0, 0, -20)).box("goldy_d", (8.6, 22.6, 0), (6.2, .8, 7.8), (0, 0, -20))
    f.part("reka_p", r, (7, 22, 0), "tulow")
    s, (x, _, z) = Piece(), hand            # a halberd
    tube(s, "plank_d", (x, .6, z), (x, 41, z), .85).round("ironly", (x, .8, z), 1.2, 1.6).round("goldy_d", (x, 35, z), 1.3, 1.2).box("teal", (x + .9, 32.4, z), (.6, 4.4, 1.8), (0, 0, 8)).box("teal_d", (x - .9, 32.6, z), (.6, 4, 1.8), (0, 0, -8))
    s.shard("ironly", (x, 40.4, z), (0, 1, 0), 6.4, 1.9)
    s.box("ironly_d", (x, 37.6, z), (2.2, 4.4, 2.4))
    for d, high, thick, name in ((1.9, 3.4, 1.2, "ironly_d"), (3.2, 4.8, .9, "ironly"), (4.4, 6.4, .5, "white")):
        s.box(name, (x, 37.6 - d * .12, z - d), (thick, high, 1.6), soft=True)
    s.horn(["ironly_d", "ironly"], ((x, 38, z + .4), (x, 38.4, z + 2.8), (x, 36.4, z + 5)), 2, .7, 4)
    f.part("halabarda", s, hand, "reka_p")
    at = v(-11.4, 23.4, -9)
    l = arm((-7, 22, 0), (-12, 17.6, -3), at, "ironly_d", "ironly", "tanned", grip=(0, 0, -1), w=4.6, cuff="goldy_d", hand="hide_d", left=True)
    l.box("ironly", (-8.2, 24, 0), (6, 2.6, 7.6), (0, 0, 20)).box("goldy_d", (-8.6, 22.6, 0), (6.2, .8, 7.8), (0, 0, 20))
    f.part("reka_l", l, (-7, 22, 0), "tulow")
    g = Piece()
    rod(g, "ironly_d", at + (0, 0, -1.6), at + (0, -2.6, -1.6), .6)
    lantern(g, at + (0, -2.4, -1.6))
    f.part("latarnia", g, at + (0, -.2, -1.6), "reka_l")
    f.breathe("tulow", .3, .8, slow=2)
    f.move("reka_l", (0, (0, 0, 0)), (16, (10, 18, 0)), (34, (10, 18, 0)), (58, (8, -16, 0)), (76, (8, -16, 0)), (94, (0, 0, 0)))
    f.move("glowa", (0, (0, 0, 0)), (16, (0, 26, 0)), (34, (0, 26, 0)), (58, (0, -22, 0)), (76, (0, -22, 0)), (94, (0, 0, 0)))
    f.move("latarnia", *[(i * 10, (9 * math.cos(i * 1.2566), 0, 10 * math.sin(i * 1.2566))) for i in range(10)])
    f.move("reka_p", (0, (0, 0, 0)), (78, (0, 0, 0)), (86, (12, 0, 0), (0, 2.4, 0)), (90, (0, 0, 0), (0, 0, 0), "hit"))
    f.move("halabarda", (0, (0, 0, 0)), (78, (0, 0, 0)), (86, (-12, 0, 0)), (90, (0, 0, 0), "hit"))
    f.on(90, "stuk", (10.4, .4, -5.6)).on(46, "iskierki", (-11, 18, -11))
    return f


FIGURES = {"las/kupiec": kupiec, "las/drwal": drwal, "las/budowniczy": budowniczy, "las/straznik": straznik}
