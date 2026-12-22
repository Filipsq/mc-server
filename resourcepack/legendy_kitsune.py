"""The Jade Kitsune, with bones (see legendy_rigs.py): a white fox as tall as a gate on four thin legs, a mask and plates
of jade, nine tails of two links each that move like a fan.

As the Nine Flames (phase II) the jade turns red and every tail burns.
"""
import math

FLAME = {"jade": "cloth", "jade_d": "cloth_d", "foxfire": "fire", "silk": "coal", "cream_d": "imp"}
TAILS = 9


def draw(rig, fury):
    k = rig(1.95)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = FLAME
    k.bone("hips", None, 0, 17.6, -6)
    k.bone("chest", "hips", 0, .8, 9.4)
    k.bone("neck", "chest", 0, 3, 4)
    k.bone("head", "neck", 0, 6.4, 1.6)
    k.bone("jaw", "head", 0, .8, 3)
    k.pair("ear", "head", 2.6, 5.6, -.6)
    for i in range(TAILS):
        a = (i - (TAILS - 1) / 2) * .34
        k.bone("tail%d" % (i + 1), "hips", 2.6 * math.sin(a), 2.2 + 1.6 * math.cos(a), -4.4)
        k.bone("tip%d" % (i + 1), "tail%d" % (i + 1), 0, 0, -9.4)
    k.pair("thigh", "hips", 3.6, -.4, -.8)
    k.pair("shin", "thigh", .4, -8, 0)
    k.pair("foot", "shin", 0, -7.4, 0)
    k.pair("upper", "chest", 3.6, -1.4, 1)
    k.pair("lower", "upper", .3, -7.6, 0)
    k.pair("paw", "lower", 0, -7.4, 0)

    # a slim trunk, a saddle of jade scales with gold cords
    b("hips", "cream", -4, -3.4, -4.6, 8, 7.2, 11)
    b("hips", "cream", -3.4, 3.4, -4, 6.8, 1.2, 9.4)
    b("hips", "cream_d", -3, -4, -3, 6, 1, 8.6)
    b("hips", "jade", -4.4, .2, -1.8, 8.8, 4, 6.4)
    b("hips", "jade_d", -4, 3.8, -1.4, 8, 1.2, 5.6)
    b("hips", "gold", -4.6, -.4, -2.2, 9.2, .8, 7)
    b("hips", "gold", -.6, 4.8, -2, 1.2, .7, 6.4)
    for i in range(3):
        m("hips", "silk", 4.5, -3 - (i % 2) * .8, -1.6 + i * 2, .5, 3 + (i % 2) * .8, 1.6)
    b("chest", "cream", -4.4, -4.6, -4.6, 8.8, 9, 9.6)
    b("chest", "cream", -3.6, 4, -4, 7.2, 1.4, 8.4)
    b("chest", "cream_d", -3.2, -5.4, -4, 6.4, 1.2, 7.8)
    b("chest", "jade", -4.9, -1, -2.4, 9.8, 4.6, 5.4)
    b("chest", "gold", -5.1, -1.6, -2.7, 10.2, .8, 6)
    m("chest", "jade_d", 4.2, 1.8, -2, 1.8, 3.4, 4.6, ("z", -22.5))
    m("chest", "gold", 4.6, 4.6, -1.8, 1.6, .7, 4.2)
    # ruff
    for i, (w, h, y) in enumerate(((7.6, 5.4, -3.6), (6, 4.6, -5.6), (3.6, 3, -7.4))):
        b("chest", ("snow", "cream", "snow")[i], -w / 2, y, 4.2 + (i == 1) * .5, w, h, 2)
    b("chest", "foxfire", -1, -1.4, 6.4, 2, 2, .8, ("z", 45))
    b("chest", "gold", -1.5, -1.9, 6.1, 3, 3, .7, ("z", 45))

    b("neck", "cream", -3, -2, -3, 6, 9.4, 6)
    b("neck", "snow", -2.6, -1.4, 2.6, 5.2, 7, 1.4)
    b("neck", "jade_d", -3.3, 1, -3.3, 6.6, 1.6, 6.8)
    b("neck", "gold", -3.4, 2.4, -3.4, 6.8, .6, 7)
    for i in range(4):
        b("neck", "cream_d", -.9, -1 + i * 2.1, -4.4, 1.8, 2, 1.8)

    # head: narrow muzzle, a jade mask over the brow, red marks of the shrine
    b("head", "cream", -3.6, .4, -3, 7.2, 5.8, 6.4)
    m("head", "snow", 3, -.4, -1.8, 1.6, 4, 4.4)
    m("head", "snow", 4, .2, -2.4, 1.1, 2.4, 3)
    b("head", "cream", -1.8, .6, 3, 3.6, 2.8, 5)
    b("head", "snow", -1.6, .3, 3.2, 3.2, 1.2, 4.6)
    b("head", "black", -.8, 2.6, 7.6, 1.6, 1.1, .8)
    m("head", "black", 1.4, 3, 3.1, 2.2, 1.2, .5)
    m("head", "foxfire", 1.7, 3.2, 3.3, 1.6, .7, .4)
    m("head", "cloth", 3, 4.3, 3.2, 1.2, .6, .4, ("z", 22.5))
    m("head", "cloth", 2.2, 1.4, 3.2, 1.4, .6, .4)
    b("head", "jade", -2.8, 4.4, 2.4, 5.6, 2.2, 1.5)
    b("head", "jade", -1.4, 3.4, 3, 2.8, 1.6, 1.2)
    b("head", "gold", -3, 6.2, 2.2, 6, .7, 1.8)
    b("head", "foxfire", -.7, 5, 3.8, 1.4, 1.4, .5, ("z", 45))
    m("head", "gold", 1, 6.8, 2.6, .8, 2.8, .8, ("z", -22.5))
    b("head", "gold", -.4, 6.8, 2.6, .8, 4, .8)
    b("jaw", "snow", -1.5, -1, -.6, 3, 1, 5)
    b("jaw", "mouth", -1.1, -.2, 0, 2.2, .4, 4)
    m("jaw", "bone", .8, -.1, 3.4, .5, 1, .5)
    p("ear", "cream", -1.5, -.4, -1, 3, 4, 1.8)
    p("ear", "cream", -1.1, 3.4, -.9, 2.2, 3, 1.5)
    p("ear", "jade_d", -.7, 6.2, -.7, 1.4, 1.8, 1.1)
    p("ear", "coral", -.9, .4, .6, 1.8, 4.2, .5)
    p("ear", "gold", 1.2, .8, -.5, .7, 1.8, .8)

    # nine tails, the middle ones longest; they run backwards (-z) from the joint
    for i in range(TAILS):
        t, e = "tail%d" % (i + 1), "tip%d" % (i + 1)
        long = 1 - abs(i - 4) * .05
        b(t, "cream", -1.3, -1.3, -5, 2.6, 2.6, 6)
        b(t, "cream", -1.9, -1.9, -10 * long, 3.8, 3.8, 5.6)
        b(t, "gold", -1.6, -1.6, -4.6, 3.2, 3.2, .8)
        b(e, "cream", -2.3, -2.3, -6.4 * long, 4.6, 4.6, 7)
        b(e, "cream_d", -1.9, -1.9, -9.6 * long, 3.8, 3.8, 3.6)
        b(e, "foxfire", -1.2, -1.2, -12.4 * long, 2.4, 2.4, 3.2)
        if fury:
            b(e, "fire", -.7, 1.4, -10.6 * long, 1.4, 2.6, 1.4)
            b(e, "eye", -.5, -.5, -14 * long, 1, 1, 1.8)

    # legs: thin, dark stockings, bells at the ankle
    p("thigh", "cream", -2, -8, -2.8, 4.2, 10, 6)
    p("thigh", "jade_d", 1.6, -4.4, -2, 1, 5, 4.2)
    p("shin", "cream", -1.3, -5, -1.6, 2.6, 6, 3.2)
    p("shin", "cream_d", -1.1, -7.4, -1.3, 2.2, 3.4, 2.6)
    p("upper", "cream", -1.9, -7.8, -2.2, 3.8, 9, 4.6)
    p("upper", "jade", 1.3, -4, -1.8, 1.2, 5, 3.8)
    p("lower", "cream", -1.3, -4.6, -1.4, 2.6, 5.4, 2.8)
    p("lower", "cream_d", -1.1, -7.4, -1.2, 2.2, 3.6, 2.4)
    for n in ("foot", "paw"):
        p(n, "cream_d", -1.7, -2.2, -1.6, 3.4, 2.4, 4.6)
        p(n, "gold", -1.4, .2, -1.4, 2.8, .8, 2.8)
        for i in range(3):
            p(n, "coal", -1.6 + i * 1.15, -2.2, 2.6, .9, 1.1, 1.1)
    return k
