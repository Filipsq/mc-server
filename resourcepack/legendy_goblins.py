"""The goblins of the Green Valley: one lanky, hunched body with elbows and knees, dressed and armed by role.

They share the materials and the look of their king (legendy_rigs.py). Things a goblin holds are drawn for the arm it
moves: a spear, a dagger, a wand, a shield and a bow follow the forearm, so they point forward once the elbow is bent;
axes and cleavers stand out of the fist to the front, so they chop.

Coordinates as in legendy_creatures.py: x and z centred, y from the feet, the face looks towards +z.
"""

HAND = (3.9, 3.4, .2)


def body(b, vest, trim, hood=None):
    """The naked creature with a vest, a belt and bandages; hood is the material of a cowl or None."""
    b.part("leg", (1.8, 5.6, -.2))
    b.pair(.5, 2.6, -1.6, 2.6, 3.4, 2.8, "r_skin")
    b.pair(.35, 4, -1.8, 2.9, 1.8, 3.2, "r_leather")
    b.part("shin", (1.8, 3, -.2))
    b.pair(.75, .8, -1.3, 2.1, 2.6, 2.2, "r_skin_d")
    b.pair(.6, 1, -1.5, 2.4, .9, 2.6, "r_fur_l")
    b.pair(.5, 0, -1.6, 2.6, 1.1, 4.6, "r_skin")
    for x in (.55, 1.4, 2.25):
        b.pair(x, 0, 2.9, .7, .7, .8, "r_claw")

    b.part("body")
    b.box(-3, 5, -1.9, 6, 1.6, 3.8, "r_leather")
    b.box(-3.15, 6.3, -2.05, 6.3, .7, 4.1, trim)
    b.box(-.8, 6, 1.95, 1.6, 1.3, .5, "r_iron")
    b.box(-1.5, 3.4, 1.5, 3, 2, .5, vest)
    b.box(-1.5, 3, -2.1, 3, 2.4, .5, vest)
    b.box(-2.7, 6.8, -1.7, 5.4, 2, 3.7, "r_belly")
    b.box(-3.3, 8.4, -2, 6.6, 3, 4.2, "r_skin")
    b.box(-3.45, 8, -2.2, 2.4, 3.6, 4.6, vest)
    b.box(1.05, 8, -2.2, 2.4, 3.6, 4.6, vest)
    b.box(-3.45, 7.4, -2.3, 6.9, 4.2, .8, vest)

    b.part("arm", (3.9, 10.6, 0))
    b.pair(3, 7, -.9, 1.8, 4.3, 1.9, "r_skin")
    b.pair(2.8, 9.8, -1.2, 2.3, 1.6, 2.5, vest)
    b.part("fore", (3.9, 7.2, 0))
    b.pair(2.9, 4.2, -1, 2, 3.3, 2.1, "r_skin")
    b.pair(2.75, 4.6, -1.15, 2.3, 1.7, 2.4, "r_leather")
    b.pair(2.75, 2.5, -1, 2.3, 2, 2.4, "r_skin_d")
    b.pair(2.8, 2.2, .7, .9, 1.1, 1, "r_claw")
    b.pair(3.9, 2.2, .7, .9, 1.1, 1, "r_claw")

    b.part("head", (0, 11, .6))
    b.box(-3.5, 11.4, -2.3, 7, 4.6, 6, "r_skin")
    b.box(-2.9, 15.8, -1.8, 5.8, .9, 4.8, "r_skin")
    b.box(-2.7, 10.5, -.6, 5.4, 1.5, 4.5, "r_skin")          # chin
    b.box(-2.5, 11.7, 3.4, 5, .8, .5, "r_mouth")
    for x in (-2.1, -.5, 1.3):
        b.box(x, 11.5, 3.6, .7, .9, .5, "r_bone")
    b.pair(1.7, 11.2, 3.5, .8, 1.9, .7, "r_bone")
    b.pair(.7, 13.2, 3.45, 2.1, 1.5, .4, "r_black")
    b.pair(.95, 13.3, 3.6, 1.5, 1.1, .4, "r_eye")
    b.pair(1.15, 13.4, 3.75, .5, .9, .4, "r_black")
    b.pair(.3, 14.15, 3, 3.1, 1.1, 1.5, "r_skin_d")
    b.pair(.3, 13.75, 3, 1.1, .8, 1.35, "r_skin_d")            # a scowl
    b.box(-.8, 12.4, 3.5, 1.6, 2.2, 1.4, "r_skin")            # a long hooked nose
    b.box(-.7, 12.1, 4.6, 1.4, 1.5, 1.4, "r_skin")
    b.box(-.5, 11.6, 5.3, 1, 1.1, 1, "r_skin_d")
    for x, y, w, h, z, d, mat in ((3.3, 12.8, 2.4, 2.4, -.6, 1.2, "r_skin"), (5.4, 13.3, 2.2, 1.9, -.5, 1, "r_skin"),
                                  (7.3, 13.9, 1.8, 1.3, -.4, .8, "r_skin_d"), (8.8, 14.4, 1.3, .7, -.3, .6, "r_skin_d")):
        b.pair(x, y, z, w, h, d, mat)
    b.pair(3.7, 13.2, .55, 3.2, 1.3, .3, "r_belly")
    if hood:
        b.box(-3.9, 14.9, -2.8, 7.8, 2.3, 6.2, hood)
        b.box(-3.2, 17, -2.4, 6.4, .9, 4.6, hood)
        b.box(-1.6, 17.5, -3.4, 3.2, 1, 3.4, hood)
        b.box(-.9, 16.8, -5, 1.8, 1.2, 2.2, hood)
        b.box(-3.9, 10.6, -2.9, 7.8, 4.6, 1, hood)
        b.pair(3.1, 10.6, -2.8, .8, 2.4, 3.4, hood)
        b.part("body")
        b.box(-3.7, 10.6, -2.5, 7.4, 1.4, 5, hood)


