"""The enemies of the Golden Dunes, with elbows and knees: the pharaoh's jackal guards, bandaged dead, a colossus of
linen, sun priests in long robes, a caravan trader and a scorpion. Every role has a silhouette of its own.

Things held follow the forearm, as in legendy_goblins.py: spears, staffs and bows go on along it, blades stand out of
the fist to the front. Coordinates as in legendy_creatures.py.
"""


def at(b, hand, mat, x, y, z, w, h, d):
    """A box placed from the right fist."""
    b.box(hand[0] + x, hand[1] + y, hand[2] + z, w, h, d, mat)


# ---- the pharaoh's guards

JACKAL = (4.2, 6.2, .2)


def jackal(b):
    b.part("leg", (1.9, 8.2, 0))
    b.pair(.6, 4.4, -1.5, 2.6, 4.4, 3, "r_jackal")
    b.pair(.45, 7, -1.7, 2.9, 1.6, 3.4, "r_marble")
    b.part("shin", (1.9, 4.4, .2))
    b.pair(.9, 1, -1.4, 2, 3.8, 2, "r_jackal")
    b.pair(.75, 1.2, -1.6, 2.3, .9, 2.4, "r_gold")
    b.pair(.75, 3, -1.6, 2.3, .7, 2.4, "r_lapis")
    b.pair(.6, 0, -1.4, 2.6, 1.2, 4.4, "r_jackal")
    for x in (.65, 1.5, 2.35):
        b.pair(x, 0, 2.8, .7, .7, .8, "r_bone")

    b.part("body")
    b.box(-3, 7.6, -1.9, 6, 2, 3.8, "r_marble")
    b.box(-3.2, 9, -2.1, 6.4, 1, 4.2, "r_gold")
    b.box(-1.2, 4, 1.7, 2.4, 5.4, .6, "r_lapis")
    b.box(-1.4, 3.4, 1.6, 2.8, .9, .8, "r_gold")
    b.box(-.7, 9, 2, 1.4, 1.1, .5, "r_aqua")
    b.pair(1.3, 5.4, -1.8, 1.9, 3, 3.6, "r_marble")
    b.box(-2.8, 5, -2, 5.6, 3.4, .7, "r_marble")
    b.box(-2.5, 9.8, -1.6, 5, 2.2, 3.2, "r_jackal")
    b.box(-3.5, 11.4, -2, 7, 3.4, 4.2, "r_jackal")
    b.box(-2.9, 11.8, 2, 5.8, 2.2, .5, "r_gold")
    b.box(-3.8, 13.6, -2.4, 7.6, 1, 5, "r_gold")
    b.box(-3.2, 14.4, -2.1, 6.4, .8, 4.4, "r_lapis")
    b.box(-.8, 12.2, 2.4, 1.6, 1.5, .4, "r_aqua")

    b.part("arm", (4.2, 14, 0))
    b.pair(3.3, 10.2, -1, 1.9, 4.2, 2, "r_jackal")
    b.pair(3.1, 13, -1.6, 2.7, 1.8, 3.2, "r_gold")
    b.pair(3.2, 12.2, -1.4, 2.8, .9, 2.8, "r_lapis")
    b.part("fore", (4.2, 10.4, 0))
    b.pair(3.25, 7.2, -1, 2, 3.4, 2.1, "r_jackal")
    b.pair(3.1, 7.4, -1.2, 2.3, 1.9, 2.5, "r_gold")
    b.pair(3.05, 8.1, -1.25, 2.4, .5, 2.6, "r_lapis")
    b.pair(3.15, 5.4, -1, 2.2, 2, 2.3, "r_jackal")

    b.part("head", (0, 15, .4))
    b.box(-2.2, 15, -1.8, 4.4, 4, 4.2, "r_jackal")
    b.box(-1.3, 15.2, 2.2, 2.6, 1.9, 3.4, "r_jackal")
    b.box(-1.1, 14.9, 2.2, 2.2, .7, 3, "r_mouth")
    b.box(-1.2, 14.4, 1.4, 2.4, .8, 3.6, "r_jackal")
    b.box(-.6, 16.4, 5.3, 1.2, .9, .6, "r_black")
    b.pair(.6, 14.9, 4.8, .5, .9, .5, "r_bone")
    b.pair(1, 17, 2.15, 1.2, .8, .4, "r_eye")
    b.pair(.8, 17.7, 1.9, 1.6, .7, .8, "r_gold")
    b.pair(.9, 18.8, -.9, 1.5, 2.8, 1.3, "r_jackal")
    b.pair(1.1, 21.4, -.7, 1, 1.9, .9, "r_jackal")
    b.pair(1.2, 19, .35, .9, 2.8, .3, "r_gold")
    b.box(-2.6, 18.4, -2.2, 5.2, 1, 3.2, "r_gold")
    for i in range(4):
        b.pair(1.9, 17.2 - i * 1.4, -2.3, 1.1, 1.4, 3, ("r_lapis", "r_gold")[i % 2])
        b.box(-2.3, 17.2 - i * 1.4, -2.6, 4.6, 1.4, .9, ("r_lapis", "r_gold")[i % 2])


