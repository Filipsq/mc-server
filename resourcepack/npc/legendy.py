"""The keepers of the Colosseum. Who stands where: Colosseum.HOSTS and STATIONS; what they open: Plaza.NAMES."""

import math

import legendy_armor_kit as kit
from legendy_armor_kit import Piece, along, turned, unit

from .body import (arm, ball, bell, boot, braid, brim, buttons, feather, fist, head, leaf, legs, mirrored, palm, rod, spectacles, trunk, tube, v)
from .rig import Figure


def rivets(p, mat, spots, size=.8, turn=(0, 0, 0), pair=False):
    for at in spots:
        p.box(mat, at, (size, size, size), turn, pair)
    return p


# ---- the forge station: a golem with a furnace in its belly ------------------------------------------


def hammer(hand, end, face=(0, -1, 0), big=1.):
    """A sledgehammer: held at hand, its head at end strikes towards face."""
    p, hand, end = Piece(), v(*hand), v(*end)
    way = unit(end - hand)
    rod(p, "wood", hand - way * 5.4, end, 1.8 * big)
    rod(p, "hide_k", hand - way * 3.4, hand + way * 3, 2.3 * big)
    rod(p, "brass", hand - way * 6, hand - way * 4.8, 2.7 * big)
    m, q = along(-v(*face), way), Piece()
    q.box("ash_d", (0, 0, 0), (5.2, 6.4, 5.2)).box("ash", (0, 0, 0), (4.4, 6.6, 5.8))
    for s in (-1, 1):
        q.box("ironly_d", (0, 3.6 * s, 0), (6.4, 2.2, 6.4)).box("ironly", (0, 5 * s, 0), (5.6, 1, 5.6))
        q.box("brass", (0, 2.2 * s, 0), (5.9, .8, 5.9))
        q.box("ember", (2.8 * s, 0, 0), (.4, 2.2, 2.2), (45, 0, 0))
        q.box("ember", (0, 0, 2.8 * s), (2.2, 2.2, .4), (0, 0, 45))
    return p.extend(q.moved(end, m) if big == 1 else q.moved(end, m))


def anvil(p, x, y, z, mat="ironly", low="ironly_d"):
    """An anvil that stands on x, y, z; its horn points to -x. 9 high."""
    p.box(low, (x, y + .9, z), (11, 1.8, 9)).box(mat, (x, y + 2.1, z), (9, .9, 7.2))
    p.box(low, (x, y + 3.9, z), (5.4, 3.4, 4.6)).box(mat, (x, y + 5.4, z), (7.6, 1.2, 5.6))
    p.box(low, (x + 1, y + 6.8, z), (13, 1.8, 6.4)).box(mat, (x + 1, y + 8.2, z), (13.4, 1.4, 6.8))
    p.horn([mat, mat, low], ((x - 5, y + 7.5, z), (x - 9, y + 7.9, z), (x - 12.4, y + 8.5, z)), 4.6, 1.2, 5)
    p.box("black", (x + 5.6, y + 8.86, z), (1.2, .3, 1.2)).box(mat, (x + 7.4, y + 7.6, z), (1.2, 1.4, 5))
    return p


def kowal():
    f = Figure("legendy/kowal", "Kowal, the furnace golem of the forge station", 52, 29.5)
    n = Piece()
    # legs: stacked stones with hot joints between them, iron shoes
    n.box("ash_d", (5, 1.1, -1), (8, 2.2, 10), (0, -8, 0), True).box("ironly_d", (5.1, 1.5, -4.6), (8.2, 2.6, 3.4), (0, -8, 0), True)
    n.box("brass", (5.05, 2.9, -3.8), (8.4, .7, 2.2), (0, -8, 0), True)
    n.box("magma", (4.9, 3.1, .2), (5.4, 1, 5.8), pair=True).box("rock_k", (4.9, 5.4, .2), (7.2, 3.8, 7.4), (0, -6, 0), True)
    n.box("ash", (5.3, 5.8, -3.5), (5.2, 3.2, 1.6), (6, -8, 0), True)
    n.box("magma", (4.7, 7.6, .3), (4.8, 1, 5.2), pair=True).box("rock_kd", (4.6, 9.4, .3), (6.8, 3, 7), (0, 0, -4), True)
    n.box("ash_d", (0, 10.6, .3), (12, 2.6, 8))
    f.part("nogi", n)

    t = Piece()
    # the belly is a furnace: a round iron door with a grate, fire behind it
    t.box("rock_kd", (0, 13, .6), (15, 4.6, 10.6)).box("rock_k", (0, 17.4, .8), (18, 6, 12)).box("rock_k", (0, 22.6, 1), (20.5, 5.6, 12.4))
    t.box("ash", (7.4, 23.6, -3.4), (7.6, 4.8, 5.4), (0, 8, -6), True).box("ash_d", (8.6, 17.6, -3.6), (3.4, 6.6, 4.6), (0, 10, 4), True)
    t.box("lava", (0, 16.6, -5.7), (9.4, 8.6, 1.2), whole=True)
    t.round("ironly_d", (0, 16.6, -5.9), 6.7, 1.4, (90, 0, 0)).round("lava", (0, 16.6, -6.2), 5, 1.2, (90, 0, 0))
    for i in range(8):
        a = math.pi * i / 4
        t.box("ironly", (math.sin(a) * 5.9, 16.6 + math.cos(a) * 5.9, -6.9), (4.6, 1.7, 1.2), (0, 0, -math.degrees(a)))
        t.box("brass", (math.sin(a + .39) * 6.1, 16.6 + math.cos(a + .39) * 6.1, -7.6), (1, 1, .7), (0, 0, -math.degrees(a)))
    for x in (-3, -1, 1, 3):
        t.box("ironly_d", (x, 16.6, -7), (.8, 9.4 if abs(x) < 2 else 8, .9))
    t.box("ironly", (0, 15, -7.2), (10, .9, .9)).box("ironly", (0, 18.4, -7.2), (10, .9, .9))
    t.box("ironly_d", (7.2, 16.6, -6.6), (1.4, 3.6, 1.6)).box("brass", (-7, 16.6, -7.2), (1.3, 3, 1.3))
    # iron bands round the chest, a chain and a collar
    t.box("ironly_d", (0, 21.6, .9), (21, 1.5, 13)).box("brass", (0, 25.6, .6), (15, 1.3, 11.6)).box("ash_d", (0, 26.2, .6), (12, 1.8, 9.6))
    rivets(t, "brass", [(x, 21.6, -5.8) for x in (4.6, 8.6)], 1.1, pair=True)
    rivets(t, "brass", [(x, 21.6, 7.5) for x in (2, 5.6, 9)], 1.1, pair=True)
    t.box("hide", (0, 11.4, .3), (15.8, 2.4, 11.4)).box("brass", (0, 11.4, -5.6), (4.4, 3.2, 1.2)).box("ember", (0, 11.4, -6.1), (2, 1.5, .8))
    t.box("hide_d", (6.4, 9.2, -4.6), (3.6, 4, 2.4), (0, 8, 4), True)
    rod(t, "ironly", (5.6, 12.4, -6.6), (5.2, 6.6, -6.9), .9).box("ironly_d", (5.7, 12.8, -6.6), (2.6, 1.6, 1.6))      # a small hammer in the belt
    # stacks on the back: copper pipes with a hot rim
    for s, h in ((1, 35.5), (-1, 32)):
        tube(t, "coppery", (5.4 * s, 20, 7.4), (6.4 * s, h, 8.8), 2.4)
        tube(t, "brass", (6.3 * s, h - 1.2, 8.7), (6.4 * s, h + .6, 8.9), 3.1)
        t.round("ember", (6.42 * s, h + .7, 8.9), 1.9, .4)
        tube(t, "brass", (5.9 * s, 26.4, 7.9), (5.95 * s, 27.6, 8), 2.9)
    t.box("ironly_d", (0, 19.4, 7.4), (9, 8, 1.6)).box("brass", (0, 19.4, 8.3), (6.6, 5.6, .6)).round("aqua", (0, 19.4, 8.6), 1.7, .7, (90, 0, 0))
    rod(t, "ironly", (0, 19.4, 9), (1, 20.3, 9), .4)
    f.part("tulow", t, (0, 11, 0))

    h = Piece()
    y = 25.4
    h.box("rock_k", (0, y + 4.4, -3), (10.4, 7, 9.4)).box("ash", (0, y + 8.2, -2.8), (9.4, 1.6, 8.6)).box("ash_d", (0, y + 5, 1.6), (9, 6.6, 1.4))
    h.box("ash_d", (0, y + 6.6, -8), (11.4, 2.2, 2.4), (-10, 0, 0)).box("ash", (3, y + 7.1, -8.4), (5, 1.8, 2.2), (-10, 0, 14), True)      # the brow
    h.box("fire", (2.6, y + 4.9, -7.8), (2.8, 1.7, .5), (0, 0, 8), True).box("bright", (2.2, y + 4.9, -8), (1.1, 1, .4), whole=True, pair=True)
    h.box("ash", (0, y + 3.8, -8.4), (2.4, 2.8, 2), (8, 0, 0))
    # the jaw is a coal scoop with teeth of iron, a beard of embers hangs over it
    h.box("ironly_d", (0, y + .7, -5), (11, 3.4, 8.4)).box("ironly", (0, y + 1.9, -9), (10.4, 1.2, 1.4)).box("brass", (5.4, y + 1.6, -4.4), (1.2, 2.8, 2.8), pair=True)
    for x in (.9, 2.7, 4.4):
        h.box("ironly", (x, y + 2.9, -8.9), (1.2, 1.5, 1), (0, 0, 0), True)
    h.box("ember", (0, y + 2.6, -7.7), (8.8, 1.4, 1), whole=True)
    for x, long in ((0, 3.6), (2.6, 3), (4.6, 2)):
        for s in (1, -1) if x else (1,):
            h.horn(["fire", "ember", "lava"], ((x * s, y + .6, -9), (x * s * 1.1, y - long * .5, -10.4), (x * s * .9, y - long, -9.4)), 2.7, .9, 4)
    # a mane of flames that the wind blows back
    for x, z, high, back in ((0, -5.4, 5, 3), (0, -2, 8.4, 5), (0, 1.4, 6.4, 6), (2.6, -3.8, 5.6, 4), (3, .2, 7, 6), (4.4, -1.6, 3.6, 3.4)):
        for s in (1, -1) if x else (1,):
            h.horn(["lava", "ember", "fire"], ((x * s, y + 8.4, z), (x * s * 1.45, y + 8.4 + high * .5, z - .6), (x * s * 1.1, y + 8.6 + high * .8, z + back * .4), (x * s * 1.3, y + 8.4 + high, z + back)), 3.3, .8, 5, bulge=.6)
    h.box("ironly", (5.6, y + 5, -2.6), (1.4, 3.4, 3.4), (45, 0, 0), True).box("brass", (6.2, y + 5, -2.6), (.8, 1.8, 1.8), pair=True)
    f.part("glowa", h, (0, y, -1.5), "tulow")

    def upper(s):
        p = Piece()
        p.box("rock_k", (12.6, 23.4, .4), (7.4, 7, 8.2), (0, 0, -14)).box("ash", (13.2, 26, .4), (7, 2.6, 8.8), (0, 0, -18))
        p.box("ironly_d", (13.3, 24.4, .4), (8, 1.6, 9), (0, 0, -16)).box("ash_d", (15.4, 27, .4), (2.4, 2.6, 3), (0, 0, -30))
        rivets(p, "brass", [(12, 24.8, -4.3), (15.6, 23.8, -4.3), (12, 24.8, 5.1), (15.6, 23.8, 5.1)], 1.1)
        p.box("magma", (13.8, 19.4, .2), (4, 1.6, 4.6)).box("rock_kd", (14, 17, 0), (5.4, 4.6, 6), (0, 0, 6))
        return p if s > 0 else mirrored(p)
    elbow, hand, end = (14.8, 15, -.8), (14, 14.6, -11), (7.4, 18.4, -20.6)

    def lower(e, h, grip):
        p, e, h = Piece(), v(*e), v(*h)
        way, m = unit(h - e), along(h - e, (0, 1, 0))
        p.box("magma", e, (4.2, 4, 4.2), m)
        rod(p, "rock_k", e + way * 1.4, h - way * 1, 6.6, 6.6, side=(0, 1, 0))
        rod(p, "ash", e + way * 2.6, h - way * 3, 7.4, 5, side=(0, 1, 0))
        rod(p, "ironly_d", h - way * 4, h - way * 2.4, 7.4, 7.4, side=(0, 1, 0))
        rod(p, "brass", h - way * 4.6, h - way * 3.9, 7.6, 7.6, side=(0, 1, 0))
        return p.extend(fist(h, way, grip, "ash_d", "ember", 1.35))
    f.part("reka_p", upper(1), (12, 23, 0), "tulow").part("reka_l", upper(-1), (-12, 23, 0), "tulow")
    low = lower(elbow, hand, unit(v(*end) - v(*hand)))
    f.part("dlon_p", low.extend(hammer(hand, end)), elbow, "reka_p")
    lh, tip = (-9.6, 14.2, -12), (-1.4, 13.6, -19.6)
    way = unit(v(*tip) - v(*lh))
    left = mirrored(lower(v(-14.4, 15.4, -1.6) * (-1, 1, 1), v(*lh) * (-1, 1, 1), way * (-1, 1, 1)))
    for s in (-1, 1):
        rod(left, "ironly_d", v(*lh) - way * 5 + (0, 1.1 * s, 0), v(*lh) + way * 3, 1)
        rod(left, "ironly_d", v(*lh) + way * 3, v(*tip) + (0, .8 * s, 0), 1)
    left.box("brass", v(*lh) + way * 3, (1.8, 1.8, 1.8), along(way))
    f.part("dlon_l", left, (-14.4, 15.4, -1.6), "reka_l")

    k = Piece()
    k.round("barky_d", (7, 1.7, -20.6), 7.2, 3.4).round("plank_d", (7, 3.5, -20.6), 6.6, .5).round("ironly_d", (7, 1.4, -20.6), 7.6, 1)
    anvil(k, 7, 3.6, -20.6)
    # the blade he works at: hottest where the hammer comes down
    rod(k, "ember", (-1.4, 13, -19.6), (15, 13, -21.2), 3, 1, side=(0, 1, 0))
    k.box("fire", (7.4, 13.1, -20.5), (5, 1.1, 3.3), (0, 5, 0), whole=True).box("ember", (15.4, 13, -21.25), (2.1, .98, 2.1), (0, 50, 0))
    rod(k, "ironly_d", (-1.7, 13, -23), (-1.3, 13, -16.2), 1.3, 1.5, side=(0, 1, 0))
    f.part("kowadlo", k, (7, 8, -20.6))
    f.move("tulow", (0, (0, 0, 0)), (15, (5, -15, 0)), (20, (6, -17, 0)), (24, (0, 0, 0), "hit"), (29, (1.5, -4, 0)), (33, (0, 0, 0), "hit"), (42, (0, 2, 0), (0, .3, 0)))
    f.move("reka_p", (0, (0, 0, 0)), (15, (58, -20, 0)), (20, (66, -22, 0)), (24, (0, 0, 0), "hit"), (29, (17, -4, 0), "out"), (33, (0, 0, 0), "hit"))
    f.move("dlon_p", (0, (0, 0, 0)), (15, (52, 0, 0)), (20, (60, 0, 0)), (24, (0, 0, 0), "hit"), (29, (16, 0, 0), "out"), (33, (0, 0, 0), "hit"))
    f.move("glowa", (0, (-12, 0, 0)), (16, (-4, 6, 0)), (24, (-16, 0, 0), "hit"), (34, (-14, 0, 0)), (44, (-8, -8, 0)))
    f.on(24, "kucie", (7.4, 14, -20.6)).on(33, "stuk", (7.4, 14, -20.6)).on(10, "dym", (6.4, 37, 9)).on(36, "dym", (-6.4, 33.5, 9))
    return f