def hold(b, mat, x, y, z, w, h, d):
    """A box placed from the right fist."""
    b.box(HAND[0] + x, HAND[1] + y, HAND[2] + z, w, h, d, mat)


def blade_ahead(b, sides, length):
    """An axe standing out of the fist to the front; sides are +1 for the right and -1 for the left hand."""
    for s in sides:
        x = s * HAND[0]
        y, z = HAND[1], HAND[2]
        b.box(x - .45, y - .45, z - 3, .9, .9, length + 3, "r_wood")
        b.box(x - .7, y - .7, z + length - 2.6, 1.4, 1.4, 2.4, "r_iron_d")
        for i in range(3):
            b.box(x - .4, y - 1.9 - i * 1.1, z + length - 3 - i * .7, .8, 1.3, 3 + i * 1.4, "r_iron")
        b.box(x - .25, y - 4.9, z + length - 4.9, .5, 1.1, 6.6, "r_blade")
        b.box(x - .35, y + .7, z + length - 2, .7, 1.4, 1.2, "r_iron")


def warrior(b):
    body(b, "r_fur", "r_leather", None)
    b.part("head")
    b.box(-3.9, 15, -2.7, 7.8, 1.6, 6.7, "r_iron_d")
    b.box(-3.3, 16.5, -2.1, 6.6, 1.3, 5.4, "r_iron")
    b.box(-.6, 13.4, 3.9, 1.2, 3, .7, "r_iron")
    b.box(-4.1, 14.8, -2.9, 8.2, .6, 7.1, "r_gold")
    b.pair(3.6, 15.6, -.4, 1.4, 1.4, 1.4, "r_bone")
    b.pair(4.5, 16.4, -.3, 1, 2, 1.1, "r_bone")
    b.part("arm")
    b.pair(2.7, 10, -1.7, 3, 1.8, 3.4, "r_iron")
    b.pair(2.6, 9.7, -1.9, 3.2, .6, 3.8, "r_gold")
    # The shield lies across the left forearm: with the elbow bent it stands in front of the body.
    b.part("fore")
    x, y, z = -HAND[0], HAND[1] - 2.4, HAND[2]
    b.box(x - 3.4, y, z - 4.6, 6.8, .9, 9.2, "r_wood")
    b.box(x - 4.6, y, z - 3.4, 9.2, .9, 6.8, "r_wood")
    for dx, dz, w, d in ((-3.5, -4.8, 7, .8), (-3.5, 4, 7, .8), (-4.8, -3.5, .8, 7), (4, -3.5, .8, 7)):
        b.box(x + dx, y - .15, z + dz, w, 1.2, d, "r_iron")
    b.box(x - 1.3, y - .8, z - 1.3, 2.6, 1, 2.6, "r_iron")
    b.box(x - .6, y - 1.6, z - .6, 1.2, 1, 1.2, "r_blade")
    b.box(x - 3.2, y - .15, z + 1.8, 6.4, .5, 1.1, "r_cloth")
    # A notched cleaver.
    hold(b, "r_wood", -.45, -.45, -1.6, .9, .9, 4)
    hold(b, "r_iron_d", -.7, -.8, 2.2, 1.4, 1.6, .7)
    hold(b, "r_iron", -.35, -2, 2.9, .7, 2.6, 6)
    hold(b, "r_blade", -.2, -2.7, 3.1, .4, .9, 5.4)
    hold(b, "r_blade", -.2, -1.6, 8.8, .4, 1.8, .8)