def shield_bearer(b):
    jackal(b)
    b.part("fore")
    # A tall shield with a rounded top across the left forearm.
    x, y, z = -JACKAL[0], JACKAL[1] - 1.4, JACKAL[2]
    b.box(x - 3.2, y, z - 5.6, 6.4, .8, 10.4, "r_lapis")
    b.box(x - 2.4, y, z + 4.8, 4.8, .8, 1.4, "r_lapis")
    for s in (-3.7, 2.9):
        b.box(x + s, y - .2, z - 5.8, .8, 1.2, 10.6, "r_gold")
    b.box(x - 3.4, y - .2, z - 6.4, 6.8, 1.2, .9, "r_gold")
    b.box(x - 2.8, y - .2, z + 5.8, 5.6, 1.2, .9, "r_gold")
    b.box(x - 1.4, y - .7, z - .8, 2.8, .9, 2.8, "r_sun")
    b.box(x - 2.7, y - .5, z + .2, 5.4, .6, .9, "r_gold")
    b.box(x - .5, y - .5, z - 3.4, 1, .6, 7.4, "r_gold")
    # The khopesh: a straight neck, then the sickle.
    h = JACKAL
    at(b, h, "r_lapis", -.45, -.45, -1.6, .9, .9, 3.6)
    at(b, h, "r_gold", -.8, -.8, 1.8, 1.6, 1.6, .7)
    at(b, h, "r_blade", -.3, -.5, 2.4, .6, 1.2, 3.2)
    at(b, h, "r_blade", -.3, -1.7, 5, .6, 1.8, 1.4)
    at(b, h, "r_blade", -.3, -2.3, 6.1, .6, 1.6, 2.6)
    at(b, h, "r_blade", -.3, -1.6, 8.3, .6, 2.2, 1.3)


def spearman(b):
    jackal(b)
    b.part("fore")
    h = JACKAL
    at(b, h, "r_wood", -.4, -11, -.4, .8, 20, .8)
    at(b, h, "r_gold", -.7, -11.4, -.7, 1.4, 1, 1.4)
    at(b, h, "r_cloth", -.2, -9.6, .4, .4, 2.6, .8)
    at(b, h, "r_blade", -1.1, -13.4, -.3, 2.2, 2.2, .6)
    at(b, h, "r_blade", -.7, -15, -.3, 1.4, 1.8, .6)
    at(b, h, "r_blade", -.3, -16.4, -.2, .6, 1.6, .4)
    b.part("body")
    b.box(-3.4, 6, -2.9, 6.8, 8.6, .6, "r_cloth")


