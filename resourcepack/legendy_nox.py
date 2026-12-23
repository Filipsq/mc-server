"""Nox, the Shadow Jumper, with bones (see legendy_rigs.py): a hood with a moon for a face, a thin body that ends in
smoke, a cloak in four strips and two curved daggers.

With the Three Faces of the Night (phase II) two more masks come out from under the hood, one laughs and one weeps.
"""

NIGHT = {"star": "glow_v", "void": "void_d", "plum": "cloth_d"}


def draw(rig, fury):
    k = rig(2.15)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = NIGHT
    k.bone("hips", None, 0, 15, 0)
    k.bone("chest", "hips", 0, 4.6, 0)
    k.bone("head", "chest", 0, 8.4, .8)
    k.pair("mask", "head", 3.4, 2.6, 0)
    k.pair("arm", "chest", 5.2, 6.2, 0)
    k.pair("fore", "arm", .4, -6.4, 0)
    k.pair("dagger", "fore", 0, -6.4, .4)
    k.pair("cloak", "chest", 3.4, 7.4, -3)
    k.pair("tatter", "cloak", .4, -9.4, 0)
    k.bone("cape", "chest", 0, 7.4, -3.6)
    k.bone("cape2", "cape", 0, -10, 0)
    k.bone("tail1", "hips", 0, -1.6, 0)
    k.bone("tail2", "tail1", 0, -5, 0)
    k.bone("tail3", "tail2", 0, -4.6, 0)

    b("hips", "void_d", -3.2, -2, -2.4, 6.4, 4.4, 4.8)
    b("hips", "night_d", -3.6, 1.4, -2.8, 7.2, 1.8, 5.6)
    b("hips", "star", -.9, 1.5, 2.6, 1.8, 1.6, .5, ("z", 45))
    m("hips", "moon", 1.6, 1.8, 2.7, 1.4, .8, .4)
    m("hips", "void", 1.8, -5.6, -2.2, 2.2, 6, 4.4, ("z", 22.5))
    b("hips", "void", -1.9, -6, 1.6, 3.8, 6.4, 1.2, ("x", -22.5))
    b("hips", "plum", -1.1, -5.4, 2.3, 2.2, 6, .9, ("x", -22.5))
    b("chest", "void_d", -4.2, -.6, -2.8, 8.4, 8.8, 5.6)
    m("chest", "night", .5, 1.6, 2.2, 3.4, 5, 1.2)
    m("chest", "night_d", .4, -.6, 2, 2.8, 2, 1.2)
    b("chest", "star", -.35, 1, 3, .7, 6, .5)
    b("chest", "moon", -1.4, 6.4, 2.8, 2.8, 1, 1)
    b("chest", "plum", -4.6, 6.8, -3.4, 9.2, 2.4, 6.8)
    b("chest", "void", -3.8, 8.4, -3, 7.6, 1.6, 6)
    m("chest", "night", 3.8, 6, -2.8, 3.6, 2.6, 5.6, ("z", -22.5))
    m("chest", "moon", 4.2, 8, -2.6, 3.4, .7, 5.2, ("z", -22.5))
    m("chest", "night", 6, 7.6, -.8, 1.2, 4, 1.6, ("z", -22.5))
    # straps with throwing knives
    for i in range(3):
        b("chest", "moon", -3.4 + i * 1.5, 1.4 + i * 1.7, 3.3, .6, 2.2, .4, ("z", 45))

    # head: a deep hood drawn to a point, a crescent mask in the dark of it
    b("head", "void", -4.2, -.6, -4, 8.4, 8.4, 3.6)
    m("head", "void", 3.2, -.8, -1.4, 1.6, 7.8, 5.6)
    b("head", "void", -4.4, 6.4, -2, 8.8, 2, 6.6)
    b("head", "void", -3, 8, -4, 6, 1.6, 6)
    b("head", "void", -2.2, 7.4, -7.2, 4.4, 2.8, 4.4)
    b("head", "void", -1.3, 7, -10, 2.6, 2.2, 3.4)
    b("head", "star", -.5, 7.6, -11.2, 1, 1, 1.4)
    b("head", "plum", -4.7, 6, 4, 9.4, 1.2, 1)
    m("head", "plum", 3.9, -.6, 4, 1, 7, .9)
    b("head", "black", -3.4, -.2, -.6, 6.8, 6.8, 3.4)
    b("head", "moon", -2.6, .2, 2.4, 5.2, 5.4, 1.2)
    b("head", "moon", -1.8, -1.2, 2.4, 3.6, 1.6, 1.1)
    m("head", "black", .5, 2.6, 3.4, 1.9, 1.7, .4)
    m("head", "star", .9, 2.9, 3.6, 1.1, 1, .4)
    m("head", "star", 1.2, .4, 3.45, .6, 2.2, .3)
    b("head", "black", -.7, .3, 3.45, 1.4, .5, .3)
    b("head", "star", -.5, 4.6, 3.45, 1, 1, .3, ("z", 45))
    m("head", "gold", 1.4, 7.4, 3.6, .9, 3, .9, ("z", -22.5))
    b("head", "gold", -.5, 7.4, 3.8, 1, 4.2, .9)
    b("head", "star", -.45, 11, 3.85, .9, 1.4, .8)
    # the other two faces wait inside the hood
    if fury:
        for i, n in enumerate(("mask_r", "mask_l")):
            s = 1 - i * 2
            b(n, "moon" if i else "gold", -2.4, -2.4, -.6, 4.8, 5.4, 1.2)
            b(n, "moon" if i else "gold", -1.6, -3.8, -.6, 3.2, 1.6, 1.1)
            for x in (-1.9, .5):
                b(n, "black", x, .2, .4, 1.5, 1.4, .4)
                b(n, "ruby" if i == 0 else "star", x + .3, .4, .6, .9, .8, .4)
            if i:
                b(n, "black", -1, -2.4, .45, 2, .6, .3)
                for x in (-1.5, .9):
                    b(n, "star", x, -2.6, .5, .5, 2.8, .3)
            else:
                b(n, "black", -1.8, -1.6, .45, 3.6, .7, .3)
                b(n, "bone", -1.4, -1.5, .6, 2.8, .4, .3)
            b(n, "void", -2.8, 2.6, -1, 5.6, 1.4, 1.8)
            b(n, "glow_v", -2.8 if s < 0 else 2.2, -1.8, -.4, .6, 4, .8)
    else:
        for n in ("mask_r", "mask_l"):
            b(n, "void_d", -.4, -1.4, -.6, .8, 2.8, 1.6)

    p("arm", "void_d", -1.6, -6.6, -1.7, 3.2, 7.8, 3.4)
    p("arm", "night", -1.9, -4.4, -2, 3.8, 3, 4)
    p("fore", "void_d", -1.4, -6.4, -1.4, 2.8, 7, 2.8)
    p("fore", "night", -1.8, -5, -1.8, 3.6, 4, 3.6)
    p("fore", "moon", -.5, -4.6, 1.5, 1, 3.4, .7)
    p("fore", "plum", -2, -1.6, -3, 4, 2.4, 5)
    p("fore", "plum", -1.2, -4.4, -3.4, 2.4, 3.4, 1.4)
    p("fore", "black", -1.3, -7.6, -1.4, 2.6, 2, 2.8)
    # a dagger points ahead (+z), its edge down; crescent of three pieces
    p("dagger", "leather", -.6, -.6, -2.4, 1.2, 1.2, 4)
    p("dagger", "gold", -1.4, -1.2, 1.4, 2.8, 2.4, .9)
    p("dagger", "star", -.7, -.7, -3.4, 1.4, 1.4, 1.2)
    p("dagger", "moon", -.4, -1.2, 2.2, .8, 2.2, 5)
    p("dagger", "moon", -.38, -.7, 6.6, .76, 2, 4.4, ("x", -22.5))
    p("dagger", "moon", -.35, 1.2, 10, .7, 1.4, 3.6, ("x", -22.5))
    p("dagger", "star", -.5, -1.6, 2.4, 1, .6, 4.8)
    if fury:
        p("dagger", "glow_v", -.3, -2.6, 3, .6, 1.2, 7)

    # the cloak: two side strips and a long tail coat, all torn
    p("cloak", "void", -2.6, -9.6, -1, 5.6, 10, 1.1)
    p("cloak", "plum", -2.2, -9, .02, 4.8, 9, .3)
    p("tatter", "void", -2.4, -5.4, -.9, 2.2, 6, 1)
    p("tatter", "void", .2, -7.4, -.95, 2.4, 8, 1)
    p("tatter", "star", .8, -8.2, -.8, 1, 1, .7)
    b("cape", "void", -4, -10.4, -1.2, 8, 11, 1.2)
    b("cape", "plum", -3.4, -10, -.1, 6.8, 9.6, .3)
    b("cape", "moon", -2, -7, -1.5, 4, 1, .4)
    b("cape", "moon", -2.6, -6.2, -1.5, 1, 3.4, .4)
    b("cape", "moon", -2, -3, -1.5, 3, .9, .4)
    b("cape", "star", .2, -5.4, -1.5, 1.2, 1.2, .4, ("z", 45))
    for x, w, h in ((-4, 2.4, 6), (-1.4, 2.6, 8.4), (1.4, 2.4, 5.4)):
        b("cape2", "void", x, -h, -1.1, w, h + .6, 1.1)
        b("cape2", "star", x + w / 2 - .4, -h - .8, -.9, .8, .9, .7)

    # smoke where the legs should be
    b("tail1", "void_d", -2.8, -5, -2.4, 5.6, 5.8, 4.8)
    m("tail1", "void", 1.8, -6.4, -1.6, 1.8, 6, 3)
    b("tail2", "void_d", -2, -4.8, -1.8, 4, 5.2, 3.6)
    m("tail2", "glow_v", 1.8, -3.4, -.6, .8, 2.6, 1.2)
    b("tail3", "void", -1.2, -4.4, -1.1, 2.4, 4.8, 2.2)
    b("tail3", "glow_v", -.6, -6.4, -.6, 1.2, 2.4, 1.2)
    return k