def archer(b):
    body(b, "r_leaf", "r_leather", "r_leaf")
    b.part("body")
    b.box(-3.5, 4.6, -2.9, 7, 6.6, .7, "r_leaf")
    for i, x in enumerate((-3.5, -1.6, .3, 2.1)):
        b.box(x, 3.2 - (i % 2) * .8, -2.9, 1.5, 1.8, .6, "r_leaf")
    b.box(-.4, 6.6, -4.9, 2.2, 6, 2, "r_leather")
    for i in range(3):
        b.box(-.2 + i * .65, 12.4, -4.5 + (i % 2) * .7, .4, 2.4, .4, "r_bone")
        b.box(-.4 + i * .65, 14, -4.7 + (i % 2) * .7, .8, 1.2, .8, "r_cloth")
    # The bow lies across the forearm, so it stands upright when the arm is stretched out.
    b.part("fore")
    for i, (dy, d) in enumerate(((.7, 1.5), (-.4, 2), (-1.3, 2.2), (-1.6, 2.4), (-1.3, 2.2), (-.4, 2), (.7, 1.5))):
        hold(b, "r_wood" if i % 6 else "r_bone", -.45, dy - .5, -6.9 + i * 2, .9, 1, d)
    hold(b, "r_bone", -.1, .9, -6.4, .2, .2, 13.2)
    hold(b, "r_leather", -.6, -2.3, -1.1, 1.2, 1.2, 2.2)


def scout(b):
    body(b, "r_leather", "r_cloth", "r_cloth_d")
    b.part("head")
    b.box(-3.7, 10.7, .8, 7.4, 1.9, 3.6, "r_cloth_d")          # a scarf over the mouth
    b.part("body")
    b.box(1, 9, -4.4, 1.6, 2.6, 2.4, "r_cloth_d")
    b.box(1.2, 5.6, -4.9, 1.3, 4, 1, "r_cloth_d")
    b.box(-3.6, 8.6, 2.2, 7.2, .8, .5, "r_leather")
    for x in (-2.2, -.5, 1.2):
        b.box(x, 7.6, 2.4, .6, 2, .5, "r_blade")
    b.part("fore")
    for s in (1, -1):
        x = s * HAND[0]
        b.box(x - .4, 1.6, -.3, .8, 1.4, .9, "r_leather")
        b.box(x - .9, 1.1, -.5, 1.8, .6, 1.3, "r_iron_d")
        b.box(x - .3, -2.8, -.3, .6, 4, .9, "r_blade")
        b.box(x - .2, -4, -.1, .4, 1.3, .5, "r_blade")