def halberdier(b):
    jackal(b)
    b.part("head")
    b.box(-.6, 19.2, -2.8, 1.2, 2.6, 4.6, "r_cloth")
    b.part("arm")
    b.pair(3.2, 14.6, -1.2, 2.2, 1.1, 2.4, "r_lapis")
    b.part("fore")
    h = JACKAL
    at(b, h, "r_black", -.45, -10, -.45, .9, 20, .9)
    at(b, h, "r_gold", -.7, 9.4, -.7, 1.4, 1.2, 1.4)
    at(b, h, "r_gold", -.8, -9.4, -.8, 1.6, 1.4, 1.6)
    # A wide sun-disc blade to the front of the pole.
    at(b, h, "r_blade", -.3, -14, .3, .6, 5.6, 2.4)
    at(b, h, "r_blade", -.3, -13, 2.6, .6, 4, 1.4)
    at(b, h, "r_gold", -.4, -12.4, -.9, .8, 2.6, 1.4)
    at(b, h, "r_blade", -.3, -15.2, -.3, .6, 2.8, .6)
    at(b, h, "r_blade", -.3, -11.6, -2.4, .6, 1, 1.8)


# ---- the bandaged dead

MUMMY = (3.8, 5, .2)


def mummy(b, eyes="r_aqua"):
    """Thin, crooked, its wrappings coming loose: one shoulder hangs, a rib cage shows."""
    b.part("leg", (1.6, 7.4, 0))
    b.pair(.6, 3.8, -1.1, 2, 4, 2.2, "r_linen")
    b.part("shin", (1.6, 4, .1))
    b.pair(.75, .8, -1, 1.7, 3.4, 1.9, "r_linen_d")
    b.pair(.6, 0, -1.2, 2, 1.1, 3.8, "r_linen")
    b.part("body")
    b.box(-2.4, 7, -1.5, 4.8, 2, 3, "r_linen_d")
    b.box(-2.2, 8.8, -1.3, 4.4, 2.6, 2.6, "r_linen")
    b.box(-2.9, 10.8, -1.7, 5.8, 3.6, 3.6, "r_linen")
    b.box(-1.9, 11.2, 1.8, 3.8, 2.4, .3, "r_black")
    for i in range(3):
        b.box(-2, 11.3 + i * .85, 1.9, 4, .4, .4, "r_bone")
    b.box(-1.4, 4.2, 1.3, 2.8, 3.4, .5, "r_linen")
    b.box(.4, 2.6, 1.3, 1, 2, .4, "r_linen_d")
    b.box(-1.8, 3.4, -1.9, 1.3, 4.2, .4, "r_linen_d")
    b.part("arm", (3.8, 13.6, 0))
    b.pair(3, 9.4, -.8, 1.6, 4.4, 1.7, "r_linen")
    b.pair(2.8, 12.6, -1.1, 2, 1.6, 2.3, "r_linen_d")
    b.part("fore", (3.8, 9.4, 0))
    b.pair(3.05, 6.2, -.8, 1.5, 3.4, 1.7, "r_linen_d")
    b.pair(2.95, 4.2, -.8, 1.7, 2.2, 1.9, "r_linen")
    b.pair(4.4, 3.4, -.6, .4, 3.8, 1, "r_linen_d")
    b.part("head", (0, 14.4, .3))
    b.box(-2.5, 14.6, -2.2, 5, 4.8, 4.9, "r_linen")
    b.box(-2, 19.2, -1.8, 4, .7, 4, "r_linen_d")
    b.box(-2.2, 14, -1.2, 4.4, 1, 3.4, "r_linen_d")
    b.box(-2.1, 16.6, 2.55, 4.2, 1.3, .3, "r_black")
    b.box(.5, 16.8, 2.7, 1.2, .9, .3, eyes)
    b.box(-1.6, 16.8, 2.7, .9, .7, .3, eyes)
    b.box(-2.65, 17.6, 1.4, 5.3, .7, 1.5, "r_linen_d")
    b.box(-1.5, 14.9, 2.6, 2.8, .5, .3, "r_black")
    b.box(2.2, 13, -2.4, .9, 4, .5, "r_linen_d")


