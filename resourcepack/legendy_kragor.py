"""Kragor, the Living Volcano, with bones (see legendy_rigs.py): a giant of basalt bent under the crater on his back,
arms that nearly reach the floor and a furnace in his chest.

As the Open Core (phase II) the crust falls off his fire: chest, fists and crater burn.
"""

OPEN = {"basalt_d": "basalt", "iron_d": "obsid"}


def draw(rig, fury):
    k = rig(2.45)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = OPEN
    k.bone("hips", None, 0, 12.6, 0)
    k.bone("spine", "hips", 0, 1.6, 0)
    k.bone("chest", "spine", 0, 5, .4)
    k.bone("head", "chest", 0, 5.4, 6)
    k.bone("jaw", "head", 0, 1, 1)
    k.bone("cone", "chest", 0, 6.6, -4.4)
    k.pair("arm", "chest", 9.4, 4.4, .6)
    k.pair("fore", "arm", 1, -9, 0)
    k.pair("fist", "fore", 0, -8, 0)
    k.pair("thigh", "hips", 4.6, -.8, 0)
    k.pair("shin", "thigh", .3, -5.2, 0)
    k.pair("foot", "shin", 0, -4.2, 0)

    b("hips", "basalt_d", -6, -3, -4.4, 12, 5, 8.8)
    b("hips", "basalt", -6.8, -.4, -5, 13.6, 2.4, 10)
    b("hips", "magma", -3, -2.4, 4.2, 6, .8, .5)
    b("hips", "basalt", -2.6, -5.4, 3.4, 5.2, 5, 1.8)
    m("hips", "obsid", 5, -3.6, -2.6, 2.4, 3.6, 5.2)
    b("spine", "magma", -5, -1, -3.8, 10, 6.4, 7.6)
    b("spine", "basalt", -5.8, 0, -4.4, 11.6, 1.8, 8.8)
    b("spine", "basalt_d", -6.4, 2.6, -4.8, 12.8, 2, 9.4)

    # chest: slabs that do not quite meet, the furnace between them
    b("chest", "magma", -7.4, -.6, -5, 14.8, 9, 10)
    m("chest", "basalt", 2.6, -1.2, -5.4, 6.4, 5.6, 11.4)
    m("chest", "basalt", 1.8, 4.8, -6, 7.8, 4.4, 11.8)
    b("chest", "basalt_d", -6, 7.6, -6.6, 12, 2.4, 11)
    b("chest", "fire", -2.2, -.4, 4.4, 4.4, 4.8, .9)
    b("chest", "eye", -1.2, .6, 5.1, 2.4, 2.8, .4)
    for y in (.2, 2.2, 4):
        b("chest", "iron_d" if not fury else "obsid", -3, y, 5.3, 6, .7, .8)
    m("chest", "obsid", 5, 8.8, 1, 1.8, 3, 1.8, ("z", -22.5))
    m("chest", "obsid", 7.2, 8, -3, 1.6, 2.6, 1.6, ("z", -22.5))
    for x, y, h in ((4.4, 1, 3), (6, 5.4, 3.4)):
        m("chest", "magma", x, y, 5.85, .7, h, .4, ("z", 22.5))

    # head: low, all brow and jaw, horns bent forward
    b("head", "basalt", -4, .4, -3, 8, 5.6, 7)
    b("head", "basalt_d", -4.6, 4.2, -2.6, 9.2, 2.4, 7.8)
    m("head", "black", .7, 2.4, 3.8, 3, 1.8, .5)
    m("head", "eye", 1.2, 2.7, 4.1, 2, 1, .4)
    m("head", "basalt_d", .3, 3.8, 3.6, 4, 1.3, 1.8, ("z", 22.5))
    b("head", "basalt", -1.2, 1.4, 3.8, 2.4, 1.6, 1.2)
    b("head", "magma", -3, .2, 0, 6, .7, 4.2)
    for x in (-2.6, -.6, 1.4):
        b("head", "obsid", x, -.6, 3.4, 1.2, 1.4, .8)
    m("head", "obsid", 4, 4, -1.4, 2.4, 2.6, 2.6)
    m("head", "obsid", 5.8, 4.8, -.8, 2, 3.4, 2.2)
    m("head", "obsid", 6, 7.4, .6, 1.6, 2.4, 2)
    m("head", "obsid", 5.8, 8.8, 2.2, 1.2, 1.4, 2.4)
    b("head", "fire", -.6, 6.4, -1.6, 1.2, 1.8, 4)
    b("jaw", "basalt_d", -4.2, -3, -1.6, 8.4, 3, 5.6)
    b("jaw", "basalt", -3.2, -4, -.4, 6.4, 1.6, 3.8)
    b("jaw", "magma", -3.2, -.3, -1, 6.4, .5, 4.6)
    m("jaw", "obsid", 2.6, -.8, 2.8, 1.4, 3.4, 1.3)
    m("jaw", "obsid", .7, -.4, 3, 1, 1.4, .8)

    # the volcano: rings of rock, lava running down between them, a lake in the crater
    for i, (r, y, h) in enumerate(((8, -3, 3.4), (6.8, .2, 3), (5.6, 3, 2.8), (4.4, 5.6, 2.6))):
        b("cone", ("basalt", "basalt_d")[i % 2], -r, y, -r * .8 - 1, r * 2, h, r * 1.6)
        b("cone", "magma", -r + .8, y + h - .4, -r * .8 - .2, r * 2 - 1.6, .7, r * 1.6 - 1.6)
    b("cone", "fire", -2.8, 7.8, -4, 5.6, .8, 5.6)
    for x, z in ((-4.2, -4.2), (2.4, -4.4), (-4, 1), (2.6, .8), (-.8, -4.8), (-.8, 1.6)):
        b("cone", "obsid", x, 7.6, z, 1.7, 1.8 + (x > 0), 1.7)
    # lava finds its way down, tier by tier
    for i, (r, y, h) in enumerate(((8, -3, 3.4), (6.8, .2, 3), (5.6, 3, 2.8), (4.4, 5.6, 2.6))):
        for x, first in ((-3.4, 0), (1.6, 1)):
            if i >= first:
                b("cone", "fire", x + i * .3, y, r * .8 - 1, 1.3, h + .3, .5)
                b("cone", "fire", x + .6 - i * .2, y, -r * .8 - 1.5, 1.3, h + .3, .5)
    if fury:
        for x, z, h in ((-2, -3, 6), (-.6, -1.6, 9), (1, -2.8, 7), (.2, -4, 5)):
            b("cone", "fire", x, 8.2, z, 1.3, h, 1.3)
            b("cone", "eye", x + .3, 8.2 + h, z + .3, .7, 1.4, .7)

    # arms: boulders on boulders, forearms wider than his thighs
    p("arm", "basalt", -2.6, -8.6, -2.8, 6, 10, 5.8)
    p("arm", "basalt_d", -3, -2, -4.4, 8.4, 5.4, 9)
    p("arm", "magma", -2.6, -2.8, -4, 7.4, .9, 8)
    p("arm", "obsid", 1.6, 3, -2, 2, 3.4, 2, ("z", -22.5))
    p("arm", "obsid", 3.4, 2, .8, 1.6, 2.4, 1.6, ("z", -45))
    p("fore", "magma", -2.4, -7.6, -2.4, 5.4, 8.6, 5)
    p("fore", "basalt", -3.6, -6.8, -3.8, 8, 5.4, 7.8)
    p("fore", "basalt_d", -3, -1.8, -3.2, 6.8, 2, 6.4)
    p("fore", "obsid", 3.8, -5.6, -1.4, 1.8, 2, 2.6)
    p("fist", "basalt_d", -4.2, -4.8, -4.2, 8.8, 5.4, 8.6)
    p("fist", "magma" if fury else "basalt", -3.8, -5.4, -3.8, 8, 2, 7.8)
    for i in range(3):
        p("fist", "basalt", -4 + i * 2.9, -4.6, 3.6, 2.5, 3.8, 2)
        p("fist", "obsid", -3.7 + i * 2.9, -1.6, 4.6, 1.9, 1.4, 1.6)
    p("fist", "basalt", -5.4, -3.6, 0, 1.8, 3.4, 3.4)
    p("fist", "magma", 4.5, -3.6, -2.6, .4, .8, 5)

    p("thigh", "basalt", -3.2, -5.4, -3.4, 6.6, 7, 6.8)
    p("thigh", "magma", -2.8, -5.8, -3, 5.8, 1, 6)
    p("shin", "basalt_d", -3, -4.4, -3, 6, 5, 6)
    p("shin", "obsid", -1.4, -1.6, 2.6, 2.8, 2.8, 1.4)
    p("foot", "basalt", -3.8, -2.6, -3.6, 7.6, 3, 9)
    for i in range(3):
        p("foot", "obsid", -3.4 + i * 2.5, -2.6, 5, 1.9, 1.9, 1.8)
    p("foot", "magma", -3.9, -1, -2, 7.8, .6, 4)
    return k