# ---- the summoning circle: a druid with an owl and a spirit of the forest -----------------------------


def owl(at, k=1.):
    """An owl by itself: its body and its head."""
    b, h = Piece(), Piece()
    b.box("owl", (0, 3, 0), (4.6, 5.6, 4.2), (-6, 0, 0)).box("owl_l", (0, 2.8, -1.9), (3.2, 4.4, .8), (-6, 0, 0))
    for y in (1.4, 2.8, 4.2):
        for x in (-.9, .9):
            b.box("owl", (x + (.45 if y == 2.8 else 0), y, -2.4), (.7, .7, .4), (0, 0, 45))
    b.box("owl", (2.5, 3, .4), (1, 5, 3.6), (8, 0, 6), True).box("barky_d", (2.6, 1.2, 1), (.9, 2.6, 2.6), (14, 0, 6), True)
    b.box("barky_d", (0, .4, 2.6), (2.6, .8, 3), (24, 0, 0)).box("beak", (1, .2, -1.4), (1, .7, 1.6), pair=True)
    h.box("owl", (0, 8, -.2), (5.4, 4.6, 4.6)).box("owl_l", (1.3, 8, -2.6), (2.6, 3, .6), pair=True)
    h.round("eye", (1.3, 8.2, -2.9), 1.1, .5, (90, 0, 0), True).box("black", (1.2, 8.2, -3.2), (.9, .9, .3), pair=True)
    h.box("beak", (0, 7.2, -3.2), (.9, 1.6, 1), (16, 0, 0)).box("barky_d", (1.7, 10.2, -1.6), (3, .8, 1.4), (0, 0, 24), True)
    h.box("owl", (2.4, 10.9, -1), (1.1, 1.9, 1), (0, 0, -22), True)
    return [Piece().extend(x.moved(at)) for x in (b, h)]


def druid():
    f = Figure("legendy/druid", "Druid of the summoning circle", 120, 31)
    n = Piece()
    n.box("barky", (3.2, 1.2, -2.8), (4, 2.4, 6.4), (0, -10, 0), True).box("leafy_d", (3.2, 2.6, -3.6), (3, .8, 3), (0, -10, 0), True)
    # the robe: bark-brown under a green one that opens in front, roots and moss along its hem
    n.flare("sand", (0, 13.2, -.4), (8.4, 6.4), (12, 11), 11.6, .8, sides="n", folds=3)
    n.flare("mossy", (0, 13.4, .2), (11, 7.6), (18.4, 15.6), 12.2, .9, sides="ews", folds=4, hem=("mossy_d", 1.6), lining="mossy_d")
    n.flare("mossy_d", (4.6, 13.4, .1), (4, 7.4), (6.6, 14.6), 12, .9, sides="n", folds=2, hem=("goldy", .8), pair=True)
    n.tufts("moss", [(math.sin(a) * 9, 1.4, math.cos(a) * 7.8) for a in (0, .5, 1, 1.6, 2.2, -.5, -1, -1.6, -2.2)], (3, 1.8, 2.4), 3)
    for a, m in ((.8, "leafy"), (1.9, "autumn"), (-1.2, "leafy"), (-2.4, "autumn")):
        leaf(n, m, (math.sin(a) * 7.6, 6, math.cos(a) * 6.6), (math.sin(a) * .5, -1, math.cos(a) * .5), 3.4, 2, (math.sin(a), 0, math.cos(a)))
    f.part("nogi", n)

    t = Piece()
    trunk(t, "mossy", 12.6, 24.6, 11.4, 7, .6)
    t.box("sand", (0, 18.4, -4), (4.6, 12, 1.2)).box("mossy_d", (3, 18.6, -4.2), (1.6, 12.4, 1.4), (0, 0, 3), True).box("goldy", (2, 18.6, -4.6), (.6, 12.2, .9), (0, 0, 3), True)
    t.box("hide", (0, 13.2, -.2), (12.2, 2.2, 8.8)).box("barky", (0, 13.2, -4.8), (3.6, 3.4, 1)).box("foxfire", (0, 13.2, -5.3), (1.7, 1.7, .6), (0, 0, 45), whole=True)
    # what hangs from the belt: a pouch, acorns, a little lantern with a glow-worm
    t.box("hide_d", (5, 10.8, -4.4), (3.6, 4, 2.4), (0, 0, 4)).box("hide", (5, 12, -4.8), (3.9, 1.8, 2.3), (0, 0, 4)).box("goldy", (5, 11.2, -5.9), (.9, .9, .5))
    t.box("barky_d", (-5, 11.4, -4.8), (2.6, .8, 2.6)).box("foxfire", (-5, 9.6, -4.8), (1.6, 2.6, 1.6), whole=True).box("barky_d", (-5, 7.9, -4.8), (2.6, .8, 2.6))
    for x, z in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        t.box("barky_d", (-5 + x, 9.6, -4.8 + z), (.5, 3, .5))
    # a mantle of leaves over the shoulders, three rows
    t.box("mossy_d", (0, 24, .2), (15, 3.4, 9.4)).box("mossy_d", (0, 25.6, .2), (10.6, 2, 8))
    for row, (y, r, q, count, long) in enumerate(((21.4, 8.7, 5.4, 15, 5), (23.6, 7.6, 4.7, 13, 4.4), (25.6, 5.8, 3.9, 11, 3.6))):
        for i in range(count):
            a = 2 * math.pi * (i + .5 * (row % 2)) / count
            x, z = math.sin(a), math.cos(a)
            mat = ("leafy", "leafy_d", "mossy", "leafy", "autumn")[(i * 2 + row * 3) % 5]
            leaf(t, mat, (x * r, y + 1.2, z * q), (x * .55, -1, z * .5), long, 3.2, (x, .6, z))
    t.box("berry", (6.4, 26.4, -2.6), (1.4, 1.4, 1.4), (30, 20, 0)).box("berry", (7.6, 25.8, -3.2), (1.3, 1.3, 1.3), (10, 40, 0)).box("berry", (-3, 25.6, -4.7), (1.3, 1.3, 1.3), (30, 10, 0))
    f.part("tulow", t, (0, 13, 0))

    y, z = 26, -1.4
    h = head("tanned", "i_green", "h_white", nose=(2.6, 2.6, 2.6), smile=.5, eye=(2.15, 5.2), mouth=None)
    # the beard: long locks, moss and small flowers in it
    h.box("h_white", (0, .9, -4.2), (8.6, 3.8, 2.4)).box("h_white_d", (4.2, 2.6, -2), (1.6, 6, 5), pair=True)
    for x, long, m in ((0, 13.4, "h_white"), (1.9, 11.4, "h_white"), (3.6, 8.6, "h_white_d")):
        for s in (1, -1) if x else (1,):
            h.horn([m, m, "h_white_d"], ((x * s, .8, -5), (x * s * 1.05, -long * .5, -7.4), (x * s * .55, -long, -5.8)), 3, 1.1, 6, bulge=.5)
    h.horn(["h_white"], ((.6, 2.7, -5.6), (3.2, 2.6, -7.4), (5.4, -1, -6.8), (5.6, -3.6, -6)), 2, .9, 6, True)
    h.box("goldy", (0, -8.4, -6.7), (2.6, 1.2, 2.6)).box("foxfire", (0, -8.4, -8.1), (1, 1, .5), whole=True)
    h.box("pinky", (1.8, -3.6, -7.8), (1.5, 1.5, .5), (0, 0, 45)).box("goldy", (1.8, -3.6, -8.1), (.6, .6, .4)).box("pinky", (-2.2, -5.6, -7.6), (1.3, 1.3, .5), (0, 0, 20)).box("goldy", (-2.2, -5.6, -7.9), (.5, .5, .4))
    h.box("h_white", (2.4, 7.4, -4.9), (3.8, 1.4, 1.6), (0, 0, -10), True).box("h_white", (4.5, 6.6, -5), (1.6, 1.2, 1.2), (0, 0, -34), True)
    # the hood with antlers
    h.box("mossy", (0, 9.4, .6), (10.8, 3, 10.4)).box("mossy", (0, 11.2, 1.2), (8, 1.4, 8)).box("mossy", (5, 5, 1.4), (1.4, 8, 8), (0, 0, 2), True).box("mossy", (0, 5, 5.2), (10, 9, 1.6))
    h.box("mossy_d", (0, 9.2, -4.8), (11.2, 1.8, 1.4), (-8, 0, 0)).box("mossy_d", (5.5, 5, -3.2), (1.2, 8.4, 1.6), (0, 0, 2), True).box("goldy", (0, 8.4, -5.5), (9.4, .6, .5), (-8, 0, 0))
    h.box("mossy_d", (0, .6, 3.6), (11, 3, 5))
    h.box("foxfire", (0, 9.4, -5.9), (1.6, 1.6, .5), (0, 0, 45), whole=True)
    ant = ["barky", "barky", "bone"]
    h.horn(ant, ((3, 10.4, .4), (5.4, 14, 1.4), (10.4, 15.6, 1), (10.6, 21.4, -1.6)), 2, .8, 9, True)
    h.horn(ant, ((6.6, 14.2, 1.2), (7, 17, .4), (6, 19.6, -1.8)), 1.4, .6, 4, True)
    h.horn(ant, ((9.6, 15.8, .8), (12.4, 16.6, .8), (14, 19, 0)), 1.3, .6, 4, True)
    leaf(h, "leafy", (6, 14.6, 1), (.4, -1, -.6), 2.8, 1.7, (0, 0, -1), True)
    leaf(h, "autumn", (10.2, 16.4, .6), (.5, -1, -.5), 2.6, 1.6, (0, 0, -1), True)
    leaf(h, "leafy_d", (3.4, 10.9, -2.6), (1, .3, -.8), 3.4, 2, (0, 1, 0), True)
    f.part("glowa", h.moved((0, y, z)), (0, y, z), "tulow")

    hand, staff = (10.6, 17.4, -9), (10.6, 21, -9)
    r = arm((6.8, 23, 0), (11.4, 17, -.6), hand, "mossy", skin="tanned", grip=(0, 1, 0), wide=2.6, cuff="goldy", band="barky")
    f.part("reka_p", r, (6.8, 23, 0), "tulow")
    s = Piece()
    x, z = 10.6, -9
    spots = [(x, .4, z), (x + .7, 8, z + .4), (x - .5, 16, z), (x + .4, 24, z - .3), (x, 31, z)]
    for a, b in zip(spots, spots[1:]):
        rod(s, "barky", a, b, 1.9, more=.5)
    s.box("barky_d", (x + .9, 9.6, z), (1.6, 1.4, 1.6), (20, 30, 40)).box("barky_d", (x - .8, 20, z), (1.4, 1.4, 1.4), (20, 30, 40)).box("goldy", (x, .8, z), (2.4, 1.6, 2.4))
    s.box("hide", (x, 17.4, z), (2.3, 5, 2.3))
    for w in (1, -1):
        s.horn(["barky", "barky", "barky_d"], ((x, 30, z), (x + 5.6 * w, 32.4, z), (x + 5 * w, 38.6, z), (x + 1.4 * w, 42, z)), 2, .8, 7)
        s.horn(["barky", "barky_d"], ((x, 30, z), (x, 32, z + 4.4 * w), (x, 36.6, z + 4 * w), (x, 39.6, z + 1.6 * w)), 1.6, .7, 6)
    leaf(s, "leafy", (x + 3.4, 32, z - 1), (1, .3, -.6), 3.4, 2).box("berry", (x - 2, 30.8, z - 1.6), (1.4, 1.4, 1.4), (30, 20, 0))
    leaf(s, "leafy", (x - 3, 31.4, z - 1), (-1, -.4, -.5), 3, 1.9)
    f.part("kostur", s, staff, "tulow")
    c = Piece()
    c.shard("foxfire", (x, 36, z), (0, 1, 0), 4.6, 2.8).shard("foxfire", (x, 36, z), (0, -1, 0), 3.4, 2.8)
    f.part("krysztal", c, (x, 36, z), "kostur")
    lh = (-8.4, 19.4, -10.4)
    l = arm((-6.8, 23, 0), (-11, 17.4, -2.6), lh, "mossy", skin="tanned", flat=(.1, 1, -.1), wide=2.6, cuff="goldy", left=True)
    f.part("reka_l", l, (-6.8, 23, 0), "tulow")
    # a spirit of the forest over the open hand
    g, (gx, gy, gz) = Piece(), (-8.4, 25.4, -11)
    ball(g, "foxfire", (gx, gy, gz), 2.3)
    g.box("black", (gx + .8, gy + .2, gz - 2.2), (.6, 1.1, .4)).box("black", (gx - .8, gy + .2, gz - 2.2), (.6, 1.1, .4)).box("pinky", (gx + 1.6, gy - .6, gz - 2.05), (.7, .5, .4)).box("pinky", (gx - 1.6, gy - .6, gz - 2.05), (.7, .5, .4))
    leaf(g, "leafy", (gx + .4, gy + 1.8, gz), (1, 1, .1), 3.6, 2, (0, 0, -1))
    leaf(g, "leafy", (gx - .4, gy + 1.8, gz), (-1, 1, .1), 3.6, 2, (0, 0, -1))
    g.horn(["foxfire"], ((gx, gy - 1.6, gz + .4), (gx, gy - 3.6, gz + 1.4), (gx + 1, gy - 4.6, gz + 3)), 1.8, .5, 4)
    f.part("duszek", g, (gx, gy, gz))
    body, face = owl((-8.4, 27.2, 1.4))
    f.part("sowa", body, (-8.4, 27.2, 1.4), "tulow").part("sowa_glowa", face, (-8.4, 33.4, 1.2), "sowa")
    f.breathe("tulow", .3, .8, slow=2)
    f.move("glowa", (0, (-6, 6, 0)), (40, (-2, 14, 3)), (70, (-8, -12, 0)), (92, (-3, -8, -2)))
    f.move("kostur", (0, (0, 0, 0)), (50, (0, 0, 0)), (64, (3, 0, -4), (0, 4.6, 0)), (70, (0, 0, 0), "hit"))
    f.move("reka_p", (0, (0, 0, 0)), (50, (0, 0, 0)), (64, (24, 0, 4)), (70, (0, 0, 0), "hit"))
    f.move("krysztal", (0, (0, 0, 0)), (60, (0, 180, 0), (0, .8, 0), "lin"), (119, (0, 357, 0), "lin"), (120, (0, 360, 0), "lin"))
    f.move("reka_l", (0, (0, 0, 0)), (30, (5, 0, 0)), (60, (0, 0, 0)), (90, (5, 0, 0)))
    f.move("duszek", *[(i * 10, (0, 25 * math.sin(i * math.pi / 3), 14 * math.sin(i * math.pi / 3)),
                        (1.6 * math.sin(i * math.pi / 6), 1.5 * math.sin(i * math.pi / 3), 1.6 * math.cos(i * math.pi / 6))) for i in range(12)])
    f.move("sowa_glowa", (0, (0, 0, 0)), (24, (0, 0, 0)), (29, (0, 70, 0)), (52, (0, 70, 0)), (57, (0, 40, 18)), (76, (0, 40, 18)), (82, (0, -30, 0)), (108, (0, -30, 0)), (114, (0, 0, 0)))
    f.on(70, "magia", (10.6, 1, -9)).on(70, "tupniecie", (10.6, 0, -9)).on(20, "iskierki", (-8.4, 25, -11)).on(100, "iskierki", (10.6, 37, -9))
    return f


# ---- the armoury: a mistress of arms who whets a sword -------------------------------------------------