def archer(b):
    mummy(b)
    b.part("head")
    b.box(-3, 18.2, -2.7, 6, 1.6, 5.9, "r_dune")                # a desert scarf wound round the skull
    b.box(-2.5, 19.6, -2.2, 5, 1, 4.8, "r_dune")
    b.box(-3, 13.8, -2.9, 6, 5, .9, "r_dune")
    b.box(-2.8, 14, 1.9, 5.6, 1.7, 1.2, "r_dune")
    b.box(-.6, 18.6, 3.1, 1.2, 1.1, .4, "r_aqua")
    b.part("body")
    b.box(-3.1, 13.4, -2, 6.2, 1.4, 4.2, "r_dune")
    b.box(-2.9, 7.6, -2.6, 5.8, 6.4, .6, "r_dune")
    b.box(-2.7, 8.6, -1.7, 5.4, .8, 3.5, "r_leather")
    b.box(.6, 7.6, -4.6, 2.2, 6.4, 2, "r_leather")
    for i in range(3):
        b.box(.8 + i * .65, 13.8, -4.2 + (i % 2) * .7, .4, 2.2, .4, "r_bone")
        b.box(.6 + i * .65, 15.2, -4.4 + (i % 2) * .7, .8, 1.2, .8, "r_lapis")
    b.part("fore")
    h = MUMMY
    for i, (dy, d) in enumerate(((1.4, 1.2), (.1, 1.8), (-1, 2.2), (-1.4, 2.4), (-1, 2.2), (.1, 1.8), (1.4, 1.2))):
        at(b, h, "r_gold" if i % 6 == 0 else "r_wood", -.45, dy - .5, -6.9 + i * 2, .9, 1.1, d)
    at(b, h, "r_bone", -.1, 1.5, -6.6, .2, .2, 13.2)
    at(b, h, "r_lapis", -.6, -2.1, -1.1, 1.2, 1.3, 2.2)


def urn_bearer(b):
    mummy(b, "r_fire")
    b.part("head")
    b.box(-2.8, 18.8, -2.5, 5.6, 1, 5.5, "r_cloth")
    b.box(-.4, 19.7, -.4, .8, 1.6, .8, "r_fur_l")
    b.box(-.6, 21.1, -.6, 1.2, 1.2, 1.2, "r_fire")
    b.part("body")
    # Two canopic jars on its back, each with a head on the lid.
    for x, lid in ((-3.2, "r_jackal"), (.4, "r_gold")):
        b.box(x, 7.6, -4.8, 2.8, 4.6, 2.8, "r_marble")
        b.box(x - .15, 8.6, -4.95, 3.1, .8, 3.1, "r_lapis")
        b.box(x + .3, 12.2, -4.5, 2.2, 1.6, 2.2, lid)
        b.pair(abs(x + 1.4) - .9, 13.6, -3.8, .5, .8, .5, lid)
    b.box(-3, 10.6, -2.2, 6, .8, 4.2, "r_leather")
    b.part("fore")
    h = MUMMY
    at(b, h, "r_marble", -1.9, -4, -1.7, 3.8, 3.6, 3.8)
    at(b, h, "r_marble", -1.4, -4.8, -1.2, 2.8, 5.4, 2.8)
    at(b, h, "r_lapis", -2.05, -2.8, -1.85, 4.1, .9, 4.1)
    at(b, h, "r_gold", -1.1, -5.6, -.9, 2.2, .9, 2.2)
    at(b, h, "r_fire", -.6, -6.8, -.4, 1.2, 1.3, 1.2)
    at(b, h, "r_fire", -.7, -2.7, 1.9, 1.4, .7, .4)


COLOSSUS = (6.2, 4.6, .4)


