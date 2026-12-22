"""The enemies of the Mushroom Forest, with elbows and knees: toadstool folk of every kind of cap, a snail of a trader,
a boar grown over with fungus and a giant. The cap tells who is who. Coordinates as in legendy_creatures.py.
"""
import legendy_gear as gear
from legendy_foes import grow
from legendy_gear import at


def face(b, y, z, eye="r_black", mouth=True):
    b.pair(.7, y, z, 1.2, 1.9, .3, eye)
    b.pair(1.3, y + 1.1, z + .2, .5, .6, .2, "r_bone")
    if mouth:
        b.box(-.8, y - 1.3, z, 1.6, .7, .3, "r_mouth")


def cap(b, y, r, mat, under="r_gill", steps=3, z=0.):
    """A cap of falling width over its gills."""
    b.box(-r + .5, y, -r + .5 + z, r * 2 - 1, .8, r * 2 - 1, under)
    b.box(-r, y + .7, -r + z, r * 2, 2, r * 2, mat)
    for i in range(1, steps):
        s = r * (1 - .24 * i)
        b.box(-s, y + .7 + i * 1.9, -s + z, s * 2, 1.9, s * 2, mat)


def sprout(b, belt="r_moss", vest=None):
    """A stalk on short legs; the head comes from the role."""
    gear.legs(b, 1.7, 5.2, 2.2, "r_stalk_d", "r_stalk_d", "r_bark", 3.8)
    b.part("body")
    b.box(-3, 4.2, -2.4, 6, 2.6, 4.8, "r_stalk_d")
    b.box(-2.7, 6.4, -2.1, 5.4, 5, 4.2, vest or "r_stalk")
    b.box(-3.2, 6, -2.6, 6.4, 1.1, 5.2, belt)
    b.box(-.8, 5.8, 2.5, 1.6, 1.5, .5, "r_bark")
    for i in range(6):
        b.box(-3 + i * 1.05, 3.4 - (i % 2) * .7, 2.1, .8, 1.4, .5, belt)
        b.box(-3 + i * 1.05, 3.2 - (i % 3) * .5, -2.6, .8, 1.6, .5, belt)
    b.box(-3, 10.6, -2.4, 6, 1.2, 4.8, "r_moss_d")
    return gear.arms(b, 3.6, 10.6, 4, 1.7, "r_stalk", "r_stalk_d", "r_stalk", "r_bark")


def head(b, eye="r_black"):
    b.part("head", (0, 11.4, .2))
    b.box(-2.7, 11.4, -2.4, 5.4, 4.4, 4.9, "r_stalk")
    face(b, 12.9, 2.5, eye)
    b.pair(1.9, 12, 2.5, .9, .7, .15, "r_gill")


def bulwark(b):
    """Carries the cap of a fallen giant for a shield."""
    hand = sprout(b, "r_leather")
    head(b)
    cap(b, 15.2, 4.6, "r_cap_b")
    b.box(-3, 20.4, -3, 6, .8, 6, "r_iron")
    b.pair(4.2, 16, -1, 1, 1.2, 2, "r_iron")
    b.part("body")
    b.box(-3, 7.4, 2, 6, 3, .6, "r_bark")
    b.part("fore")
    x, y, z = -hand[0], hand[1] - 1.8, hand[2] + .6
    b.box(x - 3.4, y - .3, z - 5.6, 6.8, 1.4, 11.2, "r_cap")
    b.box(x - 4.6, y - .3, z - 4.4, 9.2, 1.4, 8.8, "r_cap")
    b.box(x - 3.2, y - 1.5, z - 3.2, 6.4, 1.3, 6.4, "r_cap")
    b.box(x - 1.6, y - 2.4, z - 1.6, 3.2, 1, 3.2, "r_cap")
    at(b, hand, "r_bark", -.6, -.6, -2.4, 1.2, 1.2, 7)
    at(b, hand, "r_bark", -1.3, -1.3, 4, 2.6, 2.6, 3.4)
    at(b, hand, "r_spore", -.8, -1.9, 5, 1.6, .7, 1.4)