def sword(at, tip, side, long_grip=5.4, blade="ironly", edge="bright", guard="goldy", jewel="aqua", w=3.2, run=None):
    """A sword: at: where the guard is, tip: the end of the blade, side: where its flat side looks."""
    p, at, tip = Piece(), v(*at), v(*tip)
    way = unit(tip - at)
    m = along(way, side)
    rod(p, blade, at, tip - way * w * .7, w, .9, side=side)
    rod(p, "ironly_d", at + way * 1.4, tip - way * w * 1.6, w * .34, 1.15, side=side)
    p.box(blade, tip - way * w * .72, (w * .7071, w * .7071, .88), m @ turned(0, 0, 45))
    if run:
        for k in (.18, .34, .5, .66):
            p.box(run, at + (tip - at) * k, (.9, .9, 1.4), m @ turned(0, 0, 45), whole=True)
    p.box(guard, at, (w * 2.6, 1.3, 1.7), m).box(guard, at + m @ v(w * 1.3, .5, 0), (1.2, 2.2, 1.9), m @ turned(0, 0, -16)).box(guard, at + m @ v(-w * 1.3, .5, 0), (1.2, 2.2, 1.9), m @ turned(0, 0, 16))
    p.box(jewel, at, (1.5, 1.5, 2.1), m @ turned(0, 0, 45), whole=True)
    rod(p, "hide_d", at, at - way * long_grip, 1.3)
    return p.box(guard, at - way * (long_grip + .5), (1.9, 1.7, 1.9), m).box(jewel, at - way * (long_grip + .5), (1, 1, 2.2), m, whole=True)