def colossus(b):
    """Twice as broad as the others: a small masked head sunk between shoulders wound in linen."""
    b.part("leg", (2.4, 7, 0))
    b.pair(.6, 3.4, -1.9, 3.6, 4.2, 3.9, "r_linen")
    b.part("shin", (2.4, 3.8, .1))
    b.pair(.8, .8, -1.7, 3.2, 3.2, 3.5, "r_linen_d")
    b.pair(.6, 1.6, -1.9, 3.6, .9, 3.9, "r_gold")
    b.pair(.6, 0, -1.9, 3.6, 1.3, 5, "r_linen")
    b.part("body")
    b.box(-3.6, 6.4, -2.4, 7.2, 2.6, 4.8, "r_linen_d")
    b.box(-3.8, 8.2, -2.6, 7.6, 1, 5.2, "r_gold")
    b.box(-1.5, 3.8, 2, 3, 4.6, .6, "r_lapis")
    b.box(-3.7, 9, -2.4, 7.4, 2.6, 5, "r_linen")
    b.box(-5, 11.2, -3, 10, 5, 6.2, "r_linen")
    b.pair(.5, 11.8, 3, 4, 3, .6, "r_linen_d")
    b.box(-5.1, 12.6, -3.2, 10.2, .7, 7, "r_leather")
    b.box(-1.3, 11.9, 3.4, 2.6, 2.4, .8, "r_gold")
    b.box(-.7, 12.5, 4, 1.4, 1.2, .5, "r_aqua")
    b.box(-3.4, 15.8, -2.8, 6.8, 1.4, 4.6, "r_linen_d")
    b.part("arm", (6, 14.8, 0))
    b.pair(4.8, 9.6, -1.8, 3, 5.4, 3.6, "r_linen")
    b.pair(4.4, 13.6, -2.3, 3.9, 2.6, 4.7, "r_gold")
    b.pair(4.6, 13, -2.1, 3.6, .8, 4.3, "r_lapis")
    b.part("fore", (6.2, 9.8, 0))
    b.pair(4.6, 6, -1.9, 3.3, 4.2, 4, "r_linen_d")
    b.pair(4.5, 6.6, -2, 3.5, 1.2, 4.2, "r_gold")
    b.pair(4.6, 3.4, -1.8, 3.3, 2.8, 4, "r_linen")
    b.pair(7.6, 2.6, -.8, .4, 5, 1.6, "r_linen_d")
    b.part("head", (0, 15.6, 1.6))
    b.box(-2.3, 15.2, .2, 4.6, 4.2, 4.2, "r_linen")
    b.box(-1.9, 15.4, 4.2, 3.8, 3.6, .7, "r_gold")               # a burial mask
    b.pair(.4, 17.2, 4.8, 1.1, .6, .3, "r_aqua")
    b.box(-.5, 14.4, 4.4, 1, 1.4, .7, "r_lapis")
    b.box(-.4, 16.2, 4.8, .8, 1.2, .4, "r_gold")
    for i in range(3):
        b.pair(2.1, 17.6 - i * 1.3, .4, 1, 1.3, 3.4, ("r_lapis", "r_gold")[i % 2])
    b.box(-2.5, 19, 0, 5, .8, 4.6, "r_gold")
    b.part("fore")
    # Broad bronze axes, one in each hand.
    for s in (1, -1):
        x, y, z = s * COLOSSUS[0], COLOSSUS[1], COLOSSUS[2]
        b.box(x - .5, y - .5, z - 3.6, 1, 1, 12.6, "r_wood")
        b.box(x - .4, y - 4.6, z + 5, .8, 4.2, 3.4, "r_gold")
        b.box(x - .35, y - 5.8, z + 3.8, .7, 1.6, 5.8, "r_blade")
        b.box(x - .7, y - .8, z + 5.4, 1.4, 1.6, 2.4, "r_gold")


# ---- priests and traders

PRIEST = (3.8, 5.6, .2)


