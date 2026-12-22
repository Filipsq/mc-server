"""The Crowned Crab of the reef, with bones (see legendy_rigs.py): six legs that stand out to the sides, two arms with
pincers that open, eyes on stalks and the crown of a drowned king. A garden of coral grows on the shell.

Arms run forward (+z) from the joint, so a turn to the outside opens them. As the Emperor of the Deep (phase II) the
shell goes dark blue and the coral glows.
"""

DEEP = {"shell": "deep", "shell_d": "deep_d", "coral": "aqua", "fin": "aqua"}


def draw(rig, fury):
    k = rig(2.4)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = DEEP
    k.bone("hips", None, 0, 11.4, 0)
    k.bone("crown", "hips", 0, 7.4, -1)
    k.pair("eye", "hips", 3.4, 4.6, 7)
    k.pair("jaw", "hips", 1.6, -1.6, 8)
    k.pair("arm", "hips", 9, .2, 5.4)
    k.pair("fore", "arm", 0, 0, 8)
    k.pair("claw", "fore", 0, 0, 7.4)
    k.pair("pincer", "claw", 0, 2.6, 3)
    for name, x, z in (("thigh", 9.4, -5.6), ("mid", 10.6, -1.6), ("upper", 10.4, 2.4)):
        k.pair(name, "hips", x, -1.6, z)
    for name, low, end in (("thigh", "shin", "foot"), ("mid", "midshin", "midfoot"), ("upper", "lower", "paw")):
        k.pair(low, name, 0, -9, 0)
        k.pair(end, low, 0, -10.6, 0)

    # the shell: three broad layers over a pale belly, a rim of knobs, plates with a groove between them
    b("hips", "pearl", -9, -4.4, -6.6, 18, 2.4, 14)
    b("hips", "shell_d", -11.4, -2.4, -8, 22.8, 4, 16)
    b("hips", "shell", -12.4, 1, -8.6, 24.8, 3.4, 16.6)
    b("hips", "shell", -10.8, 4.2, -7.6, 21.6, 2.4, 14.4)
    b("hips", "shell_d", -8, 6.4, -6, 16, 1.4, 11)
    m("hips", "shell", 1, 6, 3.4, 5.4, 1.4, 3.6)
    for i in range(6):
        m("hips", "pearl", 1.2 + i * 1.9, 3.4, 7.6 - (i > 3) * .5, 1.3, 1.5, 1.1)
    for i, z in enumerate((-7, -3.6, -.2, 3.2)):
        m("hips", "shell_d", 11.9, 1.6, z, 1.6, 2.2, 2.4)
        m("hips", "bone", 13.2, 2.2, z + .6, 1.2, 1, 1.2)
    for x in (-6, -3, 0, 3, 6):
        b("hips", "shell_d", x - 1.1, 4.6, -9.2, 2.2, 1.6, 2)
    # face: a dark slit, plates of the mouth
    b("hips", "mouth", -4, -1.6, 7.6, 8, 3, .9)
    b("hips", "shell_d", -5.4, 1.2, 7.4, 10.8, 1.4, 1.8)
    m("hips", "shell_d", 4, -2.4, 7, 2.2, 3.8, 1.8)
    # corals: a table coral, branches, a brain, an anemone
    for s, x, z, h in ((1, 6.6, -3, 5), (-1, 7.6, -4.4, 3.6), (1, 8.4, 1.6, 2.6), (-1, 5.8, .6, 4.4)):
        b("hips", "coral", s * x - .8, 6, z - .8, 1.6, h, 1.6)
        b("hips", "coral", s * x - 2.4, 6 + h * .5, z - .6, 1.8, 1.2, 1.2)
        b("hips", "coral", s * x - 2.6, 6.4 + h * .5, z - .5, 1.1, h * .5, 1.1)
        b("hips", "coral", s * x + .7, 6 + h * .35, z - .5, 1.6, 1.1, 1.1)
        b("hips", "coral", s * x + 1.4, 6.4 + h * .35, z - .5, 1, h * .45, 1)
        b("hips", "pearl", s * x - .6, 6 + h, z - .6, 1.2, .6, 1.2)
    b("hips", "fin", -10.6, 6.4, 2.2, 3.4, 2.2, 3.4)
    b("hips", "reef", 7.4, 6.4, -7.2, 3, 2.6, 3)
    for i in range(4):
        b("hips", "kelp", -9.4 + i * 1, 6.4, -6.8 + (i % 2), .7, 3.6 + (i * 3) % 4, .7)
    m("hips", "aqua", 9.4, 2.2, 8.02, 2, .9, .3)

    # crown: gold crusted with shells, one point broken off
    b("crown", "gold", -4.6, 0, -4.6, 9.2, 2, 9.2)
    b("crown", "cloth", -3.8, 1.4, -3.8, 7.6, 1.8, 7.6)
    b("crown", "gold", -5, -.4, -5, 10, .9, 10)
    b("crown", "gold", -5, 1.6, -5, 10, .8, 10)
    for i, (x, h) in enumerate(((-4.8, 3.6), (-2.2, 2.4), (-1, 5.4), (1.2, 2.4), (3, 1.4))):
        b("crown", "gold", x, 2.2, 3.4, 1.8 + (i == 2) * .4, h, 1.4)
        b("crown", "gold", x, 2.2, -4.8, 1.8, h * .8 + .6, 1.4)
    for z in (-2.4, .6):
        m("crown", "gold", 3.4, 2.2, z, 1.4, 3.2, 1.8)
    b("crown", "aqua", -.9, 6, 3.5, 1.8, 1.8, 1.2)
    b("crown", "aqua", -1.2, .2, 4.9, 2.4, 1.6, .6)
    m("crown", "ruby", 2.6, .4, 4.9, 1.4, 1.2, .5)
    b("crown", "pearl", 2.8, 3, 3.2, 2, 1.4, 1.8)
    b("crown", "kelp", -4.9, -2.4, 2.4, 1, 4, 1)
    if fury:
        for x, h in ((-4.4, 5), (-.6, 8), (3.6, 4)):
            b("crown", "aqua", x, 3, 3.7, 1.2, h, .9)
            b("crown", "aqua", x, 3, -4.4, 1.2, h * .8, .9)
        for x, y, w in ((-9, 3, 4), (4.6, 2.4, 5), (-3, 5, 3)):
            b("hips", "aqua", x, y, 8.05, w, .5, .3, ("z", 22.5))

    # eyes on stalks, lids on top
    p("eye", "shell_d", -.8, 0, -.8, 1.6, 5.4, 1.6)
    p("eye", "shell", -1, 1.6, -1, 2, 1.2, 2)
    p("eye", "pearl", -1.8, 5, -1.7, 3.6, 3.4, 3.4)
    p("eye", "black", -.9, 5.4, 1.5, 1.8, 2.4, .5)
    p("eye", "aqua" if not fury else "ruby", -.5, 6.6, 1.8, .9, .9, .35)
    p("eye", "shell_d", -2, 7.6, -1.9, 4, 1.4, 4)
    p("jaw", "shell", -1.4, -2.8, -.6, 2.6, 3.8, 1.6)
    p("jaw", "bone", -1, -3.6, 0, 1, 1.2, .9)
    p("jaw", "pearl", .2, -1.6, .8, .8, 2.2, .5)

    # arms: a knuckle, a forearm with spikes, a claw as big as a door
    p("arm", "shell_d", -2, -2, -1.4, 4, 4, 9.8)
    p("arm", "shell", -2.4, .2, 1, 4.8, 2.4, 6)
    p("fore", "shell_d", -2.3, -2.3, -1, 4.6, 4.6, 8.8)
    p("fore", "shell", -2.8, -.4, 1, 5.6, 3.2, 6)
    for i in range(2):
        p("fore", "bone", 2.4, .4, 1.6 + i * 2.6, 1.6, 1.2, 1.2)
        p("fore", "bone", -.6, 2.6, 1.6 + i * 2.6, 1.2, 1.4, 1.2)
    p("claw", "shell_d", -3, -3.2, -1, 6, 6, 5)
    p("claw", "shell", -4, -4.4, 1.6, 8, 5.6, 8.4)
    p("claw", "shell", -3.2, -4.2, 9.6, 6.4, 4, 5.6)
    p("claw", "shell_d", -2.2, -3.8, 14.8, 4.4, 2.8, 3.4)
    p("claw", "pearl", -3.4, -5, 2.6, 6.8, 1, 10)
    p("claw", "bone", -1.2, -3.2, 17.6, 2.4, 1.8, 2)
    for i in range(3):
        p("claw", "bone", -2.2, -.6, 8.4 + i * 2.6, 1.4, 1.5, 1.4)
        p("claw", "bone", .8, -.6, 9.4 + i * 2.4, 1.3, 1.3, 1.3)
    p("claw", "coral", 3.6, -1, 3, 1.4, 3, 1.4)
    p("claw", "coral", 3.4, .6, 5.6, 1.1, 2, 1.1)
    p("pincer", "shell", -3.6, -1.4, -1.6, 7.2, 4.4, 9)
    p("pincer", "shell", -2.8, -1.2, 7, 5.6, 3.4, 5)
    p("pincer", "shell_d", -2, -1.2, 11.6, 4, 2.4, 3)
    p("pincer", "bone", -1, -2, 13.6, 2, 2.4, 1.8)
    p("pincer", "shell_d", -2.6, 2.6, 0, 5.2, 1.2, 6.4)
    for i in range(3):
        p("pincer", "bone", -1.4 + (i % 2) * 1.6, -2.4, 4.6 + i * 2.8, 1.3, 1.4, 1.3)
    if fury:
        p("claw", "aqua", -4.2, -2.4, 3, 8.4, .7, 5)
        p("pincer", "aqua", -3.8, .4, 1, 7.6, .7, 4.4)

    # legs: a thick upper link, a blade of a lower one
    for upper, lower, foot in (("thigh", "shin", "foot"), ("mid", "midshin", "midfoot"), ("upper", "lower", "paw")):
        p(upper, "shell_d", -1.7, -9.4, -1.6, 3.4, 10.6, 3.2)
        p(upper, "shell", -2.1, -8, -2, 4.2, 6.4, 4)
        p(upper, "bone", -.6, -9.2, 1.4, 1.2, 1.2, 1.4)
        p(lower, "shell_d", -1.5, -4.6, -1.4, 3, 5.6, 2.8)
        p(lower, "shell", -1.2, -8.4, -1.1, 2.4, 5, 2.2)
        p(lower, "fin", -.3, -7, -2.4, .6, 5, 1.4)
        p(foot, "bone", -.8, -1, -.8, 1.6, 4, 1.6)
        p(foot, "bone", -.5, -1.6, -.5, 1, 1, 1)
    return k