def bronie():
    f = Figure("legendy/bronie", "Mistress of arms in the armoury", 96, 29)
    n = Piece()
    boot(n, 3, mat="hide_k", sole="black", high=7, cuff="hide", buckle="goldy", cap="ironly")
    legs(n, 2.9, 12, "dark", knee="ironly", foot=7.4)
    for x, z in ((4.6, 0), (3.2, -3.4), (3.4, 3.4)):
        n.box("red_d", (x, 9, z), (2.6 if z else 1, 6, 1 if z else 6), (0, 0, 8 if not z else 0), True).box("goldy", (x + (.35 if not z else 0), 6.2, z * 1.02), (2.8 if z else 1.1, .7, 1.2 if z else 6.2), (0, 0, 8 if not z else 0), True)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "red", 11.6, 22.4, 9.8, 6, 0, 1.4)
    t.box("hide_k", (0, 14.6, -.2), (10.2, 5.4, 6.8)).box("hide", (0, 14.6, -3.7), (3.4, 5.2, .7))
    for y in (12.8, 14.6, 16.4):
        t.box("goldy", (1.5, y, -4), (1.3, .5, .5), (0, 0, 24)).box("goldy", (-1.5, y, -4), (1.3, .5, .5), (0, 0, -24))
    t.box("hide", (0, 11.8, 0), (10.8, 1.9, 7.6)).box("goldy", (0, 11.8, -4), (2.8, 2.5, .8)).box("ruby", (0, 11.8, -4.4), (1.2, 1.2, .5), (0, 0, 45), whole=True)
    rod(t, "hide", (5, 22.6, -3.4), (-5, 13, -4), 1.7, .8).box("ironly", (.8, 18.4, -4.2), (1.9, 1.9, .7), (0, 0, 45))
    t.box("red_d", (0, 22.6, .3), (8, 2, 6.4)).box("goldy", (0, 23.4, .3), (6.8, .7, 5.8))
    # two swords crossed on her back
    for s in (1, -1):
        rod(t, "hide_d", (6.6 * s, 6.6, 5), (-5 * s, 24, 4.6 + .5 * s), 3, 1.3, side=(0, 0, 1))
        rod(t, "goldy", (-4.8 * s, 23.6, 4.6 + .5 * s), (-5.6 * s, 24.8, 4.6 + .5 * s), 6, 1.8)
        rod(t, "hide_k", (-5.6 * s, 24.8, 4.6 + .5 * s), (-8 * s, 28.4, 4.6 + .5 * s), 1.4)
        t.box("goldy", (-8.3 * s, 28.9, 4.6 + .5 * s), (2, 2, 2), (0, 0, 45)).box("aqua" if s > 0 else "ruby", (-8.3 * s, 28.9, 4.6 + .5 * s), (1.1, 1.1, 2.3), (0, 0, 45), whole=True)
    f.part("tulow", t, (0, 11.6, 0))
    y = 23.4
    h = head("tanned", "i_teal", "h_black", lashes="h_black", smile=.9, angry=12, eye=(2.15, 4.9), size=(8.2, 8, 8), nose=(1.4, 1.6, 1.3))
    h.box("tanned_d", (2.4, 6.6, -4.35), (.5, 3.4, .3), (0, 0, 14))        # a scar
    h.box("h_black", (0, 8.6, .4), (9.2, 1.8, 9.2)).box("h_black", (0, 5, 4.2), (9, 7.4, 1.8)).box("h_black", (4.3, 5.6, 1.4), (1.2, 6.4, 6), (0, 0, 2), True)
    h.horn(["h_black"], ((-1, 8.6, -4), (3, 9.8, -5.6), (4.8, 6, -5), (4.6, 2.6, -4)), 2.2, .9, 6).horn(["h_black"], ((-1, 8.8, -4), (-3.4, 9, -5.4), (-4.8, 6.6, -4.6)), 2, .8, 4)
    h.box("red", (0, 7.6, -.1), (9.4, 1.3, 9.3)).box("goldy", (0, 7.7, -4.8), (1.8, 1.8, .6), (0, 0, 45)).box("red", (4.9, 6.4, 2.6), (.6, 3.4, 1.2), (30, 0, 0))
    h.box("goldy", (0, 10, 3.6), (3, 2, 3), (-40, 0, 0))
    h.horn(["h_black", "h_black", "h_black"], ((0, 10, 3.4), (0, 15.6, 8), (1, 8.6, 12.4), (0, 1.2, 9.6), (1.6, -5.4, 10.4)), 3.8, 1.2, 10, bulge=.8)
    h.box("goldy", (4.6, 2.6, .4), (.7, 1.9, .7), pair=True)
    f.part("glowa", h.moved((0, y, -.2)), (0, y, -.2), "tulow")
    # her left hand holds the sword by its grip, the right one runs the stone along the edge
    at, tip = (-6.8, 17.4, -9.6), (12.6, 27.4, -10.6)
    l = arm((-6, 21, 0), (-9.4, 15, -2), (-9.6, 16, -9.4), "white", "tanned", "tanned", grip=unit(v(*tip) - v(*at)), left=True, rolled=True, band="hide")
    l.box("ironly", (-6.6, 22.2, 0), (6, 2.4, 7), (0, 0, 20)).box("ironly_d", (-7.6, 20.4, 0), (5.4, 2.2, 6.6), (0, 0, 26)).box("goldy", (-7.1, 21.3, 0), (5.9, .7, 7.2), (0, 0, 22))
    f.part("reka_l", l.extend(sword(at, tip, (0, .3, -1), run="aqua", w=3.4)), (-6, 21, 0), "tulow")
    r = arm((6, 21, 0), (9.8, 16.6, -4.6), (5.2, 21.2, -10.2), "white", "tanned", "tanned", grip=(-.9, -.4, 0), rolled=True, band="hide")
    r.box("stone", (4.4, 21.4, -11.4), (6.4, 2, 2.4), (0, 0, 27)).box("stone_d", (4.4, 21.4, -11.4), (6.6, .7, 2.6), (0, 0, 27))
    f.part("reka_p", r, (6, 21, 0), "tulow")
    way = unit(v(*tip) - v(*at))
    keys = []
    for i in range(3):
        keys += [(i * 20, (0, 0, 0), tuple(-way * 3)), (i * 20 + 12, (0, 0, 0), tuple(way * 5.6))]
        f.on(i * 20 + 6, "ostrzenie", (4, 23.4, -11.4))
    f.move("reka_p", *keys, (60, (0, 0, 0), tuple(-way * 3)), (68, (-22, -16, 6), (0, 0, 0)), (88, (-22, -16, 6), (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (60, (0, 0, 0)), (72, (16, 8, -14)), (84, (18, 4, -14)), (95, (0, 0, 0)))
    f.breathe("tulow", .2, .6, slow=2)
    f.move("glowa", (0, (-14, -4, 6)), (58, (-12, -4, 6)), (70, (4, -14, 0)), (86, (4, -14, 0)))
    f.on(76, "blysk", (12, 31, -12))
    return f


# ---- the companions' house: a girl with an egg and a little dragon -------------------------------------


def opiekunka():
    f = Figure("legendy/opiekunka", "Keeper of eggs in the companions' house", 100, 27)
    n = Piece()
    boot(n, 3, mat="hide", high=6, cuff="wool", buckle="goldy")
    legs(n, 2.8, 11, "teal_d", knee="sand", foot=6.4)
    n.flare("teal", (0, 11.6, 0), (9.4, 6.6), (14.4, 11.6), 5, .8, folds=3, hem=("ochre", .8))
    f.part("nogi", n)
    t = Piece()
    trunk(t, "white", 10.8, 21.4, 9.2, 5.8, 0, 1.2)
    t.box("teal", (0, 13.4, -.1), (9.8, 5.4, 6.8)).box("teal", (0, 17.4, -3.5), (5.6, 4, 1.2)).box("ochre", (0, 19.4, -3.7), (5.8, .7, 1.2))
    t.box("ochre", (0, 16.4, -4.2), (2.9, 2.4, .5)).box("foxfire", (0, 16.4, -4.5), (1.1, 1.5, .4), whole=True)
    t.box("teal", (3, 20, -.3), (1.7, 5.4, 7.2), pair=True).box("goldy", (2.8, 19.4, -4.1), (1.2, 1.2, .6), pair=True)
    t.box("hide", (0, 10.9, 0), (10.2, 1.7, 7.4)).box("hide_d", (5, 9.4, -2.6), (2.6, 3.4, 3), (0, 0, 6), True).box("goldy", (5.2, 9.6, -4.2), (.8, .8, .4), pair=True)
    t.box("ochre", (0, 21.6, .2), (8, 2.2, 6.6)).box("ochre", (0, 20.6, -3.4), (3.6, 2, 1.4), (0, 0, 45)).box("ochre_d", (.6, 18.6, -4), (1.6, 4, .8), (0, 0, 10))
    f.part("tulow", t, (0, 10.8, 0))
    y = 22
    h = head("peach", "i_green", "h_red", lashes="h_red_d", smile=1, eye=(2.2, 4.7), big=1.12, size=(8.6, 8.2, 8.2), nose=(1.3, 1.3, 1.1))
    for x, yy in ((1.4, 3.2), (3, 3.4), (2.2, 2.6)):
        h.box("peach_d", (x, yy, -4.2), (.5, .5, .3), pair=True)
    h.box("h_red", (0, 8.8, .3), (9.6, 1.8, 9.4)).box("h_red", (0, 5, 4.1), (9.4, 8, 2)).box("h_red", (4.5, 5.4, .8), (1.2, 7, 7), (0, 0, 2), True)
    h.horn(["h_red"], ((.4, 9, -4.2), (3.2, 8.6, -5.6), (4.9, 5.6, -4.8)), 2.6, 1.1, 5).horn(["h_red"], ((.8, 9, -4.2), (-2.6, 8.8, -5.6), (-4.9, 6, -4.8)), 2.6, 1.1, 5)
    for s in (1, -1):       # two thick plaits that stand off
        ball(h, "h_red", (5.6 * s, 7.4, 1.6), 2.3)
        braid(h, "h_red", ((6 * s, 6, 1.6), (9.4 * s, 2, .6), (8.4 * s, -4.6, -1.6)), 2.9, 1.7, 5, tie="teal")
    h.box("h_red", (0, 10, .4), (7.4, 1.2, 7.4)).box("hide", (0, 8.6, .3), (9.9, 1.2, 9.8)).box("goldy", (0, 9.9, -5.4), (1, .9, .8))
    for s in (1, -1):
        h.round("goldy", (2.4 * s, 9.9, -5.6), 1.9, 1.2, (80, 0, 0)).round("glow_i", (2.4 * s, 10, -6.2), 1.4, .5, (80, 0, 0))
    f.part("glowa", h.moved((0, y, -.2)), (0, y, -.2), "tulow")
    hands = Piece()
    hands.extend(arm((5.6, 19.8, 0), (8.6, 14.6, -3.4), (4.4, 13.8, -10.4), "white", "peach", "peach", w=4, rolled=True, hand="hide", flat=(-.7, .75, 0)))
    hands.extend(arm((-5.6, 19.8, 0), (-8.6, 14.6, -3.4), (-4.4, 13.8, -10.4), "white", "peach", "peach", w=4, rolled=True, hand="hide", flat=(.7, .75, 0), left=True))
    # a nest of straw and a blanket between her hands
    hands.round("strawy_d", (0, 13.6, -10.6), 5, 1.6).round("strawy", (0, 14.8, -10.6), 5.6, 1.4)
    for i in range(11):
        a = 2 * math.pi * i / 11
        hands.box("strawy" if i % 2 else "strawy_d", (math.sin(a) * 5.2, 15.4, -10.6 + math.cos(a) * 5.2), (3.6, .8, .8), (12 * (i % 3 - 1), math.degrees(a) + 20, 14))
    f.part("rece", hands, (0, 19.8, 0), "tulow")
    e = Piece()
    for yy, r, k in ((15.6, 3, 1.6), (17, 3.8, 1.8), (18.8, 4, 2), (20.7, 3.5, 1.9), (22.3, 2.6, 1.5), (23.4, 1.5, .9)):
        e.round("cream", (0, yy, -10.6), r, k)
    for a, yy, r in ((0, 18.6, 4), (.8, 20.8, 3.5), (-.9, 20.4, 3.6), (2, 18.8, 4), (-2.2, 19.4, 3.9), (.7, 16.8, 3.8), (-.6, 17, 3.8), (3.1, 21, 3.4)):
        e.box("teal", (math.sin(a) * r * .95, yy, -10.6 - math.cos(a) * r * .95), (1.7, 1.7, .5), turned(0, -math.degrees(a), 0) @ turned(0, 0, 45))
    e.box("foxfire", (0, 18.6, -14.7), (.9, .9, .4), (0, 0, 45), whole=True)
    f.part("jajko", e, (0, 15.4, -10.6), "rece")
    # a dragon no bigger than a cat on her shoulder
    d, x, yy, z = Piece(), -7.2, 22.4, 1
    ball(d, "reef", (x, yy + 2.6, z + .6), 2.5)
    d.box("cream", (x, yy + 2.4, z - 1.7), (2.8, 3.4, .8), (-8, 0, 0)).box("reef", (x + 1.5, yy + .6, z - 1), (1.6, 1.6, 2.8)).box("reef", (x - 1.5, yy + .6, z - 1), (1.6, 1.6, 2.8))
    d.horn(["reef", "reef", "reef_d"], ((x, yy + 2, z + 2), (x - 3, yy - 2, z + 5), (x - 1, yy - 7, z + 4), (x + 2.6, yy - 8, z + 1.6)), 2.4, .8, 7)
    d.box("goldy", (x + 2.8, yy - 8.4, z + 1.2), (2, 2, .6), (0, 0, 45))
    for i in range(3):
        d.box("goldy", (x, yy + 4.6 - i * 1.4, z + 2.6 + i * .5), (.7, 1.4, 1.2), (40 + 14 * i, 0, 0))
    f.part("smok", d, (x, yy, z), "tulow")
    g, gy = Piece(), yy + 4.6
    g.box("reef", (x, gy + 2, z - 1), (4.4, 3.8, 4.2)).box("reef", (x, gy + 1.2, z - 3.8), (3.2, 2, 2.4)).box("cream", (x, gy + .2, z - 3.2), (3, .8, 3))
    for s in (1, -1):
        g.box("eye", (x + 1.7 * s, gy + 2.5, z - 3), (1.2, 1.5, .5)).box("black", (x + 1.6 * s, gy + 2.5, z - 3.25), (.5, 1.3, .3)).box("black", (x + .8 * s, gy + 1.7, z - 5.05), (.5, .5, .3))
        g.horn(["goldy"], ((x + 1.4 * s, gy + 3.6, z), (x + 2 * s, gy + 5.4, z + 1), (x + 1.8 * s, gy + 6.4, z + 2.8)), 1.1, .5, 3)
        g.box("reef_d", (x + 2.6 * s, gy + 2, z + .4), (1.8, 1.4, .5), (0, 30 * s, 24 * s))
    f.part("smok_glowa", g, (x, gy, z), "smok")
    for s, name in ((1, "skrzydlo_p"), (-1, "skrzydlo_l")):
        w, wx, wy, wz = Piece(), x + 1.4 * s, yy + 4, z + 1.8
        rod(w, "reef", (wx, wy, wz), (wx + 4 * s, wy + 4.6, wz + 1.6), 1).box("goldy", (wx + 4 * s, wy + 5, wz + 1.6), (.9, 1.6, .9))
        for ax, ay in ((7.4, 2.4), (6, -.4), (3.4, -1.6)):
            rod(w, "reef_d", (wx + 4 * s, wy + 4.6, wz + 1.6), (wx + ax * s, wy + ay, wz + 3), .7)
        w.box("fin", (wx + 4.4 * s, wy + 1.9, wz + 2), (4.6, 5, .4), (8, -10 * s, -8 * s)).box("fin", (wx + 2.2 * s, wy + 1, wz + 1.6), (2.8, 3.8, .4), (8, -10 * s, 8 * s))
        f.part(name, w, (wx, wy, wz), "smok")
        f.move(name, (0, (0, 0, 0)), (30, (0, 0, 0)), (34, (0, 34 * s, 16 * s)), (38, (0, -14 * s, -20 * s), "out"), (42, (0, 34 * s, 16 * s)), (46, (0, -14 * s, -20 * s), "out"), (54, (0, 0, 0)), (78, (0, 10 * s, 0)))
    f.breathe("tulow", .3, .8, slow=2)
    f.move("glowa", (0, (-18, 0, 5)), (34, (-16, 4, 5)), (48, (0, 24, 0)), (74, (0, 24, -4)), (88, (-18, 0, 5)))
    f.move("rece", (0, (0, 0, 0)), (25, (4, 5, 0)), (50, (0, 0, 0)), (75, (4, -5, 0)))
    f.move("jajko", (0, (0, 0, 0)), (12, (0, 0, 0)), (15, (0, 6, 11)), (18, (0, -6, -11)), (21, (0, 4, 8)), (24, (0, 0, -5)), (27, (0, 0, 0)), (60, (0, 0, 0)), (63, (6, 6, 9)), (66, (-4, -6, -9)), (70, (0, 0, 0)))
    f.move("smok", (0, (0, 0, 0)), (30, (0, 0, 0)), (38, (-4, 0, 0), (0, 1.4, 0)), (46, (-4, 0, 0), (0, 1.4, 0)), (54, (0, 0, 0)))
    f.move("smok_glowa", (0, (-10, -40, 0)), (26, (-14, -40, 0)), (34, (6, 10, 0)), (52, (0, 20, 14)), (74, (0, 20, 14)), (84, (-12, -40, 0)))
    f.on(18, "serduszko", (0, 26, -11)).on(66, "serduszko", (0, 26, -11))
    return f


# ---- the bestiary: a fox who writes it -----------------------------------------------------------------


def kronikarz():
    f = Figure("legendy/kronikarz", "Fox who writes the bestiary", 110, 26)
    n = Piece()
    boot(n, 2.7, mat="hide_k", high=3.6, w=4.2, cuff="wool")
    legs(n, 2.6, 10.6, "dark", w=4, d=4.4, foot=4)
    n.flare("green_d", (0, 11.4, 0), (9, 6.4), (12.4, 10), 6, .8, sides="ews", folds=3, hem=("goldy", .7))
    f.part("nogi", n)
    t = Piece()
    trunk(t, "wool", 10.4, 20.6, 8.6, 5.6, .6)
    t.box("green", (2.9, 15.4, -3.2), (3.2, 9.6, 1.4), (0, 6, 0), True).box("green", (0, 15.4, .5), (9.4, 10, 5.6)).box("goldy", (1.4, 15.4, -4), (.5, 9.4, .5), pair=True)
    buttons(t, "goldy", 2.2, (12.4, 14.8, 17.2), -4.1).box("goldy", (-2.6, 14, -4.2), (2.4, 1.6, .5))
    rod(t, "goldy", (-2.6, 14.4, -4.4), (2.2, 14.9, -4.4), .4)
    t.box("hide", (0, 10.8, 0), (9.6, 1.6, 7)).box("goldy", (0, 10.8, -3.7), (2, 2, .6))
    # a scarf with one end that hangs, scrolls on the back
    t.box("red", (0, 21, 0), (8.8, 2.8, 7.4)).box("red", (2.8, 20.2, -3.9), (3, 3, 1.2), (0, 0, 20)).box("red", (3.6, 16.6, -4.6), (2.6, 6, .8), (4, 0, 5)).box("goldy", (3.9, 13.4, -4.8), (2.7, .8, .9), (4, 0, 5))
    t.box("hide", (0, 15.6, 5.2), (7, 8, 3.4)).box("hide_d", (0, 18.4, 5.4), (7.4, 2.6, 3.6)).box("goldy", (0, 16.6, 7.2), (1.4, 1.8, .5))
    for x, high, lean in ((-2.4, 25, 8), (0, 26.4, -4), (2.4, 24.4, -14)):
        tube(t, "paper", (x, 18, 5.2), (x + lean * .1, high, 5.2 + abs(lean) * .05), 1.2)
        t.round("red_d", (x + lean * .06, (18 + high) / 2 + 2, 5.2), 1.35, .8)
    f.part("tulow", t, (0, 10.4, 0))
    y = 21.4
    h = Piece()
    fur, pale, dark = "h_red", "wool", "hide_k"
    h.box(fur, (0, 4.6, 0), (9.2, 7.6, 7.8)).box(fur, (0, 2.6, -3.6), (6, 4, 2.4)).box(fur, (0, 2.8, -5.8), (3.8, 3, 3.4)).box(fur, (0, 3.6, -7.6), (2.8, 1.8, 2.6))
    h.box(pale, (0, 1.4, -5.8), (3.6, 1.4, 4.4)).box(pale, (0, 1.8, -8), (2.6, 1.4, 1.6)).box("black", (0, 4, -9.2), (1.7, 1.3, 1)).box(pale, (4, 2.4, -2.8), (2.6, 4, 3.4), (0, 0, 16), True)
    h.box(pale, (5.4, 1.6, -1.6), (1.6, 3, 2.6), (0, 0, 30), True).box("black", (0, 1.1, -8.3), (1.8, .4, .6))
    h.box("bright", (2.5, 5, -4), (2.1, 2, .4), whole=True, pair=True).box("i_gold", (2.3, 4.9, -4.2), (1.3, 1.7, .3), pair=True).box("black", (2.25, 4.9, -4.3), (.7, 1.2, .3), pair=True).box("bright", (2.65, 5.4, -4.4), (.5, .5, .2), whole=True, pair=True)
    h.box("h_red_d", (2.7, 6.9, -4.1), (2.9, .9, .9), (0, 0, -12), True)
    h.box(pale, (0, 8, -2.4), (2, 1.2, 3.4))
    for s in (1, -1):       # tall ears
        h.box(fur, (3.4 * s, 10, .6), (3.6, 4.4, 1.6), (0, 0, -12 * s)).box(fur, (4 * s, 12.8, .8), (2.4, 2.4, 1.4), (0, 0, 33 * s)).box(pale, (3.4 * s, 9.8, -.3), (2, 3.4, .5), (0, 0, -12 * s)).box(dark, (4.2 * s, 13.8, .8), (1.6, 1.6, 1.5), (0, 0, 33 * s))
    spectacles(h, "goldy", "glass_c", at=(2.5, 4.9, -4.9), r=1.6)
    feather(h, ["blue", "blue", "aqua"], ((-5, 6, 1), (-6.6, 9, 2), (-6.4, 13, 3.6)), 1.8, 4)       # a spare quill behind the ear
    f.part("glowa", h.moved((0, y, 0)), (0, y, 0), "tulow")
    # the open book on his left arm
    l = arm((-5.2, 19.2, 0), (-8, 14, -2.4), (-3.8, 14.2, -8.6), "wool", skin="h_red_d", w=3.8, cuff="goldy", flat=(0, 1, -.2), left=True)
    tilt = turned(-28, 0, 0)
    b, c = Piece(), v(-2.4, 16.6, -10)
    b.box("violet_d", (0, 0, 0), (15.4, .8, 10.4)).box("goldy", (0, -.1, 0), (1.6, 1, 10.6))
    for s in (1, -1):
        b.box("page", (3.8 * s, .9, 0), (7, 1, 9.4), (0, 0, 4 * s)).box("page", (3.6 * s, 1.5, 0), (6.6, .5, 9.2), (0, 0, 7 * s)).box("goldy", (7.4 * s, .05, 4.8), (1.4, 1, 1.4)).box("goldy", (7.4 * s, .05, -4.8), (1.4, 1, 1.4))
    b.box("red", (.4, 1.4, -5.6), (1, .4, 3))
    f.part("reka_l", l.extend(b.moved(c, tilt)), (-5.2, 19.2, 0), "tulow")
    r = arm((5.2, 19.2, 0), (9, 15.4, -4), (4.4, 19, -9.4), "wool", skin="h_red_d", w=3.8, cuff="goldy", grip=(-.55, -1, -.2), k=.9)
    feather(r, ["blue_d", "blue", "blue", "aqua"], ((3.5, 17.4, -9.8), (5.2, 20.6, -9.2), (7, 24, -8), (10.6, 27.4, -5)), 2.4, 6, side=(0, 0, 1))
    r.box("goldy", (3.2, 16.8, -9.9), (.6, 1.6, .6), (0, 0, -24))
    f.part("reka_p", r, (5.2, 19.2, 0), "tulow")
    o = Piece()
    o.horn([fur, fur, fur, pale], ((0, 9.6, 3.4), (1, 5, 11), (8, 8, 15), (11, 17, 11), (7, 23, 9)), 3, 2, 10, bulge=3.4, ribs=True)
    f.part("ogon", o, (0, 9.6, 3.4))
    f.breathe("tulow", .25, .8, slow=2)
    keys = [(0, (0, 0, 0))]
    for i in range(5):
        keys += [(5 + i * 10, (-1, 2, 0), (-1.4 * i + 1, -.3, 0)), (10 + i * 10, (2, -2, 0), (-1.4 * i, .5, .6))]
    f.move("reka_p", *keys, (62, (8, -20, 8), (2, 2, 0)), (74, (34, -14, 6), (0, 1, 0)), (92, (34, -14, 6), (0, 1, 0)), (108, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (60, (0, 0, 0)), (74, (5, -4, 0)), (92, (5, -4, 0)))
    f.move("glowa", (0, (-20, 6, 0)), (50, (-20, -2, 0)), (62, (0, -16, 8)), (90, (2, -16, -6)), (106, (-20, 6, 0)))
    f.move("ogon", (0, (0, -14, 0)), (22, (4, 16, 0)), (44, (0, -14, 0)), (66, (6, 18, 0)), (88, (0, -10, 0)))
    f.on(25, "pisanie", (0, 18, -11)).on(76, "pomysl", (6, 32, -6))
    return f


# ---- the duet's market: a goblin with half a shop on his back --------------------------------------------


def kupiec():
    f = Figure("legendy/kupiec", "Goblin trader of the duet's market", 100, 25.5)
    n = Piece()
    # he stands on a crate to be seen
    n.box("plank_d", (0, 3.2, 0), (15.4, 6, 12.6)).box("plank", (0, 6.4, 0), (16.2, 1, 13.4)).box("plank", (0, .7, 0), (16.2, 1.4, 13.4))
    for x in (-7.4, 7.4):
        for z in (-6, 6):
            n.box("plank", (x, 3.6, z), (1.8, 5.6, 1.8))
    n.box("ruby", (0, 3.6, -6.5), (3, 3, .5), (0, 0, 45)).box("goldy", (0, 3.6, -6.4), (4.2, 4.2, .4), (0, 0, 45))
    b = Piece()
    boot(b, 3, mat="hide", high=3.4, w=4, toe=-16, cuff="ochre", buckle="goldy")
    b.horn(["hide"], ((3.4, 1.8, -5), (4, 1.6, -8), (4.2, 4, -8.8)), 2, .9, 4, True)
    legs(b, 2.6, 7.4, "violet_d", foot=3, w=4, d=4.4)
    n.extend(b.moved((0, 6.9, 0)))
    f.part("nogi", n)
    t = Piece()
    trunk(t, "violet", 13.6, 22, 9.4, 6.4, 2)
    t.box("ochre", (3, 17.6, -4), (3.4, 8, 1.4), (4, 8, 0), True).box("ochre", (0, 17.6, .4), (10.4, 8.4, 6.6)).box("goldy", (1.4, 17.4, -5), (.5, 7.8, .5), (4, 0, 0), True)
    buttons(t, "ruby", 2.4, (15.4, 17.6, 19.8), -5.2, 1)
    t.box("red", (0, 14, 0), (10.6, 2.2, 8.4)).box("goldy", (0, 14, -4.6), (2.6, 2.6, .7)).box("hide_d", (4.6, 12.6, -3.6), (3, 3.2, 2.4)).box("goldy", (4.6, 13, -4.9), (.8, .8, .4))
    # the pack: a tower of goods
    t.box("hide", (0, 21, 8), (15, 13, 7.4)).box("hide_d", (0, 26.4, 8.2), (15.8, 3, 8.2)).box("hide", (0, 27.8, 8.4), (13, 1.8, 7))
    t.box("hide_d", (3.6, 20.4, 12.1), (5.4, 6, 1.8)).box("hide_d", (-3.6, 20.4, 12.1), (5.4, 6, 1.8)).box("goldy", (3.6, 21.6, 13.2), (1.2, 1.4, .5)).box("goldy", (-3.6, 21.6, 13.2), (1.2, 1.4, .5))
    tube(t, "red", (-9.4, 30.6, 8.4), (9.4, 30.6, 8.4), 2.7)
    for x in (-8.6, 8.6):
        t.round("sand", (x, 30.6, 8.4), 2.2, 2.1, (0, 0, 90)).round("red_d", (x * 1.09, 30.6, 8.4), 1.2, .5, (0, 0, 90))
    for x in (-5, 5):
        t.box("hide_k", (x, 30.6, 8.4), (1.2, 6, 6)).box("hide_d", (x * .8, 21, 3.9), (1.8, 13, 1.2))
    t.extend(sword((-7.4, 34, 9.6), (-5, 22, 9.6), (0, 0, 1), 4, w=2.4))
    tube(t, "paper", (3, 30, 11), (5.4, 38.4, 11.4), 1.4).round("red_d", (4.3, 34.6, 11.2), 1.6, .9, (0, 0, -16))
    rod(t, "wood", (8.6, 25, 9), (11.6, 32, 5.6), 1.2)
    t.box("ironly", (-8.8, 20.6, 7.6), (2.4, 5.4, 5.4)).box("ironly_d", (-10.2, 20.6, 7.6), (.8, 4, 4)).box("coppery", (-8.8, 25, 9.8), (3, 1.2, 1.2))     # a pan
    t.round("green", (9, 21, 7), 2.2, 4).round("glass_c", (9, 23.8, 7), 1.2, 1.8).round("ochre_d", (9, 25, 7), .8, 1)
    f.part("tulow", t, (0, 13.6, 0))
    o = Piece()         # a lantern that dangles from the pole on the pack
    o.box("goldy", (11.6, 30.8, 5), (.6, 2.4, .6)).box("goldy", (11.6, 29.2, 5), (3.2, .8, 3.2)).box("amber", (11.6, 27.2, 5), (2.2, 3.2, 2.2)).box("fire", (11.6, 27, 5), (2.4, 1.8, 2.4), whole=True).box("goldy", (11.6, 25.2, 5), (3.2, .8, 3.2))
    for x, z in ((1.3, 1.3), (1.3, -1.3), (-1.3, 1.3), (-1.3, -1.3)):
        o.box("goldy", (11.6 + x, 27.2, 5 + z), (.5, 3.4, .5))
    f.part("latarnia", o, (11.6, 32, 5), "tulow")
    y = 22.2
    h = head("gobl", "i_gold", "hide_d", eye=(2.3, 4.7), big=1.15, smile=1.4, nose=None, ears=False, size=(9.2, 7.6, 8), blush=False, angry=-8, mouth=None)
    h.horn(["gobl", "gobl", "gobl_d"], ((0, 4.6, -4), (0, 4.4, -8), (0, 2.2, -10)), 2.4, 1.6, 5, bulge=.4)
    for s in (1, -1):
        h.horn(["gobl"], ((4.2 * s, 4.6, .4), (8.6 * s, 6.4, .8), (13.6 * s, 6.8, 2.6)), 3.8, .8, 6, flat=.5, side=(0, 0, 1))
        h.box("pinky", (7.4 * s, 5.6, -.4), (4, 1.2, .4), (0, -8 * s, 14 * s))
    h.round("goldy", (-11, 4.8, 1.8), 1.2, .5, (90, 0, 0))
    h.box("black", (0, 1.3, -4.15), (5, 1.1, .4)).box("tooth", (1.1, 1.6, -4.4), (1, .8, .4)).box("goldy", (-1.2, 1.6, -4.4), (1, .9, .4)).box("tooth", (-.1, 1.6, -4.4), (1, .7, .4))
    h.round("goldy", (2.35, 4.8, -4.8), 2, .6, (88, 0, 0)).round("glass_c", (2.35, 4.8, -5), 1.55, .5, (88, 0, 0))
    rod(h, "goldy", (4.2, 4.4, -4.8), (5, -.6, -3.6), .4)
    # a turban with a jewel and a feather
    for i, (yy, r, k, m) in enumerate(((8, 6.2, 2.2, "ruby_c"), (9.8, 6.6, 2.4, "ochre"), (11.6, 5.8, 2.2, "ruby_c"), (13.2, 4.2, 1.8, "ochre"))):
        h.round(m, (0, yy, .4), r, k, (4 - i * 2, i * 20, 5 - 3 * i))
    h.box("goldy", (0, 9.8, -6.4), (3.4, 3.4, 1), (0, 0, 45)).box("aqua", (0, 9.8, -6.9), (2, 2, .7), (0, 0, 45), whole=True)
    feather(h, ["teal", "teal", "aqua"], ((0, 11.6, -5.6), (1, 16, -6), (3, 20, -2)), 2.6, 5)
    f.part("glowa", h.moved((0, y, -.6)), (0, y, -.6), "tulow")
    lh = (-9.4, 21.6, -8)
    l = arm((-5.6, 20.4, 0), (-9.6, 16.6, -2), lh, "violet", skin="gobl", grip=(0, 1, 0), w=3.8, cuff="goldy", left=True, k=.9)
    rod(l, "goldy", (-9.4, 19, -8), (-9.4, 27.4, -8), 1).box("goldy", (-9.4, 27.8, -8), (1.8, 1.8, 1.8), (0, 0, 45))
    f.part("reka_l", l, (-5.6, 20.4, 0), "tulow")
    w = Piece()         # the beam of the scales with both pans
    rod(w, "goldy", (-15.4, 27, -8.8), (-3.4, 27, -8.8), .9).box("goldy", (-9.4, 27, -8.8), (2.2, 2.2, 1.2), (0, 0, 45)).box("ruby", (-9.4, 27, -9.5), (1, 1, .4), (0, 0, 45), whole=True)
    f.part("waga", w, (-9.4, 27, -8.8), "reka_l")
    for name, x, load in (("szalka_p", -3.4, "aqua"), ("szalka_l", -15.4, "goldy")):
        c = Piece()
        for dx, dz in ((1.7, 0), (-1.7, 0), (0, 1.7), (0, -1.7)):
            rod(c, "goldy_d", (x, 27, -8.8), (x + dx, 21.8, -8.8 + dz), .35)
        c.round("goldy", (x, 21.6, -8.8), 2.6, .7).round("goldy_d", (x, 21.1, -8.8), 1.8, .6)
        if load == "aqua":
            c.shard("aqua", (x + .5, 21.8, -8.8), (.1, 1, 0), 3, 1.5).shard("aqua", (x - .9, 21.8, -9.2), (-.4, 1, -.1), 2, 1.1)
        else:
            for i, (dx, dz) in enumerate(((0, 0), (.9, .7), (-.9, -.4), (.2, -1))):
                c.round("goldy", (x + dx, 22.2 + .5 * i, -8.8 + dz), 1.2, .5)
        f.part(name, c, (x, 27, -8.8), "waga")
    r = arm((5.6, 20.4, 0), (9.6, 15.6, -2.6), (9, 17.6, -9), "violet", skin="gobl", flat=(0, 1, -.1), w=3.8, cuff="goldy", k=.9)
    f.part("reka_p", r, (5.6, 20.4, 0), "tulow")
    m = Piece()
    m.round("goldy", (8.8, 19.2, -10.2), 2.2, .8).box("goldy_d", (8.8, 19.2, -10.2), (1.3, .95, 1.3), (0, 45, 0))
    f.part("moneta", m, (8.8, 19.2, -10.2))
    f.breathe("tulow", .3, 1, slow=2)
    f.move("waga", (0, (0, 0, 0)), (14, (0, 0, 13)), (34, (0, 0, -11)), (52, (0, 0, 8)), (66, (0, 0, -5)), (80, (0, 0, 0)))
    for name in ("szalka_p", "szalka_l"):       # the pans hang straight down
        f.move(name, (0, (0, 0, 0)), (14, (0, 0, -13)), (34, (0, 0, 11)), (52, (0, 0, -8)), (66, (0, 0, 5)), (80, (0, 0, 0)))
    f.move("latarnia", (0, (6, 0, 6)), (25, (-6, 0, -6)), (50, (6, 0, 6)), (75, (-6, 0, -6)))
    f.move("reka_p", (0, (0, 0, 0)), (6, (-5, 0, 0)), (10, (14, 0, 0), "out"), (20, (0, 0, 0)), (31, (0, 0, 0)), (34, (-5, 0, 0)), (40, (0, 0, 0)), (56, (-5, 0, 0)), (60, (14, 0, 0), "out"), (70, (0, 0, 0)), (81, (0, 0, 0)), (84, (-5, 0, 0)), (90, (0, 0, 0)))
    f.move("moneta", (0, (0, 0, 0)), (6, (0, 0, 0), (0, -.9, .1)), (10, (180, 0, 0), (0, 4.6, 0), "lin"), (21, (720, 0, 0), (0, 15, 0), "out"), (33, (1440, 0, 0), (0, -.4, 0), "hit"),
           (34, (1440, 0, 0), (0, -.9, 0)), (40, (1440, 0, 0)), (56, (1440, 0, 0), (0, -.9, .1)), (60, (1620, 0, 0), (0, 4.6, 0), "lin"), (71, (2160, 0, 0), (0, 15, 0), "out"), (83, (2880, 0, 0), (0, -.4, 0), "hit"),
           (84, (2880, 0, 0), (0, -.9, 0)), (90, (2880, 0, 0)), (99.9, (2880, 0, 0)), (100, (0, 0, 0), "hold"))
    f.move("glowa", (0, (-4, 8, 4)), (18, (14, -14, 0)), (34, (-6, -10, 0)), (52, (0, 16, -4)), (70, (14, -14, 0)), (84, (-6, -10, 0)))
    f.on(10, "moneta", (8.8, 20, -10)).on(33, "moneta", (8.8, 20, -10))
    return f


# ---- the training yard: a fighter who never rests ----------------------------------------------------------


def trener():
    f = Figure("legendy/trener", "Master of the training yard", 90, 30)
    n = Piece()
    n.box("umber", (3.7, 1, -1.6), (4.6, 2, 7.6), (0, -10, 0), True).box("hide", (3.7, 2, -.4), (5, 1.2, 4), (0, -10, 0), True)
    for y in (2.6, 4.2, 5.8):
        n.box("linen", (3.6, y, .4), (4.9, 1.3, 5), (0, 6 * (y - 4), 3 * (y - 4)), True)
    rod(n, "red_d", (3.6, 6, .4), (3.2, 13, 0), 5.8, 6.2, pair=True).box("red_d", (3.6, 7.2, .4), (6.4, 2.2, 6.8), pair=True).box("red_d", (0, 12, 0), (9, 3, 6.6))
    n.box("ochre", (3.6, 6.4, .4), (6.2, .8, 6.6), pair=True)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "umber", 12.4, 24.4, 11.8, 6.8)
    t.box("umber", (3, 21.6, -3.6), (5.6, 4.4, 1.8), (-5, 7, 0), True).box("umber_d", (1.4, 16.6, -3.7), (2.3, 1.6, .8), pair=True).box("umber_d", (1.4, 18.6, -3.7), (2.3, 1.6, .8), pair=True)
    t.box("umber_d", (0, 21.4, -3.9), (.5, 4, .9)).box("umber", (0, 24.6, 0), (9, 2, 5.6))
    t.box("ochre", (0, 13, 0), (12.6, 2.6, 7.8)).box("ochre_d", (2.8, 12.6, -4.2), (2.4, 2.4, 1.2), (0, 0, 20)).box("ochre_d", (3.4, 9.2, -4.4), (1.8, 5.6, .7), (4, 0, 8)).box("ochre_d", (1.6, 9.6, -4.3), (1.8, 5, .7), (4, 0, -10))
    rod(t, "hide", (6, 24.6, -3), (-5.4, 13.6, -4.2), 2.2, .9).box("goldy", (.4, 19, -4.8), (2.8, 2.8, .7), (0, 0, 45)).box("fire", (.4, 19, -5.2), (1.3, 1.3, .4), (0, 0, 45), whole=True)
    rod(t, "hide", (6, 24.6, 3), (-5.4, 13.6, 3.8), 2.2, .9)
    f.part("tulow", t, (0, 12.4, 0))
    y = 25
    h = head("umber", "i_gold", "h_white", smile=1.1, eye=(2.2, 4.9), nose=(2.3, 1.9, 1.7), size=(8.8, 8.4, 8.4), angry=8, blush=False)
    h.box("tooth", (0, 1.75, -4.45), (2.6, .6, .3))
    h.box("red", (0, 7.5, 0), (9.4, 1.7, 9)).box("goldy", (0, 7.5, -4.7), (2.8, 1.5, .6))
    h.horn(["red", "red", "red_d"], ((1, 7.4, 4.6), (4, 8, 8), (5, 3, 9), (8, 1, 11)), 1.8, 1.2, 6, flat=.4).horn(["red", "red_d"], ((1, 7.4, 4.6), (2, 5, 8), (4, .4, 8), (5, -3, 10)), 1.8, 1.2, 6, flat=.4)
    for i in range(7):      # a comb of white hair
        a = -46 + i * 26
        h.box("h_white" if i % 2 else "h_white_d", (0, 8 + 3.6 * math.cos(math.radians(a)), .4 + 5.2 * math.sin(math.radians(a))), (2.2, 5 + .8 * (i % 2), 2.4), (a, 0, 0))
    h.box("h_white", (4.3, 3, -2.6), (.7, 3.6, 2.6), pair=True).horn(["h_white"], ((.3, 2.7, -4.8), (2, 2.6, -5.4), (3, 1, -4.9)), 1.1, .6, 4, True)
    h.box("goldy", (4.9, 3, .2), (.7, 1.5, 1.5), pair=True)
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    hand = (9, 18.6, -11)
    r = arm((7.2, 22.4, 0), (11, 16.6, -2.4), hand, "umber", skin="umber", grip=(.15, 1, -.35), w=5.2, k=1.1, band="red")
    r.box("ochre", (8, 24, 0), (6, 1.4, 6.4), (0, 0, -20))
    # a wooden sword, wound with leather, notched
    way = unit(v(.15, 1, -.35))
    a = v(*hand)
    rod(r, "plank", a + way * 3, a + way * 20, 3.4, 1.5, side=(1, 0, .1)).box("plank", a + way * 20, (2.5, 2.4, 1.48), along(way, (1, 0, .1)) @ turned(0, 0, 45))
    rod(r, "plank_d", a + way * 4, a + way * 18, 1.1, 1.9, side=(1, 0, .1))
    rod(r, "hide", a - way * 3, a + way * 3, 1.5)
    r.box("plank_d", a + way * 3, (7, 1.6, 2.4), along(way, (1, 0, .1))).box("hide_d", a + way * 13, (3.8, 1.6, 1.9), along(way, (1, 0, .1))).box("goldy", a - way * 3.4, (2.2, 1.4, 2.2), along(way))
    f.part("reka_p", r, (7.2, 22.4, 0), "tulow")
    l = arm((-7.2, 22.4, 0), (-11.6, 17, -2), (-7.4, 17.4, -9), "umber", skin="umber", grip=(0, 1, 0), w=5.2, k=1.1, left=True)
    s, c = Piece(), v(-7.6, 17.4, -11.2)
    s.round("plank", (0, 0, 0), 7.2, 1.2).round("ironly_d", (0, -.15, 0), 7.8, 1).round("plank_d", (0, .4, 0), 5.2, 1).round("red", (0, .6, 0), 4.4, .9).round("white", (0, .8, 0), 2.9, .8).round("red", (0, 1, 0), 1.5, .8)
    for i in range(8):
        a = math.pi * i / 4
        s.box("brass", (math.sin(a) * 6.9, .5, math.cos(a) * 6.9), (1, .9, 1), (0, math.degrees(a), 0))
    rod(s, "wood", (3, .6, 1.6), (4.4, 7.4, 3.2), .8).box("feather_c", (4.3, 7, 3.1), (.4, 2.4, 1.8), along((1.4, 6.8, 1.6)))      # an arrow someone left in it
    l.extend(s.moved(c, turned(-90, 0, 0) @ turned(0, 0, 8)))
    f.part("reka_l", l, (-7.2, 22.4, 0), "tulow")
    f.move("tulow", (0, (0, 0, 0)), (12, (4, -26, 0)), (17, (5, -30, 0)), (21, (-8, 24, 0), "hit"), (28, (-7, 26, 0)), (38, (3, 10, 0)), (43, (3, 34, 0)), (47, (-5, -14, 0), "hit"), (56, (-2, -10, 0)), (68, (0, 0, 0)), (79, (.5, 0, 0), (0, .3, 0)))
    f.move("reka_p", (0, (0, 0, 0)), (12, (84, -34, 10)), (17, (92, -38, 12)), (21, (-14, 44, 0), "hit"), (28, (-18, 48, 0)), (38, (20, 10, 0)), (47, (4, -10, 14)), (56, (4, -10, 14)), (68, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (12, (-10, 10, 0)), (21, (-16, 20, 0)), (38, (8, 0, 0)), (43, (-8, 26, 0)), (47, (36, -26, 0), "hit"), (56, (30, -22, 0)), (68, (0, 0, 0)))
    f.move("glowa", (0, (0, 0, 0)), (17, (0, 14, 0)), (21, (-6, -18, 0)), (43, (0, -20, 0)), (47, (0, 10, 0)), (68, (4, 0, 0)))
    f.on(20, "swist", (2, 22, -18)).on(46, "swist", (0, 20, -18))
    return f


# ---- the order of the day: a herald with a bell --------------------------------------------------------------


def herold():
    f = Figure("legendy/herold", "Herald of the order of the day", 110, 28)
    n = Piece()
    boot(n, 2.7, mat="hide_d", high=5.4, w=4.1, cuff="goldy", toe=-12)
    legs(n, 2.6, 12, "white_d", w=3.9, d=4.2, foot=5.8)
    n.box("ruby_c", (2.6, 11.2, .1), (5.4, 4, 5.8), (0, 0, 6), True).box("ochre", (3, 11.2, .1), (1.2, 4.2, 6), (0, 0, 6), True)
    f.part("nogi", n)
    t = Piece()
    trunk(t, "ochre", 11.8, 22.2, 8.8, 5.6)
    # a tabard in halves with the crystal of the reward
    for x, m, z in ((2.3, "ruby_c", -3.5), (-2.3, "blue", -3.5), (2.3, "blue", 3.4), (-2.3, "ruby_c", 3.4)):
        t.box(m, (x, 17, z), (4.6, 11, .9)).box(m, (x, 9.8, z * 1.06), (4.7, 5, .8), (4 if z < 0 else -4, 0, 0)).box("goldy", (x, 7.3, z * 1.1), (4.8, .8, .9), (4 if z < 0 else -4, 0, 0))
    t.box("goldy", (0, 16.8, -3.8), (4.8, 4.8, .8), (0, 0, 45)).box("violet_d", (0, 16.8, -4.1), (3.8, 3.8, .7), (0, 0, 45)).shard("aqua", (0, 15.6, -4.4), (0, 1, 0), 2.6, 1.5)
    t.box("hide", (0, 12, 0), (9.6, 1.6, 8)).box("goldy", (0, 12, -4.2), (2, 2, .6))
    t.flare("white", (0, 23.2, .1), (7, 5.8), (10, 8.6), 2.2, .7, folds=3)
    for i in range(3):
        tube(t, "paper", (4.4, 9.6 + 1 * i, 2.6 - 1.8 * i), (9 - i, 13 + i, 2.8 - 1.8 * i), 1)
    t.box("hide_d", (5.6, 10.4, .8), (2.6, 4.6, 5.6), (0, 0, -20))
    f.part("tulow", t, (0, 11.8, 0))
    y = 23
    h = head("peach", "i_blue", "h_blond_d", smile=1.5, eye=(2.15, 4.8), big=1.05, size=(8.2, 8, 8), nose=(1.4, 2.2, 1.6))
    h.box("black", (0, 1.3, -4.1), (2.4, 1.3, .4)).box("tooth", (0, 1.8, -4.25), (2, .5, .3))
    h.box("h_blond", (0, 8.4, .4), (9.2, 1.8, 9)).box("h_blond", (0, 4.4, 4.2), (9, 8.4, 1.8)).box("h_blond", (4.4, 4.2, 1.4), (1.3, 8.6, 6.4), (0, 0, 3), True).box("h_blond", (4.6, .6, 1), (2.4, 2, 6.6), (0, 0, 24), True)
    h.box("h_blond", (0, 7.8, -4.3), (8.8, 1.8, 1.2)).box("h_blond", (2, 6.9, -4.5), (2, 1.2, .8), (0, 0, 14)).box("h_blond", (-1.8, 6.9, -4.5), (2.4, 1.2, .8), (0, 0, -10))
    brim(h, "ruby_c", (0, 9.6, .2), 7.6, 1, (-5, 0, 7)).round("goldy", (0, 9.5, .2), 7.9, .5, (-5, 0, 7))
    h.round("ruby_c", (-.4, 11.6, .6), 4.9, 3.4, (-8, 0, 9)).round("ruby_c", (-.8, 13.6, 1), 4.2, 1.2, (-10, 0, 12)).round("goldy", (-.15, 10.6, .4), 5.1, .9, (-6, 0, 8))
    h.box("goldy", (4.6, 11.6, -1.6), (1.2, 2.2, 2.2), (45, 0, 0))
    feather(h, ["white", "white", "white", "white_d"], ((4.8, 11.6, -1), (6.6, 17, 1), (5, 20, 6), (4.6, 15, 12)), 3.6, 8, side=(1, 0, 0))
    feather(h, ["goldy", "ochre"], ((4.8, 11.4, -1.4), (8, 14, 0), (8.6, 14, 5)), 2.2, 5, side=(1, .3, 0))
    f.part("glowa", h.moved((0, y, -.2)), (0, y, -.2), "tulow")
    hand = (10.4, 27.6, -7.4)
    r = arm((5.6, 20.8, 0), (10.2, 21.4, -2.8), hand, "ochre", skin="peach", grip=(0, -1, 0), w=3.8, hand="white", cuff="goldy", k=.9)
    f.part("reka_p", r, (5.6, 20.8, 0), "tulow")
    b, (x, yy, z) = Piece(), hand
    tube(b, "wood", (x, yy + 2, z), (x, yy - 2.6, z), .8).round("goldy", (x, yy + 2.6, z), 1.2, 1).round("goldy", (x, yy - 2.6, z), 1.3, .8)
    for dy, r1, k in ((-3.6, 1.9, 1.6), (-5, 2.5, 1.6), (-6.5, 3, 1.6), (-7.9, 3.8, 1.3)):
        b.round("goldy", (x, yy + dy, z), r1, k)
    b.round("goldy_d", (x, yy - 8.6, z), 4.2, .7).round("black", (x, yy - 8.9, z), 3.3, .3).round("goldy_d", (x, yy - 5.6, z), 2.9, .5)
    ball(b, "ironly_d", (x, yy - 9.4, z), 1.1)
    f.part("dzwonek", b, hand, "reka_p")
    l = arm((-5.6, 20.8, 0), (-9.4, 15.8, -3), (-6.6, 18.4, -9.6), "ochre", skin="peach", grip=(1, 0, 0), w=3.8, hand="white", cuff="goldy", left=True, k=.9)
    # the order itself: a long sheet between two rods
    c = v(-4.8, 18.4, -10.4)
    tube(l, "plank", c + (-6, 0, 0), c + (6, 0, 0), .8)
    for s in (1, -1):
        l.round("goldy", c + (6.2 * s, 0, 0), 1.2, .9, (0, 0, 90))
    tube(l, "paper", c + (-5, 0, 0), c + (5, 0, 0), 1.3)
    l.box("page", c + (0, -5.4, -.9), (9.8, 10, .5), (3, 0, 0)).box("paper", c + (0, -.6, -1), (9.8, 1, .7)).box("ruby", c + (3, -8.6, -1.1), (2, 2, .6), (0, 0, 45), whole=True)
    l.box("goldy", c + (0, -2.4, -1.15), (5.4, .8, .4))
    tube(l, "paper", c + (-5, -10.8, -.6), c + (5, -10.8, -.6), 1.1)
    f.part("reka_l", l, (-5.6, 20.8, 0), "tulow")
    f.breathe("tulow", .3, 1, slow=2)
    ring, bell = [(0, (0, 0, 0))], [(0, (0, 0, 0))]
    for i in range(6):
        s = 1 if i % 2 else -1
        ring.append((6 + i * 5, (0, 0, 13 * s)))
        bell.append((6 + i * 5, (0, 0, 24 * s)))
        if i % 2 == 0:
            f.on(6 + i * 5, "dzwonek", (10.4, 19, -7.4))
    f.move("reka_p", *ring, (38, (0, 0, 0)), (50, (-30, 0, 0)), (92, (-30, 0, 0)), (104, (0, 0, 0)))
    f.move("dzwonek", *bell, (38, (0, 0, 0)), (50, (30, 0, 0)), (92, (30, 0, 0)), (104, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (38, (0, 0, 0)), (52, (20, 12, 0)), (90, (20, 12, 0)), (104, (0, 0, 0)))
    f.move("glowa", (0, (6, -6, 0)), (18, (8, 10, 4)), (36, (6, -6, 0)), (52, (-14, 14, 0)), (62, (-16, 4, 0)), (72, (-14, 14, 0)), (82, (-18, 4, 0)), (92, (-14, 12, 0)))
    return f


# ---- the hall of records: a butler of brass with a clock in his chest ------------------------------------------


def zegarmistrz():
    f = Figure("legendy/zegarmistrz", "Clockwork butler of the hall of records", 120, 32)
    n = Piece()
    n.box("dark_d", (2.9, .8, -1.4), (4.4, 1.6, 7.6), (0, -8, 0), True).box("goldy", (2.95, 1.2, -4.4), (4.6, 1.8, 1.9), (0, -8, 0), True).box("white", (2.9, 2, .2), (4.6, 1.4, 4.8), (0, -8, 0), True)
    tube(n, "coppery", (2.8, 2, .3), (2.6, 12, 0), 1.5)
    tube(n, "coppery", (-2.8, 2, .3), (-2.6, 12, 0), 1.5)
    for y in (4, 5.4, 10):
        n.round("goldy_d", (2.75, y, .2), 1.9, .7, pair=True)
    ball(n, "goldy", (2.7, 7.4, .1), 2)
    ball(n, "goldy", (-2.7, 7.4, .1), 2)
    n.box("goldy_d", (0, 12.4, 0), (8.4, 2, 5.4))
    # tails of his coat
    n.box("dark", (2.7, 8.4, 4), (4.6, 10, .9), (-9, 6, 4), True).box("ruby_c", (2.7, 8.4, 3.4), (4, 9.6, .4), (-9, 6, 4), True).box("goldy", (3, 3.6, 4.8), (4.8, .8, 1), (-9, 6, 4), True)
    f.part("nogi", n)
    t = Piece()
    t.box("dark", (0, 18.4, .4), (12.6, 11.4, 8)).box("dark", (0, 14, .3), (11.4, 3.4, 7.4)).box("dark", (0, 23.4, .4), (13.4, 2.6, 7.6))
    t.box("goldy_d", (0, 24.8, .2), (7, 1.4, 5.8)).box("ruby_c", (5.2, 19.4, -3.9), (2.4, 10, 1.4), (0, 14, -10), True).box("goldy", (4, 19.2, -4.5), (.6, 10, .7), (0, 14, -10), True)
    # the dial
    t.round("goldy_d", (0, 18.2, -3.9), 5.7, 1.4, (90, 0, 0)).round("goldy", (0, 18.2, -4.3), 5.3, 1.3, (90, 0, 0)).round("paper", (0, 18.2, -4.6), 4.5, 1.2, (90, 0, 0))
    for i in range(12):
        a = math.pi * i / 6
        t.box("black", (math.sin(a) * 3.75, 18.2 + math.cos(a) * 3.75, -5.2), (.5, 1.3 if i % 3 == 0 else .7, .3), (0, 0, -math.degrees(a)))
    t.box("red", (0, 24.2, -3.9), (2.4, 2, 1.2), (0, 0, 24), True).box("goldy", (0, 24, -4.6), (1.4, 1.4, .8), (0, 0, 45))
    t.box("ruby", (0, 12.6, -3.8), (1.6, 1.6, .6), (0, 0, 45), whole=True)
    t.box("white", (4.6, 23, -3.7), (1.6, 1.4, .5), (0, 0, 14))
    tube(t, "goldy_d", (0, 18, 4), (0, 18, 6), 1.8)
    f.part("tulow", t, (0, 12, 0))
    for name, long, wide, turns in (("wskazowka_d", 3.6, .7, 2), ("wskazowka_m", 2.5, 1, 1)):       # the hands of the dial
        w, z = Piece(), -5.5 if long > 3 else -5.35
        w.box("dark_d", (0, 18.2 + long / 2 - .4, z), (wide, long, .3)).box("dark_d", (0, 18.2 + long - .5, z), (wide * 1.3, wide * 1.3, .3), (0, 0, 45)).box("goldy", (0, 18.2, z - .1), (1, 1, .4), (0, 0, 45))
        f.part(name, w, (0, 18.2, z), "tulow")
        steps = 24 if turns == 2 else 12
        keys = [(0, (0, 0, 0))]
        for i in range(steps):      # it jumps from mark to mark
            at = f.beat * i // steps
            keys += [(at + f.beat // steps - 2, (0, 0, -30 * i)), (at + f.beat // steps - (1 if i == steps - 1 else 0), (0, 0, -30 * (i + 1)), "out")]
        f.move(name, *keys[:-1], (f.beat - 1, (0, 0, -30 * steps), "out"))
    k = Piece()             # the key that winds him up
    tube(k, "goldy", (0, 18, 6), (0, 18, 9), .9)
    for s in (1, -1):
        k.round("goldy", (2.4 * s, 18, 9.6), 2.2, 1, (90, 0, 0)).round("goldy_d", (2.4 * s, 18, 9.6), 1.2, 1.2, (90, 0, 0))
    k.box("goldy", (0, 18, 9.6), (3, 1.6, 1.1))
    f.part("klucz", k, (0, 18, 7.6), "tulow")
    y = 25.4
    h = Piece()
    tube(h, "coppery", (0, -.6, 0), (0, 1.4, 0), 1.7).round("goldy_d", (0, .6, 0), 2.2, .6)
    h.box("goldy", (0, 5, 0), (8.2, 7, 7.6)).box("goldy", (0, 5, 0), (7.4, 7.6, 8)).box("goldy_d", (0, 5, .4), (8.6, 1, 7)).box("goldy_d", (0, 1.9, -.4), (6.6, 1.6, 7.4))
    for x in (-3.3, 3.3):
        for yy in (2.8, 7.4):
            h.box("goldy_d", (x, yy, -4), (.8, .8, .4), (0, 0, 45))
    h.round("dark_d", (2, 5.4, -4), 1.7, .5, (90, 0, 0), True).round("glow_i", (2, 5.4, -4.2), 1.25, .5, (90, 0, 0), True).box("bright", (2.4, 5.9, -4.6), (.6, .6, .3), whole=True, pair=True)
    h.round("goldy_d", (2, 5.4, -4.5), 2.2, .5, (90, 0, 0)).round("glass_c", (2, 5.4, -4.55), 1.7, .5, (90, 0, 0)).box("bright", (2.5, 6, -4.9), (.6, .6, .3), whole=True)     # his monocle
    rod(h, "goldy_d", (4.1, 4.8, -4.4), (4.6, -1, -3.6), .4)
    h.box("dark_d", (2, 8.1, -4.2), (2.8, .7, .7), (0, 0, 10), True).box("coppery", (0, 4, -4.4), (1.3, 1.6, 1.2))
    h.horn(["coppery"], ((.3, 2.7, -4.4), (2.4, 2.4, -5.6), (4.8, 2.2, -4.8), (5, 4.4, -4.4)), 1.7, .6, 6, True)
    h.box("dark_d", (0, 1.7, -4), (2.6, .5, .5)).round("goldy_d", (4.4, 5, 0), 1.6, .8, (0, 0, 90), True).round("ruby", (4.8, 5, 0), .9, .5, (0, 0, 90), True)
    brim(h, "dark", (0, 9, 0), 6, .9, (-3, 0, -5)).round("ruby_c", (.1, 10, 0), 4.2, 1.6, (-3, 0, -5)).round("dark", (.4, 13, .2), 4, 5.4, (-3, 0, -5)).round("dark", (.7, 15.8, .4), 4.5, 1, (-3, 0, -5))
    h.box("goldy", (0, 10.2, -4.2), (2.4, 2.4, .6), (0, 0, 40)).box("goldy_d", (0, 10.2, -4.5), (1.2, 1.2, .5), (0, 0, 40))
    for i in range(8):      # a cog in the band of his hat
        a = math.pi * i / 4
        h.box("goldy", (math.sin(a) * 1.7, 10.2 + math.cos(a) * 1.7, -4.2), (.8, .8, .6), (0, 0, -math.degrees(a)))
    f.part("glowa", h.moved((0, y, 0)), (0, y, 0), "tulow")

    def limb(p, s, e, hd, grip=None, up=None):
        s, e, hd = v(*s), v(*e), v(*hd)
        fore = unit(hd - e)
        ball(p, "goldy", s, 2.5)
        rod(p, "dark", s, e, 3.8, 3.8).box("dark", s + (0, .9, 0), (5, 3.8, 5.2), along(unit(e - s)))
        ball(p, "goldy", e, 2.1)
        rod(p, "dark", e + fore * 1, hd - fore * 3, 4, 4)
        rod(p, "white", hd - fore * 3.4, hd - fore * 2.2, 4.5, 4.5).box("goldy", hd - fore * 2.8 + (0, 0, -.1), (4.8, .8, 1.2), along(fore))
        p.extend(fist(hd, fore, grip, "white", k=.95) if grip is not None else palm(hd, fore, up, "white", k=.95))
    r = Piece()             # a stopwatch in his right hand
    limb(r, (7.4, 22, 0), (11, 16.6, -2.4), (8, 18.4, -9.4), grip=(0, 1, -.2))
    r.round("goldy", (8, 22.6, -10), 3, 1.4, (76, 0, 0)).round("paper", (8, 22.8, -10.5), 2.4, .8, (76, 0, 0)).box("dark_d", (8.3, 23.3, -11), (.5, 2, .3), (-14, 0, -30)).box("goldy", (8, 26, -9.2), (1.3, 1.4, 1.3)).round("red", (8, 27, -8.9), .9, .7)
    f.part("reka_p", r, (7.4, 22, 0), "tulow")
    l = Piece()             # the cup of the record on his left
    limb(l, (7.4, 22, 0), (10.6, 16, -2.6), (8, 16.6, -9.6), up=(0, 1, 0))
    l, (x, yy, z) = mirrored(l), (-8, 17.6, -10.4)
    l.round("dark_d", (x, yy + .7, z), 2.6, 1.3).round("goldy", (x, yy + 1.6, z), 2, .7).round("goldy_d", (x, yy + 2.8, z), .9, 2)
    for dy, r1, k1 in ((4, 1.8, .8), (5, 2.6, 1.4), (6.6, 3.1, 2), (8.2, 3.5, 1.1)):
        l.round("goldy", (x, yy + dy, z), r1, k1)
    l.round("goldy_d", (x, yy + 8.7, z), 2.9, .3).box("ruby", (x, yy + 6.4, z - 3), (1.6, 1.6, .5), (0, 0, 45), whole=True)
    for s in (1, -1):
        l.horn(["goldy"], ((x + 2.8 * s, yy + 7.8, z), (x + 6 * s, yy + 8, z), (x + 4.6 * s, yy + 4.6, z), (x + 2 * s, yy + 4.8, z)), .9, .7, 5)
    f.part("reka_l", l, (-7.4, 22, 0), "tulow")
    f.move("klucz", (0, (0, 0, 0)), (118, (0, 0, -354), "lin"), (119, (0, 0, -357), "lin"))
    f.move("tulow", (0, (0, 0, 0)), (28, (0, 0, 0)), (31, (0, 7, 0)), (58, (0, 7, 0)), (61, (0, 0, 0)), (66, (-9, 0, 0)), (80, (-9, 0, 0)), (86, (0, 0, 0)), (92, (0, -7, 0)), (114, (0, -7, 0)), (118, (0, 0, 0)))
    f.move("glowa", (0, (0, 0, 0)), (6, (-14, -16, 0)), (24, (-14, -16, 0)), (28, (0, 0, 0)), (34, (0, 22, 8)), (56, (0, 22, 8)), (61, (0, 0, 0)), (66, (-10, 0, 0)), (80, (-10, 0, 0)), (86, (0, 0, 0)), (94, (0, -20, -8)), (112, (0, -20, -8)))
    f.move("reka_p", (0, (0, 0, 0)), (6, (16, 12, 0)), (24, (16, 12, 0)), (30, (0, 0, 0)), (62, (0, 0, 0)), (67, (-16, 30, 0)), (80, (-16, 30, 0)), (87, (0, 0, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (28, (0, 0, 0)), (34, (24, 0, 0)), (56, (24, 0, 0)), (62, (0, 0, 0)))
    f.on(44, "blysk", (-8, 28, -11)).on(6, "tik", (8, 23, -10)).on(16, "tik", (8, 23, -10)).on(24, "tik", (8, 23, -10))
    return f


# ---- the Eclipse gallery: a keeper without a face who floats --------------------------------------------------


def kustosz():
    f = Figure("legendy/kustosz", "Faceless keeper of the Eclipse gallery", 120, 31)
    t = Piece()
    # a robe that frays into the dark; nothing touches the ground
    t.flare("dark_d", (0, 15, 0), (8.6, 6.6), (13.4, 11), 9.4, .8, folds=4, lining="void_d")
    t.flare("violet_d", (0, 16.4, 0), (10, 7.4), (15, 12.6), 8, .8, folds=3, hem=("goldy", .8), sides="ews").flare("violet_d", (4, 16.4, 0), (3.4, 7.6), (6.4, 12.6), 8, .8, folds=2, hem=("goldy", .8), sides="n", pair=True)
    for i in range(14):
        a = 2 * math.pi * i / 14
        r = 5.6 + (i % 3) * .5
        t.horn(["dark_d", "void_d", "curse"], ((math.sin(a) * r, 7.6, math.cos(a) * r * .85), (math.sin(a) * r * 1.08, 5, math.cos(a) * r * .9), (math.sin(a) * r * .85, 2.4 + i % 4 * .7, math.cos(a) * r * .7)), 2.6, .6, 4)
    trunk(t, "violet_d", 14.6, 25, 10.6, 6.8, 0)
    t.box("dark_d", (0, 19.4, -3.6), (4.6, 10.6, 1.2)).box("goldy", (2.5, 19.4, -4), (.7, 10.8, .8), pair=True)
    for y, m in ((22.4, "curse"), (19.4, "goldy"), (16.6, "curse")):       # the moon waxes and wanes
        t.round("goldy", (0, y, -4.3), 1.6, .5, (90, 0, 0)).round("dark_d" if m == "goldy" else m, (.4 if m == "goldy" else 0, y, -4.5), 1.1, .5, (90, 0, 0))
    t.box("goldy", (0, 14.8, 0), (11.2, 1.4, 7.8)).box("curse", (0, 14.8, -4), (2, 2, .6), (0, 0, 45), whole=True)
    t.box("violet", (0, 25, .2), (13.4, 2.4, 8)).box("goldy", (0, 24, .2), (14, .8, 8.6))
    for s in (1, -1):       # shoulders like the horns of a moon
        t.horn(["violet", "goldy", "goldy"], ((5.6 * s, 24.6, 0), (10.6 * s, 25.4, 0), (12.4 * s, 29, .6), (10 * s, 32.4, 1)), 3.6, .9, 7, bulge=.5)
        t.box("curse", (7.6 * s, 25.4, -2.6), (1.7, 1.7, .6), (0, 0, 45), whole=True)
    f.part("tulow", t, (0, 16, 0))
    y = 26.2
    h = Piece()
    h.box("dark_d", (0, 4.6, .6), (7.6, 7.8, 7)).box("black", (0, 4.4, -2.9), (6.4, 7.4, .6))
    h.box("curse", (1.7, 4.9, -3.3), (2.1, .9, .5), (0, 0, 16), True, whole=True).box("bright", (1.6, 4.9, -3.5), (.9, .5, .4), (0, 0, 16), True, whole=True)
    h.box("violet_d", (0, 9.4, .6), (9.6, 2.4, 9)).box("violet_d", (0, 11, 1.4), (6.6, 1.6, 6.6)).box("violet_d", (4.4, 4.8, .6), (1.6, 9, 8.6), (0, 0, 3), True).box("violet_d", (0, 4.4, 5), (9.4, 9.4, 1.4)).horn(["violet_d", "violet_d", "goldy"], ((0, 10.6, 3), (0, 13.4, 5.4), (0, 11.4, 9.4)), 4.6, 1.2, 5)
    h.box("goldy", (0, 9, -4.2), (9.2, .8, .8), (-8, 0, 0)).box("goldy", (4.5, 4.8, -3.9), (.8, 8.4, .7), (0, 0, 3), True).box("goldy", (0, 9.6, -4.6), (2, 2, .6), (0, 0, 45)).box("curse", (0, 9.6, -4.9), (1, 1, .5), (0, 0, 45), whole=True)
    h.box("violet_d", (0, .4, 1), (8.8, 2, 7.6))
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    # an eclipse behind his head: a black disc, a crown of light, a ring that turns
    c = v(0, 31.4, 7.4)
    e = Piece()
    e.round("black", c, 7.6, .8, (90, 0, 0)).round("goldy", c + (0, 0, .15), 8.4, .6, (90, 0, 0)).round("curse", c + (0, 0, .3), 9, .4, (90, 0, 0))
    f.part("zacmienie", e, c, "tulow")
    k = Piece()
    for i in range(12):
        a = math.pi * i / 6
        long = 5.4 if i % 2 == 0 else 3
        d = v(math.sin(a), math.cos(a), 0)
        k.horn(["goldy", "curse"] if i % 2 == 0 else ["curse"], (c + d * 9.2, c + d * (9.2 + long * .6), c + d * (9.2 + long)), 1.7 if i % 2 == 0 else 1.1, .5, 3)
        k.box("goldy", c + d * 9.4, (5.1, .9, 1), (0, 0, -math.degrees(a)))
    f.part("korona", k, c, "zacmienie")
    # hands of glowing cloth that belong to no arm, an orb between them
    for s, name in ((1, "reka_p"), (-1, "reka_l")):
        g, at = Piece(), v(6.8, 19.4, -10.4)
        bell(g, "violet_d", at + (2.4, 1.9, 7.6), at + (.5, .4, 1.9), 1.7, 3.3, "goldy", "void_d")
        g.extend(palm(at, (-.5, .15, -1), (-1, .25, .3), "moon", 20, 1.1)).box("curse", at + (1, .2, .4), (.5, 1.2, 1.2), (45, 0, 0), whole=True)
        f.part(name, g if s > 0 else mirrored(g), at * (s, 1, 1), "tulow")
    o, at = Piece(), v(0, 20.6, -13)
    ball(o, "void_d", at, 3)
    ball(o, "curse", at + (-1, .9, -1), 2.1)
    f.part("kula", o, at)
    q = Piece()
    for i in range(12):
        a = math.pi * i / 6
        q.box("goldy" if i % 3 else "aqua", at + (math.sin(a) * 5, 0, math.cos(a) * 5), (2.8, .5, .9), (0, math.degrees(a), 0))
    f.part("pierscien", q, at, "kula")
    f.move("tulow", (0, (0, 0, 0)), (30, (2, 0, 0), (0, 2.2, 0)), (60, (0, 0, 0)), (90, (2, 0, 0), (0, 2.2, 0)))
    f.move("korona", (0, (0, 0, 0)), (118, (0, 0, 59), "lin"), (120, (0, 0, 60), "lin"))
    f.move("kula", (0, (0, 0, 0)), (20, (0, 0, 0), (0, 1.8, 0)), (60, (0, 0, 0), (0, -.6, 0)), (100, (0, 0, 0), (0, 1.8, 0)))
    f.move("pierscien", (0, (24, 0, 14)), (30, (10, 90, -18), "lin"), (60, (-24, 180, -14), "lin"), (90, (-10, 270, 18), "lin"), (119, (23, 357, 13), "lin"), (120, (24, 360, 14), "lin"))
    f.move("reka_p", (0, (0, 0, 0)), (30, (14, 8, 6), (1.4, 1, 0)), (60, (0, 0, 0)), (90, (-10, 10, 6), (1.6, -1, 0)))
    f.move("reka_l", (0, (0, 0, 0)), (30, (-10, -10, -6), (-1.6, -1, 0)), (60, (0, 0, 0)), (90, (14, -8, -6), (-1.4, 1, 0)))
    f.move("glowa", (0, (-6, 0, 0)), (40, (0, 12, 4)), (80, (0, -12, -4)))
    f.on(15, "cien", (0, 3, 0)).on(55, "cien", (0, 3, 0)).on(95, "cien", (0, 3, 0))
    return f


# ---- the guild hall: its master with banner and tankard ---------------------------------------------------------


def tower(p, at, k, thick):
    """The sign of the guild: a tower with three teeth."""
    at = v(*at)
    p.box("goldy", at + (0, -.5 * k, 0), (1.9 * k, 2.4 * k, thick)).box("goldy", at + (0, .9 * k, 0), (3 * k, .8 * k, thick + .06)).box("goldy", at + (0, -1.6 * k, 0), (2.7 * k, .7 * k, thick + .04))
    for x in (-1.1, 0, 1.1):
        p.box("goldy", at + (x * k, 1.6 * k, 0), (.7 * k, .9 * k, thick + .02))
    return p


def mistrz_gildii():
    f = Figure("legendy/mistrz_gildii", "Master of the guild", 110, 30)
    n = Piece()
    boot(n, 3.3, mat="ironly_d", sole="black", high=6.6, w=4.8, cuff="goldy", cap="ironly")
    legs(n, 3.2, 12, "blue_d", w=4.8, knee="ironly", foot=7)
    for x in (3.8, 0, -3.8):
        n.box("blue", (x, 9.4, -3.8), (3.7, 6, .9), (5, 0, x), False).box("goldy", (x * 1.03, 6.6, -4.1), (3.8, .9, 1), (5, 0, x))
    n.flare("wool", (0, 12.6, 2), (14, 6), (17, 11), 11.4, .8, sides="s", folds=4, hem=("goldy", .8))
    n.flare("blue_d", (0, 13, 1.6), (14.4, 6), (18.4, 12), 12.2, .8, sides="sew", folds=4, hem=("goldy", 1))
    f.part("nogi", n)
    t = Piece()
    trunk(t, "ironly_d", 12, 23.4, 11.6, 7)
    t.box("blue", (0, 17.6, -3.9), (8.4, 11, 1.2)).box("goldy", (4.3, 17.6, -4), (.7, 11, 1.2), pair=True)
    t.box("goldy", (0, 18.6, -4.6), (4, 4.4, .7)).box("blue_d", (0, 18.6, -4.8), (3, 3.4, .7)).box("goldy", (0, 16.2, -4.6), (2.8, 2.8, .7), (0, 0, 45)).box("blue_d", (0, 16.4, -4.8), (2, 2, .7), (0, 0, 45))
    tower(t, (0, 18.7, -5.2), .75, .4)
    t.box("hide", (0, 12.4, 0), (12.4, 2.2, 8.6)).box("goldy", (0, 12.4, -4.6), (3, 2.8, .8)).box("aqua", (0, 12.4, -5), (1.3, 1.3, .5), (0, 0, 45), whole=True)
    t.box("blue_d", (0, 18, 4.6), (13.6, 11.6, 1.2))
    # the fur of a wolf over his shoulders, its paws knotted in front
    t.tufts("h_grey", [(x, 23.2, z) for x in (-7.4, -4.6, -1.6, 1.6, 4.6, 7.4) for z in (-1.6, 2.6)], (4, 3.6, 4.8), 5).tufts("h_grey_d", [(x, 21.6, 5) for x in (-6.8, -4, -1.2, 1.6, 4.4, 7)] + [(x, 24.6, 3) for x in (-4, 0, 4)], (3.6, 4, 2.4), 6)
    t.tufts("wool", [(x, 22, -4) for x in (-6, 6)], (3, 3, 2), 7)
    t.box("goldy", (5, 22.4, -5), (2.2, 2.2, .8), (0, 0, 45), True)
    rod(t, "goldy", (4.4, 21.6, -5), (-4.4, 21.6, -5), .7)
    f.part("tulow", t, (0, 12, 0))
    y = 24.4
    h = head("peach", "i_blue", "h_grey", smile=1, eye=(2.2, 5), nose=(2, 2.2, 1.9), size=(8.8, 8.4, 8.4), mouth=None)
    h.box("h_grey", (0, 1.4, -4.2), (7.6, 3.2, 1.6)).box("h_grey", (0, -.6, -4.2), (5.4, 2.6, 2), (-6, 0, 0)).box("h_grey_d", (0, -2.2, -4.2), (3.2, 2, 1.6), (-8, 0, 0)).box("h_grey", (4.1, 2.8, -2), (1.3, 5.4, 4.2), pair=True)
    h.horn(["h_grey"], ((.4, 2.8, -5), (2.4, 2.8, -5.8), (4.2, 1.2, -5.2)), 1.6, .8, 4, True)
    h.box("h_grey", (0, 8.8, .4), (9.6, 2, 9.4)).box("h_grey", (0, 4.6, 4.4), (9.4, 8.6, 1.8)).box("h_grey", (4.6, 5.6, 1.6), (1.2, 6.8, 6), pair=True).box("h_grey_d", (0, .4, 5), (8.6, 3, 1.8), (10, 0, 0))
    h.box("h_grey", (2.6, 8.2, -4.4), (3.6, 1.6, 1), (0, 0, -10), True)
    h.round("goldy", (0, 9, .2), 5.6, 1.6)     # a plain crown
    for i in range(8):
        a = math.pi * i / 4
        h.box("goldy", (math.sin(a) * 5.3, 10.6, .2 + math.cos(a) * 5.3), (1.8, 1.8, .9), turned(0, math.degrees(a), 0) @ turned(0, 0, 45))
    h.box("ruby", (0, 9, -5.6), (1.4, 1.4, .6), (0, 0, 45), whole=True)
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    r = arm((7.2, 21.6, 0), (11.2, 16.4, -2.6), (8.4, 18.8, -10), "ironly_d", "ironly", "peach", grip=(0, 1, 0), w=4.8, hand="hide", cuff="goldy", knuckles="ironly_d")
    r.box("ironly", (8.6, 23.4, 0), (6.4, 2.6, 8), (0, 0, -20)).box("goldy", (8.9, 22.1, 0), (6.6, .8, 8.4), (0, 0, -20)).box("ironly_d", (9.4, 21.2, 0), (5.6, 2, 7.4), (0, 0, -26))
    x, yy, z = 6.6, 18.8, -12.2     # a tankard with foam
    r.round("plank", (x, yy, z), 2.8, 6.4).round("goldy", (x, yy - 2.4, z), 3.1, .9).round("goldy", (x, yy + 2, z), 3.1, .9).round("wool", (x, yy + 3.5, z), 3, 1.2)
    ball(r, "wool", (x + 1.6, yy + 3.9, z - 1), 1.3)
    ball(r, "wool", (x - 1.2, yy + 4, z + .6), 1.5)
    r.box("plank_d", (9, yy + 1.8, -11), (2.4, 1, 1), (0, 40, 0)).box("plank_d", (9, yy - 1.8, -11), (2.4, 1, 1), (0, 40, 0))
    f.part("reka_p", r, (7.2, 21.6, 0), "tulow")
    hand = (-11.4, 20.4, -7)
    l = arm((-7.2, 21.6, 0), (-12, 16.4, -1), hand, "ironly_d", "ironly", "peach", grip=(0, 1, 0), w=4.8, hand="hide", cuff="goldy", knuckles="ironly_d", left=True)
    l.box("ironly", (-8.6, 23.4, 0), (6.4, 2.6, 8), (0, 0, 20)).box("goldy", (-8.9, 22.1, 0), (6.6, .8, 8.4), (0, 0, 20)).box("ironly_d", (-9.4, 21.2, 0), (5.6, 2, 7.4), (0, 0, 26))
    f.part("reka_l", l, (-7.2, 21.6, 0), "tulow")
    s, x, z = Piece(), -11.4, -7
    tube(s, "wood", (x, 1, z), (x, 40, z), .9).round("goldy", (x, 1, z), 1.4, 1.6).round("goldy", (x, 40, z), 1.4, 1).box("goldy", (x, 42.4, z), (2.6, 2.6, .9), (0, 0, 45)).box("goldy", (x, 44, z), (1.4, 3, .8))
    tube(s, "goldy", (x - 1, 38, z), (x + 1.2, 38, z), .8)
    f.part("drzewce", s, (x, 20.4, z))
    # the flag in three strips, each hangs on the one before
    strips = [("flaga1", -12.2, 6), ("flaga2", -18, 5.8), ("flaga3", -23.6, 5)]
    for i, (name, x0, w) in enumerate(strips):
        g = Piece()
        g.box("blue", (x0 - w / 2, 32.4, z), (w + .2, 11 - i * .02, .7)).box("goldy", (x0 - w / 2, 37.6, z), (w + .2, .9, .9)).box("goldy", (x0 - w / 2, 27.2, z), (w + .2, .9, .9))
        if i == 1:
            for m, k, d in (("goldy", 5.4, .9), ("blue_d", 4.2, 1.1)):
                g.box(m, (x0 - w / 2, 32.6, z), (k, k, d), (0, 0, 45))
            tower(g, (x0 - w / 2, 32.5, z), 1, 1.3)
        if i == 2:
            g.boxes = []
            g.box("blue", (x0 - 1.6, 32.4, z), (3.4, 10.96, .7)).box("goldy", (x0 - 1.6, 37.6, z), (3.4, .9, .9)).box("goldy", (x0 - 1.6, 27.2, z), (3.4, .9, .9))
            g.box("blue", (x0 - 3.6, 35.6, z), (4.4, 4, .68)).box("blue", (x0 - 3.6, 29.2, z), (4.4, 4, .68)).box("goldy", (x0 - 5.7, 35.6, z), (.7, 4.2, .9)).box("goldy", (x0 - 5.7, 29.2, z), (.7, 4.2, .9))
        f.part(name, g, (x0, 32.4, z), "drzewce" if i == 0 else strips[i - 1][0])
        f.move(name, *[(j * 10, (0, 5 * i + (9 + 7 * i) * math.sin(j * 2 * math.pi / 5.5 - i * 1.1), 0)) for j in range(11)])
    f.breathe("tulow", .3, 1, slow=2)
    f.move("reka_p", (0, (0, 0, 0)), (20, (0, 0, 0)), (32, (40, -16, 0)), (44, (44, -18, 0)), (58, (22, 24, 0)), (66, (30, 26, 0)), (74, (22, 24, 0)), (90, (0, 0, 0)))
    f.move("glowa", (0, (-4, 0, 0)), (24, (0, 10, 0)), (36, (8, -10, 0)), (46, (8, -10, 0)), (60, (12, -4, 0)), (74, (10, -4, 0)), (90, (-6, 0, 0)))
    f.on(40, "piana", (8, 34, -8))
    return f


# ---- the trials: a warden of stone and gold ---------------------------------------------------------------------


def straznik_prob():
    f = Figure("legendy/straznik_prob", "Warden of the trials", 120, 33)
    n = Piece()
    n.box("stone_d", (4, 1, -1.4), (6, 2, 9), (0, -8, 0), True).box("goldy", (4, 1.8, -5), (6.2, 2.2, 2.4), (0, -8, 0), True).box("stone", (4, 4.6, 0), (5.8, 5.4, 6.4), (0, -5, 0), True).box("goldy", (4, 7.4, 0), (6.2, .9, 6.8), (0, -5, 0), True)
    n.box("stone_d", (3.9, 10, .1), (5.6, 5, 6), pair=True).box("goldy", (3.9, 8.6, -3.2), (3.2, 3.2, 1), (0, 0, 45), True).box("aqua", (3.9, 8.6, -3.7), (1.5, 1.5, .5), (0, 0, 45), True, whole=True)
    n.flare("violet_d", (0, 14, 0), (11.4, 8), (15.4, 12), 7.4, .9, folds=3, hem=("goldy", .9))
    for x in (0, 4.8, -4.8):
        n.box("stone", (x, 11, -5.4), (4, 5.6, 1), (6, 0, x), False).box("goldy", (x * 1.02, 8.2, -5.75), (4.1, .9, 1.1), (6, 0, x))
    f.part("nogi", n)
    t = Piece()
    t.box("stone_d", (0, 15.4, 0), (12, 4, 8)).box("stone", (0, 20.6, 0), (14.6, 7.4, 9)).box("stone", (3.8, 21.4, -4.6), (7, 6, 1.6), (-4, 9, 0), True).box("goldy", (0, 21.4, -5.3), (1.1, 6.6, 1.2)).box("goldy", (0, 24.6, 0), (13, 1.2, 9.6))
    t.box("stone_d", (2.6, 16, -4.4), (4.6, 1.6, 1), (0, 6, -8), True).box("stone_d", (2.4, 14.2, -4.3), (4, 1.4, 1), (0, 6, -8), True)
    t.box("goldy", (0, 18.4, -5.4), (3.6, 3.6, 1), (0, 0, 45)).box("aqua", (0, 18.4, -6), (2.1, 2.1, .6), (0, 0, 45), whole=True)
    for x, y in ((3.6, 22.6), (5.8, 20.6), (3.4, 19.6)):       # runes
        t.box("aqua", (x, y, -5.7), (.6, 1.8, .4), (0, 9, 20), True, whole=True)
    t.box("violet_d", (0, 13.4, 0), (12.6, 1.8, 8.8)).box("goldy", (0, 13.4, -4.6), (3.6, 2.6, .9))
    t.box("violet_d", (0, 14, 5), (13, 21, 1), (6, 0, 0)).box("goldy", (0, 4, 6.1), (13.2, 1, 1.2), (6, 0, 0))
    f.part("tulow", t, (0, 13, 0))
    y = 25.4
    h = Piece()
    h.box("stone_d", (0, 4.6, 0), (8.6, 8.6, 8.4)).box("stone", (0, 8.8, .2), (9.6, 2.4, 9.4)).box("stone", (0, 10.4, .4), (7, 1.4, 7))
    h.box("black", (0, 5, -4.1), (7.2, 1.9, .6)).box("aqua", (1.9, 5, -4.45), (2.4, 1, .4), (0, 0, 10), True, whole=True).box("bright", (1.7, 5, -4.65), (1.1, .5, .3), (0, 0, 10), True, whole=True)
    h.box("goldy", (0, 5.6, -4.9), (1.3, 8, 1.2)).box("stone", (2.8, 1.8, -4.3), (4.2, 4.2, 1.4), (0, 14, 0), True)
    for x in (1.7, 3.1, 4.4):
        h.box("black", (x, 1.8, -5 + (x - 1.7) * .26), (.5, 2.4, .4), (0, 14, 0), True)
    h.box("goldy", (0, 7.4, 0), (9.9, 1, 9.8)).box("stone", (4.7, 3.6, .8), (1.2, 7, 6), pair=True).box("goldy", (0, .4, 0), (9, 1, 8.8))
    for s in (1, -1):
        h.horn(["goldy", "goldy", "bone"], ((4.6 * s, 8, 0), (9 * s, 8.4, -.6), (10.4 * s, 13.4, -1), (7.6 * s, 18, -2.4)), 2.8, .8, 8, bulge=.3)
        h.round("goldy", (5.2 * s, 7.8, 0), 2, .9, (0, 0, 90))
    h.horn(["violet", "violet", "violet_d"], ((0, 10.8, -3.6), (0, 17, -1), (0, 14, 6), (0, 6, 8.6)), 2.6, 1.6, 8, bulge=1.8, flat=.7)
    f.part("glowa", h.moved((0, y, -.4)), (0, y, -.4), "tulow")
    # both hands on the pommel of a sword as tall as a man
    w, x, z = Piece(), 0, -12.4
    way, hand = v(0, -1, 0), 19
    w.extend(sword((x, 15.4, z), (x, .6, z), (0, 0, 1), 6.2, "stone", guard="goldy", w=5, run="aqua"))
    f.part("miecz", w, (x, 15.4, z), "tulow")
    arms = Piece()
    for s in (1, -1):
        q = arm((8.4, 22.6, 0), (12.6, 16.6, -4.4), (1.2, 18.4 + (2.2 if s < 0 else 0), -12.2), "stone_d", "stone", grip=(-.12, 1, 0), w=5, hand="stone_d", cuff="goldy", knuckles="goldy")
        q.box("stone", (10, 25, 0), (7.6, 3.4, 9.4), (0, 0, -18)).box("goldy", (10.3, 23.4, 0), (7.8, .9, 9.8), (0, 0, -18)).box("stone_d", (11, 22.2, 0), (6.6, 2.2, 8.6), (0, 0, -24)).box("goldy", (9.6, 27, 0), (3, 3, 1.2), (0, 0, 27)).box("aqua", (10.6, 25.2, -4.9), (1.5, 1.5, .5), (0, 0, 27), whole=True)
        arms.extend(q if s > 0 else mirrored(q))
    f.part("rece", arms, (0, 22.6, 0), "tulow")
    c = v(0, 29, 0)         # three stones, one for each trial, circle around him
    for i, (name, m) in enumerate((("glaz1", "fire"), ("glaz2", "glow_i"), ("glaz3", "glow_v"))):
        g, a = Piece(), 2 * math.pi * i / 3
        at = c + (math.sin(a) * 17, 0, math.cos(a) * 17)
        ball(g, "stone_d", at, 2.4, turned(20, 30 * i, 10)).box("goldy", at, (5.2, .8, 5.2), turned(10, 20, 8))
        for q in range(4):
            b = math.pi * q / 2
            g.box(m, at + (math.sin(b) * 2.5, .1, math.cos(b) * 2.5), (1.6, 1.6, .5), turned(0, math.degrees(b), 0) @ turned(0, 0, 45), whole=True)
        f.part(name, g, at)
        f.move(name, *[(j * 10, (0, 30 * j, 0), (math.sin(a + j * math.pi / 6) * 17 - (at - c)[0], 2 * math.sin(j * math.pi / 3 + i * 2), math.cos(a + j * math.pi / 6) * 17 - (at - c)[2]), "lin") for j in range(12)], (119.9, (0, 359.7, 0), (0, 2 * math.sin(4 * math.pi + i * 2), 0), "lin"), (120, (0, 0, 0), (0, 2 * math.sin(i * 2), 0), "hold"))
    f.move("tulow", (0, (0, 0, 0)), (56, (0, 0, 0)), (70, (3, 0, 0)), (78, (0, 0, 0), "hit"))
    f.move("miecz", (0, (0, 0, 0)), (56, (0, 0, 0)), (70, (0, 0, 0), (0, 5, 0)), (74, (0, 0, 0), (0, 5.4, 0)), (78, (0, 0, 0), "hit"))
    f.move("rece", (0, (0, 0, 0)), (56, (0, 0, 0)), (70, (21, 0, 0)), (74, (22.6, 0, 0)), (78, (0, 0, 0), "hit"))
    f.move("glowa", (0, (-4, 0, 0)), (26, (-4, 22, 0)), (50, (-4, -22, 0)), (68, (2, 0, 0)), (78, (-8, 0, 0)), (98, (-4, 0, 0)))
    f.on(78, "tupniecie", (0, 0, -12.4)).on(78, "runa", (0, 1, -12.4))
    return f


FIGURES = {"legendy/kowal": kowal, "legendy/druid": druid, "legendy/bronie": bronie, "legendy/opiekunka": opiekunka,
           "legendy/kronikarz": kronikarz, "legendy/kupiec": kupiec, "legendy/trener": trener, "legendy/herold": herold,
           "legendy/zegarmistrz": zegarmistrz, "legendy/kustosz": kustosz, "legendy/mistrz_gildii": mistrz_gildii,
           "legendy/straznik_prob": straznik_prob}