def bomber(b):
    body(b, "r_fur", "r_cloth", None)
    b.part("head")
    b.box(-3.8, 14.9, -2.6, 7.6, 1.1, 6.6, "r_leather")
    b.pair(.4, 14.4, 3.7, 2.7, 2.1, 1, "r_gold")
    b.pair(.9, 14.8, 4.5, 1.7, 1.3, .4, "r_fire")
    b.box(-.5, 16.6, -1.6, 1, 2.4, 3.6, "r_fire")
    b.box(-.4, 18.8, -.9, .8, 1, 2, "r_eye")
    b.part("body")
    b.box(-3.1, 6.4, -5, 6.2, 5.6, 2.8, "r_wood")
    b.box(-3.3, 7.4, -5.2, 6.6, .8, 3.2, "r_iron")
    b.box(-3.3, 10, -5.2, 6.6, .8, 3.2, "r_iron")
    b.part("fore")
    hold(b, "r_black", -2.6, -4.2, -1.9, 4.2, 4.2, 4.2)
    hold(b, "r_black", -2, -4.8, -1.3, 3, 5.4, 3)
    hold(b, "r_iron", -1.1, -5.2, -.4, 1.3, .7, 1.3)
    hold(b, "r_fur_l", -.7, -6.3, 0, .5, 1.3, .5)
    hold(b, "r_fire", -1, -7.2, -.3, 1.1, 1.1, 1.1)


def berserker(b):
    body(b, "r_fur", "r_gold", None)
    b.part("head")
    b.box(-3.8, 14.9, -2.6, 7.6, 1.9, 6.4, "r_iron")
    b.box(-3.1, 16.7, -1.9, 6.2, 1.1, 5, "r_iron_d")
    b.pair(3.4, 15.3, -.6, 1.9, 1.7, 1.7, "r_bone")
    b.pair(4.8, 15.9, -.5, 1.4, 2.6, 1.4, "r_bone")
    b.pair(5.2, 18.2, -.3, .9, 1.8, 1, "r_bone")
    b.pair(1, 11.9, 4, 1.6, .5, .3, "r_cloth")
    b.box(-3.55, 13.1, 3.55, 7.1, .5, .3, "r_cloth")
    b.part("arm")
    b.pair(2.6, 9.8, -1.8, 3.2, 2.4, 3.6, "r_fur_l")
    b.pair(3.6, 11.8, -.6, 1.2, 1.7, 1.2, "r_bone")
    b.part("fore")
    blade_ahead(b, (1, -1), 8.6)


def treasurer(b):
    body(b, "r_cloth", "r_gold", None)
    b.part("head")
    b.box(-3.7, 15.6, -2.5, 7.4, 1.1, 6.4, "r_gold")
    for x in (-3.7, -1.8, -.6, .6, 2.5):
        b.box(x, 16.6, 2.9, 1.2, 1.1 + (x == -.6) * .9, .9, "r_gold")
    b.pair(2.5, 16.6, -2.4, 1.2, 1.2, 1, "r_gold")
    b.box(-.5, 15.7, 3.8, 1, .9, .4, "r_ruby")
    b.pair(4.4, 11.9, -.3, .8, 1.1, .4, "r_gold")
    b.part("body")
    b.box(-4.3, 5.6, -7.6, 8.6, 6.6, 5.4, "r_fur_l")
    b.box(-3.5, 12, -6.8, 7, 1.4, 4, "r_fur_l")
    b.box(-2.6, 13.2, -6.2, 5.2, 1, 2.8, "r_leather")
    for x, z, y in ((-2, -5.6, 14), (.2, -5.8, 14.3), (-.8, -4.6, 14.6), (1.1, -4.8, 13.9)):
        b.box(x, y, z, 1.5, .6, 1.5, "r_gold")
    b.box(-3.2, 8, -8, 2.8, 2.6, .5, "r_leather")
    b.box(-3.3, 10.2, 2.2, 6.6, .7, .5, "r_gold")
    b.part("fore")
    for i in range(4):
        hold(b, "r_gold", -1.4 + (i % 2) * .3, -1.6 - i * .7, -.9 + (i % 2) * .2, 2.4, .6, 2.4)