def priest(b, main, trim):
    """A long robe that hides the feet, a broad collar and wide sleeves."""
    b.part("leg", (1.4, 6, 0))
    b.pair(.4, 2.6, -1.3, 2, 3.6, 2.6, main)
    b.part("shin", (1.4, 2.8, 0))
    b.pair(.5, .8, -1.1, 1.8, 2.2, 2.2, "r_linen_d")
    b.pair(.45, 0, -1.2, 1.9, 1, 3.4, "r_gold")
    b.part("body")
    b.box(-3.1, 2.4, -2.2, 6.2, 5.4, .9, main)
    b.pair(2.3, 2.4, -1.6, .9, 5.4, 3.2, main)
    b.pair(1.2, 2.2, 1.3, 1.9, 5.6, .8, main)
    b.box(-1.2, 1.6, 1.5, 2.4, 6.4, .8, trim)
    b.box(-1.4, 1.2, 1.4, 2.8, .8, 1, "r_gold")
    b.box(-2.8, 7.4, -1.9, 5.6, 1.1, 3.9, "r_gold")
    b.box(-2.6, 8.4, -1.6, 5.2, 5.4, 3.4, main)
    b.box(-.9, 8.4, 1.7, 1.8, 5, .3, trim)
    b.box(-3.6, 12.4, -2.2, 7.2, 1.2, 4.6, "r_gold")
    b.box(-3, 13.4, -1.9, 6, .8, 4, trim)
    b.box(-.7, 11.4, 2, 1.4, 1.4, .4, "r_aqua")
    b.part("arm", (3.8, 13, 0))
    b.pair(2.9, 9.2, -1.1, 1.8, 4.2, 2.2, main)
    b.part("fore", (3.8, 9.4, 0))
    b.pair(2.9, 6.6, -1.2, 1.9, 3, 2.4, main)
    b.pair(2.7, 5.8, -1.5, 2.3, 1.2, 3, "r_gold")
    b.pair(3.1, 4.4, -.8, 1.5, 1.8, 1.7, "r_linen")
    b.part("head", (0, 14, .3))
    b.box(-2.3, 14.2, -2, 4.6, 4.6, 4.5, "r_linen")
    b.box(-1.9, 16.2, 2.4, 3.8, 1.2, .3, "r_black")
    b.pair(.4, 16.4, 2.55, 1.1, .8, .3, "r_sun")
    b.box(-.5, 12.8, 1.8, 1, 2, .8, "r_lapis")                  # the false beard of a priest
    b.box(-.6, 12.4, 1.7, 1.2, .5, 1, "r_gold")


def sun_mage(b):
    priest(b, "r_marble", "r_lapis")
    b.part("head")
    b.box(-2.7, 17.8, -2.4, 5.4, 1.2, 5.2, "r_gold")
    b.box(-2.3, 18.9, -2, 4.6, 2.2, 3.6, "r_lapis")
    # A sun disc between two horns.
    b.box(-1.8, 21, -.6, 3.6, 3.6, .9, "r_sun")
    b.box(-1.2, 20.4, -.5, 2.4, 4.8, .7, "r_sun")
    b.box(-2.4, 21.6, -.5, 4.8, 2.4, .7, "r_sun")
    b.pair(2.2, 20.4, -.5, .9, 3, .9, "r_gold")
    b.pair(2.7, 22.8, -.4, .8, 2.4, .7, "r_gold")
    b.part("fore")
    h = PRIEST
    at(b, h, "r_gold", -.4, -8, -.4, .8, 18, .8)
    at(b, h, "r_sun", -1.3, -11, -1.3, 2.6, 2.6, 2.6)
    at(b, h, "r_gold", -1.9, -10.2, -.5, 3.8, 1, 1)
    at(b, h, "r_gold", -.5, -10.2, -1.9, 1, 1, 3.8)
    at(b, h, "r_gold", -.7, -8.6, -.7, 1.4, 1, 1.4)


def oracle(b):
    """The enchanter: midnight robe, a tall crown, a scroll in the left hand and a little sun over the wand."""
    priest(b, "r_lapis_d", "r_gold")
    b.part("head")
    b.box(-2.6, 14, -2.5, 5.2, 5.4, 1, "r_lapis_d")
    b.box(-2.6, 17.8, -2.3, 5.2, 1.1, 5.1, "r_gold")
    b.box(-2.1, 18.8, -1.8, 4.2, 2.6, 3.8, "r_marble")
    b.box(-1.6, 21.3, -1.4, 3.2, 2, 3, "r_marble")
    b.box(-1, 23.2, -.9, 2, 1.2, 2, "r_gold")
    b.box(-.5, 18.2, 2.7, 1, 1.6, .5, "r_aqua")
    b.part("fore")
    h = PRIEST
    at(b, h, "r_gold", -.35, -5.4, -.3, .7, 6, .7)
    at(b, h, "r_sun", -1, -7.8, -.9, 2, 2, 2)
    at(b, h, "r_sun", -1.5, -7.2, -.4, 3, .8, 1)
    x, y, z = -h[0], h[1] - 1.4, h[2] + 1.4
    b.box(x - 2.4, y - 2.4, z, 4.8, 4.6, .4, "r_bone")           # an open scroll
    for dy in (-3, 2):
        b.box(x - 2.8, y + dy, z - .4, 5.6, 1, 1.1, "r_gold")
    for i in range(3):
        b.box(x - 1.8, y - 1.5 + i * 1.2, z + .4, 3.6 - i * .8, .4, .15, "r_lapis")


