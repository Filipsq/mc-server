"""Skeld, the Frost Dragon of the fjord, with bones (see legendy_rigs.py): four legs, a neck of three joints, a
jaw, wings that fold in three places and a tail of four links.

The rider's eye sees him from the front and from below, so the head, the chest and the claws carry the detail. As the
Wings of the Blizzard (phase II) his scales darken to storm grey and the ice on him glows.
"""

DARK = {"scale": "hail", "scale_d": "hail_d", "web": "web_d", "ice": "glow_i"}


def draw(rig, fury):
    k = rig(2.15)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = DARK
    k.bone("hips", None, 0, 15.6, -8)
    k.bone("chest", "hips", 0, 1.2, 12)
    k.bone("neck1", "chest", 0, 2.4, 4.6)
    k.bone("neck2", "neck1", 0, .2, 6)
    k.bone("neck3", "neck2", 0, .2, 5.6)
    k.bone("head", "neck3", 0, .4, 5)
    k.bone("jaw", "head", 0, -.8, 1.4)
    k.pair("wing", "chest", 4, 5.4, -2)
    k.pair("wing2", "wing", 12.4, 0, 0)
    k.pair("wing3", "wing2", 13, 0, 0)
    k.bone("tail1", "hips", 0, .6, -5)
    k.bone("tail2", "tail1", 0, 0, -7.6)
    k.bone("tail3", "tail2", 0, 0, -7.4)
    k.bone("tail4", "tail3", 0, 0, -7)
    k.pair("thigh", "hips", 5, -.6, -.6)
    k.pair("shin", "thigh", .5, -7.6, 0)
    k.pair("foot", "shin", 0, -7, 0)
    k.pair("upper", "chest", 5.4, -1.4, .6)
    k.pair("lower", "upper", .5, -7.4, 0)
    k.pair("paw", "lower", 0, -7, 0)

    # hips: the back half of the trunk
    b("hips", "scale", -5, -4, -5.4, 10, 9, 13)
    b("hips", "scale_d", -4, 4.4, -5, 8, 1.8, 12.4)
    b("hips", "plate_i", -3.6, -5, -4, 7.2, 1.6, 12)
    for i in range(4):
        b("hips", "ice", -3.8, -5.3, -3.4 + i * 2.9, 7.6, .8, 1)
    for i, h in enumerate((4, 4.8, 5.2)):
        b("hips", "ice", -.8, 5, -4 + i * 4, 1.6, h, 2.4, ("x", -22.5))
        b("hips", "plate_i", -1.2, 5, -4.2 + i * 4, 2.4, 1.6, 3)

    # chest: deep, a keel of pale plates, ice growing on the shoulders
    b("chest", "scale", -5.8, -5, -5.6, 11.6, 11, 11)
    b("chest", "scale_d", -4.8, 5.6, -5, 9.6, 1.8, 9.6)
    b("chest", "scale", -4.6, -3, 5, 9.2, 7.6, 2)
    for i in range(4):
        w = 8.2 - i * .7
        b("chest", "plate_i", -w / 2, 2.4 - i * 2.4, 6.47 - i * .5, w, 2.2, 1.6)
    b("chest", "plate_i", -3.8, -6.2, -5, 7.6, 1.8, 10.4)
    for i, h in enumerate((5.6, 5.8)):
        b("chest", "ice", -.8, 6.4, -3.6 + i * 4.4, 1.6, h, 2.6, ("x", -22.5))
        b("chest", "plate_i", -1.2, 6.4, -3.8 + i * 4.4, 2.4, 1.6, 3.2)
    for x, z, h, a in ((4, -3.6, 4, -22.5), (5, .4, 3.4, -45), (3.4, 3, 3, -22.5)):
        m("chest", "ice", x, 5, z, 1.3, h, 1.3, ("z", a))
    if fury:
        for i in range(3):
            m("chest", "glow_i", 5.75, -2 + i * 2, -3.4 + i * 2.4, .3, .7, 3.4, ("x", 22.5))
            m("hips", "glow_i", 4.95, -1.6 + i * 1.8, -3 + i * 2.8, .3, .7, 3.4, ("x", 22.5))
        b("chest", "glow_i", -1.6, -1.6, 7.6, 3.2, 3.2, .6, ("z", 45))

    # neck: three links, each a little thinner
    for i, (w, h, l) in enumerate(((7.4, 7.4, 7), (6.2, 6.2, 6.6), (5.4, 5.4, 6))):
        n = "neck%d" % (i + 1)
        b(n, "scale", -w / 2, -h / 2, -.8, w, h, l)
        b(n, "scale_d", -w / 2 + .7, h / 2 - .4, -.6, w - 1.4, 1.1, l)
        b(n, "plate_i", -w / 2 + 1, -h / 2 - .8, -.4, w - 2, 1.4, l / 2 - .1)
        b(n, "plate_i", -w / 2 + 1.1, -h / 2 - .6, l / 2 - .3, w - 2.2, 1.2, l / 2 - .3)
        b(n, "ice", -.7, h / 2 + .2, .6, 1.4, 4 - i * .5, 2, ("x", -22.5))
        m(n, "ice", w / 2 - .4, .6, 1.4, 1.6, .9, 2.4, ("y", -22.5))

    # head: a wedge with a heavy brow, swept horns and a frill of ice
    b("head", "scale", -3.7, -1, -2, 7.4, 5.6, 7)
    b("head", "scale", -2.8, -.8, 4.6, 5.6, 3.6, 6)
    b("head", "scale_d", -2.2, 2.4, 4.4, 4.4, 1.2, 5.6)
    b("head", "scale_d", -2.5, .2, 10, 5, 2.4, 1.4)
    b("head", "plate_i", -1, 3, 9, 2, 1.6, 1.8, ("x", -22.5))
    m("head", "black", 1, 1.6, 11, .9, .8, .6)
    m("head", "black", 2.9, 1.6, 2.4, 1.1, 1.9, 2.6)
    m("head", "glow_i", 3.3, 1.9, 2.8, .9, 1.2, 1.8)
    m("head", "black", 3.55, 1.9, 3.5, .8, 1.2, .5)
    m("head", "scale_d", 1.9, 3.3, 1.2, 2.7, 1.4, 5.2, ("z", -22.5))
    m("head", "plate_i", 2.6, -.9, 0, 1.5, 2, 4.6)
    b("head", "mouth", -2.4, -1.1, 1, 4.8, .5, 9)
    for i in range(4):
        m("head", "bone", 1.8, -2 - (i == 3) * .7, 4.8 + i * 1.7, .8, 1.5 + (i == 3) * .7, .8)
    m("head", "bone", .3, -2, 10.5, .7, 1.3, .7)
    for x, y, z, w, l, a in ((2.2, 3.8, -4.4, 1.9, 5, 22.5), (2.4, 5.6, -8.6, 1.6, 5, 22.5), (2.6, 6.6, -12, 1.1, 4, 0)):
        m("head", "bone" if not fury else "plate_i", x, y, z, w, w, l, ("x", a))
    m("head", "ice", 2.7, 6.8, -14.4, .8, .8, 2.8)
    for y, l, a in ((-.4, 3.6, 22.5), (1.6, 4.4, 22.5), (3.2, 3.4, 45)):
        m("head", "ice", 3.4, y, -4.4, .9, 1.2, l, ("y", -a))
    b("head", "ice", -.6, 4.2, -2, 1.2, 3, 2, ("x", -22.5))

    # jaw with a beard of icicles
    b("jaw", "scale", -2.6, -1.6, -1.4, 5.2, 1.7, 9.6)
    b("jaw", "plate_i", -2, -2.2, -1, 4, 1, 8.4)
    b("jaw", "mouth", -2, 0, 0, 4, .4, 7.6)
    b("jaw", "mouth", -1, .3, 1, 2, .5, 5.6)
    for i in range(3):
        m("jaw", "bone", 1.7, -.1, 3 + i * 1.9, .7, 1.4, .7)
    m("jaw", "bone", .7, 0, 7.3, .7, 1.7, .7)
    for x, z, h in ((-1.4, 6, 2.6), (.6, 6.4, 3.4), (-.4, 4.2, 4), (-1.2, 1.8, 2.8), (.8, 2.2, 2.4)):
        b("jaw", "ice", x, -2 - h, z, .8, h, .8)

    # wings lie flat when they are spread: the arm runs along +x, the skin trails behind (-z)
    p("wing", "scale_d", -1, -1.5, -1.6, 14, 3, 3.2)
    p("wing", "scale", 0, 1, -1, 12.4, .9, 2)
    for i, d in enumerate((11, 12.4, 13.6, 14.4)):
        p("wing", ("web", "web_d")[i % 2 if fury else 0], .6 + i * 3.1, -.3, -1 - d, 3.1, .5, d)
        p("wing", "ice", .6 + i * 3.1, -.35, -1.8 - d, 3.1, .6, .9)
    p("wing", "scale_d", 11.6, -.7, -15, 1.3, 1.3, 14)
    p("wing2", "scale_d", -.8, -1.2, -1.3, 14.4, 2.4, 2.6)
    p("wing2", "bone", -.8, .6, -.4, 1.4, 1.4, 4.6)
    p("wing2", "ice", -.5, .9, 4, .8, .8, 2)
    for i, d in enumerate((14.8, 14.4, 13.6, 12.4)):
        p("wing2", "web", .3 + i * 3.2, -.28, -.8 - d, 3.2, .45, d)
        p("wing2", "ice", .3 + i * 3.2, -.33, -1.6 - d, 3.2, .55, .9)
    p("wing2", "scale_d", 12.2, -.6, -13.4, 1.1, 1.1, 13)
    p("wing3", "scale_d", -.6, -.9, -.9, 9, 1.8, 1.9)
    p("wing3", "scale_d", 8, -.7, -1, 6, 1.4, 1.5)
    p("wing3", "ice", 13.6, -.5, -.8, 3, 1, 1.1)
    for i, d in enumerate((11.4, 9.6, 7.4, 4.8)):
        p("wing3", "web", .3 + i * 3.1, -.26, -.6 - d, 3.1, .4, d)
        p("wing3", "ice", .3 + i * 3.1, -.31, -1.4 - d, 3.1, .5, .9)

    # tail: ends in a flail of ice
    for i, (w, l) in enumerate(((7, 8.6), (5.4, 8.2), (4, 7.8), (2.8, 7))):
        n = "tail%d" % (i + 1)
        b(n, "scale", -w / 2, -w / 2, -l + .8, w, w, l)
        b(n, "scale_d", -w / 2 + .6, w / 2 - .4, -l + .8, w - 1.2, 1, l)
        b(n, "plate_i", -w / 2 + .7, -w / 2 - .5, -l + 1, w - 1.4, .9, l - .4)
        for j in range(2):
            b(n, "ice", -.6, w / 2 + .2, -l + 2 + j * 3.8, 1.2, 3.4 - i * .5, 1.8, ("x", -22.5))
    for a in (-45, 0, 45):
        b("tail4", "ice", -.9, 0, -12.4, 1.8, 1.2, 8, ("y", a, (0, .6, -6)))
        b("tail4", "ice", -.6, -.9, -11.6, 1.2, 1.8, 7, ("x", a, (0, 0, -6)))

    # legs: thick thighs, long shins, claws of ice
    p("thigh", "scale", -3, -7, -3.4, 5.8, 9.4, 7.4)
    p("thigh", "scale_d", 1.6, -5.4, -2.8, 1.8, 7, 6)
    p("shin", "scale_d", -2.2, -7, -2.4, 4.4, 8.4, 4.8)
    p("shin", "plate_i", -1.7, -6, 2, 3.4, 5.4, .9)
    p("shin", "ice", -.6, -.8, -4.6, 1.2, 1.3, 3)
    p("upper", "scale", -2.7, -7, -3, 5.4, 9, 6.2)
    p("upper", "scale_d", 1.6, -5.6, -2.4, 1.6, 7, 5)
    p("upper", "ice", 2.4, -1, -.8, 1.2, 1.4, 3.4, ("y", 45))
    p("lower", "scale_d", -2.1, -7, -2.1, 4.2, 8.2, 4.3)
    p("lower", "plate_i", -1.6, -6.2, 1.8, 3.2, 5.6, .8)
    p("lower", "ice", -.6, -.4, -4.4, 1.2, 1.3, 3)
    for n in ("foot", "paw"):
        p(n, "scale", -2.8, -2.8, -2.6, 5.6, 3, 6.4)
        p(n, "scale_d", -2.2, -.6, -2, 4.4, 1.4, 4)
        for i in range(3):
            p(n, "scale_d", -2.8 + i * 2, -2.8, 3.4, 1.7, 2, 1.8)
            p(n, "ice", -2.55 + i * 2, -2.8, 4.9, 1.2, 1.5, 2.2)
    return k