def archer(b):
    """A flat brim like a forester's hat and a feather of fern."""
    hand = sprout(b, "r_moss", "r_leaf")
    head(b)
    b.box(-5, 15.2, -4.4, 10, 1, 9.4, "r_moss")
    b.box(-3.2, 16, -2.8, 6.4, 2.2, 5.8, "r_cap_b")
    b.box(-3.4, 16, -3, 6.8, .8, 6.2, "r_leather")
    for i in range(4):
        b.box(2.8 + i * .5, 16.4 + i * 1.5, -1.4 - i * .7, .8, 1.8, 1.4, ("r_moss", "r_leaf")[i % 2])
    gear.quiver(b, "r_bark", "r_wood", "r_moss")
    gear.bow(b, hand, "r_bark", "r_moss", "r_spore")


def shaman(b):
    """The healer: a tall morel, a lantern of glowing spores on a crooked staff."""
    hand = sprout(b, "r_moss_d", "r_linen_d")
    head(b, "r_spore")
    for i, (r, h) in enumerate(((3.6, 2), (4, 2.4), (3.6, 2.4), (2.8, 2.2), (1.7, 1.6))):
        y = 15.2 + sum((2, 2.4, 2.4, 2.2)[:i])
        b.box(-r, y, -r, r * 2, h, r * 2, ("r_cap_b", "r_bark")[i % 2])
    for x, y, z in ((-2.6, 17.4, 3.95), (1, 18.4, 3.95), (-1, 20.6, 3.55), (1.4, 15.6, 3.55)):
        b.box(x, y, z, 1.4, 1.4, .3, "r_spore")
    b.part("body")
    b.pair(1.6, 2.4, 1.9, 1.4, 6, .7, "r_moss")
    b.box(-3.4, 9.8, -2.8, 6.8, 1.6, 5.6, "r_moss")
    gear.pole(b, hand, "r_bark", 9)
    at(b, hand, "r_bark", -.5, -10.4, -.5, 1, 1.4, 4)
    at(b, hand, "r_bark", -1.2, -10.8, 2.4, 2.4, .8, 2.4)
    at(b, hand, "r_spore", -1, -13, 2.6, 2, 2.3, 2)
    at(b, hand, "r_bark", -1.2, -13.6, 2.4, 2.4, .7, 2.4)


def inkcap(b):
    """The assassin: a drooping ink cap that hides the face; black drops run from its rim."""
    gear.legs(b, 1.4, 6.6, 1.8, "r_coal", "r_stalk_d", "r_black", 3.6)
    b.part("body")
    b.box(-2.2, 6, -1.7, 4.4, 6.4, 3.4, "r_coal")
    b.box(-2.4, 7.2, -1.9, 4.8, .9, 3.8, "r_leather")
    b.box(-2.5, 10.6, -2, 5, 1.6, 4, "r_plum")
    b.box(-1.8, 4, -2.8, 3.6, 8, .7, "r_plum")
    hand = gear.arms(b, 3.1, 11.6, 4.6, 1.6, "r_coal", "r_stalk_d", "r_black", "r_plum")
    b.part("head", (0, 12.2, .2))
    b.box(-2, 12.2, -1.9, 4, 3.6, 3.8, "r_stalk_d")
    b.box(-1.9, 13.4, 1.8, 3.8, 1.3, .3, "r_black")
    b.pair(.5, 13.7, 2, 1, .7, .3, "r_spore")
    for i, (r, y, h) in enumerate(((3.8, 14.8, 3), (3.2, 17.6, 2.6), (2.3, 20, 2), (1.2, 21.8, 1.4))):
        b.box(-r, y, -r, r * 2, h, r * 2, ("r_stalk_d", "r_stalk", "r_stalk", "r_cap_b")[i])
    for i, h in enumerate((2.6, 1.4, 3.2, 1.2, 2.2)):
        b.box(-3.8 + i * 1.6, 15 - h, 3.2, 1.1, h, .6, "r_black")
        b.box(-3.8 + i * 1.6, 15.2 - h, -3.8, 1.1, h, .6, "r_black")
    gear.knives(b, hand, "r_bark", "r_stalk", "r_spore", 3.4)


