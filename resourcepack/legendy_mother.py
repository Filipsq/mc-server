"""The Mother of Spores, with bones (see legendy_rigs.py): a toadstool the size of a house on roots that walk, a cap of
two parts that wobbles behind her, a veil of gills and arms like vines that end in toadstools.

As the Bloom of Plague (phase II) the cap turns violet and everything on it glows.
"""

PLAGUE = {"cap": "cap_v", "gill": "plum", "stalk_d": "void", "moss": "moss_d"}


def draw(rig, fury):
    k = rig(1.95)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = PLAGUE
    k.bone("hips", None, 0, 9, 0)
    k.bone("spine", "hips", 0, 3, 0)
    k.bone("head", "spine", 0, 8.6, .4)
    k.bone("jaw", "head", 0, 1.8, 3.6)
    k.bone("cap", "head", 0, 8.4, -.4)
    k.bone("cap2", "cap", 0, 5.4, 0)
    k.bone("veil", "head", 0, 1, 0)
    k.pair("arm", "spine", 6, 6.6, 0)
    k.pair("fore", "arm", 0, -8, 0)
    k.pair("hand", "fore", 0, -7.6, 0)
    k.pair("thigh", "hips", 4, -1, 0)
    k.pair("shin", "thigh", 0, -4.6, 0)
    k.pair("foot", "shin", 0, -4, 0)
    lime = "spore"

    # hips: the bulb she grew from, a skirt of roots and moss
    b("hips", "stalk", -6.4, -3, -5.8, 12.8, 5.6, 11.6)
    b("hips", "stalk_d", -7.2, -2.4, -4, 14.4, 3.6, 8)
    b("hips", "stalk_d", -4.6, -2.4, -6.6, 9.2, 3.6, 13.2)
    b("hips", "moss", -6.6, 1.6, -6, 13.2, 1.8, 12)
    for i, (x, z, h) in enumerate(((-6.4, 4.6, 5), (-3.6, 6, 4), (-.6, 6.4, 5.4), (2.6, 6, 3.8), (5.2, 4.4, 5.2),
                                   (-6.6, -5.4, 4.6), (-2.6, -6.6, 5.4), (1.8, -6.6, 4.4), (5.2, -5.6, 5))):
        b("hips", ("bark", "stalk_d")[i % 2], x, -2 - h, z, 1.6, h + 1.4, 1.6)
        b("hips", "bark", x + (x > 0) * .4, -2.8 - h, z + (z > 0) * .5, 1.1, 1.6, 1.1)
    for x, z in ((-7.6, 1), (6.4, -1.6)):
        b("hips", "stalk", x + .3, .6, z, .9, 2.4, .9)
        b("hips", "cap", x - .6, 2.6, z - .9, 2.7, 1.3, 2.7)

    # stalk: slightly narrower than the bulb, warts of light
    b("spine", "stalk", -4.8, -.6, -4.4, 9.6, 9.8, 8.8)
    b("spine", "stalk", -5.2, 4.6, -4.8, 10.4, 3.4, 9.6)
    b("spine", "gill", -5.8, 6.8, -5.4, 11.6, 1.2, 10.8)
    for i in range(7):
        x = -5.6 + i * 1.65
        b("spine", "gill", x, 4.8 - (i * 3) % 4 * .5, 5, 1.2, 2.4 + (i * 3) % 4 * .5, .6)
        b("spine", "gill", x, 4.8 - (i * 2) % 3 * .6, -5.6, 1.2, 2.4 + (i * 2) % 3 * .6, .6)
    for x, y, w in ((-2.8, 1, 1.4), (1.4, 2.6, 1.8), (-.4, .2, 1), (2.8, .4, 1.1)):
        b("spine", lime, x, y, 4.3, w, w, .5)
    b("spine", "bark", -5, -.8, -4.6, 10, 1, 9.2)

    # head: a motherly, sleepy and quite wrong face
    b("head", "stalk", -4.6, 0, -4, 9.2, 7.8, 8)
    b("head", "stalk", -3.8, 1.4, 3.6, 7.6, 5.6, 1)
    b("head", "stalk_d", -5, 5.8, -4.4, 10, 2, 9)
    m("head", "black", .9, 3.4, 4.3, 2.6, 2.4, .5)
    m("head", lime, 1.4, 3.6, 4.6, 1.6, 1.5, .4)
    m("head", "black", 1.9, 3.7, 4.85, .6, 1.2, .3)
    m("head", "stalk_d", .6, 5.4, 4.4, 3.4, .9, .9, ("z", -22.5))
    m("head", "gill", 3, 2.2, 4.4, 1, .8, .3)
    b("head", "mouth", -2, 1.2, 4, 4, 1.2, .9)
    for x in (-1.6, -.4, .8):
        b("head", "bone", x, 1.8, 4.7, .8, .8, .4)
    b("jaw", "stalk", -2.6, -1.8, -1, 5.2, 1.8, 2.4)
    b("jaw", "mouth", -2, -.4, -.6, 4, .5, 1.6)
    for x in (-1.9, -.9, .2, 1.2):
        b("jaw", "bone", x, -.2, .8, .7, .9, .5)
    # the veil: a collar of gills around her neck
    for w, d, y in ((13.4, 9.6, 0), (9.8, 13, -.05)):
        b("veil", "gill", -w / 2, y, -d / 2, w, 1.1, d)
    for i in range(6):
        b("veil", "gill", -5.6 + i * 1.95, -1.6 - (i % 2) * .7, 5.9, 1.4, 1.9, .5)
        b("veil", "gill", -5.6 + i * 1.95, -1.6 - (i % 2) * .7, -6.4, 1.4, 1.9, .5)
        m("veil", "gill", 6.1, -1.6 - (i % 2) * .7, -4.6 + i * 1.6, .5, 1.9, 1.2)

    # the cap: gills below, warts above, spores hanging from the rim
    b("cap", "gill", -11.6, -.8, -11.6, 23.2, 1.2, 23.2)
    for i in range(6):
        b("cap", "stalk_d", -11 + i * 4.1, -1.3, -11, .7, .6, 22)
        b("cap", "stalk_d", -11, -1.25, -11 + i * 4.1, 22, .5, .7)
    b("cap", "cap", -13, .2, -10.4, 26, 3, 20.8)
    b("cap", "cap", -10.4, .2, -13, 20.8, 3, 26)
    b("cap", "cap", -11.4, 2.8, -11.4, 22.8, 2.8, 22.8)
    for x, z in ((-8, 12.4), (3.6, 12.6), (-12.8, 2), (12.2, -5), (12.3, 5.4), (-1, -13.2), (7, -13.2)):
        b("cap", "stalk", x, .8, z, 2.6 if abs(z) > 12 else .8, 1.8, .8 if abs(z) > 12 else 2.6)
    for i in range(7):
        h = 2.2 + (i * 5) % 4 * .8
        for z in (10.6, -11.4):
            if z > 0 and 2 <= i <= 4:
                continue  # nothing hangs before her face
            b("cap", "moss", -9.6 + i * 3, -1 - h, z, .6, h, .6)
            b("cap", lime, -9.9 + i * 3, -2 - h, z - .3, 1.2, 1.2, 1.2)
    b("cap2", "cap", -8.8, -.4, -8.8, 17.6, 3.2, 17.6)
    b("cap2", "cap", -6, 2.6, -6, 12, 2.4, 12)
    b("cap2", "cap", -3, 4.8, -3, 6, 1.6, 6)
    for x, y, z, w in ((-6.8, 2.4, 3.6, 2.8), (4, 2.4, -6.4, 2.6), (3.2, 4.6, 2.4, 2.2), (-4.6, 4.6, -4, 2), (-.8, 6, -.6, 2)):
        b("cap2", "stalk", x, y, z, w, .9, w)
    # daughters on top
    for x, z, h, r in ((-4.6, 1.4, 3, 1.8), (2.4, -3, 4, 2.2), (.6, 3.6, 2.2, 1.4)):
        b("cap2", "stalk", x - .6, 4, z - .6, 1.2, h + 1, 1.2)
        b("cap2", "cap_b" if not fury else "cap", x - r, 4.6 + h, z - r, r * 2, 1.3, r * 2)
        b("cap2", "cap_b" if not fury else "cap", x - r * .6, 5.8 + h, z - r * .6, r * 1.2, .9, r * 1.2)
    if fury:
        for i in range(5):
            b("cap2", lime, -3.6 + i * 1.6, 5.4 + (i * 3) % 3, -1.4 + (i * 7) % 4, .8, 3 + (i * 5) % 3, .8)
        m("spine", lime, 3.4, 1.4, 4.5, .6, 4, .3, ("z", 22.5))
        b("spine", lime, -.4, 3.4, 4.4, .7, 3, .4)

    # arms: braided vines, fists that are toadstools themselves
    p("arm", "stalk", -1.8, -8.4, -1.8, 3.6, 9.8, 3.6)
    p("arm", "bark", 1.2, -7, -2.2, 1.2, 7, 1.4)
    p("arm", "moss", -2.2, -1.4, -2.2, 4.4, 2.8, 4.4)
    p("arm", "cap", 1.2, -.6, -2, 2.8, 1.4, 4)
    p("fore", "stalk_d", -1.6, -8, -1.6, 3.2, 8.6, 3.2)
    p("fore", "bark", -2.1, -6.4, -.4, 1.2, 6, 1.5)
    p("fore", "bark", -1.9, -7.4, -1.9, 3.8, 1.2, 3.8)
    p("fore", lime, 1.4, -4.4, .2, .6, 1.4, 1.2)
    p("hand", "gill", -3, -1.8, -3, 6, 1, 6)
    p("hand", "cap", -3.6, -4.2, -3.6, 7.2, 2.6, 7.2)
    p("hand", "cap", -2.6, -5.8, -2.6, 5.2, 1.8, 5.2)
    for x, z in ((-3, 2.9), (.8, 3.1), (3.1, -1)):
        p("hand", "stalk", x, -3.6, z, 1.5 if z > 2 else .8, 1.4, .8 if z > 2 else 1.5)
    p("hand", "stalk", -1, -6.4, -.6, 1.8, .8, 1.8)

    # legs: knots of root
    p("thigh", "stalk_d", -2.4, -4.8, -2.4, 4.8, 6, 4.8)
    p("shin", "stalk_d", -2, -4.2, -2, 4, 5, 4)
    p("shin", "bark", -2.4, -3.2, -2.4, 4.8, 1.4, 4.8)
    p("foot", "bark", -2.8, -3, -2.4, 5.6, 3, 6.4)
    for i in range(3):
        p("foot", "bark", -2.8 + i * 2.1, -3, 3.4, 1.5, 1.7, 3)
    p("foot", "bark", 2.4, -3, -1.6, 2.4, 1.5, 1.6)
    p("foot", "moss", -2.4, -.6, -2, 4.8, .9, 4.4)
    return k