def enchanter(b):
    body(b, "r_plum", "r_gold", None)
    b.part("head")
    b.box(-5.4, 15.4, -4.2, 10.8, .9, 9.8, "r_plum")
    b.box(-3.7, 16.2, -2.6, 7.4, 1.9, 6.4, "r_plum")
    b.box(-3.8, 16.2, -2.7, 7.6, .8, 6.6, "r_gold")
    b.box(-2.6, 18, -2.3, 5.2, 2, 4.4, "r_plum")
    b.box(-1.6, 19.9, -2.7, 3.2, 1.7, 3, "r_plum")
    b.box(-.8, 21.3, -3.7, 1.6, 1.3, 2.6, "r_plum")
    b.box(-.6, 20.8, -4.8, 1.2, 1.2, 1.4, "r_eye")
    b.part("body")
    b.box(-3.7, 3, -2.6, 7.4, 6, .8, "r_plum")
    b.pair(2.6, 3.2, -2, 1, 5, 4, "r_plum")
    b.part("fore")
    # The wand goes on along the forearm; the open book lies on the left one.
    hold(b, "r_wood", -.35, -6.4, -.3, .7, 6.8, .7)
    hold(b, "r_ruby", -.8, -7.8, -.8, 1.6, 1.6, 1.6)
    x, y, z = -HAND[0], HAND[1] - 1.6, HAND[2] + 1.6
    b.box(x - 2.9, y - 2.2, z, 5.8, 4.4, .5, "r_leather")
    b.box(x - 2.6, y - 1.9, z + .5, 2.4, 3.8, .6, "r_bone")
    b.box(x + .2, y - 1.9, z + .5, 2.4, 3.8, .6, "r_bone")


def tracker(b):
    body(b, "r_leather", "r_fur_l", "r_fur")
    b.part("head")
    b.pair(2.2, 17, -1.2, 1.4, 1.8, 1, "r_fur")                # ears of the wolf whose skin he wears
    b.box(-1.7, 16.4, 3, 3.4, 1.4, 2.2, "r_fur_l")
    b.pair(.8, 15.9, 4.6, .5, .8, .5, "r_bone")
    b.part("body")
    b.box(-3.5, 4.4, -3, 7, 6.8, .8, "r_fur")
    b.box(-3.1, 9.2, 2.2, 6.2, .5, .4, "r_leather")
    for x in (-2.2, -.9, .4, 1.7):
        b.box(x, 8.2, 2.3, .6, 1.2, .5, "r_bone")
    b.part("fore")
    # The spear goes on along the forearm, through the fist.
    hold(b, "r_wood", -.4, -9, -.4, .8, 16, .8)
    hold(b, "r_leather", -.6, -8, -.6, 1.2, 1, 1.2)
    hold(b, "r_cloth", -.2, -7.4, .4, .4, 2.2, .6)
    hold(b, "r_iron", -.8, -10.4, -.4, 1.6, 1.8, .8)
    hold(b, "r_blade", -.6, -12, -.3, 1.2, 1.8, .6)
    hold(b, "r_blade", -.3, -13.2, -.2, .6, 1.4, .4)


ROLES = {0: warrior, 1: archer, 3: scout, 4: bomber, 5: berserker, 6: treasurer, 7: enchanter, 8: tracker}


def draw(b, region, role):
    ROLES[role](b)