def puffball(b):
    """The bomber: a puffball ready to go off, held together with string."""
    gear.legs(b, 1.7, 4.4, 2, "r_stalk_d", "r_stalk_d", "r_bark", 3.8)
    b.part("body")
    gear.ball(b, 9.8, 5.6, "r_stalk", "r_stalk_d")
    b.part("head", (0, 9.8, 0))
    b.box(-2.6, 7.8, 5, 5.2, 4.2, .8, "r_stalk")
    face(b, 9.6, 5.8)
    b.part("body")
    for x, y, z, s in ((-3, 14.2, -2, 2.4), (1.4, 14.4, .4, 2), (-.8, 14.6, 1.8, 1.4)):
        b.box(x, y, z, s, 1.2, s, "r_cap_b")
    b.box(-1.2, 14.6, -1.8, 2.4, 1.4, 2.4, "r_bark")
    b.box(-.7, 15.8, -1.3, 1.4, 1.2, 1.4, "r_spore")
    b.box(-5.9, 8.4, -4.8, 11.8, .8, 9.6, "r_leather")
    b.pair(4.4, 12.4, -1.6, 1.3, 1, 3, "r_cap_b")
    hand = gear.arms(b, 6.5, 11, 5, 1.6, "r_stalk", "r_stalk_d", "r_stalk")
    gear.bomb(b, hand, "r_cap_v", "r_bark", "r_spore", 4)


def stump(b):
    """The berserker: an old stump that got up; shelves of fungus grow on its shoulders."""
    gear.legs(b, 2.6, 6, 3.4, "r_bark", "r_bark", "r_wood", 4.8, "r_stalk_d")
    b.part("body")
    b.box(-4.4, 5, -3, 8.8, 9.4, 6.4, "r_bark")
    b.box(-5, 8.4, -3.4, 10, 4.6, 7.2, "r_bark")
    b.box(-3, 6.4, 3.4, 6, 1, .5, "r_moss")
    b.box(-4.6, 5.4, -3.2, 9.2, 1.5, 6.8, "r_leather")
    for x, y, w in ((-4.4, 9.4, 3), (1.6, 7.6, 2.6)):
        b.box(x, y, 3.6, w, 1, 1.6, "r_cap_b")
    hand = gear.arms(b, 6.6, 13, 3.4, 3.2, "r_bark", "r_wood", "r_bark", "r_moss")
    b.part("arm")
    b.pair(4.8, 13, -2.6, 4.8, 1.2, 5.4, "r_cap")
    b.pair(5.8, 14.6, -1.8, 3.2, 1.1, 3.6, "r_cap")
    b.pair(5, 11.9, -2.2, 4.4, .9, 4.6, "r_gill")
    b.part("head", (0, 13.6, 1.4))
    b.box(-3, 13.2, -1.6, 6, 4.6, 5.4, "r_bark")
    b.box(-3.3, 17.4, -1.9, 6.6, 1, 6, "r_stalk_d")
    b.box(-2.2, 18.2, -.9, 4.4, .4, 4, "r_wood")
    b.pair(.7, 15.4, 3.8, 1.5, 1.2, .3, "r_spore")
    b.box(-2.8, 16.6, 3.5, 5.6, 1, .9, "r_wood")
    b.box(-2, 13.8, 3.8, 4, 1, .3, "r_black")
    for x in (-1.7, -.3, 1.1):
        b.box(x, 14.1, 3.9, .7, .7, .4, "r_stalk")
    b.box(-.7, 13, 3.6, 1.4, 2.6, 1.4, "r_wood")
    b.box(1.6, 18.2, -.6, 1.2, 3, 1.2, "r_stalk")
    b.box(.6, 20.8, -1.6, 3.2, 1.4, 3.2, "r_cap")
    gear.axes(b, hand, "r_wood", "r_bark", "r_iron")


def trader(b):
    """The treasurer lives in a snail's shell and never leaves it at home."""
    hand = sprout(b, "r_gold", "r_cloth")
    head(b)
    cap(b, 15.2, 4.2, "r_cap_b", steps=2)
    b.pair(1.2, 18.6, 1, .8, 2.6, .8, "r_stalk")
    b.pair(.9, 21, .7, 1.4, 1.4, 1.4, "r_gold")
    b.part("body")
    b.box(-2.6, 3, -10, 5.2, 9.6, 7.6, "r_cap_b")
    b.box(-3.2, 4.6, -9, 6.4, 6.4, 5.6, "r_leather")
    b.box(-3.6, 6, -7.6, 7.2, 3.6, 3, "r_gold")
    b.box(-2.2, 12.4, -8.6, 4.4, 1.4, 5, "r_cap_b")
    gear.purse(b, hand, "r_moss", "r_gold")