TRADER = (4.6, 4.4, .2)


def trader(b):
    """Round, in striped silk, under a turban and a pack twice his size."""
    b.part("leg", (1.8, 5.2, 0))
    b.pair(.4, 2.4, -1.6, 2.8, 3, 3.2, "r_cloth")
    b.part("shin", (1.8, 2.6, 0))
    b.pair(.7, .8, -1.2, 2.2, 2, 2.4, "r_cloth_d")
    b.pair(.5, 0, -1.4, 2.6, 1.1, 4, "r_gold")
    b.pair(1.3, .8, 2, 1, .9, .9, "r_gold")
    b.part("body")
    b.box(-3.6, 4.8, -2.4, 7.2, 5, 5.6, "r_marble")
    b.box(-3, 5.4, 3, 6, 3.6, .8, "r_marble")
    b.box(-3.8, 6.6, -2.6, 7.6, 1.3, 6.55, "r_cloth")
    b.box(-3.4, 9.6, -2.2, 6.8, 2.6, 4.6, "r_dune")
    b.pair(1.4, 4.4, -2.6, 2.6, 7.6, 5.6, "r_dune")
    b.box(-1, 8.8, 2.9, 2, .7, .6, "r_gold")
    # carpets, a chest and a lamp
    b.box(-4.6, 6, -7.4, 9.2, 5.6, 4.8, "r_wood")
    b.box(-4.8, 8.4, -7.6, 9.6, .8, 5.2, "r_gold")
    b.box(-.8, 7.8, -7.9, 1.6, 2, .5, "r_gold")
    for i, mat in enumerate(("r_cloth", "r_lapis", "r_dune")):
        b.box(-5.4 + (i % 2) * .5, 11.7 + i * 1.9, -6.6 + i * .3, 10.8 - (i % 2), 2, 3 - i * .2, mat)
        b.pair(5 - (i % 2) * .5, 12 + i * 1.9, -6.2 + i * .3, .9, 1.4, 2.2, "r_gold")
    b.box(5.6, 9.6, -5.6, .4, 2.4, .4, "r_iron")
    b.box(4.9, 7.4, -6.3, 1.8, 2.2, 1.8, "r_fire")
    b.part("arm", (4.4, 11.2, 0))
    b.pair(3.6, 7.8, -1.1, 2, 4, 2.4, "r_dune")
    b.part("fore", (4.6, 8, 0))
    b.pair(3.75, 5.2, -.95, 1.8, 3, 2, "r_tan")
    b.pair(3.6, 5.8, -1.1, 2.1, .8, 2.3, "r_gold")
    b.pair(3.7, 3.4, -1, 1.9, 1.9, 2.2, "r_tan")
    b.part("head", (0, 12, .6))
    b.box(-2.5, 12.2, -1.8, 5, 4.4, 4.7, "r_tan")
    b.pair(.6, 14.2, 2.8, 1.2, 1, .3, "r_black")
    b.pair(.9, 14.3, 2.95, .6, .6, .2, "r_bone")
    b.box(-.7, 13, 2.8, 1.4, 1.5, 1, "r_tan")
    b.box(-2, 11.4, 2, 4, 1.8, 1.4, "r_fur")
    b.pair(.6, 12.7, 2.9, 1.8, .7, .8, "r_fur")
    b.box(-3.1, 15.8, -2.4, 6.2, 1.6, 6, "r_marble")
    b.box(-2.9, 17.2, -2.2, 5.8, 1.4, 5.4, "r_cloth")
    b.box(-2.1, 18.5, -1.5, 4.2, 1.1, 4, "r_marble")
    b.box(-.8, 16.4, 3.4, 1.6, 1.6, .5, "r_ruby")
    b.box(-.4, 17.8, 3.2, .8, 2.8, .6, "r_lapis")
    b.part("fore")
    h = TRADER
    at(b, h, "r_leather", -1.4, -3, -1.2, 2.8, 2.8, 2.8)
    at(b, h, "r_gold", -.9, -3.4, -.7, 1.8, .8, 1.8)


