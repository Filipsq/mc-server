"""The Geode Guardian of the caverns, with bones (see legendy_rigs.py): no legs and no joints, only rocks that a
crystal holds in the air. A split geode for a chest with the heart turning inside, fists that float beside it and six
shards that circle around.

As the Prism of the Void (phase II) the rock goes dark, and the crystals burn violet.
"""
import math

VOID = {"rock": "rock_d", "rock_d": "void_d", "ame": "glow_a", "prism": "glow_v"}


def draw(rig, fury):
    k = rig(2.2)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = VOID
    k.bone("hips", None, 0, 20, 0)
    k.bone("waist", "hips", 0, -6.6, 0)
    k.bone("root", "waist", 0, -5.6, 0)
    k.bone("head", "hips", 0, 11, 2.4)
    k.bone("jaw", "head", 0, .4, 1)
    k.bone("heart", "hips", 0, 2, 3.4)
    k.pair("arm", "hips", 11.6, 6.4, 0)
    k.pair("fore", "arm", 1.6, -8.4, 1)
    k.pair("fist", "fore", 0, -7.6, .4)
    k.pair("finger", "fist", 0, -4.4, 3.4)
    k.bone("orbit", "hips", 0, 1, 0)
    for i in range(6):
        a = i * math.pi / 3
        k.bone("shard%d" % (i + 1), "orbit", round(18.5 * math.sin(a), 2), (i % 2) * 5 - 2, round(18.5 * math.cos(a), 2))

    # chest: a hollow stone; the front is broken open and lined with crystals
    b("hips", "rock", -8, -5, -7, 16, 13.4, 6)
    m("hips", "rock", 5.6, -4.4, -4.6, 5, 12.4, 9.8)
    b("hips", "rock", -7, 7, -6, 14, 3, 11.4)
    b("hips", "rock_d", -6.6, -6.4, -5.6, 13.2, 3, 10.4)
    m("hips", "rock_d", 8, -2, -5.6, 3.4, 9, 6)
    b("hips", "rock_d", -6, -3, -8.4, 12, 9, 2.4)
    m("hips", "rock_d", 3, 8.6, -5, 5, 2.2, 7)
    m("hips", "ame_d", 5, -3.6, -1.6, 1, 10.8, 6)
    b("hips", "ame_d", -5.2, -3.4, -1.8, 10.4, 10.6, 1)
    b("hips", "ame_d", -5, 6.2, -1, 10, 1, 6)
    b("hips", "ame_d", -5, -4, -1, 10, 1, 5.4)
    for x, y, h, a in ((3.4, -3.4, 4, 22.5), (4, .4, 3.4, 45), (3.6, 3.6, 3.4, 45), (1.6, 4, 3, 0)):
        m("hips", "ame", x, y, 1.4, 1.5, h, 1.5, ("z", a))
        m("hips", "prism", x + .8, y - .8, 3.6, 1, h * .7, 1, ("z", a))
    m("hips", "gold", 5, -4.6, 5, 1, 12.6, .6)
    # crystals breaking through the back and the shoulders
    for x, y, z, w, h, a in ((3, 7, -5, 2.6, 9, -22.5), (6.4, 7, -3.4, 2, 6.4, -45), (6, 8, 1, 1.6, 4, -22.5)):
        m("hips", "ame", x, y, z, w, h, w, ("z", a))
        m("hips", "prism", x + w * .25, y + h, z + w * .25, w * .5, 1.8, w * .5, ("z", a, (x + w / 2, y + h / 2, z + w / 2)))
    b("hips", "ame", -1.6, 8, -5.4, 3.2, 8.4, 3.2, ("x", -22.5))
    b("hips", "prism", -.8, 9, -8.4, 1.8, 8.4, 1.8, ("x", -22.5))
    for y in (-1, 3):
        m("hips", "ame", 1.4, y, -10.6, 2, 2, 3.4, ("y", 22.5))
        m("hips", "glow_a", 11.35, y + 1, -1.8, .3, 1, 4)

    # waist and the point below: rocks hanging under the chest
    b("waist", "rock", -5, -3, -4.4, 10, 4.6, 8.8)
    b("waist", "rock_d", -4, -4, -3.6, 8, 1.6, 7.2)
    b("waist", "ame", -3.4, 1.4, -3, 6.8, 1.6, 6)
    m("waist", "ame", 4, -3, 0, 1.4, 4, 1.4, ("z", -45))
    b("waist", "glow_a", -2, -2, 4.42, 4, .9, .3)
    b("root", "rock", -3, -2.4, -3, 6, 3.6, 6)
    b("root", "rock_d", -2, -5, -2, 4, 3, 4)
    b("root", "ame", -1.2, -8.6, -1.2, 2.4, 4, 2.4)
    b("root", "prism", -.6, -10.4, -.6, 1.2, 2.2, 1.2)

    # head: a block with a slit of light, a crown of crystals
    b("head", "rock", -4.2, 0, -3.6, 8.4, 7, 7.6)
    b("head", "rock_d", -4.8, 4.4, -3, 9.6, 2.2, 7.8)
    b("head", "black", -3.4, 2.4, 3.7, 6.8, 1.9, .6)
    m("head", "glow_a", 1, 2.7, 4.05, 2, 1.2, .4)
    b("head", "glow_a", -.5, 3, 4.05, 1, .6, .4)
    b("head", "rock_d", -.8, .4, 3.8, 1.6, 2, 1)
    m("head", "rock_d", 3.8, .2, -2, 1.6, 4, 4.4)
    for x, z, h, a in ((0, .6, 5.4, 0), (2, 0, 4.4, -22.5), (3.4, -1, 3.4, -45)):
        (m if x else b)("head", "ame", x - (0 if x else .9), 6.2, z, 1.8, h, 1.8, ("z", a))
        (m if x else b)("head", "prism", x + .4 - (0 if x else .9), 6.2 + h, z + .4, 1, 1.4, 1, ("z", a, (x + .9 - (0 if x else .9), 6.2 + h / 2, z + .9)))
    b("jaw", "rock_d", -3.8, -3, -2, 7.6, 3, 4.6)
    b("jaw", "rock", -3, -3.6, .4, 6, 2, 3)
    m("jaw", "ame", 1.4, -.6, 2, 1, 1.4, 1)

    # the heart
    b("heart", "glow_a", -1.7, -2.6, -1.7, 3.4, 5.2, 3.4)
    b("heart", "prism", -1.1, 2.6, -1.1, 2.2, 1.6, 2.2)
    b("heart", "prism", -1.1, -4.2, -1.1, 2.2, 1.6, 2.2)
    b("heart", "prism", -2.4, -1, -1, 4.8, 2, 2, ("y", 45))

    # arms: a shoulder boulder, a cuff, a fist with fingers of stone; nothing touches
    p("arm", "rock", -3.4, -3.6, -3.8, 7.6, 7.2, 7.6)
    p("arm", "rock_d", -2.6, 2.6, -3, 6, 2, 6)
    p("arm", "rock_d", -2.4, -5, -2.6, 5, 2, 5.2)
    p("arm", "ame", 1, 3.6, -1, 1.8, 5, 1.8, ("z", -22.5))
    p("arm", "ame", 2.6, 2.4, 1, 1.4, 3.6, 1.4, ("z", -45))
    p("arm", "glow_a", 4.22, -1, -2, .3, 1, 4)
    p("fore", "rock", -3, -3.6, -3, 6, 6.6, 6)
    p("fore", "rock_d", -3.6, -3, -3.6, 7.2, 1.8, 7.2)
    p("fore", "ame", -1, -2.6, 3, 2, 4.4, 1.2)
    p("fore", "prism", 2.6, -1, -1, 2.6, 1.6, 1.6, ("z", 22.5))
    p("fist", "rock", -4.2, -5, -4, 8.4, 7, 8)
    p("fist", "rock_d", -4.8, -.6, -4.6, 9.6, 2.2, 9)
    p("fist", "ame", -3, -4.4, 3.4, 6, 3, 1)
    p("fist", "rock_d", -5.4, -4, .4, 1.8, 3.8, 3.6)
    p("fist", "glow_a", 4.25, -3.6, -2, .3, 1, 4)
    for i in range(3):
        p("finger", "rock_d", -4 + i * 2.8, -1.2, -.6, 2.4, 3.8, 2.2)
        p("finger", "rock", -4 + i * 2.8, -2.6, -2.6, 2.4, 1.8, 3.6)
        p("finger", "ame", -3.4 + i * 2.8, 1.2, 1.2, 1.2, 1.4, 1)

    b("orbit", "glow_a", -.5, -.5, 1.9, 1, 1, 1)
    for i in range(6):
        n, h = "shard%d" % (i + 1), 5 + (i % 3)
        b(n, "ame", -1.4, -h / 2, -1.4, 2.8, h, 2.8)
        b(n, "prism", -.8, h / 2, -.8, 1.6, 2, 1.6)
        b(n, "prism", -.8, -h / 2 - 2, -.8, 1.6, 2, 1.6)
        b(n, "rock_d", -1.8, -1.4, -1.8, 3.6, 1.6, 3.6)
        if fury:
            b(n, "glow_v", -.5, -h / 2 - 3.4, -.5, 1, h + 7, 1)
    return k