def witch(b):
    """The enchanter: a crooked violet cap with a witch's tip."""
    hand = sprout(b, "r_plum", "r_plum")
    head(b, "r_spore")
    b.box(-5.4, 15.2, -5, 10.8, 1.2, 10.4, "r_cap_v")
    b.box(-4.6, 14.7, -4.2, 9.2, .7, 8.8, "r_gill")
    for i, (r, x, z) in enumerate(((3.4, 0, 0), (2.6, .3, -.4), (1.8, .8, -1), (1.1, 1.6, -2))):
        b.box(-r + x, 16.3 + i * 1.9, -r + z, r * 2, 2, r * 2, "r_cap_v")
    b.box(-3.6, 16.3, -3.6, 7.2, .9, 7.2, "r_moss")
    b.box(.8, 22.4, -5, 1.6, 1.6, 2.2, "r_spore")
    b.part("body")
    b.box(-3.3, 1.6, -3, 6.6, 9.6, .8, "r_plum")
    gear.wand(b, hand, "r_bark", "r_spore")
    gear.book(b, hand, "r_moss_d", "r_stalk", "r_spore")


def boar(b):
    """The tracker: a boar with tusks; moss for a mane and toadstools on its back."""
    y = gear.beast(b, "r_bark", "r_moss_d", "r_wood", "r_spore", 1.15, 2.4, 1.4, tail=False)
    b.box(-1.7, y + .2, 10, 3.4, 2.4, 1, "r_gill")
    b.pair(1.4, y + .2, 9, .9, 1, 2, "r_bone")
    b.pair(1.8, y + 1, 10.4, .8, 2.4, .9, "r_bone")
    b.pair(2.2, y + 4.2, 5, 1.6, 2, 1, "r_moss_d")
    b.part("body")
    for i in range(5):
        b.box(-1.4, 10.4 + min(i, 3) * .9, -6 + i * 2.1, 2.8, 2.2, 1.9, ("r_moss", "r_moss_d")[i % 2])
    for x, z, h, r, m in ((1.6, -3.4, 2.4, 1.8, "r_cap"), (-2.2, -1, 3.2, 2.2, "r_cap"), (2, 1.6, 2, 1.4, "r_cap_b")):
        b.box(x - .5, 11, z - .5, 1, h + 1, 1, "r_stalk")
        b.box(x - r, 12 + h, z - r, r * 2, 1.2, r * 2, m)
        b.box(x - r * .6, 13.1 + h, z - r * .6, r * 1.2, .8, r * 1.2, m)
    b.box(-.5, 9, -8.4, 1, 1, 2, "r_moss_d")
    grow(b, 1.2)


def giant(b):
    """The warden: a trunk of a stalk under a cap as wide as a cart."""
    gear.legs(b, 2.8, 6, 3.8, "r_stalk_d", "r_stalk_d", "r_moss_d", 5, "r_bark")
    b.part("body")
    b.box(-4.6, 5, -3.4, 9.2, 5, 7, "r_stalk")
    b.box(-4, 9.6, -3, 8, 6, 6.2, "r_stalk")
    b.box(-5, 4.6, -3.8, 10, 1.8, 7.8, "r_moss")
    b.box(-5, 13.6, -3.8, 10, 1.2, 7.8, "r_gill")
    for i in range(6):
        b.box(-4.8 + i * 1.7, 12.6 - (i % 2) * .8, 3.5, 1.3, 1.6, .5, "r_gill")
        b.box(-4.8 + i * 1.7, 3.4 + (i % 2) * .7, 3.6, 1.3, 1.6, .5, "r_moss_d")
    hand = gear.arms(b, 6.8, 12.8, 2.4, 3.4, "r_stalk", "r_stalk_d", "r_moss_d", "r_moss")
    b.part("fore")
    b.pair(4.9, 2, -2.4, 3.9, 3, 4.8, "r_moss_d")
    b.pair(6, 4.8, -2.8, 1.8, 1, 1.6, "r_cap")
    b.part("head", (0, 15, .4))
    b.box(-3.4, 14.8, -2.6, 6.8, 4, 6, "r_stalk")
    b.pair(.9, 16.6, 3.4, 1.6, 1.1, .3, "r_spore")
    b.box(-3, 17.6, 3.1, 6, 1.1, 1, "r_stalk_d")
    b.box(-1.8, 15.2, 3.4, 3.6, .9, .3, "r_black")
    cap(b, 18.4, 7.6, "r_cap", steps=4, z=.2)
    for i in range(5):
        b.box(-6.4 + i * 3, 16.4 + (i % 2) * .6, 6.6, .7, 2.2, .7, "r_spore")


ROLES = {0: bulwark, 1: archer, 2: shaman, 3: inkcap, 4: puffball, 5: stump, 6: trader, 7: witch, 8: boar, 9: giant}


def draw(b, region, role):
    ROLES[role](b)
