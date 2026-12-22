"""Avar, the Golden Lance: a tall, slender sun knight of the Golden Dunes, with bones (see legendy_rigs.py).

Marble plate edged with gold, a lapis cape, a winged helm and a sun disc that floats behind his shoulders. The wings on
his back are folded gold feathers at first; as the Seraph of the Sun (phase II) they open into blades of light.
"""


def draw(rig, fury):
    k = rig(1.75)
    b, m, p = k.b, k.m, k.p
    k.bone("hips", None, 0, 19.6, 0)
    k.bone("cloth", "hips", 0, .4, 3.6)
    k.pair("tasset", "hips", 4.4, .6, 0)
    k.bone("spine", "hips", 0, 2, 0)
    k.bone("chest", "spine", 0, 5.4, 0)
    k.bone("head", "chest", 0, 9.8, .4)
    k.bone("plume", "head", 0, 9.4, -1.6)
    k.bone("halo", "chest", 0, 9, -7)
    k.pair("arm", "chest", 7.6, 7.4, 0)
    k.pair("fore", "arm", .9, -8.6, 0)
    k.bone("lance", "fore_r", 0, -9.4, .4)
    k.bone("shield", "fore_l", -1.8, -5.4, .6)
    k.bone("cape", "chest", 0, 8, -4.8)
    k.bone("cape2", "cape", 0, -13, 0)
    k.pair("wing", "chest", 2.6, 6.4, -5)
    k.pair("wing2", "wing", 11, 0, 0)
    k.pair("thigh", "hips", 3.2, -.4, 0)
    k.pair("shin", "thigh", .2, -8.4, 0)
    k.pair("foot", "shin", 0, -7.8, 0)
    hot = "sun" if fury else "gold"
    gem = "sun" if fury else "aqua"

    # hips and waist: a belt with a scarab, chain between the plates
    b("hips", "leather", -4.4, -1.8, -3, 8.8, 4.2, 6)
    b("hips", "gold", -4.9, 1.2, -3.4, 9.8, 1.4, 6.8)
    b("hips", hot, -1.9, .4, 3, 3.8, 2.9, 1)
    b("hips", gem, -1, .9, 3.8, 2, 1.8, .6)
    b("spine", "iron_d", -3.6, -.6, -2.6, 7.2, 5.4, 5.2)
    b("spine", "marble", -4, .4, -2.9, 8, 1.6, 6)
    b("spine", "marble", -4.4, 2.6, -3.1, 8.8, 1.8, 6.4)
    b("spine", "gold", -.6, -.2, 2.9, 1.2, 4.8, .5)

    # a long lapis apron that swings with the steps, two hanging hip plates
    b("cloth", "lapis", -2.5, -12, -.4, 5, 12.4, .8)
    m("cloth", "gold", 1.9, -12, -.6, .9, 12, 1.1)
    b("cloth", "gold", -2.7, -13, -.6, 5.4, 1.4, 1.1)
    b("cloth", "gold", -1, -8.6, .2, 2, 2, .5, ("z", 45))
    b("cloth", gem, -.5, -8.1, .5, 1, 1, .4, ("z", 45))
    b("cloth", "lapis_d", -1.3, -14.4, -.3, 2.6, 1.6, .7)
    p("tasset", "marble", -1.2, -6.4, -3, 1.6, 6.8, 6)
    p("tasset", "gold", -1, -7.2, -3.3, 1.7, 1, 6.6)
    p("tasset", "marble_d", -.6, -5.4, -1.2, 1.4, 4, 2.4)
    p("tasset", "gold", -1, -.4, -3.2, 1.8, 1, 6.4)

    # chest: narrow waist, broad breastplate with a rising sun
    b("chest", "marble", -5.2, -.8, -3.4, 10.4, 4.6, 6.8)
    b("chest", "marble", -6.6, 3.2, -4, 13.2, 6, 8)
    b("chest", "marble_d", -5.6, 1.2, 3, 11.2, 1.2, .8)
    m("chest", "marble", .6, 3.4, 3.4, 5.4, 4.6, 1.4)
    b("chest", "gold", -.6, -.6, 3.4, 1.2, 9, 1.8)
    b("chest", hot, -2, 3.8, 4.4, 4, 4, .9, ("z", 45))
    b("chest", hot, -2, 3.8, 4.3, 4, 4, .9)
    b("chest", gem, -1.1, 4.7, 5, 2.2, 2.2, .7)
    b("chest", "gold", -7, 8.6, -4.4, 14, 1.4, 8.8)
    # a broad collar of the pharaoh's guard, lapis and gold
    for i, (w, y, z) in enumerate(((12.4, 7.6, 4.2), (10.6, 8.4, 4), (8.4, 9.2, 3.55))):
        b("chest", ("lapis", "gold", "lapis")[i], -w / 2, y, z - 1, w, 1, 2)
    b("chest", "marble_d", -2.4, 8.8, -2.2, 4.8, 1.8, 4.4)
    b("chest", "gold", -3, 2, -4.8, 6, 6, 1.2)
    if fury:
        for x, y, h in ((-5, 4, 3.4), (-3.4, 5.6, 2), (3.6, 4.4, 3), (4.9, 3.6, 2.2)):
            b("chest", "sun", x, y, 4.75, .5, h, .3, ("z", 22.5 if x < 0 else -22.5))

    # head: a closed helm with a pharaoh's stripes behind and wings at the temples
    b("head", "marble", -3.4, .4, -3.2, 6.8, 6.6, 6.6)
    b("head", "marble", -2.8, 6.8, -2.6, 5.6, 1.4, 5.4)
    b("head", "marble_d", -2.6, -.4, -1, 5.2, 2, 4.8)
    m("head", "marble", .5, .2, 3, 2.7, 2.7, 1.1)
    b("head", "gold", -.5, .4, 3.5, 1, 7, 1)
    b("head", "black", -3, 3.2, 3, 6, 1.6, .6)
    m("head", hot, .7, 3.6, 3.35, 2.1, .8, .5)
    m("head", "gold", .4, 4.8, 3, 3.3, .9, 1, ("z", 22.5))
    b("head", "gold", -3.7, 6, -3.5, 7.4, 1, 7.2)
    b("head", "gold", -.9, 6.6, 3.2, 1.8, 2.4, 1.2)
    b("head", gem, -.5, 7.1, 4.1, 1, 1.2, .5)
    for i in range(4):
        m("head", ("lapis", "gold")[i % 2], 3, 4.6 - i * 1.7, -2.8, 1.5 + i * .15, 1.7, 4.2)
        b("head", ("lapis", "gold")[i % 2], -3.4, 4.6 - i * 1.7, -4.3, 6.8, 1.7, 1.6)
    for i, (x, y, h) in enumerate(((4.1, 4.6, 4.4), (5, 5.8, 5), (5.9, 7.2, 5.4), (6.8, 9, 5))):
        m("head", ("gold", "marble")[i % 2] if not fury else ("sun", "marble")[i % 2], x, y, -1.4 - i * .6, 1.2, h, 1.8,
          ("z", -22.5, (x, y, 0)))
    m("head", "gold", 3.4, 3.6, -1.2, 1.4, 2.4, 2.4)
    # plume: a crest that streams behind him
    for i, (y, z, h) in enumerate(((0, 1.6, 2.6), (.4, 0, 3), (.2, -1.6, 3), (-.6, -3.2, 3), (-2, -4.6, 3.2),
                                   (-3.8, -5.8, 3.4))):
        b("plume", ("lapis", "gold")[i % 2] if not fury else ("sun", "fire")[i % 2], -.7, y - 1, z, 1.4, h, 1.7)

    # the sun disc: twelve rays, slowly turning
    for i in range(8):
        a = i * 22.5
        if i < 4:
            b("halo", hot, -7.6, -1.6, -.5, 15.2, 3.2, 1, ("z", a - 45, (0, 0, 0)))
    for i in range(4):
        b("halo", "gold", -6, -1, -.8, 12, 2, 1.6, ("z", i * 22.5 - 22.5, (0, 0, 0)))
        b("halo", "sun", -.45, 7.4, -.35, .9, 3 + (i % 2) * 1.6, .7, ("z", i * 22.5 - 45, (0, 0, 0)))
        b("halo", "sun", -.45, -10.4 - (i % 2) * 1.6, -.35, .9, 3 + (i % 2) * 1.6, .7, ("z", i * 22.5 - 45, (0, 0, 0)))
        b("halo", "sun", 7.4, -.45, -.35, 3 + (i % 2) * 1.6, .9, .7, ("z", i * 22.5 - 45, (0, 0, 0)))
        b("halo", "sun", -10.4 - (i % 2) * 1.6, -.45, -.35, 3 + (i % 2) * 1.6, .9, .7, ("z", i * 22.5 - 45, (0, 0, 0)))
    b("halo", "lapis", -3, -3, -1, 6, 6, 2)
    b("halo", "lapis", -3, -3, -.95, 6, 6, 1.9, ("z", 45, (0, 0, 0)))

    # arms: layered shoulder plates like feathers
    p("arm", "iron_d", -1.7, -8.4, -1.7, 3.6, 9, 3.4)
    p("arm", "marble", -2, -7.6, -2.1, 4.3, 4.6, 4.2)
    p("arm", "gold", -2.2, -3.6, -2.3, 4.7, .9, 4.6)
    p("arm", "marble", -2, .6, -3.4, 6, 2.6, 6.8)
    p("arm", "gold", -1.4, 2.8, -2.8, 4.8, 1.1, 5.6)
    for i in range(3):
        p("arm", ("marble", "gold", "marble")[i], 1.6 + i * .5, -1.8 - i * 1.5, -3.2 + i * .4, 2.2, 3.6, 6.4 - i * .8,
          ("z", 22.5, (2, 1, 0)))
    p("arm", hot, 3.6, 1.6, -.8, 1.4, 1.6, 1.6)
    p("fore", "iron_d", -1.6, -7.4, -1.6, 3.2, 8.4, 3.2)
    p("fore", "marble", -2.1, -6.8, -2.2, 4.2, 5.4, 4.4)
    p("fore", "gold", -2.4, -2, -2.5, 4.8, 1, 5)
    p("fore", "gold", -2.3, -7.4, -2.4, 4.6, .9, 4.8)
    p("fore", "marble_d", 1.6, -5.8, -1, 1.2, 5.4, 2)
    p("fore", "marble_d", -1.7, -10.6, -1.7, 3.5, 3.4, 3.6)
    p("fore", "gold", -1.8, -9, 1.2, 3.6, 1, .9)

    # the lance runs forward (+z) out of the fist
    b("lance", "gold", -.7, -.7, -18, 1.4, 1.4, 33)
    b("lance", "lapis", -.95, -.95, -4, 1.9, 1.9, 8)
    b("lance", hot, -1.3, -1.3, -20, 2.6, 2.6, 2.6)
    b("lance", "gold", -2.3, -2.3, 5, 4.6, 4.6, 1.2)
    b("lance", "gold", -1.7, -1.7, 6.2, 3.4, 3.4, 1.4)
    b("lance", "marble", -1.5, -1.5, 9, 3, 3, 3.6)
    b("lance", "gold", -3.4, -.6, 12, 6.8, 1.2, 1.6)
    b("lance", "gold", -.6, -3.4, 12, 1.2, 6.8, 1.6)
    b("lance", "blade", -2.2, -.5, 13.4, 4.4, 1, 3.4)
    b("lance", "blade", -.5, -2.2, 13.4, 1, 4.4, 3.4)
    b("lance", "blade", -1.5, -.4, 16.6, 3, .8, 3)
    b("lance", "blade", -.4, -1.5, 16.6, .8, 3, 3)
    b("lance", hot, -.7, -.7, 14, 1.4, 1.4, 7)
    b("lance", hot if fury else "blade", -.4, -.4, 20.8, .8, .8, 3)
    b("lance", "lapis", -.3, -5.2, 7.6, .6, 4, 2.4)
    b("lance", "lapis_d", -.25, -7, 7.8, .5, 2, 1.5)
    if fury:
        m("lance", "sun", 2.4, -.35, 14.6, 1.4, .7, 4.6, ("y", 22.5))

    # a tall kite shield with the sun on it, on the outside of the left forearm
    b("shield", "marble", -1.2, -6, -4, 1.2, 12, 8)
    b("shield", "marble", -1.2, -9, -2.8, 1.2, 3.2, 5.6)
    b("shield", "marble", -1.2, -11.4, -1.4, 1.2, 2.6, 2.8)
    b("shield", "gold", -1.5, 5.4, -4.4, 1.7, 1.2, 8.8)
    for z in (-4.5, 3.5):
        b("shield", "gold", -1.5, -6.2, z, 1.7, 12, 1)
    b("shield", "gold", -1.5, -9.2, -3.3, 1.7, 3.4, 1)
    b("shield", "gold", -1.5, -9.2, 2.3, 1.7, 3.4, 1)
    b("shield", "gold", -1.5, -12.4, -1, 1.7, 2.4, 2)
    b("shield", "lapis", -1.6, -5.6, -3.2, .6, 10.6, 6.4)
    b("shield", hot, -2.2, -2, -2, 1, 4, 4)
    b("shield", hot, -2.15, -2, -2, 1, 4, 4, ("x", 45))
    b("shield", gem, -2.6, -1, -1, .6, 2, 2)
    for y, z in ((3.2, -.5), (-4.2, -.5), (-.5, 2.6), (-.5, -3.6)):
        b("shield", "gold", -1.9, y, z, .5, 1, 1)

    # cape in two halves
    b("cape", "lapis", -5.8, -13, -.9, 11.6, 13, .9)
    m("cape", "gold", 5, -13, -1.1, 1, 13, 1.2)
    b("cape", "gold", -6, -.6, -1.2, 12, 1.4, 1.5)
    b("cape", "gold", -1.6, -8, -1.3, 3.2, 3.2, .5, ("z", 45))
    b("cape2", "lapis", -6, -7, -.9, 12, 7.4, .85)
    b("cape2", "lapis_d", -6.2, -9, -.9, 12.4, 2.2, .8)
    b("cape2", "gold", -6.2, -9.8, -1, 12.4, 1, 1)

    # wings: the arm runs along +x, feathers hang from it
    metal, light = ("gold", "sun") if fury else ("gold", "marble")
    grow = 1.45 if fury else 1
    p("wing", "gold", -.6, -.8, -.8, 11.8, 1.7, 1.6)
    p("wing", light, 0, .7, -.5, 11, .7, 1)
    for i in range(5):
        h = (6 + i * 1.2) * grow
        p("wing", (metal, light)[i % 2], 1 + i * 2.1, -h, -.5 + (i % 2) * .3, 1.9, h, .6)
    p("wing2", "gold", -.4, -.7, -.7, 9.6, 1.4, 1.4)
    for i in range(5):
        h = (12.4 - i * 1.1) * grow
        h = min(h, 16 + 7.9)
        p("wing2", (light, metal)[i % 2], .2 + i * 1.9, -h, -.4 + (i % 2) * .3, 1.8, h, .55)
    p("wing2", metal, 9, -6 * grow, -.2, 1.5, 6.6 * grow, .5)

    # legs: slim greaves with winged knees
    p("thigh", "iron_d", -1.9, -8.4, -2, 4, 9, 4)
    p("thigh", "marble", -2.3, -7, -2.4, 4.7, 6.2, 5)
    p("thigh", "gold", -2.5, -7.4, -2.6, 5.1, .9, 5.4)
    p("shin", "iron_d", -1.6, -7.6, -1.7, 3.2, 8, 3.4)
    p("shin", "marble", -2, -7.4, -2.1, 4, 6.4, 4.6)
    p("shin", "gold", -1.8, -1.4, .6, 3.6, 3.4, 2.4)
    p("shin", "gold", -.6, 1.6, 1.8, 1.2, 1.8, 1.1)
    p("shin", "gold", -2.2, -7.8, -2.3, 4.4, 1, 5)
    p("shin", "marble_d", -.5, -6.4, 2.2, 1, 5, .7)
    p("foot", "marble", -2.1, -3.2, -2.4, 4.2, 3.2, 5)
    p("foot", "gold", -2.2, -3.4, -2.6, 4.4, 1.1, 8)
    p("foot", "marble", -1.8, -2.4, 2.4, 3.6, 1.6, 2.6)
    p("foot", "gold", -.8, -2.6, 4.8, 1.6, 1.2, 1.4)
    return k