# ---- the scorpion

def scorpion(b):
    """Low amber plates, pincers that open, legs in arches and a tail over the back (the six-part build)."""
    b.part("body")
    for i, (w, z, y) in enumerate(((5, 4.4, 2.2), (6.4, 2, 2), (7, -.6, 2), (6.4, -3, 2.1), (4.8, -5, 2.4))):
        b.box(-w / 2, y, z, w, 2.6, 2.5, "r_chitin")
        b.box(-w / 2 + .4, y + 2.4, z + .2, w - .8, .9, 2, "r_chitin_d")
        b.box(-.5, y + 3.2, z + .4, 1, .6, 1.4, "r_gold")
    b.box(-3, 1.4, -4, 6, .9, 9, "r_belly")
    b.pair(.4, 4.6, 6.4, 1, .8, .6, "r_eye")
    b.pair(1.6, 4, 6.6, .6, .6, .4, "r_eye")
    b.pair(.3, 1.8, 6.6, 1, 1.4, 1.2, "r_chitin_d")
    b.part("head", (0, 4.2, -5.6))
    for y, z, w, h, d in ((3.2, -8.4, 2.8, 2.6, 3.2), (5.2, -10, 2.6, 3, 2.6), (8, -10.2, 2.4, 2.8, 2.4),
                          (10.6, -9.4, 2.2, 2.4, 2.6), (12, -7.2, 2, 2, 2.8)):
        b.box(-w / 2, y, z, w, h, d, "r_chitin")
        b.box(-w / 2 - .15, y + h - .7, z - .15, w + .3, .6, d + .3, "r_chitin_d")
    b.box(-1.4, 11.4, -4.6, 2.8, 2.8, 2.6, "r_chitin_d")
    b.box(-.7, 10.4, -2.4, 1.4, 1.8, 1.4, "r_black")
    b.box(-.3, 8.9, -1.6, .6, 2.2, .7, "r_fire")
    b.part("arm", (3, 3.4, 4.6))
    b.pair(2.6, 2.6, 4.6, 1.7, 1.7, 3.4, "r_chitin_d")
    b.pair(3.2, 2.2, 7.4, 1.8, 2, 2, "r_chitin")
    b.pair(2, 1.8, 9, 3.6, 3, 3, "r_chitin")
    b.pair(2, 4.6, 9.2, 3.4, .6, 2.6, "r_chitin_d")
    b.pair(1.9, 2.2, 11.8, 1.3, 2.2, 3.2, "r_chitin")
    b.pair(4.3, 2.4, 11.8, 1.3, 1.8, 2.6, "r_chitin_d")
    b.pair(3, 2.6, 12.6, .4, 1.2, 2, "r_bone")
    b.part("leg", (3.2, 3.2, 0))
    for i, z in enumerate((-3.6, -1.4, .8, 3)):
        b.pair(3, 3, z, 2.8, 1, 1, "r_chitin")
        b.pair(5.2, 3.4, z - .1, 1.6, 1.4, 1.2, "r_chitin_d")
        b.pair(6.3, 0, z + .1, .9, 4, .8, "r_chitin")


ROLES = {0: shield_bearer, 1: archer, 2: sun_mage, 3: scorpion, 4: urn_bearer, 5: colossus, 6: trader, 7: oracle,
         8: spearman, 9: halberdier}


def draw(b, region, role):
    ROLES[role](b)
