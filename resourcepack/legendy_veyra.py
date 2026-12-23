"""Veyra, the Storm Dragon, with bones (see legendy_rigs.py). The same joints as Skeld, so the same motions, but another
animal: a feathered ruff, long antlers of lightning, whiskers, feathered wings with quills of light and a tail like a fan.

With the Crown of Thunder (phase II) the scales go nearly black and the lightning runs over her.
"""

THUNDER = {"storm": "gale", "storm_d": "gale_d", "plume": "plume_g", "plume_d": "feather_d", "feather": "feather_d", "beak": "bolt"}


def draw(rig, fury):
    k = rig(2.25)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = THUNDER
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

    # trunk: leaner than the frost dragon, a mane of feathers along the spine
    b("hips", "storm", -4.6, -3.6, -5.4, 9.2, 8.4, 13)
    b("hips", "storm_d", -3.6, 4.2, -5, 7.2, 1.6, 12.4)
    b("hips", "beak", -2.8, -4.4, -4, 5.6, 1.4, 12)
    for i in range(4):
        b("hips", "feather", -1.6, 4.8, -4.6 + i * 3.1, 3.2, 3.6, 2.4, ("x", -45))
        b("hips", "bolt", -.4, 5.6, -5 + i * 3.1, .8, 4.6, 1, ("x", -45))
        m("hips", "feather_d", 1.4, 4.4, -4.4 + i * 3.1, 2.2, 2.4, 2.2, ("z", -45))
    b("chest", "storm", -5.6, -4.8, -5.6, 11.2, 10.6, 11)
    b("chest", "storm_d", -4.4, 5.4, -5, 8.8, 1.8, 9.6)
    b("chest", "storm", -4.4, -3.4, 5, 8.8, 7.6, 2)
    b("chest", "beak", -3.4, -5.8, -5, 6.8, 1.6, 10)
    for i in range(3):
        w = 9.8 - i * 1.8
        b("chest", ("feather", "feather_d", "feather")[i], -w / 2, 2.2 - i * 3, 6 + i * .3, w, 3.6, 2)
        m("chest", "feather_d", 3.8 - i * .8, .8 - i * 3, 5.6 + i * .3, 2.6, 3.4, 2, ("z", 22.5))
    for i in range(3):
        b("chest", "feather", -1.9, 6, -4.6 + i * 3.4, 3.8, 4.2, 2.6, ("x", -45))
        b("chest", "bolt", -.4, 7, -5 + i * 3.4, .8, 5, 1, ("x", -45))
        m("chest", "feather_d", 3.4, 5, -4 + i * 3, 3, 2.8, 2.4, ("z", -45))
    b("chest", "bolt", -1.3, -.6, 8.2, 2.6, 2.6, .8, ("z", 45))
    b("chest", "gold", -1.9, -1.2, 7.8, 3.8, 3.8, .7, ("z", 45))
    # veins of light
    for x, y, z, h, a in ((4.65, -2, 1, 5, 22.5), (4.65, 1.4, -2.6, 4, -22.5)):
        m("hips", "bolt", x, y, z, .3, h, .7, ("x", a))
    for x, y, z, h, a in ((5.65, -2.6, 2, 6, 22.5), (5.65, .6, -2, 4.4, -45)):
        m("chest", "bolt", x, y, z, .3, h, .7, ("x", a))

    for i, (w, h, l) in enumerate(((7, 7, 7), (5.8, 5.8, 6.6), (5, 5, 6))):
        n = "neck%d" % (i + 1)
        b(n, "storm", -w / 2, -h / 2, -.8, w, h, l)
        b(n, "beak", -w / 2 + 1, -h / 2 - .7, -.4, w - 2, 1.3, l - .4)
        for j in range(2):
            b(n, "feather", -1.5, h / 2 - .4, .2 + j * 2.9, 3, 3.8 - i * .4, 2.2, ("x", -45))
            m(n, "feather_d", w / 2 - 1.8, h / 2 - 1.2, .4 + j * 2.9, 2.6, 2.4, 2, ("z", -45))
        b(n, "bolt", -.35, h / 2 + .4, 1.4, .7, 4.4 - i * .4, .9, ("x", -45))

    # head: long and fine, a beak of gold, antlers of lightning, whiskers
    b("head", "storm", -3.3, -1, -2, 6.6, 5, 7)
    b("head", "storm", -2.3, -.8, 4.6, 4.6, 3.2, 6.6)
    b("head", "storm_d", -1.6, 2.2, 4.4, 3.2, 1.1, 6)
    b("head", "beak", -2, -.6, 10.6, 4, 2.6, 2.2)
    b("head", "beak", -1.2, -1.8, 12, 2.4, 2.2, 1.4)
    m("head", "black", .8, 1.4, 11.6, .8, .7, 1.3)
    m("head", "black", 2.5, 1.2, 2.2, 1.1, 2, 3)
    m("head", "bolt", 2.9, 1.5, 2.6, .9, 1.3, 2.2)
    m("head", "black", 3.1, 1.5, 3.5, .8, 1.3, .5)
    m("head", "storm_d", 1.6, 2.9, 1, 2.6, 1.3, 5.6, ("z", -22.5))
    b("head", "mouth", -2, -1.1, 1, 4, .5, 9)
    for i in range(4):
        m("head", "bone", 1.5, -1.9 - (i == 0) * .6, 4.8 + i * 1.6, .7, 1.3 + (i == 0) * .6, .7)
    for y, l, a, mat in ((-.4, 4.4, 22.5, "feather_d"), (1.2, 5.4, 22.5, "feather"), (2.6, 4.6, 45, "feather_d")):
        m("head", mat, 2.6, y, -5, 1, 1.8, l, ("y", -a))
    b("head", "feather", -1.4, 3.6, -3.4, 2.8, 2.4, 4, ("x", 22.5))
    # antlers: up, a kink, up again, a fork each
    horn = "bolt" if fury else "beak"
    m("head", horn, 1.8, 3.6, -1.6, 1.4, 5.4, 1.4, ("z", -22.5))
    m("head", horn, 3.6, 8, -1.6, 1.2, 1.2, 4.6, ("x", 22.5))
    m("head", horn, 3.7, 7.6, -5.4, 1.1, 6, 1.1, ("x", -22.5))
    m("head", "bolt", 3.8, 13, -8, .9, 1.1, 3.6, ("x", 22.5))
    m("head", "bolt", 3.9, 12.6, -8.6, .7, 3.6, .7)
    m("head", horn, 4.6, 7.4, -1.6, 3, .9, .9, ("z", 45))
    m("head", "bolt", 4.6, 9.6, -5.8, 2.6, .8, .8, ("z", 45))
    m("head", "beak", 2, -.4, 9.4, .5, .5, 6, ("y", 45))
    if fury:
        b("head", "bolt", -.5, 4.4, .6, 1, 6, 1)
        b("head", "bolt", -.45, 9, .6, .9, .9, 3, ("x", -22.5))
        b("head", "bolt", -.4, 9.4, 3, .8, 4.4, .8)
        m("head", "bolt", 1.4, 4.4, 1, .8, 3.6, .8, ("z", -22.5))
    b("jaw", "storm", -2.2, -1.5, -1.4, 4.4, 1.6, 9.6)
    b("jaw", "beak", -1.6, -2, 5.6, 3.2, 1.2, 3.6)
    b("jaw", "mouth", -1.7, 0, 0, 3.4, .4, 7.8)
    for i in range(3):
        m("jaw", "bone", 1.3, -.1, 3 + i * 1.9, .6, 1.2, .6)
    for i, h in enumerate((3.4, 4.6, 3)):
        b("jaw", ("feather", "feather_d")[i % 2], -.9, -1.4 - h, 1 + i * 2.1, 1.8, h, 1.8)

    # wings: long flight feathers that fan out towards the tip, each with a quill of lightning seen from both sides
    p("wing", "storm_d", -1, -1.4, -1.6, 14, 2.8, 3.2)
    p("wing2", "storm_d", -.8, -1.2, -1.3, 14.4, 2.4, 2.6)
    p("wing2", "beak", -.8, .6, -.4, 1.4, 1.4, 5.4)
    p("wing3", "storm_d", -.6, -.9, -.9, 9, 1.8, 1.9)
    p("wing3", "storm_d", 8, -.7, -1, 6, 1.4, 1.5)
    p("wing3", "bolt", 13.6, -.4, -.8, 4, .8, .9)
    for part, step, flights in (
            ("wing", 3.1, ((11, 0), (12.4, 2), (13.8, 4), (15, 6))),
            ("wing2", 3.2, ((15.8, 8), (16.4, 11), (16.6, 14), (16.4, 18))),
            ("wing3", 3, ((16, 22), (15, 28), (13.4, 35), (11, 42)))):
        for i, (d, fan) in enumerate(flights):
            # Neighbours overlap, so they lie on different levels.
            x, y, root = .3 + i * step, -.5 + i % 3 * .16, (1.9 + i * step, 0, -.4)
            p(part, ("plume", "plume_d")[i % 2], x, y, -.4 - d, 3.5, .4, d, ("y", -fan, root))
            p(part, "feather_d", x + .5, y - .06, -1.8 - d, 2.5, .5, 2.2, ("y", -fan, root))
            p(part, "bolt", x + 1.5, y - .14, .6 - d, .45, .68, d - 3, ("y", -fan, root))
            # two rows of short feathers hide the quills' roots, above and below the arm
            short = d * .46
            p(part, "feather", x - .1, .1 + i % 2 * .12, -short, 3.5, .7, short + .6, ("y", -fan * .8, root))
            p(part, "feather_d", x - .1, -1.1 - i % 2 * .12, -short * .8, 3.5, .6, short * .8, ("y", -fan * .8, root))

    # tail: ends in a fan of feathers with a fork of lightning
    for i, (w, l) in enumerate(((6.4, 8.6), (4.8, 8.2), (3.6, 7.8), (2.6, 7))):
        n = "tail%d" % (i + 1)
        b(n, "storm", -w / 2, -w / 2, -l + .8, w, w, l)
        b(n, "beak", -w / 2 + .7, -w / 2 - .5, -l + 1, w - 1.4, .9, l - .4)
        for j in range(2):
            b(n, "feather", -1.2, w / 2 - .3, -l + 2.2 + j * 3.6, 2.4, 3 - i * .3, 1.9, ("x", -45))
        m(n, "bolt", w / 2 - .02, -.4, -l + 2, .3, .7, l - 3)
    for a in (-45, -22.5, 0, 22.5, 45):
        b("tail4", "feather" if a else "feather_d", -1.5, .1 + abs(a) * .004, -15, 3, .8, 10, ("y", a, (0, .4, -5.6)))
        b("tail4", "bolt", -.35, .85, -16.4, .7, .4, 10, ("y", a, (0, .4, -5.6)))

    p("thigh", "storm", -2.8, -7, -3.2, 5.4, 9.2, 7)
    p("thigh", "feather", 1.8, -6, -2.8, 1.6, 7.4, 5.6)
    p("thigh", "feather_d", -1.6, -7.8, -4.6, 3.4, 5, 2)
    p("shin", "storm_d", -1.9, -7, -2, 3.8, 8.4, 4)
    p("shin", "beak", -1.4, -6, 1.6, 2.8, 5.4, .9)
    p("shin", "feather_d", -1.2, -3.6, -4, 2.4, 4.6, 2.2)
    p("upper", "storm", -2.5, -7, -2.8, 5, 9, 5.8)
    p("upper", "feather", 1.8, -5.8, -2.4, 1.5, 7.4, 5)
    p("upper", "feather_d", 1.6, -8, -1.6, 1.5, 3, 3.4)
    p("lower", "storm_d", -1.8, -7, -1.9, 3.6, 8.2, 3.8)
    p("lower", "beak", -1.3, -6.2, 1.5, 2.6, 5.6, .8)
    p("lower", "feather_d", -1.1, -3.4, -3.8, 2.2, 4.4, 2.1)
    for n in ("foot", "paw"):
        p(n, "storm_d", -2.4, -2.8, -2.4, 4.8, 3, 5.8)
        for i in range(3):
            p(n, "beak", -2.7 + i * 2, -2.8, 3, 1.5, 1.9, 2.4)
            p(n, "black", -2.45 + i * 2, -2.8, 5, 1, 1.3, 1.9)
        p(n, "beak", -.7, -2.8, -4, 1.4, 1.6, 2)
    return k
